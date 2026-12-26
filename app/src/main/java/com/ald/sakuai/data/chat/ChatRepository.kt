package com.ald.sakuai.data.chat

import com.ald.sakuai.domain.ChatStore
import com.ald.sakuai.domain.likePattern
import com.ald.sakuai.domain.model.ChatMessage
import com.ald.sakuai.domain.model.ChatSummary
import javax.inject.Inject

class ChatRepository @Inject constructor(private val dao: ChatDao) : ChatStore {
    override suspend fun messages(chatId: Long): List<ChatMessage> =
        dao.messages(chatId).map {
            ChatMessage(it.id, it.chatId, it.fromUser, it.text, it.reasoning, it.attachment, it.attachmentName)
        }

    override suspend fun latestChatId(): Long? = dao.latestChatId()

    override suspend fun summaries(): List<ChatSummary> {
        val favorites = dao.favoriteChatIds().toSet()
        return dao.summaries().map {
            ChatSummary(it.chatId, it.preview, it.previewAttachment, it.updatedAt, it.messageCount, it.chatId in favorites)
        }
    }

    override suspend fun delete(chatId: Long) = dao.delete(chatId)

    override suspend fun setFavorite(chatId: Long, favorite: Boolean) = dao.setFavorite(ChatFlagEntity(chatId, favorite))

    override suspend fun searchChats(query: String): Map<Long, String> {
        if (query.isBlank()) return emptyMap()
        val found = LinkedHashMap<Long, String>()
        for (row in dao.messagesMatching(likePattern(query))) found.putIfAbsent(row.chatId, row.text)
        return found
    }

    override suspend fun save(message: ChatMessage): ChatMessage {
        val entity = MessageEntity(
            chatId = message.chatId,
            fromUser = message.fromUser,
            text = message.text,
            reasoning = message.reasoning,
            createdAt = System.currentTimeMillis(),
            attachment = message.attachment,
            attachmentName = message.attachmentName,
        )
        return message.copy(id = dao.insert(entity))
    }
}
