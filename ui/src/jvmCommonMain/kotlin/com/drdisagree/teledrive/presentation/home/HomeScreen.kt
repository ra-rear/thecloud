package com.drdisagree.teledrive.presentation.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoAlbum
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.drdisagree.teledrive.core.telegram.TelegramConnectionState
import com.drdisagree.teledrive.domain.model.BackupSession
import com.drdisagree.teledrive.domain.model.BackupSessionStatus
import com.drdisagree.teledrive.domain.model.FileCategory
import com.drdisagree.teledrive.domain.model.StorageSlice
import com.drdisagree.teledrive.domain.model.TransferState
import com.drdisagree.teledrive.domain.model.TransferTask
import com.drdisagree.teledrive.presentation.collection.CollectionType
import com.drdisagree.teledrive.presentation.common.AgeBucket
import com.drdisagree.teledrive.presentation.common.CollectSnackbarMessages
import com.drdisagree.teledrive.presentation.common.Formatters
import com.drdisagree.teledrive.presentation.common.add
import com.drdisagree.teledrive.presentation.components.BottomBarSnackbarHost
import com.drdisagree.teledrive.presentation.components.ConfirmDialog
import com.drdisagree.teledrive.presentation.components.ConnectionDot
import com.drdisagree.teledrive.presentation.components.ConnectionIndicator
import com.drdisagree.teledrive.presentation.components.DriveAvatarSwitcher
import com.drdisagree.teledrive.presentation.components.LiquidGlassProgressBar
import com.drdisagree.teledrive.presentation.components.PermissionWarningCard
import com.drdisagree.teledrive.presentation.components.VerticalScrollbar
import com.drdisagree.teledrive.presentation.components.auroraBackground
import com.drdisagree.teledrive.presentation.components.auroraBorder
import com.drdisagree.teledrive.presentation.components.auroraCardColor
import com.drdisagree.teledrive.presentation.components.chartColor
import com.drdisagree.teledrive.presentation.components.colorOsSpringPress
import com.drdisagree.teledrive.presentation.components.glass.GlassModalBottomSheet
import com.drdisagree.teledrive.presentation.components.glass.GlassScaffold
import com.drdisagree.teledrive.presentation.components.glassAwareTopAppBarColors
import com.drdisagree.teledrive.presentation.components.iconFor
import com.drdisagree.teledrive.presentation.components.label
import com.drdisagree.teledrive.presentation.copy.CopyDirection
import com.drdisagree.teledrive.presentation.copy.GPhotosCopyHomeCard
import com.drdisagree.teledrive.presentation.copy.LocalGPhotosDownload
import com.drdisagree.teledrive.presentation.copy.LocalGPhotosUpload
import com.drdisagree.teledrive.presentation.navigation.LocalBottomBarInset
import com.drdisagree.teledrive.presentation.platform.LocalFolderPicker
import com.drdisagree.teledrive.presentation.platform.LocalImagePicker
import com.drdisagree.teledrive.presentation.platform.LocalMultiFilePicker
import com.drdisagree.teledrive.presentation.platform.LocalPermissionRequester
import com.drdisagree.teledrive.presentation.platform.LocalPlatformCapabilities
import com.drdisagree.teledrive.presentation.platform.PickResult
import com.drdisagree.teledrive.presentation.preview.PreviewSequence
import com.drdisagree.teledrive.presentation.theme.ColorOsStyle
import com.drdisagree.teledrive.presentation.theme.LocalColorOsMode
import com.drdisagree.teledrive.presentation.theme.LocalFlowCustomization
import com.drdisagree.teledrive.presentation.theme.LocalPureBlack
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.app_name
import com.drdisagree.teledrive.resources.backup_age_days
import com.drdisagree.teledrive.resources.backup_age_hours
import com.drdisagree.teledrive.resources.backup_age_minutes
import com.drdisagree.teledrive.resources.common_cancel
import com.drdisagree.teledrive.resources.common_pause
import com.drdisagree.teledrive.resources.common_resume
import com.drdisagree.teledrive.resources.file_count
import com.drdisagree.teledrive.resources.home_backup_all_in_telegram
import com.drdisagree.teledrive.resources.home_backup_at
import com.drdisagree.teledrive.resources.home_backup_auto_off
import com.drdisagree.teledrive.resources.home_backup_just_now
import com.drdisagree.teledrive.resources.home_backup_never
import com.drdisagree.teledrive.resources.home_cancel_backup_action
import com.drdisagree.teledrive.resources.home_cancel_backup_title
import com.drdisagree.teledrive.resources.home_open_drives
import com.drdisagree.teledrive.resources.home_saving_changes
import com.drdisagree.teledrive.resources.home_saving_changes_left
import com.drdisagree.teledrive.resources.home_saving_folder_changes
import com.drdisagree.teledrive.resources.home_scan_now
import com.drdisagree.teledrive.resources.home_scanning
import com.drdisagree.teledrive.resources.home_status_connected
import com.drdisagree.teledrive.resources.home_status_connecting
import com.drdisagree.teledrive.resources.home_status_offline
import com.drdisagree.teledrive.resources.home_status_syncing
import com.drdisagree.teledrive.resources.home_sync_now
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HomeScreen(
    onOpenFile: (String, PreviewSequence) -> Unit,
    onOpenFolder: (String) -> Unit,
    onOpenTransfers: () -> Unit,
    onOpenTrash: () -> Unit,
    onOpenChannels: () -> Unit,
    onOpenCollection: (CollectionType) -> Unit,
    onOpenAllFiles: () -> Unit,
    onOpenCategory: (FileCategory) -> Unit,
    onOpenBackupSettings: () -> Unit,
    onOpenCopyStatus: (CopyDirection) -> Unit,
    onOpenAlbums: () -> Unit = {},
    viewModel: HomeViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val sections by viewModel.sections.collectAsStateWithLifecycle()
    val activeTransfers by viewModel.activeTransfers.collectAsStateWithLifecycle()
    val pausedTransfers by viewModel.pausedTransfers.collectAsStateWithLifecycle()
    val recentTransfers by viewModel.recentTransfers.collectAsStateWithLifecycle()
    var lastConnectionStatus by remember { mutableStateOf<ConnectionStatus?>(null) }
    val scanning by viewModel.scanning.collectAsStateWithLifecycle()
    val pendingSync by viewModel.pendingSync.collectAsStateWithLifecycle()
    var shownSync by remember { mutableStateOf(pendingSync) }
    if (pendingSync.visible) shownSync = pendingSync
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val lifecycleOwner = LocalLifecycleOwner.current
    val permissionRequester = LocalPermissionRequester.current
    val capabilities = LocalPlatformCapabilities.current
    val multiFilePicker = LocalMultiFilePicker.current
    val imagePicker = LocalImagePicker.current
    val folderPicker = LocalFolderPicker.current

    var showAllCategoriesSheet by remember { mutableStateOf(false) }
    var showBackupActionsSheet by remember { mutableStateOf(false) }
    var confirmCancelBackup by remember { mutableStateOf<String?>(null) }
    var confirmCancelTransfers by remember { mutableStateOf(false) }

    confirmCancelBackup?.let { sessionId ->
        ConfirmDialog(
            title = stringResource(Res.string.home_cancel_backup_title),
            message = "Queued backup uploads will be discarded. Files already uploaded stay safe.",
            confirmLabel = stringResource(Res.string.home_cancel_backup_action),
            destructive = true,
            onConfirm = {
                confirmCancelBackup = null
                viewModel.cancelBackup(sessionId)
            },
            onDismiss = { confirmCancelBackup = null }
        )
    }

    if (confirmCancelTransfers) {
        ConfirmDialog(
            title = "Cancel active transfers?",
            message = "All running and paused transfers will be stopped and cancelled.",
            confirmLabel = "Cancel transfers",
            destructive = true,
            onConfirm = {
                confirmCancelTransfers = false
                viewModel.cancelAllTransfers()
            },
            onDismiss = { confirmCancelTransfers = false }
        )
    }

    if (showAllCategoriesSheet) {
        AllCategoriesBottomSheet(
            slices = state.storage,
            totalFiles = state.totalFiles,
            totalBytes = state.storage.sumOf { it.totalBytes },
            onSelectCategory = { cat ->
                showAllCategoriesSheet = false
                onOpenCategory(cat)
            },
            onDismiss = { showAllCategoriesSheet = false }
        )
    }

    if (showBackupActionsSheet) {
        TeleDriveBackupActionsSheet(
            activeTransfers = activeTransfers,
            pausedTransfers = pausedTransfers,
            recentTransfers = recentTransfers,
            activeBackup = state.activeBackup,
            scanning = scanning,
            pendingSyncVisible = pendingSync.visible,
            supportsAutoBackup = capabilities.supportsAutoBackup,
            onSyncOrScan = {
                if (pendingSync.visible) viewModel.syncNow() else viewModel.scanNow()
            },
            onPickMedia = {
                showBackupActionsSheet = false
                imagePicker.pick { result ->
                    if (result is PickResult.Picked) viewModel.importAndUpload(listOf(result.path))
                }
            },
            onPickFiles = {
                showBackupActionsSheet = false
                multiFilePicker.pick { refs ->
                    if (refs.isNotEmpty()) viewModel.importAndUpload(refs)
                }
            },
            onAddFolder = {
                showBackupActionsSheet = false
                folderPicker.pick { result ->
                    if (result is PickResult.Picked) viewModel.importAndUpload(listOf(result.path))
                }
            },
            onPauseTransfers = viewModel::pauseAllTransfers,
            onResumeTransfers = viewModel::resumeAllTransfers,
            onCancelTransfers = { confirmCancelTransfers = true },
            onPauseBackup = viewModel::pauseBackup,
            onResumeBackup = viewModel::resumeBackup,
            onCancelBackup = { confirmCancelBackup = it },
            onOpenTransfers = {
                showBackupActionsSheet = false
                onOpenTransfers()
            },
            onOpenBackupSettings = {
                showBackupActionsSheet = false
                onOpenBackupSettings()
            },
            onDismiss = { showBackupActionsSheet = false }
        )
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) viewModel.refreshPermissions()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val status = rememberConnectionStatus(
        offline = state.offline,
        connection = state.connection,
        known = !state.loading,
        claimFirstConnect = viewModel::claimFirstConnect
    )
    CollectSnackbarMessages(viewModel.messages, snackbarHostState)

    val listState = rememberLazyListState()

    GlassScaffold(
        backdropScrollActive = { listState.isScrollInProgress },
        modifier = Modifier
            .nestedScroll(scrollBehavior.nestedScrollConnection)
            .auroraBackground(),
        snackbarHost = { BottomBarSnackbarHost(snackbarHostState) },
        topBar = {
            LargeFlexibleTopAppBar(
                title = {
                    val customName = LocalFlowCustomization.current.customAppName.trim()
                    Text(customName.ifEmpty { stringResource(Res.string.app_name) })
                },
                subtitle = {
                    AnimatedVisibility(
                        visible = status != null,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        val shown = status ?: lastConnectionStatus
                        if (shown != null) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                ConnectionDot(status = shown.indicator)
                                Spacer(Modifier.width(5.dp))
                                Text(stringResource(shown.labelRes))
                            }
                        }
                    }
                    lastConnectionStatus = status ?: lastConnectionStatus
                },
                actions = {
                    state.activeChannel?.let { channel ->
                        val driveCount by viewModel.driveCount.collectAsStateWithLifecycle()
                        IconButton(
                            onClick = onOpenChannels,
                            modifier = Modifier.padding(end = 8.dp)
                        ) {
                            DriveAvatarSwitcher(
                                channel = channel,
                                canCycle = driveCount > 1,
                                onCycle = viewModel::cycleDrive,
                                size = AVATAR_SIZE,
                                contentDescription = stringResource(Res.string.home_open_drives)
                            )
                        }
                    }
                },
                colors = glassAwareTopAppBarColors(),
                scrollBehavior = scrollBehavior
            )
        }
    ) { padding ->
        if (state.loading) {
            HomeSkeleton(
                sections = sections,
                showBackupCard = capabilities.supportsAutoBackup,
                contentPadding = padding.add(
                    horizontal = 16.dp,
                    top = 8.dp,
                    bottom = 24.dp + LocalBottomBarInset.current
                )
            )
            return@GlassScaffold
        }

        Box {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = padding.add(
                    horizontal = 16.dp,
                    top = 6.dp,
                    bottom = 26.dp + LocalBottomBarInset.current
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (state.missingPermissions.isNotEmpty()) {
                    item(key = "permissions") {
                        PermissionWarningCard(
                            missing = state.missingPermissions,
                            onGrant = {
                                permissionRequester.request(state.missingPermissions) {
                                    viewModel.refreshPermissions()
                                }
                            }
                        )
                    }
                }

                // ① Hero Action Card: Running/Paused Transfer (Pause/Cancel) OR Idle (Scan Now)
                item(key = "hero-action") {
                    Box(modifier = Modifier.animateContentSize(spring(dampingRatio = 0.80f, stiffness = 440f))) {
                        HomeHeroActionCard(
                        activeTransfers = activeTransfers,
                        pausedTransfers = pausedTransfers,
                        activeBackup = state.activeBackup,
                        failedTransferCount = state.failedTransferCount,
                        autoBackupEnabled = state.autoBackupEnabled,
                        lastBackupAt = state.lastBackupAt,
                        totalFiles = state.totalFiles,
                        backedUpCount = state.backedUpCount,
                        scanning = scanning,
                        supportsAutoBackup = capabilities.supportsAutoBackup,
                        onOpenTransfers = onOpenTransfers,
                        onScanNow = viewModel::scanNow,
                        onPauseTransfers = viewModel::pauseAllTransfers,
                        onResumeTransfers = viewModel::resumeAllTransfers,
                        onCancelTransfers = { confirmCancelTransfers = true },
                        onRetryFailed = viewModel::retryFailedTransfers,
                        onPauseBackup = viewModel::pauseBackup,
                        onResumeBackup = viewModel::resumeBackup,
                        onCancelBackup = { confirmCancelBackup = it },
                        onExpand = { showBackupActionsSheet = true }
                        )
                    }
                }

                item(key = "copy-status") {
                    GPhotosCopyHomeCard(onOpen = onOpenCopyStatus)
                }
                item(key = "upload-status") {
                    GPhotosCopyHomeCard(
                        onOpen = onOpenCopyStatus,
                        controller = LocalGPhotosUpload.current?.status
                    )
                }
                item(key = "download-status") {
                    GPhotosCopyHomeCard(
                        onOpen = onOpenCopyStatus,
                        controller = LocalGPhotosDownload.current
                    )
                }

                if (pendingSync.visible) {
                    item(key = "pending-sync") {
                        PendingSyncCard(pending = shownSync, onSyncNow = viewModel::syncNow)
                    }
                }

                // ② Clickable Storage Bubbles Card (tapping card or bottom pill opens All Categories)
                item(key = "storage-bubbles") {
                    StorageBubblesCard(
                        slices = state.storage,
                        totalFiles = state.totalFiles,
                        totalBytes = state.storage.sumOf { it.totalBytes }.coerceAtLeast(state.remoteBytes),
                        onOpenCategory = onOpenCategory,
                        onOpenMore = { showAllCategoriesSheet = true }
                    )
                }

                // ③ Symmetrical 3×3 Library Dock
                item(key = "library-dock") {
                    HomeLibraryDock(
                        offlineBytes = state.offlineBytes,
                        activeTransferCount = state.activeTransferCount,
                        onOpenCollection = onOpenCollection,
                        onOpenTransfers = onOpenTransfers,
                        onOpenTrash = onOpenTrash,
                        onOpenAlbums = onOpenAlbums
                    )
                }
            }
            VerticalScrollbar(
                listState,
                PaddingValues(
                    top = padding.calculateTopPadding(),
                    bottom = padding.calculateBottomPadding()
                )
            )
        }
    }
}

@Composable
private fun HomeHeroActionCard(
    activeTransfers: List<TransferTask>,
    pausedTransfers: List<TransferTask>,
    activeBackup: BackupSession?,
    failedTransferCount: Int,
    autoBackupEnabled: Boolean,
    lastBackupAt: Long?,
    totalFiles: Int,
    backedUpCount: Int,
    scanning: Boolean,
    supportsAutoBackup: Boolean,
    onOpenTransfers: () -> Unit,
    onScanNow: () -> Unit,
    onPauseTransfers: () -> Unit,
    onResumeTransfers: () -> Unit,
    onCancelTransfers: () -> Unit,
    onRetryFailed: () -> Unit,
    onPauseBackup: (String) -> Unit,
    onResumeBackup: (String) -> Unit,
    onCancelBackup: (String) -> Unit,
    onExpand: () -> Unit
) {
    val shape = RoundedCornerShape(24.dp)
    val running = activeTransfers.filter { it.state == TransferState.RUNNING }
    val hasTransfers = activeTransfers.isNotEmpty() || pausedTransfers.isNotEmpty()
    val allPaused = hasTransfers && activeTransfers.isEmpty() && pausedTransfers.isNotEmpty()

    when {
        hasTransfers -> {
            val all = if (activeTransfers.isNotEmpty()) activeTransfers else pausedTransfers
            val totalB = all.sumOf { it.sizeBytes.coerceAtLeast(0L) }
            val doneB = all.sumOf { it.transferredBytes.coerceIn(0L, it.sizeBytes.coerceAtLeast(0L)) }
            val fraction = if (totalB > 0L) (doneB.toFloat() / totalB).coerceIn(0f, 1f) else 0f
            val pct = (fraction * 100).toInt()
            val speed = running.sumOf { it.speedBytesPerSecond.coerceAtLeast(0L) }
            val lead = running.firstOrNull() ?: all.first()
            val accent = if (allPaused) Color(0xFFF59E0B) else MaterialTheme.colorScheme.primary

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .colorOsSpringPress(0.985f)
                    .clickable(role = Role.Button, onClick = onExpand),
                shape = shape,
                color = auroraCardColor(),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.55f))
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = buildString {
                                    if (allPaused) {
                                        append("Paused · $pct%")
                                    } else {
                                        append("Transferring ${all.size} · $pct%")
                                        if (speed > 0L) append(" · ${Formatters.speed(speed)}")
                                    }
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = lead.displayName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        FilledTonalButton(
                            onClick = if (allPaused) onResumeTransfers else onPauseTransfers,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Icon(
                                imageVector = if (allPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = stringResource(
                                    if (allPaused) Res.string.common_resume else Res.string.common_pause
                                ),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        FilledTonalIconButton(
                            onClick = onCancelTransfers,
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                            ),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = stringResource(Res.string.common_cancel),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    LiquidGlassProgressBar(
                        progress = { fraction },
                        color = accent,
                        height = 5.dp,
                        active = !allPaused
                    )
                }
            }
        }

        activeBackup != null &&
                (activeBackup.status == BackupSessionStatus.RUNNING ||
                        activeBackup.status == BackupSessionStatus.PAUSED) -> {
            val isPaused = activeBackup.status == BackupSessionStatus.PAUSED
            val accent = if (isPaused) Color(0xFFF59E0B) else MaterialTheme.colorScheme.primary
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .colorOsSpringPress(0.985f)
                    .clickable(role = Role.Button, onClick = onExpand),
                shape = shape,
                color = auroraCardColor(),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isPaused) {
                                    "Backup paused · ${(activeBackup.progress * 100).toInt()}%"
                                } else {
                                    "Backing up ${activeBackup.completedFiles}/${activeBackup.totalFiles}"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = accent
                            )
                            Text(
                                text = "${Formatters.bytes(activeBackup.transferredBytes)} of ${Formatters.bytes(activeBackup.totalBytes)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        FilledTonalButton(
                            onClick = {
                                if (isPaused) onResumeBackup(activeBackup.id)
                                else onPauseBackup(activeBackup.id)
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Icon(
                                if (isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                stringResource(
                                    if (isPaused) Res.string.common_resume else Res.string.common_pause
                                ),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        FilledTonalIconButton(
                            onClick = { onCancelBackup(activeBackup.id) },
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                            ),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                Icons.Filled.Close,
                                contentDescription = stringResource(Res.string.common_cancel),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    LiquidGlassProgressBar(
                        progress = { activeBackup.progress },
                        color = accent,
                        height = 5.dp,
                        active = !isPaused
                    )
                }
            }
        }

        failedTransferCount > 0 -> {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .colorOsSpringPress(0.985f)
                    .clickable(role = Role.Button, onClick = onExpand),
                shape = shape,
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Outlined.ErrorOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "$failedTransferCount failed transfer${if (failedTransferCount == 1) "" else "s"}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Tap to inspect queue",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = onRetryFailed,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Icon(Icons.Filled.Refresh, null, Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Retry", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        else -> {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .colorOsSpringPress(0.985f)
                    .clickable(role = Role.Button, onClick = onExpand),
                shape = shape,
                color = auroraCardColor(),
                border = auroraBorder()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(Color(0xFF0E8A58).copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (scanning) Icons.Filled.CloudUpload else Icons.Filled.CloudDone,
                            contentDescription = null,
                            tint = Color(0xFF10B981),
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (scanning) stringResource(Res.string.home_scanning) else "All backed up",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = backupFreshnessLabel(
                                autoBackupEnabled = autoBackupEnabled,
                                lastBackupAt = lastBackupAt,
                                totalFiles = totalFiles,
                                backedUpCount = backedUpCount
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (supportsAutoBackup) {
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = onScanNow,
                            enabled = !scanning,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier
                                .height(36.dp)
                                .colorOsSpringPress(0.95f)
                        ) {
                            Text(
                                text = stringResource(Res.string.home_scan_now),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class BubbleMeta(
    val label: String,
    val bytes: Long,
    val fallbackDiameter: Dp,
    val icon: ImageVector,
    val colorTop: Color,
    val colorBottom: Color,
    val onClick: () -> Unit
)

private data class BubbleSlot(
    val xFraction: Float,
    val yFraction: Float,
    val diameter: Dp,
    val label: String,
    val sub: String,
    val icon: ImageVector,
    val colorTop: Color,
    val colorBottom: Color,
    val onClick: () -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TeleDriveBackupActionsSheet(
    activeTransfers: List<TransferTask>,
    pausedTransfers: List<TransferTask>,
    recentTransfers: List<TransferTask>,
    activeBackup: BackupSession?,
    scanning: Boolean,
    pendingSyncVisible: Boolean,
    supportsAutoBackup: Boolean,
    onSyncOrScan: () -> Unit,
    onPickMedia: () -> Unit,
    onPickFiles: () -> Unit,
    onAddFolder: () -> Unit,
    onPauseTransfers: () -> Unit,
    onResumeTransfers: () -> Unit,
    onCancelTransfers: () -> Unit,
    onPauseBackup: (String) -> Unit,
    onResumeBackup: (String) -> Unit,
    onCancelBackup: (String) -> Unit,
    onOpenTransfers: () -> Unit,
    onOpenBackupSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val hasTransfers = activeTransfers.isNotEmpty() || pausedTransfers.isNotEmpty()
    val allPaused = hasTransfers && activeTransfers.isEmpty() && pausedTransfers.isNotEmpty()
    val backupRunning = activeBackup != null &&
            (activeBackup.status == BackupSessionStatus.RUNNING ||
                    activeBackup.status == BackupSessionStatus.PAUSED)

    GlassModalBottomSheet(onDismissRequest = onDismiss) {
        val scrollState = rememberScrollState()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 620.dp)
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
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
                        text = if (pendingSyncVisible) {
                            "Pending changes ready to sync"
                        } else if (scanning) {
                            "Scanning folders..."
                        } else {
                            "Sync, upload files or inspect recent activity"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                FilledTonalButton(
                    onClick = onOpenTransfers,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.height(34.dp)
                ) {
                    Text("Queue", style = MaterialTheme.typography.labelMedium)
                }
            }

            // Quick Actions: 2x2 grid matching G-photos options
            val quickRows = listOf(
                listOf(
                    Triple(
                        if (pendingSyncVisible) "Sync now" else "Scan now",
                        if (pendingSyncVisible) Icons.Filled.CloudSync else Icons.Filled.CloudUpload,
                        Color(0xFF00BFA6)
                    ) to (supportsAutoBackup || pendingSyncVisible) to onSyncOrScan,
                    Triple(
                        "Pick media",
                        Icons.Filled.AddPhotoAlternate,
                        Color(0xFF2563EB)
                    ) to true to onPickMedia
                ),
                listOf(
                    Triple(
                        "Pick files",
                        Icons.Filled.AttachFile,
                        Color(0xFF7C3AED)
                    ) to true to onPickFiles,
                    Triple(
                        "Add folder",
                        Icons.Filled.FolderCopy,
                        Color(0xFFF59E0B)
                    ) to true to onAddFolder
                )
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                quickRows.forEach { rowActions ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowActions.forEach { (metaEnabled, onClick) ->
                            val (meta, enabled) = metaEnabled
                            val (label, icon, tint) = meta
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(72.dp)
                                    .colorOsSpringPress(0.95f)
                                    .clickable(enabled = enabled && !(label == "Scan now" && scanning), role = Role.Button, onClick = onClick),
                                shape = RoundedCornerShape(18.dp),
                                color = auroraCardColor(),
                                border = BorderStroke(1.dp, tint.copy(alpha = if (enabled) 0.42f else 0.16f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(tint.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = label,
                                            tint = if (enabled) tint else tint.copy(alpha = 0.4f),
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (enabled) {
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

            if (hasTransfers) {
                val all = if (activeTransfers.isNotEmpty()) activeTransfers else pausedTransfers
                val totalB = all.sumOf { it.sizeBytes.coerceAtLeast(0L) }
                val doneB = all.sumOf { it.transferredBytes.coerceIn(0L, it.sizeBytes.coerceAtLeast(0L)) }
                val frac = if (totalB > 0L) (doneB.toFloat() / totalB).coerceIn(0f, 1f) else 0f
                val accent = if (allPaused) Color(0xFFF59E0B) else MaterialTheme.colorScheme.primary
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = auroraCardColor(),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (allPaused) "Transfers paused · ${(frac * 100).toInt()}%" else "Transferring ${all.size} · ${(frac * 100).toInt()}%",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = accent
                                )
                                Text(
                                    text = "${Formatters.bytes(doneB)} / ${Formatters.bytes(totalB)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            FilledTonalButton(
                                onClick = if (allPaused) onResumeTransfers else onPauseTransfers,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.height(32.dp)
                            ) {
                                Text(
                                    text = stringResource(if (allPaused) Res.string.common_resume else Res.string.common_pause),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                            FilledTonalIconButton(
                                onClick = onCancelTransfers,
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.errorContainer,
                                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                                ),
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = stringResource(Res.string.common_cancel), modifier = Modifier.size(16.dp))
                            }
                        }
                        LiquidGlassProgressBar(progress = { frac }, color = accent, height = 5.dp, active = !allPaused)
                    }
                }
            } else if (backupRunning && activeBackup != null) {
                val isPaused = activeBackup.status == BackupSessionStatus.PAUSED
                val accent = if (isPaused) Color(0xFFF59E0B) else MaterialTheme.colorScheme.primary
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = auroraCardColor(),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isPaused) "Backup paused" else "Backing up ${activeBackup.completedFiles}/${activeBackup.totalFiles}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = accent
                                )
                                Text(
                                    text = "${Formatters.bytes(activeBackup.transferredBytes)} of ${Formatters.bytes(activeBackup.totalBytes)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            FilledTonalButton(
                                onClick = { if (isPaused) onResumeBackup(activeBackup.id) else onPauseBackup(activeBackup.id) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.height(32.dp)
                            ) {
                                Text(
                                    text = stringResource(if (isPaused) Res.string.common_resume else Res.string.common_pause),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                            FilledTonalIconButton(
                                onClick = { onCancelBackup(activeBackup.id) },
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.errorContainer,
                                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                                ),
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = stringResource(Res.string.common_cancel), modifier = Modifier.size(16.dp))
                            }
                        }
                        LiquidGlassProgressBar(progress = { activeBackup.progress }, color = accent, height = 5.dp, active = !isPaused)
                    }
                }
            }

            if (supportsAutoBackup) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(role = Role.Button, onClick = onOpenBackupSettings)
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Backup settings & watched folders",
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

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "RECENT ACTIVITY",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        letterSpacing = 1.sp
                    )
                    if (recentTransfers.isNotEmpty()) {
                        Text(
                            text = "See all",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(role = Role.Button, onClick = onOpenTransfers)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                if (recentTransfers.isEmpty()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = auroraCardColor(),
                        border = auroraBorder()
                    ) {
                        Text(
                            text = "No recent transfer activity yet",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)
                        )
                    }
                } else {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = auroraCardColor(),
                        border = auroraBorder()
                    ) {
                        Column {
                            recentTransfers.take(8).forEachIndexed { idx, task ->
                                val (statusIcon, statusTint, statusLabel) = when (task.state) {
                                    TransferState.COMPLETED -> Triple(Icons.Filled.CheckCircle, Color(0xFF10B981), "Done")
                                    TransferState.RUNNING -> Triple(Icons.Filled.CloudUpload, MaterialTheme.colorScheme.primary, "${(task.progress * 100).toInt()}%")
                                    TransferState.PAUSED -> Triple(Icons.Filled.Pause, Color(0xFFF59E0B), "Paused")
                                    TransferState.FAILED -> Triple(Icons.Outlined.ErrorOutline, MaterialTheme.colorScheme.error, "Failed")
                                    TransferState.QUEUED -> Triple(Icons.Filled.History, MaterialTheme.colorScheme.onSurfaceVariant, "Queued")
                                    TransferState.CANCELLED -> Triple(Icons.Filled.Close, MaterialTheme.colorScheme.onSurfaceVariant, "Cancelled")
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(role = Role.Button, onClick = onOpenTransfers)
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(statusTint.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(statusIcon, contentDescription = null, tint = statusTint, modifier = Modifier.size(17.dp))
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = task.displayName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${Formatters.bytes(task.sizeBytes)} · $statusLabel",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                if (idx < minOf(recentTransfers.lastIndex, 7)) {
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                                        modifier = Modifier.padding(horizontal = 12.dp)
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
private fun StorageBubblesCard(
    slices: List<StorageSlice>,
    totalFiles: Int,
    totalBytes: Long,
    onOpenCategory: (FileCategory) -> Unit,
    onOpenMore: () -> Unit
) {
    val byCat = slices.associateBy { it.category }
    val rawMeta = listOf(
        BubbleMeta(
            "Photos", byCat[FileCategory.IMAGE]?.totalBytes ?: 0L, 102.dp,
            Icons.Filled.Image,
            Color(0xFFE0F2FE), Color(0xFF7DD3FC)
        ) { onOpenCategory(FileCategory.IMAGE) },
        BubbleMeta(
            "Videos", byCat[FileCategory.VIDEO]?.totalBytes ?: 0L, 96.dp,
            Icons.Filled.Videocam,
            Color(0xFFF3E8FF), Color(0xFFC4B5FD)
        ) { onOpenCategory(FileCategory.VIDEO) },
        BubbleMeta(
            "Audio", byCat[FileCategory.AUDIO]?.totalBytes ?: 0L, 78.dp,
            Icons.Filled.AudioFile,
            Color(0xFFCCFBF1), Color(0xFF5EEAD4)
        ) { onOpenCategory(FileCategory.AUDIO) },
        BubbleMeta(
            "Docs", byCat[FileCategory.DOCUMENT]?.totalBytes ?: 0L, 72.dp,
            Icons.Filled.Description,
            Color(0xFFFEF3C7), Color(0xFFFCD34D)
        ) { onOpenCategory(FileCategory.DOCUMENT) },
        BubbleMeta(
            "Zip", byCat[FileCategory.ARCHIVE]?.totalBytes ?: 0L, 66.dp,
            Icons.Filled.FolderZip,
            Color(0xFFFFE4E6), Color(0xFFFDA4AF)
        ) { onOpenCategory(FileCategory.ARCHIVE) }
    )

    // Largest category always receives the largest proportional diameter & primary slot.
    val maxBytes = rawMeta.maxOfOrNull { it.bytes } ?: 0L
    val sorted = rawMeta.sortedByDescending { it.bytes }
    val slotCenters = listOf(
        0.25f to 0.34f,
        0.76f to 0.33f,
        0.52f to 0.72f,
        0.19f to 0.77f,
        0.84f to 0.75f
    )
    val bubbles = sorted.mapIndexed { idx, meta ->
        val diameter = if (maxBytes > 0L) {
            val ratio = kotlin.math.sqrt((meta.bytes.toDouble() / maxBytes.toDouble()).coerceIn(0.0, 1.0)).toFloat()
            (62f + 50f * ratio).dp
        } else {
            meta.fallbackDiameter
        }
        val (cx, cy) = slotCenters[idx]
        BubbleSlot(
            xFraction = cx,
            yFraction = cy,
            diameter = diameter,
            label = meta.label,
            sub = Formatters.bytes(meta.bytes),
            icon = meta.icon,
            colorTop = meta.colorTop,
            colorBottom = meta.colorBottom,
            onClick = meta.onClick
        )
    }
    val bubbleInk = Color(0xFF0B1220)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .colorOsSpringPress(0.99f)
            .clickable(role = Role.Button, onClick = onOpenMore),
        shape = RoundedCornerShape(28.dp),
        color = auroraCardColor(),
        border = auroraBorder()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Storage · ${Formatters.bytes(totalBytes)}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = pluralStringResource(Res.plurals.file_count, totalFiles, totalFiles),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(10.dp))
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(216.dp)
            ) {
                val maxW = maxWidth
                val maxH = maxHeight
                bubbles.forEach { b ->
                    val dx = (maxW * b.xFraction - b.diameter / 2)
                        .coerceIn(0.dp, (maxW - b.diameter).coerceAtLeast(0.dp))
                    val dy = (maxH * b.yFraction - b.diameter / 2)
                        .coerceIn(0.dp, (maxH - b.diameter).coerceAtLeast(0.dp))
                    val bubbleBrush = remember(b.colorTop, b.colorBottom) {
                        Brush.radialGradient(colors = listOf(b.colorTop, b.colorBottom))
                    }
                    Box(
                        modifier = Modifier
                            .offset(x = dx, y = dy)
                            .size(b.diameter)
                            .colorOsSpringPress(0.90f, pullStrength = 1.35f)
                            .clip(CircleShape)
                            .background(bubbleBrush)
                            .border(1.dp, Color.White.copy(alpha = 0.65f), CircleShape)
                            .clickable(role = Role.Button, onClick = b.onClick),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = b.icon,
                                contentDescription = null,
                                tint = bubbleInk,
                                modifier = Modifier.size(
                                    if (b.diameter >= 98.dp) 21.dp else if (b.diameter >= 74.dp) 16.dp else 13.dp
                                )
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = b.sub,
                                fontSize = if (b.diameter >= 98.dp) 12.5.sp else if (b.diameter >= 74.dp) 10.sp else 8.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = bubbleInk,
                                maxLines = 1
                            )
                            Text(
                                text = b.label,
                                fontSize = if (b.diameter >= 98.dp) 10.5.sp else if (b.diameter >= 74.dp) 9.sp else 8.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = bubbleInk.copy(alpha = 0.78f),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .colorOsSpringPress(0.94f)
                        .clickable(role = Role.Button, onClick = onOpenMore)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "All categories",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AllCategoriesBottomSheet(
    slices: List<StorageSlice>,
    totalFiles: Int,
    totalBytes: Long,
    onSelectCategory: (FileCategory) -> Unit,
    onDismiss: () -> Unit
) {
    val byCat = slices.associateBy { it.category }
    val allOrdered = FileCategory.entries.sortedByDescending { byCat[it]?.totalBytes ?: 0L }

    GlassModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "All Categories",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${pluralStringResource(Res.plurals.file_count, totalFiles, totalFiles)} · ${Formatters.bytes(totalBytes)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            allOrdered.forEachIndexed { idx, category ->
                val slice = byCat[category]
                val count = slice?.fileCount ?: 0
                val bytes = slice?.totalBytes ?: 0L
                val color = category.chartColor()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(role = Role.Button) { onSelectCategory(category) }
                        .padding(horizontal = 10.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(color.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = iconFor(category),
                            contentDescription = null,
                            tint = color,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = category.label(),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = pluralStringResource(Res.plurals.file_count, count, count),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = Formatters.bytes(bytes),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (idx < allOrdered.lastIndex) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                        modifier = Modifier.padding(horizontal = 10.dp)
                    )
                }
            }
        }
    }
}

private data class DockTileData(
    val label: String,
    val sub: String?,
    val icon: ImageVector,
    val tint: Color,
    val highlighted: Boolean = false,
    val onClick: () -> Unit
)

@Composable
private fun HomeLibraryDock(
    offlineBytes: Long,
    activeTransferCount: Int,
    onOpenCollection: (CollectionType) -> Unit,
    onOpenTransfers: () -> Unit,
    onOpenTrash: () -> Unit,
    onOpenAlbums: () -> Unit
) {
    val tiles = listOf(
        DockTileData("Favorites", null, Icons.Filled.Star, Color(0xFFF2617A)) {
            onOpenCollection(CollectionType.FAVORITES)
        },
        DockTileData(
            "Offline",
            offlineBytes.takeIf { it > 0L }?.let(Formatters::bytes),
            Icons.Filled.OfflinePin,
            Color(0xFF10B981)
        ) { onOpenCollection(CollectionType.AVAILABLE_OFFLINE) },
        DockTileData("Archived", null, Icons.Filled.Archive, Color(0xFF8A93A6)) {
            onOpenCollection(CollectionType.ARCHIVED)
        },
        DockTileData("Hidden", null, Icons.Filled.VisibilityOff, Color(0xFF8A93A6)) {
            onOpenCollection(CollectionType.HIDDEN)
        },
        DockTileData(
            "History",
            activeTransferCount.takeIf { it > 0 }?.let { "$it active" },
            Icons.Filled.History,
            Color(0xFF4F86F7)
        ) { onOpenTransfers() },
        DockTileData("Trashed", null, Icons.Filled.Delete, Color(0xFFEF4444)) {
            onOpenTrash()
        },
        DockTileData("Pinned", null, Icons.Filled.PushPin, Color(0xFFF4A62A)) {
            onOpenCollection(CollectionType.PINNED)
        },
        DockTileData(
            "Albums", "Gallery", Icons.Filled.PhotoAlbum, Color(0xFF9B5DE5),
            highlighted = true, onClick = onOpenAlbums
        ),
        DockTileData(
            "Notes", ".md", Icons.Filled.EditNote, Color(0xFF00BFA6),
            highlighted = true
        ) { onOpenCollection(CollectionType.NOTES) }
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "LIBRARY",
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
                        shape = RoundedCornerShape(20.dp),
                        color = auroraCardColor(),
                        border = BorderStroke(
                            width = 1.dp,
                            color = tile.tint.copy(alpha = if (tile.highlighted) 0.62f else 0.45f)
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
private fun PendingSyncCard(
    pending: PendingSync,
    onSyncNow: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = auroraCardColor(),
        border = auroraBorder()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.CloudSync,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(Res.string.home_saving_changes),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = if (pending.files > 0) {
                        pluralStringResource(
                            Res.plurals.home_saving_changes_left,
                            pending.files,
                            pending.files
                        )
                    } else {
                        stringResource(Res.string.home_saving_folder_changes)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(8.dp))
            FilledTonalButton(
                onClick = onSyncNow,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.height(34.dp)
            ) {
                Text(
                    text = stringResource(Res.string.home_sync_now),
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}

@Composable
internal fun rememberConnectionStatus(
    offline: Boolean,
    connection: TelegramConnectionState,
    known: Boolean,
    claimFirstConnect: () -> Boolean
): ConnectionStatus? {
    val problem = when {
        !known -> null
        offline -> ConnectionStatus(
            ConnectionIndicator.OFFLINE,
            Res.string.home_status_offline
        )

        connection == TelegramConnectionState.READY -> null

        connection == TelegramConnectionState.UPDATING -> ConnectionStatus(
            ConnectionIndicator.WORKING,
            Res.string.home_status_syncing
        )

        else -> ConnectionStatus(
            ConnectionIndicator.WORKING,
            Res.string.home_status_connecting
        )
    }
    var shown by remember { mutableStateOf<ConnectionStatus?>(null) }
    var showRecovered by remember { mutableStateOf(false) }

    LaunchedEffect(problem, known) {
        if (problem != null) {
            showRecovered = false
            shown = problem
        } else if (shown != null || (known && claimFirstConnect())) {
            shown = null
            showRecovered = true
            delay(RECOVERED_VISIBLE_MS.milliseconds)
            showRecovered = false
        }
    }

    return shown ?: if (showRecovered) {
        ConnectionStatus(ConnectionIndicator.CONNECTED, Res.string.home_status_connected)
    } else {
        null
    }
}

@Composable
private fun backupFreshnessLabel(
    autoBackupEnabled: Boolean,
    lastBackupAt: Long?,
    totalFiles: Int,
    backedUpCount: Int
): String = when {
    !autoBackupEnabled -> stringResource(Res.string.home_backup_auto_off)
    lastBackupAt == null && totalFiles > 0 && backedUpCount >= totalFiles ->
        stringResource(Res.string.home_backup_all_in_telegram)

    lastBackupAt == null -> stringResource(Res.string.home_backup_never)
    else -> when (val age = Formatters.relativeAge(lastBackupAt)) {
        AgeBucket.JustNow -> stringResource(Res.string.home_backup_just_now)
        is AgeBucket.Minutes -> stringResource(
            Res.string.home_backup_at,
            pluralStringResource(Res.plurals.backup_age_minutes, age.value, age.value)
        )

        is AgeBucket.Hours -> stringResource(
            Res.string.home_backup_at,
            pluralStringResource(Res.plurals.backup_age_hours, age.value, age.value)
        )

        is AgeBucket.Days -> stringResource(
            Res.string.home_backup_at,
            pluralStringResource(Res.plurals.backup_age_days, age.value, age.value)
        )

        is AgeBucket.Longer -> stringResource(
            Res.string.home_backup_at,
            Formatters.date(age.epochMillis)
        )
    }
}

private const val RECOVERED_VISIBLE_MS = 2_000L
private val AVATAR_SIZE = 32.dp
