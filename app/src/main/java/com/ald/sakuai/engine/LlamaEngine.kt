package com.ald.sakuai.engine

import android.app.ActivityManager
import android.content.Context
import android.os.SystemClock
import com.ald.sakuai.domain.Heat
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

@Singleton
class LlamaEngine @Inject constructor(@ApplicationContext private val context: Context) : LlmEngine {
    private val dispatcher = Dispatchers.Default.limitedParallelism(1)
    private val scope = CoroutineScope(SupervisorJob() + dispatcher)

    // Guards the native session so it is never freed while an answer is being written.
    private val mutex = Mutex()
    private var handle = 0L

    @Volatile
    override var loaded: ModelConfig? = null
        private set

    @Volatile
    override var visionReady: Boolean = false
        private set

    @Volatile
    private var stopRequested = false

    private val native by lazy {
        LlamaNative.apply { nativeInit(context.applicationInfo.nativeLibraryDir) }
    }

    override suspend fun load(config: ModelConfig) = withContext(dispatcher) {
        mutex.withLock {
            release()
            // Android kills the whole app, without an error, when a model does not fit in RAM.
            val memory = ActivityManager.MemoryInfo()
            context.getSystemService(ActivityManager::class.java).getMemoryInfo(memory)
            check(File(config.path).length() < memory.totalMem * MAX_RAM_SHARE) {
                "Model terlalu besar untuk RAM HP ini. Pilih model yang lebih kecil."
            }
            handle = native.nativeLoad(config.path, config.threads, config.contextSize)
            check(handle != 0L) { "Model gagal dimuat. File rusak, tidak didukung, atau RAM kurang." }
            loaded = config
            // A vision encoder that fails to load only turns the photo feature off; text chat still works.
            visionReady = config.mmprojPath?.let { native.nativeLoadVision(handle, it) } ?: false
        }
    }

    override fun generate(turns: List<ChatTurn>, options: GenerationOptions): Flow<GenerationEvent> = flow {
        mutex.withLock {
            check(handle != 0L) { "Belum ada model yang dimuat." }
            stopRequested = false
            native.nativeResetStop()
            val started = native.nativeStart(
                handle,
                BooleanArray(turns.size) { turns[it].fromUser },
                Array(turns.size) { turns[it].text.encodeToByteArray() },
                options.think,
                options.maxTokens,
                options.temperature,
            )
            check(started >= 0) { if (started == -2) "Pertanyaan terlalu panjang." else "Gagal membaca pertanyaan." }
            if (started == 0) streamAnswer(options)
            emitDone()
        }
    }.flowOn(dispatcher)

    override fun describeImage(images: List<ByteArray>, prompt: String, options: GenerationOptions): Flow<GenerationEvent> = flow {
        mutex.withLock {
            check(handle != 0L) { "Belum ada model yang dimuat." }
            check(visionReady) { "Model ini belum bisa membaca foto." }
            stopRequested = false
            native.nativeResetStop()
            val started = native.nativeDescribeImage(
                handle, images.toTypedArray(), prompt.encodeToByteArray(), options.maxTokens, options.temperature,
            )
            check(started >= 0) {
                when (started) {
                    -2 -> "Foto terlalu banyak untuk ukuran konteks. Kurangi foto, atau besarkan konteks di Pengaturan."
                    -5 -> "Ada foto yang tidak bisa dibaca."
                    else -> "Gagal memproses foto."
                }
            }
            streamAnswer(options)
            emitDone()
        }
    }.flowOn(dispatcher)

    /** Writes the answer token by token after the prompt has been read; shared by text and photo. */
    private suspend fun FlowCollector<GenerationEvent>.streamAnswer(options: GenerationOptions) {
        val (promptTokens, promptMs) = native.nativeStats(handle).toList()
        val (thinkStart, thinkEnd, open) = native.nativeThinking(handle)
        emit(GenerationEvent.PromptRead(promptTokens.toInt(), promptMs / 1000, thinkStart, thinkEnd, open == "1"))
        val decoder = Utf8Stream()
        val threads = checkNotNull(loaded).threads
        var heat = Heat.NORMAL
        var checkAt = 0L
        while (true) {
            if (SystemClock.elapsedRealtime() >= checkAt) {
                var next = options.heat()
                if (next != heat) emit(GenerationEvent.HeatChanged(next))
                heat = next
                while (next == Heat.HOT && !stopRequested) {
                    delay(COOLING_CHECK_MS)
                    next = options.heat()
                }
                if (next != heat) emit(GenerationEvent.HeatChanged(next))
                heat = next
                native.nativeSetThreads(handle, if (heat == Heat.NORMAL) threads else maxOf(1, threads / 2))
                checkAt = SystemClock.elapsedRealtime() + HEAT_CHECK_MS
            }
            val bytes = native.nativeNext(handle) ?: break
            val text = decoder.append(bytes)
            if (text.isNotEmpty()) emit(GenerationEvent.Token(text))
        }
    }

    private suspend fun FlowCollector<GenerationEvent>.emitDone() {
        val (promptTokens, promptMs, generated, generateMs) = native.nativeStats(handle).toList()
        emit(
            GenerationEvent.Done(
                GenerationStats(promptTokens.toInt(), promptMs / 1000, generated.toInt(), generateMs / 1000),
            ),
        )
    }

    override fun stop() {
        stopRequested = true
        if (handle != 0L) native.nativeStop()
    }

    override fun unload() {
        stop()
        scope.launch { mutex.withLock { release() } }
    }

    private fun release() {
        if (handle != 0L) native.nativeFree(handle)
        handle = 0L
        loaded = null
        visionReady = false
    }

    private companion object {
        const val MAX_RAM_SHARE = 0.65
        const val HEAT_CHECK_MS = 5_000L
        const val COOLING_CHECK_MS = 2_000L
    }
}
