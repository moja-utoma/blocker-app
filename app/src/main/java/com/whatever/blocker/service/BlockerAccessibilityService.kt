package com.whatever.blocker.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import com.whatever.blocker.BlockerApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel

class BlockerAccessibilityService : AccessibilityService() {

    private val appContainer by lazy {
        (application as BlockerApplication).container
    }

    private var pipelineScope: CoroutineScope? = null
    private var overlayController: OverlayController? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        appContainer.serviceStateHolder.onConnected()
        startBlocking()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return

        // Fast-path filter: ignore noisy content changes before touching windows or detectors
        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED) {
            return
        }

        val currentWindows = try {
            windows.orEmpty()
        } catch (_: Exception) {
            emptyList()
        }

        appContainer.foregroundAppDetector.onAccessibilityEvent(
            event = event,
            activeWindows = currentWindows
        )
    }

    override fun onInterrupt() {
        // Required override; service remains bound unless unbound/destroyed
    }

    override fun onUnbind(intent: Intent?): Boolean {
        handleDisconnect()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        handleDisconnect()
        super.onDestroy()
    }

    private fun startBlocking() {
        stopBlocking() // rebind after a crash must not leave a second pipeline running

        val goHome = { performGlobalAction(GLOBAL_ACTION_HOME) }
        val overlay = OverlayController(this) { performGlobalAction(GLOBAL_ACTION_HOME) }
        overlay.onShowingChanged = { appContainer.foregroundAppDetector.overlayShowing = it }
        val pipeline = BlockingPipeline(
            foreground = appContainer.foregroundAppDetector.currentForeground,
            engineState = appContainer.engineState,
            engine = appContainer.ruleEngine,
            executor = AccessibilityBlockActionExecutor(overlay)
        )
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        pipeline.run(scope)

        overlayController = overlay
        pipelineScope = scope
    }

    private fun stopBlocking() {
        pipelineScope?.cancel()
        pipelineScope = null
        overlayController?.hide() // service callbacks run on the main thread
        overlayController = null
        appContainer.foregroundAppDetector.overlayShowing = false
    }

    private fun handleDisconnect() {
        stopBlocking()
        appContainer.serviceStateHolder.onDisconnected()
        appContainer.foregroundAppDetector.reset()
    }
}