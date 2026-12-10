package com.mornie.alarm.focus

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import com.mornie.alarm.MainActivity
import com.mornie.alarm.MornieApp
import com.mornie.alarm.R
import com.mornie.alarm.audio.ShortSoundPlayer
import com.mornie.alarm.core.Channels
import com.mornie.alarm.core.NotificationIds
import com.mornie.alarm.core.Notifications
import com.mornie.alarm.data.FocusSessionEntity
import com.mornie.alarm.data.PomodoroSessionEntity
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Runs a focus session or a Pomodoro cycle. The countdown is based on wall-clock end
 * times and a foreground notification with the platform chronometer; no per-second text
 * updates are posted. App blocking only happens while a focus phase is running and the
 * optional Accessibility service is enabled.
 */
class FocusService : LifecycleService() {

    private val container get() = (application as MornieApp).container
    private val store by lazy { FocusSessionStore(this) }
    private var loopJob: Job? = null
    private var foregroundStarted = false
    private var soundPlayer: ShortSoundPlayer? = null
    private var sessionRowId: Long = -1L

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        when (intent?.action) {
            ACTION_START -> startSession(intent)
            ACTION_PAUSE -> pause()
            ACTION_RESUME -> resume()
            ACTION_BREAK -> startBreak()
            ACTION_END -> lifecycleScope.launch { endSession(completed = false) }
            ACTION_EMERGENCY -> lifecycleScope.launch { endSession(completed = false) }
            ACTION_RESTORE -> lifecycleScope.launch { restore() }
        }
        return START_STICKY
    }

    private fun startSession(intent: Intent) {
        val state = store.load()
        if (state.active && state.state != SessionState.IDLE) return
        val kind = runCatching { SessionKind.valueOf(intent.getStringExtra(EXTRA_KIND) ?: "FOCUS") }.getOrDefault(SessionKind.FOCUS)
        val focusMinutes = intent.getIntExtra(EXTRA_FOCUS_MINUTES, 30).coerceIn(1, 300)
        val newState = FocusSessionState(
            active = true,
            kind = kind,
            phase = PomodoroPhase.FOCUS,
            startedAt = System.currentTimeMillis(),
            endsAt = System.currentTimeMillis() + focusMinutes * 60_000L,
            state = SessionState.RUNNING,
            cycle = 0,
            totalCycles = intent.getIntExtra(EXTRA_CYCLES, 4).coerceIn(1, 10),
            autoStart = intent.getBooleanExtra(EXTRA_AUTO_START, true),
            profileId = intent.getLongExtra(EXTRA_PROFILE_ID, -1L),
            profileName = intent.getStringExtra(EXTRA_PROFILE_NAME) ?: "",
            blockedPackages = intent.getStringArrayListExtra(EXTRA_BLOCKED) ?: emptyList(),
            allowBreaks = intent.getBooleanExtra(EXTRA_ALLOW_BREAKS, true),
            breakMinutes = intent.getIntExtra(EXTRA_BREAK_MINUTES, 5),
            focusMinutes = focusMinutes,
            shortBreakMinutes = intent.getIntExtra(EXTRA_SHORT_BREAK, 5),
            longBreakMinutes = intent.getIntExtra(EXTRA_LONG_BREAK, 15),
            message = intent.getStringExtra(EXTRA_MESSAGE) ?: "Make space for what matters.",
        )
        store.save(newState)
        startForegroundWithNotification(newState)
        lifecycleScope.launch {
            if (kind == SessionKind.FOCUS) {
                sessionRowId = container.db.focusDao().startSession(
                    FocusSessionEntity(
                        profileId = newState.profileId.takeIf { it > 0 },
                        profileName = newState.profileName,
                        plannedMinutes = focusMinutes,
                    ),
                )
            }
        }
        startLoop()
    }

    private suspend fun restore() {
        val state = store.load()
        if (!state.active || state.state == SessionState.IDLE) {
            stopSelf()
            return
        }
        if (state.endsAt <= System.currentTimeMillis() && state.state != SessionState.PAUSED) {
            // Session ended while the process was dead; finish it cleanly.
            endSession(completed = true)
            return
        }
        startForegroundWithNotification(state)
        startLoop()
    }

    private fun startLoop() {
        if (loopJob?.isActive == true) return
        loopJob = lifecycleScope.launch {
            while (isActive) {
                val state = store.load()
                if (!state.active) break
                if (state.state == SessionState.PAUSED) {
                    delay(1000)
                    continue
                }
                if (System.currentTimeMillis() >= state.endsAt) {
                    onPhaseComplete(state)
                    if (!store.load().active) break
                    continue
                }
                delay(1000)
            }
        }
    }

    private suspend fun onPhaseComplete(state: FocusSessionState) {
        playChime()
        when (state.kind) {
            SessionKind.POMODORO -> advancePomodoro(state)
            SessionKind.FOCUS -> {
                val nextCycle = state.cycle + 1
                if (state.allowBreaks) {
                    val breakState = state.copy(
                        state = SessionState.BREAK,
                        endsAt = System.currentTimeMillis() + state.breakMinutes * 60_000L,
                        cycle = nextCycle,
                    )
                    store.save(breakState)
                    startForegroundWithNotification(breakState)
                    Notifications.show(this, NotificationIds.FOCUS, notificationFor(breakState))
                } else {
                    endSession(completed = true)
                }
            }
        }
    }

    private suspend fun advancePomodoro(state: FocusSessionState) {
        val focusDone = state.phase == PomodoroPhase.FOCUS
        val nextCycle = if (focusDone) state.cycle + 1 else state.cycle
        val nextPhase = when {
            focusDone && nextCycle >= state.totalCycles -> {
                if (!state.autoStart) {
                    endSession(completed = true)
                    return
                }
                PomodoroPhase.LONG_BREAK
            }
            focusDone -> PomodoroPhase.SHORT_BREAK
            else -> PomodoroPhase.FOCUS
        }
        val minutes = when (nextPhase) {
            PomodoroPhase.FOCUS -> state.focusMinutes
            PomodoroPhase.SHORT_BREAK -> state.shortBreakMinutes
            PomodoroPhase.LONG_BREAK -> state.longBreakMinutes
        }
        if (!state.autoStart && nextPhase == PomodoroPhase.FOCUS) {
            endSession(completed = true)
            return
        }
        val newState = state.copy(
            phase = nextPhase,
            state = if (nextPhase == PomodoroPhase.FOCUS) SessionState.RUNNING else SessionState.BREAK,
            endsAt = System.currentTimeMillis() + minutes * 60_000L,
            cycle = nextCycle,
            active = true,
        )
        store.save(newState)
        startForegroundWithNotification(newState)
        if (newState.phase == PomodoroPhase.FOCUS) {
            sessionRowId = container.db.focusDao().startSession(
                FocusSessionEntity(
                    profileName = "Pomodoro",
                    plannedMinutes = newState.focusMinutes,
                ),
            )
        }
    }

    private fun startBreak() {
        val state = store.load()
        if (!state.active || state.kind != SessionKind.FOCUS || !state.allowBreaks) return
        val breakState = state.copy(
            state = SessionState.BREAK,
            endsAt = System.currentTimeMillis() + state.breakMinutes * 60_000L,
        )
        store.save(breakState)
        startForegroundWithNotification(breakState)
        startLoop()
    }

    private fun pause() {
        val state = store.load()
        if (!state.active) return
        val paused = state.copy(
            state = SessionState.PAUSED,
            pausedRemainingMs = (state.endsAt - System.currentTimeMillis()).coerceAtLeast(0),
        )
        store.save(paused)
        startForegroundWithNotification(paused)
    }

    private fun resume() {
        val state = store.load()
        if (!state.active) return
        val resumed = state.copy(
            state = if (state.phase == PomodoroPhase.FOCUS) SessionState.RUNNING else SessionState.BREAK,
            endsAt = System.currentTimeMillis() + state.pausedRemainingMs,
            pausedRemainingMs = 0,
        )
        store.save(resumed)
        startForegroundWithNotification(resumed)
        startLoop()
    }

    private suspend fun endSession(completed: Boolean) {
        val state = store.load()
        store.clear()
        loopJob?.cancel()
        if (state.kind == SessionKind.FOCUS && sessionRowId > 0) {
            runCatching {
                container.db.focusDao().endSession(sessionRowId, System.currentTimeMillis(), completed, 0)
            }
        }
        if (state.kind == SessionKind.POMODORO) {
            runCatching {
                container.db.focusDao().insertPomodoro(
                    PomodoroSessionEntity(
                        completedCycles = state.cycle,
                        totalFocusMinutes = state.cycle * state.focusMinutes,
                    ),
                )
            }
        }
        if (foregroundStarted) {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            foregroundStarted = false
        }
        Notifications.cancel(this, NotificationIds.FOCUS)
        Notifications.cancel(this, NotificationIds.POMODORO)
        FocusBlocker.clear(this)
        stopSelf()
    }

    private fun notificationFor(state: FocusSessionState): android.app.Notification {
        val inBreak = state.state == SessionState.BREAK
        val title = when {
            state.kind == SessionKind.POMODORO && inBreak -> "Pomodoro · break"
            state.kind == SessionKind.POMODORO -> "Pomodoro · focus"
            inBreak -> "Focus · break"
            else -> "Focus session"
        }
        val builder = NotificationCompat.Builder(
            this,
            if (state.kind == SessionKind.POMODORO) Channels.POMODORO else Channels.FOCUS,
        )
            .setSmallIcon(R.drawable.ic_stat_alarm)
            .setContentTitle(title)
            .setContentText(
                if (state.state == SessionState.PAUSED) "Paused" else state.message,
            )
            .setOnlyAlertOnce(true)
            .setOngoing(true)
            .setContentIntent(openIntent())
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
        if (state.state != SessionState.PAUSED) {
            builder.setWhen(state.endsAt)
                .setShowWhen(true)
                .setUsesChronometer(true)
                .setChronometerCountDown(true)
        }
        if (state.state == SessionState.PAUSED) {
            builder.addAction(0, "Resume", action(ACTION_RESUME, 1))
        } else {
            builder.addAction(0, "Pause", action(ACTION_PAUSE, 2))
        }
        if (state.allowBreaks && state.kind == SessionKind.FOCUS && !inBreak) {
            builder.addAction(0, "Break", action(ACTION_BREAK, 3))
        }
        builder.addAction(0, "End", action(ACTION_END, 4))
        return builder.build()
    }

    private fun startForegroundWithNotification(state: FocusSessionState) {
        val id = if (state.kind == SessionKind.POMODORO) NotificationIds.POMODORO else NotificationIds.FOCUS
        ServiceCompat.startForeground(
            this,
            id,
            notificationFor(state),
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0,
        )
        foregroundStarted = true
        FocusBlocker.setBlocked(
            this,
            if (state.kind == SessionKind.FOCUS && state.state == SessionState.RUNNING) state.blockedPackages else emptyList(),
        )
    }

    private fun playChime() {
        if (soundPlayer == null) soundPlayer = ShortSoundPlayer()
        soundPlayer?.play(this, com.mornie.alarm.data.BuiltInSounds.GENTLE_PING, 0.9f, 3)
    }

    private fun a11yIntent(action: String, offset: Int): PendingIntent =
        PendingIntent.getService(
            this,
            850_000 + offset,
            Intent(this, FocusService::class.java).apply { this.action = action },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    private fun openIntent(): PendingIntent =
        PendingIntent.getActivity(
            this,
            851_001,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(MainActivity.EXTRA_DESTINATION, "focus")
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    private fun action(action: String, offset: Int): PendingIntent = a11yIntent(action, offset)

    override fun onDestroy() {
        loopJob?.cancel()
        soundPlayer?.stop()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.mornie.alarm.action.FOCUS_START"
        const val ACTION_PAUSE = "com.mornie.alarm.action.FOCUS_PAUSE"
        const val ACTION_RESUME = "com.mornie.alarm.action.FOCUS_RESUME"
        const val ACTION_BREAK = "com.mornie.alarm.action.FOCUS_BREAK"
        const val ACTION_END = "com.mornie.alarm.action.FOCUS_END"
        const val ACTION_EMERGENCY = "com.mornie.alarm.action.FOCUS_EMERGENCY"
        const val ACTION_RESTORE = "com.mornie.alarm.action.FOCUS_RESTORE"

        const val EXTRA_KIND = "kind"
        const val EXTRA_FOCUS_MINUTES = "focus_minutes"
        const val EXTRA_CYCLES = "cycles"
        const val EXTRA_AUTO_START = "auto_start"
        const val EXTRA_PROFILE_ID = "profile_id"
        const val EXTRA_PROFILE_NAME = "profile_name"
        const val EXTRA_BLOCKED = "blocked"
        const val EXTRA_ALLOW_BREAKS = "allow_breaks"
        const val EXTRA_BREAK_MINUTES = "break_minutes"
        const val EXTRA_SHORT_BREAK = "short_break"
        const val EXTRA_LONG_BREAK = "long_break"
        const val EXTRA_MESSAGE = "message"

        fun intent(context: Context): Intent = Intent(context, FocusService::class.java)
    }
}
