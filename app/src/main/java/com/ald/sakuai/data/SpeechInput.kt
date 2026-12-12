package com.ald.sakuai.data

import android.content.Context
import android.content.Intent
import android.os.Build
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn

sealed interface Heard {
    /** Words so far; they can still change. */
    data class Partial(val text: String) : Heard
    data class Final(val text: String) : Heard
}

/**
 * Turns speech into text with Android's own recognizer.
 * On-device recognition is preferred, because Saku AI is an offline app.
 */
@Singleton
class SpeechInput @Inject constructor(@ApplicationContext private val context: Context) {

    /** True when the phone can recognize speech without sending the recording anywhere. */
    fun worksOffline(): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            SpeechRecognizer.isOnDeviceRecognitionAvailable(context)

    fun worksOnline(): Boolean = SpeechRecognizer.isRecognitionAvailable(context)

    /**
     * [allowOnline] sends the recording to the phone's speech service when on-device is missing.
     * [patient] asks the recognizer to wait for a longer pause before the sentence counts as finished;
     * some phones ignore the request.
     */
    fun listen(language: String, allowOnline: Boolean, patient: Boolean = false): Flow<Heard> = callbackFlow {
        val offline = worksOffline()
        if (!offline && !allowOnline) {
            close(
                IllegalStateException(
                    "HP ini belum bisa mengenali suara tanpa internet. " +
                        "Aktifkan \"Izinkan suara online\" di Pengaturan bila tidak keberatan rekaman dikirim ke layanan HP.",
                ),
            )
            return@callbackFlow
        }
        check(offline || worksOnline()) { "HP ini tidak punya pengenal suara." }

        val recognizer = if (offline) {
            SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
        } else {
            SpeechRecognizer.createSpeechRecognizer(context)
        }
        recognizer.setRecognitionListener(object : RecognitionListener {
            private fun first(results: android.os.Bundle?) =
                results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()

            override fun onPartialResults(partialResults: android.os.Bundle?) {
                first(partialResults).takeIf { it.isNotBlank() }?.let { trySend(Heard.Partial(it)) }
            }

            override fun onResults(results: android.os.Bundle?) {
                trySend(Heard.Final(first(results)))
                close()
            }

            override fun onError(error: Int) {
                close(message(error))
            }

            override fun onReadyForSpeech(params: android.os.Bundle?) = Unit
            override fun onBeginningOfSpeech() = Unit
            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit
            override fun onEndOfSpeech() = Unit
            override fun onEvent(eventType: Int, params: android.os.Bundle?) = Unit
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, language)
            .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            .putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
        if (patient) {
            intent.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, PATIENT_SILENCE_MS)
                .putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, PATIENT_SILENCE_MS)
        }
        recognizer.startListening(intent)

        awaitClose {
            recognizer.stopListening()
            recognizer.destroy()
        }
    }.flowOn(Dispatchers.Main.immediate)

    private companion object {
        /** Long enough for a breath mid-sentence, short enough not to feel stuck. */
        const val PATIENT_SILENCE_MS = 2000L
    }

    /** Stops listening and keeps whatever was said so far. */
    private fun message(error: Int): Exception? = when (error) {
        // Silence is not a failure: the user simply stopped talking.
        SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> null
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> IllegalStateException("Izin mikrofon belum diberikan.")
        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
            IllegalStateException("Pengenal suara butuh internet di HP ini.")
        SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE, SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED ->
            IllegalStateException("Bahasa Indonesia belum diunduh untuk pengenal suara HP ini.")
        else -> IllegalStateException("Suara tidak terbaca (kode $error).")
    }
}
