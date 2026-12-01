package com.muthukumar.atlas.design.theme

import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.ripple
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.muthukumar.atlas.design.R
import com.muthukumar.atlas.design.tokens.DaylightColors
import com.muthukumar.atlas.design.tokens.NightColors
import com.muthukumar.atlas.design.tokens.AtlasColors
import com.muthukumar.atlas.design.tokens.AtlasType
import com.muthukumar.atlas.design.tokens.AtMotion
import com.muthukumar.atlas.design.tokens.AtSize
import com.muthukumar.atlas.design.tokens.atlasType

/** Geist and Geist Mono ship as variable fonts; each weight is an instance of the same file. */
@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
private fun variableFamily(res: Int) = FontFamily(
    listOf(400, 500, 600, 700).map { w ->
        Font(res, FontWeight(w), variationSettings = FontVariation.Settings(FontVariation.weight(w)))
    },
)

object AtFonts {
    val Sans = variableFamily(R.font.geist_variable)
    val Mono = variableFamily(R.font.geist_mono_variable)
}

enum class AtMode { Night, Daylight }

/** Colour family; each has a dark (Night) and light (Daylight) variant. */
enum class AtPalette { Northstar, Geist }

fun colorsFor(palette: AtPalette, mode: AtMode): AtlasColors = when (palette) {
    AtPalette.Northstar -> if (mode == AtMode.Night) NightColors else DaylightColors
    AtPalette.Geist -> if (mode == AtMode.Night) com.muthukumar.atlas.design.tokens.GeistDarkColors else com.muthukumar.atlas.design.tokens.GeistLightColors
}

val LocalAtPalette = staticCompositionLocalOf { AtPalette.Geist }

/** Row height and paddings for the Comfortable / Compact density setting. */
@Immutable
data class AtDensity(val compact: Boolean) {
    val rowHeight: Dp get() = if (compact) AtSize.touchMin else AtSize.rowComfortable
    /** Space above the first title line / below the last metadata line. */
    val rowTop: Dp get() = if (compact) 13.dp else 17.dp
    val rowBottom: Dp get() = if (compact) 11.dp else 15.dp
}

/** Motion: springs and durations from the tokens, collapsing to fades when reduce motion is on. */
@Immutable
class AtMotionScheme(val reduced: Boolean) {
    fun <T> snappy(): FiniteAnimationSpec<T> = if (reduced) tween(0) else spring(AtMotion.snappyDamping, AtMotion.snappyStiffness)
    fun <T> bouncy(): FiniteAnimationSpec<T> = if (reduced) tween(0) else spring(AtMotion.bouncyDamping, AtMotion.bouncyStiffness)
    fun <T> gentle(): FiniteAnimationSpec<T> = if (reduced) tween(AtMotion.fastMs) else spring(AtMotion.gentleDamping, AtMotion.gentleStiffness)
    fun <T> drag(): FiniteAnimationSpec<T> = spring(AtMotion.dragDamping, AtMotion.dragStiffness)
    fun <T> fast(): FiniteAnimationSpec<T> = tween(if (reduced) 0 else AtMotion.fastMs, easing = AtMotion.standard)
    fun <T> base(): FiniteAnimationSpec<T> = tween(if (reduced) 0 else AtMotion.baseMs, easing = AtMotion.standard)
    fun <T> enter(): FiniteAnimationSpec<T> = tween(if (reduced) AtMotion.fastMs else AtMotion.baseMs, easing = AtMotion.enter)
    fun <T> exit(): FiniteAnimationSpec<T> = tween(if (reduced) AtMotion.instantMs else AtMotion.fastMs, easing = AtMotion.exit)
    /**
     * Fade-through for swapping whole content (tabs, layouts, loading → list): the old content leaves first,
     * then the new arrives, so two half-transparent layouts never sit on top of each other.
     */
    fun fadeThroughIn(): androidx.compose.animation.EnterTransition =
        androidx.compose.animation.fadeIn(tween(if (reduced) 0 else 210, delayMillis = if (reduced) 0 else 90, easing = AtMotion.enter))
    fun fadeThroughOut(): androidx.compose.animation.ExitTransition =
        androidx.compose.animation.fadeOut(tween(if (reduced) 0 else 90, easing = AtMotion.exit))
    /** Used for colour cross-fades (theme switch, selection tint). */
    fun <T> color(): FiniteAnimationSpec<T> = tween(if (reduced) 0 else AtMotion.slowMs, easing = AtMotion.standard)
}

val LocalAtColors = staticCompositionLocalOf { NightColors }
val LocalAtType = staticCompositionLocalOf { atlasType(FontFamily.Default, FontFamily.Monospace) }
val LocalAtMode = staticCompositionLocalOf { AtMode.Night }
val LocalAtDensity = staticCompositionLocalOf { AtDensity(compact = false) }
val LocalAtMotion = staticCompositionLocalOf { AtMotionScheme(reduced = false) }

object At {
    val colors: AtlasColors @Composable @ReadOnlyComposable get() = LocalAtColors.current
    val type: AtlasType @Composable @ReadOnlyComposable get() = LocalAtType.current
    val mode: AtMode @Composable @ReadOnlyComposable get() = LocalAtMode.current
    val density: AtDensity @Composable @ReadOnlyComposable get() = LocalAtDensity.current
    val motion: AtMotionScheme @Composable @ReadOnlyComposable get() = LocalAtMotion.current
}

@Composable
fun systemReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember {
        runCatching { Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
            .getOrDefault(false)
    }
}

/**
 * The Northstar theme. Night (true black) is the default; Daylight is the optional light theme.
 * Colours cross-fade when the mode changes. A Material 3 scheme is bridged so stock M3 pieces
 * (text selection handles, date pickers) pick up the palette.
 */
@Composable
fun AtTheme(
    mode: AtMode = if (isSystemInDarkTheme()) AtMode.Night else AtMode.Daylight,
    palette: AtPalette = AtPalette.Geist,
    compact: Boolean = false,
    reduceMotion: Boolean = systemReducedMotion(),
    content: @Composable () -> Unit,
) {
    val motion = remember(reduceMotion) { AtMotionScheme(reduceMotion) }
    val target = colorsFor(palette, mode)
    val colors = animatedColors(target, motion)
    val type = remember { atlasType(AtFonts.Sans, AtFonts.Mono) }
    val m3 = if (mode == AtMode.Night) {
        darkColorScheme(
            primary = colors.accent, onPrimary = colors.onAccent, background = colors.canvas, onBackground = colors.text,
            surface = colors.canvas, onSurface = colors.text, surfaceVariant = colors.surface, onSurfaceVariant = colors.textSecondary,
            surfaceContainer = colors.surface, surfaceContainerHigh = colors.raised, surfaceContainerHighest = colors.overlay,
            outline = colors.line, outlineVariant = colors.lineSubtle, error = colors.danger, scrim = colors.scrim,
            secondary = colors.accent, tertiary = colors.info,
        )
    } else {
        lightColorScheme(
            primary = colors.accentInk, onPrimary = colors.onAccent, background = colors.canvas, onBackground = colors.text,
            surface = colors.canvas, onSurface = colors.text, surfaceVariant = colors.surface, onSurfaceVariant = colors.textSecondary,
            surfaceContainer = colors.surface, surfaceContainerHigh = colors.raised, surfaceContainerHighest = colors.overlay,
            outline = colors.line, outlineVariant = colors.lineSubtle, error = colors.danger, scrim = colors.scrim,
            secondary = colors.accentInk, tertiary = colors.info,
        )
    }
    val selection = TextSelectionColors(handleColor = colors.accent, backgroundColor = colors.accent.copy(alpha = 0.3f))
    MaterialTheme(colorScheme = m3) {
        CompositionLocalProvider(
            LocalAtColors provides colors,
            LocalAtType provides type,
            LocalAtMode provides mode,
            LocalAtPalette provides palette,
            LocalAtDensity provides AtDensity(compact),
            LocalAtMotion provides motion,
            LocalTextSelectionColors provides selection,
            LocalIndication provides ripple(color = colors.text),
            content = content,
        )
    }
}

@Composable
private fun animatedColors(target: AtlasColors, motion: AtMotionScheme): AtlasColors {
    @Composable fun a(c: Color): Color = animateColorAsState(c, motion.color(), label = "theme").value
    return AtlasColors(
        canvas = a(target.canvas), surface = a(target.surface), raised = a(target.raised), overlay = a(target.overlay),
        scrim = a(target.scrim), lineSubtle = a(target.lineSubtle), line = a(target.line), lineStrong = a(target.lineStrong),
        text = a(target.text), textSecondary = a(target.textSecondary), textTertiary = a(target.textTertiary),
        textDisabled = a(target.textDisabled), accent = a(target.accent), accentInk = a(target.accentInk),
        accentPressed = a(target.accentPressed), accentSoft = a(target.accentSoft), onAccent = a(target.onAccent),
        focusRing = a(target.focusRing), danger = a(target.danger), dangerSoft = a(target.dangerSoft), info = a(target.info),
        infoSoft = a(target.infoSoft), priority1 = a(target.priority1), priority2 = a(target.priority2),
        priority3 = a(target.priority3), projectSky = a(target.projectSky), projectMint = a(target.projectMint),
        projectLilac = a(target.projectLilac), projectRose = a(target.projectRose), projectSand = a(target.projectSand),
        projectSage = a(target.projectSage), projectCoral = a(target.projectCoral), projectSlate = a(target.projectSlate),
    )
}

/** The accent used for text and icons: gold on Night, the darker ink on Daylight for contrast. */
val AtlasColors.accentText: Color get() = accentInk
