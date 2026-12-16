package com.omniverselabs.aura_launcher

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.omniverselabs.aura_launcher.data.AppCategory
import com.omniverselabs.aura_launcher.data.AppRepository
import com.omniverselabs.aura_launcher.data.CalendarRepository
import com.omniverselabs.aura_launcher.data.CanvasGestureRecognizer
import com.omniverselabs.aura_launcher.data.CanvasRecognitionResult
import com.omniverselabs.aura_launcher.data.CanvasShape
import com.omniverselabs.aura_launcher.data.ContextEngine
import com.omniverselabs.aura_launcher.data.ContextualMode
import com.omniverselabs.aura_launcher.data.GatedTiltSensor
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
            customAppCategories = mapOf("com.whatsapp" to AppCategory.PRODUCTIVITY)
        )
        val json = LauncherConfig.toJson(original)
        val restored = LauncherConfig.fromJson(json)
        assertNotNull(restored)
        assertTrue(restored!!.generativeWallpaperEnabled)
        assertEquals(false, restored.kineticWheelEnabled)
        assertTrue("com.example.secret" in restored.hiddenPackages)
        assertEquals(AppCategory.PRODUCTIVITY, restored.customAppCategories["com.whatsapp"])
    }

    @Test
    fun contextEngine_selectsCommuteAndAudioModes() {
        assertEquals(
            ContextualMode.COMMUTE_CAR,
            ContextEngine.selectContextualMode(hasAudio = true, isCar = true, hourOfDay = 14, commuteAuto = true, nightCalm = true)
        )
        assertEquals(
            ContextualMode.AUDIO_FOCUS,
            ContextEngine.selectContextualMode(hasAudio = true, isCar = false, hourOfDay = 14, commuteAuto = true, nightCalm = true)
        )
        assertEquals(
            ContextualMode.NIGHT_CALM,
            ContextEngine.selectContextualMode(hasAudio = false, isCar = false, hourOfDay = 23, commuteAuto = true, nightCalm = true)
        )
    }
}
