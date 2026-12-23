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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import com.omniverselabs.reel.data.trakt.HistoryEntry
import com.omniverselabs.reel.data.trakt.MediaItem
import com.omniverselabs.reel.data.trakt.MediaType
import com.omniverselabs.reel.data.trakt.WatchlistEntry
import com.omniverselabs.reel.ui.components.ReelAnimatedToggleIcon
import com.omniverselabs.reel.ui.components.ReelBrandHeader
import com.omniverselabs.reel.ui.components.ReelEmptyStateCard
import com.omniverselabs.reel.ui.components.ReelPosterImage
import com.omniverselabs.reel.ui.components.ReelShimmerPosterGrid
import com.omniverselabs.reel.ui.components.ReelSyncStatusBanner
import com.omniverselabs.reel.ui.components.ReelTextFilterTab
import com.omniverselabs.reel.ui.theme.LocalReelMetricsFontFamily
import com.omniverselabs.reel.ui.theme.NimblePalette
import com.omniverselabs.reel.ui.theme.ReelSpacing
import com.omniverselabs.reel.ui.theme.reelInteractive

enum class MovieSortOption(val label: String) {
    ALPHA_ASC("Title (A–Z)"),
    ALPHA_DESC("Title (Z–A)"),
    RELEASE_DESC("Release Date (Newest)"),
    RELEASE_ASC("Release Date (Oldest)")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoviesScreen(
    isSyncing: Boolean,
    syncProgressLabel: String?,
    lastError: String?,
    watchlist: List<WatchlistEntry>,
    history: List<HistoryEntry>,
    discoverMovies: List<MediaItem>,
    favorites: Set<String>,
    pinFavoritesToTop: Boolean,
    onSearchClick: () -> Unit,
    onSyncClick: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onMarkMovieWatched: (MediaItem) -> Unit,
    onOpenMedia: (MediaItem) -> Unit,
    modifier: Modifier = Modifier
) {
    var filter by remember { mutableStateOf("All") }
    var sortOption by remember { mutableStateOf(MovieSortOption.RELEASE_DESC) }
    var showSortMenu by remember { mutableStateOf(false) }

    val watchedMovieIds = remember(history) {
        history.filter { it.media.type == MediaType.MOVIE }.map { it.media.traktId }.toSet()
    }
    val watchlistMovies = remember(watchlist) {
        watchlist.filter { it.media.type == MediaType.MOVIE }.map { it.media }
    }
    val watchedMovies = remember(history) {
        history.filter { it.media.type == MediaType.MOVIE }.map { it.media }.distinctBy { it.traktId }
    }

    val allMovies = remember(watchlistMovies, watchedMovies, discoverMovies) {
        (watchlistMovies + watchedMovies + discoverMovies).distinctBy { it.traktId }
    }

    val filtered = remember(filter, sortOption, allMovies, watchlistMovies, watchedMovies, favorites, pinFavoritesToTop) {
        val base = when (filter) {
            "Favorites" -> allMovies.filter { it.key in favorites }
            "Watchlist" -> watchlistMovies
            "Watched" -> watchedMovies
            else -> allMovies
        }
        val sorted = when (sortOption) {
            MovieSortOption.ALPHA_ASC -> base.sortedBy { it.title.lowercase() }
            MovieSortOption.ALPHA_DESC -> base.sortedByDescending { it.title.lowercase() }
            MovieSortOption.RELEASE_DESC -> base.sortedByDescending { it.year ?: 0 }
            MovieSortOption.RELEASE_ASC -> base.sortedBy { it.year ?: Int.MAX_VALUE }
        }
        if (pinFavoritesToTop) sorted.sortedByDescending { it.key in favorites } else sorted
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
                title = "Movies",
                isSyncing = isSyncing,
                onSyncClick = onSyncClick,
                onSearchClick = onSearchClick,
                trailing = {
                    Box {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainer)
                                .reelInteractive(onClick = { showSortMenu = true }),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Sort,
                                contentDescription = "Sort movies",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = showSortMenu,
                            onDismissRequest = { showSortMenu = false }
                        ) {
                            MovieSortOption.entries.forEach { option ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = option.label,
                                            fontWeight = if (sortOption == option) FontWeight.SemiBold else FontWeight.Normal,
                                            color = if (sortOption == option) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.onSurface
                                        )
                                    },
                                    trailingIcon = if (sortOption == option) {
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
                                        sortOption = option
                                        showSortMenu = false
                                    }
                                )
                            }
                        }
                    }
                }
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
                    listOf("All", "Favorites", "Watchlist", "Watched").forEach { tab ->
                        ReelTextFilterTab(
                            label = tab,
                            selected = filter == tab,
                            onClick = { filter = tab }
                        )
                    }
                }
                Text(
                    text = "${filtered.size} movies",
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = LocalReelMetricsFontFamily.current,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(ReelSpacing.xs))
        }

        if (filtered.isEmpty() && isSyncing) {
            item {
                ReelShimmerPosterGrid(rows = 4)
            }
        } else if (filtered.isEmpty()) {
            item {
                Box(modifier = Modifier.padding(horizontal = ReelSpacing.md, vertical = ReelSpacing.md)) {
                    ReelEmptyStateCard(
                        icon = Icons.Rounded.Movie,
                        title = "No movies in \"$filter\"",
                        subtitle = "Search for movies on Trakt or switch filter tabs."
                    )
                }
            }
        } else {
            val rows = filtered.chunked(3)
            items(rows.size) { rowIdx ->
                val triplet = rows[rowIdx]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = ReelSpacing.xxs, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(ReelSpacing.xxs)
                ) {
                    triplet.forEach { movie ->
                        val isWatched = movie.traktId in watchedMovieIds
                        val isFav = movie.key in favorites
                        val metaLine = remember(movie.year, movie.runtimeMinutes) {
                            buildString {
                                movie.year?.let { append("$it") }
                                if (movie.runtimeMinutes > 0) {
                                    if (isNotEmpty()) append(" · ")
                                    val h = movie.runtimeMinutes / 60
                                    val m = movie.runtimeMinutes % 60
                                    append(if (h > 0) "${h}h ${m}m" else "${m}m")
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(2f / 3f)
                                .clip(RoundedCornerShape(8.dp))
                                .reelInteractive(pressedScale = 0.96f) { onOpenMedia(movie) }
                        ) {
                            ReelPosterImage(
                                url = movie.images.posterUrl,
                                title = movie.title,
                                cornerRadiusDp = 8,
                                modifier = Modifier.fillMaxSize()
                            )

                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color.Transparent, Color(0xD9111614))
                                        )
                                    )
                                    .padding(start = ReelSpacing.xs, end = ReelSpacing.xs, top = ReelSpacing.lg, bottom = ReelSpacing.xs)
                            ) {
                                Column {
                                    Text(
                                        text = movie.title,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (metaLine.isNotBlank()) {
                                        Text(
                                            text = metaLine,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontFamily = LocalReelMetricsFontFamily.current,
                                            color = NimblePalette.SoftMint,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(6.dp)
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xBF111614))
                                    .reelInteractive(onClick = { onToggleFavorite(movie.key) }),
                                contentAlignment = Alignment.Center
                            ) {
                                ReelAnimatedToggleIcon(
                                    active = isFav,
                                    icon = if (isFav) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                    contentDescription = if (isFav) "Unfavorite" else "Favorite",
                                    tint = if (isFav) NimblePalette.Terracotta else Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isWatched) NimblePalette.ForestPrimary else Color(0xBF111614)
                                    )
                                    .reelInteractive(onClick = { onMarkMovieWatched(movie) }),
                                contentAlignment = Alignment.Center
                            ) {
                                ReelAnimatedToggleIcon(
                                    active = isWatched,
                                    icon = Icons.Rounded.Check,
                                    contentDescription = "Mark ${movie.title} watched",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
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
