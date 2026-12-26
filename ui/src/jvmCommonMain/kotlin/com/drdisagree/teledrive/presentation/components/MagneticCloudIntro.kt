package com.drdisagree.teledrive.presentation.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.presentation.theme.ColorOsStyle
import com.drdisagree.teledrive.presentation.theme.LocalPureBlack
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin
import kotlinx.coroutines.launch

/**
 * Refined, detailed, GPU-accelerated #006 "Magnetic Ring Snap" cold-launch intro:
 *  1) While [ready] is false: crisp cloud mark floats gently inside a breathing sky-cyan / violet
 *     ambient halo with slowly orbiting dashed ring arcs.
 *  2) Once [ready] is true: three magnetic rings + 6 orbital light particles snap inward toward
 *     the cloud core (~240ms), a diagonal shimmer glint sweeps across the mark, and a subtle
 *     micro-haptic tick fires (respecting global haptic setting).
 *  3) The cloud silhouette itself expands exponentially as a real `BlendMode.Clear` portal with
 *     a luminous rim glow, revealing the live app UI cleanly (~380ms), then unmounts completely.
 */
@Composable
fun MagneticCloudIntroOverlay(
    ready: Boolean,
    skipImmediately: Boolean,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = ColorOsStyle.isDark()
    val bgColor = if (LocalPureBlack.current && isDark) {
        Color.Black
    } else {
        MaterialTheme.colorScheme.background
    }
    val cloudColor = if (isDark) Color(0xFF7DD3FC) else Color(0xFF0EA5E9)
    val ringPrimary = if (isDark) Color(0xFF7DD3FC) else Color(0xFF38BDF8)
    val ringSecondary = if (isDark) Color(0xFFC4B5FD) else Color(0xFF8B5CF6)
    val glintColor = Color.White
    val haptic = LocalHapticFeedback.current

    val snapProgress = remember { Animatable(0f) }
    val glintProgress = remember { Animatable(0f) }
    val expandProgress = remember { Animatable(0f) }
    val overlayFade = remember { Animatable(1f) }

    // Gentle living idle motion while app initializes (stopped automatically once unmounted).
    val idleTransition = rememberInfiniteTransition(label = "cloudIntroIdle")
    val idleBreath by idleTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cloudIntroBreath"
    )
    val idleOrbit by idleTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "cloudIntroOrbit"
    )

    val cloudPath = remember {
        Path().apply {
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
    val dashedOrbitEffect = remember { PathEffect.dashPathEffect(floatArrayOf(18f, 14f), 0f) }

    LaunchedEffect(ready, skipImmediately) {
        if (skipImmediately) {
            onFinished()
            return@LaunchedEffect
        }
        if (!ready) return@LaunchedEffect

        // Phase 1: Magnetic rings & orbital particles snap smoothly into the cloud core.
        val snapJob = launch {
            snapProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = 240,
                    easing = CubicBezierEasing(0.18f, 0.90f, 0.26f, 1f)
                )
            )
        }
        val glintJob = launch {
            glintProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = 220,
                    delayMillis = 70,
                    easing = CubicBezierEasing(0.22f, 0.61f, 0.36f, 1f)
                )
            )
        }
        snapJob.join()
        glintJob.join()

        // Crisp tactile lock-in tick right as the cloud portal begins expanding.
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)

        // Phase 2: The cloud silhouette itself expands exponentially into the live app UI.
        val expandJob = launch {
            expandProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = 380,
                    easing = CubicBezierEasing(0.28f, 0.0f, 0.14f, 1.0f)
                )
            )
        }
        val fadeJob = launch {
            overlayFade.animateTo(
                targetValue = 0f,
                animationSpec = tween(
                    durationMillis = 160,
                    delayMillis = 235,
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
        val glint = glintProgress.value
        val expand = expandProgress.value
        val center = Offset(size.width * 0.5f, size.height * 0.5f)
        val baseUnitPx = (70.dp.toPx() / 55f)
        val halfDiag = hypot(size.width, size.height) * 0.5f
        val maxScale = max((halfDiag / (13.5f * baseUnitPx)) * 1.48f, 28f)

        // 1) Solid theme background mask
        drawRect(color = bgColor)

        // 2) Soft breathing ambient radial glow halo behind the cloud (fades smoothly during expansion)
        val haloAlpha = if (expand <= 0f) {
            (if (isDark) 0.22f else 0.16f) * (0.75f + 0.25f * idleBreath) * (1f + 0.35f * snap)
        } else {
            ((if (isDark) 0.28f else 0.20f) * (1f - expand * 1.5f)).coerceAtLeast(0f)
        }
        if (haloAlpha > 0.005f) {
            val haloRadius = (128.dp.toPx() + 18.dp.toPx() * idleBreath) * (1f + expand * 1.6f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ringPrimary.copy(alpha = haloAlpha),
                        ringSecondary.copy(alpha = haloAlpha * 0.45f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = haloRadius
                ),
                radius = haloRadius,
                center = center
            )
        }

        // 3) Cloud mark lock-in scale -> exponential portal expansion
        val cloudScaleUnits = if (expand <= 0f) {
            val breathScale = 0.96f + 0.04f * idleBreath
            baseUnitPx * (breathScale + 0.10f * snap - 0.04f * snap * snap)
        } else {
            val easedExp = expand.pow(2.25f)
            baseUnitPx * (1.02f + (maxScale - 1.02f) * easedExp)
        }

        if (expand <= 0.001f) {
            withTransform({
                translate(left = center.x, top = center.y)
                scale(scaleX = cloudScaleUnits, scaleY = cloudScaleUnits, pivot = Offset.Zero)
            }) {
                // Luminous gradient cloud silhouette
                drawPath(
                    path = cloudPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (isDark) 0.96f else 0.92f),
                            cloudColor,
                            ringSecondary.copy(alpha = 0.92f)
                        ),
                        startY = -22f,
                        endY = 14f
                    )
                )
                // Diagonal shimmer glint sweeping smoothly across the cloud at lock-in
                if (glint in 0.01f..0.99f) {
                    clipPath(cloudPath) {
                        val sheenX = -46f + 96f * glint
                        drawLine(
                            color = glintColor.copy(alpha = 0.65f * (1f - kotlin.math.abs(glint - 0.5f) * 2f)),
                            start = Offset(sheenX - 10f, -26f),
                            end = Offset(sheenX + 12f, 20f),
                            strokeWidth = 9f
                        )
                    }
                }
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
            // Soft outer luminous edge rim during the opening sweep
            val rimAlpha = (1f - expand * 2.1f).coerceIn(0f, 0.72f)
            if (rimAlpha > 0.01f) {
                withTransform({
                    translate(left = center.x, top = center.y)
                    scale(scaleX = cloudScaleUnits, scaleY = cloudScaleUnits, pivot = Offset.Zero)
                }) {
                    drawPath(
                        path = cloudPath,
                        color = ringPrimary.copy(alpha = rimAlpha),
                        style = Stroke(width = 2.0f)
                    )
                }
            }
        }

        // 4) Three-layer magnetic ring choreography (outer solid, middle counter-rotating dashed, inner hairline)
        val rOuter = if (expand <= 0f) {
            116.dp.toPx() - (116.dp.toPx() - 46.dp.toPx()) * snap
        } else {
            46.dp.toPx() + halfDiag * 1.25f * expand
        }
        val rMid = if (expand <= 0f) {
            94.dp.toPx() - (94.dp.toPx() - 37.dp.toPx()) * snap
        } else {
            37.dp.toPx() + halfDiag * 1.04f * expand
        }
        val rInner = if (expand <= 0f) {
            74.dp.toPx() - (74.dp.toPx() - 29.dp.toPx()) * snap
        } else {
            29.dp.toPx() + halfDiag * 0.85f * expand
        }

        val ringAlpha = if (expand <= 0f) {
            (0.24f + 0.70f * snap)
        } else {
            ((1f - expand * 1.15f) * 0.90f).coerceIn(0f, 1f)
        }

        if (ringAlpha > 0.01f) {
            drawCircle(
                color = ringPrimary.copy(alpha = ringAlpha * 0.85f),
                radius = rOuter,
                center = center,
                style = Stroke(width = 1.4.dp.toPx())
            )
            rotate(degrees = -idleOrbit * 0.75f - snap * 55f - expand * 40f, pivot = center) {
                drawCircle(
                    color = ringSecondary.copy(alpha = ringAlpha * 0.82f),
                    radius = rMid,
                    center = center,
                    style = Stroke(width = 1.5.dp.toPx(), pathEffect = dashedOrbitEffect)
                )
            }
            drawCircle(
                color = glintColor.copy(alpha = ringAlpha * 0.35f),
                radius = rInner,
                center = center,
                style = Stroke(width = 1.0.dp.toPx())
            )
        }

        // 5) Six orbital spark particles: converge inward on lock-in, then burst out along the portal wave
        val particleAlpha = if (expand <= 0f) {
            (0.35f + 0.60f * snap)
        } else {
            ((1f - expand * 1.6f) * 0.92f).coerceIn(0f, 1f)
        }
        if (particleAlpha > 0.02f) {
            val baseAngleRad = Math.toRadians((idleOrbit * 0.55f + snap * 36f + expand * 28f).toDouble())
            val pRadius = if (expand <= 0f) {
                104.dp.toPx() - (104.dp.toPx() - 42.dp.toPx()) * snap
            } else {
                42.dp.toPx() + halfDiag * 1.10f * expand
            }
            for (i in 0 until 6) {
                val angle = baseAngleRad + i * (PI / 3.0)
                val px = center.x + (cos(angle) * pRadius).toFloat()
                val py = center.y + (sin(angle) * pRadius).toFloat()
                val dotColor = if (i % 2 == 0) ringPrimary else ringSecondary
                drawCircle(
                    color = dotColor.copy(alpha = particleAlpha),
                    radius = (if (i % 2 == 0) 2.8.dp else 2.2.dp).toPx(),
                    center = Offset(px, py)
                )
            }
        }
    }
}
