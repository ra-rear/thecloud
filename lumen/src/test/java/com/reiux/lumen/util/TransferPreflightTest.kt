package com.reiux.lumen.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TransferPreflightTest {

    @Test
    fun `evaluate returns Offline when device is offline`() {
        val result = TransferPreflight.evaluate(
            availableBytes = 10L * 1024 * 1024 * 1024,
            estimatedTransferBytes = 100L * 1024 * 1024,
            isOnline = false
        )
        assertTrue(result is TransferPreflight.CheckResult.Offline)
    }

    @Test
    fun `evaluate returns InsufficientSpace when free space below size plus margin`() {
        val margin = 250L * 1024 * 1024
        val result = TransferPreflight.evaluate(
            availableBytes = 300L * 1024 * 1024,
            estimatedTransferBytes = 200L * 1024 * 1024,
            isOnline = true,
            safetyMarginBytes = margin
        )
        assertTrue(result is TransferPreflight.CheckResult.InsufficientSpace)
        val insufficient = result as TransferPreflight.CheckResult.InsufficientSpace
        assertEquals(450L * 1024 * 1024, insufficient.requiredBytes)
    }

    @Test
    fun `evaluate returns Ok when sufficient space and online`() {
        val result = TransferPreflight.evaluate(
            availableBytes = 2L * 1024 * 1024 * 1024,
            estimatedTransferBytes = 500L * 1024 * 1024,
            isOnline = true
        )
        assertEquals(TransferPreflight.CheckResult.Ok, result)
    }

    @Test
    fun `evaluate returns Ok when transfer size is unknown`() {
        val result = TransferPreflight.evaluate(
            availableBytes = 50L * 1024 * 1024,
            estimatedTransferBytes = 0L,
            isOnline = true
        )
        assertEquals(TransferPreflight.CheckResult.Ok, result)
    }
}
