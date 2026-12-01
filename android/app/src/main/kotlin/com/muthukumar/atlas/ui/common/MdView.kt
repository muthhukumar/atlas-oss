package com.muthukumar.atlas.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.muthukumar.atlas.design.theme.At
import com.muthukumar.atlas.model.Markdown

/**
 * Rendered Markdown for notes (N2) and card text, ported from Kiln's MarkdownView onto Atlas's
 * parser. Headings, emphasis, lists, quotes, links, code and tables: the whole formatting surface.
 * Monochrome on purpose: links are underlined, not coloured.
 */
@Composable
fun MdView(markdown: String, modifier: Modifier = Modifier, style: TextStyle = At.type.body) {
    val blocks = remember(markdown) { Markdown.parse(markdown) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        blocks.forEach { MdBlockView(it, style) }
    }
}

@Composable
private fun MdBlockView(block: Markdown.Block, body: TextStyle) {
    val c = At.colors
    val mono = At.type.mono.fontFamily
    val fs = body.fontSize
    when (block) {
        is Markdown.Heading -> {
            val scale = when (block.level) { 1 -> 1.4f; 2 -> 1.22f; 3 -> 1.1f; else -> 1f }
            Text(
                inline(block.text, mono), Modifier.padding(top = if (block.level <= 2) 8.dp else 4.dp),
                style = body.copy(fontSize = fs * scale, lineHeight = fs * scale * 1.25f, fontWeight = if (block.level <= 2) FontWeight.SemiBold else FontWeight.Medium, color = c.text),
            )
        }
        is Markdown.Para -> Text(inline(block.text, mono), style = body.copy(color = c.text))
        is Markdown.Image -> Text("[image${if (block.alt.isNotEmpty()) ": ${block.alt}" else ""}]", style = body.copy(color = c.textTertiary, fontStyle = FontStyle.Italic))
        is Markdown.Code -> Box(
            Modifier.fillMaxWidth().background(c.surface, RoundedCornerShape(8.dp)).border(1.dp, c.line, RoundedCornerShape(8.dp)),
        ) {
            Text(
                block.text, softWrap = false,
                style = TextStyle(fontFamily = mono, fontSize = fs * 0.82f, lineHeight = fs * 1.3f, color = c.text),
                modifier = Modifier.horizontalScroll(rememberScrollState()).padding(12.dp),
            )
        }
        is Markdown.Quote -> Row(Modifier.height(IntrinsicSize.Min)) {
            Box(Modifier.width(2.dp).fillMaxHeight().background(c.lineStrong))
            Column(Modifier.padding(start = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                block.blocks.forEach { MdBlockView(it, body.copy(color = c.textSecondary)) }
            }
        }
        is Markdown.ListBlock -> Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            block.items.forEachIndexed { idx, item ->
                Row {
                    Box(Modifier.widthIn(min = 22.dp).padding(end = 4.dp), contentAlignment = Alignment.TopStart) {
                        val mark = when {
                            item.checked == true -> "☑"
                            item.checked == false -> "☐"
                            block.ordered -> "${block.start + idx}."
                            else -> "•"
                        }
                        Text(mark, style = body.copy(color = c.textSecondary))
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        item.blocks.forEach {
                            if (item.checked == true && it is Markdown.Para) Text(inline(it.text, mono), style = body.copy(color = c.textTertiary, textDecoration = TextDecoration.LineThrough))
                            else MdBlockView(it, body)
                        }
                    }
                }
            }
        }
        is Markdown.Table -> Box(Modifier.horizontalScroll(rememberScrollState()).border(1.dp, c.line, RoundedCornerShape(8.dp))) {
            Column {
                (listOf(block.head) + block.rows).forEachIndexed { r, row ->
                    Row(Modifier.background(if (r == 0) c.surface else Color.Transparent)) {
                        block.head.indices.forEach { i ->
                            Text(
                                inline(row.getOrElse(i) { "" }, mono),
                                style = body.copy(fontSize = fs * 0.86f, fontWeight = if (r == 0) FontWeight.Medium else null, color = c.text),
                                modifier = Modifier.width(140.dp).padding(horizontal = 10.dp, vertical = 7.dp),
                            )
                        }
                    }
                }
            }
        }
        Markdown.Rule -> Box(Modifier.fillMaxWidth().padding(vertical = 6.dp).height(1.dp).background(c.line))
    }
}

private val linkedImage = Regex("\\[!\\[[^\\]]*]\\([^)]*\\)]\\([^)]*\\)")
private val inlineToken = Regex(
    "`([^`]+)`" +
        "|!\\[([^\\]]*)]\\(([^)\\s]+)[^)]*\\)" +
        "|\\[([^\\]]+)]\\(([^)\\s]+)[^)]*\\)" +
        "|<(https?://[^>]+)>" +
        "|\\*\\*(.+?)\\*\\*|__(.+?)__" +
        "|~~(.+?)~~" +
        "|\\*([^*\\s][^*]*?)\\*|(?<![\\w])_([^_\\s][^_]*?)_(?![\\w])",
)
private val escapedMark = Regex("\\\\([!-/:-@\\[-`{-~])")
private fun unescaped(s: String) = s.replace(escapedMark, "$1")

@Composable
private fun inline(text: String, mono: FontFamily?): AnnotatedString {
    val c = At.colors
    return remember(text, c) { buildInline(text, mono, c.surface, c.textSecondary) }
}

/** Inline Markdown → styled text. Only http(s) and mailto links become clickable. */
fun buildInline(text: String, mono: FontFamily?, codeBg: Color, dim: Color): AnnotatedString = buildAnnotatedString {
    fun AnnotatedString.Builder.walk(s: String) {
        var pos = 0
        for (m in inlineToken.findAll(s)) {
            append(unescaped(s.substring(pos, m.range.first)).replace("\n", " "))
            val g = m.groupValues
            when {
                g[1].isNotEmpty() -> withStyle(SpanStyle(fontFamily = mono, background = codeBg, fontSize = 0.88.em)) { append(g[1]) }
                g[3].isNotEmpty() -> withStyle(SpanStyle(color = dim, fontStyle = FontStyle.Italic)) { append("[image${if (g[2].isNotEmpty()) ": ${g[2]}" else ""}]") }
                g[5].isNotEmpty() || g[6].isNotEmpty() -> {
                    val url = g[5].ifEmpty { g[6] }
                    if (url.startsWith("https://") || url.startsWith("http://") || url.startsWith("mailto:")) {
                        withLink(LinkAnnotation.Url(url, TextLinkStyles(SpanStyle(textDecoration = TextDecoration.Underline)))) { walk(g[4].ifEmpty { url }) }
                    } else walk(g[4].ifEmpty { url })
                }
                g[7].isNotEmpty() || g[8].isNotEmpty() -> withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { walk(g[7] + g[8]) }
                g[9].isNotEmpty() -> withStyle(SpanStyle(textDecoration = TextDecoration.LineThrough, color = dim)) { walk(g[9]) }
                else -> withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { walk(g[10] + g[11]) }
            }
            pos = m.range.last + 1
        }
        append(unescaped(s.substring(pos)).replace("\n", " "))
    }
    walk(text.replace(linkedImage, "").trim())
}
