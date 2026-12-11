package com.ald.sakuai.engine

/** Functions implemented in cpp/llm_bridge.cpp. Only [LlamaEngine] calls these. */
internal object LlamaNative {
    init {
        System.loadLibrary("sakuai")
    }

    external fun nativeInit(libraryDir: String)
    external fun nativeLoad(path: String, threads: Int, contextSize: Int): Long
    external fun nativeFree(handle: Long)
    /** Loads the vision encoder for "describe this photo"; false if the file is missing/invalid. */
    external fun nativeLoadVision(handle: Long, mmprojPath: String): Boolean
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
    /** One-shot "describe these photos": the photos, one question, no history. 0, or a negative error code. */
    external fun nativeDescribeImage(
        handle: Long,
        images: Array<ByteArray>,
        promptUtf8: ByteArray,
        maxTokens: Int,
        temperature: Float,
    ): Int
    external fun nativeSetThreads(handle: Long, threads: Int)
    external fun nativeThinking(handle: Long): Array<String>
    external fun nativeNext(handle: Long): ByteArray?
    external fun nativeStats(handle: Long): DoubleArray
}
