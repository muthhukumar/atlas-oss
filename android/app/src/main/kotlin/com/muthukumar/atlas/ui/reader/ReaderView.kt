package com.muthukumar.atlas.ui.reader

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.view.ActionMode
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.webkit.WebViewAssetLoader
import org.json.JSONObject
import java.io.File

/**
 * The Reader's WebView. Atlas's own menu replaces the system text toolbar (reader spec §6), so
 * the platform action mode is started with an empty menu: the selection handles stay, the
 * toolbar never shows.
 */
@SuppressLint("SetJavaScriptEnabled", "ViewConstructor")
class ReaderWebView(context: Context) : WebView(context) {
    var events: ((String, JSONObject) -> Unit)? = null

    private val loader = WebViewAssetLoader.Builder()
        .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(context))
        .addPathHandler("/content/", WebViewAssetLoader.InternalStoragePathHandler(context, File(context.filesDir, "content")))
        .build()

    init {
        setBackgroundColor(Color.TRANSPARENT)
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = false
        settings.allowFileAccess = false
        settings.allowContentAccess = false
        settings.textZoom = 100
        isVerticalScrollBarEnabled = false
        overScrollMode = View.OVER_SCROLL_NEVER
        webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? = loader.shouldInterceptRequest(request.url)
            // Links never navigate the Reader; the page reports them and the app shows a small sheet.
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest) = true
        }
        addJavascriptInterface(Bridge(), "AtlasBridge")
    }

    private inner class Bridge {
        private fun post(name: String, json: String) {
            val o = runCatching { JSONObject(json) }.getOrElse { JSONObject() }
            this@ReaderWebView.post { events?.invoke(name, o) }
        }
        @JavascriptInterface fun onReady(j: String) = post("ready", j)
        @JavascriptInterface fun onSelection(j: String) = post("selection", j)
        @JavascriptInterface fun onSelectionCleared(j: String) = post("selectionCleared", j)
        @JavascriptInterface fun onHighlightTap(j: String) = post("highlightTap", j)
        @JavascriptInterface fun onGlyph(j: String) = post("glyph", j)
        @JavascriptInterface fun onLink(j: String) = post("link", j)
        @JavascriptInterface fun onAction(j: String) = post("action", j)
        @JavascriptInterface fun onTapMiddle(j: String) = post("tapMiddle", j)
        @JavascriptInterface fun onScroll(j: String) = post("scroll", j)
        @JavascriptInterface fun onPosition(j: String) = post("position", j)
        @JavascriptInterface fun onLanded(j: String) = post("landed", j)
        @JavascriptInterface fun onHighlightsPlaced(j: String) = post("placed", "{\"list\":$j}")
    }

    fun js(code: String) = evaluateJavascript(code, null)

    override fun startActionMode(callback: ActionMode.Callback?, type: Int): ActionMode? = super.startActionMode(Silent(callback), type)
    override fun startActionMode(callback: ActionMode.Callback?): ActionMode? = super.startActionMode(Silent(callback))

    /** Keeps the selection mode (and its handles) but with nothing in the toolbar. */
    private class Silent(private val inner: ActionMode.Callback?) : ActionMode.Callback2() {
        override fun onCreateActionMode(mode: ActionMode, menu: Menu): Boolean { inner?.onCreateActionMode(mode, menu); menu.clear(); return true }
        override fun onPrepareActionMode(mode: ActionMode, menu: Menu): Boolean { inner?.onPrepareActionMode(mode, menu); menu.clear(); return true }
        override fun onActionItemClicked(mode: ActionMode, item: MenuItem) = false
        override fun onDestroyActionMode(mode: ActionMode) { inner?.onDestroyActionMode(mode) }
    }
}
