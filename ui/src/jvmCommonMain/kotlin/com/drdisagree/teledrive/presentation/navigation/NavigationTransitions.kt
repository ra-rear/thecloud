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
    private const val ALBUM_ENTER_MS = 320
    private const val ALBUM_EXIT_MS = 230
    private const val PREVIEW_ENTER_MS = 290
    private const val PREVIEW_EXIT_MS = 210

    /**
     * Unified dual-pane card push/pop transition used app-wide:
     * - Push: incoming slides from right; underlying shifts slightly left & scales down.
     * - Pop / predictive back: outgoing card slides LEFT & shrinks (matching the MeeTube
     *   right-edge back peel), while the revealed previous screen glides cleanly in from
     *   slightly right and scales back to 1.0.
     */
    fun sharedAxisEnter(forward: Boolean): EnterTransition = if (forward) {
        slideInHorizontally(
            animationSpec = tween(ENTER_MS, easing = EmphasizedDecelerate)
        ) { fullWidth -> (fullWidth * 0.28f).toInt().coerceAtLeast(36) } +
            scaleIn(
                initialScale = 0.975f,
                animationSpec = tween(ENTER_MS, easing = EmphasizedDecelerate)
            ) +
            fadeIn(tween(ENTER_MS / 2, delayMillis = 20))
    } else {
        // Pop enter: underlying screen revealed from slightly right as top card slides LEFT.
        slideInHorizontally(
            animationSpec = tween(ENTER_MS, easing = EmphasizedDecelerate)
        ) { fullWidth -> (fullWidth * 0.20f).toInt().coerceAtLeast(24) } +
            scaleIn(
                initialScale = 0.935f,
                animationSpec = tween(ENTER_MS, easing = EmphasizedDecelerate)
            ) +
            fadeIn(tween(ENTER_MS * 2 / 3, easing = EmphasizedDecelerate), initialAlpha = 0.55f)
    }

    fun sharedAxisExit(forward: Boolean): ExitTransition = if (forward) {
        slideOutHorizontally(
            animationSpec = tween(EXIT_MS, easing = EmphasizedAccelerate)
        ) { fullWidth -> -(fullWidth * 0.16f).toInt().coerceAtLeast(20) } +
            scaleOut(
                targetScale = 0.945f,
                animationSpec = tween(EXIT_MS, easing = EmphasizedAccelerate)
            ) +
            fadeOut(tween(EXIT_MS, easing = EmphasizedAccelerate), targetAlpha = 0.62f)
    } else {
        // Pop exit: outgoing screen peels LEFT and shrinks smoothly like a card.
        slideOutHorizontally(
            animationSpec = tween(EXIT_MS, easing = EmphasizedAccelerate)
        ) { fullWidth -> -(fullWidth * 0.58f).toInt().coerceAtLeast(48) } +
            scaleOut(
                targetScale = PredictiveBackDefaults.CARD_MIN_SCALE,
                animationSpec = tween(EXIT_MS, easing = EmphasizedAccelerate)
            ) +
            fadeOut(tween(EXIT_MS, easing = EmphasizedAccelerate))
    }

    /** Silky album open transition shared by TeleDrive & G-photos galleries. */
    fun albumEnter(): EnterTransition =
        scaleIn(
            initialScale = 0.90f,
            animationSpec = tween(ALBUM_ENTER_MS, easing = FluidAlbumEasing)
        ) +
            slideInVertically(
                animationSpec = tween(ALBUM_ENTER_MS, easing = FluidAlbumEasing)
            ) { fullHeight -> (fullHeight * 0.05f).toInt().coerceAtLeast(18) } +
            fadeIn(tween(ALBUM_ENTER_MS / 2, easing = FluidAlbumEasing))

    fun albumExit(): ExitTransition =
        scaleOut(
            targetScale = 0.94f,
            animationSpec = tween(ALBUM_EXIT_MS, easing = EmphasizedAccelerate)
        ) +
            fadeOut(tween(ALBUM_EXIT_MS / 2, easing = EmphasizedAccelerate), targetAlpha = 0.45f)

    fun albumPopEnter(): EnterTransition =
        scaleIn(
            initialScale = 0.94f,
            animationSpec = tween(ALBUM_ENTER_MS, easing = FluidAlbumEasing)
        ) +
            fadeIn(tween(ALBUM_ENTER_MS * 2 / 3, easing = FluidAlbumEasing), initialAlpha = 0.55f)

    /** Album close transition: shrinks gently and slides LEFT like a predictive-back card. */
    fun albumPopExit(): ExitTransition =
        slideOutHorizontally(
            animationSpec = tween(ALBUM_EXIT_MS, easing = EmphasizedAccelerate)
        ) { fullWidth -> -(fullWidth * 0.34f).toInt().coerceAtLeast(36) } +
            scaleOut(
                targetScale = 0.88f,
                animationSpec = tween(ALBUM_EXIT_MS, easing = EmphasizedAccelerate)
            ) +
            fadeOut(tween(ALBUM_EXIT_MS, easing = EmphasizedAccelerate))

    fun fadeThroughEnter(): EnterTransition =
        fadeIn(tween(ENTER_MS / 2, delayMillis = EXIT_MS / 3)) +
            scaleIn(
                initialScale = 0.95f,
                animationSpec = tween(ENTER_MS, easing = EmphasizedDecelerate)
            )

    fun fadeThroughExit(): ExitTransition = fadeOut(tween(EXIT_MS / 2))

    fun tabEnterVertical(forward: Boolean): EnterTransition =
        slideInVertically(
            animationSpec = tween(ENTER_MS, easing = EmphasizedDecelerate)
        ) { fullHeight -> if (forward) fullHeight else -fullHeight } +
            fadeIn(tween(ENTER_MS / 2))

    fun tabExitVertical(forward: Boolean): ExitTransition =
        slideOutVertically(
            animationSpec = tween(ENTER_MS, easing = EmphasizedDecelerate)
        ) { fullHeight -> if (forward) -fullHeight else fullHeight } +
            fadeOut(tween(ENTER_MS / 2))

    fun tabEnter(forward: Boolean): EnterTransition =
        slideInHorizontally(
            animationSpec = tween(ENTER_MS, easing = EmphasizedDecelerate)
        ) { fullWidth ->
            val offset = (fullWidth * 0.14f).toInt().coerceAtLeast(24)
            if (forward) offset else -offset
        } +
            scaleIn(
                initialScale = 0.965f,
                animationSpec = tween(ENTER_MS, easing = EmphasizedDecelerate)
            ) +
            fadeIn(tween(ENTER_MS * 2 / 3))

    fun tabExit(forward: Boolean): ExitTransition =
        slideOutHorizontally(
            animationSpec = tween(EXIT_MS, easing = EmphasizedAccelerate)
        ) { fullWidth ->
            val offset = (fullWidth * 0.12f).toInt().coerceAtLeast(20)
            if (forward) -offset else offset
        } +
            scaleOut(
                targetScale = 0.965f,
                animationSpec = tween(EXIT_MS, easing = EmphasizedAccelerate)
            ) +
            fadeOut(tween(EXIT_MS))

    /** Fluent photo/video viewer open & close transitions. */
    fun previewEnter(): EnterTransition =
        fadeIn(tween(PREVIEW_ENTER_MS / 2, easing = FluidAlbumEasing)) +
            scaleIn(
                initialScale = 0.85f,
                animationSpec = tween(PREVIEW_ENTER_MS, easing = FluidAlbumEasing)
            )

    fun previewExit(): ExitTransition =
        fadeOut(tween(PREVIEW_EXIT_MS, easing = EmphasizedAccelerate)) +
            scaleOut(
                targetScale = 0.86f,
                animationSpec = tween(PREVIEW_EXIT_MS, easing = EmphasizedAccelerate)
            )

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
