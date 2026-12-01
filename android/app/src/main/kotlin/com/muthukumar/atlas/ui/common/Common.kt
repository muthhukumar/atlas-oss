package com.muthukumar.atlas.ui.common

import android.content.Context
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.muthukumar.atlas.data.ContentIndex
import com.muthukumar.atlas.design.components.StatusChip
import com.muthukumar.atlas.design.theme.At
import com.muthukumar.atlas.design.tokens.AtSpace
import com.muthukumar.atlas.model.ContentState
import com.muthukumar.atlas.model.ReadStatus
import com.muthukumar.atlas.model.ReaderFont
import com.muthukumar.atlas.model.Source
import com.muthukumar.atlas.ui.nav
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

/** The four reading fonts, from the app's assets (shared with the Reader's WebView). */
object ReaderFonts {
    private var cache: Map<ReaderFont, FontFamily>? = null

    @OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
    fun get(context: Context): Map<ReaderFont, FontFamily> = cache ?: run {
        fun fam(file: String, italic: String?) = FontFamily(
            listOfNotNull(
                Font(file, context.assets, FontWeight.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
                Font(file, context.assets, FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
                italic?.let { Font(it, context.assets, FontWeight.Normal, FontStyle.Italic, variationSettings = FontVariation.Settings(FontVariation.weight(400))) },
            ),
        )
        mapOf(
            ReaderFont.Literata to fam("fonts/literata.ttf", "fonts/literata-italic.ttf"),
            ReaderFont.SourceSerif to fam("fonts/sourceserif.ttf", "fonts/sourceserif-italic.ttf"),
            ReaderFont.Newsreader to fam("fonts/newsreader.ttf", "fonts/newsreader-italic.ttf"),
            ReaderFont.Geist to fam("fonts/geist.ttf", null),
        ).also { cache = it }
    }

    fun label(f: ReaderFont) = when (f) {
        ReaderFont.Literata -> "Literata"
        ReaderFont.SourceSerif -> "Source Serif"
        ReaderFont.Newsreader -> "Newsreader"
        ReaderFont.Geist -> "Geist"
    }
}

@Composable
fun readerFamily(f: ReaderFont): FontFamily {
    val ctx = LocalContext.current
    return remember(f) { ReaderFonts.get(ctx).getValue(f) }
}

/** Hides the hovering bar while scrolling down a list and brings it back on scroll-up. */
@Composable
fun Modifier.hidesBarOnScroll(): Modifier {
    val nav = nav()
    val conn = remember {
        object : NestedScrollConnection {
            var acc = 0f
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                val dy = consumed.y
                if (dy == 0f) return Offset.Zero
                if ((dy < 0) != (acc < 0)) acc = 0f
                acc += dy
                if (abs(acc) > 24f) nav.setBarHidden(acc < 0)
                return Offset.Zero
            }
        }
    }
    return nestedScroll(conn)
}

/** The one quiet chip a source row shows when its copy isn't on the phone (offline doc, What the UI shows). */
fun Source.offlineChip(local: ContentIndex?): String? = when {
    local != null -> null
    contentState == ContentState.Failed -> "Original only"
    contentState == ContentState.Ready || contentState == ContentState.Extracting -> "Downloading"
    else -> "Waiting for laptop"
}

/** A source in a list: title, site · minutes, the progress, and the offline chip when needed. */
@Composable
fun SourceRow(s: Source, local: ContentIndex?, onClick: () -> Unit, modifier: Modifier = Modifier, topic: String? = null) {
    val c = At.colors
    Column(
        modifier.fillMaxWidth().heightIn(min = 64.dp).clickable(onClick = onClick)
            .padding(horizontal = AtSpace.space4, vertical = 12.dp).animateContentSize(),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(s.displayTitle, style = At.type.bodyStrong, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val meta = listOfNotNull(
                topic,
                s.site.ifBlank { null },
                if (s.minutes > 0) "${s.minutes} min" else null,
                when {
                    s.status == ReadStatus.Done -> "Done"
                    s.status == ReadStatus.Reading && s.progress > 0.02f -> "${(s.progress * 100).toInt()}%"
                    else -> null
                },
            ).joinToString(" · ")
            Text(meta, style = At.type.footnote, color = c.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
            s.offlineChip(local)?.let { StatusChip(it) }
        }
    }
}

private val dateFmt = DateTimeFormatter.ofPattern("d MMM", Locale.getDefault())
fun shortDate(at: Long): String = Instant.ofEpochMilli(at).atZone(ZoneId.systemDefault()).format(dateFmt)

fun plural(n: Int, one: String, many: String = one + "s") = "$n ${if (n == 1) one else many}"
