package com.ald.sakuai.engine

import com.ald.sakuai.domain.Heat
import kotlinx.coroutines.flow.Flow

data class GenerationStats(
    val promptTokens: Int,
    val promptSeconds: Double,
    val generatedTokens: Int,
    val generateSeconds: Double,
) {
    val readTokensPerSecond get() = if (promptSeconds > 0) promptTokens / promptSeconds else 0.0
    val writeTokensPerSecond get() = if (generateSeconds > 0) generatedTokens / generateSeconds else 0.0
}

/** One message of the conversation sent to the model. */
data class ChatTurn(val fromUser: Boolean, val text: String)

sealed interface GenerationEvent {
    /** The prompt has been read; the answer starts next. The tags mark the model's thinking. */
    data class PromptRead(
        val tokens: Int,
        val seconds: Double,
        val thinkStart: String,
        val thinkEnd: String,
        val startsThinking: Boolean,
    ) : GenerationEvent

    data class Token(val text: String) : GenerationEvent

    /** The phone's temperature changed how fast the answer is written. */
    data class HeatChanged(val heat: Heat) : GenerationEvent
    data class Done(val stats: GenerationStats) : GenerationEvent
}

/** What it takes to have a model in memory; changing any of it means loading again. */
data class ModelConfig(
    val path: String,
    val threads: Int,
    val contextSize: Int = 4096,
    /** The model's vision encoder, if one is installed next to it; null disables "describe this photo". */
    val mmprojPath: String? = null,
)

data class GenerationOptions(
    val think: Boolean = false,
    val maxTokens: Int = 256,
    val temperature: Float = 0.7f,
    /** Asked every few seconds while writing. */
    val heat: () -> Heat = { Heat.NORMAL },
)

/** The only door to native code. */
interface LlmEngine {
    /** The model in memory, or null. */
    val loaded: ModelConfig?

    /** True once a photo can be described with the model in memory (its vision encoder loaded alongside it). */
    val visionReady: Boolean

    /** Replaces any model already loaded. Throws if the file cannot be loaded. */
    suspend fun load(config: ModelConfig)

    /**
     * Writes the next assistant message for [turns]. Old turns are dropped if they no longer fit.
     * The flow ends with [GenerationEvent.Done], also after [stop].
     */
    fun generate(turns: List<ChatTurn>, options: GenerationOptions = GenerationOptions()): Flow<GenerationEvent>

    /**
     * Answers [prompt] about [images] (JPEG): the photos, one question, no conversation history
     * (the model cannot look at earlier photos again once a new message starts).
     * The flow ends with [GenerationEvent.Done], also after [stop].
     */
    fun describeImage(images: List<ByteArray>, prompt: String, options: GenerationOptions = GenerationOptions()): Flow<GenerationEvent>

    /** Safe to call from any thread. */
    fun stop()

    fun unload()
}
