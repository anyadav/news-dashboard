package io.github.anyadav.newsdashboard

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class NewsState(
    val news: News? = null,
    val loading: Boolean = false,
    val failed: Boolean = false,
)

class NewsViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = NewsRepository(File(app.filesDir, "news.json"))

    var state by mutableStateOf(NewsState())
        private set

    fun refresh() {
        if (state.loading) return
        state = state.copy(loading = true)
        viewModelScope.launch {
            if (state.news == null) {
                state = state.copy(news = withContext(Dispatchers.IO) { repository.cached() })
            }
            state = try {
                NewsState(news = withContext(Dispatchers.IO) { repository.refresh() })
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                state.copy(loading = false, failed = true)
            }
        }
    }
}
