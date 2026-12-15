package com.whatever.blocker.service

import android.content.Context
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityWindowInfo
import android.view.inputmethod.InputMethodManager
import com.whatever.blocker.BuildConfig
import com.whatever.blocker.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update

data class ForegroundEvent(
    val packageName: String,
    val className: String?,
    val timestamp: Long
)

/** Turns noisy window events into a debounced stream of foreground app changes. */
@OptIn(FlowPreview::class)
class ForegroundAppDetector(
    private val context: Context,
    scope: CoroutineScope,
    debounceMs: Long = 150L,
    private val maxDebugHistory: Int = 100
) {
    @Volatile
    var overlayShowing: Boolean = false

    private val rawCandidates = MutableSharedFlow<ForegroundEvent>(extraBufferCapacity = 64)

    private val _currentForeground = MutableStateFlow<ForegroundEvent?>(null)
    val currentForeground: StateFlow<ForegroundEvent?> = _currentForeground.asStateFlow()

    private val _foregroundEvents =
        MutableSharedFlow<ForegroundEvent>(replay = 1, extraBufferCapacity = 32)
    val foregroundEvents: SharedFlow<ForegroundEvent> = _foregroundEvents.asSharedFlow()

    private val _debugLog = MutableStateFlow<List<ForegroundEvent>>(emptyList())
    val debugLog: StateFlow<List<ForegroundEvent>> = _debugLog.asStateFlow()

    init {
        rawCandidates
            .debounce(debounceMs)
            .filter { !isDuplicate(it) }
            .onEach { event ->
                _currentForeground.value = event
                _foregroundEvents.tryEmit(event)
                if (BuildConfig.DEBUG) {
                    _debugLog.update { (listOf(event) + it).take(maxDebugHistory) }
                }
            }
            .launchIn(scope)
    }

    fun onAccessibilityEvent(
        event: AccessibilityEvent,
        activeWindows: List<AccessibilityWindowInfo> = emptyList()
    ) {
        when (event.eventType) {
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> {
                val pkg = event.packageName?.toString() ?: return
                val className = event.className?.toString()
                val window = activeWindows.firstOrNull { it.id == event.windowId }
                val accept = if (window != null) {
                    // Rejects IME, system UI, our overlay, PiP and unfocused panes
                    isForegroundAppWindow(window)
                } else {
                    // Window not listed yet, so fall back to names
                    isLikelyApp(pkg, className)
                }
                if (accept) submit(pkg, className)
            }

            AccessibilityEvent.TYPE_WINDOWS_CHANGED -> {
                val window = activeWindows.firstOrNull(::isForegroundAppWindow) ?: return
                val pkg = window.root?.packageName?.toString() ?: return
                submit(pkg, null)
            }
        }
    }

    /** Call when the service disconnects. */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun reset() {
        _currentForeground.value = null
        _foregroundEvents.resetReplayCache()
    }

    fun clearDebugLog() {
        _debugLog.value = emptyList()
    }

    private fun submit(packageName: String, className: String?) {
        if (packageName.isBlank()) return
        rawCandidates.tryEmit(
            ForegroundEvent(packageName, className, System.currentTimeMillis())
        )
    }

    private fun isDuplicate(event: ForegroundEvent): Boolean {
        val current = _currentForeground.value ?: return false
        return current.packageName == event.packageName &&
                (event.className == null || event.className == current.className)
    }

    private fun isForegroundAppWindow(window: AccessibilityWindowInfo): Boolean =
        window.type == AccessibilityWindowInfo.TYPE_APPLICATION &&
                (window.isFocused || overlayShowing) &&
                !window.isInPictureInPictureMode

    private fun isLikelyApp(pkg: String, className: String?): Boolean = when {
        pkg == context.packageName -> className == MainActivity::class.java.name
        pkg == "com.android.systemui" -> false
        isInputMethodPackage(pkg) -> false
        className?.startsWith("android.widget.") == true -> false // toasts, popups
        else -> true
    }

    private fun isInputMethodPackage(pkg: String): Boolean {
        val imm = context.getSystemService(InputMethodManager::class.java)
        if (imm?.enabledInputMethodList.orEmpty().any { it.packageName == pkg }) return true
        val defaultIme = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.DEFAULT_INPUT_METHOD
        )?.substringBefore('/')
        return pkg == defaultIme
    }
}