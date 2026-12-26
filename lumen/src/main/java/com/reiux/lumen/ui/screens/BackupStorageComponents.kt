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
import androidx.compose.material.icons.rounded.Photo
import androidx.compose.material.icons.rounded.PhotoAlbum
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.reiux.lumen.data.network.GooglePhotosQuota

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun GPhotosStorageSheet(
    accountEmail: String?,
    quota: GooglePhotosQuota?,
    photosCount: Int,
    videosCount: Int,
    albumsCount: Int,
    hasMoreItems: Boolean,
    onOpenPhotos: () -> Unit,
    onOpenVideos: () -> Unit,
    onOpenAlbums: () -> Unit,
    onDismiss: () -> Unit
) {
    val showExact = !hasMoreItems && (photosCount + videosCount) > 0
    GlassModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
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
            Spacer(Modifier.height(14.dp))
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
                                text = "Google Photos",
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
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
            val rows = listOf(
                Triple(
                    "Photos",
                    if (showExact) "$photosCount items" else "Browse all photos",
                    Icons.Rounded.Photo to Color(0xFF2563EB)
                ) to onOpenPhotos,
                Triple(
                    "Videos",
                    if (showExact) "$videosCount items" else "Browse all videos",
                    Icons.Rounded.Videocam to Color(0xFF7C3AED)
                ) to onOpenVideos,
                Triple(
                    "Albums",
                    if (albumsCount > 0) "$albumsCount albums" else "Browse albums",
                    Icons.Rounded.PhotoAlbum to Color(0xFF9B5DE5)
                ) to onOpenAlbums
            )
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
