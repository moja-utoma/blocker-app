package com.whatever.blocker.service

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface ServiceState {
    data object Disconnected : ServiceState
    data class Connected(val connectedAtMillis: Long) : ServiceState
}

/**
 * Process-wide holder for AccessibilityService lifecycle state.
 * Holds NO reference to the Service instance itself.
 */
class ServiceStateHolder {
    private val _state = MutableStateFlow<ServiceState>(ServiceState.Disconnected)
    val state: StateFlow<ServiceState> = _state.asStateFlow()

    val isConnected: Boolean
        get() = _state.value is ServiceState.Connected

    fun onConnected(nowMillis: Long = System.currentTimeMillis()) {
        _state.value = ServiceState.Connected(connectedAtMillis = nowMillis)
    }

    fun onDisconnected() {
        _state.value = ServiceState.Disconnected
    }
}