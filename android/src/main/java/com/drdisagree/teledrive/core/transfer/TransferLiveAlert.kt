package com.drdisagree.teledrive.core.transfer

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.drdisagree.teledrive.R
import com.drdisagree.teledrive.core.common.AppNotifications
import com.drdisagree.teledrive.data.local.entity.TransferEntity
import com.drdisagree.teledrive.domain.model.TransferState
import com.drdisagree.teledrive.domain.model.TransferType
import com.drdisagree.teledrive.presentation.MainActivity
import com.drdisagree.teledrive.presentation.transfer.GPhotosCopyHolder
import com.drdisagree.teledrive.presentation.transfer.GPhotosUploadHolder
import com.drdisagree.teledrive.presentation.common.Formatters
import com.reiux.lumen.notification.LiveActivityCard
import com.reiux.lumen.notification.LiveActivityNotification

enum class TransferCardKind(val key: String, val isUpload: Boolean, val accentColor: Int) {
    UPLOAD("upload", true, 0xFF3B82F6.toInt()),
    DOWNLOAD("download", false, 0xFF06B6D4.toInt())
}

data class TransferCardSpec(
    val title: String,
    val text: String,
    val meta: String?,
    val percent: Int,
    val indeterminate: Boolean,
    val paused: Boolean,
    val chipText: String
)

/**
 * Builds the individual TeleDrive upload / download live cards. Each card has its own state,
 * progress and Pause/Resume action; the worker only drives them while transfers run, and paused
 * cards are kept alive as standalone ongoing notifications after the worker stops.
 */
object TransferLiveAlert {
    const val CHANNEL_ID = LiveActivityNotification.CHANNEL_ID
    const val NOTIFICATION_ID_FOREGROUND = AppNotifications.NOTIFICATION_ID_TRANSFER_QUEUE
    const val NOTIFICATION_ID_UPLOAD_STANDALONE = 2101
    const val NOTIFICATION_ID_DOWNLOAD_STANDALONE = 2102
    const val EXTRA_TRANSFER_KIND = "transfer_kind"

    fun snapshot(
        context: Context,
        kind: TransferCardKind,
        ongoing: List<TransferEntity>,
        known: Collection<TransferEntity>
    ): TransferCardSpec? {
        val merged = LinkedHashMap<String, TransferEntity>()
        known.forEach { merged[it.id] = it }
        ongoing.forEach { merged[it.id] = it }
        val all = merged.values.filter { row ->
            row.type.isUploadKind() == kind.isUpload &&
                GPhotosCopyHolder.current()?.isInternalTransfer(row.id) != true &&
                GPhotosUploadHolder.current()?.isInternalTransfer(row.id) != true
        }
        val currentIds = ongoing.mapTo(HashSet()) { it.id }
        val active = all.filter { it.id in currentIds && it.state in ONGOING_STATES }
        if (active.isEmpty()) return null

        val running = active.filter { it.state == TransferState.RUNNING }
        val queued = active.filter { it.state == TransferState.QUEUED }
        val pausedRows = active.filter { it.state == TransferState.PAUSED }
        val paused = pausedRows.isNotEmpty() && running.isEmpty() && queued.isEmpty()
        val finished = all.filter { it.id !in currentIds }
        val total = all.size
        val position = (finished.size + 1).coerceAtMost(total.coerceAtLeast(1))
        val current = running.firstOrNull() ?: pausedRows.firstOrNull() ?: queued.firstOrNull()

        val totalBytes = all.sumOf { it.sizeBytes.coerceAtLeast(0L) }
        val doneBytes = finished.sumOf { it.sizeBytes.coerceAtLeast(0L) } +
            active.sumOf { it.transferredBytes.coerceIn(0L, it.sizeBytes.coerceAtLeast(0L)) }
        val percent = if (totalBytes > 0L) {
            ((doneBytes * 100L) / totalBytes).toInt().coerceIn(0, 100)
        } else {
            0
        }
        val speed = running.sumOf { it.speedBytesPerSecond.coerceAtLeast(0L) }
        val metaParts = buildList {
            if (total > 1) add(context.getString(com.reiux.lumen.R.string.notif_live_files_count, position, total))
            if (!paused && speed > 0L) add(Formatters.speed(speed))
        }
        val title = when {
            paused && kind.isUpload -> context.getString(com.reiux.lumen.R.string.notif_live_upload_paused)
            paused -> context.getString(com.reiux.lumen.R.string.notif_live_download_paused)
            kind.isUpload -> context.getString(com.reiux.lumen.R.string.notif_live_uploading_teledrive)
            else -> context.getString(com.reiux.lumen.R.string.notif_live_downloading_teledrive)
        }
        val text = current?.displayName?.takeIf { it.isNotBlank() }
            ?: context.getString(com.reiux.lumen.R.string.notif_live_preparing)
        val chip = if (paused) {
            context.getString(com.reiux.lumen.R.string.notif_live_paused)
        } else {
            "$percent%"
        }
        return TransferCardSpec(
            title = title,
            text = text,
            meta = metaParts.joinToString(" · ").ifBlank { null },
            percent = percent,
            indeterminate = !paused && (running.isEmpty() || totalBytes <= 0L),
            paused = paused,
            chipText = chip
        )
    }

    fun buildNotification(
        context: Context,
        kind: TransferCardKind,
        spec: TransferCardSpec,
        openIntent: PendingIntent? = null,
        standalone: Boolean = false
    ): Notification {
        val pauseLabel = context.getString(com.reiux.lumen.R.string.notif_action_pause)
        val resumeLabel = context.getString(com.reiux.lumen.R.string.notif_action_resume)
        val cancelLabel = context.getString(com.reiux.lumen.R.string.notif_action_cancel)
        val toggleAction = if (spec.paused) {
            TransferActionReceiver.ACTION_RESUME_TRANSFERS
        } else {
            TransferActionReceiver.ACTION_PAUSE_TRANSFERS
        }
        val toggleLabel = if (spec.paused) resumeLabel else pauseLabel
        val toggleIcon = if (spec.paused) {
            com.reiux.lumen.R.drawable.ic_notif_play
        } else {
            com.reiux.lumen.R.drawable.ic_notif_pause
        }
        val toggleIntent = actionIntent(
            context,
            toggleAction,
            kind,
            requestCode = if (spec.paused) {
                if (kind.isUpload) REQ_RESUME_UPLOAD else REQ_RESUME_DOWNLOAD
            } else {
                if (kind.isUpload) REQ_PAUSE_UPLOAD else REQ_PAUSE_DOWNLOAD
            },
            standalone = standalone
        )
        val cancelIntent = confirmCancelIntent(
            context,
            kind = kind,
            requestCode = if (kind.isUpload) REQ_CANCEL_UPLOAD else REQ_CANCEL_DOWNLOAD
        )
        val actions = listOf(
            LiveActivityNotification.action(context, toggleIcon, toggleLabel, toggleIntent),
            LiveActivityNotification.action(
                context,
                com.reiux.lumen.R.drawable.ic_notif_x,
                cancelLabel,
                cancelIntent
            )
        )
        val publicTitle = if (kind.isUpload) {
            context.getString(com.reiux.lumen.R.string.notif_live_public_teledrive_upload)
        } else {
            context.getString(com.reiux.lumen.R.string.notif_live_public_teledrive_download)
        }
        val publicText = if (spec.paused) {
            context.getString(com.reiux.lumen.R.string.notif_live_paused)
        } else {
            context.getString(com.reiux.lumen.R.string.notif_live_in_progress)
        }
        return LiveActivityNotification.build(
            context,
            LiveActivityCard(
                smallIcon = R.drawable.ic_notification,
                title = spec.title,
                text = spec.text,
                meta = spec.meta,
                publicTitle = publicTitle,
                publicText = publicText,
                percent = spec.percent,
                indeterminate = spec.indeterminate,
                paused = spec.paused,
                accentColor = kind.accentColor,
                chipText = spec.chipText,
                contentIntent = openIntent,
                actions = actions
            )
        )
    }

    fun idleSpec(context: Context, kind: TransferCardKind): TransferCardSpec {
        val title = if (kind.isUpload) {
            context.getString(com.reiux.lumen.R.string.notif_live_uploading_teledrive)
        } else {
            context.getString(com.reiux.lumen.R.string.notif_live_downloading_teledrive)
        }
        return TransferCardSpec(
            title = title,
            text = context.getString(com.reiux.lumen.R.string.notif_live_preparing),
            meta = null,
            percent = 0,
            indeterminate = true,
            paused = false,
            chipText = "···"
        )
    }

    const val EXTRA_CARD_STANDALONE = "card_standalone"

    /** Transfer rows owned by copy runs; their copy card controls them instead. */
    fun internalTransferIds(): Set<String> = buildSet {
        GPhotosCopyHolder.current()?.internalTransferIdsSnapshot()?.let(::addAll)
        GPhotosUploadHolder.current()?.internalTransferIdsSnapshot()?.let(::addAll)
    }

    fun standaloneId(kind: TransferCardKind): Int =
        if (kind.isUpload) NOTIFICATION_ID_UPLOAD_STANDALONE else NOTIFICATION_ID_DOWNLOAD_STANDALONE

    fun openIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            action = AppNotifications.ACTION_OPEN_DESTINATION
            putExtra(AppNotifications.EXTRA_DESTINATION, AppNotifications.DESTINATION_TRANSFERS)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        return PendingIntent.getActivity(
            context,
            REQ_OPEN,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun postStandalone(context: Context, kind: TransferCardKind, notification: Notification) {
        runCatching {
            context.getSystemService(NotificationManager::class.java)
                ?.notify(standaloneId(kind), notification)
        }
    }

    fun cancelStandalone(context: Context, kind: TransferCardKind) {
        runCatching {
            context.getSystemService(NotificationManager::class.java)?.cancel(standaloneId(kind))
        }
    }

    fun cancelAllStandalone(context: Context) {
        TransferCardKind.entries.forEach { cancelStandalone(context, it) }
    }

    const val ACTION_CANCEL_BROADCAST = "com.drdisagree.teledrive.flow.ACTION_CONFIRM_CANCEL_FROM_CARD"

    private fun actionIntent(
        context: Context,
        action: String,
        kind: TransferCardKind,
        requestCode: Int,
        standalone: Boolean
    ): PendingIntent {
        val intent = Intent(context, TransferActionReceiver::class.java).apply {
            this.action = action
            putExtra(EXTRA_TRANSFER_KIND, kind.key)
            putExtra(EXTRA_CARD_STANDALONE, standalone)
        }
        return PendingIntent.getBroadcast(
            context,
            if (standalone) requestCode + 16 else requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun confirmCancelIntent(
        context: Context,
        kind: TransferCardKind,
        requestCode: Int
    ): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            action = AppNotifications.ACTION_CONFIRM_CANCEL
            putExtra(
                AppNotifications.EXTRA_CANCEL_TARGET,
                if (kind.isUpload) {
                    AppNotifications.CANCEL_TARGET_TRANSFER_UPLOAD
                } else {
                    AppNotifications.CANCEL_TARGET_TRANSFER_DOWNLOAD
                }
            )
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private val ONGOING_STATES = setOf(
        TransferState.QUEUED,
        TransferState.RUNNING,
        TransferState.PAUSED
    )

    private const val REQ_OPEN = 250
    private const val REQ_PAUSE_UPLOAD = 251
    private const val REQ_PAUSE_DOWNLOAD = 252
    private const val REQ_RESUME_UPLOAD = 253
    private const val REQ_RESUME_DOWNLOAD = 254
    private const val REQ_CANCEL_UPLOAD = 255
    private const val REQ_CANCEL_DOWNLOAD = 256
}

internal fun TransferType.isUploadKind(): Boolean =
    this == TransferType.UPLOAD || this == TransferType.BACKUP
