package com.omniverselabs.aura_launcher.data

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class PulseUrgency {
    NONE,
    CALM,
    URGENT
}

data class PulseSignalState(
    val urgency: PulseUrgency = PulseUrgency.NONE,
    val activePackages: Set<String> = emptySet()
)

/**
 * Bound by the system when Notification Access is granted:
 * - Enables MediaSessionManager access.
 * - Classifies active notifications into calm vs. urgent ambient edge signals (zero red dots, never reads text).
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
        _pulseState.value = classifyNotifications(active)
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

        fun classifyNotifications(notifications: List<StatusBarNotification>): PulseSignalState {
            val nonOngoing = notifications.filter { !it.isOngoing }
            if (nonOngoing.isEmpty()) return PulseSignalState()

            val packages = nonOngoing.map { it.packageName }.toSet()
            val hasUrgent = nonOngoing.any { sbn ->
                val cat = sbn.notification.category
                cat in URGENT_CATEGORIES ||
                    sbn.packageName == "com.whatsapp" ||
                    sbn.packageName == "com.instagram.android"
            }
            return PulseSignalState(
                urgency = if (hasUrgent) PulseUrgency.URGENT else PulseUrgency.CALM,
                activePackages = packages
            )
        }
    }
}
