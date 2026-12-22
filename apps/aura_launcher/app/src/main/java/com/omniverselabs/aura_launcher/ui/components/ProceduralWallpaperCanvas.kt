package com.omniverselabs.aura_launcher.ui.components

import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.lerp
import com.omniverselabs.aura_launcher.data.ProceduralColorOption
import java.util.Calendar
import kotlin.math.cos
import kotlin.math.sin

private const val AURA_AGSL_SHADER = """
    uniform float2 iResolution;
    uniform float iTime;
    uniform float iAudioPulse;
    uniform float3 iColorA;
    uniform float3 iColorB;
    uniform float3 iColorC;

    half4 main(float2 fragCoord) {
        float2 uv = fragCoord / iResolution;
        float t = iTime;
        // Slow Aurora Borealis ribbons (integer time multiples guarantee a seamless 2pi loop)
        float curtain1 = sin(uv.x * 2.6 + uv.y * 1.1 + t) * 0.18;
        float curtain2 = cos(uv.x * 1.7 - uv.y * 2.1 - t) * 0.15;
        float curtain3 = sin(uv.x * 3.8 - uv.y * 0.9 + t * 2.0) * (0.06 + iAudioPulse * 0.04);
        float blend = clamp(uv.y + curtain1 + curtain2 + curtain3, 0.0, 1.0);
        float3 base = mix(iColorA, iColorB, blend);

        float2 orb1 = float2(0.5 + 0.24 * sin(t), 0.34 + 0.16 * cos(t));
        float r1 = 0.72 + 0.06 * sin(t * 2.0);
        float glow1 = smoothstep(r1, 0.0, length(uv - orb1));

        float2 orb2 = float2(0.46 + 0.26 * cos(t), 0.66 + 0.14 * sin(t * 2.0));
        float r2 = 0.62 + 0.05 * cos(t * 2.0);
        float glow2 = smoothstep(r2, 0.0, length(uv - orb2));

        float3 col = mix(base, iColorC, clamp(glow1 * 0.52 + glow2 * 0.34 + iAudioPulse * 0.10, 0.0, 0.85));
        return half4(col, 1.0);
    }
"""

/**
 * Lightweight procedural generative wallpaper:
 * - Android 13+: AGSL RuntimeShader reacting to selected color, sun angle & playing audio pulse.
 * - Android 10-12: Hardware-accelerated Canvas dual-orb drifting gradient fallback.
 */
@Composable
fun ProceduralWallpaperCanvas(
    isAudioPlaying: Boolean,
    colorOption: ProceduralColorOption = ProceduralColorOption.SUN_ANGLE,
    isVisible: Boolean = true,
    albumTintColor: Color? = null,
    weatherCode: Int? = null,
    isBatterySaver: Boolean = false,
    modifier: Modifier = Modifier
) {
    val hour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val (baseA, baseB, baseC) = remember(hour, colorOption) {
        when (colorOption) {
            ProceduralColorOption.SUN_ANGLE -> when (hour) {
                in 6..10 -> Triple(Color(0xFF1A1828), Color(0xFF2D253E), Color(0xFFD98F6C))
                in 11..17 -> Triple(Color(0xFF141824), Color(0xFF1E2A3A), Color(0xFF4F7CAC))
                in 18..21 -> Triple(Color(0xFF1A1423), Color(0xFF2C1E38), Color(0xFFB56576))
                else -> Triple(Color(0xFF0E0F14), Color(0xFF171A26), Color(0xFF3A4468))
            }
            ProceduralColorOption.AURORA_MINT -> Triple(Color(0xFF0B1A16), Color(0xFF13332B), Color(0xFF4CE0B3))
            ProceduralColorOption.ELECTRIC_COBALT -> Triple(Color(0xFF0A1226), Color(0xFF142552), Color(0xFF5D9BFF))
            ProceduralColorOption.CRIMSON_EMBER -> Triple(Color(0xFF1C0D12), Color(0xFF38141E), Color(0xFFF26A63))
            ProceduralColorOption.VIOLET_DUSK -> Triple(Color(0xFF140F24), Color(0xFF271C4A), Color(0xFFA585FF))
            ProceduralColorOption.GOLDEN_HOUR -> Triple(Color(0xFF1D150C), Color(0xFF362613), Color(0xFFF2B45C))
            ProceduralColorOption.MONO_GRAPHITE -> Triple(Color(0xFF0E0F12), Color(0xFF1D1F26), Color(0xFF6C7489))
        }
    }
    val colorA = if (isAudioPlaying && albumTintColor != null) lerp(baseA, albumTintColor, 0.28f) else baseA
    val colorB = if (isAudioPlaying && albumTintColor != null) lerp(baseB, albumTintColor, 0.35f) else baseB
    val colorC = if (isAudioPlaying && albumTintColor != null) lerp(baseC, albumTintColor, 0.45f) else baseC

    val time = if (isVisible && !isBatterySaver) {
        rememberInfiniteTransition(label = "gen_wall").animateFloat(
            initialValue = 0f,
            targetValue = 6.2831855f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = if (isAudioPlaying) 64_000 else 96_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "shader_time"
        ).value
    } else 0f

    val audioPulse = if (isAudioPlaying && !isBatterySaver) 1f else 0f

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val shader = remember { RuntimeShader(AURA_AGSL_SHADER) }
        Canvas(modifier = modifier.fillMaxSize()) {
            shader.setFloatUniform("iResolution", size.width, size.height)
            shader.setFloatUniform("iTime", time)
            shader.setFloatUniform("iAudioPulse", audioPulse)
            shader.setFloatUniform("iColorA", colorA.red, colorA.green, colorA.blue)
            shader.setFloatUniform("iColorB", colorB.red, colorB.green, colorB.blue)
            shader.setFloatUniform("iColorC", colorC.red, colorC.green, colorC.blue)
            drawRect(brush = ShaderBrush(shader))
            if (!isBatterySaver && weatherCode != null) {
                drawWeatherParticles(weatherCode, time)
            }
        }
    } else {
        Canvas(modifier = modifier.fillMaxSize()) {
            val cx1 = size.width * (0.5f + 0.24f * sin(time))
            val cy1 = size.height * (0.34f + 0.16f * cos(time))
            val cx2 = size.width * (0.46f + 0.26f * cos(time))
            val cy2 = size.height * (0.66f + 0.14f * sin(time * 2f))
            drawRect(
                brush = Brush.verticalGradient(listOf(colorA, colorB))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(colorC.copy(alpha = if (isAudioPlaying) 0.48f else 0.36f), Color.Transparent),
                    center = Offset(cx1, cy1),
                    radius = size.maxDimension * 0.65f
                ),
                center = Offset(cx1, cy1),
                radius = size.maxDimension * 0.65f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(colorC.copy(alpha = if (isAudioPlaying) 0.34f else 0.24f), Color.Transparent),
                    center = Offset(cx2, cy2),
                    radius = size.maxDimension * 0.55f
                ),
                center = Offset(cx2, cy2),
                radius = size.maxDimension * 0.55f
            )
            if (!isBatterySaver && weatherCode != null) {
                drawWeatherParticles(weatherCode, time)
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawWeatherParticles(
    weatherCode: Int,
    time: Float
) {
    val isRain = weatherCode in 51..67 || weatherCode in 80..82 || weatherCode in 95..99
    val isClear = weatherCode <= 1
    when {
        isRain -> {
            // Subtle diagonal rain streaks drifting downward
            val count = 18
            for (i in 0 until count) {
                val seed = (i * 0.6180339f) % 1f
                val progress = ((time / 6.2831855f) * 3.5f + seed * 4.7f) % 1f
                val x = ((seed * 1.31f + i * 0.07f) % 1f) * size.width
                val y = progress * (size.height + 80f) - 40f
                drawLine(
                    color = Color(0xFF96C7FA).copy(alpha = 0.09f),
                    start = Offset(x, y),
                    end = Offset(x - 10f, y + 34f),
                    strokeWidth = 1.6f,
                    cap = StrokeCap.Round
                )
            }
        }
        isClear -> {
            // Gentle warm bokeh flecks
            val count = 10
            for (i in 0 until count) {
                val seed = (i * 0.6180339f) % 1f
                val x = ((seed * 0.93f + 0.05f) % 1f) * size.width + sin(time + i) * 18f
                val y = ((i * 0.17f + 0.08f) % 0.85f) * size.height + cos(time * 0.8f + i) * 14f
                drawCircle(
                    color = Color(0xFFF7D488).copy(alpha = 0.06f),
                    radius = (18f + (i % 4) * 12f),
                    center = Offset(x, y)
                )
            }
        }
        else -> {
            // Soft slow mist orbs for cloudy / foggy weather
            val count = 6
            for (i in 0 until count) {
                val x = ((i * 0.21f + 0.1f) % 1f) * size.width + sin(time * 0.6f + i * 1.3f) * 30f
                val y = ((i * 0.16f + 0.12f) % 0.7f) * size.height
                drawCircle(
                    color = Color.White.copy(alpha = 0.035f),
                    radius = (90f + (i % 3) * 35f),
                    center = Offset(x, y)
                )
            }
        }
    }
}
