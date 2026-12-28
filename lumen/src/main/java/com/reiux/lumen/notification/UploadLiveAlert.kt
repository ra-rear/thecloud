package com.reiux.lumen.notification

import android.app.Notification
import android.content.Context
import com.reiux.lumen.LumenEngine
import com.reiux.lumen.R
import com.reiux.lumen.data.model.UploadItem
import com.reiux.lumen.data.model.UploadStatus
import com.reiux.lumen.service.UploadForegroundService

/** Immutable visual state for the G-photos upload card; used to skip redundant repaints. */
data class UploadLiveSnapshot(
    val title: String,
    val text: String,
    val meta: String?,
    val percent: Int,
    val indeterminate: Boolean,
    val paused: Boolean,
    val showResume: Boolean,
    val showPause: Boolean,
    val chipText: String?
)

/**
 * G-photos upload live card. It is completely independent from TeleDrive's transfer cards so
 * both uploads can be paused/resumed from their own notification.
 */
object UploadLiveAlert {

    const val CHANNEL_ID = LiveActivityNotification.CHANNEL_ID
    const val COLOR_GPHOTOS = 0xFF2CCFB0.toInt()

    fun ensureNotificationChannel(context: Context) {
        LiveActivityNotification.ensureChannel(context)
    }

    fun snapshot(context: Context): UploadLiveSnapshot? {
        val app = LumenEngine.get(context)
        val repo = app.uploadRepository
        val isUploading = repo.isUploading.value
        val isPaused = repo.isPaused.value
        if (!isUploading && !isPaused) return null

        val queue = repo.queue.value.filterNot { InternalWorkRegistry.isUploadItemHidden(it.id) }
        val currentItem = repo.currentUploadingItem.value
            ?.takeIf { !InternalWorkRegistry.isUploadItemHidden(it.id) }
            ?: queue.firstOrNull {
                it.status == UploadStatus.HASHING ||
                    it.status == UploadStatus.CHECKING ||
                    it.status == UploadStatus.UPLOADING ||
                    it.status == UploadStatus.COMMITTING
            }
        if (queue.isEmpty() && currentItem == null) return null
        val conditionNotice = repo.conditionNotice.value
        val uploadSpeed = repo.uploadSpeed.value

        val progressMap = repo.uploadProgressBytes.value
        val totalInQueue = queue.size
        val processedInQueue = queue.count {
            it.status == UploadStatus.COMPLETED ||
                it.status == UploadStatus.SKIPPED ||
                it.status == UploadStatus.FAILED
        }
        val currentFileSize = currentItem?.fileSize ?: 0L
        val currentFileUploaded = currentItem?.let { progressMap[it.id] ?: it.bytesUploaded } ?: 0L
        val filePercent = if (currentFileSize > 0L) {
            ((currentFileUploaded.toDouble() / currentFileSize.toDouble()) * 100.0).toInt().coerceIn(0, 100)
        } else 0
        val totalBytes = queue.sumOf { it.fileSize.coerceAtLeast(0L) }
        val doneBytes = queue.sumOf { item ->
            when (item.status) {
                UploadStatus.COMPLETED, UploadStatus.SKIPPED, UploadStatus.FAILED -> item.fileSize.coerceAtLeast(0L)
                UploadStatus.UPLOADING, UploadStatus.COMMITTING ->
                    (progressMap[item.id] ?: item.bytesUploaded).coerceIn(0L, item.fileSize.coerceAtLeast(0L))
                else -> 0L
            }
        }
        val fileFraction = if (currentFileSize > 0L) {
            (currentFileUploaded.toDouble() / currentFileSize.toDouble()).coerceIn(0.0, 1.0)
        } else 0.0
        val batchPercent = when {
            totalBytes > 0L -> ((doneBytes.toDouble() / totalBytes.toDouble()) * 100.0).toInt().coerceIn(0, 100)
            totalInQueue > 0 -> (((processedInQueue.toDouble() + fileFraction) / totalInQueue.toDouble()) * 100.0).toInt().coerceIn(0, 100)
            else -> 0
        }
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
                indeterminate = batchPercent == 0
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

        val title = if (statusPaused) {
            context.getString(R.string.notif_live_upload_paused)
        } else {
            context.getString(R.string.notif_live_uploading_gphotos)
        }
        val text = when {
            conditionNotice != null -> conditionNotice
            !currentItem?.fileName.isNullOrBlank() -> currentItem.fileName
            else -> context.getString(R.string.notif_live_preparing)
        }
        val metaParts = buildList {
            if (totalInQueue > 1) {
                add(context.getString(R.string.notif_live_files_count, fileIndex, totalInQueue))
            }
            if (!statusPaused && !uploadSpeed.isNullOrBlank()) add(uploadSpeed)
        }
        val chip = when {
            statusPaused -> context.getString(R.string.notif_live_paused)
            indeterminate -> null
            else -> "$percent%"
        }
        return UploadLiveSnapshot(
            title = title,
            text = text,
            meta = metaParts.joinToString(" · ").ifBlank { null },
            percent = percent,
            indeterminate = indeterminate,
            paused = statusPaused,
            showResume = isPaused,
            showPause = !statusPaused && isUploading,
            chipText = chip
        )
    }

    fun buildNotification(context: Context, snapshot: UploadLiveSnapshot): Notification {
        val actions = buildList {
            if (snapshot.showResume) {
                add(
                    LiveActivityNotification.action(
                        context,
                        R.drawable.ic_notif_play,
                        context.getString(R.string.notif_action_resume),
                        UploadForegroundService.createResumePendingIntent(context)
                    )
                )
            } else if (snapshot.showPause) {
                add(
                    LiveActivityNotification.action(
                        context,
                        R.drawable.ic_notif_pause,
                        context.getString(R.string.notif_action_pause),
                        UploadForegroundService.createPausePendingIntent(context)
                    )
                )
            }
            add(
                LiveActivityNotification.action(
                    context,
                    R.drawable.ic_notif_x,
                    context.getString(R.string.notif_action_cancel),
                    UploadForegroundService.createConfirmCancelPendingIntent(context)
                )
            )
        }
        return LiveActivityNotification.build(
            context,
            LiveActivityCard(
                smallIcon = R.drawable.ic_notif_alert_small,
                title = snapshot.title,
                text = snapshot.text,
                meta = snapshot.meta,
                publicTitle = context.getString(R.string.notif_live_public_gphotos_upload),
                publicText = if (snapshot.paused) {
                    context.getString(R.string.notif_live_paused)
                } else {
                    context.getString(R.string.notif_live_in_progress)
                },
                percent = snapshot.percent,
                indeterminate = snapshot.indeterminate,
                paused = snapshot.paused,
                accentColor = COLOR_GPHOTOS,
                chipText = snapshot.chipText,
                contentIntent = UploadForegroundService.createOpenPendingIntent(context),
                actions = actions
            )
        )
    }

    fun buildNotification(context: Context): Notification? {
        val snapshot = snapshot(context) ?: return null
        return buildNotification(context, snapshot)
    }
}
