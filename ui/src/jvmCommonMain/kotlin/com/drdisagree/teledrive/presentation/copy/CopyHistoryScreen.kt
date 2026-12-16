package com.drdisagree.teledrive.presentation.copy

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.drdisagree.teledrive.presentation.common.Formatters
import com.drdisagree.teledrive.presentation.components.ConfirmDialog
import com.drdisagree.teledrive.presentation.components.EmptyState
import com.drdisagree.teledrive.presentation.components.LiquidGlassProgressBar
import com.drdisagree.teledrive.presentation.components.glass.GlassScaffold
import com.drdisagree.teledrive.presentation.components.glass.GlassToolbarItem
import com.drdisagree.teledrive.presentation.components.glass.GlassToolbarTitle
import com.drdisagree.teledrive.presentation.components.liftedTopAppBarColors
import com.drdisagree.teledrive.presentation.components.rememberToolbarLift
import com.drdisagree.teledrive.presentation.navigation.LocalBottomBarInset
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.common_back
import com.drdisagree.teledrive.resources.common_cancel
import com.drdisagree.teledrive.resources.copy_btn_cancel
import com.drdisagree.teledrive.resources.copy_btn_cancel_both
import com.drdisagree.teledrive.resources.copy_btn_pause
import com.drdisagree.teledrive.resources.copy_btn_pause_both
import com.drdisagree.teledrive.resources.copy_btn_resume
import com.drdisagree.teledrive.resources.copy_btn_resume_both
import com.drdisagree.teledrive.resources.copy_confirm_cancel_action
import com.drdisagree.teledrive.resources.copy_confirm_cancel_all_message
import com.drdisagree.teledrive.resources.copy_confirm_cancel_all_title
import com.drdisagree.teledrive.resources.copy_confirm_cancel_downloads_message
import com.drdisagree.teledrive.resources.copy_confirm_cancel_downloads_title
import com.drdisagree.teledrive.resources.copy_confirm_cancel_item_message
import com.drdisagree.teledrive.resources.copy_confirm_cancel_item_title
import com.drdisagree.teledrive.resources.copy_confirm_cancel_uploads_message
import com.drdisagree.teledrive.resources.copy_confirm_cancel_uploads_title
import com.drdisagree.teledrive.resources.copy_details_failed
import com.drdisagree.teledrive.resources.copy_details_waiting
import com.drdisagree.teledrive.resources.copy_history_empty_desc
import com.drdisagree.teledrive.resources.copy_history_empty_title
import com.drdisagree.teledrive.resources.copy_history_screen_title
import com.drdisagree.teledrive.resources.copy_history_section_past
import com.drdisagree.teledrive.resources.copy_history_summary
import com.drdisagree.teledrive.resources.copy_item_cancelled
import com.drdisagree.teledrive.resources.copy_item_copied
import com.drdisagree.teledrive.resources.copy_item_downloading
import com.drdisagree.teledrive.resources.copy_item_paused
import com.drdisagree.teledrive.resources.copy_item_skipped
import com.drdisagree.teledrive.resources.copy_item_uploading
import com.drdisagree.teledrive.resources.copy_section_files
import com.drdisagree.teledrive.resources.copy_track_download
import com.drdisagree.teledrive.resources.copy_track_upload
import org.jetbrains.compose.resources.stringResource

private val SuccessGreen = Color(0xFF2E7D32)
private val WarningAmber = Color(0xFFF9A825)

private sealed interface CancelTarget {
    data object All : CancelTarget
    data object Downloads : CancelTarget
    data object Uploads : CancelTarget
    data class Item(val mediaKey: String) : CancelTarget
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CopyHistoryScreen(onBack: () -> Unit) {
    val controller = LocalCopyToTeleDrive.current ?: return
    val state by controller.state.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val lifted by rememberToolbarLift(listState)
    var confirm by remember { mutableStateOf<CancelTarget?>(null) }

    GlassScaffold(
        topBar = {
            TopAppBar(
                colors = liftedTopAppBarColors(lifted),
                title = {
                    GlassToolbarTitle { Text(stringResource(Res.string.copy_history_screen_title)) }
                },
                navigationIcon = {
                    GlassToolbarItem {
                        IconButton(onClick = onBack) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(Res.string.common_back)
                            )
                        }
                    }
                }
            )
        }
    ) { padding ->
        if (state.items.isEmpty() && state.history.isEmpty()) {
            EmptyState(
                icon = Icons.Outlined.ContentCopy,
                title = stringResource(Res.string.copy_history_empty_title),
                description = stringResource(Res.string.copy_history_empty_desc),
                modifier = Modifier.padding(padding)
            )
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = padding.calculateTopPadding() + 8.dp,
                    bottom = padding.calculateBottomPadding() + LocalBottomBarInset.current + 16.dp
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (state.items.isNotEmpty()) {
                    item(key = "tracks") {
                        TrackCards(
                            state = state,
                            controller = controller,
                            onRequestCancelDownloads = { confirm = CancelTarget.Downloads },
                            onRequestCancelUploads = { confirm = CancelTarget.Uploads },
                            onRequestCancelAll = { confirm = CancelTarget.All }
                        )
                    }
                    item(key = "files-header") {
                        Text(
                            text = stringResource(Res.string.copy_section_files),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 10.dp)
                        )
                    }
                    items(state.items, key = { it.mediaKey }) { item ->
                        CopyItemRow(
                            item = item,
                            controller = controller,
                            onRequestCancel = { confirm = CancelTarget.Item(item.mediaKey) }
                        )
                    }
                }
                if (state.history.isNotEmpty()) {
                    item(key = "history-header") {
                        Text(
                            text = stringResource(Res.string.copy_history_section_past),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 14.dp, bottom = 4.dp)
                        )
                    }
                    items(state.history, key = { it.finishedAt }) { entry -> HistoryRow(entry) }
                }
            }
        }
    }

    confirm?.let { target ->
        CancelConfirmDialog(
            target = target,
            onConfirm = {
                when (target) {
                    CancelTarget.All -> controller.onCancelAll()
                    CancelTarget.Downloads -> controller.onCancelDownloads()
                    CancelTarget.Uploads -> controller.onCancelUploads()
                    is CancelTarget.Item -> controller.onCancelItem(target.mediaKey)
                }
                confirm = null
            },
            onDismiss = { confirm = null }
        )
    }
}

@Composable
private fun TrackCards(
    state: GPhotosCopyState,
    controller: CopyToTeleDriveController,
    onRequestCancelDownloads: () -> Unit,
    onRequestCancelUploads: () -> Unit,
    onRequestCancelAll: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        TrackCard(
            title = stringResource(Res.string.copy_track_download),
            percent = state.downloadPercent,
            done = state.downloadDone,
            total = state.total,
            speed = state.downloadSpeed,
            paused = state.downloadPaused,
            showControls = state.active,
            onPauseToggle = controller.onToggleDownloadPause,
            onCancel = onRequestCancelDownloads
        )
        TrackCard(
            title = stringResource(Res.string.copy_track_upload),
            percent = state.uploadPercent,
            done = state.uploadDone,
            total = state.total,
            speed = state.uploadSpeed,
            paused = state.uploadPaused,
            showControls = state.active,
            onPauseToggle = controller.onToggleUploadPause,
            onCancel = onRequestCancelUploads
        )
        if (state.active) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ExpressivePill(
                    label = stringResource(
                        if (state.downloadPaused && state.uploadPaused) {
                            Res.string.copy_btn_resume_both
                        } else {
                            Res.string.copy_btn_pause_both
                        }
                    ),
                    icon = if (state.downloadPaused && state.uploadPaused) {
                        Icons.Rounded.PlayArrow
                    } else {
                        Icons.Rounded.Pause
                    },
                    modifier = Modifier.weight(1f),
                    onClick = controller.onToggleAllPause
                )
                ExpressivePill(
                    label = stringResource(Res.string.copy_btn_cancel_both),
                    icon = Icons.Rounded.Close,
                    destructive = true,
                    modifier = Modifier.weight(1f),
                    onClick = onRequestCancelAll
                )
            }
        }
    }
}

@Composable
private fun TrackCard(
    title: String,
    percent: Int,
    done: Int,
    total: Int,
    speed: Long,
    paused: Boolean,
    showControls: Boolean,
    onPauseToggle: () -> Unit,
    onCancel: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "$percent%",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                text = "$done/$total • ${Formatters.speed(speed)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LiquidGlassProgressBar(
                progress = { percent / 100f },
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                height = 6.dp,
                modifier = Modifier.fillMaxWidth()
            )
            if (showControls) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExpressivePill(
                        label = stringResource(
                            if (paused) Res.string.copy_btn_resume else Res.string.copy_btn_pause
                        ),
                        icon = if (paused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                        onClick = onPauseToggle
                    )
                    ExpressivePill(
                        label = stringResource(Res.string.copy_btn_cancel),
                        icon = Icons.Rounded.Close,
                        destructive = true,
                        onClick = onCancel
                    )
                }
            }
        }
    }
}

@Composable
private fun ExpressivePill(
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    destructive: Boolean = false,
    onClick: () -> Unit
) {
    FilledTonalButton(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(50),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        colors = if (destructive) {
            ButtonDefaults.filledTonalButtonColors(
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer
            )
        } else {
            ButtonDefaults.filledTonalButtonColors()
        }
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CopyItemRow(
    item: GPhotosCopyItem,
    controller: CopyToTeleDriveController,
    onRequestCancel: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    val itemPaused = item.downloadStage == GPhotosCopyStage.PAUSED ||
            item.uploadStage == GPhotosCopyStage.PAUSED

    Box {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .combinedClickable(
                    onClick = {},
                    onLongClick = { if (!item.isFinished) menuOpen = true }
                )
                .padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = itemStatusText(item),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (item.skipped) WarningAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            DirectionIcon(stage = item.downloadStage, isDownload = true)
            Spacer(Modifier.width(6.dp))
            DirectionIcon(stage = item.uploadStage, isDownload = false)
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(
                text = {
                    Text(
                        stringResource(
                            if (itemPaused) Res.string.copy_btn_resume else Res.string.copy_btn_pause
                        )
                    )
                },
                onClick = {
                    menuOpen = false
                    controller.onToggleItemPause(item.mediaKey)
                }
            )
            DropdownMenuItem(
                text = {
                    Text(
                        stringResource(Res.string.common_cancel),
                        color = MaterialTheme.colorScheme.error
                    )
                },
                onClick = {
                    menuOpen = false
                    onRequestCancel()
                }
            )
        }
    }
}

@Composable
private fun DirectionIcon(stage: GPhotosCopyStage, isDownload: Boolean) {
    val tint = when (stage) {
        GPhotosCopyStage.DONE -> SuccessGreen
        GPhotosCopyStage.SKIPPED -> WarningAmber
        GPhotosCopyStage.FAILED -> MaterialTheme.colorScheme.error
        GPhotosCopyStage.RUNNING -> MaterialTheme.colorScheme.primary
        GPhotosCopyStage.PAUSED -> MaterialTheme.colorScheme.tertiary
        GPhotosCopyStage.QUEUED,
        GPhotosCopyStage.CANCELLED -> MaterialTheme.colorScheme.outline
    }
    val icon = when {
        !isDownload && stage == GPhotosCopyStage.SKIPPED -> Icons.Rounded.SkipNext
        isDownload -> Icons.Rounded.Download
        else -> Icons.Rounded.Upload
    }
    Icon(
        imageVector = icon,
        contentDescription = null,
        tint = tint,
        modifier = Modifier.size(16.dp)
    )
}

@Composable
private fun CancelConfirmDialog(
    target: CancelTarget,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val title = when (target) {
        CancelTarget.All -> stringResource(Res.string.copy_confirm_cancel_all_title)
        CancelTarget.Downloads -> stringResource(Res.string.copy_confirm_cancel_downloads_title)
        CancelTarget.Uploads -> stringResource(Res.string.copy_confirm_cancel_uploads_title)
        is CancelTarget.Item -> stringResource(Res.string.copy_confirm_cancel_item_title)
    }
    val message = when (target) {
        CancelTarget.All -> stringResource(Res.string.copy_confirm_cancel_all_message)
        CancelTarget.Downloads -> stringResource(Res.string.copy_confirm_cancel_downloads_message)
        CancelTarget.Uploads -> stringResource(Res.string.copy_confirm_cancel_uploads_message)
        is CancelTarget.Item -> stringResource(Res.string.copy_confirm_cancel_item_message)
    }
    ConfirmDialog(
        title = title,
        message = message,
        confirmLabel = stringResource(Res.string.copy_confirm_cancel_action),
        destructive = true,
        onConfirm = onConfirm,
        onDismiss = onDismiss
    )
}

@Composable
private fun HistoryRow(entry: GPhotosCopyHistoryEntry) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(
                    Res.string.copy_history_summary,
                    entry.total,
                    entry.completed,
                    entry.skipped,
                    entry.failed
                ),
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = Formatters.dateTime(entry.finishedAt),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun itemStatusText(item: GPhotosCopyItem): String = when {
    item.skipped -> stringResource(Res.string.copy_item_skipped)
    item.downloadStage == GPhotosCopyStage.FAILED -> item.error
        ?: stringResource(Res.string.copy_details_failed)
    item.uploadStage == GPhotosCopyStage.FAILED -> item.error
        ?: stringResource(Res.string.copy_details_failed)
    item.downloadStage == GPhotosCopyStage.CANCELLED ||
            item.uploadStage == GPhotosCopyStage.CANCELLED ->
        stringResource(Res.string.copy_item_cancelled)
    item.uploadStage == GPhotosCopyStage.DONE -> stringResource(Res.string.copy_item_copied)
    item.downloadStage == GPhotosCopyStage.RUNNING ->
        stringResource(Res.string.copy_item_downloading, (item.downloadFraction * 100).toInt()) + "%"
    item.uploadStage == GPhotosCopyStage.RUNNING ||
            item.uploadStage == GPhotosCopyStage.PAUSED -> {
        val base = stringResource(
            Res.string.copy_item_uploading,
            (item.uploadFraction * 100).toInt()
        ) + "%"
        item.uploadStateLabel?.let { label ->
            "$base • ${label.lowercase().replace('_', ' ')}"
        } ?: base
    }
    item.downloadStage == GPhotosCopyStage.PAUSED ||
            item.uploadStage == GPhotosCopyStage.PAUSED ->
        stringResource(Res.string.copy_item_paused)
    else -> stringResource(Res.string.copy_details_waiting)
}
