package com.ald.sakuai.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class V14LogicTest {
    @Test
    fun quickActionWrapsTypedTextAndReplacesAnEarlierChip() {
        val once = applyQuickAction(QuickAction.SUMMARIZE, "Teks panjang saya", hasDocument = false, hasPhotos = false)
        assertEquals("Ringkas teks berikut dalam poin-poin singkat:\n\nTeks panjang saya", once)
        val twice = applyQuickAction(QuickAction.FIX, once, hasDocument = false, hasPhotos = false)
        assertTrue(twice.startsWith("Perbaiki ejaan"))
        assertTrue(twice.endsWith("\n\nTeks panjang saya"))
        assertFalse(twice.contains("Ringkas"))
    }

    @Test
    fun quickActionOnEmptyBoxIsAboutTheAttachment() {
        assertEquals(
            "Ringkas isi dokumen ini dalam poin-poin singkat.",
            applyQuickAction(QuickAction.SUMMARIZE, "", hasDocument = true, hasPhotos = false),
        )
        assertEquals(
            "Jelaskan foto ini secara rinci.",
            applyQuickAction(QuickAction.DESCRIBE_PHOTO, "", hasDocument = false, hasPhotos = true),
        )
        // A second tap on another chip still leaves a single instruction.
        val photo = applyQuickAction(QuickAction.DESCRIBE_PHOTO, "", hasDocument = false, hasPhotos = true)
        assertEquals(
            "Terjemahkan teks di foto ini ke bahasa Inggris (bila sudah bahasa Inggris, terjemahkan ke bahasa Indonesia).",
            applyQuickAction(QuickAction.TRANSLATE, photo, hasDocument = false, hasPhotos = true),
        )
        assertTrue(QuickAction.DESCRIBE_PHOTO in quickActions(hasPhotos = true))
        assertFalse(QuickAction.DESCRIBE_PHOTO in quickActions(hasPhotos = false))
    }

    @Test
    fun snippetMarksTheMatchIgnoringCase() {
        val text = "Awal kalimat yang cukup panjang sekali.\nLalu ada kata Jakarta di tengah, dan masih berlanjut lagi sampai akhir."
        val snippet = snippetAround(text, "jakarta", radius = 10)!!
        assertEquals("Jakarta", snippet.text.substring(snippet.matchStart, snippet.matchEnd))
        assertTrue(snippet.text.startsWith("…"))
        assertTrue(snippet.text.endsWith("…"))
        assertFalse(snippet.text.contains("\n"))
        assertNull(snippetAround(text, "Bandung"))
    }

    @Test
    fun historyRangeCountsBackFromNow() {
        val day = 24L * 60 * 60 * 1000
        val now = 100 * day
        assertTrue(HistoryRange.ALL.includes(0, now))
        assertTrue(HistoryRange.WEEK.includes(now - 6 * day, now))
        assertFalse(HistoryRange.WEEK.includes(now - 8 * day, now))
        assertTrue(HistoryRange.MONTH.includes(now - 8 * day, now))
    }

    @Test
    fun backupRoundTripsAndRestoringTwiceAddsNothing() {
        val messages = listOf(
            BackupMessage(chatId = 3, fromUser = true, text = "Halo \"kutip\"", createdAt = 10, attachment = "isi", attachmentName = "a.pdf"),
            BackupMessage(chatId = 3, fromUser = false, text = "Hai", reasoning = "pikir", createdAt = 11),
            BackupMessage(chatId = 7, fromUser = true, text = "Kedua", createdAt = 20),
        )
        val file = decodeBackup(encodeBackup(messages, now = 99))
        assertEquals(messages, file.messages)

        val existing = listOf(BackupMessage(chatId = 1, fromUser = true, text = "Kedua", createdAt = 20))
        val added = planRestore(file.messages, existing, firstFreeChatId = 5)
        // Chat 7 is already on the phone (same first message); chat 3 moves to the first free id.
        assertEquals(listOf(5L, 5L), added.map { it.chatId })
        assertEquals(listOf("Halo \"kutip\"", "Hai"), added.map { it.text })

        assertTrue(planRestore(file.messages, existing + added, firstFreeChatId = 6).isEmpty())
    }

    @Test(expected = IllegalArgumentException::class)
    fun aFileThatIsNotABackupIsRefused() {
        decodeBackup("{\"halo\": 1}")
    }

    @Test
    fun strippingLeavesOrdinaryTextAlone() {
        assertEquals("Ringkasnya begini", stripInstruction("Ringkasnya begini"))
    }
}
