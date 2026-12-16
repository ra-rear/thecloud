package com.drdisagree.teledrive.presentation.transfer

import android.content.Context
import com.drdisagree.teledrive.core.common.AppResult
import com.drdisagree.teledrive.core.files.FileNameUtils
import com.drdisagree.teledrive.core.files.Hashing
import com.drdisagree.teledrive.domain.model.TransferState
import com.drdisagree.teledrive.domain.repository.FileRepository
import com.drdisagree.teledrive.domain.repository.TransferRepository
import com.drdisagree.teledrive.presentation.copy.GPhotosCopyHistoryEntry
import com.drdisagree.teledrive.presentation.copy.GPhotosCopyItem
import com.drdisagree.teledrive.presentation.copy.GPhotosCopyStage
import com.drdisagree.teledrive.presentation.copy.GPhotosCopyState
import com.reiux.lumen.data.model.GoogleAccount
import com.reiux.lumen.data.network.GooglePhotosWebAlbum
import com.reiux.lumen.data.network.GooglePhotosWebClient
import com.reiux.lumen.data.network.GooglePhotosWebItem
import com.reiux.lumen.data.repository.AccountRepository
import com.reiux.lumen.util.LumenLogger
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap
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

/** Thrown when a single item is cancelled; it must not cancel the whole copy. */
private class CopyItemCancelled : Exception("Item cancelled")

/**
 * Copies G-photos media into TeleDrive: downloads one item at a time into a hidden cache folder
 * while the previous download uploads to Telegram, then deletes each temp file once its upload
 * finishes. Download and upload can be paused, resumed or cancelled independently, per item too.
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
    private val pausedItems = ConcurrentHashMap.newKeySet<String>()
    private val cancelledItems = ConcurrentHashMap.newKeySet<String>()
    private val itemTransferIds = ConcurrentHashMap<String, String>()
    private val appliedTransferPause = ConcurrentHashMap<String, Boolean>()
    @Volatile private var downloadsCancelled = false
    @Volatile private var uploadsCancelled = false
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
        pausedItems.clear()
        cancelledItems.clear()
        itemTransferIds.clear()
        downloadsCancelled = false
        uploadsCancelled = false
        job = scope.launch {
            try {
                runCopy(items, album, targetFolderId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                markRemainingFailed(e.message)
            } finally {
                val snapshot = _state.value
                val historyEntry = if (snapshot.items.isNotEmpty()) {
                    GPhotosCopyHistoryEntry(
                        finishedAt = System.currentTimeMillis(),
                        total = snapshot.items.size,
                        completed = snapshot.items.count { it.uploadStage == GPhotosCopyStage.DONE },
                        skipped = snapshot.items.count { it.uploadStage == GPhotosCopyStage.SKIPPED },
                        failed = snapshot.items.count { it.isFailed }
                    )
                } else {
                    null
                }
                _state.update {
                    it.copy(
                        active = false,
                        downloadPaused = false,
                        uploadPaused = false,
                        history = if (historyEntry != null) {
                            (listOf(historyEntry) + it.history).take(MAX_HISTORY)
                        } else {
                            it.history
                        }
                    )
                }
            }
        }
        return true
    }

    fun toggleDownloadPause() {
        _state.update { it.copy(downloadPaused = !it.downloadPaused) }
    }

    fun toggleUploadPause() {
        _state.update { it.copy(uploadPaused = !it.uploadPaused) }
    }

    fun toggleAllPause() {
        _state.update {
            val pause = !(it.downloadPaused && it.uploadPaused)
            it.copy(downloadPaused = pause, uploadPaused = pause)
        }
    }

    fun cancelDownloads() {
        downloadsCancelled = true
        _state.update { state ->
            state.copy(items = state.items.map {
                if (it.downloadStage == GPhotosCopyStage.QUEUED ||
                    it.downloadStage == GPhotosCopyStage.RUNNING ||
                    it.downloadStage == GPhotosCopyStage.PAUSED
                ) {
                    it.copy(
                        downloadStage = GPhotosCopyStage.CANCELLED,
                        downloadSpeed = 0L,
                        uploadStage = if (it.uploadStage == GPhotosCopyStage.QUEUED) {
                            GPhotosCopyStage.CANCELLED
                        } else {
                            it.uploadStage
                        }
                    )
                } else {
                    it
                }
            })
        }
    }

    fun cancelUploads() {
        uploadsCancelled = true
        val ids = itemTransferIds.values.toList()
        itemTransferIds.clear()
        scope.launch { ids.forEach { id -> runCatching { transferRepository.cancel(id) } } }
        _state.update { state ->
            state.copy(items = state.items.map {
                val uploadActive = it.uploadStage == GPhotosCopyStage.QUEUED ||
                        it.uploadStage == GPhotosCopyStage.RUNNING ||
                        it.uploadStage == GPhotosCopyStage.PAUSED
                val downloadPending = it.downloadStage == GPhotosCopyStage.QUEUED ||
                        it.downloadStage == GPhotosCopyStage.PAUSED
                if (uploadActive || downloadPending) {
                    it.copy(
                        uploadStage = if (uploadActive) {
                            GPhotosCopyStage.CANCELLED
                        } else {
                            it.uploadStage
                        },
                        downloadStage = if (downloadPending) {
                            GPhotosCopyStage.CANCELLED
                        } else {
                            it.downloadStage
                        },
                        uploadSpeed = 0L
                    )
                } else {
                    it
                }
            })
        }
    }

    fun cancelAll() {
        val current = job ?: return
        val ids = itemTransferIds.values.toList()
        itemTransferIds.clear()
        scope.launch {
            current.cancelAndJoin()
            ids.forEach { id -> runCatching { transferRepository.cancel(id) } }
            workDir?.deleteRecursively()
            workDir = null
            _state.update {
                it.copy(
                    active = false,
                    downloadPaused = false,
                    uploadPaused = false,
                    items = it.items.map { row ->
                        if (row.isFinished) {
                            row
                        } else {
                            row.copy(
                                downloadStage = if (row.downloadStage.isTerminal()) {
                                    row.downloadStage
                                } else {
                                    GPhotosCopyStage.CANCELLED
                                },
                                uploadStage = if (row.uploadStage.isTerminal()) {
                                    row.uploadStage
                                } else {
                                    GPhotosCopyStage.CANCELLED
                                }
                            )
                        }
                    }
                )
            }
        }
    }

    fun toggleItemPause(mediaKey: String) {
        val nowPaused = if (pausedItems.contains(mediaKey)) {
            pausedItems.remove(mediaKey)
            false
        } else {
            pausedItems.add(mediaKey)
            true
        }
        _state.update { state ->
            state.copy(items = state.items.map { row ->
                if (row.mediaKey != mediaKey) {
                    row
                } else {
                    row.copy(
                        downloadStage = pauseStage(row.downloadStage, nowPaused),
                        uploadStage = pauseStage(row.uploadStage, nowPaused)
                    )
                }
            })
        }
    }

    fun cancelItem(mediaKey: String) {
        cancelledItems.add(mediaKey)
        val transferId = itemTransferIds.remove(mediaKey)
        if (transferId != null) {
            scope.launch { runCatching { transferRepository.cancel(transferId) } }
        }
        _state.update { state ->
            state.copy(items = state.items.map { row ->
                if (row.mediaKey != mediaKey) {
                    row
                } else {
                    row.copy(
                        downloadStage = if (row.downloadStage.isTerminal()) {
                            row.downloadStage
                        } else {
                            GPhotosCopyStage.CANCELLED
                        },
                        uploadStage = if (row.uploadStage.isTerminal()) {
                            row.uploadStage
                        } else {
                            GPhotosCopyStage.CANCELLED
                        },
                        downloadSpeed = 0L,
                        uploadSpeed = 0L
                    )
                }
            })
        }
    }

    private fun pauseStage(stage: GPhotosCopyStage, paused: Boolean): GPhotosCopyStage = when {
        paused && (stage == GPhotosCopyStage.RUNNING || stage == GPhotosCopyStage.QUEUED) ->
            GPhotosCopyStage.PAUSED

        !paused && stage == GPhotosCopyStage.PAUSED -> GPhotosCopyStage.QUEUED
        else -> stage
    }

    private fun GPhotosCopyStage.isTerminal(): Boolean =
        this == GPhotosCopyStage.DONE ||
                this == GPhotosCopyStage.SKIPPED ||
                this == GPhotosCopyStage.FAILED ||
                this == GPhotosCopyStage.CANCELLED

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

        _state.update {
            GPhotosCopyState(
                active = true,
                history = it.history,
                items = items.map { item ->
                    GPhotosCopyItem(
                        mediaKey = item.mediaKey,
                        name = "GPhotos_${item.mediaKey.takeLast(8)}",
                        isVideo = item.isVideo
                    )
                }
            )
        }

        // Capacity one keeps the next download running while the current item uploads.
        val channel = Channel<Pair<GooglePhotosWebItem, File>>(capacity = 1)
        coroutineScope {
            val downloader = launch {
                try {
                    for (item in items) {
                        if (downloadsCancelled || uploadsCancelled) break
                        try {
                            awaitDownloadAllowed(item)
                            val file = download(account, item, album, dir)
                            if (file != null) {
                                channel.send(item to file)
                            } else {
                                updateItem(item.mediaKey) {
                                    if (it.downloadStage == GPhotosCopyStage.FAILED ||
                                        it.downloadStage == GPhotosCopyStage.CANCELLED
                                    ) {
                                        it
                                    } else {
                                        it.copy(
                                            downloadStage = GPhotosCopyStage.FAILED,
                                            error = "Download failed"
                                        )
                                    }
                                }
                            }
                        } catch (_: CopyItemCancelled) {
                            updateItem(item.mediaKey) {
                                it.copy(downloadStage = GPhotosCopyStage.CANCELLED)
                            }
                        }
                    }
                } finally {
                    channel.close()
                }
            }
            for ((item, file) in channel) {
                try {
                    awaitUploadAllowed(item)
                    process(item, file, destination)
                } catch (_: CopyItemCancelled) {
                    file.delete()
                    updateItem(item.mediaKey) {
                        it.copy(uploadStage = GPhotosCopyStage.CANCELLED, uploadSpeed = 0L)
                    }
                }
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

    private fun itemPaused(mediaKey: String): Boolean = pausedItems.contains(mediaKey)

    private fun itemCancelled(mediaKey: String): Boolean = cancelledItems.contains(mediaKey)

    private suspend fun awaitDownloadAllowed(item: GooglePhotosWebItem) {
        while (!itemCancelled(item.mediaKey) &&
            (state.value.downloadPaused || itemPaused(item.mediaKey))
        ) {
            delay(PAUSE_POLL_MS)
        }
        if (itemCancelled(item.mediaKey) || downloadsCancelled) throw CopyItemCancelled()
    }

    private suspend fun awaitUploadAllowed(item: GooglePhotosWebItem) {
        while (!itemCancelled(item.mediaKey) &&
            (state.value.uploadPaused || itemPaused(item.mediaKey))
        ) {
            delay(PAUSE_POLL_MS)
        }
        if (itemCancelled(item.mediaKey) || uploadsCancelled) throw CopyItemCancelled()
    }

    private suspend fun download(
        account: GoogleAccount,
        item: GooglePhotosWebItem,
        album: GooglePhotosWebAlbum?,
        dir: File
    ): File? {
        updateItem(item.mediaKey) { it.copy(downloadStage = GPhotosCopyStage.RUNNING) }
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
            updateItem(item.mediaKey) { it.copy(name = name) }

            webClient.openAuthenticatedStream(account, url) { input, _, length ->
                FileOutputStream(target).use { output ->
                    val buffer = ByteArray(BUFFER_SIZE)
                    var total = 0L
                    var windowStart = System.currentTimeMillis()
                    var windowBytes = 0L
                    var lastUpdate = windowStart
                    while (true) {
                        if (itemCancelled(item.mediaKey) || downloadsCancelled) {
                            throw CopyItemCancelled()
                        }
                        if (state.value.downloadPaused || itemPaused(item.mediaKey)) {
                            updateItem(item.mediaKey) {
                                if (it.downloadStage == GPhotosCopyStage.RUNNING) {
                                    it.copy(
                                        downloadStage = GPhotosCopyStage.PAUSED,
                                        downloadSpeed = 0L
                                    )
                                } else {
                                    it
                                }
                            }
                            // The stream callback is not a suspend lambda, so the wait blocks
                            // this IO thread instead of delaying the coroutine.
                            while (state.value.downloadPaused || itemPaused(item.mediaKey)) {
                                if (itemCancelled(item.mediaKey) || downloadsCancelled) {
                                    throw CopyItemCancelled()
                                }
                                Thread.sleep(PAUSE_POLL_MS)
                            }
                            updateItem(item.mediaKey) {
                                if (it.downloadStage == GPhotosCopyStage.PAUSED) {
                                    it.copy(downloadStage = GPhotosCopyStage.RUNNING)
                                } else {
                                    it
                                }
                            }
                        }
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
                            updateItem(item.mediaKey) {
                                it.copy(
                                    downloadTotal = length.takeIf { value -> value > 0L } ?: total,
                                    downloadBytes = total,
                                    downloadSpeed = speed
                                )
                            }
                            lastUpdate = now
                            windowStart = now
                            windowBytes = 0L
                        }
                    }
                    updateItem(item.mediaKey) {
                        it.copy(
                            downloadStage = GPhotosCopyStage.DONE,
                            downloadTotal = total,
                            downloadBytes = total,
                            downloadSpeed = 0L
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
        } catch (e: CopyItemCancelled) {
            updateItem(item.mediaKey) {
                it.copy(downloadStage = GPhotosCopyStage.CANCELLED, downloadSpeed = 0L)
            }
            null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            updateItem(item.mediaKey) {
                it.copy(downloadStage = GPhotosCopyStage.FAILED, error = e.message)
            }
            null
        }
    }

    private suspend fun process(
        item: GooglePhotosWebItem,
        file: File,
        targetFolderId: String?
    ) {
        try {
            updateItem(item.mediaKey) { it.copy(uploadStage = GPhotosCopyStage.RUNNING) }
            val hash = Hashing.sha256(file)
            val matches = fileRepository.findTransferMatches(file.name, file.length(), hash)

            if (matches.any { it.folderId == targetFolderId }) {
                updateItem(item.mediaKey) {
                    it.copy(
                        uploadStage = GPhotosCopyStage.SKIPPED,
                        uploadBytes = it.uploadTotal,
                        uploadSpeed = 0L
                    )
                }
                file.delete()
                return
            }

            val elsewhere = matches.firstOrNull()
            if (elsewhere != null) {
                val result = fileRepository.copyFiles(listOf(elsewhere.id), targetFolderId)
                updateItem(item.mediaKey) {
                    when (result) {
                        is AppResult.Success -> it.copy(uploadStage = GPhotosCopyStage.DONE)
                        is AppResult.Failure -> it.copy(
                            uploadStage = GPhotosCopyStage.FAILED,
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
                            if (!awaitUpload(item, fileId)) {
                                return
                            }
                            file.delete()
                        }

                        is AppResult.Failure -> updateItem(item.mediaKey) {
                            it.copy(
                                uploadStage = GPhotosCopyStage.FAILED,
                                error = "Could not queue upload"
                            )
                        }
                    }
                }

                is AppResult.Failure -> updateItem(item.mediaKey) {
                    it.copy(
                        uploadStage = GPhotosCopyStage.FAILED,
                        error = imported.error.toString()
                    )
                }
            }
        } catch (e: CopyItemCancelled) {
            throw e
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            updateItem(item.mediaKey) {
                it.copy(uploadStage = GPhotosCopyStage.FAILED, error = e.message)
            }
        }
    }

    private suspend fun awaitUpload(item: GooglePhotosWebItem, fileId: String): Boolean {
        var lastBytes = -1L
        var lastProgressAt = System.currentTimeMillis()
        var retried = false
        while (true) {
            if (uploadsCancelled || itemCancelled(item.mediaKey)) {
                updateItem(item.mediaKey) {
                    it.copy(uploadStage = GPhotosCopyStage.CANCELLED, uploadSpeed = 0L)
                }
                return false
            }
            val task = transferRepository.latestForFile(fileId)
            if (task != null) {
                itemTransferIds[item.mediaKey] = task.id
                val wantPaused = state.value.uploadPaused || itemPaused(item.mediaKey)
                updateItem(item.mediaKey) {
                    it.copy(
                        uploadStage = when {
                            wantPaused && it.uploadStage == GPhotosCopyStage.RUNNING ->
                                GPhotosCopyStage.PAUSED

                            !wantPaused && it.uploadStage == GPhotosCopyStage.PAUSED ->
                                GPhotosCopyStage.RUNNING

                            else -> it.uploadStage
                        },
                        uploadTotal = task.sizeBytes.takeIf { size -> size > 0L } ?: it.uploadTotal,
                        uploadBytes = task.transferredBytes,
                        uploadSpeed = task.speedBytesPerSecond,
                        uploadStateLabel = task.state.name
                    )
                }
                if (appliedTransferPause[task.id] != wantPaused) {
                    appliedTransferPause[task.id] = wantPaused
                    runCatching {
                        if (wantPaused) {
                            transferRepository.pause(task.id)
                        } else {
                            transferRepository.resume(task.id)
                        }
                    }
                }

                // If the transfer was paused from outside (queue pause, worker restart),
                // resume it unless the copy itself is paused.
                if (!wantPaused && task.state == TransferState.PAUSED) {
                    runCatching { transferRepository.resume(task.id) }
                }

                // A transfer that stops moving (stuck upload, blocked account, ...) must not
                // freeze the whole copy: re-queue it once, then fail the item.
                val now = System.currentTimeMillis()
                if (task.transferredBytes > lastBytes) {
                    lastBytes = task.transferredBytes
                    lastProgressAt = now
                } else if (!wantPaused) {
                    val limit = if (task.state == TransferState.RUNNING) {
                        STALL_RUNNING_TIMEOUT_MS
                    } else {
                        STALL_QUEUED_TIMEOUT_MS
                    }
                    if (now - lastProgressAt > limit) {
                        if (!retried) {
                            retried = true
                            lastProgressAt = now
                            LumenLogger.w("CopyItem") {
                                "No progress for ${limit}ms, re-queueing ${task.id}"
                            }
                            runCatching { transferRepository.cancel(task.id) }
                            appliedTransferPause.remove(task.id)
                            itemTransferIds.remove(item.mediaKey)
                            updateItem(item.mediaKey) {
                                it.copy(
                                    uploadStage = GPhotosCopyStage.QUEUED,
                                    uploadBytes = 0L,
                                    uploadSpeed = 0L
                                )
                            }
                            if (transferRepository.enqueueUpload(fileId) is AppResult.Failure) {
                                updateItem(item.mediaKey) {
                                    it.copy(
                                        uploadStage = GPhotosCopyStage.FAILED,
                                        error = "Could not re-queue upload"
                                    )
                                }
                                return false
                            }
                        } else {
                            LumenLogger.w("CopyItem") {
                                "Upload stalled again, giving up on ${task.id}"
                            }
                            runCatching { transferRepository.cancel(task.id) }
                            updateItem(item.mediaKey) {
                                it.copy(
                                    uploadStage = GPhotosCopyStage.FAILED,
                                    uploadSpeed = 0L,
                                    error = "Upload stalled"
                                )
                            }
                            return false
                        }
                    }
                }
                when (task.state) {
                    TransferState.COMPLETED -> {
                        itemTransferIds.remove(item.mediaKey)
                        appliedTransferPause.remove(task.id)
                        updateItem(item.mediaKey) {
                            it.copy(
                                uploadStage = GPhotosCopyStage.DONE,
                                uploadSpeed = 0L
                            )
                        }
                        return true
                    }

                    TransferState.FAILED, TransferState.CANCELLED -> {
                        itemTransferIds.remove(item.mediaKey)
                        appliedTransferPause.remove(task.id)
                        updateItem(item.mediaKey) {
                            it.copy(
                                uploadStage = GPhotosCopyStage.FAILED,
                                uploadSpeed = 0L,
                                error = task.errorMessage
                            )
                        }
                        return false
                    }

                    else -> Unit
                }
            }
            delay(UPLOAD_POLL_MS)
        }
    }

    private fun updateItem(
        mediaKey: String,
        transform: (GPhotosCopyItem) -> GPhotosCopyItem
    ) {
        _state.update { state ->
            state.copy(
                items = state.items.map { row ->
                    if (row.mediaKey == mediaKey) transform(row) else row
                }
            )
        }
    }

    private fun markRemainingFailed(message: String?) {
        _state.update { state ->
            state.copy(
                items = state.items.map { row ->
                    if (row.isFinished) {
                        row
                    } else {
                        row.copy(
                            downloadStage = if (row.downloadStage.isTerminal()) {
                                row.downloadStage
                            } else {
                                GPhotosCopyStage.FAILED
                            },
                            uploadStage = if (row.uploadStage.isTerminal()) {
                                row.uploadStage
                            } else {
                                GPhotosCopyStage.FAILED
                            },
                            error = message
                        )
                    }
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
        const val MAX_HISTORY = 20
        // Telegram can throttle a burst of uploads; only step in when nothing moves for a
        // long time, and only re-queue once.
        const val STALL_RUNNING_TIMEOUT_MS = 300_000L
        const val STALL_QUEUED_TIMEOUT_MS = 180_000L
    }
}
