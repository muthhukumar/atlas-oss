package com.muthukumar.atlas.data

import com.muthukumar.atlas.model.Card
import com.muthukumar.atlas.model.CardState
import com.muthukumar.atlas.model.ContentState
import com.muthukumar.atlas.model.DayStats
import com.muthukumar.atlas.model.Fsrs
import com.muthukumar.atlas.model.Grade
import com.muthukumar.atlas.model.Highlight
import com.muthukumar.atlas.model.LineSpacing
import com.muthukumar.atlas.model.Note
import com.muthukumar.atlas.model.ReadStatus
import com.muthukumar.atlas.model.ReaderFont
import com.muthukumar.atlas.model.ReaderTheme
import com.muthukumar.atlas.model.ReviewEntry
import com.muthukumar.atlas.model.Settings
import com.muthukumar.atlas.model.Source
import com.muthukumar.atlas.model.ThemeMode
import com.muthukumar.atlas.model.Topic

/**
 * Model ↔ Firestore maps. Field names are the contract with the Mac app (phase 2), so they're
 * spelled out here rather than reflected. Unknown or missing fields fall back to defaults, so an
 * older client never crashes on a newer document.
 */
internal object Codec {
    private fun Map<String, Any?>.str(k: String) = this[k] as? String ?: ""
    private fun Map<String, Any?>.strOrNull(k: String) = (this[k] as? String)?.takeIf { it.isNotEmpty() }
    private fun Map<String, Any?>.long(k: String) = (this[k] as? Number)?.toLong() ?: 0L
    private fun Map<String, Any?>.longOrNull(k: String) = (this[k] as? Number)?.toLong()
    private fun Map<String, Any?>.int(k: String) = (this[k] as? Number)?.toInt() ?: 0
    private fun Map<String, Any?>.dbl(k: String) = (this[k] as? Number)?.toDouble() ?: 0.0
    private fun Map<String, Any?>.bool(k: String) = this[k] as? Boolean ?: false
    @Suppress("UNCHECKED_CAST")
    private fun sub(m: Map<String, Any?>, k: String): Map<String, Any?> = (m[k] as? Map<String, Any?>).orEmpty()

    private inline fun <reified E : Enum<E>> Map<String, Any?>.enum(k: String, def: E): E =
        (this[k] as? String)?.let { v -> enumValues<E>().firstOrNull { it.name.equals(v, ignoreCase = true) } } ?: def

    fun topic(id: String, m: Map<String, Any?>) = Topic(
        id = id, name = m.str("name"), createdAt = m.long("createdAt"), updatedAt = m.long("updatedAt"),
        usedAt = m.long("usedAt"), deletedAt = m.longOrNull("deletedAt"),
    )

    fun topic(t: Topic): Map<String, Any?> = mapOf(
        "name" to t.name, "createdAt" to t.createdAt, "updatedAt" to t.updatedAt, "usedAt" to t.usedAt, "deletedAt" to t.deletedAt,
    )

    fun source(id: String, m: Map<String, Any?>) = Source(
        id = id, url = m.str("url"), normUrl = m.str("normUrl"), title = m.str("title"), site = m.str("site"),
        author = m.str("author"), imageUrl = m.str("imageUrl"), excerpt = m.str("excerpt"), words = m.int("words"),
        minutes = m.int("minutes"), topicId = m.strOrNull("topicId"), status = m.enum("status", ReadStatus.Unread),
        contentState = m.enum("contentState", ContentState.Pending), contentVersion = m.int("contentVersion"),
        contentNote = m.str("contentNote"), attempts = m.int("attempts"), nextRetryAt = m.long("nextRetryAt"),
        progress = m.dbl("progress").toFloat(), position = m.str("position"), summary = m.str("summary"),
        summaryCollapsed = m.bool("summaryCollapsed"), explainAsked = m.bool("explainAsked"),
        pendingSuggestions = m.str("pendingSuggestions"), createdAt = m.long("createdAt"), updatedAt = m.long("updatedAt"),
        openedAt = m.long("openedAt"), doneAt = m.long("doneAt"), deletedAt = m.longOrNull("deletedAt"),
    )

    fun source(s: Source): Map<String, Any?> = mapOf(
        "url" to s.url, "normUrl" to s.normUrl, "title" to s.title, "site" to s.site, "author" to s.author,
        "imageUrl" to s.imageUrl, "excerpt" to s.excerpt, "words" to s.words, "minutes" to s.minutes, "topicId" to s.topicId,
        "status" to s.status.name.lowercase(), "contentState" to s.contentState.name.lowercase(), "contentVersion" to s.contentVersion,
        "contentNote" to s.contentNote, "attempts" to s.attempts, "nextRetryAt" to s.nextRetryAt, "progress" to s.progress.toDouble(),
        "position" to s.position, "summary" to s.summary, "summaryCollapsed" to s.summaryCollapsed, "explainAsked" to s.explainAsked,
        "pendingSuggestions" to s.pendingSuggestions, "createdAt" to s.createdAt, "updatedAt" to s.updatedAt,
        "openedAt" to s.openedAt, "doneAt" to s.doneAt, "deletedAt" to s.deletedAt,
    )

    fun highlight(id: String, m: Map<String, Any?>) = Highlight(
        id = id, sourceId = m.str("sourceId"), quote = m.str("quote"), prefix = m.str("prefix"), suffix = m.str("suffix"),
        startBlock = (m["startBlock"] as? Number)?.toInt() ?: -1, startOffset = m.int("startOffset"),
        endBlock = (m["endBlock"] as? Number)?.toInt() ?: -1, endOffset = m.int("endOffset"),
        createdAt = m.long("createdAt"), deletedAt = m.longOrNull("deletedAt"),
    )

    fun highlight(h: Highlight): Map<String, Any?> = mapOf(
        "sourceId" to h.sourceId, "quote" to h.quote, "prefix" to h.prefix, "suffix" to h.suffix,
        "startBlock" to h.startBlock, "startOffset" to h.startOffset, "endBlock" to h.endBlock, "endOffset" to h.endOffset,
        "createdAt" to h.createdAt, "deletedAt" to h.deletedAt,
    )

    fun note(id: String, m: Map<String, Any?>) = Note(
        id = id, topicId = m.strOrNull("topicId"), sourceId = m.strOrNull("sourceId"), highlightId = m.strOrNull("highlightId"),
        title = m.str("title"), body = m.str("body"), quote = m.str("quote"), pinned = m.bool("pinned"),
        createdAt = m.long("createdAt"), updatedAt = m.long("updatedAt"), deletedAt = m.longOrNull("deletedAt"),
    )

    fun note(n: Note): Map<String, Any?> = mapOf(
        "topicId" to n.topicId, "sourceId" to n.sourceId, "highlightId" to n.highlightId, "title" to n.title, "body" to n.body,
        "quote" to n.quote, "pinned" to n.pinned, "createdAt" to n.createdAt, "updatedAt" to n.updatedAt, "deletedAt" to n.deletedAt,
    )

    private fun fsrs(m: Map<String, Any?>) = Fsrs(
        state = m.enum("state", CardState.New), step = m.int("step"), stability = m.dbl("stability"),
        difficulty = m.dbl("difficulty"), due = m.long("due"), lastReview = m.long("lastReview"), reps = m.int("reps"),
        lapses = m.int("lapses"), scheduledDays = m.int("scheduledDays"), learned = m.bool("learned"), matured = m.bool("matured"),
    )

    fun fsrs(f: Fsrs): Map<String, Any?> = mapOf(
        "state" to f.state.name.lowercase(), "step" to f.step, "stability" to f.stability, "difficulty" to f.difficulty,
        "due" to f.due, "lastReview" to f.lastReview, "reps" to f.reps, "lapses" to f.lapses,
        "scheduledDays" to f.scheduledDays, "learned" to f.learned, "matured" to f.matured,
    )

    fun card(id: String, m: Map<String, Any?>) = Card(
        id = id, front = m.str("front"), back = m.str("back"), topicId = m.strOrNull("topicId"), sourceId = m.strOrNull("sourceId"),
        highlightId = m.strOrNull("highlightId"), quote = m.str("quote"),
        fsrs = fsrs(sub(m, "fsrs")),
        createdAt = m.long("createdAt"), updatedAt = m.long("updatedAt"), deletedAt = m.longOrNull("deletedAt"),
    )

    fun card(c: Card): Map<String, Any?> = mapOf(
        "front" to c.front, "back" to c.back, "topicId" to c.topicId, "sourceId" to c.sourceId, "highlightId" to c.highlightId,
        "quote" to c.quote, "fsrs" to fsrs(c.fsrs), "createdAt" to c.createdAt, "updatedAt" to c.updatedAt, "deletedAt" to c.deletedAt,
    )

    fun review(e: ReviewEntry): Map<String, Any?> = mapOf(
        "cardId" to e.cardId, "topicId" to e.topicId, "at" to e.at, "grade" to e.grade.value,
        "stateBefore" to e.stateBefore.name.lowercase(), "intervalAfter" to e.intervalAfterDays, "before" to fsrs(e.before),
    )

    fun review(id: String, m: Map<String, Any?>) = ReviewEntry(
        id = id, cardId = m.str("cardId"), topicId = m.strOrNull("topicId"), at = m.long("at"),
        grade = Grade.entries.firstOrNull { it.value == m.int("grade") } ?: Grade.Good,
        stateBefore = m.enum("stateBefore", CardState.New), intervalAfterDays = m.int("intervalAfter"),
        before = fsrs(sub(m, "before")),
    )

    fun stats(day: String, m: Map<String, Any?>) = DayStats(
        day = day, reviews = m.int("reviews"), correct = m.int("correct"), matureReviews = m.int("matureReviews"),
        matureCorrect = m.int("matureCorrect"), learned = m.int("learned"), matured = m.int("matured"),
        readingSeconds = m.int("readingSeconds"), sourcesDone = m.int("sourcesDone"), introduced = m.int("introduced"),
    )

    fun settings(m: Map<String, Any?>) = Settings(
        newPerDay = (m["newPerDay"] as? Number)?.toInt() ?: 10, theme = m.enum("theme", ThemeMode.Dark),
        readerFont = m.enum("readerFont", ReaderFont.Literata), readerSize = (m["readerSize"] as? Number)?.toInt() ?: 4,
        readerSpacing = m.enum("readerSpacing", LineSpacing.Normal), readerTheme = m.enum("readerTheme", ReaderTheme.Auto),
        serverUrl = m.str("serverUrl"), firstRunDone = m.bool("firstRunDone"), blockAds = m["blockAds"] as? Boolean ?: true,
    )

    fun settings(s: Settings): Map<String, Any?> = mapOf(
        "newPerDay" to s.newPerDay, "theme" to s.theme.name.lowercase(), "readerFont" to s.readerFont.name.lowercase(),
        "readerSize" to s.readerSize, "readerSpacing" to s.readerSpacing.name.lowercase(),
        "readerTheme" to s.readerTheme.name.lowercase(), "serverUrl" to s.serverUrl, "firstRunDone" to s.firstRunDone, "blockAds" to s.blockAds,
    )
}
