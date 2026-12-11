package com.ald.sakuai.domain.usecase

import com.ald.sakuai.domain.ChatStore
import com.ald.sakuai.domain.Document
import com.ald.sakuai.domain.promptWith
import com.ald.sakuai.domain.Heat
import com.ald.sakuai.domain.ThinkSplitter
import com.ald.sakuai.domain.model.ChatMessage
import com.ald.sakuai.engine.ChatTurn
import com.ald.sakuai.engine.GenerationOptions
import com.ald.sakuai.engine.GenerationEvent
import com.ald.sakuai.engine.GenerationStats
import com.ald.sakuai.engine.LlmEngine
import javax.inject.Inject
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext

sealed interface AnswerUpdate {
    /** The user's message is stored. */
    data class Sent(val message: ChatMessage) : AnswerUpdate
    data class Reading(val promptTokens: Int, val readTokensPerSecond: Double) : AnswerUpdate
    data class Writing(val reasoning: String, val answer: String, val tokens: Int) : AnswerUpdate
    data class HeatChanged(val heat: Heat) : AnswerUpdate
    /** [message] is null when nothing was written, for example after an early Stop. */
    data class Finished(val message: ChatMessage?, val stats: GenerationStats) : AnswerUpdate
}

/** Stores the question, asks the model with the recent history, and stores the answer. */
class SendMessage @Inject constructor(
    private val store: ChatStore,
    private val engine: LlmEngine,
) {
    /**
     * With [photo] the model answers about that one image only, without the earlier history;
     * the photo itself is not stored, so later questions no longer see it.
     */
    operator fun invoke(
        chatId: Long,
        text: String,
        options: GenerationOptions,
        document: Document? = null,
        photo: ByteArray? = null,
    ): Flow<AnswerUpdate> = flow {
        val question = ChatMessage(
            chatId = chatId,
            fromUser = true,
            text = text,
            attachment = document?.text.orEmpty(),
            attachmentName = if (photo != null) PHOTO_LABEL else document?.name.orEmpty(),
        )
        emit(AnswerUpdate.Sent(store.save(question)))

        var splitter = ThinkSplitter("", "", thinking = false)
        var tokens = 0
        var saved = false
        suspend fun saveAnswer(): ChatMessage? {
            if (saved) return null
            saved = true
            splitter.finish()
            if (splitter.answer.isEmpty() && splitter.reasoning.isEmpty()) return null
            return store.save(
                ChatMessage(chatId = chatId, fromUser = false, text = splitter.answer, reasoning = splitter.reasoning),
            )
        }

        try {
            val events = if (photo != null) {
                engine.describeImage(photo, text.ifBlank { DEFAULT_PHOTO_PROMPT }, options)
            } else {
                engine.generate(turns(store.messages(chatId)), options)
            }
            events.collect { event ->
                when (event) {
                    is GenerationEvent.PromptRead -> {
                        splitter = ThinkSplitter(event.thinkStart, event.thinkEnd, event.startsThinking)
                        val speed = if (event.seconds > 0) event.tokens / event.seconds else 0.0
                        emit(AnswerUpdate.Reading(event.tokens, speed))
                    }
                    is GenerationEvent.Token -> {
                        splitter.append(event.text)
                        tokens++
                        emit(AnswerUpdate.Writing(splitter.reasoning, splitter.answer, tokens))
                    }
                    is GenerationEvent.HeatChanged -> emit(AnswerUpdate.HeatChanged(event.heat))
                    is GenerationEvent.Done -> emit(AnswerUpdate.Finished(saveAnswer(), event.stats))
                }
            }
        } finally {
            // Keep what was written even if the screen was closed or the engine failed.
            withContext(NonCancellable) { saveAnswer() }
        }
    }

    private fun turns(messages: List<ChatMessage>): List<ChatTurn> {
        // Chat templates expect user and assistant to alternate; a failed answer leaves two questions in a row.
        val turns = mutableListOf<ChatTurn>()
        for (message in messages) {
            val text = if (message.attachment.isBlank()) {
                message.text
            } else {
                promptWith(Document(message.attachmentName, message.attachment, truncated = false), message.text)
            }
            if (text.isBlank()) continue
            val last = turns.lastOrNull()
            if (last != null && last.fromUser == message.fromUser) {
                turns[turns.lastIndex] = last.copy(text = last.text + "\n\n" + text)
            } else {
                turns += ChatTurn(message.fromUser, text)
            }
        }
        return turns.dropWhile { !it.fromUser }
    }

    companion object {
        /** Shown on the question bubble instead of a file name. */
        const val PHOTO_LABEL = "Foto"
        const val DEFAULT_PHOTO_PROMPT = "Jelaskan isi foto ini dalam Bahasa Indonesia."
    }
}
