package com.omniverselabs.aura_launcher.data

import android.content.Context
import android.util.Log
import androidx.activity.ComponentActivity
import com.google.home.ConsentScreenOptions
import com.google.home.FactoryRegistry
import com.google.home.ForcePermissionFlow
import com.google.home.Home
import com.google.home.HomeClient
import com.google.home.HomeConfig
import com.google.home.HomeDevice
import com.google.home.HomeException
import com.google.home.PermissionsResultStatus
import com.google.home.PermissionsState
import com.google.home.matter.standard.ColorControl
import com.google.home.matter.standard.ColorTemperatureLightDevice
import com.google.home.matter.standard.DimmableLightDevice
import com.google.home.matter.standard.ExtendedColorLightDevice
import com.google.home.matter.standard.FanDevice
import com.google.home.matter.standard.LevelControl
import com.google.home.matter.standard.OnOff
import com.google.home.matter.standard.OnOffLightDevice
import com.google.home.matter.standard.OnOffPluginUnitDevice
import com.google.home.matter.standard.Thermostat
import com.google.home.matter.standard.ThermostatDevice
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

enum class SmartDeviceKind {
    LIGHT,
    PLUG,
    FAN,
    THERMOSTAT,
    VACUUM
}

data class SmartLightScene(
    val id: String,
    val label: String,
    val brightnessPercent: Int,
    val warmthKelvin: Int,
    val turnOff: Boolean = false
) {
    companion object {
        val DEFAULT_SCENES = listOf(
            SmartLightScene("focus", "Focus", 95, 5200),
            SmartLightScene("chill", "Chill", 45, 2900),
            SmartLightScene("movie", "Movie", 15, 2400),
            SmartLightScene("off", "Off", 0, 2700, turnOff = true)
        )
    }
}

data class SmartDevice(
    val id: String,
    val roomId: String,
    val name: String,
    val kind: SmartDeviceKind,
    val isOn: Boolean = false,
    val brightnessPercent: Int = 80,
    val colorTempKelvin: Int = 3200,
    val colorArgb: Int? = null,
    val targetTempCelsius: Int? = null,
    val sleepTimerMinutes: Int? = null,
    val providerLabel: String = "Google Home"
)

data class SmartRoom(
    val id: String,
    val name: String,
    val devices: List<SmartDevice>
) {
    val lights: List<SmartDevice> get() = devices.filter { it.kind == SmartDeviceKind.LIGHT }
    val anyLightOn: Boolean get() = lights.any { it.isOn }
    val activeLightCount: Int get() = lights.count { it.isOn }
}

data class SmartHomeState(
    val isLinked: Boolean = false,
    val isConnecting: Boolean = false,
    val statusMessage: String = "Tap Connect to grant access to your Google Home, Tuya & SmartThings devices.",
    val rooms: List<SmartRoom> = emptyList(),
    val scenes: List<SmartLightScene> = SmartLightScene.DEFAULT_SCENES,
    val activeRoomId: String? = null
) {
    val totalLightsOn: Int get() = rooms.sumOf { it.activeLightCount }
}

/**
 * Live Google Home APIs Android SDK (`HomeClient`) repository.
 * Controls Tuya, Samsung SmartThings, and native Google Home devices linked in the user's Google Home app.
 */
class SmartHomeRepository(private val context: Context) {
    private val appContext = context.applicationContext
    private val _state = MutableStateFlow(SmartHomeState())
    val state: StateFlow<SmartHomeState> = _state.asStateFlow()

    private var homeClient: HomeClient? = null
    private var attachedScope: CoroutineScope? = null
    private var graphJob: Job? = null
    private val liveDevices = mutableMapOf<String, HomeDevice>()
    private val smartThingsDeviceIds = mutableSetOf<String>()
    private var smartThingsToken: String = ""
    private var smartThingsRefreshJob: Job? = null
    private var googleHomeRooms: List<SmartRoom> = emptyList()
    private var smartThingsRooms: List<SmartRoom> = emptyList()
    private var undoSnapshot: List<SmartRoom>? = null

    private fun getOrCreateClient(): HomeClient? = runCatching {
        homeClient ?: run {
            val registry = FactoryRegistry(
                traits = listOf(OnOff, LevelControl, ColorControl, Thermostat),
                types = listOf(
                    OnOffLightDevice,
                    DimmableLightDevice,
                    ColorTemperatureLightDevice,
                    ExtendedColorLightDevice,
                    OnOffPluginUnitDevice,
                    ThermostatDevice,
                    FanDevice
                )
            )
            val config = HomeConfig(
                coroutineContext = Dispatchers.IO,
                factoryRegistry = registry
            )
            Home.getClient(appContext, config).also { homeClient = it }
        }
    }.onFailure { err ->
        Log.w(TAG, "Google Home SDK init failed: ${err.message}")
    }.getOrNull()

    fun setScope(scope: CoroutineScope) {
        attachedScope = scope
    }

    fun attachActivity(activity: ComponentActivity, scope: CoroutineScope) {
        attachedScope = scope
        val client = getOrCreateClient() ?: run {
            _state.update {
                it.copy(
                    isLinked = false,
                    statusMessage = "Google Home APIs unavailable on this device."
                )
            }
            return
        }

        runCatching {
            client.registerActivityResultCallerForPermissions(activity)
        }.onFailure { err ->
            Log.w(TAG, "registerActivityResultCallerForPermissions failed: ${err.message}")
        }

        val homeErrorHandler = CoroutineExceptionHandler { _, throwable ->
            Log.e(TAG, "Google Home SDK coroutine error: ${throwable.message}", throwable)
            _state.update {
                it.copy(
                    isLinked = false,
                    isConnecting = false,
                    statusMessage = "Google Home unavailable: ${throwable.message ?: "SDK error"}"
                )
            }
        }
        scope.launch(homeErrorHandler) {
            runCatching {
                client.hasPermissions().collectLatest { permState ->
                    when (permState) {
                        PermissionsState.GRANTED -> {
                            _state.update { it.copy(isLinked = true, isConnecting = false, statusMessage = "Connected to Google Home") }
                            observeHomeGraph(client, scope)
                        }
                        PermissionsState.NOT_GRANTED -> {
                            _state.update {
                                it.copy(
                                    isLinked = false,
                                    isConnecting = false,
                                    statusMessage = "Tap Connect to authorize your Google Home, Tuya & SmartThings devices."
                                )
                            }
                        }
                        PermissionsState.PERMISSIONS_STATE_UNAVAILABLE -> {
                            _state.update {
                                it.copy(
                                    isLinked = false,
                                    isConnecting = false,
                                    statusMessage = "Google Home permissions unavailable. Check Google Play Services."
                                )
                            }
                        }
                        PermissionsState.PERMISSIONS_STATE_UNINITIALIZED -> Unit
                    }
                }
            }.onFailure { err ->
                Log.w(TAG, "hasPermissions flow error: ${err.message}")
                _state.update {
                    it.copy(isLinked = false, isConnecting = false, statusMessage = err.message ?: "Connection error")
                }
            }
        }
    }

    fun requestPermissions() {
        val client = getOrCreateClient() ?: return
        val scope = attachedScope ?: return
        _state.update { it.copy(isConnecting = true) }
        val reqErrorHandler = CoroutineExceptionHandler { _, throwable ->
            Log.e(TAG, "Google Home requestPermissions error: ${throwable.message}", throwable)
            _state.update {
                it.copy(
                    isConnecting = false,
                    statusMessage = "Could not connect: ${throwable.message ?: "SDK error"}"
                )
            }
        }
        scope.launch(reqErrorHandler) {
            runCatching {
                val result = client.requestPermissions(
                    ForcePermissionFlow.FORCE_LAUNCH
                )
                when (result.status) {
                    PermissionsResultStatus.SUCCESS -> {
                        _state.update { it.copy(isLinked = true, isConnecting = false, statusMessage = "Connected to Google Home") }
                        observeHomeGraph(client, scope)
                    }
                    PermissionsResultStatus.CANCELLED -> {
                        val detail = result.errorMessage?.takeIf { it.isNotBlank() }
                        _state.update {
                            it.copy(
                                isConnecting = false,
                                statusMessage = if (detail != null) {
                                    "CANCELLED: $detail"
                                } else {
                                    "CANCELLED (no detail returned)"
                                }
                            )
                        }
                    }
                    PermissionsResultStatus.ERROR -> {
                        _state.update {
                            it.copy(
                                isConnecting = false,
                                statusMessage = "ERROR: ${result.errorMessage ?: "Unknown"}"
                            )
                        }
                    }
                }
            }.onFailure { err ->
                val detail = if (err is HomeException) {
                    "HomeException code=${err.error.code} msg=${err.message}"
                } else {
                    "${err.javaClass.simpleName}: ${err.message}"
                }
                Log.w(TAG, "requestPermissions error: $detail")
                _state.update {
                    it.copy(isConnecting = false, statusMessage = detail)
                }
            }
        }
    }

    private fun observeHomeGraph(client: HomeClient, scope: CoroutineScope) {
        graphJob?.cancel()
        graphJob = scope.launch(Dispatchers.IO) {
            runCatching {
                client.structures().collectLatest { structureSet ->
                    val structure = structureSet.firstOrNull() ?: run {
                        _state.update {
                            it.copy(
                                isLinked = true,
                                rooms = emptyList(),
                                statusMessage = "No homes found in this Google account."
                            )
                        }
                        return@collectLatest
                    }
                    val roomMap = runCatching {
                        structure.rooms().list().associate { it.id.id to it.name }
                    }.getOrDefault(emptyMap())

                    structure.devices().collectLatest { deviceSet ->
                        liveDevices.clear()
                        val grouped = linkedMapOf<String, MutableList<SmartDevice>>()
                        deviceSet.forEach { hd ->
                            val devId = hd.id.id
                            liveDevices[devId] = hd
                            val mapped = mapHomeDevice(hd, roomMap) ?: return@forEach
                            grouped.getOrPut(mapped.roomId) { mutableListOf() }.add(mapped)
                        }
                        val builtRooms = grouped.entries.map { (rId, devs) ->
                            val rName = roomMap[rId] ?: "Other"
                            SmartRoom(id = rId, name = rName, devices = devs.sortedBy { it.name })
                        }.sortedBy { it.name }

                        _state.update { st ->
                            googleHomeRooms = builtRooms
                            val merged = mergeRooms(googleHomeRooms, smartThingsRooms)
                            st.copy(
                                isLinked = true,
                                isConnecting = false,
                                rooms = merged,
                                activeRoomId = st.activeRoomId ?: merged.firstOrNull()?.id
                            )
                        }
                    }
                }
            }.onFailure { err ->
                Log.w(TAG, "observeHomeGraph error: ${err.message}")
                _state.update { it.copy(statusMessage = err.message ?: "Error loading devices.") }
            }
        }
    }

    private suspend fun mapHomeDevice(device: HomeDevice, roomMap: Map<String, String>): SmartDevice? {
        val kind = when {
            device.has(ExtendedColorLightDevice) ||
                device.has(ColorTemperatureLightDevice) ||
                device.has(DimmableLightDevice) ||
                device.has(OnOffLightDevice) -> SmartDeviceKind.LIGHT
            device.has(ThermostatDevice) -> SmartDeviceKind.THERMOSTAT
            device.has(FanDevice) -> SmartDeviceKind.FAN
            device.has(OnOffPluginUnitDevice) -> SmartDeviceKind.PLUG
            else -> return null
        }

        val onOffState = runCatching {
            when {
                device.has(ExtendedColorLightDevice) -> device.type(ExtendedColorLightDevice).first().standardTraits.onOff?.onOff
                device.has(ColorTemperatureLightDevice) -> device.type(ColorTemperatureLightDevice).first().standardTraits.onOff?.onOff
                device.has(DimmableLightDevice) -> device.type(DimmableLightDevice).first().standardTraits.onOff?.onOff
                device.has(OnOffLightDevice) -> device.type(OnOffLightDevice).first().standardTraits.onOff?.onOff
                device.has(OnOffPluginUnitDevice) -> device.type(OnOffPluginUnitDevice).first().standardTraits.onOff?.onOff
                else -> false
            }
        }.getOrDefault(false) ?: false

        val levelRaw = runCatching {
            when {
                device.has(ExtendedColorLightDevice) -> device.type(ExtendedColorLightDevice).first().standardTraits.levelControl?.currentLevel
                device.has(ColorTemperatureLightDevice) -> device.type(ColorTemperatureLightDevice).first().standardTraits.levelControl?.currentLevel
                device.has(DimmableLightDevice) -> device.type(DimmableLightDevice).first().standardTraits.levelControl?.currentLevel
                else -> null
            }
        }.getOrNull()
        val brightnessPct = if (levelRaw != null) {
            ((levelRaw.toInt() and 0xFF) * 100 / 254).coerceIn(0, 100)
        } else 80

        val rId = roomMap.keys.firstOrNull { roomKey ->
            runCatching { device.roomId?.id == roomKey }.getOrDefault(false)
        } ?: runCatching { device.roomId?.id }.getOrNull() ?: "other"

        return SmartDevice(
            id = device.id.id,
            roomId = rId,
            name = device.name,
            kind = kind,
            isOn = onOffState,
            brightnessPercent = brightnessPct,
            colorTempKelvin = 3200,
            providerLabel = "Google Home"
        )
    }

    private fun dispatchOnOff(deviceId: String, turnOn: Boolean) {
        if (deviceId in smartThingsDeviceIds && smartThingsToken.isNotBlank()) {
            dispatchSmartThingsCommand(
                deviceId = deviceId.removePrefix("st:"),
                capability = "switch",
                command = if (turnOn) "on" else "off"
            )
            return
        }
        val hd = liveDevices[deviceId] ?: return
        attachedScope?.launch(Dispatchers.IO) {
            runCatching {
                val trait: OnOff? = when {
                    hd.has(ExtendedColorLightDevice) -> hd.type(ExtendedColorLightDevice).first().standardTraits.onOff
                    hd.has(ColorTemperatureLightDevice) -> hd.type(ColorTemperatureLightDevice).first().standardTraits.onOff
                    hd.has(DimmableLightDevice) -> hd.type(DimmableLightDevice).first().standardTraits.onOff
                    hd.has(OnOffLightDevice) -> hd.type(OnOffLightDevice).first().standardTraits.onOff
                    hd.has(OnOffPluginUnitDevice) -> hd.type(OnOffPluginUnitDevice).first().standardTraits.onOff
                    else -> null
                }
                if (turnOn) trait?.on() else trait?.off()
            }.onFailure { err ->
                Log.w(TAG, "dispatchOnOff($deviceId) failed: ${err.message}")
            }
        }
    }

    private fun dispatchBrightness(deviceId: String, percent: Int) {
        if (deviceId in smartThingsDeviceIds && smartThingsToken.isNotBlank()) {
            val clamped = percent.coerceIn(0, 100)
            dispatchSmartThingsCommand(
                deviceId = deviceId.removePrefix("st:"),
                capability = "switchLevel",
                command = "setLevel",
                arguments = JSONArray().put(clamped)
            )
            return
        }
        val hd = liveDevices[deviceId] ?: return
        val level = ((percent.coerceIn(0, 100) * 254) / 100).toUByte()
        attachedScope?.launch(Dispatchers.IO) {
            runCatching {
                val trait: LevelControl? = when {
                    hd.has(ExtendedColorLightDevice) -> hd.type(ExtendedColorLightDevice).first().standardTraits.levelControl
                    hd.has(ColorTemperatureLightDevice) -> hd.type(ColorTemperatureLightDevice).first().standardTraits.levelControl
                    hd.has(DimmableLightDevice) -> hd.type(DimmableLightDevice).first().standardTraits.levelControl
                    else -> null
                }
                trait?.moveToLevelWithOnOff(
                    level = level,
                    transitionTime = 2u,
                    optionsMask = com.google.home.matter.standard.LevelControlTrait.OptionsBitmap(),
                    optionsOverride = com.google.home.matter.standard.LevelControlTrait.OptionsBitmap()
                )
            }.onFailure { err ->
                Log.w(TAG, "dispatchBrightness($deviceId) failed: ${err.message}")
            }
        }
    }

    fun toggleDevice(deviceId: String) {
        var nextOn = false
        _state.update { current ->
            val updatedRooms = current.rooms.map { room ->
                room.copy(
                    devices = room.devices.map { dev ->
                        if (dev.id == deviceId) {
                            nextOn = !dev.isOn
                            dev.copy(isOn = nextOn)
                        } else dev
                    }
                )
            }
            current.copy(rooms = updatedRooms)
        }
        dispatchOnOff(deviceId, nextOn)
    }

    fun toggleRoomLights(roomId: String) {
        val targetRoom = _state.value.rooms.firstOrNull { it.id == roomId } ?: return
        val turnOn = !targetRoom.anyLightOn
        val affectedIds = targetRoom.lights.map { it.id }
        _state.update { current ->
            current.copy(
                rooms = current.rooms.map { room ->
                    if (room.id != roomId) room
                    else room.copy(
                        devices = room.devices.map { dev ->
                            if (dev.kind == SmartDeviceKind.LIGHT) dev.copy(isOn = turnOn) else dev
                        }
                    )
                }
            )
        }
        affectedIds.forEach { dispatchOnOff(it, turnOn) }
    }

    fun setDeviceBrightness(deviceId: String, percent: Int) {
        val clamped = percent.coerceIn(0, 100)
        _state.update { current ->
            current.copy(
                rooms = current.rooms.map { room ->
                    room.copy(
                        devices = room.devices.map { dev ->
                            if (dev.id == deviceId) dev.copy(brightnessPercent = clamped, isOn = clamped > 0) else dev
                        }
                    )
                }
            )
        }
        dispatchBrightness(deviceId, clamped)
    }

    fun setDeviceColorTemp(deviceId: String, kelvin: Int) {
        val clamped = kelvin.coerceIn(2200, 6500)
        _state.update { current ->
            current.copy(
                rooms = current.rooms.map { room ->
                    room.copy(
                        devices = room.devices.map { dev ->
                            if (dev.id == deviceId) dev.copy(colorTempKelvin = clamped, colorArgb = null) else dev
                        }
                    )
                }
            )
        }
    }

    fun setDeviceColor(deviceId: String, colorArgb: Int?) {
        _state.update { current ->
            current.copy(
                rooms = current.rooms.map { room ->
                    room.copy(
                        devices = room.devices.map { dev ->
                            if (dev.id == deviceId) dev.copy(colorArgb = colorArgb, isOn = true) else dev
                        }
                    )
                }
            )
        }
    }

    fun setSleepTimer(deviceId: String, minutes: Int?) {
        _state.update { current ->
            current.copy(
                rooms = current.rooms.map { room ->
                    room.copy(
                        devices = room.devices.map { dev ->
                            if (dev.id == deviceId) dev.copy(sleepTimerMinutes = minutes) else dev
                        }
                    )
                }
            )
        }
    }

    fun adjustThermostat(deviceId: String, deltaCelsius: Int) {
        _state.update { current ->
            current.copy(
                rooms = current.rooms.map { room ->
                    room.copy(
                        devices = room.devices.map { dev ->
                            if (dev.id == deviceId && dev.targetTempCelsius != null) {
                                dev.copy(targetTempCelsius = (dev.targetTempCelsius + deltaCelsius).coerceIn(16, 30))
                            } else dev
                        }
                    )
                }
            )
        }
    }

    fun turnAllLightsOff(): Boolean {
        val current = _state.value
        if (current.totalLightsOn == 0) return false
        undoSnapshot = current.rooms
        val lightIds = current.rooms.flatMap { it.lights }.map { it.id }
        _state.update { st ->
            st.copy(
                rooms = st.rooms.map { room ->
                    room.copy(
                        devices = room.devices.map { dev ->
                            if (dev.kind == SmartDeviceKind.LIGHT) dev.copy(isOn = false) else dev
                        }
                    )
                }
            )
        }
        lightIds.forEach { dispatchOnOff(it, false) }
        return true
    }

    fun undoLastAllOff() {
        val snap = undoSnapshot ?: return
        undoSnapshot = null
        _state.update { it.copy(rooms = snap) }
        snap.flatMap { it.lights }.filter { it.isOn }.forEach { dispatchOnOff(it.id, true) }
    }

    fun applyScene(scene: SmartLightScene, roomId: String? = null) {
        val targets = _state.value.rooms
            .filter { roomId == null || it.id == roomId }
            .flatMap { it.lights }
            .map { it.id }

        _state.update { current ->
            current.copy(
                rooms = current.rooms.map { room ->
                    if (roomId != null && room.id != roomId) room
                    else room.copy(
                        devices = room.devices.map { dev ->
                            if (dev.kind != SmartDeviceKind.LIGHT) dev
                            else if (scene.turnOff) dev.copy(isOn = false)
                            else dev.copy(
                                isOn = true,
                                brightnessPercent = scene.brightnessPercent,
                                colorTempKelvin = scene.warmthKelvin
                            )
                        }
                    )
                }
            )
        }
        if (scene.turnOff) {
            targets.forEach { dispatchOnOff(it, false) }
        } else {
            targets.forEach { dispatchBrightness(it, scene.brightnessPercent) }
        }
    }

    fun openGoogleHomeApp() {
        requestPermissions()
    }

    fun updateSmartThingsToken(token: String) {
        val clean = token.trim()
        if (clean == smartThingsToken) return
        smartThingsToken = clean
        if (clean.isEmpty()) {
            smartThingsDeviceIds.clear()
            smartThingsRooms = emptyList()
            val merged = mergeRooms(googleHomeRooms, emptyList())
            _state.update { st ->
                st.copy(
                    isLinked = googleHomeRooms.isNotEmpty(),
                    rooms = merged,
                    statusMessage = if (googleHomeRooms.isNotEmpty()) "Connected to Google Home"
                    else "Tap Connect to authorize your Google Home, or add a SmartThings token in Settings."
                )
            }
        } else {
            refreshSmartThings()
        }
    }

    fun refreshSmartThings() {
        val token = smartThingsToken.trim()
        if (token.isEmpty()) {
            _state.update {
                it.copy(statusMessage = "Enter a SmartThings Personal Access Token in Settings.")
            }
            return
        }
        val scope = attachedScope ?: return
        smartThingsRefreshJob?.cancel()
        _state.update { it.copy(isConnecting = true, statusMessage = "Syncing SmartThings devices...") }
        smartThingsRefreshJob = scope.launch(Dispatchers.IO) {
            runCatching {
                val roomNames = fetchSmartThingsRoomNames(token)
                val body = smartThingsRequest(token, "GET", "https://api.smartthings.com/v1/devices")
                val items = JSONObject(body).optJSONArray("items") ?: JSONArray()
                val grouped = linkedMapOf<String, MutableList<SmartDevice>>()
                val newIds = mutableSetOf<String>()

                for (i in 0 until items.length()) {
                    val item = items.optJSONObject(i) ?: continue
                    val rawId = item.optString("deviceId").takeIf { it.isNotBlank() } ?: continue
                    val name = item.optString("label").ifBlank { item.optString("name", "Device") }
                    val roomId = item.optString("roomId").ifBlank { "st_other" }
                    val caps = mutableSetOf<String>()
                    val components = item.optJSONArray("components") ?: JSONArray()
                    for (c in 0 until components.length()) {
                        val comp = components.optJSONObject(c) ?: continue
                        val cArr = comp.optJSONArray("capabilities") ?: JSONArray()
                        for (k in 0 until cArr.length()) {
                            cArr.optJSONObject(k)?.optString("id")?.let { caps.add(it) }
                        }
                    }
                    if ("switch" !in caps && "switchLevel" !in caps && "thermostatCoolingSetpoint" !in caps && "fanSpeed" !in caps) {
                        continue
                    }
                    val categoryName = components.optJSONObject(0)
                        ?.optJSONArray("categories")
                        ?.optJSONObject(0)
                        ?.optString("name")
                        ?.lowercase()
                        .orEmpty()
                    val kind = when {
                        "light" in categoryName || "bulb" in categoryName || "lamp" in name.lowercase() || "light" in name.lowercase() || "luz" in name.lowercase() -> SmartDeviceKind.LIGHT
                        "thermostat" in categoryName || "thermostatCoolingSetpoint" in caps -> SmartDeviceKind.THERMOSTAT
                        "fan" in categoryName || "fanSpeed" in caps -> SmartDeviceKind.FAN
                        "switchLevel" in caps -> SmartDeviceKind.LIGHT
                        else -> SmartDeviceKind.PLUG
                    }
                    val (isOn, levelPct) = fetchSmartThingsStatus(token, rawId)
                    val prefixedId = "st:$rawId"
                    newIds.add(prefixedId)
                    val dev = SmartDevice(
                        id = prefixedId,
                        roomId = "st:$roomId",
                        name = name,
                        kind = kind,
                        isOn = isOn,
                        brightnessPercent = levelPct,
                        colorTempKelvin = 3200,
                        providerLabel = "SmartThings"
                    )
                    grouped.getOrPut(dev.roomId) { mutableListOf() }.add(dev)
                }

                smartThingsDeviceIds.clear()
                smartThingsDeviceIds.addAll(newIds)
                smartThingsRooms = grouped.entries.map { (rId, devs) ->
                    val rawRoomId = rId.removePrefix("st:")
                    SmartRoom(
                        id = rId,
                        name = roomNames[rawRoomId] ?: "SmartThings",
                        devices = devs.sortedBy { it.name }
                    )
                }.sortedBy { it.name }

                val merged = mergeRooms(googleHomeRooms, smartThingsRooms)
                _state.update { st ->
                    st.copy(
                        isLinked = merged.isNotEmpty() || googleHomeRooms.isNotEmpty() || newIds.isNotEmpty(),
                        isConnecting = false,
                        rooms = merged,
                        activeRoomId = st.activeRoomId ?: merged.firstOrNull()?.id,
                        statusMessage = if (newIds.isNotEmpty()) {
                            "SmartThings connected (${newIds.size} device${if (newIds.size == 1) "" else "s"})"
                        } else {
                            "SmartThings connected — no controllable lights/switches found."
                        }
                    )
                }
            }.onFailure { err ->
                Log.w(TAG, "refreshSmartThings failed: ${err.message}")
                _state.update { st ->
                    st.copy(
                        isConnecting = false,
                        statusMessage = "SmartThings error: ${err.message ?: "Request failed"}"
                    )
                }
            }
        }
    }

    private fun fetchSmartThingsRoomNames(token: String): Map<String, String> {
        val result = mutableMapOf<String, String>()
        runCatching {
            val locBody = smartThingsRequest(token, "GET", "https://api.smartthings.com/v1/locations")
            val locs = JSONObject(locBody).optJSONArray("items") ?: return result
            for (i in 0 until locs.length()) {
                val locId = locs.optJSONObject(i)?.optString("locationId") ?: continue
                if (locId.isBlank()) continue
                val roomsBody = smartThingsRequest(token, "GET", "https://api.smartthings.com/v1/locations/$locId/rooms")
                val rooms = JSONObject(roomsBody).optJSONArray("items") ?: continue
                for (r in 0 until rooms.length()) {
                    val roomObj = rooms.optJSONObject(r) ?: continue
                    val id = roomObj.optString("roomId")
                    val name = roomObj.optString("name")
                    if (id.isNotBlank() && name.isNotBlank()) result[id] = name
                }
            }
        }
        return result
    }

    private fun fetchSmartThingsStatus(token: String, rawDeviceId: String): Pair<Boolean, Int> {
        return runCatching {
            val body = smartThingsRequest(token, "GET", "https://api.smartthings.com/v1/devices/$rawDeviceId/status")
            val main = JSONObject(body).optJSONObject("components")?.optJSONObject("main")
            val switchVal = main?.optJSONObject("switch")?.optJSONObject("switch")?.optString("value")
            val levelVal = main?.optJSONObject("switchLevel")?.optJSONObject("level")?.optInt("value", 80) ?: 80
            (switchVal == "on") to levelVal.coerceIn(0, 100)
        }.getOrDefault(false to 80)
    }

    private fun dispatchSmartThingsCommand(
        deviceId: String,
        capability: String,
        command: String,
        arguments: JSONArray? = null
    ) {
        val token = smartThingsToken.trim()
        if (token.isEmpty()) return
        attachedScope?.launch(Dispatchers.IO) {
            runCatching {
                val cmdObj = JSONObject()
                    .put("component", "main")
                    .put("capability", capability)
                    .put("command", command)
                if (arguments != null) cmdObj.put("arguments", arguments)
                val payload = JSONObject().put("commands", JSONArray().put(cmdObj)).toString()
                smartThingsRequest(
                    token = token,
                    method = "POST",
                    urlString = "https://api.smartthings.com/v1/devices/$deviceId/commands",
                    jsonBody = payload
                )
            }.onFailure { err ->
                Log.w(TAG, "dispatchSmartThingsCommand($deviceId) failed: ${err.message}")
            }
        }
    }

    private fun smartThingsRequest(
        token: String,
        method: String,
        urlString: String,
        jsonBody: String? = null
    ): String {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 8000
            readTimeout = 8000
            setRequestProperty("Authorization", "Bearer $token")
            setRequestProperty("Accept", "application/json")
            if (jsonBody != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
            }
        }
        return try {
            if (jsonBody != null) {
                conn.outputStream.use { it.write(jsonBody.toByteArray(Charsets.UTF_8)) }
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code")
            }
            text
        } finally {
            conn.disconnect()
        }
    }

    private fun mergeRooms(googleRooms: List<SmartRoom>, stRooms: List<SmartRoom>): List<SmartRoom> {
        if (stRooms.isEmpty()) return googleRooms
        if (googleRooms.isEmpty()) return stRooms
        val byName = linkedMapOf<String, MutableList<SmartDevice>>()
        val displayNames = mutableMapOf<String, String>()
        val ids = mutableMapOf<String, String>()
        (googleRooms + stRooms).forEach { room ->
            val key = room.name.trim().lowercase()
            displayNames.putIfAbsent(key, room.name)
            ids.putIfAbsent(key, room.id)
            byName.getOrPut(key) { mutableListOf() }.addAll(room.devices)
        }
        return byName.entries.map { (key, devs) ->
            SmartRoom(
                id = ids[key] ?: key,
                name = displayNames[key] ?: key,
                devices = devs.sortedBy { it.name }
            )
        }.sortedBy { it.name }
    }

    companion object {
        private const val TAG = "SmartHomeRepository"
    }
}
