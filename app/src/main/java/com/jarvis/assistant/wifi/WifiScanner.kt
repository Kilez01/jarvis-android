package com.jarvis.assistant.wifi

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.wifi.WifiManager
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

data class WifiNetworkInfo(
    val ssid: String,
    val bssid: String,
    val security: String,
    val level: Int,
    val frequency: Int,
    val wpsEnabled: Boolean
)

sealed class WifiScanResult {
    data class Success(val networks: List<WifiNetworkInfo>) : WifiScanResult()
    data class PermissionDenied(val message: String) : WifiScanResult()
    data class LocationDisabled(val message: String) : WifiScanResult()
    data class Error(val message: String) : WifiScanResult()
}

object WifiScanner {

    // Android 13+ ainda precisa de FINE_LOCATION em muitos fabricantes para retornar SSID
    fun requiredPermissions(): Array<String> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(
                Manifest.permission.NEARBY_WIFI_DEVICES,
                Manifest.permission.ACCESS_FINE_LOCATION
            )
        } else {
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    fun hasAllPermissions(context: Context): Boolean {
        return requiredPermissions().all {
            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun isLocationEnabled(context: Context): Boolean {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            lm.isLocationEnabled
        } else {
            @Suppress("DEPRECATION")
            lm.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        }
    }

    suspend fun scan(context: Context): WifiScanResult = withContext(Dispatchers.IO) {
        if (!hasAllPermissions(context)) {
            return@withContext WifiScanResult.PermissionDenied(
                "Preciso de permissão de Dispositivos Próximos e Localização para escanear redes Wi-Fi."
            )
        }
        if (!isLocationEnabled(context)) {
            return@withContext WifiScanResult.LocationDisabled(
                "Ative a Localização (GPS) do aparelho nas configurações rápidas para eu poder listar as redes Wi-Fi."
            )
        }

        val wifiManager = context.applicationContext
            .getSystemService(Context.WIFI_SERVICE) as? WifiManager
            ?: return@withContext WifiScanResult.Error("Wi-Fi indisponível neste aparelho.")

        if (!wifiManager.isWifiEnabled) {
            return@withContext WifiScanResult.Error(
                "O Wi-Fi está desligado. Ligue o Wi-Fi para eu poder escanear."
            )
        }

        val scanResults = try {
            suspendCancellableCoroutine<List<android.net.wifi.ScanResult>> { cont ->
                var receiverRegistered = false
                val filter = IntentFilter(WifiManager.SCAN_RESULTS_AVAILABLE_ACTION)
                val receiver = object : BroadcastReceiver() {
                    override fun onReceive(ctx: Context?, intent: Intent?) {
                        try { context.unregisterReceiver(this) } catch (_: Exception) {}
                        val results = try { wifiManager.scanResults } catch (_: Exception) { emptyList() }
                        if (cont.isActive) cont.resume(results)
                    }
                }
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
                    } else {
                        @Suppress("UnspecifiedRegisterReceiverFlag")
                        context.registerReceiver(receiver, filter)
                    }
                    receiverRegistered = true
                } catch (_: Exception) {}

                val started = try { wifiManager.startScan() } catch (_: Exception) { false }
                if (!started) {
                    val cached = try { wifiManager.scanResults } catch (_: Exception) { emptyList() }
                    if (receiverRegistered) {
                        try { context.unregisterReceiver(receiver) } catch (_: Exception) {}
                    }
                    if (cont.isActive) cont.resume(cached)
                }
            }
        } catch (e: Exception) {
            return@withContext WifiScanResult.Error("Falha ao escanear: ${e.message}")
        }

        val networks = scanResults.mapNotNull { r ->
            val ssid = r.SSID ?: return@mapNotNull null
            if (ssid.isBlank()) return@mapNotNull null
            WifiNetworkInfo(
                ssid = ssid,
                bssid = r.BSSID ?: "",
                security = parseSecurity(r.capabilities ?: ""),
                level = r.level,
                frequency = r.frequency,
                wpsEnabled = (r.capabilities ?: "").contains("WPS", ignoreCase = true)
            )
        }.distinctBy { it.ssid }.sortedByDescending { it.level }

        WifiScanResult.Success(networks)
    }

    private fun parseSecurity(capabilities: String): String {
        val caps = capabilities.uppercase()
        return when {
            caps.contains("WPA3") -> "WPA3"
            caps.contains("WPA2") -> "WPA2"
            caps.contains("WPA") -> "WPA"
            caps.contains("WEP") -> "WEP"
            caps.contains("WPS") -> "WPS"
            else -> "ABERTA"
        }
    }
}
