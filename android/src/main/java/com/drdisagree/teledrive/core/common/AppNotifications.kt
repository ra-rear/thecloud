package com.drdisagree.teledrive.core.common

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.drdisagree.teledrive.BuildConfig
import com.drdisagree.teledrive.R
import com.drdisagree.teledrive.presentation.MainActivity

class AppNotifications(
    private val context: Context
) {

    @SuppressLint("MissingPermission")
    fun notifyFailure(title: String, message: String, chatId: Long? = null) {
        if (!hasPermission()) return
        val notification = NotificationCompat.Builder(context, CHANNEL_FAILURES)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(message)
            .setContentIntent(screenIntent(DESTINATION_TRANSFERS, REQUEST_FAILURE, chatId))
            .setAutoCancel(true)
            .build()
        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_FAILURE, notification)
        }
    }

    @SuppressLint("MissingPermission")
    fun notifyBackupResult(title: String, message: String, chatId: Long? = null) {
        if (!hasPermission()) return
        val notification = NotificationCompat.Builder(context, CHANNEL_BACKUP)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(message)
            .setContentIntent(screenIntent(DESTINATION_TRANSFERS, REQUEST_BACKUP, chatId))
            .setAutoCancel(true)
            .build()
        runCatching {
            NotificationManagerCompat.from(context)
                .notify(driveTag(chatId), NOTIFICATION_ID_BACKUP, notification)
        }
    }

    @SuppressLint("MissingPermission")
    fun notifyBackupIssue(title: String, message: String, chatId: Long? = null) {
        if (!hasPermission()) return
        val notification = NotificationCompat.Builder(context, CHANNEL_BACKUP)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(message)
            .setContentIntent(screenIntent(DESTINATION_TRANSFERS, REQUEST_BACKUP, chatId))
            .setAutoCancel(true)
            .build()
        runCatching {
            NotificationManagerCompat.from(context)
                .notify(driveTag(chatId), NOTIFICATION_ID_BACKUP_ISSUE, notification)
        }
    }

    fun cancelForDrive(notificationId: Int, chatId: Long?) {
        runCatching {
            NotificationManagerCompat.from(context).cancel(driveTag(chatId), notificationId)
        }
    }

    private fun driveTag(chatId: Long?): String = "drive:$chatId"

    fun screenIntent(
        destination: String,
        requestCode: Int,
        chatId: Long? = null
    ): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            action = ACTION_OPEN_DESTINATION
            putExtra(EXTRA_DESTINATION, destination)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (chatId != null) {
                data = Uri.fromParts(DRIVE_SCHEME, chatId.toString(), null)
                putExtra(EXTRA_CHAT_ID, chatId)
            }
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun hasPermission(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED

    fun createChannels() {
        val manager = NotificationManagerCompat.from(context)
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_TRANSFERS,
                context.getString(R.string.notification_channel_transfers),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = context.getString(R.string.notification_channel_transfers_desc)
            }
        )
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_BACKUP,
                context.getString(R.string.notification_channel_backup),
                NotificationManager.IMPORTANCE_LOW
            ).apply { description = context.getString(R.string.notification_channel_backup_desc) }
        )
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_UPDATES,
                context.getString(R.string.notification_channel_updates),
                NotificationManager.IMPORTANCE_LOW
            ).apply { description = context.getString(R.string.notification_channel_updates_desc) }
        )
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_STREAMING,
                context.getString(R.string.notification_channel_streaming),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = context.getString(R.string.notification_channel_streaming_desc)
            }
        )
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_FAILURES,
                context.getString(R.string.notification_channel_failures),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply { description = context.getString(R.string.notification_channel_failures_desc) }
        )
    }

    companion object {
        const val ACTION_OPEN_DESTINATION = "${BuildConfig.APPLICATION_ID}.OPEN"
        const val EXTRA_DESTINATION = "destination"
        const val EXTRA_CHAT_ID = "chat_id"
        const val EXTRA_VERSION = "version"
        private const val DRIVE_SCHEME = "drive"

        /** Notification cancel actions open the app so the cancel can be confirmed first. */
        const val ACTION_CONFIRM_CANCEL = "${BuildConfig.APPLICATION_ID}.CONFIRM_CANCEL"
        const val EXTRA_CANCEL_TARGET = "cancel_target"
        const val CANCEL_TARGET_TRANSFERS = "transfers"
        const val CANCEL_TARGET_TRANSFER_UPLOAD = "transfer_upload"
        const val CANCEL_TARGET_TRANSFER_DOWNLOAD = "transfer_download"
        const val CANCEL_TARGET_LUMEN = "lumen"
        const val CANCEL_TARGET_GPHOTOS_DOWNLOAD = "gphotos_download"
        const val CANCEL_TARGET_GPHOTOS_COPY = "gphotos_copy"
        const val CANCEL_TARGET_GPHOTOS_UPLOAD_COPY = "gphotos_upload_copy"
        const val DESTINATION_TRANSFERS = NotificationDestinations.TRANSFERS
        const val DESTINATION_FILES = NotificationDestinations.FILES
        const val DESTINATION_NOTE = NotificationDestinations.NOTE
        const val DESTINATION_UPDATE = NotificationDestinations.UPDATE
        private const val REQUEST_FAILURE = 1
        private const val REQUEST_BACKUP = 2
        private const val REQUEST_QUEUE = 3
        private const val REQUEST_UPDATE = 4
        private const val REQUEST_SKIP = 5
        const val CHANNEL_TRANSFERS = "transfers"
        const val CHANNEL_BACKUP = "backup"
        const val CHANNEL_FAILURES = "failures"
        const val CHANNEL_UPDATES = "updates"
        const val CHANNEL_STREAMING = "streaming"
        const val NOTIFICATION_ID_TRANSFER_QUEUE = 1001
        const val NOTIFICATION_ID_BACKUP = 1002
        const val NOTIFICATION_ID_FAILURE = 1003
        const val NOTIFICATION_ID_UPDATE = 1004
        const val NOTIFICATION_ID_PUBLISH = 1005
        const val NOTIFICATION_ID_STREAM = 1006
        const val NOTIFICATION_ID_FREE_UP_SPACE = 1007
        const val NOTIFICATION_ID_BACKUP_ISSUE = 1009
    }
}
