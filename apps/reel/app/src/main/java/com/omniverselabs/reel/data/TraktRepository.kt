package com.omniverselabs.reel.data

import com.omniverselabs.reel.data.local.ReelDatabaseHelper
import com.omniverselabs.reel.data.trakt.CalendarShowEntry
import com.omniverselabs.reel.data.trakt.HistoryEntry
import com.omniverselabs.reel.data.trakt.MediaItem
import com.omniverselabs.reel.data.trakt.MediaType
import com.omniverselabs.reel.data.trakt.SeasonItem
import com.omniverselabs.reel.data.trakt.TraktApiClient
import com.omniverselabs.reel.data.trakt.TraktAuthManager
import com.omniverselabs.reel.data.trakt.TraktUserProfile
import com.omniverselabs.reel.data.trakt.TraktUserStats
import com.omniverselabs.reel.data.trakt.UpNextItem
import com.omniverselabs.reel.data.trakt.WatchlistEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject

class TraktRepository(
    val authManager: TraktAuthManager,
    private val api: TraktApiClient,
    private val db: ReelDatabaseHelper
) {
    private val _upNext = MutableStateFlow(db.loadUpNext())
    val upNext: StateFlow<List<UpNextItem>> = _upNext.asStateFlow()

    private val _watchlist = MutableStateFlow(db.loadWatchlist())
    val watchlist: StateFlow<List<WatchlistEntry>> = _watchlist.asStateFlow()

    private val _history = MutableStateFlow(db.loadHistory())
    val history: StateFlow<List<HistoryEntry>> = _history.asStateFlow()

    private val _calendar = MutableStateFlow(db.loadCalendar())
    val calendar: StateFlow<List<CalendarShowEntry>> = _calendar.asStateFlow()

    private val _profile = MutableStateFlow(db.loadProfile())
    val profile: StateFlow<TraktUserProfile?> = _profile.asStateFlow()

    private val _stats = MutableStateFlow(db.loadStats())
    val stats: StateFlow<TraktUserStats?> = _stats.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _syncProgressLabel = MutableStateFlow<String?>(null)
    val syncProgressLabel: StateFlow<String?> = _syncProgressLabel.asStateFlow()

    private val _lastError = MutableStateFlow<String?>(null)
    val lastError: StateFlow<String?> = _lastError.asStateFlow()

    private val _lastSyncAt = MutableStateFlow(authManager.tokenStore.lastSyncAtMillis)
    val lastSyncAt: StateFlow<Long> = _lastSyncAt.asStateFlow()

    val isSignedIn: StateFlow<Boolean> get() = authManager.isSignedIn

    fun clearError() {
        _lastError.value = null
    }

    suspend fun syncAll(): Result<Unit> = withContext(Dispatchers.IO) {
        if (!authManager.isSignedIn.value) return@withContext Result.success(Unit)
        _isSyncing.value = true
        _syncProgressLabel.value = "Connecting to Trakt..."
        _lastError.value = null
        try {
            flushPendingMutations()

            coroutineScope {
                val profileJob = async { runCatching { api.getUserProfile() } }
                val watchlistJob = async { runCatching { api.getWatchlist() } }
                val historyJob = async { runCatching { api.getHistory(30) } }
                val calendarJob = async { runCatching { api.getMyCalendar(30) } }
                val watchedShowsJob = async { runCatching { api.getWatchedShows() } }

                profileJob.await().getOrNull()?.let { p ->
                    _profile.value = p
                    db.saveProfile(p)
                    runCatching { api.getUserStats(p.username) }.getOrNull()?.let { s ->
                        _stats.value = s
                        db.saveStats(s)
                    }
                }

                watchlistJob.await().getOrNull()?.let { list ->
                    _watchlist.value = list
                    db.saveWatchlist(list)
                }

                historyJob.await().getOrNull()?.let { list ->
                    _history.value = list
                    db.saveHistory(list)
                }

                calendarJob.await().getOrNull()?.let { list ->
                    _calendar.value = list
                    db.saveCalendar(list)
                }

                watchedShowsJob.await().getOrNull()?.let { shows ->
                    // Fetch progress & missing poster artwork for ALL watched shows in safe batches
                    // so we never truncate a user's library at 15 shows or leave blank posters.
                    val posterById = mutableMapOf<Int, com.omniverselabs.reel.data.trakt.TraktImages>()
                    _watchlist.value.forEach { if (it.media.images.posterUrl != null) posterById[it.media.traktId] = it.media.images }
                    _history.value.forEach { if (it.media.images.posterUrl != null) posterById[it.media.traktId] = it.media.images }
                    _calendar.value.forEach { if (it.show.images.posterUrl != null) posterById[it.show.traktId] = it.show.images }
                    _upNext.value.forEach { if (it.show.images.posterUrl != null) posterById[it.show.traktId] = it.show.images }

                    val allProgress = mutableListOf<UpNextItem>()
                    var processed = 0
                    shows.chunked(8).forEach { batch ->
                        _syncProgressLabel.value = "Syncing $processed/${shows.size} shows..."
                        val results = batch.map { show ->
                            async {
                                val enrichedShow = if (show.images.posterUrl.isNullOrBlank()) {
                                    val cachedImages = posterById[show.traktId]
                                    if (cachedImages?.posterUrl != null) {
                                        show.copy(images = cachedImages)
                                    } else {
                                        runCatching { api.getMediaDetails(MediaType.SHOW, show.traktId) }
                                            .getOrNull() ?: show
                                    }
                                } else show
                                runCatching { api.getShowProgress(enrichedShow) }.getOrNull()
                            }
                        }.awaitAll().filterNotNull()
                        processed += batch.size
                        allProgress.addAll(results)
                        // Emit incrementally so shows appear live while syncing!
                        _upNext.value = allProgress.sortedByDescending { it.lastWatchedAt.orEmpty() }
                    }
                    val finalList = allProgress.sortedByDescending { it.lastWatchedAt.orEmpty() }
                    _upNext.value = finalList
                    db.saveUpNext(finalList)
                }
            }

            val now = System.currentTimeMillis()
            authManager.tokenStore.lastSyncAtMillis = now
            _lastSyncAt.value = now
            Result.success(Unit)
        } catch (e: Exception) {
            _lastError.value = e.message ?: "Sync failed"
            Result.failure(e)
        } finally {
            _isSyncing.value = false
            _syncProgressLabel.value = null
        }
    }

    private suspend fun flushPendingMutations() {
        val pending = db.getPendingMutations()
        for (m in pending) {
            val ok = runCatching {
                val p = JSONObject(m.payloadJson)
                when (m.kind) {
                    "MARK_EP_WATCHED" -> api.markEpisodeWatched(p.getInt("showId"), p.getInt("season"), p.getInt("episode"))
                    "UNMARK_EP_WATCHED" -> api.unmarkEpisodeWatched(p.getInt("showId"), p.getInt("season"), p.getInt("episode"))
                    "MARK_MOVIE_WATCHED" -> api.markMovieWatched(p.getInt("movieId"))
                    "ADD_WATCHLIST" -> api.addToWatchlist(MediaType.valueOf(p.getString("type")), p.getInt("id"))
                    "REMOVE_WATCHLIST" -> api.removeFromWatchlist(MediaType.valueOf(p.getString("type")), p.getInt("id"))
                    "RATE" -> api.rateMedia(MediaType.valueOf(p.getString("type")), p.getInt("id"), p.getInt("rating"))
                }
            }.isSuccess
            if (ok) db.deleteMutation(m.id)
        }
    }

    suspend fun loadDiscover(category: String, type: MediaType): List<MediaItem> = withContext(Dispatchers.IO) {
        val cacheKey = "${category}_${type.name.lowercase()}"
        val remote = runCatching {
            when (category) {
                "Popular" -> api.getPopular(type)
                "Anticipated" -> api.getAnticipated(type)
                else -> api.getTrending(type)
            }
        }.getOrNull()

        if (remote != null) {
            db.saveDiscover(cacheKey, remote)
            remote
        } else {
            db.loadDiscover(cacheKey)
        }
    }

    suspend fun search(query: String): Result<List<MediaItem>> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext Result.success(emptyList())
        runCatching { api.search(query) }
    }

    suspend fun getDetails(type: MediaType, traktId: Int): Result<MediaItem> = withContext(Dispatchers.IO) {
        runCatching { api.getMediaDetails(type, traktId) }
    }

    suspend fun getShowSeasons(showTraktId: Int): Result<List<SeasonItem>> = withContext(Dispatchers.IO) {
        runCatching { api.getShowSeasons(showTraktId) }
    }

    fun isInWatchlist(mediaKey: String): Boolean =
        _watchlist.value.any { it.media.key == mediaKey }

    suspend fun toggleWatchlist(media: MediaItem): Boolean = withContext(Dispatchers.IO) {
        val currentlyIn = isInWatchlist(media.key)
        val updated = if (currentlyIn) {
            _watchlist.value.filterNot { it.media.key == media.key }
        } else {
            listOf(WatchlistEntry(media, java.time.Instant.now().toString())) + _watchlist.value
        }
        _watchlist.value = updated
        db.saveWatchlist(updated)

        val payload = JSONObject().put("type", media.type.name).put("id", media.traktId)
        val kind = if (currentlyIn) "REMOVE_WATCHLIST" else "ADD_WATCHLIST"
        val sent = runCatching {
            if (currentlyIn) api.removeFromWatchlist(media.type, media.traktId)
            else api.addToWatchlist(media.type, media.traktId)
        }.isSuccess
        if (!sent) db.enqueueMutation(kind, payload)
        !currentlyIn
    }

    suspend fun markEpisodeWatchedOptimistic(item: UpNextItem): UpNextItem = withContext(Dispatchers.IO) {
        val nextList = _upNext.value.mapNotNull { current ->
            if (current.show.traktId != item.show.traktId) current
            else {
                val newCompleted = current.completedCount + 1
                if (newCompleted >= current.totalAired && current.totalAired > 0) null
                else current.copy(
                    nextEpisode = current.nextEpisode + 1,
                    episodeTitle = "Episode ${current.nextEpisode + 1}",
                    completedCount = newCompleted
                )
            }
        }
        _upNext.value = nextList
        db.saveUpNext(nextList)

        val sent = runCatching {
            api.markEpisodeWatched(item.show.traktId, item.nextSeason, item.nextEpisode)
        }.isSuccess
        if (!sent) {
            db.enqueueMutation(
                "MARK_EP_WATCHED",
                JSONObject()
                    .put("showId", item.show.traktId)
                    .put("season", item.nextSeason)
                    .put("episode", item.nextEpisode)
            )
        }
        item
    }

    suspend fun undoMarkEpisodeWatched(previousItem: UpNextItem) = withContext(Dispatchers.IO) {
        val restored = listOf(previousItem) + _upNext.value.filterNot { it.show.traktId == previousItem.show.traktId }
        _upNext.value = restored
        db.saveUpNext(restored)

        val sent = runCatching {
            api.unmarkEpisodeWatched(previousItem.show.traktId, previousItem.nextSeason, previousItem.nextEpisode)
        }.isSuccess
        if (!sent) {
            db.enqueueMutation(
                "UNMARK_EP_WATCHED",
                JSONObject()
                    .put("showId", previousItem.show.traktId)
                    .put("season", previousItem.nextSeason)
                    .put("episode", previousItem.nextEpisode)
            )
        }
    }

    suspend fun markEpisodeWatchedDirect(showTraktId: Int, season: Int, episode: Int): Result<Unit> =
        withContext(Dispatchers.IO) {
            val res = runCatching { api.markEpisodeWatched(showTraktId, season, episode) }
            if (res.isFailure) {
                db.enqueueMutation(
                    "MARK_EP_WATCHED",
                    JSONObject().put("showId", showTraktId).put("season", season).put("episode", episode)
                )
            }
            res
        }

    suspend fun markEpisodesWatchedBatch(showTraktId: Int, season: Int, upToEpisode: Int): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching { api.markEpisodesWatchedBatch(showTraktId, season, upToEpisode) }
        }

    suspend fun markMovieWatched(movieId: Int): Result<Unit> = withContext(Dispatchers.IO) {
        val res = runCatching { api.markMovieWatched(movieId) }
        if (res.isFailure) {
            db.enqueueMutation("MARK_MOVIE_WATCHED", JSONObject().put("movieId", movieId))
        }
        res
    }

    suspend fun rateMedia(media: MediaItem, rating: Int): Result<Unit> = withContext(Dispatchers.IO) {
        val res = runCatching { api.rateMedia(media.type, media.traktId, rating) }
        if (res.isFailure) {
            db.enqueueMutation(
                "RATE",
                JSONObject().put("type", media.type.name).put("id", media.traktId).put("rating", rating)
            )
        }
        res
    }

    // Phase 2 & 3 helpers
    suspend fun getUserLists() = withContext(Dispatchers.IO) { runCatching { api.getUserLists() } }
    suspend fun createUserList(name: String) = withContext(Dispatchers.IO) { runCatching { api.createUserList(name) } }
    suspend fun addToCustomList(listId: Int, media: MediaItem) = withContext(Dispatchers.IO) {
        runCatching { api.addToCustomList(listId, media.type, media.traktId) }
    }
    suspend fun hideShow(showTraktId: Int) = withContext(Dispatchers.IO) {
        _upNext.value = _upNext.value.filterNot { it.show.traktId == showTraktId }
        db.saveUpNext(_upNext.value)
        runCatching { api.hideShowFromProgress(showTraktId) }
    }
    suspend fun checkInMovie(movieTraktId: Int) = withContext(Dispatchers.IO) {
        runCatching { api.checkInMovie(movieTraktId) }
    }
    suspend fun checkInEpisode(showTraktId: Int, season: Int, episode: Int) = withContext(Dispatchers.IO) {
        runCatching { api.checkInEpisode(showTraktId, season, episode) }
    }
    suspend fun cancelCheckIn() = api.cancelCheckIn()
    suspend fun getPeople(type: MediaType, traktId: Int) = withContext(Dispatchers.IO) {
        runCatching { api.getPeople(type, traktId) }
    }
    suspend fun getPersonFilmography(personTraktId: Int) = withContext(Dispatchers.IO) {
        runCatching { api.getPersonFilmography(personTraktId) }
    }

    suspend fun signOut() = withContext(Dispatchers.IO) {
        authManager.signOut()
        db.clearUserSnapshots()
        _upNext.value = emptyList()
        _watchlist.value = emptyList()
        _history.value = emptyList()
        _calendar.value = emptyList()
        _profile.value = null
        _stats.value = null
        _lastSyncAt.value = 0L
        authManager.tokenStore.lastSyncAtMillis = 0L
    }
}
