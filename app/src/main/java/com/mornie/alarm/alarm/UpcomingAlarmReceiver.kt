package com.mornie.alarm.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.mornie.alarm.MornieApp
import com.mornie.alarm.core.Notifications
import com.mornie.alarm.core.TimeUtils
import com.mornie.alarm.data.AlarmKind
import com.mornie.alarm.data.MissionConfig
import com.mornie.alarm.data.OccurrenceState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Posts the "upcoming alarm" heads-up and handles its actions.
 *
 * Dismissing an upcoming occurrence only skips that occurrence — the alarm itself
 * stays enabled and future repeats are untouched. Task alarms deliberately do not
 * expose this action.
 */
class UpcomingAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as? MornieApp ?: return
        val container = app.container
        val alarmId = intent.getLongExtra(EXTRA_ALARM_ID, -1L)
        val scheduledAt = intent.getLongExtra(EXTRA_SCHEDULED_AT, 0L)
        if (alarmId <= 0) return

        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = container.db
                val alarm = db.alarmDao().byId(alarmId) ?: return@launch
                if (!alarm.enabled) return@launch
                when (intent.action) {
                    ACTION_SKIP -> {
                        if (alarm.kindEnum == AlarmKind.TASK) return@launch
                        db.occurrenceDao().insert(
                            com.mornie.alarm.data.AlarmOccurrenceEntity(
                                alarmId = alarmId,
                                scheduledAt = scheduledAt,
                                state = OccurrenceState.UPCOMING_DISMISSED.name,
                            ),
                        )
                        container.scheduler.skipNextOccurrence(alarm, db.alarmDao(), scheduledAt)
                        Notifications.cancel(
                            context,
                            com.mornie.alarm.core.NotificationIds.UPCOMING_BASE + (alarmId % 1000).toInt(),
                        )
                    }
                    else -> {
                        val settings = container.settings.current()
                        val is24 = container.is24Hour()
                        val timeText = TimeUtils.formatClockWithPeriod(scheduledAt, is24)
                        val missions = MissionConfig.jsonToList(alarm.missionsJson)
                        val advance = if (alarm.upcomingMinutes > 0) {
                            TimeUtils.formatRemainingShort((scheduledAt - System.currentTimeMillis()).coerceAtLeast(0))
                        } else "a few minutes"
                        val notification = Notifications.upcomingNotification(
                            context = context,
                            alarmId = alarmId,
                            scheduledAt = scheduledAt,
                            label = alarm.label,
                            timeText = timeText,
                            kind = alarm.kindEnum,
                            missionNames = missions.joinToString(" + ") { it.typeEnum.name.lowercase().replaceFirstChar { c -> c.uppercase() } },
                            is24Hour = is24,
                            advanceLabel = advance,
                        )
                        Notifications.show(
                            context,
                            com.mornie.alarm.core.NotificationIds.UPCOMING_BASE + (alarmId % 1000).toInt(),
                            notification,
                        )
                    }
                }
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_SHOW = "com.mornie.alarm.action.UPCOMING_SHOW"
        const val ACTION_SKIP = "com.mornie.alarm.action.UPCOMING_SKIP"
        const val EXTRA_ALARM_ID = "alarm_id"
        const val EXTRA_SCHEDULED_AT = "scheduled_at"
    }
}
