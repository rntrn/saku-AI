package com.ald.sakuai.domain

import com.ald.sakuai.domain.model.ChatMessage
import com.ald.sakuai.domain.model.ChatSummary
import com.ald.sakuai.domain.usecase.AnswerUpdate
import com.ald.sakuai.domain.usecase.SendMessage
import com.ald.sakuai.engine.ChatTurn
import com.ald.sakuai.engine.GenerationEvent
import com.ald.sakuai.engine.GenerationStats
import com.ald.sakuai.engine.GenerationOptions
import com.ald.sakuai.engine.LlmEngine
import com.ald.sakuai.engine.ModelConfig
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

private class MemoryStore : ChatStore {
    val saved = mutableListOf<ChatMessage>()
    override suspend fun messages(chatId: Long) = saved.filter { it.chatId == chatId }
    override suspend fun latestChatId() = saved.maxOfOrNull { it.chatId }
    override suspend fun save(message: ChatMessage) = message.copy(id = saved.size + 1L).also { saved += it }
    override suspend fun summaries(): List<ChatSummary> = saved.groupBy { it.chatId }.map { (chatId, messages) ->
        ChatSummary(chatId, messages.first().text, messages.first().attachmentName, 0L, messages.size)
    }
    override suspend fun delete(chatId: Long) { saved.removeAll { it.chatId == chatId } }
    val favorites = mutableSetOf<Long>()
    override suspend fun setFavorite(chatId: Long, favorite: Boolean) {
        if (favorite) favorites.add(chatId) else favorites.remove(chatId)
    }
    override suspend fun searchChats(query: String) =
        saved.filter { it.text.contains(query, ignoreCase = true) }.associate { it.chatId to it.text }
}

private class FakeEngine(private val pieces: List<String>, private val thinking: Boolean = false) : LlmEngine {
    var asked: List<ChatTurn> = emptyList()
    override val loaded: ModelConfig? = null
    override val visionReady: Boolean = false
    override suspend fun load(config: ModelConfig) = Unit
    override fun generate(turns: List<ChatTurn>, options: GenerationOptions) = flow {
        asked = turns
        emit(GenerationEvent.PromptRead(10, 0.5, "<think>", "</think>", thinking))
        pieces.forEach { emit(GenerationEvent.Token(it)) }
        emit(GenerationEvent.Done(GenerationStats(10, 0.5, pieces.size, 1.0)))
    }
    override fun describeImage(images: List<ByteArray>, prompt: String, options: GenerationOptions) =
        flow<GenerationEvent> { error("not used in these tests") }
    override fun stop() = Unit
    override fun unload() = Unit
}

class ChatLogicTest {
    @Test
    fun thinkingIsSplitEvenWhenTagsArriveInPieces() {
        val splitter = ThinkSplitter("<think>", "</think>", thinking = false)
        "<think>hitung dulu</think>Jawabannya 2 < 3".forEach { splitter.append(it.toString()) }
        splitter.finish()
        assertEquals("hitung dulu", splitter.reasoning)
        assertEquals("Jawabannya 2 < 3", splitter.answer)
    }

    @Test
    fun answerCanStartInsideThinking() {
        val splitter = ThinkSplitter("<think>", "</think>", thinking = true)
        splitter.append("alasan</th")
        splitter.append("ink>\n\nHalo")
        splitter.finish()
        assertEquals("alasan", splitter.reasoning)
        assertEquals("Halo", splitter.answer)
    }

    @Test
    fun codeFencesBecomeCodeBlocksEvenWhileOpen() {
        assertEquals(
            listOf(Segment.Text("Ini:"), Segment.Code("python", "x = 1"), Segment.Text("Selesai")),
            segments("Ini:\n```python\nx = 1\n```\nSelesai"),
        )
        assertEquals(listOf(Segment.Code("", "belum tutup")), segments("```\nbelum tutup"))
    }

    @Test
    fun sendStoresBothSidesAndSendsHistory() = runBlocking {
        val store = MemoryStore()
        store.save(ChatMessage(chatId = 1, fromUser = true, text = "satu"))
        store.save(ChatMessage(chatId = 1, fromUser = false, text = "jawab satu"))
        store.save(ChatMessage(chatId = 1, fromUser = true, text = "gagal dijawab"))
        val engine = FakeEngine(listOf("Ha", "lo"))

        val updates = SendMessage(store, engine)(1, "dua", GenerationOptions()).toList()

        assertEquals(
            listOf(ChatTurn(true, "satu"), ChatTurn(false, "jawab satu"), ChatTurn(true, "gagal dijawab\n\ndua")),
            engine.asked,
        )
        assertEquals("Halo", (updates.last() as AnswerUpdate.Finished).message?.text)
        assertEquals(listOf("satu", "jawab satu", "gagal dijawab", "dua", "Halo"), store.saved.map { it.text })
    }

    @Test
    fun partialAnswerIsKeptWhenCollectionIsCancelled() = runBlocking {
        val store = MemoryStore()
        // Sent, Reading, first Writing, then the screen goes away.
        SendMessage(store, FakeEngine(listOf("sebagian", " lagi")))(1, "tanya", GenerationOptions()).take(3).toList()
        assertEquals(listOf("tanya", "sebagian"), store.saved.map { it.text })
    }
}
