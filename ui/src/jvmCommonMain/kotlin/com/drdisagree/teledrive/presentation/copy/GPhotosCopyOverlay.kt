package com.drdisagree.teledrive.presentation.copy

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.drdisagree.teledrive.presentation.common.Formatters
import com.drdisagree.teledrive.presentation.components.LiquidGlassProgressBar
import com.drdisagree.teledrive.presentation.components.glass.GlassAlertDialog

/**
 * Floating copy progress for G-photos -> TeleDrive: a compact pill while a run is active (or
 * just finished) and a details dialog with per-item progress, controls and history.
 *
 * Renders nothing until a copy run exists, so it can sit in the app tree permanently.
 */
@Composable
fun GPhotosCopyOverlay(modifier: Modifier = Modifier) {
    val controller = LocalGPhotosCopy.current ?: return
    val state by controller.state.collectAsStateWithLifecycle()
    val run = state.run ?: return
    var detailsOpen by rememberSaveable { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        CopyPill(
            run = run,
            onClick = { detailsOpen = true },
            onPauseResume = controller.onPauseResume,
            onDismiss = controller.onDismissRun,
            modifier = Modifier
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 96.dp)
        )
    }

    if (detailsOpen) {
        CopyDetailsDialog(
            run = run,
            history = state.history,
            onCancelItem = controller.onCancelItem,
            onPauseResume = controller.onPauseResume,
            onCancelAll = controller.onCancel,
            onDismiss = { detailsOpen = false }
        )
    }
}

@Composable
private fun CopyPill(
    run: CopyRunUi,
    onClick: () -> Unit,
    onPauseResume: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 6.dp,
        shadowElevation = 8.dp,
        modifier = modifier
            .width(320.dp)
            .clip(RoundedCornerShape(26.dp))
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloudUpload,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 10.dp)
                ) {
                    Text(
                        text = pillTitle(run),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = pillSubtitle(run),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (run.active) {
                    IconButton(onClick = onPauseResume, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = if (run.paused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                            contentDescription = if (run.paused) "Resume copy" else "Pause copy",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                } else {
                    IconButton(onClick = onDismiss, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Dismiss copy result",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            LiquidGlassProgressBar(
                progress = { run.percent / 100f },
                modifier = Modifier.padding(top = 6.dp),
                height = 4.dp
            )
        }
    }
}

private fun pillTitle(run: CopyRunUi): String = when {
    !run.active && run.failed > 0 -> "Copy finished with errors"
    !run.active -> "Copy finished"
    run.paused -> "Copy paused"
    else -> "Copying to TeleDrive · ${run.percent}%"
}

private fun pillSubtitle(run: CopyRunUi): String = when {
    !run.active -> buildString {
        append("${run.completed} copied")
        if (run.skipped > 0) append(", ${run.skipped} already there")
        if (run.failed > 0) append(", ${run.failed} failed")
    }

    else -> "${run.finished}/${run.total} done · ${run.currentName ?: "preparing…"}"
}

@Composable
private fun CopyDetailsDialog(
    run: CopyRunUi,
    history: List<CopyHistoryUi>,
    onCancelItem: (String) -> Unit,
    onPauseResume: () -> Unit,
    onCancelAll: () -> Unit,
    onDismiss: () -> Unit
) {
    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Copy to TeleDrive") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Destination: ${run.destination ?: "TeleDrive"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (run.active) {
                            "${run.finished}/${run.total} · ${run.percent}%"
                        } else {
                            "${run.completed} copied · ${run.skipped} skipped · ${run.failed} failed"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.weight(1f)
                    )
                    if (run.active) {
                        Text(
                            text = Formatters.speed(run.speed),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                LiquidGlassProgressBar(progress = { run.percent / 100f })

                LazyColumn(
                    modifier = Modifier.heightIn(max = 260.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    items(run.items, key = { it.key }) { item ->
                        CopyItemRow(
                            item = item,
                            canCancel = run.active,
                            onCancel = { onCancelItem(item.key) }
                        )
                    }
                }

                if (history.isNotEmpty()) {
                    Text(
                        text = "Recent copies",
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    history.take(MAX_HISTORY_SHOWN).forEach { entry ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = Formatters.dateTime(entry.finishedAt),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = buildString {
                                    append("${entry.completed}/${entry.total}")
                                    if (entry.skipped > 0) append(" · ${entry.skipped} skipped")
                                    if (entry.failed > 0) append(" · ${entry.failed} failed")
                                },
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
        dismissButton = {
            Row {
                if (run.active) {
                    TextButton(onClick = onPauseResume) {
                        Text(if (run.paused) "Resume" else "Pause")
                    }
                    TextButton(onClick = onCancelAll) {
                        Text("Cancel", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    )
}

@Composable
private fun CopyItemRow(
    item: CopyItemUi,
    canCancel: Boolean,
    onCancel: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)
    ) {
        Icon(
            imageVector = if (item.isVideo) Icons.Rounded.Movie else Icons.Rounded.Image,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.dp)
        ) {
            Text(
                text = item.name,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!item.stage.isTerminal) {
                LiquidGlassProgressBar(
                    progress = { item.fraction },
                    height = 3.dp
                )
            }
            Text(
                text = itemStatus(item),
                style = MaterialTheme.typography.labelSmall,
                color = when {
                    item.isFailed -> MaterialTheme.colorScheme.error
                    item.stage == CopyStage.COMPLETED || item.stage == CopyStage.SKIPPED ->
                        MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (canCancel && !item.isFinished) {
            IconButton(onClick = onCancel, modifier = Modifier.size(30.dp)) {
                Icon(
                    imageVector = Icons.Outlined.Cancel,
                    contentDescription = "Cancel ${item.name}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

private fun itemStatus(item: CopyItemUi): String = when {
    item.isFailed -> item.error ?: "Failed"
    item.stage == CopyStage.COMPLETED -> "Copied"
    item.stage == CopyStage.SKIPPED -> "Already in the folder"
    item.stage == CopyStage.CANCELLED -> "Cancelled"
    item.stage == CopyStage.PAUSED -> "Paused"
    item.stage == CopyStage.UPLOADING ->
        "Uploading · ${Formatters.percent(item.uploadFraction)}" +
                item.uploadState?.let { " ($it)" }.orEmpty()

    item.stage == CopyStage.DOWNLOADING ->
        "Downloading · ${Formatters.bytes(item.downloadedBytes)}" +
                if (item.downloadTotal > 0) " / ${Formatters.bytes(item.downloadTotal)}" else ""

    item.downloadedBytes > 0 && item.downloadedBytes >= item.downloadTotal ->
        "Downloaded, waiting to upload"

    else -> "Queued"
}

private const val MAX_HISTORY_SHOWN = 5
