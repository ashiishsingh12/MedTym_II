package com.example.notifications

import com.example.model.MealRelation
import com.example.model.TimeSlot
import com.example.model.todayDateKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Collections

data class ActiveMedicineAlarm(
    val instanceId: String,
    val medicineId: String,
    val memberName: String,
    val medicineName: String,
    val power: String,
    val dosage: String,
    val formLabel: String,
    val mealRelation: MealRelation,
    val slot: TimeSlot,
    val hour: Int,
    val minute: Int,
    val dateKey: String = todayDateKey(),
    val isSnooze: Boolean = false,
    val isTestPreview: Boolean = false,
    val triggeredAtMillis: Long = System.currentTimeMillis()
) {
    val dedupeKey: String
        get() = "${dateKey}_${slot.name}_${medicineId}_${hour}_${minute}"

    val notificationId: Int
        get() = ("alarm_${medicineId}_${slot.name}".hashCode() and 0x7FFFFFFF).coerceAtLeast(1001)
}

object AlarmStateBus {
    private val _activeAlarm = MutableStateFlow<ActiveMedicineAlarm?>(null)
    val activeAlarm: StateFlow<ActiveMedicineAlarm?> = _activeAlarm.asStateFlow()

    private val triggeredKeys: MutableSet<String> =
        Collections.synchronizedSet(HashSet())

    fun canTriggerScheduled(alarm: ActiveMedicineAlarm): Boolean {
        if (alarm.isTestPreview || alarm.isSnooze) return true
        val current = _activeAlarm.value
        if (current != null && current.dedupeKey == alarm.dedupeKey) {
            return false
        }
        return !triggeredKeys.contains(alarm.dedupeKey)
    }

    fun claimScheduledTrigger(alarm: ActiveMedicineAlarm): Boolean {
        if (alarm.isTestPreview || alarm.isSnooze) return true
        val current = _activeAlarm.value
        if (current != null && current.dedupeKey == alarm.dedupeKey) {
            return false
        }
        return triggeredKeys.add(alarm.dedupeKey)
    }

    fun markHandledForToday(dateKey: String, medicineId: String, slot: TimeSlot, hour: Int, minute: Int) {
        triggeredKeys.add("${dateKey}_${slot.name}_${medicineId}_${hour}_${minute}")
    }

    fun setActiveAlarm(alarm: ActiveMedicineAlarm?) {
        _activeAlarm.value = alarm
    }

    fun clearActiveAlarmIfMatches(instanceId: String? = null) {
        val current = _activeAlarm.value ?: return
        if (instanceId == null || current.instanceId == instanceId) {
            _activeAlarm.value = null
        }
    }

    fun clearTriggeredForTesting() {
        triggeredKeys.clear()
        _activeAlarm.value = null
    }
}
