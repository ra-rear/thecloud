package com.reiux.lumen.data.network

import android.annotation.SuppressLint
import android.content.Context
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import com.reiux.lumen.data.model.GoogleAccount
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

/**
 * Executes authenticated Google Photos Web People & Pets actions (add/edit name, remove name,
 * hide/show in memories) cleanly via an offscreen CookieManager-synced WebView using the exact
 * controls on `photos.google.com/search/<token>` without exposing any browser Chrome to the user.
 */
class GooglePhotosWebActionBridge(
    private val context: Context,
    private val webClient: GooglePhotosWebClient
) {

    suspend fun renameOrAddPersonName(
        account: GoogleAccount,
        person: GooglePhotosPersonCluster,
        newName: String
    ): Boolean = runOnPersonPage(
        account = account,
        person = person,
        actionScript = buildRenameScript(newName)
    )

    suspend fun removePersonName(
        account: GoogleAccount,
        person: GooglePhotosPersonCluster
    ): Boolean = runOnPersonPage(
        account = account,
        person = person,
        actionScript = REMOVE_NAME_SCRIPT
    )

    suspend fun hidePersonInMemories(
        account: GoogleAccount,
        person: GooglePhotosPersonCluster
    ): Boolean = runOnPersonPage(
        account = account,
        person = person,
        actionScript = HIDE_PERSON_SCRIPT
    )

    @SuppressLint("SetJavaScriptEnabled")
    private suspend fun runOnPersonPage(
        account: GoogleAccount,
        person: GooglePhotosPersonCluster,
        actionScript: String
    ): Boolean = withContext(Dispatchers.Main) {
        syncCookiesToWebView(account)
        val url = "https://photos.google.com/search/${person.searchToken}"
        var webView: WebView? = null
        try {
            withTimeout(22_000L) {
                var pageFinished = false
                webView = WebView(context.applicationContext).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                    settings.userAgentString = DESKTOP_OR_MOBILE_UA
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean = false
                        override fun onPageFinished(view: WebView?, loadedUrl: String?) {
                            if (loadedUrl?.startsWith("https://photos.google.com") == true) {
                                pageFinished = true
                            }
                        }
                    }
                    layout(0, 0, 1080, 1920)
                    loadUrl(url)
                }

                // Wait for page finish + SPA hydration
                var waitedMs = 0
                while (!pageFinished && waitedMs < 10_000) {
                    delay(200)
                    waitedMs += 200
                }
                delay(900)

                val status = evaluateSuspended(webView, actionScript)
                delay(1_400)
                captureBackCookies(account)
                status == "OK"
            }
        } finally {
            webView?.stopLoading()
            webView?.destroy()
        }
    }

    private fun syncCookiesToWebView(account: GoogleAccount) {
        val cm = CookieManager.getInstance()
        cm.setAcceptCookie(true)
        val exported = webClient.exportCookiesForWebView(account.email)
        exported.forEach { (url, cookies) ->
            for (c in cookies) {
                cm.setCookie(url, c)
            }
        }
        cm.flush()
    }

    private fun captureBackCookies(account: GoogleAccount) {
        val cm = CookieManager.getInstance()
        val urls = listOf("https://photos.google.com/", "https://accounts.google.com/")
        val map = buildMap {
            for (u in urls) {
                val raw = cm.getCookie(u)
                if (!raw.isNullOrBlank()) put(u, raw)
            }
        }
        if (map.isNotEmpty()) {
            webClient.importWebViewCookies(account.email, map)
        }
    }

    private suspend fun evaluateSuspended(webView: WebView?, script: String): String {
        val view = webView ?: return "NO_VIEW"
        for (attempt in 0 until 20) {
            val rawResult = kotlinx.coroutines.suspendCancellableCoroutine<String> { cont ->
                view.evaluateJavascript(script) { value ->
                    if (cont.isActive) {
                        val cleaned = value?.trim('"') ?: ""
                        cont.resumeWith(Result.success(cleaned))
                    }
                }
            }
            if (rawResult == "OK" || rawResult.startsWith("ERR:")) {
                return rawResult
            }
            delay(350)
        }
        return "TIMEOUT"
    }

    private fun buildRenameScript(newName: String): String {
        val quoted = JSONObject.quote(newName.trim())
        return """
        (function() {
          function clickText(labels) {
            var all = document.querySelectorAll('button, [role="button"], [role="menuitem"], [role="combobox"], input');
            for (var i = 0; i < all.length; i++) {
              var el = all[i];
              var txt = ((el.innerText || '') + ' ' + (el.getAttribute('aria-label') || '')).trim().toLowerCase();
              for (var j = 0; j < labels.length; j++) {
                if (txt.indexOf(labels[j].toLowerCase()) >= 0) {
                  el.click();
                  return true;
                }
              }
            }
            return false;
          }
          var inp = document.querySelector('input[type="text"], input[role="combobox"]');
          if (!inp) {
            var opened = clickText(['Add a name', 'Edit name label', 'Edit name']);
            if (!opened) {
              clickText(['More options']);
              setTimeout(function() { clickText(['Edit name label', 'Add a name']); }, 250);
            }
            return 'PENDING';
          }
          var setter = Object.getOwnPropertyDescriptor(window.HTMLInputElement.prototype, 'value').set;
          setter.call(inp, $quoted);
          inp.dispatchEvent(new Event('input', { bubbles: true }));
          inp.dispatchEvent(new Event('change', { bubbles: true }));
          setTimeout(function() {
            if (!clickText(['Done'])) {
              inp.dispatchEvent(new KeyboardEvent('keydown', { key: 'Enter', keyCode: 13, bubbles: true }));
            }
          }, 200);
          return 'OK';
        })();
        """.trimIndent()
    }

    companion object {
        private const val DESKTOP_OR_MOBILE_UA =
            "Mozilla/5.0 (Linux; Android 15; Pixel 9 Pro) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

        private val REMOVE_NAME_SCRIPT = """
        (function() {
          function clickExact(labels) {
            var all = document.querySelectorAll('button, [role="button"], [role="menuitem"]');
            for (var i = 0; i < all.length; i++) {
              var el = all[i];
              var txt = ((el.innerText || '') + ' ' + (el.getAttribute('aria-label') || '')).trim().toLowerCase();
              for (var j = 0; j < labels.length; j++) {
                if (txt.indexOf(labels[j].toLowerCase()) >= 0) { el.click(); return true; }
              }
            }
            return false;
          }
          if (clickExact(['Remove name label', 'Remove name'])) {
            setTimeout(function() { clickExact(['Remove', 'Confirm', 'Done']); }, 300);
            return 'OK';
          }
          clickExact(['More options']);
          return 'PENDING';
        })();
        """.trimIndent()

        private val HIDE_PERSON_SCRIPT = """
        (function() {
          function clickExact(labels) {
            var all = document.querySelectorAll('button, [role="button"], [role="menuitem"]');
            for (var i = 0; i < all.length; i++) {
              var el = all[i];
              var txt = ((el.innerText || '') + ' ' + (el.getAttribute('aria-label') || '')).trim().toLowerCase();
              for (var j = 0; j < labels.length; j++) {
                if (txt.indexOf(labels[j].toLowerCase()) >= 0) { el.click(); return true; }
              }
            }
            return false;
          }
          if (clickExact(['Hide face from memories', 'Hide from memories', 'Hide'])) {
            setTimeout(function() { clickExact(['Hide', 'Show less', 'Done']); }, 300);
            return 'OK';
          }
          clickExact(['More options']);
          return 'PENDING';
        })();
        """.trimIndent()
    }
}
