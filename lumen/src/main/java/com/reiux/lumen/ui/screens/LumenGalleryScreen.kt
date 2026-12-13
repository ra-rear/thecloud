package com.reiux.lumen.ui.screens

import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.net.toUri
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.ImageLoader
import coil3.compose.AsyncImage
import com.drdisagree.teledrive.presentation.common.DayBucket
import com.drdisagree.teledrive.presentation.common.Formatters
import com.drdisagree.teledrive.presentation.components.BlockingProgressDialog
import com.drdisagree.teledrive.presentation.components.EmptyState
import com.drdisagree.teledrive.presentation.components.ErrorState
import com.drdisagree.teledrive.presentation.components.LiquidGlassProgressBar
import com.drdisagree.teledrive.presentation.components.colorOsSpringPress
import com.drdisagree.teledrive.presentation.components.glass.GlassAlertDialog
import com.drdisagree.teledrive.presentation.components.glass.GlassBackdrop
import com.drdisagree.teledrive.presentation.components.glass.GlassDropdownMenu
import com.drdisagree.teledrive.presentation.components.glass.GlassModalBottomSheet
import com.drdisagree.teledrive.presentation.components.glass.GlassScaffold
import com.drdisagree.teledrive.presentation.components.glass.GlassStyles
import com.drdisagree.teledrive.presentation.components.glass.GlassToolbarItem
import com.drdisagree.teledrive.presentation.components.glass.GlassToolbarTitle
import com.drdisagree.teledrive.presentation.components.glass.LocalGlassBackdrop
import com.drdisagree.teledrive.presentation.components.glass.LocalGlassMenuBackdrop
import com.drdisagree.teledrive.presentation.components.glass.LocalLiquidGlass
import com.drdisagree.teledrive.presentation.components.glass.SlidingGlassSegmentBar
import com.drdisagree.teledrive.presentation.components.glass.glassSource
import com.drdisagree.teledrive.presentation.components.glass.liquidGlass
import com.drdisagree.teledrive.presentation.components.glass.rememberGlassBackdrop
import com.drdisagree.teledrive.presentation.components.liftedTopAppBarColors
import com.drdisagree.teledrive.presentation.components.pinchZoom
import com.drdisagree.teledrive.presentation.components.rememberDragSelect
import com.drdisagree.teledrive.presentation.components.rememberToolbarLift
import com.drdisagree.teledrive.presentation.components.skeleton.CollectionSkeleton
import com.drdisagree.teledrive.presentation.components.skeleton.GridItemSkeleton
import com.drdisagree.teledrive.presentation.components.skeleton.rememberShimmerBrush
import com.drdisagree.teledrive.presentation.gallery.AlbumCardSkeleton
import com.drdisagree.teledrive.presentation.theme.ColorOsStyle
import com.drdisagree.teledrive.presentation.theme.LocalStretchEffect
import com.reiux.lumen.data.model.GoogleAccount
import com.reiux.lumen.data.network.GPhotosVideoQuality
import com.reiux.lumen.data.network.GooglePhotosItemDetails
import com.reiux.lumen.data.network.GooglePhotosPersonCluster
import com.reiux.lumen.data.network.GooglePhotosWebAlbum
import com.reiux.lumen.data.network.GooglePhotosWebItem
import com.reiux.lumen.ui.GPhotosExploreSection
import com.reiux.lumen.ui.GPhotosGalleryTab
import com.reiux.lumen.ui.GPhotosHighlight
import com.reiux.lumen.ui.LumenGalleryViewModel
import com.reiux.lumen.ui.components.AccountAvatar
import com.reiux.lumen.ui.components.GooglePhotosWebSessionDialog
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.tanh

data class GPhotosVideoPlayerRequest(
    val streamUrls: List<String>,
    val accountEmail: String?,
    val thumbnailUrl: String,
    val imageLoader: ImageLoader,
    val isActivePage: Boolean,
    val chromeVisible: Boolean,
    val onChromeVisibleChange: (Boolean) -> Unit,
    val availableQualities: List<String>,
    val selectedQuality: String,
    val onSelectQuality: (String) -> Unit,
    val onRetryStream: () -> Unit,
    val onResolveFallbackUrls: suspend () -> List<String>
)

val LocalGPhotosVideoPlayer = staticCompositionLocalOf<(@Composable (GPhotosVideoPlayerRequest, Modifier) -> Unit)?> { null }
val LocalGPhotosZoomableImage = staticCompositionLocalOf<(@Composable (url: String, contentDescription: String?, imageLoader: ImageLoader, onTap: () -> Unit, onSwipeUp: () -> Unit, onZoomedChanged: (Boolean) -> Unit, modifier: Modifier) -> Unit)?> { null }

private sealed interface WebGalleryRow {
    val key: String

    data class DayHeader(val dayStartMillis: Long) : WebGalleryRow {
        override val key: String = "day_$dayStartMillis"
    }

    data class Media(val item: GooglePhotosWebItem, val mediaIndex: Int) : WebGalleryRow {
        override val key: String = "item_${item.mediaKey}"
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun LumenGalleryScreen(
    onOpenAccounts: () -> Unit,
    modifier: Modifier = Modifier,
    galleryViewModel: LumenGalleryViewModel = viewModel()
) {
    val state by galleryViewModel.uiState.collectAsState()
    val accounts by galleryViewModel.accounts.collectAsState()
    val selectedAccount by galleryViewModel.selectedAccount.collectAsState()
    val imageLoader = galleryViewModel.authenticatedImageLoader

    val gridState = rememberLazyGridState()
    val albumsGridState = rememberLazyGridState()
    val peopleGridState = rememberLazyGridState()
    val lifted by rememberToolbarLift(
        when {
            state.tab == GPhotosGalleryTab.ALBUMS && !state.isAlbumDrilldown -> albumsGridState
            state.tab == GPhotosGalleryTab.PEOPLE && !state.isPersonDrilldown -> peopleGridState
            else -> gridState
        }
    )

    var tabsVisible by remember { mutableStateOf(true) }
    var scrollDelta by remember { mutableFloatStateOf(0f) }
    val tabScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y < -8f) {
                    scrollDelta += available.y
                    if (scrollDelta < -42f) {
                        tabsVisible = false
                        scrollDelta = 0f
                    }
                } else if (available.y > 8f) {
                    scrollDelta += available.y
                    if (scrollDelta > 42f) {
                        tabsVisible = true
                        scrollDelta = 0f
                    }
                }
                return Offset.Zero
            }
        }
    }

    var showAccountMenu by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var pendingPermanentDelete by remember { mutableStateOf<List<GooglePhotosWebItem>>(emptyList()) }
    var editingPerson by remember { mutableStateOf<GooglePhotosPersonCluster?>(null) }
    var editingPersonName by remember { mutableStateOf("") }
    var confirmHidePerson by remember { mutableStateOf<GooglePhotosPersonCluster?>(null) }
    val keyboard = LocalSoftwareKeyboardController.current

    if (state.isAlbumDrilldown) {
        BackHandler { galleryViewModel.closeAlbum() }
    } else if (state.isPersonDrilldown) {
        BackHandler { galleryViewModel.closePerson() }
    } else if (state.selectionMode) {
        BackHandler { galleryViewModel.clearSelection() }
    } else if (state.searchOpen) {
        BackHandler { galleryViewModel.toggleSearchBar(false) }
    }

    // Load next page automatically when scrolling near bottom
    val shouldLoadMore by remember(
        state.visibleItems.size,
        state.albums.size,
        state.tab,
        state.activeAlbum,
        state.activePerson
    ) {
        derivedStateOf {
            if (state.tab == GPhotosGalleryTab.PEOPLE && !state.isPersonDrilldown) {
                false
            } else {
                val gs = if (state.tab == GPhotosGalleryTab.ALBUMS && !state.isAlbumDrilldown) {
                    albumsGridState
                } else {
                    gridState
                }
                val total = gs.layoutInfo.totalItemsCount
                val lastVisible = gs.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                total > 0 && lastVisible >= total - 12
            }
        }
    }
    LaunchedEffect(shouldLoadMore, state.nextPageId, state.albumsNextPageId, state.loading, state.loadingMore) {
        if (shouldLoadMore && !state.loading && !state.loadingMore) {
            galleryViewModel.loadMore()
        }
    }

    GlassScaffold(
        modifier = modifier,
        topBar = {
            Column {
                if (state.selectionMode) {
                    TopAppBar(
                        colors = liftedTopAppBarColors(lifted),
                        navigationIcon = {
                            GlassToolbarItem {
                                IconButton(
                                    onClick = galleryViewModel::clearSelection,
                                    modifier = Modifier.colorOsSpringPress(0.90f)
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear selection")
                                }
                            }
                        },
                        title = {
                            GlassToolbarTitle {
                                Text(
                                    text = "${state.selection.size} selected",
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        },
                        actions = {
                            val selectedItems = remember(state.selection, state.visibleItems) {
                                state.visibleItems.filter { it.mediaKey in state.selection }
                            }
                            GlassToolbarItem {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = galleryViewModel::selectAllVisible,
                                        modifier = Modifier.colorOsSpringPress(0.90f)
                                    ) {
                                        Icon(Icons.Filled.SelectAll, contentDescription = "Select all")
                                    }
                                    Box {
                                        IconButton(
                                            onClick = { showOverflowMenu = true },
                                            modifier = Modifier.colorOsSpringPress(0.90f)
                                        ) {
                                            Icon(Icons.Rounded.MoreVert, contentDescription = "More actions")
                                        }
                                        GlassDropdownMenu(
                                            expanded = showOverflowMenu,
                                            onDismissRequest = { showOverflowMenu = false }
                                        ) {
                                            DropdownMenuItem(
                                                leadingIcon = { Icon(Icons.Outlined.FavoriteBorder, contentDescription = null) },
                                                text = { Text("Favorite") },
                                                onClick = {
                                                    showOverflowMenu = false
                                                    galleryViewModel.toggleFavorite(selectedItems)
                                                }
                                            )
                                            DropdownMenuItem(
                                                leadingIcon = { Icon(Icons.Outlined.Archive, contentDescription = null) },
                                                text = {
                                                    Text(if (state.explore == GPhotosExploreSection.ARCHIVE) "Unarchive" else "Archive")
                                                },
                                                onClick = {
                                                    showOverflowMenu = false
                                                    galleryViewModel.toggleArchive(
                                                        selectedItems,
                                                        archived = state.explore != GPhotosExploreSection.ARCHIVE
                                                    )
                                                }
                                            )
                                            if (selectedItems.size == 1) {
                                                DropdownMenuItem(
                                                    leadingIcon = { Icon(Icons.Rounded.Download, contentDescription = null) },
                                                    text = { Text("Save to device") },
                                                    onClick = {
                                                        showOverflowMenu = false
                                                        galleryViewModel.downloadOrShareItem(selectedItems.first(), shareAfter = false)
                                                    }
                                                )
                                                DropdownMenuItem(
                                                    leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null) },
                                                    text = { Text("Share") },
                                                    onClick = {
                                                        showOverflowMenu = false
                                                        galleryViewModel.downloadOrShareItem(selectedItems.first(), shareAfter = true)
                                                    }
                                                )
                                            }
                                            if (state.inTrash) {
                                                DropdownMenuItem(
                                                    leadingIcon = { Icon(Icons.Rounded.RestoreFromTrash, contentDescription = null) },
                                                    text = { Text("Restore") },
                                                    onClick = {
                                                        showOverflowMenu = false
                                                        galleryViewModel.restoreFromTrash(selectedItems)
                                                    }
                                                )
                                                DropdownMenuItem(
                                                    leadingIcon = {
                                                        Icon(
                                                            Icons.Outlined.DeleteForever,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.error
                                                        )
                                                    },
                                                    text = {
                                                        Text("Delete permanently", color = MaterialTheme.colorScheme.error)
                                                    },
                                                    onClick = {
                                                        showOverflowMenu = false
                                                        pendingPermanentDelete = selectedItems
                                                    }
                                                )
                                            } else {
                                                DropdownMenuItem(
                                                    leadingIcon = { Icon(Icons.Outlined.Delete, contentDescription = null) },
                                                    text = { Text("Move to trash") },
                                                    onClick = {
                                                        showOverflowMenu = false
                                                        galleryViewModel.moveToTrash(selectedItems)
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    )
                } else {
                    TopAppBar(
                        colors = liftedTopAppBarColors(lifted),
                        navigationIcon = {
                            when {
                                state.isAlbumDrilldown -> {
                                    GlassToolbarItem {
                                        IconButton(
                                            onClick = galleryViewModel::closeAlbum,
                                            modifier = Modifier.colorOsSpringPress(0.90f)
                                        ) {
                                            Icon(
                                                Icons.AutoMirrored.Filled.ArrowBack,
                                                contentDescription = "Back"
                                            )
                                        }
                                    }
                                }
                                state.isPersonDrilldown -> {
                                    GlassToolbarItem {
                                        IconButton(
                                            onClick = galleryViewModel::closePerson,
                                            modifier = Modifier.colorOsSpringPress(0.90f)
                                        ) {
                                            Icon(
                                                Icons.AutoMirrored.Filled.ArrowBack,
                                                contentDescription = "Back"
                                            )
                                        }
                                    }
                                }
                            }
                        },
                        title = {
                            GlassToolbarTitle {
                                val person = state.activePerson
                                if (person != null) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.clickable {
                                            editingPerson = person
                                            editingPersonName = person.name.orEmpty()
                                        }
                                    ) {
                                        PersonFaceThumb(
                                            faceCropUrl = person.faceCropUrl,
                                            imageLoader = imageLoader,
                                            size = 28.dp
                                        )
                                        Text(
                                            text = person.displayName,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            color = if (person.isNamed) {
                                                MaterialTheme.colorScheme.onSurface
                                            } else {
                                                MaterialTheme.colorScheme.primary
                                            }
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = "Rename person",
                                            modifier = Modifier.size(16.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                } else {
                                    Text(
                                        text = state.activeAlbum?.title
                                            ?: state.submittedQuery?.let { "\"$it\"" }
                                            ?: "Gallery",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        },
                        actions = {
                            GlassToolbarItem {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { galleryViewModel.toggleSearchBar(!state.searchOpen) },
                                        modifier = Modifier.colorOsSpringPress(0.90f)
                                    ) {
                                        Icon(
                                            imageVector = if (state.searchOpen) Icons.Rounded.Close else Icons.Rounded.Search,
                                            contentDescription = "Search Google Photos"
                                        )
                                    }
                                    if (accounts.isNotEmpty() && selectedAccount != null) {
                                        Box {
                                            IconButton(
                                                onClick = { showAccountMenu = true },
                                                modifier = Modifier.colorOsSpringPress(0.90f)
                                            ) {
                                                AccountAvatar(account = selectedAccount!!, size = 26.dp)
                                            }
                                            GlassDropdownMenu(
                                                expanded = showAccountMenu,
                                                onDismissRequest = { showAccountMenu = false }
                                            ) {
                                                accounts.forEach { acc ->
                                                    val active = acc.email.equals(selectedAccount?.email, ignoreCase = true)
                                                    val display = acc.displayName?.takeIf { it.isNotBlank() && it != "null" }
                                                        ?: acc.email.substringBefore("@")
                                                    DropdownMenuItem(
                                                        leadingIcon = { AccountAvatar(account = acc, size = 28.dp) },
                                                        text = {
                                                            Column {
                                                                Text(
                                                                    display,
                                                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis
                                                                )
                                                                Text(
                                                                    acc.email,
                                                                    style = MaterialTheme.typography.bodySmall,
                                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis
                                                                )
                                                            }
                                                        },
                                                        trailingIcon = if (active) {
                                                            { Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
                                                        } else null,
                                                        onClick = {
                                                            showAccountMenu = false
                                                            galleryViewModel.selectAccount(acc.email)
                                                        }
                                                    )
                                                }
                                                HorizontalDivider()
                                                DropdownMenuItem(
                                                    leadingIcon = { Icon(Icons.Rounded.AccountCircle, contentDescription = null) },
                                                    text = { Text("Manage accounts") },
                                                    onClick = {
                                                        showAccountMenu = false
                                                        onOpenAccounts()
                                                    }
                                                )
                                            }
                                        }
                                    }
                                    Box {
                                        IconButton(
                                            onClick = { showOverflowMenu = true },
                                            modifier = Modifier.colorOsSpringPress(0.90f)
                                        ) {
                                            Icon(Icons.Rounded.MoreVert, contentDescription = "More")
                                        }
                                        GlassDropdownMenu(
                                            expanded = showOverflowMenu,
                                            onDismissRequest = { showOverflowMenu = false }
                                        ) {
                                            state.activePerson?.let { person ->
                                                DropdownMenuItem(
                                                    leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                                                    text = { Text(if (person.isNamed) "Edit name label" else "Add a name") },
                                                    onClick = {
                                                        showOverflowMenu = false
                                                        editingPerson = person
                                                        editingPersonName = person.name.orEmpty()
                                                    }
                                                )
                                                if (person.isNamed) {
                                                    DropdownMenuItem(
                                                        leadingIcon = { Icon(Icons.Rounded.Close, contentDescription = null) },
                                                        text = { Text("Remove name label") },
                                                        onClick = {
                                                            showOverflowMenu = false
                                                            galleryViewModel.removePersonName(person)
                                                        }
                                                    )
                                                }
                                                DropdownMenuItem(
                                                    leadingIcon = { Icon(Icons.Rounded.VisibilityOff, contentDescription = null) },
                                                    text = { Text("Hide face from memories") },
                                                    onClick = {
                                                        showOverflowMenu = false
                                                        confirmHidePerson = person
                                                    }
                                                )
                                                HorizontalDivider()
                                            }
                                            DropdownMenuItem(
                                                leadingIcon = { Icon(Icons.Rounded.Refresh, contentDescription = null) },
                                                text = { Text("Refresh") },
                                                onClick = {
                                                    showOverflowMenu = false
                                                    galleryViewModel.reload(forceRefresh = true)
                                                }
                                            )
                                            DropdownMenuItem(
                                                leadingIcon = { Icon(Icons.Rounded.CloudDone, contentDescription = null) },
                                                text = { Text("Storage quota") },
                                                onClick = {
                                                    showOverflowMenu = false
                                                    galleryViewModel.openQuotaDialog()
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Grid size: ${state.gridColumns} columns") },
                                                onClick = {
                                                    showOverflowMenu = false
                                                    val next = if (state.gridColumns >= 5) 2 else state.gridColumns + 1
                                                    galleryViewModel.setGridColumns(next)
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Reconnect Google Photos session") },
                                                onClick = {
                                                    showOverflowMenu = false
                                                    galleryViewModel.reconnectWebSession()
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    )
                }

                // Inline Search Bar & Explore Topics
                AnimatedVisibility(visible = state.searchOpen) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = state.searchQuery,
                            onValueChange = galleryViewModel::updateSearchInput,
                            placeholder = { Text("Search Google Photos (people, places, things...)") },
                            singleLine = true,
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            trailingIcon = {
                                if (state.searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { galleryViewModel.selectExplore(GPhotosExploreSection.LIBRARY) }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                                    }
                                }
                            },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = {
                                    keyboard?.hide()
                                    galleryViewModel.submitSearch()
                                }
                            ),
                            shape = RoundedCornerShape(24.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = ColorOsStyle.cardContainerColor(),
                                unfocusedContainerColor = ColorOsStyle.subtleCardColor()
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                if (!state.isDrilldown) {
                    AnimatedVisibility(
                        visible = tabsVisible || state.searchOpen,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column {
                            val tabEntries = GPhotosGalleryTab.entries
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                SlidingGlassSegmentBar(
                                    labels = tabEntries.map { it.label },
                                    selectedIndex = tabEntries.indexOf(state.tab).coerceAtLeast(0),
                                    onSelectIndex = { idx -> galleryViewModel.setTab(tabEntries[idx]) }
                                )
                            }

                            if (state.tab != GPhotosGalleryTab.ALBUMS && state.tab != GPhotosGalleryTab.PEOPLE) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .padding(horizontal = 16.dp, vertical = 2.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    GPhotosExploreSection.entries.forEach { section ->
                                        val isSelected = if (section.searchQuery != null) {
                                            state.submittedQuery == section.searchQuery
                                        } else {
                                            state.submittedQuery == null && state.explore == section
                                        }
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = { galleryViewModel.selectExplore(section) },
                                            label = { Text(section.label, maxLines = 1) },
                                            modifier = Modifier.colorOsSpringPress(0.94f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    ) { padding ->
        val contentTop = padding.calculateTopPadding()
        val contentBottom = 96.dp + padding.calculateBottomPadding()

        if (selectedAccount == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = contentTop, bottom = contentBottom),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(24.dp)
                ) {
                    EmptyState(
                        icon = Icons.Rounded.AccountCircle,
                        title = "No Google Account Connected",
                        description = "Sign in to a Google account to explore and search your Google Photos library."
                    )
                    Button(
                        onClick = onOpenAccounts,
                        modifier = Modifier.colorOsSpringPress(0.95f)
                    ) {
                        Text("Open Accounts")
                    }
                }
            }
            return@GlassScaffold
        }

        val webAuthEmail = state.needsWebAuthEmail
        if (webAuthEmail != null && state.rawItems.isEmpty() && state.albums.isEmpty()) {
            var showWebLoginDialog by remember { mutableStateOf(false) }
            if (showWebLoginDialog) {
                GooglePhotosWebSessionDialog(
                    accountEmail = webAuthEmail,
                    onDismiss = { showWebLoginDialog = false },
                    onCookiesCaptured = { cookies ->
                        showWebLoginDialog = false
                        galleryViewModel.onWebCookiesCaptured(webAuthEmail, cookies)
                    }
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = contentTop, bottom = contentBottom, start = 24.dp, end = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = ColorOsStyle.cardContainerColor(),
                    border = ColorOsStyle.glassBorder(emphasized = true)
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PhotoLibrary,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(40.dp)
                        )
                        Text(
                            text = "Connect Google Photos Web Access",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Confirm Google Photos session for $webAuthEmail once so G-photos can load your library, search, and albums.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { showWebLoginDialog = true },
                                modifier = Modifier.colorOsSpringPress(0.95f)
                            ) {
                                Text("Connect Session")
                            }
                            if (accounts.size > 1) {
                                androidx.compose.material3.OutlinedButton(
                                    onClick = { showAccountMenu = true },
                                    modifier = Modifier.colorOsSpringPress(0.95f)
                                ) {
                                    Text("Switch Account")
                                }
                            }
                        }
                    }
                }
            }
            return@GlassScaffold
        }

        // Manual reconnect dialog if triggered from overflow menu even with existing items
        state.needsWebAuthEmail?.takeIf { state.rawItems.isNotEmpty() || state.albums.isNotEmpty() }?.let { email ->
            GooglePhotosWebSessionDialog(
                accountEmail = email,
                onDismiss = galleryViewModel::dismissWebAuthPrompt,
                onCookiesCaptured = { cookies -> galleryViewModel.onWebCookiesCaptured(email, cookies) }
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(tabScrollConnection)
        ) {
            AnimatedContent(
                targetState = state.tab,
                transitionSpec = {
                    val forward = GPhotosGalleryTab.entries.indexOf(targetState) >= GPhotosGalleryTab.entries.indexOf(initialState)
                    (slideInHorizontally(tween(240)) { w ->
                        val o = (w * 0.14f).toInt().coerceAtLeast(24)
                        if (forward) o else -o
                    } + scaleIn(initialScale = 0.965f, animationSpec = tween(240)) + fadeIn(tween(180)))
                        .togetherWith(
                            slideOutHorizontally(tween(170)) { w ->
                                val o = (w * 0.12f).toInt().coerceAtLeast(20)
                                if (forward) -o else o
                            } + scaleOut(targetScale = 0.965f, animationSpec = tween(170)) + fadeOut(tween(170))
                        )
                },
                label = "gphotosGalleryTabTransition"
            ) { activeTab ->
                PullToRefreshBox(
                    isRefreshing = state.refreshing,
                    onRefresh = { galleryViewModel.reload(forceRefresh = true) },
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (activeTab == GPhotosGalleryTab.ALBUMS && !state.isAlbumDrilldown) {
                        when {
                            state.loading && state.albums.isEmpty() -> {
                                CollectionSkeleton(
                                    columns = 2,
                                    contentPadding = PaddingValues(
                                        start = 12.dp,
                                        end = 12.dp,
                                        top = 12.dp + contentTop,
                                        bottom = 12.dp + contentBottom
                                    ),
                                    horizontalSpacing = 10.dp,
                                    verticalSpacing = 10.dp,
                                    item = { brush -> AlbumCardSkeleton(brush) }
                                )
                            }

                            state.error != null && state.albums.isEmpty() -> {
                                ErrorState(
                                    message = state.error ?: "Unable to load albums",
                                    onRetry = { galleryViewModel.reload(forceRefresh = true) },
                                    modifier = Modifier.padding(top = contentTop, bottom = contentBottom)
                                )
                            }

                            state.albums.isEmpty() -> {
                                EmptyState(
                                    icon = Icons.Outlined.PhotoLibrary,
                                    title = "No albums found",
                                    description = "Albums created in Google Photos will appear here.",
                                    modifier = Modifier.padding(top = contentTop, bottom = contentBottom)
                                )
                            }

                            else -> {
                                LazyVerticalGrid(
                                    state = albumsGridState,
                                    columns = GridCells.Fixed(2),
                                    contentPadding = PaddingValues(
                                        start = 12.dp,
                                        end = 12.dp,
                                        top = 12.dp + contentTop,
                                        bottom = 12.dp + contentBottom
                                    ),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    itemsIndexed(
                                        items = state.albums,
                                        key = { _, a -> a.mediaKey }
                                    ) { _, album ->
                                        GPhotosAlbumCard(
                                            album = album,
                                            imageLoader = imageLoader,
                                            onClick = { galleryViewModel.openAlbum(album) }
                                        )
                                    }
                                    if (state.loadingMore) {
                                        item(span = { GridItemSpan(maxLineSpan) }) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 12.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                LiquidGlassProgressBar(modifier = Modifier.fillMaxWidth(0.5f))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else if (activeTab == GPhotosGalleryTab.PEOPLE && !state.isPersonDrilldown) {
                        GPhotosPeopleTab(
                            people = state.people,
                            loading = state.loading,
                            error = state.error,
                            gridState = peopleGridState,
                            contentTop = contentTop,
                            contentBottom = contentBottom,
                            imageLoader = imageLoader,
                            onRefresh = { galleryViewModel.loadPeople(refresh = true) },
                            onOpenHideAndShow = { galleryViewModel.setShowHiddenPeopleSheet(true) },
                            onOpenPerson = galleryViewModel::openPerson,
                            onRenamePerson = { person ->
                                editingPerson = person
                                editingPersonName = person.name.orEmpty()
                            },
                            onRemoveName = galleryViewModel::removePersonName,
                            onHidePerson = { person -> confirmHidePerson = person }
                        )
                    } else {
                        val visibleItems = state.visibleItems
                        val rows = remember(visibleItems) { groupItemsByDay(visibleItems) }

                        when {
                            state.loading && visibleItems.isEmpty() -> {
                                val brush = rememberShimmerBrush()
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(state.gridColumns),
                                    contentPadding = PaddingValues(
                                        start = 12.dp,
                                        end = 12.dp,
                                        top = 12.dp + contentTop,
                                        bottom = 12.dp + contentBottom
                                    ),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    items(18) {
                                        GridItemSkeleton(brush, compact = true)
                                    }
                                }
                            }

                            state.error != null && visibleItems.isEmpty() -> {
                                ErrorState(
                                    message = state.error ?: "Unable to load Google Photos",
                                    onRetry = { galleryViewModel.reload(forceRefresh = true) },
                                    modifier = Modifier.padding(top = contentTop, bottom = contentBottom)
                                )
                            }

                            visibleItems.isEmpty() -> {
                                EmptyState(
                                    icon = Icons.Outlined.PhotoLibrary,
                                    title = if (state.submittedQuery != null) "No matches for \"${state.submittedQuery}\"" else "No photos or videos",
                                    description = "Try another Explore filter or search term in Google Photos.",
                                    modifier = Modifier.padding(top = contentTop, bottom = contentBottom)
                                )
                            }

                            else -> {
                                val hasHighlightsHeader = state.showHighlightsStrip
                                val gridDragSelect = rememberDragSelect(
                                    gridState = gridState,
                                    onStart = galleryViewModel::startRangeSelection,
                                    onRange = { range ->
                                        val offset = if (hasHighlightsHeader) 1 else 0
                                        val selectedKeys = range.mapNotNull { gridIdx ->
                                            val rowIdx = gridIdx - offset
                                            (rows.getOrNull(rowIdx) as? WebGalleryRow.Media)?.item?.mediaKey
                                        }
                                        galleryViewModel.extendRangeSelection(selectedKeys)
                                    },
                                    onEnd = galleryViewModel::endRangeSelection
                                )
                                LazyVerticalGrid(
                                    state = gridState,
                                    columns = GridCells.Fixed(state.gridColumns),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .pinchZoom(
                                            onZoomIn = galleryViewModel::zoomIn,
                                            onZoomOut = galleryViewModel::zoomOut
                                        )
                                        .then(gridDragSelect),
                                    contentPadding = PaddingValues(
                                        start = 12.dp,
                                        end = 12.dp,
                                        top = 12.dp + contentTop,
                                        bottom = 12.dp + contentBottom
                                    ),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (hasHighlightsHeader) {
                                        item(
                                            key = "__gphotos_highlights__",
                                            contentType = 2,
                                            span = { GridItemSpan(maxLineSpan) }
                                        ) {
                                            GPhotosHighlightsCarousel(
                                                highlights = state.highlights,
                                                imageLoader = imageLoader,
                                                onOpenHighlight = galleryViewModel::openHighlight
                                            )
                                        }
                                    }
                                    itemsIndexed(
                                        items = rows,
                                        key = { _, row -> row.key },
                                        contentType = { _, row -> if (row is WebGalleryRow.DayHeader) 0 else 1 },
                                        span = { _, row ->
                                            if (row is WebGalleryRow.DayHeader) GridItemSpan(maxLineSpan) else GridItemSpan(1)
                                        }
                                    ) { _, row ->
                                        when (row) {
                                            is WebGalleryRow.DayHeader -> GPhotosDayHeader(row.dayStartMillis)
                                            is WebGalleryRow.Media -> GPhotosGridTile(
                                                item = row.item,
                                                selected = row.item.mediaKey in state.selection,
                                                selectionMode = state.selectionMode,
                                                imageLoader = imageLoader,
                                                onClick = {
                                                    if (state.selectionMode) {
                                                        galleryViewModel.toggleSelection(row.item.mediaKey)
                                                    } else {
                                                        galleryViewModel.openViewer(row.mediaIndex)
                                                    }
                                                },
                                                onLongClick = { galleryViewModel.toggleSelection(row.item.mediaKey) }
                                            )
                                        }
                                    }
                                    if (state.loadingMore) {
                                        item(span = { GridItemSpan(maxLineSpan) }) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 12.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                LiquidGlassProgressBar(modifier = Modifier.fillMaxWidth(0.45f))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (state.showQuotaDialog) {
        GlassAlertDialog(
            onDismissRequest = galleryViewModel::closeQuotaDialog,
            title = { Text("Google Account Storage") },
            text = {
                val q = state.quota
                if (q == null) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Loading storage details for ${selectedAccount?.email.orEmpty()}...")
                        LiquidGlassProgressBar(modifier = Modifier.fillMaxWidth())
                    }
                } else {
                    val fraction = (q.totalUsedBytes.toFloat() / q.totalAvailableBytes.coerceAtLeast(1L)).coerceIn(0f, 1f)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            "${Formatters.bytes(q.totalUsedBytes)} used of ${Formatters.bytes(q.totalAvailableBytes)}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        LiquidGlassProgressBar(
                            progress = { fraction },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            "Google Photos: ${Formatters.bytes(q.usedByPhotosBytes)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = galleryViewModel::closeQuotaDialog) { Text("Close") }
            }
        )
    }

    state.busyActionMessage?.let { msg ->
        BlockingProgressDialog(message = msg)
    }

    val viewerIdx = state.viewerIndex
    val viewerItems = state.visibleItems
    if (viewerIdx != null && viewerIdx in viewerItems.indices) {
        GPhotosFullscreenViewer(
            items = viewerItems,
            initialIndex = viewerIdx,
            account = selectedAccount,
            imageLoader = imageLoader,
            fastVideoUrlsFor = { item -> galleryViewModel.fastVideoUrlsFor(item) },
            onResolveFallbackVideoUrls = { item -> galleryViewModel.resolveFallbackVideoUrls(item) },
            selectedVideoQuality = state.preferredVideoQuality,
            onSelectVideoQuality = galleryViewModel::setPreferredVideoQuality,
            inTrash = state.inTrash,
            itemDetails = state.itemDetails,
            loadingDetails = state.loadingDetails,
            onPageChanged = galleryViewModel::setViewerIndex,
            onRequestDetails = galleryViewModel::loadDetailsFor,
            onDismissDetails = galleryViewModel::clearDetails,
            onToggleFavorite = { item -> galleryViewModel.toggleFavorite(listOf(item)) },
            onToggleArchive = { item -> galleryViewModel.toggleArchive(listOf(item), !item.isArchived) },
            onSave = { item -> galleryViewModel.downloadOrShareItem(item, shareAfter = false) },
            onShare = { item -> galleryViewModel.downloadOrShareItem(item, shareAfter = true) },
            onTrashOrRestore = { item ->
                if (state.inTrash) galleryViewModel.restoreFromTrash(listOf(item))
                else galleryViewModel.moveToTrash(listOf(item))
            },
            onPermanentlyDelete = { item -> pendingPermanentDelete = listOf(item) },
            onDismiss = galleryViewModel::closeViewer
        )
    }

    state.activeHighlight?.let { highlight ->
        GPhotosHighlightStoryViewer(
            highlight = highlight,
            loadingItems = state.loadingMemoryItems,
            account = selectedAccount,
            imageLoader = imageLoader,
            fastVideoUrlsFor = { item -> galleryViewModel.fastVideoUrlsFor(item) },
            onResolveFallbackVideoUrls = { item -> galleryViewModel.resolveFallbackVideoUrls(item) },
            selectedVideoQuality = state.preferredVideoQuality,
            onSelectVideoQuality = galleryViewModel::setPreferredVideoQuality,
            onSave = { item -> galleryViewModel.downloadOrShareItem(item, shareAfter = false) },
            onShare = { item -> galleryViewModel.downloadOrShareItem(item, shareAfter = true) },
            onGoToPhoto = { item -> galleryViewModel.goToPhotoFromHighlight(item) },
            onDismiss = galleryViewModel::closeHighlight
        )
    }

    editingPerson?.let { person ->
        GlassAlertDialog(
            onDismissRequest = { editingPerson = null },
            title = { Text(if (person.isNamed) "Edit name label" else "Add a name") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        PersonFaceThumb(
                            faceCropUrl = person.faceCropUrl,
                            imageLoader = imageLoader,
                            size = 44.dp
                        )
                        Text(
                            text = "Add or update the name for this person or pet in Google Photos.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedTextField(
                        value = editingPersonName,
                        onValueChange = { editingPersonName = it },
                        placeholder = { Text("Enter name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (person.isNamed) {
                        TextButton(
                            onClick = {
                                galleryViewModel.removePersonName(person)
                                editingPerson = null
                            }
                        ) {
                            Text("Remove name", color = MaterialTheme.colorScheme.error)
                        }
                    }
                    TextButton(onClick = { editingPerson = null }) {
                        Text("Cancel")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        galleryViewModel.renamePerson(person, editingPersonName)
                        editingPerson = null
                    },
                    enabled = editingPersonName.isNotBlank()
                ) {
                    Text("Done")
                }
            }
        )
    }

    confirmHidePerson?.let { person ->
        GlassAlertDialog(
            onDismissRequest = { confirmHidePerson = null },
            title = { Text("Hide face from memories?") },
            text = {
                Text(
                    "${person.name ?: "This person or pet"} will be hidden from Featured Memories and face suggestions in Google Photos."
                )
            },
            dismissButton = {
                TextButton(onClick = { confirmHidePerson = null }) {
                    Text("Cancel")
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        galleryViewModel.hidePersonFromMemories(person)
                        confirmHidePerson = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Hide")
                }
            }
        )
    }

    if (state.showHiddenPeopleSheet) {
        GPhotosHiddenPeopleSheet(
            people = state.people,
            imageLoader = imageLoader,
            onRename = { person ->
                galleryViewModel.setShowHiddenPeopleSheet(false)
                editingPerson = person
                editingPersonName = person.name.orEmpty()
            },
            onHide = { person ->
                galleryViewModel.setShowHiddenPeopleSheet(false)
                confirmHidePerson = person
            },
            onOpenPerson = { person ->
                galleryViewModel.setShowHiddenPeopleSheet(false)
                galleryViewModel.openPerson(person)
            },
            onDismiss = { galleryViewModel.setShowHiddenPeopleSheet(false) }
        )
    }

    if (pendingPermanentDelete.isNotEmpty()) {
        val count = pendingPermanentDelete.size
        GlassAlertDialog(
            onDismissRequest = { pendingPermanentDelete = emptyList() },
            title = { Text("Delete permanently?") },
            text = {
                Text(
                    if (count == 1) {
                        "This item will be permanently deleted from your Google Photos Trash and cannot be recovered."
                    } else {
                        "$count selected items will be permanently deleted from your Google Photos Trash and cannot be recovered."
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { pendingPermanentDelete = emptyList() }) {
                    Text("Cancel")
                }
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    onClick = {
                        val targets = pendingPermanentDelete
                        pendingPermanentDelete = emptyList()
                        galleryViewModel.permanentlyDeleteFromTrash(targets)
                    }
                ) {
                    Text("Delete forever")
                }
            }
        )
    }
}

private fun groupItemsByDay(items: List<GooglePhotosWebItem>): List<WebGalleryRow> {
    if (items.isEmpty()) return emptyList()
    val rows = ArrayList<WebGalleryRow>(items.size + 16)
    var lastDay = Long.MIN_VALUE
    items.forEachIndexed { index, item ->
        val day = Formatters.dayStart(item.timestampMs.takeIf { it > 0L } ?: item.creationTimestampMs)
        if (day != lastDay) {
            lastDay = day
            rows.add(WebGalleryRow.DayHeader(day))
        }
        rows.add(WebGalleryRow.Media(item, index))
    }
    return rows
}

@Composable
private fun GPhotosDayHeader(dayStartMillis: Long) {
    Text(
        text = when (val bucket = Formatters.dayBucket(dayStartMillis)) {
            DayBucket.Today -> "Today"
            DayBucket.Yesterday -> "Yesterday"
            is DayBucket.DaysAgo -> "${bucket.days} days ago"
            is DayBucket.Absolute -> bucket.text
        },
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .semantics { heading() }
            .padding(start = 4.dp, top = 12.dp, bottom = 4.dp)
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GPhotosGridTile(
    item: GooglePhotosWebItem,
    selected: Boolean,
    selectionMode: Boolean,
    imageLoader: ImageLoader,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .colorOsSpringPress(0.95f)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                }
            )
    ) {
        AsyncImage(
            model = item.gridThumbUrl(480),
            imageLoader = imageLoader,
            contentDescription = item.descriptionShort,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        if (item.isVideo && item.durationMs != null) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = Color.Black.copy(alpha = 0.62f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(5.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = Formatters.duration(item.durationMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White
                    )
                }
            }
        }
        if (item.isFavorite) {
            Icon(
                imageVector = Icons.Rounded.Favorite,
                contentDescription = null,
                tint = Color(0xFFFF4D6D),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(6.dp)
                    .size(16.dp)
            )
        }
        if (selectionMode || selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(if (selected) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.45f)),
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun GPhotosAlbumCard(
    album: GooglePhotosWebAlbum,
    imageLoader: ImageLoader,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = ColorOsStyle.cardContainerColor(),
        border = ColorOsStyle.glassBorder(),
        modifier = Modifier
            .fillMaxWidth()
            .colorOsSpringPress(0.96f)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.1f)
                    .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            ) {
                if (album.thumbUrl.isNotBlank()) {
                    AsyncImage(
                        model = album.coverThumbUrl(520),
                        imageLoader = imageLoader,
                        contentDescription = album.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = album.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = buildString {
                        append("${album.itemCount} items")
                        if (album.isShared) append(" · Shared")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun GPhotosFullscreenViewer(
    items: List<GooglePhotosWebItem>,
    initialIndex: Int,
    account: GoogleAccount?,
    imageLoader: ImageLoader,
    fastVideoUrlsFor: (GooglePhotosWebItem) -> List<String>,
    onResolveFallbackVideoUrls: suspend (GooglePhotosWebItem) -> List<String>,
    selectedVideoQuality: GPhotosVideoQuality,
    onSelectVideoQuality: (String) -> Unit,
    inTrash: Boolean,
    itemDetails: GooglePhotosItemDetails?,
    loadingDetails: Boolean,
    onPageChanged: (Int) -> Unit,
    onRequestDetails: (GooglePhotosWebItem) -> Unit,
    onDismissDetails: () -> Unit,
    onToggleFavorite: (GooglePhotosWebItem) -> Unit,
    onToggleArchive: (GooglePhotosWebItem) -> Unit,
    onSave: (GooglePhotosWebItem) -> Unit,
    onShare: (GooglePhotosWebItem) -> Unit,
    onTrashOrRestore: (GooglePhotosWebItem) -> Unit,
    onPermanentlyDelete: (GooglePhotosWebItem) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val pagerState = rememberPagerState(initialPage = initialIndex) { items.size }
        val scope = rememberCoroutineScope()
        val haptic = LocalHapticFeedback.current
        var chromeVisible by remember { mutableStateOf(true) }
        var showOverflow by remember { mutableStateOf(false) }
        var showInfoSheet by remember { mutableStateOf(false) }
        var isCurrentPageZoomed by remember { mutableStateOf(false) }

        LaunchedEffect(pagerState.currentPage) {
            isCurrentPageZoomed = false
            onPageChanged(pagerState.currentPage)
        }

        val currentItem = items.getOrNull(pagerState.currentPage) ?: items.first()
        val backdrop: GlassBackdrop? = if (LocalLiquidGlass.current) rememberGlassBackdrop() else null
        val liquidGlass = LocalLiquidGlass.current

        val openInfo: () -> Unit = {
            showInfoSheet = true
            onRequestDetails(currentItem)
        }

        CompositionLocalProviderHost(backdrop) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            ) {
                HorizontalPager(
                    state = pagerState,
                    userScrollEnabled = !isCurrentPageZoomed,
                    beyondViewportPageCount = 1,
                    modifier = Modifier
                        .fillMaxSize()
                        .glassSource(backdrop),
                    key = { idx -> items[idx].mediaKey }
                ) { page ->
                    val item = items[page]
                    if (item.isVideo) {
                        var retryNonce by remember(item.mediaKey) { mutableIntStateOf(0) }
                        val streamUrls = remember(item.mediaKey, selectedVideoQuality, retryNonce) {
                            fastVideoUrlsFor(item)
                        }
                        val exoPlayerSlot = LocalGPhotosVideoPlayer.current
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            if (exoPlayerSlot != null && streamUrls.isNotEmpty()) {
                                exoPlayerSlot(
                                    GPhotosVideoPlayerRequest(
                                        streamUrls = streamUrls,
                                        accountEmail = account?.email,
                                        thumbnailUrl = item.previewImageUrl(1280),
                                        imageLoader = imageLoader,
                                        isActivePage = page == pagerState.currentPage,
                                        chromeVisible = chromeVisible,
                                        onChromeVisibleChange = { chromeVisible = it },
                                        availableQualities = GPhotosVideoQuality.entries.map { it.label },
                                        selectedQuality = selectedVideoQuality.label,
                                        onSelectQuality = onSelectVideoQuality,
                                        onRetryStream = { retryNonce++ },
                                        onResolveFallbackUrls = { onResolveFallbackVideoUrls(item) }
                                    ),
                                    Modifier.fillMaxSize()
                                )
                            } else {
                                val fallbackUrl = streamUrls.firstOrNull()
                                if (fallbackUrl != null) {
                                    AndroidView(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clickable { chromeVisible = !chromeVisible },
                                        factory = { ctx ->
                                            VideoView(ctx).apply {
                                                setOnPreparedListener { mp ->
                                                    mp.isLooping = false
                                                    if (page == pagerState.currentPage) start()
                                                }
                                                setVideoURI(fallbackUrl.toUri())
                                            }
                                        },
                                        update = { vv ->
                                            if (page != pagerState.currentPage && vv.isPlaying) {
                                                vv.pause()
                                            }
                                        }
                                    )
                                } else {
                                    AsyncImage(
                                        model = item.previewImageUrl(1280),
                                        imageLoader = imageLoader,
                                        contentDescription = item.descriptionShort,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }
                    } else {
                        val sharedZoomSlot = LocalGPhotosZoomableImage.current
                        if (sharedZoomSlot != null) {
                            sharedZoomSlot(
                                item.previewImageUrl(1920),
                                item.descriptionShort,
                                imageLoader,
                                { chromeVisible = !chromeVisible },
                                openInfo,
                                { zoomed ->
                                    if (pagerState.currentPage == page) isCurrentPageZoomed = zoomed
                                },
                                Modifier.fillMaxSize()
                            )
                        } else {
                            ZoomableGPhotosImage(
                                url = item.previewImageUrl(1920),
                                contentDescription = item.descriptionShort,
                                imageLoader = imageLoader,
                                onTap = { chromeVisible = !chromeVisible },
                                onSwipeUp = openInfo,
                                onZoomedChanged = { zoomed ->
                                    if (pagerState.currentPage == page) isCurrentPageZoomed = zoomed
                                }
                            )
                        }
                    }
                }

                // Top Bar overlay (stacked Date + Time, Back, Overflow)
                AnimatedVisibility(
                    visible = chromeVisible,
                    enter = slideInVertically { -it } + fadeIn(),
                    exit = slideOutVertically { -it } + fadeOut(),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GlassCircleButton(backdrop = backdrop, liquidGlass = liquidGlass, onClick = onDismiss) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (backdrop != null && liquidGlass) Color.Transparent else Color.Black.copy(alpha = 0.45f),
                            border = ColorOsStyle.glassBorder(emphasized = liquidGlass),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .let { m ->
                                    if (backdrop != null && liquidGlass) {
                                        m.liquidGlass(backdrop, GlassStyles.toolbarButton())
                                    } else m
                                }
                        ) {
                            val ts = currentItem.timestampMs.takeIf { it > 0L } ?: currentItem.creationTimestampMs
                            Column(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = Formatters.date(ts),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                                Text(
                                    text = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(ts)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.78f)
                                )
                            }
                        }
                        Box {
                            GlassCircleButton(
                                backdrop = backdrop,
                                liquidGlass = liquidGlass,
                                onClick = { showOverflow = true }
                            ) {
                                Icon(Icons.Rounded.MoreVert, contentDescription = "Actions", tint = Color.White)
                            }
                            GlassDropdownMenu(
                                expanded = showOverflow,
                                onDismissRequest = { showOverflow = false }
                            ) {
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Rounded.Download, contentDescription = null) },
                                    text = { Text("Save to device") },
                                    onClick = {
                                        showOverflow = false
                                        onSave(currentItem)
                                    }
                                )
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null) },
                                    text = { Text("Share") },
                                    onClick = {
                                        showOverflow = false
                                        onShare(currentItem)
                                    }
                                )
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Outlined.Info, contentDescription = null) },
                                    text = { Text("Details") },
                                    onClick = {
                                        showOverflow = false
                                        openInfo()
                                    }
                                )
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(
                                            if (currentItem.isArchived) Icons.Rounded.Unarchive else Icons.Outlined.Archive,
                                            contentDescription = null
                                        )
                                    },
                                    text = { Text(if (currentItem.isArchived) "Unarchive" else "Archive") },
                                    onClick = {
                                        showOverflow = false
                                        onToggleArchive(currentItem)
                                    }
                                )
                                if (inTrash) {
                                    DropdownMenuItem(
                                        leadingIcon = { Icon(Icons.Rounded.RestoreFromTrash, contentDescription = null) },
                                        text = { Text("Restore") },
                                        onClick = {
                                            showOverflow = false
                                            onTrashOrRestore(currentItem)
                                        }
                                    )
                                    DropdownMenuItem(
                                        leadingIcon = {
                                            Icon(
                                                Icons.Outlined.DeleteForever,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        },
                                        text = {
                                            Text("Delete permanently", color = MaterialTheme.colorScheme.error)
                                        },
                                        onClick = {
                                            showOverflow = false
                                            onPermanentlyDelete(currentItem)
                                        }
                                    )
                                } else {
                                    DropdownMenuItem(
                                        leadingIcon = { Icon(Icons.Outlined.Delete, contentDescription = null) },
                                        text = { Text("Move to trash") },
                                        onClick = {
                                            showOverflow = false
                                            onTrashOrRestore(currentItem)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // Bottom Filmstrip + 3-piece Glass Action Dock (hidden during video playback so TeleDrive PlayerControls are unobstructed)
                AnimatedVisibility(
                    visible = chromeVisible && !currentItem.isVideo,
                    enter = slideInVertically { it } + fadeIn(),
                    exit = slideOutVertically { it } + fadeOut(),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(bottom = 14.dp)
                ) {
                    val stripState = rememberLazyListState()
                    LaunchedEffect(pagerState.currentPage) {
                        stripState.animateScrollToItem(pagerState.currentPage, scrollOffset = -260)
                    }
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        if (items.size > 1) {
                            LazyRow(
                                state = stripState,
                                contentPadding = PaddingValues(horizontal = 24.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                itemsIndexed(items, key = { _, it -> it.mediaKey }) { idx, it ->
                                    val selected = idx == pagerState.currentPage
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
                                                } else Modifier
                                            )
                                            .clickable {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                scope.launch { pagerState.animateScrollToPage(idx) }
                                            }
                                    ) {
                                        AsyncImage(
                                            model = it.gridThumbUrl(180),
                                            imageLoader = imageLoader,
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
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
                            GlassCircleButton(
                                backdrop = backdrop,
                                liquidGlass = liquidGlass,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onShare(currentItem)
                                }
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = "Share", tint = Color.White, modifier = Modifier.size(22.dp))
                            }

                            Surface(
                                shape = CircleShape,
                                color = if (backdrop != null && liquidGlass) Color.Transparent else Color.Black.copy(alpha = 0.65f),
                                contentColor = Color.White,
                                border = ColorOsStyle.glassBorder(emphasized = liquidGlass),
                                modifier = Modifier
                                    .height(52.dp)
                                    .clip(CircleShape)
                                    .let { m ->
                                        if (backdrop != null && liquidGlass) {
                                            m.liquidGlass(backdrop, GlassStyles.bar(null, MaterialTheme.colorScheme.surfaceContainerHigh))
                                        } else m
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
                                            onToggleFavorite(currentItem)
                                        },
                                        modifier = Modifier.colorOsSpringPress(0.88f)
                                    ) {
                                        Icon(
                                            imageVector = if (currentItem.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                            contentDescription = "Favorite",
                                            tint = if (currentItem.isFavorite) Color(0xFFFF4D6D) else Color.White,
                                            modifier = Modifier.size(23.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSave(currentItem)
                                        },
                                        modifier = Modifier.colorOsSpringPress(0.88f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Download,
                                            contentDescription = "Save to device",
                                            tint = Color.White,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onTrashOrRestore(currentItem)
                                        },
                                        modifier = Modifier.colorOsSpringPress(0.88f)
                                    ) {
                                        Icon(
                                            imageVector = if (inTrash) Icons.Rounded.RestoreFromTrash else Icons.Outlined.Delete,
                                            contentDescription = if (inTrash) "Restore" else "Move to trash",
                                            tint = Color.White,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    if (inTrash) {
                                        IconButton(
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onPermanentlyDelete(currentItem)
                                            },
                                            modifier = Modifier.colorOsSpringPress(0.88f)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.DeleteForever,
                                                contentDescription = "Delete permanently",
                                                tint = Color(0xFFFF6B6B),
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            GlassCircleButton(
                                backdrop = backdrop,
                                liquidGlass = liquidGlass,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    openInfo()
                                }
                            ) {
                                Icon(Icons.Outlined.Info, contentDescription = "Details", tint = Color.White, modifier = Modifier.size(22.dp))
                            }
                        }
                    }
                }
            }
        }

        if (showInfoSheet) {
            GlassModalBottomSheet(
                onDismissRequest = {
                    showInfoSheet = false
                    onDismissDetails()
                }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = itemDetails?.fileName ?: "Google Photos Item",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    if (loadingDetails && itemDetails == null) {
                        LiquidGlassProgressBar(modifier = Modifier.fillMaxWidth())
                    }
                    val ts = itemDetails?.timestampMs ?: currentItem.timestampMs
                    GPhotosInfoRow("Taken", Formatters.dateTime(ts))
                    val w = itemDetails?.width ?: currentItem.width
                    val h = itemDetails?.height ?: currentItem.height
                    if (w > 0 && h > 0) GPhotosInfoRow("Resolution", "$w × $h")
                    itemDetails?.sizeBytes?.let { GPhotosInfoRow("Size", Formatters.bytes(it)) }
                    (itemDetails?.durationMs ?: currentItem.durationMs)?.let { GPhotosInfoRow("Duration", Formatters.duration(it)) }
                    itemDetails?.cameraInfo?.let { GPhotosInfoRow("Camera", it) }
                    (itemDetails?.locationName ?: currentItem.geoLocationName)?.let { GPhotosInfoRow("Location", it) }
                    (itemDetails?.description ?: currentItem.descriptionShort)?.let { GPhotosInfoRow("Description", it) }
                    itemDetails?.albumTitles?.takeIf { it.isNotEmpty() }?.let {
                        GPhotosInfoRow("Albums", it.joinToString(", "))
                    }
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun GPhotosInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(16.dp))
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun GlassCircleButton(
    backdrop: GlassBackdrop?,
    liquidGlass: Boolean,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (backdrop != null && liquidGlass) Color.Transparent else Color.Black.copy(alpha = 0.55f),
        contentColor = Color.White,
        border = ColorOsStyle.glassBorder(emphasized = liquidGlass),
        modifier = Modifier
            .size(52.dp)
            .colorOsSpringPress(0.90f, pullStrength = 1.15f)
            .clip(CircleShape)
            .let { m ->
                if (backdrop != null && liquidGlass) {
                    m.liquidGlass(backdrop, GlassStyles.bar(null, MaterialTheme.colorScheme.surfaceContainerHigh))
                } else m
            }
    ) {
        Box(contentAlignment = Alignment.Center) {
            content()
        }
    }
}

@Composable
private fun ZoomableGPhotosImage(
    url: String,
    contentDescription: String?,
    imageLoader: ImageLoader,
    onTap: () -> Unit,
    onSwipeUp: () -> Unit,
    onZoomedChanged: (Boolean) -> Unit = {}
) {
    var scale by remember(url) { mutableFloatStateOf(1f) }
    var offset by remember(url) { mutableStateOf(Offset.Zero) }
    val stretchEnabled = LocalStretchEffect.current
    val scope = rememberCoroutineScope()
    val pullY = remember { Animatable(0f) }
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(scale) {
        onZoomedChanged(scale > 1.02f)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                if (scale > 1.01f) {
                    scaleX = scale
                    scaleY = scale
                    val maxX = (size.width * (scale - 1f)) / 2f
                    val maxY = (size.height * (scale - 1f)) / 2f
                    translationX = offset.x.coerceIn(-maxX, maxX)
                    translationY = offset.y.coerceIn(-maxY, maxY)
                } else if (pullY.value != 0f) {
                    translationY = pullY.value * 0.42f
                    val stretch = 1f + abs(pullY.value) / 2400f
                    scaleY = stretch.coerceAtMost(1.045f)
                    scaleX = (1f - (stretch - 1f) * 0.35f).coerceAtLeast(0.975f)
                }
            }
            .pointerInput(url) {
                detectTapGestures(
                    onDoubleTap = {
                        if (scale > 1.05f) {
                            scale = 1f
                            offset = Offset.Zero
                        } else {
                            scale = 2.5f
                        }
                    },
                    onTap = { onTap() }
                )
            }
            .pointerInput(url) {
                detectTransformGestures { _, pan, zoom, _ ->
                    val nextScale = (scale * zoom).coerceIn(1f, 5f)
                    if (nextScale > 1.02f) {
                        val maxX = (size.width * (nextScale - 1f)) / 2f
                        val maxY = (size.height * (nextScale - 1f)) / 2f
                        scale = nextScale
                        offset = Offset(
                            x = (offset.x + pan.x).coerceIn(-maxX, maxX),
                            y = (offset.y + pan.y).coerceIn(-maxY, maxY)
                        )
                    } else {
                        scale = 1f
                        offset = Offset.Zero
                    }
                }
            }
            .pointerInput(url, stretchEnabled) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val startPos = down.position
                    var fired = false
                    var multiTouch = false
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Final)
                        val active = event.changes.filter { it.pressed }
                        if (active.size > 1) multiTouch = true
                        if (active.isEmpty()) break
                        val cur = active.firstOrNull { it.id == down.id } ?: active.first()
                        val dy = cur.position.y - startPos.y
                        val dx = cur.position.x - startPos.x
                        if (stretchEnabled && !multiTouch && scale <= 1.03f && abs(dy) > abs(dx) * 1.15f) {
                            val clamped = tanh(dy / 180f) * 72f
                            scope.launch { pullY.snapTo(clamped) }
                        }
                        if (!fired && !multiTouch && scale <= 1.03f && dy < -95f && abs(dy) > abs(dx) * 1.4f) {
                            fired = true
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSwipeUp()
                        }
                    }
                    if (pullY.value != 0f) {
                        scope.launch {
                            pullY.animateTo(0f, spring(dampingRatio = 0.50f, stiffness = 420f))
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        AsyncImage(
            model = url,
            imageLoader = imageLoader,
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun CompositionLocalProviderHost(
    backdrop: GlassBackdrop?,
    content: @Composable () -> Unit
) {
    androidx.compose.runtime.CompositionLocalProvider(
        LocalGlassBackdrop provides backdrop,
        LocalGlassMenuBackdrop provides backdrop
    ) {
        content()
    }
}

@Composable
private fun GPhotosHighlightsCarousel(
    highlights: List<GPhotosHighlight>,
    imageLoader: ImageLoader,
    onOpenHighlight: (GPhotosHighlight) -> Unit
) {
    if (highlights.isEmpty()) return
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "Memories & Highlights",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(horizontal = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            itemsIndexed(highlights, key = { _, h -> h.id }) { _, highlight ->
                val coverUrl = highlight.resolvedCoverUrl
                Surface(
                    onClick = { onOpenHighlight(highlight) },
                    shape = RoundedCornerShape(20.dp),
                    color = ColorOsStyle.cardContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh),
                    border = ColorOsStyle.glassBorder(emphasized = true),
                    modifier = Modifier
                        .size(width = 136.dp, height = 180.dp)
                        .colorOsSpringPress(0.94f, pullStrength = 0.9f)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        if (coverUrl.isNotBlank()) {
                            AsyncImage(
                                model = coverUrl,
                                imageLoader = imageLoader,
                                contentDescription = highlight.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        0.0f to Color.Black.copy(alpha = 0.25f),
                                        0.45f to Color.Transparent,
                                        1.0f to Color.Black.copy(alpha = 0.78f)
                                    )
                                )
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(10.dp)
                        ) {
                            Text(
                                text = highlight.badge,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = highlight.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = highlight.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.82f),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GPhotosHighlightStoryViewer(
    highlight: GPhotosHighlight,
    loadingItems: Boolean,
    account: GoogleAccount?,
    imageLoader: ImageLoader,
    fastVideoUrlsFor: (GooglePhotosWebItem) -> List<String>,
    onResolveFallbackVideoUrls: suspend (GooglePhotosWebItem) -> List<String>,
    selectedVideoQuality: GPhotosVideoQuality,
    onSelectVideoQuality: (String) -> Unit,
    onSave: (GooglePhotosWebItem) -> Unit,
    onShare: (GooglePhotosWebItem) -> Unit,
    onGoToPhoto: (GooglePhotosWebItem) -> Unit,
    onDismiss: () -> Unit
) {
    val slides = highlight.items
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val backdrop: GlassBackdrop? = if (LocalLiquidGlass.current) rememberGlassBackdrop() else null
        val liquidGlass = LocalLiquidGlass.current

        if (slides.isEmpty()) {
            CompositionLocalProviderHost(backdrop) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black)
                ) {
                    val coverUrl = highlight.resolvedCoverUrl
                    if (coverUrl.isNotBlank()) {
                        AsyncImage(
                            model = coverUrl,
                            imageLoader = imageLoader,
                            contentDescription = highlight.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { alpha = 0.42f }
                        )
                    }
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 12.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GlassCircleButton(backdrop = backdrop, liquidGlass = liquidGlass, onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close highlight", tint = Color.White)
                        }
                        Column {
                            Text(
                                text = highlight.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (loadingItems) "Loading memory..." else "No items available in this memory",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                        }
                    }
                    if (loadingItems) {
                        CircularProgressIndicator(
                            color = Color.White,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                }
            }
            return@Dialog
        }

        var index by remember(highlight.id) { mutableIntStateOf(0) }
        var showMenu by remember { mutableStateOf(false) }
        var paused by remember { mutableStateOf(false) }
        var videoChromeVisible by remember { mutableStateOf(false) }
        val storyProgress = remember { Animatable(0f) }

        val currentItem = slides.getOrElse(index) { slides.first() }

        LaunchedEffect(index, paused, showMenu, slides.size, currentItem.mediaKey) {
            if (paused || showMenu || currentItem.isVideo) return@LaunchedEffect
            storyProgress.snapTo(0f)
            storyProgress.animateTo(1f, tween(durationMillis = 5200))
            if (index < slides.lastIndex) {
                index++
            } else {
                onDismiss()
            }
        }

        CompositionLocalProviderHost(backdrop) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            ) {
                if (currentItem.isVideo) {
                    val streamUrls = remember(currentItem.mediaKey, selectedVideoQuality) {
                        fastVideoUrlsFor(currentItem)
                    }
                    val exoPlayerSlot = LocalGPhotosVideoPlayer.current
                    if (exoPlayerSlot != null && streamUrls.isNotEmpty()) {
                        exoPlayerSlot(
                            GPhotosVideoPlayerRequest(
                                streamUrls = streamUrls,
                                accountEmail = account?.email,
                                thumbnailUrl = currentItem.previewImageUrl(1280),
                                imageLoader = imageLoader,
                                isActivePage = true,
                                chromeVisible = videoChromeVisible,
                                onChromeVisibleChange = { videoChromeVisible = it },
                                availableQualities = GPhotosVideoQuality.entries.map { it.label },
                                selectedQuality = selectedVideoQuality.label,
                                onSelectQuality = onSelectVideoQuality,
                                onRetryStream = {},
                                onResolveFallbackUrls = { onResolveFallbackVideoUrls(currentItem) }
                            ),
                            Modifier.fillMaxSize()
                        )
                    } else {
                        AsyncImage(
                            model = currentItem.previewImageUrl(1920),
                            imageLoader = imageLoader,
                            contentDescription = highlight.title,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                } else {
                    AsyncImage(
                        model = currentItem.previewImageUrl(1920),
                        imageLoader = imageLoader,
                        contentDescription = highlight.title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(index, slides.size) {
                                detectTapGestures(
                                    onPress = {
                                        paused = true
                                        tryAwaitRelease()
                                        paused = false
                                    },
                                    onTap = { tap ->
                                        if (tap.x < size.width * 0.34f) {
                                            if (index > 0) index--
                                        } else {
                                            if (index < slides.lastIndex) index++ else onDismiss()
                                        }
                                    }
                                )
                            }
                    )
                }

                // Story Top Progress + Header + 3-Dot Menu
                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                0f to Color.Black.copy(alpha = 0.65f),
                                1f to Color.Transparent
                            )
                        )
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        slides.forEachIndexed { slideIdx, _ ->
                            val frac = when {
                                slideIdx < index -> 1f
                                slideIdx == index -> if (currentItem.isVideo) 0.5f else storyProgress.value
                                else -> 0f
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(Color.White.copy(alpha = 0.32f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(frac.coerceIn(0f, 1f))
                                        .height(3.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(Color.White)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            GlassCircleButton(backdrop = backdrop, liquidGlass = liquidGlass, onClick = onDismiss) {
                                Icon(Icons.Rounded.Close, contentDescription = "Close highlight", tint = Color.White)
                            }
                            Column {
                                Text(
                                    text = highlight.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val ts = currentItem.timestampMs.takeIf { it > 0L } ?: currentItem.creationTimestampMs
                                Text(
                                    text = "${Formatters.date(ts)} · ${index + 1}/${slides.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.8f)
                                )
                            }
                        }
                        Box {
                            GlassCircleButton(
                                backdrop = backdrop,
                                liquidGlass = liquidGlass,
                                onClick = { showMenu = true }
                            ) {
                                Icon(Icons.Rounded.MoreVert, contentDescription = "Moment actions", tint = Color.White)
                            }
                            GlassDropdownMenu(
                                expanded = showMenu,
                                onDismissRequest = { showMenu = false }
                            ) {
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Rounded.Download, contentDescription = null) },
                                    text = { Text("Save to device") },
                                    onClick = {
                                        showMenu = false
                                        onSave(currentItem)
                                    }
                                )
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null) },
                                    text = { Text("Share") },
                                    onClick = {
                                        showMenu = false
                                        onShare(currentItem)
                                    }
                                )
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Rounded.PhotoLibrary, contentDescription = null) },
                                    text = { Text("Go to photo") },
                                    onClick = {
                                        showMenu = false
                                        onGoToPhoto(currentItem)
                                    }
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
private fun PersonFaceThumb(
    faceCropUrl: String,
    imageLoader: ImageLoader,
    size: Dp,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = CircleShape,
        color = ColorOsStyle.subtleCardColor(),
        border = ColorOsStyle.glassBorder(emphasized = false),
        modifier = modifier.size(size)
    ) {
        if (faceCropUrl.isNotBlank()) {
            AsyncImage(
                model = faceCropUrl,
                imageLoader = imageLoader,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            )
        } else {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Icon(
                    imageVector = Icons.Rounded.Face,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(size * 0.55f)
                )
            }
        }
    }
}

@Composable
private fun GPhotosPeopleTab(
    people: List<GooglePhotosPersonCluster>,
    loading: Boolean,
    error: String?,
    gridState: LazyGridState,
    contentTop: Dp,
    contentBottom: Dp,
    imageLoader: ImageLoader,
    onRefresh: () -> Unit,
    onOpenHideAndShow: () -> Unit,
    onOpenPerson: (GooglePhotosPersonCluster) -> Unit,
    onRenamePerson: (GooglePhotosPersonCluster) -> Unit,
    onRemoveName: (GooglePhotosPersonCluster) -> Unit,
    onHidePerson: (GooglePhotosPersonCluster) -> Unit
) {
    when {
        loading && people.isEmpty() -> {
            CollectionSkeleton(
                columns = 4,
                contentPadding = PaddingValues(
                    start = 12.dp,
                    end = 12.dp,
                    top = 12.dp + contentTop,
                    bottom = 12.dp + contentBottom
                ),
                horizontalSpacing = 12.dp,
                verticalSpacing = 14.dp,
                item = { brush ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(74.dp)
                                .clip(CircleShape)
                                .background(brush)
                        )
                        Box(
                            modifier = Modifier
                                .width(54.dp)
                                .height(10.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(brush)
                        )
                    }
                }
            )
        }

        error != null && people.isEmpty() -> {
            ErrorState(
                message = error,
                onRetry = onRefresh,
                modifier = Modifier.padding(top = contentTop, bottom = contentBottom)
            )
        }

        people.isEmpty() -> {
            EmptyState(
                icon = Icons.Outlined.Face,
                title = "No people or pets found",
                description = "Faces grouped in Google Photos will appear here.",
                modifier = Modifier.padding(top = contentTop, bottom = contentBottom)
            )
        }

        else -> {
            val visiblePeople = remember(people) { people.filterNot { it.isHidden } }
            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Fixed(4),
                contentPadding = PaddingValues(
                    start = 12.dp,
                    end = 12.dp,
                    top = 10.dp + contentTop,
                    bottom = 12.dp + contentBottom
                ),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item(
                    key = "__people_header__",
                    span = { GridItemSpan(maxLineSpan) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "People & Pets (${visiblePeople.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Surface(
                                onClick = onOpenHideAndShow,
                                shape = RoundedCornerShape(50),
                                color = ColorOsStyle.subtleCardColor(),
                                border = ColorOsStyle.glassBorder(emphasized = false),
                                modifier = Modifier.colorOsSpringPress(0.94f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.VisibilityOff,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Hide & show",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                            IconButton(
                                onClick = onRefresh,
                                modifier = Modifier.colorOsSpringPress(0.90f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Refresh people",
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                itemsIndexed(
                    items = visiblePeople,
                    key = { _, p -> p.clusterMediaKey }
                ) { _, person ->
                    GPhotosPersonCard(
                        person = person,
                        imageLoader = imageLoader,
                        onClick = { onOpenPerson(person) },
                        onRename = { onRenamePerson(person) },
                        onRemoveName = { onRemoveName(person) },
                        onHide = { onHidePerson(person) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GPhotosPersonCard(
    person: GooglePhotosPersonCluster,
    imageLoader: ImageLoader,
    onClick: () -> Unit,
    onRename: () -> Unit,
    onRemoveName: () -> Unit,
    onHide: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }
    Box {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .colorOsSpringPress(0.94f)
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = { showMenu = true }
                )
                .padding(vertical = 4.dp, horizontal = 2.dp)
        ) {
            Box {
                PersonFaceThumb(
                    faceCropUrl = person.faceCropUrl,
                    imageLoader = imageLoader,
                    size = 74.dp
                )
                if (person.isMe) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.align(Alignment.BottomEnd)
                    ) {
                        Text(
                            text = "ME",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }
            }
            Text(
                text = person.displayName,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (person.isNamed) FontWeight.Medium else FontWeight.SemiBold,
                color = if (person.isNamed) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.primary
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }

        GlassDropdownMenu(
            expanded = showMenu,
            onDismissRequest = { showMenu = false }
        ) {
            DropdownMenuItem(
                leadingIcon = { Icon(Icons.Rounded.PhotoLibrary, contentDescription = null) },
                text = { Text("View photos") },
                onClick = {
                    showMenu = false
                    onClick()
                }
            )
            DropdownMenuItem(
                leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                text = { Text(if (person.isNamed) "Edit name label" else "Add a name") },
                onClick = {
                    showMenu = false
                    onRename()
                }
            )
            if (person.isNamed) {
                DropdownMenuItem(
                    leadingIcon = { Icon(Icons.Rounded.Close, contentDescription = null) },
                    text = { Text("Remove name label") },
                    onClick = {
                        showMenu = false
                        onRemoveName()
                    }
                )
            }
            DropdownMenuItem(
                leadingIcon = { Icon(Icons.Rounded.VisibilityOff, contentDescription = null) },
                text = { Text("Hide face from memories") },
                onClick = {
                    showMenu = false
                    onHide()
                }
            )
        }
    }
}

@Composable
private fun GPhotosHiddenPeopleSheet(
    people: List<GooglePhotosPersonCluster>,
    imageLoader: ImageLoader,
    onRename: (GooglePhotosPersonCluster) -> Unit,
    onHide: (GooglePhotosPersonCluster) -> Unit,
    onOpenPerson: (GooglePhotosPersonCluster) -> Unit,
    onDismiss: () -> Unit
) {
    GlassModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Manage People & Pets",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Tap a person to view photos, add or edit their name label, or hide their face from Featured Memories.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (people.isEmpty()) {
                Text(
                    text = "No faces loaded yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                people.forEach { person ->
                    Surface(
                        onClick = { onOpenPerson(person) },
                        shape = RoundedCornerShape(14.dp),
                        color = ColorOsStyle.subtleCardColor(),
                        border = ColorOsStyle.glassBorder(emphasized = false),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                PersonFaceThumb(
                                    faceCropUrl = person.faceCropUrl,
                                    imageLoader = imageLoader,
                                    size = 40.dp
                                )
                                Column {
                                    Text(
                                        text = person.displayName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (person.isMe || person.isHidden) {
                                        Text(
                                            text = buildString {
                                                if (person.isMe) append("Me")
                                                if (person.isMe && person.isHidden) append(" · ")
                                                if (person.isHidden) append("Hidden from memories")
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { onRename(person) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = "Edit name label",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                if (!person.isHidden) {
                                    IconButton(onClick = { onHide(person) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.VisibilityOff,
                                            contentDescription = "Hide face",
                                            modifier = Modifier.size(18.dp)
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
}
