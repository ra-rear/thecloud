package com.drdisagree.teledrive.presentation.transfer

import android.content.Context
import android.content.Intent
import com.reiux.lumen.notification.InternalWorkRegistry
import com.drdisagree.teledrive.core.common.AppResult
import com.drdisagree.teledrive.core.transfer.TransferScheduler
import com.drdisagree.teledrive.domain.model.DriveFile
import com.drdisagree.teledrive.domain.model.FileCategory
import com.drdisagree.teledrive.domain.model.FileQuerySpec
import com.drdisagree.teledrive.domain.model.TransferState
import com.drdisagree.teledrive.domain.repository.FileRepository
import com.drdisagree.teledrive.domain.repository.SettingsRepository
import com.drdisagree.teledrive.domain.repository.TransferRepository
import com.drdisagree.teledrive.presentation.copy.CopyDirection
import com.drdisagree.teledrive.presentation.copy.CopyHistoryUi
import com.drdisagree.teledrive.presentation.copy.CopyItemUi
import com.drdisagree.teledrive.presentation.copy.CopyRunUi
import com.drdisagree.teledrive.presentation.copy.CopyStage
import com.drdisagree.teledrive.presentation.copy.GPhotosCopyUiState
import com.drdisagree.teledrive.presentation.copy.UploadToGPhotosRequest
import com.reiux.lumen.data.model.AlbumTargetMode
import com.reiux.lumen.data.model.GoogleAccount
import com.reiux.lumen.data.model.UploadStatus
import com.reiux.lumen.data.repository.AccountRepository
import com.reiux.lumen.data.repository.UploadRepository
import com.reiux.lumen.util.LumenLogger
import com.reiux.lumen.util.TransferPreflight
import java.io.File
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
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** Keeps one bridge engine per process so a run survives activity recreation. */
object GPhotosUploadHolder {
    @Volatile
    private var engine: GPhotosUploadEngine? = null

    fun get(
        context: Context,
        accountRepository: AccountRepository,
        uploadRepository: UploadRepository,
        transferRepository: TransferRepository,
        fileRepository: FileRepository,
        transferScheduler: TransferScheduler,
        settingsRepository: SettingsRepository
    ): GPhotosUploadEngine = engine ?: GPhotosUploadEngine(
        context = context.applicationContext,
        accountRepository = accountRepository,
        uploadRepository = uploadRepository,
        transferRepository = transferRepository,
        fileRepository = fileRepository,
        transferScheduler = transferScheduler,
        settingsRepository = settingsRepository
    ).also { engine = it }

    fun current(): GPhotosUploadEngine? = engine
}

/**
 * Copies TeleDrive media the other way: into G-photos.
 *
 * A file that is not on this device yet is downloaded through the normal TeleDrive transfer
 * queue first, then handed to G-photos' own upload queue ([UploadRepository]) - which already
 * does hashing, duplicate checks, album creation, retries and the foreground service. The local
 * copy is deleted again once the upload finished, unless the file was already available offline.
 *
 * Progress is published as the same [GPhotosCopyUiState] the other direction uses, so the home
 * status card and its details window are shared.
 */
class GPhotosUploadEngine(
    context: Context,
    private val accountRepository: AccountRepository,
    private val uploadRepository: UploadRepository,
    private val transferRepository: TransferRepository,
    private val fileRepository: FileRepository,
    private val transferScheduler: TransferScheduler,
    private val settingsRepository: SettingsRepository
) {
    private val context: Context = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _state = MutableStateFlow(GPhotosCopyUiState())
    val state: StateFlow<GPhotosCopyUiState> = _state.asStateFlow()

    private val storeFile = File(context.filesDir, ".gphotos_upload/run.json")
    private var job: Job? = null

    @Volatile private var paused = false
    @Volatile private var cancelled = false
    @Volatile private var activeDownloadTaskId: String? = null
    private val cancelledItems = ConcurrentHashMap.newKeySet<String>()
    private val pausedItems = ConcurrentHashMap.newKeySet<String>()
    private val uploadItemIds = ConcurrentHashMap<String, String>()
    private val itemDownloadTaskIds = ConcurrentHashMap<String, String>()
    /** Local copies by drive file id, kept across runs so a retry does not re-download. */
    private val knownLocal = ConcurrentHashMap<String, String>()
    /** Subset of [knownLocal] paths downloaded by this engine (safe to delete after upload). */
    private val tempOwnedPaths = ConcurrentHashMap.newKeySet<String>()
    private val internalDownloadTaskIds = ConcurrentHashMap.newKeySet<String>()
    private val _internalTransferIds = MutableStateFlow<Set<String>>(emptySet())
    val internalTransferIdsFlow: StateFlow<Set<String>> = _internalTransferIds.asStateFlow()

    private data class ReadyItem(
        val driveFile: DriveFile,
        val localFile: File,
        val tempOwned: Boolean
    )
    private var lastAlbumKey: String? = null
    private var lastAlbumTitle: String? = null
    private var lastAccountEmail: String? = null

    val isRunning: Boolean get() = job?.isActive == true

    init {
        restore()
    }

    fun start(request: UploadToGPhotosRequest, albumKey: String?, albumNickname: String?): Boolean {
        if (isRunning) return false
        if (request.fileIds.isEmpty() && request.folderId == null) return false
        val account = accountRepository.selectedAccount.value ?: return false
        paused = false
        cancelled = false
        cancelledItems.clear()
        pausedItems.clear()
        uploadItemIds.clear()
        itemDownloadTaskIds.clear()
        activeDownloadTaskId = null
        lastAlbumKey = albumKey
        lastAlbumTitle = albumNickname
        lastAccountEmail = account.email
        job = scope.launch {
            try {
                run(request, albumKey, albumNickname, account)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                LumenLogger.w(TAG) { "Copy to G-photos failed: ${e.message}" }
                markRemainingFailed(e.message ?: "Copy failed")
            } finally {
                finish()
            }
        }
        startCopyService()
        return true
    }

    private fun startCopyService() {
        runCatching {
            androidx.core.content.ContextCompat.startForegroundService(
                context,
                Intent(context, GPhotosUploadCopyService::class.java)
            )
        }
    }

    fun togglePause() {
        if (!isRunning) return
        paused = !paused
        _state.update { it.copy(run = it.run?.copy(paused = paused)) }
        val dlIds = itemDownloadTaskIds.values.toSet() + listOfNotNull(activeDownloadTaskId)
        val ulIds = uploadItemIds.values.toSet()
        if (paused) {
            // Pause only this copy's items; the regular G-photos backup queue keeps running.
            ulIds.forEach { id -> uploadRepository.pauseItem(id) }
            if (dlIds.isNotEmpty()) {
                scope.launch { dlIds.forEach { id -> runCatching { transferRepository.pause(id) } } }
            }
        } else {
            if (dlIds.isNotEmpty()) {
                scope.launch {
                    dlIds.forEach { id -> runCatching { transferRepository.resume(id) } }
                    runCatching { transferScheduler.kickDeferred(settingsRepository.preferences.first().allowMeteredTransfers) }
                }
            }
            val account = accountRepository.selectedAccount.value
            if (account != null) {
                uploadRepository.resumePausedItems(
                    itemIds = ulIds,
                    account = account,
                    storageSaver = false
                )
            }
        }
        scope.launch { persist() }
    }

    /** Wakes waiting download/upload tasks immediately when internet connectivity returns. */
    fun onNetworkRestored() {
        if (paused) return
        if (isRunning) {
            scope.launch {
                runCatching { transferScheduler.kickDeferred(settingsRepository.preferences.first().allowMeteredTransfers) }
                accountRepository.selectedAccount.value?.let { acc ->
                    uploadRepository.onNetworkRestored()
                    if (uploadItemIds.isNotEmpty() && !uploadRepository.isUploading.value) {
                        uploadRepository.startInternalQueue(acc, storageSaver = false, useQuota = false)
                    }
                }
            }
        }
    }

    fun cancel() {
        if (!isRunning) return
        cancelled = true
        val dlIds = itemDownloadTaskIds.values.toSet() + listOfNotNull(activeDownloadTaskId)
        val ulIds = uploadItemIds.values.toSet()
        if (ulIds.isNotEmpty()) {
            uploadRepository.cancelItems(ulIds)
        }
        if (dlIds.isNotEmpty()) {
            scope.launch(NonCancellable) {
                dlIds.forEach { id -> runCatching { transferRepository.cancel(id) } }
            }
        }
        clearStore()
        job?.cancel()
    }

    fun isInternalTransfer(id: String): Boolean = internalDownloadTaskIds.contains(id)

    fun internalTransferIdsSnapshot(): Set<String> = internalDownloadTaskIds.toSet()

    fun togglePauseItem(key: String) {
        if (pausedItems.remove(key)) {
            itemDownloadTaskIds[key]?.let { id ->
                scope.launch {
                    runCatching { transferRepository.resume(id) }
                    runCatching { transferScheduler.kickDeferred(settingsRepository.preferences.first().allowMeteredTransfers) }
                }
            }
            uploadItemIds[key]?.let { id ->
                accountRepository.selectedAccount.value?.let { acc ->
                    uploadRepository.resumeItem(id, acc, storageSaver = false, useQuota = false)
                }
            }
            updateItem(key) { row ->
                row.copy(
                    downloadStage = if (row.downloadStage == CopyStage.PAUSED) CopyStage.DOWNLOADING else row.downloadStage,
                    uploadStage = if (row.uploadStage == CopyStage.PAUSED) CopyStage.QUEUED else row.uploadStage
                )
            }
        } else {
            pausedItems.add(key)
            itemDownloadTaskIds[key]?.let { id ->
                scope.launch { runCatching { transferRepository.pause(id) } }
            }
            uploadItemIds[key]?.let { id ->
                uploadRepository.pauseItem(id)
            }
            updateItem(key) { row ->
                row.copy(
                    downloadStage = if (row.downloadStage == CopyStage.DOWNLOADING || row.downloadStage == CopyStage.QUEUED) CopyStage.PAUSED else row.downloadStage,
                    uploadStage = if (row.uploadStage == CopyStage.UPLOADING || row.uploadStage == CopyStage.QUEUED) CopyStage.PAUSED else row.uploadStage,
                    downloadSpeed = 0L,
                    uploadSpeed = 0L
                )
            }
        }
        scope.launch { persist() }
    }

    fun cancelItem(key: String) {
        cancelledItems.add(key)
        pausedItems.remove(key)
        itemDownloadTaskIds.remove(key)?.let { id ->
            if (activeDownloadTaskId == id) activeDownloadTaskId = null
            scope.launch(NonCancellable) { runCatching { transferRepository.cancel(id) } }
        }
        uploadItemIds.remove(key)?.let { id ->
            uploadRepository.cancelItems(setOf(id))
        }
        deleteTempIfOwned(key)
        updateItem(key) { row ->
            row.copy(
                downloadStage = if (row.downloadStage.isTerminal) row.downloadStage else CopyStage.CANCELLED,
                uploadStage = if (row.uploadStage.isTerminal) row.uploadStage else CopyStage.CANCELLED,
                downloadSpeed = 0L,
                uploadSpeed = 0L
            )
        }
    }

    fun retryFailed(): Boolean {
        if (isRunning) return false
        val run = _state.value.run ?: return false
        val failedIds = run.items.filter { it.isFailed }.map { it.key }
        if (failedIds.isEmpty()) return false
        _state.update { it.copy(run = null) }
        return start(UploadToGPhotosRequest(fileIds = failedIds), lastAlbumKey, lastAlbumTitle)
    }

    fun dismissRun() {
        if (isRunning) return
        _state.update { it.copy(run = null) }
        clearStore()
    }

    /** Clears finished copy-to-G-photos history and (when idle) dismisses the finished run. */
    fun clearHistory() {
        if (isRunning) {
            _state.update { it.copy(history = emptyList()) }
        } else {
            _state.update { GPhotosCopyUiState() }
            clearStore()
        }
    }

    // ---------------------------------------------------------------------------------------

    private suspend fun run(
        request: UploadToGPhotosRequest,
        albumKey: String?,
        albumNickname: String?,
        account: GoogleAccount
    ) {
        val files = resolveFiles(request)
        if (files.isEmpty()) return
        val startedAt = System.currentTimeMillis()
        _state.update {
            it.copy(
                run = CopyRunUi(
                    id = startedAt,
                    active = true,
                    direction = CopyDirection.TO_GPHOTOS,
                    destination = albumNickname ?: albumKey ?: "G-photos",
                    startedAt = startedAt,
                    items = files.map { file ->
                        CopyItemUi(
                            key = file.id,
                            name = file.name,
                            isVideo = file.category == FileCategory.VIDEO
                        )
                    }
                )
            )
        }
        persist()

        // Rendezvous channel overlaps the next TeleDrive download with the current G-photos
        // upload while keeping at most two in-flight files on disk (1 downloading + 1 uploading).
        val channel = Channel<ReadyItem>(capacity = Channel.RENDEZVOUS)
        coroutineScope {
            val downloader = launch {
                try {
                    for (driveFile in files) {
                        if (cancelled) break
                        if (cancelledItems.contains(driveFile.id)) continue
                        while (paused && !cancelled && !cancelledItems.contains(driveFile.id)) {
                            delay(POLL_MS)
                        }
                        if (cancelled) break
                        if (cancelledItems.contains(driveFile.id)) continue

                        val ready = try {
                            prepareLocal(driveFile)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            LumenLogger.w(TAG) { "Failed to prepare ${driveFile.name}: ${e.message}" }
                            updateItem(driveFile.id) {
                                it.copy(
                                    downloadStage = CopyStage.FAILED,
                                    downloadSpeed = 0L,
                                    error = e.message
                                )
                            }
                            null
                        } ?: continue

                        if (cancelled || cancelledItems.contains(driveFile.id)) {
                            if (ready.tempOwned) deleteTempIfOwned(driveFile.id)
                            continue
                        }
                        // Backpressure: waits until the uploader takes the previous file, so we
                        // never fill storage with dozens of queued temp downloads.
                        channel.send(ready)
                    }
                } finally {
                    channel.close()
                }
            }

            val uploader = launch {
                for (ready in channel) {
                    val driveFile = ready.driveFile
                    val local = ready.localFile
                    if (cancelled || cancelledItems.contains(driveFile.id)) {
                        if (ready.tempOwned) deleteTempIfOwned(driveFile.id)
                        continue
                    }
                    while (paused && !cancelled && !cancelledItems.contains(driveFile.id)) {
                        updateItem(driveFile.id) {
                            if (it.uploadStage.isTerminal || it.uploadStage == CopyStage.PAUSED) it
                            else it.copy(uploadStage = CopyStage.PAUSED, uploadSpeed = 0L)
                        }
                        delay(POLL_MS)
                    }
                    if (cancelled || cancelledItems.contains(driveFile.id)) {
                        if (ready.tempOwned) deleteTempIfOwned(driveFile.id)
                        continue
                    }

                    val existingIds = uploadRepository.queue.value.mapTo(hashSetOf()) { it.id }
                    uploadRepository.enqueueFiles(
                        files = listOf(local),
                        account = account,
                        storageSaver = false,
                        targetAlbumMode = if (albumKey != null) {
                            AlbumTargetMode.CUSTOM_NAME
                        } else {
                            AlbumTargetMode.NONE
                        },
                        customAlbumName = albumKey,
                        customAlbumNickname = albumNickname,
                        internalTransfer = true
                    )
                    // Prefer a newly inserted queue item so we never rebind to a stale finished row.
                    val queueSnapshot = uploadRepository.queue.value
                    val queueItem = queueSnapshot.lastOrNull {
                        it.id !in existingIds && (
                            it.filePath == local.absolutePath ||
                                it.originalFilePath == local.absolutePath
                            )
                    } ?: queueSnapshot.lastOrNull {
                        !it.status.let { s -> s == UploadStatus.COMPLETED || s == UploadStatus.SKIPPED } && (
                            it.filePath == local.absolutePath ||
                                it.originalFilePath == local.absolutePath
                            )
                    } ?: queueSnapshot.lastOrNull {
                        it.filePath == local.absolutePath ||
                            it.originalFilePath == local.absolutePath
                    }
                    if (queueItem != null) {
                        uploadItemIds[driveFile.id] = queueItem.id
                        InternalWorkRegistry.hideUploadItem(queueItem.id)
                        if (cancelled || cancelledItems.contains(driveFile.id)) {
                            uploadItemIds.remove(driveFile.id)
                            uploadRepository.cancelItems(setOf(queueItem.id))
                            if (ready.tempOwned) deleteTempIfOwned(driveFile.id)
                            continue
                        }
                        if (paused || pausedItems.contains(driveFile.id)) {
                            uploadRepository.pauseItem(queueItem.id)
                        }
                        updateItem(driveFile.id) {
                            it.copy(
                                uploadStage = if (paused || pausedItems.contains(driveFile.id)) {
                                    CopyStage.PAUSED
                                } else {
                                    CopyStage.UPLOADING
                                },
                                uploadTotal = local.length().takeIf { len -> len > 0L } ?: it.uploadTotal
                            )
                        }
                        persist()
                    }
                    val uploaded = awaitUpload(driveFile.id, local, account)
                    if (uploaded && ready.tempOwned) {
                        deleteTempIfOwned(driveFile.id)
                    } else if ((cancelled || cancelledItems.contains(driveFile.id)) && ready.tempOwned) {
                        deleteTempIfOwned(driveFile.id)
                    }
                }
            }

            downloader.join()
            uploader.join()
        }
    }

    private fun deleteTempIfOwned(key: String) {
        val path = knownLocal[key] ?: return
        if (tempOwnedPaths.remove(path)) {
            runCatching { File(path).delete() }
            knownLocal.remove(key, path)
        }
    }

    private suspend fun resolveFiles(request: UploadToGPhotosRequest): List<DriveFile> {
        val ids = if (request.folderId != null) {
            fileRepository.observeFiles(
                FileQuerySpec(folderId = request.folderId, filterByFolder = true)
            ).first().map { it.id }
        } else {
            request.fileIds
        }
        if (ids.isEmpty()) return emptyList()
        return fileRepository.filesByIds(ids)
            .filter { it.category == FileCategory.IMAGE || it.category == FileCategory.VIDEO }
    }

    /** Makes the file local, downloading it through the transfer queue when needed. */
    private suspend fun prepareLocal(driveFile: DriveFile): ReadyItem? {
        if (cancelled || cancelledItems.contains(driveFile.id)) return null
        knownLocal[driveFile.id]?.let(::File)?.takeIf { it.isFile }?.let { known ->
            markLocal(driveFile.id, known)
            return ReadyItem(driveFile, known, tempOwned = known.absolutePath in tempOwnedPaths)
        }
        driveFile.localPath?.let(::File)?.takeIf { it.isFile }?.let { existing ->
            markLocal(driveFile.id, existing)
            return ReadyItem(driveFile, existing, tempOwned = false)
        }
        if (driveFile.sizeBytes > 0L) {
            val check = TransferPreflight.evaluate(
                availableBytes = TransferPreflight.availableBytes(context.filesDir),
                estimatedTransferBytes = driveFile.sizeBytes,
                isOnline = true
            )
            if (check is TransferPreflight.CheckResult.InsufficientSpace) {
                throw IllegalStateException(check.message)
            }
        }
        updateItem(driveFile.id) {
            it.copy(
                downloadStage = if (paused || pausedItems.contains(driveFile.id)) {
                    CopyStage.PAUSED
                } else {
                    CopyStage.DOWNLOADING
                }
            )
        }
        var attempt = 0
        var lastTaskId: String? = null
        while (true) {
            if (cancelled || cancelledItems.contains(driveFile.id)) return null
            while ((paused || pausedItems.contains(driveFile.id)) &&
                !cancelled && !cancelledItems.contains(driveFile.id)
            ) {
                delay(POLL_MS)
            }
            if (cancelled || cancelledItems.contains(driveFile.id)) return null
            val enqueueResult = transferRepository.enqueueDownload(driveFile.id)
            if (enqueueResult is AppResult.Failure) {
                if (attempt == 0) {
                    throw IllegalStateException("Could not queue the download of ${driveFile.name}")
                }
                return null
            }
            val expectedTaskId = (enqueueResult as AppResult.Success).value
            // Register immediately before Room polls so this task never leaks into Downloading UI.
            itemDownloadTaskIds[driveFile.id] = expectedTaskId
            activeDownloadTaskId = expectedTaskId
            if (internalDownloadTaskIds.add(expectedTaskId)) {
                _internalTransferIds.value = internalDownloadTaskIds.toSet()
            }
            val local = awaitDownload(driveFile.id, expectedTaskId, ignoredTaskId = lastTaskId)
            itemDownloadTaskIds.remove(driveFile.id, expectedTaskId)
            if (activeDownloadTaskId == expectedTaskId) activeDownloadTaskId = null
            if (local != null) {
                knownLocal[driveFile.id] = local.absolutePath
                tempOwnedPaths.add(local.absolutePath)
                return ReadyItem(driveFile, local, tempOwned = true)
            }
            lastTaskId = expectedTaskId
            if (cancelled || cancelledItems.contains(driveFile.id) || !retryUntilDone()) return null
            attempt++
            updateItem(driveFile.id) {
                it.copy(
                    downloadStage = CopyStage.QUEUED,
                    downloadSpeed = 0L,
                    error = "Retrying ($attempt)…"
                )
            }
            delay(retryDelayMs(attempt))
        }
    }

    private fun markLocal(key: String, file: File) {
        updateItem(key) {
            it.copy(
                downloadStage = CopyStage.COMPLETED,
                downloadedBytes = file.length(),
                downloadTotal = file.length(),
                downloadSpeed = 0L
            )
        }
    }

    /** Waits for the queued TeleDrive download and returns the local path it produced. */
    private suspend fun awaitDownload(
        fileId: String,
        expectedTaskId: String,
        ignoredTaskId: String?
    ): File? {
        val startedAt = System.currentTimeMillis()
        var lastProgressAt = startedAt
        var lastBytes = -1L
        var sawTask = false
        while (true) {
            if (cancelled || cancelledItems.contains(fileId)) {
                runCatching { transferRepository.cancel(expectedTaskId) }
                return null
            }
            val task = transferRepository.latestForFile(fileId)
            if (task != null && (task.id == expectedTaskId || task.id != ignoredTaskId)) {
                sawTask = true
                activeDownloadTaskId = task.id
                itemDownloadTaskIds[fileId] = task.id
                if (internalDownloadTaskIds.add(task.id)) {
                    _internalTransferIds.value = internalDownloadTaskIds.toSet()
                }
                val now = System.currentTimeMillis()
                val pausedNow = paused || pausedItems.contains(fileId)
                if (pausedNow) {
                    lastProgressAt = now
                } else if (task.transferredBytes > lastBytes) {
                    lastBytes = task.transferredBytes
                    lastProgressAt = now
                }
                if (pausedNow && (task.state == TransferState.RUNNING || task.state == TransferState.QUEUED)) {
                    runCatching { transferRepository.pause(task.id) }
                }
                if (!pausedNow && task.state == TransferState.PAUSED) {
                    runCatching { transferRepository.resume(task.id) }
                    runCatching { transferScheduler.kickDeferred(settingsRepository.preferences.first().allowMeteredTransfers) }
                }
                val isTerminalOrPaused = task.state == TransferState.COMPLETED ||
                    task.state == TransferState.FAILED ||
                    task.state == TransferState.CANCELLED ||
                    task.state == TransferState.PAUSED ||
                    pausedNow
                updateItem(fileId) { row ->
                    row.copy(
                        downloadStage = when (task.state) {
                            TransferState.COMPLETED -> CopyStage.COMPLETED
                            TransferState.FAILED, TransferState.CANCELLED -> CopyStage.FAILED
                            TransferState.PAUSED -> CopyStage.PAUSED
                            else -> if (pausedNow) CopyStage.PAUSED else CopyStage.DOWNLOADING
                        },
                        downloadedBytes = task.transferredBytes,
                        downloadTotal = task.sizeBytes.takeIf { it > 0L } ?: row.downloadTotal,
                        downloadSpeed = if (isTerminalOrPaused) 0L else task.speedBytesPerSecond,
                        error = if (task.state == TransferState.RUNNING) null else row.error
                    )
                }
                when (task.state) {
                    TransferState.COMPLETED -> {
                        activeDownloadTaskId = null
                        // The file row is updated right after the transfer completes.
                        val deadline = System.currentTimeMillis() + LOCAL_PATH_GRACE_MS
                        while (System.currentTimeMillis() < deadline) {
                            if (cancelled || cancelledItems.contains(fileId)) return null
                            val path = fileRepository.filesByIds(listOf(fileId))
                                .firstOrNull()
                                ?.localPath
                            if (path != null && File(path).isFile) return File(path)
                            delay(POLL_MS)
                        }
                        return null
                    }

                    TransferState.FAILED, TransferState.CANCELLED -> return null
                    else -> if (!pausedNow && now - lastProgressAt > DOWNLOAD_STALL_MS) {
                        transferScheduler.kickDeferred(
                            settingsRepository.preferences.first().allowMeteredTransfers
                        )
                        lastProgressAt = now
                    }
                }
            } else if (!sawTask && System.currentTimeMillis() - startedAt > FIRST_TASK_TIMEOUT_MS) {
                return null
            }
            delay(POLL_MS)
        }
    }

    /** Waits for this file's entry in the G-photos upload queue to reach a terminal state. */
    private suspend fun awaitUpload(key: String, local: File, account: GoogleAccount): Boolean {
        var attempt = 0
        var albumAttempts = 0
        var lastBytes = -1L
        var lastByteSampleAt = System.currentTimeMillis()
        var smoothedSpeed = 0L
        var lastProgressAt = lastByteSampleAt
        var lastHealAt = 0L
        while (true) {
            if (cancelled || cancelledItems.contains(key)) return false
            val trackedId = uploadItemIds[key]
            val queue = uploadRepository.queue.value
            val item = (trackedId?.let { id -> queue.firstOrNull { it.id == id } })
                ?: queue.lastOrNull {
                    it.filePath == local.absolutePath ||
                        it.originalFilePath == local.absolutePath
                }
            if (item != null) {
                val now = System.currentTimeMillis()
                val pausedNow = paused || pausedItems.contains(key)
                // Read live byte progress map so progress bar & speed update smoothly before persistence.
                val liveBytes = (uploadRepository.uploadProgressBytes.value[item.id] ?: item.bytesUploaded)
                    .coerceAtLeast(item.bytesUploaded)
                    .let { if (item.fileSize > 0L) it.coerceIn(0L, item.fileSize) else it }
                if (pausedNow || item.status != UploadStatus.UPLOADING) {
                    smoothedSpeed = 0L
                    lastByteSampleAt = now
                    if (pausedNow) lastProgressAt = now
                } else if (liveBytes > lastBytes) {
                    val dtMs = (now - lastByteSampleAt).coerceAtLeast(1L)
                    if (lastBytes >= 0L) {
                        val instant = ((liveBytes - lastBytes) * 1000L) / dtMs
                        smoothedSpeed = if (smoothedSpeed == 0L) instant else (smoothedSpeed * 3 + instant) / 4
                    }
                    lastBytes = liveBytes
                    lastByteSampleAt = now
                    lastProgressAt = now
                }
                val isTerminalOrPaused = pausedNow ||
                    item.status == UploadStatus.COMPLETED ||
                    item.status == UploadStatus.SKIPPED ||
                    item.status == UploadStatus.FAILED ||
                    item.status == UploadStatus.STOPPED
                updateItem(key) { row ->
                    row.copy(
                        uploadStage = when (item.status) {
                            UploadStatus.COMPLETED, UploadStatus.SKIPPED -> CopyStage.COMPLETED
                            UploadStatus.FAILED -> CopyStage.FAILED
                            UploadStatus.STOPPED -> {
                                if (pausedNow) CopyStage.PAUSED else CopyStage.FAILED
                            }
                            UploadStatus.QUEUED -> {
                                if (pausedNow) CopyStage.PAUSED else CopyStage.QUEUED
                            }
                            else -> {
                                if (pausedNow) CopyStage.PAUSED else CopyStage.UPLOADING
                            }
                        },
                        uploadedBytes = if (item.status == UploadStatus.COMPLETED || item.status == UploadStatus.SKIPPED) {
                            item.fileSize.takeIf { it > 0L } ?: liveBytes
                        } else {
                            liveBytes
                        },
                        uploadTotal = item.fileSize.takeIf { it > 0L } ?: row.uploadTotal,
                        uploadSpeed = if (isTerminalOrPaused) 0L else smoothedSpeed,
                        uploadState = item.status.name,
                        error = if (item.status == UploadStatus.UPLOADING) null else item.error
                    )
                }
                if (!pausedNow &&
                    item.status != UploadStatus.COMPLETED &&
                    item.status != UploadStatus.SKIPPED &&
                    item.status != UploadStatus.FAILED &&
                    item.status != UploadStatus.STOPPED &&
                    now - lastProgressAt > UPLOAD_HEAL_AFTER_MS &&
                    now - lastHealAt > UPLOAD_HEAL_AFTER_MS
                ) {
                    // Either the queue reports idle while the item stays claimed (its worker
                    // is gone), or a worker is hung on the item for far too long. Put the
                    // item back and make sure the queue runs.
                    val queueIdle = !uploadRepository.isUploading.value
                    val hungTooLong = now - lastProgressAt > UPLOAD_HARD_HEAL_AFTER_MS
                    if (queueIdle || hungTooLong) {
                        lastHealAt = now
                        LumenLogger.w(TAG) {
                            "Upload ${item.id} not moving (queueIdle=$queueIdle), restarting it"
                        }
                        uploadRepository.requeueItems(setOf(item.id))
                        uploadRepository.startInternalQueue(account, storageSaver = false, useQuota = false)
                    }
                }
                when (item.status) {
                    UploadStatus.COMPLETED, UploadStatus.SKIPPED -> return true
                    UploadStatus.FAILED, UploadStatus.STOPPED -> {
                        if (pausedNow) {
                            updateItem(key) {
                                if (it.uploadStage != CopyStage.PAUSED) {
                                    it.copy(uploadStage = CopyStage.PAUSED, uploadSpeed = 0L)
                                } else {
                                    it
                                }
                            }
                            delay(POLL_MS)
                            continue
                        }
                        val albumGone = item.error?.contains("Album not found") == true ||
                            item.error?.contains("album no longer exists", ignoreCase = true) == true ||
                            item.error?.contains("Failed to create album", ignoreCase = true) == true
                        if (albumGone && albumAttempts >= MAX_ALBUM_RETRIES) return false
                        if (cancelled ||
                            cancelledItems.contains(key) ||
                            !retryUntilDone()
                        ) {
                            return false
                        }
                        if (albumGone) albumAttempts++
                        attempt++
                        uploadRepository.retryFailedItems(setOf(item.id))
                        uploadRepository.startInternalQueue(account, storageSaver = false, useQuota = false)
                        updateItem(key) {
                            it.copy(
                                uploadStage = CopyStage.QUEUED,
                                uploadSpeed = 0L,
                                error = "Retrying ($attempt)…"
                            )
                        }
                        delay(retryDelayMs(attempt))
                        continue
                    }

                    else -> Unit
                }
            } else if (trackedId != null) {
                // Removed from the queue (cancelled from the card).
                return false
            }
            delay(POLL_MS)
        }
    }

    private suspend fun retryUntilDone(): Boolean =
        settingsRepository.preferences.first().copyRetryUntilDone

    private fun retryDelayMs(attempt: Int): Long =
        (RETRY_BASE_MS shl (attempt - 1).coerceIn(0, 4)).coerceAtMost(RETRY_MAX_MS)

    private suspend fun finish() {
        withContext(NonCancellable) {
            if (cancelled) {
                val dlIds = itemDownloadTaskIds.values.toSet() + listOfNotNull(activeDownloadTaskId)
                dlIds.forEach { id -> runCatching { transferRepository.cancel(id) } }
                val ulIds = uploadItemIds.values.toSet()
                if (ulIds.isNotEmpty()) uploadRepository.cancelItems(ulIds)
                knownLocal.keys.toList().forEach { key -> deleteTempIfOwned(key) }
            }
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
                    resumable = false,
                    finishedAt = finishedAt,
                    items = finalItems
                )
                state.copy(
                    run = finished,
                    history = (
                            listOf(
                                CopyHistoryUi(
                                    finishedAt = finishedAt,
                                    total = finished.total,
                                    completed = finished.completed,
                                    skipped = finished.skipped,
                                    failed = finished.failed,
                                    destination = finished.destination
                                )
                            ) + state.history
                            ).take(MAX_HISTORY)
                )
            }
            val allDone = _state.value.run?.items?.all { it.isFinished } == true
            if (cancelled || allDone) {
                clearStore()
            } else {
                persist()
            }
            paused = false
            cancelled = false
            activeDownloadTaskId = null
            itemDownloadTaskIds.clear()
            cancelledItems.clear()
            uploadItemIds.clear()
        }
    }

    @Synchronized
    private fun persist() {
        val run = _state.value.run ?: return
        if (!run.active && run.items.all { it.isFinished }) {
            clearStore()
            return
        }
        runCatching {
            storeFile.parentFile?.mkdirs()
            val json = JSONObject().apply {
                put("id", run.id)
                put("startedAt", run.startedAt)
                put("accountEmail", lastAccountEmail ?: JSONObject.NULL)
                put("albumKey", lastAlbumKey ?: JSONObject.NULL)
                put("albumNickname", lastAlbumTitle ?: JSONObject.NULL)
                put("userPaused", paused)
                put("items", JSONArray().apply {
                    run.items.forEach { row ->
                        put(JSONObject().apply {
                            put("key", row.key)
                            put("name", row.name)
                            put("isVideo", row.isVideo)
                            put("localPath", knownLocal[row.key] ?: JSONObject.NULL)
                            put("uploadItemId", uploadItemIds[row.key] ?: JSONObject.NULL)
                            put("downloadStage", row.downloadStage.name)
                            put("uploadStage", row.uploadStage.name)
                            put("downloadedBytes", row.downloadedBytes)
                            put("downloadTotal", row.downloadTotal)
                            put("uploadedBytes", row.uploadedBytes)
                            put("uploadTotal", row.uploadTotal)
                            put("error", row.error ?: JSONObject.NULL)
                        })
                    }
                })
            }
            val tmp = File(storeFile.parentFile, "${storeFile.name}.tmp")
            tmp.writeText(json.toString())
            if (!tmp.renameTo(storeFile)) {
                storeFile.delete()
                tmp.renameTo(storeFile)
            }
        }
    }

    private fun clearStore() {
        runCatching { if (storeFile.exists()) storeFile.delete() }
    }

    private fun restore() {
        val json = runCatching {
            if (!storeFile.isFile) return
            JSONObject(storeFile.readText())
        }.getOrNull() ?: return
        val itemsArr = json.optJSONArray("items") ?: return
        if (itemsArr.length() == 0) {
            clearStore()
            return
        }
        val runId = json.optLong("id", System.currentTimeMillis())
        val startedAt = json.optLong("startedAt", System.currentTimeMillis())
        val accountEmail = if (json.isNull("accountEmail")) null else json.optString("accountEmail").takeIf { it.isNotEmpty() }
        val albumKey = if (json.isNull("albumKey")) null else json.optString("albumKey").takeIf { it.isNotEmpty() }
        val albumNickname = if (json.isNull("albumNickname")) null else json.optString("albumNickname").takeIf { it.isNotEmpty() }
        val userPaused = json.optBoolean("userPaused", false)
        lastAccountEmail = accountEmail
        lastAlbumKey = albumKey
        lastAlbumTitle = albumNickname

        val restoredItems = mutableListOf<CopyItemUi>()
        for (i in 0 until itemsArr.length()) {
            val row = itemsArr.optJSONObject(i) ?: continue
            val key = row.getString("key")
            val localPath = if (row.isNull("localPath")) null else row.optString("localPath").takeIf { it.isNotEmpty() }
            val uploadId = if (row.isNull("uploadItemId")) null else row.optString("uploadItemId").takeIf { it.isNotEmpty() }
            if (localPath != null) knownLocal[key] = localPath
            if (uploadId != null) {
                uploadItemIds[key] = uploadId
                InternalWorkRegistry.hideUploadItem(uploadId)
            }
            val dl = runCatching { CopyStage.valueOf(row.getString("downloadStage")) }.getOrDefault(CopyStage.QUEUED)
            val ul = runCatching { CopyStage.valueOf(row.getString("uploadStage")) }.getOrDefault(CopyStage.QUEUED)
            restoredItems += CopyItemUi(
                key = key,
                name = row.optString("name", "File"),
                isVideo = row.optBoolean("isVideo", false),
                downloadStage = if (dl.isTerminal || dl == CopyStage.COMPLETED) dl else CopyStage.QUEUED,
                uploadStage = if (ul.isTerminal) ul else CopyStage.QUEUED,
                downloadedBytes = row.optLong("downloadedBytes"),
                downloadTotal = row.optLong("downloadTotal"),
                uploadedBytes = row.optLong("uploadedBytes"),
                uploadTotal = row.optLong("uploadTotal"),
                error = if (row.isNull("error")) null else row.optString("error").takeIf { it.isNotEmpty() }
            )
        }
        val unfinishedIds = restoredItems.filter { !it.isFinished }.map { it.key }
        if (unfinishedIds.isEmpty()) {
            clearStore()
            return
        }
        _state.value = GPhotosCopyUiState(
            run = CopyRunUi(
                id = runId,
                active = false,
                paused = userPaused,
                resumable = true,
                direction = CopyDirection.TO_GPHOTOS,
                destination = albumNickname ?: albumKey ?: "G-photos",
                startedAt = startedAt,
                items = restoredItems
            )
        )
        if (unfinishedIds.isNotEmpty()) {
            scope.launch {
                var added = false
                unfinishedIds.forEach { fileId ->
                    runCatching { transferRepository.latestForFile(fileId) }.getOrNull()?.let { task ->
                        if (internalDownloadTaskIds.add(task.id)) added = true
                    }
                }
                if (added) _internalTransferIds.value = internalDownloadTaskIds.toSet()
            }
        }
        if (!userPaused) {
            scope.launch {
                val loaded = accountRepository.accounts.value.takeIf { it.isNotEmpty() }
                    ?: accountRepository.accounts.firstOrNull { it.isNotEmpty() }
                    ?: return@launch
                if (isRunning) return@launch
                val account = accountEmail?.let { email ->
                    loaded.firstOrNull { it.email.equals(email, ignoreCase = true) }
                } ?: accountRepository.selectedAccount.value ?: loaded.first()
                if (accountRepository.selectedAccount.value == null) {
                    accountRepository.selectAccount(account.email)
                }
                LumenLogger.i(TAG) { "Auto-resuming ${unfinishedIds.size} interrupted TeleDrive -> G-photos copy items" }
                start(UploadToGPhotosRequest(fileIds = unfinishedIds), albumKey, albumNickname)
            }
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

    private companion object {
        const val TAG = "GPhotosUpload"
        const val POLL_MS = 250L
        const val FIRST_TASK_TIMEOUT_MS = 60_000L
        const val DOWNLOAD_STALL_MS = 120_000L
        const val LOCAL_PATH_GRACE_MS = 10_000L
        const val MAX_HISTORY = 20
        const val MAX_ALBUM_RETRIES = 3
        const val UPLOAD_HEAL_AFTER_MS = 15_000L
        const val UPLOAD_HARD_HEAL_AFTER_MS = 90_000L
        const val RETRY_BASE_MS = 5_000L
        const val RETRY_MAX_MS = 60_000L
    }
}
