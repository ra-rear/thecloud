package com.reiux.lumen.notification

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Bundle
import androidx.annotation.RequiresApi
import com.drdisagree.teledrive.core.common.NotificationDestinations
import com.reiux.lumen.LumenEngine
import com.reiux.lumen.R
import com.reiux.lumen.data.model.UploadItem
import com.reiux.lumen.data.model.UploadStatus
import com.reiux.lumen.service.UploadForegroundService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** One upload source lane shown in the unified upload live alert. */
data class UploadLiveLane(
    val fileName: String,
    val percent: Int,
    val indeterminate: Boolean,
    val filePosition: Int,
    val fileTotal: Int,
    val speedLabel: String?,
    val shownPaused: Boolean,
    val showResume: Boolean,
    val pauseIntent: PendingIntent?,
    val resumeIntent: PendingIntent?,
    val cancelIntent: PendingIntent?
)

data class UploadLiveAlertState(
    val teledrive: UploadLiveLane? = null,
    val gphotos: UploadLiveLane? = null
)

/**
 * Shared process-wide coordinator for the unified upload live alert.
 *
 * Both TeleDrive (WorkManager transfer worker) and G-photos (Lumen upload engine) publish
 * their lane snapshots here. Whichever foreground service currently owns the upload
 * notification renders [state] with [buildNotification] so the user always sees a single
 * native live alert even when both upload pipelines run at once.
 */
object UploadLiveAlert {

    /**
     * Dedicated live-update channel so active uploads are not lumped into the silent
     * "transfers" download channel. It is silent (no sound/vibration) but alerting-importance
     * so Android can promote the ongoing notification as a Live Update.
     */
    const val CHANNEL_ID = "upload_live"
    const val GROUP_KEY = "upload_live_alert"

    private const val COLOR_TELEDRIVE = 0xFF4F98FF.toInt()
    private const val COLOR_GPHOTOS = 0xFF2CCFB0.toInt()
    private const val EXTRA_REQUEST_PROMOTED_ONGOING = "android.requestPromotedOngoing"

    private val _state = MutableStateFlow(UploadLiveAlertState())
    val state: StateFlow<UploadLiveAlertState> = _state.asStateFlow()

    private val _teledriveForeground = MutableStateFlow(false)

    /** True while TeleDrive's transfer worker is in the foreground and owns the upload alert. */
    val teledriveForeground: StateFlow<Boolean> = _teledriveForeground.asStateFlow()

    fun hasTeledriveForeground(): Boolean = _teledriveForeground.value

    fun setTeledriveForeground(active: Boolean) {
        _teledriveForeground.value = active
    }

    /**
     * TeleDrive's transfer worker takes ownership of the single live alert. Any running
     * G-photos foreground service yields its notification so the user never sees two
     * upload alerts at once; G-photos uploads themselves keep running in LumenEngine.
     */
    fun claimTeleDriveForeground(context: Context) {
        _teledriveForeground.value = true
        runCatching { UploadForegroundService.yieldToTeledrive(context) }
    }

    /**
     * TeleDrive released the alert (uploads done, worker ending, or only downloads left).
     * If G-photos still has an active queue, hand the foreground notification back to
     * UploadForegroundService so the uploads keep their foreground protection.
     */
    fun releaseTeleDriveForeground(context: Context) {
        _teledriveForeground.value = false
        _state.update { if (it.teledrive == null) it else it.copy(teledrive = null) }
        runCatching {
            val app = LumenEngine.get(context)
            val uploadRepo = app.uploadRepository
            val enabled = app.settingsRepository.settings.value.notificationsEnabled
            if (uploadRepo.isUploading.value && !uploadRepo.isPaused.value && enabled) {
                UploadForegroundService.startOrUpdate(context)
            }
        }
    }

    /**
     * Rebuilds and publishes the G-photos lane from Lumen's repository state. Called by
     * both owners (Lumen's foreground service/worker and TeleDrive's worker while it owns
     * the alert) so the lane stays live no matter which pipeline is drawing the alert.
     */
    fun refreshGPhotosLane(context: Context): UploadLiveLane? {
        val app = LumenEngine.get(context)
        val uploadRepo = app.uploadRepository
        val notificationsEnabled = app.settingsRepository.settings.value.notificationsEnabled
        val lane = if (notificationsEnabled) {
            buildGPhotosLane(
                context = context,
                isUploading = uploadRepo.isUploading.value,
                isPaused = uploadRepo.isPaused.value,
                currentItem = uploadRepo.currentUploadingItem.value,
                queue = uploadRepo.queue.value,
                conditionNotice = uploadRepo.conditionNotice.value,
                uploadSpeed = uploadRepo.uploadSpeed.value
            )
        } else {
            null
        }
        updateGPhotosLane(lane)
        return lane
    }

    fun updateTeleDriveLane(lane: UploadLiveLane?) {
        _state.update { if (it.teledrive == lane) it else it.copy(teledrive = lane) }
    }

    fun updateGPhotosLane(lane: UploadLiveLane?) {
        _state.update { if (it.gphotos == lane) it else it.copy(gphotos = lane) }
    }

    fun clear() {
        _state.value = UploadLiveAlertState()
        _teledriveForeground.value = false
    }

    /**
     * Builds the G-photos lane snapshot from Lumen's upload repository state. Mirrors the
     * progress/paused/condition semantics of the previous G-photos-only notification.
     */
    fun buildGPhotosLane(
        context: Context,
        isUploading: Boolean,
        isPaused: Boolean,
        currentItem: UploadItem?,
        queue: List<UploadItem>,
        conditionNotice: String?,
        uploadSpeed: String?
    ): UploadLiveLane? {
        if (!isUploading) return null

        val totalInQueue = queue.size
        val processedInQueue = queue.count {
            it.status == UploadStatus.COMPLETED ||
                it.status == UploadStatus.SKIPPED ||
                it.status == UploadStatus.FAILED
        }
        val batchPercent = if (totalInQueue > 0) {
            ((processedInQueue.toDouble() / totalInQueue.toDouble()) * 100.0).toInt().coerceIn(0, 100)
        } else 0
        val currentFileSize = currentItem?.fileSize ?: 0L
        val currentFileUploaded = currentItem?.bytesUploaded ?: 0L
        val filePercent = if (currentFileSize > 0L) {
            ((currentFileUploaded.toDouble() / currentFileSize.toDouble()) * 100.0).toInt().coerceIn(0, 100)
        } else 0
        val fileIndex = (processedInQueue + 1).coerceAtMost(totalInQueue.coerceAtLeast(1))

        val statusPaused = isPaused || conditionNotice != null
        val percent: Int
        val indeterminate: Boolean
        when {
            statusPaused -> {
                percent = if (totalInQueue <= 1 && currentItem?.status == UploadStatus.UPLOADING) {
                    filePercent
                } else {
                    batchPercent
                }
                indeterminate = false
            }
            currentItem?.status == UploadStatus.HASHING ||
                currentItem?.status == UploadStatus.CHECKING -> {
                percent = batchPercent
                indeterminate = true
            }
            currentItem?.status == UploadStatus.UPLOADING -> {
                percent = if (totalInQueue > 1) batchPercent else filePercent
                indeterminate = false
            }
            currentItem?.status == UploadStatus.COMMITTING -> {
                percent = batchPercent
                indeterminate = false
            }
            else -> {
                percent = batchPercent
                indeterminate = totalInQueue == 0
            }
        }

        val fileName = when {
            conditionNotice != null -> context.getString(R.string.notif_paused, conditionNotice)
            !currentItem?.fileName.isNullOrBlank() -> currentItem.fileName
            else -> context.getString(R.string.notif_alert_file_preparing)
        }
        val speed = if (statusPaused) null else uploadSpeed?.takeIf { it.isNotBlank() }

        return UploadLiveLane(
            fileName = fileName,
            percent = percent,
            indeterminate = indeterminate,
            filePosition = fileIndex,
            fileTotal = totalInQueue,
            speedLabel = speed,
            shownPaused = statusPaused,
            showResume = isPaused,
            pauseIntent = UploadForegroundService.createPausePendingIntent(context),
            resumeIntent = UploadForegroundService.createResumePendingIntent(context),
            cancelIntent = UploadForegroundService.createConfirmCancelPendingIntent(context)
        )
    }

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notif_alert_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.notif_alert_channel_desc)
            setSound(null, null)
            enableVibration(false)
            enableLights(false)
            setShowBadge(false)
            lockscreenVisibility = Notification.VISIBILITY_PRIVATE
        }
        manager.createNotificationChannel(channel)
    }

    /**
     * Renders the unified live alert from the current lane state using native notification
     * templates (never RemoteViews) so it stays eligible for Android Live Updates. Returns
     * null when no upload lane is active so callers can stop/dismiss instead of leaving an
     * empty alert.
     */
    fun buildNotification(context: Context): Notification? {
        val snapshot = _state.value
        val lanes = listOfNotNull(snapshot.teledrive, snapshot.gphotos)
        if (lanes.isEmpty()) return null

        ensureNotificationChannel(context)
        val allPaused = lanes.all { it.shownPaused }
        val pausedCount = lanes.count { it.shownPaused }
        val summary = when {
            allPaused && lanes.size == 1 -> context.getString(R.string.notif_alert_one_paused)
            allPaused -> context.getString(R.string.notif_alert_many_paused, lanes.size)
            pausedCount > 0 -> context.getString(
                R.string.notif_alert_mixed,
                lanes.size,
                pausedCount
            )
            lanes.size == 1 -> context.getString(R.string.notif_alert_one_running)
            else -> context.getString(R.string.notif_alert_many_running, lanes.size)
        }
        val publicText = context.getString(
            if (allPaused) R.string.notif_alert_public_paused else R.string.notif_alert_public_running
        )
        val percent = averagePercent(lanes)
        val indeterminate = lanes.all { it.indeterminate }
        val primaryColor = if (snapshot.teledrive != null) COLOR_TELEDRIVE else COLOR_GPHOTOS
        val chipText = when {
            allPaused -> context.getString(R.string.notif_alert_paused)
            indeterminate -> null
            else -> "$percent%"
        }
        val openIntent = createOpenPanelPendingIntent(context)

        val publicNotification = buildNativeNotification(
            context = context,
            title = context.getString(R.string.notif_alert_title),
            text = publicText,
            subText = null,
            percent = percent,
            indeterminate = indeterminate,
            chipText = chipText,
            openIntent = openIntent,
            actions = emptyList(),
            primaryColor = primaryColor,
            redacted = true,
            promoted = false
        ).build()

        val notification = buildNativeNotification(
            context = context,
            title = buildTitle(context, snapshot),
            text = buildDetail(context, snapshot),
            subText = summary,
            percent = percent,
            indeterminate = indeterminate,
            chipText = chipText,
            openIntent = openIntent,
            actions = buildActions(context, snapshot),
            primaryColor = primaryColor,
            redacted = false,
            promoted = true
        )
        notification.setPublicVersion(publicNotification)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            notification.setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
        }
        return notification.build()
    }

    private fun buildNativeNotification(
        context: Context,
        title: CharSequence,
        text: CharSequence,
        subText: CharSequence?,
        percent: Int,
        indeterminate: Boolean,
        chipText: String?,
        openIntent: PendingIntent,
        actions: List<Notification.Action>,
        primaryColor: Int,
        redacted: Boolean,
        promoted: Boolean
    ): Notification.Builder {
        val builder = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notif_alert_small)
            .setColor(primaryColor)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(openIntent)
            .setCategory(Notification.CATEGORY_PROGRESS)
            .setVisibility(
                if (redacted) Notification.VISIBILITY_PUBLIC else Notification.VISIBILITY_PRIVATE
            )
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setProgress(100, percent.coerceIn(0, 100), indeterminate)

        if (!subText.isNullOrBlank()) builder.setSubText(subText)

        if (!redacted) {
            builder.setGroup(GROUP_KEY)
            builder.setGroupAlertBehavior(Notification.GROUP_ALERT_SUMMARY)
            actions.forEach { builder.addAction(it) }
        }

        if (Build.VERSION.SDK_INT >= 36) {
            applyProgressStyle(builder, percent, indeterminate, primaryColor)
        }
        if (promoted) requestPromotion(builder, chipText)

        return builder
    }

    @RequiresApi(36)
    private fun applyProgressStyle(
        builder: Notification.Builder,
        percent: Int,
        indeterminate: Boolean,
        color: Int
    ) {
        val style = Notification.ProgressStyle()
            .setStyledByProgress(false)
            .setProgressIndeterminate(indeterminate)
            .setProgress(percent.coerceIn(0, 100))
            .addProgressSegment(
                Notification.ProgressStyle.Segment(100).setColor(color)
            )
        builder.setStyle(style)
    }

    private fun requestPromotion(builder: Notification.Builder, chipText: String?) {
        if (Build.VERSION.SDK_INT < 36) return
        if (!chipText.isNullOrBlank()) builder.setShortCriticalText(chipText)
        builder.addExtras(Bundle().apply {
            putBoolean(EXTRA_REQUEST_PROMOTED_ONGOING, true)
        })
        if (Build.VERSION.SDK_INT >= 37) {
            builder.setRequestPromotedOngoing(true)
        } else {
            try {
                Notification.Builder::class.java
                    .getMethod("setRequestPromotedOngoing", Boolean::class.javaPrimitiveType)
                    .invoke(builder, true)
            } catch (_: Exception) {}
        }
    }

    private fun buildTitle(context: Context, snapshot: UploadLiveAlertState): CharSequence {
        val parts = listOfNotNull(
            snapshot.teledrive?.let {
                laneTitle(context, context.getString(R.string.notif_alert_lane_teledrive), it)
            },
            snapshot.gphotos?.let {
                laneTitle(context, context.getString(R.string.notif_alert_lane_gphotos), it)
            }
        )
        return parts.joinToString(" · ")
    }

    private fun laneTitle(context: Context, name: String, lane: UploadLiveLane): String {
        val percent = lane.percent.coerceIn(0, 100)
        return if (lane.shownPaused) {
            context.getString(R.string.notif_alert_lane_paused_progress, name, percent)
        } else {
            context.getString(R.string.notif_alert_lane_progress, name, percent)
        }
    }

    private fun buildDetail(context: Context, snapshot: UploadLiveAlertState): CharSequence {
        val multi = snapshot.teledrive != null && snapshot.gphotos != null
        val lines = listOfNotNull(
            snapshot.teledrive?.let {
                laneDetail(context, context.getString(R.string.notif_alert_lane_teledrive), it, multi)
            },
            snapshot.gphotos?.let {
                laneDetail(context, context.getString(R.string.notif_alert_lane_gphotos), it, multi)
            }
        )
        return lines.joinToString("\n")
    }

    private fun laneDetail(
        context: Context,
        name: String,
        lane: UploadLiveLane,
        includeName: Boolean
    ): String {
        val meta = mutableListOf<String>()
        if (lane.fileName.isNotBlank()) meta += lane.fileName
        if (lane.fileTotal > 0) {
            val position = lane.filePosition.coerceIn(1, lane.fileTotal)
            meta += context.getString(R.string.notif_alert_files_count, position, lane.fileTotal)
        }
        if (!lane.speedLabel.isNullOrBlank()) meta += lane.speedLabel
        val detail = meta.joinToString(" · ")
        if (!includeName) return detail
        return if (detail.isBlank()) name else context.getString(
            R.string.notif_alert_lane_detail,
            name,
            detail
        )
    }

    private fun averagePercent(lanes: List<UploadLiveLane>): Int {
        if (lanes.isEmpty()) return 0
        return lanes.sumOf { it.percent.coerceIn(0, 100) } / lanes.size
    }

    private fun buildActions(
        context: Context,
        snapshot: UploadLiveAlertState
    ): List<Notification.Action> {
        val lanes = buildList {
            snapshot.teledrive?.let {
                add(it to context.getString(R.string.notif_alert_lane_teledrive))
            }
            snapshot.gphotos?.let {
                add(it to context.getString(R.string.notif_alert_lane_gphotos))
            }
        }
        if (lanes.isEmpty()) return emptyList()

        val multi = lanes.size > 1
        val actions = mutableListOf<Notification.Action>()
        for ((lane, name) in lanes) {
            val resume = lane.showResume ||
                (lane.shownPaused && lane.resumeIntent != null && lane.pauseIntent == null)
            val intent = if (resume) {
                lane.resumeIntent ?: lane.pauseIntent
            } else {
                lane.pauseIntent ?: lane.resumeIntent
            } ?: continue
            val label = when {
                resume && multi -> context.getString(R.string.notif_action_resume_lane, name)
                resume -> context.getString(R.string.notif_action_resume)
                multi -> context.getString(R.string.notif_action_pause_lane, name)
                else -> context.getString(R.string.notif_action_pause)
            }
            actions += Notification.Action.Builder(
                Icon.createWithResource(
                    context,
                    if (resume) R.drawable.ic_notif_play else R.drawable.ic_notif_pause
                ),
                label,
                intent
            ).build()
        }

        if (actions.size < 3) {
            val cancelLane = lanes.firstOrNull { !it.first.shownPaused } ?: lanes.first()
            val cancelIntent = cancelLane.first.cancelIntent
            if (cancelIntent != null) {
                val label = if (multi) {
                    context.getString(R.string.notif_action_cancel_lane, cancelLane.second)
                } else {
                    context.getString(R.string.notif_action_cancel)
                }
                actions += Notification.Action.Builder(
                    Icon.createWithResource(context, R.drawable.ic_notif_x),
                    label,
                    cancelIntent
                ).build()
            }
        }
        return actions.take(3)
    }

    private fun createOpenPanelPendingIntent(context: Context): PendingIntent {
        val intent = (context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?: Intent().setPackage(context.packageName)).apply {
            action = "${context.packageName}.OPEN"
            putExtra("destination", NotificationDestinations.TRANSFERS)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        return PendingIntent.getActivity(
            context,
            404,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }
}
