package com.drdisagree.teledrive.presentation.components.glass

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer

@Stable
class GlassBackdrop internal constructor(internal val layer: GraphicsLayer) {
    internal var origin: Offset = Offset.Zero

    /**
     * When false, [glassSource] skips re-recording its content into [layer] and draws
     * directly; glass surfaces keep sampling the last recorded frame. Screens set this
     * while a lazy list/grid is scrolling: recording the full content every frame
     * double-rasters everything on screen and is a major scroll-jank source, while the
     * blurred backdrop behind bars is barely noticeable frozen for the scroll duration.
     */
    var recordingEnabled by mutableStateOf(true)

    /** True while [glassSource] is actively recording into [layer]; guards against recursive draws. */
    internal var isRecording: Boolean = false
}

@Composable
fun rememberGlassBackdrop(): GlassBackdrop {
    val layer = rememberGraphicsLayer()
    return remember(layer) { GlassBackdrop(layer) }
}
