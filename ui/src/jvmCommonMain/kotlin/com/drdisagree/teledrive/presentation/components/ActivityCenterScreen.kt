package com.drdisagree.teledrive.presentation.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.drdisagree.teledrive.presentation.common.Formatters
import com.drdisagree.teledrive.presentation.components.glass.GlassScaffold
import com.drdisagree.teledrive.presentation.components.glass.GlassToolbarItem
import com.drdisagree.teledrive.presentation.components.glass.GlassToolbarTitle
import com.drdisagree.teledrive.presentation.copy.BackupActivityTab
import com.drdisagree.teledrive.presentation.copy.CopyDirection
import com.drdisagree.teledrive.presentation.copy.CopyStage
import com.drdisagree.teledrive.presentation.copy.GPhotosCopyController
import com.drdisagree.teledrive.presentation.copy.LocalGPhotosCopy
import com.drdisagree.teledrive.presentation.copy.LocalGPhotosDownload
import com.drdisagree.teledrive.presentation.copy.LocalGPhotosUpload

data class ActivityTabContent(
    val liveStrips: List<BackupLiveStripData> = emptyList(),
    val recentItems: List<BackupActivityRowData> = emptyList(),
    val failedCount: Int = 0,
    val onRetryFailed: (() -> Unit)? = null,
    val hasClearable: Boolean = false,
    val onClear: (() -> Unit)? = null,
    val emptyMessage: String = "No recent activity"
) {
    val activeCount: Int get() = liveStrips.size
    val allPaused: Boolean get() = liveStrips.isNotEmpty() && liveStrips.all { it.isPaused }
}

data class IsolatedCopyTabSlices(
    val downloadStrips: List<BackupLiveStripData>,
    val downloadRows: List<BackupActivityRowData>,
    val downloadFailedCount: Int,
    val downloadHasClearable: Boolean,
    val onRetryDownloads: () -> Unit,
    val onClearDownloads: () -> Unit,
    val copyStrips: List<BackupLiveStripData>,
    val copyRows: List<BackupActivityRowData>,
    val copyFailedCount: Int,
    val copyHasClearable: Boolean,
    val onRetryCopies: () -> Unit,
    val onClearCopies: () -> Unit
)

/**
 * Strictly isolates G-photos device downloads from workspace-to-workspace copies so
 * Uploading, Downloading, and Copying never pollute or clear one another.
 */
@Composable
fun rememberIsolatedCopyTabSlices(): IsolatedCopyTabSlices {
    val toTeledrive = LocalGPhotosCopy.current
    val toGphotos = LocalGPhotosUpload.current?.status
    val toDevice = LocalGPhotosDownload.current

    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val pausedColor = Color(0xFFF59E0B)

    val dlControllers = listOfNotNull(toDevice)
    val copyControllers = listOfNotNull(toTeledrive, toGphotos)

    val dl = buildSlice(dlControllers, primary, tertiary, pausedColor)
    val cp = buildSlice(copyControllers, primary, tertiary, pausedColor)

    return IsolatedCopyTabSlices(
        downloadStrips = dl.strips,
        downloadRows = dl.rows,
        downloadFailedCount = dl.failedCount,
        downloadHasClearable = dl.hasClearable,
        onRetryDownloads = { dlControllers.forEach { it.onRetryFailed() } },
        onClearDownloads = { dlControllers.forEach { it.onClearHistory() } },
        copyStrips = cp.strips,
        copyRows = cp.rows,
        copyFailedCount = cp.failedCount,
        copyHasClearable = cp.hasClearable,
        onRetryCopies = { copyControllers.forEach { it.onRetryFailed() } },
        onClearCopies = { copyControllers.forEach { it.onClearHistory() } }
    )
}

@Composable
private fun buildSlice(
    controllers: List<GPhotosCopyController>,
    primary: Color,
    tertiary: Color,
    pausedColor: Color
): TupleSlice {
    val strips = mutableListOf<BackupLiveStripData>()
    val rows = mutableListOf<BackupActivityRowData>()
    var failedCount = 0
    var hasClearable = false

    controllers.forEachIndexed { idx, controller ->
        val uiState = controller.state.collectAsStateWithLifecycle().value
        val run = uiState.run
        if (run != null) {
            val isLive = run.active || run.paused || run.resumable
            if (isLive) {
                val isPaused = run.paused || run.resumable
                val accent = when {
                    isPaused -> pausedColor
                    run.direction == CopyDirection.TO_GPHOTOS -> tertiary
                    else -> primary
                }
                val verb = when (run.direction) {
                    CopyDirection.TO_TELEDRIVE -> "G-photos → TeleDrive"
                    CopyDirection.TO_GPHOTOS -> "TeleDrive → G-photos"
                    CopyDirection.TO_DEVICE -> "G-photos Download"
                }
                val title = if (isPaused) {
                    "$verb · Paused ${run.percent}%"
                } else {
                    "$verb · ${run.percent}%"
                }
                val sub = buildString {
                    append("${run.finished}/${run.total}")
                    run.currentName?.let { append(" · $it") }
                    if (run.speed > 0L && !isPaused) {
                        append(" · ${Formatters.speed(run.speed)}")
                    } else if (run.totalBytes > 0L) {
                        append(" · ${Formatters.bytes(run.doneBytes)} / ${Formatters.bytes(run.totalBytes)}")
                    }
                }
                strips.add(
                    BackupLiveStripData(
                        title = title,
                        subtitle = sub,
                        progress = (run.percent / 100f).coerceIn(0f, 1f),
                        isPaused = isPaused,
                        accentColor = accent,
                        pauseResumeLabel = if (isPaused) "Resume" else "Pause",
                        cancelContentDescription = "Cancel",
                        onPauseResume = if (run.resumable) controller.onResume else controller.onPauseResume,
                        onCancel = controller.onCancel
                    )
                )
            } else {
                hasClearable = true
            }
            failedCount += run.failed
            run.items.take(30).forEach { item ->
                val (status, label) = when (item.stage) {
                    CopyStage.COMPLETED -> BackupActivityStatus.COMPLETED to "Done"
                    CopyStage.SKIPPED -> BackupActivityStatus.COMPLETED to "Skipped"
                    CopyStage.DOWNLOADING -> BackupActivityStatus.RUNNING to "Downloading ${(item.downloadFraction * 100).toInt()}%"
                    CopyStage.UPLOADING -> BackupActivityStatus.RUNNING to "Uploading ${(item.uploadFraction * 100).toInt()}%"
                    CopyStage.PAUSED -> BackupActivityStatus.PAUSED to "Paused"
                    CopyStage.FAILED -> BackupActivityStatus.FAILED to (item.error?.take(36) ?: "Failed")
                    CopyStage.CANCELLED -> BackupActivityStatus.CANCELLED to "Cancelled"
                    CopyStage.QUEUED -> BackupActivityStatus.QUEUED to "Queued"
                }
                val dirLabel = when (run.direction) {
                    CopyDirection.TO_TELEDRIVE -> "G-photos → TeleDrive"
                    CopyDirection.TO_GPHOTOS -> "TeleDrive → G-photos"
                    CopyDirection.TO_DEVICE -> "Saved to device"
                }
                val totalB = maxOf(item.downloadTotal, item.uploadTotal)
                rows.add(
                    BackupActivityRowData(
                        id = "iso_${idx}_${run.id}_${item.key}",
                        title = item.name,
                        subtitle = buildString {
                            append(dirLabel)
                            if (totalB > 0L) append(" · ${Formatters.bytes(totalB)}")
                            append(" · $label")
                        },
                        status = status,
                        progressPct = (item.fraction * 100).toInt(),
                        onClick = {
                            when {
                                item.isFailed -> controller.onRetryFailed()
                                !item.isFinished -> controller.onCancelItem(item.key)
                                else -> controller.onDismissRun()
                            }
                        }
                    )
                )
            }
        }
        if (uiState.history.isNotEmpty()) {
            hasClearable = true
            uiState.history.take(10).forEachIndexed { hIdx, h ->
                rows.add(
                    BackupActivityRowData(
                        id = "iso_hist_${idx}_${h.finishedAt}_$hIdx",
                        title = h.destination?.takeIf { it.isNotBlank() } ?: "Completed batch",
                        subtitle = "${h.completed}/${h.total} done" + if (h.failed > 0) " · ${h.failed} failed" else "",
                        status = if (h.failed > 0) BackupActivityStatus.FAILED else BackupActivityStatus.COMPLETED
                    )
                )
            }
        }
    }
    return TupleSlice(strips, rows, failedCount, hasClearable)
}

private data class TupleSlice(
    val strips: List<BackupLiveStripData>,
    val rows: List<BackupActivityRowData>,
    val failedCount: Int,
    val hasClearable: Boolean
)

/**
 * Unified full-screen "Activity" window reused identically across BOTH TeleDrive and G-photos.
 * Three isolated tabs (Uploading, Downloading, Copying) with independent live progress cards,
 * Pause/Resume/Cancel controls, and per-tab Retry/Clear actions.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActivityCenterScreen(
    subtitle: String,
    initialTab: BackupActivityTab = BackupActivityTab.UPLOADING,
    headerActionLabel: String? = null,
    onHeaderAction: (() -> Unit)? = null,
    primaryActionLabel: String,
    primaryActionIsSync: Boolean,
    primaryActionEnabled: Boolean,
    onPrimaryAction: () -> Unit,
    onPickMedia: () -> Unit,
    onPickFiles: () -> Unit,
    onAddFolder: () -> Unit,
    uploading: ActivityTabContent,
    downloading: ActivityTabContent,
    copying: ActivityTabContent,
    secondaryLinkLabel: String? = null,
    onSecondaryLink: (() -> Unit)? = null,
    onBack: () -> Unit
) {
    var selectedTab by rememberSaveable { mutableStateOf(initialTab) }
    LaunchedEffect(initialTab) { selectedTab = initialTab }

    val scrollState = rememberScrollState()
    val lifted by rememberToolbarLift(scrollState)
    val tabs = BackupActivityTab.entries
    val contents = listOf(uploading, downloading, copying)

    GlassScaffold(
        backdropScrollActive = { scrollState.isScrollInProgress },
        topBar = {
            TopAppBar(
                colors = liftedTopAppBarColors(lifted),
                navigationIcon = {
                    GlassToolbarItem {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back"
                            )
                        }
                    }
                },
                title = {
                    GlassToolbarTitle {
                        Column {
                            Text(
                                text = "Activity",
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
                    }
                },
                actions = {
                    if (headerActionLabel != null && onHeaderAction != null) {
                        FilledTonalButton(
                            onClick = onHeaderAction,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .padding(end = 12.dp)
                                .height(34.dp)
                        ) {
                            Text(headerActionLabel, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(scrollState)
                .padding(top = padding.calculateTopPadding() + 6.dp)
                .padding(horizontal = 16.dp)
                .navigationBarsPadding()
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Compact 4-action strip (keeps focus squarely on live progress & activity)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CompactQuickAction(
                    label = if (primaryActionIsSync) "Sync" else "Scan",
                    icon = if (primaryActionIsSync) Icons.Filled.CloudSync else Icons.Filled.CloudUpload,
                    tint = Color(0xFF00BFA6),
                    enabled = primaryActionEnabled,
                    onClick = onPrimaryAction,
                    modifier = Modifier.weight(1f)
                )
                CompactQuickAction(
                    label = "Media",
                    icon = Icons.Filled.AddPhotoAlternate,
                    tint = Color(0xFF2563EB),
                    enabled = true,
                    onClick = onPickMedia,
                    modifier = Modifier.weight(1f)
                )
                CompactQuickAction(
                    label = "Files",
                    icon = Icons.Filled.AttachFile,
                    tint = Color(0xFF7C3AED),
                    enabled = true,
                    onClick = onPickFiles,
                    modifier = Modifier.weight(1f)
                )
                CompactQuickAction(
                    label = "Folder",
                    icon = Icons.Filled.FolderCopy,
                    tint = Color(0xFFF59E0B),
                    enabled = true,
                    onClick = onAddFolder,
                    modifier = Modifier.weight(1f)
                )
            }

            // Sliding 3-tab Liquid Glass pill switcher (Uploading | Downloading | Copying)
            ActivitySegmentedTabs(
                tabs = tabs,
                contents = contents,
                selectedIndex = tabs.indexOf(selectedTab),
                onSelect = { selectedTab = tabs[it] }
            )

            // Smooth horizontal tab transition with completely isolated state per tab
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    val forward = targetState.ordinal >= initialState.ordinal
                    (slideInHorizontally(spring(dampingRatio = 0.82f, stiffness = 460f)) { w ->
                        if (forward) w / 5 else -w / 5
                    } + fadeIn(tween(150))) togetherWith
                        (slideOutHorizontally(tween(130)) { w ->
                            if (forward) -w / 6 else w / 6
                        } + fadeOut(tween(120)))
                },
                label = "activityTabContent"
            ) { tab ->
                val tabContent = when (tab) {
                    BackupActivityTab.UPLOADING -> uploading
                    BackupActivityTab.DOWNLOADING -> downloading
                    BackupActivityTab.COPYING -> copying
                }
                val sectionTitle = when (tab) {
                    BackupActivityTab.UPLOADING -> "RECENT UPLOADS"
                    BackupActivityTab.DOWNLOADING -> "RECENT DOWNLOADS"
                    BackupActivityTab.COPYING -> "RECENT COPIES"
                }
                val emptyIcon = when (tab) {
                    BackupActivityTab.UPLOADING -> Icons.Filled.CloudUpload
                    BackupActivityTab.DOWNLOADING -> Icons.Filled.Download
                    BackupActivityTab.COPYING -> Icons.Filled.SwapHoriz
                }
                ActivityTabBody(
                    sectionTitle = sectionTitle,
                    emptyIcon = emptyIcon,
                    content = tabContent
                )
            }

            if (secondaryLinkLabel != null && onSecondaryLink != null) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .colorOsSpringPress(0.985f)
                        .clickable(role = Role.Button, onClick = onSecondaryLink),
                    shape = RoundedCornerShape(16.dp),
                    color = auroraCardColor(),
                    border = auroraBorder()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = secondaryLinkLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactQuickAction(
    label: String,
    icon: ImageVector,
    tint: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(66.dp)
            .colorOsSpringPress(0.94f)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = auroraCardColor(),
        border = BorderStroke(1.dp, tint.copy(alpha = if (enabled) 0.42f else 0.16f))
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (enabled) tint else tint.copy(alpha = 0.4f),
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ActivitySegmentedTabs(
    tabs: List<BackupActivityTab>,
    contents: List<ActivityTabContent>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val pausedColor = Color(0xFFF59E0B)
    val primary = MaterialTheme.colorScheme.primary

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.78f),
        border = auroraBorder()
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp)
        ) {
            val segWidth = maxWidth / tabs.size
            val offsetX by animateDpAsState(
                targetValue = segWidth * selectedIndex,
                animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
                label = "activityTabPill"
            )
            Box(
                modifier = Modifier
                    .offset(x = offsetX)
                    .width(segWidth)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer)
            )
            Row(modifier = Modifier.fillMaxSize()) {
                tabs.forEachIndexed { idx, tab ->
                    val content = contents[idx]
                    val selected = idx == selectedIndex
                    val count = content.activeCount
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .clickable(role = Role.Tab) {
                                if (!selected) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelect(idx)
                                }
                            },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (count > 0) {
                            Spacer(Modifier.width(5.dp))
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (content.allPaused) pausedColor else primary)
                                    .padding(horizontal = 5.dp, vertical = 1.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$count",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    lineHeight = 12.sp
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
private fun ActivityTabBody(
    sectionTitle: String,
    emptyIcon: ImageVector,
    content: ActivityTabContent
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Individual live progress cards — one per active/paused activity!
        content.liveStrips.forEach { strip ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = auroraCardColor(),
                border = BorderStroke(1.dp, strip.accentColor.copy(alpha = 0.48f))
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strip.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = strip.accentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = strip.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        FilledTonalButton(
                            onClick = strip.onPauseResume,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Text(strip.pauseResumeLabel, style = MaterialTheme.typography.labelMedium)
                        }
                        Spacer(Modifier.width(6.dp))
                        FilledTonalIconButton(
                            onClick = strip.onCancel,
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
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
                    LiquidGlassProgressBar(
                        progress = { strip.progress.coerceIn(0f, 1f) },
                        color = strip.accentColor,
                        height = 5.dp,
                        active = !strip.isPaused
                    )
                }
            }
        }

        // Section header with isolated Retry & Clear actions for THIS tab only
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = sectionTitle,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                letterSpacing = 1.sp
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                if (content.failedCount > 0 && content.onRetryFailed != null) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(role = Role.Button, onClick = content.onRetryFailed)
                    ) {
                        Text(
                            text = "Retry failed (${content.failedCount})",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                if (content.hasClearable && content.onClear != null) {
                    Text(
                        text = "Clear",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(role = Role.Button, onClick = content.onClear)
                            .padding(horizontal = 6.dp, vertical = 3.dp)
                    )
                }
            }
        }

        if (content.recentItems.isEmpty() && content.liveStrips.isEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = auroraCardColor(),
                border = auroraBorder()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 36.dp, horizontal = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = emptyIcon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.size(30.dp)
                    )
                    Text(
                        text = content.emptyMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else if (content.recentItems.isNotEmpty()) {
            var dismissedIds by remember(sectionTitle) { mutableStateOf(emptySet<String>()) }
            val visibleRecent = remember(content.recentItems, dismissedIds) {
                content.recentItems.filter { it.id !in dismissedIds }
            }
            val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
            if (visibleRecent.isNotEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = auroraCardColor(),
                border = auroraBorder()
            ) {
                Column {
                    visibleRecent.forEachIndexed { idx, item ->
                        val (statusIcon, statusTint) = when (item.status) {
                            BackupActivityStatus.COMPLETED -> Icons.Filled.CheckCircle to Color(0xFF10B981)
                            BackupActivityStatus.RUNNING -> emptyIcon to MaterialTheme.colorScheme.primary
                            BackupActivityStatus.PAUSED -> Icons.Filled.Pause to Color(0xFFF59E0B)
                            BackupActivityStatus.FAILED -> Icons.Outlined.ErrorOutline to MaterialTheme.colorScheme.error
                            BackupActivityStatus.QUEUED -> Icons.Filled.History to MaterialTheme.colorScheme.onSurfaceVariant
                            BackupActivityStatus.CANCELLED -> Icons.Filled.Close to MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        val canDismiss = item.status == BackupActivityStatus.COMPLETED ||
                            item.status == BackupActivityStatus.CANCELLED ||
                            item.status == BackupActivityStatus.FAILED
                        val dismissState = androidx.compose.material3.rememberSwipeToDismissBoxState()
                        LaunchedEffect(dismissState.currentValue) {
                            if (canDismiss && dismissState.currentValue != androidx.compose.material3.SwipeToDismissBoxValue.Settled) {
                                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                dismissedIds = dismissedIds + item.id
                            }
                        }
                        val rowBody: @Composable () -> Unit = {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(role = Role.Button, onClick = item.onClick)
                                .padding(horizontal = 13.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(statusTint.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = statusIcon,
                                    contentDescription = null,
                                    tint = statusTint,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(Modifier.width(11.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = item.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        }
                        if (canDismiss) {
                            androidx.compose.material3.SwipeToDismissBox(
                                state = dismissState,
                                enableDismissFromStartToEnd = false,
                                backgroundContent = {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f))
                                            .padding(horizontal = 18.dp),
                                        contentAlignment = Alignment.CenterEnd
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "Dismiss",
                                            tint = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                },
                                content = { rowBody() }
                            )
                        } else {
                            rowBody()
                        }
                        if (idx < visibleRecent.lastIndex) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f),
                                modifier = Modifier.padding(horizontal = 13.dp)
                            )
                        }
                    }
                }
            }
            }
        }
    }
}
