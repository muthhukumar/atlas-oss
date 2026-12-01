package com.muthukumar.atlas.ui.reader

import com.muthukumar.atlas.data.ContentStore
import com.muthukumar.atlas.model.Highlight
import com.muthukumar.atlas.model.LineSpacing
import com.muthukumar.atlas.model.Markdown
import com.muthukumar.atlas.model.ReaderFont
import com.muthukumar.atlas.model.ReaderTheme
import com.muthukumar.atlas.model.Settings
import com.muthukumar.atlas.model.Source
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder

/** Reader tokens (atlas.tokens.json → reader.*, highlight.*). */
object ReaderTokens {
    data class Palette(val bg: String, val text: String, val text2: String, val line: String, val code: String, val sel: String, val hl: String, val hlActive: String)

    val dark = Palette("#121212", "#D9D6CF", "#9C978D", "#2A2A2A", "#1C1C1C", "#38383A", "#4A3F14", "#6B5A1A")
    val light = Palette("#FBFBF9", "#1C1C1C", "#66625B", "#E6E4DF", "#F0EFEA", "#D9D9D4", "#FFEB99", "#FFDD55")
    val sepia = Palette("#F4ECD8", "#3B2F22", "#75664F", "#E2D6BB", "#EBE0C6", "#E0D2B0", "#EDD27C", "#E3C055")

    fun palette(t: ReaderTheme, appDark: Boolean) = when (t) {
        ReaderTheme.Auto -> if (appDark) dark else light
        ReaderTheme.Light -> light
        ReaderTheme.Sepia -> sepia
        ReaderTheme.Dark -> dark
    }

    /** Body size and line heights [compact, normal, relaxed] for steps 1–8 (default 4 = 18). */
    private val steps = listOf(15 to intArrayOf(21, 24, 26), 16 to intArrayOf(22, 26, 28), 17 to intArrayOf(24, 27, 30), 18 to intArrayOf(25, 29, 32), 19 to intArrayOf(26, 29, 32), 20 to intArrayOf(27, 31, 34), 22 to intArrayOf(30, 33, 36), 24 to intArrayOf(32, 36, 40))
    const val STEPS = 8

    fun fontStack(f: ReaderFont) = when (f) {
        ReaderFont.Literata -> "\"Literata\", Georgia, serif"
        ReaderFont.SourceSerif -> "\"Source Serif 4\", Georgia, serif"
        ReaderFont.Newsreader -> "\"Newsreader\", Georgia, serif"
        ReaderFont.Geist -> "\"Geist\", system-ui, sans-serif"
    }

    /** CSS variables for the page. Newsreader runs small (×1.06, +0.05 lh); Geist runs loose (−0.05 lh). */
    fun vars(s: Settings, appDark: Boolean, top: Int): Map<String, String> {
        val (size, lhs) = steps[(s.readerSize - 1).coerceIn(0, STEPS - 1)]
        val lh = lhs[s.readerSpacing.ordinal].toFloat()
        val (k, dlh) = when (s.readerFont) { ReaderFont.Newsreader -> 1.06f to 0.05f; ReaderFont.Geist -> 1f to -0.05f; else -> 1f to 0f }
        val p = palette(s.readerTheme, appDark)
        return mapOf(
            "--bg" to p.bg, "--text" to p.text, "--text2" to p.text2, "--line" to p.line, "--code" to p.code, "--sel" to p.sel,
            "--hl" to p.hl, "--hl-active" to p.hlActive, "--font" to fontStack(s.readerFont),
            "--size" to "%.2fpx".format(size * k), "--lh" to "%.2fpx".format(lh + dlh * size), "--top" to "${top}px",
        )
    }

    fun sizeOf(step: Int) = steps[(step - 1).coerceIn(0, STEPS - 1)].first

    private fun svg(stroke: String, vararg paths: String): String {
        val body = paths.joinToString("") { "<path d='$it' fill='none' stroke='$stroke' stroke-width='2' stroke-linecap='round' stroke-linejoin='round'/>" }
        return "data:image/svg+xml;utf8," + URLEncoder.encode("<svg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 24 24'>$body</svg>", "UTF-8").replace("+", "%20")
    }

    /** The note glyph (in text-2) and card glyph (in text) for a palette. */
    fun glyphs(p: Palette) = svg(p.text2, "M16 3H5a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2V8Z", "M15 3v4a2 2 0 0 0 2 2h4") to
        svg(p.text, "M4,6h16a2,2 0 0 1 2,2v8a2,2 0 0 1 -2,2h-16a2,2 0 0 1 -2,-2v-8a2,2 0 0 1 2,-2z")
}

/** Builds the Reader's HTML for one source. Images point at the on-phone copy, with the original URL as fallback. */
object ReaderPage {
    const val ORIGIN = "https://appassets.androidplatform.net"

    private fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")

    fun build(source: Source, markdown: String, content: ContentStore, vars: Map<String, String>): String {
        val doc = Markdown.render(markdown, source.title)
        var html = doc.html
        for (url in doc.images) {
            val file = content.imageFile(source.id, url)
            val attr = "src=\"" + esc(url) + "\""
            html = if (file.exists()) html.replace(attr, "src=\"$ORIGIN/content/${source.id}/${file.name}\" data-remote=\"${esc(url)}\"")
            else html.replace(attr, "$attr data-remote=\"${esc(url)}\"")
        }
        val minutes = if (source.minutes > 0) source.minutes else maxOf(1, doc.words / 230)
        val byline = listOf(source.site, source.author, "$minutes min").filter { it.isNotBlank() }.joinToString(" · ")
        val style = vars.entries.joinToString(";") { "${it.key}:${it.value}" }
        val summary = if (source.summary.isBlank()) "" else """
            <section id="summary" class="${if (source.summaryCollapsed) "collapsed" else ""}">
              <div class="label"><span>Summary · from your AI chat</span><span><a class="act" data-act="summary-toggle">${if (source.summaryCollapsed) "Show" else "Hide"}</a> · <a class="act" data-act="summary-edit">Edit</a></span></div>
              <div class="body">${esc(source.summary)}</div>
            </section>""".trimIndent()
        return """<!doctype html><html style="${esc(style)}"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1, maximum-scale=1">
<link rel="stylesheet" href="$ORIGIN/assets/reader/reader.css"></head>
<body><div id="page">
<h1 class="title">${esc(source.displayTitle)}</h1>
<div class="byline">${esc(byline)}</div>
$summary
<div id="article">$html</div>
<div id="end"></div>
</div><script src="$ORIGIN/assets/reader/reader.js"></script></body></html>"""
    }

    /** The end-of-article block: Mark as done / Not yet, or what's next once done. */
    fun endBlock(done: Boolean, explainAsked: Boolean): String =
        if (!done) """<div>Finished reading?</div><button class="primary" data-act="done">Mark as done</button><button data-act="not-yet">Not yet</button>"""
        else """<div>Done.</div>${if (!explainAsked) "<button data-act=\"explain\">Explain it back</button>" else ""}<button data-act="suggest">Suggest cards</button>"""

    fun highlightsJson(list: List<Highlight>, noteIds: Set<String>, cardIds: Set<String>): String = JSONArray().apply {
        list.forEach { h ->
            put(JSONObject().apply {
                put("id", h.id); put("quote", h.quote); put("prefix", h.prefix); put("suffix", h.suffix)
                put("startBlock", h.startBlock); put("startOffset", h.startOffset)
                put("note", h.id in noteIds); put("card", h.id in cardIds)
            })
        }
    }.toString()

    fun js(s: String) = JSONObject.quote(s)
}
