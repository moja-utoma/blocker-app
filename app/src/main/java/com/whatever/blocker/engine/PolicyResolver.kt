package com.whatever.blocker.engine

import com.whatever.blocker.util.ScheduleWindowMatcher
import java.time.Instant
import java.time.ZoneId

class PolicyResolver(private val zoneId: ZoneId) {
    fun resolveActivePolicy(group: RuleGroup, now: Instant): PolicyRule? {
        return when (group.mode) {
            GroupMode.SINGLE -> group.policies.firstOrNull()
            GroupMode.SCHEDULED -> group.policies.firstOrNull { policy ->
                ScheduleWindowMatcher.matches(
                    daysBitmask = policy.daysBitmask,
                    startMinute = policy.startMinute,
                    endMinute = policy.endMinute,
                    instant = now,
                    zoneId = zoneId
                )
            }
        }
    }
}
