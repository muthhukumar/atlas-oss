package com.muthukumar.atlas.ui.reader

import androidx.compose.runtime.DisposableEffect
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Spacer
import androidx.compose.animation.core.spring
import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.ui.unit.IntSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.drawToBitmap
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.webkit.ScriptHandler
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import com.muthukumar.atlas.design.components.AtDivider
import com.muthukumar.atlas.design.components.AtIconButton
import com.muthukumar.atlas.design.components.AtSheet
import com.muthukumar.atlas.design.components.AtSheetOption
import com.muthukumar.atlas.design.components.StatusChip
import com.muthukumar.atlas.design.components.Uncharted
import com.muthukumar.atlas.design.components.rememberAtHaptics
import com.muthukumar.atlas.design.icons.AtIcons
import com.muthukumar.atlas.design.theme.At
import com.muthukumar.atlas.design.theme.AtMode
import com.muthukumar.atlas.design.theme.LocalAtMode
import com.muthukumar.atlas.model.ContentState
import com.muthukumar.atlas.model.Links
import com.muthukumar.atlas.ui.Route
import com.muthukumar.atlas.ui.library
import com.muthukumar.atlas.ui.nav
import com.muthukumar.atlas.ui.session
import kotlinx.coroutines.launch
import java.io.ByteArrayInputStream

/** Ad and tracker blocking (Peter Lowe's list, bundled), ported from Kiln. */
object AdBlock {
    @Volatile private var hosts: Set<String>? = null
    fun load(context: Context): Set<String> = hosts ?: synchronized(this) {
        hosts ?: context.assets.open("adblock/hosts.txt").bufferedReader().useLines { lines ->
            lines.map { it.trim().lowercase() }.filter { it.isNotEmpty() && !it.startsWith("#") }.toHashSet()
        }.also { hosts = it }
    }
    fun blocks(list: Set<String>, host: String?): Boolean {
        var h = host?.lowercase() ?: return false
        while (true) {
            if (h in list) return true
            val dot = h.indexOf('.')
            if (dot < 0 || dot == h.lastIndexOf('.')) return false
            h = h.substring(dot + 1)
        }
    }
}

/** Dark pages via Dark Reader (MIT, bundled), ported from Kiln: it recolours the site's own CSS in Atlas's ink. */
object WebDark {
    @Volatile private var lib: String? = null
    fun load(context: Context): String = lib ?: synchronized(this) {
        lib ?: context.assets.open("darkreader/darkreader.js").bufferedReader().use { it.readText() }
            .let { "if(!window.DarkReader){(function(define,module,exports){$it})();}" }.also { lib = it }
    }
    // Dark Reader downloads a site's stylesheets to recolour them. Most sites serve CSS from a CDN
    // without CORS headers, so the page's own fetch is refused and the site stays white. Its
    // requests are marked instead, and [fetch] makes them natively, where CORS doesn't apply.
    private const val MARK = "__atlas_dr"
    fun on(paper: Int, ink: Int) = "if(window.DarkReader){DarkReader.setFetchMethod(function(u,o){" +
        "return window.fetch(/^https?:/.test(u)?u+(u.indexOf('?')<0?'?':'&')+'$MARK=1':u,o)});" +
        "DarkReader.enable({darkSchemeBackgroundColor:'${hex(paper)}',darkSchemeTextColor:'${hex(ink)}',contrast:95,sepia:0});}"
    private fun hex(argb: Int) = "#%06X".format(argb and 0xFFFFFF)
    const val OFF = "if(window.DarkReader){DarkReader.disable();}"

    /** Answers one of Dark Reader's marked requests (on WebView's IO thread), or null if it isn't one. */
    fun fetch(request: WebResourceRequest): WebResourceResponse? {
        val url = request.url.toString()
        if ("$MARK=1" !in url) return null
        val real = url.replace("&$MARK=1", "").replace("?$MARK=1&", "?").replace("?$MARK=1", "")
        return runCatching {
            val c = (java.net.URL(real).openConnection() as java.net.HttpURLConnection).apply {
                connectTimeout = 10_000; readTimeout = 15_000
                request.requestHeaders["User-Agent"]?.let { setRequestProperty("User-Agent", it) }
            }
            val type = c.contentType.orEmpty()
            val mime = type.substringBefore(';').trim().ifEmpty { "text/css" }
            val charset = Regex("charset=([^;]+)").find(type)?.groupValues?.get(1)?.trim() ?: "utf-8"
            WebResourceResponse(mime, charset, c.responseCode, c.responseMessage?.ifBlank { null } ?: "OK",
                mapOf("Access-Control-Allow-Origin" to "*"), if (c.responseCode < 400) c.inputStream else c.errorStream ?: ByteArrayInputStream(ByteArray(0)))
        }.getOrElse { WebResourceResponse("text/plain", "utf-8", 502, "Bad Gateway", mapOf("Access-Control-Allow-Origin" to "*"), ByteArrayInputStream(ByteArray(0))) }
    }
    val all = setOf("*")
}

fun isOnline(ctx: Context): Boolean {
    val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    return cm.getNetworkCapabilities(cm.activeNetwork)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
}

/**
 * R8, R9, R13: the original page, for pending and failed sources and "Open original". It follows
 * the app theme; the sun/moon flips this site between dark and light and is remembered per domain.
 * Highlighting is off here, and Atlas says so plainly.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebScreen(sourceId: String) {
    val nav = nav()
    val session = session()
    val lib by library()
    val source = lib.source(sourceId) ?: return
    val ctx = LocalContext.current
    val haptics = rememberAtHaptics()
    val scope = rememberCoroutineScope()
    val appDark = LocalAtMode.current == AtMode.Night
    val domain = remember(source.url) { Links.site(source.url) }
    var dark by remember { mutableStateOf(appDark) }
    var themeKnown by remember { mutableStateOf(false) }
    LaunchedEffect(domain) { session.store.siteTheme(domain)?.let { dark = it }; themeKnown = true }
    val online = remember { isOnline(ctx) }
    val local by session.content.index.collectAsStateWithLifecycle(emptyList())
    val hasCopy = local.any { it.sourceId == sourceId }

    // "Clean copy ready · Switch": never switches by itself, so you don't lose your place.
    var offered by remember { mutableStateOf(false) }
    LaunchedEffect(hasCopy) {
        if (hasCopy && !offered && source.contentState == ContentState.Ready) {
            offered = true
            nav.snack.show("Clean copy ready", "Switch") { nav.replace(Route.Reader(sourceId)) }
        }
    }

    if (!online && !hasCopy) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            AtIconButton(AtIcons.ChevronLeft, "Back", { nav.pop() }, Modifier.padding(4.dp))
            Uncharted("This page isn't on your phone yet", "Atlas will fetch a clean copy when you're online and your laptop is reachable.")
        }
        return
    }

    val c = At.colors
    val paper = c.canvas.toArgb()
    val ink = c.text.toArgb()
    val atStart = remember { WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT) }
    var web by remember { mutableStateOf<WebView?>(null) }
    var onScript by remember { mutableStateOf<ScriptHandler?>(null) }
    var applied by remember { mutableStateOf<Boolean?>(null) }
    var progress by remember { mutableIntStateOf(0) }
    var canGoBack by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    var snapshot by remember { mutableStateOf<Bitmap?>(null) }
    val snapAlpha = remember { Animatable(0f) }
    val darkOn = WebDark.on(if (appDark) paper else 0xFF0A0A0A.toInt(), if (appDark) ink else 0xFFEDEDED.toInt())
    val isDark by rememberUpdatedState(dark)

    LaunchedEffect(dark, web, themeKnown) {
        val w = web ?: return@LaunchedEffect
        if (!themeKnown || applied == dark) return@LaunchedEffect
        val first = applied == null
        applied = dark
        w.setBackgroundColor(if (dark) 0xFF0A0A0A.toInt() else android.graphics.Color.WHITE)
        if (atStart) {
            onScript?.remove()
            onScript = if (dark) WebViewCompat.addDocumentStartJavaScript(w, darkOn, WebDark.all) else null
        }
        w.evaluateJavascript(WebDark.load(w.context) + if (dark) darkOn else WebDark.OFF, null)
        if (first) w.loadUrl(source.url)
    }
    BackHandler(enabled = canGoBack) { web?.goBack() }

    // Reading the page: the top bar, the status line and the system bars hide on scroll down and
    // come back on scroll up, at the top, or on a tap of the menu.
    var chrome by remember { mutableStateOf(true) }
    val scrollBars = remember { ScrollBars() }
    val view = androidx.compose.ui.platform.LocalView.current
    val window = remember(view) { (view.context as? android.app.Activity)?.window }
    LaunchedEffect(chrome, window) { window?.let { Immersive.set(it, view, chrome) } }
    DisposableEffect(window) { onDispose { window?.let { Immersive.set(it, view, true) } } }
    val barsIn = androidx.compose.animation.expandVertically(spring(dampingRatio = 1f, stiffness = 500f, visibilityThreshold = IntSize.VisibilityThreshold)) + fadeIn(tween(160))
    val barsOut = androidx.compose.animation.shrinkVertically(spring(dampingRatio = 1f, stiffness = 500f, visibilityThreshold = IntSize.VisibilityThreshold)) + fadeOut(tween(120))

    Column(Modifier.fillMaxSize().background(c.canvas)) {
        // The status bar's height stays reserved (as in the Reader), so hiding the bars never jumps the page.
        Spacer(Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBarsIgnoringVisibility))
        // back · address · theme · ⋯ (three actions; Open in browser lives in the menu).
        AnimatedVisibility(chrome, enter = barsIn, exit = barsOut, label = "webTop") {
        Row(Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            AtIconButton(AtIcons.ChevronLeft, "Back", { nav.pop() })
            Column(Modifier.weight(1f).padding(horizontal = 4.dp)) {
                Text(source.displayTitle, style = At.type.footnote, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(domain, style = At.type.caption, color = c.textTertiary, maxLines = 1)
            }
            AtIconButton(if (dark) AtIcons.Sun else AtIcons.Moon, if (dark) "Show this site light" else "Show this site dark", {
                haptics.tick()
                // Cross-fade over 200 ms using a snapshot, so you never see a white flash.
                web?.let { w -> runCatching { snapshot = w.drawToBitmap() } }
                scope.launch { snapAlpha.snapTo(1f) }
                dark = !dark
                session.store.setSiteTheme(domain, dark)
                scope.launch { kotlinx.coroutines.delay(120); snapAlpha.animateTo(0f, tween(200)); snapshot = null }
            })
            AtIconButton(AtIcons.Ellipsis, "More", { menu = true })
        }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            AndroidView(
                factory = { context ->
                    val list = if (session.store.settings.value.blockAds) AdBlock.load(context) else emptySet()
                    WebView(context).apply {
                        setBackgroundColor(if (dark) 0xFF0A0A0A.toInt() else android.graphics.Color.WHITE)
                        if (atStart) WebViewCompat.addDocumentStartJavaScript(this, WebDark.load(context), WebDark.all)
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.loadWithOverviewMode = true
                        settings.useWideViewPort = true
                        settings.builtInZoomControls = true
                        settings.displayZoomControls = false
                        webViewClient = object : WebViewClient() {
                            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
                                WebDark.fetch(request)?.let { return it }
                                if (request.isForMainFrame || !AdBlock.blocks(list, request.url.host)) return null
                                return WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))
                            }
                            override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) { progress = 5 }
                            override fun onPageCommitVisible(view: WebView, url: String?) {
                                if (!atStart && isDark) view.evaluateJavascript(WebDark.load(view.context) + darkOn, null)
                            }
                            override fun doUpdateVisitedHistory(view: WebView, url: String?, isReload: Boolean) { canGoBack = view.canGoBack() }
                        }
                        webChromeClient = object : android.webkit.WebChromeClient() {
                            override fun onProgressChanged(view: WebView, newProgress: Int) { progress = newProgress }
                        }
                        setOnScrollChangeListener { _, _, y, _, oldY ->
                            scrollBars.on((y - oldY).toDouble(), y.toDouble())?.let { chrome = it }
                        }
                        web = this
                    }
                },
                modifier = Modifier.fillMaxSize(),
                onRelease = { it.destroy() },
            )
            snapshot?.let { bmp ->
                Image(bmp.asImageBitmap(), null, Modifier.fillMaxSize().graphicsLayer { alpha = snapAlpha.value }, contentScale = ContentScale.FillBounds)
            }
            val barAlpha by androidx.compose.animation.core.animateFloatAsState(if (progress in 1..99) 1f else 0f, tween(200), label = "load")
            run {
                Box(Modifier.graphicsLayer { alpha = barAlpha }.fillMaxWidth(progress / 100f).height(2.dp).background(c.text.copy(alpha = 0.6f)))
            }
        }
        AnimatedVisibility(chrome, enter = barsIn, exit = barsOut, label = "webBottom") {
        Column {
        AtDivider()
        // The one bottom line that explains the state. Never danger colour.
        Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatusChip(
                when {
                    hasCopy -> "The original page. Highlights live in the clean copy."
                    source.contentState == ContentState.Failed -> source.contentNote.ifBlank { "Original only. Highlights work once a clean copy is fetched." }
                    else -> "Waiting for laptop. Highlights work once a clean copy is fetched."
                },
            )
        }
        }
        }
    }

    if (menu) AtSheet({ menu = false }) {
        if (hasCopy) AtSheetOption("Switch to clean copy", { menu = false; nav.replace(Route.Reader(sourceId)) }, icon = AtIcons.BookOpen)
        AtSheetOption("Open in browser", { menu = false; openExternal(ctx, source.url) }, icon = AtIcons.ExternalLink)
        AtSheetOption("Copy link", {
            (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("Link", source.url))
            menu = false; nav.snack.show("Copied")
        }, icon = AtIcons.Copy)
        if (!hasCopy) AtSheetOption("Try again", { menu = false; session.actions.retry(sourceId); nav.snack.show("Trying again") }, icon = AtIcons.RefreshCw)
    }
}
