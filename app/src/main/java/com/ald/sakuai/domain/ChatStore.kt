package com.ald.sakuai.domain

import com.ald.sakuai.domain.model.ChatMessage

/** Where conversations are kept. */
interface ChatStore {
    suspend fun messages(chatId: Long): List<ChatMessage>

    /** The newest conversation, or null if there is none. */
    suspend fun latestChatId(): Long?

    suspend fun save(message: ChatMessage): ChatMessage
}
