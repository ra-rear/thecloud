package com.drdisagree.teledrive.presentation.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.presentation.theme.ColorOsStyle
import com.drdisagree.teledrive.presentation.theme.LocalPureBlack
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.pow
import kotlinx.coroutines.launch

/**
 * Lightweight, GPU-accelerated #006 "Magnetic Ring Snap" cold-launch intro:
 *  1) While [ready] is false, shows the crisp cloud mark on the exact theme background.
 *  2) Once [ready] is true, two hairline magnetic rings snap inward around the cloud (~190ms).
 *  3) The cloud itself expands exponentially as a real BlendMode.Clear portal revealing the live
 *     app UI straight through its silhouette (~350ms), then unmounts completely (0 ongoing cost).
 */
@Composable
fun MagneticCloudIntroOverlay(
    ready: Boolean,
    skipImmediately: Boolean,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = if (LocalPureBlack.current && ColorOsStyle.isDark()) {
        Color.Black
    } else {
        MaterialTheme.colorScheme.background
    }
    val cloudColor = Color(0xFF7DD3FC)
    val ringPrimary = Color(0xFF7DD3FC)
    val ringSecondary = Color(0xFFC4B5FD)

    // 0 -> 1 over the whole intro sequence
    val snapProgress = remember { Animatable(0f) }
    val expandProgress = remember { Animatable(0f) }
    val overlayFade = remember { Animatable(1f) }

    // Pre-built unit cloud path centered around (0, 0) spanning roughly [-30..30, -20..20]
    val cloudPath = remember {
        Path().apply {
            // Centered cloud silhouette (original 0..64 x 0..44 shifted by (-31.5, -24.5))
            moveTo(-13.5f, 13.5f)
            lineTo(15.5f, 13.5f)
            cubicTo(22.1f, 13.5f, 27.5f, 8.5f, 27.5f, 2.3f)
            cubicTo(27.5f, -3.4f, 23.0f, -8.2f, 17.1f, -8.8f)
            cubicTo(15.0f, -16.0f, 8.3f, -21.5f, 0.1f, -21.5f)
            cubicTo(-9.5f, -21.5f, -17.2f, -14.3f, -17.8f, -5.2f)
            cubicTo(-23.3f, -4.4f, -27.5f, 0.2f, -27.5f, 5.7f)
            cubicTo(-27.5f, 10.0f, -23.9f, 13.5f, -19.3f, 13.5f)
            close()
        }
    }

    LaunchedEffect(ready, skipImmediately) {
        if (skipImmediately) {
            onFinished()
            return@LaunchedEffect
        }
        if (!ready) return@LaunchedEffect

        // Phase 1: Magnetic rings snap inward around the cloud (190ms)
        snapProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing)
        )

        // Phase 2: The cloud itself expands smoothly into the whole UI (350ms)
        val expandJob = launch {
            expandProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = 350,
                    easing = CubicBezierEasing(0.32f, 0.0f, 0.18f, 1.0f)
                )
            )
        }
        val fadeJob = launch {
            // Keep portal crisp for most of the expansion, then dissolve the last pixels cleanly
            overlayFade.animateTo(
                targetValue = 0f,
                animationSpec = tween(
                    durationMillis = 140,
                    delayMillis = 230,
                    easing = FastOutLinearInEasing
                )
            )
        }
        expandJob.join()
        fadeJob.join()
        onFinished()
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                compositingStrategy = CompositingStrategy.Offscreen
                alpha = overlayFade.value
            }
    ) {
        val snap = snapProgress.value
        val expand = expandProgress.value
        val center = Offset(size.width * 0.5f, size.height * 0.5f)

        // Solid theme background mask
        drawRect(color = bgColor)

        // Base visual size of the cloud at rest (~64dp wide)
        val baseUnitPx = (64.dp.toPx() / 55f)
        // Diagonal radius to ensure the expanding cloud clears every screen corner cleanly
        val halfDiag = hypot(size.width, size.height) * 0.5f
        val maxScale = max((halfDiag / (13.5f * baseUnitPx)) * 1.45f, 26f)

        // Gentle lock-in bounce before exponential portal expansion
        val cloudScaleUnits = if (expand <= 0f) {
            baseUnitPx * (0.86f + 0.16f * snap)
        } else {
            val easedExp = expand.pow(2.15f)
            baseUnitPx * (1.02f + (maxScale - 1.02f) * easedExp)
        }

        if (expand <= 0.001f) {
            // Crisp filled cloud mark waiting / locking in with the rings
            withTransform({
                translate(left = center.x, top = center.y)
                scale(scaleX = cloudScaleUnits, scaleY = cloudScaleUnits, pivot = Offset.Zero)
            }) {
                drawPath(path = cloudPath, color = cloudColor)
            }
        } else {
            // The cloud itself becomes a live portal expanding into the whole app UI
            withTransform({
                translate(left = center.x, top = center.y)
                scale(scaleX = cloudScaleUnits, scaleY = cloudScaleUnits, pivot = Offset.Zero)
            }) {
                drawPath(
                    path = cloudPath,
                    color = Color.Transparent,
                    blendMode = BlendMode.Clear
                )
            }
            // Brief tinted rim flash on the opening edge that fades immediately as it grows
            val rimAlpha = (1f - expand * 2.4f).coerceIn(0f, 0.55f)
            if (rimAlpha > 0.01f) {
                withTransform({
                    translate(left = center.x, top = center.y)
                    scale(scaleX = cloudScaleUnits, scaleY = cloudScaleUnits, pivot = Offset.Zero)
                }) {
                    drawPath(
                        path = cloudPath,
                        color = cloudColor.copy(alpha = rimAlpha),
                        style = Stroke(width = 1.6f)
                    )
                }
            }
        }

        // Two hairline magnetic rings: snap inward (Phase 1), then sweep outward past the screen (Phase 2)
        val ring1Radius = if (expand <= 0f) {
            106.dp.toPx() - (106.dp.toPx() - 40.dp.toPx()) * snap
        } else {
            40.dp.toPx() + halfDiag * 1.15f * expand
        }
        val ring2Radius = if (expand <= 0f) {
            88.dp.toPx() - (88.dp.toPx() - 31.dp.toPx()) * snap
        } else {
            31.dp.toPx() + halfDiag * 0.96f * expand
        }
        val ringAlpha = if (expand <= 0f) {
            (0.22f + 0.72f * snap)
        } else {
            ((1f - expand) * 0.92f).coerceIn(0f, 1f)
        }
        if (ringAlpha > 0.01f) {
            drawCircle(
                color = ringPrimary.copy(alpha = ringAlpha),
                radius = ring1Radius,
                center = center,
                style = Stroke(width = 1.6.dp.toPx())
            )
            drawCircle(
                color = ringSecondary.copy(alpha = ringAlpha * 0.85f),
                radius = ring2Radius,
                center = center,
                style = Stroke(width = 1.2.dp.toPx())
            )
        }
    }
}
