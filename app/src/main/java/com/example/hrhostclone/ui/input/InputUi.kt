package com.example.hrhostclone.ui.input

import android.app.PendingIntent
import androidx.core.content.ContextCompat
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun InputControlScreen(
    text: AppTextBundle,
    hotkeys: List<HotkeyConfig>,
    aimRangeEnabled: Boolean,
    aimRangePercent: Float,
    xKp: String,
    xKd: String,
    xSmooth: String,
    xDeadzone: String,
    xMaxOut: String,
    yKp: String,
    yKd: String,
    ySmooth: String,
    yDeadzone: String,
    yMaxOut: String,
    showPdOverlay: Boolean,
    showDeviceDebug: Boolean,
    enableStuckHoldRecovery: Boolean,
    selectedInputBackend: InputBackend,
    kmboxIp: String,
    kmboxPort: String,
    kmboxUuid: String,
    kmboxMonitorPort: String,
    onHotkeyChanged: (Int, HotkeyConfig) -> Unit,
    onAimRangeEnabledChange: (Boolean) -> Unit,
    onAimRangePercentChange: (Float) -> Unit,
    onXKpChange: (String) -> Unit,
    onXKdChange: (String) -> Unit,
    onXSmoothChange: (String) -> Unit,
    onXDeadzoneChange: (String) -> Unit,
    onXMaxOutChange: (String) -> Unit,
    onYKpChange: (String) -> Unit,
    onYKdChange: (String) -> Unit,
    onYSmoothChange: (String) -> Unit,
    onYDeadzoneChange: (String) -> Unit,
    onYMaxOutChange: (String) -> Unit,
    onShowPdOverlayChange: (Boolean) -> Unit,
    onShowDeviceDebugChange: (Boolean) -> Unit,
    onEnableStuckHoldRecoveryChange: (Boolean) -> Unit,
    onSelectedInputBackendChange: (InputBackend) -> Unit,
    onKmboxIpChange: (String) -> Unit,
    onKmboxPortChange: (String) -> Unit,
    onKmboxUuidChange: (String) -> Unit,
    onKmboxMonitorPortChange: (String) -> Unit
) {
    val tabs = listOf(
        text.deviceConnectionTab,
        text.hotkeyName(1),
        text.hotkeyName(2),
        text.hotkeyName(3),
        text.controlParametersTab
    )
    val pagerState = rememberPagerState(pageCount = { tabs.size })
    val scope = rememberCoroutineScope()

    Column(Modifier.fillMaxSize()) {
        Text(text.inputControlTitle, fontSize = 32.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 8.dp))
        TabRow(
            selectedTabIndex = pagerState.currentPage,
            containerColor = Color(0xFFF5F5F5),
            divider = { HorizontalDivider(color = Color(0xFFE2E2E2)) },
            indicator = { tabPositions ->
                val page = pagerState.currentPage
                if (page < tabPositions.size) {
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[page]),
                        color = Color(0xFF737373),
                        height = 2.dp
                    )
                }
            }
        ) {
            tabs.forEachIndexed { i, t ->
                Tab(
                    selected = pagerState.currentPage == i,
                    onClick = { scope.launch { pagerState.animateScrollToPage(i) } },
                    text = {
                        Text(
                            t,
                            fontSize = 15.sp,
                            color = if (pagerState.currentPage == i) Color(0xFF2C2C2C) else Color(0xFF575757),
                            fontWeight = if (pagerState.currentPage == i) FontWeight.SemiBold else FontWeight.Normal
                        )
                    }
                )
            }
        }
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            userScrollEnabled = true
        ) { page ->
            Column(
                Modifier.fillMaxSize().padding(14.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (page) {
                    0 -> DeviceConnectTab(
                        text = text,
                        selectedInputBackend = selectedInputBackend,
                        kmboxIp = kmboxIp,
                        kmboxPort = kmboxPort,
                        kmboxUuid = kmboxUuid,
                        kmboxMonitorPort = kmboxMonitorPort,
                        showDeviceDebug = showDeviceDebug,
                        enableStuckHoldRecovery = enableStuckHoldRecovery,
                        onSelectedInputBackendChange = onSelectedInputBackendChange,
                        onKmboxIpChange = onKmboxIpChange,
                        onKmboxPortChange = onKmboxPortChange,
                        onKmboxUuidChange = onKmboxUuidChange,
                        onKmboxMonitorPortChange = onKmboxMonitorPortChange,
                        onShowDeviceDebugChange = onShowDeviceDebugChange,
                        onEnableStuckHoldRecoveryChange = onEnableStuckHoldRecoveryChange
                    )
                    1, 2, 3 -> {
                        val idx = page - 1
                        val hotkeyName = text.hotkeyName(idx + 1)
                        val cfg = hotkeys.getOrElse(idx) { HotkeyConfig(hotkeyName) }
                        HotkeyTab(text = text, cfg = cfg.copy(name = hotkeyName)) {
                            onHotkeyChanged(idx, it.copy(name = hotkeyName))
                        }
                    }
                    else -> ControlParamTab(
                        text = text,
                        aimRangeEnabled = aimRangeEnabled,
                        aimRangePercent = aimRangePercent,
                        xKp = xKp,
                        xKd = xKd,
                        xSmooth = xSmooth,
                        xDeadzone = xDeadzone,
                        xMaxOut = xMaxOut,
                        yKp = yKp,
                        yKd = yKd,
                        ySmooth = ySmooth,
                        yDeadzone = yDeadzone,
                        yMaxOut = yMaxOut,
                        showPdOverlay = showPdOverlay,
                        showDeviceDebug = showDeviceDebug,
                        enableStuckHoldRecovery = enableStuckHoldRecovery,
                        onAimRangeEnabledChange = onAimRangeEnabledChange,
                        onAimRangePercentChange = onAimRangePercentChange,
                        onXKpChange = onXKpChange,
                        onXKdChange = onXKdChange,
                        onXSmoothChange = onXSmoothChange,
                        onXDeadzoneChange = onXDeadzoneChange,
                        onXMaxOutChange = onXMaxOutChange,
                        onYKpChange = onYKpChange,
                        onYKdChange = onYKdChange,
                        onYSmoothChange = onYSmoothChange,
                        onYDeadzoneChange = onYDeadzoneChange,
                        onYMaxOutChange = onYMaxOutChange,
                        onShowPdOverlayChange = onShowPdOverlayChange,
                        onShowDeviceDebugChange = onShowDeviceDebugChange,
                        onEnableStuckHoldRecoveryChange = onEnableStuckHoldRecoveryChange
                    )
                }
            }
        }
    }
}

@Composable
internal fun DeviceConnectTab(
    text: AppTextBundle,
    selectedInputBackend: InputBackend,
    kmboxIp: String,
    kmboxPort: String,
    kmboxUuid: String,
    kmboxMonitorPort: String,
    showDeviceDebug: Boolean,
    enableStuckHoldRecovery: Boolean,
    onSelectedInputBackendChange: (InputBackend) -> Unit,
    onKmboxIpChange: (String) -> Unit,
    onKmboxPortChange: (String) -> Unit,
    onKmboxUuidChange: (String) -> Unit,
    onKmboxMonitorPortChange: (String) -> Unit,
    onShowDeviceDebugChange: (Boolean) -> Unit,
    onEnableStuckHoldRecoveryChange: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val usbManager = remember(context) { context.getSystemService(Context.USB_SERVICE) as? UsbManager }
    val makcuLinkState by MakcuLinkRuntime.state.collectAsState()
    val kmboxLinkState by KmboxNetRuntime.state.collectAsState()
    val linkState = if (selectedInputBackend == InputBackend.MakcuUsb) makcuLinkState else kmboxLinkState
    var usbDevices by remember { mutableStateOf(listOf<UsbDevice>()) }
    var selectedDeviceId by rememberSaveable { mutableIntStateOf(-1) }
    var drawDelayMs by rememberSaveable { mutableFloatStateOf(MakcuTestConfig.drawStepDelayMs.toFloat()) }
    var calibrationRunning by rememberSaveable { mutableStateOf(false) }
    var calibrationStep by rememberSaveable { mutableIntStateOf(0) }
    var calibrationWaitRelease by rememberSaveable { mutableStateOf(true) }
    var calibrationPrevRawMask by rememberSaveable { mutableIntStateOf(0) }
    var calibrationReleaseDeadlineMs by rememberSaveable { mutableLongStateOf(0L) }
    var calibrationMessage by rememberSaveable { mutableStateOf("") }
    var mappingRevision by rememberSaveable { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    val panelColor = Color(0xFFEFEFEF)
    val mouseLabels = remember(text.language) { List(MOUSE_BUTTON_INDICATORS.size) { index -> text.mouseButtonLabel(index) } }
    val pressedJoiner = if (text.language == AppLanguage.English) ", " else "、"
    val permissionIntent = remember(context) {
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // UsbManager.requestPermission may attach extras at send time on some ROMs.
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        PendingIntent.getBroadcast(
            context,
            1001,
            Intent(USB_PERMISSION_ACTION).setPackage(context.packageName),
            flags
        )
    }
    LaunchedEffect(context) {
        MouseButtonMapper.ensureLoaded(context)
        mappingRevision++
    }
    LaunchedEffect(drawDelayMs) {
        MakcuTestConfig.drawStepDelayMs = drawDelayMs.roundToInt().coerceIn(2, 22).toLong()
    }

    Text(text.inputBackendTitle, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color(0xFF4A4A4A))
    InputSegmentedControl(
        options = InputBackend.entries.map { it.label },
        selectedIndex = InputBackend.entries.indexOf(selectedInputBackend).coerceAtLeast(0),
        onSelect = { index -> onSelectedInputBackendChange(InputBackend.entries[index]) },
        fontSize = 13.sp
    )

    if (selectedInputBackend == InputBackend.KmboxNet) {
        KmboxNetConnectTab(
            text = text,
            kmboxIp = kmboxIp,
            kmboxPort = kmboxPort,
            kmboxUuid = kmboxUuid,
            kmboxMonitorPort = kmboxMonitorPort,
            drawDelayMs = drawDelayMs,
            showDeviceDebug = showDeviceDebug,
            enableStuckHoldRecovery = enableStuckHoldRecovery,
            linkState = linkState,
            onKmboxIpChange = onKmboxIpChange,
            onKmboxPortChange = onKmboxPortChange,
            onKmboxUuidChange = onKmboxUuidChange,
            onKmboxMonitorPortChange = onKmboxMonitorPortChange,
            onDrawDelayChange = { drawDelayMs = it },
            onShowDeviceDebugChange = onShowDeviceDebugChange,
            onEnableStuckHoldRecoveryChange = onEnableStuckHoldRecoveryChange
        )
        return
    }

    fun refreshUsbDevices(): List<UsbDevice> {
        val latest = runCatching { usbManager?.deviceList?.values?.toList().orEmpty().sortedBy { it.deviceId } }.getOrDefault(emptyList())
        usbDevices = latest
        val keepCurrent = latest.any { it.deviceId == selectedDeviceId && (usbManager?.hasPermission(it) == true) }
        if (!keepCurrent) {
            selectedDeviceId = latest.firstOrNull { usbManager?.hasPermission(it) == true }?.deviceId ?: -1
        }
        return latest
    }

    fun requestPermission(device: UsbDevice) {
        if (usbManager?.hasPermission(device) == true) {
            selectedDeviceId = device.deviceId
            return
        }
        runCatching {
            usbManager?.requestPermission(device, permissionIntent)
        }.onFailure { t ->
            val detail = t.message?.take(80)?.ifBlank { null } ?: t.javaClass.simpleName
            val status = when (text.language) {
                AppLanguage.English -> "USB permission request exception: $detail"
                AppLanguage.SimplifiedChinese -> "USB 授权请求异常: $detail"
                AppLanguage.TraditionalChinese -> "USB 授權請求異常: $detail"
            }
            MakcuLinkRuntime.updateStatus(status)
            Toast.makeText(context, status, Toast.LENGTH_SHORT).show()
        }
    }

    fun tryAutoPermission(devices: List<UsbDevice>) {
        val target = devices.firstOrNull { usbManager?.hasPermission(it) != true } ?: return
        requestPermission(target)
    }

    fun sendDrawPattern(pattern: MakcuDrawPattern) {
        val manager = usbManager ?: run {
            Toast.makeText(
                context,
                when (text.language) {
                    AppLanguage.English -> "USB manager is not available on this device"
                    AppLanguage.SimplifiedChinese -> "当前设备不支持 USB 管理器"
                    AppLanguage.TraditionalChinese -> "目前裝置不支援 USB 管理器"
                },
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        if (calibrationRunning) {
            calibrationRunning = false
            calibrationWaitRelease = true
            calibrationPrevRawMask = 0
            calibrationMessage = when (text.language) {
                AppLanguage.English -> "Calibration stopped, starting trajectory test"
                AppLanguage.SimplifiedChinese -> "已停止校准，开始轨迹测试"
                AppLanguage.TraditionalChinese -> "已停止校準，開始軌跡測試"
            }
            MakcuLinkRuntime.recoverMakcuAfterCalibration()
        }
        val activeDeviceId = if (selectedDeviceId >= 0) selectedDeviceId else linkState.deviceId
        val device = usbDevices.firstOrNull { it.deviceId == activeDeviceId && manager.hasPermission(it) } ?: run {
            Toast.makeText(
                context,
                when (text.language) {
                    AppLanguage.English -> "No connected USB device can send commands"
                    AppLanguage.SimplifiedChinese -> "未连接可发送命令的 USB 设备"
                    AppLanguage.TraditionalChinese -> "未連線可發送命令的 USB 裝置"
                },
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        val session = MakcuLinkRuntime.session()
        scope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    if (MakcuSerialEngine.isConnected()) {
                        MakcuSerialEngine.sendCommandExact("km.bypass(0)")
                        MakcuSerialEngine.sendCommandExact("bypass(0)")
                        MakcuSerialEngine.primeButtonsStream()
                    }
                    if (MakcuSerialEngine.isConnected()) {
                        sendMakcuDrawPatternSerial(pattern)
                    } else if (session != null && session.isHandshakeVerified) {
                        val direct = sendMakcuDrawPattern(session, pattern)
                        if (direct.success) direct else sendMakcuDrawPatternBroadcast(manager, device, pattern, preferred = session)
                    } else {
                        sendMakcuDrawPatternBroadcast(manager, device, pattern, preferred = session)
                    }
                }
                val status = if (result.success) text.lastSentStatus(result.message) else text.sendFailedStatus(result.message)
                MakcuLinkRuntime.updateStatus(status)
                Toast.makeText(context, status, Toast.LENGTH_SHORT).show()
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (t: Throwable) {
                val detail = t.message?.take(80)?.ifBlank { null } ?: t.javaClass.simpleName
                val status = text.sendExceptionStatus(detail)
                MakcuLinkRuntime.updateStatus(status)
                Toast.makeText(context, status, Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun startCalibration() {
        if (!linkState.connected) {
            Toast.makeText(
                context,
                when (text.language) {
                    AppLanguage.English -> "Connect the MAKCU device first"
                    AppLanguage.SimplifiedChinese -> "请先连接 MAKCU 设备"
                    AppLanguage.TraditionalChinese -> "請先連線 MAKCU 裝置"
                },
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        calibrationRunning = true
        calibrationStep = 0
        calibrationWaitRelease = true
        calibrationPrevRawMask = linkState.rawButtonMask and 0xFFFF
        calibrationReleaseDeadlineMs = System.currentTimeMillis() + 1300L
        calibrationMessage = when (text.language) {
            AppLanguage.English -> "Calibration started: release buttons first (continues automatically if not zero)"
            AppLanguage.SimplifiedChinese -> "校准开始: 先松开按键(若无法归零会自动继续)"
            AppLanguage.TraditionalChinese -> "校準開始: 先鬆開按鍵(若無法歸零會自動繼續)"
        }
        MakcuLinkRuntime.requestButtonsSnapshot()
    }

    fun stopCalibration(msg: String) {
        calibrationRunning = false
        calibrationWaitRelease = true
        calibrationMessage = msg
        calibrationPrevRawMask = 0
        MakcuLinkRuntime.recoverMakcuAfterCalibration()
    }

    fun connectSelectedDevice() {
        val manager = usbManager ?: return
        val device = usbDevices.firstOrNull { it.deviceId == selectedDeviceId && manager.hasPermission(it) }
            ?: usbDevices.firstOrNull { it.deviceId == linkState.deviceId && manager.hasPermission(it) }
            ?: usbDevices.firstOrNull { manager.hasPermission(it) }
            ?: run {
            MakcuLinkRuntime.updateStatus(
                when (text.language) {
                    AppLanguage.English -> "No connectable device found or permission is missing"
                    AppLanguage.SimplifiedChinese -> "未找到可连接设备或尚未授权"
                    AppLanguage.TraditionalChinese -> "未找到可連線裝置或尚未授權"
                }
            )
            return
        }
        selectedDeviceId = device.deviceId
        scope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    MakcuLinkRuntime.connect(manager, device)
                }
            }.onFailure { t ->
                val detail = t.message?.take(80)?.ifBlank { null } ?: t.javaClass.simpleName
                val status = when (text.language) {
                    AppLanguage.English -> "Connection exception: $detail"
                    AppLanguage.SimplifiedChinese -> "连接异常: $detail"
                    AppLanguage.TraditionalChinese -> "連線異常: $detail"
                }
                MakcuLinkRuntime.updateStatus(status)
                Toast.makeText(context, status, Toast.LENGTH_SHORT).show()
            }
        }
    }

    DisposableEffect(context, usbManager) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                runCatching {
                    when (intent?.action) {
                        USB_PERMISSION_ACTION -> {
                            val granted = intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false)
                            val latest = refreshUsbDevices()
                            if (granted) {
                                val preferred = latest.firstOrNull { it.deviceId == selectedDeviceId && (usbManager?.hasPermission(it) == true) }
                                    ?: latest.firstOrNull { usbManager?.hasPermission(it) == true }
                                if (preferred != null) {
                                    selectedDeviceId = preferred.deviceId
                                }
                                MakcuLinkRuntime.updateStatus(
                                    when (text.language) {
                                        AppLanguage.English -> "USB permission granted, tap connect"
                                        AppLanguage.SimplifiedChinese -> "USB 授权成功，请点击连接"
                                        AppLanguage.TraditionalChinese -> "USB 授權成功，請點擊連線"
                                    }
                                )
                                Toast.makeText(
                                    context,
                                    when (text.language) {
                                        AppLanguage.English -> "USB permission granted"
                                        AppLanguage.SimplifiedChinese -> "USB 授权成功"
                                        AppLanguage.TraditionalChinese -> "USB 授權成功"
                                    },
                                    Toast.LENGTH_SHORT
                                ).show()
                            } else {
                                Toast.makeText(
                                    context,
                                    when (text.language) {
                                        AppLanguage.English -> "USB permission denied"
                                        AppLanguage.SimplifiedChinese -> "USB 授权被拒绝"
                                        AppLanguage.TraditionalChinese -> "USB 授權被拒絕"
                                    },
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                        UsbManager.ACTION_USB_DEVICE_ATTACHED -> {
                            val attached = intentUsbDevice(intent)
                            val latest = refreshUsbDevices()
                            if (attached != null && usbManager?.hasPermission(attached) != true) {
                                requestPermission(attached)
                            } else {
                                tryAutoPermission(latest)
                            }
                        }
                        UsbManager.ACTION_USB_DEVICE_DETACHED -> {
                            refreshUsbDevices()
                        }
                    }
                }.onFailure { t ->
                    val detail = t.message?.take(80)?.ifBlank { null } ?: t.javaClass.simpleName
                    val status = when (text.language) {
                        AppLanguage.English -> "USB broadcast exception: $detail"
                        AppLanguage.SimplifiedChinese -> "USB 广播异常: $detail"
                        AppLanguage.TraditionalChinese -> "USB 廣播異常: $detail"
                    }
                    MakcuLinkRuntime.updateStatus(status)
                    Toast.makeText(context, status, Toast.LENGTH_SHORT).show()
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(USB_PERMISSION_ACTION)
            addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED)
            addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            ContextCompat.registerReceiver(
                context,
                receiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
        }
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    LaunchedEffect(Unit) {
        val latest = refreshUsbDevices()
        tryAutoPermission(latest)
    }

    val usbCount = usbDevices.size
    LaunchedEffect(linkState.deviceId) {
        if (linkState.deviceId >= 0) selectedDeviceId = linkState.deviceId
    }
    val selectedDevice = usbDevices.firstOrNull { it.deviceId == selectedDeviceId && (usbManager?.hasPermission(it) == true) }
        ?: usbDevices.firstOrNull { it.deviceId == linkState.deviceId && (usbManager?.hasPermission(it) == true) }
    val connected = linkState.connected
    val rawMaskHex = "0x${(linkState.rawButtonMask and 0xFFFF).toString(16).uppercase(Locale.US)}"
    val mappedMaskHex = "0x${(linkState.buttonMask and 0x1F).toString(16).uppercase(Locale.US)}"
    LaunchedEffect(usbDevices.map { it.deviceId }, linkState.deviceId) {
        if (linkState.deviceId >= 0 && usbDevices.none { it.deviceId == linkState.deviceId }) {
            MakcuLinkRuntime.disconnect(
                reason = when (text.language) {
                    AppLanguage.English -> "Device disconnected"
                    AppLanguage.SimplifiedChinese -> "设备已断开"
                    AppLanguage.TraditionalChinese -> "裝置已斷開"
                }
            )
        }
    }
    LaunchedEffect(connected) {
        if (!connected && calibrationRunning) {
            stopCalibration(
                when (text.language) {
                    AppLanguage.English -> "Connection lost, calibration stopped"
                    AppLanguage.SimplifiedChinese -> "连接已断开，校准中止"
                    AppLanguage.TraditionalChinese -> "連線已斷開，校準中止"
                }
            )
        }
    }
    LaunchedEffect(calibrationRunning, connected, calibrationWaitRelease) {
        if (!calibrationRunning || !connected) return@LaunchedEffect
        while (isActive && calibrationRunning && connected) {
            MakcuLinkRuntime.requestButtonsSnapshot()
            delay(if (calibrationWaitRelease) 90 else 55)
        }
    }
    LaunchedEffect(calibrationRunning, calibrationStep, calibrationWaitRelease, linkState.rawButtonMask, connected) {
        if (!calibrationRunning || !connected) return@LaunchedEffect
        if (calibrationStep >= MOUSE_BUTTON_INDICATORS.size) {
            stopCalibration(
                when (text.language) {
                    AppLanguage.English -> "Button calibration completed"
                    AppLanguage.SimplifiedChinese -> "按键位校准完成"
                    AppLanguage.TraditionalChinese -> "按鍵位校準完成"
                }
            )
            return@LaunchedEffect
        }
        val rawMask = linkState.rawButtonMask and 0xFFFF
        if (calibrationWaitRelease) {
            val now = System.currentTimeMillis()
            if (rawMask == 0 || now >= calibrationReleaseDeadlineMs) {
                calibrationWaitRelease = false
                calibrationMessage = text.calibrationPressButtonMessage(mouseLabels[calibrationStep])
                calibrationPrevRawMask = rawMask
            }
            return@LaunchedEffect
        }
        val risingMask = rawMask and calibrationPrevRawMask.inv()
        calibrationPrevRawMask = rawMask
        if (risingMask == 0) return@LaunchedEffect
        val usedBits = MouseButtonMapper.snapshot()
            .take(calibrationStep)
            .fold(0) { acc, bit -> acc or (bit and 0xFFFF) }
        val capturedBit = pickPrimaryRawButtonBit(risingMask, usedBits)
        if (capturedBit == 0) return@LaunchedEffect
        val saved = MouseButtonMapper.setRawBitForLogical(context, calibrationStep, capturedBit)
        val label = mouseLabels[calibrationStep]
        if (saved) {
            mappingRevision++
            calibrationStep++
            calibrationWaitRelease = true
            calibrationReleaseDeadlineMs = System.currentTimeMillis() + 1300L
            calibrationMessage = text.calibrationRecordedMessage(label, "0x${capturedBit.toString(16).uppercase(Locale.US)}")
            if (calibrationStep >= MOUSE_BUTTON_INDICATORS.size) {
                stopCalibration(
                    when (text.language) {
                        AppLanguage.English -> "Button calibration completed"
                        AppLanguage.SimplifiedChinese -> "按键位校准完成"
                        AppLanguage.TraditionalChinese -> "按鍵位校準完成"
                    }
                )
            }
        } else {
            calibrationMessage = text.calibrationRecordFailedMessage(label)
        }
    }

    Card(colors = CardDefaults.cardColors(containerColor = panelColor), shape = RoundedCornerShape(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("●", color = if (connected) Color(0xFF4CAF50) else Color(0xFFC5C5C5), fontSize = 14.sp)
            Spacer(Modifier.width(10.dp))
            Text(if (connected) text.connectedLabel else text.disconnectedLabel, fontWeight = FontWeight.SemiBold, color = Color(0xFF4A4A4A), fontSize = 16.sp)
        }
    }

    if (selectedDevice != null) {
        Card(colors = CardDefaults.cardColors(containerColor = panelColor), shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(if (connected) text.connectedDeviceTitle else text.currentDeviceTitle, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color(0xFF333333))
                    if (connected) {
                        IconButton(onClick = {
                            selectedDeviceId = -1
                            MakcuLinkRuntime.disconnect(reason = text.disconnectLabel)
                        }, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Default.LinkOff, null, tint = Color(0xFFD32F2F))
                        }
                    } else {
                        TextButton(onClick = { connectSelectedDevice() }) {
                            Text(text.connectLabel, color = Color(0xFF2E7D32), fontSize = 12.sp)
                        }
                    }
                }
                Text(usbConnectedName(selectedDevice), fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = Color(0xFF333333))
                Text(usbVidPid(selectedDevice), fontSize = 12.sp, color = Color(0xFF666666))
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = panelColor), shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(text.deviceMonitorTestTitle, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color(0xFF333333))

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    MOUSE_BUTTON_INDICATORS.forEachIndexed { index, item ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Surface(
                                shape = CircleShape,
                                color = if ((linkState.buttonMask and item.mask) != 0) Color(0xFFCFDDCE) else Color(0xFFF5F5F5),
                                border = BorderStroke(1.dp, Color(0xFFBFBFBF)),
                                modifier = Modifier.size(26.dp)
                            ) {}
                            Spacer(Modifier.height(4.dp))
                            Text(
                                mouseLabels[index],
                                fontSize = 11.sp,
                                color = if ((linkState.buttonMask and item.mask) != 0) Color(0xFF2E7D32) else Color(0xFF555555)
                            )
                        }
                    }
                }

                val pressedNames = MOUSE_BUTTON_INDICATORS
                    .mapIndexedNotNull { index, item -> mouseLabels[index].takeIf { (linkState.buttonMask and item.mask) != 0 } }
                    .joinToString(pressedJoiner)
                Text(
                    text = text.detectedPressedText(pressedNames),
                    fontSize = 11.sp,
                    color = Color(0xFF5E5E5E)
                )
                Text(
                    text = "RAW=$rawMaskHex  ${text.mappingPrefix}=$mappedMaskHex",
                    fontSize = 11.sp,
                    color = Color(0xFF616161)
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFF5F5F5),
                        border = BorderStroke(1.dp, Color(0xFFDDDDDD))
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(text.debugModeTitle, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF454545))
                                Text(text.parserDebugHint, fontSize = 10.sp, color = Color(0xFF757575))
                            }
                            InputGraySwitch(checked = showDeviceDebug, onCheckedChange = onShowDeviceDebugChange)
                        }
                    }
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFF5F5F5),
                        border = BorderStroke(1.dp, Color(0xFFDDDDDD))
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(text.safetyFallbackTitle, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF454545))
                                Text(text.safetyFallbackHint, fontSize = 10.sp, color = Color(0xFF757575))
                            }
                            InputGraySwitch(checked = enableStuckHoldRecovery, onCheckedChange = onEnableStuckHoldRecoveryChange)
                        }
                    }
                }
                if (showDeviceDebug && linkState.debugInfo.isNotBlank()) {
                    Text(
                        text = "${text.parseDebugPrefix}: ${linkState.debugInfo}",
                        fontSize = 10.sp,
                        color = Color(0xFF757575)
                    )
                }

                HorizontalDivider(color = Color(0xFFDADADA), thickness = 1.dp)

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { sendDrawPattern(MakcuDrawPattern.Square) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0xFFBDBDBD))
                    ) { Text(text.drawSquareLabel, fontSize = 12.sp, color = Color(0xFF555555)) }
                    OutlinedButton(
                        onClick = { sendDrawPattern(MakcuDrawPattern.Circle) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0xFFBDBDBD))
                    ) { Text(text.drawCircleLabel, fontSize = 12.sp, color = Color(0xFF555555)) }
                }
                LabeledGraySlider(
                    title = text.trajectorySpeedTitle,
                    valueLabel = text.trajectorySpeedValueLabel(drawDelayMs.roundToInt().coerceIn(2, 22)),
                    value = drawDelayMs,
                    onValueChange = { drawDelayMs = it },
                    valueRange = 2f..22f
                )

                HorizontalDivider(color = Color(0xFFDADADA), thickness = 1.dp)

                val mapping = remember(mappingRevision, linkState.rawButtonMask, linkState.buttonMask) {
                    MouseButtonMapper.snapshot()
                }
                val mappingText = MOUSE_BUTTON_INDICATORS.indices.joinToString("  ") { index ->
                    val logical = mouseLabels[index]
                    val raw = mapping.getOrElse(index) { MOUSE_BUTTON_INDICATORS[index].mask }
                    "$logical->0x${raw.toString(16).uppercase(Locale.US)}"
                }
                Text(
                    text = "${text.mappingPrefix}: $mappingText",
                    fontSize = 11.sp,
                    color = Color(0xFF616161)
                )

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            if (calibrationRunning) {
                                stopCalibration(
                                    when (text.language) {
                                        AppLanguage.English -> "Button calibration cancelled"
                                        AppLanguage.SimplifiedChinese -> "已取消按键位校准"
                                        AppLanguage.TraditionalChinese -> "已取消按鍵位校準"
                                    }
                                )
                            } else {
                                startCalibration()
                            }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (calibrationRunning) Color(0xFFD32F2F) else Color(0xFF5F6D7A),
                            contentColor = Color.White
                        )
                    ) {
                        val title = if (calibrationRunning) {
                            val progress = (calibrationStep + 1).coerceAtMost(MOUSE_BUTTON_INDICATORS.size)
                            text.calibrationStopLabel(progress, MOUSE_BUTTON_INDICATORS.size)
                        } else {
                            text.calibrationButtonTitle
                        }
                        Text(title, fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = {
                            MouseButtonMapper.resetDefault(context)
                            mappingRevision++
                            stopCalibration(
                                when (text.language) {
                                    AppLanguage.English -> "Default mapping restored"
                                    AppLanguage.SimplifiedChinese -> "已恢复默认映射"
                                    AppLanguage.TraditionalChinese -> "已恢復預設映射"
                                }
                            )
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0xFFBDBDBD))
                    ) { Text(text.restoreDefaultLabel, fontSize = 12.sp, color = Color(0xFF555555)) }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { MakcuLinkRuntime.requestButtonsSnapshot() },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0xFFBDBDBD))
                    ) { Text(text.pollButtonsLabel, fontSize = 12.sp, color = Color(0xFF555555)) }
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        color = if (calibrationRunning) Color(0xFFE8F2FF) else Color(0xFFF5F5F5),
                        border = BorderStroke(1.dp, Color(0xFFDDDDDD))
                    ) {
                        val info = if (calibrationMessage.isNotBlank()) {
                            calibrationMessage
                        } else {
                            text.readyLabel
                        }
                        Text(
                            info,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                            fontSize = 11.sp,
                            color = if (calibrationRunning) Color(0xFF174E8B) else Color(0xFF616161)
                        )
                    }
                }

                if (linkState.status.isNotBlank()) {
                    Text(
                        linkState.status,
                        fontSize = 11.sp,
                        color = if (isFailureStatus(linkState.status)) Color(0xFFD32F2F) else Color(0xFF2E7D32)
                    )
                }
            }
        }
        return
    }

    Row(
        Modifier.fillMaxWidth().padding(top = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text.usbDiagnosticsTitle, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color(0xFF3A3A3A))
        Button(
            onClick = {
                val latest = refreshUsbDevices()
                tryAutoPermission(latest)
            },
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7F7F7F), contentColor = Color.White),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 10.dp)
        ) {
            Text(text.refreshLabel, fontSize = 13.sp)
        }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = panelColor),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("✓  ${text.usbHostSupportedLabel}", fontSize = 14.sp, color = Color(0xFF333333))
            Text(text.otgHint, color = Color(0xFF5F5F5F), fontSize = 12.sp)
            Text(text.detectedDeviceCountText(usbCount), fontSize = 14.sp, color = Color(0xFF333333))
            Text("${Build.MODEL} / Android ${Build.VERSION.RELEASE}", fontSize = 12.sp, color = Color(0xFF5E5E5E))
        }
    }

    Text(text.tapDeviceToConnectHint, fontSize = 12.sp, color = Color(0xFF666666))

    usbDevices.forEach { device ->
        val hasPermission = usbManager?.hasPermission(device) == true
        Card(
            colors = CardDefaults.cardColors(containerColor = panelColor),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().clickable {
                if (hasPermission) {
                    selectedDeviceId = device.deviceId
                } else {
                    requestPermission(device)
                }
            }
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(usbListName(device), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF404040))
                    Text(usbVidPid(device), fontSize = 12.sp, color = Color(0xFF666666))
                }
                Text(
                    text = if (hasPermission) text.authorizedLabel else text.authorizeLabel,
                    color = if (hasPermission) Color(0xFF7A7A7A) else Color(0xFF2E7D32),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable(enabled = !hasPermission) { requestPermission(device) }
                )
            }
        }
    }
}

@Composable
internal fun KmboxNetConnectTab(
    text: AppTextBundle,
    kmboxIp: String,
    kmboxPort: String,
    kmboxUuid: String,
    kmboxMonitorPort: String,
    drawDelayMs: Float,
    showDeviceDebug: Boolean,
    enableStuckHoldRecovery: Boolean,
    linkState: MakcuLinkState,
    onKmboxIpChange: (String) -> Unit,
    onKmboxPortChange: (String) -> Unit,
    onKmboxUuidChange: (String) -> Unit,
    onKmboxMonitorPortChange: (String) -> Unit,
    onDrawDelayChange: (Float) -> Unit,
    onShowDeviceDebugChange: (Boolean) -> Unit,
    onEnableStuckHoldRecoveryChange: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val panelColor = Color(0xFFEFEFEF)
    val connected = linkState.connected
    val rawMaskHex = "0x${(linkState.rawButtonMask and 0xFFFF).toString(16).uppercase(Locale.US)}"
    val mappedMaskHex = "0x${(linkState.buttonMask and 0x1F).toString(16).uppercase(Locale.US)}"
    val mouseLabels = remember(text.language) { List(MOUSE_BUTTON_INDICATORS.size) { index -> text.mouseButtonLabel(index) } }
    val pressedJoiner = if (text.language == AppLanguage.English) ", " else "、"

    fun connectKmbox() {
        val port = kmboxPort.toIntOrNull()?.coerceIn(1, 65535) ?: KMBOX_NET_DEFAULT_PORT
        val monitorPort = kmboxMonitorPort.toIntOrNull()?.coerceIn(1, 65535) ?: KMBOX_NET_DEFAULT_MONITOR_PORT
        val config = try {
            KmboxNetConfig(
                ip = kmboxIp.trim(),
                port = port,
                uuid = normalizeKmboxUuid(kmboxUuid),
                monitorPort = monitorPort
            )
        } catch (t: Throwable) {
            val detail = t.message?.take(80)?.ifBlank { null } ?: when (text.language) {
                AppLanguage.English -> "Invalid parameters"
                AppLanguage.SimplifiedChinese -> "参数无效"
                AppLanguage.TraditionalChinese -> "參數無效"
            }
            Toast.makeText(context, detail, Toast.LENGTH_SHORT).show()
            return
        }
        scope.launch {
            withContext(Dispatchers.IO) {
                KmboxNetRuntime.connect(config)
            }
        }
    }

    fun sendDrawPattern(pattern: MakcuDrawPattern) {
        val session = KmboxNetRuntime.session()
        if (session == null) {
            Toast.makeText(
                context,
                when (text.language) {
                    AppLanguage.English -> "Connect KMBOX NET first"
                    AppLanguage.SimplifiedChinese -> "请先连接 KMBOX NET"
                    AppLanguage.TraditionalChinese -> "請先連線 KMBOX NET"
                },
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        scope.launch {
            val result = withContext(Dispatchers.IO) { sendKmboxDrawPattern(session, pattern) }
            val status = if (result.success) text.lastSentStatus(result.message) else text.sendFailedStatus(result.message)
            KmboxNetRuntime.updateStatus(status)
            Toast.makeText(context, status, Toast.LENGTH_SHORT).show()
        }
    }

    Card(colors = CardDefaults.cardColors(containerColor = panelColor), shape = RoundedCornerShape(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("●", color = if (connected) Color(0xFF4CAF50) else Color(0xFFC5C5C5), fontSize = 14.sp)
            Spacer(Modifier.width(10.dp))
            Text(if (connected) text.kmboxConnectedLabel else text.kmboxDisconnectedLabel, fontWeight = FontWeight.SemiBold, color = Color(0xFF4A4A4A), fontSize = 16.sp)
            Spacer(Modifier.weight(1f))
            if (connected) {
                TextButton(onClick = { KmboxNetRuntime.disconnect(text.disconnectLabel) }) {
                    Text(text.disconnectLabel, color = Color(0xFFD32F2F), fontSize = 12.sp)
                }
            } else {
                TextButton(onClick = { connectKmbox() }) {
                    Text(text.connectLabel, color = Color(0xFF2E7D32), fontSize = 12.sp)
                }
            }
        }
    }

    Card(colors = CardDefaults.cardColors(containerColor = panelColor), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(text.kmboxConfigTitle, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color(0xFF333333))
            OutlinedTextField(
                value = kmboxIp,
                onValueChange = onKmboxIpChange,
                label = { Text(text.deviceIpFieldLabel) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = kmboxPort,
                    onValueChange = onKmboxPortChange,
                    label = { Text(text.controlPortFieldLabel) },
                    modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                OutlinedTextField(
                    value = kmboxMonitorPort,
                    onValueChange = onKmboxMonitorPortChange,
                    label = { Text(text.listenPortLabel) },
                    modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
            }
            OutlinedTextField(
                value = kmboxUuid,
                onValueChange = onKmboxUuidChange,
                label = { Text(text.uuidFieldLabel) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Text(text.kmboxExampleHint, fontSize = 11.sp, color = Color(0xFF707070))
        }
    }

    Card(colors = CardDefaults.cardColors(containerColor = panelColor), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(text.deviceMonitorTestTitle, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color(0xFF333333))

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                MOUSE_BUTTON_INDICATORS.forEachIndexed { index, item ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(
                            shape = CircleShape,
                            color = if ((linkState.buttonMask and item.mask) != 0) Color(0xFFCFDDCE) else Color(0xFFF5F5F5),
                            border = BorderStroke(1.dp, Color(0xFFBFBFBF)),
                            modifier = Modifier.size(26.dp)
                        ) {}
                        Spacer(Modifier.height(4.dp))
                        Text(
                            mouseLabels[index],
                            fontSize = 11.sp,
                            color = if ((linkState.buttonMask and item.mask) != 0) Color(0xFF2E7D32) else Color(0xFF555555)
                        )
                    }
                }
            }

            val pressedNames = MOUSE_BUTTON_INDICATORS
                .mapIndexedNotNull { index, item -> mouseLabels[index].takeIf { (linkState.buttonMask and item.mask) != 0 } }
                .joinToString(pressedJoiner)
            Text(
                text = text.detectedPressedText(pressedNames),
                fontSize = 11.sp,
                color = Color(0xFF5E5E5E)
            )
            Text(
                text = "RAW=$rawMaskHex  ${text.mappingPrefix}=$mappedMaskHex",
                fontSize = 11.sp,
                color = Color(0xFF616161)
            )

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFF5F5F5),
                    border = BorderStroke(1.dp, Color(0xFFDDDDDD))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(text.debugModeTitle, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF454545))
                            Text(
                                when (text.language) {
                                    AppLanguage.English -> "Show monitor packets and send summaries."
                                    AppLanguage.SimplifiedChinese -> "显示监控收包和发送摘要"
                                    AppLanguage.TraditionalChinese -> "顯示監控收包和發送摘要"
                                },
                                fontSize = 10.sp,
                                color = Color(0xFF757575)
                            )
                        }
                        InputGraySwitch(checked = showDeviceDebug, onCheckedChange = onShowDeviceDebugChange)
                    }
                }
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFF5F5F5),
                    border = BorderStroke(1.dp, Color(0xFFDDDDDD))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(text.safetyFallbackTitle, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF454545))
                            Text(
                                when (text.language) {
                                    AppLanguage.English -> "Clear stuck input automatically when monitor times out."
                                    AppLanguage.SimplifiedChinese -> "监控超时且长按时自动清零"
                                    AppLanguage.TraditionalChinese -> "監控超時且長按時自動清零"
                                },
                                fontSize = 10.sp,
                                color = Color(0xFF757575)
                            )
                        }
                        InputGraySwitch(checked = enableStuckHoldRecovery, onCheckedChange = onEnableStuckHoldRecoveryChange)
                    }
                }
            }

            if (showDeviceDebug && linkState.debugInfo.isNotBlank()) {
                Text(
                    text = "${text.protocolDebugPrefix}: ${linkState.debugInfo}",
                    fontSize = 10.sp,
                    color = Color(0xFF757575)
                )
            }

            HorizontalDivider(color = Color(0xFFDADADA), thickness = 1.dp)

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { sendDrawPattern(MakcuDrawPattern.Square) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFFBDBDBD))
                ) { Text(text.drawSquareLabel, fontSize = 12.sp, color = Color(0xFF555555)) }
                OutlinedButton(
                    onClick = { sendDrawPattern(MakcuDrawPattern.Circle) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFFBDBDBD))
                ) { Text(text.drawCircleLabel, fontSize = 12.sp, color = Color(0xFF555555)) }
            }
            LabeledGraySlider(
                title = text.trajectorySpeedTitle,
                valueLabel = text.trajectorySpeedValueLabel(drawDelayMs.roundToInt().coerceIn(2, 22)),
                value = drawDelayMs,
                onValueChange = onDrawDelayChange,
                valueRange = 2f..22f
            )

            if (linkState.status.isNotBlank()) {
                Text(
                    linkState.status,
                    fontSize = 11.sp,
                    color = if (isFailureStatus(linkState.status)) Color(0xFFD32F2F) else Color(0xFF2E7D32)
                )
            }
        }
    }
}

@Composable
internal fun HotkeyTab(text: AppTextBundle, cfg: HotkeyConfig, onChange: (HotkeyConfig) -> Unit) {
    val panelColor = Color(0xFFEFEFEF)
    val triggerValues = listOf("左", "右", "中", "上侧", "下侧")
    val triggerOptions = remember(text.language) { List(triggerValues.size) { index -> text.mouseButtonLabel(index) } }
    val classColors = listOf(Color(0xFFE57373), Color(0xFF4DB6AC), Color(0xFF64B5F6), Color(0xFFFFB74D))
    val enabledCategories = if (cfg.enabledCategories.size == 4) cfg.enabledCategories else listOf(true, true, true, true)
    val categoryOrder = normalizeCategoryOrder(cfg.categoryOrder)
    val yOffset = if (cfg.yOffset.size == 4) cfg.yOffset.map { it.coerceIn(0, 100) } else listOf(79, 50, 0, 0)

    Card(colors = CardDefaults.cardColors(containerColor = panelColor), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("${cfg.name}${text.hotkeySwitchSuffix}", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color(0xFF3D3D3D))
                    Text(if (cfg.enabled) text.enabledStateLabel else text.disabledStateLabel, color = Color(0xFF717171), fontSize = 12.sp)
                }
                InputGraySwitch(checked = cfg.enabled, onCheckedChange = { onChange(cfg.copy(enabled = it)) })
            }

            Text(text.triggerButtonTitle, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF444444))
            InputSegmentedControl(
                options = triggerOptions,
                selectedIndex = triggerValues.indexOf(cfg.trigger).takeIf { it >= 0 } ?: 1,
                onSelect = { index -> onChange(cfg.copy(trigger = triggerValues[index])) },
                fontSize = 13.sp
            )

            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFF3F3F3)), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(text.autoAimTitle, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color(0xFF3C3C3C))
                        InputGraySwitch(checked = cfg.autoAim, onCheckedChange = { onChange(cfg.copy(autoAim = it)) })
                    }
                    AnimatedVisibility(visible = cfg.autoAim, enter = expandVertically(), exit = shrinkVertically()) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            HorizontalDivider(color = Color(0xFFDADADA), thickness = 1.dp)

                            Text(text.targetSelectionModeTitle, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = Color(0xFF444444))
                            InputSegmentedControl(
                                options = listOf(text.modeRecentCrosshairLabel, text.modeClassPriorityLabel),
                                selectedIndex = if (cfg.aimMode == "recent_crosshair") 0 else 1,
                                onSelect = { index ->
                                    onChange(cfg.copy(aimMode = if (index == 0) "recent_crosshair" else "class_priority"))
                                },
                                fontSize = 13.sp
                            )

                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(text.aimCategoryTitle, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color(0xFF3C3C3C))
                                InputGraySwitch(checked = cfg.aimByCategory, onCheckedChange = { onChange(cfg.copy(aimByCategory = it)) })
                            }

                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                repeat(4) { index ->
                                    val color = classColors[index]
                                    val enabled = enabledCategories[index]
                                    Surface(
                                        modifier = Modifier.weight(1f).clickable {
                                            val next = enabledCategories.toMutableList()
                                            next[index] = !next[index]
                                            onChange(cfg.copy(enabledCategories = next))
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        color = color.copy(alpha = if (enabled) 0.26f else 0.08f),
                                        border = BorderStroke(1.dp, color)
                                    ) {
                                        Row(
                                            Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("●", color = color, fontSize = 16.sp)
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text.classShortLabel(index),
                                                color = if (enabled) Color(0xFF414141) else Color(0xFF8A8A8A),
                                                fontSize = 13.sp,
                                                fontWeight = if (enabled) FontWeight.SemiBold else FontWeight.Medium
                                            )
                                        }
                                    }
                                }
                            }

                            if (cfg.aimMode == "class_priority") {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column {
                                        Text(text.classPriorityTitle, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color(0xFF3C3C3C))
                                        Text(text.classPriorityHint, color = Color(0xFF757575), fontSize = 12.sp)
                                    }
                                    InputGraySwitch(
                                        checked = cfg.categoryPriorityEnabled,
                                        onCheckedChange = { onChange(cfg.copy(categoryPriorityEnabled = it)) }
                                    )
                                }
                                AnimatedVisibility(visible = cfg.categoryPriorityEnabled, enter = expandVertically(), exit = shrinkVertically()) {
                                    CategoryPriorityReorderList(
                                        text = text,
                                        categoryOrder = categoryOrder,
                                        classColors = classColors,
                                        onOrderChange = { next -> onChange(cfg.copy(categoryOrder = next)) }
                                    )
                                }
                            }

                            if (cfg.aimByCategory) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                                        Text(text.yOffsetTitle, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color(0xFF424242))
                                        Text(text.yOffsetHint, color = Color(0xFF6E6E6E), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                    repeat(4) { index ->
                                        val color = classColors[index]
                                        val value = yOffset[index]
                                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                            Row(Modifier.width(78.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Text("●", color = color, fontSize = 12.sp)
                                                Spacer(Modifier.width(4.dp))
                                                Text(text.categoryLabel(index), fontSize = 12.sp, color = Color(0xFF4A4A4A))
                                            }
                                            Slider(
                                                value = value.toFloat(),
                                                onValueChange = {
                                                    val next = yOffset.toMutableList()
                                                    next[index] = it.roundToInt().coerceIn(0, 100)
                                                    onChange(cfg.copy(yOffset = next))
                                                },
                                                valueRange = 0f..100f,
                                                modifier = Modifier.weight(1f),
                                                colors = SliderDefaults.colors(
                                                    thumbColor = color,
                                                    activeTrackColor = color.copy(alpha = 0.78f),
                                                    inactiveTrackColor = color.copy(alpha = 0.22f)
                                                )
                                            )
                                            Text(
                                                "${value}%",
                                                modifier = Modifier.width(48.dp),
                                                textAlign = TextAlign.End,
                                                color = Color(0xFF5C5C5C),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFF3F3F3)), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(text.autoFireTitle, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color(0xFF3C3C3C))
                        InputGraySwitch(checked = cfg.autoFire, onCheckedChange = { onChange(cfg.copy(autoFire = it)) })
                    }
                    AnimatedVisibility(visible = cfg.autoFire, enter = expandVertically(), exit = shrinkVertically()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            HorizontalDivider(color = Color(0xFFDADADA), thickness = 1.dp)
                            LabeledGraySlider(
                                title = text.fireRangeTitle,
                                valueLabel = "%.1f".format(cfg.fireRangePx),
                                value = cfg.fireRangePx,
                                onValueChange = { onChange(cfg.copy(fireRangePx = it.coerceIn(0f, 30f))) },
                                valueRange = 0f..30f
                            )
                            LabeledGraySlider(
                                title = text.initialDelayTitle,
                                valueLabel = cfg.initialDelayMs.toString(),
                                value = cfg.initialDelayMs.toFloat(),
                                onValueChange = { onChange(cfg.copy(initialDelayMs = it.roundToInt().coerceIn(0, 500))) },
                                valueRange = 0f..500f
                            )

                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(text.minClickTitle, fontSize = 13.sp, color = Color(0xFF4B4B4B))
                                Text(text.maxClickTitle, fontSize = 13.sp, color = Color(0xFF4B4B4B))
                            }
                            RangeSlider(
                                value = cfg.minClick.toFloat()..cfg.maxClick.toFloat(),
                                onValueChange = { range ->
                                    val min = range.start.roundToInt().coerceIn(1, 10)
                                    val max = range.endInclusive.roundToInt().coerceIn(min, 10)
                                    onChange(cfg.copy(minClick = min, maxClick = max))
                                },
                                valueRange = 1f..10f,
                                steps = 8
                            )
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(cfg.minClick.toString(), fontWeight = FontWeight.Bold, color = Color(0xFF5D5D5D), fontSize = 13.sp)
                                Text(cfg.maxClick.toString(), fontWeight = FontWeight.Bold, color = Color(0xFF5D5D5D), fontSize = 13.sp)
                            }

                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Column(Modifier.weight(1f)) {
                                    LabeledGraySlider(
                                        title = text.minIntervalTitle,
                                        valueLabel = cfg.minIntervalMs.toString(),
                                        value = cfg.minIntervalMs.toFloat(),
                                        onValueChange = {
                                            val min = it.roundToInt().coerceIn(10, cfg.maxIntervalMs)
                                            onChange(cfg.copy(minIntervalMs = min))
                                        },
                                        valueRange = 10f..500f
                                    )
                                }
                                Column(Modifier.weight(1f)) {
                                    LabeledGraySlider(
                                        title = text.maxIntervalTitle,
                                        valueLabel = cfg.maxIntervalMs.toString(),
                                        value = cfg.maxIntervalMs.toFloat(),
                                        onValueChange = {
                                            val max = it.roundToInt().coerceIn(cfg.minIntervalMs, 500)
                                            onChange(cfg.copy(maxIntervalMs = max))
                                        },
                                        valueRange = 10f..500f
                                    )
                                }
                            }
                            LabeledGraySlider(
                                title = text.burstIntervalTitle,
                                valueLabel = cfg.burstIntervalMs.toString(),
                                value = cfg.burstIntervalMs.toFloat(),
                                onValueChange = { onChange(cfg.copy(burstIntervalMs = it.roundToInt().coerceIn(10, 1000))) },
                                valueRange = 10f..1000f
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun CategoryPriorityReorderList(
    text: AppTextBundle,
    categoryOrder: List<Int>,
    classColors: List<Color>,
    onOrderChange: (List<Int>) -> Unit
) {
    var displayOrder by remember(categoryOrder) { mutableStateOf(normalizeCategoryOrder(categoryOrder)) }
    var draggingClass by remember { mutableIntStateOf(-1) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var itemHeightPx by remember { mutableFloatStateOf(1f) }
    val currentOnOrderChange by rememberUpdatedState(onOrderChange)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        displayOrder.forEachIndexed { index, klass ->
            key(klass) {
                val isDragging = klass == draggingClass
                Surface(
                    color = Color(0xFFF8F8F8),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .offset { IntOffset(0, if (isDragging) dragOffsetY.roundToInt() else 0) }
                        .zIndex(if (isDragging) 1f else 0f)
                        .onSizeChanged { size ->
                            if (size.height > 0) itemHeightPx = size.height.toFloat()
                        }
                        .pointerInput(klass, categoryOrder) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = {
                                    draggingClass = klass
                                    dragOffsetY = 0f
                                },
                                onDragEnd = {
                                    draggingClass = -1
                                    dragOffsetY = 0f
                                    val normalized = normalizeCategoryOrder(displayOrder)
                                    if (normalized != normalizeCategoryOrder(categoryOrder)) {
                                        currentOnOrderChange(normalized)
                                    }
                                },
                                onDragCancel = {
                                    draggingClass = -1
                                    dragOffsetY = 0f
                                    displayOrder = normalizeCategoryOrder(categoryOrder)
                                }
                            ) { change, dragAmount ->
                                change.consume()
                                if (draggingClass != klass) return@detectDragGesturesAfterLongPress
                                dragOffsetY += dragAmount.y
                                var currentIndex = displayOrder.indexOf(klass)
                                if (currentIndex < 0) return@detectDragGesturesAfterLongPress
                                val threshold = (itemHeightPx * 0.55f).coerceAtLeast(1f)
                                while (dragOffsetY > threshold && currentIndex < displayOrder.lastIndex) {
                                    val next = displayOrder.toMutableList()
                                    next[currentIndex] = next[currentIndex + 1]
                                    next[currentIndex + 1] = klass
                                    displayOrder = next
                                    dragOffsetY -= itemHeightPx
                                    currentIndex += 1
                                }
                                while (dragOffsetY < -threshold && currentIndex > 0) {
                                    val next = displayOrder.toMutableList()
                                    next[currentIndex] = next[currentIndex - 1]
                                    next[currentIndex - 1] = klass
                                    displayOrder = next
                                    dragOffsetY += itemHeightPx
                                    currentIndex -= 1
                                }
                            }
                        }
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("●", color = classColors.getOrElse(klass) { Color(0xFF9E9E9E) }, fontSize = 14.sp)
                            Spacer(Modifier.width(8.dp))
                            Text(text.categoryOrderLabel(index, klass), fontSize = 13.sp, color = Color(0xFF444444))
                        }
                        Text("☰", fontSize = 16.sp, color = Color(0xFF5A5A5A))
                    }
                }
            }
        }
    }
}

@Composable
internal fun ControlParamTab(
    text: AppTextBundle,
    aimRangeEnabled: Boolean,
    aimRangePercent: Float,
    onAimRangeEnabledChange: (Boolean) -> Unit,
    onAimRangePercentChange: (Float) -> Unit,
    xKp: String,
    xKd: String,
    xSmooth: String,
    xDeadzone: String,
    xMaxOut: String,
    yKp: String,
    yKd: String,
    ySmooth: String,
    yDeadzone: String,
    yMaxOut: String,
    showPdOverlay: Boolean,
    showDeviceDebug: Boolean,
    enableStuckHoldRecovery: Boolean,
    onXKpChange: (String) -> Unit,
    onXKdChange: (String) -> Unit,
    onXSmoothChange: (String) -> Unit,
    onXDeadzoneChange: (String) -> Unit,
    onXMaxOutChange: (String) -> Unit,
    onYKpChange: (String) -> Unit,
    onYKdChange: (String) -> Unit,
    onYSmoothChange: (String) -> Unit,
    onYDeadzoneChange: (String) -> Unit,
    onYMaxOutChange: (String) -> Unit,
    onShowPdOverlayChange: (Boolean) -> Unit,
    onShowDeviceDebugChange: (Boolean) -> Unit,
    onEnableStuckHoldRecoveryChange: (Boolean) -> Unit
) {
    val panelColor = Color(0xFFEFEFEF)
    var diagnostics by remember { mutableStateOf(PdRuntimeDiagnostics.snapshot()) }

    LaunchedEffect(Unit) {
        while (isActive) {
            diagnostics = PdRuntimeDiagnostics.snapshot()
            delay(120)
        }
    }

    Text(text.pdControlTitle, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color(0xFF4A4A4A))
    Text(text.pdControlHint, color = Color(0xFF747474), fontSize = 12.sp)

    PdAxisPanel(
        text = text,
        title = text.xAxisTitle,
        panelColor = panelColor,
        kp = xKp,
        kd = xKd,
        smooth = xSmooth,
        deadzone = xDeadzone,
        maxOut = xMaxOut,
        onKpChange = onXKpChange,
        onKdChange = onXKdChange,
        onSmoothChange = onXSmoothChange,
        onDeadzoneChange = onXDeadzoneChange,
        onMaxOutChange = onXMaxOutChange
    )

    PdAxisPanel(
        text = text,
        title = text.yAxisTitle,
        panelColor = panelColor,
        kp = yKp,
        kd = yKd,
        smooth = ySmooth,
        deadzone = yDeadzone,
        maxOut = yMaxOut,
        onKpChange = onYKpChange,
        onKdChange = onYKdChange,
        onSmoothChange = onYSmoothChange,
        onDeadzoneChange = onYDeadzoneChange,
        onMaxOutChange = onYMaxOutChange
    )

    Card(colors = CardDefaults.cardColors(containerColor = panelColor), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(text.diagnosticsSafetyTitle, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color(0xFF3F3F3F))
            Text(
                text.diagnosticsSafetyHint,
                color = Color(0xFF777777),
                fontSize = 12.sp
            )

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(text.pdOverlayTitle, fontWeight = FontWeight.SemiBold, color = Color(0xFF474747))
                    Text(text.pdOverlayHint, color = Color(0xFF777777), fontSize = 12.sp)
                }
                InputGraySwitch(checked = showPdOverlay, onCheckedChange = onShowPdOverlayChange)
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(text.deviceDebugModeTitle, fontWeight = FontWeight.SemiBold, color = Color(0xFF474747))
                    Text(text.deviceDebugModeHint, color = Color(0xFF777777), fontSize = 12.sp)
                }
                InputGraySwitch(checked = showDeviceDebug, onCheckedChange = onShowDeviceDebugChange)
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(text.stuckHoldRecoveryTitle, fontWeight = FontWeight.SemiBold, color = Color(0xFF474747))
                    Text(text.stuckHoldRecoveryHint, color = Color(0xFF777777), fontSize = 12.sp)
                }
                InputGraySwitch(checked = enableStuckHoldRecovery, onCheckedChange = onEnableStuckHoldRecoveryChange)
            }

            HorizontalDivider(color = Color(0xFFDADADA), thickness = 1.dp)

            val targetLabel = if (diagnostics.targetId >= 0) diagnostics.targetId.toString() else "--"
            val clampLabel = buildString {
                append(if (diagnostics.clampX) "X" else "-")
                append("/")
                append(if (diagnostics.clampY) "Y" else "-")
            }
            Text(text.runtimeSnapshotTitle, fontWeight = FontWeight.SemiBold, color = Color(0xFF505050))
            Text(
                "target=$targetLabel  active=${if (diagnostics.active) "yes" else "no"}  fire=${diagnostics.autoFireState}  inRange=${if (diagnostics.inFireRange) "yes" else "no"}",
                fontSize = 12.sp,
                color = Color(0xFF666666)
            )
            Text(
                "errX=${"%.1f".format(diagnostics.errX)}  errY=${"%.1f".format(diagnostics.errY)}  pdX=${"%.2f".format(diagnostics.pdOutX)}  pdY=${"%.2f".format(diagnostics.pdOutY)}",
                fontSize = 12.sp,
                color = Color(0xFF666666)
            )
            Text(
                "smoothX=${"%.2f".format(diagnostics.smoothOutX)}  smoothY=${"%.2f".format(diagnostics.smoothOutY)}  moveX=${diagnostics.moveX}  moveY=${diagnostics.moveY}  clamp=$clampLabel",
                fontSize = 12.sp,
                color = Color(0xFF666666)
            )
        }
    }

    Card(colors = CardDefaults.cardColors(containerColor = panelColor), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text(text.aimRangeLimitTitle, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color(0xFF3F3F3F))
                    Text(text.aimRangeLimitHint, fontSize = 12.sp, color = Color(0xFF717171))
                }
                InputGraySwitch(checked = aimRangeEnabled, onCheckedChange = onAimRangeEnabledChange)
            }
            AnimatedVisibility(visible = aimRangeEnabled, enter = expandVertically(), exit = shrinkVertically()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(text.rangeRadiusTitle, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Color(0xFF4A4A4A))
                        Text("${aimRangePercent.roundToInt()}%", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFF6D6D6D))
                    }
                    Text(text.rangeRadiusHint, color = Color(0xFF777777), fontSize = 12.sp)
                    Slider(
                        value = aimRangePercent,
                        onValueChange = { onAimRangePercentChange(it.coerceIn(0f, 100f)) },
                        valueRange = 0f..100f,
                        colors = SliderDefaults.colors(
                            thumbColor = Color(0xFF7A7A7A),
                            activeTrackColor = Color(0xFF7A7A7A),
                            inactiveTrackColor = Color(0xFFE4E4E4)
                        )
                    )
                }
            }
        }
    }
}

@Composable
internal fun InputGraySwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        colors = SwitchDefaults.colors(
            checkedThumbColor = Color(0xFFF7F7F7),
            checkedTrackColor = Color(0xFF848484),
            uncheckedThumbColor = Color(0xFFD3D3D3),
            uncheckedTrackColor = Color(0xFFCACACA)
        )
    )
}

@Composable
internal fun InputSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    fontSize: androidx.compose.ui.unit.TextUnit
) {
    Surface(color = Color(0xFFE4E4E4), shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth()) {
            options.forEachIndexed { index, text ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(22.dp))
                        .background(if (selectedIndex == index) Color(0xFF848484) else Color.Transparent)
                        .clickable { onSelect(index) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        (if (selectedIndex == index) "✓ " else "") + text,
                        color = if (selectedIndex == index) Color.White else Color(0xFF474747),
                        fontSize = fontSize,
                        fontWeight = if (selectedIndex == index) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
internal fun LabeledGraySlider(
    title: String,
    valueLabel: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(title, fontSize = 13.sp, color = Color(0xFF4A4A4A))
            Text(valueLabel, fontSize = 14.sp, color = Color(0xFF666666), fontWeight = FontWeight.Bold)
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = Color(0xFF7A7A7A),
                activeTrackColor = Color(0xFF7A7A7A),
                inactiveTrackColor = Color(0xFFE4E4E4)
            )
        )
    }
}

@Composable
internal fun PdAxisPanel(
    text: AppTextBundle,
    title: String,
    panelColor: Color,
    kp: String,
    kd: String,
    smooth: String,
    deadzone: String,
    maxOut: String,
    onKpChange: (String) -> Unit,
    onKdChange: (String) -> Unit,
    onSmoothChange: (String) -> Unit,
    onDeadzoneChange: (String) -> Unit,
    onMaxOutChange: (String) -> Unit
) {
    Card(colors = CardDefaults.cardColors(containerColor = panelColor), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, fontWeight = FontWeight.Bold, color = Color(0xFF5D5D5D), fontSize = 15.sp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PdValueField(label = text.kpLabel, value = kp, onValueChange = onKpChange, modifier = Modifier.weight(1f))
                PdValueField(label = text.kdLabel, value = kd, onValueChange = onKdChange, modifier = Modifier.weight(1f))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PdValueField(label = text.smoothingLabel, value = smooth, onValueChange = onSmoothChange, modifier = Modifier.weight(1f))
                PdValueField(label = text.deadzoneLabel, value = deadzone, onValueChange = onDeadzoneChange, suffix = "px", modifier = Modifier.weight(1f))
            }
            PdValueField(label = text.maxOutputLabel, value = maxOut, onValueChange = onMaxOutChange, suffix = "px", modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
internal fun PdValueField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    suffix: String = ""
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        label = { Text(label, fontSize = 15.sp) },
        singleLine = true,
        trailingIcon = if (suffix.isNotBlank()) ({ Text(suffix, color = Color(0xFF757575), fontSize = 14.sp) }) else null
    )
}

internal data class MouseButtonIndicator(
    val label: String,
    val mask: Int
)

internal val MOUSE_BUTTON_INDICATORS = listOf(
    MouseButtonIndicator("左", 0x01),
    MouseButtonIndicator("右", 0x02),
    MouseButtonIndicator("中", 0x04),
    MouseButtonIndicator("上侧", 0x08),
    MouseButtonIndicator("下侧", 0x10)
)

internal object MakcuTestConfig {
    @Volatile var drawStepDelayMs: Long = 4L
}

