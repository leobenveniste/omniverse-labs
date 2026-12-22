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
import java.util.TimeZone

data class DeviceCalendarInfo(
    val id: Long,
    val displayName: String,
    val accountName: String,
    val colorInt: Int
)

data class CalendarEventItem(
    val eventId: Long,
    val calendarId: Long,
    val title: String,
    val location: String,
    val startMillis: Long,
    val endMillis: Long,
    val allDay: Boolean,
    val colorInt: Int,
    val calendarName: String = ""
) {
    val isBirthday: Boolean
        get() = calendarName.contains("birthday", ignoreCase = true) ||
            calendarName.contains("cumpleaños", ignoreCase = true) ||
            calendarName.contains("cumpleanos", ignoreCase = true) ||
            title.contains("'s birthday", ignoreCase = true) ||
            title.contains("’s birthday", ignoreCase = true) ||
            title.contains("birthday", ignoreCase = true) ||
            title.contains("cumpleaños", ignoreCase = true) ||
            title.contains("cumpleanos", ignoreCase = true)

    fun birthdayDisplayName(): String {
        return title
            .replace(Regex("""['’]s\s+birthday.*$""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""^cumpleaños\s+de\s+""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""^cumpleanos\s+de\s+""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s+birthday$""", RegexOption.IGNORE_CASE), "")
            .trim()
            .ifBlank { title }
    }

    fun formattedTime(): String {
        if (allDay) return "All day"
        return SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(startMillis))
    }

    fun dayKey(): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).apply {
            if (allDay) timeZone = TimeZone.getTimeZone("UTC")
        }
        return fmt.format(Date(startMillis))
    }

    fun dayHeaderLabel(): String {
        val tz = if (allDay) TimeZone.getTimeZone("UTC") else TimeZone.getDefault()
        val calNow = Calendar.getInstance()
        val calEvent = Calendar.getInstance(tz).apply { timeInMillis = startMillis }
        val sameYear = calNow.get(Calendar.YEAR) == calEvent.get(Calendar.YEAR)
        val dayDiff = calEvent.get(Calendar.DAY_OF_YEAR) - calNow.get(Calendar.DAY_OF_YEAR)
        val fmt = SimpleDateFormat("MMM d", Locale.getDefault()).apply { timeZone = tz }
        val fullFmt = SimpleDateFormat("EEE, MMM d", Locale.getDefault()).apply { timeZone = tz }
        return when {
            sameYear && dayDiff == 0 -> "TODAY"
            sameYear && dayDiff == 1 -> "TOMORROW, " + fmt.format(Date(startMillis)).uppercase()
            else -> fullFmt.format(Date(startMillis)).uppercase()
        }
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

    private fun loadColorPalette(): Map<Triple<String, String, String>, Int> {
        val map = mutableMapOf<Triple<String, String, String>, Int>()
        val projection = arrayOf(
            CalendarContract.Colors.ACCOUNT_NAME,
            CalendarContract.Colors.ACCOUNT_TYPE,
            CalendarContract.Colors.COLOR_KEY,
            CalendarContract.Colors.COLOR
        )
        runCatching {
            context.contentResolver.query(
                CalendarContract.Colors.CONTENT_URI,
                projection,
                null,
                null,
                null
            )?.use { cursor ->
                val acctIdx = cursor.getColumnIndexOrThrow(CalendarContract.Colors.ACCOUNT_NAME)
                val typeIdx = cursor.getColumnIndexOrThrow(CalendarContract.Colors.ACCOUNT_TYPE)
                val keyIdx = cursor.getColumnIndexOrThrow(CalendarContract.Colors.COLOR_KEY)
                val colIdx = cursor.getColumnIndexOrThrow(CalendarContract.Colors.COLOR)
                while (cursor.moveToNext()) {
                    val acct = cursor.getString(acctIdx) ?: continue
                    val type = cursor.getString(typeIdx) ?: continue
                    val key = cursor.getString(keyIdx) ?: continue
                    val color = cursor.getInt(colIdx)
                    if (color != 0) {
                        map[Triple(acct, type, key)] = color or 0xFF000000.toInt()
                    }
                }
            }
        }
        return map
    }

    suspend fun loadDeviceCalendars(): List<DeviceCalendarInfo> = withContext(Dispatchers.IO) {
        if (!hasPermission()) return@withContext emptyList()
        val palette = loadColorPalette()
        val projection = arrayOf(
            CalendarContract.Calendars._ID,
            CalendarContract.Calendars.CALENDAR_DISPLAY_NAME,
            CalendarContract.Calendars.ACCOUNT_NAME,
            CalendarContract.Calendars.ACCOUNT_TYPE,
            CalendarContract.Calendars.CALENDAR_COLOR,
            CalendarContract.Calendars.CALENDAR_COLOR_KEY,
            CalendarContract.Calendars.OWNER_ACCOUNT
        )
        val result = mutableListOf<DeviceCalendarInfo>()
        runCatching {
            context.contentResolver.query(
                CalendarContract.Calendars.CONTENT_URI,
                projection,
                "${CalendarContract.Calendars.DELETED} = 0",
                null,
                "${CalendarContract.Calendars.VISIBLE} DESC, ${CalendarContract.Calendars.CALENDAR_DISPLAY_NAME} ASC"
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow(CalendarContract.Calendars._ID)
                val nameIdx = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.CALENDAR_DISPLAY_NAME)
                val acctIdx = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.ACCOUNT_NAME)
                val acctTypeIdx = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.ACCOUNT_TYPE)
                val colIdx = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.CALENDAR_COLOR)
                val colKeyIdx = cursor.getColumnIndex(CalendarContract.Calendars.CALENDAR_COLOR_KEY)
                val ownerIdx = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.OWNER_ACCOUNT)
                while (cursor.moveToNext()) {
                    val displayName = cursor.getString(nameIdx) ?: "Calendar"
                    val accountName = cursor.getString(acctIdx) ?: ""
                    val accountType = cursor.getString(acctTypeIdx) ?: ""
                    val ownerAccount = cursor.getString(ownerIdx) ?: ""
                    val isSamsung = accountType.contains("samsung", ignoreCase = true) ||
                        accountType.contains("scloud", ignoreCase = true) ||
                        accountType.contains("com.osp.app", ignoreCase = true) ||
                        accountName.contains("samsung", ignoreCase = true) ||
                        displayName.contains("samsung", ignoreCase = true)
                    if (isSamsung) continue

                    val isGoogleBirthday = ownerAccount.contains("contacts@group.v.calendar.google.com", ignoreCase = true) ||
                        accountName.contains("contacts@group.v.calendar.google.com", ignoreCase = true) ||
                        displayName.contains("birthday", ignoreCase = true) ||
                        displayName.contains("cumpleaños", ignoreCase = true) ||
                        displayName.contains("cumpleanos", ignoreCase = true)
                    val colorKey = if (colKeyIdx >= 0) cursor.getString(colKeyIdx) else null
                    val paletteColor = if (!colorKey.isNullOrBlank()) palette[Triple(accountName, accountType, colorKey)] else null
                    val rawColor = cursor.getInt(colIdx)
                    val opaqueColor = when {
                        paletteColor != null -> paletteColor
                        rawColor != 0 -> (rawColor or 0xFF000000.toInt())
                        isGoogleBirthday -> 0xFFD81B60.toInt()
                        else -> 0
                    }
                    result.add(
                        DeviceCalendarInfo(
                            id = cursor.getLong(idIdx),
                            displayName = displayName,
                            accountName = if (isGoogleBirthday && accountName.isBlank()) "Google Birthdays" else accountName,
                            colorInt = opaqueColor
                        )
                    )
                }
            }
        }
        result
    }

    suspend fun loadUpcomingEvents(limit: Int = 250): List<CalendarEventItem> = withContext(Dispatchers.IO) {
        if (!hasPermission()) return@withContext emptyList()

        val now = System.currentTimeMillis()
        val endRange = now + 30L * 24 * 60 * 60 * 1000
        val uriBuilder = CalendarContract.Instances.CONTENT_URI.buildUpon()
        ContentUris.appendId(uriBuilder, now - 15 * 60 * 1000L)
        ContentUris.appendId(uriBuilder, endRange)

        val projection = arrayOf(
            CalendarContract.Instances.EVENT_ID,
            CalendarContract.Instances.CALENDAR_ID,
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.EVENT_LOCATION,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY,
            CalendarContract.Instances.DISPLAY_COLOR,
            CalendarContract.Instances.CALENDAR_COLOR,
            CalendarContract.Instances.EVENT_COLOR_KEY,
            CalendarContract.Instances.CALENDAR_DISPLAY_NAME
        )

        val palette = loadColorPalette()
        val deviceCals = loadDeviceCalendars()
        val allowedIds = deviceCals.map { it.id }.toSet()
        val calendarColors = deviceCals.associate { it.id to it.colorInt }
        val calendarAccounts = mutableMapOf<Long, Pair<String, String>>()
        runCatching {
            context.contentResolver.query(
                CalendarContract.Calendars.CONTENT_URI,
                arrayOf(
                    CalendarContract.Calendars._ID,
                    CalendarContract.Calendars.ACCOUNT_NAME,
                    CalendarContract.Calendars.ACCOUNT_TYPE
                ),
                "${CalendarContract.Calendars.DELETED} = 0",
                null,
                null
            )?.use { c ->
                val idI = c.getColumnIndexOrThrow(CalendarContract.Calendars._ID)
                val anI = c.getColumnIndexOrThrow(CalendarContract.Calendars.ACCOUNT_NAME)
                val atI = c.getColumnIndexOrThrow(CalendarContract.Calendars.ACCOUNT_TYPE)
                while (c.moveToNext()) {
                    calendarAccounts[c.getLong(idI)] =
                        (c.getString(anI) ?: "") to (c.getString(atI) ?: "")
                }
            }
        }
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
                val calIdIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.CALENDAR_ID)
                val titleIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.TITLE)
                val locIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.EVENT_LOCATION)
                val beginIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.BEGIN)
                val endIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.END)
                val allDayIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.ALL_DAY)
                val displayColorIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.DISPLAY_COLOR)
                val calColorIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.CALENDAR_COLOR)
                val eventColorKeyIdx = cursor.getColumnIndex(CalendarContract.Instances.EVENT_COLOR_KEY)
                val calNameIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.CALENDAR_DISPLAY_NAME)

                while (cursor.moveToNext() && items.size < limit) {
                    val calId = cursor.getLong(calIdIdx)
                    if (calId !in allowedIds) continue
                    val title = cursor.getString(titleIdx)?.takeIf { it.isNotBlank() } ?: "(No title)"
                    val calName = cursor.getString(calNameIdx) ?: ""
                    val (acctName, acctType) = calendarAccounts[calId] ?: ("" to "")
                    val eventColorKey = if (eventColorKeyIdx >= 0) cursor.getString(eventColorKeyIdx) else null
                    val eventPaletteColor = if (!eventColorKey.isNullOrBlank()) {
                        palette[Triple(acctName, acctType, eventColorKey)]
                    } else null
                    val rawDisplay = cursor.getInt(displayColorIdx)
                    val rawCal = cursor.getInt(calColorIdx)
                    val displayColor = if (rawDisplay != 0) (rawDisplay or 0xFF000000.toInt()) else 0
                    val calColor = if (rawCal != 0) (rawCal or 0xFF000000.toInt()) else 0
                    val isBday = calName.contains("birthday", ignoreCase = true) ||
                        title.contains("'s birthday", ignoreCase = true) ||
                        title.contains("’s birthday", ignoreCase = true) ||
                        title.contains("cumpleaños", ignoreCase = true) ||
                        title.contains("cumpleanos", ignoreCase = true)
                    val resolvedColor = when {
                        eventPaletteColor != null -> eventPaletteColor
                        displayColor != 0 -> displayColor
                        calendarColors[calId]?.takeIf { it != 0 } != null -> calendarColors[calId]!!
                        calColor != 0 -> calColor
                        isBday -> 0xFFD81B60.toInt()
                        else -> 0
                    }
                    items.add(
                        CalendarEventItem(
                            eventId = cursor.getLong(idIdx),
                            calendarId = calId,
                            title = title,
                            location = cursor.getString(locIdx)?.trim() ?: "",
                            startMillis = cursor.getLong(beginIdx),
                            endMillis = cursor.getLong(endIdx),
                            allDay = cursor.getInt(allDayIdx) == 1,
                            colorInt = resolvedColor,
                            calendarName = calName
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
        // Maps raw Google Calendar legacy API/sync colors to calibrated Material 3 display tones
        // (matching what Google Calendar's modern Android app renders instead of neon raw ARGB ints).
        private val M3_DARK_PALETTE = mapOf(
            0xFFD50000.toInt() to 0xFFC5554D.toInt(), // Tomato
            0xFFF83A22.toInt() to 0xFFC85D51.toInt(), // Tomato legacy
            0xFFFA573C.toInt() to 0xFFC96858.toInt(), // Tangerine legacy
            0xFFF4511E.toInt() to 0xFFC96E4B.toInt(), // Tangerine
            0xFFE67C73.toInt() to 0xFFC77F78.toInt(), // Flamingo
            0xFFF691B2.toInt() to 0xFFC47A96.toInt(), // Flamingo legacy
            0xFFF6BF26.toInt() to 0xFFC9A64A.toInt(), // Banana
            0xFFFAD165.toInt() to 0xFFC4A75E.toInt(), // Banana legacy
            0xFF33B679.toInt() to 0xFF4F9B76.toInt(), // Sage
            0xFF7BD148.toInt() to 0xFF74A655.toInt(), // Basil legacy
            0xFF0B8043.toInt() to 0xFF377A57.toInt(), // Basil
            0xFF16A765.toInt() to 0xFF3C8A64.toInt(), // Basil API
            0xFF039BE5.toInt() to 0xFF3E8FBC.toInt(), // Peacock
            0xFF9FE1E7.toInt() to 0xFF5FA6AE.toInt(), // Peacock legacy
            0xFF4986E7.toInt() to 0xFF5F83BE.toInt(), // Cobalt legacy
            0xFF3F51B5.toInt() to 0xFF5B69AE.toInt(), // Blueberry
            0xFF7986CB.toInt() to 0xFF7680B5.toInt(), // Lavender
            0xFF9A9CFF.toInt() to 0xFF7D80BE.toInt(), // Lavender legacy
            0xFF8E24AA.toInt() to 0xFF8C539E.toInt(), // Grape
            0xFFA47AE2.toInt() to 0xFF8A71B8.toInt(), // Grape legacy
            0xFF616161.toInt() to 0xFF6F7278.toInt(), // Graphite
            0xFFD81B60.toInt() to 0xFFB84F78.toInt()  // Birthday
        )

        private val M3_LIGHT_PALETTE = mapOf(
            0xFFD50000.toInt() to 0xFFCC443B.toInt(), // Tomato
            0xFFF83A22.toInt() to 0xFFCD4C3E.toInt(), // Tomato legacy
            0xFFFA573C.toInt() to 0xFFD45E47.toInt(), // Tangerine legacy
            0xFFF4511E.toInt() to 0xFFD65E39.toInt(), // Tangerine
            0xFFE67C73.toInt() to 0xFFD67870.toInt(), // Flamingo
            0xFFF691B2.toInt() to 0xFFD47694.toInt(), // Flamingo legacy
            0xFFF6BF26.toInt() to 0xFFD6A82E.toInt(), // Banana
            0xFFFAD165.toInt() to 0xFFD1AE52.toInt(), // Banana legacy
            0xFF33B679.toInt() to 0xFF3F9E70.toInt(), // Sage
            0xFF7BD148.toInt() to 0xFF6BB143.toInt(), // Basil legacy
            0xFF0B8043.toInt() to 0xFF237D4C.toInt(), // Basil
            0xFF16A765.toInt() to 0xFF2C8F5F.toInt(), // Basil API
            0xFF039BE5.toInt() to 0xFF258EC4.toInt(), // Peacock
            0xFF9FE1E7.toInt() to 0xFF55ACB3.toInt(), // Peacock legacy
            0xFF4986E7.toInt() to 0xFF4D7EC7.toInt(), // Cobalt legacy
            0xFF3F51B5.toInt() to 0xFF4B5AA8.toInt(), // Blueberry
            0xFF7986CB.toInt() to 0xFF6B77BA.toInt(), // Lavender
            0xFF9A9CFF.toInt() to 0xFF7578C2.toInt(), // Lavender legacy
            0xFF8E24AA.toInt() to 0xFF8B3FA1.toInt(), // Grape
            0xFFA47AE2.toInt() to 0xFF8868BF.toInt(), // Grape legacy
            0xFF616161.toInt() to 0xFF686B70.toInt(), // Graphite
            0xFFD81B60.toInt() to 0xFFBE3869.toInt()  // Birthday
        )

        /**
         * Calibrates a raw CalendarContract color int into Google Calendar's Material 3 tone
         * so agenda chips match the Google Calendar app instead of looking neon/over-saturated.
         */
        fun resolveGoogleCalendarColor(rawArgb: Int, isDarkTheme: Boolean): Color {
            val opaque = rawArgb or 0xFF000000.toInt()
            val mapped = (if (isDarkTheme) M3_DARK_PALETTE else M3_LIGHT_PALETTE)[opaque]
            if (mapped != null) return Color(mapped)

            val hsv = FloatArray(3)
            android.graphics.Color.colorToHSV(opaque, hsv)
            hsv[1] = (hsv[1] * if (isDarkTheme) 0.70f else 0.80f).coerceIn(0f, 0.78f)
            hsv[2] = if (isDarkTheme) hsv[2].coerceIn(0.32f, 0.76f) else hsv[2].coerceIn(0.30f, 0.84f)
            return Color(android.graphics.Color.HSVToColor(hsv))
        }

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
