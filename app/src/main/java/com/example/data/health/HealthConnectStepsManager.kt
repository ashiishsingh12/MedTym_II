package com.example.data.health

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.aggregate.AggregateMetric
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.AggregateGroupByDurationRequest
import androidx.health.connect.client.request.AggregateGroupByPeriodRequest
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.time.TimeRangeFilter
import com.example.model.monthDateKeysForOffset
import com.example.model.todayDateKey
import com.example.model.weekDateKeysForOffset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.time.Duration
import java.time.LocalDate
import java.time.Period
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToLong

enum class StepsConnectionState {
    LOADING,
    SDK_UNAVAILABLE,
    PROVIDER_UPDATE_REQUIRED,
    PERMISSION_REQUIRED,
    CONNECTED
}

enum class StepHistoryPeriodMode(val label: String) {
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly")
}

data class HourlyStepBucket(
    val hour: Int,
    val shortLabel: String,
    val rangeLabel: String,
    val steps: Long
)

data class DailyStepBucket(
    val dateKey: String,
    val dayShort: String,
    val dayOfMonth: Int,
    val shortDateLabel: String,
    val steps: Long,
    val isToday: Boolean,
    val isFuture: Boolean
)

data class StepsDashboardSnapshot(
    val connectionState: StepsConnectionState = StepsConnectionState.LOADING,
    val todaySteps: Long = 0L,
    val distanceKm: Double = 0.0,
    val caloriesKcal: Long = 0L,
    val heartPoints: Long = 0L,
    val dailyGoal: Long = DEFAULT_DAILY_STEP_GOAL,
    val hasExtraFitnessPermissions: Boolean = true,
    val lastSyncedAtMillis: Long = 0L,
    val errorMessage: String? = null
) {
    val progressFraction: Float
        get() = if (dailyGoal <= 0L) 0f else (todaySteps.toFloat() / dailyGoal.toFloat()).coerceIn(0f, 1f)

    val progressPercent: Int
        get() = if (dailyGoal <= 0L) 0 else ((todaySteps * 100L) / dailyGoal).toInt().coerceAtLeast(0)

    companion object {
        const val DEFAULT_DAILY_STEP_GOAL = 8_000L
    }
}

data class StepsPeriodData(
    val totalSteps: Long = 0L,
    val hourlyBuckets: List<HourlyStepBucket> = emptyList(),
    val dailyBuckets: List<DailyStepBucket> = emptyList(),
    val errorMessage: String? = null
)

object HealthConnectStepsManager {
    private const val TAG = "HealthConnectSteps"
    private const val PROVIDER_PACKAGE_NAME = "com.google.android.apps.healthdata"
    private const val PREFS_NAME = "medtym_steps_prefs"
    private const val KEY_DAILY_GOAL = "daily_step_goal"

    private val PERM_READ_STEPS = HealthPermission.getReadPermission(StepsRecord::class)
    private val PERM_READ_DISTANCE = HealthPermission.getReadPermission(DistanceRecord::class)
    private val PERM_READ_ACTIVE_CALORIES = HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class)
    private val PERM_READ_EXERCISE = HealthPermission.getReadPermission(ExerciseSessionRecord::class)

    val READ_STEPS_PERMISSIONS: Set<String> = setOf(PERM_READ_STEPS)

    val READ_FITNESS_PERMISSIONS: Set<String> = setOf(
        PERM_READ_STEPS,
        PERM_READ_DISTANCE,
        PERM_READ_ACTIVE_CALORIES,
        PERM_READ_EXERCISE
    )

    fun createPermissionContract() = PermissionController.createRequestPermissionResultContract()

    fun getSavedDailyGoal(context: Context): Long {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getLong(KEY_DAILY_GOAL, StepsDashboardSnapshot.DEFAULT_DAILY_STEP_GOAL)
            .coerceIn(1_000L, 50_000L)
    }

    fun saveDailyGoal(context: Context, goal: Long) {
        val clamped = goal.coerceIn(1_000L, 50_000L)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putLong(KEY_DAILY_GOAL, clamped)
            .apply()
    }

    fun checkSdkState(context: Context): StepsConnectionState {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return StepsConnectionState.SDK_UNAVAILABLE
        }
        return try {
            when (HealthConnectClient.getSdkStatus(context, PROVIDER_PACKAGE_NAME)) {
                HealthConnectClient.SDK_AVAILABLE -> StepsConnectionState.PERMISSION_REQUIRED
                HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> StepsConnectionState.PROVIDER_UPDATE_REQUIRED
                else -> StepsConnectionState.SDK_UNAVAILABLE
            }
        } catch (t: Throwable) {
            Log.w(TAG, "Health Connect SDK check failed", t)
            StepsConnectionState.SDK_UNAVAILABLE
        }
    }

    fun openHealthConnectPlayStore(context: Context): Boolean {
        val uriString =
            "market://details?id=$PROVIDER_PACKAGE_NAME&url=healthconnect%3A%2F%2Fonboarding"
        val marketIntent = Intent(Intent.ACTION_VIEW).apply {
            setPackage("com.android.vending")
            data = Uri.parse(uriString)
            putExtra("overlay", true)
            putExtra("callerId", context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(marketIntent)
            true
        } catch (_: Exception) {
            val webIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://play.google.com/store/apps/details?id=$PROVIDER_PACKAGE_NAME")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(webIntent)
                true
            } catch (_: Exception) {
                false
            }
        }
    }

    fun openHealthConnectSettings(context: Context): Boolean {
        return try {
            val intent = Intent(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    suspend fun loadDashboardSnapshot(context: Context): StepsDashboardSnapshot = withContext(Dispatchers.IO) {
        val goal = getSavedDailyGoal(context)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return@withContext StepsDashboardSnapshot(
                connectionState = StepsConnectionState.SDK_UNAVAILABLE,
                dailyGoal = goal
            )
        }
        val sdkState = checkSdkState(context)
        if (sdkState != StepsConnectionState.PERMISSION_REQUIRED) {
            return@withContext StepsDashboardSnapshot(
                connectionState = sdkState,
                dailyGoal = goal
            )
        }
        return@withContext loadDashboardSnapshotApi26(context, goal)
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private suspend fun loadDashboardSnapshotApi26(
        context: Context,
        goal: Long
    ): StepsDashboardSnapshot {
        return try {
            val client = HealthConnectClient.getOrCreate(context)
            val granted = client.permissionController.getGrantedPermissions()
            if (!granted.containsAll(READ_STEPS_PERMISSIONS)) {
                return StepsDashboardSnapshot(
                    connectionState = StepsConnectionState.PERMISSION_REQUIRED,
                    dailyGoal = goal
                )
            }
            val today = LocalDate.now()
            val start = today.atStartOfDay()
            val end = today.plusDays(1).atStartOfDay()

            val metricsToRead = LinkedHashSet<AggregateMetric<*>>().apply {
                add(StepsRecord.COUNT_TOTAL)
                if (PERM_READ_DISTANCE in granted) add(DistanceRecord.DISTANCE_TOTAL)
                if (PERM_READ_ACTIVE_CALORIES in granted) add(ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL)
                if (PERM_READ_EXERCISE in granted) add(ExerciseSessionRecord.EXERCISE_DURATION_TOTAL)
            }

            val response = client.aggregate(
                AggregateRequest(
                    metrics = metricsToRead,
                    timeRangeFilter = TimeRangeFilter.between(start, end)
                )
            )
            val steps = (response[StepsRecord.COUNT_TOTAL] ?: 0L).coerceAtLeast(0L)
            val distanceKm = if (PERM_READ_DISTANCE in granted) {
                (response[DistanceRecord.DISTANCE_TOTAL]?.inKilometers ?: 0.0).coerceAtLeast(0.0)
            } else {
                0.0
            }
            val caloriesKcal = if (PERM_READ_ACTIVE_CALORIES in granted) {
                (response[ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL]?.inKilocalories ?: 0.0)
                    .roundToLong()
                    .coerceAtLeast(0L)
            } else {
                0L
            }
            val heartPoints = if (PERM_READ_EXERCISE in granted) {
                (response[ExerciseSessionRecord.EXERCISE_DURATION_TOTAL]?.toMinutes() ?: 0L)
                    .coerceAtLeast(0L)
            } else {
                0L
            }

            StepsDashboardSnapshot(
                connectionState = StepsConnectionState.CONNECTED,
                todaySteps = steps,
                distanceKm = distanceKm,
                caloriesKcal = caloriesKcal,
                heartPoints = heartPoints,
                dailyGoal = goal,
                hasExtraFitnessPermissions = granted.containsAll(READ_FITNESS_PERMISSIONS),
                lastSyncedAtMillis = System.currentTimeMillis()
            )
        } catch (e: SecurityException) {
            StepsDashboardSnapshot(
                connectionState = StepsConnectionState.PERMISSION_REQUIRED,
                dailyGoal = goal
            )
        } catch (e: Exception) {
            Log.w(TAG, "Failed to aggregate today's steps from Health Connect", e)
            StepsDashboardSnapshot(
                connectionState = StepsConnectionState.CONNECTED,
                todaySteps = 0L,
                dailyGoal = goal,
                lastSyncedAtMillis = System.currentTimeMillis(),
                errorMessage = e.localizedMessage ?: "Unable to read steps from Health Connect."
            )
        }
    }

    suspend fun loadDailyHourlySteps(
        context: Context,
        dateKey: String
    ): StepsPeriodData = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return@withContext StepsPeriodData(hourlyBuckets = emptyHourlyBuckets())
        }
        loadDailyHourlyStepsApi26(context, dateKey)
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private suspend fun loadDailyHourlyStepsApi26(
        context: Context,
        dateKey: String
    ): StepsPeriodData {
        val emptyHours = emptyHourlyBuckets()
        return try {
            val client = HealthConnectClient.getOrCreate(context)
            val granted = client.permissionController.getGrantedPermissions()
            if (!granted.containsAll(READ_STEPS_PERMISSIONS)) {
                return StepsPeriodData(hourlyBuckets = emptyHours)
            }
            val localDate = runCatching { LocalDate.parse(dateKey) }.getOrElse { LocalDate.now() }
            val start = localDate.atStartOfDay()
            val end = localDate.plusDays(1).atStartOfDay()

            val totalResp = client.aggregate(
                AggregateRequest(
                    metrics = setOf(StepsRecord.COUNT_TOTAL),
                    timeRangeFilter = TimeRangeFilter.between(start, end)
                )
            )
            val dayTotal = (totalResp[StepsRecord.COUNT_TOTAL] ?: 0L).coerceAtLeast(0L)

            val grouped = client.aggregateGroupByDuration(
                AggregateGroupByDurationRequest(
                    metrics = setOf(StepsRecord.COUNT_TOTAL),
                    timeRangeFilter = TimeRangeFilter.between(start, end),
                    timeRangeSlicer = Duration.ofHours(1L)
                )
            )

            val zone = ZoneId.systemDefault()
            val stepsByHour = LongArray(24)
            grouped.forEach { bucket ->
                val zonedStart = bucket.startTime.atZone(zone)
                if (zonedStart.toLocalDate() == localDate) {
                    val hr = zonedStart.hour.coerceIn(0, 23)
                    stepsByHour[hr] += (bucket.result[StepsRecord.COUNT_TOTAL] ?: 0L).coerceAtLeast(0L)
                }
            }

            val buckets = emptyHours.map { template ->
                template.copy(steps = stepsByHour[template.hour])
            }
            val effectiveTotal = if (dayTotal > 0L) dayTotal else stepsByHour.sum()
            StepsPeriodData(
                totalSteps = effectiveTotal,
                hourlyBuckets = buckets
            )
        } catch (e: Exception) {
            Log.w(TAG, "Failed to aggregate hourly steps for $dateKey", e)
            StepsPeriodData(
                hourlyBuckets = emptyHours,
                errorMessage = e.localizedMessage ?: "Failed to read hourly steps."
            )
        }
    }

    suspend fun loadWeeklyDailySteps(
        context: Context,
        weekOffset: Int
    ): StepsPeriodData = withContext(Dispatchers.IO) {
        val keys = weekDateKeysForOffset(weekOffset)
        loadPeriodBuckets(context, keys)
    }

    suspend fun loadMonthlyDailySteps(
        context: Context,
        monthOffset: Int
    ): StepsPeriodData = withContext(Dispatchers.IO) {
        val keys = monthDateKeysForOffset(monthOffset)
        loadPeriodBuckets(context, keys)
    }

    private suspend fun loadPeriodBuckets(
        context: Context,
        dateKeys: List<String>
    ): StepsPeriodData {
        val todayKey = todayDateKey()
        val templateBuckets = buildEmptyDailyBuckets(dateKeys, todayKey)
        if (dateKeys.isEmpty() || Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return StepsPeriodData(dailyBuckets = templateBuckets)
        }
        return loadPeriodBucketsApi26(context, dateKeys, templateBuckets)
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private suspend fun loadPeriodBucketsApi26(
        context: Context,
        dateKeys: List<String>,
        templateBuckets: List<DailyStepBucket>
    ): StepsPeriodData {
        return try {
            val client = HealthConnectClient.getOrCreate(context)
            val granted = client.permissionController.getGrantedPermissions()
            if (!granted.containsAll(READ_STEPS_PERMISSIONS)) {
                return StepsPeriodData(dailyBuckets = templateBuckets)
            }
            val startDate = LocalDate.parse(dateKeys.first())
            val endDate = LocalDate.parse(dateKeys.last()).plusDays(1)
            val grouped = client.aggregateGroupByPeriod(
                AggregateGroupByPeriodRequest(
                    metrics = setOf(StepsRecord.COUNT_TOTAL),
                    timeRangeFilter = TimeRangeFilter.between(
                        startDate.atStartOfDay(),
                        endDate.atStartOfDay()
                    ),
                    timeRangeSlicer = Period.ofDays(1)
                )
            )
            val formatter = DateTimeFormatter.ISO_LOCAL_DATE
            val stepsByDate = HashMap<String, Long>()
            grouped.forEach { bucket ->
                val key = bucket.startTime.toLocalDate().format(formatter)
                stepsByDate[key] = (bucket.result[StepsRecord.COUNT_TOTAL] ?: 0L).coerceAtLeast(0L)
            }
            val populated = templateBuckets.map { item ->
                item.copy(steps = stepsByDate[item.dateKey] ?: 0L)
            }
            StepsPeriodData(
                totalSteps = populated.sumOf { it.steps },
                dailyBuckets = populated
            )
        } catch (e: Exception) {
            Log.w(TAG, "Failed to aggregate period steps", e)
            StepsPeriodData(
                dailyBuckets = templateBuckets,
                errorMessage = e.localizedMessage ?: "Failed to load steps history."
            )
        }
    }

    private fun emptyHourlyBuckets(): List<HourlyStepBucket> = (0 until 24).map { hr ->
        HourlyStepBucket(
            hour = hr,
            shortLabel = formatHourShort(hr),
            rangeLabel = "${formatHourRange(hr)} – ${formatHourRange((hr + 1) % 24)}",
            steps = 0L
        )
    }

    private fun buildEmptyDailyBuckets(
        dateKeys: List<String>,
        todayKey: String
    ): List<DailyStepBucket> {
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val dayFmt = SimpleDateFormat("EEE", Locale.US)
        val dateFmt = SimpleDateFormat("d MMM", Locale.US)
        val domFmt = SimpleDateFormat("d", Locale.US)
        return dateKeys.map { key ->
            val parsed = runCatching { parser.parse(key) }.getOrNull()
            DailyStepBucket(
                dateKey = key,
                dayShort = parsed?.let { dayFmt.format(it) } ?: "",
                dayOfMonth = parsed?.let { domFmt.format(it).toIntOrNull() } ?: 1,
                shortDateLabel = parsed?.let { dateFmt.format(it) } ?: key,
                steps = 0L,
                isToday = key == todayKey,
                isFuture = key > todayKey
            )
        }
    }

    private fun formatHourShort(hour: Int): String = when (hour) {
        0 -> "12a"
        12 -> "12p"
        in 1..11 -> "${hour}a"
        else -> "${hour - 12}p"
    }

    private fun formatHourRange(hour: Int): String = when (hour) {
        0 -> "12 AM"
        12 -> "12 PM"
        in 1..11 -> "$hour AM"
        else -> "${hour - 12} PM"
    }
}
