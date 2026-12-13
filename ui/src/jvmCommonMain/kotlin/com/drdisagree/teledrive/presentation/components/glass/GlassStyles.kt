package com.drdisagree.teledrive.presentation.components.glass

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.presentation.theme.LocalColorOsMode
import com.drdisagree.teledrive.presentation.theme.LocalFlowCustomization
import com.drdisagree.teledrive.presentation.theme.LocalPureBlack

/**
 * Unified Liquid Glass parameters across all navigation bars, tab pills, toolbars,
 * menus, cards, and Live Island surfaces — driven uniformly by [liquidGlass] & [glassIntensityPercent].
 */
object GlassStyles {

    @Composable
    @ReadOnlyComposable
    private fun intensity(): Float {
        if (!LocalColorOsMode.current) return 0f
        return (LocalFlowCustomization.current.glassIntensityPercent / 100f).coerceIn(0f, 1f)
    }

    @Composable
    @ReadOnlyComposable
    private fun blurFraction(): Float {
        if (!LocalColorOsMode.current) return 0f
        return (LocalFlowCustomization.current.glassBlurPercent / 100f).coerceIn(0f, 1f)
    }

    @Composable
    @ReadOnlyComposable
    fun bar(cornerRadius: Dp?, color: Color): GlassStyle {
        val enabled = LocalColorOsMode.current
        val pureBlack = LocalPureBlack.current
        val dark = isDark()
        val t = intensity()
        val b = blurFraction()

        if (!enabled) {
            val base = if (pureBlack && dark) Color(0xFF0B0C10) else color
            return GlassStyle(
                cornerRadius = cornerRadius,
                tint = base.copy(alpha = 0.94f),
                rimTopWidth = 0.5.dp,
                rimBottomWidth = 0.4.dp,
                rimTopColor = if (dark) Color(0x18FFFFFF) else Color(0x14000000),
                rimBottomColor = if (dark) Color(0x0AFFFFFF) else Color(0x0A000000),
                shadowColor = Color(0x18000000),
                shadowRadius = 4.dp,
                shadowOffsetY = 1.dp,
                blurRadius = 0.dp,
                refractIntensity = 0f
            )
        }

        val blur = if (b <= 0.005f) 0.dp else (b * 42f).dp
        val refract = (0.16f + 0.88f * t.coerceAtLeast(0.15f)) * (0.45f + 0.55f * b.coerceAtLeast(0.15f))
        return if (dark) {
            val baseTint = if (pureBlack) Color(0xFF0A0D14) else color
            val alpha = (0.58f - 0.46f * t).coerceIn(0.08f, 0.62f)
            GlassStyle(
                cornerRadius = cornerRadius,
                tint = baseTint.copy(alpha = alpha),
                rimTopWidth = (0.65f + 0.40f * t).dp,
                rimBottomWidth = 0.55.dp,
                rimTopColor = Color.White.copy(alpha = 0.22f + 0.26f * t),
                rimBottomColor = Color.White.copy(alpha = 0.08f + 0.14f * t),
                shadowColor = Color(0x36000000),
                shadowRadius = 10.dp,
                shadowOffsetY = 2.dp,
                blurRadius = blur,
                refractIntensity = refract
            )
        } else {
            val alpha = (0.72f - 0.56f * t).coerceIn(0.10f, 0.76f)
            GlassStyle(
                cornerRadius = cornerRadius,
                tint = Color.White.copy(alpha = alpha),
                rimTopWidth = (0.65f + 0.40f * t).dp,
                rimBottomWidth = 0.55.dp,
                rimTopColor = Color.White.copy(alpha = 0.78f + 0.20f * t),
                rimBottomColor = Color.White.copy(alpha = 0.34f + 0.24f * t),
                shadowColor = Color(0x1D141C2B),
                shadowRadius = 10.dp,
                shadowOffsetY = 3.dp,
                blurRadius = blur,
                refractIntensity = refract
            )
        }
    }

    @Composable
    @ReadOnlyComposable
    fun indicator(color: Color): GlassStyle {
        val enabled = LocalColorOsMode.current
        val dark = isDark()
        val t = intensity()
        val b = blurFraction()
        if (!enabled) {
            return bar(null, color).copy(
                tint = color.copy(alpha = if (dark) 0.88f else 0.92f),
                shadowColor = Color.Transparent
            )
        }
        val alpha = if (dark) (0.56f - 0.34f * t) else (0.64f - 0.38f * t)
        return GlassStyle(
            cornerRadius = null,
            tint = color.copy(alpha = alpha.coerceIn(0.18f, 0.72f)),
            rimTopWidth = (0.65f + 0.35f * t).dp,
            rimBottomWidth = 0.55.dp,
            rimTopColor = if (dark) Color.White.copy(alpha = 0.32f + 0.30f * t) else Color.White.copy(alpha = 0.90f),
            rimBottomColor = if (dark) Color.White.copy(alpha = 0.14f + 0.14f * t) else Color.White.copy(alpha = 0.42f),
            shadowColor = Color.Transparent,
            shadowRadius = 0.dp,
            shadowOffsetY = 0.dp,
            blurRadius = if (b <= 0.005f) 0.dp else (b * 20f).dp,
            refractIntensity = 0.35f + 0.85f * t
        )
    }

    @Composable
    @ReadOnlyComposable
    fun toolbarButton(): GlassStyle {
        val base = bar(null, MaterialTheme.colorScheme.surfaceContainer)
        return base.copy(
            shadowRadius = if (LocalColorOsMode.current) 6.dp else 0.dp,
            shadowOffsetY = if (LocalColorOsMode.current) 1.dp else 0.dp
        )
    }

    @Composable
    @ReadOnlyComposable
    fun menu(cornerRadius: Dp): GlassStyle = toolbarButton().copy(cornerRadius = cornerRadius)

    @Composable
    @ReadOnlyComposable
    private fun isDark(): Boolean = MaterialTheme.colorScheme.surface.luminance() < 0.5f
}
