package com.omniverselabs.aura_launcher.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.roundToInt

data class WeatherState(
    val temperatureCelsius: Double,
    val weatherCode: Int,
    val isDay: Boolean,
    val fetchedAtMillis: Long = System.currentTimeMillis()
) {
    fun formattedTemp(useCelsius: Boolean): String {
        val value = if (useCelsius) temperatureCelsius else (temperatureCelsius * 9.0 / 5.0) + 32.0
        return "${value.roundToInt()}°"
    }
}

class WeatherRepository(private val context: Context) {
    private var cached: WeatherState? = null

    suspend fun fetchWeather(manualCity: String = ""): WeatherState? = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        cached?.let {
            if (now - it.fetchedAtMillis < 30 * 60 * 1000L) return@withContext it
        }

        val coords = if (manualCity.isNotBlank()) {
            geocodeCity(manualCity)
        } else {
            lastKnownLocation()
        } ?: Pair(-34.6037, -58.3816) // Sensible fallback if permission not yet granted

        val urlString = "https://api.open-meteo.com/v1/forecast" +
            "?latitude=${coords.first}&longitude=${coords.second}" +
            "&current=temperature_2m,weather_code,is_day"

        val json = httpGet(urlString) ?: return@withContext cached
        val parsed = parseOpenMeteoJson(json) ?: return@withContext cached
        cached = parsed
        parsed
    }

    fun invalidateCache() {
        cached = null
    }

    @SuppressLint("MissingPermission")
    private fun lastKnownLocation(): Pair<Double, Double>? {
        val hasCoarse = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasCoarse) return null

        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val providers = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER, LocationManager.GPS_PROVIDER)
        for (p in providers) {
            val loc = runCatching { lm.getLastKnownLocation(p) }.getOrNull()
            if (loc != null) return Pair(loc.latitude, loc.longitude)
        }
        return null
    }

    private fun geocodeCity(city: String): Pair<Double, Double>? {
        val encoded = URLEncoder.encode(city.trim(), "UTF-8")
        val json = httpGet("https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=1") ?: return null
        return runCatching {
            val results = JSONObject(json).optJSONArray("results") ?: return null
            if (results.length() == 0) return null
            val first = results.getJSONObject(0)
            Pair(first.getDouble("latitude"), first.getDouble("longitude"))
        }.getOrNull()
    }

    private fun httpGet(urlString: String): String? = runCatching {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            connectTimeout = 5000
            readTimeout = 5000
            requestMethod = "GET"
        }
        try {
            if (conn.responseCode in 200..299) {
                conn.inputStream.bufferedReader().use { it.readText() }
            } else null
        } finally {
            conn.disconnect()
        }
    }.getOrNull()

    companion object {
        fun parseOpenMeteoJson(rawJson: String): WeatherState? = runCatching {
            val current = JSONObject(rawJson).getJSONObject("current")
            WeatherState(
                temperatureCelsius = current.getDouble("temperature_2m"),
                weatherCode = current.optInt("weather_code", 0),
                isDay = current.optInt("is_day", 1) == 1
            )
        }.getOrNull()
    }
}
