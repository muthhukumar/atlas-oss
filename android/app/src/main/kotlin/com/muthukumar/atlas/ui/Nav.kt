package com.muthukumar.atlas.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.muthukumar.atlas.Session
import com.muthukumar.atlas.data.Library
import com.muthukumar.atlas.design.components.AtSnackbarState
import com.muthukumar.atlas.model.Settings

enum class Tab { Today, Topics, Inbox, Review }

sealed interface Route {
    data object Today : Route
    data object Topics : Route
    data object Inbox : Route
    data object ReviewHub : Route
    data class Topic(val id: String, val tab: Int = 0) : Route
    /** The Reader. [highlightId] lands on a passage ("Back to the passage"); [fromReview] shows the "Back to review" pill. */
    data class Reader(val sourceId: String, val highlightId: String? = null, val fromReview: Boolean = false) : Route
    /** The web view for pending/failed sources and "Open original". */
    data class Web(val sourceId: String) : Route
    data class NoteEdit(val noteId: String? = null, val topicId: String? = null) : Route
    data class CardEdit(val cardId: String? = null, val topicId: String? = null) : Route
    data class Session(val topicId: String? = null, val limit: Int = 0) : Route
    data class Suggest(val sourceId: String) : Route
    data class Summarize(val sourceId: String) : Route
    data object Search : Route
    data object Settings : Route
    data object Trash : Route
    data object OfflineLibrary : Route
    data object Insights : Route
}

fun Tab.root(): Route = when (this) {
    Tab.Today -> Route.Today
    Tab.Topics -> Route.Topics
    Tab.Inbox -> Route.Inbox
    Tab.Review -> Route.ReviewHub
}

/** Routes that hide the hovering bar (principle 4: the Reader is a quiet room; editors and sessions too). */
fun Route.hidesBar(): Boolean = when (this) {
    is Route.Reader, is Route.Web, is Route.NoteEdit, is Route.CardEdit, is Route.Session, is Route.Suggest, is Route.Summarize -> true
    else -> false
}

@Stable
interface AppNav {
    fun push(route: Route)
    fun pop()
    /** Replaces the top screen (Reader ↔ web view when a clean copy becomes ready). */
    fun replace(route: Route)
    fun pasteLink()
    val snack: AtSnackbarState
    /** "[message] · Undo" in the pill beside the tab bar, for 6 s. */
    fun undoable(message: String, undo: () -> Unit)
    /** Bar hidden by scrolling down (lists hide it; scrolling up returns it). */
    fun setBarHidden(hidden: Boolean)
}

val LocalAppNav = staticCompositionLocalOf<AppNav> { error("no AppNav") }
val LocalSession = staticCompositionLocalOf<Session> { error("no Session") }

@Composable fun nav(): AppNav = LocalAppNav.current
@Composable fun session(): Session = LocalSession.current

@Composable
fun library(): State<Library> = LocalSession.current.store.library.collectAsStateWithLifecycle()

@Composable
fun settings(): State<Settings> = LocalSession.current.store.settings.collectAsStateWithLifecycle()
