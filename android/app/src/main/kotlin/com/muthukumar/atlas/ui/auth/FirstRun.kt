package com.muthukumar.atlas.ui.auth

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.muthukumar.atlas.data.CaptureResult
import com.muthukumar.atlas.design.components.AtButton
import com.muthukumar.atlas.design.components.AtButtonKind
import com.muthukumar.atlas.design.components.AtIconButton
import com.muthukumar.atlas.design.components.AtSegmented
import com.muthukumar.atlas.design.components.AtTextField
import com.muthukumar.atlas.design.components.SurveyMark
import com.muthukumar.atlas.design.components.rememberAtHaptics
import com.muthukumar.atlas.design.icons.AtIcons
import com.muthukumar.atlas.design.theme.At
import com.muthukumar.atlas.model.ReaderFont
import com.muthukumar.atlas.model.ThemeMode
import com.muthukumar.atlas.ui.capture.clipboardText
import com.muthukumar.atlas.ui.common.ReaderFonts
import com.muthukumar.atlas.ui.common.readerFamily
import com.muthukumar.atlas.ui.session
import com.muthukumar.atlas.ui.settings

/** U3–U4: two steps, then you're in. Look (theme + reading font), then your first link. */
@Composable
fun FirstRunScreen() {
    val store = session().store
    var step by remember { mutableStateOf(0) }
    val motion = At.motion
    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
    ) {
        Spacer(Modifier.height(32.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SurveyMark(size = 28.dp)
            Text("atlas", style = At.type.title2, color = At.colors.text)
            Spacer(Modifier.weight(1f))
            Text("${step + 1} of 2", style = At.type.footnote, color = At.colors.textTertiary)
        }
        Spacer(Modifier.height(28.dp))
        AnimatedContent(step, transitionSpec = {
            val dir = if (targetState > initialState) 1 else -1
            (slideInHorizontally(motion.enter()) { it / 6 * dir } + fadeIn(motion.enter())) togetherWith (slideOutHorizontally(motion.exit()) { -it / 6 * dir } + fadeOut(motion.exit()))
        }, label = "firstRun") { s ->
            if (s == 0) LookStep { step = 1 } else FirstLinkStep(onBack = { step = 0 }) { store.saveSettings(store.settings.value.copy(firstRunDone = true)) }
        }
    }
}

@Composable
private fun LookStep(onNext: () -> Unit) {
    val store = session().store
    val s by settings()
    val haptics = rememberAtHaptics()
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Chart what you read.", style = At.type.display, color = At.colors.text)
        Text("Pick how Atlas looks. You can change both later in Settings.", style = At.type.callout, color = At.colors.textSecondary)
        Spacer(Modifier.height(4.dp))
        Text("Theme", style = At.type.caption, color = At.colors.textSecondary)
        val themes = listOf(ThemeMode.Dark, ThemeMode.Light, ThemeMode.System)
        AtSegmented(listOf("Dark", "Light", "System"), themes.indexOf(s.theme), onSelect = { store.saveSettings(s.copy(theme = themes[it])) })
        Spacer(Modifier.height(4.dp))
        Text("Reading font", style = At.type.caption, color = At.colors.textSecondary)
        ReaderFont.entries.forEach { f ->
            val selected = s.readerFont == f
            val border by animateColorAsState(if (selected) At.colors.text else At.colors.line, At.motion.fast(), label = "fontBorder")
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(At.colors.surface).border(if (selected) 1.5.dp else 1.dp, border, RoundedCornerShape(12.dp))
                    .clickable { haptics.toggle(true); store.saveSettings(s.copy(readerFont = f)) }.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(ReaderFonts.label(f), style = At.type.caption, color = At.colors.textSecondary, modifier = Modifier.weight(1f))
                    if (selected) Box(Modifier.size(18.dp)) { com.muthukumar.atlas.design.components.AtIcon(AtIcons.Check, tint = At.colors.text, size = 18.dp) }
                }
                Text(
                    "The effort of remembering is the part that does the work.",
                    style = TextStyle(fontFamily = readerFamily(f), fontSize = if (f == ReaderFont.Newsreader) 18.sp * 1.06f else 18.sp, lineHeight = 26.sp, color = At.colors.text),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        AtButton("Continue", onNext, Modifier.fillMaxWidth())
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun FirstLinkStep(onBack: () -> Unit, onDone: () -> Unit) {
    val actions = session().actions
    val ctx = LocalContext.current
    val haptics = rememberAtHaptics()
    var text by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val save = {
        when (actions.capture(text)) {
            is CaptureResult.NotALink -> { error = "That doesn't look like a link."; haptics.reject() }
            else -> { haptics.saved(); onDone() }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Save your first link.", style = At.type.display, color = At.colors.text)
        Text(
            "From any app, share a page and pick Atlas. It's saved at once, and your laptop fetches a clean copy to read here, offline too. Or paste a link now.",
            style = At.type.callout, color = At.colors.textSecondary,
        )
        AtTextField(
            text, { text = it; error = null }, placeholder = "https://…", keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done,
            onIme = { save() }, error = error,
            trailing = { AtIconButton(AtIcons.ClipboardPaste, "Paste from clipboard", { text = clipboardText(ctx) }) },
        )
        AtButton("Save and start", { save() }, Modifier.fillMaxWidth(), enabled = text.isNotBlank())
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            AtButton("Back", onBack, kind = AtButtonKind.Ghost, small = true)
            AtButton("Skip for now", onDone, kind = AtButtonKind.Ghost, small = true)
        }
    }
}
