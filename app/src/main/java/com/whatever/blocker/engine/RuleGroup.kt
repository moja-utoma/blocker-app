package com.whatever.blocker.engine

data class RuleGroup(
    val id: Long,
    val name: String,
    val enabled: Boolean,
    val mode: GroupMode,
    val members: List<GroupMember>,
    val policies: List<PolicyRule>
)
