package com.drdisagree.teledrive.core.transfer

import androidx.work.WorkerParameters
import com.drdisagree.teledrive.R
import com.drdisagree.teledrive.core.common.AppNotifications
import com.drdisagree.teledrive.core.telegram.TelegramSession
import com.drdisagree.teledrive.domain.model.TransferType
import com.drdisagree.teledrive.domain.repository.SettingsRepository
import com.drdisagree.teledrive.presentation.common.Formatters
import kotlinx.coroutines.delay

class TransferQueueWorker(
    private val appContext: android.content.Context,
    private val params: WorkerParameters,
    private val settingsRepository: SettingsRepository,
    private val appNotifications: AppNotifications,
    private val transferDao: TransferDao,
    private val driveLabels: DriveLabels,
    private val telegramSession: TelegramSession
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        var separate = emptySet<Long?>()

        try {
            transferDao.observeActive(1000, null).conflate().collect { active ->
                val tracker = DriveProgressTracker()
                val drives = tracker.update(
                    active = active,
                    openChatId = settingsRepository.preferences.first().storageChatId
                )

                drives.firstOrNull()?.let { drive ->
                    val notification = progressNotification(drive).build()
                    runCatching { setForeground(foregroundInfo(notification)) }
                }

                val others = drives.drop(1)
                others.forEach { drive ->
                    appNotifications.notifyDriveProgress(
                        chatId = drive.chatId,
                        notification = progressNotification(drive)
                            .setTimeoutAfter(120_000L)
                            .build()
                    )
                }

                val current = others.mapTo(HashSet()) { it.chatId }
                (separate - current).forEach { appNotifications.cancelDriveProgress(it) }
                separate = current

                delay(1_000L)
            }
        } finally {
            separate.forEach { appNotifications.cancelDriveProgress(it) }
        }

        return Result.success()
    }

    private fun failureTitleOf(`type`: TransferType): String = when {
        `type` == TransferType.UPLOAD || `type` == TransferType.BACKUP -> R.string.notification_upload_failed
        `type` == TransferType.DOWNLOAD -> R.string.notification_download_failed
        `type` == TransferType.RESTORE -> R.string.notification_download_failed
        else -> ""
    }

    private fun progressNotification(drive: DriveTransferProgress): NotificationCompat.Builder =
        NotificationCompat.Builder(appContext, AppNotifications.CHANNEL_TRANSFERS)
            .setSmallIcon(R.drawable.ic_notification)
            .setOngoing(true)
            .setContentTitle(titleOf(drive))
            .setContentText(drive.displayName)
            .setContentIntent(
                appNotifications.screenIntent(
                    AppNotifications.DESTINATION_TRANSFERS,
                    3,
                    drive.chatId
                )
            )
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)

    private fun titleOf(drive: DriveTransferProgress): String = when {
        drive.uploading && drive.downloading -> appContext.getString(
            R.string.notification_transferring_many, drive.position, drive.total
        )

        drive.total == 1 && drive.uploading ->
            appContext.getString(R.string.notification_uploading_one)

        drive.total == 1 -> appContext.getString(R.string.notification_downloading_one)

        drive.total == 1 && drive.downloading ->
            appContext.getString(R.string.notification_downloading_one)

        drive.uploading -> appContext.getString(
            R.string.notification_uploading_many, drive.position, drive.total
        )

        drive.downloading -> appContext.getString(
            R.string.notification_downloading_many, drive.position, drive.total
        )

        else -> appContext.getString(
            R.string.notification_downloading_many, drive.position, drive.total
        )
    }
}
