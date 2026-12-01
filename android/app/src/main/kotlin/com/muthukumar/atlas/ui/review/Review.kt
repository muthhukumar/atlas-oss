package com.muthukumar.atlas.ui.review

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.muthukumar.atlas.data.Library
import com.muthukumar.atlas.design.components.AtButton
import com.muthukumar.atlas.design.components.AtButtonKind
import com.muthukumar.atlas.design.components.AtDivider
import com.muthukumar.atlas.design.components.AtHeader
import com.muthukumar.atlas.design.components.AtIconButton
import com.muthukumar.atlas.design.components.AtSectionHeader
import com.muthukumar.atlas.design.components.ChartedMeter
import com.muthukumar.atlas.design.components.rememberAtHaptics
import com.muthukumar.atlas.design.icons.AtIcons
import com.muthukumar.atlas.design.theme.At
import com.muthukumar.atlas.model.Card
import com.muthukumar.atlas.model.DayStats
import com.muthukumar.atlas.model.Days
import com.muthukumar.atlas.model.Grade
import com.muthukumar.atlas.model.ReviewEntry
import com.muthukumar.atlas.model.ReviewQueue
import com.muthukumar.atlas.model.Scheduler
import com.muthukumar.atlas.model.Streak
import com.muthukumar.atlas.model.Streaks
import com.muthukumar.atlas.ui.Route
import com.muthukumar.atlas.ui.common.MdView
import com.muthukumar.atlas.ui.common.hidesBarOnScroll
import com.muthukumar.atlas.ui.common.plural
import com.muthukumar.atlas.ui.common.readerFamily
import com.muthukumar.atlas.ui.library
import com.muthukumar.atlas.ui.lists.mastery
import com.muthukumar.atlas.ui.nav
import com.muthukumar.atlas.ui.session
import com.muthukumar.atlas.ui.settings
import java.time.LocalDate
import kotlin.math.max
import kotlin.math.roundToInt

/** Backlog rule (V6): over this many due reviews, no new cards are added and the hub offers a chunk. */
const val BACKLOG = 100
const val CHUNK = 50

/** Today's numbers, shared by the hub, Today and the tab badge. */
data class DayQueue(val reviews: Int, val fresh: Int, val newLeft: Int) {
    val total get() = reviews + fresh
    val minutes get() = max(1, ((reviews * 8 + fresh * 20) / 60.0).roundToInt())
}

fun dayQueue(lib: Library, stats: Map<String, DayStats>, newPerDay: Int, now: Long, topicId: String? = null): DayQueue {
    val start = Days.startOfToday(now)
    val cards = lib.liveCards.filter { topicId == null || it.topicId == topicId }
    val reviews = cards.count { !it.isNew && it.fsrs.due <= now }
    val allReviews = lib.liveCards.count { !it.isNew && it.fsrs.due <= now }
    val introduced = stats[Days.key(now)]?.introduced ?: 0
    val newLeft = if (allReviews > BACKLOG) 0 else max(0, newPerDay - introduced)
    val fresh = minOf(newLeft, cards.count { it.isNew && it.createdAt < start })
    return DayQueue(reviews, fresh, newLeft)
}

/** Days that count toward the streak: any review, or a day you had cards and nothing was due (today only, which is all we can know). */
fun streakOf(stats: Map<String, DayStats>, now: Long, nothingDueToday: Boolean): Streak {
    val counted = stats.filter { it.value.reviews > 0 }.keys.mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }.toMutableSet()
    val today = Days.day(now)
    if (nothingDueToday) counted += today
    return Streaks.compute(counted, today)
}

/** V1, V2, V6: the review hub. */
@Composable
fun ReviewHub(padding: PaddingValues) {
    val session = session()
    val nav = nav()
    val lib by library()
    val s by settings()
    val stats by session.store.stats.collectAsStateWithLifecycle()
    val haptics = rememberAtHaptics()
    val now = remember(lib, stats) { System.currentTimeMillis() }
    val q = dayQueue(lib, stats, s.newPerDay, now)
    val backlog = q.reviews > BACKLOG
    val c = At.colors
    val tomorrow = remember(lib, now) {
        val end = Days.start(Days.day(now).plusDays(1)) + 86_400_000L
        lib.liveCards.count { !it.isNew && it.fsrs.due in (now + 1)..end } + minOf(s.newPerDay, lib.liveCards.count { it.isNew })
    }
    val streak = streakOf(stats, now, q.total == 0 && lib.liveCards.isNotEmpty())

    LazyColumn(Modifier.fillMaxSize().background(c.canvas).hidesBarOnScroll(), contentPadding = PaddingValues(bottom = padding.calculateBottomPadding() + 24.dp)) {
        item {
            AtHeader("Review", Modifier.statusBarsPadding(), actions = { AtIconButton(AtIcons.ChartColumn, "Insights", { nav.push(Route.Insights) }) })
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (q.total == 0) {
                    Text("Nothing due", style = At.type.title1, color = c.text)
                    Text(
                        if (lib.liveCards.isEmpty()) "Cards you make from highlights land here." else "Charted for today. ${plural(tomorrow, "card")} come${if (tomorrow == 1) "s" else ""} due tomorrow.",
                        style = At.type.body, color = c.textSecondary,
                    )
                } else {
                    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("${q.total}", style = At.type.display.copy(fontFeatureSettings = "tnum"), color = c.text)
                        Text(if (backlog) "due" else "due today", style = At.type.body, color = c.textSecondary, modifier = Modifier.padding(bottom = 10.dp))
                    }
                    Text(
                        if (backlog) "from the last few days"
                        else "${plural(q.reviews, "review")} · ${q.fresh} new · about ${q.minutes} min",
                        style = At.type.callout, color = c.textSecondary,
                    )
                    Spacer(Modifier.height(10.dp))
                    if (backlog) {
                        AtButton("Review $CHUNK", { nav.push(Route.Session(limit = CHUNK)) }, Modifier.fillMaxWidth())
                        Text(
                            "Starts with the $CHUNK that have waited longest · review all ${q.total}", style = At.type.footnote, color = c.textTertiary,
                            modifier = Modifier.clickable { nav.push(Route.Session()) }.padding(vertical = 6.dp),
                        )
                    } else AtButton("Start", { nav.push(Route.Session()) }, Modifier.fillMaxWidth())
                }
            }
        }
        val topics = lib.liveTopics.mapNotNull { t ->
            val tq = dayQueue(lib, stats, s.newPerDay, now, t.id)
            if (tq.total > 0) t to tq.total else null
        }
        if (topics.isNotEmpty()) {
            item { AtSectionHeader("By topic", Modifier.padding(top = 18.dp)) }
            items(topics, key = { it.first.id }) { (t, n) ->
                Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(t.name, style = At.type.body, color = c.text, modifier = Modifier.weight(1f))
                    Text("$n", style = At.type.callout.copy(fontFeatureSettings = "tnum"), color = c.textSecondary, modifier = Modifier.padding(end = 12.dp))
                    AtButton("Review", { nav.push(Route.Session(t.id)) }, kind = AtButtonKind.Secondary, small = true)
                }
            }
        }
        item {
            AtSectionHeader("Habit", Modifier.padding(top = 18.dp))
            Row(
                Modifier.fillMaxWidth().clickable { nav.push(Route.Insights) }.padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    when { streak.current == 0 -> "No streak yet"; streak.newRun -> "New run · day ${streak.current}"; else -> "${streak.current}-day streak" },
                    style = At.type.body, color = c.text, modifier = Modifier.weight(1f),
                )
                WeekDots(stats, now, streak)
            }
        }
        item {
            AtDivider(Modifier.padding(top = 8.dp))
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("New cards per day", style = At.type.body, color = c.text)
                    Text("Lowering it never hides cards already in progress.", style = At.type.caption, color = c.textTertiary)
                }
                NewPerDayStepper(s.newPerDay) { n -> haptics.tick(); session.store.saveSettings(s.copy(newPerDay = n)) }
            }
        }
    }
}

@Composable
fun NewPerDayStepper(value: Int, onChange: (Int) -> Unit) {
    val c = At.colors
    val haptics = rememberAtHaptics()
    Row(Modifier.clip(RoundedCornerShape(50)).border(1.dp, c.line, RoundedCornerShape(50)), verticalAlignment = Alignment.CenterVertically) {
        AtIconButton(AtIcons.Minus, "Fewer", { if (value > 0) onChange(value - 1) else haptics.reject() })
        AnimatedContent(value, transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(100)) }, label = "n") { v ->
            Text("$v", style = At.type.bodyStrong.copy(fontFeatureSettings = "tnum"), color = c.text, modifier = Modifier.width(28.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        }
        AtIconButton(AtIcons.Plus, "More", { if (value < 50) onChange(value + 1) else haptics.reject() })
    }
}

/** Seven dots, Monday to Sunday; filled when the day counted, ringed for a grace day. */
@Composable
fun WeekDots(stats: Map<String, DayStats>, now: Long, streak: Streak) {
    val c = At.colors
    val today = Days.day(now)
    val start = Days.weekStart(today)
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        (0 until 7).forEach { i ->
            val d = start.plusDays(i.toLong())
            val done = (stats[d.toString()]?.reviews ?: 0) > 0
            val grace = d in streak.graceDays
            val fill by animateFloatAsState(if (done) 1f else 0f, spring(0.8f, 500f), label = "dot")
            Box(
                Modifier.size(9.dp).clip(CircleShape)
                    .border(1.dp, if (grace) c.textSecondary else if (d.isAfter(today)) c.lineSubtle else c.lineStrong, CircleShape)
                    .background(c.text.copy(alpha = fill)),
            )
        }
    }
}

// ---------------------------------------------------------------------------- session

/** V3–V5: a focused session. The queue is fixed at the start; learning steps due soon come back at the end. */
@Composable
fun SessionScreen(topicId: String?, limit: Int) {
    val session = session()
    val nav = nav()
    val lib by library()
    val s by settings()
    val stats by session.store.stats.collectAsStateWithLifecycle()
    val haptics = rememberAtHaptics()
    val c = At.colors

    val queue = remember { mutableStateListOf<String>() }
    val before = remember { mutableMapOf<String?, Float>() }
    var started by remember { mutableStateOf(false) }
    var countedBefore by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        countedBefore = (stats[Days.key(System.currentTimeMillis())]?.reviews ?: 0) > 0
        val now = System.currentTimeMillis()
        val q = dayQueue(lib, stats, s.newPerDay, now)
        val list = ReviewQueue.build(lib.liveCards, now, q.newLeft, Days.startOfToday(now), topicId, all = topicId == null)
        queue += (if (limit > 0) list.take(limit) else list).map { it.id }
        lib.liveTopics.forEach { t -> before[t.id] = mastery(lib.liveCards.filter { it.topicId == t.id }) }
        started = true
    }
    var index by remember { mutableIntStateOf(0) }
    var revealed by remember { mutableStateOf(false) }
    val history = remember { mutableStateListOf<Pair<Card, ReviewEntry>>() }
    var startedAt by remember { mutableStateOf(System.currentTimeMillis()) }

    BackHandler { nav.pop() }
    if (!started) { Box(Modifier.fillMaxSize().background(c.canvas)); return }

    val done = index >= queue.size
    if (done) {
        // L5: a milestone replaces the headline once, on the session that makes today count.
        val milestone = if (!countedBefore && history.isNotEmpty()) streakOf(stats, System.currentTimeMillis(), true).current.takeIf { Streaks.isMilestone(it) } else null
        SessionDone(lib, before, history.map { it.first }, startedAt, milestone)
        return
    }
    val card = lib.cards.firstOrNull { it.id == queue[index] }
    if (card == null || card.deletedAt != null) { LaunchedEffect(index) { index++ }; return }

    fun grade(g: Grade) {
        val now = System.currentTimeMillis()
        val entry = session.store.grade(card, g, now)
        haptics.complete()
        history += card to entry
        // A learning step that comes due within 20 minutes returns at the end of this session.
        val next = Scheduler.review(card.fsrs, g, now)
        if (next.due - now < 20 * 60_000L) queue += card.id
        revealed = false
        index++
    }

    Column(Modifier.fillMaxSize().background(c.canvas).statusBarsPadding().navigationBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            AtIconButton(AtIcons.X, "End session", { nav.pop() })
            Text("${index + 1} of ${queue.size}", style = At.type.footnote.copy(fontFeatureSettings = "tnum"), color = c.textSecondary, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            AtIconButton(AtIcons.RotateCcw, "Undo last grade", {
                val last = history.removeLastOrNull() ?: return@AtIconButton
                haptics.uncomplete()
                session.store.undoGrade(last.first, last.second)
                // Drop a re-queued copy of that card, then step back to it.
                val requeued = queue.lastIndexOf(last.first.id)
                if (requeued > index - 1 && requeued >= 0 && queue.count { it == last.first.id } > 1) queue.removeAt(requeued)
                index = max(0, index - 1); revealed = true
            }, enabled = history.isNotEmpty())
        }
        val progress by animateFloatAsState(index / queue.size.toFloat().coerceAtLeast(1f), spring(1f, 400f), label = "p")
        Box(Modifier.fillMaxWidth().height(2.dp).background(c.lineSubtle)) {
            Box(Modifier.fillMaxWidth(progress).height(2.dp).background(c.text.copy(alpha = 0.7f)))
        }
        AnimatedContent(
            card.id to index, Modifier.weight(1f),
            transitionSpec = { (slideInHorizontally(tween(220)) { it / 3 } + fadeIn(tween(220))) togetherWith (slideOutHorizontally(tween(180)) { -it / 4 } + fadeOut(tween(160))) },
            label = "card",
        ) { (id, _) ->
            val cc = lib.cards.firstOrNull { it.id == id } ?: return@AnimatedContent
            CardFace(cc, revealed, lib, onReveal = { if (!revealed) { haptics.tick(); revealed = true } })
        }
        // Show answer, then the four grades with their next intervals. Good is the honest default.
        AnimatedContent(revealed, label = "grades", transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) }) { r ->
            if (!r) AtButton("Show answer", { haptics.tick(); revealed = true }, Modifier.fillMaxWidth().padding(16.dp), kind = AtButtonKind.Secondary)
            else {
                val preview = remember(card.id, card.fsrs) { Scheduler.preview(card.fsrs, System.currentTimeMillis()) }
                Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Grade.entries.forEach { g ->
                        GradeButton(g.name, preview[g].orEmpty(), filled = g == Grade.Good, modifier = Modifier.weight(1f)) { grade(g) }
                    }
                }
            }
        }
    }
}

@Composable
private fun CardFace(card: Card, revealed: Boolean, lib: Library, onReveal: () -> Unit) {
    val c = At.colors
    val nav = nav()
    val s by settings()
    Column(
        Modifier.fillMaxSize().clickable(interactionSource = null, indication = null, onClick = onReveal).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Text(
            listOfNotNull(lib.topic(card.topicId)?.name ?: "Inbox", if (card.isNew) "new" else "review").joinToString(" · "),
            style = At.type.caption, color = c.textTertiary,
        )
        MdView(card.front, style = At.type.title3.copy(lineHeight = 28.sp))
        if (!revealed) Text("Tap to show the answer", style = At.type.footnote, color = c.textTertiary)
        AnimatedVisibility(revealed, enter = expandVertically(spring(1f, 700f)) + fadeIn(tween(200)), exit = fadeOut(tween(100))) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                AtDivider()
                MdView(card.back)
                if (card.quote.isNotBlank()) {
                    Row {
                        Box(Modifier.width(2.dp).heightIn(min = 20.dp).background(c.lineStrong))
                        Text(
                            card.quote, maxLines = 8, color = c.textSecondary, modifier = Modifier.padding(start = 12.dp),
                            style = TextStyle(fontFamily = readerFamily(s.readerFont), fontSize = 15.sp, lineHeight = 22.sp, fontStyle = FontStyle.Italic),
                        )
                    }
                    val src = lib.source(card.sourceId)
                    if (src != null && src.deletedAt == null) Text(
                        "View source", style = At.type.footnote, color = c.text,
                        modifier = Modifier.clickable { nav.push(Route.Reader(src.id, card.highlightId, fromReview = true)) }.padding(vertical = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun GradeButton(label: String, interval: String, filled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = At.colors
    Column(
        modifier.heightIn(min = 56.dp).clip(RoundedCornerShape(14.dp)).background(if (filled) c.text else c.surface)
            .clickable(onClick = onClick).padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        Text(label, style = At.type.callout, color = if (filled) c.canvas else c.text)
        Text(interval, style = At.type.caption.copy(fontFeatureSettings = "tnum"), color = if (filled) c.canvas.copy(alpha = 0.7f) else c.textTertiary)
    }
}

/** V5: ground covered. Each reviewed topic's meter fills from its old value, staggered 80 ms. */
@Composable
private fun SessionDone(lib: Library, before: Map<String?, Float>, reviewed: List<Card>, startedAt: Long, milestone: Int?) {
    val nav = nav()
    val c = At.colors
    val haptics = rememberAtHaptics()
    val now = remember { System.currentTimeMillis() }
    val minutes = max(1, ((now - startedAt) / 60_000.0).roundToInt())
    val end = Days.start(Days.day(now).plusDays(1)) + 86_400_000L
    val tomorrow = lib.liveCards.count { !it.isNew && it.fsrs.due in (now + 1)..end }
    val topics = reviewed.mapNotNull { it.topicId }.distinct().mapNotNull { lib.topic(it) }
    val count = reviewed.map { it.id }.distinct().size
    val contour = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(Unit) {
        if (milestone != null) { contour.animateTo(1f, spring(0.9f, 120f)); haptics.complete() }
        else { kotlinx.coroutines.delay(300); haptics.complete() }
    }
    Column(Modifier.fillMaxSize().background(c.canvas).statusBarsPadding().navigationBarsPadding().padding(24.dp)) {
        Spacer(Modifier.weight(0.3f))
        if (milestone != null) com.muthukumar.atlas.design.components.SurveyMark(size = 56.dp, contourProgress = contour.value, modifier = Modifier.padding(bottom = 16.dp))
        Text(
            when { milestone != null -> "$milestone days in a row."; count == 0 -> "Nothing to review"; else -> "Charted for today." },
            style = At.type.title1, color = c.text,
        )
        Spacer(Modifier.height(6.dp))
        if (count > 0) Text("${plural(count, "card")} · $minutes min · $tomorrow due tomorrow", style = At.type.callout, color = c.textSecondary)
        Spacer(Modifier.height(28.dp))
        topics.forEachIndexed { i, t ->
            val after = mastery(lib.liveCards.filter { it.topicId == t.id })
            val from = before[t.id] ?: after
            var go by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) { kotlinx.coroutines.delay(200L + i * 80L); go = true }
            Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(t.name, style = At.type.body, color = c.text, modifier = Modifier.weight(1f))
                Text(
                    if ((from * 100).roundToInt() != (after * 100).roundToInt()) "${(from * 100).roundToInt()}% → ${(after * 100).roundToInt()}%" else "${(after * 100).roundToInt()}%",
                    style = At.type.footnote.copy(fontFeatureSettings = "tnum"), color = c.textSecondary, modifier = Modifier.padding(end = 12.dp),
                )
                ChartedMeter(if (go) after else from, animateFrom = from, width = 72.dp)
            }
        }
        Spacer(Modifier.weight(1f))
        AtButton("Done", { nav.pop() }, Modifier.fillMaxWidth())
    }
}
