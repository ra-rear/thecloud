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
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showSignInDialog by rememberSaveable { mutableStateOf(false) }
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
            onDismiss = { showBackupActionsSheet = false }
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

    val pureBlack = LocalPureBlack.current
    val liquidGlass = LocalColorOsMode.current
    val isDark = ColorOsStyle.isDark()
    val primaryColor = MaterialTheme.colorScheme.primary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary

    GlassScaffold(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection)
            .drawWithCache {
                if (!liquidGlass) {
                    return@drawWithCache onDrawBehind {}
                }
                val a1 = if (pureBlack && isDark) 0.16f else if (isDark) 0.22f else 0.14f
                val a2 = if (pureBlack && isDark) 0.12f else if (isDark) 0.18f else 0.11f
                val a3 = if (pureBlack && isDark) 0.09f else if (isDark) 0.12f else 0.09f
                val c1 = Offset(size.width * 0.14f, size.height * 0.12f)
                val r1 = size.width * 0.78f
                val b1 = Brush.radialGradient(listOf(primaryColor.copy(alpha = a1), Color.Transparent), c1, r1)
                val c2 = Offset(size.width * 0.92f, size.height * 0.44f)
                val r2 = size.width * 0.72f
                val b2 = Brush.radialGradient(listOf(tertiaryColor.copy(alpha = a2), Color.Transparent), c2, r2)
                val c3 = Offset(size.width * 0.10f, size.height * 0.80f)
                val r3 = size.width * 0.65f
                val b3 = Brush.radialGradient(listOf(Color(0xFF00BFA6).copy(alpha = a3), Color.Transparent), c3, r3)
                onDrawBehind {
                    drawCircle(brush = b1, radius = r1, center = c1)
                    drawCircle(brush = b2, radius = r2, center = c2)
                    drawCircle(brush = b3, radius = r3, center = c3)
                }
            },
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
private fun gphotosAuroraCardColor(): Color {
    val pureBlack = LocalPureBlack.current
    val dark = ColorOsStyle.isDark()
    return when {
        pureBlack && dark -> Color(0xFF0A0A0F).copy(alpha = 0.80f)
        dark -> MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.78f)
        else -> MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.84f)
    }
}

@Composable
private fun gphotosAuroraBorder(): BorderStroke =
    ColorOsStyle.glassBorder(emphasized = false)
        ?: BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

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
            val remainingBytes = remember(queue, currentUploadingItem) {
                queue.filter { it.status == UploadStatus.QUEUED || it.status == UploadStatus.UPLOADING }
                    .sumOf { (it.fileSize - it.bytesUploaded).coerceAtLeast(0L) }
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
                        height = 5.dp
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
    val showExactCounts = !hasMoreItems && (photosCount + videosCount) > 0
    val headerTitle = if (quota != null) {
        "Storage · ${Formatters.bytes(quota.usedByPhotosBytes)}"
    } else {
        "Storage"
    }
    val headerSub = when {
        quota != null -> "${Formatters.bytes(quota.totalUsedBytes)} / ${Formatters.bytes(quota.totalAvailableBytes)}"
        showExactCounts -> "${photosCount + videosCount} items"
        else -> "Quota details"
    }

    val bubbles = listOf(
        GPhotosBubbleSlot(
            0.25f, 0.44f, 118.dp,
            "Photos",
            if (showExactCounts) "$photosCount" else "Browse",
            Color(0xFF7CC5FF), Color(0xFF2563EB),
            onClick = onOpenPhotos
        ),
        GPhotosBubbleSlot(
            0.74f, 0.36f, 104.dp,
            "Videos",
            if (showExactCounts) "$videosCount" else "Browse",
            Color(0xFFC4B0FF), Color(0xFF7C3AED),
            onClick = onOpenVideos
        ),
        GPhotosBubbleSlot(
            0.55f, 0.78f, 64.dp,
            "More",
            "All",
            Color(0xFFA5B4FC), Color(0xFF4F46E5),
            onClick = onOpenMore
        )
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = gphotosAuroraCardColor(),
        border = gphotosAuroraBorder()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(role = Role.Button, onClick = onOpenMore)
                    .padding(horizontal = 2.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = headerTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = headerSub,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(10.dp))
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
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
                            .border(1.dp, Color.White.copy(alpha = 0.34f), CircleShape)
                            .clickable(role = Role.Button, onClick = b.onClick),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = b.sub,
                                fontSize = if (b.diameter >= 100.dp) 14.sp else 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                maxLines = 1
                            )
                            Text(
                                text = b.label,
                                fontSize = if (b.diameter >= 100.dp) 11.sp else 8.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White.copy(alpha = 0.90f),
                                maxLines = 1
                            )
                        }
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
                        border = if (tile.highlighted) {
                            BorderStroke(1.dp, tile.tint.copy(alpha = 0.55f))
                        } else {
                            gphotosAuroraBorder()
                        }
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
                        LiquidGlassProgressBar(progress = { frac }, height = 6.dp)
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
    onDismiss: () -> Unit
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

private var hasPlayedBootAnimation = false

@Composable
private fun BackupTopHeader(
    storageSaverQuality: Boolean,
    useQuota: Boolean
) {
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val motionScheme = MaterialTheme.motionScheme

    var tapSpinAngle by remember { mutableFloatStateOf(0f) }
    val animatedTapSpin by animateFloatAsState(
        targetValue = tapSpinAngle,
        animationSpec = motionScheme.defaultSpatialSpec(),
        label = "iconTapSpin"
    )
    val wordmarkStretchX = remember { Animatable(1.0f) }

    LaunchedEffect(Unit) {
        if (!hasPlayedBootAnimation) {
            hasPlayedBootAnimation = true
            delay(250L)
            tapSpinAngle += 360f
            wordmarkStretchX.animateTo(1.35f, motionScheme.fastSpatialSpec())
            wordmarkStretchX.animateTo(1.0f, motionScheme.defaultSpatialSpec())
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .weight(1f, fill = false)
                .padding(end = 8.dp)
        ) {
            DynamicLumenIcon(
                size = 38.dp,
                rotationAngle = animatedTapSpin
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "G-photos",
                style = MaterialTheme.typography.titleLargeEmphasized,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                modifier = Modifier.graphicsLayer {
                    scaleX = wordmarkStretchX.value
                    transformOrigin = TransformOrigin(0f, 0.5f)
                }
            )
        }

        val statusLabel = "Ready"
        val statusColor = MaterialTheme.colorScheme.primary
        val statusContainer = ColorOsStyle.cardContainerColor(MaterialTheme.colorScheme.surfaceContainer)

        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = statusContainer,
                border = ColorOsStyle.glassBorder()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(statusColor)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = statusColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun AccountStatusCard(
    selectedAccount: GoogleAccount?,
    accounts: List<GoogleAccount> = emptyList(),
    shouldShowSwipeNudge: Boolean = false,
    nudgeReplayNonce: Int = 0,
    onSwipeNudgeShown: () -> Unit = {},
    onSelectAccount: (GoogleAccount) -> Unit = {},
    onNavigateToAccounts: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val motionScheme = MaterialTheme.motionScheme
    var offsetX by remember { mutableFloatStateOf(0f) }
    val animatedOffsetX by animateFloatAsState(
        targetValue = offsetX,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "accountCardSwipeOffset"
    )
    val nudgeOffsetX = remember { Animatable(0f) }

    LaunchedEffect(accounts.size > 1, shouldShowSwipeNudge, nudgeReplayNonce) {
        if (accounts.size > 1 && shouldShowSwipeNudge) {
            val animScale = try {
                android.provider.Settings.Global.getFloat(
                    context.contentResolver,
                    android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
                    1f
                )
            } catch (_: Exception) {
                1f
            }
            if (animScale > 0f) {
                val nudgePx = with(density) { 24.dp.toPx() }
                try {
                    // Wait slightly so any tab transition or scroll-into-view settles first,
                    // and mark shown only after the animation finishes so flipping the state
                    // key doesn't cancel this coroutine mid-flight.
                    delay(500L)
                    nudgeOffsetX.snapTo(0f)
                    nudgeOffsetX.animateTo(
                        targetValue = nudgePx,
                        animationSpec = motionScheme.defaultSpatialSpec()
                    )
                    delay(150L)
                    nudgeOffsetX.animateTo(
                        targetValue = 0f,
                        animationSpec = motionScheme.defaultSpatialSpec()
                    )
                    onSwipeNudgeShown()
                } catch (e: CancellationException) {
                    withContext(NonCancellable) {
                        nudgeOffsetX.snapTo(0f)
                    }
                    throw e
                }
            } else {
                onSwipeNudgeShown()
            }
        }
    }

    val currentIdx = remember(selectedAccount, accounts) {
        accounts.indexOfFirst { it.email.equals(selectedAccount?.email, ignoreCase = true) }
    }

    val swipeThresholdPx = with(density) { 56.dp.toPx() }
    val maxDragPx = with(density) { 84.dp.toPx() }

    val swipeModifier = if (accounts.size > 1 && currentIdx >= 0) {
        Modifier.pointerInput(accounts, currentIdx, swipeThresholdPx, maxDragPx) {
            detectHorizontalDragGestures(
                onDragEnd = {
                    if (offsetX < -swipeThresholdPx) {
                        val nextIdx = (currentIdx + 1) % accounts.size
                        try { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) } catch (_: Exception) {}
                        onSelectAccount(accounts[nextIdx])
                    } else if (offsetX > swipeThresholdPx) {
                        val prevIdx = (currentIdx - 1 + accounts.size) % accounts.size
                        try { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) } catch (_: Exception) {}
                        onSelectAccount(accounts[prevIdx])
                    }
                    offsetX = 0f
                },
                onDragCancel = {
                    offsetX = 0f
                },
                onHorizontalDrag = { _, dragAmount ->
                    offsetX = (offsetX + dragAmount * 0.4f).coerceIn(-maxDragPx, maxDragPx)
                }
            )
        }
    } else Modifier

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by rememberExpressivePressed(interactionSource)
    val cardCorner by animateDpAsState(
        targetValue = if (isPressed) 14.dp else 24.dp,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "accountCardCorner"
    )
    val cardShape = RoundedCornerShape(cardCorner)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                translationX = animatedOffsetX + nudgeOffsetX.value
            }
            .clip(cardShape)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onNavigateToAccounts
            )
            .then(swipeModifier),
        shape = cardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val avatarFile = selectedAccount?.avatarPath?.let { File(it) }
            if (avatarFile != null && avatarFile.exists()) {
                AsyncImage(
                    model = avatarFile,
                    contentDescription = "Avatar",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = selectedAccount?.email?.take(1)?.uppercase() ?: "?",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = selectedAccount?.displayName ?: selectedAccount?.email ?: stringResource(R.string.account_no_selected),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (selectedAccount?.displayName != null) {
                    Text(
                        text = selectedAccount.email,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (selectedAccount == null) {
                ExpressiveTonalButton(
                    onClick = onNavigateToAccounts,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(stringResource(R.string.btn_connect))
                }
            } else {
                Spacer(modifier = Modifier.width(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (accounts.size > 1) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            accounts.forEachIndexed { index, _ ->
                                val isActive = index == currentIdx
                                val dotWidth by animateDpAsState(
                                    targetValue = if (isActive) 18.dp else 6.dp,
                                    animationSpec = motionScheme.fastSpatialSpec(),
                                    label = "accountDotWidth"
                                )
                                val dotColor by animateColorAsState(
                                    targetValue = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                                    animationSpec = motionScheme.fastEffectsSpec(),
                                    label = "accountDotColor"
                                )
                                Box(
                                    modifier = Modifier
                                        .height(6.dp)
                                        .width(dotWidth)
                                        .clip(CircleShape)
                                        .background(dotColor)
                                )
                            }
                        }
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = stringResource(R.string.nav_accounts),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroBackupCard(
    isUploading: Boolean,
    isPaused: Boolean = false,
    uploadSpeed: String?,
    currentUploadingItem: UploadItem?,
    queue: List<UploadItem>,
    completedCount: Int,
    skippedCount: Int = 0,
    conditionNotice: String?,
    hasMissingAlbum: Boolean = false,
    missingAlbum: com.reiux.lumen.data.network.GoogleAlbum? = null,
    isOffline: Boolean = false,
    onOpenAlbums: () -> Unit = {},
    scanState: ScanState = ScanState.Idle,
    accountBlock: AccountBlock? = null,
    selectedAccount: GoogleAccount?,
    onStartBackup: () -> Unit,
    onPauseBackup: () -> Unit = {},
    onResumeBackup: () -> Unit = {},
    onCancelBackup: () -> Unit,
    onCancelScan: () -> Unit = {},
    onSignInAgain: () -> Unit = {},
    onRemoveRestrictedAccount: () -> Unit = {},
    onClearBlock: () -> Unit = {},
    onPickPhotos: () -> Unit,
    onPickFiles: () -> Unit = {}
) {
    val context = LocalContext.current
    var confirmCancelBackup by remember { mutableStateOf(false) }
    var confirmCancelScan by remember { mutableStateOf(false) }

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

    if (accountBlock != null) {
        com.reiux.lumen.ui.components.AccountBlockCard(
            block = accountBlock,
            onSignInAgain = onSignInAgain,
            onRemoveAccount = onRemoveRestrictedAccount,
            onClearBlock = onClearBlock
        )
        return
    }

    if (scanState is ScanState.Scanning) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                ExpressiveLoadingIndicator(
                    size = 52.dp,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.title_indexing_folders),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(modifier = Modifier.height(4.dp))
                val countText = if (scanState.filesFound > 0) {
                    stringResource(R.string.backup_scan_files_found, scanState.filesFound, scanState.currentFolderName)
                } else {
                    stringResource(R.string.backup_scanning_folders)
                }
                Text(
                    text = countText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(12.dp))
                ExpressiveTonalButton(
                    onClick = { confirmCancelScan = true },
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Text(stringResource(R.string.btn_cancel_scan), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
            }
        }
        return
    }

    val totalInQueue = queue.size
    val remainingCount = queue.count {
        it.status == UploadStatus.QUEUED ||
            it.status == UploadStatus.UPLOADING ||
            it.status == UploadStatus.HASHING ||
            it.status == UploadStatus.CHECKING ||
            it.status == UploadStatus.COMMITTING
    }
    val isDone = totalInQueue == 0 || queue.all { it.status == UploadStatus.COMPLETED || it.status == UploadStatus.SKIPPED }
    val completedRecently = !isOffline && !hasMissingAlbum && isDone && queue.isNotEmpty() && (completedCount > 0 || skippedCount > 0) && !isUploading && !isPaused && conditionNotice == null

    if (completedRecently) {
        PlayfulCompletionCelebration(
            completedCount = completedCount,
            skippedCount = skippedCount,
            enabledButtons = selectedAccount != null && !isOffline,
            onStartBackup = onStartBackup,
            onPickPhotos = onPickPhotos,
            onPickFiles = onPickFiles
        )
        return
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(
                containerColor = when {
                    isOffline -> MaterialTheme.colorScheme.tertiaryContainer
                    hasMissingAlbum -> MaterialTheme.colorScheme.errorContainer
                    isPaused -> MaterialTheme.colorScheme.secondaryContainer
                    conditionNotice != null -> MaterialTheme.colorScheme.tertiaryContainer
                    isUploading -> MaterialTheme.colorScheme.primaryContainer
                    else -> MaterialTheme.colorScheme.surfaceContainer
                }
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = when {
                                isOffline -> Icons.Rounded.CloudOff
                                hasMissingAlbum -> Icons.Rounded.Warning
                                isPaused -> Icons.Rounded.Pause
                                conditionNotice != null -> Icons.Rounded.HourglassEmpty
                                isUploading -> Icons.Rounded.CloudUpload
                                else -> Icons.Rounded.CloudDone
                            },
                            contentDescription = null,
                            tint = when {
                                isOffline -> MaterialTheme.colorScheme.onTertiaryContainer
                                hasMissingAlbum -> MaterialTheme.colorScheme.onErrorContainer
                                isPaused -> MaterialTheme.colorScheme.onSecondaryContainer
                                conditionNotice != null -> MaterialTheme.colorScheme.onTertiaryContainer
                                isUploading -> MaterialTheme.colorScheme.onPrimaryContainer
                                else -> MaterialTheme.colorScheme.secondary
                            },
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = when {
                                isOffline -> stringResource(R.string.backup_paused_no_internet)
                                hasMissingAlbum -> stringResource(R.string.title_album_not_found)
                                isPaused -> stringResource(R.string.backup_paused_title)
                                conditionNotice != null -> conditionNotice
                                isUploading -> stringResource(R.string.backup_status_uploading)
                                isDone -> stringResource(R.string.backup_status_ready)
                                else -> stringResource(R.string.backup_status_ready)
                            },
                            style = MaterialTheme.typography.headlineSmallEmphasized,
                            color = when {
                                isOffline -> MaterialTheme.colorScheme.onTertiaryContainer
                                hasMissingAlbum -> MaterialTheme.colorScheme.onErrorContainer
                                isPaused -> MaterialTheme.colorScheme.onSecondaryContainer
                                conditionNotice != null -> MaterialTheme.colorScheme.onTertiaryContainer
                                isUploading -> MaterialTheme.colorScheme.onPrimaryContainer
                                else -> MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (isOffline) {
                    Text(
                        text = stringResource(R.string.backup_offline_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                } else if (hasMissingAlbum) {
                    val albumNickname = missingAlbum?.title ?: stringResource(R.string.backup_target_album_fallback)
                    val accountName = selectedAccount?.displayName ?: selectedAccount?.email ?: stringResource(R.string.accounts_active_fallback)
                    val hasCompletedFiles = completedCount > 0 || queue.any { it.status == UploadStatus.COMPLETED }
                    val bodyText = if (!hasCompletedFiles) {
                        stringResource(R.string.backup_missing_album_desc_uncompleted, albumNickname, accountName)
                    } else {
                        stringResource(R.string.backup_missing_album_desc_completed, albumNickname, accountName)
                    }
                    Text(
                        text = bodyText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                } else if ((isPaused || (conditionNotice == null && isUploading)) && currentUploadingItem != null) {
                val contentColor = if (isPaused) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                } else {
                    MaterialTheme.colorScheme.onPrimaryContainer
                }
                Text(
                    text = currentUploadingItem.fileName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(8.dp))

                val progress = if (currentUploadingItem.fileSize > 0) {
                    currentUploadingItem.bytesUploaded.toFloat() / currentUploadingItem.fileSize.toFloat()
                } else 0f

                val progressValue = progress.coerceIn(0f, 1f)
                LiquidGlassProgressBar(
                    progress = { progressValue },
                    color = contentColor,
                    trackColor = contentColor.copy(alpha = 0.22f),
                    height = 6.dp,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${formatBytes(currentUploadingItem.bytesUploaded)} / ${formatBytes(currentUploadingItem.fileSize)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = contentColor.copy(alpha = 0.85f)
                    )

                    if (isPaused) {
                        Text(
                            text = stringResource(R.string.backup_paused_subtitle, remainingCount),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = contentColor.copy(alpha = 0.85f)
                        )
                    } else if (!uploadSpeed.isNullOrEmpty()) {
                        val remainingBytes = remember(queue, currentUploadingItem) {
                            queue.filter { it.status == UploadStatus.QUEUED || it.status == UploadStatus.UPLOADING }
                                .sumOf { (it.fileSize - it.bytesUploaded).coerceAtLeast(0L) }
                        }
                        val eta = calculateRemainingTimeText(context, remainingBytes, uploadSpeed)
                        val speedLabel = if (!eta.isNullOrBlank()) "$uploadSpeed • $eta" else uploadSpeed

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = speedLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = contentColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            } else if (isPaused) {
                Text(
                    text = stringResource(R.string.backup_paused_subtitle, remainingCount),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                )
            } else if (conditionNotice != null) {
                Text(
                    text = stringResource(R.string.backup_paused_condition, conditionNotice),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
            } else {
                Text(
                    text = if (isDone) stringResource(R.string.backup_idle_subtitle) else stringResource(R.string.backup_queue_count, totalInQueue),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            if (hasMissingAlbum) {
                // Missing album state: single Open Album Manager button replacing the 3 action buttons
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ExpressiveButton(
                        onClick = onOpenAlbums,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Refresh Google Photos Albums")
                    }
                }
            } else if (isPaused) {
                // Paused state: Prominent primary Resume + side-by-side Cancel + paired Pick Photos & Choose from Files
                val buttonsEnabled = selectedAccount != null && !isOffline
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ExpressiveButton(
                            onClick = onResumeBackup,
                            enabled = buttonsEnabled,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.btn_resume_backup),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        ExpressiveTonalButton(
                            onClick = { confirmCancelBackup = true },
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.75f),
                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.btn_cancel_backup),
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilledTonalButton(
                            onClick = onPickPhotos,
                            shapes = ButtonDefaults.shapes(),
                            enabled = buttonsEnabled,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.pick_photos_button),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        FilledTonalButton(
                            onClick = onPickFiles,
                            shapes = ButtonDefaults.shapes(),
                            enabled = buttonsEnabled,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.FolderCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.pick_files_button),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            } else if (isUploading || conditionNotice != null) {
                // When actively uploading or waiting on a condition, provide Pause and Cancel Backup actions
                val buttonsEnabled = selectedAccount != null && !isOffline
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ExpressiveTonalButton(
                            onClick = onPauseBackup,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Pause, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.btn_pause_backup),
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        ExpressiveTonalButton(
                            onClick = { confirmCancelBackup = true },
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.75f),
                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.btn_cancel_backup),
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilledTonalButton(
                            onClick = onPickPhotos,
                            shapes = ButtonDefaults.shapes(),
                            enabled = buttonsEnabled,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.pick_photos_button),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        FilledTonalButton(
                            onClick = onPickFiles,
                            shapes = ButtonDefaults.shapes(),
                            enabled = buttonsEnabled,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.FolderCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.pick_files_button),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            } else {
                // Idle state: Prominent primary Sync Folders + paired secondary Pick Photos & Choose from Files
                val buttonsEnabled = selectedAccount != null && !isOffline
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ExpressiveButton(
                        onClick = onStartBackup,
                        enabled = buttonsEnabled,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.btn_sync_folders))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilledTonalButton(
                            onClick = onPickPhotos,
                            shapes = ButtonDefaults.shapes(),
                            enabled = buttonsEnabled,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.pick_photos_button),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        FilledTonalButton(
                            onClick = onPickFiles,
                            shapes = ButtonDefaults.shapes(),
                            enabled = buttonsEnabled,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.FolderCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.pick_files_button),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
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
                        onRetry?.invoke()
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
                        UploadStatus.UPLOADING -> stringResource(R.string.status_uploading_bytes, formatBytes(item.bytesUploaded), formatBytes(item.fileSize))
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
