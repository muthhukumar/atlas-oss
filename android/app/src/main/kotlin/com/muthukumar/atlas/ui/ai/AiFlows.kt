package com.muthukumar.atlas.ui.ai

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.muthukumar.atlas.data.Anchor
import com.muthukumar.atlas.data.ContentRow
import com.muthukumar.atlas.design.components.AtButton
import com.muthukumar.atlas.design.components.AtButtonKind
import com.muthukumar.atlas.design.components.AtIcon
import com.muthukumar.atlas.design.components.AtIconButton
import com.muthukumar.atlas.design.components.AtSegmented
import com.muthukumar.atlas.design.components.AtTextField
import com.muthukumar.atlas.design.components.Uncharted
import com.muthukumar.atlas.design.components.rememberAtHaptics
import com.muthukumar.atlas.design.icons.AtIcons
import com.muthukumar.atlas.design.theme.At
import com.muthukumar.atlas.model.Ai
import com.muthukumar.atlas.model.CardParse
import com.muthukumar.atlas.model.Passage
import com.muthukumar.atlas.model.Source
import com.muthukumar.atlas.model.Suggestion
import com.muthukumar.atlas.ui.capture.clipboardText
import com.muthukumar.atlas.ui.common.plural
import com.muthukumar.atlas.ui.common.readerFamily
import com.muthukumar.atlas.ui.library
import com.muthukumar.atlas.ui.nav
import com.muthukumar.atlas.ui.session
import com.muthukumar.atlas.ui.settings
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

private fun copy(ctx: Context, label: String, text: String) =
    (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText(label, text))

/** Loads the clean copy; AI flows need it (the prompt carries the article). */
@Composable
private fun WithContent(sourceId: String, title: String, body: @Composable (Source, ContentRow) -> Unit) {
    val session = session()
    val nav = nav()
    val lib by library()
    val source = lib.source(sourceId)
    var row by remember { mutableStateOf<ContentRow?>(null) }
    var loaded by remember { mutableStateOf(false) }
    LaunchedEffect(sourceId) { row = session.content.get(sourceId); loaded = true }
    val r = row
    when {
        source == null || !loaded -> Box(Modifier.fillMaxSize().background(At.colors.canvas))
        r == null -> Column(Modifier.fillMaxSize().background(At.colors.canvas).statusBarsPadding()) {
            AtIconButton(AtIcons.X, "Close", { nav.pop() }, Modifier.padding(4.dp))
            Uncharted("$title needs the clean copy", "Once the article is on this phone, Atlas can build the prompt from it.")
        }
        else -> body(source, r)
    }
}

/** Copy · Paste · Review, with the current step filled. */
@Composable
private fun Steps(step: Int, labels: List<String>) {
    val c = At.colors
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        labels.forEachIndexed { i, l ->
            val done = i < step
            val now = i == step
            val bg by animateColorAsState(if (now) c.text else if (done) c.surface else androidx.compose.ui.graphics.Color.Transparent, tween(200), label = "s")
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.size(20.dp).clip(CircleShape).background(bg).border(1.dp, if (now || done) androidx.compose.ui.graphics.Color.Transparent else c.line, CircleShape), contentAlignment = Alignment.Center) {
                    if (done) AtIcon(AtIcons.Check, tint = c.text, size = 12.dp)
                    else Text("${i + 1}", style = At.type.caption, color = if (now) c.canvas else c.textTertiary)
                }
                Text(l, style = At.type.footnote, color = if (now) c.text else c.textTertiary)
            }
        }
    }
}

@Composable
private fun TopBar(title: String, onClose: () -> Unit, trailing: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        AtIconButton(AtIcons.X, "Close", onClose)
        Text(title, style = At.type.bodyStrong, color = At.colors.text, modifier = Modifier.weight(1f).padding(start = 4.dp))
        trailing()
    }
}

/** The prompt, collapsed to a few lines; tap to read it all. */
@Composable
private fun PromptPreview(prompt: String) {
    val c = At.colors
    var open by remember { mutableStateOf(false) }
    Text(
        prompt, maxLines = if (open) Int.MAX_VALUE else 9,
        style = At.type.mono.copy(fontSize = 12.sp, lineHeight = 17.sp), color = c.textSecondary,
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(c.surface).clickable { open = !open }.animateContentSize(spring(1f, 500f)).padding(14.dp),
    )
}

/** A2 + A4: paste the reply. Reads the clipboard only when you tap. */
@Composable
private fun PasteStep(onReply: (String) -> Unit, error: Boolean, onCopyAgain: () -> Unit, errorText: String, tip: String) {
    val ctx = LocalContext.current
    val c = At.colors
    var manual by remember { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        if (error) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).border(1.dp, c.line, RoundedCornerShape(12.dp)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(errorText, style = At.type.body, color = c.text)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AtButton("Copy prompt again", onCopyAgain, kind = AtButtonKind.Secondary, small = true)
                    AtButton("Paste again", { onReply(clipboardText(ctx)) }, small = true)
                }
                Text(tip, style = At.type.caption, color = c.textTertiary)
            }
        } else {
            AtButton("Paste reply", { onReply(clipboardText(ctx)) }, Modifier.fillMaxWidth().height(64.dp), icon = AtIcons.ClipboardPaste)
            Text("Or long-press the box below and paste.", style = At.type.caption, color = c.textTertiary)
        }
        AtTextField(manual, { manual = it; if (it.length > 40) onReply(it) }, placeholder = "The AI's reply", singleLine = false, modifier = Modifier.heightIn(min = 120.dp, max = 240.dp))
    }
}

// ---------------------------------------------------------------------------- suggest cards

/** A1–A4: suggest cards from the clean copy, through any AI chat. */
@Composable
fun SuggestScreen(sourceId: String) = WithContent(sourceId, "Suggest cards") { source, row -> Suggest(source, row) }

@Composable
private fun Suggest(source: Source, row: ContentRow) {
    val session = session()
    val nav = nav()
    val ctx = LocalContext.current
    val haptics = rememberAtHaptics()
    val c = At.colors
    val pending = remember { (Ai.parseCards(source.pendingSuggestions) as? CardParse.Ok)?.cards.orEmpty() }
    var step by remember { mutableIntStateOf(if (pending.isNotEmpty()) 2 else 0) }
    var count by remember { mutableIntStateOf(1) }
    val counts = listOf(5, 8, 12)
    val text = row.text.ifBlank { row.markdown }
    val prompt = remember(count) { Ai.cardsPrompt(counts[count], source.displayTitle, source.site, text) }
    val articleWords = remember { text.split(Regex("\\s+")).count { it.isNotEmpty() } }
    val promptWords = remember(prompt) { prompt.split(Regex("\\s+")).count { it.isNotEmpty() } }
    var error by remember { mutableStateOf(false) }
    var parsed by remember { mutableStateOf<CardParse.Ok?>(null) }
    val cards = remember { mutableStateListOf<Suggestion>().also { it += pending } }
    var at by remember { mutableIntStateOf(0) }

    fun leave() {
        val rest = if (step == 2) cards.drop(at) else emptyList()
        session.actions.setPendingSuggestions(source.id, if (rest.isEmpty()) "" else Ai.serialize(rest))
        nav.pop()
        if (rest.isNotEmpty()) nav.snack.show("${plural(rest.size, "suggestion")} waiting on this source")
    }
    BackHandler { leave() }

    Column(Modifier.fillMaxSize().background(c.canvas).navigationBarsPadding().imePadding()) {
        TopBar(if (step == 2 && cards.isNotEmpty()) "${minOf(at + 1, cards.size)} of ${cards.size}" else "Suggest cards", ::leave)
        Steps(step, listOf("Copy", "Paste", "Review"))
        AnimatedContent(step, Modifier.weight(1f), transitionSpec = { (slideInHorizontally(tween(220)) { it / 4 } + fadeIn(tween(220))) togetherWith fadeOut(tween(120)) }, label = "step") { st ->
            when (st) {
                0 -> Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    PromptPreview(prompt)
                    Text(
                        "${"%,d".format(minOf(articleWords, Ai.MAX_WORDS))} words of article · about ${"%,d".format(promptWords)} words in all" +
                            if (articleWords > Ai.MAX_WORDS) " · trimmed to the first ${"%,d".format(Ai.MAX_WORDS)}" else "",
                        style = At.type.caption, color = c.textTertiary,
                    )
                    Text("How many cards", style = At.type.footnote, color = c.textSecondary)
                    AtSegmented(counts.map { "$it" }, count, onSelect = { count = it })
                    AtButton("Copy prompt", { copy(ctx, "Prompt", prompt); haptics.saved(); step = 1 }, Modifier.fillMaxWidth(), icon = AtIcons.Copy)
                    Text("Paste it into any AI chat, then copy the whole reply and come back.", style = At.type.footnote, color = c.textSecondary)
                }
                1 -> Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    val ok = parsed
                    if (ok != null) {
                        val linked = ok.cards.count { it.source.isNotBlank() && Passage.find(text, it.source) != null }
                        Text(
                            "Read ${plural(ok.cards.size, "card")} · $linked linked to a passage" + if (ok.skipped > 0) " · skipped ${ok.skipped} that were incomplete" else "",
                            style = At.type.body, color = c.text,
                        )
                        AtButton("Review ${plural(ok.cards.size, "suggestion")}", { cards.clear(); cards += ok.cards; at = 0; step = 2 }, Modifier.fillMaxWidth())
                        Text("Nothing is added until you keep it.", style = At.type.caption, color = c.textTertiary)
                    } else PasteStep(
                        onReply = { reply ->
                            when (val r = Ai.parseCards(reply)) {
                                is CardParse.Ok -> { haptics.complete(); parsed = r; error = false }
                                CardParse.Empty -> if (reply.isNotBlank()) { haptics.reject(); error = true }
                            }
                        },
                        error = error,
                        onCopyAgain = { copy(ctx, "Prompt", prompt); haptics.saved(); error = false },
                        errorText = "Couldn't read cards from that reply. Check that the reply still has its ===CARD=== lines, or copy the prompt again.",
                        tip = "Tip: some chats reformat answers as a list. Asking the chat to “use the exact format” usually fixes it.",
                    )
                }
                else -> Approve(source, text, cards, at, onAt = { at = it }, onFinish = ::leave)
            }
        }
    }
}

/** A3: one card at a time, the next one peeking behind it. Swipe right to keep, left to discard. */
@Composable
private fun Approve(source: Source, text: String, cards: MutableList<Suggestion>, at: Int, onAt: (Int) -> Unit, onFinish: () -> Unit) {
    val session = session()
    val haptics = rememberAtHaptics()
    val scope = rememberCoroutineScope()
    val c = At.colors
    val s by settings()
    var editing by remember(at) { mutableStateOf(false) }
    var front by remember(at) { mutableStateOf(cards.getOrNull(at)?.front.orEmpty()) }
    var back by remember(at) { mutableStateOf(cards.getOrNull(at)?.back.orEmpty()) }
    val kept = remember { mutableStateListOf<Pair<Int, String>>() } // index → card id (for undo)
    val dx = remember(at) { Animatable(0f) }
    var crossed by remember(at) { mutableStateOf(false) }

    if (at >= cards.size) {
        Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Spacer(Modifier.weight(0.4f))
            Text("All reviewed.", style = At.type.title2, color = c.text)
            Text("Kept ${plural(kept.size, "card")}. They join your reviews tomorrow.", style = At.type.body, color = c.textSecondary)
            Spacer(Modifier.weight(1f))
            AtButton("Done", onFinish, Modifier.fillMaxWidth())
        }
        return
    }
    val sug = cards[at]
    val range = remember(at) { if (sug.source.isBlank()) null else Passage.find(text, sug.source) }

    fun keep() {
        val h = range?.let { r ->
            val quote = text.substring(r.first, r.last + 1)
            val pre = text.substring(maxOf(0, r.first - 32), r.first)
            val suf = text.substring(r.last + 1, minOf(text.length, r.last + 33))
            val block = text.substring(0, r.first).split("\n\n").size - 1
            val blockStart = text.lastIndexOf("\n\n", r.first).let { if (it < 0) 0 else it + 2 }
            val endBlock = quote.split("\n\n").size - 1 + block
            val endStart = text.lastIndexOf("\n\n", r.last).let { if (it < 0) 0 else it + 2 }
            session.actions.addHighlight(source.id, Anchor(quote, pre, suf, block, r.first - blockStart, endBlock, r.last + 1 - endStart))
        }
        val card = session.actions.saveCard(session.actions.newCard(front.trim(), back.trim(), source.topicId, source.id, h))
        kept += at to card.id
        haptics.complete()
        onAt(at + 1)
    }
    fun discard() { haptics.uncomplete(); onAt(at + 1) }

    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            // The next card peeks behind.
            if (at + 1 < cards.size) Box(
                Modifier.fillMaxWidth().padding(horizontal = 14.dp).offset(y = 10.dp).height(120.dp).clip(RoundedCornerShape(18.dp)).background(c.surface).border(1.dp, c.lineSubtle, RoundedCornerShape(18.dp)),
            )
            Column(
                Modifier.fillMaxWidth()
                    .offset { IntOffset(dx.value.roundToInt(), 0) }
                    .graphicsLayer { rotationZ = dx.value / 60f }
                    .clip(RoundedCornerShape(18.dp)).background(c.raised).border(1.dp, c.line, RoundedCornerShape(18.dp))
                    .pointerInput(at, editing) {
                        if (editing) return@pointerInput
                        val threshold = size.width * 0.3f
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                scope.launch {
                                    when {
                                        dx.value > threshold -> { dx.animateTo(size.width * 1.2f, tween(160)); keep() }
                                        dx.value < -threshold -> { dx.animateTo(-size.width * 1.2f, tween(160)); discard() }
                                        else -> dx.animateTo(0f, spring(0.7f, 600f))
                                    }
                                }
                            },
                        ) { _, d ->
                            scope.launch { dx.snapTo(dx.value + d) }
                            val over = abs(dx.value) > threshold
                            if (over != crossed) { crossed = over; if (over) haptics.threshold() }
                        }
                    }
                    .verticalScroll(rememberScrollState()).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text("Suggested card", style = At.type.caption, color = c.textTertiary)
                if (editing) {
                    AtTextField(front, { front = it }, label = "Front", singleLine = false)
                    AtTextField(back, { back = it }, label = "Back", singleLine = false)
                } else {
                    Text(front, style = At.type.title3, color = c.text)
                    Text(back, style = At.type.body, color = c.textSecondary)
                }
                if (sug.source.isNotBlank()) Row {
                    Box(Modifier.size(2.dp, 40.dp).background(c.lineStrong))
                    Text(
                        sug.source, maxLines = 5, color = c.textSecondary, modifier = Modifier.padding(start = 12.dp),
                        style = TextStyle(fontFamily = readerFamily(s.readerFont), fontSize = 15.sp, lineHeight = 22.sp, fontStyle = FontStyle.Italic),
                    )
                }
                Text(if (range != null) "Matched passage" else "No matching passage", style = At.type.caption, color = c.textTertiary)
            }
        }
        Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            AtIconButton(AtIcons.RotateCcw, "Undo", {
                val last = kept.lastOrNull()
                if (at == 0) return@AtIconButton
                if (last != null && last.first == at - 1) { session.actions.delete("cards", last.second); kept.removeAt(kept.lastIndex) }
                haptics.uncomplete(); onAt(at - 1)
            }, enabled = at > 0)
            AtButton("Discard", ::discard, Modifier.weight(1f), kind = AtButtonKind.Secondary, icon = AtIcons.X)
            AtIconButton(if (editing) AtIcons.Check else AtIcons.Pencil, if (editing) "Done editing" else "Edit", { editing = !editing })
            AtButton("Keep", ::keep, Modifier.weight(1f), icon = AtIcons.Check, enabled = front.isNotBlank() && back.isNotBlank())
        }
    }
}

// ---------------------------------------------------------------------------- summarize

/** A5: the same two steps with a summary format. Stored on the source, not as a note. */
@Composable
fun SummarizeScreen(sourceId: String) = WithContent(sourceId, "Summarize with AI") { source, row -> Summarize(source, row) }

@Composable
private fun Summarize(source: Source, row: ContentRow) {
    val session = session()
    val nav = nav()
    val ctx = LocalContext.current
    val haptics = rememberAtHaptics()
    val c = At.colors
    val prompt = remember { Ai.summaryPrompt(source.displayTitle, row.text.ifBlank { row.markdown }) }
    var step by remember { mutableIntStateOf(0) }
    var error by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().background(c.canvas).navigationBarsPadding().imePadding()) {
        TopBar("Summarize with AI", { nav.pop() })
        Steps(step, listOf("Copy", "Paste"))
        AnimatedContent(step, Modifier.weight(1f), transitionSpec = { (slideInHorizontally(tween(220)) { it / 4 } + fadeIn(tween(220))) togetherWith fadeOut(tween(120)) }, label = "step") { st ->
            Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                if (st == 0) {
                    PromptPreview(prompt)
                    AtButton("Copy prompt", { copy(ctx, "Prompt", prompt); haptics.saved(); step = 1 }, Modifier.fillMaxWidth(), icon = AtIcons.Copy)
                    Text("Paste it into any AI chat, then copy the whole reply and come back. The summary sits at the top of the source, apart from your own notes.", style = At.type.footnote, color = c.textSecondary)
                } else PasteStep(
                    onReply = { reply ->
                        val sum = Ai.parseSummary(reply)
                        if (sum != null) {
                            session.actions.setSummary(source.id, sum)
                            haptics.complete(); nav.pop(); nav.snack.show("Summary added to the top")
                        } else if (reply.isNotBlank()) { haptics.reject(); error = true }
                    },
                    error = error,
                    onCopyAgain = { copy(ctx, "Prompt", prompt); haptics.saved(); error = false },
                    errorText = "Couldn't find the summary in that reply. Check that it still has its ===SUMMARY=== lines, or copy the prompt again.",
                    tip = "Tip: asking the chat to “use the exact format” usually fixes it.",
                )
            }
        }
    }
}
