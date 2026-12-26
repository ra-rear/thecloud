package com.reiux.lumen.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.StatFs
import java.io.File

/**
 * Reusable preflight checks for large copy/upload/download operations so batches fail fast
 * with a clear message instead of filling device storage or burning retries while offline.
 */
object TransferPreflight {

    const val DEFAULT_SAFETY_MARGIN_BYTES: Long = 250L * 1024L * 1024L

    sealed interface CheckResult {
        data object Ok : CheckResult
        data class InsufficientSpace(
            val availableBytes: Long,
            val requiredBytes: Long
        ) : CheckResult {
            val message: String
                get() = "Not enough storage space (${formatMb(availableBytes)} free, need ~${formatMb(requiredBytes)})"
        }

        data object Offline : CheckResult {
            val message: String = "No internet connection — will resume automatically when back online"
        }
    }

    fun availableBytes(targetDir: File): Long = runCatching {
        val probe = if (targetDir.exists()) targetDir else (targetDir.parentFile ?: targetDir)
        val stat = StatFs(probe.absolutePath)
        stat.availableBlocksLong * stat.blockSizeLong
    }.getOrDefault(Long.MAX_VALUE)

    fun isOnline(context: Context): Boolean = runCatching {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return true
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }.getOrDefault(true)

    fun evaluate(
        availableBytes: Long,
        estimatedTransferBytes: Long,
        isOnline: Boolean,
        safetyMarginBytes: Long = DEFAULT_SAFETY_MARGIN_BYTES
    ): CheckResult {
        if (!isOnline) return CheckResult.Offline
        if (estimatedTransferBytes > 0L && availableBytes != Long.MAX_VALUE) {
            val required = estimatedTransferBytes + safetyMarginBytes
            if (availableBytes < required) {
                return CheckResult.InsufficientSpace(availableBytes, required)
            }
        }
        return CheckResult.Ok
    }

    fun check(
        context: Context,
        targetDir: File,
        estimatedTransferBytes: Long,
        safetyMarginBytes: Long = DEFAULT_SAFETY_MARGIN_BYTES
    ): CheckResult = evaluate(
        availableBytes = availableBytes(targetDir),
        estimatedTransferBytes = estimatedTransferBytes,
        isOnline = isOnline(context),
        safetyMarginBytes = safetyMarginBytes
    )

    private fun formatMb(bytes: Long): String {
        val mb = bytes / (1024.0 * 1024.0)
        return if (mb >= 1024.0) String.format(java.util.Locale.US, "%.1f GB", mb / 1024.0)
        else String.format(java.util.Locale.US, "%.0f MB", mb.coerceAtLeast(0.0))
    }
}
