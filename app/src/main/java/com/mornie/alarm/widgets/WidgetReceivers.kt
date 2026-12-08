package com.mornie.alarm.widgets

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.mornie.alarm.MornieApp
import com.mornie.alarm.core.NotificationIds
import com.mornie.alarm.core.Notifications
import com.mornie.alarm.data.HabitCompletionEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Handles taps inside widgets. All writes go through the same DAOs as the app. */
class WidgetActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_TOGGLE_HABIT -> toggleHabit(context, intent)
            ACTION_REFRESH -> MornieWidgetUpdater.updateAll(context)
        }
    }

    private fun toggleHabit(context: Context, intent: Intent) {
        val app = context.applicationContext as? MornieApp ?: return
        val habitId = intent.getLongExtra(EXTRA_HABIT_ID, -1L)
        if (habitId <= 0L) return
        val epochDay = intent.getLongExtra(EXTRA_EPOCH_DAY, LocalDate.now().toEpochDay())
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val dao = app.container.db.habitCompletionDao()
                val existing = dao.find(habitId, epochDay)
                if (existing == null) {
                    dao.insert(
                        HabitCompletionEntity(
                            habitId = habitId,
                            epochDay = epochDay,
                            count = 1,
                        ),
                    )
                    Notifications.cancel(
                        context,
                        NotificationIds.HABIT_BASE + habitId.toInt(),
                    )
                } else {
                    dao.clearDay(habitId, epochDay)
                }
                MornieWidgetUpdater.refresh(context.applicationContext)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_TOGGLE_HABIT = "com.mornie.alarm.action.WIDGET_TOGGLE_HABIT"
        const val ACTION_REFRESH = "com.mornie.alarm.action.WIDGET_REFRESH"
        const val EXTRA_HABIT_ID = "habit_id"
        const val EXTRA_EPOCH_DAY = "epoch_day"
    }
}

/**
 * One inexact minute tick keeps the next-alarm countdown, world clocks and habit
 * progress fresh. It is scheduled only while a widget exists and is also triggered
 * after boot and time changes.
 */
class WidgetTickReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        // These are system broadcasts; ignore spoofed implicit intents with another action.
        if (intent.action !in ALLOWED_ACTIONS) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                MornieWidgetUpdater.refresh(context.applicationContext)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_TICK = "com.mornie.alarm.action.WIDGET_TICK"
        private val ALLOWED_ACTIONS = setOf(
            ACTION_TICK,
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
        )
    }
}
