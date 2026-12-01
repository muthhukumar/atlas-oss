package com.muthukumar.atlas.design.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.muthukumar.atlas.design.theme.At
import com.muthukumar.atlas.design.tokens.AtSpace
import kotlinx.coroutines.delay

/**
 * Atlas's brand pieces (design/docs/01-brand.md): the Survey A mark, the contour loader, the
 * uncharted empty state and the charted meter. The map idea only appears where it explains
 * something about what you know.
 */

/** Builds the Survey A paths in a 100×100 box: the peak and its contour crossbar. */
private fun peak(scale: Float, small: Boolean) = Path().apply {
    if (small) { moveTo(25 * scale, 77 * scale); lineTo(50 * scale, 23 * scale); lineTo(75 * scale, 77 * scale) }
    else { moveTo(24 * scale, 78 * scale); lineTo(50 * scale, 22 * scale); lineTo(76 * scale, 78 * scale) }
}

private fun contour(scale: Float, small: Boolean) = Path().apply {
    if (small) { moveTo(33 * scale, 59 * scale); cubicTo(42 * scale, 56 * scale, 58 * scale, 62 * scale, 67 * scale, 59 * scale) }
    else {
        moveTo(30 * scale, 60 * scale)
        cubicTo(40 * scale, 55 * scale, 46 * scale, 64 * scale, 56 * scale, 59 * scale)
        // "S66 56 71 60": the reflected control point of the previous curve.
        cubicTo(66 * scale, 54 * scale, 66 * scale, 56 * scale, 71 * scale, 60 * scale)
    }
}

/**
 * The Survey A mark. Below 21 dp it uses the small-size drawing (thicker strokes, flatter
 * contour). [contourProgress] < 1 draws the contour only partly, rising up the A (milestones).
 */
@Composable
fun SurveyMark(modifier: Modifier = Modifier, color: Color = At.colors.text, size: Dp = 22.dp, contourProgress: Float = 1f, alpha: Float = 1f) {
    val small = size < 21.dp
    Canvas(modifier.size(size).semantics { contentDescription = "Atlas" }) {
        // The mark's artwork spans x 20..80, y 18..82 of the 100 box; fit that span to the canvas.
        val k = this.size.minDimension / 64f
        translate(left = -20 * k + (this.size.width - 60 * k) / 2f, top = -18 * k) {
            val stroke = Stroke(width = (if (small) 10f else 7f) * k, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawPath(peak(k, small), color.copy(alpha = color.alpha * alpha), style = stroke)
            val c = contour(k, small)
            if (contourProgress >= 1f) drawPath(c, color.copy(alpha = color.alpha * alpha), style = stroke)
            else if (contourProgress > 0f) {
                val m = PathMeasure().apply { setPath(c, false) }
                val seg = Path()
                m.getSegment(0f, m.length * contourProgress, seg, true)
                drawPath(seg, color.copy(alpha = color.alpha * alpha), style = stroke)
            }
        }
    }
}

/**
 * Loading: one contour line drawing itself left to right (900 ms loop). It appears only after
 * 400 ms, so fast loads show nothing at all.
 */
@Composable
fun ContourLoader(modifier: Modifier = Modifier, color: Color = At.colors.textSecondary, width: Dp = 40.dp, delayMs: Long = 400) {
    var show by remember { mutableStateOf(delayMs == 0L) }
    LaunchedEffect(Unit) { if (!show) { delay(delayMs); show = true } }
    AnimatedVisibility(show, modifier, enter = fadeIn(tween(150))) {
        val t = rememberInfiniteTransition(label = "contour")
        val p by t.animateFloat(0f, 1f, infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart), label = "p")
        Canvas(Modifier.size(width, width * 0.35f).semantics { contentDescription = "Loading" }) {
            val w = size.width; val h = size.height
            val path = Path().apply {
                moveTo(0f, h * 0.6f)
                cubicTo(w * 0.25f, h * 0.1f, w * 0.4f, h * 0.95f, w * 0.62f, h * 0.45f)
                cubicTo(w * 0.78f, h * 0.15f, w * 0.88f, h * 0.55f, w, h * 0.5f)
            }
            val m = PathMeasure().apply { setPath(path, false) }
            val seg = Path()
            // Draw in over the first 70%, then fade the whole line out before the next pass.
            val drawn = (p / 0.7f).coerceAtMost(1f)
            val a = if (p < 0.7f) 1f else 1f - (p - 0.7f) / 0.3f
            m.getSegment(0f, m.length * drawn, seg, true)
            drawPath(seg, color.copy(alpha = color.alpha * a), style = Stroke(1.75.dp.toPx(), cap = StrokeCap.Round))
        }
    }
}

/**
 * Empty states: the Survey A outline at 30% ink above a dashed horizon, with one plain sentence.
 * A dashed line is how maps mark the unsurveyed.
 */
@Composable
fun Uncharted(title: String, body: String, modifier: Modifier = Modifier, action: (@Composable () -> Unit)? = null) {
    val c = At.colors
    Column(
        modifier.fillMaxWidth().padding(horizontal = AtSpace.space6, vertical = AtSpace.space10),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AtSpace.space3),
    ) {
        Box(Modifier.size(140.dp, 60.dp)) {
            val line = c.lineStrong
            Canvas(Modifier.matchParentSize()) {
                drawLine(
                    line, Offset(0f, size.height - 4f), Offset(size.width, size.height - 4f), strokeWidth = 1.5.dp.toPx(),
                    cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx())),
                )
            }
            SurveyMark(Modifier.align(Alignment.TopCenter), color = c.text, size = 40.dp, alpha = 0.3f)
        }
        Text(title, style = At.type.title3, color = c.text, textAlign = TextAlign.Center)
        Text(body, style = At.type.callout, color = c.textSecondary, textAlign = TextAlign.Center)
        if (action != null) Box(Modifier.padding(top = AtSpace.space2)) { action() }
    }
}

/**
 * Topic mastery as charted territory: the filled part is solid ink; the rest is faint survey
 * ticks, like a map's scale bar, so unknown ground reads as "not yet", not "failed".
 * [pulse] runs the 1.2 s highlight when a topic crosses a 10% step.
 */
@Composable
fun ChartedMeter(fraction: Float, modifier: Modifier = Modifier, width: Dp = 56.dp, animateFrom: Float? = null, pulse: Boolean = false) {
    val c = At.colors
    val reduced = At.motion.reduced
    val anim = remember { Animatable(animateFrom ?: fraction) }
    LaunchedEffect(fraction) { anim.animateTo(fraction, if (reduced) tween(0) else androidx.compose.animation.core.spring(0.9f, 700f)) }
    val glow = remember { Animatable(0f) }
    LaunchedEffect(pulse) { if (pulse) { glow.snapTo(1f); glow.animateTo(0f, tween(1200)) } }
    val ink = c.text
    val tick = c.lineStrong
    Canvas(modifier.width(width).height(8.dp)) {
        val h = 3.dp.toPx()
        val y = size.height / 2
        val filled = size.width * anim.value.coerceIn(0f, 1f)
        // Survey ticks over the uncharted part.
        val step = 4.dp.toPx()
        var x = filled + step / 2
        while (x < size.width) {
            drawLine(tick, Offset(x, y - h / 2), Offset(x, y + h / 2), strokeWidth = 1.dp.toPx())
            x += step
        }
        if (filled > 0f) {
            drawLine(ink, Offset(h / 2, y), Offset((filled - h / 2).coerceAtLeast(h / 2), y), strokeWidth = h + glow.value * 2.dp.toPx(), cap = StrokeCap.Round)
        }
    }
}

/** "62% charted" with the meter, as on topic rows. */
@Composable
fun ChartedLabel(fraction: Float, modifier: Modifier = Modifier, meterWidth: Dp = 44.dp) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ChartedMeter(fraction, width = meterWidth)
        Text("${(fraction * 100).toInt()}% charted", style = At.type.caption, color = At.colors.textSecondary)
    }
}

/** A quiet status chip ("Waiting for laptop", "Downloading", "Original only"): neutral, never red. */
@Composable
fun StatusChip(text: String, modifier: Modifier = Modifier, hollow: Boolean = true) {
    val c = At.colors
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        val dot = c.textTertiary
        Canvas(Modifier.size(7.dp)) {
            if (hollow) drawCircle(dot, radius = size.minDimension / 2 - 0.75.dp.toPx(), style = Stroke(1.5.dp.toPx()))
            else drawCircle(dot)
        }
        Text(text, style = At.type.caption, color = c.textSecondary, maxLines = 1)
    }
}

/** Fades content alpha with a spring when [visible] flips; used for quiet one-line hints. */
@Composable
fun animatedAlpha(visible: Boolean): Float = animateFloatAsState(if (visible) 1f else 0f, tween(200), label = "alpha").value
