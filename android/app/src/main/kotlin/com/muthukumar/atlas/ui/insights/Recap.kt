package com.muthukumar.atlas.ui.insights

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.muthukumar.atlas.data.Library
import com.muthukumar.atlas.design.theme.At
import com.muthukumar.atlas.model.DayStats
import com.muthukumar.atlas.model.Days
import com.muthukumar.atlas.model.Streaks
import com.muthukumar.atlas.ui.common.plural
import com.muthukumar.atlas.ui.lists.mastery
import com.muthukumar.atlas.ui.review.streakOf
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * The weekly recap: one or two true sentences built from templates on the phone. At most two
 * facts (finishes and new cards first, then a topic's mastery, then a streak milestone). It never
 * mentions misses, drops or comparisons.
 */
object Recap {
    data class Text(val range: String, val first: String, val second: String?)

    fun build(lib: Library, stats: Map<String, DayStats>, now: Long, weekStart: LocalDate): Text {
        val end = weekStart.plusDays(6)
        val fmt = DateTimeFormatter.ofPattern("d MMM", Locale.getDefault())
        val range = if (weekStart.month == end.month) "${weekStart.dayOfMonth}–${end.format(fmt)}" else "${weekStart.format(fmt)} – ${end.format(fmt)}"
        val from = Days.start(weekStart)
        val to = Days.start(end.plusDays(1))
        val days = (0..6).mapNotNull { stats[weekStart.plusDays(it.toLong()).toString()] }
        val finished = lib.liveSources.count { (it.doneAt ?: 0) in from until to }
        val saved = lib.liveSources.count { it.createdAt in from until to }
        val learned = days.sumOf { it.learned }
        val learnedBefore = stats.filterKeys { it < weekStart.toString() }.values.sumOf { it.learned }
        val reviewed = lib.liveCards.filter { it.fsrs.lastReview in from until to }
        val topTopic = reviewed.groupingBy { it.topicId }.eachCount().maxByOrNull { it.value }?.key?.let { lib.topic(it) }

        val facts = mutableListOf<String>()
        val inTopic = if (topTopic != null && learned > 0) " in ${topTopic.name}" else ""
        when {
            finished > 0 && learned > 0 -> facts += "You finished ${plural(finished, "source")} and learned ${plural(learned, "new card")}$inTopic this week."
            learned > 0 && learnedBefore == 0 -> facts += (if (saved > 0) "You saved ${plural(saved, "source")} and learned your first ${plural(learned, "card")}." else "You learned your first ${plural(learned, "card")}.")
            learned > 0 -> facts += "You learned ${plural(learned, "new card")}$inTopic this week."
            finished > 0 -> facts += "You finished ${plural(finished, "source")} this week."
            saved > 0 -> facts += "You saved ${plural(saved, "source")} this week."
        }
        val m = topTopic?.let { t -> mastery(lib.liveCards.filter { it.topicId == t.id }) } ?: 0f
        val streak = streakOf(stats, now, false)
        when {
            m >= 0.1f -> facts += "${topTopic!!.name} is now ${(m * 100).toInt()}% charted."
            Streaks.isMilestone(streak.current) -> facts += "${streak.current} days in a row."
            learned > 0 && learnedBefore == 0 -> facts += "The map fills in as cards mature, usually after a few weeks."
        }
        if (facts.isEmpty()) {
            val n = lib.liveCards.size
            facts += if (n > 0) "A quiet week. Your ${plural(n, "card")} are here whenever you are." else "A quiet week. Save a link when something catches your eye."
        }
        return Text(range, facts[0], facts.getOrNull(1))
    }

    /** Monday's line on Today: last week's recap in one sentence; tap opens Insights. */
    @Composable
    fun TodayLine(lib: Library, stats: Map<String, DayStats>, now: Long, onOpen: () -> Unit) {
        val lastWeek = Days.weekStart(Days.day(now)).minusWeeks(1)
        val r = remember(lib, stats) { build(lib, stats, now, lastWeek) }
        Column(Modifier.fillMaxWidth().clickable(onClick = onOpen).padding(horizontal = 20.dp, vertical = 10.dp)) {
            Text("Last week · ${r.range}", style = At.type.caption, color = At.colors.textTertiary)
            Text(r.first, style = At.type.callout, color = At.colors.textSecondary)
        }
    }
}
