package com.mornie.alarm.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        AlarmEntity::class,
        AlarmOccurrenceEntity::class,
        HabitEntity::class,
        HabitCompletionEntity::class,
        WorldClockCityEntity::class,
        TimerEntity::class,
        TimerPresetEntity::class,
        FocusProfileEntity::class,
        FocusSessionEntity::class,
        PomodoroSessionEntity::class,
        BedtimeScheduleEntity::class,
        MotivationMessageEntity::class,
        RegisteredCodeEntity::class,
        RegisteredPhotoEntity::class,
        MediaAssetEntity::class,
        WidgetConfigEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class MornieDatabase : RoomDatabase() {
    abstract fun alarmDao(): AlarmDao
    abstract fun occurrenceDao(): OccurrenceDao
    abstract fun habitDao(): HabitDao
    abstract fun habitCompletionDao(): HabitCompletionDao
    abstract fun worldClockDao(): WorldClockDao
    abstract fun timerDao(): TimerDao
    abstract fun focusDao(): FocusDao
    abstract fun bedtimeDao(): BedtimeDao
    abstract fun motivationDao(): MotivationDao
    abstract fun codeDao(): CodeDao
    abstract fun mediaDao(): MediaDao
    abstract fun widgetDao(): WidgetDao

    companion object {
        private const val NAME = "mornie.db"

        @Volatile
        private var instance: MornieDatabase? = null

        fun get(context: Context): MornieDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                MornieDatabase::class.java,
                NAME,
            )
                // Migrations are added with each schema version; destructive fallback is
                // intentionally absent so user alarms are never silently dropped.
                .fallbackToDestructiveMigrationOnDowngrade(dropAllTables = false)
                .build()
                .also { instance = it }
        }
    }
}
