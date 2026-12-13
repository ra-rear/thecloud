package com.drdisagree.teledrive.presentation.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.domain.model.ThemeColor

@Immutable
data class FlowCustomization(
    val livingFlow: Boolean = true,
    val stretchEffect: Boolean = true,
    val overscrollStretch: Boolean = true,
    val pureBlack: Boolean = false,
    val liquidGlass: Boolean = true,
    val themeColor: ThemeColor? = ThemeColor.AUTO,
    val customAppName: String = "",
    val customAppIconUri: String = "",
    val workspaceBarWidthPercent: Int = 52,
    val workspaceBarHeightDp: Int = 40,
    val glassIntensityPercent: Int = 75,
    val glassBlurPercent: Int = 65
) {
    fun resolvedAppName(defaultName: String = "The Cloud"): String =
        customAppName.trim().ifEmpty { defaultName }
}

val LocalColorOsMode = compositionLocalOf { true }
val LocalStretchEffect = compositionLocalOf { true }
val LocalOverscrollStretch = compositionLocalOf { true }
val LocalPureBlack = compositionLocalOf { false }
val LocalFlowCustomization = compositionLocalOf { FlowCustomization() }

/**
 * Uniform Liquid Glass & Living Flow surface helpers across TeleDrive and G-photos.
 * Every surface reads the same [liquidGlass], [glassIntensityPercent], and [glassBlurPercent] sliders.
 */
object ColorOsStyle {

    @Composable
    @ReadOnlyComposable
    fun isDark(): Boolean = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    @Composable
    @ReadOnlyComposable
    fun glassIntensity(): Float {
        if (!LocalColorOsMode.current) return 0f
        return (LocalFlowCustomization.current.glassIntensityPercent / 100f).coerceIn(0f, 1f)
    }

    @Composable
    @ReadOnlyComposable
    fun glassBlurFraction(): Float {
        if (!LocalColorOsMode.current) return 0f
        return (LocalFlowCustomization.current.glassBlurPercent / 100f).coerceIn(0f, 1f)
    }

    @Composable
    @ReadOnlyComposable
    fun glassBlurDp(): Dp = (28f * glassBlurFraction()).dp

    @Composable
    @ReadOnlyComposable
    fun cardContainerColor(defaultColor: Color = MaterialTheme.colorScheme.surfaceContainer): Color {
        val pureBlack = LocalPureBlack.current
        val dark = isDark()
        if (!LocalColorOsMode.current) {
            return if (pureBlack && dark) Color(0xFF0A0B0F) else defaultColor
        }
        val t = glassIntensity()
        val accent = MaterialTheme.colorScheme.primary
        val base = when {
            pureBlack && dark -> Color(0xFF0A0B10)
            dark -> defaultColor
            else -> Color.White
        }
        val tinted = blendColor(base, accent, if (dark) 0.08f else 0.04f)
        val alpha = when {
            pureBlack && dark -> 0.94f - (0.68f * t)
            dark -> 0.92f - (0.68f * t)
            else -> 0.94f - (0.66f * t)
        }
        return tinted.copy(alpha = alpha.coerceIn(0.18f, 0.96f))
    }

    @Composable
    @ReadOnlyComposable
    fun subtleCardColor(defaultColor: Color = MaterialTheme.colorScheme.surfaceContainerLow): Color {
        val pureBlack = LocalPureBlack.current
        val dark = isDark()
        if (!LocalColorOsMode.current) {
            return if (pureBlack && dark) Color(0xFF06070A) else defaultColor
        }
        val t = glassIntensity()
        val base = if (pureBlack && dark) Color(0xFF07080D) else defaultColor
        val alpha = if (dark) (0.92f - 0.66f * t) else (0.94f - 0.64f * t)
        return base.copy(alpha = alpha.coerceIn(0.20f, 0.95f))
    }

    @Composable
    @ReadOnlyComposable
    fun sheetContainerColor(defaultColor: Color = MaterialTheme.colorScheme.surfaceContainerLow): Color {
        val pureBlack = LocalPureBlack.current
        val dark = isDark()
        if (!LocalColorOsMode.current) {
            return if (pureBlack && dark) Color(0xFF09090D) else defaultColor
        }
        val t = glassIntensity()
        return when {
            pureBlack && dark -> Color(0xFF090A10).copy(alpha = (0.97f - 0.40f * t).coerceIn(0.54f, 0.97f))
            dark -> MaterialTheme.colorScheme.surfaceContainer.copy(alpha = (0.96f - 0.42f * t).coerceIn(0.52f, 0.96f))
            else -> Color(0xFFF8FAFF).copy(alpha = (0.97f - 0.40f * t).coerceIn(0.55f, 0.97f))
        }
    }

    @Composable
    @ReadOnlyComposable
    fun glassBorder(emphasized: Boolean = false): BorderStroke? {
        val dark = isDark()
        val enabled = LocalColorOsMode.current
        if (!enabled && !(LocalPureBlack.current && dark)) return null
        val t = glassIntensity().coerceAtLeast(if (enabled) 0.25f else 0.12f)
        val accent = MaterialTheme.colorScheme.primary
        val topAlpha = when {
            enabled && dark -> (0.14f + 0.22f * t) * (if (emphasized) 1.25f else 1f)
            enabled -> (0.55f + 0.35f * t) * (if (emphasized) 1.08f else 1f)
            else -> 0.10f
        }.coerceAtMost(0.96f)
        val bottomAlpha = when {
            enabled && dark -> (0.06f + 0.14f * t) * (if (emphasized) 1.2f else 1f)
            enabled -> (0.14f + 0.16f * t) * (if (emphasized) 1.2f else 1f)
            else -> 0.04f
        }.coerceAtMost(0.55f)

        val topColor = Color.White.copy(alpha = topAlpha)
        val bottomColor = if (enabled) {
            accent.copy(alpha = bottomAlpha)
        } else {
            Color.White.copy(alpha = bottomAlpha)
        }
        return BorderStroke(
            width = if (emphasized) 0.9.dp else 0.65.dp,
            brush = Brush.verticalGradient(listOf(topColor, bottomColor))
        )
    }

    private fun blendColor(a: Color, b: Color, ratio: Float): Color {
        val inv = 1f - ratio
        return Color(
            red = a.red * inv + b.red * ratio,
            green = a.green * inv + b.green * ratio,
            blue = a.blue * inv + b.blue * ratio,
            alpha = a.alpha * inv + b.alpha * ratio
        )
    }
}
