package com.omniverselabs.reel.data.tmdb

import com.omniverselabs.reel.BuildConfig
import com.omniverselabs.reel.data.trakt.MediaItem
import com.omniverselabs.reel.data.trakt.MediaType
import com.omniverselabs.reel.data.trakt.TraktImages
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.TimeUnit

data class StreamingProviderInfo(
    val providerId: Int,
    val name: String,
    val logoUrl: String?
)

data class MovieCollectionInfo(
    val collectionId: Int,
    val name: String,
    val parts: List<MediaItem>
)

data class ArtworkOption(
    val url: String,
    val isBackdrop: Boolean = false
)

/**
 * Lightweight TMDB v3 client used strictly for features Trakt doesn't expose:
 * - Streaming service availability badges (Watch Providers by device country)
 * - Franchise & Universe movie collections
 */
class TmdbApiClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()
) {
    companion object {
        private const val BASE = "https://api.themoviedb.org/3"
        private const val IMG_BASE = "https://image.tmdb.org/t/p"
    }

    private fun isConfigured(): Boolean =
        BuildConfig.TMDB_READ_TOKEN.isNotBlank() || BuildConfig.TMDB_API_KEY.isNotBlank()

    private suspend fun getJson(path: String): JSONObject? = withContext(Dispatchers.IO) {
        if (!isConfigured()) return@withContext null
        val url = if (BuildConfig.TMDB_READ_TOKEN.isNotBlank()) {
            "$BASE/$path"
        } else {
            val sep = if (path.contains("?")) "&" else "?"
            "$BASE/$path${sep}api_key=${BuildConfig.TMDB_API_KEY}"
        }
        val req = Request.Builder().url(url).apply {
            if (BuildConfig.TMDB_READ_TOKEN.isNotBlank()) {
                header("Authorization", "Bearer ${BuildConfig.TMDB_READ_TOKEN}")
            }
            header("accept", "application/json")
        }.build()

        runCatching {
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val raw = resp.body?.string().orEmpty()
                if (raw.isBlank()) null else JSONObject(raw)
            }
        }.getOrNull()
    }

    suspend fun getWatchProviders(type: MediaType, tmdbId: Int): List<StreamingProviderInfo> {
        val segment = if (type == MediaType.MOVIE) "movie" else "tv"
        val json = getJson("$segment/$tmdbId/watch/providers") ?: return emptyList()
        val results = json.optJSONObject("results") ?: return emptyList()
        val country = Locale.getDefault().country.ifBlank { "US" }
        val regionObj = results.optJSONObject(country) ?: results.optJSONObject("US") ?: return emptyList()
        val flatrate = regionObj.optJSONArray("flatrate") ?: return emptyList()
        return buildList {
            for (i in 0 until flatrate.length()) {
                val p = flatrate.optJSONObject(i) ?: continue
                val logoPath = p.optString("logo_path").ifBlank { null }
                add(
                    StreamingProviderInfo(
                        providerId = p.optInt("provider_id"),
                        name = p.optString("provider_name"),
                        logoUrl = logoPath?.let { "$IMG_BASE/w92$it" }
                    )
                )
            }
        }
    }

    suspend fun getMovieCollection(tmdbId: Int): MovieCollectionInfo? {
        val movieJson = getJson("movie/$tmdbId") ?: return null
        val colObj = movieJson.optJSONObject("belongs_to_collection") ?: return null
        val colId = colObj.optInt("id", 0)
        if (colId <= 0) return null
        val colJson = getJson("collection/$colId") ?: return null
        val partsArr = colJson.optJSONArray("parts") ?: return null
        val parts = buildList {
            for (i in 0 until partsArr.length()) {
                val p = partsArr.optJSONObject(i) ?: continue
                val poster = p.optString("poster_path").ifBlank { null }?.let { "$IMG_BASE/w342$it" }
                val backdrop = p.optString("backdrop_path").ifBlank { null }?.let { "$IMG_BASE/w780$it" }
                val releaseDate = p.optString("release_date")
                val year = releaseDate.take(4).toIntOrNull()
                add(
                    MediaItem(
                        traktId = p.optInt("id"),
                        type = MediaType.MOVIE,
                        title = p.optString("title", "Untitled"),
                        year = year,
                        overview = p.optString("overview", ""),
                        rating = p.optDouble("vote_average", 0.0),
                        tmdbId = p.optInt("id"),
                        images = TraktImages(posterUrl = poster, fanartUrl = backdrop)
                    )
                )
            }
        }.sortedBy { it.year ?: Int.MAX_VALUE }
        return MovieCollectionInfo(
            collectionId = colId,
            name = colJson.optString("name", "Collection"),
            parts = parts
        )
    }

    /** #5: Returns official YouTube trailer (or teaser) key from TMDB /videos. */
    suspend fun getTrailerKey(type: MediaType, tmdbId: Int): String? {
        val segment = if (type == MediaType.MOVIE) "movie" else "tv"
        val json = getJson("$segment/$tmdbId/videos") ?: return null
        val arr = json.optJSONArray("results") ?: return null
        var teaserKey: String? = null
        for (i in 0 until arr.length()) {
            val v = arr.optJSONObject(i) ?: continue
            if (!v.optString("site").equals("YouTube", ignoreCase = true)) continue
            val key = v.optString("key").ifBlank { continue }
            val vType = v.optString("type")
            if (vType.equals("Trailer", ignoreCase = true)) return key
            if (vType.equals("Teaser", ignoreCase = true) && teaserKey == null) teaserKey = key
        }
        return teaserKey
    }

    /** #10: Returns alternate poster URLs from TMDB /images for the Artwork Picker sheet. */
    suspend fun getPosterGallery(type: MediaType, tmdbId: Int): List<ArtworkOption> {
        val segment = if (type == MediaType.MOVIE) "movie" else "tv"
        val json = getJson("$segment/$tmdbId/images?include_image_language=en,null") ?: return emptyList()
        val posters = json.optJSONArray("posters") ?: return emptyList()
        return buildList {
            for (i in 0 until minOf(posters.length(), 18)) {
                val p = posters.optJSONObject(i) ?: continue
                val path = p.optString("file_path").ifBlank { continue }
                add(ArtworkOption(url = "$IMG_BASE/w342$path", isBackdrop = false))
            }
        }
    }

    /** #4: Checks TMDB keywords for recognizable major awards & festival honors. */
    suspend fun getAwardBadges(type: MediaType, tmdbId: Int): List<String> {
        val segment = if (type == MediaType.MOVIE) "movie" else "tv"
        val json = getJson("$segment/$tmdbId/keywords") ?: return emptyList()
        val arr = json.optJSONArray("keywords") ?: json.optJSONArray("results") ?: return emptyList()
        val found = linkedSetOf<String>()
        for (i in 0 until arr.length()) {
            val name = arr.optJSONObject(i)?.optString("name")?.lowercase().orEmpty()
            when {
                "oscar" in name || "academy award" in name -> found.add("Oscar")
                "emmy" in name -> found.add("Emmy")
                "golden globe" in name -> found.add("Golden Globe")
                "cannes" in name || "palme d'or" in name -> found.add("Cannes")
                "bafta" in name -> found.add("BAFTA")
            }
        }
        return found.toList()
    }
}
