package com.reiux.lumen.notification

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Bundle
import androidx.annotation.RequiresApi
import com.reiux.lumen.R

/**
 * One native, live-update friendly progress card.
 *
 * Keep this deliberately small: a verb title, one line of current-item text, an optional short
 * meta line, the native progress bar and at most two actions (pause/resume + cancel). Avoiding
 * RemoteViews keeps every card eligible for Android Live Updates, while using the same accent
 * colour + bright comet head as the in-app LiquidGlassProgressBar keeps the look consistent.
 */
data class LiveActivityCard(
    val smallIcon: Int,
    val title: CharSequence,
    val text: CharSequence? = null,
    val meta: CharSequence? = null,
    val publicTitle: CharSequence? = null,
    val publicText: CharSequence? = null,
    val percent: Int = 0,
    val indeterminate: Boolean = false,
    val paused: Boolean = false,
    val accentColor: Int,
    val chipText: String? = null,
    val contentIntent: PendingIntent? = null,
    val actions: List<Notification.Action> = emptyList()
)

object LiveActivityNotification {

    const val CHANNEL_ID = "live_activities"
    private const val EXTRA_REQUEST_PROMOTED_ONGOING = "android.requestPromotedOngoing"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notif_live_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notif_live_channel_desc)
                setSound(null, null)
                enableVibration(false)
                enableLights(false)
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_PRIVATE
            }
        )
    }

    fun action(
        context: Context,
        iconRes: Int,
        title: CharSequence,
        intent: PendingIntent
    ): Notification.Action = Notification.Action.Builder(
        Icon.createWithResource(context, iconRes),
        title,
        intent
    ).build()

    fun build(context: Context, card: LiveActivityCard): Notification {
        ensureChannel(context)
        val percent = card.percent.coerceIn(0, 100)
        val builder = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(card.smallIcon)
            .setColor(card.accentColor)
            .setContentTitle(card.title)
            .setContentText(card.text)
            .setContentIntent(card.contentIntent)
            .setCategory(Notification.CATEGORY_PROGRESS)
            .setVisibility(Notification.VISIBILITY_PRIVATE)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setAutoCancel(false)
            .setProgress(100, percent, card.indeterminate)

        if (!card.meta.isNullOrBlank()) builder.setSubText(card.meta)
        card.actions.forEach { builder.addAction(it) }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            builder.setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
        }
        if (Build.VERSION.SDK_INT >= 36) {
            applyProgressStyle(context, builder, card, percent)
            if (!card.chipText.isNullOrBlank()) builder.setShortCriticalText(card.chipText)
            requestPromotion(builder)
        }

        val notification = builder.build()
        val publicNotification = buildPublic(context, card, percent)
        if (publicNotification != null) notification.publicVersion = publicNotification
        return notification
    }

    private fun buildPublic(
        context: Context,
        card: LiveActivityCard,
        percent: Int
    ): Notification? {
        val publicTitle = card.publicTitle ?: return null
        val builder = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(card.smallIcon)
            .setColor(card.accentColor)
            .setContentTitle(publicTitle)
            .setContentText(card.publicText)
            .setContentIntent(card.contentIntent)
            .setCategory(Notification.CATEGORY_PROGRESS)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setProgress(100, percent, card.indeterminate)
        if (Build.VERSION.SDK_INT >= 36) {
            applyProgressStyle(context, builder, card, percent)
        }
        return builder.build()
    }

    @RequiresApi(36)
    private fun applyProgressStyle(
        context: Context,
        builder: Notification.Builder,
        card: LiveActivityCard,
        percent: Int
    ) {
        val style = Notification.ProgressStyle()
            .setStyledByProgress(true)
            .setProgressIndeterminate(card.indeterminate)
            .setProgress(percent)
            .addProgressSegment(
                Notification.ProgressStyle.Segment(100).setColor(card.accentColor)
            )
        if (!card.paused && !card.indeterminate && percent in 1..99) {
            style.setProgressTrackerIcon(
                Icon.createWithResource(context, R.drawable.ic_live_progress_tracker)
            )
        }
        builder.setStyle(style)
    }

    @RequiresApi(36)
    private fun requestPromotion(builder: Notification.Builder) {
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
            } catch (_: Exception) {
            }
        }
    }
}
