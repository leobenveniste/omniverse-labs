package com.omniverselabs.aura_launcher.data

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.content.Intent

class WidgetHostManager(private val context: Context) {
    private val appWidgetManager: AppWidgetManager = AppWidgetManager.getInstance(context)
    val host: AppWidgetHost = AppWidgetHost(context, HOST_ID)

    fun startListening() {
        runCatching { host.startListening() }
    }

    fun stopListening() {
        runCatching { host.stopListening() }
    }

    fun allocateWidgetId(): Int = host.allocateAppWidgetId()

    fun deleteWidgetId(widgetId: Int) {
        if (widgetId != -1) {
            runCatching { host.deleteAppWidgetId(widgetId) }
        }
    }

    fun createPickIntent(allocatedWidgetId: Int): Intent {
        return Intent(AppWidgetManager.ACTION_APPWIDGET_PICK).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, allocatedWidgetId)
        }
    }

    fun getProviderInfo(widgetId: Int): AppWidgetProviderInfo? {
        if (widgetId == -1) return null
        return appWidgetManager.getAppWidgetInfo(widgetId)
    }

    fun createHostView(widgetId: Int): AppWidgetHostView? {
        val info = getProviderInfo(widgetId) ?: return null
        return host.createView(context, widgetId, info)
    }

    companion object {
        private const val HOST_ID = 1024
    }
}
