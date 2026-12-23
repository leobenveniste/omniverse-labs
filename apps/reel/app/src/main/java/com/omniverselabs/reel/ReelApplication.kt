package com.omniverselabs.reel

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.omniverselabs.reel.data.TraktRepository
import com.omniverselabs.reel.data.local.ReelDatabaseHelper
import com.omniverselabs.reel.data.trakt.SecureTokenStore
import com.omniverselabs.reel.data.trakt.TraktApiClient
import com.omniverselabs.reel.data.trakt.TraktAuthManager
import com.omniverselabs.reel.ui.theme.NimbleThemeObserver

class ReelApplication : Application(), ImageLoaderFactory {

    lateinit var tokenStore: SecureTokenStore
        private set
    lateinit var authManager: TraktAuthManager
        private set
    lateinit var apiClient: TraktApiClient
        private set
    lateinit var tmdbClient: com.omniverselabs.reel.data.tmdb.TmdbApiClient
        private set
    lateinit var dbHelper: ReelDatabaseHelper
        private set
    lateinit var repository: TraktRepository
        private set
    lateinit var nimbleThemeObserver: NimbleThemeObserver
        private set

    override fun onCreate() {
        super.onCreate()
        tokenStore = SecureTokenStore(this)
        authManager = TraktAuthManager(tokenStore)
        apiClient = TraktApiClient(authManager)
        tmdbClient = com.omniverselabs.reel.data.tmdb.TmdbApiClient()
        dbHelper = ReelDatabaseHelper(this)
        repository = TraktRepository(authManager, apiClient, dbHelper)
        nimbleThemeObserver = NimbleThemeObserver(this)
        com.omniverselabs.reel.data.EpisodeAlertWorker.schedule(this, tokenStore.episodeAlertsEnabled)
    }

    /**
     * Configures Coil with a 150 MB disk cache so all Trakt WebP images are cached locally
     * and never hotlinked on every render.
     */
    override fun newImageLoader(): ImageLoader =
        ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("trakt_image_cache"))
                    .maxSizeBytes(150L * 1024L * 1024L)
                    .build()
            }
            .respectCacheHeaders(false)
            .crossfade(true)
            .build()
}
