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
import com.drdisagree.teledrive.presentation.copy.BackupActivityTab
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
    val workspace: AppWorkspace,
    val tab: BackupActivityTab
)

/**
 * Clean, minimal top pill(s) shown while any transfer, copy, download, or upload is active.
 * Displays concise independent pills (e.g. "Uploading", "Downloading", "Copying") without
 * suppressing parallel tasks. Tapping opens the full-screen Activity window on that exact tab.
 */
@Composable
fun TopActivityPills(
    teledriveTransfers: List<TransferTask>,
    teledrivePausedTransfers: List<TransferTask>,
    lumenStatus: LumenLiveStatus?,
    lumenDownloadStatus: LumenDownloadStatus?,
    gphotosCopyRun: CopyRunUi?,
    gphotosUploadCopyRun: CopyRunUi?,
    onOpenBackupActivity: (AppWorkspace, BackupActivityTab) -> Unit
) {
    val primaryAccent = MaterialTheme.colorScheme.primary
    val tertiaryAccent = MaterialTheme.colorScheme.tertiary
    val pausedAccent = Color(0xFFF59E0B)

    val pills = buildList {
        val allTd = teledriveTransfers + teledrivePausedTransfers
        val tdDownloads = allTd.filter { it.type.isIncoming }
        val tdUploads = allTd.filter { !it.type.isIncoming }

        val ulLumenActive = lumenStatus != null && (lumenStatus.isActive || lumenStatus.isPaused)
        if (ulLumenActive || tdUploads.isNotEmpty()) {
            val lumenPaused = lumenStatus?.isPaused == true
            val tdUlPaused = tdUploads.isEmpty() || tdUploads.none { t -> teledriveTransfers.any { it.id == t.id } }
            val allPaused = (!ulLumenActive || lumenPaused) && tdUlPaused
            val targetWs = if (ulLumenActive) AppWorkspace.LUMEN else AppWorkspace.TELEDRIVE
            add(
                ActivityPillItem(
                    key = "ul",
                    label = if (allPaused) "Upload paused" else "Uploading",
                    icon = Icons.Rounded.CloudUpload,
                    accent = if (allPaused) pausedAccent else if (targetWs == AppWorkspace.LUMEN) tertiaryAccent else primaryAccent,
                    isPaused = allPaused,
                    workspace = targetWs,
                    tab = BackupActivityTab.UPLOADING
                )
            )
        }

        if (lumenDownloadStatus != null || tdDownloads.isNotEmpty()) {
            val tdDlPaused = tdDownloads.isNotEmpty() && tdDownloads.none { t -> teledriveTransfers.any { it.id == t.id } }
            val allPaused = lumenDownloadStatus == null && tdDlPaused
            val targetWs = if (lumenDownloadStatus != null) AppWorkspace.LUMEN else AppWorkspace.TELEDRIVE
            add(
                ActivityPillItem(
                    key = "dl",
                    label = if (allPaused) "Download paused" else "Downloading",
                    icon = Icons.Rounded.Download,
                    accent = if (allPaused) pausedAccent else if (targetWs == AppWorkspace.LUMEN) tertiaryAccent else primaryAccent,
                    isPaused = allPaused,
                    workspace = targetWs,
                    tab = BackupActivityTab.DOWNLOADING
                )
            )
        }

        val copyActive = gphotosCopyRun?.takeIf { it.active || it.paused || it.resumable }
        val uploadCopyActive = gphotosUploadCopyRun?.takeIf { it.active || it.paused || it.resumable }
        if (copyActive != null || uploadCopyActive != null) {
            val copyPaused = (copyActive == null || copyActive.paused || copyActive.resumable) &&
                (uploadCopyActive == null || uploadCopyActive.paused || uploadCopyActive.resumable)
            add(
                ActivityPillItem(
                    key = "copy",
                    label = if (copyPaused) "Copy paused" else "Copying",
                    icon = Icons.Rounded.SwapHoriz,
                    accent = if (copyPaused) pausedAccent else primaryAccent,
                    isPaused = copyPaused,
                    workspace = if (copyActive != null) AppWorkspace.LUMEN else AppWorkspace.TELEDRIVE,
                    tab = BackupActivityTab.COPYING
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
                            onOpenBackupActivity(pill.workspace, pill.tab)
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
