package com.omniverselabs.aura_launcher.data

import android.accessibilityservice.AccessibilityService
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent

/**
 * Provides seamless system actions without Device Admin quirks:
 * - Double-tap empty space -> Lock Screen (preserves biometric unlock)
 * - Swipe down left/center -> Notifications Panel
 * - Swipe down right/two-finger -> Quick Settings Panel
 */
class AuraAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        if (instance === this) instance = null
        super.onDestroy()
    }

    companion object {
        @Volatile
        private var instance: AuraAccessibilityService? = null

        fun isEnabled(): Boolean = instance != null

        fun lockScreen(context: Context): Boolean {
            val service = instance
            if (service != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                return service.performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
            }
            openAccessibilitySettings(context)
            return false
        }

        fun expandNotifications(context: Context) {
            val service = instance
            if (service != null) {
                service.performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS)
                return
            }
            invokeStatusBarMethod(context, "expandNotificationsPanel")
        }

        fun expandQuickSettings(context: Context) {
            val service = instance
            if (service != null) {
                service.performGlobalAction(GLOBAL_ACTION_QUICK_SETTINGS)
                return
            }
            invokeStatusBarMethod(context, "expandSettingsPanel")
        }

        fun openAccessibilitySettings(context: Context) {
            val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(intent) }
        }

        @SuppressLint("WrongConstant", "PrivateApi")
        private fun invokeStatusBarMethod(context: Context, methodName: String) {
            runCatching {
                val service = context.getSystemService("statusbar") ?: return
                val statusBarManager = Class.forName("android.app.StatusBarManager")
                val method = statusBarManager.getMethod(methodName)
                method.invoke(service)
            }
        }
    }
}
