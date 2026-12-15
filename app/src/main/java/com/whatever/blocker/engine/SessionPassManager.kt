package com.whatever.blocker.engine

import java.time.Clock
import java.time.Instant

class SessionPassManager(private val clock: Clock) {
    fun grant(
        passes: Map<Long, ActivePass>,
        groupId: Long,
        policyId: Long,
        passMinutes: Int
    ): Map<Long, ActivePass> {
        if (passMinutes <= 0) return passes
        val now = clock.instant()
        val pass = ActivePass(
            groupId = groupId,
            policyId = policyId,
            grantedAt = now,
            expiresAt = now.plusSeconds(passMinutes.toLong() * 60L)
        )
        return passes + (groupId to pass)
    }

    fun activePass(
        passes: Map<Long, ActivePass>,
        groupId: Long,
        policyId: Long,
        now: Instant = clock.instant()
    ): ActivePass? {
        val pass = passes[groupId] ?: return null
        return if (pass.policyId == policyId && now.isBefore(pass.expiresAt)) pass else null
    }

    fun pruneExpired(
        passes: Map<Long, ActivePass>,
        now: Instant = clock.instant()
    ): Map<Long, ActivePass> = passes.filterValues { now.isBefore(it.expiresAt) }
}
