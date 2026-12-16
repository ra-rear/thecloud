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
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.domain.model.TransferState
import com.drdisagree.teledrive.domain.model.TransferTask
import com.drdisagree.teledrive.presentation.components.colorOsSpringPress
import com.drdisagree.teledrive.presentation.components.glass.GlassStyles
import com.drdisagree.teledrive.presentation.components.glass.LocalGlassBackdrop
import com.drdisagree.teledrive.presentation.components.glass.LocalLiquidGlass
import com.drdisagree.teledrive.presentation.components.glass.liquidGlass
import com.drdisagree.teledrive.presentation.theme.ColorOsStyle
import com.reiux.lumen.LumenLiveStatus
import kotlin.math.roundToInt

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
    val onCancel: () -> Unit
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
    onCancelLumen: () -> Unit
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
        if (visibleChannels.isEmpty()) return@AnimatedVisibility
        var expanded by remember { mutableStateOf(false) }
        val haptic = LocalHapticFeedback.current
        // Paused channels render a static dim icon, so the breathing animation is only created
        // while something is actually running. Otherwise the island would request frames forever.
        val dotAlpha: State<Float>? = if (visibleChannels.all { it.isPaused }) {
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
        val overallPercent = visibleChannels
            .map { it.percent.coerceIn(0, 100) }
            .average()
            .roundToInt()
        val activeAccent = visibleChannels
            .firstOrNull { it.id == activeWorkspace }?.accent
            ?: visibleChannels.first().accent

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
                // Header: pulsing dot, live label, overall percent and expand chevron.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(role = Role.Button) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            expanded = !expanded
                        }
                        .padding(start = 14.dp, end = 8.dp, top = 8.dp, bottom = if (expanded) 8.dp else 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(activeAccent.copy(alpha = (dotAlpha?.value ?: 0.55f) * 0.9f))
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (expanded) "Upload details" else "Live uploads",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = "$overallPercent%",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .padding(start = 4.dp)
                            .size(18.dp)
                    )
                }

                if (!expanded) {
                    // Concept 3: every active channel as its own row with a progress line.
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp)
                            .padding(bottom = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        visibleChannels.take(2).forEach { channel ->
                            CollapsedChannelRow(channel = channel, haptic = haptic, pulseAlpha = dotAlpha?.value)
                        }
                    }
                } else {
                    // Concept 2: detailed glass cards with per-file rows and actions.
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .padding(bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        visibleChannels.forEach { channel ->
                            ExpandedChannelCard(
                                channel = channel,
                                haptic = haptic,
                                pulseAlpha = dotAlpha?.value,
                                transfers = if (channel.id == AppWorkspace.TELEDRIVE) teledriveTransfers else emptyList(),
                                onOpenWorkspace = { onSwitchWorkspace(channel.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CollapsedChannelRow(
    channel: LiveIslandChannel,
    haptic: HapticFeedback,
    pulseAlpha: Float?
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(channel.accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = channel.icon,
                    contentDescription = null,
                    tint = channel.accent.copy(
                        alpha = if (channel.isPaused) 0.55f else (pulseAlpha ?: 1f)
                    ),
                    modifier = Modifier.size(15.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = channel.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = channel.accent
                    )
                    Text(
                        text = "• ${channel.subtitle}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = channel.fileName,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = "${channel.percent}%",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
            IconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    channel.onPauseToggle()
                },
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = if (channel.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            }
            IconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    channel.onCancel()
                },
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
        Spacer(Modifier.size(6.dp))
        LiquidGlassProgressBar(
            progress = { (channel.percent / 100f).coerceIn(0f, 1f) },
            color = channel.accent,
            height = 3.dp,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

private const val MAX_FILE_ROWS = 5

@Composable
private fun ExpandedChannelCard(
    channel: LiveIslandChannel,
    haptic: HapticFeedback,
    pulseAlpha: Float?,
    transfers: List<TransferTask>,
    onOpenWorkspace: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ColorOsStyle.subtleCardColor(MaterialTheme.colorScheme.surfaceContainer),
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = ColorOsStyle.glassBorder(emphasized = false)
            ?: BorderStroke(0.6.dp, channel.accent.copy(alpha = 0.28f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onOpenWorkspace)
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(channel.accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = channel.icon,
                            contentDescription = null,
                            tint = channel.accent.copy(
                                alpha = if (channel.isPaused) 0.55f else (pulseAlpha ?: 1f)
                            ),
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "${channel.label} • ${channel.subtitle}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = channel.accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = channel.fileName,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        channel.onPauseToggle()
                    },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = if (channel.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        channel.onCancel()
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
                progress = { (channel.percent / 100f).coerceIn(0f, 1f) },
                color = channel.accent,
                height = 4.dp,
                modifier = Modifier.fillMaxWidth()
            )

            if (transfers.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    transfers.take(MAX_FILE_ROWS).forEach { task ->
                        TransferFileRow(task = task, accent = channel.accent)
                    }
                }
                if (transfers.size > MAX_FILE_ROWS) {
                    Text(
                        text = "+${transfers.size - MAX_FILE_ROWS} more in queue",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun TransferFileRow(task: TransferTask, accent: Color) {
    val total = task.sizeBytes.coerceAtLeast(1L)
    val fraction = (task.transferredBytes.toFloat() / total).coerceIn(0f, 1f)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = task.displayName,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "${(fraction * 100f).roundToInt()}%",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        LiquidGlassProgressBar(
            progress = { fraction },
            color = accent,
            height = 2.dp,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
