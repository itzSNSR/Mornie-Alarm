package com.mornie.alarm.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.mornie.alarm.MornieApp
import com.mornie.alarm.timer.TimerService
import com.mornie.alarm.widgets.MornieWidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Restores all scheduled work after reboot, app update, manual clock changes,
 * time-zone changes or an exact-alarm permission change.
 *
 * Direct Boot is intentionally not used: Mornie's alarms need the user's credential
 * protected database. Alarms restored here ring from the first unlock after boot.
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as? MornieApp ?: return
        val action = intent.action ?: return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val container = app.container
                container.scheduler.rescheduleAll(container.db.alarmDao(), container.db.habitDao())
                container.bootstrap()
                MornieWidgetUpdater.updateAll(context)
                // Restore long-running countdown notifications.
                val timers = container.db.timerDao().all()
                if (timers.any { it.running }) {
                    val service = Intent(context, TimerService::class.java).apply {
                        this.action = TimerService.ACTION_RESTORE
                    }
                    runCatching {
                        androidx.core.content.ContextCompat.startForegroundService(context, service)
                    }
                }
                if (action == Intent.ACTION_BOOT_COMPLETED) {
                    val ringing = ActiveRingStore.active(context)
                    if (ringing != null) {
                        val service = Intent(context, RingService::class.java).apply {
                            this.action = RingService.ACTION_RESTORE_RING
                            putExtra(RingService.EXTRA_ALARM_ID, ringing.first)
                            putExtra(RingService.EXTRA_SCHEDULED_AT, ringing.second)
                        }
                        runCatching {
                            androidx.core.content.ContextCompat.startForegroundService(context, service)
                        }
                    }
                }
            } finally {
                pending.finish()
            }
        }
    }
}
