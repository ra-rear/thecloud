package com.reiux.lumen

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Lightweight state for G-photos "Save to device" (download) operations.
 *
 * The upload queue has [LumenEngine.liveStatus]; downloads are tracked here so the
 * top activity pills and Activity Center can show them without tying the gallery to the upload engine.
 */
data class LumenDownloadStatus(
    val totalCount: Int,
    val completedCount: Int,
    val progressPercent: Int,
    val bytesDownloaded: Long,
    val speedBytesPerSecond: Long,
    val currentFileName: String?,
    val paused: Boolean = false,
    val currentItemBytesDownloaded: Long = 0L,
    val currentItemTotalBytes: Long = 0L
)

object LumenDownloadTracker {
    private val _status = MutableStateFlow<LumenDownloadStatus?>(null)
    val status: StateFlow<LumenDownloadStatus?> = _status.asStateFlow()

    private val lock = Any()
    private var cancelRequested = false
    private var lastSampleBytes = 0L
    private var lastSampleTime = 0L

    // Consumers of this StateFlow sit at the root of MainActivity's setContent, so every
    // emission recomposes the whole composable tree. Throttle byte-level updates to ~4/s
    // (the same cadence the upload queue already uses); count changes still emit at once.
    private const val PROGRESS_EMIT_INTERVAL_MS = 250L
    private var lastProgressEmitAt = 0L
    private var pendingBytes = 0L

    fun start(totalCount: Int) {
        synchronized(lock) {
            cancelRequested = false
            lastSampleBytes = 0L
            lastSampleTime = System.currentTimeMillis()
            lastProgressEmitAt = 0L
            pendingBytes = 0L
            _status.value = LumenDownloadStatus(
                totalCount = totalCount.coerceAtLeast(0),
                completedCount = 0,
                progressPercent = 0,
                bytesDownloaded = 0L,
                speedBytesPerSecond = 0L,
                currentFileName = null,
                currentItemBytesDownloaded = 0L,
                currentItemTotalBytes = 0L
            )
        }
    }

    fun setCurrent(fileName: String?) {
        synchronized(lock) {
            _status.value?.let { status ->
                _status.value = status.copy(currentFileName = fileName)
            }
        }
    }

    fun setCurrentTotal(totalBytes: Long) {
        synchronized(lock) {
            _status.value?.let { status ->
                _status.value = status.copy(
                    currentItemBytesDownloaded = 0L,
                    currentItemTotalBytes = totalBytes.coerceAtLeast(0L)
                )
            }
        }
    }

    fun setPaused(paused: Boolean) {
        synchronized(lock) {
            _status.value?.let { status ->
                if (status.paused != paused) {
                    _status.value = status.copy(
                        paused = paused,
                        speedBytesPerSecond = if (paused) 0L else status.speedBytesPerSecond
                    )
                }
            }
        }
    }

    fun addBytes(bytes: Long) {
        if (bytes <= 0L) return
        synchronized(lock) {
            val status = _status.value ?: return
            val now = System.currentTimeMillis()
            pendingBytes += bytes
            if (now - lastProgressEmitAt < PROGRESS_EMIT_INTERVAL_MS) return
            lastProgressEmitAt = now
            val emitted = pendingBytes
            pendingBytes = 0L
            val bytesDownloaded = status.bytesDownloaded + emitted
            val currentItemBytes = status.currentItemBytesDownloaded + emitted
            val elapsed = now - lastSampleTime
            val delta = bytesDownloaded - lastSampleBytes
            val speed = if (elapsed >= 200L && delta > 0L) {
                (delta * 1000L) / elapsed
            } else {
                status.speedBytesPerSecond
            }
            if (elapsed >= 200L) {
                lastSampleBytes = bytesDownloaded
                lastSampleTime = now
            }
            val total = status.totalCount.coerceAtLeast(1)
            val itemFraction = if (status.currentItemTotalBytes > 0L) {
                (currentItemBytes.toDouble() / status.currentItemTotalBytes.toDouble())
                    .coerceIn(0.0, 1.0)
            } else {
                0.0
            }
            val percent = (((status.completedCount + itemFraction) / total) * 100.0)
                .toInt()
                .coerceIn(0, 100)
            _status.value = status.copy(
                bytesDownloaded = bytesDownloaded,
                speedBytesPerSecond = speed,
                progressPercent = percent,
                currentItemBytesDownloaded = currentItemBytes
            )
        }
    }

    fun itemFinished() {
        synchronized(lock) {
            val status = _status.value ?: return
            val completed = (status.completedCount + 1).coerceAtMost(status.totalCount)
            val percent = if (status.totalCount > 0) {
                (completed * 100) / status.totalCount
            } else {
                0
            }
            _status.value = status.copy(
                completedCount = completed,
                progressPercent = percent,
                bytesDownloaded = status.bytesDownloaded + pendingBytes,
                currentFileName = null,
                currentItemBytesDownloaded = 0L,
                currentItemTotalBytes = 0L
            )
            pendingBytes = 0L
            lastProgressEmitAt = System.currentTimeMillis()
        }
    }

    fun requestCancel() {
        synchronized(lock) { cancelRequested = true }
    }

    fun isCancelRequested(): Boolean = synchronized(lock) { cancelRequested }

    fun finish() {
        synchronized(lock) { _status.value = null }
    }
}
