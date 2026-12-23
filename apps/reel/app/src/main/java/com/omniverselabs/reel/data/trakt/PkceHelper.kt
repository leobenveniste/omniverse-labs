package com.omniverselabs.reel.data.trakt

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

data class PkcePair(
    val codeVerifier: String,
    val codeChallenge: String,
    val state: String
)

/**
 * Pure Kotlin RFC 7636 PKCE generator (S256) for Trakt.tv OAuth 2.0 public clients.
 * No client_secret is required or stored in the APK.
 */
object PkceHelper {
    private val secureRandom = SecureRandom()

    fun generate(): PkcePair {
        val verifierBytes = ByteArray(48)
        secureRandom.nextBytes(verifierBytes)
        val verifier = base64UrlEncode(verifierBytes)

        val stateBytes = ByteArray(24)
        secureRandom.nextBytes(stateBytes)
        val state = base64UrlEncode(stateBytes)

        return PkcePair(
            codeVerifier = verifier,
            codeChallenge = challengeFromVerifier(verifier),
            state = state
        )
    }

    fun challengeFromVerifier(verifier: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(verifier.toByteArray(Charsets.US_ASCII))
        return base64UrlEncode(digest)
    }

    private fun base64UrlEncode(bytes: ByteArray): String =
        Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
}
