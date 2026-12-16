package com.drdisagree.teledrive.presentation.transfer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.presentation.common.Formatters
import com.drdisagree.teledrive.presentation.components.LiquidGlassProgressBar
import com.drdisagree.teledrive.presentation.components.glass.GlassAlertDialog
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.copy_details_cancel
import com.drdisagree.teledrive.resources.copy_details_close
import com.drdisagree.teledrive.resources.copy_details_done
import com.drdisagree.teledrive.resources.copy_details_failed
import com.drdisagree.teledrive.resources.copy_details_pause
import com.drdisagree.teledrive.resources.copy_details_progress
import com.drdisagree.teledrive.resources.copy_details_resume
import com.drdisagree.teledrive.resources.copy_details_skipped
import com.drdisagree.teledrive.resources.copy_details_title
import com.drdisagree.teledrive.resources.copy_details_waiting
import org.jetbrains.compose.resources.stringResource

@Composable
fun GPhotosTransferDetailsDialog(
    state: GPhotosCopyState,
    onTogglePause: () -> Unit,
    onCancel: () -> Unit,
    onDismiss: () -> Unit
) {
    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(stringResource(Res.string.copy_details_title))
                Text(
                    text = stringResource(
                        Res.string.copy_details_progress,
                        state.percent,
                        state.finished,
                        state.total,
                        state.left
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LiquidGlassProgressBar(
                    progress = { state.percent / 100f },
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                    height = 6.dp,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(
                    modifier = Modifier.heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    items(state.items, key = { it.mediaKey }) { item ->
                        CopyItemRow(item)
                    }
                }
            }
        },
        confirmButton = {
            if (state.active) {
                TextButton(onClick = onTogglePause) {
                    Text(
                        stringResource(
                            if (state.paused) {
                                Res.string.copy_details_resume
                            } else {
                                Res.string.copy_details_pause
                            }
                        )
                    )
                }
            } else {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(Res.string.copy_details_close))
                }
            }
        },
        dismissButton = {
            if (state.active) {
                TextButton(onClick = onCancel) {
                    Text(stringResource(Res.string.copy_details_cancel))
                }
            }
        }
    )
}

@Composable
private fun CopyItemRow(item: GPhotosCopyItem) {
    val (icon, tint) = when (item.phase) {
        GPhotosCopyPhase.QUEUED ->
            Icons.Outlined.Schedule to MaterialTheme.colorScheme.onSurfaceVariant

        GPhotosCopyPhase.DOWNLOADING ->
            Icons.Rounded.Download to MaterialTheme.colorScheme.primary

        GPhotosCopyPhase.UPLOADING ->
            Icons.Rounded.Upload to MaterialTheme.colorScheme.primary

        GPhotosCopyPhase.DONE ->
            Icons.Rounded.CheckCircle to MaterialTheme.colorScheme.primary

        GPhotosCopyPhase.SKIPPED ->
            Icons.Rounded.SkipNext to MaterialTheme.colorScheme.tertiary

        GPhotosCopyPhase.FAILED ->
            Icons.Rounded.Error to MaterialTheme.colorScheme.error
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(10.dp))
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
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (item.phase == GPhotosCopyPhase.DOWNLOADING ||
            item.phase == GPhotosCopyPhase.UPLOADING
        ) {
            Spacer(Modifier.width(8.dp))
            Text(
                text = "${(item.fraction * 100).toInt()}%",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun itemStatusText(item: GPhotosCopyItem): String = when (item.phase) {
    GPhotosCopyPhase.QUEUED -> stringResource(Res.string.copy_details_waiting)
    GPhotosCopyPhase.DOWNLOADING,
    GPhotosCopyPhase.UPLOADING -> Formatters.speed(item.speedBytesPerSecond)

    GPhotosCopyPhase.DONE -> stringResource(Res.string.copy_details_done)
    GPhotosCopyPhase.SKIPPED -> stringResource(Res.string.copy_details_skipped)
    GPhotosCopyPhase.FAILED ->
        item.error ?: stringResource(Res.string.copy_details_failed)
}
