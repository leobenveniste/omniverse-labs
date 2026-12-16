package com.omniverselabs.aura_launcher.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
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
    useMinimalOPack: Boolean,
    fallbackColor: Color,
    size: Dp = 52.dp,
    modifier: Modifier = Modifier
) {
    val curated = AuraIconPack.styleForPackage(packageName, fallbackColor)
    val hasCuratedGlyph = curated.icon != null || curated.monogram != null

    if (useMinimalOPack && hasCuratedGlyph) {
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
