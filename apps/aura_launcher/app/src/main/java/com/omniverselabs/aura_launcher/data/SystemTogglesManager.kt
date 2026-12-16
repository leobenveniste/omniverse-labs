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
import android.media.AudioManager
import android.net.Uri
import android.os.BatteryManager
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

data class SystemTogglesState(
    val batteryPercent: Int = 84,
    val isCharging: Boolean = false,
    val isBatterySaver: Boolean = false,
    val soundMode: SoundRingerMode = SoundRingerMode.SOUND,
    val isFlashlightOn: Boolean = false,
    val isRotationLocked: Boolean = false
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
                            isBatterySaver = powerManager.isPowerSaveMode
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
        _state.update {
            it.copy(
                isBatterySaver = powerManager.isPowerSaveMode,
                soundMode = readSoundMode(),
                isRotationLocked = readRotationLocked()
            )
        }
    }

    fun cycleSoundMode() {
        val next = nextSoundMode(_state.value.soundMode)
        if (next == SoundRingerMode.MUTE && !notificationManager.isNotificationPolicyAccessGranted) {
            // Skip MUTE cleanly or open DND permission if not granted
            val fallback = if (_state.value.soundMode == SoundRingerMode.SOUND) {
                SoundRingerMode.VIBRATE
            } else {
                SoundRingerMode.SOUND
            }
            applySoundMode(fallback)
            return
        }
        applySoundMode(next)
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
        runCatching {
            cameraManager.setTorchMode(id, next)
            _state.update { it.copy(isFlashlightOn = next) }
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
                _state.update { it.copy(isBatterySaver = next == 1) }
                return
            }
        }
        val intent = Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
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
        return SystemTogglesState(
            batteryPercent = pct,
            isCharging = bm?.isCharging ?: false,
            isBatterySaver = powerManager.isPowerSaveMode,
            soundMode = readSoundMode(),
            isRotationLocked = readRotationLocked()
        )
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
    }
}
