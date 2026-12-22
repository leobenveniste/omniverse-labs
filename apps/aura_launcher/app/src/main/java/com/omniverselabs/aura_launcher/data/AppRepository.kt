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
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Work
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext

enum class AppCategory(
    val displayName: String,
    val icon: ImageVector,
    val badgeColor: Color,
    val iconKey: String
) {
    SOCIAL("Social", Icons.Rounded.ChatBubble, Color(0xFFF28B72), "chat"),
    GAMES("Games", Icons.Rounded.SportsEsports, Color(0xFF8C82F6), "games"),
    MEDIA("Media & Audio", Icons.Rounded.PlayArrow, Color(0xFF5DD39E), "media"),
    BANKING("Banking", Icons.Rounded.AccountBalance, Color(0xFF4ADE80), "bank"),
    ZONECTA("Zonecta", Icons.Rounded.Hub, Color(0xFFFB923C), "hub"),
    WORK("Work", Icons.Rounded.Work, Color(0xFFF2B84B), "work"),
    SHOPPING("Shopping", Icons.Rounded.ShoppingBag, Color(0xFFF472B6), "shop"),
    SMART_HOME("Smart Home", Icons.Rounded.Home, Color(0xFF38BDF8), "home"),
    PRODUCTIVITY("Productivity", Icons.Rounded.Folder, Color(0xFFA78BFA), "folder"),
    TRAVEL("Travel & Maps", Icons.Rounded.Map, Color(0xFF63B3ED), "map"),
    UTILITIES("Utilities", Icons.Rounded.Apps, Color(0xFF5CC8D7), "apps");

    fun toCategoryConfig(): CategoryConfig = CategoryConfig(
        id = name,
        name = displayName,
        iconKey = iconKey,
        colorArgb = badgeColor.value.toLong(),
        isBuiltIn = true
    )
}

data class CategoryConfig(
    val id: String,
    val name: String,
    val iconKey: String,
    val colorArgb: Long,
    val isBuiltIn: Boolean = false
)

object CategoryIconRegistry {
    val options: List<Pair<String, ImageVector>> = listOf(
        "apps" to Icons.Rounded.Apps,
        "chat" to Icons.Rounded.ChatBubble,
        "games" to Icons.Rounded.SportsEsports,
        "media" to Icons.Rounded.PlayArrow,
        "bank" to Icons.Rounded.AccountBalance,
        "hub" to Icons.Rounded.Hub,
        "work" to Icons.Rounded.Work,
        "shop" to Icons.Rounded.ShoppingBag,
        "home" to Icons.Rounded.Home,
        "folder" to Icons.Rounded.Folder,
        "map" to Icons.Rounded.Map,
        "code" to Icons.Rounded.Code,
        "build" to Icons.Rounded.Build,
        "star" to Icons.Rounded.Star,
        "heart" to Icons.Rounded.Favorite,
        "school" to Icons.Rounded.School,
        "fitness" to Icons.Rounded.FitnessCenter,
        "sparkle" to Icons.Rounded.AutoAwesome,
        "bookmark" to Icons.Rounded.Bookmark
    )

    val colorChoices: List<Long> = listOf(
        0xFFF28B72L,
        0xFF8C82F6L,
        0xFF5DD39EL,
        0xFF4ADE80L,
        0xFFFB923CL,
        0xFFF2B84BL,
        0xFFF472B6L,
        0xFF38BDF8L,
        0xFFA78BFAL,
        0xFF5CC8D7L
    )

    fun iconFor(key: String): ImageVector =
        options.firstOrNull { it.first == key }?.second ?: Icons.Rounded.Apps

    fun colorFromArgb(argb: Long): Color {
        val normalized = if (argb in 0..0xFFFFFFFFL) argb else (argb ushr 32)
        return Color(normalized.toInt())
    }
}

data class AppEntry(
    val packageName: String,
    val activityName: String,
    val label: String,
    val category: AppCategory,
    val iconBitmap: ImageBitmap?,
    val packIconBitmap: ImageBitmap? = null,
    val fallbackPastel: Color
)

class AppRepository(private val context: Context) {
    private val pm: PackageManager = context.packageManager

    @Volatile
    private var cachedApps: List<AppEntry>? = null

    @Volatile
    private var cachedIconPackPkg: String? = null

    fun invalidateCache() {
        cachedApps = null
    }

    /** Fast (<2ms) package-name check so onResume detects apps added/uninstalled while stopped. */
    fun hasPackageSetChanged(): Boolean {
        val existing = cachedApps ?: return true
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }
        val selfPkg = context.packageName
        val currentSet = resolved.asSequence()
            .map { it.activityInfo.packageName }
            .filter { it != selfPkg }
            .toSet()
        val cachedSet = existing.asSequence().map { it.packageName }.toSet()
        return currentSet != cachedSet
    }

    suspend fun loadAllApps(
        iconPackManager: IconPackManager? = null,
        selectedIconPackPkg: String? = null,
        forceReload: Boolean = false
    ): List<AppEntry> = withContext(Dispatchers.IO) {
        if (!forceReload) {
            val existing = cachedApps
            if (existing != null && cachedIconPackPkg == selectedIconPackPkg) {
                return@withContext existing
            }
        }
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }

        val selfPkg = context.packageName
        val filtered = resolved
            .filter { it.activityInfo.packageName != selfPkg }
            .distinctBy { it.activityInfo.packageName }

        val loaded = coroutineScope {
            filtered.chunked(16).map { chunk ->
                async(Dispatchers.IO) {
                    chunk.map { info ->
                        val pkg = info.activityInfo.packageName
                        val act = info.activityInfo.name
                        val label = info.loadLabel(pm).toString()
                        val appInfo = info.activityInfo.applicationInfo
                        val category = classifyApp(pkg, appInfo)
                        val drawable = runCatching { info.loadIcon(pm) }.getOrNull()
                        val bitmap = drawable?.let { drawableToBitmap(it, 128) }
                        val packBitmap = if (!selectedIconPackPkg.isNullOrBlank() && iconPackManager != null) {
                            iconPackManager.loadIconForPackage(selectedIconPackPkg, pkg, act)
                        } else null
                        AppEntry(
                            packageName = pkg,
                            activityName = act,
                            label = label,
                            category = category,
                            iconBitmap = bitmap?.asImageBitmap(),
                            packIconBitmap = packBitmap,
                            fallbackPastel = pastelFromPackage(pkg)
                        )
                    }
                }
            }.awaitAll().flatten()
        }.sortedBy { it.label.lowercase() }

        cachedIconPackPkg = selectedIconPackPkg
        cachedApps = loaded
        loaded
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

    fun uninstallApp(packageName: String) {
        val intent = Intent(Intent.ACTION_DELETE).apply {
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
                lower.contains("zoho") -> AppCategory.ZONECTA

                lower.contains("mercadopago") || lower.contains("uala") ||
                    lower.contains("brubank") || lower.contains("galicia") ||
                    lower.contains("santander") || lower.contains("bbva") ||
                    lower.contains("hsbc") || lower.contains("nacion") ||
                    lower.contains("provincia") || lower.contains("lemon") ||
                    lower.contains("belo") || lower.contains("paypal") ||
                    lower.contains("wise") || lower.contains("revolut") ||
                    lower.contains("naranja") || lower.contains("modo") ||
                    lower.contains("banc") || lower.contains("bank") ||
                    lower.contains("wallet") || lower.contains("binance") ||
                    lower.contains("coinbase") || lower.contains("personalpay") ||
                    lower.contains("prex") -> AppCategory.BANKING

                lower.contains("antigravity") || lower.contains("playconsole") ||
                    lower.contains("dmagent") || lower.contains("omniverselabs") ||
                    lower.contains("omniverse") || lower.contains("slack") ||
                    lower.contains("teams") || lower.contains("jira") ||
                    lower.contains("notion") || lower.contains("github") ||
                    lower.contains("gitlab") || lower.contains("figma") ||
                    lower.contains("trello") || lower.contains("asana") -> AppCategory.WORK

                lower.contains("mercadolibre") || lower.contains("amazon") ||
                    lower.contains("aliexpress") || lower.contains("shein") ||
                    lower.contains("temu") || lower.contains("rappi") ||
                    lower.contains("pedidosya") || lower.contains("shopify") ||
                    lower.contains("ebay") || lower.contains("tiendamia") -> AppCategory.SHOPPING

                lower.contains("chromecast") || lower.contains("alexa") ||
                    lower.contains("smartthings") || lower.contains("tuya") ||
                    lower.contains("smartlife") || lower.contains("tapo") ||
                    lower.contains("kasa") || lower.contains("hue") ||
                    lower.contains("mihome") || lower.contains("smarthome") ||
                    lower.contains("wiz") || lower.contains("sonoff") ||
                    lower.contains("ewelink") || lower.contains("homeassistant") -> AppCategory.SMART_HOME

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
