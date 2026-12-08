package com.mornie.alarm.widgets

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import com.mornie.alarm.MornieApp
import com.mornie.alarm.R
import com.mornie.alarm.core.Notifications
import com.mornie.alarm.core.TimeUtils
import com.mornie.alarm.timer.TimerService
import com.mornie.alarm.ui.screens.habitEmoji
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Renders every Mornie home-screen widget from the same local Room database the app
 * uses. Widgets never keep their own state: a completion, alarm edit or timer change
 * is written once and the affected views are redrawn from the database.
 */
object MornieWidgetUpdater {

    const val TYPE_NEXT_ALARM = "NEXT_ALARM"
    const val TYPE_WORLD_CLOCK = "WORLD_CLOCK"
    const val TYPE_HABIT = "HABIT"
    const val TYPE_TIMER = "TIMER"

    private const val TICK_REQUEST = 990_001

    /** Fire-and-forget refresh used by UI code and broadcast receivers. */
    fun updateAll(context: Context) {
        val app = context.applicationContext as? MornieApp ?: return
        app.container.appScope.launch {
            runCatching { refresh(context.applicationContext) }
        }
    }

    suspend fun refresh(context: Context) {
        val app = context.applicationContext as? MornieApp ?: return
        val manager = AppWidgetManager.getInstance(context) ?: return
        val is24Hour = app.container.is24Hour()
        updateNextAlarm(context, manager, is24Hour)
        updateWorldClocks(context, manager, is24Hour)
        updateHabits(context, manager, is24Hour)
        updateTimers(context, manager)
        syncTick(context, manager)
    }

    private suspend fun updateNextAlarm(
        context: Context,
        manager: AppWidgetManager,
        is24Hour: Boolean,
    ) {
        val ids = manager.getAppWidgetIds(ComponentName(context, NextAlarmWidgetReceiver::class.java))
        if (ids.isEmpty()) return
        val app = context.applicationContext as? MornieApp ?: return
        val next = app.container.db.alarmDao().nextAlarm()
        val now = System.currentTimeMillis()
        val open = Notifications.contentIntent(context, "alarms")

        ids.forEach { widgetId ->
            val views = RemoteViews(context.packageName, R.layout.widget_next_alarm)
            if (next == null) {
                views.setTextViewText(R.id.next_time, "--:--")
                views.setTextViewText(R.id.next_detail, context.getString(R.string.widget_no_alarm))
            } else {
                views.setTextViewText(
                    R.id.next_time,
                    TimeUtils.formatTime(next.hour, next.minute, is24Hour),
                )
                val label = next.label.ifBlank { context.getString(R.string.widget_next_alarm) }
                val whenText = next.nextTriggerAt?.let { at ->
                    val day = TimeUtils.describeRelativeDay(TimeUtils.dateOf(at))
                    "$day · ${TimeUtils.formatRemainingShort(at - now)}"
                } ?: context.getString(R.string.widget_no_alarm)
                views.setTextViewText(R.id.next_detail, "$label · $whenText")
            }
            views.setOnClickPendingIntent(R.id.widget_root, open)
            manager.updateAppWidget(widgetId, views)
        }
    }

    private suspend fun updateWorldClocks(
        context: Context,
        manager: AppWidgetManager,
        is24Hour: Boolean,
    ) {
        val ids = manager.getAppWidgetIds(ComponentName(context, WorldClockWidgetReceiver::class.java))
        if (ids.isEmpty()) return
        val app = context.applicationContext as? MornieApp ?: return
        val configs = app.container.db.widgetDao().all()
            .filter { it.type == TYPE_WORLD_CLOCK }
            .associateBy { it.appWidgetId }
        val cities = app.container.db.worldClockDao().all()
        val now = System.currentTimeMillis()
        val local = Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault())

        val rowIds = intArrayOf(R.id.world_row_1, R.id.world_row_2, R.id.world_row_3)
        val nameIds = intArrayOf(R.id.world_name_1, R.id.world_name_2, R.id.world_name_3)
        val timeIds = intArrayOf(R.id.world_time_1, R.id.world_time_2, R.id.world_time_3)
        val open = Notifications.contentIntent(context, "world")

        ids.forEach { widgetId ->
            val config = configs[widgetId]
            val zones = config?.payload
                ?.lines()
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                ?.take(3)
                .orEmpty()
            val widget24 = when (config?.timeFormat) {
                "12" -> false
                "24" -> true
                else -> is24Hour
            }
            val views = RemoteViews(context.packageName, R.layout.widget_world_clock)
            views.setTextViewText(
                R.id.world_local_time,
                TimeUtils.formatTime(local.hour, local.minute, is24Hour),
            )
            views.setOnClickPendingIntent(R.id.widget_root, open)

            if (zones.isEmpty()) {
                views.setViewVisibility(R.id.world_empty, View.VISIBLE)
                rowIds.forEach { views.setViewVisibility(it, View.GONE) }
            } else {
                views.setViewVisibility(R.id.world_empty, View.GONE)
                rowIds.forEachIndexed { index, rowId ->
                    val zoneId = zones.getOrNull(index)
                    val zone = zoneId?.let { runCatching { ZoneId.of(it) }.getOrNull() }
                    if (zoneId == null || zone == null) {
                        views.setViewVisibility(rowId, View.GONE)
                        return@forEachIndexed
                    }
                    val zoned = Instant.ofEpochMilli(now).atZone(zone)
                    views.setViewVisibility(rowId, View.VISIBLE)
                    views.setTextViewText(
                        nameIds[index],
                        cities.firstOrNull { it.zoneId == zoneId }?.cityName
                            ?: zoneId.substringAfterLast('/').replace('_', ' '),
                    )
                    views.setTextViewText(
                        timeIds[index],
                        TimeUtils.formatTime(zoned.hour, zoned.minute, widget24),
                    )
                    views.setOnClickPendingIntent(rowId, open)
                }
            }
            manager.updateAppWidget(widgetId, views)
        }
    }

    private suspend fun updateHabits(
        context: Context,
        manager: AppWidgetManager,
        is24Hour: Boolean,
    ) {
        val ids = manager.getAppWidgetIds(ComponentName(context, HabitWidgetReceiver::class.java))
        if (ids.isEmpty()) return
        val app = context.applicationContext as? MornieApp ?: return
        val active = app.container.db.habitDao().active()
        val today = LocalDate.now().toEpochDay()
        val completions = app.container.db.habitCompletionDao().since(today)
            .filter { it.epochDay == today }
        val doneIds = completions
            .filter { it.count > 0 && !it.skipped }
            .map { it.habitId }
            .toSet()
        val doneCount = active.count { it.id in doneIds }

        val rowIds = intArrayOf(R.id.habit_row_1, R.id.habit_row_2, R.id.habit_row_3)
        val emojiIds = intArrayOf(R.id.habit_emoji_1, R.id.habit_emoji_2, R.id.habit_emoji_3)
        val nameIds = intArrayOf(R.id.habit_name_1, R.id.habit_name_2, R.id.habit_name_3)
        val timeIds = intArrayOf(R.id.habit_time_1, R.id.habit_time_2, R.id.habit_time_3)
        val checkIds = intArrayOf(R.id.habit_check_1, R.id.habit_check_2, R.id.habit_check_3)
        val open = Notifications.contentIntent(context, "habits")

        ids.forEach { widgetId ->
            val views = RemoteViews(context.packageName, R.layout.widget_habit)
            views.setOnClickPendingIntent(R.id.widget_root, open)
            views.setTextViewText(
                R.id.habit_progress,
                if (active.isEmpty()) {
                    context.getString(R.string.widget_no_habits)
                } else {
                    "$doneCount of ${active.size} done"
                },
            )

            if (active.isEmpty()) {
                rowIds.forEach { views.setViewVisibility(it, View.GONE) }
            } else {
                rowIds.forEachIndexed { index, rowId ->
                    val habit = active.getOrNull(index)
                    if (habit == null) {
                        views.setViewVisibility(rowId, View.GONE)
                        return@forEachIndexed
                    }
                    val done = habit.id in doneIds
                    views.setViewVisibility(rowId, View.VISIBLE)
                    views.setTextViewText(emojiIds[index], habitEmoji(habit.icon))
                    views.setTextViewText(nameIds[index], habit.title)
                    views.setTextViewText(
                        timeIds[index],
                        TimeUtils.formatTimes(habit.times, is24Hour),
                    )
                    views.setImageViewResource(
                        checkIds[index],
                        if (done) R.drawable.ic_widget_done else R.drawable.ic_widget_todo,
                    )
                    views.setOnClickPendingIntent(
                        rowId,
                        habitToggleIntent(context, widgetId, habit.id, today),
                    )
                }
            }
            manager.updateAppWidget(widgetId, views)
        }
    }

    private suspend fun updateTimers(context: Context, manager: AppWidgetManager) {
        val ids = manager.getAppWidgetIds(ComponentName(context, TimerWidgetReceiver::class.java))
        if (ids.isEmpty()) return
        val app = context.applicationContext as? MornieApp ?: return
        val running = app.container.db.timerDao().all()
            .filter { it.running }
            .minByOrNull { it.endsAt ?: Long.MAX_VALUE }
        val open = Notifications.contentIntent(context, "timer")

        ids.forEach { widgetId ->
            val views = RemoteViews(context.packageName, R.layout.widget_timer)
            views.setOnClickPendingIntent(R.id.widget_root, open)
            if (running == null) {
                views.setTextViewText(R.id.timer_label, context.getString(R.string.widget_no_timer))
                views.setTextViewText(R.id.timer_time, "--:--")
                views.setViewVisibility(R.id.timer_actions, View.GONE)
            } else {
                views.setTextViewText(
                    R.id.timer_label,
                    running.label.ifBlank { context.getString(R.string.widget_timer) },
                )
                val remaining = ((running.endsAt ?: System.currentTimeMillis()) - System.currentTimeMillis())
                    .coerceAtLeast(0L)
                views.setChronometer(
                    R.id.timer_time,
                    SystemClock.elapsedRealtime() + remaining,
                    null,
                    true,
                )
                views.setChronometerCountDown(R.id.timer_time, true)
                views.setViewVisibility(R.id.timer_actions, View.VISIBLE)
                views.setOnClickPendingIntent(
                    R.id.timer_add,
                    timerServiceIntent(context, TimerService.ACTION_ADD_MINUTE, running.id, 1),
                )
                views.setOnClickPendingIntent(
                    R.id.timer_pause,
                    timerServiceIntent(context, TimerService.ACTION_PAUSE, running.id, 2),
                )
            }
            manager.updateAppWidget(widgetId, views)
        }
    }

    /**
     * Widgets are refreshed once a minute while at least one is placed. The exact
     * alarm clock is deliberately not used here: a home-screen clock does not need
     * alarm precision, and an inexact repeating alarm costs the device less battery.
     */
    private fun syncTick(context: Context, manager: AppWidgetManager) {
        val hasWidgets = listOf(
            NextAlarmWidgetReceiver::class.java,
            WorldClockWidgetReceiver::class.java,
            HabitWidgetReceiver::class.java,
            TimerWidgetReceiver::class.java,
        ).any { manager.getAppWidgetIds(ComponentName(context, it)).isNotEmpty() }

        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val pending = tickIntent(context)
        if (hasWidgets) {
            runCatching {
                alarmManager.setInexactRepeating(
                    AlarmManager.RTC,
                    System.currentTimeMillis() + 60_000L,
                    60_000L,
                    pending,
                )
            }
        } else {
            runCatching { alarmManager.cancel(pending) }
            pending.cancel()
        }
    }

    private fun tickIntent(context: Context): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            TICK_REQUEST,
            Intent(context, WidgetTickReceiver::class.java).apply {
                action = WidgetTickReceiver.ACTION_TICK
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    private fun habitToggleIntent(
        context: Context,
        widgetId: Int,
        habitId: Long,
        epochDay: Long,
    ): PendingIntent {
        val intent = Intent(context, WidgetActionReceiver::class.java).apply {
            action = WidgetActionReceiver.ACTION_TOGGLE_HABIT
            putExtra(WidgetActionReceiver.EXTRA_HABIT_ID, habitId)
            putExtra(WidgetActionReceiver.EXTRA_EPOCH_DAY, epochDay)
        }
        return PendingIntent.getBroadcast(
            context,
            (widgetId * 100 + habitId.toInt()) and 0x7FFFFFFF,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun timerServiceIntent(
        context: Context,
        action: String,
        timerId: Long,
        offset: Int,
    ): PendingIntent {
        val intent = Intent(context, TimerService::class.java).apply {
            this.action = action
            putExtra(TimerService.EXTRA_TIMER_ID, timerId)
        }
        return PendingIntent.getForegroundService(
            context,
            (900_000 + (timerId * 10).toInt() + offset) and 0x7FFFFFFF,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
