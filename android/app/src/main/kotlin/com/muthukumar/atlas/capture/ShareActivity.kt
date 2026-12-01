package com.muthukumar.atlas.capture

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.muthukumar.atlas.MainActivity
import com.muthukumar.atlas.Session
import com.muthukumar.atlas.data.CaptureResult
import com.muthukumar.atlas.design.components.AtButton
import com.muthukumar.atlas.design.components.rememberAtHaptics
import com.muthukumar.atlas.design.theme.At
import com.muthukumar.atlas.graph
import com.muthukumar.atlas.model.ThemeMode
import com.muthukumar.atlas.ui.AtlasTheme
import com.muthukumar.atlas.ui.LocalSession
import com.muthukumar.atlas.ui.capture.SaveStatus
import com.muthukumar.atlas.ui.capture.TopicChips
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

/**
 * C1–C5: sharing a link saves it at once (to Firestore's local cache, offline included), then
 * the sheet updates in place as the clean copy arrives. Untouched, it closes after 4 s and you're
 * back in the app you shared from. There is never an error dialog here (principle 2).
 */
class ShareActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(SystemBarStyle.auto(0, 0), SystemBarStyle.auto(0, 0))
        val subject = intent.getStringExtra(Intent.EXTRA_SUBJECT).orEmpty()
        val text = intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
        val shared = listOf(text, subject).joinToString(" ")
        setContent {
            val session by graph.session.collectAsStateWithLifecycle()
            val s = session
            val theme = s?.store?.settings?.collectAsStateWithLifecycle()?.value?.theme ?: ThemeMode.Dark
            AtlasTheme(theme) {
                if (s == null) SignedOut { finish() } else CompositionLocalProvider(LocalSession provides s) { ShareSheet(s, shared) { finishQuietly() } }
            }
        }
    }

    private fun finishQuietly() {
        finish()
        @Suppress("DEPRECATION") overridePendingTransition(0, 0)
    }

    @Composable
    private fun ShareSheet(s: Session, shared: String, close: () -> Unit) {
        val haptics = rememberAtHaptics()
        var result by remember { mutableStateOf<CaptureResult?>(null) }
        var shown by remember { mutableStateOf(false) }
        var touches by remember { mutableIntStateOf(0) }
        LaunchedEffect(Unit) {
            // The library comes from Firestore's cache; the duplicate check needs it (a moment at most).
            withTimeoutOrNull(1_500) { s.store.library.first { it.loaded } }
            result = s.actions.capture(shared)
            if (result is CaptureResult.Saved) haptics.saved()
            shown = true
        }
        val lib by s.store.library.collectAsStateWithLifecycle()
        val dismiss = { shown = false }
        // Closes 4 s after the last touch (or after the state last changed).
        val state = (result as? CaptureResult.Saved)?.let { lib.source(it.source.id)?.contentState }
        LaunchedEffect(touches, state, shown) {
            if (!shown) { delay(260); if (result != null) close(); return@LaunchedEffect }
            delay(4_000); shown = false
        }
        Box(
            Modifier.fillMaxSize().clickable(remember { MutableInteractionSource() }, null) { dismiss() },
            contentAlignment = Alignment.BottomCenter,
        ) {
            AnimatedVisibility(
                shown,
                enter = slideInVertically(spring(dampingRatio = 1f, stiffness = 380f)) { it } + fadeIn(),
                exit = slideOutVertically(At.motion.exit()) { it } + fadeOut(At.motion.exit()),
            ) {
                Column(
                    Modifier.padding(12.dp).navigationBarsPadding().fillMaxWidth()
                        .shadow(16.dp, RoundedCornerShape(24.dp)).clip(RoundedCornerShape(24.dp)).background(At.colors.raised)
                        .pointerInput(Unit) { awaitPointerEventScope { while (true) { awaitPointerEvent(); touches++ } } }
                        .clickable(remember { MutableInteractionSource() }, null) {}
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    when (val r = result) {
                        is CaptureResult.Saved -> {
                            val src = lib.source(r.source.id) ?: r.source
                            SaveStatus(
                                src,
                                onRead = { openInApp(src.id); close() },
                                onDone = dismiss,
                                onRetry = { s.actions.retry(src.id) },
                            )
                            TopicChips(lib, src.topicId) { s.actions.setTopic(src.id, it) }
                        }
                        is CaptureResult.Duplicate -> {
                            val where = lib.topic(r.source.topicId)?.name ?: "Inbox"
                            Text("Already saved in $where", style = At.type.title3, color = At.colors.text)
                            Text(r.source.displayTitle, style = At.type.callout, color = At.colors.textSecondary, maxLines = 2)
                            AtButton("Open", { openInApp(r.source.id); close() }, Modifier.fillMaxWidth())
                        }
                        CaptureResult.NotALink -> {
                            Text("Nothing to save", style = At.type.title3, color = At.colors.text)
                            Text("Atlas saves links. This share didn't include one.", style = At.type.callout, color = At.colors.textSecondary)
                        }
                        null -> Unit
                    }
                }
            }
        }
    }

    private fun openInApp(sourceId: String) {
        startActivity(Intent(this, MainActivity::class.java).putExtra(MainActivity.EXTRA_SOURCE, sourceId).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP))
    }

    @Composable
    private fun SignedOut(close: () -> Unit) {
        Box(Modifier.fillMaxSize().clickable { close() }, contentAlignment = Alignment.BottomCenter) {
            Column(
                Modifier.padding(12.dp).navigationBarsPadding().fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(At.colors.raised).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Sign in to Atlas first", style = At.type.title3, color = At.colors.text)
                Text("Then share the link again.", style = At.type.callout, color = At.colors.textSecondary)
                AtButton("Open Atlas", { startActivity(Intent(this@ShareActivity, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); close() }, Modifier.fillMaxWidth())
            }
        }
    }
}
