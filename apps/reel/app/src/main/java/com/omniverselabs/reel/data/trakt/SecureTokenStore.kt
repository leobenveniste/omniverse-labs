package com.omniverselabs.reel.data.trakt

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class TraktTokens(
    val accessToken: String,
    val refreshToken: String,
    val expiresAtMillis: Long
) {
    fun isExpired(nowMillis: Long = System.currentTimeMillis()): Boolean =
        nowMillis >= (expiresAtMillis - 60_000L)
}

/**
 * Stores Trakt OAuth tokens encrypted at rest using Android Keystore AES-256-GCM.
 * Also stores pending PKCE state, Client ID override, and Reel theme preferences.
 */
class SecureTokenStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences("reel_secure_store", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_ALIAS = "reel_trakt_aes_key"
        private const val KEY_STORE = "AndroidKeyStore"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"

        private const val PREF_ACCESS = "enc_access_token"
        private const val PREF_REFRESH = "enc_refresh_token"
        private const val PREF_EXPIRES = "token_expires_at"
        private const val PREF_PKCE_VERIFIER = "pending_pkce_verifier"
        private const val PREF_PKCE_STATE = "pending_pkce_state"
        private const val PREF_CLIENT_ID_OVERRIDE = "client_id_override"
        private const val PREF_SYNC_NIMBLE = "sync_with_nimble"
        private const val PREF_LOCAL_THEME = "local_theme_pref"
        private const val PREF_LAST_SYNC = "last_sync_at"
        private const val PREF_FAVORITES = "favorite_media_keys"
        private const val PREF_SPOILER_FREE = "spoiler_free_posters"
        private const val PREF_PIN_FAVORITES = "pin_favorites_to_top"
        private const val PREF_EPISODE_ALERTS = "episode_alerts_enabled"
        private const val PREF_CUSTOM_POSTER_PREFIX = "custom_poster_"
    }

    private fun getOrCreateKey(): SecretKey {
        val ks = KeyStore.getInstance(KEY_STORE).apply { load(null) }
        (ks.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEY_STORE)
        gen.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return gen.generateKey()
    }

    private fun encrypt(plain: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        val combined = ByteArray(iv.size + ciphertext.size)
        System.arraycopy(iv, 0, combined, 0, iv.size)
        System.arraycopy(ciphertext, 0, combined, iv.size, ciphertext.size)
        return Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    private fun decrypt(encoded: String): String? = runCatching {
        val combined = Base64.decode(encoded, Base64.NO_WRAP)
        val iv = combined.copyOfRange(0, 12)
        val ciphertext = combined.copyOfRange(12, combined.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
        String(cipher.doFinal(ciphertext), Charsets.UTF_8)
    }.getOrNull()

    fun saveTokens(tokens: TraktTokens) {
        prefs.edit()
            .putString(PREF_ACCESS, encrypt(tokens.accessToken))
            .putString(PREF_REFRESH, encrypt(tokens.refreshToken))
            .putLong(PREF_EXPIRES, tokens.expiresAtMillis)
            .apply()
    }

    fun loadTokens(): TraktTokens? {
        val encAccess = prefs.getString(PREF_ACCESS, null) ?: return null
        val encRefresh = prefs.getString(PREF_REFRESH, null) ?: return null
        val access = decrypt(encAccess) ?: return null
        val refresh = decrypt(encRefresh) ?: return null
        val expires = prefs.getLong(PREF_EXPIRES, 0L)
        return TraktTokens(access, refresh, expires)
    }

    fun clearTokens() {
        prefs.edit()
            .remove(PREF_ACCESS)
            .remove(PREF_REFRESH)
            .remove(PREF_EXPIRES)
            .remove(PREF_PKCE_VERIFIER)
            .remove(PREF_PKCE_STATE)
            .apply()
    }

    fun savePendingPkce(pair: PkcePair) {
        prefs.edit()
            .putString(PREF_PKCE_VERIFIER, pair.codeVerifier)
            .putString(PREF_PKCE_STATE, pair.state)
            .apply()
    }

    fun consumePendingPkce(): Pair<String, String>? {
        val verifier = prefs.getString(PREF_PKCE_VERIFIER, null) ?: return null
        val state = prefs.getString(PREF_PKCE_STATE, null) ?: return null
        prefs.edit().remove(PREF_PKCE_VERIFIER).remove(PREF_PKCE_STATE).apply()
        return verifier to state
    }

    var clientIdOverride: String
        get() = prefs.getString(PREF_CLIENT_ID_OVERRIDE, "").orEmpty()
        set(value) = prefs.edit().putString(PREF_CLIENT_ID_OVERRIDE, value.trim()).apply()

    var syncWithNimble: Boolean
        get() = prefs.getBoolean(PREF_SYNC_NIMBLE, true)
        set(value) = prefs.edit().putBoolean(PREF_SYNC_NIMBLE, value).apply()

    var localThemePref: String
        get() = prefs.getString(PREF_LOCAL_THEME, "SYSTEM") ?: "SYSTEM"
        set(value) = prefs.edit().putString(PREF_LOCAL_THEME, value).apply()

    var lastSyncAtMillis: Long
        get() = prefs.getLong(PREF_LAST_SYNC, 0L)
        set(value) = prefs.edit().putLong(PREF_LAST_SYNC, value).apply()

    var favoriteMediaKeys: Set<String>
        get() = prefs.getStringSet(PREF_FAVORITES, emptySet())?.toSet() ?: emptySet()
        set(value) = prefs.edit().putStringSet(PREF_FAVORITES, value).apply()

    var spoilerFreePosters: Boolean
        get() = prefs.getBoolean(PREF_SPOILER_FREE, true)
        set(value) = prefs.edit().putBoolean(PREF_SPOILER_FREE, value).apply()

    var pinFavoritesToTop: Boolean
        get() = prefs.getBoolean(PREF_PIN_FAVORITES, true)
        set(value) = prefs.edit().putBoolean(PREF_PIN_FAVORITES, value).apply()

    var episodeAlertsEnabled: Boolean
        get() = prefs.getBoolean(PREF_EPISODE_ALERTS, false)
        set(value) = prefs.edit().putBoolean(PREF_EPISODE_ALERTS, value).apply()

    fun getCustomPoster(mediaKey: String): String? =
        prefs.getString("$PREF_CUSTOM_POSTER_PREFIX$mediaKey", null)?.ifBlank { null }

    fun setCustomPoster(mediaKey: String, url: String?) {
        val edit = prefs.edit()
        if (url.isNullOrBlank()) edit.remove("$PREF_CUSTOM_POSTER_PREFIX$mediaKey")
        else edit.putString("$PREF_CUSTOM_POSTER_PREFIX$mediaKey", url)
        edit.apply()
    }
}
