package com.mornie.alarm.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.content.ContextCompat
import com.mornie.alarm.core.Notifications
import com.mornie.alarm.data.AlarmKind
import com.mornie.alarm.data.MornieDatabase
import com.mornie.alarm.data.MissionConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Triggered by AlarmManager. It does the minimum possible work: start the ringing
 * foreground service (or post a full-screen notification if that is blocked), then
 * record the occurrence so history and duplicate prevention stay correct.
 */
class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val alarmId = intent.getLongExtra(EXTRA_ALARM_ID, -1L)
        val scheduledAt = intent.getLongExtra(EXTRA_SCHEDULED_AT, System.currentTimeMillis())
        val snoozeCount = intent.getIntExtra(EXTRA_SNOOZE_COUNT, 0)
        val isSnooze = intent.action == ACTION_RING_SNOOZE
        val isTest = intent.action == ACTION_RING_TEST

        val serviceIntent = Intent(context, RingService::class.java).apply {
            action = RingService.ACTION_START_ALARM
            putExtra(RingService.EXTRA_ALARM_ID, alarmId)
            putExtra(RingService.EXTRA_SCHEDULED_AT, scheduledAt)
            putExtra(RingService.EXTRA_SNOOZE_COUNT, snoozeCount)
            putExtra(RingService.EXTRA_IS_SNOOZE, isSnooze)
            putExtra(RingService.EXTRA_IS_TEST, isTest)
        }

        try {
            ContextCompat.startForegroundService(context, serviceIntent)
        } catch (t: Throwable) {
            // Background start restrictions can still refuse the service on some OEM builds.
            // The notification with a full-screen intent remains a supported fallback.
            fallbackNotification(context, alarmId, scheduledAt, snoozeCount, t.message ?: "")
        }

        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = MornieDatabase.get(context)
                if (isTest || alarmId <= 0) return@launch
                val alarm = db.alarmDao().byId(alarmId) ?: return@launch
                db.alarmDao().setLastTrigger(alarmId, scheduledAt)
                db.occurrenceDao().insert(
                    com.mornie.alarm.data.AlarmOccurrenceEntity(
                        alarmId = alarmId,
                        scheduledAt = scheduledAt,
                        state = com.mornie.alarm.data.OccurrenceState.RINGING.name,
                        snoozeCount = snoozeCount,
                        missionsTotal = MissionConfig.jsonToList(alarm.missionsJson).size,
                    ),
                )
                if (isSnooze) {
                    db.occurrenceDao().findInState(
                        alarmId,
                        scheduledAt - snoozeCount * 60_000L,
                        com.mornie.alarm.data.OccurrenceState.SNOOZED.name,
                    )
                }
                // Mark missed if this occurrence was for a much older scheduled minute,
                // but keep ringing: the user may still be asleep.
                val alarmManager = (context.applicationContext as com.mornie.alarm.MornieApp).container.scheduler
                alarmManager.afterTriggered(alarm.copy(kind = alarm.kind), db.alarmDao())
            } finally {
                pending.finish()
            }
        }
    }

    private fun fallbackNotification(
        context: Context,
        alarmId: Long,
        scheduledAt: Long,
        snoozeCount: Int,
        reason: String,
    ) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = MornieDatabase.get(context)
                val alarm = if (alarmId > 0) db.alarmDao().byId(alarmId) else null
                val notification = Notifications.ringingNotification(
                    context = context,
                    alarmId = alarmId.coerceAtLeast(1),
                    label = alarm?.label ?: "Alarm",
                    timeText = com.mornie.alarm.core.TimeUtils.formatClock(
                        scheduledAt,
                        false,
                    ),
                    kind = alarm?.kindEnum ?: AlarmKind.NORMAL,
                    snoozesLeft = (alarm?.maxSnoozes ?: 0) - snoozeCount,
                    missions = MissionConfig.jsonToList(alarm?.missionsJson ?: "[]"),
                    usedFallback = false,
                )
                Notifications.show(context, 777, notification)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_RING = "com.mornie.alarm.action.RING"
        const val ACTION_RING_SNOOZE = "com.mornie.alarm.action.RING_SNOOZE"
        const val ACTION_RING_TEST = "com.mornie.alarm.action.RING_TEST"
        const val EXTRA_ALARM_ID = "alarm_id"
        const val EXTRA_SCHEDULED_AT = "scheduled_at"
        const val EXTRA_SNOOZE_COUNT = "snooze_count"
    }
}
