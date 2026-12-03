package com.example.hrhostclone.ui.app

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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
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

@Composable
fun MainApp() {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences(AUTO_CONFIG_PREFS, Context.MODE_PRIVATE) }
    val appViewModel: AppViewModel = viewModel()
    val uiState by appViewModel.uiState.collectAsStateWithLifecycle()
    val monitorViewModel: MonitorViewModel = viewModel()
    val monitorRuntimeState by monitorViewModel.uiState.collectAsStateWithLifecycle()
    var autoConfigLoaded by remember { mutableStateOf(false) }
    var onnxReloadWatcherArmed by remember { mutableStateOf(false) }

    var currentTab by rememberSaveable { mutableStateOf(AppTab.Monitor) }
    val running = monitorRuntimeState.running
    val isUdp = uiState.isUdp
    val udpPort = uiState.udpPort
    val tcpPort = uiState.tcpPort
    val confidence = uiState.confidence
    val nms = uiState.nms
    val selectedModel = uiState.selectedModel
    val onnxNnapiEnabled = uiState.onnxNnapiEnabled
    val inferenceThreads = uiState.inferenceThreads
    val receiveFps = uiState.receiveFps
    val dynamicColor = uiState.dynamicColor
    val appLanguage = uiState.appLanguage
    val aimRangeEnabled = uiState.aimRangeEnabled
    val aimRangePercent = uiState.aimRangePercent
    val showLabelTag = uiState.showLabelTag
    val showConfidencePercent = uiState.showConfidencePercent
    val trackingEnabled = uiState.trackingEnabled
    val trackingConfirmThreshold = uiState.trackingConfirmThreshold
    val trackingVanishThreshold = uiState.trackingVanishThreshold
    val trackingMeasureNoiseR = uiState.trackingMeasureNoiseR
    val trackingVanishHeightRatio = uiState.trackingVanishHeightRatio
    val trackingStableBottomThreshold = uiState.trackingStableBottomThreshold
    val trackingEdgeMargin = uiState.trackingEdgeMargin
    val xKpInput = uiState.xKpInput
    val xKdInput = uiState.xKdInput
    val xSmoothInput = uiState.xSmoothInput
    val xDeadzoneInput = uiState.xDeadzoneInput
    val xMaxOutInput = uiState.xMaxOutInput
    val yKpInput = uiState.yKpInput
    val yKdInput = uiState.yKdInput
    val ySmoothInput = uiState.ySmoothInput
    val yDeadzoneInput = uiState.yDeadzoneInput
    val yMaxOutInput = uiState.yMaxOutInput
    val showPdOverlay = uiState.showPdOverlay
    val showDeviceDebug = uiState.showDeviceDebug
    val enableStuckHoldRecovery = uiState.enableStuckHoldRecovery
    val selectedInputBackend = uiState.selectedInputBackend
    val kmboxIp = uiState.kmboxIp
    val kmboxPort = uiState.kmboxPort
    val kmboxUuid = uiState.kmboxUuid
    val kmboxMonitorPort = uiState.kmboxMonitorPort
    var showBilibiliGuide by rememberSaveable { mutableStateOf(false) }
    val text = appTextBundle(appLanguage)

    val modelOptions = remember { mutableStateListOf<ModelEntry>() }
    val onnxRuntimeLogs = monitorRuntimeState.inferenceLogs
    val hotkeys = uiState.hotkeys

    val stats = monitorRuntimeState.stats

    fun refreshModels() {
        modelOptions.clear()
        modelOptions.addAll(monitorViewModel.scanModels())
        if (modelOptions.none { it.name == selectedModel }) {
            appViewModel.update { it.copy(selectedModel = modelOptions.firstOrNull()?.name.orEmpty()) }
        }
    }

    fun initModelIfNeeded(modelName: String, silent: Boolean = false) {
        val entry = modelOptions.firstOrNull { it.name == modelName } ?: return
        val result = monitorViewModel.loadModel(entry, inferenceThreads, onnxNnapiEnabled)
        if (!silent) Toast.makeText(context, result.message, Toast.LENGTH_SHORT).show()
    }

    fun buildConfigJson(): JSONObject = JSONObject(appViewModel.exportJson())

    fun applyConfig(root: JSONObject) {
        appViewModel.importJson(root.toString())
        refreshModels()
    }

    val importModelLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val fileName = monitorViewModel.importModel(uri)
        if (fileName == null) {
            Toast.makeText(context, "导入模型失败", Toast.LENGTH_SHORT).show()
            return@rememberLauncherForActivityResult
        }
        refreshModels()
        val base = fileName.substringBeforeLast('.', fileName)
        val best = modelOptions.firstOrNull { it.name.startsWith(base) } ?: modelOptions.firstOrNull { it.name == fileName }
        if (best != null) {
            appViewModel.update { it.copy(selectedModel = best.name) }
            initModelIfNeeded(best.name)
        }
        Toast.makeText(context, "已导入模型: $fileName", Toast.LENGTH_SHORT).show()
    }

    val exportConfigLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val root = buildConfigJson()
        val ok = runCatching {
            context.contentResolver.openOutputStream(uri)?.use { it.write(root.toString(2).toByteArray()) } != null
        }.getOrDefault(false)
        Toast.makeText(context, if (ok) "导出成功" else "导出失败", Toast.LENGTH_SHORT).show()
    }

    val importConfigLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val text = runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
        }.getOrNull()
        if (text.isNullOrBlank()) {
            Toast.makeText(context, "导入失败：文件为空", Toast.LENGTH_SHORT).show()
            return@rememberLauncherForActivityResult
        }
        val root = runCatching { JSONObject(text) }.getOrNull()
        if (root == null) {
            Toast.makeText(context, "导入失败：格式不正确", Toast.LENGTH_SHORT).show()
            return@rememberLauncherForActivityResult
        }
        applyConfig(root)
        Toast.makeText(context, "导入成功", Toast.LENGTH_SHORT).show()
    }

    LaunchedEffect(Unit) {
        refreshModels()
        showBilibiliGuide = !prefs.getBoolean(BILIBILI_GUIDE_DISMISSED_KEY, false)
        autoConfigLoaded = true
    }

    val activePort = if (isUdp) udpPort.toIntOrNull()?.coerceIn(1, 65535) ?: 7878 else tcpPort.toIntOrNull()?.coerceIn(1, 65535) ?: 7878

    LaunchedEffect(autoConfigLoaded, selectedModel, modelOptions.map { it.name }) {
        if (!autoConfigLoaded) return@LaunchedEffect
        if (isNoModelSelected(selectedModel)) return@LaunchedEffect
        initModelIfNeeded(selectedModel, silent = true)
    }
    LaunchedEffect(autoConfigLoaded, inferenceThreads, onnxNnapiEnabled) {
        if (!autoConfigLoaded) return@LaunchedEffect
        if (!onnxReloadWatcherArmed) {
            onnxReloadWatcherArmed = true
            return@LaunchedEffect
        }
        val entry = modelOptions.firstOrNull { it.name == selectedModel } ?: return@LaunchedEffect
        if (entry.kind != ModelKind.ONNX || entry.filePath.isNullOrBlank()) return@LaunchedEffect
        initModelIfNeeded(selectedModel, silent = true)
    }

    HXHostTheme(dynamicColor = dynamicColor) {
        Scaffold(
            bottomBar = {
                NavigationBar(containerColor = Color.White) {
                    AppTab.entries.forEach { tab ->
                        val label = tab.label(text)
                        NavigationBarItem(
                            selected = currentTab == tab,
                            onClick = { currentTab = tab },
                            icon = { Icon(tab.icon, label) },
                            label = { Text(label, fontSize = 10.sp) },
                            colors = NavigationBarItemDefaults.colors(indicatorColor = Color(0xFFEEEEEE))
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(Modifier.fillMaxSize().padding(innerPadding).background(Color(0xFFF5F5F5))) {
                when (currentTab) {
                    AppTab.Monitor -> MonitorScreen(
                        text = text,
                        running = running,
                        stats = stats,
                        isUdp = isUdp,
                        udpPort = udpPort,
                        tcpPort = tcpPort,
                        activePort = activePort,
                        confidence = confidence,
                        nms = nms,
                        showLabelTag = showLabelTag,
                        showConfidencePercent = showConfidencePercent,
                        selectedModel = selectedModel,
                        onnxNnapiEnabled = onnxNnapiEnabled,
                        onnxRuntimeLogs = onnxRuntimeLogs,
                        modelNames = modelOptions.map { it.name },
                        onToggleRun = monitorViewModel::setRunning,
                        onProtocolChange = { value -> appViewModel.update { it.copy(isUdp = value) } },
                        onConfidenceChange = { value -> appViewModel.update { it.copy(confidence = value) } },
                        onNmsChange = { value -> appViewModel.update { it.copy(nms = value) } },
                        onShowLabelTagChange = { value -> appViewModel.update { it.copy(showLabelTag = value) } },
                        onShowConfidencePercentChange = { value -> appViewModel.update { it.copy(showConfidencePercent = value) } },
                        onSelectModel = { value -> appViewModel.update { it.copy(selectedModel = value) }; initModelIfNeeded(value) },
                        onOnnxNnapiEnabledChange = { value -> appViewModel.update { it.copy(onnxNnapiEnabled = value) } },
                        onClearOnnxLogs = monitorViewModel::clearInferenceLogs,
                        onImportModel = { importModelLauncher.launch(arrayOf("*/*")) },
                        onExportConfig = { exportConfigLauncher.launch("hx_host_config.json") },
                        onImportConfig = { importConfigLauncher.launch(arrayOf("application/json", "text/plain")) }
                    )
                    AppTab.Input -> InputControlScreen(
                        text = text,
                        hotkeys = hotkeys,
                        aimRangeEnabled = aimRangeEnabled,
                        aimRangePercent = aimRangePercent,
                        xKp = xKpInput,
                        xKd = xKdInput,
                        xSmooth = xSmoothInput,
                        xDeadzone = xDeadzoneInput,
                        xMaxOut = xMaxOutInput,
                        yKp = yKpInput,
                        yKd = yKdInput,
                        ySmooth = ySmoothInput,
                        yDeadzone = yDeadzoneInput,
                        yMaxOut = yMaxOutInput,
                        showPdOverlay = showPdOverlay,
                        showDeviceDebug = showDeviceDebug,
                        enableStuckHoldRecovery = enableStuckHoldRecovery,
                        selectedInputBackend = selectedInputBackend,
                        kmboxIp = kmboxIp,
                        kmboxPort = kmboxPort,
                        kmboxUuid = kmboxUuid,
                        kmboxMonitorPort = kmboxMonitorPort,
                        onHotkeyChanged = appViewModel::updateHotkey,
                        onAimRangeEnabledChange = { value -> appViewModel.update { it.copy(aimRangeEnabled = value) } },
                        onAimRangePercentChange = { value -> appViewModel.update { it.copy(aimRangePercent = value.coerceIn(0f, 100f)) } },
                        onXKpChange = { value -> appViewModel.update { it.copy(xKpInput = filterDecimalInput(value)) } },
                        onXKdChange = { value -> appViewModel.update { it.copy(xKdInput = filterDecimalInput(value)) } },
                        onXSmoothChange = { value -> appViewModel.update { it.copy(xSmoothInput = filterDecimalInput(value)) } },
                        onXDeadzoneChange = { value -> appViewModel.update { it.copy(xDeadzoneInput = filterIntInput(value)) } },
                        onXMaxOutChange = { value -> appViewModel.update { it.copy(xMaxOutInput = filterIntInput(value)) } },
                        onYKpChange = { value -> appViewModel.update { it.copy(yKpInput = filterDecimalInput(value)) } },
                        onYKdChange = { value -> appViewModel.update { it.copy(yKdInput = filterDecimalInput(value)) } },
                        onYSmoothChange = { value -> appViewModel.update { it.copy(ySmoothInput = filterDecimalInput(value)) } },
                        onYDeadzoneChange = { value -> appViewModel.update { it.copy(yDeadzoneInput = filterIntInput(value)) } },
                        onYMaxOutChange = { value -> appViewModel.update { it.copy(yMaxOutInput = filterIntInput(value)) } },
                        onShowPdOverlayChange = { value -> appViewModel.update { it.copy(showPdOverlay = value) } },
                        onShowDeviceDebugChange = { value -> appViewModel.update { it.copy(showDeviceDebug = value) } },
                        onEnableStuckHoldRecoveryChange = { value -> appViewModel.update { it.copy(enableStuckHoldRecovery = value) } },
                        onSelectedInputBackendChange = { value -> appViewModel.update { it.copy(selectedInputBackend = value) } },
                        onKmboxIpChange = { value -> appViewModel.update { it.copy(kmboxIp = value.trim()) } },
                        onKmboxPortChange = { value -> appViewModel.update { it.copy(kmboxPort = filterIntInput(value)) } },
                        onKmboxUuidChange = { value ->
                            val normalized = value.uppercase(Locale.US)
                                .filter { ch -> ch.isDigit() || ch in 'A'..'F' }
                                .take(8)
                            appViewModel.update { it.copy(kmboxUuid = normalized) }
                        },
                        onKmboxMonitorPortChange = { value -> appViewModel.update { it.copy(kmboxMonitorPort = filterIntInput(value)) } }
                    )
                    AppTab.Function -> FunctionScreen(
                        text = text,
                        trackingEnabled = trackingEnabled,
                        confirmThreshold = trackingConfirmThreshold,
                        vanishThreshold = trackingVanishThreshold,
                        measureNoiseR = trackingMeasureNoiseR,
                        vanishHeightRatio = trackingVanishHeightRatio,
                        stableBottomThreshold = trackingStableBottomThreshold,
                        edgeMargin = trackingEdgeMargin,
                        onTrackingEnabledChange = { value -> appViewModel.update { it.copy(trackingEnabled = value) } },
                        onConfirmThresholdChange = { value -> appViewModel.update { it.copy(trackingConfirmThreshold = value) } },
                        onVanishThresholdChange = { value -> appViewModel.update { it.copy(trackingVanishThreshold = value) } },
                        onMeasureNoiseRChange = { value -> appViewModel.update { it.copy(trackingMeasureNoiseR = value) } },
                        onVanishHeightRatioChange = { value -> appViewModel.update { it.copy(trackingVanishHeightRatio = value) } },
                        onStableBottomThresholdChange = { value -> appViewModel.update { it.copy(trackingStableBottomThreshold = value) } },
                        onEdgeMarginChange = { value -> appViewModel.update { it.copy(trackingEdgeMargin = value) } }
                    )
                    AppTab.About -> AboutScreen(text = text)
                    AppTab.Settings -> SettingsScreen(
                        text = text,
                        selectedLanguage = appLanguage,
                        udpPort = udpPort,
                        tcpPort = tcpPort,
                        inferenceThreads = inferenceThreads,
                        receiveFps = receiveFps,
                        dynamicColor = dynamicColor,
                        onLanguageChange = { value -> appViewModel.update { it.copy(appLanguage = value) } },
                        onUdpPort = { value -> appViewModel.update { it.copy(udpPort = value.filter(Char::isDigit)) } },
                        onTcpPort = { value -> appViewModel.update { it.copy(tcpPort = value.filter(Char::isDigit)) } },
                        onInferenceThreadsChange = { value -> appViewModel.update { it.copy(inferenceThreads = value) } },
                        onReceiveFpsChange = { value -> appViewModel.update { it.copy(receiveFps = value) } },
                        onDynamicColorChange = { value -> appViewModel.update { it.copy(dynamicColor = value) } }
                    )
                }
                if (showBilibiliGuide) {
                    BilibiliGuideOverlay(
                        text = text,
                        onOpenHomepage = {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(BILIBILI_SPACE_URL))
                            runCatching { context.startActivity(intent) }
                                .onFailure {
                                    Toast.makeText(context, "无法打开链接", Toast.LENGTH_SHORT).show()
                                }
                        },
                        onDismiss = {
                            showBilibiliGuide = false
                            prefs.edit().putBoolean(BILIBILI_GUIDE_DISMISSED_KEY, true).apply()
                        }
                    )
                }
            }
        }
    }
}

