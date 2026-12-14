package com.whatever.blocker.engine

import java.time.Instant

data class ActivePause(
    val id: Long,
    val scope: PauseScope,
    val groupId: Long? = null,
    val policyId: Long? = null,
    val startedAt: Instant,
    val expiresAt: Instant,
    val kind: PauseKind
)
