package com.ald.sakuai.domain.model

data class ChatMessage(
    val id: Long = 0,
    val chatId: Long,
    val fromUser: Boolean,
    val text: String,
    /** The model's thinking, shown apart from the answer and never sent back to it. */
    val reasoning: String = "",
)
