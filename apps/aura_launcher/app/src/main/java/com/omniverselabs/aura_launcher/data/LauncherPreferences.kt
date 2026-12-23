package com.omniverselabs.aura_launcher.data

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.provider.MediaStore
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import com.omniverselabs.aura_launcher.ui.theme.ThemePreference
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import org.json.JSONObject

enum class TopClockStyle { FULL, COMPACT, HIDDEN }
enum class GoogleGeminiWidgetMode(val label: String) {
    BOTH("Both"),
    GOOGLE_ONLY("Google"),
    GEMINI_ONLY("Gemini")
}
enum class SwipeDownAction { NOTIFICATIONS, SEARCH }
enum class PreferredMusicApp(val label: String, val packageName: String) {
    YOUTUBE_MUSIC("YouTube Music", "com.google.android.apps.youtube.music"),
    SPOTIFY("Spotify", "com.spotify.music")
}

enum class CardShadowLevel(val label: String, val elevationDp: Float) {
    NONE("None", 0f),
    LOW("Low", 4f),
    MEDIUM("Medium", 10f),
    HIGH("High", 18f)
}

enum class AuraFontOption(val label: String) {
    RED_HAT_TEXT("Red Hat Text"),
    COMMISSIONER("Commissioner"),
    SOURCE_CODE_PRO("Source Code Pro"),
    SYSTEM_SANS("System Sans"),
    SYSTEM_SERIF("System Serif"),
    SYSTEM_MONO("System Mono"),
    SYSTEM_CURSIVE("System Cursive"),
    GEIST("Geist"),
    SATOSHI("Satoshi"),
    CLASH_DISPLAY("Clash Display"),
    CHILLAX("Chillax"),
    GOOGLE_SANS("Google Sans"),
    SANS_THIN("Minimal Thin"),
    SANS_LIGHT("Clean Light"),
    SANS_MEDIUM("Modern Medium"),
    SANS_BLACK("Bold Grotesk"),
    SANS_CONDENSED("Condensed"),
    SANS_CONDENSED_LIGHT("Condensed Light"),
    SANS_CONDENSED_MED("Condensed Medium"),
    SANS_SMALLCAPS("Editorial Caps"),
    INTER_STYLE("Neutral Sans"),
    DM_SANS_STYLE("Geometric Sans"),
    MANROPE_STYLE("Soft Humanist"),
    CUSTOM("Custom (.ttf/.otf)")
}

enum class ClockWeightOption(val label: String, val weight: FontWeight) {
    THIN("Thin", FontWeight.Thin),
    EXTRALIGHT("ExtraLight", FontWeight.ExtraLight),
    LIGHT("Light", FontWeight.Light),
    REGULAR("Regular", FontWeight.Normal),
    MEDIUM("Medium", FontWeight.Medium),
    SEMIBOLD("SemiBold", FontWeight.SemiBold),
    BOLD("Bold", FontWeight.Bold),
    EXTRABOLD("ExtraBold", FontWeight.ExtraBold),
    BLACK("Black", FontWeight.Black)
}

enum class ClockLayoutPreset(val label: String) {
    HORIZONTAL_SPLIT("Split"),
    STACKED_VERTICAL("Stacked"),
    MINIMAL_DATE_FIRST("Date First")
}

enum class ClockMinuteColorOption(val label: String, val color: Color?) {
    LIVING_AUTO("Living Auto", null),
    WALLPAPER_AUTO("Wallpaper Auto", null),
    CORAL("Coral", Color(0xFFC25131)),
    MINT("Sage", Color(0xFF4F644B)),
    PERIWINKLE("Slate Blue", Color(0xFF536782)),
    SKY("Dusty Teal", Color(0xFF48737A)),
    AMBER("Ochre", Color(0xFFB98236)),
    LAVENDER("Warm Plum", Color(0xFF7D5A6E)),
    CYAN("Clay", Color(0xFF8C6456)),
    CREAM("Cream", Color(0xFFF3E3DA))
}

enum class AuraWallpaperMode(val label: String) {
    SYSTEM("System"),
    PROCEDURAL("Procedural Shader"),
    CUSTOM_IMAGE("Custom Image")
}

enum class GyroBallColorOption(val label: String, val color: Color?) {
    DYNAMIC("Dynamic", null),
    CORAL("Coral", Color(0xFFC25131)),
    MINT("Sage", Color(0xFF6B8566)),
    PERIWINKLE("Slate", Color(0xFF536782)),
    AMBER("Ochre", Color(0xFFC99346)),
    LAVENDER("Plum", Color(0xFF7D5A6E)),
    CYAN("Teal", Color(0xFF48737A)),
    WHITE("Cream", Color(0xFFF3E3DA)),
    MULTI("Earth Mix", null)
}

enum class ProceduralColorOption(val label: String) {
    SUN_ANGLE("Sun-Angle Auto"),
    AURORA_MINT("Aurora Mint"),
    ELECTRIC_COBALT("Electric Cobalt"),
    CRIMSON_EMBER("Crimson Ember"),
    VIOLET_DUSK("Violet Dusk"),
    GOLDEN_HOUR("Golden Hour"),
    MONO_GRAPHITE("Mono Graphite")
}

enum class DrawerViewMode(val label: String) {
    GROUPED("Grouped"),
    AZ_LIST("A–Z")
}

enum class PageTransitionStyle(val label: String) {
    SLIDE("Slide"),
    DEPTH_STACK("Depth"),
    FADE("Fade")
}

enum class FolderStyle(val label: String) {
    TRANSLUCENT("Translucent"),
    SOLID_TONAL("Tonal"),
    RING_ONLY("Ring")
}

data class FolderConfig(
    val id: String,
    val name: String,
    val packages: List<String>
)

data class ParkingSpot(
    val latitude: Double,
    val longitude: Double,
    val savedAtMillis: Long
)

data class CustomGridPageConfig(
    val id: String,
    val title: String,
    val enabled: Boolean = true,
    val cells: Map<String, String> = emptyMap() // key = "row,col" -> packageName
)

data class LauncherConfig(
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val useMinimalOPack: Boolean = true,
    val use24HourClock: Boolean = true,
    val showClockColon: Boolean = true,
    val clockSizeScale: Float = 1.0f,
    val topClockStyle: TopClockStyle = TopClockStyle.FULL,
    val useCelsius: Boolean = true,
    val manualCity: String = "",
    val swipeDownAction: SwipeDownAction = SwipeDownAction.NOTIFICATIONS,
    val duolingoWidgetId: Int = -1,
    val defaultPaymentAppPackage: String = "com.mercadopago.wallet",
    val pinnedApps: List<String> = DEFAULT_PINNED_APPS,
    val gridItemOrder: List<String> = DEFAULT_GRID_ORDER,
    val mediaOnLeft: Boolean = true,
    val parkingSpot: ParkingSpot? = null,
    val quickNoteText: String = "",
    // v2 features
    val generativeWallpaperEnabled: Boolean = false,
    val wallpaperMode: AuraWallpaperMode = AuraWallpaperMode.SYSTEM,
    val proceduralColor: ProceduralColorOption = ProceduralColorOption.SUN_ANGLE,
    val customWallpaperPath: String? = null,
    val customLockWallpaperPath: String? = null,
    val customSeedAccentArgb: Int? = null,
    val darkAccentArgb: Int? = null,
    val lightAccentArgb: Int? = null,
    val manualDrivingMode: Boolean = false,
    val lockHomeLayout: Boolean = false,
    val showHomeIconLabels: Boolean = false,
    val showAppCards: Boolean = true,
    val showHeroHeaderCard: Boolean = false,
    val expandedDrawerCategoryIds: Set<String> = setOf("SOCIAL", "GAMES"),
    val smartThingsToken: String = "",
    val tuyaClientId: String = "",
    val tuyaClientSecret: String = "",
    val tuyaRegion: String = "us",
    val drawerViewMode: DrawerViewMode = DrawerViewMode.GROUPED,
    val smartHomePageEnabled: Boolean = true,
    val calendarPageEnabled: Boolean = true,
    val mediaPageEnabled: Boolean = true,
    val healthPageEnabled: Boolean = true,
    val homePageOrder: List<String> = DEFAULT_PAGE_ORDER,
    val customPages: List<CustomGridPageConfig> = emptyList(),
    val homeGridPositions: Map<String, String> = emptyMap(),
    val customDefaultGridOrder: List<String>? = null,
    val customDefaultGridPositions: Map<String, String>? = null,
    val calendarIconKeys: Map<String, String> = emptyMap(),
    val calendarColorOverrides: Map<String, Int> = emptyMap(),
    val hiddenMediaAppPackages: Set<String> = emptySet(),
    val mediaAppOrder: List<String> = emptyList(),
    val cardCornerRadiusDp: Float = 20f,
    val cardShadowLevel: CardShadowLevel = CardShadowLevel.NONE,
    val customAppLabels: Map<String, String> = emptyMap(),
    val customAppSwipeUpActions: Map<String, String> = emptyMap(),
    val customAppSwipeDownActions: Map<String, String> = emptyMap(),
    val allowHomeRotation: Boolean = false,
    val useThemedIcons: Boolean = false,
    val pageTransitionStyle: PageTransitionStyle = PageTransitionStyle.SLIDE,
    val folderStyle: FolderStyle = FolderStyle.TRANSLUCENT,
    val drawerBackdropAlpha: Float = 0.62f,
    val batteryTerrariumEnabled: Boolean = false,
    val deskBreatheEnabled: Boolean = false,
    val dustLayerEnabled: Boolean = false,
    val breatheInLaunchEnabled: Boolean = false,
    val moodRibbonEnabled: Boolean = false,
    val livingClockDigitsEnabled: Boolean = false,
    val autoSilentDuringMeetings: Boolean = false,
    val contextualWidgetsEnabled: Boolean = false,
    val homeWifiSsid: String = "",
    val homeWifiQuickAccessEnabled: Boolean = true,
    val weatherEventRemindersEnabled: Boolean = true,
    val quickNoteRevealAtMillis: Long? = null,
    val lastLaunchedAt: Map<String, Long> = emptyMap(),
    val folders: List<FolderConfig> = emptyList(),
    val favoriteSmartDeviceIds: Set<String> = emptySet(),
    val hiddenSmartDeviceIds: Set<String> = emptySet(),
    val collapsedRoomIds: Set<String> = emptySet(),
    val gyroBallsEnabled: Boolean = false,
    val gyroBallsColor: GyroBallColorOption = GyroBallColorOption.MULTI,
    val kineticWheelEnabled: Boolean = true,
    val nightCalmEnabled: Boolean = true,
    val androidAutoDrivingModeEnabled: Boolean = true,
    val canvasGesturesEnabled: Boolean = true,
    val idleAnimationsEnabled: Boolean = true,
    val googleGeminiWidgetMode: GoogleGeminiWidgetMode = GoogleGeminiWidgetMode.BOTH,
    val hideStatusBarOnHome: Boolean = true,
    val clockFont: AuraFontOption = AuraFontOption.RED_HAT_TEXT,
    val uiFont: AuraFontOption = AuraFontOption.COMMISSIONER,
    val clockHourWeight: ClockWeightOption = ClockWeightOption.BLACK,
    val clockMinuteWeight: ClockWeightOption = ClockWeightOption.EXTRALIGHT,
    val clockLayoutPreset: ClockLayoutPreset = ClockLayoutPreset.HORIZONTAL_SPLIT,
    val clockMinuteColor: ClockMinuteColorOption = ClockMinuteColorOption.LIVING_AUTO,
    val customClockFontPath: String? = null,
    val customUiFontPath: String? = null,
    val selectedIconPackPackage: String? = null,
    val preferredMusicApp: PreferredMusicApp = PreferredMusicApp.YOUTUBE_MUSIC,
    val hiddenCalendarIds: Set<String> = emptySet(),
    val customAppCategories: Map<String, String> = emptyMap(),
    val categories: List<CategoryConfig> = DEFAULT_CATEGORIES,
    val deletedCategoryIds: Set<String> = emptySet(),
    val hiddenPackages: Set<String> = emptySet(),
    val iconSwipeUpActions: Map<String, String> = DEFAULT_SWIPE_UP_ACTIONS,
    val shapeMappings: Map<CanvasShape, String> = DEFAULT_SHAPE_MAPPINGS
) {
    companion object {
        val DEFAULT_CATEGORIES: List<CategoryConfig> = AppCategory.entries.map { it.toCategoryConfig() }

        val DEFAULT_PAGE_ORDER = listOf("HOME_CONTROL", "HOME", "CALENDAR", "MEDIA", "HEALTH")

        val DEFAULT_PINNED_APPS = listOf(
            "com.google.android.dialer",
            "com.google.android.apps.messaging",
            "com.google.android.apps.maps",
            "com.google.android.apps.photos",
            "com.android.chrome",
            "com.android.vending",
            "com.google.android.calendar",
            "com.android.settings"
        )

        val DEFAULT_GRID_ORDER = listOf(
            "widget:clock",
            "widget:media", "widget:custom",
            "toggle:sound", "app:2", "app:3", "app:4", "app:5",
            "app:6", "app:7", "app:0", "app:1",
            "pill:battery", "pill:google_gemini", "pill:quick_radial"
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
                put("showClockColon", config.showClockColon)
                put("clockSizeScale", config.clockSizeScale.toDouble())
                put("topClockStyle", config.topClockStyle.name)
                put("useCelsius", config.useCelsius)
                put("manualCity", config.manualCity)
                put("quickNoteText", config.quickNoteText)
                put("swipeDownAction", config.swipeDownAction.name)
                put("clockFont", config.clockFont.name)
                put("uiFont", config.uiFont.name)
                put("clockHourWeight", config.clockHourWeight.name)
                put("clockMinuteWeight", config.clockMinuteWeight.name)
                put("clockLayoutPreset", config.clockLayoutPreset.name)
                put("clockMinuteColor", config.clockMinuteColor.name)
                put("mediaOnLeft", config.mediaOnLeft)
                put("generativeWallpaperEnabled", config.generativeWallpaperEnabled)
                put("wallpaperMode", config.wallpaperMode.name)
                put("proceduralColor", config.proceduralColor.name)
                put("customLockWallpaperPath", config.customLockWallpaperPath ?: "")
                if (config.customSeedAccentArgb != null) put("customSeedAccentArgb", config.customSeedAccentArgb)
                if (config.darkAccentArgb != null) put("darkAccentArgb", config.darkAccentArgb)
                if (config.lightAccentArgb != null) put("lightAccentArgb", config.lightAccentArgb)
                put("manualDrivingMode", config.manualDrivingMode)
                put("lockHomeLayout", config.lockHomeLayout)
                put("showHomeIconLabels", config.showHomeIconLabels)
                put("showAppCards", config.showAppCards)
                put("showHeroHeaderCard", config.showHeroHeaderCard)
                put("expandedDrawerCategoryIds", JSONArray(config.expandedDrawerCategoryIds.toList()))
                put("smartThingsToken", config.smartThingsToken)
                put("tuyaClientId", config.tuyaClientId)
                put("tuyaRegion", config.tuyaRegion)
                put("drawerViewMode", config.drawerViewMode.name)
                put("smartHomePageEnabled", config.smartHomePageEnabled)
                put("calendarPageEnabled", config.calendarPageEnabled)
                put("mediaPageEnabled", config.mediaPageEnabled)
                put("healthPageEnabled", config.healthPageEnabled)
                put("homePageOrder", org.json.JSONArray(config.homePageOrder))
                put("customPages", org.json.JSONArray().apply {
                    config.customPages.forEach { cp ->
                        put(org.json.JSONObject().apply {
                            put("id", cp.id)
                            put("title", cp.title)
                            put("enabled", cp.enabled)
                            put("cells", org.json.JSONObject().apply {
                                cp.cells.forEach { (k, v) -> put(k, v) }
                            })
                        })
                    }
                })
                put("homeGridPositions", org.json.JSONObject().apply {
                    config.homeGridPositions.forEach { (k, v) -> put(k, v) }
                })
                if (config.customDefaultGridOrder != null) {
                    put("customDefaultGridOrder", JSONArray(config.customDefaultGridOrder))
                }
                if (config.customDefaultGridPositions != null) {
                    put("customDefaultGridPositions", org.json.JSONObject().apply {
                        config.customDefaultGridPositions.forEach { (k, v) -> put(k, v) }
                    })
                }
                put("calendarIconKeys", org.json.JSONObject().apply {
                    config.calendarIconKeys.forEach { (k, v) -> put(k, v) }
                })
                put("calendarColorOverrides", org.json.JSONObject().apply {
                    config.calendarColorOverrides.forEach { (k, v) -> put(k, v) }
                })
                put("hiddenMediaAppPackages", org.json.JSONArray(config.hiddenMediaAppPackages.toList()))
                put("mediaAppOrder", org.json.JSONArray(config.mediaAppOrder))
                put("cardCornerRadiusDp", config.cardCornerRadiusDp.toDouble())
                put("cardShadowLevel", config.cardShadowLevel.name)
                put("customAppLabels", org.json.JSONObject().apply {
                    config.customAppLabels.forEach { (k, v) -> put(k, v) }
                })
                put("customAppSwipeUpActions", org.json.JSONObject().apply {
                    config.customAppSwipeUpActions.forEach { (k, v) -> put(k, v) }
                })
                put("customAppSwipeDownActions", org.json.JSONObject().apply {
                    config.customAppSwipeDownActions.forEach { (k, v) -> put(k, v) }
                })
                put("allowHomeRotation", config.allowHomeRotation)
                put("useThemedIcons", config.useThemedIcons)
                put("pageTransitionStyle", config.pageTransitionStyle.name)
                put("folderStyle", config.folderStyle.name)
                put("drawerBackdropAlpha", config.drawerBackdropAlpha.toDouble())
                put("batteryTerrariumEnabled", config.batteryTerrariumEnabled)
                put("deskBreatheEnabled", config.deskBreatheEnabled)
                put("dustLayerEnabled", config.dustLayerEnabled)
                put("breatheInLaunchEnabled", config.breatheInLaunchEnabled)
                put("moodRibbonEnabled", config.moodRibbonEnabled)
                put("livingClockDigitsEnabled", config.livingClockDigitsEnabled)
                put("autoSilentDuringMeetings", config.autoSilentDuringMeetings)
                put("contextualWidgetsEnabled", config.contextualWidgetsEnabled)
                put("homeWifiSsid", config.homeWifiSsid)
                put("homeWifiQuickAccessEnabled", config.homeWifiQuickAccessEnabled)
                put("weatherEventRemindersEnabled", config.weatherEventRemindersEnabled)
                if (config.quickNoteRevealAtMillis != null) {
                    put("quickNoteRevealAtMillis", config.quickNoteRevealAtMillis)
                }
                put("folders", JSONArray().apply {
                    config.folders.forEach { f ->
                        put(JSONObject().apply {
                            put("id", f.id)
                            put("name", f.name)
                            put("packages", JSONArray(f.packages))
                        })
                    }
                })
                put("gyroBallsEnabled", config.gyroBallsEnabled)
                put("gyroBallsColor", config.gyroBallsColor.name)
                put("kineticWheelEnabled", config.kineticWheelEnabled)
                put("nightCalmEnabled", config.nightCalmEnabled)
                put("androidAutoDrivingModeEnabled", config.androidAutoDrivingModeEnabled)
                put("canvasGesturesEnabled", config.canvasGesturesEnabled)
                put("idleAnimationsEnabled", config.idleAnimationsEnabled)
                put("googleGeminiWidgetMode", config.googleGeminiWidgetMode.name)
                put("defaultPaymentAppPackage", config.defaultPaymentAppPackage)
                put("hideStatusBarOnHome", config.hideStatusBarOnHome)
                put("selectedIconPackPackage", config.selectedIconPackPackage ?: "")
                put("preferredMusicApp", config.preferredMusicApp.name)
                put("hiddenCalendarIds", JSONArray(config.hiddenCalendarIds.toList()))
                put("pinnedApps", JSONArray(config.pinnedApps))
                put("gridItemOrder", JSONArray(config.gridItemOrder))
                put("hiddenPackages", JSONArray(config.hiddenPackages.toList()))
                put("deletedCategoryIds", JSONArray(config.deletedCategoryIds.toList()))
                put("categories", JSONArray().apply {
                    config.categories.forEach { cat ->
                        put(JSONObject().apply {
                            put("id", cat.id)
                            put("name", cat.name)
                            put("iconKey", cat.iconKey)
                            put("colorArgb", cat.colorArgb)
                            put("isBuiltIn", cat.isBuiltIn)
                        })
                    }
                })
                put("customAppCategories", JSONObject().apply {
                    config.customAppCategories.forEach { (k, v) -> put(k, v) }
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
            val order = if (orderArr != null && orderArr.length() > 0) {
                (0 until orderArr.length()).map { orderArr.getString(it) }
            } else base.gridItemOrder

            val foldersArr = obj.optJSONArray("folders")
            val parsedFolders = if (foldersArr != null) {
                (0 until foldersArr.length()).mapNotNull { i ->
                    val fObj = foldersArr.optJSONObject(i) ?: return@mapNotNull null
                    val id = fObj.optString("id")
                    val name = fObj.optString("name", "Folder")
                    val pkgsArr = fObj.optJSONArray("packages")
                    val pkgs = if (pkgsArr != null) {
                        (0 until pkgsArr.length()).map { pkgsArr.getString(it) }
                    } else emptyList()
                    if (id.isNotBlank() && pkgs.isNotEmpty()) FolderConfig(id, name, pkgs) else null
                }
            } else base.folders

            val hiddenArr = obj.optJSONArray("hiddenPackages")
            val hidden = if (hiddenArr != null) {
                (0 until hiddenArr.length()).map { hiddenArr.getString(it) }.toSet()
            } else base.hiddenPackages

            val catObj = obj.optJSONObject("customAppCategories")
            val customCatMap = mutableMapOf<String, String>()
            catObj?.keys()?.forEach { pkg ->
                customCatMap[pkg] = catObj.getString(pkg)
            }

            val deletedCatIds = obj.optJSONArray("deletedCategoryIds")?.let { arr ->
                (0 until arr.length()).map { arr.getString(it) }.toSet()
            } ?: base.deletedCategoryIds

            val catsArr = obj.optJSONArray("categories")
            val parsedCats = if (catsArr != null && catsArr.length() > 0) {
                (0 until catsArr.length()).mapNotNull { i ->
                    val cObj = catsArr.optJSONObject(i) ?: return@mapNotNull null
                    CategoryConfig(
                        id = cObj.optString("id"),
                        name = cObj.optString("name"),
                        iconKey = cObj.optString("iconKey", "apps"),
                        colorArgb = cObj.optLong("colorArgb", 0xFF5CC8D7L),
                        isBuiltIn = cObj.optBoolean("isBuiltIn", false)
                    ).takeIf { it.id.isNotBlank() && it.name.isNotBlank() }
                }
            } else base.categories

            val swipeObj = obj.optJSONObject("iconSwipeUpActions")
            val swipeMap = mutableMapOf<String, String>()
            swipeObj?.keys()?.forEach { pkg -> swipeMap[pkg] = swipeObj.getString(pkg) }

            base.copy(
                themePreference = theme,
                useMinimalOPack = obj.optBoolean("useMinimalOPack", base.useMinimalOPack),
                use24HourClock = obj.optBoolean("use24HourClock", base.use24HourClock),
                showClockColon = obj.optBoolean("showClockColon", base.showClockColon),
                clockSizeScale = obj.optDouble("clockSizeScale", base.clockSizeScale.toDouble()).toFloat().coerceIn(0.55f, 1.25f),
                topClockStyle = clockStyle,
                useCelsius = obj.optBoolean("useCelsius", base.useCelsius),
                manualCity = obj.optString("manualCity", base.manualCity),
                quickNoteText = obj.optString("quickNoteText", base.quickNoteText),
                swipeDownAction = swipeDown,
                clockFont = runCatching { AuraFontOption.valueOf(obj.optString("clockFont", base.clockFont.name)) }.getOrDefault(base.clockFont),
                uiFont = runCatching { AuraFontOption.valueOf(obj.optString("uiFont", base.uiFont.name)) }.getOrDefault(base.uiFont),
                clockHourWeight = runCatching { ClockWeightOption.valueOf(obj.optString("clockHourWeight", base.clockHourWeight.name)) }.getOrDefault(base.clockHourWeight),
                clockMinuteWeight = runCatching { ClockWeightOption.valueOf(obj.optString("clockMinuteWeight", base.clockMinuteWeight.name)) }.getOrDefault(base.clockMinuteWeight),
                clockLayoutPreset = runCatching { ClockLayoutPreset.valueOf(obj.optString("clockLayoutPreset", base.clockLayoutPreset.name)) }.getOrDefault(base.clockLayoutPreset),
                clockMinuteColor = runCatching { ClockMinuteColorOption.valueOf(obj.optString("clockMinuteColor", base.clockMinuteColor.name)) }.getOrDefault(base.clockMinuteColor),
                mediaOnLeft = obj.optBoolean("mediaOnLeft", base.mediaOnLeft),
                generativeWallpaperEnabled = obj.optBoolean("generativeWallpaperEnabled", base.generativeWallpaperEnabled),
                wallpaperMode = runCatching { AuraWallpaperMode.valueOf(obj.optString("wallpaperMode", base.wallpaperMode.name)) }.getOrDefault(base.wallpaperMode),
                proceduralColor = runCatching { ProceduralColorOption.valueOf(obj.optString("proceduralColor", base.proceduralColor.name)) }.getOrDefault(base.proceduralColor),
                customLockWallpaperPath = obj.optString("customLockWallpaperPath", "").ifBlank { null },
                customSeedAccentArgb = if (obj.has("customSeedAccentArgb")) obj.optInt("customSeedAccentArgb") else base.customSeedAccentArgb,
                darkAccentArgb = if (obj.has("darkAccentArgb")) obj.optInt("darkAccentArgb") else base.darkAccentArgb,
                lightAccentArgb = if (obj.has("lightAccentArgb")) obj.optInt("lightAccentArgb") else base.lightAccentArgb,
                manualDrivingMode = obj.optBoolean("manualDrivingMode", base.manualDrivingMode),
                lockHomeLayout = obj.optBoolean("lockHomeLayout", base.lockHomeLayout),
                showHomeIconLabels = obj.optBoolean("showHomeIconLabels", base.showHomeIconLabels),
                showAppCards = obj.optBoolean("showAppCards", base.showAppCards),
                showHeroHeaderCard = obj.optBoolean("showHeroHeaderCard", base.showHeroHeaderCard),
                expandedDrawerCategoryIds = obj.optJSONArray("expandedDrawerCategoryIds")?.let { arr ->
                    (0 until arr.length()).map { arr.getString(it) }.toSet()
                } ?: base.expandedDrawerCategoryIds,
                smartThingsToken = obj.optString("smartThingsToken", base.smartThingsToken),
                tuyaClientId = obj.optString("tuyaClientId", base.tuyaClientId),
                tuyaRegion = obj.optString("tuyaRegion", base.tuyaRegion),
                drawerViewMode = runCatching { DrawerViewMode.valueOf(obj.optString("drawerViewMode", base.drawerViewMode.name)) }.getOrDefault(base.drawerViewMode),
                smartHomePageEnabled = obj.optBoolean("smartHomePageEnabled", base.smartHomePageEnabled),
                calendarPageEnabled = obj.optBoolean("calendarPageEnabled", base.calendarPageEnabled),
                mediaPageEnabled = obj.optBoolean("mediaPageEnabled", base.mediaPageEnabled),
                healthPageEnabled = obj.optBoolean("healthPageEnabled", base.healthPageEnabled),
                homePageOrder = obj.optJSONArray("homePageOrder")?.let { arr ->
                    val parsed = (0 until arr.length()).mapNotNull {
                        arr.optString(it).takeIf { s -> s in LauncherConfig.DEFAULT_PAGE_ORDER || s.startsWith("CUSTOM:") }
                    }.distinct()
                    val withMissing = parsed + LauncherConfig.DEFAULT_PAGE_ORDER.filterNot { it in parsed }
                    withMissing
                } ?: base.homePageOrder,
                customPages = obj.optJSONArray("customPages")?.let { arr ->
                    (0 until arr.length()).mapNotNull { i ->
                        val o = arr.optJSONObject(i) ?: return@mapNotNull null
                        val id = o.optString("id").takeIf { it.startsWith("CUSTOM:") } ?: return@mapNotNull null
                        val title = o.optString("title", "Grid").ifBlank { "Grid" }
                        val enabled = o.optBoolean("enabled", true)
                        val cellsObj = o.optJSONObject("cells")
                        val cells = mutableMapOf<String, String>()
                        if (cellsObj != null) {
                            val keys = cellsObj.keys()
                            while (keys.hasNext()) {
                                val k = keys.next()
                                val v = cellsObj.optString(k)
                                if (k.isNotBlank() && v.isNotBlank()) cells[k] = v
                            }
                        }
                        CustomGridPageConfig(id = id, title = title, enabled = enabled, cells = cells)
                    }
                } ?: base.customPages,
                homeGridPositions = obj.optJSONObject("homeGridPositions")?.let { mapObj ->
                    val m = mutableMapOf<String, String>()
                    val keys = mapObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val v = mapObj.optString(k)
                        if (k.isNotBlank() && v.isNotBlank()) m[k] = v
                    }
                    m
                } ?: base.homeGridPositions,
                customDefaultGridOrder = obj.optJSONArray("customDefaultGridOrder")?.let { arr ->
                    (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }
                        .takeIf { it.isNotEmpty() }
                } ?: base.customDefaultGridOrder,
                customDefaultGridPositions = obj.optJSONObject("customDefaultGridPositions")?.let { mapObj ->
                    val m = mutableMapOf<String, String>()
                    val keys = mapObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val v = mapObj.optString(k)
                        if (k.isNotBlank() && v.isNotBlank()) m[k] = v
                    }
                    m
                } ?: base.customDefaultGridPositions,
                calendarIconKeys = obj.optJSONObject("calendarIconKeys")?.let { mapObj ->
                    val m = mutableMapOf<String, String>()
                    val keys = mapObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val v = mapObj.optString(k)
                        if (v.isNotBlank()) m[k] = v
                    }
                    m
                } ?: base.calendarIconKeys,
                calendarColorOverrides = obj.optJSONObject("calendarColorOverrides")?.let { mapObj ->
                    val m = mutableMapOf<String, Int>()
                    val keys = mapObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        m[k] = mapObj.optInt(k, 0)
                    }
                    m
                } ?: base.calendarColorOverrides,
                hiddenMediaAppPackages = obj.optJSONArray("hiddenMediaAppPackages")?.let { arr ->
                    (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }.toSet()
                } ?: base.hiddenMediaAppPackages,
                mediaAppOrder = obj.optJSONArray("mediaAppOrder")?.let { arr ->
                    (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }
                } ?: base.mediaAppOrder,
                cardCornerRadiusDp = obj.optDouble("cardCornerRadiusDp", base.cardCornerRadiusDp.toDouble()).toFloat().coerceIn(8f, 28f),
                cardShadowLevel = runCatching {
                    CardShadowLevel.valueOf(obj.optString("cardShadowLevel", base.cardShadowLevel.name))
                }.getOrDefault(base.cardShadowLevel),
                customAppLabels = obj.optJSONObject("customAppLabels")?.let { mapObj ->
                    val m = mutableMapOf<String, String>()
                    val keys = mapObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val v = mapObj.optString(k)
                        if (v.isNotBlank()) m[k] = v
                    }
                    m
                } ?: base.customAppLabels,
                customAppSwipeUpActions = obj.optJSONObject("customAppSwipeUpActions")?.let { mapObj ->
                    val m = mutableMapOf<String, String>()
                    val keys = mapObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val v = mapObj.optString(k)
                        if (v.isNotBlank()) m[k] = v
                    }
                    m
                } ?: base.customAppSwipeUpActions,
                customAppSwipeDownActions = obj.optJSONObject("customAppSwipeDownActions")?.let { mapObj ->
                    val m = mutableMapOf<String, String>()
                    val keys = mapObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val v = mapObj.optString(k)
                        if (v.isNotBlank()) m[k] = v
                    }
                    m
                } ?: base.customAppSwipeDownActions,
                allowHomeRotation = obj.optBoolean("allowHomeRotation", base.allowHomeRotation),
                useThemedIcons = obj.optBoolean("useThemedIcons", base.useThemedIcons),
                pageTransitionStyle = runCatching {
                    PageTransitionStyle.valueOf(obj.optString("pageTransitionStyle", base.pageTransitionStyle.name))
                }.getOrDefault(base.pageTransitionStyle),
                folderStyle = runCatching {
                    FolderStyle.valueOf(obj.optString("folderStyle", base.folderStyle.name))
                }.getOrDefault(base.folderStyle),
                drawerBackdropAlpha = obj.optDouble("drawerBackdropAlpha", base.drawerBackdropAlpha.toDouble()).toFloat().coerceIn(0.2f, 0.95f),
                batteryTerrariumEnabled = obj.optBoolean("batteryTerrariumEnabled", base.batteryTerrariumEnabled),
                deskBreatheEnabled = obj.optBoolean("deskBreatheEnabled", base.deskBreatheEnabled),
                dustLayerEnabled = obj.optBoolean("dustLayerEnabled", base.dustLayerEnabled),
                breatheInLaunchEnabled = obj.optBoolean("breatheInLaunchEnabled", base.breatheInLaunchEnabled),
                moodRibbonEnabled = obj.optBoolean("moodRibbonEnabled", base.moodRibbonEnabled),
                livingClockDigitsEnabled = obj.optBoolean("livingClockDigitsEnabled", base.livingClockDigitsEnabled),
                autoSilentDuringMeetings = obj.optBoolean("autoSilentDuringMeetings", base.autoSilentDuringMeetings),
                contextualWidgetsEnabled = obj.optBoolean("contextualWidgetsEnabled", base.contextualWidgetsEnabled),
                homeWifiSsid = obj.optString("homeWifiSsid", base.homeWifiSsid),
                homeWifiQuickAccessEnabled = obj.optBoolean("homeWifiQuickAccessEnabled", base.homeWifiQuickAccessEnabled),
                weatherEventRemindersEnabled = obj.optBoolean("weatherEventRemindersEnabled", base.weatherEventRemindersEnabled),
                quickNoteRevealAtMillis = if (obj.has("quickNoteRevealAtMillis")) obj.optLong("quickNoteRevealAtMillis") else base.quickNoteRevealAtMillis,
                folders = parsedFolders,
                gyroBallsEnabled = obj.optBoolean("gyroBallsEnabled", base.gyroBallsEnabled),
                gyroBallsColor = runCatching { GyroBallColorOption.valueOf(obj.optString("gyroBallsColor", base.gyroBallsColor.name)) }.getOrDefault(base.gyroBallsColor),
                kineticWheelEnabled = obj.optBoolean("kineticWheelEnabled", base.kineticWheelEnabled),
                nightCalmEnabled = obj.optBoolean("nightCalmEnabled", base.nightCalmEnabled),
                androidAutoDrivingModeEnabled = obj.optBoolean("androidAutoDrivingModeEnabled", base.androidAutoDrivingModeEnabled),
                canvasGesturesEnabled = obj.optBoolean("canvasGesturesEnabled", base.canvasGesturesEnabled),
                idleAnimationsEnabled = obj.optBoolean("idleAnimationsEnabled", base.idleAnimationsEnabled),
                googleGeminiWidgetMode = runCatching {
                    GoogleGeminiWidgetMode.valueOf(obj.optString("googleGeminiWidgetMode", base.googleGeminiWidgetMode.name))
                }.getOrDefault(base.googleGeminiWidgetMode),
                defaultPaymentAppPackage = obj.optString("defaultPaymentAppPackage", base.defaultPaymentAppPackage).ifBlank { base.defaultPaymentAppPackage },
                hideStatusBarOnHome = obj.optBoolean("hideStatusBarOnHome", base.hideStatusBarOnHome),
                selectedIconPackPackage = obj.optString("selectedIconPackPackage", "").ifBlank { null },
                preferredMusicApp = runCatching {
                    PreferredMusicApp.valueOf(obj.optString("preferredMusicApp", base.preferredMusicApp.name))
                }.getOrDefault(base.preferredMusicApp),
                hiddenCalendarIds = obj.optJSONArray("hiddenCalendarIds")?.let { arr ->
                    (0 until arr.length()).map { arr.getString(it) }.toSet()
                } ?: base.hiddenCalendarIds,
                pinnedApps = pinned,
                gridItemOrder = order,
                hiddenPackages = hidden,
                customAppCategories = customCatMap,
                categories = parsedCats,
                deletedCategoryIds = deletedCatIds,
                iconSwipeUpActions = if (swipeMap.isNotEmpty()) swipeMap else base.iconSwipeUpActions
            )
        }.getOrNull()
    }
}

class LauncherPreferences(context: Context) {
    private val appContext = context.applicationContext
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences("aura_launcher_prefs", Context.MODE_PRIVATE)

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

        val cameraPkg = runCatching {
            appContext.packageManager.resolveActivity(
                Intent(MediaStore.ACTION_IMAGE_CAPTURE),
                0
            )?.activityInfo?.packageName
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: "com.google.android.GoogleCamera"

        val pinnedV2Raw = prefs.getString("pinned_apps_v2", null)
        val pinnedRaw = pinnedV2Raw ?: prefs.getString("pinned_apps", null)
        val parsedPinned = pinnedRaw?.split("|")?.filter { it.isNotBlank() }
        val pinned = when {
            pinnedV2Raw != null && parsedPinned != null && parsedPinned.size == LauncherConfig.DEFAULT_PINNED_APPS.size -> parsedPinned
            parsedPinned != null && parsedPinned.size >= 7 -> {
                val base7 = parsedPinned.filterNot { it == "com.google.android.apps.youtube.music" }.take(7)
                if (base7.size == 7) base7 + cameraPkg else LauncherConfig.DEFAULT_PINNED_APPS.dropLast(1) + cameraPkg
            }
            parsedPinned != null && parsedPinned.size == 6 -> parsedPinned + listOf("com.android.chrome", cameraPkg)
            else -> LauncherConfig.DEFAULT_PINNED_APPS.dropLast(1) + cameraPkg
        }

        val orderRaw = prefs.getString("grid_order_v9", null)
        val order = orderRaw?.split("|")?.filter { it.isNotBlank() }
            ?.takeIf { it.isNotEmpty() }
            ?: LauncherConfig.DEFAULT_GRID_ORDER

        val hidden = prefs.getStringSet("hidden_packages", emptySet())?.toSet() ?: emptySet()
        val hiddenCals = prefs.getStringSet("hidden_calendars", emptySet())?.toSet() ?: emptySet()
        val catMapRaw = prefs.getString("custom_categories", null)
        val catMap = mutableMapOf<String, String>()
        catMapRaw?.split(";")?.forEach { entry ->
            val parts = entry.split("=")
            if (parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) {
                catMap[parts[0]] = parts[1]
            }
        }

        val deletedCatIds = prefs.getStringSet("deleted_category_ids", emptySet())?.toSet() ?: emptySet()
        val categoriesJson = prefs.getString("category_defs_v1", null)
        val savedCategories = if (!categoriesJson.isNullOrBlank()) {
            runCatching {
                val arr = JSONArray(categoriesJson)
                (0 until arr.length()).mapNotNull { i ->
                    val o = arr.optJSONObject(i) ?: return@mapNotNull null
                    CategoryConfig(
                        id = o.optString("id"),
                        name = o.optString("name"),
                        iconKey = o.optString("iconKey", "apps"),
                        colorArgb = o.optLong("colorArgb", 0xFF5CC8D7L),
                        isBuiltIn = o.optBoolean("isBuiltIn", false)
                    ).takeIf { it.id.isNotBlank() && it.name.isNotBlank() }
                }
            }.getOrDefault(emptyList())
        } else emptyList()

        val mergedCategories = buildList {
            addAll(savedCategories)
            val existingIds = savedCategories.map { it.id }.toSet()
            LauncherConfig.DEFAULT_CATEGORIES.forEach { def ->
                if (def.id !in existingIds && def.id !in deletedCatIds) {
                    add(def)
                }
            }
        }.ifEmpty { LauncherConfig.DEFAULT_CATEGORIES }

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
            showClockColon = prefs.getBoolean("show_clock_colon", true),
            clockSizeScale = prefs.getFloat("clock_size_scale", 1.0f).coerceIn(0.55f, 1.25f),
            topClockStyle = clockStyle,
            useCelsius = prefs.getBoolean("use_celsius", true),
            manualCity = prefs.getString("manual_city", "") ?: "",
            swipeDownAction = swipeDown,
            duolingoWidgetId = prefs.getInt("duolingo_widget_id", -1),
            defaultPaymentAppPackage = prefs.getString("default_payment_app_pkg", "com.mercadopago.wallet")
                ?.ifBlank { "com.mercadopago.wallet" } ?: "com.mercadopago.wallet",
            pinnedApps = pinned,
            gridItemOrder = order,
            mediaOnLeft = prefs.getBoolean("media_on_left", true),
            parkingSpot = parking,
            quickNoteText = prefs.getString("quick_note_text", "") ?: "",
            generativeWallpaperEnabled = prefs.getBoolean("gen_wallpaper", false),
            wallpaperMode = AuraWallpaperMode.entries.getOrElse(
                prefs.getInt(
                    "wallpaper_mode",
                    if (prefs.getBoolean("gen_wallpaper", false)) AuraWallpaperMode.PROCEDURAL.ordinal
                    else AuraWallpaperMode.SYSTEM.ordinal
                )
            ) { AuraWallpaperMode.SYSTEM },
            customWallpaperPath = prefs.getString("custom_wallpaper_path", null)?.ifBlank { null },
            proceduralColor = ProceduralColorOption.entries.getOrElse(
                prefs.getInt("procedural_color", ProceduralColorOption.SUN_ANGLE.ordinal)
            ) { ProceduralColorOption.SUN_ANGLE },
            gyroBallsEnabled = prefs.getBoolean("gyro_balls_enabled", false),
            gyroBallsColor = GyroBallColorOption.entries.getOrElse(
                prefs.getInt("gyro_balls_color", GyroBallColorOption.MULTI.ordinal)
            ) { GyroBallColorOption.MULTI },
            kineticWheelEnabled = prefs.getBoolean("kinetic_wheel", true),
            nightCalmEnabled = prefs.getBoolean("night_calm", true),
            androidAutoDrivingModeEnabled = prefs.getBoolean("android_auto_driving", true),
            canvasGesturesEnabled = prefs.getBoolean("canvas_gestures", true),
            idleAnimationsEnabled = prefs.getBoolean("idle_animations_enabled", true),
            googleGeminiWidgetMode = GoogleGeminiWidgetMode.entries.getOrElse(
                prefs.getInt("google_gemini_widget_mode", GoogleGeminiWidgetMode.BOTH.ordinal)
            ) { GoogleGeminiWidgetMode.BOTH },
            hideStatusBarOnHome = prefs.getBoolean("hide_status_bar_home", true),
            clockFont = AuraFontOption.entries.getOrElse(
                prefs.getInt("clock_font", AuraFontOption.RED_HAT_TEXT.ordinal)
            ) { AuraFontOption.RED_HAT_TEXT },
            uiFont = AuraFontOption.entries.getOrElse(
                prefs.getInt("ui_font", AuraFontOption.COMMISSIONER.ordinal)
            ) { AuraFontOption.COMMISSIONER },
            clockHourWeight = ClockWeightOption.entries.getOrElse(
                prefs.getInt("clock_hour_weight", ClockWeightOption.BLACK.ordinal)
            ) { ClockWeightOption.BLACK },
            clockMinuteWeight = ClockWeightOption.entries.getOrElse(
                prefs.getInt("clock_minute_weight_v2", ClockWeightOption.EXTRALIGHT.ordinal)
            ) { ClockWeightOption.EXTRALIGHT },
            clockLayoutPreset = ClockLayoutPreset.entries.getOrElse(
                prefs.getInt("clock_layout_preset", ClockLayoutPreset.HORIZONTAL_SPLIT.ordinal)
            ) { ClockLayoutPreset.HORIZONTAL_SPLIT },
            clockMinuteColor = ClockMinuteColorOption.entries.getOrElse(
                prefs.getInt("clock_minute_color", ClockMinuteColorOption.LIVING_AUTO.ordinal)
            ) { ClockMinuteColorOption.LIVING_AUTO },
            customClockFontPath = prefs.getString("custom_clock_font_path", null)?.ifBlank { null },
            customUiFontPath = prefs.getString("custom_ui_font_path", null)?.ifBlank { null },
            customLockWallpaperPath = prefs.getString("custom_lock_wallpaper_path", null)?.ifBlank { null },
            customSeedAccentArgb = if (prefs.contains("custom_seed_accent_argb")) prefs.getInt("custom_seed_accent_argb", 0) else null,
            darkAccentArgb = if (prefs.contains("dark_accent_argb")) prefs.getInt("dark_accent_argb", 0) else null,
            lightAccentArgb = if (prefs.contains("light_accent_argb")) prefs.getInt("light_accent_argb", 0) else null,
            manualDrivingMode = prefs.getBoolean("manual_driving_mode", false),
            lockHomeLayout = prefs.getBoolean("lock_home_layout", false),
            showHomeIconLabels = prefs.getBoolean("show_home_icon_labels", false),
            showAppCards = prefs.getBoolean("show_app_cards", true),
            showHeroHeaderCard = prefs.getBoolean("show_hero_header_card", false),
            expandedDrawerCategoryIds = prefs.getStringSet("expanded_drawer_categories", setOf("SOCIAL", "GAMES"))
                ?: setOf("SOCIAL", "GAMES"),
            smartThingsToken = prefs.getString("smartthings_token", "") ?: "",
            tuyaClientId = prefs.getString("tuya_client_id", "") ?: "",
            tuyaClientSecret = prefs.getString("tuya_client_secret", "") ?: "",
            tuyaRegion = prefs.getString("tuya_region", "us") ?: "us",
            drawerViewMode = DrawerViewMode.entries.getOrElse(
                prefs.getInt("drawer_view_mode", DrawerViewMode.GROUPED.ordinal)
            ) { DrawerViewMode.GROUPED },
            smartHomePageEnabled = prefs.getBoolean("smart_home_page_enabled", true),
            calendarPageEnabled = prefs.getBoolean("calendar_page_enabled", true),
            mediaPageEnabled = prefs.getBoolean("media_page_enabled", true),
            healthPageEnabled = prefs.getBoolean("health_page_enabled", true),
            homePageOrder = prefs.getString("home_page_order", null)
                ?.split(",")
                ?.map { it.trim() }
                ?.filter { it in LauncherConfig.DEFAULT_PAGE_ORDER || it.startsWith("CUSTOM:") }
                ?.distinct()
                ?.let { list -> list + LauncherConfig.DEFAULT_PAGE_ORDER.filterNot { it in list } }
                ?: LauncherConfig.DEFAULT_PAGE_ORDER,
            customPages = prefs.getString("custom_pages_json", null)?.let { raw ->
                runCatching {
                    val arr = org.json.JSONArray(raw)
                    (0 until arr.length()).mapNotNull { i ->
                        val o = arr.optJSONObject(i) ?: return@mapNotNull null
                        val id = o.optString("id").takeIf { it.startsWith("CUSTOM:") } ?: return@mapNotNull null
                        val title = o.optString("title", "Grid").ifBlank { "Grid" }
                        val enabled = o.optBoolean("enabled", true)
                        val cellsObj = o.optJSONObject("cells")
                        val cells = mutableMapOf<String, String>()
                        if (cellsObj != null) {
                            val keys = cellsObj.keys()
                            while (keys.hasNext()) {
                                val k = keys.next()
                                val v = cellsObj.optString(k)
                                if (k.isNotBlank() && v.isNotBlank()) cells[k] = v
                            }
                        }
                        CustomGridPageConfig(id = id, title = title, enabled = enabled, cells = cells)
                    }
                }.getOrNull()
            } ?: emptyList(),
            homeGridPositions = prefs.getString("home_grid_positions", null)?.let { raw ->
                runCatching {
                    val obj = org.json.JSONObject(raw)
                    val m = mutableMapOf<String, String>()
                    val keys = obj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val v = obj.optString(k)
                        if (k.isNotBlank() && v.isNotBlank()) m[k] = v
                    }
                    m
                }.getOrNull()
            } ?: emptyMap(),
            calendarIconKeys = prefs.getString("calendar_icon_keys", null)?.let { raw ->
                runCatching {
                    val obj = org.json.JSONObject(raw)
                    val m = mutableMapOf<String, String>()
                    val keys = obj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val v = obj.optString(k)
                        if (v.isNotBlank()) m[k] = v
                    }
                    m
                }.getOrDefault(emptyMap())
            } ?: emptyMap(),
            calendarColorOverrides = prefs.getString("calendar_color_overrides", null)?.let { raw ->
                runCatching {
                    val obj = org.json.JSONObject(raw)
                    val m = mutableMapOf<String, Int>()
                    val keys = obj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        m[k] = obj.optInt(k, 0)
                    }
                    m
                }.getOrDefault(emptyMap())
            } ?: emptyMap(),
            hiddenMediaAppPackages = prefs.getStringSet("hidden_media_apps", emptySet())?.toSet() ?: emptySet(),
            mediaAppOrder = prefs.getString("media_app_order", null)
                ?.split(",")
                ?.map { it.trim() }
                ?.filter { it.isNotBlank() }
                ?: emptyList(),
            cardCornerRadiusDp = prefs.getFloat("card_corner_radius_dp", 20f).coerceIn(8f, 28f),
            cardShadowLevel = CardShadowLevel.entries.getOrElse(
                prefs.getInt("card_shadow_level", CardShadowLevel.NONE.ordinal)
            ) { CardShadowLevel.NONE },
            customAppLabels = readStringMap(prefs, "custom_app_labels"),
            customAppSwipeUpActions = readStringMap(prefs, "custom_app_swipe_up"),
            customAppSwipeDownActions = readStringMap(prefs, "custom_app_swipe_down"),
            allowHomeRotation = prefs.getBoolean("allow_home_rotation", false),
            useThemedIcons = prefs.getBoolean("use_themed_icons", false),
            pageTransitionStyle = PageTransitionStyle.entries.getOrElse(
                prefs.getInt("page_transition_style", PageTransitionStyle.SLIDE.ordinal)
            ) { PageTransitionStyle.SLIDE },
            folderStyle = FolderStyle.entries.getOrElse(
                prefs.getInt("folder_style", FolderStyle.TRANSLUCENT.ordinal)
            ) { FolderStyle.TRANSLUCENT },
            drawerBackdropAlpha = prefs.getFloat("drawer_backdrop_alpha", 0.62f).coerceIn(0.2f, 0.95f),
            batteryTerrariumEnabled = prefs.getBoolean("battery_terrarium_enabled", false),
            deskBreatheEnabled = prefs.getBoolean("desk_breathe_enabled", false),
            dustLayerEnabled = prefs.getBoolean("dust_layer_enabled", false),
            breatheInLaunchEnabled = prefs.getBoolean("breathe_in_launch_enabled", false),
            moodRibbonEnabled = prefs.getBoolean("mood_ribbon_enabled", false),
            livingClockDigitsEnabled = prefs.getBoolean("living_clock_digits_enabled", false),
            autoSilentDuringMeetings = prefs.getBoolean("auto_silent_during_meetings", false),
            contextualWidgetsEnabled = prefs.getBoolean("contextual_widgets_enabled", false),
            homeWifiSsid = prefs.getString("home_wifi_ssid", "") ?: "",
            homeWifiQuickAccessEnabled = prefs.getBoolean("home_wifi_quick_access_enabled", true),
            weatherEventRemindersEnabled = prefs.getBoolean("weather_event_reminders_enabled", true),
            customDefaultGridOrder = prefs.getString("custom_default_grid_order", null)
                ?.split("|")
                ?.filter { it.isNotBlank() }
                ?.takeIf { it.isNotEmpty() },
            customDefaultGridPositions = prefs.getString("custom_default_grid_positions", null)?.let { raw ->
                runCatching {
                    val o = JSONObject(raw)
                    val m = mutableMapOf<String, String>()
                    val keys = o.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val v = o.optString(k)
                        if (k.isNotBlank() && v.isNotBlank()) m[k] = v
                    }
                    m
                }.getOrNull()
            },
            quickNoteRevealAtMillis = if (prefs.contains("quick_note_reveal_at")) prefs.getLong("quick_note_reveal_at", 0L).takeIf { it > 0L } else null,
            lastLaunchedAt = prefs.getString("last_launched_at_v1", null)
                ?.split(";")
                ?.mapNotNull { entry ->
                    val parts = entry.split("=")
                    val ts = parts.getOrNull(1)?.toLongOrNull()
                    if (parts.size == 2 && parts[0].isNotBlank() && ts != null) parts[0] to ts else null
                }?.toMap() ?: emptyMap(),
            folders = runCatching {
                val raw = prefs.getString("folders_v1", null) ?: return@runCatching emptyList()
                val arr = JSONArray(raw)
                (0 until arr.length()).mapNotNull { i ->
                    val o = arr.optJSONObject(i) ?: return@mapNotNull null
                    val id = o.optString("id")
                    val name = o.optString("name", "Folder")
                    val pkgsArr = o.optJSONArray("packages")
                    val pkgs = if (pkgsArr != null) {
                        (0 until pkgsArr.length()).map { pkgsArr.getString(it) }
                    } else emptyList()
                    if (id.isNotBlank() && pkgs.isNotEmpty()) FolderConfig(id, name, pkgs) else null
                }
            }.getOrDefault(emptyList()),
            favoriteSmartDeviceIds = prefs.getStringSet("favorite_smart_devices", emptySet()) ?: emptySet(),
            hiddenSmartDeviceIds = prefs.getStringSet("hidden_smart_devices", emptySet()) ?: emptySet(),
            collapsedRoomIds = prefs.getStringSet("collapsed_smart_rooms", emptySet()) ?: emptySet(),
            selectedIconPackPackage = prefs.getString("selected_icon_pack", null)?.ifBlank { null },
            preferredMusicApp = PreferredMusicApp.entries.getOrElse(
                prefs.getInt("preferred_music_app", PreferredMusicApp.YOUTUBE_MUSIC.ordinal)
            ) { PreferredMusicApp.YOUTUBE_MUSIC },
            hiddenCalendarIds = hiddenCals,
            customAppCategories = catMap,
            categories = mergedCategories,
            deletedCategoryIds = deletedCatIds,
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
            putBoolean("show_clock_colon", c.showClockColon)
            putFloat("clock_size_scale", c.clockSizeScale)
            putInt("top_clock_style", c.topClockStyle.ordinal)
            putBoolean("use_celsius", c.useCelsius)
            putString("manual_city", c.manualCity)
            putInt("swipe_down_action", c.swipeDownAction.ordinal)
            putInt("duolingo_widget_id", c.duolingoWidgetId)
            putString("pinned_apps", c.pinnedApps.joinToString("|"))
            putString("pinned_apps_v2", c.pinnedApps.joinToString("|"))
            putString("grid_order_v9", c.gridItemOrder.joinToString("|"))
            putBoolean("media_on_left", c.mediaOnLeft)
            putBoolean("gen_wallpaper", c.wallpaperMode == AuraWallpaperMode.PROCEDURAL)
            putInt("wallpaper_mode", c.wallpaperMode.ordinal)
            putInt("procedural_color", c.proceduralColor.ordinal)
            putString("custom_wallpaper_path", c.customWallpaperPath ?: "")
            putString("custom_lock_wallpaper_path", c.customLockWallpaperPath ?: "")
            if (c.customSeedAccentArgb != null) putInt("custom_seed_accent_argb", c.customSeedAccentArgb) else remove("custom_seed_accent_argb")
            if (c.darkAccentArgb != null) putInt("dark_accent_argb", c.darkAccentArgb) else remove("dark_accent_argb")
            if (c.lightAccentArgb != null) putInt("light_accent_argb", c.lightAccentArgb) else remove("light_accent_argb")
            putBoolean("manual_driving_mode", c.manualDrivingMode)
            putBoolean("lock_home_layout", c.lockHomeLayout)
            putBoolean("show_home_icon_labels", c.showHomeIconLabels)
            putBoolean("show_app_cards", c.showAppCards)
            putBoolean("show_hero_header_card", c.showHeroHeaderCard)
            putStringSet("expanded_drawer_categories", c.expandedDrawerCategoryIds)
            putString("smartthings_token", c.smartThingsToken)
            putString("tuya_client_id", c.tuyaClientId)
            putString("tuya_client_secret", c.tuyaClientSecret)
            putString("tuya_region", c.tuyaRegion)
            putInt("drawer_view_mode", c.drawerViewMode.ordinal)
            putBoolean("smart_home_page_enabled", c.smartHomePageEnabled)
            putBoolean("calendar_page_enabled", c.calendarPageEnabled)
            putBoolean("media_page_enabled", c.mediaPageEnabled)
            putBoolean("health_page_enabled", c.healthPageEnabled)
            putString("home_page_order", c.homePageOrder.joinToString(","))
            putString("custom_pages_json", org.json.JSONArray().apply {
                c.customPages.forEach { cp ->
                    put(org.json.JSONObject().apply {
                        put("id", cp.id)
                        put("title", cp.title)
                        put("enabled", cp.enabled)
                        put("cells", org.json.JSONObject().apply {
                            cp.cells.forEach { (k, v) -> put(k, v) }
                        })
                    })
                }
            }.toString())
            putString("home_grid_positions", org.json.JSONObject().apply {
                c.homeGridPositions.forEach { (k, v) -> put(k, v) }
            }.toString())
            putString("calendar_icon_keys", org.json.JSONObject().apply {
                c.calendarIconKeys.forEach { (k, v) -> put(k, v) }
            }.toString())
            putString("calendar_color_overrides", org.json.JSONObject().apply {
                c.calendarColorOverrides.forEach { (k, v) -> put(k, v) }
            }.toString())
            putStringSet("hidden_media_apps", c.hiddenMediaAppPackages)
            putString("media_app_order", c.mediaAppOrder.joinToString(","))
            putFloat("card_corner_radius_dp", c.cardCornerRadiusDp)
            putInt("card_shadow_level", c.cardShadowLevel.ordinal)
            putString("custom_app_labels", org.json.JSONObject().apply {
                c.customAppLabels.forEach { (k, v) -> put(k, v) }
            }.toString())
            putString("custom_app_swipe_up", org.json.JSONObject().apply {
                c.customAppSwipeUpActions.forEach { (k, v) -> put(k, v) }
            }.toString())
            putString("custom_app_swipe_down", org.json.JSONObject().apply {
                c.customAppSwipeDownActions.forEach { (k, v) -> put(k, v) }
            }.toString())
            putBoolean("allow_home_rotation", c.allowHomeRotation)
            putBoolean("use_themed_icons", c.useThemedIcons)
            putInt("page_transition_style", c.pageTransitionStyle.ordinal)
            putInt("folder_style", c.folderStyle.ordinal)
            putFloat("drawer_backdrop_alpha", c.drawerBackdropAlpha)
            putBoolean("battery_terrarium_enabled", c.batteryTerrariumEnabled)
            putBoolean("desk_breathe_enabled", c.deskBreatheEnabled)
            putBoolean("dust_layer_enabled", c.dustLayerEnabled)
            putBoolean("breathe_in_launch_enabled", c.breatheInLaunchEnabled)
            putBoolean("mood_ribbon_enabled", c.moodRibbonEnabled)
            putBoolean("living_clock_digits_enabled", c.livingClockDigitsEnabled)
            putBoolean("auto_silent_during_meetings", c.autoSilentDuringMeetings)
            putBoolean("contextual_widgets_enabled", c.contextualWidgetsEnabled)
            putString("home_wifi_ssid", c.homeWifiSsid)
            putBoolean("home_wifi_quick_access_enabled", c.homeWifiQuickAccessEnabled)
            putBoolean("weather_event_reminders_enabled", c.weatherEventRemindersEnabled)
            if (c.customDefaultGridOrder != null) {
                putString("custom_default_grid_order", c.customDefaultGridOrder.joinToString("|"))
            } else {
                remove("custom_default_grid_order")
            }
            if (c.customDefaultGridPositions != null) {
                putString("custom_default_grid_positions", JSONObject().apply {
                    c.customDefaultGridPositions.forEach { (k, v) -> put(k, v) }
                }.toString())
            } else {
                remove("custom_default_grid_positions")
            }
            if (c.quickNoteRevealAtMillis != null) putLong("quick_note_reveal_at", c.quickNoteRevealAtMillis) else remove("quick_note_reveal_at")
            putString("last_launched_at_v1", c.lastLaunchedAt.entries.joinToString(";") { "${it.key}=${it.value}" })
            putString("folders_v1", JSONArray().apply {
                c.folders.forEach { f ->
                    put(JSONObject().apply {
                        put("id", f.id)
                        put("name", f.name)
                        put("packages", JSONArray(f.packages))
                    })
                }
            }.toString())
            putStringSet("favorite_smart_devices", c.favoriteSmartDeviceIds)
            putStringSet("hidden_smart_devices", c.hiddenSmartDeviceIds)
            putStringSet("collapsed_smart_rooms", c.collapsedRoomIds)
            putBoolean("gyro_balls_enabled", c.gyroBallsEnabled)
            putInt("gyro_balls_color", c.gyroBallsColor.ordinal)
            putBoolean("kinetic_wheel", c.kineticWheelEnabled)
            putBoolean("night_calm", c.nightCalmEnabled)
            putBoolean("android_auto_driving", c.androidAutoDrivingModeEnabled)
            putBoolean("canvas_gestures", c.canvasGesturesEnabled)
            putBoolean("idle_animations_enabled", c.idleAnimationsEnabled)
            putInt("google_gemini_widget_mode", c.googleGeminiWidgetMode.ordinal)
            putString("default_payment_app_pkg", c.defaultPaymentAppPackage)
            putBoolean("hide_status_bar_home", c.hideStatusBarOnHome)
            putInt("clock_font", c.clockFont.ordinal)
            putInt("ui_font", c.uiFont.ordinal)
            putInt("clock_hour_weight", c.clockHourWeight.ordinal)
            putInt("clock_minute_weight_v2", c.clockMinuteWeight.ordinal)
            putInt("clock_layout_preset", c.clockLayoutPreset.ordinal)
            putInt("clock_minute_color", c.clockMinuteColor.ordinal)
            putString("custom_clock_font_path", c.customClockFontPath ?: "")
            putString("custom_ui_font_path", c.customUiFontPath ?: "")
            putString("selected_icon_pack", c.selectedIconPackPackage ?: "")
            putInt("preferred_music_app", c.preferredMusicApp.ordinal)
            putStringSet("hidden_packages", c.hiddenPackages)
            putStringSet("hidden_calendars", c.hiddenCalendarIds)
            putStringSet("deleted_category_ids", c.deletedCategoryIds)
            putString("category_defs_v1", JSONArray().apply {
                c.categories.forEach { cat ->
                    put(JSONObject().apply {
                        put("id", cat.id)
                        put("name", cat.name)
                        put("iconKey", cat.iconKey)
                        put("colorArgb", cat.colorArgb)
                        put("isBuiltIn", cat.isBuiltIn)
                    })
                }
            }.toString())
            putString("custom_categories", c.customAppCategories.entries.joinToString(";") { "${it.key}=${it.value}" })
            putString("quick_note_text", c.quickNoteText)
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
        NimbleThemeProvider.notifyChanged(appContext)
    }

    private fun readStringMap(prefs: android.content.SharedPreferences, key: String): Map<String, String> {
        val raw = prefs.getString(key, null) ?: return emptyMap()
        return runCatching {
            val obj = org.json.JSONObject(raw)
            val m = mutableMapOf<String, String>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = obj.optString(k)
                if (v.isNotBlank()) m[k] = v
            }
            m
        }.getOrDefault(emptyMap())
    }
}
