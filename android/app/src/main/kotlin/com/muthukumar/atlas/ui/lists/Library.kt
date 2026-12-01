package com.muthukumar.atlas.ui.lists

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.muthukumar.atlas.data.Library
import com.muthukumar.atlas.design.components.AtButton
import com.muthukumar.atlas.design.components.AtButtonKind
import com.muthukumar.atlas.design.components.AtDivider
import com.muthukumar.atlas.design.components.AtHeader
import com.muthukumar.atlas.design.components.AtIconButton
import com.muthukumar.atlas.design.components.AtSegmented
import com.muthukumar.atlas.design.components.AtSheet
import com.muthukumar.atlas.design.components.AtSheetOption
import com.muthukumar.atlas.design.components.AtTextField
import com.muthukumar.atlas.design.components.ChartedLabel
import com.muthukumar.atlas.design.components.SwipeActions
import com.muthukumar.atlas.design.components.Uncharted
import com.muthukumar.atlas.design.components.rememberAtHaptics
import com.muthukumar.atlas.design.icons.AtIcons
import com.muthukumar.atlas.design.theme.At
import com.muthukumar.atlas.model.Card
import com.muthukumar.atlas.model.CardState
import com.muthukumar.atlas.model.Note
import com.muthukumar.atlas.model.Scheduler
import com.muthukumar.atlas.ui.Route
import com.muthukumar.atlas.ui.common.SourceRow
import com.muthukumar.atlas.ui.common.hidesBarOnScroll
import com.muthukumar.atlas.ui.common.plural
import com.muthukumar.atlas.ui.library
import com.muthukumar.atlas.ui.nav
import com.muthukumar.atlas.ui.session

/** The charted share: mature cards now ÷ all cards (insights doc, Topic mastery). */
fun mastery(cards: List<Card>): Float =
    if (cards.isEmpty()) 0f else cards.count { it.fsrs.state == CardState.Review && it.fsrs.scheduledDays >= Scheduler.MATURE_DAYS }.toFloat() / cards.size

fun dueNow(cards: List<Card>, now: Long) = cards.count { !it.isNew && it.fsrs.due <= now }

// ---------------------------------------------------------------- P1–P2 Topics

@Composable
fun TopicsScreen(padding: PaddingValues) {
    val nav = nav()
    val lib by library()
    var newOpen by remember { mutableStateOf(false) }
    val now = System.currentTimeMillis()
    val topics = lib.liveTopics.sortedBy { it.name.lowercase() }
    LazyColumn(Modifier.fillMaxSize().hidesBarOnScroll(), contentPadding = padding) {
        item {
            AtHeader("Topics", actions = {
                AtIconButton(AtIcons.Search, "Search", { nav.push(Route.Search) })
                AtIconButton(AtIcons.Plus, "New topic", { newOpen = true })
            })
        }
        if (topics.isEmpty()) {
            item {
                Uncharted("No topics yet", "A topic is one subject you're learning. Its sources, notes and cards live together.") {
                    AtButton("New topic", { newOpen = true }, kind = AtButtonKind.Secondary)
                }
            }
        }
        items(topics, key = { it.id }) { t ->
            val cards = lib.liveCards.filter { it.topicId == t.id }
            val sources = lib.liveSources.count { it.topicId == t.id }
            val due = dueNow(cards, now)
            Column(
                Modifier.animateItem().fillMaxWidth().clickable { nav.push(Route.Topic(t.id)) }.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(t.name, style = At.type.title3, color = At.colors.text, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (due > 0) Text("$due due", style = At.type.footnote.copy(fontFeatureSettings = "tnum"), color = At.colors.textSecondary)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(listOf(plural(sources, "source"), plural(cards.size, "card")).joinToString(" · "), style = At.type.footnote, color = At.colors.textSecondary, modifier = Modifier.weight(1f))
                    if (cards.isNotEmpty()) ChartedLabel(mastery(cards)) else Text("Uncharted", style = At.type.caption, color = At.colors.textTertiary)
                }
            }
            AtDivider(inset = 16.dp)
        }
    }
    if (newOpen) NewTopicSheet(onDismiss = { newOpen = false }) { nav.push(Route.Topic(it)) }
}

/** P7: name it, that's all. */
@Composable
fun NewTopicSheet(initial: String = "", title: String = "New topic", onDismiss: () -> Unit, onCreated: (String) -> Unit) {
    val actions = session().actions
    var name by remember { mutableStateOf(initial) }
    val haptics = rememberAtHaptics()
    AtSheet(onDismiss) {
        Column(Modifier.imePadding(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(title, style = At.type.title3, color = At.colors.text)
            val create = {
                if (name.isNotBlank()) { haptics.saved(); val t = actions.createTopic(name); onDismiss(); onCreated(t.id) }
            }
            AtTextField(name, { name = it }, placeholder = "Cognitive science", imeAction = ImeAction.Done, onIme = create)
            AtButton(if (initial.isEmpty()) "Create" else "Save", create, Modifier.fillMaxWidth(), enabled = name.isNotBlank())
        }
    }
}

// ---------------------------------------------------------------- P3–P6 one topic

@Composable
fun TopicScreen(topicId: String, startTab: Int, padding: PaddingValues) {
    val nav = nav()
    val session = session()
    val lib by library()
    val local by session.content.index.collectAsStateWithLifecycle(emptyList())
    val topic = lib.topic(topicId) ?: return
    var tab by rememberSaveable { mutableIntStateOf(startTab) }
    var menu by remember { mutableStateOf(false) }
    var rename by remember { mutableStateOf(false) }
    val sources = lib.liveSources.filter { it.topicId == topicId }.sortedByDescending { it.createdAt }
    val notes = lib.liveNotes.filter { it.topicId == topicId }.sortedWith(compareBy({ !it.pinned }, { -it.updatedAt }))
    val cards = lib.liveCards.filter { it.topicId == topicId }.sortedByDescending { it.createdAt }
    val localIds = local.associateBy { it.sourceId }
    val due = dueNow(cards, System.currentTimeMillis())

    LazyColumn(Modifier.fillMaxSize().hidesBarOnScroll(), contentPadding = padding) {
        item {
            AtHeader(topic.name, onBack = { nav.pop() }, actions = {
                AtIconButton(AtIcons.Ellipsis, "More", { menu = true })
            })
        }
        item {
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (cards.isNotEmpty()) ChartedLabel(mastery(cards), meterWidth = 120.dp)
                if (due > 0) AtButton("Review this topic · $due", { nav.push(Route.Session(topicId)) }, Modifier.fillMaxWidth(), kind = AtButtonKind.Secondary)
                AtSegmented(listOf("Sources ${sources.size}", "Notes ${notes.size}", "Cards ${cards.size}"), tab, { tab = it })
                Spacer(Modifier.height(4.dp))
            }
        }
        when (tab) {
            0 -> if (sources.isEmpty()) item { Uncharted("Uncharted", "Save a link to start this topic.") } else
                items(sources, key = { it.id }) { s -> SourceRow(s, localIds[s.id], { nav.push(Route.Reader(s.id)) }, Modifier.animateItem()); AtDivider(inset = 16.dp) }
            1 -> {
                item { AddRow("New note") { nav.push(Route.NoteEdit(topicId = topicId)) } }
                if (notes.isEmpty()) item { Uncharted("No notes yet", "Notes from highlights land here, with the passage they quote.") }
                else items(notes, key = { it.id }) { n -> NoteRow(n, lib) { nav.push(Route.NoteEdit(n.id)) }; AtDivider(inset = 16.dp) }
            }
            else -> {
                item { AddRow("New card") { nav.push(Route.CardEdit(topicId = topicId)) } }
                if (cards.isEmpty()) item { Uncharted("No cards yet", "Make cards from passages as you read, or add one here.") }
                else items(cards, key = { it.id }) { c -> CardRow(c) { nav.push(Route.CardEdit(c.id)) }; AtDivider(inset = 16.dp) }
            }
        }
    }
    if (menu) AtSheet({ menu = false }) {
        AtSheetOption("Rename", { menu = false; rename = true }, icon = AtIcons.Pencil)
        AtSheetOption("Delete topic", {
            menu = false
            val undo = session.actions.deleteTopic(topicId)
            nav.pop()
            nav.undoable("Topic deleted. Its sources are in the Inbox.", undo)
        }, icon = AtIcons.Trash2)
    }
    if (rename) RenameTopicSheet(topic.name, { rename = false }) { session.actions.renameTopic(topicId, it) }
}

@Composable
private fun RenameTopicSheet(initial: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var name by remember { mutableStateOf(initial) }
    AtSheet(onDismiss) {
        Column(Modifier.imePadding(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("Rename topic", style = At.type.title3, color = At.colors.text)
            AtTextField(name, { name = it }, imeAction = ImeAction.Done, onIme = { if (name.isNotBlank()) { onSave(name); onDismiss() } })
            AtButton("Save", { onSave(name); onDismiss() }, Modifier.fillMaxWidth(), enabled = name.isNotBlank())
        }
    }
}

@Composable
private fun AddRow(label: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(onClick = onClick).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        com.muthukumar.atlas.design.components.AtIcon(AtIcons.Plus, tint = At.colors.textSecondary, size = 18.dp)
        Text(label, style = At.type.body, color = At.colors.textSecondary)
    }
}

@Composable
fun NoteRow(n: Note, lib: Library, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        val title = n.title.ifBlank { n.body.lineSequence().firstOrNull { it.isNotBlank() }?.trimStart('#', ' ').orEmpty().ifBlank { "Untitled note" } }
        Text(title, style = At.type.bodyStrong, color = At.colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (n.quote.isNotBlank()) Text("“${n.quote}”", style = At.type.footnote, color = At.colors.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
        else if (n.body.isNotBlank() && n.title.isNotBlank()) Text(n.body, style = At.type.footnote, color = At.colors.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
        lib.source(n.sourceId)?.let { Text(it.displayTitle, style = At.type.caption, color = At.colors.textTertiary, maxLines = 1, overflow = TextOverflow.Ellipsis) }
    }
}

@Composable
fun CardRow(c: Card, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(c.front, style = At.type.bodyStrong, color = At.colors.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(c.back, style = At.type.footnote, color = At.colors.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
        val state = when (c.fsrs.state) {
            CardState.New -> "New"
            CardState.Learning, CardState.Relearning -> "Learning"
            CardState.Review -> if (c.fsrs.scheduledDays >= Scheduler.MATURE_DAYS) "Charted" else "Next in ${Scheduler.formatInterval(maxOf(0, c.fsrs.due - System.currentTimeMillis()))}"
        }
        Text(state, style = At.type.caption, color = At.colors.textTertiary)
    }
}

// ---------------------------------------------------------------- I1–I3 Inbox

@Composable
fun InboxScreen(padding: PaddingValues) {
    val nav = nav()
    val session = session()
    val lib by library()
    val local by session.content.index.collectAsStateWithLifecycle(emptyList())
    val localIds = local.associateBy { it.sourceId }
    val inbox = lib.liveSources.filter { it.topicId == null }.sortedByDescending { it.createdAt }
    var picking by remember { mutableStateOf<String?>(null) }
    LazyColumn(Modifier.fillMaxSize().hidesBarOnScroll(), contentPadding = padding) {
        item {
            AtHeader("Inbox", subtitle = if (inbox.isEmpty()) null else "Swipe right to file, left to delete", actions = {
                AtIconButton(AtIcons.Search, "Search", { nav.push(Route.Search) })
            })
        }
        if (inbox.isEmpty()) item { Uncharted("Inbox clear", "Everything has a home.") }
        items(inbox, key = { it.id }) { s ->
            SwipeActions(
                Modifier.animateItem(),
                onComplete = { picking = s.id },
                onDelete = {
                    val undo = session.actions.delete("sources", s.id)
                    nav.undoable("Deleted", undo)
                },
                rightIcon = AtIcons.Folder,
            ) {
                Column {
                    SourceRow(s, localIds[s.id], { nav.push(Route.Reader(s.id)) }, Modifier.fillMaxWidth().then(Modifier))
                    AtDivider(inset = 16.dp)
                }
            }
        }
    }
    picking?.let { id -> TopicPickerSheet(lib, current = null, onDismiss = { picking = null }) { t -> session.actions.setTopic(id, t); picking = null } }
}

/** I2: pick a topic (or make one) for a source. */
@Composable
fun TopicPickerSheet(lib: Library, current: String?, onDismiss: () -> Unit, onPick: (String?) -> Unit) {
    val haptics = rememberAtHaptics()
    var creating by remember { mutableStateOf(false) }
    val motion = At.motion
    AtSheet(onDismiss) {
        AnimatedContent(creating, transitionSpec = { motion.fadeThroughIn() togetherWith motion.fadeThroughOut() }, label = "picker") { c ->
            if (!c) Column {
                Text("Move to topic", style = At.type.title3, color = At.colors.text, modifier = Modifier.padding(bottom = 8.dp))
                LazyColumn(Modifier.heightIn(max = 420.dp)) {
                    item { AtSheetOption("Inbox", { haptics.tick(); onPick(null) }, icon = AtIcons.Inbox, selected = current == null) }
                    items(lib.liveTopics.sortedByDescending { maxOf(it.usedAt, it.createdAt) }, key = { it.id }) { t ->
                        AtSheetOption(t.name, { haptics.tick(); onPick(t.id) }, icon = AtIcons.Layers, selected = current == t.id)
                    }
                    item { AtSheetOption("New topic", { creating = true }, icon = AtIcons.Plus) }
                }
            } else {
                val actions = session().actions
                var name by remember { mutableStateOf("") }
                Column(Modifier.imePadding(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("New topic", style = At.type.title3, color = At.colors.text)
                    val create = { if (name.isNotBlank()) { haptics.saved(); onPick(actions.createTopic(name).id) } }
                    AtTextField(name, { name = it }, placeholder = "Cognitive science", imeAction = ImeAction.Done, onIme = create)
                    AtButton("Create and move", create, Modifier.fillMaxWidth(), enabled = name.isNotBlank())
                }
            }
        }
    }
}
