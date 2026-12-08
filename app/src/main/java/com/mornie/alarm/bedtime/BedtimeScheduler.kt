package com.mornie.alarm.bedtime

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.mornie.alarm.MainActivity
import com.mornie.alarm.MornieApp
import com.mornie.alarm.R
import com.mornie.alarm.core.Channels
import com.mornie.alarm.core.Notifications
import com.mornie.alarm.core.TimeUtils
import com.mornie.alarm.data.BedtimeScheduleEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalTime

/**
 * Schedules the bedtime wind-down reminder with AlarmManager. The wake-up itself is a
 * normal Mornie alarm; this only handles the gentle heads-up before bed.
 */
class BedtimeScheduler(private val context: Context) {

    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    fun schedule(schedule: BedtimeScheduleEntity) {
        cancel()
        if (!schedule.enabled) return
        val next = TimeUtils.nextHabitOccurrence(
            times = listOf(LocalTime.of(schedule.bedtimeHour, schedule.bedtimeMinute)),
            daysMask = schedule.daysMask,
            fromMillis = System.currentTimeMillis(),
        ) ?: return
        val reminderAt = next - schedule.reminderMinutes * 60_000L
        val triggerAt = if (reminderAt > System.currentTimeMillis()) reminderAt else next
        val intent = Intent(context, BedtimeReceiver::class.java).apply {
            action = BedtimeReceiver.ACTION_REMIND
            putExtra(BedtimeReceiver.EXTRA_MESSAGE, schedule.windDownMessage)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            960_001,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        runCatching {
            alarmManager?.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        }
    }

    fun cancel() {
        val pi = PendingIntent.getBroadcast(
            context,
            960_001,
            Intent(context, BedtimeReceiver::class.java).apply { action = BedtimeReceiver.ACTION_REMIND },
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (pi != null) {
            alarmManager?.cancel(pi)
            pi.cancel()
        }
    }
}

class BedtimeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as? MornieApp ?: return
        val message = intent.getStringExtra(EXTRA_MESSAGE) ?: "Time to slow down. Tomorrow starts gently."
        val open = PendingIntent.getActivity(
            context,
            961_001,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(MainActivity.EXTRA_DESTINATION, "bedtime")
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, Channels.BEDTIME)
            .setSmallIcon(R.drawable.ic_stat_alarm)
            .setContentTitle("Time to wind down")
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(open)
            .build()
        Notifications.show(context, 630_001, notification)
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val schedule = app.container.db.bedtimeDao().get()
                if (schedule != null) BedtimeScheduler(context).schedule(schedule)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_REMIND = "com.mornie.alarm.action.BEDTIME_REMIND"
        const val EXTRA_MESSAGE = "message"
    }
}
