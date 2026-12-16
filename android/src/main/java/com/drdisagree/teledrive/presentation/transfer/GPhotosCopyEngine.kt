package com.drdisagree.teledrive.presentation.transfer

import android.content.Context
import com.drdisagree.teledrive.core.common.AppResult
import com.drdisagree.teledrive.core.files.FileNameUtils
import com.drdisagree.teledrive.core.files.Hashing
import com.drdisagree.teledrive.core.transfer.TransferScheduler
import com.drdisagree.teledrive.domain.model.TransferState
import com.drdisagree.teledrive.domain.repository.FileRepository
import com.drdisagree.teledrive.domain.repository.SettingsRepository
import com.drdisagree.teledrive.domain.repository.TransferRepository
import com.drdisagree.teledrive.presentation.copy.CopyHistoryUi
import com.drdisagree.teledrive.presentation.copy.CopyItemUi
import com.drdisagree.teledrive.presentation.copy.CopyRunUi
import com.drdisagree.teledrive.presentation.copy.CopyStage
import com.drdisagree.teledrive.presentation.copy.GPhotosCopyUiState
import com.reiux.lumen.data.model.GoogleAccount
import com.reiux.lumen.data.network.GooglePhotosWebAlbum
import com.reiux.lumen.data.network.GooglePhotosWebClient
import com.reiux.lumen.data.network.GooglePhotosWebItem
import com.reiux.lumen.data.repository.AccountRepository
import com.reiux.lumen.util.LumenLogger
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** What the G-photos UI asked to copy: a selection, or a whole album (items empty). */
data class GPhotosCopyRequest(
    val items: List<GooglePhotosWebItem>,
    val album: GooglePhotosWebAlbum?
)

/**
 * Keeps one engine per process so a copy keeps running (and stays visible) when the activity is
 * recreated.
 */
object GPhotosCopyHolder {
    @Volatile
    private var engine: GPhotosCopyEngine? = null

    fun get(
        context: Context,
        webClient: GooglePhotosWebClient,
        accountRepository: AccountRepository,
        fileRepository: FileRepository,
        transferRepository: TransferRepository,
        transferScheduler: TransferScheduler,
        settingsRepository: SettingsRepository
    ): GPhotosCopyEngine = engine ?: GPhotosCopyEngine(
        context = context.applicationContext,
        webClient = webClient,
        accountRepository = accountRepository,
        fileRepository = fileRepository,
        transferRepository = transferRepository,
        transferScheduler = transferScheduler,
        settingsRepository = settingsRepository
    ).also { engine = it }
}

/** Thrown when one item is cancelled; it must not cancel the whole copy. */
private class CopyItemCancelled : Exception("Item cancelled")

/**
 * Copies G-photos media into TeleDrive:
 *
 * 1. download the original (photo or video) from G-photos into a hidden cache folder,
 * 2. import it into TeleDrive and queue the Telegram upload through the transfer queue,
 * 3. delete the temp file once the upload finishes.
 *
 * Downloads and uploads overlap: the next item downloads while the previous one uploads (a
 * capacity-1 channel). The run folder is deleted when the run ends, and stale run folders left
 * behind by a killed process are pruned on the next start.
 */
class GPhotosCopyEngine(
    context: Context,
    private val webClient: GooglePhotosWebClient,
    private val accountRepository: AccountRepository,
    private val fileRepository: FileRepository,
    private val transferRepository: TransferRepository,
    private val transferScheduler: TransferScheduler,
    private val settingsRepository: SettingsRepository
) {
    private val context: Context = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _state = MutableStateFlow(GPhotosCopyUiState())
    val state: StateFlow<GPhotosCopyUiState> = _state.asStateFlow()

    private var job: Job? = null
    private var runDir: File? = null
    private var nextRunId = 1L

    @Volatile private var paused = false
    @Volatile private var cancelled = false
    private val cancelledItems = ConcurrentHashMap.newKeySet<String>()
    private val itemTransferIds = ConcurrentHashMap<String, String>()

    val isRunning: Boolean get() = job?.isActive == true

    fun start(
        request: GPhotosCopyRequest,
        targetFolderId: String?,
        targetFolderName: String?
    ): Boolean {
        if (isRunning) return false
        if (request.items.isEmpty() && request.album == null) return false
        val account = accountRepository.selectedAccount.value ?: return false
        paused = false
        cancelled = false
        cancelledItems.clear()
        itemTransferIds.clear()
        val runId = nextRunId++
        job = scope.launch {
            try {
                run(account, request, targetFolderId, targetFolderName, runId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                LumenLogger.w(TAG) { "G-photos copy failed: ${e.message}" }
                markRemainingFailed(e.message ?: "Copy failed")
            } finally {
                finishRun()
            }
        }
        return true
    }

    fun togglePause() {
        paused = !paused
        _state.update { it.copy(run = it.run?.copy(paused = paused)) }
    }

    fun cancel() {
        if (!isRunning) return
        cancelled = true
        val ids = itemTransferIds.values.toList()
        itemTransferIds.clear()
        scope.launch { ids.forEach { id -> runCatching { transferRepository.cancel(id) } } }
        job?.cancel()
    }

    fun cancelItem(key: String) {
        cancelledItems.add(key)
        itemTransferIds.remove(key)?.let { id ->
            scope.launch { runCatching { transferRepository.cancel(id) } }
        }
        updateItem(key) { row ->
            row.copy(
                downloadStage = if (row.downloadStage.isTerminal) row.downloadStage else CopyStage.CANCELLED,
                uploadStage = if (row.uploadStage.isTerminal) row.uploadStage else CopyStage.CANCELLED,
                downloadSpeed = 0L,
                uploadSpeed = 0L
            )
        }
    }

    /** Hides a finished run; ignored while a copy is still active. */
    fun dismissRun() {
        if (isRunning) return
        _state.update { it.copy(run = null) }
    }

    // ---------------------------------------------------------------------------------------
    // Pipeline
    // ---------------------------------------------------------------------------------------

    private suspend fun run(
        account: GoogleAccount,
        request: GPhotosCopyRequest,
        targetFolderId: String?,
        targetFolderName: String?,
        runId: Long
    ) {
        pruneStaleRuns()

        val items = if (request.items.isNotEmpty()) {
            request.items
        } else {
            request.album?.let { loadAlbumItems(account, it) } ?: emptyList()
        }
        if (items.isEmpty()) return

        val album = request.album
        val wholeAlbum = request.items.isEmpty()
        val destinationId = if (wholeAlbum && album != null) {
            ensureAlbumFolder(targetFolderId, album.title) ?: targetFolderId
        } else {
            targetFolderId
        }
        val destinationName = when {
            album == null -> targetFolderName
            !wholeAlbum -> targetFolderName
            targetFolderName == null -> album.title
            else -> "$targetFolderName / ${album.title}"
        }

        val dir = File(
            File(context.cacheDir, ROOT_DIR),
            System.currentTimeMillis().toString()
        ).apply { mkdirs() }
        runDir = dir

        _state.update {
            it.copy(
                run = CopyRunUi(
                    id = runId,
                    active = true,
                    destination = destinationName,
                    startedAt = System.currentTimeMillis(),
                    items = items.map { item ->
                        CopyItemUi(
                            key = item.mediaKey,
                            name = fallbackName(item),
                            isVideo = item.isVideo
                        )
                    }
                )
            )
        }

        // Capacity one keeps the next download running while the current item uploads.
        val channel = Channel<Pair<GooglePhotosWebItem, File>>(capacity = 1)
        coroutineScope {
            val downloader = launch {
                try {
                    for (item in items) {
                        if (cancelled) break
                        try {
                            awaitAllowed(item.mediaKey)
                            val file = download(account, item, album, dir, destinationId)
                            if (file != null) {
                                channel.send(item to file)
                            } else {
                                updateItem(item.mediaKey) {
                                    if (it.isFinished) {
                                        it
                                    } else {
                                        it.copy(
                                            downloadStage = CopyStage.FAILED,
                                            error = "Download failed"
                                        )
                                    }
                                }
                            }
                        } catch (_: CopyItemCancelled) {
                            updateItem(item.mediaKey) {
                                it.copy(
                                    downloadStage = if (it.downloadStage.isTerminal) {
                                        it.downloadStage
                                    } else {
                                        CopyStage.CANCELLED
                                    }
                                )
                            }
                        }
                    }
                } finally {
                    channel.close()
                }
            }
            for ((item, file) in channel) {
                try {
                    awaitAllowed(item.mediaKey)
                    upload(item, file, destinationId)
                } catch (_: CopyItemCancelled) {
                    file.delete()
                    updateItem(item.mediaKey) {
                        it.copy(
                            uploadStage = if (it.uploadStage.isTerminal) {
                                it.uploadStage
                            } else {
                                CopyStage.CANCELLED
                            },
                            uploadSpeed = 0L
                        )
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

    /** Where an already-stored copy of a file was found. */
    private sealed interface Existing {
        data object InDestination : Existing
        data class Elsewhere(val fileId: String) : Existing
    }

    private suspend fun findExisting(
        name: String,
        sizeBytes: Long,
        contentHash: String?,
        destinationId: String?
    ): Existing? {
        val matches = fileRepository.findTransferMatches(name, sizeBytes, contentHash)
        if (matches.any { it.folderId == destinationId }) return Existing.InDestination
        val elsewhere = matches.firstOrNull() ?: return null
        return Existing.Elsewhere(elsewhere.id)
    }

    /** Copies a stored file into the destination through TeleDrive's own copy feature. */
    private suspend fun copyExisting(
        item: GooglePhotosWebItem,
        sourceId: String,
        destinationId: String?
    ): Boolean = when (val copied = fileRepository.copyFiles(listOf(sourceId), destinationId)) {
        is AppResult.Success -> {
            updateItem(item.mediaKey) {
                it.copy(
                    downloadStage = CopyStage.SKIPPED,
                    uploadStage = CopyStage.COMPLETED,
                    uploadSpeed = 0L,
                    error = null
                )
            }
            true
        }

        is AppResult.Failure -> {
            LumenLogger.w(TAG) { "Server-side copy failed: ${copied.error}" }
            updateItem(item.mediaKey) { it.copy(error = copied.error.toString()) }
            false
        }
    }

    private fun markSkipped(item: GooglePhotosWebItem) {
        updateItem(item.mediaKey) {
            it.copy(
                downloadStage = CopyStage.SKIPPED,
                uploadStage = CopyStage.SKIPPED,
                uploadSpeed = 0L,
                error = null
            )
        }
    }

    /** G-photos has no name for every item; a date-based name reads and sorts better than a key tail. */
    private fun fallbackName(item: GooglePhotosWebItem): String {
        val stamp = item.creationTimestampMs.takeIf { it > 0L } ?: item.timestampMs
        val ext = if (item.isVideo) "mp4" else "jpg"
        if (stamp <= 0L) return "GPhotos_${item.mediaKey.takeLast(8)}.$ext"
        val formatted = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date(stamp))
        return "GPhotos_$formatted.$ext"
    }

    private suspend fun download(
        account: GoogleAccount,
        item: GooglePhotosWebItem,
        album: GooglePhotosWebAlbum?,
        dir: File,
        destinationId: String?
    ): File? {
        updateItem(item.mediaKey) { it.copy(downloadStage = CopyStage.DOWNLOADING) }
        var target: File? = null
        try {
            val details = webClient.getItemDetails(
                account = account,
                mediaKey = item.mediaKey,
                albumMediaKey = album?.mediaKey,
                authKey = album?.authKey
            )

            // The original name and size are known before any bytes move: if the drive already
            // holds this file, skip it or copy it server-side instead of downloading it.
            val detailsName = details?.fileName
                ?.takeIf { it.isNotBlank() }
                ?.let(FileNameUtils::sanitize)
            val detailsSize = details?.sizeBytes?.takeIf { it > 0L }
            if (detailsName != null && detailsSize != null) {
                when (val existing = findExisting(detailsName, detailsSize, null, destinationId)) {
                    Existing.InDestination -> {
                        markSkipped(item)
                        return null
                    }

                    is Existing.Elsewhere -> if (copyExisting(item, existing.fileId, destinationId)) {
                        return null
                    }

                    null -> Unit
                }
            }

            val url = details?.downloadOriginalUrl
                ?: details?.downloadUrl
                ?: if (item.isVideo) {
                    item.streamVideoFallbackUrl()
                } else {
                    item.thumbUrl.takeIf { it.isNotBlank() }?.let { "$it=d" }.orEmpty()
                }
            if (url.isBlank()) throw IllegalStateException("No download URL")

            val file = webClient.openAuthenticatedDownload(account, url) { input, _, length, headerName ->
                // The response's Content-Disposition carries the original name; the
                // metadata RPC does not always have one.
                val rawName = detailsName
                    ?: headerName?.takeIf { it.isNotBlank() }?.let(FileNameUtils::sanitize)
                    ?: fallbackName(item)
                val targetFile = File(
                    dir,
                    FileNameUtils.uniqueName(rawName) { File(dir, it).exists() }
                )
                target = targetFile
                updateItem(item.mediaKey) { it.copy(name = targetFile.name) }

                FileOutputStream(targetFile).use { output ->
                    val buffer = ByteArray(BUFFER_SIZE)
                    var total = 0L
                    var windowStart = System.currentTimeMillis()
                    var windowBytes = 0L
                    var lastUpdate = 0L
                    while (true) {
                        awaitStreamAllowed(item.mediaKey)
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
                                    downloadedBytes = total,
                                    downloadTotal = length.takeIf { len -> len > 0L } ?: total,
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
                            downloadStage = CopyStage.COMPLETED,
                            downloadedBytes = total,
                            downloadTotal = total,
                            downloadSpeed = 0L
                        )
                    }
                }
                targetFile
            }

            val stamp = details?.timestampMs?.takeIf { it > 0L }
                ?: item.creationTimestampMs.takeIf { it > 0L }
                ?: item.timestampMs.takeIf { it > 0L }
            if (stamp != null) file.setLastModified(stamp)
            return file
        } catch (e: CopyItemCancelled) {
            target?.delete()
            updateItem(item.mediaKey) {
                it.copy(
                    downloadStage = if (it.downloadStage.isTerminal) {
                        it.downloadStage
                    } else {
                        CopyStage.CANCELLED
                    },
                    downloadSpeed = 0L
                )
            }
            return null
        } catch (e: CancellationException) {
            target?.delete()
            throw e
        } catch (e: Exception) {
            target?.delete()
            updateItem(item.mediaKey) {
                it.copy(
                    downloadStage = if (it.downloadStage.isTerminal) {
                        it.downloadStage
                    } else {
                        CopyStage.FAILED
                    },
                    downloadSpeed = 0L,
                    error = e.message ?: "Download failed"
                )
            }
            return null
        }
    }

    private suspend fun upload(
        item: GooglePhotosWebItem,
        file: File,
        folderId: String?
    ) {
        updateItem(item.mediaKey) { it.copy(uploadStage = CopyStage.UPLOADING) }
        try {
            // Authoritative duplicate check once the bytes are local: the content hash can't
            // collide, so a match here is the same file.
            val hash = Hashing.sha256(file)
            when (val existing = findExisting(file.name, file.length(), hash, folderId)) {
                Existing.InDestination -> {
                    file.delete()
                    updateItem(item.mediaKey) {
                        it.copy(
                            uploadStage = CopyStage.SKIPPED,
                            uploadedBytes = it.uploadTotal,
                            uploadSpeed = 0L
                        )
                    }
                    return
                }

                is Existing.Elsewhere -> if (copyExisting(item, existing.fileId, folderId)) {
                    file.delete()
                    return
                }

                null -> Unit
            }

            when (val imported = fileRepository.importLocalFile(
                localPath = file.absolutePath,
                folderId = folderId,
                displayName = file.name
            )) {
                is AppResult.Success -> {
                    val fileId = imported.value.id
                    when (transferRepository.enqueueUpload(fileId)) {
                        is AppResult.Success -> when (val outcome = awaitTransfer(item, fileId)) {
                            UploadOutcome.Completed -> {
                                file.delete()
                                updateItem(item.mediaKey) {
                                    it.copy(uploadStage = CopyStage.COMPLETED, uploadSpeed = 0L)
                                }
                            }

                            UploadOutcome.Cancelled -> {
                                file.delete()
                                updateItem(item.mediaKey) {
                                    it.copy(uploadStage = CopyStage.CANCELLED, uploadSpeed = 0L)
                                }
                            }

                            is UploadOutcome.Failed -> updateItem(item.mediaKey) {
                                it.copy(
                                    uploadStage = CopyStage.FAILED,
                                    uploadSpeed = 0L,
                                    error = outcome.message
                                )
                            }
                        }

                        is AppResult.Failure -> updateItem(item.mediaKey) {
                            it.copy(uploadStage = CopyStage.FAILED, error = "Could not queue upload")
                        }
                    }
                }

                is AppResult.Failure -> updateItem(item.mediaKey) {
                    it.copy(uploadStage = CopyStage.FAILED, error = imported.error.toString())
                }
            }
        } catch (e: CopyItemCancelled) {
            throw e
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            updateItem(item.mediaKey) {
                it.copy(uploadStage = CopyStage.FAILED, error = e.message ?: "Upload failed")
            }
        }
    }

    private sealed interface UploadOutcome {
        data object Completed : UploadOutcome
        data object Cancelled : UploadOutcome
        data class Failed(val message: String?) : UploadOutcome
    }

    /**
     * Follows the queued transfer until it reaches a terminal state. A transfer that stops
     * moving (Telegram throttling, blocked account, ...) is re-queued once, then failed - it
     * must never freeze the whole copy.
     */
    private suspend fun awaitTransfer(
        item: GooglePhotosWebItem,
        fileId: String
    ): UploadOutcome {
        val startedAt = System.currentTimeMillis()
        var lastBytes = -1L
        var lastProgressAt = startedAt
        var retried = false
        var ignoredTaskId: String? = null
        var sawTask = false
        var kicks = 0
        var requeues = 0
        var healing = false
        while (true) {
            if (cancelled || cancelledItems.contains(item.mediaKey)) {
                itemTransferIds.remove(item.mediaKey)?.let { id ->
                    runCatching { transferRepository.cancel(id) }
                }
                return UploadOutcome.Cancelled
            }

            val task = transferRepository.latestForFile(fileId)
            if (task != null && task.id != ignoredTaskId) {
                sawTask = true
                itemTransferIds[item.mediaKey] = task.id
                val wantPaused = paused
                updateItem(item.mediaKey) { row ->
                    row.copy(
                        uploadStage = when {
                            wantPaused && row.uploadStage == CopyStage.UPLOADING -> CopyStage.PAUSED
                            !wantPaused && row.uploadStage == CopyStage.PAUSED -> CopyStage.UPLOADING
                            else -> row.uploadStage
                        },
                        uploadedBytes = task.transferredBytes,
                        uploadTotal = task.sizeBytes.takeIf { it > 0L } ?: row.uploadTotal,
                        uploadSpeed = task.speedBytesPerSecond,
                        uploadState = task.state.name
                    )
                }
                if (wantPaused && task.state != TransferState.PAUSED) {
                    runCatching { transferRepository.pause(task.id) }
                }
                if (!wantPaused && task.state == TransferState.PAUSED) {
                    runCatching { transferRepository.resume(task.id) }
                    runCatching { transferScheduler.kick(allowMetered()) }
                }

                when (task.state) {
                    TransferState.COMPLETED -> {
                        itemTransferIds.remove(item.mediaKey)
                        return UploadOutcome.Completed
                    }

                    TransferState.FAILED -> {
                        itemTransferIds.remove(item.mediaKey)
                        return UploadOutcome.Failed(task.errorMessage ?: "Upload failed")
                    }

                    TransferState.CANCELLED -> {
                        itemTransferIds.remove(item.mediaKey)
                        // A forced worker restart cancels the running transfer; that is our
                        // own doing, so queue it again instead of failing the item.
                        if (healing && !cancelled && requeues < MAX_HEAL_REQUEUES) {
                            healing = false
                            requeues++
                            LumenLogger.w(TAG) {
                                "Upload ${task.id} was cancelled by the restart, re-queueing"
                            }
                            if (transferRepository.enqueueUpload(fileId) is AppResult.Failure) {
                                return UploadOutcome.Failed("Could not re-queue upload")
                            }
                            lastBytes = -1L
                            lastProgressAt = System.currentTimeMillis()
                            kicks = 0
                        } else {
                            return UploadOutcome.Cancelled
                        }
                    }

                    else -> Unit
                }

                val now = System.currentTimeMillis()
                if (task.transferredBytes > lastBytes) {
                    lastBytes = task.transferredBytes
                    lastProgressAt = now
                    kicks = 0
                } else if (!wantPaused) {
                    // A queued row that nothing claims means the transfer worker chain is dead
                    // or waiting on a constraint. Nudge it, then keep forcing a fresh worker.
                    val idle = now - lastProgressAt
                    if (idle > NUDGE_KICK_AFTER_MS) {
                        val wanted = 1 + ((idle - NUDGE_KICK_AFTER_MS) / KICK_INTERVAL_MS).toInt()
                        if (wanted > kicks) {
                            kicks = wanted
                            if (kicks == 1) {
                                LumenLogger.w(TAG) {
                                    "Upload ${task.id} idle, nudging the transfer worker"
                                }
                                runCatching { transferScheduler.kick(allowMetered()) }
                            } else {
                                healing = true
                                LumenLogger.w(TAG) {
                                    "Upload ${task.id} still idle, restarting the transfer worker"
                                }
                                runCatching { transferScheduler.rekick(allowMetered()) }
                            }
                        }
                    }

                    val limit = if (task.state == TransferState.RUNNING) {
                        STALL_RUNNING_TIMEOUT_MS
                    } else {
                        STALL_QUEUED_TIMEOUT_MS
                    }
                    if (idle > limit) {
                        if (!retried) {
                            retried = true
                            kicks = 0
                            healing = false
                            lastProgressAt = now
                            lastBytes = -1L
                            LumenLogger.w(TAG) {
                                "Upload ${task.id} made no progress, re-queueing"
                            }
                            runCatching { transferRepository.cancel(task.id) }
                            ignoredTaskId = task.id
                            itemTransferIds.remove(item.mediaKey)
                            updateItem(item.mediaKey) {
                                it.copy(
                                    uploadStage = CopyStage.QUEUED,
                                    uploadedBytes = 0L,
                                    uploadSpeed = 0L
                                )
                            }
                            if (transferRepository.enqueueUpload(fileId) is AppResult.Failure) {
                                return UploadOutcome.Failed("Could not re-queue upload")
                            }
                            runCatching { transferScheduler.kick(allowMetered()) }
                        } else {
                            LumenLogger.w(TAG) { "Upload ${task.id} stalled again, giving up" }
                            runCatching { transferRepository.cancel(task.id) }
                            return UploadOutcome.Failed(
                                if (task.state == TransferState.QUEUED) {
                                    "Upload stuck in queue - check your network and transfer settings"
                                } else {
                                    "Upload stalled"
                                }
                            )
                        }
                    }
                }
            } else if (!sawTask && System.currentTimeMillis() - startedAt > FIRST_TASK_TIMEOUT_MS) {
                return UploadOutcome.Failed("Upload did not start")
            }
            delay(UPLOAD_POLL_MS)
        }
    }

    private suspend fun allowMetered(): Boolean =
        settingsRepository.preferences.first().allowMeteredTransfers

    // ---------------------------------------------------------------------------------------
    // Pause / cancel gates
    // ---------------------------------------------------------------------------------------

    /** Suspends before a download or upload step while the run (or item) is paused. */
    private suspend fun awaitAllowed(key: String) {
        while (!cancelled && !cancelledItems.contains(key) && paused) {
            delay(PAUSE_POLL_MS)
        }
        if (cancelled || cancelledItems.contains(key)) throw CopyItemCancelled()
    }

    /**
     * The stream callback is not a suspend lambda, so a pause blocks this IO thread instead of
     * delaying the coroutine.
     */
    private fun awaitStreamAllowed(key: String) {
        while (!cancelled && !cancelledItems.contains(key) && paused) {
            updateItem(key) {
                if (it.downloadStage == CopyStage.DOWNLOADING) {
                    it.copy(downloadStage = CopyStage.PAUSED, downloadSpeed = 0L)
                } else {
                    it
                }
            }
            Thread.sleep(PAUSE_POLL_MS)
        }
        updateItem(key) {
            if (it.downloadStage == CopyStage.PAUSED) {
                it.copy(downloadStage = CopyStage.DOWNLOADING)
            } else {
                it
            }
        }
        if (cancelled || cancelledItems.contains(key)) throw CopyItemCancelled()
    }

    // ---------------------------------------------------------------------------------------
    // Cleanup
    // ---------------------------------------------------------------------------------------

    private suspend fun finishRun() {
        withContext(NonCancellable) {
            itemTransferIds.values.toList().forEach { id ->
                runCatching { transferRepository.cancel(id) }
            }
            itemTransferIds.clear()
            cleanupRunDir()
            val finishedAt = System.currentTimeMillis()
            _state.update { state ->
                val run = state.run ?: return@update state
                val finalItems = run.items.map { row ->
                    row.copy(
                        downloadStage = if (row.downloadStage.isTerminal ||
                            row.downloadStage == CopyStage.COMPLETED
                        ) {
                            row.downloadStage
                        } else {
                            CopyStage.CANCELLED
                        },
                        uploadStage = if (row.uploadStage.isTerminal) {
                            row.uploadStage
                        } else {
                            CopyStage.CANCELLED
                        },
                        downloadSpeed = 0L,
                        uploadSpeed = 0L
                    )
                }
                val finished = run.copy(
                    active = false,
                    paused = false,
                    finishedAt = finishedAt,
                    items = finalItems
                )
                val history = CopyHistoryUi(
                    finishedAt = finishedAt,
                    total = finished.total,
                    completed = finished.completed,
                    skipped = finished.skipped,
                    failed = finished.failed,
                    destination = finished.destination
                )
                state.copy(
                    run = finished,
                    history = (listOf(history) + state.history).take(MAX_HISTORY)
                )
            }
            paused = false
            cancelled = false
            cancelledItems.clear()
        }
    }

    /**
     * Deletes the run folder. Failed uploads keep their source file so the transfer can be
     * retried from the transfers screen; such a folder is pruned later as stale.
     */
    private fun cleanupRunDir() {
        val dir = runDir ?: return
        runDir = null
        val keepForRetry = _state.value.run?.items?.any {
            it.uploadStage == CopyStage.FAILED
        } == true
        if (keepForRetry) {
            LumenLogger.w(TAG) { "Keeping $dir so failed uploads can be retried" }
        } else {
            dir.deleteRecursively()
        }
    }

    /** Removes run folders left behind by a process that was killed mid-copy. */
    private fun pruneStaleRuns() {
        val root = File(context.cacheDir, ROOT_DIR)
        val cutoff = System.currentTimeMillis() - STALE_RUN_MS
        root.listFiles()?.forEach { child ->
            if (child.lastModified() < cutoff) {
                runCatching { child.deleteRecursively() }
            }
        }
    }

    // ---------------------------------------------------------------------------------------
    // State helpers
    // ---------------------------------------------------------------------------------------

    private fun updateItem(key: String, transform: (CopyItemUi) -> CopyItemUi) {
        _state.update { state ->
            val run = state.run ?: return@update state
            if (run.items.none { it.key == key }) return@update state
            state.copy(
                run = run.copy(items = run.items.map { row ->
                    if (row.key == key) transform(row) else row
                })
            )
        }
    }

    private fun markRemainingFailed(message: String) {
        _state.update { state ->
            val run = state.run ?: return@update state
            state.copy(
                run = run.copy(items = run.items.map { row ->
                    if (row.isFinished) {
                        row
                    } else {
                        row.copy(
                            downloadStage = if (row.downloadStage.isTerminal) {
                                row.downloadStage
                            } else {
                                CopyStage.FAILED
                            },
                            uploadStage = if (row.uploadStage.isTerminal) {
                                row.uploadStage
                            } else {
                                CopyStage.FAILED
                            },
                            error = message
                        )
                    }
                })
            )
        }
    }

    private companion object {
        const val TAG = "GPhotosCopy"
        const val ROOT_DIR = ".gphotos_copy"
        const val BUFFER_SIZE = 64 * 1024
        const val PROGRESS_INTERVAL_MS = 250L
        const val UPLOAD_POLL_MS = 500L
        const val PAUSE_POLL_MS = 250L
        const val MAX_ALBUM_PAGES = 500
        const val MAX_HISTORY = 20
        const val FIRST_TASK_TIMEOUT_MS = 60_000L
        const val NUDGE_KICK_AFTER_MS = 20_000L
        const val KICK_INTERVAL_MS = 45_000L
        const val MAX_HEAL_REQUEUES = 2
        const val STALL_RUNNING_TIMEOUT_MS = 300_000L
        const val STALL_QUEUED_TIMEOUT_MS = 180_000L
        const val STALE_RUN_MS = 24 * 60 * 60 * 1000L
    }
}
