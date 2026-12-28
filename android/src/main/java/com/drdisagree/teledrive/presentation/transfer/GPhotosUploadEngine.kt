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
    /** Local copies by drive file id, kept across runs so a retry does not re-download. */
    private val knownLocal = ConcurrentHashMap<String, String>()
    private val internalDownloadTaskIds = ConcurrentHashMap.newKeySet<String>()
    private val _internalTransferIds = MutableStateFlow<Set<String>>(emptySet())
    val internalTransferIdsFlow: StateFlow<Set<String>> = _internalTransferIds.asStateFlow()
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
        if (paused) {
            // Pause only this copy's items; the regular G-photos backup queue keeps running.
            uploadItemIds.values.toSet().forEach { id ->
                uploadRepository.pauseItem(id)
            }
            activeDownloadTaskId?.let { id ->
                scope.launch { runCatching { transferRepository.pause(id) } }
            }
        } else {
            activeDownloadTaskId?.let { id ->
                scope.launch {
                    runCatching { transferRepository.resume(id) }
                    runCatching { transferScheduler.kickDeferred(settingsRepository.preferences.first().allowMeteredTransfers) }
                }
            }
            val account = accountRepository.selectedAccount.value
            if (account != null) {
                uploadRepository.resumePausedItems(
                    itemIds = uploadItemIds.values.toSet(),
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
        uploadRepository.cancelItems(uploadItemIds.values.toSet())
        uploadItemIds.clear()
        clearStore()
        job?.cancel()
    }

    fun isInternalTransfer(id: String): Boolean = internalDownloadTaskIds.contains(id)

    fun internalTransferIdsSnapshot(): Set<String> = internalDownloadTaskIds.toSet()

    fun togglePauseItem(key: String) {
        if (pausedItems.remove(key)) {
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
        uploadItemIds.remove(key)?.let { id ->
            uploadRepository.cancelItems(setOf(id))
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

        // Enqueue as each file becomes local, then wait for the uploads at the end: the
        // G-photos upload workers can then run several files in parallel.
        val queued = mutableListOf<Pair<DriveFile, File>>()
        for (driveFile in files) {
            if (cancelled) break
            if (cancelledItems.contains(driveFile.id)) continue
            while (paused && !cancelled && !cancelledItems.contains(driveFile.id)) {
                delay(POLL_MS)
            }
            if (cancelled) break
            if (cancelledItems.contains(driveFile.id)) continue
            val local = try {
                prepareLocal(driveFile)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                LumenLogger.w(TAG) { "Failed to prepare ${driveFile.name}: ${e.message}" }
                updateItem(driveFile.id) {
                    it.copy(downloadStage = CopyStage.FAILED, error = e.message)
                }
                null
            }
            if (local == null) continue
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
            uploadRepository.queue.value
                .firstOrNull {
                    it.filePath == local.absolutePath ||
                        it.originalFilePath == local.absolutePath
                }
                ?.let { queueItem ->
                    uploadItemIds[driveFile.id] = queueItem.id
                    InternalWorkRegistry.hideUploadItem(queueItem.id)
                    if (paused) {
                        uploadRepository.pauseItem(queueItem.id)
                    }
                    updateItem(driveFile.id) {
                        it.copy(
                            uploadStage = if (paused) CopyStage.PAUSED else CopyStage.UPLOADING,
                            uploadTotal = local.length()
                        )
                    }
                    persist()
                }
            queued += driveFile to local
        }

        for ((driveFile, local) in queued) {
            val uploaded = awaitUpload(driveFile.id, local, account)
            if (uploaded && knownLocal[driveFile.id] == local.absolutePath) {
                runCatching { local.delete() }
                knownLocal.remove(driveFile.id)
            }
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
    private suspend fun prepareLocal(driveFile: DriveFile): File? {
        knownLocal[driveFile.id]?.let(::File)?.takeIf { it.isFile }?.let { known ->
            markLocal(driveFile.id, known)
            return known
        }
        driveFile.localPath?.let(::File)?.takeIf { it.isFile }?.let { existing ->
            markLocal(driveFile.id, existing)
            return existing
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
        updateItem(driveFile.id) { it.copy(downloadStage = CopyStage.DOWNLOADING) }
        var attempt = 0
        while (true) {
            if (transferRepository.enqueueDownload(driveFile.id) is AppResult.Failure) {
                if (attempt == 0) {
                    throw IllegalStateException("Could not queue the download of ${driveFile.name}")
                }
                return null
            }
            val local = awaitDownload(driveFile.id)
            if (local != null) {
                knownLocal[driveFile.id] = local.absolutePath
                return local
            }
            if (cancelled || cancelledItems.contains(driveFile.id) || !retryUntilDone()) return null
            attempt++
            updateItem(driveFile.id) {
                it.copy(downloadStage = CopyStage.QUEUED, error = "Retrying ($attempt)…")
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
    private suspend fun awaitDownload(fileId: String): File? {
        val startedAt = System.currentTimeMillis()
        var lastProgressAt = startedAt
        var lastBytes = -1L
        var sawTask = false
        while (true) {
            if (cancelled || cancelledItems.contains(fileId)) return null
            val task = transferRepository.latestForFile(fileId)
            if (task != null) {
                sawTask = true
                activeDownloadTaskId = task.id
                if (internalDownloadTaskIds.add(task.id)) {
                    _internalTransferIds.value = internalDownloadTaskIds.toSet()
                }
                val now = System.currentTimeMillis()
                if (paused) {
                    lastProgressAt = now
                } else if (task.transferredBytes > lastBytes) {
                    lastBytes = task.transferredBytes
                    lastProgressAt = now
                }
                if (paused && (task.state == TransferState.RUNNING || task.state == TransferState.QUEUED)) {
                    runCatching { transferRepository.pause(task.id) }
                }
                if (!paused && task.state == TransferState.PAUSED) {
                    runCatching { transferRepository.resume(task.id) }
                    runCatching { transferScheduler.kickDeferred(settingsRepository.preferences.first().allowMeteredTransfers) }
                }
                updateItem(fileId) { row ->
                    row.copy(
                        downloadStage = when (task.state) {
                            TransferState.COMPLETED -> CopyStage.COMPLETED
                            TransferState.FAILED, TransferState.CANCELLED -> CopyStage.FAILED
                            TransferState.PAUSED -> CopyStage.PAUSED
                            else -> CopyStage.DOWNLOADING
                        },
                        downloadedBytes = task.transferredBytes,
                        downloadTotal = task.sizeBytes.takeIf { it > 0L } ?: row.downloadTotal,
                        downloadSpeed = task.speedBytesPerSecond
                    )
                }
                when (task.state) {
                    TransferState.COMPLETED -> {
                        activeDownloadTaskId = null
                        // The file row is updated right after the transfer completes.
                        val deadline = System.currentTimeMillis() + LOCAL_PATH_GRACE_MS
                        while (System.currentTimeMillis() < deadline) {
                            val path = fileRepository.filesByIds(listOf(fileId))
                                .firstOrNull()
                                ?.localPath
                            if (path != null && File(path).isFile) return File(path)
                            delay(POLL_MS)
                        }
                        return null
                    }

                    TransferState.FAILED, TransferState.CANCELLED -> return null
                    else -> if (!paused && now - lastProgressAt > DOWNLOAD_STALL_MS) {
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
        var lastProgressAt = System.currentTimeMillis()
        var lastHealAt = 0L
        while (true) {
            if (cancelled || cancelledItems.contains(key)) return false
            val item = uploadRepository.queue.value
                .firstOrNull {
                    it.filePath == local.absolutePath ||
                        it.originalFilePath == local.absolutePath
                }
            if (item != null) {
                updateItem(key) { row ->
                    row.copy(
                        uploadStage = when (item.status) {
                            UploadStatus.COMPLETED, UploadStatus.SKIPPED -> CopyStage.COMPLETED
                            UploadStatus.FAILED -> CopyStage.FAILED
                            UploadStatus.STOPPED -> {
                                if (paused || pausedItems.contains(key)) CopyStage.PAUSED else CopyStage.FAILED
                            }
                            UploadStatus.QUEUED -> {
                                if (paused || pausedItems.contains(key)) CopyStage.PAUSED else CopyStage.QUEUED
                            }
                            else -> {
                                if (paused || pausedItems.contains(key)) CopyStage.PAUSED else CopyStage.UPLOADING
                            }
                        },
                        uploadedBytes = item.bytesUploaded,
                        uploadTotal = item.fileSize.takeIf { it > 0L } ?: row.uploadTotal,
                        uploadState = item.status.name,
                        error = item.error
                    )
                }
                val now = System.currentTimeMillis()
                val pausedNow = paused || pausedItems.contains(key)
                if (pausedNow) {
                    lastProgressAt = now
                } else if (item.bytesUploaded > lastBytes) {
                    lastBytes = item.bytesUploaded
                    lastProgressAt = now
                } else if (now - lastProgressAt > UPLOAD_HEAL_AFTER_MS &&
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
                        if (paused || pausedItems.contains(key)) {
                            updateItem(key) {
                                if (it.uploadStage != CopyStage.PAUSED) it.copy(uploadStage = CopyStage.PAUSED, uploadSpeed = 0L) else it
                            }
                            delay(350L)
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
                            it.copy(uploadStage = CopyStage.QUEUED, error = "Retrying ($attempt)…")
                        }
                        delay(retryDelayMs(attempt))
                        continue
                    }

                    else -> Unit
                }
            } else if (uploadItemIds[key] != null) {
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
        const val POLL_MS = 500L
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
