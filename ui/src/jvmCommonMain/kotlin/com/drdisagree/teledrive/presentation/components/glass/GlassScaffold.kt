package com.drdisagree.teledrive.presentation.components.glass

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.FabPosition
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

@Composable
fun GlassScaffold(
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    snackbarHost: @Composable () -> Unit = {},
    floatingActionButton: @Composable () -> Unit = {},
    floatingActionButtonPosition: FabPosition = FabPosition.End,
    containerColor: Color = MaterialTheme.colorScheme.background,
    contentColor: Color = contentColorFor(containerColor),
    contentWindowInsets: WindowInsets = ScaffoldDefaults.contentWindowInsets,
    /**
     * Reports whether a lazy list/grid owned by this screen is currently scrolling.
     * While true, backdrop recording pauses (see GlassBackdrop.recordingEnabled) so
     * scrolling does not double-raster the whole content every frame.
     */
    backdropScrollActive: @Composable () -> Boolean = { false },
    content: @Composable (PaddingValues) -> Unit
) {
    val backdrop = if (LocalLiquidGlass.current) rememberGlassBackdrop() else null
    CompositionLocalProvider(LocalGlassMenuBackdrop provides backdrop) {
        GlassScaffoldContent(
            backdrop = backdrop,
            backdropScrollActive = backdropScrollActive,
            modifier = modifier,
            topBar = topBar,
            bottomBar = bottomBar,
            snackbarHost = snackbarHost,
            floatingActionButton = floatingActionButton,
            floatingActionButtonPosition = floatingActionButtonPosition,
            containerColor = containerColor,
            contentColor = contentColor,
            contentWindowInsets = contentWindowInsets,
            content = content
        )
    }
}

@Composable
private fun GlassScaffoldContent(
    backdrop: GlassBackdrop?,
    modifier: Modifier,
    topBar: @Composable () -> Unit,
    bottomBar: @Composable () -> Unit,
    snackbarHost: @Composable () -> Unit,
    floatingActionButton: @Composable () -> Unit,
    floatingActionButtonPosition: FabPosition,
    containerColor: Color,
    contentColor: Color,
    contentWindowInsets: WindowInsets,
    backdropScrollActive: @Composable () -> Boolean,
    content: @Composable (PaddingValues) -> Unit
) {
    val backdropScrolling = backdropScrollActive()
    SideEffect {
        backdrop?.recordingEnabled = !backdropScrolling
    }
    Scaffold(
        modifier = modifier,
        topBar = {
            if (backdrop == null) {
                CompositionLocalProvider(LocalGlassBackdrop provides null) { topBar() }
            } else {
                Box(Modifier.glassFade(backdrop, containerColor)) {
                    CompositionLocalProvider(LocalGlassBackdrop provides backdrop) { topBar() }
                }
            }
        },
        bottomBar = bottomBar,
        snackbarHost = snackbarHost,
        floatingActionButton = {
            if (backdrop == null) {
                CompositionLocalProvider(LocalGlassBackdrop provides null) { floatingActionButton() }
            } else {
                CompositionLocalProvider(LocalGlassBackdrop provides backdrop) {
                    floatingActionButton()
                }
            }
        },
        floatingActionButtonPosition = floatingActionButtonPosition,
        containerColor = containerColor,
        contentColor = contentColor,
        contentWindowInsets = contentWindowInsets
    ) { padding ->
        Box(Modifier.fillMaxSize().glassSource(backdrop)) { content(padding) }
    }
}
