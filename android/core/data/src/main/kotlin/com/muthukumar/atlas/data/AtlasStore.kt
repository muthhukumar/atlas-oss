package com.muthukumar.atlas.data

import com.google.firebase.firestore.Blob
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.Source as FsSource
import com.muthukumar.atlas.model.Card
import com.muthukumar.atlas.model.CardState
import com.muthukumar.atlas.model.DayStats
import com.muthukumar.atlas.model.Days
import com.muthukumar.atlas.model.Grade
import com.muthukumar.atlas.model.Highlight
import com.muthukumar.atlas.model.Note
import com.muthukumar.atlas.model.ReviewEntry
import com.muthukumar.atlas.model.Scheduler
import com.muthukumar.atlas.model.Settings
import com.muthukumar.atlas.model.Source
import com.muthukumar.atlas.model.Topic
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.tasks.await
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

/** Everything the signed-in user has, live. Lists include deleted items; screens filter. */
data class Library(
    val topics: List<Topic> = emptyList(),
    val sources: List<Source> = emptyList(),
    val highlights: List<Highlight> = emptyList(),
    val notes: List<Note> = emptyList(),
    val cards: List<Card> = emptyList(),
    /** True once every collection has delivered its first snapshot (from cache or server). */
    val loaded: Boolean = false,
) {
    val liveTopics get() = topics.filter { it.deletedAt == null }
    val liveSources get() = sources.filter { it.deletedAt == null }
    val liveCards get() = cards.filter { it.deletedAt == null }
    val liveNotes get() = notes.filter { it.deletedAt == null }
    val liveHighlights get() = highlights.filter { it.deletedAt == null }
    fun topic(id: String?) = id?.let { i -> topics.firstOrNull { it.id == i } }
    fun source(id: String?) = id?.let { i -> sources.firstOrNull { it.id == i } }
}

/**
 * Firestore-backed store for one user (paths in firebase/firestore.rules). Writes go to the local
 * cache first and are never awaited, so every action is instant and works offline; Firestore
 * syncs them later. Everything is held in memory: Atlas is single-user and a few thousand small
 * documents is well within reach.
 */
class AtlasStore(private val uid: String, private val db: FirebaseFirestore = FirebaseFirestore.getInstance()) {
    private val user = db.collection("users").document(uid)
    private fun col(name: String) = user.collection(name)

    private val _library = MutableStateFlow(Library())
    val library: StateFlow<Library> = _library.asStateFlow()

    private val _settings = MutableStateFlow(Settings())
    val settings: StateFlow<Settings> = _settings.asStateFlow()
    private val _settingsLoaded = MutableStateFlow(false)
    val settingsLoaded: StateFlow<Boolean> = _settingsLoaded.asStateFlow()

    private val _stats = MutableStateFlow<Map<String, DayStats>>(emptyMap())
    val stats: StateFlow<Map<String, DayStats>> = _stats.asStateFlow()

    private val registrations = mutableListOf<ListenerRegistration>()
    private val arrived = mutableSetOf<String>()

    fun start() {
        if (registrations.isNotEmpty()) return
        listen("topics") { docs -> _library.update { it.copy(topics = docs.map { (id, m) -> Codec.topic(id, m) }) } }
        listen("sources") { docs -> _library.update { it.copy(sources = docs.map { (id, m) -> Codec.source(id, m) }) } }
        listen("highlights") { docs -> _library.update { it.copy(highlights = docs.map { (id, m) -> Codec.highlight(id, m) }) } }
        listen("notes") { docs -> _library.update { it.copy(notes = docs.map { (id, m) -> Codec.note(id, m) }) } }
        listen("cards") { docs -> _library.update { it.copy(cards = docs.map { (id, m) -> Codec.card(id, m) }) } }
        registrations += user.addSnapshotListener { snap, _ ->
            if (snap != null) {
                _settings.value = Codec.settings(snap.data.orEmpty())
                _settingsLoaded.value = true
            }
        }
        // Insights reads at most ~120 days of aggregates, never the review log.
        val since = Days.key(System.currentTimeMillis() - 400L * 86_400_000L)
        registrations += col("stats").whereGreaterThanOrEqualTo(com.google.firebase.firestore.FieldPath.documentId(), since)
            .addSnapshotListener { snap, _ ->
                if (snap != null) _stats.value = snap.documents.associate { it.id to Codec.stats(it.id, it.data.orEmpty()) }
            }
    }

    private fun listen(name: String, apply: (List<Pair<String, Map<String, Any?>>>) -> Unit) {
        registrations += col(name).addSnapshotListener { snap, _ ->
            if (snap == null) return@addSnapshotListener
            apply(snap.documents.map { it.id to it.data.orEmpty() })
            if (arrived.add(name) && arrived.size == 5) _library.update { it.copy(loaded = true) }
        }
    }

    fun stop() {
        registrations.forEach { it.remove() }
        registrations.clear()
    }

    fun newId(): String = col("sources").document().id

    // ------------------------------------------------------------------ writes (fire and forget)

    fun saveSettings(s: Settings) {
        _settings.value = s
        user.set(Codec.settings(s), SetOptions.merge())
    }

    fun put(t: Topic) { col("topics").document(t.id).set(Codec.topic(t)) }
    fun put(s: Source) { col("sources").document(s.id).set(Codec.source(s)) }
    fun put(h: Highlight) { col("highlights").document(h.id).set(Codec.highlight(h)) }
    fun put(n: Note) { col("notes").document(n.id).set(Codec.note(n)) }
    fun put(c: Card) { col("cards").document(c.id).set(Codec.card(c)) }

    /** Changes a few source fields without rewriting the document (so devices don't overwrite each other's progress). */
    fun patchSource(id: String, fields: Map<String, Any?>) {
        col("sources").document(id).set(fields + ("updatedAt" to System.currentTimeMillis()), SetOptions.merge())
    }

    fun patch(collection: String, id: String, fields: Map<String, Any?>) {
        col(collection).document(id).set(fields, SetOptions.merge())
    }

    /** Erases documents for good (Trash after 30 days). */
    fun erase(collection: String, id: String) { col(collection).document(id).delete() }

    // ------------------------------------------------------------------ review

    /**
     * Grades a card: the card's new FSRS state, a review-log entry and the day's aggregates go in
     * one batch, so Insights never has to scan the log (insights doc, Data).
     */
    fun grade(card: Card, g: Grade, now: Long): ReviewEntry {
        val next = Scheduler.review(card.fsrs, g, now)
        val entry = ReviewEntry(
            id = col("reviewLog").document().id, cardId = card.id, topicId = card.topicId, at = now, grade = g,
            stateBefore = card.fsrs.state, intervalAfterDays = next.scheduledDays, before = card.fsrs,
        )
        val day = Days.key(now)
        val matureReview = card.fsrs.state == CardState.Review
        val inc = mutableMapOf<String, Any?>(
            "reviews" to FieldValue.increment(1),
            "correct" to FieldValue.increment(if (g != Grade.Again) 1 else 0),
        )
        if (card.fsrs.state == CardState.New) inc["introduced"] = FieldValue.increment(1)
        if (matureReview) {
            inc["matureReviews"] = FieldValue.increment(1)
            inc["matureCorrect"] = FieldValue.increment(if (g != Grade.Again) 1 else 0)
        }
        if (next.learned && !card.fsrs.learned) inc["learned"] = FieldValue.increment(1)
        if (next.matured && !card.fsrs.matured) inc["matured"] = FieldValue.increment(1)
        db.batch().apply {
            set(col("cards").document(card.id), mapOf("fsrs" to Codec.fsrs(next), "updatedAt" to now), SetOptions.merge())
            set(col("reviewLog").document(entry.id), Codec.review(entry))
            set(col("stats").document(day), inc, SetOptions.merge())
        }.commit()
        return entry
    }

    /** Reverts the last grade: the card's state is restored and the log entry and counts taken back. */
    fun undoGrade(card: Card, entry: ReviewEntry) {
        val after = Scheduler.review(entry.before, entry.grade, entry.at)
        val day = Days.key(entry.at)
        val dec = mutableMapOf<String, Any?>(
            "reviews" to FieldValue.increment(-1),
            "correct" to FieldValue.increment(if (entry.grade != Grade.Again) -1 else 0),
        )
        if (entry.stateBefore == CardState.New) dec["introduced"] = FieldValue.increment(-1)
        if (entry.stateBefore == CardState.Review) {
            dec["matureReviews"] = FieldValue.increment(-1)
            dec["matureCorrect"] = FieldValue.increment(if (entry.grade != Grade.Again) -1 else 0)
        }
        if (after.learned && !entry.before.learned) dec["learned"] = FieldValue.increment(-1)
        if (after.matured && !entry.before.matured) dec["matured"] = FieldValue.increment(-1)
        db.batch().apply {
            set(col("cards").document(card.id), mapOf("fsrs" to Codec.fsrs(entry.before), "updatedAt" to System.currentTimeMillis()), SetOptions.merge())
            delete(col("reviewLog").document(entry.id))
            set(col("stats").document(day), dec, SetOptions.merge())
        }.commit()
    }

    fun addStat(day: String, field: String, by: Long) {
        col("stats").document(day).set(mapOf(field to FieldValue.increment(by)), SetOptions.merge())
    }

    /** Recent grades, for the learned/matured growth chart (cumulative per week). */
    suspend fun reviewLog(since: Long): List<ReviewEntry> = runCatching {
        col("reviewLog").whereGreaterThanOrEqualTo("at", since).orderBy("at", Query.Direction.ASCENDING).get().await()
            .documents.map { Codec.review(it.id, it.data.orEmpty()) }
    }.getOrDefault(emptyList())

    // ------------------------------------------------------------------ clean-copy chunks

    /** Writes the clean text as gzipped chunks of ≤ 900 KB (offline library doc). */
    fun writeContent(sourceId: String, version: Int, markdown: String) {
        val gz = ByteArrayOutputStream().also { o -> GZIPOutputStream(o).use { it.write(markdown.toByteArray()) } }.toByteArray()
        val parts = gz.toList().chunked(CHUNK).map { it.toByteArray() }.ifEmpty { listOf(ByteArray(0)) }
        val ref = col("sources").document(sourceId).collection("content")
        db.batch().apply {
            parts.forEachIndexed { i, p ->
                set(ref.document(i.toString()), mapOf("n" to i, "version" to version, "data" to Blob.fromBytes(p), "total" to parts.size))
            }
            // Drop leftovers from a longer older version.
            for (i in parts.size until parts.size + 4) delete(ref.document(i.toString()))
        }.commit()
    }

    /** The clean text from Firestore (another device extracted it), or null if it isn't there or is incomplete. */
    suspend fun readContent(sourceId: String): Pair<Int, String>? {
        val snap = runCatching {
            col("sources").document(sourceId).collection("content").get(FsSource.DEFAULT).await()
        }.getOrNull() ?: return null
        val docs = snap.documents.sortedBy { (it.get("n") as? Number)?.toInt() ?: 0 }
        if (docs.isEmpty()) return null
        val total = (docs.first().get("total") as? Number)?.toInt() ?: return null
        val version = (docs.first().get("version") as? Number)?.toInt() ?: 0
        val parts = docs.filter { (it.get("version") as? Number)?.toInt() == version }.take(total)
        if (parts.size < total) return null
        val bytes = ByteArrayOutputStream().apply { parts.forEach { write((it.get("data") as Blob).toBytes()) } }.toByteArray()
        val text = runCatching { GZIPInputStream(ByteArrayInputStream(bytes)).use { it.readBytes().decodeToString() } }.getOrNull() ?: return null
        return version to text
    }

    fun deleteContent(sourceId: String) {
        val ref = col("sources").document(sourceId).collection("content")
        ref.get().addOnSuccessListener { s -> s.documents.forEach { it.reference.delete() } }
    }

    // ------------------------------------------------------------------ web view theme per site

    suspend fun siteTheme(domain: String): Boolean? = runCatching {
        col("siteThemes").document(domain.ifBlank { "_" }).get().await().getBoolean("dark")
    }.getOrNull()

    fun setSiteTheme(domain: String, dark: Boolean) {
        col("siteThemes").document(domain.ifBlank { "_" }).set(mapOf("dark" to dark, "updatedAt" to System.currentTimeMillis()))
    }

    companion object {
        const val CHUNK = 900_000
    }
}
