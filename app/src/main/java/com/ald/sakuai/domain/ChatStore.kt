package com.ald.sakuai.domain

import com.ald.sakuai.domain.model.ChatMessage
import com.ald.sakuai.domain.model.ChatSummary

/** Where conversations are kept. */
interface ChatStore {
    suspend fun messages(chatId: Long): List<ChatMessage>

    /** The newest conversation, or null if there is none. */
    suspend fun latestChatId(): Long?

    suspend fun save(message: ChatMessage): ChatMessage

    /** Newest conversation first. */
    suspend fun summaries(): List<ChatSummary>

    suspend fun delete(chatId: Long)

    suspend fun setFavorite(chatId: Long, favorite: Boolean)

    /**
     * Conversations with a message (question or answer) that contains [query], any letter case,
     * each with the text of its first such message.
     */
    suspend fun searchChats(query: String): Map<Long, String>
}

/** Escapes % and _ so a search for "50%" means the text "50%", not "50 then anything". */
fun likePattern(query: String): String =
    "%" + query.trim().replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%"
