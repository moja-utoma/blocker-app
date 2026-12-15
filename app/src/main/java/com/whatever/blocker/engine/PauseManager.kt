package com.whatever.blocker.engine

import java.time.Instant

class PauseManager {
    fun activePauses(pauses: List<ActivePause>, now: Instant): List<ActivePause> =
        pauses.filter { now.isBefore(it.expiresAt) }

    fun matchingPause(
        pauses: List<ActivePause>,
        groupId: Long?,
        policyId: Long?,
        now: Instant
    ): ActivePause? = activePauses(pauses, now)
        .filter { pause ->
            when (pause.scope) {
                PauseScope.ALL -> true
                PauseScope.GROUP -> groupId != null && pause.groupId == groupId
                PauseScope.POLICY -> policyId != null && pause.policyId == policyId
            }
        }
        .maxByOrNull { it.expiresAt }
}