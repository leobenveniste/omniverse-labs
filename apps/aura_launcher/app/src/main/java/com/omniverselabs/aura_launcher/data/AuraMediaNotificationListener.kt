package com.omniverselabs.aura_launcher.data

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class PulseUrgency {
    NONE,
    CALM,
    URGENT
}

data class NotificationIconItem(
    val packageName: String,
    val smallIconBitmap: ImageBitmap?
)

data class PulseSignalState(
    val urgency: PulseUrgency = PulseUrgency.NONE,
    val activePackages: Set<String> = emptySet(),
    val activeIcons: List<NotificationIconItem> = emptyList(),
    val isAndroidAutoActive: Boolean = false
)

/**
 * Bound by the system when Notification Access is granted:
 * - Enables MediaSessionManager access.
 * - Extracts active non-ongoing notification smallIcons for the Home Date row.
 */
class AuraMediaNotificationListener : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        recomputeSignals()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        recomputeSignals()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        recomputeSignals()
    }

    private fun recomputeSignals() {
        val active = runCatching { activeNotifications?.toList().orEmpty() }.getOrDefault(emptyList())
        val rankingMap = runCatching { currentRanking }.getOrNull()
        _pulseState.value = classifyNotifications(active, this, rankingMap)
    }

    companion object {
        private val _pulseState = MutableStateFlow(PulseSignalState())
        val pulseState: StateFlow<PulseSignalState> = _pulseState.asStateFlow()

        private val URGENT_CATEGORIES = setOf(
            Notification.CATEGORY_MESSAGE,
            Notification.CATEGORY_CALL,
            Notification.CATEGORY_ALARM,
            Notification.CATEGORY_REMINDER
        )

        fun classifyNotifications(
            notifications: List<StatusBarNotification>,
            context: Context? = null,
            rankingMap: RankingMap? = null
        ): PulseSignalState {
            val isAndroidAutoActive = notifications.any { sbn ->
                sbn.packageName == "com.google.android.projection.gearhead"
            }
            val nonOngoing = notifications.filter {
                !it.isOngoing && !isMinimizedNotification(it, rankingMap)
            }
            if (nonOngoing.isEmpty()) {
                return PulseSignalState(isAndroidAutoActive = isAndroidAutoActive)
            }

            val packages = nonOngoing.map { it.packageName }.toSet()
            val hasUrgent = nonOngoing.any { sbn ->
                val cat = sbn.notification.category
                cat in URGENT_CATEGORIES ||
                    sbn.packageName == "com.whatsapp" ||
                    sbn.packageName == "com.instagram.android"
            }

            val icons = if (context != null) {
                val seen = HashSet<String>()
                nonOngoing.mapNotNull { sbn ->
                    if (!seen.add(sbn.packageName)) return@mapNotNull null
                    val bmp = runCatching {
                        val drawable = sbn.notification.smallIcon?.loadDrawable(context)
                        drawable?.let { drawableToBitmap(it, 48).asImageBitmap() }
                    }.getOrNull()
                    NotificationIconItem(packageName = sbn.packageName, smallIconBitmap = bmp)
                }
            } else emptyList()

            return PulseSignalState(
                urgency = if (hasUrgent) PulseUrgency.URGENT else PulseUrgency.CALM,
                activePackages = packages,
                activeIcons = icons,
                isAndroidAutoActive = isAndroidAutoActive
            )
        }

        private fun isMinimizedNotification(
            sbn: StatusBarNotification,
            rankingMap: RankingMap?
        ): Boolean {
            if (rankingMap != null) {
                val ranking = Ranking()
                if (rankingMap.getRanking(sbn.key, ranking)) {
                    return isMinimizedImportance(
                        importance = ranking.importance,
                        isAmbient = ranking.isAmbient,
                        legacyPriority = sbn.notification.priority
                    )
                }
            }
            return isMinimizedImportance(
                importance = null,
                isAmbient = false,
                legacyPriority = sbn.notification.priority
            )
        }

        internal fun isMinimizedImportance(
            importance: Int?,
            isAmbient: Boolean,
            legacyPriority: Int
        ): Boolean {
            if (importance != null) {
                return importance == NotificationManager.IMPORTANCE_MIN || isAmbient
            }
            return legacyPriority <= Notification.PRIORITY_MIN
        }

        private fun drawableToBitmap(drawable: Drawable, maxSizePx: Int): Bitmap {
            if (drawable is BitmapDrawable && drawable.bitmap != null) {
                return drawable.bitmap
            }
            val intrinsicW = drawable.intrinsicWidth.takeIf { it > 0 } ?: maxSizePx
            val intrinsicH = drawable.intrinsicHeight.takeIf { it > 0 } ?: maxSizePx
            val scale = maxSizePx.toFloat() / maxOf(intrinsicW, intrinsicH).toFloat()
            val targetW = (intrinsicW * scale).toInt().coerceAtLeast(1)
            val targetH = (intrinsicH * scale).toInt().coerceAtLeast(1)
            val bitmap = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            drawable.setBounds(0, 0, canvas.width, canvas.height)
            drawable.draw(canvas)
            return bitmap
        }
    }
}
