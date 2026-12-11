package com.ald.sakuai.data

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.ald.sakuai.domain.plainMath
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/** Reads answers out loud with the phone's own voice. */
@Singleton
class Speaker @Inject constructor(@ApplicationContext private val context: Context) {
    private var engine: TextToSpeech? = null

    @Volatile
    private var ready = false

    /** Set while the phone is speaking, so the screen can offer to stop it. */
    @Volatile
    var speaking = false
        private set

    private fun engine(onReady: (TextToSpeech) -> Unit) {
        engine?.takeIf { ready }?.let { onReady(it); return }
        if (engine != null) return // still starting up
        engine = TextToSpeech(context) { status ->
            val started = engine ?: return@TextToSpeech
            if (status != TextToSpeech.SUCCESS) {
                engine = null
                return@TextToSpeech
            }
            started.language = INDONESIAN
            started.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) { speaking = true }
                override fun onDone(utteranceId: String?) { speaking = false }
                @Deprecated("Replaced by onError(String, Int)", ReplaceWith(""))
                override fun onError(utteranceId: String?) { speaking = false }
                override fun onStop(utteranceId: String?, interrupted: Boolean) { speaking = false }
            })
            ready = true
            onReady(started)
        }
    }

    fun say(text: String) {
        val clean = plainMath(text).take(MAX_CHARS)
        if (clean.isBlank()) return
        engine {
            // Answers follow the question's language, so the voice follows the answer.
            it.language = localeOf(clean)
            it.speak(clean, TextToSpeech.QUEUE_FLUSH, null, "saku")
        }
    }

    /** English or Indonesian, by which language's most common words the text uses more. */
    private fun localeOf(text: String): Locale {
        var indonesian = 0
        var english = 0
        for (word in text.lowercase().split(NON_LETTERS)) {
            if (word in INDONESIAN_WORDS) indonesian++ else if (word in ENGLISH_WORDS) english++
        }
        return if (english > indonesian) Locale.US else INDONESIAN
    }

    fun stop() {
        speaking = false
        engine?.stop()
    }

    fun shutdown() {
        stop()
        engine?.shutdown()
        engine = null
        ready = false
    }

    private companion object {
        /** Android refuses longer requests outright. */
        const val MAX_CHARS = 3900

        val INDONESIAN: Locale = Locale.forLanguageTag("id-ID")
        val NON_LETTERS = Regex("[^\\p{L}]+")
        val INDONESIAN_WORDS = setOf(
            "yang", "dan", "ini", "itu", "dengan", "untuk", "tidak", "adalah", "di", "ke", "dari",
            "pada", "juga", "akan", "bisa", "atau", "saya", "anda", "ada", "karena", "dalam", "sebagai",
        )
        val ENGLISH_WORDS = setOf(
            "the", "and", "is", "are", "of", "to", "with", "for", "not", "this", "that", "it",
            "in", "on", "from", "you", "can", "be", "as", "or", "was", "will",
        )
    }
}
