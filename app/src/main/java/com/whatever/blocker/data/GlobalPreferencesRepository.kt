package com.whatever.blocker.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.blockerPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "blocker_global_prefs"
)

class GlobalPreferencesRepository(private val context: Context) {
    private object Keys {
        val DEFAULT_MINDFULNESS_TIMER_SEC = intPreferencesKey("default_mindfulness_timer_sec")
        val DEFAULT_PASS_MINUTES = intPreferencesKey("default_pass_minutes")
        val DEFAULT_MIN_REASON_LENGTH = intPreferencesKey("default_min_reason_length")
        val FOREGROUND_DEBOUNCE_MS = longPreferencesKey("foreground_debounce_ms")
        val BROWSER_CONTENT_DEBOUNCE_MS = longPreferencesKey("browser_content_debounce_ms")
        val NORMAL_PAUSE_DELAY_SEC = intPreferencesKey("normal_pause_delay_sec")
        val EMERGENCY_PAUSE_DELAY_SEC = intPreferencesKey("emergency_pause_delay_sec")
        val EMERGENCY_PAUSE_REQUIRES_REASON = booleanPreferencesKey("emergency_pause_requires_reason")
        val GUARD_SETTINGS_ENABLED = booleanPreferencesKey("guard_settings_enabled")
    }

    val preferences: Flow<GlobalPreferences> =
        context.blockerPrefsDataStore.data.map { it.toGlobalPreferences() }

//    val preferences: Flow<GlobalPreferences> = context.blockerPrefsDataStore.data.map { prefs ->
//        GlobalPreferences(
//            defaultMindfulnessTimerSeconds = prefs[Keys.DEFAULT_MINDFULNESS_TIMER_SEC] ?: 15,
//            defaultPassMinutes = prefs[Keys.DEFAULT_PASS_MINUTES] ?: 0,
//            defaultMinReasonLength = prefs[Keys.DEFAULT_MIN_REASON_LENGTH] ?: 15,
//            foregroundDebounceMs = prefs[Keys.FOREGROUND_DEBOUNCE_MS] ?: 150L,
//            browserContentDebounceMs = prefs[Keys.BROWSER_CONTENT_DEBOUNCE_MS] ?: 350L,
//            normalPauseDelaySeconds = prefs[Keys.NORMAL_PAUSE_DELAY_SEC] ?: 10,
//            emergencyPauseDelaySeconds = prefs[Keys.EMERGENCY_PAUSE_DELAY_SEC] ?: 5,
//            emergencyPauseRequiresReason = prefs[Keys.EMERGENCY_PAUSE_REQUIRES_REASON] ?: false,
//            guardSettingsEnabled = prefs[Keys.GUARD_SETTINGS_ENABLED] ?: false
//        )
//    }

    suspend fun update(transform: (GlobalPreferences) -> GlobalPreferences) {
        context.blockerPrefsDataStore.edit { prefs ->
            val next = transform(prefs.toGlobalPreferences())
            prefs[Keys.DEFAULT_MINDFULNESS_TIMER_SEC] = next.defaultMindfulnessTimerSeconds
            prefs[Keys.DEFAULT_PASS_MINUTES] = next.defaultPassMinutes
            prefs[Keys.DEFAULT_MIN_REASON_LENGTH] = next.defaultMinReasonLength
            prefs[Keys.FOREGROUND_DEBOUNCE_MS] = next.foregroundDebounceMs
            prefs[Keys.BROWSER_CONTENT_DEBOUNCE_MS] = next.browserContentDebounceMs
            prefs[Keys.NORMAL_PAUSE_DELAY_SEC] = next.normalPauseDelaySeconds
            prefs[Keys.EMERGENCY_PAUSE_DELAY_SEC] = next.emergencyPauseDelaySeconds
            prefs[Keys.EMERGENCY_PAUSE_REQUIRES_REASON] = next.emergencyPauseRequiresReason
            prefs[Keys.GUARD_SETTINGS_ENABLED] = next.guardSettingsEnabled
        }
    }

    private fun Preferences.toGlobalPreferences(): GlobalPreferences {
        val d = GlobalPreferences()
        return GlobalPreferences(
            defaultMindfulnessTimerSeconds = this[Keys.DEFAULT_MINDFULNESS_TIMER_SEC] ?: d.defaultMindfulnessTimerSeconds,
            defaultPassMinutes = this[Keys.DEFAULT_PASS_MINUTES] ?: d.defaultPassMinutes,
            defaultMinReasonLength = this[Keys.DEFAULT_MIN_REASON_LENGTH] ?: d.defaultMinReasonLength,
            foregroundDebounceMs = this[Keys.FOREGROUND_DEBOUNCE_MS] ?: d.foregroundDebounceMs,
            browserContentDebounceMs = this[Keys.BROWSER_CONTENT_DEBOUNCE_MS] ?: d.browserContentDebounceMs,
            normalPauseDelaySeconds = this[Keys.NORMAL_PAUSE_DELAY_SEC] ?: d.normalPauseDelaySeconds,
            emergencyPauseDelaySeconds = this[Keys.EMERGENCY_PAUSE_DELAY_SEC] ?: d.emergencyPauseDelaySeconds,
            emergencyPauseRequiresReason = this[Keys.EMERGENCY_PAUSE_REQUIRES_REASON] ?: d.emergencyPauseRequiresReason,
            guardSettingsEnabled = this[Keys.GUARD_SETTINGS_ENABLED] ?: d.guardSettingsEnabled
        )
    }

//    suspend fun update(transform: (GlobalPreferences) -> GlobalPreferences) {
//        context.blockerPrefsDataStore.edit { prefs ->
//            val current = GlobalPreferences(
//                defaultMindfulnessTimerSeconds = prefs[Keys.DEFAULT_MINDFULNESS_TIMER_SEC] ?: 15,
//                defaultPassMinutes = prefs[Keys.DEFAULT_PASS_MINUTES] ?: 0,
//                defaultMinReasonLength = prefs[Keys.DEFAULT_MIN_REASON_LENGTH] ?: 15,
//                foregroundDebounceMs = prefs[Keys.FOREGROUND_DEBOUNCE_MS] ?: 150L,
//                browserContentDebounceMs = prefs[Keys.BROWSER_CONTENT_DEBOUNCE_MS] ?: 350L,
//                normalPauseDelaySeconds = prefs[Keys.NORMAL_PAUSE_DELAY_SEC] ?: 10,
//                emergencyPauseDelaySeconds = prefs[Keys.EMERGENCY_PAUSE_DELAY_SEC] ?: 5,
//                emergencyPauseRequiresReason = prefs[Keys.EMERGENCY_PAUSE_REQUIRES_REASON] ?: false,
//                guardSettingsEnabled = prefs[Keys.GUARD_SETTINGS_ENABLED] ?: false
//            )
//            val next = transform(current)
//            prefs[Keys.DEFAULT_MINDFULNESS_TIMER_SEC] = next.defaultMindfulnessTimerSeconds
//            prefs[Keys.DEFAULT_PASS_MINUTES] = next.defaultPassMinutes
//            prefs[Keys.DEFAULT_MIN_REASON_LENGTH] = next.defaultMinReasonLength
//            prefs[Keys.FOREGROUND_DEBOUNCE_MS] = next.foregroundDebounceMs
//            prefs[Keys.BROWSER_CONTENT_DEBOUNCE_MS] = next.browserContentDebounceMs
//            prefs[Keys.NORMAL_PAUSE_DELAY_SEC] = next.normalPauseDelaySeconds
//            prefs[Keys.EMERGENCY_PAUSE_DELAY_SEC] = next.emergencyPauseDelaySeconds
//            prefs[Keys.EMERGENCY_PAUSE_REQUIRES_REASON] = next.emergencyPauseRequiresReason
//            prefs[Keys.GUARD_SETTINGS_ENABLED] = next.guardSettingsEnabled
//        }
//    }
}
