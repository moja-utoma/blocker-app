package com.whatever.blocker.engine

import java.time.Instant

data class ActivePass(
    val groupId: Long,
    val policyId: Long,
    val grantedAt: Instant,
    val expiresAt: Instant
)
