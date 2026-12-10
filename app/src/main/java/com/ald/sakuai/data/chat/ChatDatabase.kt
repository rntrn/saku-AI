package com.ald.sakuai.data.chat

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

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
}

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE messages ADD COLUMN attachment TEXT NOT NULL DEFAULT ''")
        connection.execSQL("ALTER TABLE messages ADD COLUMN attachmentName TEXT NOT NULL DEFAULT ''")
    }
}

@Database(entities = [MessageEntity::class], version = 2, exportSchema = false)
abstract class ChatDatabase : RoomDatabase() {
    abstract fun chatDao(): ChatDao
}
