package com.ald.sakuai.engine

import org.junit.Assert.assertEquals
import org.junit.Test

class EngineHelpersTest {
    @Test
    fun charactersSplitAcrossTokensAreJoined() {
        val text = "Halo é 漢 😀"
        val stream = Utf8Stream()
        val result = text.encodeToByteArray().joinToString("") { stream.append(byteArrayOf(it)) }
        assertEquals(text, result)
    }

    @Test
    fun incompleteCharacterIsHeldBack() {
        val bytes = "😀".encodeToByteArray()
        val stream = Utf8Stream()
        assertEquals("", stream.append(bytes.copyOfRange(0, 3)))
        assertEquals("😀", stream.append(bytes.copyOfRange(3, 4)))
    }

    @Test
    fun threadsFollowFastCores() {
        val pova = List(6) { 2_000_000L } + List(2) { 2_400_000L }
        assertEquals(2, CpuThreads.recommended(pova, 8))
        val flagship = List(4) { 1_800_000L } + List(3) { 2_800_000L } + 3_300_000L
        assertEquals(4, CpuThreads.recommended(flagship, 8))
        assertEquals(4, CpuThreads.recommended(emptyList(), 8))
        assertEquals(4, CpuThreads.recommended(List(8) { 2_000_000L }, 8))
    }
}
