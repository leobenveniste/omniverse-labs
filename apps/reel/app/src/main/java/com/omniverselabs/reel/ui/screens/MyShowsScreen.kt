package com.omniverselabs.reel.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.omniverselabs.reel.data.trakt.CalendarShowEntry
import com.omniverselabs.reel.data.trakt.MediaItem
import com.omniverselabs.reel.data.trakt.UpNextItem
import com.omniverselabs.reel.ui.components.ReelAnimatedToggleIcon
import com.omniverselabs.reel.ui.components.ReelBrandHeader
import com.omniverselabs.reel.ui.components.ReelEmptyStateCard
import com.omniverselabs.reel.ui.components.ReelPosterImage
import com.omniverselabs.reel.ui.components.ReelShimmerPosterGrid
import com.omniverselabs.reel.ui.components.ReelSyncStatusBanner
import com.omniverselabs.reel.ui.components.ReelTextFilterTab
import com.omniverselabs.reel.ui.components.UpcomingCalendarStrip
import com.omniverselabs.reel.ui.theme.LocalReelMetricsFontFamily
import com.omniverselabs.reel.ui.theme.NimblePalette
import com.omniverselabs.reel.ui.theme.ReelSpacing
import com.omniverselabs.reel.ui.theme.reelInteractive
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyShowsScreen(
    isSignedIn: Boolean,
    isSyncing: Boolean,
    syncProgressLabel: String?,
    lastError: String?,
    upNext: List<UpNextItem>,
    calendar: List<CalendarShowEntry>,
    discoverFallback: List<MediaItem>,
    favorites: Set<String>,
    pinFavoritesToTop: Boolean,
    onSearchClick: () -> Unit,
    onSyncClick: () -> Unit,
    onSignInClick: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onMarkWatched: (UpNextItem) -> Unit,
    onOpenMedia: (MediaItem) -> Unit,
    modifier: Modifier = Modifier
) {
    var filter by remember { mutableStateOf("All") }
    var selectedCalendarDate by remember { mutableStateOf<LocalDate?>(null) }

    val upcomingEntries = remember(calendar, upNext, favorites, pinFavoritesToTop) {
        val fromCalendar = calendar.map { entry ->
            UpcomingDisplayEntry(
                show = entry.show,
                code = "S%02d · E%02d".format(entry.season, entry.episode),
                episodeTitle = entry.episodeTitle,
                firstAired = entry.firstAired
            )
        }
        val calendarKeys = calendar.map { "${it.show.traktId}-${it.season}-${it.episode}" }.toSet()
        val today = LocalDate.now()
        val fromUpNext = upNext.mapNotNull { item ->
            val airedRaw = item.firstAired ?: return@mapNotNull null
            val airedDate = runCatching { LocalDate.parse(airedRaw.take(10)) }.getOrNull() ?: return@mapNotNull null
            val key = "${item.show.traktId}-${item.nextSeason}-${item.nextEpisode}"
            if (key in calendarKeys || airedDate.isBefore(today)) null
            else UpcomingDisplayEntry(
                show = item.show,
                code = "S%02d · E%02d".format(item.nextSeason, item.nextEpisode),
                episodeTitle = item.episodeTitle,
                firstAired = airedRaw
            )
        }
        val merged = (fromCalendar + fromUpNext).sortedBy { it.firstAired }
        if (pinFavoritesToTop) merged.sortedByDescending { it.show.key in favorites } else merged
    }

    val filteredUpNext = remember(upNext, filter, favorites, pinFavoritesToTop) {
        val base = when (filter) {
            "Favorites" -> upNext.filter { it.show.key in favorites }
            "Almost done" -> upNext.filter { it.progressFraction >= 0.7f && it.totalAired > 0 }
            else -> upNext
        }
        if (pinFavoritesToTop) base.sortedByDescending { it.show.key in favorites } else base
    }

    val showDiscoverGrid = !isSignedIn || (upNext.isEmpty() && filter == "All")
    val countLabel = when {
        filter == "Upcoming" -> "${upcomingEntries.size} upcoming"
        showDiscoverGrid -> "${discoverFallback.size} shows"
        else -> "${filteredUpNext.size} shows"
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
        contentPadding = PaddingValues(bottom = ReelSpacing.xl)
    ) {
        item {
            ReelBrandHeader(
                title = "My Shows",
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
                    listOf("All", "Favorites", "Upcoming", "Almost done").forEach { tab ->
                        ReelTextFilterTab(
                            label = tab,
                            selected = filter == tab,
                            onClick = { filter = tab }
                        )
                    }
                }
                Text(
                    text = countLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = LocalReelMetricsFontFamily.current,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(ReelSpacing.xs))
        }

        if (!isSignedIn) {
            item {
                Box(modifier = Modifier.padding(horizontal = ReelSpacing.md, vertical = ReelSpacing.xs)) {
                    ReelEmptyStateCard(
                        icon = Icons.AutoMirrored.Rounded.Login,
                        title = "Sign in to Trakt.tv",
                        subtitle = "Track your shows, Up Next progress, and sync across devices with PKCE.",
                        actionLabel = "Sign in",
                        onAction = onSignInClick
                    )
                }
                Spacer(modifier = Modifier.height(ReelSpacing.xs))
            }
        }

        if (filter == "Upcoming") {
            val airingDates = upcomingEntries.mapNotNull {
                runCatching { LocalDate.parse(it.firstAired.take(10)) }.getOrNull()
            }.toSet()
            val visibleUpcoming = if (selectedCalendarDate == null) upcomingEntries else {
                upcomingEntries.filter { it.firstAired.startsWith(selectedCalendarDate.toString()) }
            }
            item {
                UpcomingCalendarStrip(
                    airingDates = airingDates,
                    selectedDate = selectedCalendarDate,
                    onSelectDate = { selectedCalendarDate = it }
                )
                Spacer(modifier = Modifier.height(ReelSpacing.xs))
            }
            if (visibleUpcoming.isEmpty()) {
                item {
                    Box(modifier = Modifier.padding(horizontal = ReelSpacing.md, vertical = ReelSpacing.md)) {
                        ReelEmptyStateCard(
                            icon = Icons.Rounded.Tv,
                            title = if (selectedCalendarDate != null) "Nothing airing on $selectedCalendarDate" else "No upcoming episodes found",
                            subtitle = "Upcoming episodes for your tracked Trakt shows will appear here."
                        )
                    }
                }
            } else {
                val rows = visibleUpcoming.chunked(3)
                items(rows.size) { rowIdx ->
                    val triplet = rows[rowIdx]
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = ReelSpacing.xxs, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(ReelSpacing.xxs)
                    ) {
                        triplet.forEach { entry ->
                            ShowPosterTile(
                                media = entry.show,
                                subtitle = "${entry.code} · ${entry.firstAired.take(10)}",
                                progressFraction = 0f,
                                isFavorite = entry.show.key in favorites,
                                showCheckButton = false,
                                onToggleFavorite = { onToggleFavorite(entry.show.key) },
                                onMarkWatched = {},
                                onClick = { onOpenMedia(entry.show) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(3 - triplet.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        } else if (isSyncing && upNext.isEmpty() && discoverFallback.isEmpty()) {
            item {
                ReelShimmerPosterGrid(rows = 4)
            }
        } else if (showDiscoverGrid) {
            if (discoverFallback.isEmpty()) {
                item {
                    ReelShimmerPosterGrid(rows = 4)
                }
            } else {
                val rows = discoverFallback.chunked(3)
                items(rows.size) { rowIdx ->
                    val triplet = rows[rowIdx]
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = ReelSpacing.xxs, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(ReelSpacing.xxs)
                    ) {
                        triplet.forEach { show ->
                            ShowPosterTile(
                                media = show,
                                subtitle = show.year?.toString() ?: "Show",
                                progressFraction = 0f,
                                isFavorite = show.key in favorites,
                                showCheckButton = false,
                                onToggleFavorite = { onToggleFavorite(show.key) },
                                onMarkWatched = {},
                                onClick = { onOpenMedia(show) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(3 - triplet.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        } else if (filteredUpNext.isEmpty()) {
            item {
                Box(modifier = Modifier.padding(horizontal = ReelSpacing.md, vertical = ReelSpacing.md)) {
                    ReelEmptyStateCard(
                        icon = Icons.Rounded.Tv,
                        title = "No shows in \"$filter\"",
                        subtitle = "Try switching tabs or search for a show to start tracking."
                    )
                }
            }
        } else {
            val rows = filteredUpNext.chunked(3)
            items(rows.size) { rowIdx ->
                val triplet = rows[rowIdx]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = ReelSpacing.xxs, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(ReelSpacing.xxs)
                ) {
                    triplet.forEach { item ->
                        ShowPosterTile(
                            media = item.show,
                            subtitle = item.finaleType ?: "S%02d · E%02d".format(item.nextSeason, item.nextEpisode),
                            progressFraction = item.progressFraction,
                            isFavorite = item.show.key in favorites,
                            showCheckButton = true,
                            onToggleFavorite = { onToggleFavorite(item.show.key) },
                            onMarkWatched = { onMarkWatched(item) },
                            onClick = { onOpenMedia(item.show) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    repeat(3 - triplet.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
    }
}

private data class UpcomingDisplayEntry(
    val show: MediaItem,
    val code: String,
    val episodeTitle: String,
    val firstAired: String
)

@Composable
private fun ShowPosterTile(
    media: MediaItem,
    subtitle: String,
    progressFraction: Float,
    isFavorite: Boolean,
    showCheckButton: Boolean,
    onToggleFavorite: () -> Unit,
    onMarkWatched: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .aspectRatio(2f / 3f)
            .clip(RoundedCornerShape(8.dp))
            .reelInteractive(pressedScale = 0.96f, onClick = onClick)
    ) {
        ReelPosterImage(
            url = media.images.posterUrl,
            title = media.title,
            cornerRadiusDp = 8,
            modifier = Modifier.fillMaxSize()
        )

        // Bottom dark scrim + title + episode code
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Transparent,
                            Color(0xD9111614)
                        )
                    )
                )
                .padding(start = ReelSpacing.xs, end = ReelSpacing.xs, top = ReelSpacing.lg, bottom = ReelSpacing.xs)
        ) {
            Column {
                Text(
                    text = media.title,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = LocalReelMetricsFontFamily.current,
                    color = NimblePalette.SoftMint,
                    maxLines = 1
                )
            }
        }

        // Top-left favorite star button
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(6.dp)
                .size(28.dp)
                .clip(CircleShape)
                .background(Color(0xBF111614))
                .reelInteractive(onClick = onToggleFavorite),
            contentAlignment = Alignment.Center
        ) {
            ReelAnimatedToggleIcon(
                active = isFavorite,
                icon = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                contentDescription = if (isFavorite) "Unfavorite ${media.title}" else "Favorite ${media.title}",
                tint = if (isFavorite) NimblePalette.Terracotta else Color.White,
                modifier = Modifier.size(16.dp)
            )
        }

        // Top-right quick mark-watched button
        if (showCheckButton) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color(0xBF111614))
                    .reelInteractive(onClick = onMarkWatched),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Mark ${media.title} next episode watched",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        // Bottom flush progress bar
        if (progressFraction > 0f) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(Color(0x99111614))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progressFraction.coerceIn(0f, 1f))
                        .height(3.dp)
                        .background(NimblePalette.SoftMint)
                )
            }
        }
    }
}
