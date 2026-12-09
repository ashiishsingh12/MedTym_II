package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.Medicine
import com.example.model.RecurrenceRule
import com.example.model.TimeSlot
import com.example.model.formatDateKeyDmy
import com.example.model.formatTime12h
import com.example.ui.components.GoogleCalendarRecurrenceDialog
import com.example.ui.components.SlotChipBadge
import com.example.ui.components.iconVector
import com.example.ui.theme.MedCardBorderDarkOdd
import com.example.ui.theme.MedCardBorderLightOdd
import com.example.ui.theme.MedCardDarkEven
import com.example.ui.theme.MedCardDarkOdd
import com.example.ui.theme.MedCardLightEven
import com.example.ui.theme.MedCardLightOdd

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MedicinesScreen(
    medicines: List<Medicine>,
    memberNamesById: Map<String, String> = emptyMap(),
    showMemberBadge: Boolean = false,
    activeMemberLabel: String = "Self",
    isSaving: Boolean = false,
    onAddMedicine: () -> Unit,
    onEditMedicine: (Medicine) -> Unit,
    onToggleActive: (Medicine, Boolean) -> Unit,
    onDeleteMedicine: (Medicine) -> Unit,
    onUpdateRecurrence: (Medicine, RecurrenceRule) -> Unit = { _, _ -> },
    onTestNotification: (Medicine) -> Unit,
    onOpenRingtoneSettings: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var pendingDelete by remember { mutableStateOf<Medicine?>(null) }
    var extendingMedicine by remember { mutableStateOf<Medicine?>(null) }

    extendingMedicine?.let { medToExtend ->
        GoogleCalendarRecurrenceDialog(
            title = if (medToExtend.isCourseEnded()) "Extend Repeat Schedule" else "Repeat Schedule",
            medicineName = medToExtend.name,
            initialRule = medToExtend.recurrenceRule(),
            isSaving = isSaving,
            confirmButtonLabel = "Save Schedule",
            onDismiss = { extendingMedicine = null },
            onConfirm = { updatedRule ->
                onUpdateRecurrence(medToExtend, updatedRule)
                extendingMedicine = null
            }
        )
    }

    pendingDelete?.let { medToDelete ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Remove ${medToDelete.name}?") },
            text = {
                Text("This will stop its morning, afternoon, evening, and night reminder alerts and remove it from your timetable.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteMedicine(medToDelete)
                        pendingDelete = null
                    },
                    modifier = Modifier.testTag("confirm_delete_medicine_button")
                ) {
                    Text("Remove", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Medicine Timetable",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "$activeMemberLabel • ${medicines.count { it.active }} active • ${medicines.size} total",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                OutlinedButton(
                    onClick = onOpenRingtoneSettings,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("timetable_ringtone_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.MusicNote,
                        contentDescription = "Alarm Ringtone",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Tone")
                }
            }
        }

        if (medicines.isEmpty()) {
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
                        Text(
                            text = "No medicines added yet",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Tap + below to create a morning, afternoon, evening, or night schedule with alert notifications.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            itemsIndexed(items = medicines, key = { _, it -> it.id }) { index, medicine ->
                val isAlternateShade = index % 2 == 1
                val dark = isSystemInDarkTheme()
                val cardContainer = when {
                    !medicine.active && isAlternateShade -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
                    !medicine.active -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
                    dark -> if (isAlternateShade) MedCardDarkOdd else MedCardDarkEven
                    else -> if (isAlternateShade) MedCardLightOdd else MedCardLightEven
                }
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = cardContainer),
                    border = null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("medicine_card_${medicine.id}")
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = medicine.formIconCategory().iconVector(),
                                    contentDescription = medicine.formDisplayName(),
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = medicine.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val medSubtitle = listOfNotNull(
                                    medicine.power.trim().takeIf { it.isNotEmpty() },
                                    medicine.dosage.trim().takeIf { it.isNotEmpty() },
                                    medicine.formDisplayName()
                                ).joinToString(" • ")
                                Text(
                                    text = medSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (showMemberBadge) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Person,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text(
                                                text = "For ${memberNamesById[medicine.memberId] ?: "Self"}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                    }
                                }
                            }
                            Switch(
                                checked = medicine.active,
                                onCheckedChange = { onToggleActive(medicine, it) },
                                modifier = Modifier.testTag("medicine_active_switch_${medicine.id}")
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TimeSlot.entries.forEach { slot ->
                                if (medicine.isSlotEnabled(slot)) {
                                    SlotChipBadge(
                                        slot = slot,
                                        timeLabel = formatTime12h(
                                            medicine.hourFor(slot),
                                            medicine.minuteFor(slot)
                                        ),
                                        mealLabel = medicine.mealRelationFor(slot).shortTag
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        val ended = medicine.isCourseEnded()
                        val upcoming = medicine.isCourseUpcoming()
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = when {
                                ended -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f)
                                upcoming -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                                else -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.EventRepeat,
                                    contentDescription = null,
                                    tint = if (ended) MaterialTheme.colorScheme.error
                                    else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = medicine.formattedDateRange(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (ended) MaterialTheme.colorScheme.onErrorContainer
                                    else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f, fill = false),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val statusText = when {
                                    ended -> "• Ended"
                                    upcoming -> "• Starts ${formatDateKeyDmy(medicine.startDateKey!!)}"
                                    else -> "• Active"
                                }
                                Text(
                                    text = statusText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (ended) MaterialTheme.colorScheme.error
                                    else MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        if (medicine.notes.isNotBlank()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = medicine.notes,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = { onTestNotification(medicine) },
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("test_alert_button_${medicine.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.NotificationsActive,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Test Alert", style = MaterialTheme.typography.labelSmall)
                                }

                                OutlinedButton(
                                    onClick = { extendingMedicine = medicine },
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("extend_course_button_${medicine.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.EventRepeat,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (medicine.isCourseEnded()) "Extend" else "Repeat",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { onEditMedicine(medicine) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("edit_medicine_button_${medicine.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Edit,
                                        contentDescription = "Edit ${medicine.name}",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                IconButton(
                                    onClick = { pendingDelete = medicine },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("delete_medicine_button_${medicine.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteOutline,
                                        contentDescription = "Delete ${medicine.name}",
                                        tint = MaterialTheme.colorScheme.error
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
