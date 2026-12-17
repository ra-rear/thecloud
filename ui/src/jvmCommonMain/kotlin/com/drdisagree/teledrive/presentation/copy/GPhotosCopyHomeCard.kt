package com.drdisagree.teledrive.presentation.copy

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.drdisagree.teledrive.presentation.common.Formatters
import com.drdisagree.teledrive.presentation.components.ConfirmDialog
import com.drdisagree.teledrive.presentation.components.LiquidGlassProgressBar
import com.drdisagree.teledrive.presentation.components.glass.GlassAlertDialog

/**
 * Fixed copy status on the TeleDrive home tab: live progress while a G-photos copy runs, a resume
 * action after the app died mid-copy, and the summary of the last run once it finishes.
 *
 * Renders nothing until a copy run exists.
 */
@Composable
fun GPhotosCopyHomeCard(
    modifier: Modifier = Modifier,
    controller: GPhotosCopyController? = LocalGPhotosCopy.current
) {
    controller ?: return
    val state by controller.state.collectAsStateWithLifecycle()
    val run = state.run ?: return
    var detailsOpen by rememberSaveable { mutableStateOf(false) }
    var confirmCancel by remember { mutableStateOf(false) }

    if (confirmCancel) {
        ConfirmDialog(
            title = if (run.direction == CopyDirection.TO_GPHOTOS) "Cancel sending?" else "Cancel copy?",
            message = if (run.direction == CopyDirection.TO_GPHOTOS) {
                "Downloading, uploading and queued files of this send will be cancelled. Files already in G-photos stay there."
            } else {
                "Downloading, uploading and queued files of this copy will be cancelled. Files already copied stay in TeleDrive."
            },
            confirmLabel = "Cancel",
            destructive = true,
            onConfirm = {
                confirmCancel = false
                controller.onCancel()
            },
            onDismiss = { confirmCancel = false }
        )
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        shape = MaterialTheme.shapes.extraLarge
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button) { detailsOpen = true }
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(MaterialTheme.colorScheme.tertiaryContainer, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloudUpload,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp)
                ) {
                    Text(
                        text = cardTitle(run),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = cardSubtitle(run),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (run.active || run.paused) {
                    Text(
                        text = "${run.percent}%",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                } else {
                    IconButton(onClick = controller.onDismissRun, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Dismiss copy summary",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (run.active || run.paused || run.resumable) {
                LiquidGlassProgressBar(progress = { run.percent / 100f }, height = 5.dp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = countsLine(run),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (run.speed > 0L) {
                        Text(
                            text = Formatters.speed(run.speed),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                Text(
                    text = countsLine(run),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                when {
                    run.active -> TextButton(onClick = controller.onPauseResume) {
                        Icon(Icons.Rounded.Pause, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("  Pause")
                    }

                    run.paused -> TextButton(onClick = controller.onPauseResume) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("  Resume")
                    }

                    run.resumable -> TextButton(onClick = controller.onResume) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("  Resume")
                    }
                }
                if (run.active || run.paused || run.resumable) {
                    TextButton(onClick = { confirmCancel = true }) {
                        Text("Cancel", color = MaterialTheme.colorScheme.error)
                    }
                }
                if (!run.active && run.failed > 0) {
                    TextButton(onClick = controller.onRetryFailed) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("  Retry failed")
                    }
                }
            }
        }
    }

    if (detailsOpen) {
        CopyDetailsDialog(
            run = run,
            history = state.history,
            onCancelItem = controller.onCancelItem,
            onPauseResume = controller.onPauseResume,
            onResume = controller.onResume,
            onCancelAll = controller.onCancel,
            onRetryFailed = controller.onRetryFailed,
            onDismiss = { detailsOpen = false }
        )
    }
}

private fun cardTitle(run: CopyRunUi): String = if (run.direction == CopyDirection.TO_GPHOTOS) {
    when {
        run.active && run.paused -> "Sending paused"
        run.active -> "Sending to G-photos"
        run.failed > 0 -> "Send finished with errors"
        else -> "Send finished"
    }
} else {
    when {
        run.active && run.paused -> "Copy paused"
        run.active -> "Copying from G-photos"
        run.resumable -> "Copy paused"
        run.failed > 0 -> "Copy finished with errors"
        else -> "Copy finished"
    }
}

private fun cardSubtitle(run: CopyRunUi): String = if (run.direction == CopyDirection.TO_GPHOTOS) {
    when {
        run.active && run.paused -> run.destination ?: "G-photos"
        run.active -> run.currentName ?: run.destination ?: "G-photos"
        else -> buildString {
            append(run.destination ?: "G-photos")
            append(" · ")
            append(Formatters.bytes(run.totalBytes))
        }
    }
} else {
    when {
        run.active && run.paused -> run.destination ?: "TeleDrive"
        run.active -> run.currentName ?: run.destination ?: "TeleDrive"
        run.resumable -> "The app was closed - tap Resume to continue"
        else -> buildString {
            append(run.destination ?: "TeleDrive")
            append(" · ")
            append(Formatters.bytes(run.totalBytes))
        }
    }
}

private fun countsLine(run: CopyRunUi): String = buildString {
    append("${run.completed} done")
    if (run.skipped > 0) append(" · ${run.skipped} already there")
    if (run.failed > 0) append(" · ${run.failed} failed")
    append(" · ${run.finished}/${run.total}")
}

@Composable
private fun CopyDetailsDialog(
    run: CopyRunUi,
    history: List<CopyHistoryUi>,
    onCancelItem: (String) -> Unit,
    onPauseResume: () -> Unit,
    onResume: () -> Unit,
    onCancelAll: () -> Unit,
    onRetryFailed: () -> Unit,
    onDismiss: () -> Unit
) {
    var pendingCancelItem by remember { mutableStateOf<CopyItemUi?>(null) }
    var confirmCancelAll by remember { mutableStateOf(false) }

    pendingCancelItem?.let { item ->
        ConfirmDialog(
            title = "Cancel ${item.name}?",
            message = "Its download or upload will be cancelled and the temporary file removed.",
            confirmLabel = "Cancel item",
            destructive = true,
            onConfirm = {
                val key = item.key
                pendingCancelItem = null
                onCancelItem(key)
            },
            onDismiss = { pendingCancelItem = null }
        )
    }
    if (confirmCancelAll) {
        ConfirmDialog(
            title = if (run.direction == CopyDirection.TO_GPHOTOS) "Cancel sending?" else "Cancel copy?",
            message = if (run.direction == CopyDirection.TO_GPHOTOS) {
                "Downloading, uploading and queued files of this send will be cancelled. Files already in G-photos stay there."
            } else {
                "Downloading, uploading and queued files of this copy will be cancelled. Files already copied stay in TeleDrive."
            },
            confirmLabel = "Cancel",
            destructive = true,
            onConfirm = {
                confirmCancelAll = false
                onCancelAll()
            },
            onDismiss = { confirmCancelAll = false }
        )
    }

    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (run.direction == CopyDirection.TO_GPHOTOS) "Send to G-photos" else "Copy to TeleDrive")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Destination: ${run.destination ?: "TeleDrive"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                // Summary of the run.
                Text(
                    text = buildString {
                        append("${run.total} files")
                        if (run.folderCount > 0) append(" · ${run.folderCount} folders")
                        append(" · ${Formatters.bytes(run.totalBytes)}")
                    },
                    style = MaterialTheme.typography.labelLarge
                )
                Text(
                    text = "${run.completed} copied" +
                            " · ${run.skipped} skipped (already in TeleDrive)" +
                            " · ${run.failed} failed",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (run.active || run.paused) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "${run.finished}/${run.total} · ${run.percent}%",
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = Formatters.speed(run.speed),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    LiquidGlassProgressBar(progress = { run.percent / 100f })
                }
                if (run.resumable) {
                    Text(
                        text = "The copy was interrupted when the app closed. It is paused and can be resumed.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                LazyColumn(
                    modifier = Modifier.heightIn(max = 260.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    items(run.items, key = { it.key }) { item ->
                        CopyItemRow(
                            item = item,
                            canCancel = run.active || run.paused || run.resumable,
                            onCancel = { pendingCancelItem = item }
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
                } else if (run.paused || run.resumable) {
                    TextButton(onClick = onResume) { Text("Resume") }
                }
                if (run.active || run.paused || run.resumable) {
                    TextButton(onClick = { confirmCancelAll = true }) {
                        Text("Cancel", color = MaterialTheme.colorScheme.error)
                    }
                }
                if (!run.active && run.failed > 0) {
                    TextButton(onClick = onRetryFailed) { Text("Retry failed") }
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
                LiquidGlassProgressBar(progress = { item.fraction }, height = 3.dp)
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
