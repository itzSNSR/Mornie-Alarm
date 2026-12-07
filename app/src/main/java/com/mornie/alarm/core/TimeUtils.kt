package com.mornie.alarm.core

import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs

object TimeUtils {

    fun nowZone(): ZoneId = ZoneId.systemDefault()

    fun formatTime(hour: Int, minute: Int, is24Hour: Boolean): String =
        if (is24Hour) {
            "%02d:%02d".format(hour, minute)
        } else {
            val h = when {
                hour == 0 -> 12
                hour > 12 -> hour - 12
                else -> hour
            }
            "%d:%02d".format(h, minute)
        }

    fun formatTimeWithPeriod(hour: Int, minute: Int, is24Hour: Boolean): Pair<String, String> =
        if (is24Hour) {
            formatTime(hour, minute, true) to ""
        } else {
            formatTime(hour, minute, false) to if (hour < 12) "AM" else "PM"
        }

    fun timeOf(epochMillis: Long, zone: ZoneId = nowZone()): LocalTime =
        Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalTime()

    fun dateOf(epochMillis: Long, zone: ZoneId = nowZone()): LocalDate =
        Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalDate()

    fun formatClock(epochMillis: Long, is24Hour: Boolean, zone: ZoneId = nowZone()): String {
        val time = timeOf(epochMillis, zone)
        return formatTime(time.hour, time.minute, is24Hour)
    }

    fun formatClockWithPeriod(epochMillis: Long, is24Hour: Boolean, zone: ZoneId = nowZone()): String {
        val time = timeOf(epochMillis, zone)
        return if (is24Hour) formatTime(time.hour, time.minute, true)
        else "${formatTime(time.hour, time.minute, false)} ${if (time.hour < 12) "AM" else "PM"}"
    }

    fun formatDuration(ms: Long): String {
        val totalSeconds = (ms.coerceAtLeast(0) + 999) / 1000
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return when {
            hours > 0 -> "%d:%02d:%02d".format(hours, minutes, seconds)
            else -> "%02d:%02d".format(minutes, seconds)
        }
    }

    fun formatDurationWords(ms: Long): String {
        val d = Duration.ofMillis(ms.coerceAtLeast(0))
        val hours = d.toHours()
        val minutes = d.toMinutes() % 60
        return when {
            hours > 0 && minutes > 0 -> "$hours h $minutes min"
            hours > 0 -> "$hours h"
            minutes > 0 -> "$minutes min"
            else -> "${d.seconds} sec"
        }
    }

    fun formatRemainingShort(ms: Long): String {
        val totalMinutes = (ms.coerceAtLeast(0) + 59_999) / 60_000
        return when {
            totalMinutes >= 60 -> "${totalMinutes / 60} h ${totalMinutes % 60} min"
            totalMinutes > 0 -> "$totalMinutes min"
            else -> "under a minute"
        }
    }

    fun formatDate(date: LocalDate, is24Hour: Boolean = true): String =
        date.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault()))

    fun formatShortDate(date: LocalDate): String =
        date.format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault()))

    fun describeRelativeDay(date: LocalDate, zone: ZoneId = nowZone()): String {
        val today = LocalDate.now(zone)
        return when (date) {
            today -> "Today"
            today.plusDays(1) -> "Tomorrow"
            today.minusDays(1) -> "Yesterday"
            else -> formatShortDate(date)
        }
    }

    fun dayMaskToLabel(mask: Int): String {
        if (mask == 0) return "Once"
        if (mask == 0b1111111) return "Every day"
        if (mask == 0b0011111) return "Mon – Fri"
        if (mask == 0b1100000) return "Sat – Sun"
        val names = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        return names.filterIndexed { index, _ -> mask and (1 shl index) != 0 }.joinToString(" · ")
    }

    fun dayIndex(day: DayOfWeek): Int = day.value - 1 // Monday = 0

    /**
     * Computes the next weekly/one-off occurrence for an alarm. Pure function so it can be
     * unit-tested; DST gaps resolve forward automatically through [ZonedDateTime].
     */
    fun nextAlarmOccurrence(
        hour: Int,
        minute: Int,
        repeatType: String,
        repeatMask: Int,
        specificDateEpochDay: Long?,
        skipNextEpochDay: Long?,
        fromMillis: Long = System.currentTimeMillis(),
        zone: ZoneId = nowZone(),
    ): Long? {
        val from = Instant.ofEpochMilli(fromMillis).atZone(zone)
        fun candidateFor(date: LocalDate): Long =
            date.atTime(hour, minute).atZone(zone).toInstant().toEpochMilli()

        return when (repeatType) {
            "DATE" -> {
                val day = specificDateEpochDay ?: return null
                val candidate = candidateFor(LocalDate.ofEpochDay(day))
                if (candidate > fromMillis) candidate else null
            }
            "WEEKLY" -> {
                if (repeatMask == 0) return null
                for (offset in 0..14) {
                    val date = from.toLocalDate().plusDays(offset.toLong())
                    if (repeatMask and (1 shl dayIndex(date.dayOfWeek)) == 0) continue
                    val candidate = candidateFor(date)
                    if (candidate <= fromMillis) continue
                    if (skipNextEpochDay != null && date.toEpochDay() == skipNextEpochDay) continue
                    return candidate
                }
                null
            }
            else -> {
                val today = from.toLocalDate()
                val todayCandidate = candidateFor(today)
                val candidate = if (todayCandidate > fromMillis) {
                    todayCandidate
                } else {
                    candidateFor(today.plusDays(1))
                }
                if (skipNextEpochDay != null &&
                    Instant.ofEpochMilli(candidate).atZone(zone).toLocalDate().toEpochDay() == skipNextEpochDay
                ) {
                    candidateFor(Instant.ofEpochMilli(candidate).atZone(zone).toLocalDate().plusDays(1))
                } else {
                    candidate
                }
            }
        }
    }

    /** Next occurrence of one of the habit's times on one of its days. */
    fun nextHabitOccurrence(
        times: List<LocalTime>,
        daysMask: Int,
        fromMillis: Long = System.currentTimeMillis(),
        zone: ZoneId = nowZone(),
        skipNextAt: Long? = null,
    ): Long? {
        if (times.isEmpty()) return null
        val from = Instant.ofEpochMilli(fromMillis).atZone(zone)
        for (offset in 0..14) {
            val date = from.toLocalDate().plusDays(offset.toLong())
            if (daysMask and (1 shl dayIndex(date.dayOfWeek)) == 0) continue
            for (time in times.sorted()) {
                val candidate = date.atTime(time).atZone(zone).toInstant().toEpochMilli()
                if (candidate <= fromMillis) continue
                if (skipNextAt != null && abs(candidate - skipNextAt) < 60_000) continue
                return candidate
            }
        }
        return null
    }

    fun parseTimes(raw: String): List<LocalTime> = raw.split(',')
        .mapNotNull { part ->
            runCatching {
                val pieces = part.trim().split(':')
                LocalTime.of(pieces[0].toInt(), pieces.getOrNull(1)?.toInt() ?: 0)
            }.getOrNull()
        }

    fun formatTimes(raw: String, is24Hour: Boolean): String =
        parseTimes(raw).joinToString(", ") { formatTime(it.hour, it.minute, is24Hour) }

    /** Difference of a zone from the device zone, e.g. "+5h 30m". */
    fun zoneOffsetLabel(zoneId: ZoneId, zone: ZoneId = nowZone(), atMillis: Long = System.currentTimeMillis()): String {
        val instant = Instant.ofEpochMilli(atMillis)
        val theirOffset = zoneId.rules.getOffset(instant).totalSeconds
        val localOffset = zone.rules.getOffset(instant).totalSeconds
        val diffMinutes = (theirOffset - localOffset) / 60
        if (diffMinutes == 0) return "Same time as you"
        val sign = if (diffMinutes > 0) "+" else "−"
        val abs = abs(diffMinutes)
        val h = abs / 60
        val m = abs % 60
        return buildString {
            append(sign)
            if (h > 0) append("${h}h")
            if (m > 0) append(if (h > 0) " ${m}m" else "${m}m")
        }
    }

    fun zoneAbbreviation(zoneId: ZoneId, atMillis: Long = System.currentTimeMillis()): String =
        zoneId.rules.getOffset(Instant.ofEpochMilli(atMillis)).id

    fun hourOf(zoneId: ZoneId, atMillis: Long = System.currentTimeMillis()): Int =
        Instant.ofEpochMilli(atMillis).atZone(zoneId).hour

    fun dateInZone(zoneId: ZoneId, atMillis: Long = System.currentTimeMillis()): LocalDate =
        Instant.ofEpochMilli(atMillis).atZone(zoneId).toLocalDate()

    fun dayOfWeekName(day: DayOfWeek): String =
        day.getDisplayName(TextStyle.SHORT, Locale.getDefault())

    fun minutesUntil(epochMillis: Long, now: Long = System.currentTimeMillis()): Long =
        (epochMillis - now) / 60_000

    fun atLocalTime(date: LocalDate, hour: Int, minute: Int, zone: ZoneId = nowZone()): Long =
        LocalDateTime.of(date, LocalTime.of(hour, minute)).atZone(zone).toInstant().toEpochMilli()
}
