package com.whatever.blocker.engine

import com.whatever.blocker.util.ScheduleDays
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.ZoneId
import java.time.ZonedDateTime

class ActiveBlocksTest {
    private val zone = ZoneId.of("Europe/Kyiv")
    private val monday10 = ZonedDateTime.of(2026, 12, 14, 10, 0, 0, 0, zone).toInstant()
    private val monday18 = ZonedDateTime.of(2026, 12, 14, 18, 0, 0, 0, zone).toInstant()

    private fun scheduledGroup(enabled: Boolean = true) = RuleGroup(
        id = 1L, name = "Work", enabled = enabled, mode = GroupMode.SCHEDULED,
        members = listOf(GroupMember(1L, TargetType.APP, "com.app")),
        policies = listOf(
            PolicyRule(
                id = 10L, groupId = 1L,
                daysBitmask = ScheduleDays.maskOf(DayOfWeek.MONDAY),
                startMinute = 9 * 60, endMinute = 17 * 60, hardBlock = true
            )
        )
    )

    @Test
    fun `scheduled group is active inside its window only`() {
        assertEquals(1, listOf(scheduledGroup()).activeBlocks(monday10, zone).size)
        assertTrue(listOf(scheduledGroup()).activeBlocks(monday18, zone).isEmpty())
    }

    @Test
    fun `disabled group is never active`() {
        assertTrue(listOf(scheduledGroup(enabled = false)).activeBlocks(monday10, zone).isEmpty())
    }
}