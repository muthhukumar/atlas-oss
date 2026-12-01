package com.muthukumar.atlas.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.muthukumar.atlas.model.ContentState
import com.muthukumar.atlas.model.Links
import com.muthukumar.atlas.model.Markdown
import com.muthukumar.atlas.model.Source
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.max

/**
 * Gets every source's clean copy onto the phone (offline library doc, Pipeline). Each call is
 * one step for one source and is safe to repeat; WorkManager runs it, unique per source.
 */
class ContentPipeline(
    private val store: AtlasStore,
    private val content: ContentStore,
    private val client: ExtractClient,
) {
    enum class Outcome { Ready, Waiting, Working, Failed, Gone }

    private val serverUrl get() = store.settings.value.serverUrl.trim()

    /** Retry schedule for failed extractions: after 1, 3 and 7 days, then only "Try again". */
    private val retryDays = listOf(1L, 3L, 7L)

    suspend fun fetch(sourceId: String, force: Boolean = false): Outcome {
        val src = store.library.value.source(sourceId) ?: return Outcome.Gone
        if (src.deletedAt != null) return Outcome.Gone
        val local = content.get(sourceId)
        if (!force && local != null && local.version >= src.contentVersion && src.contentState == ContentState.Ready) return Outcome.Ready

        // Another device already extracted it: pull the text from Firestore, no laptop needed.
        if (!force && src.contentState == ContentState.Ready) {
            store.readContent(sourceId)?.let { (version, md) ->
                content.save(sourceId, version, md, src.title)
                return Outcome.Ready
            }
        }

        val base = serverUrl
        if (base.isEmpty()) return markWaiting(src, "")
        val meta = try {
            var m = client.status(base, sourceId)
            if (m == null || force || m.failed && src.contentState != ContentState.Failed || (!m.done && !m.working)) {
                m = client.extract(base, sourceId, src.url, force)
            }
            // Short pages finish in a few seconds; wait up to ~45 s before handing back to WorkManager.
            var waited = 0
            while (m != null && m.working && waited < 45_000) {
                delay(2_000); waited += 2_000
                m = client.status(base, sourceId)
            }
            m
        } catch (e: ExtractClient.Failure.Unreachable) {
            return markWaiting(src, "")
        } catch (e: ExtractClient.Failure.Unauthorized) {
            return markWaiting(src, "The laptop server didn't accept this account.")
        } catch (e: ExtractClient.Failure.Server) {
            return markWaiting(src, "")
        } ?: return Outcome.Working

        return when {
            meta.done -> {
                val md = try { client.content(base, sourceId) } catch (e: ExtractClient.Failure) { return Outcome.Working }
                val version = src.contentVersion + 1
                content.save(sourceId, version, md, meta.title.ifBlank { src.title })
                store.writeContent(sourceId, version, md)
                val doc = Markdown.render(md)
                store.patchSource(sourceId, buildMap {
                    put("contentState", ContentState.Ready.name.lowercase())
                    put("contentVersion", version)
                    put("contentNote", "")
                    put("attempts", 0)
                    put("nextRetryAt", 0L)
                    if (src.title.isBlank() || src.title == Links.site(src.url)) put("title", meta.title)
                    if (meta.site.isNotBlank()) put("site", meta.site)
                    if (meta.author.isNotBlank()) put("author", meta.author)
                    if (meta.excerpt.isNotBlank()) put("excerpt", meta.excerpt)
                    if (meta.imageUrl.isNotBlank()) put("imageUrl", meta.imageUrl)
                    val words = if (meta.words > 0) meta.words else doc.words
                    put("words", words)
                    put("minutes", if (meta.minutes > 0) meta.minutes else max(1, words / 230))
                })
                Outcome.Ready
            }
            meta.failed -> {
                val attempts = src.attempts + 1
                val next = retryDays.getOrNull(attempts - 1)?.let { System.currentTimeMillis() + it * 86_400_000L } ?: 0L
                store.patchSource(sourceId, mapOf(
                    "contentState" to ContentState.Failed.name.lowercase(),
                    "contentNote" to if (meta.status == "needs_login") "This page needs a sign-in on the laptop." else "",
                    "attempts" to attempts,
                    "nextRetryAt" to next,
                ))
                Outcome.Failed
            }
            else -> {
                if (src.contentState != ContentState.Extracting) store.patchSource(sourceId, mapOf("contentState" to ContentState.Extracting.name.lowercase()))
                Outcome.Working
            }
        }
    }

    private fun markWaiting(src: Source, note: String): Outcome {
        // A failed source stays failed (its retry schedule runs); anything else waits for the laptop.
        if (src.contentState != ContentState.Failed && (src.contentState != ContentState.Pending || src.contentNote != note)) {
            store.patchSource(src.id, mapOf("contentState" to ContentState.Pending.name.lowercase(), "contentNote" to note))
        }
        return Outcome.Waiting
    }

    /** Is a source due for an automatic attempt now? (Used by the sweep and the backfill.) */
    fun wantsFetch(src: Source, onDevice: Boolean, now: Long): Boolean = when {
        src.deletedAt != null -> false
        onDevice && src.contentState == ContentState.Ready -> false
        src.contentState == ContentState.Failed -> src.nextRetryAt in 1..now
        else -> true
    }

    // ------------------------------------------------------------------ images

    /** Downloads the source's images that aren't on disk. Returns true when all are in. */
    suspend fun images(sourceId: String): Boolean = withContext(Dispatchers.IO) {
        val row = content.get(sourceId) ?: return@withContext false
        if (content.freeBytes() < 500L * 1024 * 1024) return@withContext false
        val urls = Markdown.render(row.markdown).images
        var all = true
        for (u in urls) {
            val f = content.imageFile(sourceId, u)
            if (f.exists()) continue
            if (!download(u, f)) all = false
        }
        if (all) content.dao.setImagesDone(sourceId, true)
        all
    }

    private fun download(url: String, out: File): Boolean = runCatching {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 8_000; conn.readTimeout = 20_000
        conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android) Atlas")
        val bytes = conn.inputStream.use { it.readBytes() }
        conn.disconnect()
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0) return@runCatching false
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= 1600) sample *= 2
        var bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample }) ?: return@runCatching false
        val long = max(bmp.width, bmp.height)
        if (long > 1600) {
            val k = 1600f / long
            bmp = Bitmap.createScaledBitmap(bmp, (bmp.width * k).toInt(), (bmp.height * k).toInt(), true)
        }
        out.parentFile?.mkdirs()
        val tmp = File(out.path + ".tmp")
        tmp.outputStream().use { bmp.compress(Bitmap.CompressFormat.WEBP_LOSSY, 82, it) }
        tmp.renameTo(out)
    }.getOrDefault(false)
}
