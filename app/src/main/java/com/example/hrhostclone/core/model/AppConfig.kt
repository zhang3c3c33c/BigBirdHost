package com.example.hrhostclone.core.model

enum class InputBackend {
    MakcuUsb,
    KmboxNet,
}

enum class AppLanguage(val code: String) {
    English("en"),
    SimplifiedChinese("zh-Hans"),
    TraditionalChinese("zh-Hant");

    companion object {
        fun fromCode(code: String): AppLanguage = entries.firstOrNull { it.code == code } ?: English
    }
}

data class NetworkConfig(
    val isUdp: Boolean = true,
    val udpPort: Int = 7878,
    val tcpPort: Int = 7878,
    val receiveFps: Int = 240,
)

data class InferenceConfig(
    val confidence: Float = 0.25f,
    val nms: Float = 0.45f,
    val selectedModel: String = "",
    val onnxNnapiEnabled: Boolean = true,
    val inferenceThreads: Int = 4,
)

data class AppearanceConfig(
    val dynamicColor: Boolean = false,
    val language: AppLanguage = AppLanguage.English,
    val showLabelTag: Boolean = true,
    val showConfidencePercent: Boolean = true,
)

data class AimRangeSettings(
    val enabled: Boolean = true,
    val percent: Float = 50f,
)

data class TrackingSettings(
    val enabled: Boolean = true,
    val confirmThreshold: Int = 20,
    val vanishThreshold: Int = 60,
    val measureNoise: Float = 25f,
    val vanishHeightRatio: Float = 0.2f,
    val stableBottomThreshold: Float = 10f,
    val edgeMargin: Float = 20f,
)

data class PdAxisSettings(
    val kp: Float,
    val kd: Float,
    val smoothing: Float,
    val deadzone: Int,
    val maxOutput: Int,
)

data class PdSettings(
    val x: PdAxisSettings = PdAxisSettings(0.2f, 0.01f, 0.5f, 0, 200),
    val y: PdAxisSettings = PdAxisSettings(0.1f, 0.01f, 0.2f, 0, 50),
)

data class DiagnosticsSettings(
    val showPdOverlay: Boolean = true,
    val showDeviceDebug: Boolean = false,
    val enableStuckHoldRecovery: Boolean = false,
)

data class KmboxSettings(
    val ip: String = "",
    val port: Int = 6234,
    val uuid: String = "",
    val monitorPort: Int = 6235,
)

data class HotkeyConfig(
    val name: String,
    val enabled: Boolean = false,
    val trigger: String = "右",
    val autoAim: Boolean = false,
    val aimMode: String = "class_priority",
    val aimByCategory: Boolean = false,
    val enabledCategories: List<Boolean> = listOf(true, true, true, true),
    val categoryPriorityEnabled: Boolean = false,
    val categoryOrder: List<Int> = listOf(0, 1, 2, 3),
    val yOffset: List<Int> = listOf(79, 50, 0, 0),
    val autoFire: Boolean = false,
    val fireRangePx: Float = 5f,
    val initialDelayMs: Int = 50,
    val minClick: Int = 1,
    val maxClick: Int = 1,
    val minIntervalMs: Int = 50,
    val maxIntervalMs: Int = 100,
    val burstIntervalMs: Int = 200,
    val sensitivity: Float = 0.5f,
)

data class InputSettings(
    val backend: InputBackend = InputBackend.MakcuUsb,
    val kmbox: KmboxSettings = KmboxSettings(),
    val hotkeys: List<HotkeyConfig> = List(3) { HotkeyConfig("热键${it + 1}") },
)

data class AppConfig(
    val version: String = "1.0.0",
    val network: NetworkConfig = NetworkConfig(),
    val inference: InferenceConfig = InferenceConfig(),
    val appearance: AppearanceConfig = AppearanceConfig(),
    val aimRange: AimRangeSettings = AimRangeSettings(),
    val tracking: TrackingSettings = TrackingSettings(),
    val pd: PdSettings = PdSettings(),
    val diagnostics: DiagnosticsSettings = DiagnosticsSettings(),
    val input: InputSettings = InputSettings(),
)
