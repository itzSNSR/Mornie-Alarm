package com.mornie.alarm.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.mornie.alarm.MornieApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Fires a habit reminder, then immediately schedules the next occurrence. */
class HabitReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as? MornieApp ?: return
        val habitId = intent.getLongExtra(EXTRA_HABIT_ID, -1L)
        if (habitId <= 0) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val container = app.container
                val habit = container.db.habitDao().byId(habitId) ?: return@launch
                if (!habit.enabled || habit.paused) return@launch
                val serviceIntent = Intent(context, RingService::class.java).apply {
                    action = RingService.ACTION_START_HABIT
                    putExtra(RingService.EXTRA_HABIT_ID, habitId)
                    putExtra(RingService.EXTRA_SCHEDULED_AT, intent.getLongExtra(EXTRA_SCHEDULED_AT, System.currentTimeMillis()))
                    putExtra(RingService.EXTRA_SNOOZE_MINUTES, 10)
                }
                runCatching { ContextCompat.startForegroundService(context, serviceIntent) }
                container.db.habitDao().setLastFired(habitId, System.currentTimeMillis())
                container.scheduler.scheduleHabit(habit, container.db.habitDao())
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_REMIND = "com.mornie.alarm.action.HABIT_REMIND"
        const val ACTION_SNOOZE_FIRE = "com.mornie.alarm.action.HABIT_SNOOZE_FIRE"
        const val EXTRA_HABIT_ID = "habit_id"
        const val EXTRA_SCHEDULED_AT = "scheduled_at"
        const val EXTRA_MINUTES = "minutes"
    }
}
