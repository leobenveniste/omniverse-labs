package com.omniverselabs.reel.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.omniverselabs.reel.data.TraktRepository
import com.omniverselabs.reel.data.tmdb.ArtworkOption
import com.omniverselabs.reel.data.tmdb.MovieCollectionInfo
import com.omniverselabs.reel.data.tmdb.StreamingAppLauncher
import com.omniverselabs.reel.data.tmdb.StreamingProviderInfo
import com.omniverselabs.reel.data.tmdb.TmdbApiClient
import com.omniverselabs.reel.data.trakt.MediaItem
import com.omniverselabs.reel.data.trakt.MediaType
import com.omniverselabs.reel.data.trakt.SeasonItem
import com.omniverselabs.reel.data.trakt.TraktCustomList
import com.omniverselabs.reel.data.trakt.TraktPerson
import com.omniverselabs.reel.ui.components.ArtworkPickerSheet
import com.omniverselabs.reel.ui.components.ListPickerBottomSheet
import com.omniverselabs.reel.ui.components.PersonFilmographySheet
import com.omniverselabs.reel.ui.components.ReelAnimatedToggleIcon
import com.omniverselabs.reel.ui.components.ReelPosterImage
import com.omniverselabs.reel.ui.components.ReelSectionChip
import com.omniverselabs.reel.ui.components.ReelShimmerRowList
import com.omniverselabs.reel.ui.components.ReelTextFilterTab
import com.omniverselabs.reel.ui.components.ReelTonalCard
import com.omniverselabs.reel.ui.theme.LocalReelMetricsFontFamily
import com.omniverselabs.reel.ui.theme.NimblePalette
import com.omniverselabs.reel.ui.theme.PosterPaletteExtractor
import com.omniverselabs.reel.ui.theme.ReelSpacing
import com.omniverselabs.reel.ui.theme.reelInteractive
import kotlinx.coroutines.launch

@Composable
fun MediaDetailScreen(
    initialMedia: MediaItem,
    repository: TraktRepository,
    tmdbClient: TmdbApiClient,
    isSignedIn: Boolean,
    isInWatchlist: Boolean,
    isFavorite: Boolean,
    spoilerFreeMode: Boolean,
    relatedMovies: List<MediaItem>,
    onToggleFavorite: (String) -> Unit,
    onStartCheckIn: (String, String, Int) -> Unit,
    onBack: () -> Unit,
    onOpenMedia: (MediaItem) -> Unit,
    onMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val tokenStore = remember(context) {
        (context.applicationContext as com.omniverselabs.reel.ReelApplication).tokenStore
    }
    var media by remember(initialMedia.key) { mutableStateOf(initialMedia) }
    var customPosterUrl by remember(initialMedia.key) { mutableStateOf(tokenStore.getCustomPoster(initialMedia.key)) }
    val activePosterUrl = customPosterUrl ?: media.images.posterUrl

    var dynamicAccent by remember(initialMedia.key) { mutableStateOf<Color?>(null) }
    val effectiveCtaColor by animateColorAsState(
        targetValue = dynamicAccent ?: MaterialTheme.colorScheme.primary,
        label = "detail_cta_accent"
    )

    var trailerKey by remember(initialMedia.key) { mutableStateOf<String?>(null) }
    var awardBadges by remember(initialMedia.key) { mutableStateOf<List<String>>(emptyList()) }
    var showArtworkSheet by remember { mutableStateOf(false) }
    var artworkOptions by remember(initialMedia.key) { mutableStateOf<List<ArtworkOption>>(emptyList()) }
    var loadingArtwork by remember { mutableStateOf(false) }

    var seasons by remember(initialMedia.key) { mutableStateOf<List<SeasonItem>>(emptyList()) }
    var selectedSeasonNumber by remember(initialMedia.key) { mutableIntStateOf(1) }
    var watchedLocal by remember(initialMedia.key) { mutableStateOf<Set<Pair<Int, Int>>>(emptySet()) }
    var revealedSpoilers by remember(initialMedia.key) { mutableStateOf<Set<Pair<Int, Int>>>(emptySet()) }
    var loadingSeasons by remember(initialMedia.key) { mutableStateOf(initialMedia.type == MediaType.SHOW) }

    var providers by remember(initialMedia.key) { mutableStateOf<List<StreamingProviderInfo>>(emptyList()) }
    var collection by remember(initialMedia.key) { mutableStateOf<MovieCollectionInfo?>(null) }
    var cast by remember(initialMedia.key) { mutableStateOf<List<TraktPerson>>(emptyList()) }

    var showListSheet by remember { mutableStateOf(false) }
    var customLists by remember { mutableStateOf<List<TraktCustomList>>(emptyList()) }
    var activePerson by remember { mutableStateOf<TraktPerson?>(null) }
    var personFilmography by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var loadingPerson by remember { mutableStateOf(false) }

    LaunchedEffect(activePosterUrl) {
        dynamicAccent = PosterPaletteExtractor.extractAccent(context, activePosterUrl)
    }

    LaunchedEffect(initialMedia.key) {
        val loaded = repository.getDetails(initialMedia.type, initialMedia.traktId).getOrNull() ?: initialMedia
        media = loaded
        loaded.tmdbId?.let { tmdbId ->
            providers = tmdbClient.getWatchProviders(loaded.type, tmdbId)
            trailerKey = tmdbClient.getTrailerKey(loaded.type, tmdbId)
            awardBadges = tmdbClient.getAwardBadges(loaded.type, tmdbId)
            if (loaded.type == MediaType.MOVIE) {
                collection = tmdbClient.getMovieCollection(tmdbId)
            }
        }
        cast = repository.getPeople(loaded.type, loaded.traktId).getOrDefault(emptyList())
        if (initialMedia.type == MediaType.SHOW) {
            loadingSeasons = true
            seasons = repository.getShowSeasons(initialMedia.traktId).getOrDefault(emptyList())
            if (seasons.isNotEmpty()) selectedSeasonNumber = seasons.last().number
            loadingSeasons = false
        }
    }

    val activeSeason = remember(seasons, selectedSeasonNumber) {
        seasons.firstOrNull { it.number == selectedSeasonNumber } ?: seasons.firstOrNull()
    }
    val nextEpisode = remember(activeSeason, watchedLocal) {
        activeSeason?.episodes?.firstOrNull { !it.watched && (it.season to it.number) !in watchedLocal }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = ReelSpacing.xl)
    ) {
        // Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp)
                    .background(Color(0xFF141C18))
            ) {
                val fanart = media.images.fanartUrl ?: media.images.posterUrl
                if (!fanart.isNullOrBlank()) {
                    AsyncImage(
                        model = fanart,
                        contentDescription = media.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0x40000000),
                                    Color(0xCC111614),
                                    Color(0xF5111614)
                                )
                            )
                        )
                )
                // Back button
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(ReelSpacing.md)
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(0xA6111614))
                        .reelInteractive(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                // Favorite star button
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(ReelSpacing.md)
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(0xA6111614))
                        .reelInteractive(onClick = { onToggleFavorite(media.key) }),
                    contentAlignment = Alignment.Center
                ) {
                    ReelAnimatedToggleIcon(
                        active = isFavorite,
                        icon = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        contentDescription = "Favorite ${media.title}",
                        tint = if (isFavorite) NimblePalette.Terracotta else Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Bottom inset poster + title
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = ReelSpacing.md, vertical = ReelSpacing.md),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(ReelSpacing.md)
                ) {
                    ReelPosterImage(
                        url = activePosterUrl,
                        title = media.title,
                        cornerRadiusDp = 12,
                        modifier = Modifier
                            .width(76.dp)
                            .reelInteractive(onClick = {
                                val tmdbId = media.tmdbId ?: return@reelInteractive
                                showArtworkSheet = true
                                loadingArtwork = true
                                scope.launch {
                                    artworkOptions = tmdbClient.getPosterGallery(media.type, tmdbId)
                                    loadingArtwork = false
                                }
                            })
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = media.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = buildString {
                                media.year?.let { append("$it") }
                                if (media.runtimeMinutes > 0) {
                                    if (isNotEmpty()) append(" · ")
                                    val h = media.runtimeMinutes / 60
                                    val m = media.runtimeMinutes % 60
                                    append(if (h > 0) "${h}h ${m}m" else "${m}m")
                                }
                                media.genres.firstOrNull()?.let {
                                    if (isNotEmpty()) append(" · ")
                                    append(it)
                                }
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = NimblePalette.SoftMint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Primary Mark Watched CTA + Bookmark Icon
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ReelSpacing.md, vertical = ReelSpacing.sm),
                horizontalArrangement = Arrangement.spacedBy(ReelSpacing.xs),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = {
                        if (!isSignedIn) {
                            onMessage("Sign in to Trakt to track progress")
                        } else if (media.type == MediaType.MOVIE) {
                            scope.launch {
                                repository.markMovieWatched(media.traktId)
                                onMessage("Marked \"${media.title}\" watched")
                            }
                        } else if (nextEpisode != null) {
                            watchedLocal = watchedLocal + (nextEpisode.season to nextEpisode.number)
                            scope.launch {
                                repository.markEpisodeWatchedDirect(media.traktId, nextEpisode.season, nextEpisode.number)
                                onMessage("Marked ${nextEpisode.codeLabel} watched")
                            }
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = effectiveCtaColor,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircleOutline,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(ReelSpacing.xs))
                    Text(
                        text = if (media.type == MediaType.MOVIE) {
                            "Mark as watched"
                        } else if (nextEpisode != null) {
                            "Mark S%02d · E%02d watched".format(nextEpisode.season, nextEpisode.number)
                        } else {
                            "All caught up"
                        },
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .reelInteractive(onClick = {
                            if (!isSignedIn) {
                                onMessage("Sign in to Trakt to manage lists")
                            } else {
                                showListSheet = true
                                scope.launch {
                                    customLists = repository.getUserLists().getOrDefault(emptyList())
                                }
                            }
                        }),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isInWatchlist) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = if (isInWatchlist) "Remove from watchlist" else "Add to watchlist",
                        tint = if (isInWatchlist) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Overview + Streaming providers + Cast + Check-in + Collection
        if (media.overview.isNotBlank()) {
            item {
                Text(
                    text = media.overview,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = ReelSpacing.md, vertical = ReelSpacing.xs)
                )
            }
        }

        if (providers.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = ReelSpacing.md, vertical = ReelSpacing.xxs),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(ReelSpacing.xs)
                ) {
                    Text(
                        text = "Stream:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(ReelSpacing.xs)) {
                        items(providers.take(5), key = { it.providerId }) { p ->
                            ReelSectionChip(
                                label = p.name,
                                selected = true,
                                onClick = { StreamingAppLauncher.openProvider(context, p.name, media.title) }
                            )
                        }
                    }
                }
            }
        }

        if (trailerKey != null || awardBadges.isNotEmpty()) {
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = ReelSpacing.md, vertical = ReelSpacing.xxs),
                    horizontalArrangement = Arrangement.spacedBy(ReelSpacing.xs)
                ) {
                    trailerKey?.let { key ->
                        item {
                            ReelSectionChip(
                                label = "▶ Watch Trailer",
                                selected = true,
                                onClick = {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/watch?v=$key"))
                                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        )
                                    }
                                }
                            )
                        }
                    }
                    items(awardBadges, key = { it }) { badge ->
                        ReelSectionChip(label = "★ $badge")
                    }
                }
            }
        }

        if (cast.isNotEmpty()) {
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = ReelSpacing.md, vertical = ReelSpacing.xs),
                    horizontalArrangement = Arrangement.spacedBy(ReelSpacing.xs)
                ) {
                    items(cast.take(10), key = { "${it.traktId}-${it.name}" }) { person ->
                        ReelSectionChip(
                            label = person.name,
                            onClick = {
                                activePerson = person
                                loadingPerson = true
                                scope.launch {
                                    personFilmography = repository.getPersonFilmography(person.traktId)
                                        .getOrDefault(emptyList())
                                    loadingPerson = false
                                }
                            }
                        )
                    }
                }
            }
        }

        if (isSignedIn) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = ReelSpacing.md, vertical = ReelSpacing.xxs),
                    horizontalArrangement = Arrangement.spacedBy(ReelSpacing.xs)
                ) {
                    ReelSectionChip(
                        label = "Start Check-In",
                        selected = true,
                        onClick = {
                            val mins = if (media.runtimeMinutes > 0) media.runtimeMinutes else 45
                            scope.launch {
                                if (media.type == MediaType.MOVIE) {
                                    repository.checkInMovie(media.traktId)
                                    onStartCheckIn(media.title, "Movie check-in", mins)
                                } else if (nextEpisode != null) {
                                    repository.checkInEpisode(media.traktId, nextEpisode.season, nextEpisode.number)
                                    onStartCheckIn(media.title, nextEpisode.codeLabel, mins)
                                }
                            }
                        }
                    )
                    if (media.type == MediaType.SHOW) {
                        ReelSectionChip(
                            label = "Hide from Up Next",
                            onClick = {
                                scope.launch {
                                    repository.hideShow(media.traktId)
                                    onMessage("Hidden ${media.title}")
                                    onBack()
                                }
                            }
                        )
                    }
                }
            }
        }

        collection?.let { col ->
            if (col.parts.size > 1) {
                item {
                    Text(
                        text = col.name,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = ReelSpacing.md, vertical = ReelSpacing.xs)
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = ReelSpacing.md),
                        horizontalArrangement = Arrangement.spacedBy(ReelSpacing.xs)
                    ) {
                        items(col.parts, key = { it.traktId }) { part ->
                            Column(modifier = Modifier.width(88.dp)) {
                                ReelPosterImage(
                                    url = part.images.posterUrl,
                                    title = part.title,
                                    cornerRadiusDp = 10,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text(
                                    text = part.year?.toString().orEmpty(),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontFamily = LocalReelMetricsFontFamily.current,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3-Column Metadata Tiles
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ReelSpacing.md, vertical = ReelSpacing.sm),
                horizontalArrangement = Arrangement.spacedBy(ReelSpacing.xs)
            ) {
                MetaTile(label = "Released", value = media.year?.toString() ?: "TBA", modifier = Modifier.weight(1f))
                MetaTile(
                    label = if (media.type == MediaType.MOVIE) "Runtime" else "Score",
                    value = if (media.type == MediaType.MOVIE) {
                        if (media.runtimeMinutes > 0) "${media.runtimeMinutes} min" else "—"
                    } else {
                        if (media.rating > 0.0) "★ %.1f".format(media.rating) else "—"
                    },
                    modifier = Modifier.weight(1f)
                )
                MetaTile(
                    label = "Genre",
                    value = media.genres.firstOrNull() ?: media.type.label,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Movie Detail: More like this
        if (media.type == MediaType.MOVIE && relatedMovies.isNotEmpty()) {
            item {
                Text(
                    text = "More like this",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = ReelSpacing.md, vertical = ReelSpacing.xs)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = ReelSpacing.md),
                    horizontalArrangement = Arrangement.spacedBy(ReelSpacing.xs)
                ) {
                    relatedMovies.filter { it.traktId != media.traktId }.take(3).forEach { rel ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(2f / 3f)
                                .clip(RoundedCornerShape(12.dp))
                                .reelInteractive(onClick = { onOpenMedia(rel) })
                        ) {
                            ReelPosterImage(
                                url = rel.images.posterUrl,
                                title = rel.title,
                                cornerRadiusDp = 12,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .background(
                                        Brush.verticalGradient(listOf(Color.Transparent, Color(0xD9111614)))
                                    )
                                    .padding(ReelSpacing.xs)
                            ) {
                                Text(
                                    text = rel.title,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Show Detail: Horizontal Season tabs + Episode list
        if (media.type == MediaType.SHOW) {
            if (loadingSeasons) {
                item {
                    ReelShimmerRowList(count = 4)
                }
            } else if (seasons.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = ReelSpacing.md, vertical = ReelSpacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(ReelSpacing.md),
                            modifier = Modifier.weight(1f)
                        ) {
                            items(seasons.reversed(), key = { it.number }) { season ->
                                ReelTextFilterTab(
                                    label = "Season ${season.number}",
                                    selected = selectedSeasonNumber == season.number,
                                    onClick = { selectedSeasonNumber = season.number }
                                )
                            }
                        }
                        activeSeason?.let { s ->
                            val count = s.episodes.count { it.watched || (it.season to it.number) in watchedLocal }
                            Text(
                                text = "$count/${s.episodes.size} watched",
                                style = MaterialTheme.typography.labelMedium,
                                fontFamily = LocalReelMetricsFontFamily.current,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                activeSeason?.episodes?.let { episodes ->
                    items(episodes.size, key = { episodes[it].traktId }) { idx ->
                        val ep = episodes[idx]
                        val isWatched = ep.watched || (ep.season to ep.number) in watchedLocal
                        val isNextImmediate = nextEpisode != null && ep.number == nextEpisode.number && ep.season == nextEpisode.season
                        val isSpoilerMasked = spoilerFreeMode && !isWatched && !isNextImmediate && (ep.season to ep.number) !in revealedSpoilers
                        ReelTonalCard(
                            shape = RoundedCornerShape(14.dp),
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            onClick = if (isSpoilerMasked) {
                                { revealedSpoilers = revealedSpoilers + (ep.season to ep.number) }
                            } else null,
                            onLongClick = if (isSignedIn && !isWatched) {
                                {
                                    val batch = (1..ep.number).map { ep.season to it }.toSet()
                                    watchedLocal = watchedLocal + batch
                                    scope.launch {
                                        repository.markEpisodesWatchedBatch(media.traktId, ep.season, ep.number)
                                        onMessage("Marked E01–E%02d watched".format(ep.number))
                                    }
                                }
                            } else null,
                            modifier = Modifier
                                .padding(horizontal = ReelSpacing.md, vertical = 3.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(ReelSpacing.sm)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = buildString {
                                            append("E%02d".format(ep.number))
                                            if (ep.runtimeMinutes > 0) append(" · ${ep.runtimeMinutes}m")
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        fontFamily = LocalReelMetricsFontFamily.current,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = if (isSpoilerMasked) "Episode ${ep.number} (tap to reveal)" else ep.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isSpoilerMasked) MaterialTheme.colorScheme.onSurfaceVariant
                                        else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isWatched) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.surfaceContainerHighest
                                        )
                                        .reelInteractive(onClick = {
                                            if (!isSignedIn) {
                                                onMessage("Sign in to Trakt to mark watched")
                                            } else {
                                                watchedLocal = watchedLocal + (ep.season to ep.number)
                                                scope.launch {
                                                    repository.markEpisodeWatchedDirect(media.traktId, ep.season, ep.number)
                                                    onMessage("Marked ${ep.codeLabel} watched")
                                                }
                                            }
                                        }),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Mark ${ep.codeLabel} watched",
                                        tint = if (isWatched) MaterialTheme.colorScheme.onPrimary
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showListSheet) {
        ListPickerBottomSheet(
            title = media.title,
            isInWatchlist = isInWatchlist,
            customLists = customLists,
            onToggleWatchlist = {
                scope.launch {
                    val added = repository.toggleWatchlist(media)
                    onMessage(if (added) "Added to Watchlist" else "Removed from Watchlist")
                }
            },
            onAddToList = { list ->
                showListSheet = false
                scope.launch {
                    repository.addToCustomList(list.traktId, media)
                    onMessage("Added to ${list.name}")
                }
            },
            onCreateList = { name ->
                scope.launch {
                    repository.createUserList(name).getOrNull()?.let { created ->
                        repository.addToCustomList(created.traktId, media)
                        customLists = listOf(created) + customLists
                        onMessage("Created \"${created.name}\" & added item")
                    }
                }
            },
            onDismiss = { showListSheet = false }
        )
    }

    activePerson?.let { person ->
        PersonFilmographySheet(
            person = person,
            filmography = personFilmography,
            isLoading = loadingPerson,
            onSelectMedia = { selected ->
                activePerson = null
                onOpenMedia(selected)
            },
            onDismiss = { activePerson = null }
        )
    }

    if (showArtworkSheet) {
        ArtworkPickerSheet(
            title = media.title,
            options = artworkOptions,
            isLoading = loadingArtwork,
            onSelectPoster = { url ->
                customPosterUrl = url
                tokenStore.setCustomPoster(media.key, url)
                showArtworkSheet = false
                onMessage("Custom poster saved")
            },
            onResetDefault = {
                customPosterUrl = null
                tokenStore.setCustomPoster(media.key, null)
                showArtworkSheet = false
                onMessage("Reset to default poster")
            },
            onDismiss = { showArtworkSheet = false }
        )
    }
}

@Composable
private fun MetaTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    ReelTonalCard(
        shape = RoundedCornerShape(14.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
