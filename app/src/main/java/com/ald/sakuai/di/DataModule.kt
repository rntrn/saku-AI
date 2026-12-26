package com.ald.sakuai.di

import android.content.Context
import androidx.room.Room
import com.ald.sakuai.data.chat.ChatDao
import com.ald.sakuai.data.chat.ChatDatabase
import com.ald.sakuai.data.chat.ChatRepository
import com.ald.sakuai.data.chat.MIGRATION_1_2
import com.ald.sakuai.data.chat.MIGRATION_2_3
import com.ald.sakuai.domain.ChatStore
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class DataModule {
    @Binds
    abstract fun chatStore(implementation: ChatRepository): ChatStore

    companion object {
        @Provides
        @Singleton
        fun database(@ApplicationContext context: Context): ChatDatabase =
            Room.databaseBuilder(context, ChatDatabase::class.java, "chats.db")
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                .build()

        @Provides
        fun chatDao(database: ChatDatabase): ChatDao = database.chatDao()
    }
}
