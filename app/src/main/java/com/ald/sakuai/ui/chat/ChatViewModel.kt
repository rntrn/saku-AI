package com.ald.sakuai.ui.chat

import android.net.Uri
import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ald.sakuai.data.ChatExporter
import com.ald.sakuai.data.chat.ChatBackup
import com.ald.sakuai.data.WebReader
import com.ald.sakuai.data.ReminderScheduler
import com.ald.sakuai.domain.reminderFrom
import com.ald.sakuai.domain.NewsItem
import com.ald.sakuai.domain.newsSearchTopic
import com.ald.sakuai.domain.QuickAction
import com.ald.sakuai.domain.applyQuickAction
import com.ald.sakuai.data.model.CatalogRepository
import com.ald.sakuai.data.model.LocalModels
import com.ald.sakuai.data.DocumentReader
import com.ald.sakuai.data.PhotoReader
import com.ald.sakuai.data.Heard
import com.ald.sakuai.data.Speaker
import com.ald.sakuai.data.SpeechInput
import com.ald.sakuai.data.settings.DeviceOverrides
import com.ald.sakuai.data.settings.SettingsRepository
import com.ald.sakuai.device.DeviceStats
import com.ald.sakuai.domain.ChatStore
import com.ald.sakuai.domain.Document
import com.ald.sakuai.domain.chunkText
import com.ald.sakuai.domain.cutToFit
import com.ald.sakuai.domain.documentBudget
import com.ald.sakuai.domain.Heat
import com.ald.sakuai.domain.heatOf
import com.ald.sakuai.domain.ThinkSplitter
import com.ald.sakuai.domain.model.ChatMessage
import com.ald.sakuai.domain.model.ChatSummary
import com.ald.sakuai.domain.model.Settings
import com.ald.sakuai.domain.usecase.AnswerUpdate
import com.ald.sakuai.domain.usecase.SendMessage
import com.ald.sakuai.engine.ChatTurn
import com.ald.sakuai.engine.CpuThreads
import com.ald.sakuai.engine.GenerationEvent
import com.ald.sakuai.engine.GenerationOptions
import com.ald.sakuai.engine.LlmEngine
import com.ald.sakuai.engine.ModelConfig
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.File
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** The answer being written. */
data class Streaming(val reasoning: String = "", val answer: String = "", val status: String)

/** A photo waiting to be sent, already shrunk to JPEG. Not a data class: compared by identity. */
class Photo(val jpeg: ByteArray)

/** Null means not measured yet. */
data class LiveStats(
    val readTokensPerSecond: Double? = null,
    val writeTokensPerSecond: Double? = null,
    val ramGb: Double? = null,
    val celsius: Double? = null,
)

data class ChatState(
    val messages: List<ChatMessage> = emptyList(),
    /** A file waiting to be sent with the next message. */
    val document: Document? = null,
    /** Photos waiting to be sent (at most [SendMessage.MAX_PHOTOS]); never together with [document]. */
    val photos: List<Photo> = emptyList(),
    /** The active model can describe photos (its vision part is on the phone). */
    val photoSupported: Boolean = false,
    val reading: Boolean = false,
    /** Words heard so far, shown live while the mic is on; null when it is off. */
    val listening: String? = null,
    val speaking: Boolean = false,
    val readAloud: Boolean = false,
    /** Hands-free: what is heard is sent, the answer is read out, then the mic opens again. */
    val voiceMode: Boolean = false,
    /** A PDF is being written. */
    val exporting: Boolean = false,
    /** Fetching a web page or news search is on in Pengaturan. */
    val webBrowsingEnabled: Boolean = false,
    /**
     * Set once when the user's own typed message looked like a news search (e.g. "carikan berita
     * pajak terkini"); the screen opens "Cari berita" with this topic, then clears it.
     */
    val autoNewsTopic: String? = null,
    val speechOfflineOnly: Boolean = true,
    /** Null when no model file has been chosen yet. */
    val modelName: String? = null,
    val draft: String = "",
    val think: Boolean = false,
    val streaming: Streaming? = null,
    val stats: LiveStats = LiveStats(),
    val error: String? = null,
) {
    val running: Boolean get() = streaming != null
}

fun decimal(value: Double): String = String.format(Locale.forLanguageTag("id-ID"), "%.1f", value)

@HiltViewModel
class ChatViewModel @Inject constructor(
    private val store: ChatStore,
    private val sendMessage: SendMessage,
    private val engine: LlmEngine,
    private val models: LocalModels,
    private val device: DeviceStats,
    private val settings: SettingsRepository,
    private val overrides: DeviceOverrides,
    private val documents: DocumentReader,
    private val photoReader: PhotoReader,
    private val catalog: CatalogRepository,
    private val speech: SpeechInput,
    private val speaker: Speaker,
    private val exporter: ChatExporter,
    private val backup: ChatBackup,
    private val webReader: WebReader,
    private val reminders: ReminderScheduler,
) : ViewModel() {

    private var listenJob: Job? = null

    private val _state = MutableStateFlow(ChatState())
    val state = _state.asStateFlow()

    private var chatId = 1L
    /** The highest chat id ever used, so "Chat baru" never reuses one from history. */
    private var maxChatId = 0L
    private var job: Job? = null

    /** True once the engine is reading or writing, so Stop must go to the engine. */
    private var generating = false

    private val history = viewModelScope.launch {
        maxChatId = store.latestChatId() ?: 1L
        chatId = maxChatId
        val messages = store.messages(chatId)
        _state.update { it.copy(messages = messages) }
    }

    private val _chatHistory = MutableStateFlow<List<ChatSummary>>(emptyList())
    val chatHistory = _chatHistory.asStateFlow()

    fun loadHistory() {
        searchHistory("")
        viewModelScope.launch { _chatHistory.update { store.summaries() } }
    }

    private val _historyQuery = MutableStateFlow("")
    val historyQuery = _historyQuery.asStateFlow()

    /** Conversations that contain the search text, with the matching message; null while nothing is searched. */
    private val _historyMatches = MutableStateFlow<Map<Long, String>?>(null)
    val historyMatches = _historyMatches.asStateFlow()
    private var searchJob: Job? = null

    fun searchHistory(query: String) {
        _historyQuery.value = query
        searchJob?.cancel()
        if (query.isBlank()) {
            _historyMatches.value = null
            return
        }
        searchJob = viewModelScope.launch {
            delay(250) // wait for the typing to pause
            _historyMatches.value = store.searchChats(query)
        }
    }

    fun shareText() {
        val messages = _state.value.messages
        if (messages.isNotEmpty()) runCatching { exporter.shareText(messages) }
    }

    fun sharePdf() {
        val messages = _state.value.messages
        if (messages.isEmpty() || _state.value.exporting) return
        _state.update { it.copy(exporting = true, error = null) }
        viewModelScope.launch {
            try {
                exporter.sharePdf(messages)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(error = "PDF tidak bisa dibuat: ${e.message ?: "kesalahan tak dikenal"}") }
            } finally {
                _state.update { it.copy(exporting = false) }
            }
        }
    }

    /** What happened to the last backup or restore, for the settings screen; null when nothing yet. */
    private val _backupStatus = MutableStateFlow<String?>(null)
    val backupStatus = _backupStatus.asStateFlow()
    private var backupJob: Job? = null

    fun writeBackup(uri: Uri) {
        if (backupJob?.isActive == true) return
        _backupStatus.value = "Menyimpan cadangan…"
        backupJob = viewModelScope.launch {
            _backupStatus.value = try {
                val chats = backup.write(uri)
                "Tersimpan: $chats percakapan."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                "Gagal menyimpan: ${e.message ?: "kesalahan tak dikenal"}"
            }
        }
    }

    fun restoreBackup(uri: Uri) {
        if (backupJob?.isActive == true) return
        _backupStatus.value = "Memulihkan…"
        backupJob = viewModelScope.launch {
            _backupStatus.value = try {
                history.join()
                // Past the chat on screen too, which may be new and not stored yet.
                val added = backup.restore(uri, firstFreeChatId = maxOf(maxChatId, chatId) + 1)
                maxChatId = maxOf(maxChatId, store.latestChatId() ?: 0L)
                if (added == 0) "Semua percakapan di cadangan ini sudah ada." else "Dipulihkan: $added percakapan."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                "Gagal memulihkan: ${e.message ?: "kesalahan tak dikenal"}"
            }
        }
    }

    /** Fills the message box with a ready instruction; nothing is sent until the user taps send. */
    fun quickAction(action: QuickAction) = _state.update {
        it.copy(draft = applyQuickAction(action, it.draft, it.document != null, it.photos.isNotEmpty()))
    }

    /** Unsent text per conversation, so switching chats does not lose what was being typed. */
    private val drafts = mutableMapOf<Long, String>()

    private fun keepDraft() {
        val draft = _state.value.draft
        if (draft.isBlank()) drafts.remove(chatId) else drafts[chatId] = draft
    }

    /** Turns hands-free talking on or off. On starts listening right away. */
    fun toggleVoiceMode() {
        if (_state.value.voiceMode) {
            _state.update { it.copy(voiceMode = false) }
            listenJob?.cancel()
            speaker.stop()
            return
        }
        _state.update { it.copy(voiceMode = true) }
        if (!_state.value.running && listenJob?.isActive != true) toggleListening()
    }

    /** In voice mode: reads the answer out, then opens the mic for the next question. */
    private fun speakThenListen(answer: String) {
        viewModelScope.launch {
            speaker.say(answer)
            // The voice can take a moment to start (the first time it also loads).
            var waited = 0
            while (!speaker.speaking && waited < SPEECH_START_TIMEOUT_MS) {
                delay(100)
                waited += 100
            }
            while (speaker.speaking) delay(200)
            val state = _state.value
            if (state.voiceMode && !state.running && listenJob?.isActive != true) toggleListening()
        }
    }

    /** Opens a past conversation; a chat currently being answered is left running underneath. */
    fun openChat(id: Long) {
        if (id == chatId) return
        listenJob?.cancel()
        keepDraft()
        chatId = id
        if (id > maxChatId) maxChatId = id
        val draft = drafts.remove(id).orEmpty()
        viewModelScope.launch {
            val messages = store.messages(chatId)
            _state.update { it.copy(messages = messages, draft = draft, document = null, photos = emptyList(), error = null) }
        }
    }

    fun deleteChat(id: Long) {
        viewModelScope.launch {
            store.delete(id)
            drafts.remove(id)
            _chatHistory.update { list -> list.filterNot { it.chatId == id } }
            if (id == chatId && !_state.value.running) {
                maxChatId++
                chatId = maxChatId
                _state.update { it.copy(messages = emptyList(), draft = "", document = null, photos = emptyList(), error = null) }
            }
        }
    }

    /** A reply answered locally (no model call), e.g. a reminder confirmation. */
    private fun saveLocalExchange(question: String, answer: String) {
        viewModelScope.launch {
            val saved = store.save(ChatMessage(chatId = chatId, fromUser = true, text = question))
            val reply = store.save(ChatMessage(chatId = chatId, fromUser = false, text = answer))
            _state.update { it.copy(messages = it.messages + saved + reply, draft = "", error = null) }
        }
    }

    fun toggleFavorite(id: Long) {
        viewModelScope.launch {
            val favorite = _chatHistory.value.firstOrNull { it.chatId == id }?.favorite?.not() ?: true
            store.setFavorite(id, favorite)
            _chatHistory.update { list -> list.map { if (it.chatId == id) it.copy(favorite = favorite) else it } }
        }
    }

    /** Call when the screen appears: the model may have been changed elsewhere. */
    fun refresh() {
        val chosen = settings.settings.value
        val active = models.active()
        _state.update {
            it.copy(
                modelName = active?.nameWithoutExtension,
                photoSupported = active?.let(::mmprojFor) != null,
                stats = withDevice(it.stats),
                readAloud = chosen.readAloud,
                speechOfflineOnly = !chosen.onlineSpeech,
                webBrowsingEnabled = chosen.webBrowsing,
            )
        }
    }

    /** Fetches a page's text and attaches it like a file, so the model can be asked about it. */
    fun attachUrl(url: String) {
        if (_state.value.reading || _state.value.running) return
        _state.update { it.copy(reading = true, error = null) }
        viewModelScope.launch {
            try {
                val budget = documentBudget(settings.settings.value.contextSize, ANSWER_TOKENS)
                val document = webReader.readArticle(url, budget)
                _state.update { it.copy(document = document, photos = emptyList()) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(error = e.message ?: "Halaman tidak bisa dibaca.") }
            } finally {
                _state.update { it.copy(reading = false) }
            }
        }
    }

    /** What a news search found, or null before any search; [newsSearching] while one is in flight. */
    private val _newsResults = MutableStateFlow<List<NewsItem>?>(null)
    val newsResults = _newsResults.asStateFlow()
    private val _newsSearching = MutableStateFlow(false)
    val newsSearching = _newsSearching.asStateFlow()
    private val _newsError = MutableStateFlow<String?>(null)
    val newsError = _newsError.asStateFlow()
    private var newsJob: Job? = null

    fun searchNews(topic: String) {
        newsJob?.cancel()
        _newsError.value = null
        _newsSearching.value = true
        newsJob = viewModelScope.launch {
            try {
                _newsResults.value = webReader.searchNews(topic)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _newsError.value = e.message ?: "Pencarian gagal."
            } finally {
                _newsSearching.value = false
            }
        }
    }

    fun clearNewsResults() {
        newsJob?.cancel()
        _newsResults.value = null
        _newsError.value = null
    }

    /** Fetches the chosen headline's page, same as pasting its link. */
    fun openNewsItem(item: NewsItem) = attachUrl(item.link)

    /** Marks an automatic news search as handled, so the dialog does not reopen on its own again. */
    fun clearAutoNewsTopic() = _state.update { it.copy(autoNewsTopic = null) }

    fun toggleListening() {
        if (listenJob?.isActive == true) {
            listenJob?.cancel()
            return
        }
        if (_state.value.running) return
        _state.update { it.copy(listening = "", error = null) }
        listenJob = viewModelScope.launch {
            try {
                var tries = 0
                while (true) {
                    var heardWords = false
                    val voiceMode = _state.value.voiceMode
                    speech.listen("id-ID", allowOnline = settings.settings.value.onlineSpeech, patient = voiceMode).collect { heard ->
                        when (heard) {
                            is Heard.Partial -> _state.update { it.copy(listening = heard.text) }
                            is Heard.Final -> {
                                heardWords = heard.text.isNotBlank()
                                _state.update {
                                    val said = (it.draft + " " + heard.text).trim()
                                    it.copy(draft = said, listening = null)
                                }
                                // Hands-free: no tap needed to send what was just said.
                                if (_state.value.voiceMode && heardWords) onRunButton()
                            }
                        }
                    }
                    // Hands-free and nothing was said: listen again a few times before giving up.
                    if (heardWords || !_state.value.voiceMode || _state.value.running || tries >= SILENT_RETRIES) break
                    tries++
                    _state.update { it.copy(listening = "") }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(error = e.message ?: "Suara tidak terbaca.") }
            } finally {
                _state.update { it.copy(listening = null) }
            }
        }
    }

    fun stopSpeaking() = speaker.stop()

    fun setDraft(text: String) = _state.update { it.copy(draft = text) }

    fun attach(uri: Uri) {
        if (_state.value.reading || _state.value.running) return
        _state.update { it.copy(reading = true, error = null) }
        viewModelScope.launch {
            try {
                val budget = documentBudget(settings.settings.value.contextSize, ANSWER_TOKENS)
                val document = documents.read(uri, budget)
                _state.update { it.copy(document = document, photos = emptyList()) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(error = e.message ?: "File tidak bisa dibaca.") }
            } finally {
                _state.update { it.copy(reading = false) }
            }
        }
    }

    fun removeDocument() = _state.update { it.copy(document = null) }

    /** Adds photos after those already chosen; anything past [SendMessage.MAX_PHOTOS] is left out. */
    fun attachPhotos(uris: List<Uri>) {
        if (uris.isEmpty() || _state.value.reading || _state.value.running) return
        val room = SendMessage.MAX_PHOTOS - _state.value.photos.size
        if (room <= 0) return
        _state.update { it.copy(reading = true, error = null) }
        viewModelScope.launch {
            try {
                for (uri in uris.take(room)) {
                    val photo = Photo(photoReader.read(uri))
                    _state.update { it.copy(photos = (it.photos + photo).take(SendMessage.MAX_PHOTOS), document = null) }
                }
                if (uris.size > room) {
                    _state.update { it.copy(error = "Maksimal ${SendMessage.MAX_PHOTOS} foto; sisanya tidak dilampirkan.") }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(error = e.message ?: "Foto tidak bisa dibuka.") }
            } finally {
                _state.update { it.copy(reading = false) }
            }
        }
    }

    fun removePhoto(photo: Photo) = _state.update { it.copy(photos = it.photos - photo) }

    /** The active model's vision part, if the catalog knows one and it is complete on the phone. */
    private fun mmprojFor(model: File): File? {
        val info = catalog.models.firstOrNull { it.bytes == model.length() } ?: return null
        val name = info.mmprojFile ?: return null
        return models.findCompanion(name, info.mmprojBytes)
    }

    fun toggleThink() = _state.update { it.copy(think = !it.think) }

    fun newChat() {
        if (_state.value.running || _state.value.messages.isEmpty()) return
        keepDraft()
        maxChatId++
        chatId = maxChatId
        _state.update { it.copy(messages = emptyList(), draft = "", document = null, photos = emptyList(), error = null) }
    }

    fun onRunButton() {
        if (_state.value.running) {
            stop()
            return
        }
        val text = _state.value.draft.trim()
        val document = _state.value.document
        val photos = _state.value.photos
        // The model has no clock of its own: "ingatkan aku ..." schedules a notification, not a reply.
        if (document == null && photos.isEmpty()) {
            reminderFrom(text)?.let { reminder ->
                reminders.schedule(reminder.triggerAt, reminder.label)
                val at = java.text.DateFormat.getTimeInstance(java.text.DateFormat.SHORT, java.util.Locale.forLanguageTag("id-ID"))
                    .format(java.util.Date(reminder.triggerAt))
                saveLocalExchange(text, "Oke, saya ingatkan jam $at: ${reminder.label}.")
                return
            }
        }
        // The model has no live data: a message shaped like "carikan berita X" is searched, not asked.
        if (document == null && photos.isEmpty()) {
            val previousQuestion = _state.value.messages.lastOrNull { it.fromUser }?.text
            val topic = newsSearchTopic(text, previousQuestion)
            if (topic != null) {
                if (settings.settings.value.webBrowsing) {
                    _state.update { it.copy(draft = "", error = null, autoNewsTopic = topic) }
                    searchNews(topic)
                } else {
                    _state.update {
                        it.copy(error = "Saku AI tidak bisa mencari di internet langsung. Nyalakan \"Baca halaman web\" di Pengaturan, lalu coba lagi.")
                    }
                }
                return
            }
        }
        val file = models.active()
        if ((text.isEmpty() && document == null && photos.isEmpty()) || file == null) return
        val think = _state.value.think
        _state.update {
            it.copy(draft = "", document = null, photos = emptyList(), error = null, streaming = Streaming(status = "Memuat model…"))
        }

        job = viewModelScope.launch {
            try {
                history.join()
                val chosen = settings.settings.value
                val config = ModelConfig(
                    file.absolutePath,
                    chosen.threads ?: CpuThreads.detect(),
                    chosen.contextSize,
                    mmprojPath = mmprojFor(file)?.absolutePath,
                )
                if (engine.loaded != config) engine.load(config)
                // Checked before anything is stored, so the question and photos can be given back.
                check(photos.isEmpty() || engine.visionReady) {
                    "Model ini belum bisa membaca foto. Unduh bagian fotonya di layar Model."
                }
                // From here the model is actually doing work, so Stop should interrupt it, not just cancel loading.
                generating = true
                val budget = documentBudget(chosen.contextSize, ANSWER_TOKENS)
                val effectiveDocument = if (document != null && document.truncated) {
                    digestLongDocument(document, budget, chosen) { status ->
                        _state.update { it.copy(streaming = Streaming(status = status)) }
                    }
                } else document
                val reading = when (photos.size) {
                    0 -> "Membaca pertanyaan…"
                    1 -> "Membaca foto…"
                    else -> "Membaca ${photos.size} foto…"
                }
                _state.update { it.copy(streaming = Streaming(status = reading)) }
                var firstToken = 0L
                var lastSample = 0L
                var tokens = 0
                var tokensBefore = 0
                var heat = Heat.NORMAL
                val options = GenerationOptions(
                    think = think,
                    // Thinking uses up tokens before the answer even starts.
                    maxTokens = if (think) ANSWER_TOKENS * 2 else ANSWER_TOKENS,
                    temperature = chosen.temperature,
                    heat = { heatOf(device.batteryCelsius(), chosen.heatLimit, device.thermalStatus()) },
                )
                sendMessage(chatId, text, options, effectiveDocument, photos.map(Photo::jpeg)).collect { update ->
                    when (update) {
                        is AnswerUpdate.Sent -> _state.update { it.copy(messages = it.messages + update.message) }
                        is AnswerUpdate.Reading -> _state.update {
                            it.copy(
                                streaming = Streaming(status = "Sudah membaca ${update.promptTokens} token…"),
                                stats = it.stats.copy(readTokensPerSecond = update.readTokensPerSecond),
                            )
                        }
                        is AnswerUpdate.HeatChanged -> {
                            heat = update.heat
                            // Measure the speed afresh: a pause must not count.
                            firstToken = 0L
                            tokensBefore = tokens
                            if (heat == Heat.HOT) {
                                _state.update {
                                    val shown = it.streaming ?: Streaming(status = "")
                                    it.copy(
                                        streaming = shown.copy(status = "Jeda: HP terlalu panas. Lanjut sendiri setelah dingin."),
                                        stats = withDevice(it.stats),
                                    )
                                }
                            }
                        }
                        is AnswerUpdate.Writing -> {
                            tokens = update.tokens
                            val now = SystemClock.elapsedRealtime()
                            if (firstToken == 0L) firstToken = now
                            val written = update.tokens - tokensBefore - 1
                            val speed = if (now > firstToken && written > 0) written * 1000.0 / (now - firstToken) else null
                            val sample = now - lastSample >= 1000
                            if (sample) lastSample = now
                            val verb = if (update.answer.isEmpty()) "Berpikir" else "Sedang menulis"
                            val slowed = if (heat == Heat.WARM) " · diperlambat, HP hangat" else ""
                            val detail = speed?.let { " · ${decimal(it)} tok/s" }.orEmpty() + slowed
                            _state.update {
                                val stats = it.stats.copy(writeTokensPerSecond = speed)
                                it.copy(
                                    streaming = Streaming(update.reasoning, update.answer, "$verb · ${update.tokens} token$detail"),
                                    stats = if (sample) withDevice(stats) else stats,
                                )
                            }
                        }
                        is AnswerUpdate.Finished -> {
                            val answer = update.message?.text.orEmpty()
                            if (answer.isNotBlank()) {
                                if (_state.value.voiceMode) {
                                    speakThenListen(answer)
                                } else if (_state.value.readAloud) {
                                    speaker.say(answer)
                                }
                            }
                            // The file size is how many GB of weights one token reads.
                            val speed = update.stats.writeTokensPerSecond
                            if (update.stats.generatedTokens >= MEASURE_AFTER && speed > 0) {
                                overrides.saveMeasured(speed * file.length() / 1e9)
                            }
                            _state.update {
                            it.copy(
                                messages = update.message?.let { answer -> it.messages + answer } ?: it.messages,
                                streaming = null,
                                stats = withDevice(it.stats.copy(writeTokensPerSecond = speed)),
                            )
                            }
                        }
                    }
                }
            } catch (e: CancellationException) {
                if (!generating) _state.update { it.copy(draft = text, document = document, photos = photos) }
                throw e
            } catch (e: Exception) {
                val messages = store.messages(chatId)
                _state.update {
                    // If the model did not even load, the question is still unsent: give it back.
                    val unsent = !generating
                    it.copy(
                        messages = messages,
                        draft = if (unsent) text else it.draft,
                        document = if (unsent) document else it.document,
                        photos = if (unsent) photos else it.photos,
                        error = e.message ?: "Terjadi kesalahan.",
                    )
                }
            } finally {
                generating = false
                _state.update { it.copy(streaming = null) }
            }
        }
    }

    override fun onCleared() {
        engine.unload()
        speaker.shutdown()
    }

    private fun stop() {
        if (generating) {
            engine.stop()
        } else {
            // Still loading: the load finishes, then nothing is asked. Give the question back.
            job?.cancel()
        }
    }

    /**
     * A document too long for one pass is read bit by bit: each piece is summarised on its own
     * (so none of it is skipped), then the summaries are folded into one digest that does fit —
     * which is used as the document for the real answer, in place of [document]'s full text.
     */
    private suspend fun digestLongDocument(
        document: Document,
        budget: Int,
        chosen: Settings,
        onProgress: (String) -> Unit,
    ): Document {
        val chunks = chunkText(document.text, (budget * 0.8).toInt().coerceAtLeast(500))
        val summaryOptions = GenerationOptions(
            maxTokens = CHUNK_SUMMARY_TOKENS,
            temperature = chosen.temperature,
            // A multi-minute job on many chunks is exactly when the phone has time to overheat.
            heat = { heatOf(device.batteryCelsius(), chosen.heatLimit, device.thermalStatus()) },
        )
        val summaries = chunks.mapIndexed { index, chunk ->
            val progress = "Membaca bagian ${index + 1} dari ${chunks.size}…"
            onProgress(progress)
            val prompt = "Ini bagian ${index + 1} dari ${chunks.size} isi file \"${document.name}\". " +
                "Catat poin-poin faktanya saja secara ringkas dalam Bahasa Indonesia, tanpa basa-basi atau " +
                "kesimpulan akhir (bagian lain akan digabung dengan ini nanti):\n\"\"\"\n$chunk\n\"\"\""
            runTurn(prompt, summaryOptions) { status -> onProgress(if (status.isEmpty()) progress else "$progress $status") }
        }
        if (chunks.size > 1) onProgress("Menggabungkan ${chunks.size} bagian…")
        val combined = summaries.mapIndexed { index, summary -> "Bagian ${index + 1}:\n$summary" }
            .joinToString("\n\n")
        // Still too big (very many chunks) is rare, but then it is the same partial-coverage the
        // model would have had anyway — just of a far richer digest instead of raw early pages.
        return Document(document.name, cutToFit(combined, budget), truncated = combined.length > budget)
    }

    /** One standalone question with no conversation history; used for the summary of each chunk. */
    private suspend fun runTurn(text: String, options: GenerationOptions, onHeat: (String) -> Unit): String {
        var splitter = ThinkSplitter("", "", thinking = false)
        engine.generate(listOf(ChatTurn(fromUser = true, text = text)), options).collect { event ->
            when (event) {
                is GenerationEvent.PromptRead -> splitter = ThinkSplitter(event.thinkStart, event.thinkEnd, event.startsThinking)
                is GenerationEvent.Token -> splitter.append(event.text)
                is GenerationEvent.HeatChanged ->
                    onHeat(if (event.heat == Heat.HOT) "· jeda, HP terlalu panas" else "")
                else -> {}
            }
        }
        splitter.finish()
        return splitter.answer
    }

    private companion object {
        /** Short answers are mostly warm-up, so they do not count as a measurement. */
        const val MEASURE_AFTER = 24
        const val ANSWER_TOKENS = 1024
        /** Short, since many of these are written per document and only their points matter. */
        const val CHUNK_SUMMARY_TOKENS = 400
        const val SPEECH_START_TIMEOUT_MS = 5000
        /** Times the mic reopens on its own in voice mode when nothing was heard. */
        const val SILENT_RETRIES = 2
    }

    private fun withDevice(stats: LiveStats) =
        stats.copy(ramGb = device.appRamGb(), celsius = device.batteryCelsius())

    init {
        // Reflects the state while an answer is being read out loud, polled rather than
        // callback-driven because Speaker is a small shared singleton, not per-chat.
        viewModelScope.launch {
            while (true) {
                delay(300)
                if (_state.value.speaking != speaker.speaking) _state.update { it.copy(speaking = speaker.speaking) }
            }
        }
    }
}
