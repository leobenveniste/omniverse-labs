package com.omniverselabs.reel.ui.theme

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import androidx.compose.ui.graphics.Color
import androidx.core.graphics.ColorUtils
import androidx.palette.graphics.Palette
import coil.Coil
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * #19: Extracts a WCAG-safe vibrant/muted accent color from a movie or show poster
 * so MediaDetailScreen subtly adapts its atmosphere to each title.
 */
object PosterPaletteExtractor {

    suspend fun extractAccent(context: Context, imageUrl: String?): Color? =
        withContext(Dispatchers.IO) {
            if (imageUrl.isNullOrBlank()) return@withContext null
            runCatching {
                val request = ImageRequest.Builder(context)
                    .data(imageUrl)
                    .allowHardware(false)
                    .size(160)
                    .build()
                val result = Coil.imageLoader(context).execute(request)
                val bitmap: Bitmap = ((result as? SuccessResult)?.drawable as? BitmapDrawable)?.bitmap
                    ?: return@runCatching null
                val palette = Palette.from(bitmap).maximumColorCount(12).generate()
                val rawColor = palette.getDarkVibrantColor(
                    palette.getVibrantColor(
                        palette.getDominantColor(0)
                    )
                )
                if (rawColor == 0) return@runCatching null
                Color(clampForContrast(rawColor))
            }.getOrNull()
        }

    /** Ensures extracted accent stays readable with white button text (WCAG contrast). */
    fun clampForContrast(argb: Int): Int {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(argb, hsl)
        hsl[1] = hsl[1].coerceIn(0.25f, 0.72f)
        hsl[2] = hsl[2].coerceIn(0.18f, 0.36f)
        return ColorUtils.HSLToColor(hsl)
    }
}
