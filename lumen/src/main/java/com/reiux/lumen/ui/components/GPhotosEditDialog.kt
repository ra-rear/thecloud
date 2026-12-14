package com.reiux.lumen.ui.components

import android.annotation.SuppressLint
import android.os.Handler
import android.os.Looper
import android.util.Base64
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.SyncAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.drdisagree.teledrive.presentation.components.glass.GlassModalBottomSheet
import com.drdisagree.teledrive.presentation.theme.ColorOsStyle
import com.reiux.lumen.data.model.GoogleAccount
import com.reiux.lumen.data.network.GooglePhotosWebClient
import com.reiux.lumen.data.network.GooglePhotosWebItem
import com.reiux.lumen.ui.GPhotosEditSaveTarget
import java.io.File
import kotlinx.coroutines.delay

/**
 * Full-screen photo editor for G-photos items.
 *
 * The editing surface is Google Photos' own web editor hosted in a WebView, so every tool
 * (Suggestion, Crop & rotate, Tools, Adjust, Filters, Markup) is the real Google implementation
 * instead of a local re-implementation. The surrounding chrome (top bar, save pill, save sheet)
 * matches the app's Liquid Glass styling.
 *
 * When the user saves, the edited image is read back from the editor and handed to
 * [onSaveEditedPhoto] together with the chosen destination. The G-photos (Lumen) and TeleDrive
 * upload pipelines are only *called* from there; nothing in this screen touches them.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun GPhotosEditDialog(
    item: GooglePhotosWebItem,
    account: GoogleAccount?,
    webClient: GooglePhotosWebClient,
    onSaveEditedPhoto: (File, GPhotosEditSaveTarget) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val webViewRef = remember { mutableStateOf<WebView?>(null) }
    var showSaveSheet by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(true) }

    var captureTarget by remember { mutableStateOf<GPhotosEditSaveTarget?>(null) }
    var captureToken by remember { mutableIntStateOf(0) }
    var captureDone by remember { mutableStateOf(false) }

    fun persistCaptured(dataUrl: String, target: GPhotosEditSaveTarget) {
        val payload = dataUrl.substringAfter(',', "")
        if (!dataUrl.startsWith("data:image") || payload.isBlank()) {
            Toast.makeText(context, "Couldn't read the edited image. Try again after opening the editor.", Toast.LENGTH_LONG).show()
            return
        }
        val bytes = runCatching { Base64.decode(payload, Base64.DEFAULT) }.getOrNull()
        if (bytes == null || bytes.isEmpty()) {
            Toast.makeText(context, "Couldn't read the edited image.", Toast.LENGTH_LONG).show()
            return
        }
        val extension = if (dataUrl.startsWith("data:image/png")) "png" else "jpg"
        val dir = File(context.cacheDir, "gphotos_edits").apply { mkdirs() }
        val file = File(dir, "edited_${item.mediaKey.takeLast(10)}_${System.currentTimeMillis()}.$extension")
        runCatching { file.writeBytes(bytes) }
            .onSuccess { onSaveEditedPhoto(file, target) }
            .onFailure {
                Toast.makeText(context, "Couldn't store the edited image: ${it.message}", Toast.LENGTH_LONG).show()
                return
            }
        onDismiss()
    }

    val capturedHandler = rememberUpdatedState<(String) -> Unit> { dataUrl ->
        val target = captureTarget ?: return@rememberUpdatedState
        captureDone = true
        captureTarget = null
        persistCaptured(dataUrl, target)
    }

    // If the editor never hands back an image (e.g. the edit is not open yet), surface it instead
    // of leaving the save button spinning forever.
    LaunchedEffect(captureToken) {
        if (captureToken == 0 || captureTarget == null) return@LaunchedEffect
        delay(4_000)
        if (!captureDone && captureTarget != null) {
            captureTarget = null
            Toast.makeText(
                context,
                "Couldn't read the edited image. Open an edit in Google Photos, then tap Save again.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    fun startCapture(target: GPhotosEditSaveTarget) {
        captureTarget = target
        captureDone = false
        captureToken++
        webViewRef.value?.evaluateJavascript(EDIT_CAPTURE_SCRIPT, null)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    GlassChromeButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(22.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Edit photo",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                        Text(
                            text = "Powered by Google Photos · open Edit in the photo, then tap Save",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.7f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    GlassChromeButton(onClick = { webViewRef.value?.evaluateJavascript(EDIT_OPEN_SCRIPT, null) }) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Open editor", tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                    GlassChromeButton(onClick = { webViewRef.value?.reload() }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Reload", tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            // Seed the WebView with the same web session the gallery already uses so
                            // the photo opens signed in without asking for credentials again.
                            runCatching {
                                val cookieHeader = account?.let {
                                    webClient.cookieHeaderFor(it.email, "https://photos.google.com/")
                                }
                                if (!cookieHeader.isNullOrBlank()) {
                                    val cookieManager = CookieManager.getInstance()
                                    cookieManager.setAcceptCookie(true)
                                    cookieHeader.split(';').forEach { raw ->
                                        val pair = raw.trim()
                                        val equals = pair.indexOf('=')
                                        if (equals > 0) {
                                            val name = pair.substring(0, equals)
                                            val value = pair.substring(equals + 1)
                                            cookieManager.setCookie("https://photos.google.com/", "$name=$value; Secure")
                                        }
                                    }
                                    cookieManager.flush()
                                }
                            }

                            WebView(ctx).apply {
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.mediaPlaybackRequiresUserGesture = false
                                settings.loadsImagesAutomatically = true
                                CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                                addJavascriptInterface(
                                    GPhotosEditBridge { dataUrl -> capturedHandler.value(dataUrl) },
                                    "CloudEdit"
                                )
                                webViewClient = object : WebViewClient() {
                                    override fun onPageFinished(view: WebView?, url: String?) {
                                        super.onPageFinished(view, url)
                                        loading = false
                                    }
                                }
                                webViewRef.value = this
                                loadUrl("https://photos.google.com/photo/${item.mediaKey}")
                            }
                        }
                    )

                    if (loading) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = Color.White)
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Your edit stays on Google's editor until you save.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.7f),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = { showSaveSheet = true },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Save")
                    }
                }
            }
        }

        if (showSaveSheet) {
            GlassModalBottomSheet(onDismissRequest = { showSaveSheet = false }) {
                Column(modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
                    Text(
                        text = "Save edited photo",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                    Text(
                        text = "Choose where to keep your edits.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    EditSaveOption(
                        icon = Icons.Rounded.CloudUpload,
                        title = "Google Photos",
                        subtitle = "Upload to your Google Photos cloud with G-photos (Lumen)",
                        onClick = {
                            showSaveSheet = false
                            startCapture(GPhotosEditSaveTarget.GOOGLE_PHOTOS)
                        }
                    )
                    EditSaveOption(
                        icon = Icons.Rounded.Download,
                        title = "This device",
                        subtitle = "Save a copy in Pictures/The Cloud",
                        onClick = {
                            showSaveSheet = false
                            startCapture(GPhotosEditSaveTarget.DEVICE)
                        }
                    )
                    EditSaveOption(
                        icon = Icons.Rounded.SyncAlt,
                        title = "Both",
                        subtitle = "Google Photos cloud and this device",
                        onClick = {
                            showSaveSheet = false
                            startCapture(GPhotosEditSaveTarget.BOTH)
                        }
                    )
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef.value?.let { webView ->
                runCatching {
                    webView.stopLoading()
                    webView.removeJavascriptInterface("CloudEdit")
                    webView.loadUrl("about:blank")
                    webView.destroy()
                }
                webViewRef.value = null
            }
        }
    }
}

@Composable
private fun GlassChromeButton(
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = Color.Black.copy(alpha = 0.55f),
        contentColor = Color.White,
        border = ColorOsStyle.glassBorder(emphasized = true)
    ) {
        IconButton(onClick = onClick) { content() }
    }
}

@Composable
private fun EditSaveOption(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            }
        }
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Receives the edited image from the WebView JavaScript. Calls arrive on a WebView thread,
 * so they are forwarded to the main thread before touching Compose state.
 */
private class GPhotosEditBridge(private val onImage: (String) -> Unit) {
    @JavascriptInterface
    fun onEditedImage(dataUrl: String) {
        Handler(Looper.getMainLooper()).post { onImage(dataUrl) }
    }
}

/**
 * Tries to read the currently edited image out of the Google Photos editor: the largest canvas
 * first, then the largest data:/blob: image. The result is passed back through the
 * `CloudEdit.onEditedImage` bridge.
 */
private const val EDIT_CAPTURE_SCRIPT = """
(function(){
  function send(u){ try { CloudEdit.onEditedImage(u); } catch (e) {} }
  try {
    var cs = document.querySelectorAll('canvas');
    var best = null, bestArea = 0;
    for (var i = 0; i < cs.length; i++) {
      var c = cs[i], a = c.width * c.height;
      if (a > bestArea) { bestArea = a; best = c; }
    }
    if (best && bestArea >= 4096) {
      try { var d = best.toDataURL('image/jpeg', 0.95); if (d && d.length > 2000) { send(d); return 'canvas'; } } catch (e) {}
    }
    var imgs = document.querySelectorAll('img');
    var bi = null, bia = 0;
    for (var j = 0; j < imgs.length; j++) {
      var im = imgs[j], a2 = im.naturalWidth * im.naturalHeight;
      if (a2 <= bia) continue;
      if (im.src.indexOf('data:') === 0 || im.src.indexOf('blob:') === 0) { bia = a2; bi = im; }
    }
    if (bi) {
      if (bi.src.indexOf('data:') === 0) { send(bi.src); return 'data-img'; }
      fetch(bi.src).then(function(r){ return r.blob(); }).then(function(b){
        var fr = new FileReader();
        fr.onload = function(){ send(fr.result); };
        fr.readAsDataURL(b);
      }).catch(function(){});
      return 'blob-img';
    }
  } catch (e) {}
  return '';
})()
"""

/** Clicks Google Photos' own Edit button in the open photo. */
private const val EDIT_OPEN_SCRIPT = """
(function(){
  var els = document.querySelectorAll('[aria-label], [role="button"], button');
  for (var i = 0; i < els.length; i++) {
    var l = els[i].getAttribute('aria-label') || '';
    var t = (els[i].textContent || '').trim();
    if (/^edit/i.test(l) || /^edit/i.test(t)) { els[i].click(); return true; }
  }
  return false;
})()
"""
