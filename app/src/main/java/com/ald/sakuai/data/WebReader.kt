package com.ald.sakuai.data

import com.ald.sakuai.domain.Document
import com.ald.sakuai.domain.NewsItem
import com.ald.sakuai.domain.fitArticle
import com.ald.sakuai.domain.googleNewsSearchUrl
import com.ald.sakuai.domain.isFetchableUrl
import com.ald.sakuai.domain.parseRssItems
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Fetches a web page or a news search over HTTPS. Nothing is cached or sent anywhere else;
 * the request goes straight from this phone to the site, which then sees this phone's address,
 * same as opening the page in a browser would.
 */
@Singleton
class WebReader @Inject constructor() {

    /** The page's readable text, trimmed to [budget]. Throws with a message meant for the user. */
    suspend fun readArticle(url: String, budget: Int): Document = withContext(Dispatchers.IO) {
        require(isFetchableUrl(url)) { "Tautan harus dimulai dengan https://." }
        val html = fetch(url.trim())
        fitArticle(html, url.trim(), budget)
    }

    /** Headlines about [topic] from many outlets, newest first. */
    suspend fun searchNews(topic: String): List<NewsItem> = withContext(Dispatchers.IO) {
        require(topic.isNotBlank()) { "Ketik topik yang dicari." }
        val xml = fetch(googleNewsSearchUrl(topic))
        parseRssItems(xml)
    }

    private fun fetch(url: String): String {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", USER_AGENT)
        }
        try {
            check(connection.responseCode in 200..299) { "Halaman tidak bisa dibuka (kode ${connection.responseCode})." }
            val bytes = connection.inputStream.use { input ->
                val buffer = java.io.ByteArrayOutputStream()
                val chunk = ByteArray(64 * 1024)
                while (true) {
                    val read = input.read(chunk)
                    if (read < 0) break
                    buffer.write(chunk, 0, read)
                    check(buffer.size() <= MAX_BYTES) { "Halaman ini terlalu besar untuk dibaca." }
                }
                buffer.toByteArray()
            }
            val charset = connection.contentType.toCharsetOrNull() ?: Charsets.UTF_8
            return bytes.toString(charset)
        } finally {
            connection.disconnect()
        }
    }

    private fun String?.toCharsetOrNull(): java.nio.charset.Charset? =
        this?.substringAfter("charset=", "")?.trim('"', ' ')?.takeIf { it.isNotBlank() }
            ?.let { runCatching { java.nio.charset.Charset.forName(it) }.getOrNull() }

    private companion object {
        const val TIMEOUT_MS = 12_000
        const val MAX_BYTES = 8 * 1024 * 1024
        // A plain, honest name: no reason to pretend to be a browser to read a public page.
        const val USER_AGENT = "SakuAI/1.0 (+https://github.com/rntrn/saku-AI)"
    }
}
