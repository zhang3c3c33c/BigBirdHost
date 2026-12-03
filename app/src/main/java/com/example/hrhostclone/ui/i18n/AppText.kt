package com.example.hrhostclone.ui.i18n

import android.app.PendingIntent
import com.example.hrhostclone.device.kmbox.KmboxProtocol
import com.example.hrhostclone.device.makcu.MakcuButtonsParser as SharedMakcuButtonsParser
import android.content.BroadcastReceiver
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.hardware.usb.UsbConstants
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbDeviceConnection
import android.hardware.usb.UsbEndpoint
import android.hardware.usb.UsbInterface
import android.hardware.usb.UsbManager
import android.hardware.usb.UsbRequest
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.OpenableColumns
import android.util.Log
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Gamepad
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import ai.onnxruntime.providers.NNAPIFlags
import com.hoho.android.usbserial.driver.Ch34xSerialDriver
import com.hoho.android.usbserial.driver.CdcAcmSerialDriver
import com.hoho.android.usbserial.driver.ProbeTable
import com.hoho.android.usbserial.driver.UsbSerialDriver
import com.hoho.android.usbserial.driver.UsbSerialPort
import com.hoho.android.usbserial.driver.UsbSerialProber
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketTimeoutException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.util.EnumSet
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference
import java.util.concurrent.TimeoutException
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import com.example.hrhostclone.core.legacy.*
import com.example.hrhostclone.ui.i18n.*
import com.example.hrhostclone.runtime.deviceinfo.*
import com.example.hrhostclone.runtime.inference.*
import com.example.hrhostclone.runtime.control.*
import com.example.hrhostclone.device.makcu.*
import com.example.hrhostclone.device.kmbox.*
import com.example.hrhostclone.runtime.tracking.*
import com.example.hrhostclone.runtime.stream.*
import com.example.hrhostclone.ui.monitor.*
import com.example.hrhostclone.ui.app.*
import com.example.hrhostclone.ui.input.*
import com.example.hrhostclone.ui.function.*
import com.example.hrhostclone.ui.about.*
import com.example.hrhostclone.ui.settings.*
import com.example.hrhostclone.ui.components.*
import com.example.hrhostclone.data.config.legacy.*
import com.example.hrhostclone.data.model.*

internal data class AppTextBundle(
    val language: AppLanguage,
    val tabMonitor: String,
    val tabInput: String,
    val tabFunction: String,
    val tabAbout: String,
    val tabSettings: String,
    val exportConfigLabel: String,
    val importConfigLabel: String,
    val runningStatusLabel: String,
    val idleStatusLabel: String,
    val versionLabel: String,
    val receiveLabel: String,
    val inferenceLabel: String,
    val latencyLabel: String,
    val targetCountLabel: String,
    val stoppedLabel: String,
    val waitingToStartLabel: String,
    val stopLabel: String,
    val startInferenceLabel: String,
    val modelSelectionTitle: String,
    val modelOptionsBoxLabel: String,
    val noModelsHint: String,
    val modelSupportHint: String,
    val nnapiAccelerationTitle: String,
    val nnapiEnabledHint: String,
    val nnapiDisabledHint: String,
    val currentBackendLabel: String,
    val onnxStatusLabel: String,
    val onnxRuntimeLogsTitle: String,
    val clearLabel: String,
    val noRuntimeLogsLabel: String,
    val detectionParametersTitle: String,
    val confidenceThresholdTitle: String,
    val nmsThresholdTitle: String,
    val transportProtocolTitle: String,
    val streamConfigTitle: String,
    val streamConfigHint: String,
    val localIpLabel: String,
    val listenPortLabel: String,
    val noModelLoadedLabel: String,
    val waitingLoadNcnnLabel: String,
    val selectModelPromptLabel: String,
    val noModelSelectedLabel: String,
    val inputControlTitle: String,
    val deviceConnectionTab: String,
    val controlParametersTab: String,
    val inputBackendTitle: String,
    val hotkeyPrefix: String,
    val pdControlTitle: String,
    val pdControlHint: String,
    val xAxisTitle: String,
    val yAxisTitle: String,
    val diagnosticsSafetyTitle: String,
    val diagnosticsSafetyHint: String,
    val pdOverlayTitle: String,
    val pdOverlayHint: String,
    val deviceDebugModeTitle: String,
    val deviceDebugModeHint: String,
    val stuckHoldRecoveryTitle: String,
    val stuckHoldRecoveryHint: String,
    val runtimeSnapshotTitle: String,
    val aimRangeLimitTitle: String,
    val aimRangeLimitHint: String,
    val rangeRadiusTitle: String,
    val rangeRadiusHint: String,
    val kpLabel: String,
    val kdLabel: String,
    val smoothingLabel: String,
    val deadzoneLabel: String,
    val maxOutputLabel: String,
    val functionTitle: String,
    val targetTrackingTitle: String,
    val enableTrackingTitle: String,
    val trackingSubtitle: String,
    val confirmThresholdTitle: String,
    val confirmThresholdHint: String,
    val vanishThresholdTitle: String,
    val vanishThresholdHint: String,
    val measureNoiseTitle: String,
    val measureNoiseHint: String,
    val vanishHeightRatioTitle: String,
    val vanishHeightRatioHint: String,
    val stableBottomThresholdTitle: String,
    val stableBottomThresholdHint: String,
    val edgeMarginTitle: String,
    val edgeMarginHint: String,
    val aboutTitle: String,
    val aboutAuthor: String,
    val connectLabel: String,
    val disconnectLabel: String,
    val connectedLabel: String,
    val disconnectedLabel: String,
    val connectedDeviceTitle: String,
    val currentDeviceTitle: String,
    val deviceMonitorTestTitle: String,
    val noMouseButtonsPressedLabel: String,
    val pressedDetectedPrefix: String,
    val debugModeTitle: String,
    val parserDebugHint: String,
    val safetyFallbackTitle: String,
    val safetyFallbackHint: String,
    val parseDebugPrefix: String,
    val protocolDebugPrefix: String,
    val drawSquareLabel: String,
    val drawCircleLabel: String,
    val trajectorySpeedTitle: String,
    val mappingPrefix: String,
    val calibrationButtonTitle: String,
    val restoreDefaultLabel: String,
    val pollButtonsLabel: String,
    val readyLabel: String,
    val usbDiagnosticsTitle: String,
    val refreshLabel: String,
    val usbHostSupportedLabel: String,
    val otgHint: String,
    val tapDeviceToConnectHint: String,
    val authorizedLabel: String,
    val authorizeLabel: String,
    val kmboxConnectedLabel: String,
    val kmboxDisconnectedLabel: String,
    val kmboxConfigTitle: String,
    val deviceIpFieldLabel: String,
    val controlPortFieldLabel: String,
    val uuidFieldLabel: String,
    val kmboxExampleHint: String,
    val hotkeySwitchSuffix: String,
    val enabledStateLabel: String,
    val disabledStateLabel: String,
    val triggerButtonTitle: String,
    val autoAimTitle: String,
    val targetSelectionModeTitle: String,
    val modeRecentCrosshairLabel: String,
    val modeClassPriorityLabel: String,
    val aimCategoryTitle: String,
    val classPriorityTitle: String,
    val classPriorityHint: String,
    val yOffsetTitle: String,
    val yOffsetHint: String,
    val autoFireTitle: String,
    val fireRangeTitle: String,
    val initialDelayTitle: String,
    val minClickTitle: String,
    val maxClickTitle: String,
    val minIntervalTitle: String,
    val maxIntervalTitle: String,
    val burstIntervalTitle: String,
    val settingsTitle: String,
    val networkTitle: String,
    val networkSubtitle: String,
    val udpPortLabel: String,
    val tcpPortLabel: String,
    val performanceTitle: String,
    val coreCountSuffix: String,
    val inferenceThreadsLabel: String,
    val receiveFpsLabel: String,
    val threadHint: String,
    val receiveFpsHint: String,
    val appearanceTitle: String,
    val dynamicColorTitle: String,
    val dynamicColorSubtitle: String,
    val languageTitle: String,
    val languageSubtitle: String,
    val bilibiliGuideTitle: String,
    val bilibiliGuideBody: String,
    val bilibiliGuideOpenButton: String,
    val bilibiliGuideDismissButton: String,
    val executionPathLabel: String,
    val deviceSocLabel: String,
    val deviceHardwareLabel: String,
    val mediatekDirectSdkLabel: String
) {
    fun hotkeyName(index: Int): String = "$hotkeyPrefix$index"

    fun recentLogsSummary(count: Int): String {
        return when (language) {
            AppLanguage.English -> "Latest $count entries, also mirrored to Logcat/$ONNX_LOG_TAG"
            AppLanguage.SimplifiedChinese -> "最近 $count 条，会同步写入 Logcat/$ONNX_LOG_TAG"
            AppLanguage.TraditionalChinese -> "最近 $count 條，會同步寫入 Logcat/$ONNX_LOG_TAG"
        }
    }

    fun mouseButtonLabel(index: Int): String {
        val labels = when (language) {
            AppLanguage.English -> listOf("Left", "Right", "Middle", "Side Up", "Side Down")
            AppLanguage.SimplifiedChinese -> listOf("左", "右", "中", "上侧", "下侧")
            AppLanguage.TraditionalChinese -> listOf("左", "右", "中", "上側", "下側")
        }
        return labels.getOrElse(index) { labels.first() }
    }

    fun classShortLabel(index: Int): String {
        return when (language) {
            AppLanguage.English -> "Class $index"
            AppLanguage.SimplifiedChinese -> "类$index"
            AppLanguage.TraditionalChinese -> "類$index"
        }
    }

    fun categoryLabel(index: Int): String {
        return when (language) {
            AppLanguage.English -> "Category $index"
            AppLanguage.SimplifiedChinese -> "类别$index"
            AppLanguage.TraditionalChinese -> "類別$index"
        }
    }

    fun categoryOrderLabel(position: Int, klass: Int): String {
        return when (language) {
            AppLanguage.English -> "${position + 1}.  Category $klass"
            AppLanguage.SimplifiedChinese -> "${position + 1}.  类别 $klass"
            AppLanguage.TraditionalChinese -> "${position + 1}.  類別 $klass"
        }
    }

    fun detectedPressedText(names: String): String {
        return if (names.isBlank()) {
            noMouseButtonsPressedLabel
        } else {
            "$pressedDetectedPrefix: $names"
        }
    }

    fun trajectorySpeedValueLabel(ms: Int): String {
        return when (language) {
            AppLanguage.English -> "$ms ms/step"
            AppLanguage.SimplifiedChinese -> "$ms ms/步"
            AppLanguage.TraditionalChinese -> "$ms ms/步"
        }
    }

    fun detectedDeviceCountText(count: Int): String {
        return when (language) {
            AppLanguage.English -> "Detected devices: $count"
            AppLanguage.SimplifiedChinese -> "检测到设备: $count 个"
            AppLanguage.TraditionalChinese -> "偵測到裝置: $count 個"
        }
    }

    fun lastSentStatus(message: String): String {
        return when (language) {
            AppLanguage.English -> "Last sent: $message"
            AppLanguage.SimplifiedChinese -> "最近发送: $message"
            AppLanguage.TraditionalChinese -> "最近發送: $message"
        }
    }

    fun sendFailedStatus(message: String): String {
        return when (language) {
            AppLanguage.English -> "Send failed: $message"
            AppLanguage.SimplifiedChinese -> "发送失败: $message"
            AppLanguage.TraditionalChinese -> "發送失敗: $message"
        }
    }

    fun sendExceptionStatus(detail: String): String {
        return when (language) {
            AppLanguage.English -> "Send exception: $detail"
            AppLanguage.SimplifiedChinese -> "发送异常: $detail"
            AppLanguage.TraditionalChinese -> "發送異常: $detail"
        }
    }

    fun calibrationStopLabel(progress: Int, total: Int): String {
        return when (language) {
            AppLanguage.English -> "Stop calibration ($progress/$total)"
            AppLanguage.SimplifiedChinese -> "停止校准($progress/$total)"
            AppLanguage.TraditionalChinese -> "停止校準($progress/$total)"
        }
    }

    fun calibrationPressButtonMessage(label: String): String {
        return when (language) {
            AppLanguage.English -> "Press [$label]"
            AppLanguage.SimplifiedChinese -> "请按下【$label】"
            AppLanguage.TraditionalChinese -> "請按下【$label】"
        }
    }

    fun calibrationRecordedMessage(label: String, bitHex: String): String {
        return when (language) {
            AppLanguage.English -> "Recorded $label -> $bitHex, release the button"
            AppLanguage.SimplifiedChinese -> "已记录 $label -> $bitHex，请松开按键"
            AppLanguage.TraditionalChinese -> "已記錄 $label -> $bitHex，請鬆開按鍵"
        }
    }

    fun calibrationRecordFailedMessage(label: String): String {
        return when (language) {
            AppLanguage.English -> "Recording $label failed, try again"
            AppLanguage.SimplifiedChinese -> "记录 $label 失败，请重试"
            AppLanguage.TraditionalChinese -> "記錄 $label 失敗，請重試"
        }
    }
}

internal fun detectSystemLanguage(): AppLanguage {
    val locale = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
        android.os.LocaleList.getDefault().get(0) ?: Locale.getDefault()
    } else {
        Locale.getDefault()
    }
    if (locale.language != "zh") return AppLanguage.English

    val script = runCatching { locale.script }.getOrDefault("")
    val country = locale.country.uppercase(Locale.ROOT)
    return when {
        script.equals("Hant", ignoreCase = true) -> AppLanguage.TraditionalChinese
        script.equals("Hans", ignoreCase = true) -> AppLanguage.SimplifiedChinese
        country in setOf("TW", "HK", "MO") -> AppLanguage.TraditionalChinese
        else -> AppLanguage.SimplifiedChinese
    }
}

internal fun appTextBundle(language: AppLanguage): AppTextBundle {
    return when (language) {
        AppLanguage.English -> AppTextBundle(
            language = language,
            tabMonitor = "Monitor",
            tabInput = "Input",
            tabFunction = "Functions",
            tabAbout = "About",
            tabSettings = "Settings",
            exportConfigLabel = "Export config",
            importConfigLabel = "Import config",
            runningStatusLabel = "Running",
            idleStatusLabel = "Idle",
            versionLabel = "Version",
            receiveLabel = "Receive",
            inferenceLabel = "Inference",
            latencyLabel = "Latency",
            targetCountLabel = "Targets",
            stoppedLabel = "Stopped",
            waitingToStartLabel = "Waiting to start",
            stopLabel = "Stop",
            startInferenceLabel = "Start inference",
            modelSelectionTitle = "Model selection",
            modelOptionsBoxLabel = "Model options",
            noModelsHint = "No models yet, import one first",
            modelSupportHint = "Supported: .param/.bin (NCNN), .onnx (YOLOv8/v11/INT8)",
            nnapiAccelerationTitle = "NNAPI acceleration",
            nnapiEnabledHint = "Try NNAPI/NPU first and fall back to CPU automatically if unsupported.",
            nnapiDisabledHint = "Use CPU inference only.",
            currentBackendLabel = "Current backend",
            onnxStatusLabel = "ONNX status",
            onnxRuntimeLogsTitle = "ONNX runtime logs",
            clearLabel = "Clear",
            noRuntimeLogsLabel = "No runtime logs yet",
            detectionParametersTitle = "Detection parameters",
            confidenceThresholdTitle = "Confidence threshold",
            nmsThresholdTitle = "NMS threshold",
            transportProtocolTitle = "Transport protocol",
            streamConfigTitle = "Video stream configuration",
            streamConfigHint = "Run the HX companion TCP streamer on your computer.",
            localIpLabel = "Local IP",
            listenPortLabel = "Listen port",
            noModelLoadedLabel = "No model loaded",
            waitingLoadNcnnLabel = "Waiting for NCNN load",
            selectModelPromptLabel = "Please select a model",
            noModelSelectedLabel = "No model selected",
            inputControlTitle = "Input Control",
            deviceConnectionTab = "Device",
            controlParametersTab = "Control",
            inputBackendTitle = "Input backend",
            hotkeyPrefix = "Hotkey ",
            pdControlTitle = "PD control parameters",
            pdControlHint = "Tune values gradually from small to large. Start with Kp and Kd first.",
            xAxisTitle = "X Axis (Horizontal)",
            yAxisTitle = "Y Axis (Vertical)",
            diagnosticsSafetyTitle = "Live diagnostics and safety",
            diagnosticsSafetyHint = "Overlay shows err/pd/move/fire states on screen. Debug mode helps inspect device parsing.",
            pdOverlayTitle = "PD diagnostics overlay",
            pdOverlayHint = "Draw err/pd/move/fire states on the preview.",
            deviceDebugModeTitle = "Device debug mode",
            deviceDebugModeHint = "Show parser source and recent RX summaries.",
            stuckHoldRecoveryTitle = "Stuck hold safety recovery",
            stuckHoldRecoveryHint = "Try clearing state and restarting button streaming when input gets stuck.",
            runtimeSnapshotTitle = "Runtime snapshot",
            aimRangeLimitTitle = "Aim range limit",
            aimRangeLimitHint = "Only aim at targets inside the center circle.",
            rangeRadiusTitle = "Range radius",
            rangeRadiusHint = "Percentage of half the shorter screen side.",
            kpLabel = "Proportional gain Kp",
            kdLabel = "Derivative gain Kd",
            smoothingLabel = "Smoothing",
            deadzoneLabel = "Deadzone",
            maxOutputLabel = "Max output",
            functionTitle = "Functions",
            targetTrackingTitle = "Target tracking",
            enableTrackingTitle = "Enable tracking",
            trackingSubtitle = "Multi-target tracking with a Kalman filter.",
            confirmThresholdTitle = "Confirm threshold",
            confirmThresholdHint = "A target becomes valid after being detected for N consecutive frames.",
            vanishThresholdTitle = "Vanish threshold",
            vanishThresholdHint = "Delete a target after predicting it as missing for N frames.",
            measureNoiseTitle = "Measurement noise R",
            measureNoiseHint = "Higher values smooth boxes more, but react slower.",
            vanishHeightRatioTitle = "Vanish height ratio",
            vanishHeightRatioHint = "Treat a target as vanished once height shrinks beyond this ratio.",
            stableBottomThresholdTitle = "Stable bottom threshold",
            stableBottomThresholdHint = "Bottom movement below this value is treated as stable.",
            edgeMarginTitle = "Edge detection margin",
            edgeMarginHint = "Targets closer than this distance to the edge are treated as edge targets.",
            aboutTitle = "About",
            aboutAuthor = "Adai",
            connectLabel = "Connect",
            disconnectLabel = "Disconnect",
            connectedLabel = "Connected",
            disconnectedLabel = "Disconnected",
            connectedDeviceTitle = "Connected device",
            currentDeviceTitle = "Current device",
            deviceMonitorTestTitle = "Device monitoring and testing",
            noMouseButtonsPressedLabel = "No mouse buttons detected as pressed",
            pressedDetectedPrefix = "Pressed",
            debugModeTitle = "Debug mode",
            parserDebugHint = "Show parser source and recent RX summaries.",
            safetyFallbackTitle = "Safety fallback",
            safetyFallbackHint = "Try clearing stuck long-press states automatically.",
            parseDebugPrefix = "Parser debug",
            protocolDebugPrefix = "Protocol debug",
            drawSquareLabel = "Draw square",
            drawCircleLabel = "Draw circle",
            trajectorySpeedTitle = "Trajectory speed (smaller is faster)",
            mappingPrefix = "Button mapping",
            calibrationButtonTitle = "Button calibration",
            restoreDefaultLabel = "Restore default",
            pollButtonsLabel = "Poll buttons",
            readyLabel = "Ready",
            usbDiagnosticsTitle = "USB diagnostics",
            refreshLabel = "Refresh",
            usbHostSupportedLabel = "USB Host: Supported",
            otgHint = "Some phones need OTG to be enabled in system settings.",
            tapDeviceToConnectHint = "Tap a device to connect",
            authorizedLabel = "Authorized",
            authorizeLabel = "Authorize",
            kmboxConnectedLabel = "KMBOX connected",
            kmboxDisconnectedLabel = "KMBOX disconnected",
            kmboxConfigTitle = "KMBOX NET configuration",
            deviceIpFieldLabel = "Device IP",
            controlPortFieldLabel = "Control port",
            uuidFieldLabel = "UUID (8 hex digits)",
            kmboxExampleHint = "Example: IP `192.168.2.188`, control port `6234`, monitor port `6235`.",
            hotkeySwitchSuffix = " switch",
            enabledStateLabel = "Enabled",
            disabledStateLabel = "Disabled",
            triggerButtonTitle = "Trigger button",
            autoAimTitle = "Auto aim",
            targetSelectionModeTitle = "Target selection mode",
            modeRecentCrosshairLabel = "Nearest crosshair",
            modeClassPriorityLabel = "Class priority",
            aimCategoryTitle = "Aim categories",
            classPriorityTitle = "Category priority",
            classPriorityHint = "Long press to adjust order",
            yOffsetTitle = "Y-axis offset",
            yOffsetHint = "0%=head 100%=feet",
            autoFireTitle = "Auto fire",
            fireRangeTitle = "Fire range (px)",
            initialDelayTitle = "Initial delay (ms)",
            minClickTitle = "Min clicks",
            maxClickTitle = "Max clicks",
            minIntervalTitle = "Min interval (ms)",
            maxIntervalTitle = "Max interval (ms)",
            burstIntervalTitle = "Burst interval (ms)",
            settingsTitle = "Settings",
            networkTitle = "Network",
            networkSubtitle = "Keep these ports aligned with the streaming side.",
            udpPortLabel = "UDP Port",
            tcpPortLabel = "TCP Port",
            performanceTitle = "Performance",
            coreCountSuffix = "cores",
            inferenceThreadsLabel = "Inference threads",
            receiveFpsLabel = "Receive FPS",
            threadHint = "More threads are not always better. Matching your CPU big-core count is usually best, and 3-4 is a good default.",
            receiveFpsHint = "Cap incoming frame rate and drop extra frames to save inference overhead.",
            appearanceTitle = "Appearance",
            dynamicColorTitle = "Dynamic color",
            dynamicColorSubtitle = "Follow the system wallpaper palette.",
            languageTitle = "Language",
            languageSubtitle = "Changes in this page and the navigation labels apply immediately.",
            bilibiliGuideTitle = "Follow The Creator",
            bilibiliGuideBody = "On first launch, you can jump to the creator's Bilibili homepage at any time. After returning, tap the button below to continue into the app.",
            bilibiliGuideOpenButton = "Open Bilibili homepage",
            bilibiliGuideDismissButton = "Later / Continue",
            executionPathLabel = "Execution path",
            deviceSocLabel = "Device SoC",
            deviceHardwareLabel = "Hardware",
            mediatekDirectSdkLabel = "MediaTek direct SDK"
        )
        AppLanguage.SimplifiedChinese -> AppTextBundle(
            language = language,
            tabMonitor = "来源与监控",
            tabInput = "输入控制",
            tabFunction = "功能",
            tabAbout = "关于",
            tabSettings = "设置",
            exportConfigLabel = "导出配置",
            importConfigLabel = "导入配置",
            runningStatusLabel = "工作中",
            idleStatusLabel = "待机中",
            versionLabel = "版本",
            receiveLabel = "接收",
            inferenceLabel = "推理",
            latencyLabel = "延迟",
            targetCountLabel = "目标数",
            stoppedLabel = "已停止",
            waitingToStartLabel = "等待启动",
            stopLabel = "停止",
            startInferenceLabel = "启动推理",
            modelSelectionTitle = "模型选择",
            modelOptionsBoxLabel = "模型选项框",
            noModelsHint = "暂无模型，请先导入",
            modelSupportHint = "支持: .param/.bin (NCNN), .onnx (YOLOv8/v11/INT8)",
            nnapiAccelerationTitle = "NNAPI 加速",
            nnapiEnabledHint = "开启后优先尝试 NNAPI/NPU，不支持时自动回退 CPU",
            nnapiDisabledHint = "已固定使用 CPU 推理",
            currentBackendLabel = "当前后端",
            onnxStatusLabel = "ONNX 状态",
            onnxRuntimeLogsTitle = "ONNX 运行日志",
            clearLabel = "清空",
            noRuntimeLogsLabel = "暂无运行日志",
            detectionParametersTitle = "检测参数",
            confidenceThresholdTitle = "置信度阈值",
            nmsThresholdTitle = "NMS 阈值",
            transportProtocolTitle = "传输协议",
            streamConfigTitle = "画面传输配置",
            streamConfigHint = "请在电脑端运行HX模拟副机专用TCP推流器",
            localIpLabel = "本机 IP",
            listenPortLabel = "监听端口",
            noModelLoadedLabel = "未加载模型",
            waitingLoadNcnnLabel = "等待加载 NCNN",
            selectModelPromptLabel = "请选择模型",
            noModelSelectedLabel = "未选择模型",
            inputControlTitle = "输入控制",
            deviceConnectionTab = "设备连接",
            controlParametersTab = "控制参数",
            inputBackendTitle = "输入后端",
            hotkeyPrefix = "热键",
            pdControlTitle = "PD 控制参数",
            pdControlHint = "参数需要由小到大慢慢微调，建议先只调整 Kp 和 Kd",
            xAxisTitle = "X 轴（水平）",
            yAxisTitle = "Y 轴（垂直）",
            diagnosticsSafetyTitle = "实时诊断与安全",
            diagnosticsSafetyHint = "overlay 用于在画面上直接看误差、PD 输出和自动射击状态；调试模式用于设备解析排查。",
            pdOverlayTitle = "PD 诊断 Overlay",
            pdOverlayHint = "在预览画面叠加 err/pd/move/fire 状态",
            deviceDebugModeTitle = "设备调试模式",
            deviceDebugModeHint = "显示 parser 来源和最近 RX 摘要",
            stuckHoldRecoveryTitle = "卡住长按安全回退",
            stuckHoldRecoveryHint = "持续无新输入时尝试清零并重启按键流",
            runtimeSnapshotTitle = "运行时快照",
            aimRangeLimitTitle = "瞄准范围限制",
            aimRangeLimitHint = "只瞄准屏幕中心圆圈内的目标",
            rangeRadiusTitle = "范围半径",
            rangeRadiusHint = "相对于画面短边一半的百分比",
            kpLabel = "比例增益 Kp",
            kdLabel = "微分增益 Kd",
            smoothingLabel = "平滑系数",
            deadzoneLabel = "死区",
            maxOutputLabel = "最大输出",
            functionTitle = "功能",
            targetTrackingTitle = "目标追踪",
            enableTrackingTitle = "启用追踪",
            trackingSubtitle = "卡尔曼滤波器多目标追踪",
            confirmThresholdTitle = "确认阈值",
            confirmThresholdHint = "连续检测 N 帧后确认为有效目标",
            vanishThresholdTitle = "消失阈值",
            vanishThresholdHint = "丢失后预测 N 帧后删除目标",
            measureNoiseTitle = "测量噪声 R",
            measureNoiseHint = "值越大检测框越平滑，但响应越慢",
            vanishHeightRatioTitle = "消失高度比例",
            vanishHeightRatioHint = "高度缩小超过此比例判定为消失",
            stableBottomThresholdTitle = "消失底部阈值",
            stableBottomThresholdHint = "底部位置变化小于此值视为稳定",
            edgeMarginTitle = "边缘检测边距",
            edgeMarginHint = "距离边缘小于此值视为边缘目标",
            aboutTitle = "关于",
            aboutAuthor = "阿呆",
            connectLabel = "连接",
            disconnectLabel = "断开",
            connectedLabel = "已连接",
            disconnectedLabel = "未连接",
            connectedDeviceTitle = "已连接设备",
            currentDeviceTitle = "当前设备",
            deviceMonitorTestTitle = "设备监控与测试",
            noMouseButtonsPressedLabel = "未检测到鼠标按键按下",
            pressedDetectedPrefix = "检测到按下",
            debugModeTitle = "调试模式",
            parserDebugHint = "显示解析来源和最近 RX 摘要",
            safetyFallbackTitle = "安全回退",
            safetyFallbackHint = "长按卡住时尝试自动清零",
            parseDebugPrefix = "解析调试",
            protocolDebugPrefix = "协议调试",
            drawSquareLabel = "画正方形",
            drawCircleLabel = "画圆形",
            trajectorySpeedTitle = "轨迹速度 (越快数值越小)",
            mappingPrefix = "按键位映射",
            calibrationButtonTitle = "按键位校准",
            restoreDefaultLabel = "恢复默认",
            pollButtonsLabel = "主动轮询按键",
            readyLabel = "准备就绪",
            usbDiagnosticsTitle = "USB 诊断",
            refreshLabel = "刷新",
            usbHostSupportedLabel = "USB Host: 支持",
            otgHint = "部分手机需在设置中开启 OTG 功能",
            tapDeviceToConnectHint = "点击设备进行连接",
            authorizedLabel = "已授权",
            authorizeLabel = "授权",
            kmboxConnectedLabel = "KMBOX 已连接",
            kmboxDisconnectedLabel = "KMBOX 未连接",
            kmboxConfigTitle = "KMBOX NET 配置",
            deviceIpFieldLabel = "设备 IP",
            controlPortFieldLabel = "控制端口",
            uuidFieldLabel = "UUID (8位十六进制)",
            kmboxExampleHint = "示例：IP `192.168.2.188`，控制端口 `6234`，监听端口建议 `6235`。",
            hotkeySwitchSuffix = "开关",
            enabledStateLabel = "已启用",
            disabledStateLabel = "已禁用",
            triggerButtonTitle = "触发按键",
            autoAimTitle = "自动瞄准",
            targetSelectionModeTitle = "目标选择模式",
            modeRecentCrosshairLabel = "最近准星",
            modeClassPriorityLabel = "类别优先",
            aimCategoryTitle = "瞄准类别",
            classPriorityTitle = "类别优先级",
            classPriorityHint = "长按拖拽调整顺序",
            yOffsetTitle = "Y轴偏移",
            yOffsetHint = "0%=头 100%=脚",
            autoFireTitle = "自动射击",
            fireRangeTitle = "射击范围 (px)",
            initialDelayTitle = "初始延迟 (ms)",
            minClickTitle = "最小点击",
            maxClickTitle = "最大点击",
            minIntervalTitle = "间隔最小 (ms)",
            maxIntervalTitle = "间隔最大 (ms)",
            burstIntervalTitle = "连射间隔 (ms)",
            settingsTitle = "设置",
            networkTitle = "网络配置",
            networkSubtitle = "端口配置需与推流端一致",
            udpPortLabel = "UDP 端口",
            tcpPortLabel = "TCP 端口",
            performanceTitle = "性能设置",
            coreCountSuffix = "核心",
            inferenceThreadsLabel = "推理线程数",
            receiveFpsLabel = "接收帧率",
            threadHint = "提示：线程数并非越多越好，建议根据 CPU 大核数量设置，默认 3-4 即可。",
            receiveFpsHint = "限制接收帧率，超出部分丢弃，为推理节省性能开销。",
            appearanceTitle = "外观设置",
            dynamicColorTitle = "动态颜色",
            dynamicColorSubtitle = "跟随系统壁纸配色",
            languageTitle = "语言",
            languageSubtitle = "当前会立即应用到设置页和底部导航标签。",
            bilibiliGuideTitle = "先去看看作者主页",
            bilibiliGuideBody = "这是首次启动引导。你可以先跳转到作者的 B站主页，返回后再点击下方按钮继续进入程序。",
            bilibiliGuideOpenButton = "打开 B站主页",
            bilibiliGuideDismissButton = "稍后再说 / 继续进入",
            executionPathLabel = "执行路径",
            deviceSocLabel = "设备 SoC",
            deviceHardwareLabel = "硬件信息",
            mediatekDirectSdkLabel = "联发科直连 SDK"
        )
        AppLanguage.TraditionalChinese -> AppTextBundle(
            language = language,
            tabMonitor = "來源與監控",
            tabInput = "輸入控制",
            tabFunction = "功能",
            tabAbout = "關於",
            tabSettings = "設定",
            exportConfigLabel = "匯出設定",
            importConfigLabel = "匯入設定",
            runningStatusLabel = "運行中",
            idleStatusLabel = "待機中",
            versionLabel = "版本",
            receiveLabel = "接收",
            inferenceLabel = "推論",
            latencyLabel = "延遲",
            targetCountLabel = "目標數",
            stoppedLabel = "已停止",
            waitingToStartLabel = "等待啟動",
            stopLabel = "停止",
            startInferenceLabel = "啟動推論",
            modelSelectionTitle = "模型選擇",
            modelOptionsBoxLabel = "模型選項",
            noModelsHint = "暫無模型，請先匯入",
            modelSupportHint = "支援: .param/.bin (NCNN), .onnx (YOLOv8/v11/INT8)",
            nnapiAccelerationTitle = "NNAPI 加速",
            nnapiEnabledHint = "開啟後優先嘗試 NNAPI/NPU，不支援時自動回退 CPU",
            nnapiDisabledHint = "已固定使用 CPU 推論",
            currentBackendLabel = "目前後端",
            onnxStatusLabel = "ONNX 狀態",
            onnxRuntimeLogsTitle = "ONNX 執行日誌",
            clearLabel = "清空",
            noRuntimeLogsLabel = "暫無執行日誌",
            detectionParametersTitle = "檢測參數",
            confidenceThresholdTitle = "置信度閾值",
            nmsThresholdTitle = "NMS 閾值",
            transportProtocolTitle = "傳輸協議",
            streamConfigTitle = "畫面傳輸設定",
            streamConfigHint = "請在電腦端執行 HX 模擬副機專用 TCP 推流器",
            localIpLabel = "本機 IP",
            listenPortLabel = "監聽連接埠",
            noModelLoadedLabel = "未載入模型",
            waitingLoadNcnnLabel = "等待載入 NCNN",
            selectModelPromptLabel = "請選擇模型",
            noModelSelectedLabel = "未選擇模型",
            inputControlTitle = "輸入控制",
            deviceConnectionTab = "裝置連線",
            controlParametersTab = "控制參數",
            inputBackendTitle = "輸入後端",
            hotkeyPrefix = "熱鍵",
            pdControlTitle = "PD 控制參數",
            pdControlHint = "參數需要由小到大慢慢微調，建議先只調整 Kp 和 Kd",
            xAxisTitle = "X 軸（水平）",
            yAxisTitle = "Y 軸（垂直）",
            diagnosticsSafetyTitle = "即時診斷與安全",
            diagnosticsSafetyHint = "overlay 用於在畫面上直接查看誤差、PD 輸出和自動射擊狀態；調試模式用於裝置解析排查。",
            pdOverlayTitle = "PD 診斷 Overlay",
            pdOverlayHint = "在預覽畫面疊加 err/pd/move/fire 狀態",
            deviceDebugModeTitle = "裝置調試模式",
            deviceDebugModeHint = "顯示 parser 來源與最近 RX 摘要",
            stuckHoldRecoveryTitle = "卡住長按安全回退",
            stuckHoldRecoveryHint = "持續無新輸入時嘗試清零並重啟按鍵流",
            runtimeSnapshotTitle = "執行時快照",
            aimRangeLimitTitle = "瞄準範圍限制",
            aimRangeLimitHint = "只瞄準螢幕中心圓圈內的目標",
            rangeRadiusTitle = "範圍半徑",
            rangeRadiusHint = "相對於畫面短邊一半的百分比",
            kpLabel = "比例增益 Kp",
            kdLabel = "微分增益 Kd",
            smoothingLabel = "平滑係數",
            deadzoneLabel = "死區",
            maxOutputLabel = "最大輸出",
            functionTitle = "功能",
            targetTrackingTitle = "目標追蹤",
            enableTrackingTitle = "啟用追蹤",
            trackingSubtitle = "卡爾曼濾波器多目標追蹤",
            confirmThresholdTitle = "確認閾值",
            confirmThresholdHint = "連續檢測 N 幀後確認為有效目標",
            vanishThresholdTitle = "消失閾值",
            vanishThresholdHint = "丟失後預測 N 幀後刪除目標",
            measureNoiseTitle = "測量雜訊 R",
            measureNoiseHint = "值越大檢測框越平滑，但回應越慢",
            vanishHeightRatioTitle = "消失高度比例",
            vanishHeightRatioHint = "高度縮小超過此比例判定為消失",
            stableBottomThresholdTitle = "消失底部閾值",
            stableBottomThresholdHint = "底部位置變化小於此值視為穩定",
            edgeMarginTitle = "邊緣檢測邊距",
            edgeMarginHint = "距離邊緣小於此值視為邊緣目標",
            aboutTitle = "關於",
            aboutAuthor = "阿呆",
            connectLabel = "連線",
            disconnectLabel = "斷開",
            connectedLabel = "已連線",
            disconnectedLabel = "未連線",
            connectedDeviceTitle = "已連線裝置",
            currentDeviceTitle = "目前裝置",
            deviceMonitorTestTitle = "裝置監控與測試",
            noMouseButtonsPressedLabel = "未偵測到滑鼠按鍵按下",
            pressedDetectedPrefix = "偵測到按下",
            debugModeTitle = "調試模式",
            parserDebugHint = "顯示解析來源與最近 RX 摘要",
            safetyFallbackTitle = "安全回退",
            safetyFallbackHint = "長按卡住時嘗試自動清零",
            parseDebugPrefix = "解析調試",
            protocolDebugPrefix = "協議調試",
            drawSquareLabel = "畫正方形",
            drawCircleLabel = "畫圓形",
            trajectorySpeedTitle = "軌跡速度 (越快數值越小)",
            mappingPrefix = "按鍵位映射",
            calibrationButtonTitle = "按鍵位校準",
            restoreDefaultLabel = "恢復預設",
            pollButtonsLabel = "主動輪詢按鍵",
            readyLabel = "準備就緒",
            usbDiagnosticsTitle = "USB 診斷",
            refreshLabel = "重新整理",
            usbHostSupportedLabel = "USB Host: 支援",
            otgHint = "部分手機需在設定中開啟 OTG 功能",
            tapDeviceToConnectHint = "點擊裝置進行連線",
            authorizedLabel = "已授權",
            authorizeLabel = "授權",
            kmboxConnectedLabel = "KMBOX 已連線",
            kmboxDisconnectedLabel = "KMBOX 未連線",
            kmboxConfigTitle = "KMBOX NET 設定",
            deviceIpFieldLabel = "裝置 IP",
            controlPortFieldLabel = "控制連接埠",
            uuidFieldLabel = "UUID (8位十六進位)",
            kmboxExampleHint = "範例：IP `192.168.2.188`，控制連接埠 `6234`，監聽連接埠建議 `6235`。",
            hotkeySwitchSuffix = "開關",
            enabledStateLabel = "已啟用",
            disabledStateLabel = "已停用",
            triggerButtonTitle = "觸發按鍵",
            autoAimTitle = "自動瞄準",
            targetSelectionModeTitle = "目標選擇模式",
            modeRecentCrosshairLabel = "最近準星",
            modeClassPriorityLabel = "類別優先",
            aimCategoryTitle = "瞄準類別",
            classPriorityTitle = "類別優先級",
            classPriorityHint = "長按拖曳調整順序",
            yOffsetTitle = "Y軸偏移",
            yOffsetHint = "0%=頭 100%=腳",
            autoFireTitle = "自動射擊",
            fireRangeTitle = "射擊範圍 (px)",
            initialDelayTitle = "初始延遲 (ms)",
            minClickTitle = "最小點擊",
            maxClickTitle = "最大點擊",
            minIntervalTitle = "間隔最小 (ms)",
            maxIntervalTitle = "間隔最大 (ms)",
            burstIntervalTitle = "連射間隔 (ms)",
            settingsTitle = "設定",
            networkTitle = "網路設定",
            networkSubtitle = "連接埠設定需與推流端一致",
            udpPortLabel = "UDP 連接埠",
            tcpPortLabel = "TCP 連接埠",
            performanceTitle = "效能設定",
            coreCountSuffix = "核心",
            inferenceThreadsLabel = "推論執行緒數",
            receiveFpsLabel = "接收幀率",
            threadHint = "提示：執行緒數並非越多越好，建議依 CPU 大核心數量設定，預設 3-4 即可。",
            receiveFpsHint = "限制接收幀率，超出部分丟棄，為推論節省效能開銷。",
            appearanceTitle = "外觀設定",
            dynamicColorTitle = "動態顏色",
            dynamicColorSubtitle = "跟隨系統桌布配色",
            languageTitle = "語言",
            languageSubtitle = "目前會立即套用到設定頁與底部導覽標籤。",
            bilibiliGuideTitle = "先去看看作者主頁",
            bilibiliGuideBody = "這是首次啟動引導。你可以先跳轉到作者的 B站主頁，返回後再點擊下方按鈕繼續進入程式。",
            bilibiliGuideOpenButton = "打開 B站主頁",
            bilibiliGuideDismissButton = "稍後再說 / 繼續進入",
            executionPathLabel = "執行路徑",
            deviceSocLabel = "裝置 SoC",
            deviceHardwareLabel = "硬體資訊",
            mediatekDirectSdkLabel = "聯發科直連 SDK"
        )
    }
}

internal fun AppTab.label(text: AppTextBundle): String {
    return when (this) {
        AppTab.Monitor -> text.tabMonitor
        AppTab.Input -> text.tabInput
        AppTab.Function -> text.tabFunction
        AppTab.About -> text.tabAbout
        AppTab.Settings -> text.tabSettings
    }
}

