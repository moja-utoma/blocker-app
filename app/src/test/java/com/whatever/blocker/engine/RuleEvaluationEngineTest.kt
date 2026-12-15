package com.whatever.blocker.engine

import com.whatever.blocker.data.DomainValidator
import com.whatever.blocker.util.ScheduleDays
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

class RuleEvaluationEngineTest {
    private val zoneId = ZoneId.of("Europe/Kyiv")
    private val engine = RuleEvaluationEngine(zoneId)

    private fun instantAt(
        year: Int,
        month: Int,
        day: Int,
        hour: Int,
        minute: Int
    ): Instant = LocalDateTime.of(year, month, day, hour, minute)
        .atZone(zoneId)
        .toInstant()

    @Test
    fun `priority 1 self-protection overrides hard block and pause`() {
        val now = instantAt(2026, 12, 14, 12, 0)
        val group = RuleGroup(
            id = 1L,
            name = "Self",
            enabled = true,
            mode = GroupMode.SINGLE,
            members = listOf(GroupMember(1L, TargetType.APP, "com.example.blocker")),
            policies = listOf(PolicyRule(id = 10L, groupId = 1L, hardBlock = true))
        )
        val state = EngineState(
            groups = listOf(group),
            pauses = emptyList(),
            usageByGroup = emptyMap(),
            passesByGroup = emptyMap(),
            selfProtectedPackages = setOf("com.example.blocker")
        )

        val decision = engine.evaluate(EvaluationTarget.App("com.example.blocker"), now, state)
        assertEquals(Decision.Allow, decision)
    }

    @Test
    fun `priority 2 active pause overrides hard block`() {
        val now = instantAt(2026, 12, 14, 12, 0)
        val pauseUntil = now.plusSeconds(600)
        val group = RuleGroup(
            id = 1L,
            name = "Social",
            enabled = true,
            mode = GroupMode.SINGLE,
            members = listOf(GroupMember(1L, TargetType.APP, "com.instagram.android")),
            policies = listOf(PolicyRule(id = 10L, groupId = 1L, hardBlock = true))
        )
        val state = EngineState(
            groups = listOf(group),
            pauses = listOf(
                ActivePause(
                    id = 1L,
                    scope = PauseScope.GROUP,
                    groupId = 1L,
                    startedAt = now.minusSeconds(60),
                    expiresAt = pauseUntil,
                    kind = PauseKind.NORMAL
                )
            ),
            usageByGroup = emptyMap(),
            passesByGroup = emptyMap(),
            selfProtectedPackages = emptySet()
        )

        val decision = engine.evaluate(EvaluationTarget.App("com.instagram.android"), now, state)
        assertEquals(Decision.Paused(pauseUntil), decision)
    }

    @Test
    fun `pass does not override usage lockout`() {
        val now = instantAt(2026, 12, 14, 18, 0)
        val lockoutUntil = now.plusSeconds(3600)
        val passUntil = now.plusSeconds(900)
        val group = RuleGroup(
            id = 2L,
            name = "Video",
            enabled = true,
            mode = GroupMode.SINGLE,
            members = listOf(GroupMember(2L, TargetType.APP, "com.google.android.youtube")),
            policies = listOf(
                PolicyRule(
                    id = 20L,
                    groupId = 2L,
                    usageLimit = UsageLimitConfig(1_800_000L, 7_200_000L),
                    mindfulness = MindfulnessConfig(
                        id = 1L,
                        mode = MindfulnessMode.TEXT_ONLY,
                        prompts = listOf("Still intentional?"),
                        passMinutes = 15
                    )
                )
            )
        )
        val state = EngineState(
            groups = listOf(group),
            pauses = emptyList(),
            usageByGroup = mapOf(2L to GroupUsage(2L, 0L, lockoutUntil)),
            passesByGroup = mapOf(2L to ActivePass(groupId = 2L, policyId = 20L, grantedAt = now, expiresAt = passUntil)),
            selfProtectedPackages = emptySet()
        )

        val decision = engine.evaluate(EvaluationTarget.App("com.google.android.youtube"), now, state)
        assertEquals(Decision.UsageLockout(2L, lockoutUntil), decision)
    }

    @Test
    fun `most specific domain wins and overnight schedule crosses midnight`() {
        val mondayNight = instantAt(2026, 12, 14, 23, 30) // Mon 23:30
        val tuesdayEarly = instantAt(2026, 12, 15, 0, 45) // Tue 00:45 (still inside Mon 22:00..06:00 window)

        val overnightPolicy = PolicyRule(
            id = 30L,
            groupId = 3L,
            daysBitmask = ScheduleDays.maskOf(DayOfWeek.MONDAY),
            startMinute = 22 * 60,
            endMinute = 6 * 60,
            hardBlock = true,
            hardBlockReason = "Sleep hours"
        )

        val broadGroup = RuleGroup(
            id = 3L,
            name = "Broad Reddit",
            enabled = true,
            mode = GroupMode.SCHEDULED,
            members = listOf(GroupMember(3L, TargetType.DOMAIN, "reddit.com")),
            policies = listOf(overnightPolicy)
        )
        val specificGroup = RuleGroup(
            id = 4L,
            name = "Specific Sub-host",
            enabled = true,
            mode = GroupMode.SINGLE,
            members = listOf(GroupMember(4L, TargetType.DOMAIN, "m.reddit.com")),
            policies = listOf(PolicyRule(id = 40L, groupId = 4L, hardBlock = false))
        )

        val state = EngineState(
            groups = listOf(broadGroup, specificGroup),
            pauses = emptyList(),
            usageByGroup = emptyMap(),
            passesByGroup = emptyMap(),
            selfProtectedPackages = emptySet()
        )

        val d1 = engine.evaluate(EvaluationTarget.Website("org.mozilla.firefox", "reddit.com"), mondayNight, state)
        val d2 = engine.evaluate(EvaluationTarget.Website("org.mozilla.firefox", "reddit.com"), tuesdayEarly, state)
        val d3 = engine.evaluate(EvaluationTarget.Website("org.mozilla.firefox", "m.reddit.com"), mondayNight, state)

        assertTrue(d1 is Decision.HardBlock)
        assertTrue(d2 is Decision.HardBlock)
        assertEquals(Decision.Allow, d3)
    }

    @Test
    fun `usage tracker triggers lockout and resets accumulated time`() {
        val start = instantAt(2026, 12, 14, 10, 0)
        val clock = Clock.fixed(start, zoneId)
        val tracker = UsageTracker(clock, zoneId)
        val limit = UsageLimitConfig(thresholdMillis = 60_000L, lockoutDurationMillis = 120_000L)

        val afterFirst = tracker.recordElapsed(emptyMap(), groupId = 5L, elapsedMillis = 45_000L, usageLimit = limit)
        assertEquals(45_000L, afterFirst[5L]?.accumulatedMillis)
        assertEquals(null, afterFirst[5L]?.lockoutUntil)

        val afterSecond = tracker.recordElapsed(afterFirst, groupId = 5L, elapsedMillis = 20_000L, usageLimit = limit)
        assertEquals(0L, afterSecond[5L]?.accumulatedMillis)
        assertEquals(start.plusMillis(120_000L), afterSecond[5L]?.lockoutUntil)
    }

    @Test
    fun `domain validator rejects overlapping schedule windows`() {
        val p1 = PolicyRule(
            id = 1L,
            groupId = 1L,
            daysBitmask = ScheduleDays.maskOf(DayOfWeek.TUESDAY),
            startMinute = 9 * 60,
            endMinute = 12 * 60,
            hardBlock = true
        )
        val p2 = PolicyRule(
            id = 2L,
            groupId = 1L,
            daysBitmask = ScheduleDays.maskOf(DayOfWeek.TUESDAY),
            startMinute = 11 * 60,
            endMinute = 14 * 60,
            hardBlock = true
        )

        val result = DomainValidator.validateNonOverlappingSchedules(listOf(p1, p2))
        assertTrue(result.isFailure)
    }
}
