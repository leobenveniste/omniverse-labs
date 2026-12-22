package com.omniverselabs.aura_launcher.ui

import android.app.WallpaperManager
import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.offset
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.zIndex
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.IntOffset
import com.omniverselabs.aura_launcher.data.ClockLayoutPreset
import com.omniverselabs.aura_launcher.data.IconPackManager
import com.omniverselabs.aura_launcher.data.SmartHomeState
import com.omniverselabs.aura_launcher.ui.components.ProceduralWallpaperCanvas
import com.omniverselabs.aura_launcher.ui.theme.AuraMotion
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omniverselabs.aura_launcher.data.AuraFontOption
import com.omniverselabs.aura_launcher.data.AuraWallpaperMode
import com.omniverselabs.aura_launcher.data.ClockMinuteColorOption
import com.omniverselabs.aura_launcher.data.ClockWeightOption
import com.omniverselabs.aura_launcher.data.GyroBallColorOption
import com.omniverselabs.aura_launcher.data.IconPackInfo
import com.omniverselabs.aura_launcher.data.LauncherConfig
import com.omniverselabs.aura_launcher.data.PreferredMusicApp
import com.omniverselabs.aura_launcher.data.ProceduralColorOption
import com.omniverselabs.aura_launcher.data.TopClockStyle
import com.omniverselabs.aura_launcher.ui.theme.AuraFontRegistry
import com.omniverselabs.aura_launcher.ui.theme.AuraSpacing
import com.omniverselabs.aura_launcher.ui.theme.SetupPalette
import com.omniverselabs.aura_launcher.ui.theme.ThemePreference
import com.omniverselabs.aura_launcher.ui.theme.auraInteractive

data class PermissionStatusSnapshot(
    val isDefaultHome: Boolean,
    val hasCalendar: Boolean,
    val hasLocation: Boolean,
    val hasNotificationAccess: Boolean,
    val hasDndAccess: Boolean,
    val hasWriteSettings: Boolean,
    val hasAccessibility: Boolean
)

private enum class SetupSubPage {
    MAIN,
    WALLPAPER,
    CLOCK,
    APPEARANCE,
    ICONS_GRID,
    PAGES,
    SMART_HOME,
    BEHAVIOR,
    BACKUP,
    PERMISSIONS
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SetupAndSettingsSheet(
    config: LauncherConfig,
    installedIconPacks: List<IconPackInfo>,
    permissions: PermissionStatusSnapshot,
    smartHomeState: SmartHomeState = SmartHomeState(),
    onSmartOpenGoogleHome: () -> Unit = {},
    onSmartRefreshSmartThings: () -> Unit = {},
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
    onUpdateConfig: ((LauncherConfig) -> LauncherConfig) -> Unit,
    onResetGridOrder: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var subPage by remember { mutableStateOf(SetupSubPage.MAIN) }

    BackHandler(enabled = subPage != SetupSubPage.MAIN) {
        subPage = SetupSubPage.MAIN
    }

    val clockFontPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val savedPath = AuraFontRegistry.importCustomFont(context, uri, "clock")
            if (savedPath != null) {
                onUpdateConfig {
                    it.copy(clockFont = AuraFontOption.CUSTOM, customClockFontPath = savedPath)
                }
                Toast.makeText(context, "Clock font imported", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Could not load font file", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val uiFontPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val savedPath = AuraFontRegistry.importCustomFont(context, uri, "ui")
            if (savedPath != null) {
                onUpdateConfig {
                    it.copy(uiFont = AuraFontOption.CUSTOM, customUiFontPath = savedPath)
                }
                Toast.makeText(context, "UI font imported", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Could not load font file", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val applyLockWallpaperFromFile: (java.io.File) -> Unit = { file ->
        scope.launch {
            val applied = withContext(Dispatchers.IO) {
                runCatching {
                    val dm = context.resources.displayMetrics
                    val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeFile(file.absolutePath, opts)
                    var sample = 1
                    val targetW = dm.widthPixels.coerceAtLeast(720)
                    val targetH = dm.heightPixels.coerceAtLeast(1280)
                    while ((opts.outWidth / sample) > targetW * 2 || (opts.outHeight / sample) > targetH * 2) {
                        sample *= 2
                    }
                    val bmp = BitmapFactory.decodeFile(
                        file.absolutePath,
                        BitmapFactory.Options().apply { inSampleSize = sample }
                    ) ?: return@runCatching false
                    WallpaperManager.getInstance(context)
                        .setBitmap(bmp, null, true, WallpaperManager.FLAG_LOCK)
                    true
                }.getOrDefault(false)
            }
            if (applied) {
                onUpdateConfig { it.copy(customLockWallpaperPath = file.absolutePath) }
                Toast.makeText(context, "Lock screen wallpaper updated", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Could not apply lock screen wallpaper", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val lockWallpaperPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            val dir = java.io.File(context.filesDir, "wallpapers").apply { mkdirs() }
            val target = java.io.File(dir, "lock_wallpaper_${System.currentTimeMillis()}.jpg")
            val ok = runCatching {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    target.outputStream().use { output -> input.copyTo(output) }
                }
                target.exists() && target.length() > 0L
            }.getOrDefault(false)
            if (ok) {
                applyLockWallpaperFromFile(target)
            } else {
                Toast.makeText(context, "Could not load lock screen image", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val wallpaperPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            val dir = java.io.File(context.filesDir, "wallpapers").apply { mkdirs() }
            val target = java.io.File(dir, "custom_wallpaper_${System.currentTimeMillis()}.jpg")
            val ok = runCatching {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    target.outputStream().use { output -> input.copyTo(output) }
                }
                target.exists() && target.length() > 0L
            }.getOrDefault(false)
            if (ok) {
                onUpdateConfig {
                    it.copy(
                        wallpaperMode = AuraWallpaperMode.CUSTOM_IMAGE,
                        customWallpaperPath = target.absolutePath
                    )
                }
                Toast.makeText(context, "Wallpaper updated", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Could not load image", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val grantedCount = remember(permissions) {
        listOf(
            permissions.isDefaultHome,
            permissions.hasCalendar,
            permissions.hasLocation,
            permissions.hasNotificationAccess,
            permissions.hasDndAccess,
            permissions.hasWriteSettings,
            permissions.hasAccessibility
        ).count { it }
    }

    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val animatedOffsetY by animateFloatAsState(
        targetValue = dragOffsetY,
        animationSpec = AuraMotion.snappySpring,
        label = "settings_sheet_drag"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .offset { IntOffset(0, animatedOffsetY.roundToInt()) }
            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = AuraSpacing.md, vertical = AuraSpacing.sm)
    ) {
        // Drag handle + swipe-down-to-dismiss header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(subPage) {
                    detectVerticalDragGestures(
                        onVerticalDrag = { _, dragAmount ->
                            val next = (dragOffsetY + dragAmount).coerceAtLeast(0f)
                            dragOffsetY = next
                        },
                        onDragEnd = {
                            if (dragOffsetY > 180f) {
                                dragOffsetY = 0f
                                if (subPage == SetupSubPage.MAIN) onClose() else subPage = SetupSubPage.MAIN
                            } else {
                                dragOffsetY = 0f
                            }
                        },
                        onDragCancel = { dragOffsetY = 0f }
                    )
                }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = AuraSpacing.xs),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(36.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = AuraSpacing.md),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .auraInteractive(onClick = {
                            if (subPage == SetupSubPage.MAIN) onClose() else subPage = SetupSubPage.MAIN
                        }),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(modifier = Modifier.width(AuraSpacing.sm))
                Column {
                    Text(
                        text = when (subPage) {
                            SetupSubPage.MAIN -> "Settings"
                            SetupSubPage.WALLPAPER -> "Wallpaper Studio"
                            SetupSubPage.CLOCK -> "Clock & Typography"
                            SetupSubPage.APPEARANCE -> "Appearance & Theme"
                            SetupSubPage.ICONS_GRID -> "Icons & Grid"
                            SetupSubPage.PAGES -> "Pages"
                            SetupSubPage.SMART_HOME -> "Smart Home"
                            SetupSubPage.BEHAVIOR -> "Behavior & Lab"
                            SetupSubPage.BACKUP -> "Backup & Restore"
                            SetupSubPage.PERMISSIONS -> "Permissions"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = when (subPage) {
                            SetupSubPage.MAIN -> "Swipe down to close · Long-press Home anytime"
                            SetupSubPage.WALLPAPER -> "Home, lock screen, procedural shader & gyro balls"
                            SetupSubPage.CLOCK -> "Font, size style & hour/minute weights"
                            SetupSubPage.APPEARANCE -> "Light/dark theme, UI font & header card"
                            SetupSubPage.ICONS_GRID -> "Icon pack previews, labels & layout lock"
                            SetupSubPage.PAGES -> "Show, hide & reorder launcher pages"
                            SetupSubPage.SMART_HOME -> "SmartThings, Tuya & Google Home connections"
                            SetupSubPage.BEHAVIOR -> "Widgets, gestures, driving mode & motion"
                            SetupSubPage.BACKUP -> "Export or import your Aura configuration"
                            SetupSubPage.PERMISSIONS -> "$grantedCount of 7 system permissions granted"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = AuraSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(AuraSpacing.md)
        ) {
            when (subPage) {
                SetupSubPage.PERMISSIONS -> {
                    item {
                        SectionLabel("System Permissions")
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        ) {
                            PermissionRow("Default Home", "Set Aura as your primary launcher", permissions.isDefaultHome, onRequestDefaultHome)
                            SetupDivider()
                            PermissionRow("Calendar", "Powers full-color agenda & countdown", permissions.hasCalendar, onRequestCalendar)
                            SetupDivider()
                            PermissionRow("Location", "Local weather & save parking spot", permissions.hasLocation, onRequestLocation)
                            SetupDivider()
                            PermissionRow("Notification Access", "Media player controls & notification icons", permissions.hasNotificationAccess, onRequestNotificationAccess)
                            SetupDivider()
                            PermissionRow("Do Not Disturb", "Full mute mode in sound toggle", permissions.hasDndAccess, onRequestDndAccess)
                            SetupDivider()
                            PermissionRow("Modify System Settings", "Rotation lock quick toggle", permissions.hasWriteSettings, onRequestWriteSettings)
                            SetupDivider()
                            PermissionRow("Accessibility Service", "Double-tap lock & shade gestures", permissions.hasAccessibility, onRequestAccessibility)
                        }
                    }
                }

                SetupSubPage.CLOCK -> {
                    item {
                        SectionLabel("Clock Layout")
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(com.omniverselabs.aura_launcher.ui.theme.LocalAuraCornerRadius.current))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .padding(AuraSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(AuraSpacing.md)
                        ) {
                            SegmentedChoiceRow(
                                title = "Top Clock",
                                options = listOf("Full", "Compact", "Hidden"),
                                selectedIndex = config.topClockStyle.ordinal,
                                onSelect = { idx ->
                                    onUpdateConfig { it.copy(topClockStyle = TopClockStyle.entries[idx]) }
                                }
                            )
                            SetupDivider()
                            SwitchSettingRow(
                                title = "24-Hour Clock",
                                subtitle = "Use 24h time format",
                                checked = config.use24HourClock,
                                onCheckedChange = { v -> onUpdateConfig { it.copy(use24HourClock = v) } }
                            )
                            SetupDivider()
                            SwitchSettingRow(
                                title = "Show Colon (:)",
                                subtitle = "Display separator between hours and minutes",
                                checked = config.showClockColon,
                                onCheckedChange = { v -> onUpdateConfig { it.copy(showClockColon = v) } }
                            )
                            SetupDivider()
                            ClockSizePreviewAndSlider(config = config, onUpdateConfig = onUpdateConfig)
                        }
                    }

                    item {
                        SectionLabel("Clock Font & Weights")
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(com.omniverselabs.aura_launcher.ui.theme.LocalAuraCornerRadius.current))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .padding(AuraSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(AuraSpacing.md)
                        ) {
                            FontChoiceSection(
                                title = "Clock Font",
                                selected = config.clockFont,
                                hasCustomFile = config.customClockFontPath != null,
                                onSelect = { opt ->
                                    if (opt == AuraFontOption.CUSTOM && config.customClockFontPath == null) {
                                        clockFontPicker.launch(arrayOf("font/*", "application/octet-stream", "*/*"))
                                    } else {
                                        onUpdateConfig { it.copy(clockFont = opt) }
                                    }
                                },
                                onImportCustom = {
                                    clockFontPicker.launch(arrayOf("font/*", "application/octet-stream", "*/*"))
                                }
                            )
                            SetupDivider()
                            SegmentedChoiceRow(
                                title = "Clock Layout",
                                options = ClockLayoutPreset.entries.map { it.label },
                                selectedIndex = config.clockLayoutPreset.ordinal,
                                onSelect = { idx ->
                                    onUpdateConfig { it.copy(clockLayoutPreset = ClockLayoutPreset.entries[idx]) }
                                }
                            )
                            SetupDivider()
                            WeightChoiceSection(
                                title = "Hours Weight",
                                selected = config.clockHourWeight,
                                onSelect = { w -> onUpdateConfig { it.copy(clockHourWeight = w) } }
                            )
                            SetupDivider()
                            WeightChoiceSection(
                                title = "Minutes Weight",
                                selected = config.clockMinuteWeight,
                                onSelect = { w -> onUpdateConfig { it.copy(clockMinuteWeight = w) } }
                            )
                        }
                    }
                }

                SetupSubPage.WALLPAPER -> {
                    item {
                        SectionLabel("Live Previews")
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(AuraSpacing.sm)
                        ) {
                            WallpaperPreviewCard(
                                label = "Home Screen",
                                isLockScreen = false,
                                imagePath = if (config.wallpaperMode == AuraWallpaperMode.CUSTOM_IMAGE) config.customWallpaperPath else null,
                                isProcedural = config.wallpaperMode == AuraWallpaperMode.PROCEDURAL,
                                proceduralColor = config.proceduralColor,
                                onClick = { wallpaperPicker.launch("image/*") },
                                modifier = Modifier.weight(1f)
                            )
                            WallpaperPreviewCard(
                                label = "Lock Screen",
                                isLockScreen = true,
                                imagePath = config.customLockWallpaperPath,
                                isProcedural = false,
                                proceduralColor = config.proceduralColor,
                                onClick = { lockWallpaperPicker.launch("image/*") },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (config.customWallpaperPath != null) {
                            Spacer(modifier = Modifier.height(AuraSpacing.xs))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.secondaryContainer)
                                    .auraInteractive {
                                        val src = java.io.File(config.customWallpaperPath)
                                        if (src.exists()) applyLockWallpaperFromFile(src)
                                    }
                                    .padding(vertical = AuraSpacing.xs),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Use Home Image as Lock Screen",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }

                    item {
                        SectionLabel("Base Background")
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(com.omniverselabs.aura_launcher.ui.theme.LocalAuraCornerRadius.current))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .padding(AuraSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(AuraSpacing.md)
                        ) {
                            SegmentedChoiceRow(
                                title = "Wallpaper Mode",
                                options = AuraWallpaperMode.entries.map { it.label },
                                selectedIndex = config.wallpaperMode.ordinal,
                                onSelect = { idx ->
                                    val mode = AuraWallpaperMode.entries[idx]
                                    if (mode == AuraWallpaperMode.CUSTOM_IMAGE && config.customWallpaperPath == null) {
                                        wallpaperPicker.launch("image/*")
                                    } else {
                                        onUpdateConfig {
                                            it.copy(
                                                wallpaperMode = mode,
                                                generativeWallpaperEnabled = mode == AuraWallpaperMode.PROCEDURAL
                                            )
                                        }
                                    }
                                }
                            )
                            if (config.wallpaperMode == AuraWallpaperMode.PROCEDURAL) {
                                SetupDivider()
                                Column(verticalArrangement = Arrangement.spacedBy(AuraSpacing.xs)) {
                                    Text(
                                        text = "Procedural Color",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(AuraSpacing.xs),
                                        verticalArrangement = Arrangement.spacedBy(AuraSpacing.xs)
                                    ) {
                                        ProceduralColorOption.entries.forEach { opt ->
                                            IconPackChip(
                                                label = opt.label,
                                                selected = config.proceduralColor == opt
                                            ) {
                                                onUpdateConfig { it.copy(proceduralColor = opt) }
                                            }
                                        }
                                    }
                                }
                            }
                            SetupDivider()
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                    .auraInteractive { wallpaperPicker.launch("image/*") }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (config.customWallpaperPath != null) "Change Custom Image" else "Choose Image from Gallery",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    item {
                        SectionLabel("Dynamic Overlays (Above Wallpaper)")
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(com.omniverselabs.aura_launcher.ui.theme.LocalAuraCornerRadius.current))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .padding(AuraSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(AuraSpacing.md)
                        ) {
                            SwitchSettingRow(
                                title = "Gyroscope Physics Balls",
                                subtitle = "Balls react to phone tilt and bounce off edges & each other",
                                checked = config.gyroBallsEnabled,
                                onCheckedChange = { v -> onUpdateConfig { it.copy(gyroBallsEnabled = v) } }
                            )
                            if (config.gyroBallsEnabled) {
                                SetupDivider()
                                Column(verticalArrangement = Arrangement.spacedBy(AuraSpacing.xs)) {
                                    Text(
                                        text = "Balls Color",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(AuraSpacing.xs),
                                        verticalArrangement = Arrangement.spacedBy(AuraSpacing.xs)
                                    ) {
                                        GyroBallColorOption.entries.forEach { opt ->
                                            IconPackChip(
                                                label = opt.label,
                                                selected = config.gyroBallsColor == opt
                                            ) {
                                                onUpdateConfig { it.copy(gyroBallsColor = opt) }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                SetupSubPage.MAIN -> {
                    item {
                        SectionLabel("Personalization")
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(com.omniverselabs.aura_launcher.ui.theme.LocalAuraCornerRadius.current))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        ) {
                            NavigationRow(
                                icon = Icons.Rounded.Wallpaper,
                                iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                                title = "Wallpaper",
                                subtitle = buildString {
                                    append(config.wallpaperMode.label)
                                    if (config.gyroBallsEnabled) append(" · Gyro Balls")
                                },
                                onClick = { subPage = SetupSubPage.WALLPAPER }
                            )
                            SetupDivider()
                            NavigationRow(
                                icon = Icons.Rounded.Schedule,
                                iconContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                                title = "Clock & Typography",
                                subtitle = "${config.clockFont.label} · ${config.clockHourWeight.label} / ${config.clockMinuteWeight.label}",
                                onClick = { subPage = SetupSubPage.CLOCK }
                            )
                            SetupDivider()
                            NavigationRow(
                                icon = Icons.Rounded.Palette,
                                iconContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
                                title = "Appearance & Theme",
                                subtitle = "${config.themePreference.name.lowercase().replaceFirstChar { it.uppercase() }} · ${config.uiFont.label} font",
                                onClick = { subPage = SetupSubPage.APPEARANCE }
                            )
                            SetupDivider()
                            NavigationRow(
                                icon = Icons.Rounded.Apps,
                                iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                                title = "Icons & Grid",
                                subtitle = installedIconPacks.firstOrNull { it.packageName == config.selectedIconPackPackage }?.label
                                    ?: if (config.useMinimalOPack) "Aura Flat Shapes" else "System Original",
                                onClick = { subPage = SetupSubPage.ICONS_GRID }
                            )
                            SetupDivider()
                            val activePageCount = 1 +
                                (if (config.smartHomePageEnabled) 1 else 0) +
                                (if (config.calendarPageEnabled) 1 else 0) +
                                (if (config.mediaPageEnabled) 1 else 0) +
                                (if (config.healthPageEnabled) 1 else 0)
                            NavigationRow(
                                icon = Icons.Rounded.Layers,
                                iconContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                                title = "Pages",
                                subtitle = "$activePageCount of 5 pages active · Reorder & toggle",
                                onClick = { subPage = SetupSubPage.PAGES }
                            )
                        }
                    }

                    item {
                        SectionLabel("Connected Home & Features")
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(com.omniverselabs.aura_launcher.ui.theme.LocalAuraCornerRadius.current))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        ) {
                            NavigationRow(
                                icon = Icons.Rounded.Lightbulb,
                                iconContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                                title = "Smart Home",
                                subtitle = when {
                                    config.smartThingsToken.isNotBlank() -> "SmartThings active · Google Home & Tuya"
                                    smartHomeState.isLinked -> "Google Home connected"
                                    else -> "SmartThings, Tuya & Google Home backup"
                                },
                                onClick = { subPage = SetupSubPage.SMART_HOME }
                            )
                            SetupDivider()
                            NavigationRow(
                                icon = Icons.Rounded.Tune,
                                iconContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
                                title = "Behavior & Lab",
                                subtitle = "Weather, Music, Driving Mode & Motion",
                                onClick = { subPage = SetupSubPage.BEHAVIOR }
                            )
                        }
                    }

                    item {
                        SectionLabel("System & Data")
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(com.omniverselabs.aura_launcher.ui.theme.LocalAuraCornerRadius.current))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        ) {
                            NavigationRow(
                                icon = Icons.Rounded.Backup,
                                iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                                title = "Backup & Restore",
                                subtitle = "Export or import JSON settings",
                                onClick = { subPage = SetupSubPage.BACKUP }
                            )
                            SetupDivider()
                            NavigationRow(
                                icon = Icons.Rounded.Security,
                                iconContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                                title = "Permissions",
                                subtitle = "$grantedCount of 7 granted",
                                onClick = { subPage = SetupSubPage.PERMISSIONS }
                            )
                        }
                    }
                }

                SetupSubPage.APPEARANCE -> {
                    item {
                        SectionLabel("Theme & UI Font")
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(com.omniverselabs.aura_launcher.ui.theme.LocalAuraCornerRadius.current))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .padding(AuraSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(AuraSpacing.md)
                        ) {
                            SegmentedChoiceRow(
                                title = "Theme",
                                options = listOf("System", "Dark", "Light"),
                                selectedIndex = config.themePreference.ordinal,
                                onSelect = { idx ->
                                    onUpdateConfig { it.copy(themePreference = ThemePreference.entries[idx]) }
                                }
                            )
                            SetupDivider()
                            FontChoiceSection(
                                title = "UI Font (Date, Weather, Widgets, Apps)",
                                selected = config.uiFont,
                                hasCustomFile = config.customUiFontPath != null,
                                customPath = config.customUiFontPath,
                                onSelect = { opt ->
                                    if (opt == AuraFontOption.CUSTOM && config.customUiFontPath == null) {
                                        uiFontPicker.launch(arrayOf("font/*", "application/octet-stream", "*/*"))
                                    } else {
                                        onUpdateConfig { it.copy(uiFont = opt) }
                                    }
                                },
                                onImportCustom = {
                                    uiFontPicker.launch(arrayOf("font/*", "application/octet-stream", "*/*"))
                                }
                            )
                            SetupDivider()
                            SwitchSettingRow(
                                title = "Header Card Container",
                                subtitle = "Wrap date, clock, weather & next event in a Material You card",
                                checked = config.showHeroHeaderCard,
                                onCheckedChange = { v -> onUpdateConfig { it.copy(showHeroHeaderCard = v) } }
                            )
                            SetupDivider()
                            // Dual Accent Color Selectors (Dark + Light) with live clock-on-card previews
                            val darkPresets = listOf(
                                0xFFD0BCFF.toInt() to "Lavender",
                                0xFF9BE7B0.toInt() to "Mint",
                                0xFF96BFFA.toInt() to "Sky",
                                0xFFF79489.toInt() to "Coral",
                                0xFFF7C86A.toInt() to "Amber",
                                0xFF92DFF2.toInt() to "Cyan"
                            )
                            val lightPresets = listOf(
                                0xFF6750A4.toInt() to "Iris",
                                0xFF1E7E45.toInt() to "Forest",
                                0xFF1565C0.toInt() to "Cobalt",
                                0xFFC23B32.toInt() to "Crimson",
                                0xFFAD6200.toInt() to "Ochre",
                                0xFF006D82.toInt() to "Teal"
                            )
                            DualThemeAccentSelector(
                                title = "Dark Mode Accent",
                                isDarkPreview = true,
                                selectedArgb = config.darkAccentArgb,
                                presets = darkPresets,
                                onSelect = { argb -> onUpdateConfig { it.copy(darkAccentArgb = argb) } }
                            )
                            SetupDivider()
                            DualThemeAccentSelector(
                                title = "Light Mode Accent",
                                isDarkPreview = false,
                                selectedArgb = config.lightAccentArgb,
                                presets = lightPresets,
                                onSelect = { argb -> onUpdateConfig { it.copy(lightAccentArgb = argb) } }
                            )
                            SetupDivider()
                            Column(verticalArrangement = Arrangement.spacedBy(AuraSpacing.xxs)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Corner Radius",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${config.cardCornerRadiusDp.toInt()} dp",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                androidx.compose.material3.Slider(
                                    value = config.cardCornerRadiusDp,
                                    onValueChange = { v ->
                                        val snapped = (v / 2f).toInt() * 2f
                                        onUpdateConfig { it.copy(cardCornerRadiusDp = snapped.coerceIn(8f, 28f)) }
                                    },
                                    valueRange = 8f..28f
                                )
                            }
                            SetupDivider()
                            SegmentedChoiceRow(
                                title = "Page Transition",
                                options = com.omniverselabs.aura_launcher.data.PageTransitionStyle.entries.map { it.label },
                                selectedIndex = config.pageTransitionStyle.ordinal,
                                onSelect = { idx ->
                                    onUpdateConfig {
                                        it.copy(pageTransitionStyle = com.omniverselabs.aura_launcher.data.PageTransitionStyle.entries[idx])
                                    }
                                }
                            )
                        }
                    }
                }

                SetupSubPage.ICONS_GRID -> {
                    item {
                        SectionLabel("Icon Pack (Chrome Preview)")
                        val iconPackManager = remember(context) { IconPackManager(context) }
                        val builtInSelected = config.selectedIconPackPackage == null && config.useMinimalOPack
                        val originalSelected = config.selectedIconPackPackage == null && !config.useMinimalOPack
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(com.omniverselabs.aura_launcher.ui.theme.LocalAuraCornerRadius.current))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        ) {
                            IconPackPreviewRow(
                                label = "Aura Flat Shapes",
                                subtitle = "Built-in Material You minimal icons",
                                selected = builtInSelected,
                                packPackage = null,
                                useMinimalFallback = true,
                                iconPackManager = iconPackManager,
                                onClick = {
                                    onUpdateConfig { it.copy(selectedIconPackPackage = null, useMinimalOPack = true) }
                                }
                            )
                            SetupDivider()
                            IconPackPreviewRow(
                                label = "System Original",
                                subtitle = "Default Android app icons",
                                selected = originalSelected,
                                packPackage = null,
                                useMinimalFallback = false,
                                iconPackManager = iconPackManager,
                                onClick = {
                                    onUpdateConfig { it.copy(selectedIconPackPackage = null, useMinimalOPack = false) }
                                }
                            )
                            installedIconPacks.forEach { pack ->
                                SetupDivider()
                                IconPackPreviewRow(
                                    label = pack.label,
                                    subtitle = pack.packageName,
                                    selected = config.selectedIconPackPackage == pack.packageName,
                                    packPackage = pack.packageName,
                                    useMinimalFallback = false,
                                    iconPackManager = iconPackManager,
                                    onClick = {
                                        onUpdateConfig { it.copy(selectedIconPackPackage = pack.packageName) }
                                    }
                                )
                            }
                        }
                    }

                    item {
                        SectionLabel("Home Grid")
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(com.omniverselabs.aura_launcher.ui.theme.LocalAuraCornerRadius.current))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .padding(AuraSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(AuraSpacing.md)
                        ) {
                            SwitchSettingRow(
                                title = "Show Home Icon Labels",
                                subtitle = "Display app names below icons on Home",
                                checked = config.showHomeIconLabels,
                                onCheckedChange = { v -> onUpdateConfig { it.copy(showHomeIconLabels = v) } }
                            )
                            SetupDivider()
                            SwitchSettingRow(
                                title = "Show App Cards",
                                subtitle = "Group contiguous Home icons inside a shared tonal card",
                                checked = config.showAppCards,
                                onCheckedChange = { v -> onUpdateConfig { it.copy(showAppCards = v) } }
                            )
                            SetupDivider()
                            SwitchSettingRow(
                                title = "Lock Home Layout",
                                subtitle = "Prevent accidental icon dragging or removal",
                                checked = config.lockHomeLayout,
                                onCheckedChange = { v -> onUpdateConfig { it.copy(lockHomeLayout = v) } }
                            )
                            SetupDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .auraInteractive(onClick = {
                                        onUpdateConfig {
                                            it.copy(
                                                customDefaultGridOrder = it.gridItemOrder,
                                                customDefaultGridPositions = it.homeGridPositions
                                            )
                                        }
                                        android.widget.Toast.makeText(
                                            context,
                                            "Saved current layout as default",
                                            android.widget.Toast.LENGTH_SHORT
                                        ).show()
                                    })
                                    .padding(vertical = AuraSpacing.xxs),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Save Current Layout as Default",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = if (config.customDefaultGridOrder != null) {
                                            "Custom default saved · Tap to update"
                                        } else {
                                            "Store this Page 1 arrangement as your reset target"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            SetupDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .auraInteractive(onClick = onResetGridOrder)
                                    .padding(vertical = AuraSpacing.xxs),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Reset Page 1 Grid Arrangement",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                    Text(
                                        text = if (config.customDefaultGridOrder != null) {
                                            "Restores your saved default layout"
                                        } else {
                                            "Restores built-in default layout"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                SetupSubPage.PAGES -> {
                    item {
                        SectionLabel("Page Order & Visibility")
                        val customById = config.customPages.associateBy { it.id }
                        val validPageIds = LauncherConfig.DEFAULT_PAGE_ORDER + config.customPages.map { it.id }
                        val orderedPages = (config.homePageOrder.filter { it in validPageIds } +
                            validPageIds.filterNot { it in config.homePageOrder }).distinct()
                        var draggingPageId by remember { mutableStateOf<String?>(null) }
                        var draggingOffsetY by remember { mutableFloatStateOf(0f) }
                        var measuredRowHeightPx by remember { mutableFloatStateOf(168f) }
                        var renamingPage by remember { mutableStateOf<com.omniverselabs.aura_launcher.data.CustomGridPageConfig?>(null) }
                        var renameDraft by remember { mutableStateOf("") }
                        var deletingPage by remember { mutableStateOf<com.omniverselabs.aura_launcher.data.CustomGridPageConfig?>(null) }

                        if (renamingPage != null) {
                            val rp = renamingPage!!
                            androidx.compose.material3.AlertDialog(
                                onDismissRequest = { renamingPage = null },
                                title = { Text("Rename Page") },
                                text = {
                                    androidx.compose.material3.OutlinedTextField(
                                        value = renameDraft,
                                        onValueChange = { renameDraft = it },
                                        singleLine = true,
                                        label = { Text("Page name") },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                },
                                confirmButton = {
                                    androidx.compose.material3.TextButton(onClick = {
                                        val clean = renameDraft.trim().ifBlank { rp.title }
                                        onUpdateConfig { cfg ->
                                            cfg.copy(customPages = cfg.customPages.map {
                                                if (it.id == rp.id) it.copy(title = clean) else it
                                            })
                                        }
                                        renamingPage = null
                                    }) { Text("Save") }
                                },
                                dismissButton = {
                                    androidx.compose.material3.TextButton(onClick = { renamingPage = null }) { Text("Cancel") }
                                }
                            )
                        }

                        if (deletingPage != null) {
                            val dp = deletingPage!!
                            androidx.compose.material3.AlertDialog(
                                onDismissRequest = { deletingPage = null },
                                title = { Text("Delete \"${dp.title}\"?") },
                                text = { Text("This removes the custom 9×5 page and its placed shortcuts.") },
                                confirmButton = {
                                    androidx.compose.material3.TextButton(onClick = {
                                        onUpdateConfig { cfg ->
                                            cfg.copy(
                                                customPages = cfg.customPages.filterNot { it.id == dp.id },
                                                homePageOrder = cfg.homePageOrder.filterNot { it == dp.id }
                                            )
                                        }
                                        deletingPage = null
                                    }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                                },
                                dismissButton = {
                                    androidx.compose.material3.TextButton(onClick = { deletingPage = null }) { Text("Cancel") }
                                }
                            )
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            orderedPages.forEachIndexed { index, pageId ->
                                val isHome = pageId == "HOME"
                                val customPage = customById[pageId]
                                val isDragging = draggingPageId == pageId
                                val isEnabled = when (pageId) {
                                    "HOME" -> true
                                    "HOME_CONTROL" -> config.smartHomePageEnabled
                                    "CALENDAR" -> config.calendarPageEnabled
                                    "MEDIA" -> config.mediaPageEnabled
                                    "HEALTH" -> config.healthPageEnabled
                                    else -> customPage?.enabled == true
                                }
                                val title = when (pageId) {
                                    "HOME" -> "Home"
                                    "HOME_CONTROL" -> "Home Control"
                                    "CALENDAR" -> "Calendar"
                                    "MEDIA" -> "Media"
                                    "HEALTH" -> "Health & Activity"
                                    else -> customPage?.title ?: "Custom Grid"
                                }
                                val pageIcon = when (pageId) {
                                    "HOME" -> Icons.Rounded.Home
                                    "HOME_CONTROL" -> Icons.Rounded.Lightbulb
                                    "CALENDAR" -> Icons.Rounded.CalendarMonth
                                    "MEDIA" -> Icons.Rounded.GraphicEq
                                    "HEALTH" -> Icons.Rounded.Favorite
                                    else -> Icons.Rounded.Apps
                                }
                                val itemScale by animateFloatAsState(
                                    targetValue = if (isDragging) 1.03f else 1f,
                                    animationSpec = AuraMotion.snappySpring,
                                    label = "page_drag_scale"
                                )
                                val itemElevation by animateFloatAsState(
                                    targetValue = if (isDragging) 18f else 0f,
                                    animationSpec = AuraMotion.snappySpring,
                                    label = "page_drag_elev"
                                )

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .zIndex(if (isDragging) 10f else 0f)
                                        .onSizeChanged { if (it.height > 0) measuredRowHeightPx = it.height.toFloat() }
                                        .graphicsLayer {
                                            translationY = if (isDragging) draggingOffsetY else 0f
                                            scaleX = itemScale
                                            scaleY = itemScale
                                            shadowElevation = itemElevation
                                        }
                                        .background(
                                            if (isDragging) MaterialTheme.colorScheme.surfaceContainerHighest
                                            else MaterialTheme.colorScheme.surfaceContainerHigh
                                        )
                                        .padding(horizontal = AuraSpacing.md, vertical = AuraSpacing.sm),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(AuraSpacing.sm)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DragHandle,
                                        contentDescription = "Drag to reorder $title",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier
                                            .size(24.dp)
                                            .pointerInput(pageId) {
                                                detectVerticalDragGestures(
                                                    onDragStart = {
                                                        draggingPageId = pageId
                                                        draggingOffsetY = 0f
                                                        AuraMotion.performDetent(context, com.omniverselabs.aura_launcher.ui.theme.DetentType.CLICK)
                                                    },
                                                    onVerticalDrag = { change, dragAmount ->
                                                        change.consume()
                                                        draggingOffsetY += dragAmount
                                                        val allIds = LauncherConfig.DEFAULT_PAGE_ORDER + config.customPages.map { it.id }
                                                        val currentList = (config.homePageOrder.filter { it in allIds } +
                                                            allIds.filterNot { it in config.homePageOrder }).distinct()
                                                        val curIdx = currentList.indexOf(pageId)
                                                        if (curIdx >= 0) {
                                                            val threshold = (measuredRowHeightPx * 0.55f).coerceAtLeast(48f)
                                                            if (draggingOffsetY > threshold && curIdx < currentList.lastIndex) {
                                                                val next = currentList.toMutableList()
                                                                val item = next.removeAt(curIdx)
                                                                next.add(curIdx + 1, item)
                                                                draggingOffsetY -= measuredRowHeightPx
                                                                AuraMotion.performDetent(context, com.omniverselabs.aura_launcher.ui.theme.DetentType.CLICK)
                                                                onUpdateConfig { it.copy(homePageOrder = next) }
                                                            } else if (draggingOffsetY < -threshold && curIdx > 0) {
                                                                val next = currentList.toMutableList()
                                                                val item = next.removeAt(curIdx)
                                                                next.add(curIdx - 1, item)
                                                                draggingOffsetY += measuredRowHeightPx
                                                                AuraMotion.performDetent(context, com.omniverselabs.aura_launcher.ui.theme.DetentType.CLICK)
                                                                onUpdateConfig { it.copy(homePageOrder = next) }
                                                            }
                                                        }
                                                    },
                                                    onDragEnd = {
                                                        draggingPageId = null
                                                        draggingOffsetY = 0f
                                                    },
                                                    onDragCancel = {
                                                        draggingPageId = null
                                                        draggingOffsetY = 0f
                                                    }
                                                )
                                            }
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isEnabled) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.surfaceContainerHighest
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = pageIcon,
                                            contentDescription = null,
                                            tint = if (isEnabled) MaterialTheme.colorScheme.onPrimary
                                            else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (customPage != null) {
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .auraInteractive {
                                                    renameDraft = customPage.title
                                                    renamingPage = customPage
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Edit,
                                                contentDescription = "Rename ${customPage.title}",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .auraInteractive { deletingPage = customPage },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = "Delete ${customPage.title}",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    if (!isHome) {
                                        Switch(
                                            checked = isEnabled,
                                            onCheckedChange = { checked ->
                                                when (pageId) {
                                                    "HOME_CONTROL" -> onUpdateConfig { it.copy(smartHomePageEnabled = checked) }
                                                    "CALENDAR" -> onUpdateConfig { it.copy(calendarPageEnabled = checked) }
                                                    "MEDIA" -> onUpdateConfig { it.copy(mediaPageEnabled = checked) }
                                                    "HEALTH" -> onUpdateConfig { it.copy(healthPageEnabled = checked) }
                                                    else -> if (customPage != null) {
                                                        onUpdateConfig { cfg ->
                                                            cfg.copy(customPages = cfg.customPages.map {
                                                                if (it.id == customPage.id) it.copy(enabled = checked) else it
                                                            })
                                                        }
                                                    }
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                    item {
                        androidx.compose.material3.FilledTonalButton(
                            onClick = {
                                val nextNum = config.customPages.size + 1
                                val newId = "CUSTOM:${java.util.UUID.randomUUID()}"
                                val newPage = com.omniverselabs.aura_launcher.data.CustomGridPageConfig(
                                    id = newId,
                                    title = "Grid $nextNum",
                                    enabled = true
                                )
                                onUpdateConfig { cfg ->
                                    cfg.copy(
                                        customPages = cfg.customPages + newPage,
                                        homePageOrder = cfg.homePageOrder + newId
                                    )
                                }
                                android.widget.Toast.makeText(context, "Added empty 9×5 page", android.widget.Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Add Empty Grid Page (9×5)")
                        }
                    }
                    item {
                        Text(
                            text = "Drag the handle to reorder pages. Swipe left and right on the launcher in this order.",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = AuraSpacing.xs)
                        )
                    }
                }

                SetupSubPage.SMART_HOME -> {
                    item {
                        SectionLabel("Dashboard")
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(com.omniverselabs.aura_launcher.ui.theme.LocalAuraCornerRadius.current))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .padding(AuraSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(AuraSpacing.md)
                        ) {
                            SwitchSettingRow(
                                title = "Smart Home Page",
                                subtitle = "Dedicated swipe-left dashboard for lights & switches",
                                checked = config.smartHomePageEnabled,
                                onCheckedChange = { v -> onUpdateConfig { it.copy(smartHomePageEnabled = v) } }
                            )
                        }
                    }

                    item {
                        SectionLabel("Samsung SmartThings (Direct REST Backup)")
                        var tokenDraft by remember(config.smartThingsToken) { mutableStateOf(config.smartThingsToken) }
                        var showToken by remember { mutableStateOf(false) }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(com.omniverselabs.aura_launcher.ui.theme.LocalAuraCornerRadius.current))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .padding(AuraSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(AuraSpacing.sm)
                        ) {
                            Text(
                                text = "Create a Personal Access Token at account.smartthings.com/tokens with Devices scope to control SmartThings & linked Tuya devices directly.",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedTextField(
                                value = tokenDraft,
                                onValueChange = { tokenDraft = it },
                                label = { Text("Personal Access Token") },
                                singleLine = true,
                                visualTransformation = if (showToken) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    Icon(
                                        imageVector = if (showToken) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = if (showToken) "Hide token" else "Show token",
                                        modifier = Modifier.auraInteractive { showToken = !showToken }
                                    )
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(AuraSpacing.sm)
                            ) {
                                Button(
                                    onClick = {
                                        onUpdateConfig { it.copy(smartThingsToken = tokenDraft.trim()) }
                                        onSmartRefreshSmartThings()
                                        Toast.makeText(context, "Syncing SmartThings...", Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Sync,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(AuraSpacing.xs))
                                    Text("Save & Sync")
                                }
                                if (config.smartThingsToken.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = {
                                            tokenDraft = ""
                                            onUpdateConfig { it.copy(smartThingsToken = "") }
                                        }
                                    ) {
                                        Text("Clear")
                                    }
                                }
                            }
                            if (smartHomeState.statusMessage.isNotBlank()) {
                                Text(
                                    text = smartHomeState.statusMessage,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    item {
                        SectionLabel("Tuya Cloud Credentials (Optional)")
                        var tuyaIdDraft by remember(config.tuyaClientId) { mutableStateOf(config.tuyaClientId) }
                        var tuyaSecretDraft by remember(config.tuyaClientSecret) { mutableStateOf(config.tuyaClientSecret) }
                        var showSecret by remember { mutableStateOf(false) }
                        val regions = listOf("us", "eu", "cn", "in")
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(com.omniverselabs.aura_launcher.ui.theme.LocalAuraCornerRadius.current))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .padding(AuraSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(AuraSpacing.sm)
                        ) {
                            OutlinedTextField(
                                value = tuyaIdDraft,
                                onValueChange = { tuyaIdDraft = it },
                                label = { Text("Tuya Client ID / Access ID") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = tuyaSecretDraft,
                                onValueChange = { tuyaSecretDraft = it },
                                label = { Text("Tuya Client Secret") },
                                singleLine = true,
                                visualTransformation = if (showSecret) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    Icon(
                                        imageVector = if (showSecret) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = if (showSecret) "Hide secret" else "Show secret",
                                        modifier = Modifier.auraInteractive { showSecret = !showSecret }
                                    )
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                            SegmentedChoiceRow(
                                title = "Data Center Region",
                                options = regions.map { it.uppercase() },
                                selectedIndex = regions.indexOf(config.tuyaRegion.lowercase()).coerceAtLeast(0),
                                onSelect = { idx ->
                                    onUpdateConfig { it.copy(tuyaRegion = regions[idx]) }
                                }
                            )
                            Button(
                                onClick = {
                                    onUpdateConfig {
                                        it.copy(
                                            tuyaClientId = tuyaIdDraft.trim(),
                                            tuyaClientSecret = tuyaSecretDraft.trim()
                                        )
                                    }
                                    Toast.makeText(context, "Tuya credentials saved", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Save Tuya Credentials")
                            }
                        }
                    }

                    item {
                        SectionLabel("Google Home API")
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(com.omniverselabs.aura_launcher.ui.theme.LocalAuraCornerRadius.current))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .padding(AuraSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(AuraSpacing.sm)
                        ) {
                            Text(
                                text = "Native Google Home SDK integration (currently affected by Google OAuth consent screen cancellation on some devices).",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(
                                onClick = onSmartOpenGoogleHome,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Connect Google Home")
                            }
                        }
                    }
                }

                SetupSubPage.BEHAVIOR -> {
                    item {
                        SectionLabel("Living Workspace & Widgets")
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(com.omniverselabs.aura_launcher.ui.theme.LocalAuraCornerRadius.current))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .padding(AuraSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(AuraSpacing.md)
                        ) {
                            SwitchSettingRow(
                                title = "Night Calm Mode",
                                subtitle = "Softens contrast automatically after 22:00",
                                checked = config.nightCalmEnabled,
                                onCheckedChange = { v -> onUpdateConfig { it.copy(nightCalmEnabled = v) } }
                            )
                            SetupDivider()
                            SwitchSettingRow(
                                title = "Android Auto Driving Mode",
                                subtitle = "Show driving tiles when Android Auto is active & auto-save parking",
                                checked = config.androidAutoDrivingModeEnabled,
                                onCheckedChange = { v -> onUpdateConfig { it.copy(androidAutoDrivingModeEnabled = v) } }
                            )
                            SetupDivider()
                            SwitchSettingRow(
                                title = "Home Wi-Fi → Google Home",
                                subtitle = "Show a Google Home quick-access chip when on your home Wi-Fi",
                                checked = config.homeWifiQuickAccessEnabled,
                                onCheckedChange = { v -> onUpdateConfig { it.copy(homeWifiQuickAccessEnabled = v) } }
                            )
                            if (config.homeWifiQuickAccessEnabled) {
                                var wifiDraft by remember(config.homeWifiSsid) { mutableStateOf(config.homeWifiSsid) }
                                androidx.compose.material3.OutlinedTextField(
                                    value = wifiDraft,
                                    onValueChange = { next ->
                                        wifiDraft = next
                                        onUpdateConfig { it.copy(homeWifiSsid = next.trim()) }
                                    },
                                    label = { Text("Home Wi-Fi name (SSID)") },
                                    placeholder = { Text("e.g. MyHomeWiFi") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            SetupDivider()
                            SwitchSettingRow(
                                title = "Weather Event Reminders",
                                subtitle = "Remind to bring an umbrella or sunglasses for events with an address",
                                checked = config.weatherEventRemindersEnabled,
                                onCheckedChange = { v -> onUpdateConfig { it.copy(weatherEventRemindersEnabled = v) } }
                            )
                            SetupDivider()
                            SwitchSettingRow(
                                title = "Idle Animations",
                                subtitle = "Subtle weather, event, smart home, media & health motion (pauses in Battery Saver)",
                                checked = config.idleAnimationsEnabled,
                                onCheckedChange = { v -> onUpdateConfig { it.copy(idleAnimationsEnabled = v) } }
                            )
                            SetupDivider()
                            SwitchSettingRow(
                                title = "Hide Status Bar on Home",
                                subtitle = "Show notification icons on the Date row instead",
                                checked = config.hideStatusBarOnHome,
                                onCheckedChange = { v -> onUpdateConfig { it.copy(hideStatusBarOnHome = v) } }
                            )
                            SetupDivider()
                            SwitchSettingRow(
                                title = "Weather in Celsius (°C)",
                                subtitle = "Turn off for Fahrenheit (°F)",
                                checked = config.useCelsius,
                                onCheckedChange = { v -> onUpdateConfig { it.copy(useCelsius = v) } }
                            )
                            SetupDivider()
                            SegmentedChoiceRow(
                                title = "Music App",
                                options = PreferredMusicApp.entries.map { it.label },
                                selectedIndex = config.preferredMusicApp.ordinal,
                                onSelect = { idx ->
                                    onUpdateConfig { it.copy(preferredMusicApp = PreferredMusicApp.entries[idx]) }
                                }
                            )
                            SetupDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .auraInteractive(onClick = onPickDuolingoWidget)
                                    .padding(vertical = AuraSpacing.xxs),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Duolingo Widget Slot",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (config.duolingoWidgetId != -1) "Widget bound · Tap to change" else "Tap to bind Duolingo streak widget",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    item {
                        SectionLabel("Aura Lab")
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(com.omniverselabs.aura_launcher.ui.theme.LocalAuraCornerRadius.current))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .padding(AuraSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(AuraSpacing.md)
                        ) {
                            SwitchSettingRow(
                                title = "Allow Home Rotation",
                                subtitle = "Rotate launcher into landscape on tablets & mounts",
                                checked = config.allowHomeRotation,
                                onCheckedChange = { v -> onUpdateConfig { it.copy(allowHomeRotation = v) } }
                            )
                            SetupDivider()
                            SwitchSettingRow(
                                title = "Screen-Edge Mood Ribbon",
                                subtitle = "Minimal edge indicator for charging, focus timer & upcoming events",
                                checked = config.moodRibbonEnabled,
                                onCheckedChange = { v -> onUpdateConfig { it.copy(moodRibbonEnabled = v) } }
                            )
                            SetupDivider()
                            SwitchSettingRow(
                                title = "Living Clock Digits",
                                subtitle = "Subtle gyro depth tilt on the Home clock",
                                checked = config.livingClockDigitsEnabled,
                                onCheckedChange = { v -> onUpdateConfig { it.copy(livingClockDigitsEnabled = v) } }
                            )
                            SetupDivider()
                            SwitchSettingRow(
                                title = "Dust Layer (Unused Apps)",
                                subtitle = "Soft frost ring on apps not opened in 30+ days",
                                checked = config.dustLayerEnabled,
                                onCheckedChange = { v -> onUpdateConfig { it.copy(dustLayerEnabled = v) } }
                            )
                            SetupDivider()
                            SwitchSettingRow(
                                title = "Auto-Silent During Meetings",
                                subtitle = "Switch to vibrate during active calendar events",
                                checked = config.autoSilentDuringMeetings,
                                onCheckedChange = { v -> onUpdateConfig { it.copy(autoSilentDuringMeetings = v) } }
                            )
                        }
                    }
                }

                SetupSubPage.BACKUP -> {
                    item {
                        SectionLabel("Configuration Backup")
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(com.omniverselabs.aura_launcher.ui.theme.LocalAuraCornerRadius.current))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .padding(AuraSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(AuraSpacing.sm)
                        ) {
                            Text(
                                text = "Save your Aura Launcher layout, categories, clock style, wallpaper settings, and smart home configuration as a JSON file.",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(AuraSpacing.sm)
                            ) {
                                Button(
                                    onClick = onExportBackup,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Export JSON")
                                }
                                OutlinedButton(
                                    onClick = onImportBackup,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Import JSON")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NavigationRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconContainerColor: Color,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .auraInteractive(pressedScale = 0.98f, onClick = onClick)
            .padding(horizontal = AuraSpacing.md, vertical = AuraSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AuraSpacing.sm)
    ) {
        Box(
            modifier = Modifier.size(28.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(24.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = "Open $title",
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun IconPackPreviewRow(
    label: String,
    subtitle: String,
    selected: Boolean,
    packPackage: String?,
    useMinimalFallback: Boolean,
    iconPackManager: IconPackManager,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    var previewBitmap by remember(packPackage, useMinimalFallback) {
        mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null)
    }
    androidx.compose.runtime.LaunchedEffect(packPackage, useMinimalFallback) {
        previewBitmap = withContext(Dispatchers.IO) {
            if (packPackage != null) {
                iconPackManager.loadIconForPackage(packPackage, "com.android.chrome")
            } else {
                runCatching {
                    val drawable = context.packageManager.getApplicationIcon("com.android.chrome")
                    val bmp = android.graphics.Bitmap.createBitmap(
                        96, 96, android.graphics.Bitmap.Config.ARGB_8888
                    )
                    val canvas = android.graphics.Canvas(bmp)
                    drawable.setBounds(0, 0, 96, 96)
                    drawable.draw(canvas)
                    bmp.asImageBitmap()
                }.getOrNull()
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .auraInteractive(pressedScale = 0.98f, onClick = onClick)
            .padding(horizontal = AuraSpacing.md, vertical = AuraSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AuraSpacing.sm)
    ) {
        com.omniverselabs.aura_launcher.ui.theme.AppCircleIcon(
            packageName = "com.android.chrome",
            label = "Chrome",
            bitmap = if (packPackage == null) previewBitmap else null,
            packBitmap = if (packPackage != null) previewBitmap else null,
            useMinimalOPack = useMinimalFallback && packPackage == null,
            fallbackColor = MaterialTheme.colorScheme.primaryContainer,
            size = 40.dp
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
        if (selected) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Selected",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun FontChoiceSection(
    title: String,
    selected: AuraFontOption,
    hasCustomFile: Boolean,
    customPath: String? = null,
    onSelect: (AuraFontOption) -> Unit,
    onImportCustom: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedFamily = remember(selected, customPath) {
        AuraFontRegistry.resolve(selected, customPath)
    }

    Column(verticalArrangement = Arrangement.spacedBy(AuraSpacing.xs)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (hasCustomFile || selected == AuraFontOption.CUSTOM) {
                Text(
                    text = "Import .ttf/.otf",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                        .auraInteractive(onClick = onImportCustom)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
        Box(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                    .auraInteractive(pressedScale = 0.99f) { expanded = true }
                    .padding(horizontal = AuraSpacing.md, vertical = AuraSpacing.sm),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (selected == AuraFontOption.CUSTOM && hasCustomFile) "Custom ✓" else selected.label,
                    fontFamily = selectedFamily,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Choose font",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                AuraFontOption.entries.forEach { opt ->
                    val label = if (opt == AuraFontOption.CUSTOM && hasCustomFile) "Custom ✓" else opt.label
                    val optFamily = AuraFontRegistry.resolve(opt, customPath)
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = label,
                                fontFamily = optFamily,
                                fontWeight = if (selected == opt) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (selected == opt) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        },
                        trailingIcon = if (selected == opt) {
                            {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        } else null,
                        onClick = {
                            expanded = false
                            onSelect(opt)
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WeightChoiceSection(
    title: String,
    selected: ClockWeightOption,
    onSelect: (ClockWeightOption) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(AuraSpacing.xs)) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(AuraSpacing.xs),
            verticalArrangement = Arrangement.spacedBy(AuraSpacing.xs)
        ) {
            ClockWeightOption.entries.forEach { opt ->
                IconPackChip(label = opt.label, selected = selected == opt) {
                    onSelect(opt)
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = AuraSpacing.xxs, bottom = AuraSpacing.xs)
    )
}

@Composable
private fun SetupDivider() {
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)
}

@Composable
private fun PermissionRow(
    title: String,
    subtitle: String,
    granted: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .auraInteractive(pressedScale = 0.98f, onClick = onClick)
            .padding(horizontal = AuraSpacing.md, vertical = AuraSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(text = subtitle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(modifier = Modifier.width(AuraSpacing.sm))
        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(if (granted) SetupPalette.GrantedBg else MaterialTheme.colorScheme.primaryContainer)
                .padding(horizontal = AuraSpacing.sm, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (granted) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = SetupPalette.GrantedFg,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = if (granted) "Granted" else "Enable",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (granted) SetupPalette.GrantedFg else MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}

@Composable
private fun SegmentedChoiceRow(
    title: String,
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(AuraSpacing.xs)) {
        Text(text = title, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            options.forEachIndexed { idx, label ->
                val selected = idx == selectedIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
                        .auraInteractive(onClick = { onSelect(idx) })
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun IconPackChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest)
            .auraInteractive(onClick = onClick)
            .padding(horizontal = AuraSpacing.sm, vertical = 8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun SwitchSettingRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(text = subtitle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary,
                uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest
            )
        )
    }
}

@Composable
private fun ClockSizePreviewAndSlider(
    config: LauncherConfig,
    onUpdateConfig: ((LauncherConfig) -> LauncherConfig) -> Unit
) {
    val hourFontFamily = remember(config.clockFont, config.customClockFontPath, config.clockHourWeight) {
        AuraFontRegistry.resolveForWeight(config.clockFont, config.customClockFontPath, config.clockHourWeight.weight)
    }
    val minuteFontFamily = remember(config.clockFont, config.customClockFontPath, config.clockMinuteWeight) {
        AuraFontRegistry.resolveForWeight(config.clockFont, config.customClockFontPath, config.clockMinuteWeight.weight)
    }
    val clockFontFamily = hourFontFamily
    val now = remember { System.currentTimeMillis() }
    val hourText = remember(now, config.use24HourClock) {
        java.text.SimpleDateFormat(
            if (config.use24HourClock) "HH" else "hh",
            java.util.Locale.getDefault()
        ).format(java.util.Date(now))
    }
    val minText = remember(now) {
        java.text.SimpleDateFormat("mm", java.util.Locale.getDefault()).format(java.util.Date(now))
    }
    val accentColor = MaterialTheme.colorScheme.primary
    val scale = config.clockSizeScale.coerceIn(0.55f, 1.25f)
    val previewFontSp = (54f * scale).sp
    val previewRadius = (com.omniverselabs.aura_launcher.ui.theme.LocalAuraCornerRadius.current * 0.8f).coerceAtLeast(8.dp)
    val hourColor = MaterialTheme.colorScheme.onSurface
    val annotated = androidx.compose.ui.text.buildAnnotatedString {
        pushStyle(
            androidx.compose.ui.text.SpanStyle(
                fontFamily = hourFontFamily,
                fontWeight = config.clockHourWeight.weight,
                color = hourColor
            )
        )
        append(hourText)
        pop()
        pushStyle(
            androidx.compose.ui.text.SpanStyle(
                fontFamily = minuteFontFamily,
                fontWeight = config.clockMinuteWeight.weight,
                color = accentColor
            )
        )
        append(if (config.showClockColon) ":$minText" else minText)
        pop()
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(AuraSpacing.sm)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Clock Size",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.92f))
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "${kotlin.math.round(scale * 100f).toInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.Black
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(112.dp)
                .clip(RoundedCornerShape(previewRadius))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = annotated,
                maxLines = 1,
                softWrap = false,
                style = androidx.compose.ui.text.TextStyle(
                    fontSize = previewFontSp,
                    lineHeight = (previewFontSp.value * 0.92f).sp,
                    fontFamily = clockFontFamily,
                    fontFeatureSettings = "tnum, ss01",
                    letterSpacing = (-0.07f * previewFontSp.value).sp,
                    platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                )
            )
        }
        androidx.compose.material3.Slider(
            value = scale,
            onValueChange = { next ->
                onUpdateConfig { it.copy(clockSizeScale = next.coerceIn(0.55f, 1.25f)) }
            },
            valueRange = 0.55f..1.25f,
            colors = androidx.compose.material3.SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest
            )
        )
    }
}

@Composable
private fun WallpaperPreviewCard(
    label: String,
    isLockScreen: Boolean,
    imagePath: String?,
    isProcedural: Boolean,
    proceduralColor: ProceduralColorOption,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val previewBmp = remember(imagePath, isLockScreen) {
        if (imagePath != null) {
            runCatching {
                val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(imagePath, opts)
                var sample = 1
                while (opts.outWidth / sample > 540 || opts.outHeight / sample > 960) sample *= 2
                BitmapFactory.decodeFile(imagePath, BitmapFactory.Options().apply { inSampleSize = sample })
                    ?.asImageBitmap()
            }.getOrNull()
        } else {
            runCatching {
                val wm = WallpaperManager.getInstance(context)
                val flag = if (isLockScreen) WallpaperManager.FLAG_LOCK else WallpaperManager.FLAG_SYSTEM
                val pfd = wm.getWallpaperFile(flag)
                pfd?.use { fd ->
                    BitmapFactory.decodeFileDescriptor(fd.fileDescriptor)?.asImageBitmap()
                }
            }.getOrNull()
        }
    }

    Box(
        modifier = modifier
            .aspectRatio(9f / 16f)
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                shape = RoundedCornerShape(24.dp)
            )
            .auraInteractive(pressedScale = 0.96f, onClick = onClick)
    ) {
        when {
            isProcedural -> {
                ProceduralWallpaperCanvas(
                    isAudioPlaying = false,
                    colorOption = proceduralColor,
                    isVisible = true,
                    albumTintColor = null,
                    weatherCode = null,
                    isBatterySaver = true,
                    modifier = Modifier.fillMaxSize()
                )
            }
            previewBmp != null -> {
                Image(
                    bitmap = previewBmp,
                    contentDescription = label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                Icon(
                    imageVector = if (isLockScreen) Icons.Rounded.Lock else Icons.Rounded.Home,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier
                        .size(36.dp)
                        .align(Alignment.Center)
                )
            }
        }

        // Subtle mock lock/home silhouette header
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = AuraSpacing.md),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (isLockScreen) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = "10:10",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White.copy(alpha = 0.88f)
            )
        }

        // Bottom label pill
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = AuraSpacing.sm)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f))
                .padding(horizontal = AuraSpacing.sm, vertical = AuraSpacing.xxs)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun DualThemeAccentSelector(
    title: String,
    isDarkPreview: Boolean,
    selectedArgb: Int?,
    presets: List<Pair<Int, String>>,
    onSelect: (Int?) -> Unit
) {
    val cardBg = if (isDarkPreview) Color(0xFF1B1920) else Color(0xFFF3EDF7)
    val hourFg = if (isDarkPreview) Color(0xFFF4EFF7) else Color(0xFF1D1B20)
    val defaultAccent = if (isDarkPreview) Color(0xFFD0BCFF) else Color(0xFF6750A4)
    val previewAccent = selectedArgb?.let { Color(it) } ?: defaultAccent
    var showCustomDialog by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(AuraSpacing.xs)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            // Live mini clock-on-card preview in the actual theme
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(cardBg)
                    .padding(horizontal = AuraSpacing.sm, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "12",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = hourFg
                )
                Text(
                    text = ":34",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = previewAccent
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AuraSpacing.xs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Auto wallpaper reset chip
            Box(
                modifier = Modifier
                    .height(32.dp)
                    .clip(CircleShape)
                    .background(
                        if (selectedArgb == null) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceContainerHighest
                    )
                    .auraInteractive { onSelect(null) }
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Auto",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (selectedArgb == null) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurface
                )
            }
            presets.forEach { (argb, _) ->
                val active = selectedArgb == argb
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color(argb))
                        .then(
                            if (active) Modifier.border(2.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                            else Modifier
                        )
                        .auraInteractive(pressedScale = 0.9f) { onSelect(argb) }
                )
            }
            Box(
                modifier = Modifier
                    .height(32.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                    .auraInteractive { showCustomDialog = true }
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "#",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }

    if (showCustomDialog) {
        val initialArgb = selectedArgb ?: if (isDarkPreview) 0xFFD0BCFF.toInt() else 0xFF6750A4.toInt()
        val initialHsv = remember(initialArgb) {
            FloatArray(3).also { android.graphics.Color.colorToHSV(initialArgb, it) }
        }
        var hue by remember(initialArgb) { mutableFloatStateOf(initialHsv[0]) }
        var sat by remember(initialArgb) { mutableFloatStateOf(initialHsv[1]) }
        var value by remember(initialArgb) { mutableFloatStateOf(initialHsv[2]) }
        val currentArgb = remember(hue, sat, value) {
            android.graphics.Color.HSVToColor(floatArrayOf(hue, sat, value))
        }
        var hexDraft by remember(currentArgb) {
            mutableStateOf(String.format("%06X", currentArgb and 0xFFFFFF))
        }

        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showCustomDialog = false },
            title = { Text("Custom $title") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(AuraSpacing.sm)
                ) {
                    // Live swatch + hex readout
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(AuraSpacing.sm)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(currentArgb))
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                        )
                        OutlinedTextField(
                            value = hexDraft,
                            onValueChange = { raw ->
                                val clean = raw.filter { ch -> ch.isLetterOrDigit() }.take(6)
                                hexDraft = clean
                                if (clean.length == 6) {
                                    runCatching {
                                        val parsed = android.graphics.Color.parseColor("#$clean")
                                        val hsv = FloatArray(3)
                                        android.graphics.Color.colorToHSV(parsed, hsv)
                                        hue = hsv[0]
                                        sat = hsv[1]
                                        value = hsv[2]
                                    }
                                }
                            },
                            label = { Text("Hex (RRGGBB)") },
                            singleLine = true,
                            prefix = { Text("#") },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // 2D Saturation / Value picker pad
                    val pureHueColor = remember(hue) {
                        Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, 1f, 1f)))
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(168.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                            .pointerInput(Unit) {
                                detectTapGestures { pos ->
                                    sat = (pos.x / size.width.toFloat()).coerceIn(0f, 1f)
                                    value = (1f - pos.y / size.height.toFloat()).coerceIn(0f, 1f)
                                }
                            }
                            .pointerInput(Unit) {
                                detectDragGestures { change, _ ->
                                    change.consume()
                                    sat = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                                    value = (1f - change.position.y / size.height.toFloat()).coerceIn(0f, 1f)
                                }
                            }
                    ) {
                        androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                            drawRect(
                                brush = androidx.compose.ui.graphics.Brush.horizontalGradient(
                                    colors = listOf(Color.White, pureHueColor)
                                )
                            )
                            drawRect(
                                brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, Color.Black)
                                )
                            )
                            val cx = sat * size.width
                            val cy = (1f - value) * size.height
                            drawCircle(
                                color = Color.White,
                                radius = 10.dp.toPx(),
                                center = androidx.compose.ui.geometry.Offset(cx, cy),
                                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.5.dp.toPx())
                            )
                            drawCircle(
                                color = Color(currentArgb),
                                radius = 7.dp.toPx(),
                                center = androidx.compose.ui.geometry.Offset(cx, cy)
                            )
                        }
                    }

                    // Hue rainbow slider
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(28.dp)
                            .clip(CircleShape)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f), CircleShape)
                            .pointerInput(Unit) {
                                detectTapGestures { pos ->
                                    hue = (pos.x / size.width.toFloat()).coerceIn(0f, 1f) * 360f
                                }
                            }
                            .pointerInput(Unit) {
                                detectDragGestures { change, _ ->
                                    change.consume()
                                    hue = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f) * 360f
                                }
                            }
                    ) {
                        androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                            val stops = (0..6).map { i ->
                                Color(android.graphics.Color.HSVToColor(floatArrayOf(i * 60f, 1f, 1f)))
                            }
                            drawRect(
                                brush = androidx.compose.ui.graphics.Brush.horizontalGradient(colors = stops)
                            )
                            val hx = (hue / 360f).coerceIn(0f, 1f) * size.width
                            drawCircle(
                                color = Color.White,
                                radius = 11.dp.toPx(),
                                center = androidx.compose.ui.geometry.Offset(hx, size.height / 2f),
                                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3.dp.toPx())
                            )
                            drawCircle(
                                color = pureHueColor,
                                radius = 8.dp.toPx(),
                                center = androidx.compose.ui.geometry.Offset(hx, size.height / 2f)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                androidx.compose.material3.TextButton(
                    onClick = {
                        onSelect(currentArgb)
                        showCustomDialog = false
                    }
                ) { Text("Apply") }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { showCustomDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
