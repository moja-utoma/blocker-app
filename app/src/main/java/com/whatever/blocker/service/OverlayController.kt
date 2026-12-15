package com.whatever.blocker.service

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class OverlayController(
    private val context: Context,
    private val onGoHome: () -> Unit
) {
    private val windowManager = context.getSystemService(WindowManager::class.java)
    private var root: View? = null
    private var titleView: TextView? = null
    private var messageView: TextView? = null

    val isShowing: Boolean get() = root != null

    /** Main thread only. */
    fun show(title: String, message: String) {
        if (root != null) {
            titleView?.text = title
            messageView?.text = message
            return
        }
        val view = buildView(title, message)
        val params = WindowManager.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY, // no extra permission needed
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.OPAQUE
        )
        try {
            windowManager.addView(view, params)
            root = view
            view.requestFocus()
        } catch (_: RuntimeException) {
            // Leave root null so the next evaluation retries
            titleView = null
            messageView = null
        }
    }

    /** Main thread only. Safe to call when nothing is showing. */
    fun hide() {
        val view = root ?: return
        try {
            windowManager.removeView(view)
        } catch (_: IllegalArgumentException) {
            // Already detached
        }
        root = null
        titleView = null
        messageView = null
    }

    private fun buildView(title: String, message: String): View {
        val pad = dp(32)
        val container = OverlayRoot(context, onGoHome).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.rgb(18, 18, 18))
            setPadding(pad, pad, pad, pad)
            isClickable = true
            isFocusable = true
            isFocusableInTouchMode = true
        }
        titleView = TextView(context).apply {
            text = title
            textSize = 28f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }
        messageView = TextView(context).apply {
            text = message
            textSize = 16f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
            setPadding(0, dp(12), 0, dp(24))
        }
        val button = Button(context).apply {
            text = "Go home"
            setOnClickListener { onGoHome() }
        }
        container.addView(titleView)
        container.addView(messageView)
        container.addView(button)
        return container
    }

    private fun dp(value: Int): Int = (value * context.resources.displayMetrics.density).toInt()

    /** Routes Back to "go home" so the overlay can't be dismissed back into the blocked app. */
    private class OverlayRoot(
        context: Context,
        private val onBack: () -> Unit
    ) : LinearLayout(context) {
        override fun dispatchKeyEvent(event: KeyEvent): Boolean {
            if (event.keyCode == KeyEvent.KEYCODE_BACK) {
                if (event.action == KeyEvent.ACTION_UP) onBack()
                return true
            }
            return super.dispatchKeyEvent(event)
        }
    }
}