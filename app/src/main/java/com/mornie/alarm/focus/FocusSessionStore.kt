package com.mornie.alarm.focus

import android.content.Context

enum class SessionKind { FOCUS, POMODORO }
enum class PomodoroPhase { FOCUS, SHORT_BREAK, LONG_BREAK }
enum class SessionState { IDLE, RUNNING, PAUSED, BREAK }

/**
 * Persisted focus/Pomodoro session. It is intentionally a single active session:
 * Mornie never runs two blocking sessions at once.
 */
data class FocusSessionState(
    val active: Boolean = false,
    val kind: SessionKind = SessionKind.FOCUS,
    val phase: PomodoroPhase = PomodoroPhase.FOCUS,
    val startedAt: Long = 0L,
    val endsAt: Long = 0L,
    val pausedRemainingMs: Long = 0L,
    val state: SessionState = SessionState.IDLE,
    val cycle: Int = 0,
    val totalCycles: Int = 4,
    val autoStart: Boolean = true,
    val profileId: Long = -1L,
    val profileName: String = "",
    val blockedPackages: List<String> = emptyList(),
    val allowBreaks: Boolean = true,
    val breakMinutes: Int = 5,
    val focusMinutes: Int = 25,
    val shortBreakMinutes: Int = 5,
    val longBreakMinutes: Int = 15,
    val message: String = "Make space for what matters.",
)

class FocusSessionStore(context: Context) {
    private val prefs = context.getSharedPreferences("mornie_focus", Context.MODE_PRIVATE)

    fun load(): FocusSessionState = FocusSessionState(
        active = prefs.getBoolean("active", false),
        kind = runCatching { SessionKind.valueOf(prefs.getString("kind", "FOCUS")!!) }.getOrDefault(SessionKind.FOCUS),
        phase = runCatching { PomodoroPhase.valueOf(prefs.getString("phase", "FOCUS")!!) }.getOrDefault(PomodoroPhase.FOCUS),
        startedAt = prefs.getLong("started_at", 0L),
        endsAt = prefs.getLong("ends_at", 0L),
        pausedRemainingMs = prefs.getLong("paused_remaining", 0L),
        state = runCatching { SessionState.valueOf(prefs.getString("state", "IDLE")!!) }.getOrDefault(SessionState.IDLE),
        cycle = prefs.getInt("cycle", 0),
        totalCycles = prefs.getInt("total_cycles", 4),
        autoStart = prefs.getBoolean("auto_start", true),
        profileId = prefs.getLong("profile_id", -1L),
        profileName = prefs.getString("profile_name", "") ?: "",
        blockedPackages = (prefs.getString("blocked", "") ?: "").split('\n').filter { it.isNotBlank() },
        allowBreaks = prefs.getBoolean("allow_breaks", true),
        breakMinutes = prefs.getInt("break_minutes", 5),
        focusMinutes = prefs.getInt("focus_minutes", 25),
        shortBreakMinutes = prefs.getInt("short_break", 5),
        longBreakMinutes = prefs.getInt("long_break", 15),
        message = prefs.getString("message", "Make space for what matters.") ?: "Make space for what matters.",
    )

    fun save(state: FocusSessionState) {
        prefs.edit()
            .putBoolean("active", state.active)
            .putString("kind", state.kind.name)
            .putString("phase", state.phase.name)
            .putLong("started_at", state.startedAt)
            .putLong("ends_at", state.endsAt)
            .putLong("paused_remaining", state.pausedRemainingMs)
            .putString("state", state.state.name)
            .putInt("cycle", state.cycle)
            .putInt("total_cycles", state.totalCycles)
            .putBoolean("auto_start", state.autoStart)
            .putLong("profile_id", state.profileId)
            .putString("profile_name", state.profileName)
            .putString("blocked", state.blockedPackages.joinToString("\n"))
            .putBoolean("allow_breaks", state.allowBreaks)
            .putInt("break_minutes", state.breakMinutes)
            .putInt("focus_minutes", state.focusMinutes)
            .putInt("short_break", state.shortBreakMinutes)
            .putInt("long_break", state.longBreakMinutes)
            .putString("message", state.message)
            .apply()
    }

    fun clear() {
        prefs.edit().clear().apply()
    }

    fun remainingMs(state: FocusSessionState = load()): Long = when (state.state) {
        SessionState.PAUSED -> state.pausedRemainingMs
        SessionState.RUNNING, SessionState.BREAK -> (state.endsAt - System.currentTimeMillis()).coerceAtLeast(0)
        SessionState.IDLE -> 0
    }
}
