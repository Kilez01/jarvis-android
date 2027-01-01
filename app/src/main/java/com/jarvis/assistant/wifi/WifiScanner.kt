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

    // Basta ter UMA das permissões relevantes para tentar escanear (varia por fabricante)
    fun hasAnyPermission(context: Context): Boolean {
        val nearby = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.NEARBY_WIFI_DEVICES) == PackageManager.PERMISSION_GRANTED
        } else false
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        return nearby || fine
    }

    fun missingPermissions(context: Context): Array<String> {
        return requiredPermissions().filter {
            ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
        }.toTypedArray()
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
        if (!hasAnyPermission(context)) {
            return@withContext WifiScanResult.PermissionDenied(
                "Preciso de permissão de Dispositivos Próximos ou Localização para escanear redes Wi-Fi."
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

        if (!isLocationEnabled(context)) {
            return@withContext WifiScanResult.LocationDisabled(
                "Ative a Localização (GPS) do aparelho para eu listar as redes Wi-Fi."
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

        if (networks.isEmpty()) {
            return@withContext WifiScanResult.Error(
                "O Android não retornou SSIDs. Verifique se:\n• Wi-Fi está ligado\n• Localização está ativada\n• Permissão 'Dispositivos próximos' está concedida nas Configurações do app"
            )
        }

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
