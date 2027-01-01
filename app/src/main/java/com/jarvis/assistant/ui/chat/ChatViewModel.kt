package com.jarvis.assistant.ui.chat

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.jarvis.assistant.data.repository.ChatRepository
import com.jarvis.assistant.domain.model.Message
import com.jarvis.assistant.wifi.WifiNetworkInfo
import com.jarvis.assistant.wifi.WifiScanResult
import com.jarvis.assistant.wifi.WifiScanner
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ChatUiState(
    val messages: List<Message> = emptyList(),
    val isSending: Boolean = false,
    val error: String? = null,
    val serverStatus: String = "desconhecido",
    val lastNetworks: List<WifiNetworkInfo> = emptyList()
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

    fun setServerUrl(url: String) { repository.setBaseUrl(url) }
    fun getServerUrl(): String = repository.getBaseUrl()

    fun sendMessage(text: String) {
        if (text.isBlank() || _state.value.isSending) return
        viewModelScope.launch {
            _state.value = _state.value.copy(isSending = true, error = null)

            // Detecção de intenção Wi-Fi
            val lower = text.lowercase()
            val wantsWifiScan = (lower.contains("wi-fi") || lower.contains("wifi") || lower.contains("rede")) &&
                (lower.contains("dispon") || lower.contains("próxim") || lower.contains("proxim") ||
                 lower.contains("escan") || lower.contains("listar") || lower.contains("mostrar") ||
                 lower.contains("quais") || lower.contains("ver"))

            if (wantsWifiScan) {
                repository.saveMessage("user", text)
                handleWifiScan()
                return@launch
            }

            // Verifica se é análise de rede selecionada
            val found = _state.value.lastNetworks.firstOrNull {
                lower.contains(it.ssid.lowercase())
            }
            if (found != null && (lower.contains("analis") || lower.contains("segurança") ||
                    lower.contains("seguranca") || lower.contains("consultar") ||
                    lower.contains("sobre") || lower.contains("ver"))) {
                repository.saveMessage("user", text)
                runCatching { repository.analyzeWifi(found) }
                    .onSuccess { reply ->
                        repository.saveMessage("assistant", reply)
                        _state.value = _state.value.copy(isSending = false)
                    }
                    .onFailure { err ->
                        repository.saveMessage("assistant", "Não consegui analisar: ${err.message}")
                        _state.value = _state.value.copy(isSending = false)
                    }
                return@launch
            }

            // Chat normal
            repository.saveMessage("user", text)
            runCatching { repository.sendToServer(text) }
                .onSuccess { reply ->
                    repository.saveMessage("assistant", reply)
                    _state.value = _state.value.copy(isSending = false)
                }
                .onFailure { err ->
                    _state.value = _state.value.copy(
                        isSending = false,
                        error = "Erro ao contatar o JARVIS: ${err.message ?: "desconhecido"}"
                    )
                }
        }
    }

    fun handleWifiScan() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isSending = true, error = null)
            when (val res = WifiScanner.scan(getApplication())) {
                is WifiScanResult.Success -> {
                    if (res.networks.isEmpty()) {
                        repository.saveMessage("assistant",
                            "Não encontrei redes Wi-Fi próximas. Verifique se o Wi-Fi está ligado.")
                        _state.value = _state.value.copy(isSending = false)
                    } else {
                        _state.value = _state.value.copy(lastNetworks = res.networks)
                        runCatching { repository.sendWifiScan(res.networks) }
                            .onSuccess { reply ->
                                repository.saveMessage("assistant", reply)
                                _state.value = _state.value.copy(isSending = false)
                            }
                            .onFailure { err ->
                                val manual = buildString {
                                    append("Encontrei ${res.networks.size} redes:\n\n")
                                    res.networks.forEachIndexed { idx, n ->
                                        append("${idx + 1}. ${n.ssid} | ${n.security} | ${n.level} dBm\n")
                                    }
                                    append("\nPara analisar uma rede, diga o nome dela.")
                                }
                                repository.saveMessage("assistant", manual)
                                _state.value = _state.value.copy(isSending = false)
                            }
                    }
                }
                is WifiScanResult.PermissionDenied -> {
                    repository.saveMessage("assistant", res.message + "\n\nPeça a permissão no popup que vai aparecer.")
                    _state.value = _state.value.copy(isSending = false, error = "Permissão de Wi-Fi necessária")
                }
                is WifiScanResult.LocationDisabled -> {
                    repository.saveMessage("assistant", res.message)
                    _state.value = _state.value.copy(isSending = false)
                }
                is WifiScanResult.Error -> {
                    repository.saveMessage("assistant", res.message)
                    _state.value = _state.value.copy(isSending = false)
                }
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
