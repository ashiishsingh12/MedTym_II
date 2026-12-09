package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.model.MealRelation
import com.example.model.TimeSlot
import com.example.model.formatTime12h

object MedicationNotificationHelper {
    const val CHANNEL_ID = "medication_reminders"
    const val CHANNEL_ALARM_FALLBACK = "medication_alarms_fallback_v1"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                val audioAttributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.notification_channel_name),
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = context.getString(R.string.notification_channel_description)
                    enableVibration(true)
                    vibrationPattern = longArrayOf(0, 300, 200, 300)
                    setSound(alarmSound, audioAttributes)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun ensureAlarmFallbackChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (manager.getNotificationChannel(CHANNEL_ALARM_FALLBACK) == null) {
                val alarmSound = AlarmRingtoneManager.getSelectedPlaybackUri(context)
                    ?: AlarmRingtoneManager.getSystemDefaultUri(context)
                val audioAttributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val channel = NotificationChannel(
                    CHANNEL_ALARM_FALLBACK,
                    context.getString(R.string.alarm_channel_name),
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = context.getString(R.string.alarm_channel_description)
                    enableVibration(true)
                    vibrationPattern = longArrayOf(0L, 650L, 450L, 650L, 900L)
                    setBypassDnd(true)
                    lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
                    if (alarmSound != null) {
                        setSound(alarmSound, audioAttributes)
                    }
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showAlarmFallbackNotification(context: Context, alarm: ActiveMedicineAlarm): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureAlarmFallbackChannel(context)

        val timeLabel = formatTime12h(alarm.hour, alarm.minute)
        val fullScreenIntent = Intent(context, MedicineAlarmActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_NO_USER_ACTION or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            AlarmPlaybackService.putAlarmExtras(this, alarm)
        }
        val fullScreenPendingIntent = PendingIntent.getActivity(
            context,
            alarm.notificationId,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val takePending = buildActionBroadcastPendingIntent(
            context = context,
            alarm = alarm,
            action = ReminderActionReceiver.ACTION_MARK_TAKEN,
            requestCodeOffset = 101
        )
        val snoozePending = buildActionBroadcastPendingIntent(
            context = context,
            alarm = alarm,
            action = ReminderActionReceiver.ACTION_SNOOZE,
            requestCodeOffset = 202
        )
        val dismissPending = buildActionBroadcastPendingIntent(
            context = context,
            alarm = alarm,
            action = ReminderActionReceiver.ACTION_DISMISS,
            requestCodeOffset = 303
        )

        val whoLabel = if (alarm.memberName.equals("Self", ignoreCase = true)) {
            ""
        } else {
            " (${alarm.memberName})"
        }
        val subtitle = listOfNotNull(
            alarm.power.takeIf { it.isNotBlank() },
            alarm.dosage.takeIf { it.isNotBlank() },
            alarm.mealRelation.shortTag
        ).joinToString(" • ")

        val notification = NotificationCompat.Builder(context, CHANNEL_ALARM_FALLBACK)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("${alarm.medicineName}$whoLabel • $timeLabel Alarm")
            .setContentText(subtitle)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(fullScreenPendingIntent)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .addAction(android.R.drawable.ic_menu_save, "Mark Taken", takePending)
            .addAction(android.R.drawable.ic_popup_reminder, "Snooze 10m", snoozePending)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Dismiss", dismissPending)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(alarm.notificationId, notification)
            true
        } catch (_: SecurityException) {
            false
        } catch (_: Exception) {
            false
        }
    }

    fun buildActionBroadcastPendingIntent(
        context: Context,
        alarm: ActiveMedicineAlarm,
        action: String,
        requestCodeOffset: Int
    ): PendingIntent {
        val intent = Intent(context, ReminderActionReceiver::class.java).apply {
            this.action = action
            AlarmPlaybackService.putAlarmExtras(this, alarm)
            putExtra(ReminderActionReceiver.EXTRA_NOTIFICATION_ID, alarm.notificationId)
        }
        return PendingIntent.getBroadcast(
            context,
            alarm.notificationId + requestCodeOffset,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun showReminderNotification(
        context: Context,
        medicineId: String,
        memberName: String = "Self",
        medicineName: String,
        dosage: String,
        mealRelation: MealRelation,
        slot: TimeSlot,
        hour: Int,
        minute: Int,
        isTestPreview: Boolean = false
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannel(context)

        val notificationId = "${medicineId}_${slot.name}".hashCode()
        val timeLabel = formatTime12h(hour, minute)

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val markTakenIntent = Intent(context, ReminderActionReceiver::class.java).apply {
            action = ReminderActionReceiver.ACTION_MARK_TAKEN
            putExtra(ReminderReceiver.EXTRA_MEDICINE_ID, medicineId)
            putExtra(ReminderReceiver.EXTRA_MEMBER_NAME, memberName)
            putExtra(ReminderReceiver.EXTRA_MEDICINE_NAME, medicineName)
            putExtra(ReminderReceiver.EXTRA_DOSAGE, dosage)
            putExtra(ReminderReceiver.EXTRA_SLOT, slot.name)
            putExtra(ReminderReceiver.EXTRA_HOUR, hour)
            putExtra(ReminderReceiver.EXTRA_MINUTE, minute)
            putExtra(ReminderActionReceiver.EXTRA_NOTIFICATION_ID, notificationId)
        }
        val markTakenPendingIntent = PendingIntent.getBroadcast(
            context,
            notificationId + 101,
            markTakenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(context, ReminderActionReceiver::class.java).apply {
            action = ReminderActionReceiver.ACTION_SNOOZE
            putExtra(ReminderReceiver.EXTRA_MEDICINE_ID, medicineId)
            putExtra(ReminderReceiver.EXTRA_MEMBER_NAME, memberName)
            putExtra(ReminderReceiver.EXTRA_MEDICINE_NAME, medicineName)
            putExtra(ReminderReceiver.EXTRA_DOSAGE, dosage)
            putExtra(ReminderReceiver.EXTRA_MEAL_RELATION, mealRelation.name)
            putExtra(ReminderReceiver.EXTRA_SLOT, slot.name)
            putExtra(ReminderReceiver.EXTRA_HOUR, hour)
            putExtra(ReminderReceiver.EXTRA_MINUTE, minute)
            putExtra(ReminderActionReceiver.EXTRA_NOTIFICATION_ID, notificationId)
        }
        val snoozePendingIntent = PendingIntent.getBroadcast(
            context,
            notificationId + 202,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val prefix = if (isTestPreview) "Test Alert • " else ""
        val whoSuffix = if (memberName.equals("Self", ignoreCase = true)) "" else " (For $memberName)"
        val title = "$prefix${slot.displayName} Medicine$whoSuffix: $medicineName"
        val body = "$dosage • ${mealRelation.displayName} • Scheduled $timeLabel"

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("$body\nTap 'Mark Taken' once taken, or snooze for 10 minutes.")
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .addAction(
                android.R.drawable.ic_menu_save,
                "Mark Taken",
                markTakenPendingIntent
            )
            .addAction(
                android.R.drawable.ic_popup_reminder,
                "Snooze 10m",
                snoozePendingIntent
            )

        return try {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
            true
        } catch (_: SecurityException) {
            false
        } catch (_: Exception) {
            false
        }
    }
}
