package com.ald.sakuai.domain

import org.jsoup.Jsoup

/** Only https is fetched: plain http would leak the page's address and content in the open. */
fun isFetchableUrl(url: String): Boolean =
    runCatching { java.net.URI(url.trim()) }.getOrNull()?.scheme?.equals("https", ignoreCase = true) == true

/**
 * The readable text of a page, stripped of navigation, scripts, and markup, trimmed to [budget]
 * the same way an attached file would be, so a long page never overflows the model's context.
 * Throws when the page has no real text (a sign it needs JavaScript to show anything).
 */
fun fitArticle(html: String, pageUrl: String, budget: Int): Document {
    val doc = Jsoup.parse(html, pageUrl)
    // These hold menus, ads, and scripts, never the article itself.
    doc.select("script, style, nav, header, footer, aside, form, noscript, iframe").remove()
    val title = doc.title().ifBlank { pageUrl }
    val body = doc.select("article").firstOrNull() ?: doc.body()
    val text = body?.wholeText().orEmpty()
    require(text.isNotBlank()) { "Halaman ini tidak berisi teks yang bisa dibaca (mungkin perlu JavaScript)." }
    return fitDocument(title, text, budget)
}
