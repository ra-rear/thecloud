package com.reiux.lumen.service

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.reiux.lumen.LumenEngine
import com.reiux.lumen.R
import com.reiux.lumen.notification.UploadLiveAlert
import com.reiux.lumen.notification.UploadLiveSnapshot
import com.reiux.lumen.util.LumenLogger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class UploadForegroundService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var observeJob: Job? = null
    private var notificationDismissed = false
    private var lastStartId: Int = -1
    private var foregroundStarted = false
    private var foregroundBlocked = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        notificationDismissed = false
        LumenLogger.d("Service") { "UploadForegroundService onCreate" }
        ensureNotificationChannel(this)
        // Promotion happens in onStartCommand so action-only notification taps can be handled
        // without momentarily showing a second foreground notification (e.g. while TeleDrive
        // owns the unified card).
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        lastStartId = startId
        val action = intent?.action
        LumenLogger.d("Service") {
            "UploadForegroundService onStartCommand flags=$flags startId=$startId action=$action"
        }
        ensureNotificationChannel(this)

        if (foregroundBlocked) {
            isRunning = false
            stopSelf(startId)
            return START_NOT_STICKY
        }

        isRunning = true
        notificationDismissed = false
        // Always call startForeground() to satisfy Android O+'s per-startForegroundService() token
        // contract, while preserving live progress instead of resetting to "Initializing...".
        if (!promoteToForeground(buildCurrentOrInitialNotification())) {
            handleForegroundStartRejected("onStartCommand")
            stopSelf(startId)
            return START_NOT_STICKY
        }

        handleAction(action)
        if (action == null && UploadLiveAlert.snapshot(this) == null) {
            stopForegroundAndDismiss(reason = "no_visible_uploads")
            return START_NOT_STICKY
        }
        if (action == ACTION_PAUSE_BACKUP || action == ACTION_RESUME_BACKUP) {
            refreshNotificationNow()
        }
        startObserving()
        return START_NOT_STICKY
    }

    private fun handleAction(action: String?) {
        val app = LumenEngine.get(applicationContext)
        when (action) {
            ACTION_PAUSE_BACKUP -> {
                LumenLogger.i("Service") { "Handling notification action: ACTION_PAUSE_BACKUP" }
                app.uploadRepository.pauseQueue()
            }
            ACTION_RESUME_BACKUP -> {
                LumenLogger.i("Service") { "Handling notification action: ACTION_RESUME_BACKUP" }
                val account = app.accountRepository.selectedAccount.value
                    ?: app.accountRepository.accounts.value.firstOrNull()
                if (account != null) {
                    val settings = app.settingsRepository.settings.value
                    app.uploadRepository.resumeQueue(
                        account = account,
                        storageSaver = settings.storageSaverQuality,
                        useQuota = settings.useQuota
                    )
                } else {
                    LumenLogger.w("Service") { "ACTION_RESUME_BACKUP ignored: no active account" }
                }
            }
            ACTION_CANCEL_BACKUP -> {
                LumenLogger.i("Service") { "Handling notification action: ACTION_CANCEL_BACKUP" }
                app.uploadRepository.cancelVisibleItems()
                stopForegroundAndDismiss(reason = "action_cancel")
            }
        }
    }

    private fun buildCurrentOrInitialNotification(): Notification =
        UploadLiveAlert.buildNotification(this) ?: createInitialNotification(this)

    private fun refreshNotificationNow() {
        if (!foregroundStarted) return
        runCatching {
            getSystemService(NotificationManager::class.java)
                ?.notify(NOTIFICATION_ID, buildCurrentOrInitialNotification())
        }
    }

    /**
     * Returns false when Android refuses the foreground promotion instead of crashing the app.
     * On Android 12+ this throws ForegroundServiceStartNotAllowedException (an IllegalStateException)
     * when background starts are blocked or, on Android 15+, when the 6h/24h dataSync foreground
     * service quota is already exhausted.
     */
    private fun promoteToForeground(notification: Notification): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
            foregroundStarted = true
            true
        } catch (e: IllegalStateException) {
            LumenLogger.w("Service") {
                "startForeground refused (${e.javaClass.simpleName}): ${e.message}"
            }
            foregroundStarted = false
            false
        } catch (e: SecurityException) {
            LumenLogger.w("Service") {
                "startForeground denied (${e.javaClass.simpleName}): ${e.message}"
            }
            foregroundStarted = false
            false
        }
    }

    /**
     * Pause cleanly (same as onTimeout) instead of leaving uploads running without the
     * foreground-service guarantee, so nothing keeps uploading after Android freezes/kills
     * the background process and no startForeground() token is left owed.
     */
    private fun handleForegroundStartRejected(reason: String) {
        if (foregroundBlocked) return
        foregroundBlocked = true
        foregroundStarted = false
        isRunning = false
        LumenLogger.w("Service") {
            "UploadForegroundService could not enter foreground ($reason); pausing upload queue."
        }
        runCatching {
            LumenEngine.get(applicationContext).uploadRepository.pauseQueue()
        }
        observeJob?.cancel()
        observeJob = null
        notificationDismissed = true
        runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
        runCatching {
            getSystemService(NotificationManager::class.java)?.cancel(NOTIFICATION_ID)
        }
    }

    override fun onDestroy() {
        isRunning = false
        super.onDestroy()
        LumenLogger.d("Service") { "UploadForegroundService onDestroy" }
        observeJob?.cancel()
        scope.cancel()
        if (!notificationDismissed) {
            dismissNotificationInternal("onDestroy")
        }
    }

    /**
     * Android 15+ limits dataSync foreground services to ~6h per 24h. When the limit is hit the
     * system calls this, and if the service doesn't stop within a few seconds the app is crashed.
     * Pause the active upload queue cleanly so transfers aren't left running un-foregrounded.
     */
    override fun onTimeout(startId: Int) {
        handleForegroundTimeout("fgs_timeout")
    }

    override fun onTimeout(startId: Int, fgsType: Int) {
        handleForegroundTimeout("fgs_timeout(type=$fgsType)")
    }

    private fun handleForegroundTimeout(reason: String) {
        LumenLogger.w("Service") {
            "Foreground service time limit reached ($reason). Pausing queue and stopping service."
        }
        runCatching {
            LumenEngine.get(applicationContext).uploadRepository.pauseQueue()
        }
        stopForegroundAndDismiss(reason = "fgs_timeout")
    }

    private fun startObserving() {
        if (observeJob != null && observeJob?.isActive == true) return

        val app = LumenEngine.get(applicationContext)
        val uploadRepo = app.uploadRepository
        val settingsRepo = app.settingsRepository

        observeJob = scope.launch {
            var lastRenderedState: UploadLiveSnapshot? = null
            while (isActive) {
                val isUploading = uploadRepo.isUploading.value
                val notificationsEnabled = settingsRepo.settings.value.notificationsEnabled

                if (!isUploading || !notificationsEnabled) {
                    val reason = when {
                        !notificationsEnabled -> "notifications_disabled"
                        else -> "uploads_completed"
                    }
                    stopForegroundAndDismiss(reason = reason)
                    return@launch
                }

                val snapshot = UploadLiveAlert.snapshot(this@UploadForegroundService)
                if (snapshot == null) {
                    stopForegroundAndDismiss(reason = "no_visible_uploads")
                    return@launch
                }
                if (snapshot != lastRenderedState) {
                    lastRenderedState = snapshot
                    val notification = UploadLiveAlert.buildNotification(
                        this@UploadForegroundService,
                        snapshot
                    )
                    runCatching {
                        getSystemService(NotificationManager::class.java)
                            ?.notify(NOTIFICATION_ID, notification)
                    }
                }
                delay(200L)
            }
        }
    }

    private fun dismissNotificationInternal(reason: String) {
        notificationDismissed = true
        foregroundStarted = false
        isRunning = false
        LumenLogger.d("Service") { "UploadForegroundService dismissNotificationInternal reason='$reason'" }
        val manager = getSystemService(NotificationManager::class.java)
        try {
            // Post a non-ongoing notification update first so Android 14/15/16 System UI releases the status bar pill
            val clearNotif = NotificationCompat.Builder(this, UploadLiveAlert.CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notif_alert_small)
                .setOngoing(false)
                .setSilent(true)
                .build()
            manager?.notify(NOTIFICATION_ID, clearNotif)
        } catch (_: Exception) {}

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        manager?.cancel(NOTIFICATION_ID)
    }

    private fun stopForegroundAndDismiss(reason: String = "completed") {
        isRunning = false
        LumenLogger.d("Service") {
            "UploadForegroundService stopping foreground and dismissing notification reason='$reason'"
        }
        observeJob?.cancel()
        observeJob = null
        dismissNotificationInternal(reason)
        if (lastStartId != -1) {
            stopSelfResult(lastStartId)
        } else {
            stopSelf()
        }
    }

    companion object {
        const val CHANNEL_ID = UploadLiveAlert.CHANNEL_ID
        // Distinct from TeleDrive's foreground worker notification ID (1001). The unified
        // coordinator ensures only one of the two foreground owners shows the card at a time.
        const val NOTIFICATION_ID = 2001
        const val ACTION_PAUSE_BACKUP = "com.reiux.lumen.action.PAUSE_BACKUP"
        const val ACTION_RESUME_BACKUP = "com.reiux.lumen.action.RESUME_BACKUP"
        const val ACTION_CANCEL_BACKUP = "com.reiux.lumen.action.CANCEL_BACKUP"

        /** The notification cancel action opens the app so the cancel is confirmed first. */
        const val ACTION_CONFIRM_CANCEL_UPLOADS = "com.reiux.lumen.action.CONFIRM_CANCEL_UPLOADS"
        private const val REQUEST_CODE_OPEN = 0
        private const val REQUEST_CODE_PAUSE = 101
        private const val REQUEST_CODE_CANCEL = 102
        private const val REQUEST_CODE_RESUME = 103

        @Volatile
        var isRunning: Boolean = false
            private set

        fun ensureNotificationChannel(context: Context) {
            UploadLiveAlert.ensureNotificationChannel(context)
        }

        private fun createOpenAppPendingIntent(context: Context): PendingIntent {
            return LumenEngine.createLaunchPendingIntent(context, REQUEST_CODE_OPEN)
        }

        internal fun createPausePendingIntent(context: Context): PendingIntent =
            createServiceActionPendingIntent(context, ACTION_PAUSE_BACKUP, REQUEST_CODE_PAUSE)

        internal fun createOpenPendingIntent(context: Context): PendingIntent =
            createOpenAppPendingIntent(context)

        internal fun createResumePendingIntent(context: Context): PendingIntent =
            createServiceActionPendingIntent(context, ACTION_RESUME_BACKUP, REQUEST_CODE_RESUME)

        private fun createServiceActionPendingIntent(
            context: Context,
            action: String,
            requestCode: Int
        ): PendingIntent {
            val intent = Intent(context, UploadForegroundService::class.java).apply {
                this.action = action
            }
            return PendingIntent.getForegroundService(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
        }

        internal fun createConfirmCancelPendingIntent(context: Context): PendingIntent {
            return createConfirmCancelPendingIntent(context, REQUEST_CODE_CANCEL)
        }

        private fun createConfirmCancelPendingIntent(context: Context, requestCode: Int): PendingIntent {
            val intent = (context.packageManager.getLaunchIntentForPackage(context.packageName)
                ?: Intent()).apply {
                action = ACTION_CONFIRM_CANCEL_UPLOADS
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
            return PendingIntent.getActivity(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
        }

        fun createInitialNotification(context: Context): Notification {
            val pendingIntent = createOpenAppPendingIntent(context)
            return NotificationCompat.Builder(context, UploadLiveAlert.CHANNEL_ID)
                .setContentTitle(context.getString(R.string.notif_backup_title))
                .setContentText(context.getString(R.string.notif_init))
                .setSmallIcon(R.drawable.ic_notif_alert_small)
                .setContentIntent(pendingIntent)
                .setCategory(NotificationCompat.CATEGORY_PROGRESS)
                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setSilent(true)
                .build()
        }

        fun clearNotification(context: Context) {
            val manager = context.getSystemService(NotificationManager::class.java)
            try {
                val clearNotif = NotificationCompat.Builder(context, UploadLiveAlert.CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_notif_alert_small)
                    .setOngoing(false)
                    .setSilent(true)
                    .build()
                manager?.notify(NOTIFICATION_ID, clearNotif)
            } catch (_: Exception) {}
            manager?.cancel(NOTIFICATION_ID)
        }

        /**
         * Called when TeleDrive's foreground worker takes ownership of the shared card so
         * G-photos does not leave a second upload notification behind.
         */
        fun yieldToTeledrive(context: Context) {
            runCatching {
                context.stopService(Intent(context, UploadForegroundService::class.java))
            }
        }

        fun startOrUpdate(context: Context) {
            val intent = Intent(context, UploadForegroundService::class.java)
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            } catch (e: Exception) {
                LumenLogger.w("Service") {
                    "Direct foreground service start blocked in background (${e.javaClass.simpleName}). Falling back to expedited BackgroundUploadWorker."
                }
                BackgroundUploadWorker.enqueue(context)
            }
        }

        fun stop(context: Context) {
            BackgroundUploadWorker.cancel(context)
        }
    }
}
