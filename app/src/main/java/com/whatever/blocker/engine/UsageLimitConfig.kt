package com.whatever.blocker.engine

data class UsageLimitConfig(
    val thresholdMillis: Long,
    val lockoutDurationMillis: Long
)
