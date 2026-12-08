package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.FamilyMember
import com.example.model.HealthRecord
import com.example.model.HealthRecordInput
import com.example.model.HealthRecordType
import com.example.model.SugarCategory
import com.example.model.formatDateKeyDmy
import com.example.model.formatDisplayDate
import com.example.model.formatSugarValue
import com.example.model.formatTime12h
import com.example.model.todayDateKey
import com.example.ui.components.MedSingleDatePickerDialog
import com.example.ui.components.MedTimePickerDialog
import com.example.ui.components.medtymOutlinedFieldColors
import com.example.ui.theme.AfternoonAccentDark
import com.example.ui.theme.AfternoonAccentLight
import com.example.ui.theme.AfternoonSurfaceDark
import com.example.ui.theme.AfternoonSurfaceLight
import com.example.ui.theme.MedCardBorderDarkOdd
import com.example.ui.theme.MedCardBorderLightOdd
import com.example.ui.theme.MedCardDarkEven
import com.example.ui.theme.MedCardDarkOdd
import com.example.ui.theme.MedCardLightEven
import com.example.ui.theme.MedCardLightOdd
import com.example.ui.theme.MorningAccentDark
import com.example.ui.theme.MorningAccentLight
import com.example.ui.theme.MorningSurfaceDark
import com.example.ui.theme.MorningSurfaceLight
import com.example.ui.theme.SuccessContainerDark
import com.example.ui.theme.SuccessContainerLight
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenDark
import java.util.Calendar
import kotlin.math.roundToInt

private sealed interface ActiveRecordForm {
    data class Bp(val editing: HealthRecord? = null) : ActiveRecordForm
    data class Sugar(val editing: HealthRecord? = null) : ActiveRecordForm
}

private data class ReadingAssessment(
    val label: String,
    val containerColor: Color,
    val contentColor: Color
)

@Composable
private fun assessBp(systolicMax: Int, diastolicMin: Int): ReadingAssessment {
    val dark = isSystemInDarkTheme()
    return when {
        systolicMax < 90 || diastolicMin < 60 -> ReadingAssessment(
            label = "Low BP",
            containerColor = if (dark) AfternoonSurfaceDark else AfternoonSurfaceLight,
            contentColor = if (dark) AfternoonAccentDark else AfternoonAccentLight
        )
        systolicMax < 120 && diastolicMin < 80 -> ReadingAssessment(
            label = "Normal",
            containerColor = if (dark) SuccessContainerDark else SuccessContainerLight,
            contentColor = if (dark) SuccessGreenDark else SuccessGreen
        )
        systolicMax < 140 && diastolicMin < 90 -> ReadingAssessment(
            label = "Elevated",
            containerColor = if (dark) MorningSurfaceDark else MorningSurfaceLight,
            contentColor = if (dark) MorningAccentDark else MorningAccentLight
        )
        else -> ReadingAssessment(
            label = "High BP",
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer
        )
    }
}

@Composable
private fun assessSugar(reading: Double, category: SugarCategory): ReadingAssessment {
    val dark = isSystemInDarkTheme()
    val isFasting = category == SugarCategory.BEFORE_BREAKFAST ||
        category == SugarCategory.BEFORE_LUNCH ||
        category == SugarCategory.BEFORE_DINNER
    val normalUpper = if (isFasting) 100.0 else 140.0
    val borderlineUpper = if (isFasting) 125.0 else 199.0

    return when {
        reading < 70.0 -> ReadingAssessment(
            label = "Low",
            containerColor = if (dark) AfternoonSurfaceDark else AfternoonSurfaceLight,
            contentColor = if (dark) AfternoonAccentDark else AfternoonAccentLight
        )
        reading <= normalUpper -> ReadingAssessment(
            label = "Normal",
            containerColor = if (dark) SuccessContainerDark else SuccessContainerLight,
            contentColor = if (dark) SuccessGreenDark else SuccessGreen
        )
        reading <= borderlineUpper -> ReadingAssessment(
            label = "Borderline",
            containerColor = if (dark) MorningSurfaceDark else MorningSurfaceLight,
            contentColor = if (dark) MorningAccentDark else MorningAccentLight
        )
        else -> ReadingAssessment(
            label = "High",
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecordsScreen(
    records: List<HealthRecord>,
    familyMembers: List<FamilyMember>,
    memberNamesById: Map<String, String>,
    defaultMemberId: String,
    showMemberBadge: Boolean,
    activeMemberLabel: String,
    isSaving: Boolean,
    onSaveRecord: (recordId: String?, input: HealthRecordInput, onSaved: () -> Unit) -> Unit,
    onDeleteRecord: (HealthRecord) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedSection by rememberSaveable { mutableStateOf(HealthRecordType.BP) }
    var addMenuExpanded by remember { mutableStateOf(false) }
    var activeForm by remember { mutableStateOf<ActiveRecordForm?>(null) }
    var pendingDelete by remember { mutableStateOf<HealthRecord?>(null) }

    BackHandler(enabled = activeForm != null) {
        activeForm = null
    }

    val bpRecords = remember(records) {
        records.filter { it.typeEnum() == HealthRecordType.BP }
    }
    val sugarRecords = remember(records) {
        records.filter { it.typeEnum() == HealthRecordType.SUGAR }
    }

    when (val form = activeForm) {
        is ActiveRecordForm.Bp -> {
            BpRecordFormDialog(
                existingRecord = form.editing,
                familyMembers = familyMembers,
                defaultMemberId = defaultMemberId,
                isSaving = isSaving,
                onDismiss = { activeForm = null },
                onSave = { recordId, input ->
                    onSaveRecord(recordId, input) {
                        selectedSection = HealthRecordType.BP
                        activeForm = null
                    }
                }
            )
        }
        is ActiveRecordForm.Sugar -> {
            SugarRecordFormDialog(
                existingRecord = form.editing,
                familyMembers = familyMembers,
                defaultMemberId = defaultMemberId,
                isSaving = isSaving,
                onDismiss = { activeForm = null },
                onSave = { recordId, input ->
                    onSaveRecord(recordId, input) {
                        selectedSection = HealthRecordType.SUGAR
                        activeForm = null
                    }
                }
            )
        }
        null -> Unit
    }

    pendingDelete?.let { target ->
        val isBp = target.typeEnum() == HealthRecordType.BP
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = {
                Text(if (isBp) "Delete BP Record?" else "Delete Sugar Record?")
            },
            text = {
                val readingSummary = if (isBp) {
                    "${target.systolicMax ?: "--"}/${target.diastolicMin ?: "--"} mmHg"
                } else {
                    "${target.sugarReading?.let(::formatSugarValue) ?: "--"} mg/dL (${target.sugarCategoryEnum().displayName})"
                }
                Text("Remove $readingSummary logged on ${formatDateKeyDmy(target.dateKey)} at ${target.formattedTime()}?")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteRecord(target)
                        pendingDelete = null
                    },
                    modifier = Modifier.testTag("confirm_delete_health_record_button")
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    val activeList = if (selectedSection == HealthRecordType.BP) bpRecords else sugarRecords
    val isDark = isSystemInDarkTheme()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header row with + add button right beside it
        item(key = "records_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Records",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "BP & Sugar history • $activeMemberLabel",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Box {
                    Button(
                        onClick = { addMenuExpanded = true },
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("records_add_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Add BP or Sugar Record",
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Add",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    DropdownMenu(
                        expanded = addMenuExpanded,
                        onDismissRequest = { addMenuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = {
                                Column {
                                    Text(
                                        text = "BP",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Date, time, min & max reading",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.MonitorHeart,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            onClick = {
                                addMenuExpanded = false
                                activeForm = ActiveRecordForm.Bp()
                            },
                            modifier = Modifier.testTag("add_bp_record_option")
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                        DropdownMenuItem(
                            text = {
                                Column {
                                    Text(
                                        text = "Sugar",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Date, time, meal category & reading",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.WaterDrop,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                            },
                            onClick = {
                                addMenuExpanded = false
                                activeForm = ActiveRecordForm.Sugar()
                            },
                            modifier = Modifier.testTag("add_sugar_record_option")
                        )
                    }
                }
            }
        }

        // Separate BP and Sugar sections toggle
        item(key = "records_type_switcher") {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = selectedSection == HealthRecordType.BP,
                    onClick = { selectedSection = HealthRecordType.BP },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    icon = {
                        Icon(
                            imageVector = Icons.Filled.MonitorHeart,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    label = {
                        Text(
                            text = "BP (${bpRecords.size})",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    modifier = Modifier.testTag("records_tab_bp")
                )
                SegmentedButton(
                    selected = selectedSection == HealthRecordType.SUGAR,
                    onClick = { selectedSection = HealthRecordType.SUGAR },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    icon = {
                        Icon(
                            imageVector = Icons.Filled.WaterDrop,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    label = {
                        Text(
                            text = "Sugar (${sugarRecords.size})",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    modifier = Modifier.testTag("records_tab_sugar")
                )
            }
        }

        // Summary Card for the selected section
        item(key = "records_summary_${selectedSection.name}") {
            if (selectedSection == HealthRecordType.BP) {
                BpSummaryCard(bpRecords = bpRecords)
            } else {
                SugarSummaryCard(sugarRecords = sugarRecords)
            }
        }

        if (activeList.isEmpty()) {
            item(key = "records_empty_${selectedSection.name}") {
                EmptyRecordsStateCard(
                    type = selectedSection,
                    onAddClick = {
                        activeForm = if (selectedSection == HealthRecordType.BP) {
                            ActiveRecordForm.Bp()
                        } else {
                            ActiveRecordForm.Sugar()
                        }
                    }
                )
            }
        } else {
            itemsIndexed(
                items = activeList,
                key = { _, rec -> rec.id }
            ) { index, record ->
                val isOdd = index % 2 == 1
                val containerColor = when {
                    isDark && isOdd -> MedCardDarkOdd
                    isDark -> MedCardDarkEven
                    isOdd -> MedCardLightOdd
                    else -> MedCardLightEven
                }
                val borderStroke = when {
                    isDark && isOdd -> BorderStroke(1.dp, MedCardBorderDarkOdd)
                    isOdd -> BorderStroke(1.dp, MedCardBorderLightOdd)
                    else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f))
                }
                val memberName = memberNamesById[record.memberId] ?: "Self"

                if (record.typeEnum() == HealthRecordType.BP) {
                    BpHistoryRecordCard(
                        record = record,
                        memberName = memberName,
                        showMemberBadge = showMemberBadge,
                        containerColor = containerColor,
                        borderStroke = borderStroke,
                        onEdit = { activeForm = ActiveRecordForm.Bp(editing = record) },
                        onDelete = { pendingDelete = record }
                    )
                } else {
                    SugarHistoryRecordCard(
                        record = record,
                        memberName = memberName,
                        showMemberBadge = showMemberBadge,
                        containerColor = containerColor,
                        borderStroke = borderStroke,
                        onEdit = { activeForm = ActiveRecordForm.Sugar(editing = record) },
                        onDelete = { pendingDelete = record }
                    )
                }
            }
        }
    }
}

@Composable
private fun BpSummaryCard(bpRecords: List<HealthRecord>) {
    val latest = bpRecords.firstOrNull()
    val validPairs = bpRecords.mapNotNull { rec ->
        val sys = rec.systolicMax
        val dia = rec.diastolicMin
        if (sys != null && dia != null) sys to dia else null
    }
    val avgSys = if (validPairs.isNotEmpty()) validPairs.map { it.first }.average().roundToInt() else null
    val avgDia = if (validPairs.isNotEmpty()) validPairs.map { it.second }.average().roundToInt() else null

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Favorite,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Blood Pressure Overview",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (latest?.systolicMax != null && latest.diastolicMin != null) {
                    val status = assessBp(latest.systolicMax, latest.diastolicMin)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = status.containerColor
                    ) {
                        Text(
                            text = status.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = status.contentColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Latest Reading",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (latest?.systolicMax != null && latest.diastolicMin != null) {
                            "${latest.systolicMax}/${latest.diastolicMin} mmHg"
                        } else {
                            "-- / -- mmHg"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Average (${bpRecords.size} logs)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (avgSys != null && avgDia != null) {
                            "$avgSys/$avgDia mmHg"
                        } else {
                            "-- / -- mmHg"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun SugarSummaryCard(sugarRecords: List<HealthRecord>) {
    val latest = sugarRecords.firstOrNull()
    val validValues = sugarRecords.mapNotNull { it.sugarReading }
    val avg = if (validValues.isNotEmpty()) validValues.average() else null

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.WaterDrop,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Blood Sugar Overview",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (latest?.sugarReading != null) {
                    val status = assessSugar(latest.sugarReading, latest.sugarCategoryEnum())
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = status.containerColor
                    ) {
                        Text(
                            text = status.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = status.contentColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = latest?.let { "Latest • ${it.sugarCategoryEnum().displayName}" } ?: "Latest Reading",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = latest?.sugarReading?.let { "${formatSugarValue(it)} mg/dL" } ?: "-- mg/dL",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Average (${sugarRecords.size} logs)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = avg?.let { "${formatSugarValue(it)} mg/dL" } ?: "-- mg/dL",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyRecordsStateCard(
    type: HealthRecordType,
    onAddClick: () -> Unit
) {
    val isBp = type == HealthRecordType.BP
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (isBp) Icons.Filled.MonitorHeart else Icons.Filled.WaterDrop,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp)
            )
            Text(
                text = if (isBp) "No BP readings logged yet" else "No Sugar readings logged yet",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = if (isBp) {
                    "Tap + Add to record date, time, min and max blood pressure readings."
                } else {
                    "Tap + Add to log blood sugar by meal category, reading and remarks."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(
                onClick = onAddClick,
                modifier = Modifier.testTag(
                    if (isBp) "empty_add_bp_button" else "empty_add_sugar_button"
                )
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isBp) "Add BP Reading" else "Add Sugar Reading")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BpHistoryRecordCard(
    record: HealthRecord,
    memberName: String,
    showMemberBadge: Boolean,
    containerColor: Color,
    borderStroke: BorderStroke,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val sys = record.systolicMax ?: 0
    val dia = record.diastolicMin ?: 0
    val status = assessBp(sys, dia)

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = borderStroke,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("bp_record_card_${record.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "${formatDisplayDate(record.dateKey)} • ${record.formattedTime()}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (showMemberBadge) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Person,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = memberName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("edit_record_${record.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = "Edit BP record",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("delete_record_${record.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Delete BP record",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column {
                        Text(
                            text = "Max (Systolic)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "$sys",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        text = "/",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Column {
                        Text(
                            text = "Min (Diastolic)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "$dia mmHg",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = status.containerColor
                ) {
                    Text(
                        text = status.label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = status.contentColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            if (record.remarks.isNotBlank()) {
                Text(
                    text = record.remarks,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SugarHistoryRecordCard(
    record: HealthRecord,
    memberName: String,
    showMemberBadge: Boolean,
    containerColor: Color,
    borderStroke: BorderStroke,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val category = record.sugarCategoryEnum()
    val reading = record.sugarReading ?: 0.0
    val status = assessSugar(reading, category)

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = borderStroke,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sugar_record_card_${record.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "${formatDisplayDate(record.dateKey)} • ${record.formattedTime()}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (showMemberBadge) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Person,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = memberName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("edit_record_${record.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = "Edit Sugar record",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("delete_record_${record.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Delete Sugar record",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f)
                    ) {
                        Text(
                            text = category.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = "${formatSugarValue(reading)} mg/dL",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = status.containerColor
                ) {
                    Text(
                        text = status.label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = status.contentColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            if (record.remarks.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Remarks: ${record.remarks}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MemberSelectorField(
    familyMembers: List<FamilyMember>,
    selectedMemberId: String,
    onSelectMember: (String) -> Unit
) {
    if (familyMembers.size <= 1) return
    var expanded by remember { mutableStateOf(false) }
    val selectedMember = familyMembers.firstOrNull { it.id == selectedMemberId } ?: familyMembers.first()

    Box(modifier = Modifier.fillMaxWidth()) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable { expanded = true }
                .testTag("record_member_dropdown")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = "Family Member",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = selectedMember.name,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowDown,
                    contentDescription = "Choose family member",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            familyMembers.forEach { member ->
                DropdownMenuItem(
                    text = { Text(member.name) },
                    trailingIcon = if (member.id == selectedMember.id) {
                        {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    } else null,
                    onClick = {
                        onSelectMember(member.id)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun DateAndTimePickerRow(
    dateKey: String,
    hour: Int,
    minute: Int,
    dateTestTag: String,
    timeTestTag: String,
    onPickDate: () -> Unit,
    onPickTime: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onPickDate)
                .testTag(dateTestTag)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.DateRange,
                    contentDescription = "Select Date",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Column {
                    Text(
                        text = "Date",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = formatDateKeyDmy(dateKey),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onPickTime)
                .testTag(timeTestTag)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Schedule,
                    contentDescription = "Select Time",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Column {
                    Text(
                        text = "Time",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = formatTime12h(hour, minute),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun BpRecordFormDialog(
    existingRecord: HealthRecord?,
    familyMembers: List<FamilyMember>,
    defaultMemberId: String,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (recordId: String?, HealthRecordInput) -> Unit
) {
    val nowCal = remember { Calendar.getInstance() }
    val initialMemberId = existingRecord?.memberId
        ?: defaultMemberId.takeIf { id -> familyMembers.any { it.id == id } }
        ?: familyMembers.firstOrNull()?.id
        ?: FamilyMember.SELF_ID

    var memberId by remember(existingRecord) { mutableStateOf(initialMemberId) }
    var dateKey by remember(existingRecord) {
        mutableStateOf(existingRecord?.dateKey?.ifBlank { todayDateKey() } ?: todayDateKey())
    }
    var hour by remember(existingRecord) {
        mutableIntStateOf(existingRecord?.hour ?: nowCal.get(Calendar.HOUR_OF_DAY))
    }
    var minute by remember(existingRecord) {
        mutableIntStateOf(existingRecord?.minute ?: nowCal.get(Calendar.MINUTE))
    }
    var minText by remember(existingRecord) {
        mutableStateOf(existingRecord?.diastolicMin?.toString() ?: "")
    }
    var maxText by remember(existingRecord) {
        mutableStateOf(existingRecord?.systolicMax?.toString() ?: "")
    }
    var remarks by remember(existingRecord) {
        mutableStateOf(existingRecord?.remarks ?: "")
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    if (showDatePicker) {
        MedSingleDatePickerDialog(
            title = "Select BP Date",
            initialDateKey = dateKey,
            onDismiss = { showDatePicker = false },
            onConfirm = { picked ->
                dateKey = picked
                showDatePicker = false
            }
        )
    }

    if (showTimePicker) {
        MedTimePickerDialog(
            title = "Select BP Time",
            initialHour = hour,
            initialMinute = minute,
            onDismiss = { showTimePicker = false },
            onConfirm = { pickedHour, pickedMinute ->
                hour = pickedHour
                minute = pickedMinute
                showTimePicker = false
            }
        )
    }

    val parsedMin = minText.toIntOrNull()
    val parsedMax = maxText.toIntOrNull()
    val isLiveValid = parsedMin != null && parsedMax != null &&
        parsedMax in 30..350 && parsedMin in 20..250 && parsedMax > parsedMin

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.MonitorHeart,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (existingRecord == null) "Add BP Record" else "Edit BP Record",
                    style = MaterialTheme.typography.titleLarge
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MemberSelectorField(
                    familyMembers = familyMembers,
                    selectedMemberId = memberId,
                    onSelectMember = { memberId = it }
                )

                DateAndTimePickerRow(
                    dateKey = dateKey,
                    hour = hour,
                    minute = minute,
                    dateTestTag = "bp_date_field",
                    timeTestTag = "bp_time_field",
                    onPickDate = { showDatePicker = true },
                    onPickTime = { showTimePicker = true }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = minText,
                        onValueChange = { raw ->
                            minText = raw.filter { it.isDigit() }.take(3)
                            validationError = null
                        },
                        label = { Text("Reading Min") },
                        placeholder = { Text("80") },
                        suffix = { Text("mmHg") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = medtymOutlinedFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("bp_min_input")
                    )

                    OutlinedTextField(
                        value = maxText,
                        onValueChange = { raw ->
                            maxText = raw.filter { it.isDigit() }.take(3)
                            validationError = null
                        },
                        label = { Text("Reading Max") },
                        placeholder = { Text("120") },
                        suffix = { Text("mmHg") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = medtymOutlinedFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("bp_max_input")
                    )
                }

                if (isLiveValid && parsedMax != null && parsedMin != null) {
                    val status = assessBp(parsedMax, parsedMin)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = status.containerColor,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "$parsedMax / $parsedMin mmHg • ${status.label}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = status.contentColor,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = remarks,
                    onValueChange = { remarks = it.take(200) },
                    label = { Text("Remarks (Optional)") },
                    placeholder = { Text("e.g. Left arm, seated rest") },
                    maxLines = 2,
                    colors = medtymOutlinedFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bp_remarks_input")
                )

                if (validationError != null) {
                    Text(
                        text = validationError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val minVal = minText.toIntOrNull()
                    val maxVal = maxText.toIntOrNull()
                    when {
                        minVal == null || minVal !in 20..250 ->
                            validationError = "Enter a valid Min (Diastolic) reading (20–250)."
                        maxVal == null || maxVal !in 30..350 ->
                            validationError = "Enter a valid Max (Systolic) reading (30–350)."
                        maxVal <= minVal ->
                            validationError = "Max reading must be higher than Min reading."
                        else -> {
                            onSave(
                                existingRecord?.id,
                                HealthRecordInput(
                                    memberId = memberId,
                                    type = HealthRecordType.BP,
                                    dateKey = dateKey,
                                    hour = hour,
                                    minute = minute,
                                    systolicMax = maxVal,
                                    diastolicMin = minVal,
                                    remarks = remarks.trim()
                                )
                            )
                        }
                    }
                },
                enabled = !isSaving,
                modifier = Modifier.testTag("bp_save_button")
            ) {
                Text(if (isSaving) "Saving..." else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SugarRecordFormDialog(
    existingRecord: HealthRecord?,
    familyMembers: List<FamilyMember>,
    defaultMemberId: String,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (recordId: String?, HealthRecordInput) -> Unit
) {
    val nowCal = remember { Calendar.getInstance() }
    val initialMemberId = existingRecord?.memberId
        ?: defaultMemberId.takeIf { id -> familyMembers.any { it.id == id } }
        ?: familyMembers.firstOrNull()?.id
        ?: FamilyMember.SELF_ID

    var memberId by remember(existingRecord) { mutableStateOf(initialMemberId) }
    var dateKey by remember(existingRecord) {
        mutableStateOf(existingRecord?.dateKey?.ifBlank { todayDateKey() } ?: todayDateKey())
    }
    var hour by remember(existingRecord) {
        mutableIntStateOf(existingRecord?.hour ?: nowCal.get(Calendar.HOUR_OF_DAY))
    }
    var minute by remember(existingRecord) {
        mutableIntStateOf(existingRecord?.minute ?: nowCal.get(Calendar.MINUTE))
    }
    var selectedCategory by remember(existingRecord) {
        mutableStateOf(
            existingRecord?.sugarCategory?.takeIf { it.isNotBlank() }
                ?.let { SugarCategory.fromRaw(it) }
                ?: SugarCategory.BEFORE_BREAKFAST
        )
    }
    var readingText by remember(existingRecord) {
        mutableStateOf(existingRecord?.sugarReading?.let(::formatSugarValue) ?: "")
    }
    var remarks by remember(existingRecord) {
        mutableStateOf(existingRecord?.remarks ?: "")
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    if (showDatePicker) {
        MedSingleDatePickerDialog(
            title = "Select Sugar Date",
            initialDateKey = dateKey,
            onDismiss = { showDatePicker = false },
            onConfirm = { picked ->
                dateKey = picked
                showDatePicker = false
            }
        )
    }

    if (showTimePicker) {
        MedTimePickerDialog(
            title = "Select Sugar Time",
            initialHour = hour,
            initialMinute = minute,
            onDismiss = { showTimePicker = false },
            onConfirm = { pickedHour, pickedMinute ->
                hour = pickedHour
                minute = pickedMinute
                showTimePicker = false
            }
        )
    }

    val parsedReading = readingText.toDoubleOrNull()
    val isLiveValid = parsedReading != null && parsedReading in 10.0..1000.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.WaterDrop,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (existingRecord == null) "Add Sugar Record" else "Edit Sugar Record",
                    style = MaterialTheme.typography.titleLarge
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MemberSelectorField(
                    familyMembers = familyMembers,
                    selectedMemberId = memberId,
                    onSelectMember = { memberId = it }
                )

                DateAndTimePickerRow(
                    dateKey = dateKey,
                    hour = hour,
                    minute = minute,
                    dateTestTag = "sugar_date_field",
                    timeTestTag = "sugar_time_field",
                    onPickDate = { showDatePicker = true },
                    onPickTime = { showTimePicker = true }
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Category",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SugarCategory.entries.forEach { category ->
                            val selected = selectedCategory == category
                            FilterChip(
                                selected = selected,
                                onClick = { selectedCategory = category },
                                label = {
                                    Text(
                                        text = category.displayName,
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1
                                    )
                                },
                                leadingIcon = if (selected) {
                                    {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                } else null,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                    selectedLeadingIconColor = MaterialTheme.colorScheme.secondary
                                ),
                                modifier = Modifier.testTag("sugar_category_${category.name}")
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = readingText,
                    onValueChange = { raw ->
                        val filtered = buildString {
                            var dotSeen = false
                            for (ch in raw) {
                                if (ch.isDigit()) append(ch)
                                else if (ch == '.' && !dotSeen && isNotEmpty()) {
                                    append(ch)
                                    dotSeen = true
                                }
                            }
                        }.take(6)
                        readingText = filtered
                        validationError = null
                    },
                    label = { Text("Reading") },
                    placeholder = { Text("e.g. 115") },
                    suffix = { Text("mg/dL") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = medtymOutlinedFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sugar_reading_input")
                )

                if (isLiveValid && parsedReading != null) {
                    val status = assessSugar(parsedReading, selectedCategory)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = status.containerColor,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "${formatSugarValue(parsedReading)} mg/dL (${selectedCategory.displayName}) • ${status.label}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = status.contentColor,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = remarks,
                    onValueChange = { remarks = it.take(200) },
                    label = { Text("Remarks") },
                    placeholder = { Text("e.g. Fasting, light dinner, felt dizzy") },
                    minLines = 2,
                    maxLines = 3,
                    colors = medtymOutlinedFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sugar_remarks_input")
                )

                if (validationError != null) {
                    Text(
                        text = validationError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val value = readingText.toDoubleOrNull()
                    if (value == null || value !in 10.0..1000.0) {
                        validationError = "Enter a valid sugar reading between 10 and 1000 mg/dL."
                    } else {
                        onSave(
                            existingRecord?.id,
                            HealthRecordInput(
                                memberId = memberId,
                                type = HealthRecordType.SUGAR,
                                dateKey = dateKey,
                                hour = hour,
                                minute = minute,
                                sugarCategory = selectedCategory,
                                sugarReading = value,
                                remarks = remarks.trim()
                            )
                        )
                    }
                },
                enabled = !isSaving,
                modifier = Modifier.testTag("sugar_save_button")
            ) {
                Text(if (isSaving) "Saving..." else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
