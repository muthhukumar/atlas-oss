package com.muthukumar.atlas.ui.reader

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.muthukumar.atlas.data.CaptureResult
import com.muthukumar.atlas.design.components.AtButton
import com.muthukumar.atlas.design.components.AtButtonKind
import com.muthukumar.atlas.design.components.AtIconButton
import com.muthukumar.atlas.design.components.AtSegmented
import com.muthukumar.atlas.design.components.AtSheet
import com.muthukumar.atlas.design.components.AtSheetOption
import com.muthukumar.atlas.design.components.AtTextField
import com.muthukumar.atlas.design.components.rememberAtHaptics
import com.muthukumar.atlas.design.icons.AtIcons
import com.muthukumar.atlas.design.theme.At
import com.muthukumar.atlas.design.theme.AtMode
import com.muthukumar.atlas.design.theme.LocalAtMode
import com.muthukumar.atlas.model.LineSpacing
import com.muthukumar.atlas.model.ReadStatus
import com.muthukumar.atlas.model.ReaderFont
import com.muthukumar.atlas.model.ReaderTheme
import com.muthukumar.atlas.model.Source
import com.muthukumar.atlas.ui.Route
import com.muthukumar.atlas.ui.common.ReaderFonts
import com.muthukumar.atlas.ui.common.readerFamily
import com.muthukumar.atlas.ui.nav
import com.muthukumar.atlas.ui.session
import com.muthukumar.atlas.ui.settings

/** §8: font, size, spacing, theme. The article changes live behind the sheet. */
@Composable
fun AaSheet(onDismiss: () -> Unit) {
    val store = session().store
    val s by settings()
    val haptics = rememberAtHaptics()
    val appDark = LocalAtMode.current == AtMode.Night
    AtSheet(onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Label("Font")
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReaderFont.entries.forEach { f ->
                    val sel = s.readerFont == f
                    val border by animateColorAsState(if (sel) At.colors.text else At.colors.line, At.motion.fast(), label = "f")
                    Box(
                        Modifier.clip(RoundedCornerShape(10.dp)).border(if (sel) 1.5.dp else 1.dp, border, RoundedCornerShape(10.dp))
                            .clickable { haptics.toggle(true); store.saveSettings(s.copy(readerFont = f)) }.padding(horizontal = 14.dp, vertical = 10.dp),
                    ) { Text(ReaderFonts.label(f), style = TextStyle(fontFamily = readerFamily(f), fontSize = 16.sp), color = At.colors.text) }
                }
            }
            Label("Size  ·  ${ReaderTokens.sizeOf(s.readerSize)}")
            Row(verticalAlignment = Alignment.CenterVertically) {
                AtIconButton(AtIcons.TypeSize, "Smaller", {
                    if (s.readerSize > 1) { haptics.tick(); store.saveSettings(s.copy(readerSize = s.readerSize - 1)) } else haptics.reject()
                })
                Slider(
                    value = s.readerSize.toFloat(), valueRange = 1f..ReaderTokens.STEPS.toFloat(), steps = ReaderTokens.STEPS - 2,
                    onValueChange = { v -> val n = v.toInt(); if (n != s.readerSize) { haptics.tick(); store.saveSettings(s.copy(readerSize = n)) } },
                    modifier = Modifier.weight(1f),
                    colors = SliderDefaults.colors(thumbColor = At.colors.text, activeTrackColor = At.colors.text, inactiveTrackColor = At.colors.line, activeTickColor = At.colors.canvas, inactiveTickColor = At.colors.lineStrong),
                )
                AtIconButton(AtIcons.TypeSize, "Larger", {
                    if (s.readerSize < ReaderTokens.STEPS) { haptics.tick(); store.saveSettings(s.copy(readerSize = s.readerSize + 1)) } else haptics.reject()
                }, tint = At.colors.text)
            }
            Label("Spacing")
            AtSegmented(listOf("Compact", "Normal", "Relaxed"), s.readerSpacing.ordinal, onSelect = { store.saveSettings(s.copy(readerSpacing = LineSpacing.entries[it])) })
            Label("Theme")
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                ReaderTheme.entries.forEach { t ->
                    val p = ReaderTokens.palette(t, appDark)
                    val sel = s.readerTheme == t
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            Modifier.size(44.dp).clip(CircleShape).background(Color(android.graphics.Color.parseColor(p.bg)))
                                .border(if (sel) 2.dp else 1.dp, if (sel) At.colors.text else At.colors.line, CircleShape)
                                .clickable { haptics.toggle(true); store.saveSettings(s.copy(readerTheme = t)) },
                            contentAlignment = Alignment.Center,
                        ) { Text("Aa", style = TextStyle(fontFamily = readerFamily(s.readerFont), fontSize = 15.sp), color = Color(android.graphics.Color.parseColor(p.text))) }
                        Text(t.name, style = At.type.caption, color = if (sel) At.colors.text else At.colors.textSecondary)
                    }
                }
            }
        }
    }
}

@Composable private fun Label(t: String) = Text(t, style = At.type.caption, color = At.colors.textSecondary)

/** R11: the source's ⋯ menu. */
@Composable
fun SourceMenu(source: Source, onDismiss: () -> Unit, onMove: () -> Unit, onExplain: () -> Unit) {
    val nav = nav()
    val session = session()
    val ctx = LocalContext.current
    AtSheet(onDismiss) {
        Text(source.displayTitle, style = At.type.bodyStrong, color = At.colors.text, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(bottom = 8.dp))
        AtSheetOption("Move to topic", onMove, icon = AtIcons.Layers, value = session.store.library.value.topic(source.topicId)?.name ?: "Inbox")
        AtSheetOption("Suggest cards", { onDismiss(); nav.push(Route.Suggest(source.id)) }, icon = AtIcons.Sparkles)
        AtSheetOption("Summarize with AI", { onDismiss(); nav.push(Route.Summarize(source.id)) }, icon = AtIcons.ScrollText)
        AtSheetOption("Explain it back", onExplain, icon = AtIcons.Pencil)
        if (source.status == ReadStatus.Done) AtSheetOption("Mark as not done", { onDismiss(); session.actions.markNotDone(source) }, icon = AtIcons.RotateCcw)
        else AtSheetOption("Mark as done", { onDismiss(); session.actions.markDone(source) }, icon = AtIcons.CircleCheck)
        AtSheetOption("Open original", { onDismiss(); nav.push(Route.Web(source.id)) }, icon = AtIcons.Globe)
        AtSheetOption("Fetch clean copy again", { onDismiss(); session.actions.retry(source.id); nav.snack.show("Fetching a fresh copy") }, icon = AtIcons.RefreshCw)
        AtSheetOption("Open in browser", { onDismiss(); openExternal(ctx, source.url) }, icon = AtIcons.ExternalLink)
        AtSheetOption("Delete", {
            onDismiss()
            val undo = session.actions.delete("sources", source.id)
            nav.pop()
            nav.undoable("Deleted", undo)
        }, icon = AtIcons.Trash2)
    }
}

/** A link tapped in the article: Open in browser · Copy · Save to Atlas. */
@Composable
fun LinkSheet(url: String, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val session = session()
    val nav = nav()
    AtSheet(onDismiss) {
        Text(url, style = At.type.footnote, color = At.colors.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(bottom = 8.dp))
        AtSheetOption("Open in browser", { onDismiss(); openExternal(ctx, url) }, icon = AtIcons.ExternalLink)
        AtSheetOption("Copy", {
            (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("Link", url))
            onDismiss(); nav.snack.show("Copied")
        }, icon = AtIcons.Copy)
        AtSheetOption("Save to Atlas", {
            onDismiss()
            when (val r = session.actions.capture(url)) {
                is CaptureResult.Saved -> nav.snack.show("Saved to Inbox")
                is CaptureResult.Duplicate -> nav.snack.show("Already saved", "Open") { nav.push(Route.Reader(r.source.id)) }
                CaptureResult.NotALink -> Unit
            }
        }, icon = AtIcons.Download)
    }
}

/** The passage, quoted in the reading font. */
@Composable
fun PassageQuote(text: String, maxLines: Int = 6) {
    val s by settings()
    Row(Modifier.fillMaxWidth()) {
        Box(Modifier.width(2.dp).heightIn(min = 20.dp).background(At.colors.lineStrong))
        Text(
            text, maxLines = maxLines, overflow = TextOverflow.Ellipsis,
            style = TextStyle(fontFamily = readerFamily(s.readerFont), fontSize = 15.sp, lineHeight = 22.sp, fontStyle = FontStyle.Italic),
            color = At.colors.textSecondary, modifier = Modifier.padding(start = 12.dp),
        )
    }
}

/** Note from a passage: the quote on top, the Markdown field focused with the keyboard up. */
@Composable
fun NoteSheet(quote: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var body by remember { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { kotlinx.coroutines.delay(250); runCatching { focus.requestFocus() } }
    AtSheet(onDismiss) {
        Column(Modifier.imePadding(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("Note", style = At.type.title3, color = At.colors.text)
            PassageQuote(quote, 4)
            AtTextField(body, { body = it }, placeholder = "What do you make of this?", singleLine = false, modifier = Modifier.focusRequester(focus).heightIn(min = 120.dp))
            AtButton("Save note", { onSave(body) }, Modifier.fillMaxWidth(), enabled = body.isNotBlank())
        }
    }
}

/** R3 Make card: front empty and focused, back prefilled with the passage (first 400 chars when long). */
@Composable
fun MakeCardSheet(quote: String, sourceTitle: String, onDismiss: () -> Unit, onSave: (String, String) -> Unit) {
    val trimmed = quote.length > 1200
    var front by remember { mutableStateOf("") }
    var back by remember { mutableStateOf(if (quote.length > 1200) quote.take(400).trimEnd() + "…" else quote) }
    val focus = remember { FocusRequester() }
    val haptics = rememberAtHaptics()
    LaunchedEffect(Unit) { kotlinx.coroutines.delay(250); runCatching { focus.requestFocus() } }
    AtSheet(onDismiss) {
        Column(Modifier.imePadding(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Make card", style = At.type.title3, color = At.colors.text, modifier = Modifier.weight(1f))
                AtIconButton(AtIcons.ArrowLeftRight, "Swap front and back", { haptics.tick(); val f = front; front = back; back = f })
            }
            AtTextField(front, { front = it }, label = "Front", placeholder = "What should this make you recall?", singleLine = false, modifier = Modifier.focusRequester(focus))
            AtTextField(back, { back = it }, label = "Back", singleLine = false, help = if (trimmed) "The passage was long, so the back starts with its first 400 characters." else null, modifier = Modifier.heightIn(max = 220.dp))
            Text("from $sourceTitle", style = At.type.caption, color = At.colors.textTertiary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            AtButton("Save card", { onSave(front.trim(), back.trim()) }, Modifier.fillMaxWidth(), enabled = front.isNotBlank() && back.isNotBlank())
        }
    }
}

/** Flow 4: one field, right at Done. Skipping is fine and Atlas never asks again for this source. */
@Composable
fun ExplainSheet(onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var text by remember { mutableStateOf("") }
    AtSheet(onDismiss) {
        Column(Modifier.imePadding(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("Done. Explain it back?", style = At.type.title3, color = At.colors.text)
            AtTextField(text, { text = it }, placeholder = "In a few sentences, what was this about?", singleLine = false, modifier = Modifier.heightIn(min = 120.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AtButton("Skip", onDismiss, Modifier.weight(1f), kind = AtButtonKind.Secondary)
                AtButton("Save as note", { onSave(text) }, Modifier.weight(1f), enabled = text.isNotBlank())
            }
        }
    }
}

@Composable
fun SummaryEditSheet(initial: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var text by remember { mutableStateOf(initial) }
    AtSheet(onDismiss) {
        Column(Modifier.imePadding(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("Summary", style = At.type.title3, color = At.colors.text)
            AtTextField(text, { text = it }, singleLine = false, modifier = Modifier.heightIn(min = 160.dp, max = 360.dp))
            AtButton("Save", { onSave(text.trim()) }, Modifier.fillMaxWidth())
        }
    }
}
