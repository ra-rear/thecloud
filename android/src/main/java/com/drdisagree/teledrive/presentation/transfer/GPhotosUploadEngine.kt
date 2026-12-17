package com.drdisagree.teledrive.presentation.transfer

import android.content.Context
import com.drdisagree.teledrive.core.common.AppResult
import com.drdisagree.teledrive.core.transfer.TransferScheduler
import com.drdisagree.teledrive.domain.model.FileCategory
import com.drdisagree.teledrive.domain.model.FileQuerySpec
import com.drdisagree.teledrive.domain.model.TransferState
import com.drdisagree.teledrive.domain.repository.FileRepository
import com.drdisagree.teledrive.domain.repository.SettingsRepository
import com.drdisagree.teledrive.domain.repository.TransferRepository
import com.drdisagree.teledrive.presentation.copy.UploadRunUi
import com.drdisagree.teledrive.presentation.copy.UploadToGPhotosRequest
import com.reiux.lumen.data.model.AlbumTargetMode
import com.reiux.lumen.data.model.GoogleAccount
import com.reiux.lumen.data.model.UploadStatus
import com.reiux.lumen.data.repository.AccountRepository
import com.reiux.lumen.data.repository.UploadRepository
import com.reiux.lumen.util.LumenLogger
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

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

    private val _state = MutableStateFlow(UploadRunUi())
    val state: StateFlow<UploadRunUi> = _state.asStateFlow()

    private var job: Job? = null

    @Volatile private var cancelled = false
    private val cancelledItems = ConcurrentHashMap.newKeySet<String>()

    val isRunning: Boolean get() = job?.isActive == true

    fun start(request: UploadToGPhotosRequest, albumTitle: String?): Boolean {
        if (isRunning) return false
        if (request.fileIds.isEmpty() && request.folderId == null) return false
        val account = accountRepository.selectedAccount.value ?: return false
        cancelled = false
        cancelledItems.clear()
        job = scope.launch {
            try {
                run(request, albumTitle, account)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                LumenLogger.w(TAG) { "Copy to G-photos failed: ${e.message}" }
                _state.update { it.copy(active = false) }
            } finally {
                _state.update { it.copy(active = false, currentName = null) }
            }
        }
        return true
    }

    fun cancel() {
        if (!isRunning) return
        cancelled = true
        job?.cancel()
    }

    private suspend fun run(
        request: UploadToGPhotosRequest,
        albumTitle: String?,
        account: GoogleAccount
    ) {
        val files = resolveFiles(request)
        if (files.isEmpty()) return
        _state.value = UploadRunUi(
            active = true,
            total = files.size,
            albumTitle = albumTitle
        )

        // Enqueue as each file becomes local, then wait for the uploads at the end: the
        // G-photos upload workers can then run several files in parallel.
        val queued = mutableListOf<Pair<File, Boolean>>()
        for (driveFile in files) {
            if (cancelled) break
            _state.update { it.copy(currentName = driveFile.name) }
            val prepared = try {
                prepareLocal(driveFile)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                LumenLogger.w(TAG) { "Failed to prepare ${driveFile.name}: ${e.message}" }
                null
            }
            if (prepared == null) {
                _state.update {
                    it.copy(finished = it.finished + 1, failed = it.failed + 1)
                }
                continue
            }
            val (local, owned) = prepared
            uploadRepository.enqueueFiles(
                files = listOf(local),
                account = account,
                storageSaver = false,
                targetAlbumMode = if (albumTitle != null) {
                    AlbumTargetMode.CUSTOM_NAME
                } else {
                    AlbumTargetMode.NONE
                },
                customAlbumName = albumTitle
            )
            queued += local to owned
        }

        for ((local, owned) in queued) {
            val uploaded = awaitUpload(local.absolutePath)
            if (owned && uploaded) runCatching { local.delete() }
            _state.update {
                it.copy(
                    finished = it.finished + 1,
                    failed = if (uploaded) it.failed else it.failed + 1,
                    currentName = local.name
                )
            }
        }
    }

    private suspend fun resolveFiles(request: UploadToGPhotosRequest): List<com.drdisagree.teledrive.domain.model.DriveFile> {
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
    private suspend fun prepareLocal(
        driveFile: com.drdisagree.teledrive.domain.model.DriveFile
    ): Pair<File, Boolean>? {
        driveFile.localPath?.let(::File)?.takeIf { it.isFile }?.let { return it to false }
        if (transferRepository.enqueueDownload(driveFile.id) is AppResult.Failure) {
            throw IllegalStateException("Could not queue the download of ${driveFile.name}")
        }
        val local = awaitDownload(driveFile.id) ?: return null
        return local to true
    }

    /** Waits for the queued TeleDrive download and returns the local path it produced. */
    private suspend fun awaitDownload(fileId: String): File? {
        val startedAt = System.currentTimeMillis()
        var lastProgressAt = startedAt
        var lastBytes = -1L
        var sawTask = false
        while (true) {
            if (cancelled) return null
            val task = transferRepository.latestForFile(fileId)
            if (task != null) {
                sawTask = true
                val now = System.currentTimeMillis()
                if (task.transferredBytes > lastBytes) {
                    lastBytes = task.transferredBytes
                    lastProgressAt = now
                }
                when (task.state) {
                    TransferState.COMPLETED -> {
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
                    else -> if (now - lastProgressAt > DOWNLOAD_STALL_MS) {
                        transferScheduler.kick(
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
    private suspend fun awaitUpload(path: String): Boolean {
        while (true) {
            if (cancelled) return false
            val item = uploadRepository.queue.value.firstOrNull { it.filePath == path }
            if (item != null) {
                when (item.status) {
                    UploadStatus.COMPLETED, UploadStatus.SKIPPED -> return true
                    UploadStatus.FAILED, UploadStatus.STOPPED -> return false
                    else -> Unit
                }
            }
            delay(POLL_MS)
        }
    }

    private companion object {
        const val TAG = "GPhotosUpload"
        const val POLL_MS = 500L
        const val FIRST_TASK_TIMEOUT_MS = 60_000L
        const val DOWNLOAD_STALL_MS = 120_000L
        const val LOCAL_PATH_GRACE_MS = 10_000L
    }
}
