package com.ald.sakuai.ui.bench

import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ald.sakuai.data.model.LocalModels
import com.ald.sakuai.device.DeviceStats
import com.ald.sakuai.engine.ChatTurn
import com.ald.sakuai.engine.CpuThreads
import com.ald.sakuai.engine.GenerationEvent
import com.ald.sakuai.engine.GenerationStats
import com.ald.sakuai.engine.LlmEngine
import com.ald.sakuai.engine.ModelConfig
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.File
import java.time.LocalDate
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EngineTestState(
    val files: List<File> = emptyList(),
    val selected: File? = null,
    val threads: Int = 2,
    val prompt: String = "Jelaskan apa itu bilangan prima dalam tiga kalimat.",
    val busy: Boolean = false,
    val status: String = "",
    val answer: String = "",
    /** A markdown row for docs/BENCHMARK.md. */
    val report: String? = null,
)

/** Fase 2 check: load a local GGUF file, write an answer, measure speed. */
@HiltViewModel
class EngineTestViewModel @Inject constructor(
    private val engine: LlmEngine,
    private val models: LocalModels,
    private val device: DeviceStats,
) : ViewModel() {

    private val _state = MutableStateFlow(EngineTestState(threads = CpuThreads.detect()))
    val state = _state.asStateFlow()

    private var job: Job? = null
    private var generating = false

    init {
        refresh()
    }

    /** The selected file is also the one Chat uses. */
    fun select(file: File) {
        models.setActive(file)
        _state.update { it.copy(selected = file) }
    }

    fun setPrompt(text: String) = _state.update { it.copy(prompt = text) }

    fun setThreads(threads: Int) = _state.update { it.copy(threads = threads) }

    fun import(uri: Uri) = work("Menyalin file…") {
        var lastPercent = -1L
        val file = models.import(uri) { copied, total ->
            val percent = if (total > 0) copied * 100 / total else -1
            if (percent != lastPercent) {
                lastPercent = percent
                _state.update { it.copy(status = "Menyalin file… $percent%") }
            }
        }
        refresh(file)
        _state.update { it.copy(status = "File siap.") }
    }

    fun run() {
        val file = _state.value.selected ?: return
        val threads = _state.value.threads
        val prompt = _state.value.prompt
        work("Memuat model…") {
            val started = SystemClock.elapsedRealtime()
            engine.load(ModelConfig(file.absolutePath, threads))
            val loadSeconds = (SystemClock.elapsedRealtime() - started) / 1000.0

            _state.update { it.copy(status = "Membaca pertanyaan…", answer = "", report = null) }
            var tokens = 0
            generating = true
            engine.generate(listOf(ChatTurn(true, prompt))).collect { event ->
                when (event) {
                    is GenerationEvent.PromptRead -> _state.update { it.copy(status = "Menulis…") }
                    is GenerationEvent.Token -> {
                        tokens++
                        Log.d("SakuAI", event.text)
                        _state.update { it.copy(status = "Menulis… $tokens", answer = it.answer + event.text) }
                    }
                    is GenerationEvent.HeatChanged -> Unit
                    is GenerationEvent.Done -> finish(file, threads, loadSeconds, event.stats)
                }
            }
        }
    }

    fun stop() {
        // While writing, the engine ends the answer and still reports speed.
        // Copying and loading are cancelled instead (a load finishes first, then nothing runs).
        if (generating) engine.stop() else job?.cancel()
    }

    override fun onCleared() {
        // The model stays loaded so Chat can use it; only an unfinished test answer is ended.
        if (generating) engine.stop()
    }

    private fun work(status: String, block: suspend () -> Unit) {
        if (_state.value.busy) return
        _state.update { it.copy(busy = true, status = status) }
        job = viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                _state.update { it.copy(status = "Dibatalkan.") }
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(status = e.message ?: "Terjadi kesalahan.") }
            } finally {
                generating = false
                _state.update { it.copy(busy = false) }
            }
        }
    }

    private fun refresh(select: File? = null) {
        val files = models.list()
        select?.let(models::setActive)
        _state.update { state ->
            state.copy(
                files = files,
                selected = select ?: models.active(),
            )
        }
    }

    private fun finish(file: File, threads: Int, loadSeconds: Double, stats: GenerationStats) {
        val ramGb = device.appRamGb()
        fun number(value: Double) = String.format(Locale.forLanguageTag("id-ID"), "%.1f", value)

        val summary = "Selesai: muat ${number(loadSeconds)} dtk · baca ${number(stats.readTokensPerSecond)} tok/s · " +
            "tulis ${number(stats.writeTokensPerSecond)} tok/s · ${stats.generatedTokens} token"
        val row = "| ${LocalDate.now()} | Saku AI, ${Build.MODEL}, $threads thread | ${file.name} | " +
            "${number(stats.readTokensPerSecond)} | ${number(stats.writeTokensPerSecond)} | " +
            "${number(ramGb)} GB | ${device.batteryCelsius()?.let { "${number(it)} °C (baterai)" } ?: "-"} |"
        Log.i("SakuAI", row)
        _state.update { it.copy(status = summary, report = row) }
    }
}
