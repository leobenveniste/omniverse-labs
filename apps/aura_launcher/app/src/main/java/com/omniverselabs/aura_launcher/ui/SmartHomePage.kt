package com.omniverselabs.aura_launcher.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Power
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.omniverselabs.aura_launcher.data.SmartDevice
import com.omniverselabs.aura_launcher.data.SmartDeviceKind
import com.omniverselabs.aura_launcher.data.SmartHomeState
import com.omniverselabs.aura_launcher.data.SmartLightScene
import com.omniverselabs.aura_launcher.data.SmartRoom
import com.omniverselabs.aura_launcher.ui.components.AuraActionIconButton
import com.omniverselabs.aura_launcher.ui.components.AuraEmptyStateCard
import com.omniverselabs.aura_launcher.ui.components.AuraPageHeader
import com.omniverselabs.aura_launcher.ui.components.AuraSectionChip
import com.omniverselabs.aura_launcher.ui.components.AuraSubPageHeader
import com.omniverselabs.aura_launcher.ui.components.AuraTonalCard
import com.omniverselabs.aura_launcher.ui.components.auraGroupedCardShape
import com.omniverselabs.aura_launcher.ui.theme.AuraMotion
import com.omniverselabs.aura_launcher.ui.theme.AuraSpacing
import com.omniverselabs.aura_launcher.ui.theme.auraInteractive

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmartHomePage(
    state: SmartHomeState,
    favoriteDeviceIds: Set<String>,
    hiddenDeviceIds: Set<String>,
    collapsedRoomIds: Set<String>,
    onToggleDevice: (String) -> Unit,
    onToggleRoomLights: (String) -> Unit,
    onSetBrightness: (String, Int) -> Unit,
    onSetColorTemp: (String, Int) -> Unit,
    onSetColor: (String, Int?) -> Unit,
    onSetSleepTimer: (String, Int?) -> Unit,
    onAdjustThermostat: (String, Int) -> Unit,
    onApplyScene: (SmartLightScene, String?) -> Unit,
    onAllLightsOff: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onToggleCollapsedRoom: (String) -> Unit,
    onOpenGoogleHome: () -> Unit,
    onLongPressEmpty: () -> Unit,
    accentColor: Color = Color.Unspecified,
    isVisible: Boolean = true,
    idleAnimationsEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    var detailDevice by remember { mutableStateOf<SmartDevice?>(null) }
    var isEditMode by remember { mutableStateOf(false) }

    val allDevices = remember(state.rooms, hiddenDeviceIds) {
        state.rooms.flatMap { it.devices }.filter { it.id !in hiddenDeviceIds }
    }
    val favoriteDevices = remember(allDevices, favoriteDeviceIds) {
        allDevices.filter { it.id in favoriteDeviceIds }
    }
    val lightsOnCount = state.totalLightsOn

    Column(
        modifier = modifier
            .fillMaxSize()
            .auraInteractive(
                pressedScale = 1f,
                onLongClick = onLongPressEmpty,
                onClick = {}
            )
            .padding(start = AuraSpacing.md, end = AuraSpacing.md, top = 0.dp, bottom = AuraSpacing.md)
    ) {
        val resolvedAccent = if (accentColor != Color.Unspecified) accentColor else MaterialTheme.colorScheme.primary
        AuraSubPageHeader(
            title = "Smart Home",
            accentColor = resolvedAccent,
            leadingIcon = if (lightsOnCount > 0) Icons.Rounded.Lightbulb else Icons.Rounded.Home,
            actions = {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .auraInteractive(pressedScale = 0.92f) { isEditMode = !isEditMode },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Customize Smart Home",
                        tint = if (isEditMode) resolvedAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }
                if (state.isLinked && lightsOnCount > 0) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .auraInteractive(pressedScale = 0.92f, onClick = onAllLightsOff),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PowerSettingsNew,
                            contentDescription = "Turn all lights off",
                            tint = resolvedAccent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.size(40.dp))
                }
            }
        )
        Spacer(modifier = Modifier.height(AuraSpacing.sm))

        Spacer(modifier = Modifier.height(AuraSpacing.xs))

        if (!state.isLinked) {
            AuraEmptyStateCard(
                icon = Icons.Rounded.Home,
                title = "Connect Google Home",
                subtitle = state.statusMessage,
                actionLabel = if (state.isConnecting) "..." else "Connect",
                onAction = onOpenGoogleHome
            )
        } else {
            val currentHour = remember { java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY) }
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .animateContentSize(animationSpec = AuraMotion.expressiveSpec()),
                contentPadding = PaddingValues(bottom = AuraSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(AuraSpacing.md)
            ) {
                // Night Check Banner (subtle prompt after 22:00 if lights are still on)
                if (lightsOnCount > 0 && (currentHour >= 22 || currentHour < 5)) {
                    item(key = "night_check_banner") {
                        AuraEmptyStateCard(
                            icon = Icons.Rounded.PowerSettingsNew,
                            title = "Night Check · $lightsOnCount lights on",
                            subtitle = "Ready for bed? Turn off everything with one tap.",
                            actionLabel = "All Off",
                            onAction = onAllLightsOff
                        )
                    }
                }

                // Scene Strip (Focus · Chill · Movie · Off)
                item(key = "scenes_strip") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(AuraSpacing.xs)
                    ) {
                        state.scenes.forEach { scene ->
                            val chipBg = if (scene.turnOff) {
                                MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.90f)
                            } else {
                                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.92f)
                            }
                            val chipFg = if (scene.turnOff) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            }
                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(chipBg)
                                    .auraInteractive { onApplyScene(scene, null) }
                                    .padding(horizontal = AuraSpacing.md, vertical = AuraSpacing.xs),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(AuraSpacing.xs)
                            ) {
                                Icon(
                                    imageVector = if (scene.turnOff) Icons.Rounded.PowerSettingsNew else Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = chipFg,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = scene.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = chipFg
                                )
                            }
                        }
                    }
                }

                // Pinned Favorites Row
                if (favoriteDevices.isNotEmpty()) {
                    item(key = "favorites_section") {
                        Column(verticalArrangement = Arrangement.spacedBy(AuraSpacing.xs)) {
                            AuraSectionChip(label = "FAVORITES", highlighted = true)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(AuraSpacing.xs)
                            ) {
                                favoriteDevices.forEach { dev ->
                                    val favBg by animateColorAsState(
                                        targetValue = if (dev.isOn) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.90f)
                                        },
                                        animationSpec = AuraMotion.expressiveSpec(),
                                        label = "fav_bg_${dev.id}"
                                    )
                                    val favFg by animateColorAsState(
                                        targetValue = if (dev.isOn) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                        animationSpec = AuraMotion.expressiveSpec(),
                                        label = "fav_fg_${dev.id}"
                                    )
                                    val favRadius = com.omniverselabs.aura_launcher.ui.theme.LocalAuraCornerRadius.current
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(favRadius))
                                            .background(favBg)
                                            .auraInteractive(
                                                onLongClick = { detailDevice = dev },
                                                onClick = { onToggleDevice(dev.id) }
                                            )
                                            .padding(horizontal = AuraSpacing.md, vertical = AuraSpacing.sm),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(AuraSpacing.xs)
                                    ) {
                                        Icon(
                                            imageVector = deviceIcon(dev),
                                            contentDescription = null,
                                            tint = favFg,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = dev.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = favFg,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Collapsible Room Cards with 1-tap Master Toggle & Inline Brightness Sliders
                state.rooms.forEach { room ->
                    item(key = "room_${room.id}") {
                        val visibleDevices = room.devices.filter { it.id !in hiddenDeviceIds }
                        if (visibleDevices.isNotEmpty()) {
                            RoomControlSection(
                                room = room,
                                devices = visibleDevices,
                                isExpanded = room.id !in collapsedRoomIds,
                                favoriteDeviceIds = favoriteDeviceIds,
                                isEditMode = isEditMode,
                                onToggleExpand = { onToggleCollapsedRoom(room.id) },
                                onToggleRoomLights = { onToggleRoomLights(room.id) },
                                onToggleDevice = onToggleDevice,
                                onSetBrightness = onSetBrightness,
                                onAdjustThermostat = onAdjustThermostat,
                                onToggleFavorite = onToggleFavorite,
                                onOpenDetail = { detailDevice = it }
                            )
                        }
                    }
                }
            }
        }
    }

    // Long-Press Light Detail Sheet (Fine Brightness, Warm/Cool Temp, Color Dots, Sleep Timer)
    val selected = detailDevice?.let { current ->
        allDevices.firstOrNull { it.id == current.id } ?: current
    }
    if (selected != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { detailDevice = null },
            sheetState = sheetState,
            contentWindowInsets = { androidx.compose.foundation.layout.WindowInsets(0) },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            com.omniverselabs.aura_launcher.ui.components.HideDialogStatusBar()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = AuraSpacing.md)
                    .padding(bottom = AuraSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(AuraSpacing.md)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = selected.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = selected.providerLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(AuraSpacing.xs)) {
                        AuraActionIconButton(
                            icon = if (selected.id in favoriteDeviceIds) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                            contentDescription = "Favorite",
                            emphasized = selected.id in favoriteDeviceIds,
                            onClick = { onToggleFavorite(selected.id) }
                        )
                        Switch(
                            checked = selected.isOn,
                            onCheckedChange = { onToggleDevice(selected.id) }
                        )
                    }
                }

                if (selected.kind == SmartDeviceKind.LIGHT) {
                    AuraTonalCard(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Brightness", style = MaterialTheme.typography.bodyMedium)
                            Text("${selected.brightnessPercent}%", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                        }
                        Slider(
                            value = selected.brightnessPercent.toFloat(),
                            onValueChange = { onSetBrightness(selected.id, it.toInt()) },
                            valueRange = 0f..100f
                        )
                        Spacer(modifier = Modifier.height(AuraSpacing.xs))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Color Temperature", style = MaterialTheme.typography.bodyMedium)
                            Text("${selected.colorTempKelvin}K", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                        }
                        Slider(
                            value = selected.colorTempKelvin.toFloat(),
                            onValueChange = { onSetColorTemp(selected.id, it.toInt()) },
                            valueRange = 2200f..6500f
                        )
                        Spacer(modifier = Modifier.height(AuraSpacing.xs))
                        Text("Preset Colors", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(AuraSpacing.xs))
                        val presetColors = listOf(
                            0xFFFFD8A8.toInt(),
                            0xFFFFA94D.toInt(),
                            0xFFFF8787.toInt(),
                            0xFFD0BFFF.toInt(),
                            0xFF74C0FC.toInt(),
                            0xFF8CE99A.toInt()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(AuraSpacing.sm)) {
                            presetColors.forEach { argb ->
                                val isPicked = selected.colorArgb == argb
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(Color(argb))
                                        .then(
                                            if (isPicked) {
                                                Modifier.border(2.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                            } else Modifier
                                        )
                                        .auraInteractive { onSetColor(selected.id, argb) }
                                )
                            }
                        }
                    }
                }

                // Sleep Timer Strip
                Column(verticalArrangement = Arrangement.spacedBy(AuraSpacing.xs)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(AuraSpacing.xs)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (selected.sleepTimerMinutes != null) {
                                "Auto-off in ${selected.sleepTimerMinutes}m"
                            } else "Sleep Timer",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(AuraSpacing.xs)) {
                        listOf(15, 30, 60, 120).forEach { mins ->
                            val isActive = selected.sleepTimerMinutes == mins
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(
                                        if (isActive) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surfaceContainerHigh
                                    )
                                    .auraInteractive {
                                        onSetSleepTimer(selected.id, if (isActive) null else mins)
                                    }
                                    .padding(horizontal = AuraSpacing.sm, vertical = AuraSpacing.xs)
                            ) {
                                Text(
                                    text = if (mins >= 60) "${mins / 60}h" else "${mins}m",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isActive) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurface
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
private fun RoomControlSection(
    room: SmartRoom,
    devices: List<SmartDevice>,
    isExpanded: Boolean,
    favoriteDeviceIds: Set<String>,
    isEditMode: Boolean,
    onToggleExpand: () -> Unit,
    onToggleRoomLights: () -> Unit,
    onToggleDevice: (String) -> Unit,
    onSetBrightness: (String, Int) -> Unit,
    onAdjustThermostat: (String, Int) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onOpenDetail: (SmartDevice) -> Unit
) {
    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 0f else -90f,
        animationSpec = AuraMotion.expressiveSpec(),
        label = "room_chevron_${room.id}"
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(AuraSpacing.xxs)
    ) {
        val roomCorner = (com.omniverselabs.aura_launcher.ui.theme.LocalAuraCornerRadius.current * 0.8f).coerceAtLeast(8.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(roomCorner))
                .clickable(onClick = onToggleExpand)
                .padding(vertical = AuraSpacing.xxs),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AuraSpacing.xs)
            ) {
                AuraSectionChip(
                    label = room.name.uppercase(),
                    highlighted = room.anyLightOn,
                    trailingDotColor = if (room.anyLightOn) MaterialTheme.colorScheme.primary else null
                )
                Icon(
                    imageVector = Icons.Rounded.ExpandMore,
                    contentDescription = if (isExpanded) "Collapse" else "Expand",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(18.dp)
                        .rotate(chevronRotation)
                )
            }
            if (room.lights.isNotEmpty()) {
                Switch(
                    checked = room.anyLightOn,
                    onCheckedChange = { onToggleRoomLights() }
                )
            }
        }

        AnimatedVisibility(
            visible = isExpanded,
            enter = expandVertically(AuraMotion.expressiveSpec()) + fadeIn(),
            exit = shrinkVertically(AuraMotion.expressiveSpec()) + fadeOut()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(AuraSpacing.xxs)) {
                devices.forEachIndexed { idx, device ->
                    SmartDeviceRow(
                        device = device,
                        shape = auraGroupedCardShape(idx, devices.size),
                        isFavorite = device.id in favoriteDeviceIds,
                        isEditMode = isEditMode,
                        onToggle = { onToggleDevice(device.id) },
                        onSetBrightness = { onSetBrightness(device.id, it) },
                        onAdjustThermostat = { onAdjustThermostat(device.id, it) },
                        onToggleFavorite = { onToggleFavorite(device.id) },
                        onLongPress = { onOpenDetail(device) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SmartDeviceRow(
    device: SmartDevice,
    shape: androidx.compose.ui.graphics.Shape,
    isFavorite: Boolean,
    isEditMode: Boolean,
    onToggle: () -> Unit,
    onSetBrightness: (Int) -> Unit,
    onAdjustThermostat: (Int) -> Unit,
    onToggleFavorite: () -> Unit,
    onLongPress: () -> Unit
) {
    val activeGlow = device.colorArgb?.let { Color(it).copy(alpha = 0.28f) }
        ?: MaterialTheme.colorScheme.primary.copy(alpha = 0.92f)
    val breathAlpha = if (device.isOn) {
        androidx.compose.animation.core.rememberInfiniteTransition(label = "light_breath_${device.id}")
            .animateFloat(
                initialValue = 0.85f,
                targetValue = 1.0f,
                animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                    animation = androidx.compose.animation.core.tween(2400),
                    repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
                ),
                label = "light_alpha_${device.id}"
            ).value
    } else 1f
    val bg by animateColorAsState(
        targetValue = if (device.isOn) activeGlow.copy(alpha = (activeGlow.alpha * breathAlpha).coerceIn(0f, 1f))
        else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.90f),
        animationSpec = AuraMotion.expressiveSpec(),
        label = "device_bg_${device.id}"
    )
    val fg by animateColorAsState(
        targetValue = if (device.isOn && device.colorArgb == null) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        animationSpec = AuraMotion.expressiveSpec(),
        label = "device_fg_${device.id}"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bg)
            .animateContentSize(animationSpec = AuraMotion.expressiveSpec())
            .auraInteractive(
                pressedScale = 0.98f,
                onLongClick = onLongPress,
                onClick = onToggle
            )
            .padding(horizontal = AuraSpacing.md, vertical = AuraSpacing.sm)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AuraSpacing.sm)
        ) {
            Icon(
                imageVector = deviceIcon(device),
                contentDescription = device.name,
                tint = fg,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = device.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = fg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = when {
                        device.kind == SmartDeviceKind.THERMOSTAT && device.targetTempCelsius != null ->
                            "${device.targetTempCelsius}°C · ${device.providerLabel}"
                        device.kind == SmartDeviceKind.LIGHT && device.isOn ->
                            "${device.brightnessPercent}% · ${device.colorTempKelvin}K"
                        device.sleepTimerMinutes != null ->
                            "Off in ${device.sleepTimerMinutes}m"
                        else -> device.providerLabel
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = fg.copy(alpha = 0.78f),
                    maxLines = 1
                )
            }
            if (isEditMode) {
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    contentDescription = "Pin to Favorites",
                    tint = fg,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .auraInteractive(onClick = onToggleFavorite)
                        .padding(4.dp)
                )
            } else if (device.kind == SmartDeviceKind.THERMOSTAT && device.targetTempCelsius != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(AuraSpacing.xxs)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.6f))
                            .auraInteractive { onAdjustThermostat(-1) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Cooler", tint = fg, modifier = Modifier.size(16.dp))
                    }
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.6f))
                            .auraInteractive { onAdjustThermostat(1) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Warmer", tint = fg, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        // Hassle-free direct inline brightness slider on ON lights
        AnimatedVisibility(
            visible = device.kind == SmartDeviceKind.LIGHT && device.isOn,
            enter = expandVertically(AuraMotion.expressiveSpec()) + fadeIn(),
            exit = shrinkVertically(AuraMotion.expressiveSpec()) + fadeOut()
        ) {
            Slider(
                value = device.brightnessPercent.toFloat(),
                onValueChange = { onSetBrightness(it.toInt()) },
                valueRange = 1f..100f,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = AuraSpacing.xxs)
            )
        }
    }
}

private fun deviceIcon(device: SmartDevice) = when (device.kind) {
    SmartDeviceKind.LIGHT -> if (device.isOn) Icons.Rounded.Lightbulb else Icons.Outlined.Lightbulb
    SmartDeviceKind.PLUG -> Icons.Rounded.Power
    SmartDeviceKind.FAN -> Icons.Rounded.AutoAwesome
    SmartDeviceKind.THERMOSTAT -> Icons.Rounded.AcUnit
    SmartDeviceKind.VACUUM -> Icons.Rounded.CleaningServices
}
