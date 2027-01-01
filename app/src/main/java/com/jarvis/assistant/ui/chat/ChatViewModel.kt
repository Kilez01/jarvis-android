package com.jarvis.assistant.ui.chat

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.jarvis.assistant.data.repository.ChatRepository
import com.jarvis.assistant.domain.model.Message
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ChatUiState(
    val messages: List<Message> = emptyList(),
    val isSending: Boolean = false,
    val error: String? = null,
    val serverStatus: String = "desconhecido"
)

class ChatViewModel(app: Application) : AndroidViewModel(app) {

    private val repository = ChatRepository(app)

    private val _state = MutableStateFlow(ChatUiState())
    val state: StateFlow<ChatUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            repository.messages().collect { msgs ->
                _state.value = _state.value.copy(messages = msgs)
            }
        }
    }

    fun setServerUrl(url: String) {
        repository.setBaseUrl(url)
    }

    fun getServerUrl(): String = repository.getBaseUrl()

    fun sendMessage(text: String) {
        if (text.isBlank() || _state.value.isSending) return
        viewModelScope.launch {
            _state.value = _state.value.copy(isSending = true, error = null)
            repository.saveMessage("user", text)
            val result = repository.sendToServer(text)
            result.onSuccess { reply ->
                repository.saveMessage("assistant", reply)
                _state.value = _state.value.copy(isSending = false)
            }.onFailure { err ->
                _state.value = _state.value.copy(
                    isSending = false,
                    error = "Erro ao contatar o JARVIS: ${err.message ?: "desconhecido"}"
                )
            }
        }
    }

    fun clearHistory() {
        viewModelScope.launch { repository.clearAll() }
    }

    fun testHealth() {
        viewModelScope.launch {
            repository.health().onSuccess { status ->
                _state.value = _state.value.copy(serverStatus = status, error = null)
            }.onFailure { err ->
                _state.value = _state.value.copy(
                    serverStatus = "offline",
                    error = "Falha ao conectar: ${err.message}"
                )
            }
        }
    }
}
