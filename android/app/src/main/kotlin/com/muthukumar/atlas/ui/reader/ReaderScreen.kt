package com.muthukumar.atlas.ui.reader

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.muthukumar.atlas.data.Anchor
import com.muthukumar.atlas.data.ContentRow
import com.muthukumar.atlas.design.components.AtButton
import com.muthukumar.atlas.design.components.AtButtonKind
import com.muthukumar.atlas.design.components.AtIcon
import com.muthukumar.atlas.design.components.AtIconButton
import com.muthukumar.atlas.design.components.ContourLoader
import com.muthukumar.atlas.design.components.Uncharted
import com.muthukumar.atlas.design.components.rememberAtHaptics
import com.muthukumar.atlas.design.icons.AtIcons
import com.muthukumar.atlas.design.theme.At
import com.muthukumar.atlas.design.theme.AtMode
import com.muthukumar.atlas.design.theme.LocalAtMode
import com.muthukumar.atlas.model.ContentState
import com.muthukumar.atlas.model.Highlight
import com.muthukumar.atlas.model.ReadStatus
import com.muthukumar.atlas.ui.Route
import com.muthukumar.atlas.ui.library
import com.muthukumar.atlas.ui.nav
import com.muthukumar.atlas.ui.session
import com.muthukumar.atlas.ui.settings
import com.muthukumar.atlas.work.Work
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject
import kotlin.math.max

/** What the selection pill is acting on: a fresh selection, or an existing highlight. */
private sealed interface Menu {
    val top: Float; val bottom: Float; val left: Float; val right: Float
    data class Selection(val anchor: Anchor, val overlaps: List<String>, override val top: Float, override val bottom: Float, override val left: Float, override val right: Float) : Menu
    data class Existing(val id: String, override val top: Float, override val bottom: Float, override val left: Float, override val right: Float) : Menu
}

/** R1–R12: the quiet room. */
@Composable
fun ReaderScreen(sourceId: String, highlightId: String?, fromReview: Boolean) {
    val session = session()
    val nav = nav()
    val lib by library()
    val source = lib.source(sourceId)
    var row by remember { mutableStateOf<ContentRow?>(null) }
    var loaded by remember { mutableStateOf(false) }
    val ctx = LocalContext.current

    LaunchedEffect(sourceId, source?.contentVersion) {
        row = session.content.get(sourceId)
        loaded = true
        if (row == null && source != null && (source.contentState == ContentState.Ready || source.contentState == ContentState.Extracting)) {
            Work.fetch(ctx, sourceId, force = false, backfill = false)
        }
    }
    // A clean copy arriving while you wait swaps in (R7 → R1).
    LaunchedEffect(sourceId) {
        session.content.index.collect { idx -> if (row == null && idx.any { it.sourceId == sourceId }) row = session.content.get(sourceId) }
    }

    if (source == null) { Box(Modifier.fillMaxSize()); return }
    LaunchedEffect(source.id) { session.actions.opened(source) }

    val r = row
    when {
        r != null -> Reader(source.id, r, highlightId, fromReview)
        !loaded -> Box(Modifier.fillMaxSize())
        // Pending or failed: read the original in the web view (R8/R9).
        source.contentState == ContentState.Pending || source.contentState == ContentState.Failed -> LaunchedEffect(Unit) { nav.replace(Route.Web(sourceId)) }
        else -> Box(Modifier.fillMaxSize().statusBarsPadding()) {
            AtIconButton(AtIcons.ChevronLeft, "Back", { nav.pop() }, Modifier.padding(4.dp))
            Column(Modifier.align(Alignment.Center).padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                ContourLoader(width = 56.dp, delayMs = 0)
                Text("Getting the clean copy onto this phone…", style = At.type.callout, color = At.colors.textSecondary)
                AtButton("Read the original", { nav.replace(Route.Web(sourceId)) }, kind = AtButtonKind.Ghost, small = true)
            }
        }
    }
}

@Composable
private fun Reader(sourceId: String, row: ContentRow, highlightId: String?, fromReview: Boolean) {
    val session = session()
    val nav = nav()
    val lib by library()
    val s by settings()
    val source = lib.source(sourceId) ?: return
    val ctx = LocalContext.current
    val haptics = rememberAtHaptics()
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val appDark = LocalAtMode.current == AtMode.Night
    val palette = ReaderTokens.palette(s.readerTheme, appDark)
    val bg = Color(android.graphics.Color.parseColor(palette.bg))
    val ink = Color(android.graphics.Color.parseColor(palette.text))
    val ink2 = Color(android.graphics.Color.parseColor(palette.text2))
    // Insets that ignore whether the bars are showing, so hiding them never shifts the layout.
    val statusInsets = WindowInsets.statusBarsIgnoringVisibility
    val statusTop = with(density) { statusInsets.asPaddingValues().calculateTopPadding().value }
    val topPx = (statusTop + 52 + 24).toInt()

    val highlights = lib.liveHighlights.filter { it.sourceId == sourceId }
    val notesByHl = lib.liveNotes.filter { it.highlightId != null && it.sourceId == sourceId }.groupBy { it.highlightId!! }
    val cardsByHl = lib.liveCards.filter { it.highlightId != null && it.sourceId == sourceId }.groupBy { it.highlightId!! }

    var web by remember { mutableStateOf<ReaderWebView?>(null) }
    var ready by remember { mutableStateOf(false) }
    var chrome by remember { mutableStateOf(true) }
    val scrollBars = remember { ScrollBars() }
    var progress by remember { mutableStateOf(source.progress) }
    var menu by remember { mutableStateOf<Menu?>(null) }
    var aa by remember { mutableStateOf(false) }
    var more by remember { mutableStateOf(false) }
    var link by remember { mutableStateOf<String?>(null) }
    var noteFor by remember { mutableStateOf<Highlight?>(null) }
    var cardFor by remember { mutableStateOf<Highlight?>(null) }
    var explain by remember { mutableStateOf(false) }
    var topicPick by remember { mutableStateOf(false) }
    var summaryEdit by remember { mutableStateOf(false) }
    var resumedAt by remember { mutableStateOf<Float?>(null) }
    var resumeChip by remember { mutableStateOf(false) }
    var pendingPop by remember { mutableStateOf<Pair<String, String>?>(null) }
    var newHl by remember { mutableStateOf<String?>(null) }
    var lastActive by remember { mutableStateOf(System.currentTimeMillis()) }
    var position by remember { mutableStateOf(source.position) }
    var seconds by remember { mutableIntStateOf(0) }

    // ---------------------------------------------------------------- page → app
    fun anchor(o: JSONObject) = Anchor(
        o.optString("quote"), o.optString("prefix"), o.optString("suffix"),
        o.optInt("startBlock"), o.optInt("startOffset"), o.optInt("endBlock"), o.optInt("endOffset"),
    )
    fun rectOf(o: JSONObject) = o.optJSONObject("rect") ?: JSONObject()

    val handler: (String, JSONObject) -> Unit = { name, o ->
        lastActive = System.currentTimeMillis()
        when (name) {
            "ready" -> ready = true
            "selection" -> {
                val rc = rectOf(o)
                val overlaps = o.optJSONArray("overlaps")?.let { a -> (0 until a.length()).map { a.getString(it) } }.orEmpty()
                menu = Menu.Selection(anchor(o), overlaps, rc.optDouble("top").toFloat(), rc.optDouble("bottom").toFloat(), rc.optDouble("left").toFloat(), rc.optDouble("right").toFloat())
            }
            "selectionCleared" -> if (menu is Menu.Selection) menu = null
            "highlightTap" -> {
                val rc = rectOf(o)
                menu = Menu.Existing(o.optString("id"), rc.optDouble("top").toFloat(), rc.optDouble("bottom").toFloat(), rc.optDouble("left").toFloat(), rc.optDouble("right").toFloat())
            }
            "glyph" -> {
                val id = o.optString("id")
                if (o.optString("kind") == "note") notesByHl[id]?.firstOrNull()?.let { nav.push(Route.NoteEdit(it.id)) }
                else cardsByHl[id]?.firstOrNull()?.let { nav.push(Route.CardEdit(it.id)) }
            }
            "link" -> link = o.optString("href")
            "tapMiddle" -> { menu = null; chrome = !chrome }
            "scroll" -> {
                val dy = o.optDouble("dy")
                progress = o.optDouble("progress").toFloat()
                scrollBars.on(dy, o.optDouble("y"))?.let { chrome = it }
                if (menu is Menu.Existing) menu = null
            }
            "position" -> {
                position = o.optString("position")
                scope.launch { session.actions.savePositionLocal(sourceId, position, o.optDouble("progress").toFloat()) }
            }
            "landed" -> haptics.gestureEnd()
            "action" -> when (o.optString("act")) {
                "done" -> { haptics.complete(); session.actions.markDone(source); if (!source.explainAsked) explain = true }
                "not-yet" -> web?.js("window.scrollBy({top:-window.innerHeight*0.6,behavior:'smooth'})")
                "explain" -> explain = true
                "suggest" -> nav.push(Route.Suggest(sourceId))
                "summary-toggle" -> session.actions.setSummaryCollapsed(sourceId, !source.summaryCollapsed)
                "summary-edit" -> summaryEdit = true
            }
        }
    }

    // ---------------------------------------------------------------- app → page
    val html = remember(row.version, row.markdown, source.summary, source.summaryCollapsed, source.title) {
        ReaderPage.build(source, row.markdown, session.content, ReaderTokens.vars(s, appDark, topPx))
    }
    LaunchedEffect(web, html) {
        val w = web ?: return@LaunchedEffect
        ready = false
        w.loadDataWithBaseURL(ReaderPage.ORIGIN + "/reader/", html, "text/html", "utf-8", null)
    }
    // Live restyle from the Aa sheet; the page keeps your place.
    LaunchedEffect(ready, s.readerFont, s.readerSize, s.readerSpacing, s.readerTheme, appDark) {
        if (!ready) return@LaunchedEffect
        val vars = JSONObject(ReaderTokens.vars(s, appDark, topPx)).toString()
        val (note, card) = ReaderTokens.glyphs(palette)
        web?.js("atlas.setGlyphs(${ReaderPage.js(note)},${ReaderPage.js(card)});atlas.restyle($vars)")
    }
    val hlJson = ReaderPage.highlightsJson(highlights, notesByHl.keys, cardsByHl.keys)
    LaunchedEffect(ready, hlJson) {
        if (!ready) return@LaunchedEffect
        val (note, card) = ReaderTokens.glyphs(palette)
        val opts = JSONObject().apply {
            newHl?.let { put("newId", it) }
            pendingPop?.let { put("popId", it.first); put("popKind", it.second) }
        }
        web?.js("atlas.setGlyphs(${ReaderPage.js(note)},${ReaderPage.js(card)});atlas.setHighlights($hlJson,$opts)")
        newHl = null; pendingPop = null
    }
    LaunchedEffect(ready, source.status, source.explainAsked) {
        if (ready) web?.js("document.getElementById('end').innerHTML=${ReaderPage.js(ReaderPage.endBlock(source.status == ReadStatus.Done, source.explainAsked))}")
    }
    // Resume where you left off (no animation), or land on the passage and pulse it.
    var placedOnce by remember(html) { mutableStateOf(false) }
    LaunchedEffect(ready) {
        if (!ready || placedOnce) return@LaunchedEffect
        placedOnce = true
        delay(60)
        if (highlightId != null) {
            delay(120)
            web?.js("atlas.goTo(${ReaderPage.js(highlightId)}, true)")
        } else {
            val local = session.content.dao.position(sourceId)
            val pos = local?.position?.takeIf { it.isNotBlank() } ?: source.position
            if (pos.isNotBlank() && !pos.startsWith("0:0.0")) {
                web?.js("atlas.restore(${ReaderPage.js(pos)}, false)")
                resumedAt = local?.progress ?: source.progress
                resumeChip = true
                delay(4_000); resumeChip = false
            }
        }
    }

    // Reading time: counts while the screen is on and you've touched or scrolled in the last 2 minutes.
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var resumed by remember { mutableStateOf(lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) }
    DisposableEffect(lifecycle) {
        val obs = LifecycleEventObserver { _, e ->
            resumed = lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
            if (e == Lifecycle.Event.ON_PAUSE) {
                session.actions.pushPosition(sourceId, position, progress)
                session.actions.addReadingSeconds(seconds); seconds = 0
            }
        }
        lifecycle.addObserver(obs)
        onDispose {
            lifecycle.removeObserver(obs)
            session.actions.pushPosition(sourceId, position, progress)
            session.actions.addReadingSeconds(seconds)
        }
    }
    LaunchedEffect(resumed) {
        while (resumed) {
            delay(1_000)
            if (System.currentTimeMillis() - lastActive < 120_000) seconds++
            if (seconds >= 60) { session.actions.addReadingSeconds(seconds); seconds = 0 }
        }
    }

    // Reading is immersive: the status and navigation bars hide with the top bar and return with it.
    val view = androidx.compose.ui.platform.LocalView.current
    val window = remember(view) { (view.context as? android.app.Activity)?.window }
    val showBars = chrome && menu == null
    LaunchedEffect(showBars, window) { window?.let { Immersive.set(it, view, showBars) } }
    DisposableEffect(window) { onDispose { window?.let { Immersive.set(it, view, true) } } }

    BackHandler(enabled = menu != null) { menu = null; web?.js("atlas.clearSelection()") }

    // ---------------------------------------------------------------- actions
    fun highlightFrom(m: Menu.Selection): Highlight {
        val h = session.actions.addHighlight(sourceId, m.anchor)
        if (m.overlaps.isNotEmpty()) session.actions.mergeHighlights(h, highlights.filter { it.id in m.overlaps })
        newHl = h.id
        web?.js("atlas.clearSelection()")
        menu = null
        return h
    }
    fun copy(text: String) {
        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("Passage", "$text\n— ${source.displayTitle}, ${source.site}"))
        haptics.saved()
        nav.snack.show("Copied")
    }

    Box(Modifier.fillMaxSize().background(bg)) {
        AndroidView(
            factory = { c -> ReaderWebView(c).also { w -> w.events = { n, o -> handler(n, o) }; web = w } },
            update = { it.events = { n, o -> handler(n, o) } },
            modifier = Modifier.fillMaxSize(),
            onRelease = { it.destroy() },
        )

        // Progress: a 2 px line along the top edge, with a tick where you resumed.
        Canvas(Modifier.fillMaxWidth().windowInsetsPadding(statusInsets).height(2.dp)) {
            drawRect(ink.copy(alpha = 0.6f), size = size.copy(width = size.width * progress))
            resumedAt?.let { x -> drawRect(ink2, Offset(size.width * x - 1.dp.toPx(), 0f), size.copy(width = 2.dp.toPx(), height = size.height * 3)) }
        }

        // Top bar: back · title · Aa · ⋯ ; hides as you scroll down.
        AnimatedVisibility(
            chrome && menu == null,
            enter = slideInVertically(spring(dampingRatio = 1f, stiffness = 380f)) { -it } + fadeIn(),
            exit = slideOutVertically(spring(dampingRatio = 1f, stiffness = 380f)) { -it } + fadeOut(),
        ) {
            Column(Modifier.fillMaxWidth().background(bg).windowInsetsPadding(statusInsets)) {
                Row(Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    AtIconButton(AtIcons.ChevronLeft, "Back", { nav.pop() }, tint = ink)
                    Column(Modifier.weight(1f).padding(horizontal = 4.dp)) {
                        val titleAlpha by animateFloatAsState(if (progress > 0.03f) 1f else 0f, tween(200), label = "t")
                        Text(source.displayTitle, style = At.type.footnote, color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.graphicsLayer { alpha = titleAlpha })
                        val left = max(0, ((1 - progress) * (if (source.minutes > 0) source.minutes else row.words / 230)).toInt())
                        Text("${(progress * 100).toInt()}% · $left min left", style = At.type.caption.copy(fontFeatureSettings = "tnum"), color = ink2)
                    }
                    if (highlights.size > 1) Text("${highlights.size} highlights", style = At.type.caption, color = ink2, modifier = Modifier.padding(end = 4.dp))
                    AtIconButton(AtIcons.TypeSize, "Text and theme", { aa = true }, tint = ink)
                    AtIconButton(AtIcons.Ellipsis, "More", { more = true }, tint = ink)
                }
            }
        }

        // "Resumed · Start from top" for 4 s.
        AnimatedVisibility(resumeChip, Modifier.align(Alignment.TopCenter).windowInsetsPadding(statusInsets).padding(top = 64.dp), enter = fadeIn() + scaleIn(initialScale = 0.96f), exit = fadeOut()) {
            Row(
                Modifier.shadow(6.dp, RoundedCornerShape(50)).clip(RoundedCornerShape(50)).background(At.colors.overlay).padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Resumed", style = At.type.footnote, color = At.colors.textSecondary)
                Text("Start from top", style = At.type.footnote, color = At.colors.text, modifier = Modifier.clickable { resumeChip = false; resumedAt = null; web?.js("atlas.toTop()") })
            }
        }

        // The selection / highlight menu: a pill 8 dp above the selection, flipped below when there's no room.
        menu?.let { m -> SelectionPill(m, statusTop,
            onHighlight = { if (m is Menu.Selection) { val h = highlightFrom(m); haptics.complete(); nav.undoable("Highlighted") { session.actions.delete("highlights", h.id) } } },
            onNote = {
                val h = when (m) { is Menu.Selection -> highlightFrom(m); is Menu.Existing -> highlights.firstOrNull { it.id == m.id } }
                menu = null
                h?.let { hh -> notesByHl[hh.id]?.firstOrNull()?.let { nav.push(Route.NoteEdit(it.id)) } ?: run { haptics.saved(); noteFor = hh } }
            },
            onCard = {
                val h = when (m) { is Menu.Selection -> highlightFrom(m); is Menu.Existing -> highlights.firstOrNull { it.id == m.id } }
                menu = null
                h?.let { hh -> cardsByHl[hh.id]?.firstOrNull()?.let { nav.push(Route.CardEdit(it.id)) } ?: run { haptics.saved(); cardFor = hh } }
            },
            onCopy = {
                val text = when (m) { is Menu.Selection -> m.anchor.quote; is Menu.Existing -> highlights.firstOrNull { it.id == m.id }?.quote.orEmpty() }
                copy(text); menu = null; web?.js("atlas.clearSelection()")
            },
            onRemove = if (m is Menu.Existing) ({
                val undo = session.actions.delete("highlights", m.id)
                menu = null
                nav.undoable("Highlight removed", undo)
            }) else null,
        ) }

        if (fromReview) {
            Box(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 20.dp)) {
                AtButton("Back to review", { nav.pop() }, icon = AtIcons.ArrowLeft, modifier = Modifier.shadow(10.dp, RoundedCornerShape(50)))
            }
        }
    }

    if (aa) AaSheet(onDismiss = { aa = false })
    if (more) SourceMenu(source, onDismiss = { more = false }, onMove = { more = false; topicPick = true }, onExplain = { more = false; explain = true })
    if (topicPick) com.muthukumar.atlas.ui.lists.TopicPickerSheet(lib, source.topicId, onDismiss = { topicPick = false }) { session.actions.setTopic(sourceId, it); topicPick = false }
    link?.let { url -> LinkSheet(url, onDismiss = { link = null }) }
    noteFor?.let { h -> NoteSheet(h.quote, onDismiss = { noteFor = null }) { body ->
        session.actions.saveNote(session.actions.newNote(source.topicId, sourceId, h, body))
        haptics.complete(); pendingPop = h.id to "note"; noteFor = null
    } }
    cardFor?.let { h -> MakeCardSheet(h.quote, source.displayTitle, onDismiss = { cardFor = null }) { front, back ->
        session.actions.saveCard(session.actions.newCard(front, back, source.topicId, sourceId, h))
        haptics.complete(); pendingPop = h.id to "card"; cardFor = null
    } }
    if (explain) ExplainSheet(onDismiss = { explain = false; session.actions.skipExplain(source) }) { text ->
        session.actions.explainBack(source, text); haptics.complete(); explain = false
        nav.snack.show("Saved as a note: In my own words")
    }
    if (summaryEdit) SummaryEditSheet(source.summary, onDismiss = { summaryEdit = false }) { session.actions.setSummary(sourceId, it); summaryEdit = false }
}

@Composable
private fun SelectionPill(
    m: Menu, statusTop: Float,
    onHighlight: () -> Unit, onNote: () -> Unit, onCard: () -> Unit, onCopy: () -> Unit, onRemove: (() -> Unit)?,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val w = maxWidth.value
        val h = maxHeight.value
        val pillW = if (onRemove != null) 300f else 320f
        val above = m.top - 44f - 8f
        val y = when {
            m.top - statusTop < 64f && m.bottom + 60f < h -> m.bottom + 8f   // no room above: go below
            m.bottom - m.top > h -> h - 140f                                 // taller than the screen: pin near the bottom
            else -> above
        }
        val x = ((m.left + m.right) / 2f - pillW / 2f).coerceIn(12f, max(12f, w - pillW - 12f))
        val c = At.colors
        var shown by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { shown = true }
        val scale by animateFloatAsState(if (shown) 1f else 0.96f, spring(0.9f, 700f), label = "pill")
        val alpha by animateFloatAsState(if (shown) 1f else 0f, tween(120), label = "pillA")
        Row(
            Modifier.offset(x.dp, y.dp).graphicsLayer { scaleX = scale; scaleY = scale; this.alpha = alpha }
                .shadow(12.dp, RoundedCornerShape(50)).clip(RoundedCornerShape(50)).background(c.overlay).height(44.dp).padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onRemove == null) PillAction("Highlight", AtIcons.Highlighter, filled = true, onClick = onHighlight)
            PillAction("Note", AtIcons.StickyNote, onClick = onNote)
            PillAction("Card", AtIcons.Card, onClick = onCard)
            PillAction("Copy", AtIcons.Copy, onClick = onCopy)
            if (onRemove != null) PillAction("Remove", AtIcons.Eraser, onClick = onRemove)
        }
    }
}

@Composable
private fun PillAction(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, filled: Boolean = false, onClick: () -> Unit) {
    val c = At.colors
    Row(
        Modifier.height(36.dp).clip(RoundedCornerShape(50)).background(if (filled) c.text else Color.Transparent).clickable(onClick = onClick).padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        AtIcon(icon, tint = if (filled) c.canvas else c.text, size = 18.dp)
        Text(label, style = At.type.callout, color = if (filled) c.canvas else c.text)
    }
}

/** Opens a URL outside Atlas. */
fun openExternal(ctx: Context, url: String) {
    runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

/** Hides or shows the system bars; a swipe from the edge shows them for a moment while hidden. */
object Immersive {
    fun set(window: android.view.Window, view: android.view.View, show: Boolean) {
        val c = androidx.core.view.WindowCompat.getInsetsController(window, view)
        c.systemBarsBehavior = androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        val bars = androidx.core.view.WindowInsetsCompat.Type.systemBars()
        if (show) c.show(bars) else c.hide(bars)
    }
}

/**
 * Hide-on-scroll for reading chrome. Scroll events arrive a few pixels at a time, so it adds them
 * up: 24 px down hides, 64 px up (or reaching the top) shows. A change of direction starts over.
 */
class ScrollBars {
    private var run = 0.0
    fun on(dy: Double, y: Double): Boolean? {
        if (y < 40) { run = 0.0; return true }
        if (dy == 0.0) return null
        run = if ((dy > 0) == (run > 0)) run + dy else dy
        return when {
            run > 24 -> false
            run < -64 -> true
            else -> null
        }
    }
}
