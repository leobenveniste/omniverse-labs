package com.omniverselabs.aura_launcher.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.omniverselabs.aura_launcher.data.LauncherConfig
import com.omniverselabs.aura_launcher.data.TopClockStyle
import com.omniverselabs.aura_launcher.ui.theme.AuraSpacing
import com.omniverselabs.aura_launcher.ui.theme.SetupPalette
import com.omniverselabs.aura_launcher.ui.theme.ThemePreference
import com.omniverselabs.aura_launcher.ui.theme.auraInteractive

data class PermissionStatusSnapshot(
    val isDefaultHome: Boolean,
    val hasCalendar: Boolean,
    val hasLocation: Boolean,
    val hasBluetooth: Boolean,
    val hasNotificationAccess: Boolean,
    val hasDndAccess: Boolean,
    val hasWriteSettings: Boolean,
    val hasAccessibility: Boolean
)

@Composable
fun SetupAndSettingsSheet(
    config: LauncherConfig,
    permissions: PermissionStatusSnapshot,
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
    onUpdateConfig: ((LauncherConfig) -> LauncherConfig) -> Unit,
    onResetGridOrder: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SetupPalette.Background)
            .padding(horizontal = AuraSpacing.md, vertical = AuraSpacing.md)
    ) {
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
                    .background(SetupPalette.Surface)
                    .auraInteractive(onClick = onClose),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = SetupPalette.OnSurface
                )
            }
            Spacer(modifier = Modifier.width(AuraSpacing.sm))
            Column {
                Text(
                    text = "Aura Setup & Studio",
                    style = MaterialTheme.typography.titleMedium,
                    color = SetupPalette.OnSurface
                )
                Text(
                    text = "Neutral dark gray · Long-press background anytime",
                    style = MaterialTheme.typography.labelMedium,
                    color = SetupPalette.OnSurfaceMuted
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = AuraSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(AuraSpacing.md)
        ) {
            item {
                SectionLabel("System Permissions")
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(SetupPalette.Surface)
                ) {
                    PermissionRow("Default Home", "Set Aura as your primary launcher", permissions.isDefaultHome, onRequestDefaultHome)
                    SetupDivider()
                    PermissionRow("Calendar", "Powers full-color agenda & countdown", permissions.hasCalendar, onRequestCalendar)
                    SetupDivider()
                    PermissionRow("Location", "Local weather & save parking spot", permissions.hasLocation, onRequestLocation)
                    SetupDivider()
                    PermissionRow("Bluetooth", "Split headphone battery & Commute Mode", permissions.hasBluetooth, onRequestBluetooth)
                    SetupDivider()
                    PermissionRow("Notification Access", "Media player & Pulse Ambient Horizon", permissions.hasNotificationAccess, onRequestNotificationAccess)
                    SetupDivider()
                    PermissionRow("Do Not Disturb", "Full mute mode in sound toggle", permissions.hasDndAccess, onRequestDndAccess)
                    SetupDivider()
                    PermissionRow("Modify System Settings", "Rotation lock quick toggle", permissions.hasWriteSettings, onRequestWriteSettings)
                    SetupDivider()
                    PermissionRow("Accessibility Service", "Double-tap lock & shade gestures", permissions.hasAccessibility, onRequestAccessibility)
                }
            }

            item {
                SectionLabel("Living Workspace & Kinetics")
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(SetupPalette.Surface)
                        .padding(AuraSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(AuraSpacing.md)
                ) {
                    SwitchSettingRow(
                        title = "Procedural Shader Wallpaper",
                        subtitle = "Sun-angle & audio-reactive generative backdrop",
                        checked = config.generativeWallpaperEnabled,
                        onCheckedChange = { v -> onUpdateConfig { it.copy(generativeWallpaperEnabled = v) } }
                    )
                    SetupDivider()
                    SwitchSettingRow(
                        title = "Kinetic Wheel / Compass",
                        subtitle = "Spinning bottom dial with haptic detents",
                        checked = config.kineticWheelEnabled,
                        onCheckedChange = { v -> onUpdateConfig { it.copy(kineticWheelEnabled = v) } }
                    )
                    SetupDivider()
                    SwitchSettingRow(
                        title = "Canvas Shapes & Letter-Scrubbing",
                        subtitle = "Draw Circle, Triangle, Wave, Arrow or letters",
                        checked = config.canvasGesturesEnabled,
                        onCheckedChange = { v -> onUpdateConfig { it.copy(canvasGesturesEnabled = v) } }
                    )
                    SetupDivider()
                    SwitchSettingRow(
                        title = "Commute Mode (Car Bluetooth)",
                        subtitle = "Oversized kinetic tiles for Maps, Media & Gemini",
                        checked = config.commuteModeAuto,
                        onCheckedChange = { v -> onUpdateConfig { it.copy(commuteModeAuto = v) } }
                    )
                    SetupDivider()
                    SwitchSettingRow(
                        title = "Night Calm Mode",
                        subtitle = "Softens contrast automatically after 22:00",
                        checked = config.nightCalmEnabled,
                        onCheckedChange = { v -> onUpdateConfig { it.copy(nightCalmEnabled = v) } }
                    )
                }
            }

            item {
                SectionLabel("Appearance & Clock")
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(SetupPalette.Surface)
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
                        title = "Minimal-O Circular Icons",
                        subtitle = "Flat pastel circles with unified glyphs",
                        checked = config.useMinimalOPack,
                        onCheckedChange = { v -> onUpdateConfig { it.copy(useMinimalOPack = v) } }
                    )
                    SetupDivider()
                    SwitchSettingRow(
                        title = "24-Hour Clock",
                        subtitle = "Use 24h time format",
                        checked = config.use24HourClock,
                        onCheckedChange = { v -> onUpdateConfig { it.copy(use24HourClock = v) } }
                    )
                }
            }

            item {
                SectionLabel("Widgets, Backup & Grid")
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(SetupPalette.Surface)
                        .padding(AuraSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(AuraSpacing.md)
                ) {
                    SwitchSettingRow(
                        title = "Weather in Celsius (°C)",
                        subtitle = "Turn off for Fahrenheit (°F)",
                        checked = config.useCelsius,
                        onCheckedChange = { v -> onUpdateConfig { it.copy(useCelsius = v) } }
                    )
                    SetupDivider()
                    SwitchSettingRow(
                        title = "Auto-Open Drawer Keyboard",
                        subtitle = "Focus search when swiping up",
                        checked = config.autoOpenKeyboard,
                        onCheckedChange = { v -> onUpdateConfig { it.copy(autoOpenKeyboard = v) } }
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
                                color = SetupPalette.OnSurface
                            )
                            Text(
                                text = if (config.duolingoWidgetId != -1) "Widget bound · Tap to change" else "Tap to bind Duolingo streak widget",
                                style = MaterialTheme.typography.labelMedium,
                                color = SetupPalette.OnSurfaceMuted
                            )
                        }
                    }
                    SetupDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(AuraSpacing.sm)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(SetupPalette.SurfaceVariant)
                                .auraInteractive(onClick = onExportBackup)
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Export JSON",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SetupPalette.OnSurface
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(SetupPalette.SurfaceVariant)
                                .auraInteractive(onClick = onImportBackup)
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Import JSON",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SetupPalette.OnSurface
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
                        Text(
                            text = "Reset Page 1 Grid Arrangement",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SetupPalette.OnSurface
                        )
                    }
                }
            }

            item {
                SectionLabel("One-Tap Battery Saver (Optional ADB)")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(SetupPalette.Surface)
                        .auraInteractive {
                            val cmd = "adb shell pm grant ${context.packageName} android.permission.WRITE_SECURE_SETTINGS"
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("ADB Command", cmd))
                            Toast.makeText(context, "Copied ADB command", Toast.LENGTH_SHORT).show()
                        }
                        .padding(AuraSpacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Grant WRITE_SECURE_SETTINGS",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SetupPalette.OnSurface
                        )
                        Text(
                            text = "Tap to copy ADB command for direct Battery Saver toggle",
                            style = MaterialTheme.typography.labelMedium,
                            color = SetupPalette.OnSurfaceMuted
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = "Copy ADB command",
                        tint = SetupPalette.OnSurfaceMuted
                    )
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
        color = SetupPalette.OnSurfaceMuted,
        modifier = Modifier.padding(start = AuraSpacing.xxs, bottom = AuraSpacing.xs)
    )
}

@Composable
private fun SetupDivider() {
    HorizontalDivider(color = SetupPalette.Divider, thickness = 1.dp)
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
            Text(text = title, style = MaterialTheme.typography.bodyMedium, color = SetupPalette.OnSurface)
            Text(text = subtitle, style = MaterialTheme.typography.labelMedium, color = SetupPalette.OnSurfaceMuted)
        }
        Spacer(modifier = Modifier.width(AuraSpacing.sm))
        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(if (granted) SetupPalette.GrantedBg else SetupPalette.Accent)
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
                color = if (granted) SetupPalette.GrantedFg else SetupPalette.OnAccent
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
        Text(text = title, style = MaterialTheme.typography.bodyMedium, color = SetupPalette.OnSurface)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CircleShape)
                .background(SetupPalette.SurfaceVariant)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            options.forEachIndexed { idx, label ->
                val selected = idx == selectedIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(if (selected) SetupPalette.Accent else Color.Transparent)
                        .auraInteractive(onClick = { onSelect(idx) })
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (selected) SetupPalette.OnAccent else SetupPalette.OnSurfaceMuted
                    )
                }
            }
        }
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
            Text(text = title, style = MaterialTheme.typography.bodyMedium, color = SetupPalette.OnSurface)
            Text(text = subtitle, style = MaterialTheme.typography.labelMedium, color = SetupPalette.OnSurfaceMuted)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = SetupPalette.OnAccent,
                checkedTrackColor = SetupPalette.Accent,
                uncheckedThumbColor = SetupPalette.OnSurfaceMuted,
                uncheckedTrackColor = SetupPalette.SurfaceVariant
            )
        )
    }
}
