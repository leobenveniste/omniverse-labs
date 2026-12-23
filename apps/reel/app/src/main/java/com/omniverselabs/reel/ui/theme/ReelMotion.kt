package com.omniverselabs.reel.ui.theme

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView

enum class DetentType {
    TICK,
    CLICK,
    HEAVY_CLICK
}

/**
 * Material 3 Expressive spring physics and tactile VibrationEffect detent helpers,
 * mirrored from Nimble Launcher.
 */
object ReelMotion {
    val expressiveSpring = spring<Float>(
        dampingRatio = 0.72f,
        stiffness = 420f
    )

    val snappySpring = spring<Float>(
        dampingRatio = 0.68f,
        stiffness = 520f
    )

    fun <T> expressiveSpec(): SpringSpec<T> = spring(
        dampingRatio = 0.72f,
        stiffness = 420f
    )

    fun <T> snappySpec(): SpringSpec<T> = spring(
        dampingRatio = 0.68f,
        stiffness = 520f
    )

    val gentleSpring = spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 340f
    )

    fun performDetent(context: Context, type: DetentType = DetentType.TICK) {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        } ?: return

        if (!vibrator.hasVibrator()) return
        val effectId = when (type) {
            DetentType.TICK -> VibrationEffect.EFFECT_TICK
            DetentType.CLICK -> VibrationEffect.EFFECT_CLICK
            DetentType.HEAVY_CLICK -> VibrationEffect.EFFECT_HEAVY_CLICK
        }
        runCatching {
            vibrator.vibrate(VibrationEffect.createPredefined(effectId))
        }
    }
}

/**
 * Applies M3 Expressive press-scale spring physics and haptic feedback to interactive elements.
 */
fun Modifier.reelInteractive(
    enabled: Boolean = true,
    pressedScale: Float = 0.94f,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val view = LocalView.current
    val context = LocalContext.current
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) pressedScale else 1f,
        animationSpec = ReelMotion.snappySpring,
        label = "reel_press_scale"
    )

    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .combinedClickable(
            enabled = enabled,
            interactionSource = interactionSource,
            indication = null,
            onClick = {
                ReelMotion.performDetent(context, DetentType.CLICK)
                view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                onClick()
            },
            onLongClick = onLongClick?.let { longAction ->
                {
                    ReelMotion.performDetent(context, DetentType.HEAVY_CLICK)
                    view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    longAction()
                }
            }
        )
}
