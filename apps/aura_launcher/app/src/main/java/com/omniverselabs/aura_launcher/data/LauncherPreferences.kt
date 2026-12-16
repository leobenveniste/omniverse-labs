package com.omniverselabs.aura_launcher.data

import android.content.Context
import android.content.SharedPreferences
import com.omniverselabs.aura_launcher.ui.theme.ThemePreference
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import org.json.JSONObject

enum class TopClockStyle { FULL, COMPACT, HIDDEN }
enum class SwipeDownAction { NOTIFICATIONS, SEARCH }

data class ParkingSpot(
    val latitude: Double,
    val longitude: Double,
    val savedAtMillis: Long
)

data class LauncherConfig(
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val useMinimalOPack: Boolean = true,
    val use24HourClock: Boolean = true,
    val topClockStyle: TopClockStyle = TopClockStyle.FULL,
    val useCelsius: Boolean = true,
    val manualCity: String = "",
    val autoOpenKeyboard: Boolean = false,
    val swipeDownAction: SwipeDownAction = SwipeDownAction.NOTIFICATIONS,
    val duolingoWidgetId: Int = -1,
    val pinnedApps: List<String> = DEFAULT_PINNED_APPS,
    val gridItemOrder: List<String> = DEFAULT_GRID_ORDER,
    val mediaOnLeft: Boolean = true,
    val parkingSpot: ParkingSpot? = null,
    // v2 features
    val generativeWallpaperEnabled: Boolean = false,
    val kineticWheelEnabled: Boolean = true,
    val commuteModeAuto: Boolean = true,
    val nightCalmEnabled: Boolean = true,
    val canvasGesturesEnabled: Boolean = true,
    val customAppCategories: Map<String, AppCategory> = emptyMap(),
    val hiddenPackages: Set<String> = emptySet(),
    val iconSwipeUpActions: Map<String, String> = DEFAULT_SWIPE_UP_ACTIONS,
    val shapeMappings: Map<CanvasShape, String> = DEFAULT_SHAPE_MAPPINGS
) {
    companion object {
        val DEFAULT_PINNED_APPS = listOf(
            "com.whatsapp",
            "com.instagram.android",
            "com.google.android.apps.maps",
            "com.google.android.apps.photos",
            "com.nvsgames.snap",
            "com.netmarble.mherosgb"
        )

        val DEFAULT_GRID_ORDER = listOf(
            "app:0", "app:1", "app:2", "app:3",
            "app:4", "app:5", "pill:qr_parking",
            "pill:google_gemini", "toggle:flashlight", "toggle:sound",
            "pill:battery", "toggle:rotation"
        )

        val DEFAULT_SWIPE_UP_ACTIONS = mapOf(
            "com.google.android.apps.maps" to "parking",
            "com.google.android.apps.photos" to "camera",
            "com.whatsapp" to "qr_pay"
        )

        val DEFAULT_SHAPE_MAPPINGS = mapOf(
            CanvasShape.CIRCLE to "com.google.android.apps.photos",
            CanvasShape.TRIANGLE to "com.google.android.apps.maps",
            CanvasShape.WAVE to "media_toggle",
            CanvasShape.ARROW to "qr_pay"
        )

        fun toJson(config: LauncherConfig): String {
            val obj = JSONObject().apply {
                put("themePreference", config.themePreference.name)
                put("useMinimalOPack", config.useMinimalOPack)
                put("use24HourClock", config.use24HourClock)
                put("topClockStyle", config.topClockStyle.name)
                put("useCelsius", config.useCelsius)
                put("manualCity", config.manualCity)
                put("autoOpenKeyboard", config.autoOpenKeyboard)
                put("swipeDownAction", config.swipeDownAction.name)
                put("mediaOnLeft", config.mediaOnLeft)
                put("generativeWallpaperEnabled", config.generativeWallpaperEnabled)
                put("kineticWheelEnabled", config.kineticWheelEnabled)
                put("commuteModeAuto", config.commuteModeAuto)
                put("nightCalmEnabled", config.nightCalmEnabled)
                put("canvasGesturesEnabled", config.canvasGesturesEnabled)
                put("pinnedApps", JSONArray(config.pinnedApps))
                put("gridItemOrder", JSONArray(config.gridItemOrder))
                put("hiddenPackages", JSONArray(config.hiddenPackages.toList()))
                put("customAppCategories", JSONObject().apply {
                    config.customAppCategories.forEach { (k, v) -> put(k, v.name) }
                })
                put("iconSwipeUpActions", JSONObject().apply {
                    config.iconSwipeUpActions.forEach { (k, v) -> put(k, v) }
                })
            }
            return obj.toString(2)
        }

        fun fromJson(raw: String, base: LauncherConfig = LauncherConfig()): LauncherConfig? = runCatching {
            val obj = JSONObject(raw)
            val theme = runCatching { ThemePreference.valueOf(obj.optString("themePreference", base.themePreference.name)) }
                .getOrDefault(base.themePreference)
            val clockStyle = runCatching { TopClockStyle.valueOf(obj.optString("topClockStyle", base.topClockStyle.name)) }
                .getOrDefault(base.topClockStyle)
            val swipeDown = runCatching { SwipeDownAction.valueOf(obj.optString("swipeDownAction", base.swipeDownAction.name)) }
                .getOrDefault(base.swipeDownAction)

            val pinnedArr = obj.optJSONArray("pinnedApps")
            val pinned = if (pinnedArr != null && pinnedArr.length() == 6) {
                (0 until pinnedArr.length()).map { pinnedArr.getString(it) }
            } else base.pinnedApps

            val orderArr = obj.optJSONArray("gridItemOrder")
            val order = if (orderArr != null && orderArr.length() == DEFAULT_GRID_ORDER.size) {
                (0 until orderArr.length()).map { orderArr.getString(it) }
            } else base.gridItemOrder

            val hiddenArr = obj.optJSONArray("hiddenPackages")
            val hidden = if (hiddenArr != null) {
                (0 until hiddenArr.length()).map { hiddenArr.getString(it) }.toSet()
            } else base.hiddenPackages

            val catObj = obj.optJSONObject("customAppCategories")
            val categories = mutableMapOf<String, AppCategory>()
            catObj?.keys()?.forEach { pkg ->
                runCatching { AppCategory.valueOf(catObj.getString(pkg)) }
                    .getOrNull()?.let { categories[pkg] = it }
            }

            val swipeObj = obj.optJSONObject("iconSwipeUpActions")
            val swipeMap = mutableMapOf<String, String>()
            swipeObj?.keys()?.forEach { pkg -> swipeMap[pkg] = swipeObj.getString(pkg) }

            base.copy(
                themePreference = theme,
                useMinimalOPack = obj.optBoolean("useMinimalOPack", base.useMinimalOPack),
                use24HourClock = obj.optBoolean("use24HourClock", base.use24HourClock),
                topClockStyle = clockStyle,
                useCelsius = obj.optBoolean("useCelsius", base.useCelsius),
                manualCity = obj.optString("manualCity", base.manualCity),
                autoOpenKeyboard = obj.optBoolean("autoOpenKeyboard", base.autoOpenKeyboard),
                swipeDownAction = swipeDown,
                mediaOnLeft = obj.optBoolean("mediaOnLeft", base.mediaOnLeft),
                generativeWallpaperEnabled = obj.optBoolean("generativeWallpaperEnabled", base.generativeWallpaperEnabled),
                kineticWheelEnabled = obj.optBoolean("kineticWheelEnabled", base.kineticWheelEnabled),
                commuteModeAuto = obj.optBoolean("commuteModeAuto", base.commuteModeAuto),
                nightCalmEnabled = obj.optBoolean("nightCalmEnabled", base.nightCalmEnabled),
                canvasGesturesEnabled = obj.optBoolean("canvasGesturesEnabled", base.canvasGesturesEnabled),
                pinnedApps = pinned,
                gridItemOrder = order,
                hiddenPackages = hidden,
                customAppCategories = categories,
                iconSwipeUpActions = if (swipeMap.isNotEmpty()) swipeMap else base.iconSwipeUpActions
            )
        }.getOrNull()
    }
}

class LauncherPreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("aura_launcher_prefs", Context.MODE_PRIVATE)

    private val _config = MutableStateFlow(loadConfig())
    val config: StateFlow<LauncherConfig> = _config.asStateFlow()

    private fun loadConfig(): LauncherConfig {
        val theme = ThemePreference.entries.getOrElse(
            prefs.getInt("theme_pref", ThemePreference.SYSTEM.ordinal)
        ) { ThemePreference.SYSTEM }
        val clockStyle = TopClockStyle.entries.getOrElse(
            prefs.getInt("top_clock_style", TopClockStyle.FULL.ordinal)
        ) { TopClockStyle.FULL }
        val swipeDown = SwipeDownAction.entries.getOrElse(
            prefs.getInt("swipe_down_action", SwipeDownAction.NOTIFICATIONS.ordinal)
        ) { SwipeDownAction.NOTIFICATIONS }

        val pinnedRaw = prefs.getString("pinned_apps", null)
        val pinned = pinnedRaw?.split("|")?.filter { it.isNotBlank() }
            ?.takeIf { it.size == 6 } ?: LauncherConfig.DEFAULT_PINNED_APPS

        val orderRaw = prefs.getString("grid_order", null)
        val order = orderRaw?.split("|")?.filter { it.isNotBlank() }
            ?.takeIf { it.size == LauncherConfig.DEFAULT_GRID_ORDER.size }
            ?: LauncherConfig.DEFAULT_GRID_ORDER

        val hidden = prefs.getStringSet("hidden_packages", emptySet())?.toSet() ?: emptySet()
        val catMapRaw = prefs.getString("custom_categories", null)
        val catMap = mutableMapOf<String, AppCategory>()
        catMapRaw?.split(";")?.forEach { entry ->
            val parts = entry.split("=")
            if (parts.size == 2) {
                runCatching { AppCategory.valueOf(parts[1]) }.getOrNull()?.let { catMap[parts[0]] = it }
            }
        }

        val parking = if (prefs.contains("parking_lat")) {
            ParkingSpot(
                latitude = prefs.getFloat("parking_lat", 0f).toDouble(),
                longitude = prefs.getFloat("parking_lng", 0f).toDouble(),
                savedAtMillis = prefs.getLong("parking_ts", 0L)
            )
        } else null

        return LauncherConfig(
            themePreference = theme,
            useMinimalOPack = prefs.getBoolean("use_minimal_o", true),
            use24HourClock = prefs.getBoolean("use_24h", true),
            topClockStyle = clockStyle,
            useCelsius = prefs.getBoolean("use_celsius", true),
            manualCity = prefs.getString("manual_city", "") ?: "",
            autoOpenKeyboard = prefs.getBoolean("auto_keyboard", false),
            swipeDownAction = swipeDown,
            duolingoWidgetId = prefs.getInt("duolingo_widget_id", -1),
            pinnedApps = pinned,
            gridItemOrder = order,
            mediaOnLeft = prefs.getBoolean("media_on_left", true),
            parkingSpot = parking,
            generativeWallpaperEnabled = prefs.getBoolean("gen_wallpaper", false),
            kineticWheelEnabled = prefs.getBoolean("kinetic_wheel", true),
            commuteModeAuto = prefs.getBoolean("commute_auto", true),
            nightCalmEnabled = prefs.getBoolean("night_calm", true),
            canvasGesturesEnabled = prefs.getBoolean("canvas_gestures", true),
            customAppCategories = catMap,
            hiddenPackages = hidden
        )
    }

    fun update(transform: (LauncherConfig) -> LauncherConfig) {
        _config.update { current ->
            val next = transform(current)
            save(next)
            next
        }
    }

    fun exportJson(): String = LauncherConfig.toJson(_config.value)

    fun importJson(raw: String): Boolean {
        val parsed = LauncherConfig.fromJson(raw, _config.value) ?: return false
        _config.value = parsed
        save(parsed)
        return true
    }

    private fun save(c: LauncherConfig) {
        prefs.edit().apply {
            putInt("theme_pref", c.themePreference.ordinal)
            putBoolean("use_minimal_o", c.useMinimalOPack)
            putBoolean("use_24h", c.use24HourClock)
            putInt("top_clock_style", c.topClockStyle.ordinal)
            putBoolean("use_celsius", c.useCelsius)
            putString("manual_city", c.manualCity)
            putBoolean("auto_keyboard", c.autoOpenKeyboard)
            putInt("swipe_down_action", c.swipeDownAction.ordinal)
            putInt("duolingo_widget_id", c.duolingoWidgetId)
            putString("pinned_apps", c.pinnedApps.joinToString("|"))
            putString("grid_order", c.gridItemOrder.joinToString("|"))
            putBoolean("media_on_left", c.mediaOnLeft)
            putBoolean("gen_wallpaper", c.generativeWallpaperEnabled)
            putBoolean("kinetic_wheel", c.kineticWheelEnabled)
            putBoolean("commute_auto", c.commuteModeAuto)
            putBoolean("night_calm", c.nightCalmEnabled)
            putBoolean("canvas_gestures", c.canvasGesturesEnabled)
            putStringSet("hidden_packages", c.hiddenPackages)
            putString("custom_categories", c.customAppCategories.entries.joinToString(";") { "${it.key}=${it.value.name}" })
            if (c.parkingSpot != null) {
                putFloat("parking_lat", c.parkingSpot.latitude.toFloat())
                putFloat("parking_lng", c.parkingSpot.longitude.toFloat())
                putLong("parking_ts", c.parkingSpot.savedAtMillis)
            } else {
                remove("parking_lat")
                remove("parking_lng")
                remove("parking_ts")
            }
            apply()
        }
    }
}
