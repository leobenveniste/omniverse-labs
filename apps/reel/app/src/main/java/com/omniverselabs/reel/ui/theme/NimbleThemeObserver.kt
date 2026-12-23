package com.omniverselabs.reel.ui.theme

import android.content.Context
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class NimbleThemeTokens(
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val customSeedAccentArgb: Int? = null,
    val darkAccentArgb: Int? = null,
    val lightAccentArgb: Int? = null,
    val cardCornerRadiusDp: Float = 20f,
    val cardShadowElevationDp: Float = 0f,
    val uiFontName: String? = null,
    val displayFontName: String? = null,
    val sourceAuthority: String = ""
)

/**
 * Observes Nimble Launcher's read-only theme ContentProvider so Reel dynamically adopts
 * the user's active colors, corner radius, shadow elevation, and typography live.
 */
class NimbleThemeObserver(context: Context) {

    private val appContext = context.applicationContext
    private val _tokens = MutableStateFlow<NimbleThemeTokens?>(null)
    val tokens: StateFlow<NimbleThemeTokens?> = _tokens.asStateFlow()

    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private var activeUri: Uri? = null
    private var observer: ContentObserver? = null

    private val candidateUris = listOf(
        Uri.parse("content://com.omniverse.aura_launcher.theme/tokens"),
        Uri.parse("content://com.omniverse.aura_launcher.debug.theme/tokens")
    )

    fun start() {
        stop()
        val fetched = fetchLatest()
        _tokens.value = fetched
        _isConnected.value = fetched != null

        val uriToObserve = activeUri ?: return
        val contentObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                val updated = fetchLatest()
                _tokens.value = updated
                _isConnected.value = updated != null
            }
        }
        runCatching {
            appContext.contentResolver.registerContentObserver(uriToObserve, true, contentObserver)
            observer = contentObserver
        }
    }

    fun refresh() {
        val fetched = fetchLatest()
        _tokens.value = fetched
        _isConnected.value = fetched != null
    }

    fun stop() {
        observer?.let {
            runCatching { appContext.contentResolver.unregisterContentObserver(it) }
        }
        observer = null
    }

    private fun fetchLatest(): NimbleThemeTokens? {
        for (uri in candidateUris) {
            val result = runCatching {
                appContext.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    if (!cursor.moveToFirst()) return@use null

                    val prefStr = cursor.getStringOrNull("theme_preference")
                    val themePref = runCatching {
                        ThemePreference.valueOf(prefStr ?: "SYSTEM")
                    }.getOrDefault(ThemePreference.SYSTEM)

                    val shadowStr = cursor.getStringOrNull("card_shadow_level")
                    val shadowDp = when (shadowStr) {
                        "LOW" -> 4f
                        "MEDIUM" -> 10f
                        "HIGH" -> 18f
                        else -> 0f
                    }

                    activeUri = uri
                    NimbleThemeTokens(
                        themePreference = themePref,
                        customSeedAccentArgb = cursor.getIntOrNull("custom_seed_accent_argb"),
                        darkAccentArgb = cursor.getIntOrNull("dark_accent_argb"),
                        lightAccentArgb = cursor.getIntOrNull("light_accent_argb"),
                        cardCornerRadiusDp = cursor.getFloatOrNull("card_corner_radius_dp")?.coerceIn(8f, 28f) ?: 20f,
                        cardShadowElevationDp = shadowDp,
                        uiFontName = cursor.getStringOrNull("ui_font"),
                        displayFontName = cursor.getStringOrNull("display_font"),
                        sourceAuthority = uri.authority.orEmpty()
                    )
                }
            }.getOrNull()
            if (result != null) return result
        }
        activeUri = null
        return null
    }

    private fun android.database.Cursor.getStringOrNull(col: String): String? {
        val idx = getColumnIndex(col)
        if (idx < 0 || isNull(idx)) return null
        return getString(idx)
    }

    private fun android.database.Cursor.getIntOrNull(col: String): Int? {
        val idx = getColumnIndex(col)
        if (idx < 0 || isNull(idx)) return null
        return getInt(idx)
    }

    private fun android.database.Cursor.getFloatOrNull(col: String): Float? {
        val idx = getColumnIndex(col)
        if (idx < 0 || isNull(idx)) return null
        return getFloat(idx)
    }
}
