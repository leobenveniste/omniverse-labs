package com.omniverselabs.aura_launcher.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val LocalAuraCornerRadius = compositionLocalOf { 20.dp }

enum class ThemePreference {
    SYSTEM, DARK, LIGHT
}

/**
 * Returns a theme-adaptive version of a ClockMinuteColorOption so pastel tones
 * stay vivid and readable on Light card backgrounds while remaining soft on Dark.
 */
fun adaptiveAccentColor(
    option: com.omniverselabs.aura_launcher.data.ClockMinuteColorOption,
    isLightSurface: Boolean,
    fallback: Color
): Color = when (option) {
    com.omniverselabs.aura_launcher.data.ClockMinuteColorOption.WALLPAPER_AUTO -> fallback
    com.omniverselabs.aura_launcher.data.ClockMinuteColorOption.LIVING_AUTO -> fallback
    com.omniverselabs.aura_launcher.data.ClockMinuteColorOption.CORAL ->
        if (isLightSurface) Color(0xFFC23B32) else Color(0xFFF79489)
    com.omniverselabs.aura_launcher.data.ClockMinuteColorOption.MINT ->
        if (isLightSurface) Color(0xFF1E7E45) else Color(0xFF9BE7B0)
    com.omniverselabs.aura_launcher.data.ClockMinuteColorOption.PERIWINKLE ->
        if (isLightSurface) Color(0xFF3949AB) else Color(0xFF99A9F7)
    com.omniverselabs.aura_launcher.data.ClockMinuteColorOption.AMBER ->
        if (isLightSurface) Color(0xFFAD6200) else Color(0xFFF7C86A)
    com.omniverselabs.aura_launcher.data.ClockMinuteColorOption.LAVENDER ->
        if (isLightSurface) Color(0xFF6A3FA0) else Color(0xFFB799F7)
    com.omniverselabs.aura_launcher.data.ClockMinuteColorOption.CYAN ->
        if (isLightSurface) Color(0xFF006D82) else Color(0xFF92DFF2)
    com.omniverselabs.aura_launcher.data.ClockMinuteColorOption.SKY ->
        if (isLightSurface) Color(0xFF1565C0) else Color(0xFF96BFFA)
    com.omniverselabs.aura_launcher.data.ClockMinuteColorOption.CREAM ->
        if (isLightSurface) Color(0xFF1D1B20) else Color(0xFFF6EFE8)
}

private val FallbackDarkColorScheme = darkColorScheme(
    primary = Color(0xFFD0BCFF),
    onPrimary = Color(0xFF381E72),
    primaryContainer = Color(0xFF4F378B),
    onPrimaryContainer = Color(0xFFEADDFF),
    secondary = Color(0xFFCCC2DC),
    onSecondary = Color(0xFF332D41),
    secondaryContainer = Color(0xFF2B2930),
    onSecondaryContainer = Color(0xFFE8DEF8),
    tertiary = Color(0xFFF2B8B5),
    background = Color(0xFF131217),
    onBackground = Color(0xFFE6E1E5),
    surface = Color(0xFF131217),
    onSurface = Color(0xFFE6E1E5),
    surfaceContainer = Color(0xFF211F26),
    surfaceContainerHigh = Color(0xFF2B2930),
    onSurfaceVariant = Color(0xFFCAC4D0)
)

private val FallbackLightColorScheme = lightColorScheme(
    primary = Color(0xFF6750A4),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEADDFF),
    onPrimaryContainer = Color(0xFF21005D),
    background = Color(0xFFFEF7FF),
    onBackground = Color(0xFF1D1B20),
    surface = Color(0xFFFEF7FF),
    onSurface = Color(0xFF1D1B20),
    surfaceContainer = Color(0xFFF3EDF7),
    surfaceContainerHigh = Color(0xFFECE6F0),
    onSurfaceVariant = Color(0xFF49454F)
)

/**
 * Neutral dark gray palette for Setup & Studio (no purple tint).
 */
object SetupPalette {
    val Background = Color(0xFF121214)
    val Surface = Color(0xFF1E1E22)
    val SurfaceVariant = Color(0xFF2A2A2F)
    val OnSurface = Color(0xFFF4F4F6)
    val OnSurfaceMuted = Color(0xFFA0A0A8)
    val Divider = Color(0xFF2E2E34)
    val Accent = Color(0xFFE4E4EA)
    val OnAccent = Color(0xFF121214)
    val GrantedBg = Color(0xFF1E3A28)
    val GrantedFg = Color(0xFF8CE8A4)
}

/**
 * Strict 3-weight, 4-size typography hierarchy.
 */
val AuraTypography = Typography(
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
fun AuraTheme(
    preference: ThemePreference = ThemePreference.SYSTEM,
    uiFontFamily: FontFamily = FontFamily.SansSerif,
    customSeedColor: Color? = null,
    darkSeedColor: Color? = null,
    lightSeedColor: Color? = null,
    cardCornerRadiusDp: Float = 20f,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val darkTheme = when (preference) {
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
        ThemePreference.DARK -> true
        ThemePreference.LIGHT -> false
    }

    val baseScheme: ColorScheme = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        if (darkTheme) FallbackDarkColorScheme else FallbackLightColorScheme
    }

    val activeSeedColor: Color? = if (darkTheme) {
        darkSeedColor ?: customSeedColor
    } else {
        lightSeedColor ?: customSeedColor
    }
    val colorScheme: ColorScheme = if (activeSeedColor != null) {
        val onAccent = if (darkTheme) Color(0xFF141218) else Color.White
        val container = activeSeedColor.copy(alpha = if (darkTheme) 0.30f else 0.22f)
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
            onPrimaryContainer = if (darkTheme) Color(0xFFF6F2FA) else Color(0xFF1A1622),
            secondaryContainer = baseScheme.secondaryContainer.copy(alpha = 0.92f).let {
                if (container.alpha > 0f) baseScheme.secondaryContainer else it
            }
        )
    } else {
        baseScheme
    }

    val themedTypography = AuraTypography.copy(
        displayLarge = AuraTypography.displayLarge.copy(fontFamily = uiFontFamily),
        displayMedium = AuraTypography.displayMedium.copy(fontFamily = uiFontFamily),
        displaySmall = AuraTypography.displaySmall.copy(fontFamily = uiFontFamily),
        headlineLarge = AuraTypography.headlineLarge.copy(fontFamily = uiFontFamily),
        headlineMedium = AuraTypography.headlineMedium.copy(fontFamily = uiFontFamily),
        headlineSmall = AuraTypography.headlineSmall.copy(fontFamily = uiFontFamily),
        titleLarge = AuraTypography.titleLarge.copy(fontFamily = uiFontFamily),
        titleMedium = AuraTypography.titleMedium.copy(fontFamily = uiFontFamily),
        titleSmall = AuraTypography.titleSmall.copy(fontFamily = uiFontFamily),
        bodyLarge = AuraTypography.bodyLarge.copy(fontFamily = uiFontFamily),
        bodyMedium = AuraTypography.bodyMedium.copy(fontFamily = uiFontFamily),
        bodySmall = AuraTypography.bodySmall.copy(fontFamily = uiFontFamily),
        labelLarge = AuraTypography.labelLarge.copy(fontFamily = uiFontFamily),
        labelMedium = AuraTypography.labelMedium.copy(fontFamily = uiFontFamily),
        labelSmall = AuraTypography.labelSmall.copy(fontFamily = uiFontFamily)
    )

    CompositionLocalProvider(LocalAuraCornerRadius provides cardCornerRadiusDp.coerceIn(8f, 28f).dp) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = themedTypography,
            content = content
        )
    }
}
