package com.reiux.lumen.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import androidx.annotation.RequiresApi
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.reiux.lumen.LumenDownloadStatus
import com.reiux.lumen.LumenDownloadTracker
import com.reiux.lumen.LumenEngine
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Keeps G-photos "Save to device" downloads running while the app is in the background and
 * surfaces them in the notification panel (with a promoted ongoing chip on Android 16).
 *
 * The download work itself runs in [LumenEngine.backgroundScope]; this service only holds the
 * process in the foreground until [LumenDownloadTracker] reports that everything finished.
 */
class GPhotosDownloadService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        createChannel()
        val initial = buildNotification(LumenDownloadTracker.status.value)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                initial,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            startForeground(NOTIFICATION_ID, initial)
        }
        scope.launch {
            LumenDownloadTracker.status.collect { status ->
                if (status == null) {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                } else {
                    runCatching {
                        NotificationManagerCompat.from(this@GPhotosDownloadService)
                            .notify(NOTIFICATION_ID, buildNotification(status))
                    }
                }
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                "G-photos downloads",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Progress of downloads from G-photos to this device"
                setShowBadge(false)
            }
        )
    }

    private fun buildNotification(status: LumenDownloadStatus?): Notification {
        val percent = status?.progressPercent?.coerceIn(0, 100) ?: 0
        val title = if (status == null) {
            "Downloading"
        } else {
            "Downloading · $percent%"
        }
        val text = status?.currentFileName
            ?: status?.let { "${it.completedCount} of ${it.totalCount} files" }
            ?: "Preparing…"
        val speed = status?.speedBytesPerSecond?.takeIf { it > 0L }?.let(::formatSpeed)
        val openIntent = LumenEngine.createLaunchPendingIntent(this, REQUEST_CODE_OPEN)

        if (Build.VERSION.SDK_INT >= 36) {
            return buildApi36Notification(
                title = title,
                text = text,
                speed = speed,
                chipText = if (status == null) "DL" else "$percent%",
                percent = percent,
                indeterminate = status == null,
                openIntent = openIntent
            )
        }

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(com.reiux.lumen.R.drawable.ic_lumen_notification)
            .setColor(0xFF7C3AED.toInt())
            .setContentTitle(title)
            .setContentText(text)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setGroup(GROUP_KEY)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setProgress(100, percent, status == null)
            .setContentIntent(openIntent)
            .addExtras(Bundle().apply {
                putBoolean("android.requestPromotedOngoing", true)
            })
        if (speed != null) builder.setSubText(speed)
        return builder.build()
    }

    @RequiresApi(36)
    private fun buildApi36Notification(
        title: String,
        text: String,
        speed: String?,
        chipText: String,
        percent: Int,
        indeterminate: Boolean,
        openIntent: PendingIntent
    ): Notification {
        val builder = Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(com.reiux.lumen.R.drawable.ic_lumen_notification)
            .setColor(0xFF7C3AED.toInt())
            .setContentTitle(title)
            .setContentText(text)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setGroup(GROUP_KEY)
            .setCategory(Notification.CATEGORY_PROGRESS)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
            .setProgress(100, percent, indeterminate)
            .setContentIntent(openIntent)
            .setShortCriticalText(chipText)
            .addExtras(Bundle().apply {
                putBoolean("android.requestPromotedOngoing", true)
            })
        if (Build.VERSION.SDK_INT >= 37) {
            builder.setRequestPromotedOngoing(true)
        } else {
            try {
                builder.javaClass
                    .getMethod("setRequestPromotedOngoing", Boolean::class.javaPrimitiveType)
                    .invoke(builder, true)
            } catch (_: Exception) {}
        }
        if (speed != null) builder.setSubText(speed)
        return builder.build()
    }

    private fun formatSpeed(bytesPerSecond: Long): String {
        val bps = bytesPerSecond.coerceAtLeast(0L).toDouble()
        val kb = 1024.0
        val mb = kb * 1024.0
        return when {
            bps >= mb -> String.format(Locale.US, "%.1f MB/s", bps / mb)
            bps >= kb -> String.format(Locale.US, "%.0f KB/s", bps / kb)
            else -> "${bps.toLong()} B/s"
        }
    }

    private companion object {
        const val CHANNEL_ID = "lumen_downloads"
        const val GROUP_KEY = "lumen_downloads"
        const val NOTIFICATION_ID = 1010
        const val REQUEST_CODE_OPEN = 11
    }
}
