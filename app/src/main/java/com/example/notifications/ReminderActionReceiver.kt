package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.example.data.MedicationRepository
import com.example.data.auth.REQUIRE_EMAIL_VERIFICATION
import com.example.model.DoseStatus
import com.example.model.MealRelation
import com.example.model.Medicine
import com.example.model.TimeSlot
import com.example.model.todayDateKey
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val appCtx = context.applicationContext
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, -1)
        if (notificationId != -1) {
            runCatching { NotificationManagerCompat.from(appCtx).cancel(notificationId) }
        }

        val medicineId = intent.getStringExtra(ReminderReceiver.EXTRA_MEDICINE_ID)
        val instanceId = intent.getStringExtra(AlarmPlaybackService.EXTRA_INSTANCE_ID)
        val isTestPreview = intent.getBooleanExtra(AlarmPlaybackService.EXTRA_IS_TEST_PREVIEW, false)

        // Always silence any active alarm service & clear active state cleanly without calling startService()
        AlarmStateBus.clearActiveAlarmIfMatches(instanceId)
        runCatching {
            appCtx.stopService(Intent(appCtx, AlarmPlaybackService::class.java))
        }

        if (medicineId == null) return

        val slot = TimeSlot.fromRaw(intent.getStringExtra(ReminderReceiver.EXTRA_SLOT))
        val alarmNotifId = ("alarm_${medicineId}_${slot.name}".hashCode() and 0x7FFFFFFF).coerceAtLeast(1001)
        runCatching { NotificationManagerCompat.from(appCtx).cancel(alarmNotifId) }

        val memberName = intent.getStringExtra(ReminderReceiver.EXTRA_MEMBER_NAME)?.ifBlank { "Self" } ?: "Self"
        val medicineName = intent.getStringExtra(ReminderReceiver.EXTRA_MEDICINE_NAME) ?: "Medicine"
        val power = intent.getStringExtra(ReminderReceiver.EXTRA_POWER).orEmpty()
        val dosage = intent.getStringExtra(ReminderReceiver.EXTRA_DOSAGE) ?: "1 dose"
        val formLabel = intent.getStringExtra(ReminderReceiver.EXTRA_FORM_LABEL).orEmpty()
        val mealRelation = MealRelation.fromRaw(intent.getStringExtra(ReminderReceiver.EXTRA_MEAL_RELATION))
        val hour = intent.getIntExtra(ReminderReceiver.EXTRA_HOUR, slot.defaultHour)
        val minute = intent.getIntExtra(ReminderReceiver.EXTRA_MINUTE, slot.defaultMinute)
        val dateKey = intent.getStringExtra(AlarmPlaybackService.EXTRA_DATE_KEY)?.ifBlank { null }
            ?: todayDateKey()

        when (intent.action) {
            ACTION_DISMISS -> {
                // Already stopped service, cancelled notifications, and cleared active alarm above.
            }

            ACTION_SNOOZE -> {
                MedicationReminderScheduler.scheduleSnoozeAlarm(
                    context = appCtx,
                    medicineId = medicineId,
                    memberName = memberName,
                    medicineName = medicineName,
                    power = power,
                    dosage = dosage,
                    formLabel = formLabel,
                    mealRelation = mealRelation,
                    slot = slot,
                    hour = hour,
                    minute = minute,
                    delayMinutes = AlarmPlaybackService.DEFAULT_SNOOZE_MINUTES
                )
            }

            ACTION_MARK_TAKEN -> {
                if (isTestPreview) return
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        runCatching {
                            if (FirebaseApp.getApps(appCtx).isEmpty()) {
                                FirebaseApp.initializeApp(appCtx)
                            }
                        }
                        val uid = runCatching {
                            Firebase.auth.currentUser
                                ?.takeIf { !REQUIRE_EMAIL_VERIFICATION || it.isEmailVerified }
                                ?.uid
                        }.getOrNull()
                        if (!uid.isNullOrBlank()) {
                            val repo = MedicationRepository(appCtx)
                            val placeholderMed = Medicine(
                                id = medicineId,
                                name = medicineName,
                                power = power,
                                dosage = dosage,
                                form = formLabel.ifBlank { "Tablet" },
                                morningHour = if (slot == TimeSlot.MORNING) hour else 8,
                                morningMinute = if (slot == TimeSlot.MORNING) minute else 0,
                                afternoonHour = if (slot == TimeSlot.AFTERNOON) hour else 13,
                                afternoonMinute = if (slot == TimeSlot.AFTERNOON) minute else 30,
                                eveningHour = if (slot == TimeSlot.EVENING) hour else 18,
                                eveningMinute = if (slot == TimeSlot.EVENING) minute else 0,
                                nightHour = if (slot == TimeSlot.NIGHT) hour else 21,
                                nightMinute = if (slot == TimeSlot.NIGHT) minute else 0
                            )
                            repo.markDoseStatus(
                                userId = uid,
                                medicine = placeholderMed,
                                slot = slot,
                                dateKey = dateKey,
                                status = DoseStatus.TAKEN,
                                memberName = memberName
                            )
                        }
                    } catch (_: Exception) {
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }

    companion object {
        const val ACTION_MARK_TAKEN = "com.example.ACTION_MARK_TAKEN"
        const val ACTION_SNOOZE = "com.example.ACTION_SNOOZE"
        const val ACTION_DISMISS = "com.example.ACTION_DISMISS"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    }
}
