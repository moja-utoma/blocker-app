package com.whatever.blocker.util

import java.time.DayOfWeek

object ScheduleDays {
    fun bitFor(day: DayOfWeek): Int = 1 shl day.value // Mon (1) -> 2 .. Sun (7) -> 128

    fun maskOf(vararg days: DayOfWeek): Int =
        days.fold(0) { acc, day -> acc or bitFor(day) }

    fun contains(mask: Int, day: DayOfWeek): Boolean =
        (mask and bitFor(day)) != 0
}
