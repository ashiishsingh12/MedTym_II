package com.example.ui.screens

import android.text.format.DateFormat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.delay
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.health.StepsConnectionState
import com.example.data.health.StepsDashboardSnapshot
import com.example.model.FamilyMember
import com.example.model.Medicine
import com.example.model.ScheduledDoseItem
import com.example.model.TimeSlot
import com.example.model.TodayDoseFilter
import com.example.model.aggregatePowerConsumption
import com.example.model.formatTime12h
import com.example.ui.components.iconVector
import com.example.ui.components.rememberSlotVisualStyle
import com.example.ui.theme.MedCardBorderDarkOdd
import com.example.ui.theme.MedCardBorderLightOdd
import com.example.ui.theme.MedCardDarkEven
import com.example.ui.theme.MedCardDarkOdd
import com.example.ui.theme.MedCardLightEven
import com.example.ui.theme.MedCardLightOdd
import com.example.ui.theme.SuccessContainerAltDark
import com.example.ui.theme.SuccessContainerAltLight
import com.example.ui.theme.SuccessContainerDark
import com.example.ui.theme.SuccessContainerLight
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenDark
import com.example.ui.viewmodel.TimetableDashboardState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun TodayScreen(
    state: TimetableDashboardState,
    stepsState: StepsDashboardSnapshot,
    hasNotificationPermission: Boolean,
    canScheduleExactAlarms: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onRequestExactAlarmPermission: () -> Unit,
    onConnectHealthConnect: () -> Unit,
    onInstallHealthConnect: () -> Unit,
    onRefreshSteps: () -> Unit,
    onOpenStepsHistory: () -> Unit,
    onSelectFilter: (TodayDoseFilter) -> Unit,
    onToggleTillNowOnly: (Boolean) -> Unit,
    onToggleDoseTaken: (ScheduledDoseItem) -> Unit,
    onMarkDoseSkipped: (ScheduledDoseItem) -> Unit,
    onEditMedicine: (Medicine) -> Unit,
    onOpenHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var currentTimeMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                currentTimeMillis = System.currentTimeMillis()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(Unit) {
        while (true) {
            delay(5_000L)
            currentTimeMillis = System.currentTimeMillis()
        }
    }

    val calendar = remember(currentTimeMillis) {
        Calendar.getInstance().apply { timeInMillis = currentTimeMillis }
    }
    val currentHour = calendar.get(Calendar.HOUR_OF_DAY)
    val currentMinute = calendar.get(Calendar.MINUTE)
    val currentMinutes = currentHour * 60 + currentMinute
    val currentTimeLabel = remember(currentHour, currentMinute, context) {
        DateFormat.getTimeFormat(context).format(calendar.time)
    }

    val visibleDoses = remember(state.todayDoses, state.showTillNowOnly, currentMinutes) {
        if (state.showTillNowOnly) {
            state.todayDoses.filter { (it.hour * 60 + it.minute) <= currentMinutes }
        } else {
            state.todayDoses
        }
    }
    val pendingDoses = remember(visibleDoses) {
        visibleDoses.filter { !it.isTaken }
    }
    val takenDoses = remember(visibleDoses) {
        visibleDoses.filter { it.isTaken }
    }

    val nextDose = remember(state.todayDoses, currentMinutes) {
        val pending = state.todayDoses.filter { !it.isTaken && !it.isSkipped }
        pending.firstOrNull { (it.hour * 60 + it.minute) >= currentMinutes } ?: pending.firstOrNull()
    }
    val todayLabel = remember(calendar, currentTimeLabel) {
        val datePart = SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(calendar.time)
        "$datePart | $currentTimeLabel"
    }
    val greeting = remember(calendar) {
        val hour = calendar.get(Calendar.HOUR_OF_DAY)
        when {
            hour < 12 -> "Good Morning"
            hour < 16 -> "Good Afternoon"
            else -> "Good Evening"
        }
    }

    val isAllMembers = state.selectedMemberId == FamilyMember.ALL_ID
    val activeMemberLabel = if (isAllMembers) "All Family" else (state.selectedMember?.name ?: "Self")
    val selfCustomName = state.selectedMember?.name
        ?.trim()
        ?.takeIf { it.isNotBlank() && !it.equals("Self", ignoreCase = true) }
        ?: state.userProfile.firstName.trim().takeIf { it.isNotBlank() }
        ?: state.userProfile.displayName
            .trim()
            .substringBefore(" ")
            .takeIf {
                it.isNotBlank() &&
                    !it.equals("Patient", ignoreCase = true) &&
                    !it.equals("Self", ignoreCase = true)
            }
    val heroPatientName: String = when {
        isAllMembers -> "Family"
        state.selectedMemberId == FamilyMember.SELF_ID -> selfCustomName ?: "Patient"
        else -> state.selectedMember?.name?.trim()?.ifBlank { "Patient" } ?: "Patient"
    }

    val todayScheduledPower = remember(state.todayDoses) {
        aggregatePowerConsumption(
            state.todayDoses
                .filter { it.medicine.power.isNotBlank() }
                .map { it.medicine.power to it.medicine.dosage }
        )
    }
    val todayTakenPower = remember(state.todayDoses) {
        aggregatePowerConsumption(
            state.todayDoses
                .filter { it.isTaken && it.medicine.power.isNotBlank() }
                .map { it.medicine.power to it.medicine.dosage }
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            AdherenceHeroCard(
                greeting = greeting,
                patientName = heroPatientName,
                dateLabel = todayLabel,
                takenCount = state.todayTakenCount,
                totalCount = state.todayTotalCount,
                takenPowerSummary = todayTakenPower,
                scheduledPowerSummary = todayScheduledPower,
                onOpenHistory = onOpenHistory
            )
        }

        item {
            DailyStepsDashboardCard(
                stepsState = stepsState,
                onConnect = onConnectHealthConnect,
                onInstallProvider = onInstallHealthConnect,
                onRefresh = onRefreshSteps,
                onOpenHistory = onOpenStepsHistory
            )
        }

        if (!hasNotificationPermission) {
            item {
                PermissionAlertBanner(
                    title = "Enable Medicine Alert Notifications",
                    subtitle = "Allow notifications so Medtym can ring and remind you at morning, afternoon, evening, and night times.",
                    actionLabel = "Allow Alerts",
                    onActionClick = onRequestNotificationPermission,
                    testTag = "enable_notifications_button"
                )
            }
        } else if (!canScheduleExactAlarms) {
            item {
                PermissionAlertBanner(
                    title = "Allow Exact Reminder Timing",
                    subtitle = "Grant Alarms & Reminders permission for pinpoint-accurate morning, afternoon, evening, and night alerts.",
                    actionLabel = "Allow Timing",
                    onActionClick = onRequestExactAlarmPermission,
                    testTag = "enable_exact_alarms_button"
                )
            }
        }

        if (state.medicines.isEmpty()) {
            item {
                TodaysNextDoseEmptyCard(
                    userProfile = state.userProfile,
                    activeMemberLabel = activeMemberLabel
                )
            }
        } else {
            item {
                TodaysNextDoseActiveCard(
                    nextDose = nextDose,
                    currentMinutes = currentMinutes,
                    allDosesCount = state.todayDoses.size,
                    showMemberBadge = isAllMembers,
                    onMarkTaken = { dose -> onToggleDoseTaken(dose) },
                    onEditMedicine = onEditMedicine
                )
            }
            item {
                SlotFilterRow(
                    selectedFilter = state.selectedFilter,
                    onSelectFilter = onSelectFilter,
                    pendingDoses = pendingDoses,
                    takenCount = takenDoses.size,
                    showTillNowOnly = state.showTillNowOnly,
                    onToggleTillNowOnly = onToggleTillNowOnly
                )
            }

            when (val filter = state.selectedFilter) {
                is TodayDoseFilter.All -> {
                    if (pendingDoses.isEmpty()) {
                        val hasHiddenLaterDoses = state.showTillNowOnly &&
                            state.todayDoses.any { !it.isTaken && (it.hour * 60 + it.minute) > currentMinutes }
                        item {
                            EmptyDoseFilterCard(
                                icon = if (takenDoses.isNotEmpty() && !hasHiddenLaterDoses) Icons.Filled.CheckCircle else Icons.Filled.Schedule,
                                title = when {
                                    hasHiddenLaterDoses && takenDoses.isNotEmpty() ->
                                        "All doses due till $currentTimeLabel are taken"
                                    hasHiddenLaterDoses ->
                                        "No doses due till $currentTimeLabel"
                                    takenDoses.isNotEmpty() ->
                                        "All pending doses taken today!"
                                    state.medicines.any { it.active } ->
                                        "No doses scheduled for today"
                                    else ->
                                        "All your medicines are currently paused"
                                },
                                subtitle = when {
                                    hasHiddenLaterDoses ->
                                        "Upcoming medicines later today are hidden under Till Now. Tap All to view the full day's schedule."
                                    takenDoses.isNotEmpty() ->
                                        "Tap the Taken tab above to view completed medicines."
                                    state.medicines.any { it.active } ->
                                        "Your medicines have upcoming or ended course dates. Open Timetable to review or extend dates."
                                    else ->
                                        "Tap Timetable or Add Medicine to schedule doses."
                                },
                                actionLabel = if (hasHiddenLaterDoses) "Show All (${state.todayDoses.size})" else null,
                                onActionClick = if (hasHiddenLaterDoses) {
                                    { onToggleTillNowOnly(false) }
                                } else null
                            )
                        }
                    } else {
                        itemsIndexed(
                            items = pendingDoses,
                            key = { _, it -> "pending_${it.slot.name}_${it.medicine.id}" }
                        ) { index, doseItem ->
                            val isDoseTimeReached = currentMinutes >= (doseItem.hour * 60 + doseItem.minute)
                            DoseScheduleCard(
                                item = doseItem,
                                isDoseTimeReached = isDoseTimeReached,
                                isAlternateShade = index % 2 == 1,
                                showMemberBadge = isAllMembers,
                                onToggleTaken = { onToggleDoseTaken(doseItem) },
                                onSkip = { onMarkDoseSkipped(doseItem) },
                                onEdit = { onEditMedicine(doseItem.medicine) }
                            )
                        }
                    }
                }

                is TodayDoseFilter.Slot -> {
                    val slot = filter.slot
                    val slotPending = pendingDoses.filter { it.slot == slot }
                    val slotTakenCount = takenDoses.count { it.slot == slot }
                    val hasHiddenSlotDoses = state.showTillNowOnly &&
                        state.todayDoses.any {
                            it.slot == slot && !it.isTaken && (it.hour * 60 + it.minute) > currentMinutes
                        }

                    item(key = "header_${slot.name}") {
                        SlotSectionHeader(
                            slot = slot,
                            remainingInSlot = slotPending.size
                        )
                    }

                    if (slotPending.isEmpty()) {
                        item {
                            EmptyDoseFilterCard(
                                icon = if (slotTakenCount > 0 && !hasHiddenSlotDoses) Icons.Filled.CheckCircle else Icons.Filled.Schedule,
                                title = when {
                                    hasHiddenSlotDoses -> "No ${slot.displayName} doses due till $currentTimeLabel"
                                    slotTakenCount > 0 -> "All ${slot.displayName} medicines taken"
                                    else -> "No active medicines scheduled for ${slot.displayName}"
                                },
                                subtitle = when {
                                    hasHiddenSlotDoses -> "Tap All to see upcoming ${slot.displayName} medicines scheduled later today."
                                    slotTakenCount > 0 -> "Completed ${slot.displayName} medicines have moved to the Taken tab."
                                    else -> "Tap Timetable or Add Medicine to schedule doses for ${slot.displayName}."
                                },
                                actionLabel = if (hasHiddenSlotDoses) "Show All" else null,
                                onActionClick = if (hasHiddenSlotDoses) {
                                    { onToggleTillNowOnly(false) }
                                } else null
                            )
                        }
                    } else {
                        itemsIndexed(
                            items = slotPending,
                            key = { _, it -> "slot_${it.slot.name}_${it.medicine.id}" }
                        ) { index, doseItem ->
                            val isDoseTimeReached = currentMinutes >= (doseItem.hour * 60 + doseItem.minute)
                            DoseScheduleCard(
                                item = doseItem,
                                isDoseTimeReached = isDoseTimeReached,
                                isAlternateShade = index % 2 == 1,
                                showMemberBadge = isAllMembers,
                                onToggleTaken = { onToggleDoseTaken(doseItem) },
                                onSkip = { onMarkDoseSkipped(doseItem) },
                                onEdit = { onEditMedicine(doseItem.medicine) }
                            )
                        }
                    }
                }

                is TodayDoseFilter.Taken -> {
                    item(key = "header_only_taken_section") {
                        TakenSectionHeader(takenCount = takenDoses.size)
                    }
                    if (takenDoses.isEmpty()) {
                        item {
                            EmptyDoseFilterCard(
                                icon = Icons.Filled.CheckCircle,
                                title = "No medicines taken yet today",
                                subtitle = "Whenever you tap Take on a scheduled dose, it moves here."
                            )
                        }
                    } else {
                        itemsIndexed(
                            items = takenDoses,
                            key = { _, it -> "only_taken_${it.slot.name}_${it.medicine.id}" }
                        ) { index, doseItem ->
                            val isDoseTimeReached = currentMinutes >= (doseItem.hour * 60 + doseItem.minute)
                            DoseScheduleCard(
                                item = doseItem,
                                isDoseTimeReached = isDoseTimeReached,
                                isAlternateShade = index % 2 == 1,
                                showMemberBadge = isAllMembers,
                                onToggleTaken = { onToggleDoseTaken(doseItem) },
                                onSkip = { onMarkDoseSkipped(doseItem) },
                                onEdit = { onEditMedicine(doseItem.medicine) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyDoseFilterCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (actionLabel != null && onActionClick != null) {
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onActionClick,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("empty_show_all_doses_button")
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
private fun AdherenceHeroCard(
    greeting: String,
    patientName: String,
    dateLabel: String,
    takenCount: Int,
    totalCount: Int,
    takenPowerSummary: String,
    scheduledPowerSummary: String,
    onOpenHistory: () -> Unit
) {
    val progressTarget = if (totalCount > 0) takenCount.toFloat() / totalCount.toFloat() else 0f
    val animatedProgress by animateFloatAsState(
        targetValue = progressTarget.coerceIn(0f, 1f),
        animationSpec = spring(),
        label = "adherenceProgress"
    )
    val displaySubName = patientName.trim().ifBlank { "Patient" }
    val dark = isSystemInDarkTheme()
    val heroStart = if (dark) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.primary
    val heroEnd = if (dark) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.tertiary
    val heroTextColor = if (dark) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onPrimary

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = heroStart),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            heroStart,
                            heroStart.copy(alpha = 0.92f),
                            heroEnd
                        )
                    )
                )
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = dateLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = heroTextColor.copy(alpha = 0.85f)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = greeting,
                        style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp),
                        fontWeight = FontWeight.Medium,
                        color = heroTextColor.copy(alpha = 0.90f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = displaySubName,
                        style = MaterialTheme.typography.headlineLarge.copy(fontSize = 29.sp),
                        fontWeight = FontWeight.Bold,
                        color = heroTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (scheduledPowerSummary.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = heroTextColor.copy(alpha = 0.16f)
                        ) {
                            val intakeLabel = if (takenPowerSummary.isNotBlank()) {
                                "Daily Intake: $takenPowerSummary / $scheduledPowerSummary"
                            } else {
                                "Daily Target: $scheduledPowerSummary"
                            }
                            Text(
                                text = intakeLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = heroTextColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                                    .testTag("daily_power_intake_badge")
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(
                            onClickLabel = "Open History",
                            onClick = onOpenHistory
                        )
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .testTag("today_progress_chart_button")
                ) {
                    Text(
                        text = "Today",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = heroTextColor.copy(alpha = 0.92f)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(68.dp)
                    ) {
                        CircularProgressIndicator(
                            progress = { animatedProgress },
                            modifier = Modifier.fillMaxSize(),
                            color = heroTextColor,
                            trackColor = heroTextColor.copy(alpha = 0.22f),
                            strokeWidth = 6.5.dp,
                            strokeCap = StrokeCap.Round
                        )
                        Text(
                            text = if (totalCount == 0) "0%" else "${(animatedProgress * 100).toInt()}%",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = heroTextColor
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "$takenCount of $totalCount",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = heroTextColor.copy(alpha = 0.95f)
                    )
                }
            }
        }
    }
}

@Composable
private fun PermissionAlertBanner(
    title: String,
    subtitle: String,
    actionLabel: String,
    onActionClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.NotificationsActive,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = onActionClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag(testTag)
            ) {
                Text(actionLabel, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun SlotFilterRow(
    selectedFilter: TodayDoseFilter,
    onSelectFilter: (TodayDoseFilter) -> Unit,
    pendingDoses: List<ScheduledDoseItem>,
    takenCount: Int,
    showTillNowOnly: Boolean,
    onToggleTillNowOnly: (Boolean) -> Unit
) {
    val dark = isSystemInDarkTheme()
    var slotMenuExpanded by remember { mutableStateOf(false) }

    val selectedSlot = (selectedFilter as? TodayDoseFilter.Slot)?.slot
    val selectedSlotStyle = selectedSlot?.let { rememberSlotVisualStyle(it) }
    val isDropdownFilterActive = selectedFilter != TodayDoseFilter.Taken
    val dropdownLabel = if (selectedSlot != null) {
        val count = pendingDoses.count { it.slot == selectedSlot }
        "${selectedSlot.displayName} ($count)"
    } else {
        "All (${pendingDoses.size})"
    }

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .widthIn(min = maxWidth),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box {
                    FilterChip(
                        selected = isDropdownFilterActive,
                        onClick = { slotMenuExpanded = true },
                        leadingIcon = {
                            Icon(
                                imageVector = selectedSlotStyle?.icon ?: Icons.Filled.FilterList,
                                contentDescription = null,
                                tint = when {
                                    selectedSlotStyle != null -> selectedSlotStyle.accent
                                    isDropdownFilterActive -> MaterialTheme.colorScheme.onPrimaryContainer
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        trailingIcon = {
                            Icon(
                                imageVector = if (slotMenuExpanded) {
                                    Icons.Filled.KeyboardArrowUp
                                } else {
                                    Icons.Filled.KeyboardArrowDown
                                },
                                contentDescription = "Choose time slot filter",
                                tint = when {
                                    selectedSlotStyle != null -> selectedSlotStyle.accent
                                    isDropdownFilterActive -> MaterialTheme.colorScheme.onPrimaryContainer
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        label = { Text(dropdownLabel) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = selectedSlotStyle?.container
                                ?: MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = selectedSlotStyle?.accent
                                ?: MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier.testTag("slot_filter_dropdown")
                    )

                    DropdownMenu(
                        expanded = slotMenuExpanded,
                        onDismissRequest = { slotMenuExpanded = false }
                    ) {
                        val isAllSelected = selectedFilter == TodayDoseFilter.All
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "All (${pendingDoses.size})",
                                    fontWeight = if (isAllSelected) FontWeight.SemiBold else FontWeight.Normal
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.FilterList,
                                    contentDescription = null,
                                    tint = if (isAllSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            trailingIcon = if (isAllSelected) {
                                {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = "Selected",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else null,
                            onClick = {
                                onSelectFilter(TodayDoseFilter.All)
                                slotMenuExpanded = false
                            },
                            modifier = Modifier.testTag("filter_all")
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                        TimeSlot.entries.forEach { slot ->
                            val count = pendingDoses.count { it.slot == slot }
                            val style = rememberSlotVisualStyle(slot)
                            val isSelected = selectedSlot == slot
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "${slot.displayName} ($count)",
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = style.icon,
                                        contentDescription = null,
                                        tint = style.accent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                trailingIcon = if (isSelected) {
                                    {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = "Selected",
                                            tint = style.accent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                } else null,
                                onClick = {
                                    onSelectFilter(TodayDoseFilter.Slot(slot))
                                    slotMenuExpanded = false
                                },
                                modifier = Modifier.testTag("filter_${slot.name.lowercase()}")
                            )
                        }
                    }
                }

                val isTakenSelected = selectedFilter == TodayDoseFilter.Taken
                val takenAccent = if (dark) SuccessGreenDark else SuccessGreen
                FilterChip(
                    selected = isTakenSelected,
                    onClick = {
                        onSelectFilter(
                            if (isTakenSelected) TodayDoseFilter.All else TodayDoseFilter.Taken
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = if (isTakenSelected) takenAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text("Taken ($takenCount)") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = if (dark) SuccessContainerDark else SuccessContainerLight,
                        selectedLabelColor = takenAccent
                    ),
                    modifier = Modifier.testTag("filter_taken")
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
            ) {
                Row(
                    modifier = Modifier.padding(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (showTillNowOnly) MaterialTheme.colorScheme.primary else androidx.compose.ui.graphics.Color.Transparent,
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onToggleTillNowOnly(true) }
                            .testTag("toggle_till_now")
                    ) {
                        Text(
                            text = "Till Now",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (showTillNowOnly) FontWeight.Bold else FontWeight.Medium,
                            color = if (showTillNowOnly) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (!showTillNowOnly) MaterialTheme.colorScheme.primary else androidx.compose.ui.graphics.Color.Transparent,
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onToggleTillNowOnly(false) }
                            .testTag("toggle_all_doses")
                    ) {
                        Text(
                            text = "All",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (!showTillNowOnly) FontWeight.Bold else FontWeight.Medium,
                            color = if (!showTillNowOnly) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SlotSectionHeader(
    slot: TimeSlot,
    remainingInSlot: Int
) {
    val style = rememberSlotVisualStyle(slot)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(style.container),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = style.icon,
                    contentDescription = slot.displayName,
                    tint = style.accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "${slot.displayName} • ${slot.localSubtitle}",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        Surface(
            color = style.container,
            shape = RoundedCornerShape(20.dp)
        ) {
            Text(
                text = "$remainingInSlot due",
                style = MaterialTheme.typography.labelMedium,
                color = style.accent,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun TakenSectionHeader(takenCount: Int) {
    val dark = isSystemInDarkTheme()
    val container = if (dark) SuccessContainerDark else SuccessContainerLight
    val takenAccent = if (dark) SuccessGreenDark else SuccessGreen
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 2.dp)
            .testTag("taken_section_header"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(container),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = "Taken",
                    tint = takenAccent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "Taken",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        Surface(
            color = container,
            shape = RoundedCornerShape(20.dp)
        ) {
            Text(
                text = "$takenCount taken",
                style = MaterialTheme.typography.labelMedium,
                color = takenAccent,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun DoseScheduleCard(
    item: ScheduledDoseItem,
    isDoseTimeReached: Boolean,
    isAlternateShade: Boolean,
    showMemberBadge: Boolean,
    onToggleTaken: () -> Unit,
    onSkip: () -> Unit,
    onEdit: () -> Unit
) {
    val slotStyle = rememberSlotVisualStyle(item.slot)
    val dark = isSystemInDarkTheme()
    val takenAccent = if (dark) SuccessGreenDark else SuccessGreen
    val isTakeEnabled = item.isTaken || isDoseTimeReached
    val targetBg = when {
        item.isTaken && dark -> if (isAlternateShade) SuccessContainerAltDark else SuccessContainerDark
        item.isTaken -> if (isAlternateShade) SuccessContainerAltLight else SuccessContainerLight
        dark -> if (isAlternateShade) MedCardDarkOdd else MedCardDarkEven
        else -> if (isAlternateShade) MedCardLightOdd else MedCardLightEven
    }
    val takenBg by animateColorAsState(
        targetValue = targetBg,
        label = "doseCardBg"
    )
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = takenBg),
        border = null,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onEdit() }
            .testTag("dose_card_${item.slot.name.lowercase()}_${item.medicine.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (item.isTaken) takenAccent.copy(alpha = 0.16f)
                            else slotStyle.container
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (item.isTaken) Icons.Filled.CheckCircle else item.medicine.formIconCategory().iconVector(),
                        contentDescription = item.medicine.formDisplayName(),
                        tint = if (item.isTaken) takenAccent else slotStyle.accent,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.medicine.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textDecoration = if (item.isTaken) TextDecoration.LineThrough else TextDecoration.None,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    val doseSubtitle = listOfNotNull(
                        item.medicine.power.trim().takeIf { it.isNotEmpty() },
                        item.medicine.dosage.trim().takeIf { it.isNotEmpty() },
                        item.medicine.formDisplayName()
                    ).joinToString(" • ")
                    Text(
                        text = doseSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Button(
                    onClick = { if (isTakeEnabled) onToggleTaken() },
                    enabled = isTakeEnabled,
                    shape = RoundedCornerShape(14.dp),
                    colors = if (item.isTaken) {
                        ButtonDefaults.buttonColors(
                            containerColor = SuccessGreen,
                            contentColor = androidx.compose.ui.graphics.Color.White
                        )
                    } else {
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            disabledContainerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
                            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                        )
                    },
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("take_dose_button_${item.slot.name.lowercase()}_${item.medicine.id}")
                ) {
                    if (item.isTaken) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Taken", style = MaterialTheme.typography.labelLarge)
                    } else if (!isDoseTimeReached) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = "Locked until ${item.formattedTime}",
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Take", style = MaterialTheme.typography.labelLarge)
                    } else {
                        Text("Take", style = MaterialTheme.typography.labelLarge)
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = slotStyle.container,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Alarm,
                                contentDescription = null,
                                tint = slotStyle.accent,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = item.formattedTime,
                                style = MaterialTheme.typography.labelSmall,
                                color = slotStyle.accent
                            )
                        }
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Restaurant,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = item.mealRelation.shortTag,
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
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Person,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(13.dp)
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

                if (!item.isTaken && !item.isSkipped) {
                    TextButton(
                        onClick = { if (isDoseTimeReached) onSkip() },
                        enabled = isDoseTimeReached,
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.testTag("skip_dose_button_${item.slot.name.lowercase()}_${item.medicine.id}")
                    ) {
                        Text(
                            text = "Skip",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                } else if (item.isSkipped) {
                    Text(
                        text = "Skipped today",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            AnimatedVisibility(visible = item.medicine.notes.isNotBlank()) {
                Text(
                    text = item.medicine.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun TodaysNextDoseActiveCard(
    nextDose: ScheduledDoseItem?,
    currentMinutes: Int,
    allDosesCount: Int,
    showMemberBadge: Boolean,
    onMarkTaken: (ScheduledDoseItem) -> Unit,
    onEditMedicine: (Medicine) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        tonalElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("todays_next_dose_card")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.secondaryContainer,
                            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)
                        )
                    )
                )
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Alarm,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Today's Next Dose",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    if (nextDose != null) {
                        val slotStyle = rememberSlotVisualStyle(nextDose.slot)
                        Surface(
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "${nextDose.slot.displayName} • ${nextDose.formattedTime}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = slotStyle.accent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                if (nextDose != null) {
                    val isNextDoseTimeReached = currentMinutes >= (nextDose.hour * 60 + nextDose.minute)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onEditMedicine(nextDose.medicine) },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (showMemberBadge) {
                                    "${nextDose.medicine.name} (${nextDose.memberName})"
                                } else {
                                    nextDose.medicine.name
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val nextMeta = listOfNotNull(
                                nextDose.medicine.power.trim().takeIf { it.isNotEmpty() },
                                nextDose.medicine.dosage.trim().takeIf { it.isNotEmpty() }
                            ).joinToString(" • ")
                            Text(
                                text = if (isNextDoseTimeReached) {
                                    "$nextMeta • ${nextDose.mealRelation.displayName}"
                                } else {
                                    "$nextMeta • Unlocks at ${nextDose.formattedTime}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.82f)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Button(
                            onClick = { if (isNextDoseTimeReached) onMarkTaken(nextDose) },
                            enabled = isNextDoseTimeReached,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = MaterialTheme.colorScheme.onSecondary,
                                disabledContainerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
                                disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("next_dose_take_button")
                        ) {
                            Icon(
                                imageVector = if (isNextDoseTimeReached) Icons.Filled.Check else Icons.Filled.Lock,
                                contentDescription = if (isNextDoseTimeReached) null else "Locked until ${nextDose.formattedTime}",
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Take", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = SuccessGreen,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (allDosesCount > 0)
                                "All scheduled doses for today are complete."
                            else
                                "No active doses scheduled for today.",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TodaysNextDoseEmptyCard(
    userProfile: com.example.model.UserProfile,
    activeMemberLabel: String
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("todays_next_dose_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_empty_schedule),
                contentDescription = "Empty medicine timetable illustration",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp)
                    .clip(RoundedCornerShape(16.dp))
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Alarm,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Today's Next Dose",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = "No Dose Yet",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = if (activeMemberLabel.equals("Self", ignoreCase = true)) {
                    "Your next Morning, Afternoon, Evening, or Night medicine alert will appear here once you add your timetable below."
                } else {
                    "Your next Morning, Afternoon, Evening, or Night medicine alert for $activeMemberLabel will appear here once you add a timetable below."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val slotsWithTimes = listOf(
                    TimeSlot.MORNING to com.example.model.formatTime12h(
                        userProfile.morningHour,
                        userProfile.morningMinute
                    ),
                    TimeSlot.AFTERNOON to com.example.model.formatTime12h(
                        userProfile.afternoonHour,
                        userProfile.afternoonMinute
                    ),
                    TimeSlot.EVENING to com.example.model.formatTime12h(
                        userProfile.eveningHour,
                        userProfile.eveningMinute
                    ),
                    TimeSlot.NIGHT to com.example.model.formatTime12h(
                        userProfile.nightHour,
                        userProfile.nightMinute
                    )
                )
                slotsWithTimes.forEach { (slot, timeLabel) ->
                    val style = rememberSlotVisualStyle(slot)
                    Surface(
                        color = style.container,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = style.icon,
                                contentDescription = slot.displayName,
                                tint = style.accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = slot.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                color = style.accent,
                                maxLines = 1
                            )
                            Text(
                                text = timeLabel,
                                style = MaterialTheme.typography.labelSmall,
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

@Composable
private fun DailyStepsDashboardCard(
    stepsState: StepsDashboardSnapshot,
    onConnect: () -> Unit,
    onInstallProvider: () -> Unit,
    onRefresh: () -> Unit,
    onOpenHistory: () -> Unit
) {
    val dark = isSystemInDarkTheme()
    val goalReached = stepsState.connectionState == StepsConnectionState.CONNECTED &&
        stepsState.todaySteps >= stepsState.dailyGoal
    val stepsAccent = if (goalReached) {
        if (dark) SuccessGreenDark else SuccessGreen
    } else {
        MaterialTheme.colorScheme.primary
    }
    val formattedSteps = remember(stepsState.todaySteps) {
        java.text.NumberFormat.getIntegerInstance().format(stepsState.todaySteps)
    }
    val compactGoalLabel = remember(stepsState.dailyGoal) {
        formatCompactStepGoal(stepsState.dailyGoal)
    }
    val distanceLabel = remember(stepsState.distanceKm) {
        String.format(Locale.getDefault(), "%.2f km", stepsState.distanceKm)
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(
                onClickLabel = "Open Steps History",
                onClick = onOpenHistory
            )
            .testTag("dashboard_steps_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = stepsAccent.copy(alpha = 0.14f),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.DirectionsWalk,
                                contentDescription = "Today's Steps",
                                tint = stepsAccent,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Today's Steps",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                if (stepsState.connectionState == StepsConnectionState.CONNECTED) {
                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("dashboard_steps_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Refresh activity",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            when (stepsState.connectionState) {
                StepsConnectionState.CONNECTED -> {
                    val animatedStepsProgress by animateFloatAsState(
                        targetValue = stepsState.progressFraction,
                        animationSpec = spring(),
                        label = "dashboardStepsProgress"
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            text = formattedSteps,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.testTag("dashboard_steps_count")
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "steps",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FitMetricPill(
                            icon = Icons.Filled.Route,
                            iconTint = MaterialTheme.colorScheme.primary,
                            value = distanceLabel,
                            label = "Distance",
                            modifier = Modifier.weight(1f)
                        )
                        FitMetricPill(
                            icon = Icons.Filled.Favorite,
                            iconTint = androidx.compose.ui.graphics.Color(0xFFE53935),
                            value = "${stepsState.heartPoints}",
                            label = "Heart Pts",
                            modifier = Modifier.weight(1f)
                        )
                        FitMetricPill(
                            icon = Icons.Filled.LocalFireDepartment,
                            iconTint = androidx.compose.ui.graphics.Color(0xFFFB8C00),
                            value = "${stepsState.caloriesKcal}",
                            label = "Cal",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LinearProgressIndicator(
                            progress = { animatedStepsProgress },
                            color = stepsAccent,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            strokeCap = StrokeCap.Round,
                            modifier = Modifier
                                .weight(1f)
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = compactGoalLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = stepsAccent,
                            modifier = Modifier.testTag("dashboard_steps_goal_label")
                        )
                    }

                    if (!stepsState.hasExtraFitnessPermissions) {
                        Surface(
                            onClick = onConnect,
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                            border = BorderStroke(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("grant_extra_fitness_permissions_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = androidx.compose.ui.graphics.Color(0xFFFB8C00),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Tap to sync Active Calories & Distance",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Text(
                                    text = "Allow",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                StepsConnectionState.PERMISSION_REQUIRED -> {
                    Text(
                        text = "Connect Health Connect to sync daily steps, km, heart points & calories.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = onConnect,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("connect_health_connect_button")
                        ) {
                            Text(
                                text = "Connect",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        OutlinedButton(
                            onClick = onOpenHistory,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("open_steps_history_button")
                        ) {
                            Text("History")
                        }
                    }
                }

                StepsConnectionState.PROVIDER_UPDATE_REQUIRED -> {
                    Button(
                        onClick = onInstallProvider,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("install_health_connect_button")
                    ) {
                        Text("Install / Update Health Connect")
                    }
                }

                StepsConnectionState.LOADING -> {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                    )
                }

                StepsConnectionState.SDK_UNAVAILABLE -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Tap to view Steps History screen",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FitMetricPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: androidx.compose.ui.graphics.Color,
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconTint,
                modifier = Modifier.size(16.dp)
            )
            Column {
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun formatCompactStepGoal(goal: Long): String {
    return when {
        goal < 1_000L -> goal.toString()
        goal % 1_000L == 0L -> "${goal / 1_000L}K"
        else -> {
            val formatted = String.format(Locale.US, "%.1f", goal / 1000.0).removeSuffix(".0")
            "${formatted}K"
        }
    }
}
