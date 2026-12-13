package com.drdisagree.teledrive.presentation.components.glass

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.presentation.theme.ColorOsStyle

@Composable
fun GlassDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    offset: DpOffset = DpOffset(0.dp, 0.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val backdrop = LocalGlassMenuBackdrop.current
    val intensity = ColorOsStyle.glassIntensity()
    val fallbackContainer = ColorOsStyle.sheetContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh)
        .copy(alpha = (0.94f - 0.24f * intensity).coerceIn(0.66f, 0.96f))

    if (backdrop == null) {
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = onDismissRequest,
            modifier = modifier,
            offset = offset,
            shape = RoundedCornerShape(MENU_CORNER),
            containerColor = fallbackContainer,
            border = ColorOsStyle.glassBorder(emphasized = true),
            content = content
        )
        return
    }
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier.liquidGlass(backdrop, GlassStyles.menu(MENU_CORNER)),
        offset = DpOffset(0.dp, offset.y + MENU_GAP),
        shape = RoundedCornerShape(MENU_CORNER),
        containerColor = Color.Transparent,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        content = content
    )
}

private val MENU_CORNER = 18.dp
private val MENU_GAP = 6.dp
