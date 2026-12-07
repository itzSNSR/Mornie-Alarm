package com.mornie.alarm.alarm

import android.content.Context

/**
 * Remembers the alarm currently ringing so the UI can be reconstructed after the
 * process is killed. It is intentionally tiny and synchronous (two longs).
 */
object ActiveRingStore {
    private const val PREFS = "mornie_active_ring"
    private const val KEY_ALARM_ID = "alarm_id"
    private const val KEY_SCHEDULED_AT = "scheduled_at"
    private const val KEY_STARTED_AT = "started_at"
    private const val KEY_RECOVERED = "recovered"

    fun save(context: Context, alarmId: Long, scheduledAt: Long) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putLong(KEY_ALARM_ID, alarmId)
            .putLong(KEY_SCHEDULED_AT, scheduledAt)
            .putLong(KEY_STARTED_AT, System.currentTimeMillis())
            .apply()
    }

    fun markRecovered(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_RECOVERED, true)
            .apply()
    }

    fun isRecovered(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_RECOVERED, false)

    fun active(context: Context): Pair<Long, Long>? {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val id = prefs.getLong(KEY_ALARM_ID, -1L)
        val scheduled = prefs.getLong(KEY_SCHEDULED_AT, 0L)
        if (id < 0 || scheduled <= 0) return null
        val started = prefs.getLong(KEY_STARTED_AT, 0L)
        // Anything older than 45 minutes is stale; the service caps ringing at 20 minutes.
        if (started > 0 && System.currentTimeMillis() - started > 45 * 60_000L) {
            clear(context)
            return null
        }
        return id to scheduled
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply()
    }
}
