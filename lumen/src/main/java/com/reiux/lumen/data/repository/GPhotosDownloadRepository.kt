package com.reiux.lumen.data.repository

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.drdisagree.teledrive.core.files.FileNameUtils
import com.reiux.lumen.LumenDownloadTracker
import com.reiux.lumen.data.model.GoogleAccount
import com.reiux.lumen.data.network.GooglePhotosWebAlbum
import com.reiux.lumen.data.network.GooglePhotosWebClient
import com.reiux.lumen.data.network.GooglePhotosWebItem
import com.reiux.lumen.service.GPhotosDownloadService
import com.reiux.lumen.util.LumenLogger
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

/**
 * Saves G-photos media to the device (Pictures/Movies/DCIM -> "The Cloud") and keeps the
 * pending batch on disk.
 *
 * The work runs in its own scope, not a screen's: a download keeps going while the app is in
 * the background ([GPhotosDownloadService] holds the process) and, if the process is killed,
 * the remaining items resume on the next app start instead of disappearing.
 */
class GPhotosDownloadRepository(
    private val context: Context,
    private val webClient: GooglePhotosWebClient,
    private val accountRepository: AccountRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val store = File(context.filesDir, "gphotos_downloads/queue.json")

    data class DownloadPlan(
        val url: String,
        val name: String,
        val mime: String,
        val timestampMs: Long?
    )

    private class PendingItem(
        val item: GooglePhotosWebItem,
        var done: Boolean = false
    )

    private class Batch(
        val accountEmail: String,
        val album: GooglePhotosWebAlbum?,
        val folder: String?,
        val items: MutableList<PendingItem>
    )

    @Volatile
    private var batch: Batch? = null

    /** Resumes a batch interrupted by the process being killed. Called once at app start. */
    fun resumePending() {
        val saved = load() ?: return
        if (batch != null) return
        if (saved.items.isNotEmpty() && saved.items.all { it.done }) {
            store.delete()
            return
        }
        if (saved.items.isEmpty() && saved.album == null) {
            store.delete()
            return
        }
        val account = accountRepository.accounts.value
            .firstOrNull { it.email.equals(saved.accountEmail, ignoreCase = true) }
        if (account == null) {
            LumenLogger.w(TAG) { "Dropping pending downloads: account ${saved.accountEmail} is gone" }
            store.delete()
            return
        }
        batch = saved
        LumenLogger.i(TAG) { "Resuming interrupted G-photos downloads (${saved.items.count { !it.done }} left)" }
        LumenDownloadTracker.start(saved.items.count { !it.done })
        startService()
        scope.launch { runBatch(account) }
    }

    /**
     * Starts saving a selection. Runs outside the caller's screen, so it survives leaving the
     * app; [LumenDownloadTracker] drives the notification and the live island.
     */
    fun start(
        account: GoogleAccount,
        items: List<GooglePhotosWebItem>,
        album: GooglePhotosWebAlbum?,
        folder: String? = null
    ) {
        if (items.isEmpty()) return
        if (batch != null) {
            toast("A G-photos download is already running")
            return
        }
        batch = Batch(
            accountEmail = account.email,
            album = album,
            folder = folder,
            items = items.map { PendingItem(it) }.toMutableList()
        )
        persist()
        LumenDownloadTracker.start(items.size)
        startService()
        scope.launch { runBatch(account) }
    }

    /** Starts downloading a whole album; the items are loaded (paged) before saving. */
    fun startAlbum(account: GoogleAccount, album: GooglePhotosWebAlbum) {
        if (batch != null) {
            toast("A G-photos download is already running")
            return
        }
        batch = Batch(
            accountEmail = account.email,
            album = album,
            folder = sanitizeFolderName(album.title),
            items = mutableListOf()
        )
        persist()
        LumenDownloadTracker.start(0)
        startService()
        scope.launch { runBatch(account) }
    }

    fun cancel() {
        LumenDownloadTracker.requestCancel()
    }

    fun isRunning(): Boolean = batch != null

    suspend fun resolveDownload(
        account: GoogleAccount,
        item: GooglePhotosWebItem,
        album: GooglePhotosWebAlbum?
    ): DownloadPlan {
        val details = webClient.getItemDetails(account, item.mediaKey, album?.mediaKey, album?.authKey)
        val downloadUrl = details?.downloadOriginalUrl
            ?: details?.downloadUrl
            ?: if (item.isVideo) item.streamVideoFallbackUrl() else "${item.thumbUrl}=d"
        val defaultExt = if (item.isVideo) "mp4" else "jpg"
        val stamp = details?.timestampMs?.takeIf { it > 0L }
            ?: item.creationTimestampMs.takeIf { it > 0L }
            ?: item.timestampMs.takeIf { it > 0L }
        val fileName = details?.fileName?.takeIf { it.isNotBlank() }
            ?: stamp?.let {
                "GPhotos_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date(it))}.$defaultExt"
            }
            ?: "GPhotos_${item.mediaKey.takeLast(8)}.$defaultExt"
        val mime = if (item.isVideo) "video/mp4" else "image/jpeg"
        return DownloadPlan(downloadUrl, fileName, mime, stamp)
    }

    // ---------------------------------------------------------------------------------------

    private suspend fun runBatch(account: GoogleAccount) {
        val current = batch ?: return
        // An album batch may still have to be expanded after a restart.
        if (current.items.isEmpty() && current.album != null) {
            try {
                loadAlbumItems(account, current)
            } catch (e: Exception) {
                LumenLogger.w(TAG) { "Could not load the album: ${e.message}" }
                batch = null
                LumenDownloadTracker.finish()
                store.delete()
                toast("Could not load the album")
                return
            }
        }
        var saved = 0
        var lastError: String? = null
        for (pending in current.items) {
            if (pending.done) continue
            if (LumenDownloadTracker.isCancelRequested()) break
            runCatching { saveItemToDevice(account, pending.item, current.album, current.folder) }
                .onSuccess {
                    saved++
                    pending.done = true
                    LumenDownloadTracker.itemFinished()
                    persist()
                }
                .onFailure { lastError = it.message ?: it.javaClass.simpleName }
        }
        val allDone = current.items.all { it.done }
        val cancelled = LumenDownloadTracker.isCancelRequested()
        batch = null
        LumenDownloadTracker.finish()
        if (allDone || cancelled) store.delete()
        when {
            saved == 0 && cancelled -> toast("Download cancelled")
            saved == 0 && lastError != null -> toast("Action failed: $lastError")
            saved < current.items.size -> toast("Downloaded $saved of ${current.items.size} items")
            current.items.size == 1 -> toast("Downloaded to device gallery")
            saved > 0 -> toast("Downloaded ${current.items.size} items to device gallery")
        }
    }

    private suspend fun loadAlbumItems(account: GoogleAccount, current: Batch) {
        val album = current.album ?: return
        val loaded = mutableListOf<GooglePhotosWebItem>()
        var pageId: String? = null
        val seenPages = mutableSetOf<String>()
        do {
            val page = webClient.getAlbumItems(account, album.mediaKey, pageId, album.authKey)
            loaded += page.items
            pageId = page.nextPageId?.takeIf { seenPages.add(it) }
        } while (pageId != null)
        current.items += loaded.map { PendingItem(it) }
        LumenDownloadTracker.start(loaded.size)
        persist()
    }

    private suspend fun saveItemToDevice(
        account: GoogleAccount,
        item: GooglePhotosWebItem,
        album: GooglePhotosWebAlbum?,
        folder: String?
    ) {
        val plan = resolveDownload(account, item, album)
        LumenDownloadTracker.setCurrent(plan.name)
        saveToDownloadsOrPictures(account, plan, item.isVideo, folder)
    }

    private suspend fun saveToDownloadsOrPictures(
        account: GoogleAccount,
        plan: DownloadPlan,
        isVideo: Boolean,
        folder: String?
    ) = kotlinx.coroutines.withContext(Dispatchers.IO) {
        val ctx = context
        val relativeDir = when {
            folder != null -> "${Environment.DIRECTORY_DCIM}/The Cloud/$folder"
            isVideo -> "${Environment.DIRECTORY_MOVIES}/The Cloud"
            else -> "${Environment.DIRECTORY_PICTURES}/The Cloud"
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val collection = if (isVideo) {
                MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            } else {
                MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            }
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, plan.name)
                put(MediaStore.MediaColumns.MIME_TYPE, plan.mime)
                put(MediaStore.MediaColumns.RELATIVE_PATH, relativeDir)
                put(MediaStore.MediaColumns.IS_PENDING, 1)
                plan.timestampMs?.let { stamp ->
                    put(MediaStore.MediaColumns.DATE_TAKEN, stamp)
                    put(MediaStore.MediaColumns.DATE_ADDED, stamp / 1000)
                    put(MediaStore.MediaColumns.DATE_MODIFIED, stamp / 1000)
                }
            }
            val uri = ctx.contentResolver.insert(collection, values)
                ?: throw IllegalStateException("MediaStore insert failed")
            try {
                ctx.contentResolver.openOutputStream(uri)?.use { out ->
                    webClient.openAuthenticatedDownload(account, plan.url) { input, _, _, headerName ->
                        headerName?.takeIf { it.isNotBlank() }?.let { name ->
                            if (name != plan.name) {
                                ctx.contentResolver.update(
                                    uri,
                                    ContentValues().apply {
                                        put(MediaStore.MediaColumns.DISPLAY_NAME, name)
                                    },
                                    null,
                                    null
                                )
                            }
                        }
                        copyWithProgress(input, out)
                    }
                    if (LumenDownloadTracker.isCancelRequested()) {
                        throw kotlinx.coroutines.CancellationException("Download cancelled")
                    }
                } ?: throw IllegalStateException("Cannot open MediaStore output stream")
                values.clear()
                values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                ctx.contentResolver.update(uri, values, null, null)
            } catch (t: Throwable) {
                ctx.contentResolver.delete(uri, null, null)
                throw t
            }
        } else {
            @Suppress("DEPRECATION")
            val dir = File(
                Environment.getExternalStoragePublicDirectory(
                    if (folder != null) {
                        Environment.DIRECTORY_DCIM
                    } else if (isVideo) {
                        Environment.DIRECTORY_MOVIES
                    } else {
                        Environment.DIRECTORY_PICTURES
                    }
                ),
                if (folder != null) "The Cloud/$folder" else "The Cloud"
            ).apply { mkdirs() }
            var target: File? = null
            webClient.openAuthenticatedDownload(account, plan.url) { input, _, _, headerName ->
                val name = FileNameUtils.sanitize(
                    headerName?.takeIf { it.isNotBlank() } ?: plan.name
                )
                val file = File(dir, FileNameUtils.uniqueName(name) { File(dir, it).exists() })
                target = file
                FileOutputStream(file).use { out -> copyWithProgress(input, out) }
                plan.timestampMs?.let { file.setLastModified(it) }
            }
            if (LumenDownloadTracker.isCancelRequested()) {
                target?.delete()
                throw kotlinx.coroutines.CancellationException("Download cancelled")
            }
        }
    }

    /** Streams the download while feeding byte counts into the live download tracker. */
    private fun copyWithProgress(input: java.io.InputStream, out: java.io.OutputStream) {
        val buffer = ByteArray(64 * 1024)
        while (!LumenDownloadTracker.isCancelRequested()) {
            val read = input.read(buffer)
            if (read <= 0) break
            out.write(buffer, 0, read)
            LumenDownloadTracker.addBytes(read.toLong())
        }
    }

    private fun sanitizeFolderName(name: String): String =
        FileNameUtils.sanitize(name).ifBlank { "G-photos album" }

    // ---------------------------------------------------------------------------------------
    // Persistence
    // ---------------------------------------------------------------------------------------

    @Synchronized
    private fun persist() {
        val current = batch ?: return
        runCatching {
            store.parentFile?.mkdirs()
            val json = JSONObject().apply {
                put("accountEmail", current.accountEmail)
                put("album", current.album?.let(::albumToJson) ?: JSONObject.NULL)
                put("folder", current.folder ?: JSONObject.NULL)
                put("items", JSONArray().apply {
                    current.items.forEach { pending ->
                        put(JSONObject().apply {
                            put("item", itemToJson(pending.item))
                            put("done", pending.done)
                        })
                    }
                })
            }
            val tmp = File(store.parentFile, "${store.name}.tmp")
            tmp.writeText(json.toString())
            if (!tmp.renameTo(store)) {
                store.delete()
                tmp.renameTo(store)
            }
        }
    }

    private fun load(): Batch? = runCatching {
        if (!store.isFile) return null
        val json = JSONObject(store.readText())
        val itemsArr = json.getJSONArray("items")
        val items = MutableList(itemsArr.length()) { index ->
            val row = itemsArr.getJSONObject(index)
            PendingItem(itemFromJson(row.getJSONObject("item")), row.optBoolean("done"))
        }
        Batch(
            accountEmail = json.getString("accountEmail"),
            album = json.optJSONObject("album")?.let(::albumFromJson),
            folder = json.optStringOrNull("folder"),
            items = items
        )
    }.getOrNull()

    private fun itemToJson(item: GooglePhotosWebItem): JSONObject = JSONObject().apply {
        put("mediaKey", item.mediaKey)
        put("dedupKey", item.dedupKey)
        put("thumbUrl", item.thumbUrl)
        put("width", item.width)
        put("height", item.height)
        put("timestampMs", item.timestampMs)
        put("creationTimestampMs", item.creationTimestampMs)
        put("durationMs", item.durationMs ?: JSONObject.NULL)
        put("isFavorite", item.isFavorite)
        put("isArchived", item.isArchived)
        put("isLivePhoto", item.isLivePhoto)
        put("geoLocationName", item.geoLocationName ?: JSONObject.NULL)
        put("descriptionShort", item.descriptionShort ?: JSONObject.NULL)
        put("isOwned", item.isOwned)
    }

    private fun itemFromJson(json: JSONObject): GooglePhotosWebItem = GooglePhotosWebItem(
        mediaKey = json.getString("mediaKey"),
        dedupKey = json.optString("dedupKey"),
        thumbUrl = json.optString("thumbUrl"),
        width = json.optInt("width"),
        height = json.optInt("height"),
        timestampMs = json.optLong("timestampMs"),
        creationTimestampMs = json.optLong("creationTimestampMs"),
        durationMs = if (json.isNull("durationMs")) null else json.optLong("durationMs"),
        isFavorite = json.optBoolean("isFavorite"),
        isArchived = json.optBoolean("isArchived"),
        isLivePhoto = json.optBoolean("isLivePhoto"),
        geoLocationName = json.optStringOrNull("geoLocationName"),
        descriptionShort = json.optStringOrNull("descriptionShort"),
        isOwned = json.optBoolean("isOwned", true)
    )

    private fun albumToJson(album: GooglePhotosWebAlbum): JSONObject = JSONObject().apply {
        put("mediaKey", album.mediaKey)
        put("title", album.title)
        put("thumbUrl", album.thumbUrl)
        put("itemCount", album.itemCount)
        put("isShared", album.isShared)
        put("authKey", album.authKey ?: JSONObject.NULL)
    }

    private fun albumFromJson(json: JSONObject): GooglePhotosWebAlbum = GooglePhotosWebAlbum(
        mediaKey = json.getString("mediaKey"),
        title = json.optString("title"),
        thumbUrl = json.optString("thumbUrl"),
        itemCount = json.optInt("itemCount"),
        isShared = json.optBoolean("isShared"),
        authKey = json.optStringOrNull("authKey")
    )

    private fun JSONObject.optStringOrNull(key: String): String? =
        if (isNull(key)) null else optString(key).takeIf { it.isNotEmpty() }

    private fun startService() {
        runCatching {
            ContextCompat.startForegroundService(
                context,
                Intent(context, GPhotosDownloadService::class.java)
            )
        }
    }

    private fun toast(message: String) {
        Handler(Looper.getMainLooper()).post {
            runCatching { Toast.makeText(context, message, Toast.LENGTH_SHORT).show() }
        }
    }

    private companion object {
        const val TAG = "GPhotosDownload"
    }
}
