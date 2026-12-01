package com.muthukumar.atlas.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.muthukumar.atlas.design.components.AtHeader
import com.muthukumar.atlas.design.components.Uncharted
import com.muthukumar.atlas.ui.lists.InboxScreen
import com.muthukumar.atlas.ui.lists.TodayScreen
import com.muthukumar.atlas.ui.lists.TopicScreen
import com.muthukumar.atlas.ui.lists.TopicsScreen

@Composable
fun RouteContent(route: Route, padding: PaddingValues) {
    when (route) {
        Route.Today -> TodayScreen(padding)
        Route.Topics -> TopicsScreen(padding)
        Route.Inbox -> InboxScreen(padding)
        is Route.Topic -> TopicScreen(route.id, route.tab, padding)
        is Route.Reader -> com.muthukumar.atlas.ui.reader.ReaderScreen(route.sourceId, route.highlightId, route.fromReview)
        is Route.NoteEdit -> com.muthukumar.atlas.ui.edit.NoteEditor(route.noteId, route.topicId)
        is Route.CardEdit -> com.muthukumar.atlas.ui.edit.CardEditor(route.cardId, route.topicId)
        Route.ReviewHub -> com.muthukumar.atlas.ui.review.ReviewHub(padding)
        is Route.Session -> com.muthukumar.atlas.ui.review.SessionScreen(route.topicId, route.limit)
        is Route.Suggest -> com.muthukumar.atlas.ui.ai.SuggestScreen(route.sourceId)
        is Route.Summarize -> com.muthukumar.atlas.ui.ai.SummarizeScreen(route.sourceId)
        Route.Search -> com.muthukumar.atlas.ui.search.SearchScreen()
        Route.Settings -> com.muthukumar.atlas.ui.settings.SettingsScreen(padding)
        Route.Trash -> com.muthukumar.atlas.ui.settings.TrashScreen()
        Route.OfflineLibrary -> com.muthukumar.atlas.ui.settings.OfflineLibraryScreen()
        Route.Insights -> com.muthukumar.atlas.ui.insights.InsightsScreen()
        is Route.Web -> com.muthukumar.atlas.ui.reader.WebScreen(route.sourceId)
        else -> Placeholder(route)
    }
}

@Composable
private fun Placeholder(route: Route) {
    val nav = nav()
    Box(Modifier.fillMaxSize()) {
        AtHeader(route::class.simpleName.orEmpty(), large = false, onBack = { nav.pop() })
        Uncharted("Not built yet", "This screen comes later in the build.", Modifier.padding(top = 80.dp))
    }
}

private val Int.dp get() = androidx.compose.ui.unit.Dp(this.toFloat())
