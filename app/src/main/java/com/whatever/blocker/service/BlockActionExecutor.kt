package com.whatever.blocker.service

import com.whatever.blocker.engine.Decision
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

interface BlockActionExecutor {
    suspend fun block(decision: Decision.HardBlock)
    suspend fun clear()
}

/** Runs UI and accessibility actions on the main thread. */
/** Runs UI actions on the main thread. Leaving the overlay is the user's choice (see OverlayController). */
class AccessibilityBlockActionExecutor(
    private val overlay: OverlayController
) : BlockActionExecutor {

    override suspend fun block(decision: Decision.HardBlock) {
        withContext(Dispatchers.Main.immediate) {
            overlay.show(
                title = "Blocked",
                message = decision.reason ?: "This app is blocked right now."
            )
        }
    }

    override suspend fun clear() {
        withContext(Dispatchers.Main.immediate) { overlay.hide() }
    }
}