package com.whatever.blocker.engine

data class PolicyRule(
    val id: Long,
    val groupId: Long,
    val daysBitmask: Int? = null,
    val startMinute: Int? = null,
    val endMinute: Int? = null,
    val hardBlock: Boolean = false,
    val hardBlockReason: String? = null,
    val usageLimit: UsageLimitConfig? = null,
    val mindfulness: MindfulnessConfig? = null
)
