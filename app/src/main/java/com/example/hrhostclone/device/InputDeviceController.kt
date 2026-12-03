package com.example.hrhostclone.device

import com.example.hrhostclone.core.model.InputBackend
import kotlinx.coroutines.flow.StateFlow

data class InputDeviceState(
    val connected: Boolean = false,
    val status: String = "未连接",
    val buttonMask: Int = 0,
    val rawButtonMask: Int = 0,
    val debugInfo: String = "",
)

data class DeviceCommandResult(
    val success: Boolean,
    val message: String = "",
)

interface InputDeviceController {
    val backend: InputBackend
    val state: StateFlow<InputDeviceState>
    suspend fun sendMove(dx: Int, dy: Int): DeviceCommandResult
    suspend fun sendButton(mask: Int, pressed: Boolean): DeviceCommandResult
    fun disconnect(reason: String = "已断开")
}

interface InputControllerFactory {
    fun controllerFor(backend: InputBackend): InputDeviceController
}
