package com.omniverselabs.aura_launcher.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import com.omniverselabs.aura_launcher.data.CalendarRepository
import com.omniverselabs.aura_launcher.data.ConnectedDeviceKind
import com.omniverselabs.aura_launcher.data.ConnectivitySignalState
import com.omniverselabs.aura_launcher.data.SystemTogglesState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.omniverselabs.aura_launcher.ui.theme.AuraMotion
import com.omniverselabs.aura_launcher.ui.theme.AuraSpacing
import com.omniverselabs.aura_launcher.ui.theme.auraInteractive

/**
 * Shared Material You (M3 Expressive) corner radius helper for grouped lists & cards.
 * Keeps AppDrawerSheet, AgendaPage, SmartHomePage, and SetupAndSettingsSheet visually unified.
 */
@Composable
fun auraGroupedCardShape(index: Int, count: Int): Shape {
    val outer = com.omniverselabs.aura_launcher.ui.theme.LocalAuraCornerRadius.current
    return when {
        count <= 1 -> RoundedCornerShape(outer)
        index == 0 -> RoundedCornerShape(topStart = outer, topEnd = outer, bottomStart = 4.dp, bottomEnd = 4.dp)
        index == count - 1 -> RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = outer, bottomEnd = outer)
        else -> RoundedCornerShape(4.dp)
    }
}

/**
 * Keeps the native Android status bar hidden inside Compose ModalBottomSheet / Dialog windows
 * so our custom status row stays consistent everywhere.
 */
@Composable
fun HideDialogStatusBar() {
    val view = androidx.compose.ui.platform.LocalView.current
    androidx.compose.runtime.SideEffect {
        val window = (view.parent as? androidx.compose.ui.window.DialogWindowProvider)?.window ?: return@SideEffect
        val controller = androidx.core.view.WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(androidx.core.view.WindowInsetsCompat.Type.statusBars())
    }
}

/**
 * Pinhole-aware top status row rendered above all non-Home pages:
 * Date/Clock on the left, Bluetooth devices + Wi-Fi/Signal + Battery on the right,
 * keeping the center clear for the camera cutout.
 */
@Composable
fun AuraStatusHeaderBar(
    toggles: SystemTogglesState,
    connectivity: ConnectivitySignalState,
    use24HourClock: Boolean = true,
    hasCardContainer: Boolean = false,
    modifier: Modifier = Modifier
) {
    val now = remember { Date() }
    val timeLabel = remember(now, use24HourClock) {
        SimpleDateFormat(if (use24HourClock) "HH:mm" else "h:mm", Locale.getDefault()).format(now)
    }
    val dateLabel = remember(now) {
        SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(now)
    }
    val fg = if (hasCardContainer) MaterialTheme.colorScheme.onSurface else Color.White
    val fgMuted = if (hasCardContainer) MaterialTheme.colorScheme.onSurfaceVariant else Color.White.copy(alpha = 0.78f)
    val pillBg = if (hasCardContainer) MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.90f) else Color.Transparent
    val pillPadH = if (hasCardContainer) AuraSpacing.sm else 0.dp
    val pillPadV = if (hasCardContainer) 4.dp else 0.dp

    val cornerRadius = com.omniverselabs.aura_launcher.ui.theme.LocalAuraCornerRadius.current
    val pillRadius = (cornerRadius * 0.5f).coerceIn(4.dp, 12.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = AuraSpacing.md, end = AuraSpacing.md, top = AuraSpacing.md, bottom = AuraSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(pillRadius))
                .background(pillBg)
                .padding(horizontal = pillPadH, vertical = pillPadV),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AuraSpacing.xs)
        ) {
            Text(
                text = timeLabel,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = fg,
                maxLines = 1
            )
            Text(
                text = dateLabel,
                style = MaterialTheme.typography.labelMedium,
                color = fgMuted,
                maxLines = 1
            )
        }

        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(pillRadius))
                .background(pillBg)
                .padding(horizontal = pillPadH, vertical = pillPadV),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            toggles.connectedDevices.take(2).forEach { dev ->
                val icon = when (dev.kind) {
                    ConnectedDeviceKind.HEADPHONES -> Icons.Rounded.Headphones
                    ConnectedDeviceKind.WATCH -> Icons.Rounded.Watch
                    ConnectedDeviceKind.SPEAKER -> Icons.Rounded.Speaker
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = dev.name,
                        tint = fg,
                        modifier = Modifier.size(13.dp)
                    )
                    dev.batteryPercent?.let { pct ->
                        Text(
                            text = "$pct%",
                            style = MaterialTheme.typography.labelMedium,
                            color = fg,
                            maxLines = 1
                        )
                    }
                }
            }
            val weakSignal = !connectivity.wifiConnected && connectivity.simLevel <= 1
            val lowBattery = !toggles.isCharging && toggles.batteryPercent <= 20
            val statusPulse = if ((weakSignal || lowBattery) && !toggles.isBatterySaver) {
                androidx.compose.animation.core.rememberInfiniteTransition(label = "status_pulse")
                    .animateFloat(
                        initialValue = 0.48f,
                        targetValue = 1.0f,
                        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                            animation = androidx.compose.animation.core.tween(1400),
                            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
                        ),
                        label = "status_alpha"
                    ).value
            } else 1f
            Icon(
                imageVector = if (connectivity.wifiConnected) Icons.Rounded.Wifi else Icons.Rounded.SignalCellularAlt,
                contentDescription = if (connectivity.wifiConnected) "Wi-Fi" else "Cellular",
                tint = if (weakSignal) fg.copy(alpha = statusPulse) else fg,
                modifier = Modifier.size(14.dp)
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                val chargingStatusColor = remember(toggles.batteryPercent, hasCardContainer) {
                    val t = (toggles.batteryPercent / 100f).coerceIn(0f, 1f)
                    val hue = t * 130f
                    Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, 0.62f, if (hasCardContainer) 0.78f else 0.94f)))
                }
                Icon(
                    imageVector = if (toggles.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                    contentDescription = "Battery",
                    tint = when {
                        toggles.isCharging -> chargingStatusColor
                        lowBattery -> Color(0xFFE53935).copy(alpha = statusPulse)
                        else -> fg
                    },
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "${toggles.batteryPercent}%",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = fg,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Unified single-line Health & Activity–style page header used on Calendar, Smart Home,
 * Media, and Health pages. Uses the main adaptive accent color and no 2nd-line subtitle.
 */
@Composable
fun AuraSubPageHeader(
    title: String,
    accentColor: Color,
    leadingIcon: ImageVector? = null,
    leadingBadgeText: String? = null,
    leadingBadgeSubtitle: String? = null,
    onTitleClick: (() -> Unit)? = null,
    actions: @Composable () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val onAccent = remember(accentColor) {
        CalendarRepository.contrastTextColor(accentColor)
    }
    val cornerRadius = com.omniverselabs.aura_launcher.ui.theme.LocalAuraCornerRadius.current
    val gridMetrics = LocalAuraGridMetrics.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(gridMetrics.cellHeight)
            .clip(RoundedCornerShape(cornerRadius))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f))
            .padding(horizontal = AuraSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AuraSpacing.sm)
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .then(
                    if (onTitleClick != null) {
                        Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .auraInteractive(pressedScale = 0.98f, onClick = onTitleClick)
                    } else Modifier
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AuraSpacing.sm)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .padding(horizontal = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                if (leadingBadgeText != null) {
                    if (leadingBadgeSubtitle != null) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = leadingBadgeSubtitle,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = accentColor.copy(alpha = 0.78f),
                                maxLines = 1,
                                lineHeight = androidx.compose.ui.unit.TextUnit(11f, androidx.compose.ui.unit.TextUnitType.Sp)
                            )
                            Text(
                                text = leadingBadgeText,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = accentColor,
                                maxLines = 1,
                                lineHeight = androidx.compose.ui.unit.TextUnit(18f, androidx.compose.ui.unit.TextUnitType.Sp)
                            )
                        }
                    } else {
                        Text(
                            text = leadingBadgeText,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = accentColor,
                            maxLines = 1
                        )
                    }
                } else if (leadingIcon != null) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(AuraSpacing.xs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            actions()
        }
    }
}

/**
 * Shared expressive page header used across AgendaPage, SmartHomePage, AppDrawerSheet, and Settings.
 */
@Composable
fun AuraPageHeader(
    title: String,
    subtitle: String? = null,
    leadingBadge: (@Composable () -> Unit)? = null,
    onTitleClick: (() -> Unit)? = null,
    actions: @Composable () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = AuraSpacing.xs, bottom = AuraSpacing.sm),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .then(
                    if (onTitleClick != null) {
                        Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .auraInteractive(onClick = onTitleClick)
                            .padding(end = AuraSpacing.xs)
                    } else Modifier
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AuraSpacing.sm)
        ) {
            if (leadingBadge != null) {
                leadingBadge()
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(AuraSpacing.xs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            actions()
        }
    }
}

/**
 * Standard 48dp rounded-square (16dp radius) Material You tonal action button with spring + haptic.
 */
@Composable
fun AuraActionIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    emphasized: Boolean = false,
    containerColor: Color = if (emphasized) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f)
    } else {
        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.92f)
    },
    contentColor: Color = if (emphasized) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSecondaryContainer
    },
    modifier: Modifier = Modifier
) {
    val animatedBg by animateColorAsState(
        targetValue = containerColor,
        animationSpec = AuraMotion.expressiveSpec(),
        label = "aura_action_bg"
    )
    val animatedFg by animateColorAsState(
        targetValue = contentColor,
        animationSpec = AuraMotion.expressiveSpec(),
        label = "aura_action_fg"
    )
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(animatedBg)
            .auraInteractive(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = animatedFg,
            modifier = Modifier.size(22.dp)
        )
    }
}

/**
 * Shared M3 pill section chip (highlighted with primaryContainer for Today / Active states).
 */
@Composable
fun AuraSectionChip(
    label: String,
    highlighted: Boolean = false,
    trailingDotColor: Color? = null,
    modifier: Modifier = Modifier
) {
    val bg by animateColorAsState(
        targetValue = if (highlighted) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.88f)
        },
        animationSpec = AuraMotion.expressiveSpec(),
        label = "aura_chip_bg"
    )
    val fg by animateColorAsState(
        targetValue = if (highlighted) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = AuraMotion.expressiveSpec(),
        label = "aura_chip_fg"
    )
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(bg)
            .padding(horizontal = AuraSpacing.sm, vertical = AuraSpacing.xxs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AuraSpacing.xs)
    ) {
        if (trailingDotColor != null) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(trailingDotColor)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = fg
        )
    }
}

/**
 * Translucent Material You tonal card with built-in expressive content size & color animation.
 */
@Composable
fun AuraTonalCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(com.omniverselabs.aura_launcher.ui.theme.LocalAuraCornerRadius.current),
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.90f),
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val animatedBg by animateColorAsState(
        targetValue = containerColor,
        animationSpec = AuraMotion.expressiveSpec(),
        label = "aura_card_bg"
    )
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(animatedBg)
            .animateContentSize(animationSpec = AuraMotion.expressiveSpec())
            .then(
                if (onClick != null || onLongClick != null) {
                    Modifier.auraInteractive(
                        pressedScale = 0.98f,
                        onLongClick = onLongClick,
                        onClick = onClick ?: {}
                    )
                } else Modifier
            )
            .padding(horizontal = AuraSpacing.md, vertical = AuraSpacing.sm),
        content = content
    )
}

/**
 * Consistent empty/permission/setup state card shared across all Material You pages.
 */
@Composable
fun AuraEmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    AuraTonalCard(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.88f),
        onClick = onAction
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AuraSpacing.sm)
        ) {
            val iconRadius = (com.omniverselabs.aura_launcher.ui.theme.LocalAuraCornerRadius.current * 0.7f).coerceAtLeast(8.dp)
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(iconRadius))
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (!subtitle.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(AuraSpacing.xxs))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (!actionLabel.isNullOrBlank() && onAction != null) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .auraInteractive(onClick = onAction)
                        .padding(horizontal = AuraSpacing.sm, vertical = AuraSpacing.xs)
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }
    }
}
