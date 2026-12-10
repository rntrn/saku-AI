package com.ald.sakuai.engine

/** Functions implemented in cpp/llm_bridge.cpp. Only [LlamaEngine] calls these. */
internal object LlamaNative {
    init {
        System.loadLibrary("sakuai")
    }

    external fun nativeInit(libraryDir: String)
    external fun nativeLoad(path: String, threads: Int, contextSize: Int): Long
    external fun nativeFree(handle: Long)
    external fun nativeResetStop()
    external fun nativeStop()
    external fun nativeStart(
        handle: Long,
        fromUser: BooleanArray,
        contents: Array<ByteArray>,
        think: Boolean,
        maxTokens: Int,
        temperature: Float,
    ): Int
    external fun nativeSetThreads(handle: Long, threads: Int)
    external fun nativeThinking(handle: Long): Array<String>
    external fun nativeNext(handle: Long): ByteArray?
    external fun nativeStats(handle: Long): DoubleArray
}
