package com.omniverselabs.aura_launcher

import android.app.Notification
import android.app.NotificationManager
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.omniverselabs.aura_launcher.data.AppCategory
import com.omniverselabs.aura_launcher.data.AppRepository
import com.omniverselabs.aura_launcher.data.AuraMediaNotificationListener
import com.omniverselabs.aura_launcher.data.CalendarRepository
import com.omniverselabs.aura_launcher.data.CanvasGestureRecognizer
import com.omniverselabs.aura_launcher.data.CanvasRecognitionResult
import com.omniverselabs.aura_launcher.data.CanvasShape
import com.omniverselabs.aura_launcher.data.ContextEngine
import com.omniverselabs.aura_launcher.data.ContextualMode
import com.omniverselabs.aura_launcher.data.GatedTiltSensor
import com.omniverselabs.aura_launcher.data.IconPackManager
import com.omniverselabs.aura_launcher.data.LauncherConfig
import com.omniverselabs.aura_launcher.data.SoundRingerMode
import com.omniverselabs.aura_launcher.data.SystemTogglesManager
import com.omniverselabs.aura_launcher.data.WeatherRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class AuraLauncherUnitTest {

    @Test
    fun parseOpenMeteoJson_parsesTemperatureAndDayFlag() {
        val sample = """
            {
              "current": {
                "temperature_2m": 24.4,
                "weather_code": 2,
                "is_day": 1
              }
            }
        """.trimIndent()

        val parsed = WeatherRepository.parseOpenMeteoJson(sample)
        assertNotNull(parsed)
        assertEquals(24.4, parsed!!.temperatureCelsius, 0.01)
        assertEquals(2, parsed.weatherCode)
        assertTrue(parsed.isDay)
        assertEquals("24°", parsed.formattedTemp(useCelsius = true))
        assertEquals("76°", parsed.formattedTemp(useCelsius = false))
    }

    @Test
    fun soundModeCycle_cyclesAllThreeStates() {
        assertEquals(SoundRingerMode.VIBRATE, SystemTogglesManager.nextSoundMode(SoundRingerMode.SOUND))
        assertEquals(SoundRingerMode.MUTE, SystemTogglesManager.nextSoundMode(SoundRingerMode.VIBRATE))
        assertEquals(SoundRingerMode.SOUND, SystemTogglesManager.nextSoundMode(SoundRingerMode.MUTE))
    }

    @Test
    fun appClassification_mapsCorePackagesCorrectly() {
        assertEquals(AppCategory.SOCIAL, AppRepository.classifyApp("com.whatsapp", null))
        assertEquals(AppCategory.GAMES, AppRepository.classifyApp("com.nvsgames.snap", null))
        assertEquals(AppCategory.GAMES, AppRepository.classifyApp("com.netmarble.mherosgb", null))
        assertEquals(AppCategory.TRAVEL, AppRepository.classifyApp("com.google.android.apps.maps", null))
        assertEquals(AppCategory.MEDIA, AppRepository.classifyApp("com.google.android.apps.photos", null))
    }

    @Test
    fun calendarContrast_returnsHighContrastForeground() {
        val darkBlue = Color(0xFF1E4ED8)
        val brightAmber = Color(0xFFF6C244)
        assertEquals(Color(0xFFFDFDFE), CalendarRepository.contrastTextColor(darkBlue))
        assertEquals(Color(0xFF111318), CalendarRepository.contrastTextColor(brightAmber))
    }

    @Test
    fun mathEvaluator_evaluatesArithmeticAndRejectsInvalid() {
        assertEquals("168", CanvasGestureRecognizer.evaluateMathExpression("24*7"))
        assertEquals("5", CanvasGestureRecognizer.evaluateMathExpression("(10+5)/3"))
        assertNull(CanvasGestureRecognizer.evaluateMathExpression("whatsapp"))
        assertNull(CanvasGestureRecognizer.evaluateMathExpression("10/0"))
    }

    @Test
    fun canvasRecognizer_detectsCircleShape() {
        val circlePoints = (0..32).map { i ->
            val a = (i / 32f) * (2f * PI.toFloat())
            Offset(300f + 120f * cos(a), 400f + 120f * sin(a))
        }
        val match = CanvasGestureRecognizer.recognize(circlePoints)
        assertTrue(match is CanvasRecognitionResult.ShapeMatch)
        assertEquals(CanvasShape.CIRCLE, (match as CanvasRecognitionResult.ShapeMatch).shape)
    }

    @Test
    fun gatedTiltSensor_enforcesLowPassAndDeadZone() {
        assertEquals(0f, GatedTiltSensor.applyDeadZone(10f), 0.01f)
        assertEquals(0f, GatedTiltSensor.applyDeadZone(-11.9f), 0.01f)
        assertEquals(3f, GatedTiltSensor.applyDeadZone(15f), 0.01f)
        val filtered = GatedTiltSensor.lowPass(0f, 10f, 0.18f)
        assertEquals(1.8f, filtered, 0.01f)
    }

    @Test
    fun launcherConfig_jsonRoundTripPreservesState() {
        val original = LauncherConfig(
            generativeWallpaperEnabled = true,
            kineticWheelEnabled = false,
            hiddenPackages = setOf("com.example.secret"),
            customAppCategories = mapOf("com.whatsapp" to AppCategory.PRODUCTIVITY.name)
        )
        val json = LauncherConfig.toJson(original)
        val restored = LauncherConfig.fromJson(json)
        assertNotNull(restored)
        assertTrue(restored!!.generativeWallpaperEnabled)
        assertEquals(false, restored.kineticWheelEnabled)
        assertTrue("com.example.secret" in restored.hiddenPackages)
        assertEquals(AppCategory.PRODUCTIVITY.name, restored.customAppCategories["com.whatsapp"])
    }

    @Test
    fun appRepository_classifiesNewCategories() {
        assertEquals(AppCategory.ZONECTA, AppRepository.classifyApp("com.zoho.crm", null))
        assertEquals(AppCategory.BANKING, AppRepository.classifyApp("com.mercadopago.wallet", null))
        assertEquals(AppCategory.WORK, AppRepository.classifyApp("com.google.android.apps.playconsole", null))
        assertEquals(AppCategory.WORK, AppRepository.classifyApp("com.omniverselabs.aura_launcher", null))
        assertEquals(AppCategory.SHOPPING, AppRepository.classifyApp("com.mercadolibre", null))
        assertEquals(AppCategory.SMART_HOME, AppRepository.classifyApp("com.google.android.apps.chromecast.app", null))
    }

    @Test
    fun contextEngine_selectsAudioAndNightCalmModes() {
        assertEquals(
            ContextualMode.AUDIO_FOCUS,
            ContextEngine.selectContextualMode(hasAudio = true, hourOfDay = 14, nightCalm = true)
        )
        assertEquals(
            ContextualMode.NIGHT_CALM,
            ContextEngine.selectContextualMode(hasAudio = false, hourOfDay = 23, nightCalm = true)
        )
        assertEquals(
            ContextualMode.NORMAL,
            ContextEngine.selectContextualMode(hasAudio = false, hourOfDay = 14, nightCalm = true)
        )
    }

    @Test
    fun iconPackManager_parsesComponentAndLooksUpDrawable() {
        val component = IconPackManager.extractComponentKey("ComponentInfo{com.whatsapp/com.whatsapp.Main}")
        assertEquals("com.whatsapp/com.whatsapp.main", component)
        val map = mapOf(
            "com.whatsapp/com.whatsapp.main" to "whatsapp",
            "com.whatsapp" to "whatsapp_alt"
        )
        assertEquals("whatsapp", IconPackManager.lookupDrawableName(map, "com.whatsapp", "com.whatsapp.Main"))
        assertEquals("whatsapp_alt", IconPackManager.lookupDrawableName(map, "com.whatsapp", null))
    }

    @Test
    fun launcherConfig_androidAutoDrivingModeRoundTrip() {
        val original = LauncherConfig(
            androidAutoDrivingModeEnabled = false,
            showClockColon = false,
            clockSizeScale = 0.8f
        )
        val restored = LauncherConfig.fromJson(LauncherConfig.toJson(original))
        assertEquals(false, restored?.androidAutoDrivingModeEnabled)
        assertEquals(false, restored?.showClockColon)
        assertEquals(0.8f, restored?.clockSizeScale ?: 0f, 0.001f)
        assertEquals(true, LauncherConfig().androidAutoDrivingModeEnabled)
        assertEquals(true, LauncherConfig().showClockColon)
        assertEquals(1.0f, LauncherConfig().clockSizeScale, 0.001f)
    }

    @Test
    fun notificationListener_filtersMinimizedNotifications() {
        assertTrue(
            AuraMediaNotificationListener.isMinimizedImportance(
                importance = NotificationManager.IMPORTANCE_MIN,
                isAmbient = false,
                legacyPriority = Notification.PRIORITY_DEFAULT
            )
        )
        assertTrue(
            AuraMediaNotificationListener.isMinimizedImportance(
                importance = NotificationManager.IMPORTANCE_LOW,
                isAmbient = true,
                legacyPriority = Notification.PRIORITY_DEFAULT
            )
        )
        assertEquals(
            false,
            AuraMediaNotificationListener.isMinimizedImportance(
                importance = NotificationManager.IMPORTANCE_LOW,
                isAmbient = false,
                legacyPriority = Notification.PRIORITY_DEFAULT
            )
        )
        assertTrue(
            AuraMediaNotificationListener.isMinimizedImportance(
                importance = null,
                isAmbient = false,
                legacyPriority = Notification.PRIORITY_MIN
            )
        )
        assertEquals(
            false,
            AuraMediaNotificationListener.isMinimizedImportance(
                importance = null,
                isAmbient = false,
                legacyPriority = Notification.PRIORITY_DEFAULT
            )
        )
    }

    @Test
    fun systemToggles_formatsChargeEta() {
        assertNull(SystemTogglesManager.formatChargeEta(null))
        assertNull(SystemTogglesManager.formatChargeEta(0))
        assertEquals("40m", SystemTogglesManager.formatChargeEta(40))
        assertEquals("2h", SystemTogglesManager.formatChargeEta(120))
        assertEquals("1h25m", SystemTogglesManager.formatChargeEta(85))
    }

    @Test
    fun weatherState_parsesFeelsLikeAndConditionLabel() {
        val sample = """
            {
              "current": {
                "temperature_2m": 24.4,
                "apparent_temperature": 26.8,
                "weather_code": 61,
                "is_day": 1,
                "wind_speed_10m": 12.5
              }
            }
        """.trimIndent()
        val parsed = WeatherRepository.parseOpenMeteoJson(sample)
        assertNotNull(parsed)
        assertEquals("27°", parsed!!.formattedFeelsLike(useCelsius = true))
        assertEquals("Rain", parsed.conditionLabel())
    }
}
