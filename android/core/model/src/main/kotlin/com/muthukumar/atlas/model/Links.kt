package com.muthukumar.atlas.model

import java.net.URI

/** Link handling for capture: finding a URL in shared text, and normalising it for duplicates. */
object Links {
    private val urlRe = Regex("""https?://[^\s<>"' ]+""", RegexOption.IGNORE_CASE)
    private val trailingJunk = ".,;:!?)]}'\"»”’"

    /** The first http(s) URL in shared or pasted text, without trailing punctuation. */
    fun find(text: String): String? {
        val m = urlRe.find(text) ?: return null
        var u = m.value
        while (u.isNotEmpty() && u.last() in trailingJunk) {
            if (u.last() == ')' && u.count { it == '(' } >= u.count { it == ')' }) break
            u = u.dropLast(1)
        }
        return u.takeIf { runCatching { URI(it).host }.getOrNull()?.contains('.') == true }
    }

    /**
     * The key used to spot duplicates (flow 1, step 3): lowercase host without `www.`/`m.`/`amp.`,
     * no fragment, no `utm_*`/click-id parameters, no trailing slash, no AMP suffix. The scheme is
     * dropped, so http and https match.
     */
    fun normalize(url: String): String {
        val uri = runCatching { URI(url.trim()) }.getOrNull() ?: return url.trim().lowercase()
        var host = (uri.host ?: return url.trim().lowercase()).lowercase()
        for (p in listOf("www.", "m.", "amp.")) if (host.startsWith(p) && host.count { it == '.' } >= 2) host = host.removePrefix(p)
        var path = uri.rawPath.orEmpty()
        for (s in listOf("/amp/", "/amp", ".amp")) if (path.endsWith(s)) path = path.removeSuffix(s)
        path = path.trimEnd('/')
        val query = uri.rawQuery.orEmpty().split('&').filter { it.isNotBlank() }.filterNot { p ->
            val k = p.substringBefore('=').lowercase()
            k.startsWith("utm_") || k in dropParams
        }.sorted()
        val port = if (uri.port == -1 || uri.port == 80 || uri.port == 443) "" else ":${uri.port}"
        return host + port + path + if (query.isEmpty()) "" else "?" + query.joinToString("&")
    }

    private val dropParams = setOf("fbclid", "gclid", "mc_cid", "mc_eid", "ref", "ref_src", "igshid", "si", "amp", "outputtype")

    /** "example.com" for display, without www. */
    fun site(url: String): String = runCatching { URI(url.trim()).host }.getOrNull().orEmpty().lowercase().removePrefix("www.")
}

/** One parsed AI card suggestion. */
data class Suggestion(val front: String, val back: String, val source: String = "")

sealed interface CardParse {
    data class Ok(val cards: List<Suggestion>, val skipped: Int) : CardParse
    data object Empty : CardParse
}

/** Copy → paste AI flows (flows 2 and 3). No API: Atlas only builds prompts and reads replies. */
object Ai {
    const val MAX_WORDS = 12_000

    fun trimWords(text: String, max: Int = MAX_WORDS): Pair<String, Boolean> {
        val words = text.split(Regex("\\s+")).filter { it.isNotEmpty() }
        return if (words.size <= max) text to false else words.take(max).joinToString(" ") to true
    }

    fun cardsPrompt(n: Int, title: String, site: String, text: String): String {
        val (body, trimmed) = trimWords(text)
        return buildString {
            appendLine("You are helping me turn an article into spaced-repetition flashcards.")
            appendLine()
            appendLine("Rules:")
            appendLine("- Write $n cards. Each card tests one idea that matters for understanding the article. No trivia, dates or names unless they are the point.")
            appendLine("- Front: a question I can answer from memory in one or two sentences.")
            appendLine("- Back: the answer, at most 40 words, in plain language.")
            appendLine("- For each card, quote the single sentence from the article it is based on, copied exactly.")
            appendLine("- Output ONLY the cards, in exactly this format, with nothing before or after:")
            appendLine()
            appendLine("===CARD===")
            appendLine("Q: <question>")
            appendLine("A: <answer>")
            appendLine("SOURCE: \"<exact sentence from the article>\"")
            appendLine("===END===")
            appendLine()
            appendLine("ARTICLE")
            appendLine("Title: $title")
            appendLine("Site: $site")
            appendLine("---")
            append(body)
            if (trimmed) { appendLine(); append("(Trimmed to the first 12,000 words)") }
        }
    }

    fun summaryPrompt(title: String, text: String): String {
        val (body, trimmed) = trimWords(text)
        return buildString {
            appendLine("Summarize this article for my notes.")
            appendLine("Output ONLY this, with nothing before or after:")
            appendLine()
            appendLine("===SUMMARY===")
            appendLine("<3–5 sentences, plain language>")
            appendLine("KEY POINTS:")
            appendLine("- <point>")
            appendLine("- <point>")
            appendLine("- <point>")
            appendLine("===END===")
            appendLine()
            appendLine("ARTICLE")
            appendLine("Title: $title")
            appendLine("---")
            append(body)
            if (trimmed) { appendLine(); append("(Trimmed to the first 12,000 words)") }
        }
    }

    /** Strips Markdown decoration chats add: bold markers, bullets and code fences. */
    private fun clean(reply: String): String = reply.lines()
        .filterNot { it.trim().startsWith("```") }
        .joinToString("\n") { line ->
            line.replace("**", "").replace("__", "").replace(Regex("""^\s*(?:[-*•]|\d+\.)\s+(?=(?:Q|A|SOURCE)\s*:|===)"""), "")
        }

    private val blockRe = Regex("""===\s*CARD\s*===(.*?)===\s*END\s*===""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
    private val fieldRe = Regex("""^\s*(Q|A|SOURCE)\s*:\s?(.*)$""", RegexOption.IGNORE_CASE)

    fun parseCards(reply: String): CardParse {
        val blocks = blockRe.findAll(clean(reply)).map { it.groupValues[1] }.toList()
        val cards = mutableListOf<Suggestion>()
        var skipped = 0
        for (b in blocks) {
            val fields = mutableMapOf<String, StringBuilder>()
            var cur: String? = null
            for (line in b.lines()) {
                val m = fieldRe.find(line)
                if (m != null) {
                    cur = m.groupValues[1].uppercase()
                    fields[cur] = StringBuilder(m.groupValues[2].trim())
                } else if (cur != null && line.isNotBlank()) {
                    fields.getValue(cur).append('\n').append(line.trim())
                }
            }
            val q = fields["Q"]?.toString()?.trim().orEmpty()
            val a = fields["A"]?.toString()?.trim().orEmpty()
            if (q.isEmpty() || a.isEmpty()) { skipped++; continue }
            val src = fields["SOURCE"]?.toString()?.trim()?.trim('"', '“', '”', '\'')?.trim().orEmpty()
            cards += Suggestion(q, a, src)
        }
        return if (cards.isEmpty()) CardParse.Empty else CardParse.Ok(cards, skipped)
    }

    private val summaryRe = Regex("""===\s*SUMMARY\s*===(.*?)===\s*END\s*===""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))

    /** The summary block's text (sentences + key points), or null if the reply has none. */
    fun parseSummary(reply: String): String? {
        val m = summaryRe.find(reply.lines().filterNot { it.trim().startsWith("```") }.joinToString("\n")) ?: return null
        return m.groupValues[1].replace("**", "").trim().takeIf { it.isNotEmpty() }
    }

    /** Serialises suggestions left mid-way back to the reply format, so they can be parsed later. */
    fun serialize(cards: List<Suggestion>): String = cards.joinToString("\n") {
        "===CARD===\nQ: ${it.front}\nA: ${it.back}\n" + (if (it.source.isNotEmpty()) "SOURCE: \"${it.source}\"\n" else "") + "===END==="
    }
}

/** Finds an AI card's SOURCE sentence in the article's plain text, tolerating spacing and quote-mark differences. */
object Passage {
    private fun canon(c: Char): Char = when (c) {
        '‘', '’', '´', '`' -> '\''
        '“', '”', '„' -> '"'
        '–', '—' -> '-'
        else -> c.lowercaseChar()
    }

    /** Returns the [start, end) range of [quote] in [text], or null. */
    fun find(text: String, quote: String): IntRange? {
        val q = quote.trim().trimEnd('.', '…')
        if (q.length < 12) return null
        // Build a canonical copy of the text, collapsing runs of whitespace, with a map back to the original.
        val map = IntArray(text.length)
        val sb = StringBuilder()
        var lastSpace = false
        for ((i, ch) in text.withIndex()) {
            if (ch.isWhitespace()) {
                if (!lastSpace) { map[sb.length] = i; sb.append(' ') }
                lastSpace = true
            } else { map[sb.length] = i; sb.append(canon(ch)); lastSpace = false }
        }
        val needle = q.map { if (it.isWhitespace()) ' ' else canon(it) }.joinToString("").replace(Regex(" +"), " ")
        var at = sb.indexOf(needle)
        var len = needle.length
        if (at < 0) {
            // Chats sometimes trim a sentence; fall back to the longest leading chunk of 8 or more words.
            val words = needle.split(' ')
            var n = words.size - 1
            while (n >= 8 && at < 0) {
                val part = words.take(n).joinToString(" ")
                at = sb.indexOf(part); len = part.length; n--
            }
        }
        if (at < 0) return null
        return map[at] until (map[at + len - 1] + 1)
    }
}
