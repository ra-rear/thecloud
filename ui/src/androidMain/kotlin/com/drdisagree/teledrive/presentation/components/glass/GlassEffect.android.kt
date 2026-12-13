package com.drdisagree.teledrive.presentation.components.glass

import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.asComposeRenderEffect

internal actual val liquidGlassSupported: Boolean =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

internal actual fun liquidGlassEffect(spec: GlassEffectSpec): RenderEffect? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) lensEffect(spec) else null

internal actual fun glassBlurEffect(sigma: Float): RenderEffect? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        blur(sigma).asComposeRenderEffect()
    } else {
        null
    }

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun lensEffect(spec: GlassEffectSpec): RenderEffect {
    val shader = RuntimeShader(LIQUID_GLASS_SHADER).apply {
        setFloatUniform("center", spec.centerX, spec.centerY)
        setFloatUniform("halfSize", spec.halfWidth, spec.halfHeight)
        setFloatUniform("radius", spec.cornerRadius)
        setFloatUniform("thickness", spec.thickness)
        setFloatUniform("intensity", spec.refractIntensity)
        setFloatUniform("index", GlassTuning.REFRACT_INDEX)
        setFloatUniform("tint", spec.tintRed, spec.tintGreen, spec.tintBlue, spec.tintAlpha)
    }
    val colorMatrix = ColorMatrix().apply { setSaturation(spec.saturation) }
    val colorFilter = ColorMatrixColorFilter(colorMatrix)
    val saturated = if (spec.blurSigma > 0.25f) {
        android.graphics.RenderEffect.createColorFilterEffect(
            colorFilter,
            blur(spec.blurSigma)
        )
    } else {
        android.graphics.RenderEffect.createColorFilterEffect(colorFilter)
    }
    return android.graphics.RenderEffect.createChainEffect(
        android.graphics.RenderEffect.createRuntimeShaderEffect(shader, "content"),
        saturated
    ).asComposeRenderEffect()
}

@RequiresApi(Build.VERSION_CODES.S)
private fun blur(sigma: Float): android.graphics.RenderEffect {
    val radius = ((sigma - 0.5f) / 0.57735f).coerceAtLeast(0.5f)
    return android.graphics.RenderEffect.createBlurEffect(radius, radius, Shader.TileMode.CLAMP)
}
