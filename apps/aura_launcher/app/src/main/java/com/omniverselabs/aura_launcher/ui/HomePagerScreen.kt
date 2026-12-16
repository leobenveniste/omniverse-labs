package com.omniverselabs.aura_launcher.ui

import android.appwidget.AppWidgetHostView
import android.view.View
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import com.omniverselabs.aura_launcher.data.AppEntry
import com.omniverselabs.aura_launcher.data.AuraContextState
import com.omniverselabs.aura_launcher.data.CalendarEventItem
import com.omniverselabs.aura_launcher.data.CanvasShape
import com.omniverselabs.aura_launcher.data.LauncherConfig
import com.omniverselabs.aura_launcher.data.MediaPlayerState
import com.omniverselabs.aura_launcher.data.PulseSignalState
import com.omniverselabs.aura_launcher.data.SystemTogglesState
import com.omniverselabs.aura_launcher.data.TiltOffset
import com.omniverselabs.aura_launcher.data.WeatherState
import com.omniverselabs.aura_launcher.ui.components.HoldToScanQrOverlay
import com.omniverselabs.aura_launcher.ui.components.ProceduralWallpaperCanvas
import com.omniverselabs.aura_launcher.ui.components.PulseAmbientHorizon
import com.omniverselabs.aura_launcher.ui.theme.AuraSpacing
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun HomePagerScreen(
    config: LauncherConfig,
    allApps: List<AppEntry>,
    appsByPackage: Map<String, AppEntry>,
    weather: WeatherState?,
    events: List<CalendarEventItem>,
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
    isQrScannerOpen: Boolean,
    permissions: PermissionStatusSnapshot,
    onSetDrawerOpen: (Boolean) -> Unit,
    onSetSetupOpen: (Boolean) -> Unit,
    onSetQrScannerOpen: (Boolean) -> Unit,
    onTouchDownSensorGate: () -> Unit,
    onTouchReleaseSensorGate: () -> Unit,
    onSwipeDownLeftCenter: () -> Unit,
    onSwipeDownRight: () -> Unit,
    onDoubleTapEmpty: () -> Unit,
    onLaunchApp: (String, Rect?, View?) -> Unit,
    onAppInfo: (String) -> Unit,
    onLaunchGoogle: () -> Unit,
    onLaunchGemini: () -> Unit,
    onLaunchQrPay: () -> Unit,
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
    onDateTap: () -> Unit,
    onNewEventTap: () -> Unit,
    onEventTap: (Long) -> Unit,
    onRequestDefaultHome: () -> Unit,
    onRequestCalendar: () -> Unit,
    onRequestLocation: () -> Unit,
    onRequestBluetooth: () -> Unit,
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
    val horizontalPagerState = rememberPagerState(pageCount = { 2 })
    val verticalPagerState = rememberPagerState(pageCount = { 2 })
    val scope = rememberCoroutineScope()

    // Keep external Back-button state synced with VerticalPager
    LaunchedEffect(verticalPagerState.currentPage) {
        onSetDrawerOpen(verticalPagerState.currentPage == 1)
    }
    LaunchedEffect(isDrawerOpen) {
        val target = if (isDrawerOpen) 1 else 0
        if (verticalPagerState.currentPage != target) {
            verticalPagerState.animateScrollToPage(target)
        }
    }

    // Continuous scrim alpha driven smoothly by both horizontal & vertical scroll progress
    val hProgress = (horizontalPagerState.currentPage + horizontalPagerState.currentPageOffsetFraction).coerceIn(0f, 1f)
    val vProgress = (verticalPagerState.currentPage + verticalPagerState.currentPageOffsetFraction).coerceIn(0f, 1f)
    val scrimAlpha = maxOf(hProgress * 0.28f, vProgress * 0.62f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            // Gate tilt sensors strictly behind ACTION_DOWN / UP / CANCEL
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        when (event.type) {
                            PointerEventType.Press -> {
                                onTouchDownSensorGate()
                                if (event.changes.count { it.pressed } >= 2 &&
                                    event.changes.first().position.y < size.height * 0.35f
                                ) {
                                    onSetQrScannerOpen(true)
                                }
                            }
                            PointerEventType.Release -> {
                                if (event.changes.none { it.pressed }) {
                                    onTouchReleaseSensorGate()
                                }
                            }
                        }
                    }
                }
            }
    ) {
        if (config.generativeWallpaperEnabled) {
            ProceduralWallpaperCanvas(isAudioPlaying = mediaState.isPlaying)
        }

        if (scrimAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = scrimAlpha))
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                // Swipe down at top of Hero/Agenda triggers Notifications or Quick Settings
                .pointerInput(verticalPagerState.currentPage) {
                    if (verticalPagerState.currentPage == 0) {
                        var totalDragY = 0f
                        var startX = 0f
                        detectVerticalDragGestures(
                            onDragStart = { offset ->
                                totalDragY = 0f
                                startX = offset.x
                            },
                            onVerticalDrag = { _, dragAmount ->
                                if (dragAmount > 0f) totalDragY += dragAmount
                            },
                            onDragEnd = {
                                if (totalDragY > 110f) {
                                    if (startX > size.width * 0.62f) onSwipeDownRight()
                                    else onSwipeDownLeftCenter()
                                }
                            }
                        )
                    }
                }
        ) {
            // The "Pulse" Ambient Horizon (no red dots)
            PulseAmbientHorizon(
                urgency = pulseState.urgency,
                isTimerActive = focusTimerRunning,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = AuraSpacing.xxs)
            )

            HorizontalPager(
                state = horizontalPagerState,
                userScrollEnabled = verticalPagerState.currentPage == 0,
                modifier = Modifier.fillMaxSize()
            ) { hPage ->
                val hOffset = (horizontalPagerState.currentPage - hPage) + horizontalPagerState.currentPageOffsetFraction
                val hCompress = 1f - (abs(hOffset) * 0.035f).coerceIn(0f, 0.05f)

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = hCompress
                            scaleY = hCompress
                            translationX = hOffset * 24f
                        }
                ) {
                    if (hPage == 0) {
                        // Continuous Vertical Canvas: Hero (0) <-> All Apps (1)
                        VerticalPager(
                            state = verticalPagerState,
                            modifier = Modifier.fillMaxSize()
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
                                        nextEvent = events.firstOrNull(),
                                        mediaState = mediaState,
                                        toggles = toggles,
                                        contextState = contextState,
                                        tiltOffset = tiltOffset,
                                        unlockTrigger = unlockTrigger,
                                        focusTimerSeconds = focusTimerSeconds,
                                        focusTimerRunning = focusTimerRunning,
                                        duolingoWidgetView = duolingoWidgetView,
                                        onOpenAgenda = { scope.launch { horizontalPagerState.animateScrollToPage(1) } },
                                        onLaunchApp = onLaunchApp,
                                        onLaunchGoogle = onLaunchGoogle,
                                        onLaunchGemini = onLaunchGemini,
                                        onLaunchQrPay = onLaunchQrPay,
                                        onOpenQrScanner = { onSetQrScannerOpen(true) },
                                        onParkingTap = onParkingTap,
                                        onToggleMediaPlayPause = onToggleMediaPlayPause,
                                        onNextMedia = onNextMedia,
                                        onCycleSound = onCycleSound,
                                        onToggleFlashlight = onToggleFlashlight,
                                        onToggleRotation = onToggleRotation,
                                        onBatteryTap = onBatteryTap,
                                        onDuolingoTap = onDuolingoTap,
                                        onStartFocusTimer = onStartFocusTimer,
                                        onToggleFocusTimer = onToggleFocusTimer,
                                        onResetFocusTimer = onResetFocusTimer,
                                        onExecuteShape = onExecuteShape,
                                        shapeActionLabel = shapeActionLabel,
                                        onIconSwipeUp = onIconSwipeUp,
                                        onSwapGridItems = onSwapGridItems,
                                        onSwapMediaDuolingo = onSwapMediaDuolingo,
                                        onDoubleTapEmpty = onDoubleTapEmpty,
                                        onLongPressEmpty = { onSetSetupOpen(true) }
                                    )
                                } else {
                                    AppDrawerSheet(
                                        allApps = allApps,
                                        hiddenPackages = config.hiddenPackages,
                                        customCategories = config.customAppCategories,
                                        useMinimalOPack = config.useMinimalOPack,
                                        autoOpenKeyboard = config.autoOpenKeyboard,
                                        onLaunchApp = { pkg ->
                                            onLaunchApp(pkg, null, null)
                                            scope.launch { verticalPagerState.animateScrollToPage(0) }
                                        },
                                        onAppInfo = onAppInfo,
                                        onChangeCategory = { pkg, cat ->
                                            onUpdateConfig { cfg ->
                                                cfg.copy(customAppCategories = cfg.customAppCategories + (pkg to cat))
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
                    } else {
                        AgendaPage(
                            events = events,
                            hasCalendarPermission = hasCalendarPermission,
                            onDateTap = onDateTap,
                            onNewEventTap = onNewEventTap,
                            onEventTap = onEventTap,
                            onRequestCalendarPermission = onRequestCalendar,
                            onLongPressEmpty = { onSetSetupOpen(true) }
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = isSetupOpen,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut()
            ) {
                SetupAndSettingsSheet(
                    config = config,
                    permissions = permissions,
                    onRequestDefaultHome = onRequestDefaultHome,
                    onRequestCalendar = onRequestCalendar,
                    onRequestLocation = onRequestLocation,
                    onRequestBluetooth = onRequestBluetooth,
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

            HoldToScanQrOverlay(
                visible = isQrScannerOpen,
                onDismiss = { onSetQrScannerOpen(false) }
            )
        }
    }
}
