package com.example.hrhostclone.runtime.control

import com.example.hrhostclone.core.legacy.HotkeyConfig
import com.example.hrhostclone.core.legacy.InputBackend
import com.example.hrhostclone.core.model.AppConfig
import com.example.hrhostclone.device.makcu.InputBackendRuntime
import com.example.hrhostclone.runtime.inference.OnnxEngine
import com.example.hrhostclone.runtime.stream.ReceiverEngine
import com.example.hrhostclone.runtime.tracking.TargetTracker
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RuntimeSettingsApplier @Inject constructor() {
    fun apply(config: AppConfig) {
        RuntimeBridge.confidence = config.inference.confidence
        RuntimeBridge.nms = config.inference.nms
        RuntimeBridge.hotkeys = config.input.hotkeys.mapIndexed { index, hotkey ->
            HotkeyConfig(
                name = "热键${index + 1}", enabled = hotkey.enabled, trigger = hotkey.trigger,
                autoAim = hotkey.autoAim, aimMode = hotkey.aimMode, aimByCategory = hotkey.aimByCategory,
                enabledCategories = hotkey.enabledCategories, categoryPriorityEnabled = hotkey.categoryPriorityEnabled,
                categoryOrder = hotkey.categoryOrder, yOffset = hotkey.yOffset, autoFire = hotkey.autoFire,
                fireRangePx = hotkey.fireRangePx, initialDelayMs = hotkey.initialDelayMs,
                minClick = hotkey.minClick, maxClick = hotkey.maxClick,
                minIntervalMs = hotkey.minIntervalMs, maxIntervalMs = hotkey.maxIntervalMs,
                burstIntervalMs = hotkey.burstIntervalMs, sensitivity = hotkey.sensitivity,
            )
        }
        OnnxEngine.setNnapiEnabled(config.inference.onnxNnapiEnabled)
        ReceiverEngine.setPerformance(config.inference.inferenceThreads, config.network.receiveFps)

        AimRangeConfig.enabled = config.aimRange.enabled
        AimRangeConfig.percent = config.aimRange.percent
        AimPdConfig.xKp = config.pd.x.kp
        AimPdConfig.xKd = config.pd.x.kd
        AimPdConfig.xSmooth = config.pd.x.smoothing
        AimPdConfig.xDeadzone = config.pd.x.deadzone
        AimPdConfig.xMaxOut = config.pd.x.maxOutput
        AimPdConfig.yKp = config.pd.y.kp
        AimPdConfig.yKd = config.pd.y.kd
        AimPdConfig.ySmooth = config.pd.y.smoothing
        AimPdConfig.yDeadzone = config.pd.y.deadzone
        AimPdConfig.yMaxOut = config.pd.y.maxOutput

        OverlayRenderConfig.showLabelTag = config.appearance.showLabelTag
        OverlayRenderConfig.showConfidencePercent = config.appearance.showConfidencePercent
        DebugRenderConfig.showPdOverlay = config.diagnostics.showPdOverlay
        DebugRenderConfig.showDeviceDebug = config.diagnostics.showDeviceDebug
        HoldSafetyConfig.enableStuckHoldRecovery = config.diagnostics.enableStuckHoldRecovery
        InputBackendRuntime.selectedBackend = InputBackend.valueOf(config.input.backend.name)

        TrackingConfig.enabled = config.tracking.enabled
        TrackingConfig.confirmThreshold = config.tracking.confirmThreshold
        TrackingConfig.vanishThreshold = config.tracking.vanishThreshold
        TrackingConfig.measureNoiseR = config.tracking.measureNoise
        TrackingConfig.vanishHeightRatio = config.tracking.vanishHeightRatio
        TrackingConfig.stableBottomThreshold = config.tracking.stableBottomThreshold
        TrackingConfig.edgeMargin = config.tracking.edgeMargin
        if (!config.tracking.enabled) TargetTracker.reset()
    }
}
