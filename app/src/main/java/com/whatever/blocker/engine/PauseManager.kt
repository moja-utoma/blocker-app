package com.whatever.blocker.engine

import java.time.Clock
import java.time.Instant

class PauseManager(private val clock: Clock) {
    fun activePauses(pauses: List<ActivePause>, now: Instant = clock.instant()): List<ActivePause> =
        pauses.filter { now.isBefore(it.expiresAt) }

    fun matchingPause(
        pauses: List<ActivePause>,
        groupId: Long?,
        policyId: Long?,
        now: Instant = clock.instant()
    ): ActivePause? {
        return activePauses(pauses, now).firstOrNull { pause ->
            when (pause.scope) {
                PauseScope.ALL -> true
                PauseScope.GROUP -> groupId != null && pause.groupId == groupId
                PauseScope.POLICY -> policyId != null && pause.policyId == policyId
            }
        }
    }
}
