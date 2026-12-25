package de.entencenter.tv.ui.assistant

import androidx.hilt.lifecycle.HiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import javax.inject.Inject
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

object AssistantUseCase {
    private var enabled = true
    private val history = mutableListOf<String>()

    fun isEnabled(): Boolean = enabled

    fun setEnabled(newEnabled: Boolean) {
        enabled = newEnabled
    }

    fun clearHistory() {
        history.clear()
    }

    fun sendMessage(text: String): String {
        history.add(text)
        return "Enten-Assistent: Ich habe deine Nachricht erhalten: $text"
    }
}

data class AssistantUiState(
    val messages: List<AssistantMessage> = emptyList(),
    val draft: String = "",
    val isLoading: Boolean = false,
    val error: String? = null,
    val isEnabled: Boolean = true,
    val isListening: Boolean = false
)

sealed class AssistantMessage {
    abstract val id: String

    data class User(
        val text: String,
        override val id: String = UUID.randomUUID().toString(),
        val timestamp: Long = System.currentTimeMillis()
    ) : AssistantMessage()

    data class Assistant(
        val text: String,
        override val id: String = UUID.randomUUID().toString(),
        val timestamp: Long = System.currentTimeMillis()
    ) : AssistantMessage()

    data class Error(
        val message: String,
        override val id: String = UUID.randomUUID().toString(),
        val timestamp: Long = System.currentTimeMillis()
    ) : AssistantMessage()
}

@HiltViewModel
class AssistantViewModel @Inject constructor() : ViewModel() {

    private val assistantUseCase = AssistantUseCase

    private val _uiState = MutableStateFlow(
        AssistantUiState(isEnabled = assistantUseCase.isEnabled())
    )
    val uiState: StateFlow<AssistantUiState> = _uiState.asStateFlow()

    fun onDraftChanged(text: String) {
        _uiState.update { it.copy(draft = text, error = null) }
    }

    fun sendMessage() {
        val state = _uiState.value
        val text = state.draft.trim()
        if (text.isEmpty() || state.isLoading) return
        if (!state.isEnabled) {
            _uiState.update { it.copy(error = "Der Enten-Assistent ist deaktiviert.") }
            return
        }

        val userMessage = AssistantMessage.User(text)
        _uiState.update { it.copy(
            messages = it.messages + userMessage,
            draft = "",
            isLoading = true,
            error = null
        )}

        viewModelScope.launch {
            try {
                val reply = assistantUseCase.sendMessage(text)
                _uiState.update { it.copy(
                    messages = it.messages + AssistantMessage.Assistant(reply),
                    isLoading = false
                )}
            } catch (e: Exception) {
                _uiState.update { it.copy(
                    messages = it.messages + AssistantMessage.Error(e.message ?: "Unbekannter Fehler."),
                    isLoading = false
                )}
            }
        }
    }

    fun toggleEnabled() {
        val newEnabled = !_uiState.value.isEnabled
        assistantUseCase.setEnabled(newEnabled)
        _uiState.update { it.copy(isEnabled = newEnabled, error = null) }
    }

    fun clearChat() {
        assistantUseCase.clearHistory()
        _uiState.update { it.copy(messages = emptyList(), error = null) }
    }

    fun startVoiceInput() {
        if (_uiState.value.isEnabled && !_uiState.value.isListening) {
            _uiState.update { it.copy(isListening = true, error = null) }
        }
    }

    fun stopVoiceInput() {
        _uiState.update { it.copy(isListening = false) }
    }

    fun onVoiceResult(text: String) {
        _uiState.update { it.copy(isListening = false, draft = text) }
        if (text.isNotBlank()) {
            sendMessage()
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopVoiceInput()
    }
}
