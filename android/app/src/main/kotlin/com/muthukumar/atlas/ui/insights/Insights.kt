package com.muthukumar.atlas.ui.insights

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.muthukumar.atlas.data.Library
import com.muthukumar.atlas.design.components.AtDivider
import com.muthukumar.atlas.design.components.AtHeader
import com.muthukumar.atlas.design.components.AtSectionHeader
import com.muthukumar.atlas.design.components.ChartedMeter
import com.muthukumar.atlas.design.components.rememberAtHaptics
import com.muthukumar.atlas.design.theme.At
import com.muthukumar.atlas.model.DayStats
import com.muthukumar.atlas.model.Days
import com.muthukumar.atlas.model.Topic
import com.muthukumar.atlas.ui.Route
import com.muthukumar.atlas.ui.library
import com.muthukumar.atlas.ui.lists.mastery
import com.muthukumar.atlas.ui.nav
import com.muthukumar.atlas.ui.review.dayQueue
import com.muthukumar.atlas.ui.review.streakOf
import com.muthukumar.atlas.ui.session
import com.muthukumar.atlas.ui.settings
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

/** L1–L4, L6: the page opens on the warmest thing, then the habit, growth, retention, forecast, reading and the map. */
@Composable
fun InsightsScreen() {
    val session = session()
    val nav = nav()
    val lib by library()
    val s by settings()
    val stats by session.store.stats.collectAsStateWithLifecycle()
    val now = remember { System.currentTimeMillis() }
    val today = Days.day(now)
    val c = At.colors
    val q = dayQueue(lib, stats, s.newPerDay, now)
    val streak = streakOf(stats, now, q.total == 0 && lib.liveCards.isNotEmpty())
    val recap = remember(lib, stats) { Recap.build(lib, stats, now, Days.weekStart(today)) }

    LazyColumn(Modifier.fillMaxSize().background(c.canvas), contentPadding = PaddingValues(bottom = 40.dp)) {
        item { AtHeader("Insights", Modifier.statusBarsPadding(), large = false, onBack = { nav.pop() }) }
        item {
            Section("This week", recap.range) {
                Text(recap.first, style = At.type.title3, color = c.text)
                recap.second?.let { Text(it, style = At.type.body, color = c.textSecondary) }
            }
        }
        item {
            Section("Streak") {
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${streak.current}", style = At.type.display.copy(fontFeatureSettings = "tnum"), color = c.text)
                    Text(if (streak.newRun) "days in this run" else "days in a row", style = At.type.body, color = c.textSecondary, modifier = Modifier.padding(bottom = 10.dp))
                }
                StreakGrid(stats, today, streak.graceDays)
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    LegendDot(true, "reviewed"); LegendDot(false, "grace day")
                    Box(Modifier.weight(1f))
                    if (streak.longest > streak.current) Text("Longest: ${streak.longest} days", style = At.type.caption, color = c.textTertiary)
                }
            }
        }
        item { Section("Knowledge growth", "12 weeks") { Growth(stats, today) } }
        item { Section("Retention") { Retention(stats, today) } }
        item { Section("Next 7 days") { Forecast(lib, now, s.newPerDay) } }
        item { Section("Reading") { Reading(lib, stats, today) } }
        item { Section("Topic map") { TopicMap(lib) { nav.push(Route.Topic(it)) } } }
    }
}

@Composable
private fun Section(title: String, trailing: String? = null, content: @Composable () -> Unit) {
    AtSectionHeader(title, Modifier.padding(top = 18.dp), trailing = trailing)
    Column(Modifier.padding(horizontal = 20.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { content() }
    AtDivider(Modifier.padding(top = 12.dp))
}

@Composable
private fun LegendDot(filled: Boolean, label: String) {
    val c = At.colors
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(Modifier.size(8.dp).clip(CircleShape).border(1.dp, if (filled) c.text else c.textSecondary, CircleShape).background(if (filled) c.text else c.canvas))
        Text(label, style = At.type.caption, color = c.textTertiary)
    }
}

/** Five weeks of days, Monday first. Filled: reviewed. Ring: grace day. Missed days are just empty outlines. */
@Composable
private fun StreakGrid(stats: Map<String, DayStats>, today: LocalDate, grace: Set<LocalDate>) {
    val c = At.colors
    val start = Days.weekStart(today).minusWeeks(4)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            (0..6).forEach { i ->
                Text(start.plusDays(i.toLong()).dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).take(2), style = At.type.caption, color = c.textTertiary, modifier = Modifier.width(22.dp), textAlign = TextAlign.Center)
            }
        }
        (0 until 5).forEach { w ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                (0..6).forEach { i ->
                    val d = start.plusDays((w * 7 + i).toLong())
                    val done = (stats[d.toString()]?.reviews ?: 0) > 0
                    val future = d.isAfter(today)
                    Box(Modifier.width(22.dp), contentAlignment = Alignment.Center) {
                        Box(
                            Modifier.size(12.dp).clip(CircleShape)
                                .border(if (d in grace) 1.5.dp else 1.dp, when { d in grace -> c.textSecondary; future -> c.canvas; else -> c.line }, CircleShape)
                                .background(if (done) c.text else c.canvas),
                        )
                    }
                }
            }
        }
    }
}

/** Cumulative learned (line) and matured (filled area). Both only ever rise. Drag for a crosshair. */
@Composable
private fun Growth(stats: Map<String, DayStats>, today: LocalDate) {
    val c = At.colors
    val haptics = rememberAtHaptics()
    val weeks = 12
    val start = Days.weekStart(today).minusWeeks((weeks - 1).toLong())
    val data = remember(stats) {
        var learned = stats.filterKeys { it < start.toString() }.values.sumOf { it.learned }
        var matured = stats.filterKeys { it < start.toString() }.values.sumOf { it.matured }
        (0 until weeks).map { w ->
            (0..6).forEach { d -> stats[start.plusWeeks(w.toLong()).plusDays(d.toLong()).toString()]?.let { learned += it.learned; matured += it.matured } }
            learned to matured
        }
    }
    val total = data.last()
    if (total.first == 0) { Text("This fills in once your first cards pass a review.", style = At.type.callout, color = c.textSecondary); return }
    var table by remember { mutableStateOf(false) }
    var hover by remember { mutableStateOf<Int?>(null) }
    val trace = remember { Animatable(0f) }
    LaunchedEffect(Unit) { trace.animateTo(1f, tween(400, easing = FastOutSlowInEasing)) }
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Box(Modifier.size(10.dp).clip(RoundedCornerShape(2.dp)).background(c.text.copy(alpha = 0.22f)))
            Text("Matured", style = At.type.caption, color = c.textSecondary)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Box(Modifier.width(14.dp).height(2.dp).background(c.text))
            Text("Learned", style = At.type.caption, color = c.textSecondary)
        }
    }
    val max = max(1, total.first).toFloat()
    val desc = "Knowledge growth over 12 weeks: ${total.first} learned, ${total.second} matured."
    BoxWithConstraints(Modifier.fillMaxWidth().height(150.dp)) {
        Canvas(
            Modifier.fillMaxSize().semantics { contentDescription = desc }.pointerInput(Unit) {
                detectDragGestures(onDragEnd = { hover = null }, onDragCancel = { hover = null }) { ch, _ ->
                    val i = ((ch.position.x / size.width) * (weeks - 1)).roundToInt().coerceIn(0, weeks - 1)
                    if (i != hover) { hover = i; haptics.tick() }
                }
            },
        ) {
            val w = size.width; val h = size.height - 4.dp.toPx()
            fun x(i: Int) = w * i / (weeks - 1)
            fun y(v: Int) = h - h * v / max
            clipRect(right = w * trace.value) {
                val area = Path().apply {
                    moveTo(0f, h); data.forEachIndexed { i, p -> lineTo(x(i), y(p.second)) }; lineTo(w, h); close()
                }
                drawPath(area, c.text.copy(alpha = 0.22f))
                val line = Path().apply { data.forEachIndexed { i, p -> if (i == 0) moveTo(x(i), y(p.first)) else lineTo(x(i), y(p.first)) } }
                drawPath(line, c.text, style = Stroke(2.dp.toPx()))
            }
            drawLine(c.line, Offset(0f, h), Offset(w, h), 1.dp.toPx())
            hover?.let { i ->
                drawLine(c.textTertiary, Offset(x(i), 0f), Offset(x(i), h), 1.dp.toPx())
                drawCircle(c.text, 4.dp.toPx(), Offset(x(i), y(data[i].first)))
                drawCircle(c.canvas, 2.dp.toPx(), Offset(x(i), y(data[i].first)))
            }
        }
        hover?.let { i ->
            val left = (maxWidth * (i / (weeks - 1f)) - 60.dp).coerceIn(0.dp, maxWidth - 120.dp)
            Column(Modifier.offset(x = left).width(120.dp).clip(RoundedCornerShape(8.dp)).background(c.overlay).padding(8.dp)) {
                Text(if (i == weeks - 1) "This week" else "${weeks - 1 - i} wk ago", style = At.type.caption, color = c.textTertiary)
                Text("${data[i].first} learned", style = At.type.footnote, color = c.text)
                Text("${data[i].second} matured", style = At.type.footnote, color = c.text)
            }
        }
    }
    Row {
        Text("12 wk ago", style = At.type.caption, color = c.textTertiary, modifier = Modifier.weight(1f))
        Text("now · ${total.first} learned · ${total.second} matured", style = At.type.caption.copy(fontFeatureSettings = "tnum"), color = c.textSecondary)
    }
    Text(if (table) "Hide table" else "Show as table", style = At.type.footnote, color = c.text, modifier = Modifier.clickable { table = !table }.padding(vertical = 4.dp))
    AnimatedVisibility(table, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
        Column {
            data.forEachIndexed { i, (l, m) ->
                Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                    Text(start.plusWeeks(i.toLong()).let { "${it.dayOfMonth} ${it.month.getDisplayName(TextStyle.SHORT, Locale.getDefault())}" }, style = At.type.footnote, color = c.textSecondary, modifier = Modifier.weight(1f))
                    Text("$l learned", style = At.type.footnote.copy(fontFeatureSettings = "tnum"), color = c.text, modifier = Modifier.width(100.dp))
                    Text("$m matured", style = At.type.footnote.copy(fontFeatureSettings = "tnum"), color = c.text, modifier = Modifier.width(100.dp))
                }
            }
        }
    }
}

/** A 7-day rolling line over 30 days. No target line, no grade, no colour change. */
@Composable
private fun Retention(stats: Map<String, DayStats>, today: LocalDate) {
    val c = At.colors
    val days = (29 downTo 0).map { today.minusDays(it.toLong()) }
    val total = days.sumOf { stats[it.toString()]?.matureReviews ?: 0 }
    if (total < 30) { Text("Retention shows up after 30 reviews of cards you've learned. $total so far.", style = At.type.callout, color = c.textSecondary); return }
    val points = days.map { d ->
        val window = (0..6).mapNotNull { stats[d.minusDays(it.toLong()).toString()] }
        val r = window.sumOf { it.matureReviews }
        if (r == 0) null else window.sumOf { it.matureCorrect } / r.toFloat()
    }
    val all = days.mapNotNull { stats[it.toString()] }
    val pct = (all.sumOf { it.matureCorrect } * 100f / max(1, all.sumOf { it.matureReviews })).roundToInt()
    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("$pct%", style = At.type.title1.copy(fontFeatureSettings = "tnum"), color = c.text)
        Text("remembered, last 30 days", style = At.type.callout, color = c.textSecondary, modifier = Modifier.padding(bottom = 4.dp))
    }
    val trace = remember { Animatable(0f) }
    LaunchedEffect(Unit) { trace.animateTo(1f, tween(400, easing = FastOutSlowInEasing)) }
    Canvas(Modifier.fillMaxWidth().height(90.dp).semantics { contentDescription = "Retention $pct percent over the last 30 days" }) {
        val w = size.width; val h = size.height
        fun y(v: Float) = h - h * ((v - 0.7f) / 0.3f).coerceIn(0f, 1f)
        drawLine(c.lineSubtle, Offset(0f, y(1f)), Offset(w, y(1f)), 1.dp.toPx())
        drawLine(c.line, Offset(0f, h), Offset(w, h), 1.dp.toPx())
        clipRect(right = w * trace.value) {
            val path = Path(); var started = false
            points.forEachIndexed { i, p -> if (p != null) { val x = w * i / 29f; if (!started) { path.moveTo(x, y(p)); started = true } else path.lineTo(x, y(p)) } }
            drawPath(path, c.text, style = Stroke(2.dp.toPx()))
        }
    }
    Row {
        Text("30 days ago", style = At.type.caption, color = c.textTertiary, modifier = Modifier.weight(1f))
        Text("100% top · 70% base", style = At.type.caption, color = c.textTertiary, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
        Text("today", style = At.type.caption, color = c.textTertiary)
    }
    Text("Atlas aims for about 90%. Higher just means reviews could be further apart.", style = At.type.caption, color = c.textTertiary)
}

/** The one chart where every bar is labelled, because it's for planning. Tap a day for its topics. */
@Composable
private fun Forecast(lib: Library, now: Long, newPerDay: Int) {
    val c = At.colors
    val today = Days.day(now)
    val counts = remember(lib) {
        (0..6).map { i ->
            val end = Days.start(today.plusDays(i + 1L))
            val start = if (i == 0) Long.MIN_VALUE else Days.start(today.plusDays(i.toLong()))
            lib.liveCards.filter { !it.isNew && it.fsrs.due in start until end }
        }
    }
    val max = max(1, counts.maxOf { it.size })
    var picked by remember { mutableStateOf<Int?>(null) }
    Row(Modifier.fillMaxWidth().height(110.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
        counts.forEachIndexed { i, list ->
            val frac by animateFloatAsState(list.size / max.toFloat(), tween(400), label = "bar")
            Column(Modifier.weight(1f).pointerInput(i) { detectTapGestures { picked = if (picked == i) null else i } }, horizontalAlignment = Alignment.CenterHorizontally) {
                Text("${list.size}", style = At.type.caption.copy(fontFeatureSettings = "tnum"), color = if (i == 0) c.text else c.textSecondary)
                Box(
                    Modifier.padding(top = 4.dp).fillMaxWidth().height((70 * frac).dp.coerceAtLeast(2.dp))
                        .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp)).background(if (i == 0) c.text else if (picked == i) c.textSecondary else c.lineStrong),
                )
                Text(today.plusDays(i.toLong()).dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).take(2), style = At.type.caption, color = c.textTertiary, modifier = Modifier.padding(top = 4.dp))
            }
        }
    }
    picked?.let { i ->
        val byTopic = counts[i].groupingBy { lib.topic(it.topicId)?.name ?: "Inbox" }.eachCount().entries.sortedByDescending { it.value }
        Text(if (byTopic.isEmpty()) "Nothing due that day." else byTopic.joinToString(" · ") { "${it.key} ${it.value}" }, style = At.type.footnote, color = c.textSecondary)
    }
    Text("Reviews due each day, plus up to $newPerDay new cards.", style = At.type.caption, color = c.textTertiary)
}

/** Reading time as one total; finishes as weekly bars. Two measures, never on a shared axis. */
@Composable
private fun Reading(lib: Library, stats: Map<String, DayStats>, today: LocalDate) {
    val c = At.colors
    val secs = (0 until 28).sumOf { stats[today.minusDays(it.toLong()).toString()]?.readingSeconds ?: 0 }
    val h = secs / 3600; val m = (secs % 3600) / 60
    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(if (h > 0) "$h h $m min" else "$m min", style = At.type.title1.copy(fontFeatureSettings = "tnum"), color = c.text)
        Text("in the last 4 weeks", style = At.type.callout, color = c.textSecondary, modifier = Modifier.padding(bottom = 4.dp))
    }
    val ws = Days.weekStart(today)
    val weeks = (3 downTo 0).map { k ->
        val from = Days.start(ws.minusWeeks(k.toLong())); val to = Days.start(ws.minusWeeks(k - 1L))
        ws.minusWeeks(k.toLong()) to lib.liveSources.count { (it.doneAt ?: 0) in from until to }
    }
    val max = max(1, weeks.maxOf { it.second })
    Row(Modifier.fillMaxWidth().height(80.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Bottom) {
        weeks.forEachIndexed { i, (d, n) ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("$n", style = At.type.caption.copy(fontFeatureSettings = "tnum"), color = c.textSecondary)
                Box(Modifier.padding(top = 4.dp).fillMaxWidth(0.6f).height((44f * n / max).dp.coerceAtLeast(2.dp)).clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp)).background(if (i == 3) c.text else c.lineStrong))
                Text(if (i == 3) "this wk" else "${d.dayOfMonth} ${d.month.getDisplayName(TextStyle.SHORT, Locale.getDefault())}", style = At.type.caption, color = c.textTertiary, modifier = Modifier.padding(top = 4.dp))
            }
        }
    }
    Text("Sources finished each week", style = At.type.caption, color = c.textTertiary)
}

// ---------------------------------------------------------------------------- topic map

private data class Region(val topic: Topic, val cards: Int, val mastery: Float, val rect: Rect)

/** Squarified treemap: regions sized by card count, laid out to keep aspect ratios near 1. */
private fun squarify(items: List<Pair<Topic, Int>>, bounds: Rect): List<Pair<Topic, Rect>> {
    val total = items.sumOf { it.second }.toFloat()
    if (items.isEmpty() || total <= 0f) return emptyList()
    val scale = bounds.width * bounds.height / total
    val out = mutableListOf<Pair<Topic, Rect>>()
    var rest = items.sortedByDescending { it.second }
    var r = bounds
    while (rest.isNotEmpty()) {
        val short = minOf(r.width, r.height)
        var row = mutableListOf(rest.first())
        fun worst(row: List<Pair<Topic, Int>>): Float {
            val areas = row.map { it.second * scale }; val sum = areas.sum()
            return maxOf(short * short * areas.max() / (sum * sum), sum * sum / (short * short * areas.min()))
        }
        var i = 1
        while (i < rest.size && worst(row + rest[i]) <= worst(row)) { row = (row + rest[i]).toMutableList(); i++ }
        val sum = row.sumOf { it.second } * scale
        if (r.width >= r.height) {
            val w = sum / r.height; var y = r.top
            row.forEach { (t, n) -> val h = n * scale / w; out += t to Rect(r.left, y, r.left + w, y + h); y += h }
            r = Rect(r.left + w, r.top, r.right, r.bottom)
        } else {
            val h = sum / r.width; var x = r.left
            row.forEach { (t, n) -> val w = n * scale / h; out += t to Rect(x, r.top, x + w, r.top + h); x += w }
            r = Rect(r.left, r.top + h, r.right, r.bottom)
        }
        rest = rest.drop(row.size)
    }
    return out
}

/** "A map of what you know": mastery fills each region from the bottom with contour lines. Tap to open. */
@Composable
private fun TopicMap(lib: Library, onOpen: (String) -> Unit) {
    val c = At.colors
    val topics = lib.liveTopics.map { t -> val cards = lib.liveCards.filter { it.topicId == t.id }; Triple(t, cards.size, mastery(cards)) }
    if (topics.isEmpty()) { Text("Topics appear here as you file sources into them.", style = At.type.callout, color = c.textSecondary); return }
    val charted = topics.filter { it.second > 0 }
    val uncharted = topics.filter { it.second == 0 }
    val fill = remember { Animatable(0f) }
    LaunchedEffect(Unit) { fill.animateTo(1f, tween(400, easing = FastOutSlowInEasing)) }
    if (charted.isNotEmpty()) BoxWithConstraints(Modifier.fillMaxWidth().height(220.dp)) {
        val wPx = constraints.maxWidth.toFloat(); val hPx = constraints.maxHeight.toFloat()
        val regions = remember(charted, wPx) {
            squarify(charted.map { it.first to it.second }, Rect(0f, 0f, wPx, hPx)).map { (t, r) -> val m = charted.first { it.first.id == t.id }; Region(t, m.second, m.third, r) }
        }
        val gap = 4.dp
        Canvas(Modifier.fillMaxSize().pointerInput(regions) {
            detectTapGestures { p -> regions.firstOrNull { it.rect.contains(p) }?.let { onOpen(it.topic.id) } }
        }.semantics { contentDescription = "Topic map. " + regions.joinToString(". ") { "${it.topic.name}, ${(it.mastery * 100).roundToInt()} percent charted" } }) {
            val g = gap.toPx() / 2
            regions.forEach { reg ->
                val r = Rect(reg.rect.left + g, reg.rect.top + g, reg.rect.right - g, reg.rect.bottom - g)
                if (r.width <= 0 || r.height <= 0) return@forEach
                drawRoundRect(c.surface, r.topLeft, r.size, CornerRadius(8.dp.toPx()))
                val fh = r.height * reg.mastery * fill.value
                clipRect(r.left, r.bottom - fh, r.right, r.bottom) {
                    drawRoundRect(c.text.copy(alpha = 0.18f), r.topLeft, r.size, CornerRadius(8.dp.toPx()))
                    // Contour lines inside the charted ground, every 10 dp.
                    var y = r.bottom - 10.dp.toPx()
                    while (y > r.bottom - fh) { drawLine(c.text.copy(alpha = 0.18f), Offset(r.left + 6.dp.toPx(), y), Offset(r.right - 6.dp.toPx(), y), 1.dp.toPx()); y -= 10.dp.toPx() }
                }
                drawRoundRect(c.line, r.topLeft, r.size, CornerRadius(8.dp.toPx()), style = Stroke(1.dp.toPx()))
            }
        }
        val density = androidx.compose.ui.platform.LocalDensity.current
        regions.forEach { reg ->
            with(density) {
                if (reg.rect.width > 80.dp.toPx() && reg.rect.height > 44.dp.toPx()) Column(Modifier.offset(reg.rect.left.toDp() + 10.dp, reg.rect.top.toDp() + 8.dp).width(reg.rect.width.toDp() - 20.dp)) {
                    Text(reg.topic.name, style = At.type.footnote, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${(reg.mastery * 100).roundToInt()}% charted · ${reg.cards}", style = At.type.caption, color = c.textSecondary, maxLines = 1)
                }
            }
        }
    }
    if (uncharted.isNotEmpty()) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        uncharted.take(3).forEach { (t, _, _) ->
            Box(Modifier.weight(1f).height(44.dp).clickable { onOpen(t.id) }) {
                Canvas(Modifier.fillMaxSize()) {
                    drawRoundRect(c.lineStrong, Offset.Zero, Size(size.width, size.height), CornerRadius(8.dp.toPx()), style = Stroke(1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))))
                }
                Column(Modifier.padding(horizontal = 10.dp, vertical = 4.dp)) {
                    Text(t.name, style = At.type.caption, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("Uncharted", style = At.type.caption, color = c.textTertiary)
                }
            }
        }
    }
    Text("Each region is a topic, sized by its cards. Contour lines rise as cards mature.", style = At.type.caption, color = c.textTertiary)
    // The same data as a plain list with meters, for TalkBack and small regions.
    topics.sortedByDescending { it.third }.forEach { (t, n, m) ->
        Row(Modifier.fillMaxWidth().clickable { onOpen(t.id) }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(t.name, style = At.type.body, color = c.text)
                Text(if (n == 0) "Uncharted" else "${(m * 100).roundToInt()}% · $n cards", style = At.type.caption, color = c.textTertiary)
            }
            ChartedMeter(m, width = 64.dp)
        }
    }
}
