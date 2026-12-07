package com.mornie.alarm.timer

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import com.mornie.alarm.MainActivity
import com.mornie.alarm.MornieApp
import com.mornie.alarm.R
import com.mornie.alarm.audio.ShortSoundPlayer
import com.mornie.alarm.core.Channels
import com.mornie.alarm.core.NotificationIds
import com.mornie.alarm.core.Notifications
import com.mornie.alarm.core.TimeUtils
import com.mornie.alarm.data.TimerEntity
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Runs user-created timers. The UI is never the source of truth: each timer stores a
 * wall-clock end time in Room, and this service recomputes from that on every start.
 * Notifications use the platform chronometer, so no per-second text updates are needed.
 */
class TimerService : LifecycleService() {

    private val container get() = (application as MornieApp).container
    private var loopJob: Job? = null
    private var cache: MutableList<TimerEntity> = mutableListOf()
    private var foregroundStarted = false
    private val soundPlayer = ShortSoundPlayer()
    private var completionShown = mutableSetOf<Long>()

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        val timerId = intent?.getLongExtra(EXTRA_TIMER_ID, -1L) ?: -1L
        when (intent?.action) {
            ACTION_PAUSE -> lifecycleScope.launch { pause(timerId) }
            ACTION_RESUME -> lifecycleScope.launch { resume(timerId) }
            ACTION_ADD_MINUTE -> lifecycleScope.launch { addMinute(timerId) }
            ACTION_CANCEL -> lifecycleScope.launch { cancel(timerId) }
            ACTION_DELETE_FINISHED -> lifecycleScope.launch {
                container.db.timerDao().delete(timerId)
                syncFromDatabase()
            }
            ACTION_REFRESH, ACTION_RESTORE, null -> lifecycleScope.launch { syncFromDatabase() }
        }
        return START_STICKY
    }

    private suspend fun syncFromDatabase() {
        cache = container.db.timerDao().all().toMutableList()
        startLoop()
    }

    private fun startLoop() {
        if (loopJob?.isActive == true) {
            refreshNotifications()
            return
        }
        loopJob = lifecycleScope.launch {
            while (isActive) {
                val now = System.currentTimeMillis()
                val running = cache.filter { it.running }
                val expired = running.filter { (it.endsAt ?: Long.MAX_VALUE) <= now }
                expired.forEach { finishTimer(it) }
                if (cache.none { it.running }) {
                    // Leave the completion notification visible, then stop the service.
                    cache.clear()
                    if (foregroundStarted) {
                        runCatching { stopForeground(STOP_FOREGROUND_DETACH) }
                        foregroundStarted = false
                    }
                    break
                }
                refreshNotifications()
                delay(1000)
            }
            stopSelf()
        }
    }

    private suspend fun finishTimer(timer: TimerEntity) {
        if (!completionShown.add(timer.id)) return
        val finished = timer.copy(running = false, finished = true, remainingMs = 0, endsAt = null)
        container.db.timerDao().upsert(finished)
        val index = cache.indexOfFirst { it.id == timer.id }
        if (index >= 0) cache[index] = finished
        val label = timer.label.ifBlank { "Timer" }
        val done = NotificationCompat.Builder(this, Channels.TIMER)
            .setSmallIcon(R.drawable.ic_stat_alarm)
            .setContentTitle("$label finished")
            .setContentText("Your timer has ended.")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(contentIntent())
            .build()
        Notifications.show(this, NotificationIds.TIMER_BASE + (timer.id % 500).toInt(), done)
        if (timer.vibrate) {
            runCatching {
                val v = getSystemService(android.os.Vibrator::class.java)
                v?.vibrate(android.os.VibrationEffect.createWaveform(longArrayOf(0, 500, 300, 500), -1))
            }
        }
        // A short completion sound; never an endless alarm.
        val ref = timer.soundUri ?: com.mornie.alarm.data.BuiltInSounds.GENTLE_PING
        soundPlayer.play(this, ref, 0.9f, 4)
    }

    private suspend fun pause(timerId: Long) {
        val timer = cache.firstOrNull { it.id == timerId } ?: return
        if (!timer.running) return
        val remaining = (timer.endsAt ?: System.currentTimeMillis()) - System.currentTimeMillis()
        val updated = timer.copy(running = false, remainingMs = remaining.coerceAtLeast(0), endsAt = null)
        container.db.timerDao().upsert(updated)
        replace(updated)
        refreshNotifications()
    }

    private suspend fun resume(timerId: Long) {
        val timer = cache.firstOrNull { it.id == timerId } ?: return
        if (timer.running) return
        val remaining = if (timer.remainingMs > 0) timer.remainingMs else timer.durationMs
        val updated = timer.copy(
            running = true,
            finished = false,
            endsAt = System.currentTimeMillis() + remaining,
            remainingMs = remaining,
        )
        container.db.timerDao().upsert(updated)
        replace(updated)
        completionShown.remove(timer.id)
        refreshNotifications()
        startLoop()
    }

    private suspend fun addMinute(timerId: Long) {
        val timer = cache.firstOrNull { it.id == timerId } ?: return
        val base = if (timer.running) (timer.endsAt ?: System.currentTimeMillis()) else System.currentTimeMillis() + timer.remainingMs
        val updated = timer.copy(
            running = true,
            finished = false,
            endsAt = base + 60_000L,
            remainingMs = timer.remainingMs + 60_000L,
        )
        container.db.timerDao().upsert(updated)
        replace(updated)
        completionShown.remove(timer.id)
        refreshNotifications()
        if (loopJob?.isActive != true) startLoop()
    }

    private suspend fun cancel(timerId: Long) {
        container.db.timerDao().delete(timerId)
        cache.removeAll { it.id == timerId }
        Notifications.cancel(this, NotificationIds.TIMER_BASE + (timerId % 500).toInt())
        if (cache.none { it.running }) {
            stopForegroundCompat()
            stopSelf()
        } else {
            refreshNotifications()
        }
    }

    private fun replace(timer: TimerEntity) {
        val index = cache.indexOfFirst { it.id == timer.id }
        if (index >= 0) cache[index] = timer else cache.add(timer)
    }

    private fun refreshNotifications() {
        val running = cache.filter { it.running }
        if (running.isEmpty()) return
        if (!foregroundStarted) {
            ServiceCompat.startForeground(
                this,
                NotificationIds.TIMER_BASE + (running.first().id % 500).toInt(),
                notificationFor(running.first()),
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0,
            )
            foregroundStarted = true
        }
        running.forEach { timer ->
            Notifications.show(this, NotificationIds.TIMER_BASE + (timer.id % 500).toInt(), notificationFor(timer))
        }
        cache.filter { !it.running && it.finished }.forEach { timer ->
            // completion notifications stay until dismissed
        }
    }

    private fun notificationFor(timer: TimerEntity): Notification {
        val endsAt = timer.endsAt ?: (System.currentTimeMillis() + timer.remainingMs)
        val label = timer.label.ifBlank { "Timer" }
        val builder = NotificationCompat.Builder(this, Channels.TIMER)
            .setSmallIcon(R.drawable.ic_stat_alarm)
            .setContentTitle(label)
            .setContentText(if (timer.running) "Counting down" else "Paused")
            .setContentIntent(contentIntent())
            .setOngoing(timer.running)
            .setOnlyAlertOnce(true)
            .setWhen(endsAt)
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
        if (timer.running) {
            builder.addAction(0, "Pause", actionIntent(ACTION_PAUSE, timer.id, 1))
            builder.addAction(0, "+1 min", actionIntent(ACTION_ADD_MINUTE, timer.id, 2))
        } else {
            builder.addAction(0, "Resume", actionIntent(ACTION_RESUME, timer.id, 3))
        }
        builder.addAction(0, "Cancel", actionIntent(ACTION_CANCEL, timer.id, 4))
        return builder.build()
    }

    private fun actionIntent(action: String, timerId: Long, offset: Int): PendingIntent {
        val intent = Intent(this, TimerService::class.java).apply {
            this.action = action
            putExtra(EXTRA_TIMER_ID, timerId)
        }
        return PendingIntent.getService(
            this,
            ((timerId * 20).toInt() + offset) and 0x7FFFFFFF,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun contentIntent(): PendingIntent =
        PendingIntent.getActivity(
            this,
            800_001,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(MainActivity.EXTRA_DESTINATION, "timer")
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    private fun stopForegroundCompat() {
        if (foregroundStarted) {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            foregroundStarted = false
        }
    }

    override fun onDestroy() {
        loopJob?.cancel()
        soundPlayer.stop()
        super.onDestroy()
    }

    companion object {
        const val ACTION_REFRESH = "com.mornie.alarm.action.TIMER_REFRESH"
        const val ACTION_RESTORE = "com.mornie.alarm.action.TIMER_RESTORE"
        const val ACTION_PAUSE = "com.mornie.alarm.action.TIMER_PAUSE"
        const val ACTION_RESUME = "com.mornie.alarm.action.TIMER_RESUME"
        const val ACTION_ADD_MINUTE = "com.mornie.alarm.action.TIMER_ADD_MINUTE"
        const val ACTION_CANCEL = "com.mornie.alarm.action.TIMER_CANCEL"
        const val ACTION_DELETE_FINISHED = "com.mornie.alarm.action.TIMER_DELETE_FINISHED"
        const val EXTRA_TIMER_ID = "timer_id"

        fun start(context: Context) {
            val intent = Intent(context, TimerService::class.java).apply { action = ACTION_REFRESH }
            androidx.core.content.ContextCompat.startForegroundService(context, intent)
        }
    }
}

/** Small helpers shared by the timer and stopwatch screens. */
object TimerFormatter {
    fun describe(timer: TimerEntity): String {
        val remaining = if (timer.running) {
            (timer.endsAt ?: System.currentTimeMillis()) - System.currentTimeMillis()
        } else {
            timer.remainingMs
        }
        return TimeUtils.formatDuration(remaining)
    }
}
