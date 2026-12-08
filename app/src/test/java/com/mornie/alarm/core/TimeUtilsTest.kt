package com.mornie.alarm.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset

class TimeUtilsTest {

    private val utc = ZoneId.of("UTC")

    private fun at(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long =
        LocalDateTime.of(year, month, day, hour, minute).toInstant(ZoneOffset.UTC).toEpochMilli()

    @Test
    fun `formats 24 hour and 12 hour clocks`() {
        assertEquals("00:05", TimeUtils.formatTime(0, 5, is24Hour = true))
        assertEquals("13:40", TimeUtils.formatTime(13, 40, is24Hour = true))
        assertEquals("12:05", TimeUtils.formatTime(0, 5, is24Hour = false))
        assertEquals("1:40", TimeUtils.formatTime(13, 40, is24Hour = false))
    }

    @Test
    fun `formats durations with and without hours`() {
        assertEquals("00:00", TimeUtils.formatDuration(0))
        assertEquals("01:05", TimeUtils.formatDuration(65_000))
        assertEquals("1:01:05", TimeUtils.formatDuration(3_665_000))
    }

    @Test
    fun `describes short remaining time`() {
        assertEquals("under a minute", TimeUtils.formatRemainingShort(0))
        assertEquals("1 min", TimeUtils.formatRemainingShort(30_000))
        assertEquals("1 min", TimeUtils.formatRemainingShort(60_000))
        assertEquals("2 h 5 min", TimeUtils.formatRemainingShort(125 * 60_000L))
    }

    @Test
    fun `one time alarm rolls to tomorrow when the time has passed`() {
        val from = at(2026, 1, 1, 10, 0)
        val next = TimeUtils.nextAlarmOccurrence(
            hour = 9,
            minute = 0,
            repeatType = "ONCE",
            repeatMask = 0,
            specificDateEpochDay = null,
            skipNextEpochDay = null,
            fromMillis = from,
            zone = utc,
        )
        assertEquals(at(2026, 1, 2, 9, 0), next)
    }

    @Test
    fun `weekly alarm finds the next matching weekday`() {
        // 6 January 2026 is a Tuesday.
        val from = at(2026, 1, 6, 10, 0)
        val mondayOnly = 1 // Monday is bit 0.
        val next = TimeUtils.nextAlarmOccurrence(
            hour = 9,
            minute = 0,
            repeatType = "WEEKLY",
            repeatMask = mondayOnly,
            specificDateEpochDay = null,
            skipNextEpochDay = null,
            fromMillis = from,
            zone = utc,
        )
        assertEquals(at(2026, 1, 12, 9, 0), next)
    }

    @Test
    fun `weekly alarm skips the requested occurrence`() {
        // Sunday 4 January 2026, next Monday would be the 5th.
        val from = at(2026, 1, 4, 10, 0)
        val skippedDay = LocalDate.of(2026, 1, 5).toEpochDay()
        val next = TimeUtils.nextAlarmOccurrence(
            hour = 9,
            minute = 0,
            repeatType = "WEEKLY",
            repeatMask = 1,
            specificDateEpochDay = null,
            skipNextEpochDay = skippedDay,
            fromMillis = from,
            zone = utc,
        )
        assertEquals(at(2026, 1, 12, 9, 0), next)
    }

    @Test
    fun `date alarm in the past has no next occurrence`() {
        val next = TimeUtils.nextAlarmOccurrence(
            hour = 9,
            minute = 0,
            repeatType = "DATE",
            repeatMask = 0,
            specificDateEpochDay = LocalDate.of(2026, 1, 1).toEpochDay(),
            skipNextEpochDay = null,
            fromMillis = at(2026, 1, 2, 9, 0),
            zone = utc,
        )
        assertNull(next)
    }

    @Test
    fun `habit uses the next daily time`() {
        val next = TimeUtils.nextHabitOccurrence(
            times = listOf(LocalTime.of(8, 0), LocalTime.of(20, 0)),
            daysMask = 0b1111111,
            fromMillis = at(2026, 1, 1, 21, 0),
            zone = utc,
        )
        assertEquals(at(2026, 1, 2, 8, 0), next)
    }

    @Test
    fun `habit respects its weekday mask`() {
        // Tuesday 6 January 2026; Monday-only habit starts on the 12th.
        val next = TimeUtils.nextHabitOccurrence(
            times = listOf(LocalTime.of(8, 0)),
            daysMask = 1,
            fromMillis = at(2026, 1, 6, 10, 0),
            zone = utc,
        )
        assertEquals(at(2026, 1, 12, 8, 0), next)
    }

    @Test
    fun `day masks have friendly labels`() {
        assertEquals("Once", TimeUtils.dayMaskToLabel(0))
        assertEquals("Every day", TimeUtils.dayMaskToLabel(0b1111111))
        assertEquals("Mon – Fri", TimeUtils.dayMaskToLabel(0b0011111))
        assertEquals("Mon · Wed", TimeUtils.dayMaskToLabel(0b0000101))
    }

    @Test
    fun `zone offsets are relative to the device zone`() {
        val label = TimeUtils.zoneOffsetLabel(
            zoneId = ZoneId.of("Asia/Kolkata"),
            zone = utc,
            atMillis = at(2026, 1, 1, 0, 0),
        )
        assertEquals("+5h 30m", label)
    }
}
