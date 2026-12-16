package com.omniverselabs.aura_launcher.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omniverselabs.aura_launcher.data.AppEntry
import com.omniverselabs.aura_launcher.data.CanvasGestureRecognizer
import com.omniverselabs.aura_launcher.data.CanvasRecognitionResult
import com.omniverselabs.aura_launcher.data.CanvasShape
import com.omniverselabs.aura_launcher.ui.theme.AuraMotion
import com.omniverselabs.aura_launcher.ui.theme.AuraSpacing
import com.omniverselabs.aura_launcher.ui.theme.DetentType
import com.omniverselabs.aura_launcher.ui.theme.auraInteractive
import kotlinx.coroutines.delay

/**
 * Handles freehand drawing on the empty middle canvas:
 * - Live 2dp vector line follows the finger.
 * - On pointer lift, snaps to geometric shape (Circle/Triangle/Wave/Arrow) & flashes mapped label,
 *   OR reveals matching apps radiating for Letter-Scrubbing (Zero-UI Search).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CanvasGestureOverlay(
    enabled: Boolean,
    allApps: List<AppEntry>,
    shapeActionLabel: (CanvasShape) -> String,
    onExecuteShape: (CanvasShape) -> Unit,
    onLaunchApp: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (!enabled) return

    val context = LocalContext.current
    val strokePoints = remember { mutableStateListOf<Offset>() }
    var snappedPoints by remember { mutableStateOf<List<Offset>?>(null) }
    var flashedLabel by remember { mutableStateOf<String?>(null) }
    var scrubbedLetter by remember { mutableStateOf<Char?>(null) }
    var letterMatches by remember { mutableStateOf<List<AppEntry>>(emptyList()) }

    LaunchedEffect(flashedLabel) {
        if (flashedLabel != null) {
            delay(550L)
            flashedLabel = null
            snappedPoints = null
        }
    }

    LaunchedEffect(scrubbedLetter) {
        if (scrubbedLetter != null) {
            delay(4000L)
            scrubbedLetter = null
            letterMatches = emptyList()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(enabled, allApps) {
                detectDragGestures(
                    onDragStart = { start ->
                        strokePoints.clear()
                        strokePoints.add(start)
                        snappedPoints = null
                        flashedLabel = null
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        strokePoints.add(change.position)
                    },
                    onDragEnd = {
                        val result = CanvasGestureRecognizer.recognize(strokePoints.toList())
                        when (result) {
                            is CanvasRecognitionResult.ShapeMatch -> {
                                AuraMotion.performDetent(context, DetentType.HEAVY_CLICK)
                                snappedPoints = result.snappedPoints
                                flashedLabel = shapeActionLabel(result.shape)
                                scrubbedLetter = null
                                letterMatches = emptyList()
                                onExecuteShape(result.shape)
                            }
                            is CanvasRecognitionResult.LetterMatch -> {
                                AuraMotion.performDetent(context, DetentType.CLICK)
                                scrubbedLetter = result.letter
                                letterMatches = allApps.filter {
                                    it.label.startsWith(result.letter, ignoreCase = true)
                                }.take(6)
                            }
                            null -> Unit
                        }
                        strokePoints.clear()
                    },
                    onDragCancel = {
                        strokePoints.clear()
                    }
                )
            }
    ) {
        val activePoints = snappedPoints ?: strokePoints.toList()
        if (activePoints.size >= 2) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val path = Path().apply {
                    moveTo(activePoints.first().x, activePoints.first().y)
                    for (i in 1 until activePoints.size) {
                        lineTo(activePoints[i].x, activePoints[i].y)
                    }
                }
                drawPath(
                    path = path,
                    color = Color(0xFFD0BCFF),
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
        }

        AnimatedVisibility(
            visible = flashedLabel != null,
            enter = scaleIn() + fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color(0xFF1C1D22).copy(alpha = 0.94f))
                    .padding(horizontal = AuraSpacing.lg, vertical = AuraSpacing.sm)
            ) {
                Text(
                    text = flashedLabel ?: "",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFD0BCFF)
                )
            }
        }

        AnimatedVisibility(
            visible = scrubbedLetter != null && letterMatches.isNotEmpty(),
            enter = scaleIn() + fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = AuraSpacing.md)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(AuraSpacing.xs)
            ) {
                Text(
                    text = scrubbedLetter?.toString() ?: "",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(AuraSpacing.xs),
                    verticalArrangement = Arrangement.spacedBy(AuraSpacing.xs)
                ) {
                    letterMatches.forEach { app ->
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color(0xFF23252C).copy(alpha = 0.95f))
                                .auraInteractive(onClick = {
                                    scrubbedLetter = null
                                    letterMatches = emptyList()
                                    onLaunchApp(app.packageName)
                                })
                                .padding(horizontal = AuraSpacing.sm, vertical = AuraSpacing.xs)
                        ) {
                            Text(
                                text = app.label,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}
