package com.reiux.lumen.ui

import android.content.Context
import coil3.Extras
import coil3.ImageLoader
import coil3.decode.DataSource
import coil3.decode.ImageSource
import coil3.fetch.FetchResult
import coil3.fetch.Fetcher
import coil3.fetch.SourceFetchResult
import coil3.getExtra
import coil3.memory.MemoryCache
import coil3.request.Options
import coil3.request.allowHardware
import coil3.request.crossfade
import com.reiux.lumen.data.network.GooglePhotosWebClient
import java.io.File
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okio.FileSystem
import okio.Path.Companion.toOkioPath

/**
 * Small bounded disk cache for authenticated G-photos images (thumbnails and previews).
 *
 * Coil cannot cache responses that come from a custom fetcher reliably, so the bytes are stored
 * here under a hash of the URL. The directory starts with "lumen_" so the existing cache
 * clearing in Settings > Storage removes it together with the TeleDrive caches.
 */
internal class GPhotosImageCache(
    private val dir: File,
    private val maxBytes: Long = 192L * 1024L * 1024L
) {
    private var knownBytes = -1L

    fun cachedFile(url: String): File? {
        fileFor(url).takeIf { it.isFile && it.length() > 0 }?.let { return it }
        // Reuse an already-cached larger thumbnail bucket when zooming out (e.g. 2→3→4→5 cols)
        // so switching grid density never triggers redundant network re-downloads.
        val match = THUMB_SUFFIX_REGEX.find(url) ?: return null
        val requestedPx = match.groupValues[1].toIntOrNull() ?: return null
        val base = url.substring(0, match.range.first)
        for (bucket in THUMB_BUCKETS) {
            if (bucket > requestedPx) {
                val larger = fileFor("$base=w$bucket-h$bucket-c-no")
                if (larger.isFile && larger.length() > 0) return larger
            }
        }
        return null
    }

    @Synchronized
    fun store(url: String, bytes: ByteArray) {
        dir.mkdirs()
        val target = fileFor(url)
        val temp = File(dir, target.name + ".tmp")
        val replaced = if (target.exists()) target.length() else 0L
        val written = runCatching {
            temp.writeBytes(bytes)
            if (target.exists()) target.delete()
            temp.renameTo(target)
        }.onFailure { temp.delete() }.isSuccess
        if (!written) return
        if (knownBytes < 0) {
            knownBytes = dir.listFiles()?.filter { it.isFile }?.sumOf { it.length() } ?: 0L
        } else {
            knownBytes += bytes.size - replaced
        }
        if (knownBytes > maxBytes) trim()
    }

    /**
     * Streams [source] straight to the cache file instead of holding the whole image in a
     * ByteArray first (a full-size preview could be several MB, doubled by the disk copy).
     * Returns the cached file, or null if the write failed / body was empty.
     */
    @Synchronized
    fun storeStreaming(url: String, source: okio.BufferedSource): File? {
        dir.mkdirs()
        val target = fileFor(url)
        val temp = File(dir, target.name + ".tmp")
        val replaced = if (target.exists()) target.length() else 0L
        var total = 0L
        val written = runCatching {
            temp.outputStream().buffered().use { out ->
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    val read = source.read(buffer)
                    if (read == -1) break
                    out.write(buffer, 0, read)
                    total += read
                }
            }
            if (target.exists()) target.delete()
            temp.renameTo(target)
        }.onFailure { temp.delete() }.isSuccess
        if (!written || total == 0L) {
            if (target.exists() && target.length() == 0L) target.delete()
            return null
        }
        if (knownBytes < 0) {
            knownBytes = dir.listFiles()?.filter { it.isFile }?.sumOf { it.length() } ?: 0L
        } else {
            knownBytes += total - replaced
        }
        if (knownBytes > maxBytes) trim()
        return target.takeIf { it.isFile && it.length() > 0 }
    }

    @Synchronized
    fun clear() {
        dir.deleteRecursively()
        knownBytes = -1L
    }

    private fun fileFor(url: String): File {
        val hasher = md5.get() ?: MessageDigest.getInstance("MD5").also { md5.set(it) }
        hasher.reset()
        val digest = hasher.digest(url.toByteArray())
        val name = digest.joinToString("") { "%02x".format(it) }
        return File(dir, name)
    }

    private companion object {
        val THUMB_SUFFIX_REGEX = Regex("=w(\\d+)-h\\1-c-no$")
        val THUMB_BUCKETS = intArrayOf(360, 480, 720)
        val md5 = object : ThreadLocal<MessageDigest>() {
            override fun initialValue(): MessageDigest = MessageDigest.getInstance("MD5")
        }
    }

    private fun trim() {
        val files = dir.listFiles()?.filter { it.isFile }?.sortedBy { it.lastModified() } ?: return
        var total = files.sumOf { it.length() }
        for (file in files) {
            if (total <= maxBytes * 8 / 10) break
            total -= file.length()
            file.delete()
        }
        knownBytes = total
    }
}

/** Optional per-request extras so multi-account album covers use the owning account's cookies. */
internal object GPhotosImageExtras {
    val AccountEmail: Extras.Key<String?> = Extras.Key(default = null)
}

/** Loads G-photos image URLs with the account's web session and caches them on disk. */
internal class AuthenticatedPhotosFetcher(
    private val url: String,
    private val webClient: GooglePhotosWebClient,
    private val requestedEmail: String?,
    private val emailProvider: () -> String?,
    private val cache: GPhotosImageCache
) : Fetcher {
    override suspend fun fetch(): FetchResult? = withContext(Dispatchers.IO) {
        cache.cachedFile(url)?.let { file ->
            return@withContext SourceFetchResult(
                source = ImageSource(file.toOkioPath(), FileSystem.SYSTEM),
                mimeType = null,
                dataSource = DataSource.DISK
            )
        }
        val email = requestedEmail?.takeIf { it.isNotBlank() } ?: emailProvider()
        val client = if (!email.isNullOrBlank()) webClient.httpClientFor(email) else OkHttpClient()
        val request = Request.Builder().url(url).get().build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("HTTP ${response.code} loading $url")
            }
            val body = response.body ?: throw IllegalStateException("Empty image body")
            val mimeType = body.contentType()?.let { "${it.type}/${it.subtype}" }
            val cached = cache.storeStreaming(url, body.source())
                ?: throw IllegalStateException("Failed to cache image body for $url")
            SourceFetchResult(
                source = ImageSource(cached.toOkioPath(), FileSystem.SYSTEM),
                mimeType = mimeType,
                dataSource = DataSource.NETWORK
            )
        }
    }

    class Factory(
        private val webClient: GooglePhotosWebClient,
        private val emailProvider: () -> String?,
        private val cache: GPhotosImageCache
    ) : Fetcher.Factory<coil3.Uri> {
        override fun create(data: coil3.Uri, options: Options, imageLoader: ImageLoader): Fetcher? {
            val raw = data.toString()
            if (!raw.startsWith("https://") && !raw.startsWith("http://")) return null
            val requested = options.getExtra(GPhotosImageExtras.AccountEmail)
            return AuthenticatedPhotosFetcher(raw, webClient, requested, emailProvider, cache)
        }
    }
}

/** Builds the singleton G-photos image loader (memory cache + [GPhotosImageCache]). */
internal fun buildGPhotosImageLoader(
    context: Context,
    webClient: GooglePhotosWebClient,
    emailProvider: () -> String?
): ImageLoader {
    val cache = GPhotosImageCache(File(context.cacheDir, "lumen_gphotos_fetcher_cache"))
    return ImageLoader.Builder(context)
        .memoryCache {
            MemoryCache.Builder()
                .maxSizePercent(context, 0.09)
                .build()
        }
        .allowHardware(true)
        .crossfade(160)
        .components {
            add(AuthenticatedPhotosFetcher.Factory(webClient, emailProvider, cache))
        }
        .build()
}
