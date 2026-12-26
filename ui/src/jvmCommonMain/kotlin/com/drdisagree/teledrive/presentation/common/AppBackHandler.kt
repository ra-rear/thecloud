package com.drdisagree.teledrive.presentation.common

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.backhandler.PredictiveBackHandler
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException

/**
 * Shared tuning constants for the app-wide dual-pane rounded-card predictive back animation.
 *
 * Designed for 120fps zero-recomposition GPU layers:
 * - Zero dynamic full-screen `shadowElevation` (avoids expensive RenderNode shadow passes).
 * - Right-edge swipe (`EDGE_RIGHT`) peels the top card left; left-edge swipe (`EDGE_LEFT`) mirrors it.
 */
object PredictiveBackDefaults {
    const val EDGE_LEFT = 0
    const val EDGE_RIGHT = 1
    val EmphasizedDecelerate = CubicBezierEasing(0.16f, 0.94f, 0.22f, 1f)
    val EmphasizedAccelerate = CubicBezierEasing(0.28f, 0.0f, 0.72f, 1f)
    val CardCornerRadius: Dp = 30.dp
    const val CARD_MIN_SCALE = 0.91f
    const val CARD_TRAVEL_FRACTION = 0.56f
    const val UNDERLAY_SCRIM_MAX_ALPHA = 0.40f
    const val ENTER_MS = 260
    const val EXIT_MS = 185
    const val COMMIT_MS = 135

    private val commitSpec = tween<Float>(durationMillis = COMMIT_MS, easing = EmphasizedAccelerate)
    private val cancelSpec = spring<Float>(dampingRatio = 0.88f, stiffness = 480f)

    internal fun commitAnimSpec() = commitSpec
    internal fun cancelAnimSpec() = cancelSpec
}

/** Simple non-card back interceptor (e.g., clearing selection or closing a search bar). */
@Suppress("DEPRECATION")
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun AppBackHandler(enabled: Boolean = true, onBack: () -> Unit) {
    BackHandler(enabled = enabled, onBack = onBack)
}

@Stable
class PredictiveBackCardState {
    val progress = Animatable(0f)
    var swipeEdge by mutableIntStateOf(PredictiveBackDefaults.EDGE_RIGHT)
        internal set
}

@Composable
fun rememberPredictiveBackCardState(): PredictiveBackCardState = remember { PredictiveBackCardState() }

/**
 * Unified predictive back gesture handler backed by Compose Multiplatform's
 * [PredictiveBackHandler]. Tracks live edge progress, glides cleanly back on cancel,
 * and finishes the peel smoothly before invoking [onBack].
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun AppPredictiveBackHandler(
    enabled: Boolean,
    state: PredictiveBackCardState,
    onBack: () -> Unit
) {
    val currentOnBack by rememberUpdatedState(onBack)
    val haptic = LocalHapticFeedback.current
    PredictiveBackHandler(enabled = enabled) { progressFlow ->
        var ticked = false
        try {
            progressFlow.collect { event ->
                val p = event.progress.coerceIn(0f, 1f)
                state.swipeEdge = event.swipeEdge
                state.progress.snapTo(p)
                if (!ticked && p >= 0.45f) {
                    ticked = true
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                } else if (ticked && p < 0.35f) {
                    ticked = false
                }
            }
            state.progress.animateTo(
                targetValue = 1f,
                animationSpec = PredictiveBackDefaults.commitAnimSpec()
            )
            currentOnBack()
            state.progress.snapTo(0f)
        } catch (ce: CancellationException) {
            state.progress.animateTo(
                targetValue = 0f,
                animationSpec = PredictiveBackDefaults.cancelAnimSpec()
            )
            throw ce
        }
    }
}

/**
 * Ultra-lightweight zero-recomposition GPU-only rounded-card peel modifier.
 * Uses pure `graphicsLayer` transforms (no dynamic shadows, no extra stroke draw pass)
 * so predictive back runs effortlessly at 60–120fps across the entire app.
 */
fun Modifier.predictiveBackCard(
    state: PredictiveBackCardState,
    maxCornerRadius: Dp = PredictiveBackDefaults.CardCornerRadius,
    minScale: Float = PredictiveBackDefaults.CARD_MIN_SCALE,
    travelFraction: Float = PredictiveBackDefaults.CARD_TRAVEL_FRACTION,
    fadeOutFactor: Float = 0.14f
): Modifier = this.graphicsLayer {
    val raw = state.progress.value.coerceIn(0f, 1f)
    if (raw <= 0.004f) {
        scaleX = 1f
        scaleY = 1f
        translationX = 0f
        alpha = 1f
        clip = false
        return@graphicsLayer
    }
    val direction = if (state.swipeEdge == PredictiveBackDefaults.EDGE_LEFT) 1f else -1f
    val cornerT = (raw * 1.6f).coerceAtMost(1f)
    val scale = 1f - (1f - minScale) * raw
    scaleX = scale
    scaleY = scale
    translationX = direction * size.width * travelFraction * raw
    shape = RoundedCornerShape(maxCornerRadius * cornerT)
    clip = true
    alpha = (1f - fadeOutFactor * raw).coerceIn(0f, 1f)
}

/**
 * Reusable container for full-screen overlays (Activity Center, Device Folders,
 * Manage Accounts) with zero-recomposition live predictive back and matching tap-back exit.
 */
@Composable
fun PredictiveBackOverlayContainer(
    visible: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val backState = rememberPredictiveBackCardState()
    val currentOnDismiss by rememberUpdatedState(onDismiss)

    LaunchedEffect(visible) {
        if (visible && backState.progress.value != 0f) {
            backState.progress.snapTo(0f)
        }
    }

    AppPredictiveBackHandler(
        enabled = visible,
        state = backState,
        onBack = { currentOnDismiss() }
    )

    AnimatedVisibility(
        visible = visible,
        modifier = modifier.fillMaxSize(),
        enter = slideInHorizontally(
            animationSpec = tween(
                durationMillis = PredictiveBackDefaults.ENTER_MS,
                easing = PredictiveBackDefaults.EmphasizedDecelerate
            )
        ) { w -> (w * 0.24f).toInt().coerceAtLeast(30) } +
            scaleIn(
                initialScale = 0.97f,
                animationSpec = tween(
                    durationMillis = PredictiveBackDefaults.ENTER_MS,
                    easing = PredictiveBackDefaults.EmphasizedDecelerate
                )
            ) +
            fadeIn(tween(PredictiveBackDefaults.ENTER_MS * 2 / 3)),
        exit = slideOutHorizontally(
            animationSpec = tween(
                durationMillis = PredictiveBackDefaults.EXIT_MS,
                easing = PredictiveBackDefaults.EmphasizedAccelerate
            )
        ) { w ->
            val dir = if (backState.swipeEdge == PredictiveBackDefaults.EDGE_LEFT) 1 else -1
            dir * (w * 0.56f).toInt().coerceAtLeast(48)
        } +
            scaleOut(
                targetScale = PredictiveBackDefaults.CARD_MIN_SCALE,
                animationSpec = tween(
                    durationMillis = PredictiveBackDefaults.EXIT_MS,
                    easing = PredictiveBackDefaults.EmphasizedAccelerate
                )
            ) +
            fadeOut(tween(PredictiveBackDefaults.EXIT_MS))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    val p = backState.progress.value
                    if (p > 0.002f) {
                        drawRect(
                            Color.Black.copy(
                                alpha = PredictiveBackDefaults.UNDERLAY_SCRIM_MAX_ALPHA * (1f - p)
                            )
                        )
                    }
                }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .predictiveBackCard(state = backState)
            ) {
                content()
            }
        }
    }
}

/**
 * Lightweight zero-recomposition predictive back wrapper for mounted sub-views
 * (G-photos album drilldown, fullscreen photo/video viewer).
 */
@Composable
fun PredictiveBackSurface(
    enabled: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    minScale: Float = PredictiveBackDefaults.CARD_MIN_SCALE,
    travelFraction: Float = PredictiveBackDefaults.CARD_TRAVEL_FRACTION,
    fadeOutFactor: Float = 0.16f,
    showUnderlayScrim: Boolean = false,
    content: @Composable () -> Unit
) {
    val backState = rememberPredictiveBackCardState()
    LaunchedEffect(enabled) {
        if (!enabled && backState.progress.value != 0f) {
            backState.progress.snapTo(0f)
        }
    }
    AppPredictiveBackHandler(
        enabled = enabled,
        state = backState,
        onBack = onBack
    )
    Box(
        modifier = modifier
            .fillMaxSize()
            .then(
                if (showUnderlayScrim) {
                    Modifier.drawBehind {
                        val p = backState.progress.value
                        if (p > 0.002f) {
                            drawRect(Color.Black.copy(alpha = 0.48f * (1f - p)))
                        }
                    }
                } else {
                    Modifier
                }
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .predictiveBackCard(
                    state = backState,
                    minScale = minScale,
                    travelFraction = travelFraction,
                    fadeOutFactor = fadeOutFactor
                )
        ) {
            content()
        }
    }
}
