package com.omniverselabs.reel.data

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.Bundle
import com.omniverselabs.reel.BuildConfig
import com.omniverselabs.reel.ReelApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Exposes Reel's cached Up Next queue & Upcoming episodes to sibling Omniverse Labs apps
 * (specifically Nimble Launcher's TV & Movies page), plus a lightweight mark_episode_watched action.
 */
class ReelLibraryProvider : ContentProvider() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    companion object {
        val AUTHORITY: String = "${BuildConfig.APPLICATION_ID}.library"
        val UP_NEXT_URI: Uri = Uri.parse("content://$AUTHORITY/up_next")
        val UPCOMING_URI: Uri = Uri.parse("content://$AUTHORITY/upcoming")

        const val METHOD_MARK_WATCHED = "mark_episode_watched"

        private val UP_NEXT_COLUMNS = arrayOf(
            "trakt_id",
            "title",
            "season",
            "episode",
            "episode_title",
            "poster_url",
            "completed",
            "total_aired",
            "first_aired"
        )

        private val UPCOMING_COLUMNS = arrayOf(
            "trakt_id",
            "title",
            "season",
            "episode",
            "episode_title",
            "poster_url",
            "first_aired"
        )

        fun notifyChanged(context: Context) {
            runCatching {
                context.contentResolver.notifyChange(UP_NEXT_URI, null)
                context.contentResolver.notifyChange(UPCOMING_URI, null)
            }
        }
    }

    override fun onCreate(): Boolean = true

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?
    ): Cursor {
        val app = context?.applicationContext as? ReelApplication
            ?: return MatrixCursor(UP_NEXT_COLUMNS)

        return when (uri.lastPathSegment) {
            "upcoming" -> {
                val cursor = MatrixCursor(UPCOMING_COLUMNS)
                val items = app.repository.calendar.value
                items.forEach { entry ->
                    cursor.addRow(
                        arrayOf<Any?>(
                            entry.show.traktId,
                            entry.show.title,
                            entry.season,
                            entry.episode,
                            entry.episodeTitle,
                            entry.show.images.posterUrl,
                            entry.firstAired
                        )
                    )
                }
                cursor.setNotificationUri(app.contentResolver, UPCOMING_URI)
                cursor
            }

            else -> {
                val cursor = MatrixCursor(UP_NEXT_COLUMNS)
                val items = app.repository.upNext.value
                items.forEach { item ->
                    cursor.addRow(
                        arrayOf<Any?>(
                            item.show.traktId,
                            item.show.title,
                            item.nextSeason,
                            item.nextEpisode,
                            item.episodeTitle,
                            item.show.images.posterUrl,
                            item.completedCount,
                            item.totalAired,
                            item.firstAired
                        )
                    )
                }
                cursor.setNotificationUri(app.contentResolver, UP_NEXT_URI)
                cursor
            }
        }
    }

    override fun call(method: String, arg: String?, extras: Bundle?): Bundle? {
        val app = context?.applicationContext as? ReelApplication ?: return null
        if (method == METHOD_MARK_WATCHED && extras != null) {
            val showId = extras.getInt("showTraktId", 0)
            val season = extras.getInt("season", 0)
            val episode = extras.getInt("episode", 0)
            val match = app.repository.upNext.value.firstOrNull {
                it.show.traktId == showId && it.nextSeason == season && it.nextEpisode == episode
            }
            if (match != null) {
                scope.launch {
                    app.repository.markEpisodeWatchedOptimistic(match)
                    notifyChanged(app)
                }
                return Bundle().apply { putBoolean("ok", true) }
            }
        }
        return Bundle().apply { putBoolean("ok", false) }
    }

    override fun getType(uri: Uri): String = "vnd.android.cursor.dir/vnd.$AUTHORITY.${uri.lastPathSegment}"

    override fun insert(uri: Uri, values: ContentValues?): Uri? =
        throw UnsupportedOperationException("Use call(mark_episode_watched)")

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int =
        throw UnsupportedOperationException("Read-only provider")

    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int =
        throw UnsupportedOperationException("Use call(mark_episode_watched)")
}
