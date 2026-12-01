package com.muthukumar.atlas.ui.lists

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.muthukumar.atlas.design.components.AtButton
import com.muthukumar.atlas.design.components.AtHeader
import com.muthukumar.atlas.design.components.AtIcon
import com.muthukumar.atlas.design.components.AtIconButton
import com.muthukumar.atlas.design.components.AtSectionHeader
import com.muthukumar.atlas.design.components.StatusChip
import com.muthukumar.atlas.design.components.Uncharted
import com.muthukumar.atlas.design.components.pressScale
import com.muthukumar.atlas.design.icons.AtIcons
import com.muthukumar.atlas.design.theme.At
import com.muthukumar.atlas.model.ContentState
import com.muthukumar.atlas.model.Days
import com.muthukumar.atlas.model.ReadStatus
import com.muthukumar.atlas.model.ReviewQueue
import com.muthukumar.atlas.ui.Route
import com.muthukumar.atlas.ui.common.SourceRow
import com.muthukumar.atlas.ui.common.hidesBarOnScroll
import com.muthukumar.atlas.ui.common.plural
import com.muthukumar.atlas.ui.insights.Recap
import com.muthukumar.atlas.ui.library
import com.muthukumar.atlas.ui.nav
import com.muthukumar.atlas.ui.session
import com.muthukumar.atlas.ui.settings
import kotlinx.coroutines.delay
import java.time.DayOfWeek

/** T1–T5: the daily starting point. Review, continue reading, what's new. Never a dashboard. */
@Composable
fun TodayScreen(padding: PaddingValues) {
    val nav = nav()
    val session = session()
    val lib by library()
    val s by settings()
    val stats by session.store.stats.collectAsStateWithLifecycle()
    val local by session.content.index.collectAsStateWithLifecycle(emptyList())
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { delay(60_000); now = System.currentTimeMillis() } }

    val localIds = remember(local) { local.associateBy { it.sourceId } }
    val sources = lib.liveSources
    val start = Days.startOfToday(now)
    val todayKey = Days.key(now)
    val introduced = stats[todayKey]?.introduced ?: 0
    val queue = remember(lib.cards, now, s.newPerDay, introduced) { ReviewQueue.dueCount(lib.liveCards, now, s.newPerDay - introduced, start) }
    val reviewedToday = stats[todayKey]?.reviews ?: 0
    val reading = sources.filter { it.status == ReadStatus.Reading }.sortedByDescending { it.openedAt }.take(3)
    val fresh = sources.filter { it.status == ReadStatus.Unread }.sortedByDescending { it.createdAt }.take(5)
    val waiting = sources.count { it.contentState == ContentState.Pending && localIds[it.id] == null }
    val missing = sources.count { localIds[it.id] == null && it.contentState != ContentState.Failed }
    val isMonday = Days.day(now).dayOfWeek == DayOfWeek.MONDAY
    val empty = sources.isEmpty() && lib.liveCards.isEmpty()

    LazyColumn(Modifier.fillMaxSize().hidesBarOnScroll(), contentPadding = padding) {
        item {
            AtHeader("Today", actions = {
                AtIconButton(AtIcons.Search, "Search", { nav.push(Route.Search) })
                AtIconButton(AtIcons.User, "Settings", { nav.push(Route.Settings) })
            })
        }
        // T5: Monday's recap line, one line under the header, never a card.
        if (isMonday && !empty) item { Recap.TodayLine(lib, stats, now) { nav.push(Route.Insights) } }
        // O3 + server line: one quiet line each, neutral dot, never red.
        item {
            Column {
                AnimatedVisibility(waiting > 0, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
                    QuietLine(if (s.serverUrl.isBlank()) "${plural(waiting, "link")} waiting · set up your laptop" else "${plural(waiting, "link")} waiting for your laptop") { nav.push(Route.Settings) }
                }
                AnimatedVisibility(missing > waiting && missing > 0, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
                    QuietLine("Saving ${plural(missing - waiting, "source")} for offline reading", hollow = false) { nav.push(Route.OfflineLibrary) }
                }
            }
        }
        if (empty) {
            item { Uncharted("Uncharted", "Save a link to start. Share a page to Atlas from any app, or tap +.") }
            return@LazyColumn
        }
        item { ReviewBlock(queue, reviewedToday, lib.liveCards.isEmpty()) }
        if (reading.isNotEmpty()) {
            item { AtSectionHeader("Continue reading") }
            items(reading, key = { "r" + it.id }) { src ->
                SourceRow(src, localIds[src.id], { nav.push(Route.Reader(src.id)) }, Modifier.animateItem(), topic = lib.topic(src.topicId)?.name)
            }
        }
        if (fresh.isNotEmpty()) {
            item { AtSectionHeader("Recently saved") }
            items(fresh, key = { "n" + it.id }) { src ->
                SourceRow(src, localIds[src.id], { nav.push(Route.Reader(src.id)) }, Modifier.animateItem(), topic = lib.topic(src.topicId)?.name)
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun ReviewBlock(due: Int, reviewedToday: Int, noCards: Boolean) {
    val nav = nav()
    val c = At.colors
    val interaction = remember { MutableInteractionSource() }
    Column(
        Modifier.padding(horizontal = 16.dp, vertical = 8.dp).fillMaxWidth().pressScale(interaction, 0.98f)
            .clip(RoundedCornerShape(16.dp)).background(c.surface).border(1.dp, c.line, RoundedCornerShape(16.dp))
            .clickable(interaction, null) { if (due > 0) nav.push(Route.Session()) }
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        when {
            noCards -> {
                Text("No cards yet", style = At.type.title3, color = c.text)
                Text("Highlight a passage while reading and pick Card. It shows up here the next day.", style = At.type.callout, color = c.textSecondary)
            }
            due == 0 -> {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AtIcon(AtIcons.CircleCheck, tint = c.text, size = 22.dp)
                    Text("Nothing due. Charted for today.", style = At.type.title3, color = c.text)
                }
            }
            else -> {
                Text(if (reviewedToday > 0) "$due left" else plural(due, "card") + " due", style = At.type.title2, color = c.text)
                Text("About ${maxOf(1, due * 8 / 60)} min", style = At.type.callout, color = c.textSecondary)
                AtButton(if (reviewedToday > 0) "Continue" else "Review", { nav.push(Route.Session()) }, Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
fun QuietLine(text: String, hollow: Boolean = true, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StatusChip(text, Modifier.weight(1f), hollow = hollow)
        AtIcon(AtIcons.ChevronRight, tint = At.colors.textTertiary, size = 16.dp)
    }
}
