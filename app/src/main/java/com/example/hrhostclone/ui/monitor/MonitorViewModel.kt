package com.example.hrhostclone.ui.monitor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.hrhostclone.core.legacy.StreamStats
import com.example.hrhostclone.core.legacy.ModelEntry
import com.example.hrhostclone.data.config.ConfigRepository
import com.example.hrhostclone.data.model.ModelRepository
import android.net.Uri
import com.example.hrhostclone.runtime.control.VisionRuntimeCoordinator
import com.example.hrhostclone.runtime.control.ModelLoadResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

data class MonitorRuntimeUiState(
    val running: Boolean = false,
    val stats: StreamStats = StreamStats(),
    val inferenceLogs: List<String> = emptyList(),
)

@HiltViewModel
class MonitorViewModel @Inject constructor(
    private val coordinator: VisionRuntimeCoordinator,
    private val configRepository: ConfigRepository,
    private val modelRepository: ModelRepository,
) : ViewModel() {
    private val mutableUiState = MutableStateFlow(MonitorRuntimeUiState())
    val uiState: StateFlow<MonitorRuntimeUiState> = mutableUiState.asStateFlow()

    init {
        coordinator.inferenceLogs
            .onEach { logs -> mutableUiState.value = mutableUiState.value.copy(inferenceLogs = logs) }
            .launchIn(viewModelScope)
        viewModelScope.launch {
            while (isActive) {
                mutableUiState.value = mutableUiState.value.copy(stats = coordinator.receiverStats())
                delay(250)
            }
        }
    }

    fun setRunning(running: Boolean) {
        val config = configRepository.load()
        if (running) {
            val port = if (config.network.isUdp) config.network.udpPort else config.network.tcpPort
            coordinator.startReceiver(port, config.network.isUdp)
        } else {
            coordinator.stopReceiver()
        }
        mutableUiState.value = mutableUiState.value.copy(running = running)
    }

    fun loadModel(entry: ModelEntry, threads: Int, enableNnapi: Boolean): ModelLoadResult =
        coordinator.loadModel(entry, threads, enableNnapi)

    fun clearInferenceLogs() = coordinator.clearInferenceLogs()

    fun scanModels(): List<ModelEntry> = modelRepository.scan()

    fun importModel(uri: Uri): String? = modelRepository.import(uri)

    override fun onCleared() {
        coordinator.stopReceiver()
    }
}
