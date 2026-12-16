package com.omniverselabs.aura_launcher.data

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Calendar

enum class ContextualMode {
    NORMAL,
    AUDIO_FOCUS,
    COMMUTE_CAR,
    NIGHT_CALM
}

data class AuraContextState(
    val connectedAudioName: String? = null,
    val headsetBatteryPercent: Int? = null,
    val isCarConnected: Boolean = false,
    val activeMode: ContextualMode = ContextualMode.NORMAL
)

class ContextEngine(private val context: Context) {
    private val btManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val btAdapter: BluetoothAdapter? = btManager?.adapter

    private val _state = MutableStateFlow(AuraContextState())
    val state: StateFlow<AuraContextState> = _state.asStateFlow()

    private var commuteAutoEnabled = true
    private var nightCalmEnabled = true

    private val btReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            when (intent?.action) {
                "android.bluetooth.device.action.BATTERY_LEVEL_CHANGED" -> {
                    val level = intent.getIntExtra("android.bluetooth.device.extra.BATTERY_LEVEL", -1)
                    if (level in 0..100) {
                        _state.update { it.copy(headsetBatteryPercent = level) }
                    } else {
                        refreshBluetoothState()
                    }
                }
                BluetoothDevice.ACTION_ACL_CONNECTED,
                BluetoothDevice.ACTION_ACL_DISCONNECTED,
                BluetoothAdapter.ACTION_CONNECTION_STATE_CHANGED -> refreshBluetoothState()
            }
        }
    }

    fun hasBluetoothPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        } else true
    }

    fun updateSettings(commuteAuto: Boolean, nightCalm: Boolean) {
        commuteAutoEnabled = commuteAuto
        nightCalmEnabled = nightCalm
        refreshBluetoothState()
    }

    fun startObserving() {
        val filter = IntentFilter().apply {
            addAction("android.bluetooth.device.action.BATTERY_LEVEL_CHANGED")
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
            addAction(BluetoothAdapter.ACTION_CONNECTION_STATE_CHANGED)
        }
        ContextCompat.registerReceiver(context, btReceiver, filter, ContextCompat.RECEIVER_EXPORTED)
        refreshBluetoothState()
    }

    fun stopObserving() {
        runCatching { context.unregisterReceiver(btReceiver) }
    }

    @SuppressLint("MissingPermission")
    fun refreshBluetoothState() {
        if (!hasBluetoothPermission() || btAdapter == null || !btAdapter.isEnabled) {
            val mode = selectContextualMode(
                hasAudio = false,
                isCar = false,
                hourOfDay = Calendar.getInstance().get(Calendar.HOUR_OF_DAY),
                commuteAuto = commuteAutoEnabled,
                nightCalm = nightCalmEnabled
            )
            _state.value = AuraContextState(activeMode = mode)
            return
        }

        val connectedDevices = runCatching {
            val a2dp = btManager?.getConnectedDevices(BluetoothProfile.A2DP).orEmpty()
            val headset = btManager?.getConnectedDevices(BluetoothProfile.HEADSET).orEmpty()
            (a2dp + headset).distinctBy { it.address }
        }.getOrDefault(emptyList())

        val primaryDevice = connectedDevices.firstOrNull()
        val deviceName = primaryDevice?.let { runCatching { it.name }.getOrNull() }
        val isCar = connectedDevices.any { dev ->
            val cls = runCatching { dev.bluetoothClass?.deviceClass }.getOrNull()
            val name = runCatching { dev.name?.lowercase() ?: "" }.getOrDefault("")
            cls == BluetoothClass.Device.AUDIO_VIDEO_CAR_AUDIO ||
                name.contains("car") || name.contains("auto") || name.contains("sync") || name.contains("uconnect")
        }
        val battery = primaryDevice?.let { readDeviceBattery(it) }
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)

        _state.value = AuraContextState(
            connectedAudioName = deviceName,
            headsetBatteryPercent = battery,
            isCarConnected = isCar,
            activeMode = selectContextualMode(
                hasAudio = primaryDevice != null,
                isCar = isCar,
                hourOfDay = hour,
                commuteAuto = commuteAutoEnabled,
                nightCalm = nightCalmEnabled
            )
        )
    }

    private fun readDeviceBattery(device: BluetoothDevice): Int? = runCatching {
        val method = device.javaClass.getMethod("getBatteryLevel")
        val level = method.invoke(device) as? Int ?: -1
        if (level in 0..100) level else null
    }.getOrNull()

    companion object {
        fun selectContextualMode(
            hasAudio: Boolean,
            isCar: Boolean,
            hourOfDay: Int,
            commuteAuto: Boolean,
            nightCalm: Boolean
        ): ContextualMode {
            if (commuteAuto && isCar) return ContextualMode.COMMUTE_CAR
            if (hasAudio) return ContextualMode.AUDIO_FOCUS
            if (nightCalm && (hourOfDay >= 22 || hourOfDay < 7)) return ContextualMode.NIGHT_CALM
            return ContextualMode.NORMAL
        }
    }
}
