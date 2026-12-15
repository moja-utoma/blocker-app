package com.whatever.blocker.engine

data class GroupMember(
    val groupId: Long,
    val type: TargetType,
    val target: String
)
