package com.muthukumar.atlas.model

/**
 * Turns the extraction server's Markdown into the Reader's HTML. Every text block gets a
 * `data-b` index, which highlights use as their position hint. Raw HTML in the input is never
 * passed through: block tags are dropped and inline tags stripped, so the page carries no scripts.
 *
 * The block parser is ported from Kiln (core/design/markdown/Markdown.kt): a dependency-free
 * CommonMark/GFM subset with nested lists, quotes that hold blocks, task items, tables and
 * front matter. Atlas adds image figures (an image alone on its line, with an italic caption
 * line after it) and drops raw HTML block lines.
 */
object Markdown {

    data class Doc(val html: String, val text: String, val words: Int, val images: List<String>)

    sealed interface Block
    data class Heading(val level: Int, val text: String) : Block
    data class Para(val text: String) : Block
    data class Code(val lang: String, val text: String) : Block
    data class Quote(val blocks: List<Block>) : Block
    data class Item(val blocks: List<Block>, val checked: Boolean?)
    data class ListBlock(val ordered: Boolean, val start: Int, val items: List<Item>) : Block
    data class Image(val alt: String, val src: String, val caption: String) : Block
    data class Table(val head: List<String>, val rows: List<List<String>>) : Block
    data object Rule : Block

    private val heading = Regex("^ {0,3}(#{1,6})\\s+(.*?)\\s*#*\\s*$")
    private val rule = Regex("^ {0,3}([-*_])( *\\1){2,}\\s*$")
    private val fence = Regex("^ {0,3}(```+|~~~+)\\s*(\\S*).*$")
    private val bullet = Regex("^( *)([-*+])\\s+(.*)$")
    private val ordered = Regex("^( *)(\\d{1,9})[.)]\\s+(.*)$")
    private val task = Regex("^\\[([ xX])]\\s+(.*)$")
    private val tableSep = Regex("^\\s*\\|?\\s*:?-+:?\\s*(\\|\\s*:?-+:?\\s*)*\\|?\\s*$")
    private val imageLine = Regex("""^\s*!\[([^\]]*)]\(\s*<?([^)\s>]+)>?(?:\s+"([^"]*)")?\s*\)\s*$""")
    private val linkedImageLine = Regex("""^\s*\[!\[([^\]]*)]\(\s*<?([^)\s>]+)>?(?:\s+"([^"]*)")?\s*\)]\([^)]*\)\s*$""")
    private val htmlBlockLine = Regex("""^\s*</?(div|span|section|article|figure|figcaption|picture|source|br|hr|p|iframe|script|style|noscript|svg|video|audio|img)\b[^>]*>\s*$""", RegexOption.IGNORE_CASE)

    fun parse(source: String): List<Block> =
        parseLines(withoutFrontMatter(source.replace("\r\n", "\n").replace("\t", "    ").lines()))

    private fun withoutFrontMatter(lines: List<String>): List<String> {
        if (lines.firstOrNull()?.trim() != "---") return lines
        val end = lines.drop(1).indexOfFirst { it.trim() == "---" || it.trim() == "..." }
        return if (end < 0) lines else lines.drop(end + 2)
    }

    private fun parseLines(lines: List<String>): List<Block> {
        val out = mutableListOf<Block>()
        var i = 0
        while (i < lines.size) {
            val line = lines[i]
            if (line.isBlank()) { i++; continue }
            if (htmlBlockLine.matches(line)) { i++; continue }

            val f = fence.find(line)
            if (f != null) {
                val marker = f.groupValues[1]
                val body = mutableListOf<String>()
                i++
                while (i < lines.size && !lines[i].trimStart().startsWith(marker)) body += lines[i++]
                i++
                out += Code(f.groupValues[2], body.joinToString("\n"))
                continue
            }
            val h = heading.find(line)
            if (h != null) { out += Heading(h.groupValues[1].length, h.groupValues[2]); i++; continue }
            if (rule.matches(line)) { out += Rule; i++; continue }

            val img = imageLine.find(line) ?: linkedImageLine.find(line)
            if (img != null) {
                var caption = img.groupValues[3]
                val next = lines.getOrNull(i + 1)?.trim().orEmpty()
                if (caption.isEmpty() && next.length > 2 && ((next.startsWith("*") && next.endsWith("*")) || (next.startsWith("_") && next.endsWith("_")))) {
                    caption = next.trim('*', '_').trim(); i++
                }
                out += Image(img.groupValues[1], img.groupValues[2], caption); i++; continue
            }

            if (line.trimStart().startsWith(">")) {
                val inner = mutableListOf<String>()
                while (i < lines.size && lines[i].isNotBlank()) { inner += lines[i].trimStart().removePrefix(">").removePrefix(" "); i++ }
                out += Quote(parseLines(inner)); continue
            }

            if (line.contains('|') && i + 1 < lines.size && tableSep.matches(lines[i + 1]) && lines[i + 1].contains('-')) {
                val header = cells(line)
                i += 2
                val rows = mutableListOf<List<String>>()
                while (i < lines.size && lines[i].contains('|') && lines[i].isNotBlank()) rows += cells(lines[i++])
                out += Table(header, rows); continue
            }

            val b = bullet.find(line)
            val o = ordered.find(line)
            if (b != null || o != null) {
                val isOrdered = b == null
                val baseIndent = (b ?: o)!!.groupValues[1].length
                val items = mutableListOf<Item>()
                val start = o?.groupValues?.get(2)?.toIntOrNull() ?: 1
                var current: MutableList<String>? = null
                fun flush() {
                    val c = current ?: return
                    val t = task.find(c.first())
                    if (t != null) { c[0] = t.groupValues[2]; items += Item(parseLines(c), t.groupValues[1] != " ") }
                    else items += Item(parseLines(c), null)
                }
                while (i < lines.size) {
                    val l = lines[i]
                    val m = (if (isOrdered) ordered else bullet).find(l)
                    if (m != null && m.groupValues[1].length <= baseIndent + 1) { flush(); current = mutableListOf(m.groupValues[3]); i++; continue }
                    if (l.isBlank()) {
                        val next = lines.getOrNull(i + 1) ?: break
                        val nextItem = (if (isOrdered) ordered else bullet).find(next)
                        if (next.startsWith("  ") || (nextItem != null && nextItem.groupValues[1].length <= baseIndent + 1)) { current?.add(""); i++; continue }
                        break
                    }
                    val indented = l.length - l.trimStart().length > baseIndent
                    if (indented || (current != null && !isBlockStart(l))) {
                        current?.add(l.drop(minOf(baseIndent + 2, l.length - l.trimStart().length))); i++
                    } else break
                }
                flush()
                out += ListBlock(isOrdered, start, items); continue
            }

            val para = mutableListOf(line.trim())
            i++
            while (i < lines.size && lines[i].isNotBlank() && !isBlockStart(lines[i]) && !htmlBlockLine.matches(lines[i])) para += lines[i++].trim()
            out += Para(para.joinToString(" "))
        }
        return out
    }

    private fun isBlockStart(l: String) = heading.containsMatchIn(l) || fence.matches(l) || rule.matches(l) ||
        l.trimStart().startsWith(">") || bullet.matches(l) || ordered.matches(l) || imageLine.matches(l)

    private fun cells(line: String): List<String> =
        line.trim().removePrefix("|").removeSuffix("|").split(Regex("(?<!\\\\)\\|")).map { it.trim() }

    fun render(md: String, title: String = ""): Doc {
        val blocks = parse(md).let { b ->
            val first = b.firstOrNull()
            // The extractor often repeats the title as the first H1; the Reader draws its own title.
            if (first is Heading && first.level == 1 && title.isNotBlank() && plain(first.text).trim().equals(title.trim(), ignoreCase = true)) b.drop(1) else b
        }
        val html = StringBuilder()
        val text = StringBuilder()
        val images = mutableListOf<String>()
        var b = 0
        fun textBlock(tag: String, inline: String, attrs: String = "") {
            html.append("<$tag data-b=\"$b\"$attrs>").append(inlineHtml(inline)).append("</$tag>\n")
            text.append(plain(inline)).append("\n\n")
            b++
        }
        fun emit(list: List<Block>) {
            for (block in list) when (block) {
                is Heading -> textBlock("h${(block.level + 1).coerceIn(2, 4)}", block.text)
                is Para -> if (block.text.isNotBlank()) textBlock("p", block.text)
                is Quote -> { html.append("<blockquote>"); emit(block.blocks); html.append("</blockquote>\n") }
                is ListBlock -> {
                    html.append(if (block.ordered) (if (block.start != 1) "<ol start=\"${block.start}\">" else "<ol>") else "<ul>")
                    block.items.forEach { item ->
                        val box = when (item.checked) { true -> "☑ "; false -> "☐ "; null -> "" }
                        val only = item.blocks.singleOrNull()
                        if (only is Para) textBlock("li", box + only.text)
                        else if (item.blocks.isEmpty()) Unit
                        else { html.append("<li>"); emit(item.blocks); html.append("</li>\n") }
                    }
                    html.append(if (block.ordered) "</ol>\n" else "</ul>\n")
                }
                is Code -> {
                    html.append("<pre data-b=\"$b\"><code>").append(esc(block.text)).append("</code></pre>\n")
                    text.append(block.text).append("\n\n")
                    b++
                }
                is Image -> if (block.src.startsWith("http")) {
                    images += block.src
                    html.append("<figure><img src=\"").append(attr(block.src)).append("\" alt=\"").append(attr(block.alt)).append("\" loading=\"lazy\">")
                    if (block.caption.isNotBlank()) html.append("<figcaption>").append(inlineHtml(block.caption)).append("</figcaption>")
                    html.append("</figure>\n")
                }
                is Table -> {
                    html.append("<div class=\"table\"><table><thead><tr>")
                    block.head.forEach { html.append("<th>").append(inlineHtml(it)).append("</th>") }
                    html.append("</tr></thead><tbody>")
                    block.rows.forEach { r -> html.append("<tr>"); r.forEach { html.append("<td>").append(inlineHtml(it)).append("</td>") }; html.append("</tr>") }
                    html.append("</tbody></table></div>\n")
                }
                Rule -> html.append("<hr>\n")
            }
        }
        emit(blocks)
        val plainText = text.toString().trim()
        val words = plainText.split(Regex("\\s+")).count { it.isNotEmpty() }
        return Doc(html.toString(), plainText, words, images.distinct())
    }

    /** Plain text of the whole document (for AI prompts and search). */
    fun text(md: String): String = render(md).text

    // ------------------------------------------------------------------ inline

    private fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
    private fun attr(s: String) = esc(s).replace("\"", "&quot;")

    private val inlineImgRe = Regex("""!\[([^\]]*)]\(([^)\s]+)(?:\s+"[^"]*")?\)""")
    private val linkRe = Regex("""\[([^\]]+)]\(\s*<?([^)\s>]+)>?(?:\s+"[^"]*")?\s*\)""")
    private val autoLinkRe = Regex("""<(https?://[^>\s]+)>""")
    private val tagRe = Regex("""</?[a-zA-Z][^>]*>""")
    private val footnoteRe = Regex("""\[\^([^\]]+)]""")

    /** Inline Markdown to plain text, exactly as the Reader's DOM text will read. */
    fun plain(s: String): String {
        var t = s.replace(inlineImgRe, "").replace(tagRe, "")
        t = t.replace(linkRe) { it.groupValues[1] }.replace(autoLinkRe) { it.groupValues[1] }
        t = t.replace(footnoteRe) { it.groupValues[1] }
        t = t.replace(Regex("""(\*\*|__)(.+?)\1"""), "$2").replace(Regex("""(?<![\w*])([*_])(?!\s)(.+?)(?<!\s)\1(?![\w*])"""), "$2")
        t = t.replace(Regex("""~~(.+?)~~"""), "$1").replace(Regex("""`([^`]+)`"""), "$1")
        t = t.replace(Regex("""\\([\\`*_{}\[\]()#+\-.!>|])"""), "$1")
        return decodeEntities(t)
    }

    private fun decodeEntities(s: String) = s.replace("&nbsp;", " ").replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"").replace("&#39;", "'")

    fun inlineHtml(src: String): String {
        // Code spans first, protected from further processing.
        val codes = mutableListOf<String>()
        var s = src.replace(inlineImgRe, "").replace(tagRe, "")
        s = s.replace(Regex("""`([^`]+)`""")) { codes += it.groupValues[1]; "\u0000${codes.size - 1}\u0000" }
        s = decodeEntities(s)
        s = s.replace(Regex("""\\([\\`*_{}\[\]()#+\-.!>|])""")) { "\u0001${it.groupValues[1].first().code}\u0001" }
        s = esc(s)
        val links = mutableListOf<String>()
        s = s.replace(linkRe) {
            links += "<a href=\"${it.groupValues[2].replace("\"", "%22")}\">${it.groupValues[1]}</a>"; "\u0002${links.size - 1}\u0002"
        }
        s = s.replace(Regex("""&lt;(https?://[^&\s]+)&gt;""")) { links += "<a href=\"${it.groupValues[1]}\">${it.groupValues[1]}</a>"; "\u0002${links.size - 1}\u0002" }
        s = s.replace(footnoteRe) { "<sup>${it.groupValues[1]}</sup>" }
        s = s.replace(Regex("""(\*\*|__)(.+?)\1"""), "<strong>$2</strong>")
        s = s.replace(Regex("""(?<![\w*])([*_])(?!\s)(.+?)(?<!\s)\1(?![\w*])"""), "<em>$2</em>")
        s = s.replace(Regex("""~~(.+?)~~"""), "<del>$1</del>")
        // Emphasis inside link text was applied before restoring links; restore now.
        s = s.replace(Regex("\u0002(\\d+)\u0002")) { m ->
            val l = links[m.groupValues[1].toInt()]
            l.replace(Regex("""(\*\*|__)(.+?)\1"""), "<strong>$2</strong>")
        }
        s = s.replace(Regex("\u0001(\\d+)\u0001")) { esc(it.groupValues[1].toInt().toChar().toString()) }
        s = s.replace(Regex("\u0000(\\d+)\u0000")) { "<code>${esc(codes[it.groupValues[1].toInt()])}</code>" }
        return s
    }
}
