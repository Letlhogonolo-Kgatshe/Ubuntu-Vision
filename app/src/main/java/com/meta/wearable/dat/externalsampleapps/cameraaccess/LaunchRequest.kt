package com.meta.wearable.dat.externalsampleapps.cameraaccess

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * "Start the assistant now" from outside the app (Quick Settings tile, launcher shortcut).
 * MainActivity sets it; the stream screen starts a session and clears it.
 */
object LaunchRequest {
    const val ACTION_START_ASSISTANT = "com.openvision.action.START_ASSISTANT"

    private val _startAssistant = MutableStateFlow(false)
    val startAssistant: StateFlow<Boolean> = _startAssistant.asStateFlow()

    fun request() { _startAssistant.value = true }
    fun consume(): Boolean = _startAssistant.value.also { _startAssistant.value = false }
}
