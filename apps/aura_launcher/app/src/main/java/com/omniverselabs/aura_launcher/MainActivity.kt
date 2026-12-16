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
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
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
import com.omniverselabs.aura_launcher.data.GatedTiltSensor
import com.omniverselabs.aura_launcher.data.LauncherConfig
import com.omniverselabs.aura_launcher.data.LauncherPreferences
import com.omniverselabs.aura_launcher.data.MediaControllerManager
import com.omniverselabs.aura_launcher.data.ParkingSpot
import com.omniverselabs.aura_launcher.data.SystemTogglesManager
import com.omniverselabs.aura_launcher.data.WeatherRepository
import com.omniverselabs.aura_launcher.data.WeatherState
import com.omniverselabs.aura_launcher.data.WidgetHostManager
import com.omniverselabs.aura_launcher.ui.HomePagerScreen
import com.omniverselabs.aura_launcher.ui.PermissionStatusSnapshot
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

    private var allApps by mutableStateOf<List<AppEntry>>(emptyList())
    private var appsByPackage by mutableStateOf<Map<String, AppEntry>>(emptyMap())
    private var weatherState by mutableStateOf<WeatherState?>(null)
    private var calendarEvents by mutableStateOf<List<CalendarEventItem>>(emptyList())
    private var duolingoWidgetView by mutableStateOf<AppWidgetHostView?>(null)
    private var isDrawerOpen by mutableStateOf(false)
    private var isSetupOpen by mutableStateOf(false)
    private var isQrScannerOpen by mutableStateOf(false)
    private var pendingWidgetId by mutableStateOf(-1)
    private var unlockTrigger by mutableIntStateOf(1)
    private var focusTimerSeconds by mutableIntStateOf(0)
    private var focusTimerRunning by mutableStateOf(false)

    private var permissionSnapshot by mutableStateOf(
        PermissionStatusSnapshot(
            isDefaultHome = false,
            hasCalendar = false,
            hasLocation = false,
            hasBluetooth = false,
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

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        refreshPermissions()
        contextEngine.refreshBluetoothState()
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

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                when {
                    isQrScannerOpen -> isQrScannerOpen = false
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

            LaunchedEffect(config.commuteModeAuto, config.nightCalmEnabled) {
                contextEngine.updateSettings(config.commuteModeAuto, config.nightCalmEnabled)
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

            AuraTheme(preference = config.themePreference) {
                HomePagerScreen(
                    config = config,
                    allApps = allApps,
                    appsByPackage = appsByPackage,
                    weather = weatherState,
                    events = calendarEvents,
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
                    isQrScannerOpen = isQrScannerOpen,
                    permissions = permissionSnapshot,
                    onSetDrawerOpen = { isDrawerOpen = it },
                    onSetSetupOpen = { isSetupOpen = it },
                    onSetQrScannerOpen = { isQrScannerOpen = it },
                    onTouchDownSensorGate = { gatedTiltSensor.onTouchDown() },
                    onTouchReleaseSensorGate = { gatedTiltSensor.onTouchRelease() },
                    onSwipeDownLeftCenter = { AuraAccessibilityService.expandNotifications(this) },
                    onSwipeDownRight = { AuraAccessibilityService.expandQuickSettings(this) },
                    onDoubleTapEmpty = { AuraAccessibilityService.lockScreen(this) },
                    onLaunchApp = { pkg, bounds, view -> appRepo.launchApp(pkg, bounds, view) },
                    onAppInfo = { pkg -> appRepo.openAppInfo(pkg) },
                    onLaunchGoogle = { appRepo.launchGoogleSearch() },
                    onLaunchGemini = { appRepo.launchGemini() },
                    onLaunchQrPay = { appRepo.launchMercadoPagoQr() },
                    onParkingTap = { handleParkingTap() },
                    onToggleMediaPlayPause = { mediaManager.togglePlayPause() },
                    onNextMedia = { mediaManager.skipNext() },
                    onCycleSound = { togglesManager.cycleSoundMode() },
                    onToggleFlashlight = { togglesManager.toggleFlashlight() },
                    onToggleRotation = { togglesManager.toggleRotationLock() },
                    onBatteryTap = { togglesManager.toggleOrOpenBatterySaver() },
                    onDuolingoTap = { appRepo.launchApp("com.duolingo") },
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
                    onRequestDefaultHome = { requestDefaultHomeRole() },
                    onRequestCalendar = { permissionLauncher.launch(arrayOf(Manifest.permission.READ_CALENDAR)) },
                    onRequestLocation = {
                        permissionLauncher.launch(
                            arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)
                        )
                    },
                    onRequestBluetooth = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            permissionLauncher.launch(arrayOf(Manifest.permission.BLUETOOTH_CONNECT))
                        }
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
                        prefs.update { it.copy(gridItemOrder = LauncherConfig.DEFAULT_GRID_ORDER) }
                    }
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        widgetHostManager.startListening()
        togglesManager.startObserving()
        mediaManager.startObserving()
        contextEngine.startObserving()
        ContextCompat.registerReceiver(
            this,
            unlockReceiver,
            IntentFilter(Intent.ACTION_USER_PRESENT),
            ContextCompat.RECEIVER_EXPORTED
        )
    }

    override fun onResume() {
        super.onResume()
        refreshPermissions()
        togglesManager.refresh()
        contextEngine.refreshBluetoothState()
        refreshData()
    }

    override fun onStop() {
        super.onStop()
        gatedTiltSensor.onTouchRelease()
        widgetHostManager.stopListening()
        togglesManager.stopObserving()
        mediaManager.stopObserving()
        contextEngine.stopObserving()
        runCatching { unregisterReceiver(unlockReceiver) }
    }

    private fun refreshData() {
        lifecycleScope.launch {
            val loaded = appRepo.loadAllApps()
            allApps = loaded
            appsByPackage = loaded.associateBy { it.packageName }
        }
        lifecycleScope.launch {
            weatherState = weatherRepo.fetchWeather(prefs.config.value.manualCity)
        }
        lifecycleScope.launch {
            calendarEvents = calendarRepo.loadUpcomingEvents(14)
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
            hasBluetooth = contextEngine.hasBluetoothPermission(),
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
        val action = prefs.config.value.iconSwipeUpActions[pkg]
        when (action) {
            "parking" -> handleParkingTap()
            "qr_pay" -> appRepo.launchMercadoPagoQr()
            "camera" -> runCatching {
                startActivity(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            else -> appRepo.openAppInfo(pkg)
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
            togglesManager.openParkingInMaps(spot)
        } else {
            Toast.makeText(this, "Enable Location permission to save parking spot", Toast.LENGTH_SHORT).show()
        }
    }

    private fun swapGridItems(idA: String, idB: String) {
        prefs.update { cfg ->
            val list = cfg.gridItemOrder.toMutableList()
            val idxA = list.indexOf(idA)
            val idxB = list.indexOf(idB)
            if (idxA != -1 && idxB != -1) {
                val tmp = list[idxA]
                list[idxA] = list[idxB]
                list[idxB] = tmp
            }
            cfg.copy(gridItemOrder = list)
        }
    }
}
