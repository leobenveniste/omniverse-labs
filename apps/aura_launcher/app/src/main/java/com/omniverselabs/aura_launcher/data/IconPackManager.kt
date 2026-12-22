package com.omniverselabs.aura_launcher.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.res.ResourcesCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.InputStream
import java.util.concurrent.ConcurrentHashMap

data class IconPackInfo(
    val packageName: String,
    val label: String
)

/**
 * Loads installed Android launcher icon packs (e.g., Minimal O: com.jndapp.minimal.o.iconpack)
 * by parsing appfilter.xml and resolving drawable resources.
 */
class IconPackManager(private val context: Context) {
    private val pm: PackageManager = context.packageManager
    private val filterCache = ConcurrentHashMap<String, Map<String, String>>()
    private val bitmapCache = ConcurrentHashMap<String, ImageBitmap>()

    suspend fun getInstalledIconPacks(): List<IconPackInfo> = withContext(Dispatchers.IO) {
        val actions = listOf(
            "org.adw.launcher.THEMES",
            "com.novalauncher.THEME",
            "com.anddoes.launcher.THEME"
        )
        val found = mutableMapOf<String, IconPackInfo>()
        for (action in actions) {
            val intent = Intent(action)
            val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(intent, 0)
            }
            for (info in resolved) {
                val pkg = info.activityInfo.packageName
                if (!found.containsKey(pkg)) {
                    found[pkg] = IconPackInfo(pkg, info.loadLabel(pm).toString())
                }
            }
        }
        found.values.sortedBy { it.label.lowercase() }
    }

    fun clearBitmapCache() {
        bitmapCache.clear()
    }

    suspend fun loadIconForPackage(
        iconPackPkg: String,
        targetPackage: String,
        targetActivity: String? = null
    ): ImageBitmap? = withContext(Dispatchers.IO) {
        val cacheKey = "$iconPackPkg|$targetPackage|$targetActivity"
        bitmapCache[cacheKey]?.let { return@withContext it }

        val res = runCatching { pm.getResourcesForApplication(iconPackPkg) }.getOrNull()
            ?: return@withContext null
        val map = getAppFilterMap(iconPackPkg, res)
        val drawableName = lookupDrawableName(map, targetPackage, targetActivity)

        var resId = if (drawableName != null) {
            res.getIdentifier(drawableName, "drawable", iconPackPkg)
        } else 0

        // Fallback: try common normalized names (e.g. marvel_snap, snap)
        if (resId == 0) {
            val candidates = buildList {
                if (targetPackage.contains("snap", ignoreCase = true)) {
                    add("marvel_snap")
                    add("marvelsnap")
                    add("com_nvsgames_snap")
                    add("com_seconddinner_snap")
                    add("snap")
                }
                add(targetPackage.replace('.', '_').lowercase())
                add(targetPackage.substringAfterLast('.').lowercase())
            }
            for (name in candidates) {
                val id = res.getIdentifier(name, "drawable", iconPackPkg)
                if (id != 0) {
                    resId = id
                    break
                }
            }
        }
        if (resId == 0) return@withContext null

        val drawable = runCatching { ResourcesCompat.getDrawable(res, resId, null) }.getOrNull()
            ?: return@withContext null
        val bmp = drawableToBitmap(drawable, 144).asImageBitmap()
        bitmapCache[cacheKey] = bmp
        bmp
    }

    private fun getAppFilterMap(iconPackPkg: String, res: Resources): Map<String, String> {
        filterCache[iconPackPkg]?.let { return it }

        val parsed = mutableMapOf<String, String>()
        // 1. Try res/xml/appfilter.xml
        val xmlId = res.getIdentifier("appfilter", "xml", iconPackPkg)
        if (xmlId != 0) {
            runCatching {
                res.getXml(xmlId).use { parser ->
                    parseAppFilterXml(parser, parsed)
                }
            }
        }
        // 2. Try res/raw/appfilter.xml
        if (parsed.isEmpty()) {
            val rawId = res.getIdentifier("appfilter", "raw", iconPackPkg)
            if (rawId != 0) {
                runCatching {
                    res.openRawResource(rawId).use { stream ->
                        parseAppFilterStream(stream, parsed)
                    }
                }
            }
        }
        // 3. Fallback to assets/appfilter.xml
        if (parsed.isEmpty()) {
            runCatching {
                res.assets.open("appfilter.xml").use { stream ->
                    parseAppFilterStream(stream, parsed)
                }
            }
        }
        filterCache[iconPackPkg] = parsed
        return parsed
    }

    private fun parseAppFilterStream(stream: InputStream, out: MutableMap<String, String>) {
        val factory = XmlPullParserFactory.newInstance()
        val parser = factory.newPullParser()
        parser.setInput(stream, "UTF-8")
        parseAppFilterXml(parser, out)
    }

    companion object {
        fun parseAppFilterXml(parser: XmlPullParser, out: MutableMap<String, String>) {
            var eventType = parser.eventType
            while (eventType != XmlPullParser.END_DOCUMENT) {
                if (eventType == XmlPullParser.START_TAG && parser.name == "item") {
                    val component = parser.getAttributeValue(null, "component")
                    val drawable = parser.getAttributeValue(null, "drawable")
                    if (!component.isNullOrBlank() && !drawable.isNullOrBlank()) {
                        val cleaned = extractComponentKey(component)
                        val cleanDrawable = drawable.removePrefix("@drawable/").trim()
                        if (cleaned != null && cleanDrawable.isNotEmpty()) {
                            out[cleaned] = cleanDrawable
                            val pkgOnly = cleaned.substringBefore('/')
                            out.putIfAbsent(pkgOnly, cleanDrawable)
                        }
                    }
                }
                eventType = parser.next()
            }
        }

        fun extractComponentKey(componentAttr: String): String? {
            val start = componentAttr.indexOf('{')
            val end = componentAttr.indexOf('}')
            return if (start != -1 && end > start) {
                componentAttr.substring(start + 1, end).trim().lowercase()
            } else null
        }

        fun lookupDrawableName(
            map: Map<String, String>,
            packageName: String,
            activityName: String?
        ): String? {
            val pkgLower = packageName.lowercase()
            if (!activityName.isNullOrBlank()) {
                map["$pkgLower/${activityName.lowercase()}"]?.let { return it }
            }
            return map[pkgLower]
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
