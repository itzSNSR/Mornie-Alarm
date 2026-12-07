package com.mornie.alarm.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface AlarmDao {
    @Query("SELECT * FROM alarms ORDER BY hour, minute, id")
    fun observeAll(): Flow<List<AlarmEntity>>

    @Query("SELECT * FROM alarms WHERE enabled = 1 ORDER BY hour, minute, id")
    fun observeEnabled(): Flow<List<AlarmEntity>>

    @Query("SELECT * FROM alarms WHERE id = :id")
    fun observeById(id: Long): Flow<AlarmEntity?>

    @Query("SELECT * FROM alarms WHERE id = :id")
    suspend fun byId(id: Long): AlarmEntity?

    @Query("SELECT * FROM alarms WHERE enabled = 1 AND kind != 'HABIT'")
    suspend fun enabledAlarms(): List<AlarmEntity>

    @Query("SELECT * FROM alarms")
    suspend fun all(): List<AlarmEntity>

    @Query("SELECT * FROM alarms WHERE enabled = 1 AND kind != 'HABIT' AND nextTriggerAt IS NOT NULL ORDER BY nextTriggerAt LIMIT 1")
    fun observeNextAlarm(): Flow<AlarmEntity?>

    @Query("SELECT * FROM alarms WHERE enabled = 1 AND kind != 'HABIT' AND nextTriggerAt IS NOT NULL ORDER BY nextTriggerAt LIMIT 1")
    suspend fun nextAlarm(): AlarmEntity?

    @Upsert
    suspend fun upsert(alarm: AlarmEntity): Long

    @Query("UPDATE alarms SET enabled = :enabled, updatedAt = :now WHERE id = :id")
    suspend fun setEnabled(id: Long, enabled: Boolean, now: Long = System.currentTimeMillis())

    @Query("UPDATE alarms SET nextTriggerAt = :next, updatedAt = :now WHERE id = :id")
    suspend fun setNextTrigger(id: Long, next: Long?, now: Long = System.currentTimeMillis())

    @Query("UPDATE alarms SET skipNextEpochDay = :epochDay WHERE id = :id")
    suspend fun setSkipNext(id: Long, epochDay: Long?)

    @Query("UPDATE alarms SET lastTriggerAt = :at WHERE id = :id")
    suspend fun setLastTrigger(id: Long, at: Long)

    @Query("DELETE FROM alarms WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT COUNT(*) FROM alarms")
    suspend fun count(): Int
}

@Dao
interface OccurrenceDao {
    @Query("SELECT * FROM alarm_occurrences WHERE alarmId = :alarmId ORDER BY scheduledAt DESC LIMIT :limit")
    fun observeForAlarm(alarmId: Long, limit: Int = 20): Flow<List<AlarmOccurrenceEntity>>

    @Query("SELECT * FROM alarm_occurrences ORDER BY scheduledAt DESC LIMIT :limit")
    fun observeRecent(limit: Int = 50): Flow<List<AlarmOccurrenceEntity>>

    @Query("SELECT * FROM alarm_occurrences WHERE alarmId = :alarmId AND scheduledAt = :scheduledAt LIMIT 1")
    suspend fun find(alarmId: Long, scheduledAt: Long): AlarmOccurrenceEntity?

    @Query("SELECT * FROM alarm_occurrences WHERE alarmId = :alarmId AND state = :state AND scheduledAt = :scheduledAt LIMIT 1")
    suspend fun findInState(alarmId: Long, scheduledAt: Long, state: String): AlarmOccurrenceEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(occurrence: AlarmOccurrenceEntity): Long

    @Update
    suspend fun update(occurrence: AlarmOccurrenceEntity)

    @Query("UPDATE alarm_occurrences SET state = :state, dismissedAt = :at WHERE id = :id")
    suspend fun setState(id: Long, state: String, at: Long? = System.currentTimeMillis())

    @Query("UPDATE alarm_occurrences SET snoozeCount = :count WHERE id = :id")
    suspend fun setSnoozeCount(id: Long, count: Int)

    @Query("SELECT * FROM alarm_occurrences WHERE state = 'RINGING' ORDER BY scheduledAt DESC")
    suspend fun ringing(): List<AlarmOccurrenceEntity>

    @Query("DELETE FROM alarm_occurrences WHERE alarmId = :alarmId")
    suspend fun deleteForAlarm(alarmId: Long)
}

@Dao
interface HabitDao {
    @Query("SELECT * FROM habits ORDER BY title")
    fun observeAll(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits WHERE id = :id")
    fun observeById(id: Long): Flow<HabitEntity?>

    @Query("SELECT * FROM habits WHERE id = :id")
    suspend fun byId(id: Long): HabitEntity?

    @Query("SELECT * FROM habits WHERE enabled = 1 AND paused = 0")
    suspend fun active(): List<HabitEntity>

    @Upsert
    suspend fun upsert(habit: HabitEntity): Long

    @Query("DELETE FROM habits WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("UPDATE habits SET lastFiredAt = :at WHERE id = :id")
    suspend fun setLastFired(id: Long, at: Long)

    @Query("UPDATE habits SET skipNextAt = :at WHERE id = :id")
    suspend fun setSkipNext(id: Long, at: Long?)

    @Query("UPDATE habits SET paused = :paused WHERE id = :id")
    suspend fun setPaused(id: Long, paused: Boolean)
}

@Dao
interface HabitCompletionDao {
    @Query("SELECT * FROM habit_completions WHERE epochDay = :epochDay ORDER BY completedAt DESC")
    fun observeForDay(epochDay: Long): Flow<List<HabitCompletionEntity>>

    @Query("SELECT * FROM habit_completions WHERE habitId = :habitId ORDER BY epochDay DESC LIMIT :limit")
    fun observeForHabit(habitId: Long, limit: Int = 60): Flow<List<HabitCompletionEntity>>

    @Query("SELECT * FROM habit_completions WHERE epochDay >= :fromEpochDay")
    suspend fun since(fromEpochDay: Long): List<HabitCompletionEntity>

    @Query("SELECT * FROM habit_completions WHERE habitId = :habitId AND epochDay = :epochDay LIMIT 1")
    suspend fun find(habitId: Long, epochDay: Long): HabitCompletionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(completion: HabitCompletionEntity): Long

    @Query("UPDATE habit_completions SET count = :count, skipped = :skipped WHERE id = :id")
    suspend fun updateCount(id: Long, count: Int, skipped: Boolean)

    @Query("DELETE FROM habit_completions WHERE habitId = :habitId AND epochDay = :epochDay")
    suspend fun clearDay(habitId: Long, epochDay: Long)

    @Query("SELECT * FROM habit_completions")
    suspend fun all(): List<HabitCompletionEntity>
}

@Dao
interface WorldClockDao {
    @Query("SELECT * FROM world_clock_cities ORDER BY orderIndex, id")
    fun observeAll(): Flow<List<WorldClockCityEntity>>

    @Query("SELECT * FROM world_clock_cities ORDER BY orderIndex, id")
    suspend fun all(): List<WorldClockCityEntity>

    @Query("SELECT * FROM world_clock_cities WHERE zoneId = :zoneId LIMIT 1")
    suspend fun byZone(zoneId: String): WorldClockCityEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(city: WorldClockCityEntity): Long

    @Update
    suspend fun update(city: WorldClockCityEntity)

    @Query("DELETE FROM world_clock_cities WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("UPDATE world_clock_cities SET orderIndex = :index WHERE id = :id")
    suspend fun setOrder(id: Long, index: Int)

    @Transaction
    suspend fun reorder(ordered: List<WorldClockCityEntity>) {
        ordered.forEachIndexed { index, city -> setOrder(city.id, index) }
    }
}

@Dao
interface TimerDao {
    @Query("SELECT * FROM timers ORDER BY createdAt")
    fun observeAll(): Flow<List<TimerEntity>>

    @Query("SELECT * FROM timers ORDER BY createdAt")
    suspend fun all(): List<TimerEntity>

    @Query("SELECT * FROM timers WHERE id = :id")
    suspend fun byId(id: Long): TimerEntity?

    @Upsert
    suspend fun upsert(timer: TimerEntity): Long

    @Query("DELETE FROM timers WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM timers WHERE finished = 1")
    suspend fun clearFinished()

    @Query("SELECT * FROM timer_presets ORDER BY orderIndex")
    fun observePresets(): Flow<List<TimerPresetEntity>>

    @Upsert
    suspend fun upsertPreset(preset: TimerPresetEntity): Long

    @Query("DELETE FROM timer_presets WHERE id = :id")
    suspend fun deletePreset(id: Long)
}

@Dao
interface FocusDao {
    @Query("SELECT * FROM focus_profiles ORDER BY createdAt")
    fun observeProfiles(): Flow<List<FocusProfileEntity>>

    @Query("SELECT * FROM focus_profiles WHERE id = :id")
    suspend fun profile(id: Long): FocusProfileEntity?

    @Upsert
    suspend fun upsertProfile(profile: FocusProfileEntity): Long

    @Query("DELETE FROM focus_profiles WHERE id = :id")
    suspend fun deleteProfile(id: Long)

    @Query("SELECT * FROM focus_sessions ORDER BY startedAt DESC LIMIT :limit")
    fun observeSessions(limit: Int = 30): Flow<List<FocusSessionEntity>>

    @Query("SELECT * FROM focus_sessions WHERE endedAt IS NULL ORDER BY startedAt DESC LIMIT 1")
    suspend fun activeSession(): FocusSessionEntity?

    @Insert
    suspend fun startSession(session: FocusSessionEntity): Long

    @Query("UPDATE focus_sessions SET endedAt = :at, completed = :completed, breaksTaken = :breaks WHERE id = :id")
    suspend fun endSession(id: Long, at: Long, completed: Boolean, breaks: Int)

    @Query("SELECT * FROM pomodoro_sessions ORDER BY startedAt DESC LIMIT :limit")
    fun observePomodoro(limit: Int = 20): Flow<List<PomodoroSessionEntity>>

    @Insert
    suspend fun insertPomodoro(session: PomodoroSessionEntity): Long
}

@Dao
interface BedtimeDao {
    @Query("SELECT * FROM bedtime_schedule WHERE id = 1")
    fun observe(): Flow<BedtimeScheduleEntity?>

    @Query("SELECT * FROM bedtime_schedule WHERE id = 1")
    suspend fun get(): BedtimeScheduleEntity?

    @Upsert
    suspend fun upsert(schedule: BedtimeScheduleEntity)
}

@Dao
interface MotivationDao {
    @Query("SELECT * FROM motivation_messages WHERE enabled = 1 ORDER BY orderIndex, id")
    fun observeEnabled(): Flow<List<MotivationMessageEntity>>

    @Query("SELECT * FROM motivation_messages ORDER BY orderIndex, id")
    fun observeAll(): Flow<List<MotivationMessageEntity>>

    @Query("SELECT COUNT(*) FROM motivation_messages")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(messages: List<MotivationMessageEntity>)

    @Upsert
    suspend fun upsert(message: MotivationMessageEntity): Long

    @Query("DELETE FROM motivation_messages WHERE id = :id AND builtIn = 0")
    suspend fun delete(id: Long)

    @Query("UPDATE motivation_messages SET orderIndex = :index WHERE id = :id")
    suspend fun setOrder(id: Long, index: Int)
}

@Dao
interface CodeDao {
    @Query("SELECT * FROM registered_codes ORDER BY createdAt")
    fun observeAll(): Flow<List<RegisteredCodeEntity>>

    @Query("SELECT * FROM registered_codes ORDER BY createdAt")
    suspend fun all(): List<RegisteredCodeEntity>

    @Upsert
    suspend fun upsert(code: RegisteredCodeEntity): Long

    @Query("DELETE FROM registered_codes WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM registered_photos ORDER BY createdAt")
    fun observePhotos(): Flow<List<RegisteredPhotoEntity>>

    @Query("SELECT * FROM registered_photos ORDER BY createdAt")
    suspend fun photos(): List<RegisteredPhotoEntity>

    @Upsert
    suspend fun upsertPhoto(photo: RegisteredPhotoEntity): Long

    @Query("DELETE FROM registered_photos WHERE id = :id")
    suspend fun deletePhoto(id: Long)
}

@Dao
interface MediaDao {
    @Query("SELECT * FROM media_assets ORDER BY downloadedAt DESC")
    fun observeAll(): Flow<List<MediaAssetEntity>>

    @Query("SELECT * FROM media_assets WHERE ref = :ref LIMIT 1")
    suspend fun byRef(ref: String): MediaAssetEntity?

    @Query("SELECT * FROM media_assets ORDER BY downloadedAt DESC")
    suspend fun all(): List<MediaAssetEntity>

    @Upsert
    suspend fun upsert(asset: MediaAssetEntity): Long

    @Query("DELETE FROM media_assets WHERE ref = :ref")
    suspend fun delete(ref: String)

    @Query("UPDATE media_assets SET favorite = :favorite WHERE ref = :ref")
    suspend fun setFavorite(ref: String, favorite: Boolean)
}

@Dao
interface WidgetDao {
    @Query("SELECT * FROM widget_configs WHERE appWidgetId = :id")
    suspend fun byId(id: Int): WidgetConfigEntity?

    @Query("SELECT * FROM widget_configs")
    suspend fun all(): List<WidgetConfigEntity>

    @Upsert
    suspend fun upsert(config: WidgetConfigEntity)

    @Query("DELETE FROM widget_configs WHERE appWidgetId = :id")
    suspend fun delete(id: Int)
}
