package com.omniverselabs.aura_launcher.ui.components

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.omniverselabs.aura_launcher.data.GyroBallColorOption
import kotlin.math.sqrt

private class PhysicsBall(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val radius: Float,
    val colorIndex: Int
)

private val pastelMixPalette = listOf(
    Color(0xFFF79489),
    Color(0xFF9BE7B0),
    Color(0xFF99A9F7),
    Color(0xFFF7C86A),
    Color(0xFFB799F7),
    Color(0xFF92DFF2)
)

@Composable
fun GyroBallsOverlay(
    colorOption: GyroBallColorOption,
    obstacles: List<Rect> = emptyList(),
    isVisible: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val density = LocalDensity.current

    var isResumed by remember { mutableStateOf(true) }
    var gravityX by remember { mutableStateOf(0f) }
    var gravityY by remember { mutableStateOf(4.5f) }
    var pendingImpulseVx by remember { mutableStateOf(0f) }
    var pendingImpulseVy by remember { mutableStateOf(0f) }
    var frameTick by remember { mutableLongStateOf(0L) }
    var containerTopLeft by remember { mutableStateOf(Offset.Zero) }
    val localObstacles = remember(obstacles, containerTopLeft) {
        obstacles.map { r ->
            Rect(
                left = r.left - containerTopLeft.x,
                top = r.top - containerTopLeft.y,
                right = r.right - containerTopLeft.x,
                bottom = r.bottom - containerTopLeft.y
            )
        }
    }
    val currentObstacles by androidx.compose.runtime.rememberUpdatedState(localObstacles)

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> isResumed = true
                Lifecycle.Event.ON_PAUSE -> isResumed = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val isActive = isResumed && isVisible
    DisposableEffect(context, isActive) {
        if (!isActive) return@DisposableEffect onDispose {}
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val gravitySensor = sm?.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val linearSensor = sm?.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                when (event.sensor.type) {
                    Sensor.TYPE_GRAVITY, Sensor.TYPE_ACCELEROMETER -> {
                        // Snappier low-pass filter so gyro tilt feels immediate and fluid
                        val alpha = 0.45f
                        val prevGx = gravityX
                        val prevGy = gravityY
                        gravityX = gravityX * (1f - alpha) + (-event.values[0]) * alpha
                        gravityY = gravityY * (1f - alpha) + (event.values[1]) * alpha
                        // Fallback flick impulse if device has no TYPE_LINEAR_ACCELERATION
                        if (linearSensor == null && event.sensor.type == Sensor.TYPE_ACCELEROMETER) {
                            val dx = (-event.values[0]) - prevGx
                            val dy = event.values[1] - prevGy
                            if (kotlin.math.abs(dx) > 1.8f) pendingImpulseVx += dx * 42f
                            if (kotlin.math.abs(dy) > 1.8f) pendingImpulseVy += dy * 42f
                        }
                    }
                    Sensor.TYPE_LINEAR_ACCELERATION -> {
                        val lx = -event.values[0]
                        val ly = event.values[1]
                        if (kotlin.math.abs(lx) > 1.4f) {
                            pendingImpulseVx += lx * 55f
                        }
                        if (kotlin.math.abs(ly) > 1.4f) {
                            pendingImpulseVy += ly * 55f
                        }
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        if (gravitySensor != null) {
            sm?.registerListener(listener, gravitySensor, SensorManager.SENSOR_DELAY_UI)
        }
        if (linearSensor != null) {
            sm?.registerListener(listener, linearSensor, SensorManager.SENSOR_DELAY_GAME)
        }
        onDispose {
            sm?.unregisterListener(listener)
        }
    }

    val dynamicPrimary = MaterialTheme.colorScheme.primary
    val dynamicSecondary = MaterialTheme.colorScheme.tertiary

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                containerTopLeft = coords.boundsInWindow().topLeft
            }
    ) {
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }

        val balls = remember(widthPx, heightPx) {
            if (widthPx <= 0f || heightPx <= 0f) emptyList()
            else {
                val radiiDp = listOf(
                    10, 14, 12, 16, 9, 15, 11, 18,
                    13, 10, 17, 12, 14, 9, 16, 11,
                    15, 13, 10, 18, 12, 14, 11, 16
                )
                radiiDp.mapIndexed { idx, rDp ->
                    val r = with(density) { rDp.dp.toPx() }
                    val col = idx % 6
                    val row = idx / 6
                    PhysicsBall(
                        x = ((col + 0.5f) / 6f) * widthPx,
                        y = (0.12f + row * 0.08f) * heightPx,
                        vx = ((idx % 3) - 1) * 80f,
                        vy = ((idx % 2) - 0.5f) * 60f,
                        radius = r,
                        colorIndex = idx
                    )
                }
            }
        }

        LaunchedEffect(balls, isActive, widthPx, heightPx) {
            if (balls.isEmpty() || !isActive) return@LaunchedEffect
            var lastNanos = withFrameNanos { it }
            while (true) {
                val now = withFrameNanos { it }
                val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.033f)
                lastNanos = now

                val accelScale = 340f
                val ax = gravityX * accelScale
                val ay = gravityY * accelScale
                val impulseVx = pendingImpulseVx.coerceIn(-1400f, 1400f)
                val impulseVy = pendingImpulseVy.coerceIn(-1400f, 1400f)
                pendingImpulseVx = 0f
                pendingImpulseVy = 0f
                val hasFlick = kotlin.math.abs(impulseVx) > 1f || kotlin.math.abs(impulseVy) > 1f
                val damping = 0.990f
                val wallRestitution = 0.84f
                val obsList = currentObstacles

                for ((idx, b) in balls.withIndex()) {
                    // Vary gravity & flick response slightly by ball size/index so they scatter organically instead of falling in a rigid block
                    val sizeFactor = (42f / b.radius.coerceAtLeast(18f)).coerceIn(0.72f, 1.32f)
                    val scatterX = if (hasFlick) ((idx % 5) - 2) * 0.08f * impulseVy else 0f
                    val scatterY = if (hasFlick) (((idx + 2) % 5) - 2) * 0.08f * impulseVx else 0f
                    b.vx = ((b.vx + ax * dt * sizeFactor + (impulseVx + scatterX) * sizeFactor) * damping).coerceIn(-2200f, 2200f)
                    b.vy = ((b.vy + ay * dt * sizeFactor + (impulseVy + scatterY) * sizeFactor) * damping).coerceIn(-2200f, 2200f)
                    b.x += b.vx * dt
                    b.y += b.vy * dt

                    if (b.x - b.radius < 0f) {
                        b.x = b.radius
                        b.vx = kotlin.math.abs(b.vx) * wallRestitution
                    } else if (b.x + b.radius > widthPx) {
                        b.x = widthPx - b.radius
                        b.vx = -kotlin.math.abs(b.vx) * wallRestitution
                    }

                    if (b.y - b.radius < 0f) {
                        b.y = b.radius
                        b.vy = kotlin.math.abs(b.vy) * wallRestitution
                    } else if (b.y + b.radius > heightPx) {
                        b.y = heightPx - b.radius
                        b.vy = -kotlin.math.abs(b.vy) * wallRestitution
                    }

                    // Collide only with the top edge of bottom-grid icons & widgets so balls never get trapped inside
                    for (rect in obsList) {
                        if (b.x in (rect.left - b.radius)..(rect.right + b.radius) &&
                            b.y < rect.top + b.radius * 0.65f &&
                            b.y + b.radius > rect.top &&
                            b.vy > 0f
                        ) {
                            b.y = rect.top - b.radius
                            b.vy = -kotlin.math.abs(b.vy) * wallRestitution
                        }
                    }
                }

                // Ball-to-ball elastic collisions
                val ballRestitution = 0.84f
                for (i in 0 until balls.size) {
                    val a = balls[i]
                    for (j in i + 1 until balls.size) {
                        val b = balls[j]
                        val dx = b.x - a.x
                        val dy = b.y - a.y
                        val minDist = a.radius + b.radius
                        val distSq = dx * dx + dy * dy
                        if (distSq < minDist * minDist && distSq > 0.0001f) {
                            val dist = sqrt(distSq)
                            val nx = dx / dist
                            val ny = dy / dist
                            val overlap = minDist - dist

                            // Mass proportional to area (radius^2)
                            val ma = a.radius * a.radius
                            val mb = b.radius * b.radius
                            val totalM = ma + mb
                            a.x -= nx * overlap * (mb / totalM)
                            a.y -= ny * overlap * (mb / totalM)
                            b.x += nx * overlap * (ma / totalM)
                            b.y += ny * overlap * (ma / totalM)

                            val rvx = b.vx - a.vx
                            val rvy = b.vy - a.vy
                            val velAlongNormal = rvx * nx + rvy * ny
                            if (velAlongNormal < 0f) {
                                val impulse = -(1f + ballRestitution) * velAlongNormal / (1f / ma + 1f / mb)
                                a.vx -= (impulse / ma) * nx
                                a.vy -= (impulse / ma) * ny
                                b.vx += (impulse / mb) * nx
                                b.vy += (impulse / mb) * ny
                            }
                        }
                    }
                }

                frameTick = now
            }
        }

        val ballColors = remember(balls.size, colorOption, dynamicPrimary, dynamicSecondary) {
            balls.map { b ->
                val baseColor = when (colorOption) {
                    GyroBallColorOption.MULTI -> pastelMixPalette[b.colorIndex % pastelMixPalette.size]
                    GyroBallColorOption.DYNAMIC -> if (b.colorIndex % 2 == 0) dynamicPrimary else dynamicSecondary
                    else -> colorOption.color ?: Color(0xFF99A9F7)
                }
                val alpha = 0.72f - (b.colorIndex % 3) * 0.10f
                baseColor.copy(alpha = alpha)
            }
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            // Read frameTick to redraw each physics frame
            @Suppress("UNUSED_EXPRESSION")
            frameTick

            balls.forEachIndexed { idx, b ->
                drawCircle(
                    color = ballColors[idx],
                    radius = b.radius,
                    center = Offset(b.x, b.y)
                )
                // Subtle inner specular highlight
                drawCircle(
                    color = Color.White.copy(alpha = 0.18f),
                    radius = b.radius * 0.35f,
                    center = Offset(b.x - b.radius * 0.28f, b.y - b.radius * 0.28f)
                )
            }
        }
    }
}
