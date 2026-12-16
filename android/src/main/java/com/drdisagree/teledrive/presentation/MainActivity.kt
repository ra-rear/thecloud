package com.drdisagree.teledrive.presentation

import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.ui.graphics.toArgb
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.core.content.IntentCompat
import androidx.core.graphics.drawable.toDrawable
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.drdisagree.teledrive.core.common.AppNotifications
import com.drdisagree.teledrive.core.common.AppResult
import com.drdisagree.teledrive.core.files.PendingShare
import com.drdisagree.teledrive.core.media.PipController
import com.drdisagree.teledrive.core.transfer.MaintenanceScheduler
import com.drdisagree.teledrive.core.transfer.TransferScheduler
import com.drdisagree.teledrive.domain.model.AppTheme
import com.drdisagree.teledrive.domain.model.BackupTrigger
import com.drdisagree.teledrive.domain.model.ThemeStyle
import com.drdisagree.teledrive.domain.model.TransferSection
import com.drdisagree.teledrive.domain.repository.BackupRepository
import com.drdisagree.teledrive.domain.repository.FileRepository
import com.drdisagree.teledrive.domain.repository.SettingsRepository
import com.drdisagree.teledrive.domain.repository.TransferRepository
import com.drdisagree.teledrive.presentation.files.FolderPickerHost
import com.drdisagree.teledrive.presentation.platform.ProvidePlatformActions
import com.drdisagree.teledrive.presentation.platform.ProvideTvFocus
import com.drdisagree.teledrive.presentation.components.ConfirmDialog
import com.drdisagree.teledrive.presentation.copy.CopyToTeleDriveController
import com.drdisagree.teledrive.presentation.copy.LocalCopyToTeleDrive
import com.drdisagree.teledrive.presentation.navigation.Route
import com.drdisagree.teledrive.presentation.transfer.GPhotosCopyRequest
import com.drdisagree.teledrive.presentation.transfer.GPhotosTransferHolder
import com.drdisagree.teledrive.presentation.theme.TeleDriveTheme
import com.drdisagree.teledrive.presentation.theme.systemDarkTheme
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.copy_confirm_cancel_action
import com.drdisagree.teledrive.resources.copy_confirm_cancel_all_message
import com.drdisagree.teledrive.resources.copy_confirm_cancel_all_title
import com.drdisagree.teledrive.resources.copy_folder_picker_confirm
import com.drdisagree.teledrive.resources.copy_folder_picker_title
import com.drdisagree.teledrive.resources.copy_not_started_toast
import com.drdisagree.teledrive.resources.copy_started_toast
import com.drdisagree.teledrive.resources.copy_to_teledrive_label
import com.drdisagree.teledrive.resources.copy_preparing
import org.jetbrains.compose.resources.stringResource
import com.reiux.lumen.LumenEngine
import com.reiux.lumen.LumenWorkspaceHost
import com.reiux.lumen.ui.screens.LocalGPhotosVideoPlayer
import com.reiux.lumen.ui.screens.LocalGPhotosZoomableImage
import com.drdisagree.teledrive.presentation.preview.GPhotosExoVideoPlayer
import com.drdisagree.teledrive.presentation.preview.ZoomableImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.android.ext.android.inject

class MainActivity : androidx.fragment.app.FragmentActivity() {

    private val settingsRepository: SettingsRepository by inject()
    private val pipController: PipController by inject()
    private val backupRepository: BackupRepository by inject()
    private val maintenanceScheduler: MaintenanceScheduler by inject()
    private val fileRepository: FileRepository by inject()


    /**
     * The launch theme can only name a static color, so the window is repainted with the theme's
     * color to hide the seam.
     */
    private fun applyWindowBackground(pureBlack: Boolean = false, appTheme: AppTheme = AppTheme.SYSTEM) {
        val nightMode = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        val dark = when (appTheme) {
            AppTheme.DARK -> true
            AppTheme.LIGHT -> false
            AppTheme.SYSTEM -> nightMode == Configuration.UI_MODE_NIGHT_YES
        }
        if (dark && pureBlack) {
            window.setBackgroundDrawable(Color.BLACK.toDrawable())
            return
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            val fallbackColor = if (dark) 0xFF0E1015.toInt() else 0xFFFBF9FE.toInt()
            window.setBackgroundDrawable(fallbackColor.toDrawable())
            return
        }
        val scheme = if (dark) dynamicDarkColorScheme(this) else dynamicLightColorScheme(this)
        window.setBackgroundDrawable(scheme.background.toArgb().toDrawable())
    }

    private fun observeWindowTheme() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                settingsRepository.preferences
                    .map { it.pureBlack to it.theme }
                    .distinctUntilChanged()
                    .collect { (pureBlack, theme) ->
                        applyWindowBackground(pureBlack, theme)
                    }
            }
        }
    }

    /** Screenshot/screen-recording protection whenever App lock or Block screenshots is on. */
    private fun observeScreenshotProtection() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                settingsRepository.preferences
                    .map { it.appLockEnabled || it.blockScreenCapture }
                    .distinctUntilChanged()
                    .collect { locked ->
                        if (locked) {
                            window.setFlags(
                                android.view.WindowManager.LayoutParams.FLAG_SECURE,
                                android.view.WindowManager.LayoutParams.FLAG_SECURE
                            )
                        } else {
                            window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
                        }
                        pipController.setSecureWindow(locked)
                    }
            }
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        pipController.enter(this)
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        pipController.onModeChanged(isInPictureInPictureMode)
    }

    private val pendingShare: PendingShare by inject()
    private val transferRepository: TransferRepository by inject()
    private val transferScheduler: TransferScheduler by inject()

    private val destination = MutableStateFlow<String?>(null)
    private val requestedWorkspace = MutableStateFlow<AppWorkspace?>(null)
    private val gphotosShareUris = MutableStateFlow<List<Uri>>(emptyList())
    private val lumenShortcutAction = MutableStateFlow<String?>(null)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        val targetComponent = intent?.component?.className.orEmpty()
        if (intent?.getStringExtra(LumenEngine.EXTRA_WORKSPACE) == LumenEngine.WORKSPACE_LUMEN) {
            requestedWorkspace.value = AppWorkspace.LUMEN
        }
        val extraAction = intent?.getStringExtra("action")
        val internalToken = intent?.getStringExtra("internal_token")
        if ((extraAction == "shortcut_sync" || extraAction == "shortcut_pick") &&
            LumenEngine.get(this).settingsRepository.isValidInternalLaunchToken(internalToken)
        ) {
            requestedWorkspace.value = AppWorkspace.LUMEN
            lumenShortcutAction.value = extraAction
        }
        val shared = sharedUris(intent)
        if (targetComponent.endsWith("ShareToGPhotosActivity") && shared.isNotEmpty()) {
            requestedWorkspace.value = AppWorkspace.LUMEN
            gphotosShareUris.value = shared
            return
        }
        val sharedText = intent?.takeIf { it.action == Intent.ACTION_SEND }
            ?.getStringExtra(Intent.EXTRA_TEXT)
        pendingShare.offer(shared.map { it.toString() })
        pendingShare.offerText(sharedText)
        if (shared.isNotEmpty()) {
            requestedWorkspace.value = AppWorkspace.TELEDRIVE
        }
        destination.value = when {
            shared.isNotEmpty() -> AppNotifications.DESTINATION_FILES
            !sharedText.isNullOrBlank() -> AppNotifications.DESTINATION_NOTE
            else -> destinationOf(intent)
        }
    }

    private fun sharedUris(intent: Intent?): List<Uri> = when (intent?.action) {
        Intent.ACTION_SEND ->
            listOfNotNull(
                IntentCompat.getParcelableExtra(
                    intent,
                    Intent.EXTRA_STREAM,
                    Uri::class.java
                )
            )

        Intent.ACTION_SEND_MULTIPLE ->
            IntentCompat.getParcelableArrayListExtra(
                intent,
                Intent.EXTRA_STREAM,
                Uri::class.java
            ).orEmpty()

        else -> emptyList()
    }

    private fun destinationOf(intent: Intent?): String? = intent
        ?.takeIf { it.action == AppNotifications.ACTION_OPEN_DESTINATION }
        ?.getStringExtra(AppNotifications.EXTRA_DESTINATION)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        applyWindowBackground()
        observeWindowTheme()
        observeScreenshotProtection()
        handleIntent(intent)
        setContent {
            val lumenEngine = remember { LumenEngine.get(applicationContext) }
            val lumenLiveStatus by lumenEngine.liveStatus.collectAsStateWithLifecycle()
            val lumenSettings by remember { lumenEngine.settingsRepository.settings }
                .collectAsStateWithLifecycle()
            val tdPrefs by remember { settingsRepository.preferences }
                .collectAsStateWithLifecycle(initialValue = null)
            val tdActiveTransfers by remember {
                transferRepository.observeSection(TransferSection.ACTIVE, 100)
            }.collectAsStateWithLifecycle(initialValue = emptyList())
            val tdPausedCount by remember {
                transferRepository.observeSectionCount(TransferSection.PAUSED)
            }.collectAsStateWithLifecycle(initialValue = 0)
            val reqWorkspace by requestedWorkspace.collectAsStateWithLifecycle()
            val pendingLumenAction by lumenShortcutAction.collectAsStateWithLifecycle()
            val pendingGPhotosShares by gphotosShareUris.collectAsStateWithLifecycle()
            val scope = rememberCoroutineScope()
            val gphotosTransfer = remember {
                GPhotosTransferHolder.get(
                    context = applicationContext,
                    webClient = lumenEngine.photosWebClient,
                    accountRepository = lumenEngine.accountRepository,
                    fileRepository = fileRepository,
                    transferRepository = transferRepository
                )
            }
            val copyState by gphotosTransfer.state.collectAsStateWithLifecycle()
            var copyRequest by remember { mutableStateOf<GPhotosCopyRequest?>(null) }
            var openCopyHistory by remember { mutableStateOf(false) }
            var confirmCancelCopy by remember { mutableStateOf(false) }
            val copyController = remember(gphotosTransfer) {
                CopyToTeleDriveController(
                    state = gphotosTransfer.state,
                    onToggleDownloadPause = gphotosTransfer::toggleDownloadPause,
                    onToggleUploadPause = gphotosTransfer::toggleUploadPause,
                    onCancelDownloads = gphotosTransfer::cancelDownloads,
                    onCancelUploads = gphotosTransfer::cancelUploads,
                    onToggleAllPause = gphotosTransfer::toggleAllPause,
                    onCancelAll = gphotosTransfer::cancelAll,
                    onToggleItemPause = gphotosTransfer::toggleItemPause,
                    onCancelItem = gphotosTransfer::cancelItem
                )
            }

            ProvideTvFocus {
                ProvidePlatformActions {
                    CompositionLocalProvider(LocalCopyToTeleDrive provides copyController) {
                        TeleDriveApp(
                            pendingShare = pendingShare,
                            notificationDestination = destination.collectAsStateWithLifecycle().value,
                            onDestinationHandled = { destination.value = null },
                            requestedWorkspace = reqWorkspace,
                            onWorkspaceRequestHandled = { requestedWorkspace.value = null },
                            requestedRoute = if (openCopyHistory) Route.CopyHistory else null,
                            onRouteRequestHandled = { openCopyHistory = false },
                            teledriveActiveUpload = tdActiveTransfers.isNotEmpty(),
                            lumenActiveUpload = lumenLiveStatus?.isActive == true,
                            teledriveAutoBackupEnabled = tdPrefs?.autoBackupEnabled == true,
                            lumenAutoBackupEnabled = lumenSettings.autoBackupEnabled,
                            onSyncTeleDrive = {
                                scope.launch(Dispatchers.IO) {
                                    val nextEnabled = !(settingsRepository.preferences.first().autoBackupEnabled)
                                    settingsRepository.update { it.copy(autoBackupEnabled = nextEnabled) }
                                    val prefs = settingsRepository.preferences.first()
                                    maintenanceScheduler.scheduleAll(
                                        backupEnabled = prefs.autoBackupEnabled && prefs.backupIntervalHours > 0,
                                        backupIntervalHours = prefs.backupIntervalHours,
                                        wifiOnly = prefs.backupWifiOnly,
                                        chargingOnly = prefs.backupChargingOnly,
                                        instantBackup = prefs.instantBackupEnabled,
                                        updateChecks = false
                                    )
                                    if (nextEnabled) {
                                        backupRepository.syncActiveSessionWithSelection()
                                        backupRepository.startBackup(BackupTrigger.MANUAL)
                                    }
                                    withContext(Dispatchers.Main) {
                                        val msg = if (nextEnabled) {
                                            "Auto Backup enabled (TeleDrive)"
                                        } else {
                                            "Auto Backup disabled (TeleDrive)"
                                        }
                                        Toast.makeText(this@MainActivity, msg, Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            onSyncLumen = {
                                val nextEnabled = !lumenEngine.settingsRepository.settings.value.autoBackupEnabled
                                lumenEngine.settingsRepository.updateAutoBackup(nextEnabled)
                                if (nextEnabled) {
                                    val started = lumenEngine.triggerManualSync()
                                    val msg = if (started) {
                                        "Auto Backup enabled (G-photos)"
                                    } else {
                                        "Auto Backup enabled — add a Google account in G-photos"
                                    }
                                    Toast.makeText(this@MainActivity, msg, Toast.LENGTH_SHORT).show()
                                } else {
                                    com.reiux.lumen.service.MediaContentJobService.cancelMediaWatcher(applicationContext)
                                    Toast.makeText(this@MainActivity, "Auto Backup disabled (G-photos)", Toast.LENGTH_SHORT).show()
                                }
                            },
                            liveAlertPill = { activeWorkspace, onSwitchWorkspace ->
                                val copyChannel = if (copyState.active) {
                                    LiveIslandChannel(
                                        id = AppWorkspace.LUMEN,
                                        label = stringResource(Res.string.copy_to_teledrive_label),
                                        fileName = copyState.currentName
                                            ?: stringResource(Res.string.copy_preparing),
                                        subtitle = buildString {
                                            append("${copyState.percent}%")
                                            append(" • ${copyState.finished}/${copyState.total}")
                                            append(" • ${copyState.left} left")
                                            if (copyState.paused) append(" • Paused")
                                        },
                                        percent = copyState.percent,
                                        isPaused = copyState.paused,
                                        accent = MaterialTheme.colorScheme.tertiary,
                                        icon = Icons.Rounded.CloudUpload,
                                        onPauseToggle = gphotosTransfer::toggleAllPause,
                                        onCancel = { confirmCancelCopy = true },
                                        onOpenDetails = {
                                            requestedWorkspace.value = AppWorkspace.TELEDRIVE
                                            openCopyHistory = true
                                        }
                                    )
                                } else {
                                    null
                                }
                                UnifiedLiveIsland(
                                    activeWorkspace = activeWorkspace,
                                    onSwitchWorkspace = onSwitchWorkspace,
                                    teledriveTransfers = tdActiveTransfers,
                                    teledrivePausedCount = tdPausedCount,
                                    lumenStatus = lumenLiveStatus,
                                    onPauseTeledrive = {
                                        scope.launch(Dispatchers.IO) { transferRepository.pauseAll() }
                                    },
                                    onResumeTeledrive = {
                                        scope.launch(Dispatchers.IO) {
                                            transferRepository.resumeAll()
                                            val allowMetered = settingsRepository.preferences.first().allowMeteredTransfers
                                            transferScheduler.kick(allowMetered)
                                        }
                                    },
                                    onCancelTeledrive = {
                                        scope.launch(Dispatchers.IO) { transferRepository.cancelAll() }
                                    },
                                    onPauseLumen = { lumenEngine.pauseUploads() },
                                    onResumeLumen = { lumenEngine.resumeUploads() },
                                    onCancelLumen = { lumenEngine.cancelUploads() },
                                    extraChannels = listOfNotNull(copyChannel)
                                )
                            },
                            lumenContent = {
                                CompositionLocalProvider(
                                    LocalGPhotosVideoPlayer provides { req, mod ->
                                        val client = remember(req.accountEmail) {
                                            req.accountEmail?.let { lumenEngine.photosWebClient.httpClientFor(it) }
                                        }
                                        GPhotosExoVideoPlayer(
                                            streamUrls = req.streamUrls,
                                            okHttpClient = client,
                                            thumbnailUrl = req.thumbnailUrl,
                                            imageLoader = req.imageLoader,
                                            isActivePage = req.isActivePage,
                                            chromeVisible = req.chromeVisible,
                                            onChromeVisibleChange = req.onChromeVisibleChange,
                                            availableQualities = req.availableQualities,
                                            selectedQuality = req.selectedQuality,
                                            onSelectQuality = req.onSelectQuality,
                                            onRetryStream = req.onRetryStream,
                                            onResolveFallbackUrls = req.onResolveFallbackUrls,
                                            modifier = mod
                                        )
                                    },
                                    LocalGPhotosZoomableImage provides { url, desc, imgLoader, onTap, onSwipeUp, onZoomedChanged, mod ->
                                        ZoomableImage(
                                            model = url,
                                            contentDescription = desc,
                                            imageLoader = imgLoader,
                                            onTap = onTap,
                                            onSwipeUp = onSwipeUp,
                                            onZoomedChanged = onZoomedChanged,
                                            modifier = mod
                                        )
                                    }
                                ) {
                                    LumenWorkspaceHost(
                                        pendingAction = pendingLumenAction,
                                        onActionConsumed = { lumenShortcutAction.value = null },
                                        incomingShareUris = pendingGPhotosShares,
                                        onIncomingShareConsumed = { gphotosShareUris.value = emptyList() },
                                        onCopyToTeleDrive = { items, album ->
                                            copyRequest = GPhotosCopyRequest(items, album)
                                        }
                                    )
                                }
                            }
                        )

                    val startedText = stringResource(Res.string.copy_started_toast)
                    val notStartedText = stringResource(Res.string.copy_not_started_toast)
                    val copyDarkTheme = when (tdPrefs?.theme ?: AppTheme.SYSTEM) {
                        AppTheme.LIGHT -> false
                        AppTheme.DARK -> true
                        AppTheme.SYSTEM -> systemDarkTheme()
                    }
                    TeleDriveTheme(
                        darkTheme = copyDarkTheme,
                        themeColor = tdPrefs?.themeColor,
                        themeStyle = tdPrefs?.themeStyle ?: ThemeStyle.VIBRANT,
                        pureBlack = tdPrefs?.pureBlack ?: false,
                        colorOsMode = tdPrefs?.colorOsMode ?: false
                    ) {
                        if (confirmCancelCopy) {
                            ConfirmDialog(
                                title = stringResource(Res.string.copy_confirm_cancel_all_title),
                                message = stringResource(Res.string.copy_confirm_cancel_all_message),
                                confirmLabel = stringResource(Res.string.copy_confirm_cancel_action),
                                destructive = true,
                                onConfirm = {
                                    confirmCancelCopy = false
                                    gphotosTransfer.cancelAll()
                                },
                                onDismiss = { confirmCancelCopy = false }
                            )
                        }
                        copyRequest?.let { request ->
                            FolderPickerHost(
                                title = stringResource(Res.string.copy_folder_picker_title),
                                confirmLabel = stringResource(Res.string.copy_folder_picker_confirm),
                                loadChildren = { parentId ->
                                    fileRepository.observeFolders(
                                        parentId,
                                        showHidden = true,
                                        showArchived = true
                                    ).first()
                                },
                                createFolder = { parentId, name ->
                                    fileRepository.createFolder(parentId, name) is AppResult.Success
                                },
                                onConfirm = { folderId ->
                                    val started = gphotosTransfer.start(
                                        request.items,
                                        request.album,
                                        folderId
                                    )
                                    copyRequest = null
                                    Toast.makeText(
                                        this@MainActivity,
                                        if (started) startedText else notStartedText,
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                onDismiss = { copyRequest = null }
                            )
                        }
                    }
                    }
                }
            }
        }
    }
}
