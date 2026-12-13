package com.reiux.lumen.ui

import android.app.Application
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import coil3.ImageLoader
import coil3.decode.DataSource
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
import com.reiux.lumen.data.network.GooglePhotosItemDetails
import com.reiux.lumen.data.network.GooglePhotosMemory
import com.reiux.lumen.data.network.GooglePhotosPersonCluster
import com.reiux.lumen.data.network.GooglePhotosQuota
import com.reiux.lumen.data.network.GooglePhotosWebActionBridge
import com.reiux.lumen.data.network.GooglePhotosWebAlbum
import com.reiux.lumen.data.network.GooglePhotosWebClient
import com.reiux.lumen.data.network.GooglePhotosWebItem
import com.reiux.lumen.data.network.WebLibrarySource
import com.reiux.lumen.data.network.WebSessionAuthRequiredException
import com.reiux.lumen.util.LumenLogger
import kotlinx.coroutines.Dispatchers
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
import java.util.concurrent.ConcurrentHashMap

enum class GPhotosGalleryTab(val label: String) {
    ALL("All"),
    PHOTOS("Photos"),
    VIDEOS("Videos"),
    PEOPLE("People"),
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

data class GPhotosHighlight(
    val id: String,
    val title: String,
    val subtitle: String,
    val badge: String,
    val coverUrl: String = "",
    val href: String = "",
    val items: List<GooglePhotosWebItem> = emptyList()
) {
    val coverItem: GooglePhotosWebItem? get() = items.firstOrNull()
    val resolvedCoverUrl: String
        get() = coverUrl.ifBlank { coverItem?.gridThumbUrl(480).orEmpty() }
}

data class GPhotosGalleryUiState(
    val tab: GPhotosGalleryTab = GPhotosGalleryTab.ALL,
    val explore: GPhotosExploreSection = GPhotosExploreSection.LIBRARY,
    val searchQuery: String = "",
    val submittedQuery: String? = null,
    val searchOpen: Boolean = false,
    val activeAlbum: GooglePhotosWebAlbum? = null,
    val activePerson: GooglePhotosPersonCluster? = null,
    val rawItems: List<GooglePhotosWebItem> = emptyList(),
    val albums: List<GooglePhotosWebAlbum> = emptyList(),
    val people: List<GooglePhotosPersonCluster> = emptyList(),
    val showHiddenPeopleSheet: Boolean = false,
    val highlights: List<GPhotosHighlight> = emptyList(),
    val activeHighlight: GPhotosHighlight? = null,
    val loadingMemoryItems: Boolean = false,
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
    val preferredVideoQuality: GPhotosVideoQuality = GPhotosVideoQuality.AUTO
) {
    val visibleItems: List<GooglePhotosWebItem>
        get() = when (tab) {
            GPhotosGalleryTab.PHOTOS -> rawItems.filter { !it.isVideo }
            GPhotosGalleryTab.VIDEOS -> rawItems.filter { it.isVideo }
            else -> rawItems
        }

    val isAlbumDrilldown: Boolean get() = activeAlbum != null
    val isPersonDrilldown: Boolean get() = activePerson != null
    val isDrilldown: Boolean get() = activeAlbum != null || activePerson != null
    val selectionMode: Boolean get() = selection.isNotEmpty()
    val inTrash: Boolean
        get() = explore == GPhotosExploreSection.TRASH &&
            activeAlbum == null &&
            activePerson == null &&
            submittedQuery == null
    val showHighlightsStrip: Boolean
        get() = explore == GPhotosExploreSection.LIBRARY &&
            submittedQuery == null &&
            activeAlbum == null &&
            activePerson == null &&
            (tab == GPhotosGalleryTab.ALL || tab == GPhotosGalleryTab.PHOTOS) &&
            highlights.isNotEmpty()
}

class LumenGalleryViewModel(application: Application) : AndroidViewModel(application) {
    private val engine = LumenEngine.get(application)
    private val accountRepo = engine.accountRepository
    val webClient: GooglePhotosWebClient = engine.photosWebClient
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
                .maxSizePercent(application, 0.14)
                .build()
        }
        .diskCache {
            DiskCache.Builder()
                .directory(File(application.cacheDir, "lumen_gphotos_image_cache").toOkioPath())
                .maxSizeBytes(64L * 1024L * 1024L)
                .build()
        }
        .crossfade(true)
        .components {
            add(AuthenticatedPhotosFetcher.Factory(webClient) { selectedAccount.value?.email })
        }
        .build()

    private val videoProxyUrlCache = ConcurrentHashMap<String, String>()
    private val memoryItemsCache = ConcurrentHashMap<String, List<GooglePhotosWebItem>>()
    private val actionBridge = GooglePhotosWebActionBridge(application, webClient)
    private val unregisterCacheHook = engine.registerCacheClearHook { clearLocalCaches() }
    private var rangeBase: Set<String>? = null
    private var memoriesJob: Job? = null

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
        memoryItemsCache.clear()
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
                        memoryItemsCache.clear()
                        _uiState.update {
                            it.copy(
                                activeAlbum = null,
                                activePerson = null,
                                rawItems = emptyList(),
                                albums = emptyList(),
                                people = emptyList(),
                                highlights = emptyList(),
                                activeHighlight = null,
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
        if (_uiState.value.tab == tab && _uiState.value.activeAlbum == null && _uiState.value.activePerson == null) return
        _uiState.update {
            it.copy(
                tab = tab,
                activeAlbum = null,
                activePerson = null,
                selection = emptySet()
            )
        }
        when (tab) {
            GPhotosGalleryTab.ALBUMS -> if (_uiState.value.albums.isEmpty()) loadAlbums(refresh = false)
            GPhotosGalleryTab.PEOPLE -> if (_uiState.value.people.isEmpty()) loadPeople(refresh = false)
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
                activePerson = null,
                tab = if (it.tab == GPhotosGalleryTab.ALBUMS || it.tab == GPhotosGalleryTab.PEOPLE) GPhotosGalleryTab.ALL else it.tab,
                rawItems = emptyList(),
                nextPageId = null,
                selection = emptySet(),
                error = null
            )
        }
        reload(forceRefresh = false)
    }

    fun openPerson(person: GooglePhotosPersonCluster) {
        _uiState.update {
            it.copy(
                activePerson = person,
                activeAlbum = null,
                tab = GPhotosGalleryTab.ALL,
                rawItems = emptyList(),
                nextPageId = null,
                selection = emptySet(),
                error = null
            )
        }
        reload(forceRefresh = true)
    }

    fun closePerson() {
        if (_uiState.value.activePerson == null) return
        _uiState.update {
            it.copy(
                activePerson = null,
                tab = GPhotosGalleryTab.PEOPLE,
                rawItems = emptyList(),
                nextPageId = null,
                selection = emptySet()
            )
        }
        if (_uiState.value.people.isEmpty()) {
            loadPeople(refresh = false)
        }
    }

    fun setShowHiddenPeopleSheet(visible: Boolean) {
        _uiState.update { it.copy(showHiddenPeopleSheet = visible) }
    }

    fun loadPeople(refresh: Boolean) {
        val account = selectedAccount.value ?: return
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    loading = it.people.isEmpty() || !refresh,
                    refreshing = refresh && it.people.isNotEmpty(),
                    error = null,
                    needsWebAuthEmail = null
                )
            }
            runCatching { webClient.getPeopleClusters(account) }
                .onSuccess { clusters ->
                    _uiState.update { cur ->
                        val updatedActive = cur.activePerson?.let { active ->
                            clusters.firstOrNull { it.clusterMediaKey == active.clusterMediaKey } ?: active
                        }
                        cur.copy(
                            people = clusters,
                            activePerson = updatedActive,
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

    fun renamePerson(person: GooglePhotosPersonCluster, newName: String) {
        val account = selectedAccount.value ?: return
        val trimmed = newName.trim()
        if (trimmed.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(busyActionMessage = "Saving name...") }
            val ok = runCatching { actionBridge.renameOrAddPersonName(account, person, trimmed) }
                .getOrDefault(false)
            if (ok) {
                _uiState.update { cur ->
                    val nextPeople = cur.people.map {
                        if (it.clusterMediaKey == person.clusterMediaKey) it.copy(name = trimmed) else it
                    }
                    val nextActive = if (cur.activePerson?.clusterMediaKey == person.clusterMediaKey) {
                        cur.activePerson.copy(name = trimmed)
                    } else cur.activePerson
                    cur.copy(people = nextPeople, activePerson = nextActive, busyActionMessage = null)
                }
                loadPeople(refresh = true)
                showToast("Saved name \"$trimmed\"")
            } else {
                _uiState.update { it.copy(busyActionMessage = null) }
                showToast("Could not update name — check Google Photos connection")
            }
        }
    }

    fun removePersonName(person: GooglePhotosPersonCluster) {
        val account = selectedAccount.value ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(busyActionMessage = "Removing name label...") }
            val ok = runCatching { actionBridge.removePersonName(account, person) }.getOrDefault(false)
            if (ok) {
                _uiState.update { cur ->
                    val nextPeople = cur.people.map {
                        if (it.clusterMediaKey == person.clusterMediaKey) it.copy(name = null) else it
                    }
                    val nextActive = if (cur.activePerson?.clusterMediaKey == person.clusterMediaKey) {
                        cur.activePerson.copy(name = null)
                    } else cur.activePerson
                    cur.copy(people = nextPeople, activePerson = nextActive, busyActionMessage = null)
                }
                loadPeople(refresh = true)
                showToast("Name label removed")
            } else {
                _uiState.update { it.copy(busyActionMessage = null) }
                showToast("Could not remove name label")
            }
        }
    }

    fun hidePersonFromMemories(person: GooglePhotosPersonCluster) {
        val account = selectedAccount.value ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(busyActionMessage = "Updating visibility...") }
            val ok = runCatching { actionBridge.hidePersonInMemories(account, person) }.getOrDefault(false)
            if (ok) {
                _uiState.update { cur ->
                    val nextPeople = cur.people.map {
                        if (it.clusterMediaKey == person.clusterMediaKey) it.copy(isHidden = !it.isHidden) else it
                    }
                    cur.copy(people = nextPeople, busyActionMessage = null)
                }
                loadPeople(refresh = true)
                refreshLiveMemories(account, forceRefresh = true)
                showToast("Updated visibility for ${person.name ?: "person"}")
            } else {
                _uiState.update { it.copy(busyActionMessage = null) }
                showToast("Could not update visibility")
            }
        }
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
        if (state.tab == GPhotosGalleryTab.PEOPLE && state.activePerson == null) {
            loadPeople(refresh = forceRefresh)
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
            if (state.explore == GPhotosExploreSection.LIBRARY &&
                state.submittedQuery == null &&
                state.activeAlbum == null &&
                state.activePerson == null
            ) {
                refreshLiveMemories(account, forceRefresh = forceRefresh)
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
        state.activePerson != null -> {
            val pp = webClient.getPersonItems(account, state.activePerson, pageId)
            com.reiux.lumen.data.network.GooglePhotosWebPage(pp.items, pp.nextPageId)
        }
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
        else -> webClient.getLibraryTimeline(account, pageId, source = WebLibrarySource.LIBRARY)
    }

    private fun handleLoadError(email: String, err: Throwable, isMore: Boolean) {
        if (err is WebSessionAuthRequiredException) {
            _uiState.update {
                it.copy(
                    loading = false,
                    loadingMore = false,
                    refreshing = false,
                    needsWebAuthEmail = email,
                    error = null
                )
            }
        } else if (!isMore) {
            _uiState.update {
                it.copy(
                    loading = false,
                    loadingMore = false,
                    refreshing = false,
                    error = err.message ?: "Failed to load Google Photos"
                )
            }
        }
    }

    // --- Selection & Actions ---
    fun toggleSelection(mediaKey: String) {
        _uiState.update { state ->
            val next = if (mediaKey in state.selection) {
                state.selection - mediaKey
            } else {
                state.selection + mediaKey
            }
            state.copy(selection = next)
        }
    }

    fun selectAllVisible() {
        _uiState.update { state ->
            state.copy(selection = state.visibleItems.mapTo(LinkedHashSet()) { it.mediaKey })
        }
    }

    fun clearSelection() {
        rangeBase = null
        _uiState.update { it.copy(selection = emptySet()) }
    }

    fun selectRange(mediaKeys: List<String>) {
        _uiState.update { it.copy(selection = mediaKeys.toSet()) }
    }

    fun startRangeSelection() {
        rangeBase = _uiState.value.selection
    }

    fun extendRangeSelection(mediaKeys: List<String>) {
        val base = rangeBase ?: return
        _uiState.update { it.copy(selection = base + mediaKeys) }
    }

    fun endRangeSelection() {
        rangeBase = null
    }

    fun openHighlight(highlight: GPhotosHighlight) {
        val cached = highlight.items.ifEmpty { memoryItemsCache[highlight.id].orEmpty() }
        val resolved = highlight.copy(items = cached)
        _uiState.update {
            it.copy(
                activeHighlight = resolved,
                loadingMemoryItems = cached.isEmpty()
            )
        }
        if (cached.isEmpty()) {
            val account = selectedAccount.value ?: return
            viewModelScope.launch {
                val items = runCatching {
                    webClient.getMemoryItems(
                        account = account,
                        memory = GooglePhotosMemory(
                            memoryKey = highlight.id,
                            href = highlight.href,
                            title = highlight.title,
                            subtitle = highlight.subtitle,
                            coverUrl = highlight.coverUrl
                        )
                    )
                }.getOrDefault(emptyList())
                if (items.isNotEmpty()) {
                    memoryItemsCache[highlight.id] = items
                }
                _uiState.update { cur ->
                    val currentActive = cur.activeHighlight
                    if (currentActive?.id == highlight.id) {
                        cur.copy(
                            activeHighlight = currentActive.copy(items = items),
                            loadingMemoryItems = false
                        )
                    } else cur.copy(loadingMemoryItems = false)
                }
            }
        }
    }

    fun closeHighlight() {
        _uiState.update { it.copy(activeHighlight = null, loadingMemoryItems = false) }
    }

    fun goToPhotoFromHighlight(item: GooglePhotosWebItem) {
        _uiState.update { state ->
            val idx = state.visibleItems.indexOfFirst { it.mediaKey == item.mediaKey }
            if (idx >= 0) {
                state.copy(activeHighlight = null, viewerIndex = idx, itemDetails = null)
            } else {
                val updated = listOf(item) + state.rawItems
                state.copy(
                    activeHighlight = null,
                    tab = GPhotosGalleryTab.ALL,
                    rawItems = updated,
                    viewerIndex = 0,
                    itemDetails = null
                )
            }
        }
    }

    fun openViewer(index: Int) {
        _uiState.update { it.copy(viewerIndex = index, itemDetails = null) }
    }

    fun setViewerIndex(index: Int) {
        _uiState.update { it.copy(viewerIndex = index, itemDetails = null) }
    }

    fun closeViewer() {
        _uiState.update { it.copy(viewerIndex = null, itemDetails = null, loadingDetails = false) }
    }

    fun loadDetailsFor(item: GooglePhotosWebItem) {
        val account = selectedAccount.value ?: return
        val album = _uiState.value.activeAlbum
        viewModelScope.launch {
            _uiState.update { it.copy(loadingDetails = true) }
            val details = runCatching {
                webClient.getItemDetails(account, item.mediaKey, album?.mediaKey, album?.authKey)
            }.getOrNull()
            _uiState.update { it.copy(itemDetails = details, loadingDetails = false) }
        }
    }

    fun clearDetails() {
        _uiState.update { it.copy(itemDetails = null, loadingDetails = false) }
    }

    fun openQuotaDialog() {
        val account = selectedAccount.value ?: return
        _uiState.update { it.copy(showQuotaDialog = true) }
        viewModelScope.launch {
            val quota = runCatching { webClient.getStorageQuota(account) }.getOrNull()
            _uiState.update { it.copy(quota = quota) }
        }
    }

    fun closeQuotaDialog() {
        _uiState.update { it.copy(showQuotaDialog = false) }
    }

    fun toggleFavorite(items: List<GooglePhotosWebItem>) {
        val account = selectedAccount.value ?: return
        if (items.isEmpty()) return
        val targetFav = items.any { !it.isFavorite }
        val keys = items.map { it.dedupKey }
        val mediaKeys = items.mapTo(HashSet()) { it.mediaKey }
        viewModelScope.launch {
            runCatching { webClient.setFavorite(account, keys, targetFav) }
                .onSuccess {
                    _uiState.update { state ->
                        state.copy(
                            rawItems = state.rawItems.map {
                                if (it.mediaKey in mediaKeys) it.copy(isFavorite = targetFav) else it
                            },
                            selection = emptySet()
                        )
                    }
                    showToast(if (targetFav) "Added to favorites" else "Removed from favorites")
                }
                .onFailure { showToast("Favorite update failed: ${it.message}") }
        }
    }

    fun toggleArchive(items: List<GooglePhotosWebItem>, archived: Boolean) {
        val account = selectedAccount.value ?: return
        if (items.isEmpty()) return
        val keys = items.map { it.dedupKey }
        val mediaKeys = items.mapTo(HashSet()) { it.mediaKey }
        viewModelScope.launch {
            runCatching { webClient.setArchive(account, keys, archived) }
                .onSuccess {
                    _uiState.update { state ->
                        val updated = if (state.explore == GPhotosExploreSection.LIBRARY && archived) {
                            state.rawItems.filterNot { it.mediaKey in mediaKeys }
                        } else if (state.explore == GPhotosExploreSection.ARCHIVE && !archived) {
                            state.rawItems.filterNot { it.mediaKey in mediaKeys }
                        } else {
                            state.rawItems.map {
                                if (it.mediaKey in mediaKeys) it.copy(isArchived = archived) else it
                            }
                        }
                        state.copy(rawItems = updated, selection = emptySet())
                    }
                    showToast(if (archived) "Moved to archive" else "Unarchived")
                }
                .onFailure { showToast("Archive failed: ${it.message}") }
        }
    }

    fun moveToTrash(items: List<GooglePhotosWebItem>) {
        val account = selectedAccount.value ?: return
        if (items.isEmpty()) return
        val keys = items.map { it.dedupKey }
        val mediaKeys = items.mapTo(HashSet()) { it.mediaKey }
        viewModelScope.launch {
            runCatching { webClient.moveToTrash(account, keys) }
                .onSuccess {
                    _uiState.update { state ->
                        state.copy(
                            rawItems = state.rawItems.filterNot { it.mediaKey in mediaKeys },
                            selection = emptySet(),
                            viewerIndex = null
                        )
                    }
                    showToast("Moved ${items.size} item(s) to trash")
                }
                .onFailure { showToast("Trash failed: ${it.message}") }
        }
    }

    fun restoreFromTrash(items: List<GooglePhotosWebItem>) {
        val account = selectedAccount.value ?: return
        if (items.isEmpty()) return
        val keys = items.map { it.dedupKey }
        val mediaKeys = items.mapTo(HashSet()) { it.mediaKey }
        viewModelScope.launch {
            runCatching { webClient.restoreFromTrash(account, keys) }
                .onSuccess {
                    _uiState.update { state ->
                        val updatedRaw = state.rawItems.filterNot { it.mediaKey in mediaKeys }
                        val nextViewer = computeNextViewerIndex(state.viewerIndex, updatedRaw.size)
                        state.copy(
                            rawItems = updatedRaw,
                            selection = emptySet(),
                            viewerIndex = nextViewer
                        )
                    }
                    showToast("Restored ${items.size} item(s)")
                }
                .onFailure { showToast("Restore failed: ${it.message}") }
        }
    }

    fun permanentlyDeleteFromTrash(items: List<GooglePhotosWebItem>) {
        val account = selectedAccount.value ?: return
        if (items.isEmpty()) return
        val keys = items.map { it.dedupKey }
        val mediaKeys = items.mapTo(HashSet()) { it.mediaKey }
        viewModelScope.launch {
            _uiState.update { it.copy(busyActionMessage = "Deleting permanently...") }
            runCatching { webClient.permanentlyDeleteFromTrash(account, keys) }
                .onSuccess {
                    _uiState.update { state ->
                        val updatedRaw = state.rawItems.filterNot { it.mediaKey in mediaKeys }
                        val nextViewer = computeNextViewerIndex(state.viewerIndex, updatedRaw.size)
                        state.copy(
                            rawItems = updatedRaw,
                            selection = emptySet(),
                            viewerIndex = nextViewer,
                            busyActionMessage = null
                        )
                    }
                    showToast("Permanently deleted ${items.size} item(s)")
                }
                .onFailure { err ->
                    _uiState.update { it.copy(busyActionMessage = null) }
                    showToast("Delete failed: ${err.message}")
                }
        }
    }

    private fun computeNextViewerIndex(current: Int?, remainingCount: Int): Int? {
        if (current == null || remainingCount <= 0) return null
        return current.coerceIn(0, remainingCount - 1)
    }

    private fun refreshLiveMemories(account: GoogleAccount, forceRefresh: Boolean) {
        if (forceRefresh) {
            memoryItemsCache.clear()
        }
        memoriesJob?.cancel()
        memoriesJob = viewModelScope.launch {
            runCatching { webClient.getLiveMemories(account) }
                .onSuccess { liveMemories ->
                    val mapped = liveMemories.map { m ->
                        val items = if (m.items.isNotEmpty()) m.items else memoryItemsCache[m.memoryKey].orEmpty()
                        if (items.isNotEmpty()) memoryItemsCache[m.memoryKey] = items
                        GPhotosHighlight(
                            id = m.memoryKey,
                            title = m.title,
                            subtitle = m.subtitle,
                            badge = if (m.subtitle.isNotBlank()) m.subtitle else "Memory",
                            coverUrl = m.coverUrl,
                            href = m.href,
                            items = items
                        )
                    }
                    _uiState.update { it.copy(highlights = mapped) }
                }
                .onFailure { err ->
                    LumenLogger.w("GPhotosGallery") { "Live memories fetch skipped: ${err.message}" }
                }
        }
    }

    fun downloadOrShareItem(item: GooglePhotosWebItem, shareAfter: Boolean) {
        val account = selectedAccount.value ?: return
        viewModelScope.launch {
            _uiState.update {
                it.copy(busyActionMessage = if (shareAfter) "Preparing copy to share..." else "Saving to device...")
            }
            val result = runCatching {
                val album = _uiState.value.activeAlbum
                val details = webClient.getItemDetails(account, item.mediaKey, album?.mediaKey, album?.authKey)
                val downloadUrl = details?.downloadOriginalUrl
                    ?: details?.downloadUrl
                    ?: if (item.isVideo) item.streamVideoFallbackUrl() else "${item.thumbUrl}=d"
                val defaultExt = if (item.isVideo) "mp4" else "jpg"
                val fileName = details?.fileName?.takeIf { it.isNotBlank() }
                    ?: "GPhotos_${item.mediaKey.takeLast(8)}.$defaultExt"
                val mime = if (item.isVideo) "video/mp4" else "image/jpeg"

                if (shareAfter) {
                    val shareDir = File(getApplication<Application>().cacheDir, "shared_gphotos").apply { mkdirs() }
                    val target = File(shareDir, fileName)
                    webClient.openAuthenticatedStream(account, downloadUrl) { input, _, _ ->
                        FileOutputStream(target).use { out -> input.copyTo(out) }
                    }
                    Pair(target, mime)
                } else {
                    saveToDownloadsOrPictures(account, downloadUrl, fileName, mime, item.isVideo)
                    null
                }
            }
            _uiState.update { it.copy(busyActionMessage = null) }
            result.onSuccess { pair ->
                if (pair != null) {
                    val (file, mime) = pair
                    val ctx = getApplication<Application>()
                    val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", file)
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = mime
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    val chooser = Intent.createChooser(intent, "Share from G-photos").apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    ctx.startActivity(chooser)
                } else {
                    showToast("Saved to device gallery")
                }
            }.onFailure { err ->
                showToast("Action failed: ${err.message}")
            }
        }
    }

    private suspend fun saveToDownloadsOrPictures(
        account: GoogleAccount,
        url: String,
        fileName: String,
        mime: String,
        isVideo: Boolean
    ) = withContext(Dispatchers.IO) {
        val ctx = getApplication<Application>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val collection = if (isVideo) {
                MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            } else {
                MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            }
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, mime)
                put(
                    MediaStore.MediaColumns.RELATIVE_PATH,
                    if (isVideo) "${Environment.DIRECTORY_MOVIES}/The Cloud" else "${Environment.DIRECTORY_PICTURES}/The Cloud"
                )
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val uri = ctx.contentResolver.insert(collection, values)
                ?: throw IllegalStateException("MediaStore insert failed")
            try {
                ctx.contentResolver.openOutputStream(uri)?.use { out ->
                    webClient.openAuthenticatedStream(account, url) { input, _, _ ->
                        input.copyTo(out)
                    }
                } ?: throw IllegalStateException("Cannot open MediaStore output stream")
                values.clear()
                values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                ctx.contentResolver.update(uri, values, null, null)
            } catch (t: Throwable) {
                ctx.contentResolver.delete(uri, null, null)
                throw t
            }
        } else {
            @Suppress("DEPRECATION")
            val dir = File(
                Environment.getExternalStoragePublicDirectory(
                    if (isVideo) Environment.DIRECTORY_MOVIES else Environment.DIRECTORY_PICTURES
                ),
                "The Cloud"
            ).apply { mkdirs() }
            val target = File(dir, fileName)
            webClient.openAuthenticatedStream(account, url) { input, _, _ ->
                FileOutputStream(target).use { out -> input.copyTo(out) }
            }
        }
    }

    private fun showToast(message: String) {
        viewModelScope.launch(Dispatchers.Main) {
            Toast.makeText(getApplication(), message, Toast.LENGTH_SHORT).show()
        }
    }
}

private class AuthenticatedPhotosFetcher(
    private val url: String,
    private val webClient: GooglePhotosWebClient,
    private val emailProvider: () -> String?
) : Fetcher {
    override suspend fun fetch(): FetchResult? = withContext(Dispatchers.IO) {
        val email = emailProvider()
        val client = if (!email.isNullOrBlank()) {
            webClient.httpClientFor(email)
        } else {
            okhttp3.OkHttpClient()
        }
        val req = Request.Builder().url(url).get().build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IllegalStateException("HTTP ${resp.code} loading $url")
            }
            val body = resp.body ?: throw IllegalStateException("Empty image body")
            val buffer = Buffer().apply { writeAll(body.source()) }
            SourceFetchResult(
                source = coil3.decode.ImageSource(buffer, okio.FileSystem.SYSTEM),
                mimeType = body.contentType()?.let { "${it.type}/${it.subtype}" },
                dataSource = DataSource.NETWORK
            )
        }
    }

    class Factory(
        private val webClient: GooglePhotosWebClient,
        private val emailProvider: () -> String?
    ) : Fetcher.Factory<coil3.Uri> {
        override fun create(data: coil3.Uri, options: Options, imageLoader: ImageLoader): Fetcher? {
            val raw = data.toString()
            if (!raw.startsWith("https://") && !raw.startsWith("http://")) return null
            return AuthenticatedPhotosFetcher(raw, webClient, emailProvider)
        }
    }
}
