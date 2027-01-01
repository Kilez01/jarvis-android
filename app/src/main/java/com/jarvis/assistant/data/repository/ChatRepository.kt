package com.jarvis.assistant.data.repository

import android.content.Context
import com.jarvis.assistant.data.local.JarvisDatabase
import com.jarvis.assistant.data.local.MessageEntity
import com.jarvis.assistant.data.remote.*
import com.jarvis.assistant.domain.model.Message
import com.jarvis.assistant.wifi.WifiNetworkInfo
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class ChatRepository(context: Context) {

    private val dao = JarvisDatabase.get(context).messageDao()

    @Volatile
    private var api: JarvisApi? = null

    @Volatile
    private var baseUrl: String = "http://127.0.0.1:8000"

    fun setBaseUrl(url: String) {
        baseUrl = url.trimEnd('/')
        api = null
    }

    fun getBaseUrl(): String = baseUrl

    private fun buildApi(): JarvisApi {
        api?.let { return it }
        val created = Retrofit.Builder()
            .baseUrl(baseUrl + "/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(JarvisApi::class.java)
        api = created
        return created
    }

    fun messages(conversationId: Long = 1): Flow<List<Message>> =
        dao.messagesFor(conversationId).map { list ->
            list.map {
                Message(it.id, it.conversationId, it.role, it.content, it.timestamp)
            }
        }

    suspend fun saveMessage(role: String, content: String, conversationId: Long = 1) {
        dao.insert(MessageEntity(
            conversationId = conversationId,
            role = role,
            content = content,
            timestamp = System.currentTimeMillis()
        ))
    }

    suspend fun clearAll() { dao.clearAll() }

    suspend fun health(): Result<String> = runCatching {
        val r = buildApi().health()
        "online - ${r.service} v${r.version}"
    }

    suspend fun sendToServer(userMessage: String): Result<String> = runCatching {
        val resp = buildApi().chat(ChatRequestDto(message = userMessage, history = emptyList()))
        resp.reply
    }

    suspend fun sendWifiScan(networks: List<WifiNetworkInfo>): Result<String> = runCatching {
        val dto = WifiScanReportDto(
            networks = networks.map {
                WifiNetworkDto(it.ssid, it.bssid, it.security, it.level, it.frequency, it.wpsEnabled)
            },
            permission_granted = true,
            location_enabled = true
        )
        buildApi().sendWifiScan(dto).reply
    }

    suspend fun analyzeWifi(net: WifiNetworkInfo): Result<String> = runCatching {
        val dto = WifiAnalyzeDto(
            ssid = net.ssid,
            security = net.security,
            level = net.level,
            frequency = net.frequency,
            wps_enabled = net.wpsEnabled
        )
        buildApi().analyzeWifi(dto).reply
    }
}
