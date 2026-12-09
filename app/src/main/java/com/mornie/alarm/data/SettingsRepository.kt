package com.mornie.alarm.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "mornie_prefs")

/** All user preferences. Every value is local; nothing here is synced anywhere. */
data class UserSettings(
    val themeMode: String = "SYSTEM",
    val autoThemeSunshineHour: Int = 6,
    val autoThemeSunsetHour: Int = 17,
    val autoThemeMidnightHour: Int = 20,
    val timeFormat: String = "SYSTEM",
    val reduceMotion: Boolean = false,
    val showMascot: Boolean = true,
    val weekStartsMonday: Boolean = true,
    val defaultSnoozeMinutes: Int = 5,
    val defaultMaxSnoozes: Int = 3,
    val defaultAlarmSound: String = BuiltInSounds.DEFAULT_ALARM,
    val defaultReminderSound: String = BuiltInSounds.GENTLE_PING,
    val defaultUpcomingMinutes: Int = 10,
    val defaultMissionDifficulty: String = "MEDIUM",
    val onboardingComplete: Boolean = false,
    val autoUpdateCheck: Boolean = true,
    val updateChannel: String = "STABLE",
    val wifiOnlyDownloads: Boolean = true,
    val lastUpdateCheckAt: Long = 0L,
    val lastSeenVersionCode: Int = 0,
    val defaultWallpaper: String = "builtin:sunshine",
    val mascotChoice: String = "sunshine",
    val primaryColor: String = "sunshine",
    val gradientIntensity: Float = 0.6f,
    val shadowIntensity: Float = 0.25f,
    val motionSpeed: Float = 0.6f,
    val fontSize: Float = 1f,
    val clockStyle: String = "ROUNDED",
    val snoozeNotificationEnabled: Boolean = true,
    val habitAdvanceNotifications: Boolean = false,
    val stopwatchRunning: Boolean = false,
    val stopwatchElapsedMs: Long = 0L,
    val stopwatchStartedAt: Long = 0L,
    val stopwatchLapsJson: String = "[]",
    val pomodoroFocusMinutes: Int = 25,
    val pomodoroShortBreak: Int = 5,
    val pomodoroLongBreak: Int = 15,
    val pomodoroCycles: Int = 4,
    val pomodoroAutoStart: Boolean = true,
    val focusAccessibilityAcknowledged: Boolean = false,
    val lastBackupAt: Long = 0L,
    val installRequestPending: Boolean = false,
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val themeMode = stringPreferencesKey("theme_mode")
        val autoSunshine = intPreferencesKey("auto_sunshine_hour")
        val autoSunset = intPreferencesKey("auto_sunset_hour")
        val autoMidnight = intPreferencesKey("auto_midnight_hour")
        val timeFormat = stringPreferencesKey("time_format")
        val reduceMotion = booleanPreferencesKey("reduce_motion")
        val showMascot = booleanPreferencesKey("show_mascot")
        val weekStartsMonday = booleanPreferencesKey("week_starts_monday")
        val defaultSnooze = intPreferencesKey("default_snooze")
        val defaultMaxSnoozes = intPreferencesKey("default_max_snoozes")
        val defaultAlarmSound = stringPreferencesKey("default_alarm_sound")
        val defaultReminderSound = stringPreferencesKey("default_reminder_sound")
        val defaultUpcoming = intPreferencesKey("default_upcoming")
        val defaultMissionDifficulty = stringPreferencesKey("default_mission_difficulty")
        val onboardingComplete = booleanPreferencesKey("onboarding_complete")
        val autoUpdateCheck = booleanPreferencesKey("auto_update_check")
        val updateChannel = stringPreferencesKey("update_channel")
        val wifiOnly = booleanPreferencesKey("wifi_only_downloads")
        val lastUpdateCheck = longPreferencesKey("last_update_check")
        val lastSeenVersion = intPreferencesKey("last_seen_version")
        val defaultWallpaper = stringPreferencesKey("default_wallpaper")
        val mascotChoice = stringPreferencesKey("mascot_choice")
        val primaryColor = stringPreferencesKey("primary_color")
        val gradientIntensity = floatPreferencesKey("gradient_intensity")
        val shadowIntensity = floatPreferencesKey("shadow_intensity")
        val motionSpeed = floatPreferencesKey("motion_speed")
        val fontSize = floatPreferencesKey("font_size")
        val clockStyle = stringPreferencesKey("clock_style")
        val snoozeNotification = booleanPreferencesKey("snooze_notification")
        val habitAdvance = booleanPreferencesKey("habit_advance")
        val stopwatchRunning = booleanPreferencesKey("stopwatch_running")
        val stopwatchElapsed = longPreferencesKey("stopwatch_elapsed")
        val stopwatchStarted = longPreferencesKey("stopwatch_started")
        val stopwatchLaps = stringPreferencesKey("stopwatch_laps")
        val pomodoroFocus = intPreferencesKey("pomodoro_focus")
        val pomodoroShort = intPreferencesKey("pomodoro_short")
        val pomodoroLong = intPreferencesKey("pomodoro_long")
        val pomodoroCycles = intPreferencesKey("pomodoro_cycles")
        val pomodoroAutoStart = booleanPreferencesKey("pomodoro_auto_start")
        val focusA11yAck = booleanPreferencesKey("focus_a11y_ack")
        val lastBackup = longPreferencesKey("last_backup")
        val installPending = booleanPreferencesKey("install_pending")
    }

    val settings: Flow<UserSettings> = context.dataStore.data.map { p ->
        UserSettings(
            themeMode = p[Keys.themeMode] ?: "SYSTEM",
            autoThemeSunshineHour = p[Keys.autoSunshine] ?: 6,
            autoThemeSunsetHour = p[Keys.autoSunset] ?: 17,
            autoThemeMidnightHour = p[Keys.autoMidnight] ?: 20,
            timeFormat = p[Keys.timeFormat] ?: "SYSTEM",
            reduceMotion = p[Keys.reduceMotion] ?: false,
            showMascot = p[Keys.showMascot] ?: true,
            weekStartsMonday = p[Keys.weekStartsMonday] ?: true,
            defaultSnoozeMinutes = p[Keys.defaultSnooze] ?: 5,
            defaultMaxSnoozes = p[Keys.defaultMaxSnoozes] ?: 3,
            defaultAlarmSound = p[Keys.defaultAlarmSound] ?: BuiltInSounds.DEFAULT_ALARM,
            defaultReminderSound = p[Keys.defaultReminderSound] ?: BuiltInSounds.GENTLE_PING,
            defaultUpcomingMinutes = p[Keys.defaultUpcoming] ?: 10,
            defaultMissionDifficulty = p[Keys.defaultMissionDifficulty] ?: "MEDIUM",
            onboardingComplete = p[Keys.onboardingComplete] ?: false,
            autoUpdateCheck = p[Keys.autoUpdateCheck] ?: true,
            updateChannel = p[Keys.updateChannel] ?: "STABLE",
            wifiOnlyDownloads = p[Keys.wifiOnly] ?: true,
            lastUpdateCheckAt = p[Keys.lastUpdateCheck] ?: 0L,
            lastSeenVersionCode = p[Keys.lastSeenVersion] ?: 0,
            defaultWallpaper = p[Keys.defaultWallpaper] ?: "builtin:sunshine",
            mascotChoice = p[Keys.mascotChoice] ?: "sunshine",
            primaryColor = p[Keys.primaryColor] ?: "sunshine",
            gradientIntensity = p[Keys.gradientIntensity] ?: 0.6f,
            shadowIntensity = p[Keys.shadowIntensity] ?: 0.25f,
            motionSpeed = p[Keys.motionSpeed] ?: 0.6f,
            fontSize = p[Keys.fontSize] ?: 1f,
            clockStyle = p[Keys.clockStyle] ?: "ROUNDED",
            snoozeNotificationEnabled = p[Keys.snoozeNotification] ?: true,
            habitAdvanceNotifications = p[Keys.habitAdvance] ?: false,
            stopwatchRunning = p[Keys.stopwatchRunning] ?: false,
            stopwatchElapsedMs = p[Keys.stopwatchElapsed] ?: 0L,
            stopwatchStartedAt = p[Keys.stopwatchStarted] ?: 0L,
            stopwatchLapsJson = p[Keys.stopwatchLaps] ?: "[]",
            pomodoroFocusMinutes = p[Keys.pomodoroFocus] ?: 25,
            pomodoroShortBreak = p[Keys.pomodoroShort] ?: 5,
            pomodoroLongBreak = p[Keys.pomodoroLong] ?: 15,
            pomodoroCycles = p[Keys.pomodoroCycles] ?: 4,
            pomodoroAutoStart = p[Keys.pomodoroAutoStart] ?: true,
            focusAccessibilityAcknowledged = p[Keys.focusA11yAck] ?: false,
            lastBackupAt = p[Keys.lastBackup] ?: 0L,
            installRequestPending = p[Keys.installPending] ?: false,
        )
    }

    suspend fun current(): UserSettings = settings.first()

    suspend fun setThemeMode(value: String) = edit { it[Keys.themeMode] = value }
    suspend fun setAutoThemeHours(sunshine: Int, sunset: Int, midnight: Int) = edit {
        it[Keys.autoSunshine] = sunshine
        it[Keys.autoSunset] = sunset
        it[Keys.autoMidnight] = midnight
    }
    suspend fun setTimeFormat(value: String) = edit { it[Keys.timeFormat] = value }
    suspend fun setReduceMotion(value: Boolean) = edit { it[Keys.reduceMotion] = value }
    suspend fun setShowMascot(value: Boolean) = edit { it[Keys.showMascot] = value }
    suspend fun setWeekStartsMonday(value: Boolean) = edit { it[Keys.weekStartsMonday] = value }
    suspend fun setDefaultSnooze(minutes: Int) = edit { it[Keys.defaultSnooze] = minutes }
    suspend fun setDefaultMaxSnoozes(count: Int) = edit { it[Keys.defaultMaxSnoozes] = count }
    suspend fun setDefaultAlarmSound(ref: String) = edit { it[Keys.defaultAlarmSound] = ref }
    suspend fun setDefaultReminderSound(ref: String) = edit { it[Keys.defaultReminderSound] = ref }
    suspend fun setDefaultUpcoming(minutes: Int) = edit { it[Keys.defaultUpcoming] = minutes }
    suspend fun setDefaultMissionDifficulty(value: String) = edit { it[Keys.defaultMissionDifficulty] = value }
    suspend fun setOnboardingComplete(value: Boolean) = edit { it[Keys.onboardingComplete] = value }
    suspend fun setAutoUpdateCheck(value: Boolean) = edit { it[Keys.autoUpdateCheck] = value }
    suspend fun setUpdateChannel(value: String) = edit { it[Keys.updateChannel] = value }
    suspend fun setWifiOnly(value: Boolean) = edit { it[Keys.wifiOnly] = value }
    suspend fun setLastUpdateCheck(at: Long) = edit { it[Keys.lastUpdateCheck] = at }
    suspend fun setLastSeenVersion(code: Int) = edit { it[Keys.lastSeenVersion] = code }
    suspend fun setDefaultWallpaper(ref: String) = edit { it[Keys.defaultWallpaper] = ref }
    suspend fun setMascotChoice(value: String) = edit { it[Keys.mascotChoice] = value }
    suspend fun setPrimaryColor(value: String) = edit { it[Keys.primaryColor] = value }
    suspend fun setGradientIntensity(value: Float) = edit { it[Keys.gradientIntensity] = value }
    suspend fun setShadowIntensity(value: Float) = edit { it[Keys.shadowIntensity] = value }
    suspend fun setMotionSpeed(value: Float) = edit { it[Keys.motionSpeed] = value }
    suspend fun setFontSize(value: Float) = edit { it[Keys.fontSize] = value }
    suspend fun setClockStyle(value: String) = edit { it[Keys.clockStyle] = value }
    suspend fun setSnoozeNotification(value: Boolean) = edit { it[Keys.snoozeNotification] = value }
    suspend fun setHabitAdvanceNotifications(value: Boolean) = edit { it[Keys.habitAdvance] = value }
    suspend fun setStopwatch(running: Boolean, elapsedMs: Long, startedAt: Long, lapsJson: String) = edit {
        it[Keys.stopwatchRunning] = running
        it[Keys.stopwatchElapsed] = elapsedMs
        it[Keys.stopwatchStarted] = startedAt
        it[Keys.stopwatchLaps] = lapsJson
    }
    suspend fun setPomodoroSettings(focus: Int, shortBreak: Int, longBreak: Int, cycles: Int, autoStart: Boolean) = edit {
        it[Keys.pomodoroFocus] = focus
        it[Keys.pomodoroShort] = shortBreak
        it[Keys.pomodoroLong] = longBreak
        it[Keys.pomodoroCycles] = cycles
        it[Keys.pomodoroAutoStart] = autoStart
    }
    suspend fun setFocusAccessibilityAcknowledged(value: Boolean) = edit { it[Keys.focusA11yAck] = value }
    suspend fun setLastBackup(at: Long) = edit { it[Keys.lastBackup] = at }
    suspend fun setInstallPending(value: Boolean) = edit { it[Keys.installPending] = value }

    private suspend fun edit(block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        context.dataStore.edit { block(it) }
    }
}

/** Stable identifiers for the sounds bundled inside the APK. */
object BuiltInSounds {
    /** New alarms use Golden Sunrise. */
    const val DEFAULT_ALARM = "builtin:golden_sunrise"
    /** The last-resort sound that is always present in the APK. */
    const val FALLBACK_ALARM = "builtin:alarm_chime"
    const val GENTLE_PING = "builtin:gentle_ping"
    const val SOFT_SUNRISE = "builtin:soft_sunrise"
    const val MORNING_FOREST = "builtin:morning_forest"
    const val SOFT_HORIZON = "builtin:soft_horizon"
    const val DREAM_ESCAPE = "builtin:dream_escape"
    const val FRESH_START = "builtin:fresh_start"
    const val MORNING_ENERGY = "builtin:morning_energy"
    const val MIDNIGHT_ECHO = "builtin:midnight_echo"
    const val GENTLE_REMINDER = "builtin:gentle_reminder"
    const val SYSTEM_ALARM = "system:alarm"
    const val SYSTEM_RINGTONE = "system:ringtone"

    val all = listOf(
        SoundOption(DEFAULT_ALARM, "Golden Sunrise", "Warm marimba, bright and gentle", "Gentle morning", 24_000),
        SoundOption(MORNING_FOREST, "Morning Forest", "Soft pads with distant birds", "Nature", 24_000),
        SoundOption(SOFT_HORIZON, "Soft Horizon", "A slow, warm chord swell", "Peaceful", 24_000),
        SoundOption(DREAM_ESCAPE, "Dream Escape", "A quiet music-box melody", "Soft piano", 24_000),
        SoundOption(FRESH_START, "Fresh Start", "Light plucked chords", "Acoustic", 24_000),
        SoundOption(MORNING_ENERGY, "Morning Energy", "A bright, rhythmic wake-up", "Energetic", 24_000),
        SoundOption(MIDNIGHT_ECHO, "Midnight Echo", "A deep, calm bell pattern", "Electronic", 24_000),
        SoundOption(SOFT_SUNRISE, "Soft Sunrise", "The original calm pad", "Peaceful", 32_000),
        SoundOption(FALLBACK_ALARM, "Mornie Chime", "The always-available emergency chime", "Classic digital", 26_000),
        SoundOption(GENTLE_PING, "Gentle Ping", "Two soft notes for reminders", "Reminder", 2_000),
        SoundOption(GENTLE_REMINDER, "Gentle Reminder", "A short, quiet reminder phrase", "Reminder", 1_800),
        SoundOption(SYSTEM_ALARM, "Device alarm sound", "Your phone's alarm tone", "System", 0),
        SoundOption(SYSTEM_RINGTONE, "Device ringtone", "Your phone's ringtone", "System", 0),
    )

    val reminderSounds = listOf(GENTLE_PING, GENTLE_REMINDER, SOFT_HORIZON)
}

data class SoundOption(
    val ref: String,
    val title: String,
    val description: String,
    val category: String = "Mornie",
    val durationMs: Int = 0,
)
