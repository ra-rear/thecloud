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
    private val FluidAlbumEasing = CubicBezierEasing(0.16f, 0.94f, 0.22f, 1f)

    private const val ENTER_MS = PredictiveBackDefaults.ENTER_MS
    private const val EXIT_MS = PredictiveBackDefaults.EXIT_MS
    private const val ALBUM_ENTER_MS = 270
    private const val ALBUM_EXIT_MS = 190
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
    private val previewEnterFloatSpec = tween<Float>(PREVIEW_ENTER_MS, easing = FluidAlbumEasing)
    private val previewExitFloatSpec = tween<Float>(PREVIEW_EXIT_MS, easing = EmphasizedAccelerate)

    /**
     * Refined, lightweight Material shared-axis / predictive back transition used app-wide:
     * - Push: subtle slide in from right with smooth scale settle and clean fade.
     * - Pop / back: gentle centered shrink + crisp fade revealing the previous screen smoothly.
     */
    fun sharedAxisEnter(forward: Boolean): EnterTransition = if (forward) {
        slideInHorizontally(enterOffsetSpec) { fullWidth -> (fullWidth * 0.14f).toInt().coerceAtLeast(20) } +
            scaleIn(initialScale = 0.97f, animationSpec = enterFloatSpec) +
            fadeIn(enterFloatSpec)
    } else {
        scaleIn(initialScale = 0.96f, animationSpec = enterFloatSpec) +
            fadeIn(enterFloatSpec, initialAlpha = 0.72f)
    }

    fun sharedAxisExit(forward: Boolean): ExitTransition = if (forward) {
        slideOutHorizontally(exitOffsetSpec) { fullWidth -> -(fullWidth * 0.08f).toInt().coerceAtLeast(12) } +
            scaleOut(targetScale = 0.965f, animationSpec = exitFloatSpec) +
            fadeOut(exitFloatSpec, targetAlpha = 0.72f)
    } else {
        scaleOut(targetScale = PredictiveBackDefaults.CARD_MIN_SCALE, animationSpec = exitFloatSpec) +
            fadeOut(exitFloatSpec)
    }

    /** Smooth album open/close transitions shared by TeleDrive & G-photos galleries. */
    fun albumEnter(): EnterTransition =
        scaleIn(initialScale = 0.93f, animationSpec = albumEnterFloatSpec) +
            slideInVertically(albumEnterOffsetSpec) { fullHeight -> (fullHeight * 0.035f).toInt().coerceAtLeast(12) } +
            fadeIn(albumEnterFloatSpec)

    fun albumExit(): ExitTransition =
        scaleOut(targetScale = 0.965f, animationSpec = albumExitFloatSpec) +
            fadeOut(albumExitFloatSpec, targetAlpha = 0.58f)

    fun albumPopEnter(): EnterTransition =
        scaleIn(initialScale = 0.96f, animationSpec = albumEnterFloatSpec) +
            fadeIn(albumEnterFloatSpec, initialAlpha = 0.70f)

    fun albumPopExit(): ExitTransition =
        scaleOut(targetScale = 0.92f, animationSpec = albumExitFloatSpec) +
            fadeOut(albumExitFloatSpec)

    fun fadeThroughEnter(): EnterTransition =
        fadeIn(enterFloatSpec) +
            scaleIn(initialScale = 0.965f, animationSpec = enterFloatSpec)

    fun fadeThroughExit(): ExitTransition = fadeOut(exitFloatSpec)

    fun tabEnterVertical(forward: Boolean): EnterTransition =
        slideInVertically(enterOffsetSpec) { fullHeight -> if (forward) fullHeight else -fullHeight } +
            fadeIn(enterFloatSpec)

    fun tabExitVertical(forward: Boolean): ExitTransition =
        slideOutVertically(exitOffsetSpec) { fullHeight -> if (forward) -fullHeight else fullHeight } +
            fadeOut(exitFloatSpec)

    fun tabEnter(forward: Boolean): EnterTransition =
        slideInHorizontally(enterOffsetSpec) { fullWidth ->
            val offset = (fullWidth * 0.11f).toInt().coerceAtLeast(18)
            if (forward) offset else -offset
        } +
            scaleIn(initialScale = 0.978f, animationSpec = enterFloatSpec) +
            fadeIn(enterFloatSpec)

    fun tabExit(forward: Boolean): ExitTransition =
        slideOutHorizontally(exitOffsetSpec) { fullWidth ->
            val offset = (fullWidth * 0.09f).toInt().coerceAtLeast(14)
            if (forward) -offset else offset
        } +
            scaleOut(targetScale = 0.978f, animationSpec = exitFloatSpec) +
            fadeOut(exitFloatSpec)

    /** Lightweight centered zoom/fade for photo/video viewer. */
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
