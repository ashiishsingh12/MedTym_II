package com.example.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.MedicationRepository
import com.example.data.auth.REQUIRE_EMAIL_VERIFICATION
import com.example.model.DoseStatus
import com.example.model.MealRelation
import com.example.model.Medicine
import com.example.model.TimeSlot
import com.example.model.formatTime12h
import com.example.model.todayDateKey
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.UUID

class AlarmPlaybackService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val autoSilenceHandler = Handler(Looper.getMainLooper())
    private val autoSilenceRunnable = Runnable {
        stopPlaybackAndFinish(clearState = true)
    }

    private var mediaPlayer: MediaPlayer? = null
    private var fallbackRingtone: Ringtone? = null
    private var vibrator: Vibrator? = null
    private var audioManager: AudioManager? = null
    private var audioFocusRequest: AudioFocusRequest? = null
    private var currentAlarm: ActiveMedicineAlarm? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP_MARK_TAKEN -> {
                val alarm = extractAlarmFromIntent(intent) ?: currentAlarm
                stopPlaybackAndFinish(clearState = true)
                if (alarm != null && !alarm.isTestPreview) {
                    persistTakenStatus(alarm)
                }
                return START_NOT_STICKY
            }

            ACTION_STOP_SNOOZE -> {
                val alarm = extractAlarmFromIntent(intent) ?: currentAlarm
                val snoozeMins = intent.getIntExtra(EXTRA_SNOOZE_MINUTES, DEFAULT_SNOOZE_MINUTES)
                stopPlaybackAndFinish(clearState = true)
                if (alarm != null) {
                    MedicationReminderScheduler.scheduleSnoozeAlarm(
                        context = applicationContext,
                        medicineId = alarm.medicineId,
                        memberName = alarm.memberName,
                        medicineName = alarm.medicineName,
                        power = alarm.power,
                        dosage = alarm.dosage,
                        formLabel = alarm.formLabel,
                        mealRelation = alarm.mealRelation,
                        slot = alarm.slot,
                        hour = alarm.hour,
                        minute = alarm.minute,
                        delayMinutes = snoozeMins
                    )
                }
                return START_NOT_STICKY
            }

            ACTION_STOP_DISMISS -> {
                stopPlaybackAndFinish(clearState = true)
                return START_NOT_STICKY
            }

            else -> {
                val alarm = extractAlarmFromIntent(intent) ?: run {
                    stopSelf()
                    return START_NOT_STICKY
                }
                if (!AlarmStateBus.shouldTriggerScheduled(alarm)) {
                    if (currentAlarm == null) stopSelf()
                    return START_NOT_STICKY
                }

                currentAlarm = alarm
                AlarmStateBus.markHandledForToday(
                    dateKey = alarm.dateKey,
                    medicineId = alarm.medicineId,
                    slot = alarm.slot,
                    hour = alarm.hour,
                    minute = alarm.minute
                )
                AlarmStateBus.setActiveAlarm(alarm)

                ensureAlarmChannel(this)
                val notification = buildAlarmNotification(alarm)
                val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                } else {
                    0
                }
                ServiceCompat.startForeground(this, alarm.notificationId, notification, fgsType)

                startAlarmAudioAndVibration()
                autoSilenceHandler.removeCallbacks(autoSilenceRunnable)
                autoSilenceHandler.postDelayed(autoSilenceRunnable, AUTO_SILENCE_MS)
                return START_STICKY
            }
        }
    }

    override fun onDestroy() {
        autoSilenceHandler.removeCallbacks(autoSilenceRunnable)
        stopAudioAndVibrationOnly()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun stopPlaybackAndFinish(clearState: Boolean) {
        autoSilenceHandler.removeCallbacks(autoSilenceRunnable)
        stopAudioAndVibrationOnly()
        currentAlarm?.let { alarm ->
            NotificationManagerCompat.from(this).cancel(alarm.notificationId)
            if (clearState) {
                AlarmStateBus.clearActiveAlarmIfMatches(alarm.instanceId)
            }
        }
        if (clearState && currentAlarm == null) {
            AlarmStateBus.setActiveAlarm(null)
        }
        currentAlarm = null
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun startAlarmAudioAndVibration() {
        stopAudioAndVibrationOnly()
        requestAlarmAudioFocus()

        val alarmUri = AlarmRingtoneManager.getSelectedPlaybackUri(applicationContext)
        val systemDefaultUri = AlarmRingtoneManager.getSystemDefaultUri(applicationContext)

        fun playUri(uri: android.net.Uri): Boolean {
            return try {
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val player = MediaPlayer().apply {
                    setAudioAttributes(attrs)
                    setDataSource(applicationContext, uri)
                    isLooping = true
                    prepare()
                    start()
                }
                mediaPlayer = player
                true
            } catch (e: Exception) {
                Log.w(TAG, "MediaPlayer alarm playback failed for $uri, trying Ringtone fallback", e)
                try {
                    val ringtone = RingtoneManager.getRingtone(applicationContext, uri)
                    if (ringtone != null) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                            ringtone.isLooping = true
                        }
                        ringtone.audioAttributes = AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                        ringtone.play()
                        fallbackRingtone = ringtone
                        true
                    } else {
                        false
                    }
                } catch (inner: Exception) {
                    Log.w(TAG, "Ringtone fallback failed for $uri", inner)
                    false
                }
            }
        }

        val played = alarmUri != null && playUri(alarmUri)
        if (!played && systemDefaultUri != null && systemDefaultUri != alarmUri) {
            playUri(systemDefaultUri)
        }

        try {
            val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val mgr = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                mgr?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            vibrator = vib
            val pattern = longArrayOf(0L, 650L, 450L, 650L, 900L)
            if (vib != null && vib.hasVibrator()) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val effect = VibrationEffect.createWaveform(pattern, 0)
                    val attrs = VibrationAttributes.Builder()
                        .setUsage(VibrationAttributes.USAGE_ALARM)
                        .build()
                    vib.vibrate(effect, attrs)
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val effect = VibrationEffect.createWaveform(pattern, 0)
                    @Suppress("DEPRECATION")
                    vib.vibrate(
                        effect,
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                } else {
                    @Suppress("DEPRECATION")
                    vib.vibrate(pattern, 0)
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Vibrator start failed", e)
        }
    }

    private fun stopAudioAndVibrationOnly() {
        try {
            mediaPlayer?.let { player ->
                if (player.isPlaying) {
                    player.stop()
                }
                player.release()
            }
        } catch (_: Exception) {
        }
        mediaPlayer = null

        try {
            fallbackRingtone?.stop()
        } catch (_: Exception) {
        }
        fallbackRingtone = null

        try {
            vibrator?.cancel()
        } catch (_: Exception) {
        }
        vibrator = null

        abandonAlarmAudioFocus()
    }

    private fun requestAlarmAudioFocus() {
        val mgr = (getSystemService(Context.AUDIO_SERVICE) as? AudioManager) ?: return
        audioManager = mgr
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                .setAudioAttributes(attrs)
                .setAcceptsDelayedFocusGain(false)
                .build()
            audioFocusRequest = req
            mgr.requestAudioFocus(req)
        } else {
            @Suppress("DEPRECATION")
            mgr.requestAudioFocus(null, AudioManager.STREAM_ALARM, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
        }
    }

    private fun abandonAlarmAudioFocus() {
        val mgr = audioManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            audioFocusRequest?.let { mgr.abandonAudioFocusRequest(it) }
            audioFocusRequest = null
        } else {
            @Suppress("DEPRECATION")
            mgr.abandonAudioFocus(null)
        }
    }

    private fun buildAlarmNotification(alarm: ActiveMedicineAlarm) = run {
        val timeLabel = formatTime12h(alarm.hour, alarm.minute)
        val fullScreenIntent = Intent(this, MedicineAlarmActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_NO_USER_ACTION or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putAlarmExtras(this, alarm)
        }
        val fullScreenPendingIntent = PendingIntent.getActivity(
            this,
            alarm.notificationId,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val takePending = PendingIntent.getService(
            this,
            alarm.notificationId + 1,
            Intent(this, AlarmPlaybackService::class.java).apply {
                action = ACTION_STOP_MARK_TAKEN
                putAlarmExtras(this, alarm)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozePending = PendingIntent.getService(
            this,
            alarm.notificationId + 2,
            Intent(this, AlarmPlaybackService::class.java).apply {
                action = ACTION_STOP_SNOOZE
                putAlarmExtras(this, alarm)
                putExtra(EXTRA_SNOOZE_MINUTES, DEFAULT_SNOOZE_MINUTES)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dismissPending = PendingIntent.getService(
            this,
            alarm.notificationId + 3,
            Intent(this, AlarmPlaybackService::class.java).apply {
                action = ACTION_STOP_DISMISS
                putAlarmExtras(this, alarm)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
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

        NotificationCompat.Builder(this, CHANNEL_ALARM_RINGING)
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
    }

    private fun persistTakenStatus(alarm: ActiveMedicineAlarm) {
        serviceScope.launch {
            try {
                val uid = Firebase.auth.currentUser
                    ?.takeIf { !REQUIRE_EMAIL_VERIFICATION || it.isEmailVerified }
                    ?.uid ?: return@launch
                val repo = MedicationRepository(applicationContext)
                val med = Medicine(
                    id = alarm.medicineId,
                    name = alarm.medicineName,
                    power = alarm.power,
                    dosage = alarm.dosage,
                    form = alarm.formLabel.ifBlank { "Tablet" },
                    morningHour = if (alarm.slot == TimeSlot.MORNING) alarm.hour else 8,
                    morningMinute = if (alarm.slot == TimeSlot.MORNING) alarm.minute else 0,
                    afternoonHour = if (alarm.slot == TimeSlot.AFTERNOON) alarm.hour else 13,
                    afternoonMinute = if (alarm.slot == TimeSlot.AFTERNOON) alarm.minute else 30,
                    eveningHour = if (alarm.slot == TimeSlot.EVENING) alarm.hour else 18,
                    eveningMinute = if (alarm.slot == TimeSlot.EVENING) alarm.minute else 0,
                    nightHour = if (alarm.slot == TimeSlot.NIGHT) alarm.hour else 21,
                    nightMinute = if (alarm.slot == TimeSlot.NIGHT) alarm.minute else 0
                )
                repo.markDoseStatus(
                    userId = uid,
                    medicine = med,
                    slot = alarm.slot,
                    dateKey = alarm.dateKey,
                    status = DoseStatus.TAKEN,
                    memberName = alarm.memberName
                )
            } catch (e: Exception) {
                Log.w(TAG, "Failed to save Mark Taken from alarm", e)
            }
        }
    }

    private fun extractAlarmFromIntent(intent: Intent?): ActiveMedicineAlarm? {
        if (intent == null) return null
        val medicineId = intent.getStringExtra(ReminderReceiver.EXTRA_MEDICINE_ID) ?: return null
        val slot = TimeSlot.fromRaw(intent.getStringExtra(ReminderReceiver.EXTRA_SLOT))
        return ActiveMedicineAlarm(
            instanceId = intent.getStringExtra(EXTRA_INSTANCE_ID) ?: UUID.randomUUID().toString(),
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
            dateKey = intent.getStringExtra(EXTRA_DATE_KEY)?.ifBlank { null } ?: todayDateKey(),
            isSnooze = intent.getBooleanExtra(ReminderReceiver.EXTRA_IS_SNOOZE, false),
            isTestPreview = intent.getBooleanExtra(EXTRA_IS_TEST_PREVIEW, false)
        )
    }

    companion object {
        private const val TAG = "AlarmPlaybackService"
        const val CHANNEL_ALARM_RINGING = "medication_alarms_v2"
        const val ACTION_START_ALARM = "com.example.notifications.ACTION_START_ALARM"
        const val ACTION_STOP_MARK_TAKEN = "com.example.notifications.ACTION_STOP_MARK_TAKEN"
        const val ACTION_STOP_SNOOZE = "com.example.notifications.ACTION_STOP_SNOOZE"
        const val ACTION_STOP_DISMISS = "com.example.notifications.ACTION_STOP_DISMISS"
        const val EXTRA_INSTANCE_ID = "extra_alarm_instance_id"
        const val EXTRA_DATE_KEY = "extra_alarm_date_key"
        const val EXTRA_IS_TEST_PREVIEW = "extra_alarm_test_preview"
        const val EXTRA_SNOOZE_MINUTES = "extra_alarm_snooze_minutes"
        const val DEFAULT_SNOOZE_MINUTES = 10
        private const val AUTO_SILENCE_MS = 5 * 60_000L

        fun ensureAlarmChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                if (manager.getNotificationChannel(CHANNEL_ALARM_RINGING) == null) {
                    val channel = NotificationChannel(
                        CHANNEL_ALARM_RINGING,
                        context.getString(R.string.alarm_channel_name),
                        NotificationManager.IMPORTANCE_HIGH
                    ).apply {
                        description = context.getString(R.string.alarm_channel_description)
                        setSound(null, null)
                        enableVibration(false)
                        setBypassDnd(true)
                        lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
                    }
                    manager.createNotificationChannel(channel)
                }
            }
        }

        fun startAlarm(
            context: Context,
            medicineId: String,
            memberName: String,
            medicineName: String,
            power: String,
            dosage: String,
            formLabel: String,
            mealRelation: MealRelation,
            slot: TimeSlot,
            hour: Int,
            minute: Int,
            isSnooze: Boolean = false,
            isTestPreview: Boolean = false
        ) {
            val appCtx = context.applicationContext
            val alarm = ActiveMedicineAlarm(
                instanceId = UUID.randomUUID().toString(),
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
                dateKey = todayDateKey(),
                isSnooze = isSnooze,
                isTestPreview = isTestPreview
            )
            if (!AlarmStateBus.shouldTriggerScheduled(alarm)) return

            val serviceIntent = Intent(appCtx, AlarmPlaybackService::class.java).apply {
                action = ACTION_START_ALARM
                putAlarmExtras(this, alarm)
            }
            ContextCompat.startForegroundService(appCtx, serviceIntent)
        }

        fun stopMarkTaken(context: Context, alarm: ActiveMedicineAlarm) {
            val intent = Intent(context.applicationContext, AlarmPlaybackService::class.java).apply {
                action = ACTION_STOP_MARK_TAKEN
                putAlarmExtras(this, alarm)
            }
            context.applicationContext.startService(intent)
        }

        fun stopSnooze(context: Context, alarm: ActiveMedicineAlarm, delayMinutes: Int = DEFAULT_SNOOZE_MINUTES) {
            val intent = Intent(context.applicationContext, AlarmPlaybackService::class.java).apply {
                action = ACTION_STOP_SNOOZE
                putAlarmExtras(this, alarm)
                putExtra(EXTRA_SNOOZE_MINUTES, delayMinutes)
            }
            context.applicationContext.startService(intent)
        }

        fun stopDismiss(context: Context, alarm: ActiveMedicineAlarm) {
            val intent = Intent(context.applicationContext, AlarmPlaybackService::class.java).apply {
                action = ACTION_STOP_DISMISS
                putAlarmExtras(this, alarm)
            }
            context.applicationContext.startService(intent)
        }

        fun putAlarmExtras(intent: Intent, alarm: ActiveMedicineAlarm) {
            intent.putExtra(EXTRA_INSTANCE_ID, alarm.instanceId)
            intent.putExtra(ReminderReceiver.EXTRA_MEDICINE_ID, alarm.medicineId)
            intent.putExtra(ReminderReceiver.EXTRA_MEMBER_NAME, alarm.memberName)
            intent.putExtra(ReminderReceiver.EXTRA_MEDICINE_NAME, alarm.medicineName)
            intent.putExtra(ReminderReceiver.EXTRA_POWER, alarm.power)
            intent.putExtra(ReminderReceiver.EXTRA_DOSAGE, alarm.dosage)
            intent.putExtra(ReminderReceiver.EXTRA_FORM_LABEL, alarm.formLabel)
            intent.putExtra(ReminderReceiver.EXTRA_MEAL_RELATION, alarm.mealRelation.name)
            intent.putExtra(ReminderReceiver.EXTRA_SLOT, alarm.slot.name)
            intent.putExtra(ReminderReceiver.EXTRA_HOUR, alarm.hour)
            intent.putExtra(ReminderReceiver.EXTRA_MINUTE, alarm.minute)
            intent.putExtra(EXTRA_DATE_KEY, alarm.dateKey)
            intent.putExtra(ReminderReceiver.EXTRA_IS_SNOOZE, alarm.isSnooze)
            intent.putExtra(EXTRA_IS_TEST_PREVIEW, alarm.isTestPreview)
        }
    }
}
