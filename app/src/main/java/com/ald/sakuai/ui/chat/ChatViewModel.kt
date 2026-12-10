package com.ald.sakuai.ui.chat

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class ChatMessage(val fromUser: Boolean, val text: String, val code: String? = null, val language: String = "")

data class ChatState(
    val messages: List<ChatMessage>,
    val draft: String = "",
    val think: Boolean = false,
    /** True while an answer is being written. */
    val running: Boolean = false,
)

/** Fase 1: sample conversation only. The engine is wired in Fase 2 and 3. */
@HiltViewModel
class ChatViewModel @Inject constructor() : ViewModel() {

    private val _state = MutableStateFlow(
        ChatState(
            messages = listOf(
                ChatMessage(true, "Buatkan fungsi Python untuk cek bilangan prima"),
                ChatMessage(
                    fromUser = false,
                    text = "Ini versi sederhana yang cukup cepat, hanya mengecek pembagi sampai akar n:",
                    language = "python",
                    code = """
                        def is_prime(n: int) -> bool:
                            if n < 2:
                                return False
                            i = 2
                            while i * i <= n:
                                if n % i == 0:
                                    return False
                                i += 1
                            return True
                    """.trimIndent(),
                ),
            ),
            running = true,
        ),
    )
    val state = _state.asStateFlow()

    fun setDraft(text: String) = _state.update { it.copy(draft = text) }

    fun toggleThink() = _state.update { it.copy(think = !it.think) }

    fun newChat() = _state.update { ChatState(emptyList(), think = it.think) }

    fun onRunButton() = _state.update {
        when {
            it.running -> it.copy(running = false)
            it.draft.isBlank() -> it
            else -> it.copy(
                draft = "",
                messages = it.messages +
                    ChatMessage(true, it.draft.trim()) +
                    ChatMessage(false, "Mesin AI belum dipasang. Jawaban asli mulai tersedia di Fase 2."),
            )
        }
    }
}
