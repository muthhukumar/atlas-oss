package com.muthukumar.atlas

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.muthukumar.atlas.data.AuthState
import com.muthukumar.atlas.ui.AtlasRoot

class MainActivity : ComponentActivity() {
    /** A source to open, from the share sheet's "Read now" / "Open". */
    private var openSource by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        // Hold the splash until we know whether someone is signed in.
        splash.setKeepOnScreenCondition { graph.auth.state.value is AuthState.Loading }
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(SystemBarStyle.auto(0, 0), SystemBarStyle.auto(0, 0))
        handle(intent)
        setContent { AtlasRoot(graph, openSource) { openSource = null } }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    private fun handle(intent: Intent?) {
        intent?.getStringExtra(EXTRA_SOURCE)?.let { openSource = it }
    }

    companion object { const val EXTRA_SOURCE = "sourceId" }
}
