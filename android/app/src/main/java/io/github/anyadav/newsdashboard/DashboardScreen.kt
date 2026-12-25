package io.github.anyadav.newsdashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.launch

// Colours from the web dashboard.
private val Muted = Color(0xFF6B7280)
private val Border = Color(0xFFE5E7EB)
private val Colours = lightColorScheme(
    primary = Color(0xFF2563EB),
    background = Color(0xFFF4F5F7),
    onBackground = Color(0xFF1F2937),
    surface = Color.White,
    onSurface = Color(0xFF1F2937),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(state: NewsState, onRefresh: () -> Unit, onOpen: (String) -> Unit) {
    MaterialTheme(colorScheme = Colours) {
        val pager = rememberPagerState { CATEGORIES.size }
        val scope = rememberCoroutineScope()

        Scaffold(
            containerColor = MaterialTheme.colorScheme.surface,
            contentWindowInsets = WindowInsets.safeDrawing,
        ) { insets ->
            Column(Modifier.padding(insets).fillMaxSize()) {
                Header(state)
                ScrollableTabRow(
                    selectedTabIndex = pager.currentPage,
                    edgePadding = 8.dp,
                    containerColor = MaterialTheme.colorScheme.surface,
                ) {
                    CATEGORIES.forEachIndexed { index, category ->
                        Tab(
                            selected = index == pager.currentPage,
                            onClick = { scope.launch { pager.animateScrollToPage(index) } },
                            text = { Text("${category.flag} ${category.key}") },
                            unselectedContentColor = Muted,
                        )
                    }
                }
                PullToRefreshBox(
                    isRefreshing = state.loading,
                    onRefresh = onRefresh,
                    modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
                ) {
                    HorizontalPager(pager, Modifier.fillMaxSize()) { page ->
                        ArticleList(state, CATEGORIES[page].key, onOpen)
                    }
                }
            }
        }
    }
}

@Composable
private fun Header(state: NewsState) {
    Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
        Text("Global News Dashboard", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        val updated = state.news?.let {
            "Last updated: " + DateFormat.getDateTimeInstance().format(Date(it.generatedAt))
        }
        val status = when {
            updated != null && state.failed -> "$updated · couldn't refresh, showing saved news"
            updated != null -> updated
            state.failed -> "Unable to load news"
            else -> "Loading..."
        }
        Text(status, fontSize = 13.sp, color = Muted)
    }
}

@Composable
private fun ArticleList(state: NewsState, category: String, onOpen: (String) -> Unit) {
    val articles = state.news?.articles?.get(category).orEmpty()
    // Always a list, even when empty, so that pull-to-refresh keeps working.
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (articles.isEmpty()) {
            item {
                Text(
                    text = when {
                        state.news != null -> "No news available for this category yet."
                        state.failed -> "Check your connection, then pull down to try again."
                        else -> "Loading news..."
                    },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                    color = Muted,
                    textAlign = TextAlign.Center,
                )
            }
        }
        items(articles) { ArticleCard(it, onOpen) }
    }
}

@Composable
private fun ArticleCard(article: Article, onOpen: (String) -> Unit) {
    Card(
        onClick = { onOpen(article.link) },
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, Border),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                article.source.uppercase(),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(article.title, fontSize = 17.sp, lineHeight = 23.sp, fontWeight = FontWeight.Bold)
            if (article.summary.isNotEmpty()) {
                Text(article.summary, fontSize = 14.sp, lineHeight = 20.sp, color = Muted)
            }
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(timeAgo(article.publishedAt, System.currentTimeMillis()), fontSize = 13.sp, color = Muted)
                Text(
                    "Read full article",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}
