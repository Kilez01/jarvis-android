package com.jarvis.assistant.data.remote

data class WifiNetworkDto(
    val ssid: String,
    val bssid: String = "",
    val security: String,
    val level: Int,
    val frequency: Int = 0,
    val wps_enabled: Boolean = false
)

data class WifiScanReportDto(
    val networks: List<WifiNetworkDto>,
    val permission_granted: Boolean = true,
    val location_enabled: Boolean = true
)

data class WifiAnalyzeDto(
    val ssid: String,
    val security: String,
    val level: Int,
    val frequency: Int = 0,
    val wps_enabled: Boolean = false
)

data class WifiReplyDto(
    val reply: String,
    val networks: List<WifiNetworkDto>? = null
)
