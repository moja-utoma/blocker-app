package com.whatever.blocker.engine

import java.time.Clock
import java.time.Instant
import java.time.ZoneId

class UsageTracker(
    private val clock: Clock,
    private val zoneId: ZoneId
) {
    fun recordElapsed(
        usageByGroup: Map<Long, GroupUsage>,
        groupId: Long,
        elapsedMillis: Long,
        usageLimit: UsageLimitConfig?,
        isPaused: Boolean = false
    ): Map<Long, GroupUsage> {
        if (elapsedMillis <= 0L || isPaused) return usageByGroup
        val now = clock.instant()
        val current = usageByGroup[groupId] ?: GroupUsage(
            groupId = groupId,
            accumulatedMillis = 0L,
            lockoutUntil = null
        )

        // Active lockout: do not accumulate while locked
        if (current.lockoutUntil != null && now.isBefore(current.lockoutUntil)) {
            return usageByGroup
        }

        // Lockout just completed: reset accumulated usage before adding new elapsed time
        val baseMillis = if (current.lockoutUntil != null && !now.isBefore(current.lockoutUntil)) {
            0L
        } else {
            current.accumulatedMillis
        }

        val nextAccumulated = baseMillis + elapsedMillis
        val triggeredLockout = if (usageLimit != null && nextAccumulated >= usageLimit.thresholdMillis) {
            now.plusMillis(usageLimit.lockoutDurationMillis)
        } else {
            null
        }

        return usageByGroup + (
            groupId to GroupUsage(
                groupId = groupId,
                accumulatedMillis = if (triggeredLockout != null) 0L else nextAccumulated,
                lockoutUntil = triggeredLockout
            )
        )
    }

    fun handleDayRollover(
        usageByGroup: Map<Long, GroupUsage>,
        previousInstant: Instant,
        now: Instant = clock.instant()
    ): Map<Long, GroupUsage> {
        val prevDay = previousInstant.atZone(zoneId).toLocalDate()
        val currDay = now.atZone(zoneId).toLocalDate()
        if (!currDay.isAfter(prevDay)) return usageByGroup

        return usageByGroup.mapValues { (_, usage) ->
            val stillLocked = usage.lockoutUntil != null && now.isBefore(usage.lockoutUntil)
            usage.copy(
                accumulatedMillis = 0L,
                lockoutUntil = if (stillLocked) usage.lockoutUntil else null
            )
        }
    }
}
