package com.reiux.lumen.util

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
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

    private const val PUBLIC_CRASH_RELATIVE_DIR = "thecloud/log"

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

    @Volatile
    private var lastReportedThrowable: Throwable? = null

    /**
     * Writes one crash report file. Called from this manager's handler, and directly from
     * LumenLogger's handler when ours was not installed first (see [isOwnHandler]).
     */
    fun writeCrashReport(context: Context, thread: Thread, throwable: Throwable) {
        if (lastReportedThrowable === throwable) return
        lastReportedThrowable = throwable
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
            writePublicCrashReport(context, "crash_$stamp.log", report)
        }
    }

    /**
     * Also saves the crash report straight to `Documents/thecloud/log/` in shared storage
     * so users can grab the log immediately without having to relaunch the app.
     * Uses MediaStore on Android 10+ (works without MANAGE_EXTERNAL_STORAGE) and falls back
     * to direct File IO if permitted.
     */
    private fun writePublicCrashReport(context: Context, fileName: String, report: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val savedViaMediaStore = runCatching {
                val resolver = context.contentResolver
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, "text/plain")
                    put(
                        MediaStore.MediaColumns.RELATIVE_PATH,
                        "${Environment.DIRECTORY_DOCUMENTS}/$PUBLIC_CRASH_RELATIVE_DIR"
                    )
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
                val uri = resolver.insert(
                    MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY),
                    values
                ) ?: return@runCatching false
                resolver.openOutputStream(uri)?.use { out ->
                    out.write(report.toByteArray(Charsets.UTF_8))
                } ?: return@runCatching false
                values.clear()
                values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                true
            }.getOrDefault(false)
            if (savedViaMediaStore) return
        }

        // Direct File fallback (Android 9 or when MANAGE_EXTERNAL_STORAGE is granted)
        runCatching {
            val publicDir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS),
                PUBLIC_CRASH_RELATIVE_DIR
            ).apply { mkdirs() }
            File(publicDir, fileName).writeText(report)
            pruneOldReports(publicDir)
        }
    }

    /** Newest unconsumed crash report, or null. Cheap: at most [MAX_KEPT_REPORTS] files. */
    fun pendingCrashFile(context: Context): File? {
        captureHistoricalExitIfNeeded(context)
        val dir = crashDir(context)
        if (!dir.isDirectory) return null
        return dir.listFiles()
            ?.filter { it.isFile && it.name.startsWith("crash_") && it.name.endsWith(".log") }
            ?.maxByOrNull { it.lastModified() }
    }

    /**
     * On Android 11+ (API 30+), if the previous process died from a native crash (SIGSEGV/RenderThread),
     * ANR, or an error that bypassed [Thread.UncaughtExceptionHandler], capture the system exit info
     * and native trace into `crash_logs/` and `Documents/thecloud/log/` on the next launch.
     */
    private fun captureHistoricalExitIfNeeded(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
        runCatching {
            val prefs = context.getSharedPreferences("crash_log_prefs", Context.MODE_PRIVATE)
            val lastSeenTs = prefs.getLong("last_exit_ts", 0L)
            val am = context.getSystemService(android.app.ActivityManager::class.java) ?: return
            val exits = am.getHistoricalProcessExitReasons(context.packageName, 0, 5)
            val newest = exits.firstOrNull() ?: return
            if (newest.timestamp <= lastSeenTs) return
            prefs.edit().putLong("last_exit_ts", newest.timestamp).apply()

            val isCrashReason = newest.reason == android.app.ApplicationExitInfo.REASON_CRASH_NATIVE ||
                newest.reason == android.app.ApplicationExitInfo.REASON_CRASH ||
                newest.reason == android.app.ApplicationExitInfo.REASON_ANR ||
                newest.reason == android.app.ApplicationExitInfo.REASON_INITIALIZATION_FAILURE
            if (!isCrashReason) return

            // Skip if UncaughtExceptionHandler already wrote a report around this timestamp.
            val dir = crashDir(context).apply { mkdirs() }
            val alreadyLogged = dir.listFiles()?.any { f ->
                f.isFile && f.name.startsWith("crash_") &&
                    kotlin.math.abs(f.lastModified() - newest.timestamp) < 10_000L
            } == true
            if (alreadyLogged) return

            val reasonName = when (newest.reason) {
                android.app.ApplicationExitInfo.REASON_CRASH_NATIVE -> "REASON_CRASH_NATIVE"
                android.app.ApplicationExitInfo.REASON_CRASH -> "REASON_CRASH"
                android.app.ApplicationExitInfo.REASON_ANR -> "REASON_ANR"
                android.app.ApplicationExitInfo.REASON_INITIALIZATION_FAILURE -> "REASON_INITIALIZATION_FAILURE"
                else -> "REASON_${newest.reason}"
            }
            val traceText = runCatching {
                newest.traceInputStream?.use { input ->
                    val raw = input.readBytes()
                    if (raw.isEmpty()) {
                        null
                    } else if (raw.any { it == 0.toByte() }) {
                        // Android 12+ native tombstones are binary protobufs; extract readable ASCII runs.
                        val sb = StringBuilder()
                        val cur = StringBuilder()
                        for (b in raw) {
                            val c = b.toInt() and 0xFF
                            if (c in 32..126) {
                                cur.append(c.toChar())
                            } else {
                                if (cur.length >= 4) {
                                    sb.append(cur).append('\n')
                                }
                                cur.setLength(0)
                            }
                        }
                        if (cur.length >= 4) sb.append(cur).append('\n')
                        sb.toString().take(64 * 1024)
                    } else {
                        String(raw, Charsets.UTF_8).take(64 * 1024)
                    }
                }
            }.getOrNull()
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(Date(newest.timestamp))
            val fileName = "crash_$stamp.log"
            val report = buildString {
                appendLine("==========================================")
                appendLine("APP PROCESS EXIT REPORT ($reasonName)")
                appendLine("Time: $stamp")
                appendLine("App version: ${appVersionLabel(context)}")
                appendLine("Device: ${deviceInfo()}")
                appendLine("Process: ${newest.processName} (pid=${newest.pid})")
                appendLine("Status: ${newest.status}")
                appendLine("Description: ${newest.description ?: "none"}")
                appendLine("==========================================")
                if (!traceText.isNullOrBlank()) {
                    appendLine("SYSTEM TRACE:")
                    appendLine(traceText)
                }
                recentLogTail(context)?.takeIf { it.isNotBlank() }?.let { tail ->
                    appendLine("==========================================")
                    appendLine("RECENT LOG (tail):")
                    appendLine(tail)
                }
                appendLine("==========================================")
            }
            File(dir, fileName).writeText(report)
            pruneOldReports(dir)
            writePublicCrashReport(context, fileName, report)
        }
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
