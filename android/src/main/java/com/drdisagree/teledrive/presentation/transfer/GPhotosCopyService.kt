package com.drdisagree.teledrive.presentation.transfer

import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import com.drdisagree.teledrive.core.common.AppNotifications
import com.drdisagree.teledrive.presentation.MainActivity
import com.drdisagree.teledrive.presentation.copy.CopyDirection
import com.reiux.lumen.notification.LiveActivityNotification
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Foreground service that keeps the process alive while a G-photos -> TeleDrive copy runs, so
 * the copy continues when the app goes to the background. It owns the copy's individual live
 * card with Pause/Resume and Cancel actions and stops itself when the run ends.
 */
class GPhotosCopyService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var observeJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        LiveActivityNotification.ensureChannel(this)
        val engine = GPhotosCopyHolder.current()
        if (engine == null) {
            startForegroundSafely(buildNotification(null))
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }
        if (intent?.action == ACTION_TOGGLE_PAUSE) {
            engine.togglePause()
        }
        val notification = buildNotification(engine.state.value.run)
        startForegroundSafely(notification)
        if (observeJob?.isActive != true) {
            observeJob = scope.launch {
                var lastRun: com.drdisagree.teledrive.presentation.copy.CopyRunUi? = null
                var first = true
                while (isActive) {
                    val run = engine.state.value.run
                    if (run == null && !engine.isRunning) {
                        stopForeground(STOP_FOREGROUND_REMOVE)
                        stopSelf()
                        return@launch
                    }
                    if (run != null && !run.active) {
                        stopForeground(STOP_FOREGROUND_REMOVE)
                        stopSelf()
                        return@launch
                    }
                    if (first || run != lastRun) {
                        first = false
                        lastRun = run
                        runCatching {
                            getSystemService(android.app.NotificationManager::class.java)
                                ?.notify(NOTIFICATION_ID, buildNotification(run))
                        }
                    }
                    kotlinx.coroutines.delay(150L)
                }
            }
        }
        return START_NOT_STICKY
    }

    private fun startForegroundSafely(notification: android.app.Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    override fun onDestroy() {
        observeJob?.cancel()
        observeJob = null
        scope.cancel()
        super.onDestroy()
    }

    private fun buildNotification(run: com.drdisagree.teledrive.presentation.copy.CopyRunUi?): android.app.Notification {
        val direction = run?.direction ?: CopyDirection.TO_TELEDRIVE
        return CopyLiveAlert.buildNotification(
            context = this,
            run = run,
            direction = direction,
            openIntent = openIntent(),
            togglePauseIntent = togglePauseIntent(),
            cancelIntent = confirmCancelIntent()
        )
    }

    private fun togglePauseIntent(): PendingIntent {
        val intent = Intent(this, GPhotosCopyService::class.java).apply {
            action = ACTION_TOGGLE_PAUSE
        }
        return PendingIntent.getForegroundService(
            this,
            REQUEST_CODE_TOGGLE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun confirmCancelIntent(): PendingIntent {
        val intent = Intent(this, MainActivity::class.java).apply {
            action = AppNotifications.ACTION_CONFIRM_CANCEL
            putExtra(
                AppNotifications.EXTRA_CANCEL_TARGET,
                AppNotifications.CANCEL_TARGET_GPHOTOS_COPY
            )
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        return PendingIntent.getActivity(
            this,
            REQUEST_CODE_CANCEL,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun openIntent(): PendingIntent {
        val intent = Intent(this, MainActivity::class.java).apply {
            action = AppNotifications.ACTION_OPEN_DESTINATION
            putExtra(AppNotifications.EXTRA_DESTINATION, AppNotifications.DESTINATION_TRANSFERS)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        return PendingIntent.getActivity(
            this,
            REQUEST_CODE_OPEN,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        const val NOTIFICATION_ID = 4102
        const val ACTION_TOGGLE_PAUSE = "com.drdisagree.teledrive.flow.ACTION_TOGGLE_COPY_PAUSE"
        private const val REQUEST_CODE_OPEN = 41
        private const val REQUEST_CODE_TOGGLE = 42
        private const val REQUEST_CODE_CANCEL = 43
    }
}
