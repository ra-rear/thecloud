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
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.backhandler.PredictiveBackHandler
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/**
 * Shared tuning constants for the app-wide dual-pane rounded-card predictive back animation.
 * Right-edge swipe peels the top card left (revealing the previous screen on the right);
 * left-edge swipe mirrors it.
 */
object PredictiveBackDefaults {
    const val EDGE_LEFT = 0
    const val EDGE_RIGHT = 1
    val EmphasizedDecelerate = CubicBezierEasing(0.16f, 0.94f, 0.22f, 1f)
    val EmphasizedAccelerate = CubicBezierEasing(0.32f, 0f, 0.80f, 0.16f)
    val CardCornerRadius: Dp = 32.dp
    const val CARD_MIN_SCALE = 0.90f
    const val CARD_TRAVEL_FRACTION = 0.62f
    const val UNDERLAY_SCRIM_MAX_ALPHA = 0.46f
    const val CARD_BORDER_MAX_ALPHA = 0.16f
    const val ENTER_MS = 280
    const val EXIT_MS = 210
    const val COMMIT_MS = 155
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
 * [PredictiveBackHandler]. Tracks live edge progress, springs cleanly back on cancel,
 * and finishes the slide-out animation smoothly before invoking [onBack].
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun AppPredictiveBackHandler(
    enabled: Boolean,
    state: PredictiveBackCardState,
    onBack: () -> Unit
) {
    val currentOnBack by rememberUpdatedState(onBack)
    PredictiveBackHandler(enabled = enabled) { progressFlow ->
        try {
            progressFlow.collect { event ->
                state.swipeEdge = event.swipeEdge
                state.progress.snapTo(event.progress.coerceIn(0f, 1f))
            }
            // User committed the gesture: finish sliding out smoothly before popping.
            state.progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = PredictiveBackDefaults.COMMIT_MS,
                    easing = PredictiveBackDefaults.EmphasizedAccelerate
                )
            )
            currentOnBack()
            state.progress.snapTo(0f)
        } catch (ce: CancellationException) {
            state.progress.animateTo(
                targetValue = 0f,
                animationSpec = spring(dampingRatio = 0.84f, stiffness = 440f)
            )
            throw ce
        }
    }
}

/**
 * Applies GPU-only rounded-card peel transforms matching the MeeTube dual-pane predictive back:
 * - Right-edge swipe (`EDGE_RIGHT`): card slides LEFT, shrinks gently, rounds corners, rim glow.
 * - Left-edge swipe (`EDGE_LEFT`): mirrored slide RIGHT.
 * Zero layout churn and zero clipping cost when [progress] is `0f`.
 */
fun Modifier.predictiveBackCard(
    progress: Float,
    swipeEdge: Int = PredictiveBackDefaults.EDGE_RIGHT,
    maxCornerRadius: Dp = PredictiveBackDefaults.CardCornerRadius,
    minScale: Float = PredictiveBackDefaults.CARD_MIN_SCALE,
    travelFraction: Float = PredictiveBackDefaults.CARD_TRAVEL_FRACTION,
    fadeOutFactor: Float = 0.14f
): Modifier {
    val clamped = progress.coerceIn(0f, 1f)
    if (clamped <= 0.001f) return this
    val direction = if (swipeEdge == PredictiveBackDefaults.EDGE_LEFT) 1f else -1f
    val cornerDp = maxCornerRadius * (clamped * 1.4f).coerceAtMost(1f)
    return this
        .graphicsLayer {
            val scale = 1f - (1f - minScale) * clamped
            scaleX = scale
            scaleY = scale
            translationX = direction * size.width * travelFraction * clamped
            shape = RoundedCornerShape(cornerDp)
            clip = true
            shadowElevation = 28f * clamped
            alpha = (1f - fadeOutFactor * clamped).coerceIn(0f, 1f)
        }
        .drawWithContent {
            drawContent()
            val radiusPx = cornerDp.toPx()
            drawRoundRect(
                color = Color.White.copy(alpha = PredictiveBackDefaults.CARD_BORDER_MAX_ALPHA * clamped),
                cornerRadius = CornerRadius(radiusPx, radiusPx),
                style = Stroke(width = 1.dp.toPx())
            )
        }
}

/**
 * Single reusable container for full-screen overlays (Activity Center, Device Folders,
 * Manage Accounts, etc.) with live dual-pane predictive back and matching tap-back exit.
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
    val scope = rememberCoroutineScope()

    LaunchedEffect(visible) {
        if (visible && backState.progress.value != 0f) {
            backState.progress.snapTo(0f)
        }
    }

    // Intercept back with live progress whenever visible.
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
        ) { w -> (w * 0.28f).toInt().coerceAtLeast(36) } +
            scaleIn(
                initialScale = 0.965f,
                animationSpec = tween(
                    durationMillis = PredictiveBackDefaults.ENTER_MS,
                    easing = PredictiveBackDefaults.EmphasizedDecelerate
                )
            ) +
            fadeIn(tween(PredictiveBackDefaults.ENTER_MS / 2)),
        exit = slideOutHorizontally(
            animationSpec = tween(
                durationMillis = PredictiveBackDefaults.EXIT_MS,
                easing = PredictiveBackDefaults.EmphasizedAccelerate
            )
        ) { w ->
            // Match the live swipe direction if dismissed via predictive back; default to LEFT.
            val dir = if (backState.swipeEdge == PredictiveBackDefaults.EDGE_LEFT) 1 else -1
            dir * (w * 0.58f).toInt().coerceAtLeast(48)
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
        val p = backState.progress.value
        Box(modifier = Modifier.fillMaxSize()) {
            // Subtle dim scrim behind the peeling card so the underlying screen pops smoothly.
            if (p > 0.001f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Color.Black.copy(
                                alpha = PredictiveBackDefaults.UNDERLAY_SCRIM_MAX_ALPHA * (1f - p)
                            )
                        )
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .predictiveBackCard(
                        progress = p,
                        swipeEdge = backState.swipeEdge
                    )
            ) {
                content()
            }
        }
    }

    // Ensure scope stays referenced without leaks if future animated dismiss hooks are added.
    @Suppress("UNUSED_EXPRESSION")
    scope
}

/**
 * Lightweight inline predictive back wrapper for mounted sub-views (e.g., G-photos album
 * drilldown and fullscreen photo/video viewer) so they peel back with the exact same
 * rounded-card slide under the user's finger.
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
    val p = backState.progress.value
    Box(modifier = modifier.fillMaxSize()) {
        if (showUnderlayScrim && p > 0.001f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.50f * (1f - p)))
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .predictiveBackCard(
                    progress = p,
                    swipeEdge = backState.swipeEdge,
                    minScale = minScale,
                    travelFraction = travelFraction,
                    fadeOutFactor = fadeOutFactor
                )
        ) {
            content()
        }
    }
}
