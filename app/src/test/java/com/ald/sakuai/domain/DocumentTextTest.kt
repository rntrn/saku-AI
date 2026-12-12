package com.ald.sakuai.domain

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DocumentTextTest {
    @Test
    fun longFileKeepsItsWholeTextButSaysItDoesNotFit() {
        val text = (1..200).joinToString("\n") { "Baris nomor $it dengan isi secukupnya." }
        val document = fitDocument("catatan.txt", text, budget = 500)

        assertTrue(document.truncated)
        // The whole file is kept: a long document is read in stages, not cut short.
        assertEquals(text, document.text)
    }

    @Test
    fun cutToFitStopsAtALineBreak() {
        val text = (1..200).joinToString("\n") { "Baris nomor $it dengan isi secukupnya." }
        val cut = cutToFit(text, 500)

        assertTrue(cut.length <= 500)
        // Not cut in the middle of a line.
        assertTrue(cut.endsWith("."))
    }

    @Test
    fun chunkTextCoversTheWholeTextInPiecesThatFit() {
        val text = (1..200).joinToString("\n") { "Baris nomor $it dengan isi secukupnya." }
        val chunks = chunkText(text, 500)

        assertTrue(chunks.size > 1)
        assertTrue(chunks.all { it.length <= 500 })
        // Nothing is lost or reordered between chunks.
        assertEquals(text, chunks.joinToString("\n"))
    }

    @Test
    fun shortFileIsKeptWhole() {
        val document = fitDocument("a.md", "  Halo\r\n\r\n\r\n\r\ndunia  ", budget = 500)
        assertFalse(document.truncated)
        assertEquals("Halo\n\ndunia", document.text)
        assertEquals(2, document.words)
    }

    @Test
    fun emptyFileIsRefusedInsteadOfSendingNothing() {
        val error = runCatching { fitDocument("kosong.txt", "   \n\n ", budget = 500) }.exceptionOrNull()
        assertEquals("File ini tidak berisi teks yang bisa dibaca.", error?.message)
    }

    @Test
    fun wordFileGivesItsTextWithoutTags() {
        val xml = """<?xml version="1.0"?><w:document><w:body>
            |<w:p><w:r><w:t>Judul &amp; isi</w:t></w:r></w:p>
            |<w:p><w:r><w:t>Baris kedua</w:t></w:r></w:p>
            |</w:body></w:document>""".trimMargin()
        val zipped = ByteArrayOutputStream().also { out ->
            ZipOutputStream(out).use { zip ->
                zip.putNextEntry(ZipEntry("[Content_Types].xml"))
                zip.write("<Types/>".toByteArray())
                zip.putNextEntry(ZipEntry("word/document.xml"))
                zip.write(xml.toByteArray())
            }
        }

        val text = docxText(ByteArrayInputStream(zipped.toByteArray()))

        assertEquals("Judul & isi\nBaris kedua", text)
    }

    @Test
    fun budgetLeavesRoomForTheAnswer() {
        // 4K context, 1024 for the answer: well under the whole context in characters.
        assertTrue(documentBudget(4096, 1024) in 1000..10_000)
        // A tiny context still asks for something rather than zero.
        assertTrue(documentBudget(512, 1024) > 0)
    }

    @Test
    fun theModelSeesTheFileThenTheQuestion() {
        val prompt = promptWith(Document("laporan.pdf", "isi laporan", truncated = true), "Ringkas")
        assertTrue(prompt.startsWith("Isi file \"laporan.pdf\" (hanya bagian awal yang muat):"))
        assertTrue(prompt.endsWith("Ringkas"))
        assertTrue(prompt.contains("isi laporan"))
    }

    @Test
    fun noQuestionMeansSummarise() {
        assertTrue(promptWith(Document("a.txt", "x", false), "  ").endsWith("Ringkas isi file ini."))
    }
}
