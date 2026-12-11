package com.ald.sakuai.domain

import com.ald.sakuai.domain.model.ChatMessage

/** One turn of a conversation as it is exported: who spoke, and what they said. */
data class TranscriptEntry(val speaker: String, val text: String)

/**
 * The conversation as people read it: questions and answers with math made readable.
 * Attached file text and the model's thinking stay out; only the attachment's name is noted.
 */
fun transcript(messages: List<ChatMessage>): List<TranscriptEntry> = messages.map {
    val note = if (it.fromUser && it.attachmentName.isNotEmpty()) "[${it.attachmentName}]\n" else ""
    val body = if (it.fromUser) it.text else plainMath(it.text)
    TranscriptEntry(if (it.fromUser) "Anda" else "Saku AI", (note + body).trim())
}

/** The whole conversation as plain text, for sharing to another app. */
fun transcriptText(title: String, messages: List<ChatMessage>): String = buildString {
    append(title).append("\n\n")
    transcript(messages).forEach { append(it.speaker).append(":\n").append(it.text).append("\n\n") }
}.trimEnd() + "\n"
