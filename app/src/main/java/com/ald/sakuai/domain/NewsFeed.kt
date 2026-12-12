package com.ald.sakuai.domain

import java.net.URLEncoder
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element

/** One headline found while searching a topic. */
data class NewsItem(val title: String, val link: String, val source: String, val published: String)

/**
 * Google News' own RSS search: a feed of headlines from many outlets for one query, without an
 * API key and without scraping a search results page (which blocks automated requests).
 */
fun googleNewsSearchUrl(topic: String): String {
    val query = URLEncoder.encode(topic.trim(), "UTF-8")
    return "https://news.google.com/rss/search?q=$query&hl=id-ID&gl=ID&ceid=ID:id"
}

/** Reads the `<item>` entries of an RSS 2.0 feed. Malformed XML throws, rather than returning nothing silently. */
fun parseRssItems(xml: String): List<NewsItem> {
    val factory = DocumentBuilderFactory.newInstance()
    // The feed is read, never rendered or executed: no reason to resolve external entities.
    factory.isXIncludeAware = false
    runCatching { factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
    runCatching { factory.setFeature("http://xml.org/sax/features/external-general-entities", false) }
    runCatching { factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
    val document = factory.newDocumentBuilder().parse(xml.byteInputStream())
    val items = document.getElementsByTagName("item")
    return (0 until items.length).map { index ->
        val item = items.item(index) as Element
        NewsItem(
            title = item.text("title"),
            link = item.text("link"),
            // Google News puts the outlet's name in <source>, e.g. "Kompas.com".
            source = item.text("source"),
            published = item.text("pubDate"),
        )
    }
}

private fun Element.text(tag: String): String =
    getElementsByTagName(tag).item(0)?.textContent?.trim().orEmpty()

/**
 * The topic of a message that is really a request to search the news (e.g. "carikan berita pajak
 * terkini" or "cari berita tentang Lionel Messi"), or null for an ordinary question. The model has
 * no live data, so a message shaped like this is answered by searching instead of asking it.
 */
private val newsRequest = Regex(
    """^\s*cari(?:kan|in)?\s+(?:berita|kabar)\s*(?:tentang\s+)?(.+?)\s*[.!?]*$""",
    RegexOption.IGNORE_CASE,
)

fun newsSearchTopic(text: String): String? =
    newsRequest.matchEntire(text)?.groupValues?.get(1)?.trim()?.takeIf { it.isNotEmpty() }
