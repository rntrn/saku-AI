package com.ald.sakuai.data.chat

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/** One row per chat that has ever been starred, so most chats need no row at all. */
@Entity(tableName = "chat_flags")
data class ChatFlagEntity(@PrimaryKey val chatId: Long, val favorite: Boolean)

@Entity(tableName = "messages")
data class MessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val chatId: Long,
    val fromUser: Boolean,
    val text: String,
    val reasoning: String,
    val createdAt: Long,
    val attachment: String = "",
    val attachmentName: String = "",
)

@Dao
interface ChatDao {
    @Query("SELECT * FROM messages WHERE chatId = :chatId ORDER BY id")
    suspend fun messages(chatId: Long): List<MessageEntity>

    @Query("SELECT MAX(chatId) FROM messages")
    suspend fun latestChatId(): Long?

    @Insert
    suspend fun insert(message: MessageEntity): Long

    @Query(
        """
        SELECT chatId,
               (SELECT text FROM messages m2 WHERE m2.chatId = m1.chatId ORDER BY m2.id LIMIT 1) AS preview,
               (SELECT attachmentName FROM messages m2 WHERE m2.chatId = m1.chatId ORDER BY m2.id LIMIT 1) AS previewAttachment,
               MAX(createdAt) AS updatedAt,
               COUNT(*) AS messageCount
        FROM messages m1
        GROUP BY chatId
        ORDER BY updatedAt DESC
        """,
    )
    suspend fun summaries(): List<ChatSummaryRow>

    /** SQLite's LIKE ignores letter case for A–Z, which covers Indonesian and English. */
    @Query("SELECT chatId, text FROM messages WHERE text LIKE :pattern ESCAPE '\\' ORDER BY id")
    suspend fun messagesMatching(pattern: String): List<MatchRow>

    /** Everything, for a backup. */
    @Query("SELECT * FROM messages ORDER BY id")
    suspend fun all(): List<MessageEntity>

    /** One transaction: a restore either lands whole or not at all. */
    @Insert
    suspend fun insertAll(messages: List<MessageEntity>)

    @Query("DELETE FROM messages WHERE chatId = :chatId")
    suspend fun delete(chatId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun setFavorite(flag: ChatFlagEntity)

    @Query("SELECT chatId FROM chat_flags WHERE favorite = 1")
    suspend fun favoriteChatIds(): List<Long>
}

data class MatchRow(val chatId: Long, val text: String)

/** Shape of the grouped query above; not a table of its own. */
data class ChatSummaryRow(
    val chatId: Long,
    val preview: String,
    val previewAttachment: String,
    val updatedAt: Long,
    val messageCount: Int,
)

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE messages ADD COLUMN attachment TEXT NOT NULL DEFAULT ''")
        connection.execSQL("ALTER TABLE messages ADD COLUMN attachmentName TEXT NOT NULL DEFAULT ''")
    }
}

val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("CREATE TABLE IF NOT EXISTS chat_flags (chatId INTEGER NOT NULL PRIMARY KEY, favorite INTEGER NOT NULL)")
    }
}

@Database(entities = [MessageEntity::class, ChatFlagEntity::class], version = 3, exportSchema = false)
abstract class ChatDatabase : RoomDatabase() {
    abstract fun chatDao(): ChatDao
}
