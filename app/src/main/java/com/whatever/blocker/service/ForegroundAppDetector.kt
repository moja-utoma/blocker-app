package com.whatever.blocker.service

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityWindowInfo
import android.view.inputmethod.InputMethodManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update

data class ForegroundEvent(
    val packageName: String,
    val className: String?,
    val timestamp: Long
)

/**
 * Converts noisy accessibility window events into a debounced stream of real foreground app changes.
 * Filters out:
 * - Self package (blocker app & its TYPE_ACCESSIBILITY_OVERLAY windows)
 * - System UI (status bar, notification shade, volume slider, power menu)
 * - Active & enabled Input Method Editors (soft keyboards)
 * - Default Home Launcher (optional: kept or filtered based on self-protection rules;
 *   here we emit launcher changes only if configured, or filter launcher + system overlays cleanly).
 */
@OptIn(FlowPreview::class)
class ForegroundAppDetector(
    private val context: Context,
    scope: CoroutineScope,
    debounceMs: Long = 150L,
    private val maxDebugHistory: Int = 100
) {
    private val ownPackageName: String = context.packageName

    private val rawCandidates = MutableSharedFlow<ForegroundEvent>(extraBufferCapacity = 64)

    private val _currentForeground = MutableStateFlow<ForegroundEvent?>(null)
    val currentForeground: StateFlow<ForegroundEvent?> = _currentForeground.asStateFlow()

    private val _foregroundEvents = MutableSharedFlow<ForegroundEvent>(replay = 1, extraBufferCapacity = 32)
    val foregroundEvents: SharedFlow<ForegroundEvent> = _foregroundEvents.asSharedFlow()

    // Dev-only in-memory ring buffer for live inspection
    private val _debugLog = MutableStateFlow<List<ForegroundEvent>>(emptyList())
    val debugLog: StateFlow<List<ForegroundEvent>> = _debugLog.asStateFlow()

    init {
        rawCandidates
            .debounce(debounceMs)
            .distinctUntilChanged { old, new ->
                old.packageName == new.packageName && old.className == new.className
            }
            .onEach { event ->
                _currentForeground.value = event
                _foregroundEvents.tryEmit(event)
                _debugLog.update { current ->
                    (listOf(event) + current).take(maxDebugHistory)
                }
            }
            .launchIn(scope)
    }

    /**
     * Entry point called from BlockerAccessibilityService.onAccessibilityEvent.
     * Phase 1 strictly ignores TYPE_WINDOW_CONTENT_CHANGED so noisy view updates never churn.
     */
    fun onAccessibilityEvent(
        event: AccessibilityEvent,
        activeWindows: List<AccessibilityWindowInfo> = emptyList()
    ) {
        when (event.eventType) {
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> {
                val pkg = event.packageName?.toString() ?: return
                if (event.isFullScreen || !isTransientPopup(event)) {
                    submitCandidate(
                        packageName = pkg,
                        className = event.className?.toString(),
                        timestamp = System.currentTimeMillis()
                    )
                }
            }

            AccessibilityEvent.TYPE_WINDOWS_CHANGED -> {
                // Find the topmost active application window (excludes IME, SystemUI, Accessibility overlays)
                val topAppWindow = activeWindows
                    .filter { it.type == AccessibilityWindowInfo.TYPE_APPLICATION }
                    .maxByOrNull { it.layer }

                val pkg = topAppWindow?.root?.packageName?.toString() ?: return
                submitCandidate(
                    packageName = pkg,
                    className = null,
                    timestamp = System.currentTimeMillis()
                )
            }

            AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED -> {
                // Intentionally ignored in Phase 1 (reserved for debounced browser URL extraction later)
                return
            }
        }
    }

    fun clearDebugLog() {
        _debugLog.value = emptyList()
    }

    private fun submitCandidate(packageName: String, className: String?, timestamp: Long) {
        if (shouldIgnorePackage(packageName)) return
        rawCandidates.tryEmit(
            ForegroundEvent(
                packageName = packageName,
                className = className,
                timestamp = timestamp
            )
        )
    }

    private fun shouldIgnorePackage(pkg: String): Boolean {
        if (pkg.isBlank()) return true
        // 1. Self-protection & our own TYPE_ACCESSIBILITY_OVERLAY
        if (pkg == ownPackageName) return true
        // 2. System UI overlays (notification shade, quick settings, volume HUD, screenshot UI)
        if (pkg == "com.android.systemui") return true
        // 3. Soft keyboards / IMEs
        if (isInputMethodPackage(pkg)) return true
        return false
    }

    private fun isInputMethodPackage(pkg: String): Boolean {
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        val enabledImes = imm?.enabledInputMethodList.orEmpty().map { it.packageName }
        if (pkg in enabledImes) return true

        val defaultIme = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.DEFAULT_INPUT_METHOD
        )?.substringBefore('/')
        return pkg == defaultIme
    }

    private fun isTransientPopup(event: AccessibilityEvent): Boolean {
        val cls = event.className?.toString() ?: return false
        return cls.startsWith("android.widget.Toast") ||
                cls.startsWith("android.widget.PopupWindow")
    }

    fun resolveDefaultLauncherPackage(): String? {
        val intent = Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_HOME) }
        val resolveInfo = context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        return resolveInfo?.activityInfo?.packageName
    }
}