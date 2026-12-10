package com.ald.sakuai.di

import com.ald.sakuai.engine.LlamaEngine
import com.ald.sakuai.engine.LlmEngine
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class EngineModule {
    @Binds
    abstract fun engine(implementation: LlamaEngine): LlmEngine
}
