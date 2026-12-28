package com.drdisagree.teledrive.presentation.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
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
import com.drdisagree.teledrive.presentation.theme.ColorOsStyle
import com.drdisagree.teledrive.presentation.theme.LocalOverscrollStretch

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
    val pausedColor = StatusColors.paused()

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
            run.items.forEach { item ->
                val isDeviceDownload = run.direction == CopyDirection.TO_DEVICE
                val (status, label) = when (item.stage) {
                    CopyStage.COMPLETED -> BackupActivityStatus.COMPLETED to "Done"
                    CopyStage.SKIPPED -> BackupActivityStatus.COMPLETED to "Skipped"
                    CopyStage.DOWNLOADING -> BackupActivityStatus.RUNNING to if (isDeviceDownload) {
                        "Downloading ${(item.downloadFraction * 100).toInt()}%"
                    } else {
                        "Copying ${(item.fraction * 100).toInt()}%"
                    }
                    CopyStage.UPLOADING -> BackupActivityStatus.RUNNING to "Copying ${(item.fraction * 100).toInt()}%"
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
                val activeSpeed = maxOf(item.downloadSpeed, item.uploadSpeed)
                val pct = (item.fraction * 100).toInt().coerceIn(0, 100)
                rows.add(
                    BackupActivityRowData(
                        id = "iso_${idx}_${run.id}_${item.key}",
                        title = item.name,
                        subtitle = buildString {
                            append(dirLabel)
                            if (totalB > 0L) append(" · ${Formatters.bytes(totalB)}")
                            if (item.isFailed) item.error?.take(36)?.let { append(" · $it") }
                        },
                        status = status,
                        progressPct = pct,
                        statusLabel = if (status == BackupActivityStatus.RUNNING || status == BackupActivityStatus.PAUSED || status == BackupActivityStatus.QUEUED) "$pct%" else label,
                        rateLabel = if (status == BackupActivityStatus.RUNNING && activeSpeed > 0L) Formatters.speed(activeSpeed) else null,
                        onPauseResume = if (status == BackupActivityStatus.RUNNING || status == BackupActivityStatus.PAUSED || status == BackupActivityStatus.QUEUED) {
                            { controller.onPauseResumeItem(item.key) }
                        } else null,
                        onCancel = if (!item.isFinished) ({ controller.onCancelItem(item.key) }) else null,
                        onRetry = if (item.isFailed) controller.onRetryFailed else null,
                        onClick = {
                            if (item.isFailed) controller.onRetryFailed()
                        }
                    )
                )
            }
        }
        if (uiState.history.isNotEmpty()) {
            hasClearable = true
            uiState.history.forEachIndexed { hIdx, h ->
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
    uploading: ActivityTabContent,
    downloading: ActivityTabContent,
    copying: ActivityTabContent,
    onBack: () -> Unit
) {
    var selectedTab by rememberSaveable { mutableStateOf(initialTab) }
    var pendingCancelItem by remember { mutableStateOf<BackupActivityRowData?>(null) }
    var pendingCancelStrip by remember { mutableStateOf<BackupLiveStripData?>(null) }
    LaunchedEffect(initialTab) { selectedTab = initialTab }
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose {
            pendingCancelItem = null
            pendingCancelStrip = null
        }
    }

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

    val listState = rememberLazyListState()
    val lifted by rememberToolbarLift(listState)
    val tabs = BackupActivityTab.entries
    val contents = listOf(uploading, downloading, copying)

    val activeContent = when (selectedTab) {
        BackupActivityTab.UPLOADING -> uploading
        BackupActivityTab.DOWNLOADING -> downloading
        BackupActivityTab.COPYING -> copying
    }
    val emptyIcon = when (selectedTab) {
        BackupActivityTab.UPLOADING -> Icons.Filled.CloudUpload
        BackupActivityTab.DOWNLOADING -> Icons.Filled.Download
        BackupActivityTab.COPYING -> Icons.Filled.SwapHoriz
    }
    val visibleRecent = activeContent.recentItems
    val hasRunning = activeContent.liveStrips.isNotEmpty() ||
        activeContent.recentItems.any { it.status == BackupActivityStatus.RUNNING || it.status == BackupActivityStatus.QUEUED }

    GlassScaffold(
        backdropScrollActive = { listState.isScrollInProgress },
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
        // Keep top bar + segmented tabs pinned; crossfade tab body smoothly with zero jank
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(top = padding.calculateTopPadding() + 6.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 12.dp)
            ) {
                ActivitySegmentedTabs(
                    tabs = tabs,
                    contents = contents,
                    selectedIndex = tabs.indexOf(selectedTab),
                    onSelect = { selectedTab = tabs[it] }
                )
            }

            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    val forward = targetState.ordinal >= initialState.ordinal
                    (fadeIn(tween(150)) + slideInHorizontally(tween(160)) { w ->
                        if (forward) w / 16 else -w / 16
                    }) togetherWith (fadeOut(tween(110)) + slideOutHorizontally(tween(120)) { w ->
                        if (forward) -w / 20 else w / 20
                    })
                },
                label = "activityTabContent",
                modifier = Modifier.weight(1f)
            ) { tab ->
                val tabContent = when (tab) {
                    BackupActivityTab.UPLOADING -> uploading
                    BackupActivityTab.DOWNLOADING -> downloading
                    BackupActivityTab.COPYING -> copying
                }
                val tabEmptyIcon = when (tab) {
                    BackupActivityTab.UPLOADING -> Icons.Filled.CloudUpload
                    BackupActivityTab.DOWNLOADING -> Icons.Filled.Download
                    BackupActivityTab.COPYING -> Icons.Filled.SwapHoriz
                }
                val tabRecent = tabContent.recentItems
                val tabHasRunning = tabContent.liveStrips.isNotEmpty() ||
                    tabRecent.any { it.status == BackupActivityStatus.RUNNING || it.status == BackupActivityStatus.QUEUED }

                ProvideColorOsStretchOverscroll(enabled = LocalOverscrollStretch.current) {
                LazyColumn(
                    state = if (tab == selectedTab) listState else rememberLazyListState(),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 2.dp,
                        bottom = 28.dp + padding.calculateBottomPadding()
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Active live progress cards for THIS tab (matches clean minimal Home card)
                    itemsIndexed(
                        items = tabContent.liveStrips,
                        key = { idx, strip -> "live_${tab.name}_${idx}_${strip.title}" },
                        contentType = { _, _ -> "live_strip" }
                    ) { _, strip ->
                        BackupLiveHeroCard(
                            strip = strip.copy(onCancel = { pendingCancelStrip = strip }),
                            onExpand = {},
                            modifier = Modifier
                                .animateItem()
                                .colorOsSpringPress(pressedScale = 0.985f, pullStrength = 0.7f)
                                .padding(bottom = 2.dp)
                        )
                    }

                    val activeItems = tabRecent.filter {
                        it.status == BackupActivityStatus.RUNNING || it.status == BackupActivityStatus.QUEUED
                    }
                    val pausedItems = tabRecent.filter { it.status == BackupActivityStatus.PAUSED }
                    val failedItems = tabRecent.filter { it.status == BackupActivityStatus.FAILED }
                    val finishedItems = tabRecent.filter {
                        it.status == BackupActivityStatus.COMPLETED || it.status == BackupActivityStatus.CANCELLED
                    }

                    if (tabRecent.isEmpty() && tabContent.liveStrips.isEmpty()) {
                        item(key = "empty-${tab.name}", contentType = "empty") {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .colorOsSpringPress(pressedScale = 0.985f, pullStrength = 0.65f),
                                shape = RoundedCornerShape(24.dp),
                                color = auroraCardColor(),
                                border = auroraBorder()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 44.dp, horizontal = 24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.72f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = tabEmptyIcon,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                    Text(
                                        text = tabContent.emptyMessage,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        if (activeItems.isNotEmpty()) {
                            item(key = "hdr-active-${tab.name}", contentType = "header") {
                                ActivitySectionHeader(title = "ACTIVE (${activeItems.size})")
                            }
                            itemsIndexed(
                                items = activeItems,
                                key = { _, item -> "${tab.name}_act_${item.id}" },
                                contentType = { _, _ -> "activity_card" }
                            ) { _, item ->
                                ActivityTransferCard(
                                    item = item,
                                    modifier = Modifier
                                        .animateItem()
                                        .colorOsSpringPress(pressedScale = 0.985f, pullStrength = 0.65f),
                                    onRequestCancel = { pendingCancelItem = item }
                                )
                            }
                        }
                        if (pausedItems.isNotEmpty()) {
                            item(key = "hdr-paused-${tab.name}", contentType = "header") {
                                ActivitySectionHeader(title = "PAUSED (${pausedItems.size})")
                            }
                            itemsIndexed(
                                items = pausedItems,
                                key = { _, item -> "${tab.name}_pau_${item.id}" },
                                contentType = { _, _ -> "activity_card" }
                            ) { _, item ->
                                ActivityTransferCard(
                                    item = item,
                                    modifier = Modifier
                                        .animateItem()
                                        .colorOsSpringPress(pressedScale = 0.985f, pullStrength = 0.65f),
                                    onRequestCancel = { pendingCancelItem = item }
                                )
                            }
                        }
                        if (failedItems.isNotEmpty()) {
                            item(key = "hdr-failed-${tab.name}", contentType = "header") {
                                ActivitySectionHeader(
                                    title = "FAILED (${failedItems.size})",
                                    actionLabel = if (tabContent.onRetryFailed != null) "Retry failed (${failedItems.size})" else null,
                                    actionColor = MaterialTheme.colorScheme.error,
                                    onAction = tabContent.onRetryFailed
                                )
                            }
                            itemsIndexed(
                                items = failedItems,
                                key = { _, item -> "${tab.name}_fail_${item.id}" },
                                contentType = { _, _ -> "activity_card" }
                            ) { _, item ->
                                ActivityTransferCard(
                                    item = item,
                                    modifier = Modifier
                                        .animateItem()
                                        .colorOsSpringPress(pressedScale = 0.985f, pullStrength = 0.65f),
                                    onRequestCancel = { pendingCancelItem = item }
                                )
                            }
                        }
                        if (finishedItems.isNotEmpty()) {
                            item(key = "hdr-finished-${tab.name}", contentType = "header") {
                                ActivitySectionHeader(
                                    title = "FINISHED (${finishedItems.size})",
                                    actionLabel = if (!tabHasRunning && tabContent.hasClearable && tabContent.onClear != null) "Clear" else null,
                                    actionColor = MaterialTheme.colorScheme.primary,
                                    onAction = tabContent.onClear
                                )
                            }
                            itemsIndexed(
                                items = finishedItems,
                                key = { _, item -> "${tab.name}_fin_${item.id}" },
                                contentType = { _, _ -> "activity_card" }
                            ) { _, item ->
                                ActivityTransferCard(
                                    item = item,
                                    modifier = Modifier
                                        .animateItem()
                                        .colorOsSpringPress(pressedScale = 0.985f, pullStrength = 0.65f),
                                    onRequestCancel = { pendingCancelItem = item }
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

@Composable
private fun ActivitySectionHeader(
    title: String,
    actionLabel: String? = null,
    actionColor: Color = MaterialTheme.colorScheme.primary,
    onAction: (() -> Unit)? = null
) {
    val haptic = LocalHapticFeedback.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 2.dp, end = 2.dp, top = 6.dp, bottom = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            letterSpacing = 1.sp
        )
        if (actionLabel != null && onAction != null) {
            Surface(
                shape = RoundedCornerShape(50),
                color = actionColor.copy(alpha = 0.14f),
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(role = Role.Button) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onAction()
                    }
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = actionColor,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

/**
 * Shared Activity card styled identically to TeleDrive's TransfersScreen TransferRow:
 * thumbnail (or file-type icon), title/subtitle, clean Pause/Cancel (or Retry/Done),
 * and the app's minimal 3.dp LiquidGlassProgressBar with percentage + rate underneath.
 */
@Composable
fun ActivityTransferCard(
    item: BackupActivityRowData,
    modifier: Modifier = Modifier,
    onRequestCancel: (() -> Unit)? = null
) {
    val haptic = LocalHapticFeedback.current
    val isActive = item.status == BackupActivityStatus.RUNNING ||
        item.status == BackupActivityStatus.PAUSED ||
        item.status == BackupActivityStatus.QUEUED
    val isFailed = item.status == BackupActivityStatus.FAILED
    val isCompleted = item.status == BackupActivityStatus.COMPLETED
    var thumbFailed by remember(item.thumbnailModel) { mutableStateOf(false) }

    val successColor = StatusColors.success()
    val pausedColor = StatusColors.paused()
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = ColorOsStyle.cardContainerColor()
        ),
        border = ColorOsStyle.glassBorder(),
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(spring(dampingRatio = 0.85f, stiffness = 460f))
            .clip(MaterialTheme.shapes.large)
            .clickable(enabled = isFailed, role = Role.Button, onClick = item.onClick)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(MaterialTheme.shapes.medium)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                    contentAlignment = Alignment.Center
                ) {
                    if (item.thumbnailModel != null && !thumbFailed) {
                        AsyncImage(
                            model = item.thumbnailModel,
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                            onError = { thumbFailed = true }
                        )
                    } else {
                        Icon(
                            imageVector = iconFor(item.title),
                            contentDescription = null,
                            modifier = Modifier.size(22.dp),
                            tint = when {
                                isFailed -> MaterialTheme.colorScheme.error
                                isCompleted -> successColor
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = item.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isFailed) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                when {
                    item.status == BackupActivityStatus.RUNNING && item.onPauseResume != null -> {
                        IconButton(onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            item.onPauseResume.invoke()
                        }) {
                            Icon(Icons.Filled.Pause, contentDescription = "Pause")
                        }
                    }
                    item.status == BackupActivityStatus.PAUSED && item.onPauseResume != null -> {
                        IconButton(onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            item.onPauseResume.invoke()
                        }) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = "Resume")
                        }
                    }
                    isFailed && item.onRetry != null -> {
                        IconButton(onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            item.onRetry.invoke()
                        }) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Retry",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                    isCompleted -> {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = "Done",
                            tint = successColor,
                            modifier = Modifier
                                .padding(horizontal = 8.dp)
                                .size(20.dp)
                        )
                    }
                    isFailed -> {
                        Icon(
                            imageVector = Icons.Outlined.ErrorOutline,
                            contentDescription = "Failed",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier
                                .padding(horizontal = 8.dp)
                                .size(20.dp)
                        )
                    }
                }
                if (isActive && item.onCancel != null) {
                    IconButton(onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onRequestCancel?.invoke() ?: item.onCancel.invoke()
                    }) {
                        Icon(
                            imageVector = Icons.Filled.Cancel,
                            contentDescription = "Cancel"
                        )
                    }
                }
            }
            AnimatedVisibility(visible = isActive) {
                Column {
                    Spacer(Modifier.height(10.dp))
                    LiquidGlassProgressBar(
                        progress = { (item.progressPct / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth(),
                        color = if (item.status == BackupActivityStatus.PAUSED) pausedColor else MaterialTheme.colorScheme.primary,
                        active = item.status == BackupActivityStatus.RUNNING
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = item.statusLabel ?: "${item.progressPct.coerceIn(0, 100)}%",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = if (item.status == BackupActivityStatus.PAUSED) {
                                pausedColor
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (!item.rateLabel.isNullOrBlank()) {
                            Text(
                                text = item.rateLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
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
    val pausedColor = StatusColors.paused()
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
