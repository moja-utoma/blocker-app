package com.whatever.blocker.util

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

object ScheduleWindowMatcher {
    /**
     * Checks whether [instant] in [zoneId] falls inside [startMinute, endMinute) for [daysBitmask].
     * Supports overnight windows where [startMinute] > [endMinute].
     */
    fun matches(
        daysBitmask: Int?,
        startMinute: Int?,
        endMinute: Int?,
        instant: Instant,
        zoneId: ZoneId
    ): Boolean {
        val mask = daysBitmask ?: return false
        val start = startMinute ?: return false
        val end = endMinute ?: return false

        if (start == end) return false

        val zoned = instant.atZone(zoneId)
        val today = zoned.toLocalDate()
        val nowMinute = zoned.hour * 60 + zoned.minute

        return if (start < end) {
            ScheduleDays.contains(mask, today.dayOfWeek) && nowMinute in start until end
        } else {
            val startedToday = nowMinute >= start && ScheduleDays.contains(mask, today.dayOfWeek)
            val yesterday: LocalDate = today.minusDays(1)
            val continuedFromYesterday = nowMinute < end && ScheduleDays.contains(mask, yesterday.dayOfWeek)
            startedToday || continuedFromYesterday
        }
    }
}