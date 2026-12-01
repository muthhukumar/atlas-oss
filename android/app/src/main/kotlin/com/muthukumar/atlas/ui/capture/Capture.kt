package com.muthukumar.atlas.ui.capture

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.muthukumar.atlas.data.CaptureResult
import com.muthukumar.atlas.data.Library
import com.muthukumar.atlas.design.components.AtButton
import com.muthukumar.atlas.design.components.AtButtonKind
import com.muthukumar.atlas.design.components.AtChip
import com.muthukumar.atlas.design.components.AtIconButton
import com.muthukumar.atlas.design.components.AtSheet
import com.muthukumar.atlas.design.components.AtSheetOption
import com.muthukumar.atlas.design.components.AtTextField
import com.muthukumar.atlas.design.components.ContourLoader
import com.muthukumar.atlas.design.components.StatusChip
import com.muthukumar.atlas.design.components.rememberAtHaptics
import com.muthukumar.atlas.design.icons.AtIcons
import com.muthukumar.atlas.design.theme.At
import com.muthukumar.atlas.model.ContentState
import com.muthukumar.atlas.model.Source
import com.muthukumar.atlas.ui.Route
import com.muthukumar.atlas.ui.library
import com.muthukumar.atlas.ui.nav
import com.muthukumar.atlas.ui.session

/** Reads text from the clipboard, only when the user taps Paste (flow 2's rule applies here too). */
fun clipboardText(ctx: Context): String =
    (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).primaryClip?.takeIf { it.itemCount > 0 }
        ?.getItemAt(0)?.coerceToText(ctx)?.toString().orEmpty()

/** C6–C7: the paste sheet from the + button. One tap saves; the topic is optional. */
@Composable
fun PasteLinkSheet(prefill: String, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val actions = session().actions
    val haptics = rememberAtHaptics()
    var text by remember { mutableStateOf(prefill) }
    var error by remember { mutableStateOf<String?>(null) }
    var saved by remember { mutableStateOf<CaptureResult?>(null) }
    var topicId by remember { mutableStateOf<String?>(null) }
    val motion = At.motion
    val lib by library()
    AtSheet(onDismiss) {
        AnimatedContent(saved, transitionSpec = { fadeIn(motion.enter()) togetherWith fadeOut(motion.exit()) }, label = "paste") { r ->
            if (r == null) Column(Modifier.imePadding(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("Paste link", style = At.type.title3, color = At.colors.text)
                AtTextField(
                    text, { text = it; error = null }, placeholder = "https://…", keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done,
                    error = error,
                    onIme = { save(actions, text, topicId, haptics) { res -> if (res is CaptureResult.NotALink) error = NOT_A_LINK else saved = res } },
                    trailing = {
                        AtIconButton(AtIcons.ClipboardPaste, "Paste from clipboard", { text = clipboardText(ctx); error = null })
                    },
                )
                TopicChips(lib, topicId) { topicId = it }
                AtButton("Save", {
                    save(actions, text, topicId, haptics) { res -> if (res is CaptureResult.NotALink) { error = NOT_A_LINK; haptics.reject() } else saved = res }
                }, Modifier.fillMaxWidth(), enabled = text.isNotBlank())
            } else SavedState(r, onDismiss)
        }
    }
}

private const val NOT_A_LINK = "That doesn't look like a link. Copy the page's address and try again."

private fun save(actions: com.muthukumar.atlas.data.Actions, text: String, topicId: String?, haptics: com.muthukumar.atlas.design.components.AtHaptics, done: (CaptureResult) -> Unit) {
    val r = actions.capture(text, topicId)
    if (r is CaptureResult.Saved) haptics.saved()
    done(r)
}

/** Inbox plus your three most recent topics; one tap files the source. */
@Composable
fun TopicChips(lib: Library, selected: String?, onPick: (String?) -> Unit) {
    val haptics = rememberAtHaptics()
    val recent = lib.liveTopics.sortedByDescending { maxOf(it.usedAt, it.createdAt) }.take(3)
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AtChip("Inbox", selected = selected == null, icon = AtIcons.Inbox, onClick = { haptics.tick(); onPick(null) })
        recent.forEach { t -> AtChip(t.name, selected = selected == t.id, onClick = { haptics.tick(); onPick(t.id) }) }
    }
}

/** After saving: the live state of the source (extracted, pending, failed) or the duplicate. */
@Composable
private fun SavedState(r: CaptureResult, onDismiss: () -> Unit) {
    val nav = nav()
    val lib by library()
    when (r) {
        is CaptureResult.Duplicate -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val where = lib.topic(r.source.topicId)?.name ?: "Inbox"
            Text("Already saved in $where", style = At.type.title3, color = At.colors.text)
            Text(r.source.displayTitle, style = At.type.callout, color = At.colors.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            AtButton("Open", { onDismiss(); nav.push(Route.Reader(r.source.id)) }, Modifier.fillMaxWidth())
        }
        is CaptureResult.Saved -> {
            val s = lib.source(r.source.id) ?: r.source
            SaveStatus(s, onRead = { onDismiss(); nav.push(Route.Reader(s.id)) }, onDone = onDismiss)
        }
        CaptureResult.NotALink -> Unit
    }
}

/** The state block shared by the paste sheet and the share sheet. */
@Composable
fun SaveStatus(s: Source, onRead: () -> Unit, onDone: () -> Unit, onRetry: (() -> Unit)? = null) {
    val c = At.colors
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Saved", style = At.type.title3, color = c.text)
            if (s.contentState == ContentState.Extracting || (s.contentState == ContentState.Pending && s.contentNote.isEmpty() && s.title.isBlank())) {
                ContourLoader(width = 28.dp)
            }
        }
        Text(s.displayTitle, style = At.type.bodyStrong, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
        AnimatedContent(s.contentState, label = "state") { st ->
            Text(
                when (st) {
                    ContentState.Ready -> listOfNotNull(s.site.ifBlank { null }, if (s.minutes > 0) "${s.minutes} min" else null, "on this phone for offline reading").joinToString(" · ")
                    ContentState.Failed -> "Couldn't get a clean copy of this page. Read the original, or try again."
                    else -> "Saved. Atlas will fetch a clean copy when your laptop is reachable. You can read the original now."
                },
                style = At.type.callout, color = c.textSecondary,
            )
        }
        if (s.contentState == ContentState.Pending) StatusChip("Waiting for laptop")
        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            when (s.contentState) {
                ContentState.Failed -> {
                    AtButton("Read original", onRead, Modifier.weight(1f), kind = AtButtonKind.Secondary)
                    if (onRetry != null) AtButton("Try again", onRetry, Modifier.weight(1f))
                }
                ContentState.Ready -> {
                    AtButton("Done", onDone, Modifier.weight(1f), kind = AtButtonKind.Secondary)
                    AtButton("Read now", onRead, Modifier.weight(1f))
                }
                else -> {
                    AtButton("Read original", onRead, Modifier.weight(1f), kind = AtButtonKind.Secondary)
                    AtButton("Done", onDone, Modifier.weight(1f))
                }
            }
        }
    }
}

/** Long-press on +: Paste link · New note · New card. */
@Composable
fun CaptureMenuSheet(onDismiss: () -> Unit, onPaste: () -> Unit, onNote: () -> Unit, onCard: () -> Unit) {
    AtSheet(onDismiss) {
        AtSheetOption("Paste link", onPaste, icon = AtIcons.Link)
        AtSheetOption("New note", onNote, icon = AtIcons.StickyNote)
        AtSheetOption("New card", onCard, icon = AtIcons.Card)
    }
}

/** Waits for a capture result to settle so callers can react (used by tests of the flow). */
@Composable
fun AutoClose(key: Any?, ms: Long, onClose: () -> Unit) {
    LaunchedEffect(key) { kotlinx.coroutines.delay(ms); onClose() }
}
