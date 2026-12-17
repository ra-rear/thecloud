package com.drdisagree.teledrive.presentation.copy

import androidx.compose.runtime.staticCompositionLocalOf

/** What the TeleDrive UI asked to send to G-photos: a selection, or a whole album folder. */
data class UploadToGPhotosRequest(
    val fileIds: List<String> = emptyList(),
    val folderId: String? = null,
    val folderName: String? = null
)

/**
 * Progress of the TeleDrive -> G-photos bridge. The uploads themselves are shown by the
 * G-photos upload queue, so this only tracks the orchestration.
 */
data class UploadRunUi(
    val active: Boolean = false,
    val total: Int = 0,
    val finished: Int = 0,
    val failed: Int = 0,
    val currentName: String? = null,
    val albumTitle: String? = null
)

class GPhotosUploadController(
    val onRequestUpload: (UploadToGPhotosRequest) -> Unit
)

val LocalGPhotosUpload = staticCompositionLocalOf<GPhotosUploadController?> { null }
