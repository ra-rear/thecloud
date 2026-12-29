package com.drdisagree.teledrive.core.transfer

import android.app.Notification
import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import com.drdisagree.teledrive.R
import com.drdisagree.teledrive.core.common.AppNotifications
import com.drdisagree.teledrive.core.telegram.TelegramSession
import com.drdisagree.teledrive.data.local.dao.TransferDao
import com.drdisagree.teledrive.data.local.entity.TransferEntity
import com.drdisagree.teledrive.domain.model.TransferState
import com.drdisagree.teledrive.domain.model.TransferType
import com.drdisagree.teledrive.domain.repository.SettingsRepository
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/** Expedited with a dataSync foreground service, so long transfers survive app death and support Live Alerts. */
class TransferQueueWorker(
    appContext: Context,
    params: WorkerParameters,
    private val drainer: TransferQueueDrainer,
    private val settingsRepository: SettingsRepository,
    private val appNotifications: AppNotifications,
    private val transferDao: TransferDao,
    private val driveLabels: DriveLabels,
    private val telegramSession: TelegramSession
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        if (!drainer.hasRunnableWork()) return Result.success()
        if (!telegramSession.ensureReady()) return Result.retry()
        appNotifications.createChannels()

        val ongoingTransfers = MutableStateFlow<List<TransferEntity>>(emptyList())
        val seenTransfers = LinkedHashMap<String, TransferEntity>()
        var lastPrimaryKind: TransferCardKind? = null
        var lastPrimarySpec: TransferCardSpec? = null
        var lastStandaloneKind: TransferCardKind? = null
        var lastStandaloneSpec: TransferCardSpec? = null

        suspend fun postForeground(notification: Notification) {
            runCatching { setForeground(foregroundInfo(notification)) }
        }

        suspend fun ongoingRows(): List<TransferEntity> =
            transferDao.observeActive(PROGRESS_ROW_LIMIT).first() +
                transferDao.observePaused(PROGRESS_ROW_LIMIT).first()

        val initialActive = runCatching { ongoingRows() }.getOrDefault(emptyList())
        initialActive.forEach { seenTransfers[it.id] = it }
        ongoingTransfers.value = initialActive
        // Take over from any standalone cards left by a previous worker run (e.g. paused cards).
        TransferLiveAlert.cancelAllStandalone(applicationContext)

        val openIntent = TransferLiveAlert.openIntent(applicationContext)
        val uploadSpec = TransferLiveAlert.snapshot(
            applicationContext,
            TransferCardKind.UPLOAD,
            initialActive,
            seenTransfers.values
        )
        val downloadSpec = TransferLiveAlert.snapshot(
            applicationContext,
            TransferCardKind.DOWNLOAD,
            initialActive,
            seenTransfers.values
        )
        val initialPrimaryKind = when {
            uploadSpec != null -> TransferCardKind.UPLOAD
            downloadSpec != null -> TransferCardKind.DOWNLOAD
            else -> null
        }
        val initialPrimarySpec = when (initialPrimaryKind) {
            TransferCardKind.UPLOAD -> uploadSpec
            TransferCardKind.DOWNLOAD -> downloadSpec
            null -> null
        }
        if (initialPrimaryKind != null && initialPrimarySpec != null) {
            postForeground(
                TransferLiveAlert.buildNotification(
                    applicationContext,
                    initialPrimaryKind,
                    initialPrimarySpec,
                    openIntent
                )
            )
            lastPrimaryKind = initialPrimaryKind
            lastPrimarySpec = initialPrimarySpec
        } else {
            // Only copy-owned queue rows are active; those are rendered by the copy card, so
            // drop the idle WorkManager foreground notification that was posted before doWork.
            runCatching {
                applicationContext.getSystemService(android.app.NotificationManager::class.java)
                    ?.cancel(TransferLiveAlert.NOTIFICATION_ID_FOREGROUND)
            }
        }

        try {
            val result = coroutineScope {
                val track = launch {
                    combine(
                        transferDao.observeActive(PROGRESS_ROW_LIMIT),
                        transferDao.observePaused(PROGRESS_ROW_LIMIT)
                    ) { active, paused -> active + paused }
                        .conflate()
                        .collect { rows ->
                            rows.forEach { seenTransfers[it.id] = it }
                            ongoingTransfers.value = rows
                        }
                }
                val progress = launch {
                    while (isActive) {
                        val rows = ongoingTransfers.value
                        val uploadSpecNow = TransferLiveAlert.snapshot(
                            applicationContext,
                            TransferCardKind.UPLOAD,
                            rows,
                            seenTransfers.values
                        )
                        val downloadSpecNow = TransferLiveAlert.snapshot(
                            applicationContext,
                            TransferCardKind.DOWNLOAD,
                            rows,
                            seenTransfers.values
                        )
                        val primaryKind = when {
                            uploadSpecNow != null -> TransferCardKind.UPLOAD
                            downloadSpecNow != null -> TransferCardKind.DOWNLOAD
                            else -> null
                        }
                        if (primaryKind != null) {
                            val primarySpec = if (primaryKind == TransferCardKind.UPLOAD) {
                                uploadSpecNow!!
                            } else {
                                downloadSpecNow!!
                            }
                            if (primaryKind != lastPrimaryKind || primarySpec != lastPrimarySpec) {
                                val notification = TransferLiveAlert.buildNotification(
                                    applicationContext,
                                    primaryKind,
                                    primarySpec,
                                    openIntent
                                )
                                postForeground(notification)
                                lastPrimaryKind = primaryKind
                                lastPrimarySpec = primarySpec
                                TransferLiveAlert.cancelStandalone(applicationContext, primaryKind)
                                if (lastStandaloneKind == primaryKind) {
                                    lastStandaloneKind = null
                                    lastStandaloneSpec = null
                                }
                            }
                            val secondaryKind = if (primaryKind == TransferCardKind.UPLOAD) {
                                TransferCardKind.DOWNLOAD
                            } else {
                                TransferCardKind.UPLOAD
                            }
                            val secondarySpec = if (secondaryKind == TransferCardKind.UPLOAD) {
                                uploadSpecNow
                            } else {
                                downloadSpecNow
                            }
                            if (secondarySpec != null) {
                                if (secondaryKind != lastStandaloneKind || secondarySpec != lastStandaloneSpec) {
                                    val notification = TransferLiveAlert.buildNotification(
                                        applicationContext,
                                        secondaryKind,
                                        secondarySpec,
                                        openIntent,
                                        standalone = true
                                    )
                                    TransferLiveAlert.postStandalone(
                                        applicationContext,
                                        secondaryKind,
                                        notification
                                    )
                                    lastStandaloneKind = secondaryKind
                                    lastStandaloneSpec = secondarySpec
                                }
                            } else if (lastStandaloneKind == secondaryKind) {
                                TransferLiveAlert.cancelStandalone(applicationContext, secondaryKind)
                                lastStandaloneKind = null
                                lastStandaloneSpec = null
                            }
                        } else if (lastPrimaryKind != null || lastStandaloneKind != null) {
                            // Only copy-owned queue work is left; its copy card is shown by the
                            // copy service, so drop the queue cards instead of leaving stale ones.
                            if (lastPrimaryKind != null) {
                                runCatching {
                                    applicationContext.getSystemService(android.app.NotificationManager::class.java)
                                        ?.cancel(TransferLiveAlert.NOTIFICATION_ID_FOREGROUND)
                                }
                            }
                            lastPrimaryKind = null
                            lastPrimarySpec = null
                            lastStandaloneKind = null
                            lastStandaloneSpec = null
                            TransferLiveAlert.cancelAllStandalone(applicationContext)
                        }
                        delay(PROGRESS_INTERVAL_MS)
                    }
                }
                try {
                    drainer.drain(
                        isStopped = { isStopped },
                        onTerminalFailure = { transfer ->
                            if (settingsRepository.preferences.first().failureNotifications) {
                                appNotifications.notifyFailure(
                                    title = driveLabels.titled(
                                        applicationContext.getString(
                                            when (transfer.type) {
                                                TransferType.UPLOAD,
                                                TransferType.BACKUP -> R.string.notification_upload_failed

                                                TransferType.DOWNLOAD,
                                                TransferType.RESTORE -> R.string.notification_download_failed
                                            }
                                        ),
                                        transfer.chatId
                                    ),
                                    message = transfer.displayName,
                                    chatId = transfer.chatId
                                )
                            }
                        }
                    )
                } finally {
                    track.cancel()
                    progress.cancel()
                }
            }
            return when (result) {
                TransferDrainResult.COMPLETED ->
                    // A transfer queued while the drain was finishing would otherwise sit
                    // QUEUED until the next kick, which may never come (the unique-work chain
                    // can be cancelled as a whole when the system stops this worker).
                    if (drainer.hasRunnableWork()) Result.retry() else Result.success()

                TransferDrainResult.INTERRUPTED -> Result.retry()
            }
        } finally {
            withContext(NonCancellable) {
                // WorkManager removes its foreground notification when the worker returns.
                // Keep any still ongoing (especially paused) activity alive as standalone
                // live cards so Resume/Pause remains available without a running worker.
                val remaining = withTimeoutOrNull(800L) { ongoingRows() }
                    ?: ongoingTransfers.value
                remaining.forEach { seenTransfers[it.id] = it }
                TransferCardKind.entries.forEach { kind ->
                    val spec = TransferLiveAlert.snapshot(
                        applicationContext,
                        kind,
                        remaining,
                        seenTransfers.values
                    )
                    if (spec != null) {
                        val notification = TransferLiveAlert.buildNotification(
                            applicationContext,
                            kind,
                            spec,
                            openIntent,
                            standalone = true
                        )
                        TransferLiveAlert.postStandalone(applicationContext, kind, notification)
                    } else {
                        TransferLiveAlert.cancelStandalone(applicationContext, kind)
                    }
                }
            }
        }
    }

    override suspend fun getForegroundInfo(): ForegroundInfo {
        val rows = runCatching { ongoingRows() }.getOrDefault(emptyList())
        val uploadSpec = TransferLiveAlert.snapshot(
            applicationContext,
            TransferCardKind.UPLOAD,
            rows,
            rows
        )
        val downloadSpec = TransferLiveAlert.snapshot(
            applicationContext,
            TransferCardKind.DOWNLOAD,
            rows,
            rows
        )
        val kind = when {
            uploadSpec != null -> TransferCardKind.UPLOAD
            downloadSpec != null -> TransferCardKind.DOWNLOAD
            else -> TransferCardKind.UPLOAD
        }
        val spec = uploadSpec ?: downloadSpec ?: TransferLiveAlert.idleSpec(applicationContext, kind)
        val notification = TransferLiveAlert.buildNotification(
            applicationContext,
            kind,
            spec,
            TransferLiveAlert.openIntent(applicationContext)
        )
        return foregroundInfo(notification)
    }

    private suspend fun ongoingRows(): List<TransferEntity> =
        transferDao.observeActive(PROGRESS_ROW_LIMIT).first() +
            transferDao.observePaused(PROGRESS_ROW_LIMIT).first()

    private fun foregroundInfo(notification: Notification): ForegroundInfo {
        val id = TransferLiveAlert.NOTIFICATION_ID_FOREGROUND
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(id, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            ForegroundInfo(id, notification)
        }
    }

    companion object {
        const val UNIQUE_NAME = "transfer_queue"
        private const val PROGRESS_ROW_LIMIT = 1000
        private const val PROGRESS_INTERVAL_MS = 200L
    }
}
