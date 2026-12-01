package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.DailyDoseBreakdownItem
import com.example.model.DoseEntryStatus
import com.example.model.DoseLog
import com.example.model.Medicine
import com.example.model.buildDailyScheduleBreakdown
import com.example.model.formatFullDisplayDate
import com.example.model.shiftDateKey
import com.example.ui.components.iconVector
import com.example.ui.components.rememberSlotVisualStyle
import com.example.ui.theme.MedCardDarkEven
import com.example.ui.theme.MedCardDarkOdd
import com.example.ui.theme.MedCardLightEven
import com.example.ui.theme.MedCardLightOdd
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenDark
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DailySummaryScreen(
    dateKey: String,
    medicines: List<Medicine>,
    doseLogs: List<DoseLog>,
    memberNamesById: Map<String, String>,
    showMemberBadge: Boolean,
    onBack: () -> Unit,
    onSelectDate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val breakdown = remember(dateKey, medicines, doseLogs, memberNamesById) {
        buildDailyScheduleBreakdown(
            dateKey = dateKey,
            medicines = medicines,
            doseLogs = doseLogs,
            memberNamesById = memberNamesById
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("daily_summary_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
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
                            .testTag("daily_summary_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to History"
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Column {
                        Text(
                            text = "Daily Summary",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = formatFullDisplayDate(dateKey),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { onSelectDate(shiftDateKey(dateKey, -1)) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("daily_summary_prev_day")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ChevronLeft,
                            contentDescription = "Previous day"
                        )
                    }
                    IconButton(
                        onClick = { onSelectDate(shiftDateKey(dateKey, 1)) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("daily_summary_next_day")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ChevronRight,
                            contentDescription = "Next day"
                        )
                    }
                }
            }
        }

        item {
            DailySummaryOverviewCard(
                takenCount = breakdown.takenCount,
                missedCount = breakdown.missedCount,
                skippedCount = breakdown.skippedCount,
                pendingOrUpcomingCount = breakdown.pendingCount + breakdown.upcomingCount,
                scheduledCount = breakdown.scheduledCount,
                adherencePercent = breakdown.adherencePercent,
                takenPowerSummary = breakdown.takenPowerSummary,
                scheduledPowerSummary = breakdown.scheduledPowerSummary
            )
        }

        if (breakdown.entries.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Medication,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "No medicines scheduled on this date",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Use the arrows above or return to History to inspect another date.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            item {
                Text(
                    text = "Medicines Breakdown (${breakdown.entries.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            itemsIndexed(
                items = breakdown.entries,
                key = { _, item -> "${item.slot.name}_${item.medicineId}" }
            ) { index, entry ->
                DailyDoseBreakdownCard(
                    item = entry,
                    isAlternateShade = index % 2 == 1,
                    showMemberBadge = showMemberBadge
                )
            }
        }
    }
}

@Composable
private fun DailySummaryOverviewCard(
    takenCount: Int,
    missedCount: Int,
    skippedCount: Int,
    pendingOrUpcomingCount: Int,
    scheduledCount: Int,
    adherencePercent: Int,
    takenPowerSummary: String,
    scheduledPowerSummary: String
) {
    val dark = isSystemInDarkTheme()
    val takenAccent = if (dark) SuccessGreenDark else SuccessGreen

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Adherence Overview",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "$takenCount of $scheduledCount scheduled doses taken",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (scheduledPowerSummary.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                        ) {
                            val powerText = if (takenPowerSummary.isNotBlank()) {
                                "Intake: $takenPowerSummary / $scheduledPowerSummary"
                            } else {
                                "Scheduled Intake: $scheduledPowerSummary"
                            }
                            Text(
                                text = powerText,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(68.dp)
                ) {
                    CircularProgressIndicator(
                        progress = { (adherencePercent / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxSize(),
                        color = if (adherencePercent >= 80) takenAccent else MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        strokeWidth = 6.dp,
                        strokeCap = StrokeCap.Round
                    )
                    Text(
                        text = "$adherencePercent%",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatusMetricChip(
                    label = "Taken",
                    count = takenCount,
                    tint = takenAccent,
                    modifier = Modifier.weight(1f)
                )
                StatusMetricChip(
                    label = "Missed",
                    count = missedCount,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.weight(1f)
                )
                StatusMetricChip(
                    label = "Skipped",
                    count = skippedCount,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
                StatusMetricChip(
                    label = "Due/Next",
                    count = pendingOrUpcomingCount,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun StatusMetricChip(
    label: String,
    count: Int,
    tint: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = tint.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.25f)),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
        ) {
            Text(
                text = "$count",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = tint
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun DailyDoseBreakdownCard(
    item: DailyDoseBreakdownItem,
    isAlternateShade: Boolean,
    showMemberBadge: Boolean
) {
    val dark = isSystemInDarkTheme()
    val slotStyle = rememberSlotVisualStyle(item.slot)
    val takenAccent = if (dark) SuccessGreenDark else SuccessGreen

    val cardBg = if (dark) {
        if (isAlternateShade) MedCardDarkOdd else MedCardDarkEven
    } else {
        if (isAlternateShade) MedCardLightOdd else MedCardLightEven
    }

    val (statusColor, statusIcon) = when (item.status) {
        DoseEntryStatus.TAKEN -> takenAccent to Icons.Filled.CheckCircle
        DoseEntryStatus.MISSED -> MaterialTheme.colorScheme.error to Icons.Filled.ErrorOutline
        DoseEntryStatus.SKIPPED -> MaterialTheme.colorScheme.secondary to Icons.Filled.RemoveCircleOutline
        DoseEntryStatus.PENDING, DoseEntryStatus.UPCOMING -> MaterialTheme.colorScheme.primary to Icons.Filled.Schedule
    }

    val takenTimeText = remember(item.takenAtEpochMillis, item.status) {
        val millis = item.takenAtEpochMillis
        if (item.status == DoseEntryStatus.TAKEN && millis != null && millis > 0L) {
            "Taken at ${SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(millis))}"
        } else if (item.status == DoseEntryStatus.MISSED) {
            "Missed • Due ${item.scheduledTimeLabel}"
        } else if (item.status == DoseEntryStatus.SKIPPED) {
            "Skipped • Scheduled ${item.scheduledTimeLabel}"
        } else {
            "Scheduled ${item.scheduledTimeLabel}"
        }
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = cardBg,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("daily_summary_item_${item.slot.name.lowercase()}_${item.medicineId}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(slotStyle.container),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = item.formCategory.iconVector(),
                        contentDescription = item.formLabel,
                        tint = slotStyle.accent,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.medicineName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val meta = listOfNotNull(
                        item.power.trim().takeIf { it.isNotEmpty() },
                        item.dosage.trim().takeIf { it.isNotEmpty() },
                        item.formLabel
                    ).joinToString(" • ")
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    color = statusColor.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                    ) {
                        Icon(
                            imageVector = statusIcon,
                            contentDescription = item.status.label,
                            tint = statusColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = item.status.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = statusColor
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = slotStyle.container,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = item.slot.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            color = slotStyle.accent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Restaurant,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = item.mealRelationLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (showMemberBadge) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Person,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = item.memberName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }

                Text(
                    text = takenTimeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (item.status == DoseEntryStatus.TAKEN) takenAccent
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
