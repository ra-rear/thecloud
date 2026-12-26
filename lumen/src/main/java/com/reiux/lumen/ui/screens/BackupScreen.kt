package com.reiux.lumen.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import com.drdisagree.teledrive.presentation.theme.ColorOsStyle
import com.reiux.lumen.R
import com.reiux.lumen.ui.ScanState
import java.util.Locale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import android.widget.Toast
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PersonOff
import androidx.compose.material.icons.rounded.HourglassEmpty
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Photo
import androidx.compose.material.icons.rounded.PhotoAlbum
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.ui.res.stringResource
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.drdisagree.teledrive.presentation.common.Formatters
import com.drdisagree.teledrive.presentation.components.auroraBackground
import com.drdisagree.teledrive.presentation.components.auroraBorder
import com.drdisagree.teledrive.presentation.components.auroraCardColor
import com.drdisagree.teledrive.presentation.components.colorOsSpringPress
import com.drdisagree.teledrive.presentation.components.glass.GlassAlertDialog
import com.drdisagree.teledrive.presentation.components.glass.GlassModalBottomSheet
import com.drdisagree.teledrive.presentation.components.glass.GlassScaffold
import com.drdisagree.teledrive.presentation.components.glassAwareTopAppBarColors
import com.drdisagree.teledrive.presentation.theme.LocalColorOsMode
import com.drdisagree.teledrive.presentation.theme.LocalPureBlack
import com.reiux.lumen.data.model.AccountBlock
import com.reiux.lumen.data.model.AuthFailureKind
import com.reiux.lumen.data.model.GoogleAccount
import com.reiux.lumen.data.model.UploadItem
import com.reiux.lumen.data.model.UploadStatus
import com.reiux.lumen.data.network.GooglePhotosQuota
import com.reiux.lumen.ui.GPhotosExploreSection
import com.reiux.lumen.ui.GPhotosGalleryTab
import com.reiux.lumen.ui.components.AccountAvatar
import kotlin.math.absoluteValue
import com.reiux.lumen.ui.components.DynamicLumenIcon
import com.reiux.lumen.ui.components.ExpressiveButton
import com.reiux.lumen.ui.components.ExpressiveIconButton
import com.reiux.lumen.ui.components.ExpressiveLoadingIndicator
import com.reiux.lumen.ui.components.ExpressiveTextButton
import com.reiux.lumen.ui.components.ExpressiveTonalButton
import com.drdisagree.teledrive.presentation.components.LiquidGlassProgressBar
import com.reiux.lumen.ui.components.GroupPosition
import com.reiux.lumen.ui.components.LocalFoldPosture
import com.reiux.lumen.ui.components.NullableStringListSaver
import com.reiux.lumen.ui.components.PartialMediaAccessBanner
import com.reiux.lumen.util.MediaPermissionState
import com.reiux.lumen.util.mediaPermissionState
import com.reiux.lumen.ui.components.PlayfulCompletionCelebration
import com.reiux.lumen.ui.components.TabletopSplitLayout
import com.reiux.lumen.ui.components.animatedGroupedCardShape
import com.reiux.lumen.ui.components.groupPositionOf
import com.reiux.lumen.ui.components.rememberExpressivePressed
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupScreen(
    selectedAccount: GoogleAccount?,
    accounts: List<GoogleAccount> = emptyList(),
    remoteAlbums: List<com.reiux.lumen.data.network.GoogleAlbum> = emptyList(),
    isUploading: Boolean,
    isPaused: Boolean = false,
    isOnline: Boolean = true,
    currentUploadingItem: UploadItem?,
    uploadProgressBytes: Map<String, Long> = emptyMap(),
    queue: List<UploadItem>,
    completedCount: Int,
    skippedCount: Int = 0,
    storageSaverQuality: Boolean = false,
    useQuota: Boolean = false,
    uploadSpeed: String? = null,
    conditionNotice: String? = null,
    scanState: ScanState = ScanState.Idle,
    onStartBackup: () -> Unit,
    onUploadFiles: (List<Uri>) -> Unit,
    onUploadFilesWithAlbumTarget: (List<Uri>, GoogleAccount?, com.reiux.lumen.data.model.AlbumTargetMode, String?, String?) -> Unit = { _, _, _, _, _ -> },
    onAddAlbum: (keyOrUrl: String, nickname: String, targetEmail: String?) -> com.reiux.lumen.data.network.GoogleAlbum = { k, n, e -> com.reiux.lumen.data.network.GoogleAlbum(k, n, e) },
    onRefreshAlbums: () -> Unit = {},
    onPauseBackup: () -> Unit = {},
    onResumeBackup: () -> Unit = {},
    onCancelBackup: () -> Unit = {},
    onCancelScan: () -> Unit = {},
    onClearCompleted: () -> Unit,
    onRetryFailed: () -> Unit = {},
    onRetryItem: (String) -> Unit = {},
    triggerPickMediaNonce: Int = 0,
    onConsumedPickMedia: () -> Unit = {},
    incomingShareUris: List<Uri> = emptyList(),
    onIncomingShareConsumed: () -> Unit = {},
    onSelectAccount: (GoogleAccount) -> Unit = {},
    shouldShowAccountSwipeNudge: Boolean = false,
    scrollToAccountForNudge: Boolean = false,
    onConsumedScrollToAccountForNudge: () -> Unit = {},
    onAccountSwipeNudgeShown: () -> Unit = {},
    addAccountError: String? = null,
    isAddingAccount: Boolean = false,
    onAddAccountToken: (String) -> Unit = {},
    onAddAccountCredential: (String) -> Unit = {},
    onRemoveAccount: (String) -> Unit = {},
    onClearAddAccountError: () -> Unit = {},
    onNavigateToAccounts: () -> Unit,
    accountBlock: AccountBlock? = null,
    onClearBlock: () -> Unit = {},
    galleryQuota: GooglePhotosQuota? = null,
    loadedPhotosCount: Int = 0,
    loadedVideosCount: Int = 0,
    loadedAlbumsCount: Int = 0,
    hasMoreGalleryItems: Boolean = false,
    onRequestQuotaRefresh: () -> Unit = {},
    onOpenFolders: () -> Unit = {},
    onOpenGalleryTab: (GPhotosGalleryTab) -> Unit = {},
    onOpenExploreSection: (GPhotosExploreSection) -> Unit = {},
    activeAlbumOverride: com.reiux.lumen.data.model.ActiveAlbumOverride? = null,
    onSaveAlbumOverride: (com.reiux.lumen.data.model.ActiveAlbumOverride) -> Unit = {},
    onClearAlbumOverride: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showSignInDialog by rememberSaveable { mutableStateOf(false) }
    var showTripAlbumSheet by rememberSaveable { mutableStateOf(false) }
    var hasPendingReauth by rememberSaveable { mutableStateOf(false) }
    var showRestrictedRemoveDialog by rememberSaveable { mutableStateOf(false) }
    var showAccountSwitchBlockedDialog by rememberSaveable { mutableStateOf(false) }

    if (showAccountSwitchBlockedDialog) {
        val accountName = selectedAccount?.displayName ?: selectedAccount?.email ?: stringResource(R.string.accounts_active_fallback)
        com.reiux.lumen.ui.components.ExpressiveAlertDialog(
            onDismissRequest = { showAccountSwitchBlockedDialog = false },
            icon = Icons.Rounded.CloudSync,
            title = stringResource(R.string.backup_upload_in_progress_title),
            tone = com.reiux.lumen.ui.components.ExpressiveDialogTone.TERTIARY,
            confirmText = stringResource(R.string.btn_got_it),
            onConfirm = { showAccountSwitchBlockedDialog = false }
        ) {
            Text(
                text = stringResource(R.string.backup_upload_in_progress_msg, accountName),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    val handleSelectAccount: (GoogleAccount) -> Unit = { targetAccount ->
        if (isUploading && targetAccount.email != selectedAccount?.email) {
            showAccountSwitchBlockedDialog = true
            Toast.makeText(context, context.getString(R.string.toast_cannot_switch_uploading), Toast.LENGTH_SHORT).show()
        } else {
            onSelectAccount(targetAccount)
        }
    }

    if (showSignInDialog) {
        com.reiux.lumen.ui.components.GoogleSignInWebViewDialog(
            onDismiss = {
                showSignInDialog = false
                onClearAddAccountError()
            },
            onTokenCaptured = {
                hasPendingReauth = true
                onAddAccountToken(it)
                showSignInDialog = false
            },
            disclaimerText = stringResource(R.string.backup_sign_in_prompt, accountBlock?.accountEmail.orEmpty())
        )
    }

    var wasAddingAccount by remember { mutableStateOf(isAddingAccount) }
    LaunchedEffect(accountBlock, isAddingAccount, addAccountError) {
        val finishedAddingAccount = wasAddingAccount && !isAddingAccount
        wasAddingAccount = isAddingAccount
        if (addAccountError == null && (accountBlock == null || finishedAddingAccount)) {
            hasPendingReauth = false
        }
    }

    if (hasPendingReauth && addAccountError != null) {
        com.reiux.lumen.ui.components.ExpressiveAlertDialog(
            onDismissRequest = {
                hasPendingReauth = false
                onClearAddAccountError()
            },
            icon = Icons.Rounded.ErrorOutline,
            title = stringResource(R.string.dialog_auth_error_title),
            tone = com.reiux.lumen.ui.components.ExpressiveDialogTone.ERROR,
            isDestructiveConfirm = false,
            confirmText = stringResource(R.string.btn_try_again),
            onConfirm = {
                onClearAddAccountError()
                showSignInDialog = true
            },
            dismissText = stringResource(R.string.btn_cancel),
            onDismissAction = {
                hasPendingReauth = false
                onClearAddAccountError()
            }
        ) {
            com.reiux.lumen.ui.components.ExpressiveDialogCallout(
                tone = com.reiux.lumen.ui.components.ExpressiveDialogTone.ERROR
            ) {
                Text(
                    text = addAccountError,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
        }
    }

    if (showRestrictedRemoveDialog && accountBlock != null) {
        com.reiux.lumen.ui.components.ExpressiveAlertDialog(
            onDismissRequest = { showRestrictedRemoveDialog = false },
            icon = Icons.Rounded.PersonOff,
            title = stringResource(R.string.dialog_remove_restricted_title),
            tone = com.reiux.lumen.ui.components.ExpressiveDialogTone.ERROR,
            confirmText = stringResource(R.string.btn_remove),
            onConfirm = {
                onRemoveAccount(accountBlock.accountEmail)
                showRestrictedRemoveDialog = false
                onClearBlock()
            },
            dismissText = stringResource(R.string.btn_cancel)
        ) {
            Text(
                text = stringResource(R.string.dialog_remove_restricted_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    var pendingPickedUriStrings by rememberSaveable(stateSaver = NullableStringListSaver) {
        mutableStateOf<List<String>?>(null)
    }
    var mediaPermissionState by remember { mutableStateOf(context.mediaPermissionState()) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                mediaPermissionState = context.mediaPermissionState()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
    LaunchedEffect(incomingShareUris) {
        if (incomingShareUris.isNotEmpty()) {
            pendingPickedUriStrings = incomingShareUris.map { it.toString() }
            onIncomingShareConsumed()
        }
    }
    val pendingPickedUris = remember(pendingPickedUriStrings) {
        pendingPickedUriStrings?.map { Uri.parse(it) }
    }
    var pendingPickedFileNames by remember(pendingPickedUriStrings) { mutableStateOf<List<String>>(emptyList()) }
    LaunchedEffect(pendingPickedUriStrings) {
        val uris = pendingPickedUris
        pendingPickedFileNames = if (uris.isNullOrEmpty()) {
            emptyList()
        } else {
            withContext(kotlinx.coroutines.Dispatchers.IO) {
                uris.take(5).map { uri ->
                    com.reiux.lumen.util.MediaFileReader.getFileNameFromUri(context, uri)
                }
            }
        }
    }
    val actualIsOffline = !isOnline

    if (pendingPickedUris != null) {
        com.reiux.lumen.ui.components.ManualUploadDestinationDialog(
            itemCount = pendingPickedUris.size,
            fileNames = pendingPickedFileNames,
            accounts = accounts,
            activeAccount = selectedAccount,
            remoteAlbums = remoteAlbums,
            isOnline = !actualIsOffline,
            onAddAlbum = onAddAlbum,
            onRefreshAlbums = onRefreshAlbums,
            onConfirm = { albumMode, customName, customNickname ->
                onUploadFilesWithAlbumTarget(pendingPickedUris, selectedAccount, albumMode, customName, customNickname)
                pendingPickedUriStrings = null
            },
            onConfirmWithAccount = { targetAccount, albumMode, customName, customNickname ->
                onUploadFilesWithAlbumTarget(pendingPickedUris, targetAccount, albumMode, customName, customNickname)
                pendingPickedUriStrings = null
            },
            onDismiss = { pendingPickedUriStrings = null }
        )
    }

    // The picker grant otherwise dies with the activity; keep it for as long as the
    // provider allows so a recreated screen can still read the picked items.
    fun persistReadGrants(uris: List<Uri>) {
        uris.forEach { uri ->
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {}
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris ->
        if (uris.isNotEmpty()) {
            persistReadGrants(uris)
            pendingPickedUriStrings = uris.map { it.toString() }
        }
    }

    LaunchedEffect(triggerPickMediaNonce) {
        if (triggerPickMediaNonce > 0) {
            onConsumedPickMedia()
            photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
            )
        }
    }

    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            persistReadGrants(uris)
            pendingPickedUriStrings = uris.map { it.toString() }
        }
    }

    val missingAlbum = remoteAlbums.find { it.isMissing }
    val hasMissingAlbum = queue.any { it.status == UploadStatus.STOPPED }
    val listState = rememberLazyListState()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    var selectedQueueStatusFilter by rememberSaveable { mutableStateOf<String?>(null) }
    var showBackupActionsSheet by rememberSaveable { mutableStateOf(false) }
    var showStorageSheet by rememberSaveable { mutableStateOf(false) }
    var confirmCancelBackup by remember { mutableStateOf(false) }
    var confirmCancelScan by remember { mutableStateOf(false) }

    LaunchedEffect(selectedAccount?.email, isOnline) {
        if (selectedAccount != null && isOnline) {
            onRequestQuotaRefresh()
        }
    }

    LaunchedEffect(scrollToAccountForNudge) {
        if (scrollToAccountForNudge) {
            onConsumedScrollToAccountForNudge()
        }
    }

    val latestAccounts by rememberUpdatedState(accounts)
    val latestSelectedAccount by rememberUpdatedState(selectedAccount)
    val latestHandleSelectAccount by rememberUpdatedState(handleSelectAccount)

    val cycleAccount: (Int) -> Unit = remember {
        { direction ->
            val list = latestAccounts
            if (list.size > 1) {
                val currentEmail = latestSelectedAccount?.email
                val idx = list.indexOfFirst { it.email.equals(currentEmail, ignoreCase = true) }
                    .let { if (it >= 0) it else 0 }
                val step = if (direction >= 0) 1 else -1
                val next = (idx + step + list.size) % list.size
                latestHandleSelectAccount(list[next])
            }
        }
    }

    if (confirmCancelScan) {
        com.reiux.lumen.ui.components.ExpressiveAlertDialog(
            onDismissRequest = { confirmCancelScan = false },
            icon = Icons.Rounded.Close,
            title = stringResource(R.string.dialog_cancel_scan_title),
            tone = com.reiux.lumen.ui.components.ExpressiveDialogTone.ERROR,
            confirmText = stringResource(R.string.btn_cancel_scan),
            onConfirm = {
                confirmCancelScan = false
                onCancelScan()
            },
            dismissText = stringResource(R.string.btn_keep_going),
            onDismissAction = { confirmCancelScan = false }
        ) {
            Text(
                text = stringResource(R.string.dialog_cancel_scan_message),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    if (confirmCancelBackup) {
        com.reiux.lumen.ui.components.ExpressiveAlertDialog(
            onDismissRequest = { confirmCancelBackup = false },
            icon = Icons.Rounded.Close,
            title = stringResource(R.string.dialog_cancel_backup_title),
            tone = com.reiux.lumen.ui.components.ExpressiveDialogTone.ERROR,
            confirmText = stringResource(R.string.btn_cancel_backup),
            onConfirm = {
                confirmCancelBackup = false
                onCancelBackup()
            },
            dismissText = stringResource(R.string.btn_keep_going),
            onDismissAction = { confirmCancelBackup = false }
        ) {
            Text(
                text = stringResource(R.string.dialog_cancel_backup_message),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    if (showBackupActionsSheet) {
        BackupActionsBottomSheet(
            selectedAccount = selectedAccount,
            accounts = accounts,
            isUploading = isUploading,
            isPaused = isPaused,
            isOffline = actualIsOffline,
            scanState = scanState,
            currentUploadingItem = currentUploadingItem,
            uploadProgressBytes = uploadProgressBytes,
            uploadSpeed = uploadSpeed,
            queue = queue,
            selectedQueueStatusFilter = selectedQueueStatusFilter,
            onSelectQueueStatusFilter = { selectedQueueStatusFilter = it },
            onStartBackup = onStartBackup,
            onPauseBackup = onPauseBackup,
            onResumeBackup = onResumeBackup,
            onCancelBackup = { confirmCancelBackup = true },
            onCancelScan = { confirmCancelScan = true },
            onRetryFailed = onRetryFailed,
            onClearCompleted = onClearCompleted,
            onRetryItem = onRetryItem,
            onOpenFolders = {
                showBackupActionsSheet = false
                onOpenFolders()
            },
            onPickMedia = {
                showBackupActionsSheet = false
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                )
            },
            onPickFiles = {
                showBackupActionsSheet = false
                documentPickerLauncher.launch(arrayOf("*/*"))
            },
            onOpenAccounts = {
                showBackupActionsSheet = false
                onNavigateToAccounts()
            },
            onSelectAccount = handleSelectAccount,
            onDismiss = { showBackupActionsSheet = false },
            onOpenTripAlbum = {
                showBackupActionsSheet = false
                showTripAlbumSheet = true
            }
        )
    }

    if (showTripAlbumSheet) {
        com.reiux.lumen.ui.components.TripAlbumConfigSheet(
            state = com.reiux.lumen.data.model.TripAlbumSheetState(
                currentOverride = activeAlbumOverride,
                accountEmail = selectedAccount?.email
            ),
            onSave = { override ->
                showTripAlbumSheet = false
                onSaveAlbumOverride(override)
            },
            onClear = {
                showTripAlbumSheet = false
                onClearAlbumOverride()
            },
            onDismiss = { showTripAlbumSheet = false }
        )
    }

    if (showStorageSheet) {
        GPhotosStorageSheet(
            accountEmail = selectedAccount?.email,
            quota = galleryQuota,
            photosCount = loadedPhotosCount,
            videosCount = loadedVideosCount,
            albumsCount = loadedAlbumsCount,
            hasMoreItems = hasMoreGalleryItems,
            onOpenPhotos = {
                showStorageSheet = false
                onOpenGalleryTab(GPhotosGalleryTab.PHOTOS)
            },
            onOpenVideos = {
                showStorageSheet = false
                onOpenGalleryTab(GPhotosGalleryTab.VIDEOS)
            },
            onOpenAlbums = {
                showStorageSheet = false
                onOpenGalleryTab(GPhotosGalleryTab.ALBUMS)
            },
            onDismiss = { showStorageSheet = false }
        )
    }

    val statusSubtitle: Pair<Color, String>? = when {
        actualIsOffline -> Color(0xFFEF4444) to "Offline"
        scanState is ScanState.Scanning -> MaterialTheme.colorScheme.primary to "Scanning…"
        isPaused -> Color(0xFFF59E0B) to "Paused"
        isUploading -> MaterialTheme.colorScheme.primary to "Uploading…"
        conditionNotice != null -> Color(0xFFF59E0B) to conditionNotice
        else -> null
    }

    GlassScaffold(
        backdropScrollActive = { listState.isScrollInProgress },
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection)
            .auroraBackground(),
        topBar = {
            LargeFlexibleTopAppBar(
                title = { Text("G-photos") },
                subtitle = {
                    AnimatedVisibility(
                        visible = statusSubtitle != null,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        statusSubtitle?.let { (dotColor, label) ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(dotColor)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = onNavigateToAccounts,
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        AccountAvatarSwitcher(
                            account = selectedAccount,
                            canCycle = accounts.size > 1,
                            onCycle = cycleAccount,
                            size = 32.dp
                        )
                    }
                },
                colors = glassAwareTopAppBarColors(),
                scrollBehavior = scrollBehavior
            )
        }
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = padding.calculateTopPadding() + 6.dp,
                bottom = padding.calculateBottomPadding() + 104.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (mediaPermissionState == MediaPermissionState.PartialOnly) {
                item(key = "partial-media") {
                    PartialMediaAccessBanner()
                }
            }

            if (accountBlock != null) {
                item(key = "account-block") {
                    com.reiux.lumen.ui.components.AccountBlockCard(
                        block = accountBlock,
                        onSignInAgain = { showSignInDialog = true },
                        onRemoveAccount = { showRestrictedRemoveDialog = true },
                        onClearBlock = onClearBlock
                    )
                }
            }

            val showTripBanner = activeAlbumOverride != null &&
                activeAlbumOverride.isActive() &&
                (activeAlbumOverride.accountEmail.isNullOrBlank() ||
                    selectedAccount == null ||
                    activeAlbumOverride.accountEmail.equals(selectedAccount.email, ignoreCase = true))
            if (showTripBanner && activeAlbumOverride != null) {
                item(key = "trip-album-banner") {
                    com.reiux.lumen.ui.components.TripAlbumActiveBanner(
                        override = activeAlbumOverride,
                        onEdit = { showTripAlbumSheet = true },
                        onEndEarly = onClearAlbumOverride
                    )
                }
            }

            // ① Top Hero Action Card (tap expands to Sync Folder / Pick Media / Pick File / Recent Activity)
            item(key = "hero-action") {
                Box(modifier = Modifier.animateContentSize(spring(dampingRatio = 0.80f, stiffness = 440f))) {
                    GPhotosHeroActionCard(
                        selectedAccount = selectedAccount,
                        isUploading = isUploading,
                        isPaused = isPaused,
                        isOffline = actualIsOffline,
                        hasMissingAlbum = hasMissingAlbum,
                        missingAlbum = missingAlbum,
                        scanState = scanState,
                        conditionNotice = conditionNotice,
                        currentUploadingItem = currentUploadingItem,
                        uploadProgressBytes = uploadProgressBytes,
                        uploadSpeed = uploadSpeed,
                        queue = queue,
                        completedCount = completedCount,
                        skippedCount = skippedCount,
                        onExpand = { showBackupActionsSheet = true },
                        onStartBackup = {
                            if (selectedAccount == null) onNavigateToAccounts() else onStartBackup()
                        },
                        onPauseBackup = onPauseBackup,
                        onResumeBackup = onResumeBackup,
                        onCancelBackup = { confirmCancelBackup = true },
                        onCancelScan = { confirmCancelScan = true },
                        onRefreshAlbums = onRefreshAlbums
                    )
                }
            }

            // ② Storage Bubbles Card (Photos, Videos, More)
            item(key = "storage-bubbles") {
                GPhotosStorageBubblesCard(
                    quota = galleryQuota,
                    photosCount = loadedPhotosCount,
                    videosCount = loadedVideosCount,
                    hasMoreItems = hasMoreGalleryItems,
                    onOpenPhotos = { onOpenGalleryTab(GPhotosGalleryTab.PHOTOS) },
                    onOpenVideos = { onOpenGalleryTab(GPhotosGalleryTab.VIDEOS) },
                    onOpenMore = { showStorageSheet = true }
                )
            }

            // ③ Symmetrical 3x3 Library Dock matching Gallery tab sections
            item(key = "library-dock") {
                val activeCount = queue.count {
                    it.status == UploadStatus.QUEUED ||
                        it.status == UploadStatus.UPLOADING ||
                        it.status == UploadStatus.HASHING ||
                        it.status == UploadStatus.CHECKING ||
                        it.status == UploadStatus.COMMITTING
                }
                GPhotosLibraryDock(
                    activeCount = activeCount,
                    onOpenActivity = { showBackupActionsSheet = true },
                    onOpenFavorites = { onOpenExploreSection(GPhotosExploreSection.FAVORITES) },
                    onOpenRecentAdded = { onOpenExploreSection(GPhotosExploreSection.RECENT) },
                    onOpenArchive = { onOpenExploreSection(GPhotosExploreSection.ARCHIVE) },
                    onOpenTrash = { onOpenExploreSection(GPhotosExploreSection.TRASH) },
                    onOpenScreenshots = { onOpenExploreSection(GPhotosExploreSection.SCREENSHOTS) },
                    onOpenVideos = { onOpenGalleryTab(GPhotosGalleryTab.VIDEOS) },
                    onOpenPhotos = { onOpenGalleryTab(GPhotosGalleryTab.PHOTOS) },
                    onOpenAlbums = { onOpenGalleryTab(GPhotosGalleryTab.ALBUMS) }
                )
            }
        }
    }
}

@Composable
private fun gphotosAuroraCardColor(): Color = auroraCardColor()

@Composable
private fun gphotosAuroraBorder(): BorderStroke = auroraBorder()

/**
 * Matches TeleDrive's DriveAvatarSwitcher gesture & animation:
 * Swipe up/down on the small top-right profile icon to cycle Google accounts.
 */
@Composable
private fun AccountAvatarSwitcher(
    account: GoogleAccount?,
    canCycle: Boolean,
    onCycle: (Int) -> Unit,
    size: Dp = 32.dp
) {
    val sizePx = with(LocalDensity.current) { size.toPx() }
    val haptic = LocalHapticFeedback.current
    val offset = remember { Animatable(0f) }
    var incoming by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    val currentCanCycle by rememberUpdatedState(canCycle)
    val currentOnCycle by rememberUpdatedState(onCycle)

    LaunchedEffect(account?.email) {
        if (incoming != 0) {
            offset.snapTo(incoming * sizePx)
            incoming = 0
            offset.animateTo(0f, spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow))
        } else {
            offset.snapTo(0f)
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .pointerInput(sizePx) {
                detectVerticalDragGestures(
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        scope.launch {
                            offset.snapTo(
                                (offset.value + dragAmount).coerceIn(-sizePx, sizePx)
                            )
                        }
                    },
                    onDragCancel = {
                        scope.launch { offset.animateTo(0f, spring()) }
                    },
                    onDragEnd = {
                        val travelled = offset.value
                        if (!currentCanCycle || travelled.absoluteValue < sizePx * 0.28f) {
                            scope.launch { offset.animateTo(0f, spring()) }
                            return@detectVerticalDragGestures
                        }
                        val direction = if (travelled < 0) 1 else -1
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        scope.launch {
                            offset.animateTo(-direction * sizePx, tween(110))
                            incoming = direction
                            currentOnCycle(direction)
                            delay(2_000L)
                            if (incoming != 0) {
                                incoming = 0
                                offset.animateTo(0f, spring())
                            }
                        }
                    }
                )
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
        )
        Box(
            modifier = Modifier.graphicsLayer {
                translationY = offset.value
                alpha = 1f - (offset.value.absoluteValue / sizePx).coerceIn(0f, 1f)
            }
        ) {
            AccountAvatar(
                account = account,
                size = size
            )
        }
    }
}

@Composable
private fun GPhotosHeroActionCard(
    selectedAccount: GoogleAccount?,
    isUploading: Boolean,
    isPaused: Boolean,
    isOffline: Boolean,
    hasMissingAlbum: Boolean,
    missingAlbum: com.reiux.lumen.data.network.GoogleAlbum?,
    scanState: ScanState,
    conditionNotice: String?,
    currentUploadingItem: UploadItem?,
    uploadProgressBytes: Map<String, Long>,
    uploadSpeed: String?,
    queue: List<UploadItem>,
    completedCount: Int,
    skippedCount: Int,
    onExpand: () -> Unit,
    onStartBackup: () -> Unit,
    onPauseBackup: () -> Unit,
    onResumeBackup: () -> Unit,
    onCancelBackup: () -> Unit,
    onCancelScan: () -> Unit,
    onRefreshAlbums: () -> Unit
) {
    val context = LocalContext.current
    val shape = RoundedCornerShape(24.dp)
    val remainingCount = queue.count {
        it.status == UploadStatus.QUEUED ||
            it.status == UploadStatus.UPLOADING ||
            it.status == UploadStatus.HASHING ||
            it.status == UploadStatus.CHECKING ||
            it.status == UploadStatus.COMMITTING
    }

    when {
        scanState is ScanState.Scanning -> {
            val accent = MaterialTheme.colorScheme.primary
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .colorOsSpringPress(0.985f)
                    .clickable(role = Role.Button, onClick = onExpand),
                shape = shape,
                color = gphotosAuroraCardColor(),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (scanState.filesFound > 0) {
                                    "Scanning · ${scanState.filesFound} found"
                                } else {
                                    stringResource(R.string.title_indexing_folders)
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = scanState.currentFolderName.ifBlank {
                                    stringResource(R.string.backup_scanning_folders)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        FilledTonalIconButton(
                            onClick = onCancelScan,
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                            ),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Cancel", modifier = Modifier.size(16.dp))
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    LiquidGlassProgressBar(color = accent, height = 5.dp)
                }
            }
        }

        isUploading || isPaused -> {
            val accent = if (isPaused) Color(0xFFF59E0B) else MaterialTheme.colorScheme.primary
            val progress = currentUploadingItem?.let { item ->
                if (item.fileSize > 0L) (item.bytesUploaded.toFloat() / item.fileSize.toFloat()).coerceIn(0f, 1f) else 0f
            } ?: 0f
            val pct = (progress * 100).toInt()
            val remainingBytes = remember(queue, currentUploadingItem, uploadProgressBytes) {
                queue.filter { it.status == UploadStatus.QUEUED || it.status == UploadStatus.UPLOADING }
                    .sumOf { (it.fileSize - (uploadProgressBytes[it.id] ?: it.bytesUploaded)).coerceAtLeast(0L) }
            }
            val eta = if (!isPaused && !uploadSpeed.isNullOrBlank()) {
                calculateRemainingTimeText(context, remainingBytes, uploadSpeed)
            } else null

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .colorOsSpringPress(0.985f)
                    .clickable(role = Role.Button, onClick = onExpand),
                shape = shape,
                color = gphotosAuroraCardColor(),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.55f))
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = buildString {
                                    if (isPaused) {
                                        append("Paused · $pct%")
                                    } else {
                                        append("Uploading $remainingCount · $pct%")
                                        if (!uploadSpeed.isNullOrBlank()) append(" · $uploadSpeed")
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
                                text = when {
                                    currentUploadingItem != null && !eta.isNullOrBlank() ->
                                        "${currentUploadingItem.fileName} · $eta"
                                    currentUploadingItem != null -> currentUploadingItem.fileName
                                    conditionNotice != null -> conditionNotice
                                    else -> stringResource(R.string.backup_paused_subtitle, remainingCount)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        FilledTonalButton(
                            onClick = if (isPaused) onResumeBackup else onPauseBackup,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Icon(
                                imageVector = if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (isPaused) "Resume" else "Pause",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        FilledTonalIconButton(
                            onClick = onCancelBackup,
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                            ),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Cancel", modifier = Modifier.size(16.dp))
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    LiquidGlassProgressBar(
                        progress = { progress },
                        color = accent,
                        height = 5.dp,
                        active = !isPaused
                    )
                }
            }
        }

        hasMissingAlbum -> {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .colorOsSpringPress(0.985f)
                    .clickable(role = Role.Button, onClick = onExpand),
                shape = shape,
                color = gphotosAuroraCardColor(),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(MaterialTheme.colorScheme.error.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.title_album_not_found),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = missingAlbum?.title ?: "Tap to inspect or refresh albums",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    FilledTonalButton(
                        onClick = onRefreshAlbums,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Text("Refresh", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        else -> {
            val isAllDone = !isOffline && (completedCount > 0 || skippedCount > 0 || queue.isEmpty())
            val titleText = when {
                isOffline -> stringResource(R.string.backup_paused_no_internet)
                selectedAccount == null -> "Connect Google Photos"
                conditionNotice != null -> conditionNotice
                isAllDone -> "All backed up"
                else -> stringResource(R.string.backup_status_ready)
            }
            val subText = when {
                isOffline -> "Tap for folders & queue"
                selectedAccount == null -> "Tap to add an account"
                completedCount > 0 -> "$completedCount uploaded · Tap for options"
                else -> "Tap for sync folder, pick media & activity"
            }
            val iconTint = when {
                isOffline -> MaterialTheme.colorScheme.error
                selectedAccount == null -> MaterialTheme.colorScheme.primary
                else -> Color(0xFF10B981)
            }
            val iconBg = when {
                isOffline -> MaterialTheme.colorScheme.error.copy(alpha = 0.16f)
                selectedAccount == null -> MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                else -> Color(0xFF0E8A58).copy(alpha = 0.16f)
            }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .colorOsSpringPress(0.985f)
                    .clickable(role = Role.Button, onClick = onExpand),
                shape = shape,
                color = gphotosAuroraCardColor(),
                border = gphotosAuroraBorder()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(iconBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = when {
                                isOffline -> Icons.Rounded.CloudOff
                                selectedAccount == null -> Icons.Rounded.CloudUpload
                                else -> Icons.Rounded.CloudDone
                            },
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = titleText,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = subText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = onStartBackup,
                        enabled = !isOffline,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier
                            .height(36.dp)
                            .colorOsSpringPress(0.95f)
                    ) {
                        Text(
                            text = if (selectedAccount == null) "Sign in" else "Scan now",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

private data class GPhotosBubbleSlot(
    val cxFraction: Float,
    val cyFraction: Float,
    val diameter: Dp,
    val label: String,
    val sub: String,
    val icon: ImageVector,
    val colorTop: Color,
    val colorBottom: Color,
    val onClick: () -> Unit
)

@Composable
private fun GPhotosStorageBubblesCard(
    quota: GooglePhotosQuota?,
    photosCount: Int,
    videosCount: Int,
    hasMoreItems: Boolean,
    onOpenPhotos: () -> Unit,
    onOpenVideos: () -> Unit,
    onOpenMore: () -> Unit
) {
    val totalLoaded = photosCount + videosCount
    val suffix = if (hasMoreItems && totalLoaded > 0) "+" else ""
    val countLabel = if (totalLoaded > 0) "$totalLoaded$suffix files" else null
    val headerTitle = if (quota != null) {
        "Storage · ${Formatters.bytes(quota.usedByPhotosBytes)}"
    } else {
        "Storage"
    }
    val headerSub = when {
        quota != null && countLabel != null ->
            "$countLabel · ${Formatters.bytes(quota.totalUsedBytes)} / ${Formatters.bytes(quota.totalAvailableBytes)}"
        quota != null -> "${Formatters.bytes(quota.totalUsedBytes)} / ${Formatters.bytes(quota.totalAvailableBytes)}"
        countLabel != null -> countLabel
        else -> "Quota details"
    }

    // Proportional bubble sizing based on actual loaded counts (biggest category = biggest bubble).
    val maxCount = maxOf(photosCount, videosCount, 1).toFloat()
    fun diameterFor(count: Int, fallback: Dp): Dp {
        if (totalLoaded <= 0) return fallback
        val ratio = kotlin.math.sqrt((count.coerceAtLeast(0) / maxCount).toDouble()).toFloat()
        return (76f + 46f * ratio).dp
    }
    val photosD = diameterFor(photosCount, 118.dp)
    val videosD = diameterFor(videosCount, 98.dp)
    val bubbleInk = Color(0xFF0B1220)

    val bubbles = listOf(
        GPhotosBubbleSlot(
            0.30f, 0.48f, photosD,
            "Photos",
            if (totalLoaded > 0) "$photosCount$suffix" else "Browse",
            Icons.Rounded.Photo,
            Color(0xFFE0F2FE), Color(0xFF7DD3FC),
            onClick = onOpenPhotos
        ),
        GPhotosBubbleSlot(
            0.73f, 0.50f, videosD,
            "Videos",
            if (totalLoaded > 0) "$videosCount$suffix" else "Browse",
            Icons.Rounded.Videocam,
            Color(0xFFF3E8FF), Color(0xFFC4B5FD),
            onClick = onOpenVideos
        )
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .colorOsSpringPress(0.99f)
            .clickable(role = Role.Button, onClick = onOpenMore),
        shape = RoundedCornerShape(28.dp),
        color = gphotosAuroraCardColor(),
        border = gphotosAuroraBorder()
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
                    text = headerTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = headerSub,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(10.dp))
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(152.dp)
            ) {
                val maxW = maxWidth
                val maxH = maxHeight
                bubbles.forEach { b ->
                    val dx = (maxW * b.cxFraction - b.diameter / 2)
                        .coerceIn(0.dp, (maxW - b.diameter).coerceAtLeast(0.dp))
                    val dy = (maxH * b.cyFraction - b.diameter / 2)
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
                                modifier = Modifier.size(if (b.diameter >= 100.dp) 23.dp else 18.dp)
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = b.sub,
                                fontSize = if (b.diameter >= 100.dp) 13.5.sp else 11.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = bubbleInk,
                                maxLines = 1
                            )
                            Text(
                                text = b.label,
                                fontSize = if (b.diameter >= 100.dp) 11.sp else 9.5.sp,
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
                            text = "All storage",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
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

private data class GPhotosDockTileData(
    val label: String,
    val sub: String?,
    val icon: ImageVector,
    val tint: Color,
    val highlighted: Boolean = false,
    val onClick: () -> Unit
)

@Composable
private fun GPhotosLibraryDock(
    activeCount: Int,
    onOpenActivity: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenRecentAdded: () -> Unit,
    onOpenArchive: () -> Unit,
    onOpenTrash: () -> Unit,
    onOpenScreenshots: () -> Unit,
    onOpenVideos: () -> Unit,
    onOpenPhotos: () -> Unit,
    onOpenAlbums: () -> Unit
) {
    val tiles = listOf(
        GPhotosDockTileData(
            "Activity",
            activeCount.takeIf { it > 0 }?.let { "$it active" },
            Icons.Rounded.History,
            Color(0xFF4F86F7),
            onClick = onOpenActivity
        ),
        GPhotosDockTileData("Favorites", null, Icons.Rounded.Star, Color(0xFFF2617A), onClick = onOpenFavorites),
        GPhotosDockTileData("Added", null, Icons.Rounded.Schedule, Color(0xFF00BFA6), onClick = onOpenRecentAdded),
        GPhotosDockTileData("Archive", null, Icons.Rounded.Archive, Color(0xFF8A93A6), onClick = onOpenArchive),
        GPhotosDockTileData("Trash", null, Icons.Rounded.Delete, Color(0xFFEF4444), onClick = onOpenTrash),
        GPhotosDockTileData("Screenshots", null, Icons.Rounded.Screenshot, Color(0xFFF4A62A), onClick = onOpenScreenshots),
        GPhotosDockTileData("Videos", null, Icons.Rounded.Videocam, Color(0xFF7C3AED), onClick = onOpenVideos),
        GPhotosDockTileData("Photos", null, Icons.Rounded.Photo, Color(0xFF2563EB), onClick = onOpenPhotos),
        GPhotosDockTileData(
            "Albums", "Gallery", Icons.Rounded.PhotoAlbum, Color(0xFF9B5DE5),
            highlighted = true, onClick = onOpenAlbums
        )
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
                        color = gphotosAuroraCardColor(),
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GPhotosStorageSheet(
    accountEmail: String?,
    quota: GooglePhotosQuota?,
    photosCount: Int,
    videosCount: Int,
    albumsCount: Int,
    hasMoreItems: Boolean,
    onOpenPhotos: () -> Unit,
    onOpenVideos: () -> Unit,
    onOpenAlbums: () -> Unit,
    onDismiss: () -> Unit
) {
    val showExact = !hasMoreItems && (photosCount + videosCount) > 0
    GlassModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = "Google Photos Storage",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            accountEmail?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(14.dp))
            if (quota != null) {
                val frac = (quota.totalUsedBytes.toFloat() / quota.totalAvailableBytes.coerceAtLeast(1L)).coerceIn(0f, 1f)
                val otherUsed = (quota.totalUsedBytes - quota.usedByPhotosBytes).coerceAtLeast(0L)
                val freeBytes = (quota.totalAvailableBytes - quota.totalUsedBytes).coerceAtLeast(0L)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = gphotosAuroraCardColor(),
                    border = gphotosAuroraBorder()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${Formatters.bytes(quota.totalUsedBytes)} used",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "of ${Formatters.bytes(quota.totalAvailableBytes)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        LiquidGlassProgressBar(progress = { frac }, height = 6.dp, active = false)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Google Photos",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = Formatters.bytes(quota.usedByPhotosBytes),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (otherUsed > 0L) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Drive & Gmail",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = Formatters.bytes(otherUsed),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Free space",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = Formatters.bytes(freeBytes),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
            val rows = listOf(
                Triple(
                    "Photos",
                    if (showExact) "$photosCount items" else "Browse all photos",
                    Icons.Rounded.Photo to Color(0xFF2563EB)
                ) to onOpenPhotos,
                Triple(
                    "Videos",
                    if (showExact) "$videosCount items" else "Browse all videos",
                    Icons.Rounded.Videocam to Color(0xFF7C3AED)
                ) to onOpenVideos,
                Triple(
                    "Albums",
                    if (albumsCount > 0) "$albumsCount albums" else "Browse albums",
                    Icons.Rounded.PhotoAlbum to Color(0xFF9B5DE5)
                ) to onOpenAlbums
            )
            rows.forEachIndexed { idx, (meta, action) ->
                val (label, sub, iconPair) = meta
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(role = Role.Button, onClick = action)
                        .padding(horizontal = 10.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(iconPair.second.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(iconPair.first, contentDescription = null, tint = iconPair.second, modifier = Modifier.size(19.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (idx < rows.lastIndex) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                        modifier = Modifier.padding(horizontal = 10.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BackupActionsBottomSheet(
    selectedAccount: GoogleAccount?,
    accounts: List<GoogleAccount>,
    isUploading: Boolean,
    isPaused: Boolean,
    isOffline: Boolean,
    scanState: ScanState,
    currentUploadingItem: UploadItem?,
    uploadProgressBytes: Map<String, Long>,
    uploadSpeed: String?,
    queue: List<UploadItem>,
    selectedQueueStatusFilter: String?,
    onSelectQueueStatusFilter: (String?) -> Unit,
    onStartBackup: () -> Unit,
    onPauseBackup: () -> Unit,
    onResumeBackup: () -> Unit,
    onCancelBackup: () -> Unit,
    onCancelScan: () -> Unit,
    onRetryFailed: () -> Unit,
    onClearCompleted: () -> Unit,
    onRetryItem: (String) -> Unit,
    onOpenFolders: () -> Unit,
    onPickMedia: () -> Unit,
    onPickFiles: () -> Unit,
    onOpenAccounts: () -> Unit,
    onSelectAccount: (GoogleAccount) -> Unit,
    onDismiss: () -> Unit,
    onOpenTripAlbum: () -> Unit = {}
) {
    GlassModalBottomSheet(onDismissRequest = onDismiss) {
        val scrollState = rememberScrollState()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 640.dp)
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
                Column {
                    Text(
                        text = "Backup & Activity",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = selectedAccount?.email ?: "No Google account connected",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                FilledTonalButton(
                    onClick = onOpenAccounts,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.height(34.dp)
                ) {
                    Text("Accounts", style = MaterialTheme.typography.labelMedium)
                }
            }

            // Quick Actions: Sync Folder, Pick Media, Pick File
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val actions = listOf(
                    Triple("Sync folder", Icons.Rounded.FolderCopy, Color(0xFF00BFA6)) to onOpenFolders,
                    Triple("Pick media", Icons.Rounded.AddPhotoAlternate, Color(0xFF2563EB)) to onPickMedia,
                    Triple("Pick file", Icons.Rounded.AttachFile, Color(0xFF7C3AED)) to onPickFiles
                )
                actions.forEach { (meta, onClick) ->
                    val (label, icon, tint) = meta
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(78.dp)
                            .colorOsSpringPress(0.94f)
                            .clickable(role = Role.Button, onClick = onClick),
                        shape = RoundedCornerShape(18.dp),
                        color = gphotosAuroraCardColor(),
                        border = gphotosAuroraBorder()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            // Event / Trip album override shortcut
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .colorOsSpringPress(0.98f)
                    .clickable(role = Role.Button, onClick = onOpenTripAlbum),
                shape = RoundedCornerShape(16.dp),
                color = gphotosAuroraCardColor(),
                border = gphotosAuroraBorder()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoAlbum,
                        contentDescription = null,
                        tint = Color(0xFFF59E0B),
                        modifier = Modifier.size(19.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.trip_album_chip_label),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Temporarily route new backups to one album",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Live control strip
            if (isUploading || isPaused || scanState is ScanState.Scanning) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = gphotosAuroraCardColor(),
                    border = gphotosAuroraBorder()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when {
                                    scanState is ScanState.Scanning -> "Scanning ${scanState.currentFolderName}"
                                    isPaused -> "Backup paused"
                                    else -> currentUploadingItem?.fileName ?: "Uploading…"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            uploadSpeed?.takeIf { !isPaused && scanState !is ScanState.Scanning }?.let {
                                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        if (scanState is ScanState.Scanning) {
                            FilledTonalButton(onClick = onCancelScan, modifier = Modifier.height(34.dp)) {
                                Text("Cancel", style = MaterialTheme.typography.labelMedium)
                            }
                        } else {
                            FilledTonalButton(
                                onClick = if (isPaused) onResumeBackup else onPauseBackup,
                                modifier = Modifier.height(34.dp)
                            ) {
                                Text(if (isPaused) "Resume" else "Pause", style = MaterialTheme.typography.labelMedium)
                            }
                            Spacer(Modifier.width(6.dp))
                            FilledTonalIconButton(
                                onClick = onCancelBackup,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Cancel", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            } else if (selectedAccount != null && !isOffline) {
                Button(
                    onClick = onStartBackup,
                    modifier = Modifier.fillMaxWidth().height(42.dp).colorOsSpringPress(0.97f)
                ) {
                    Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Scan & Back up Now", fontWeight = FontWeight.SemiBold)
                }
            }

            // Recent Activity Section
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
            RecentActivityPane(
                queue = queue,
                uploadProgressBytes = uploadProgressBytes,
                accounts = accounts,
                selectedQueueStatusFilter = selectedQueueStatusFilter,
                onSelectQueueStatusFilter = onSelectQueueStatusFilter,
                onRetryFailed = onRetryFailed,
                onClearCompleted = onClearCompleted,
                onRetryItem = onRetryItem,
                listState = rememberLazyListState(),
                isEmbeddedInScroll = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun RecentActivityPane(
    queue: List<UploadItem>,
    uploadProgressBytes: Map<String, Long> = emptyMap(),
    accounts: List<GoogleAccount>,
    selectedQueueStatusFilter: String?,
    onSelectQueueStatusFilter: (String?) -> Unit,
    onRetryFailed: () -> Unit,
    onClearCompleted: () -> Unit,
    onRetryItem: (String) -> Unit,
    listState: LazyListState,
    modifier: Modifier = Modifier,
    isEmbeddedInScroll: Boolean = false
) {
    val context = LocalContext.current
    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 38.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.backup_recent_activity, queue.size),
                style = MaterialTheme.typography.titleMediumEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                val hasFailed = queue.any { it.status == UploadStatus.FAILED || it.status == UploadStatus.STOPPED }
                if (hasFailed) {
                    val failedCount = queue.count { it.status == UploadStatus.FAILED || it.status == UploadStatus.STOPPED }
                    ExpressiveTextButton(
                        onClick = onRetryFailed,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.btn_retry_failed_count, failedCount), fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                }

                if (queue.any { it.status == UploadStatus.COMPLETED || it.status == UploadStatus.SKIPPED || it.status == UploadStatus.FAILED || it.status == UploadStatus.STOPPED }) {
                    ExpressiveTextButton(
                        onClick = onClearCompleted,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(stringResource(R.string.btn_clear))
                    }
                }
            }
        }

        if (queue.isNotEmpty()) {
            Spacer(modifier = Modifier.height(4.dp))
            QueueFilterChips(
                queue = queue,
                selectedFilter = selectedQueueStatusFilter,
                onSelectFilter = onSelectQueueStatusFilter
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (queue.isEmpty()) {
            Column(
                modifier = if (isEmbeddedInScroll) {
                    Modifier.fillMaxWidth()
                } else {
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                }
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            modifier = Modifier.size(64.dp),
                            shape = MaterialShapes.Clover8Leaf.toShape(),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.CloudDone,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = stringResource(R.string.backup_queue_empty_title),
                            style = MaterialTheme.typography.titleMediumEmphasized,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.empty_state_default_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        } else {
            val motionScheme = MaterialTheme.motionScheme
            AnimatedContent(
                targetState = selectedQueueStatusFilter,
                transitionSpec = {
                    (fadeIn(animationSpec = motionScheme.fastEffectsSpec()) +
                     slideInVertically(animationSpec = motionScheme.fastSpatialSpec()) { height -> height / 6 })
                        .togetherWith(
                            fadeOut(animationSpec = motionScheme.fastEffectsSpec()) +
                            slideOutVertically(animationSpec = motionScheme.fastSpatialSpec()) { height -> -height / 6 }
                        )
                },
                label = "queueFilterAnimation"
            ) { activeFilter ->
                val currentFilteredQueue = remember(queue, activeFilter) {
                    when (activeFilter) {
                        "uploading" -> queue.filter {
                            it.status == UploadStatus.UPLOADING ||
                            it.status == UploadStatus.HASHING ||
                            it.status == UploadStatus.CHECKING ||
                            it.status == UploadStatus.COMMITTING
                        }
                        "failed" -> queue.filter { it.status == UploadStatus.FAILED || it.status == UploadStatus.STOPPED }
                        "done" -> queue.filter { it.status == UploadStatus.COMPLETED || it.status == UploadStatus.SKIPPED }
                        else -> queue
                    }
                }

                if (currentFilteredQueue.isEmpty()) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = stringResource(R.string.filter_no_items_match),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else if (isEmbeddedInScroll) {
                    val displayQueue = remember(currentFilteredQueue) {
                        currentFilteredQueue.takeLast(50).reversed()
                    }
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        displayQueue.forEachIndexed { index, item ->
                            androidx.compose.runtime.key(item.id) {
                                UploadItemRow(
                                    item = item,
                                    liveBytesUploaded = uploadProgressBytes[item.id],
                                    position = groupPositionOf(index, displayQueue.size),
                                    accounts = accounts,
                                    showAccountBadge = accounts.size > 1,
                                    onRetry = { onRetryItem(item.id) }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                } else {
                    val displayQueue = remember(currentFilteredQueue) {
                        currentFilteredQueue.takeLast(50).reversed()
                    }
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        itemsIndexed(displayQueue, key = { _, item -> item.id }) { index, item ->
                            UploadItemRow(
                                item = item,
                                liveBytesUploaded = uploadProgressBytes[item.id],
                                position = groupPositionOf(index, displayQueue.size),
                                accounts = accounts,
                                showAccountBadge = accounts.size > 1,
                                onRetry = { onRetryItem(item.id) }
                            )
                        }
                        item {
                            Spacer(modifier = Modifier.height(16.dp))
                        }
                    }
                }
            }
        }
    }
}



@Composable
fun UploadItemRow(
    item: UploadItem,
    liveBytesUploaded: Long? = null,
    position: GroupPosition = GroupPosition.Single,
    accounts: List<GoogleAccount> = emptyList(),
    showAccountBadge: Boolean = false,
    onRetry: (() -> Unit)? = null
) {
    val canRetry = onRetry != null && (item.status == UploadStatus.FAILED || item.status == UploadStatus.STOPPED)
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by rememberExpressivePressed(interactionSource)
    val shape = animatedGroupedCardShape(
        position = position,
        pressed = canRetry && isPressed
    )
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .then(
                if (canRetry) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = LocalIndication.current
                    ) {
                        try {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        } catch (_: Exception) {}
                        onRetry()
                    }
                } else {
                    Modifier
                }
            ),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (item.status == UploadStatus.UPLOADING || item.status == UploadStatus.HASHING || item.status == UploadStatus.CHECKING || item.status == UploadStatus.COMMITTING) {
                ExpressiveLoadingIndicator(
                    size = 24.dp,
                    color = MaterialTheme.colorScheme.primary
                )
            } else {
                val (icon, color) = when (item.status) {
                    UploadStatus.COMPLETED -> Icons.Rounded.CheckCircle to MaterialTheme.colorScheme.primary
                    UploadStatus.SKIPPED -> Icons.Rounded.CloudDone to MaterialTheme.colorScheme.secondary
                    UploadStatus.FAILED -> Icons.Rounded.Error to MaterialTheme.colorScheme.error
                    else -> Icons.Rounded.HourglassEmpty to MaterialTheme.colorScheme.outline
                }

                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = item.fileName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (showAccountBadge && !item.accountEmail.isNullOrBlank()) {
                        val acc = accounts.find { it.email.equals(item.accountEmail, ignoreCase = true) }
                        val badgeText = acc?.displayName?.takeIf { it.isNotBlank() && it != "null" }
                            ?: item.accountEmail.substringBefore("@")

                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                        ) {
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = when (item.status) {
                        UploadStatus.COMPLETED -> stringResource(R.string.status_backed_up)
                        UploadStatus.SKIPPED -> stringResource(R.string.status_already_in_photos)
                        UploadStatus.FAILED -> item.error ?: stringResource(R.string.status_failed)
                        UploadStatus.STOPPED -> item.error ?: stringResource(R.string.status_stopped)
                        UploadStatus.UPLOADING -> stringResource(
                            R.string.status_uploading_bytes,
                            formatBytes(liveBytesUploaded ?: item.bytesUploaded),
                            formatBytes(item.fileSize)
                        )
                        UploadStatus.HASHING -> stringResource(R.string.status_hashing)
                        UploadStatus.CHECKING -> stringResource(R.string.status_checking_library)
                        UploadStatus.COMMITTING -> stringResource(R.string.status_committing)
                        UploadStatus.QUEUED -> stringResource(R.string.status_queued)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (item.status == UploadStatus.FAILED || item.status == UploadStatus.STOPPED) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (canRetry) {
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.75f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = stringResource(R.string.queue_item_tap_to_retry),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }
        }
    }
}

fun formatBytes(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024) return "%.1f KB".format(kb)
    val mb = kb / 1024.0
    if (mb < 1024) return "%.1f MB".format(mb)
    val gb = mb / 1024.0
    return "%.2f GB".format(gb)
}

fun calculateRemainingTimeText(
    context: android.content.Context,
    remainingBytes: Long,
    uploadSpeedStr: String?
): String? {
    if (remainingBytes <= 0 || uploadSpeedStr.isNullOrBlank()) return null

    val bytesPerSec = parseSpeedToBytesPerSecond(uploadSpeedStr) ?: return null
    if (bytesPerSec <= 0) return null

    val totalSeconds = remainingBytes / bytesPerSec
    if (totalSeconds < 1) return context.getString(R.string.backup_eta_seconds, 1L)
    if (totalSeconds < 60) return context.getString(R.string.backup_eta_seconds, totalSeconds)

    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    if (minutes < 60) {
        return context.getString(R.string.backup_eta_minutes, minutes, seconds)
    }

    val hours = minutes / 60
    val remMinutes = minutes % 60
    return context.getString(R.string.backup_eta_hours, hours, remMinutes)
}

fun parseSpeedToBytesPerSecond(speedStr: String): Long? {
    val parts = speedStr.trim().split(" ")
    if (parts.size < 2) return null
    val number = parts[0].toDoubleOrNull() ?: return null
    val unit = parts[1].uppercase()

    return when {
        unit.startsWith("GB") -> (number * 1024 * 1024 * 1024).toLong()
        unit.startsWith("MB") -> (number * 1024 * 1024).toLong()
        unit.startsWith("KB") -> (number * 1024).toLong()
        unit.startsWith("B") -> number.toLong()
        else -> null
    }
}

@Composable
private fun QueueFilterChips(
    queue: List<UploadItem>,
    selectedFilter: String?,
    onSelectFilter: (String?) -> Unit
) {
    if (queue.isEmpty()) return

    val uploadingCount = queue.count {
        it.status == UploadStatus.UPLOADING ||
        it.status == UploadStatus.HASHING ||
        it.status == UploadStatus.CHECKING ||
        it.status == UploadStatus.COMMITTING
    }
    val failedCount = queue.count { it.status == UploadStatus.FAILED || it.status == UploadStatus.STOPPED }
    val doneCount = queue.count { it.status == UploadStatus.COMPLETED || it.status == UploadStatus.SKIPPED }

    androidx.compose.foundation.lazy.LazyRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        contentPadding = PaddingValues(vertical = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        item {
            com.reiux.lumen.ui.components.ExpressiveFilterChip(
                selected = selectedFilter == null,
                onClick = { onSelectFilter(null) },
                label = { Text("${stringResource(R.string.albums_filter_all)} (${queue.size})", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold) }
            )
        }
        if (uploadingCount > 0) {
            item {
                val isSelected = selectedFilter == "uploading"
                com.reiux.lumen.ui.components.ExpressiveFilterChip(
                    selected = isSelected,
                    onClick = { onSelectFilter(if (isSelected) null else "uploading") },
                    label = { Text(stringResource(R.string.filter_uploading, uploadingCount), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold) }
                )
            }
        }
        if (failedCount > 0) {
            item {
                val isSelected = selectedFilter == "failed"
                com.reiux.lumen.ui.components.ExpressiveFilterChip(
                    selected = isSelected,
                    onClick = { onSelectFilter(if (isSelected) null else "failed") },
                    label = { Text(stringResource(R.string.filter_failed, failedCount), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold) },
                    colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.errorContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onErrorContainer
                    )
                )
            }
        }
        if (doneCount > 0) {
            item {
                val isSelected = selectedFilter == "done"
                com.reiux.lumen.ui.components.ExpressiveFilterChip(
                    selected = isSelected,
                    onClick = { onSelectFilter(if (isSelected) null else "done") },
                    label = { Text(stringResource(R.string.filter_done, doneCount), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold) }
                )
            }
        }
    }
}
