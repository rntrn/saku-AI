package com.ald.sakuai.data.chat

import android.content.Context
import android.net.Uri
import com.ald.sakuai.domain.BackupMessage
import com.ald.sakuai.domain.decodeBackup
import com.ald.sakuai.domain.encodeBackup
import com.ald.sakuai.domain.planRestore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Writes all conversations to a file the user picked (on the phone, or in Drive through Android's
 * own file picker) and reads them back. Nothing leaves the phone unless the user picks such a place.
 */
@Singleton
class ChatBackup @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dao: ChatDao,
) {
    /** Returns how many conversations were written. */
    suspend fun write(uri: Uri): Int = withContext(Dispatchers.IO) {
        val messages = dao.all().map { it.toBackup() }
        val text = encodeBackup(messages, System.currentTimeMillis())
        val out = requireNotNull(context.contentResolver.openOutputStream(uri, "wt")) { "File tidak bisa ditulis." }
        out.use { it.write(text.encodeToByteArray()) }
        messages.distinctBy { it.chatId }.size
    }

    /** Adds the conversations from [uri] that are not on the phone yet; returns how many were added. */
    suspend fun restore(uri: Uri, firstFreeChatId: Long): Int = withContext(Dispatchers.IO) {
        val input = requireNotNull(context.contentResolver.openInputStream(uri)) { "File tidak bisa dibuka." }
        // Read in pieces (InputStream.readNBytes needs Android 13) and stop early on a huge file.
        val bytes = input.use { stream ->
            val buffer = java.io.ByteArrayOutputStream()
            val chunk = ByteArray(64 * 1024)
            while (true) {
                val read = stream.read(chunk)
                if (read < 0) break
                buffer.write(chunk, 0, read)
                require(buffer.size() <= MAX_BYTES) { "File terlalu besar untuk cadangan Saku AI." }
            }
            buffer.toByteArray()
        }
        val backup = decodeBackup(bytes.decodeToString())
        val existing = dao.all().map { it.toBackup() }
        val firstFree = maxOf(firstFreeChatId, (existing.maxOfOrNull { it.chatId } ?: 0L) + 1)
        val added = planRestore(backup.messages, existing, firstFree)
        if (added.isNotEmpty()) dao.insertAll(added.map { it.toEntity() })
        added.distinctBy { it.chatId }.size
    }

    private fun MessageEntity.toBackup() =
        BackupMessage(chatId, fromUser, text, reasoning, createdAt, attachment, attachmentName)

    private fun BackupMessage.toEntity() = MessageEntity(
        chatId = chatId,
        fromUser = fromUser,
        text = text,
        reasoning = reasoning,
        createdAt = createdAt,
        attachment = attachment,
        attachmentName = attachmentName,
    )

    private companion object {
        /** Far above any real history; stops a wrong, huge file from filling memory. */
        const val MAX_BYTES = 64 * 1024 * 1024
    }
}
