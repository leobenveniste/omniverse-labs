package com.omniverselabs.reel.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val LocalReelCornerRadius = compositionLocalOf { 20.dp }
val LocalReelCardShadowElevation = compositionLocalOf { 0.dp }
val LocalReelMetricsFontFamily = compositionLocalOf<FontFamily> { FontFamily.Monospace }

@Composable
fun Modifier.reelCardShadow(shape: Shape): Modifier {
    val elevation: Dp = LocalReelCardShadowElevation.current
    if (elevation <= 0.dp) return this
    val shadowColor = Color(0xFF000000)
    return this.shadow(
        elevation = elevation,
        shape = shape,
        clip = false,
        ambientColor = shadowColor,
        spotColor = shadowColor
    )
}

enum class ThemePreference(val label: String) {
    SYSTEM("System"),
    DARK("Dark"),
    LIGHT("Light")
}

/**
 * Stitch-aligned Reel palette tokens (Forest Green + Soft Mint + Terracotta),
 * with live overrides from Nimble Launcher when synced.
 */
object NimblePalette {
    val ForestPrimary = Color(0xFF004632)
    val ForestPrimaryMid = Color(0xFF215E48)
    val SoftMint = Color(0xFF98D5B9)
    val Terracotta = Color(0xFFE07A5F)
    val IconSageBg = Color(0xFFDBE5DE)

    val LightSurface = Color(0xFFFFFFFF)
    val LightContainer = Color(0xFFF3F6F4)
    val LightContainerHigh = Color(0xFFEBF0EC)
    val LightBorder = Color(0xFFD5DDD8)
    val LightInk = Color(0xFF141C18)
    val LightInkMuted = Color(0xFF56635C)

    val DarkSurface = Color(0xFF111614)
    val DarkContainer = Color(0xFF19211D)
    val DarkContainerHigh = Color(0xFF222C27)
    val DarkInk = Color(0xFFEDF2EF)
    val DarkInkMuted = Color(0xFFA0B0A7)
}

private val NimbleDarkColorScheme = darkColorScheme(
    primary = NimblePalette.SoftMint,
    onPrimary = Color(0xFF003223),
    primaryContainer = NimblePalette.ForestPrimary,
    onPrimaryContainer = Color(0xFFD0F0E0),
    secondary = NimblePalette.Terracotta,
    onSecondary = Color(0xFF3E1408),
    secondaryContainer = Color(0xFF5A2A1C),
    onSecondaryContainer = Color(0xFFFFDBD1),
    tertiary = NimblePalette.Terracotta,
    onTertiary = Color(0xFF3E1408),
    background = NimblePalette.DarkSurface,
    onBackground = NimblePalette.DarkInk,
    surface = NimblePalette.DarkSurface,
    onSurface = NimblePalette.DarkInk,
    surfaceContainer = NimblePalette.DarkContainer,
    surfaceContainerHigh = NimblePalette.DarkContainerHigh,
    surfaceContainerHighest = Color(0xFF2C3832),
    onSurfaceVariant = NimblePalette.DarkInkMuted,
    outline = Color(0xFF3A4841)
)

private val NimbleLightColorScheme = lightColorScheme(
    primary = NimblePalette.ForestPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6EDE1),
    onPrimaryContainer = NimblePalette.ForestPrimary,
    secondary = NimblePalette.Terracotta,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFBE5DF),
    onSecondaryContainer = Color(0xFF5A2416),
    tertiary = NimblePalette.Terracotta,
    onTertiary = Color.White,
    background = NimblePalette.LightSurface,
    onBackground = NimblePalette.LightInk,
    surface = NimblePalette.LightSurface,
    onSurface = NimblePalette.LightInk,
    surfaceContainer = NimblePalette.LightContainer,
    surfaceContainerHigh = NimblePalette.LightContainer,
    surfaceContainerHighest = NimblePalette.LightContainerHigh,
    onSurfaceVariant = NimblePalette.LightInkMuted,
    outline = NimblePalette.LightBorder
)

/**
 * Strict 3-weight, 4-size typography hierarchy aligned with Nimble Launcher.
 */
val ReelTypography = Typography(
    displayLarge = TextStyle(
        fontSize = 36.sp,
        lineHeight = 40.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-1).sp
    ),
    titleMedium = TextStyle(
        fontSize = 18.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.SemiBold
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Medium
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Normal
    )
)

@Composable
fun ReelTheme(
    syncWithNimble: Boolean = true,
    nimbleTokens: NimbleThemeTokens? = null,
    localPreference: ThemePreference = ThemePreference.SYSTEM,
    content: @Composable () -> Unit
) {
    val activeTokens = if (syncWithNimble) nimbleTokens else null
    val effectivePreference = activeTokens?.themePreference ?: localPreference

    val darkTheme = when (effectivePreference) {
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
        ThemePreference.DARK -> true
        ThemePreference.LIGHT -> false
    }

    val baseScheme: ColorScheme = if (darkTheme) NimbleDarkColorScheme else NimbleLightColorScheme

    val customSeed = activeTokens?.customSeedAccentArgb?.let { Color(it) }
    val darkSeed = activeTokens?.darkAccentArgb?.let { Color(it) }
    val lightSeed = activeTokens?.lightAccentArgb?.let { Color(it) }
    val activeSeedColor: Color? = if (darkTheme) darkSeed ?: customSeed else lightSeed ?: customSeed

    val colorScheme: ColorScheme = if (activeSeedColor != null) {
        val onAccent = if (darkTheme) Color(0xFF18120F) else Color.White
        baseScheme.copy(
            primary = activeSeedColor,
            onPrimary = onAccent,
            primaryContainer = if (darkTheme) Color(
                red = (activeSeedColor.red * 0.42f).coerceIn(0f, 1f),
                green = (activeSeedColor.green * 0.42f).coerceIn(0f, 1f),
                blue = (activeSeedColor.blue * 0.42f).coerceIn(0f, 1f)
            ) else Color(
                red = (activeSeedColor.red * 0.25f + 0.75f).coerceIn(0f, 1f),
                green = (activeSeedColor.green * 0.25f + 0.75f).coerceIn(0f, 1f),
                blue = (activeSeedColor.blue * 0.25f + 0.75f).coerceIn(0f, 1f)
            ),
            onPrimaryContainer = if (darkTheme) Color(0xFFF3E3DA) else Color(0xFF201A17)
        )
    } else {
        baseScheme
    }

    val uiFontFamily = ReelFontRegistry.resolveByName(activeTokens?.uiFontName, ReelFontRegistry.commissioner)
    val displayFontFamily = ReelFontRegistry.resolveByName(activeTokens?.displayFontName, ReelFontRegistry.redHatText)

    val themedTypography = ReelTypography.copy(
        displayLarge = ReelTypography.displayLarge.copy(fontFamily = displayFontFamily),
        titleMedium = ReelTypography.titleMedium.copy(fontFamily = displayFontFamily),
        bodyMedium = ReelTypography.bodyMedium.copy(fontFamily = uiFontFamily),
        labelMedium = ReelTypography.labelMedium.copy(fontFamily = uiFontFamily)
    )

    val cornerRadiusDp = activeTokens?.cardCornerRadiusDp?.coerceIn(8f, 28f) ?: 20f
    val shadowDp = activeTokens?.cardShadowElevationDp?.coerceIn(0f, 18f) ?: 0f

    CompositionLocalProvider(
        LocalReelCornerRadius provides cornerRadiusDp.dp,
        LocalReelCardShadowElevation provides shadowDp.dp,
        LocalReelMetricsFontFamily provides ReelFontRegistry.sourceCodePro
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = themedTypography,
            content = content
        )
    }
}
