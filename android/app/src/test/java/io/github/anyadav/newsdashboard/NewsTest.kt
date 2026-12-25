package io.github.anyadav.newsdashboard

import java.io.File
import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

private const val SAMPLE = """{
  "generated_at": "2026-12-24T22:31:10.162891+00:00",
  "categories": {
    "India": [{"title": "Rock &amp; roll", "summary": "It&#8217;s on", "link": "https://example.com/a",
               "source": "NDTV", "timestamp": "2026-12-24T22:25:41+00:00"}],
    "Sri Lanka": []
  }
}"""

class NewsTest {
    @get:Rule
    val folder = TemporaryFolder()

    // Gradle runs unit tests from android/app.
    private val docs = File("../../docs")

    @Test
    fun parsesArticles() {
        val news = parseNews(SAMPLE)
        assertEquals(1798151470162, news.generatedAt)
        assertEquals(
            listOf(Article("Rock & roll", "It’s on", "https://example.com/a", "NDTV", 1798151141000)),
            news.articles["India"],
        )
        assertEquals(emptyList<Article>(), news.articles["Sri Lanka"])
    }

    @Test
    fun parsesTheRealFeed() {
        val news = parseNews(File(docs, "news.json").readText())
        CATEGORIES.forEach { assertTrue(it.key, it.key in news.articles) }
    }

    @Test
    fun tabsMatchTheWebDashboard() {
        val tab = Regex("""\{ key: "([^"]+)", label: "[^"]+", flag: "([^"]+)" \}""")
        val web = tab.findAll(File(docs, "index.html").readText())
            .map { Category(it.groupValues[1], it.groupValues[2]) }
            .toList()
        assertEquals(web, CATEGORIES)
    }

    @Test
    fun decodesOnlyKnownEntities() {
        assertEquals("'A' & B é", decodeEntities("&#039;A&#x27; &amp; B &#233;"))
        assertEquals("&unknown; &#9999999; AT&T", decodeEntities("&unknown; &#9999999; AT&T"))
        assertEquals("&lt;", decodeEntities("&amp;lt;"))
    }

    @Test
    fun timeAgoMatchesTheWebDashboard() {
        val minute = 60_000L
        fun ago(minutes: Long) = timeAgo(0, minutes * minute)
        assertEquals("just now", ago(-5))
        assertEquals("just now", ago(0))
        assertEquals("59m ago", ago(59))
        assertEquals("1h ago", ago(60))
        assertEquals("2h ago", ago(90))
        assertEquals("1d ago", ago(24 * 60))
        assertEquals("3d ago", ago(3 * 24 * 60))
    }

    @Test
    fun refreshSavesACopyForOfflineUse() {
        val file = File(folder.root, "news.json")
        assertNull(NewsRepository(file) { SAMPLE }.cached())
        val fresh = NewsRepository(file) { SAMPLE }.refresh()
        assertEquals(fresh, NewsRepository(file) { throw IOException() }.cached())
    }

    @Test
    fun failedRefreshKeepsTheSavedCopy() {
        val file = File(folder.root, "news.json")
        val saved = NewsRepository(file) { SAMPLE }.refresh()
        val offline = NewsRepository(file) { throw IOException("offline") }
        val garbage = NewsRepository(file) { "<html>not json</html>" }
        assertThrows(IOException::class.java) { offline.refresh() }
        assertThrows(Exception::class.java) { garbage.refresh() }
        assertEquals(saved, offline.cached())
    }
}
