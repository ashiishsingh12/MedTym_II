package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AdherencePeriodMode
import com.example.model.DailyScheduleBreakdown
import com.example.model.DoseEntryStatus
import com.example.model.DoseLog
import com.example.model.HistoryPeriodMode
import com.example.model.Medicine
import com.example.model.TimeSlot
import com.example.model.aggregatePowerConsumption
import com.example.model.buildDailyScheduleBreakdown
import com.example.model.dayOfWeekForDateKey
import com.example.model.formatMonthYearLabel
import com.example.model.formatShortDayAndDate
import com.example.model.formatWeekRangeLabel
import com.example.model.monthDateKeys
import com.example.model.monthDateKeysForOffset
import com.example.model.monthShortLabel
import com.example.model.shiftDateKey
import com.example.model.todayDateKey
import com.example.model.weekDateKeysForOffset
import com.example.model.yearMonthsForOffset
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenDark
import java.util.Calendar

private data class AdherenceTrendPoint(
    val label: String,
    val percent: Int,
    val dateKey: String? = null
)

@Composable
fun HistoryScreen(
    medicines: List<Medicine>,
    doseLogs: List<DoseLog>,
    memberNamesById: Map<String, String>,
    onOpenDailySummary: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val todayKey = remember { todayDateKey() }

    // Chart 1 state: Weekly (default = current calendar week), Monthly, Yearly
    var chart1Mode by remember { mutableStateOf(HistoryPeriodMode.WEEKLY) }
    var weekOffset by remember { mutableIntStateOf(0) }
    var monthOffset by remember { mutableIntStateOf(0) }
    var yearOffset by remember { mutableIntStateOf(0) }

    // Chart 2 state: Overall Adherence — Daily, Weekly (default = current week), Monthly, Yearly
    var chart2Mode by remember { mutableStateOf(AdherencePeriodMode.WEEKLY) }
    var adhDayOffset by remember { mutableIntStateOf(0) }
    var adhWeekOffset by remember { mutableIntStateOf(0) }
    var adhMonthOffset by remember { mutableIntStateOf(0) }
    var adhYearOffset by remember { mutableIntStateOf(0) }

    // Cache breakdowns by dateKey across current render pass
    val breakdownByDate = remember(medicines, doseLogs, memberNamesById, chart1Mode, weekOffset, monthOffset, yearOffset, chart2Mode, adhDayOffset, adhWeekOffset, adhMonthOffset, adhYearOffset) {
        val neededDates = linkedSetOf<String>()
        when (chart1Mode) {
            HistoryPeriodMode.WEEKLY -> neededDates.addAll(weekDateKeysForOffset(weekOffset))
            HistoryPeriodMode.MONTHLY -> neededDates.addAll(monthDateKeysForOffset(monthOffset))
            HistoryPeriodMode.YEARLY -> yearMonthsForOffset(yearOffset).forEach { (y, m) ->
                neededDates.addAll(monthDateKeys(y, m))
            }
        }
        when (chart2Mode) {
            AdherencePeriodMode.DAILY -> neededDates.add(shiftDateKey(todayKey, adhDayOffset))
            AdherencePeriodMode.WEEKLY -> neededDates.addAll(weekDateKeysForOffset(adhWeekOffset))
            AdherencePeriodMode.MONTHLY -> neededDates.addAll(monthDateKeysForOffset(adhMonthOffset))
            AdherencePeriodMode.YEARLY -> yearMonthsForOffset(adhYearOffset).forEach { (y, m) ->
                neededDates.addAll(monthDateKeys(y, m))
            }
        }
        neededDates.associateWith { dateKey ->
            buildDailyScheduleBreakdown(
                dateKey = dateKey,
                medicines = medicines,
                doseLogs = doseLogs,
                memberNamesById = memberNamesById
            )
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("history_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Analytics & History",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Tap any date on the calendar chart to view its full daily breakdown",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // CHART 1: Weekly (default current week with 2-row Day/Date header) / Monthly / Yearly
        item {
            CalendarDoseChartCard(
                mode = chart1Mode,
                weekOffset = weekOffset,
                monthOffset = monthOffset,
                yearOffset = yearOffset,
                todayKey = todayKey,
                breakdownByDate = breakdownByDate,
                onSelectMode = { chart1Mode = it },
                onShiftPeriod = { delta ->
                    when (chart1Mode) {
                        HistoryPeriodMode.WEEKLY -> weekOffset += delta
                        HistoryPeriodMode.MONTHLY -> monthOffset += delta
                        HistoryPeriodMode.YEARLY -> yearOffset += delta
                    }
                },
                onDrillIntoMonth = { targetMonthIndex ->
                    val currentCal = Calendar.getInstance()
                    val selectedYear = yearMonthsForOffset(yearOffset).firstOrNull()?.first
                        ?: currentCal.get(Calendar.YEAR)
                    monthOffset = (selectedYear - currentCal.get(Calendar.YEAR)) * 12 +
                        (targetMonthIndex - currentCal.get(Calendar.MONTH))
                    chart1Mode = HistoryPeriodMode.MONTHLY
                },
                onOpenDailySummary = onOpenDailySummary
            )
        }

        // CHART 2: Overall Adherence Rate (Daily / Weekly / Monthly / Yearly)
        item {
            OverallAdherenceChartCard(
                mode = chart2Mode,
                todayKey = todayKey,
                dayOffset = adhDayOffset,
                weekOffset = adhWeekOffset,
                monthOffset = adhMonthOffset,
                yearOffset = adhYearOffset,
                breakdownByDate = breakdownByDate,
                onSelectMode = { chart2Mode = it },
                onShiftPeriod = { delta ->
                    when (chart2Mode) {
                        AdherencePeriodMode.DAILY -> adhDayOffset += delta
                        AdherencePeriodMode.WEEKLY -> adhWeekOffset += delta
                        AdherencePeriodMode.MONTHLY -> adhMonthOffset += delta
                        AdherencePeriodMode.YEARLY -> adhYearOffset += delta
                    }
                },
                onOpenDailySummary = onOpenDailySummary
            )
        }
    }
}

@Composable
private fun CalendarDoseChartCard(
    mode: HistoryPeriodMode,
    weekOffset: Int,
    monthOffset: Int,
    yearOffset: Int,
    todayKey: String,
    breakdownByDate: Map<String, DailyScheduleBreakdown>,
    onSelectMode: (HistoryPeriodMode) -> Unit,
    onShiftPeriod: (Int) -> Unit,
    onDrillIntoMonth: (Int) -> Unit,
    onOpenDailySummary: (String) -> Unit
) {
    val dark = isSystemInDarkTheme()
    val takenAccent = if (dark) SuccessGreenDark else SuccessGreen

    val periodTitle = remember(mode, weekOffset, monthOffset, yearOffset) {
        when (mode) {
            HistoryPeriodMode.WEEKLY -> {
                val range = formatWeekRangeLabel(weekDateKeysForOffset(weekOffset))
                when (weekOffset) {
                    0 -> "This Week ($range)"
                    -1 -> "Last Week ($range)"
                    else -> range
                }
            }
            HistoryPeriodMode.MONTHLY -> formatMonthYearLabel(monthOffset)
            HistoryPeriodMode.YEARLY -> {
                val yr = yearMonthsForOffset(yearOffset).firstOrNull()?.first ?: Calendar.getInstance().get(Calendar.YEAR)
                "Year $yr"
            }
        }
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("history_chart_1_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Dose Calendar & Schedule",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            // Mode switcher: Weekly | Monthly | Yearly
            SegmentedToggleRow(
                options = HistoryPeriodMode.entries,
                selected = mode,
                labelOf = { it.label },
                onSelect = onSelectMode,
                tagPrefix = "chart1_mode"
            )

            // Period navigator
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = { onShiftPeriod(-1) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("chart1_prev_period")
                ) {
                    Icon(Icons.Filled.ChevronLeft, contentDescription = "Previous period")
                }
                Text(
                    text = periodTitle,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                IconButton(
                    onClick = { onShiftPeriod(1) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("chart1_next_period")
                ) {
                    Icon(Icons.Filled.ChevronRight, contentDescription = "Next period")
                }
            }

            when (mode) {
                HistoryPeriodMode.WEEKLY -> {
                    val weekKeys = remember(weekOffset) { weekDateKeysForOffset(weekOffset) }
                    WeeklyTwoRowBarChart(
                        weekKeys = weekKeys,
                        todayKey = todayKey,
                        breakdownByDate = breakdownByDate,
                        takenAccent = takenAccent,
                        onDateClick = onOpenDailySummary
                    )
                }

                HistoryPeriodMode.MONTHLY -> {
                    val monthKeys = remember(monthOffset) { monthDateKeysForOffset(monthOffset) }
                    MonthlyCalendarGrid(
                        monthKeys = monthKeys,
                        todayKey = todayKey,
                        breakdownByDate = breakdownByDate,
                        takenAccent = takenAccent,
                        onDateClick = onOpenDailySummary
                    )
                }

                HistoryPeriodMode.YEARLY -> {
                    val yearMonths = remember(yearOffset) { yearMonthsForOffset(yearOffset) }
                    YearlyMonthlyBars(
                        yearMonths = yearMonths,
                        todayKey = todayKey,
                        breakdownByDate = breakdownByDate,
                        takenAccent = takenAccent,
                        onMonthClick = onDrillIntoMonth
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Filled.TouchApp,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = if (mode == HistoryPeriodMode.YEARLY) {
                        "Tap any month bar to view that month's daily calendar"
                    } else {
                        "Tap any date to view its daily medicines & intake summary"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun WeeklyTwoRowBarChart(
    weekKeys: List<String>,
    todayKey: String,
    breakdownByDate: Map<String, DailyScheduleBreakdown>,
    takenAccent: Color,
    onDateClick: (String) -> Unit
) {
    // 2 rows ABOVE the chart: Row 1 = Short Day (Mon..Sun), Row 2 = Short Date (30 Nov..6 Dec), then bars
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            weekKeys.forEach { dateKey ->
                val isToday = dateKey == todayKey
                val (dayShort, dateShort) = formatShortDayAndDate(dateKey)
                val breakdown = breakdownByDate[dateKey]
                val taken = breakdown?.takenCount ?: 0
                val scheduled = breakdown?.scheduledCount ?: 0
                val ratio = if (scheduled > 0) (taken.toFloat() / scheduled.toFloat()).coerceIn(0f, 1f) else 0f
                val isFuture = dateKey > todayKey

                Surface(
                    onClick = { onDateClick(dateKey) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (isToday) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
                    },
                    border = if (isToday) {
                        BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
                    } else null,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("week_day_cell_$dateKey")
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 2.dp)
                    ) {
                        // Row 1: Short Day (Mon, Tue...)
                        Text(
                            text = dayShort,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            fontWeight = if (isToday) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (isToday) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                        // Row 2: Short Date (30 Nov, 1 Dec...)
                        Text(
                            text = dateShort,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                            color = if (isToday) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Clip
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Vertical Bar
                        Box(
                            modifier = Modifier
                                .width(20.dp)
                                .height(82.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            if (ratio > 0f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height((82.dp * ratio).coerceAtLeast(10.dp))
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            when {
                                                ratio >= 0.99f -> takenAccent
                                                ratio > 0f -> MaterialTheme.colorScheme.primary
                                                else -> Color.Transparent
                                            }
                                        )
                                )
                            } else if (!isFuture && scheduled > 0) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(MaterialTheme.colorScheme.error.copy(alpha = 0.45f))
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = "$taken/$scheduled",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            fontWeight = FontWeight.Medium,
                            color = if (taken > 0) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthlyCalendarGrid(
    monthKeys: List<String>,
    todayKey: String,
    breakdownByDate: Map<String, DailyScheduleBreakdown>,
    takenAccent: Color,
    onDateClick: (String) -> Unit
) {
    if (monthKeys.isEmpty()) return
    val firstDow = dayOfWeekForDateKey(monthKeys.first())
    // Align Monday = 0 .. Sunday = 6
    val leadingBlanks = if (firstDow == Calendar.SUNDAY) 6 else (firstDow - Calendar.MONDAY)
    val cells: List<String?> = List(leadingBlanks) { null } + monthKeys
    val rows = cells.chunked(7)
    val headers = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(modifier = Modifier.fillMaxWidth()) {
            headers.forEach { dayName ->
                Text(
                    text = dayName,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        rows.forEach { weekRow ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                for (col in 0 until 7) {
                    val dateKey = weekRow.getOrNull(col)
                    if (dateKey == null) {
                        Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                    } else {
                        val dayNum = dateKey.takeLast(2).toIntOrNull()?.toString() ?: ""
                        val breakdown = breakdownByDate[dateKey]
                        val scheduled = breakdown?.scheduledCount ?: 0
                        val taken = breakdown?.takenCount ?: 0
                        val isToday = dateKey == todayKey
                        val isFuture = dateKey > todayKey

                        val cellBg = when {
                            scheduled == 0 -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
                            taken >= scheduled -> takenAccent.copy(alpha = 0.22f)
                            taken > 0 -> MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                            !isFuture -> MaterialTheme.colorScheme.error.copy(alpha = 0.16f)
                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.40f)
                        }

                        Surface(
                            onClick = { onDateClick(dateKey) },
                            shape = RoundedCornerShape(10.dp),
                            color = cellBg,
                            border = if (isToday) {
                                BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                            } else null,
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(0.95f)
                                .testTag("month_date_cell_$dateKey")
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(2.dp)
                            ) {
                                Text(
                                    text = dayNum,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isToday) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurface
                                )
                                if (scheduled > 0 && (!isFuture || taken > 0)) {
                                    Text(
                                        text = "$taken/$scheduled",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun YearlyMonthlyBars(
    yearMonths: List<Pair<Int, Int>>,
    todayKey: String,
    breakdownByDate: Map<String, DailyScheduleBreakdown>,
    takenAccent: Color,
    onMonthClick: (Int) -> Unit
) {
    val firstRow = yearMonths.take(6)
    val secondRow = yearMonths.drop(6)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        listOf(firstRow, secondRow).forEach { chunk ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                chunk.forEach { (year, monthIdx) ->
                    val keys = monthDateKeys(year, monthIdx).filter { it <= todayKey }
                    val taken = keys.sumOf { breakdownByDate[it]?.takenCount ?: 0 }
                    val scheduled = keys.sumOf { breakdownByDate[it]?.scheduledCount ?: 0 }
                    val ratio = if (scheduled > 0) (taken.toFloat() / scheduled.toFloat()).coerceIn(0f, 1f) else 0f
                    val pct = (ratio * 100).toInt()

                    Surface(
                        onClick = { onMonthClick(monthIdx) },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("year_month_cell_$monthIdx")
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 3.dp)
                        ) {
                            Text(
                                text = monthShortLabel(monthIdx),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .width(18.dp)
                                    .height(58.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                                contentAlignment = Alignment.BottomCenter
                            ) {
                                if (ratio > 0f) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height((58.dp * ratio).coerceAtLeast(8.dp))
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(if (ratio >= 0.85f) takenAccent else MaterialTheme.colorScheme.primary)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (scheduled > 0) "$pct%" else "—",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = if (scheduled > 0) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OverallAdherenceChartCard(
    mode: AdherencePeriodMode,
    todayKey: String,
    dayOffset: Int,
    weekOffset: Int,
    monthOffset: Int,
    yearOffset: Int,
    breakdownByDate: Map<String, DailyScheduleBreakdown>,
    onSelectMode: (AdherencePeriodMode) -> Unit,
    onShiftPeriod: (Int) -> Unit,
    onOpenDailySummary: (String) -> Unit
) {
    val dark = isSystemInDarkTheme()
    val takenAccent = if (dark) SuccessGreenDark else SuccessGreen

    val (periodTitle, periodDates) = remember(mode, todayKey, dayOffset, weekOffset, monthOffset, yearOffset) {
        when (mode) {
            AdherencePeriodMode.DAILY -> {
                val dk = shiftDateKey(todayKey, dayOffset)
                val (_, shortDate) = formatShortDayAndDate(dk)
                val label = when (dayOffset) {
                    0 -> "Today ($shortDate)"
                    -1 -> "Yesterday ($shortDate)"
                    else -> shortDate
                }
                label to listOf(dk)
            }
            AdherencePeriodMode.WEEKLY -> {
                val keys = weekDateKeysForOffset(weekOffset)
                val range = formatWeekRangeLabel(keys)
                val label = when (weekOffset) {
                    0 -> "This Week ($range)"
                    -1 -> "Last Week ($range)"
                    else -> range
                }
                label to keys
            }
            AdherencePeriodMode.MONTHLY -> {
                formatMonthYearLabel(monthOffset) to monthDateKeysForOffset(monthOffset)
            }
            AdherencePeriodMode.YEARLY -> {
                val ym = yearMonthsForOffset(yearOffset)
                val yr = ym.firstOrNull()?.first ?: Calendar.getInstance().get(Calendar.YEAR)
                val allKeys = ym.flatMap { (y, m) -> monthDateKeys(y, m) }
                "Year $yr" to allKeys
            }
        }
    }

    val activeDates = remember(periodDates, todayKey) {
        periodDates.filter { it <= todayKey }
    }

    val periodTotals = remember(activeDates, breakdownByDate) {
        var taken = 0
        var missed = 0
        var skipped = 0
        var scheduled = 0
        val takenPowerPairs = mutableListOf<Pair<String, String>>()
        activeDates.forEach { dk ->
            val bd = breakdownByDate[dk] ?: return@forEach
            taken += bd.takenCount
            missed += bd.missedCount
            skipped += bd.skippedCount
            scheduled += bd.scheduledCount
            bd.entries.filter { it.status == DoseEntryStatus.TAKEN && it.power.isNotBlank() }
                .forEach { takenPowerPairs.add(it.power to it.dosage) }
        }
        val pct = if (scheduled > 0) ((taken * 100f) / scheduled).toInt().coerceIn(0, 100) else 0
        val consumedPower = aggregatePowerConsumption(takenPowerPairs)
        listOf(taken, missed, skipped, scheduled, pct) to consumedPower
    }

    val (counts, consumedPower) = periodTotals
    val takenCount = counts[0]
    val missedCount = counts[1]
    val skippedCount = counts[2]
    val scheduledCount = counts[3]
    val overallPct = counts[4]

    val trendPoints = remember(mode, todayKey, dayOffset, weekOffset, monthOffset, yearOffset, breakdownByDate) {
        when (mode) {
            AdherencePeriodMode.DAILY -> {
                val dk = shiftDateKey(todayKey, dayOffset)
                val bd = breakdownByDate[dk]
                TimeSlot.entries.map { slot ->
                    val slotEntries = bd?.entries?.filter { it.slot == slot }.orEmpty()
                    val t = slotEntries.count { it.status == DoseEntryStatus.TAKEN }
                    val s = slotEntries.size
                    val pct = if (s > 0) ((t * 100f) / s).toInt().coerceIn(0, 100) else 0
                    AdherenceTrendPoint(
                        label = slot.displayName.take(3),
                        percent = pct,
                        dateKey = dk
                    )
                }
            }
            AdherencePeriodMode.WEEKLY -> {
                weekDateKeysForOffset(weekOffset).map { dk ->
                    val (dayShort, _) = formatShortDayAndDate(dk)
                    val bd = breakdownByDate[dk]
                    val pct = if (dk > todayKey || (bd?.scheduledCount ?: 0) == 0) 0 else bd!!.adherencePercent
                    AdherenceTrendPoint(label = dayShort, percent = pct, dateKey = dk)
                }
            }
            AdherencePeriodMode.MONTHLY -> {
                val keys = monthDateKeysForOffset(monthOffset)
                keys.chunked(7).mapIndexed { idx, chunk ->
                    val pastChunk = chunk.filter { it <= todayKey }
                    val t = pastChunk.sumOf { breakdownByDate[it]?.takenCount ?: 0 }
                    val s = pastChunk.sumOf { breakdownByDate[it]?.scheduledCount ?: 0 }
                    val pct = if (s > 0) ((t * 100f) / s).toInt().coerceIn(0, 100) else 0
                    AdherenceTrendPoint(label = "Wk ${idx + 1}", percent = pct, dateKey = null)
                }
            }
            AdherencePeriodMode.YEARLY -> {
                yearMonthsForOffset(yearOffset).map { (y, m) ->
                    val mKeys = monthDateKeys(y, m).filter { it <= todayKey }
                    val t = mKeys.sumOf { breakdownByDate[it]?.takenCount ?: 0 }
                    val s = mKeys.sumOf { breakdownByDate[it]?.scheduledCount ?: 0 }
                    val pct = if (s > 0) ((t * 100f) / s).toInt().coerceIn(0, 100) else 0
                    AdherenceTrendPoint(label = monthShortLabel(m).take(1), percent = pct, dateKey = null)
                }
            }
        }
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("history_chart_2_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Overall Adherence Rate",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = periodTitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (overallPct >= 80) takenAccent.copy(alpha = 0.16f)
                    else MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "$overallPct%",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (overallPct >= 80) takenAccent else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            // Segmented Toggle: Daily | Weekly | Monthly | Yearly
            SegmentedToggleRow(
                options = AdherencePeriodMode.entries,
                selected = mode,
                labelOf = { it.label },
                onSelect = onSelectMode,
                tagPrefix = "chart2_mode"
            )

            // Period navigator + quick stats
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = { onShiftPeriod(-1) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("chart2_prev_period")
                ) {
                    Icon(Icons.Filled.ChevronLeft, contentDescription = "Previous period")
                }
                Text(
                    text = "$takenCount taken • $missedCount missed • $skippedCount skipped ($scheduledCount total)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center
                )
                IconButton(
                    onClick = { onShiftPeriod(1) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("chart2_next_period")
                ) {
                    Icon(Icons.Filled.ChevronRight, contentDescription = "Next period")
                }
            }

            if (consumedPower.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Total Medicine Consumed: $consumedPower",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            // Smooth Compose Canvas Adherence Line/Area Chart
            val lineColor = if (overallPct >= 80) takenAccent else MaterialTheme.colorScheme.primary
            val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)
            val dotBg = MaterialTheme.colorScheme.surface

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val topPad = 12.dp.toPx()
                    val bottomPad = 10.dp.toPx()
                    val usableHeight = (size.height - topPad - bottomPad).coerceAtLeast(10f)
                    val usableWidth = size.width

                    // Horizontal guide lines (0%, 50%, 100%)
                    listOf(0f, 0.5f, 1f).forEach { fraction ->
                        val y = topPad + usableHeight * (1f - fraction)
                        drawLine(
                            color = gridColor,
                            start = Offset(0f, y),
                            end = Offset(usableWidth, y),
                            strokeWidth = 1.dp.toPx()
                        )
                    }

                    if (trendPoints.isNotEmpty()) {
                        val stepX = if (trendPoints.size > 1) usableWidth / (trendPoints.size - 1) else 0f
                        val coords = trendPoints.mapIndexed { idx, pt ->
                            val x = if (trendPoints.size == 1) usableWidth / 2f else idx * stepX
                            val y = topPad + usableHeight * (1f - (pt.percent.coerceIn(0, 100) / 100f))
                            Offset(x, y)
                        }

                        if (coords.size >= 2) {
                            val fillPath = Path().apply {
                                moveTo(coords.first().x, topPad + usableHeight)
                                coords.forEach { pt -> lineTo(pt.x, pt.y) }
                                lineTo(coords.last().x, topPad + usableHeight)
                                close()
                            }
                            drawPath(
                                path = fillPath,
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        lineColor.copy(alpha = 0.28f),
                                        lineColor.copy(alpha = 0.02f)
                                    ),
                                    startY = topPad,
                                    endY = topPad + usableHeight
                                )
                            )

                            val strokePath = Path().apply {
                                moveTo(coords.first().x, coords.first().y)
                                for (i in 1 until coords.size) {
                                    val prev = coords[i - 1]
                                    val curr = coords[i]
                                    val midX = (prev.x + curr.x) / 2f
                                    cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                                }
                            }
                            drawPath(
                                path = strokePath,
                                color = lineColor,
                                style = Stroke(
                                    width = 3.dp.toPx(),
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )
                        }

                        coords.forEach { pt ->
                            drawCircle(color = dotBg, radius = 5.5.dp.toPx(), center = pt)
                            drawCircle(color = lineColor, radius = 3.8.dp.toPx(), center = pt)
                        }
                    }
                }
            }

            // Tappable X-Axis labels with % values
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                trendPoints.forEach { pt ->
                    val clickableModifier = if (pt.dateKey != null) {
                        Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onOpenDailySummary(pt.dateKey) }
                    } else Modifier
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .then(clickableModifier)
                            .padding(vertical = 3.dp)
                    ) {
                        Text(
                            text = "${pt.percent}%",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                            fontWeight = FontWeight.SemiBold,
                            color = if (pt.percent > 0) lineColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                        Text(
                            text = pt.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun <T> SegmentedToggleRow(
    options: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit,
    tagPrefix: String
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            options.forEach { item ->
                val isSelected = item == selected
                Surface(
                    onClick = { onSelect(item) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("${tagPrefix}_${labelOf(item).lowercase()}")
                ) {
                    Text(
                        text = labelOf(item),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
                    )
                }
            }
        }
    }
}
