package com.omniverselabs.aura_launcher.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ConnectivitySignalState(
    val wifiConnected: Boolean = false,
    val wifiLevel: Int = 0, // 0..4
    val wifiSsid: String? = null,
    val simConnected: Boolean = false,
    val simLevel: Int = 0 // 0..4
)

class ConnectivityMonitor(context: Context) {
    private val appContext = context.applicationContext
    private val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    private val wifiManager = appContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
    private val telephonyManager = appContext.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager

    private val _state = MutableStateFlow(readSnapshot())
    val state: StateFlow<ConnectivitySignalState> = _state.asStateFlow()

    private val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            _state.value = readSnapshot()
        }

        override fun onLost(network: Network) {
            _state.value = readSnapshot()
        }

        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
            _state.value = readSnapshot()
        }
    }

    @SuppressLint("MissingPermission")
    fun start() {
        _state.value = readSnapshot()
        runCatching {
            val req = NetworkRequest.Builder()
                .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                .addTransportType(NetworkCapabilities.TRANSPORT_CELLULAR)
                .build()
            cm?.registerNetworkCallback(req, callback)
        }
    }

    fun stop() {
        runCatching { cm?.unregisterNetworkCallback(callback) }
    }

    @SuppressLint("MissingPermission")
    fun refresh() {
        _state.value = readSnapshot()
    }

    @SuppressLint("MissingPermission", "DEPRECATION")
    private fun readSnapshot(): ConnectivitySignalState {
        var wifiConnected = false
        var wifiLevel = 0
        var wifiSsid: String? = null
        var simConnected = false
        var simLevel = 0
        val hasFineLocation = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        runCatching {
            val active = cm?.activeNetwork
            val activeCaps = active?.let { cm.getNetworkCapabilities(it) }
            val allNetworks = cm?.allNetworks ?: emptyArray()

            for (net in allNetworks) {
                val caps = cm?.getNetworkCapabilities(net) ?: continue
                if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
                    wifiConnected = true
                    val rssi = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && caps.signalStrength != NetworkCapabilities.SIGNAL_STRENGTH_UNSPECIFIED) {
                        caps.signalStrength
                    } else {
                        wifiManager?.connectionInfo?.rssi ?: -70
                    }
                    wifiLevel = WifiManager.calculateSignalLevel(rssi, 5).coerceIn(0, 4)
                    if (wifiSsid == null && hasFineLocation) {
                        val rawSsid = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            (caps.transportInfo as? WifiInfo)?.ssid ?: wifiManager?.connectionInfo?.ssid
                        } else {
                            wifiManager?.connectionInfo?.ssid
                        }
                        wifiSsid = normalizeSsid(rawSsid)
                    }
                }
                if (caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) {
                    simConnected = true
                }
            }
            if (activeCaps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true) {
                wifiConnected = true
                if (wifiSsid == null && hasFineLocation) {
                    val rawSsid = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        (activeCaps.transportInfo as? WifiInfo)?.ssid ?: wifiManager?.connectionInfo?.ssid
                    } else {
                        wifiManager?.connectionInfo?.ssid
                    }
                    wifiSsid = normalizeSsid(rawSsid)
                }
            }
        }

        runCatching {
            val tm = telephonyManager
            if (tm != null && tm.simState == TelephonyManager.SIM_STATE_READY) {
                val level = tm.signalStrength?.level ?: 0
                simLevel = level.coerceIn(0, 4)
                if (level > 0) simConnected = true
            }
        }

        return ConnectivitySignalState(
            wifiConnected = wifiConnected,
            wifiLevel = wifiLevel,
            wifiSsid = wifiSsid,
            simConnected = simConnected,
            simLevel = simLevel
        )
    }

    companion object {
        fun normalizeSsid(raw: String?): String? {
            if (raw.isNullOrBlank()) return null
            val trimmed = raw.trim().removeSurrounding("\"")
            return if (trimmed.isBlank() || trimmed.equals("<unknown ssid>", ignoreCase = true)) {
                null
            } else {
                trimmed
            }
        }
    }
}
