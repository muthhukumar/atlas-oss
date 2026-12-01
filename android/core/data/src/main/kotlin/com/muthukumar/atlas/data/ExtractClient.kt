package com.muthukumar.atlas.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * Client for the laptop extraction server (Kiln's server, docs/05-server.md in Kiln):
 *   POST /v1/sources/{id}/extract {url, force} → queued
 *   GET  /v1/sources/{id}                     → status + metadata
 *   GET  /v1/sources/{id}/content             → Markdown
 * Auth is a Firebase ID token. Status runs queued → fetching → done | failed | needs_login.
 */
class ExtractClient(private val token: suspend () -> String?) {

    data class Meta(
        val status: String,
        val title: String = "",
        val author: String = "",
        val site: String = "",
        val excerpt: String = "",
        val imageUrl: String = "",
        val words: Int = 0,
        val minutes: Int = 0,
        val error: String = "",
        val contentType: String = "",
    ) {
        val done get() = status == "done"
        val failed get() = status == "failed" || status == "needs_login"
        val working get() = status == "queued" || status == "fetching"
    }

    sealed class Failure(msg: String) : IOException(msg) {
        /** The laptop can't be reached (off, asleep, other network). Not an error: the source waits. */
        class Unreachable(msg: String) : Failure(msg)
        class Unauthorized(msg: String) : Failure(msg)
        class Server(val code: Int, msg: String) : Failure(msg)
    }

    private val json = Json { ignoreUnknownKeys = true }

    suspend fun health(base: String): Boolean = withContext(Dispatchers.IO) {
        runCatching { request(base, "GET", "/health", auth = false).first == 200 }.getOrDefault(false)
    }

    suspend fun extract(base: String, id: String, url: String, force: Boolean): Meta {
        val body = buildJsonObject { put("url", url); put("force", force) }.toString()
        val (_, text) = request(base, "POST", "/v1/sources/$id/extract", body)
        return meta(text)
    }

    suspend fun status(base: String, id: String): Meta? {
        val (code, text) = request(base, "GET", "/v1/sources/$id", allow404 = true)
        return if (code == 404) null else meta(text)
    }

    suspend fun content(base: String, id: String): String = request(base, "GET", "/v1/sources/$id/content").second

    private fun meta(text: String): Meta {
        val o = json.parseToJsonElement(text) as JsonObject
        fun s(k: String) = o[k]?.jsonPrimitive?.contentOrNull.orEmpty()
        fun i(k: String) = o[k]?.jsonPrimitive?.intOrNull ?: 0
        return Meta(
            status = s("status"), title = s("title"), author = s("author"), site = s("site"), excerpt = s("excerpt"),
            imageUrl = s("imageUrl"), words = i("wordCount"), minutes = i("readMinutes"), error = s("error"),
            contentType = s("contentType"),
        )
    }

    private suspend fun request(base: String, method: String, path: String, body: String? = null, auth: Boolean = true, allow404: Boolean = false): Pair<Int, String> {
        val tok = if (auth) token() ?: throw Failure.Unauthorized("Not signed in") else null
        return withContext(Dispatchers.IO) {
            val conn = try {
                (URL(base.trimEnd('/') + path).openConnection() as HttpURLConnection)
            } catch (e: Exception) { throw Failure.Unreachable(e.message ?: "bad address") }
            try {
                conn.requestMethod = method
                conn.connectTimeout = 4_000
                conn.readTimeout = 30_000
                if (tok != null) conn.setRequestProperty("Authorization", "Bearer $tok")
                if (body != null) {
                    conn.doOutput = true
                    conn.setRequestProperty("Content-Type", "application/json")
                    conn.outputStream.use { it.write(body.toByteArray()) }
                }
                val code = try { conn.responseCode } catch (e: IOException) { throw Failure.Unreachable(e.message ?: "unreachable") }
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val text = stream?.use { it.readBytes().decodeToString() }.orEmpty()
                when {
                    code in 200..299 -> code to text
                    code == 404 && allow404 -> code to text
                    code == 401 || code == 403 -> throw Failure.Unauthorized(text)
                    else -> throw Failure.Server(code, text)
                }
            } finally { conn.disconnect() }
        }
    }

    companion object {
        /** Kiln's server listens on 8096. */
        const val DEFAULT_PORT = 8096
    }
}
