package io.github.anyadav.newsdashboard

import java.time.OffsetDateTime
import org.json.JSONObject

data class Category(val key: String, val flag: String)

/** Same tabs, in the same order, as CATEGORIES in docs/index.html. */
val CATEGORIES = listOf(
    Category("India", "🇮🇳"),
    Category("Nepal", "🇳🇵"),
    Category("Sri Lanka", "🇱🇰"),
    Category("Bhutan", "🇧🇹"),
    Category("Bangladesh", "🇧🇩"),
    Category("Myanmar", "🇲🇲"),
    Category("Pakistan", "🇵🇰"),
    Category("Afghanistan", "🇦🇫"),
    Category("Taiwan", "🇹🇼"),
    Category("China", "🇨🇳"),
    Category("Japan", "🇯🇵"),
    Category("USA", "🇺🇸"),
    Category("Sports", "🏆"),
)

data class Article(
    val title: String,
    val summary: String,
    val link: String,
    val source: String,
    val publishedAt: Long,
)

data class News(val generatedAt: Long, val articles: Map<String, List<Article>>)

/** Parses news.json as written by fetch_news.py. Throws if it is malformed. */
fun parseNews(json: String): News {
    val root = JSONObject(json)
    val categories = root.getJSONObject("categories")
    val articles = categories.keys().asSequence().associateWith { key ->
        val items = categories.getJSONArray(key)
        (0 until items.length()).map { i ->
            val item = items.getJSONObject(i)
            Article(
                title = decodeEntities(item.getString("title")),
                summary = decodeEntities(item.optString("summary")),
                link = item.getString("link"),
                source = item.optString("source"),
                publishedAt = epochMillis(item.getString("timestamp")),
            )
        }
    }
    return News(epochMillis(root.getString("generated_at")), articles)
}

private fun epochMillis(iso: String): Long = OffsetDateTime.parse(iso).toInstant().toEpochMilli()

private val ENTITY = Regex("&(#[0-9]{1,7}|#[xX][0-9a-fA-F]{1,6}|[a-z]+);")
private val NAMED_ENTITIES = mapOf(
    "amp" to "&", "lt" to "<", "gt" to ">", "quot" to "\"", "apos" to "'",
    "nbsp" to " ", "middot" to "·", "hellip" to "…", "ndash" to "–", "mdash" to "—",
    "lsquo" to "‘", "rsquo" to "’", "ldquo" to "“", "rdquo" to "”",
)

/** Some feeds leave HTML entities such as &#8217; in their text. Unknown ones are kept as they are. */
fun decodeEntities(text: String): String = ENTITY.replace(text) { match ->
    val body = match.groupValues[1]
    if (body.startsWith("#")) {
        val code = if (body[1] in "xX") body.drop(2).toInt(16) else body.drop(1).toInt()
        if (code != 0 && Character.isValidCodePoint(code)) String(Character.toChars(code)) else match.value
    } else {
        NAMED_ENTITIES[body] ?: match.value
    }
}

/** Same wording and rounding as timeAgo() in docs/index.html. */
fun timeAgo(then: Long, now: Long): String {
    val minutes = Math.round((now - then) / 60_000.0)
    if (minutes < 1) return "just now"
    if (minutes < 60) return "${minutes}m ago"
    val hours = Math.round(minutes / 60.0)
    if (hours < 24) return "${hours}h ago"
    return "${Math.round(hours / 24.0)}d ago"
}
