package com.whatever.blocker.util

import com.whatever.blocker.engine.PolicyRule
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale

object ScheduleFormat {
    fun minute(minuteOfDay: Int): String =
        "%02d:%02d".format(Locale.ROOT, minuteOfDay / 60, minuteOfDay % 60)

    fun days(mask: Int): String {
        val all = ScheduleDays.maskOf(*DayOfWeek.values())
        val weekdays = ScheduleDays.maskOf(
            DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY
        )
        val weekend = ScheduleDays.maskOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)
        return when (mask) {
            all -> "Every day"
            weekdays -> "Weekdays"
            weekend -> "Weekends"
            else -> DayOfWeek.values()
                .filter { ScheduleDays.contains(mask, it) }
                .joinToString(" ") { it.getDisplayName(TextStyle.SHORT, Locale.getDefault()) }
        }
    }

    /** "Weekdays 09:00–17:00", or "Always" for a policy without a window. */
    fun window(policy: PolicyRule): String {
        val mask = policy.daysBitmask
        val start = policy.startMinute
        val end = policy.endMinute
        if (mask == null || start == null || end == null) return "Always"
        return "${days(mask)} ${minute(start)}–${minute(end)}"
    }
}