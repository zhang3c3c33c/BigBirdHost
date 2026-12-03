package com.example.hrhostclone.data.config

import com.example.hrhostclone.core.model.AimRangeSettings
import com.example.hrhostclone.core.model.AppConfig
import com.example.hrhostclone.core.model.AppLanguage
import com.example.hrhostclone.core.model.AppearanceConfig
import com.example.hrhostclone.core.model.DiagnosticsSettings
import com.example.hrhostclone.core.model.HotkeyConfig
import com.example.hrhostclone.core.model.InferenceConfig
import com.example.hrhostclone.core.model.InputBackend
import com.example.hrhostclone.core.model.InputSettings
import com.example.hrhostclone.core.model.KmboxSettings
import com.example.hrhostclone.core.model.NetworkConfig
import com.example.hrhostclone.core.model.PdAxisSettings
import com.example.hrhostclone.core.model.PdSettings
import com.example.hrhostclone.core.model.TrackingSettings
import org.json.JSONArray
import org.json.JSONObject
import javax.inject.Inject

class AppConfigCodec @Inject constructor() {
    fun encode(config: AppConfig): JSONObject = JSONObject().apply {
        put("version", config.version)
        put("isUdp", config.network.isUdp)
        put("udpPort", config.network.udpPort)
        put("tcpPort", config.network.tcpPort)
        put("confidence", config.inference.confidence.toDouble())
        put("nms", config.inference.nms.toDouble())
        put("selectedModel", config.inference.selectedModel)
        put("onnxNnapiEnabled", config.inference.onnxNnapiEnabled)
        put("inferenceThreads", config.inference.inferenceThreads)
        put("receiveFps", config.network.receiveFps)
        put("dynamicColor", config.appearance.dynamicColor)
        put("appLanguage", config.appearance.language.code)
        put("aimRangeEnabled", config.aimRange.enabled)
        put("aimRangePercent", config.aimRange.percent.toDouble())
        put("showLabelTag", config.appearance.showLabelTag)
        put("showConfidencePercent", config.appearance.showConfidencePercent)
        put("trackingEnabled", config.tracking.enabled)
        put("trackingConfirmThreshold", config.tracking.confirmThreshold)
        put("trackingVanishThreshold", config.tracking.vanishThreshold)
        put("trackingMeasureNoiseR", config.tracking.measureNoise.toDouble())
        put("trackingVanishHeightRatio", config.tracking.vanishHeightRatio.toDouble())
        put("trackingStableBottomThreshold", config.tracking.stableBottomThreshold.toDouble())
        put("trackingEdgeMargin", config.tracking.edgeMargin.toDouble())
        put("xKp", config.pd.x.kp.toDouble())
        put("xKd", config.pd.x.kd.toDouble())
        put("xSmooth", config.pd.x.smoothing.toDouble())
        put("xDeadzone", config.pd.x.deadzone)
        put("xMaxOut", config.pd.x.maxOutput)
        put("yKp", config.pd.y.kp.toDouble())
        put("yKd", config.pd.y.kd.toDouble())
        put("ySmooth", config.pd.y.smoothing.toDouble())
        put("yDeadzone", config.pd.y.deadzone)
        put("yMaxOut", config.pd.y.maxOutput)
        put("showPdOverlay", config.diagnostics.showPdOverlay)
        put("showDeviceDebug", config.diagnostics.showDeviceDebug)
        put("enableStuckHoldRecovery", config.diagnostics.enableStuckHoldRecovery)
        put("inputBackend", config.input.backend.name)
        put("kmboxIp", config.input.kmbox.ip)
        put("kmboxPort", config.input.kmbox.port)
        put("kmboxUuid", config.input.kmbox.uuid)
        put("kmboxMonitorPort", config.input.kmbox.monitorPort)
        put("hotkeys", JSONArray().apply { config.input.hotkeys.forEach { put(encodeHotkey(it)) } })
    }

    fun decode(root: JSONObject, baseline: AppConfig = AppConfig(), coreCount: Int = availableCores()): AppConfig {
        val xDefaults = baseline.pd.x
        val yDefaults = baseline.pd.y
        return AppConfig(
            version = root.optString("version", baseline.version),
            network = NetworkConfig(
                isUdp = root.optBoolean("isUdp", true),
                udpPort = root.optInt("udpPort", 7878).coerceIn(1, 65535),
                tcpPort = root.optInt("tcpPort", 7878).coerceIn(1, 65535),
                receiveFps = root.optInt("receiveFps", 240).coerceIn(30, 240),
            ),
            inference = InferenceConfig(
                confidence = root.optDouble("confidence", 0.25).toFloat().coerceIn(0f, 1f),
                nms = root.optDouble("nms", 0.45).toFloat().coerceIn(0f, 1f),
                selectedModel = root.optString("selectedModel", baseline.inference.selectedModel),
                onnxNnapiEnabled = root.optBoolean("onnxNnapiEnabled", true),
                inferenceThreads = root.optInt("inferenceThreads", 4).coerceIn(1, coreCount.coerceAtLeast(1)),
            ),
            appearance = AppearanceConfig(
                dynamicColor = root.optBoolean("dynamicColor", false),
                language = AppLanguage.fromCode(root.optString("appLanguage", baseline.appearance.language.code)),
                showLabelTag = root.optBoolean("showLabelTag", true),
                showConfidencePercent = root.optBoolean("showConfidencePercent", true),
            ),
            aimRange = AimRangeSettings(
                enabled = root.optBoolean("aimRangeEnabled", true),
                percent = root.optDouble("aimRangePercent", 50.0).toFloat().coerceIn(0f, 100f),
            ),
            tracking = TrackingSettings(
                enabled = root.optBoolean("trackingEnabled", true),
                confirmThreshold = root.optInt("trackingConfirmThreshold", 20).coerceIn(1, 120),
                vanishThreshold = root.optInt("trackingVanishThreshold", 60).coerceIn(1, 240),
                measureNoise = root.optDouble("trackingMeasureNoiseR", 25.0).toFloat().coerceIn(0f, 100f),
                vanishHeightRatio = root.optDouble("trackingVanishHeightRatio", 0.2).toFloat().coerceIn(0f, 1f),
                stableBottomThreshold = root.optDouble("trackingStableBottomThreshold", 10.0).toFloat().coerceIn(0f, 100f),
                edgeMargin = root.optDouble("trackingEdgeMargin", 20.0).toFloat().coerceIn(0f, 200f),
            ),
            pd = PdSettings(
                x = decodeAxis(root, "x", xDefaults),
                y = decodeAxis(root, "y", yDefaults),
            ),
            diagnostics = DiagnosticsSettings(
                showPdOverlay = root.optBoolean("showPdOverlay", true),
                showDeviceDebug = root.optBoolean("showDeviceDebug", false),
                enableStuckHoldRecovery = root.optBoolean("enableStuckHoldRecovery", false),
            ),
            input = InputSettings(
                backend = runCatching {
                    InputBackend.valueOf(root.optString("inputBackend", InputBackend.MakcuUsb.name))
                }.getOrDefault(InputBackend.MakcuUsb),
                kmbox = KmboxSettings(
                    ip = root.optString("kmboxIp", "").trim(),
                    port = root.optInt("kmboxPort", 6234).coerceIn(1, 65535),
                    uuid = root.optString("kmboxUuid", "").trim(),
                    monitorPort = root.optInt("kmboxMonitorPort", 6235).coerceIn(1, 65535),
                ),
                hotkeys = decodeHotkeys(root.optJSONArray("hotkeys")),
            ),
        )
    }

    private fun decodeAxis(root: JSONObject, prefix: String, defaults: PdAxisSettings): PdAxisSettings =
        PdAxisSettings(
            kp = root.optDouble("${prefix}Kp", defaults.kp.toDouble()).toFloat().coerceIn(0f, 5f),
            kd = root.optDouble("${prefix}Kd", defaults.kd.toDouble()).toFloat().coerceIn(0f, 5f),
            smoothing = root.optDouble("${prefix}Smooth", defaults.smoothing.toDouble()).toFloat().coerceIn(0f, 0.98f),
            deadzone = root.optInt("${prefix}Deadzone", defaults.deadzone).coerceIn(0, 200),
            maxOutput = root.optInt("${prefix}MaxOut", defaults.maxOutput).coerceIn(1, 800),
        )

    private fun encodeHotkey(hotkey: HotkeyConfig): JSONObject = JSONObject().apply {
        put("name", hotkey.name)
        put("enabled", hotkey.enabled)
        put("trigger", hotkey.trigger)
        put("autoAim", hotkey.autoAim)
        put("aimMode", hotkey.aimMode)
        put("aimByCategory", hotkey.aimByCategory)
        put("enabledCategories", JSONArray(hotkey.enabledCategories))
        put("categoryPriorityEnabled", hotkey.categoryPriorityEnabled)
        put("categoryOrder", JSONArray(hotkey.categoryOrder))
        put("yOffset", JSONArray(hotkey.yOffset))
        put("autoFire", hotkey.autoFire)
        put("fireRangePx", hotkey.fireRangePx.toDouble())
        put("initialDelayMs", hotkey.initialDelayMs)
        put("minClick", hotkey.minClick)
        put("maxClick", hotkey.maxClick)
        put("minIntervalMs", hotkey.minIntervalMs)
        put("maxIntervalMs", hotkey.maxIntervalMs)
        put("burstIntervalMs", hotkey.burstIntervalMs)
        put("sensitivity", hotkey.sensitivity.toDouble())
    }

    private fun decodeHotkeys(array: JSONArray?): List<HotkeyConfig> {
        val decoded = buildList {
            if (array != null) {
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    val minClick = item.optInt("minClick", 1).coerceIn(1, 10)
                    val minInterval = item.optInt("minIntervalMs", 50).coerceIn(10, 500)
                    add(
                        HotkeyConfig(
                            name = "热键${index + 1}",
                            enabled = item.optBoolean("enabled", false),
                            trigger = item.optString("trigger", "右").ifBlank { "右" },
                            autoAim = item.optBoolean("autoAim", false),
                            aimMode = if (item.optString("aimMode", "class_priority") == "recent_crosshair") "recent_crosshair" else "class_priority",
                            aimByCategory = item.optBoolean("aimByCategory", false),
                            enabledCategories = booleanList(item.optJSONArray("enabledCategories"), listOf(true, true, true, true)),
                            categoryPriorityEnabled = item.optBoolean("categoryPriorityEnabled", false),
                            categoryOrder = normalizeOrder(intList(item.optJSONArray("categoryOrder"), listOf(0, 1, 2, 3))),
                            yOffset = intList(item.optJSONArray("yOffset"), listOf(79, 50, 0, 0)).map { it.coerceIn(0, 100) },
                            autoFire = item.optBoolean("autoFire", false),
                            fireRangePx = item.optDouble("fireRangePx", 5.0).toFloat().coerceIn(0f, 30f),
                            initialDelayMs = item.optInt("initialDelayMs", 50).coerceIn(0, 500),
                            minClick = minClick,
                            maxClick = item.optInt("maxClick", minClick).coerceIn(minClick, 10),
                            minIntervalMs = minInterval,
                            maxIntervalMs = item.optInt("maxIntervalMs", 100).coerceIn(minInterval, 500),
                            burstIntervalMs = item.optInt("burstIntervalMs", 200).coerceIn(10, 1000),
                            sensitivity = item.optDouble("sensitivity", 0.5).toFloat().coerceIn(0f, 1f),
                        ),
                    )
                }
            }
        }.take(3).toMutableList()
        while (decoded.size < 3) decoded += HotkeyConfig("热键${decoded.size + 1}")
        return decoded
    }

    private fun booleanList(array: JSONArray?, defaults: List<Boolean>): List<Boolean> =
        defaults.indices.map { index -> array?.optBoolean(index, defaults[index]) ?: defaults[index] }

    private fun intList(array: JSONArray?, defaults: List<Int>): List<Int> =
        defaults.indices.map { index -> array?.optInt(index, defaults[index]) ?: defaults[index] }

    private fun normalizeOrder(values: List<Int>): List<Int> = buildList {
        values.filter { it in 0..3 }.distinct().forEach(::add)
        (0..3).filterNot(::contains).forEach(::add)
    }.take(4)

    private companion object {
        fun availableCores(): Int = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
    }
}
