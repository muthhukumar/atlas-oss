package com.muthukumar.atlas.ui.edit

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.muthukumar.atlas.design.components.AtButton
import com.muthukumar.atlas.design.components.AtDivider
import com.muthukumar.atlas.design.components.AtIcon
import com.muthukumar.atlas.design.components.AtIconButton
import com.muthukumar.atlas.design.components.AtSheet
import com.muthukumar.atlas.design.components.AtSheetOption
import com.muthukumar.atlas.design.components.AtTextField
import com.muthukumar.atlas.design.components.rememberAtHaptics
import com.muthukumar.atlas.design.icons.AtIcons
import com.muthukumar.atlas.design.theme.At
import com.muthukumar.atlas.model.Fsrs
import com.muthukumar.atlas.model.Note
import com.muthukumar.atlas.ui.Route
import com.muthukumar.atlas.ui.common.MdView
import com.muthukumar.atlas.ui.library
import com.muthukumar.atlas.ui.lists.TopicPickerSheet
import com.muthukumar.atlas.ui.nav
import com.muthukumar.atlas.ui.reader.PassageQuote
import com.muthukumar.atlas.ui.session
import kotlinx.coroutines.delay

/**
 * N1/N2: a plain Markdown editor. Mono while editing so the syntax shows; rendered in preview.
 * Existing notes open in preview, new ones in editing. Autosaves 600 ms after you stop typing.
 */
@Composable
fun NoteEditor(noteId: String?, topicId: String?) {
    val session = session()
    val nav = nav()
    val lib by library()
    val haptics = rememberAtHaptics()
    val existing = remember(noteId) { noteId?.let { id -> lib.notes.firstOrNull { it.id == id } } }
    var note by remember { mutableStateOf<Note?>(existing) }
    var title by remember { mutableStateOf(existing?.title.orEmpty()) }
    var body by remember { mutableStateOf(existing?.body.orEmpty()) }
    var editing by remember { mutableStateOf(existing == null) }
    var saved by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    var pick by remember { mutableStateOf(false) }
    var noteTopic by remember { mutableStateOf(existing?.topicId ?: topicId) }
    val focus = remember { FocusRequester() }

    fun save() {
        if (title.isBlank() && body.isBlank() && note == null) return
        val base = note ?: session.actions.newNote(noteTopic)
        if (note != null && base.title == title && base.body == body && base.topicId == noteTopic) return
        note = session.actions.saveNote(base.copy(title = title.trim(), body = body, topicId = noteTopic))
        saved = true
    }
    LaunchedEffect(title, body, noteTopic) {
        saved = false
        delay(600)
        save()
    }
    LaunchedEffect(editing) { if (editing) { delay(220); runCatching { focus.requestFocus() } } }
    BackHandler { save(); nav.pop() }

    val c = At.colors
    val source = lib.source(note?.sourceId ?: existing?.sourceId)
    Column(Modifier.fillMaxSize().background(c.canvas).imePadding()) {
        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            AtIconButton(AtIcons.ChevronLeft, "Back", { save(); nav.pop() })
            Box(Modifier.weight(1f))
            val savedAlpha by animateFloatAsState(if (saved) 1f else 0f, tween(200), label = "saved")
            Text("Saved", style = At.type.caption, color = c.textTertiary, modifier = Modifier.graphicsLayer { alpha = savedAlpha }.padding(end = 6.dp))
            AtIconButton(if (editing) AtIcons.BookOpen else AtIcons.Pencil, if (editing) "Preview" else "Edit", { haptics.tick(); save(); editing = !editing })
            if (note != null) AtIconButton(AtIcons.Ellipsis, "More", { menu = true })
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            val quote = note?.quote ?: existing?.quote.orEmpty()
            if (quote.isNotBlank()) {
                Box(Modifier.clip(RoundedCornerShape(8.dp)).clickable(enabled = source != null) {
                    save(); nav.push(Route.Reader(source!!.id, note?.highlightId))
                }.padding(vertical = 4.dp)) { PassageQuote(quote, 5) }
            }
            AnimatedContent(editing, transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) }, label = "mode") { edit ->
                if (edit) Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    BasicTextField(
                        title, { title = it }, singleLine = true, cursorBrush = SolidColor(c.text),
                        textStyle = At.type.title2.copy(color = c.text), modifier = Modifier.fillMaxWidth(),
                        decorationBox = { inner -> Box { if (title.isEmpty()) Text("Title", style = At.type.title2, color = c.textTertiary); inner() } },
                    )
                    BasicTextField(
                        body, { body = it }, cursorBrush = SolidColor(c.text),
                        textStyle = At.type.mono.copy(color = c.text, lineHeight = At.type.mono.fontSize * 1.6f),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 280.dp).focusRequester(focus),
                        decorationBox = { inner -> Box { if (body.isEmpty()) Text("Write in Markdown…", style = At.type.mono, color = c.textTertiary); inner() } },
                    )
                } else Column(
                    Modifier.fillMaxWidth().heightIn(min = 280.dp).clickable(interactionSource = null, indication = null) { editing = true },
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (title.isNotBlank()) Text(title, style = At.type.title2, color = c.text)
                    if (body.isBlank()) Text("Tap to write.", style = At.type.body, color = c.textTertiary)
                    else MdView(body)
                }
            }
        }
        AtDivider()
        // Where the note lives: topic (tap to move) and its source.
        Row(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val topicName = lib.topic(source?.topicId ?: noteTopic)?.name ?: "Inbox"
            Row(
                Modifier.clip(RoundedCornerShape(50)).background(c.surface).clickable(enabled = source == null) { pick = true }.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                AtIcon(AtIcons.Layers, tint = c.textSecondary, size = 14.dp)
                Text(topicName, style = At.type.footnote, color = c.text)
            }
            if (source != null) Text(
                source.displayTitle, style = At.type.footnote, color = c.textTertiary, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).clickable { save(); nav.push(Route.Reader(source.id, note?.highlightId)) },
            )
        }
    }

    if (pick) TopicPickerSheet(lib, noteTopic, onDismiss = { pick = false }) { noteTopic = it; pick = false; haptics.tick() }
    if (menu) AtSheet({ menu = false }) {
        val n = note
        if (n != null) {
            AtSheetOption(if (n.pinned) "Unpin" else "Pin", { menu = false; note = session.actions.saveNote(n.copy(pinned = !n.pinned)) }, icon = AtIcons.Pin)
            AtSheetOption("Delete", {
                menu = false
                val undo = session.actions.delete("notes", n.id)
                nav.pop()
                nav.undoable("Note deleted", undo)
            }, icon = AtIcons.Trash2)
        }
    }
}

/** K1: front, back, topic, and the passage it came from (with View source). */
@Composable
fun CardEditor(cardId: String?, topicId: String?) {
    val session = session()
    val nav = nav()
    val lib by library()
    val haptics = rememberAtHaptics()
    val existing = remember(cardId) { cardId?.let { id -> lib.cards.firstOrNull { it.id == id } } }
    var front by remember { mutableStateOf(existing?.front.orEmpty()) }
    var back by remember { mutableStateOf(existing?.back.orEmpty()) }
    var cardTopic by remember { mutableStateOf(existing?.topicId ?: topicId) }
    var pick by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { if (existing == null) { delay(250); runCatching { focus.requestFocus() } } }
    val c = At.colors
    val source = lib.source(existing?.sourceId)
    val canSave = front.isNotBlank() && back.isNotBlank()

    fun save() {
        val card = existing?.copy(front = front.trim(), back = back.trim(), topicId = cardTopic) ?: session.actions.newCard(front.trim(), back.trim(), cardTopic)
        session.actions.saveCard(card)
        haptics.complete()
        nav.pop()
        if (existing == null) nav.snack.show("Card saved")
    }

    Column(Modifier.fillMaxSize().background(c.canvas).imePadding()) {
        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            AtIconButton(AtIcons.X, "Close", { nav.pop() })
            Text(if (existing == null) "New card" else "Edit card", style = At.type.bodyStrong, color = c.text, modifier = Modifier.weight(1f).padding(start = 4.dp))
            if (existing != null) AtIconButton(AtIcons.Ellipsis, "More", { menu = true })
            AtButton("Save", { save() }, small = true, enabled = canSave, modifier = Modifier.padding(end = 8.dp))
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            AtTextField(front, { front = it }, label = "Front", placeholder = "A question worth recalling", singleLine = false, modifier = Modifier.focusRequester(focus))
            AtTextField(back, { back = it }, label = "Back", placeholder = "The answer, in your words", singleLine = false)
            AtDivider()
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable(enabled = source == null) { pick = true }.padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Topic", style = At.type.body, color = c.textSecondary, modifier = Modifier.weight(1f))
                Text(lib.topic(source?.topicId ?: cardTopic)?.name ?: "Inbox", style = At.type.body, color = c.text)
                if (source == null) AtIcon(AtIcons.ChevronRight, tint = c.textTertiary, size = 18.dp)
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Passage", style = At.type.body, color = c.textSecondary)
                if (existing?.quote.isNullOrBlank()) Text("None · manual card", style = At.type.footnote, color = c.textTertiary)
                else {
                    PassageQuote(existing!!.quote, 6)
                    if (source != null) Text(
                        "View source", style = At.type.footnote, color = c.text,
                        modifier = Modifier.clickable { nav.push(Route.Reader(source.id, existing.highlightId)) }.padding(vertical = 4.dp),
                    )
                }
            }
        }
    }
    if (pick) TopicPickerSheet(lib, cardTopic, onDismiss = { pick = false }) { cardTopic = it; pick = false; haptics.tick() }
    if (menu && existing != null) AtSheet({ menu = false }) {
        AtSheetOption("Reset progress", {
            menu = false
            session.actions.saveCard(existing.copy(fsrs = Fsrs()))
            nav.snack.show("Progress reset. It's a new card again.")
        }, icon = AtIcons.RotateCcw)
        AtSheetOption("Delete", {
            menu = false
            val undo = session.actions.delete("cards", existing.id)
            nav.pop()
            nav.undoable("Card deleted", undo)
        }, icon = AtIcons.Trash2)
    }
}
