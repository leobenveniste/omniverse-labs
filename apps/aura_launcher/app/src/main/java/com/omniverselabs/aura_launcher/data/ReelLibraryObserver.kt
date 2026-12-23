package com.omniverselabs.aura_launcher.data

import android.content.Context
import android.content.Intent
import android.database.ContentObserver
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ReelUpNextCard(
    val traktId: Int,
    val title: String,
    val season: Int,
    val episode: Int,
    val episodeTitle: String,
    val posterUrl: String?,
    val completed: Int,
    val totalAired: Int
) {
    val episodeCode: String get() = "S%02d · E%02d".format(season, episode)
    val progress: Float
        get() = if (totalAired <= 0) 0f else (completed.toFloat() / totalAired.toFloat()).coerceIn(0f, 1f)
}

data class ReelUpcomingCard(
    val traktId: Int,
    val title: String,
    val season: Int,
    val episode: Int,
    val episodeTitle: String,
    val firstAired: String
) {
    val episodeCode: String get() = "S%02d · E%02d".format(season, episode)
}

/**
 * Observes Reel's read-only library ContentProvider so Nimble Launcher automatically shows
 * a live TV & Movies page whenever Reel is installed.
 */
class ReelLibraryObserver(context: Context) {

    private val appContext = context.applicationContext

    private val _isReelInstalled = MutableStateFlow(false)
    val isReelInstalled: StateFlow<Boolean> = _isReelInstalled.asStateFlow()

    private val _upNext = MutableStateFlow<List<ReelUpNextCard>>(emptyList())
    val upNext: StateFlow<List<ReelUpNextCard>> = _upNext.asStateFlow()

    private val _upcoming = MutableStateFlow<List<ReelUpcomingCard>>(emptyList())
    val upcoming: StateFlow<List<ReelUpcomingCard>> = _upcoming.asStateFlow()

    private var activeAuthority: String? = null
    private var observer: ContentObserver? = null
    private var scope: CoroutineScope? = null

    private val candidateAuthorities = listOf(
        "com.omniverselabs.reel.library",
        "com.omniverselabs.reel.debug.library"
    )

    fun start() {
        stop()
        val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scope = ioScope
        ioScope.launch {
            runCatching { refresh() }
            val auth = activeAuthority ?: return@launch
            val obs = object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean) {
                    scope?.launch { runCatching { refresh() } }
                }
            }
            runCatching {
                appContext.contentResolver.registerContentObserver(
                    Uri.parse("content://$auth/up_next"), true, obs
                )
                observer = obs
            }
        }
    }

    fun stop() {
        scope?.cancel()
        scope = null
        observer?.let {
            runCatching { appContext.contentResolver.unregisterContentObserver(it) }
        }
        observer = null
    }

    fun refresh() {
        val pkgInstalled = isPackageInstalled("com.omniverselabs.reel") ||
            isPackageInstalled("com.omniverselabs.reel.debug")
        _isReelInstalled.value = pkgInstalled
        if (!pkgInstalled) {
            _upNext.value = emptyList()
            _upcoming.value = emptyList()
            activeAuthority = null
            return
        }

        for (auth in candidateAuthorities) {
            val loadedUpNext = queryUpNext(auth)
            if (loadedUpNext != null) {
                activeAuthority = auth
                _upNext.value = loadedUpNext
                _upcoming.value = queryUpcoming(auth)
                return
            }
        }
    }

    fun markEpisodeWatched(card: ReelUpNextCard) {
        val auth = activeAuthority ?: return
        val targetScope = scope
        if (targetScope != null) {
            targetScope.launch {
                runCatching {
                    val extras = Bundle().apply {
                        putInt("showTraktId", card.traktId)
                        putInt("season", card.season)
                        putInt("episode", card.episode)
                    }
                    appContext.contentResolver.call(
                        Uri.parse("content://$auth"),
                        "mark_episode_watched",
                        null,
                        extras
                    )
                }
            }
        }
        // Optimistic local removal/refresh
        _upNext.value = _upNext.value.map {
            if (it.traktId == card.traktId) it.copy(episode = it.episode + 1, completed = it.completed + 1)
            else it
        }
    }

    fun launchReel() {
        val pm = appContext.packageManager
        val intent = pm.getLaunchIntentForPackage("com.omniverselabs.reel")
            ?: pm.getLaunchIntentForPackage("com.omniverselabs.reel.debug")
            ?: return
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { appContext.startActivity(intent) }
    }

    private fun isPackageInstalled(pkg: String): Boolean = runCatching {
        appContext.packageManager.getPackageInfo(pkg, 0)
        true
    }.getOrDefault(false)

    private fun queryUpNext(auth: String): List<ReelUpNextCard>? = runCatching {
        appContext.contentResolver.query(
            Uri.parse("content://$auth/up_next"), null, null, null, null
        )?.use { c ->
            if (c.columnCount < 8) return@use emptyList()
            val out = mutableListOf<ReelUpNextCard>()
            while (c.moveToNext()) {
                out.add(
                    ReelUpNextCard(
                        traktId = c.getInt(0),
                        title = c.getString(1).orEmpty(),
                        season = c.getInt(2),
                        episode = c.getInt(3),
                        episodeTitle = c.getString(4).orEmpty(),
                        posterUrl = c.getString(5),
                        completed = c.getInt(6),
                        totalAired = c.getInt(7)
                    )
                )
            }
            out
        }
    }.getOrNull()

    private fun queryUpcoming(auth: String): List<ReelUpcomingCard> = runCatching {
        appContext.contentResolver.query(
            Uri.parse("content://$auth/upcoming"), null, null, null, null
        )?.use { c ->
            if (c.columnCount < 7) return@use emptyList()
            val out = mutableListOf<ReelUpcomingCard>()
            while (c.moveToNext()) {
                out.add(
                    ReelUpcomingCard(
                        traktId = c.getInt(0),
                        title = c.getString(1).orEmpty(),
                        season = c.getInt(2),
                        episode = c.getInt(3),
                        episodeTitle = c.getString(4).orEmpty(),
                        firstAired = c.getString(6).orEmpty()
                    )
                )
            }
            out
        } ?: emptyList()
    }.getOrDefault(emptyList())
}
