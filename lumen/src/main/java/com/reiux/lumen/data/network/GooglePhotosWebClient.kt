package com.reiux.lumen.data.network

import android.content.Context
import android.content.SharedPreferences
import com.reiux.lumen.data.model.GoogleAccount
import com.reiux.lumen.util.LumenLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.FormBody
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStream
import java.io.InputStreamReader
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread
import kotlinx.coroutines.runBlocking

class WebSessionAuthRequiredException(
    val email: String,
    message: String = "Connect Google Photos web session for $email"
) : IOException(message)

enum class WebLibrarySource(val code: Int) {
    LIBRARY(1),
    ARCHIVE(2),
    ALL(3)
}

enum class GPhotosVideoQuality(
    val label: String,
    val subtitle: String,
    val formatSuffix: String
) {
    AUTO("Auto", "Balanced speed & clarity (recommended)", "=m22"),
    HD_1080("1080p", "Full HD", "=m37"),
    HD_720("720p", "HD · fast start", "=m22"),
    SD_360("360p", "Data saver", "=m18"),
    ORIGINAL("Original", "Original quality upload", "=dv");

    companion object {
        fun fromLabel(value: String?): GPhotosVideoQuality =
            entries.firstOrNull {
                it.label.equals(value, ignoreCase = true) || it.name.equals(value, ignoreCase = true)
            } ?: AUTO
    }
}

data class GooglePhotosWebItem(
    val mediaKey: String,
    val dedupKey: String,
    val thumbUrl: String,
    val width: Int,
    val height: Int,
    val timestampMs: Long,
    val creationTimestampMs: Long,
    val durationMs: Long?,
    val isFavorite: Boolean,
    val isArchived: Boolean,
    val isLivePhoto: Boolean,
    val geoLocationName: String?,
    val descriptionShort: String?,
    val isOwned: Boolean = true
) {
    val isVideo: Boolean get() = durationMs != null && durationMs > 0L

    fun gridThumbUrl(sizePx: Int = 480): String =
        if (thumbUrl.isBlank()) "" else "$thumbUrl=w$sizePx-h$sizePx-c-no"

    fun previewImageUrl(maxPx: Int = 1920): String =
        if (thumbUrl.isBlank()) "" else "$thumbUrl=w$maxPx-h$maxPx-no"

    fun streamVideoFallbackUrl(): String =
        if (thumbUrl.isBlank()) "" else "$thumbUrl=m22"
}

data class GooglePhotosMemory(
    val memoryKey: String,
    val href: String,
    val title: String,
    val subtitle: String,
    val coverUrl: String,
    val items: List<GooglePhotosWebItem> = emptyList()
)

data class GooglePhotosPersonCluster(
    val clusterMediaKey: String,
    val gaiaId: String? = null,
    val clusterNumericId: String? = null,
    val name: String? = null,
    val faceCropUrl: String = "",
    val searchToken: String = "",
    val isMe: Boolean = false,
    val isHidden: Boolean = false,
    val sortScore: Int = 0
) {
    val isNamed: Boolean get() = !name.isNullOrBlank()
    val displayName: String get() = name?.takeIf { it.isNotBlank() } ?: "Add a name"
}

data class GooglePhotosPersonPage(
    val person: GooglePhotosPersonCluster,
    val items: List<GooglePhotosWebItem>,
    val nextPageId: String?
)

data class GooglePhotosWebAlbum(
    val mediaKey: String,
    val title: String,
    val thumbUrl: String,
    val itemCount: Int,
    val isShared: Boolean,
    val authKey: String? = null
) {
    fun coverThumbUrl(sizePx: Int = 520): String =
        if (thumbUrl.isBlank()) "" else "$thumbUrl=w$sizePx-h$sizePx-c-no"
}

data class GooglePhotosWebPage(
    val items: List<GooglePhotosWebItem>,
    val nextPageId: String?,
    val albumTitle: String? = null
)

data class GooglePhotosAlbumsPage(
    val albums: List<GooglePhotosWebAlbum>,
    val nextPageId: String?
)

data class GooglePhotosQuota(
    val totalUsedBytes: Long,
    val totalAvailableBytes: Long,
    val usedByPhotosBytes: Long
)

data class GooglePhotosItemDetails(
    val mediaKey: String,
    val dedupKey: String,
    val fileName: String?,
    val description: String?,
    val sizeBytes: Long?,
    val width: Int?,
    val height: Int?,
    val timestampMs: Long?,
    val downloadUrl: String?,
    val downloadOriginalUrl: String?,
    val cameraInfo: String?,
    val locationName: String?,
    val durationMs: Long?,
    val isFavorite: Boolean,
    val isArchived: Boolean,
    val albumTitles: List<String>
)

private data class WizGlobalData(
    val email: String,
    val at: String,
    val fSid: String,
    val bl: String,
    val path: String,
    val rapt: String?
)

private class AccountWebCookieJar(
    private val prefs: SharedPreferences,
    private val accountKey: String
) : CookieJar {
    private val lock = Any()
    private var cache: MutableList<Cookie>? = null

    private fun ensureLoaded(): MutableList<Cookie> {
        cache?.let { return it }
        val raw = prefs.getString(accountKey, null)
        val parsed = mutableListOf<Cookie>()
        if (!raw.isNullOrBlank()) {
            runCatching {
                val arr = JSONArray(raw)
                val now = System.currentTimeMillis()
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val expiresAt = obj.optLong("expiresAt", Long.MAX_VALUE)
                    if (expiresAt <= now) continue
                    val builder = Cookie.Builder()
                        .name(obj.optString("name"))
                        .value(obj.optString("value"))
                        .path(obj.optString("path", "/"))
                    val domain = obj.optString("domain")
                    if (obj.optBoolean("hostOnly", false)) builder.hostOnlyDomain(domain) else builder.domain(domain)
                    if (expiresAt != Long.MAX_VALUE) builder.expiresAt(expiresAt)
                    if (obj.optBoolean("secure", false)) builder.secure()
                    if (obj.optBoolean("httpOnly", false)) builder.httpOnly()
                    parsed.add(builder.build())
                }
            }
        }
        cache = parsed
        return parsed
    }

    private fun persistLocked(cookies: List<Cookie>) {
        val arr = JSONArray()
        for (c in cookies) {
            arr.put(
                JSONObject().apply {
                    put("name", c.name)
                    put("value", c.value)
                    put("domain", c.domain)
                    put("path", c.path)
                    put("expiresAt", c.expiresAt)
                    put("secure", c.secure)
                    put("httpOnly", c.httpOnly)
                    put("hostOnly", c.hostOnly)
                }
            )
        }
        prefs.edit().putString(accountKey, arr.toString()).apply()
    }

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        if (cookies.isEmpty()) return
        synchronized(lock) {
            val list = ensureLoaded()
            val now = System.currentTimeMillis()
            for (c in cookies) {
                list.removeAll { it.name == c.name && it.domain == c.domain && it.path == c.path }
                if (c.expiresAt > now) {
                    list.add(c)
                }
            }
            persistLocked(list)
        }
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> = synchronized(lock) {
        val now = System.currentTimeMillis()
        ensureLoaded().filter { it.expiresAt > now && it.matches(url) }
    }

    fun hasSessionCookies(): Boolean = synchronized(lock) {
        val photosUrl = "https://photos.google.com/".toHttpUrlOrNull() ?: return@synchronized false
        loadForRequest(photosUrl).any {
            it.name == "SID" || it.name == "__Secure-1PSID" || it.name == "__Secure-3PSID"
        }
    }

    fun saveRawHeaderCookies(urlString: String, rawCookieHeader: String) {
        val url = urlString.toHttpUrlOrNull() ?: return
        val parsed = rawCookieHeader.split(";")
            .mapNotNull { part ->
                val idx = part.indexOf('=')
                if (idx <= 0) null else {
                    val name = part.substring(0, idx).trim()
                    val value = part.substring(idx + 1).trim()
                    if (name.isEmpty()) null else {
                        val domain = when {
                            url.host.endsWith("googleusercontent.com") -> "googleusercontent.com"
                            url.host.endsWith("google.com") -> "google.com"
                            else -> url.host
                        }
                        Cookie.Builder()
                            .name(name)
                            .value(value)
                            .domain(domain)
                            .path("/")
                            .secure()
                            .build()
                    }
                }
            }
        saveFromResponse(url, parsed)
    }

    fun clear() {
        synchronized(lock) {
            cache = mutableListOf()
            prefs.edit().remove(accountKey).apply()
        }
    }
}

/**
 * Client for Google Photos Website (`photos.google.com/_/PhotosUi/data/batchexecute`) supporting
 * multi-account web session cookies bridged from GMS master tokens or interactive WebView cookies.
 */
class GooglePhotosWebClient(context: Context) {

    private val cookiePrefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(COOKIE_PREFS_NAME, Context.MODE_PRIVATE)
    private val cookieJars = ConcurrentHashMap<String, AccountWebCookieJar>()
    private val httpClients = ConcurrentHashMap<String, OkHttpClient>()
    private val sessions = ConcurrentHashMap<String, WizGlobalData>()
    private val sessionLocks = ConcurrentHashMap<String, Mutex>()
    private val videoSpecs = ConcurrentHashMap<String, VideoStreamSpec>()
    private val proxyLock = Any()
    @Volatile
    private var proxyServer: ServerSocket? = null
    @Volatile
    private var proxyPort: Int = -1
    private val proxyExecutor = Executors.newCachedThreadPool()

    private fun cookieJarFor(email: String): AccountWebCookieJar {
        val key = emailKey(email)
        return cookieJars.computeIfAbsent(key) { AccountWebCookieJar(cookiePrefs, key) }
    }

    fun httpClientFor(email: String): OkHttpClient {
        val key = emailKey(email)
        return httpClients.computeIfAbsent(key) {
            OkHttpClient.Builder()
                .cookieJar(cookieJarFor(email))
                .followRedirects(true)
                .followSslRedirects(true)
                .connectTimeout(25, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS)
                .writeTimeout(60, TimeUnit.SECONDS)
                .build()
        }
    }

    fun cookieHeaderFor(email: String, url: String): String {
        val parsed = url.toHttpUrlOrNull() ?: return ""
        val cookies = cookieJarFor(email).loadForRequest(parsed)
        return cookies.joinToString("; ") { "${it.name}=${it.value}" }
    }

    fun importWebViewCookies(email: String, cookiesByUrl: Map<String, String>) {
        val jar = cookieJarFor(email)
        cookiesByUrl.forEach { (url, header) ->
            jar.saveRawHeaderCookies(url, header)
        }
        sessions.remove(email.lowercase())
    }

    fun exportCookiesForWebView(email: String): Map<String, List<String>> {
        val jar = cookieJarFor(email)
        val result = linkedMapOf<String, MutableList<String>>()
        val targets = listOf(
            "https://photos.google.com/",
            "https://accounts.google.com/",
            "https://www.google.com/"
        )
        for (urlStr in targets) {
            val httpUrl = urlStr.toHttpUrlOrNull() ?: continue
            val cookies = jar.loadForRequest(httpUrl)
            if (cookies.isNotEmpty()) {
                val list = result.getOrPut(urlStr) { mutableListOf() }
                for (c in cookies) {
                    val domainAttr = if (c.hostOnly) "" else "; Domain=${c.domain}"
                    val secAttr = if (c.secure) "; Secure" else ""
                    list.add("${c.name}=${c.value}; Path=${c.path}$domainAttr$secAttr")
                }
            }
        }
        return result
    }

    fun invalidateSession(email: String, clearCookiesToo: Boolean = false) {
        sessions.remove(email.lowercase())
        if (clearCookiesToo) {
            cookieJarFor(email).clear()
        }
    }

    fun clearCachedSessions() {
        sessions.clear()
        videoSpecs.clear()
    }

    private suspend fun ensureSession(account: GoogleAccount, forceRefresh: Boolean = false): WizGlobalData =
        withContext(Dispatchers.IO) {
            val cacheKey = account.email.lowercase()
            if (!forceRefresh) {
                sessions[cacheKey]?.let { return@withContext it }
            }
            val mutex = sessionLocks.computeIfAbsent(cacheKey) { Mutex() }
            mutex.withLock {
                if (!forceRefresh) {
                    sessions[cacheKey]?.let { return@withLock it }
                }
                val jar = cookieJarFor(account.email)
                val client = httpClientFor(account.email)

                if (!forceRefresh && jar.hasSessionCookies()) {
                    try {
                        val existing = fetchWizGlobalData(client, account.email)
                        sessions[cacheKey] = existing
                        return@withLock existing
                    } catch (e: WebSessionAuthRequiredException) {
                        LumenLogger.d(TAG, "Saved web cookies expired for ${account.email}, refreshing...")
                    } catch (e: Exception) {
                        LumenLogger.w(TAG) { "Failed loading Photos page with saved cookies: ${e.message}" }
                    }
                }

                // Attempt automatic web session bridge from the account's masterToken via Google weblogin
                if (account.masterToken.isNotBlank()) {
                    val bridged = runCatching { bridgeWebSessionViaMasterToken(account, client) }
                        .onFailure { LumenLogger.w(TAG) { "Weblogin bridge failed for ${account.email}: ${it.message}" } }
                        .getOrNull()
                    if (bridged != null) {
                        sessions[cacheKey] = bridged
                        return@withLock bridged
                    }
                }

                throw WebSessionAuthRequiredException(account.email)
            }
        }

    private fun bridgeWebSessionViaMasterToken(account: GoogleAccount, webClient: OkHttpClient): WizGlobalData {
        val authClient = webClient.newBuilder()
            .followRedirects(false)
            .followSslRedirects(false)
            .build()
        val formBody = FormBody.Builder()
            .add("accountType", "HOSTED_OR_GOOGLE")
            .add("Email", account.email)
            .add("Token", account.masterToken)
            .add("androidId", account.androidId.ifEmpty { "0000000000000000" })
            .add("service", "weblogin:continue=https://photos.google.com/")
            .add("source", "android")
            .add("app", GoogleAuthClient.GOOGLE_PHOTOS_PKG)
            .add("callerPkg", GoogleAuthClient.GOOGLE_PHOTOS_PKG)
            .add("callerSig", GoogleAuthClient.GOOGLE_PHOTOS_SIG)
            .add("client_sig", GoogleAuthClient.GOOGLE_PHOTOS_SIG)
            .add("google_play_services_version", "240913000")
            .build()

        val authReq = Request.Builder()
            .url(GoogleAuthClient.AUTH_ENDPOINT)
            .post(formBody)
            .header("Content-Type", "application/x-www-form-urlencoded")
            .header("User-Agent", "GoogleAuth/1.4 (Pixel XL PQ2A.190205.001)")
            .build()

        val authResp = authClient.newCall(authReq).execute().use { resp ->
            resp.body?.string().orEmpty()
        }
        val kv = mutableMapOf<String, String>()
        for (line in authResp.lines()) {
            val idx = line.indexOf('=')
            if (idx > 0) kv[line.substring(0, idx).trim()] = line.substring(idx + 1).trim()
        }
        val mergeUrl = kv["Auth"]
        if (mergeUrl.isNullOrBlank() || (!mergeUrl.startsWith("https://") && !mergeUrl.startsWith("http://"))) {
            throw WebSessionAuthRequiredException(account.email, kv["Error"] ?: "Weblogin required")
        }

        // Follow MergeSession into photos.google.com so cookies land in this account's jar
        val mergeReq = Request.Builder()
            .url(mergeUrl)
            .get()
            .header("User-Agent", WEB_USER_AGENT)
            .build()
        val finalHtml = webClient.newCall(mergeReq).execute().use { resp ->
            val finalUrl = resp.request.url.toString()
            if (!finalUrl.startsWith("https://photos.google.com")) {
                throw WebSessionAuthRequiredException(account.email, "Redirected to sign-in")
            }
            resp.body?.string().orEmpty()
        }
        return parseWizGlobalData(finalHtml, account.email)
            ?: fetchWizGlobalData(webClient, account.email)
    }

    private fun fetchWizGlobalData(client: OkHttpClient, expectedEmail: String): WizGlobalData {
        val req = Request.Builder()
            .url(PHOTOS_WEB_HOME)
            .get()
            .header("User-Agent", WEB_USER_AGENT)
            .header("Accept", "text/html,application/xhtml+xml")
            .build()
        val (finalUrl, html) = client.newCall(req).execute().use { resp ->
            resp.request.url.toString() to resp.body?.string().orEmpty()
        }
        if (!finalUrl.startsWith("https://photos.google.com") || finalUrl.contains("accounts.google.com")) {
            throw WebSessionAuthRequiredException(expectedEmail)
        }
        return parseWizGlobalData(html, expectedEmail)
            ?: throw WebSessionAuthRequiredException(expectedEmail)
    }

    private fun parseWizGlobalData(html: String, expectedEmail: String): WizGlobalData? {
        val markerIdx = html.indexOf("WIZ_global_data")
        if (markerIdx < 0) return null
        val braceStart = html.indexOf('{', markerIdx)
        if (braceStart < 0) return null
        var depth = 0
        var inString = false
        var escaped = false
        var end = -1
        for (i in braceStart until minOf(html.length, braceStart + 65_536)) {
            val ch = html[i]
            if (escaped) {
                escaped = false
                continue
            }
            if (ch == '\\') {
                if (inString) escaped = true
                continue
            }
            if (ch == '"') {
                inString = !inString
                continue
            }
            if (!inString) {
                if (ch == '{') depth++
                else if (ch == '}') {
                    depth--
                    if (depth == 0) {
                        end = i + 1
                        break
                    }
                }
            }
        }
        if (end <= braceStart) return null
        return runCatching {
            val json = JSONObject(html.substring(braceStart, end))
            val at = json.optString("SNlM0e")
            val fSid = json.optString("FdrFJe")
            val bl = json.optString("cfb2h")
            val path = json.optString("eptZe", "/_/PhotosUi/").ifBlank { "/_/PhotosUi/" }
            val pageEmail = json.optString("oPEP7c", expectedEmail)
            val rapt = json.optString("Dbw5Ud").takeIf { it.isNotBlank() && it != "null" }
            if (at.isBlank() || fSid.isBlank() || bl.isBlank()) return@runCatching null
            WizGlobalData(
                email = pageEmail,
                at = at,
                fSid = fSid,
                bl = bl,
                path = if (path.endsWith("/")) path else "$path/",
                rapt = rapt
            )
        }.getOrNull()
    }

    private suspend fun executeRpc(
        account: GoogleAccount,
        rpcId: String,
        payloadArray: JSONArray
    ): Any? = withContext(Dispatchers.IO) {
        var session = ensureSession(account, forceRefresh = false)
        for (attempt in 0..1) {
            try {
                val client = httpClientFor(account.email)
                val innerTuple = JSONArray().apply {
                    put(rpcId)
                    put(payloadArray.toString())
                    put(JSONObject.NULL)
                    put("generic")
                }
                val outerBatch = JSONArray().apply {
                    put(JSONArray().apply { put(innerTuple) })
                }

                val bodyString = "f.req=${enc(outerBatch.toString())}&at=${enc(session.at)}&"
                val queryBuilder = StringBuilder()
                    .append("rpcids=").append(enc(rpcId))
                    .append("&source-path=").append(enc("/"))
                    .append("&f.sid=").append(enc(session.fSid))
                    .append("&bl=").append(enc(session.bl))
                    .append("&pageId=none&rt=c")
                session.rapt?.let { queryBuilder.append("&rapt=").append(enc(it)) }

                val url = "https://photos.google.com${session.path}data/batchexecute?$queryBuilder"
                val req = Request.Builder()
                    .url(url)
                    .post(bodyString.toRequestBody("application/x-www-form-urlencoded;charset=UTF-8".toMediaType()))
                    .header("User-Agent", WEB_USER_AGENT)
                    .header("Origin", "https://photos.google.com")
                    .header("Referer", PHOTOS_WEB_HOME)
                    .build()

                val respText = client.newCall(req).execute().use { resp ->
                    if (resp.code == 401 || resp.code == 403) {
                        throw SessionExpiredException("HTTP ${resp.code}")
                    }
                    if (!resp.isSuccessful) {
                        throw IOException("Google Photos RPC $rpcId failed: HTTP ${resp.code}")
                    }
                    resp.body?.string().orEmpty()
                }

                val wrbLine = respText.lines().firstOrNull { it.contains("wrb.fr") }
                    ?: throw SessionExpiredException("Missing wrb.fr envelope for $rpcId")
                val arr = JSONArray(wrbLine)
                val envelope = arr.optJSONArray(0) ?: throw IOException("Malformed envelope for $rpcId")
                val payloadJsonStr = envelope.optString(2, "")
                if (payloadJsonStr.isBlank() || payloadJsonStr == "null") {
                    val errStatus = envelope.opt(5)
                    val code = (errStatus as? JSONArray)?.optInt(0) ?: (errStatus as? Number)?.toInt()
                    if (code != null) {
                        throw IOException("Google Photos returned error $code for $rpcId")
                    }
                    return@withContext null
                }
                return@withContext org.json.JSONTokener(payloadJsonStr).nextValue()
            } catch (e: SessionExpiredException) {
                if (attempt == 0) {
                    session = ensureSession(account, forceRefresh = true)
                    continue
                }
                throw WebSessionAuthRequiredException(account.email, e.message ?: "Session expired")
            }
        }
        null
    }

    suspend fun getLibraryTimeline(
        account: GoogleAccount,
        pageId: String? = null,
        source: WebLibrarySource = WebLibrarySource.LIBRARY,
        pageSize: Int = 200
    ): GooglePhotosWebPage {
        val payload = JSONArray().apply {
            put(pageId ?: JSONObject.NULL)
            put(JSONObject.NULL)
            put(pageSize)
            put(JSONObject.NULL)
            put(1)
            put(source.code)
        }
        val data = executeRpc(account, "lcxiM", payload) as? JSONArray
            ?: return GooglePhotosWebPage(emptyList(), null)
        val rawItems = data.optJSONArray(0)
        val next = data.optString(1).takeIf { it.isNotBlank() && it != "null" }
        return GooglePhotosWebPage(
            items = parseItemList(rawItems),
            nextPageId = next
        )
    }

    suspend fun searchMedia(
        account: GoogleAccount,
        query: String,
        pageId: String? = null
    ): GooglePhotosWebPage {
        val payload = JSONArray().apply {
            put(query)
            put(JSONObject.NULL)
            put(pageId ?: JSONObject.NULL)
        }
        val data = executeRpc(account, "EzkLib", payload) as? JSONArray
            ?: return GooglePhotosWebPage(emptyList(), null)
        return parseGenericPage(data)
    }

    suspend fun getFavorites(account: GoogleAccount, pageId: String? = null): GooglePhotosWebPage {
        val payload = JSONArray().apply {
            put("Favorites")
            put(JSONArray().apply {
                put(JSONArray().apply {
                    put(5)
                    put("8")
                    put(0)
                    put(9)
                })
            })
            put(pageId ?: JSONObject.NULL)
        }
        val data = executeRpc(account, "EzkLib", payload) as? JSONArray
            ?: return GooglePhotosWebPage(emptyList(), null)
        return parseGenericPage(data)
    }

    suspend fun getRecentlyAdded(account: GoogleAccount, pageId: String? = null): GooglePhotosWebPage {
        val payload = JSONArray().apply {
            put("")
            put(JSONArray().apply {
                put(JSONArray().apply {
                    put(4)
                    put("ra")
                    put(0)
                    put(0)
                })
            })
            put(pageId ?: JSONObject.NULL)
        }
        val data = executeRpc(account, "EzkLib", payload) as? JSONArray
            ?: return GooglePhotosWebPage(emptyList(), null)
        return parseGenericPage(data)
    }

    suspend fun getTrash(account: GoogleAccount, pageId: String? = null): GooglePhotosWebPage {
        val payload = JSONArray().apply { put(pageId ?: JSONObject.NULL) }
        val data = executeRpc(account, "zy0IHe", payload) as? JSONArray
            ?: return GooglePhotosWebPage(emptyList(), null)
        return parseGenericPage(data)
    }

    suspend fun getAlbums(
        account: GoogleAccount,
        pageId: String? = null,
        pageSize: Int = 100
    ): GooglePhotosAlbumsPage {
        val payload = JSONArray().apply {
            put(pageId ?: JSONObject.NULL)
            put(JSONObject.NULL)
            put(JSONObject.NULL)
            put(JSONObject.NULL)
            put(1)
            put(JSONObject.NULL)
            put(JSONObject.NULL)
            put(pageSize)
            put(JSONArray().apply { put(2) })
            put(5)
        }
        val data = executeRpc(account, "Z5xsfc", payload) as? JSONArray
            ?: return GooglePhotosAlbumsPage(emptyList(), null)
        val rawAlbums = data.optJSONArray(0)
        val next = data.optString(1).takeIf { it.isNotBlank() && it != "null" }
        val list = mutableListOf<GooglePhotosWebAlbum>()
        if (rawAlbums != null) {
            for (i in 0 until rawAlbums.length()) {
                val entry = rawAlbums.optJSONArray(i) ?: continue
                val key = entry.optString(0).takeIf { it.isNotBlank() && it != "null" } ?: continue
                val thumb = entry.optJSONArray(1)?.optString(0).orEmpty()
                val ext = findExtMap(entry)
                val albumMeta = ext?.optJSONArray("72930366")
                val title = albumMeta?.optString(1)?.takeIf { it.isNotBlank() && it != "null" } ?: "Untitled Album"
                val count = albumMeta?.optInt(3, 0) ?: 0
                val shared = albumMeta?.optBoolean(4, false) ?: false
                val authKey = albumMeta?.optString(5)?.takeIf { it.isNotBlank() && it != "null" }
                list.add(
                    GooglePhotosWebAlbum(
                        mediaKey = key,
                        title = title,
                        thumbUrl = thumb,
                        itemCount = count,
                        isShared = shared,
                        authKey = authKey
                    )
                )
            }
        }
        return GooglePhotosAlbumsPage(list, next)
    }

    suspend fun getAlbumItems(
        account: GoogleAccount,
        albumMediaKey: String,
        pageId: String? = null,
        authKey: String? = null
    ): GooglePhotosWebPage {
        val payload = JSONArray().apply {
            put(albumMediaKey)
            put(pageId ?: JSONObject.NULL)
            put(JSONObject.NULL)
            put(authKey ?: JSONObject.NULL)
        }
        val data = executeRpc(account, "snAcKc", payload) as? JSONArray
            ?: return GooglePhotosWebPage(emptyList(), null)
        val rawItems = data.optJSONArray(1)
        val next = data.optString(2).takeIf { it.isNotBlank() && it != "null" }
        val albumTitle = data.optJSONArray(3)?.optString(1)?.takeIf { it.isNotBlank() && it != "null" }
        return GooglePhotosWebPage(
            items = parseItemList(rawItems),
            nextPageId = next,
            albumTitle = albumTitle
        )
    }

    suspend fun getItemDetails(
        account: GoogleAccount,
        mediaKey: String,
        albumMediaKey: String? = null,
        authKey: String? = null
    ): GooglePhotosItemDetails? {
        val basicPayload = JSONArray().apply {
            put(mediaKey)
            put(JSONObject.NULL)
            put(authKey ?: JSONObject.NULL)
            put(JSONObject.NULL)
            put(albumMediaKey ?: JSONObject.NULL)
        }
        val basic = executeRpc(account, "VrseUb", basicPayload) as? JSONArray
        val ext = runCatching {
            val extPayload = JSONArray().apply {
                put(mediaKey)
                put(1)
                put(authKey ?: JSONObject.NULL)
                put(JSONObject.NULL)
                put(1)
            }
            executeRpc(account, "fDcn4b", extPayload) as? JSONArray
        }.getOrNull()

        val row = basic?.optJSONArray(0)
        val extRow = ext?.optJSONArray(0)
        val extMap = findExtMap(row)

        val resolvedKey = row?.optString(0)?.takeIf { it.isNotBlank() } ?: extRow?.optString(0) ?: return null
        val dedup = row?.optString(3)?.takeIf { it.isNotBlank() } ?: extRow?.optString(11).orEmpty()
        val downloadUrl = basic?.optString(1)?.takeIf { it.isNotBlank() && it != "null" }
        val downloadOriginalUrl = basic?.optString(7)?.takeIf { it.isNotBlank() && it != "null" }
        val fileName = extRow?.optString(2)?.takeIf { it.isNotBlank() && it != "null" }
        val desc = extRow?.optString(1)?.takeIf { it.isNotBlank() && it != "null" }
            ?: basic?.optString(10)?.takeIf { it.isNotBlank() && it != "null" }
        val sizeBytes = extRow?.optLong(5, -1L)?.takeIf { it > 0L }
        val width = row?.optJSONArray(1)?.optInt(1)?.takeIf { it > 0 } ?: extRow?.optInt(6)?.takeIf { it > 0 }
        val height = row?.optJSONArray(1)?.optInt(2)?.takeIf { it > 0 } ?: extRow?.optInt(7)?.takeIf { it > 0 }
        val ts = row?.optLong(2, 0L)?.takeIf { it > 0L } ?: extRow?.optLong(3, 0L)?.takeIf { it > 0L }
        val durationMs = extMap?.optJSONArray("76647426")?.optLong(0, -1L)?.takeIf { it > 0L }
        val isFav = extMap?.optJSONArray("163238866")?.optBoolean(0, false) ?: false
        val isArchived = row?.optBoolean(13, false) ?: false

        val locationName = extRow?.optJSONArray(13)?.optJSONArray(2)?.optJSONArray(0)?.optJSONArray(1)?.optJSONArray(0)?.optString(0)
            ?.takeIf { it.isNotBlank() && it != "null" }
        val cameraParts = mutableListOf<String>()
        val camArr = extRow?.optJSONArray(23)
        if (camArr != null) {
            for (i in 0 until minOf(camArr.length(), 4)) {
                val part = camArr.optString(i)?.takeIf { it.isNotBlank() && it != "null" }
                if (part != null) cameraParts.add(part)
            }
        }
        val albums = mutableListOf<String>()
        val albumArr = extRow?.optJSONArray(19)
        if (albumArr != null) {
            for (i in 0 until albumArr.length()) {
                val aEntry = albumArr.optJSONArray(i) ?: continue
                val title = findExtMap(aEntry)?.optJSONArray("72930366")?.optString(1)
                if (!title.isNullOrBlank() && title != "null") albums.add(title)
            }
        }

        return GooglePhotosItemDetails(
            mediaKey = resolvedKey,
            dedupKey = dedup,
            fileName = fileName,
            description = desc,
            sizeBytes = sizeBytes,
            width = width,
            height = height,
            timestampMs = ts,
            downloadUrl = downloadUrl,
            downloadOriginalUrl = downloadOriginalUrl,
            cameraInfo = cameraParts.joinToString(" · ").ifBlank { null },
            locationName = locationName,
            durationMs = durationMs,
            isFavorite = isFav,
            isArchived = isArchived,
            albumTitles = albums
        )
    }

    suspend fun getStorageQuota(account: GoogleAccount): GooglePhotosQuota? {
        val data = executeRpc(account, "EzwWhf", JSONArray()) as? JSONArray ?: return null
        val qArr = data.optJSONArray(6) ?: return null
        val used = qArr.optLong(0, -1L)
        val avail = qArr.optLong(1, -1L)
        val photos = qArr.optLong(3, 0L)
        if (used < 0L || avail <= 0L) return null
        return GooglePhotosQuota(used, avail, photos)
    }

    suspend fun setFavorite(account: GoogleAccount, dedupKeys: List<String>, favorite: Boolean) {
        if (dedupKeys.isEmpty()) return
        val mapped = JSONArray().apply {
            dedupKeys.forEach { key ->
                put(JSONArray().apply {
                    put(JSONObject.NULL)
                    put(key)
                })
            }
        }
        val payload = JSONArray().apply {
            put(mapped)
            put(JSONArray().apply { put(if (favorite) 1 else 2) })
        }
        executeRpc(account, "Ftfh0", payload)
    }

    suspend fun setArchive(account: GoogleAccount, dedupKeys: List<String>, archived: Boolean) {
        if (dedupKeys.isEmpty()) return
        val mapped = JSONArray().apply {
            dedupKeys.forEach { key ->
                put(JSONArray().apply {
                    put(JSONObject.NULL)
                    put(JSONArray().apply { put(if (archived) 1 else 2) })
                    put(JSONArray().apply {
                        put(JSONObject.NULL)
                        put(key)
                    })
                })
            }
        }
        val payload = JSONArray().apply {
            put(mapped)
            put(JSONObject.NULL)
            put(1)
        }
        executeRpc(account, "w7TP3c", payload)
    }

    suspend fun moveToTrash(account: GoogleAccount, dedupKeys: List<String>) {
        if (dedupKeys.isEmpty()) return
        val payload = JSONArray().apply {
            put(JSONObject.NULL)
            put(1)
            put(JSONArray(dedupKeys))
            put(3)
        }
        executeRpc(account, "XwAOJf", payload)
    }

    suspend fun restoreFromTrash(account: GoogleAccount, dedupKeys: List<String>) {
        if (dedupKeys.isEmpty()) return
        val payload = JSONArray().apply {
            put(JSONObject.NULL)
            put(3)
            put(JSONArray(dedupKeys))
            put(2)
        }
        executeRpc(account, "XwAOJf", payload)
    }

    /**
     * Permanently deletes trashed items from Google Photos Trash (`XwAOJf` mode `2`),
     * falling back cleanly if the backend expects source flag `3` instead of `2`.
     */
    suspend fun permanentlyDeleteFromTrash(account: GoogleAccount, dedupKeys: List<String>) {
        if (dedupKeys.isEmpty()) return
        val primary = JSONArray().apply {
            put(JSONObject.NULL)
            put(2)
            put(JSONArray(dedupKeys))
            put(2)
        }
        try {
            executeRpc(account, "XwAOJf", primary)
        } catch (t: Throwable) {
            if (t is WebSessionAuthRequiredException) throw t
            val fallback = JSONArray().apply {
                put(JSONObject.NULL)
                put(2)
                put(JSONArray(dedupKeys))
                put(3)
            }
            executeRpc(account, "XwAOJf", fallback)
        }
    }

    /** Warms session & connection pool asynchronously so the first video plays immediately. */
    suspend fun warmupConnection(account: GoogleAccount) = withContext(Dispatchers.IO) {
        runCatching { ensureSession(account) }
        val client = httpClientFor(account.email)
        val req = Request.Builder()
            .url("https://lh3.googleusercontent.com/")
            .head()
            .header("User-Agent", WEB_USER_AGENT)
            .build()
        runCatching { client.newCall(req).execute().close() }
    }

    /**
     * Returns direct progressive MP4 stream URLs ordered by [quality] with ZERO blocking RPC/probe latency,
     * matching Google Photos Web instant playback behavior.
     */
    fun buildFastVideoStreamUrls(
        item: GooglePhotosWebItem,
        quality: GPhotosVideoQuality
    ): List<String> {
        if (item.thumbUrl.isBlank()) return emptyList()
        val orderedSuffixes = when (quality) {
            GPhotosVideoQuality.AUTO -> listOf("=m22", "=m18", "=m37", "=dv")
            GPhotosVideoQuality.HD_1080 -> listOf("=m37", "=m22", "=m18", "=dv")
            GPhotosVideoQuality.HD_720 -> listOf("=m22", "=m18", "=m37", "=dv")
            GPhotosVideoQuality.SD_360 -> listOf("=m18", "=m22", "=m37", "=dv")
            GPhotosVideoQuality.ORIGINAL -> listOf("=dv", "=m37", "=m22", "=m18")
        }
        return orderedSuffixes.map { suffix -> "${item.thumbUrl}$suffix" }
    }

    suspend fun resolveFallbackVideoUrls(
        account: GoogleAccount,
        item: GooglePhotosWebItem,
        quality: GPhotosVideoQuality = GPhotosVideoQuality.AUTO,
        forceRefresh: Boolean = false
    ): List<String> = withContext(Dispatchers.IO) {
        runCatching { ensureSession(account, forceRefresh = forceRefresh) }
        val client = httpClientFor(account.email)
        val details = runCatching { getItemDetails(account, item.mediaKey) }.getOrNull()
        val list = linkedSetOf<String>()
        if (quality == GPhotosVideoQuality.ORIGINAL) {
            details?.downloadOriginalUrl?.takeIf { it.isNotBlank() }?.let(list::add)
            details?.downloadUrl?.takeIf { it.isNotBlank() }?.let(list::add)
        } else {
            list.addAll(buildFastVideoStreamUrls(item, quality))
            details?.downloadUrl?.takeIf { it.isNotBlank() }?.let(list::add)
            details?.downloadOriginalUrl?.takeIf { it.isNotBlank() }?.let(list::add)
        }
        if (list.isEmpty()) {
            val scraped = runCatching { scrapeVideoUrlsFromPhotoPage(client, item.mediaKey) }
                .getOrDefault(emptyList())
            list.addAll(scraped)
        }
        list.toList()
    }

    suspend fun resolveDirectVideoUrl(
        account: GoogleAccount,
        item: GooglePhotosWebItem,
        forceRefresh: Boolean = false
    ): String? = withContext(Dispatchers.IO) {
        if (forceRefresh) {
            videoSpecs.entries.removeIf { it.value.mediaKey == item.mediaKey }
        }
        runCatching { ensureSession(account, forceRefresh = forceRefresh) }
        val client = httpClientFor(account.email)
        val details = runCatching { getItemDetails(account, item.mediaKey) }.getOrNull()
        val candidates = linkedSetOf<String>().apply {
            details?.downloadUrl?.takeIf { it.isNotBlank() }?.let(::add)
            details?.downloadOriginalUrl?.takeIf { it.isNotBlank() }?.let(::add)
            if (item.thumbUrl.isNotBlank()) {
                add("${item.thumbUrl}=m22")
                add("${item.thumbUrl}=m18")
                add("${item.thumbUrl}=m37")
                add("${item.thumbUrl}=dv")
            }
        }
        probeFirstPlayableVideo(client, candidates)?.let { return@withContext it }

        val htmlCandidates = runCatching { scrapeVideoUrlsFromPhotoPage(client, item.mediaKey) }
            .getOrDefault(emptyList())
        probeFirstPlayableVideo(client, htmlCandidates)?.let { return@withContext it }
        null
    }

    private fun probeFirstPlayableVideo(client: OkHttpClient, candidates: Collection<String>): String? {
        for (candidate in candidates) {
            if (candidate.isBlank()) continue
            val req = Request.Builder()
                .url(candidate)
                .get()
                .header("User-Agent", WEB_USER_AGENT)
                .header("Referer", PHOTOS_WEB_HOME)
                .header("Range", "bytes=0-1023")
                .build()
            val ok = runCatching {
                client.newCall(req).execute().use { resp ->
                    val ct = resp.header("Content-Type").orEmpty().lowercase()
                    val isVideoStream = resp.isSuccessful && (
                        ct.startsWith("video/") ||
                            ct.contains("octet-stream") ||
                            ct.contains("mp4") ||
                            ct.contains("webm") ||
                            ct.contains("quicktime") ||
                            ct.contains("matroska")
                        )
                    if (isVideoStream) {
                        resp.request.url.toString()
                    } else null
                }
            }.getOrNull()
            if (ok != null) return ok
        }
        return null
    }

    private fun scrapeVideoUrlsFromPhotoPage(client: OkHttpClient, mediaKey: String): List<String> {
        val req = Request.Builder()
            .url("https://photos.google.com/photo/$mediaKey")
            .get()
            .header("User-Agent", WEB_USER_AGENT)
            .build()
        val html = client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) "" else resp.body?.string().orEmpty()
        }
        if (html.isBlank()) return emptyList()
        val found = linkedSetOf<String>()
        val regex = Regex("""https://video-downloads\.googleusercontent\.com/[^"'\s\\<>]+""")
        regex.findAll(html).forEach { m ->
            found.add(m.value.replace("\\u003d", "=").replace("\\u0026", "&"))
        }
        return found.toList()
    }

    suspend fun prepareLocalVideoStreamUrl(
        account: GoogleAccount,
        item: GooglePhotosWebItem
    ): String = withContext(Dispatchers.IO) {
        runCatching { ensureSession(account) }
        val port = ensureVideoProxyStarted()
        val token = UUID.randomUUID().toString().replace("-", "")
        if (videoSpecs.size > 32) {
            val oldest = videoSpecs.keys.take(videoSpecs.size - 24)
            oldest.forEach { videoSpecs.remove(it) }
        }
        val baseCandidates = buildList {
            if (item.thumbUrl.isNotBlank()) {
                add("${item.thumbUrl}=m22")
                add("${item.thumbUrl}=m37")
                add("${item.thumbUrl}=m18")
                add("${item.thumbUrl}=dv")
            }
        }
        videoSpecs[token] = VideoStreamSpec(
            account = account,
            mediaKey = item.mediaKey,
            candidates = baseCandidates
        )
        "http://127.0.0.1:$port/video/$token"
    }

    private fun ensureVideoProxyStarted(): Int {
        if (proxyPort > 0 && proxyServer?.isClosed == false) return proxyPort
        synchronized(proxyLock) {
            if (proxyPort > 0 && proxyServer?.isClosed == false) return proxyPort
            val loopback = InetAddress.getByAddress(byteArrayOf(127, 0, 0, 1))
            val server = ServerSocket(0, 16, loopback)
            proxyServer = server
            proxyPort = server.localPort
            thread(isDaemon = true, name = "gphotos-video-proxy") {
                while (!server.isClosed) {
                    val client = try {
                        server.accept()
                    } catch (_: Throwable) {
                        break
                    }
                    proxyExecutor.execute { handleVideoProxyConnection(client) }
                }
            }
            return proxyPort
        }
    }

    private fun handleVideoProxyConnection(socket: Socket) {
        socket.use { sock ->
            runCatching {
                sock.soTimeout = 30_000
                val reader = BufferedReader(InputStreamReader(sock.getInputStream(), StandardCharsets.US_ASCII))
                val requestLine = reader.readLine() ?: return
                val parts = requestLine.split(" ")
                val method = parts.getOrNull(0)?.uppercase() ?: "GET"
                val path = parts.getOrNull(1).orEmpty().substringBefore('?')
                var rangeHeader: String? = null
                while (true) {
                    val line = reader.readLine() ?: break
                    if (line.isEmpty()) break
                    if (line.startsWith("Range:", ignoreCase = true)) {
                        rangeHeader = line.substringAfter(':').trim()
                    }
                }
                val token = path.removePrefix("/video/").trim()
                val spec = videoSpecs[token]
                if (spec == null || token.isBlank()) {
                    sock.getOutputStream().write("HTTP/1.1 404 Not Found\r\nConnection: close\r\n\r\n".toByteArray())
                    return
                }
                val client = httpClientFor(spec.account.email)
                val urlsToTry = resolveCandidateUrlsLocked(spec)
                var chosenResponse: okhttp3.Response? = null
                var chosenUrl: String? = null
                for (candidate in urlsToTry) {
                    val reqBuilder = Request.Builder()
                        .url(candidate)
                        .header("User-Agent", WEB_USER_AGENT)
                        .header("Referer", PHOTOS_WEB_HOME)
                    if (!rangeHeader.isNullOrBlank()) {
                        reqBuilder.header("Range", rangeHeader)
                    }
                    val req = if (method == "HEAD") reqBuilder.head().build() else reqBuilder.get().build()
                    val resp = runCatching { client.newCall(req).execute() }.getOrNull() ?: continue
                    val ct = resp.header("Content-Type").orEmpty().lowercase()
                    val validMedia = resp.isSuccessful &&
                        !ct.startsWith("text/html") &&
                        !ct.startsWith("text/plain") &&
                        !ct.startsWith("image/")
                    if (validMedia) {
                        chosenResponse = resp
                        chosenUrl = candidate
                        break
                    } else {
                        resp.close()
                    }
                }
                val resp = chosenResponse
                if (resp == null) {
                    sock.getOutputStream().write("HTTP/1.1 502 Bad Gateway\r\nConnection: close\r\n\r\n".toByteArray())
                    return
                }
                if (chosenUrl != null && spec.resolvedUrl != chosenUrl) {
                    spec.resolvedUrl = chosenUrl
                }
                resp.use { r ->
                    val statusLine = if (r.code == 206) "HTTP/1.1 206 Partial Content" else "HTTP/1.1 ${r.code} ${r.message.ifBlank { "OK" }}"
                    val headers = StringBuilder(statusLine).append("\r\n")
                    val contentType = r.header("Content-Type")?.takeIf { it.isNotBlank() && it != "application/octet-stream" } ?: "video/mp4"
                    headers.append("Content-Type: ").append(contentType).append("\r\n")
                    r.header("Content-Length")?.let { headers.append("Content-Length: ").append(it).append("\r\n") }
                    r.header("Content-Range")?.let { headers.append("Content-Range: ").append(it).append("\r\n") }
                    headers.append("Accept-Ranges: ").append(r.header("Accept-Ranges") ?: "bytes").append("\r\n")
                    headers.append("Connection: close\r\n\r\n")
                    val out = sock.getOutputStream()
                    out.write(headers.toString().toByteArray(StandardCharsets.US_ASCII))
                    if (method != "HEAD") {
                        r.body?.byteStream()?.use { input ->
                            val buf = ByteArray(16 * 1024)
                            while (true) {
                                val read = input.read(buf)
                                if (read == -1) break
                                out.write(buf, 0, read)
                            }
                            out.flush()
                        }
                    }
                }
            }
        }
    }

    private fun resolveCandidateUrlsLocked(spec: VideoStreamSpec): List<String> {
        spec.resolvedUrl?.let { return listOf(it) }
        val details = runCatching {
            runBlocking { getItemDetails(spec.account, spec.mediaKey) }
        }.getOrNull()
        val combined = linkedSetOf<String>()
        details?.downloadUrl?.takeIf { it.isNotBlank() }?.let { combined.add(it) }
        details?.downloadOriginalUrl?.takeIf { it.isNotBlank() }?.let { combined.add(it) }
        combined.addAll(spec.candidates)
        return combined.toList()
    }

    suspend fun <T> openAuthenticatedStream(
        account: GoogleAccount,
        url: String,
        block: (InputStream, String?, Long) -> T
    ): T = withContext(Dispatchers.IO) {
        val client = httpClientFor(account.email)
        val req = Request.Builder()
            .url(url)
            .get()
            .header("User-Agent", WEB_USER_AGENT)
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IOException("Download failed: HTTP ${resp.code}")
            val body = resp.body ?: throw IOException("Empty response body")
            val mime = body.contentType()?.toString()
            block(body.byteStream(), mime, body.contentLength())
        }
    }

    /**
     * Fetches Google Photos' live Memories / Highlights directly from `https://photos.google.com/`
     * (Featured carousel `AF_initDataCallback` / SSR anchors + `l5andd` inline grid memories).
     * Automatically mirrors Google Photos additions and expirations on each sync.
     */
    suspend fun getLiveMemories(account: GoogleAccount): List<GooglePhotosMemory> = withContext(Dispatchers.IO) {
        ensureSession(account)
        val html = fetchAuthenticatedHtml(account, PHOTOS_WEB_HOME)
        val out = linkedMapOf<String, GooglePhotosMemory>()

        // 1. Parse Featured Memories anchors if present in HTML SSR
        val anchorRegex = Regex(
            """href=["'](\./memory/(?:featured|grid)/[^"']+)["'][^>]*>(.*?)</a>""",
            setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
        )
        for (match in anchorRegex.findAll(html)) {
            val href = match.groupValues[1]
            val body = match.groupValues[2]
            val key = href.substringAfterLast('/').substringBefore('?')
            if (!key.startsWith("AF1Qip")) continue
            val cover = Regex("""https://(?:photos\.fife\.usercontent\.google\.com|lh3\.googleusercontent\.com)/pw/[^"'\s)]+""")
                .find(body)?.value
                ?.substringBefore('=')
                ?.let { "$it=w640-h460-p-k-rw-no" }
                .orEmpty()
            val title = Regex("""class=["'][^"']*oedbUb[^"']*["'][^>]*>(.*?)</div>""", RegexOption.DOT_MATCHES_ALL)
                .find(body)?.groupValues?.get(1)?.replace(Regex("<[^>]+>"), "")?.trim()
                ?: ""
            val subtitle = Regex("""class=["'][^"']*Izbc5[^"']*["'][^>]*>(.*?)</div>""", RegexOption.DOT_MATCHES_ALL)
                .find(body)?.groupValues?.get(1)?.replace(Regex("<[^>]+>"), "")?.trim()
                ?: ""
            if (cover.isNotBlank() || title.isNotBlank()) {
                out[key] = GooglePhotosMemory(
                    memoryKey = key,
                    href = href,
                    title = title.ifBlank { subtitle.ifBlank { "Memory" } },
                    subtitle = if (title.isBlank()) "" else subtitle,
                    coverUrl = cover
                )
            }
        }

        // 2. Scan AF_initDataCallback blocks for Featured & Grid memory payloads
        val callbacks = extractAfInitDataCallbacks(html)
        for (root in callbacks) {
            extractMemoriesFromJson(root, out)
        }

        // 3. Query `l5andd` for inline/grid memories dynamically
        val l5 = runCatching {
            executeRpc(account, "l5andd", JSONArray()) as? JSONArray
        }.getOrNull()
        if (l5 != null) {
            extractMemoriesFromJson(l5, out)
        }

        out.values.toList()
    }

    /**
     * Fetches the actual items inside a Google-generated Memory card (`/memory/featured/<key>` or `/memory/grid/...`),
     * falling back to `y6aGue` if needed.
     */
    suspend fun getMemoryItems(
        account: GoogleAccount,
        memory: GooglePhotosMemory
    ): List<GooglePhotosWebItem> = withContext(Dispatchers.IO) {
        if (memory.items.isNotEmpty()) return@withContext memory.items
        ensureSession(account)
        val relPath = memory.href
            .removePrefix("./")
            .removePrefix("/")
            .ifBlank { "memory/featured/${memory.memoryKey}" }
        val url = if (relPath.startsWith("http")) relPath else "$PHOTOS_WEB_HOME$relPath"
        val html = fetchAuthenticatedHtml(account, url)
        val callbacks = extractAfInitDataCallbacks(html)
        val found = linkedMapOf<String, GooglePhotosWebItem>()
        for (node in callbacks) {
            extractMediaItemsRecursively(node, found)
        }
        if (found.isEmpty()) {
            val rpcData = runCatching {
                val payload = JSONArray().apply {
                    put(JSONArray().apply { put(memory.memoryKey) })
                }
                executeRpc(account, "y6aGue", payload) as? JSONArray
            }.getOrNull()
            if (rpcData != null) {
                extractMediaItemsRecursively(rpcData, found)
            }
        }
        found.values.toList()
    }

    /**
     * Fetches Google Photos People & Pets face clusters from `https://photos.google.com/people`
     * combined with `O3G8Nd` ("Me" self cluster) and `yQelMe` (all/hidden clusters).
     */
    suspend fun getPeopleClusters(account: GoogleAccount): List<GooglePhotosPersonCluster> = withContext(Dispatchers.IO) {
        ensureSession(account)
        val html = fetchAuthenticatedHtml(account, "${PHOTOS_WEB_HOME}people")
        val byKey = linkedMapOf<String, GooglePhotosPersonCluster>()

        // 1. Parse AF_initDataCallback blocks embedded in /people HTML
        val callbacks = extractAfInitDataCallbacks(html)
        for (node in callbacks) {
            extractPeopleFromJson(node, byKey)
        }

        // 2. Parse <a href="./search/<token>"> anchors in /people HTML for exact searchToken + faceCropUrl + label
        val anchorRegex = Regex(
            """href=["'](\./search/([^"'/?#]+))["'](.*?)</a>""",
            setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
        )
        for (m in anchorRegex.findAll(html)) {
            val token = m.groupValues[2]
            val body = m.groupValues[3]
            val decoded = decodePeopleSearchToken(token) ?: continue
            val cropUrl = Regex("""https://(?:photos\.fife\.usercontent\.google\.com|lh3\.googleusercontent\.com)/pw/[^"'\s)]+""")
                .find(body)?.value
                ?.substringBefore('=')
                ?.let { "$it=s256-p-k-no-lf" }
                .orEmpty()
            val ariaLabel = Regex("""aria-label=["']([^"']+)["']""").find(body)?.groupValues?.get(1)?.trim()
            val resolvedName = decoded.first
                ?: ariaLabel?.takeIf { !it.equals("Unnamed face", ignoreCase = true) }
            val existing = byKey[decoded.second]
            byKey[decoded.second] = (existing ?: GooglePhotosPersonCluster(clusterMediaKey = decoded.second)).copy(
                name = existing?.name ?: resolvedName,
                faceCropUrl = cropUrl.ifBlank { existing?.faceCropUrl.orEmpty() },
                searchToken = token
            )
        }

        // 3. Query `yQelMe` for full cluster list (named, unnamed, & visibility flags) + `O3G8Nd` for "Me"
        val yq = runCatching { executeRpc(account, "yQelMe", JSONArray()) as? JSONArray }.getOrNull()
        if (yq != null) {
            extractPeopleFromJson(yq, byKey)
        }
        val o3 = runCatching { executeRpc(account, "O3G8Nd", JSONArray()) as? JSONArray }.getOrNull()
        if (o3 != null) {
            extractPeopleFromJson(o3, byKey)
        }

        // Guarantee every cluster has a navigable searchToken
        byKey.values
            .map { cluster ->
                val tok = cluster.searchToken.ifBlank {
                    buildPeopleSearchToken(cluster.name.orEmpty(), cluster.clusterMediaKey)
                }
                cluster.copy(searchToken = tok)
            }
            .sortedWith(
                compareByDescending<GooglePhotosPersonCluster> { it.isMe }
                    .thenByDescending { it.isNamed }
                    .thenByDescending { it.sortScore }
            )
    }

    /**
     * Loads media items for a Google Photos Person/Pet cluster (`/search/<searchToken>` + `EzkLib`).
     */
    suspend fun getPersonItems(
        account: GoogleAccount,
        person: GooglePhotosPersonCluster,
        pageId: String? = null
    ): GooglePhotosPersonPage = withContext(Dispatchers.IO) {
        if (!pageId.isNullOrBlank()) {
            val payload = JSONArray().apply {
                put(person.name ?: "")
                put(JSONObject.NULL)
                put(pageId)
            }
            val page = runCatching {
                val data = executeRpc(account, "EzkLib", payload) as? JSONArray
                if (data != null) parseGenericPage(data) else GooglePhotosWebPage(emptyList(), null)
            }.getOrDefault(GooglePhotosWebPage(emptyList(), null))
            return@withContext GooglePhotosPersonPage(person, page.items, page.nextPageId)
        }

        ensureSession(account)
        val token = person.searchToken.ifBlank {
            buildPeopleSearchToken(person.name.orEmpty(), person.clusterMediaKey)
        }
        val html = fetchAuthenticatedHtml(account, "${PHOTOS_WEB_HOME}search/$token")
        val callbacks = extractAfInitDataCallbacks(html)
        val items = linkedMapOf<String, GooglePhotosWebItem>()
        for (node in callbacks) {
            extractMediaItemsRecursively(node, items)
        }
        GooglePhotosPersonPage(
            person = person,
            items = items.values.toList(),
            nextPageId = null
        )
    }

    private fun fetchAuthenticatedHtml(account: GoogleAccount, url: String): String {
        val client = httpClientFor(account.email)
        val req = Request.Builder()
            .url(url)
            .get()
            .header("User-Agent", WEB_USER_AGENT)
            .header("Accept", "text/html,application/xhtml+xml")
            .build()
        val (finalUrl, html) = client.newCall(req).execute().use { resp ->
            resp.request.url.toString() to resp.body?.string().orEmpty()
        }
        if (!finalUrl.startsWith("https://photos.google.com") || finalUrl.contains("accounts.google.com")) {
            throw WebSessionAuthRequiredException(account.email)
        }
        return html
    }

    private data class VideoStreamSpec(
        val account: GoogleAccount,
        val mediaKey: String,
        val candidates: List<String>,
        @Volatile var resolvedUrl: String? = null
    )

    private class SessionExpiredException(message: String) : IOException(message)

    companion object {
        private const val TAG = "GooglePhotosWebClient"
        private const val COOKIE_PREFS_NAME = "lumen_gphotos_web_cookies"
        private const val PHOTOS_WEB_HOME = "https://photos.google.com/"
        private const val WEB_USER_AGENT =
            "Mozilla/5.0 (Linux; Android 15; Pixel 9 Pro) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

        private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")

        private fun emailKey(email: String): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(email.trim().lowercase().toByteArray())
            return "acc_" + digest.take(12).joinToString("") { "%02x".format(it) }
        }

    internal fun extractAfInitDataCallbacks(html: String): List<Any> {
        val results = mutableListOf<Any>()
        var searchIdx = 0
        while (true) {
            val marker = html.indexOf("AF_initDataCallback(", searchIdx)
            if (marker < 0) break
            val dataMarker = html.indexOf("data:", marker)
            val endCallback = html.indexOf("</script>", marker).let { if (it < 0) html.length else it }
            if (dataMarker < 0 || dataMarker > endCallback) {
                searchIdx = marker + 20
                continue
            }
            var valStart = dataMarker + 5
            while (valStart < endCallback && html[valStart].isWhitespace()) valStart++
            if (valStart >= endCallback) break
            val openCh = html[valStart]
            if (openCh != '[' && openCh != '{') {
                searchIdx = valStart + 1
                continue
            }
            val closeCh = if (openCh == '[') ']' else '}'
            var depth = 0
            var inString = false
            var escaped = false
            var endIdx = -1
            for (i in valStart until endCallback) {
                val ch = html[i]
                if (escaped) {
                    escaped = false
                    continue
                }
                if (ch == '\\') {
                    if (inString) escaped = true
                    continue
                }
                if (ch == '"') {
                    inString = !inString
                    continue
                }
                if (!inString) {
                    if (ch == openCh) depth++
                    else if (ch == closeCh) {
                        depth--
                        if (depth == 0) {
                            endIdx = i + 1
                            break
                        }
                    }
                }
            }
            if (endIdx > valStart) {
                val snippet = html.substring(valStart, endIdx)
                runCatching {
                    val parsed: Any = if (openCh == '[') JSONArray(snippet) else JSONObject(snippet)
                    results.add(parsed)
                }
                searchIdx = endIdx
            } else {
                searchIdx = valStart + 1
            }
        }
        return results
    }

    internal fun extractMemoriesFromJson(node: Any?, out: MutableMap<String, GooglePhotosMemory>) {
        when (node) {
            is JSONArray -> {
                // Case A: l5andd-style memory block ([0]=["AF1Qip..."], [3]=coverItem, [11]=metadata with title)
                val keyArr = node.optJSONArray(0)
                val mKey = keyArr?.optString(0)?.takeIf { it.startsWith("AF1Qip") }
                val meta = node.optJSONArray(11)
                if (mKey != null && meta != null) {
                    val titleBlock = meta.optJSONArray(1)?.optJSONArray(0)?.optJSONArray(3)?.optJSONArray(0)
                    val title = titleBlock?.optString(2)?.takeIf { it.isNotBlank() && it != "null" }
                    val coverArr = node.optJSONArray(3)
                    val coverUrl = coverArr?.optJSONArray(1)?.optString(0)?.takeIf { it.startsWith("https://") }
                        ?.substringBefore('=')
                        ?.let { "$it=w640-h460-p-k-rw-no" }
                        .orEmpty()
                    if (!title.isNullOrBlank()) {
                        out[mKey] = GooglePhotosMemory(
                            memoryKey = mKey,
                            href = "./memory/featured/$mKey",
                            title = title,
                            subtitle = "",
                            coverUrl = coverUrl
                        )
                    }
                }

                // Case B: Featured carousel memory object inside AF_initDataCallback
                if (node.length() >= 4) {
                    val firstStr = node.optString(0)
                    val directKey = when {
                        firstStr.startsWith("AF1Qip") -> firstStr
                        keyArr != null && keyArr.length() == 1 && mKey != null -> mKey
                        else -> null
                    }
                    if (directKey != null && directKey !in out) {
                        var titleCandidate: String? = null
                        var subtitleCandidate: String? = null
                        var coverCandidate: String? = null
                        val embeddedItems = linkedMapOf<String, GooglePhotosWebItem>()
                        for (i in 0 until minOf(node.length(), 14)) {
                            val elem = node.opt(i)
                            when (elem) {
                                is String -> {
                                    if (elem.startsWith("https://") &&
                                        (elem.contains("usercontent.google.com") || elem.contains("googleusercontent.com"))
                                    ) {
                                        coverCandidate = elem.substringBefore('=') + "=w640-h460-p-k-rw-no"
                                    }
                                }
                                is JSONArray -> {
                                    val nestedMeta = elem.optJSONArray(0)
                                    val t0 = nestedMeta?.optJSONArray(3)?.optJSONArray(0)?.optString(2)
                                        ?.takeIf { it.isNotBlank() && it != "null" }
                                    if (t0 != null && titleCandidate == null) titleCandidate = t0
                                    if (elem.length() >= 4 && elem.optString(0).startsWith("AF1Qip") &&
                                        elem.optJSONArray(1)?.optString(0)?.startsWith("https://") == true &&
                                        elem.optLong(2, 0L) > 900_000_000_000L
                                    ) {
                                        parseSingleItem(elem)?.let { embeddedItems[it.mediaKey] = it }
                                    }
                                }
                            }
                        }
                        if (!titleCandidate.isNullOrBlank() && (coverCandidate != null || embeddedItems.isNotEmpty())) {
                            val finalCover = coverCandidate
                                ?: embeddedItems.values.firstOrNull()?.gridThumbUrl(640).orEmpty()
                            out[directKey] = GooglePhotosMemory(
                                memoryKey = directKey,
                                href = "./memory/featured/$directKey",
                                title = titleCandidate,
                                subtitle = subtitleCandidate.orEmpty(),
                                coverUrl = finalCover,
                                items = embeddedItems.values.toList()
                            )
                        }
                    }
                }

                for (i in 0 until node.length()) {
                    extractMemoriesFromJson(node.opt(i), out)
                }
            }
            is JSONObject -> {
                val keys = node.keys()
                while (keys.hasNext()) {
                    extractMemoriesFromJson(node.opt(keys.next()), out)
                }
            }
        }
    }

    internal fun extractMediaItemsRecursively(node: Any?, out: MutableMap<String, GooglePhotosWebItem>) {
        when (node) {
            is JSONArray -> {
                if (node.length() >= 6) {
                    val k = node.optString(0)
                    val thumb = node.optJSONArray(1)?.optString(0)
                    val ts = node.optLong(2, 0L)
                    if (k.startsWith("AF1Qip") &&
                        thumb != null &&
                        (thumb.startsWith("https://lh3.") || thumb.startsWith("https://photos.fife.")) &&
                        ts > 900_000_000_000L
                    ) {
                        parseSingleItem(node)?.let { out[it.mediaKey] = it }
                        return
                    }
                }
                for (i in 0 until node.length()) {
                    extractMediaItemsRecursively(node.opt(i), out)
                }
            }
            is JSONObject -> {
                val keys = node.keys()
                while (keys.hasNext()) {
                    extractMediaItemsRecursively(node.opt(keys.next()), out)
                }
            }
        }
    }

    internal fun extractPeopleFromJson(node: Any?, out: MutableMap<String, GooglePhotosPersonCluster>) {
        when (node) {
            is JSONArray -> {
                val idBlock = node.optJSONArray(0)
                val infoBlock = node.optJSONArray(1)
                val clusterKey = idBlock?.optString(0)?.takeIf { it.startsWith("AF1Qip") }
                val idsPair = idBlock?.optJSONArray(1)
                val cropUrl = infoBlock?.optString(0)?.takeIf {
                    it.startsWith("https://") &&
                        (it.contains("photos.fife.") || it.contains("lh3.googleusercontent.com"))
                }
                if (clusterKey != null && idsPair != null && idsPair.length() >= 2 && cropUrl != null) {
                    val gaiaId = idsPair.optString(0).takeIf { it.isNotBlank() && it != "null" }
                    val numericId = idsPair.optString(1).takeIf { it.isNotBlank() && it != "null" }
                    val score = infoBlock.optInt(3, 0)
                    val rawName = infoBlock.optString(5).takeIf { it.isNotBlank() && it != "null" }?.trim()
                    val flagArr = node.optJSONArray(7)
                    val isMe = flagArr?.optInt(0, 0) == 1 && flagArr.optInt(1, 0) == 2
                    val statusFlag = node.optInt(14, 1)
                    val prev = out[clusterKey]
                    out[clusterKey] = GooglePhotosPersonCluster(
                        clusterMediaKey = clusterKey,
                        gaiaId = gaiaId ?: prev?.gaiaId,
                        clusterNumericId = numericId ?: prev?.clusterNumericId,
                        name = rawName ?: prev?.name,
                        faceCropUrl = "${cropUrl.substringBefore('=')}=s256-p-k-no-lf",
                        searchToken = prev?.searchToken.orEmpty(),
                        isMe = isMe || (prev?.isMe == true),
                        isHidden = statusFlag != 1,
                        sortScore = maxOf(score, prev?.sortScore ?: 0)
                    )
                    return
                }
                for (i in 0 until node.length()) {
                    extractPeopleFromJson(node.opt(i), out)
                }
            }
            is JSONObject -> {
                val keys = node.keys()
                while (keys.hasNext()) {
                    extractPeopleFromJson(node.opt(keys.next()), out)
                }
            }
        }
    }

    /**
     * Decodes Google Photos' `./search/<base64>` protobuf cluster token (`0a <len> <name> ... 12 <len> <AF1QipKey>`).
     */
    internal fun decodePeopleSearchToken(token: String): Pair<String?, String>? {
        val padded = token + "=".repeat((4 - token.length % 4) % 4)
        val bytes = runCatching {
            java.util.Base64.getUrlDecoder().decode(padded.replace('+', '-').replace('/', '_'))
        }.getOrNull() ?: return null
        if (bytes.size < 45 || bytes[0].toInt() != 0x0A) return null
        val nameLen = bytes[1].toInt() and 0xFF
        if (2 + nameLen > bytes.size) return null
        val name = if (nameLen > 0) String(bytes, 2, nameLen, StandardCharsets.UTF_8).trim() else null
        val utf = String(bytes, StandardCharsets.UTF_8)
        val keyMatch = Regex("""AF1Qip[A-Za-z0-9_-]{28,}""").find(utf) ?: return null
        return name to keyMatch.value
    }

    internal fun buildPeopleSearchToken(name: String, clusterMediaKey: String): String {
        val nameBytes = name.toByteArray(StandardCharsets.UTF_8)
        val keyBytes = clusterMediaKey.toByteArray(StandardCharsets.UTF_8)
        val inner4 = byteArrayOf(0x12, keyBytes.size.toByte()) + keyBytes
        val inner3 = byteArrayOf(0x0A, inner4.size.toByte()) + inner4
        val inner2 = byteArrayOf(0x0A, inner3.size.toByte()) + inner3
        val inner1 = byteArrayOf(0x0A, inner2.size.toByte()) + inner2
        val field2OuterInner = byteArrayOf(0x12, inner1.size.toByte()) + inner1
        val field4 = byteArrayOf(0x22, field2OuterInner.size.toByte()) + field2OuterInner
        val root = byteArrayOf(0x0A, nameBytes.size.toByte()) + nameBytes + field4
        return java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(root)
    }

    private fun parseGenericPage(data: JSONArray): GooglePhotosWebPage {
        val rawItems = data.optJSONArray(0)
        val next = data.optString(1).takeIf { it.isNotBlank() && it != "null" }
        return GooglePhotosWebPage(parseItemList(rawItems), next)
    }

    private fun parseItemList(arr: JSONArray?): List<GooglePhotosWebItem> {
        if (arr == null) return emptyList()
        val result = ArrayList<GooglePhotosWebItem>(arr.length())
        for (i in 0 until arr.length()) {
            val item = arr.optJSONArray(i) ?: continue
            parseSingleItem(item)?.let(result::add)
        }
        return result
    }

    private fun parseSingleItem(item: JSONArray): GooglePhotosWebItem? {
        val mediaKey = item.optString(0).takeIf { it.isNotBlank() && it != "null" } ?: return null
        val thumbArr = item.optJSONArray(1)
        val thumb = thumbArr?.optString(0)?.takeIf { it.isNotBlank() && it != "null" } ?: return null
        val width = thumbArr.optInt(1, 0)
        val height = thumbArr.optInt(2, 0)
        val ts = item.optLong(2, 0L)
        val dedup = item.optString(3).takeIf { it.isNotBlank() && it != "null" } ?: mediaKey
        val creationTs = item.optLong(5, ts)
        val isArchived = item.optBoolean(13, false)
        val extMap = findExtMap(item)
        val isFav = extMap?.optJSONArray("163238866")?.optBoolean(0, false) ?: false
        val duration = extMap?.optJSONArray("76647426")?.optLong(0, -1L)?.takeIf { it > 0L }
        val desc = extMap?.optJSONArray("396644657")?.optString(0)?.takeIf { it.isNotBlank() && it != "null" }
        val isLive = extMap?.has("146008172") == true
        val geoName = extMap?.optJSONArray("129168200")
            ?.optJSONArray(1)
            ?.optJSONArray(4)
            ?.optJSONArray(0)
            ?.optJSONArray(1)
            ?.optJSONArray(0)
            ?.optString(0)
            ?.takeIf { it.isNotBlank() && it != "null" }

        return GooglePhotosWebItem(
            mediaKey = mediaKey,
            dedupKey = dedup,
            thumbUrl = thumb,
            width = width,
            height = height,
            timestampMs = ts,
            creationTimestampMs = creationTs,
            durationMs = duration,
            isFavorite = isFav,
            isArchived = isArchived,
            isLivePhoto = isLive,
            geoLocationName = geoName,
            descriptionShort = desc
        )
    }

    private fun findExtMap(arr: JSONArray?): JSONObject? {
        if (arr == null) return null
        for (i in (arr.length() - 1) downTo 0) {
            val obj = arr.optJSONObject(i)
            if (obj != null) return obj
        }
        return null
    }
    }
}
