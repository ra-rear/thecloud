package com.drdisagree.teledrive.presentation.copy

import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.flow.StateFlow

enum class GPhotosCopyPhase { QUEUED, DOWNLOADING, UPLOADING, DONE, SKIPPED, FAILED }

data class GPhotosCopyItem(
    val mediaKey: String,
    val name: String,
    val isVideo: Boolean,
    val sizeBytes: Long = 0L,
    val phase: GPhotosCopyPhase = GPhotosCopyPhase.QUEUED,
    val transferredBytes: Long = 0L,
    val speedBytesPerSecond: Long = 0L,
    val error: String? = null
) {
    val fraction: Float
        get() = when (phase) {
            GPhotosCopyPhase.DONE,
            GPhotosCopyPhase.SKIPPED,
            GPhotosCopyPhase.FAILED -> 1f

            GPhotosCopyPhase.QUEUED -> 0f

            else -> if (sizeBytes > 0L) {
                (transferredBytes.toFloat() / sizeBytes).coerceIn(0f, 1f)
            } else {
                0.5f
            }
        }

    val isFinished: Boolean
        get() = phase == GPhotosCopyPhase.DONE ||
                phase == GPhotosCopyPhase.SKIPPED ||
                phase == GPhotosCopyPhase.FAILED
}

/** One finished copy run, kept for the history screen. */
data class GPhotosCopyHistoryEntry(
    val finishedAt: Long,
    val total: Int,
    val completed: Int,
    val skipped: Int,
    val failed: Int
)

data class GPhotosCopyState(
    val active: Boolean = false,
    val paused: Boolean = false,
    val items: List<GPhotosCopyItem> = emptyList(),
    val history: List<GPhotosCopyHistoryEntry> = emptyList()
) {
    val total: Int get() = items.size
    val finished: Int get() = items.count { it.isFinished }
    val left: Int get() = (total - finished).coerceAtLeast(0)
    val percent: Int
        get() = if (items.isEmpty()) {
            0
        } else {
            ((items.sumOf { it.fraction.toDouble() } / items.size) * 100.0).toInt().coerceIn(0, 100)
        }
    val downloading: GPhotosCopyItem? get() = items.firstOrNull { it.phase == GPhotosCopyPhase.DOWNLOADING }
    val uploading: GPhotosCopyItem? get() = items.firstOrNull { it.phase == GPhotosCopyPhase.UPLOADING }
    val currentName: String? get() = uploading?.name ?: downloading?.name
}

/**
 * Bridges the G-photos -> TeleDrive copy manager (Android side) into the shared UI tree, so the
 * Home section, live island and history screen all read the same state.
 */
class CopyToTeleDriveController(
    val state: StateFlow<GPhotosCopyState>,
    val onTogglePause: () -> Unit,
    val onCancel: () -> Unit
)

val LocalCopyToTeleDrive = staticCompositionLocalOf<CopyToTeleDriveController?> { null }
