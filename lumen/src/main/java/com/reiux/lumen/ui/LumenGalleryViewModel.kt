package com.reiux.lumen.ui

import android.app.Application
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import coil3.ImageLoader
import coil3.decode.DataSource
import coil3.decode.ImageSource
import coil3.disk.DiskCache
import coil3.fetch.FetchResult
import coil3.fetch.Fetcher
import coil3.fetch.SourceFetchResult
import coil3.memory.MemoryCache
import coil3.request.Options
import coil3.request.crossfade
import okio.Path.Companion.toOkioPath
import com.reiux.lumen.LumenEngine
import com.reiux.lumen.data.model.GoogleAccount
import com.reiux.lumen.data.network.GPhotosVideoQuality
import com.reiux.lumen.data.network.GoogleAuthClient
import com.reiux.lumen.data.network.GooglePhotosClient
import com.reiux.lumen.data.network.GooglePhotosItemDetails
import com.reiux.lumen.data.network.GooglePhotosQuota
import com.reiux.lumen.data.network.GooglePhotosWebAlbum
import com.reiux.lumen.data.network.GooglePhotosWebClient
import com.reiux.lumen.data.network.GooglePhotosWebItem
import com.reiux.lumen.data.network.WebLibrarySource
import com.reiux.lumen.data.network.WebSessionAuthRequiredException
import com.reiux.lumen.util.LumenLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Request
import okio.Buffer
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap

enum class GPhotosGalleryTab(val label: String) {
    ALL("All"),
    PHOTOS("Photos"),
    VIDEOS("Videos"),
    ALBUMS("Albums")
}

enum class GPhotosExploreSection(val label: String, val searchQuery: String? = null) {
    LIBRARY("Library"),
    FAVORITES("Favorites"),
    RECENT("Recently added"),
    ARCHIVE("Archive"),
    TRASH("Trash"),
    SCREENSHOTS("Screenshots", "Screenshots"),
    SELFIES("Selfies", "Selfies"),
    DOCUMENTS("Documents", "Documents"),
    NATURE("Nature", "Nature"),
    FOOD("Food", "Food")
}

data class GPhotosGalleryUiState(
    val tab: GPhotosGalleryTab = GPhotosGalleryTab.ALL,
    val explore: GPhotosExploreSection = GPhotosExploreSection.LIBRARY,
    val searchQuery: String = "",
    val submittedQuery: String? = null,
    val searchOpen: Boolean = false,
    val activeAlbum: GooglePhotosWebAlbum? = null,
    val rawItems: List<GooglePhotosWebItem> = emptyList(),
    val albums: List<GooglePhotosWebAlbum> = emptyList(),
    val nextPageId: String? = null,
    val albumsNextPageId: String? = null,
    val loading: Boolean = false,
    val loadingMore: Boolean = false,
    val refreshing: Boolean = false,
    val needsWebAuthEmail: String? = null,
    val error: String? = null,
    val gridColumns: Int = 3,
    val selection: Set<String> = emptySet(),
    val quota: GooglePhotosQuota? = null,
    val showQuotaDialog: Boolean = false,
    val viewerIndex: Int? = null,
    val itemDetails: GooglePhotosItemDetails? = null,
    val loadingDetails: Boolean = false,
    val busyActionMessage: String? = null,
    val albumPickerLoading: Boolean = false,
    val albumPickerError: String? = null,
    val albumActionError: String? = null,
    val preferredVideoQuality: GPhotosVideoQuality = GPhotosVideoQuality.AUTO
) {
    val visibleItems: List<GooglePhotosWebItem>
        get() = when (tab) {
            GPhotosGalleryTab.PHOTOS -> rawItems.filter { !it.isVideo }
            GPhotosGalleryTab.VIDEOS -> rawItems.filter { it.isVideo }
            else -> rawItems
        }

    val isAlbumDrilldown: Boolean get() = activeAlbum != null
    val isDrilldown: Boolean get() = activeAlbum != null
    val selectionMode: Boolean get() = selection.isNotEmpty()
    val inTrash: Boolean
        get() = explore == GPhotosExploreSection.TRASH &&
            activeAlbum == null &&
            submittedQuery == null
}

class LumenGalleryViewModel(application: Application) : AndroidViewModel(application) {
    private val engine = LumenEngine.get(application)
    private val accountRepo = engine.accountRepository
    val webClient: GooglePhotosWebClient = engine.photosWebClient
    private val photosClient = GooglePhotosClient()
    private val authClient = GoogleAuthClient()
    private val galleryPrefs: SharedPreferences =
        application.getSharedPreferences("lumen_gphotos_gallery_prefs", Context.MODE_PRIVATE)

    val accounts: StateFlow<List<GoogleAccount>> = accountRepo.accounts
    val selectedAccount: StateFlow<GoogleAccount?> = accountRepo.selectedAccount
        .stateIn(viewModelScope, SharingStarted.Eagerly, accountRepo.selectedAccount.value)

    private val _uiState = MutableStateFlow(
        GPhotosGalleryUiState(
            preferredVideoQuality = GPhotosVideoQuality.fromLabel(
                galleryPrefs.getString("preferred_video_quality", null)
            )
        )
    )
    val uiState: StateFlow<GPhotosGalleryUiState> = _uiState.asStateFlow()

    val authenticatedImageLoader: ImageLoader = ImageLoader.Builder(application)
        .memoryCache {
            MemoryCache.Builder()
                .maxSizePercent(application, 0.10)
                .build()
        }
        .diskCache {
            DiskCache.Builder()
                .directory(File(application.cacheDir, "lumen_gphotos_image_cache").toOkioPath())
                .maxSizeBytes(32L * 1024L * 1024L)
                .build()
        }
        .crossfade(true)
        .components {
            add(AuthenticatedPhotosFetcher.Factory(webClient) { selectedAccount.value?.email })
        }
        .build()

    private val videoProxyUrlCache = ConcurrentHashMap<String, String>()
    private val unregisterCacheHook = engine.registerCacheClearHook { clearLocalCaches() }
    private var rangeBase: Set<String>? = null

    override fun onCleared() {
        unregisterCacheHook()
        super.onCleared()
    }

    fun setPreferredVideoQuality(qualityLabel: String) {
        val chosen = GPhotosVideoQuality.fromLabel(qualityLabel)
        galleryPrefs.edit().putString("preferred_video_quality", chosen.label).apply()
        _uiState.update { it.copy(preferredVideoQuality = chosen) }
    }

    fun fastVideoUrlsFor(item: GooglePhotosWebItem): List<String> =
        webClient.buildFastVideoStreamUrls(item, _uiState.value.preferredVideoQuality)

    suspend fun resolveFallbackVideoUrls(item: GooglePhotosWebItem): List<String> {
        val account = selectedAccount.value ?: accountRepo.accounts.value.firstOrNull()
            ?: return emptyList()
        return runCatching {
            webClient.resolveFallbackVideoUrls(
                account = account,
                item = item,
                quality = _uiState.value.preferredVideoQuality
            )
        }.getOrDefault(emptyList())
    }

    suspend fun resolveVideoPlayableUrl(
        item: GooglePhotosWebItem,
        forceRefresh: Boolean = false
    ): String? {
        val account = selectedAccount.value ?: accountRepo.accounts.value.firstOrNull()
            ?: return item.streamVideoFallbackUrl().takeIf { it.isNotBlank() }
        val cacheKey = "${account.email.lowercase()}:${item.mediaKey}"
        if (forceRefresh) {
            videoProxyUrlCache.remove(cacheKey)
        } else {
            videoProxyUrlCache[cacheKey]?.let { return it }
        }
        return runCatching {
            val direct = webClient.resolveDirectVideoUrl(account, item, forceRefresh = forceRefresh)
            val resolved = direct ?: webClient.prepareLocalVideoStreamUrl(account, item)
            videoProxyUrlCache[cacheKey] = resolved
            resolved
        }.getOrElse {
            LumenLogger.w("LumenGalleryVM") { "Video stream resolution failed: ${it.message}" }
            runCatching { webClient.prepareLocalVideoStreamUrl(account, item) }.getOrNull()
                ?: item.streamVideoFallbackUrl().takeIf { u -> u.isNotBlank() }
        }
    }

    fun clearLocalCaches() {
        runCatching { authenticatedImageLoader.memoryCache?.clear() }
        runCatching { authenticatedImageLoader.diskCache?.clear() }
        videoProxyUrlCache.clear()
    }

    private var loadJob: Job? = null
    private var lastLoadedKey: String? = null

    init {
        viewModelScope.launch {
            accountRepo.selectedAccount
                .distinctUntilChangedBy { it?.email }
                .collectLatest { acc ->
                    if (acc == null) {
                        _uiState.update {
                            GPhotosGalleryUiState(
                                loading = false,
                                needsWebAuthEmail = null,
                                error = null
                            )
                        }
                        lastLoadedKey = null
                    } else if (lastLoadedKey != acc.email) {
                        lastLoadedKey = acc.email
                        _uiState.update {
                            it.copy(
                                activeAlbum = null,
                                rawItems = emptyList(),
                                albums = emptyList(),
                                nextPageId = null,
                                albumsNextPageId = null,
                                selection = emptySet(),
                                viewerIndex = null,
                                itemDetails = null,
                                quota = null
                            )
                        }
                        viewModelScope.launch {
                            webClient.warmupConnection(acc)
                        }
                        reload(forceRefresh = false)
                    }
                }
        }
    }

    fun selectAccount(email: String) {
        accountRepo.selectAccount(email)
    }

    fun setTab(tab: GPhotosGalleryTab) {
        if (_uiState.value.tab == tab && _uiState.value.activeAlbum == null) return
        _uiState.update {
            it.copy(
                tab = tab,
                activeAlbum = null,
                selection = emptySet()
            )
        }
        when (tab) {
            GPhotosGalleryTab.ALBUMS -> if (_uiState.value.albums.isEmpty()) loadAlbums(refresh = false)
            else -> if (_uiState.value.rawItems.isEmpty()) reload(forceRefresh = false)
        }
    }

    fun selectExplore(section: GPhotosExploreSection) {
        _uiState.update {
            it.copy(
                explore = section,
                submittedQuery = section.searchQuery,
                searchQuery = section.searchQuery.orEmpty(),
                searchOpen = if (section.searchQuery != null) it.searchOpen else false,
                activeAlbum = null,
                tab = if (it.tab == GPhotosGalleryTab.ALBUMS) GPhotosGalleryTab.ALL else it.tab,
                rawItems = emptyList(),
                nextPageId = null,
                selection = emptySet(),
                error = null
            )
        }
        reload(forceRefresh = false)
    }

    fun toggleSearchBar(open: Boolean) {
        _uiState.update {
            it.copy(
                searchOpen = open,
                searchQuery = if (!open) "" else it.searchQuery
            )
        }
        if (!open && _uiState.value.submittedQuery != null) {
            _uiState.update {
                it.copy(
                    submittedQuery = null,
                    explore = GPhotosExploreSection.LIBRARY,
                    rawItems = emptyList(),
                    nextPageId = null
                )
            }
            reload(forceRefresh = false)
        }
    }

    fun updateSearchInput(value: String) {
        _uiState.update { it.copy(searchQuery = value) }
    }

    fun submitSearch(queryOverride: String? = null) {
        val q = (queryOverride ?: _uiState.value.searchQuery).trim()
        if (q.isBlank()) {
            selectExplore(GPhotosExploreSection.LIBRARY)
            return
        }
        _uiState.update {
            it.copy(
                searchQuery = q,
                submittedQuery = q,
                tab = if (it.tab == GPhotosGalleryTab.ALBUMS) GPhotosGalleryTab.ALL else it.tab,
                activeAlbum = null,
                rawItems = emptyList(),
                nextPageId = null,
                selection = emptySet(),
                error = null
            )
        }
        reload(forceRefresh = true)
    }

    fun openAlbum(album: GooglePhotosWebAlbum) {
        _uiState.update {
            it.copy(
                activeAlbum = album,
                tab = GPhotosGalleryTab.ALL,
                rawItems = emptyList(),
                nextPageId = null,
                selection = emptySet(),
                error = null
            )
        }
        reload(forceRefresh = true)
    }

    fun closeAlbum() {
        if (_uiState.value.activeAlbum == null) return
        _uiState.update {
            it.copy(
                activeAlbum = null,
                tab = GPhotosGalleryTab.ALBUMS,
                rawItems = emptyList(),
                nextPageId = null,
                selection = emptySet()
            )
        }
        if (_uiState.value.albums.isEmpty()) {
            loadAlbums(refresh = false)
        }
    }

    fun zoomIn() {
        _uiState.update { it.copy(gridColumns = (it.gridColumns - 1).coerceAtLeast(2)) }
    }

    fun zoomOut() {
        _uiState.update { it.copy(gridColumns = (it.gridColumns + 1).coerceAtMost(5)) }
    }

    fun setGridColumns(cols: Int) {
        _uiState.update { it.copy(gridColumns = cols.coerceIn(2, 5)) }
    }

    fun loadAlbumDestinations() {
        val account = selectedAccount.value ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(albumPickerLoading = true, albumPickerError = null) }
            try {
                val albums = mutableListOf<GooglePhotosWebAlbum>()
                var pageId: String? = null
                val seenPages = mutableSetOf<String>()
                while (true) {
                    val page = webClient.getAlbums(account, pageId)
                    albums += page.albums
                    val nextPageId = page.nextPageId ?: break
                    if (!seenPages.add(nextPageId)) break
                    pageId = nextPageId
                }
                if (selectedAccount.value?.email.equals(account.email, ignoreCase = true)) {
                    _uiState.update {
                        it.copy(
                            albums = albums.distinctBy { album -> album.mediaKey },
                            albumPickerLoading = false,
                            albumPickerError = null
                        )
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                LumenLogger.w("GPhotosGallery") { "Album destination load failed: ${error.message}" }
                _uiState.update {
                    it.copy(
                        albumPickerLoading = false,
                        albumPickerError = error.message ?: "Unable to load Google Photos albums."
                    )
                }
            }
        }
    }

    fun addSelectionToAlbum(album: GooglePhotosWebAlbum) {
        val account = selectedAccount.value ?: return
        val selectedItems = _uiState.value.rawItems.filter { it.mediaKey in _uiState.value.selection }
        if (selectedItems.isEmpty()) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    busyActionMessage = "Adding photos to ${album.title}…",
                    albumActionError = null
                )
            }
            try {
                val token = authClient.getBearerToken(account)
                selectedItems.map { it.mediaKey }.distinct().chunked(50).forEach { batch ->
                    photosClient.addMediaToAlbum(token, album.mediaKey, batch)
                }
                _uiState.update {
                    it.copy(
                        selection = emptySet(),
                        busyActionMessage = null,
                        albums = it.albums.map { current ->
                            if (current.mediaKey == album.mediaKey) {
                                current.copy(itemCount = current.itemCount + selectedItems.size)
                            } else current
                        }
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                LumenLogger.w("GPhotosGallery") { "Adding photos to album failed: ${error.message}" }
                _uiState.update {
                    it.copy(
                        busyActionMessage = null,
                        albumActionError = error.message ?: "Unable to add photos to this album."
                    )
                }
            }
        }
    }

    fun createAlbumWithSelection(title: String) {
        val cleanTitle = title.trim()
        val account = selectedAccount.value ?: return
        val selectedItems = _uiState.value.rawItems.filter { it.mediaKey in _uiState.value.selection }
        if (cleanTitle.isBlank() || selectedItems.isEmpty()) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    busyActionMessage = "Creating album…",
                    albumActionError = null
                )
            }
            try {
                val token = authClient.getBearerToken(account)
                val selectedMediaKeys = selectedItems.map { it.mediaKey }.distinct()
                val albumKey = photosClient.createAlbum(
                    bearerToken = token,
                    albumName = cleanTitle,
                    initialMediaKey = selectedMediaKeys.first()
                )
                selectedMediaKeys.drop(1).chunked(50).forEach { batch ->
                    photosClient.addMediaToAlbum(token, albumKey, batch)
                }
                val createdAlbum = GooglePhotosWebAlbum(
                    mediaKey = albumKey,
                    title = cleanTitle,
                    thumbUrl = selectedItems.first().thumbUrl,
                    itemCount = selectedMediaKeys.size,
                    isShared = false
                )
                _uiState.update {
                    it.copy(
                        albums = listOf(createdAlbum) + it.albums.filterNot { current ->
                            current.mediaKey == albumKey
                        },
                        selection = emptySet(),
                        busyActionMessage = null
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                LumenLogger.w("GPhotosGallery") { "Creating album failed: ${error.message}" }
                _uiState.update {
                    it.copy(
                        busyActionMessage = null,
                        albumActionError = error.message ?: "Unable to create the album."
                    )
                }
            }
        }
    }

    fun dismissAlbumActionError() {
        _uiState.update { it.copy(albumActionError = null) }
    }

    fun onWebCookiesCaptured(email: String, cookiesByUrl: Map<String, String>) {
        webClient.importWebViewCookies(email, cookiesByUrl)
        _uiState.update { it.copy(needsWebAuthEmail = null, error = null) }
        reload(forceRefresh = true)
    }

    fun reconnectWebSession() {
        val account = selectedAccount.value ?: return
        webClient.invalidateSession(account.email, clearCookiesToo = true)
        _uiState.update { it.copy(needsWebAuthEmail = account.email, error = null) }
    }

    fun dismissWebAuthPrompt() {
        _uiState.update { it.copy(needsWebAuthEmail = null) }
    }

    fun reload(forceRefresh: Boolean = true) {
        val state = _uiState.value
        if (state.tab == GPhotosGalleryTab.ALBUMS && state.activeAlbum == null) {
            loadAlbums(refresh = forceRefresh)
            return
        }
        val account = selectedAccount.value ?: return
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    loading = it.rawItems.isEmpty() || !forceRefresh,
                    refreshing = forceRefresh && it.rawItems.isNotEmpty(),
                    error = null,
                    needsWebAuthEmail = null
                )
            }
            runCatching {
                fetchPage(account, state, pageId = null)
            }.onSuccess { page ->
                _uiState.update { cur ->
                    cur.copy(
                        rawItems = page.items,
                        nextPageId = page.nextPageId,
                        loading = false,
                        refreshing = false,
                        error = null,
                        needsWebAuthEmail = null
                    )
                }
            }.onFailure { err ->
                LumenLogger.w("GPhotosGallery") { "Load failed: ${err.message}" }
                handleLoadError(account.email, err, isMore = false)
            }
        }
    }

    fun loadMore() {
        val state = _uiState.value
        val account = selectedAccount.value ?: return
        if (state.tab == GPhotosGalleryTab.ALBUMS && state.activeAlbum == null) {
            val nextAlbumPage = state.albumsNextPageId ?: return
            if (state.loadingMore) return
            viewModelScope.launch {
                _uiState.update { it.copy(loadingMore = true) }
                runCatching { webClient.getAlbums(account, nextAlbumPage) }
                    .onSuccess { page ->
                        _uiState.update {
                            val existing = it.albums.mapTo(HashSet()) { a -> a.mediaKey }
                            it.copy(
                                albums = it.albums + page.albums.filter { a -> a.mediaKey !in existing },
                                albumsNextPageId = page.nextPageId,
                                loadingMore = false
                            )
                        }
                    }
                    .onFailure { _uiState.update { it.copy(loadingMore = false) } }
            }
            return
        }
        val next = state.nextPageId ?: return
        if (state.loading || state.loadingMore) return
        viewModelScope.launch {
            _uiState.update { it.copy(loadingMore = true) }
            runCatching { fetchPage(account, state, pageId = next) }
                .onSuccess { page ->
                    _uiState.update { cur ->
                        val existing = cur.rawItems.mapTo(HashSet()) { it.mediaKey }
                        cur.copy(
                            rawItems = cur.rawItems + page.items.filter { it.mediaKey !in existing },
                            nextPageId = page.nextPageId,
                            loadingMore = false
                        )
                    }
                }
                .onFailure { err ->
                    LumenLogger.w("GPhotosGallery") { "LoadMore failed: ${err.message}" }
                    _uiState.update { it.copy(loadingMore = false) }
                }
        }
    }

    private fun loadAlbums(refresh: Boolean) {
        val account = selectedAccount.value ?: return
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    loading = it.albums.isEmpty() || !refresh,
                    refreshing = refresh && it.albums.isNotEmpty(),
                    error = null,
                    needsWebAuthEmail = null
                )
            }
            runCatching { webClient.getAlbums(account, pageId = null) }
                .onSuccess { page ->
                    _uiState.update {
                        it.copy(
                            albums = page.albums,
                            albumsNextPageId = page.nextPageId,
                            loading = false,
                            refreshing = false,
                            error = null,
                            needsWebAuthEmail = null
                        )
                    }
                }
                .onFailure { err ->
                    handleLoadError(account.email, err, isMore = false)
                }
        }
    }

    private suspend fun fetchPage(
        account: GoogleAccount,
        state: GPhotosGalleryUiState,
        pageId: String?
    ) = when {
        state.activeAlbum != null -> webClient.getAlbumItems(
            account = account,
            albumMediaKey = state.activeAlbum.mediaKey,
            pageId = pageId,
            authKey = state.activeAlbum.authKey
        )
        !state.submittedQuery.isNullOrBlank() -> webClient.searchMedia(account, state.submittedQuery, pageId)
        state.explore == GPhotosExploreSection.FAVORITES -> webClient.getFavorites(account, pageId)
        state.explore == GPhotosExploreSection.RECENT -> webClient.getRecentlyAdded(account, pageId)
        state.explore == GPhotosExploreSection.ARCHIVE ->
            webClient.getLibraryTimeline(account, pageId, source = WebLibrarySource.ARCHIVE)
        state.explore == GPhotosExploreSection.TRASH -> webClient.getTrash(account, pageId)
        state.explore.searchQuery != null ->
            webClient.searchMedia(account, state.explore.searchQuery, pageId)
        else -> webClient.getLibraryTimeline(account, pageId)
    }

    private fun handleLoadError(accountEmail: String, error: Throwable, isMore: Boolean) {
        val authError = generateSequence(error) { it.cause }
            .filterIsInstance<WebSessionAuthRequiredException>()
            .firstOrNull()
        val message = if (authError != null) null else {
            val detail = error.message ?: "Unable to load Google Photos."
            if (isMore) "Unable to load more photos: $detail" else detail
        }
        _uiState.update {
            it.copy(
                loading = false,
                refreshing = false,
                loadingMore = false,
                error = message,
                needsWebAuthEmail = authError?.email ?: if (authError == null) null else accountEmail
            )
        }
        if (authError == null) {
            LumenLogger.w("GPhotosGallery") { "Google Photos request failed: ${error.message}" }
        }
    }

    fun clearSelection() {
        rangeBase = null
        _uiState.update { it.copy(selection = emptySet()) }
    }

    fun selectAllVisible() {
        _uiState.update { state ->
            state.copy(selection = state.selection + state.visibleItems.map { it.mediaKey })
        }
    }

    fun toggleSelection(mediaKey: String) {
        _uiState.update { state ->
            val selection = state.selection.toMutableSet()
            if (!selection.add(mediaKey)) selection.remove(mediaKey)
            state.copy(selection = selection)
        }
    }

    fun startRangeSelection() {
        rangeBase = _uiState.value.selection.toSet()
    }

    fun extendRangeSelection(mediaKeys: List<String>) {
        val base = rangeBase ?: _uiState.value.selection.toSet().also { rangeBase = it }
        _uiState.update { it.copy(selection = base + mediaKeys) }
    }

    fun endRangeSelection() {
        rangeBase = null
    }

    fun openViewer(index: Int) {
        val count = _uiState.value.visibleItems.size
        if (index !in 0 until count) return
        _uiState.update { it.copy(viewerIndex = index, itemDetails = null, loadingDetails = false) }
    }

    fun setViewerIndex(index: Int) {
        val count = _uiState.value.visibleItems.size
        if (count == 0) return
        _uiState.update { it.copy(viewerIndex = index.coerceIn(0, count - 1), itemDetails = null) }
    }

    fun closeViewer() {
        _uiState.update { it.copy(viewerIndex = null, itemDetails = null, loadingDetails = false) }
    }

    fun openQuotaDialog() {
        _uiState.update { it.copy(showQuotaDialog = true) }
        val account = selectedAccount.value ?: return
        viewModelScope.launch {
            try {
                val quota = webClient.getStorageQuota(account)
                _uiState.update { it.copy(quota = quota) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                handleLoadError(account.email, error, isMore = false)
            }
        }
    }

    fun closeQuotaDialog() {
        _uiState.update { it.copy(showQuotaDialog = false) }
    }

    fun loadDetailsFor(item: GooglePhotosWebItem) {
        val account = selectedAccount.value ?: return
        _uiState.update { it.copy(itemDetails = null, loadingDetails = true) }
        viewModelScope.launch {
            try {
                val state = _uiState.value
                val details = webClient.getItemDetails(
                    account = account,
                    mediaKey = item.mediaKey,
                    albumMediaKey = state.activeAlbum?.mediaKey,
                    authKey = state.activeAlbum?.authKey
                )
                _uiState.update { it.copy(itemDetails = details, loadingDetails = false) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.update { it.copy(loadingDetails = false) }
                handleLoadError(account.email, error, isMore = false)
            }
        }
    }

    fun clearDetails() {
        _uiState.update { it.copy(itemDetails = null, loadingDetails = false) }
    }

    fun toggleFavorite(items: List<GooglePhotosWebItem>) {
        val favorite = items.any { !it.isFavorite }
        performMediaAction(
            items = items,
            message = "Updating favorites…",
            action = { account, keys -> webClient.setFavorite(account, keys, favorite) },
            onSuccess = { state ->
                val mediaKeys = items.mapTo(HashSet()) { it.mediaKey }
                state.copy(
                    rawItems = state.rawItems.map {
                        if (it.mediaKey in mediaKeys) it.copy(isFavorite = favorite) else it
                    },
                    busyActionMessage = null
                )
            }
        )
    }

    fun toggleArchive(items: List<GooglePhotosWebItem>, archived: Boolean) {
        performMediaAction(
            items = items,
            message = if (archived) "Archiving photos…" else "Unarchiving photos…",
            action = { account, keys -> webClient.setArchive(account, keys, archived) },
            onSuccess = { state ->
                val mediaKeys = items.mapTo(HashSet()) { it.mediaKey }
                state.copy(
                    rawItems = state.rawItems.map {
                        if (it.mediaKey in mediaKeys) it.copy(isArchived = archived) else it
                    },
                    busyActionMessage = null
                )
            }
        )
    }

    fun moveToTrash(items: List<GooglePhotosWebItem>) {
        performMediaAction(
            items = items,
            message = "Moving to trash…",
            action = { account, keys -> webClient.moveToTrash(account, keys) },
            onSuccess = { removeItems(it, items) }
        )
    }

    fun restoreFromTrash(items: List<GooglePhotosWebItem>) {
        performMediaAction(
            items = items,
            message = "Restoring from trash…",
            action = { account, keys -> webClient.restoreFromTrash(account, keys) },
            onSuccess = { removeItems(it, items) }
        )
    }

    fun permanentlyDeleteFromTrash(items: List<GooglePhotosWebItem>) {
        performMediaAction(
            items = items,
            message = "Deleting permanently…",
            action = { account, keys -> webClient.permanentlyDeleteFromTrash(account, keys) },
            onSuccess = { removeItems(it, items) }
        )
    }

    private fun removeItems(
        state: GPhotosGalleryUiState,
        items: List<GooglePhotosWebItem>
    ): GPhotosGalleryUiState {
        val keys = items.mapTo(HashSet()) { it.mediaKey }
        return state.copy(
            rawItems = state.rawItems.filterNot { it.mediaKey in keys },
            selection = state.selection - keys,
            viewerIndex = null,
            itemDetails = null,
            loadingDetails = false,
            busyActionMessage = null
        )
    }

    private fun performMediaAction(
        items: List<GooglePhotosWebItem>,
        message: String,
        action: suspend (GoogleAccount, List<String>) -> Unit,
        onSuccess: (GPhotosGalleryUiState) -> GPhotosGalleryUiState
    ) {
        val account = selectedAccount.value ?: return
        val dedupKeys = items.map { it.dedupKey }.filter { it.isNotBlank() }.distinct()
        if (dedupKeys.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(busyActionMessage = message, error = null) }
            try {
                action(account, dedupKeys)
                _uiState.update { current -> onSuccess(current) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.update { it.copy(busyActionMessage = null) }
                handleLoadError(account.email, error, isMore = false)
            }
        }
    }

    fun downloadOrShareItem(item: GooglePhotosWebItem, shareAfter: Boolean) {
        val account = selectedAccount.value ?: return
        val context = getApplication<Application>()
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    busyActionMessage = if (shareAfter) "Preparing to share…" else "Saving to device…",
                    error = null
                )
            }
            var tempFile: File? = null
            try {
                val state = _uiState.value
                val details = webClient.getItemDetails(
                    account = account,
                    mediaKey = item.mediaKey,
                    albumMediaKey = state.activeAlbum?.mediaKey,
                    authKey = state.activeAlbum?.authKey
                )
                val downloadUrl = details?.downloadOriginalUrl
                    ?: details?.downloadUrl
                    ?: item.previewImageUrl()
                if (downloadUrl.isBlank()) throw IOException("Google Photos did not provide a download URL.")
                val directory = File(context.cacheDir, "gphotos_share")
                if (!directory.exists() && !directory.mkdirs()) {
                    throw IOException("Could not create a temporary download folder.")
                }
                val fileName = (details?.fileName ?: "google_photos_${item.mediaKey}")
                    .substringAfterLast('/')
                    .replace(Regex("[^A-Za-z0-9._-]"), "_")
                    .ifBlank { "google_photos_${item.mediaKey}" }
                val file = File(directory, fileName)
                tempFile = file
                val mimeType = webClient.openAuthenticatedStream(account, downloadUrl) { input, mime, _ ->
                    FileOutputStream(file).use { output -> input.copyTo(output) }
                    mime?.substringBefore(';')?.takeIf { it.contains('/') }
                        ?: if (item.isVideo) "video/mp4" else "image/jpeg"
                }
                if (shareAfter) {
                    val contentUri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        file
                    )
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = mimeType
                        putExtra(Intent.EXTRA_STREAM, contentUri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(
                        Intent.createChooser(intent, "Share with")
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                } else {
                    saveDownloadedFile(context, file, fileName, mimeType)
                    Toast.makeText(context, "Saved to Pictures/The Cloud", Toast.LENGTH_SHORT).show()
                }
                _uiState.update { it.copy(busyActionMessage = null) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                tempFile?.delete()
                _uiState.update { it.copy(busyActionMessage = null) }
                handleLoadError(account.email, error, isMore = false)
            }
        }
    }

    private suspend fun saveDownloadedFile(
        context: Context,
        file: File,
        fileName: String,
        mimeType: String
    ) = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val collection = if (mimeType.startsWith("video/")) {
                MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            } else {
                MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            }
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/The Cloud")
            }
            val uri = context.contentResolver.insert(collection, values)
                ?: throw IOException("Could not create a media entry.")
            context.contentResolver.openOutputStream(uri)?.use { output ->
                file.inputStream().use { input -> input.copyTo(output) }
            } ?: throw IOException("Could not open the media entry for writing.")
        } else {
            val directory = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                "The Cloud"
            )
            if (!directory.exists() && !directory.mkdirs()) {
                throw IOException("Could not create the Pictures/The Cloud folder.")
            }
            val destination = File(directory, fileName)
            file.copyTo(destination, overwrite = true)
            MediaScannerConnection.scanFile(
                context,
                arrayOf(destination.absolutePath),
                arrayOf(mimeType),
                null
            )
        }
    }
}

private class AuthenticatedPhotosFetcher(
    private val url: String,
    private val options: Options,
    private val webClient: GooglePhotosWebClient,
    private val accountEmail: String
) : Fetcher {
    override suspend fun fetch(): FetchResult = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(url)
            .header(
                "User-Agent",
                "Mozilla/5.0 (Linux; Android) AppleWebKit/537.36 Chrome/131.0 Mobile Safari/537.36"
            )
            .build()
        webClient.httpClientFor(accountEmail).newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("Image request failed: HTTP ${response.code}")
            val body = response.body ?: throw IOException("Image response was empty.")
            val mimeType = body.contentType()?.toString()
            val bytes = body.bytes()
            SourceFetchResult(
                source = ImageSource(
                    source = Buffer().apply { write(bytes) },
                    fileSystem = options.fileSystem
                ),
                mimeType = mimeType,
                dataSource = DataSource.NETWORK
            )
        }
    }

    class Factory(
        private val webClient: GooglePhotosWebClient,
        private val accountEmail: () -> String?
    ) : Fetcher.Factory<String> {
        override fun create(data: String, options: Options, imageLoader: ImageLoader): Fetcher? {
            val email = accountEmail()?.takeIf { it.isNotBlank() } ?: return null
            return AuthenticatedPhotosFetcher(data, options, webClient, email)
        }
    }
}