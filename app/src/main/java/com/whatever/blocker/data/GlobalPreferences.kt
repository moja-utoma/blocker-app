package com.whatever.blocker.data

data class GlobalPreferences(
    val defaultMindfulnessTimerSeconds: Int = 15,
    val defaultPassMinutes: Int = 0,
    val defaultMinReasonLength: Int = 15,
    val foregroundDebounceMs: Long = 150L,
    val browserContentDebounceMs: Long = 350L,
    val normalPauseDelaySeconds: Int = 10,
    val emergencyPauseDelaySeconds: Int = 5,
    val emergencyPauseRequiresReason: Boolean = false,
    val guardSettingsEnabled: Boolean = false
)
