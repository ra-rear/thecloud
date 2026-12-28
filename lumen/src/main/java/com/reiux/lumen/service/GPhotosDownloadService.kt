package com.reiux.lumen.service

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import com.drdisagree.teledrive.presentation.common.Formatters
import com.reiux.lumen.LumenDownloadStatus
import com.reiux.lumen.LumenDownloadTracker
import com.reiux.lumen.LumenEngine
import com.reiux.lumen.R
import com.reiux.lumen.notification.LiveActivityCard
import com.reiux.lumen.notification.LiveActivityNotification
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Keeps G-photos "Save to device" downloads running in the background and shows their own
 * native live-update card with Pause/Resume and Cancel actions.
 */
class GPhotosDownloadService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var observeJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        createChannel()
        handleAction(intent?.action)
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
        observeStatus()
        return START_NOT_STICKY
    }

    private fun observeStatus() {
        if (observeJob?.isActive == true) return
        observeJob = scope.launch {
            LumenDownloadTracker.status.collect { status ->
                if (status == null) {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                } else {
                    runCatching {
                        getSystemService(android.app.NotificationManager::class.java)
                            ?.notify(NOTIFICATION_ID, buildNotification(status))
                    }
                }
            }
        }
    }

    private fun handleAction(action: String?) {
        if (action == ACTION_TOGGLE_PAUSE) {
            LumenEngine.get(applicationContext).downloadRepository.togglePause()
        }
    }

    override fun onDestroy() {
        observeJob?.cancel()
        observeJob = null
        scope.cancel()
        super.onDestroy()
    }

    private fun createChannel() {
        LiveActivityNotification.ensureChannel(this)
    }

    private fun buildNotification(status: LumenDownloadStatus?): Notification {
        val paused = status?.paused == true
        val percent = status?.progressPercent?.coerceIn(0, 100) ?: 0
        val title = when {
            paused -> getString(R.string.notif_live_download_paused)
            else -> getString(R.string.notif_live_downloading_gphotos)
        }
        val text = status?.currentFileName?.takeIf { it.isNotBlank() }
            ?: getString(R.string.notif_live_preparing)
        val metaParts = buildList {
            if (status != null && status.totalCount > 1) {
                val position = (status.completedCount + 1).coerceAtMost(status.totalCount)
                add(getString(R.string.notif_live_files_count, position, status.totalCount))
            }
            if (!paused && status != null && status.speedBytesPerSecond > 0L) {
                add(Formatters.speed(status.speedBytesPerSecond))
            }
        }
        val action = buildList {
            add(
                LiveActivityNotification.action(
                    this@GPhotosDownloadService,
                    if (paused) R.drawable.ic_notif_play else R.drawable.ic_notif_pause,
                    getString(if (paused) R.string.notif_action_resume else R.string.notif_action_pause),
                    togglePauseIntent(this@GPhotosDownloadService)
                )
            )
            add(
                LiveActivityNotification.action(
                    this@GPhotosDownloadService,
                    R.drawable.ic_notif_x,
                    getString(R.string.notif_action_cancel),
                    confirmCancelIntent(this@GPhotosDownloadService)
                )
            )
        }
        return LiveActivityNotification.build(
            this,
            LiveActivityCard(
                smallIcon = R.drawable.ic_lumen_notification,
                title = title,
                text = text,
                meta = metaParts.joinToString(" · ").ifBlank { null },
                publicTitle = getString(R.string.notif_live_public_gphotos_download),
                publicText = if (paused) getString(R.string.notif_live_paused) else getString(R.string.notif_live_in_progress),
                percent = percent,
                indeterminate = !paused && (status == null || (status.totalCount <= 1 && status.currentItemTotalBytes <= 0L)),
                paused = paused,
                accentColor = COLOR_GPHOTOS_DOWNLOAD,
                chipText = if (paused) getString(R.string.notif_live_paused) else "$percent%",
                contentIntent = LumenEngine.createLaunchPendingIntent(this, REQUEST_CODE_OPEN),
                actions = action
            )
        )
    }

    companion object {
        private const val NOTIFICATION_ID = 1010
        private const val ACTION_TOGGLE_PAUSE = "com.reiux.lumen.action.TOGGLE_DOWNLOAD_PAUSE"
        private const val REQUEST_CODE_OPEN = 11
        private const val REQUEST_CODE_TOGGLE = 12
        private const val REQUEST_CODE_CANCEL = 13
        private const val COLOR_GPHOTOS_DOWNLOAD = 0xFF7C3AED.toInt()

        fun togglePauseIntent(context: android.content.Context): PendingIntent {
            val intent = Intent(context, GPhotosDownloadService::class.java).apply {
                action = ACTION_TOGGLE_PAUSE
            }
            return PendingIntent.getForegroundService(
                context,
                REQUEST_CODE_TOGGLE,
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
        }

        fun confirmCancelIntent(context: android.content.Context): PendingIntent {
            val intent = (context.packageManager.getLaunchIntentForPackage(context.packageName)
                ?: Intent()).apply {
                action = "${context.packageName}.CONFIRM_CANCEL"
                putExtra("cancel_target", "gphotos_download")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            return PendingIntent.getActivity(
                context,
                REQUEST_CODE_CANCEL,
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
        }

    }
}
