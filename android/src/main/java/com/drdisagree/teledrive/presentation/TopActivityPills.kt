package com.drdisagree.teledrive.presentation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.domain.model.TransferTask
import com.drdisagree.teledrive.presentation.components.colorOsSpringPress
import com.drdisagree.teledrive.presentation.components.glass.GlassStyles
import com.drdisagree.teledrive.presentation.components.glass.LocalGlassBackdrop
import com.drdisagree.teledrive.presentation.components.glass.LocalLiquidGlass
import com.drdisagree.teledrive.presentation.components.glass.liquidGlass
import com.drdisagree.teledrive.presentation.copy.CopyRunUi
import com.drdisagree.teledrive.presentation.theme.ColorOsStyle
import com.reiux.lumen.LumenDownloadStatus
import com.reiux.lumen.LumenLiveStatus

private data class ActivityPillItem(
    val key: String,
    val label: String,
    val icon: ImageVector,
    val accent: Color,
    val isPaused: Boolean,
    val workspace: AppWorkspace
)

/**
 * Clean, minimal top pill(s) shown while any transfer, copy, download, or upload is active.
 * Displays only the concise action label (e.g. "Copying", "Downloading", "Uploading").
 * Tapping redirects directly to the Backup & Activity sheet.
 */
@Composable
fun TopActivityPills(
    teledriveTransfers: List<TransferTask>,
    teledrivePausedTransfers: List<TransferTask>,
    lumenStatus: LumenLiveStatus?,
    lumenDownloadStatus: LumenDownloadStatus?,
    gphotosCopyRun: CopyRunUi?,
    gphotosUploadCopyRun: CopyRunUi?,
    onOpenBackupActivity: (AppWorkspace) -> Unit
) {
    val primaryAccent = MaterialTheme.colorScheme.primary
    val tertiaryAccent = MaterialTheme.colorScheme.tertiary
    val pausedAccent = Color(0xFFF59E0B)

    val pills = buildList {
        val copyActive = gphotosCopyRun?.takeIf { it.active || it.paused }
        val uploadCopyActive = gphotosUploadCopyRun?.takeIf { it.active || it.paused }
        if (copyActive != null || uploadCopyActive != null) {
            val copyPaused = (copyActive == null || copyActive.paused) &&
                (uploadCopyActive == null || uploadCopyActive.paused)
            add(
                ActivityPillItem(
                    key = "copy",
                    label = if (copyPaused) "Copy paused" else "Copying",
                    icon = Icons.Rounded.SwapHoriz,
                    accent = if (copyPaused) pausedAccent else primaryAccent,
                    isPaused = copyPaused,
                    workspace = AppWorkspace.TELEDRIVE
                )
            )
        }

        val allTd = teledriveTransfers + teledrivePausedTransfers
        if (allTd.isNotEmpty() && copyActive == null) {
            val tdPaused = teledriveTransfers.isEmpty() && teledrivePausedTransfers.isNotEmpty()
            val hasDownload = allTd.any { it.type.isIncoming }
            val hasUpload = allTd.any { !it.type.isIncoming }
            if (hasDownload) {
                add(
                    ActivityPillItem(
                        key = "td_dl",
                        label = if (tdPaused) "Paused" else "Downloading",
                        icon = Icons.Rounded.Download,
                        accent = if (tdPaused) pausedAccent else primaryAccent,
                        isPaused = tdPaused,
                        workspace = AppWorkspace.TELEDRIVE
                    )
                )
            }
            if (hasUpload) {
                add(
                    ActivityPillItem(
                        key = "td_ul",
                        label = if (tdPaused) "Paused" else "Uploading",
                        icon = Icons.Rounded.CloudUpload,
                        accent = if (tdPaused) pausedAccent else primaryAccent,
                        isPaused = tdPaused,
                        workspace = AppWorkspace.TELEDRIVE
                    )
                )
            }
        }

        if (lumenStatus != null && (lumenStatus.isActive || lumenStatus.isPaused) && uploadCopyActive == null) {
            add(
                ActivityPillItem(
                    key = "lumen_ul",
                    label = if (lumenStatus.isPaused) "Paused" else "Uploading",
                    icon = Icons.Rounded.CloudUpload,
                    accent = if (lumenStatus.isPaused) pausedAccent else tertiaryAccent,
                    isPaused = lumenStatus.isPaused,
                    workspace = AppWorkspace.LUMEN
                )
            )
        }

        if (lumenDownloadStatus != null) {
            add(
                ActivityPillItem(
                    key = "lumen_dl",
                    label = "Downloading",
                    icon = Icons.Rounded.Download,
                    accent = tertiaryAccent,
                    isPaused = false,
                    workspace = AppWorkspace.LUMEN
                )
            )
        }
    }

    var cachedPills by remember { mutableStateOf<List<ActivityPillItem>>(emptyList()) }
    LaunchedEffect(pills) {
        if (pills.isNotEmpty()) cachedPills = pills
    }

    AnimatedVisibility(
        visible = pills.isNotEmpty(),
        enter = expandVertically(spring(dampingRatio = 0.78f, stiffness = 460f)) + fadeIn(tween(150)),
        exit = shrinkVertically(spring(dampingRatio = 0.86f, stiffness = 460f)) + fadeOut(tween(120))
    ) {
        val visible = if (pills.isNotEmpty()) pills else cachedPills
        if (visible.isEmpty()) return@AnimatedVisibility
        val haptic = LocalHapticFeedback.current
        val dotAlpha: State<Float>? = if (visible.all { it.isPaused }) {
            null
        } else {
            val pulse = rememberInfiniteTransition(label = "activityPillPulse")
            pulse.animateFloat(
                initialValue = 0.4f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse),
                label = "activityPillDot"
            )
        }

        val t = ColorOsStyle.glassIntensity()
        val backdrop = LocalGlassBackdrop.current
        val useRealGlass = backdrop != null && LocalLiquidGlass.current && t > 0f
        val pillBg = if (t > 0f) {
            if (ColorOsStyle.isDark()) {
                Color(0xFF0E131E).copy(alpha = (0.88f - 0.62f * t).coerceIn(0.20f, 0.88f))
            } else {
                Color.White.copy(alpha = (0.92f - 0.62f * t).coerceIn(0.24f, 0.92f))
            }
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp, bottom = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            visible.take(3).forEach { pill ->
                Surface(
                    modifier = Modifier
                        .colorOsSpringPress(0.95f)
                        .clip(CircleShape)
                        .let { m ->
                            if (useRealGlass) {
                                m.liquidGlass(backdrop, GlassStyles.bar(null, pillBg))
                            } else {
                                m
                            }
                        }
                        .clickable(role = Role.Button) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOpenBackupActivity(pill.workspace)
                        },
                    shape = CircleShape,
                    color = if (useRealGlass) Color.Transparent else pillBg,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    border = ColorOsStyle.glassBorder(emphasized = false)
                        ?: BorderStroke(0.8.dp, pill.accent.copy(alpha = 0.35f)),
                    shadowElevation = if (t > 0f) 4.dp else 1.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(
                                    pill.accent.copy(
                                        alpha = if (pill.isPaused) 0.7f else (dotAlpha?.value ?: 1f)
                                    )
                                )
                        )
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            imageVector = pill.icon,
                            contentDescription = null,
                            tint = pill.accent,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = pill.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
