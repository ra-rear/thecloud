package com.drdisagree.teledrive.presentation.preview.pdf

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.drdisagree.teledrive.presentation.components.LoadingState
import java.io.File
import java.util.zip.ZipFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun PdfViewer(
    path: String,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    controlsVisible: Boolean = true,
    onTap: (() -> Unit)? = null,
    fullscreen: Boolean? = null,
    onToggleFullscreen: () -> Unit = {},
    searchQuery: String = "",
    searchMatchIndex: Int = 0,
    onSearchMatchCount: (Int) -> Unit = {},
    failure: @Composable () -> Unit
) {
    val file = remember(path) { File(path) }
    val isEpub = remember(path) { path.lowercase().endsWith(".epub") }
    if (isEpub) {
        EpubViewer(file = file, modifier = modifier, contentPadding = contentPadding, onTap = onTap, failure = failure)
    } else {
        AndroidPdfViewer(file = file, modifier = modifier, contentPadding = contentPadding, onTap = onTap, searchQuery = searchQuery, searchMatchIndex = searchMatchIndex, onSearchMatchCount = onSearchMatchCount, failure = failure)
    }
}

@Composable
private fun AndroidPdfViewer(
    file: File,
    modifier: Modifier,
    contentPadding: PaddingValues,
    onTap: (() -> Unit)?,
    searchQuery: String,
    searchMatchIndex: Int,
    onSearchMatchCount: (Int) -> Unit,
    failure: @Composable () -> Unit
) {
    val pages by produceState<List<Bitmap>?>(initialValue = null, file.path) {
        value = withContext(Dispatchers.IO) { runCatching { renderPdfPages(file) }.getOrNull() }
    }
    val pageTexts by produceState<List<PdfPageText>>(initialValue = emptyList(), file.path) {
        value = withContext(Dispatchers.IO) { runCatching { extractPdfPages(file.absolutePath) }.getOrDefault(emptyList()) }
    }
    val listState = rememberLazyListState()
    val matchPages = remember(searchQuery, pageTexts) {
        if (searchQuery.isBlank()) emptyList() else {
            val q = searchQuery.lowercase()
            val out = mutableListOf<Int>()
            pageTexts.forEachIndexed { idx, p ->
                var from = 0
                val lower = p.text.lowercase()
                while (true) {
                    val found = lower.indexOf(q, from)
                    if (found < 0) break
                    out.add(idx)
                    from = found + q.length
                }
            }
            out
        }
    }
    val currentMatchPage = if (matchPages.isNotEmpty()) matchPages[((searchMatchIndex % matchPages.size) + matchPages.size) % matchPages.size] else -1

    LaunchedEffect(searchQuery, matchPages.size) { onSearchMatchCount(matchPages.size) }
    LaunchedEffect(searchQuery, searchMatchIndex, matchPages) {
        if (matchPages.isNotEmpty()) {
            val idx = ((searchMatchIndex % matchPages.size) + matchPages.size) % matchPages.size
            runCatching { listState.animateScrollToItem(matchPages[idx].coerceAtLeast(0)) }
        }
    }

    val current = pages
    when {
        current == null -> LoadingState(modifier)
        current.isEmpty() -> failure()
        else -> {
            LazyColumn(
                state = listState,
                modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface),
                contentPadding = contentPadding,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(current) { index, bitmap ->
                    val pageText = pageTexts.getOrNull(index)?.text.orEmpty()
                    val hasMatch = searchQuery.isNotBlank() && pageText.contains(searchQuery, ignoreCase = true)
                    val isCurrent = index == currentMatchPage
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (isCurrent) Modifier.border(2.dp, Color(0xFFFF9800))
                                else if (hasMatch) Modifier.border(1.dp, Color(0xFFFFEB3B))
                                else Modifier
                            )
                    ) {
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = "Page ${index + 1}",
                            modifier = Modifier
                                .fillMaxWidth()
                                .pointerInput(onTap) { detectTapGestures(onTap = { onTap?.invoke() }) },
                            contentScale = ContentScale.FillWidth
                        )
                        if (searchQuery.isNotBlank() && hasMatch) {
                            Text(
                                text = snippetAnnotated(pageText, searchQuery),
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFFFFFDE7))
                                    .padding(8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun snippetAnnotated(text: String, query: String): androidx.compose.ui.text.AnnotatedString {
    val lower = text.lowercase()
    val q = query.lowercase()
    val pos = lower.indexOf(q).takeIf { it >= 0 } ?: 0
    val start = (pos - 60).coerceAtLeast(0)
    val end = (pos + q.length + 120).coerceAtMost(text.length)
    val snippet = (if (start > 0) "…" else "") + text.substring(start, end) + (if (end < text.length) "…" else "")
    return buildAnnotatedString {
        val sLower = snippet.lowercase()
        var i = 0
        while (i < snippet.length) {
            val idx = sLower.indexOf(q, i)
            if (idx < 0) { append(snippet.substring(i)); break }
            if (idx > i) append(snippet.substring(i, idx))
            withStyle(SpanStyle(background = Color(0xFFFFEB3B), color = Color.Black, fontWeight = FontWeight.SemiBold)) {
                append(snippet.substring(idx, idx + q.length))
            }
            i = idx + q.length
        }
    }
}

private fun renderPdfPages(file: File, maxPages: Int = 60): List<Bitmap> {
    val fd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
    fd.use {
        val renderer = PdfRenderer(it)
        renderer.use { r ->
            val count = minOf(r.pageCount, maxPages)
            val out = ArrayList<Bitmap>(count)
            for (i in 0 until count) {
                val page = r.openPage(i)
                page.use { p ->
                    val width = (p.width * 2).coerceAtLeast(900)
                    val height = (p.height * width / p.width.coerceAtLeast(1)).coerceAtLeast(1)
                    val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                    bmp.eraseColor(android.graphics.Color.WHITE)
                    p.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    out.add(bmp)
                }
            }
            return out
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
            AndroidView(
                modifier = modifier.fillMaxSize().padding(contentPadding),
                factory = { context ->
                    WebView(context).apply {
                        settings.javaScriptEnabled = false
                        settings.allowFileAccess = false
                        webViewClient = WebViewClient()
                        setBackgroundColor(android.graphics.Color.TRANSPARENT)
                    }
                },
                update = { webView ->
                    webView.loadDataWithBaseURL(null, wrapHtml(current), "text/html", "utf-8", null)
                }
            )
        }
    }
}

private fun wrapHtml(body: String): String {
    return """<!doctype html><html><head><meta name='viewport' content='width=device-width, initial-scale=1'>
<style>body{font-family:sans-serif;padding:16px;line-height:1.6;color:#222;background:#fff;}img{max-width:100%;height:auto;}pre{white-space:pre-wrap;} .epub-chapter{margin-bottom:24px;padding-bottom:16px;border-bottom:1px solid #ddd;}</style>
</head><body>$body</body></html>"""
}

private fun extractEpubHtml(file: File): String {
    ZipFile(file).use { zip ->
        val container = zip.getInputStream(zip.getEntry("META-INF/container.xml") ?: return "").bufferedReader().readText()
        val rootPath = Regex("full-path\\s*=\\s*['\"]([^'\"]+)['\"]").find(container)?.groupValues?.getOrNull(1) ?: return ""
        val opf = zip.getInputStream(zip.getEntry(rootPath) ?: return "").bufferedReader().readText()
        val manifest = linkedMapOf<String, String>()
        Regex("<item\\b([^>]*)>").findAll(opf).forEach { m ->
            val attrs = m.groupValues[1]
            val id = Regex("\\bid\\s*=\\s*['\"]([^'\"]+)['\"]").find(attrs)?.groupValues?.getOrNull(1) ?: return@forEach
            val href = Regex("\\bhref\\s*=\\s*['\"]([^'\"]+)['\"]").find(attrs)?.groupValues?.getOrNull(1) ?: return@forEach
            manifest[id] = resolvePath(rootPath, href)
        }
        val spine = mutableListOf<String>()
        Regex("<itemref\\b([^>]*)>").findAll(opf).forEach { m ->
            val attrs = m.groupValues[1]
            val idref = Regex("\\bidref\\s*=\\s*['\"]([^'\"]+)['\"]").find(attrs)?.groupValues?.getOrNull(1) ?: return@forEach
            manifest[idref]?.let { spine.add(it) }
        }
        val paths = if (spine.isNotEmpty()) spine else manifest.values.filter { it.endsWith(".xhtml", true) || it.endsWith(".html", true) || it.endsWith(".htm", true) }
        val out = StringBuilder()
        for (p in paths.take(200)) {
            val entry = zip.getEntry(p) ?: continue
            val raw = zip.getInputStream(entry).bufferedReader().readText()
            val body = raw.substringAfter("<body", "").substringAfter(">", "").substringBeforeLast("</body>")
                .replace(Regex("(?is)<script.*?</script>"), "")
                .replace(Regex("(?is)<style.*?</style>"), "")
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
