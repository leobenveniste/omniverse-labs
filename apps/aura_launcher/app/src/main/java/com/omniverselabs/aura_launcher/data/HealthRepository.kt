package com.omniverselabs.aura_launcher.data

import android.content.Context
import android.content.Intent
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.metadata.DataOrigin
import androidx.health.connect.client.request.AggregateGroupByPeriodRequest
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.time.TimeRangeFilter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.Period
import java.time.ZoneId
import java.util.Date
import java.util.Locale

data class DailyStepsBar(
    val dayLetter: String,
    val steps: Long,
    val isToday: Boolean
)

enum class HydrationUnit(val label: String, val unitSingular: String, val unitPlural: String, val mlEach: Int, val defaultGoal: Int) {
    BOTTLE("Bottles (500cc)", "bottle", "bottles", 500, 4),
    CUP("Cups (250cc)", "cup", "cups", 250, 8)
}

data class HealthSnapshot(
    val isAvailable: Boolean = false,
    val hasPermissions: Boolean = false,
    val isLoading: Boolean = false,
    val steps: Long = 0L,
    val stepGoal: Long = 8000L,
    val moveMinutes: Int = 0,
    val moveMinutesGoal: Int = 60,
    val distanceKm: Double = 0.0,
    val weeklySteps: List<DailyStepsBar> = emptyList(),
    val hydrationUnit: HydrationUnit = HydrationUnit.BOTTLE,
    val waterCount: Int = 0,
    val waterGoal: Int = 4,
    val lastWaterAddedAtMillis: Long = 0L,
    val hydrationReminderMinutes: Int = 120,
    val statusMessage: String = ""
) {
    fun shouldShowHydrationReminder(
        nowMillis: Long,
        hourOfDay: Int,
        isNightCalm: Boolean
    ): Boolean {
        if (hydrationReminderMinutes <= 0) return false
        if (waterCount >= waterGoal) return false
        if (isNightCalm || hourOfDay >= 22 || hourOfDay < 8) return false
        if (lastWaterAddedAtMillis <= 0L) return true
        val elapsedMs = nowMillis - lastWaterAddedAtMillis
        return elapsedMs >= hydrationReminderMinutes * 60_000L
    }
}

class HealthRepository(private val context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("aura_health_prefs", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(loadInitialState())
    val state: StateFlow<HealthSnapshot> = _state.asStateFlow()

    val requiredPermissions: Set<String> = setOf(
        HealthPermission.getReadPermission(StepsRecord::class),
        HealthPermission.getReadPermission(DistanceRecord::class),
        HealthPermission.getReadPermission(ExerciseSessionRecord::class)
    )

    private val fitOriginFilter = setOf(DataOrigin("com.google.android.apps.fitness"))

    private fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun loadInitialState(): HealthSnapshot {
        val savedDay = prefs.getString("water_day", null)
        val unitName = prefs.getString("hydration_unit", HydrationUnit.BOTTLE.name)
        val unit = runCatching { HydrationUnit.valueOf(unitName ?: HydrationUnit.BOTTLE.name) }
            .getOrDefault(HydrationUnit.BOTTLE)
        val goal = prefs.getInt("water_goal", unit.defaultGoal).coerceIn(1, 20)
        val stepGoal = prefs.getLong("step_goal", 8000L).coerceIn(1000L, 50000L)
        val moveGoal = prefs.getInt("move_goal", 60).coerceIn(10, 300)
        val count = if (savedDay == todayKey()) prefs.getInt("water_count", 0) else 0
        val lastWaterMs = if (savedDay == todayKey()) prefs.getLong("last_water_added_ms", 0L) else 0L
        val reminderMins = prefs.getInt("hydration_reminder_minutes", 120).coerceIn(0, 480)
        val available = runCatching {
            HealthConnectClient.getSdkStatus(appContext) == HealthConnectClient.SDK_AVAILABLE
        }.getOrDefault(false)
        return HealthSnapshot(
            isAvailable = available,
            hydrationUnit = unit,
            waterCount = count,
            waterGoal = goal,
            lastWaterAddedAtMillis = lastWaterMs,
            hydrationReminderMinutes = reminderMins,
            stepGoal = stepGoal,
            moveMinutesGoal = moveGoal,
            statusMessage = if (available) "Connect Health Connect to sync Google Fit data."
            else "Install Health Connect to sync Google Fit activity."
        )
    }

    fun addWater(delta: Int) {
        val day = todayKey()
        val current = if (prefs.getString("water_day", null) == day) prefs.getInt("water_count", 0) else 0
        val next = (current + delta).coerceIn(0, 30)
        val editor = prefs.edit().putString("water_day", day).putInt("water_count", next)
        val nextLastMs = if (delta > 0) {
            val now = System.currentTimeMillis()
            editor.putLong("last_water_added_ms", now)
            now
        } else {
            if (prefs.getString("water_day", null) == day) prefs.getLong("last_water_added_ms", 0L) else 0L
        }
        editor.apply()
        _state.update { it.copy(waterCount = next, lastWaterAddedAtMillis = nextLastMs) }
    }

    fun setHydrationReminderMinutes(minutes: Int) {
        val clamped = minutes.coerceIn(0, 480)
        prefs.edit().putInt("hydration_reminder_minutes", clamped).apply()
        _state.update { it.copy(hydrationReminderMinutes = clamped) }
    }

    fun setHydrationUnit(unit: HydrationUnit) {
        val nextGoal = unit.defaultGoal
        prefs.edit()
            .putString("hydration_unit", unit.name)
            .putInt("water_goal", nextGoal)
            .apply()
        _state.update { it.copy(hydrationUnit = unit, waterGoal = nextGoal) }
    }

    fun setWaterGoal(goal: Int) {
        val clamped = goal.coerceIn(1, 20)
        prefs.edit().putInt("water_goal", clamped).apply()
        _state.update { it.copy(waterGoal = clamped) }
    }

    fun setStepGoal(goal: Long) {
        val clamped = goal.coerceIn(1000L, 50000L)
        prefs.edit().putLong("step_goal", clamped).apply()
        _state.update { it.copy(stepGoal = clamped) }
    }

    fun setMoveMinutesGoal(goal: Int) {
        val clamped = goal.coerceIn(10, 300)
        prefs.edit().putInt("move_goal", clamped).apply()
        _state.update { it.copy(moveMinutesGoal = clamped) }
    }

    suspend fun refresh() = withContext(Dispatchers.IO) {
        val sdkStatus = runCatching { HealthConnectClient.getSdkStatus(appContext) }
            .getOrDefault(HealthConnectClient.SDK_UNAVAILABLE)
        if (sdkStatus != HealthConnectClient.SDK_AVAILABLE) {
            _state.update {
                it.copy(
                    isAvailable = false,
                    hasPermissions = false,
                    isLoading = false,
                    statusMessage = "Install Health Connect to sync Google Fit activity."
                )
            }
            return@withContext
        }

        _state.update { it.copy(isAvailable = true, isLoading = true) }
        val client = runCatching { HealthConnectClient.getOrCreate(appContext) }.getOrNull() ?: run {
            _state.update { it.copy(isLoading = false, statusMessage = "Health Connect unavailable.") }
            return@withContext
        }

        val granted = runCatching { client.permissionController.getGrantedPermissions() }.getOrDefault(emptySet())
        val hasAny = granted.any { it in requiredPermissions }
        if (!hasAny) {
            _state.update {
                it.copy(
                    isAvailable = true,
                    hasPermissions = false,
                    isLoading = false,
                    statusMessage = "Tap Connect to sync steps, move minutes & distance from Google Fit."
                )
            }
            return@withContext
        }

        runCatching {
            val zone = ZoneId.systemDefault()
            val today = LocalDate.now(zone)
            val startOfDay = today.atStartOfDay(zone).toInstant()
            val now = Instant.now()

            val stepsAgg = runCatching {
                client.aggregate(
                    AggregateRequest(
                        metrics = setOf(StepsRecord.COUNT_TOTAL),
                        timeRangeFilter = TimeRangeFilter.between(startOfDay, now)
                    )
                )
            }.getOrNull()

            val distanceAgg = runCatching {
                client.aggregate(
                    AggregateRequest(
                        metrics = setOf(DistanceRecord.DISTANCE_TOTAL),
                        timeRangeFilter = TimeRangeFilter.between(startOfDay, now)
                    )
                )
            }.getOrNull()

            val exerciseAgg = runCatching {
                client.aggregate(
                    AggregateRequest(
                        metrics = setOf(ExerciseSessionRecord.EXERCISE_DURATION_TOTAL),
                        timeRangeFilter = TimeRangeFilter.between(startOfDay, now)
                    )
                )
            }.getOrNull()

            val steps = stepsAgg?.get(StepsRecord.COUNT_TOTAL) ?: 0L
            val distanceKm = distanceAgg?.get(DistanceRecord.DISTANCE_TOTAL)?.inKilometers ?: 0.0
            val workoutMin = exerciseAgg?.get(ExerciseSessionRecord.EXERCISE_DURATION_TOTAL)?.toMinutes()?.toInt() ?: 0
            // Include passive walking estimate (~100 steps/min) when workout sessions under-report Google Fit Move Minutes
            val estimatedWalkMin = (steps / 100L).toInt()
            val moveMin = maxOf(workoutMin, estimatedWalkMin)

            // Last 7 days steps bar chart
            val weekStart = today.minusDays(6).atStartOfDay(zone).toLocalDateTime()
            val weekEnd = today.plusDays(1).atStartOfDay(zone).toLocalDateTime()
            val grouped = runCatching {
                client.aggregateGroupByPeriod(
                    AggregateGroupByPeriodRequest(
                        metrics = setOf(StepsRecord.COUNT_TOTAL),
                        timeRangeFilter = TimeRangeFilter.between(weekStart, weekEnd),
                        timeRangeSlicer = Period.ofDays(1)
                    )
                )
            }.getOrDefault(emptyList())

            val stepsByDate = grouped.associate { bucket ->
                bucket.startTime.toLocalDate() to (bucket.result[StepsRecord.COUNT_TOTAL] ?: 0L)
            }
            val bars = (6 downTo 0).map { daysAgo ->
                val date = today.minusDays(daysAgo.toLong())
                val letter = date.dayOfWeek.name.take(1)
                DailyStepsBar(
                    dayLetter = letter,
                    steps = if (daysAgo == 0) maxOf(steps, stepsByDate[date] ?: 0L) else (stepsByDate[date] ?: 0L),
                    isToday = daysAgo == 0
                )
            }

            _state.update {
                it.copy(
                    isAvailable = true,
                    hasPermissions = true,
                    isLoading = false,
                    steps = steps,
                    distanceKm = distanceKm,
                    moveMinutes = moveMin,
                    weeklySteps = bars,
                    statusMessage = "Synced · $steps steps · ${moveMin}m move"
                )
            }
        }.onFailure { err ->
            _state.update {
                it.copy(
                    isLoading = false,
                    statusMessage = "Sync error: ${err.message ?: "unavailable"}"
                )
            }
        }
    }

    fun openGoogleFitOrHealthConnect() {
        val fitIntent = appContext.packageManager.getLaunchIntentForPackage("com.google.android.apps.fitness")
            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (fitIntent != null) {
            runCatching { appContext.startActivity(fitIntent) }
            return
        }
        val hcIntent = Intent("androidx.health.ACTION_HEALTH_CONNECT_SETTINGS")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { appContext.startActivity(hcIntent) }
    }
}
