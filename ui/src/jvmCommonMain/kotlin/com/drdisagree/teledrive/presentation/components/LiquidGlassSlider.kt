package com.drdisagree.teledrive.presentation.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.presentation.theme.ColorOsStyle
import kotlin.math.roundToInt

/**
 * Universal iOS / ColorOS Liquid Glass pill slider with luminous glowing track
 * and translucent frosted glass lens thumb.
 */
@Composable
fun LiquidGlassSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null,
    activeColor: Color = MaterialTheme.colorScheme.primary
) {
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(1e-5f)
    val rawFraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    var isDragging by remember { mutableStateOf(false) }

    val latestOnChange by rememberUpdatedState(onValueChange)
    val latestOnFinished by rememberUpdatedState(onValueChangeFinished)
    val latestRange by rememberUpdatedState(valueRange)
    val latestSteps by rememberUpdatedState(steps)

    val animatedFraction by animateFloatAsState(
        targetValue = rawFraction,
        animationSpec = if (isDragging) {
            spring(stiffness = Spring.StiffnessHigh, dampingRatio = Spring.DampingRatioNoBouncy)
        } else {
            spring(stiffness = Spring.StiffnessMedium, dampingRatio = 0.85f)
        },
        label = "glassSliderFrac"
    )
    val trackHeight by animateDpAsState(
        targetValue = if (isDragging) 11.dp else 7.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 460f),
        label = "glassTrackH"
    )
    val thumbWidth by animateDpAsState(
        targetValue = if (isDragging) 30.dp else 22.dp,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 480f),
        label = "glassThumbW"
    )
    val thumbHeight by animateDpAsState(
        targetValue = if (isDragging) 24.dp else 18.dp,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 480f),
        label = "glassThumbH"
    )

    val dark = ColorOsStyle.isDark()
    val trackBg = if (dark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.11f)
    val glowHighlight = lerp(activeColor, Color.White, if (dark) 0.48f else 0.34f)
    val glowHalo = activeColor.copy(alpha = if (isDragging) 0.42f else 0.24f)

    fun dispatchX(xPx: Float, widthPx: Float, thumbWidthPx: Float) {
        val usable = (widthPx - thumbWidthPx).coerceAtLeast(1f)
        val f = ((xPx - thumbWidthPx / 2f) / usable).coerceIn(0f, 1f)
        val snappedF = if (latestSteps > 0) {
            val intervals = (latestSteps + 1).toFloat()
            (f * intervals).roundToInt() / intervals
        } else {
            f
        }
        val mapped = latestRange.start + snappedF * (latestRange.endInclusive - latestRange.start)
        latestOnChange(mapped.coerceIn(latestRange.start, latestRange.endInclusive))
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(34.dp)
            .alpha(if (enabled) 1f else 0.42f)
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(value, valueRange, steps)
            },
        contentAlignment = Alignment.CenterStart
    ) {
        val density = LocalDensity.current
        val widthPx = with(density) { maxWidth.toPx() }
        val thumbWidthPx = with(density) { thumbWidth.toPx() }
        val usablePx = (widthPx - thumbWidthPx).coerceAtLeast(1f)
        val thumbCenterPx = thumbWidthPx / 2f + usablePx * animatedFraction

        Box(
            modifier = Modifier
                .matchParentSize()
                .pointerInput(enabled) {
                    if (!enabled) return@pointerInput
                    detectTapGestures { offset ->
                        dispatchX(offset.x, widthPx, thumbWidthPx)
                        latestOnFinished?.invoke()
                    }
                }
                .pointerInput(enabled) {
                    if (!enabled) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            isDragging = true
                            dispatchX(offset.x, widthPx, thumbWidthPx)
                        },
                        onDragEnd = {
                            isDragging = false
                            latestOnFinished?.invoke()
                        },
                        onDragCancel = {
                            isDragging = false
                            latestOnFinished?.invoke()
                        },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            dispatchX(change.position.x, widthPx, thumbWidthPx)
                        }
                    )
                },
            contentAlignment = Alignment.CenterStart
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp)
            ) {
                val tPx = trackHeight.toPx()
                val cy = size.height / 2f
                val top = cy - tPx / 2f
                val corner = CornerRadius(tPx / 2f, tPx / 2f)

                drawRoundRect(
                    color = trackBg,
                    topLeft = Offset(0f, top),
                    size = Size(size.width, tPx),
                    cornerRadius = corner
                )

                val fillWidth = thumbCenterPx.coerceIn(tPx, size.width)
                // Soft ambient glow halo around luminous active bar
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(glowHalo.copy(alpha = glowHalo.alpha * 0.6f), glowHalo),
                        startX = 0f,
                        endX = fillWidth
                    ),
                    topLeft = Offset(0f, cy - tPx * 0.92f),
                    size = Size(fillWidth, tPx * 1.84f),
                    cornerRadius = CornerRadius(tPx, tPx)
                )
                // Solid luminous pill fill
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(activeColor, glowHighlight),
                        startX = 0f,
                        endX = fillWidth
                    ),
                    topLeft = Offset(0f, top),
                    size = Size(fillWidth, tPx),
                    cornerRadius = corner
                )
            }

            // Frosted Glass Lens Thumb
            val lensFill = if (isDragging) {
                Color.White.copy(alpha = if (dark) 0.42f else 0.72f)
            } else {
                Color.White.copy(alpha = if (dark) 0.88f else 0.96f)
            }
            val lensRim = if (isDragging) {
                Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.95f), activeColor.copy(alpha = 0.75f))
                )
            } else {
                Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.95f), glowHighlight.copy(alpha = 0.65f))
                )
            }
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = (thumbCenterPx - thumbWidthPx / 2f).roundToInt(),
                            y = 0
                        )
                    }
                    .size(width = thumbWidth, height = thumbHeight)
                    .clip(CircleShape)
                    .background(lensFill, CircleShape)
                    .border(width = if (isDragging) 1.5.dp else 1.1.dp, brush = lensRim, shape = CircleShape)
            )
        }
    }
}

/**
 * Universal Liquid Glass luminous pill progress bar (determinate or indeterminate).
 * Matches [LiquidGlassSlider] track style everywhere across TeleDrive and G-photos.
 */
@Composable
fun LiquidGlassProgressBar(
    progress: (() -> Float)? = null,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = Color.Unspecified,
    height: Dp = 7.dp
) {
    val dark = ColorOsStyle.isDark()
    val resolvedTrack = if (trackColor != Color.Unspecified) {
        trackColor
    } else if (dark) {
        Color.White.copy(alpha = 0.14f)
    } else {
        Color.Black.copy(alpha = 0.10f)
    }
    val glowHighlight = lerp(color, Color.White, if (dark) 0.48f else 0.34f)
    val targetFraction = progress?.invoke()?.coerceIn(0f, 1f) ?: 0f
    val animatedProgress by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.9f),
        label = "glassProg"
    )
    val indeterminateShift = if (progress == null) {
        val transition = rememberInfiniteTransition(label = "glassIndet")
        val p by transition.animateFloat(
            initialValue = -0.35f,
            targetValue = 1.05f,
            animationSpec = infiniteRepeatable(tween(1150, easing = LinearEasing), RepeatMode.Restart),
            label = "glassIndetShift"
        )
        p
    } else {
        0f
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height + 6.dp)
    ) {
        val h = height.toPx()
        val cy = size.height / 2f
        val top = cy - h / 2f
        val corner = CornerRadius(h / 2f, h / 2f)

        drawRoundRect(
            color = resolvedTrack,
            topLeft = Offset(0f, top),
            size = Size(size.width, h),
            cornerRadius = corner
        )

        if (progress != null) {
            if (animatedProgress > 0.005f) {
                val fillW = (size.width * animatedProgress).coerceIn(h, size.width)
                drawRoundRect(
                    color = color.copy(alpha = 0.28f),
                    topLeft = Offset(0f, cy - h * 0.85f),
                    size = Size(fillW, h * 1.7f),
                    cornerRadius = CornerRadius(h, h)
                )
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(color, glowHighlight),
                        startX = 0f,
                        endX = fillW
                    ),
                    topLeft = Offset(0f, top),
                    size = Size(fillW, h),
                    cornerRadius = corner
                )
            }
        } else {
            val segW = (size.width * 0.38f).coerceAtLeast(h * 2f)
            val startX = (indeterminateShift * size.width).coerceIn(0f, (size.width - h).coerceAtLeast(0f))
            val endX = ((indeterminateShift + 0.38f) * size.width).coerceIn(0f, size.width)
            val drawW = (endX - startX).coerceAtLeast(0f)
            if (drawW > 1f) {
                drawRoundRect(
                    color = color.copy(alpha = 0.28f),
                    topLeft = Offset(startX, cy - h * 0.85f),
                    size = Size(drawW.coerceAtMost(segW), h * 1.7f),
                    cornerRadius = CornerRadius(h, h)
                )
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(color.copy(alpha = 0.65f), glowHighlight),
                        startX = startX,
                        endX = startX + drawW
                    ),
                    topLeft = Offset(startX, top),
                    size = Size(drawW, h),
                    cornerRadius = corner
                )
            }
        }
    }
}
