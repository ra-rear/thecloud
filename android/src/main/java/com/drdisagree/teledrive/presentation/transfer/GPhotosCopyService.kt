package com.drdisagree.teledrive.presentation.transfer

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder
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
                0,
                it,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
        val title = when {
            run == null -> "Copying from G-photos"
            run.paused -> "Copy paused"
            else -> "Copying from G-photos · ${run.percent}%"
        }
        val text = run?.currentName
            ?: run?.destination
            ?: "Preparing…"
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
        if (contentIntent != null) builder.setContentIntent(contentIntent)
        if (run != null && run.active) {
            builder.setProgress(100, run.percent, false)
            val sub = buildString {
                append("${run.finished}/${run.total} done")
                if (run.failed > 0) append(" · ${run.failed} failed")
            }
            builder.setSubText(sub)
        } else {
            builder.setProgress(0, 0, true)
        }
        return builder.build()
    }

    private companion object {
        const val CHANNEL_ID = "gphotos_copy"
        const val NOTIFICATION_ID = 4102
    }
}
