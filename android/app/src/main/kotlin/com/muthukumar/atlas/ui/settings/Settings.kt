package com.muthukumar.atlas.ui.settings

import android.content.Context
import android.net.ConnectivityManager
import android.net.LinkProperties
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.muthukumar.atlas.data.ExtractClient
import com.muthukumar.atlas.design.components.AtButton
import com.muthukumar.atlas.design.components.AtButtonKind
import com.muthukumar.atlas.design.components.AtDivider
import com.muthukumar.atlas.design.components.AtHeader
import com.muthukumar.atlas.design.components.AtListRow
import com.muthukumar.atlas.design.components.AtSectionHeader
import com.muthukumar.atlas.design.components.AtSegmented
import com.muthukumar.atlas.design.components.AtSheet
import com.muthukumar.atlas.design.components.AtSwitch
import com.muthukumar.atlas.design.components.AtTextField
import com.muthukumar.atlas.design.components.ChartedMeter
import com.muthukumar.atlas.design.components.ContourLoader
import com.muthukumar.atlas.design.components.StatusChip
import com.muthukumar.atlas.design.components.Uncharted
import com.muthukumar.atlas.design.components.rememberAtHaptics
import com.muthukumar.atlas.design.icons.AtIcons
import com.muthukumar.atlas.design.theme.At
import com.muthukumar.atlas.graph
import com.muthukumar.atlas.model.ContentState
import com.muthukumar.atlas.model.ThemeMode
import com.muthukumar.atlas.ui.Route
import com.muthukumar.atlas.ui.common.ReaderFonts
import com.muthukumar.atlas.ui.common.hidesBarOnScroll
import com.muthukumar.atlas.ui.common.plural
import com.muthukumar.atlas.ui.library
import com.muthukumar.atlas.ui.nav
import com.muthukumar.atlas.ui.reader.AaSheet
import com.muthukumar.atlas.ui.reader.ReaderTokens
import com.muthukumar.atlas.ui.review.NewPerDayStepper
import com.muthukumar.atlas.ui.session
import com.muthukumar.atlas.ui.settings as settingsState
import com.muthukumar.atlas.work.Work
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.net.Inet4Address
import kotlin.math.max

/** X1: short on purpose. */
@Composable
fun SettingsScreen(padding: PaddingValues) {
    val ctx = LocalContext.current
    val graph = ctx.graph
    val session = session()
    val nav = nav()
    val lib by library()
    val s by settingsState()
    val auth by graph.auth.state.collectAsStateWithLifecycle()
    val local by session.content.index.collectAsStateWithLifecycle(emptyList())
    var server by remember { mutableStateOf(false) }
    var aa by remember { mutableStateOf(false) }
    var reach by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(s.serverUrl) { reach = if (s.serverUrl.isBlank()) false else session.client.health(s.serverUrl) }
    val c = At.colors
    val live = lib.liveSources
    val onPhone = live.count { src -> local.any { it.sourceId == src.id } }
    val trash = lib.sources.count { it.deletedAt != null } + lib.notes.count { it.deletedAt != null } + lib.cards.count { it.deletedAt != null } + lib.topics.count { it.deletedAt != null }

    LazyColumn(Modifier.fillMaxSize().background(c.canvas).hidesBarOnScroll(), contentPadding = PaddingValues(bottom = padding.calculateBottomPadding() + 24.dp)) {
        item { AtHeader("Settings", Modifier.statusBarsPadding(), large = false, onBack = { nav.pop() }) }
        item {
            AtSectionHeader("Account")
            val email = (auth as? com.muthukumar.atlas.data.AuthState.SignedIn)?.account?.email.orEmpty()
            AtListRow(email, value = "Signed in", chevron = false)
        }
        item {
            AtSectionHeader("Appearance", Modifier.padding(top = 12.dp))
            Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("App theme", style = At.type.body, color = c.text)
                AtSegmented(listOf("System", "Dark", "Light"), when (s.theme) { ThemeMode.System -> 0; ThemeMode.Dark -> 1; ThemeMode.Light -> 2 }, onSelect = {
                    session.store.saveSettings(s.copy(theme = listOf(ThemeMode.System, ThemeMode.Dark, ThemeMode.Light)[it]))
                })
            }
            AtListRow("Reading defaults", value = "${ReaderFonts.label(s.readerFont)} · ${ReaderTokens.sizeOf(s.readerSize)} · ${s.readerTheme.name}", modifier = Modifier.clickable { aa = true })
        }
        item {
            AtSectionHeader("Capture", Modifier.padding(top = 12.dp))
            AtListRow("Laptop server", icon = AtIcons.Laptop, value = when { s.serverUrl.isBlank() -> "Not set up"; reach == true -> "Reachable"; reach == false -> "Away"; else -> "…" }, modifier = Modifier.clickable { server = true })
            AtListRow("Offline library", icon = AtIcons.HardDrive, value = "$onPhone on this phone", modifier = Modifier.clickable { nav.push(Route.OfflineLibrary) })
            AtListRow("Block ads in original pages", icon = AtIcons.Shield, chevron = false, trailing = {
                AtSwitch(s.blockAds, { session.store.saveSettings(s.copy(blockAds = it)) })
            })
        }
        item {
            AtSectionHeader("Review", Modifier.padding(top = 12.dp))
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("New cards per day", style = At.type.body, color = c.text, modifier = Modifier.weight(1f))
                NewPerDayStepper(s.newPerDay) { session.store.saveSettings(s.copy(newPerDay = it)) }
            }
        }
        item {
            AtSectionHeader("Your data", Modifier.padding(top = 12.dp))
            AtListRow("Import Anki deck", value = "Later", chevron = false)
            AtListRow("Trash", icon = AtIcons.Trash2, value = if (trash == 0) "Empty" else plural(trash, "item"), modifier = Modifier.clickable { nav.push(Route.Trash) })
            AtDivider(Modifier.padding(vertical = 8.dp))
            AtListRow("Sign out", icon = AtIcons.LogOut, chevron = false, modifier = Modifier.clickable { graph.auth.signOut() })
        }
    }
    if (server) ServerSheet { server = false }
    if (aa) AaSheet { aa = false }
}

/** The phone's own subnet, so the address field starts close to right: http://192.168.1.…:8096. */
private fun subnetGuess(ctx: Context): String {
    val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    val lp: LinkProperties = cm.getLinkProperties(cm.activeNetwork) ?: return "http://192.168.1.20:${ExtractClient.DEFAULT_PORT}"
    val ip = lp.linkAddresses.map { it.address }.firstOrNull { it is Inet4Address && !it.isLoopbackAddress }?.hostAddress
        ?: return "http://192.168.1.20:${ExtractClient.DEFAULT_PORT}"
    return "http://${ip.substringBeforeLast('.')}.20:${ExtractClient.DEFAULT_PORT}"
}

/** X2: the laptop server. "Away" is a neutral word: the laptop may simply be closed. */
@Composable
fun ServerSheet(onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val session = session()
    val lib by library()
    val s by settingsState()
    val haptics = rememberAtHaptics()
    val scope = rememberCoroutineScope()
    var url by remember { mutableStateOf(s.serverUrl) }
    var checking by remember { mutableStateOf(false) }
    var reach by remember { mutableStateOf<Boolean?>(null) }
    val waiting = lib.liveSources.count { it.contentState == ContentState.Pending }
    val hint = remember { subnetGuess(ctx) }
    val c = At.colors

    fun normalized() = url.trim().let { u -> if (u.isEmpty() || u.startsWith("http")) u else "http://$u" }.trimEnd('/').let { u ->
        if (u.isNotEmpty() && Regex(":\\d+$").find(u.substringAfter("://")) == null) "$u:${ExtractClient.DEFAULT_PORT}" else u
    }
    fun check() {
        val u = normalized()
        if (u.isEmpty()) return
        checking = true
        scope.launch {
            val ok = session.client.health(u)
            checking = false; reach = ok
            if (ok) {
                haptics.complete()
                com.muthukumar.atlas.work.ServerFinder.reached(ctx)
                if (u != s.serverUrl) session.store.saveSettings(s.copy(serverUrl = u))
                Work.sweep(ctx)
            } else haptics.reject()
        }
    }
    var finding by remember { mutableStateOf(false) }
    fun find() {
        finding = true; checking = true
        scope.launch {
            val found = com.muthukumar.atlas.work.ServerFinder.ensure(ctx, session)
            finding = false; checking = false
            reach = found != null
            if (found != null) { url = found; haptics.complete(); Work.sweep(ctx) } else haptics.reject()
        }
    }
    // Opening the sheet checks the saved address, or looks on Wi-Fi when there isn't one.
    LaunchedEffect(Unit) { if (s.serverUrl.isNotBlank()) check() else find() }

    AtSheet(onDismiss) {
        Column(Modifier.imePadding(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Laptop server", style = At.type.title3, color = c.text, modifier = Modifier.weight(1f))
                AnimatedContent(checking to reach, transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) }, label = "reach") { (ch, r) ->
                    when {
                        ch -> ContourLoader(width = 40.dp, delayMs = 0)
                        r == true -> StatusChip("Reachable")
                        r == false -> StatusChip("Still away", hollow = true)
                        else -> StatusChip("Not checked", hollow = true)
                    }
                }
            }
            val last = remember(reach) { com.muthukumar.atlas.work.ServerFinder.lastReached(ctx) }
            val away = reach == false && last > 0
            if (waiting > 0 || away) Text(
                listOfNotNull(
                    if (away) "Last reached ${android.text.format.DateUtils.getRelativeTimeSpanString(last, System.currentTimeMillis(), android.text.format.DateUtils.MINUTE_IN_MILLIS)}" else null,
                    if (waiting > 0) "${plural(waiting, "source")} waiting" else null,
                ).joinToString(" · "),
                style = At.type.footnote, color = c.textSecondary,
            )
            AtTextField(
                url, { url = it; reach = null }, label = "Address", placeholder = hint,
                keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done, onIme = { check() },
                help = "Atlas finds your laptop on the same Wi-Fi by itself. Type an address only if it can't.",
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (url.isBlank()) AtButton(if (finding) "Looking…" else "Find on Wi-Fi", { find() }, Modifier.weight(1f), kind = AtButtonKind.Secondary, enabled = !checking)
                else AtButton("Check now", { check() }, Modifier.weight(1f), kind = AtButtonKind.Secondary, enabled = !checking)
                AtButton("Done", {
                    val u = normalized()
                    if (u != s.serverUrl) { session.store.saveSettings(s.copy(serverUrl = u)); if (u.isNotEmpty()) Work.sweep(ctx) }
                    onDismiss()
                }, Modifier.weight(1f))
            }
            Text(
                "Atlas tries again when you open the app, when your network comes back, and every 15 minutes while something is waiting. Links always save, whether or not the laptop is reachable.",
                style = At.type.caption, color = c.textTertiary,
            )
        }
    }
}

// ---------------------------------------------------------------------------- trash

private data class TrashItem(val collection: String, val id: String, val title: String, val kind: String, val deletedAt: Long)

/** X3: tap an item to restore it. Empty Trash is the one place Atlas asks for confirmation. */
@Composable
fun TrashScreen() {
    val session = session()
    val nav = nav()
    val lib by library()
    val haptics = rememberAtHaptics()
    val scope = rememberCoroutineScope()
    var confirm by remember { mutableStateOf(false) }
    val c = At.colors
    val now = remember { System.currentTimeMillis() }
    val items = remember(lib) {
        (lib.sources.filter { it.deletedAt != null }.map { TrashItem("sources", it.id, it.displayTitle, "Source", it.deletedAt!!) } +
            lib.notes.filter { it.deletedAt != null }.map { TrashItem("notes", it.id, it.title.ifBlank { it.body.lineSequence().firstOrNull { l -> l.isNotBlank() }.orEmpty().take(80).ifBlank { "Untitled note" } }, "Note", it.deletedAt!!) } +
            lib.cards.filter { it.deletedAt != null }.map { TrashItem("cards", it.id, it.front, "Card", it.deletedAt!!) } +
            lib.topics.filter { it.deletedAt != null }.map { TrashItem("topics", it.id, it.name, "Topic", it.deletedAt!!) })
            .sortedByDescending { it.deletedAt }
    }
    Column(Modifier.fillMaxSize().background(c.canvas)) {
        AtHeader("Trash", Modifier.statusBarsPadding(), large = false, subtitle = "Kept for 30 days", onBack = { nav.pop() })
        if (items.isEmpty()) { Uncharted("Trash is empty", "Deleted sources, notes and cards stay here for 30 days."); return@Column }
        LazyColumn(Modifier.weight(1f)) {
            items(items, key = { it.collection + it.id }) { t ->
                val ago = max(0, ((now - t.deletedAt) / 86_400_000L).toInt())
                Row(
                    Modifier.fillMaxWidth().animateItem().clickable {
                        haptics.complete(); session.actions.restore(t.collection, t.id); nav.snack.show("Restored")
                    }.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(t.title, style = At.type.body, color = c.text, maxLines = 2)
                        Text("${if (t.kind == "Source") "" else "${t.kind} · "}Deleted ${if (ago == 0) "today" else "${plural(ago, "day")} ago"}", style = At.type.caption, color = c.textTertiary)
                    }
                    Text("${max(0, 30 - ago)} days left", style = At.type.caption, color = c.textTertiary)
                }
                AtDivider(inset = 16.dp)
            }
        }
        AtButton("Empty Trash", { confirm = true }, Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp), kind = AtButtonKind.Secondary)
    }
    if (confirm) AtSheet({ confirm = false }) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("Empty Trash?", style = At.type.title3, color = c.text)
            Text("${plural(items.size, "item")} will be erased for good, along with saved copies. This can't be undone.", style = At.type.body, color = c.textSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AtButton("Cancel", { confirm = false }, Modifier.weight(1f), kind = AtButtonKind.Secondary)
                AtButton("Empty Trash", {
                    confirm = false
                    items.forEach { t ->
                        session.store.erase(t.collection, t.id)
                        if (t.collection == "sources") { session.store.deleteContent(t.id); scope.launch { session.content.remove(t.id) } }
                    }
                    haptics.complete()
                    nav.snack.show("Trash emptied")
                }, Modifier.weight(1f), kind = AtButtonKind.Destructive)
            }
        }
    }
}

// ---------------------------------------------------------------------------- offline library

private fun dirSize(f: File): Long = if (!f.exists()) 0 else f.walkTopDown().filter { it.isFile }.sumOf { it.length() }
private fun mb(bytes: Long) = if (bytes < 1_000_000) "${max(1, (bytes / 1000).toInt())} KB" else "${bytes / 1_000_000} MB"

/** O1/O2: one number answers "can I read everything offline?". Only what isn't on the phone gets a row. */
@Composable
fun OfflineLibraryScreen() {
    val ctx = LocalContext.current
    val session = session()
    val nav = nav()
    val lib by library()
    val local by session.content.index.collectAsStateWithLifecycle(emptyList())
    var server by remember { mutableStateOf(false) }
    var text by remember { mutableLongStateOf(0L) }
    var images by remember { mutableLongStateOf(0L) }
    var free by remember { mutableLongStateOf(Long.MAX_VALUE) }
    LaunchedEffect(local.size) {
        withContext(Dispatchers.IO) {
            text = ctx.getDatabasePath("atlas.db").length() + File(ctx.getDatabasePath("atlas.db").path + "-wal").length()
            images = dirSize(File(ctx.filesDir, "content"))
            free = session.content.freeBytes()
        }
    }
    val c = At.colors
    val ids = local.map { it.sourceId }.toSet()
    val live = lib.liveSources
    val onPhone = live.count { it.id in ids }
    val missing = live.filter { it.id !in ids }
    val downloading = missing.count { it.contentState == ContentState.Ready || it.contentState == ContentState.Extracting }
    val waiting = missing.count { it.contentState == ContentState.Pending }
    val failed = missing.filter { it.contentState == ContentState.Failed }

    LazyColumn(Modifier.fillMaxSize().background(c.canvas), contentPadding = PaddingValues(bottom = 32.dp)) {
        item { AtHeader("Offline library", Modifier.statusBarsPadding(), large = false, onBack = { nav.pop() }) }
        item {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (missing.isEmpty()) {
                    Text(if (live.isEmpty()) "Nothing saved yet." else "All ${live.size} sources are on this phone.", style = At.type.title2, color = c.text)
                    Text("Readable without a network or your laptop", style = At.type.callout, color = c.textSecondary)
                } else {
                    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("$onPhone", style = At.type.display.copy(fontFeatureSettings = "tnum"), color = c.text)
                        Text("of ${live.size} sources on this phone", style = At.type.body, color = c.textSecondary, modifier = Modifier.padding(bottom = 10.dp))
                    }
                    ChartedMeter(if (live.isEmpty()) 0f else onPhone / live.size.toFloat(), width = 200.dp)
                    if (downloading > 0) Text("Saving the rest in the background", style = At.type.footnote, color = c.textSecondary)
                }
            }
        }
        if (missing.isNotEmpty()) {
            item { AtSectionHeader("Not on this phone yet", Modifier.padding(top = 8.dp)) }
            if (downloading > 0) item { AtListRow("Downloading", value = "$downloading", chevron = false) }
            if (waiting > 0) item { AtListRow("Waiting for laptop", value = "$waiting", modifier = Modifier.clickable { server = true }) }
            if (failed.isNotEmpty()) {
                item { AtListRow("Original only", value = "${failed.size}", chevron = false) }
                items(failed, key = { it.id }) { f ->
                    Row(Modifier.fillMaxWidth().padding(start = 32.dp, end = 16.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(f.displayTitle, style = At.type.footnote, color = c.textSecondary, maxLines = 1, modifier = Modifier.weight(1f))
                        AtButton("Try again", { session.actions.retry(f.id); nav.snack.show("Trying again") }, kind = AtButtonKind.Ghost, small = true)
                    }
                }
            }
        }
        item {
            AtSectionHeader("Storage", Modifier.padding(top = 16.dp))
            AtListRow("Text", value = mb(text), chevron = false)
            AtListRow("Images", value = mb(images), chevron = false)
            Text(
                if (free < 500_000_000L) "Images paused: your phone is almost full. Text is still saving."
                else "Images for older sources download on Wi-Fi. Text downloads on any network. Atlas never removes a saved copy to make room.",
                style = At.type.caption, color = c.textTertiary, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
    }
    if (server) ServerSheet { server = false }
}
