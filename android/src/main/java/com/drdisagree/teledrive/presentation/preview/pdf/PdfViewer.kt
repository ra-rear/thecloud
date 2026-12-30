package com.drdisagree.teledrive.presentation.preview.pdf

import android.annotation.SuppressLint
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.drdisagree.teledrive.presentation.components.LoadingState
import java.io.File
import java.io.FileInputStream
import java.util.zip.ZipFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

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
        EpubViewer(file = file, modifier = modifier, contentPadding = contentPadding, failure = failure)
    } else {
        PdfJsViewer(
            file = file,
            modifier = modifier,
            contentPadding = contentPadding,
            searchQuery = searchQuery,
            searchMatchIndex = searchMatchIndex,
            onSearchMatchCount = onSearchMatchCount
        )
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun PdfJsViewer(
    file: File,
    modifier: Modifier,
    contentPadding: PaddingValues,
    searchQuery: String,
    searchMatchIndex: Int,
    onSearchMatchCount: (Int) -> Unit
) {
    var webView by remember { mutableStateOf<WebView?>(null) }
    var loaded by remember(file.path) { mutableStateOf(false) }
    var lastQuery by remember(file.path) { mutableStateOf<String?>(null) }
    var lastIndex by remember(file.path) { mutableStateOf(-1) }

    Box(modifier = modifier.fillMaxSize().padding(contentPadding)) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { context ->
                WebView(context).apply {
                    settings.javaScriptEnabled = true
                    settings.allowFileAccess = false
                    settings.domStorageEnabled = false
                    settings.builtInZoomControls = true
                    settings.displayZoomControls = false
                    settings.setSupportZoom(true)
                    settings.useWideViewPort = true
                    settings.loadWithOverviewMode = false
                    webChromeClient = WebChromeClient()
                    addJavascriptInterface(object {
                        @JavascriptInterface
                        fun onSearchResult(payload: String) {
                            runCatching {
                                val obj = JSONObject(payload)
                                val count = obj.optInt("count", 0)
                                post { onSearchMatchCount(count) }
                            }
                        }
                    }, "Android")

                    val docUrl = "https://localfile/file?path=" + android.net.Uri.encode(file.absolutePath)
                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            if (url?.contains("viewer.html") == true) loaded = true
                        }

                        override fun shouldInterceptRequest(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): WebResourceResponse? {
                            val uri = request?.url ?: return super.shouldInterceptRequest(view, request)
                            val url = uri.toString()
                            return runCatching {
                                when {
                                    url.startsWith("https://localfile/pdfjs/viewer.html") -> {
                                        val html = context.assets.open("pdfjs/viewer_inline.html").bufferedReader().readText()
                                        val finalHtml = html.replace(
                                            "const file = params.get('file');",
                                            "const file = ${JSONObject.quote(docUrl)};"
                                        )
                                        WebResourceResponse("text/html", "utf-8", finalHtml.byteInputStream())
                                    }
                                    url.startsWith("https://localfile/pdfjs/") -> {
                                        val name = url.substringAfter("https://localfile/pdfjs/").substringBefore("?")
                                        val stream = context.assets.open("pdfjs/$name")
                                        val mime = when {
                                            name.endsWith(".js") -> "application/javascript"
                                            name.endsWith(".css") -> "text/css"
                                            name.endsWith(".map") -> "application/json"
                                            name.endsWith(".txt") -> "text/plain"
                                            else -> "application/octet-stream"
                                        }
                                        WebResourceResponse(mime, "utf-8", stream)
                                    }
                                    url.startsWith("https://localfile/file") -> {
                                        val p = uri.getQueryParameter("path") ?: return@runCatching null
                                        val f = File(p)
                                        if (!f.exists()) return@runCatching null
                                        WebResourceResponse("application/pdf", null, FileInputStream(f))
                                    }
                                    else -> null
                                }
                            }.getOrNull() ?: super.shouldInterceptRequest(view, request)
                        }
                    }
                    loadUrl("https://localfile/pdfjs/viewer.html")
                    webView = this
                }
            },
            update = { wv -> webView = wv }
        )
    }

    LaunchedEffect(webView, loaded, searchQuery) {
        val wv = webView ?: return@LaunchedEffect
        if (!loaded) return@LaunchedEffect
        if (searchQuery != lastQuery) {
            lastQuery = searchQuery
            lastIndex = -1
            val q = JSONObject.quote(searchQuery)
            wv.evaluateJavascript("window.findText($q)", null)
        }
    }

    LaunchedEffect(webView, loaded, searchMatchIndex, searchQuery) {
        val wv = webView ?: return@LaunchedEffect
        if (!loaded || searchQuery.isBlank()) return@LaunchedEffect
        if (lastIndex == -1) {
            lastIndex = searchMatchIndex
            return@LaunchedEffect
        }
        if (searchMatchIndex == lastIndex) return@LaunchedEffect
        val forward = searchMatchIndex > lastIndex
        lastIndex = searchMatchIndex
        val fn = if (forward) "window.findNext()" else "window.findPrev()"
        wv.evaluateJavascript(fn, null)
    }
}

@Composable
private fun EpubViewer(
    file: File,
    modifier: Modifier,
    contentPadding: PaddingValues,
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
