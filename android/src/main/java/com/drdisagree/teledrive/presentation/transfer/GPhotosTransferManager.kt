package com.drdisagree.teledrive.presentation.transfer

import android.content.Context
import com.drdisagree.teledrive.core.common.AppResult
import com.drdisagree.teledrive.core.files.FileNameUtils
import com.drdisagree.teledrive.core.files.Hashing
import com.drdisagree.teledrive.domain.model.TransferState
import com.drdisagree.teledrive.domain.repository.FileRepository
import com.drdisagree.teledrive.domain.repository.TransferRepository
import com.reiux.lumen.data.model.GoogleAccount
import com.reiux.lumen.data.network.GooglePhotosWebAlbum
import com.reiux.lumen.data.network.GooglePhotosWebClient
import com.reiux.lumen.data.network.GooglePhotosWebItem
import com.reiux.lumen.data.repository.AccountRepository
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What the G-photos UI asked to copy: a selection, or a whole album (items empty). */
data class GPhotosCopyRequest(
    val items: List<GooglePhotosWebItem>,
    val album: GooglePhotosWebAlbum?
)

enum class GPhotosCopyPhase { QUEUED, DOWNLOADING, UPLOADING, DONE, SKIPPED, FAILED }

data class GPhotosCopyItem(
    val mediaKey: String,
    val name: String,
    val isVideo: Boolean,
    val sizeBytes: Long = 0L,
    val phase: GPhotosCopyPhase = GPhotosCopyPhase.QUEUED,
    val transferredBytes: Long = 0L,
    val speedBytesPerSecond: Long = 0L,
    val error: String? = null
) {
    val fraction: Float
        get() = when (phase) {
            GPhotosCopyPhase.DONE,
            GPhotosCopyPhase.SKIPPED,
            GPhotosCopyPhase.FAILED -> 1f

            GPhotosCopyPhase.QUEUED -> 0f

            else -> if (sizeBytes > 0L) {
                (transferredBytes.toFloat() / sizeBytes).coerceIn(0f, 1f)
            } else {
                0.5f
            }
        }

    val isFinished: Boolean
        get() = phase == GPhotosCopyPhase.DONE ||
                phase == GPhotosCopyPhase.SKIPPED ||
                phase == GPhotosCopyPhase.FAILED
}

data class GPhotosCopyState(
    val active: Boolean = false,
    val paused: Boolean = false,
    val items: List<GPhotosCopyItem> = emptyList()
) {
    val total: Int get() = items.size
    val finished: Int get() = items.count { it.isFinished }
    val left: Int get() = (total - finished).coerceAtLeast(0)
    val percent: Int
        get() = if (items.isEmpty()) {
            0
        } else {
            ((items.sumOf { it.fraction.toDouble() } / items.size) * 100.0).toInt().coerceIn(0, 100)
        }
    val downloading: GPhotosCopyItem? get() = items.firstOrNull { it.phase == GPhotosCopyPhase.DOWNLOADING }
    val uploading: GPhotosCopyItem? get() = items.firstOrNull { it.phase == GPhotosCopyPhase.UPLOADING }
    val currentName: String? get() = uploading?.name ?: downloading?.name
}

/**
 * Keeps one manager for the process, so a copy keeps running (and stays visible) when the
 * activity is recreated.
 */
object GPhotosTransferHolder {
    private var manager: GPhotosTransferManager? = null

    fun get(
        context: Context,
        webClient: GooglePhotosWebClient,
        accountRepository: AccountRepository,
        fileRepository: FileRepository,
        transferRepository: TransferRepository
    ): GPhotosTransferManager = manager ?: GPhotosTransferManager(
        context = context,
        webClient = webClient,
        accountRepository = accountRepository,
        fileRepository = fileRepository,
        transferRepository = transferRepository
    ).also { manager = it }
}

/**
 * Copies G-photos media into TeleDrive: downloads one item at a time into a hidden cache folder
 * while the previous download uploads to Telegram, then deletes each temp file once its upload
 * finishes.
 */
class GPhotosTransferManager(
    context: Context,
    private val webClient: GooglePhotosWebClient,
    private val accountRepository: AccountRepository,
    private val fileRepository: FileRepository,
    private val transferRepository: TransferRepository
) {
    private val context: Context = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _state = MutableStateFlow(GPhotosCopyState())
    val state: StateFlow<GPhotosCopyState> = _state.asStateFlow()

    private var job: Job? = null
    private var paused = false
    private val transferIds = mutableSetOf<String>()
    private var workDir: File? = null

    val isRunning: Boolean get() = job?.isActive == true

    fun start(
        items: List<GooglePhotosWebItem>,
        album: GooglePhotosWebAlbum?,
        targetFolderId: String?
    ): Boolean {
        if (job?.isActive == true) return false
        if (items.isEmpty() && album == null) return false
        if (accountRepository.selectedAccount.value == null) return false
        paused = false
        job = scope.launch {
            try {
                runCopy(items, album, targetFolderId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                markRemainingFailed(e.message)
            } finally {
                _state.update { it.copy(active = false, paused = false) }
            }
        }
        return true
    }

    fun togglePause() {
        paused = !paused
        _state.update { it.copy(paused = paused) }
        val ids = transferIds.toList()
        scope.launch {
            ids.forEach { id ->
                runCatching {
                    if (paused) transferRepository.pause(id) else transferRepository.resume(id)
                }
            }
        }
    }

    fun cancel() {
        val current = job ?: return
        val ids = transferIds.toList()
        transferIds.clear()
        scope.launch {
            current.cancelAndJoin()
            ids.forEach { id -> runCatching { transferRepository.cancel(id) } }
            workDir?.deleteRecursively()
            workDir = null
            _state.update { it.copy(active = false, paused = false) }
        }
    }

    private suspend fun runCopy(
        initialItems: List<GooglePhotosWebItem>,
        album: GooglePhotosWebAlbum?,
        targetFolderId: String?
    ) {
        val account = accountRepository.selectedAccount.value ?: return
        val items = if (initialItems.isNotEmpty()) {
            initialItems
        } else {
            album?.let { loadAlbumItems(account, it) } ?: emptyList()
        }
        if (items.isEmpty()) return

        val destination = if (album != null) {
            ensureAlbumFolder(targetFolderId, album.title) ?: targetFolderId
        } else {
            targetFolderId
        }

        val dir = File(context.cacheDir, HIDDEN_DIR + "/${System.currentTimeMillis()}")
            .apply { mkdirs() }
        workDir = dir

        _state.value = GPhotosCopyState(
            active = true,
            items = items.map {
                GPhotosCopyItem(
                    mediaKey = it.mediaKey,
                    name = "GPhotos_${it.mediaKey.takeLast(8)}",
                    isVideo = it.isVideo
                )
            }
        )

        // Capacity one keeps the next download running while the current item uploads.
        val channel = Channel<Pair<GooglePhotosWebItem, File>>(capacity = 1)
        coroutineScope {
            val downloader = launch {
                try {
                    for (item in items) {
                        awaitUnpaused()
                        val file = download(account, item, album, dir)
                        if (file != null) {
                            channel.send(item to file)
                        } else {
                            updateItem(item) {
                                if (it.phase == GPhotosCopyPhase.FAILED) it
                                else it.copy(phase = GPhotosCopyPhase.FAILED, error = "Download failed")
                            }
                        }
                    }
                } finally {
                    channel.close()
                }
            }
            for ((item, file) in channel) {
                awaitUnpaused()
                process(account, item, file, destination)
            }
            downloader.join()
        }
    }

    private suspend fun loadAlbumItems(
        account: GoogleAccount,
        album: GooglePhotosWebAlbum
    ): List<GooglePhotosWebItem> {
        val result = mutableListOf<GooglePhotosWebItem>()
        var pageId: String? = null
        var guard = 0
        do {
            val page = webClient.getAlbumItems(account, album.mediaKey, pageId, album.authKey)
            result += page.items
            pageId = page.nextPageId
        } while (pageId != null && guard++ < MAX_ALBUM_PAGES)
        return result
    }

    private suspend fun ensureAlbumFolder(parentId: String?, albumName: String): String? {
        val name = FileNameUtils.sanitize(albumName).ifBlank { "Album" }
        val existing = fileRepository
            .observeFolders(parentId, showHidden = true, showArchived = true)
            .first()
            .firstOrNull { it.name.equals(name, ignoreCase = true) }
        if (existing != null) return existing.id
        return when (val created = fileRepository.createFolder(parentId, name)) {
            is AppResult.Success -> created.value.id
            is AppResult.Failure -> null
        }
    }

    private suspend fun download(
        account: GoogleAccount,
        item: GooglePhotosWebItem,
        album: GooglePhotosWebAlbum?,
        dir: File
    ): File? {
        updateItem(item) { it.copy(phase = GPhotosCopyPhase.DOWNLOADING) }
        return try {
            val details = webClient.getItemDetails(
                account = account,
                mediaKey = item.mediaKey,
                albumMediaKey = album?.mediaKey,
                authKey = album?.authKey
            )
            val url = details?.downloadOriginalUrl
                ?: details?.downloadUrl
                ?: if (item.isVideo) item.streamVideoFallbackUrl() else "${item.thumbUrl}=d"
            if (url.isBlank()) return null

            val ext = if (item.isVideo) "mp4" else "jpg"
            val rawName = details?.fileName?.takeIf { it.isNotBlank() }
                ?: "GPhotos_${item.mediaKey.takeLast(8)}.$ext"
            val name = FileNameUtils.sanitize(rawName)
            val target = uniqueFile(dir, name)
            updateItem(item) { it.copy(name = name) }

            webClient.openAuthenticatedStream(account, url) { input, _, length ->
                FileOutputStream(target).use { output ->
                    val buffer = ByteArray(BUFFER_SIZE)
                    var total = 0L
                    var windowStart = System.currentTimeMillis()
                    var windowBytes = 0L
                    var lastUpdate = windowStart
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        total += read
                        windowBytes += read
                        val now = System.currentTimeMillis()
                        if (now - lastUpdate >= PROGRESS_INTERVAL_MS) {
                            val speed = if (now > windowStart) {
                                windowBytes * 1000L / (now - windowStart)
                            } else {
                                0L
                            }
                            updateItem(item) {
                                it.copy(
                                    sizeBytes = length.takeIf { value -> value > 0L } ?: total,
                                    transferredBytes = total,
                                    speedBytesPerSecond = speed
                                )
                            }
                            lastUpdate = now
                            windowStart = now
                            windowBytes = 0L
                        }
                    }
                    updateItem(item) {
                        it.copy(
                            sizeBytes = total,
                            transferredBytes = total,
                            speedBytesPerSecond = 0L
                        )
                    }
                }
            }

            val stamp = details?.timestampMs?.takeIf { it > 0L }
                ?: item.creationTimestampMs.takeIf { it > 0L }
                ?: item.timestampMs.takeIf { it > 0L }
            if (stamp != null) {
                target.setLastModified(stamp)
            }
            target
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            updateItem(item) { it.copy(phase = GPhotosCopyPhase.FAILED, error = e.message) }
            null
        }
    }

    private suspend fun process(
        account: GoogleAccount,
        item: GooglePhotosWebItem,
        file: File,
        targetFolderId: String?
    ) {
        try {
            val hash = Hashing.sha256(file)
            val matches = fileRepository.findTransferMatches(file.name, file.length(), hash)

            if (matches.any { it.folderId == targetFolderId }) {
                updateItem(item) {
                    it.copy(phase = GPhotosCopyPhase.SKIPPED, transferredBytes = it.sizeBytes)
                }
                file.delete()
                return
            }

            val elsewhere = matches.firstOrNull()
            if (elsewhere != null) {
                val result = fileRepository.copyFiles(listOf(elsewhere.id), targetFolderId)
                updateItem(item) {
                    when (result) {
                        is AppResult.Success -> it.copy(
                            phase = GPhotosCopyPhase.DONE,
                            transferredBytes = it.sizeBytes
                        )

                        is AppResult.Failure -> it.copy(
                            phase = GPhotosCopyPhase.FAILED,
                            error = result.error.toString()
                        )
                    }
                }
                file.delete()
                return
            }

            when (val imported = fileRepository.importLocalFile(file.absolutePath, targetFolderId, file.name)) {
                is AppResult.Success -> {
                    val fileId = imported.value.id
                    when (transferRepository.enqueueUpload(fileId)) {
                        is AppResult.Success -> {
                            updateItem(item) { it.copy(phase = GPhotosCopyPhase.UPLOADING) }
                            if (awaitUpload(item, fileId)) file.delete()
                        }

                        is AppResult.Failure -> updateItem(item) {
                            it.copy(phase = GPhotosCopyPhase.FAILED, error = "Could not queue upload")
                        }
                    }
                }

                is AppResult.Failure -> updateItem(item) {
                    it.copy(phase = GPhotosCopyPhase.FAILED, error = imported.error.toString())
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            updateItem(item) { it.copy(phase = GPhotosCopyPhase.FAILED, error = e.message) }
        }
    }

    private suspend fun awaitUpload(item: GooglePhotosWebItem, fileId: String): Boolean {
        while (true) {
            val task = transferRepository.latestForFile(fileId)
            if (task != null) {
                transferIds.add(task.id)
                updateItem(item) {
                    it.copy(
                        sizeBytes = task.sizeBytes.takeIf { size -> size > 0L } ?: it.sizeBytes,
                        transferredBytes = task.transferredBytes,
                        speedBytesPerSecond = task.speedBytesPerSecond
                    )
                }
                when (task.state) {
                    TransferState.COMPLETED -> {
                        transferIds.remove(task.id)
                        updateItem(item) { it.copy(phase = GPhotosCopyPhase.DONE) }
                        return true
                    }

                    TransferState.FAILED, TransferState.CANCELLED -> {
                        transferIds.remove(task.id)
                        updateItem(item) {
                            it.copy(phase = GPhotosCopyPhase.FAILED, error = task.errorMessage)
                        }
                        return false
                    }

                    else -> Unit
                }
            }
            delay(UPLOAD_POLL_MS)
        }
    }

    private suspend fun awaitUnpaused() {
        while (paused) delay(PAUSE_POLL_MS)
    }

    private fun updateItem(
        item: GooglePhotosWebItem,
        transform: (GPhotosCopyItem) -> GPhotosCopyItem
    ) {
        _state.update { state ->
            state.copy(
                items = state.items.map { row ->
                    if (row.mediaKey == item.mediaKey) transform(row) else row
                }
            )
        }
    }

    private fun markRemainingFailed(message: String?) {
        _state.update { state ->
            state.copy(
                items = state.items.map { row ->
                    if (row.isFinished) row else row.copy(
                        phase = GPhotosCopyPhase.FAILED,
                        error = message
                    )
                }
            )
        }
    }

    private fun uniqueFile(dir: File, name: String): File {
        var candidate = File(dir, name)
        if (!candidate.exists()) return candidate
        val base = name.substringBeforeLast('.', name)
        val ext = name.substringAfterLast('.', "")
        var index = 1
        while (candidate.exists()) {
            val suffix = if (ext.isBlank()) "" else ".$ext"
            candidate = File(dir, "$base ($index)$suffix")
            index++
        }
        return candidate
    }

    private companion object {
        const val HIDDEN_DIR = ".gphotos_transfer"
        const val BUFFER_SIZE = 64 * 1024
        const val PROGRESS_INTERVAL_MS = 250L
        const val UPLOAD_POLL_MS = 500L
        const val PAUSE_POLL_MS = 250L
        const val MAX_ALBUM_PAGES = 500
    }
}
