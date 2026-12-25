package io.github.anyadav.newsdashboard

import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

const val NEWS_URL = "https://anyadav.github.io/news-dashboard/news.json"

/** Downloads news.json and keeps the last good copy for offline reading. Calls block. */
class NewsRepository(
    private val cacheFile: File,
    private val download: () -> String = ::downloadNews,
) {
    fun cached(): News? = runCatching { parseNews(cacheFile.readText()) }.getOrNull()

    /** Returns fresh news, or throws and leaves the saved copy untouched. */
    fun refresh(): News {
        val json = download()
        val news = parseNews(json)
        // A failed save must not hide news that was downloaded fine.
        runCatching {
            val temp = File(cacheFile.path + ".tmp")
            temp.writeText(json)
            if (!temp.renameTo(cacheFile)) temp.delete()
        }
        return news
    }
}

private fun downloadNews(): String {
    // The timestamp skips stale caches, as the web dashboard does.
    val connection = URL("$NEWS_URL?ts=${System.currentTimeMillis()}").openConnection() as HttpURLConnection
    connection.connectTimeout = 15_000
    connection.readTimeout = 15_000
    try {
        if (connection.responseCode != HttpURLConnection.HTTP_OK) {
            throw IOException("HTTP ${connection.responseCode}")
        }
        return connection.inputStream.bufferedReader().use { it.readText() }
    } finally {
        connection.disconnect()
    }
}
