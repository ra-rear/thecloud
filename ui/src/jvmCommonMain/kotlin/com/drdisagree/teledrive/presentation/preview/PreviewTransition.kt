package com.drdisagree.teledrive.presentation.preview

import androidx.compose.ui.geometry.Rect

/**
 * Carries the tapped gallery tile's window bounds into the preview screen, so the
 * preview can expand from / collapse back to that tile like an app opening and closing.
 * Set by the gallery right before navigating; consumed once by the preview.
 */
object PreviewTransition {
    var origin: Rect? = null
}
