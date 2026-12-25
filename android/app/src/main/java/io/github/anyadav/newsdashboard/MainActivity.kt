package io.github.anyadav.newsdashboard

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Color.TRANSPARENT
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay

/** Same interval as REFRESH_MS in docs/index.html. */
private const val REFRESH_MS = 15 * 60 * 1000L

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(TRANSPARENT, TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(TRANSPARENT, TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        setContent {
            val model: NewsViewModel = viewModel()
            val lifecycle = LocalLifecycleOwner.current.lifecycle

            // Refresh on opening the app and every 15 minutes while it is on screen.
            LaunchedEffect(lifecycle) {
                lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                    while (true) {
                        model.refresh()
                        delay(REFRESH_MS)
                    }
                }
            }

            DashboardScreen(model.state, onRefresh = model::refresh, onOpen = ::openArticle)
        }
    }
}

private fun Context.openArticle(link: String) {
    val uri = Uri.parse(link)
    // Links come from third-party feeds, so only ever open web pages.
    if (uri.scheme != "https" && uri.scheme != "http") return
    try {
        startActivity(Intent(Intent.ACTION_VIEW, uri))
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(this, "No browser found to open the article", Toast.LENGTH_SHORT).show()
    }
}
