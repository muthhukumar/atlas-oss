package com.muthukumar.atlas.data

import com.muthukumar.atlas.model.Card
import com.muthukumar.atlas.model.ContentState
import com.muthukumar.atlas.model.Days
import com.muthukumar.atlas.model.Highlight
import com.muthukumar.atlas.model.Links
import com.muthukumar.atlas.model.Note
import com.muthukumar.atlas.model.ReadStatus
import com.muthukumar.atlas.model.Source
import com.muthukumar.atlas.model.Topic

sealed interface CaptureResult {
    data class Saved(val source: Source) : CaptureResult
    data class Duplicate(val source: Source) : CaptureResult
    data object NotALink : CaptureResult
}

/** Where a new highlight sits, as the Reader's JS reports it. */
data class Anchor(
    val quote: String,
    val prefix: String,
    val suffix: String,
    val startBlock: Int,
    val startOffset: Int,
    val endBlock: Int,
    val endOffset: Int,
)

/**
 * The operations behind every screen. Writes are optimistic (local cache first); anything that
 * removes something is a soft delete that Undo or Trash can bring back for 30 days.
 */
class Actions(
    private val store: AtlasStore,
    private val content: ContentStore,
    private val requestFetch: (sourceId: String, force: Boolean) -> Unit,
) {
    private val lib get() = store.library.value
    private fun now() = System.currentTimeMillis()

    // ------------------------------------------------------------------ capture

    fun capture(text: String, topicId: String? = null): CaptureResult {
        val url = Links.find(text) ?: return CaptureResult.NotALink
        val norm = Links.normalize(url)
        lib.sources.firstOrNull { it.normUrl == norm && it.deletedAt == null }?.let { return CaptureResult.Duplicate(it) }
        // A deleted copy in Trash comes back instead of making a second one.
        lib.sources.firstOrNull { it.normUrl == norm }?.let { old ->
            val back = old.copy(deletedAt = null, topicId = topicId ?: old.topicId, updatedAt = now())
            store.put(back); requestFetch(back.id, false)
            return CaptureResult.Saved(back)
        }
        val t = now()
        val s = Source(id = store.newId(), url = url, normUrl = norm, title = "", site = Links.site(url), topicId = topicId, createdAt = t)
        store.put(s)
        topicId?.let { touchTopic(it) }
        requestFetch(s.id, false)
        return CaptureResult.Saved(s)
    }

    fun retry(sourceId: String) {
        store.patchSource(sourceId, mapOf("contentState" to ContentState.Pending.name.lowercase(), "attempts" to 0, "nextRetryAt" to 0L))
        requestFetch(sourceId, true)
    }

    // ------------------------------------------------------------------ topics

    fun createTopic(name: String): Topic {
        val t = Topic(id = store.newId(), name = name.trim(), createdAt = now())
        store.put(t)
        return t
    }

    fun renameTopic(id: String, name: String) = store.patch("topics", id, mapOf("name" to name.trim(), "updatedAt" to now()))

    private fun touchTopic(id: String) = store.patch("topics", id, mapOf("usedAt" to now()))

    /** Files a source (and the notes and cards made from it) under a topic, or back in the Inbox. */
    fun setTopic(sourceId: String, topicId: String?) {
        store.patchSource(sourceId, mapOf("topicId" to topicId))
        lib.notes.filter { it.sourceId == sourceId }.forEach { store.patch("notes", it.id, mapOf("topicId" to topicId, "updatedAt" to now())) }
        lib.cards.filter { it.sourceId == sourceId }.forEach { store.patch("cards", it.id, mapOf("topicId" to topicId, "updatedAt" to now())) }
        topicId?.let { touchTopic(it) }
    }

    /** Deletes a topic; what was in it goes back to the Inbox (sources) or stays loose (notes, cards). */
    fun deleteTopic(id: String): () -> Unit {
        val moved = lib.sources.filter { it.topicId == id && it.deletedAt == null }.map { it.id }
        val notes = lib.notes.filter { it.topicId == id && it.sourceId == null }.map { it.id }
        val cards = lib.cards.filter { it.topicId == id && it.sourceId == null }.map { it.id }
        store.patch("topics", id, mapOf("deletedAt" to now()))
        moved.forEach { setTopic(it, null) }
        notes.forEach { store.patch("notes", it, mapOf("deletedAt" to now())) }
        cards.forEach { store.patch("cards", it, mapOf("deletedAt" to now())) }
        return {
            store.patch("topics", id, mapOf("deletedAt" to null))
            moved.forEach { setTopic(it, id) }
            notes.forEach { store.patch("notes", it, mapOf("deletedAt" to null)) }
            cards.forEach { store.patch("cards", it, mapOf("deletedAt" to null)) }
        }
    }

    // ------------------------------------------------------------------ sources

    fun delete(collection: String, id: String): () -> Unit {
        store.patch(collection, id, mapOf("deletedAt" to now()))
        return { restore(collection, id) }
    }

    fun restore(collection: String, id: String) = store.patch(collection, id, mapOf("deletedAt" to null))

    fun opened(s: Source) {
        val f = mutableMapOf<String, Any?>("openedAt" to now())
        if (s.status == ReadStatus.Unread) f["status"] = ReadStatus.Reading.name.lowercase()
        store.patchSource(s.id, f)
    }

    fun markDone(s: Source) {
        store.patchSource(s.id, mapOf("status" to ReadStatus.Done.name.lowercase(), "doneAt" to now(), "progress" to 1.0))
        store.addStat(Days.key(now()), "sourcesDone", 1)
    }

    fun markNotDone(s: Source) {
        store.patchSource(s.id, mapOf("status" to ReadStatus.Reading.name.lowercase(), "doneAt" to 0L))
        if (s.doneAt > 0) store.addStat(Days.key(s.doneAt), "sourcesDone", -1)
    }

    suspend fun savePositionLocal(sourceId: String, position: String, progress: Float) {
        content.dao.putPosition(PositionRow(sourceId, position, progress, now()))
    }

    fun pushPosition(sourceId: String, position: String, progress: Float) {
        store.patchSource(sourceId, mapOf("position" to position, "progress" to progress.toDouble()))
    }

    fun addReadingSeconds(seconds: Int) {
        if (seconds > 0) store.addStat(Days.key(now()), "readingSeconds", seconds.toLong())
    }

    fun setSummary(sourceId: String, summary: String) = store.patchSource(sourceId, mapOf("summary" to summary, "summaryCollapsed" to false))
    fun setSummaryCollapsed(sourceId: String, collapsed: Boolean) = store.patchSource(sourceId, mapOf("summaryCollapsed" to collapsed))
    fun setPendingSuggestions(sourceId: String, raw: String) = store.patchSource(sourceId, mapOf("pendingSuggestions" to raw))

    // ------------------------------------------------------------------ highlights, notes, cards

    fun addHighlight(sourceId: String, a: Anchor): Highlight {
        val h = Highlight(
            id = store.newId(), sourceId = sourceId, quote = a.quote, prefix = a.prefix, suffix = a.suffix,
            startBlock = a.startBlock, startOffset = a.startOffset, endBlock = a.endBlock, endOffset = a.endOffset, createdAt = now(),
        )
        store.put(h)
        return h
    }

    /** Merges an overlapping highlight into a new, wider one; notes and cards move to the new one. */
    fun mergeHighlights(into: Highlight, olds: List<Highlight>) {
        olds.forEach { old ->
            lib.notes.filter { it.highlightId == old.id }.forEach { store.patch("notes", it.id, mapOf("highlightId" to into.id)) }
            lib.cards.filter { it.highlightId == old.id }.forEach { store.patch("cards", it.id, mapOf("highlightId" to into.id)) }
            store.patch("highlights", old.id, mapOf("deletedAt" to now()))
        }
    }

    fun saveNote(n: Note): Note {
        val withTopic = if (n.sourceId != null) n.copy(topicId = lib.source(n.sourceId)?.topicId) else n
        val out = withTopic.copy(updatedAt = now())
        store.put(out)
        return out
    }

    fun newNote(topicId: String?, sourceId: String? = null, highlight: Highlight? = null, body: String = "", title: String = "", pinned: Boolean = false) = Note(
        id = store.newId(), topicId = sourceId?.let { lib.source(it)?.topicId } ?: topicId, sourceId = sourceId,
        highlightId = highlight?.id, quote = highlight?.quote.orEmpty(), body = body, title = title, pinned = pinned, createdAt = now(),
    )

    fun saveCard(c: Card): Card {
        val withTopic = if (c.sourceId != null) c.copy(topicId = lib.source(c.sourceId)?.topicId) else c
        val out = withTopic.copy(updatedAt = now())
        store.put(out)
        return out
    }

    fun newCard(front: String, back: String, topicId: String?, sourceId: String? = null, highlight: Highlight? = null) = Card(
        id = store.newId(), front = front, back = back, topicId = sourceId?.let { lib.source(it)?.topicId } ?: topicId,
        sourceId = sourceId, highlightId = highlight?.id, quote = highlight?.quote.orEmpty(), createdAt = now(),
    )

    /** "Explain it back": saved as a pinned note on the source, titled "In my own words". */
    fun explainBack(s: Source, text: String) {
        if (text.isNotBlank()) saveNote(newNote(s.topicId, s.id, body = text.trim(), title = "In my own words", pinned = true))
        store.patchSource(s.id, mapOf("explainAsked" to true))
    }

    fun skipExplain(s: Source) = store.patchSource(s.id, mapOf("explainAsked" to true))

    // ------------------------------------------------------------------ trash

    /** Erases anything that has been in Trash for 30 days, including its stored copy. */
    suspend fun purgeTrash() {
        val cutoff = now() - 30L * 86_400_000L
        fun old(d: Long?) = d != null && d < cutoff
        lib.topics.filter { old(it.deletedAt) }.forEach { store.erase("topics", it.id) }
        lib.highlights.filter { old(it.deletedAt) }.forEach { store.erase("highlights", it.id) }
        lib.notes.filter { old(it.deletedAt) }.forEach { store.erase("notes", it.id) }
        lib.cards.filter { old(it.deletedAt) }.forEach { store.erase("cards", it.id) }
        lib.sources.filter { old(it.deletedAt) }.forEach {
            store.erase("sources", it.id); store.deleteContent(it.id); content.remove(it.id)
        }
    }
}
