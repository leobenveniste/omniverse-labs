package com.omniverselabs.aura_launcher.data

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.location.LocationManager
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class SoundRingerMode {
    SOUND, VIBRATE, MUTE
}

enum class ConnectedDeviceKind {
    HEADPHONES,
    WATCH,
    SPEAKER
}

data class ConnectedBtDevice(
    val address: String,
    val name: String,
    val kind: ConnectedDeviceKind,
    val batteryPercent: Int? = null
)

data class SystemTogglesState(
    val batteryPercent: Int = 84,
    val isCharging: Boolean = false,
    val chargeEtaMinutes: Int? = null,
    val isBatterySaver: Boolean = false,
    val soundMode: SoundRingerMode = SoundRingerMode.SOUND,
    val isFlashlightOn: Boolean = false,
    val torchStrengthLevel: Int = 1,
    val torchMaxStrength: Int = 1,
    val isRotationLocked: Boolean = false,
    val isHeadphonesConnected: Boolean = false,
    val headphonesBatteryPercent: Int? = null,
    val connectedDevices: List<ConnectedBtDevice> = emptyList()
)

class SystemTogglesManager(private val context: Context) {
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val notificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    private val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager

    private val _state = MutableStateFlow(readInitialState())
    val state: StateFlow<SystemTogglesState> = _state.asStateFlow()

    private var torchCameraId: String? = findBackTorchCameraId()

    private val systemReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_BATTERY_CHANGED -> {
                    val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                    val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
                    val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                    val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                        status == BatteryManager.BATTERY_STATUS_FULL
                    val pct = if (level >= 0) (level * 100 / scale).coerceIn(0, 100) else _state.value.batteryPercent
                    _state.update {
                        it.copy(
                            batteryPercent = pct,
                            isCharging = charging,
                            chargeEtaMinutes = if (charging) readChargeEtaMinutes() else null,
                            isBatterySaver = powerManager.isPowerSaveMode,
                            isHeadphonesConnected = readHeadphonesConnected()
                        )
                    }
                }
                AudioManager.RINGER_MODE_CHANGED_ACTION,
                PowerManager.ACTION_POWER_SAVE_MODE_CHANGED -> {
                    _state.update {
                        it.copy(
                            soundMode = readSoundMode(),
                            isBatterySaver = powerManager.isPowerSaveMode
                        )
                    }
                }
                AudioManager.ACTION_HEADSET_PLUG,
                "android.bluetooth.device.action.ACL_CONNECTED",
                "android.bluetooth.device.action.ACL_DISCONNECTED",
                "android.bluetooth.device.action.BATTERY_LEVEL_CHANGED" -> {
                    val connected = readHeadphonesConnected()
                    val devices = readConnectedDevices()
                    _state.update {
                        it.copy(
                            isHeadphonesConnected = connected,
                            headphonesBatteryPercent = if (connected) readHeadphonesBatteryPercent() else null,
                            connectedDevices = devices
                        )
                    }
                }
            }
        }
    }

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId == torchCameraId) {
                _state.update { it.copy(isFlashlightOn = enabled) }
            }
        }
    }

    fun startObserving() {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
            addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
            addAction(AudioManager.ACTION_HEADSET_PLUG)
            addAction("android.bluetooth.device.action.ACL_CONNECTED")
            addAction("android.bluetooth.device.action.ACL_DISCONNECTED")
            addAction("android.bluetooth.device.action.BATTERY_LEVEL_CHANGED")
        }
        ContextCompat.registerReceiver(
            context,
            systemReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        runCatching { cameraManager.registerTorchCallback(torchCallback, null) }
        refresh()
    }

    fun stopObserving() {
        runCatching { context.unregisterReceiver(systemReceiver) }
        runCatching { cameraManager.unregisterTorchCallback(torchCallback) }
    }

    fun refresh() {
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val charging = bm?.isCharging ?: _state.value.isCharging
        _state.update {
            it.copy(
                isCharging = charging,
                chargeEtaMinutes = if (charging) readChargeEtaMinutes() else null,
                isBatterySaver = powerManager.isPowerSaveMode,
                soundMode = readSoundMode(),
                isRotationLocked = readRotationLocked(),
                isHeadphonesConnected = readHeadphonesConnected(),
                headphonesBatteryPercent = readHeadphonesBatteryPercent(),
                connectedDevices = readConnectedDevices(),
                torchMaxStrength = readTorchMaxStrength()
            )
        }
    }

    fun cycleSoundMode() {
        val next = nextSoundMode(_state.value.soundMode)
        setSoundMode(next)
    }

    fun setSoundMode(mode: SoundRingerMode) {
        if (mode == SoundRingerMode.MUTE && !notificationManager.isNotificationPolicyAccessGranted) {
            val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(intent) }
            return
        }
        applySoundMode(mode)
    }

    private fun applySoundMode(mode: SoundRingerMode) {
        val target = when (mode) {
            SoundRingerMode.SOUND -> AudioManager.RINGER_MODE_NORMAL
            SoundRingerMode.VIBRATE -> AudioManager.RINGER_MODE_VIBRATE
            SoundRingerMode.MUTE -> AudioManager.RINGER_MODE_SILENT
        }
        runCatching {
            audioManager.ringerMode = target
            _state.update { it.copy(soundMode = mode) }
        }
    }

    fun toggleFlashlight() {
        val id = torchCameraId ?: findBackTorchCameraId().also { torchCameraId = it } ?: return
        val next = !_state.value.isFlashlightOn
        val maxStrength = readTorchMaxStrength()
        runCatching {
            if (next && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && maxStrength > 1) {
                val lvl = _state.value.torchStrengthLevel.coerceIn(1, maxStrength)
                cameraManager.turnOnTorchWithStrengthLevel(id, lvl)
            } else {
                cameraManager.setTorchMode(id, next)
            }
            _state.update { it.copy(isFlashlightOn = next, torchMaxStrength = maxStrength) }
        }
    }

    fun setTorchStrength(level: Int) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val id = torchCameraId ?: findBackTorchCameraId().also { torchCameraId = it } ?: return
        val maxStrength = readTorchMaxStrength().coerceAtLeast(1)
        val clamped = level.coerceIn(1, maxStrength)
        runCatching {
            cameraManager.turnOnTorchWithStrengthLevel(id, clamped)
            _state.update { it.copy(isFlashlightOn = true, torchStrengthLevel = clamped, torchMaxStrength = maxStrength) }
        }
    }

    fun toggleRotationLock(): Boolean {
        if (!Settings.System.canWrite(context)) {
            val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(intent) }
            return false
        }
        val currentlyLocked = readRotationLocked()
        val nextAutoRotate = if (currentlyLocked) 1 else 0
        Settings.System.putInt(
            context.contentResolver,
            Settings.System.ACCELEROMETER_ROTATION,
            nextAutoRotate
        )
        _state.update { it.copy(isRotationLocked = !currentlyLocked) }
        return true
    }

    fun toggleOrOpenBatterySaver() {
        val hasSecure = ContextCompat.checkSelfPermission(
            context, Manifest.permission.WRITE_SECURE_SETTINGS
        ) == PackageManager.PERMISSION_GRANTED

        if (hasSecure) {
            val next = if (powerManager.isPowerSaveMode) 0 else 1
            val ok = runCatching {
                Settings.Global.putInt(context.contentResolver, "low_power", next)
            }.getOrDefault(false)
            if (ok) {
                runCatching {
                    Settings.Global.putInt(context.contentResolver, "low_power_sticky", next)
                }
                _state.update { it.copy(isBatterySaver = next == 1) }
                return
            }
        }
        val intent = Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val launched = runCatching { context.startActivity(intent) }.isSuccess
        if (!launched) {
            val fallback = Intent(Intent.ACTION_POWER_USAGE_SUMMARY)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(fallback) }
        }
    }

    @SuppressLint("MissingPermission")
    fun captureCurrentParkingLocation(): Pair<Double, Double>? {
        val hasCoarse = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasCoarse) return null

        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
        for (p in providers) {
            val loc = runCatching { lm.getLastKnownLocation(p) }.getOrNull()
            if (loc != null) return Pair(loc.latitude, loc.longitude)
        }
        return null
    }

    fun openParkingInMaps(spot: ParkingSpot) {
        val uri = Uri.parse("geo:${spot.latitude},${spot.longitude}?q=${spot.latitude},${spot.longitude}(Parked+Car)")
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            setPackage("com.google.android.apps.maps")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val ok = runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
        if (!ok) {
            val web = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://maps.google.com/?q=${spot.latitude},${spot.longitude}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(web) }
        }
    }

    private fun readInitialState(): SystemTogglesState {
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val pct = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)?.takeIf { it in 0..100 } ?: 84
        val charging = bm?.isCharging ?: false
        return SystemTogglesState(
            batteryPercent = pct,
            isCharging = charging,
            chargeEtaMinutes = if (charging) readChargeEtaMinutes() else null,
            isBatterySaver = powerManager.isPowerSaveMode,
            soundMode = readSoundMode(),
            isRotationLocked = readRotationLocked(),
            isHeadphonesConnected = readHeadphonesConnected(),
            headphonesBatteryPercent = readHeadphonesBatteryPercent(),
            connectedDevices = readConnectedDevices(),
            torchMaxStrength = readTorchMaxStrength()
        )
    }

    private fun readChargeEtaMinutes(): Int? {
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager ?: return null
        val millis = runCatching { bm.computeChargeTimeRemaining() }.getOrDefault(-1L)
        if (millis <= 0L) return null
        return (millis / 60_000L).toInt().coerceAtLeast(1)
    }

    private fun readHeadphonesConnected(): Boolean = runCatching {
        audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS).any { dev ->
            dev.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                dev.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                dev.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                dev.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                dev.type == AudioDeviceInfo.TYPE_USB_HEADSET ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    dev.type == AudioDeviceInfo.TYPE_BLE_HEADSET)
        }
    }.getOrDefault(false)

    @SuppressLint("MissingPermission")
    private fun readHeadphonesBatteryPercent(): Int? = runCatching {
        if (!readHeadphonesConnected()) return null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return null
        }
        val btManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? android.bluetooth.BluetoothManager
            ?: return null
        val adapter = btManager.adapter ?: return null
        val bonded = adapter.bondedDevices.orEmpty()
        for (device in bonded) {
            val isConnected = runCatching {
                val m = device.javaClass.getMethod("isConnected")
                m.invoke(device) as? Boolean ?: false
            }.getOrDefault(false)
            if (!isConnected) continue
            val isAudio = device.bluetoothClass?.majorDeviceClass == android.bluetooth.BluetoothClass.Device.Major.AUDIO_VIDEO
            if (!isAudio) continue
            val level = runCatching {
                val m = device.javaClass.getMethod("getBatteryLevel")
                m.invoke(device) as? Int ?: -1
            }.getOrDefault(-1)
            if (level in 0..100) return level
        }
        null
    }.getOrNull()

    @SuppressLint("MissingPermission")
    private fun readConnectedDevices(): List<ConnectedBtDevice> = runCatching {
        val result = mutableListOf<ConnectedBtDevice>()
        val btOk = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
        if (btOk) {
            val btManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? android.bluetooth.BluetoothManager
            val bonded = btManager?.adapter?.bondedDevices.orEmpty()
            for (device in bonded) {
                val isConnected = runCatching {
                    val m = device.javaClass.getMethod("isConnected")
                    m.invoke(device) as? Boolean ?: false
                }.getOrDefault(false)
                if (!isConnected) continue
                val kind = classifyDeviceKind(device) ?: continue
                val level = runCatching {
                    val m = device.javaClass.getMethod("getBatteryLevel")
                    m.invoke(device) as? Int ?: -1
                }.getOrDefault(-1).takeIf { it in 0..100 }
                result.add(
                    ConnectedBtDevice(
                        address = device.address ?: device.name.orEmpty(),
                        name = device.name ?: kind.name.lowercase().replaceFirstChar { it.uppercase() },
                        kind = kind,
                        batteryPercent = level
                    )
                )
            }
        }
        // Fallback for wired/USB headphones when not listed via Bluetooth
        if (result.none { it.kind == ConnectedDeviceKind.HEADPHONES } && readHeadphonesConnected()) {
            result.add(
                ConnectedBtDevice(
                    address = "wired_headphones",
                    name = "Headphones",
                    kind = ConnectedDeviceKind.HEADPHONES,
                    batteryPercent = null
                )
            )
        }
        result.sortedBy { it.kind.ordinal }
    }.getOrDefault(emptyList())

    @SuppressLint("MissingPermission")
    private fun classifyDeviceKind(device: android.bluetooth.BluetoothDevice): ConnectedDeviceKind? {
        val btClass = device.bluetoothClass
        val major = btClass?.majorDeviceClass
        val devClass = btClass?.deviceClass
        val nameLower = runCatching { device.name }.getOrNull().orEmpty().lowercase()

        return when {
            major == android.bluetooth.BluetoothClass.Device.Major.WEARABLE ||
                devClass == android.bluetooth.BluetoothClass.Device.WEARABLE_WRIST_WATCH ||
                "watch" in nameLower || "galaxy watch" in nameLower || "pixel watch" in nameLower ||
                "garmin" in nameLower || "fitbit" in nameLower || "amazfit" in nameLower ->
                ConnectedDeviceKind.WATCH

            devClass == android.bluetooth.BluetoothClass.Device.AUDIO_VIDEO_LOUDSPEAKER ||
                devClass == android.bluetooth.BluetoothClass.Device.AUDIO_VIDEO_PORTABLE_AUDIO ||
                "speaker" in nameLower || "jbl" in nameLower || "sonos" in nameLower ||
                "soundbar" in nameLower || "bose soundlink" in nameLower || "nest" in nameLower ||
                "echo" in nameLower || "homepod" in nameLower || "marshall" in nameLower ->
                ConnectedDeviceKind.SPEAKER

            major == android.bluetooth.BluetoothClass.Device.Major.AUDIO_VIDEO ||
                devClass == android.bluetooth.BluetoothClass.Device.AUDIO_VIDEO_HEADPHONES ||
                devClass == android.bluetooth.BluetoothClass.Device.AUDIO_VIDEO_WEARABLE_HEADSET ||
                devClass == android.bluetooth.BluetoothClass.Device.AUDIO_VIDEO_HIFI_AUDIO ||
                "headphone" in nameLower || "earbud" in nameLower || "buds" in nameLower ||
                "airpod" in nameLower || "wh-" in nameLower || "wf-" in nameLower || "headset" in nameLower ->
                ConnectedDeviceKind.HEADPHONES

            else -> null
        }
    }

    private fun readTorchMaxStrength(): Int {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return 1
        val id = torchCameraId ?: return 1
        return runCatching {
            val chars = cameraManager.getCameraCharacteristics(id)
            chars.get(CameraCharacteristics.FLASH_INFO_STRENGTH_MAXIMUM_LEVEL) ?: 1
        }.getOrDefault(1)
    }

    private fun readSoundMode(): SoundRingerMode = when (audioManager.ringerMode) {
        AudioManager.RINGER_MODE_VIBRATE -> SoundRingerMode.VIBRATE
        AudioManager.RINGER_MODE_SILENT -> SoundRingerMode.MUTE
        else -> SoundRingerMode.SOUND
    }

    private fun readRotationLocked(): Boolean {
        val autoRotate = runCatching {
            Settings.System.getInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, 1)
        }.getOrDefault(1)
        return autoRotate == 0
    }

    private fun findBackTorchCameraId(): String? = runCatching {
        cameraManager.cameraIdList.firstOrNull { id ->
            val chars = cameraManager.getCameraCharacteristics(id)
            val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            val lens = chars.get(CameraCharacteristics.LENS_FACING)
            hasFlash && lens == CameraCharacteristics.LENS_FACING_BACK
        }
    }.getOrNull()

    companion object {
        fun nextSoundMode(current: SoundRingerMode): SoundRingerMode = when (current) {
            SoundRingerMode.SOUND -> SoundRingerMode.VIBRATE
            SoundRingerMode.VIBRATE -> SoundRingerMode.MUTE
            SoundRingerMode.MUTE -> SoundRingerMode.SOUND
        }

        fun formatChargeEta(minutes: Int?): String? {
            if (minutes == null || minutes <= 0) return null
            val h = minutes / 60
            val m = minutes % 60
            return when {
                h <= 0 -> "${m}m"
                m == 0 -> "${h}h"
                else -> "${h}h${m}m"
            }
        }
    }
}
