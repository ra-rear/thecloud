package com.drdisagree.teledrive.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.presentation.theme.ColorOsStyle
import com.drdisagree.teledrive.presentation.theme.LocalColorOsMode
import com.drdisagree.teledrive.presentation.theme.LocalPureBlack

@Composable
fun auroraCardColor(): Color {
    val pureBlack = LocalPureBlack.current
    val dark = ColorOsStyle.isDark()
    return when {
        pureBlack && dark -> Color(0xFF0A0A0F).copy(alpha = 0.80f)
        dark -> MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.78f)
        else -> MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.84f)
    }
}

@Composable
fun auroraBorder(): BorderStroke =
    ColorOsStyle.glassBorder(emphasized = false)
        ?: BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

/**
 * Shared lightweight Aurora ambient glow background tuned for Light, Dark & Pure Black AMOLED.
 * Uses drawWithCache so radial gradient shaders are allocated only on size/theme change.
 */
fun Modifier.auroraBackground(): Modifier = composed {
    val pureBlack = LocalPureBlack.current
    val liquidGlass = LocalColorOsMode.current
    val isDark = ColorOsStyle.isDark()
    val primaryColor = MaterialTheme.colorScheme.primary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary

    if (!liquidGlass) {
        this
    } else {
        drawWithCache {
            val a1 = if (pureBlack && isDark) 0.14f else if (isDark) 0.20f else 0.12f
            val a2 = if (pureBlack && isDark) 0.11f else if (isDark) 0.16f else 0.10f
            val a3 = if (pureBlack && isDark) 0.08f else if (isDark) 0.11f else 0.08f
            val c1 = Offset(size.width * 0.16f, size.height * 0.26f)
            val r1 = size.width * 0.72f
            val b1 = Brush.radialGradient(listOf(primaryColor.copy(alpha = a1), Color.Transparent), c1, r1)
            val c2 = Offset(size.width * 0.90f, size.height * 0.48f)
            val r2 = size.width * 0.68f
            val b2 = Brush.radialGradient(listOf(tertiaryColor.copy(alpha = a2), Color.Transparent), c2, r2)
            val c3 = Offset(size.width * 0.10f, size.height * 0.80f)
            val r3 = size.width * 0.62f
            val b3 = Brush.radialGradient(listOf(Color(0xFF00BFA6).copy(alpha = a3), Color.Transparent), c3, r3)
            onDrawBehind {
                drawCircle(brush = b1, radius = r1, center = c1)
                drawCircle(brush = b2, radius = r2, center = c2)
                drawCircle(brush = b3, radius = r3, center = c3)
            }
        }
    }
}
