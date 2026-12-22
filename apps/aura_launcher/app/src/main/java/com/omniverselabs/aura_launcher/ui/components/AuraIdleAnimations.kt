package com.omniverselabs.aura_launcher.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Calm, battery-gated ambient weather icon.
 * Allocates zero infinite transition frames when [active] is false.
 */
@Composable
fun AnimatedWeatherIcon(
    weatherCode: Int,
    isDay: Boolean,
    tint: Color,
    size: Dp = 26.dp,
    active: Boolean = true,
    modifier: Modifier = Modifier
) {
    val transition = if (active) rememberInfiniteTransition(label = "weather_idle") else null
    val cycle = transition?.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "weather_cycle"
    )?.value ?: 0f
    val slowRot = transition?.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sun_rot"
    )?.value ?: 0f

    val twoPi = (PI * 2.0).toFloat()
    val sway = if (active) sin(cycle * twoPi).toFloat() else 0f

    Canvas(
        modifier = modifier
            .size(size)
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    ) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f

        val isClear = weatherCode == 0
        val isFog = weatherCode in listOf(45, 48)
        val isRain = weatherCode in 51..67 || weatherCode in 80..82
        val isSnow = weatherCode in 71..77 || weatherCode in 85..86
        val isThunder = weatherCode in 95..99
        val isPartlyCloudy = weatherCode in 1..2

        when {
            isClear && isDay -> {
                val sunColor = Color(0xFFF6BF26)
                val coreR = w * (0.21f + 0.025f * sway)
                val pulseRing = (cycle * 1.4f) % 1f
                drawCircle(
                    color = sunColor.copy(alpha = (1f - pulseRing) * 0.24f),
                    radius = w * (0.28f + pulseRing * 0.20f),
                    center = Offset(cx, cy * 0.92f)
                )
                drawCircle(
                    color = sunColor.copy(alpha = 0.28f + 0.08f * sway),
                    radius = coreR * 1.52f,
                    center = Offset(cx, cy * 0.92f)
                )
                drawCircle(color = sunColor, radius = coreR, center = Offset(cx, cy * 0.92f))
                rotate(degrees = slowRot, pivot = Offset(cx, cy * 0.92f)) {
                    for (i in 0..7) {
                        val a = (i * 45.0 * PI / 180.0).toFloat()
                        val r1 = w * 0.30f
                        val r2 = w * (0.43f + (if (i % 2 == 0) 0.035f else -0.02f) * sway)
                        drawLine(
                            color = sunColor,
                            start = Offset(cx + cos(a) * r1, cy * 0.92f + sin(a) * r1),
                            end = Offset(cx + cos(a) * r2, cy * 0.92f + sin(a) * r2),
                            strokeWidth = w * 0.075f,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }

            isClear && !isDay -> {
                // True crescent moon + twinkling sparkle stars
                val moonColor = Color(0xFF99A9F7)
                val driftY = h * 0.04f * sway
                val moonCenter = Offset(cx - w * 0.04f, cy * 0.92f + driftY)
                drawCircle(color = moonColor.copy(alpha = 0.22f + 0.06f * sway), radius = w * 0.40f, center = moonCenter)
                rotate(degrees = sway * 10f, pivot = moonCenter) {
                    drawCircle(color = moonColor, radius = w * 0.29f, center = moonCenter)
                    drawCircle(
                        color = Color.Black,
                        radius = w * 0.24f,
                        center = Offset(moonCenter.x + w * 0.14f, moonCenter.y - h * 0.07f),
                        blendMode = BlendMode.Clear
                    )
                }
                val starAlpha1 = (0.30f + 0.70f * ((sin(cycle * twoPi * 2f) + 1f) / 2f)).coerceIn(0.25f, 1f)
                val starAlpha2 = (0.30f + 0.70f * ((sin(cycle * twoPi * 2f + 2.1f) + 1f) / 2f)).coerceIn(0.25f, 1f)
                val starAlpha3 = (0.30f + 0.70f * ((sin(cycle * twoPi * 2f + 4.2f) + 1f) / 2f)).coerceIn(0.25f, 1f)
                val starAlpha4 = (0.25f + 0.75f * ((sin(cycle * twoPi * 3f + 1.0f) + 1f) / 2f)).coerceIn(0.20f, 1f)
                drawCircle(color = Color(0xFFE6ECFF).copy(alpha = starAlpha1), radius = w * 0.062f, center = Offset(w * 0.79f, h * 0.20f))
                drawCircle(color = Color(0xFFE6ECFF).copy(alpha = starAlpha2), radius = w * 0.048f, center = Offset(w * 0.19f, h * 0.24f))
                drawCircle(color = Color(0xFFE6ECFF).copy(alpha = starAlpha3), radius = w * 0.042f, center = Offset(w * 0.75f, h * 0.56f))
                drawCircle(color = Color(0xFFE6ECFF).copy(alpha = starAlpha4), radius = w * 0.035f, center = Offset(w * 0.24f, h * 0.62f))
            }

            else -> {
                val isStrike = isThunder && active && (cycle in 0.16f..0.24f || cycle in 0.28f..0.35f)
                val stormJitterX = if (isStrike) w * 0.025f * sin(cycle * twoPi * 18f).toFloat() else 0f
                val cloudDriftX = w * 0.075f * sway + stormJitterX
                val backCloudDriftX = -w * 0.055f * sway

                // Optional peeking sun with soft rays behind partly cloudy
                if (isPartlyCloudy && isDay) {
                    val sunPivot = Offset(w * 0.68f, h * 0.28f)
                    drawCircle(color = Color(0xFFF6BF26).copy(alpha = 0.22f + 0.08f * sway), radius = w * 0.28f, center = sunPivot)
                    rotate(degrees = slowRot, pivot = sunPivot) {
                        for (i in 0..5) {
                            val a = (i * 60.0 * PI / 180.0).toFloat()
                            drawLine(
                                color = Color(0xFFF6BF26),
                                start = Offset(sunPivot.x + cos(a) * w * 0.18f, sunPivot.y + sin(a) * w * 0.18f),
                                end = Offset(sunPivot.x + cos(a) * w * 0.26f, sunPivot.y + sin(a) * w * 0.26f),
                                strokeWidth = w * 0.055f,
                                cap = StrokeCap.Round
                            )
                        }
                        drawCircle(color = Color(0xFFF6BF26), radius = w * 0.16f, center = sunPivot)
                    }
                }

                // Bright sky flash halo behind cloud on thunder strike
                if (isStrike) {
                    drawCircle(
                        color = Color(0xFFFFE082).copy(alpha = 0.36f),
                        radius = w * 0.44f,
                        center = Offset(cx + cloudDriftX, h * 0.46f)
                    )
                }

                // Subtle back cloud for depth on overcast / rain / fog
                val cloudY = if (isRain || isSnow || isThunder) h * 0.38f else if (isFog) h * 0.36f else h * 0.48f
                val cloudColor = when {
                    isStrike -> Color(0xFFB0BEC5)
                    isThunder -> Color(0xFF6E8591)
                    isRain -> Color(0xFF8AA2B0)
                    isFog -> Color(0xFF90A4AE)
                    else -> tint
                }
                if (!isPartlyCloudy && !isThunder) {
                    drawCircle(
                        color = cloudColor.copy(alpha = 0.45f),
                        radius = w * 0.17f,
                        center = Offset(w * 0.68f + backCloudDriftX, cloudY - h * 0.08f)
                    )
                }
                // Soft rounded cloud silhouette
                drawCircle(color = cloudColor, radius = w * 0.21f, center = Offset(w * 0.34f + cloudDriftX, cloudY))
                drawCircle(color = cloudColor, radius = w * 0.25f, center = Offset(w * 0.52f + cloudDriftX, cloudY - h * 0.09f))
                drawCircle(color = cloudColor, radius = w * 0.18f, center = Offset(w * 0.70f + cloudDriftX, cloudY + h * 0.02f))
                drawRoundRect(
                    color = cloudColor,
                    topLeft = Offset(w * 0.19f + cloudDriftX, cloudY - h * 0.02f),
                    size = Size(w * 0.62f, h * 0.23f),
                    cornerRadius = CornerRadius(w * 0.13f, w * 0.13f)
                )

                if (isFog) {
                    for (i in 0..2) {
                        val mistShift = w * 0.08f * sin(cycle * twoPi + i * 1.4f).toFloat()
                        val my = h * (0.64f + i * 0.11f)
                        drawLine(
                            color = tint.copy(alpha = 0.62f - i * 0.12f),
                            start = Offset(w * 0.20f + mistShift, my),
                            end = Offset(w * 0.80f + mistShift, my),
                            strokeWidth = w * 0.065f,
                            cap = StrokeCap.Round
                        )
                    }
                }

                if (isRain) {
                    val rainColor = Color(0xFF64B5F6)
                    for (i in 0..4) {
                        val dropT = (cycle * 3.5f + i * 0.20f) % 1f
                        val dx = w * (0.22f + i * 0.14f) + cloudDriftX * 0.35f - dropT * w * 0.08f
                        val dy = h * (0.55f + dropT * 0.30f)
                        val dropAlpha = (1f - dropT * 0.82f).coerceIn(0.12f, 1f)
                        drawLine(
                            color = rainColor.copy(alpha = dropAlpha),
                            start = Offset(dx, dy),
                            end = Offset(dx - w * 0.05f, dy + h * 0.13f),
                            strokeWidth = w * 0.066f,
                            cap = StrokeCap.Round
                        )
                        // Subtle splash ripple near bottom as drop completes
                        if (dropT > 0.78f) {
                            val splashT = (dropT - 0.78f) / 0.22f
                            drawCircle(
                                color = rainColor.copy(alpha = (1f - splashT) * 0.55f),
                                radius = w * (0.025f + splashT * 0.045f),
                                center = Offset(dx - w * 0.05f, h * 0.88f)
                            )
                        }
                    }
                }

                if (isSnow) {
                    val snowColor = Color(0xFFCBE6FF)
                    for (i in 0..5) {
                        val flakeT = (cycle * 2.2f + i * 0.165f) % 1f
                        val fx = w * (0.18f + i * 0.125f) + sin(flakeT * twoPi * 1.6f + i * 1.3f).toFloat() * w * 0.06f
                        val fy = h * (0.54f + flakeT * 0.34f)
                        val flakeAlpha = (1f - flakeT * 0.82f).coerceIn(0.15f, 1f)
                        val r = if (i % 2 == 0) w * 0.055f else w * 0.040f
                        drawCircle(color = snowColor.copy(alpha = flakeAlpha), radius = r, center = Offset(fx, fy))
                    }
                }

                if (isThunder) {
                    // Angled rain streaks flanking the bolt
                    val rainColor = Color(0xFF64B5F6)
                    for (i in listOf(0, 1)) {
                        val dropT = (cycle * 4f + i * 0.5f) % 1f
                        val baseX = if (i == 0) w * 0.26f else w * 0.74f
                        val dx = baseX - dropT * w * 0.06f
                        val dy = h * (0.56f + dropT * 0.28f)
                        drawLine(
                            color = rainColor.copy(alpha = (1f - dropT) * 0.85f),
                            start = Offset(dx, dy),
                            end = Offset(dx - w * 0.04f, dy + h * 0.12f),
                            strokeWidth = w * 0.055f,
                            cap = StrokeCap.Round
                        )
                    }
                    // Double-strike animated lightning bolt
                    val flash = if (isStrike) 1f else 0.48f
                    val bolt = Path().apply {
                        moveTo(w * 0.56f + stormJitterX, h * 0.50f)
                        lineTo(w * 0.41f + stormJitterX, h * 0.70f)
                        lineTo(w * 0.53f + stormJitterX, h * 0.70f)
                        lineTo(w * 0.45f + stormJitterX, h * 0.90f)
                    }
                    drawPath(
                        path = bolt,
                        color = (if (isStrike) Color(0xFFFFF176) else Color(0xFFFFD54F)).copy(alpha = flash),
                        style = Stroke(width = w * (if (isStrike) 0.095f else 0.075f), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
            }
        }
    }
}

/**
 * Calm pulsing live indicator dot (used on ongoing Calendar events, Next Event, and Parked car).
 */
@Composable
fun PulsingLiveDot(
    color: Color,
    size: Dp = 7.dp,
    active: Boolean = true,
    modifier: Modifier = Modifier
) {
    val pulse = if (active) {
        rememberInfiniteTransition(label = "live_dot").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1900, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "live_dot_t"
        ).value
    } else 0f

    Canvas(modifier = modifier.size(size * 2.2f)) {
        val c = Offset(this.size.width / 2f, this.size.height / 2f)
        val baseR = size.toPx() / 2f
        if (active) {
            drawCircle(
                color = color.copy(alpha = (1f - pulse) * 0.45f),
                radius = baseR * (1f + pulse * 1.15f),
                center = c
            )
        }
        drawCircle(color = color, radius = baseR, center = c)
    }
}

/**
 * Smooth 3-bar mini equalizer wave shown while audio is actively playing on Media Hub.
 */
@Composable
fun MiniEqualizerBars(
    color: Color,
    active: Boolean,
    modifier: Modifier = Modifier
) {
    val tr = if (active) rememberInfiniteTransition(label = "eq_bars") else null
    val h1 = tr?.animateFloat(
        initialValue = 0.28f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(680), RepeatMode.Reverse),
        label = "eq1"
    )?.value ?: 0.35f
    val h2 = tr?.animateFloat(
        initialValue = 0.92f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(820), RepeatMode.Reverse),
        label = "eq2"
    )?.value ?: 0.65f
    val h3 = tr?.animateFloat(
        initialValue = 0.38f,
        targetValue = 0.88f,
        animationSpec = infiniteRepeatable(tween(740), RepeatMode.Reverse),
        label = "eq3"
    )?.value ?: 0.45f

    Row(
        modifier = modifier.size(width = 16.dp, height = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        listOf(h1, h2, h3).forEach { frac ->
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .fillMaxHeight(frac.coerceIn(0.2f, 1f))
                    .clip(RoundedCornerShape(2.dp))
                    .background(color)
            )
        }
    }
}

/**
 * Calm vertical fill wave indicator for low battery or active hydration surfaces.
 */
@Composable
fun LiquidWaveLine(
    color: Color,
    active: Boolean,
    modifier: Modifier = Modifier
) {
    val phase = if (active) {
        rememberInfiniteTransition(label = "liquid_wave").animateFloat(
            initialValue = 0f,
            targetValue = (PI * 2.0).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "wave_phase"
        ).value
    } else 0f

    Canvas(modifier = modifier) {
        val w = this.size.width
        val h = this.size.height
        if (w <= 4f || h <= 2f) return@Canvas
        val path = Path().apply {
            val steps = 20
            for (i in 0..steps) {
                val t = i.toFloat() / steps.toFloat()
                val x = t * w
                val y = h * 0.5f + sin(t * (PI * 3.0).toFloat() + phase).toFloat() * (h * 0.24f)
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(path = path, color = color)
    }
}
