package com.ald.sakuai.domain

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** One stored message, as written to a backup file. */
@Serializable
data class BackupMessage(
    val chatId: Long,
    val fromUser: Boolean,
    val text: String,
    val reasoning: String = "",
    val createdAt: Long,
    val attachment: String = "",
    val attachmentName: String = "",
)

@Serializable
data class BackupFile(
    val format: String = FORMAT,
    val version: Int = VERSION,
    val exportedAt: Long,
    val messages: List<BackupMessage>,
) {
    companion object {
        const val FORMAT = "saku-ai-backup"
        const val VERSION = 1
    }
}

private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

fun encodeBackup(messages: List<BackupMessage>, now: Long): String =
    json.encodeToString(BackupFile.serializer(), BackupFile(exportedAt = now, messages = messages))

/** Throws [IllegalArgumentException] with a message for the user when [text] is not a Saku AI backup. */
fun decodeBackup(text: String): BackupFile {
    val file = try {
        json.decodeFromString(BackupFile.serializer(), text)
    } catch (e: SerializationException) {
        throw IllegalArgumentException("File ini bukan cadangan Saku AI.", e)
    } catch (e: IllegalArgumentException) {
        throw IllegalArgumentException("File ini bukan cadangan Saku AI.", e)
    }
    require(file.format == BackupFile.FORMAT) { "File ini bukan cadangan Saku AI." }
    require(file.version <= BackupFile.VERSION) { "Cadangan ini dari versi Saku AI yang lebih baru. Perbarui aplikasi dulu." }
    return file
}

/**
 * The backed-up messages that are new to this phone, moved to chat ids from [firstFreeChatId] up so
 * they never mix with existing chats. A chat counts as already here when its first message is
 * (same time, same sender, same text), so restoring the same file twice adds nothing.
 */
fun planRestore(backup: List<BackupMessage>, existing: List<BackupMessage>, firstFreeChatId: Long): List<BackupMessage> {
    fun key(first: BackupMessage) = Triple(first.createdAt, first.fromUser, first.text)
    val here = existing.groupBy { it.chatId }.values.map { key(it.first()) }.toSet()
    var next = firstFreeChatId
    return backup.groupBy { it.chatId }.values
        .filter { key(it.first()) !in here }
        .flatMap { chat ->
            val id = next++
            chat.map { it.copy(chatId = id) }
        }
}
