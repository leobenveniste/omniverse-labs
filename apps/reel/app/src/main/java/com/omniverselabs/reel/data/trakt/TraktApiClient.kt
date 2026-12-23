package com.omniverselabs.reel.data.trakt

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.time.LocalDate
import java.util.concurrent.TimeUnit

/**
 * Lightweight Trakt.tv API v2 client using OkHttp + org.json.
 * Every request includes Content-Type, trakt-api-version: 2, and trakt-api-key.
 * Requests with ?extended=full return native WebP image paths.
 */
class TraktApiClient(
    private val authManager: TraktAuthManager
) {
    companion object {
        const val API_HOST = "https://api.trakt.tv"
        private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
    }

    val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .build()

    private suspend fun executeGet(path: String, requiresAuth: Boolean = false): String =
        withContext(Dispatchers.IO) {
            val clientId = authManager.activeClientId()
            require(clientId.isNotBlank()) { "Trakt Client ID is not configured." }

            val builder = Request.Builder()
                .url("$API_HOST/$path")
                .header("Content-Type", "application/json")
                .header("trakt-api-version", "2")
                .header("trakt-api-key", clientId)

            if (requiresAuth) {
                val token = authManager.refreshTokenIfNeeded()
                    ?: error("Not signed in to Trakt.")
                builder.header("Authorization", "Bearer $token")
            }

            httpClient.newCall(builder.build()).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) error("Trakt API $path failed (${resp.code})")
                body
            }
        }

    private suspend fun executePost(path: String, payload: JSONObject): String =
        withContext(Dispatchers.IO) {
            val clientId = authManager.activeClientId()
            require(clientId.isNotBlank()) { "Trakt Client ID is not configured." }
            val token = authManager.refreshTokenIfNeeded()
                ?: error("Not signed in to Trakt.")

            val req = Request.Builder()
                .url("$API_HOST/$path")
                .post(payload.toString().toRequestBody(JSON_MEDIA))
                .header("Content-Type", "application/json")
                .header("trakt-api-version", "2")
                .header("trakt-api-key", clientId)
                .header("Authorization", "Bearer $token")
                .build()

            httpClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) error("Trakt POST $path failed (${resp.code})")
                body
            }
        }

    suspend fun getTrending(type: MediaType, limit: Int = 24): List<MediaItem> =
        TraktJsonParser.parseTrendingList(
            executeGet("${type.apiPath}/trending?extended=full&limit=$limit"),
            type
        )

    suspend fun getPopular(type: MediaType, limit: Int = 24): List<MediaItem> =
        TraktJsonParser.parsePopularList(
            executeGet("${type.apiPath}/popular?extended=full&limit=$limit"),
            type
        )

    suspend fun getAnticipated(type: MediaType, limit: Int = 24): List<MediaItem> =
        TraktJsonParser.parseTrendingList(
            executeGet("${type.apiPath}/anticipated?extended=full&limit=$limit"),
            type
        )

    suspend fun search(query: String, limit: Int = 24): List<MediaItem> {
        val encoded = URLEncoder.encode(query.trim(), "UTF-8")
        return TraktJsonParser.parseSearchResults(
            executeGet("search/movie,show?query=$encoded&extended=full&limit=$limit")
        )
    }

    suspend fun getMediaDetails(type: MediaType, traktId: Int): MediaItem =
        TraktJsonParser.parseMedia(
            JSONObject(executeGet("${type.apiPath}/$traktId?extended=full")),
            type
        )

    suspend fun getShowSeasons(showTraktId: Int, watchedSet: Set<Pair<Int, Int>> = emptySet()): List<SeasonItem> =
        TraktJsonParser.parseSeasons(
            executeGet("shows/$showTraktId/seasons?extended=full,episodes"),
            watchedSet
        )

    suspend fun getUserProfile(): TraktUserProfile =
        TraktJsonParser.parseProfile(executeGet("users/me", requiresAuth = true))

    suspend fun getUserStats(username: String = "me"): TraktUserStats =
        TraktJsonParser.parseStats(executeGet("users/$username/stats", requiresAuth = true))

    suspend fun getWatchlist(): List<WatchlistEntry> =
        TraktJsonParser.parseWatchlist(executeGet("sync/watchlist?extended=full", requiresAuth = true))

    suspend fun getHistory(limit: Int = 30): List<HistoryEntry> =
        TraktJsonParser.parseHistory(executeGet("sync/history?extended=full&limit=$limit", requiresAuth = true))

    suspend fun getMyCalendar(days: Int = 7): List<CalendarShowEntry> {
        val today = LocalDate.now().toString()
        return TraktJsonParser.parseCalendar(
            executeGet("calendars/my/shows/$today/$days?extended=full", requiresAuth = true)
        )
    }

    suspend fun getWatchedShows(): List<MediaItem> {
        val arr = JSONArray(executeGet("sync/watched/shows?extended=full", requiresAuth = true))
        return buildList {
            for (i in 0 until arr.length()) {
                val showObj = arr.optJSONObject(i)?.optJSONObject("show") ?: continue
                add(TraktJsonParser.parseMedia(showObj, MediaType.SHOW))
            }
        }
    }

    suspend fun getShowProgress(show: MediaItem): UpNextItem? =
        TraktJsonParser.parseShowProgress(
            show,
            executeGet("shows/${show.traktId}/progress/watched?hidden=false&specials=false&count_specials=false", requiresAuth = true)
        )

    suspend fun markEpisodeWatched(showTraktId: Int, season: Int, episode: Int) {
        val payload = JSONObject().put(
            "shows", JSONArray().put(
                JSONObject()
                    .put("ids", JSONObject().put("trakt", showTraktId))
                    .put(
                        "seasons", JSONArray().put(
                            JSONObject()
                                .put("number", season)
                                .put("episodes", JSONArray().put(JSONObject().put("number", episode)))
                        )
                    )
            )
        )
        executePost("sync/history", payload)
    }

    suspend fun markEpisodesWatchedBatch(showTraktId: Int, season: Int, upToEpisode: Int) {
        val episodesArr = JSONArray().apply {
            for (num in 1..upToEpisode.coerceAtLeast(1)) {
                put(JSONObject().put("number", num))
            }
        }
        val payload = JSONObject().put(
            "shows", JSONArray().put(
                JSONObject()
                    .put("ids", JSONObject().put("trakt", showTraktId))
                    .put(
                        "seasons", JSONArray().put(
                            JSONObject()
                                .put("number", season)
                                .put("episodes", episodesArr)
                        )
                    )
            )
        )
        executePost("sync/history", payload)
    }

    suspend fun unmarkEpisodeWatched(showTraktId: Int, season: Int, episode: Int) {
        val payload = JSONObject().put(
            "shows", JSONArray().put(
                JSONObject()
                    .put("ids", JSONObject().put("trakt", showTraktId))
                    .put(
                        "seasons", JSONArray().put(
                            JSONObject()
                                .put("number", season)
                                .put("episodes", JSONArray().put(JSONObject().put("number", episode)))
                        )
                    )
            )
        )
        executePost("sync/history/remove", payload)
    }

    suspend fun markMovieWatched(movieTraktId: Int) {
        val payload = JSONObject().put(
            "movies", JSONArray().put(
                JSONObject().put("ids", JSONObject().put("trakt", movieTraktId))
            )
        )
        executePost("sync/history", payload)
    }

    suspend fun addToWatchlist(type: MediaType, traktId: Int) {
        val payload = JSONObject().put(
            type.apiPath, JSONArray().put(
                JSONObject().put("ids", JSONObject().put("trakt", traktId))
            )
        )
        executePost("sync/watchlist", payload)
    }

    suspend fun removeFromWatchlist(type: MediaType, traktId: Int) {
        val payload = JSONObject().put(
            type.apiPath, JSONArray().put(
                JSONObject().put("ids", JSONObject().put("trakt", traktId))
            )
        )
        executePost("sync/watchlist/remove", payload)
    }

    suspend fun rateMedia(type: MediaType, traktId: Int, rating: Int) {
        val payload = JSONObject().put(
            type.apiPath, JSONArray().put(
                JSONObject()
                    .put("rating", rating.coerceIn(1, 10))
                    .put("ids", JSONObject().put("trakt", traktId))
            )
        )
        executePost("sync/ratings", payload)
    }

    // --- Phase 2: Personal Lists (#7), Hidden Shows (#12), Live Check-In (#20) ---

    suspend fun getUserLists(): List<TraktCustomList> {
        val arr = JSONArray(executeGet("users/me/lists", requiresAuth = true))
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val ids = o.optJSONObject("ids")
                add(
                    TraktCustomList(
                        traktId = ids?.optInt("trakt", 0) ?: 0,
                        slug = ids?.optString("slug").orEmpty(),
                        name = o.optString("name", "Untitled list"),
                        itemCount = o.optInt("item_count", 0)
                    )
                )
            }
        }
    }

    suspend fun createUserList(name: String, description: String = ""): TraktCustomList {
        val payload = JSONObject()
            .put("name", name.trim())
            .put("description", description.trim())
            .put("privacy", "private")
        val o = JSONObject(executePost("users/me/lists", payload))
        val ids = o.optJSONObject("ids")
        return TraktCustomList(
            traktId = ids?.optInt("trakt", 0) ?: 0,
            slug = ids?.optString("slug").orEmpty(),
            name = o.optString("name", name),
            itemCount = 0
        )
    }

    suspend fun addToCustomList(listId: Int, type: MediaType, traktId: Int) {
        val payload = JSONObject().put(
            type.apiPath, JSONArray().put(JSONObject().put("ids", JSONObject().put("trakt", traktId)))
        )
        executePost("users/me/lists/$listId/items", payload)
    }

    suspend fun hideShowFromProgress(showTraktId: Int) {
        val payload = JSONObject().put(
            "shows", JSONArray().put(JSONObject().put("ids", JSONObject().put("trakt", showTraktId)))
        )
        executePost("users/hidden/progress_watched", payload)
    }

    suspend fun unhideShowFromProgress(showTraktId: Int) {
        val payload = JSONObject().put(
            "shows", JSONArray().put(JSONObject().put("ids", JSONObject().put("trakt", showTraktId)))
        )
        executePost("users/hidden/progress_watched/remove", payload)
    }

    suspend fun checkInMovie(movieTraktId: Int) {
        val payload = JSONObject().put(
            "movie", JSONObject().put("ids", JSONObject().put("trakt", movieTraktId))
        )
        executePost("checkin", payload)
    }

    suspend fun checkInEpisode(showTraktId: Int, season: Int, episode: Int) {
        val payload = JSONObject()
            .put("show", JSONObject().put("ids", JSONObject().put("trakt", showTraktId)))
            .put("episode", JSONObject().put("season", season).put("number", episode))
        executePost("checkin", payload)
    }

    suspend fun cancelCheckIn() = withContext(Dispatchers.IO) {
        val clientId = authManager.activeClientId()
        val token = authManager.refreshTokenIfNeeded() ?: return@withContext
        val req = Request.Builder()
            .url("$API_HOST/checkin")
            .delete()
            .header("Content-Type", "application/json")
            .header("trakt-api-version", "2")
            .header("trakt-api-key", clientId)
            .header("Authorization", "Bearer $token")
            .build()
        runCatching { httpClient.newCall(req).execute().close() }
    }

    // --- Phase 3: Cast & Director Filmography (#16) ---

    suspend fun getPeople(type: MediaType, traktId: Int): List<TraktPerson> {
        val o = JSONObject(executeGet("${type.apiPath}/$traktId/people"))
        val out = mutableListOf<TraktPerson>()
        val cast = o.optJSONArray("cast")
        if (cast != null) {
            for (i in 0 until minOf(cast.length(), 12)) {
                val row = cast.optJSONObject(i) ?: continue
                val p = row.optJSONObject("person") ?: continue
                val ids = p.optJSONObject("ids")
                val chars = row.optJSONArray("characters")
                val role = if (chars != null && chars.length() > 0) chars.optString(0) else "Cast"
                out.add(TraktPerson(ids?.optInt("trakt", 0) ?: 0, p.optString("name", ""), role))
            }
        }
        return out
    }

    suspend fun getPersonFilmography(personTraktId: Int): List<MediaItem> {
        val out = mutableListOf<MediaItem>()
        runCatching {
            val m = JSONObject(executeGet("people/$personTraktId/movies?extended=full"))
            val cast = m.optJSONArray("cast")
            if (cast != null) {
                for (i in 0 until minOf(cast.length(), 15)) {
                    val movieObj = cast.optJSONObject(i)?.optJSONObject("movie") ?: continue
                    out.add(TraktJsonParser.parseMedia(movieObj, MediaType.MOVIE))
                }
            }
        }
        runCatching {
            val s = JSONObject(executeGet("people/$personTraktId/shows?extended=full"))
            val cast = s.optJSONArray("cast")
            if (cast != null) {
                for (i in 0 until minOf(cast.length(), 15)) {
                    val showObj = cast.optJSONObject(i)?.optJSONObject("show") ?: continue
                    out.add(TraktJsonParser.parseMedia(showObj, MediaType.SHOW))
                }
            }
        }
        return out.distinctBy { it.key }.sortedByDescending { it.year ?: 0 }
    }
}

data class TraktCustomList(
    val traktId: Int,
    val slug: String,
    val name: String,
    val itemCount: Int
)

data class TraktPerson(
    val traktId: Int,
    val name: String,
    val role: String
)
