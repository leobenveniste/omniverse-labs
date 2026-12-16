package com.omniverselabs.aura_launcher.ui

import android.appwidget.AppWidgetHostView
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.LocalParking
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import com.omniverselabs.aura_launcher.data.AppEntry
import com.omniverselabs.aura_launcher.data.AuraContextState
import com.omniverselabs.aura_launcher.data.CalendarEventItem
import com.omniverselabs.aura_launcher.data.CanvasShape
import com.omniverselabs.aura_launcher.data.ContextualMode
import com.omniverselabs.aura_launcher.data.LauncherConfig
import com.omniverselabs.aura_launcher.data.MediaPlayerState
import com.omniverselabs.aura_launcher.data.SoundRingerMode
import com.omniverselabs.aura_launcher.data.SystemTogglesState
import com.omniverselabs.aura_launcher.data.TiltOffset
import com.omniverselabs.aura_launcher.data.TopClockStyle
import com.omniverselabs.aura_launcher.data.WeatherState
import com.omniverselabs.aura_launcher.ui.components.CanvasGestureOverlay
import com.omniverselabs.aura_launcher.ui.theme.AppCircleIcon
import com.omniverselabs.aura_launcher.ui.theme.AuraIconPack as IconPackRegistry
import com.omniverselabs.aura_launcher.ui.theme.AuraMotion
import com.omniverselabs.aura_launcher.ui.theme.AuraSpacing
import com.omniverselabs.aura_launcher.ui.theme.DetentType
import com.omniverselabs.aura_launcher.ui.theme.MinimalOCircleIcon
import com.omniverselabs.aura_launcher.ui.theme.ScallopedThumb
import com.omniverselabs.aura_launcher.ui.theme.auraInteractive
import com.omniverselabs.aura_launcher.ui.theme.flashlightIcon
import com.omniverselabs.aura_launcher.ui.theme.rotationIcon
import com.omniverselabs.aura_launcher.ui.theme.soundModeIcon
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun HeroPage(
    config: LauncherConfig,
    allApps: List<AppEntry>,
    appsByPackage: Map<String, AppEntry>,
    weather: WeatherState?,
    nextEvent: CalendarEventItem?,
    mediaState: MediaPlayerState,
    toggles: SystemTogglesState,
    contextState: AuraContextState,
    tiltOffset: TiltOffset,
    unlockTrigger: Int,
    focusTimerSeconds: Int,
    focusTimerRunning: Boolean,
    duolingoWidgetView: AppWidgetHostView?,
    onOpenAgenda: () -> Unit,
    onLaunchApp: (String, Rect?, View?) -> Unit,
    onLaunchGoogle: () -> Unit,
    onLaunchGemini: () -> Unit,
    onLaunchQrPay: () -> Unit,
    onOpenQrScanner: () -> Unit,
    onParkingTap: () -> Unit,
    onToggleMediaPlayPause: () -> Unit,
    onNextMedia: () -> Unit,
    onCycleSound: () -> Unit,
    onToggleFlashlight: () -> Unit,
    onToggleRotation: () -> Unit,
    onBatteryTap: () -> Unit,
    onDuolingoTap: () -> Unit,
    onStartFocusTimer: (Int) -> Unit,
    onToggleFocusTimer: () -> Unit,
    onResetFocusTimer: () -> Unit,
    onExecuteShape: (CanvasShape) -> Unit,
    shapeActionLabel: (CanvasShape) -> String,
    onIconSwipeUp: (String) -> Unit,
    onSwapGridItems: (String, String) -> Unit,
    onSwapMediaDuolingo: () -> Unit,
    onDoubleTapEmpty: () -> Unit,
    onLongPressEmpty: () -> Unit,
    modifier: Modifier = Modifier
) {
    var nowMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    var isTimerExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(15_000L)
        }
    }

    // 250ms Boot / Unlock Choreography (typography -> containers -> icons) without blocking touch
    var choreoStage by remember(unlockTrigger) { mutableIntStateOf(0) }
    LaunchedEffect(unlockTrigger) {
        choreoStage = 1
        delay(60L)
        choreoStage = 2
        delay(60L)
        choreoStage = 3
    }
    val heroAlpha by animateFloatAsState(
        targetValue = if (choreoStage >= 1) 1f else 0f,
        animationSpec = tween(110),
        label = "choreo_hero"
    )
    val containerAlpha by animateFloatAsState(
        targetValue = if (choreoStage >= 2) 1f else 0f,
        animationSpec = tween(120),
        label = "choreo_containers"
    )
    val iconsScale by animateFloatAsState(
        targetValue = if (choreoStage >= 3) 1f else 0.92f,
        animationSpec = AuraMotion.snappySpring,
        label = "choreo_icons"
    )

    val view = LocalView.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = {
                        view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                        onDoubleTapEmpty()
                    },
                    onLongPress = {
                        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                        onLongPressEmpty()
                    }
                )
            }
            .padding(horizontal = AuraSpacing.md, vertical = AuraSpacing.md),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // TOP HERO: Living Clock + Kinetic Weather + Countdown + Inline Focus Timer
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    alpha = heroAlpha
                    translationX = tiltOffset.xDeg * 0.45f
                    translationY = tiltOffset.yDeg * 0.35f
                }
        ) {
            if (config.topClockStyle != TopClockStyle.HIDDEN) {
                TopHeroLockup(
                    nowMillis = nowMillis,
                    use24Hour = config.use24HourClock,
                    compact = config.topClockStyle == TopClockStyle.COMPACT,
                    weather = weather,
                    useCelsius = config.useCelsius,
                    nextEvent = nextEvent,
                    nightCalm = contextState.activeMode == ContextualMode.NIGHT_CALM,
                    onClockTap = { isTimerExpanded = !isTimerExpanded },
                    onOpenAgenda = onOpenAgenda
                )
            }

            AnimatedVisibility(
                visible = isTimerExpanded || focusTimerSeconds > 0,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                FocusTimerPill(
                    secondsRemaining = focusTimerSeconds,
                    isRunning = focusTimerRunning,
                    onStartPreset = onStartFocusTimer,
                    onToggle = onToggleFocusTimer,
                    onReset = {
                        onResetFocusTimer()
                        isTimerExpanded = false
                    }
                )
            }
        }

        // MIDDLE: Open Wallpaper Canvas supporting Live-Morphing Shapes & Letter-Scrubbing
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            CanvasGestureOverlay(
                enabled = config.canvasGesturesEnabled,
                allApps = allApps,
                shapeActionLabel = shapeActionLabel,
                onExecuteShape = onExecuteShape,
                onLaunchApp = { pkg -> onLaunchApp(pkg, null, null) }
            )
        }

        // LOWER SECTION: Morphs dynamically for Commute Mode or Standard Rhythmic Grid
        if (contextState.activeMode == ContextualMode.COMMUTE_CAR) {
            CommuteModeWorkspace(
                mediaState = mediaState,
                hasSavedParking = config.parkingSpot != null,
                onOpenMaps = { onLaunchApp("com.google.android.apps.maps", null, null) },
                onParkingTap = onParkingTap,
                onToggleMedia = onToggleMediaPlayPause,
                onNextMedia = onNextMedia,
                onLaunchGemini = onLaunchGemini,
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(containerAlpha)
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(containerAlpha),
                verticalArrangement = Arrangement.spacedBy(AuraSpacing.sm)
            ) {
                // Band 1: 4x2 Media Player + 2x2 Duolingo
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(84.dp),
                    horizontalArrangement = Arrangement.spacedBy(AuraSpacing.sm)
                ) {
                    if (config.mediaOnLeft) {
                        CompactMediaPlayer(
                            state = mediaState,
                            isAudioFocus = contextState.activeMode == ContextualMode.AUDIO_FOCUS,
                            onPlayPause = onToggleMediaPlayPause,
                            onNext = onNextMedia,
                            onLongPress = onSwapMediaDuolingo,
                            modifier = Modifier
                                .weight(2f)
                                .fillMaxHeight()
                        )
                        DuolingoTile(
                            widgetView = duolingoWidgetView,
                            onClick = onDuolingoTap,
                            onLongClick = onSwapMediaDuolingo,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    } else {
                        DuolingoTile(
                            widgetView = duolingoWidgetView,
                            onClick = onDuolingoTap,
                            onLongClick = onSwapMediaDuolingo,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                        CompactMediaPlayer(
                            state = mediaState,
                            isAudioFocus = contextState.activeMode == ContextualMode.AUDIO_FOCUS,
                            onPlayPause = onToggleMediaPlayPause,
                            onNext = onNextMedia,
                            onLongPress = onSwapMediaDuolingo,
                            modifier = Modifier
                                .weight(2f)
                                .fillMaxHeight()
                        )
                    }
                }

                // Band 2: 4x4 Asymmetric Rhythmic Grid
                Box(
                    modifier = Modifier.graphicsLayer {
                        scaleX = iconsScale
                        scaleY = iconsScale
                    }
                ) {
                    AsymmetricRhythmicGrid(
                        order = config.gridItemOrder,
                        pinnedApps = config.pinnedApps,
                        appsByPackage = appsByPackage,
                        useMinimalOPack = config.useMinimalOPack,
                        toggles = toggles,
                        headsetBatteryPercent = contextState.headsetBatteryPercent,
                        hasSavedParking = config.parkingSpot != null,
                        onLaunchApp = onLaunchApp,
                        onIconSwipeUp = onIconSwipeUp,
                        onLaunchGoogle = onLaunchGoogle,
                        onLaunchGemini = onLaunchGemini,
                        onLaunchQrPay = onLaunchQrPay,
                        onParkingTap = onParkingTap,
                        onCycleSound = onCycleSound,
                        onToggleFlashlight = onToggleFlashlight,
                        onToggleRotation = onToggleRotation,
                        onBatteryTap = onBatteryTap,
                        onSwapItems = onSwapGridItems
                    )
                }

                // Band 3 (Optional): Kinetic Wheel / Rotating Compass along bottom edge
                if (config.kineticWheelEnabled) {
                    KineticWheelCompass(
                        toggles = toggles,
                        onCycleSound = onCycleSound,
                        onToggleFlashlight = onToggleFlashlight,
                        onToggleRotation = onToggleRotation,
                        onOpenQrScanner = onOpenQrScanner,
                        onParkingTap = onParkingTap,
                        onStartTimer = { onStartFocusTimer(25 * 60) }
                    )
                }
            }
        }
    }
}

@Composable
private fun TopHeroLockup(
    nowMillis: Long,
    use24Hour: Boolean,
    compact: Boolean,
    weather: WeatherState?,
    useCelsius: Boolean,
    nextEvent: CalendarEventItem?,
    nightCalm: Boolean,
    onClockTap: () -> Unit,
    onOpenAgenda: () -> Unit
) {
    val dateText = remember(nowMillis) {
        SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date(nowMillis))
    }
    val hourText = remember(nowMillis, use24Hour) {
        SimpleDateFormat(if (use24Hour) "HH" else "hh", Locale.getDefault()).format(Date(nowMillis))
    }
    val minText = remember(nowMillis) {
        SimpleDateFormat("mm", Locale.getDefault()).format(Date(nowMillis))
    }

    val hourInt = remember(nowMillis) { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val livingAccent = remember(hourInt, nightCalm) {
        when {
            nightCalm -> Color(0xFF9FB4E8)
            hourInt in 6..10 -> Color(0xFFF7C86A) // Dawn gold
            hourInt in 11..16 -> Color(0xFF96BFFA) // Day sky
            hourInt in 17..20 -> Color(0xFFF79489) // Sunset coral
            else -> Color(0xFFB799F7) // Evening lavender
        }
    }

    val countdownText = remember(nextEvent, nowMillis) {
        if (nextEvent == null) null
        else {
            val diffMin = ((nextEvent.startMillis - nowMillis) / 60_000L).toInt()
            when {
                diffMin <= 0 -> "now"
                diffMin < 60 -> "in ${diffMin}m"
                else -> "in ${diffMin / 60}h"
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = AuraSpacing.xs),
        verticalArrangement = Arrangement.spacedBy(AuraSpacing.xxs)
    ) {
        Text(
            text = dateText,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = if (nightCalm) 0.68f else 0.88f)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.auraInteractive(pressedScale = 0.96f, onClick = onClockTap)
            ) {
                val clockSize = if (compact) 46.sp else 62.sp
                Text(
                    text = hourText,
                    fontSize = clockSize,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFF6EFE8).copy(alpha = if (nightCalm) 0.82f else 1f),
                    letterSpacing = (-2.5).sp
                )
                Text(
                    text = ":$minText",
                    fontSize = clockSize,
                    fontWeight = FontWeight.SemiBold,
                    color = livingAccent,
                    letterSpacing = (-2.5).sp
                )
            }

            if (weather != null) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = if (weather.weatherCode <= 2) Icons.Rounded.WbSunny else Icons.Rounded.Cloud,
                        contentDescription = "Weather",
                        tint = if (weather.weatherCode <= 2) Color(0xFFF7C86A) else Color(0xFFE3E8F0),
                        modifier = Modifier.size(if (compact) 26.dp else 32.dp)
                    )
                    Text(
                        text = weather.formattedTemp(useCelsius),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-1).sp,
                        color = Color.White
                    )
                }
            }
        }

        if (nextEvent != null) {
            Row(
                modifier = Modifier
                    .padding(top = AuraSpacing.xxs)
                    .auraInteractive(onClick = onOpenAgenda),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AuraSpacing.xs)
            ) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(16.dp)
                        .clip(CircleShape)
                        .background(livingAccent)
                )
                if (countdownText != null) {
                    Text(
                        text = countdownText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = livingAccent
                    )
                }
                Text(
                    text = nextEvent.compactSummary(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.90f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun FocusTimerPill(
    secondsRemaining: Int,
    isRunning: Boolean,
    onStartPreset: (Int) -> Unit,
    onToggle: () -> Unit,
    onReset: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = AuraSpacing.xs)
            .clip(CircleShape)
            .background(Color(0xFF23252C).copy(alpha = 0.94f))
            .padding(horizontal = AuraSpacing.sm, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        if (secondsRemaining <= 0) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AuraSpacing.xs)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Timer,
                    contentDescription = "Focus Timer",
                    tint = Color(0xFFF7C86A),
                    modifier = Modifier.size(18.dp)
                )
                listOf(25 to "25m", 15 to "15m", 5 to "5m").forEach { (mins, label) ->
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0xFF2F323B))
                            .auraInteractive(onClick = { onStartPreset(mins * 60) })
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                }
            }
        } else {
            val mins = secondsRemaining / 60
            val secs = secondsRemaining % 60
            Text(
                text = String.format(Locale.getDefault(), "%02d:%02d", mins, secs),
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-1).sp,
                color = Color(0xFFF7C86A)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(AuraSpacing.xs)) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFF7C86A))
                        .auraInteractive(onClick = onToggle),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isRunning) "Pause timer" else "Resume timer",
                        tint = Color(0xFF1A1B20),
                        modifier = Modifier.size(18.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF2F323B))
                        .auraInteractive(onClick = onReset),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Reset timer",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CommuteModeWorkspace(
    mediaState: MediaPlayerState,
    hasSavedParking: Boolean,
    onOpenMaps: () -> Unit,
    onParkingTap: () -> Unit,
    onToggleMedia: () -> Unit,
    onNextMedia: () -> Unit,
    onLaunchGemini: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(AuraSpacing.sm)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AuraSpacing.xs)
        ) {
            Icon(
                imageVector = Icons.Rounded.DirectionsCar,
                contentDescription = "Commute Mode",
                tint = Color(0xFF96BFFA),
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "COMMUTE MODE",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF96BFFA)
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp),
            horizontalArrangement = Arrangement.spacedBy(AuraSpacing.sm)
        ) {
            Row(
                modifier = Modifier
                    .weight(1.4f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xFF96BFFA))
                    .auraInteractive(onClick = onOpenMaps)
                    .padding(AuraSpacing.md),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AuraSpacing.sm)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Navigation,
                    contentDescription = "Maps",
                    tint = Color(0xFF0E294D),
                    modifier = Modifier.size(30.dp)
                )
                Text(
                    text = "Navigate",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF0E294D)
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(24.dp))
                    .background(if (hasSavedParking) Color(0xFF5DD39E) else Color(0xFF83D4C8))
                    .auraInteractive(onClick = onParkingTap)
                    .padding(AuraSpacing.sm),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocalParking,
                    contentDescription = "Parking",
                    tint = Color(0xFF0B3630),
                    modifier = Modifier.size(26.dp)
                )
                Text(
                    text = if (hasSavedParking) "Find Car" else "Save Spot",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF0B3630)
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(84.dp),
            horizontalArrangement = Arrangement.spacedBy(AuraSpacing.sm)
        ) {
            CompactMediaPlayer(
                state = mediaState,
                isAudioFocus = true,
                onPlayPause = onToggleMedia,
                onNext = onNextMedia,
                onLongPress = {},
                modifier = Modifier
                    .weight(2f)
                    .fillMaxHeight()
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xFF99A9F7))
                    .auraInteractive(onClick = onLaunchGemini),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = "Gemini Voice",
                    tint = Color(0xFF131A45),
                    modifier = Modifier.size(28.dp)
                )
                Text(
                    text = "Gemini",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF131A45)
                )
            }
        }
    }
}

@Composable
private fun KineticWheelCompass(
    toggles: SystemTogglesState,
    onCycleSound: () -> Unit,
    onToggleFlashlight: () -> Unit,
    onToggleRotation: () -> Unit,
    onOpenQrScanner: () -> Unit,
    onParkingTap: () -> Unit,
    onStartTimer: () -> Unit
) {
    val context = LocalContext.current
    val items = remember(toggles) {
        listOf(
            "Sound: ${toggles.soundMode.name.lowercase().replaceFirstChar { it.uppercase() }}" to onCycleSound,
            (if (toggles.isFlashlightOn) "Torch On" else "Torch Off") to onToggleFlashlight,
            (if (toggles.isRotationLocked) "Rot Locked" else "Auto Rotate") to onToggleRotation,
            "Scan QR" to onOpenQrScanner,
            "Parking" to onParkingTap,
            "Focus 25m" to onStartTimer
        )
    }

    var activeIndex by remember { mutableIntStateOf(0) }
    var dragAccumulator by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(36.dp)
            .pointerInput(items) {
                detectDragGestures(
                    onDrag = { change, dragAmount ->
                        change.consume()
                        dragAccumulator += dragAmount.x
                        if (abs(dragAccumulator) > 56f) {
                            val dir = if (dragAccumulator > 0) -1 else 1
                            activeIndex = (activeIndex + dir + items.size) % items.size
                            dragAccumulator = 0f
                            AuraMotion.performDetent(context, DetentType.TICK)
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val prevIdx = (activeIndex - 1 + items.size) % items.size
            val nextIdx = (activeIndex + 1) % items.size

            Text(
                text = items[prevIdx].first,
                fontSize = 11.sp,
                color = Color.White.copy(alpha = 0.35f),
                modifier = Modifier.auraInteractive(onClick = {
                    activeIndex = prevIdx
                    items[prevIdx].second()
                })
            )
            Text(
                text = items[activeIndex].first,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFFD0BCFF),
                modifier = Modifier.auraInteractive(onClick = { items[activeIndex].second() })
            )
            Text(
                text = items[nextIdx].first,
                fontSize = 11.sp,
                color = Color.White.copy(alpha = 0.35f),
                modifier = Modifier.auraInteractive(onClick = {
                    activeIndex = nextIdx
                    items[nextIdx].second()
                })
            )
        }
    }
}

@Composable
private fun CompactMediaPlayer(
    state: MediaPlayerState,
    isAudioFocus: Boolean,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier
) {
    val wavePhase by rememberInfiniteTransition(label = "media_wave").animateFloat(
        initialValue = 0f,
        targetValue = (2f * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )
    val waveAmplitude by animateFloatAsState(
        targetValue = if (state.isPlaying) 3.5f else 0f,
        animationSpec = AuraMotion.expressiveSpring,
        label = "wave_amp"
    )
    val containerColor = if (isAudioFocus) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.32f)
    } else {
        MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.92f)
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(containerColor)
            .auraInteractive(onLongClick = onLongPress, onClick = onPlayPause),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(76.dp)
                .fillMaxHeight()
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            if (state.albumArt != null) {
                Image(
                    bitmap = state.albumArt,
                    contentDescription = state.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = "Media",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(horizontal = AuraSpacing.sm, vertical = AuraSpacing.xs),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = state.title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (state.artist.isNotBlank()) {
                        Text(
                            text = state.artist,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .auraInteractive(onClick = onPlayPause),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (state.isPlaying) "Pause" else "Play",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            val progressColor = MaterialTheme.colorScheme.primary
            val trackColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .auraInteractive(onClick = onNext)
            ) {
                val cy = size.height / 2f
                val activeWidth = size.width * state.progress.coerceAtLeast(0.05f)
                drawLine(
                    color = trackColor,
                    start = Offset(activeWidth, cy),
                    end = Offset(size.width, cy),
                    strokeWidth = 2.5.dp.toPx(),
                    cap = StrokeCap.Round
                )

                val path = Path()
                val steps = 48
                for (i in 0..steps) {
                    val x = (i.toFloat() / steps) * activeWidth
                    val y = cy + waveAmplitude * sin((x / 10f) + wavePhase)
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(
                    path = path,
                    color = progressColor,
                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }
    }
}

@Composable
private fun DuolingoTile(
    widgetView: AppWidgetHostView?,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF58CC02))
            .auraInteractive(onLongClick = onLongClick, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (widgetView != null) {
            AndroidView(
                factory = { widgetView },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocalFireDepartment,
                    contentDescription = "Duolingo",
                    tint = Color(0xFFFFD43B),
                    modifier = Modifier.size(28.dp)
                )
                Text(
                    text = "Duolingo",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun AsymmetricRhythmicGrid(
    order: List<String>,
    pinnedApps: List<String>,
    appsByPackage: Map<String, AppEntry>,
    useMinimalOPack: Boolean,
    toggles: SystemTogglesState,
    headsetBatteryPercent: Int?,
    hasSavedParking: Boolean,
    onLaunchApp: (String, Rect?, View?) -> Unit,
    onIconSwipeUp: (String) -> Unit,
    onLaunchGoogle: () -> Unit,
    onLaunchGemini: () -> Unit,
    onLaunchQrPay: () -> Unit,
    onParkingTap: () -> Unit,
    onCycleSound: () -> Unit,
    onToggleFlashlight: () -> Unit,
    onToggleRotation: () -> Unit,
    onBatteryTap: () -> Unit,
    onSwapItems: (String, String) -> Unit
) {
    val itemBounds = remember { mutableStateMapOf<String, Rect>() }
    var draggingId by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }
    val view = LocalView.current
    val context = LocalContext.current

    fun itemSpanWeight(id: String): Float = when (id) {
        "pill:qr_parking", "pill:google_gemini", "pill:battery" -> 2f
        else -> 1f
    }

    @Composable
    fun RenderGridSlot(id: String, modifier: Modifier) {
        val isDragging = draggingId == id
        val scale by animateFloatAsState(
            targetValue = if (isDragging) 1.08f else 1f,
            animationSpec = AuraMotion.snappySpring,
            label = "drag_scale"
        )

        val dragModifier = modifier
            .zIndex(if (isDragging) 10f else 0f)
            .onGloballyPositioned { coords ->
                itemBounds[id] = coords.boundsInWindow()
            }
            .offset {
                if (isDragging) {
                    IntOffset(dragOffset.x.roundToInt(), dragOffset.y.roundToInt())
                } else {
                    IntOffset.Zero
                }
            }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .pointerInput(id, order) {
                detectDragGesturesAfterLongPress(
                    onDragStart = {
                        AuraMotion.performDetent(context, DetentType.HEAVY_CLICK)
                        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                        draggingId = id
                        dragOffset = Offset.Zero
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        dragOffset += dragAmount
                    },
                    onDragEnd = {
                        val origin = itemBounds[id]
                        if (origin != null) {
                            val dropCenter = origin.center + dragOffset
                            val target = itemBounds.entries.firstOrNull { (otherId, rect) ->
                                otherId != id && rect.contains(dropCenter)
                            }?.key
                            if (target != null) {
                                AuraMotion.performDetent(context, DetentType.CLICK)
                                onSwapItems(id, target)
                            }
                        }
                        draggingId = null
                        dragOffset = Offset.Zero
                    },
                    onDragCancel = {
                        draggingId = null
                        dragOffset = Offset.Zero
                    }
                )
            }

        Box(modifier = dragModifier, contentAlignment = Alignment.Center) {
            when {
                id.startsWith("app:") -> {
                    val idx = id.removePrefix("app:").toIntOrNull() ?: 0
                    val pkg = pinnedApps.getOrElse(idx) { "" }
                    val app = appsByPackage[pkg]
                    var swipeDragY by remember { mutableFloatStateOf(0f) }
                    AppCircleIcon(
                        packageName = pkg,
                        label = app?.label ?: pkg,
                        bitmap = app?.iconBitmap,
                        useMinimalOPack = useMinimalOPack,
                        fallbackColor = app?.fallbackPastel ?: Color(0xFF9BE7B0),
                        size = 56.dp,
                        modifier = Modifier
                            .pointerInput(pkg) {
                                detectDragGestures(
                                    onDragStart = { swipeDragY = 0f },
                                    onDrag = { change, drag ->
                                        if (drag.y < 0f) {
                                            swipeDragY += drag.y
                                            if (swipeDragY < -44f) {
                                                change.consume()
                                            }
                                        }
                                    },
                                    onDragEnd = {
                                        if (swipeDragY < -44f) {
                                            AuraMotion.performDetent(context, DetentType.CLICK)
                                            onIconSwipeUp(pkg)
                                        }
                                        swipeDragY = 0f
                                    }
                                )
                            }
                            .auraInteractive(onClick = { onLaunchApp(pkg, itemBounds[id], view) })
                    )
                }

                id == "pill:qr_parking" -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF23252C)),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MinimalOCircleIcon(
                            style = IconPackRegistry.qrPayStyle,
                            contentDescription = "QR Payment",
                            size = 44.dp,
                            modifier = Modifier.auraInteractive(onClick = onLaunchQrPay)
                        )
                        MinimalOCircleIcon(
                            style = IconPackRegistry.parkingStyle.copy(
                                circleColor = if (hasSavedParking) Color(0xFF5DD39E) else IconPackRegistry.parkingStyle.circleColor
                            ),
                            contentDescription = "Save Parking Spot",
                            size = 44.dp,
                            modifier = Modifier.auraInteractive(onClick = onParkingTap)
                        )
                    }
                }

                id == "pill:google_gemini" -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF23252C)),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MinimalOCircleIcon(
                            style = IconPackRegistry.googleStyle,
                            contentDescription = "Google",
                            size = 44.dp,
                            modifier = Modifier.auraInteractive(onClick = onLaunchGoogle)
                        )
                        MinimalOCircleIcon(
                            style = IconPackRegistry.geminiStyle,
                            contentDescription = "Gemini",
                            size = 44.dp,
                            modifier = Modifier.auraInteractive(onClick = onLaunchGemini)
                        )
                    }
                }

                id == "pill:battery" -> {
                    SplitBatteryPill(
                        phonePercent = toggles.batteryPercent,
                        isCharging = toggles.isCharging,
                        isSaver = toggles.isBatterySaver,
                        headsetPercent = headsetBatteryPercent,
                        onClick = onBatteryTap,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                    )
                }

                id == "toggle:flashlight" -> {
                    val bg by animateColorAsState(
                        targetValue = if (toggles.isFlashlightOn) Color(0xFFFBE6C6) else Color(0xFFD6DAE6),
                        animationSpec = AuraMotion.expressiveSpec(),
                        label = "flash_bg"
                    )
                    MinimalOCircleIcon(
                        style = com.omniverselabs.aura_launcher.ui.theme.MinimalOStyle(
                            circleColor = bg,
                            glyphColor = Color(0xFF1A1C22),
                            icon = flashlightIcon()
                        ),
                        contentDescription = "Flashlight",
                        size = 56.dp,
                        modifier = Modifier.auraInteractive(onClick = onToggleFlashlight)
                    )
                }

                id == "toggle:rotation" -> {
                    val bg by animateColorAsState(
                        targetValue = if (toggles.isRotationLocked) Color(0xFFB799F7) else Color(0xFFD0D5DD),
                        animationSpec = AuraMotion.expressiveSpec(),
                        label = "rot_bg"
                    )
                    MinimalOCircleIcon(
                        style = com.omniverselabs.aura_launcher.ui.theme.MinimalOStyle(
                            circleColor = bg,
                            glyphColor = Color(0xFF1A1C22),
                            icon = rotationIcon(toggles.isRotationLocked)
                        ),
                        contentDescription = "Rotation Lock",
                        size = 56.dp,
                        modifier = Modifier.auraInteractive(onClick = onToggleRotation)
                    )
                }

                id == "toggle:sound" -> {
                    VerticalScallopedSoundPill(
                        mode = toggles.soundMode,
                        onClick = onCycleSound,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(124.dp)
                    )
                }
            }
        }
    }

    val row1 = order.subList(0, 4)
    val row2 = order.subList(4, 7)
    val row3Left = order.subList(7, 9)
    val row4Left = order.subList(10, 12)
    val verticalItem = order[9]

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(AuraSpacing.sm)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AuraSpacing.sm)
        ) {
            row1.forEach { id -> RenderGridSlot(id, Modifier.weight(itemSpanWeight(id))) }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AuraSpacing.sm)
        ) {
            row2.forEach { id -> RenderGridSlot(id, Modifier.weight(itemSpanWeight(id))) }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AuraSpacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(3f),
                verticalArrangement = Arrangement.spacedBy(AuraSpacing.sm)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(AuraSpacing.sm)
                ) {
                    row3Left.forEach { id -> RenderGridSlot(id, Modifier.weight(itemSpanWeight(id))) }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(AuraSpacing.sm)
                ) {
                    row4Left.forEach { id -> RenderGridSlot(id, Modifier.weight(itemSpanWeight(id))) }
                }
            }

            RenderGridSlot(verticalItem, Modifier.weight(1f))
        }
    }
}

/**
 * Splits smoothly into twin pills (Phone % + Headphones %) when Bluetooth earbuds are connected.
 */
@Composable
private fun SplitBatteryPill(
    phonePercent: Int,
    isCharging: Boolean,
    isSaver: Boolean,
    headsetPercent: Int?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedContent(
        targetState = headsetPercent,
        label = "split_battery",
        modifier = modifier
    ) { btPct ->
        if (btPct != null) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SingleBatteryPill(
                    percent = phonePercent,
                    isCharging = isCharging,
                    isSaver = isSaver,
                    showHeadphones = false,
                    onClick = onClick,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
                SingleBatteryPill(
                    percent = btPct,
                    isCharging = false,
                    isSaver = false,
                    showHeadphones = true,
                    onClick = onClick,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
        } else {
            SingleBatteryPill(
                percent = phonePercent,
                isCharging = isCharging,
                isSaver = isSaver,
                showHeadphones = false,
                onClick = onClick,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun SingleBatteryPill(
    percent: Int,
    isCharging: Boolean,
    isSaver: Boolean,
    showHeadphones: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fillColor = when {
        showHeadphones -> Color(0xFF96BFFA)
        isSaver -> Color(0xFFF7C86A)
        percent <= 20 -> Color(0xFFF79489)
        else -> Color(0xFF9BE7B0)
    }
    val fraction by animateFloatAsState(
        targetValue = (percent / 100f).coerceIn(0.15f, 1f),
        animationSpec = AuraMotion.gentleSpring,
        label = "battery_fill"
    )

    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(Color(0xFF23252C))
            .auraInteractive(onClick = onClick),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction)
                .fillMaxHeight()
                .clip(CircleShape)
                .background(fillColor)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (showHeadphones) 8.dp else AuraSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (showHeadphones) {
                Icon(
                    imageVector = Icons.Rounded.Headphones,
                    contentDescription = "Headphones",
                    tint = Color(0xFF0E294D),
                    modifier = Modifier.size(14.dp)
                )
            } else if (isCharging) {
                Icon(
                    imageVector = Icons.Rounded.Bolt,
                    contentDescription = "Charging",
                    tint = Color(0xFF10381C),
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                text = "$percent%",
                fontSize = if (showHeadphones) 13.sp else 16.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.5).sp,
                color = if (showHeadphones) Color(0xFF0E294D) else Color(0xFF10381C)
            )
        }
    }
}

@Composable
private fun VerticalScallopedSoundPill(
    mode: SoundRingerMode,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val targetBias = when (mode) {
        SoundRingerMode.SOUND -> 0f
        SoundRingerMode.VIBRATE -> 0.5f
        SoundRingerMode.MUTE -> 1f
    }
    val bias by animateFloatAsState(
        targetValue = targetBias,
        animationSpec = AuraMotion.snappySpring,
        label = "sound_bias"
    )
    val thumbColor by animateColorAsState(
        targetValue = when (mode) {
            SoundRingerMode.SOUND -> Color(0xFFD0BCFF)
            SoundRingerMode.VIBRATE -> Color(0xFF96BFFA)
            SoundRingerMode.MUTE -> Color(0xFFF79489)
        },
        animationSpec = AuraMotion.expressiveSpec(),
        label = "sound_color"
    )

    BoxWithConstraints(
        modifier = modifier
            .clip(CircleShape)
            .background(Color(0xFF23252C))
            .auraInteractive(onClick = onClick)
            .padding(vertical = AuraSpacing.xs),
        contentAlignment = Alignment.TopCenter
    ) {
        val travel = (maxHeight - 48.dp).coerceAtLeast(0.dp)
        val topOffset by animateDpAsState(
            targetValue = travel * bias,
            animationSpec = AuraMotion.snappySpec(),
            label = "sound_offset"
        )

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            repeat(3) {
                Box(
                    modifier = Modifier
                        .size(4.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.25f))
                )
            }
        }

        ScallopedThumb(
            color = thumbColor,
            size = 48.dp,
            modifier = Modifier.offset(y = topOffset)
        ) {
            Icon(
                imageVector = soundModeIcon(mode.ordinal),
                contentDescription = "Sound mode",
                tint = Color(0xFF18161E),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
