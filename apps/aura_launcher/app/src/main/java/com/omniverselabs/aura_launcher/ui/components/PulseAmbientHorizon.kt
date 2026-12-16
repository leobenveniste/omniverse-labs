package com.omniverselabs.aura_launcher.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.omniverselabs.aura_launcher.data.PulseUrgency
import com.omniverselabs.aura_launcher.ui.theme.AuraMotion

/**
 * The "Pulse" Ambient Horizon:
 * Replaces traditional red notification badges with an anxiety-free geometric edge bar
 * whose color and tempo reflect notification urgency or an active Focus Timer.
 */
@Composable
fun PulseAmbientHorizon(
    urgency: PulseUrgency,
    isTimerActive: Boolean,
    modifier: Modifier = Modifier
) {
    val effectiveUrgency = if (isTimerActive && urgency == PulseUrgency.NONE) {
        PulseUrgency.URGENT
    } else urgency

    if (effectiveUrgency == PulseUrgency.NONE) return

    val durationMs = when (effectiveUrgency) {
        PulseUrgency.URGENT -> 950
        PulseUrgency.CALM -> 2600
        PulseUrgency.NONE -> 2600
    }

    val pulseAlpha by rememberInfiniteTransition(label = "pulse_horizon").animateFloat(
        initialValue = 0.28f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMs, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    val widthFraction by rememberInfiniteTransition(label = "pulse_width").animateFloat(
        initialValue = if (effectiveUrgency == PulseUrgency.URGENT) 0.34f else 0.22f,
        targetValue = if (effectiveUrgency == PulseUrgency.URGENT) 0.56f else 0.32f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMs, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_w"
    )

    val baseColor by animateColorAsState(
        targetValue = when {
            isTimerActive -> Color(0xFFF7C86A)
            effectiveUrgency == PulseUrgency.URGENT -> Color(0xFF96BFFA)
            else -> Color(0xFF9BE7B0)
        },
        animationSpec = AuraMotion.expressiveSpec(),
        label = "pulse_color"
    )

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(widthFraction)
                .height(3.dp)
                .clip(CircleShape)
                .background(baseColor.copy(alpha = pulseAlpha))
        )
    }
}
