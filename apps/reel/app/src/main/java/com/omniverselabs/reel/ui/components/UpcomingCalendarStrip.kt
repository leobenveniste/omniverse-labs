package com.omniverselabs.reel.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.omniverselabs.reel.ui.theme.LocalReelMetricsFontFamily
import com.omniverselabs.reel.ui.theme.NimblePalette
import com.omniverselabs.reel.ui.theme.ReelSpacing
import com.omniverselabs.reel.ui.theme.reelInteractive
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

/**
 * Compact 14-day calendar strip rendered at the top of My Shows -> Upcoming.
 * Shows indicator dots on dates that have airing episodes; tapping a day filters the list.
 */
@Composable
fun UpcomingCalendarStrip(
    airingDates: Set<LocalDate>,
    selectedDate: LocalDate?,
    onSelectDate: (LocalDate?) -> Unit,
    modifier: Modifier = Modifier
) {
    val days = remember {
        val today = LocalDate.now()
        (0..13).map { today.plusDays(it.toLong()) }
    }

    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = ReelSpacing.md, vertical = ReelSpacing.xs),
        horizontalArrangement = Arrangement.spacedBy(ReelSpacing.xs)
    ) {
        items(days, key = { it.toString() }) { date ->
            val isSelected = selectedDate == date
            val hasEpisode = date in airingDates
            val isToday = date == LocalDate.now()

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        when {
                            isSelected -> MaterialTheme.colorScheme.primary
                            isToday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                            else -> MaterialTheme.colorScheme.surfaceContainer
                        }
                    )
                    .reelInteractive(onClick = {
                        onSelectDate(if (isSelected) null else date)
                    })
                    .padding(vertical = ReelSpacing.xs)
            ) {
                Text(
                    text = date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).take(3),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${date.dayOfMonth}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontFamily = LocalReelMetricsFontFamily.current,
                    fontWeight = FontWeight.Bold,
                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                !hasEpisode -> androidx.compose.ui.graphics.Color.Transparent
                                isSelected -> MaterialTheme.colorScheme.onPrimary
                                else -> NimblePalette.Terracotta
                            }
                        )
                )
            }
        }
    }
}
