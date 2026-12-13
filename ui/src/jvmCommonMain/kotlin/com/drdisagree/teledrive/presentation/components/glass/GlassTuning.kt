package com.drdisagree.teledrive.presentation.components.glass

import androidx.compose.ui.unit.dp

internal object GlassTuning {
    val BLUR_RADIUS = 8.5.dp
    const val SATURATION = 1.28f
    const val REFRACT_INTENSITY = 0.78f
    const val REFRACT_INDEX = 1.46f
    val MAX_THICKNESS = 11.dp
    const val THICKNESS_DIVISOR = 5f

    fun downsample(density: Float): Float = (density * DOWNSAMPLE_PER_DENSITY).coerceIn(1f, MAX_DOWNSAMPLE)

    fun downsampleForBlur(density: Float, blurPx: Float): Float {
        if (blurPx <= 1f) return 1f
        val maxScale = downsample(density)
        val fraction = (blurPx / 48f).coerceIn(0f, 1f)
        return 1f + (maxScale - 1f) * fraction
    }

    fun blurSigma(radius: Float): Float = if (radius <= 0.5f) 0f else radius * 0.57735f + 0.5f

    private const val DOWNSAMPLE_PER_DENSITY = 1.6f
    private const val MAX_DOWNSAMPLE = 4.5f
}
