package com.drdisagree.teledrive.presentation.transfer

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import androidx.annotation.RequiresApi
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.drdisagree.teledrive.R
import com.drdisagree.teledrive.presentation.copy.CopyRunUi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Foreground service that keeps the process alive while a G-photos -> TeleDrive copy runs, so
 * the copy continues when the app goes to the background. It stops itself when the run ends;
 * a run interrupted by the process dying is restored from disk by the engine and can be
 * resumed from the home tab.
 */
class GPhotosCopyService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val engine = GPhotosCopyHolder.current()
        if (engine == null) {
            stopSelf()
            return START_NOT_STICKY
        }
        createChannel()
        val notification = buildNotification(engine.state.value.run)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
        scope.launch {
            engine.state.collect { state ->
                val run = state.run
                if (run == null || !run.active) {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                } else {
                    runCatching {
                        NotificationManagerCompat.from(this@GPhotosCopyService)
                            .notify(NOTIFICATION_ID, buildNotification(run))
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
                "G-photos copy",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Progress of copies from G-photos to TeleDrive"
                setShowBadge(false)
            }
        )
    }

    private fun buildNotification(run: CopyRunUi?): Notification {
        val openApp = packageManager.getLaunchIntentForPackage(packageName)
        val contentIntent = openApp?.let {
            PendingIntent.getActivity(
                this,
                REQUEST_CODE_OPEN,
                it,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
        val percent = run?.percent?.coerceIn(0, 100) ?: 0
        val title = when {
            run == null -> "Copying"
            run.paused -> "Copying paused"
            else -> "Copying · $percent%"
        }
        val text = if (run == null) "Preparing…" else "${run.finished} of ${run.total} files"
        val subText = if (run != null && run.active) {
            run.currentName ?: run.destination ?: "Waiting…"
        } else null
        val chipText = when {
            run == null -> "Copy"
            run.paused -> "Paused"
            else -> "$percent%"
        }

        if (Build.VERSION.SDK_INT >= 36) {
            return buildApi36Notification(
                title = title,
                text = text,
                subText = subText,
                chipText = chipText,
                percent = percent,
                indeterminate = run == null || !run.active,
                contentIntent = contentIntent
            )
        }

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(0xFF00BFA6.toInt())
            .setContentTitle(title)
            .setContentText(text)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setGroup(GROUP_KEY)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
        if (contentIntent != null) builder.setContentIntent(contentIntent)
        if (subText != null) builder.setSubText(subText)
        if (run != null && run.active) {
            builder.setProgress(100, percent, false)
        } else {
            builder.setProgress(0, 0, true)
        }
        return builder.build()
    }

    @RequiresApi(36)
    private fun buildApi36Notification(
        title: String,
        text: String,
        subText: String?,
        chipText: String,
        percent: Int,
        indeterminate: Boolean,
        contentIntent: PendingIntent?
    ): Notification {
        val builder = Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(0xFF00BFA6.toInt())
            .setContentTitle(title)
            .setContentText(text)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setGroup(GROUP_KEY)
            .setCategory(Notification.CATEGORY_PROGRESS)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
            .setProgress(100, percent, indeterminate)
            .setShortCriticalText(chipText)
            .addExtras(Bundle().apply {
                putBoolean("android.requestPromotedOngoing", true)
            })
        if (contentIntent != null) builder.setContentIntent(contentIntent)
        if (subText != null) builder.setSubText(subText)
        if (Build.VERSION.SDK_INT >= 37) {
            builder.setRequestPromotedOngoing(true)
        } else {
            try {
                builder.javaClass
                    .getMethod("setRequestPromotedOngoing", Boolean::class.javaPrimitiveType)
                    .invoke(builder, true)
            } catch (_: Exception) {}
        }
        return builder.build()
    }

    private companion object {
        const val CHANNEL_ID = "gphotos_copy"
        const val GROUP_KEY = "gphotos_copy"
        const val NOTIFICATION_ID = 4102
        const val REQUEST_CODE_OPEN = 41
    }
}
