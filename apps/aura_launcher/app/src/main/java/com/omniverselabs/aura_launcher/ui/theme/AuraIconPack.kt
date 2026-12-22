package com.omniverselabs.aura_launcher.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.LocalParking
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PinDrop
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.ScreenLockRotation
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin

data class MinimalOStyle(
    val circleColor: Color,
    val glyphColor: Color,
    val icon: ImageVector? = null,
    val monogram: String? = null
)

/**
 * Minimal-O inspired flat circular icon & shortcut pack.
 * Zero gradients, zero borders, uniform circular geometry across apps, toggles, and shortcuts.
 */
object AuraIconPack {
    private val styles = mapOf(
        "com.whatsapp" to MinimalOStyle(Color(0xFF9BE7B0), Color(0xFF10381C), Icons.Rounded.ChatBubble),
        "com.instagram.android" to MinimalOStyle(Color(0xFFF79489), Color(0xFF42100E), Icons.Rounded.CameraAlt),
        "com.google.android.apps.maps" to MinimalOStyle(Color(0xFF96BFFA), Color(0xFF0E294D), Icons.Rounded.PinDrop),
        "com.google.android.apps.photos" to MinimalOStyle(Color(0xFFFBE6C6), Color(0xFF5A2A1A), Icons.Rounded.PhotoLibrary),
        "com.nvsgames.snap" to MinimalOStyle(Color(0xFFB799F7), Color(0xFF211047), Icons.Rounded.Bolt),
        "com.netmarble.mherosgb" to MinimalOStyle(Color(0xFFF2889E), Color(0xFF450E1B), Icons.Rounded.Shield),
        "com.mercadopago.wallet" to MinimalOStyle(Color(0xFF92DFF2), Color(0xFF0B313B), Icons.Rounded.QrCodeScanner),
        "com.google.android.googlequicksearchbox" to MinimalOStyle(Color(0xFFD0D5DD), Color(0xFF1C2026), monogram = "G"),
        "com.google.android.apps.bard" to MinimalOStyle(Color(0xFF99A9F7), Color(0xFF131A45), Icons.Rounded.AutoAwesome)
    )

    val qrPayStyle = MinimalOStyle(Color(0xFF92DFF2), Color(0xFF0B313B), Icons.Rounded.QrCodeScanner)
    val parkingStyle = MinimalOStyle(Color(0xFF83D4C8), Color(0xFF0B3630), Icons.Rounded.LocalParking)
    val googleStyle = MinimalOStyle(Color(0xFFD0D5DD), Color(0xFF1C2026), monogram = "G")
    val geminiStyle = MinimalOStyle(Color(0xFF99A9F7), Color(0xFF131A45), Icons.Rounded.AutoAwesome)

    fun styleForPackage(packageName: String, fallbackColor: Color): MinimalOStyle {
        return styles[packageName] ?: MinimalOStyle(
            circleColor = fallbackColor,
            glyphColor = Color(0xFF16161A)
        )
    }
}

@Composable
fun MinimalOCircleIcon(
    style: MinimalOStyle,
    contentDescription: String,
    size: Dp = 52.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(style.circleColor),
        contentAlignment = Alignment.Center
    ) {
        when {
            style.monogram != null -> {
                Text(
                    text = style.monogram,
                    color = style.glyphColor,
                    fontSize = (size.value * 0.44f).sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            style.icon != null -> {
                Icon(
                    imageVector = style.icon,
                    contentDescription = contentDescription,
                    tint = style.glyphColor,
                    modifier = Modifier.size(size * 0.48f)
                )
            }
        }
    }
}

@Composable
fun AppCircleIcon(
    packageName: String,
    label: String,
    bitmap: ImageBitmap?,
    packBitmap: ImageBitmap? = null,
    useMinimalOPack: Boolean,
    fallbackColor: Color,
    size: Dp = 52.dp,
    modifier: Modifier = Modifier
) {
    if (packBitmap != null) {
        Box(
            modifier = modifier.size(size),
            contentAlignment = Alignment.Center
        ) {
            Image(
                bitmap = packBitmap,
                contentDescription = label,
                modifier = Modifier.fillMaxSize()
            )
        }
        return
    }

    val curated = AuraIconPack.styleForPackage(packageName, fallbackColor)
    val hasCuratedGlyph = curated.icon != null || curated.monogram != null

    if (useMinimalOPack && hasFlatShapeFor(packageName)) {
        AuraFlatShapeIcon(
            packageName = packageName,
            size = size,
            modifier = modifier
        )
    } else if (useMinimalOPack && hasCuratedGlyph) {
        MinimalOCircleIcon(
            style = curated,
            contentDescription = label,
            size = size,
            modifier = modifier
        )
    } else if (bitmap != null) {
        Box(
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .background(if (useMinimalOPack) fallbackColor else Color.Transparent),
            contentAlignment = Alignment.Center
        ) {
            Image(
                bitmap = bitmap,
                contentDescription = label,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .graphicsLayer {
                        scaleX = 1.12f
                        scaleY = 1.12f
                    }
            )
        }
    } else {
        MinimalOCircleIcon(
            style = MinimalOStyle(
                circleColor = fallbackColor,
                glyphColor = Color(0xFF16161A),
                monogram = label.firstOrNull()?.uppercase() ?: "?"
            ),
            contentDescription = label,
            size = size,
            modifier = modifier
        )
    }
}

/**
 * M3 Expressive scalloped/gear-like circular thumb used inside the vertical Sound slider pill.
 */
@Composable
fun ScallopedThumb(
    color: Color,
    size: Dp,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = this.size.minDimension / 2f
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val lobes = 10
            val path = Path()
            val steps = 120
            for (i in 0..steps) {
                val angle = (i.toFloat() / steps) * (2f * Math.PI.toFloat())
                val r = radius * (0.91f + 0.09f * cos(lobes * angle))
                val x = center.x + r * cos(angle)
                val y = center.y + r * sin(angle)
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            drawPath(path = path, color = color)
        }
        content()
    }
}

fun flashlightIcon() = Icons.Rounded.FlashlightOn
fun rotationIcon(locked: Boolean) = if (locked) Icons.Rounded.ScreenLockRotation else Icons.Rounded.ScreenRotation
fun soundModeIcon(mode: Int) = when (mode) {
    0 -> Icons.AutoMirrored.Rounded.VolumeUp
    1 -> Icons.Rounded.Vibration
    else -> Icons.AutoMirrored.Rounded.VolumeOff
}

private fun isCameraPackage(packageName: String): Boolean {
    val lower = packageName.lowercase()
    return lower.contains("camera") || lower.contains("gcam") || lower.contains("opencamera")
}

private fun isDialerPackage(packageName: String): Boolean {
    val lower = packageName.lowercase()
    return lower.contains("dialer") || lower.contains("telecom") || lower == "com.android.phone"
}

private fun hasFlatShapeFor(packageName: String): Boolean = when {
    packageName == "com.whatsapp" -> true
    packageName == "com.instagram.android" -> true
    packageName == "com.google.android.apps.maps" -> true
    packageName == "com.google.android.apps.photos" -> true
    packageName == "com.android.chrome" -> true
    packageName == "com.nvsgames.snap" -> true
    packageName == "com.netmarble.mherosgb" -> true
    packageName == "com.netflix.mediaclient" -> true
    packageName == "com.disney.disneyplus" -> true
    packageName == "com.wbd.stream" || packageName == "com.hbo.hbonow" -> true
    packageName == "com.amazon.avod.thirdpartyclient" -> true
    packageName == "com.google.android.youtube" -> true
    packageName == "com.apple.atve.androidtv.appletv" || packageName == "com.apple.atve.sony.appletv" -> true
    isDialerPackage(packageName) -> true
    isCameraPackage(packageName) -> true
    else -> false
}

@Composable
private fun AuraFlatShapeIcon(
    packageName: String,
    size: Dp,
    modifier: Modifier = Modifier
) {
    if (packageName == "com.whatsapp") {
        Box(
            modifier = modifier.size(size),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = this.size.width
                val h = this.size.height
                val bubbleColor = Color(0xFF25D366)
                drawCircle(
                    color = bubbleColor,
                    radius = w * 0.45f,
                    center = Offset(w * 0.52f, h * 0.48f)
                )
                val tail = Path().apply {
                    moveTo(w * 0.16f, h * 0.67f)
                    lineTo(w * 0.06f, h * 0.90f)
                    lineTo(w * 0.34f, h * 0.81f)
                    close()
                }
                drawPath(tail, color = bubbleColor)
            }
            Icon(
                imageVector = Icons.Rounded.Call,
                contentDescription = "WhatsApp",
                tint = Color.White,
                modifier = Modifier
                    .size(size * 0.46f)
                    .graphicsLayer {
                        translationX = 1.5f
                        translationY = -1.5f
                    }
            )
        }
        return
    }
    if (packageName == "com.google.android.apps.maps") {
        Box(
            modifier = modifier.size(size),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = androidx.compose.ui.res.painterResource(com.omniverselabs.aura_launcher.R.drawable.ic_flat_maps),
                contentDescription = "Google Maps",
                contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(size * 0.04f)
            )
        }
        return
    }
    if (packageName == "com.android.chrome") {
        Box(
            modifier = modifier
                .size(size)
                .clip(CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = androidx.compose.ui.res.painterResource(com.omniverselabs.aura_launcher.R.drawable.ic_flat_chrome),
                contentDescription = "Chrome",
                contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            )
        }
        return
    }
    if (isDialerPackage(packageName)) {
        Box(
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .background(Color(0xFF22A055)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Call,
                contentDescription = "Phone",
                tint = Color.White,
                modifier = Modifier.size(size * 0.52f)
            )
        }
        return
    }
    if (packageName == "com.disney.disneyplus") {
        Box(
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .background(
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        colors = listOf(Color(0xFF06133B), Color(0xFF0E296B), Color(0xFF17439E))
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = androidx.compose.ui.res.painterResource(com.omniverselabs.aura_launcher.R.drawable.ic_flat_disney_plus),
                contentDescription = "Disney+",
                colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(Color.White),
                contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(size * 0.16f)
            )
        }
        return
    }
    if (packageName == "com.wbd.stream" || packageName == "com.hbo.hbonow") {
        Box(
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = androidx.compose.ui.res.painterResource(com.omniverselabs.aura_launcher.R.drawable.ic_flat_hbo_max),
                contentDescription = "Max",
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            )
        }
        return
    }
    if (packageName == "com.amazon.avod.thirdpartyclient") {
        Box(
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .background(Color(0xFF0A84FF)),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = androidx.compose.ui.res.painterResource(com.omniverselabs.aura_launcher.R.drawable.ic_flat_prime_video),
                contentDescription = "Prime Video",
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .graphicsLayer {
                        scaleX = 1.08f
                        scaleY = 1.08f
                    }
            )
        }
        return
    }
    if (packageName == "com.apple.atve.androidtv.appletv" || packageName == "com.apple.atve.sony.appletv") {
        Box(
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .background(Color(0xFF1C1C1E)),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = androidx.compose.ui.res.painterResource(com.omniverselabs.aura_launcher.R.drawable.ic_flat_apple_tv),
                contentDescription = "Apple TV",
                contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .graphicsLayer {
                        scaleX = 0.88f
                        scaleY = 0.88f
                    }
            )
        }
        return
    }
    val mint = Color(0xFF22B573)
    val coral = Color(0xFFE04848)
    val amber = Color(0xFFE09F1F)
    val sky = Color(0xFF328BE6)
    val violet = Color(0xFF7B3FA0)
    val indigo = Color(0xFF2C3E7A)
    val heroBlue = Color(0xFF26539C)
    val charcoal = Color(0xFF2B3240)
    val offWhite = Color(0xFFF0F1F4)

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f

        when {
            packageName == "com.whatsapp" -> {
                val r = w * 0.45f
                drawCircle(color = mint, radius = r, center = Offset(cx + w * 0.02f, cy - h * 0.02f))
                val tail = Path().apply {
                    moveTo(w * 0.14f, h * 0.68f)
                    lineTo(w * 0.06f, h * 0.92f)
                    lineTo(w * 0.34f, h * 0.84f)
                    close()
                }
                drawPath(tail, color = mint)
                drawArc(
                    color = offWhite,
                    startAngle = 35f,
                    sweepAngle = 155f,
                    useCenter = false,
                    topLeft = Offset(cx - w * 0.18f, cy - h * 0.20f),
                    size = Size(w * 0.36f, h * 0.36f),
                    style = Stroke(width = w * 0.10f, cap = StrokeCap.Round)
                )
            }

            packageName == "com.instagram.android" -> {
                // Clean flat Material You coral-rose squircle (no smooth rainbow gradient)
                val shape = Path().apply {
                    addRoundRect(
                        androidx.compose.ui.geometry.RoundRect(
                            left = w * 0.06f,
                            top = h * 0.06f,
                            right = w * 0.94f,
                            bottom = h * 0.94f,
                            cornerRadius = CornerRadius(w * 0.28f, w * 0.28f)
                        )
                    )
                }
                drawPath(shape, color = Color(0xFFC83E63))
                drawRoundRect(
                    color = offWhite,
                    topLeft = Offset(w * 0.23f, h * 0.23f),
                    size = Size(w * 0.54f, h * 0.54f),
                    cornerRadius = CornerRadius(w * 0.16f, w * 0.16f),
                    style = Stroke(width = w * 0.07f)
                )
                drawCircle(
                    color = offWhite,
                    radius = w * 0.13f,
                    center = Offset(cx, cy),
                    style = Stroke(width = w * 0.07f)
                )
                drawCircle(
                    color = offWhite,
                    radius = w * 0.042f,
                    center = Offset(w * 0.65f, h * 0.35f)
                )
            }

            packageName == "com.google.android.apps.maps" -> {
                // Sleek proportional containerless Google Maps teardrop pin (no wide stretch)
                val pinLeft = w * 0.21f
                val pinRight = w * 0.79f
                val pinTop = h * 0.08f
                val pinBottom = h * 0.66f
                val pinPath = Path().apply {
                    moveTo(cx, h * 0.94f)
                    cubicTo(w * 0.26f, h * 0.64f, pinLeft, h * 0.46f, pinLeft, h * 0.37f)
                    arcTo(
                        rect = Rect(pinLeft, pinTop, pinRight, pinBottom),
                        startAngleDegrees = 180f,
                        sweepAngleDegrees = 180f,
                        forceMoveTo = false
                    )
                    cubicTo(pinRight, h * 0.46f, w * 0.74f, h * 0.64f, cx, h * 0.94f)
                    close()
                }
                clipPath(pinPath) {
                    drawRect(color = Color(0xFF34A853), size = this.size)
                    drawRect(color = Color(0xFF4285F4), topLeft = Offset(cx, 0f), size = Size(w * 0.5f, h * 0.54f))
                    drawRect(color = Color(0xFFEA4335), topLeft = Offset(0f, 0f), size = Size(cx, h * 0.34f))
                    drawRect(color = Color(0xFFFBBC05), topLeft = Offset(0f, h * 0.34f), size = Size(cx, h * 0.22f))
                }
                drawCircle(color = offWhite, radius = w * 0.115f, center = Offset(cx, h * 0.37f))
            }

            packageName == "com.netflix.mediaclient" -> {
                drawCircle(color = Color(0xFF141418), radius = w * 0.48f, center = Offset(cx, cy))
                // Flat stylized Netflix "N" ribbon (comfortable margin inside circle)
                drawRect(color = Color(0xFFB71C1C), topLeft = Offset(w * 0.33f, h * 0.26f), size = Size(w * 0.095f, h * 0.48f))
                drawRect(color = Color(0xFFB71C1C), topLeft = Offset(w * 0.575f, h * 0.26f), size = Size(w * 0.095f, h * 0.48f))
                val diag = Path().apply {
                    moveTo(w * 0.33f, h * 0.26f)
                    lineTo(w * 0.425f, h * 0.26f)
                    lineTo(w * 0.67f, h * 0.74f)
                    lineTo(w * 0.575f, h * 0.74f)
                    close()
                }
                drawPath(diag, color = Color(0xFFE53935))
            }

            packageName == "com.disney.disneyplus" -> {
                drawCircle(color = Color(0xFF102A5C), radius = w * 0.48f, center = Offset(cx, cy))
                // Crisp D+ glyph
                val dPath = Path().apply {
                    moveTo(w * 0.24f, h * 0.30f)
                    lineTo(w * 0.38f, h * 0.30f)
                    cubicTo(w * 0.56f, h * 0.30f, w * 0.56f, h * 0.70f, w * 0.38f, h * 0.70f)
                    lineTo(w * 0.24f, h * 0.70f)
                    close()
                }
                drawPath(dPath, color = offWhite, style = Stroke(width = w * 0.085f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawLine(
                    color = Color(0xFF64B5F6),
                    start = Offset(w * 0.62f, cy),
                    end = Offset(w * 0.80f, cy),
                    strokeWidth = w * 0.075f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color(0xFF64B5F6),
                    start = Offset(w * 0.71f, h * 0.41f),
                    end = Offset(w * 0.71f, h * 0.59f),
                    strokeWidth = w * 0.075f,
                    cap = StrokeCap.Round
                )
            }

            packageName == "com.wbd.stream" || packageName == "com.hbo.hbonow" -> {
                drawCircle(color = Color(0xFF0E1B6B), radius = w * 0.48f, center = Offset(cx, cy))
                // Bold MAX monogram ("M" + accent dot for A/X balance)
                val mPath = Path().apply {
                    moveTo(w * 0.20f, h * 0.66f)
                    lineTo(w * 0.20f, h * 0.34f)
                    lineTo(w * 0.35f, h * 0.54f)
                    lineTo(w * 0.50f, h * 0.34f)
                    lineTo(w * 0.50f, h * 0.66f)
                }
                drawPath(mPath, color = offWhite, style = Stroke(width = w * 0.08f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                // Minimal A + X strokes
                drawCircle(color = offWhite, radius = w * 0.09f, center = Offset(w * 0.64f, h * 0.55f), style = Stroke(width = w * 0.06f))
                drawLine(color = Color(0xFF90CAF9), start = Offset(w * 0.76f, h * 0.44f), end = Offset(w * 0.85f, h * 0.65f), strokeWidth = w * 0.06f, cap = StrokeCap.Round)
                drawLine(color = Color(0xFF90CAF9), start = Offset(w * 0.85f, h * 0.44f), end = Offset(w * 0.76f, h * 0.65f), strokeWidth = w * 0.06f, cap = StrokeCap.Round)
            }

            packageName == "com.amazon.avod.thirdpartyclient" -> {
                drawCircle(color = Color(0xFF1565C0), radius = w * 0.48f, center = Offset(cx, cy))
                // Prime smile arc
                drawArc(
                    color = offWhite,
                    startAngle = 22f,
                    sweepAngle = 136f,
                    useCenter = false,
                    topLeft = Offset(w * 0.20f, h * 0.28f),
                    size = Size(w * 0.60f, h * 0.42f),
                    style = Stroke(width = w * 0.075f, cap = StrokeCap.Round)
                )
            }

            packageName == "com.google.android.youtube" -> {
                drawCircle(color = Color(0xFFD32F2F), radius = w * 0.48f, center = Offset(cx, cy))
                val playTri = Path().apply {
                    moveTo(w * 0.40f, h * 0.30f)
                    lineTo(w * 0.72f, cy)
                    lineTo(w * 0.40f, h * 0.70f)
                    close()
                }
                drawPath(playTri, color = offWhite)
            }

            packageName == "com.apple.atve.androidtv.appletv" || packageName == "com.apple.atve.sony.appletv" -> {
                drawCircle(color = Color(0xFF18181C), radius = w * 0.48f, center = Offset(cx, cy))
                // Minimal flat Apple silhouette + leaf
                val appleBody = Path().apply {
                    moveTo(cx, h * 0.38f)
                    cubicTo(w * 0.62f, h * 0.32f, w * 0.75f, h * 0.42f, w * 0.71f, h * 0.58f)
                    cubicTo(w * 0.67f, h * 0.72f, w * 0.57f, h * 0.77f, w * 0.52f, h * 0.74f)
                    cubicTo(cx, h * 0.72f, cx, h * 0.72f, w * 0.48f, h * 0.74f)
                    cubicTo(w * 0.43f, h * 0.77f, w * 0.33f, h * 0.72f, w * 0.29f, h * 0.58f)
                    cubicTo(w * 0.25f, h * 0.42f, w * 0.38f, h * 0.32f, cx, h * 0.38f)
                    close()
                }
                drawPath(appleBody, color = offWhite)
                // Leaf
                val leaf = Path().apply {
                    moveTo(cx, h * 0.34f)
                    cubicTo(w * 0.52f, h * 0.24f, w * 0.60f, h * 0.22f, w * 0.61f, h * 0.26f)
                    cubicTo(w * 0.59f, h * 0.33f, w * 0.52f, h * 0.35f, cx, h * 0.34f)
                    close()
                }
                drawPath(leaf, color = offWhite)
            }

            packageName == "com.google.android.apps.photos" -> {
                drawCircle(color = offWhite, radius = w * 0.48f, center = Offset(cx, cy))
                val petalR = w * 0.18f
                drawArc(
                    color = coral,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(cx - petalR * 2f, cy - petalR),
                    size = Size(petalR * 2f, petalR * 2f)
                )
                drawArc(
                    color = amber,
                    startAngle = 270f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(cx - petalR, cy - petalR * 2f),
                    size = Size(petalR * 2f, petalR * 2f)
                )
                drawArc(
                    color = mint,
                    startAngle = 0f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(cx, cy - petalR),
                    size = Size(petalR * 2f, petalR * 2f)
                )
                drawArc(
                    color = sky,
                    startAngle = 90f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(cx - petalR, cy),
                    size = Size(petalR * 2f, petalR * 2f)
                )
            }

            packageName == "com.android.chrome" -> {
                val r = w * 0.47f
                val tl = Offset(cx - r, cy - r)
                val sz = Size(r * 2f, r * 2f)
                drawArc(color = coral, startAngle = 210f, sweepAngle = 120f, useCenter = true, topLeft = tl, size = sz)
                drawArc(color = amber, startAngle = 330f, sweepAngle = 120f, useCenter = true, topLeft = tl, size = sz)
                drawArc(color = mint, startAngle = 90f, sweepAngle = 120f, useCenter = true, topLeft = tl, size = sz)
                drawCircle(color = offWhite, radius = w * 0.23f, center = Offset(cx, cy))
                drawCircle(color = sky, radius = w * 0.16f, center = Offset(cx, cy))
            }

            packageName == "com.nvsgames.snap" -> {
                val cardW = w * 0.48f
                val cardH = h * 0.66f
                val cardRadius = CornerRadius(w * 0.08f, w * 0.08f)

                // Back card (tilted left)
                rotate(degrees = -14f, pivot = Offset(cx, cy)) {
                    val tl = Offset(cx - cardW * 0.56f, cy - cardH * 0.50f)
                    drawRoundRect(
                        color = violet,
                        topLeft = tl,
                        size = Size(cardW, cardH),
                        cornerRadius = cardRadius
                    )
                    drawRoundRect(
                        color = offWhite.copy(alpha = 0.72f),
                        topLeft = tl,
                        size = Size(cardW, cardH),
                        cornerRadius = cardRadius,
                        style = Stroke(width = w * 0.032f)
                    )
                }

                // Front card (tilted right)
                rotate(degrees = 10f, pivot = Offset(cx, cy)) {
                    val tl = Offset(cx - cardW * 0.42f, cy - cardH * 0.48f)
                    drawRoundRect(
                        color = indigo,
                        topLeft = tl,
                        size = Size(cardW, cardH),
                        cornerRadius = cardRadius
                    )
                    drawRoundRect(
                        color = offWhite,
                        topLeft = tl,
                        size = Size(cardW, cardH),
                        cornerRadius = cardRadius,
                        style = Stroke(width = w * 0.038f)
                    )
                    // Energy bolt emblem inside front card
                    val bx = tl.x + cardW * 0.5f
                    val by = tl.y + cardH * 0.5f
                    val bolt = Path().apply {
                        moveTo(bx + cardW * 0.06f, by - cardH * 0.24f)
                        lineTo(bx - cardW * 0.16f, by + cardH * 0.03f)
                        lineTo(bx + cardW * 0.01f, by + cardH * 0.03f)
                        lineTo(bx - cardW * 0.06f, by + cardH * 0.24f)
                        lineTo(bx + cardW * 0.16f, by - cardH * 0.03f)
                        lineTo(bx - cardW * 0.01f, by - cardH * 0.03f)
                        close()
                    }
                    drawPath(bolt, color = amber)
                }
            }

            packageName == "com.netmarble.mherosgb" -> {
                // Avengers "A" emblem inside deep-navy circular badge
                drawCircle(color = Color(0xFF1A1E2E), radius = w * 0.48f, center = Offset(cx, cy))
                // Outer Avengers circle ring
                drawCircle(
                    color = offWhite,
                    radius = w * 0.34f,
                    center = Offset(cx, cy * 1.02f),
                    style = Stroke(width = w * 0.068f)
                )
                // Diagonal left leg of "A"
                val leftLeg = Path().apply {
                    moveTo(w * 0.56f, h * 0.14f)
                    lineTo(w * 0.65f, h * 0.14f)
                    lineTo(w * 0.32f, h * 0.88f)
                    lineTo(w * 0.21f, h * 0.88f)
                    close()
                }
                drawPath(leftLeg, color = offWhite)
                // Vertical right leg of "A" (top section)
                drawRect(
                    color = offWhite,
                    topLeft = Offset(w * 0.58f, h * 0.14f),
                    size = Size(w * 0.095f, h * 0.39f)
                )
                // Vertical right leg of "A" (bottom tip below arrow gap)
                val bottomLeg = Path().apply {
                    moveTo(w * 0.675f, h * 0.62f)
                    lineTo(w * 0.675f, h * 0.74f)
                    lineTo(w * 0.58f, h * 0.74f)
                    lineTo(w * 0.58f, h * 0.71f)
                    close()
                }
                drawPath(bottomLeg, color = offWhite)
                // Horizontal crossbar with right-pointing arrow
                val arrow = Path().apply {
                    moveTo(w * 0.39f, h * 0.54f)
                    lineTo(w * 0.55f, h * 0.54f)
                    lineTo(w * 0.55f, h * 0.48f)
                    lineTo(w * 0.68f, h * 0.585f)
                    lineTo(w * 0.55f, h * 0.69f)
                    lineTo(w * 0.55f, h * 0.63f)
                    lineTo(w * 0.39f, h * 0.63f)
                    close()
                }
                drawPath(arrow, color = offWhite)
                // Subtle diagonal gap cut between arrow and vertical leg
                drawLine(
                    color = Color(0xFF1A1E2E),
                    start = Offset(w * 0.57f, h * 0.47f),
                    end = Offset(w * 0.70f, h * 0.59f),
                    strokeWidth = w * 0.03f
                )
                drawLine(
                    color = Color(0xFF1A1E2E),
                    start = Offset(w * 0.57f, h * 0.70f),
                    end = Offset(w * 0.70f, h * 0.58f),
                    strokeWidth = w * 0.03f
                )
            }

            isCameraPackage(packageName) -> {
                val cameraSilver = Color(0xFFD8DCE4)
                val bump = Path().apply {
                    addRoundRect(
                        androidx.compose.ui.geometry.RoundRect(
                            left = w * 0.30f,
                            top = h * 0.12f,
                            right = w * 0.70f,
                            bottom = h * 0.34f,
                            cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
                        )
                    )
                }
                drawPath(bump, color = cameraSilver)
                drawRoundRect(
                    color = cameraSilver,
                    topLeft = Offset(w * 0.06f, h * 0.24f),
                    size = Size(w * 0.88f, h * 0.64f),
                    cornerRadius = CornerRadius(w * 0.18f, w * 0.18f)
                )
                drawCircle(color = charcoal, radius = w * 0.23f, center = Offset(cx, h * 0.56f))
                drawCircle(color = sky, radius = w * 0.15f, center = Offset(cx, h * 0.56f))
                drawCircle(color = offWhite.copy(alpha = 0.75f), radius = w * 0.055f, center = Offset(cx - w * 0.05f, h * 0.51f))
                drawCircle(color = coral, radius = w * 0.05f, center = Offset(w * 0.78f, h * 0.38f))
            }
        }
    }
}
