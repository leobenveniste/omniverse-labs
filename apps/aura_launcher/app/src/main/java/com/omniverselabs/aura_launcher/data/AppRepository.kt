package com.omniverselabs.aura_launcher.data

import android.app.ActivityOptions
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.view.View
import androidx.compose.ui.geometry.Rect
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class AppCategory(
    val displayName: String,
    val icon: ImageVector,
    val badgeColor: Color
) {
    SOCIAL("Social", Icons.Rounded.ChatBubble, Color(0xFFF28B72)),
    GAMES("Games", Icons.Rounded.SportsEsports, Color(0xFF8C82F6)),
    MEDIA("Media & Audio", Icons.Rounded.PlayArrow, Color(0xFF5DD39E)),
    PRODUCTIVITY("Productivity", Icons.Rounded.Work, Color(0xFFF2B84B)),
    TRAVEL("Travel & Maps", Icons.Rounded.Map, Color(0xFF63B3ED)),
    UTILITIES("Utilities", Icons.Rounded.Apps, Color(0xFF5CC8D7))
}

data class AppEntry(
    val packageName: String,
    val label: String,
    val category: AppCategory,
    val iconBitmap: ImageBitmap?,
    val fallbackPastel: Color
)

class AppRepository(private val context: Context) {
    private val pm: PackageManager = context.packageManager

    suspend fun loadAllApps(): List<AppEntry> = withContext(Dispatchers.IO) {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }

        val selfPkg = context.packageName
        resolved
            .filter { it.activityInfo.packageName != selfPkg }
            .distinctBy { it.activityInfo.packageName }
            .map { info ->
                val pkg = info.activityInfo.packageName
                val label = info.loadLabel(pm).toString()
                val appInfo = info.activityInfo.applicationInfo
                val category = classifyApp(pkg, appInfo)
                val drawable = runCatching { info.loadIcon(pm) }.getOrNull()
                val bitmap = drawable?.let { drawableToBitmap(it, 128) }
                AppEntry(
                    packageName = pkg,
                    label = label,
                    category = category,
                    iconBitmap = bitmap?.asImageBitmap(),
                    fallbackPastel = pastelFromPackage(pkg)
                )
            }
            .sortedBy { it.label.lowercase() }
    }

    fun launchApp(
        packageName: String,
        sourceBounds: Rect? = null,
        anchorView: View? = null
    ): Boolean {
        val launchIntent = pm.getLaunchIntentForPackage(packageName) ?: return false
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val bundle = if (sourceBounds != null && anchorView != null) {
            runCatching {
                ActivityOptions.makeClipRevealAnimation(
                    anchorView,
                    sourceBounds.left.toInt(),
                    sourceBounds.top.toInt(),
                    sourceBounds.width.toInt().coerceAtLeast(1),
                    sourceBounds.height.toInt().coerceAtLeast(1)
                ).toBundle()
            }.getOrNull()
        } else null

        runCatching {
            if (bundle != null) context.startActivity(launchIntent, bundle)
            else context.startActivity(launchIntent)
        }
        return true
    }

    fun launchGoogleSearch() {
        val googlePkg = "com.google.android.googlequicksearchbox"
        if (!launchApp(googlePkg)) {
            val intent = Intent(Intent.ACTION_WEB_SEARCH).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(intent) }
        }
    }

    fun launchGemini() {
        val geminiPkgs = listOf(
            "com.google.android.apps.bard",
            "com.google.android.googlequicksearchbox"
        )
        for (pkg in geminiPkgs) {
            if (launchApp(pkg)) return
        }
        val web = Intent(Intent.ACTION_VIEW, Uri.parse("https://gemini.google.com"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(web) }
    }

    fun launchMercadoPagoQr() {
        val qrIntent = Intent(Intent.ACTION_VIEW, Uri.parse("mercadopago://qr_scanner"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val launched = runCatching {
            context.startActivity(qrIntent)
            true
        }.getOrDefault(false)

        if (!launched) {
            launchApp("com.mercadopago.wallet")
        }
    }

    fun openAppInfo(packageName: String) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    companion object {
        private val PASTEL_PALETTE = listOf(
            Color(0xFF9BE7B0),
            Color(0xFFF79489),
            Color(0xFF96BFFA),
            Color(0xFFFBE6C6),
            Color(0xFFB799F7),
            Color(0xFF92DFF2),
            Color(0xFF83D4C8),
            Color(0xFFF2889E)
        )

        fun pastelFromPackage(packageName: String): Color {
            val idx = kotlin.math.abs(packageName.hashCode()) % PASTEL_PALETTE.size
            return PASTEL_PALETTE[idx]
        }

        fun classifyApp(packageName: String, appInfo: ApplicationInfo?): AppCategory {
            val lower = packageName.lowercase()
            return when {
                lower.contains("whatsapp") || lower.contains("instagram") ||
                    lower.contains("telegram") || lower.contains("discord") ||
                    lower.contains("facebook") || lower.contains("threads") ||
                    lower.contains("twitter") || lower.contains("snapchat") -> AppCategory.SOCIAL

                lower.contains("marvel") || lower.contains("snap") ||
                    lower.contains("netmarble") || lower.contains("mheros") ||
                    lower.contains("game") || lower.contains("duolingo") ||
                    lower.contains("pokemon") || lower.contains("niantic") -> AppCategory.GAMES

                lower.contains("maps") || lower.contains("uber") ||
                    lower.contains("cabify") || lower.contains("waze") ||
                    lower.contains("airbnb") -> AppCategory.TRAVEL

                lower.contains("spotify") || lower.contains("youtube") ||
                    lower.contains("music") || lower.contains("netflix") ||
                    lower.contains("photos") || lower.contains("gallery") -> AppCategory.MEDIA

                appInfo != null -> when (appInfo.category) {
                    ApplicationInfo.CATEGORY_GAME -> AppCategory.GAMES
                    ApplicationInfo.CATEGORY_SOCIAL -> AppCategory.SOCIAL
                    ApplicationInfo.CATEGORY_AUDIO, ApplicationInfo.CATEGORY_VIDEO, ApplicationInfo.CATEGORY_IMAGE -> AppCategory.MEDIA
                    ApplicationInfo.CATEGORY_MAPS -> AppCategory.TRAVEL
                    ApplicationInfo.CATEGORY_PRODUCTIVITY -> AppCategory.PRODUCTIVITY
                    else -> AppCategory.UTILITIES
                }

                else -> AppCategory.UTILITIES
            }
        }

        private fun drawableToBitmap(drawable: Drawable, sizePx: Int): Bitmap {
            if (drawable is BitmapDrawable && drawable.bitmap != null) {
                return drawable.bitmap
            }
            val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            drawable.setBounds(0, 0, canvas.width, canvas.height)
            drawable.draw(canvas)
            return bitmap
        }
    }
}
