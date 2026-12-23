package com.omniverselabs.aura_launcher.data

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import com.omniverselabs.aura_launcher.BuildConfig
import com.omniverselabs.aura_launcher.ui.theme.ThemePreference

/**
 * Strictly read-only ContentProvider exposing Nimble Launcher's non-sensitive visual theme tokens
 * so sibling Omniverse Labs apps (like Reel) can dynamically mirror the user's active theme,
 * accent colors, corner radius, shadow elevation, and typography in real time.
 *
 * No personal data, app lists, calendar, smart home, or health data is ever exposed here.
 */
class NimbleThemeProvider : ContentProvider() {

    companion object {
        val AUTHORITY: String = "${BuildConfig.APPLICATION_ID}.theme"
        val TOKENS_URI: Uri = Uri.parse("content://$AUTHORITY/tokens")

        const val COL_THEME_PREFERENCE = "theme_preference"
        const val COL_CUSTOM_SEED_ARGB = "custom_seed_accent_argb"
        const val COL_DARK_ACCENT_ARGB = "dark_accent_argb"
        const val COL_LIGHT_ACCENT_ARGB = "light_accent_argb"
        const val COL_CARD_CORNER_RADIUS_DP = "card_corner_radius_dp"
        const val COL_CARD_SHADOW_LEVEL = "card_shadow_level"
        const val COL_UI_FONT = "ui_font"
        const val COL_DISPLAY_FONT = "display_font"
        const val COL_UPDATED_AT = "updated_at"

        private val COLUMNS = arrayOf(
            COL_THEME_PREFERENCE,
            COL_CUSTOM_SEED_ARGB,
            COL_DARK_ACCENT_ARGB,
            COL_LIGHT_ACCENT_ARGB,
            COL_CARD_CORNER_RADIUS_DP,
            COL_CARD_SHADOW_LEVEL,
            COL_UI_FONT,
            COL_DISPLAY_FONT,
            COL_UPDATED_AT
        )

        fun notifyChanged(context: Context) {
            runCatching {
                context.contentResolver.notifyChange(TOKENS_URI, null)
            }
        }
    }

    override fun onCreate(): Boolean = true

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?
    ): Cursor {
        val cursor = MatrixCursor(COLUMNS)
        val ctx = context ?: return cursor
        return try {
            val prefs = ctx.getSharedPreferences("aura_launcher_prefs", Context.MODE_PRIVATE)

            val themePref = ThemePreference.entries.getOrElse(
                prefs.getInt("theme_pref", ThemePreference.SYSTEM.ordinal)
            ) { ThemePreference.SYSTEM }

            val customSeed: Any? = if (prefs.contains("custom_seed_accent_argb")) {
                prefs.getInt("custom_seed_accent_argb", 0)
            } else null

            val darkAccent: Any? = if (prefs.contains("dark_accent_argb")) {
                prefs.getInt("dark_accent_argb", 0)
            } else null

            val lightAccent: Any? = if (prefs.contains("light_accent_argb")) {
                prefs.getInt("light_accent_argb", 0)
            } else null

            val cornerRadius = prefs.getFloat("card_corner_radius_dp", 20f).coerceIn(8f, 28f)
            val shadowLevel = CardShadowLevel.entries.getOrElse(
                prefs.getInt("card_shadow_level", CardShadowLevel.NONE.ordinal)
            ) { CardShadowLevel.NONE }

            val uiFont = AuraFontOption.entries.getOrElse(
                prefs.getInt("ui_font", AuraFontOption.COMMISSIONER.ordinal)
            ) { AuraFontOption.COMMISSIONER }

            val displayFont = AuraFontOption.entries.getOrElse(
                prefs.getInt("clock_font", AuraFontOption.RED_HAT_TEXT.ordinal)
            ) { AuraFontOption.RED_HAT_TEXT }

            cursor.addRow(
                arrayOf(
                    themePref.name,
                    customSeed,
                    darkAccent,
                    lightAccent,
                    cornerRadius,
                    shadowLevel.name,
                    uiFont.name,
                    displayFont.name,
                    System.currentTimeMillis()
                )
            )
            cursor.setNotificationUri(ctx.contentResolver, TOKENS_URI)
            cursor
        } catch (_: Throwable) {
            cursor
        }
    }

    override fun getType(uri: Uri): String = "vnd.android.cursor.item/vnd.$AUTHORITY.tokens"

    override fun insert(uri: Uri, values: ContentValues?): Uri? =
        throw UnsupportedOperationException("NimbleThemeProvider is read-only")

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int =
        throw UnsupportedOperationException("NimbleThemeProvider is read-only")

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?
    ): Int = throw UnsupportedOperationException("NimbleThemeProvider is read-only")
}
