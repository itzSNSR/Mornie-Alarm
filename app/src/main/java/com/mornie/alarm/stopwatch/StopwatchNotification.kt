package com.mornie.alarm.stopwatch

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.mornie.alarm.MainActivity
import com.mornie.alarm.R
import com.mornie.alarm.core.Channels
import com.mornie.alarm.core.NotificationIds
import com.mornie.alarm.core.Notifications
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Stopwatch notification. Uses the platform chronometer so the system keeps counting
 * even when Mornie is not running; actions update storage and the notification itself.
 */
object StopwatchNotification {

    fun update(context: Context, store: StopwatchStore) {
        if (!store.running && store.elapsedMs() == 0L) {
            Notifications.cancel(context, NotificationIds.STOPWATCH)
            return
        }
        val builder = NotificationCompat.Builder(context, Channels.STOPWATCH)
            .setSmallIcon(R.drawable.ic_stat_alarm)
            .setContentTitle("Stopwatch")
            .setContentText(if (store.running) "Running" else "Paused")
            .setOnlyAlertOnce(true)
            .setOngoing(store.running)
            .setContentIntent(openIntent(context))
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)

        if (store.running) {
            val elapsed = store.elapsedMs()
            builder.setWhen(System.currentTimeMillis() - elapsed)
                .setShowWhen(true)
                .setUsesChronometer(true)
            builder.addAction(0, "Pause", action(context, StopwatchActionReceiver.ACTION_PAUSE, 1))
            builder.addAction(0, "Lap", action(context, StopwatchActionReceiver.ACTION_LAP, 2))
        } else {
            builder.addAction(0, "Resume", action(context, StopwatchActionReceiver.ACTION_START, 3))
            builder.addAction(0, "Reset", action(context, StopwatchActionReceiver.ACTION_RESET, 4))
        }
        Notifications.show(context, NotificationIds.STOPWATCH, builder.build())
    }

    private fun openIntent(context: Context): PendingIntent =
        PendingIntent.getActivity(
            context,
            830_001,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(MainActivity.EXTRA_DESTINATION, "stopwatch")
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    private fun action(context: Context, action: String, offset: Int): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            840_000 + offset,
            Intent(context, StopwatchActionReceiver::class.java).apply { this.action = action },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
}

class StopwatchActionReceiver : android.content.BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val store = StopwatchStore(context)
        when (intent.action) {
            ACTION_START -> store.start()
            ACTION_PAUSE -> store.pause()
            ACTION_LAP -> store.lap()
            ACTION_RESET -> store.reset()
        }
        StopwatchNotification.update(context, store)
    }

    companion object {
        const val ACTION_START = "com.mornie.alarm.action.STOPWATCH_START"
        const val ACTION_PAUSE = "com.mornie.alarm.action.STOPWATCH_PAUSE"
        const val ACTION_LAP = "com.mornie.alarm.action.STOPWATCH_LAP"
        const val ACTION_RESET = "com.mornie.alarm.action.STOPWATCH_RESET"
    }
}

/** Records a finished stopwatch session so long sessions appear in history. */
object StopwatchSessions {
    fun save(context: Context, totalMs: Long, laps: Int, scope: CoroutineScope) {
        val app = context.applicationContext as? com.mornie.alarm.MornieApp ?: return
        scope.launch(Dispatchers.IO) {
            runCatching {
                app.container.db.focusDao().insertPomodoro(
                    com.mornie.alarm.data.PomodoroSessionEntity(
                        startedAt = System.currentTimeMillis() - totalMs,
                        focusMinutes = (totalMs / 60_000).toInt(),
                        completedCycles = laps,
                        totalFocusMinutes = (totalMs / 60_000).toInt(),
                    ),
                )
            }
        }
    }
}
