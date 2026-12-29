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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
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
import com.drdisagree.teledrive.core.transfer.TransferLiveAlert
import com.drdisagree.teledrive.core.transfer.TransferCardKind
import com.drdisagree.teledrive.domain.model.AppTheme
import com.drdisagree.teledrive.domain.model.BackupTrigger
import com.drdisagree.teledrive.domain.model.TransferSection
import com.drdisagree.teledrive.domain.repository.BackupRepository
import com.drdisagree.teledrive.domain.repository.FileRepository
import com.drdisagree.teledrive.domain.model.TransferType
import com.drdisagree.teledrive.domain.repository.SettingsRepository
import com.drdisagree.teledrive.domain.repository.TransferRepository
import com.drdisagree.teledrive.presentation.copy.GPhotosCopyController
import com.drdisagree.teledrive.presentation.copy.GPhotosUploadController
import com.drdisagree.teledrive.presentation.copy.LocalGPhotosCopy
import com.drdisagree.teledrive.presentation.copy.LocalGPhotosDownload
import com.drdisagree.teledrive.presentation.copy.LocalGPhotosUpload
import com.drdisagree.teledrive.presentation.copy.UploadToGPhotosRequest
import com.drdisagree.teledrive.presentation.components.ConfirmDialog
import com.drdisagree.teledrive.presentation.components.glass.GlassAlertDialog
import com.drdisagree.teledrive.presentation.files.FolderPickerHost
import com.drdisagree.teledrive.presentation.transfer.GPhotosCopyHolder
import com.drdisagree.teledrive.presentation.transfer.GPhotosCopyRequest
import com.drdisagree.teledrive.presentation.transfer.GPhotosCopyService
import com.drdisagree.teledrive.presentation.transfer.GPhotosUploadHolder
import com.reiux.lumen.ui.components.AccountAvatar
import com.drdisagree.teledrive.presentation.platform.ProvidePlatformActions
import com.drdisagree.teledrive.presentation.platform.ProvideTvFocus
import com.reiux.lumen.LumenDownloadTracker
import com.reiux.lumen.LumenEngine
import com.reiux.lumen.LumenWorkspaceHost
import com.reiux.lumen.service.UploadForegroundService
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


    /**
     * Asks the window manager for the highest-refresh display mode at the current
     * resolution (90/120 Hz on capable panels) so scrolling and transitions present at
     * panel rate instead of the system default (often 60 Hz). No-op on single-mode
     * displays; the system may still down-clock when the device decides (battery saver).
     */
    private fun applyHighestRefreshRate() {
        runCatching {
            val display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                display
            } else {
                @Suppress("DEPRECATION")
                windowManager.defaultDisplay
            } ?: return
            val mode = display.mode ?: return
            val best = display.supportedModes
                .filter { it.physicalWidth == mode.physicalWidth && it.physicalHeight == mode.physicalHeight }
                .maxByOrNull { it.refreshRate }
                ?: return
            if (best.modeId != mode.modeId && best.refreshRate > mode.refreshRate) {
                val attrs = window.attributes
                attrs.preferredDisplayModeId = best.modeId
                window.attributes = attrs
            }
        }
    }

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
    private val fileRepository: FileRepository by inject()

    /** Keeps the copy alive in the background while it runs. */
    private fun startCopyService() {
        androidx.core.content.ContextCompat.startForegroundService(
            this,
            Intent(this, GPhotosCopyService::class.java)
        )
    }

    private val destination = MutableStateFlow<String?>(null)
    private val requestedWorkspace = MutableStateFlow<AppWorkspace?>(null)
    private val gphotosShareUris = MutableStateFlow<List<Uri>>(emptyList())
    private val lumenShortcutAction = MutableStateFlow<String?>(null)
    private val pendingCancelConfirm = MutableStateFlow<String?>(null)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        val action = intent?.action
        when (action) {
            AppNotifications.ACTION_CONFIRM_CANCEL -> pendingCancelConfirm.value =
                intent.getStringExtra(AppNotifications.EXTRA_CANCEL_TARGET)
                    ?: AppNotifications.CANCEL_TARGET_TRANSFERS

            UploadForegroundService.ACTION_CONFIRM_CANCEL_UPLOADS ->
                pendingCancelConfirm.value = AppNotifications.CANCEL_TARGET_LUMEN

            else -> if (action == "${packageName}.CONFIRM_CANCEL") {
                pendingCancelConfirm.value = intent.getStringExtra("cancel_target")
                    ?: AppNotifications.CANCEL_TARGET_TRANSFERS
            }
        }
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
        if (Build.VERSION.SDK_INT in Build.VERSION_CODES.Q..Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            @Suppress("DEPRECATION")
            window.isStatusBarContrastEnforced = false
            window.isNavigationBarContrastEnforced = false
        }
        applyWindowBackground()
        observeWindowTheme()
        observeScreenshotProtection()
        applyHighestRefreshRate()
        handleIntent(intent)
        setContent {
            val lumenEngine = remember { LumenEngine.get(applicationContext) }
            val lumenLiveStatus by lumenEngine.liveStatus.collectAsStateWithLifecycle()
            val lumenDownloadStatus by LumenDownloadTracker.status.collectAsStateWithLifecycle()
            val lumenSettings by remember { lumenEngine.settingsRepository.settings }
                .collectAsStateWithLifecycle()
            val tdPrefs by remember { settingsRepository.preferences }
                .collectAsStateWithLifecycle(initialValue = null)
            val tdActiveTransfers by remember {
                transferRepository.observeSection(TransferSection.ACTIVE, 100)
            }.collectAsStateWithLifecycle(initialValue = emptyList())
            val tdPausedTransfers by remember {
                transferRepository.observeSection(TransferSection.PAUSED, 100)
            }.collectAsStateWithLifecycle(initialValue = emptyList())
            // Reading list identity at the root made every Room progress tick recompose the
            // whole setContent tree. Derive the two booleans TeleDriveApp actually needs so
            // the root scope only invalidates when a flag flips. The full lists are still
            // passed to the top activity pills inside their lambda, read in their scope.
            val teledriveActiveUpload by remember {
                derivedStateOf {
                    val copyEngine = GPhotosCopyHolder.current()
                    val uploadEngine = GPhotosUploadHolder.current()
                    tdActiveTransfers.any {
                        copyEngine?.isInternalTransfer(it.id) != true &&
                            uploadEngine?.isInternalTransfer(it.id) != true
                    }
                }
            }
            val lumenActiveUpload by remember {
                derivedStateOf { lumenLiveStatus?.isActive == true }
            }
            val reqWorkspace by requestedWorkspace.collectAsStateWithLifecycle()
            val pendingLumenAction by lumenShortcutAction.collectAsStateWithLifecycle()
            val pendingGPhotosShares by gphotosShareUris.collectAsStateWithLifecycle()
            val scope = rememberCoroutineScope()

            val gphotosCopy = remember {
                GPhotosCopyHolder.get(
                    context = applicationContext,
                    webClient = lumenEngine.photosWebClient,
                    accountRepository = lumenEngine.accountRepository,
                    fileRepository = fileRepository,
                    transferRepository = transferRepository,
                    transferScheduler = transferScheduler,
                    settingsRepository = settingsRepository
                )
            }
            val copyController = remember(gphotosCopy) {
                GPhotosCopyController(
                    state = gphotosCopy.state,
                    onPauseResume = {
                        if (gphotosCopy.isRunning) {
                            gphotosCopy.togglePause()
                        } else if (gphotosCopy.resume()) {
                            startCopyService()
                        }
                    },
                    onResume = {
                        if (gphotosCopy.resume()) startCopyService()
                    },
                    onCancel = gphotosCopy::cancel,
                    onCancelItem = gphotosCopy::cancelItem,
                    onRetryFailed = {
                        if (gphotosCopy.retryFailed()) startCopyService()
                    },
                    onDismissRun = gphotosCopy::dismissRun,
                    onClearHistory = gphotosCopy::clearHistory,
                    onPauseResumeItem = gphotosCopy::togglePauseItem,
                    internalTransferIds = gphotosCopy.internalTransferIdsFlow
                )
            }
            var copyRequest by remember { mutableStateOf<GPhotosCopyRequest?>(null) }
            var uploadRequest by remember { mutableStateOf<UploadToGPhotosRequest?>(null) }
            var confirmCancelTransfers by remember { mutableStateOf(false) }
            var confirmCancelTransferUpload by remember { mutableStateOf(false) }
            var confirmCancelTransferDownload by remember { mutableStateOf(false) }
            var confirmCancelLumen by remember { mutableStateOf(false) }
            var confirmCancelGPhotosDownload by remember { mutableStateOf(false) }
            var confirmCancelGPhotosCopy by remember { mutableStateOf(false) }
            var confirmCancelGPhotosUploadCopy by remember { mutableStateOf(false) }
            val pendingCancel by pendingCancelConfirm.collectAsStateWithLifecycle()
            LaunchedEffect(pendingCancel) {
                when (pendingCancel) {
                    AppNotifications.CANCEL_TARGET_TRANSFERS -> confirmCancelTransfers = true
                    AppNotifications.CANCEL_TARGET_TRANSFER_UPLOAD -> confirmCancelTransferUpload = true
                    AppNotifications.CANCEL_TARGET_TRANSFER_DOWNLOAD -> confirmCancelTransferDownload = true
                    AppNotifications.CANCEL_TARGET_LUMEN -> confirmCancelLumen = true
                    AppNotifications.CANCEL_TARGET_GPHOTOS_DOWNLOAD -> confirmCancelGPhotosDownload = true
                    AppNotifications.CANCEL_TARGET_GPHOTOS_COPY -> confirmCancelGPhotosCopy = true
                    AppNotifications.CANCEL_TARGET_GPHOTOS_UPLOAD_COPY -> confirmCancelGPhotosUploadCopy = true
                }
                if (pendingCancel != null) pendingCancelConfirm.value = null
            }
            val folderNames = remember { mutableStateMapOf<String, String>() }
            val gphotosUpload = remember {
                GPhotosUploadHolder.get(
                    context = applicationContext,
                    accountRepository = lumenEngine.accountRepository,
                    uploadRepository = lumenEngine.uploadRepository,
                    transferRepository = transferRepository,
                    fileRepository = fileRepository,
                    transferScheduler = transferScheduler,
                    settingsRepository = settingsRepository
                )
            }
            val uploadStatusController = remember(gphotosUpload) {
                GPhotosCopyController(
                    state = gphotosUpload.state,
                    onPauseResume = gphotosUpload::togglePause,
                    onResume = {},
                    onCancel = gphotosUpload::cancel,
                    onCancelItem = gphotosUpload::cancelItem,
                    onRetryFailed = { gphotosUpload.retryFailed() },
                    onDismissRun = gphotosUpload::dismissRun,
                    onClearHistory = gphotosUpload::clearHistory,
                    onPauseResumeItem = gphotosUpload::togglePauseItem,
                    internalTransferIds = gphotosUpload.internalTransferIdsFlow
                )
            }
            val uploadController = remember(gphotosUpload, uploadStatusController) {
                GPhotosUploadController(
                    onRequestUpload = { request -> uploadRequest = request },
                    status = uploadStatusController
                )
            }
            val downloadRepo = lumenEngine.downloadRepository
            val downloadController = remember(downloadRepo) {
                GPhotosCopyController(
                    state = downloadRepo.state,
                    onPauseResume = downloadRepo::togglePause,
                    onResume = {},
                    onCancel = downloadRepo::cancel,
                    onCancelItem = downloadRepo::cancelItem,
                    onRetryFailed = { downloadRepo.retryFailed() },
                    onDismissRun = downloadRepo::dismissRun,
                    onClearHistory = downloadRepo::clearHistory,
                    onPauseResumeItem = downloadRepo::togglePauseItem
                )
            }

            val copyUi by gphotosCopy.state.collectAsStateWithLifecycle()
            val uploadCopyUi by gphotosUpload.state.collectAsStateWithLifecycle()

            // Crash report from a previous run, if any: shown once (Copy / Share file /
            // Dismiss) from overlayContent below and consumed by whichever action is taken.
            var pendingCrashFile by remember {
                mutableStateOf(
                    com.reiux.lumen.util.CrashLogManager.pendingCrashFile(applicationContext)
                )
            }
            var showSupportPrompt by remember {
                mutableStateOf(TelegramSupportPromptPrefs.shouldShow(applicationContext))
            }

            ProvideTvFocus {
                ProvidePlatformActions {
                    CompositionLocalProvider(
                        LocalGPhotosCopy provides copyController,
                        LocalGPhotosUpload provides uploadController,
                        LocalGPhotosDownload provides downloadController
                    ) {
                    TeleDriveApp(
                        pendingShare = pendingShare,
                        notificationDestination = destination.collectAsStateWithLifecycle().value,
                        onDestinationHandled = { destination.value = null },
                        requestedWorkspace = reqWorkspace,
                        onWorkspaceRequestHandled = { requestedWorkspace.value = null },
                        teledriveActiveUpload = teledriveActiveUpload,
                        lumenActiveUpload = lumenActiveUpload,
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
                                    backupRepository.syncActiveSessionsWithSelection()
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
                        onWorkspaceChanged = { workspace ->
                            if (workspace == AppWorkspace.TELEDRIVE) {
                                lumenEngine.trimGPhotosImageCacheHalf()
                            } else {
                                coil3.SingletonImageLoader.get(applicationContext).memoryCache?.let { cache ->
                                    cache.trimToSize(cache.maxSize / 2)
                                }
                            }
                        },
                        liveAlertPill = { _, _, onOpenBackupActivity ->
                            val visibleTdActive = tdActiveTransfers.filterNot {
                                gphotosCopy.isInternalTransfer(it.id) || gphotosUpload.isInternalTransfer(it.id)
                            }
                            val visibleTdPaused = tdPausedTransfers.filterNot {
                                gphotosCopy.isInternalTransfer(it.id) || gphotosUpload.isInternalTransfer(it.id)
                            }
                            TopActivityPills(
                                teledriveTransfers = visibleTdActive,
                                teledrivePausedTransfers = visibleTdPaused,
                                lumenStatus = lumenLiveStatus,
                                lumenDownloadStatus = lumenDownloadStatus,
                                gphotosCopyRun = copyUi.run,
                                gphotosUploadCopyRun = uploadCopyUi.run,
                                onOpenBackupActivity = onOpenBackupActivity
                            )
                        },
                        lumenContent = { openLumenBackupNonce, onConsumedLumenBackupActivity ->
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
                                    },
                                    openBackupActivityNonce = openLumenBackupNonce,
                                    onConsumedOpenBackupActivity = onConsumedLumenBackupActivity
                                )
                            }
                        },
                        overlayContent = {
                            pendingCrashFile?.let { crashFile ->
                                CrashReportDialog(
                                    file = crashFile,
                                    onConsumed = { pendingCrashFile = null }
                                )
                            } ?: if (showSupportPrompt) {
                                TelegramSupportUpdateDialog(
                                    onDismiss = { showSupportPrompt = false }
                                )
                            } else Unit
                            copyRequest?.let { request ->
                                FolderPickerHost(
                                    title = "Copy to TeleDrive",
                                    confirmLabel = "Copy here",
                                    loadChildren = { parentId ->
                                        fileRepository.observeFolders(
                                            parentId,
                                            showHidden = true,
                                            showArchived = true
                                        ).first().also { folders ->
                                            folders.forEach { folder ->
                                                folderNames[folder.id] = folder.name
                                            }
                                        }
                                    },
                                    createFolder = { parentId, name ->
                                        fileRepository.createFolder(parentId, name) is AppResult.Success
                                    },
                                    onConfirm = { folderId ->
                                        val started = gphotosCopy.start(
                                            request = request,
                                            targetFolderId = folderId,
                                            targetFolderName = folderId?.let { folderNames[it] } ?: "My Drive"
                                        )
                                        copyRequest = null
                                        if (started) startCopyService()
                                        Toast.makeText(
                                            this@MainActivity,
                                            if (started) "Copy started" else "Copy could not be started",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    },
                                    onDismiss = { copyRequest = null }
                                )
                            }
                            uploadRequest?.let { request ->
                                val accounts = lumenEngine.accountRepository.accounts
                                    .collectAsStateWithLifecycle().value
                                GlassAlertDialog(
                                    onDismissRequest = { uploadRequest = null },
                                    title = { Text("Copy to G-photos") },
                                    text = {
                                        Column {
                                            Text(
                                                text = "Choose the Google account to upload to. Files go to the main G-photos library.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(bottom = 8.dp)
                                            )
                                            if (accounts.isEmpty()) {
                                                Text(
                                                    text = "No Google account is signed in. Add one in the G-photos workspace first.",
                                                    style = MaterialTheme.typography.bodyMedium
                                                )
                                            }
                                            accounts.forEach { acc ->
                                                val display = acc.displayName
                                                    ?.takeIf { it.isNotBlank() && it != "null" }
                                                    ?: acc.email.substringBefore("@")
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .clickable {
                                                            uploadRequest = null
                                                            lumenEngine.accountRepository.selectAccount(acc.email)
                                                            val started = gphotosUpload.start(request, null, null)
                                                            Toast.makeText(
                                                                this@MainActivity,
                                                                if (started) {
                                                                    "Uploading to ${acc.email}"
                                                                } else {
                                                                    "Could not start sending to G-photos"
                                                                },
                                                                Toast.LENGTH_SHORT
                                                            ).show()
                                                        }
                                                        .padding(horizontal = 8.dp, vertical = 10.dp)
                                                ) {
                                                    AccountAvatar(account = acc, size = 34.dp)
                                                    Column(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .padding(start = 12.dp)
                                                    ) {
                                                        Text(
                                                            text = display,
                                                            style = MaterialTheme.typography.titleSmall,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            text = acc.email,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    },
                                    confirmButton = {
                                        TextButton(onClick = { uploadRequest = null }) {
                                            Text("Close")
                                        }
                                    }
                                )
                            }
                            if (confirmCancelTransfers) {
                                ConfirmDialog(
                                    title = "Cancel transfers?",
                                    message = "All queued, running and paused TeleDrive transfers will be cancelled.",
                                    confirmLabel = "Cancel all",
                                    destructive = true,
                                    onConfirm = {
                                        confirmCancelTransfers = false
                                        GPhotosCopyHolder.current()
                                            ?.takeIf { it.isRunning }
                                            ?.cancel()
                                        GPhotosUploadHolder.current()
                                            ?.takeIf { it.isRunning }
                                            ?.cancel()
                                        TransferLiveAlert.cancelAllStandalone(applicationContext)
                                        scope.launch(Dispatchers.IO) { transferRepository.cancelAll() }
                                    },
                                    onDismiss = { confirmCancelTransfers = false }
                                )
                            }
                            if (confirmCancelTransferUpload) {
                                ConfirmDialog(
                                    title = "Cancel uploads?",
                                    message = "Queued and running TeleDrive uploads will be cancelled.",
                                    confirmLabel = "Cancel uploads",
                                    destructive = true,
                                    onConfirm = {
                                        confirmCancelTransferUpload = false
                                        scope.launch {
                                            transferRepository.cancelByTypes(
                                                setOf(TransferType.UPLOAD, TransferType.BACKUP),
                                                TransferLiveAlert.internalTransferIds()
                                            )
                                            TransferLiveAlert.cancelStandalone(
                                                applicationContext,
                                                TransferCardKind.UPLOAD
                                            )
                                        }
                                    },
                                    onDismiss = { confirmCancelTransferUpload = false }
                                )
                            }
                            if (confirmCancelTransferDownload) {
                                ConfirmDialog(
                                    title = "Cancel downloads?",
                                    message = "Queued and running TeleDrive downloads will be cancelled.",
                                    confirmLabel = "Cancel downloads",
                                    destructive = true,
                                    onConfirm = {
                                        confirmCancelTransferDownload = false
                                        scope.launch {
                                            transferRepository.cancelByTypes(
                                                setOf(TransferType.DOWNLOAD, TransferType.RESTORE),
                                                TransferLiveAlert.internalTransferIds()
                                            )
                                            TransferLiveAlert.cancelStandalone(
                                                applicationContext,
                                                TransferCardKind.DOWNLOAD
                                            )
                                        }
                                    },
                                    onDismiss = { confirmCancelTransferDownload = false }
                                )
                            }
                            if (confirmCancelLumen) {
                                ConfirmDialog(
                                    title = "Cancel G-photos uploads?",
                                    message = "Queued and running G-photos backup uploads will be cancelled.",
                                    confirmLabel = "Cancel uploads",
                                    destructive = true,
                                    onConfirm = {
                                        confirmCancelLumen = false
                                        lumenEngine.cancelUploads()
                                    },
                                    onDismiss = { confirmCancelLumen = false }
                                )
                            }
                            if (confirmCancelGPhotosDownload) {
                                ConfirmDialog(
                                    title = "Cancel download?",
                                    message = "The current G-photos download will stop.",
                                    confirmLabel = "Cancel download",
                                    destructive = true,
                                    onConfirm = {
                                        confirmCancelGPhotosDownload = false
                                        downloadRepo.cancel()
                                    },
                                    onDismiss = { confirmCancelGPhotosDownload = false }
                                )
                            }
                            if (confirmCancelGPhotosCopy) {
                                ConfirmDialog(
                                    title = "Cancel copy?",
                                    message = "The current G-photos to TeleDrive copy will stop.",
                                    confirmLabel = "Cancel copy",
                                    destructive = true,
                                    onConfirm = {
                                        confirmCancelGPhotosCopy = false
                                        gphotosCopy.cancel()
                                    },
                                    onDismiss = { confirmCancelGPhotosCopy = false }
                                )
                            }
                            if (confirmCancelGPhotosUploadCopy) {
                                ConfirmDialog(
                                    title = "Cancel copy?",
                                    message = "The current TeleDrive to G-photos copy will stop.",
                                    confirmLabel = "Cancel copy",
                                    destructive = true,
                                    onConfirm = {
                                        confirmCancelGPhotosUploadCopy = false
                                        gphotosUpload.cancel()
                                    },
                                    onDismiss = { confirmCancelGPhotosUploadCopy = false }
                                )
                            }
                        }
                    )
                    }
                }
            }
        }
    }
}
