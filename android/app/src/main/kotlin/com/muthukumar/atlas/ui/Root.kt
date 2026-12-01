package com.muthukumar.atlas.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.ui.NavDisplay
import com.muthukumar.atlas.Graph
import com.muthukumar.atlas.data.AuthState
import com.muthukumar.atlas.design.components.AtNavItem
import com.muthukumar.atlas.design.components.AtSnack
import com.muthukumar.atlas.design.components.AtSnackbarHost
import com.muthukumar.atlas.design.components.AtSnackbarState
import com.muthukumar.atlas.design.components.AtTabBar
import com.muthukumar.atlas.design.icons.AtIcons
import com.muthukumar.atlas.design.theme.At
import com.muthukumar.atlas.design.theme.AtMode
import com.muthukumar.atlas.design.theme.AtTheme
import com.muthukumar.atlas.model.Days
import com.muthukumar.atlas.model.ReviewQueue
import com.muthukumar.atlas.model.ThemeMode
import com.muthukumar.atlas.ui.auth.FirstRunScreen
import com.muthukumar.atlas.ui.auth.SignInScreen
import com.muthukumar.atlas.ui.capture.CaptureMenuSheet
import com.muthukumar.atlas.ui.capture.PasteLinkSheet
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Picks the app theme from settings (Dark by default, the Geist palette, no accent). */
@Composable
fun AtlasTheme(theme: ThemeMode, content: @Composable () -> Unit) {
    val systemDark = isSystemInDarkTheme()
    val mode = when (theme) { ThemeMode.Dark -> AtMode.Night; ThemeMode.Light -> AtMode.Daylight; ThemeMode.System -> if (systemDark) AtMode.Night else AtMode.Daylight }
    val view = LocalView.current
    SideEffect {
        (view.context as? android.app.Activity)?.window?.let { w ->
            WindowCompat.getInsetsController(w, view).apply {
                isAppearanceLightStatusBars = mode == AtMode.Daylight
                isAppearanceLightNavigationBars = mode == AtMode.Daylight
            }
        }
    }
    AtTheme(mode = mode, content = content)
}

/** Root: the auth gate, first run, then the shell. */
@Composable
fun AtlasRoot(graph: Graph, openSource: String?, onOpened: () -> Unit) {
    val auth by graph.auth.state.collectAsStateWithLifecycle()
    val session by graph.session.collectAsStateWithLifecycle()
    val s = session
    val settingsFlow = s?.store?.settings
    val settings = settingsFlow?.collectAsStateWithLifecycle()?.value
    val settingsLoaded = s?.store?.settingsLoaded?.collectAsStateWithLifecycle()?.value ?: false
    val lib = s?.store?.library?.collectAsStateWithLifecycle()?.value

    AtlasTheme(settings?.theme ?: ThemeMode.Dark) {
        Box(Modifier.fillMaxSize().background(At.colors.canvas)) {
            // First run only for a new, empty account; an account that already has data skips it.
            val needsFirstRun = s != null && settingsLoaded && lib?.loaded == true && settings?.firstRunDone == false &&
                lib.sources.isEmpty() && lib.topics.isEmpty() && lib.cards.isEmpty()
            LaunchedEffect(needsFirstRun, settingsLoaded, lib?.loaded) {
                if (s != null && settingsLoaded && lib?.loaded == true && settings?.firstRunDone == false && !needsFirstRun) {
                    s.store.saveSettings(settings.copy(firstRunDone = true))
                }
            }
            val phase = when {
                auth is AuthState.Loading -> 0
                auth is AuthState.SignedOut -> 1
                s == null || !settingsLoaded || lib?.loaded != true -> 0
                needsFirstRun -> 3
                else -> 2
            }
            AnimatedContent(phase, transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(150)) }, label = "gate") { p ->
                when (p) {
                    0 -> Box(Modifier.fillMaxSize())
                    1 -> SignInScreen(graph)
                    3 -> CompositionLocalProvider(LocalSession provides s!!) { FirstRunScreen() }
                    else -> CompositionLocalProvider(LocalSession provides s!!) { Shell(openSource, onOpened) }
                }
            }
        }
    }
}

/**
 * Serialises stack changes so a pop landing mid-push (or the reverse) waits for the running
 * transition, the same fix Northstar uses.
 */
private class NavGate(private val scope: CoroutineScope) {
    private var busyUntil = 0L
    private var pending = 0
    fun run(change: () -> Unit) {
        val now = android.os.SystemClock.uptimeMillis()
        val start = maxOf(now, busyUntil)
        busyUntil = start + NAV_MS + 30
        if (start == now && pending == 0) { change(); return }
        pending++
        scope.launch { delay(start - now); pending--; change() }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Shell(openSource: String?, onOpened: () -> Unit) {
    val session = session()
    var tab by remember { mutableStateOf(Tab.Today) }
    val stacks = remember { Tab.entries.associateWith { mutableStateListOf(it.root()) } }
    val scope = rememberCoroutineScope()
    val gate = remember { NavGate(scope) }
    val snack = remember { AtSnackbarState() }
    val undoPill = remember { AtSnackbarState() }
    var barHidden by remember { mutableStateOf(false) }
    var pasteOpen by remember { mutableStateOf(false) }
    var pastePrefill by remember { mutableStateOf("") }
    var menuOpen by remember { mutableStateOf(false) }

    // The undo window runs here, so it keeps counting while the bar is hidden.
    LaunchedEffect(undoPill.current?.id) {
        val u = undoPill.current ?: return@LaunchedEffect
        delay(u.durationMs); undoPill.dismiss(u.id)
    }

    val nav = remember {
        object : AppNav {
            override fun push(route: Route) { val st = stacks.getValue(tab); gate.run { st.add(route); barHidden = false } }
            override fun pop() { val st = stacks.getValue(tab); gate.run { if (st.size > 1) st.removeAt(st.lastIndex) } }
            override fun replace(route: Route) { val st = stacks.getValue(tab); gate.run { st[st.lastIndex] = route } }
            override fun pasteLink() { pastePrefill = ""; pasteOpen = true }
            override val snack = snack
            override fun undoable(message: String, undo: () -> Unit) { undoPill.show(AtSnack(message, "Undo", durationMs = 6000, onAction = undo)) }
            override fun setBarHidden(hidden: Boolean) { barHidden = hidden }
        }
    }

    // "Read now" from the share sheet: open the source on top of Today.
    LaunchedEffect(openSource) {
        val id = openSource ?: return@LaunchedEffect
        tab = Tab.Today
        stacks.getValue(Tab.Today).let { while (it.size > 1) it.removeAt(it.lastIndex); it.add(Route.Reader(id)) }
        onOpened()
    }
    val current = stacks.getValue(tab)
    BackHandler(enabled = current.size == 1 && tab != Tab.Today) { tab = Tab.Today }
    LaunchedEffect(tab, current.size) { barHidden = false }

    val lib by library()
    val settings by settings()
    // Review's due count on the bar: today's queue size, refreshed each minute.
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { delay(60_000); now = System.currentTimeMillis() } }
    val stats by session.store.stats.collectAsStateWithLifecycle()
    val due = remember(lib.cards, now, settings.newPerDay, stats) {
        val start = Days.startOfToday(now)
        val newToday = stats[Days.key(now)]?.introduced ?: 0
        ReviewQueue.dueCount(lib.liveCards, now, settings.newPerDay - newToday, start)
    }

    val goTab: (Tab) -> Unit = { t ->
        // Re-tapping the current tab pops to its root.
        if (t == tab) stacks.getValue(t).let { while (it.size > 1) it.removeAt(it.lastIndex) }
        tab = t
    }

    CompositionLocalProvider(LocalAppNav provides nav) {
        Box(Modifier.fillMaxSize().background(At.colors.canvas)) {
            val motion = At.motion
            AnimatedContent(
                tab,
                transitionSpec = { motion.fadeThroughIn() + scaleIn(tween(210, 90, com.muthukumar.atlas.design.tokens.AtMotion.enter), 0.985f) togetherWith motion.fadeThroughOut() },
                label = "tab",
            ) { t -> TabStack(stacks.getValue(t), gate) }

            val typing = WindowInsets.isImeVisible
            val showBar = !current.last().hidesBar() && !typing && !barHidden && !pasteOpen && !menuOpen
            val lift by androidx.compose.animation.core.animateDpAsState(if (showBar) 80.dp else 8.dp, At.motion.gentle(), label = "lift")
            Column(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().imePadding().padding(bottom = lift), horizontalAlignment = Alignment.CenterHorizontally) {
                AtSnackbarHost(snack)
            }
            AnimatedVisibility(
                showBar,
                modifier = Modifier.align(Alignment.BottomCenter),
                enter = slideInVertically(if (At.motion.reduced) tween(0) else spring(dampingRatio = 1f, stiffness = 380f, visibilityThreshold = IntOffset.VisibilityThreshold)) { it } + fadeIn(tween(160, 40)),
                exit = slideOutVertically(if (At.motion.reduced) tween(0) else spring(dampingRatio = 1f, stiffness = 380f, visibilityThreshold = IntOffset.VisibilityThreshold)) { it } + fadeOut(tween(120)),
                label = "bar",
            ) {
                AtTabBar(
                    items = listOf(
                        AtNavItem("Today", "Today", null, mark = true),
                        AtNavItem("Topics", "Topics", AtIcons.Layers),
                        AtNavItem("Inbox", "Inbox", AtIcons.Inbox),
                        AtNavItem("Review", "Review", AtIcons.BookCheck, badge = due),
                    ),
                    selected = tab.name,
                    onSelect = { goTab(Tab.valueOf(it)) },
                    onCapture = { nav.pasteLink() },
                    onCaptureLong = { menuOpen = true },
                    undo = undoPill,
                    modifier = Modifier.navigationBarsPadding().padding(bottom = 10.dp),
                )
            }
            // With the bar hidden (Reader, editors, sessions), the undo pill floats on its own.
            if (!showBar) com.muthukumar.atlas.design.components.AtFloatingUndo(
                undoPill, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 24.dp),
            )
        }
        if (pasteOpen) PasteLinkSheet(pastePrefill, onDismiss = { pasteOpen = false })
        if (menuOpen) CaptureMenuSheet(
            onDismiss = { menuOpen = false },
            onPaste = { menuOpen = false; nav.pasteLink() },
            onNote = { menuOpen = false; nav.push(Route.NoteEdit()) },
            onCard = { menuOpen = false; nav.push(Route.CardEdit()) },
        )
    }
}

@Composable
private fun TabStack(stack: SnapshotStateList<Route>, gate: NavGate) {
    // Room for the hovering tab bar plus the gesture bar.
    val padding = PaddingValues(bottom = 96.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding())
    NavDisplay(
        backStack = stack,
        onBack = { gate.run { if (stack.size > 1) stack.removeAt(stack.lastIndex) } },
        transitionSpec = { push() },
        popTransitionSpec = { pop() },
        predictivePopTransitionSpec = { pop() },
        entryProvider = { route ->
            val rises = route is Route.NoteEdit || route is Route.CardEdit || route is Route.Session
            val meta = if (rises) NavDisplay.transitionSpec { rise() } + NavDisplay.popTransitionSpec { sink() } + NavDisplay.predictivePopTransitionSpec { sink() } else emptyMap()
            NavEntry(route, metadata = meta) {
                Box(Modifier.fillMaxSize().background(At.colors.canvas)) { RouteContent(route, if (route.hidesBar()) PaddingValues() else padding) }
            }
        },
    )
}

// Push/pop: both screens slide the full width together, fully opaque, on a fixed eased curve.
private const val NAV_MS = 320
private val navEase = CubicBezierEasing(0.2f, 0f, 0f, 1f)
private fun <T> navTween() = tween<T>(NAV_MS, easing = navEase)

private fun push() = ContentTransform(slideInHorizontally(navTween()) { it }, slideOutHorizontally(navTween()) { -it }, targetContentZIndex = 1f)
private fun pop() = ContentTransform(slideInHorizontally(navTween()) { -it }, slideOutHorizontally(navTween()) { it }, targetContentZIndex = -1f)
// Editors and the review session rise like a sheet, as real opaque screens.
private fun rise() = ContentTransform(slideInVertically(tween(320, easing = navEase)) { it }, fadeOut(tween(320), targetAlpha = 0.999f), targetContentZIndex = 1f)
private fun sink() = ContentTransform(androidx.compose.animation.EnterTransition.None, slideOutVertically(tween(280, easing = navEase)) { it }, targetContentZIndex = -1f)
