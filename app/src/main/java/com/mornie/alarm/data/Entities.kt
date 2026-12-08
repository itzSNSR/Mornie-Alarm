package com.mornie.alarm.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

/**
 * An alarm definition. Three alarm kinds share one table:
 *  - [AlarmKind.NORMAL]  rings until dismissed/snoozed.
 *  - [AlarmKind.TASK]    requires the configured missions.
 *  - [AlarmKind.HABIT]   lightweight reminders live in [HabitEntity]; the value is
 *                        kept so a habit can never be mistaken for a ringing alarm.
 */
enum class AlarmKind { NORMAL, TASK, HABIT }

enum class AlarmRepeatType { ONCE, WEEKLY, DATE }

@Entity(
    tableName = "alarms",
    indices = [Index("enabled"), Index("nextTriggerAt")],
)
data class AlarmEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val hour: Int,
    val minute: Int,
    val label: String = "",
    val enabled: Boolean = true,
    val kind: String = AlarmKind.NORMAL.name,
    /** Bit 0 = Monday … bit 6 = Sunday. Used when [repeatType] is WEEKLY. */
    val repeatMask: Int = 0,
    val repeatType: String = AlarmRepeatType.ONCE.name,
    /** Epoch day for [AlarmRepeatType.DATE]. */
    val specificDateEpochDay: Long? = null,
    /** Sound reference URI or built-in token. */
    val soundUri: String = BuiltInSounds.DEFAULT_ALARM,
    val fallbackSoundUri: String = BuiltInSounds.DEFAULT_ALARM,
    val volume: Float = 0.8f,
    val gradualVolume: Boolean = true,
    val vibrate: Boolean = true,
    val snoozeEnabled: Boolean = true,
    val snoozeMinutes: Int = 5,
    val maxSnoozes: Int = 3,
    /** Missions as JSON (see MissionConfig). */
    val missionsJson: String = "[]",
    val missionSequenceOrdered: Boolean = true,
    /** Wallpaper reference: built-in id, content uri or file path. */
    val wallpaperRef: String? = null,
    val wallpaperFit: String = "FILL",
    val wallpaperDim: Float = 0.0f,
    val wallpaperBlur: Boolean = false,
    val mascotMood: String = "HAPPY",
    val motivationalText: String = "",
    /** Minutes before ringing to post the upcoming notification; 0 disables it. */
    val upcomingMinutes: Int = 10,
    val lastTriggerAt: Long? = null,
    val nextTriggerAt: Long? = null,
    /** Epoch day of an occurrence the user chose to skip. */
    val skipNextEpochDay: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
) {
    val kindEnum: AlarmKind get() = runCatching { AlarmKind.valueOf(kind) }.getOrDefault(AlarmKind.NORMAL)
    val repeatEnum: AlarmRepeatType get() = runCatching { AlarmRepeatType.valueOf(repeatType) }.getOrDefault(AlarmRepeatType.ONCE)
}

enum class OccurrenceState { RINGING, DISMISSED, SNOOZED, MISSED, UPCOMING_DISMISSED, EMERGENCY_DISMISSED }

@Entity(
    tableName = "alarm_occurrences",
    indices = [Index(value = ["alarmId", "scheduledAt"], unique = true), Index("scheduledAt")],
)
data class AlarmOccurrenceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val alarmId: Long,
    /** The minute the alarm was scheduled for. */
    val scheduledAt: Long,
    val state: String = OccurrenceState.RINGING.name,
    val snoozeCount: Int = 0,
    val dismissedAt: Long? = null,
    val missionsCompleted: Int = 0,
    val missionsTotal: Int = 0,
    val usedFallbackSound: Boolean = false,
    val note: String? = null,
)

@Entity(tableName = "habits", indices = [Index("enabled")])
data class HabitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val icon: String = "water",
    val color: String = "mint",
    /** Comma separated HH:mm values; several per day are supported. */
    val times: String = "09:00",
    /** Bit 0 = Monday … bit 6 = Sunday. */
    val daysMask: Int = 0b1111111,
    val enabled: Boolean = true,
    val paused: Boolean = false,
    /** NotificationOnly / Silent / Vibrate / Short / Custom */
    val soundMode: String = "SHORT",
    val soundUri: String? = null,
    /** Seconds; 0 means "play once, no duration limit". */
    val soundSeconds: Int = 3,
    val vibrate: Boolean = true,
    val trackCompletions: Boolean = false,
    val dailyTarget: Int = 1,
    val showStreak: Boolean = false,
    val upcomingMinutes: Int = 0,
    val startEpochDay: Long? = null,
    val endEpochDay: Long? = null,
    val skipNextAt: Long? = null,
    val lastFiredAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "habit_completions",
    indices = [Index(value = ["habitId", "completedAt"]), Index("epochDay")],
)
data class HabitCompletionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val habitId: Long,
    val epochDay: Long,
    val completedAt: Long = System.currentTimeMillis(),
    val count: Int = 1,
    val skipped: Boolean = false,
)

@Entity(tableName = "world_clock_cities", indices = [Index(value = ["zoneId"], unique = true)])
data class WorldClockCityEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val zoneId: String,
    val cityName: String,
    val country: String = "",
    val orderIndex: Int = 0,
    val favorite: Boolean = false,
    val addedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "timers")
data class TimerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String = "",
    val durationMs: Long,
    /** Wall-clock end time; null while paused. */
    val endsAt: Long? = null,
    /** Remaining ms when paused. */
    val remainingMs: Long = durationMs,
    val running: Boolean = false,
    val finished: Boolean = false,
    val soundUri: String? = null,
    val vibrate: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
)

@Serializable
@Entity(tableName = "timer_presets")
data class TimerPresetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String,
    val durationMs: Long,
    val orderIndex: Int = 0,
)

@Entity(tableName = "focus_profiles")
data class FocusProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val durationMinutes: Int = 30,
    /** Newline separated package names. */
    val blockedPackages: String = "",
    val breakMinutes: Int = 5,
    val allowBreaks: Boolean = true,
    val message: String = "Make space for what matters.",
    val blockApps: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "focus_sessions", indices = [Index("startedAt")])
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val profileId: Long? = null,
    val profileName: String = "",
    val startedAt: Long = System.currentTimeMillis(),
    val endedAt: Long? = null,
    val plannedMinutes: Int = 0,
    val completed: Boolean = false,
    val breaksTaken: Int = 0,
)

@Entity(tableName = "pomodoro_sessions", indices = [Index("startedAt")])
data class PomodoroSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startedAt: Long = System.currentTimeMillis(),
    val focusMinutes: Int = 25,
    val completedCycles: Int = 0,
    val totalFocusMinutes: Int = 0,
)

@Serializable
@Entity(tableName = "bedtime_schedule")
data class BedtimeScheduleEntity(
    @PrimaryKey val id: Int = 1,
    val enabled: Boolean = false,
    val bedtimeHour: Int = 22,
    val bedtimeMinute: Int = 30,
    val wakeHour: Int = 6,
    val wakeMinute: Int = 30,
    val daysMask: Int = 0b1111111,
    val reminderMinutes: Int = 30,
    val windDownMessage: String = "Time to slow down. Tomorrow starts gently.",
    val sunriseAnimation: Boolean = true,
    val sleepSound: String? = null,
    val sleepSoundMinutes: Int = 0,
)

@Entity(tableName = "motivation_messages")
data class MotivationMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
    val title: String = "",
    val orderIndex: Int = 0,
    val builtIn: Boolean = false,
    val enabled: Boolean = true,
)

@Serializable
@Entity(tableName = "registered_codes", indices = [Index(value = ["codeValue"], unique = true)])
data class RegisteredCodeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String,
    val codeValue: String,
    val format: String = "QR_CODE",
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "registered_photos")
data class RegisteredPhotoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String,
    /** App-private file path (never a public URI). */
    val filePath: String,
    /** Small downscaled signature used for comparison. */
    val signature: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

@Serializable
@Entity(tableName = "media_assets", indices = [Index(value = ["ref"], unique = true)])
data class MediaAssetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ref: String,
    val displayName: String,
    val kind: String = "AUDIO",
    val source: String = "LOCAL",
    val localPath: String? = null,
    val originUrl: String? = null,
    val sizeBytes: Long = 0,
    val favorite: Boolean = false,
    val license: String? = null,
    val attribution: String? = null,
    val downloadedAt: Long = System.currentTimeMillis(),
)

@Serializable
@Entity(tableName = "widget_configs")
data class WidgetConfigEntity(
    @PrimaryKey val appWidgetId: Int,
    val type: String,
    /** Newline separated configuration values (cities, habit id, theme…). */
    val payload: String = "",
    val appearance: String = "FOLLOW",
    val showMascot: Boolean = true,
    val hideNames: Boolean = false,
    val timeFormat: String = "SYSTEM",
)
