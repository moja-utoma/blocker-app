package com.whatever.blocker.engine

import java.time.Duration
import java.time.Instant

/**
 * Suppresses repeated identical block actions while the same target stays in the foreground.
 * Not thread-safe: use from the single pipeline coroutine only.
 */
class BlockActionDebouncer(private val cooldown: Duration = Duration.ofMillis(1_000)) {
    private var lastKey: Any? = null
    private var lastAt: Instant? = null

    fun shouldAct(key: Any, now: Instant): Boolean {
        val at = lastAt
        // A clock that moved backwards (now < at) never suppresses
        if (key == lastKey && at != null && !now.isBefore(at) && now.isBefore(at.plus(cooldown))) {
            return false
        }
        lastKey = key
        lastAt = now
        return true
    }

    fun reset() {
        lastKey = null
        lastAt = null
    }
}