package com.muthukumar.atlas.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Upsert
import com.muthukumar.atlas.model.Markdown
import kotlinx.coroutines.flow.Flow
import java.io.File
import java.security.MessageDigest

/**
 * One clean copy on this phone (offline library doc). The Markdown is what the server returned;
 * the Reader renders it on open. [imagesDone] is false until every image is on disk.
 */
@Entity(tableName = "content")
data class ContentRow(
    @PrimaryKey val sourceId: String,
    val version: Int,
    val markdown: String,
    val words: Int,
    val extractedAt: Long,
    val imagesDone: Boolean = false,
    /** Plain text, for search and AI prompts. */
    val text: String = "",
)

/** Where you are in a source, saved every 2 s while reading. Pushed to Firestore on leave. */
@Entity(tableName = "position")
data class PositionRow(
    @PrimaryKey val sourceId: String,
    val position: String,
    val progress: Float,
    val updatedAt: Long,
)

@Dao
interface ContentDao {
    @Upsert suspend fun put(row: ContentRow)
    @Query("SELECT * FROM content WHERE sourceId = :id") suspend fun get(id: String): ContentRow?
    @Query("SELECT sourceId, version, imagesDone FROM content") fun index(): Flow<List<ContentIndex>>
    @Query("SELECT sourceId, version, imagesDone FROM content") suspend fun indexNow(): List<ContentIndex>
    @Query("UPDATE content SET imagesDone = :done WHERE sourceId = :id") suspend fun setImagesDone(id: String, done: Boolean)
    @Query("DELETE FROM content WHERE sourceId = :id") suspend fun delete(id: String)
    @Query("SELECT sourceId, text FROM content WHERE text LIKE '%' || :q || '%' LIMIT 50") suspend fun search(q: String): List<ContentHit>

    @Upsert suspend fun putPosition(row: PositionRow)
    @Query("SELECT * FROM position WHERE sourceId = :id") suspend fun position(id: String): PositionRow?
}

data class ContentIndex(val sourceId: String, val version: Int, val imagesDone: Boolean)
data class ContentHit(val sourceId: String, val text: String)

@Database(entities = [ContentRow::class, PositionRow::class], version = 1, exportSchema = true)
abstract class AtlasDb : RoomDatabase() {
    abstract fun content(): ContentDao
}

class ContentStore(context: Context) {
    private val app = context.applicationContext
    val db: AtlasDb = Room.databaseBuilder(app, AtlasDb::class.java, "atlas.db").build()
    val dao = db.content()

    /** Sources with a copy on this phone (and whether their images are in too). */
    val index: Flow<List<ContentIndex>> = dao.index()

    fun imagesDir(sourceId: String): File = File(app.filesDir, "content/$sourceId")

    /** The local file for an image URL (WebP, at most 1600 px on the long edge). */
    fun imageFile(sourceId: String, url: String): File = File(imagesDir(sourceId), sha1(url) + ".webp")

    suspend fun save(sourceId: String, version: Int, markdown: String, title: String) {
        val doc = Markdown.render(markdown, title)
        dao.put(ContentRow(sourceId, version, markdown, doc.words, System.currentTimeMillis(), imagesDone = doc.images.isEmpty(), text = doc.text))
    }

    suspend fun get(sourceId: String) = dao.get(sourceId)

    suspend fun remove(sourceId: String) {
        dao.delete(sourceId)
        imagesDir(sourceId).deleteRecursively()
    }

    fun freeBytes(): Long = app.filesDir.usableSpace

    companion object {
        fun sha1(s: String): String = MessageDigest.getInstance("SHA-1").digest(s.toByteArray()).joinToString("") { "%02x".format(it) }
    }
}
