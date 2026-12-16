package com.drdisagree.teledrive.presentation.copy

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.drdisagree.teledrive.presentation.common.Formatters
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
import com.drdisagree.teledrive.resources.copy_details_cancel
import com.drdisagree.teledrive.resources.copy_details_done
import com.drdisagree.teledrive.resources.copy_details_failed
import com.drdisagree.teledrive.resources.copy_details_pause
import com.drdisagree.teledrive.resources.copy_details_progress
import com.drdisagree.teledrive.resources.copy_details_resume
import com.drdisagree.teledrive.resources.copy_details_skipped
import com.drdisagree.teledrive.resources.copy_details_waiting
import com.drdisagree.teledrive.resources.copy_history_empty_desc
import com.drdisagree.teledrive.resources.copy_history_empty_title
import com.drdisagree.teledrive.resources.copy_history_screen_title
import com.drdisagree.teledrive.resources.copy_history_section_past
import com.drdisagree.teledrive.resources.copy_history_summary
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CopyHistoryScreen(onBack: () -> Unit) {
    val controller = LocalCopyToTeleDrive.current ?: return
    val state by controller.state.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val lifted by rememberToolbarLift(listState)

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
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (state.items.isNotEmpty()) {
                    item(key = "active") { ActiveCard(state, controller) }
                    items(state.items, key = { it.mediaKey }) { item -> CopyItemRow(item) }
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
}

@Composable
private fun ActiveCard(state: GPhotosCopyState, controller: CopyToTeleDriveController) {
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
                    text = stringResource(
                        Res.string.copy_details_progress,
                        state.percent,
                        state.finished,
                        state.total,
                        state.left
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f)
                )
                if (state.active) {
                    TextButton(onClick = controller.onTogglePause) {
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
                    TextButton(
                        onClick = controller.onCancel,
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Text(stringResource(Res.string.copy_details_cancel))
                    }
                }
            }
            LiquidGlassProgressBar(
                progress = { state.percent / 100f },
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                height = 8.dp,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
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
            .padding(horizontal = 4.dp, vertical = 4.dp),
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
