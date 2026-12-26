package com.reiux.lumen.util

import okhttp3.HttpUrl
import okhttp3.Interceptor
import java.io.IOException
import java.util.Locale

/**
 * Network host allowlist gate adapted from Lumen v1.4.0.
 * Enforces strict HTTPS:443 Google-only hosts for GoogleAuthClient and GooglePhotosClient
 * with zero UX cost.
 */
object HardenedModePolicy {
    @Volatile
    var isEnabled: Boolean = false

    @Volatile
    var hostGuardEnabled: Boolean = true

    val AUTH_ALLOWED_HOSTS: Set<String> = setOf(
        "android.clients.google.com"
    )

    val PHOTOS_ALLOWED_HOSTS: Set<String> = setOf(
        "photos.googleapis.com",
        "photosdata-pa.googleapis.com",
        "photoslibrary.googleapis.com"
    )

    fun isAllowedGoogleUrl(url: HttpUrl, allowedHosts: Set<String>): Boolean =
        url.isHttps && url.port == 443 && url.host.lowercase(Locale.ROOT) in allowedHosts

    fun createHostGuardInterceptor(allowedHosts: Set<String>): Interceptor = Interceptor { chain ->
        val request = chain.request()
        if ((isEnabled || hostGuardEnabled) && !isAllowedGoogleUrl(request.url, allowedHosts)) {
            throw IOException(
                "Blocked request: host '${request.url.host}' is outside the Google allowlist"
            )
        }
        chain.proceed(request)
    }

    internal fun resetForTesting() {
        isEnabled = false
        hostGuardEnabled = true
    }
}
