package com.omniverselabs.aura_launcher.ui

import android.appwidget.AppWidgetHostView
import android.view.View
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.ui.zIndex
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omniverselabs.aura_launcher.data.AppEntry
import com.omniverselabs.aura_launcher.data.AuraContextState
import com.omniverselabs.aura_launcher.data.AuraWallpaperMode
import com.omniverselabs.aura_launcher.data.CalendarEventItem
import com.omniverselabs.aura_launcher.data.CanvasShape
import com.omniverselabs.aura_launcher.data.DeviceCalendarInfo
import com.omniverselabs.aura_launcher.data.IconPackInfo
import com.omniverselabs.aura_launcher.data.LauncherConfig
import com.omniverselabs.aura_launcher.data.MediaPlayerState
import com.omniverselabs.aura_launcher.data.PulseSignalState
import com.omniverselabs.aura_launcher.data.SystemTogglesState
import com.omniverselabs.aura_launcher.data.ConnectivitySignalState
import com.omniverselabs.aura_launcher.data.TiltOffset
import com.omniverselabs.aura_launcher.data.WeatherState
import com.omniverselabs.aura_launcher.ui.components.GyroBallsOverlay
import com.omniverselabs.aura_launcher.ui.components.ProceduralWallpaperCanvas
import com.omniverselabs.aura_launcher.ui.theme.AuraSpacing
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun HomePagerScreen(
    isLoading: Boolean = false,
    config: LauncherConfig,
    installedIconPacks: List<IconPackInfo>,
    allApps: List<AppEntry>,
    appsByPackage: Map<String, AppEntry>,
    weather: WeatherState?,
    connectivityState: ConnectivitySignalState,
    events: List<CalendarEventItem>,
    deviceCalendars: List<DeviceCalendarInfo>,
    hasCalendarPermission: Boolean,
    mediaState: MediaPlayerState,
    toggles: SystemTogglesState,
    contextState: AuraContextState,
    pulseState: PulseSignalState,
    tiltOffset: TiltOffset,
    unlockTrigger: Int,
    focusTimerSeconds: Int,
    focusTimerRunning: Boolean,
    duolingoWidgetView: AppWidgetHostView?,
    isDrawerOpen: Boolean,
    isSetupOpen: Boolean,
    permissions: PermissionStatusSnapshot,
    onSetDrawerOpen: (Boolean) -> Unit,
    onSetSetupOpen: (Boolean) -> Unit,
    onTouchDownSensorGate: () -> Unit,
    onTouchReleaseSensorGate: () -> Unit,
    onSwipeDownLeftCenter: () -> Unit,
    onSwipeDownRight: () -> Unit,
    onDoubleTapEmpty: () -> Unit,
    onLaunchApp: (String, Rect?, View?) -> Unit,
    onAppInfo: (String) -> Unit,
    onUninstallApp: (String) -> Unit = {},
    onRemoveGridItem: (String) -> Unit = {},
    onAddAppToGrid: (String) -> Unit = {},
    onToggleManualDrivingMode: () -> Unit = {},
    smartHomeState: com.omniverselabs.aura_launcher.data.SmartHomeState = com.omniverselabs.aura_launcher.data.SmartHomeState(),
    onSmartToggleDevice: (String) -> Unit = {},
    onSmartToggleRoomLights: (String) -> Unit = {},
    onSmartSetBrightness: (String, Int) -> Unit = { _, _ -> },
    onSmartSetColorTemp: (String, Int) -> Unit = { _, _ -> },
    onSmartSetColor: (String, Int?) -> Unit = { _, _ -> },
    onSmartSetSleepTimer: (String, Int?) -> Unit = { _, _ -> },
    onSmartAdjustThermostat: (String, Int) -> Unit = { _, _ -> },
    onSmartApplyScene: (com.omniverselabs.aura_launcher.data.SmartLightScene, String?) -> Unit = { _, _ -> },
    onSmartAllLightsOff: () -> Unit = {},
    onSmartOpenGoogleHome: () -> Unit = {},
    onSmartRefreshSmartThings: () -> Unit = {},
    healthState: com.omniverselabs.aura_launcher.data.HealthSnapshot = com.omniverselabs.aura_launcher.data.HealthSnapshot(),
    onHealthRequestPermissions: () -> Unit = {},
    onHealthRefresh: () -> Unit = {},
    onHealthOpenGoogleFit: () -> Unit = {},
    onHealthAddWater: (Int) -> Unit = {},
    onHealthAddWaterMl: (Int, String) -> Unit = { _, _ -> },
    onHealthUndoWater: () -> Unit = {},
    onHealthSetWaterGoalMl: (Int) -> Unit = {},
    onHealthSaveDrinkable: (com.omniverselabs.aura_launcher.data.DrinkableItem) -> Unit = {},
    onHealthDeleteDrinkable: (String) -> Unit = {},
    onHealthSetHydrationUnit: (com.omniverselabs.aura_launcher.data.HydrationUnit) -> Unit = {},
    onHealthSetWaterGoal: (Int) -> Unit = {},
    onHealthSetReminderMinutes: (Int) -> Unit = {},
    onHealthSetStepGoal: (Long) -> Unit = {},
    onHealthSetMoveMinutesGoal: (Int) -> Unit = {},
    onLaunchGoogle: () -> Unit,
    onLaunchGemini: () -> Unit,
    onLaunchQrPay: () -> Unit,
    onParkingTap: () -> Unit,
    onClearParking: () -> Unit = {},
    onToggleMediaPlayPause: () -> Unit,
    onOpenMediaApp: () -> Unit,
    onPreviousMedia: () -> Unit,
    onNextMedia: () -> Unit,
    onSelectSoundMode: (com.omniverselabs.aura_launcher.data.SoundRingerMode) -> Unit,
    onToggleFlashlight: () -> Unit,
    onSetTorchStrength: (Int) -> Unit = {},
    onUpdateQuickNote: (String) -> Unit = {},
    onToggleRotation: () -> Unit,
    onBatteryTap: () -> Unit,
    onStartFocusTimer: (Int) -> Unit,
    onToggleFocusTimer: () -> Unit,
    onResetFocusTimer: () -> Unit,
    onExecuteShape: (CanvasShape) -> Unit,
    shapeActionLabel: (CanvasShape) -> String,
    onIconSwipeUp: (String) -> Unit,
    onSwapGridItems: (String, String) -> Unit,
    onSwapMediaDuolingo: () -> Unit,
    onDateTap: () -> Unit,
    onNewEventTap: () -> Unit,
    onEventTap: (Long) -> Unit,
    onSyncCalendar: () -> Unit = {},
    onToggleCalendarVisibility: (Long) -> Unit,
    onRequestDefaultHome: () -> Unit,
    onRequestCalendar: () -> Unit,
    onRequestLocation: () -> Unit,
    onRequestNotificationAccess: () -> Unit,
    onRequestDndAccess: () -> Unit,
    onRequestWriteSettings: () -> Unit,
    onRequestAccessibility: () -> Unit,
    onPickDuolingoWidget: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onUnlockHiddenVault: ((Boolean) -> Unit) -> Unit,
    onUpdateConfig: ((LauncherConfig) -> LauncherConfig) -> Unit,
    onResetGridOrder: () -> Unit
) {
    val reelContext = androidx.compose.ui.platform.LocalContext.current
    val reelObserver = remember { com.omniverselabs.aura_launcher.data.ReelLibraryObserver(reelContext) }
    androidx.compose.runtime.DisposableEffect(reelObserver) {
        reelObserver.start()
        onDispose { reelObserver.stop() }
    }
    val isReelInstalled by reelObserver.isReelInstalled.collectAsState()

    val visiblePages = remember(
        config.homePageOrder,
        config.smartHomePageEnabled,
        config.calendarPageEnabled,
        config.mediaPageEnabled,
        config.healthPageEnabled,
        config.customPages,
        isReelInstalled
    ) {
        val customById = config.customPages.associateBy { it.id }
        val validIds = LauncherConfig.DEFAULT_PAGE_ORDER + config.customPages.map { it.id }
        val normalized = (config.homePageOrder.filter { it in validIds } +
            validIds.filterNot { it in config.homePageOrder }).distinct()
        val base = normalized.filter { pageId ->
            when (pageId) {
                "HOME" -> true
                "HOME_CONTROL" -> config.smartHomePageEnabled
                "CALENDAR" -> config.calendarPageEnabled
                "MEDIA" -> config.mediaPageEnabled
                "HEALTH" -> config.healthPageEnabled
                else -> customById[pageId]?.enabled == true
            }
        }
        if (isReelInstalled && "TV_MOVIES" !in base) base + "TV_MOVIES" else base
    }
    val homePageIndex = visiblePages.indexOf("HOME").coerceAtLeast(0)
    val agendaPageIndex = visiblePages.indexOf("CALENDAR")
    val healthPageIndex = visiblePages.indexOf("HEALTH")
    val horizontalPageCount = visiblePages.size.coerceAtLeast(1)
    val horizontalPagerState = rememberPagerState(
        initialPage = homePageIndex,
        pageCount = { horizontalPageCount }
    )
    LaunchedEffect(visiblePages) {
        val target = visiblePages.indexOf("HOME").coerceAtLeast(0)
        if (horizontalPagerState.currentPage >= visiblePages.size) {
            horizontalPagerState.scrollToPage(target)
        }
    }
    val verticalPagerState = rememberPagerState(pageCount = { 2 })
    val scope = rememberCoroutineScope()
    val density = androidx.compose.ui.platform.LocalDensity.current
    val autoScrollEdgePx = with(density) { 96.dp.toPx() }
    var draggingDrawerApp by remember { mutableStateOf<AppEntry?>(null) }
    var drawerDragPos by remember { mutableStateOf<androidx.compose.ui.geometry.Offset?>(null) }
    var hasAutoScrolledToHome by remember { mutableStateOf(false) }
    var homeGridBoundsInRoot by remember { mutableStateOf(Rect.Zero) }
    var lastPressX by remember { mutableFloatStateOf(0f) }
    var gestureStartedOnHome by remember { mutableStateOf(false) }
    var screenWidthPx by remember { mutableIntStateOf(1080) }
    var lastShadeTriggerMs by remember { mutableLongStateOf(0L) }

    val topSwipeDownShadeConnection = remember(verticalPagerState) {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: androidx.compose.ui.geometry.Offset,
                available: androidx.compose.ui.geometry.Offset,
                source: NestedScrollSource
            ): androidx.compose.ui.geometry.Offset {
                if (source == NestedScrollSource.UserInput &&
                    gestureStartedOnHome &&
                    verticalPagerState.currentPage == 0 &&
                    verticalPagerState.currentPageOffsetFraction == 0f &&
                    available.y > 28f
                ) {
                    val now = System.currentTimeMillis()
                    if (now - lastShadeTriggerMs > 600L) {
                        lastShadeTriggerMs = now
                        gestureStartedOnHome = false
                        if (lastPressX < screenWidthPx * 0.35f) {
                            onSwipeDownRight()
                        } else {
                            onSwipeDownLeftCenter()
                        }
                    }
                    return available
                }
                return androidx.compose.ui.geometry.Offset.Zero
            }
        }
    }

    val keyboardController = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current

    // Keep external Back-button state synced with VerticalPager & dismiss search keyboard on close
    LaunchedEffect(verticalPagerState.currentPage) {
        val drawerActive = verticalPagerState.currentPage == 1
        onSetDrawerOpen(drawerActive)
        if (!drawerActive) {
            focusManager.clearFocus(force = true)
            keyboardController?.hide()
        }
    }
    LaunchedEffect(isDrawerOpen) {
        val target = if (isDrawerOpen) 1 else 0
        if (!isDrawerOpen) {
            focusManager.clearFocus(force = true)
            keyboardController?.hide()
        }
        if (verticalPagerState.currentPage != target) {
            verticalPagerState.animateScrollToPage(target)
        }
    }

    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    var isResumed by remember { mutableStateOf(true) }
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            when (event) {
                androidx.lifecycle.Lifecycle.Event.ON_RESUME -> isResumed = true
                androidx.lifecycle.Lifecycle.Event.ON_PAUSE -> isResumed = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val isBackgroundVisible = isResumed && !isSetupOpen && verticalPagerState.currentPage == 0
    val isHomePageVisible = isBackgroundVisible && horizontalPagerState.currentPage == homePageIndex

    // Continuous scrim alpha driven smoothly by both horizontal & vertical scroll progress
    val hDistFromHome = kotlin.math.abs((horizontalPagerState.currentPage + horizontalPagerState.currentPageOffsetFraction) - homePageIndex).coerceIn(0f, 1f)
    val vProgress = (verticalPagerState.currentPage + verticalPagerState.currentPageOffsetFraction).coerceIn(0f, 1f)
    val scrimAlpha = maxOf(hDistFromHome * 0.28f, vProgress * config.drawerBackdropAlpha)
    var gridObstacles by remember { mutableStateOf<List<Rect>>(emptyList()) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { screenWidthPx = it.width }
            // Gate tilt sensors strictly behind ACTION_DOWN / UP / CANCEL
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        when (event.type) {
                            PointerEventType.Press -> {
                                lastPressX = event.changes.firstOrNull()?.position?.x ?: 0f
                                gestureStartedOnHome = verticalPagerState.currentPage == 0 &&
                                    verticalPagerState.currentPageOffsetFraction == 0f &&
                                    !isDrawerOpen
                                onTouchDownSensorGate()
                            }
                            PointerEventType.Release -> {
                                if (event.changes.none { it.pressed }) {
                                    gestureStartedOnHome = false
                                    onTouchReleaseSensorGate()
                                }
                            }
                        }
                    }
                }
            }
    ) {
        val albumTintColor by androidx.compose.runtime.produceState<androidx.compose.ui.graphics.Color?>(
            initialValue = null,
            key1 = mediaState.albumArt,
            key2 = mediaState.isPlaying
        ) {
            if (!mediaState.isPlaying || mediaState.albumArt == null) {
                value = null
                return@produceState
            }
            val art = mediaState.albumArt
            value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                runCatching {
                    val bmp = art.asAndroidBitmap()
                    var r = 0L; var g = 0L; var b = 0L; var c = 0
                    val sx = (bmp.width / 8).coerceAtLeast(1)
                    val sy = (bmp.height / 8).coerceAtLeast(1)
                    for (y in 0 until bmp.height step sy) {
                        for (x in 0 until bmp.width step sx) {
                            val px = bmp.getPixel(x, y)
                            r += android.graphics.Color.red(px)
                            g += android.graphics.Color.green(px)
                            b += android.graphics.Color.blue(px)
                            c++
                        }
                    }
                    if (c == 0) null else androidx.compose.ui.graphics.Color(
                        red = ((r / c) / 255f * 0.65f).coerceIn(0.06f, 0.55f),
                        green = ((g / c) / 255f * 0.65f).coerceIn(0.06f, 0.55f),
                        blue = ((b / c) / 255f * 0.65f).coerceIn(0.08f, 0.58f)
                    )
                }.getOrNull()
            }
        }

        when (config.wallpaperMode) {
            AuraWallpaperMode.SYSTEM -> Unit
            AuraWallpaperMode.PROCEDURAL -> {
                ProceduralWallpaperCanvas(
                    isAudioPlaying = mediaState.isPlaying,
                    colorOption = config.proceduralColor,
                    isVisible = isBackgroundVisible,
                    albumTintColor = albumTintColor,
                    weatherCode = weather?.weatherCode,
                    isBatterySaver = toggles.isBatterySaver,
                    modifier = Modifier.graphicsLayer {
                        translationX = tiltOffset.xDeg * 0.15f
                        translationY = tiltOffset.yDeg * 0.15f
                    }
                )
            }
            AuraWallpaperMode.CUSTOM_IMAGE -> {
                val context = androidx.compose.ui.platform.LocalContext.current
                val customBmp by androidx.compose.runtime.produceState<androidx.compose.ui.graphics.ImageBitmap?>(
                    initialValue = null,
                    key1 = config.customWallpaperPath
                ) {
                    val path = config.customWallpaperPath
                    if (path.isNullOrBlank()) {
                        value = null
                        return@produceState
                    }
                    value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        runCatching {
                            val dm = context.resources.displayMetrics
                            val opts = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                            android.graphics.BitmapFactory.decodeFile(path, opts)
                            var sample = 1
                            val targetW = dm.widthPixels.coerceAtLeast(720)
                            val targetH = dm.heightPixels.coerceAtLeast(1280)
                            while ((opts.outWidth / sample) > targetW * 2 || (opts.outHeight / sample) > targetH * 2) {
                                sample *= 2
                            }
                            val decodeOpts = android.graphics.BitmapFactory.Options().apply { inSampleSize = sample }
                            android.graphics.BitmapFactory.decodeFile(path, decodeOpts)?.asImageBitmap()
                        }.getOrNull()
                    }
                }
                customBmp?.let { bmp ->
                    androidx.compose.foundation.Image(
                        bitmap = bmp,
                        contentDescription = null,
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        if (config.gyroBallsEnabled && !toggles.isBatterySaver) {
            GyroBallsOverlay(
                colorOption = config.gyroBallsColor,
                obstacles = gridObstacles,
                isVisible = isBackgroundVisible,
                modifier = Modifier.graphicsLayer {
                    translationX = tiltOffset.xDeg * 0.35f
                    translationY = tiltOffset.yDeg * 0.35f
                }
            )
        }

        if (scrimAlpha > 0.01f) {
            // Soft per-page wallpaper tint/blur for non-Home pages (#14)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(androidx.compose.material3.MaterialTheme.colorScheme.surface.copy(alpha = (scrimAlpha * 1.15f).coerceAtMost(0.75f)))
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                // Swipe down at top of Hero/Agenda triggers Notifications or Quick Settings
                // Never trigger while the App Drawer is open or animating back to Home
                .pointerInput(verticalPagerState.currentPage, isDrawerOpen) {
                    if (verticalPagerState.currentPage == 0 && !isDrawerOpen) {
                        var totalDragY = 0f
                        var startX = 0f
                        detectVerticalDragGestures(
                            onDragStart = { offset ->
                                totalDragY = 0f
                                startX = offset.x
                            },
                            onVerticalDrag = { _, dragAmount ->
                                if (dragAmount > 0f &&
                                    verticalPagerState.currentPage == 0 &&
                                    verticalPagerState.currentPageOffsetFraction == 0f
                                ) {
                                    totalDragY += dragAmount
                                }
                            },
                            onDragEnd = {
                                if (gestureStartedOnHome &&
                                    totalDragY > 110f &&
                                    verticalPagerState.currentPage == 0 &&
                                    verticalPagerState.currentPageOffsetFraction == 0f &&
                                    !isDrawerOpen
                                ) {
                                    gestureStartedOnHome = false
                                    // Left third -> Quick Settings; Center & Right -> Notifications
                                    if (startX < size.width * 0.35f) onSwipeDownRight()
                                    else onSwipeDownLeftCenter()
                                }
                            }
                        )
                    }
                }
        ) {
            val contentAlpha by androidx.compose.animation.core.animateFloatAsState(
                targetValue = if (isLoading) 0f else 1f,
                animationSpec = androidx.compose.animation.core.tween(240),
                label = "home_content_alpha"
            )
            val pageAccentColor = androidx.compose.material3.MaterialTheme.colorScheme.primary
            val statusBarAlpha = (hDistFromHome * (1f - vProgress)).coerceIn(0f, 1f)
            androidx.compose.foundation.layout.BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = contentAlpha }
            ) {
            val sharedGridMetrics = com.omniverselabs.aura_launcher.ui.components.rememberAuraGridMetrics(
                availableWidth = maxWidth - (com.omniverselabs.aura_launcher.ui.components.AuraGridMetrics.HORIZONTAL_PADDING * 2),
                availableHeight = maxHeight - com.omniverselabs.aura_launcher.ui.components.AuraGridMetrics.TOP_BAR_OFFSET - com.omniverselabs.aura_launcher.ui.components.AuraGridMetrics.BOTTOM_PADDING
            )
            androidx.compose.runtime.CompositionLocalProvider(
                com.omniverselabs.aura_launcher.ui.components.LocalAuraGridMetrics provides sharedGridMetrics
            ) {
            HorizontalPager(
                state = horizontalPagerState,
                beyondViewportPageCount = 1,
                userScrollEnabled = !isLoading && verticalPagerState.currentPage == 0,
                modifier = Modifier.fillMaxSize()
            ) { hPage ->
                // Continuous flat single-canvas scroll — no scale/alpha/offset jump between pages
                Box(modifier = Modifier.fillMaxSize()) {
                    when (visiblePages.getOrNull(hPage)) {
                        "HOME_CONTROL" -> {
                            SmartHomePage(
                                modifier = Modifier.padding(top = 52.dp),
                            state = smartHomeState,
                            favoriteDeviceIds = config.favoriteSmartDeviceIds,
                            hiddenDeviceIds = config.hiddenSmartDeviceIds,
                            collapsedRoomIds = config.collapsedRoomIds,
                            onToggleDevice = onSmartToggleDevice,
                            onToggleRoomLights = onSmartToggleRoomLights,
                            onSetBrightness = onSmartSetBrightness,
                            onSetColorTemp = onSmartSetColorTemp,
                            onSetColor = onSmartSetColor,
                            onSetSleepTimer = onSmartSetSleepTimer,
                            onAdjustThermostat = onSmartAdjustThermostat,
                            onApplyScene = onSmartApplyScene,
                            onAllLightsOff = onSmartAllLightsOff,
                            onToggleFavorite = { devId ->
                                onUpdateConfig { cfg ->
                                    val next = if (devId in cfg.favoriteSmartDeviceIds) {
                                        cfg.favoriteSmartDeviceIds - devId
                                    } else {
                                        cfg.favoriteSmartDeviceIds + devId
                                    }
                                    cfg.copy(favoriteSmartDeviceIds = next)
                                }
                            },
                            onToggleCollapsedRoom = { roomId ->
                                onUpdateConfig { cfg ->
                                    val next = if (roomId in cfg.collapsedRoomIds) {
                                        cfg.collapsedRoomIds - roomId
                                    } else {
                                        cfg.collapsedRoomIds + roomId
                                    }
                                    cfg.copy(collapsedRoomIds = next)
                                }
                            },
                            onOpenGoogleHome = onSmartOpenGoogleHome,
                            onLongPressEmpty = { onSetSetupOpen(true) },
                            accentColor = pageAccentColor
                        )
                        }
                        "HOME" -> {
                        // Continuous Vertical Canvas: Hero (0) <-> All Apps (1)
                        VerticalPager(
                            state = verticalPagerState,
                            userScrollEnabled = draggingDrawerApp == null,
                            flingBehavior = PagerDefaults.flingBehavior(
                                state = verticalPagerState,
                                snapPositionalThreshold = 0.18f
                            ),
                            modifier = Modifier
                                .fillMaxSize()
                                .nestedScroll(topSwipeDownShadeConnection)
                        ) { vPage ->
                            val vOffset = (verticalPagerState.currentPage - vPage) + verticalPagerState.currentPageOffsetFraction
                            val vScale = 1f - (abs(vOffset) * 0.04f).coerceIn(0f, 0.06f)

                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        scaleX = vScale
                                        scaleY = vScale
                                        alpha = (1f - abs(vOffset) * 0.45f).coerceIn(0.35f, 1f)
                                    }
                            ) {
                                if (vPage == 0) {
                                    HeroPage(
                                        config = config,
                                        allApps = allApps,
                                        appsByPackage = appsByPackage,
                                        weather = weather,
                                        connectivityState = connectivityState,
                                        healthState = healthState,
                                        onAddWater = onHealthAddWater,
                                        notificationIcons = pulseState.activeIcons,
                                        onOpenNotifications = onSwipeDownLeftCenter,
                                        nextEvent = events.firstOrNull { !it.allDay && it.startMillis > System.currentTimeMillis() },
                                        upcomingEvents = events,
                                        mediaState = mediaState,
                                        toggles = toggles,
                                        contextState = contextState,
                                        tiltOffset = tiltOffset,
                                        unlockTrigger = unlockTrigger,
                                        focusTimerSeconds = focusTimerSeconds,
                                        focusTimerRunning = focusTimerRunning,
                                        duolingoWidgetView = duolingoWidgetView,
                                        onOpenAgenda = {
                                            if (agendaPageIndex >= 0) {
                                                scope.launch { horizontalPagerState.animateScrollToPage(agendaPageIndex) }
                                            } else {
                                                onDateTap()
                                            }
                                        },
                                        onLaunchApp = onLaunchApp,
                                        onLaunchGoogle = onLaunchGoogle,
                                        onLaunchGemini = onLaunchGemini,
                                        onLaunchQrPay = onLaunchQrPay,
                                        onParkingTap = onParkingTap,
                    onClearParking = onClearParking,
                    isAndroidAutoActive = config.manualDrivingMode || (config.androidAutoDrivingModeEnabled && pulseState.isAndroidAutoActive),
                    isManualDrivingMode = config.manualDrivingMode,
                    isVisible = isHomePageVisible,
                    onOpenDrawer = { scope.launch { verticalPagerState.animateScrollToPage(1) } },
                    onAppInfo = onAppInfo,
                    onUninstallApp = onUninstallApp,
                    onRemoveGridItem = onRemoveGridItem,
                    onToggleManualDrivingMode = onToggleManualDrivingMode,
                    onGridBoundsChanged = { homeGridBoundsInRoot = it },
                    externalDragPos = if (draggingDrawerApp != null && verticalPagerState.currentPage == 0) drawerDragPos else null,
                                        onToggleMediaPlayPause = onToggleMediaPlayPause,
                                        onOpenMediaApp = onOpenMediaApp,
                                        onPreviousMedia = onPreviousMedia,
                                        onNextMedia = onNextMedia,
                                        onSelectSoundMode = onSelectSoundMode,
                                        onToggleFlashlight = onToggleFlashlight,
                                        onSetTorchStrength = onSetTorchStrength,
                                        onUpdateQuickNote = onUpdateQuickNote,
                                        onToggleRotation = onToggleRotation,
                                        onBatteryTap = onBatteryTap,
                                        onPickDuolingoWidget = onPickDuolingoWidget,
                                        onStartFocusTimer = onStartFocusTimer,
                                        onToggleFocusTimer = onToggleFocusTimer,
                                        onResetFocusTimer = onResetFocusTimer,
                                        onExecuteShape = onExecuteShape,
                                        shapeActionLabel = shapeActionLabel,
                                        onIconSwipeUp = onIconSwipeUp,
                                        onSwapGridItems = onSwapGridItems,
                                        onSwapMediaDuolingo = onSwapMediaDuolingo,
                                        onDoubleTapEmpty = onDoubleTapEmpty,
                                        onLongPressEmpty = { onSetSetupOpen(true) },
                                        onUpdateObstacles = { gridObstacles = it }
                                    )
                                } else {
                                    AppDrawerSheet(
                                        allApps = allApps,
                                        categories = config.categories,
                                        hiddenPackages = config.hiddenPackages,
                                        customCategories = config.customAppCategories,
                                        useMinimalOPack = config.useMinimalOPack && config.selectedIconPackPackage == null,
                                        drawerViewMode = config.drawerViewMode,
                                        expandedCategoryIds = config.expandedDrawerCategoryIds,
                                        onToggleCategoryExpanded = { catId ->
                                            onUpdateConfig { cfg ->
                                                val next = if (catId in cfg.expandedDrawerCategoryIds) {
                                                    cfg.expandedDrawerCategoryIds - catId
                                                } else {
                                                    cfg.expandedDrawerCategoryIds + catId
                                                }
                                                cfg.copy(expandedDrawerCategoryIds = next)
                                            }
                                        },
                                        onSetDrawerViewMode = { mode ->
                                            onUpdateConfig { it.copy(drawerViewMode = mode) }
                                        },
                                        onLaunchApp = { pkg ->
                                            onLaunchApp(pkg, null, null)
                                            scope.launch { verticalPagerState.animateScrollToPage(0) }
                                        },
                                        onAppInfo = onAppInfo,
                                        onAddToHome = onAddAppToGrid,
                                        onStartDrawerDrag = { app, rootPos ->
                                            draggingDrawerApp = app
                                            drawerDragPos = rootPos
                                            hasAutoScrolledToHome = false
                                        },
                                        onUpdateDrawerDrag = { rootPos ->
                                            drawerDragPos = rootPos
                                            if (!hasAutoScrolledToHome && rootPos.y < autoScrollEdgePx) {
                                                hasAutoScrolledToHome = true
                                                scope.launch { verticalPagerState.animateScrollToPage(0) }
                                            }
                                        },
                                        onEndDrawerDrag = {
                                            val app = draggingDrawerApp
                                            if (app != null && (hasAutoScrolledToHome || verticalPagerState.currentPage == 0)) {
                                                onAddAppToGrid(app.packageName)
                                            }
                                            draggingDrawerApp = null
                                            drawerDragPos = null
                                            hasAutoScrolledToHome = false
                                        },
                                        onChangeCategory = { pkg, catId ->
                                            onUpdateConfig { cfg ->
                                                cfg.copy(customAppCategories = cfg.customAppCategories + (pkg to catId))
                                            }
                                        },
                                        onSaveCategory = { category ->
                                            onUpdateConfig { cfg ->
                                                val exists = cfg.categories.any { it.id == category.id }
                                                val nextList = if (exists) {
                                                    cfg.categories.map { if (it.id == category.id) category else it }
                                                } else {
                                                    cfg.categories + category
                                                }
                                                cfg.copy(
                                                    categories = nextList,
                                                    deletedCategoryIds = cfg.deletedCategoryIds - category.id
                                                )
                                            }
                                        },
                                        onDeleteCategory = { catId ->
                                            onUpdateConfig { cfg ->
                                                cfg.copy(
                                                    categories = cfg.categories.filterNot { it.id == catId },
                                                    deletedCategoryIds = cfg.deletedCategoryIds + catId,
                                                    customAppCategories = cfg.customAppCategories.filterValues { it != catId }
                                                )
                                            }
                                        },
                                        onToggleHidden = { pkg ->
                                            onUpdateConfig { cfg ->
                                                val next = if (pkg in cfg.hiddenPackages) cfg.hiddenPackages - pkg else cfg.hiddenPackages + pkg
                                                cfg.copy(hiddenPackages = next)
                                            }
                                        },
                                        onUnlockHiddenVault = onUnlockHiddenVault,
                                        onLaunchGoogleSearch = onLaunchGoogle,
                                        onClose = { scope.launch { verticalPagerState.animateScrollToPage(0) } }
                                    )
                                }
                            }
                        }
                        }
                        "CALENDAR" -> {
                        val isLightSurface = androidx.compose.material3.MaterialTheme.colorScheme.surface.luminance() > 0.5f
                        AgendaPage(
                            modifier = Modifier.padding(top = 52.dp),
                            events = events,
                            deviceCalendars = deviceCalendars,
                            hiddenCalendarIds = config.hiddenCalendarIds,
                            calendarIconKeys = config.calendarIconKeys,
                            calendarColorOverrides = config.calendarColorOverrides,
                            hasCalendarPermission = hasCalendarPermission,
                            isVisible = horizontalPagerState.currentPage == agendaPageIndex,
                            idleAnimationsEnabled = !toggles.isBatterySaver && config.idleAnimationsEnabled,
                            accentColor = pageAccentColor,
                            cornerRadiusDp = config.cardCornerRadiusDp,
                            onDateTap = onDateTap,
                            onNewEventTap = onNewEventTap,
                            onEventTap = onEventTap,
                            onSyncNow = onSyncCalendar,
                            onToggleCalendarVisibility = onToggleCalendarVisibility,
                            onSetCalendarIcon = { calId, iconKey ->
                                onUpdateConfig { cfg ->
                                    val next = if (iconKey.isNullOrBlank()) {
                                        cfg.calendarIconKeys - calId.toString()
                                    } else {
                                        cfg.calendarIconKeys + (calId.toString() to iconKey)
                                    }
                                    cfg.copy(calendarIconKeys = next)
                                }
                            },
                            onSetCalendarColor = { calId, colorArgb ->
                                onUpdateConfig { cfg ->
                                    val next = if (colorArgb == null) {
                                        cfg.calendarColorOverrides - calId.toString()
                                    } else {
                                        cfg.calendarColorOverrides + (calId.toString() to colorArgb)
                                    }
                                    cfg.copy(calendarColorOverrides = next)
                                }
                            },
                            onRequestCalendarPermission = onRequestCalendar,
                            onLongPressEmpty = { onSetSetupOpen(true) }
                        )
                        }
                        "MEDIA" -> {
                            MediaHubPage(
                                modifier = Modifier.padding(top = 52.dp),
                                mediaState = mediaState,
                                toggles = toggles,
                                allApps = allApps,
                                hiddenPackages = config.hiddenMediaAppPackages,
                                mediaAppOrder = config.mediaAppOrder,
                                onSetMediaAppOrder = { order ->
                                    onUpdateConfig { it.copy(mediaAppOrder = order) }
                                },
                                useMinimalOPack = config.useMinimalOPack && config.selectedIconPackPackage == null,
                                showIconLabels = config.showHomeIconLabels,
                                isVisible = isBackgroundVisible && horizontalPagerState.currentPage == visiblePages.indexOf("MEDIA"),
                                idleAnimationsEnabled = !toggles.isBatterySaver && config.idleAnimationsEnabled,
                                accentColor = pageAccentColor,
                                onTogglePlayPause = onToggleMediaPlayPause,
                                onPrevious = onPreviousMedia,
                                onNext = onNextMedia,
                                onOpenMediaApp = onOpenMediaApp,
                                onLaunchApp = { pkg -> onLaunchApp(pkg, null, null) },
                                onToggleAppHidden = { pkg ->
                                    onUpdateConfig { cfg ->
                                        val next = if (pkg in cfg.hiddenMediaAppPackages) {
                                            cfg.hiddenMediaAppPackages - pkg
                                        } else {
                                            cfg.hiddenMediaAppPackages + pkg
                                        }
                                        cfg.copy(hiddenMediaAppPackages = next)
                                    }
                                },
                                onLongPressEmpty = { onSetSetupOpen(true) }
                            )
                        }
                        "HEALTH" -> {
                            HealthActivityPage(
                                modifier = Modifier.padding(top = 52.dp),
                                state = healthState,
                                isVisible = isBackgroundVisible && horizontalPagerState.currentPage == healthPageIndex,
                                idleAnimationsEnabled = !toggles.isBatterySaver && config.idleAnimationsEnabled,
                                onRequestPermissions = onHealthRequestPermissions,
                                onRefresh = onHealthRefresh,
                                onOpenGoogleFit = onHealthOpenGoogleFit,
                                onAddWater = onHealthAddWater,
                                onAddWaterMl = onHealthAddWaterMl,
                                onUndoWater = onHealthUndoWater,
                                onSetWaterGoalMl = onHealthSetWaterGoalMl,
                                onSaveDrinkable = onHealthSaveDrinkable,
                                onDeleteDrinkable = onHealthDeleteDrinkable,
                                onSetHydrationUnit = onHealthSetHydrationUnit,
                                onSetWaterGoal = onHealthSetWaterGoal,
                                onSetReminderMinutes = onHealthSetReminderMinutes,
                                onSetStepGoal = onHealthSetStepGoal,
                                onSetMoveMinutesGoal = onHealthSetMoveMinutesGoal,
                                onLongPressEmpty = { onSetSetupOpen(true) },
                                accentColor = pageAccentColor
                            )
                        }
                        "TV_MOVIES" -> {
                            TvMoviesPage(
                                observer = reelObserver,
                                modifier = Modifier.padding(top = 52.dp)
                            )
                        }
                        else -> {
                            val pageId = visiblePages.getOrNull(hPage)
                            val customPage = if (pageId != null && pageId.startsWith("CUSTOM:")) {
                                config.customPages.firstOrNull { it.id == pageId }
                            } else null
                            if (customPage != null) {
                                CustomGridPage(
                                    modifier = Modifier.padding(top = 52.dp),
                                    page = customPage,
                                    allApps = allApps,
                                    appsByPackage = appsByPackage,
                                    useMinimalOPack = config.useMinimalOPack && config.selectedIconPackPackage == null,
                                    showIconLabels = config.showHomeIconLabels,
                                    lockHomeLayout = config.lockHomeLayout,
                                    onLaunchApp = onLaunchApp,
                                    onAppInfo = onAppInfo,
                                    onSetCell = { r, c, pkg ->
                                        onUpdateConfig { cfg ->
                                            val updated = cfg.customPages.map { cp ->
                                                if (cp.id != customPage.id) cp
                                                else {
                                                    val nextCells = if (pkg == null) cp.cells - "$r,$c"
                                                    else cp.cells + ("$r,$c" to pkg)
                                                    cp.copy(cells = nextCells)
                                                }
                                            }
                                            cfg.copy(customPages = updated)
                                        }
                                    },
                                    onMoveCell = { fromKey, toKey ->
                                        onUpdateConfig { cfg ->
                                            val updated = cfg.customPages.map { cp ->
                                                if (cp.id != customPage.id) cp
                                                else {
                                                    val mutable = cp.cells.toMutableMap()
                                                    val srcPkg = mutable.remove(fromKey)
                                                    if (srcPkg != null) {
                                                        val dstPkg = mutable.remove(toKey)
                                                        mutable[toKey] = srcPkg
                                                        if (dstPkg != null) mutable[fromKey] = dstPkg
                                                    }
                                                    cp.copy(cells = mutable)
                                                }
                                            }
                                            cfg.copy(customPages = updated)
                                        }
                                    },
                                    onLongPressEmpty = { onSetSetupOpen(true) }
                                )
                            }
                        }
                    }
                }
            }
            }
            if (statusBarAlpha > 0.01f) {
                com.omniverselabs.aura_launcher.ui.components.AuraStatusHeaderBar(
                    toggles = toggles,
                    connectivity = connectivityState,
                    use24HourClock = config.use24HourClock,
                    hasCardContainer = config.showHeroHeaderCard,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .graphicsLayer { alpha = statusBarAlpha }
                )
            }
            }

            // Floating ghost icon overlay while dragging from App Drawer to Home
            val draggedApp = draggingDrawerApp
            val draggedPos = drawerDragPos
            if (draggedApp != null && draggedPos != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(90f)
                ) {
                    com.omniverselabs.aura_launcher.ui.theme.AppCircleIcon(
                        packageName = draggedApp.packageName,
                        label = draggedApp.label,
                        bitmap = draggedApp.iconBitmap,
                        packBitmap = draggedApp.packIconBitmap,
                        useMinimalOPack = config.useMinimalOPack && config.selectedIconPackPackage == null,
                        fallbackColor = draggedApp.fallbackPastel,
                        size = 64.dp,
                        modifier = Modifier
                            .offset {
                                androidx.compose.ui.unit.IntOffset(
                                    (draggedPos.x - with(density) { 32.dp.toPx() }).toInt(),
                                    (draggedPos.y - with(density) { 32.dp.toPx() }).toInt()
                                )
                            }
                            .graphicsLayer {
                                scaleX = 1.12f
                                scaleY = 1.12f
                                shadowElevation = 18f
                            }
                    )
                }
            }

            // #13 Dynamic Page Dot Indicator (fades in while scrolling, tap-to-jump)
            var showPageDots by remember { mutableStateOf(false) }
            LaunchedEffect(horizontalPagerState.isScrollInProgress, horizontalPagerState.currentPage) {
                if (visiblePages.size > 1 && verticalPagerState.currentPage == 0) {
                    showPageDots = true
                    if (!horizontalPagerState.isScrollInProgress) {
                        kotlinx.coroutines.delay(1400L)
                        showPageDots = false
                    }
                } else {
                    showPageDots = false
                }
            }
            val dotsContext = androidx.compose.ui.platform.LocalContext.current
            AnimatedVisibility(
                visible = showPageDots && visiblePages.size > 1 && verticalPagerState.currentPage == 0 && !isSetupOpen,
                enter = fadeIn(androidx.compose.animation.core.tween(180)),
                exit = fadeOut(androidx.compose.animation.core.tween(320)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp)
                    .zIndex(60f)
            ) {
                androidx.compose.foundation.layout.Row(
                    modifier = Modifier
                        .clip(androidx.compose.foundation.shape.CircleShape)
                        .background(androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.86f))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    visiblePages.forEachIndexed { idx, _ ->
                        val selected = horizontalPagerState.currentPage == idx
                        val dotWidth by androidx.compose.animation.core.animateDpAsState(
                            targetValue = if (selected) 20.dp else 6.dp,
                            animationSpec = com.omniverselabs.aura_launcher.ui.theme.AuraMotion.snappySpec(),
                            label = "page_dot_width"
                        )
                        Box(
                            modifier = Modifier
                                .size(width = dotWidth, height = 6.dp)
                                .clip(androidx.compose.foundation.shape.CircleShape)
                                .background(
                                    if (selected) androidx.compose.material3.MaterialTheme.colorScheme.primary
                                    else androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                )
                                .then(
                                    Modifier.pointerInput(idx) {
                                        detectTapGestures {
                                            com.omniverselabs.aura_launcher.ui.theme.AuraMotion.performDetent(
                                                dotsContext,
                                                com.omniverselabs.aura_launcher.ui.theme.DetentType.CLICK
                                            )
                                            scope.launch { horizontalPagerState.animateScrollToPage(idx) }
                                        }
                                    }
                                )
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = isSetupOpen,
                enter = slideInVertically(
                    animationSpec = com.omniverselabs.aura_launcher.ui.theme.AuraMotion.expressiveSpec()
                ) { it / 2 } + fadeIn(androidx.compose.animation.core.tween(220)) + androidx.compose.animation.scaleIn(
                    initialScale = 0.94f,
                    animationSpec = com.omniverselabs.aura_launcher.ui.theme.AuraMotion.expressiveSpec()
                ),
                exit = slideOutVertically(
                    animationSpec = com.omniverselabs.aura_launcher.ui.theme.AuraMotion.snappySpec()
                ) { it / 2 } + fadeOut(androidx.compose.animation.core.tween(180)) + androidx.compose.animation.scaleOut(
                    targetScale = 0.96f,
                    animationSpec = com.omniverselabs.aura_launcher.ui.theme.AuraMotion.snappySpec()
                )
            ) {
                SetupAndSettingsSheet(
                    config = config,
                    installedIconPacks = installedIconPacks,
                    allApps = allApps,
                    permissions = permissions,
                    smartHomeState = smartHomeState,
                    onSmartOpenGoogleHome = onSmartOpenGoogleHome,
                    onSmartRefreshSmartThings = onSmartRefreshSmartThings,
                    onRequestDefaultHome = onRequestDefaultHome,
                    onRequestCalendar = onRequestCalendar,
                    onRequestLocation = onRequestLocation,
                    onRequestNotificationAccess = onRequestNotificationAccess,
                    onRequestDndAccess = onRequestDndAccess,
                    onRequestWriteSettings = onRequestWriteSettings,
                    onRequestAccessibility = onRequestAccessibility,
                    onPickDuolingoWidget = onPickDuolingoWidget,
                    onExportBackup = onExportBackup,
                    onImportBackup = onImportBackup,
                    onUpdateConfig = onUpdateConfig,
                    onResetGridOrder = onResetGridOrder,
                    onClose = { onSetSetupOpen(false) }
                )
            }

            AnimatedVisibility(
                visible = isLoading,
                enter = fadeIn(),
                exit = fadeOut(animationSpec = androidx.compose.animation.core.tween(240))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0x55000000)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        androidx.compose.material3.CircularProgressIndicator(
                            modifier = Modifier.size(32.dp),
                            color = Color.White.copy(alpha = 0.88f),
                            strokeWidth = 2.dp
                        )
                        androidx.compose.material3.Text(
                            text = "AURA",
                            color = Color.White.copy(alpha = 0.72f),
                            fontSize = 12.sp,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                            letterSpacing = 4.sp
                        )
                    }
                }
            }
        }
    }
}
