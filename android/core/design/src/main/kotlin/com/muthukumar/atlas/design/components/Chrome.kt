package com.muthukumar.atlas.design.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.muthukumar.atlas.design.icons.AtIcons
import com.muthukumar.atlas.design.theme.At
import com.muthukumar.atlas.design.tokens.AtRadius
import com.muthukumar.atlas.design.tokens.AtSize
import com.muthukumar.atlas.design.tokens.AtSpace
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay

// ---------------------------------------------------------------- nav bar

data class AtNavItem(val key: String, val label: String, val icon: ImageVector?, val northStar: Boolean = false, val badge: Int = 0, val mark: Boolean = false)

/** Bottom bar: four destinations plus the capture button inside the bar (right). */
@Composable
fun AtNavBar(items: List<AtNavItem>, selected: String, onSelect: (String) -> Unit, onCapture: () -> Unit, modifier: Modifier = Modifier) {
    val c = At.colors
    val haptics = rememberAtHaptics()
    Column(modifier.fillMaxWidth().background(c.canvas)) {
        AtDivider()
        Row(
            Modifier.fillMaxWidth().navigationBarsPadding().height(72.dp).padding(horizontal = AtSpace.space2),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEach { item ->
                val active = item.key == selected
                val fg by animateColorAsState(if (active) c.text else c.textTertiary, At.motion.fast(), label = "navFg")
                val iconColor by animateColorAsState(if (active) c.accentInk else c.textTertiary, At.motion.fast(), label = "navIcon")
                val lift by animateFloatAsState(if (active) 1f else 0f, At.motion.bouncy(), label = "navLift")
                Column(
                    Modifier.weight(1f).heightIn(min = 56.dp).clip(RoundedCornerShape(AtRadius.radiusMd))
                        .selectable(active, role = Role.Tab) { if (!active) haptics.tick(); onSelect(item.key) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(Modifier.graphicsLayer { translationY = -1.dp.toPx() * lift; val s = 1f + 0.06f * lift; scaleX = s; scaleY = s }) {
                        if (item.northStar) NorthStarGlyph(color = iconColor, size = 24.dp)
                        else if (item.icon != null) AtIcon(item.icon, tint = iconColor, size = 24.dp)
                        if (item.badge > 0) {
                            Box(Modifier.align(Alignment.TopEnd).padding(start = 18.dp).size(8.dp).clip(RoundedCornerShape(4.dp)).background(c.accent))
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(item.label, style = At.type.caption.copy(fontWeight = FontWeight.Medium), color = fg, maxLines = 1)
                }
            }
            AtFab(onCapture, Modifier.padding(start = AtSpace.space2, end = AtSpace.space1))
        }
    }
}

@Composable
fun AtFab(onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector = AtIcons.Plus, contentDescription: String = "Quick add") {
    val c = At.colors
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(AtRadius.radiusLg)
    Box(
        modifier
            .pressScale(interaction, 0.9f)
            .size(AtSize.fabSize)
            .clip(shape)
            .background(c.accent)
            .focusRing(interaction, shape)
            .clickable(interaction, androidx.compose.material3.ripple(color = c.onAccent), role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) { AtIcon(icon, tint = c.onAccent, size = 24.dp) }
}

// ---------------------------------------------------------------- header

/**
 * Screen header. Compact ([large] = false): one 52dp bar with back, title and actions. Large: an optional
 * back row, then the large title with the actions on the same line, top-aligned to the title's first line
 * (no separate empty bar above the title), an optional leading element (the Today ring) and a subtitle.
 */
@Composable
fun AtHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    large: Boolean = true,
    onBack: (() -> Unit)? = null,
    leading: (@Composable () -> Unit)? = null,
    titleLeading: (@Composable () -> Unit)? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
) {
    val c = At.colors
    Column(modifier.fillMaxWidth().statusBarsPadding()) {
        if (!large) {
            Row(Modifier.fillMaxWidth().height(52.dp).padding(start = 4.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (onBack != null) AtIconButton(AtIcons.ChevronLeft, "Back", onBack)
                Text(title, style = At.type.title3, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(start = 6.dp))
                actions?.invoke(this)
            }
            return@Column
        }
        if (onBack != null) {
            Row(Modifier.fillMaxWidth().height(44.dp).padding(start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                AtIconButton(AtIcons.ChevronLeft, "Back", onBack)
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(start = AtSpace.space4, end = 6.dp, top = if (onBack == null) 10.dp else 0.dp, bottom = 14.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(AtSpace.space3)) {
                leading?.invoke()
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        titleLeading?.let { Box(Modifier.padding(end = AtSpace.space2)) { it() } }
                        Text(title, style = At.type.display, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    if (subtitle != null) Text(subtitle, style = At.type.footnote, color = c.textSecondary)
                }
            }
            // The 48dp buttons centre on the title's first 40sp line.
            if (actions != null) Row(Modifier.padding(start = 4.dp).offset(y = (-4).dp), verticalAlignment = Alignment.CenterVertically, content = actions)
        }
    }
}

@Composable
fun AtIconButton(icon: ImageVector, contentDescription: String, onClick: () -> Unit, modifier: Modifier = Modifier, tint: androidx.compose.ui.graphics.Color = At.colors.textSecondary, enabled: Boolean = true) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier.pressScale(interaction, 0.88f).size(AtSize.touchMin).clip(RoundedCornerShape(AtRadius.radiusMd))
            .clickable(interaction, androidx.compose.material3.ripple(bounded = false, radius = 20.dp), enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) { AtIcon(icon, tint = if (enabled) tint else At.colors.textDisabled) }
}

// ---------------------------------------------------------------- snackbar

data class AtSnack(val message: String, val action: String? = null, val durationMs: Long = 5000, val onAction: (() -> Unit)? = null, val id: Long = System.nanoTime())

/** Queue of snackbars. One shows at a time; a new one replaces the current (undo stays meaningful). */
@Stable
class AtSnackbarState {
    var current by mutableStateOf<AtSnack?>(null)
        private set
    private val wake = Channel<Unit>(Channel.CONFLATED)
    fun show(snack: AtSnack) { current = snack; wake.trySend(Unit) }
    fun show(message: String, action: String? = null, onAction: (() -> Unit)? = null) = show(AtSnack(message, action, onAction = onAction))
    fun dismiss(id: Long? = null) { if (id == null || current?.id == id) current = null }
}

@Composable
fun AtSnackbarHost(state: AtSnackbarState, modifier: Modifier = Modifier) {
    val snack = state.current
    val motion = At.motion
    LaunchedEffect(snack?.id) {
        if (snack != null) { delay(snack.durationMs); state.dismiss(snack.id) }
    }
    AnimatedContent(
        snack,
        modifier = modifier.fillMaxWidth().padding(horizontal = AtSpace.space3, vertical = AtSpace.space2),
        transitionSpec = {
            (slideInVertically(motion.gentle()) { it / 2 } + fadeIn(tween(150))) togetherWith (slideOutVertically(tween(150)) { it / 3 } + fadeOut(tween(150)))
        },
        contentKey = { it?.id },
        label = "snack",
    ) { s ->
        if (s != null) SnackCard(s) { state.dismiss(s.id) } else Spacer(Modifier.height(0.dp))
    }
}

@Composable
private fun SnackCard(s: AtSnack, onDone: () -> Unit) {
    val c = At.colors
    val timer = remember(s.id) { Animatable(1f) }
    LaunchedEffect(s.id) { timer.animateTo(0f, tween(s.durationMs.toInt(), easing = LinearEasing)) }
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(AtRadius.radiusMd)).background(c.overlay)
            .border(1.dp, c.line, RoundedCornerShape(AtRadius.radiusMd))
            .padding(start = AtSpace.space4, end = AtSpace.space2),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AtSpace.space3),
    ) {
        Text(s.message, style = At.type.callout, color = c.text, modifier = Modifier.weight(1f).padding(vertical = 12.dp), maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (s.action != null) {
            val line = c.textTertiary
            Canvas(Modifier.size(20.dp)) {
                drawArc(line, -90f, 360f * timer.value, false, Offset(1.dp.toPx(), 1.dp.toPx()), Size(size.width - 2.dp.toPx(), size.height - 2.dp.toPx()), style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
            }
            Text(
                s.action, style = At.type.callout.copy(fontWeight = FontWeight.SemiBold), color = c.accentInk,
                modifier = Modifier.clip(RoundedCornerShape(AtRadius.radiusSm)).clickable(role = Role.Button) { s.onAction?.invoke(); onDone() }
                    .padding(horizontal = AtSpace.space3, vertical = 10.dp),
            )
        }
    }
}

// ---------------------------------------------------------------- sheet

/** Bottom sheet on the raised surface with the grab handle. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AtSheet(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    state: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = At.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        modifier = modifier,
        shape = RoundedCornerShape(topStart = AtRadius.radiusXl, topEnd = AtRadius.radiusXl),
        containerColor = c.raised,
        contentColor = c.text,
        scrimColor = c.scrim,
        dragHandle = { Box(Modifier.padding(top = AtSpace.space2, bottom = AtSpace.space4).size(36.dp, 4.dp).clip(RoundedCornerShape(2.dp)).background(c.lineStrong)) },
        contentWindowInsets = { WindowInsets(0) },
    ) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(start = AtSpace.space5, end = AtSpace.space5, bottom = AtSpace.space5), content = content)
    }
}

/** One option row inside a sheet (icon, label, trailing value). */
@Composable
fun AtSheetOption(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null, value: String? = null, tint: androidx.compose.ui.graphics.Color = At.colors.textSecondary, leading: (@Composable () -> Unit)? = null, selected: Boolean = false) {
    val c = At.colors
    Row(
        modifier.fillMaxWidth().heightIn(min = 52.dp).clip(RoundedCornerShape(AtRadius.radiusSm))
            .background(if (selected) c.surface else androidx.compose.ui.graphics.Color.Transparent)
            .clickable(onClick = onClick).padding(horizontal = AtSpace.space2),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AtSpace.space3),
    ) {
        leading?.invoke() ?: icon?.let { AtIcon(it, tint = tint) }
        Text(label, style = At.type.body, color = c.text, modifier = Modifier.weight(1f))
        if (value != null) Text(value, style = At.type.footnote, color = c.textTertiary)
        if (selected) AtIcon(AtIcons.Check, tint = c.accent, size = 18.dp)
    }
}

/** Content swap for screen-level state changes (loading → content → empty, List ↔ Board): a fade-through. */
@Composable
fun <T> AtCrossfade(target: T, modifier: Modifier = Modifier, content: @Composable (T) -> Unit) {
    val motion = At.motion
    AnimatedContent(target, modifier, transitionSpec = { motion.fadeThroughIn() togetherWith motion.fadeThroughOut() }, label = "xfade") { content(it) }
}

