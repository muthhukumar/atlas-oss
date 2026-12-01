package com.muthukumar.atlas

import android.app.Application
import android.content.Context
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestoreSettings
import com.google.firebase.firestore.persistentCacheSettings
import com.muthukumar.atlas.data.Actions
import com.muthukumar.atlas.data.AtlasStore
import com.muthukumar.atlas.data.AuthState
import com.muthukumar.atlas.data.ContentPipeline
import com.muthukumar.atlas.data.ContentStore
import com.muthukumar.atlas.data.ExtractClient
import com.muthukumar.atlas.data.FirebaseAuthService
import com.muthukumar.atlas.work.Work
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class AtlasApp : Application() {
    lateinit var graph: Graph
        private set

    override fun onCreate() {
        super.onCreate()
        // Firestore keeps everything on the phone; Atlas's own content store holds the clean copies.
        FirebaseFirestore.getInstance().firestoreSettings = firestoreSettings {
            setLocalCacheSettings(persistentCacheSettings { setSizeBytes(200L * 1024 * 1024) })
        }
        graph = Graph(this)
        ProcessLifecycleOwner.get().lifecycle.addObserver(object : DefaultLifecycleObserver {
            // Coming to the foreground retries anything waiting for the laptop (flow 1, step 3).
            override fun onStart(owner: LifecycleOwner) { if (graph.session.value != null) Work.sweep(this@AtlasApp) }
        })
    }
}

val Context.graph: Graph get() = (applicationContext as AtlasApp).graph

/** App-wide objects. A [Session] exists while someone is signed in. */
class Graph(private val app: Application) {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    val auth = FirebaseAuthService()
    val content = ContentStore(app)
    val client = ExtractClient { auth.idToken() }

    private val _session = MutableStateFlow<Session?>(null)
    val session: StateFlow<Session?> = _session.asStateFlow()

    init {
        scope.launch {
            auth.state.collect { s ->
                val uid = (s as? AuthState.SignedIn)?.account?.uid
                val cur = _session.value
                if (cur?.uid == uid) return@collect
                cur?.store?.stop()
                _session.value = uid?.let { Session(it, app, content, client) }
                if (uid != null) {
                    Work.schedulePeriodic(app)
                    Work.sweep(app)
                }
            }
        }
    }

    /** For workers: the session once the library has its first snapshot, or null when signed out. */
    suspend fun readySession(): Session? {
        val s = session.value ?: return null
        withTimeoutOrNull(15_000) { s.store.library.first { it.loaded } }
        withTimeoutOrNull(5_000) { s.store.settingsLoaded.first { it } }
        return s
    }
}

class Session(val uid: String, app: Application, val content: ContentStore, val client: ExtractClient) {
    val store = AtlasStore(uid).also { it.start() }
    val pipeline = ContentPipeline(store, content, client)
    val actions = Actions(store, content) { id, force -> Work.fetch(app, id, force, backfill = false) }
}
