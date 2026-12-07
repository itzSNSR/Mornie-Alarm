package com.mornie.alarm.alarm

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import com.mornie.alarm.core.TimeUtils
import com.mornie.alarm.data.AlarmDao
import com.mornie.alarm.data.AlarmEntity
import com.mornie.alarm.data.AlarmRepeatType
import com.mornie.alarm.data.BuiltInSounds
import com.mornie.alarm.data.MissionConfig
import com.mornie.alarm.data.OccurrenceState
import com.mornie.alarm.data.HabitDao
import com.mornie.alarm.data.HabitEntity
import java.time.Instant
import java.time.LocalDate

/**
 * Owns every AlarmManager interaction for alarms and habit reminders.
 *
 * Reliability rules:
 *  - exact, user-visible alarms use [AlarmManager.setAlarmClock] when allowed;
 *  - if exact alarms are unavailable the alarm is still scheduled with
 *    [AlarmManager.setAndAllowWhileIdle] and the UI reports the degraded state;
 *  - scheduling is idempotent: the same PendingIntent is reused, and the persisted
 *    `nextTriggerAt` is always rewritten from a fresh calculation.
 */
class AlarmScheduler(private val context: Context) {

    private val alarmManager: AlarmManager? = context.getSystemService(AlarmManager::class.java)

    fun canScheduleExact(): Boolean {
        val manager = alarmManager ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) manager.canScheduleExactAlarms() else true
    }

    fun canUseFullScreenIntent(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return true
        val manager = context.getSystemService(NotificationManager::class.java) ?: return false
        return manager.canUseFullScreenIntent()
    }

    fun exactAlarmSettingsIntent(): Intent =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, android.net.Uri.parse("package:${context.packageName}"))
        } else {
            Intent(Settings.ACTION_SETTINGS)
        }

    fun fullScreenIntentSettings(): Intent =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, android.net.Uri.parse("package:${context.packageName}"))
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:${context.packageName}"))
        }

    /** Schedules [alarm] and returns the next trigger epoch millis, or null if it will not ring. */
    suspend fun schedule(alarm: AlarmEntity, alarmDao: AlarmDao, fromMillis: Long = System.currentTimeMillis()): Long? {
        cancel(alarm.id)
        if (!alarm.enabled) {
            alarmDao.setNextTrigger(alarm.id, null)
            return null
        }
        val next = TimeUtils.nextAlarmOccurrence(
            hour = alarm.hour,
            minute = alarm.minute,
            repeatType = alarm.repeatType,
            repeatMask = alarm.repeatMask,
            specificDateEpochDay = alarm.specificDateEpochDay,
            skipNextEpochDay = alarm.skipNextEpochDay,
            fromMillis = fromMillis,
        )
        alarmDao.setNextTrigger(alarm.id, next)
        if (next == null) return null

        val trigger = alarmManager ?: return next
        val operation = ringPendingIntent(alarm.id, next, 0)
        val showIntent = showPendingIntent(alarm.id)
        try {
            if (canScheduleExact()) {
                trigger.setAlarmClock(
                    AlarmManager.AlarmClockInfo(next, showIntent),
                    operation,
                )
            } else {
                trigger.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, operation)
            }
        } catch (se: SecurityException) {
            // Exact-alarm permission was revoked between the check and the call.
            runCatching { trigger.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, operation) }
        }

        if (alarm.upcomingMinutes > 0) {
            val upcomingAt = next - alarm.upcomingMinutes * 60_000L
            if (upcomingAt > fromMillis) {
                scheduleUpcoming(alarm.id, next, upcomingAt)
            }
        }
        return next
    }

    fun scheduleUpcoming(alarmId: Long, scheduledAt: Long, atMillis: Long) {
        val manager = alarmManager ?: return
        val intent = Intent(context, UpcomingAlarmReceiver::class.java).apply {
            action = UpcomingAlarmReceiver.ACTION_SHOW
            putExtra(UpcomingAlarmReceiver.EXTRA_ALARM_ID, alarmId)
            putExtra(UpcomingAlarmReceiver.EXTRA_SCHEDULED_AT, scheduledAt)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode(alarmId, 2),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        try {
            if (canScheduleExact()) {
                manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pi)
            } else {
                manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pi)
            }
        } catch (se: SecurityException) {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pi)
        }
    }

    fun cancel(alarmId: Long) {
        val manager = alarmManager ?: return
        manager.cancel(ringPendingIntent(alarmId, 0, 0))
        val upcoming = PendingIntent.getBroadcast(
            context,
            requestCode(alarmId, 2),
            Intent(context, UpcomingAlarmReceiver::class.java).apply {
                action = UpcomingAlarmReceiver.ACTION_SHOW
                putExtra(UpcomingAlarmReceiver.EXTRA_ALARM_ID, alarmId)
            },
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (upcoming != null) {
            manager.cancel(upcoming)
            upcoming.cancel()
        }
        // Snoozed occurrences are cancelled too when an alarm is disabled or deleted.
        val snooze = PendingIntent.getBroadcast(
            context,
            requestCode(alarmId, 3),
            Intent(context, AlarmReceiver::class.java).apply {
                action = AlarmReceiver.ACTION_RING_SNOOZE
                putExtra(AlarmReceiver.EXTRA_ALARM_ID, alarmId)
            },
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (snooze != null) {
            manager.cancel(snooze)
            snooze.cancel()
        }
    }

    fun scheduleSnooze(alarmId: Long, triggerAt: Long, snoozeCount: Int) {
        val manager = alarmManager ?: return
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_RING_SNOOZE
            putExtra(AlarmReceiver.EXTRA_ALARM_ID, alarmId)
            putExtra(AlarmReceiver.EXTRA_SCHEDULED_AT, triggerAt)
            putExtra(AlarmReceiver.EXTRA_SNOOZE_COUNT, snoozeCount)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode(alarmId, 3),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        try {
            if (canScheduleExact()) {
                manager.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAt, showPendingIntent(alarmId)), pi)
            } else {
                manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            }
        } catch (se: SecurityException) {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        }
    }

    fun cancelSnooze(alarmId: Long) {
        val manager = alarmManager ?: return
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode(alarmId, 3),
            Intent(context, AlarmReceiver::class.java).apply {
                action = AlarmReceiver.ACTION_RING_SNOOZE
                putExtra(AlarmReceiver.EXTRA_ALARM_ID, alarmId)
            },
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (pi != null) {
            manager.cancel(pi)
            pi.cancel()
        }
    }

    /** Rebuilds every scheduled alarm after reboot, time change or app update. */
    suspend fun rescheduleAll(alarmDao: AlarmDao, habitDao: HabitDao) {
        alarmDao.all().forEach { alarm ->
            if (alarm.enabled && alarm.kind != com.mornie.alarm.data.AlarmKind.HABIT.name) {
                schedule(alarm, alarmDao)
            }
        }
        habitDao.active().forEach { habit ->
            scheduleHabit(habit, habitDao)
        }
    }

    /** After an alarm fires, keep future repeats alive and clear one-time alarms. */
    suspend fun afterTriggered(alarm: AlarmEntity, alarmDao: AlarmDao) {
        if (alarm.repeatEnum == AlarmRepeatType.ONCE || alarm.repeatEnum == AlarmRepeatType.DATE) {
            alarmDao.setEnabled(alarm.id, false)
            alarmDao.setNextTrigger(alarm.id, null)
            return
        }
        val updated = alarmDao.byId(alarm.id) ?: return
        schedule(updated, alarmDao, fromMillis = System.currentTimeMillis() + 30_000)
    }

    /** Skips only the next occurrence, keeping the repeating alarm enabled. */
    suspend fun skipNextOccurrence(alarm: AlarmEntity, alarmDao: AlarmDao, scheduledAt: Long) {
        val epochDay = Instant.ofEpochMilli(scheduledAt).atZone(java.time.ZoneId.systemDefault()).toLocalDate().toEpochDay()
        when (alarm.repeatEnum) {
            AlarmRepeatType.ONCE -> {
                alarmDao.setEnabled(alarm.id, false)
                alarmDao.setNextTrigger(alarm.id, null)
                cancel(alarm.id)
            }
            AlarmRepeatType.DATE -> {
                alarmDao.setSkipNext(alarm.id, epochDay)
                alarmDao.setEnabled(alarm.id, false)
                alarmDao.setNextTrigger(alarm.id, null)
                cancel(alarm.id)
            }
            AlarmRepeatType.WEEKLY -> {
                alarmDao.setSkipNext(alarm.id, epochDay)
                val updated = alarmDao.byId(alarm.id) ?: return
                schedule(updated, alarmDao, fromMillis = scheduledAt + 60_000)
            }
        }
    }

    fun scheduleHabit(habit: HabitEntity, habitDao: HabitDao) {
        val manager = alarmManager ?: return
        cancelHabit(habit.id)
        if (!habit.enabled || habit.paused) return
        val next = TimeUtils.nextHabitOccurrence(
            times = TimeUtils.parseTimes(habit.times),
            daysMask = habit.daysMask,
            fromMillis = System.currentTimeMillis(),
            skipNextAt = habit.skipNextAt,
        ) ?: return
        val intent = Intent(context, HabitReceiver::class.java).apply {
            action = HabitReceiver.ACTION_REMIND
            putExtra(HabitReceiver.EXTRA_HABIT_ID, habit.id)
            putExtra(HabitReceiver.EXTRA_SCHEDULED_AT, next)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            habitRequestCode(habit.id),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        try {
            if (canScheduleExact()) {
                manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, pi)
            } else {
                manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, pi)
            }
        } catch (se: SecurityException) {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, pi)
        }
    }

    fun cancelHabit(habitId: Long) {
        val manager = alarmManager ?: return
        val pi = PendingIntent.getBroadcast(
            context,
            habitRequestCode(habitId),
            Intent(context, HabitReceiver::class.java).apply {
                action = HabitReceiver.ACTION_REMIND
                putExtra(HabitReceiver.EXTRA_HABIT_ID, habitId)
            },
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (pi != null) {
            manager.cancel(pi)
            pi.cancel()
        }
    }

    fun scheduleHabitSnooze(habitId: Long, atMillis: Long, minutes: Int) {
        val manager = alarmManager ?: return
        val intent = Intent(context, HabitReceiver::class.java).apply {
            action = HabitReceiver.ACTION_SNOOZE_FIRE
            putExtra(HabitReceiver.EXTRA_HABIT_ID, habitId)
            putExtra(HabitReceiver.EXTRA_MINUTES, minutes)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            (habitRequestCode(habitId) + 1) and 0x7FFFFFFF,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        runCatching {
            if (canScheduleExact()) {
                manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pi)
            } else {
                manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pi)
            }
        }
    }

    /** A short, in-app "test alarm" that proves audio and notifications work. */
    fun scheduleTestAlarm(seconds: Int = 5) {
        val manager = alarmManager ?: return
        val at = System.currentTimeMillis() + seconds * 1000L
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_RING_TEST
            putExtra(AlarmReceiver.EXTRA_SCHEDULED_AT, at)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            990_001,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        runCatching {
            manager.setAlarmClock(AlarmManager.AlarmClockInfo(at, showPendingIntent(-1)), pi)
        }.onFailure {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        }
    }

    private fun requestCode(alarmId: Long, kind: Int): Int =
        ((alarmId % 200_000_000L) * 10L + kind).toInt()

    private fun habitRequestCode(habitId: Long): Int =
        (300_000_000L + (habitId % 100_000_000L) * 3L).toInt()

    private fun ringPendingIntent(alarmId: Long, scheduledAt: Long, snoozeCount: Int): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_RING
            putExtra(AlarmReceiver.EXTRA_ALARM_ID, alarmId)
            putExtra(AlarmReceiver.EXTRA_SCHEDULED_AT, scheduledAt)
            putExtra(AlarmReceiver.EXTRA_SNOOZE_COUNT, snoozeCount)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode(alarmId, 1),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun showPendingIntent(alarmId: Long): PendingIntent {
        val intent = Intent(context, com.mornie.alarm.MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (alarmId > 0) putExtra(com.mornie.alarm.MainActivity.EXTRA_ALARM_ID, alarmId)
        }
        return PendingIntent.getActivity(
            context,
            ((alarmId + 100_000L) % Int.MAX_VALUE).toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
