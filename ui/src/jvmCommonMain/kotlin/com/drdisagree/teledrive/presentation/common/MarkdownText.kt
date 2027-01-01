package com.drdisagree.teledrive.presentation.common

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun MarkdownText(
    text: String,
    onOpenUrl: (String) -> Unit,
    modifier: Modifier = Modifier,
    textScale: Float = 1f
) {
    val blocks = remember(text) { parseMarkdownBlocks(text) }
    SelectionContainer {
        Column(modifier = modifier.fillMaxWidth()) {
            for (block in blocks) {
                when (block) {
                    is MdBlock.Heading -> {
                        val style = when (block.level) {
                            1 -> MaterialTheme.typography.headlineSmall
                            2 -> MaterialTheme.typography.titleLarge
                            3 -> MaterialTheme.typography.titleMedium
                            else -> MaterialTheme.typography.titleSmall
                        }
                        Text(
                            text = inlineMarkdown(block.text, onOpenUrl),
                            style = style.copy(fontWeight = FontWeight.SemiBold),
                            modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                        )
                    }
                    is MdBlock.Paragraph -> Text(
                        text = inlineMarkdown(block.text, onOpenUrl),
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = (MaterialTheme.typography.bodyMedium.fontSize.value * textScale).sp),
                        modifier = Modifier.padding(vertical = 2.dp)
                    )
                    is MdBlock.ListItem -> Text(
                        text = buildAnnotatedString {
                            append("• ")
                            append(inlineMarkdown(block.text, onOpenUrl))
                        },
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = (MaterialTheme.typography.bodyMedium.fontSize.value * textScale).sp),
                        modifier = Modifier.padding(start = 12.dp, top = 1.dp, bottom = 1.dp)
                    )
                    is MdBlock.Code -> Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Text(
                            text = block.text,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            modifier = Modifier
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                    is MdBlock.Quote -> {
                        val barColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                        Text(
                            text = inlineMarkdown(block.text, onOpenUrl),
                            style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .padding(vertical = 3.dp)
                                .drawBehind {
                                    drawRect(
                                        color = barColor,
                                        topLeft = Offset.Zero,
                                        size = Size(3.dp.toPx(), size.height)
                                    )
                                }
                                .padding(start = 12.dp, top = 2.dp, bottom = 2.dp)
                        )
                    }
                    MdBlock.Spacer -> Spacer(Modifier.height(6.dp))
                }
            }
        }
    }
}

private sealed interface MdBlock {
    data class Heading(val level: Int, val text: String) : MdBlock
    data class Paragraph(val text: String) : MdBlock
    data class ListItem(val text: String) : MdBlock
    data class Code(val text: String) : MdBlock
    data class Quote(val text: String) : MdBlock
    data object Spacer : MdBlock
}

private val MD_HEADING_REGEX = Regex("^(#{1,6})\\s+(.*)$")
private val MD_NUMBERED_REGEX = Regex("^\\d+\\.\\s+(.*)$")

private fun parseMarkdownBlocks(text: String): List<MdBlock> {
    val out = mutableListOf<MdBlock>()
    val lines = text.replace("\r\n", "\n").split('\n')
    var i = 0
    val para = StringBuilder()
    fun flushPara() {
        val p = para.toString().trim()
        if (p.isNotEmpty()) out.add(MdBlock.Paragraph(p))
        para.clear()
    }
    while (i < lines.size) {
        val line = lines[i]
        val trimmed = line.trim()
        if (trimmed.startsWith("```")) {
            flushPara()
            i++
            val code = StringBuilder()
            while (i < lines.size && !lines[i].trim().startsWith("```")) {
                if (code.isNotEmpty()) code.append('\n')
                code.append(lines[i])
                i++
            }
            if (i < lines.size) i++
            out.add(MdBlock.Code(code.toString()))
            continue
        }
        val heading = MD_HEADING_REGEX.find(trimmed)
        if (heading != null) {
            flushPara()
            out.add(MdBlock.Heading(heading.groupValues[1].length, heading.groupValues[2].trim()))
            i++; continue
        }
        if (trimmed.startsWith("- ") || trimmed.startsWith("* ")) {
            flushPara()
            out.add(MdBlock.ListItem(trimmed.drop(2).trim()))
            i++; continue
        }
        val numbered = MD_NUMBERED_REGEX.find(trimmed)
        if (numbered != null) {
            flushPara()
            out.add(MdBlock.ListItem(numbered.groupValues[1].trim()))
            i++; continue
        }
        if (trimmed.startsWith("> ")) {
            flushPara()
            out.add(MdBlock.Quote(trimmed.drop(2).trim()))
            i++; continue
        }
        if (trimmed.isEmpty()) {
            flushPara()
            if (out.isNotEmpty() && out.last() !is MdBlock.Spacer) out.add(MdBlock.Spacer)
            i++; continue
        }
        if (para.isNotEmpty()) para.append(' ')
        para.append(trimmed)
        i++
    }
    flushPara()
    return out
}

@Composable
private fun inlineMarkdown(text: String, onOpenUrl: (String) -> Unit): AnnotatedString {
    val linkColor = MaterialTheme.colorScheme.primary
    val currentOnOpenUrl by rememberUpdatedState(onOpenUrl)
    return remember(text, linkColor) {
        buildAnnotatedString {
            var i = 0
            while (i < text.length) {
                // link [label](url)
                if (text[i] == '[') {
                    val close = text.indexOf(']', i + 1)
                    val openParen = if (close >= 0 && close + 1 < text.length && text[close + 1] == '(') close + 1 else -1
                    val closeParen = if (openParen >= 0) text.indexOf(')', openParen + 1) else -1
                    if (close >= 0 && openParen >= 0 && closeParen >= 0) {
                        val label = text.substring(i + 1, close)
                        val url = text.substring(openParen + 1, closeParen)
                        withLink(LinkAnnotation.Url(url, TextLinkStyles(style = SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline))) { currentOnOpenUrl((it as LinkAnnotation.Url).url) }) {
                            append(label)
                        }
                        i = closeParen + 1
                        continue
                    }
                }
                // inline code
                if (text[i] == '`') {
                    val end = text.indexOf('`', i + 1)
                    if (end > i + 1) {
                        pushStyle(SpanStyle(fontFamily = FontFamily.Monospace, background = Color(0x1A888888)))
                        append(text.substring(i + 1, end))
                        pop()
                        i = end + 1
                        continue
                    }
                }
                // bold **text**
                if (text.startsWith("**", i)) {
                    val end = text.indexOf("**", i + 2)
                    if (end > i + 2) {
                        pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
                        append(text.substring(i + 2, end))
                        pop()
                        i = end + 2
                        continue
                    }
                }
                // italic *text*
                if (text[i] == '*') {
                    val end = text.indexOf('*', i + 1)
                    if (end > i + 1) {
                        pushStyle(SpanStyle(fontStyle = FontStyle.Italic))
                        append(text.substring(i + 1, end))
                        pop()
                        i = end + 1
                        continue
                    }
                }
                append(text[i])
                i++
            }
        }
    }
}
