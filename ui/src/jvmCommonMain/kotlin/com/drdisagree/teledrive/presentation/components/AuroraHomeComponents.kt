package com.drdisagree.teledrive.presentation.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.drdisagree.teledrive.presentation.common.Formatters
import com.drdisagree.teledrive.presentation.copy.CopyDirection
import com.drdisagree.teledrive.presentation.copy.CopyRunUi
import com.drdisagree.teledrive.presentation.copy.CopyStage
import com.drdisagree.teledrive.presentation.copy.GPhotosCopyController
import com.drdisagree.teledrive.presentation.copy.LocalGPhotosCopy
import com.drdisagree.teledrive.presentation.copy.LocalGPhotosDownload
import com.drdisagree.teledrive.presentation.copy.LocalGPhotosUpload
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.drdisagree.teledrive.presentation.components.glass.GlassModalBottomSheet
import com.drdisagree.teledrive.presentation.theme.ColorOsStyle
import com.drdisagree.teledrive.presentation.theme.LocalColorOsMode
import com.drdisagree.teledrive.presentation.theme.LocalPureBlack

/**
 * Centralized semantic status colors tuned for Light, Dark, and Pure Black AMOLED contrast.
 */
object StatusColors {
    @Composable
    fun success(): Color = if (ColorOsStyle.isDark()) Color(0xFF10B981) else Color(0xFF059669)

    @Composable
    fun paused(): Color = if (ColorOsStyle.isDark()) Color(0xFFF59E0B) else Color(0xFFD97706)

    @Composable
    fun danger(): Color = if (ColorOsStyle.isDark()) Color(0xFFEF4444) else Color(0xFFDC2626)

    @Composable
    fun successBg(): Color = success().copy(alpha = if (ColorOsStyle.isDark()) 0.16f else 0.12f)
}

@Composable
fun auroraCardColor(): Color {
    val pureBlack = LocalPureBlack.current
    val dark = ColorOsStyle.isDark()
    return when {
        pureBlack && dark -> Color(0xFF0A0A0F).copy(alpha = 0.80f)
        dark -> MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.78f)
        else -> MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.84f)
    }
}

@Composable
fun auroraBorder(): BorderStroke =
    ColorOsStyle.glassBorder(emphasized = false)
        ?: BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

/**
 * Shared lightweight Aurora ambient glow background tuned for Light, Dark & Pure Black AMOLED.
 * Uses drawWithCache so radial gradient shaders are allocated only on size/theme change.
 */
fun Modifier.auroraBackground(): Modifier = composed {
    val pureBlack = LocalPureBlack.current
    val liquidGlass = LocalColorOsMode.current
    val isDark = ColorOsStyle.isDark()
    val primaryColor = MaterialTheme.colorScheme.primary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary

    if (!liquidGlass) {
        this
    } else {
        drawWithCache {
            val a1 = if (pureBlack && isDark) 0.14f else if (isDark) 0.20f else 0.12f
            val a2 = if (pureBlack && isDark) 0.11f else if (isDark) 0.16f else 0.10f
            val a3 = if (pureBlack && isDark) 0.08f else if (isDark) 0.11f else 0.08f
            val c1 = Offset(size.width * 0.16f, size.height * 0.26f)
            val r1 = size.width * 0.72f
            val b1 = Brush.radialGradient(listOf(primaryColor.copy(alpha = a1), Color.Transparent), c1, r1)
            val c2 = Offset(size.width * 0.90f, size.height * 0.48f)
            val r2 = size.width * 0.68f
            val b2 = Brush.radialGradient(listOf(tertiaryColor.copy(alpha = a2), Color.Transparent), c2, r2)
            val c3 = Offset(size.width * 0.10f, size.height * 0.80f)
            val r3 = size.width * 0.62f
            val b3 = Brush.radialGradient(listOf(Color(0xFF00BFA6).copy(alpha = a3), Color.Transparent), c3, r3)
            onDrawBehind {
                drawCircle(brush = b1, radius = r1, center = c1)
                drawCircle(brush = b2, radius = r2, center = c2)
                drawCircle(brush = b3, radius = r3, center = c3)
            }
        }
    }
}

enum class BackupActivityStatus {
    COMPLETED,
    RUNNING,
    PAUSED,
    FAILED,
    QUEUED,
    CANCELLED
}

data class BackupActivityRowData(
    val id: String,
    val title: String,
    val subtitle: String,
    val status: BackupActivityStatus,
    val progressPct: Int = 0,
    val thumbnailModel: Any? = null,
    val statusLabel: String? = null,
    val rateLabel: String? = null,
    val onPauseResume: (() -> Unit)? = null,
    val onCancel: (() -> Unit)? = null,
    val onRetry: (() -> Unit)? = null,
    val onClick: () -> Unit = {}
)

@Immutable
data class BackupLiveStripData(
    val title: String,
    val subtitle: String,
    val progress: Float,
    val isPaused: Boolean,
    val accentColor: Color,
    val pauseResumeLabel: String,
    val cancelContentDescription: String = "Cancel",
    val showPercent: Boolean = true,
    val isIndeterminate: Boolean = false,
    val onPauseResume: (() -> Unit)? = null,
    val onCancel: () -> Unit
)

data class UnifiedCopyActivity(
    val liveStrips: List<BackupLiveStripData>,
    val recentRows: List<BackupActivityRowData>
)

private fun copyDirectionVerb(direction: CopyDirection): String = when (direction) {
    CopyDirection.TO_TELEDRIVE -> "Copying to TeleDrive"
    CopyDirection.TO_GPHOTOS -> "Uploading to G-photos"
    CopyDirection.TO_DEVICE -> "Downloading"
}

/**
 * Shared live copy/upload/download state aggregator used by BOTH TeleDrive Home and G-photos Home.
 * Exposes Pause/Resume/Cancel strips and Recent Activity rows inside the existing Hero card and
 * Backup & Activity sheet instead of popping up separate cards or screens.
 */
@Composable
fun rememberUnifiedCopyActivity(): UnifiedCopyActivity {
    val controllers = listOfNotNull(
        LocalGPhotosCopy.current,
        LocalGPhotosUpload.current?.status,
        LocalGPhotosDownload.current
    )
    val liveStrips = mutableListOf<BackupLiveStripData>()
    val recentRows = mutableListOf<BackupActivityRowData>()
    val primaryColor = MaterialTheme.colorScheme.primary
    val pausedColor = StatusColors.paused()

    controllers.forEachIndexed { cIdx, controller ->
        val uiState = controller.state.collectAsStateWithLifecycle().value
        val run = uiState.run
        if (run != null) {
            val isLive = run.active || run.paused || run.resumable
            if (isLive) {
                val accent = if (run.paused || run.resumable) pausedColor else primaryColor
                val verb = copyDirectionVerb(run.direction)
                val title = if (run.paused || run.resumable) {
                    "$verb paused"
                } else if (run.total > 1) {
                    "$verb · ${run.total}"
                } else {
                    verb
                }
                val sub = buildString {
                    run.currentName?.let { append(it) }
                    if (run.speed > 0L && !run.paused && !run.resumable) {
                        if (isNotEmpty()) append(" · ")
                        append(Formatters.speed(run.speed))
                    } else if (isEmpty()) {
                        append("${Formatters.bytes(run.doneBytes)} / ${Formatters.bytes(run.totalBytes)}")
                    }
                }
                liveStrips.add(
                    BackupLiveStripData(
                        title = title,
                        subtitle = sub,
                        progress = (run.percent / 100f).coerceIn(0f, 1f),
                        isPaused = run.paused || run.resumable,
                        accentColor = accent,
                        pauseResumeLabel = if (run.paused || run.resumable) "Resume" else "Pause",
                        cancelContentDescription = "Cancel",
                        onPauseResume = if (run.resumable) controller.onResume else controller.onPauseResume,
                        onCancel = controller.onCancel
                    )
                )
            }
            // Add items from this run (active, failed, completed, cancelled) into Recent Activity
            run.items.take(6).forEach { item ->
                val (status, label) = when (item.stage) {
                    CopyStage.COMPLETED -> BackupActivityStatus.COMPLETED to "Done"
                    CopyStage.SKIPPED -> BackupActivityStatus.COMPLETED to "Skipped"
                    CopyStage.DOWNLOADING -> BackupActivityStatus.RUNNING to "Downloading ${(item.downloadFraction * 100).toInt()}%"
                    CopyStage.UPLOADING -> BackupActivityStatus.RUNNING to "Uploading ${(item.uploadFraction * 100).toInt()}%"
                    CopyStage.PAUSED -> BackupActivityStatus.PAUSED to "Paused"
                    CopyStage.FAILED -> BackupActivityStatus.FAILED to "Failed"
                    CopyStage.CANCELLED -> BackupActivityStatus.CANCELLED to "Cancelled"
                    CopyStage.QUEUED -> BackupActivityStatus.QUEUED to "Queued"
                }
                val totalB = maxOf(item.downloadTotal, item.uploadTotal)
                recentRows.add(
                    BackupActivityRowData(
                        id = "copy_${cIdx}_${run.id}_${item.key}",
                        title = item.name,
                        subtitle = buildString {
                            append(copyDirectionVerb(run.direction))
                            if (totalB > 0L) append(" · ${Formatters.bytes(totalB)}")
                            append(" · $label")
                        },
                        status = status,
                        progressPct = (item.fraction * 100).toInt(),
                        onClick = {
                            if (item.isFailed) controller.onRetryFailed()
                        }
                    )
                )
            }
        }
        // Also surface finished copy history summaries
        uiState.history.take(3).forEachIndexed { hIdx, h ->
            recentRows.add(
                BackupActivityRowData(
                    id = "copy_hist_${cIdx}_${h.finishedAt}_$hIdx",
                    title = h.destination?.takeIf { it.isNotBlank() } ?: "Copy run",
                    subtitle = "${h.completed}/${h.total} done" + if (h.failed > 0) " · ${h.failed} failed" else "",
                    status = if (h.failed > 0) BackupActivityStatus.FAILED else BackupActivityStatus.COMPLETED
                )
            )
        }
    }

    return UnifiedCopyActivity(liveStrips = liveStrips, recentRows = recentRows)
}

/** Shared clean, minimal Hero card for an active/paused transfer, backup, scan, copy, or download run. */
@Composable
fun BackupLiveHeroCard(
    strip: BackupLiveStripData,
    onExpand: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val pct = (strip.progress * 100).toInt().coerceIn(0, 100)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 84.dp)
            .animateContentSize(spring(dampingRatio = 0.85f, stiffness = 460f))
            .colorOsSpringPress(0.985f)
            .clickable(role = Role.Button, onClick = onExpand),
        shape = RoundedCornerShape(24.dp),
        color = auroraCardColor(),
        border = BorderStroke(0.75.dp, strip.accentColor.copy(alpha = 0.26f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(strip.accentColor)
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strip.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (strip.subtitle.isNotBlank()) {
                        Spacer(Modifier.height(1.dp))
                        Text(
                            text = strip.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (strip.showPercent && !strip.isIndeterminate) {
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "$pct%",
                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Bold,
                        color = strip.accentColor
                    )
                }
                if (strip.onPauseResume != null) {
                    Spacer(Modifier.width(10.dp))
                    FilledTonalIconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            strip.onPauseResume.invoke()
                        },
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.72f),
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = if (strip.isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                            contentDescription = strip.pauseResumeLabel,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
                Spacer(Modifier.width(6.dp))
                FilledTonalIconButton(
                    onClick = strip.onCancel,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f),
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    ),
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = strip.cancelContentDescription,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            if (strip.isIndeterminate) {
                LiquidGlassProgressBar(
                    modifier = Modifier.fillMaxWidth(),
                    color = if (strip.isPaused) strip.accentColor else MaterialTheme.colorScheme.primary,
                    active = !strip.isPaused
                )
            } else {
                LiquidGlassProgressBar(
                    progress = { strip.progress.coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(),
                    color = if (strip.isPaused) strip.accentColor else MaterialTheme.colorScheme.primary,
                    active = !strip.isPaused
                )
            }
        }
    }
}

private data class QuickOptionAction(
    val label: String,
    val icon: ImageVector,
    val tint: Color,
    val enabled: Boolean,
    val onClick: () -> Unit
)

/**
 * Shared quick Backup & Activity bottom sheet reused identically by BOTH TeleDrive and G-photos.
 * Opens from the Home "All backed up" / progress card and shows:
 * - 2x2 quick actions (Scan/Sync, Media, Files, Folder)
 * - Live running/paused strips & running-only rows (never completed or queued)
 * - Event album / Backup settings link
 * - Activity Center entry that opens the full 3-tab ActivityCenterScreen
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupQuickOptionsSheet(
    subtitle: String,
    headerActionLabel: String? = null,
    onHeaderAction: (() -> Unit)? = null,
    primaryActionLabel: String,
    primaryActionIsSync: Boolean,
    primaryActionEnabled: Boolean,
    onPrimaryAction: () -> Unit,
    onPickMedia: () -> Unit,
    onPickFiles: () -> Unit,
    onAddFolder: () -> Unit,
    liveStrips: List<BackupLiveStripData>,
    runningItems: List<BackupActivityRowData>,
    secondaryLinkLabel: String? = null,
    onSecondaryLink: (() -> Unit)? = null,
    onOpenActivityCenter: () -> Unit,
    onDismiss: () -> Unit
) {
    // Strictly show only actively running or paused items — never completed, skipped, queued, or failed.
    val activeOnly = runningItems.filter {
        it.status == BackupActivityStatus.RUNNING || it.status == BackupActivityStatus.PAUSED
    }
    val activeCount = maxOf(liveStrips.size, activeOnly.size)
    var pendingCancelItem by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<BackupActivityRowData?>(null) }
    var pendingCancelStrip by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<BackupLiveStripData?>(null) }

    pendingCancelItem?.let { item ->
        ConfirmDialog(
            title = "Cancel item?",
            message = "Stop \"${item.title}\"? Other items will keep running.",
            confirmLabel = "Cancel item",
            destructive = true,
            onConfirm = {
                pendingCancelItem = null
                item.onCancel?.invoke()
            },
            onDismiss = { pendingCancelItem = null }
        )
    }

    pendingCancelStrip?.let { strip ->
        ConfirmDialog(
            title = "Cancel active task?",
            message = "Stop \"${strip.title}\"?",
            confirmLabel = "Cancel",
            destructive = true,
            onConfirm = {
                pendingCancelStrip = null
                strip.onCancel()
            },
            onDismiss = { pendingCancelStrip = null }
        )
    }

    GlassModalBottomSheet(onDismissRequest = onDismiss) {
        val scrollState = rememberScrollState()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 620.dp)
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Backup & Activity",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (headerActionLabel != null && onHeaderAction != null) {
                    Spacer(Modifier.width(8.dp))
                    FilledTonalButton(
                        onClick = onHeaderAction,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Text(headerActionLabel, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            // 2x2 tinted-outline Quick Actions grid
            val quickRows = listOf(
                listOf(
                    QuickOptionAction(
                        label = primaryActionLabel,
                        icon = if (primaryActionIsSync) Icons.Filled.CloudSync else Icons.Filled.CloudUpload,
                        tint = Color(0xFF00BFA6),
                        enabled = primaryActionEnabled,
                        onClick = onPrimaryAction
                    ),
                    QuickOptionAction(
                        label = "Pick media",
                        icon = Icons.Filled.AddPhotoAlternate,
                        tint = Color(0xFF2563EB),
                        enabled = true,
                        onClick = onPickMedia
                    )
                ),
                listOf(
                    QuickOptionAction(
                        label = "Pick files",
                        icon = Icons.Filled.AttachFile,
                        tint = Color(0xFF7C3AED),
                        enabled = true,
                        onClick = onPickFiles
                    ),
                    QuickOptionAction(
                        label = "Add folder",
                        icon = Icons.Filled.FolderCopy,
                        tint = Color(0xFFF59E0B),
                        enabled = true,
                        onClick = onAddFolder
                    )
                )
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                quickRows.forEach { rowActions ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowActions.forEach { action ->
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(68.dp)
                                    .colorOsSpringPress(0.95f)
                                    .clickable(enabled = action.enabled, role = Role.Button, onClick = action.onClick),
                                shape = RoundedCornerShape(18.dp),
                                color = auroraCardColor(),
                                border = BorderStroke(
                                    0.75.dp,
                                    action.tint.copy(alpha = if (action.enabled) 0.34f else 0.14f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(action.tint.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = action.icon,
                                            contentDescription = action.label,
                                            tint = if (action.enabled) action.tint else action.tint.copy(alpha = 0.4f),
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(9.dp))
                                    Text(
                                        text = action.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (action.enabled) {
                                            MaterialTheme.colorScheme.onSurface
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (secondaryLinkLabel != null && onSecondaryLink != null) {
                QuickSheetLinkRow(
                    label = secondaryLinkLabel,
                    icon = null,
                    badgeCount = 0,
                    onClick = onSecondaryLink
                )
            }

            QuickSheetLinkRow(
                label = "Activity Center",
                icon = Icons.Filled.History,
                badgeCount = activeCount,
                onClick = onOpenActivityCenter
            )

            // Live running progress strips ONLY
            liveStrips.forEach { strip ->
                BackupLiveHeroCard(
                    strip = strip.copy(onCancel = { pendingCancelStrip = strip }),
                    onExpand = onOpenActivityCenter
                )
            }

            // Running/paused file rows ONLY (never completed or queued) — reuses ActivityTransferCard
            if (activeOnly.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "RUNNING ACTIVITY",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        letterSpacing = 1.sp,
                        modifier = Modifier.padding(start = 2.dp, top = 2.dp)
                    )
                    activeOnly.take(6).forEach { item ->
                        ActivityTransferCard(
                            item = item.copy(onClick = onOpenActivityCenter),
                            onRequestCancel = { pendingCancelItem = item }
                        )
                    }
                }
            }
        }
    }
}

@Immutable
data class DockTileData(
    val label: String,
    val sub: String?,
    val icon: ImageVector,
    val tint: Color,
    val highlighted: Boolean = false,
    val onClick: () -> Unit
)

/**
 * Shared 3x3 LIBRARY dock reused identically by BOTH TeleDrive Home and G-photos Home.
 */
@Composable
fun AuroraLibraryDock(
    tiles: List<DockTileData>,
    modifier: Modifier = Modifier,
    title: String = "LIBRARY"
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            letterSpacing = 1.1.sp,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        tiles.chunked(3).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowItems.forEach { tile ->
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(74.dp)
                            .colorOsSpringPress(0.94f)
                            .clickable(role = Role.Button, onClick = tile.onClick),
                        shape = RoundedCornerShape(18.dp),
                        color = auroraCardColor(),
                        border = BorderStroke(
                            width = 0.75.dp,
                            color = tile.tint.copy(alpha = if (tile.highlighted) 0.50f else 0.30f)
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 6.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = tile.icon,
                                contentDescription = tile.label,
                                tint = tile.tint,
                                modifier = Modifier.size(21.dp)
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = tile.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            tile.sub?.let { sub ->
                                Text(
                                    text = sub,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    fontSize = 9.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickSheetLinkRow(
    label: String,
    icon: ImageVector?,
    badgeCount: Int,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .colorOsSpringPress(0.985f)
            .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = auroraCardColor(),
        border = auroraBorder()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(Modifier.width(10.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
            if (badgeCount > 0) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$badgeCount",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
                Spacer(Modifier.width(6.dp))
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
