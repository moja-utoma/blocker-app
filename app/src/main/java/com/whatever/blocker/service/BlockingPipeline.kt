package com.whatever.blocker.service

import com.whatever.blocker.engine.BlockActionDebouncer
import com.whatever.blocker.engine.Decision
import com.whatever.blocker.engine.EngineState
import com.whatever.blocker.engine.EvaluationTarget
import com.whatever.blocker.engine.RuleEvaluationEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import java.time.Clock

/**
 * Single serialized evaluation loop: every foreground change, rule change and periodic tick
 * goes through [handle] one at a time, so there are no races between events and timers.
 */
class BlockingPipeline(
    private val foreground: StateFlow<ForegroundEvent?>,
    private val engineState: StateFlow<EngineState?>,
    private val engine: RuleEvaluationEngine,
    private val executor: BlockActionExecutor,
    private val debouncer: BlockActionDebouncer = BlockActionDebouncer(),
    private val clock: Clock = Clock.systemUTC(),
    private val tickMillis: Long = 10_000L
) {
    private var lastPackage: String? = null

    fun run(scope: CoroutineScope): Job = scope.launch {
        val ticker = flow {
            while (true) {
                emit(Unit)
                delay(tickMillis)
            }
        }
        combine(foreground, engineState, ticker) { fg, state, _ -> fg to state }
            .collect { (fg, state) -> handle(fg, state) }
    }

    private suspend fun handle(fg: ForegroundEvent?, state: EngineState?) {
        // Fail open: with no foreground info or no rules loaded yet, never block
        if (fg == null || state == null) {
            lastPackage = null
            debouncer.reset()
            executor.clear()
            return
        }
        // A new foreground app starts a fresh debounce window (so re-opening a blocked app re-blocks)
        if (fg.packageName != lastPackage) {
            lastPackage = fg.packageName
            debouncer.reset()
        }

        val now = clock.instant()
        val decision = engine.evaluate(EvaluationTarget.App(fg.packageName), now, state)

        when (decision) {
            is Decision.HardBlock -> {
                if (debouncer.shouldAct(fg.packageName to decision::class, now)) {
                    executor.block(decision)
                }
            }
            // UsageLockout and Mindfulness arrive in Phases 5 and 4; until then they allow
            Decision.Allow,
            is Decision.AllowWithPass,
            is Decision.Paused,
            is Decision.UsageLockout,
            is Decision.Mindfulness -> executor.clear()
        }
    }
}