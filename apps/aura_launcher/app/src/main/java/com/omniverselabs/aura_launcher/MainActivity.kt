package com.omniverselabs.aura_launcher

import android.Manifest
import android.app.NotificationManager
import android.app.role.RoleManager
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.provider.Settings
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import com.omniverselabs.aura_launcher.data.AppEntry
import com.omniverselabs.aura_launcher.data.AppRepository
import com.omniverselabs.aura_launcher.data.AuraAccessibilityService
import com.omniverselabs.aura_launcher.data.AuraMediaNotificationListener
import com.omniverselabs.aura_launcher.data.CalendarEventItem
import com.omniverselabs.aura_launcher.data.CalendarRepository
import com.omniverselabs.aura_launcher.data.CanvasShape
import com.omniverselabs.aura_launcher.data.ContextEngine
import com.omniverselabs.aura_launcher.data.ConnectivityMonitor
import com.omniverselabs.aura_launcher.data.DeviceCalendarInfo
import com.omniverselabs.aura_launcher.data.GatedTiltSensor
import com.omniverselabs.aura_launcher.data.HealthRepository
import com.omniverselabs.aura_launcher.data.HealthSnapshot
import com.omniverselabs.aura_launcher.data.IconPackInfo
import com.omniverselabs.aura_launcher.data.IconPackManager
import com.omniverselabs.aura_launcher.data.LauncherConfig
import com.omniverselabs.aura_launcher.data.LauncherPreferences
import com.omniverselabs.aura_launcher.data.MediaControllerManager
import com.omniverselabs.aura_launcher.data.ParkingSpot
import com.omniverselabs.aura_launcher.data.SmartHomeRepository
import com.omniverselabs.aura_launcher.data.SystemTogglesManager
import com.omniverselabs.aura_launcher.data.WeatherRepository
import com.omniverselabs.aura_launcher.data.WeatherState
import com.omniverselabs.aura_launcher.data.WidgetHostManager
import com.omniverselabs.aura_launcher.ui.HomePagerScreen
import com.omniverselabs.aura_launcher.ui.PermissionStatusSnapshot
import com.omniverselabs.aura_launcher.ui.theme.AuraFontRegistry
import com.omniverselabs.aura_launcher.ui.theme.AuraMotion
import com.omniverselabs.aura_launcher.ui.theme.AuraTheme
import com.omniverselabs.aura_launcher.ui.theme.DetentType
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {

    private lateinit var prefs: LauncherPreferences
    private lateinit var appRepo: AppRepository
    private lateinit var weatherRepo: WeatherRepository
    private lateinit var calendarRepo: CalendarRepository
    private lateinit var mediaManager: MediaControllerManager
    private lateinit var togglesManager: SystemTogglesManager
    private lateinit var widgetHostManager: WidgetHostManager
    private lateinit var contextEngine: ContextEngine
    private lateinit var gatedTiltSensor: GatedTiltSensor
    private lateinit var iconPackManager: IconPackManager
    private lateinit var connectivityMonitor: ConnectivityMonitor
    private lateinit var smartHomeRepo: SmartHomeRepository
    private lateinit var healthRepo: HealthRepository

    private var installedIconPacks by mutableStateOf<List<IconPackInfo>>(emptyList())
    private var allApps by mutableStateOf<List<AppEntry>>(emptyList())
    private var appsByPackage by mutableStateOf<Map<String, AppEntry>>(emptyMap())
    private var appsLoaded by mutableStateOf(false)
    private var weatherState by mutableStateOf<WeatherState?>(null)
    private var calendarEvents by mutableStateOf<List<CalendarEventItem>>(emptyList())
    private var deviceCalendars by mutableStateOf<List<DeviceCalendarInfo>>(emptyList())
    private var duolingoWidgetView by mutableStateOf<AppWidgetHostView?>(null)
    private var isDrawerOpen by mutableStateOf(false)
    private var isSetupOpen by mutableStateOf(false)
    private var pendingWidgetId by mutableStateOf(-1)
    private var unlockTrigger by mutableIntStateOf(1)
    private var focusTimerSeconds by mutableIntStateOf(0)
    private var focusTimerRunning by mutableStateOf(false)
    private var lastWeatherFetchMillis: Long = 0L
    private var lastCalendarFetchMillis: Long = 0L
    private var lastWeatherCity: String = ""

    private var permissionSnapshot by mutableStateOf(
        PermissionStatusSnapshot(
            isDefaultHome = false,
            hasCalendar = false,
            hasLocation = false,
            hasNotificationAccess = false,
            hasDndAccess = false,
            hasWriteSettings = false,
            hasAccessibility = false
        )
    )

    private val unlockReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_USER_PRESENT) {
                unlockTrigger++
            }
        }
    }

    private var packageDirty by mutableStateOf(false)
    private var packageReloadJob: kotlinx.coroutines.Job? = null

    private val packageChangeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            appRepo.invalidateCache()
            packageDirty = true
            // Debounce Play Store batch updates so we don't thrash CPU/battery in the background
            packageReloadJob?.cancel()
            packageReloadJob = lifecycleScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                delay(800L)
                val loaded = appRepo.loadAllApps(
                    iconPackManager,
                    prefs.config.value.selectedIconPackPackage,
                    forceReload = true
                )
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                    allApps = loaded
                    appsByPackage = loaded.associateBy { it.packageName }
                    appsLoaded = true
                    packageDirty = false
                }
            }
        }
    }

    private val healthPermissionLauncher = registerForActivityResult(
        androidx.health.connect.client.PermissionController.createRequestPermissionResultContract()
    ) {
        lifecycleScope.launch { healthRepo.refresh() }
    }

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        refreshPermissions()
        refreshData()
    }

    private val roleLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { refreshPermissions() }

    private val widgetPickLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val widgetId = result.data?.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            pendingWidgetId
        ) ?: pendingWidgetId
        if (result.resultCode == RESULT_OK && widgetId != -1) {
            val oldId = prefs.config.value.duolingoWidgetId
            if (oldId != -1 && oldId != widgetId) widgetHostManager.deleteWidgetId(oldId)
            prefs.update { it.copy(duolingoWidgetId = widgetId) }
            duolingoWidgetView = widgetHostManager.createHostView(widgetId)
        } else if (widgetId != -1) {
            widgetHostManager.deleteWidgetId(widgetId)
        }
        pendingWidgetId = -1
    }

    private val exportBackupLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            runCatching {
                contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(prefs.exportJson().toByteArray())
                }
                Toast.makeText(this, "Backup exported", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private val importBackupLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val raw = contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (raw != null && prefs.importJson(raw)) {
                    Toast.makeText(this, "Backup restored", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, "Invalid backup file", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        prefs = LauncherPreferences(this)
        appRepo = AppRepository(this)
        weatherRepo = WeatherRepository(this)
        calendarRepo = CalendarRepository(this)
        mediaManager = MediaControllerManager(this)
        togglesManager = SystemTogglesManager(this)
        widgetHostManager = WidgetHostManager(this)
        contextEngine = ContextEngine(this)
        gatedTiltSensor = GatedTiltSensor(this)
        iconPackManager = IconPackManager(this)
        connectivityMonitor = ConnectivityMonitor(this)
        val prevHandler = Thread.getDefaultUncaughtExceptionHandler()
        val crashPrefs = getSharedPreferences("aura_crash_log", MODE_PRIVATE)
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                crashPrefs.edit()
                    .putString("last_crash", android.util.Log.getStackTraceString(throwable))
                    .commit()
            }
            prevHandler?.uncaughtException(thread, throwable)
        }
        val lastCrashText = crashPrefs.getString("last_crash", null)

        smartHomeRepo = SmartHomeRepository(this)
        healthRepo = HealthRepository(this)
        lifecycleScope.launch { healthRepo.refresh() }
        try {
            smartHomeRepo.attachActivity(this, lifecycleScope)
        } catch (t: Throwable) {
            android.util.Log.e("MainActivity", "SmartHome attachActivity failed: ${t.message}", t)
            smartHomeRepo.setScope(lifecycleScope)
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                when {
                    isSetupOpen -> isSetupOpen = false
                    isDrawerOpen -> isDrawerOpen = false
                }
            }
        })

        val existingWidgetId = prefs.config.value.duolingoWidgetId
        if (existingWidgetId != -1) {
            duolingoWidgetView = widgetHostManager.createHostView(existingWidgetId)
        }

        setContent {
            val config by prefs.config.collectAsState()
            val mediaState by mediaManager.state.collectAsState()
            val toggles by togglesManager.state.collectAsState()
            val contextState by contextEngine.state.collectAsState()
            val pulseState by AuraMediaNotificationListener.pulseState.collectAsState()
            val tiltOffset by gatedTiltSensor.tilt.collectAsState()
            val connectivityState by connectivityMonitor.state.collectAsState()
            val uiFontFamily = remember(config.uiFont, config.customUiFontPath) {
                AuraFontRegistry.resolve(config.uiFont, config.customUiFontPath)
            }

            LaunchedEffect(config.nightCalmEnabled) {
                contextEngine.updateSettings(config.nightCalmEnabled)
            }

            var prevAndroidAutoActive by remember { mutableStateOf(pulseState.isAndroidAutoActive) }
            LaunchedEffect(pulseState.isAndroidAutoActive, config.androidAutoDrivingModeEnabled) {
                val active = pulseState.isAndroidAutoActive
                if (config.androidAutoDrivingModeEnabled) {
                    if (!prevAndroidAutoActive && active) {
                        // Connected to Android Auto -> clear any previous parking spot
                        if (prefs.config.value.parkingSpot != null) {
                            prefs.update { it.copy(parkingSpot = null) }
                        }
                    } else if (prevAndroidAutoActive && !active) {
                        // Disconnected from Android Auto -> auto-save parking spot
                        val coords = togglesManager.captureCurrentParkingLocation()
                        if (coords != null) {
                            prefs.update {
                                it.copy(parkingSpot = ParkingSpot(coords.first, coords.second, System.currentTimeMillis()))
                            }
                        }
                    }
                }
                prevAndroidAutoActive = active
            }

            LaunchedEffect(config.selectedIconPackPackage) {
                val loaded = appRepo.loadAllApps(iconPackManager, config.selectedIconPackPackage)
                allApps = loaded
                appsByPackage = loaded.associateBy { it.packageName }
                appsLoaded = true
            }

            LaunchedEffect(focusTimerRunning, focusTimerSeconds) {
                if (focusTimerRunning && focusTimerSeconds > 0) {
                    delay(1000L)
                    focusTimerSeconds -= 1
                    if (focusTimerSeconds == 0) {
                        focusTimerRunning = false
                        AuraMotion.performDetent(this@MainActivity, DetentType.HEAVY_CLICK)
                    }
                }
            }

            LaunchedEffect(config.hideStatusBarOnHome, isDrawerOpen, isSetupOpen) {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                if (config.hideStatusBarOnHome && !isDrawerOpen && !isSetupOpen) {
                    controller.systemBarsBehavior =
                        WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    controller.hide(WindowInsetsCompat.Type.statusBars())
                } else {
                    controller.show(WindowInsetsCompat.Type.statusBars())
                }
            }

            LaunchedEffect(config.allowHomeRotation) {
                requestedOrientation = if (config.allowHomeRotation) {
                    android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                } else {
                    android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                }
            }
            var showCrashDialog by remember { mutableStateOf(!lastCrashText.isNullOrBlank()) }
            if (showCrashDialog && !lastCrashText.isNullOrBlank()) {
                androidx.compose.material3.AlertDialog(
                    onDismissRequest = {
                        crashPrefs.edit().remove("last_crash").apply()
                        showCrashDialog = false
                    },
                    title = { androidx.compose.material3.Text("Last Crash Report") },
                    text = {
                        androidx.compose.material3.Text(
                            text = lastCrashText.take(1200),
                            style = androidx.compose.material3.MaterialTheme.typography.labelMedium
                        )
                    },
                    confirmButton = {
                        androidx.compose.material3.TextButton(onClick = {
                            val cm = getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager
                            cm.setPrimaryClip(android.content.ClipData.newPlainText("Aura Crash", lastCrashText))
                            Toast.makeText(this@MainActivity, "Crash report copied", Toast.LENGTH_SHORT).show()
                            crashPrefs.edit().remove("last_crash").apply()
                            showCrashDialog = false
                        }) {
                            androidx.compose.material3.Text("Copy & Close")
                        }
                    },
                    dismissButton = {
                        androidx.compose.material3.TextButton(onClick = {
                            crashPrefs.edit().remove("last_crash").apply()
                            showCrashDialog = false
                        }) {
                            androidx.compose.material3.Text("Dismiss")
                        }
                    }
                )
            }
            val smartHomeState by smartHomeRepo.state.collectAsState()
            val healthState by healthRepo.state.collectAsState()
            LaunchedEffect(config.smartThingsToken) {
                smartHomeRepo.updateSmartThingsToken(config.smartThingsToken)
            }
            AuraTheme(
                preference = config.themePreference,
                uiFontFamily = uiFontFamily,
                customSeedColor = config.customSeedAccentArgb?.let { androidx.compose.ui.graphics.Color(it) },
                darkSeedColor = config.darkAccentArgb?.let { androidx.compose.ui.graphics.Color(it) },
                lightSeedColor = config.lightAccentArgb?.let { androidx.compose.ui.graphics.Color(it) },
                cardCornerRadiusDp = config.cardCornerRadiusDp
            ) {
                HomePagerScreen(
                    isLoading = false,
                    config = config,
                    installedIconPacks = installedIconPacks,
                    allApps = allApps,
                    appsByPackage = appsByPackage,
                    weather = weatherState,
                    connectivityState = connectivityState,
                    events = calendarEvents.filter { it.calendarId.toString() !in config.hiddenCalendarIds },
                    deviceCalendars = deviceCalendars,
                    hasCalendarPermission = permissionSnapshot.hasCalendar,
                    mediaState = mediaState,
                    toggles = toggles,
                    contextState = contextState,
                    pulseState = pulseState,
                    tiltOffset = tiltOffset,
                    unlockTrigger = unlockTrigger,
                    focusTimerSeconds = focusTimerSeconds,
                    focusTimerRunning = focusTimerRunning,
                    duolingoWidgetView = duolingoWidgetView,
                    isDrawerOpen = isDrawerOpen,
                    isSetupOpen = isSetupOpen,
                    permissions = permissionSnapshot,
                    onSetDrawerOpen = { isDrawerOpen = it },
                    onSetSetupOpen = { isSetupOpen = it },
                    onTouchDownSensorGate = { gatedTiltSensor.onTouchDown() },
                    onTouchReleaseSensorGate = { gatedTiltSensor.onTouchRelease() },
                    onSwipeDownLeftCenter = { AuraAccessibilityService.expandNotifications(this) },
                    onSwipeDownRight = { AuraAccessibilityService.expandQuickSettings(this) },
                    onDoubleTapEmpty = { AuraAccessibilityService.lockScreen(this) },
                    onLaunchApp = { pkg, bounds, view ->
                        if (config.dustLayerEnabled) {
                            prefs.update { cfg ->
                                cfg.copy(lastLaunchedAt = cfg.lastLaunchedAt + (pkg to System.currentTimeMillis()))
                            }
                        }
                        appRepo.launchApp(pkg, bounds, view)
                    },
                    onAppInfo = { pkg -> appRepo.openAppInfo(pkg) },
                    onUninstallApp = { pkg -> appRepo.uninstallApp(pkg) },
                    onRemoveGridItem = { itemId ->
                        prefs.update { cfg ->
                            val frozen = com.omniverselabs.aura_launcher.ui.components.freezeHomeGridPositions(
                                cfg.gridItemOrder,
                                cfg.homeGridPositions
                            ) - itemId
                            cfg.copy(
                                gridItemOrder = cfg.gridItemOrder.filterNot { it == itemId },
                                homeGridPositions = frozen
                            )
                        }
                        Toast.makeText(this@MainActivity, "Removed from Home", Toast.LENGTH_SHORT).show()
                    },
                    onAddAppToGrid = { pkg ->
                        val newId = "pkg:$pkg"
                        var toastMsg = "Added to Home"
                        prefs.update { cfg ->
                            val alreadyPresent = cfg.gridItemOrder.any { id ->
                                id == newId || (id.startsWith("app:") && cfg.pinnedApps.getOrNull(id.removePrefix("app:").toIntOrNull() ?: -1) == pkg)
                            }
                            if (alreadyPresent) {
                                toastMsg = "Already on Home"
                                cfg
                            } else {
                                val frozen = com.omniverselabs.aura_launcher.ui.components.freezeHomeGridPositions(
                                    cfg.gridItemOrder,
                                    cfg.homeGridPositions
                                )
                                val emptySlot = com.omniverselabs.aura_launcher.ui.components.findFirstEmptyHomeSlot(
                                    cfg.gridItemOrder,
                                    frozen
                                )
                                if (emptySlot == null) {
                                    toastMsg = "No empty space on Home"
                                    cfg
                                } else {
                                    cfg.copy(
                                        gridItemOrder = cfg.gridItemOrder + newId,
                                        homeGridPositions = frozen + (newId to "${emptySlot.first},${emptySlot.second}")
                                    )
                                }
                            }
                        }
                        Toast.makeText(this@MainActivity, toastMsg, Toast.LENGTH_SHORT).show()
                    },
                    onToggleManualDrivingMode = {
                        prefs.update { cfg -> cfg.copy(manualDrivingMode = !cfg.manualDrivingMode) }
                    },
                    smartHomeState = smartHomeState,
                    onSmartToggleDevice = { id -> smartHomeRepo.toggleDevice(id) },
                    onSmartToggleRoomLights = { id -> smartHomeRepo.toggleRoomLights(id) },
                    onSmartSetBrightness = { id, pct -> smartHomeRepo.setDeviceBrightness(id, pct) },
                    onSmartSetColorTemp = { id, k -> smartHomeRepo.setDeviceColorTemp(id, k) },
                    onSmartSetColor = { id, argb -> smartHomeRepo.setDeviceColor(id, argb) },
                    onSmartSetSleepTimer = { id, mins -> smartHomeRepo.setSleepTimer(id, mins) },
                    onSmartAdjustThermostat = { id, delta -> smartHomeRepo.adjustThermostat(id, delta) },
                    onSmartApplyScene = { scene, roomId -> smartHomeRepo.applyScene(scene, roomId) },
                    onSmartAllLightsOff = {
                        if (smartHomeRepo.turnAllLightsOff()) {
                            Toast.makeText(this@MainActivity, "All lights turned off", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onSmartOpenGoogleHome = { smartHomeRepo.openGoogleHomeApp() },
                    onSmartRefreshSmartThings = { smartHomeRepo.refreshSmartThings() },
                    healthState = healthState,
                    onHealthRequestPermissions = {
                        val launched = runCatching {
                            healthPermissionLauncher.launch(healthRepo.requiredPermissions)
                        }.isSuccess
                        if (!launched) {
                            healthRepo.openGoogleFitOrHealthConnect()
                        }
                    },
                    onHealthRefresh = { lifecycleScope.launch { healthRepo.refresh() } },
                    onHealthOpenGoogleFit = { healthRepo.openGoogleFitOrHealthConnect() },
                    onHealthAddWater = { delta -> healthRepo.addWater(delta) },
                    onHealthSetHydrationUnit = { unit -> healthRepo.setHydrationUnit(unit) },
                    onHealthSetWaterGoal = { goal -> healthRepo.setWaterGoal(goal) },
                    onHealthSetReminderMinutes = { mins -> healthRepo.setHydrationReminderMinutes(mins) },
                    onHealthSetStepGoal = { goal -> healthRepo.setStepGoal(goal) },
                    onHealthSetMoveMinutesGoal = { goal -> healthRepo.setMoveMinutesGoal(goal) },
                    onLaunchGoogle = { appRepo.launchGoogleSearch() },
                    onLaunchGemini = { appRepo.launchGemini() },
                    onLaunchQrPay = { appRepo.launchMercadoPagoQr() },
                    onParkingTap = { handleParkingTap() },
                    onClearParking = { prefs.update { it.copy(parkingSpot = null) } },
                    onToggleMediaPlayPause = { mediaManager.togglePlayPause() },
                    onOpenMediaApp = {
                        appRepo.launchApp(config.preferredMusicApp.packageName)
                    },
                    onPreviousMedia = { mediaManager.skipPrevious() },
                    onNextMedia = { mediaManager.skipNext() },
                    onSelectSoundMode = { mode -> togglesManager.setSoundMode(mode) },
                    onToggleFlashlight = { togglesManager.toggleFlashlight() },
                    onSetTorchStrength = { lvl -> togglesManager.setTorchStrength(lvl) },
                    onUpdateQuickNote = { text -> prefs.update { it.copy(quickNoteText = text) } },
                    onToggleRotation = { togglesManager.toggleRotationLock() },
                    onBatteryTap = { togglesManager.toggleOrOpenBatterySaver() },
                    onStartFocusTimer = { secs ->
                        focusTimerSeconds = secs
                        focusTimerRunning = true
                    },
                    onToggleFocusTimer = { focusTimerRunning = !focusTimerRunning },
                    onResetFocusTimer = {
                        focusTimerRunning = false
                        focusTimerSeconds = 0
                    },
                    onExecuteShape = { shape -> executeCanvasShape(shape) },
                    shapeActionLabel = { shape -> labelForShape(shape) },
                    onIconSwipeUp = { pkg -> executeIconSwipeUp(pkg) },
                    onSwapGridItems = { a, b -> swapGridItems(a, b) },
                    onSwapMediaDuolingo = { prefs.update { it.copy(mediaOnLeft = !it.mediaOnLeft) } },
                    onDateTap = { calendarRepo.openCalendarApp() },
                    onNewEventTap = { calendarRepo.createNewEvent() },
                    onEventTap = { id -> calendarRepo.openEvent(id) },
                    onSyncCalendar = {
                        lifecycleScope.launch {
                            deviceCalendars = calendarRepo.loadDeviceCalendars()
                            calendarEvents = calendarRepo.loadUpcomingEvents()
                            Toast.makeText(this@MainActivity, "Calendar synced", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onToggleCalendarVisibility = { calId ->
                        val key = calId.toString()
                        prefs.update { cfg ->
                            val next = if (key in cfg.hiddenCalendarIds) cfg.hiddenCalendarIds - key
                            else cfg.hiddenCalendarIds + key
                            cfg.copy(hiddenCalendarIds = next)
                        }
                    },
                    onRequestDefaultHome = { requestDefaultHomeRole() },
                    onRequestCalendar = { permissionLauncher.launch(arrayOf(Manifest.permission.READ_CALENDAR)) },
                    onRequestLocation = {
                        permissionLauncher.launch(
                            arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)
                        )
                    },
                    onRequestNotificationAccess = {
                        startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                    },
                    onRequestDndAccess = {
                        startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
                    },
                    onRequestWriteSettings = {
                        startActivity(
                            Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
                                data = Uri.parse("package:$packageName")
                            }
                        )
                    },
                    onRequestAccessibility = { AuraAccessibilityService.openAccessibilitySettings(this) },
                    onPickDuolingoWidget = { launchWidgetPicker() },
                    onExportBackup = { exportBackupLauncher.launch("aura_launcher_backup.json") },
                    onImportBackup = { importBackupLauncher.launch(arrayOf("application/json", "*/*")) },
                    onUnlockHiddenVault = { callback -> authenticateBiometric(callback) },
                    onUpdateConfig = { transform -> prefs.update(transform) },
                    onResetGridOrder = {
                        prefs.update {
                            it.copy(
                                gridItemOrder = it.customDefaultGridOrder ?: LauncherConfig.DEFAULT_GRID_ORDER,
                                homeGridPositions = it.customDefaultGridPositions ?: emptyMap()
                            )
                        }
                        val hasCustomDefault = prefs.config.value.customDefaultGridOrder != null
                        Toast.makeText(
                            this@MainActivity,
                            if (hasCustomDefault) "Home grid restored to saved default" else "Home grid layout reset",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) {
            isSetupOpen = false
            isDrawerOpen = false
        }
    }

    override fun onStart() {
        super.onStart()
        widgetHostManager.startListening()
        togglesManager.startObserving()
        mediaManager.startObserving()
        contextEngine.startObserving()
        connectivityMonitor.start()
        ContextCompat.registerReceiver(
            this,
            unlockReceiver,
            IntentFilter(Intent.ACTION_USER_PRESENT),
            ContextCompat.RECEIVER_EXPORTED
        )
        val pkgFilter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }
        ContextCompat.registerReceiver(
            this,
            packageChangeReceiver,
            pkgFilter,
            ContextCompat.RECEIVER_EXPORTED
        )
    }

    override fun onResume() {
        super.onResume()
        refreshPermissions()
        refreshData()
    }

    override fun onStop() {
        super.onStop()
        gatedTiltSensor.onTouchRelease()
        connectivityMonitor.stop()
        widgetHostManager.stopListening()
        togglesManager.stopObserving()
        mediaManager.stopObserving()
        contextEngine.stopObserving()
        runCatching { unregisterReceiver(unlockReceiver) }
        runCatching { unregisterReceiver(packageChangeReceiver) }
    }

    private fun refreshData() {
        lifecycleScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            if (installedIconPacks.isEmpty()) {
                val packs = iconPackManager.getInstalledIconPacks()
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                    installedIconPacks = packs
                }
            }
            val needsReload = packageDirty || appRepo.hasPackageSetChanged()
            if (needsReload) appRepo.invalidateCache()
            val loaded = appRepo.loadAllApps(
                iconPackManager,
                prefs.config.value.selectedIconPackPackage,
                forceReload = needsReload
            )
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                if (loaded !== allApps) {
                    allApps = loaded
                    appsByPackage = loaded.associateBy { it.packageName }
                    appsLoaded = true
                }
                packageDirty = false
            }
        }
        val now = System.currentTimeMillis()
        val city = prefs.config.value.manualCity
        if (now - lastWeatherFetchMillis > 15 * 60_000L || city != lastWeatherCity || weatherState == null) {
            lastWeatherFetchMillis = now
            lastWeatherCity = city
            lifecycleScope.launch {
                weatherState = weatherRepo.fetchWeather(city)
            }
        }
        if (now - lastCalendarFetchMillis > 2 * 60_000L || calendarEvents.isEmpty()) {
            lastCalendarFetchMillis = now
            lifecycleScope.launch {
                deviceCalendars = calendarRepo.loadDeviceCalendars()
                calendarEvents = calendarRepo.loadUpcomingEvents(80)
            }
        }
    }

    private fun refreshPermissions() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val isHome = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val rm = getSystemService(RoleManager::class.java)
            rm?.isRoleHeld(RoleManager.ROLE_HOME) == true
        } else false

        permissionSnapshot = PermissionStatusSnapshot(
            isDefaultHome = isHome,
            hasCalendar = calendarRepo.hasPermission(),
            hasLocation = ContextCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED,
            hasNotificationAccess = mediaManager.hasNotificationAccess(),
            hasDndAccess = nm.isNotificationPolicyAccessGranted,
            hasWriteSettings = Settings.System.canWrite(this),
            hasAccessibility = AuraAccessibilityService.isEnabled()
        )
    }

    private fun authenticateBiometric(onResult: (Boolean) -> Unit) {
        val bm = BiometricManager.from(this)
        val canAuth = bm.canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL
        )
        if (canAuth != BiometricManager.BIOMETRIC_SUCCESS) {
            onResult(true)
            return
        }
        val prompt = BiometricPrompt(
            this,
            ContextCompat.getMainExecutor(this),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onResult(true)
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    onResult(false)
                }
            }
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Hidden Vault")
            .setSubtitle("Authenticate to view hidden apps")
            .setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL
            )
            .build()
        prompt.authenticate(info)
    }

    private fun labelForShape(shape: CanvasShape): String = when (shape) {
        CanvasShape.CIRCLE -> "Photos"
        CanvasShape.TRIANGLE -> "Maps"
        CanvasShape.WAVE -> "Play / Pause"
        CanvasShape.ARROW -> "QR Payment"
    }

    private fun executeCanvasShape(shape: CanvasShape) {
        val action = prefs.config.value.shapeMappings[shape] ?: return
        when (action) {
            "media_toggle" -> mediaManager.togglePlayPause()
            "qr_pay" -> appRepo.launchMercadoPagoQr()
            else -> appRepo.launchApp(action)
        }
    }

    private fun executeIconSwipeUp(pkg: String) {
        val cfg = prefs.config.value
        val action = cfg.customAppSwipeUpActions[pkg] ?: cfg.iconSwipeUpActions[pkg] ?: return
        when (action) {
            "none" -> Unit
            "info" -> appRepo.openAppInfo(pkg)
            "parking" -> handleParkingTap()
            "qr_pay" -> appRepo.launchMercadoPagoQr()
            "search" -> appRepo.launchGoogleSearch()
            "camera" -> runCatching {
                startActivity(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            else -> appRepo.launchApp(action)
        }
    }

    private fun requestDefaultHomeRole() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val rm = getSystemService(RoleManager::class.java)
            if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_HOME) && !rm.isRoleHeld(RoleManager.ROLE_HOME)) {
                roleLauncher.launch(rm.createRequestRoleIntent(RoleManager.ROLE_HOME))
                return
            }
        }
        startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
    }

    private fun launchWidgetPicker() {
        val id = widgetHostManager.allocateWidgetId()
        pendingWidgetId = id
        widgetPickLauncher.launch(widgetHostManager.createPickIntent(id))
    }

    private fun handleParkingTap() {
        val existing = prefs.config.value.parkingSpot
        if (existing != null) {
            togglesManager.openParkingInMaps(existing)
            return
        }
        val coords = togglesManager.captureCurrentParkingLocation()
        if (coords != null) {
            val spot = ParkingSpot(coords.first, coords.second, System.currentTimeMillis())
            prefs.update { it.copy(parkingSpot = spot) }
            Toast.makeText(this, "Parking spot saved!", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "Enable Location permission to save parking spot", Toast.LENGTH_SHORT).show()
        }
    }

    private fun swapGridItems(idA: String, idB: String) {
        prefs.update { cfg ->
            val list = (if ("widget:clock" in cfg.gridItemOrder) cfg.gridItemOrder else listOf("widget:clock") + cfg.gridItemOrder).toMutableList()
            val idxA = list.indexOf(idA)
            val idxB = list.indexOf(idB)
            if (idxA != -1 && idxB != -1 && idxA != idxB) {
                val moved = list.removeAt(idxA)
                list.add(idxB.coerceIn(0, list.size), moved)
            }
            // Clear pinned positions on drag-reorder so swapped multi-span items reflow cleanly
            cfg.copy(gridItemOrder = list, homeGridPositions = emptyMap())
        }
    }
}
