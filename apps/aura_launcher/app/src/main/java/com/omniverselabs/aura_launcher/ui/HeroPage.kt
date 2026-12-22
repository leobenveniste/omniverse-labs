package com.omniverselabs.aura_launcher.ui

import android.app.AlarmManager
import android.appwidget.AppWidgetHostView
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import android.provider.AlarmClock
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntOffsetAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Umbrella
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.LocalParking
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Videocam
import androidx.core.graphics.drawable.toBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.boundsInRoot
import com.omniverselabs.aura_launcher.data.FolderConfig
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import com.omniverselabs.aura_launcher.data.AppEntry
import com.omniverselabs.aura_launcher.data.AuraContextState
import com.omniverselabs.aura_launcher.data.CalendarEventItem
import com.omniverselabs.aura_launcher.data.CalendarRepository
import com.omniverselabs.aura_launcher.data.CanvasShape
import com.omniverselabs.aura_launcher.data.ClockLayoutPreset
import com.omniverselabs.aura_launcher.data.ClockMinuteColorOption
import com.omniverselabs.aura_launcher.data.ConnectivitySignalState
import com.omniverselabs.aura_launcher.data.ContextualMode
import com.omniverselabs.aura_launcher.data.HealthSnapshot
import com.omniverselabs.aura_launcher.data.LauncherConfig
import com.omniverselabs.aura_launcher.data.MediaPlayerState
import com.omniverselabs.aura_launcher.data.NotificationIconItem
import com.omniverselabs.aura_launcher.data.SoundRingerMode
import com.omniverselabs.aura_launcher.data.SystemTogglesManager
import com.omniverselabs.aura_launcher.data.SystemTogglesState
import com.omniverselabs.aura_launcher.data.TiltOffset
import com.omniverselabs.aura_launcher.data.TopClockStyle
import com.omniverselabs.aura_launcher.data.WeatherState
import com.omniverselabs.aura_launcher.ui.theme.AppCircleIcon
import com.omniverselabs.aura_launcher.ui.theme.AuraFontRegistry
import com.omniverselabs.aura_launcher.ui.theme.AuraMotion
import com.omniverselabs.aura_launcher.ui.theme.AuraSpacing
import com.omniverselabs.aura_launcher.ui.theme.DetentType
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
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

private data class GridPlacement(
    val id: String,
    val col: Int,
    val row: Int,
    val colSpan: Int,
    val rowSpan: Int
)

private fun itemDimensions(id: String): Pair<Int, Int> = when (id) {
    "widget:media" -> 3 to 2
    "widget:duolingo" -> 2 to 2
    "pill:battery", "pill:google_gemini" -> 2 to 1
    "toggle:sound" -> 1 to 2
    else -> 1 to 1
}

private fun packIntoFiveColumnGrid(order: List<String>): List<GridPlacement> {
    val cols = 5
    val grid = Array(12) { BooleanArray(cols) }
    val placements = mutableListOf<GridPlacement>()

    for (id in order) {
        val (cw, ch) = itemDimensions(id)
        var placed = false
        for (r in 0 until 12 - ch + 1) {
            for (c in 0..cols - cw) {
                var fits = true
                for (dr in 0 until ch) {
                    for (dc in 0 until cw) {
                        if (grid[r + dr][c + dc]) {
                            fits = false
                            break
                        }
                    }
                    if (!fits) break
                }
                if (fits) {
                    for (dr in 0 until ch) {
                        for (dc in 0 until cw) {
                            grid[r + dr][c + dc] = true
                        }
                    }
                    placements.add(GridPlacement(id, c, r, cw, ch))
                    placed = true
                    break
                }
            }
            if (placed) break
        }
    }
    return placements
}

@Composable
fun HeroPage(
    config: LauncherConfig,
    allApps: List<AppEntry>,
    appsByPackage: Map<String, AppEntry>,
    weather: WeatherState?,
    connectivityState: ConnectivitySignalState,
    healthState: HealthSnapshot = HealthSnapshot(),
    onAddWater: (Int) -> Unit = {},
    notificationIcons: List<NotificationIconItem> = emptyList(),
    onOpenNotifications: () -> Unit = {},
    nextEvent: CalendarEventItem?,
    upcomingEvents: List<CalendarEventItem> = emptyList(),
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
    onParkingTap: () -> Unit,
    onToggleMediaPlayPause: () -> Unit,
    onOpenMediaApp: () -> Unit,
    onPreviousMedia: () -> Unit,
    onNextMedia: () -> Unit,
    onSelectSoundMode: (SoundRingerMode) -> Unit,
    onToggleFlashlight: () -> Unit,
    onSetTorchStrength: (Int) -> Unit = {},
    onUpdateQuickNote: (String) -> Unit = {},
    onToggleRotation: () -> Unit,
    onBatteryTap: () -> Unit,
    onPickDuolingoWidget: () -> Unit,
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
    onUpdateObstacles: (List<Rect>) -> Unit = {},
    onAppInfo: (String) -> Unit = {},
    onUninstallApp: (String) -> Unit = {},
    onRemoveGridItem: (String) -> Unit = {},
    onToggleManualDrivingMode: () -> Unit = {},
    onGridBoundsChanged: (Rect) -> Unit = {},
    externalDragPos: Offset? = null,
    isAndroidAutoActive: Boolean = false,
    isManualDrivingMode: Boolean = false,
    isVisible: Boolean = true,
    onOpenDrawer: () -> Unit = {},
    onClearParking: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var nowMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    var isTimerExpanded by remember { mutableStateOf(false) }

    androidx.compose.runtime.DisposableEffect(isVisible) {
        if (!isVisible) return@DisposableEffect onDispose {}
        nowMillis = System.currentTimeMillis()
        val receiver = object : android.content.BroadcastReceiver() {
            override fun onReceive(ctx: android.content.Context?, intent: Intent?) {
                nowMillis = System.currentTimeMillis()
            }
        }
        val filter = android.content.IntentFilter(Intent.ACTION_TIME_TICK)
        androidx.core.content.ContextCompat.registerReceiver(
            context,
            receiver,
            filter,
            androidx.core.content.ContextCompat.RECEIVER_EXPORTED
        )
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    var choreoStage by remember(unlockTrigger) { mutableIntStateOf(0) }
    LaunchedEffect(unlockTrigger) {
        choreoStage = 1
        delay(60L)
        choreoStage = 2
        delay(60L)
        choreoStage = 3
    }
    val pageAlpha by animateFloatAsState(
        targetValue = if (choreoStage >= 1) 1f else 0f,
        animationSpec = tween(120),
        label = "choreo_alpha"
    )
    val pageScale by animateFloatAsState(
        targetValue = if (choreoStage >= 3) 1f else 0.96f,
        animationSpec = AuraMotion.snappySpring,
        label = "choreo_scale"
    )

    val view = LocalView.current

    // Shared 4-slot top contextual chip pool (above Clock, in the 52dp top bar zone)
    var dismissedClipboardText by remember { mutableStateOf<String?>(null) }
    var dismissedWeatherReminderKey by remember { mutableStateOf<String?>(null) }
    var dismissedHomeWifiSsid by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(connectivityState.wifiConnected, connectivityState.wifiSsid) {
        if (!connectivityState.wifiConnected || !connectivityState.wifiSsid.equals(dismissedHomeWifiSsid, ignoreCase = true)) {
            dismissedHomeWifiSsid = null
        }
    }
    val isOnHomeWifi = remember(config.homeWifiQuickAccessEnabled, config.homeWifiSsid, connectivityState.wifiConnected, connectivityState.wifiSsid, dismissedHomeWifiSsid) {
        config.homeWifiQuickAccessEnabled &&
            connectivityState.wifiConnected &&
            config.homeWifiSsid.isNotBlank() &&
            connectivityState.wifiSsid.equals(config.homeWifiSsid.trim(), ignoreCase = true) &&
            !connectivityState.wifiSsid.equals(dismissedHomeWifiSsid, ignoreCase = true)
    }
    val weatherEventReminder = remember(config.weatherEventRemindersEnabled, weather, upcomingEvents, nextEvent, nowMillis, dismissedWeatherReminderKey) {
        if (!config.weatherEventRemindersEnabled || weather == null) return@remember null
        val source = if (upcomingEvents.isNotEmpty()) upcomingEvents else listOfNotNull(nextEvent)
        val eventWithAddress = source.firstOrNull { ev ->
            !ev.allDay &&
                !ev.isTomorrow() &&
                ev.endMillis > nowMillis &&
                ev.location.isNotBlank()
        } ?: return@remember null
        val code = weather.weatherCode
        val isRainOrStorm = code in 51..67 || code in 80..82 || code in 95..99
        val isHotSunny = (code == 0 || code == 1) && weather.isDay && weather.temperatureCelsius >= 26.0
        val kind = when {
            isRainOrStorm -> "umbrella"
            isHotSunny -> "sunglasses"
            else -> return@remember null
        }
        val key = "${eventWithAddress.eventId}:${eventWithAddress.startMillis}:$kind"
        if (key == dismissedWeatherReminderKey) return@remember null
        val title = if (kind == "umbrella") "Umbrella" else "Shades"
        Triple(title, eventWithAddress.location, key)
    }
    val clipboardSuggestion = remember(isVisible, unlockTrigger, dismissedClipboardText) {
        if (!isVisible) null
        else runCatching {
            val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? ClipboardManager
            val text = cm?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()?.trim().orEmpty()
            if (text.isBlank() || text == dismissedClipboardText) null
            else when {
                text.startsWith("http://") || text.startsWith("https://") -> Triple("Open link", text, "url")
                Regex("""^\+?[0-9\s\-()]{7,18}$""").matches(text) -> Triple("Call", text, "tel")
                else -> null
            }
        }.getOrNull()
    }
    val currentHourTop = remember(nowMillis) {
        Calendar.getInstance().apply { timeInMillis = nowMillis }.get(Calendar.HOUR_OF_DAY)
    }
    val shouldRemindWater = remember(
        healthState.hydrationReminderMinutes,
        healthState.waterCount,
        healthState.waterGoal,
        healthState.lastWaterAddedAtMillis,
        nowMillis,
        currentHourTop,
        contextState.activeMode
    ) {
        healthState.shouldShowHydrationReminder(
            nowMillis = nowMillis,
            hourOfDay = currentHourTop,
            isNightCalm = contextState.activeMode == ContextualMode.NIGHT_CALM
        )
    }
    var isCelebratingWater by remember { mutableStateOf(false) }
    var burstProgress by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isCelebratingWater) {
        if (isCelebratingWater) {
            burstProgress = 0f
            androidx.compose.animation.core.animate(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = 950,
                    easing = androidx.compose.animation.core.FastOutSlowInEasing
                )
            ) { value, _ -> burstProgress = value }
            kotlinx.coroutines.delay(260L)
            isCelebratingWater = false
            burstProgress = 0f
        }
    }
    val celebrationScale by animateFloatAsState(
        targetValue = when {
            !isCelebratingWater -> 1f
            burstProgress < 0.22f -> 1.38f
            burstProgress < 0.55f -> 1.10f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessMediumLow),
        label = "water_celebration_scale"
    )
    val celebrationRotation by animateFloatAsState(
        targetValue = when {
            !isCelebratingWater -> 0f
            burstProgress < 0.18f -> -9f
            burstProgress < 0.36f -> 8f
            burstProgress < 0.54f -> -3f
            else -> 0f
        },
        animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium),
        label = "water_celebration_rot"
    )
    val openGoogleHomeQuickAccess: () -> Unit = {
        val ghIntent = context.packageManager.getLaunchIntentForPackage("com.google.android.apps.chromecast.app")
        if (ghIntent != null) {
            runCatching { context.startActivity(ghIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        } else {
            onLaunchApp("com.google.android.apps.chromecast.app", null, null)
        }
    }
    val openEventLocationTop: (String) -> Unit = { location ->
        val mapsIntent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + Uri.encode(location)))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(mapsIntent) }
    }

    // Track exact appearance order so: 1st -> top-right, 2nd -> top-left, 3rd -> top-right, 4th -> top-left
    val activeChipIdsNow = buildList {
        if (focusTimerSeconds > 0) add("timer")
        if (shouldRemindWater || isCelebratingWater) add("water")
        if (isOnHomeWifi) add("home")
        if (weatherEventReminder != null) add("weather")
        if (clipboardSuggestion != null) add("clipboard")
    }
    val chipAppearanceOrder = remember { androidx.compose.runtime.mutableStateListOf<String>() }
    LaunchedEffect(activeChipIdsNow) {
        chipAppearanceOrder.removeAll { it !in activeChipIdsNow }
        activeChipIdsNow.forEach { id ->
            if (id !in chipAppearanceOrder) chipAppearanceOrder.add(id)
        }
    }
    val pooledChips = chipAppearanceOrder.filter { it in activeChipIdsNow }.take(4)
    val rightPoolChips = pooledChips.filterIndexed { idx, _ -> idx % 2 == 0 }
    val leftPoolChips = pooledChips.filterIndexed { idx, _ -> idx % 2 == 1 }

    Box(modifier = modifier.fillMaxSize()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                alpha = pageAlpha
                scaleX = pageScale
                scaleY = pageScale
                translationX = tiltOffset.xDeg * 0.10f
                translationY = tiltOffset.yDeg * 0.10f
            }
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
            .padding(
                start = com.omniverselabs.aura_launcher.ui.components.AuraGridMetrics.HORIZONTAL_PADDING,
                end = com.omniverselabs.aura_launcher.ui.components.AuraGridMetrics.HORIZONTAL_PADDING,
                top = com.omniverselabs.aura_launcher.ui.components.AuraGridMetrics.TOP_BAR_OFFSET,
                bottom = com.omniverselabs.aura_launcher.ui.components.AuraGridMetrics.BOTTOM_PADDING
            )
    ) {
        val clockFontFamily = remember(config.clockFont, config.customClockFontPath) {
            AuraFontRegistry.resolve(config.clockFont, config.customClockFontPath)
        }
        if (isAndroidAutoActive) {
            LaunchedEffect(Unit) {
                onUpdateObstacles(emptyList())
            }
            DrivingModeWorkspace(
                nowMillis = nowMillis,
                clockFontFamily = clockFontFamily,
                uiFontFamily = MaterialTheme.typography.bodyMedium.fontFamily ?: FontFamily.SansSerif,
                mediaState = mediaState,
                appsByPackage = appsByPackage,
                hasSavedParking = config.parkingSpot != null,
                useMinimalOPack = config.useMinimalOPack && config.selectedIconPackPackage == null,
                showIconLabels = config.showHomeIconLabels,
                isManualMode = isManualDrivingMode,
                isVisible = isVisible,
                onExitDrivingMode = onToggleManualDrivingMode,
                onOpenMediaApp = onOpenMediaApp,
                onPreviousMedia = onPreviousMedia,
                onToggleMediaPlayPause = onToggleMediaPlayPause,
                onNextMedia = onNextMedia,
                onLaunchMaps = { onLaunchApp("com.google.android.apps.maps", null, null) },
                onParkingTap = onParkingTap,
                onLaunchWhatsApp = { onLaunchApp("com.whatsapp", null, null) },
                onLaunchGemini = onLaunchGemini,
                onOpenDrawer = onOpenDrawer,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
        } else {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth().weight(1f)) {
                val cellWDp = (maxWidth - 8.dp * 4) / 5f
                val gridHeight = 374.dp
                val cellHDp = (gridHeight - 12.dp * 4) / 5f
                val iconDiameter = minOf(cellWDp, cellHDp)
                val edgeInset = ((cellWDp - iconDiameter) / 2f).coerceAtLeast(0.dp)
                var isQuickMenuOpen by remember { mutableStateOf(false) }
                var isQuickNoteOpen by remember { mutableStateOf(false) }
                var isWeatherExpanded by remember { mutableStateOf(false) }
                var dismissedEventKeys by remember { mutableStateOf<Set<String>>(emptySet()) }

                val wallpaperPrimary = MaterialTheme.colorScheme.primary
                val livingAccentColor = remember(nowMillis, contextState.activeMode, config.clockMinuteColor, wallpaperPrimary) {
                    val h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                    if (config.clockMinuteColor == ClockMinuteColorOption.WALLPAPER_AUTO) {
                        wallpaperPrimary
                    } else config.clockMinuteColor.color ?: when {
                        contextState.activeMode == ContextualMode.NIGHT_CALM -> Color(0xFF9FB4E8)
                        h in 6..10 -> Color(0xFFF7C86A)
                        h in 11..16 -> Color(0xFF96BFFA)
                        h in 17..20 -> Color(0xFFF79489)
                        else -> Color(0xFFB799F7)
                    }
                }

                Column(modifier = Modifier.fillMaxSize()) {
                    var showClearParkingDialog by remember { mutableStateOf(false) }
                    val context = LocalContext.current
                    val dateText = remember(nowMillis) {
                        SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date(nowMillis))
                    }
                    var alarmTick by remember { mutableIntStateOf(0) }
                    androidx.compose.runtime.DisposableEffect(context) {
                        val receiver = object : android.content.BroadcastReceiver() {
                            override fun onReceive(c: android.content.Context?, i: Intent?) {
                                alarmTick++
                            }
                        }
                        val filter = android.content.IntentFilter(AlarmManager.ACTION_NEXT_ALARM_CLOCK_CHANGED)
                        runCatching {
                            androidx.core.content.ContextCompat.registerReceiver(
                                context,
                                receiver,
                                filter,
                                androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED
                            )
                        }
                        onDispose {
                            runCatching { context.unregisterReceiver(receiver) }
                        }
                    }
                    val nextAlarmLabel = remember(nowMillis, isVisible, alarmTick) {
                        val am = context.getSystemService(android.content.Context.ALARM_SERVICE) as? AlarmManager
                        val alarm = runCatching { am?.nextAlarmClock }.getOrNull()
                        val trigger = alarm?.triggerTime ?: 0L
                        val diffMs = trigger - nowMillis
                        if (trigger > nowMillis && diffMs <= 7L * 24 * 60 * 60 * 1000L) {
                            val pattern = if (diffMs <= 24L * 60 * 60 * 1000L) "HH:mm" else "EEE HH:mm"
                            SimpleDateFormat(pattern, Locale.getDefault()).format(Date(trigger))
                        } else null
                    }
                    val activeEvent = remember(upcomingEvents, nextEvent, nowMillis, dismissedEventKeys) {
                        val source = if (upcomingEvents.isNotEmpty()) upcomingEvents else listOfNotNull(nextEvent)
                        source.firstOrNull { ev ->
                            !ev.allDay &&
                                !ev.isTomorrow() &&
                                ev.startMillis > nowMillis &&
                                "${ev.eventId}:${ev.startMillis}" !in dismissedEventKeys
                        }
                    }
                    val openInternetPanel: () -> Unit = {
                        val panelIntent = Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        val ok = runCatching { context.startActivity(panelIntent) }.isSuccess
                        if (!ok) {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_WIFI_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        }
                    }
                    val openWifiSettings: () -> Unit = {
                        runCatching {
                            context.startActivity(
                                Intent(Settings.ACTION_WIFI_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    }
                    val openWeather: () -> Unit = {
                        val weatherIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=weather"))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        runCatching { context.startActivity(weatherIntent) }
                    }
                    val openAlarms: () -> Unit = {
                        val alarmIntent = Intent(AlarmClock.ACTION_SHOW_ALARMS)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        runCatching { context.startActivity(alarmIntent) }
                    }
                    val openEventLocation: (String) -> Unit = { location ->
                        val mapsIntent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + Uri.encode(location)))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        runCatching { context.startActivity(mapsIntent) }
                    }
                    val openCalculator: () -> Unit = {
                        val calcIntent = Intent(Intent.ACTION_MAIN).apply {
                            addCategory(Intent.CATEGORY_APP_CALCULATOR)
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        runCatching { context.startActivity(calcIntent) }
                    }

                    val cornerRadius = com.omniverselabs.aura_launcher.ui.theme.LocalAuraCornerRadius.current
                    val hasBottomRow = activeEvent != null || config.parkingSpot != null
                    val topCardShape = if (hasBottomRow && config.showHeroHeaderCard) {
                        RoundedCornerShape(topStart = cornerRadius, topEnd = cornerRadius, bottomStart = 4.dp, bottomEnd = 4.dp)
                    } else {
                        RoundedCornerShape(cornerRadius)
                    }
                    val bottomCardShape = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = cornerRadius, bottomEnd = cornerRadius)
                    val gridMetrics = com.omniverselabs.aura_launcher.ui.components.LocalAuraGridMetrics.current
                    val heroClockBlock: @Composable () -> Unit = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .zIndex(if (isWeatherExpanded) 40f else 1f)
                            .then(
                                if (isQuickMenuOpen) {
                                    Modifier.pointerInput(Unit) {
                                        detectTapGestures { isQuickMenuOpen = false }
                                    }
                                } else Modifier
                            ),
                        verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.Top)
                    ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (config.showHeroHeaderCard) {
                                    Modifier
                                        .padding(horizontal = edgeInset)
                                        .clip(topCardShape)
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f))
                                        .padding(horizontal = AuraSpacing.md, vertical = AuraSpacing.md)
                                } else Modifier
                            )
                    ) {
                        var leftColHeightPx by remember { mutableIntStateOf(0) }
                        val railDensity = LocalDensity.current
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(if (config.showHeroHeaderCard) Modifier else Modifier.padding(horizontal = edgeInset))
                        ) {
                            // Left column: Date -> Clock -> Next Event with uniform 16dp rhythm
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 16.dp)
                                    .onGloballyPositioned { coords ->
                                        if (coords.size.height > 0 && coords.size.height != leftColHeightPx) {
                                            leftColHeightPx = coords.size.height
                                        }
                                    },
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                if (config.clockLayoutPreset == ClockLayoutPreset.MINIMAL_DATE_FIRST) {
                                    // Prominent date row first, compact clock below
                                    Row(
                                        modifier = Modifier.height(24.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        val headerFg = if (config.showHeroHeaderCard) MaterialTheme.colorScheme.onSurface else Color.White
                                        val dateAccent = MaterialTheme.colorScheme.primary
                                        val styledDate = androidx.compose.ui.text.buildAnnotatedString {
                                            dateText.forEach { ch ->
                                                if (ch.isDigit()) {
                                                    pushStyle(androidx.compose.ui.text.SpanStyle(color = dateAccent, fontWeight = FontWeight.Bold))
                                                    append(ch)
                                                    pop()
                                                } else {
                                                    append(ch)
                                                }
                                            }
                                        }
                                        Text(
                                            text = styledDate,
                                            color = headerFg.copy(
                                                alpha = if (contextState.activeMode == ContextualMode.NIGHT_CALM) 0.72f else 0.96f
                                            ),
                                            style = androidx.compose.ui.text.TextStyle(
                                                fontSize = 19.sp,
                                                fontWeight = FontWeight.Bold,
                                                platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            modifier = Modifier.auraInteractive(
                                                pressedScale = 0.98f,
                                                onClick = { isTimerExpanded = !isTimerExpanded }
                                            )
                                        )
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier.height(24.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        val headerFg = if (config.showHeroHeaderCard) MaterialTheme.colorScheme.onSurface else Color.White
                                        val dateAccent = MaterialTheme.colorScheme.primary
                                        val styledDate = androidx.compose.ui.text.buildAnnotatedString {
                                            dateText.forEach { ch ->
                                                if (ch.isDigit()) {
                                                    pushStyle(androidx.compose.ui.text.SpanStyle(color = dateAccent, fontWeight = FontWeight.Bold))
                                                    append(ch)
                                                    pop()
                                                } else {
                                                    append(ch)
                                                }
                                            }
                                        }
                                        Text(
                                            text = styledDate,
                                            color = headerFg.copy(
                                                alpha = if (contextState.activeMode == ContextualMode.NIGHT_CALM) 0.72f else 0.92f
                                            ),
                                            style = androidx.compose.ui.text.TextStyle(
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            modifier = Modifier.auraInteractive(
                                                pressedScale = 0.98f,
                                                onClick = { isTimerExpanded = !isTimerExpanded }
                                            )
                                        )
                                    }
                                }
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = if (config.clockLayoutPreset == ClockLayoutPreset.STACKED_VERTICAL) {
                                        Alignment.CenterHorizontally
                                    } else {
                                        Alignment.Start
                                    },
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    val hourFontFamily = remember(config.clockFont, config.customClockFontPath, config.clockHourWeight) {
                                        AuraFontRegistry.resolveForWeight(config.clockFont, config.customClockFontPath, config.clockHourWeight.weight)
                                    }
                                    val minuteFontFamily = remember(config.clockFont, config.customClockFontPath, config.clockMinuteWeight) {
                                        AuraFontRegistry.resolveForWeight(config.clockFont, config.customClockFontPath, config.clockMinuteWeight.weight)
                                    }
                                    ClockCell(
                                        nowMillis = nowMillis,
                                        use24Hour = config.use24HourClock,
                                        showColon = config.showClockColon,
                                        clockSizeScale = if (config.clockLayoutPreset == ClockLayoutPreset.MINIMAL_DATE_FIRST) {
                                            (config.clockSizeScale * 0.78f).coerceAtLeast(0.55f)
                                        } else {
                                            config.clockSizeScale
                                        },
                                        topClockStyle = config.topClockStyle,
                                        clockFontFamily = hourFontFamily,
                                        minuteFontFamily = minuteFontFamily,
                                        hourWeight = config.clockHourWeight.weight,
                                        minuteWeight = config.clockMinuteWeight.weight,
                                        minuteColorOption = config.clockMinuteColor,
                                        nightCalm = contextState.activeMode == ContextualMode.NIGHT_CALM,
                                        showDate = false,
                                        hasContainer = config.showHeroHeaderCard,
                                        onClockTap = openAlarms,
                                        onClockLongPress = { isTimerExpanded = !isTimerExpanded },
                                        stackedVertical = config.clockLayoutPreset == ClockLayoutPreset.STACKED_VERTICAL,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    if (nextAlarmLabel != null) {
                                        val alarmFg = if (config.showHeroHeaderCard) MaterialTheme.colorScheme.onSurfaceVariant else Color.White.copy(alpha = 0.78f)
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier.auraInteractive(onClick = openAlarms)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Alarm,
                                                contentDescription = "Next alarm",
                                                tint = alarmFg,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = nextAlarmLabel,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = alarmFg,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                                if (!config.showHeroHeaderCard && activeEvent != null) {
                                    NextEventCell(
                                        nextEvent = activeEvent,
                                        nowMillis = nowMillis,
                                        isVisible = isVisible,
                                        onOpenAgenda = onOpenAgenda,
                                        onOpenLocation = openEventLocation,
                                        onDismissEvent = { ev ->
                                            dismissedEventKeys = dismissedEventKeys + "${ev.eventId}:${ev.startMillis}"
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }

                            // Right rail: fixed 56dp width — Weather centered to Clock
                            Column(
                                modifier = Modifier
                                    .width(56.dp)
                                    .then(
                                        if (leftColHeightPx > 0) {
                                            Modifier.height(with(railDensity) { leftColHeightPx.toDp() })
                                        } else Modifier
                                    ),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom
                            ) {
                                WeatherCell(
                                    weather = weather,
                                    useCelsius = config.useCelsius,
                                    isActive = isVisible && !toggles.isBatterySaver && config.idleAnimationsEnabled,
                                    onClick = { isWeatherExpanded = !isWeatherExpanded },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        // Top-right status cluster: Connected devices + Wi-Fi
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .then(if (config.showHeroHeaderCard) Modifier else Modifier.padding(end = edgeInset))
                                .height(24.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(AuraSpacing.xxs)
                        ) {
                            toggles.connectedDevices.forEach { dev ->
                                val devIcon = when (dev.kind) {
                                    com.omniverselabs.aura_launcher.data.ConnectedDeviceKind.HEADPHONES -> Icons.Rounded.Headphones
                                    com.omniverselabs.aura_launcher.data.ConnectedDeviceKind.WATCH -> Icons.Rounded.Watch
                                    com.omniverselabs.aura_launcher.data.ConnectedDeviceKind.SPEAKER -> Icons.Rounded.Speaker
                                }
                                Row(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.secondaryContainer)
                                        .auraInteractive(
                                            pressedScale = 0.92f,
                                            onClick = {
                                                val outIntent = Intent("com.android.settings.panel.action.MEDIA_OUTPUT")
                                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                val ok = runCatching { context.startActivity(outIntent) }.isSuccess
                                                if (!ok) {
                                                    runCatching {
                                                        context.startActivity(
                                                            Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                        )
                                                    }
                                                }
                                            }
                                        )
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = devIcon,
                                        contentDescription = dev.name,
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    dev.batteryPercent?.let { pct ->
                                        Text(
                                            text = "$pct%",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .width(56.dp)
                                    .height(24.dp)
                                    .auraInteractive(
                                        pressedScale = 0.94f,
                                        onClick = openInternetPanel,
                                        onLongClick = openWifiSettings
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                CombinedSignalIcon(signal = connectivityState)
                            }
                        }

                        // Screen-centered notification icons aligned with the Date / Wi-Fi line
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .height(24.dp)
                                .padding(horizontal = 4.dp)
                                .then(
                                    if (notificationIcons.isNotEmpty()) {
                                        Modifier.auraInteractive(pressedScale = 0.96f, onClick = onOpenNotifications)
                                    } else Modifier
                                ),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val shown = notificationIcons.take(4)
                            val overflow = (notificationIcons.size - 4).coerceAtLeast(0)
                            shown.forEach { item ->
                                if (item.smallIconBitmap != null) {
                                    Image(
                                        bitmap = item.smallIconBitmap,
                                        contentDescription = item.packageName,
                                        contentScale = ContentScale.Fit,
                                        colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(
                                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f)
                                        ),
                                        modifier = Modifier
                                            .height(16.dp)
                                            .widthIn(min = 12.dp, max = 24.dp)
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f))
                                    )
                                }
                            }
                            if (overflow > 0) {
                                val overflowColor = if (config.showHeroHeaderCard) {
                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                                } else {
                                    Color.White.copy(alpha = 0.85f)
                                }
                                Text(
                                    text = "+$overflow",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = overflowColor
                                )
                            }
                        }
                    }
                    // Full-width inline Quick Timer section (opens on clock long-press, auto-hides when running)
                    androidx.compose.animation.AnimatedVisibility(
                        visible = isTimerExpanded && focusTimerSeconds == 0,
                        enter = androidx.compose.animation.expandVertically(
                            expandFrom = Alignment.Top,
                            animationSpec = AuraMotion.expressiveSpec()
                        ) + androidx.compose.animation.slideInVertically(
                            animationSpec = AuraMotion.expressiveSpec()
                        ) { -it / 2 } + androidx.compose.animation.fadeIn(),
                        exit = androidx.compose.animation.shrinkVertically(
                            shrinkTowards = Alignment.Top,
                            animationSpec = AuraMotion.expressiveSpec()
                        ) + androidx.compose.animation.slideOutVertically(
                            animationSpec = AuraMotion.expressiveSpec()
                        ) { -it / 2 } + androidx.compose.animation.fadeOut()
                    ) {
                        val hasBelow = (weather != null && isWeatherExpanded) ||
                            (config.showHeroHeaderCard && (activeEvent != null || config.parkingSpot != null))
                        val timerShape = RoundedCornerShape(
                            topStart = 4.dp,
                            topEnd = 4.dp,
                            bottomStart = if (hasBelow) 4.dp else cornerRadius,
                            bottomEnd = if (hasBelow) 4.dp else cornerRadius
                        )
                        val timerPresets = listOf(
                            300 to "5m",
                            600 to "10m",
                            900 to "15m",
                            1200 to "20m",
                            1800 to "30m",
                            3600 to "1h",
                            7200 to "2h"
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = edgeInset)
                                .clip(timerShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f))
                                .padding(horizontal = AuraSpacing.sm, vertical = AuraSpacing.xs),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(AuraSpacing.xxs)
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(AuraSpacing.xxs),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                timerPresets.forEach { (secs, label) ->
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.secondaryContainer)
                                            .auraInteractive(pressedScale = 0.92f) {
                                                AuraMotion.performDetent(context, DetentType.CLICK)
                                                onStartFocusTimer(secs)
                                                isTimerExpanded = false
                                            }
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .auraInteractive(pressedScale = 0.90f) {
                                        isTimerExpanded = false
                                        val timerIntent = Intent(AlarmClock.ACTION_SHOW_TIMERS)
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        val ok = runCatching { context.startActivity(timerIntent) }.isSuccess
                                        if (!ok) openAlarms()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreHoriz,
                                    contentDescription = "Open Clock timers",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                    // Full-width inline 3-day forecast card between Clock and Next Event
                    androidx.compose.animation.AnimatedVisibility(
                        visible = weather != null && isWeatherExpanded,
                        enter = androidx.compose.animation.expandVertically(
                            expandFrom = Alignment.Top,
                            animationSpec = AuraMotion.expressiveSpec()
                        ) + androidx.compose.animation.slideInVertically(
                            animationSpec = AuraMotion.expressiveSpec()
                        ) { -it / 2 } + androidx.compose.animation.fadeIn(),
                        exit = androidx.compose.animation.shrinkVertically(
                            shrinkTowards = Alignment.Top,
                            animationSpec = AuraMotion.expressiveSpec()
                        ) + androidx.compose.animation.slideOutVertically(
                            animationSpec = AuraMotion.expressiveSpec()
                        ) { -it / 2 } + androidx.compose.animation.fadeOut()
                    ) {
                        weather?.let { w ->
                            val hasNextRow = config.showHeroHeaderCard && (activeEvent != null || config.parkingSpot != null)
                            val forecastShape = RoundedCornerShape(
                                topStart = 4.dp,
                                topEnd = 4.dp,
                                bottomStart = if (hasNextRow) 4.dp else cornerRadius,
                                bottomEnd = if (hasNextRow) 4.dp else cornerRadius
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = edgeInset)
                                    .clip(forecastShape)
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f))
                                    .auraInteractive(
                                        pressedScale = 0.99f,
                                        onClick = { isWeatherExpanded = false }
                                    )
                                    .padding(horizontal = AuraSpacing.md, vertical = AuraSpacing.xs),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(AuraSpacing.sm)
                            ) {
                                if (w.forecast.isEmpty()) {
                                    Text(
                                        text = "Updating forecast...",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f)
                                    )
                                } else {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        horizontalArrangement = Arrangement.SpaceEvenly,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        w.forecast.take(4).forEach { day ->
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Text(
                                                        text = day.dayLabel,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1
                                                    )
                                                    Icon(
                                                        imageVector = weatherIconFor(day.weatherCode, true),
                                                        contentDescription = day.dayLabel,
                                                        tint = weatherTintFor(day.weatherCode, true, MaterialTheme.colorScheme.onSurfaceVariant),
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                                Text(
                                                    text = "${day.formattedMin(config.useCelsius)} / ${day.formattedMax(config.useCelsius)}",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .auraInteractive(pressedScale = 0.90f) {
                                            isWeatherExpanded = false
                                            openWeather()
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MoreHoriz,
                                        contentDescription = "Open full forecast",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                    // Flowing separated bottom card sharing Next Event + Parked spot (slides out from / into Clock card)
                    androidx.compose.animation.AnimatedVisibility(
                        visible = config.showHeroHeaderCard && (activeEvent != null || config.parkingSpot != null),
                        enter = androidx.compose.animation.expandVertically(
                            expandFrom = Alignment.Top,
                            animationSpec = AuraMotion.expressiveSpec()
                        ) + androidx.compose.animation.slideInVertically(
                            animationSpec = AuraMotion.expressiveSpec()
                        ) { -it / 2 } + androidx.compose.animation.fadeIn(),
                        exit = androidx.compose.animation.shrinkVertically(
                            shrinkTowards = Alignment.Top,
                            animationSpec = AuraMotion.expressiveSpec()
                        ) + androidx.compose.animation.slideOutVertically(
                            animationSpec = AuraMotion.expressiveSpec()
                        ) { -it / 2 } + androidx.compose.animation.fadeOut()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = edgeInset)
                                .clip(bottomCardShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f))
                                .padding(horizontal = AuraSpacing.md, vertical = AuraSpacing.xs),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(AuraSpacing.sm)
                        ) {
                            if (activeEvent != null) {
                                NextEventCell(
                                    nextEvent = activeEvent,
                                    nowMillis = nowMillis,
                                    isVisible = isVisible,
                                    onOpenAgenda = onOpenAgenda,
                                    onOpenLocation = openEventLocation,
                                    onDismissEvent = { ev ->
                                        dismissedEventKeys = dismissedEventKeys + "${ev.eventId}:${ev.startMillis}"
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            } else {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .auraInteractive(pressedScale = 0.98f, onClick = onOpenAgenda),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(AuraSpacing.xs)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CalendarMonth,
                                        contentDescription = "Clear day",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.56f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Clear day",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.62f)
                                    )
                                }
                            }
                            if (config.parkingSpot != null) {
                                ParkedIndicatorWidget(
                                    savedAtMillis = config.parkingSpot.savedAtMillis,
                                    nowMillis = nowMillis,
                                    onOpenMaps = onParkingTap,
                                    onRequestClear = { showClearParkingDialog = true },
                                    useThemeColor = true
                                )
                            }
                        }
                    }
                    }
                    if (showClearParkingDialog) {
                        AlertDialog(
                            onDismissRequest = { showClearParkingDialog = false },
                            containerColor = Color(0xFF1A1D26),
                            titleContentColor = Color.White,
                            textContentColor = Color(0xFFD0D5E2),
                            title = { Text("Clear parked spot?") },
                            text = { Text("Remove your saved parking location from the home screen.") },
                            confirmButton = {
                                TextButton(
                                    onClick = {
                                        showClearParkingDialog = false
                                        onClearParking()
                                    }
                                ) {
                                    Text("Clear", color = Color(0xFF8CC8FF))
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showClearParkingDialog = false }) {
                                    Text("Cancel", color = Color(0xFF9EA6B8))
                                }
                            }
                        )
                    }

                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(gridMetrics.spanHeight(com.omniverselabs.aura_launcher.ui.components.HOME_GRID_ROWS))
                    ) {
                    FullPageFiveColumnGrid(
                        order = if ("widget:clock" in config.gridItemOrder) config.gridItemOrder else listOf("widget:clock") + config.gridItemOrder,
                        positions = config.homeGridPositions,
                        clockContent = heroClockBlock,
                        nowMillis = nowMillis,
                        use24Hour = config.use24HourClock,
                        nightCalm = contextState.activeMode == ContextualMode.NIGHT_CALM,
                        livingAccent = livingAccentColor,
                        weather = weather,
                        useCelsius = config.useCelsius,
                        nextEvent = activeEvent,
                        pinnedApps = config.pinnedApps,
                        appsByPackage = appsByPackage,
                        useMinimalOPack = config.useMinimalOPack && config.selectedIconPackPackage == null,
                        mediaState = mediaState,
                        isAudioFocus = contextState.activeMode == ContextualMode.AUDIO_FOCUS,
                        isVisible = isVisible,
                        duolingoWidgetView = duolingoWidgetView,
                        toggles = toggles,
                        hasSavedParking = config.parkingSpot != null,
                        isQuickMenuOpen = isQuickMenuOpen,
                        onSetQuickMenuOpen = { isQuickMenuOpen = it },
                        onOpenCalculator = openCalculator,
                        onOpenQuickNote = { isQuickNoteOpen = true },
                        onClockTap = { isTimerExpanded = !isTimerExpanded },
                        onOpenAgenda = onOpenAgenda,
                        onOpenMediaApp = onOpenMediaApp,
                        onPreviousMedia = onPreviousMedia,
                        onToggleMediaPlayPause = onToggleMediaPlayPause,
                        onNextMedia = onNextMedia,
                        onPickDuolingoWidget = onPickDuolingoWidget,
                        onLaunchApp = onLaunchApp,
                        onIconSwipeUp = onIconSwipeUp,
                        onLaunchGoogle = onLaunchGoogle,
                        onLaunchGemini = onLaunchGemini,
                        onLaunchQrPay = onLaunchQrPay,
                        onParkingTap = onParkingTap,
                        onSelectSoundMode = onSelectSoundMode,
                        onToggleFlashlight = onToggleFlashlight,
                        onToggleRotation = onToggleRotation,
                        onBatteryTap = onBatteryTap,
                        onSwapItems = onSwapGridItems,
                        onUpdateObstacles = onUpdateObstacles,
                        onAppInfo = onAppInfo,
                        onUninstallApp = onUninstallApp,
                        onRemoveGridItem = onRemoveGridItem,
                        onToggleManualDrivingMode = onToggleManualDrivingMode,
                        isManualDrivingMode = isManualDrivingMode,
                        lockHomeLayout = config.lockHomeLayout,
                        showHomeIconLabels = config.showHomeIconLabels,
                        showAppCards = config.showAppCards,
                        onGridBoundsChanged = onGridBoundsChanged,
                        externalDragPos = externalDragPos,
                    modifier = Modifier.fillMaxSize()
                )
                    // Floating contextual strip (zero layout shift on the 9x5 grid)
                    Column(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(top = gridMetrics.spanHeight(3) + gridMetrics.rowGap)
                            .fillMaxWidth()
                            .zIndex(20f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AnimatedVisibility(
                            visible = toggles.isFlashlightOn && toggles.torchMaxStrength > 1,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically()
                        ) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = Color(0xE61F232E),
                                border = BorderStroke(1.dp, Color(0xFFF7C86A).copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = edgeInset)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = flashlightIcon(),
                                        contentDescription = "Flashlight brightness",
                                        tint = Color(0xFFF7C86A),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Slider(
                                        value = toggles.torchStrengthLevel.toFloat(),
                                        onValueChange = { onSetTorchStrength(it.roundToInt()) },
                                        valueRange = 1f..toggles.torchMaxStrength.coerceAtLeast(2).toFloat(),
                                        steps = (toggles.torchMaxStrength - 2).coerceAtLeast(0),
                                        colors = SliderDefaults.colors(
                                            thumbColor = Color(0xFFF7C86A),
                                            activeTrackColor = Color(0xFFF7C86A)
                                        ),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                    }
                    }
            }
        if (config.moodRibbonEnabled && focusTimerSeconds > 0) {
            val ribbonColor by animateColorAsState(
                targetValue = MaterialTheme.colorScheme.primary,
                animationSpec = AuraMotion.expressiveSpec(),
                label = "mood_ribbon_color"
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(ribbonColor.copy(alpha = if (toggles.isBatterySaver) 0.55f else 0.85f))
            )
        }
        if (isQuickNoteOpen) {
                var noteDraft by remember(config.quickNoteText) { mutableStateOf(config.quickNoteText) }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(45f)
                        .background(Color.Black.copy(alpha = 0.45f))
                        .pointerInput(Unit) {
                            detectTapGestures {
                                onUpdateQuickNote(noteDraft)
                                isQuickNoteOpen = false
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(com.omniverselabs.aura_launcher.ui.theme.LocalAuraCornerRadius.current),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                        shadowElevation = 16.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp)
                            .pointerInput(Unit) { detectTapGestures { } }
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Quick Note",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                                TextButton(onClick = {
                                    noteDraft = ""
                                    onUpdateQuickNote("")
                                }) {
                                    Text("Clear", color = Color(0xFF9EA6B8))
                                }
                            }
                            OutlinedTextField(
                                value = noteDraft,
                                onValueChange = {
                                    noteDraft = it
                                    onUpdateQuickNote(it)
                                },
                                placeholder = { Text("Jot something down...", color = Color.White.copy(alpha = 0.4f)) },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedBorderColor = livingAccentColor,
                                    unfocusedBorderColor = Color.White.copy(alpha = 0.16f)
                                ),
                                minLines = 3,
                                maxLines = 6,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                TextButton(onClick = {
                                    onUpdateQuickNote(noteDraft)
                                    isQuickNoteOpen = false
                                }) {
                                    Text("Done", color = livingAccentColor)
                                }
                            }
                        }
                    }
                }
            }
        }
        }
    }

    // Unified 4-slot Top Contextual Chip Bar (above Clock, 52dp top zone)
    val renderPoolChip: @Composable (String, Boolean) -> Unit = { chipId, fromRight ->
        val enterAnim = slideInHorizontally(AuraMotion.expressiveSpec()) { if (fromRight) it else -it } +
            scaleIn(initialScale = 0.6f, animationSpec = AuraMotion.expressiveSpec()) +
            expandHorizontally(
                expandFrom = if (fromRight) Alignment.End else Alignment.Start,
                animationSpec = AuraMotion.expressiveSpec()
            )
        val exitAnim = slideOutHorizontally(AuraMotion.snappySpec()) { if (fromRight) it else -it } +
            scaleOut(targetScale = 0.5f, animationSpec = AuraMotion.snappySpec()) +
            shrinkHorizontally(
                shrinkTowards = if (fromRight) Alignment.End else Alignment.Start,
                animationSpec = AuraMotion.snappySpec()
            )
        when (chipId) {
            "timer" -> AnimatedVisibility(
                visible = focusTimerSeconds > 0,
                enter = enterAnim,
                exit = exitAnim
            ) {
                val hrs = focusTimerSeconds / 3600
                val mins = (focusTimerSeconds % 3600) / 60
                val secs = focusTimerSeconds % 60
                val formatted = if (hrs > 0) {
                    String.format(Locale.US, "%d:%02d:%02d", hrs, mins, secs)
                } else {
                    String.format(Locale.US, "%02d:%02d", mins, secs)
                }
                val bgColor = if (focusTimerRunning) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f)
                }
                val fgColor = if (focusTimerRunning) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
                Row(
                    modifier = Modifier
                        .height(26.dp)
                        .clip(CircleShape)
                        .background(bgColor)
                        .auraInteractive(
                            pressedScale = 0.92f,
                            onClick = {
                                AuraMotion.performDetent(context, DetentType.CLICK)
                                onToggleFocusTimer()
                            },
                            onLongClick = {
                                AuraMotion.performDetent(context, DetentType.HEAVY_CLICK)
                                onResetFocusTimer()
                            }
                        )
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (focusTimerRunning) Icons.Rounded.Timer else Icons.Rounded.Pause,
                        contentDescription = if (focusTimerRunning) "Pause timer" else "Resume timer",
                        tint = fgColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = formatted,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = fgColor,
                        maxLines = 1
                    )
                }
            }
            "water" -> AnimatedVisibility(
                visible = shouldRemindWater || isCelebratingWater,
                enter = enterAnim,
                exit = exitAnim
            ) {
                val waterBg by animateColorAsState(
                    targetValue = if (isCelebratingWater) Color(0xFF0288D1) else Color(0xFFE1F5FE),
                    animationSpec = AuraMotion.snappySpec(),
                    label = "water_chip_bg_top"
                )
                val waterFg by animateColorAsState(
                    targetValue = if (isCelebratingWater) Color.White else Color(0xFF0277BD),
                    animationSpec = AuraMotion.snappySpec(),
                    label = "water_chip_fg_top"
                )
                Box(contentAlignment = Alignment.Center) {
                    if (isCelebratingWater && burstProgress > 0f && burstProgress < 1f) {
                        Canvas(modifier = Modifier.size(84.dp)) {
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            // Expanding aqua ripple ring
                            drawCircle(
                                color = Color(0xFF4FC3F7).copy(alpha = (1f - burstProgress) * 0.55f),
                                radius = 14.dp.toPx() + burstProgress * 26.dp.toPx(),
                                center = Offset(cx, cy),
                                style = Stroke(width = (1f - burstProgress) * 3.dp.toPx() + 0.5.dp.toPx())
                            )
                            // Outer & inner staggered droplet burst
                            val colors = listOf(Color(0xFF4FC3F7), Color(0xFF80CBC4), Color(0xFF81D4FA), Color(0xFF29B6F6))
                            for (i in 0 until 8) {
                                val angle = (i * 45.0) * (Math.PI / 180.0)
                                val r = 14.dp.toPx() + burstProgress * 28.dp.toPx()
                                val dotR = (1f - burstProgress) * 4.2.dp.toPx()
                                drawCircle(
                                    color = colors[i % colors.size].copy(alpha = (1f - burstProgress * 0.92f).coerceIn(0f, 1f)),
                                    radius = dotR,
                                    center = Offset(
                                        cx + (kotlin.math.cos(angle) * r).toFloat(),
                                        cy + (kotlin.math.sin(angle) * r).toFloat()
                                    )
                                )
                            }
                            val innerT = (burstProgress * 0.72f).coerceIn(0f, 1f)
                            for (i in 0 until 6) {
                                val angle = (i * 60.0 + 30.0) * (Math.PI / 180.0)
                                val r = 10.dp.toPx() + innerT * 20.dp.toPx()
                                val dotR = (1f - burstProgress) * 2.6.dp.toPx()
                                drawCircle(
                                    color = Color.White.copy(alpha = (1f - burstProgress) * 0.85f),
                                    radius = dotR,
                                    center = Offset(
                                        cx + (kotlin.math.cos(angle) * r).toFloat(),
                                        cy + (kotlin.math.sin(angle) * r).toFloat()
                                    )
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier
                            .graphicsLayer {
                                scaleX = celebrationScale
                                scaleY = celebrationScale
                                rotationZ = celebrationRotation
                            }
                            .height(26.dp)
                            .clip(CircleShape)
                            .background(waterBg)
                            .auraInteractive(
                                pressedScale = 0.90f,
                                onClick = {
                                    if (!isCelebratingWater) {
                                        AuraMotion.performDetent(context, DetentType.CLICK)
                                        isCelebratingWater = true
                                        onAddWater(1)
                                    }
                                }
                            )
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        AnimatedContent(
                            targetState = isCelebratingWater,
                            transitionSpec = {
                                (scaleIn(initialScale = 0.5f, animationSpec = AuraMotion.expressiveSpring) + fadeIn(tween(140)))
                                    .togetherWith(scaleOut(targetScale = 0.5f, animationSpec = tween(120)) + fadeOut(tween(120)))
                            },
                            label = "water_chip_content"
                        ) { celebrating ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (celebrating) Icons.Rounded.CheckCircle else Icons.Rounded.WaterDrop,
                                    contentDescription = if (celebrating) "Water logged" else "Log water",
                                    tint = waterFg,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (celebrating) "+1!" else "Drink",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = waterFg,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
            "home" -> AnimatedVisibility(visible = isOnHomeWifi, enter = enterAnim, exit = exitAnim) {
                Row(
                    modifier = Modifier
                        .height(26.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f))
                        .auraInteractive(pressedScale = 0.94f, onClick = openGoogleHomeQuickAccess)
                        .padding(start = 10.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Home,
                        contentDescription = "Google Home",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Home",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Dismiss Home",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .size(14.dp)
                            .clickable { dismissedHomeWifiSsid = connectivityState.wifiSsid }
                    )
                }
            }
            "weather" -> AnimatedVisibility(visible = weatherEventReminder != null, enter = enterAnim, exit = exitAnim) {
                weatherEventReminder?.let { (label, address, reminderKey) ->
                    val isUmbrella = reminderKey.endsWith(":umbrella")
                    Row(
                        modifier = Modifier
                            .height(26.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f))
                            .auraInteractive(pressedScale = 0.94f, onClick = { openEventLocationTop(address) })
                            .padding(start = 10.dp, end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (isUmbrella) Icons.Rounded.Umbrella else Icons.Rounded.WbSunny,
                            contentDescription = label,
                            tint = if (isUmbrella) Color(0xFF64B5F6) else Color(0xFFF6BF26),
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Dismiss reminder",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .size(14.dp)
                                .clickable { dismissedWeatherReminderKey = reminderKey }
                        )
                    }
                }
            }
            "clipboard" -> AnimatedVisibility(visible = clipboardSuggestion != null, enter = enterAnim, exit = exitAnim) {
                clipboardSuggestion?.let { (label, value, kind) ->
                    Row(
                        modifier = Modifier
                            .height(26.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f))
                            .auraInteractive(pressedScale = 0.94f) {
                                val intent = when (kind) {
                                    "url" -> Intent(Intent.ACTION_VIEW, Uri.parse(value))
                                    else -> Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + value.replace(" ", "")))
                                }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                runCatching { context.startActivity(intent) }
                            }
                            .padding(start = 10.dp, end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentPaste,
                            contentDescription = label,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Dismiss clipboard",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .size(14.dp)
                                .clickable { dismissedClipboardText = value }
                        )
                    }
                }
            }
        }
    }
    Row(
        modifier = Modifier
            .align(Alignment.TopCenter)
            .fillMaxWidth()
            .zIndex(50f)
            .padding(start = AuraSpacing.md, end = AuraSpacing.md, top = AuraSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(AuraSpacing.xs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            leftPoolChips.forEach { chipId ->
                key(chipId) { renderPoolChip(chipId, false) }
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(AuraSpacing.xs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            rightPoolChips.forEach { chipId ->
                key(chipId) { renderPoolChip(chipId, true) }
            }
        }
    }
    }
}

@Composable
private fun FullPageFiveColumnGrid(
    order: List<String>,
    positions: Map<String, String> = emptyMap(),
    clockContent: @Composable () -> Unit = {},
    nowMillis: Long,
    use24Hour: Boolean,
    nightCalm: Boolean,
    livingAccent: Color = Color(0xFF96BFFA),
    weather: WeatherState?,
    useCelsius: Boolean,
    nextEvent: CalendarEventItem?,
    pinnedApps: List<String>,
    appsByPackage: Map<String, AppEntry>,
    useMinimalOPack: Boolean,
    mediaState: MediaPlayerState,
    isAudioFocus: Boolean,
    isVisible: Boolean = true,
    duolingoWidgetView: AppWidgetHostView?,
    toggles: SystemTogglesState,
    hasSavedParking: Boolean,
    isQuickMenuOpen: Boolean,
    onSetQuickMenuOpen: (Boolean) -> Unit,
    onOpenCalculator: () -> Unit = {},
    onOpenQuickNote: () -> Unit = {},
    onClockTap: () -> Unit,
    onOpenAgenda: () -> Unit,
    onOpenMediaApp: () -> Unit,
    onPreviousMedia: () -> Unit,
    onToggleMediaPlayPause: () -> Unit,
    onNextMedia: () -> Unit,
    onPickDuolingoWidget: () -> Unit,
    onLaunchApp: (String, Rect?, View?) -> Unit,
    onIconSwipeUp: (String) -> Unit,
    onLaunchGoogle: () -> Unit,
    onLaunchGemini: () -> Unit,
    onLaunchQrPay: () -> Unit,
    onParkingTap: () -> Unit,
    onSelectSoundMode: (SoundRingerMode) -> Unit,
    onToggleFlashlight: () -> Unit,
    onSetTorchStrength: (Int) -> Unit = {},
    onUpdateQuickNote: (String) -> Unit = {},
    onToggleRotation: () -> Unit,
    onBatteryTap: () -> Unit,
    onSwapItems: (String, String) -> Unit,
    onUpdateObstacles: (List<Rect>) -> Unit = {},
    onAppInfo: (String) -> Unit = {},
    onUninstallApp: (String) -> Unit = {},
    onRemoveGridItem: (String) -> Unit = {},
    onToggleManualDrivingMode: () -> Unit = {},
    isManualDrivingMode: Boolean = false,
    lockHomeLayout: Boolean = false,
    showHomeIconLabels: Boolean = false,
    showAppCards: Boolean = true,
    onGridBoundsChanged: (Rect) -> Unit = {},
    externalDragPos: Offset? = null,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val context = LocalContext.current
    val view = LocalView.current

    val currentOrder by rememberUpdatedState(order)
    val currentPositions by rememberUpdatedState(positions)
    val currentOnSwap by rememberUpdatedState(onSwapItems)

    val placements = remember(order, positions) {
        com.omniverselabs.aura_launcher.ui.components.resolveHomeGridPlacements(
            order = order,
            positions = positions,
            totalRows = com.omniverselabs.aura_launcher.ui.components.HOME_GRID_ROWS,
            cols = com.omniverselabs.aura_launcher.ui.components.HOME_GRID_COLS
        )
    }
    var lastGeminiHalfPressed by remember { mutableStateOf("gemini") }
    val totalRows = com.omniverselabs.aura_launcher.ui.components.HOME_GRID_ROWS

    var draggingId by remember { mutableStateOf<String?>(null) }
    var menuTargetItemId by remember { mutableStateOf<String?>(null) }
    var dragStartOrigin by remember { mutableStateOf(Offset.Zero) }
    var totalDragDelta by remember { mutableStateOf(Offset.Zero) }
    var lastLiveSwapMillis by remember { mutableStateOf(0L) }
    val windowBoundsMap = remember { mutableMapOf<String, Rect>() }
    val dragSlopPx = with(density) { 12.dp.toPx() }
    var gridBoundsInRoot by remember { mutableStateOf(Rect.Zero) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                val b = coords.boundsInRoot()
                gridBoundsInRoot = b
                onGridBoundsChanged(b)
            }
    ) {
        val sharedMetrics = com.omniverselabs.aura_launcher.ui.components.LocalAuraGridMetrics.current
        val colGapPx = with(density) { sharedMetrics.colGap.toPx() }
        val rowGapPx = with(density) { sharedMetrics.rowGap.toPx() }
        val totalWidthPx = with(density) { maxWidth.toPx() }
        val cellW = (totalWidthPx - colGapPx * 4f) / 5f
        val bottomShiftRows = 0
        val cellH = with(density) { sharedMetrics.cellHeight.toPx() }
        val cellWDp = with(density) { cellW.toDp() }
        val cellHDp = sharedMetrics.cellHeight
        val iconDiameter = minOf(cellWDp, cellHDp)
        val edgeInset = ((cellWDp - iconDiameter) / 2f).coerceAtLeast(0.dp)

        if (isQuickMenuOpen) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(35f)
                    .pointerInput(Unit) {
                        detectTapGestures { onSetQuickMenuOpen(false) }
                    }
            )
        }

        // Unified tonal card backdrop behind contiguous app icon groups
        if (showAppCards) {
            val appCardColor = MaterialTheme.colorScheme.surfaceContainerHigh
            val cardCornerPx = with(density) { com.omniverselabs.aura_launcher.ui.theme.LocalAuraCornerRadius.current.toPx() }
            val appCells = remember(placements) {
                placements
                    .filter { it.id.startsWith("app:") || it.id.startsWith("pkg:") }
                    .map { it.row to it.col }
                    .toSet()
            }
            if (appCells.isNotEmpty()) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = 0.88f
                            compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen
                        }
                ) {
                    val corner = androidx.compose.ui.geometry.CornerRadius(cardCornerPx, cardCornerPx)
                    appCells.forEach { (r, c) ->
                        val left = c * (cellW + colGapPx)
                        val top = r * (cellH + rowGapPx)
                        drawRoundRect(
                            color = appCardColor,
                            topLeft = Offset(left, top),
                            size = androidx.compose.ui.geometry.Size(cellW, cellH),
                            cornerRadius = corner
                        )
                        if ((r to (c + 1)) in appCells) {
                            drawRect(
                                color = appCardColor,
                                topLeft = Offset(left + cellW * 0.5f, top),
                                size = androidx.compose.ui.geometry.Size(cellW + colGapPx, cellH)
                            )
                        }
                        if (((r + 1) to c) in appCells) {
                            drawRect(
                                color = appCardColor,
                                topLeft = Offset(left, top + cellH * 0.5f),
                                size = androidx.compose.ui.geometry.Size(cellW, cellH + rowGapPx)
                            )
                        }
                    }
                }
            }
        }

        // 5x8 Dot Grid visible while dragging (internal OR from App Drawer)
        if (draggingId != null || externalDragPos != null) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                for (r in 0 until totalRows) {
                    for (c in 0 until 5) {
                        val cx = c * (cellW + colGapPx) + cellW / 2f
                        val cy = r * (cellH + rowGapPx) + cellH / 2f
                        drawCircle(
                            color = Color.White.copy(alpha = 0.28f),
                            radius = 3.dp.toPx(),
                            center = Offset(cx, cy)
                        )
                    }
                }
            }
            if (externalDragPos != null && gridBoundsInRoot.contains(externalDragPos)) {
                val relX = (externalDragPos.x - gridBoundsInRoot.left).coerceAtLeast(0f)
                val relY = (externalDragPos.y - gridBoundsInRoot.top).coerceAtLeast(0f)
                val hoverCol = (relX / (cellW + colGapPx)).toInt().coerceIn(0, 4)
                val hoverRow = (relY / (cellH + rowGapPx)).toInt().coerceIn(0, totalRows - 1)
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                (hoverCol * (cellW + colGapPx)).roundToInt(),
                                (hoverRow * (cellH + rowGapPx)).roundToInt()
                            )
                        }
                        .width(cellWDp)
                        .height(cellHDp)
                        .padding(AuraSpacing.xxs)
                        .clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f))
                        .border(
                            width = 2.dp,
                            color = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(20.dp)
                        )
                )
            }
        }

        placements.forEach { placement ->
            key(placement.id) {
                val id = placement.id
                val targetX = (placement.col * (cellW + colGapPx)).roundToInt()
                val targetY = ((placement.row + bottomShiftRows) * (cellH + rowGapPx)).roundToInt()
                val itemW = placement.colSpan * cellW + (placement.colSpan - 1) * colGapPx
                val itemH = placement.rowSpan * cellH + (placement.rowSpan - 1) * rowGapPx
                val itemWDp = with(density) { itemW.toDp() }
                val itemHDp = with(density) { itemH.toDp() }

                val animatedPos by animateIntOffsetAsState(
                    targetValue = IntOffset(targetX, targetY),
                    animationSpec = AuraMotion.snappySpec(),
                    label = "grid_pos_$id"
                )
                val isDragging = draggingId == id
                val dragScale by animateFloatAsState(
                    targetValue = if (isDragging) 1.07f else 1f,
                    animationSpec = AuraMotion.snappySpring,
                    label = "drag_scale_$id"
                )
                val latestTargetX by rememberUpdatedState(targetX)
                val latestTargetY by rememberUpdatedState(targetY)
                val latestItemW by rememberUpdatedState(itemW)
                val latestItemH by rememberUpdatedState(itemH)

                val posOffset = if (isDragging) {
                    IntOffset(
                        (dragStartOrigin.x + totalDragDelta.x).roundToInt(),
                        (dragStartOrigin.y + totalDragDelta.y).roundToInt()
                    )
                } else {
                    animatedPos
                }

                if (isDragging) {
                    Box(
                        modifier = Modifier
                            .offset { animatedPos }
                            .width(itemWDp)
                            .height(itemHDp)
                            .padding(2.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .border(
                                width = 1.5.dp,
                                color = livingAccent.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(22.dp)
                            )
                            .background(livingAccent.copy(alpha = 0.08f))
                            .zIndex(1f)
                    )
                }

                Box(
                    modifier = Modifier
                        .offset { posOffset }
                        .width(itemWDp)
                        .height(itemHDp)
                        .zIndex(
                            when {
                                isDragging -> 20f
                                id == "pill:quick_radial" && isQuickMenuOpen -> 40f
                                else -> 0f
                            }
                        )
                        .graphicsLayer {
                            scaleX = dragScale
                            scaleY = dragScale
                        }
                        .onGloballyPositioned { coords ->
                            if (id != "widget:media" && id != "widget:duolingo") {
                                windowBoundsMap[id] = coords.boundsInWindow()
                                if (draggingId == null) {
                                    onUpdateObstacles(windowBoundsMap.values.toList())
                                }
                            }
                        }
                        // IMPORTANT: keyed only on `id` so live swaps never cancel active drag!
                        .pointerInput(id, lockHomeLayout) {
                            val deferredLongPress = id.startsWith("app:") ||
                                id.startsWith("pkg:") ||
                                id == "widget:media" ||
                                id == "pill:quick_radial" ||
                                id == "pill:google_gemini"
                            var awaitingMenuOnRelease = false
                            detectDragGesturesAfterLongPress(
                                onDragStart = { startOffset ->
                                    AuraMotion.performDetent(context, DetentType.HEAVY_CLICK)
                                    view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                    dragStartOrigin = Offset(latestTargetX.toFloat(), latestTargetY.toFloat())
                                    totalDragDelta = Offset.Zero
                                    awaitingMenuOnRelease = deferredLongPress
                                    if (id == "pill:google_gemini") {
                                        lastGeminiHalfPressed = if (startOffset.x < latestItemW / 2f) "google" else "gemini"
                                    }
                                    if (!deferredLongPress && !lockHomeLayout) {
                                        draggingId = id
                                    }
                                },
                                onDrag = { change, amount ->
                                    change.consume()
                                    if (lockHomeLayout) return@detectDragGesturesAfterLongPress
                                    totalDragDelta += amount
                                    if (draggingId == null && totalDragDelta.getDistance() > dragSlopPx) {
                                        awaitingMenuOnRelease = false
                                        menuTargetItemId = null
                                        draggingId = id
                                    }
                                    if (draggingId == id) {
                                        val now = System.currentTimeMillis()
                                        if (now - lastLiveSwapMillis > 140L) {
                                            val myCenterX = dragStartOrigin.x + totalDragDelta.x + latestItemW / 2f
                                            val myCenterY = dragStartOrigin.y + totalDragDelta.y + latestItemH / 2f
                                            val currentPlacements = com.omniverselabs.aura_launcher.ui.components.resolveHomeGridPlacements(
                                                order = currentOrder,
                                                positions = currentPositions,
                                                totalRows = com.omniverselabs.aura_launcher.ui.components.HOME_GRID_ROWS,
                                                cols = com.omniverselabs.aura_launcher.ui.components.HOME_GRID_COLS
                                            )
                                            val target = currentPlacements.firstOrNull { other ->
                                                if (other.id == id) return@firstOrNull false
                                                val ox = other.col * (cellW + colGapPx)
                                                val oy = (other.row + bottomShiftRows) * (cellH + rowGapPx)
                                                val owPx = other.colSpan * cellW + (other.colSpan - 1) * colGapPx
                                                val ohPx = other.rowSpan * cellH + (other.rowSpan - 1) * rowGapPx
                                                myCenterX in ox..(ox + owPx) && myCenterY in oy..(oy + ohPx)
                                            }
                                            if (target != null) {
                                                lastLiveSwapMillis = now
                                                AuraMotion.performDetent(context, DetentType.TICK)
                                                currentOnSwap(id, target.id)
                                            }
                                        }
                                    }
                                },
                                onDragEnd = {
                                    val wasDragging = draggingId == id
                                    draggingId = null
                                    totalDragDelta = Offset.Zero
                                    if (!wasDragging && awaitingMenuOnRelease) {
                                        when {
                                            id.startsWith("app:") || id.startsWith("pkg:") -> {
                                                menuTargetItemId = id
                                            }
                                            id == "pill:quick_radial" -> {
                                                onSetQuickMenuOpen(!isQuickMenuOpen)
                                            }
                                            id == "pill:google_gemini" -> {
                                                if (lastGeminiHalfPressed == "google") {
                                                    val lens = Intent(Intent.ACTION_VOICE_COMMAND)
                                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                    runCatching { context.startActivity(lens) }
                                                } else {
                                                    val voice = Intent("android.intent.action.VOICE_ASSIST")
                                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                    val ok = runCatching { context.startActivity(voice) }.isSuccess
                                                    if (!ok) onLaunchGemini()
                                                }
                                            }
                                        }
                                    }
                                    awaitingMenuOnRelease = false
                                },
                                onDragCancel = {
                                    val wasDragging = draggingId == id
                                    if (!wasDragging && awaitingMenuOnRelease) {
                                        when {
                                            id.startsWith("app:") || id.startsWith("pkg:") -> {
                                                menuTargetItemId = id
                                            }
                                            id == "pill:quick_radial" -> {
                                                onSetQuickMenuOpen(!isQuickMenuOpen)
                                            }
                                            id == "pill:google_gemini" -> {
                                                if (lastGeminiHalfPressed == "google") {
                                                    val lens = Intent(Intent.ACTION_VOICE_COMMAND)
                                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                    runCatching { context.startActivity(lens) }
                                                } else {
                                                    val voice = Intent("android.intent.action.VOICE_ASSIST")
                                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                    val ok = runCatching { context.startActivity(voice) }.isSuccess
                                                    if (!ok) onLaunchGemini()
                                                }
                                            }
                                        }
                                    }
                                    awaitingMenuOnRelease = false
                                    draggingId = null
                                    totalDragDelta = Offset.Zero
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        id == "widget:clock" -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                clockContent()
                            }
                        }

                        id == "widget:weather" -> {
                            WeatherCell(
                                weather = weather,
                                useCelsius = useCelsius,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        id == "widget:next_event" -> {
                            NextEventCell(
                                nextEvent = nextEvent,
                                nowMillis = nowMillis,
                                onOpenAgenda = onOpenAgenda,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        id == "widget:media" -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                CompactMediaPlayer(
                                    state = mediaState,
                                    isAudioFocus = isAudioFocus,
                                    isVisible = isVisible,
                                    showHeadphonesChip = false,
                                    onOpenApp = onOpenMediaApp,
                                    onPrevious = onPreviousMedia,
                                    onPlayPause = onToggleMediaPlayPause,
                                    onNext = onNextMedia,
                                    onLongPress = {},
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = edgeInset)
                                        .onGloballyPositioned { coords ->
                                            windowBoundsMap[id] = coords.boundsInWindow()
                                            if (draggingId == null) {
                                                onUpdateObstacles(windowBoundsMap.values.toList())
                                            }
                                        }
                                )
                            }
                        }

                        id == "widget:duolingo" -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                DuolingoTile(
                                    widgetView = duolingoWidgetView,
                                    onPickWidget = onPickDuolingoWidget,
                                    onLongClick = {},
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = edgeInset)
                                        .onGloballyPositioned { coords ->
                                            windowBoundsMap[id] = coords.boundsInWindow()
                                            if (draggingId == null) {
                                                onUpdateObstacles(windowBoundsMap.values.toList())
                                            }
                                        }
                                )
                            }
                        }

                        id.startsWith("app:") || id.startsWith("pkg:") -> {
                            val pkg = if (id.startsWith("pkg:")) {
                                id.removePrefix("pkg:")
                            } else {
                                val idx = id.removePrefix("app:").toIntOrNull() ?: 0
                                pinnedApps.getOrElse(idx) { "" }
                            }
                            val app = appsByPackage[pkg]
                            var swipeDragY by remember { mutableFloatStateOf(0f) }
                            val appColor = app?.fallbackPastel ?: MaterialTheme.colorScheme.primaryContainer
                            val pressInteraction = remember { MutableInteractionSource() }
                            val isIconPressed by pressInteraction.collectIsPressedAsState()
                            val haloAlpha by animateFloatAsState(
                                targetValue = if (isIconPressed) 0.42f else 0f,
                                animationSpec = tween(140),
                                label = "icon_halo"
                            )
                            Box(contentAlignment = Alignment.Center) {
                                if (haloAlpha > 0.01f) {
                                    Box(
                                        modifier = Modifier
                                            .size(iconDiameter * 1.24f)
                                            .clip(CircleShape)
                                            .background(appColor.copy(alpha = haloAlpha))
                                    )
                                }
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    AppCircleIcon(
                                        packageName = pkg,
                                        label = app?.label ?: pkg,
                                        bitmap = app?.iconBitmap,
                                        packBitmap = app?.packIconBitmap,
                                        useMinimalOPack = useMinimalOPack,
                                        fallbackColor = appColor,
                                        size = if (showHomeIconLabels) iconDiameter * 0.86f else iconDiameter,
                                        modifier = Modifier
                                            .pointerInput(pkg) {
                                                detectDragGestures(
                                                    onDragStart = { swipeDragY = 0f },
                                                    onDrag = { change, drag ->
                                                        if (drag.y < 0f) {
                                                            swipeDragY += drag.y
                                                            if (swipeDragY < -44f) change.consume()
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
                                            .clickable(
                                                interactionSource = pressInteraction,
                                                indication = null,
                                                onClick = { onLaunchApp(pkg, windowBoundsMap[id], view) }
                                            )
                                    )
                                    if (showHomeIconLabels) {
                                        Text(
                                            text = app?.label ?: pkg,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                val isMenuOpen = menuTargetItemId == id
                                val appShortcuts = remember(isMenuOpen, pkg) {
                                    if (!isMenuOpen) emptyList()
                                    else runCatching {
                                        val la = context.getSystemService(android.content.Context.LAUNCHER_APPS_SERVICE) as? android.content.pm.LauncherApps
                                            ?: return@runCatching emptyList()
                                        if (!la.hasShortcutHostPermission()) return@runCatching emptyList()
                                        val q = android.content.pm.LauncherApps.ShortcutQuery().apply {
                                            setPackage(pkg)
                                            setQueryFlags(
                                                android.content.pm.LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                                                    android.content.pm.LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST
                                            )
                                        }
                                        la.getShortcuts(q, android.os.Process.myUserHandle())?.take(4).orEmpty()
                                    }.getOrDefault(emptyList())
                                }
                                var showEditSheetFor by remember { mutableStateOf<String?>(null) }

                                androidx.compose.material3.DropdownMenu(
                                    expanded = isMenuOpen,
                                    onDismissRequest = { menuTargetItemId = null },
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    shape = RoundedCornerShape(20.dp)
                                ) {
                                    if (appShortcuts.isNotEmpty()) {
                                        appShortcuts.forEach { shortcut ->
                                            androidx.compose.material3.DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = (shortcut.shortLabel ?: shortcut.longLabel ?: "Shortcut").toString(),
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                },
                                                onClick = {
                                                    menuTargetItemId = null
                                                    runCatching {
                                                        val la = context.getSystemService(android.content.Context.LAUNCHER_APPS_SERVICE) as? android.content.pm.LauncherApps
                                                        la?.startShortcut(shortcut, null, null)
                                                    }
                                                }
                                            )
                                        }
                                        androidx.compose.material3.HorizontalDivider(
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                            modifier = Modifier.padding(vertical = 4.dp)
                                        )
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = AuraSpacing.sm, vertical = 4.dp),
                                            horizontalArrangement = Arrangement.SpaceEvenly,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                                    .auraInteractive(pressedScale = 0.9f) {
                                                        menuTargetItemId = null
                                                        onAppInfo(pkg)
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Info,
                                                    contentDescription = "App info",
                                                    tint = MaterialTheme.colorScheme.onSurface,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                                    .auraInteractive(pressedScale = 0.9f) {
                                                        menuTargetItemId = null
                                                        showEditSheetFor = pkg
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Edit,
                                                    contentDescription = "Edit icon",
                                                    tint = MaterialTheme.colorScheme.onSurface,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            if (!lockHomeLayout) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(36.dp)
                                                        .clip(CircleShape)
                                                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                                        .auraInteractive(pressedScale = 0.9f) {
                                                            menuTargetItemId = null
                                                            onRemoveGridItem(id)
                                                        },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.RemoveCircleOutline,
                                                        contentDescription = "Remove icon",
                                                        tint = MaterialTheme.colorScheme.onSurface,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.errorContainer)
                                                    .auraInteractive(pressedScale = 0.9f) {
                                                        menuTargetItemId = null
                                                        onUninstallApp(pkg)
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                    contentDescription = "Uninstall",
                                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    } else {
                                        androidx.compose.material3.DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = "App info",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Rounded.Info,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            },
                                            onClick = {
                                                menuTargetItemId = null
                                                onAppInfo(pkg)
                                            }
                                        )
                                        androidx.compose.material3.DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = "Edit icon",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Rounded.Edit,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            },
                                            onClick = {
                                                menuTargetItemId = null
                                                showEditSheetFor = pkg
                                            }
                                        )
                                        if (!lockHomeLayout) {
                                            androidx.compose.material3.DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = "Remove icon",
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = Icons.Rounded.RemoveCircleOutline,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                },
                                                onClick = {
                                                    menuTargetItemId = null
                                                    onRemoveGridItem(id)
                                                }
                                            )
                                        }
                                        androidx.compose.material3.DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = "Uninstall",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.error
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.error
                                                )
                                            },
                                            onClick = {
                                                menuTargetItemId = null
                                                onUninstallApp(pkg)
                                            }
                                        )
                                    }
                                }

                                if (showEditSheetFor != null) {
                                    var labelDraft by remember(pkg) { mutableStateOf(app?.label ?: pkg) }
                                    val actionChoices = listOf(
                                        "none" to "None",
                                        "info" to "App info",
                                        "search" to "Google Search",
                                        "camera" to "Camera",
                                        "qr_pay" to "QR Pay",
                                        "parking" to "Parking"
                                    )
                                    var swipeUpDraft by remember(pkg) { mutableStateOf("none") }
                                    var swipeDownDraft by remember(pkg) { mutableStateOf("none") }
                                    androidx.compose.material3.AlertDialog(
                                        onDismissRequest = { showEditSheetFor = null },
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        title = { Text("Edit ${app?.label ?: pkg}") },
                                        text = {
                                            Column(verticalArrangement = Arrangement.spacedBy(AuraSpacing.sm)) {
                                                androidx.compose.material3.OutlinedTextField(
                                                    value = labelDraft,
                                                    onValueChange = { labelDraft = it },
                                                    label = { Text("Title") },
                                                    singleLine = true,
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                                Text(
                                                    text = "Swipe up action",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    actionChoices.take(3).forEach { (key, lbl) ->
                                                        val sel = swipeUpDraft == key
                                                        Box(
                                                            modifier = Modifier
                                                                .clip(CircleShape)
                                                                .background(
                                                                    if (sel) MaterialTheme.colorScheme.primary
                                                                    else MaterialTheme.colorScheme.surfaceContainerHighest
                                                                )
                                                                .auraInteractive { swipeUpDraft = key }
                                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                                        ) {
                                                            Text(
                                                                text = lbl,
                                                                style = MaterialTheme.typography.labelMedium,
                                                                color = if (sel) MaterialTheme.colorScheme.onPrimary
                                                                else MaterialTheme.colorScheme.onSurface
                                                            )
                                                        }
                                                    }
                                                }
                                                Text(
                                                    text = "Swipe down action",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    actionChoices.take(3).forEach { (key, lbl) ->
                                                        val sel = swipeDownDraft == key
                                                        Box(
                                                            modifier = Modifier
                                                                .clip(CircleShape)
                                                                .background(
                                                                    if (sel) MaterialTheme.colorScheme.primary
                                                                    else MaterialTheme.colorScheme.surfaceContainerHighest
                                                                )
                                                                .auraInteractive { swipeDownDraft = key }
                                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                                        ) {
                                                            Text(
                                                                text = lbl,
                                                                style = MaterialTheme.typography.labelMedium,
                                                                color = if (sel) MaterialTheme.colorScheme.onPrimary
                                                                else MaterialTheme.colorScheme.onSurface
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        },
                                        confirmButton = {
                                            androidx.compose.material3.TextButton(
                                                onClick = { showEditSheetFor = null }
                                            ) { Text("Save") }
                                        },
                                        dismissButton = {
                                            androidx.compose.material3.TextButton(
                                                onClick = { showEditSheetFor = null }
                                            ) { Text("Cancel") }
                                        }
                                    )
                                }
                            }
                        }

                        id == "pill:quick_radial" -> {
                            QuickActionsMenuButton(
                                isFlashlightOn = toggles.isFlashlightOn,
                                isRotationLocked = toggles.isRotationLocked,
                                hasSavedParking = hasSavedParking,
                                isManualDrivingMode = isManualDrivingMode,
                                menuExpanded = isQuickMenuOpen,
                                onSetMenuExpanded = onSetQuickMenuOpen,
                                buttonSize = iconDiameter,
                                onQrPay = onLaunchQrPay,
                                onParking = onParkingTap,
                                onFlashlight = onToggleFlashlight,
                                onRotation = onToggleRotation,
                                onToggleDrivingMode = onToggleManualDrivingMode,
                                onOpenCalculator = onOpenCalculator,
                                onOpenQuickNote = onOpenQuickNote
                            )
                        }

                        id == "pill:google_gemini" -> {
                            val pillR = com.omniverselabs.aura_launcher.ui.theme.LocalAuraCornerRadius.current
                            val innerR = (pillR.value * 0.45f).coerceAtLeast(4f).dp
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = edgeInset)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(pillR))
                                    .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.90f))
                                    .padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(topStart = pillR, bottomStart = pillR, topEnd = innerR, bottomEnd = innerR))
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                        .clickable(onClick = onLaunchGoogle)
                                        .padding(horizontal = 10.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    GoogleColoredGLogo(modifier = Modifier.size(24.dp))
                                }
                                val isLightBtnTheme = MaterialTheme.colorScheme.surface.luminance() > 0.5f
                                val neutralBtnBg = if (isLightBtnTheme) Color.White else Color(0xFF2B2D35)
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(topStart = innerR, bottomStart = innerR, topEnd = pillR, bottomEnd = pillR))
                                        .background(neutralBtnBg)
                                        .clickable(onClick = onLaunchGemini),
                                    contentAlignment = Alignment.Center
                                ) {
                                    GeminiFourPointStar(
                                        active = isVisible && !toggles.isBatterySaver,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                            }
                        }

                        id == "pill:google" -> {
                            val sizeDp = minOf(itemWDp, itemHDp, 60.dp)
                            Box(
                                modifier = Modifier
                                    .size(sizeDp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                                    .auraInteractive(onClick = onLaunchGoogle),
                                contentAlignment = Alignment.Center
                            ) {
                                GoogleColoredGLogo(modifier = Modifier.size(sizeDp * 0.56f))
                            }
                        }

                        id == "pill:gemini" -> {
                            val sizeDp = minOf(itemWDp, itemHDp, 60.dp)
                            val isLightBtnTheme = MaterialTheme.colorScheme.surface.luminance() > 0.5f
                            val neutralBtnBg = if (isLightBtnTheme) Color.White else Color(0xFF2B2D35)
                            Box(
                                modifier = Modifier
                                    .size(sizeDp)
                                    .clip(CircleShape)
                                    .background(neutralBtnBg)
                                    .auraInteractive(onClick = onLaunchGemini),
                                contentAlignment = Alignment.Center
                            ) {
                                GeminiFourPointStar(
                                    active = isVisible && !toggles.isBatterySaver,
                                    modifier = Modifier.size(sizeDp * 0.62f)
                                )
                            }
                        }

                        id == "pill:battery" -> {
                            SingleBatteryPill(
                                percent = toggles.batteryPercent,
                                isCharging = toggles.isCharging,
                                chargeEtaMinutes = toggles.chargeEtaMinutes,
                                isSaver = toggles.isBatterySaver,
                                isVisible = isVisible,
                                showHeadphones = false,
                                onClick = onBatteryTap,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = edgeInset)
                                    .fillMaxHeight()
                            )
                        }

                        id == "toggle:sound" -> {
                            VerticalScallopedSoundPill(
                                mode = toggles.soundMode,
                                isActive = isVisible && !toggles.isBatterySaver,
                                onSelectMode = onSelectSoundMode,
                                modifier = Modifier
                                    .width(iconDiameter)
                                    .fillMaxHeight()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ClockCell(
    nowMillis: Long,
    use24Hour: Boolean,
    showColon: Boolean = true,
    clockSizeScale: Float = 1.0f,
    topClockStyle: TopClockStyle,
    clockFontFamily: FontFamily,
    hourWeight: FontWeight,
    minuteWeight: FontWeight,
    minuteColorOption: ClockMinuteColorOption = ClockMinuteColorOption.LIVING_AUTO,
    nightCalm: Boolean,
    onClockTap: () -> Unit,
    modifier: Modifier = Modifier,
    showDate: Boolean = true,
    hasContainer: Boolean = false,
    onClockLongPress: (() -> Unit)? = null,
    minuteFontFamily: FontFamily = clockFontFamily,
    stackedVertical: Boolean = false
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
    val livingAccent = MaterialTheme.colorScheme.primary

    val clockSize = when (topClockStyle) {
        TopClockStyle.FULL -> 96.sp
        TopClockStyle.COMPACT -> 64.sp
        TopClockStyle.HIDDEN -> 0.sp
    }

    Column(
        modifier = modifier.auraInteractive(
            pressedScale = 0.96f,
            onClick = onClockTap,
            onLongClick = onClockLongPress
        ),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.Start
    ) {
        if (showDate) {
            Text(
                text = dateText,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (nightCalm) 0.72f else 0.92f),
                style = androidx.compose.ui.text.TextStyle(
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                )
            )
            if (topClockStyle != TopClockStyle.HIDDEN) {
                Spacer(modifier = Modifier.height(4.dp))
            }
        }
        if (topClockStyle != TopClockStyle.HIDDEN) {
            val baseCapDp = if (topClockStyle == TopClockStyle.FULL) 148.dp else 88.dp
            val targetCapHeightDp = baseCapDp * clockSizeScale.coerceIn(0.55f, 1.25f)
            val density = LocalDensity.current
            val textMeasurer = androidx.compose.ui.text.rememberTextMeasurer()

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val maxWpx = with(density) { maxWidth.toPx() }
                val targetHpx = with(density) { targetCapHeightDp.toPx() }

                val adaptedSp = remember(clockFontFamily, hourWeight, minuteWeight, topClockStyle, showColon, clockSizeScale, maxWpx, targetHpx) {
                    val refSp = 100.sp
                    val sampleStyle = androidx.compose.ui.text.TextStyle(
                        fontSize = refSp,
                        lineHeight = refSp,
                        fontFamily = clockFontFamily,
                        fontWeight = hourWeight,
                        fontFeatureSettings = "tnum, ss01",
                        letterSpacing = (-7.0).sp,
                        platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                    )
                    val measured = textMeasurer.measure(if (showColon) "88:88" else "8888", style = sampleStyle)
                    val digitBox = textMeasurer.measure("8", style = sampleStyle).getBoundingBox(0)
                    val glyphH = digitBox.height.takeIf { it > 1f } ?: measured.size.height.toFloat()
                    val scaleH = targetHpx / glyphH
                    val scaleW = (maxWpx * 1.06f) / measured.size.width.toFloat().coerceAtLeast(1f)
                    (100f * minOf(scaleH, scaleW)).coerceIn(48f, 210f).sp
                }

                val hourColor = (if (hasContainer) MaterialTheme.colorScheme.onSurface else Color.White)
                    .copy(alpha = if (nightCalm) 0.82f else 1f)
                val annotatedClock = androidx.compose.ui.text.buildAnnotatedString {
                    pushStyle(
                        androidx.compose.ui.text.SpanStyle(
                            fontFamily = clockFontFamily,
                            fontWeight = hourWeight,
                            color = hourColor
                        )
                    )
                    append(hourText)
                    pop()
                    append(if (stackedVertical) "\n" else if (showColon) ":" else "")
                    pushStyle(
                        androidx.compose.ui.text.SpanStyle(
                            fontFamily = minuteFontFamily,
                            fontWeight = minuteWeight,
                            color = livingAccent
                        )
                    )
                    append(minText)
                    pop()
                }

                val clockTextStyle = androidx.compose.ui.text.TextStyle(
                    fontSize = adaptedSp,
                    lineHeight = (adaptedSp.value * 0.92f).sp,
                    fontFamily = clockFontFamily,
                    fontFeatureSettings = "tnum, ss01",
                    letterSpacing = (-0.07f * adaptedSp.value).sp,
                    platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                )
                val fontFamilyResolver = androidx.compose.ui.platform.LocalFontFamilyResolver.current
                val resolvedTypeface = remember(clockFontFamily, hourWeight, fontFamilyResolver) {
                    fontFamilyResolver.resolve(
                        fontFamily = clockFontFamily,
                        fontWeight = hourWeight
                    ).value as? android.graphics.Typeface
                }
                val (topTrimPx, tightHeightPx) = remember(clockTextStyle, resolvedTypeface, density) {
                    val sampleLayout = textMeasurer.measure("8", style = clockTextStyle)
                    val firstBaseline = sampleLayout.firstBaseline
                    val paint = android.graphics.Paint().apply {
                        textSize = with(density) { clockTextStyle.fontSize.toPx() }
                        typeface = resolvedTypeface ?: android.graphics.Typeface.DEFAULT_BOLD
                    }
                    val bounds = android.graphics.Rect()
                    paint.getTextBounds("8", 0, 1, bounds)
                    // bounds.top is negative (distance above baseline to top inked pixel)
                    // bounds.bottom is near 0 (distance below baseline to bottom inked pixel)
                    val inkTopY = (firstBaseline + bounds.top).roundToInt().coerceAtLeast(0)
                    val inkH = bounds.height().coerceAtLeast(1)
                    inkTopY to inkH
                }

                if (stackedVertical) {
                    Text(
                        text = annotatedClock,
                        maxLines = 2,
                        softWrap = true,
                        style = clockTextStyle.copy(
                            lineHeight = (adaptedSp.value * 0.90f).sp,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Text(
                        text = annotatedClock,
                        maxLines = 1,
                        softWrap = false,
                        style = clockTextStyle,
                        modifier = Modifier.layout { measurable, constraints ->
                            val placeable = measurable.measure(constraints)
                            val clampedH = tightHeightPx.coerceIn(1, placeable.height)
                            val clampedTop = topTrimPx.coerceIn(0, (placeable.height - clampedH).coerceAtLeast(0))
                            layout(placeable.width, clampedH) {
                                placeable.placeRelative(0, -clampedTop)
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun CombinedSignalIcon(
    signal: ConnectivitySignalState,
    modifier: Modifier = Modifier
) {
    val activeSigColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.96f)
    val mutedSigColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.26f)
    // Borderless active-connection glyph: larger Wi-Fi when connected, otherwise cellular SIM bars
    if (signal.wifiConnected) {
        Canvas(
            modifier = modifier
                .width(28.dp)
                .height(20.dp)
        ) {
            val activeColor = activeSigColor
            val mutedColor = mutedSigColor
            val wifiCx = size.width / 2f
            val wifiCy = size.height - 2.5.dp.toPx()

            drawCircle(
                color = if (signal.wifiLevel >= 1) activeColor else mutedColor,
                radius = 1.8.dp.toPx(),
                center = Offset(wifiCx, wifiCy)
            )
            val radii = listOf(5.2.dp.toPx(), 9.2.dp.toPx(), 13.2.dp.toPx())
            radii.forEachIndexed { idx, r ->
                val threshold = idx + 2
                drawArc(
                    color = if (signal.wifiLevel >= threshold) activeColor else mutedColor,
                    startAngle = -135f,
                    sweepAngle = 90f,
                    useCenter = false,
                    topLeft = Offset(wifiCx - r, wifiCy - r),
                    size = androidx.compose.ui.geometry.Size(r * 2f, r * 2f),
                    style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }
    } else {
        Canvas(
            modifier = modifier
                .width(24.dp)
                .height(20.dp)
        ) {
            val activeColor = Color.White.copy(alpha = 0.96f)
            val mutedColor = Color.White.copy(alpha = 0.26f)
            val startX = 4.dp.toPx()
            val stepX = 5.0.dp.toPx()
            val bottomY = size.height - 2.dp.toPx()
            for (bar in 1..4) {
                val x = startX + (bar - 1) * stepX
                val barH = (4.0f + bar * 3.2f).dp.toPx()
                val lit = signal.simConnected && signal.simLevel >= bar
                drawLine(
                    color = if (lit) activeColor else mutedColor,
                    start = Offset(x, bottomY),
                    end = Offset(x, bottomY - barH),
                    strokeWidth = 2.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

@Composable
private fun WeatherCell(
    weather: WeatherState?,
    useCelsius: Boolean,
    modifier: Modifier = Modifier,
    isActive: Boolean = true,
    onClick: (() -> Unit)? = null
) {
    var peekMode by remember { mutableStateOf(false) }
    var dragAccum by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(peekMode) {
        if (peekMode) {
            delay(3000L)
            peekMode = false
        }
    }
    Column(
        modifier = modifier
            .pointerInput(weather) {
                if (weather == null) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { dragAccum = 0f },
                    onHorizontalDrag = { _, drag -> dragAccum += drag },
                    onDragEnd = {
                        if (kotlin.math.abs(dragAccum) > 28f) {
                            peekMode = !peekMode
                        }
                        dragAccum = 0f
                    }
                )
            }
            .then(
                if (onClick != null) Modifier.auraInteractive(pressedScale = 0.94f, onClick = onClick) else Modifier
            ),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (weather != null) {
            AnimatedContent(
                targetState = peekMode,
                label = "weather_peek"
            ) { showExtra ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (showExtra) {
                        Text(
                            text = weather.conditionLabel(),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                        Text(
                            text = "Feels ${weather.formattedFeelsLike(useCelsius)}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFF7C86A),
                            maxLines = 1
                        )
                    } else {
                        val isClearDay = weather.weatherCode == 0 && weather.isDay
                        val isClearNight = weather.weatherCode == 0 && !weather.isDay
                        val isRain = weather.weatherCode in 51..67 || weather.weatherCode in 80..82
                        val isSnow = weather.weatherCode in 71..77 || weather.weatherCode in 85..86
                        val isThunder = weather.weatherCode in 95..99
                        val tempTransition = if (isActive) rememberInfiniteTransition(label = "weather_temp_motion") else null
                        val tempBobDp = tempTransition?.animateFloat(
                            initialValue = -1.5f,
                            targetValue = 1.5f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(durationMillis = if (isThunder) 1400 else 2600, easing = LinearEasing),
                                repeatMode = RepeatMode.Reverse
                            ),
                            label = "temp_bob"
                        )?.value ?: 0f
                        val iconDriftDp = tempTransition?.animateFloat(
                            initialValue = 1f,
                            targetValue = -1f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(durationMillis = if (isThunder) 1400 else 2600, easing = LinearEasing),
                                repeatMode = RepeatMode.Reverse
                            ),
                            label = "icon_drift"
                        )?.value ?: 0f
                        Box(
                            modifier = Modifier.size(width = 56.dp, height = 72.dp),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            com.omniverselabs.aura_launcher.ui.components.AnimatedWeatherIcon(
                                weatherCode = weather.weatherCode,
                                isDay = weather.isDay,
                                tint = weatherTintFor(weather.weatherCode, weather.isDay, MaterialTheme.colorScheme.onSurfaceVariant),
                                size = 50.dp,
                                active = isActive,
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .offset(y = iconDriftDp.dp)
                            )
                            Text(
                                text = weather.formattedTemp(useCelsius),
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-1).sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .offset(y = tempBobDp.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NextEventCell(
    nextEvent: CalendarEventItem?,
    nowMillis: Long,
    onOpenAgenda: () -> Unit,
    modifier: Modifier = Modifier,
    isVisible: Boolean = true,
    onOpenLocation: ((String) -> Unit)? = null,
    onDismissEvent: ((CalendarEventItem) -> Unit)? = null
) {
    var swipeOffsetX by remember(nextEvent?.eventId, nextEvent?.startMillis) { mutableFloatStateOf(0f) }
    val animatedOffsetX by animateFloatAsState(
        targetValue = swipeOffsetX,
        animationSpec = AuraMotion.snappySpring,
        label = "event_swipe"
    )
    val pipeColor = if (nextEvent != null) {
        if (nextEvent.colorInt != 0) Color(nextEvent.colorInt)
        else MaterialTheme.colorScheme.primary
    } else {
        Color.Transparent
    }
    val textPrimary = MaterialTheme.colorScheme.onSurface
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant
    Box(
        modifier = modifier
            .graphicsLayer { translationX = animatedOffsetX }
            .pointerInput(nextEvent?.eventId, nextEvent?.startMillis) {
                if (nextEvent == null || onDismissEvent == null) return@pointerInput
                detectHorizontalDragGestures(
                    onHorizontalDrag = { _, drag ->
                        if (drag > 0f || swipeOffsetX > 0f) {
                            swipeOffsetX = (swipeOffsetX + drag).coerceAtLeast(0f)
                        }
                    },
                    onDragEnd = {
                        if (swipeOffsetX > 120f) {
                            onDismissEvent(nextEvent)
                        }
                        swipeOffsetX = 0f
                    },
                    onDragCancel = { swipeOffsetX = 0f }
                )
            }
            .clip(RoundedCornerShape(12.dp))
            .auraInteractive(pressedScale = 0.97f, onClick = onOpenAgenda)
            .padding(vertical = AuraSpacing.xxs),
        contentAlignment = Alignment.CenterStart
    ) {
        if (nextEvent != null) {
            val diffMin = ((nextEvent.startMillis - nowMillis) / 60_000L).toInt()
            val isSoon = diffMin in 0..30
            val showMeetingJoin = diffMin in -15..15 && (
                nextEvent.location.contains("meet.google.com", ignoreCase = true) ||
                nextEvent.location.contains("zoom.us", ignoreCase = true) ||
                nextEvent.location.contains("teams.microsoft.com", ignoreCase = true) ||
                nextEvent.location.contains("webex", ignoreCase = true)
            ) && onOpenLocation != null
            val showNavigate = !showMeetingJoin && diffMin in 0..60 && nextEvent.location.isNotBlank() && onOpenLocation != null
            val countdownText = when {
                diffMin <= 0 -> "Now"
                diffMin < 60 -> "In ${diffMin}m"
                else -> null
            }
            val barAlpha = if (isSoon && isVisible) {
                rememberInfiniteTransition(label = "event_soon_pulse").animateFloat(
                    initialValue = 0.45f,
                    targetValue = 1.0f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(1100, easing = LinearEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "event_soon_alpha"
                ).value
            } else 1f
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(AuraSpacing.xs),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(pipeColor.copy(alpha = barAlpha))
                    )
                    Text(
                        text = nextEvent.formattedTime(),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = textPrimary.copy(alpha = 0.90f),
                        maxLines = 1
                    )
                    if (nextEvent.isBirthday) {
                        Icon(
                            imageVector = Icons.Rounded.Cake,
                            contentDescription = "Birthday",
                            tint = pipeColor,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Text(
                        text = if (nextEvent.isBirthday) nextEvent.birthdayDisplayName() else nextEvent.title,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (countdownText != null) {
                        Text(
                            text = countdownText,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isSoon) pipeColor else textSecondary,
                            fontWeight = if (isSoon) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                    if (showMeetingJoin) {
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                                .auraInteractive(pressedScale = 0.94f) { onOpenLocation(nextEvent.location) }
                                .padding(horizontal = AuraSpacing.xs, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Videocam,
                                contentDescription = "Join Meeting",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Join",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    } else if (showNavigate) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(pipeColor.copy(alpha = 0.18f))
                                .auraInteractive { onOpenLocation(nextEvent.location) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Navigation,
                                contentDescription = "Navigate",
                                tint = pipeColor,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AuraSpacing.xs)
            ) {
                Icon(
                    imageVector = Icons.Rounded.EventAvailable,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Clear rest of day",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun QuickActionsMenuButton(
    isFlashlightOn: Boolean,
    isRotationLocked: Boolean,
    hasSavedParking: Boolean,
    isManualDrivingMode: Boolean = false,
    menuExpanded: Boolean,
    onSetMenuExpanded: (Boolean) -> Unit,
    buttonSize: androidx.compose.ui.unit.Dp,
    onQrPay: () -> Unit,
    onParking: () -> Unit,
    onFlashlight: () -> Unit,
    onRotation: () -> Unit,
    onToggleDrivingMode: () -> Unit = {},
    onOpenCalculator: () -> Unit = {},
    onOpenQuickNote: () -> Unit = {}
) {
    val context = LocalContext.current
    val buttonBg by animateColorAsState(
        targetValue = when {
            menuExpanded -> MaterialTheme.colorScheme.primary
            isFlashlightOn -> MaterialTheme.colorScheme.tertiaryContainer
            else -> MaterialTheme.colorScheme.primary
        },
        animationSpec = AuraMotion.expressiveSpec(),
        label = "quick_btn_bg"
    )
    val buttonFg by animateColorAsState(
        targetValue = when {
            menuExpanded -> MaterialTheme.colorScheme.onPrimary
            isFlashlightOn -> MaterialTheme.colorScheme.onTertiaryContainer
            else -> MaterialTheme.colorScheme.onPrimary
        },
        animationSpec = AuraMotion.expressiveSpec(),
        label = "quick_btn_fg"
    )

    Box(
        modifier = Modifier
            .size(buttonSize)
            .zIndex(if (menuExpanded) 40f else 0f),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(buttonSize)
                .clip(CircleShape)
                .background(buttonBg)
                .clickable {
                    AuraMotion.performDetent(context, DetentType.CLICK)
                    if (menuExpanded) {
                        onSetMenuExpanded(false)
                    } else {
                        onQrPay()
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.QrCodeScanner,
                contentDescription = "QR Pay (Hold for Quick Actions)",
                tint = buttonFg,
                modifier = Modifier.size(26.dp)
            )
        }

        Box(
            modifier = Modifier
                .matchParentSize()
                .wrapContentSize(unbounded = true, align = Alignment.BottomEnd)
                .offset(y = (-buttonSize - 8.dp))
        ) {
            AnimatedVisibility(
                visible = menuExpanded,
                enter = fadeIn(tween(150)) + scaleIn(
                    initialScale = 0.86f,
                    transformOrigin = TransformOrigin(0.85f, 1f),
                    animationSpec = AuraMotion.snappySpring
                ),
                exit = fadeOut(tween(120)) + scaleOut(
                    targetScale = 0.90f,
                    transformOrigin = TransformOrigin(0.85f, 1f)
                )
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    tonalElevation = 8.dp,
                    shadowElevation = 12.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.width(224.dp)
                ) {
                    Column(modifier = Modifier.padding(vertical = AuraSpacing.xs)) {
                        val menuItems = listOf(
                            Triple(
                                Icons.Rounded.DirectionsCar,
                                if (isManualDrivingMode) "Exit Driving Mode" else "Driving Mode",
                                (if (isManualDrivingMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant) to onToggleDrivingMode
                            ),
                            Triple(
                                Icons.Rounded.QrCodeScanner,
                                "QR Pay",
                                MaterialTheme.colorScheme.primary to onQrPay
                            ),
                            Triple(
                                Icons.Rounded.LocalParking,
                                if (hasSavedParking) "Parked" else "Save Spot",
                                (if (hasSavedParking) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant) to onParking
                            ),
                            Triple(
                                flashlightIcon(),
                                if (isFlashlightOn) "Flashlight On" else "Flashlight",
                                (if (isFlashlightOn) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant) to onFlashlight
                            ),
                            Triple(
                                rotationIcon(isRotationLocked),
                                if (isRotationLocked) "Unlock Rotation" else "Lock Rotation",
                                (if (isRotationLocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant) to onRotation
                            ),
                            Triple(
                                Icons.Rounded.Calculate,
                                "Calculator",
                                MaterialTheme.colorScheme.onSurfaceVariant to onOpenCalculator
                            ),
                            Triple(
                                Icons.Rounded.EditNote,
                                "Quick Note",
                                MaterialTheme.colorScheme.primary to onOpenQuickNote
                            )
                        )

                        menuItems.forEach { (icon, label, tintAndAction) ->
                            val (iconTint, action) = tintAndAction
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = AuraSpacing.xs, vertical = 2.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        AuraMotion.performDetent(context, DetentType.TICK)
                                        onSetMenuExpanded(false)
                                        action()
                                    }
                                    .padding(horizontal = AuraSpacing.sm, vertical = AuraSpacing.sm),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(AuraSpacing.sm)
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = iconTint,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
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
            .padding(bottom = AuraSpacing.xs)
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
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF2F323B))
                    .auraInteractive(onClick = onReset),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Dismiss timer",
                    tint = Color.White,
                    modifier = Modifier.size(15.dp)
                )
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
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Dismiss timer",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactMediaPlayer(
    state: MediaPlayerState,
    isAudioFocus: Boolean,
    isVisible: Boolean = true,
    showHeadphonesChip: Boolean = false,
    onOpenApp: () -> Unit,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var swipeDx by remember { mutableFloatStateOf(0f) }
    val wavePhase = if (isVisible && state.isPlaying) {
        rememberInfiniteTransition(label = "media_wave").animateFloat(
            initialValue = 0f,
            targetValue = (2f * Math.PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(1800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "wave_phase"
        ).value
    } else 0f
    val waveAmplitude by animateFloatAsState(
        targetValue = if (state.isPlaying) 3.0f else 0f,
        animationSpec = AuraMotion.expressiveSpring,
        label = "wave_amp"
    )
    val fallbackContainer = if (isAudioFocus) {
        MaterialTheme.colorScheme.surfaceContainerHigh
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }
    val fallbackAccent = MaterialTheme.colorScheme.primaryContainer
    val extractedAccent = remember(state.albumArt) {
        state.albumArt?.let { extractMediaPastelAccent(it) }
    }
    val pillAccent by animateColorAsState(
        targetValue = extractedAccent ?: fallbackAccent,
        animationSpec = AuraMotion.expressiveSpec(),
        label = "media_pill_accent"
    )
    val pillOnAccent = remember(pillAccent) {
        val lum = (0.299f * pillAccent.red + 0.587f * pillAccent.green + 0.114f * pillAccent.blue)
        if (lum > 0.5f) Color(0xFF1A1512) else Color.White
    }
    val sourceAppIcon = remember(state.packageName) {
        state.packageName?.let { pkg ->
            runCatching {
                context.packageManager.getApplicationIcon(pkg).toBitmap(64, 64).asImageBitmap()
            }.getOrNull()
        }
    }

    val mediaCardRadius = com.omniverselabs.aura_launcher.ui.theme.LocalAuraCornerRadius.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(mediaCardRadius))
            .background(fallbackContainer.copy(alpha = 0.92f))
            .clickable(onClick = onOpenApp)
    ) {
        if (state.albumArt != null) {
            val albumScrimColor = remember(state.albumArt) {
                extractDominantScrimColor(state.albumArt)
            }
            Image(
                bitmap = state.albumArt,
                contentDescription = state.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = 1.08f
                        scaleY = 1.08f
                    }
                    .blur(12.dp)
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        androidx.compose.ui.graphics.Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.42f),
                                albumScrimColor.copy(alpha = 0.64f),
                                Color.Black.copy(alpha = 0.86f)
                            )
                        )
                    )
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = "Media",
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.16f),
                modifier = Modifier
                    .size(64.dp)
                    .align(Alignment.Center)
            )
        }

        // Top-right headphones output chip only (source app badge removed)
        if (showHeadphonesChip) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(AuraSpacing.xs)
                    .size(28.dp)
                    .zIndex(5f)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.36f))
                    .clickable {
                        val outIntent = Intent("com.android.settings.panel.action.MEDIA_OUTPUT")
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        val ok = runCatching { context.startActivity(outIntent) }.isSuccess
                        if (!ok) {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Headphones,
                    contentDescription = "Audio output",
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
            }
        }

        // Bottom Android Auto Expressive stack: left-aligned text + wavy seekbar + pill Play/Pause
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomStart)
                .padding(horizontal = AuraSpacing.sm, vertical = AuraSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(AuraSpacing.xs),
            horizontalAlignment = Alignment.Start
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.Start
            ) {
                Text(
                    text = state.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (state.albumArt != null) Color.White else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (state.artist.isNotBlank()) {
                    Text(
                        text = state.artist,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (state.albumArt != null) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            val progressColor = pillAccent
            val trackColor = if (state.albumArt != null) {
                Color.White.copy(alpha = 0.28f)
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f)
            }
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
            ) {
                val cy = size.height / 2f
                val activeWidth = (size.width * state.progress.coerceAtLeast(0.04f)).coerceAtMost(size.width)
                drawLine(
                    color = trackColor,
                    start = Offset(activeWidth, cy),
                    end = Offset(size.width, cy),
                    strokeWidth = 2.5.dp.toPx(),
                    cap = StrokeCap.Round
                )

                val path = Path()
                val steps = 44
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
                drawCircle(
                    color = progressColor,
                    radius = 3.5.dp.toPx(),
                    center = Offset(activeWidth, cy)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Wide pastel pill Play/Pause button (Android Auto Expressive style)
                Box(
                    modifier = Modifier
                        .width(64.dp)
                        .height(40.dp)
                        .clip(CircleShape)
                        .background(pillAccent)
                        .auraInteractive(onClick = onPlayPause),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (state.isPlaying) "Pause" else "Play",
                        tint = pillOnAccent,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(AuraSpacing.xxs),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .auraInteractive(onClick = onPrevious),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = "Previous",
                            tint = if (state.albumArt != null) Color.White else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .auraInteractive(onClick = onNext),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = "Next",
                            tint = if (state.albumArt != null) Color.White else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun extractMediaPastelAccent(bitmap: androidx.compose.ui.graphics.ImageBitmap): Color? =
    runCatching {
        val bmp = bitmap.asAndroidBitmap()
        val sx = (bmp.width / 8).coerceAtLeast(1)
        val sy = (bmp.height / 8).coerceAtLeast(1)
        var r = 0L; var g = 0L; var b = 0L; var c = 0
        for (y in 0 until bmp.height step sy) {
            for (x in 0 until bmp.width step sx) {
                val px = bmp.getPixel(x, y)
                r += android.graphics.Color.red(px)
                g += android.graphics.Color.green(px)
                b += android.graphics.Color.blue(px)
                c++
            }
        }
        if (c == 0) return null
        val avgR = (r / c) / 255f
        val avgG = (g / c) / 255f
        val avgB = (b / c) / 255f
        // Lift into a warm, readable pastel pill tint (similar to Android Auto M3)
        Color(
            red = (avgR * 0.45f + 0.55f).coerceIn(0.68f, 0.98f),
            green = (avgG * 0.45f + 0.55f).coerceIn(0.66f, 0.95f),
            blue = (avgB * 0.45f + 0.55f).coerceIn(0.64f, 0.96f)
        )
    }.getOrNull()

@Composable
private fun DuolingoTile(
    widgetView: AppWidgetHostView?,
    onPickWidget: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tileRadius = com.omniverselabs.aura_launcher.ui.theme.LocalAuraCornerRadius.current
    BoxWithConstraints(
        modifier = modifier
            .clip(RoundedCornerShape(tileRadius))
            .background(if (widgetView == null) Color(0xFF58CC02) else Color.Transparent)
            .then(
                if (widgetView == null) {
                    Modifier.auraInteractive(onLongClick = onLongClick, onClick = onPickWidget)
                } else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        if (widgetView != null) {
            val wDp = maxWidth.value.toInt().coerceAtLeast(90)
            val hDp = maxHeight.value.toInt().coerceAtLeast(90)
            val sizeOpts = android.os.Bundle().apply {
                putInt(android.appwidget.AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, wDp)
                putInt(android.appwidget.AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, hDp)
                putInt(android.appwidget.AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, wDp)
                putInt(android.appwidget.AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, hDp)
            }
            val aspectFillScale = if (wDp > 0 && hDp > wDp) {
                (hDp.toFloat() / wDp.toFloat()).coerceIn(1f, 1.22f)
            } else 1f
            AndroidView(
                factory = {
                    widgetView.apply {
                        layoutParams = android.view.ViewGroup.LayoutParams(
                            android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                            android.view.ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        setPadding(0, 0, 0, 0)
                        runCatching { updateAppWidgetSize(sizeOpts, wDp, hDp, wDp, hDp) }
                    }
                },
                update = { view ->
                    view.setPadding(0, 0, 0, 0)
                    runCatching { view.updateAppWidgetSize(sizeOpts, wDp, hDp, wDp, hDp) }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = aspectFillScale
                        scaleY = aspectFillScale
                    }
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
                    modifier = Modifier.size(26.dp)
                )
                Text(
                    text = "Link Duo\nWidget",
                    fontSize = 11.sp,
                    lineHeight = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun SingleBatteryPill(
    percent: Int,
    isCharging: Boolean,
    chargeEtaMinutes: Int? = null,
    isSaver: Boolean,
    isVisible: Boolean = true,
    showHeadphones: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isLightTheme = MaterialTheme.colorScheme.surface.luminance() > 0.5f
    val statusColor = remember(percent, isLightTheme) {
        val t = (percent / 100f).coerceIn(0f, 1f)
        val hue = t * 130f // Smooth flow: 0° red → 55° amber/yellow → 130° green
        val sat = if (isLightTheme) 0.68f else 0.56f
        val value = if (isLightTheme) 0.80f else 0.92f
        Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, sat, value)))
    }
    val fillColor = when {
        showHeadphones -> if (isLightTheme) Color(0xFF90CAF9) else Color(0xFF96BFFA)
        isSaver -> if (isLightTheme) Color(0xFFFFD54F) else Color(0xFFF7C86A)
        else -> statusColor
    }
    val trackBg = MaterialTheme.colorScheme.surfaceContainerHighest
    val onTrackFg = MaterialTheme.colorScheme.onSurface
    val fraction by animateFloatAsState(
        targetValue = (percent / 100f).coerceIn(0.15f, 1f),
        animationSpec = AuraMotion.gentleSpring,
        label = "battery_fill"
    )
    val chargingTransition = if (isVisible && isCharging) {
        rememberInfiniteTransition(label = "charge_fx")
    } else null
    val chargingPulse = chargingTransition?.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.22f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "charge_scale"
    )?.value ?: 1f
    val arcPhase = chargingTransition?.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1150, easing = androidx.compose.animation.core.LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "charge_arc_phase"
    )?.value ?: 0f
    val surgePhase = chargingTransition?.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = androidx.compose.animation.core.LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "charge_surge"
    )?.value ?: 0f

    val batteryRadius = com.omniverselabs.aura_launcher.ui.theme.LocalAuraCornerRadius.current
    val chargingGlowAlpha = if (isCharging) (0.45f + 0.50f * ((chargingPulse - 0.88f) / 0.34f)).coerceIn(0.35f, 0.95f) else 0f
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(batteryRadius))
            .background(trackBg)
            .then(
                if (isCharging) {
                    Modifier.border(
                        width = 1.5.dp,
                        color = fillColor.copy(alpha = chargingGlowAlpha),
                        shape = RoundedCornerShape(batteryRadius)
                    )
                } else Modifier
            )
            .auraInteractive(onClick = onClick),
        contentAlignment = Alignment.CenterStart
    ) {
        // Soft reference tick marks at 25%, 50%, and 75% on the battery track background
        Canvas(modifier = Modifier.fillMaxSize()) {
            val tickColor = onTrackFg.copy(alpha = 0.14f)
            val strokeW = 1.dp.toPx()
            listOf(0.25f, 0.50f, 0.75f).forEach { frac ->
                val x = size.width * frac
                drawLine(
                    color = tickColor,
                    start = Offset(x, size.height * 0.24f),
                    end = Offset(x, size.height * 0.76f),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )
            }
        }
        val fillAlpha = if (isCharging) 0.80f + 0.20f * ((chargingPulse - 0.88f) / 0.34f) else 1f
        val fillStart = fillColor.copy(
            alpha = fillAlpha,
            red = (fillColor.red * 0.82f).coerceIn(0f, 1f),
            green = (fillColor.green * 0.82f).coerceIn(0f, 1f),
            blue = (fillColor.blue * 0.82f).coerceIn(0f, 1f)
        )
        val fillEnd = fillColor.copy(
            alpha = fillAlpha,
            red = (fillColor.red * 1.12f + 0.04f).coerceIn(0f, 1f),
            green = (fillColor.green * 1.12f + 0.04f).coerceIn(0f, 1f),
            blue = (fillColor.blue * 1.12f + 0.04f).coerceIn(0f, 1f)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction)
                .fillMaxHeight()
                .clip(RoundedCornerShape(batteryRadius))
                .background(
                    androidx.compose.ui.graphics.Brush.horizontalGradient(
                        colors = listOf(fillStart, fillEnd)
                    )
                )
        ) {
            // Luminous leading-edge indicator (Option A)
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight(0.62f)
                    .width(2.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.55f))
            )
            if (isVisible && isCharging) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    if (w <= 4f || h <= 4f) return@Canvas

                    // 1. Anime-style energy surge wave sweeping left → right
                    val surgeCenter = surgePhase * w
                    val surgeHalf = (w * 0.28f).coerceAtLeast(32f)
                    drawRect(
                        brush = androidx.compose.ui.graphics.Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.26f),
                                Color.White.copy(alpha = 0.42f),
                                Color.White.copy(alpha = 0.26f),
                                Color.Transparent
                            ),
                            startX = surgeCenter - surgeHalf,
                            endX = surgeCenter + surgeHalf
                        )
                    )

                    // 2. Dual crackling jagged lightning arcs flowing toward the leading edge
                    val twoPi = (Math.PI * 2.0).toFloat()
                    for (arcIdx in 0..1) {
                        val path = androidx.compose.ui.graphics.Path()
                        val segments = 12
                        val baseY = if (arcIdx == 0) h * 0.36f else h * 0.66f
                        val amp = h * (if (arcIdx == 0) 0.22f else 0.17f)
                        val phaseOffset = if (arcIdx == 0) 0f else 2.1f
                        val speed = if (arcIdx == 0) 2f else 3f
                        for (i in 0..segments) {
                            val t = i.toFloat() / segments.toFloat()
                            val x = t * w
                            val jitter = if (i == 0 || i == segments) {
                                0f
                            } else {
                                val wave = kotlin.math.sin((t * 14f - arcPhase * twoPi * speed) + phaseOffset)
                                val spike = kotlin.math.cos((t * 23f - arcPhase * twoPi * (speed + 1f)) + arcIdx * 1.7f)
                                (wave * 0.65f + spike * 0.35f) * amp
                            }
                            val y = (baseY + jitter).coerceIn(2f, h - 2f)
                            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        }
                        // Outer electric glow
                        drawPath(
                            path = path,
                            color = Color.White.copy(alpha = if (arcIdx == 0) 0.38f else 0.24f),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(
                                width = (if (arcIdx == 0) 4.5.dp else 3.2.dp).toPx(),
                                cap = StrokeCap.Round,
                                join = androidx.compose.ui.graphics.StrokeJoin.Round
                            )
                        )
                        // Sharp bright core arc
                        drawPath(
                            path = path,
                            color = Color.White.copy(alpha = if (arcIdx == 0) 0.82f else 0.58f),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(
                                width = (if (arcIdx == 0) 1.5.dp else 1.1.dp).toPx(),
                                cap = StrokeCap.Round,
                                join = androidx.compose.ui.graphics.StrokeJoin.Round
                            )
                        )
                    }

                    // 3. Flowing electric sparks drifting right & crackling near the tip
                    for (s in 0..4) {
                        val sparkT = (arcPhase * (1f + s * 0.17f) + s * 0.23f) % 1f
                        val sx = sparkT * w
                        val sy = h * (0.20f + ((s * 0.31f + kotlin.math.sin(sparkT * twoPi + s).toFloat() * 0.08f) % 0.62f))
                        val alpha = (1f - kotlin.math.abs(sparkT - 0.5f) * 1.6f).coerceIn(0f, 0.9f)
                        drawCircle(
                            color = Color.White.copy(alpha = alpha),
                            radius = (1.3f + (s % 2) * 0.9f).dp.toPx(),
                            center = Offset(sx, sy.coerceIn(3f, h - 3f))
                        )
                    }
                }
            }
        }
        val etaLabel = if (isCharging) SystemTogglesManager.formatChargeEta(chargeEtaMinutes) else null
        val fgOnFill = when {
            showHeadphones -> Color(0xFF0E294D)
            isSaver -> Color(0xFF3E2900)
            fillColor.luminance() > 0.45f -> Color(0xFF14181E)
            else -> Color.White
        }
        val fgText = if (percent >= 55 && etaLabel == null) fgOnFill else onTrackFg
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (showHeadphones) 8.dp else AuraSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (showHeadphones) {
                    Icon(
                        imageVector = Icons.Rounded.Headphones,
                        contentDescription = "Headphones",
                        tint = if (percent >= 30) fgOnFill else onTrackFg,
                        modifier = Modifier.size(14.dp)
                    )
                } else if (isCharging) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = "Charging",
                        tint = if (percent >= 30) fgOnFill else onTrackFg,
                        modifier = Modifier
                            .size(16.dp)
                            .graphicsLayer {
                                scaleX = chargingPulse
                                scaleY = chargingPulse
                            }
                    )
                } else if (isSaver) {
                    Icon(
                        imageVector = Icons.Rounded.Eco,
                        contentDescription = "Battery Saver On",
                        tint = if (percent >= 30) fgOnFill else onTrackFg,
                        modifier = Modifier.size(15.dp)
                    )
                }
                Text(
                    text = "$percent%",
                    fontSize = if (showHeadphones) 13.sp else 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.5).sp,
                    maxLines = 1,
                    color = if (percent >= 35) fgOnFill else onTrackFg
                )
            }
            if (etaLabel != null) {
                Text(
                    text = etaLabel,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    color = if (percent >= 88) fgOnFill else onTrackFg
                )
            }
        }
    }
}

@Composable
private fun VerticalScallopedSoundPill(
    mode: SoundRingerMode,
    isActive: Boolean = true,
    onSelectMode: (SoundRingerMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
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
            SoundRingerMode.SOUND -> MaterialTheme.colorScheme.primary
            SoundRingerMode.VIBRATE -> MaterialTheme.colorScheme.secondary
            SoundRingerMode.MUTE -> MaterialTheme.colorScheme.error
        },
        animationSpec = AuraMotion.expressiveSpec(),
        label = "sound_color"
    )
    val trackColor by animateColorAsState(
        targetValue = when (mode) {
            SoundRingerMode.SOUND -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
            SoundRingerMode.VIBRATE -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.70f)
            SoundRingerMode.MUTE -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.62f)
        },
        animationSpec = AuraMotion.expressiveSpec(),
        label = "sound_track_color"
    )
    val borderColor by animateColorAsState(
        targetValue = thumbColor.copy(alpha = 0.42f),
        animationSpec = AuraMotion.expressiveSpec(),
        label = "sound_border_color"
    )
    val thumbIconTint by animateColorAsState(
        targetValue = when (mode) {
            SoundRingerMode.SOUND -> MaterialTheme.colorScheme.onPrimary
            SoundRingerMode.VIBRATE -> MaterialTheme.colorScheme.onSecondary
            SoundRingerMode.MUTE -> MaterialTheme.colorScheme.onError
        },
        animationSpec = AuraMotion.expressiveSpec(),
        label = "sound_icon_tint"
    )

    // Reactive widget-wide pulse, ripple, and vibrate shake on every mode change
    val pulseAnim = remember { androidx.compose.animation.core.Animatable(1f) }
    val rippleAnim = remember { androidx.compose.animation.core.Animatable(1f) }
    val shakeAnim = remember { androidx.compose.animation.core.Animatable(0f) }
    var lastRenderedMode by remember { mutableStateOf(mode) }
    LaunchedEffect(mode) {
        if (lastRenderedMode != mode) {
            lastRenderedMode = mode
            pulseAnim.snapTo(0.92f)
            pulseAnim.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
    }
    LaunchedEffect(mode) {
        rippleAnim.snapTo(0f)
        rippleAnim.animateTo(1f, animationSpec = tween(durationMillis = 480))
    }
    LaunchedEffect(mode) {
        if (mode == SoundRingerMode.VIBRATE) {
            val offsets = listOf(-6f, 6f, -5f, 5f, -3f, 2f, 0f)
            offsets.forEach { ox ->
                shakeAnim.animateTo(ox, animationSpec = tween(durationMillis = 36))
            }
        } else {
            shakeAnim.snapTo(0f)
        }
    }

    val soundSpin = if (mode == SoundRingerMode.SOUND && isActive) {
        rememberInfiniteTransition(label = "sound_scallop_spin").animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 12000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "scallop_rot"
        ).value
    } else 0f

    val soundRadius = com.omniverselabs.aura_launcher.ui.theme.LocalAuraCornerRadius.current
    BoxWithConstraints(
        modifier = modifier
            .graphicsLayer {
                scaleX = pulseAnim.value
                scaleY = pulseAnim.value
                translationX = shakeAnim.value
            }
            .clip(RoundedCornerShape(soundRadius))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val third = size.height / 3f
                    val selected = when {
                        offset.y < third -> SoundRingerMode.SOUND
                        offset.y < third * 2f -> SoundRingerMode.VIBRATE
                        else -> SoundRingerMode.MUTE
                    }
                    AuraMotion.performDetent(context, DetentType.CLICK)
                    onSelectMode(selected)
                }
            }
            .padding(vertical = AuraSpacing.xs),
        contentAlignment = Alignment.TopCenter
    ) {
        val travel = (maxHeight - 48.dp).coerceAtLeast(0.dp)
        val topOffset by animateDpAsState(
            targetValue = travel * bias,
            animationSpec = AuraMotion.snappySpec(),
            label = "sound_offset"
        )

        // Expanding ripple emanating from the active thumb slot
        if (rippleAnim.value < 0.99f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val centerY = (topOffset.toPx() + 24.dp.toPx()).coerceIn(0f, size.height)
                val maxR = kotlin.math.hypot(size.width.toDouble(), size.height.toDouble()).toFloat() * 0.95f
                drawCircle(
                    color = thumbColor.copy(alpha = (1f - rippleAnim.value) * 0.34f),
                    radius = maxR * rippleAnim.value,
                    center = Offset(size.width / 2f, centerY)
                )
            }
        }

        // Reactive slot indicator dots
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 18.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            listOf(SoundRingerMode.SOUND, SoundRingerMode.VIBRATE, SoundRingerMode.MUTE).forEach { slot ->
                val isActive = slot == mode
                val dotSize by animateDpAsState(
                    targetValue = if (isActive) 8.dp else 5.dp,
                    animationSpec = AuraMotion.snappySpec(),
                    label = "sound_dot_${slot.name}"
                )
                val dotColor by animateColorAsState(
                    targetValue = if (isActive) thumbColor.copy(alpha = 0.7f)
                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.30f),
                    animationSpec = AuraMotion.expressiveSpec(),
                    label = "sound_dot_color_${slot.name}"
                )
                Box(
                    modifier = Modifier
                        .size(dotSize)
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }
        }

        val targetAmp8 = if (mode == SoundRingerMode.SOUND) 0.14f else 0f
        val targetAmp4 = if (mode == SoundRingerMode.VIBRATE) 0.13f else 0f
        val amp8 by animateFloatAsState(
            targetValue = targetAmp8,
            animationSpec = AuraMotion.expressiveSpec(),
            label = "sound_amp8"
        )
        val amp4 by animateFloatAsState(
            targetValue = targetAmp4,
            animationSpec = AuraMotion.expressiveSpec(),
            label = "sound_amp4"
        )

        MorphingSoundThumb(
            color = thumbColor,
            size = 48.dp,
            amp8 = amp8,
            amp4 = amp4,
            rotationDeg = soundSpin,
            modifier = Modifier.offset(y = topOffset)
        ) {
            AnimatedContent(
                targetState = mode,
                transitionSpec = {
                    (fadeIn(tween(160)) + scaleIn(initialScale = 0.65f, animationSpec = AuraMotion.snappySpec())) togetherWith
                        (fadeOut(tween(120)) + scaleOut(targetScale = 0.65f))
                },
                label = "sound_icon_switch"
            ) { targetMode ->
                Icon(
                    imageVector = soundModeIcon(targetMode.ordinal),
                    contentDescription = "Sound mode",
                    tint = thumbIconTint,
                    modifier = Modifier.size(21.dp)
                )
            }
        }
    }
}

@Composable
private fun MorphingSoundThumb(
    color: Color,
    size: androidx.compose.ui.unit.Dp,
    amp8: Float,
    amp4: Float,
    rotationDeg: Float = 0f,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { rotationZ = rotationDeg }
        ) {
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            val baseR = (minOf(this.size.width, this.size.height) / 2f) * 0.86f
            val steps = 72
            val path = Path()
            for (i in 0..steps) {
                val theta = (i.toDouble() / steps.toDouble()) * (2.0 * Math.PI)
                val r = baseR * (1f + amp8 * kotlin.math.cos(8.0 * theta).toFloat() + amp4 * kotlin.math.cos(4.0 * theta).toFloat())
                val px = cx + r * kotlin.math.cos(theta).toFloat()
                val py = cy + r * kotlin.math.sin(theta).toFloat()
                if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }
            path.close()
            drawPath(path = path, color = color)
        }
        content()
    }
}

private fun extractDominantScrimColor(imageBitmap: androidx.compose.ui.graphics.ImageBitmap): Color {
    return runCatching {
        val bmp = imageBitmap.asAndroidBitmap()
        val w = bmp.width
        val h = bmp.height
        if (w <= 0 || h <= 0) return Color(0xFF0A0B0E)
        var rSum = 0L
        var gSum = 0L
        var bSum = 0L
        var count = 0
        val stepX = (w / 8).coerceAtLeast(1)
        val stepY = (h / 8).coerceAtLeast(1)
        for (y in 0 until h step stepY) {
            for (x in 0 until w step stepX) {
                val px = bmp.getPixel(x, y)
                rSum += android.graphics.Color.red(px)
                gSum += android.graphics.Color.green(px)
                bSum += android.graphics.Color.blue(px)
                count++
            }
        }
        if (count == 0) return Color(0xFF0A0B0E)
        val avgR = (rSum / count).toFloat() / 255f
        val avgG = (gSum / count).toFloat() / 255f
        val avgB = (bSum / count).toFloat() / 255f
        // Darken extracted tint so white text/controls remain high-contrast over bright covers
        Color(
            red = (avgR * 0.38f).coerceIn(0.03f, 0.42f),
            green = (avgG * 0.38f).coerceIn(0.03f, 0.42f),
            blue = (avgB * 0.38f).coerceIn(0.04f, 0.45f)
        )
    }.getOrDefault(Color(0xFF0A0B0E))
}

@Composable
private fun DrivingModeWorkspace(
    nowMillis: Long,
    clockFontFamily: FontFamily,
    uiFontFamily: FontFamily,
    mediaState: MediaPlayerState,
    appsByPackage: Map<String, AppEntry>,
    hasSavedParking: Boolean,
    useMinimalOPack: Boolean = true,
    showIconLabels: Boolean = false,
    isManualMode: Boolean = false,
    isVisible: Boolean = true,
    onExitDrivingMode: () -> Unit = {},
    onOpenMediaApp: () -> Unit,
    onPreviousMedia: () -> Unit,
    onToggleMediaPlayPause: () -> Unit,
    onNextMedia: () -> Unit,
    onLaunchMaps: () -> Unit,
    onParkingTap: () -> Unit,
    onLaunchWhatsApp: () -> Unit,
    onLaunchGemini: () -> Unit,
    onOpenDrawer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val timeText = remember(nowMillis) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(nowMillis))
    }
    val mapsApp = appsByPackage["com.google.android.apps.maps"]
    val whatsApp = appsByPackage["com.whatsapp"]
    val dialerPkg = remember {
        context.packageManager.resolveActivity(Intent(Intent.ACTION_DIAL), 0)?.activityInfo?.packageName
    }
    val phoneApp = dialerPkg?.let { appsByPackage[it] }
    val geminiApp = appsByPackage["com.google.android.apps.bard"]

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = AuraSpacing.md, vertical = AuraSpacing.md),
        verticalArrangement = Arrangement.spacedBy(AuraSpacing.md)
    ) {
        // Top header: compact clock + tappable Material You mode pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = timeText,
                fontFamily = clockFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 36.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f))
                    .auraInteractive(onClick = onExitDrivingMode)
                    .padding(horizontal = AuraSpacing.sm, vertical = AuraSpacing.xs),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AuraSpacing.xs)
            ) {
                Icon(
                    imageVector = Icons.Rounded.DirectionsCar,
                    contentDescription = "Exit Driving Mode",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (isManualMode) "EXIT DRIVING" else "ANDROID AUTO",
                    fontFamily = uiFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }

        // Full-width redesigned Android Auto Material You Media Player
        CompactMediaPlayer(
            state = mediaState,
            isAudioFocus = true,
            isVisible = isVisible,
            onOpenApp = onOpenMediaApp,
            onPrevious = onPreviousMedia,
            onPlayPause = onToggleMediaPlayPause,
            onNext = onNextMedia,
            onLongPress = onOpenMediaApp,
            modifier = Modifier
                .fillMaxWidth()
                .height(184.dp)
        )

        // Oversized 2-column Material You tiles with LARGE actual app icons
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(AuraSpacing.sm)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(AuraSpacing.sm)
            ) {
                val mapsTint = Color(0xFF1A73E8)
                val parkingTint = if (hasSavedParking) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh
                DrivingTile(
                    label = "Maps",
                    appEntry = mapsApp,
                    fallbackIcon = Icons.Rounded.Map,
                    containerColor = mapsTint.copy(alpha = 0.96f),
                    contentColor = Color.White,
                    useMinimalOPack = useMinimalOPack,
                    showLabel = showIconLabels,
                    uiFontFamily = uiFontFamily,
                    onClick = onLaunchMaps,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
                DrivingTile(
                    label = if (hasSavedParking) "Parking" else "Save Spot",
                    appEntry = null,
                    fallbackIcon = Icons.Rounded.LocalParking,
                    containerColor = parkingTint.copy(alpha = 0.96f),
                    contentColor = if (hasSavedParking) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    useMinimalOPack = useMinimalOPack,
                    showLabel = showIconLabels,
                    uiFontFamily = uiFontFamily,
                    onClick = onParkingTap,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(AuraSpacing.sm)
            ) {
                val phoneTint = Color(0xFF22A055)
                val waTint = Color(0xFF1E8E4B)
                DrivingTile(
                    label = "Phone",
                    appEntry = phoneApp,
                    fallbackIcon = Icons.Rounded.Call,
                    containerColor = phoneTint.copy(alpha = 0.96f),
                    contentColor = Color.White,
                    useMinimalOPack = useMinimalOPack,
                    showLabel = showIconLabels,
                    uiFontFamily = uiFontFamily,
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_DIAL).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
                DrivingTile(
                    label = "WhatsApp",
                    appEntry = whatsApp,
                    fallbackIcon = Icons.Rounded.Chat,
                    containerColor = waTint.copy(alpha = 0.96f),
                    contentColor = Color.White,
                    useMinimalOPack = useMinimalOPack,
                    showLabel = showIconLabels,
                    uiFontFamily = uiFontFamily,
                    onClick = onLaunchWhatsApp,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(AuraSpacing.sm)
            ) {
                val geminiCardBg = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.96f)
                DrivingTile(
                    label = "Gemini",
                    appEntry = null,
                    fallbackIcon = Icons.Rounded.AutoAwesome,
                    containerColor = geminiCardBg,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    useMinimalOPack = useMinimalOPack,
                    showLabel = showIconLabels,
                    uiFontFamily = uiFontFamily,
                    customIcon = { GeminiFourPointStar(modifier = Modifier.size(48.dp)) },
                    onClick = onLaunchGemini,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
                DrivingTile(
                    label = "All Apps",
                    appEntry = null,
                    fallbackIcon = Icons.Rounded.Apps,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    useMinimalOPack = useMinimalOPack,
                    showLabel = showIconLabels,
                    uiFontFamily = uiFontFamily,
                    onClick = onOpenDrawer,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
        }
    }
}

@Composable
private fun DrivingTile(
    label: String,
    appEntry: AppEntry?,
    fallbackIcon: androidx.compose.ui.graphics.vector.ImageVector,
    containerColor: Color,
    contentColor: Color,
    useMinimalOPack: Boolean,
    showLabel: Boolean,
    uiFontFamily: FontFamily,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    customIcon: (@Composable () -> Unit)? = null
) {
    val tileRadius = com.omniverselabs.aura_launcher.ui.theme.LocalAuraCornerRadius.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(tileRadius))
            .background(containerColor)
            .auraInteractive(pressedScale = 0.96f, onClick = onClick)
            .padding(AuraSpacing.md),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (customIcon != null) {
            customIcon()
        } else if (appEntry != null) {
            AppCircleIcon(
                packageName = appEntry.packageName,
                label = appEntry.label,
                bitmap = appEntry.iconBitmap,
                packBitmap = appEntry.packIconBitmap,
                useMinimalOPack = useMinimalOPack,
                fallbackColor = appEntry.fallbackPastel,
                size = 64.dp
            )
        } else {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(contentColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = fallbackIcon,
                    contentDescription = label,
                    tint = contentColor,
                    modifier = Modifier.size(36.dp)
                )
            }
        }
        if (showLabel) {
            Spacer(modifier = Modifier.height(AuraSpacing.sm))
            Text(
                text = label,
                fontFamily = uiFontFamily,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun GoogleColoredGLogo(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val strokePx = size.minDimension * 0.22f
        val inset = strokePx / 2f
        val arcSize = androidx.compose.ui.geometry.Size(size.width - strokePx, size.height - strokePx)
        val topLeft = Offset(inset, inset)
        val stroke = Stroke(width = strokePx, cap = StrokeCap.Butt)

        // Red (top)
        drawArc(
            color = Color(0xFFEA4335),
            startAngle = -142f,
            sweepAngle = 98f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = stroke
        )
        // Yellow (left)
        drawArc(
            color = Color(0xFFFBBC05),
            startAngle = 142f,
            sweepAngle = 78f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = stroke
        )
        // Green (bottom)
        drawArc(
            color = Color(0xFF34A853),
            startAngle = 42f,
            sweepAngle = 102f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = stroke
        )
        // Blue (right lower arc + horizontal bar)
        drawArc(
            color = Color(0xFF4285F4),
            startAngle = -4f,
            sweepAngle = 48f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = stroke
        )
        drawLine(
            color = Color(0xFF4285F4),
            start = Offset(size.width * 0.50f, size.height * 0.50f),
            end = Offset(size.width - inset * 0.4f, size.height * 0.50f),
            strokeWidth = strokePx,
            cap = StrokeCap.Butt
        )
    }
}

@Composable
private fun GeminiFourPointStar(
    modifier: Modifier = Modifier,
    active: Boolean = true
) {
    val tr = if (active) rememberInfiniteTransition(label = "gemini_twinkle") else null
    val sway = tr?.animateFloat(
        initialValue = -8f,
        targetValue = 8f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600),
            repeatMode = RepeatMode.Reverse
        ),
        label = "gemini_sway"
    )?.value ?: 0f
    val scale = tr?.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800),
            repeatMode = RepeatMode.Reverse
        ),
        label = "gemini_scale"
    )?.value ?: 1f
    Canvas(
        modifier = modifier.graphicsLayer {
            rotationZ = sway
            scaleX = scale
            scaleY = scale
        }
    ) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val rx = size.width * 0.48f
        val ry = size.height * 0.48f
        val path = Path().apply {
            moveTo(cx, cy - ry)
            cubicTo(cx, cy - ry * 0.25f, cx + rx * 0.25f, cy, cx + rx, cy)
            cubicTo(cx + rx * 0.25f, cy, cx, cy + ry * 0.25f, cx, cy + ry)
            cubicTo(cx, cy + ry * 0.25f, cx - rx * 0.25f, cy, cx - rx, cy)
            cubicTo(cx - rx * 0.25f, cy, cx, cy - ry * 0.25f, cx, cy - ry)
            close()
        }
        drawPath(
            path = path,
            brush = androidx.compose.ui.graphics.Brush.linearGradient(
                colors = listOf(
                    Color(0xFF1A73E8),
                    Color(0xFF4285F4),
                    Color(0xFF9B72CB),
                    Color(0xFF4796E3)
                )
            )
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ParkedIndicatorWidget(
    savedAtMillis: Long,
    nowMillis: Long,
    onOpenMaps: () -> Unit,
    onRequestClear: () -> Unit,
    useThemeColor: Boolean = false,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val parkedLabel = remember(savedAtMillis, nowMillis) {
        if (savedAtMillis <= 0L) "Parked" else {
            val mins = ((nowMillis - savedAtMillis) / 60_000L).coerceAtLeast(0L)
            when {
                mins < 1L -> "Now"
                mins < 60L -> "${mins}m"
                mins < 1440L -> "${mins / 60L}h"
                else -> "${mins / 1440L}d+"
            }
        }
    }
    val fg = if (useThemeColor) MaterialTheme.colorScheme.onSurface else Color.White.copy(alpha = 0.92f)
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .combinedClickable(
                onClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                    onOpenMaps()
                },
                onLongClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    onRequestClear()
                }
            )
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.DirectionsCar,
            contentDescription = "Parked location",
            tint = fg,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = parkedLabel,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = fg
        )
    }
}

private fun weatherIconFor(code: Int, isDay: Boolean): androidx.compose.ui.graphics.vector.ImageVector = when (code) {
    0 -> if (isDay) Icons.Rounded.WbSunny else Icons.Rounded.NightsStay
    1, 2 -> if (isDay) Icons.Rounded.WbSunny else Icons.Rounded.NightsStay
    3, in 45..48 -> Icons.Rounded.Cloud
    in 51..67, in 80..82 -> Icons.Rounded.WaterDrop
    in 71..77, 85, 86 -> Icons.Rounded.AcUnit
    in 95..99 -> Icons.Rounded.Thunderstorm
    else -> Icons.Rounded.Cloud
}

private fun weatherTintFor(code: Int, isDay: Boolean, fallback: Color): Color = when (code) {
    0, 1, 2 -> if (isDay) Color(0xFFF7C86A) else Color(0xFFB7C4F7)
    in 51..67, in 80..82 -> Color(0xFF7CB7F5)
    in 71..77, 85, 86 -> Color(0xFFB4E4FF)
    in 95..99 -> Color(0xFFF7A278)
    else -> fallback
}
