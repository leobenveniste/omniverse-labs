package com.omniverselabs.reel.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.omniverselabs.reel.data.trakt.HistoryEntry
import com.omniverselabs.reel.data.trakt.MediaItem
import com.omniverselabs.reel.data.trakt.MediaType
import com.omniverselabs.reel.ui.components.ReelBrandHeader
import com.omniverselabs.reel.ui.components.ReelEmptyStateCard
import com.omniverselabs.reel.ui.components.ReelPosterImage
import com.omniverselabs.reel.ui.components.ReelShimmerRowList
import com.omniverselabs.reel.ui.components.ReelSyncStatusBanner
import com.omniverselabs.reel.ui.components.ReelTextFilterTab
import com.omniverselabs.reel.ui.components.ReelTonalCard
import com.omniverselabs.reel.ui.theme.LocalReelMetricsFontFamily
import com.omniverselabs.reel.ui.theme.ReelSpacing
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    isSignedIn: Boolean,
    isSyncing: Boolean,
    syncProgressLabel: String?,
    lastError: String?,
    history: List<HistoryEntry>,
    onSearchClick: () -> Unit,
    onSyncClick: () -> Unit,
    onSignInClick: () -> Unit,
    onOpenMedia: (MediaItem) -> Unit,
    modifier: Modifier = Modifier
) {
    var filter by remember { mutableStateOf("All") }

    val filtered = remember(history, filter) {
        when (filter) {
            "Shows" -> history.filter { it.media.type == MediaType.SHOW }
            "Movies" -> history.filter { it.media.type == MediaType.MOVIE }
            else -> history
        }
    }

    val grouped = remember(filtered) {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val yesterday = today.minusDays(1)
        val weekAgo = today.minusDays(7)
        filtered.groupBy { entry ->
            val date = runCatching { Instant.parse(entry.watchedAt).atZone(zone).toLocalDate() }
                .getOrNull() ?: return@groupBy "Earlier"
            when {
                date == today -> "Today"
                date == yesterday -> "Yesterday"
                date.isAfter(weekAgo) -> "This Week"
                else -> "Earlier"
            }
        }
    }

    PullToRefreshBox(
        isRefreshing = isSyncing,
        onRefresh = onSyncClick,
        modifier = modifier.fillMaxSize()
    ) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = ReelSpacing.xl),
        verticalArrangement = Arrangement.spacedBy(ReelSpacing.xs)
    ) {
        item {
            ReelBrandHeader(
                title = "History",
                isSyncing = isSyncing,
                onSyncClick = onSyncClick,
                onSearchClick = onSearchClick
            )
            ReelSyncStatusBanner(
                isSyncing = isSyncing,
                progressLabel = syncProgressLabel,
                errorMessage = lastError,
                onRetry = onSyncClick
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ReelSpacing.md, vertical = ReelSpacing.xxs),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(ReelSpacing.md)) {
                    listOf("All", "Shows", "Movies").forEach { tab ->
                        ReelTextFilterTab(
                            label = tab,
                            selected = filter == tab,
                            onClick = { filter = tab }
                        )
                    }
                }
                Text(
                    text = "${filtered.size} watched",
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = LocalReelMetricsFontFamily.current,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(ReelSpacing.xxs))
        }

        if (!isSignedIn) {
            item {
                Box(modifier = Modifier.padding(horizontal = ReelSpacing.md, vertical = ReelSpacing.sm)) {
                    ReelEmptyStateCard(
                        icon = Icons.AutoMirrored.Rounded.Login,
                        title = "Sign in to see your history",
                        subtitle = "Your watched movies and episodes from Trakt.tv will appear grouped by day.",
                        actionLabel = "Sign in",
                        onAction = onSignInClick
                    )
                }
            }
        } else if (filtered.isEmpty() && isSyncing) {
            item {
                ReelShimmerRowList(count = 6)
            }
        } else if (filtered.isEmpty()) {
            item {
                Box(modifier = Modifier.padding(horizontal = ReelSpacing.md, vertical = ReelSpacing.sm)) {
                    ReelEmptyStateCard(
                        icon = Icons.Rounded.History,
                        title = "No watch history yet",
                        subtitle = "Check off an episode or movie and it will show up here."
                    )
                }
            }
        } else {
            val sectionOrder = listOf("Today", "Yesterday", "This Week", "Earlier")
            sectionOrder.forEach { section ->
                val entries = grouped[section] ?: return@forEach
                item(key = "hdr_$section") {
                    Text(
                        text = section,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(
                            start = ReelSpacing.md,
                            end = ReelSpacing.md,
                            top = ReelSpacing.xs,
                            bottom = ReelSpacing.xxs
                        )
                    )
                }
                items(entries, key = { it.historyId }) { entry ->
                    ReelTonalCard(
                        shape = RoundedCornerShape(16.dp),
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        onClick = { onOpenMedia(entry.media) },
                        modifier = Modifier.padding(horizontal = ReelSpacing.md)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(ReelSpacing.sm)
                        ) {
                            ReelPosterImage(
                                url = entry.media.images.posterUrl,
                                title = entry.media.title,
                                cornerRadiusDp = 12,
                                modifier = Modifier.width(48.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entry.media.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = if (entry.season != null && entry.episode != null) {
                                        "S%02d · E%02d · %s".format(
                                            entry.season,
                                            entry.episode,
                                            entry.episodeTitle.orEmpty()
                                        ).trimEnd(' ', '·')
                                    } else {
                                        buildString {
                                            append("Movie")
                                            if (entry.media.runtimeMinutes > 0) {
                                                val h = entry.media.runtimeMinutes / 60
                                                val m = entry.media.runtimeMinutes % 60
                                                append(" · ")
                                                append(if (h > 0) "${h}h %02dm".format(m) else "${m}m")
                                            }
                                        }
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = formatRelativeTime(entry.watchedAt),
                                style = MaterialTheme.typography.labelMedium,
                                fontFamily = LocalReelMetricsFontFamily.current,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
    }
}

private fun formatRelativeTime(iso: String): String = runCatching {
    val instant = Instant.parse(iso)
    val now = Instant.now()
    val dur = Duration.between(instant, now)
    val zone = ZoneId.systemDefault()
    val date = instant.atZone(zone).toLocalDate()
    val today = LocalDate.now(zone)
    when {
        dur.toMinutes() < 60 -> "${dur.toMinutes().coerceAtLeast(1)}m ago"
        date == today -> "${dur.toHours()}h ago"
        date == today.minusDays(1) -> DateTimeFormatter.ofPattern("h:mm a").format(instant.atZone(zone))
        else -> DateTimeFormatter.ofPattern("EEE").format(date)
    }
}.getOrDefault(iso.take(10))
