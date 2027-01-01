package com.drdisagree.teledrive.presentation.preview.pdf

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.util.LruCache
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.drdisagree.teledrive.presentation.components.LoadingState
import java.io.File
import java.util.zip.ZipFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private val EPUB_ROOT_PATH_REGEX = Regex("full-path\\s*=\\s*['\"]([^'\"]+)['\"]")
private val EPUB_ITEM_REGEX = Regex("<item\\b([^>]*)>")
private val EPUB_ITEMREF_REGEX = Regex("<itemref\\b([^>]*)>")
private val EPUB_ID_REGEX = Regex("\\bid\\s*=\\s*['\"]([^'\"]+)['\"]")
private val EPUB_HREF_REGEX = Regex("\\bhref\\s*=\\s*['\"]([^'\"]+)['\"]")
private val EPUB_IDREF_REGEX = Regex("\\bidref\\s*=\\s*['\"]([^'\"]+)['\"]")
private val EPUB_SCRIPT_REGEX = Regex("(?is)<script.*?</script>")
private val EPUB_STYLE_REGEX = Regex("(?is)<style.*?</style>")

@Composable
fun PdfViewer(
    path: String,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    onTap: (() -> Unit)? = null,
    searchQuery: String = "",
    activeSearchIndex: Int = 0,
    onSearchStats: ((current: Int, total: Int) -> Unit)? = null,
    failure: @Composable () -> Unit
) {
    val file = remember(path) { File(path) }
    val isEpub = remember(path) { path.lowercase().endsWith(".epub") }
    if (isEpub) {
        EpubViewer(
            file = file,
            modifier = modifier,
            contentPadding = contentPadding,
            onTap = onTap,
            failure = failure
        )
    } else {
        AndroidPdfViewer(
            file = file,
            modifier = modifier,
            contentPadding = contentPadding,
            onTap = onTap,
            searchQuery = searchQuery,
            activeSearchIndex = activeSearchIndex,
            onSearchStats = onSearchStats,
            failure = failure
        )
    }
}

/**
 * Memory-safe, on-demand native PdfRenderer session with a bounded LRU bitmap cache.
 * Renders only visible pages (~6-8 pages in RAM max) instead of eagerly allocating
 * dozens of full-size ARGB_8888 bitmaps, eliminating OOM crashes and blank load delays.
 */
private class PdfSession(file: File, private val targetWidthPx: Int) {
    private val mutex = Mutex()
    private val pfd: ParcelFileDescriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
    private val renderer: PdfRenderer = PdfRenderer(pfd)
    val pageCount: Int = renderer.pageCount
    val pageAspects: FloatArray = FloatArray(pageCount) { 0.7727f }

    private val cache = object : LruCache<Int, Bitmap>(MAX_CACHED_PAGES) {
        override fun entryRemoved(evicted: Boolean, key: Int, oldValue: Bitmap, newValue: Bitmap?) {
            if (evicted && !oldValue.isRecycled) {
                oldValue.recycle()
            }
        }
    }

    init {
        if (pageCount > 0) {
            renderer.openPage(0).use { p ->
                val aspect = if (p.height > 0) p.width.toFloat() / p.height else 0.7727f
                pageAspects.fill(aspect.coerceIn(0.35f, 2.5f))
            }
        }
    }

    suspend fun renderPage(index: Int): Bitmap? = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (index !in 0 until pageCount) return@withLock null
            cache.get(index)?.takeIf { !it.isRecycled }?.let { return@withLock it }
            runCatching {
                renderer.openPage(index).use { p ->
                    val aspect = if (p.height > 0) (p.width.toFloat() / p.height).coerceIn(0.35f, 2.5f) else 0.7727f
                    pageAspects[index] = aspect
                    val width = targetWidthPx.coerceIn(720, 1440)
                    val height = (width / aspect).toInt().coerceAtLeast(1)
                    val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                    bmp.eraseColor(android.graphics.Color.WHITE)
                    p.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    cache.put(index, bmp)
                    bmp
                }
            }.getOrNull()
        }
    }

    fun close() {
        runCatching { cache.evictAll() }
        runCatching { renderer.close() }
        runCatching { pfd.close() }
    }

    companion object {
        private const val MAX_CACHED_PAGES = 8
    }
}

@Composable
private fun AndroidPdfViewer(
    file: File,
    modifier: Modifier,
    contentPadding: PaddingValues,
    onTap: (() -> Unit)?,
    searchQuery: String,
    activeSearchIndex: Int,
    onSearchStats: ((current: Int, total: Int) -> Unit)?,
    failure: @Composable () -> Unit
) {
    val density = LocalDensity.current
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val targetWidthPx = remember(screenWidthDp, density) {
        with(density) { (screenWidthDp.dp * 1.5f).toPx().toInt().coerceIn(720, 1440) }
    }

    var session by remember(file.path) { mutableStateOf<PdfSession?>(null) }
    var loadFailed by remember(file.path) { mutableStateOf(false) }

    LaunchedEffect(file.path, targetWidthPx) {
        loadFailed = false
        val created = withContext(Dispatchers.IO) {
            runCatching { PdfSession(file, targetWidthPx) }.getOrNull()
        }
        if (created == null || created.pageCount <= 0) {
            created?.close()
            loadFailed = true
            session = null
        } else {
            session = created
        }
    }

    DisposableEffect(session) {
        val current = session
        onDispose { current?.close() }
    }

    val currentSession = session
    val listState = rememberLazyListState()

    // Extract searchable text once in background only when user actually searches
    var indexedPages by remember(file.path) { mutableStateOf<List<PdfPageText>?>(null) }
    LaunchedEffect(file.path, searchQuery, currentSession) {
        if (currentSession == null || searchQuery.isBlank() || indexedPages != null) return@LaunchedEffect
        indexedPages = withContext(Dispatchers.IO) {
            runCatching { extractPdfPages(file.path, currentSession.pageCount) }.getOrDefault(emptyList())
        }
    }

    val matches = remember(indexedPages, searchQuery) {
        if (searchQuery.isBlank()) emptyList()
        else findPdfMatches(indexedPages.orEmpty(), searchQuery)
    }
    val matchedPageSet = remember(matches) { matches.mapTo(hashSetOf()) { it.pageIndex } }
    val safeMatchIndex = if (matches.isNotEmpty()) activeSearchIndex.mod(matches.size) else 0
    val activeMatchPage = matches.getOrNull(safeMatchIndex)?.pageIndex

    LaunchedEffect(matches, safeMatchIndex, searchQuery) {
        if (searchQuery.isBlank()) {
            onSearchStats?.invoke(0, 0)
        } else {
            val totalOccurrences = matches.sumOf { it.count }
            onSearchStats?.invoke(if (matches.isNotEmpty()) safeMatchIndex + 1 else 0, matches.size.takeIf { it > 0 } ?: totalOccurrences)
            if (activeMatchPage != null) {
                listState.animateScrollToItem(activeMatchPage)
            }
        }
    }

    when {
        loadFailed -> failure()
        currentSession == null -> LoadingState(modifier)
        else -> {
            var scale by remember(file.path) { mutableFloatStateOf(1f) }
            var offsetX by remember(file.path) { mutableFloatStateOf(0f) }
            var offsetY by remember(file.path) { mutableFloatStateOf(0f) }
            var boxSize by remember { mutableStateOf(IntSize.Zero) }

            val transformState = rememberTransformableState { zoomChange, panChange, _ ->
                val newScale = (scale * zoomChange).coerceIn(1f, 4f)
                scale = newScale
                if (newScale > 1.01f && boxSize.width > 0 && boxSize.height > 0) {
                    val maxX = ((newScale - 1f) * boxSize.width) / 2f
                    val maxY = ((newScale - 1f) * boxSize.height) / 2f
                    offsetX = (offsetX + panChange.x).coerceIn(-maxX, maxX)
                    offsetY = (offsetY + panChange.y).coerceIn(-maxY, maxY)
                } else {
                    offsetX = 0f
                    offsetY = 0f
                }
            }

            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                    .onSizeChanged { boxSize = it }
                    .pointerInput(onTap) {
                        detectTapGestures(
                            onTap = { onTap?.invoke() },
                            onDoubleTap = {
                                if (scale > 1.2f) {
                                    scale = 1f
                                    offsetX = 0f
                                    offsetY = 0f
                                } else {
                                    scale = 2.5f
                                }
                            }
                        )
                    }
                    // Only intercept drag gestures when zoomed in so 1-finger vertical scroll is silky smooth
                    .then(
                        if (scale > 1.01f) Modifier.transformable(state = transformState)
                        else Modifier.transformable(state = transformState, canPan = { false })
                    )
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationX = offsetX
                            translationY = offsetY
                        },
                    contentPadding = contentPadding,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(
                        count = currentSession.pageCount,
                        key = { index -> "${file.path}_$index" },
                        contentType = { "pdf_page" }
                    ) { index ->
                        val isMatch = index in matchedPageSet
                        val isActiveMatch = index == activeMatchPage
                        PdfPageItem(
                            session = currentSession,
                            pageIndex = index,
                            isMatch = isMatch,
                            isActiveMatch = isActiveMatch
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PdfPageItem(
    session: PdfSession,
    pageIndex: Int,
    isMatch: Boolean,
    isActiveMatch: Boolean
) {
    val aspect = session.pageAspects.getOrNull(pageIndex) ?: 0.7727f
    val bitmap by produceState<Bitmap?>(initialValue = null, session, pageIndex) {
        value = session.renderPage(pageIndex)
    }
    val highlightColor = MaterialTheme.colorScheme.primary
    val border = when {
        isActiveMatch -> BorderStroke(2.5.dp, highlightColor)
        isMatch -> BorderStroke(1.25.dp, highlightColor.copy(alpha = 0.55f))
        else -> null
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(aspect),
        shape = RoundedCornerShape(4.dp),
        color = Color.White,
        border = border
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            val bmp = bitmap
            if (bmp != null && !bmp.isRecycled) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "Page ${pageIndex + 1}",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.FillWidth
                )
            }
            if (isMatch) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isActiveMatch) highlightColor else highlightColor.copy(alpha = 0.85f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                ) {
                    Text(
                        text = "Page ${pageIndex + 1}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun EpubViewer(
    file: File,
    modifier: Modifier,
    contentPadding: PaddingValues,
    onTap: (() -> Unit)?,
    failure: @Composable () -> Unit
) {
    val html by produceState<String?>(initialValue = null, file.path) {
        value = withContext(Dispatchers.IO) { runCatching { extractEpubHtml(file) }.getOrNull() }
    }
    val current = html
    when {
        current == null -> LoadingState(modifier)
        current.isBlank() -> failure()
        else -> {
            val wrapped = remember(current) { wrapHtml(current) }
            AndroidView(
                modifier = modifier
                    .fillMaxSize()
                    .padding(contentPadding)
                    .pointerInput(onTap) {
                        if (onTap != null) detectTapGestures(onTap = { onTap() })
                    },
                factory = { context ->
                    WebView(context).apply {
                        settings.javaScriptEnabled = false
                        settings.allowFileAccess = false
                        settings.allowContentAccess = false
                        webViewClient = WebViewClient()
                        setBackgroundColor(android.graphics.Color.TRANSPARENT)
                    }
                },
                update = { webView ->
                    if (webView.tag != wrapped) {
                        webView.tag = wrapped
                        webView.loadDataWithBaseURL(null, wrapped, "text/html", "utf-8", null)
                    }
                },
                onRelease = { webView ->
                    webView.stopLoading()
                    webView.destroy()
                }
            )
        }
    }
}

private fun wrapHtml(body: String): String =
    """<!doctype html><html><head><meta name='viewport' content='width=device-width, initial-scale=1'>
<style>body{font-family:sans-serif;padding:16px;line-height:1.6;color:#222;background:#fff;}img{max-width:100%;height:auto;}pre{white-space:pre-wrap;}.epub-chapter{margin-bottom:24px;padding-bottom:16px;border-bottom:1px solid #ddd;}</style>
</head><body>$body</body></html>"""

private fun extractEpubHtml(file: File): String {
    ZipFile(file).use { zip ->
        val containerEntry = zip.getEntry("META-INF/container.xml") ?: return ""
        val container = zip.getInputStream(containerEntry).bufferedReader().use { it.readText() }
        val rootPath = EPUB_ROOT_PATH_REGEX.find(container)?.groupValues?.getOrNull(1) ?: return ""
        val opfEntry = zip.getEntry(rootPath) ?: return ""
        val opf = zip.getInputStream(opfEntry).bufferedReader().use { it.readText() }
        val manifest = linkedMapOf<String, String>()
        EPUB_ITEM_REGEX.findAll(opf).forEach { m ->
            val attrs = m.groupValues[1]
            val id = EPUB_ID_REGEX.find(attrs)?.groupValues?.getOrNull(1) ?: return@forEach
            val href = EPUB_HREF_REGEX.find(attrs)?.groupValues?.getOrNull(1) ?: return@forEach
            manifest[id] = resolvePath(rootPath, href)
        }
        val spine = mutableListOf<String>()
        EPUB_ITEMREF_REGEX.findAll(opf).forEach { m ->
            val attrs = m.groupValues[1]
            val idref = EPUB_IDREF_REGEX.find(attrs)?.groupValues?.getOrNull(1) ?: return@forEach
            manifest[idref]?.let { spine.add(it) }
        }
        val paths = if (spine.isNotEmpty()) {
            spine
        } else {
            manifest.values.filter {
                it.endsWith(".xhtml", true) || it.endsWith(".html", true) || it.endsWith(".htm", true)
            }
        }
        val out = StringBuilder()
        for (p in paths.take(200)) {
            if (p.contains("..")) continue
            val entry = zip.getEntry(p) ?: continue
            val raw = zip.getInputStream(entry).bufferedReader().use { it.readText() }
            val body = raw.substringAfter("<body", "")
                .substringAfter(">", "")
                .substringBeforeLast("</body>")
                .replace(EPUB_SCRIPT_REGEX, "")
                .replace(EPUB_STYLE_REGEX, "")
            if (body.isBlank()) continue
            out.append("<section class='epub-chapter'>").append(body).append("</section>")
        }
        return out.toString()
    }
}

private fun resolvePath(base: String, rel: String): String {
    if (rel.startsWith("/")) return rel.removePrefix("/")
    val baseDir = base.substringBeforeLast('/', "")
    val parts = mutableListOf<String>()
    if (baseDir.isNotEmpty()) parts.addAll(baseDir.split('/').filter { it.isNotBlank() })
    for (p in rel.split('/')) {
        when (p) {
            "", "." -> {}
            ".." -> if (parts.isNotEmpty()) parts.removeAt(parts.lastIndex)
            else -> parts.add(p)
        }
    }
    return parts.joinToString("/")
}
