package com.whatever.blocker.engine

import java.time.Instant
import java.time.ZoneId

data class ActiveBlock(val group: RuleGroup, val policy: PolicyRule)

/** Enabled groups whose currently active policy is a hard block. */
fun List<RuleGroup>.activeBlocks(now: Instant, zoneId: ZoneId): List<ActiveBlock> {
    val resolver = PolicyResolver(zoneId)
    return filter { it.enabled }.mapNotNull { group ->
        val policy = resolver.resolveActivePolicy(group, now)
        if (policy != null && policy.hardBlock) ActiveBlock(group, policy) else null
    }
}