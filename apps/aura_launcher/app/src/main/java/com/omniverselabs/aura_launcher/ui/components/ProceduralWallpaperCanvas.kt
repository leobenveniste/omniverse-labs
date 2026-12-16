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
        float wave1 = sin(uv.x * 3.2 + iTime * (0.4 + iAudioPulse * 0.6)) * 0.25;
        float wave2 = cos(uv.y * 2.8 - iTime * 0.3) * 0.25;
        float blend = clamp(uv.y + wave1 + wave2, 0.0, 1.0);
        float3 base = mix(iColorA, iColorB, blend);
        float glow = smoothstep(0.65, 0.0, length(uv - float2(0.5 + 0.15 * sin(iTime * 0.25), 0.35)));
        float3 col = mix(base, iColorC, glow * (0.45 + iAudioPulse * 0.25));
        return half4(col, 1.0);
    }
"""

/**
 * Lightweight procedural generative wallpaper:
 * - Android 13+: AGSL RuntimeShader reacting to sun angle (time-of-day) & playing audio pulse.
 * - Android 10-12: Hardware-accelerated Canvas gradient fallback.
 */
@Composable
fun ProceduralWallpaperCanvas(
    isAudioPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val hour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val (colorA, colorB, colorC) = remember(hour) {
        when (hour) {
            in 6..10 -> Triple(Color(0xFF1A1828), Color(0xFF2D253E), Color(0xFFD98F6C)) // Dawn
            in 11..17 -> Triple(Color(0xFF141824), Color(0xFF1E2A3A), Color(0xFF4F7CAC)) // Day
            in 18..21 -> Triple(Color(0xFF1A1423), Color(0xFF2C1E38), Color(0xFFB56576)) // Sunset
            else -> Triple(Color(0xFF0E0F14), Color(0xFF171A26), Color(0xFF3A4468)) // Night
        }
    }

    val time by rememberInfiniteTransition(label = "gen_wall").animateFloat(
        initialValue = 0f,
        targetValue = 62.83f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isAudioPlaying) 24_000 else 48_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shader_time"
    )

    val audioPulse = if (isAudioPlaying) 1f else 0f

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
        }
    } else {
        Canvas(modifier = modifier.fillMaxSize()) {
            val cx = size.width * (0.5f + 0.14f * sin(time * 0.25f))
            val cy = size.height * (0.35f + 0.08f * cos(time * 0.2f))
            drawRect(
                brush = Brush.verticalGradient(listOf(colorA, colorB))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(colorC.copy(alpha = if (isAudioPlaying) 0.36f else 0.24f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = size.maxDimension * 0.65f
                ),
                center = Offset(cx, cy),
                radius = size.maxDimension * 0.65f
            )
        }
    }
}
