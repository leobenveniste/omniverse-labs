package com.omniverselabs.aura_launcher.ui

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.omniverselabs.aura_launcher.data.CalendarEventItem
import com.omniverselabs.aura_launcher.data.CalendarRepository
import com.omniverselabs.aura_launcher.ui.theme.AuraSpacing
import com.omniverselabs.aura_launcher.ui.theme.auraInteractive
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AgendaPage(
    events: List<CalendarEventItem>,
    hasCalendarPermission: Boolean,
    onDateTap: () -> Unit,
    onNewEventTap: () -> Unit,
    onEventTap: (Long) -> Unit,
    onRequestCalendarPermission: () -> Unit,
    onLongPressEmpty: () -> Unit,
    modifier: Modifier = Modifier
) {
    val todayHeader = remember {
        SimpleDateFormat("EEEE, MMM d", Locale.getDefault()).format(Date())
    }
    val tomorrowLabel = remember {
        val tomorrowMillis = System.currentTimeMillis() + 24L * 60 * 60 * 1000
        "TOMORROW, " + SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(tomorrowMillis)).uppercase()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .auraInteractive(
                pressedScale = 1f,
                onLongClick = onLongPressEmpty,
                onClick = {}
            )
            .padding(horizontal = AuraSpacing.md, vertical = AuraSpacing.md)
    ) {
        // Header: Tappable Date on left, Icon-only '+' pill on right (NO "Agenda" label, NO gear icon)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = AuraSpacing.xs, bottom = AuraSpacing.sm),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = todayHeader,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .auraInteractive(onClick = onDateTap)
                    .padding(vertical = AuraSpacing.xxs, horizontal = AuraSpacing.xxs)
            )

            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .auraInteractive(onClick = onNewEventTap),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "New Calendar Event",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        if (!hasCalendarPermission) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .auraInteractive(onClick = onRequestCalendarPermission)
                    .padding(AuraSpacing.md)
            ) {
                Text(
                    text = "Tap to grant Calendar access and view your full-color agenda.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        } else if (events.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = AuraSpacing.lg)
            ) {
                Text(
                    text = "Clear schedule for the next 72 hours.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.72f)
                )
            }
        } else {
            val firstTomorrowIndex = events.indexOfFirst { it.isTomorrow() }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = AuraSpacing.md),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                itemsIndexed(events, key = { idx, e -> "${e.eventId}_${e.startMillis}_$idx" }) { index, event ->
                    if (index == firstTomorrowIndex) {
                        Text(
                            text = tomorrowLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White.copy(alpha = 0.72f),
                            modifier = Modifier.padding(top = AuraSpacing.xs, bottom = AuraSpacing.xxs)
                        )
                    }
                    CalendarEventRow(
                        event = event,
                        onClick = { onEventTap(event.eventId) }
                    )
                }
            }
        }
    }
}

@Composable
private fun CalendarEventRow(
    event: CalendarEventItem,
    onClick: () -> Unit
) {
    val bgColor = remember(event.colorInt) {
        if (event.colorInt != 0) Color(event.colorInt) else Color(0xFF2B5CE6)
    }
    val fgColor = remember(bgColor) {
        CalendarRepository.contrastTextColor(bgColor)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .auraInteractive(onClick = onClick)
            .padding(horizontal = AuraSpacing.sm, vertical = AuraSpacing.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = event.formattedTime(),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = fgColor.copy(alpha = 0.92f),
            modifier = Modifier.width(48.dp)
        )

        Spacer(modifier = Modifier.width(AuraSpacing.xs))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = event.title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = fgColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (event.location.isNotBlank()) {
                Text(
                    text = event.location,
                    style = MaterialTheme.typography.labelMedium,
                    color = fgColor.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
