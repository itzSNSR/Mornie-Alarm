package com.mornie.alarm.core

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.mornie.alarm.MainActivity
import com.mornie.alarm.R
import com.mornie.alarm.alarm.RingActivity
import com.mornie.alarm.data.AlarmKind
import com.mornie.alarm.data.HabitEntity
import com.mornie.alarm.data.MissionConfig
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

object NotificationIds {
    const val RINGING_BASE = 1000
    const val UPCOMING_BASE = 2000
    const val SNOOZE_BASE = 3000
    const val HABIT_BASE = 4000
    const val TIMER_BASE = 5000
    const val STOPWATCH = 6000
    const val FOCUS = 6100
    const val POMODORO = 6200
    const val BEDTIME = 6300
    const val DOWNLOAD = 7000
    const val UPDATE = 7100
    const val DIAGNOSTICS = 7200
    const val SERVICE_GROUP = 8000
}

object Channels {
    const val ALARMS = "mornie_alarms"
    const val UPCOMING = "mornie_upcoming"
    const val SNOOZE = "mornie_snooze"
    const val TIMER = "mornie_timer"
    const val STOPWATCH = "mornie_stopwatch"
    const val HABITS = "mornie_habits"
    const val FOCUS = "mornie_focus"
    const val POMODORO = "mornie_pomodoro"
    const val BEDTIME = "mornie_bedtime"
    const val DOWNLOADS = "mornie_downloads"
    const val UPDATES = "mornie_updates"
    const val DIAGNOSTICS = "mornie_diagnostics"
}

object Notifications {

    fun createChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        fun channel(id: String, name: String, importance: Int, description: String, sound: Boolean = false) {
            val ch = NotificationChannel(id, name, importance).apply {
                this.description = description
                setShowBadge(importance >= NotificationManager.IMPORTANCE_DEFAULT)
                if (!sound) {
                    setSound(null, null)
                }
                enableVibration(false)
                if (importance >= NotificationManager.IMPORTANCE_DEFAULT) {
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                }
            }
            manager.createNotificationChannel(ch)
        }
        channel(Channels.ALARMS, "Ringing alarms", NotificationManager.IMPORTANCE_HIGH, "Full-screen alarms and their controls")
        channel(Channels.UPCOMING, "Upcoming alarms", NotificationManager.IMPORTANCE_DEFAULT, "A quiet heads-up before an alarm")
        channel(Channels.SNOOZE, "Snoozed alarms", NotificationManager.IMPORTANCE_LOW, "Countdown until a snoozed alarm rings")
        channel(Channels.TIMER, "Timers", NotificationManager.IMPORTANCE_LOW, "Live timer countdowns")
        channel(Channels.STOPWATCH, "Stopwatch", NotificationManager.IMPORTANCE_LOW, "Stopwatch controls and elapsed time")
        channel(Channels.HABITS, "Habit reminders", NotificationManager.IMPORTANCE_DEFAULT, "Gentle reminders for habits and routines")
        channel(Channels.FOCUS, "Focus", NotificationManager.IMPORTANCE_LOW, "Focus session status and breaks")
        channel(Channels.POMODORO, "Pomodoro", NotificationManager.IMPORTANCE_LOW, "Pomodoro phase changes")
        channel(Channels.BEDTIME, "Bedtime", NotificationManager.IMPORTANCE_DEFAULT, "Wind-down and bedtime reminders")
        channel(Channels.DOWNLOADS, "Downloads", NotificationManager.IMPORTANCE_LOW, "Music and wallpaper downloads")
        channel(Channels.UPDATES, "App updates", NotificationManager.IMPORTANCE_DEFAULT, "New Mornie versions you can install")
        channel(Channels.DIAGNOSTICS, "Diagnostics", NotificationManager.IMPORTANCE_LOW, "Optional reliability notices")
    }

    fun canPost(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun show(context: Context, id: Int, notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return
        runCatching { NotificationManagerCompat.from(context).notify(id, notification) }
    }

    fun cancel(context: Context, id: Int) {
        runCatching { NotificationManagerCompat.from(context).cancel(id) }
    }

    fun contentIntent(context: Context, destination: String? = null, alarmId: Long? = null): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (destination != null) putExtra(MainActivity.EXTRA_DESTINATION, destination)
            if (alarmId != null) putExtra(MainActivity.EXTRA_ALARM_ID, alarmId)
        }
        return PendingIntent.getActivity(
            context,
            (destination.hashCode() * 31 + (alarmId ?: 0L).toInt()) and 0x7FFFFFFF,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    fun ringContentIntent(context: Context, alarmId: Long): PendingIntent {
        val intent = Intent(context, RingActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(RingActivity.EXTRA_ALARM_ID, alarmId)
        }
        return PendingIntent.getActivity(
            context,
            (700_000 + alarmId).toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    fun serviceAction(context: Context, alarmId: Long, action: String, requestOffset: Int = 0): PendingIntent {
        val intent = Intent(context, com.mornie.alarm.alarm.RingService::class.java).apply {
            this.action = action
            putExtra(com.mornie.alarm.alarm.RingService.EXTRA_ALARM_ID, alarmId)
        }
        return PendingIntent.getService(
            context,
            ((alarmId * 10).toInt() + requestOffset) and 0x7FFFFFFF,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    fun ringingNotification(
        context: Context,
        alarmId: Long,
        label: String,
        timeText: String,
        kind: AlarmKind,
        snoozesLeft: Int,
        missions: List<MissionConfig>,
        usedFallback: Boolean,
    ): Notification {
        val fullScreen = PendingIntent.getActivity(
            context,
            (710_000 + alarmId).toInt(),
            Intent(context, RingActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(RingActivity.EXTRA_ALARM_ID, alarmId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val builder = NotificationCompat.Builder(context, Channels.ALARMS)
            .setSmallIcon(R.drawable.ic_stat_alarm)
            .setContentTitle(if (label.isBlank()) "Alarm · $timeText" else "$label · $timeText")
            .setContentText(
                if (kind == AlarmKind.TASK) {
                    "Wake-up mission required · ${missions.size} mission${if (missions.size == 1) "" else "s"}"
                } else if (snoozesLeft > 0) {
                    "$snoozesLeft snooze${if (snoozesLeft == 1) "" else "s"} left"
                } else {
                    "Tap to open your alarm"
                },
            )
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(fullScreen)
            .setFullScreenIntent(fullScreen, true)
            .setWhen(System.currentTimeMillis())
            .setShowWhen(false)
            .setSilent(true)

        if (usedFallback) {
            builder.setSubText("Fallback sound in use")
        }
        if (kind == AlarmKind.NORMAL) {
            builder.addAction(
                0,
                "Dismiss",
                serviceAction(context, alarmId, com.mornie.alarm.alarm.RingService.ACTION_DISMISS, 2),
            )
        } else {
            builder.addAction(
                0,
                "Start mission",
                fullScreen,
            )
        }
        if (snoozesLeft > 0) {
            builder.addAction(
                0,
                "Snooze",
                serviceAction(context, alarmId, com.mornie.alarm.alarm.RingService.ACTION_SNOOZE, 1),
            )
        }
        return builder.build()
    }

    fun upcomingNotification(
        context: Context,
        alarmId: Long,
        scheduledAt: Long,
        label: String,
        timeText: String,
        kind: AlarmKind,
        missionNames: String,
        is24Hour: Boolean,
        advanceLabel: String,
        weekStartMonday: Boolean = true,
    ): Notification {
        val content = contentIntent(context, "alarm", alarmId)
        val builder = NotificationCompat.Builder(context, Channels.UPCOMING)
            .setSmallIcon(R.drawable.ic_stat_alarm)
            .setContentTitle("Upcoming alarm · $timeText")
            .setContentText(
                if (kind == AlarmKind.TASK) {
                    "Task alarm in $advanceLabel · $missionNames"
                } else {
                    "Your alarm will ring in $advanceLabel" + if (label.isNotBlank()) " · $label" else ""
                },
            )
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(content)
            .setWhen(scheduledAt)
            .setShowWhen(true)
            .setUsesChronometer(false)
            .setOnlyAlertOnce(true)

        if (kind == AlarmKind.NORMAL) {
            val dismissIntent = Intent(context, com.mornie.alarm.alarm.UpcomingAlarmReceiver::class.java).apply {
                action = com.mornie.alarm.alarm.UpcomingAlarmReceiver.ACTION_SKIP
                putExtra(com.mornie.alarm.alarm.UpcomingAlarmReceiver.EXTRA_ALARM_ID, alarmId)
                putExtra(com.mornie.alarm.alarm.UpcomingAlarmReceiver.EXTRA_SCHEDULED_AT, scheduledAt)
            }
            val pi = PendingIntent.getBroadcast(
                context,
                (620_000 + alarmId).toInt(),
                dismissIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            builder.addAction(0, "Dismiss this occurrence", pi)
        }
        builder.addAction(0, "View alarm", content)
        return builder.build()
    }

    fun snoozeNotification(
        context: Context,
        alarmId: Long,
        label: String,
        ringAt: Long,
        snoozesLeft: Int,
    ): Notification {
        val content = contentIntent(context, "alarm", alarmId)
        val builder = NotificationCompat.Builder(context, Channels.SNOOZE)
            .setSmallIcon(R.drawable.ic_stat_snooze)
            .setContentTitle(if (label.isBlank()) "Alarm snoozed" else "$label snoozed")
            .setContentText("Rings again in a few minutes · $snoozesLeft snoozes left")
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOnlyAlertOnce(true)
            .setContentIntent(content)
            .setWhen(ringAt)
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setOngoing(true)
            .addAction(
                0,
                "Dismiss alarm",
                serviceAction(context, alarmId, com.mornie.alarm.alarm.RingService.ACTION_CANCEL_SNOOZE, 3),
            )
        return builder.build()
    }

    fun habitNotification(
        context: Context,
        habit: HabitEntity,
        scheduledAt: Long,
        snoozeMinutes: Int = 10,
    ): Notification {
        val content = contentIntent(context, "habit", habit.id)
        val doneIntent = Intent(context, com.mornie.alarm.alarm.HabitActionReceiver::class.java).apply {
            action = com.mornie.alarm.alarm.HabitActionReceiver.ACTION_DONE
            putExtra(com.mornie.alarm.alarm.HabitActionReceiver.EXTRA_HABIT_ID, habit.id)
            putExtra(com.mornie.alarm.alarm.HabitActionReceiver.EXTRA_EPOCH_DAY, LocalDate.now().toEpochDay())
        }
        val donePi = PendingIntent.getBroadcast(
            context,
            (500_000 + habit.id).toInt(),
            doneIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val laterIntent = Intent(context, com.mornie.alarm.alarm.HabitActionReceiver::class.java).apply {
            action = com.mornie.alarm.alarm.HabitActionReceiver.ACTION_SNOOZE
            putExtra(com.mornie.alarm.alarm.HabitActionReceiver.EXTRA_HABIT_ID, habit.id)
            putExtra(com.mornie.alarm.alarm.HabitActionReceiver.EXTRA_MINUTES, snoozeMinutes)
        }
        val laterPi = PendingIntent.getBroadcast(
            context,
            (510_000 + habit.id).toInt(),
            laterIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val skipIntent = Intent(context, com.mornie.alarm.alarm.HabitActionReceiver::class.java).apply {
            action = com.mornie.alarm.alarm.HabitActionReceiver.ACTION_SKIP
            putExtra(com.mornie.alarm.alarm.HabitActionReceiver.EXTRA_HABIT_ID, habit.id)
            putExtra(com.mornie.alarm.alarm.HabitActionReceiver.EXTRA_SCHEDULED_AT, scheduledAt)
        }
        val skipPi = PendingIntent.getBroadcast(
            context,
            (520_000 + habit.id).toInt(),
            skipIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val timeText = java.time.Instant.ofEpochMilli(scheduledAt)
            .atZone(java.time.ZoneId.systemDefault())
            .toLocalTime()
            .format(DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault()))
        return NotificationCompat.Builder(context, Channels.HABITS)
            .setSmallIcon(R.drawable.ic_stat_habit)
            .setContentTitle(habit.title)
            .setContentText(
                if (habit.description.isNotBlank()) habit.description else "Reminder · $timeText",
            )
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(false)
            .setOngoing(false)
            .setSilent(habit.soundMode == "SILENT" || habit.soundMode == "NOTIFICATION_ONLY")
            .setContentIntent(content)
            .addAction(0, "Done", donePi)
            .addAction(0, "Remind later", laterPi)
            .addAction(0, "Skip", skipPi)
            .build()
    }

    fun testNotification(context: Context) {
        val builder = NotificationCompat.Builder(context, Channels.ALARMS)
            .setSmallIcon(R.drawable.ic_stat_alarm)
            .setContentTitle("Mornie test alarm")
            .setContentText("If you can see and hear this, alarms can reach you.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentIntent(context, "alarm"))
        show(context, 99, builder.build())
    }

    fun progressNotification(
        context: Context,
        id: Int,
        channel: String,
        title: String,
        text: String,
        progress: Int,
        indeterminate: Boolean = false,
        cancelIntent: PendingIntent? = null,
    ): Notification {
        val b = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_stat_download)
            .setContentTitle(title)
            .setContentText(text)
            .setOnlyAlertOnce(true)
            .setOngoing(true)
            .setProgress(100, progress.coerceIn(0, 100), indeterminate)
        if (cancelIntent != null) b.addAction(0, "Cancel", cancelIntent)
        return b.build()
    }
}
