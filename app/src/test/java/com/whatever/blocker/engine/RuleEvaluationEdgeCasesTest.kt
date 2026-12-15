package com.whatever.blocker.engine

import com.whatever.blocker.data.DomainValidator
import com.whatever.blocker.util.ScheduleDays
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

class RuleEvaluationEdgeCasesTest {
    private val zone = ZoneId.of("Europe/Kyiv")
    private val engine = RuleEvaluationEngine(zone)
    private val now: Instant = ZonedDateTime.of(2026, 12, 14, 12, 0, 0, 0, zone).toInstant() // Monday
    private val app = EvaluationTarget.App("com.app")
    private val gate = MindfulnessConfig(
        id = 1L, mode = MindfulnessMode.TEXT_ONLY, prompts = listOf("Why?"), passMinutes = 10
    )

    private fun group(policy: PolicyRule, enabled: Boolean = true, mode: GroupMode = GroupMode.SINGLE) =
        RuleGroup(1L, "G", enabled, mode, listOf(GroupMember(1L, TargetType.APP, "com.app")), listOf(policy))

    private fun state(
        group: RuleGroup,
        pauses: List<ActivePause> = emptyList(),
        usage: Map<Long, GroupUsage> = emptyMap(),
        passes: Map<Long, ActivePass> = emptyMap()
    ) = EngineState(listOf(group), pauses, usage, passes, emptySet())

    private val gatedPolicy = PolicyRule(id = 10L, groupId = 1L, mindfulness = gate)

    @Test
    fun `lockout ending exactly now no longer blocks and falls through to the gate`() {
        val s = state(group(gatedPolicy), usage = mapOf(1L to GroupUsage(1L, 0L, now)))
        assertTrue(engine.evaluate(app, now, s) is Decision.Mindfulness)
    }

    @Test
    fun `pass expiring exactly now re-gates`() {
        val s = state(group(gatedPolicy), passes = mapOf(1L to ActivePass(groupId = 1L, policyId = 10L, grantedAt = now.minusSeconds(600), expiresAt = now)))
        assertTrue(engine.evaluate(app, now, s) is Decision.Mindfulness)
    }

    @Test
    fun `active pass skips the gate`() {
        val until = now.plusSeconds(300)
        val s = state(group(gatedPolicy), passes = mapOf(1L to ActivePass(groupId = 1L, policyId = 10L, grantedAt = now, expiresAt = until)))
        assertEquals(Decision.AllowWithPass(1L, until), engine.evaluate(app, now, s))
    }

    @Test
    fun `pause expiring exactly now no longer applies`() {
        val hard = PolicyRule(id = 10L, groupId = 1L, hardBlock = true)
        val pause = ActivePause(1L, PauseScope.ALL, null, null, now.minusSeconds(60), now, PauseKind.NORMAL)
        assertTrue(engine.evaluate(app, now, state(group(hard), pauses = listOf(pause))) is Decision.HardBlock)
    }

    @Test
    fun `policy scoped pause only affects that policy`() {
        val hard = PolicyRule(id = 10L, groupId = 1L, hardBlock = true)
        fun pauseFor(policyId: Long) = ActivePause(
            1L, PauseScope.POLICY, null, policyId, now.minusSeconds(60), now.plusSeconds(60), PauseKind.NORMAL
        )
        assertTrue(engine.evaluate(app, now, state(group(hard), pauses = listOf(pauseFor(99L)))) is Decision.HardBlock)
        assertTrue(engine.evaluate(app, now, state(group(hard), pauses = listOf(pauseFor(10L)))) is Decision.Paused)
    }

    @Test
    fun `disabled group allows`() {
        val hard = PolicyRule(id = 10L, groupId = 1L, hardBlock = true)
        assertEquals(Decision.Allow, engine.evaluate(app, now, state(group(hard, enabled = false))))
    }

    @Test
    fun `outside every window allows`() {
        val monMorning = PolicyRule(
            id = 10L, groupId = 1L,
            daysBitmask = ScheduleDays.maskOf(DayOfWeek.MONDAY),
            startMinute = 9 * 60, endMinute = 10 * 60, hardBlock = true
        )
        assertEquals(Decision.Allow, engine.evaluate(app, now, state(group(monMorning, mode = GroupMode.SCHEDULED))))
    }

    @Test
    fun `window is correct on the spring-forward day`() {
        // Kyiv clocks jump 03:00 -> 04:00 on Sunday 2026-03-29
        val p = PolicyRule(
            id = 10L, groupId = 1L,
            daysBitmask = ScheduleDays.maskOf(DayOfWeek.SUNDAY),
            startMinute = 3 * 60 + 30, endMinute = 5 * 60, hardBlock = true
        )
        val s = state(group(p, mode = GroupMode.SCHEDULED))
        fun at(h: Int, m: Int) = ZonedDateTime.of(2026, 3, 29, h, m, 0, 0, zone).toInstant()
        assertEquals(Decision.Allow, engine.evaluate(app, at(2, 59), s))
        assertTrue(engine.evaluate(app, at(4, 0), s) is Decision.HardBlock)
        assertEquals(Decision.Allow, engine.evaluate(app, at(5, 0), s))
    }

    @Test
    fun `usage after an expired lockout starts from zero`() {
        val tracker = UsageTracker(Clock.fixed(now, zone), zone)
        val limit = UsageLimitConfig(60_000L, 120_000L)
        val before = mapOf(5L to GroupUsage(5L, 50_000L, now)) // lockout ended exactly now
        val after = tracker.recordElapsed(before, 5L, 10_000L, limit)
        assertEquals(10_000L, after[5L]?.accumulatedMillis)
        assertNull(after[5L]?.lockoutUntil)
    }

    @Test
    fun `usage is not counted during an active lockout`() {
        val tracker = UsageTracker(Clock.fixed(now, zone), zone)
        val locked = mapOf(5L to GroupUsage(5L, 0L, now.plusSeconds(60)))
        assertEquals(locked, tracker.recordElapsed(locked, 5L, 10_000L, UsageLimitConfig(60_000L, 120_000L)))
    }

    @Test
    fun `day rollover resets usage but keeps a running lockout`() {
        val tracker = UsageTracker(Clock.fixed(now, zone), zone)
        val prev = ZonedDateTime.of(2026, 12, 14, 23, 59, 0, 0, zone).toInstant()
        val next = ZonedDateTime.of(2026, 12, 15, 0, 1, 0, 0, zone).toInstant()
        val lockoutEnd = next.plusSeconds(3600)
        val result = tracker.handleDayRollover(mapOf(5L to GroupUsage(5L, 40_000L, lockoutEnd)), prev, next)
        assertEquals(0L, result[5L]?.accumulatedMillis)
        assertEquals(lockoutEnd, result[5L]?.lockoutUntil)
    }

    @Test
    fun `overlap check handles overnight windows`() {
        fun policy(id: Long, day: DayOfWeek, startH: Int, endH: Int) = PolicyRule(
            id = id, groupId = 1L, daysBitmask = ScheduleDays.maskOf(day),
            startMinute = startH * 60, endMinute = endH * 60, hardBlock = true
        )
        val monNight = policy(1L, DayOfWeek.MONDAY, 22, 6) // Mon 22:00 -> Tue 06:00
        assertTrue(DomainValidator.validateNonOverlappingSchedules(
            listOf(monNight, policy(2L, DayOfWeek.TUESDAY, 5, 7))).isFailure)
        assertTrue(DomainValidator.validateNonOverlappingSchedules(
            listOf(monNight, policy(3L, DayOfWeek.TUESDAY, 6, 8))).isSuccess)
    }

    @Test
    fun `all-scope pause does not affect an app in no group`() {
        val hard = PolicyRule(id = 10L, groupId = 1L, hardBlock = true)
        val pause = ActivePause(1L, PauseScope.ALL, null, null, now.minusSeconds(60), now.plusSeconds(60), PauseKind.NORMAL)
        val decision = engine.evaluate(EvaluationTarget.App("com.not.in.a.group"), now, state(group(hard), pauses = listOf(pause)))
        assertEquals(Decision.Allow, decision)
    }
}