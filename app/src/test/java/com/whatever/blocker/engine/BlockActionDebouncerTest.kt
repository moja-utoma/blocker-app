package com.whatever.blocker.engine

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.Instant

class BlockActionDebouncerTest {
    private val t0 = Instant.parse("2026-12-15T10:00:00Z")
    private fun debouncer() = BlockActionDebouncer(Duration.ofMillis(1_000))

    @Test
    fun `first action passes and repeats inside the cooldown are suppressed`() {
        val d = debouncer()
        assertTrue(d.shouldAct("a", t0))
        assertFalse(d.shouldAct("a", t0.plusMillis(500)))
    }

    @Test
    fun `acts again once the cooldown has passed`() {
        val d = debouncer()
        assertTrue(d.shouldAct("a", t0))
        assertTrue(d.shouldAct("a", t0.plusMillis(1_000)))
    }

    @Test
    fun `a different key acts immediately`() {
        val d = debouncer()
        assertTrue(d.shouldAct("a", t0))
        assertTrue(d.shouldAct("b", t0.plusMillis(10)))
    }

    @Test
    fun `reset allows an immediate repeat`() {
        val d = debouncer()
        assertTrue(d.shouldAct("a", t0))
        d.reset()
        assertTrue(d.shouldAct("a", t0.plusMillis(10)))
    }

    @Test
    fun `a clock that moved backwards does not suppress`() {
        val d = debouncer()
        assertTrue(d.shouldAct("a", t0))
        assertTrue(d.shouldAct("a", t0.minusSeconds(30)))
    }
}