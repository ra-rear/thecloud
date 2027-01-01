package com.drdisagree.teledrive.presentation.preview

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.presentation.components.HorizontalScrollbar
import com.drdisagree.teledrive.presentation.components.VerticalScrollbar
import com.drdisagree.teledrive.presentation.preview.document.SheetContent
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.preview_document_truncated
import org.jetbrains.compose.resources.stringResource

@Composable
fun SpreadsheetPreview(
    sheets: List<SheetContent>,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    searchQuery: String = "",
    activeSearchIndex: Int = 0,
    onSearchStats: ((current: Int, total: Int) -> Unit)? = null
) {
    var selected by rememberSaveable(sheets) { mutableIntStateOf(0) }
    val direction = LocalLayoutDirection.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(
                start = contentPadding.calculateStartPadding(direction),
                top = contentPadding.calculateTopPadding(),
                end = contentPadding.calculateEndPadding(direction)
            )
    ) {
        if (sheets.size > 1) {
            PrimaryScrollableTabRow(
                selectedTabIndex = selected.coerceIn(sheets.indices),
                edgePadding = 0.dp,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                sheets.forEachIndexed { index, sheet ->
                    Tab(
                        selected = index == selected,
                        onClick = { selected = index },
                        text = { Text(sheet.name, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    )
                }
            }
        }
        val sheet = sheets.getOrNull(selected) ?: return@Column
        SheetGrid(
            sheet = sheet,
            bottomPadding = contentPadding.calculateBottomPadding(),
            searchQuery = searchQuery,
            activeSearchIndex = activeSearchIndex,
            onSearchStats = onSearchStats,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun SheetGrid(
    sheet: SheetContent,
    bottomPadding: Dp,
    searchQuery: String,
    activeSearchIndex: Int,
    onSearchStats: ((current: Int, total: Int) -> Unit)?,
    modifier: Modifier
) {
    val columnCount = remember(sheet) { sheet.rows.maxOfOrNull { it.size } ?: 0 }
    val widths = remember(sheet, columnCount) { sheetColumnWidths(sheet, columnCount) }
    val colNames = remember(columnCount) { List(columnCount) { columnName(it) } }
    val rowHeaderWidth = remember(sheet) { (sheet.rows.size.toString().length * 9 + 16).coerceAtLeast(36).dp }
    val vState = rememberLazyListState()
    val hState = rememberScrollState()
    val headerStyle = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium)
    val cellStyle = MaterialTheme.typography.bodySmall
    val headerColor = MaterialTheme.colorScheme.onSurfaceVariant
    val cellColor = MaterialTheme.colorScheme.onSurface
    val dividerColor = MaterialTheme.colorScheme.outlineVariant
    val matchBg = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
    val activeMatchBg = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
    val qLower = remember(searchQuery) { searchQuery.trim().lowercase() }

    val matchedRows = remember(sheet, qLower) {
        if (qLower.isEmpty()) emptyList()
        else sheet.rows.indices.filter { r -> sheet.rows[r].any { it.lowercase().contains(qLower) } }
    }
    val matchedRowSet = remember(matchedRows) { matchedRows.toHashSet() }
    val safeMatchIndex = if (matchedRows.isNotEmpty()) activeSearchIndex.mod(matchedRows.size) else 0
    val activeMatchRow = matchedRows.getOrNull(safeMatchIndex)

    LaunchedEffect(matchedRows, safeMatchIndex, qLower) {
        if (qLower.isEmpty()) {
            onSearchStats?.invoke(0, 0)
        } else {
            onSearchStats?.invoke(if (matchedRows.isNotEmpty()) safeMatchIndex + 1 else 0, matchedRows.size)
            if (activeMatchRow != null) {
                vState.animateScrollToItem(activeMatchRow + 1)
            }
        }
    }

    Column(modifier = modifier.fillMaxWidth().padding(bottom = bottomPadding)) {
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            SelectionContainer {
                LazyColumn(state = vState, modifier = Modifier.fillMaxSize()) {
                    item(key = "sheet-header", contentType = "header") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .heightIn(min = 28.dp)
                                .horizontalScroll(hState)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        ) {
                            CellText(text = "", width = rowHeaderWidth, style = headerStyle, color = headerColor, maxLines = 1)
                            for (c in 0 until columnCount) {
                                VerticalDivider(color = dividerColor, modifier = Modifier.heightIn(min = 24.dp))
                                CellText(text = colNames[c], width = widths[c], style = headerStyle, color = headerColor, maxLines = 1)
                            }
                        }
                        HorizontalDivider(color = dividerColor)
                    }
                    itemsIndexed(
                        items = sheet.rows,
                        key = { index, _ -> "row_$index" },
                        contentType = { _, _ -> "row" }
                    ) { index, row ->
                        val rowBg = when {
                            index == activeMatchRow -> activeMatchBg
                            index in matchedRowSet -> matchBg
                            else -> androidx.compose.ui.graphics.Color.Transparent
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .heightIn(min = 28.dp)
                                .horizontalScroll(hState)
                                .background(rowBg)
                        ) {
                            CellText(text = (index + 1).toString(), width = rowHeaderWidth, style = headerStyle, color = headerColor, maxLines = 1)
                            for (c in 0 until columnCount) {
                                VerticalDivider(color = dividerColor, modifier = Modifier.heightIn(min = 24.dp))
                                CellText(
                                    text = row.getOrNull(c).orEmpty(),
                                    width = widths[c],
                                    style = cellStyle,
                                    color = cellColor,
                                    maxLines = 4
                                )
                            }
                        }
                        HorizontalDivider(color = dividerColor)
                    }
                    if (sheet.truncated) {
                        item(key = "sheet-truncated", contentType = "notice") {
                            Text(
                                text = stringResource(Res.string.preview_document_truncated),
                                style = MaterialTheme.typography.bodySmall,
                                color = headerColor,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }
            }
            VerticalScrollbar(vState)
        }
        HorizontalScrollbar(hState)
    }
}

@Composable
private fun CellText(
    text: String,
    width: Dp,
    style: androidx.compose.ui.text.TextStyle,
    color: androidx.compose.ui.graphics.Color,
    maxLines: Int
) {
    Box(
        modifier = Modifier
            .width(width)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(text = text, style = style, color = color, maxLines = maxLines, overflow = TextOverflow.Ellipsis)
    }
}

private fun sheetColumnWidths(sheet: SheetContent, columns: Int): List<Dp> {
    val sample = sheet.rows.take(300)
    return (0 until columns).map { column ->
        val longest = sample.maxOfOrNull { row ->
            row.getOrNull(column).orEmpty().lineSequence().maxOfOrNull { it.length } ?: 0
        } ?: 0
        (longest * 7 + 14).coerceIn(56, 260).dp
    }
}

private fun columnName(index: Int): String {
    var n = index + 1
    val sb = StringBuilder()
    while (n > 0) {
        val rem = (n - 1) % 26
        sb.insert(0, ('A'.code + rem).toChar())
        n = (n - 1) / 26
    }
    return sb.toString()
}
