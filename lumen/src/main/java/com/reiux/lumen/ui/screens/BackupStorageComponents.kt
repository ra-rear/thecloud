package com.reiux.lumen.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Photo
import androidx.compose.material.icons.rounded.PhotoAlbum
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.presentation.common.Formatters
import com.drdisagree.teledrive.presentation.components.LiquidGlassProgressBar
import com.drdisagree.teledrive.presentation.components.auroraBorder
import com.drdisagree.teledrive.presentation.components.auroraCardColor
import com.drdisagree.teledrive.presentation.components.glass.GlassModalBottomSheet
import com.reiux.lumen.R
import com.reiux.lumen.data.network.GPhotosDashboardSummary
import com.reiux.lumen.data.network.GPhotosLibraryCounts
import com.reiux.lumen.data.network.GooglePhotosQuota
import java.text.NumberFormat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun GPhotosStorageSheet(
    accountEmail: String?,
    quota: GooglePhotosQuota?,
    dashboardSummary: GPhotosDashboardSummary? = null,
    libraryCounts: GPhotosLibraryCounts?,
    isCounting: Boolean,
    countingProgress: GPhotosLibraryCounts?,
    photosCount: Int,
    videosCount: Int,
    albumsCount: Int,
    hasMoreItems: Boolean,
    onRefresh: () -> Unit,
    onPauseCount: () -> Unit = {},
    onOpenPhotos: () -> Unit,
    onOpenVideos: () -> Unit,
    onOpenArchive: () -> Unit,
    onOpenAlbums: () -> Unit,
    onDismiss: () -> Unit
) {
    val activeCounts = when {
        isCounting && countingProgress != null -> countingProgress
        libraryCounts != null -> libraryCounts
        else -> null
    }
    val dash = if (activeCounts?.isExact != true && !isCounting) dashboardSummary else null
    val displayPhotos = if (dash != null) dash.photosCount else (activeCounts?.photosCount ?: photosCount)
    val displayVideos = if (dash != null) (dash.videosCount ?: 0) else (activeCounts?.videosCount ?: videosCount)
    val displayArchived = activeCounts?.archivedCount ?: 0
    val isExact = activeCounts?.isExact == true && !isCounting
    val showPartial = (displayPhotos + displayVideos) > 0 && !isExact && dash == null
    val numFmt = remember { NumberFormat.getIntegerInstance() }
    val statusNote = when {
        isCounting && countingProgress != null && countingProgress.totalCount > 0 ->
            "Counting… ${numFmt.format(countingProgress.totalWithArchiveCount)} saved (tap to pause)"
        isCounting -> "Counting items from Google Photos…"
        isExact -> {
            val total = displayPhotos + displayVideos + displayArchived
            val extra = if (displayArchived > 0) " (${numFmt.format(displayArchived)} archived)" else ""
            "Exact count · ${numFmt.format(total)} total$extra · fast incremental updates"
        }
        dash != null ->
            "Google Dashboard estimate (~${numFmt.format(dash.combinedCount)}${if (dash.anyPlus) "+" else ""}) · may round or double-count albums. Tap refresh for exact split."
        activeCounts?.hasResumableCheckpoint == true ->
            "Paused at ${numFmt.format(activeCounts.totalWithArchiveCount)} · tap refresh to resume"
        hasMoreItems && (displayPhotos + displayVideos) > 0 ->
            "Tap refresh to count full library (saved automatically, never restarts)"
        else -> "Google Photos gives quota bytes directly; tap refresh to count items"
    }

    GlassModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Google Photos Storage",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    accountEmail?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = { if (isCounting) onPauseCount() else onRefresh() }
                ) {
                    if (isCounting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = if (activeCounts?.hasResumableCheckpoint == true) {
                                "Resume library count"
                            } else {
                                "Count library items"
                            }
                        )
                    }
                }
            }
            if (statusNote != null) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = statusNote,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(Modifier.height(12.dp))
            if (quota != null) {
                val frac = (quota.totalUsedBytes.toFloat() / quota.totalAvailableBytes.coerceAtLeast(1L)).coerceIn(0f, 1f)
                val otherUsed = (quota.totalUsedBytes - quota.usedByPhotosBytes).coerceAtLeast(0L)
                val freeBytes = (quota.totalAvailableBytes - quota.totalUsedBytes).coerceAtLeast(0L)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = auroraCardColor(),
                    border = auroraBorder()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${Formatters.bytes(quota.totalUsedBytes)} used",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "of ${Formatters.bytes(quota.totalAvailableBytes)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        LiquidGlassProgressBar(progress = { frac }, height = 6.dp, active = false)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Google Photos quota",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = Formatters.bytes(quota.usedByPhotosBytes),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (otherUsed > 0L) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Drive & Gmail",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = Formatters.bytes(otherUsed),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Free space",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = Formatters.bytes(freeBytes),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (displayPhotos + displayVideos > 0) {
                            Text(
                                text = "Quota size reflects storage-counting items only. Unlimited backups use 0 B.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
            val suffix = when {
                isExact -> ""
                isCounting -> "…"
                showPartial -> "+"
                else -> ""
            }
            val photosDetail = buildString {
                if (dash != null) {
                    append("~${dash.formattedPhotos} items (Google estimate)")
                } else if (displayPhotos > 0 || isExact) {
                    append("${numFmt.format(displayPhotos)}$suffix items")
                    if (activeCounts != null && activeCounts.inlinePhotosBytes > 0L) {
                        append(" · ${Formatters.bytes(activeCounts.inlinePhotosBytes)}")
                    }
                } else {
                    append("Browse all photos")
                }
            }
            val videosDetail = buildString {
                if (dash?.formattedVideos != null) {
                    append("~${dash.formattedVideos} items (Google estimate)")
                } else if (dash != null) {
                    append("Browse all videos")
                } else if (displayVideos > 0 || isExact) {
                    append("${numFmt.format(displayVideos)}$suffix items")
                    if (activeCounts != null && activeCounts.inlineVideosBytes > 0L) {
                        append(" · ${Formatters.bytes(activeCounts.inlineVideosBytes)}")
                    }
                } else {
                    append("Browse all videos")
                }
            }
            val rows = buildList {
                add(Triple("Photos", photosDetail, Icons.Rounded.Photo to Color(0xFF2563EB)) to onOpenPhotos)
                add(Triple("Videos", videosDetail, Icons.Rounded.Videocam to Color(0xFF7C3AED)) to onOpenVideos)
                if (displayArchived > 0) {
                    add(
                        Triple(
                            "Archived",
                            "${numFmt.format(displayArchived)} items",
                            Icons.Rounded.Archive to Color(0xFF8A93A6)
                        ) to onOpenArchive
                    )
                }
                add(
                    Triple(
                        "Albums",
                        if (albumsCount > 0) "${numFmt.format(albumsCount)} albums" else "Browse albums",
                        Icons.Rounded.PhotoAlbum to Color(0xFF9B5DE5)
                    ) to onOpenAlbums
                )
            }
            rows.forEachIndexed { idx, (meta, action) ->
                val (label, sub, iconPair) = meta
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(role = Role.Button, onClick = action)
                        .padding(horizontal = 10.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(iconPair.second.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(iconPair.first, contentDescription = null, tint = iconPair.second, modifier = Modifier.size(19.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (idx < rows.lastIndex) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                        modifier = Modifier.padding(horizontal = 10.dp)
                    )
                }
            }
        }
    }
}

fun calculateRemainingTimeText(
    context: android.content.Context,
    remainingBytes: Long,
    uploadSpeedStr: String?
): String? {
    if (remainingBytes <= 0 || uploadSpeedStr.isNullOrBlank()) return null

    val bytesPerSec = parseSpeedToBytesPerSecond(uploadSpeedStr) ?: return null
    if (bytesPerSec <= 0) return null

    val totalSeconds = remainingBytes / bytesPerSec
    if (totalSeconds < 1) return context.getString(R.string.backup_eta_seconds, 1L)
    if (totalSeconds < 60) return context.getString(R.string.backup_eta_seconds, totalSeconds)

    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    if (minutes < 60) {
        return context.getString(R.string.backup_eta_minutes, minutes, seconds)
    }

    val hours = minutes / 60
    val remMinutes = minutes % 60
    return context.getString(R.string.backup_eta_hours, hours, remMinutes)
}

fun parseSpeedToBytesPerSecond(speedStr: String): Long? {
    val parts = speedStr.trim().split(" ")
    if (parts.size < 2) return null
    val number = parts[0].toDoubleOrNull() ?: return null
    val unit = parts[1].uppercase()

    return when {
        unit.startsWith("GB") -> (number * 1024 * 1024 * 1024).toLong()
        unit.startsWith("MB") -> (number * 1024 * 1024).toLong()
        unit.startsWith("KB") -> (number * 1024).toLong()
        unit.startsWith("B") -> number.toLong()
        else -> null
    }
}
