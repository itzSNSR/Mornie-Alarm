package com.mornie.alarm.stopwatch

import android.content.Context
import android.os.SystemClock
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class StopwatchLap(val index: Int, val lapMs: Long, val totalMs: Long)

/**
 * Stopwatch state lives in SharedPreferences and is derived from elapsedRealtime, so it
 * survives process death and long sessions without a background loop.
 */
class StopwatchStore(context: Context) {

    private val prefs = context.getSharedPreferences("mornie_stopwatch", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    var running: Boolean
        get() = prefs.getBoolean(KEY_RUNNING, false)
        private set(value) = prefs.edit().putBoolean(KEY_RUNNING, value).apply()

    private var accumulatedMs: Long
        get() = prefs.getLong(KEY_ACCUMULATED, 0L)
        set(value) = prefs.edit().putLong(KEY_ACCUMULATED, value).apply()

    private var startedAtElapsed: Long
        get() = prefs.getLong(KEY_STARTED_AT, 0L)
        set(value) = prefs.edit().putLong(KEY_STARTED_AT, value).apply()

    var laps: List<StopwatchLap>
        get() = runCatching {
            json.decodeFromString<List<StopwatchLap>>(prefs.getString(KEY_LAPS, "[]") ?: "[]")
        }.getOrDefault(emptyList())
        private set(value) {
            prefs.edit().putString(KEY_LAPS, json.encodeToString(value)).apply()
        }

    fun elapsedMs(): Long {
        val base = accumulatedMs
        return if (running && startedAtElapsed > 0) {
            base + (SystemClock.elapsedRealtime() - startedAtElapsed)
        } else {
            base
        }
    }

    fun start() {
        if (running) return
        startedAtElapsed = SystemClock.elapsedRealtime()
        running = true
    }

    fun pause() {
        if (!running) return
        accumulatedMs = elapsedMs()
        running = false
        startedAtElapsed = 0L
    }

    fun toggle() {
        if (running) pause() else start()
    }

    fun lap() {
        val total = elapsedMs()
        val previous = laps.lastOrNull()?.totalMs ?: 0L
        val next = StopwatchLap(laps.size + 1, total - previous, total)
        laps = laps + next
    }

    fun reset() {
        running = false
        accumulatedMs = 0L
        startedAtElapsed = 0L
        laps = emptyList()
    }

    fun fastestLap(): StopwatchLap? = laps.minByOrNull { it.lapMs }
    fun slowestLap(): StopwatchLap? = laps.maxByOrNull { it.lapMs }

    fun shareText(): String = buildString {
        appendLine("Mornie stopwatch · ${formatTotal(elapsedMs())}")
        laps.forEach { lap ->
            appendLine("Lap ${lap.index}: ${formatTotal(lap.lapMs)}  (total ${formatTotal(lap.totalMs)})")
        }
    }

    companion object {
        private const val KEY_RUNNING = "running"
        private const val KEY_ACCUMULATED = "accumulated"
        private const val KEY_STARTED_AT = "started_at"
        private const val KEY_LAPS = "laps"

        fun formatTotal(ms: Long): String {
            val total = ms.coerceAtLeast(0)
            val hours = total / 3_600_000
            val minutes = (total % 3_600_000) / 60_000
            val seconds = (total % 60_000) / 1000
            val centis = (total % 1000) / 10
            return if (hours > 0) {
                "%d:%02d:%02d.%02d".format(hours, minutes, seconds, centis)
            } else {
                "%02d:%02d.%02d".format(minutes, seconds, centis)
            }
        }
    }
}
