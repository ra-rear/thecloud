package com.reiux.lumen.util

import org.junit.Assert.assertTrue
import org.junit.Test

class CrashLogManagerTest {

    private fun sampleReport(recentLogTail: String? = "recent line 1\nrecent line 2") =
        CrashLogManager.formatCrashReport(
            timestampMillis = 0L,
            appVersion = "3.1.6 (34)",
            deviceInfo = "Google Pixel 8, Android 14 (API 34)",
            threadName = "main",
            threadId = 2L,
            throwable = IllegalStateException("boom").apply {
                stackTrace = arrayOf(
                    StackTraceElement("com.example.Foo", "bar", "Foo.kt", 42)
                )
            },
            recentLogTail = recentLogTail
        )

    @Test
    fun `report contains header facts and stack trace`() {
        val report = sampleReport()
        assertTrue(report.contains("APP CRASH REPORT"))
        assertTrue(report.contains("App version: 3.1.6 (34)"))
        assertTrue(report.contains("Device: Google Pixel 8, Android 14 (API 34)"))
        assertTrue(report.contains("Thread: main (id=2)"))
        assertTrue(report.contains("Exception: java.lang.IllegalStateException: boom"))
        assertTrue(report.contains("com.example.Foo.bar(Foo.kt:42)"))
        assertTrue(report.contains("RECENT LOG (tail):"))
        assertTrue(report.contains("recent line 2"))
    }

    @Test
    fun `report omits recent-log section when tail is absent`() {
        val report = sampleReport(recentLogTail = null)
        assertTrue(!report.contains("RECENT LOG"))
        assertTrue(report.contains("STACK TRACE:"))
    }

    @Test
    fun `report handles null throwable message`() {
        val report = CrashLogManager.formatCrashReport(
            timestampMillis = 0L,
            appVersion = "?",
            deviceInfo = "?",
            threadName = "bg",
            threadId = 7L,
            throwable = RuntimeException(),
            recentLogTail = "   "
        )
        assertTrue(report.contains("Exception: java.lang.RuntimeException:"))
        assertTrue(!report.contains("RECENT LOG"))
    }
}
