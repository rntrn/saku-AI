package com.ald.sakuai.data

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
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
            started.language = Locale.forLanguageTag("id-ID")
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
        val clean = text.take(MAX_CHARS)
        if (clean.isBlank()) return
        engine { it.speak(clean, TextToSpeech.QUEUE_FLUSH, null, "saku") }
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
    }
}
