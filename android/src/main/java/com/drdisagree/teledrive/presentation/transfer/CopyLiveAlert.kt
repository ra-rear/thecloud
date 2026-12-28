package com.drdisagree.teledrive.presentation.transfer

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import com.drdisagree.teledrive.R
import com.drdisagree.teledrive.presentation.common.Formatters
import com.drdisagree.teledrive.presentation.copy.CopyDirection
import com.drdisagree.teledrive.presentation.copy.CopyRunUi
import com.reiux.lumen.notification.LiveActivityCard
import com.reiux.lumen.notification.LiveActivityNotification

/** Minimal native live card shared by both copy directions. */
object CopyLiveAlert {
    const val COLOR_TO_TELEDRIVE = 0xFF10B981.toInt()
    const val COLOR_TO_GPHOTOS = 0xFFF59E0B.toInt()

    fun buildNotification(
        context: Context,
        run: CopyRunUi?,
        direction: CopyDirection,
        openIntent: PendingIntent?,
        togglePauseIntent: PendingIntent,
        cancelIntent: PendingIntent
    ): Notification {
        val paused = run != null && run.active && run.paused
        val active = run?.active == true
        val percent = run?.percent?.coerceIn(0, 100) ?: 0
        val title = when {
            paused -> context.getString(com.reiux.lumen.R.string.notif_live_copy_paused)
            direction == CopyDirection.TO_GPHOTOS ->
                context.getString(com.reiux.lumen.R.string.notif_live_copying_gphotos)
            else -> context.getString(com.reiux.lumen.R.string.notif_live_copying_teledrive)
        }
        val text = run?.currentName?.takeIf { it.isNotBlank() }
            ?: run?.destination?.takeIf { it.isNotBlank() }
            ?: context.getString(com.reiux.lumen.R.string.notif_live_preparing)
        val metaParts = buildList {
            if (run != null && run.total > 1) {
                add(context.getString(com.reiux.lumen.R.string.notif_live_files_count, run.finished, run.total))
            }
            if (!paused && run != null && run.speed > 0L) {
                add(Formatters.speed(run.speed))
            }
        }
        val toggleTitle = context.getString(
            if (paused) com.reiux.lumen.R.string.notif_action_resume
            else com.reiux.lumen.R.string.notif_action_pause
        )
        val toggleIcon = if (paused) {
            com.reiux.lumen.R.drawable.ic_notif_play
        } else {
            com.reiux.lumen.R.drawable.ic_notif_pause
        }
        val actions = listOf(
            LiveActivityNotification.action(context, toggleIcon, toggleTitle, togglePauseIntent),
            LiveActivityNotification.action(
                context,
                com.reiux.lumen.R.drawable.ic_notif_x,
                context.getString(com.reiux.lumen.R.string.notif_action_cancel),
                cancelIntent
            )
        )
        val publicTitle = context.getString(
            if (direction == CopyDirection.TO_GPHOTOS) {
                com.reiux.lumen.R.string.notif_live_public_gphotos_upload_copy
            } else {
                com.reiux.lumen.R.string.notif_live_public_teledrive_copy
            }
        )
        val publicText = context.getString(
            if (paused) com.reiux.lumen.R.string.notif_live_paused
            else com.reiux.lumen.R.string.notif_live_in_progress
        )
        val chip = if (paused) {
            context.getString(com.reiux.lumen.R.string.notif_live_paused)
        } else {
            "$percent%"
        }
        return LiveActivityNotification.build(
            context,
            LiveActivityCard(
                smallIcon = R.drawable.ic_notification,
                title = title,
                text = text,
                meta = metaParts.joinToString(" · ").ifBlank { null },
                publicTitle = publicTitle,
                publicText = publicText,
                percent = percent,
                indeterminate = !paused && (!active || (run?.total ?: 0) <= 0),
                paused = paused,
                accentColor = if (direction == CopyDirection.TO_GPHOTOS) {
                    COLOR_TO_GPHOTOS
                } else {
                    COLOR_TO_TELEDRIVE
                },
                chipText = chip,
                contentIntent = openIntent,
                actions = actions
            )
        )
    }
}
