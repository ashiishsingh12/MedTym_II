package com.example.notifications

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.MealRelation
import com.example.model.TimeSlot
import com.example.model.todayDateKey
import com.example.ui.screens.GoogleMedicineAlarmScreen
import com.example.ui.theme.MedTimeTheme
import java.util.UUID

class MedicineAlarmActivity : ComponentActivity() {

    private var intentAlarmState by mutableStateOf<ActiveMedicineAlarm?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            runCatching {
                val keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
                keyguardManager?.requestDismissKeyguard(this, null)
            }
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        enableEdgeToEdge()

        val initialAlarm = extractAlarmFromIntent(intent) ?: AlarmStateBus.activeAlarm.value
        if (initialAlarm == null) {
            finish()
            return
        }
        intentAlarmState = initialAlarm

        setContent {
            MedTimeTheme {
                val activeAlarm by AlarmStateBus.activeAlarm.collectAsStateWithLifecycle()
                val shownAlarm = activeAlarm ?: intentAlarmState ?: initialAlarm
                var sawNonNullActive by remember(shownAlarm.instanceId) {
                    mutableStateOf(activeAlarm != null)
                }

                LaunchedEffect(activeAlarm) {
                    if (activeAlarm != null) {
                        sawNonNullActive = true
                    } else if (sawNonNullActive) {
                        finish()
                    }
                }

                GoogleMedicineAlarmScreen(
                    alarm = shownAlarm,
                    onMarkTaken = {
                        AlarmPlaybackService.stopMarkTaken(this, shownAlarm)
                        Toast.makeText(
                            this,
                            if (shownAlarm.isTestPreview) "Test alarm stopped"
                            else "Marked ${shownAlarm.medicineName} as taken",
                            Toast.LENGTH_SHORT
                        ).show()
                        finish()
                    },
                    onSnooze = {
                        AlarmPlaybackService.stopSnooze(this, shownAlarm, 10)
                        Toast.makeText(
                            this,
                            "Snoozed ${shownAlarm.medicineName} for 10 minutes",
                            Toast.LENGTH_SHORT
                        ).show()
                        finish()
                    },
                    onDismiss = {
                        AlarmPlaybackService.stopDismiss(this, shownAlarm)
                        finish()
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractAlarmFromIntent(intent)?.let { updated ->
            intentAlarmState = updated
        }
    }

    private fun extractAlarmFromIntent(intent: Intent?): ActiveMedicineAlarm? {
        if (intent == null) return null
        val medicineId = intent.getStringExtra(ReminderReceiver.EXTRA_MEDICINE_ID) ?: return null
        val slot = TimeSlot.fromRaw(intent.getStringExtra(ReminderReceiver.EXTRA_SLOT))
        return ActiveMedicineAlarm(
            instanceId = intent.getStringExtra(AlarmPlaybackService.EXTRA_INSTANCE_ID)
                ?: UUID.randomUUID().toString(),
            medicineId = medicineId,
            memberName = intent.getStringExtra(ReminderReceiver.EXTRA_MEMBER_NAME)?.ifBlank { "Self" } ?: "Self",
            medicineName = intent.getStringExtra(ReminderReceiver.EXTRA_MEDICINE_NAME)?.ifBlank { "Medicine" } ?: "Medicine",
            power = intent.getStringExtra(ReminderReceiver.EXTRA_POWER).orEmpty(),
            dosage = intent.getStringExtra(ReminderReceiver.EXTRA_DOSAGE)?.ifBlank { "1 dose" } ?: "1 dose",
            formLabel = intent.getStringExtra(ReminderReceiver.EXTRA_FORM_LABEL).orEmpty(),
            mealRelation = MealRelation.fromRaw(intent.getStringExtra(ReminderReceiver.EXTRA_MEAL_RELATION)),
            slot = slot,
            hour = intent.getIntExtra(ReminderReceiver.EXTRA_HOUR, slot.defaultHour),
            minute = intent.getIntExtra(ReminderReceiver.EXTRA_MINUTE, slot.defaultMinute),
            dateKey = intent.getStringExtra(AlarmPlaybackService.EXTRA_DATE_KEY)?.ifBlank { null } ?: todayDateKey(),
            isSnooze = intent.getBooleanExtra(ReminderReceiver.EXTRA_IS_SNOOZE, false),
            isTestPreview = intent.getBooleanExtra(AlarmPlaybackService.EXTRA_IS_TEST_PREVIEW, false)
        )
    }
}
