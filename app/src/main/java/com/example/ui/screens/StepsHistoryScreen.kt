package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.health.DailyStepBucket
import com.example.data.health.HealthConnectStepsManager
import com.example.data.health.HourlyStepBucket
import com.example.data.health.StepHistoryPeriodMode
import com.example.data.health.StepsConnectionState
import com.example.data.health.StepsDashboardSnapshot
import com.example.data.health.StepsPeriodData
import com.example.model.formatFullDisplayDate
import com.example.model.formatMonthYearLabel
import com.example.model.formatWeekRangeLabel
import com.example.model.shiftDateKey
import com.example.model.todayDateKey
import com.example.model.weekDateKeysForOffset
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenDark
import java.text.NumberFormat
import kotlin.math.ceil
import kotlin.math.max

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StepsHistoryScreen(
    stepsState: StepsDashboardSnapshot,
    refreshNonce: Int,
    onBack: () -> Unit,
    onConnectHealthConnect: () -> Unit,
    onInstallHealthConnect: () -> Unit,
    onOpenHealthConnectSettings: () -> Unit,
    onUpdateDailyGoal: (Long) -> Unit,
    onRefreshDashboard: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val dark = isSystemInDarkTheme()
    val goalGreen = if (dark) SuccessGreenDark else SuccessGreen
    val numberFmt = remember { NumberFormat.getIntegerInstance() }
    val todayKey = remember { todayDateKey() }

    var selectedMode by remember { mutableStateOf(StepHistoryPeriodMode.DAILY) }
    var dayOffset by remember { mutableIntStateOf(0) }
    var weekOffset by remember { mutableIntStateOf(0) }
    var monthOffset by remember { mutableIntStateOf(0) }

    var periodData by remember { mutableStateOf(StepsPeriodData()) }
    var isLoadingPeriod by remember { mutableStateOf(false) }
    var selectedHourIndex by remember { mutableStateOf<Int?>(null) }
    var selectedDayIndex by remember { mutableStateOf<Int?>(null) }
    var showGoalDialog by remember { mutableStateOf(false) }

    val selectedDateKey = remember(todayKey, dayOffset) { shiftDateKey(todayKey, dayOffset) }

    LaunchedEffect(
        stepsState.connectionState,
        selectedMode,
        dayOffset,
        weekOffset,
        monthOffset,
        refreshNonce
    ) {
        selectedHourIndex = null
        selectedDayIndex = null
        if (stepsState.connectionState != StepsConnectionState.CONNECTED) {
            isLoadingPeriod = false
            periodData = when (selectedMode) {
                StepHistoryPeriodMode.DAILY ->
                    HealthConnectStepsManager.loadDailyHourlySteps(context, selectedDateKey)
                StepHistoryPeriodMode.WEEKLY ->
                    HealthConnectStepsManager.loadWeeklyDailySteps(context, weekOffset)
                StepHistoryPeriodMode.MONTHLY ->
                    HealthConnectStepsManager.loadMonthlyDailySteps(context, monthOffset)
            }
            return@LaunchedEffect
        }
        isLoadingPeriod = true
        periodData = when (selectedMode) {
            StepHistoryPeriodMode.DAILY ->
                HealthConnectStepsManager.loadDailyHourlySteps(context, selectedDateKey)
            StepHistoryPeriodMode.WEEKLY ->
                HealthConnectStepsManager.loadWeeklyDailySteps(context, weekOffset)
            StepHistoryPeriodMode.MONTHLY ->
                HealthConnectStepsManager.loadMonthlyDailySteps(context, monthOffset)
        }
        isLoadingPeriod = false
    }

    val periodLabel = remember(selectedMode, dayOffset, weekOffset, monthOffset, selectedDateKey) {
        when (selectedMode) {
            StepHistoryPeriodMode.DAILY -> formatFullDisplayDate(selectedDateKey)
            StepHistoryPeriodMode.WEEKLY -> {
                val range = formatWeekRangeLabel(weekDateKeysForOffset(weekOffset))
                when (weekOffset) {
                    0 -> "This Week ($range)"
                    -1 -> "Last Week ($range)"
                    else -> range
                }
            }
            StepHistoryPeriodMode.MONTHLY -> formatMonthYearLabel(monthOffset)
        }
    }

    val canStepForward = when (selectedMode) {
        StepHistoryPeriodMode.DAILY -> dayOffset < 0
        StepHistoryPeriodMode.WEEKLY -> weekOffset < 0
        StepHistoryPeriodMode.MONTHLY -> monthOffset < 0
    }

    val dailyGoal = stepsState.dailyGoal.coerceAtLeast(1_000L)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("steps_history_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Header Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("steps_history_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Dashboard"
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Column {
                        Text(
                            text = "Steps Activity",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Google Health Connect",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { showGoalDialog = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("steps_edit_goal_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Flag,
                            contentDescription = "Set daily step goal",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = onRefreshDashboard,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("steps_history_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Sync steps"
                        )
                    }
                    IconButton(
                        onClick = onOpenHealthConnectSettings,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("steps_health_connect_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = "Health Connect Settings"
                        )
                    }
                }
            }
        }

        // 2. Connection banner if permission/provider isn't ready
        if (stepsState.connectionState != StepsConnectionState.CONNECTED) {
            item {
                HealthConnectStatusCard(
                    connectionState = stepsState.connectionState,
                    onConnect = onConnectHealthConnect,
                    onInstallProvider = onInstallHealthConnect
                )
            }
        }

        // 3. Google Fit-style Daily / Weekly / Monthly segmented switcher
        item {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier.fillMaxWidth()
            ) {
                StepHistoryPeriodMode.entries.forEachIndexed { index, mode ->
                    SegmentedButton(
                        selected = selectedMode == mode,
                        onClick = { selectedMode = mode },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = StepHistoryPeriodMode.entries.size
                        ),
                        modifier = Modifier.testTag("steps_mode_${mode.name.lowercase()}")
                    ) {
                        Text(
                            text = mode.label,
                            fontWeight = if (selectedMode == mode) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }

        // 4. Period Navigator (< Date / Week / Month >)
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = {
                            when (selectedMode) {
                                StepHistoryPeriodMode.DAILY -> dayOffset -= 1
                                StepHistoryPeriodMode.WEEKLY -> weekOffset -= 1
                                StepHistoryPeriodMode.MONTHLY -> monthOffset -= 1
                            }
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("steps_prev_period_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ChevronLeft,
                            contentDescription = "Previous period"
                        )
                    }
                    Text(
                        text = periodLabel,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            if (canStepForward) {
                                when (selectedMode) {
                                    StepHistoryPeriodMode.DAILY -> dayOffset += 1
                                    StepHistoryPeriodMode.WEEKLY -> weekOffset += 1
                                    StepHistoryPeriodMode.MONTHLY -> monthOffset += 1
                                }
                            }
                        },
                        enabled = canStepForward,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("steps_next_period_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ChevronRight,
                            contentDescription = "Next period"
                        )
                    }
                }
            }
        }

        // 5. Hero Totals + Chart Card (Google Fit layout)
        item {
            val activeBuckets = periodData.dailyBuckets.filter { !it.isFuture }
            val avgPerDay = if (activeBuckets.isNotEmpty()) {
                activeBuckets.sumOf { it.steps } / activeBuckets.size
            } else 0L
            val goalsMetCount = activeBuckets.count { it.steps >= dailyGoal }
            val heroProgress = when (selectedMode) {
                StepHistoryPeriodMode.DAILY ->
                    (periodData.totalSteps.toFloat() / dailyGoal.toFloat()).coerceIn(0f, 1f)
                StepHistoryPeriodMode.WEEKLY, StepHistoryPeriodMode.MONTHLY ->
                    (avgPerDay.toFloat() / dailyGoal.toFloat()).coerceIn(0f, 1f)
            }
            val heroPercent = when (selectedMode) {
                StepHistoryPeriodMode.DAILY ->
                    ((periodData.totalSteps * 100L) / dailyGoal).toInt().coerceAtLeast(0)
                StepHistoryPeriodMode.WEEKLY, StepHistoryPeriodMode.MONTHLY ->
                    ((avgPerDay * 100L) / dailyGoal).toInt().coerceAtLeast(0)
            }

            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("steps_chart_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when (selectedMode) {
                                    StepHistoryPeriodMode.DAILY -> "Total Steps"
                                    StepHistoryPeriodMode.WEEKLY -> "Weekly Total"
                                    StepHistoryPeriodMode.MONTHLY -> "Monthly Total"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = numberFmt.format(periodData.totalSteps),
                                style = MaterialTheme.typography.headlineLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.testTag("steps_period_total_text")
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            when (selectedMode) {
                                StepHistoryPeriodMode.DAILY -> {
                                    Text(
                                        text = "Daily Goal: ${numberFmt.format(dailyGoal)} steps",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StepHistoryPeriodMode.WEEKLY, StepHistoryPeriodMode.MONTHLY -> {
                                    Text(
                                        text = "Daily avg: ${numberFmt.format(avgPerDay)} • Goals met: $goalsMetCount/${activeBuckets.size} days",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(64.dp)
                        ) {
                            CircularProgressIndicator(
                                progress = { heroProgress },
                                modifier = Modifier.fillMaxSize(),
                                color = if (heroPercent >= 100) goalGreen else MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                strokeWidth = 6.dp,
                                strokeCap = StrokeCap.Round
                            )
                            Text(
                                text = "${heroPercent.coerceAtMost(999)}%",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (heroPercent >= 100) goalGreen else MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    // Selected bar tooltip banner
                    if (selectedMode == StepHistoryPeriodMode.DAILY && selectedHourIndex != null) {
                        val hrBucket = periodData.hourlyBuckets.getOrNull(selectedHourIndex!!)
                        if (hrBucket != null) {
                            SelectedBarCallout(
                                title = hrBucket.rangeLabel,
                                valueText = "${numberFmt.format(hrBucket.steps)} steps"
                            )
                        }
                    } else if (selectedMode != StepHistoryPeriodMode.DAILY && selectedDayIndex != null) {
                        val dayBucket = periodData.dailyBuckets.getOrNull(selectedDayIndex!!)
                        if (dayBucket != null) {
                            SelectedBarCallout(
                                title = "${dayBucket.dayShort}, ${dayBucket.shortDateLabel}",
                                valueText = "${numberFmt.format(dayBucket.steps)} steps",
                                actionLabel = if (!dayBucket.isFuture) "Hourly View" else null,
                                onActionClick = if (!dayBucket.isFuture) {
                                    {
                                        dayOffset = daysBetweenDateKeys(todayKey, dayBucket.dateKey)
                                        selectedMode = StepHistoryPeriodMode.DAILY
                                    }
                                } else null
                            )
                        }
                    }

                    if (isLoadingPeriod) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(210.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    } else {
                        when (selectedMode) {
                            StepHistoryPeriodMode.DAILY -> {
                                DailyHourlyStepsChart(
                                    buckets = periodData.hourlyBuckets,
                                    selectedHour = selectedHourIndex,
                                    onSelectHour = { selectedHourIndex = it }
                                )
                            }
                            StepHistoryPeriodMode.WEEKLY -> {
                                WeeklyStepsBarChart(
                                    buckets = periodData.dailyBuckets,
                                    dailyGoal = dailyGoal,
                                    selectedIndex = selectedDayIndex,
                                    goalGreen = goalGreen,
                                    onSelectIndex = { selectedDayIndex = it }
                                )
                            }
                            StepHistoryPeriodMode.MONTHLY -> {
                                MonthlyStepsBarChart(
                                    buckets = periodData.dailyBuckets,
                                    dailyGoal = dailyGoal,
                                    selectedIndex = selectedDayIndex,
                                    goalGreen = goalGreen,
                                    onSelectIndex = { selectedDayIndex = it }
                                )
                            }
                        }
                    }
                }
            }
        }

        // 6. Chronological Breakdown List
        item {
            Text(
                text = when (selectedMode) {
                    StepHistoryPeriodMode.DAILY -> "Hourly Breakdown"
                    StepHistoryPeriodMode.WEEKLY -> "Daily Breakdown"
                    StepHistoryPeriodMode.MONTHLY -> "Month Log"
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        if (selectedMode == StepHistoryPeriodMode.DAILY) {
            val activeHours = periodData.hourlyBuckets.filter { it.steps > 0L }.reversed()
            if (activeHours.isEmpty()) {
                item {
                    EmptyStepsBreakdownCard(
                        title = if (stepsState.connectionState == StepsConnectionState.CONNECTED) {
                            "No steps recorded for this day"
                        } else {
                            "Connect Google Health Connect to see hourly activity"
                        },
                        subtitle = if (stepsState.connectionState == StepsConnectionState.CONNECTED) {
                            "Steps synced to Health Connect (from Google Fit or phone sensors) will appear hour-by-hour here."
                        } else {
                            "Grant Read Steps permission above to display your real hourly activity."
                        }
                    )
                }
            } else {
                val maxHourly = max(1L, activeHours.maxOf { it.steps })
                items(activeHours, key = { it.hour }) { bucket ->
                    HourlyBreakdownRow(
                        bucket = bucket,
                        maxHourlySteps = maxHourly,
                        numberFmt = numberFmt
                    )
                }
            }
        } else {
            val visibleDays = periodData.dailyBuckets.filter { !it.isFuture }.reversed()
            if (visibleDays.isEmpty()) {
                item {
                    EmptyStepsBreakdownCard(
                        title = "No days in range yet",
                        subtitle = "Navigate to an earlier period to view historical steps."
                    )
                }
            } else {
                items(visibleDays, key = { it.dateKey }) { bucket ->
                    DailyBucketBreakdownRow(
                        bucket = bucket,
                        dailyGoal = dailyGoal,
                        goalGreen = goalGreen,
                        numberFmt = numberFmt,
                        onClick = {
                            dayOffset = daysBetweenDateKeys(todayKey, bucket.dateKey)
                            selectedMode = StepHistoryPeriodMode.DAILY
                        }
                    )
                }
            }
        }
    }

    if (showGoalDialog) {
        DailyStepGoalDialog(
            currentGoal = dailyGoal,
            onDismiss = { showGoalDialog = false },
            onSaveGoal = { newGoal ->
                onUpdateDailyGoal(newGoal)
                showGoalDialog = false
            }
        )
    }
}

@Composable
private fun HealthConnectStatusCard(
    connectionState: StepsConnectionState,
    onConnect: () -> Unit,
    onInstallProvider: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.DirectionsWalk,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = when (connectionState) {
                        StepsConnectionState.PERMISSION_REQUIRED -> "Connect Google Health Connect"
                        StepsConnectionState.PROVIDER_UPDATE_REQUIRED -> "Health Connect App Update Required"
                        else -> "Health Connect Unavailable"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
            Text(
                text = when (connectionState) {
                    StepsConnectionState.PERMISSION_REQUIRED ->
                        "Allow Medtym to read Steps from Google Health Connect to view your Daily, Weekly, and Monthly activity like Google Fit."
                    StepsConnectionState.PROVIDER_UPDATE_REQUIRED ->
                        "Install or update the official Health Connect app from Google Play Store to sync step records."
                    else ->
                        "Health Connect is not supported on this device (requires Android 9+ and Health Connect)."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            when (connectionState) {
                StepsConnectionState.PERMISSION_REQUIRED -> {
                    Button(
                        onClick = onConnect,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("steps_screen_connect_button")
                    ) {
                        Text("Allow Health Connect Access")
                    }
                }
                StepsConnectionState.PROVIDER_UPDATE_REQUIRED -> {
                    Button(
                        onClick = onInstallProvider,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("steps_screen_install_button")
                    ) {
                        Text("Open Play Store")
                    }
                }
                else -> Unit
            }
        }
    }
}

@Composable
private fun SelectedBarCallout(
    title: String,
    valueText: String,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            if (actionLabel != null && onActionClick != null) {
                TextButton(onClick = onActionClick) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
private fun DailyHourlyStepsChart(
    buckets: List<HourlyStepBucket>,
    selectedHour: Int?,
    onSelectHour: (Int) -> Unit
) {
    val safeBuckets = if (buckets.size == 24) buckets else emptyList()
    val maxSteps = max(500L, safeBuckets.maxOfOrNull { it.steps } ?: 500L)
    val niceMax = ceil(maxSteps / 500.0).toLong() * 500L
    val primaryColor = MaterialTheme.colorScheme.primary
    val selectedColor = MaterialTheme.colorScheme.tertiary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(185.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            // Left Y-axis scale
            Column(
                modifier = Modifier
                    .height(175.dp)
                    .padding(end = 6.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = compactStepCount(niceMax),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = compactStepCount(niceMax / 2),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "0",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(175.dp)
                    .pointerInput(safeBuckets) {
                        detectTapGestures { offset ->
                            if (safeBuckets.isNotEmpty() && size.width > 0) {
                                val index = ((offset.x / size.width) * safeBuckets.size)
                                    .toInt()
                                    .coerceIn(0, safeBuckets.lastIndex)
                                onSelectHour(index)
                            }
                        }
                    }
            ) {
                val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                listOf(0.05f, 0.5f, 0.98f).forEach { yFrac ->
                    val y = size.height * yFrac
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = if (yFrac < 0.9f) dash else null
                    )
                }

                val slotWidth = size.width / 24f
                val barWidth = (slotWidth * 0.58f).coerceAtLeast(4f)
                val bottomY = size.height * 0.98f
                val maxBarHeight = size.height * 0.90f

                safeBuckets.forEachIndexed { idx, bucket ->
                    val left = idx * slotWidth + (slotWidth - barWidth) / 2f
                    // Background slot hint
                    drawRoundRect(
                        color = trackColor.copy(alpha = 0.35f),
                        topLeft = Offset(left, bottomY - maxBarHeight),
                        size = Size(barWidth, maxBarHeight),
                        cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                    )
                    if (bucket.steps > 0L) {
                        val frac = (bucket.steps.toFloat() / niceMax.toFloat()).coerceIn(0.04f, 1f)
                        val barH = maxBarHeight * frac
                        val barColor = if (selectedHour == idx) selectedColor else primaryColor
                        drawRoundRect(
                            color = barColor,
                            topLeft = Offset(left, bottomY - barH),
                            size = Size(barWidth, barH),
                            cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                        )
                    }
                }
            }
        }

        // X-axis key hour ticks like Google Fit
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 28.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            listOf("12a", "6a", "12p", "6p", "11p").forEach { tick ->
                Text(
                    text = tick,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun WeeklyStepsBarChart(
    buckets: List<DailyStepBucket>,
    dailyGoal: Long,
    selectedIndex: Int?,
    goalGreen: Color,
    onSelectIndex: (Int) -> Unit
) {
    val maxData = buckets.maxOfOrNull { it.steps } ?: 0L
    val chartMax = max(dailyGoal + 1000L, ceil(max(maxData, dailyGoal) / 1000.0).toLong() * 1000L)
    val primaryColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
    val goalLineColor = goalGreen.copy(alpha = 0.78f)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            Column(
                modifier = Modifier
                    .height(180.dp)
                    .padding(end = 6.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = compactStepCount(chartMax),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = compactStepCount(dailyGoal),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = goalGreen
                )
                Text(
                    text = "0",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(180.dp)
                    .pointerInput(buckets) {
                        detectTapGestures { offset ->
                            if (buckets.isNotEmpty() && size.width > 0) {
                                val idx = ((offset.x / size.width) * buckets.size)
                                    .toInt()
                                    .coerceIn(0, buckets.lastIndex)
                                onSelectIndex(idx)
                            }
                        }
                    }
            ) {
                val count = max(1, buckets.size)
                val slotWidth = size.width / count.toFloat()
                val barWidth = (slotWidth * 0.44f).coerceIn(10f, 36.dp.toPx())
                val bottomY = size.height * 0.96f
                val maxBarH = size.height * 0.88f

                // Baseline
                drawLine(
                    color = gridColor,
                    start = Offset(0f, bottomY),
                    end = Offset(size.width, bottomY),
                    strokeWidth = 1.dp.toPx()
                )

                buckets.forEachIndexed { idx, bucket ->
                    val left = idx * slotWidth + (slotWidth - barWidth) / 2f
                    // Background track
                    drawRoundRect(
                        color = trackColor.copy(alpha = if (bucket.isFuture) 0.25f else 0.55f),
                        topLeft = Offset(left, bottomY - maxBarH),
                        size = Size(barWidth, maxBarH),
                        cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                    )
                    if (bucket.steps > 0L) {
                        val frac = (bucket.steps.toFloat() / chartMax.toFloat()).coerceIn(0.05f, 1f)
                        val barH = maxBarH * frac
                        val color = when {
                            bucket.steps >= dailyGoal -> goalGreen
                            selectedIndex == idx -> primaryColor
                            else -> primaryColor.copy(alpha = 0.82f)
                        }
                        drawRoundRect(
                            color = color,
                            topLeft = Offset(left, bottomY - barH),
                            size = Size(barWidth, barH),
                            cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                        )
                    }
                }

                // Dashed goal line on top
                val goalFrac = (dailyGoal.toFloat() / chartMax.toFloat()).coerceIn(0.05f, 0.98f)
                val goalY = bottomY - (maxBarH * goalFrac)
                drawLine(
                    color = goalLineColor,
                    start = Offset(0f, goalY),
                    end = Offset(size.width, goalY),
                    strokeWidth = 1.6.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                )
            }
        }

        // Day labels row (Mon..Sun + date number)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 28.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            buckets.forEachIndexed { idx, bucket ->
                val isSelected = selectedIndex == idx
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            when {
                                isSelected -> MaterialTheme.colorScheme.primaryContainer
                                bucket.isToday -> MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                                else -> Color.Transparent
                            }
                        )
                        .clickable { onSelectIndex(idx) }
                        .padding(vertical = 4.dp)
                ) {
                    Text(
                        text = bucket.dayShort.take(1),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (bucket.isToday || isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (bucket.isToday || isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = bucket.dayOfMonth.toString(),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = if (bucket.isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun MonthlyStepsBarChart(
    buckets: List<DailyStepBucket>,
    dailyGoal: Long,
    selectedIndex: Int?,
    goalGreen: Color,
    onSelectIndex: (Int) -> Unit
) {
    val maxData = buckets.maxOfOrNull { it.steps } ?: 0L
    val chartMax = max(dailyGoal + 1000L, ceil(max(maxData, dailyGoal) / 1000.0).toLong() * 1000L)
    val primaryColor = MaterialTheme.colorScheme.primary
    val selectedColor = MaterialTheme.colorScheme.tertiary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
    val goalLineColor = goalGreen.copy(alpha = 0.78f)

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            Column(
                modifier = Modifier
                    .height(180.dp)
                    .padding(end = 6.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = compactStepCount(chartMax),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = compactStepCount(dailyGoal),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = goalGreen
                )
                Text(
                    text = "0",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(180.dp)
                    .pointerInput(buckets) {
                        detectTapGestures { offset ->
                            if (buckets.isNotEmpty() && size.width > 0) {
                                val idx = ((offset.x / size.width) * buckets.size)
                                    .toInt()
                                    .coerceIn(0, buckets.lastIndex)
                                onSelectIndex(idx)
                            }
                        }
                    }
            ) {
                val count = max(1, buckets.size)
                val slotWidth = size.width / count.toFloat()
                val barWidth = (slotWidth * 0.56f).coerceAtLeast(3f)
                val bottomY = size.height * 0.96f
                val maxBarH = size.height * 0.88f

                drawLine(
                    color = gridColor,
                    start = Offset(0f, bottomY),
                    end = Offset(size.width, bottomY),
                    strokeWidth = 1.dp.toPx()
                )

                buckets.forEachIndexed { idx, bucket ->
                    val left = idx * slotWidth + (slotWidth - barWidth) / 2f
                    drawRoundRect(
                        color = trackColor.copy(alpha = if (bucket.isFuture) 0.2f else 0.45f),
                        topLeft = Offset(left, bottomY - maxBarH),
                        size = Size(barWidth, maxBarH),
                        cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                    )
                    if (bucket.steps > 0L) {
                        val frac = (bucket.steps.toFloat() / chartMax.toFloat()).coerceIn(0.05f, 1f)
                        val barH = maxBarH * frac
                        val barColor = when {
                            selectedIndex == idx -> selectedColor
                            bucket.steps >= dailyGoal -> goalGreen
                            else -> primaryColor
                        }
                        drawRoundRect(
                            color = barColor,
                            topLeft = Offset(left, bottomY - barH),
                            size = Size(barWidth, barH),
                            cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                        )
                    }
                }

                val goalFrac = (dailyGoal.toFloat() / chartMax.toFloat()).coerceIn(0.05f, 0.98f)
                val goalY = bottomY - (maxBarH * goalFrac)
                drawLine(
                    color = goalLineColor,
                    start = Offset(0f, goalY),
                    end = Offset(size.width, goalY),
                    strokeWidth = 1.6.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                )
            }
        }

        val lastDay = buckets.lastOrNull()?.dayOfMonth ?: 30
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 28.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            listOf("1", "7", "14", "21", lastDay.toString()).forEach { label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun HourlyBreakdownRow(
    bucket: HourlyStepBucket,
    maxHourlySteps: Long,
    numberFmt: NumberFormat
) {
    val frac = (bucket.steps.toFloat() / maxHourlySteps.coerceAtLeast(1L).toFloat()).coerceIn(0.04f, 1f)
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = bucket.rangeLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${numberFmt.format(bucket.steps)} steps",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            LinearProgressIndicator(
                progress = { frac },
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                strokeCap = StrokeCap.Round,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
            )
        }
    }
}

@Composable
private fun DailyBucketBreakdownRow(
    bucket: DailyStepBucket,
    dailyGoal: Long,
    goalGreen: Color,
    numberFmt: NumberFormat,
    onClick: () -> Unit
) {
    val metGoal = bucket.steps >= dailyGoal
    val accent = if (metGoal) goalGreen else MaterialTheme.colorScheme.primary
    val frac = (bucket.steps.toFloat() / dailyGoal.toFloat()).coerceIn(0f, 1f)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (bucket.isToday) accent.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.14f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (metGoal) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "Goal reached",
                                tint = goalGreen,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.DirectionsWalk,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = if (bucket.isToday) "Today • ${bucket.shortDateLabel}"
                            else "${bucket.dayShort} • ${bucket.shortDateLabel}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (metGoal) "Goal reached" else "${((bucket.steps * 100L) / dailyGoal).toInt()}% of goal",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (metGoal) goalGreen else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Text(
                    text = "${numberFmt.format(bucket.steps)} steps",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
            }

            LinearProgressIndicator(
                progress = { frac },
                color = accent,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                strokeCap = StrokeCap.Round,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
            )
        }
    }
}

@Composable
private fun EmptyStepsBreakdownCard(
    title: String,
    subtitle: String
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.DirectionsWalk,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(30.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun DailyStepGoalDialog(
    currentGoal: Long,
    onDismiss: () -> Unit,
    onSaveGoal: (Long) -> Unit
) {
    val presets = listOf(4_000L, 6_000L, 8_000L, 10_000L, 12_000L, 15_000L)
    var selectedGoal by remember(currentGoal) { mutableStateOf(currentGoal) }
    val numberFmt = remember { NumberFormat.getIntegerInstance() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Daily Step Goal") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Choose your daily target to track progress like Google Fit.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    presets.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { preset ->
                                FilterChip(
                                    selected = selectedGoal == preset,
                                    onClick = { selectedGoal = preset },
                                    label = {
                                        Text(
                                            text = "${numberFmt.format(preset)} steps",
                                            maxLines = 1
                                        )
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSaveGoal(selectedGoal) },
                modifier = Modifier.testTag("save_step_goal_button")
            ) {
                Text("Save Goal")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

private fun compactStepCount(value: Long): String {
    return when {
        value >= 1000L && value % 1000L == 0L -> "${value / 1000L}k"
        value >= 1000L -> String.format(java.util.Locale.US, "%.1fk", value / 1000f)
        else -> value.toString()
    }
}

private fun daysBetweenDateKeys(fromDateKey: String, toDateKey: String): Int {
    return try {
        val fmt = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
        val from = fmt.parse(fromDateKey)?.time ?: return 0
        val to = fmt.parse(toDateKey)?.time ?: return 0
        ((to - from) / (24L * 60L * 60L * 1000L)).toInt()
    } catch (_: Exception) {
        0
    }
}
