package com.ald.sakuai.engine

import kotlinx.coroutines.flow.Flow

data class Token(val text: String)

/** The only door to native code. Implemented on top of llama.cpp in Fase 2. */
interface LlmEngine {
    suspend fun load(path: String, threads: Int)
    fun generate(prompt: String): Flow<Token>
    fun stop()
}
