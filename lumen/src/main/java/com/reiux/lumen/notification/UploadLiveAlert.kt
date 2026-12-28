package com.reiux.lumen.notification

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.view.View
import android.widget.RemoteViews
import com.drdisagree.teledrive.core.common.NotificationDestinations
import com.reiux.lumen.LumenEngine
import com.reiux.lumen.R
import com.reiux.lumen.data.model.UploadItem
import com.reiux.lumen.data.model.UploadStatus
import com.reiux.lumen.service.UploadForegroundService
import kotlin.math.max
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** One upload source lane shown in the unified "The Cloud" live alert card. */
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
 * Shared process-wide coordinator for the unified two-lane upload card.
 *
 * Both TeleDrive (WorkManager transfer worker) and G-photos (Lumen upload engine) publish
 * their lane snapshots here. Whichever foreground service currently owns the upload
 * notification renders [state] with [buildNotification] so the user always sees a single
 * live alert card even when both upload pipelines run at once.
 */
object UploadLiveAlert {

    /**
     * Reuses TeleDrive's existing "transfers" channel id so user channel settings stay
     * intact and both pipelines post into the same notification surface.
     */
    const val CHANNEL_ID = "transfers"
    const val GROUP_KEY = "upload_live_alert"

    private const val COLOR_TELEDRIVE = 0xFF4F98FF.toInt()
    private const val COLOR_GPHOTOS = 0xFF2CCFB0.toInt()
    private const val TRACK_COLOR = 0x17FFFFFF
    private const val TEXT_BRIGHT = 0xFFF7F9FF.toInt()
    private const val TEXT_MUTED = 0x8AE1EAF9.toInt()
    private const val BLUE_PERCENT = 0xFF9BC9FF.toInt()
    private const val MINT_PERCENT = 0xFF8FF2DD.toInt()
    private const val META_PLAIN = 0x8ADCE7F8.toInt()
    private const val META_BOLD = 0xB3E7EFFC.toInt()
    private const val LIVE_TEXT = 0xFFA9F7E2.toInt()
    private const val PAUSED_TEXT = 0xFFFDE3A7.toInt()
    private const val PROGRESS_GLOW_ACTIVE = 0.35f

    private val _state = MutableStateFlow(UploadLiveAlertState())
    val state: StateFlow<UploadLiveAlertState> = _state.asStateFlow()

    private val _teledriveForeground = MutableStateFlow(false)

    /** True while TeleDrive's transfer worker is in the foreground and owns the upload card. */
    val teledriveForeground: StateFlow<Boolean> = _teledriveForeground.asStateFlow()

    fun hasTeledriveForeground(): Boolean = _teledriveForeground.value

    fun setTeledriveForeground(active: Boolean) {
        _teledriveForeground.value = active
    }

    /**
     * TeleDrive's transfer worker takes ownership of the single live card. Any running
     * G-photos foreground service yields its notification so the user never sees two
     * upload cards at once; G-photos uploads themselves keep running in LumenEngine.
     */
    fun claimTeleDriveForeground(context: Context) {
        _teledriveForeground.value = true
        runCatching { UploadForegroundService.yieldToTeledrive(context) }
    }

    /**
     * TeleDrive released the card (uploads done, worker ending, or only downloads left).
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
     * the card) so the lane stays live no matter which pipeline is drawing the card.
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
            !currentItem?.fileName.isNullOrBlank() -> currentItem?.fileName.orEmpty()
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
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = context.getString(R.string.notif_alert_channel_desc)
            setShowBadge(false)
            lockscreenVisibility = Notification.VISIBILITY_PRIVATE
        }
        manager.createNotificationChannel(channel)
    }

    /**
     * Renders the unified card from the current lane state. Returns null when no upload
     * lane is active so callers can stop/dismiss instead of leaving an empty card.
     */
    fun buildNotification(context: Context): Notification? {
        val snapshot = _state.value
        if (snapshot.teledrive == null && snapshot.gphotos == null) return null

        ensureNotificationChannel(context)
        val lanes = listOfNotNull(snapshot.teledrive, snapshot.gphotos)
        val allPaused = lanes.all { it.shownPaused }
        val pausedCount = lanes.count { it.shownPaused }
        val runningCount = lanes.size - pausedCount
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
        val primary = snapshot.teledrive ?: snapshot.gphotos
        val publicText = context.getString(
            if (allPaused) R.string.notif_alert_public_paused else R.string.notif_alert_public_running
        )

        val openIntent = createOpenPanelPendingIntent(context)
        val contentViews = renderRemoteViews(context, snapshot, openIntent, redact = false)
        val redactedViews = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP_MR1) {
            renderRemoteViews(context, snapshot, openIntent, redact = true)
        } else {
            contentViews
        }

        val publicNotification = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notif_alert_small)
            .setColor(COLOR_TELEDRIVE)
            .setContentTitle(context.getString(R.string.notif_alert_title))
            .setContentText(publicText)
            .setCategory(Notification.CATEGORY_PROGRESS)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setStyle(Notification.DecoratedCustomViewStyle())
            .setCustomContentView(redactedViews)
            .setCustomBigContentView(redactedViews)
            .build()

        val builder = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notif_alert_small)
            .setColor(COLOR_TELEDRIVE)
            .setContentTitle(context.getString(R.string.notif_alert_title))
            .setContentText(summary)
            .setContentIntent(openIntent)
            .setCategory(Notification.CATEGORY_PROGRESS)
            .setVisibility(Notification.VISIBILITY_PRIVATE)
            .setPublicVersion(publicNotification)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setGroup(GROUP_KEY)
            .setGroupAlertBehavior(Notification.GROUP_ALERT_SUMMARY)
            .setStyle(Notification.DecoratedCustomViewStyle())
            .setCustomContentView(contentViews)
            .setCustomBigContentView(contentViews)

        if (primary != null) {
            builder.setProgress(100, primary.percent.coerceIn(0, 100), primary.indeterminate)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            builder.setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
        }
        if (Build.VERSION.SDK_INT >= 36) {
            builder.setShortCriticalText((primary?.percent?.coerceIn(0, 100) ?: 0).let { "$it%" })
            builder.addExtras(Bundle().apply {
                putBoolean("android.requestPromotedOngoing", true)
            })
        }
        if (Build.VERSION.SDK_INT >= 37) {
            builder.setRequestPromotedOngoing(true)
        } else if (Build.VERSION.SDK_INT >= 36) {
            try {
                Notification.Builder::class.java
                    .getMethod("setRequestPromotedOngoing", Boolean::class.javaPrimitiveType)
                    .invoke(builder, true)
            } catch (_: Exception) {}
        }
        return builder.build()
    }

    private fun renderRemoteViews(
        context: Context,
        snapshot: UploadLiveAlertState,
        openIntent: PendingIntent,
        redact: Boolean
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.notification_upload_alert)
        val td = snapshot.teledrive
        val gp = snapshot.gphotos
        val lanes = listOfNotNull(td, gp)
        val allPaused = lanes.isNotEmpty() && lanes.all { it.shownPaused }
        val pausedCount = lanes.count { it.shownPaused }

        val subtitle = when {
            allPaused && lanes.size == 1 -> context.getString(R.string.notif_alert_one_paused)
            allPaused && lanes.size > 1 -> context.getString(R.string.notif_alert_many_paused, lanes.size)
            pausedCount > 0 && lanes.size > 1 -> context.getString(
                R.string.notif_alert_mixed,
                lanes.size,
                pausedCount
            )
            lanes.size == 1 -> context.getString(R.string.notif_alert_one_running)
            else -> context.getString(R.string.notif_alert_many_running, lanes.size)
        }

        views.setTextViewText(R.id.alert_title, context.getString(R.string.notif_alert_title))
        views.setTextViewText(R.id.alert_subtitle, subtitle)
        views.setTextViewText(
            R.id.alert_live_text,
            context.getString(if (allPaused) R.string.notif_alert_paused else R.string.notif_alert_live)
        )
        views.setTextColor(R.id.alert_live_text, if (allPaused) PAUSED_TEXT else LIVE_TEXT)
        views.setInt(
            R.id.alert_live_pill,
            "setBackgroundResource",
            if (allPaused) R.drawable.notif_alert_paused_pill else R.drawable.notif_alert_live_pill
        )
        views.setInt(
            R.id.alert_live_dot,
            "setBackgroundResource",
            if (allPaused) R.drawable.notif_alert_paused_dot else R.drawable.notif_alert_live_dot
        )

        views.setViewVisibility(R.id.lane_teledrive, if (td != null) View.VISIBLE else View.GONE)
        views.setViewVisibility(R.id.lane_gphotos_container, if (gp != null) View.VISIBLE else View.GONE)
        views.setViewVisibility(
            R.id.gp_divider,
            if (td != null && gp != null) View.VISIBLE else View.GONE
        )

        if (td != null) bindLane(context, views, td, isGphotos = false, redact = redact)
        if (gp != null) bindLane(context, views, gp, isGphotos = true, redact = redact)

        views.setOnClickPendingIntent(R.id.alert_root, openIntent)
        return views
    }

    private fun bindLane(
        context: Context,
        views: RemoteViews,
        lane: UploadLiveLane,
        isGphotos: Boolean,
        redact: Boolean
    ) {
        val nameId = if (isGphotos) R.id.gp_name else R.id.td_name
        val fileId = if (isGphotos) R.id.gp_file else R.id.td_file
        val pctId = if (isGphotos) R.id.gp_pct else R.id.td_pct
        val pauseId = if (isGphotos) R.id.gp_pause else R.id.td_pause
        val cancelId = if (isGphotos) R.id.gp_cancel else R.id.td_cancel
        val barId = if (isGphotos) R.id.gp_bar else R.id.td_bar
        val metaLeftId = if (isGphotos) R.id.gp_meta_left else R.id.td_meta_left
        val metaRightId = if (isGphotos) R.id.gp_meta_right else R.id.td_meta_right

        views.setTextViewText(
            nameId,
            context.getString(
                if (isGphotos) R.string.notif_alert_lane_gphotos else R.string.notif_alert_lane_teledrive
            )
        )
        val fileText = if (redact) {
            context.getString(
                if (lane.shownPaused) R.string.notif_alert_file_paused else R.string.notif_alert_file_redacted
            )
        } else {
            lane.fileName
        }
        views.setTextViewText(fileId, fileText)
        views.setTextViewText(pctId, "${lane.percent.coerceIn(0, 100)}%")
        views.setTextColor(pctId, if (isGphotos) MINT_PERCENT else BLUE_PERCENT)

        val barColor = if (isGphotos) COLOR_GPHOTOS else COLOR_TELEDRIVE
        val bitmap = renderProgressBitmap(
            context = context,
            color = barColor,
            percent = lane.percent.coerceIn(0, 100),
            indeterminate = lane.indeterminate,
            active = !lane.shownPaused
        )
        views.setImageViewBitmap(barId, bitmap)

        val countText: CharSequence = if (lane.fileTotal > 0) {
            val position = lane.filePosition.coerceIn(1, lane.fileTotal)
            val full = context.getString(R.string.notif_alert_files_count, position, lane.fileTotal)
            val bold = context.getString(R.string.notif_alert_files_count_bold, position, lane.fileTotal)
            SpannableString(full).apply {
                val boldEnd = bold.length.coerceAtMost(full.length)
                if (boldEnd > 0) {
                    setSpan(
                        ForegroundColorSpan(META_BOLD),
                        0,
                        boldEnd,
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                    )
                    setSpan(
                        StyleSpan(Typeface.BOLD),
                        0,
                        boldEnd,
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                    )
                }
                if (boldEnd < full.length) {
                    setSpan(
                        ForegroundColorSpan(META_PLAIN),
                        boldEnd,
                        full.length,
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                    )
                }
            }
        } else {
            SpannableString("")
        }
        views.setTextViewText(metaLeftId, countText)

        val speed = lane.speedLabel
        if (!speed.isNullOrBlank()) {
            val speedSpan = SpannableString(speed).apply {
                setSpan(ForegroundColorSpan(META_BOLD), 0, speed.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                setSpan(StyleSpan(Typeface.BOLD), 0, speed.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            views.setTextViewText(metaRightId, speedSpan)
            views.setViewVisibility(metaRightId, View.VISIBLE)
        } else {
            views.setTextViewText(metaRightId, "")
            views.setViewVisibility(metaRightId, View.GONE)
        }

        val resumeIcon = lane.showResume || (lane.shownPaused && lane.resumeIntent != null && lane.pauseIntent == null)
        views.setImageViewResource(
            pauseId,
            if (resumeIcon) R.drawable.ic_notif_play else R.drawable.ic_notif_pause
        )
        val primaryIntent = if (resumeIcon) {
            lane.resumeIntent ?: lane.pauseIntent
        } else {
            lane.pauseIntent ?: lane.resumeIntent
        }
        if (primaryIntent != null) {
            views.setOnClickPendingIntent(pauseId, primaryIntent)
        }
        lane.cancelIntent?.let { views.setOnClickPendingIntent(cancelId, it) }
        views.setTextViewText(R.id.alert_footer, context.getString(R.string.notif_alert_footer))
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

    // ---- Progress bar renderer: mirrors LiquidGlassProgressBar / drawComet exactly ----

    private data class BarKey(
        val color: Int,
        val width: Int,
        val height: Int,
        val percent: Int,
        val indeterminate: Boolean,
        val active: Boolean
    )

    private val barCache = object : LinkedHashMap<BarKey, Bitmap>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<BarKey, Bitmap>?): Boolean =
            size > 16
    }

    private fun renderProgressBitmap(
        context: Context,
        color: Int,
        percent: Int,
        indeterminate: Boolean,
        active: Boolean
    ): Bitmap {
        val density = context.resources.displayMetrics.density
        val screenWidth = context.resources.displayMetrics.widthPixels
        val horizontalPadding = (16f + 28f) * density // notification margins + card lane padding
        val width = (screenWidth - horizontalPadding).toInt().coerceAtLeast((120f * density).toInt())
        val height = max((11f * density).toInt(), 1)
        val key = BarKey(color, width, height, percent, indeterminate, active)
        synchronized(barCache) {
            barCache[key]?.let { return it }
        }
        val bitmap = drawProgressBitmap(width, height, density, color, percent, indeterminate, active)
        synchronized(barCache) { barCache[key] = bitmap }
        return bitmap
    }

    private fun drawProgressBitmap(
        width: Int,
        height: Int,
        density: Float,
        color: Int,
        percent: Int,
        indeterminate: Boolean,
        active: Boolean
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val thickness = 3f * density
        val cy = height / 2f
        val corner = thickness / 2f

        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = TRACK_COLOR
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(
            RectF(0f, cy - thickness / 2f, width.toFloat(), cy + thickness / 2f),
            corner,
            corner,
            trackPaint
        )

        val fraction = (percent / 100f).coerceIn(0f, 1f)
        if (indeterminate) {
            val segW = max(width * 0.38f, thickness * 2f)
            val startX = (width * 0.06f).coerceIn(0f, (width - thickness).coerceAtLeast(0f))
            val endX = (startX + segW).coerceIn(startX + 0.5f, width.toFloat())
            drawComet(canvas, startX, endX, cy, thickness, color, active)
        } else if (fraction > 0.005f) {
            val endX = (width * fraction).coerceIn(0f, width.toFloat())
            drawComet(canvas, 0f, endX, cy, thickness, color, active)
        }
        return bitmap
    }

    private fun drawComet(
        canvas: Canvas,
        startX: Float,
        endX: Float,
        centerY: Float,
        thickness: Float,
        color: Int,
        active: Boolean
    ) {
        val length = (endX - startX).coerceAtLeast(0.5f)
        val targetFraction = if (endX >= canvas.width - 0.01f) 1f else 0f
        val isMoving = active && (targetFraction <= 0.005f || targetFraction < 0.999f)
        // Compose's LiquidGlassProgressBar only glows while the bar is mid-flight (not 0/full).
        val glowStrength = if (isMoving) PROGRESS_GLOW_ACTIVE else 0f
        val glowRadius = thickness * 4.2f
        val headColor = lerpColor(color, Color.WHITE, 0.72f)

        if (glowStrength > 0.01f) {
            // Wide soft halo hugging the whole trail, strongest near the head.
            val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    startX,
                    0f,
                    endX,
                    0f,
                    intArrayOf(
                        color.withAlpha(0),
                        color.withAlpha((glowStrength * 0.22f * 255f).toInt()),
                        color.withAlpha((glowStrength * 0.55f * 255f).toInt())
                    ),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            val haloRect = RectF(
                startX,
                centerY - thickness * 1.5f,
                endX,
                centerY + thickness * 1.5f
            )
            canvas.drawRoundRect(haloRect, thickness * 1.5f, thickness * 1.5f, haloPaint)

            // Comet head glow: radial bloom that fades to nothing.
            val bloomPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    endX,
                    centerY,
                    glowRadius,
                    intArrayOf(
                        headColor.withAlpha(
                            ((glowStrength + 0.30f).coerceAtMost(0.9f) * 255f).toInt()
                        ),
                        color.withAlpha((glowStrength * 0.45f * 255f).toInt()),
                        color.withAlpha(0)
                    ),
                    floatArrayOf(0f, 0.5f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawCircle(endX, centerY, glowRadius, bloomPaint)
        }

        // Gradient trail: dim tail -> saturated body -> bright head.
        val trailEndColor = if (glowStrength > 0.01f) headColor else color
        val trailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                startX,
                0f,
                endX,
                0f,
                intArrayOf(
                    color.withAlpha((0.45f * 255f).toInt()),
                    color,
                    trailEndColor
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        val trailRect = RectF(
            startX,
            centerY - thickness / 2f,
            endX,
            centerY + thickness / 2f
        )
        canvas.drawRoundRect(trailRect, thickness / 2f, thickness / 2f, trailPaint)

        if (glowStrength > 0.01f) {
            // White-hot core at the head (only while active/moving).
            val corePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = Color.WHITE.withAlpha(
                    ((glowStrength / PROGRESS_GLOW_ACTIVE).coerceIn(0f, 1f) * 0.9f * 255f).toInt()
                )
                style = Paint.Style.FILL
            }
            canvas.drawCircle(endX, centerY, max(thickness * 0.62f, 1f), corePaint)
        }
    }

    private fun lerpColor(from: Int, to: Int, t: Float): Int {
        val inv = 1f - t
        return Color.argb(
            (Color.alpha(from) * inv + Color.alpha(to) * t).toInt(),
            (Color.red(from) * inv + Color.red(to) * t).toInt(),
            (Color.green(from) * inv + Color.green(to) * t).toInt(),
            (Color.blue(from) * inv + Color.blue(to) * t).toInt()
        )
    }

    private fun Int.withAlpha(alpha: Int): Int =
        (this and 0x00FFFFFF) or ((alpha.coerceIn(0, 255)) shl 24)
}
