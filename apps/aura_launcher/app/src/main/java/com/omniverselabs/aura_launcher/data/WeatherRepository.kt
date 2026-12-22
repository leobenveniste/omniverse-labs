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
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.roundToInt

data class DailyForecast(
    val dayLabel: String,
    val weatherCode: Int,
    val minCelsius: Double,
    val maxCelsius: Double
) {
    fun formattedMin(useCelsius: Boolean): String {
        val value = if (useCelsius) minCelsius else (minCelsius * 9.0 / 5.0) + 32.0
        return "${value.roundToInt()}°"
    }

    fun formattedMax(useCelsius: Boolean): String {
        val value = if (useCelsius) maxCelsius else (maxCelsius * 9.0 / 5.0) + 32.0
        return "${value.roundToInt()}°"
    }
}

data class WeatherState(
    val temperatureCelsius: Double,
    val weatherCode: Int,
    val isDay: Boolean,
    val apparentTemperatureCelsius: Double = temperatureCelsius,
    val windSpeedKmh: Double = 0.0,
    val forecast: List<DailyForecast> = emptyList(),
    val fetchedAtMillis: Long = System.currentTimeMillis()
) {
    fun formattedTemp(useCelsius: Boolean): String {
        val value = if (useCelsius) temperatureCelsius else (temperatureCelsius * 9.0 / 5.0) + 32.0
        return "${value.roundToInt()}°"
    }

    fun formattedFeelsLike(useCelsius: Boolean): String {
        val value = if (useCelsius) apparentTemperatureCelsius else (apparentTemperatureCelsius * 9.0 / 5.0) + 32.0
        return "${value.roundToInt()}°"
    }

    fun conditionLabel(): String = when (weatherCode) {
        0 -> "Clear"
        1, 2 -> "Partly"
        3 -> "Cloudy"
        in 45..48 -> "Fog"
        in 51..57 -> "Drizzle"
        in 61..67, in 80..82 -> "Rain"
        in 71..77, 85, 86 -> "Snow"
        in 95..99 -> "Storm"
        else -> "Cloudy"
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
            "&current=temperature_2m,apparent_temperature,weather_code,is_day,wind_speed_10m" +
            "&daily=weather_code,temperature_2m_max,temperature_2m_min" +
            "&timezone=auto&forecast_days=4"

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
            val root = JSONObject(rawJson)
            val current = root.getJSONObject("current")
            val temp = current.getDouble("temperature_2m")
            val forecastList = mutableListOf<DailyForecast>()
            val daily = root.optJSONObject("daily")
            if (daily != null) {
                val times = daily.optJSONArray("time")
                val codes = daily.optJSONArray("weather_code")
                val mins = daily.optJSONArray("temperature_2m_min")
                val maxs = daily.optJSONArray("temperature_2m_max")
                val inFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                val outFmt = SimpleDateFormat("EEE", Locale.getDefault())
                if (times != null && codes != null && mins != null && maxs != null) {
                    val count = minOf(times.length(), codes.length(), mins.length(), maxs.length())
                    for (i in 0 until minOf(count, 4)) {
                        val dateStr = times.optString(i)
                        val dayLabel = if (i == 0) {
                            "TODAY"
                        } else {
                            runCatching {
                                inFmt.parse(dateStr)?.let { outFmt.format(it).uppercase() }
                            }.getOrNull() ?: dateStr.takeLast(2)
                        }
                        forecastList.add(
                            DailyForecast(
                                dayLabel = dayLabel,
                                weatherCode = codes.optInt(i, 0),
                                minCelsius = mins.optDouble(i, temp),
                                maxCelsius = maxs.optDouble(i, temp)
                            )
                        )
                    }
                }
            }
            WeatherState(
                temperatureCelsius = temp,
                weatherCode = current.optInt("weather_code", 0),
                isDay = current.optInt("is_day", 1) == 1,
                apparentTemperatureCelsius = current.optDouble("apparent_temperature", temp),
                windSpeedKmh = current.optDouble("wind_speed_10m", 0.0),
                forecast = forecastList
            )
        }.getOrNull()
    }
}
