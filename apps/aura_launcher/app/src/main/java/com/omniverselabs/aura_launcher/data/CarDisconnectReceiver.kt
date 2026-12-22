package com.omniverselabs.aura_launcher.data

import android.Manifest
import android.annotation.SuppressLint
import android.app.UiModeManager
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat

/**
 * Saves the parking location directly in the background when disconnecting from
 * a car Bluetooth head unit or exiting Android Auto car mode — even when another
 * app is in the foreground and the launcher UI is paused.
 */
class CarDisconnectReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val prefs = LauncherPreferences(context.applicationContext)
        if (!prefs.config.value.androidAutoDrivingModeEnabled) return

        val shouldSave = when (action) {
            UiModeManager.ACTION_EXIT_CAR_MODE -> true
            BluetoothDevice.ACTION_ACL_DISCONNECTED -> isCarBluetoothDevice(context, intent)
            else -> false
        }
        if (!shouldSave) return

        val location = readBestLastLocation(context) ?: run {
            Log.w(TAG, "Car disconnect detected ($action) but no last known location available")
            return
        }
        val spot = ParkingSpot(
            latitude = location.first,
            longitude = location.second,
            savedAtMillis = System.currentTimeMillis()
        )
        prefs.update { it.copy(parkingSpot = spot) }
        Log.i(TAG, "Auto-saved parking spot on $action: ${spot.latitude}, ${spot.longitude}")
    }

    @SuppressLint("MissingPermission")
    private fun isCarBluetoothDevice(context: Context, intent: Intent): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }
        val device: BluetoothDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
        }
        if (device == null) return false

        val devClass = device.bluetoothClass?.deviceClass
        if (devClass == BluetoothClass.Device.AUDIO_VIDEO_CAR_AUDIO) return true

        val name = runCatching { device.name }.getOrNull().orEmpty().lowercase()
        val carKeywords = listOf(
            "car", "auto", "sync", "uconnect", "multimedia", "handsfree", "hands-free",
            "ford", "toyota", "honda", "volkswagen", "vw ", "mazda", "hyundai", "kia",
            "chevrolet", "mychevrolet", "peugeot", "renault", "fiat", "jeep", "nissan",
            "bmw", "audi", "mercedes", "subaru", "mitsubishi", "suzuki", "carplay"
        )
        return carKeywords.any { it in name }
    }

    @SuppressLint("MissingPermission")
    private fun readBestLastLocation(context: Context): Pair<Double, Double>? {
        val hasFine = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasFine && !hasCoarse) return null

        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )
        val best = providers
            .mapNotNull { p -> runCatching { lm.getLastKnownLocation(p) }.getOrNull() }
            .maxByOrNull { it.time }
            ?: return null
        return best.latitude to best.longitude
    }

    companion object {
        private const val TAG = "CarDisconnectReceiver"
    }
}
