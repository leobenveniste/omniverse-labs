package com.omniverselabs.reel.data.trakt

import android.content.Context
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import com.omniverselabs.reel.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

/**
 * Handles Trakt.tv API v2 OAuth 2.0 Authorization Code Flow with PKCE.
 * Auth host: https://auth.trakt.tv
 * Redirect URI: reel://auth/callback
 */
class TraktAuthManager(
    val tokenStore: SecureTokenStore,
    private val httpClient: OkHttpClient = OkHttpClient()
) {
    companion object {
        const val AUTH_HOST = "https://auth.trakt.tv"
        const val REDIRECT_URI = "reel://auth/callback"
        private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
    }

    private val _isSignedIn = MutableStateFlow(tokenStore.loadTokens() != null)
    val isSignedIn: StateFlow<Boolean> = _isSignedIn.asStateFlow()

    fun activeClientId(): String =
        tokenStore.clientIdOverride.ifBlank { BuildConfig.TRAKT_CLIENT_ID }.trim()

    fun hasClientId(): Boolean = activeClientId().isNotBlank()

    fun launchLogin(context: Context): Result<Unit> {
        val clientId = activeClientId()
        if (clientId.isBlank()) {
            return Result.failure(IllegalStateException("Missing Trakt Client ID. Add it in local.properties or Profile → Settings."))
        }
        val pkce = PkceHelper.generate()
        tokenStore.savePendingPkce(pkce)

        val authUri = Uri.parse("$AUTH_HOST/oauth/authorize").buildUpon()
            .appendQueryParameter("response_type", "code")
            .appendQueryParameter("client_id", clientId)
            .appendQueryParameter("redirect_uri", REDIRECT_URI)
            .appendQueryParameter("code_challenge", pkce.codeChallenge)
            .appendQueryParameter("code_challenge_method", "S256")
            .appendQueryParameter("state", pkce.state)
            .build()

        return runCatching {
            val customTabs = CustomTabsIntent.Builder()
                .setShowTitle(true)
                .build()
            customTabs.launchUrl(context, authUri)
        }
    }

    suspend fun handleAuthCallback(uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        val error = uri.getQueryParameter("error")
        if (!error.isNullOrBlank()) {
            return@withContext Result.failure(IllegalStateException("Trakt login cancelled or denied: $error"))
        }
        val code = uri.getQueryParameter("code")
            ?: return@withContext Result.failure(IllegalStateException("Missing authorization code from Trakt."))
        val returnedState = uri.getQueryParameter("state")

        val pending = tokenStore.consumePendingPkce()
            ?: return@withContext Result.failure(IllegalStateException("No pending login session found."))
        val (verifier, expectedState) = pending
        if (returnedState != expectedState) {
            return@withContext Result.failure(IllegalStateException("Security state mismatch. Please try signing in again."))
        }

        val bodyJson = JSONObject().apply {
            put("code", code)
            put("client_id", activeClientId())
            put("redirect_uri", REDIRECT_URI)
            put("grant_type", "authorization_code")
            put("code_verifier", verifier)
        }

        exchangeToken(bodyJson)
    }

    suspend fun refreshTokenIfNeeded(): String? = withContext(Dispatchers.IO) {
        val current = tokenStore.loadTokens() ?: return@withContext null
        if (!current.isExpired()) return@withContext current.accessToken

        val bodyJson = JSONObject().apply {
            put("refresh_token", current.refreshToken)
            put("client_id", activeClientId())
            put("redirect_uri", REDIRECT_URI)
            put("grant_type", "refresh_token")
        }
        val res = exchangeToken(bodyJson)
        if (res.isSuccess) tokenStore.loadTokens()?.accessToken else null
    }

    private fun exchangeToken(bodyJson: JSONObject): Result<Unit> = runCatching {
        val req = Request.Builder()
            .url("$AUTH_HOST/oauth/token")
            .post(bodyJson.toString().toRequestBody(JSON_MEDIA))
            .header("Content-Type", "application/json")
            .build()

        httpClient.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                error("Token exchange failed (${resp.code}): $raw")
            }
            val obj = JSONObject(raw)
            val accessToken = obj.getString("access_token")
            val refreshToken = obj.getString("refresh_token")
            val expiresIn = obj.optLong("expires_in", 7776000L)
            val createdAt = obj.optLong("created_at", System.currentTimeMillis() / 1000L)
            val expiresAtMillis = (createdAt + expiresIn) * 1000L
            tokenStore.saveTokens(TraktTokens(accessToken, refreshToken, expiresAtMillis))
            _isSignedIn.value = true
        }
    }

    suspend fun signOut() = withContext(Dispatchers.IO) {
        val current = tokenStore.loadTokens()
        if (current != null) {
            runCatching {
                val body = JSONObject().apply {
                    put("token", current.accessToken)
                    put("client_id", activeClientId())
                }
                val req = Request.Builder()
                    .url("$AUTH_HOST/oauth/revoke")
                    .post(body.toString().toRequestBody(JSON_MEDIA))
                    .header("Content-Type", "application/json")
                    .build()
                httpClient.newCall(req).execute().close()
            }
        }
        tokenStore.clearTokens()
        _isSignedIn.value = false
    }
}
