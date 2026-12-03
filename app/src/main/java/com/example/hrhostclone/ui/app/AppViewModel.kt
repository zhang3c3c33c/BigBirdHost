package com.example.hrhostclone.ui.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.hrhostclone.core.legacy.AppLanguage
import com.example.hrhostclone.core.legacy.HotkeyConfig
import com.example.hrhostclone.core.legacy.InputBackend
import com.example.hrhostclone.core.model.AppConfig
import com.example.hrhostclone.core.model.AppLanguage as CoreLanguage
import com.example.hrhostclone.core.model.HotkeyConfig as CoreHotkey
import com.example.hrhostclone.core.model.InputBackend as CoreInputBackend
import com.example.hrhostclone.data.config.ConfigRepository
import com.example.hrhostclone.runtime.control.RuntimeSettingsApplier
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import javax.inject.Inject

data class AppUiState(
    val isUdp: Boolean = true,
    val udpPort: String = "7878",
    val tcpPort: String = "7878",
    val confidence: Float = 0.25f,
    val nms: Float = 0.45f,
    val selectedModel: String = "",
    val onnxNnapiEnabled: Boolean = true,
    val inferenceThreads: Int = 4,
    val receiveFps: Int = 240,
    val dynamicColor: Boolean = false,
    val appLanguage: AppLanguage = AppLanguage.English,
    val aimRangeEnabled: Boolean = true,
    val aimRangePercent: Float = 50f,
    val showLabelTag: Boolean = true,
    val showConfidencePercent: Boolean = true,
    val trackingEnabled: Boolean = true,
    val trackingConfirmThreshold: Int = 20,
    val trackingVanishThreshold: Int = 60,
    val trackingMeasureNoiseR: Float = 25f,
    val trackingVanishHeightRatio: Float = 0.2f,
    val trackingStableBottomThreshold: Float = 10f,
    val trackingEdgeMargin: Float = 20f,
    val xKpInput: String = "0.2000",
    val xKdInput: String = "0.0100",
    val xSmoothInput: String = "0.5000",
    val xDeadzoneInput: String = "0",
    val xMaxOutInput: String = "200",
    val yKpInput: String = "0.1000",
    val yKdInput: String = "0.0100",
    val ySmoothInput: String = "0.2000",
    val yDeadzoneInput: String = "0",
    val yMaxOutInput: String = "50",
    val showPdOverlay: Boolean = true,
    val showDeviceDebug: Boolean = false,
    val enableStuckHoldRecovery: Boolean = false,
    val selectedInputBackend: InputBackend = InputBackend.MakcuUsb,
    val kmboxIp: String = "",
    val kmboxPort: String = "6234",
    val kmboxUuid: String = "",
    val kmboxMonitorPort: String = "6235",
    val hotkeys: List<HotkeyConfig> = List(3) { HotkeyConfig("热键${it + 1}") },
)

@HiltViewModel
class AppViewModel @Inject constructor(
    private val repository: ConfigRepository,
    private val runtimeSettingsApplier: RuntimeSettingsApplier,
) : ViewModel() {
    private val mutableUiState = MutableStateFlow(repository.load().toUiState())
    val uiState: StateFlow<AppUiState> = mutableUiState.asStateFlow()

    init {
        repository.config
            .onEach { config ->
                mutableUiState.value = config.toUiState()
                runtimeSettingsApplier.apply(config)
            }
            .launchIn(viewModelScope)
    }

    fun update(transform: (AppUiState) -> AppUiState) {
        val updated = transform(mutableUiState.value)
        repository.update { updated.toCoreConfig(it.version) }
    }

    fun updateHotkey(index: Int, hotkey: HotkeyConfig) {
        if (index !in mutableUiState.value.hotkeys.indices) return
        update { state ->
            state.copy(hotkeys = state.hotkeys.toMutableList().also { it[index] = hotkey })
        }
    }

    fun importJson(json: String) {
        repository.importJson(json)
    }

    fun exportJson(): String = repository.exportJson()

    private fun AppConfig.toUiState(): AppUiState = AppUiState(
        isUdp = network.isUdp,
        udpPort = network.udpPort.toString(),
        tcpPort = network.tcpPort.toString(),
        confidence = inference.confidence,
        nms = inference.nms,
        selectedModel = inference.selectedModel,
        onnxNnapiEnabled = inference.onnxNnapiEnabled,
        inferenceThreads = inference.inferenceThreads,
        receiveFps = network.receiveFps,
        dynamicColor = appearance.dynamicColor,
        appLanguage = AppLanguage.fromCode(appearance.language.code),
        aimRangeEnabled = aimRange.enabled,
        aimRangePercent = aimRange.percent,
        showLabelTag = appearance.showLabelTag,
        showConfidencePercent = appearance.showConfidencePercent,
        trackingEnabled = tracking.enabled,
        trackingConfirmThreshold = tracking.confirmThreshold,
        trackingVanishThreshold = tracking.vanishThreshold,
        trackingMeasureNoiseR = tracking.measureNoise,
        trackingVanishHeightRatio = tracking.vanishHeightRatio,
        trackingStableBottomThreshold = tracking.stableBottomThreshold,
        trackingEdgeMargin = tracking.edgeMargin,
        xKpInput = format(pd.x.kp, 4),
        xKdInput = format(pd.x.kd, 4),
        xSmoothInput = format(pd.x.smoothing, 4),
        xDeadzoneInput = pd.x.deadzone.toString(),
        xMaxOutInput = pd.x.maxOutput.toString(),
        yKpInput = format(pd.y.kp, 4),
        yKdInput = format(pd.y.kd, 4),
        ySmoothInput = format(pd.y.smoothing, 4),
        yDeadzoneInput = pd.y.deadzone.toString(),
        yMaxOutInput = pd.y.maxOutput.toString(),
        showPdOverlay = diagnostics.showPdOverlay,
        showDeviceDebug = diagnostics.showDeviceDebug,
        enableStuckHoldRecovery = diagnostics.enableStuckHoldRecovery,
        selectedInputBackend = InputBackend.valueOf(input.backend.name),
        kmboxIp = input.kmbox.ip,
        kmboxPort = input.kmbox.port.toString(),
        kmboxUuid = input.kmbox.uuid,
        kmboxMonitorPort = input.kmbox.monitorPort.toString(),
        hotkeys = input.hotkeys.mapIndexed { index, hotkey -> hotkey.toLegacy(index) },
    )

    private fun AppUiState.toCoreConfig(version: String): AppConfig {
        val baseline = repository.load()
        return baseline.copy(
            version = version,
            network = baseline.network.copy(
                isUdp = isUdp,
                udpPort = udpPort.toIntOrNull()?.coerceIn(1, 65535) ?: 7878,
                tcpPort = tcpPort.toIntOrNull()?.coerceIn(1, 65535) ?: 7878,
                receiveFps = receiveFps.coerceIn(30, 240),
            ),
            inference = baseline.inference.copy(
                confidence = confidence.coerceIn(0f, 1f),
                nms = nms.coerceIn(0f, 1f),
                selectedModel = selectedModel,
                onnxNnapiEnabled = onnxNnapiEnabled,
                inferenceThreads = inferenceThreads.coerceAtLeast(1),
            ),
            appearance = baseline.appearance.copy(
                dynamicColor = dynamicColor,
                language = CoreLanguage.fromCode(appLanguage.code),
                showLabelTag = showLabelTag,
                showConfidencePercent = showConfidencePercent,
            ),
            aimRange = baseline.aimRange.copy(enabled = aimRangeEnabled, percent = aimRangePercent.coerceIn(0f, 100f)),
            tracking = baseline.tracking.copy(
                enabled = trackingEnabled,
                confirmThreshold = trackingConfirmThreshold.coerceIn(1, 120),
                vanishThreshold = trackingVanishThreshold.coerceIn(1, 240),
                measureNoise = trackingMeasureNoiseR.coerceIn(0f, 100f),
                vanishHeightRatio = trackingVanishHeightRatio.coerceIn(0f, 1f),
                stableBottomThreshold = trackingStableBottomThreshold.coerceIn(0f, 100f),
                edgeMargin = trackingEdgeMargin.coerceIn(0f, 200f),
            ),
            pd = baseline.pd.copy(
                x = baseline.pd.x.copy(
                    kp = floatValue(xKpInput, 0.2f, 0f, 5f),
                    kd = floatValue(xKdInput, 0.01f, 0f, 5f),
                    smoothing = floatValue(xSmoothInput, 0.5f, 0f, 0.98f),
                    deadzone = intValue(xDeadzoneInput, 0, 0, 200),
                    maxOutput = intValue(xMaxOutInput, 200, 1, 800),
                ),
                y = baseline.pd.y.copy(
                    kp = floatValue(yKpInput, 0.1f, 0f, 5f),
                    kd = floatValue(yKdInput, 0.01f, 0f, 5f),
                    smoothing = floatValue(ySmoothInput, 0.2f, 0f, 0.98f),
                    deadzone = intValue(yDeadzoneInput, 0, 0, 200),
                    maxOutput = intValue(yMaxOutInput, 50, 1, 800),
                ),
            ),
            diagnostics = baseline.diagnostics.copy(
                showPdOverlay = showPdOverlay,
                showDeviceDebug = showDeviceDebug,
                enableStuckHoldRecovery = enableStuckHoldRecovery,
            ),
            input = baseline.input.copy(
                backend = CoreInputBackend.valueOf(selectedInputBackend.name),
                kmbox = baseline.input.kmbox.copy(
                    ip = kmboxIp.trim(),
                    port = kmboxPort.toIntOrNull()?.coerceIn(1, 65535) ?: 6234,
                    uuid = kmboxUuid.trim(),
                    monitorPort = kmboxMonitorPort.toIntOrNull()?.coerceIn(1, 65535) ?: 6235,
                ),
                hotkeys = hotkeys.mapIndexed { index, hotkey -> hotkey.toCore(index) },
            ),
        )
    }

    private fun CoreHotkey.toLegacy(index: Int): HotkeyConfig = HotkeyConfig(
        name = "热键${index + 1}", enabled = enabled, trigger = trigger, autoAim = autoAim,
        aimMode = aimMode, aimByCategory = aimByCategory, enabledCategories = enabledCategories,
        categoryPriorityEnabled = categoryPriorityEnabled, categoryOrder = categoryOrder, yOffset = yOffset,
        autoFire = autoFire, fireRangePx = fireRangePx, initialDelayMs = initialDelayMs, minClick = minClick,
        maxClick = maxClick, minIntervalMs = minIntervalMs, maxIntervalMs = maxIntervalMs,
        burstIntervalMs = burstIntervalMs, sensitivity = sensitivity,
    )

    private fun HotkeyConfig.toCore(index: Int): CoreHotkey = CoreHotkey(
        name = "热键${index + 1}", enabled = enabled, trigger = trigger, autoAim = autoAim,
        aimMode = aimMode, aimByCategory = aimByCategory, enabledCategories = enabledCategories,
        categoryPriorityEnabled = categoryPriorityEnabled, categoryOrder = categoryOrder, yOffset = yOffset,
        autoFire = autoFire, fireRangePx = fireRangePx, initialDelayMs = initialDelayMs, minClick = minClick,
        maxClick = maxClick, minIntervalMs = minIntervalMs, maxIntervalMs = maxIntervalMs,
        burstIntervalMs = burstIntervalMs, sensitivity = sensitivity,
    )

    private fun floatValue(raw: String, fallback: Float, min: Float, max: Float): Float =
        raw.toFloatOrNull()?.coerceIn(min, max) ?: fallback

    private fun intValue(raw: String, fallback: Int, min: Int, max: Int): Int =
        raw.toIntOrNull()?.coerceIn(min, max) ?: fallback

    private fun format(value: Float, digits: Int): String = "%.${digits}f".format(java.util.Locale.US, value)
}
