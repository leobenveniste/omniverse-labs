package com.omniverselabs.reel.data.local

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.omniverselabs.reel.data.trakt.CalendarShowEntry
import com.omniverselabs.reel.data.trakt.HistoryEntry
import com.omniverselabs.reel.data.trakt.MediaItem
import com.omniverselabs.reel.data.trakt.MediaType
import com.omniverselabs.reel.data.trakt.TraktImages
import com.omniverselabs.reel.data.trakt.TraktUserProfile
import com.omniverselabs.reel.data.trakt.TraktUserStats
import com.omniverselabs.reel.data.trakt.UpNextItem
import com.omniverselabs.reel.data.trakt.WatchlistEntry
import org.json.JSONArray
import org.json.JSONObject

data class PendingMutation(
    val id: Long,
    val kind: String,
    val payloadJson: String
)

/**
 * Lightweight SQLite offline-first cache for Reel.
 * Zero annotation processor overhead, instant cold-start reads, and safe offline mutation queue.
 */
class ReelDatabaseHelper(context: Context) :
    SQLiteOpenHelper(context.applicationContext, "reel_cache.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS snapshots (
                key TEXT PRIMARY KEY,
                json_body TEXT NOT NULL,
                updated_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS pending_mutations (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                kind TEXT NOT NULL,
                payload_json TEXT NOT NULL,
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS snapshots")
        db.execSQL("DROP TABLE IF EXISTS pending_mutations")
        onCreate(db)
    }

    private fun putSnapshot(key: String, json: String) {
        val cv = ContentValues().apply {
            put("key", key)
            put("json_body", json)
            put("updated_at", System.currentTimeMillis())
        }
        writableDatabase.insertWithOnConflict("snapshots", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    private fun getSnapshot(key: String): String? {
        readableDatabase.query(
            "snapshots",
            arrayOf("json_body"),
            "key = ?",
            arrayOf(key),
            null,
            null,
            null
        ).use { c ->
            return if (c.moveToFirst()) c.getString(0) else null
        }
    }

    fun clearUserSnapshots() {
        val keys = listOf("up_next", "watchlist", "history", "calendar", "profile", "stats")
        writableDatabase.delete("snapshots", "key IN (${keys.joinToString(",") { "'$it'" }})", null)
        writableDatabase.delete("pending_mutations", null, null)
    }

    fun enqueueMutation(kind: String, payload: JSONObject): Long {
        val cv = ContentValues().apply {
            put("kind", kind)
            put("payload_json", payload.toString())
            put("created_at", System.currentTimeMillis())
        }
        return writableDatabase.insert("pending_mutations", null, cv)
    }

    fun getPendingMutations(): List<PendingMutation> {
        val out = mutableListOf<PendingMutation>()
        readableDatabase.query(
            "pending_mutations",
            arrayOf("id", "kind", "payload_json"),
            null,
            null,
            null,
            null,
            "id ASC"
        ).use { c ->
            while (c.moveToNext()) {
                out.add(PendingMutation(c.getLong(0), c.getString(1), c.getString(2)))
            }
        }
        return out
    }

    fun deleteMutation(id: Long) {
        writableDatabase.delete("pending_mutations", "id = ?", arrayOf(id.toString()))
    }

    fun saveUpNext(items: List<UpNextItem>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("show", mediaToJson(item.show))
                    put("nextSeason", item.nextSeason)
                    put("nextEpisode", item.nextEpisode)
                    put("episodeTitle", item.episodeTitle)
                    if (item.episodeTraktId != null) put("episodeTraktId", item.episodeTraktId)
                    put("completedCount", item.completedCount)
                    put("totalAired", item.totalAired)
                    if (item.lastWatchedAt != null) put("lastWatchedAt", item.lastWatchedAt)
                    if (item.firstAired != null) put("firstAired", item.firstAired)
                }
            )
        }
        putSnapshot("up_next", arr.toString())
    }

    fun loadUpNext(): List<UpNextItem> {
        val raw = getSnapshot("up_next") ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        UpNextItem(
                            show = mediaFromJson(o.getJSONObject("show")),
                            nextSeason = o.getInt("nextSeason"),
                            nextEpisode = o.getInt("nextEpisode"),
                            episodeTitle = o.optString("episodeTitle", ""),
                            episodeTraktId = if (o.has("episodeTraktId")) o.getInt("episodeTraktId") else null,
                            completedCount = o.optInt("completedCount", 0),
                            totalAired = o.optInt("totalAired", 0),
                            lastWatchedAt = o.optString("lastWatchedAt").ifBlank { null },
                            firstAired = o.optString("firstAired").ifBlank { null }
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveWatchlist(items: List<WatchlistEntry>) {
        val arr = JSONArray()
        items.forEach { entry ->
            arr.put(
                JSONObject().apply {
                    put("media", mediaToJson(entry.media))
                    put("listedAt", entry.listedAt)
                    put("rank", entry.rank)
                }
            )
        }
        putSnapshot("watchlist", arr.toString())
    }

    fun loadWatchlist(): List<WatchlistEntry> {
        val raw = getSnapshot("watchlist") ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        WatchlistEntry(
                            media = mediaFromJson(o.getJSONObject("media")),
                            listedAt = o.optString("listedAt", ""),
                            rank = o.optInt("rank", i)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveHistory(items: List<HistoryEntry>) {
        val arr = JSONArray()
        items.forEach { h ->
            arr.put(
                JSONObject().apply {
                    put("historyId", h.historyId)
                    put("media", mediaToJson(h.media))
                    if (h.season != null) put("season", h.season)
                    if (h.episode != null) put("episode", h.episode)
                    if (h.episodeTitle != null) put("episodeTitle", h.episodeTitle)
                    put("watchedAt", h.watchedAt)
                }
            )
        }
        putSnapshot("history", arr.toString())
    }

    fun loadHistory(): List<HistoryEntry> {
        val raw = getSnapshot("history") ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        HistoryEntry(
                            historyId = o.getLong("historyId"),
                            media = mediaFromJson(o.getJSONObject("media")),
                            season = if (o.has("season")) o.getInt("season") else null,
                            episode = if (o.has("episode")) o.getInt("episode") else null,
                            episodeTitle = o.optString("episodeTitle").ifBlank { null },
                            watchedAt = o.optString("watchedAt", "")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveCalendar(items: List<CalendarShowEntry>) {
        val arr = JSONArray()
        items.forEach { c ->
            arr.put(
                JSONObject().apply {
                    put("show", mediaToJson(c.show))
                    put("season", c.season)
                    put("episode", c.episode)
                    put("episodeTitle", c.episodeTitle)
                    put("firstAired", c.firstAired)
                }
            )
        }
        putSnapshot("calendar", arr.toString())
    }

    fun loadCalendar(): List<CalendarShowEntry> {
        val raw = getSnapshot("calendar") ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        CalendarShowEntry(
                            show = mediaFromJson(o.getJSONObject("show")),
                            season = o.getInt("season"),
                            episode = o.getInt("episode"),
                            episodeTitle = o.optString("episodeTitle", ""),
                            firstAired = o.optString("firstAired", "")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveProfile(profile: TraktUserProfile) {
        putSnapshot(
            "profile",
            JSONObject().apply {
                put("username", profile.username)
                put("name", profile.name)
                put("isVip", profile.isVip)
            }.toString()
        )
    }

    fun loadProfile(): TraktUserProfile? {
        val raw = getSnapshot("profile") ?: return null
        return runCatching {
            val o = JSONObject(raw)
            TraktUserProfile(
                username = o.optString("username", ""),
                name = o.optString("name", ""),
                isVip = o.optBoolean("isVip", false)
            )
        }.getOrNull()
    }

    fun saveStats(stats: TraktUserStats) {
        putSnapshot(
            "stats",
            JSONObject().apply {
                put("moviesWatched", stats.moviesWatched)
                put("moviesMinutes", stats.moviesMinutes)
                put("showsWatched", stats.showsWatched)
                put("episodesWatched", stats.episodesWatched)
                put("episodesMinutes", stats.episodesMinutes)
                put("ratingsCount", stats.ratingsCount)
            }.toString()
        )
    }

    fun loadStats(): TraktUserStats? {
        val raw = getSnapshot("stats") ?: return null
        return runCatching {
            val o = JSONObject(raw)
            TraktUserStats(
                moviesWatched = o.optInt("moviesWatched"),
                moviesMinutes = o.optInt("moviesMinutes"),
                showsWatched = o.optInt("showsWatched"),
                episodesWatched = o.optInt("episodesWatched"),
                episodesMinutes = o.optInt("episodesMinutes"),
                ratingsCount = o.optInt("ratingsCount")
            )
        }.getOrNull()
    }

    fun saveDiscover(cacheKey: String, items: List<MediaItem>) {
        val arr = JSONArray()
        items.forEach { arr.put(mediaToJson(it)) }
        putSnapshot("discover_$cacheKey", arr.toString())
    }

    fun loadDiscover(cacheKey: String): List<MediaItem> {
        val raw = getSnapshot("discover_$cacheKey") ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    add(mediaFromJson(arr.getJSONObject(i)))
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun mediaToJson(m: MediaItem): JSONObject = JSONObject().apply {
        put("traktId", m.traktId)
        put("type", m.type.name)
        put("title", m.title)
        if (m.year != null) put("year", m.year)
        put("slug", m.slug)
        put("overview", m.overview)
        put("rating", m.rating)
        put("runtimeMinutes", m.runtimeMinutes)
        put("status", m.status)
        put("network", m.network)
        put("genres", JSONArray(m.genres))
        if (m.tmdbId != null) put("tmdbId", m.tmdbId)
        if (m.imdbId != null) put("imdbId", m.imdbId)
        if (m.images.posterUrl != null) put("posterUrl", m.images.posterUrl)
        if (m.images.fanartUrl != null) put("fanartUrl", m.images.fanartUrl)
        if (m.images.logoUrl != null) put("logoUrl", m.images.logoUrl)
    }

    private fun mediaFromJson(o: JSONObject): MediaItem {
        val genresArr = o.optJSONArray("genres")
        val genres = buildList {
            if (genresArr != null) {
                for (i in 0 until genresArr.length()) add(genresArr.optString(i))
            }
        }
        return MediaItem(
            traktId = o.getInt("traktId"),
            type = MediaType.valueOf(o.getString("type")),
            title = o.getString("title"),
            year = if (o.has("year")) o.getInt("year") else null,
            slug = o.optString("slug", ""),
            overview = o.optString("overview", ""),
            rating = o.optDouble("rating", 0.0),
            runtimeMinutes = o.optInt("runtimeMinutes", 0),
            status = o.optString("status", ""),
            network = o.optString("network", ""),
            genres = genres,
            tmdbId = if (o.has("tmdbId")) o.getInt("tmdbId") else null,
            imdbId = o.optString("imdbId").ifBlank { null },
            images = TraktImages(
                posterUrl = o.optString("posterUrl").ifBlank { null },
                fanartUrl = o.optString("fanartUrl").ifBlank { null },
                logoUrl = o.optString("logoUrl").ifBlank { null }
            )
        )
    }
}
