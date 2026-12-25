package com.reiux.lumen.util

import android.content.Context
import android.os.Build
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Crash reporting: every uncaught exception writes one self-contained report file to
 * `filesDir/crash_logs/`, regardless of the debug/file-logging settings (the rotating
 * LumenLogger file only captures crashes when file logging is on, which most users never
 * enable — exactly the users whose crashes we cannot diagnose).
 *
 * On the next launch the newest unconsumed report is surfaced to the user with Copy /
 * Share-as-file options (see CrashReportDialog in the app module). Reports are capped:
 * only the newest [MAX_KEPT_REPORTS] files are kept.
 */
object CrashLogManager {
    private const val MAX_KEPT_REPORTS = 5
    private const val RECENT_LOG_TAIL_BYTES = 64 * 1024

    private val installed = AtomicBoolean(false)

    @Volatile
    private var ownHandler: Thread.UncaughtExceptionHandler? = null

    @Volatile
    private var appContextRef: Context? = null

    fun crashDir(context: Context): File = File(context.filesDir, "crash_logs")

    /**
     * Installs the global handler. Safe to call multiple times and safe to call before
     * LumenLogger.init: the previous handler is always chained, so the default crash
     * behaviour (process death) is preserved.
     */
    fun install(context: Context) {
        appContextRef = context.applicationContext
        if (!installed.compareAndSet(false, true)) return
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        val handler = Thread.UncaughtExceptionHandler { thread, throwable ->
            try {
                appContextRef?.let { writeCrashReport(it, thread, throwable) }
            } catch (_: Throwable) {
                // Never let report writing mask the original crash.
            }
            previous?.uncaughtException(thread, throwable)
        }
        ownHandler = handler
        Thread.setDefaultUncaughtExceptionHandler(handler)
    }

    /** True when [handler] is this manager's handler (used to avoid double-writing). */
    fun isOwnHandler(handler: Thread.UncaughtExceptionHandler?): Boolean =
        handler != null && handler === ownHandler

    /**
     * Writes one crash report file. Called from this manager's handler, and directly from
     * LumenLogger's handler when ours was not installed first (see [isOwnHandler]).
     */
    fun writeCrashReport(context: Context, thread: Thread, throwable: Throwable) {
        runCatching {
            val dir = crashDir(context).apply { mkdirs() }
            val now = System.currentTimeMillis()
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(Date(now))
            val file = File(dir, "crash_$stamp.log")
            val report = formatCrashReport(
                timestampMillis = now,
                appVersion = appVersionLabel(context),
                deviceInfo = deviceInfo(),
                threadName = thread.name,
                threadId = thread.id,
                throwable = throwable,
                recentLogTail = recentLogTail(context)
            )
            file.writeText(report)
            pruneOldReports(dir)
        }
    }

    /** Newest unconsumed crash report, or null. Cheap: at most [MAX_KEPT_REPORTS] files. */
    fun pendingCrashFile(context: Context): File? {
        val dir = crashDir(context)
        if (!dir.isDirectory) return null
        return dir.listFiles()
            ?.filter { it.isFile && it.name.startsWith("crash_") && it.name.endsWith(".log") }
            ?.maxByOrNull { it.lastModified() }
    }

    private fun pruneOldReports(dir: File) {
        runCatching {
            val files = dir.listFiles()
                ?.filter { it.isFile && it.name.startsWith("crash_") }
                ?.sortedByDescending { it.lastModified() }
                ?: return
            files.drop(MAX_KEPT_REPORTS).forEach { it.delete() }
        }
    }

    private fun appVersionLabel(context: Context): String = runCatching {
        val info = context.packageManager.getPackageInfo(context.packageName, 0)
        "${info.versionName ?: "?"} (${info.longVersionCode})"
    }.getOrDefault("?")

    private fun deviceInfo(): String =
        "${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE} " +
            "(API ${Build.VERSION.SDK_INT}), brand=${Build.BRAND}, device=${Build.DEVICE}"

    /** Tail of the newest rotating LumenLogger file, bounded so crash-path IO stays small. */
    private fun recentLogTail(context: Context): String? = runCatching {
        val logDir = File(context.cacheDir, "logs")
        val newest = logDir.listFiles()
            ?.filter { it.isFile && it.name.startsWith("lumen_") && it.name.endsWith(".log") }
            ?.maxByOrNull { it.lastModified() }
            ?: return null
        val length = newest.length()
        if (length <= 0L) return null
        newest.inputStream().use { input ->
            if (length > RECENT_LOG_TAIL_BYTES) {
                input.skip(length - RECENT_LOG_TAIL_BYTES)
            }
            input.readBytes().toString(Charsets.UTF_8)
        }
    }.getOrNull()

    /**
     * Pure formatter (unit-testable without Android). Stack traces are not redacted —
     * they contain class/method names only — but the recent-log tail already went through
     * LumenLogger's redaction when it was written.
     */
    internal fun formatCrashReport(
        timestampMillis: Long,
        appVersion: String,
        deviceInfo: String,
        threadName: String,
        threadId: Long,
        throwable: Throwable,
        recentLogTail: String?
    ): String {
        val whenText = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US)
            .format(Date(timestampMillis))
        val stack = StringWriter().also { sw ->
            throwable.printStackTrace(PrintWriter(sw))
        }.toString()
        return buildString {
            appendLine("==========================================")
            appendLine("APP CRASH REPORT")
            appendLine("Time: $whenText")
            appendLine("App version: $appVersion")
            appendLine("Device: $deviceInfo")
            appendLine("Thread: $threadName (id=$threadId)")
            appendLine("Exception: ${throwable.javaClass.name}: ${throwable.message ?: ""}")
            appendLine("==========================================")
            appendLine("STACK TRACE:")
            append(stack)
            if (!recentLogTail.isNullOrBlank()) {
                appendLine("==========================================")
                appendLine("RECENT LOG (tail):")
                append(recentLogTail)
                if (!recentLogTail.endsWith("\n")) appendLine()
            }
            appendLine("==========================================")
            appendLine("Generated automatically. Please share this file if asked by the developer — thank you!")
        }
    }
}
