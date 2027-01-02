package com.drdisagree.teledrive.presentation.preview

import com.drdisagree.teledrive.presentation.components.glass.GlassBackdrop
import com.drdisagree.teledrive.presentation.preview.pdf.PdfViewer
import com.drdisagree.teledrive.presentation.components.glass.GlassStyles
import com.drdisagree.teledrive.presentation.components.glass.liquidGlass
import com.drdisagree.teledrive.presentation.components.glass.rememberGlassBackdrop
import com.drdisagree.teledrive.presentation.components.glass.glassSource
import com.drdisagree.teledrive.presentation.components.glass.LocalLiquidGlass
import com.drdisagree.teledrive.presentation.components.glass.LocalGlassMenuBackdrop
import com.drdisagree.teledrive.presentation.components.glass.LocalGlassBackdrop
import com.drdisagree.teledrive.presentation.components.glass.LocalGlassCapturePage
import com.drdisagree.teledrive.presentation.components.glass.GlassToolbarTitle
import com.drdisagree.teledrive.presentation.components.glass.GlassToolbarItem
import com.drdisagree.teledrive.presentation.components.glass.GlassDropdownMenu
import com.drdisagree.teledrive.presentation.components.FileThumbnail
import com.drdisagree.teledrive.presentation.theme.ColorOsStyle
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.CompositionLocalProvider
import android.annotation.SuppressLint
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.net.Uri
import android.view.KeyEvent
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Search
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Surface
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import com.drdisagree.teledrive.core.files.MimeTypes
import com.drdisagree.teledrive.core.media.PipController
import com.drdisagree.teledrive.core.media.StreamingService
import com.drdisagree.teledrive.core.media.TelegramDataSourceFactory
import com.drdisagree.teledrive.domain.model.DriveFile
import com.drdisagree.teledrive.domain.model.FileCategory
import com.drdisagree.teledrive.domain.model.LinkMetadata
import com.drdisagree.teledrive.presentation.common.CollectSnackbarMessages
import com.drdisagree.teledrive.presentation.common.Formatters
import com.drdisagree.teledrive.presentation.common.LinkedText
import com.drdisagree.teledrive.presentation.common.MarkdownText
import com.drdisagree.teledrive.presentation.common.add
import com.drdisagree.teledrive.presentation.common.normalizeUrl
import com.drdisagree.teledrive.presentation.common.scaledBy
import com.drdisagree.teledrive.presentation.common.soleUrlOf
import com.drdisagree.teledrive.presentation.components.ConfirmDialog
import com.drdisagree.teledrive.presentation.components.EmptyState
import com.drdisagree.teledrive.presentation.components.ErrorState
import com.drdisagree.teledrive.presentation.components.FileInfoSheet
import com.drdisagree.teledrive.presentation.components.FocusRingHost
import com.drdisagree.teledrive.presentation.components.LiquidGlassProgressBar
import com.drdisagree.teledrive.presentation.components.LoadingState
import com.drdisagree.teledrive.presentation.components.ProvideColorOsStretchOverscroll
import com.drdisagree.teledrive.presentation.components.RenameDialog
import com.drdisagree.teledrive.presentation.components.colorOsSpringPress
import com.drdisagree.teledrive.presentation.components.glass.LocalGlassMenuBackdrop
import com.drdisagree.teledrive.presentation.components.iconFor
import com.drdisagree.teledrive.presentation.theme.LocalOverscrollStretch
import com.drdisagree.teledrive.presentation.platform.LocalImageClipboard
import com.drdisagree.teledrive.presentation.platform.rememberIsTv
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.common_actions
import com.drdisagree.teledrive.resources.info_details
import com.drdisagree.teledrive.resources.common_back
import com.drdisagree.teledrive.resources.common_clear
import com.drdisagree.teledrive.resources.common_done
import com.drdisagree.teledrive.resources.common_collapse
import com.drdisagree.teledrive.resources.common_download
import com.drdisagree.teledrive.resources.common_expand
import com.drdisagree.teledrive.resources.common_free_space
import com.drdisagree.teledrive.resources.common_move_trash
import com.drdisagree.teledrive.resources.common_rename
import com.drdisagree.teledrive.resources.common_rename_file
import com.drdisagree.teledrive.resources.common_upload
import com.drdisagree.teledrive.resources.file_count
import com.drdisagree.teledrive.resources.files_hide
import com.drdisagree.teledrive.resources.files_unhide
import com.drdisagree.teledrive.resources.folder_count
import com.drdisagree.teledrive.resources.item_count
import com.drdisagree.teledrive.resources.note_edit_action
import com.drdisagree.teledrive.resources.preview_add_favorites
import com.drdisagree.teledrive.resources.preview_archive
import com.drdisagree.teledrive.resources.preview_copy_image
import com.drdisagree.teledrive.resources.preview_copy_image_failed
import com.drdisagree.teledrive.resources.preview_image_copied
import com.drdisagree.teledrive.resources.preview_archive_format_title
import com.drdisagree.teledrive.resources.preview_archive_packed_summary
import com.drdisagree.teledrive.resources.preview_archive_packed_summary_saved
import com.drdisagree.teledrive.resources.preview_chevron
import com.drdisagree.teledrive.resources.preview_confirm_trash_file_message
import com.drdisagree.teledrive.resources.preview_download_view
import com.drdisagree.teledrive.resources.preview_extraction_supported_yet_download
import com.drdisagree.teledrive.resources.preview_file_info
import com.drdisagree.teledrive.resources.preview_move_to_trash
import com.drdisagree.teledrive.resources.preview_no_player_app
import com.drdisagree.teledrive.resources.preview_no_preview
import com.drdisagree.teledrive.resources.preview_play_in_another_app
import com.drdisagree.teledrive.resources.preview_preparing
import com.drdisagree.teledrive.resources.preview_progress_bytes
import com.drdisagree.teledrive.resources.preview_remove_favorites
import com.drdisagree.teledrive.resources.preview_requires_download
import com.drdisagree.teledrive.resources.preview_share_chooser_title
import com.drdisagree.teledrive.resources.preview_share_copy
import com.drdisagree.teledrive.resources.preview_open_with
import com.drdisagree.teledrive.resources.preview_stream_failed
import com.drdisagree.teledrive.resources.preview_truncated_download_view
import com.drdisagree.teledrive.resources.preview_unarchive
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
@androidx.annotation.OptIn(UnstableApi::class)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PreviewScreen(
    onBack: () -> Unit,
    onEditNote: (String, String) -> Unit,
    viewModel: PreviewViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val infoTarget by viewModel.infoTarget.collectAsStateWithLifecycle()
    val backgroundPlayback by viewModel.backgroundPlayback.collectAsStateWithLifecycle()
    val preferredAudioLanguage by viewModel.preferredAudioLanguage.collectAsStateWithLifecycle()
    val preferredSubtitleLanguage by
    viewModel.preferredSubtitleLanguage.collectAsStateWithLifecycle()
    val storedTextScale by viewModel.textScale.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val playScope = rememberCoroutineScope()
    val noPlayerMessage = stringResource(Res.string.preview_no_player_app)
    val streamFailedMessage = stringResource(Res.string.preview_stream_failed)
    val shareChooserTitle = stringResource(Res.string.preview_share_chooser_title)
    val openWithTitle = stringResource(Res.string.preview_open_with)
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var searchMatchIndex by remember { mutableIntStateOf(0) }
    var searchCurrent by remember { mutableIntStateOf(0) }
    var searchTotal by remember { mutableIntStateOf(0) }
    val imageClipboard = LocalImageClipboard.current
    val imageCopiedMessage = stringResource(Res.string.preview_image_copied)
    val copyFailedMessage = stringResource(Res.string.preview_copy_image_failed)
    val dataSourceFactory = koinInject<TelegramDataSourceFactory>()

    var renameTarget by remember { mutableStateOf<DriveFile?>(null) }
    var deleteTarget by remember { mutableStateOf<DriveFile?>(null) }
    var showOverflow by remember { mutableStateOf(false) }

    val deleteConsentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) viewModel.retryLocalCopyRemoval()
    }

    CollectSnackbarMessages(viewModel.messages, snackbarHostState)
    LaunchedEffect(Unit) {
        viewModel.deleteConsentRequests.collect { request ->
            deleteConsentLauncher.launch(IntentSenderRequest.Builder(request).build())
        }
    }
    LaunchedEffect(state.closed) {
        if (state.closed) onBack()
    }

    if (!state.ready) {
        LoadingState()
        return
    }
    if (state.files.isEmpty()) {
        onBack()
        return
    }

    val pagerState = rememberPagerState(
        initialPage = state.initialIndex.coerceAtMost(state.files.lastIndex),
        pageCount = { state.files.size }
    )
    val pagedFile = state.files[pagerState.currentPage.coerceAtMost(state.files.lastIndex)]
    // The pager holds a snapshot, so the open row is read live and edits made elsewhere show at
    // once.
    val liveFile by remember(pagedFile.id) { viewModel.observeFile(pagedFile.id) }
        .collectAsStateWithLifecycle(initialValue = pagedFile)
    val currentFile = liveFile ?: pagedFile

    // The bottom dock already offers Info for everything except the video/audio players.
    val infoInBottomDock = currentFile.category != FileCategory.VIDEO &&
            currentFile.category != FileCategory.AUDIO

    val currentContent by viewModel.contentFor(currentFile).collectAsStateWithLifecycle()
    val isSearchableDocument = currentContent is PreviewContent.Pdf ||
        currentContent is PreviewContent.PlainText ||
        currentContent is PreviewContent.Spreadsheet ||
        currentContent is PreviewContent.Archive
    LaunchedEffect(currentFile.id) {
        searchOpen = false
        searchQuery = ""
        searchMatchIndex = 0
        searchCurrent = 0
        searchTotal = 0
    }
    val immersive = currentFile.category == FileCategory.IMAGE ||
            currentFile.category == FileCategory.VIDEO ||
            MimeTypes.isPdf(currentFile.mimeType) ||
            com.drdisagree.teledrive.presentation.preview.document.DocumentFormat.of(currentFile.name) ==
            com.drdisagree.teledrive.presentation.preview.document.DocumentFormat.EPUB
    var chromeVisible by remember { mutableStateOf(true) }
    val playerSession = remember { PlayerSession() }
    val inPipMode by koinInject<PipController>().inPipMode.collectAsStateWithLifecycle()
    val chromeShown = (chromeVisible || !immersive) && !inPipMode

    val view = LocalView.current
    val activity = LocalActivity.current

    LaunchedEffect(chromeShown, activity) {
        val window = activity?.window ?: return@LaunchedEffect
        val controller = WindowInsetsControllerCompat(window, view)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (chromeShown) controller.show(WindowInsetsCompat.Type.systemBars())
        else controller.hide(WindowInsetsCompat.Type.systemBars())
    }

    DisposableEffect(activity) {
        onDispose {
            val window = activity?.window ?: return@onDispose
            WindowInsetsControllerCompat(window, view)
                .show(WindowInsetsCompat.Type.systemBars())
            if (activity.requestedOrientation != ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED) {
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
            if (window.attributes.screenBrightness >= 0f) {
                window.attributes = window.attributes.apply {
                    screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                }
            }
        }
    }

    val tv = rememberIsTv()
    val stageFocus = remember { FocusRequester() }
    val backFocus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val pageScope = rememberCoroutineScope()
    var stageFocused by remember { mutableStateOf(false) }
    var focusTopBarOnShow by remember { mutableStateOf(false) }
    var isCurrentPageZoomed by remember { mutableStateOf(false) }
    LaunchedEffect(pagerState.currentPage) {
        isCurrentPageZoomed = false
    }
    LaunchedEffect(tv) {
        if (tv) runCatching { stageFocus.requestFocus() }
    }
    LaunchedEffect(chromeShown, focusTopBarOnShow) {
        if (!chromeShown || !focusTopBarOnShow) return@LaunchedEffect
        focusTopBarOnShow = false
        withFrameNanos { }
        runCatching { backFocus.requestFocus() }
    }

    val previewBackdrop = if (LocalLiquidGlass.current) rememberGlassBackdrop() else null
    ProvideColorOsStretchOverscroll(enabled = LocalOverscrollStretch.current) {
        CompositionLocalProvider(LocalGlassMenuBackdrop provides previewBackdrop) {
            Scaffold(
                contentWindowInsets = WindowInsets(0),
                snackbarHost = { SnackbarHost(snackbarHostState) }
            ) { _ ->
        Box(modifier = Modifier.fillMaxSize()) {
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = !isCurrentPageZoomed,
                beyondViewportPageCount = 1,
                modifier = Modifier
                    .fillMaxSize()
                    .glassSource(previewBackdrop)
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                    .focusRequester(stageFocus)
                    .onFocusChanged { stageFocused = it.isFocused }
                    .onKeyEvent { event ->
                        if (!stageFocused || event.type != KeyEventType.KeyDown) {
                            return@onKeyEvent false
                        }
                        val keyCode = event.nativeKeyEvent.keyCode
                        val target = when (keyCode) {
                            KeyEvent.KEYCODE_DPAD_LEFT -> pagerState.currentPage - 1
                            KeyEvent.KEYCODE_DPAD_RIGHT -> pagerState.currentPage + 1
                            else -> null
                        }
                        when {
                            target != null -> {
                                if (target in state.files.indices) {
                                    pageScope.launch { pagerState.animateScrollToPage(target) }
                                }
                                true
                            }

                            keyCode == KeyEvent.KEYCODE_DPAD_UP -> {
                                chromeVisible = true
                                focusTopBarOnShow = true
                                true
                            }

                            RemoteKeys.isSelect(keyCode) -> {
                                chromeVisible = !chromeVisible
                                true
                            }

                            else -> false
                        }
                    }
                    .focusable(),
                key = { state.files[it].id }
            ) { page ->
                val file = state.files[page]
                val content by viewModel.contentFor(file).collectAsStateWithLifecycle()
                PreviewPage(
                    loadLinkMetadata = { url -> if (file.isEncrypted) null else viewModel.linkPreview(url) },
                    storedTextScale = storedTextScale,
                    onTextScaleChange = viewModel::setTextScale,
                    file = file,
                    content = content,
                    isActivePage = pagerState.currentPage == page,
                    dataSourceFactory = dataSourceFactory,
                    onDownload = { viewModel.download(file) },
                    chromeVisible = chromeVisible,
                    chromeHeld = showOverflow || searchOpen,
                    searchQuery = if (searchOpen && pagerState.currentPage == page) searchQuery else "",
                    activeSearchIndex = searchMatchIndex,
                    onSearchStats = { cur, tot ->
                        if (pagerState.currentPage == page) {
                            searchCurrent = cur
                            searchTotal = tot
                        }
                    },
                    allowBackgroundPlayback = backgroundPlayback,
                    preferredAudioLanguage = preferredAudioLanguage,
                    preferredSubtitleLanguage = preferredSubtitleLanguage,
                    onPreferredAudioLanguage = viewModel::setPreferredAudioLanguage,
                    onPreferredSubtitleLanguage = viewModel::setPreferredSubtitleLanguage,
                    onToggleChrome = { chromeVisible = !chromeVisible },
                    onChromeRequested = { visible -> chromeVisible = visible },
                    onSwipeUpInfo = { viewModel.showInfo(file) },
                    onZoomedChanged = { zoomed ->
                        if (pagerState.currentPage == page) isCurrentPageZoomed = zoomed
                    },
                    resumePosition = { viewModel.resumePosition(file.id) },
                    onSavePosition = { positionMs, durationMs ->
                        viewModel.savePlaybackPosition(file.id, positionMs, durationMs)
                    },
                    playerSession = playerSession
                )
            }

            AnimatedVisibility(
                visible = chromeShown,
                enter = slideInVertically { height -> -height } + fadeIn(),
                exit = slideOutVertically { height -> -height } + fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .onPreviewKeyEvent { event ->
                        val down = event.type == KeyEventType.KeyDown &&
                                event.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_DOWN
                        if (!down || focusManager.moveFocus(FocusDirection.Down)) {
                            return@onPreviewKeyEvent down
                        }
                        runCatching { stageFocus.requestFocus() }
                        true
                    }
            ) {
                CompositionLocalProvider(
                    LocalGlassBackdrop provides previewBackdrop,
                    LocalGlassMenuBackdrop provides previewBackdrop,
                    LocalGlassCapturePage provides false
                ) {
                    val isMediaFile = currentFile.category == FileCategory.IMAGE ||
                            currentFile.category == FileCategory.VIDEO
                    val timestampMs = currentFile.createdAt.takeIf { it > 0L }
                    val topDateText = remember(timestampMs) {
                        timestampMs?.let {
                            SimpleDateFormat("d MMMM", Locale.getDefault()).format(Date(it))
                        }
                    }
                    val topTimeText = remember(timestampMs) {
                        timestampMs?.let {
                            SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(it))
                        }
                    }
                    TopAppBar(
                        title = {
                            GlassToolbarTitle {
                                if (isMediaFile && topDateText != null && topTimeText != null) {
                                    Column {
                                        Text(
                                            text = topDateText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = topTimeText,
                                            maxLines = 1,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                } else {
                                    Text(
                                        currentFile.name,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                            }
                        },
                        navigationIcon = {
                            GlassToolbarItem {
                                IconButton(
                                    onClick = onBack,
                                    modifier = Modifier
                                        .colorOsSpringPress(0.90f)
                                        .focusRequester(backFocus)
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = stringResource(Res.string.common_back)
                                    )
                                }
                            }
                        },
                        actions = {
                            GlassToolbarItem {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (isSearchableDocument) {
                                        IconButton(
                                            onClick = {
                                                searchOpen = !searchOpen
                                                if (!searchOpen) {
                                                    searchQuery = ""
                                                    searchMatchIndex = 0
                                                    searchCurrent = 0
                                                    searchTotal = 0
                                                }
                                            },
                                            modifier = Modifier.colorOsSpringPress(0.90f)
                                        ) {
                                            Icon(
                                                imageVector = if (searchOpen) Icons.Filled.Close else Icons.Filled.Search,
                                                contentDescription = if (searchOpen) stringResource(Res.string.common_done) else "Search"
                                            )
                                        }
                                    }
                                    if (!infoInBottomDock) {
                                        IconButton(
                                            onClick = { viewModel.showInfo(currentFile) },
                                            modifier = Modifier.colorOsSpringPress(0.90f)
                                        ) {
                                            Icon(
                                                Icons.Outlined.Info,
                                                contentDescription = stringResource(Res.string.info_details)
                                            )
                                        }
                                    }
                                    Box {
                                        IconButton(
                                            onClick = { showOverflow = true },
                                            modifier = Modifier.colorOsSpringPress(0.90f)
                                        ) {
                                            Icon(
                                                Icons.Filled.MoreVert,
                                                contentDescription = stringResource(Res.string.common_actions)
                                            )
                                        }
                                        GlassDropdownMenu(
                                            expanded = showOverflow,
                                            onDismissRequest = { showOverflow = false }
                                        ) {
                                            FocusRingHost {
                                                DropdownMenuItem(
                                                    modifier = Modifier.colorOsSpringPress(),
                                                    text = { Text(stringResource(Res.string.info_details)) },
                                                    onClick = {
                                                        showOverflow = false
                                                        viewModel.showInfo(currentFile)
                                                    }
                                                )
                                                DropdownMenuItem(
                                                    modifier = Modifier.colorOsSpringPress(),
                                                    text = {
                                                        Text(
                                                            if (currentFile.isFavorite) stringResource(Res.string.preview_remove_favorites)
                                                            else stringResource(Res.string.preview_add_favorites)
                                                        )
                                                    },
                                                    onClick = {
                                                        showOverflow = false
                                                        viewModel.setFavorite(
                                                            currentFile,
                                                            !currentFile.isFavorite
                                                        )
                                                    }
                                                )
                                                if (currentFile.category == FileCategory.VIDEO ||
                                                    currentFile.category == FileCategory.AUDIO
                                                ) {
                                                    DropdownMenuItem(
                                                        modifier = Modifier.colorOsSpringPress(),
                                                        text = {
                                                            Text(stringResource(Res.string.preview_play_in_another_app))
                                                        },
                                                        onClick = {
                                                            showOverflow = false
                                                            val target = currentFile
                                                            playScope.launch {
                                                                val failure = playInAnotherApp(
                                                                    context,
                                                                    target,
                                                                    viewModel
                                                                )
                                                                when (failure) {
                                                                    PlayFailure.NO_APP -> noPlayerMessage
                                                                    PlayFailure.NO_STREAM -> streamFailedMessage
                                                                    null -> null
                                                                }?.let { message ->
                                                                    Toast
                                                                        .makeText(context, message, Toast.LENGTH_SHORT)
                                                                        .show()
                                                                }
                                                            }
                                                        }
                                                    )
                                                }
                                                val imagePath = viewModel.copyableImagePath(currentFile)
                                                if (imagePath != null) {
                                                    DropdownMenuItem(
                                                        modifier = Modifier.colorOsSpringPress(),
                                                        text = { Text(stringResource(Res.string.preview_copy_image)) },
                                                        onClick = {
                                                            showOverflow = false
                                                            val mimeType = currentFile.mimeType
                                                            playScope.launch {
                                                                val copied = imageClipboard.copy(imagePath, mimeType)
                                                                val message = when {
                                                                    !copied -> copyFailedMessage
                                                                    imageClipboard.confirmsCopy -> null
                                                                    else -> imageCopiedMessage
                                                                }
                                                                message?.let {
                                                                    Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
                                                                }
                                                            }
                                                        }
                                                    )
                                                }
                                                val openablePath = viewModel.openablePath(currentFile)
                                                if (openablePath != null &&
                                                    currentFile.category != FileCategory.VIDEO &&
                                                    currentFile.category != FileCategory.AUDIO
                                                ) {
                                                    DropdownMenuItem(
                                                        modifier = Modifier.colorOsSpringPress(),
                                                        text = { Text(stringResource(Res.string.preview_open_with)) },
                                                        onClick = {
                                                            showOverflow = false
                                                            openWith(
                                                                context,
                                                                openablePath,
                                                                currentFile.mimeType,
                                                                openWithTitle
                                                            )
                                                        }
                                                    )
                                                }
                                                if (currentFile.hasLocalCopy && currentFile.category != FileCategory.IMAGE) {
                                                    DropdownMenuItem(
                                                        modifier = Modifier.colorOsSpringPress(),
                                                        text = { Text(stringResource(Res.string.preview_share_copy)) },
                                                        onClick = {
                                                            showOverflow = false
                                                            shareFile(context, currentFile, shareChooserTitle)
                                                        }
                                                    )
                                                }
                                                if (currentFile.hasRemoteCopy && !currentFile.hasLocalCopy) {
                                                    DropdownMenuItem(
                                                        modifier = Modifier.colorOsSpringPress(),
                                                        text = { Text(stringResource(Res.string.common_download)) },
                                                        onClick = {
                                                            showOverflow = false
                                                            viewModel.download(currentFile)
                                                        }
                                                    )
                                                }
                                                if (!currentFile.hasRemoteCopy) {
                                                    DropdownMenuItem(
                                                        modifier = Modifier.colorOsSpringPress(),
                                                        text = { Text(stringResource(Res.string.common_upload)) },
                                                        onClick = {
                                                            showOverflow = false
                                                            viewModel.upload(currentFile)
                                                        }
                                                    )
                                                }
                                                if (currentFile.hasRemoteCopy && currentFile.hasLocalCopy) {
                                                    DropdownMenuItem(
                                                        modifier = Modifier.colorOsSpringPress(),
                                                        text = { Text(stringResource(Res.string.common_free_space)) },
                                                        onClick = {
                                                            showOverflow = false
                                                            viewModel.freeUpSpace(currentFile)
                                                        }
                                                    )
                                                }
                                                DropdownMenuItem(
                                                    modifier = Modifier.colorOsSpringPress(),
                                                    text = {
                                                        Text(
                                                            if (currentFile.isHidden) stringResource(Res.string.files_unhide)
                                                            else stringResource(Res.string.files_hide)
                                                        )
                                                    },
                                                    onClick = {
                                                        showOverflow = false
                                                        viewModel.setHidden(currentFile, !currentFile.isHidden)
                                                    }
                                                )
                                                DropdownMenuItem(
                                                    modifier = Modifier.colorOsSpringPress(),
                                                    text = {
                                                        Text(
                                                            if (currentFile.isArchived) stringResource(Res.string.preview_unarchive)
                                                            else stringResource(Res.string.preview_archive)
                                                        )
                                                    },
                                                    onClick = {
                                                        showOverflow = false
                                                        viewModel.setArchived(
                                                            currentFile,
                                                            !currentFile.isArchived
                                                        )
                                                    }
                                                )

                                                if (currentFile.category != FileCategory.IMAGE) {
                                                    DropdownMenuItem(
                                                        modifier = Modifier.colorOsSpringPress(),
                                                        text = { Text(stringResource(Res.string.common_move_trash)) },
                                                        onClick = {
                                                            showOverflow = false
                                                            deleteTarget = currentFile
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = if (previewBackdrop != null) {
                                Color.Transparent
                            } else {
                                MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                            }
                        )
                    )
                }
            }

            // Clean, minimal floating Document Search bar (PDF, Text, Markdown, Spreadsheet, Archive)
            AnimatedVisibility(
                visible = searchOpen && isSearchableDocument,
                enter = slideInVertically { -it } + fadeIn(),
                exit = slideOutVertically { -it } + fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = PreviewTopBarHeight + 4.dp, start = 14.dp, end = 14.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.95f),
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Search in document…",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                    maxLines = 1
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = {
                                    searchQuery = it
                                    searchMatchIndex = 0
                                },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (searchQuery.isNotBlank()) {
                            Text(
                                text = if (searchTotal > 0) "$searchCurrent/$searchTotal" else "0",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = if (searchTotal > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(horizontal = 6.dp)
                            )
                            val canStep = (currentContent is PreviewContent.Pdf || currentContent is PreviewContent.Spreadsheet) && searchTotal > 1
                            if (canStep) {
                                IconButton(
                                    onClick = { searchMatchIndex-- },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Previous", modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = { searchMatchIndex++ },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Next", modifier = Modifier.size(18.dp))
                                }
                            }
                            IconButton(
                                onClick = {
                                    searchQuery = ""
                                    searchMatchIndex = 0
                                    searchCurrent = 0
                                    searchTotal = 0
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = stringResource(Res.string.common_clear), modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }

            val showPhotoDock = chromeShown && infoInBottomDock
            AnimatedVisibility(
                visible = showPhotoDock,
                enter = slideInVertically { height -> height } + fadeIn(),
                exit = slideOutVertically { height -> height } + fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 12.dp)
            ) {
                CompositionLocalProvider(LocalGlassBackdrop provides previewBackdrop) {
                    PreviewBottomDock(
                        files = state.files,
                        currentIndex = pagerState.currentPage,
                        currentFile = currentFile,
                        backdrop = previewBackdrop,
                        onJumpToIndex = { targetIdx ->
                            pageScope.launch { pagerState.animateScrollToPage(targetIdx) }
                        },
                        onShare = {
                            if (currentFile.hasLocalCopy) {
                                shareFile(context, currentFile, shareChooserTitle)
                            } else {
                                Toast.makeText(context, "Downloading copy to share...", Toast.LENGTH_SHORT).show()
                                viewModel.download(currentFile)
                            }
                        },
                        onToggleFavorite = {
                            viewModel.setFavorite(currentFile, !currentFile.isFavorite)
                        },
                        onEdit = {
                            if (MimeTypes.isText(currentFile.mimeType)) {
                                onEditNote(
                                    currentFile.id,
                                    currentFile.name.substringBeforeLast('.')
                                )
                            } else {
                                renameTarget = currentFile
                            }
                        },
                        onDelete = { deleteTarget = currentFile },
                        onInfo = { viewModel.showInfo(currentFile) }
                    )
                }
            }

        }
            }
        }
    }

    renameTarget?.let { file ->
        RenameDialog(
            title = stringResource(Res.string.common_rename_file),
            initialValue = file.name,
            confirmLabel = stringResource(Res.string.common_rename),
            onConfirm = {
                viewModel.rename(file, it)
                renameTarget = null
            },
            onDismiss = { renameTarget = null }
        )
    }
    deleteTarget?.let { file ->
        ConfirmDialog(
            title = stringResource(Res.string.preview_move_to_trash),
            message = stringResource(Res.string.preview_confirm_trash_file_message, file.name),
            confirmLabel = stringResource(Res.string.common_move_trash),
            destructive = true,
            onConfirm = {
                viewModel.moveToTrash(file)
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null }
        )
    }
    infoTarget?.let { file ->
        FileInfoSheet(file = file, onDismiss = viewModel::dismissInfo)
    }

}

@androidx.annotation.OptIn(UnstableApi::class)
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PreviewPage(
    file: DriveFile,
    content: PreviewContent,
    isActivePage: Boolean,
    dataSourceFactory: TelegramDataSourceFactory,
    onDownload: () -> Unit,
    chromeVisible: Boolean,
    chromeHeld: Boolean,
    searchQuery: String = "",
    activeSearchIndex: Int = 0,
    onSearchStats: ((current: Int, total: Int) -> Unit)? = null,
    allowBackgroundPlayback: Boolean,
    preferredAudioLanguage: String,
    preferredSubtitleLanguage: String,
    onPreferredAudioLanguage: (String) -> Unit,
    onPreferredSubtitleLanguage: (String) -> Unit,
    onToggleChrome: () -> Unit,
    onChromeRequested: (Boolean) -> Unit,
    onSwipeUpInfo: () -> Unit,
    onZoomedChanged: (Boolean) -> Unit = {},
    resumePosition: suspend () -> Long = { 0L },
    onSavePosition: (Long, Long) -> Unit = { _, _ -> },
    loadLinkMetadata: suspend (String) -> LinkMetadata?,
    playerSession: PlayerSession,
    storedTextScale: Float,
    onTextScaleChange: (Float) -> Unit
) {
    // One state for the screen's life: re-creating it on save would leave the gesture writing to a
    // state nothing renders.
    var textScale by remember { mutableFloatStateOf(storedTextScale) }
    LaunchedEffect(storedTextScale) {
        if (storedTextScale != textScale) textScale = storedTextScale
    }
    val pinchToScale = Modifier.pointerInput(file.id) {
        awaitEachGesture {
            do {
                val event = awaitPointerEvent()
                if (event.changes.count { it.pressed } >= 2) {
                    val zoom = event.calculateZoom()
                    if (zoom != 1f) {
                        textScale = (textScale * zoom).coerceIn(TEXT_SCALE_MIN, TEXT_SCALE_MAX)
                        event.changes.forEach { it.consume() }
                    }
                }
            } while (event.changes.any { it.pressed })
        }
    }
    // Written once the pinch settles, not on every frame of the gesture.
    LaunchedEffect(textScale) {
        if (textScale != storedTextScale) {
            delay(TEXT_SCALE_SAVE_DELAY_MS.milliseconds)
            onTextScaleChange(textScale)
        }
    }
    when (content) {
        is PreviewContent.Loading -> LoadingState()
        is PreviewContent.DownloadProgress -> Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 48.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(Res.string.preview_preparing, file.name),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(bottom = 20.dp)
            )
            if (content.total > 0) {
                LiquidGlassProgressBar(
                    progress = {
                        (content.transferred.toFloat() / content.total).coerceIn(0f, 1f)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    height = 5.dp
                )
            } else {
                LiquidGlassProgressBar(modifier = Modifier.fillMaxWidth(), height = 5.dp)
            }
            Text(
                text = stringResource(
                    Res.string.preview_progress_bytes,
                    Formatters.bytes(content.transferred),
                    Formatters.bytes(content.total)
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 12.dp)
            )
        }

        is PreviewContent.Image -> ZoomableImage(
            model = content.model,
            contentDescription = file.name,
            onTap = onToggleChrome,
            onSwipeUp = onSwipeUpInfo,
            onZoomedChanged = onZoomedChanged
        )

        is PreviewContent.LocalMedia,
        is PreviewContent.StreamedMedia ->
            MediaPlayer(
                content = content,
                title = file.name,
                fileId = file.id,
                dataSourceFactory = dataSourceFactory,
                isActivePage = isActivePage,
                controlsVisible = chromeVisible,
                controlsHeld = chromeHeld,
                allowBackgroundPlayback = allowBackgroundPlayback,
                preferredAudioLanguage = preferredAudioLanguage,
                preferredSubtitleLanguage = preferredSubtitleLanguage,
                onPreferredAudioLanguage = onPreferredAudioLanguage,
                onPreferredSubtitleLanguage = onPreferredSubtitleLanguage,
                onControlsVisibilityChanged = onChromeRequested,
                resumePosition = resumePosition,
                onSavePosition = onSavePosition,
                session = playerSession
            )

        is PreviewContent.Pdf -> PdfViewer(
            path = content.path,
            contentPadding = previewContentPadding(),
            onTap = { onChromeRequested(!chromeVisible) },
            searchQuery = searchQuery,
            activeSearchIndex = activeSearchIndex,
            onSearchStats = onSearchStats,
            failure = {
                ErrorState(message = "Couldn't read this document")
            }
        )
        is PreviewContent.PlainText -> if (soleUrlOf(content.text) != null) {
            val url = normalizeUrl(soleUrlOf(content.text).orEmpty())
            val linkContext = LocalContext.current
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .then(pinchToScale)
                    .padding(previewContentPadding())
            ) {
                SavedLink(
                    textScale = textScale,
                    url = url,
                    onOpen = { openUrl(linkContext, url) },
                    loadMetadata = loadLinkMetadata
                )
            }
        } else Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .then(pinchToScale)
                .padding(previewContentPadding())
        ) {
            val linkContext = LocalContext.current
            if (MimeTypes.isMarkdown(file.mimeType)) {
                if (searchQuery.isNotBlank()) {
                    val hlBg = MaterialTheme.colorScheme.primaryContainer
                    val hlFg = MaterialTheme.colorScheme.onPrimaryContainer
                    val (annotated, total) = remember(content.text, searchQuery, hlBg, hlFg) {
                        highlightTextMatches(content.text, searchQuery, hlBg, hlFg)
                    }
                    LaunchedEffect(total, searchQuery) {
                        onSearchStats?.invoke(if (total > 0) 1 else 0, total)
                    }
                    Text(
                        text = annotated,
                        style = MaterialTheme.typography.bodyMedium
                            .copy(color = MaterialTheme.colorScheme.onSurface)
                            .scaledBy(textScale)
                    )
                } else {
                    LaunchedEffect(Unit) { onSearchStats?.invoke(0, 0) }
                    MarkdownText(
                        text = content.text,
                        textScale = textScale,
                        onOpenUrl = { url -> openUrl(linkContext, url) }
                    )
                }
            } else {
                if (searchQuery.isNotBlank()) {
                    val hlBg = MaterialTheme.colorScheme.primaryContainer
                    val hlFg = MaterialTheme.colorScheme.onPrimaryContainer
                    val (annotated, total) = remember(content.text, searchQuery, hlBg, hlFg) {
                        highlightTextMatches(content.text, searchQuery, hlBg, hlFg)
                    }
                    LaunchedEffect(total, searchQuery) {
                        onSearchStats?.invoke(if (total > 0) 1 else 0, total)
                    }
                    Text(
                        text = annotated,
                        style = MaterialTheme.typography.bodySmall
                            .copy(fontFamily = FontFamily.Monospace)
                            .copy(color = MaterialTheme.colorScheme.onSurface)
                            .scaledBy(textScale)
                    )
                } else {
                    LaunchedEffect(Unit) { onSearchStats?.invoke(0, 0) }
                    LinkedText(
                        text = content.text,
                        style = MaterialTheme.typography.bodySmall
                            .copy(fontFamily = FontFamily.Monospace)
                            .copy(color = MaterialTheme.colorScheme.onSurface)
                            .scaledBy(textScale),
                        linkColor = MaterialTheme.colorScheme.primary,
                        onOpenUrl = { url -> openUrl(linkContext, url) }
                    )
                }
            }
            if (content.truncated) {
                Text(
                    text = stringResource(Res.string.preview_truncated_download_view),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        is PreviewContent.Archive -> ArchiveList(
            archive = content,
            searchQuery = searchQuery,
            onSearchStats = onSearchStats
        )

        is PreviewContent.Spreadsheet -> SpreadsheetPreview(
            sheets = content.sheets,
            contentPadding = previewContentPadding(),
            searchQuery = searchQuery,
            activeSearchIndex = activeSearchIndex,
            onSearchStats = onSearchStats
        )

        is PreviewContent.RequiresDownload -> EmptyState(
            icon = Icons.Filled.Download,
            title = stringResource(Res.string.preview_download_view),
            description = stringResource(
                Res.string.preview_requires_download,
                Formatters.bytes(content.sizeBytes)
            ),
            actionLabel = stringResource(Res.string.common_download),
            onAction = onDownload
        )

        is PreviewContent.OpenExternally -> {
            val openContext = LocalContext.current
            val chooserTitle = stringResource(Res.string.preview_open_with)
            EmptyState(
                icon = Icons.Outlined.Description,
                title = stringResource(Res.string.preview_no_preview),
                description = Formatters.bytes(file.sizeBytes),
                actionLabel = chooserTitle,
                onAction = { openWith(openContext, content.path, file.mimeType, chooserTitle) }
            )
        }

        is PreviewContent.Unsupported -> EmptyState(
            icon = Icons.Outlined.Description,
            title = stringResource(Res.string.preview_no_preview),
            description = stringResource(content.reasonRes),
            actionLabel = if (file.hasLocalCopy) null else stringResource(Res.string.common_download),
            onAction = if (file.hasLocalCopy) null else onDownload
        )

        is PreviewContent.Failed -> ErrorState(message = stringResource(content.messageRes))
    }
}


@Composable
private fun PreviewBottomDock(
    files: List<DriveFile>,
    currentIndex: Int,
    currentFile: DriveFile,
    backdrop: com.drdisagree.teledrive.presentation.components.glass.GlassBackdrop?,
    onJumpToIndex: (Int) -> Unit,
    onShare: () -> Unit,
    onToggleFavorite: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onInfo: () -> Unit
) {
    val liquidGlass = LocalLiquidGlass.current
    val haptic = LocalHapticFeedback.current
    val listState = rememberLazyListState()

    LaunchedEffect(currentIndex, files.size) {
        if (currentIndex in files.indices) {
            listState.animateScrollToItem(currentIndex, scrollOffset = -260)
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (files.size > 1) {
            LazyRow(
                state = listState,
                contentPadding = PaddingValues(horizontal = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                itemsIndexed(files, key = { _, item -> item.id }) { idx, item ->
                    val selected = idx == currentIndex
                    Box(
                        modifier = Modifier
                            .padding(horizontal = if (selected) 8.dp else 0.dp)
                            .size(width = if (selected) 46.dp else 38.dp, height = if (selected) 46.dp else 44.dp)
                            .colorOsSpringPress(0.90f, pullStrength = 0.85f)
                            .clip(RoundedCornerShape(6.dp))
                            .then(
                                if (selected) {
                                    Modifier.border(
                                        BorderStroke(1.5.dp, Color.White.copy(alpha = 0.92f)),
                                        RoundedCornerShape(6.dp)
                                    )
                                } else {
                                    Modifier
                                }
                            )
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onJumpToIndex(idx)
                            }
                    ) {
                        FileThumbnail(
                            file = item,
                            showDuration = false,
                            badgeSize = 18.dp,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            PreviewGlassCircleButton(
                backdrop = backdrop,
                liquidGlass = liquidGlass,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onShare()
                }
            ) {
                Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = stringResource(Res.string.preview_share_copy),
                    modifier = Modifier.size(22.dp)
                )
            }

            Surface(
                shape = CircleShape,
                color = if (backdrop != null && liquidGlass) {
                    Color.Transparent
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.90f)
                },
                contentColor = MaterialTheme.colorScheme.onSurface,
                border = ColorOsStyle.glassBorder(emphasized = liquidGlass),
                modifier = Modifier
                    .height(52.dp)
                    .clip(CircleShape)
                    .let { m ->
                        if (backdrop != null && liquidGlass) {
                            m.liquidGlass(backdrop, GlassStyles.bar(null, MaterialTheme.colorScheme.surfaceContainerHigh))
                        } else {
                            m
                        }
                    }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleFavorite()
                        },
                        modifier = Modifier.colorOsSpringPress(0.88f)
                    ) {
                        Icon(
                            imageVector = if (currentFile.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = if (currentFile.isFavorite) {
                                stringResource(Res.string.preview_remove_favorites)
                            } else {
                                stringResource(Res.string.preview_add_favorites)
                            },
                            tint = if (currentFile.isFavorite) Color(0xFFFF4D6D) else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(23.dp)
                        )
                    }
                    if (currentFile.category != FileCategory.IMAGE) {
                        IconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onEdit()
                            },
                            modifier = Modifier.colorOsSpringPress(0.88f)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = if (MimeTypes.isText(currentFile.mimeType)) {
                                    stringResource(Res.string.note_edit_action)
                                } else {
                                    stringResource(Res.string.common_rename)
                                },
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onDelete()
                        },
                        modifier = Modifier.colorOsSpringPress(0.88f)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = stringResource(Res.string.common_move_trash),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            PreviewGlassCircleButton(
                backdrop = backdrop,
                liquidGlass = liquidGlass,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onInfo()
                }
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = stringResource(Res.string.preview_file_info),
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun PreviewGlassCircleButton(
    backdrop: com.drdisagree.teledrive.presentation.components.glass.GlassBackdrop?,
    liquidGlass: Boolean,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (backdrop != null && liquidGlass) {
            Color.Transparent
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.90f)
        },
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = ColorOsStyle.glassBorder(emphasized = liquidGlass),
        modifier = Modifier
            .size(52.dp)
            .colorOsSpringPress(0.90f, pullStrength = 1.15f)
            .clip(CircleShape)
            .let { m ->
                if (backdrop != null && liquidGlass) {
                    m.liquidGlass(backdrop, GlassStyles.bar(null, MaterialTheme.colorScheme.surfaceContainerHigh))
                } else {
                    m
                }
            }
    ) {
        Box(contentAlignment = Alignment.Center) {
            content()
        }
    }
}

/**
 * Previews draw edge to edge under the toolbar and system bars, so scrollable ones pad themselves.
 */
@Composable
private fun previewContentPadding(): PaddingValues =
    WindowInsets.systemBars
        .asPaddingValues()
        .add(horizontal = 16.dp, top = PreviewTopBarHeight + 8.dp, bottom = 16.dp)

@Composable
private fun ArchiveList(
    archive: PreviewContent.Archive,
    searchQuery: String = "",
    onSearchStats: ((current: Int, total: Int) -> Unit)? = null
) {
    val qLower = remember(searchQuery) { searchQuery.trim().lowercase() }
    val filteredEntries = remember(archive, qLower) {
        if (qLower.isEmpty()) archive.entries
        else archive.entries.filter { it.name.lowercase().contains(qLower) }
    }
    LaunchedEffect(filteredEntries.size, qLower) {
        if (qLower.isEmpty()) onSearchStats?.invoke(0, 0)
        else {
            val count = filteredEntries.count { !it.isDirectory }
            onSearchStats?.invoke(if (count > 0) 1 else 0, count)
        }
    }
    val root = remember(filteredEntries) { buildArchiveTree(filteredEntries) }
    var expanded by remember(archive) { mutableStateOf(emptySet<String>()) }
    val rows = remember(root, expanded, qLower) {
        flattenArchive(root, if (qLower.isNotEmpty()) collectFolderPaths(root) else expanded)
    }
    val files = remember(filteredEntries) { filteredEntries.filterNot { it.isDirectory } }
    val folderCount = remember(root) { countFolders(root) }
    val originalBytes = remember(files) { files.sumOf { it.sizeBytes } }
    val storedBytes = remember(files) { files.sumOf { it.compressedBytes } }
    val saved = remember(originalBytes, storedBytes) {
        if (originalBytes <= 0) 0 else (100 - storedBytes * 100 / originalBytes).toInt()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = previewContentPadding(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = stringResource(
                            Res.string.preview_archive_format_title,
                            archive.format
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = buildString {
                            append(
                                pluralStringResource(
                                    Res.plurals.file_count,
                                    files.size,
                                    files.size
                                )
                            )
                            if (folderCount > 0) {
                                append(", ")
                                append(
                                    pluralStringResource(
                                        Res.plurals.folder_count,
                                        folderCount,
                                        folderCount
                                    )
                                )
                            }
                        },
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    Text(
                        text = if (saved > 0) {
                            stringResource(
                                Res.string.preview_archive_packed_summary_saved,
                                Formatters.bytes(storedBytes),
                                Formatters.bytes(originalBytes),
                                saved
                            )
                        } else {
                            stringResource(
                                Res.string.preview_archive_packed_summary,
                                Formatters.bytes(storedBytes),
                                Formatters.bytes(originalBytes)
                            )
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
        }
        items(rows, key = { it.node.path }) { row ->
            ArchiveRow(
                row = row,
                onToggle = {
                    expanded = if (row.node.path in expanded) {
                        expanded - row.node.path
                    } else {
                        expanded + row.node.path
                    }
                },
                modifier = Modifier.animateItem(
                    fadeInSpec = tween(ROW_FADE_MS),
                    fadeOutSpec = tween(ROW_FADE_MS),
                    placementSpec = spring(
                        stiffness = Spring.StiffnessMediumLow,
                        visibilityThreshold = IntOffset.VisibilityThreshold
                    )
                )
            )
        }
        item {
            Text(
                text = stringResource(Res.string.preview_extraction_supported_yet_download),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 16.dp)
            )
        }
    }
}

@Composable
private fun ArchiveRow(
    row: ArchiveRowState,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val node = row.node
    val icon = if (node.isDirectory) {
        if (row.expanded) Icons.Outlined.FolderOpen else Icons.Outlined.Folder
    } else {
        iconFor(node.name)
    }
    val chevronRotation by animateFloatAsState(
        targetValue = if (row.expanded) 180f else 0f,
        animationSpec = tween(CHEVRON_ROTATE_MS),
        label = stringResource(Res.string.preview_chevron)
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .padding(start = INDENT_STEP * row.depth)
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .then(
                if (node.isDirectory) {
                    Modifier.clickable(role = Role.Button) { onToggle() }
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(
                    if (node.isDirectory) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHighest
                    }
                )
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (node.isDirectory) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(20.dp)
            )
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 14.dp)
        ) {
            Text(
                text = node.name,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (node.isDirectory) {
                    val items = node.children.size
                    val label = pluralStringResource(Res.plurals.item_count, items, items)
                    "$label · ${Formatters.bytes(node.sizeBytes)}"
                } else {
                    Formatters.bytes(node.sizeBytes)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
        if (node.isDirectory) {
            Icon(
                imageVector = Icons.Filled.ExpandMore,
                contentDescription = if (row.expanded) stringResource(Res.string.common_collapse) else stringResource(
                    Res.string.common_expand
                ),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.rotate(chevronRotation)
            )
        } else {
            Text(
                text = Formatters.bytes(node.compressedBytes),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * ZIP stores flat paths, so folders without their own entry are created from the paths below them.
 */
private fun buildArchiveTree(entries: List<ArchiveEntry>): ArchiveNode {
    val root = ArchiveNode(path = "", name = "", isDirectory = true)
    for (entry in entries) {
        val segments = entry.name.split(SEPARATOR).filter { it.isNotEmpty() }
        if (segments.isEmpty()) continue
        var current = root
        segments.forEachIndexed { index, segment ->
            val leaf = index == segments.lastIndex && !entry.isDirectory
            val path = if (current.path.isEmpty()) segment else current.path + SEPARATOR + segment
            val child = current.children.getOrPut(segment) {
                ArchiveNode(path = path, name = segment, isDirectory = !leaf)
            }
            if (leaf) {
                child.sizeBytes = entry.sizeBytes
                child.compressedBytes = entry.compressedBytes
            }
            current = child
        }
    }
    aggregateSizes(root)
    return root
}

private fun aggregateSizes(node: ArchiveNode): Pair<Long, Long> {
    if (!node.isDirectory) return node.sizeBytes to node.compressedBytes
    var size = 0L
    var packed = 0L
    node.children.values.forEach { child ->
        val (childSize, childPacked) = aggregateSizes(child)
        size += childSize
        packed += childPacked
    }
    node.sizeBytes = size
    node.compressedBytes = packed
    return size to packed
}

private fun countFolders(node: ArchiveNode): Int =
    node.children.values.sumOf { child ->
        if (child.isDirectory) 1 + countFolders(child) else 0
    }

private fun flattenArchive(
    root: ArchiveNode,
    expanded: Set<String>,
    depth: Int = 0,
    out: MutableList<ArchiveRowState> = mutableListOf()
): List<ArchiveRowState> {
    val sorted = root.children.values.sortedWith(
        compareByDescending<ArchiveNode> { it.isDirectory }
            .thenBy { it.name.lowercase() }
    )
    for (child in sorted) {
        val isOpen = child.isDirectory && child.path in expanded
        out.add(ArchiveRowState(child, depth, isOpen))
        if (isOpen) flattenArchive(child, expanded, depth + 1, out)
    }
    return out
}

private const val SEPARATOR = "/"
private const val ROW_FADE_MS = 180
private const val CHEVRON_ROTATE_MS = 220
private val INDENT_STEP = 16.dp

private suspend fun playInAnotherApp(
    context: Context,
    file: DriveFile,
    viewModel: PreviewViewModel
): PlayFailure? {
    val local = file.localPath?.let(::File)?.takeIf { it.isFile }
    val uri = if (local != null) {
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", local)
    } else {
        val url = viewModel.externalStreamUrl(file) ?: return PlayFailure.NO_STREAM
        StreamingService.start(context, file.name)
        Uri.parse(url)
    }
    val intent = Intent(Intent.ACTION_VIEW)
        .setDataAndType(uri, file.mimeType.ifBlank { "video/*" })
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    return try {
        context.startActivity(intent)
        null
    } catch (_: ActivityNotFoundException) {
        PlayFailure.NO_APP
    }
}

private fun collectFolderPaths(node: ArchiveNode, out: MutableSet<String> = mutableSetOf()): Set<String> {
    node.children.values.forEach { child ->
        if (child.isDirectory) {
            out.add(child.path)
            collectFolderPaths(child, out)
        }
    }
    return out
}

private fun highlightTextMatches(
    text: String,
    query: String,
    highlightBg: Color,
    highlightFg: Color
): Pair<androidx.compose.ui.text.AnnotatedString, Int> {
    val q = query.trim()
    if (q.isEmpty()) return buildAnnotatedString { append(text) } to 0
    val lower = text.lowercase()
    val qLower = q.lowercase()
    var count = 0
    val annotated = buildAnnotatedString {
        var cursor = 0
        while (cursor < text.length) {
            val idx = lower.indexOf(qLower, cursor)
            if (idx < 0) {
                append(text.substring(cursor))
                break
            }
            if (idx > cursor) append(text.substring(cursor, idx))
            pushStyle(SpanStyle(background = highlightBg, color = highlightFg, fontWeight = FontWeight.SemiBold))
            append(text.substring(idx, idx + q.length))
            pop()
            count++
            cursor = idx + q.length
        }
    }
    return annotated to count
}

private fun openWith(context: Context, path: String, mimeType: String, chooserTitle: String) {
    try {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", File(path))
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, mimeType.ifBlank { "*/*" })
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    } catch (_: android.content.ActivityNotFoundException) {
        Toast.makeText(context, "No app available to open this file", Toast.LENGTH_SHORT).show()
    } catch (_: SecurityException) {
        Toast.makeText(context, "Cannot share this file externally", Toast.LENGTH_SHORT).show()
    }
}

private fun shareFile(context: Context, file: DriveFile, chooserTitle: String) {
    val localPath = file.localPath ?: return
    val uri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        File(localPath)
    )
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = file.mimeType
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(
        Intent.createChooser(
            intent,
            chooserTitle
        )
    )
}

val PreviewTopBarHeight = 64.dp

private fun openUrl(context: Context, url: String) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
    }
}

private const val TEXT_SCALE_MIN = 0.7f
private const val TEXT_SCALE_MAX = 3f
private const val TEXT_SCALE_SAVE_DELAY_MS = 400L
