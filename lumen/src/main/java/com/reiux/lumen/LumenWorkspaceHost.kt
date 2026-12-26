package com.reiux.lumen

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.os.Environment
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.launch
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import androidx.window.layout.WindowMetricsCalculator
import com.drdisagree.teledrive.presentation.components.ProvideColorOsStretchOverscroll
import com.drdisagree.teledrive.presentation.components.glass.LocalGlassBackdrop
import com.drdisagree.teledrive.presentation.components.glass.LocalSharedBottomDock
import com.drdisagree.teledrive.presentation.components.glass.LocalGlassMenuBackdrop
import com.drdisagree.teledrive.presentation.components.glass.LocalLiquidGlass
import com.drdisagree.teledrive.presentation.components.glass.glassSource
import com.drdisagree.teledrive.presentation.components.glass.rememberGlassBackdrop
import com.drdisagree.teledrive.presentation.theme.ColorOsStyle
import com.drdisagree.teledrive.presentation.theme.LocalFlowCustomization
import com.drdisagree.teledrive.presentation.theme.LocalOverscrollStretch
import com.drdisagree.teledrive.presentation.theme.LocalStretchEffect
import com.reiux.lumen.ui.GPhotosExploreSection
import com.reiux.lumen.ui.GPhotosGalleryTab
import com.reiux.lumen.ui.LumenGalleryViewModel
import com.reiux.lumen.ui.MainViewModel
import com.reiux.lumen.ui.components.ExpressiveNavRail
import com.reiux.lumen.ui.components.FoldPosture
import com.reiux.lumen.ui.components.LocalBlurEffectsEnabled
import com.reiux.lumen.ui.components.LocalFoldPosture
import com.reiux.lumen.ui.components.NavDestination
import com.reiux.lumen.ui.components.PredictiveBackScreenContainer
import com.reiux.lumen.ui.screens.AccountsScreen
import com.reiux.lumen.ui.screens.BackupScreen
import com.reiux.lumen.ui.screens.DeviceFoldersScreen
import com.reiux.lumen.ui.screens.FoldersScreen
import com.reiux.lumen.ui.screens.LumenGalleryScreen
import com.reiux.lumen.ui.screens.OnboardingScreen
import com.reiux.lumen.ui.screens.SettingsScreen
import com.reiux.lumen.ui.theme.LumenTheme
import com.reiux.lumen.util.LumenLogger
import com.reiux.lumen.util.mediaPermissionState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
fun LumenWorkspaceHost(
    pendingAction: String? = null,
    onActionConsumed: () -> Unit = {},
    incomingShareUris: List<android.net.Uri> = emptyList(),
    onIncomingShareConsumed: () -> Unit = {},
    onCopyToTeleDrive: ((List<com.reiux.lumen.data.network.GooglePhotosWebItem>, com.reiux.lumen.data.network.GooglePhotosWebAlbum?) -> Unit)? = null,
    openBackupActivityNonce: Int = 0,
    onConsumedOpenBackupActivity: () -> Unit = {},
    viewModel: MainViewModel = viewModel()
) {
    val context = LocalContext.current
    val activity = context as? android.app.Activity
    val hostDarkTheme = ColorOsStyle.isDark()
    val flowCustom = LocalFlowCustomization.current
    val overscrollStretch = LocalOverscrollStretch.current

    val requestPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        LumenLogger.i("Permissions", "Permission results: $results")
    }

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val isSecureStorageAvailable by viewModel.isSecureStorageAvailable.collectAsStateWithLifecycle()

    LaunchedEffect(isSecureStorageAvailable) {
        if (!isSecureStorageAvailable && !viewModel.secureStorageWarningShown) {
            Toast.makeText(
                context,
                context.getString(R.string.secure_storage_unavailable_warning),
                Toast.LENGTH_LONG
            ).show()
            viewModel.secureStorageWarningShown = true
        }
    }

    val incomingShareBatch by viewModel.incomingShareBatch.collectAsStateWithLifecycle()
    val queuedShareReplacement by viewModel.queuedShareReplacement.collectAsStateWithLifecycle()
    val shortcutAction by viewModel.pendingShortcutAction.collectAsStateWithLifecycle()

    LaunchedEffect(pendingAction) {
        if (pendingAction == "shortcut_sync" || pendingAction == "shortcut_pick") {
            viewModel.setPendingShortcutAction(pendingAction)
            onActionConsumed()
        }
    }

    LaunchedEffect(Unit) {
        delay(400L)
        viewModel.loadAlbums()
    }

    LaunchedEffect(settings.hasCompletedOnboarding) {
        if (settings.hasCompletedOnboarding &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
            !viewModel.hasRequestedMediaLocationUpgrade
        ) {
            val hasAllFilesAccess = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
                Environment.isExternalStorageManager()
            if (!hasAllFilesAccess) {
                val hasMediaRead = context.mediaPermissionState().hasAnyAccess
                val hasMediaLocation = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_MEDIA_LOCATION
                ) == PackageManager.PERMISSION_GRANTED
                if (hasMediaRead && !hasMediaLocation) {
                    viewModel.hasRequestedMediaLocationUpgrade = true
                    requestPermissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_MEDIA_LOCATION))
                }
            }
        }
    }

    LumenTheme(
        darkTheme = hostDarkTheme,
        colorPreset = settings.colorPreset
    ) {
        ProvideColorOsStretchOverscroll(enabled = overscrollStretch) {
            val motionScheme = MaterialTheme.motionScheme
            val reducedMotion = remember {
                Settings.Global.getFloat(
                    context.contentResolver,
                    Settings.Global.ANIMATOR_DURATION_SCALE,
                    1f
                ) == 0f
            }

            val density = LocalDensity.current
            val foldPosture by produceState(initialValue = FoldPosture(), key1 = activity) {
                if (activity == null) return@produceState
                WindowInfoTracker.getOrCreate(activity)
                    .windowLayoutInfo(activity)
                    .collect { layoutInfo ->
                        val foldingFeature = layoutInfo.displayFeatures
                            .filterIsInstance<FoldingFeature>()
                            .firstOrNull()
                        val isTabletop = foldingFeature != null &&
                            foldingFeature.state == FoldingFeature.State.HALF_OPENED &&
                            foldingFeature.orientation == FoldingFeature.Orientation.HORIZONTAL
                        val isBookMode = foldingFeature != null &&
                            foldingFeature.state == FoldingFeature.State.HALF_OPENED &&
                            foldingFeature.orientation == FoldingFeature.Orientation.VERTICAL
                        val windowHeightPx = WindowMetricsCalculator.getOrCreate()
                            .computeCurrentWindowMetrics(activity)
                            .bounds
                            .height()
                        value = FoldPosture(
                            isTabletop = isTabletop,
                            isBookMode = isBookMode,
                            hingeTopDp = if (foldingFeature != null) with(density) { foldingFeature.bounds.top.toDp() } else 0.dp,
                            hingeHeightDp = if (foldingFeature != null) with(density) { foldingFeature.bounds.height().toDp() } else 0.dp,
                            windowHeightDp = with(density) { windowHeightPx.toDp() }
                        )
                    }
            }

            CompositionLocalProvider(
                LocalBlurEffectsEnabled provides (settings.enableBlurEffects || flowCustom.liquidGlass),
                LocalFoldPosture provides foldPosture
            ) {
                var showDeviceFoldersScreen by rememberSaveable { mutableStateOf(false) }
                var showAccountsScreen by rememberSaveable { mutableStateOf(false) }
                var pendingPickMediaNonce by rememberSaveable { mutableIntStateOf(0) }
                var predictiveBackProgress by remember { mutableFloatStateOf(0f) }

                LaunchedEffect(openBackupActivityNonce, settings.hasCompletedOnboarding) {
                    if (openBackupActivityNonce > 0 && settings.hasCompletedOnboarding) {
                        showDeviceFoldersScreen = false
                        showAccountsScreen = false
                        viewModel.selectDestination(NavDestination.BACKUP)
                    }
                }

                LaunchedEffect(incomingShareUris, settings.hasCompletedOnboarding) {
                    if (incomingShareUris.isNotEmpty() && settings.hasCompletedOnboarding) {
                        showDeviceFoldersScreen = false
                        showAccountsScreen = false
                        viewModel.selectDestination(NavDestination.BACKUP)
                    }
                }

                LaunchedEffect(shortcutAction, settings.hasCompletedOnboarding) {
                    val action = shortcutAction ?: return@LaunchedEffect
                    if (!settings.hasCompletedOnboarding) return@LaunchedEffect
                    viewModel.setPendingShortcutAction(null)
                    showDeviceFoldersScreen = false
                    showAccountsScreen = false
                    viewModel.selectDestination(NavDestination.BACKUP)
                    when (action) {
                        "shortcut_sync" -> viewModel.startBackup()
                        "shortcut_pick" -> pendingPickMediaNonce++
                    }
                }

                val selectedDestination by viewModel.selectedDestination.collectAsStateWithLifecycle()
                BackHandler(
                    enabled = settings.hasCompletedOnboarding &&
                        !showDeviceFoldersScreen &&
                        !showAccountsScreen &&
                        selectedDestination != NavDestination.BACKUP
                ) {
                    viewModel.selectDestination(NavDestination.BACKUP)
                }
                val galleryViewModel: LumenGalleryViewModel = viewModel()
                val galleryState by galleryViewModel.uiState.collectAsStateWithLifecycle()
                val selectedAccount by viewModel.selectedAccount.collectAsStateWithLifecycle()
                val reclaimManager = remember(context) { viewModel.createSpaceReclamationManager(context) }
                val hostScope = androidx.compose.runtime.rememberCoroutineScope()
                var freeUpSpaceState by remember { mutableStateOf<com.reiux.lumen.data.repository.FreeUpSpaceUiState?>(null) }
                var pendingConfigImport by remember { mutableStateOf<com.reiux.lumen.data.repository.ConfigImportPreview?>(null) }
                var allowImportAutoDelete by remember { mutableStateOf(false) }

                val exportConfigLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.CreateDocument("application/json")
                ) { uri ->
                    if (uri != null) {
                        hostScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                            val result = runCatching {
                                val json = viewModel.exportConfigJson()
                                context.contentResolver.openOutputStream(uri)?.use { out ->
                                    out.write(json.toByteArray(Charsets.UTF_8))
                                } ?: error("Could not open file for writing")
                            }
                            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                                Toast.makeText(
                                    context,
                                    if (result.isSuccess) context.getString(R.string.config_export_success)
                                    else context.getString(R.string.config_portability_failed, result.exceptionOrNull()?.message ?: "error"),
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    }
                }

                val importConfigLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocument()
                ) { uri ->
                    if (uri != null) {
                        hostScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                            val result = runCatching {
                                val raw = context.contentResolver.openInputStream(uri)?.use { input ->
                                    input.bufferedReader(Charsets.UTF_8).readText()
                                } ?: error("Could not open selected file")
                                com.reiux.lumen.data.repository.ConfigPortabilityManager.parseImportPreview(
                                    rawJson = raw,
                                    currentSettings = settings
                                ).getOrThrow()
                            }
                            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                                result.onSuccess { parsed ->
                                    allowImportAutoDelete = false
                                    pendingConfigImport = parsed
                                }.onFailure { err ->
                                    Toast.makeText(
                                        context,
                                        context.getString(R.string.config_portability_failed, err.message ?: "invalid file"),
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            }
                        }
                    }
                }

                freeUpSpaceState?.let { sheetState ->
                    com.reiux.lumen.ui.components.FreeUpSpaceBottomSheet(
                        state = sheetState,
                        onDismiss = { freeUpSpaceState = null },
                        onReverifyBatch = { batch ->
                            val email = selectedAccount?.email
                            if (email.isNullOrBlank()) emptyList()
                            else reclaimManager.reverifyBatchBeforeTrash(
                                accountEmail = email,
                                batch = batch,
                                activeQueueCanonicalPaths = viewModel.getActiveQueueCanonicalPaths()
                            )
                        },
                        onTrashComplete = { trashedPaths, freedBytes ->
                            val prev = sheetState.scanResult
                            val remaining = prev?.candidates?.filterNot { it.filePath in trashedPaths }.orEmpty()
                            freeUpSpaceState = sheetState.copy(
                                isScanning = false,
                                scanResult = prev?.copy(
                                    candidates = remaining,
                                    totalBytes = remaining.sumOf { it.fileSize }
                                )
                            )
                            Toast.makeText(
                                context,
                                context.getString(
                                    R.string.free_up_space_done,
                                    trashedPaths.size,
                                    android.text.format.Formatter.formatShortFileSize(context, freedBytes)
                                ),
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    )
                }

                pendingConfigImport?.let { parsed ->
                    val hasAutoDelete = parsed.settings.deleteAfterBackup == true ||
                        parsed.folders.any { it.deleteAfterBackup }
                    com.reiux.lumen.ui.components.ExpressiveAlertDialog(
                        onDismissRequest = { pendingConfigImport = null },
                        icon = Icons.Rounded.Settings,
                        title = stringResource(R.string.config_import_confirm_title),
                        confirmText = stringResource(R.string.config_import_merge_folders),
                        onConfirm = {
                            val summary = viewModel.applyConfigImport(
                                preview = parsed,
                                replaceExistingFolders = false,
                                allowDeleteAfterBackup = allowImportAutoDelete
                            )
                            pendingConfigImport = null
                            Toast.makeText(
                                context,
                                context.getString(R.string.config_import_success, summary.foldersImported, summary.albumsImported),
                                Toast.LENGTH_LONG
                            ).show()
                        },
                        dismissText = stringResource(R.string.config_import_replace_folders),
                        onDismissAction = {
                            val summary = viewModel.applyConfigImport(
                                preview = parsed,
                                replaceExistingFolders = true,
                                allowDeleteAfterBackup = allowImportAutoDelete
                            )
                            pendingConfigImport = null
                            Toast.makeText(
                                context,
                                context.getString(R.string.config_import_success, summary.foldersImported, summary.albumsImported),
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = stringResource(
                                    R.string.config_import_confirm_summary,
                                    parsed.folders.size,
                                    parsed.albums.size
                                ),
                                style = MaterialTheme.typography.bodyMedium
                            )
                            if (hasAutoDelete) {
                                com.reiux.lumen.ui.screens.SettingSwitchRow(
                                    title = stringResource(R.string.config_import_allow_auto_delete),
                                    subtitle = "",
                                    checked = allowImportAutoDelete,
                                    onCheckedChange = { allowImportAutoDelete = it }
                                )
                            }
                        }
                    }
                }
                val accounts by viewModel.accounts.collectAsStateWithLifecycle()
                val remoteAlbums by viewModel.remoteAlbums.collectAsStateWithLifecycle()
                val isUploading by viewModel.isUploading.collectAsStateWithLifecycle()
                var cachedMediaCounts by remember { mutableStateOf(com.reiux.lumen.data.repository.CachedMediaCounts(0, 0, 0)) }
                LaunchedEffect(selectedAccount?.email, isUploading) {
                    val email = selectedAccount?.email
                    cachedMediaCounts = if (!email.isNullOrBlank()) {
                        viewModel.getCachedMediaCounts(email)
                    } else {
                        com.reiux.lumen.data.repository.CachedMediaCounts(0, 0, 0)
                    }
                }
                val isPaused by viewModel.isPaused.collectAsStateWithLifecycle()
                val currentItem by viewModel.currentUploadingItem.collectAsStateWithLifecycle()
                val uploadProgressBytes by viewModel.uploadProgressBytes.collectAsStateWithLifecycle()
                val queue by viewModel.queue.collectAsStateWithLifecycle()
                val completedCount by viewModel.completedCount.collectAsStateWithLifecycle()
                val skippedCount by viewModel.skippedCount.collectAsStateWithLifecycle()
                val conditionNotice by viewModel.conditionNotice.collectAsStateWithLifecycle()
                val isAddingAccount by viewModel.isAddingAccount.collectAsStateWithLifecycle()
                val addAccountError by viewModel.addAccountError.collectAsStateWithLifecycle()
                val uploadSpeed by viewModel.uploadSpeed.collectAsStateWithLifecycle()
                val scanState by viewModel.scanState.collectAsStateWithLifecycle()
                val accountBlock by viewModel.accountBlock.collectAsStateWithLifecycle()
                val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
                val deviceFolders by viewModel.deviceFolders.collectAsStateWithLifecycle()
                val isDiscoveringFolders by viewModel.isDiscoveringFolders.collectAsStateWithLifecycle()
                val albumSyncState by viewModel.albumSyncState.collectAsStateWithLifecycle()
                val scrollToAccountForNudge by viewModel.scrollToAccountForNudge.collectAsStateWithLifecycle()

                val configuration = LocalConfiguration.current
                val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
                val useNavRail = isLandscape && !foldPosture.isTabletop

                @Composable
                fun ScreenContent(destination: NavDestination, screenModifier: Modifier = Modifier) {
                    when (destination) {
                        NavDestination.BACKUP -> BackupScreen(
                            selectedAccount = selectedAccount,
                            accounts = accounts,
                            remoteAlbums = remoteAlbums,
                            isUploading = isUploading,
                            isPaused = isPaused,
                            isOnline = isOnline,
                            uploadSpeed = uploadSpeed,
                            currentUploadingItem = currentItem,
                            uploadProgressBytes = uploadProgressBytes,
                            queue = queue,
                            completedCount = completedCount,
                            skippedCount = skippedCount,
                            storageSaverQuality = settings.storageSaverQuality,
                            useQuota = settings.useQuota,
                            conditionNotice = conditionNotice,
                            scanState = scanState,
                            accountBlock = accountBlock,
                            onStartBackup = { viewModel.startBackup() },
                            onUploadFiles = { uris -> viewModel.uploadSelectedUris(uris, context) },
                            onUploadFilesWithAlbumTarget = { uris, targetAccount, mode, customName, customNickname ->
                                viewModel.uploadSelectedUris(
                                    uris = uris,
                                    context = context,
                                    targetAlbumMode = mode,
                                    customAlbumName = customName,
                                    customAlbumNickname = customNickname,
                                    targetAccount = targetAccount
                                )
                            },
                            onAddAlbum = { key, nick, email -> viewModel.addAlbum(key, nick, email) },
                            onRefreshAlbums = { viewModel.loadAlbums() },
                            onPauseBackup = { viewModel.pauseBackup() },
                            onResumeBackup = { viewModel.resumeBackup() },
                            onCancelBackup = { viewModel.cancelBackup() },
                            onCancelScan = { viewModel.cancelScan() },
                            onClearCompleted = { viewModel.clearCompleted() },
                            onRetryFailed = { viewModel.retryFailedUploads() },
                            onRetryItem = { viewModel.retrySingleItem(it) },
                            triggerPickMediaNonce = pendingPickMediaNonce,
                            onConsumedPickMedia = { pendingPickMediaNonce = 0 },
                            incomingShareUris = incomingShareUris,
                            onIncomingShareConsumed = onIncomingShareConsumed,
                            onSelectAccount = { viewModel.selectAccount(it.email) },
                            shouldShowAccountSwipeNudge = !settings.hasShownAccountSwipeNudge,
                            scrollToAccountForNudge = scrollToAccountForNudge,
                            onConsumedScrollToAccountForNudge = { viewModel.consumeScrollToAccountForNudge() },
                            onAccountSwipeNudgeShown = { viewModel.markAccountSwipeNudgeShown() },
                            onNavigateToAccounts = {
                                showAccountsScreen = true
                            },
                            addAccountError = addAccountError,
                            isAddingAccount = isAddingAccount,
                            onAddAccountToken = { viewModel.addAccountWithToken(it) },
                            onAddAccountCredential = { viewModel.addAccountWithCredential(it) },
                            onRemoveAccount = { viewModel.removeAccount(it) },
                            onClearAddAccountError = { viewModel.clearAddAccountError() },
                            onClearBlock = { viewModel.clearAccountBlock() },
                            galleryQuota = galleryState.quota,
                            loadedPhotosCount = if (galleryState.rawItems.isNotEmpty()) {
                                galleryState.rawItems.count { !it.isVideo }
                            } else {
                                maxOf(galleryState.cachedPhotosCount, cachedMediaCounts.photos)
                            },
                            loadedVideosCount = if (galleryState.rawItems.isNotEmpty()) {
                                galleryState.rawItems.count { it.isVideo }
                            } else {
                                maxOf(galleryState.cachedVideosCount, cachedMediaCounts.videos)
                            },
                            loadedAlbumsCount = galleryState.albums.size,
                            hasMoreGalleryItems = if (galleryState.rawItems.isNotEmpty()) {
                                galleryState.nextPageId != null
                            } else {
                                galleryState.cachedHasMoreItems
                            },
                            onRequestQuotaRefresh = { galleryViewModel.refreshQuotaIfNeeded() },
                            onOpenFolders = {
                                viewModel.selectDestination(NavDestination.FOLDERS)
                                showDeviceFoldersScreen = true
                            },
                            onOpenGalleryTab = { tab ->
                                galleryViewModel.openTab(tab)
                                viewModel.selectDestination(NavDestination.GALLERY)
                            },
                            onOpenExploreSection = { section ->
                                galleryViewModel.selectExplore(section)
                                viewModel.selectDestination(NavDestination.GALLERY)
                            },
                            activeAlbumOverride = settings.activeAlbumOverride,
                            onSaveAlbumOverride = { override ->
                                val days = ((override.expiresAtEpochMs - System.currentTimeMillis()) / (24L * 60L * 60L * 1000L))
                                    .toInt()
                                    .coerceIn(1, 30)
                                viewModel.setActiveAlbumOverride(override.albumTitle, days)
                            },
                            onClearAlbumOverride = { viewModel.clearActiveAlbumOverride() },
                            openBackupActivityNonce = openBackupActivityNonce,
                            onConsumedOpenBackupActivity = onConsumedOpenBackupActivity,
                            modifier = screenModifier
                        )

                        NavDestination.FOLDERS -> FoldersScreen(
                            folders = settings.folders,
                            accounts = accounts,
                            activeAccount = selectedAccount,
                            remoteAlbums = remoteAlbums,
                            discoveredFolders = deviceFolders,
                            onDiscoverDeviceFolders = { viewModel.discoverDeviceFolders() },
                            albumSyncState = albumSyncState,
                            onToggleFolder = { path, email, enabled -> viewModel.toggleFolder(path, email, enabled) },
                            onSetIncludeSubfolders = { path, email, inc -> viewModel.setIncludeSubfolders(path, email, inc) },
                            onAddFolder = { viewModel.addFolder(it) },
                            onRemoveFolder = { path, email -> viewModel.removeFolder(path, email) },
                            onAddAlbum = { key, nick, email -> viewModel.addAlbum(key, nick, email) },
                            onRefreshAlbums = { viewModel.loadAlbums() },
                            onOpenDeviceFolders = { showDeviceFoldersScreen = true },
                            onSyncAllAlbums = { viewModel.syncAllAlbums() },
                            onSyncFolderToAlbum = { folder -> viewModel.syncFolderToAlbum(folder) },
                            onCancelAlbumSync = { viewModel.cancelAlbumSync() },
                            onDismissAlbumSync = { viewModel.dismissAlbumSyncState() },
                            autoSyncAlbums = settings.autoSyncAlbums,
                            isOnline = isOnline,
                            modifier = screenModifier
                        )

                        NavDestination.GALLERY -> LumenGalleryScreen(
                            onOpenAccounts = { showAccountsScreen = true },
                            onCopyToTeleDrive = onCopyToTeleDrive,
                            galleryViewModel = galleryViewModel,
                            modifier = screenModifier
                        )

                        NavDestination.SETTINGS -> SettingsScreen(
                            settings = settings,
                            isUploading = isUploading,
                            onUpdateWifiOnly = { viewModel.updateWifiOnly(it) },
                            onUpdateChargingOnly = { viewModel.updateChargingOnly(it) },
                            onUpdateStorageSaver = { viewModel.updateStorageSaver(it) },
                            onUpdateUseQuota = { viewModel.updateUseQuota(it) },
                            onUpdateUploadThreads = { viewModel.updateUploadThreads(it) },
                            onUpdateColorPreset = { viewModel.updateColorPreset(it) },
                            onUpdateNotifications = { viewModel.updateNotifications(it) },
                            onUpdateDeleteAfterBackup = { viewModel.updateDeleteAfterBackup(it) },
                            onUpdateAutoSyncAlbums = { viewModel.updateAutoSyncAlbums(it) },
                            onUpdateSkipMeteredNetworks = { viewModel.updateSkipMeteredNetworks(it) },
                            onUpdateMinBatteryPercent = { viewModel.updateMinBatteryPercent(it) },
                            onUpdateQuietHours = { enabled, start, end -> viewModel.updateQuietHours(enabled, start, end) },
                            onOpenFreeUpSpace = {
                                val email = selectedAccount?.email
                                if (email.isNullOrBlank()) {
                                    Toast.makeText(context, context.getString(R.string.free_up_space_no_account), Toast.LENGTH_SHORT).show()
                                } else {
                                    freeUpSpaceState = com.reiux.lumen.data.repository.FreeUpSpaceUiState(isScanning = true)
                                    hostScope.launch {
                                        val res = reclaimManager.scanReclaimableFiles(
                                            accountEmail = email,
                                            activeQueueCanonicalPaths = viewModel.getActiveQueueCanonicalPaths()
                                        )
                                        freeUpSpaceState = com.reiux.lumen.data.repository.FreeUpSpaceUiState(
                                            isScanning = false,
                                            scanResult = res
                                        )
                                    }
                                }
                            },
                            onExportConfig = {
                                exportConfigLauncher.launch("gphotos-backup-config.json")
                            },
                            onImportConfig = {
                                importConfigLauncher.launch(arrayOf("application/json", "*/*"))
                            },
                            accountsCount = accounts.size,
                            activeAccountEmail = selectedAccount?.email,
                            onOpenAccounts = { showAccountsScreen = true },
                            modifier = screenModifier
                        )
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    val tabTransitionSpec: AnimatedContentTransitionScope<NavDestination>.() -> ContentTransform = {
                        if (reducedMotion) {
                            fadeIn(animationSpec = motionScheme.defaultEffectsSpec()) togetherWith
                                fadeOut(animationSpec = motionScheme.defaultEffectsSpec())
                        } else {
                            val isForward = NavDestination.entries.indexOf(targetState) >
                                NavDestination.entries.indexOf(initialState)
                            // No scale: scaling a full-screen page forces a transform-raster
                            // of the entire screen every animation frame (visible jitter on
                            // lower-end GPUs). Fade + short slide presents at panel rate.
                            val fluidEase = CubicBezierEasing(0.20f, 0.90f, 0.25f, 1.0f)
                            (fadeIn(animationSpec = tween(240, easing = fluidEase)) +
                                slideInHorizontally(animationSpec = tween(240, easing = fluidEase)) { w ->
                                    val o = (w * 0.09f).toInt().coerceAtLeast(18); if (isForward) o else -o
                                })
                                .togetherWith(
                                    fadeOut(animationSpec = tween(160, easing = fluidEase)) +
                                        slideOutHorizontally(animationSpec = tween(160, easing = fluidEase)) { w ->
                                            val o = (w * 0.08f).toInt().coerceAtLeast(16); if (isForward) -o else o
                                        }
                                )
                        }
                    }

                    val overlayEnter = if (reducedMotion) {
                        fadeIn(animationSpec = motionScheme.defaultEffectsSpec())
                    } else {
                        slideInHorizontally(initialOffsetX = { it }, animationSpec = motionScheme.defaultSpatialSpec()) +
                            fadeIn(animationSpec = motionScheme.defaultEffectsSpec())
                    }
                    val overlayExit = if (reducedMotion) {
                        fadeOut(animationSpec = motionScheme.defaultEffectsSpec())
                    } else {
                        slideOutHorizontally(targetOffsetX = { it }, animationSpec = motionScheme.defaultSpatialSpec()) +
                            fadeOut(animationSpec = motionScheme.defaultEffectsSpec())
                    }

                    val underlyingBlurDp = if (settings.enableBlurEffects) (predictiveBackProgress * 20).dp else 0.dp
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                if (underlyingBlurDp > 0.dp && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                    Modifier.blur(underlyingBlurDp)
                                } else Modifier
                            )
                    ) {
                        AnimatedContent(
                            targetState = settings.hasCompletedOnboarding,
                            transitionSpec = {
                                fadeIn(animationSpec = motionScheme.slowEffectsSpec()) togetherWith
                                    fadeOut(animationSpec = motionScheme.slowEffectsSpec())
                            },
                            label = "lumenOnboardingTransition"
                        ) { hasCompleted ->
                            if (!hasCompleted) {
                                val sharedDock = LocalSharedBottomDock.current
                                if (sharedDock != null) {
                                    LaunchedEffect(Unit) { sharedDock.lumenVisible = false }
                                }
                                OnboardingScreen(
                                    viewModel = viewModel,
                                    onFinish = { viewModel.setHasCompletedOnboarding(true) }
                                )
                            } else if (!useNavRail) {
                                val sharedDock = LocalSharedBottomDock.current
                                val foldersLabel = androidx.compose.ui.res.stringResource(com.reiux.lumen.R.string.nav_folders)
                                val dockVisible = settings.hasCompletedOnboarding && !showDeviceFoldersScreen && !showAccountsScreen
                                val lumenIdx = NavDestination.entries.indexOf(selectedDestination).coerceAtLeast(0)
                                val parentBackdrop = LocalGlassBackdrop.current
                                if (sharedDock != null) {
                                    LaunchedEffect(dockVisible, lumenIdx, foldersLabel) {
                                        sharedDock.lumenVisible = dockVisible
                                        sharedDock.lumenSelectedIndex = lumenIdx
                                        sharedDock.lumenSecondLabel = foldersLabel
                                        sharedDock.onSelectLumenTab = { idx ->
                                            val entries = NavDestination.entries
                                            if (idx in entries.indices) {
                                                val dest = entries[idx]
                                                com.reiux.lumen.util.LumenLogger.i("NavBar", "Selected tab: ${dest.title}")
                                                viewModel.selectDestination(dest)
                                            }
                                        }
                                    }
                                    CompositionLocalProvider(
                                        LocalGlassMenuBackdrop provides parentBackdrop
                                    ) {
                                        Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                                            AnimatedContent(
                                                targetState = selectedDestination,
                                                transitionSpec = tabTransitionSpec,
                                                label = "lumenScreenTransition",
                                                modifier = Modifier.fillMaxSize()
                                            ) { destination ->
                                                ScreenContent(destination)
                                            }
                                        }
                                    }
                                } else {
                                    val navBackdrop = if (LocalLiquidGlass.current) rememberGlassBackdrop() else null
                                    CompositionLocalProvider(
                                        LocalGlassBackdrop provides navBackdrop,
                                        LocalGlassMenuBackdrop provides navBackdrop
                                    ) {
                                        Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                                            AnimatedContent(
                                                targetState = selectedDestination,
                                                transitionSpec = tabTransitionSpec,
                                                label = "lumenScreenTransition",
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .glassSource(navBackdrop)
                                            ) { destination ->
                                                ScreenContent(destination)
                                            }
                                        }
                                    }
                                }
                            } else {
                                val sharedDock = LocalSharedBottomDock.current
                                if (sharedDock != null) {
                                    LaunchedEffect(Unit) { sharedDock.lumenVisible = false }
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(MaterialTheme.colorScheme.background)
                                ) {
                                    ExpressiveNavRail(
                                        selectedDestination = selectedDestination,
                                        onDestinationSelected = { viewModel.selectDestination(it) }
                                    )
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .windowInsetsPadding(
                                                WindowInsets.safeDrawing.only(
                                                    WindowInsetsSides.End + WindowInsetsSides.Vertical
                                                )
                                            )
                                    ) {
                                        AnimatedContent(
                                            targetState = selectedDestination,
                                            transitionSpec = tabTransitionSpec,
                                            label = "lumenRailTransition",
                                            modifier = Modifier.fillMaxSize()
                                        ) { destination ->
                                            ScreenContent(destination)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    AnimatedVisibility(visible = showDeviceFoldersScreen, enter = overlayEnter, exit = overlayExit) {
                        PredictiveBackScreenContainer(
                            enabled = showDeviceFoldersScreen && !showAccountsScreen,
                            onProgressUpdate = { predictiveBackProgress = it },
                            onDismiss = { predictiveBackProgress = 0f; showDeviceFoldersScreen = false }
                        ) {
                            DeviceFoldersScreen(
                                discoveredFolders = deviceFolders,
                                isDiscovering = isDiscoveringFolders,
                                configuredFolders = settings.folders,
                                accounts = accounts,
                                activeAccount = selectedAccount,
                                remoteAlbums = remoteAlbums,
                                onRefresh = { viewModel.discoverDeviceFolders() },
                                onBack = { predictiveBackProgress = 0f; showDeviceFoldersScreen = false },
                                onToggleDiscoveredFolder = { folder, enabled, email ->
                                    viewModel.toggleDiscoveredFolder(folder, enabled, email)
                                },
                                onAssignAlbum = { folder, mode, customName, customNick, email ->
                                    viewModel.assignAlbumToDiscoveredFolder(folder, mode, customName, customNick, email)
                                },
                                onAddCustomFolder = { viewModel.addFolder(it) },
                                onAddAlbum = { key, nick, email -> viewModel.addAlbum(key, nick, email) },
                                onRefreshAlbums = { viewModel.loadAlbums() }
                            )
                        }
                    }

                    AnimatedVisibility(visible = showAccountsScreen, enter = overlayEnter, exit = overlayExit) {
                        PredictiveBackScreenContainer(
                            enabled = showAccountsScreen,
                            onProgressUpdate = { predictiveBackProgress = it },
                            onDismiss = { predictiveBackProgress = 0f; showAccountsScreen = false }
                        ) {
                            AccountsScreen(
                                accounts = accounts,
                                selectedAccount = selectedAccount,
                                folders = settings.folders,
                                albums = remoteAlbums,
                                onSelectAccount = { viewModel.selectAccount(it) },
                                onAddAccountToken = { viewModel.addAccountWithToken(it) },
                                onAddAccountCredential = { viewModel.addAccountWithCredential(it) },
                                onUpdateDisplayName = { email, name -> viewModel.updateDisplayName(email, name) },
                                onUpdateAvatar = { email, uri -> viewModel.updateAccountAvatar(email, uri, context) },
                                onRemoveAccount = { viewModel.removeAccount(it) },
                                onClearError = { viewModel.clearAddAccountError() },
                                isAddingAccount = isAddingAccount,
                                addAccountError = addAccountError,
                                isUploading = isUploading,
                                hasAcknowledgedAccountRisk = settings.hasAcknowledgedAccountRisk,
                                onAcknowledgeRisk = { viewModel.acknowledgeAccountRisk() },
                                onBack = { predictiveBackProgress = 0f; showAccountsScreen = false }
                            )
                        }
                    }
                }
            }
        }
    }
}
