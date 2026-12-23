package com.omniverselabs.reel.data.trakt

import org.json.JSONArray
import org.json.JSONObject

enum class MediaType(val apiPath: String, val label: String) {
    MOVIE("movies", "Movie"),
    SHOW("shows", "Show");

    companion object {
        fun fromRaw(raw: String): MediaType =
            if (raw.equals("movie", ignoreCase = true) || raw.equals("movies", ignoreCase = true)) MOVIE else SHOW
    }
}

data class TraktImages(
    val posterUrl: String? = null,
    val fanartUrl: String? = null,
    val logoUrl: String? = null
)

data class MediaItem(
    val traktId: Int,
    val type: MediaType,
    val title: String,
    val year: Int? = null,
    val slug: String = "",
    val overview: String = "",
    val rating: Double = 0.0,
    val runtimeMinutes: Int = 0,
    val status: String = "",
    val network: String = "",
    val genres: List<String> = emptyList(),
    val tmdbId: Int? = null,
    val imdbId: String? = null,
    val images: TraktImages = TraktImages()
) {
    val key: String get() = "${type.name.lowercase()}:$traktId"
}

data class EpisodeItem(
    val traktId: Int,
    val season: Int,
    val number: Int,
    val title: String,
    val overview: String = "",
    val firstAired: String? = null,
    val runtimeMinutes: Int = 0,
    val watched: Boolean = false
) {
    val codeLabel: String get() = "S%02dE%02d".format(season, number)
}

data class SeasonItem(
    val number: Int,
    val title: String,
    val episodeCount: Int,
    val episodes: List<EpisodeItem> = emptyList()
)

data class UpNextItem(
    val show: MediaItem,
    val nextSeason: Int,
    val nextEpisode: Int,
    val episodeTitle: String,
    val episodeTraktId: Int?,
    val completedCount: Int,
    val totalAired: Int,
    val lastWatchedAt: String? = null,
    val firstAired: String? = null
) {
    val episodeCode: String get() = "S%02dE%02d".format(nextSeason, nextEpisode)
    val progressFraction: Float
        get() = if (totalAired <= 0) 0f else (completedCount.toFloat() / totalAired.toFloat()).coerceIn(0f, 1f)
    val isOnHiatus: Boolean
        get() = show.status.equals("returning series", ignoreCase = true) && firstAired.isNullOrBlank() && completedCount >= totalAired && totalAired > 0
    val finaleType: String?
        get() = when {
            totalAired > 0 && (completedCount + 1) == totalAired &&
                (show.status.equals("ended", ignoreCase = true) || show.status.equals("canceled", ignoreCase = true)) -> "SERIES FINALE"
            totalAired > 0 && (completedCount + 1) == totalAired -> "FINALE"
            else -> null
        }
}

data class WatchlistEntry(
    val media: MediaItem,
    val listedAt: String,
    val rank: Int = 0
)

data class HistoryEntry(
    val historyId: Long,
    val media: MediaItem,
    val season: Int? = null,
    val episode: Int? = null,
    val episodeTitle: String? = null,
    val watchedAt: String
)

data class CalendarShowEntry(
    val show: MediaItem,
    val season: Int,
    val episode: Int,
    val episodeTitle: String,
    val firstAired: String
) {
    val episodeCode: String get() = "S%02dE%02d".format(season, episode)
}

data class TraktUserProfile(
    val username: String,
    val name: String,
    val isVip: Boolean = false
)

data class TraktUserStats(
    val moviesWatched: Int = 0,
    val moviesMinutes: Int = 0,
    val showsWatched: Int = 0,
    val episodesWatched: Int = 0,
    val episodesMinutes: Int = 0,
    val ratingsCount: Int = 0
) {
    val totalHours: Int get() = (moviesMinutes + episodesMinutes) / 60
}

object TraktJsonParser {

    /**
     * Normalizes Trakt's native WebP image paths by prepending https:// when omitted.
     * Example: "walter-r2.trakt.tv/images/movies/.../thumb/abc.jpg.webp" -> "https://walter-r2.trakt.tv/..."
     */
    fun normalizeImageUrl(raw: String?): String? {
        val cleaned = raw?.trim()?.ifBlank { null } ?: return null
        return when {
            cleaned.startsWith("https://", ignoreCase = true) -> cleaned
            cleaned.startsWith("http://", ignoreCase = true) -> cleaned.replaceFirst("http://", "https://", ignoreCase = true)
            cleaned.startsWith("//") -> "https:$cleaned"
            else -> "https://$cleaned"
        }
    }

    private fun firstImage(imagesObj: JSONObject?, key: String): String? {
        if (imagesObj == null || !imagesObj.has(key) || imagesObj.isNull(key)) return null
        // Modern Trakt API v2 returns arrays of WebP paths, e.g. "poster": ["walter-r2.trakt.tv/..."]
        val arr = imagesObj.optJSONArray(key)
        if (arr != null && arr.length() > 0) {
            for (i in 0 until arr.length()) {
                val url = normalizeImageUrl(arr.optString(i))
                if (url != null) return url
            }
        }
        // Fallback for nested object shapes (e.g. {"thumb": "...", "medium": "..."})
        val nested = imagesObj.optJSONObject(key)
        if (nested != null) {
            for (variant in listOf("thumb", "medium", "full")) {
                val url = normalizeImageUrl(nested.optString(variant))
                if (url != null) return url
            }
        }
        return normalizeImageUrl(imagesObj.optString(key))
    }

    fun parseImages(obj: JSONObject?): TraktImages {
        val imagesObj = obj?.optJSONObject("images") ?: return TraktImages()
        val poster = firstImage(imagesObj, "poster")
        val fanart = firstImage(imagesObj, "fanart")
        val thumb = firstImage(imagesObj, "thumb")
        val logo = firstImage(imagesObj, "logo")
        return TraktImages(
            posterUrl = poster ?: thumb ?: fanart,
            fanartUrl = fanart ?: poster,
            logoUrl = logo
        )
    }

    fun parseMedia(obj: JSONObject, type: MediaType): MediaItem {
        val ids = obj.optJSONObject("ids")
        val genresArr = obj.optJSONArray("genres")
        val genres = buildList {
            if (genresArr != null) {
                for (i in 0 until genresArr.length()) {
                    val g = genresArr.optString(i)
                    if (g.isNotBlank()) add(g.replaceFirstChar { it.uppercase() })
                }
            }
        }
        return MediaItem(
            traktId = ids?.optInt("trakt", 0) ?: 0,
            type = type,
            title = obj.optString("title", "Untitled"),
            year = if (obj.has("year") && !obj.isNull("year")) obj.optInt("year") else null,
            slug = ids?.optString("slug", "").orEmpty(),
            overview = obj.optString("overview", ""),
            rating = if (obj.has("rating") && !obj.isNull("rating")) obj.optDouble("rating", 0.0) else 0.0,
            runtimeMinutes = obj.optInt("runtime", 0),
            status = obj.optString("status", ""),
            network = obj.optString("network", ""),
            genres = genres,
            tmdbId = if (ids != null && ids.has("tmdb") && !ids.isNull("tmdb")) ids.optInt("tmdb") else null,
            imdbId = ids?.optString("imdb")?.ifBlank { null },
            images = parseImages(obj)
        )
    }

    fun parseTrendingList(json: String, type: MediaType): List<MediaItem> {
        val arr = JSONArray(json)
        val key = if (type == MediaType.MOVIE) "movie" else "show"
        return buildList {
            for (i in 0 until arr.length()) {
                val itemObj = arr.optJSONObject(i) ?: continue
                val mediaObj = itemObj.optJSONObject(key) ?: continue
                add(parseMedia(mediaObj, type))
            }
        }
    }

    fun parsePopularList(json: String, type: MediaType): List<MediaItem> {
        val arr = JSONArray(json)
        return buildList {
            for (i in 0 until arr.length()) {
                val mediaObj = arr.optJSONObject(i) ?: continue
                add(parseMedia(mediaObj, type))
            }
        }
    }

    fun parseSearchResults(json: String): List<MediaItem> {
        val arr = JSONArray(json)
        return buildList {
            for (i in 0 until arr.length()) {
                val row = arr.optJSONObject(i) ?: continue
                val typeStr = row.optString("type")
                if (typeStr != "movie" && typeStr != "show") continue
                val type = MediaType.fromRaw(typeStr)
                val mediaObj = row.optJSONObject(typeStr) ?: continue
                add(parseMedia(mediaObj, type))
            }
        }
    }

    fun parseWatchlist(json: String): List<WatchlistEntry> {
        val arr = JSONArray(json)
        return buildList {
            for (i in 0 until arr.length()) {
                val row = arr.optJSONObject(i) ?: continue
                val typeStr = row.optString("type")
                val type = MediaType.fromRaw(typeStr)
                val mediaObj = row.optJSONObject(typeStr) ?: continue
                add(
                    WatchlistEntry(
                        media = parseMedia(mediaObj, type),
                        listedAt = row.optString("listed_at", ""),
                        rank = row.optInt("rank", i)
                    )
                )
            }
        }
    }

    fun parseHistory(json: String): List<HistoryEntry> {
        val arr = JSONArray(json)
        return buildList {
            for (i in 0 until arr.length()) {
                val row = arr.optJSONObject(i) ?: continue
                val id = row.optLong("id", 0L)
                val watchedAt = row.optString("watched_at", "")
                val typeStr = row.optString("type")
                when (typeStr) {
                    "movie" -> {
                        val movieObj = row.optJSONObject("movie") ?: continue
                        add(
                            HistoryEntry(
                                historyId = id,
                                media = parseMedia(movieObj, MediaType.MOVIE),
                                watchedAt = watchedAt
                            )
                        )
                    }
                    "episode" -> {
                        val showObj = row.optJSONObject("show") ?: continue
                        val epObj = row.optJSONObject("episode")
                        add(
                            HistoryEntry(
                                historyId = id,
                                media = parseMedia(showObj, MediaType.SHOW),
                                season = epObj?.optInt("season"),
                                episode = epObj?.optInt("number"),
                                episodeTitle = epObj?.optString("title"),
                                watchedAt = watchedAt
                            )
                        )
                    }
                }
            }
        }
    }

    fun parseCalendar(json: String): List<CalendarShowEntry> {
        val arr = JSONArray(json)
        return buildList {
            for (i in 0 until arr.length()) {
                val row = arr.optJSONObject(i) ?: continue
                val showObj = row.optJSONObject("show") ?: continue
                val epObj = row.optJSONObject("episode") ?: continue
                add(
                    CalendarShowEntry(
                        show = parseMedia(showObj, MediaType.SHOW),
                        season = epObj.optInt("season", 0),
                        episode = epObj.optInt("number", 0),
                        episodeTitle = epObj.optString("title", "TBA"),
                        firstAired = row.optString("first_aired", "")
                    )
                )
            }
        }
    }

    fun parseShowProgress(show: MediaItem, json: String): UpNextItem? {
        val obj = JSONObject(json)
        val nextEp = obj.optJSONObject("next_episode") ?: return null
        val ids = nextEp.optJSONObject("ids")
        return UpNextItem(
            show = show,
            nextSeason = nextEp.optInt("season", 1),
            nextEpisode = nextEp.optInt("number", 1),
            episodeTitle = nextEp.optString("title", "Episode ${nextEp.optInt("number", 1)}"),
            episodeTraktId = if (ids != null && ids.has("trakt")) ids.optInt("trakt") else null,
            completedCount = obj.optInt("completed", 0),
            totalAired = obj.optInt("aired", 0),
            lastWatchedAt = obj.optString("last_watched_at").ifBlank { null },
            firstAired = nextEp.optString("first_aired").ifBlank { null }
        )
    }

    fun parseSeasons(json: String, watchedSet: Set<Pair<Int, Int>> = emptySet()): List<SeasonItem> {
        val arr = JSONArray(json)
        return buildList {
            for (i in 0 until arr.length()) {
                val sObj = arr.optJSONObject(i) ?: continue
                val sNum = sObj.optInt("number", 0)
                if (sNum == 0) continue // Hide specials by default
                val epsArr = sObj.optJSONArray("episodes")
                val episodes = buildList {
                    if (epsArr != null) {
                        for (j in 0 until epsArr.length()) {
                            val epObj = epsArr.optJSONObject(j) ?: continue
                            val epNum = epObj.optInt("number", j + 1)
                            val ids = epObj.optJSONObject("ids")
                            add(
                                EpisodeItem(
                                    traktId = ids?.optInt("trakt", 0) ?: 0,
                                    season = sNum,
                                    number = epNum,
                                    title = epObj.optString("title", "Episode $epNum"),
                                    overview = epObj.optString("overview", ""),
                                    firstAired = epObj.optString("first_aired").ifBlank { null },
                                    runtimeMinutes = epObj.optInt("runtime", 0),
                                    watched = (sNum to epNum) in watchedSet
                                )
                            )
                        }
                    }
                }
                add(
                    SeasonItem(
                        number = sNum,
                        title = sObj.optString("title", "Season $sNum").ifBlank { "Season $sNum" },
                        episodeCount = sObj.optInt("episode_count", episodes.size),
                        episodes = episodes
                    )
                )
            }
        }
    }

    fun parseProfile(json: String): TraktUserProfile {
        val obj = JSONObject(json)
        return TraktUserProfile(
            username = obj.optString("username", ""),
            name = obj.optString("name", "").ifBlank { obj.optString("username", "Trakt User") },
            isVip = obj.optBoolean("vip", false)
        )
    }

    fun parseStats(json: String): TraktUserStats {
        val obj = JSONObject(json)
        val movies = obj.optJSONObject("movies")
        val shows = obj.optJSONObject("shows")
        val episodes = obj.optJSONObject("episodes")
        val ratings = obj.optJSONObject("ratings")
        return TraktUserStats(
            moviesWatched = movies?.optInt("watched", 0) ?: 0,
            moviesMinutes = movies?.optInt("minutes", 0) ?: 0,
            showsWatched = shows?.optInt("watched", 0) ?: 0,
            episodesWatched = episodes?.optInt("watched", 0) ?: 0,
            episodesMinutes = episodes?.optInt("minutes", 0) ?: 0,
            ratingsCount = ratings?.optInt("total", 0) ?: 0
        )
    }
}
