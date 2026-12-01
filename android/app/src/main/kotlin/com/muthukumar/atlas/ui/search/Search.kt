package com.muthukumar.atlas.ui.search

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.muthukumar.atlas.design.components.AtButton
import com.muthukumar.atlas.design.components.AtChip
import com.muthukumar.atlas.design.components.AtDivider
import com.muthukumar.atlas.design.components.AtIcon
import com.muthukumar.atlas.design.components.AtIconButton
import com.muthukumar.atlas.design.components.AtSectionHeader
import com.muthukumar.atlas.design.components.Uncharted
import com.muthukumar.atlas.design.icons.AtIcons
import com.muthukumar.atlas.design.theme.At
import com.muthukumar.atlas.model.Scheduler
import com.muthukumar.atlas.ui.Route
import com.muthukumar.atlas.ui.library
import com.muthukumar.atlas.ui.nav
import kotlinx.coroutines.delay

/** Underlines every match of the query's words, which keeps the screen monochrome. */
private fun marked(text: String, words: List<String>): AnnotatedString = buildAnnotatedString {
    append(text)
    val lower = text.lowercase()
    words.forEach { w ->
        var i = lower.indexOf(w)
        while (i >= 0 && w.isNotEmpty()) {
            addStyle(SpanStyle(textDecoration = TextDecoration.Underline), i, i + w.length)
            i = lower.indexOf(w, i + w.length)
        }
    }
}

/** A short window of [text] around the first match, so the match is visible in two lines. */
private fun snippet(text: String, words: List<String>): String {
    val flat = text.replace(Regex("\\s+"), " ").trim()
    val at = words.mapNotNull { w -> flat.lowercase().indexOf(w).takeIf { it >= 0 } }.minOrNull() ?: return flat
    return if (at < 40) flat else "…" + flat.substring(at - 30)
}

/** S1/S2: titles, notes and cards, from the local cache, as you type. */
@Composable
fun SearchScreen() {
    val nav = nav()
    val lib by library()
    val c = At.colors
    var q by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableIntStateOf(0) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { delay(200); runCatching { focus.requestFocus() } }
    val words = q.lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
    fun hit(vararg fields: String) = words.isNotEmpty() && words.all { w -> fields.any { it.lowercase().contains(w) } }
    val sources = if (filter == 0 || filter == 1) lib.liveSources.filter { hit(it.displayTitle, it.site, it.author) } else emptyList()
    val notes = if (filter == 0 || filter == 2) lib.liveNotes.filter { hit(it.title, it.body, it.quote) } else emptyList()
    val cards = if (filter == 0 || filter == 3) lib.liveCards.filter { hit(it.front, it.back) } else emptyList()
    val now = remember { System.currentTimeMillis() }

    Column(Modifier.fillMaxSize().background(c.canvas).imePadding()) {
        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 4.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            AtIconButton(AtIcons.ChevronLeft, "Back", { nav.pop() })
            Row(
                Modifier.weight(1f).clip(RoundedCornerShape(50)).background(c.surface).padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AtIcon(AtIcons.Search, tint = c.textTertiary, size = 18.dp)
                BasicTextField(
                    q, { q = it }, singleLine = true, cursorBrush = SolidColor(c.text), textStyle = At.type.body.copy(color = c.text),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    modifier = Modifier.weight(1f).focusRequester(focus),
                    decorationBox = { inner -> Box { if (q.isEmpty()) Text("Search titles, notes and cards", style = At.type.body, color = c.textTertiary); inner() } },
                )
                if (q.isNotEmpty()) AtIcon(AtIcons.X, tint = c.textTertiary, size = 18.dp, modifier = Modifier.clickable { q = "" })
            }
            Box(Modifier.padding(end = 8.dp))
        }
        Row(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("All", "Sources", "Notes", "Cards").forEachIndexed { i, l -> AtChip(l, selected = filter == i, onClick = { filter = i }) }
        }
        val empty = sources.isEmpty() && notes.isEmpty() && cards.isEmpty()
        AnimatedContent(Triple(words.isEmpty(), empty, filter), Modifier.weight(1f), transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(100)) }, label = "results") { (blank, none, _) ->
            when {
                blank -> Box(Modifier.fillMaxSize())
                none -> Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Uncharted("No matches for “${q.trim()}”", "Atlas searched titles, notes and cards.")
                    AtButton("Save a link about it", { nav.pasteLink() }, small = true)
                }
                else -> LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp)) {
                    if (sources.isNotEmpty()) {
                        item { AtSectionHeader("Sources") }
                        items(sources, key = { "s" + it.id }) { s ->
                            Column(Modifier.fillMaxWidth().clickable { nav.push(Route.Reader(s.id)) }.padding(horizontal = 16.dp, vertical = 10.dp)) {
                                Text(marked(s.displayTitle, words), style = At.type.body, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(listOfNotNull(s.site, lib.topic(s.topicId)?.name).joinToString(" · "), style = At.type.caption, color = c.textTertiary)
                            }
                            AtDivider(inset = 16.dp)
                        }
                    }
                    if (notes.isNotEmpty()) {
                        item { AtSectionHeader("Notes", Modifier.padding(top = 8.dp)) }
                        items(notes, key = { "n" + it.id }) { n ->
                            Column(Modifier.fillMaxWidth().clickable { nav.push(Route.NoteEdit(n.id)) }.padding(horizontal = 16.dp, vertical = 10.dp)) {
                                if (n.title.isNotBlank()) Text(marked(n.title, words), style = At.type.bodyStrong, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(marked(snippet(n.body.ifBlank { n.quote }, words), words), style = At.type.footnote, color = c.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(lib.topic(n.topicId)?.name ?: "Inbox", style = At.type.caption, color = c.textTertiary)
                            }
                            AtDivider(inset = 16.dp)
                        }
                    }
                    if (cards.isNotEmpty()) {
                        item { AtSectionHeader("Cards", Modifier.padding(top = 8.dp)) }
                        items(cards, key = { "c" + it.id }) { k ->
                            Row(Modifier.fillMaxWidth().clickable { nav.push(Route.CardEdit(k.id)) }.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(marked(k.front, words), style = At.type.body, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Text(marked(snippet(k.back, words), words), style = At.type.footnote, color = c.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Text(if (k.isNew) "new" else if (k.fsrs.due <= now) "due" else "in " + Scheduler.formatInterval(k.fsrs.due - now), style = At.type.caption, color = c.textTertiary, modifier = Modifier.padding(start = 8.dp))
                            }
                            AtDivider(inset = 16.dp)
                        }
                    }
                    item { Text("Searching inside article text arrives in the next phase.", style = At.type.caption, color = c.textTertiary, modifier = Modifier.padding(16.dp)) }
                }
            }
        }
    }
}
