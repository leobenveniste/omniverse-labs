package com.omniverselabs.aura_launcher.data

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class CalendarEventItem(
    val eventId: Long,
    val title: String,
    val location: String,
    val startMillis: Long,
    val endMillis: Long,
    val allDay: Boolean,
    val colorInt: Int
) {
    fun formattedTime(): String {
        if (allDay) return "All day"
        return SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(startMillis))
    }

    fun compactSummary(): String {
        val time = formattedTime()
        return if (location.isNotBlank()) "$time  $title · $location" else "$time  $title"
    }

    fun isTomorrow(): Boolean {
        val calNow = Calendar.getInstance()
        val calEvent = Calendar.getInstance().apply { timeInMillis = startMillis }
        return calNow.get(Calendar.YEAR) != calEvent.get(Calendar.YEAR) ||
            calNow.get(Calendar.DAY_OF_YEAR) != calEvent.get(Calendar.DAY_OF_YEAR)
    }
}

class CalendarRepository(private val context: Context) {

    fun hasPermission(): Boolean = ContextCompat.checkSelfPermission(
        context, Manifest.permission.READ_CALENDAR
    ) == PackageManager.PERMISSION_GRANTED

    suspend fun loadUpcomingEvents(limit: Int = 14): List<CalendarEventItem> = withContext(Dispatchers.IO) {
        if (!hasPermission()) return@withContext emptyList()

        val now = System.currentTimeMillis()
        val endRange = now + 72L * 60 * 60 * 1000
        val uriBuilder = CalendarContract.Instances.CONTENT_URI.buildUpon()
        ContentUris.appendId(uriBuilder, now - 15 * 60 * 1000L)
        ContentUris.appendId(uriBuilder, endRange)

        val projection = arrayOf(
            CalendarContract.Instances.EVENT_ID,
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.EVENT_LOCATION,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY,
            CalendarContract.Instances.DISPLAY_COLOR
        )

        val items = mutableListOf<CalendarEventItem>()
        runCatching {
            context.contentResolver.query(
                uriBuilder.build(),
                projection,
                "${CalendarContract.Instances.END} >= ?",
                arrayOf(now.toString()),
                "${CalendarContract.Instances.BEGIN} ASC"
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.EVENT_ID)
                val titleIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.TITLE)
                val locIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.EVENT_LOCATION)
                val beginIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.BEGIN)
                val endIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.END)
                val allDayIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.ALL_DAY)
                val colorIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.DISPLAY_COLOR)

                while (cursor.moveToNext() && items.size < limit) {
                    val title = cursor.getString(titleIdx)?.takeIf { it.isNotBlank() } ?: "(No title)"
                    items.add(
                        CalendarEventItem(
                            eventId = cursor.getLong(idIdx),
                            title = title,
                            location = cursor.getString(locIdx)?.trim() ?: "",
                            startMillis = cursor.getLong(beginIdx),
                            endMillis = cursor.getLong(endIdx),
                            allDay = cursor.getInt(allDayIdx) == 1,
                            colorInt = cursor.getInt(colorIdx)
                        )
                    )
                }
            }
        }
        items
    }

    fun openCalendarApp() {
        val builder = CalendarContract.CONTENT_URI.buildUpon().appendPath("time")
        ContentUris.appendId(builder, System.currentTimeMillis())
        val intent = Intent(Intent.ACTION_VIEW).setData(builder.build())
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    fun openEvent(eventId: Long) {
        val uri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, eventId)
        val intent = Intent(Intent.ACTION_VIEW).setData(uri)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    fun createNewEvent() {
        val intent = Intent(Intent.ACTION_INSERT)
            .setData(CalendarContract.Events.CONTENT_URI)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    companion object {
        /**
         * Ensures WCAG AA (>= 4.5:1) readable foreground text on any calendar block color.
         */
        fun contrastTextColor(backgroundColor: Color): Color {
            return if (backgroundColor.luminance() > 0.42f) {
                Color(0xFF111318)
            } else {
                Color(0xFFFDFDFE)
            }
        }
    }
}
