package com.mornie.alarm.alarm

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.ServiceCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import com.mornie.alarm.MornieApp
import com.mornie.alarm.R
import com.mornie.alarm.audio.AlarmAudioFocus
import com.mornie.alarm.audio.AlarmAudioPlayer
import com.mornie.alarm.audio.ShortSoundPlayer
import com.mornie.alarm.audio.SoundResolver
import com.mornie.alarm.core.NotificationIds
import com.mornie.alarm.core.Notifications
import com.mornie.alarm.core.TimeUtils
import com.mornie.alarm.data.AlarmKind
import com.mornie.alarm.data.AlarmOccurrenceEntity
import com.mornie.alarm.data.BuiltInSounds
import com.mornie.alarm.data.HabitCompletionEntity
import com.mornie.alarm.data.MissionConfig
import com.mornie.alarm.data.OccurrenceState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * Owns the ringing state while an alarm sounds.
 *
 * Audio is the critical path: decorative UI can fail without affecting it, and the
 * audio player always falls back to a sound bundled in the APK. The service is
 * short-lived — it stops as soon as the user snoozes, dismisses or finishes missions.
 */
class RingService : LifecycleService() {

    private val container get() = (application as MornieApp).container
    private var wakeLock: PowerManager.WakeLock? = null
    private var audioPlayer: AlarmAudioPlayer? = null
    private var shortPlayer: ShortSoundPlayer? = null
    private var focus: AlarmAudioFocus? = null
    private var vibrator: Vibrator? = null
    private var timeoutJob: Job? = null
    private var habitStopJob: Job? = null
    private var currentAlarmId: Long = -1L
    private var currentScheduledAt: Long = 0L
    private var currentSnoozesUsed: Int = 0
    private var currentKind: AlarmKind = AlarmKind.NORMAL
    private var currentLabel: String = ""
    private var currentHabitId: Long = -1L
    private var foregroundStarted = false
    private var finished = false
    private var alarmOverlay: AlarmOverlay? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        if (intent == null) return START_NOT_STICKY
        when (intent.action) {
            ACTION_START_ALARM, ACTION_RESTORE_RING -> handleAlarm(intent)
            ACTION_START_HABIT -> handleHabit(intent)
            ACTION_SNOOZE -> lifecycleScope.launch { snooze() }
            ACTION_DISMISS, ACTION_MISSION_COMPLETE -> lifecycleScope.launch {
                dismiss(emergency = false)
            }
            ACTION_EMERGENCY -> lifecycleScope.launch { dismiss(emergency = true) }
            ACTION_CANCEL_SNOOZE -> lifecycleScope.launch { cancelSnoozeFor(intent.getLongExtra(EXTRA_ALARM_ID, -1L)) }
            ACTION_STOP_HABIT_SOUND -> stopHabitSound(intent.getLongExtra(EXTRA_HABIT_ID, -1L))
            ACTION_STOP -> stopSelf()
        }
        return if (intent.action == ACTION_START_ALARM || intent.action == ACTION_RESTORE_RING) {
            START_REDELIVER_INTENT
        } else {
            START_NOT_STICKY
        }
    }

    private fun handleAlarm(intent: Intent) {
        val alarmId = intent.getLongExtra(EXTRA_ALARM_ID, -1L)
        val scheduledAt = intent.getLongExtra(EXTRA_SCHEDULED_AT, System.currentTimeMillis())
        val snoozeCount = intent.getIntExtra(EXTRA_SNOOZE_COUNT, 0)
        val isTest = intent.getBooleanExtra(EXTRA_IS_TEST, false)
        if (alarmId <= 0 && !isTest) {
            stopSelf()
            return
        }
        currentAlarmId = alarmId
        currentScheduledAt = scheduledAt
        currentSnoozesUsed = snoozeCount
        startPlaceholderForeground()
        acquireWakeLock()

        lifecycleScope.launch {
            if (isTest) {
                startRinging(
                    label = "Test alarm",
                    kind = AlarmKind.NORMAL,
                    missions = emptyList(),
                    snoozeMinutes = 5,
                    maxSnoozes = 1,
                    soundRef = BuiltInSounds.DEFAULT_ALARM,
                    fallbackRef = BuiltInSounds.DEFAULT_ALARM,
                    volume = 0.7f,
                    gradual = false,
                    vibrate = true,
                    wallpaperRef = null,
                    wallpaperFit = "FILL",
                    wallpaperDim = 0f,
                    wallpaperBlur = false,
                    mascotMood = "HAPPY",
                    motivational = "This is only a test — lovely.",
                    recovered = false,
                )
                scheduleTimeout(60_000L)
                return@launch
            }
            val alarm = container.db.alarmDao().byId(alarmId)
            if (alarm == null) {
                stopSelf()
                return@launch
            }
            currentKind = alarm.kindEnum
            currentLabel = alarm.label
            if (alarm.kindEnum == AlarmKind.HABIT) {
                // Defensive: habit alarms must never ring like wake-up alarms.
                stopSelf()
                return@launch
            }
            val recovered = ActiveRingStore.isRecovered(this@RingService) || intent.action == ACTION_RESTORE_RING
            ActiveRingStore.save(this@RingService, alarmId, scheduledAt)
            if (recovered) ActiveRingStore.markRecovered(this@RingService)

            val occurrence = container.db.occurrenceDao().find(alarmId, scheduledAt)
            if (occurrence != null && occurrence.state == OccurrenceState.SNOOZED.name) {
                container.db.occurrenceDao().setState(occurrence.id, OccurrenceState.RINGING.name)
            } else if (occurrence == null) {
                container.db.occurrenceDao().insert(
                    AlarmOccurrenceEntity(
                        alarmId = alarmId,
                        scheduledAt = scheduledAt,
                        state = OccurrenceState.RINGING.name,
                        snoozeCount = snoozeCount,
                        missionsTotal = MissionConfig.jsonToList(alarm.missionsJson).size,
                    ),
                )
            }

            val missions = MissionConfig.jsonToList(alarm.missionsJson)
            startRinging(
                label = alarm.label,
                kind = alarm.kindEnum,
                missions = missions,
                snoozeMinutes = alarm.snoozeMinutes,
                maxSnoozes = alarm.maxSnoozes,
                soundRef = alarm.soundUri,
                fallbackRef = alarm.fallbackSoundUri,
                volume = alarm.volume,
                gradual = alarm.gradualVolume,
                vibrate = alarm.vibrate,
                wallpaperRef = alarm.wallpaperRef,
                wallpaperFit = alarm.wallpaperFit,
                wallpaperDim = alarm.wallpaperDim,
                wallpaperBlur = alarm.wallpaperBlur,
                mascotMood = alarm.mascotMood,
                motivational = alarm.motivationalText,
                recovered = recovered,
            )
            scheduleTimeout(20 * 60_000L)
        }
    }

    private fun startRinging(
        label: String,
        kind: AlarmKind,
        missions: List<MissionConfig>,
        snoozeMinutes: Int,
        maxSnoozes: Int,
        soundRef: String,
        fallbackRef: String,
        volume: Float,
        gradual: Boolean,
        vibrate: Boolean,
        wallpaperRef: String?,
        wallpaperFit: String,
        wallpaperDim: Float,
        wallpaperBlur: Boolean,
        mascotMood: String,
        motivational: String,
        recovered: Boolean,
    ) {
        currentKind = kind
        currentLabel = label
        RingSession.update(
            RingUiState(
                alarmId = currentAlarmId.coerceAtLeast(0),
                scheduledAt = currentScheduledAt,
                label = label,
                kind = kind,
                missions = missions,
                snoozeMinutes = snoozeMinutes,
                maxSnoozes = maxSnoozes,
                snoozesUsed = currentSnoozesUsed,
                wallpaperRef = wallpaperRef,
                wallpaperFit = wallpaperFit,
                wallpaperDim = wallpaperDim,
                wallpaperBlur = wallpaperBlur,
                mascotMood = mascotMood,
                motivationalText = motivational.ifBlank {
                    if (kind == AlarmKind.TASK) "A little challenge. A brighter day." else "Rise and shine, your way."
                },
                usedFallbackSound = false,
                recovered = recovered,
            ),
        )
        val player = AlarmAudioPlayer(this).also { audioPlayer = it }
        player.onFallbackUsed = {
            RingSession.update(RingSession.state.value?.copy(usedFallbackSound = true))
        }
        player.play(
            candidates = SoundResolver.playbackChain(soundRef, fallbackRef),
            volume = volume,
            gradualVolume = gradual,
            loop = true,
            scope = lifecycleScope,
        )
        if (vibrate) startVibration()

        val audioFocus = AlarmAudioFocus(this).also { focus = it }
        audioFocus.request()

        postRingingNotification(missions, maxSnoozes - currentSnoozesUsed, player.wasFallbackUsed())

        // If Android cannot present the full-screen alarm, a small control strip
        // is the supported fallback. It only appears when the user has granted
        // overlay access and is removed the moment the alarm ends.
        if (!com.mornie.alarm.core.AlarmPermissions.canUseFullScreen(this)) {
            alarmOverlay = AlarmOverlay(this).also { overlay ->
                overlay.show(currentLabel) {
                    runCatching {
                        startActivity(RingActivity.intent(this, currentAlarmId))
                    }
                }
            }
        }
    }

    private fun postRingingNotification(missions: List<MissionConfig>, snoozesLeft: Int, fallback: Boolean) {
        val is24 = android.text.format.DateFormat.is24HourFormat(this)
        val notification = Notifications.ringingNotification(
            context = this,
            alarmId = currentAlarmId.coerceAtLeast(1),
            label = currentLabel,
            timeText = TimeUtils.formatClockWithPeriod(currentScheduledAt, is24),
            kind = currentKind,
            snoozesLeft = snoozesLeft.coerceAtLeast(0),
            missions = missions,
            usedFallback = fallback,
        )
        if (foregroundStarted) {
            ServiceCompat.startForeground(
                this,
                notificationId(),
                notification,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK else 0,
            )
        }
    }

    private fun startPlaceholderForeground() {
        val notification = Notification.Builder(this, com.mornie.alarm.core.Channels.ALARMS)
            .setSmallIcon(R.drawable.ic_stat_alarm)
            .setContentTitle("Alarm ringing")
            .setContentText("Mornie is waking you up…")
            .setOngoing(true)
            .build()
        if (!foregroundStarted) {
            ServiceCompat.startForeground(
                this,
                notificationId(),
                notification,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK else 0,
            )
            foregroundStarted = true
        }
    }

    private fun notificationId(): Int =
        NotificationIds.RINGING_BASE + (currentAlarmId.coerceAtLeast(0) % 500).toInt()

    private fun scheduleTimeout(ms: Long) {
        timeoutJob?.cancel()
        timeoutJob = lifecycleScope.launch {
            delay(ms)
            if (!finished) {
                markOccurrence(OccurrenceState.MISSED)
                stopEverything()
                stopSelf()
            }
        }
    }

    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        val power = getSystemService(PowerManager::class.java) ?: return
        wakeLock = power.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "mornie:ringing").apply {
            setReferenceCounted(false)
            runCatching { acquire(15 * 60_000L) }
        }
    }

    private fun startVibration() {
        val v: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Vibrator::class.java)
        }
        vibrator = v
        runCatching {
            val pattern = longArrayOf(0, 700, 700, 700, 1300)
            v?.vibrate(VibrationEffect.createWaveform(pattern, 0))
        }
    }

    private suspend fun snooze() {
        if (finished) return
        val state = RingSession.state.value
        if (state == null) {
            stopEverything()
            stopSelf()
            return
        }
        val used = currentSnoozesUsed + 1
        if (!state.missions.isEmpty() && state.kind == AlarmKind.TASK && state.maxSnoozes <= 0) {
            return
        }
        if (used > state.maxSnoozes) {
            return
        }
        currentSnoozesUsed = used
        val triggerAt = System.currentTimeMillis() + state.snoozeMinutes * 60_000L
        container.scheduler.scheduleSnooze(currentAlarmId, triggerAt, used)
        markOccurrence(OccurrenceState.SNOOZED, snoozeCount = used)
        RingSession.update(null)
        stopEverything()
        if (currentAlarmId > 0) {
            Notifications.show(
                this,
                NotificationIds.SNOOZE_BASE + (currentAlarmId % 500).toInt(),
                Notifications.snoozeNotification(
                    this,
                    currentAlarmId,
                    currentLabel,
                    triggerAt,
                    (state.maxSnoozes - used).coerceAtLeast(0),
                ),
            )
        }
        ActiveRingStore.clear(this)
        stopSelf()
    }

    private suspend fun dismiss(emergency: Boolean) {
        if (finished) return
        finished = true
        markOccurrence(
            if (emergency) OccurrenceState.EMERGENCY_DISMISSED else OccurrenceState.DISMISSED,
            emergency = emergency,
        )
        val alarmId = currentAlarmId
        RingSession.update(RingSession.state.value?.copy(emergencyUsed = emergency))
        Notifications.cancel(this, NotificationIds.RINGING_BASE + (alarmId.coerceAtLeast(0) % 500).toInt())
        Notifications.cancel(this, NotificationIds.UPCOMING_BASE + (alarmId.coerceAtLeast(0) % 500).toInt())
        Notifications.cancel(this, NotificationIds.SNOOZE_BASE + (alarmId.coerceAtLeast(0) % 500).toInt())
        container.scheduler.cancelSnooze(alarmId)
        ActiveRingStore.clear(this)
        stopEverything()
        stopSelf()
    }

    private suspend fun cancelSnoozeFor(alarmId: Long) {
        if (alarmId <= 0) return
        container.scheduler.cancelSnooze(alarmId)
        Notifications.cancel(this, NotificationIds.SNOOZE_BASE + (alarmId % 500).toInt())
        val alarm = container.db.alarmDao().byId(alarmId)
        if (alarm != null) {
            container.db.alarmDao().setEnabled(alarmId, false)
            container.db.alarmDao().setNextTrigger(alarmId, null)
        }
        stopSelf()
    }

    private suspend fun markOccurrence(state: OccurrenceState, snoozeCount: Int = currentSnoozesUsed, emergency: Boolean = false) {
        if (currentAlarmId <= 0) return
        runCatching {
            val existing = container.db.occurrenceDao().find(currentAlarmId, currentScheduledAt)
            if (existing != null) {
                container.db.occurrenceDao().update(
                    existing.copy(
                        state = state.name,
                        dismissedAt = System.currentTimeMillis(),
                        snoozeCount = snoozeCount,
                        usedFallbackSound = audioPlayer?.wasFallbackUsed() == true,
                    ),
                )
            } else {
                container.db.occurrenceDao().insert(
                    AlarmOccurrenceEntity(
                        alarmId = currentAlarmId,
                        scheduledAt = currentScheduledAt,
                        state = state.name,
                        dismissedAt = System.currentTimeMillis(),
                        snoozeCount = snoozeCount,
                    ),
                )
            }
            if (emergency) {
                container.db.occurrenceDao().find(currentAlarmId, currentScheduledAt)?.let {
                    container.db.occurrenceDao().update(it.copy(note = "Emergency dismissal used"))
                }
            }
        }
    }

    private fun handleHabit(intent: Intent) {
        val habitId = intent.getLongExtra(EXTRA_HABIT_ID, -1L)
        if (habitId <= 0) {
            stopSelf()
            return
        }
        currentHabitId = habitId
        lifecycleScope.launch {
            val habit = container.db.habitDao().byId(habitId)
            if (habit == null || !habit.enabled || habit.paused) {
                stopSelf()
                return@launch
            }
            val scheduledAt = intent.getLongExtra(EXTRA_SCHEDULED_AT, System.currentTimeMillis())
            val notification = Notifications.habitNotification(this@RingService, habit, scheduledAt)
            ServiceCompat.startForeground(
                this@RingService,
                NotificationIds.HABIT_BASE + (habitId % 500).toInt(),
                notification,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK else 0,
            )
            foregroundStarted = true

            val seconds = habit.soundSeconds.coerceIn(0, 60)
            val wantsSound = habit.soundMode !in setOf("SILENT", "NOTIFICATION_ONLY") && habit.soundUri != null
            if (habit.vibrate) vibrateShort(seconds.coerceAtLeast(1) * 1000L)
            if (wantsSound && habit.soundUri != null) {
                val player = ShortSoundPlayer()
                shortPlayer = player
                player.play(this@RingService, habit.soundUri, 0.8f, seconds)
            }
            val keepMs = if (wantsSound) (seconds.coerceAtLeast(1) + 1) * 1000L else 1200L
            habitStopJob = lifecycleScope.launch {
                delay(keepMs)
                // Detach so the notification remains interactive after the service ends.
                runCatching {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                        stopForeground(STOP_FOREGROUND_DETACH)
                    } else {
                        @Suppress("DEPRECATION")
                        stopForeground(false)
                    }
                }
                foregroundStarted = false
                stopSelf()
            }
        }
    }

    private fun vibrateShort(durationMs: Long) {
        runCatching {
            val v: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Vibrator::class.java)
            }
            v?.vibrate(VibrationEffect.createOneShot(durationMs.coerceIn(200, 10_000), VibrationEffect.DEFAULT_AMPLITUDE))
        }
    }

    private fun stopHabitSound(habitId: Long) {
        if (habitId != currentHabitId && habitId > 0) return
        shortPlayer?.stop()
        habitStopJob?.cancel()
        runCatching { vibrator?.cancel() }
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_DETACH)
            } else {
                @Suppress("DEPRECATION")
                stopForeground(false)
            }
        }
        stopSelf()
    }

    private fun stopEverything() {
        finished = true
        alarmOverlay?.hide()
        alarmOverlay = null
        timeoutJob?.cancel()
        habitStopJob?.cancel()
        audioPlayer?.stop()
        audioPlayer = null
        shortPlayer?.stop()
        shortPlayer = null
        focus?.abandon()
        focus = null
        runCatching { vibrator?.cancel() }
        vibrator = null
        runCatching {
            if (foregroundStarted) {
                ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
                foregroundStarted = false
            }
            // Some OEMs leave a detached foreground notification behind; cancel it
            // again after the service has given up ownership.
            if (currentAlarmId > 0) Notifications.cancel(this, notificationId())
        }
        wakeLock?.let { lock ->
            runCatching { if (lock.isHeld) lock.release() }
        }
        wakeLock = null
        RingSession.update(null)
    }

    override fun onDestroy() {
        stopEverything()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START_ALARM = "com.mornie.alarm.action.START_ALARM"
        const val ACTION_START_HABIT = "com.mornie.alarm.action.START_HABIT"
        const val ACTION_RESTORE_RING = "com.mornie.alarm.action.RESTORE_RING"
        const val ACTION_SNOOZE = "com.mornie.alarm.action.SNOOZE"
        const val ACTION_DISMISS = "com.mornie.alarm.action.DISMISS"
        const val ACTION_MISSION_COMPLETE = "com.mornie.alarm.action.MISSION_COMPLETE"
        const val ACTION_EMERGENCY = "com.mornie.alarm.action.EMERGENCY_DISMISS"
        const val ACTION_CANCEL_SNOOZE = "com.mornie.alarm.action.CANCEL_SNOOZE"
        const val ACTION_STOP_HABIT_SOUND = "com.mornie.alarm.action.STOP_HABIT_SOUND"
        const val ACTION_STOP = "com.mornie.alarm.action.STOP_RINGING"

        const val EXTRA_ALARM_ID = "alarm_id"
        const val EXTRA_SCHEDULED_AT = "scheduled_at"
        const val EXTRA_SNOOZE_COUNT = "snooze_count"
        const val EXTRA_SNOOZE_MINUTES = "snooze_minutes"
        const val EXTRA_IS_SNOOZE = "is_snooze"
        const val EXTRA_IS_TEST = "is_test"
        const val EXTRA_HABIT_ID = "habit_id"

        fun dismissIntent(context: Context, alarmId: Long, action: String = ACTION_DISMISS): Intent =
            Intent(context, RingService::class.java).apply {
                this.action = action
                putExtra(EXTRA_ALARM_ID, alarmId)
            }
    }
}
