package com.example

import com.example.model.MealRelation
import com.example.model.TimeSlot
import com.example.notifications.ActiveMedicineAlarm
import com.example.notifications.AlarmStateBus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class AlarmStateBusUnitTest {

    @Before
    fun setUp() {
        AlarmStateBus.clearTriggeredForTesting()
    }

    @Test
    fun claimScheduledTrigger_deduplicatesWithinSameSlotMinuteAndAllowsTestOrSnooze() {
        val alarm = ActiveMedicineAlarm(
            instanceId = "inst_1",
            medicineId = "med_1",
            memberName = "Self",
            medicineName = "Dolo 650",
            power = "650 mg",
            dosage = "1 tablet",
            formLabel = "Tablet",
            mealRelation = MealRelation.AFTER_MEAL,
            slot = TimeSlot.MORNING,
            hour = 8,
            minute = 0,
            dateKey = "2026-12-09"
        )

        assertTrue(AlarmStateBus.canTriggerScheduled(alarm))
        assertTrue(AlarmStateBus.claimScheduledTrigger(alarm))
        assertFalse("Second scheduled claim in same minute should be deduped", AlarmStateBus.claimScheduledTrigger(alarm))
        assertFalse(AlarmStateBus.canTriggerScheduled(alarm))

        val snoozeAlarm = alarm.copy(instanceId = "inst_2", isSnooze = true)
        assertTrue("Snooze alarm must always trigger", AlarmStateBus.claimScheduledTrigger(snoozeAlarm))

        val previewAlarm = alarm.copy(instanceId = "inst_3", isTestPreview = true)
        assertTrue("Test preview must always trigger", AlarmStateBus.claimScheduledTrigger(previewAlarm))
    }

    @Test
    fun notificationId_neverZeroOrLessThan1001() {
        listOf("0", "", "med_1", "abc_xyz_999").forEach { id ->
            TimeSlot.entries.forEach { slot ->
                val alarm = ActiveMedicineAlarm(
                    instanceId = "i",
                    medicineId = id,
                    memberName = "Self",
                    medicineName = "Med",
                    power = "",
                    dosage = "1 dose",
                    formLabel = "Tablet",
                    mealRelation = MealRelation.AFTER_MEAL,
                    slot = slot,
                    hour = slot.defaultHour,
                    minute = slot.defaultMinute
                )
                assertTrue(
                    "notificationId must be >= 1001 for foreground service compatibility",
                    alarm.notificationId >= 1001
                )
            }
        }
    }

    @Test
    fun clearActiveAlarmIfMatches_onlyClearsMatchingInstance() {
        val alarm1 = ActiveMedicineAlarm(
            instanceId = "inst_a",
            medicineId = "med_1",
            memberName = "Self",
            medicineName = "Dolo",
            power = "500 mg",
            dosage = "1 tablet",
            formLabel = "Tablet",
            mealRelation = MealRelation.AFTER_MEAL,
            slot = TimeSlot.MORNING,
            hour = 8,
            minute = 0
        )
        AlarmStateBus.setActiveAlarm(alarm1)
        AlarmStateBus.clearActiveAlarmIfMatches("other_instance")
        assertEquals(alarm1, AlarmStateBus.activeAlarm.value)

        AlarmStateBus.clearActiveAlarmIfMatches("inst_a")
        assertNull(AlarmStateBus.activeAlarm.value)
    }
}
