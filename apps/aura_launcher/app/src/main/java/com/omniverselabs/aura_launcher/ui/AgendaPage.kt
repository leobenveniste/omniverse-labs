package com.omniverselabs.aura_launcher.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Boy
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Girl
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsMotorsports
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.omniverselabs.aura_launcher.data.CalendarEventItem
import com.omniverselabs.aura_launcher.data.CalendarRepository
import com.omniverselabs.aura_launcher.data.DeviceCalendarInfo
import com.omniverselabs.aura_launcher.ui.components.AuraActionIconButton
import com.omniverselabs.aura_launcher.ui.components.AuraEmptyStateCard
import com.omniverselabs.aura_launcher.ui.components.AuraPageHeader
import com.omniverselabs.aura_launcher.ui.components.AuraSectionChip
import com.omniverselabs.aura_launcher.ui.components.AuraSubPageHeader
import com.omniverselabs.aura_launcher.ui.components.auraGroupedCardShape
import com.omniverselabs.aura_launcher.ui.theme.AuraMotion
import com.omniverselabs.aura_launcher.ui.theme.AuraSpacing
import com.omniverselabs.aura_launcher.ui.theme.auraInteractive
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgendaPage(
    events: List<CalendarEventItem>,
    deviceCalendars: List<DeviceCalendarInfo>,
    hiddenCalendarIds: Set<String>,
    calendarIconKeys: Map<String, String> = emptyMap(),
    calendarColorOverrides: Map<String, Int> = emptyMap(),
    hasCalendarPermission: Boolean,
    isVisible: Boolean = true,
    idleAnimationsEnabled: Boolean = true,
    accentColor: Color = Color.Unspecified,
    cornerRadiusDp: Float = 20f,
    onDateTap: () -> Unit,
    onNewEventTap: () -> Unit,
    onEventTap: (Long) -> Unit,
    onSyncNow: () -> Unit = {},
    onToggleCalendarVisibility: (Long) -> Unit,
    onSetCalendarIcon: (Long, String?) -> Unit = { _, _ -> },
    onSetCalendarColor: (Long, Int?) -> Unit = { _, _ -> },
    onRequestCalendarPermission: () -> Unit,
    onLongPressEmpty: () -> Unit,
    modifier: Modifier = Modifier
) {
    val now = remember { Date() }
    val dayNumber = remember(now) {
        SimpleDateFormat("d", Locale.getDefault()).format(now)
    }
    val shortWeekday = remember(now) {
        SimpleDateFormat("EEE", Locale.getDefault()).format(now).uppercase().replace(".", "")
    }
    val headerTitle = remember(now) {
        SimpleDateFormat("MMMM", Locale.getDefault()).format(now).replaceFirstChar { it.uppercase() }
    }
    var showFilterSheet by remember { mutableStateOf(false) }
    val settingsCalendars = remember(deviceCalendars) {
        val hasBirthdayCal = deviceCalendars.any { cal ->
            cal.displayName.contains("birthday", ignoreCase = true) ||
                cal.displayName.contains("cumpleaños", ignoreCase = true) ||
                cal.displayName.contains("cumpleanos", ignoreCase = true)
        }
        if (hasBirthdayCal) deviceCalendars
        else deviceCalendars + DeviceCalendarInfo(
            id = -999L,
            displayName = "Birthdays",
            accountName = "Separate birthday color & icon",
            colorInt = 0xFFD81B60.toInt()
        )
    }

    val resolvedAccent = if (accentColor != Color.Unspecified) accentColor else MaterialTheme.colorScheme.primaryContainer
    val resolvedOnAccent = remember(resolvedAccent) {
        if (accentColor != Color.Unspecified) CalendarRepository.contrastTextColor(resolvedAccent)
        else Color.Unspecified
    }
    val finalOnAccent = if (resolvedOnAccent != Color.Unspecified) resolvedOnAccent else MaterialTheme.colorScheme.onPrimaryContainer

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .auraInteractive(
                    pressedScale = 1f,
                    onLongClick = onLongPressEmpty,
                    onClick = {}
                )
                .padding(start = AuraSpacing.md, end = AuraSpacing.md, top = 0.dp, bottom = AuraSpacing.md)
        ) {
            AuraSubPageHeader(
                title = headerTitle,
                accentColor = resolvedAccent,
                leadingBadgeText = dayNumber,
                leadingBadgeSubtitle = shortWeekday,
                onTitleClick = onDateTap,
                actions = {
                    if (hasCalendarPermission) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .auraInteractive(pressedScale = 0.92f) { showFilterSheet = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "Agenda Settings",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    AuraActionIconButton(
                        icon = Icons.Rounded.Add,
                        contentDescription = "New Calendar Event",
                        onClick = onNewEventTap,
                        emphasized = true,
                        containerColor = resolvedAccent,
                        contentColor = finalOnAccent,
                        modifier = Modifier.size(40.dp)
                    )
                }
            )

            Spacer(modifier = Modifier.height(AuraSpacing.sm))

            if (!hasCalendarPermission) {
                AuraEmptyStateCard(
                    icon = Icons.Rounded.CalendarMonth,
                    title = "Calendar access needed",
                    subtitle = "Grant permission to view your upcoming agenda in Material You style.",
                    actionLabel = "Grant",
                    onAction = onRequestCalendarPermission
                )
            } else {
                val todayKey = remember {
                    SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
                }
                val displayEvents = remember(events, todayKey, hiddenCalendarIds) {
                    events
                        .filter { it.dayKey() >= todayKey && !(it.isBirthday && "-999" in hiddenCalendarIds) }
                        .sortedWith(
                            compareBy<CalendarEventItem> { it.dayKey() }
                                .thenBy { !it.allDay }
                                .thenBy { it.startMillis }
                        )
                }
                val groupedByDay = remember(displayEvents) {
                    val map = linkedMapOf<String, MutableList<CalendarEventItem>>()
                    displayEvents.forEach { ev ->
                        map.getOrPut(ev.dayKey()) { mutableListOf() }.add(ev)
                    }
                    map.entries.toList()
                }

                val listState = rememberLazyListState()
                LaunchedEffect(isVisible) {
                    if (isVisible && displayEvents.isNotEmpty()) {
                        listState.scrollToItem(0)
                    }
                }

                if (displayEvents.isEmpty()) {
                    AuraEmptyStateCard(
                        icon = Icons.Rounded.EventAvailable,
                        title = "All clear",
                        subtitle = "No upcoming events in the next 30 days.",
                        actionLabel = "Add",
                        onAction = onNewEventTap
                    )
                } else {
                    val currentMonthKey = remember(now) {
                        SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(now)
                    }
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(cornerRadiusDp.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f))
                            .animateContentSize(animationSpec = AuraMotion.expressiveSpec()),
                        contentPadding = PaddingValues(AuraSpacing.sm),
                        verticalArrangement = Arrangement.spacedBy(AuraSpacing.xs)
                    ) {
                        var lastMonthKey: String? = null
                        groupedByDay.forEach { (dayKey, dayEvents) ->
                            val monthKey = dayKey.take(7)
                            val showMonthHeader = lastMonthKey != null && monthKey != lastMonthKey ||
                                (lastMonthKey == null && monthKey != currentMonthKey)
                            if (showMonthHeader) {
                                val monthTitle = runCatching {
                                    val parsed = SimpleDateFormat("yyyy-MM", Locale.US).parse(monthKey)
                                    if (parsed != null) {
                                        SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(parsed)
                                            .replaceFirstChar { it.uppercase() }
                                    } else monthKey
                                }.getOrDefault(monthKey)
                                item(key = "month_header_$monthKey") {
                                    Text(
                                        text = monthTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = resolvedAccent,
                                        modifier = Modifier.padding(top = AuraSpacing.sm, bottom = AuraSpacing.xxs, start = AuraSpacing.xs)
                                    )
                                }
                            }
                            lastMonthKey = monthKey
                            item(key = "day_group_$dayKey") {
                                val isToday = dayKey == todayKey
                                val firstEvent = dayEvents.first()
                                val dayTz = remember(firstEvent.allDay) {
                                    if (firstEvent.allDay) java.util.TimeZone.getTimeZone("UTC")
                                    else java.util.TimeZone.getDefault()
                                }
                                val shortDow = remember(firstEvent.startMillis, dayTz) {
                                    SimpleDateFormat("EEE", Locale.getDefault()).apply { timeZone = dayTz }
                                        .format(Date(firstEvent.startMillis)).uppercase()
                                }
                                val dayNum = remember(firstEvent.startMillis, dayTz) {
                                    SimpleDateFormat("d", Locale.getDefault()).apply { timeZone = dayTz }
                                        .format(Date(firstEvent.startMillis))
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = AuraSpacing.xxs),
                                    horizontalArrangement = Arrangement.spacedBy(AuraSpacing.sm),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    // Stacked Google Calendar–style date column top-aligned with first event
                                    Column(
                                        modifier = Modifier.width(40.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = shortDow,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isToday) resolvedAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = dayNum,
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isToday) resolvedAccent else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        dayEvents.forEachIndexed { idx, event ->
                                            val outerR = cornerRadiusDp.coerceIn(8f, 20f).dp
                                            val innerR = 4.dp
                                            val flowingShape = when {
                                                dayEvents.size <= 1 -> RoundedCornerShape(outerR)
                                                idx == 0 -> RoundedCornerShape(topStart = outerR, topEnd = outerR, bottomStart = innerR, bottomEnd = innerR)
                                                idx == dayEvents.lastIndex -> RoundedCornerShape(topStart = innerR, topEnd = innerR, bottomStart = outerR, bottomEnd = outerR)
                                                else -> RoundedCornerShape(innerR)
                                            }
                                            CalendarEventRow(
                                                event = event,
                                                shape = flowingShape,
                                                customIconKey = (if (event.isBirthday) calendarIconKeys["-999"] else null) ?: calendarIconKeys[event.calendarId.toString()],
                                                colorOverride = (if (event.isBirthday) (calendarColorOverrides["-999"] ?: 0xFFD81B60.toInt()) else calendarColorOverrides[event.calendarId.toString()]),
                                                onClick = { onEventTap(event.eventId) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showFilterSheet) {
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = { showFilterSheet = false },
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
                    verticalArrangement = Arrangement.spacedBy(AuraSpacing.sm)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = AuraSpacing.xxs),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Agenda Settings",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(resolvedAccent)
                                .auraInteractive {
                                    onSyncNow()
                                    showFilterSheet = false
                                }
                                .padding(horizontal = AuraSpacing.sm, vertical = AuraSpacing.xs),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(AuraSpacing.xxs)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Sync,
                                contentDescription = "Sync now",
                                tint = finalOnAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Sync now",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = finalOnAccent
                            )
                        }
                    }
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(AuraSpacing.xxs),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        itemsIndexed(settingsCalendars, key = { _, it -> it.id }) { idx, cal ->
                                val visible = cal.id.toString() !in hiddenCalendarIds
                                val rowShape = auraGroupedCardShape(idx, settingsCalendars.size)
                                val selectedIconKey = calendarIconKeys[cal.id.toString()]
                                val colorOverride = calendarColorOverrides[cal.id.toString()]
                                var showIconMenu by remember(cal.id) { mutableStateOf(false) }
                                var showColorMenu by remember(cal.id) { mutableStateOf(false) }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(rowShape)
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                        .auraInteractive(pressedScale = 0.98f) {
                                            onToggleCalendarVisibility(cal.id)
                                        }
                                        .padding(horizontal = AuraSpacing.md, vertical = AuraSpacing.sm),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(AuraSpacing.xs)
                                ) {
                                    // Separate COLOR SWATCH button
                                    Box {
                                        val swatchDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
                                        val baseCol = colorOverride ?: cal.colorInt
                                        val swatchColor = if (baseCol != 0) {
                                            if (colorOverride != null) Color(colorOverride)
                                            else CalendarRepository.resolveGoogleCalendarColor(baseCol, swatchDark)
                                        } else MaterialTheme.colorScheme.primary
                                        Box(
                                            modifier = Modifier
                                                .size(26.dp)
                                                .clip(CircleShape)
                                                .background(swatchColor)
                                                .auraInteractive(pressedScale = 0.9f) { showColorMenu = true }
                                        )
                                        DropdownMenu(
                                            expanded = showColorMenu,
                                            onDismissRequest = { showColorMenu = false }
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text("Auto (Synced)") },
                                                onClick = {
                                                    showColorMenu = false
                                                    onSetCalendarColor(cal.id, null)
                                                }
                                            )
                                            listOf(
                                                0xFFD50000.toInt() to "Tomato",
                                                0xFFE67C73.toInt() to "Flamingo",
                                                0xFFF4511E.toInt() to "Tangerine",
                                                0xFFF6BF26.toInt() to "Banana",
                                                0xFF33B679.toInt() to "Sage",
                                                0xFF0B8043.toInt() to "Basil",
                                                0xFF039BE5.toInt() to "Peacock",
                                                0xFF3F51B5.toInt() to "Blueberry",
                                                0xFF7986CB.toInt() to "Lavender",
                                                0xFF8E24AA.toInt() to "Grape",
                                                0xFF616161.toInt() to "Graphite",
                                                0xFFD81B60.toInt() to "Birthday"
                                            ).forEach { (argb, cname) ->
                                                DropdownMenuItem(
                                                    leadingIcon = {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(16.dp)
                                                                .clip(CircleShape)
                                                                .background(Color(argb))
                                                        )
                                                    },
                                                    text = { Text(cname) },
                                                    onClick = {
                                                        showColorMenu = false
                                                        onSetCalendarColor(cal.id, argb)
                                                    }
                                                )
                                            }
                                        }
                                    }
                                    // Separate ICON picker button
                                    Box {
                                        val iconVec = calendarIconForKey(selectedIconKey)
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                                .auraInteractive(pressedScale = 0.9f) { showIconMenu = true },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = iconVec ?: Icons.Rounded.CalendarMonth,
                                                contentDescription = "Calendar icon",
                                                tint = if (iconVec != null) MaterialTheme.colorScheme.onSurface
                                                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        DropdownMenu(
                                            expanded = showIconMenu,
                                            onDismissRequest = { showIconMenu = false }
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text("No icon") },
                                                onClick = {
                                                    showIconMenu = false
                                                    onSetCalendarIcon(cal.id, null)
                                                }
                                            )
                                            CALENDAR_ICON_OPTIONS.forEach { (key, label, vec) ->
                                                DropdownMenuItem(
                                                    leadingIcon = {
                                                        Icon(
                                                            imageVector = vec,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    },
                                                    text = { Text(label) },
                                                    onClick = {
                                                        showIconMenu = false
                                                        onSetCalendarIcon(cal.id, key)
                                                    }
                                                )
                                            }
                                        }
                                    }
                                Spacer(modifier = Modifier.width(AuraSpacing.sm))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = cal.displayName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (cal.accountName.isNotBlank()) {
                                        Text(
                                            text = cal.accountName,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Switch(
                                    checked = visible,
                                    onCheckedChange = { onToggleCalendarVisibility(cal.id) }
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
private fun CalendarEventRow(
    event: CalendarEventItem,
    shape: Shape,
    customIconKey: String? = null,
    colorOverride: Int? = null,
    onClick: () -> Unit
) {
    val isDarkTheme = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val bgColor = when {
        colorOverride != null && colorOverride != 0 -> Color(colorOverride)
        event.colorInt != 0 -> CalendarRepository.resolveGoogleCalendarColor(event.colorInt, isDarkTheme)
        else -> MaterialTheme.colorScheme.primary
    }
    val fgColor = remember(bgColor) {
        CalendarRepository.contrastTextColor(bgColor)
    }
    val customIconVec = calendarIconForKey(customIconKey)
    val leadIconVec = if (event.isBirthday) Icons.Rounded.Cake else customIconVec
    val hasVideoLink = remember(event.location) {
        val loc = event.location.lowercase()
        "meet.google.com" in loc || "zoom.us" in loc || "teams.microsoft" in loc || "webex" in loc
    }
    val timeRangeText = remember(event.startMillis, event.endMillis, event.allDay) {
        if (event.allDay) ""
        else {
            val fmt = SimpleDateFormat("HH:mm", Locale.getDefault())
            val start = fmt.format(Date(event.startMillis))
            if (event.endMillis > event.startMillis) "$start–${fmt.format(Date(event.endMillis))}" else start
        }
    }
    val detailLine = remember(timeRangeText, event.location) {
        when {
            timeRangeText.isNotBlank() && event.location.isNotBlank() -> "$timeRangeText at ${event.location}"
            timeRangeText.isNotBlank() -> timeRangeText
            else -> event.location
        }
    }

    if (event.allDay) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(bgColor)
                    .auraInteractive(pressedScale = 0.98f, onClick = onClick)
                    .padding(horizontal = AuraSpacing.sm, vertical = AuraSpacing.xs),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AuraSpacing.xs)
            ) {
                val nowMs = System.currentTimeMillis()
                val isOngoing = nowMs in event.startMillis..event.endMillis
                if (isOngoing) {
                    com.omniverselabs.aura_launcher.ui.components.PulsingLiveDot(
                        color = fgColor,
                        size = 6.dp,
                        active = true
                    )
                }
            if (leadIconVec != null) {
                Icon(
                    imageVector = leadIconVec,
                    contentDescription = if (event.isBirthday) "Birthday" else "Calendar",
                    tint = fgColor,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = if (event.isBirthday) event.birthdayDisplayName() else event.title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = fgColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(bgColor)
                    .auraInteractive(pressedScale = 0.98f, onClick = onClick)
                    .padding(horizontal = AuraSpacing.sm, vertical = AuraSpacing.xs),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AuraSpacing.xs)
            ) {
                val nowMs = System.currentTimeMillis()
                val isOngoing = nowMs in event.startMillis..event.endMillis
                if (isOngoing) {
                    com.omniverselabs.aura_launcher.ui.components.PulsingLiveDot(
                        color = fgColor,
                        size = 6.dp,
                        active = true
                    )
                }
            if (leadIconVec != null) {
                Icon(
                    imageVector = leadIconVec,
                    contentDescription = if (event.isBirthday) "Birthday" else "Calendar",
                    tint = fgColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = if (event.isBirthday) event.birthdayDisplayName() else event.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = fgColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (detailLine.isNotBlank()) {
                    Text(
                        text = detailLine,
                        style = MaterialTheme.typography.labelMedium,
                        color = fgColor.copy(alpha = 0.88f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (hasVideoLink) {
                Icon(
                    imageVector = Icons.Rounded.Videocam,
                    contentDescription = "Video call",
                    tint = fgColor,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

private val CALENDAR_ICON_OPTIONS: List<Triple<String, String, androidx.compose.ui.graphics.vector.ImageVector>> = listOf(
    Triple("cake", "Birthday", Icons.Rounded.Cake),
    Triple("work", "Work", Icons.Rounded.Work),
    Triple("home", "Home", Icons.Rounded.Home),
    Triple("family", "Family", Icons.Rounded.FamilyRestroom),
    Triple("son", "Son", Icons.Rounded.Boy),
    Triple("daughter", "Daughter", Icons.Rounded.Girl),
    Triple("love", "Love", Icons.Rounded.Favorite),
    Triple("heart", "Love", Icons.Rounded.Favorite),
    Triple("soccer", "Soccer", Icons.Rounded.SportsSoccer),
    Triple("f1", "Formula 1", Icons.Rounded.SportsMotorsports),
    Triple("payments", "Payments", Icons.Rounded.Payments),
    Triple("jewish", "Jewish Holidays", Icons.Rounded.AutoAwesome),
    Triple("star", "Important", Icons.Rounded.Star),
    Triple("fitness", "Fitness", Icons.Rounded.FitnessCenter),
    Triple("flight", "Travel", Icons.Rounded.Flight),
    Triple("music", "Music", Icons.Rounded.MusicNote),
    Triple("medical", "Health", Icons.Rounded.LocalHospital),
    Triple("school", "Study", Icons.Rounded.School)
)

private fun calendarIconForKey(key: String?): androidx.compose.ui.graphics.vector.ImageVector? {
    if (key.isNullOrBlank()) return null
    if (key == "child") return Icons.Rounded.Boy
    return CALENDAR_ICON_OPTIONS.firstOrNull { it.first == key }?.third
}
