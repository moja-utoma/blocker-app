package com.whatever.blocker.service

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import com.whatever.blocker.BlockerApplication

class BlockerAccessibilityService : AccessibilityService() {

    private val appContainer by lazy {
        (application as BlockerApplication).container
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        appContainer.serviceStateHolder.onConnected()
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

    override fun onUnbind(intent: android.content.Intent?): Boolean {
        handleDisconnect()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        handleDisconnect()
        super.onDestroy()
    }

    private fun handleDisconnect() {
        appContainer.serviceStateHolder.onDisconnected()
        appContainer.foregroundAppDetector.reset()
    }
}