package com.reiux.lumen.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BackupSpeedHelpersTest {

    @Test
    fun `parseSpeedToBytesPerSecond handles B KB MB GB`() {
        assertEquals(512L, parseSpeedToBytesPerSecond("512 B/s"))
        assertEquals(10L * 1024, parseSpeedToBytesPerSecond("10 KB/s"))
        assertEquals((2.5 * 1024 * 1024).toLong(), parseSpeedToBytesPerSecond("2.5 MB/s"))
        assertEquals(1L * 1024 * 1024 * 1024, parseSpeedToBytesPerSecond("1 GB/s"))
    }

    @Test
    fun `parseSpeedToBytesPerSecond rejects malformed inputs`() {
        assertNull(parseSpeedToBytesPerSecond(""))
        assertNull(parseSpeedToBytesPerSecond("fast"))
        assertNull(parseSpeedToBytesPerSecond("abc MB/s"))
        assertNull(parseSpeedToBytesPerSecond("1.2 TB/s"))
    }
}
