package com.mornie.alarm.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.mornie.alarm.MornieApp
import com.mornie.alarm.alarm.RingService.Companion.ACTION_CANCEL_SNOOZE
import com.mornie.alarm.core.NotificationIds
import com.mornie.alarm.core.Notifications
import com.mornie.alarm.core.TimeUtils
import com.mornie.alarm.data.HabitCompletionEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Handles Done / Remind later / Skip from habit notifications and widgets. */
class HabitActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as? MornieApp ?: return
        val container = app.container
        val habitId = intent.getLongExtra(EXTRA_HABIT_ID, -1L)
        if (habitId <= 0) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val habit = container.db.habitDao().byId(habitId) ?: return@launch
                when (intent.action) {
                    ACTION_DONE -> {
                        markDone(container, habitId, intent.getLongExtra(EXTRA_EPOCH_DAY, LocalDate.now().toEpochDay()))
                        Notifications.cancel(context, NotificationIds.HABIT_BASE + habitId.toInt())
                        stopHabitSound(context, habitId)
                    }
                    ACTION_SNOOZE -> {
                        val minutes = intent.getIntExtra(EXTRA_MINUTES, 10).coerceIn(1, 180)
                        container.scheduler.scheduleHabitSnooze(habitId, System.currentTimeMillis() + minutes * 60_000L, minutes)
                        Notifications.cancel(context, NotificationIds.HABIT_BASE + habitId.toInt())
                        stopHabitSound(context, habitId)
                    }
                    ACTION_SKIP -> {
                        val scheduledAt = intent.getLongExtra(EXTRA_SCHEDULED_AT, System.currentTimeMillis())
                        container.db.habitDao().setSkipNext(habitId, scheduledAt)
                        container.scheduler.scheduleHabit(habit.copy(skipNextAt = scheduledAt), container.db.habitDao())
                        Notifications.cancel(context, NotificationIds.HABIT_BASE + habitId.toInt())
                        stopHabitSound(context, habitId)
                    }
                }
            } finally {
                pending.finish()
            }
        }
    }

    private fun stopHabitSound(context: Context, habitId: Long) {
        runCatching {
            androidx.core.content.ContextCompat.startForegroundService(
                context,
                Intent(context, RingService::class.java).apply {
                    action = RingService.ACTION_STOP_HABIT_SOUND
                    putExtra(RingService.EXTRA_HABIT_ID, habitId)
                },
            )
        }
    }

    private suspend fun markDone(container: com.mornie.alarm.core.AppContainer, habitId: Long, epochDay: Long) {
        val dao = container.db.habitCompletionDao()
        val existing = dao.find(habitId, epochDay)
        if (existing == null) {
            dao.insert(HabitCompletionEntity(habitId = habitId, epochDay = epochDay, count = 1))
        } else {
            dao.updateCount(existing.id, existing.count + 1, false)
        }
        com.mornie.alarm.widgets.MornieWidgetUpdater.updateAll(container.context)
    }

    companion object {
        const val ACTION_DONE = "com.mornie.alarm.action.HABIT_DONE"
        const val ACTION_SNOOZE = "com.mornie.alarm.action.HABIT_SNOOZE"
        const val ACTION_SKIP = "com.mornie.alarm.action.HABIT_SKIP"
        const val EXTRA_HABIT_ID = "habit_id"
        const val EXTRA_EPOCH_DAY = "epoch_day"
        const val EXTRA_SCHEDULED_AT = "scheduled_at"
        const val EXTRA_MINUTES = "minutes"
    }
}
