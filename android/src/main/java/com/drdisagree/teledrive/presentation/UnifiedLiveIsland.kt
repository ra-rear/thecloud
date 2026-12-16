package com.drdisagree.teledrive.presentation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.drdisagree.teledrive.presentation.components.LiquidGlassProgressBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.domain.model.TransferSection
import com.drdisagree.teledrive.domain.model.TransferState
import com.drdisagree.teledrive.domain.model.TransferTask
import com.drdisagree.teledrive.presentation.components.colorOsSpringPress
import com.drdisagree.teledrive.presentation.components.glass.GlassStyles
import com.drdisagree.teledrive.presentation.components.glass.LocalGlassBackdrop
import com.drdisagree.teledrive.presentation.components.glass.LocalLiquidGlass
import com.drdisagree.teledrive.presentation.components.glass.liquidGlass
import com.drdisagree.teledrive.presentation.theme.ColorOsStyle
import com.reiux.lumen.LumenLiveStatus

data class LiveIslandChannel(
    val id: AppWorkspace,
    val label: String,
    val fileName: String,
    val subtitle: String,
    val percent: Int,
    val isPaused: Boolean,
    val accent: Color,
    val icon: ImageVector,
    val onPauseToggle: () -> Unit,
    val onCancel: () -> Unit,
    /** When set, tapping the island opens this instead of expanding it inline. */
    val onOpenDetails: (() -> Unit)? = null
)

@Composable
fun UnifiedLiveIsland(
    activeWorkspace: AppWorkspace,
    onSwitchWorkspace: (AppWorkspace) -> Unit,
    teledriveTransfers: List<TransferTask>,
    teledrivePausedCount: Int,
    lumenStatus: LumenLiveStatus?,
    onPauseTeledrive: () -> Unit,
    onResumeTeledrive: () -> Unit,
    onCancelTeledrive: () -> Unit,
    onPauseLumen: () -> Unit,
    onResumeLumen: () -> Unit,
    onCancelLumen: () -> Unit,
    extraChannels: List<LiveIslandChannel> = emptyList()
) {
    val channels = buildList {
        val tdRunning = teledriveTransfers.filter { it.state == TransferState.RUNNING }
        val tdActiveCount = teledriveTransfers.size
        if (tdActiveCount > 0 || teledrivePausedCount > 0) {
            val allPaused = tdActiveCount == 0 && teledrivePausedCount > 0
            val totalBytes = teledriveTransfers.sumOf { it.sizeBytes.coerceAtLeast(0L) }
            val transferredBytes = teledriveTransfers.sumOf { it.transferredBytes.coerceIn(0L, it.sizeBytes.coerceAtLeast(0L)) }
            val percent = if (totalBytes > 0L) ((transferredBytes * 100L) / totalBytes).toInt().coerceIn(0, 100) else 0
            val primaryName = tdRunning.firstOrNull()?.displayName
                ?: teledriveTransfers.firstOrNull()?.displayName
                ?: if (allPaused) "$teledrivePausedCount paused" else "Queueing…"
            val countText = if (allPaused) "$teledrivePausedCount paused" else "$tdActiveCount active"
            add(
                LiveIslandChannel(
                    id = AppWorkspace.TELEDRIVE,
                    label = "TeleDrive",
                    fileName = primaryName,
                    subtitle = "$percent% • $countText",
                    percent = percent,
                    isPaused = allPaused,
                    accent = MaterialTheme.colorScheme.primary,
                    icon = Icons.Rounded.CloudUpload,
                    onPauseToggle = if (allPaused) onResumeTeledrive else onPauseTeledrive,
                    onCancel = onCancelTeledrive
                )
            )
        }
        if (lumenStatus != null && (lumenStatus.isActive || lumenStatus.isPaused)) {
            val sub = buildString {
                append("${lumenStatus.progressPercent}%")
                append(" • ${lumenStatus.completedCount}/${lumenStatus.totalCount}")
                lumenStatus.uploadSpeed?.let { append(" • $it") }
                if (lumenStatus.isPaused) append(" • Paused")
            }
            add(
                LiveIslandChannel(
                    id = AppWorkspace.LUMEN,
                    label = "G-photos",
                    fileName = lumenStatus.currentFileName
                        ?: lumenStatus.conditionNotice
                        ?: if (lumenStatus.isPaused) "Backup paused" else "Backing up photos",
                    subtitle = sub,
                    percent = lumenStatus.progressPercent,
                    isPaused = lumenStatus.isPaused,
                    accent = MaterialTheme.colorScheme.tertiary,
                    icon = Icons.Rounded.PhotoLibrary,
                    onPauseToggle = if (lumenStatus.isPaused) onResumeLumen else onPauseLumen,
                    onCancel = onCancelLumen
                )
            )
        }
        addAll(extraChannels)
    }

    var cachedChannels by remember { mutableStateOf<List<LiveIslandChannel>>(emptyList()) }
    if (channels.isNotEmpty()) {
        cachedChannels = channels
    }

    AnimatedVisibility(
        visible = channels.isNotEmpty(),
        enter = expandVertically(spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium)) + fadeIn(),
        exit = shrinkVertically(spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMedium)) + fadeOut()
    ) {
        val visibleChannels = if (channels.isNotEmpty()) channels else cachedChannels
        val primaryChannel = visibleChannels.firstOrNull { it.id == activeWorkspace }
            ?: visibleChannels.firstOrNull()
            ?: return@AnimatedVisibility
        var expanded by remember { mutableStateOf(false) }
        val haptic = LocalHapticFeedback.current
        // Paused channels render a static dim icon, so the breathing animation is only created
        // while something is actually running. Otherwise the island would request frames forever.
        val dotAlpha = if (primaryChannel.isPaused) {
            null
        } else {
            val pulse = rememberInfiniteTransition(label = "islandPulse")
            pulse.animateFloat(
                initialValue = 0.45f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse),
                label = "islandDotAlpha"
            )
        }

        val t = ColorOsStyle.glassIntensity()
        val backdrop = LocalGlassBackdrop.current
        val useRealGlass = backdrop != null && LocalLiquidGlass.current && t > 0f
        val islandColor = if (t > 0f) {
            if (ColorOsStyle.isDark()) {
                Color(0xFF0B0E16).copy(alpha = (0.90f - 0.70f * t).coerceIn(0.16f, 0.90f))
            } else {
                Color.White.copy(alpha = (0.92f - 0.66f * t).coerceIn(0.22f, 0.92f))
            }
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        }
        val islandShape = RoundedCornerShape(if (expanded) 24.dp else 99.dp)

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(spring(dampingRatio = 0.72f, stiffness = 420f))
                .colorOsSpringPress(0.975f, pullStrength = 0.9f)
                .clip(islandShape)
                .let { m ->
                    if (useRealGlass) {
                        m.liquidGlass(backdrop, GlassStyles.bar(if (expanded) 24.dp else 99.dp, islandColor))
                    } else {
                        m
                    }
                },
            shape = islandShape,
            color = if (useRealGlass) Color.Transparent else islandColor,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = ColorOsStyle.glassBorder(emphasized = true),
            shadowElevation = if (t > 0f) 10.dp else 4.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(role = Role.Button) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            val openDetails = primaryChannel.onOpenDetails
                            if (openDetails != null) openDetails() else expanded = !expanded
                        }
                        .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(primaryChannel.accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = primaryChannel.icon,
                            contentDescription = null,
                            tint = primaryChannel.accent.copy(
                                alpha = if (primaryChannel.isPaused) 0.55f else (dotAlpha?.value ?: 1f)
                            ),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = primaryChannel.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = primaryChannel.accent
                            )
                            Text(
                                text = "• ${primaryChannel.subtitle}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = primaryChannel.fileName,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (!expanded) {
                        IconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                primaryChannel.onPauseToggle()
                            },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = if (primaryChannel.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                primaryChannel.onCancel()
                            },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(end = 6.dp).size(18.dp)
                    )
                }

                if (expanded) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        visibleChannels.forEach { ch ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = ColorOsStyle.subtleCardColor(MaterialTheme.colorScheme.surfaceContainer),
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                border = ColorOsStyle.glassBorder(emphasized = false) ?: BorderStroke(0.6.dp, ch.accent.copy(alpha = 0.28f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .colorOsSpringPress(0.97f)
                                    .clickable {
                                        onSwitchWorkspace(ch.id)
                                    }
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(
                                            imageVector = ch.icon,
                                            contentDescription = null,
                                            tint = ch.accent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${ch.label} • ${ch.subtitle}",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = ch.accent
                                            )
                                            Text(
                                                text = ch.fileName,
                                                style = MaterialTheme.typography.bodySmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                ch.onPauseToggle()
                                            },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (ch.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                ch.onCancel()
                                            },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp),
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                    LiquidGlassProgressBar(
                                        progress = { (ch.percent / 100f).coerceIn(0f, 1f) },
                                        color = ch.accent,
                                        trackColor = ch.accent.copy(alpha = 0.16f),
                                        height = 6.dp,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
