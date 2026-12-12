package com.ald.sakuai.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WebReadingTest {
    @Test
    fun onlyHttpsCountsAsFetchable() {
        assertTrue(isFetchableUrl("https://example.com/berita"))
        assertFalse(isFetchableUrl("http://example.com/berita"))
        assertFalse(isFetchableUrl("bukan tautan"))
        assertFalse(isFetchableUrl(""))
    }

    @Test
    fun articleExtractionDropsMenusScriptsAndStyleButKeepsTheBody() {
        val html = """
            <html><head><title>Judul Berita</title></head>
            <body>
              <nav>Beranda | Berita | Olahraga</nav>
              <script>trackVisit();</script>
              <style>.x{color:red}</style>
              <article>
                <h1>Judul Berita</h1>
                <p>Paragraf pertama berisi inti berita.</p>
                <p>Paragraf kedua melengkapi ceritanya.</p>
              </article>
              <footer>Hak cipta 2026</footer>
            </body></html>
        """.trimIndent()
        val article = fitArticle(html, "https://contoh.id/berita/1", budget = 10_000)
        assertEquals("Judul Berita", article.name)
        assertTrue(article.text.contains("inti berita"))
        assertTrue(article.text.contains("melengkapi ceritanya"))
        assertFalse(article.text.contains("Beranda"))
        assertFalse(article.text.contains("trackVisit"))
        assertFalse(article.text.contains("Hak cipta"))
        assertFalse(article.truncated)
    }

    @Test
    fun aPageWithNoRealTextIsRefusedInsteadOfGuessed() {
        val html = "<html><head><title>Kosong</title></head><body><div id=\"app\"></div></body></html>"
        val error = runCatching { fitArticle(html, "https://contoh.id/app", budget = 1000) }.exceptionOrNull()
        assertTrue(error is IllegalArgumentException)
    }

    @Test
    fun longArticleIsTruncatedLikeAnAttachedFile() {
        val paragraph = "Kalimat berita yang agak panjang supaya lebih dari satu baris terisi. "
        val html = "<html><body><article>${"<p>$paragraph</p>".repeat(50)}</article></body></html>"
        val article = fitArticle(html, "https://contoh.id/panjang", budget = 200)
        assertTrue(article.truncated)
        // The whole article is kept (read in stages later), not cut to the budget here.
        assertTrue(article.text.length > 200)
    }

    @Test
    fun googleNewsUrlEncodesTheTopicAndAsksForIndonesian() {
        val url = googleNewsSearchUrl("harga emas hari ini")
        assertTrue(url.startsWith("https://news.google.com/rss/search?q=harga+emas+hari+ini"))
        assertTrue(url.contains("hl=id-ID"))
    }

    @Test
    fun rssItemsAreReadInOrderWithTheirSource() {
        val xml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <rss version="2.0"><channel>
              <item>
                <title>Berita pertama</title>
                <link>https://contoh.id/1</link>
                <pubDate>Fri, 01 Jan 2027 08:00:00 GMT</pubDate>
                <source url="https://contoh.id">Contoh Media</source>
              </item>
              <item>
                <title>Berita kedua</title>
                <link>https://contoh.id/2</link>
                <pubDate>Fri, 01 Jan 2027 09:00:00 GMT</pubDate>
                <source url="https://lain.id">Media Lain</source>
              </item>
            </channel></rss>
        """.trimIndent()
        val items = parseRssItems(xml)
        assertEquals(2, items.size)
        assertEquals(NewsItem("Berita pertama", "https://contoh.id/1", "Contoh Media", "Fri, 01 Jan 2027 08:00:00 GMT"), items[0])
        assertEquals("Berita kedua", items[1].title)
    }

    @Test
    fun rssWithNoItemsIsAnEmptyListNotAnError() {
        assertTrue(parseRssItems("<rss><channel></channel></rss>").isEmpty())
    }

    @Test
    fun newsSearchTopicIsFoundInAFewPhrasings() {
        assertEquals("pajak terkini", newsSearchTopic("carikan berita pajak terkini"))
        assertEquals("Lionel Messi", newsSearchTopic("carikan berita tentang Lionel Messi"))
        assertEquals("gempa hari ini", newsSearchTopic("cari berita gempa hari ini"))
        assertEquals("ekonomi", newsSearchTopic("CARI KABAR TENTANG ekonomi"))
        assertEquals("harga emas", newsSearchTopic("cariin berita harga emas?"))
    }

    @Test
    fun anOrdinaryQuestionIsNotTakenAsANewsSearch() {
        assertNull(newsSearchTopic("apa kabar hari ini"))
        assertNull(newsSearchTopic("ringkas berita yang baru saja saya baca"))
        assertNull(newsSearchTopic(""))
    }

    @Test
    fun aSearchCommandWithItsOwnTopicIsFoundEvenOutsideNews() {
        assertEquals(
            "siapa pelatih timnas inggris",
            newsSearchTopic("cari siapa pelatih timnas inggris di internet", previousQuestion = "lupakan"),
        )
        assertEquals("cuaca jakarta", newsSearchTopic("carikan cuaca jakarta di google"))
    }

    @Test
    fun aBareSearchCommandFallsBackToThePreviousQuestion() {
        assertEquals(
            "siapa pelatih timnas sepakbola inggris sekarang",
            newsSearchTopic("cari di internet", previousQuestion = "siapa pelatih timnas sepakbola inggris sekarang"),
        )
        assertEquals("itu tadi", newsSearchTopic("coba cari itu di google", previousQuestion = "itu tadi"))
        assertNull(newsSearchTopic("cari di internet", previousQuestion = null))
        assertNull(newsSearchTopic("cari di internet", previousQuestion = "  "))
    }
}
