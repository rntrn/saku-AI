package com.ald.sakuai.domain

import com.ald.sakuai.domain.model.ChatMessage
import com.ald.sakuai.domain.model.isNightHour
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RedesignLogicTest {
    @Test
    fun transcriptKeepsTurnsAndLeavesFileTextOut() {
        val messages = listOf(
            ChatMessage(chatId = 1, fromUser = true, text = "Ringkas ini", attachment = "isi file panjang", attachmentName = "laporan.pdf"),
            ChatMessage(chatId = 1, fromUser = false, text = "Hasilnya \$2 \\times 3\$.", reasoning = "pikiran"),
        )
        val text = transcriptText("Judul", messages)
        assertEquals("Judul\n\nAnda:\n[laporan.pdf]\nRingkas ini\n\nSaku AI:\nHasilnya 2 × 3.\n", text)
    }

    @Test
    fun searchTreatsPercentAndUnderscoreAsText() {
        assertEquals("%naik 50\\%%", likePattern(" naik 50% "))
        assertEquals("%nama\\_file%", likePattern("nama_file"))
    }

    @Test
    fun clockThemeIsDarkFromSixInTheEveningToSixInTheMorning() {
        assertTrue(isNightHour(18))
        assertTrue(isNightHour(0))
        assertTrue(isNightHour(5))
        assertFalse(isNightHour(6))
        assertFalse(isNightHour(17))
    }
}
