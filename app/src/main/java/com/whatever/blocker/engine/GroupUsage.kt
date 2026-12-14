package com.whatever.blocker.engine

import java.time.Instant

data class GroupUsage(
    val groupId: Long,
    val accumulatedMillis: Long,
    val lockoutUntil: Instant?
)
