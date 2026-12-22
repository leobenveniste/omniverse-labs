package com.omniverselabs.aura_launcher.ui.theme

import android.content.Context
import android.net.Uri
import android.os.Build
import androidx.annotation.FontRes
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.omniverselabs.aura_launcher.R
import com.omniverselabs.aura_launcher.data.AuraFontOption
import java.io.File

object AuraFontRegistry {

    private val weights = listOf(
        FontWeight.Thin,
        FontWeight.ExtraLight,
        FontWeight.Light,
        FontWeight.Normal,
        FontWeight.Medium,
        FontWeight.SemiBold,
        FontWeight.Bold,
        FontWeight.ExtraBold,
        FontWeight.Black
    )

    @OptIn(ExperimentalTextApi::class)
    private fun variableFontFamily(@FontRes resId: Int): FontFamily {
        val fonts = weights.map { w ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Font(
                    resId = resId,
                    weight = w,
                    variationSettings = FontVariation.Settings(FontVariation.weight(w.weight))
                )
            } else {
                Font(resId = resId, weight = w)
            }
        }
        return FontFamily(fonts)
    }

    @OptIn(ExperimentalTextApi::class)
    fun resolve(option: AuraFontOption, customPath: String?): FontFamily =
        resolveForWeight(option, customPath, FontWeight.Normal)

    /**
     * Resolves a font family tailored for an exact [FontWeight].
     * System-named fonts on Android 9+ (`minSdk = 29`) require `Typeface.create(base, weight, false)`
     * because `FontFamily(Typeface)` freezes a single static weight and ignores `SpanStyle.fontWeight`.
     */
    @OptIn(ExperimentalTextApi::class)
    fun resolveForWeight(option: AuraFontOption, customPath: String?, weight: FontWeight): FontFamily = when (option) {
        AuraFontOption.SYSTEM_SANS -> FontFamily.SansSerif
        AuraFontOption.SYSTEM_SERIF -> FontFamily.Serif
        AuraFontOption.SYSTEM_MONO -> FontFamily.Monospace
        AuraFontOption.SYSTEM_CURSIVE -> FontFamily.Cursive
        AuraFontOption.GEIST -> variableFontFamily(R.font.geist_variable)
        AuraFontOption.SATOSHI -> variableFontFamily(R.font.satoshi_variable)
        AuraFontOption.CLASH_DISPLAY -> variableFontFamily(R.font.clash_display_variable)
        AuraFontOption.CHILLAX -> variableFontFamily(R.font.chillax_variable)
        AuraFontOption.GOOGLE_SANS -> systemFamily("google-sans", "sans-serif", weight)
        AuraFontOption.SANS_THIN -> systemFamily("sans-serif-thin", "sans-serif", weight)
        AuraFontOption.SANS_LIGHT -> systemFamily("sans-serif-light", "sans-serif", weight)
        AuraFontOption.SANS_MEDIUM -> systemFamily("sans-serif-medium", "sans-serif", weight)
        AuraFontOption.SANS_BLACK -> systemFamily("sans-serif-black", "sans-serif", weight)
        AuraFontOption.SANS_CONDENSED -> systemFamily("sans-serif-condensed", "sans-serif", weight)
        AuraFontOption.SANS_CONDENSED_LIGHT -> systemFamily("sans-serif-condensed-light", "sans-serif", weight)
        AuraFontOption.SANS_CONDENSED_MED -> systemFamily("sans-serif-condensed-medium", "sans-serif", weight)
        AuraFontOption.SANS_SMALLCAPS -> systemFamily("sans-serif-smallcaps", "sans-serif", weight)
        AuraFontOption.INTER_STYLE -> systemFamily("roboto", "sans-serif", weight)
        AuraFontOption.DM_SANS_STYLE -> systemFamily("samsungone", "sans-serif-light", weight)
        AuraFontOption.MANROPE_STYLE -> systemFamily("noto-sans", "sans-serif", weight)
        AuraFontOption.CUSTOM -> {
            val file = customPath?.let { File(it) }
            if (file != null && file.exists() && file.canRead()) {
                runCatching {
                    FontFamily(weights.map { w ->
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            Font(
                                file = file,
                                weight = w,
                                variationSettings = FontVariation.Settings(FontVariation.weight(w.weight))
                            )
                        } else {
                            Font(file = file, weight = w)
                        }
                    })
                }.getOrDefault(FontFamily.SansSerif)
            } else {
                FontFamily.SansSerif
            }
        }
    }

    private fun systemFamily(
        name: String,
        fallback: String = "sans-serif",
        weight: FontWeight = FontWeight.Normal
    ): FontFamily {
        val base = runCatching {
            android.graphics.Typeface.create(name, android.graphics.Typeface.NORMAL)
        }.getOrNull() ?: android.graphics.Typeface.create(fallback, android.graphics.Typeface.NORMAL)
        val weighted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching { android.graphics.Typeface.create(base, weight.weight, false) }.getOrDefault(base)
        } else {
            base
        }
        return FontFamily(weighted)
    }

    fun importCustomFont(context: Context, uri: Uri, slot: String): String? = runCatching {
        val dir = File(context.filesDir, "fonts").apply { mkdirs() }
        val target = File(dir, "custom_${slot}_${System.currentTimeMillis()}.ttf")
        context.contentResolver.openInputStream(uri)?.use { input ->
            target.outputStream().use { output -> input.copyTo(output) }
        } ?: return null
        if (target.length() > 0L) target.absolutePath else null
    }.getOrNull()
}
