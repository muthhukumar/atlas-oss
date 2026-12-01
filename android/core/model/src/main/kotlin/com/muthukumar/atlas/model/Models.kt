package com.muthukumar.atlas.model

/**
 * Atlas's objects (design/docs/04-ia.md). Every time is epoch millis. A null topicId means the
 * item sits in the Inbox. Deleted items keep [deletedAt] for 30 days (Trash), then go for good.
 */

data class Topic(
    val id: String,
    val name: String,
    val createdAt: Long,
    val updatedAt: Long = createdAt,
    val usedAt: Long = createdAt,
    val deletedAt: Long? = null,
)

enum class ReadStatus { Unread, Reading, Done }

/** Where the clean copy is, as far as the cloud knows. Each device tracks its own on-device copy. */
enum class ContentState { Pending, Extracting, Ready, Failed }

data class Source(
    val id: String,
    val url: String,
    val normUrl: String,
    val title: String = "",
    val site: String = "",
    val author: String = "",
    val imageUrl: String = "",
    val excerpt: String = "",
    val words: Int = 0,
    val minutes: Int = 0,
    val topicId: String? = null,
    val status: ReadStatus = ReadStatus.Unread,
    val contentState: ContentState = ContentState.Pending,
    val contentVersion: Int = 0,
    /** Plain words for a failed or login-walled extraction; never shown in danger colour. */
    val contentNote: String = "",
    val attempts: Int = 0,
    val nextRetryAt: Long = 0,
    /** 0..1, how far you have read. */
    val progress: Float = 0f,
    /** Block index + fraction through that block: where the Reader resumes. */
    val position: String = "",
    val summary: String = "",
    val summaryCollapsed: Boolean = false,
    /** "Explain it back" was offered (answered or skipped); Atlas never asks again. */
    val explainAsked: Boolean = false,
    /** Card suggestions you left mid-way, as raw "===CARD===" text, so nothing is lost. */
    val pendingSuggestions: String = "",
    val createdAt: Long,
    val updatedAt: Long = createdAt,
    val openedAt: Long = 0,
    val doneAt: Long = 0,
    val deletedAt: Long? = null,
) {
    val displayTitle: String get() = title.ifBlank { site.ifBlank { url } }
}

/**
 * A marked passage. Anchored by its exact [quote] plus ~32 characters either side, with the
 * block/offset position as a fast-path hint. If a re-extraction moves the text, the Reader
 * re-finds it by quote and context (reader spec §5).
 */
data class Highlight(
    val id: String,
    val sourceId: String,
    val quote: String,
    val prefix: String = "",
    val suffix: String = "",
    val startBlock: Int = -1,
    val startOffset: Int = 0,
    val endBlock: Int = -1,
    val endOffset: Int = 0,
    val createdAt: Long,
    val deletedAt: Long? = null,
)

data class Note(
    val id: String,
    val topicId: String? = null,
    val sourceId: String? = null,
    val highlightId: String? = null,
    val title: String = "",
    val body: String = "",
    /** The passage this note quotes, kept even if the highlight is removed. */
    val quote: String = "",
    /** "In my own words" notes from Explain it back pin first. */
    val pinned: Boolean = false,
    val createdAt: Long,
    val updatedAt: Long = createdAt,
    val deletedAt: Long? = null,
)

enum class CardState { New, Learning, Review, Relearning }

enum class Grade(val value: Int) { Again(1), Hard(2), Good(3), Easy(4) }

/** FSRS memory state plus scheduling. [due] is epoch millis. */
data class Fsrs(
    val state: CardState = CardState.New,
    val step: Int = 0,
    val stability: Double = 0.0,
    val difficulty: Double = 0.0,
    val due: Long = 0,
    val lastReview: Long = 0,
    val reps: Int = 0,
    val lapses: Int = 0,
    /** Interval in days the last time the card entered Review (for "matured"). */
    val scheduledDays: Int = 0,
    /** Left the learning steps at least once; never resets. */
    val learned: Boolean = false,
    /** Ever reached an interval of 21 days or more; never resets. */
    val matured: Boolean = false,
)

data class Card(
    val id: String,
    val front: String,
    val back: String,
    val topicId: String? = null,
    val sourceId: String? = null,
    val highlightId: String? = null,
    /** The passage the card came from, shown on the back in the reading font. */
    val quote: String = "",
    val fsrs: Fsrs = Fsrs(),
    val createdAt: Long,
    val updatedAt: Long = createdAt,
    val deletedAt: Long? = null,
) {
    val isNew: Boolean get() = fsrs.state == CardState.New
}

data class ReviewEntry(
    val id: String,
    val cardId: String,
    val topicId: String?,
    val at: Long,
    val grade: Grade,
    val stateBefore: CardState,
    val intervalAfterDays: Int,
    /** Snapshot that Undo restores. */
    val before: Fsrs,
)

/** Daily aggregates for Insights, keyed by the 04:00-to-04:00 day (yyyy-MM-dd). */
data class DayStats(
    val day: String,
    val reviews: Int = 0,
    val correct: Int = 0,
    /** Reviews of cards that were in the Review state (the retention denominator). */
    val matureReviews: Int = 0,
    val matureCorrect: Int = 0,
    val learned: Int = 0,
    val matured: Int = 0,
    val readingSeconds: Int = 0,
    val sourcesDone: Int = 0,
    /** New cards seen for the first time (counts against the daily new-card limit). */
    val introduced: Int = 0,
)

enum class ThemeMode { Dark, Light, System }
enum class ReaderFont { Literata, SourceSerif, Newsreader, Geist }
enum class ReaderTheme { Auto, Light, Sepia, Dark }
enum class LineSpacing { Compact, Normal, Relaxed }

data class Settings(
    val newPerDay: Int = 10,
    val theme: ThemeMode = ThemeMode.Dark,
    val readerFont: ReaderFont = ReaderFont.Literata,
    /** 1..8, default 4 (18 sp). */
    val readerSize: Int = 4,
    val readerSpacing: LineSpacing = LineSpacing.Normal,
    val readerTheme: ReaderTheme = ReaderTheme.Auto,
    val serverUrl: String = "",
    val firstRunDone: Boolean = false,
    /** The web-view fallback blocks ad and tracker hosts. */
    val blockAds: Boolean = true,
)
