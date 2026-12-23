package com.omniverselabs.reel.data.tmdb

import android.content.Context
import android.content.Intent
import android.net.Uri
import java.net.URLEncoder

/**
 * #12: Launches installed streaming apps directly when tapping a Watch Provider chip.
 * Falls back cleanly to a web search URL if the app isn't installed.
 */
object StreamingAppLauncher {

    private val providerPackages = mapOf(
        "netflix" to "com.netflix.mediaclient",
        "max" to "com.wbd.stream",
        "hbo max" to "com.hbo.hbonow",
        "disney plus" to "com.disney.disneyplus",
        "disney+" to "com.disney.disneyplus",
        "amazon prime video" to "com.amazon.avod.thirdpartyclient",
        "prime video" to "com.amazon.avod.thirdpartyclient",
        "apple tv plus" to "com.apple.atve.androidtv.appletv",
        "apple tv+" to "com.apple.atve.androidtv.appletv",
        "hulu" to "com.hulu.plus",
        "paramount plus" to "com.cbs.ott",
        "paramount+" to "com.cbs.ott",
        "mubi" to "com.mubi",
        "crunchyroll" to "com.crunchyroll.crunchyroid",
        "plex" to "com.plexapp.android",
        "tubi" to "com.tubitv"
    )

    fun packageForProvider(providerName: String): String? {
        val key = providerName.trim().lowercase()
        return providerPackages[key]
            ?: providerPackages.entries.firstOrNull { key.contains(it.key) }?.value
    }

    fun fallbackSearchUrl(providerName: String, title: String): String {
        val encoded = URLEncoder.encode("$title $providerName", "UTF-8")
        return "https://www.google.com/search?q=$encoded"
    }

    fun openProvider(context: Context, providerName: String, title: String) {
        val pm = context.packageManager
        val pkg = packageForProvider(providerName)
        val launchIntent = pkg?.let { pm.getLaunchIntentForPackage(it) }
        if (launchIntent != null) {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(launchIntent) }
        } else {
            val webIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse(fallbackSearchUrl(providerName, title))
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(webIntent) }
        }
    }
}
