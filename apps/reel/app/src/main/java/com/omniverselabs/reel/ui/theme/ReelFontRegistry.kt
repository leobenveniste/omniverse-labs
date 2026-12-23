package com.omniverselabs.reel.ui.theme

import android.os.Build
import androidx.annotation.FontRes
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.omniverselabs.reel.R

object ReelFontRegistry {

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

    val redHatText: FontFamily by lazy { variableFontFamily(R.font.red_hat_text_variable) }
    val commissioner: FontFamily by lazy { variableFontFamily(R.font.commissioner_variable) }
    val sourceCodePro: FontFamily by lazy { variableFontFamily(R.font.source_code_pro_variable) }
    val geist: FontFamily by lazy { variableFontFamily(R.font.geist_variable) }
    val satoshi: FontFamily by lazy { variableFontFamily(R.font.satoshi_variable) }
    val clashDisplay: FontFamily by lazy { variableFontFamily(R.font.clash_display_variable) }
    val chillax: FontFamily by lazy { variableFontFamily(R.font.chillax_variable) }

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

    /** Maps Nimble Launcher's AuraFontOption enum name to our bundled FontFamily. */
    fun resolveByName(name: String?, fallback: FontFamily = commissioner): FontFamily = when (name) {
        "RED_HAT_TEXT" -> redHatText
        "COMMISSIONER" -> commissioner
        "SOURCE_CODE_PRO" -> sourceCodePro
        "GEIST" -> geist
        "SATOSHI" -> satoshi
        "CLASH_DISPLAY" -> clashDisplay
        "CHILLAX" -> chillax
        "SYSTEM_SANS" -> FontFamily.SansSerif
        "SYSTEM_SERIF" -> FontFamily.Serif
        "SYSTEM_MONO" -> FontFamily.Monospace
        "SYSTEM_CURSIVE" -> FontFamily.Cursive
        else -> fallback
    }
}
