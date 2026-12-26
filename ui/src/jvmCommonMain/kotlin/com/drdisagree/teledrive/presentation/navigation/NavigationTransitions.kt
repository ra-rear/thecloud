package com.drdisagree.teledrive.presentation.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.ui.unit.IntOffset
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.toRoute
import com.drdisagree.teledrive.presentation.common.PredictiveBackDefaults

object NavigationTransitions {

    private val EmphasizedDecelerate = PredictiveBackDefaults.EmphasizedDecelerate
    private val EmphasizedAccelerate = PredictiveBackDefaults.EmphasizedAccelerate
    private val FluidAlbumEasing = CubicBezierEasing(0.14f, 0.96f, 0.20f, 1f)

    private const val ENTER_MS = PredictiveBackDefaults.ENTER_MS
    private const val EXIT_MS = PredictiveBackDefaults.EXIT_MS
    private const val ALBUM_ENTER_MS = 295
    private const val ALBUM_EXIT_MS = 210
    private const val PREVIEW_ENTER_MS = 220
    private const val PREVIEW_EXIT_MS = 165

    // Cached specs avoid per-navigation allocations.
    private val enterOffsetSpec = tween<IntOffset>(ENTER_MS, easing = EmphasizedDecelerate)
    private val exitOffsetSpec = tween<IntOffset>(EXIT_MS, easing = EmphasizedAccelerate)
    private val enterFloatSpec = tween<Float>(ENTER_MS, easing = EmphasizedDecelerate)
    private val exitFloatSpec = tween<Float>(EXIT_MS, easing = EmphasizedAccelerate)
    private val albumEnterFloatSpec = tween<Float>(ALBUM_ENTER_MS, easing = FluidAlbumEasing)
    private val albumEnterOffsetSpec = tween<IntOffset>(ALBUM_ENTER_MS, easing = FluidAlbumEasing)
    private val albumExitFloatSpec = tween<Float>(ALBUM_EXIT_MS, easing = EmphasizedAccelerate)
    private val albumExitOffsetSpec = tween<IntOffset>(ALBUM_EXIT_MS, easing = EmphasizedAccelerate)
    private val previewEnterFloatSpec = tween<Float>(PREVIEW_ENTER_MS, easing = FluidAlbumEasing)
    private val previewExitFloatSpec = tween<Float>(PREVIEW_EXIT_MS, easing = EmphasizedAccelerate)

    /**
     * Unified dual-pane card push/pop transition used app-wide:
     * - Push: incoming glides in from right; underlying shifts subtly left & dims slightly.
     * - Pop / predictive back: outgoing card peels LEFT & shrinks (matching the MeeTube
     *   right-edge swipe), while the revealed previous screen glides cleanly back from slightly right.
     */
    fun sharedAxisEnter(forward: Boolean): EnterTransition = if (forward) {
        slideInHorizontally(enterOffsetSpec) { fullWidth -> (fullWidth * 0.24f).toInt().coerceAtLeast(30) } +
            scaleIn(initialScale = 0.98f, animationSpec = enterFloatSpec) +
            fadeIn(enterFloatSpec)
    } else {
        slideInHorizontally(enterOffsetSpec) { fullWidth -> (fullWidth * 0.18f).toInt().coerceAtLeast(22) } +
            scaleIn(initialScale = 0.955f, animationSpec = enterFloatSpec) +
            fadeIn(enterFloatSpec, initialAlpha = 0.62f)
    }

    fun sharedAxisExit(forward: Boolean): ExitTransition = if (forward) {
        slideOutHorizontally(exitOffsetSpec) { fullWidth -> -(fullWidth * 0.14f).toInt().coerceAtLeast(18) } +
            scaleOut(targetScale = 0.96f, animationSpec = exitFloatSpec) +
            fadeOut(exitFloatSpec, targetAlpha = 0.68f)
    } else {
        slideOutHorizontally(exitOffsetSpec) { fullWidth -> -(fullWidth * 0.56f).toInt().coerceAtLeast(48) } +
            scaleOut(targetScale = PredictiveBackDefaults.CARD_MIN_SCALE, animationSpec = exitFloatSpec) +
            fadeOut(exitFloatSpec)
    }

    /** Ultra-smooth album open/close transitions shared by TeleDrive & G-photos galleries. */
    fun albumEnter(): EnterTransition =
        scaleIn(initialScale = 0.93f, animationSpec = albumEnterFloatSpec) +
            slideInVertically(albumEnterOffsetSpec) { fullHeight -> (fullHeight * 0.04f).toInt().coerceAtLeast(14) } +
            fadeIn(albumEnterFloatSpec)

    fun albumExit(): ExitTransition =
        scaleOut(targetScale = 0.96f, animationSpec = albumExitFloatSpec) +
            fadeOut(albumExitFloatSpec, targetAlpha = 0.50f)

    fun albumPopEnter(): EnterTransition =
        scaleIn(initialScale = 0.955f, animationSpec = albumEnterFloatSpec) +
            fadeIn(albumEnterFloatSpec, initialAlpha = 0.60f)

    fun albumPopExit(): ExitTransition =
        slideOutHorizontally(albumExitOffsetSpec) { fullWidth -> -(fullWidth * 0.28f).toInt().coerceAtLeast(28) } +
            scaleOut(targetScale = 0.91f, animationSpec = albumExitFloatSpec) +
            fadeOut(albumExitFloatSpec)

    fun fadeThroughEnter(): EnterTransition =
        fadeIn(enterFloatSpec) +
            scaleIn(initialScale = 0.96f, animationSpec = enterFloatSpec)

    fun fadeThroughExit(): ExitTransition = fadeOut(exitFloatSpec)

    fun tabEnterVertical(forward: Boolean): EnterTransition =
        slideInVertically(enterOffsetSpec) { fullHeight -> if (forward) fullHeight else -fullHeight } +
            fadeIn(enterFloatSpec)

    fun tabExitVertical(forward: Boolean): ExitTransition =
        slideOutVertically(exitOffsetSpec) { fullHeight -> if (forward) -fullHeight else fullHeight } +
            fadeOut(exitFloatSpec)

    fun tabEnter(forward: Boolean): EnterTransition =
        slideInHorizontally(enterOffsetSpec) { fullWidth ->
            val offset = (fullWidth * 0.12f).toInt().coerceAtLeast(20)
            if (forward) offset else -offset
        } +
            scaleIn(initialScale = 0.975f, animationSpec = enterFloatSpec) +
            fadeIn(enterFloatSpec)

    fun tabExit(forward: Boolean): ExitTransition =
        slideOutHorizontally(exitOffsetSpec) { fullWidth ->
            val offset = (fullWidth * 0.10f).toInt().coerceAtLeast(18)
            if (forward) -offset else offset
        } +
            scaleOut(targetScale = 0.975f, animationSpec = exitFloatSpec) +
            fadeOut(exitFloatSpec)

    /** Lightweight centered zoom/fade for photo/video viewer (separate from card predictive back). */
    fun previewEnter(): EnterTransition =
        fadeIn(previewEnterFloatSpec) +
            scaleIn(initialScale = 0.91f, animationSpec = previewEnterFloatSpec)

    fun previewExit(): ExitTransition =
        fadeOut(previewExitFloatSpec) +
            scaleOut(targetScale = 0.90f, animationSpec = previewExitFloatSpec)

    fun AnimatedContentTransitionScope<NavBackStackEntry>.isPeerSwitch(): Boolean =
        initialState.isTopLevel() && targetState.isTopLevel()

    fun AnimatedContentTransitionScope<NavBackStackEntry>.movesForward(): Boolean {
        val from = initialState.topLevelIndex() ?: return true
        val to = targetState.topLevelIndex() ?: return true
        return to > from
    }

    private fun NavBackStackEntry.topLevelIndex(): Int? = TopLevelDestination.entries
        .indexOfFirst { destination.hasRoute(it.route::class) }
        .takeIf { it >= 0 }

    private fun NavBackStackEntry.isTopLevel(): Boolean {
        val current = destination
        return when {
            current.hasRoute(Route.Home::class) ||
                current.hasRoute(Route.Gallery::class) ||
                current.hasRoute(Route.Settings::class) -> true

            current.hasRoute(Route.Files::class) -> toRoute<Route.Files>().folderId == null
            else -> false
        }
    }
}
