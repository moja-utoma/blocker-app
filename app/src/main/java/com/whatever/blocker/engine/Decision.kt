package com.whatever.blocker.engine

import java.time.Instant

sealed interface Decision {
    data object Allow : Decision
    data class Paused(val until: Instant) : Decision
    data class HardBlock(val groupId: Long, val policyId: Long, val reason: String?) : Decision
    data class UsageLockout(val groupId: Long, val until: Instant) : Decision
    data class AllowWithPass(val groupId: Long, val expiresAt: Instant) : Decision
    data class Mindfulness(val groupId: Long, val policyId: Long, val config: MindfulnessConfig) : Decision
}
