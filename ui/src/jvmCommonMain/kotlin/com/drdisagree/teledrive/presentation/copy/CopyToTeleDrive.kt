package com.drdisagree.teledrive.presentation.copy

import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.flow.StateFlow

enum class GPhotosCopyStage { QUEUED, RUNNING, PAUSED, DONE, SKIPPED, FAILED, CANCELLED }

data class GPhotosCopyItem(
    val mediaKey: String,
    val name: String,
    val isVideo: Boolean,
    val downloadStage: GPhotosCopyStage = GPhotosCopyStage.QUEUED,
    val downloadBytes: Long = 0L,
    val downloadTotal: Long = 0L,
    val downloadSpeed: Long = 0L,
    val uploadStage: GPhotosCopyStage = GPhotosCopyStage.QUEUED,
    val uploadBytes: Long = 0L,
    val uploadTotal: Long = 0L,
    val uploadSpeed: Long = 0L,
    /** Raw TeleDrive transfer state (QUEUED/RUNNING/PAUSED/...), for diagnostics. */
    val uploadStateLabel: String? = null,
    val error: String? = null
) {
    val skipped: Boolean get() = uploadStage == GPhotosCopyStage.SKIPPED

    val downloadFraction: Float
        get() = fractionOf(downloadStage, downloadBytes, downloadTotal)

    val uploadFraction: Float
        get() = fractionOf(uploadStage, uploadBytes, uploadTotal)

    val fraction: Float get() = (downloadFraction + uploadFraction) / 2f

    val isFinished: Boolean
        get() = downloadStage == GPhotosCopyStage.FAILED ||
                downloadStage == GPhotosCopyStage.CANCELLED ||
                uploadStage == GPhotosCopyStage.DONE ||
                uploadStage == GPhotosCopyStage.SKIPPED ||
                uploadStage == GPhotosCopyStage.FAILED ||
                uploadStage == GPhotosCopyStage.CANCELLED

    val isFailed: Boolean
        get() = downloadStage == GPhotosCopyStage.FAILED || uploadStage == GPhotosCopyStage.FAILED

    companion object {
        fun fractionOf(stage: GPhotosCopyStage, bytes: Long, total: Long): Float = when (stage) {
            GPhotosCopyStage.DONE,
            GPhotosCopyStage.SKIPPED,
            GPhotosCopyStage.FAILED,
            GPhotosCopyStage.CANCELLED -> 1f

            GPhotosCopyStage.QUEUED -> 0f

            else -> if (total > 0L) (bytes.toFloat() / total).coerceIn(0f, 1f) else 0.5f
        }
    }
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
    val downloadPaused: Boolean = false,
    val uploadPaused: Boolean = false,
    val items: List<GPhotosCopyItem> = emptyList(),
    val history: List<GPhotosCopyHistoryEntry> = emptyList()
) {
    val total: Int get() = items.size
    val finished: Int get() = items.count { it.isFinished }
    val left: Int get() = (total - finished).coerceAtLeast(0)
    val downloading: GPhotosCopyItem?
        get() = items.firstOrNull { it.downloadStage == GPhotosCopyStage.RUNNING }
    val uploading: GPhotosCopyItem?
        get() = items.firstOrNull { it.uploadStage == GPhotosCopyStage.RUNNING }
    val currentName: String? get() = uploading?.name ?: downloading?.name
    val downloadDone: Int
        get() = items.count {
            it.downloadStage == GPhotosCopyStage.DONE ||
                    it.downloadStage == GPhotosCopyStage.FAILED ||
                    it.downloadStage == GPhotosCopyStage.CANCELLED
        }
    val uploadDone: Int
        get() = items.count {
            it.uploadStage == GPhotosCopyStage.DONE ||
                    it.uploadStage == GPhotosCopyStage.SKIPPED ||
                    it.uploadStage == GPhotosCopyStage.FAILED ||
                    it.uploadStage == GPhotosCopyStage.CANCELLED
        }
    val downloadPercent: Int get() = percentOf { it.downloadFraction }
    val uploadPercent: Int get() = percentOf { it.uploadFraction }
    val percent: Int get() = percentOf { it.fraction }
    val downloadSpeed: Long
        get() = items.firstOrNull { it.downloadStage == GPhotosCopyStage.RUNNING }?.downloadSpeed ?: 0L
    val uploadSpeed: Long
        get() = items.firstOrNull { it.uploadStage == GPhotosCopyStage.RUNNING }?.uploadSpeed ?: 0L
    val paused: Boolean get() = downloadPaused && uploadPaused

    private fun percentOf(fraction: (GPhotosCopyItem) -> Float): Int =
        if (items.isEmpty()) 0 else ((items.sumOf { fraction(it).toDouble() } / items.size) * 100.0)
            .toInt()
            .coerceIn(0, 100)
}

/**
 * Bridges the G-photos -> TeleDrive copy manager (Android side) into the shared UI tree, so the
 * Home section, live island and history screen all read the same state.
 */
class CopyToTeleDriveController(
    val state: StateFlow<GPhotosCopyState>,
    val onToggleDownloadPause: () -> Unit,
    val onToggleUploadPause: () -> Unit,
    val onCancelDownloads: () -> Unit,
    val onCancelUploads: () -> Unit,
    val onToggleAllPause: () -> Unit,
    val onCancelAll: () -> Unit,
    val onToggleItemPause: (String) -> Unit,
    val onCancelItem: (String) -> Unit
)

val LocalCopyToTeleDrive = staticCompositionLocalOf<CopyToTeleDriveController?> { null }
