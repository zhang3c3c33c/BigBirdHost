package com.example.hrhostclone.device.makcu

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

internal object MakcuSerialEngine {
    private data class ButtonProbe(
        val aliases: List<String>,
        val bit: Int
    )

    private val writeLock = Mutex()
    private val parseLock = Any()
    private val parserState = SharedMakcuButtonsParser.State()
    private var serialPort: UsbSerialPort? = null
    private var usbConnection: UsbDeviceConnection? = null
    private val rawClaimedInterfaces = mutableListOf<UsbInterface>()
    private val rawOutEndpoints = mutableListOf<UsbEndpoint>()
    private val rawInEndpoints = mutableListOf<UsbEndpoint>()
    @Volatile private var lastMoveSendMs: Long = 0L
    private var snapshotCursor: Int = 0
    @Volatile private var debugLastHex: String = "--"
    @Volatile private var debugLastParser: String = "init"
    @Volatile private var debugLastMask: Int = -1
    @Volatile private var debugLastCount: Int = 0

    // 标准鼠标按键掩码 (Windows通用标准)
    private val buttonProbes = listOf(
        ButtonProbe(listOf("left", "lbutton"), 0x01),
        ButtonProbe(listOf("right", "rbutton"), 0x02),
        ButtonProbe(listOf("middle", "mbutton"), 0x04),
        ButtonProbe(listOf("side1", "x1", "xbutton1"), 0x08),
        ButtonProbe(listOf("side2", "x2", "xbutton2"), 0x10)
    )
    private val buttonAliasRegexes: List<Pair<Int, Regex>> = buttonProbes.flatMap { probe ->
        probe.aliases.map { alias ->
            probe.bit to Regex(
                """(?:km\.|kM\.|m\.|M\.)?$alias\s*[:=\(]\s*([01])\s*\)?""",
                RegexOption.IGNORE_CASE
            )
        }
    }
    private val snapshotCommands = listOf(
        ".buttons()",
        "km.buttons()",
        "buttons()",
        ".buttons(2,$MAKCU_BUTTON_STREAM_PERIOD_MS)",
        "km.buttons(0)",
        "buttons(0)",
        "km.buttons(2,$MAKCU_BUTTON_STREAM_PERIOD_MS)",
        "buttons(2,$MAKCU_BUTTON_STREAM_PERIOD_MS)",
        "kM.buttons()",
        "m.buttons()",
        "M.buttons()"
    )

    @Volatile private var deviceId: Int = -1
    @Volatile var lastStatus: String = "未连接"
        private set

    fun isConnected(): Boolean = serialPort != null || (usbConnection != null && rawOutEndpoints.isNotEmpty())
    fun connectedDeviceId(): Int = deviceId
    fun canReadButtons(): Boolean = serialPort != null || rawInEndpoints.isNotEmpty()
    private fun isRawMode(): Boolean = serialPort == null && usbConnection != null && rawOutEndpoints.isNotEmpty()

    fun debugSummary(): String {
        val maskText = if (debugLastMask >= 0) {
            "0x${(debugLastMask and 0xFFFF).toString(16).uppercase(Locale.US)}"
        } else {
            "--"
        }
        return "SER c=$debugLastCount src=$debugLastParser m=$maskText rx=$debugLastHex"
    }

    fun hasRecentMove(withinMs: Long = 260): Boolean {
        val last = lastMoveSendMs
        if (last <= 0L) return false
        return System.currentTimeMillis() - last < withinMs
    }

    private fun updateDebugRx(buffer: ByteArray, count: Int) {
        debugLastCount = count.coerceAtLeast(0)
        if (count > 0) {
            debugLastHex = hexPreview(buffer, count)
        }
    }

    private fun updateDebugParse(source: String, mask: Int?, data: ByteArray) {
        debugLastParser = source
        debugLastMask = mask ?: -1
        debugLastHex = hexPreview(data, data.size)
    }

    private fun hexPreview(buffer: ByteArray, count: Int, maxBytes: Int = 24): String {
        if (count <= 0) return "--"
        val end = count.coerceAtMost(buffer.size)
        val start = (end - maxBytes).coerceAtLeast(0)
        val sb = StringBuilder()
        for (i in start until end) {
            if (sb.isNotEmpty()) sb.append(' ')
            val v = buffer[i].toInt() and 0xFF
            if (v < 0x10) sb.append('0')
            sb.append(v.toString(16).uppercase(Locale.US))
        }
        return sb.toString()
    }

    suspend fun connect(usbManager: UsbManager, device: UsbDevice): Boolean {
        disconnect()
        if (!usbManager.hasPermission(device)) {
            lastStatus = "未获得 USB 权限"
            return false
        }

        val customTable = ProbeTable().apply {
            addProduct(MAKCU_VENDOR_ID, MAKCU_PID_CH343, Ch34xSerialDriver::class.java)
            addProduct(MAKCU_VENDOR_ID, 0x7523, Ch34xSerialDriver::class.java)
        }
        val cdcTable = ProbeTable().apply {
            addProduct(MAKCU_VENDOR_ID, MAKCU_PID_CH343, CdcAcmSerialDriver::class.java)
            addProduct(MAKCU_VENDOR_ID, 0x7523, CdcAcmSerialDriver::class.java)
        }
        val defaultProber = UsbSerialProber.getDefaultProber()
        val customProber = UsbSerialProber(customTable)
        val cdcProber = UsbSerialProber(cdcTable)

        val driverCandidates = mutableListOf<Pair<String, UsbSerialDriver>>()
        val dedupe = mutableSetOf<String>()

        fun addDriverCandidate(tag: String, driver: UsbSerialDriver?) {
            if (driver == null) return
            val key = "${driver.javaClass.name}:${driver.device.deviceId}"
            if (dedupe.add(key)) driverCandidates += tag to driver
        }

        addDriverCandidate("default", runCatching { defaultProber.probeDevice(device) }.getOrNull())
        addDriverCandidate("custom-cdc", runCatching { cdcProber.probeDevice(device) }.getOrNull())
        addDriverCandidate("custom-ch34x", runCatching { customProber.probeDevice(device) }.getOrNull())

        if (driverCandidates.isEmpty()) {
            lastStatus = "未识别到串口驱动"
            return false
        }

        var lastError = "未知错误"
        for ((tag, driver) in driverCandidates) {
            val port = driver.ports.firstOrNull() ?: continue
            val connection = usbManager.openDevice(device) ?: continue
            try {
                port.open(connection)
                port.setParameters(MAKCU_FALLBACK_BAUD, 8, UsbSerialPort.STOPBITS_1, UsbSerialPort.PARITY_NONE)
                runCatching { port.setDTR(true) }
                runCatching { port.setRTS(true) }

                serialPort = port
                usbConnection = connection
                rawClaimedInterfaces.clear()
                rawOutEndpoints.clear()
                rawInEndpoints.clear()
                deviceId = device.deviceId
                snapshotCursor = 0
                SharedMakcuButtonsParser.reset(parserState)
                debugLastHex = "--"
                debugLastParser = "connected"
                debugLastMask = -1
                debugLastCount = 0

                // 强制解锁并启动按键流，优先恢复命令发送可用性。
                val txResults = mutableListOf<UsbSendResult>()
                txResults += sendCommandExact("km.bypass(0)")
                txResults += sendCommandExact("bypass(0)")
                txResults += sendCommandExact("release()")
                primeButtonsStream()
                txResults += sendCommandExact("km.buttons()")
                txResults += sendCommandExact("buttons()")
                val txOk = txResults.any { it.success }
                lastStatus = if (txOk) {
                    "串口连接成功 (baud=$MAKCU_FALLBACK_BAUD,$tag)"
                } else {
                    "串口连接成功但写入异常 (baud=$MAKCU_FALLBACK_BAUD,$tag)"
                }
                return true
            } catch (t: Throwable) {
                runCatching { port.close() }
                runCatching { connection.close() }
                val detail = t.message?.take(120)?.ifBlank { null } ?: t.javaClass.simpleName
                lastError = "$tag: $detail"
            }
        }

        serialPort = null
        usbConnection = null
        deviceId = -1
        lastStatus = "串口连接异常: $lastError"
        return false
    }

    fun disconnect() {
        runCatching { serialPort?.write("km.bypass(1)\r\n".toByteArray(Charsets.US_ASCII), 100) }
        runCatching { serialPort?.close() }
        runCatching { usbConnection?.close() }
        serialPort = null
        usbConnection = null
        rawClaimedInterfaces.clear()
        rawOutEndpoints.clear()
        rawInEndpoints.clear()
        deviceId = -1
        snapshotCursor = 0
        SharedMakcuButtonsParser.reset(parserState)
        debugLastHex = "--"
        debugLastParser = "disconnected"
        debugLastMask = -1
        debugLastCount = 0
        lastStatus = "已断开"
    }

    suspend fun sendMove(dx: Int, dy: Int): UsbSendResult {
        if (dx == 0 && dy == 0) return UsbSendResult(true, "noop")
        if (serialPort == null) return UsbSendResult(false, "串口未连接")
        lastMoveSendMs = System.currentTimeMillis()
        var res = sendCommandExact("km.move($dx,$dy)")
        if (!res.success) res = sendCommandExact("move($dx,$dy)")
        return res
    }

    suspend fun sendCommandExact(cmd: String): UsbSendResult {
        val normalized = cmd.trim()
        if (normalized.isBlank()) return UsbSendResult(false, "命令为空")
        val payload = "$normalized\r\n".toByteArray(Charsets.US_ASCII)
        return writeLock.withLock {
            val port = serialPort ?: return@withLock UsbSendResult(false, "串口未连接")
            try {
                port.write(payload, 200)
                UsbSendResult(true, "$normalized tx")
            } catch (_: Exception) {
                UsbSendResult(false, "写入异常")
            }
        }
    }

    private suspend fun sendCommandCompatible(rawCommand: String): UsbSendResult {
        val commands = buildMakcuCommandVariants(rawCommand).take(6)
        if (commands.isEmpty()) return UsbSendResult(false, "命令为空")
        commands.forEach { candidate ->
            val result = sendCommandExact(candidate)
            if (result.success) return result
        }
        return UsbSendResult(false, "兼容写入失败")
    }

    suspend fun sendMouseButton(buttonMask: Int, pressed: Boolean): UsbSendResult {
        val aliases = when (buttonMask and 0x1F) {
            0x01 -> listOf("left", "lbutton")
            0x02 -> listOf("right", "rbutton")
            0x04 -> listOf("middle", "mbutton")
            0x08 -> listOf("side1", "x1", "xbutton1")
            0x10 -> listOf("side2", "x2", "xbutton2")
            else -> emptyList()
        }
        if (aliases.isEmpty()) return UsbSendResult(false, "不支持的按键")
        lastMoveSendMs = System.currentTimeMillis()
        val value = if (pressed) 1 else 0
        aliases.forEach { alias ->
            val result = sendCommandCompatible("$alias($value)")
            if (result.success) return result
        }
        return UsbSendResult(false, "按键写入失败")
    }

    suspend fun primeButtonsStream() {
        // Keep prime light-weight to avoid command flood blocking control traffic.
        sendCommandExact(".buttons(2,$MAKCU_BUTTON_STREAM_PERIOD_MS)")
        sendCommandExact("km.buttons(2,$MAKCU_BUTTON_STREAM_PERIOD_MS)")
        sendCommandExact("buttons(2,$MAKCU_BUTTON_STREAM_PERIOD_MS)")
        sendCommandExact(".buttons()")
    }

    // ================= 核心修复：更严谨的按键读取与解析 =================
    suspend fun readButtonsMask(timeoutMs: Int): Int? {
        val port = serialPort ?: return null
        val buf = ByteArray(256)

        return withContext(Dispatchers.IO) {
            val count = runCatching { port.read(buf, timeoutMs.coerceAtLeast(16)) }.getOrDefault(0)
            if (count > 0) {
                synchronized(parseLock) {
                    updateDebugRx(buf, count)
                }
            } else {
                synchronized(parseLock) {
                    debugLastCount = 0
                    if (debugLastParser == "connected" || debugLastParser == "none") {
                        debugLastParser = "timeout"
                    }
                }
            }
            parseButtonsMask(buf, count)
        }
    }

    private fun parseButtonsMask(buffer: ByteArray, count: Int): Int? {
        synchronized(parseLock) {
            val result = SharedMakcuButtonsParser.parse(
                state = parserState,
                buffer = buffer,
                count = count,
                options = SharedMakcuButtonsParser.Options(
                    allowBareButtonsToken = true,
                    strictBinaryZeroGuard = true
                )
            )
            if (result != null) {
                updateDebugParse(result.source, result.mask, result.dataPreview)
                return result.mask
            }
            updateDebugParse("none", null, parserState.pendingBytes.toByteArray())
            return null
        }
    }

    suspend fun queryButtonsMaskSnapshot(timeoutMs: Int = 180): Int? {
        val idx = (snapshotCursor++ and Int.MAX_VALUE) % snapshotCommands.size
        sendCommandExact(snapshotCommands[idx])
        var mask = readButtonsMask(timeoutMs)
        if (mask != null) return mask
        sendCommandExact("buttons()")
        mask = readButtonsMask((timeoutMs / 2).coerceAtLeast(20))
        return mask
    }

    suspend fun queryButtonsMaskFullSnapshot(timeoutMs: Int = 150): Int? {
        sendCommandExact(".buttons()")
        sendCommandExact("km.buttons()")
        sendCommandExact("buttons()")
        sendCommandExact(".buttons(0)")
        sendCommandExact("km.buttons(0)")
        sendCommandExact("buttons(0)")
        var mask = readButtonsMask(timeoutMs)
        if (mask != null) return mask
        sendCommandExact(".buttons(2,$MAKCU_BUTTON_STREAM_PERIOD_MS)")
        sendCommandExact("km.buttons(2,$MAKCU_BUTTON_STREAM_PERIOD_MS)")
        sendCommandExact("buttons(2,$MAKCU_BUTTON_STREAM_PERIOD_MS)")
        return readButtonsMask((timeoutMs + 40).coerceAtLeast(24))
    }
}

internal data class MakcuLinkState(
    val connected: Boolean = false,
    val deviceId: Int = -1,
    val rawButtonMask: Int = 0,
    val buttonMask: Int = 0,
    val debugInfo: String = "",
    val status: String = "未连接"
)

internal object InputBackendRuntime {
    @Volatile
    var selectedBackend: InputBackend = InputBackend.MakcuUsb

    fun currentButtonMask(): Int {
        return when (selectedBackend) {
            InputBackend.MakcuUsb -> MakcuLinkRuntime.state.value.buttonMask
            InputBackend.KmboxNet -> KmboxNetRuntime.state.value.buttonMask
        } and 0x1F
    }

    fun isConnected(): Boolean {
        return when (selectedBackend) {
            InputBackend.MakcuUsb -> MakcuLinkRuntime.state.value.connected
            InputBackend.KmboxNet -> KmboxNetRuntime.state.value.connected
        }
    }

    fun updateStatus(status: String) {
        when (selectedBackend) {
            InputBackend.MakcuUsb -> MakcuLinkRuntime.updateStatus(status)
            InputBackend.KmboxNet -> KmboxNetRuntime.updateStatus(status)
        }
    }
}

internal object MakcuLinkRuntime {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val sessionRef = AtomicReference<MakcuUsbSession?>(null)
    private var sessionJob: Job? = null
    private val snapshotQueryLock = Mutex()
    private val _state = MutableStateFlow(MakcuLinkState())
    val state: StateFlow<MakcuLinkState> = _state.asStateFlow()

    fun session(): MakcuUsbSession? = sessionRef.get()

    fun updateStatus(status: String) {
        _state.value = _state.value.copy(status = status)
    }

    fun connect(usbManager: UsbManager, device: UsbDevice) {
        if (_state.value.deviceId == device.deviceId && _state.value.connected && sessionJob?.isActive == true) return
        disconnect(keepDeviceId = true, reason = "正在切换通道...")
        _state.value = _state.value.copy(
            connected = false,
            deviceId = device.deviceId,
            rawButtonMask = 0,
            buttonMask = 0,
            debugInfo = "",
            status = "正在连接 MAKCU..."
        )
        sessionJob = scope.launch {
            var opened: MakcuUsbSession? = null
            try {
                if (device.vendorId == MAKCU_VENDOR_ID) {
                    val serialOk = MakcuSerialEngine.connect(usbManager, device)
                    if (serialOk) {
                        sessionRef.set(null)
                        RuntimeBridge.bindSession(null)
                        _state.value = _state.value.copy(
                            connected = true,
                            rawButtonMask = 0,
                            buttonMask = 0,
                            debugInfo = MakcuSerialEngine.debugSummary(),
                            status = "MAKCU ${MakcuSerialEngine.lastStatus}${if (MakcuSerialEngine.canReadButtons()) "" else " (无输入端点，按键监控不可用)"}"
                        )
                        var idleReads = 0
                        var lastMaskUpdateMs = System.currentTimeMillis()
                        while (isActive && MakcuSerialEngine.isConnected()) {
                            val stateSnapshot = _state.value
                            val holding = ((stateSnapshot.rawButtonMask or stateSnapshot.buttonMask) and 0xFFFF) != 0
                            var mask = MakcuSerialEngine.readButtonsMask(MAKCU_USB_READ_TIMEOUT_MS)
                            if (mask == null && !MakcuSerialEngine.hasRecentMove()) {
                                if (holding) {
                                    if (idleReads % MAKCU_HOLD_POLL_INTERVAL == 0) {
                                        mask = MakcuSerialEngine.queryButtonsMaskSnapshot(18)
                                    }
                                    if (mask == null && idleReads % (MAKCU_HOLD_POLL_INTERVAL * 4) == 0) {
                                        mask = MakcuSerialEngine.queryButtonsMaskFullSnapshot(34)
                                    }
                                } else {
                                    if (idleReads % 200 == 0) {
                                        mask = MakcuSerialEngine.queryButtonsMaskSnapshot(20)
                                    }
                                    if (mask == null && idleReads % 600 == 0) {
                                        mask = MakcuSerialEngine.queryButtonsMaskFullSnapshot(48)
                                    }
                                }
                            }
                            if (mask == null) {
                                idleReads++
                                if (idleReads % 400 == 0) {
                                    MakcuSerialEngine.primeButtonsStream()
                                }
                                if (idleReads % 40 == 0) {
                                    _state.value = _state.value.copy(
                                        debugInfo = MakcuSerialEngine.debugSummary()
                                    )
                                }
                                if (
                                    holding &&
                                    HoldSafetyConfig.enableStuckHoldRecovery &&
                                    System.currentTimeMillis() - lastMaskUpdateMs >= HoldSafetyConfig.recoveryTimeoutMs
                                ) {
                                    lastMaskUpdateMs = System.currentTimeMillis()
                                    _state.value = _state.value.copy(
                                        rawButtonMask = 0,
                                        buttonMask = 0,
                                        debugInfo = MakcuSerialEngine.debugSummary(),
                                        status = "安全回退：疑似卡住长按，已清零并重启按键流"
                                    )
                                    MakcuSerialEngine.primeButtonsStream()
                                    idleReads = 0
                                }
                                delay(if (holding) 2 else 5)
                                continue
                            }
                            idleReads = 0
                            lastMaskUpdateMs = System.currentTimeMillis()
                            val rawMask = sanitizeRawMouseButtonMask(mask)
                            val mappedMask = normalizeMouseButtonMask(rawMask)
                            _state.value = _state.value.copy(
                                rawButtonMask = rawMask,
                                buttonMask = mappedMask,
                                debugInfo = MakcuSerialEngine.debugSummary()
                            )
                            delay(2)
                        }
                        return@launch
                    } else {
                        _state.value = _state.value.copy(
                            connected = false,
                            rawButtonMask = 0,
                            buttonMask = 0,
                            debugInfo = MakcuSerialEngine.debugSummary(),
                            status = "串口连接失败: ${MakcuSerialEngine.lastStatus}"
                        )
                        return@launch
                    }
                }

                val candidates = findUsbIoCandidates(device)
                opened = openMakcuUsbSession(usbManager, device)
                if (opened == null) {
                    val candidateSummary = summarizeUsbCandidates(candidates)
                    _state.value = _state.value.copy(
                        connected = false,
                        rawButtonMask = 0,
                        buttonMask = 0,
                        debugInfo = "",
                        status = "MAKCU USB通道初始化失败(out候选=${candidates.size}) $candidateSummary ${usbInterfaceDigest(device)}"
                    )
                    return@launch
                }

                sessionRef.set(opened)
                RuntimeBridge.bindSession(opened)
                _state.value = _state.value.copy(
                    connected = true,
                    rawButtonMask = 0,
                    buttonMask = 0,
                    debugInfo = opened.debugSummary(),
                    status = if (opened.isHandshakeVerified && opened.isWriteReady) {
                        "MAKCU 通道已连接 (if=${opened.dataInterfaceId}, baud=${opened.baudRate}, in=${if (opened.canReadButtons()) "yes" else "no"}) ${opened.outEndpointInfo}"
                    } else if (!opened.isWriteReady) {
                        "MAKCU 通道已连接但写入探测失败(probe=${opened.lastWriteStatus}) (if=${opened.dataInterfaceId}, baud=${opened.baudRate}, in=${if (opened.canReadButtons()) "yes" else "no"}) ${opened.outEndpointInfo}，将尝试原始发送"
                    } else if (!opened.serialConfigured) {
                        "MAKCU 通道已连接 (raw 模式, if=${opened.dataInterfaceId}, in=${if (opened.canReadButtons()) "yes" else "no"}) ${opened.outEndpointInfo}，尝试发送中"
                    } else {
                        "MAKCU 通道已连接但未确认协议响应 (if=${opened.dataInterfaceId}, baud=${opened.baudRate}, in=${if (opened.canReadButtons()) "yes" else "no"}) ${opened.outEndpointInfo}，请检查 USB1/USB3 链路"
                    }
                )

                opened.setEchoV2(enabled = false)
                val bypassResults = mutableListOf<UsbSendResult>()
                bypassResults += opened.setBypassV2(enabled = false)
                bypassResults += opened.sendCommandExact("km.bypass(0)")
                bypassResults += opened.sendCommandExact("bypass(0)")
                bypassResults += opened.sendCommandExact("kM.bypass(0)")
                bypassResults += opened.sendCommandExact("m.bypass(0)")
                bypassResults += opened.sendCommandExact("M.bypass(0)")
                bypassResults += opened.sendCommandExact("release()")
                val bypassResult = bypassResults.firstOrNull { it.success } ?: bypassResults.lastOrNull()

                val streamResults = mutableListOf<UsbSendResult>()
                streamResults += opened.startButtonsStreamV2(mode = 0, periodMs = MAKCU_BUTTON_STREAM_PERIOD_MS)
                streamResults += opened.startButtonsStreamV2(mode = 2, periodMs = MAKCU_BUTTON_STREAM_PERIOD_MS)
                streamResults += opened.startButtonsStreamV2(mode = 1, periodMs = MAKCU_BUTTON_STREAM_PERIOD_MS)
                streamResults += opened.sendCommandExact("km.buttons(0,$MAKCU_BUTTON_STREAM_PERIOD_MS)")
                streamResults += opened.sendCommandExact("km.buttons(2,$MAKCU_BUTTON_STREAM_PERIOD_MS)")
                streamResults += opened.sendCommandExact("km.buttons(1,$MAKCU_BUTTON_STREAM_PERIOD_MS)")
                streamResults += opened.sendCommandExact("buttons(0,$MAKCU_BUTTON_STREAM_PERIOD_MS)")
                streamResults += opened.sendCommandExact("buttons(2,$MAKCU_BUTTON_STREAM_PERIOD_MS)")
                streamResults += opened.sendCommandExact("buttons(1,$MAKCU_BUTTON_STREAM_PERIOD_MS)")
                streamResults += opened.sendCommandExact("kM.buttons(2,$MAKCU_BUTTON_STREAM_PERIOD_MS)")
                streamResults += opened.sendCommandExact("kM.buttons(1,$MAKCU_BUTTON_STREAM_PERIOD_MS)")
                streamResults += opened.sendCommandExact("m.buttons(2,$MAKCU_BUTTON_STREAM_PERIOD_MS)")
                streamResults += opened.sendCommandExact("m.buttons(1,$MAKCU_BUTTON_STREAM_PERIOD_MS)")
                streamResults += opened.sendCommandExact("M.buttons(2,$MAKCU_BUTTON_STREAM_PERIOD_MS)")
                streamResults += opened.sendCommandExact("M.buttons(1,$MAKCU_BUTTON_STREAM_PERIOD_MS)")
                streamResults += opened.sendCommandExact("km.buttons(0)")
                streamResults += opened.sendCommandExact("buttons(0)")
                streamResults += opened.sendCommandBurst("buttons(2,$MAKCU_BUTTON_STREAM_PERIOD_MS)")
                val streamResult = streamResults.firstOrNull { it.success } ?: streamResults.lastOrNull()

                if (bypassResult?.success != true) {
                    _state.value = _state.value.copy(status = "bypass 关闭失败: ${bypassResult?.message ?: "未知错误"}")
                }
                if (streamResult?.success != true) {
                    _state.value = _state.value.copy(status = "按键流启动失败: ${streamResult?.message ?: "未知错误"} if=${opened.dataInterfaceId} baud=${opened.baudRate} ${opened.outEndpointInfo}")
                }

                if (!opened.canReadButtons()) {
                    _state.value = _state.value.copy(status = "当前通道无输入端点，仅保留移动发送")
                    while (isActive) delay(1000)
                    return@launch
                }

                var idleReads = 0
                var lastMaskUpdateMs = System.currentTimeMillis()
                while (isActive) {
                    val stateSnapshot = _state.value
                    val holding = ((stateSnapshot.rawButtonMask or stateSnapshot.buttonMask) and 0xFFFF) != 0
                    var mask = opened.readButtonsMask(MAKCU_USB_READ_TIMEOUT_MS)
                    if (mask == null) {
                        if (holding && idleReads % MAKCU_HOLD_POLL_INTERVAL == 0) {
                            opened.sendCommandExact("km.buttons()")
                            opened.sendCommandExact("buttons()")
                            mask = opened.readButtonsMask(18)
                        } else if (!holding && idleReads % 180 == 0) {
                            opened.sendCommandExact("km.buttons()")
                            opened.sendCommandExact("buttons()")
                        }
                    }
                    if (mask == null) {
                        idleReads++
                        if (holding && idleReads % 300 == 0) {
                            opened.sendCommandExact("km.buttons(2,$MAKCU_BUTTON_STREAM_PERIOD_MS)")
                            opened.sendCommandExact("buttons(2,$MAKCU_BUTTON_STREAM_PERIOD_MS)")
                        }
                        if (idleReads % 40 == 0) {
                            _state.value = _state.value.copy(debugInfo = opened.debugSummary())
                        }
                        if (
                            holding &&
                            HoldSafetyConfig.enableStuckHoldRecovery &&
                            System.currentTimeMillis() - lastMaskUpdateMs >= HoldSafetyConfig.recoveryTimeoutMs
                        ) {
                            lastMaskUpdateMs = System.currentTimeMillis()
                            _state.value = _state.value.copy(
                                rawButtonMask = 0,
                                buttonMask = 0,
                                debugInfo = opened.debugSummary(),
                                status = "安全回退：疑似卡住长按，已清零并重启按键流"
                            )
                            opened.startButtonsStreamV2(mode = 2, periodMs = MAKCU_BUTTON_STREAM_PERIOD_MS)
                            opened.sendCommandExact("km.buttons(2,$MAKCU_BUTTON_STREAM_PERIOD_MS)")
                            opened.sendCommandExact("buttons(2,$MAKCU_BUTTON_STREAM_PERIOD_MS)")
                            idleReads = 0
                        }
                        delay(if (holding) 2 else 5)
                        continue
                    }
                    idleReads = 0
                    lastMaskUpdateMs = System.currentTimeMillis()
                    val rawMask = sanitizeRawMouseButtonMask(mask)
                    val mappedMask = normalizeMouseButtonMask(rawMask)
                    _state.value = _state.value.copy(
                        rawButtonMask = rawMask,
                        buttonMask = mappedMask,
                        debugInfo = opened.debugSummary()
                    )
                    delay(2)
                }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (t: Throwable) {
                val detail = t.message?.take(80)?.ifBlank { null } ?: t.javaClass.simpleName
                _state.value = _state.value.copy(
                    connected = false,
                    rawButtonMask = 0,
                    buttonMask = 0,
                    debugInfo = "",
                    status = "USB 控制异常: $detail"
                )
            } finally {
                val current = opened
                if (current != null && sessionRef.compareAndSet(current, null)) {
                    RuntimeBridge.bindSession(null)
                    current.close()
                }
                _state.value = _state.value.copy(connected = false, rawButtonMask = 0, buttonMask = 0, debugInfo = "")
            }
        }
    }

    fun requestButtonsSnapshot() {
        scope.launch {
            if (!snapshotQueryLock.tryLock()) return@launch
            try {
                var mask: Int? = null
                if (MakcuSerialEngine.isConnected()) {
                    mask = MakcuSerialEngine.readButtonsMask(18)
                    if (mask == null) {
                        mask = MakcuSerialEngine.queryButtonsMaskSnapshot(24)
                    }
                    if (mask == null) {
                        mask = MakcuSerialEngine.queryButtonsMaskFullSnapshot(42)
                    }
                } else {
                    val session = sessionRef.get()
                    if (session != null && session.canReadButtons()) {
                        mask = session.readButtonsMask(24)
                        if (mask == null) {
                            session.sendCommandExact(".buttons()")
                            session.sendCommandExact("km.buttons()")
                            session.sendCommandExact("buttons()")
                            mask = session.readButtonsMask(42)
                        }
                    }
                }
                if (mask != null) {
                    val rawMask = sanitizeRawMouseButtonMask(mask)
                    _state.value = _state.value.copy(
                        rawButtonMask = rawMask,
                        buttonMask = normalizeMouseButtonMask(rawMask),
                        debugInfo = when {
                            MakcuSerialEngine.isConnected() -> MakcuSerialEngine.debugSummary()
                            sessionRef.get() != null -> sessionRef.get()?.debugSummary().orEmpty()
                            else -> _state.value.debugInfo
                        }
                    )
                } else if (MakcuSerialEngine.isConnected()) {
                    _state.value = _state.value.copy(debugInfo = MakcuSerialEngine.debugSummary())
                } else if (sessionRef.get() != null) {
                    _state.value = _state.value.copy(debugInfo = sessionRef.get()?.debugSummary().orEmpty())
                }
            } finally {
                snapshotQueryLock.unlock()
            }
        }
    }

    fun recoverMakcuAfterCalibration() {
        scope.launch {
            if (!MakcuSerialEngine.isConnected()) return@launch
            MakcuSerialEngine.sendCommandExact("km.bypass(0)")
            MakcuSerialEngine.sendCommandExact("bypass(0)")
            MakcuSerialEngine.primeButtonsStream()
        }
    }

    fun disconnect(reason: String = "已断开", keepDeviceId: Boolean = false) {
        sessionJob?.cancel()
        sessionJob = null
        MakcuSerialEngine.disconnect()
        val old = sessionRef.getAndSet(null)
        RuntimeBridge.bindSession(null)
        old?.close()
        _state.value = if (keepDeviceId) {
            _state.value.copy(connected = false, rawButtonMask = 0, buttonMask = 0, debugInfo = "", status = reason)
        } else {
            MakcuLinkState(status = reason)
        }
    }
}

internal fun isValidRawButtonCode(value: Int): Boolean {
    if (value <= 0) return false
    if (value > 0xFFFF) return false
    return true
}

internal fun isSingleBitMask(value: Int): Boolean {
    if (value <= 0) return false
    return (value and (value - 1)) == 0
}

internal object MouseButtonMapper {
    private const val PREF_KEY = "makcu_button_map_v1"
    private val lock = Any()
    private val defaultRawBits = intArrayOf(0x01, 0x02, 0x04, 0x08, 0x10)
    @Volatile private var logicalToRawBits = defaultRawBits.copyOf()
    @Volatile private var loaded = false

    fun ensureLoaded(context: Context) {
        if (loaded) return
        synchronized(lock) {
            if (loaded) return
            val prefs = context.getSharedPreferences(AUTO_CONFIG_PREFS, Context.MODE_PRIVATE)
            val saved = prefs.getString(PREF_KEY, null)
            val parsed = saved
                ?.split(",")
                ?.mapNotNull { it.trim().toIntOrNull() }
                ?.takeIf { values ->
                    values.size == defaultRawBits.size &&
                        values.all { value -> isValidRawButtonCode(value) }
                }
            logicalToRawBits = parsed?.toIntArray() ?: defaultRawBits.copyOf()
            loaded = true
        }
    }

    fun snapshot(): IntArray {
        val mapping = logicalToRawBits
        return mapping.copyOf()
    }

    fun resetDefault(context: Context) {
        synchronized(lock) {
            logicalToRawBits = defaultRawBits.copyOf()
            loaded = true
            saveLocked(context)
        }
    }

    fun setRawBitForLogical(context: Context, logicalIndex: Int, rawBit: Int): Boolean {
        if (logicalIndex !in 0 until defaultRawBits.size) return false
        if (!isValidRawButtonCode(rawBit)) return false
        synchronized(lock) {
            ensureLoaded(context)
            val next = logicalToRawBits.copyOf()
            val existingIndex = next.indexOf(rawBit)
            if (existingIndex >= 0 && existingIndex != logicalIndex) {
                val old = next[logicalIndex]
                next[existingIndex] = old
            }
            next[logicalIndex] = rawBit
            logicalToRawBits = next
            saveLocked(context)
        }
        return true
    }

    fun mapRawToLogical(rawMask: Int): Int {
        val raw = sanitizeRawMouseButtonMask(rawMask)
        val mapping = logicalToRawBits
        // Some firmwares return per-button state as multi-bit code (e.g. 0x0D for right).
        // If user calibrated such code, exact-match has highest priority.
        var exactOutMask = 0
        for (i in mapping.indices) {
            val code = mapping[i]
            if (code > 0 && !isSingleBitMask(code) && raw == code) {
                exactOutMask = exactOutMask or MOUSE_BUTTON_INDICATORS[i].mask
            }
        }
        if (exactOutMask != 0) return exactOutMask and 0x1F

        var outMask = 0
        for (i in mapping.indices) {
            val code = mapping[i]
            if (code > 0 && isSingleBitMask(code) && (raw and code) == code) {
                outMask = outMask or MOUSE_BUTTON_INDICATORS[i].mask
            }
        }
        return outMask and 0x1F
    }

    private fun saveLocked(context: Context) {
        val encoded = logicalToRawBits.joinToString(",")
        context.getSharedPreferences(AUTO_CONFIG_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(PREF_KEY, encoded)
            .apply()
    }
}

internal fun sanitizeRawMouseButtonMask(rawMask: Int): Int {
    var mask = rawMask and 0xFFFF
    // Some MAKCU firmwares report right-click with an auxiliary side-bit.
    // Keep side buttons intact except the known ghost combination (right+upper only).
    var lowMask = mask and 0x1F
    val right = (lowMask and 0x02) != 0
    val upper = (lowMask and 0x08) != 0
    val others = lowMask and (0x01 or 0x04 or 0x10)
    if (right && upper && others == 0) {
        lowMask = lowMask and 0x17 // clear upper side bit
    }
    mask = (mask and 0xFFE0) or lowMask
    return mask and 0xFFFF
}

internal fun normalizeMouseButtonMask(rawMask: Int): Int {
    return MouseButtonMapper.mapRawToLogical(rawMask)
}

internal fun hotkeyTriggerMask(trigger: String): Int {
    return when (trigger.trim().lowercase(Locale.ROOT)) {
        "左", "left", "lbutton", "mouse1", "mouseleft" -> 0x01
        "右", "right", "rbutton", "mouse2", "mouseright" -> 0x02
        "中", "middle", "mbutton", "mouse3" -> 0x04
        "上侧", "侧上", "side1", "x1", "xbutton1", "mouse4" -> 0x08
        "下侧", "侧下", "side2", "x2", "xbutton2", "mouse5" -> 0x10
        else -> 0
    }
}

internal fun pickPrimaryRawButtonBit(rawMask: Int, usedBits: Int): Int {
    val mask = rawMask and 0xFFFF
    if (mask == 0) return 0
    val used = usedBits and 0xFFFF

    // Prefer full raw code for non-single-bit firmware responses.
    if (!isSingleBitMask(mask) && (used and mask) == 0) return mask

    for (bitIndex in 0..15) {
        val bit = 1 shl bitIndex
        if ((mask and bit) != 0 && (used and bit) == 0) return bit
    }

    if (!isSingleBitMask(mask)) return mask
    return mask
}

internal enum class MakcuDrawPattern(val label: String) {
    Square("画正方形"),
    Circle("画圆形")
}

internal data class UsbIoPath(
    val dataInterface: UsbInterface,
    val controlInterface: UsbInterface?,
    val outEndpoint: UsbEndpoint,
    val inEndpoint: UsbEndpoint?
)

internal data class UsbSendResult(
    val success: Boolean,
    val message: String
)

internal data class MakcuLinkNegotiation(
    val baudRate: Int,
    val isHandshakeVerified: Boolean,
    val serialConfigured: Boolean,
    val isWriteReady: Boolean,
    val lastWriteStatus: Int
)

internal class MakcuUsbSession(
    private val connection: UsbDeviceConnection,
    private val claimedInterfaces: List<UsbInterface>,
    private val outEndpoint: UsbEndpoint,
    private val inEndpoint: UsbEndpoint?,
    val dataInterfaceId: Int,
    val baudRate: Int,
    val isHandshakeVerified: Boolean,
    val serialConfigured: Boolean,
    val isWriteReady: Boolean,
    val outEndpointInfo: String,
    val outEndpointAddress: Int,
    val lastWriteStatus: Int
) {
    private val writeLock = Mutex()
    private val parseLock = Any()
    private val parserState = SharedMakcuButtonsParser.State()
    @Volatile private var debugLastHex: String = "--"
    @Volatile private var debugLastParser: String = "init"
    @Volatile private var debugLastMask: Int = -1
    @Volatile private var debugLastCount: Int = 0

    suspend fun sendCommand(rawCommand: String): UsbSendResult {
        val commands = buildMakcuCommandVariants(rawCommand).take(6)
        if (commands.isEmpty()) return UsbSendResult(success = false, message = "命令为空")
        val lineEndings = arrayOf("\r\n", "\n", "\r")
        return writeLock.withLock {
            var lastError = Int.MIN_VALUE
            commands.forEach { cmd ->
                lineEndings.forEach { ending ->
                    val payload = (cmd + ending).toByteArray(Charsets.US_ASCII)
                    val written = usbTransferOutWithRetry(connection, outEndpoint, payload, USB_TEST_COMMAND_TIMEOUT_MS)
                    if (written == payload.size) {
                        return@withLock UsbSendResult(success = true, message = "$cmd (${payload.size}B)")
                    }
                    lastError = written
                    runCatching { Thread.sleep(8) }
                }
            }
            UsbSendResult(success = false, message = "写入失败($lastError) ${usbEndpointSummary(outEndpoint)}")
        }
    }

    suspend fun sendCommandExact(rawCommand: String): UsbSendResult {
        val command = normalizeMakcuCommand(rawCommand)
        if (command.isBlank()) return UsbSendResult(success = false, message = "命令为空")
        val lineEndings = arrayOf("\r\n", "\n", "\r")
        return writeLock.withLock {
            var lastError = Int.MIN_VALUE
            lineEndings.forEach { ending ->
                val payload = (command + ending).toByteArray(Charsets.US_ASCII)
                val written = usbTransferOutWithRetry(connection, outEndpoint, payload, USB_TEST_COMMAND_TIMEOUT_MS)
                if (written == payload.size) {
                    return@withLock UsbSendResult(success = true, message = "$command (${payload.size}B)")
                }
                lastError = written
                runCatching { Thread.sleep(8) }
            }
            UsbSendResult(success = false, message = "写入失败($lastError) ${usbEndpointSummary(outEndpoint)}")
        }
    }

    suspend fun sendCommandBurst(rawCommand: String): UsbSendResult {
        val commands = buildMakcuCommandVariants(rawCommand).take(4)
        if (commands.isEmpty()) return UsbSendResult(success = false, message = "命令为空")
        val lineEndings = arrayOf("\r\n", "\n", "\r")
        return writeLock.withLock {
            var lastError = Int.MIN_VALUE
            var attempts = 0
            commands.forEach { cmd ->
                lineEndings.forEach { ending ->
                    attempts++
                    val payload = (cmd + ending).toByteArray(Charsets.US_ASCII)
                    val written = usbTransferOutWithRetry(connection, outEndpoint, payload, USB_TEST_COMMAND_TIMEOUT_MS)
                    if (written == payload.size) {
                        return@withLock UsbSendResult(success = true, message = "burst($attempts) $cmd")
                    }
                    lastError = written
                    runCatching { Thread.sleep(10) }
                }
            }
            UsbSendResult(success = false, message = "burst写入失败($lastError) ${usbEndpointSummary(outEndpoint)}")
        }
    }

    fun debugSummary(): String {
        val maskText = if (debugLastMask >= 0) {
            "0x${(debugLastMask and 0xFFFF).toString(16).uppercase(Locale.US)}"
        } else {
            "--"
        }
        return "USB c=$debugLastCount src=$debugLastParser m=$maskText rx=$debugLastHex"
    }

    private fun updateDebugRx(buffer: ByteArray, count: Int) {
        debugLastCount = count.coerceAtLeast(0)
        if (count > 0) {
            debugLastHex = hexPreview(buffer, count)
        }
    }

    private fun updateDebugParse(source: String, mask: Int?, data: ByteArray) {
        debugLastParser = source
        debugLastMask = mask ?: -1
        debugLastHex = hexPreview(data, data.size)
    }

    private fun hexPreview(buffer: ByteArray, count: Int, maxBytes: Int = 24): String {
        if (count <= 0) return "--"
        val end = count.coerceAtMost(buffer.size)
        val start = (end - maxBytes).coerceAtLeast(0)
        val sb = StringBuilder()
        for (i in start until end) {
            if (sb.isNotEmpty()) sb.append(' ')
            val v = buffer[i].toInt() and 0xFF
            if (v < 0x10) sb.append('0')
            sb.append(v.toString(16).uppercase(Locale.US))
        }
        return sb.toString()
    }

    suspend fun sendMouseButton(buttonMask: Int, pressed: Boolean): UsbSendResult {
        val aliases = when (buttonMask and 0x1F) {
            0x01 -> listOf("left", "lbutton")
            0x02 -> listOf("right", "rbutton")
            0x04 -> listOf("middle", "mbutton")
            0x08 -> listOf("side1", "x1", "xbutton1")
            0x10 -> listOf("side2", "x2", "xbutton2")
            else -> emptyList()
        }
        if (aliases.isEmpty()) return UsbSendResult(false, "不支持的按键")
        val value = if (pressed) 1 else 0
        aliases.forEach { alias ->
            val result = sendCommand("$alias($value)")
            if (result.success) return result
        }
        return UsbSendResult(false, "按键写入失败")
    }

    suspend fun sendV2Command(
        cmd: Int,
        payload: ByteArray = byteArrayOf(),
        expectAck: Boolean = false
    ): UsbSendResult {
        val frame = buildMakcuV2Frame(cmd, payload)
        return writeLock.withLock {
            val written = usbTransferOutWithRetry(connection, outEndpoint, frame, USB_TEST_COMMAND_TIMEOUT_MS)
            if (written != frame.size) {
                return@withLock UsbSendResult(success = false, message = "V2写入失败($written) ${usbEndpointSummary(outEndpoint)}")
            }
            if (!expectAck || inEndpoint == null) {
                return@withLock UsbSendResult(success = true, message = "V2 cmd=0x${cmd.toString(16)} tx")
            }
            val deadline = System.currentTimeMillis() + MAKCU_PROBE_TIMEOUT_MS
            while (System.currentTimeMillis() < deadline) {
                val ack = readNextV2FrameLocked((deadline - System.currentTimeMillis()).coerceAtLeast(1).toInt())
                    ?: break
                if (ack.first != cmd) {
                    continue
                }
                if (ack.second.isNotEmpty() && cmd != MAKCU_V2_CMD_VERSION) {
                    val status = ack.second[0].toInt() and 0xFF
                    if (status != 0) {
                        return@withLock UsbSendResult(success = false, message = "V2状态码=$status")
                    }
                }
                return@withLock UsbSendResult(success = true, message = "V2 cmd=0x${cmd.toString(16)} ok")
            }
            return@withLock UsbSendResult(success = false, message = "V2 cmd=0x${cmd.toString(16)} 无响应")
        }
    }

    suspend fun setEchoV2(enabled: Boolean): UsbSendResult {
        val value = if (enabled) 1 else 0
        return sendV2Command(MAKCU_V2_CMD_ECHO, byteArrayOf(value.toByte()), expectAck = true)
    }

    suspend fun setBypassV2(enabled: Boolean): UsbSendResult {
        val value = if (enabled) 1 else 0
        return sendV2Command(MAKCU_V2_CMD_BYPASS, byteArrayOf(value.toByte()), expectAck = true)
    }

    suspend fun startButtonsStreamV2(mode: Int, periodMs: Int): UsbSendResult {
        val payload = byteArrayOf(
            mode.coerceIn(0, 2).toByte(),
            periodMs.coerceIn(1, 255).toByte()
        )
        return sendV2Command(MAKCU_V2_CMD_BUTTONS, payload, expectAck = true)
    }

    suspend fun sendMoveV2(dx: Int, dy: Int): UsbSendResult {
        val x = dx.coerceIn(-32768, 32767)
        val y = dy.coerceIn(-32768, 32767)
        val compact = byteArrayOf(
            (x and 0xFF).toByte(),
            ((x shr 8) and 0xFF).toByte(),
            (y and 0xFF).toByte(),
            ((y shr 8) and 0xFF).toByte()
        )
        val compactResult = sendV2Command(MAKCU_V2_CMD_MOVE, compact, expectAck = false)
        if (compactResult.success) return compactResult
        val legacy = byteArrayOf(
            (x and 0xFF).toByte(),
            ((x shr 8) and 0xFF).toByte(),
            (y and 0xFF).toByte(),
            ((y shr 8) and 0xFF).toByte(),
            1, // segments
            0, // cx1
            0  // cy1
        )
        return sendV2Command(MAKCU_V2_CMD_MOVE, legacy, expectAck = false)
    }

    suspend fun sendMoveSmart(dx: Int, dy: Int): UsbSendResult {
        val moveCmd = "move($dx,$dy)"
        if (isHandshakeVerified) {
            var result = sendMoveV2(dx, dy)
            if (!result.success) result = sendCommand(moveCmd)
            if (!result.success) result = sendCommandBurst(moveCmd)
            return result
        }

        var anySuccess = false
        var firstSuccessMessage: String? = null
        var lastErrorMessage = "无可用发送通道"
        val exactCommands = listOf(
            ".move($dx,$dy)",
            "km.move($dx,$dy)",
            "move($dx,$dy)"
        )
        exactCommands.forEach { cmd ->
            val result = sendCommandExact(cmd)
            if (result.success) {
                anySuccess = true
                if (firstSuccessMessage == null) firstSuccessMessage = result.message
            } else {
                lastErrorMessage = result.message
            }
        }

        val v2Result = sendMoveV2(dx, dy)
        if (v2Result.success) {
            anySuccess = true
            if (firstSuccessMessage == null) firstSuccessMessage = v2Result.message
        } else {
            lastErrorMessage = v2Result.message
        }

        if (anySuccess) {
            return UsbSendResult(success = true, message = firstSuccessMessage ?: "best-effort move")
        }

        val burst = sendCommandBurst(moveCmd)
        if (burst.success) return burst
        return UsbSendResult(success = false, message = "move失败: $lastErrorMessage; burst=${burst.message}")
    }

    suspend fun readButtonsMask(timeoutMs: Int): Int? {
        val endpoint = inEndpoint ?: return null
        return writeLock.withLock {
            val readBuffer = ByteArray(256)
            val count = usbTransferIn(connection, endpoint, readBuffer, timeoutMs)
            synchronized(parseLock) {
                if (count > 0) {
                    updateDebugRx(readBuffer, count)
                } else {
                    debugLastCount = 0
                    if (debugLastParser == "init" || debugLastParser == "none") {
                        debugLastParser = "timeout"
                    }
                }
            }
            if (count <= 0) return@withLock parseButtonsMaskFallback()
            parseButtonsMask(readBuffer, count) ?: parseButtonsMaskFallback()
        }
    }

    fun canReadButtons(): Boolean = inEndpoint != null

    fun close() {
        runCatching {
            claimedInterfaces.forEach { intf ->
                runCatching { connection.releaseInterface(intf) }
            }
            connection.close()
        }
    }

    private fun parseButtonsMask(buffer: ByteArray, count: Int): Int? {
        synchronized(parseLock) {
            val result = SharedMakcuButtonsParser.parse(
                state = parserState,
                buffer = buffer,
                count = count,
                options = SharedMakcuButtonsParser.Options(
                    allowBareButtonsToken = false,
                    strictBinaryZeroGuard = false
                )
            )
            if (result != null) {
                updateDebugParse(result.source, result.mask, result.dataPreview)
                return result.mask
            }
            updateDebugParse("none", null, parserState.pendingBytes.toByteArray())
            return null
        }
    }

    private fun parseButtonsMaskFallback(): Int? {
        synchronized(parseLock) {
            return parseButtonsMask(byteArrayOf(), 0)
        }
    }

    private fun readNextV2FrameLocked(timeoutMs: Int): Pair<Int, ByteArray>? {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            synchronized(parseLock) {
                val ready = parseAnyV2Frame(parserState.pendingBytes.toByteArray())
                if (ready != null) {
                    trimPending(parserState.pendingBytes.toByteArray(), ready.third)
                    return ready.first to ready.second
                }
            }
            val endpoint = inEndpoint ?: return null
            val buffer = ByteArray(256)
            val read = usbTransferIn(connection, endpoint, buffer, 40)
            if (read > 0) {
                synchronized(parseLock) {
                    parserState.pendingBytes.write(buffer, 0, read)
                    updateDebugRx(buffer, read)
                }
            }
        }
        return null
    }

    private fun parseAnyV2Frame(data: ByteArray): Triple<Int, ByteArray, Int>? {
        var index = 0
        while (index + 4 <= data.size) {
            if ((data[index].toInt() and 0xFF) != MAKCU_V2_FRAME_HEAD) {
                index++
                continue
            }
            val cmd = data[index + 1].toInt() and 0xFF
            val len = (data[index + 2].toInt() and 0xFF) or ((data[index + 3].toInt() and 0xFF) shl 8)
            if (len < 0 || len > 2048) {
                index++
                continue
            }
            val frameEnd = index + 4 + len
            if (frameEnd > data.size) return null
            val payload = data.copyOfRange(index + 4, frameEnd)
            return Triple(cmd, payload, frameEnd)
        }
        return null
    }

    private fun trimPending(data: ByteArray, consume: Int) {
        parserState.pendingBytes.reset()
        if (consume < data.size) {
            parserState.pendingBytes.write(data, consume, data.size - consume)
        }
    }
}

internal suspend fun sendMakcuDrawPattern(session: MakcuUsbSession, pattern: MakcuDrawPattern): UsbSendResult {
    val stepDelayMs = MakcuTestConfig.drawStepDelayMs.coerceIn(2L, 22L)
    val moves = when (pattern) {
        MakcuDrawPattern.Square -> buildSquareMoves()
        MakcuDrawPattern.Circle -> buildCircleMoves()
    }
    if (moves.isEmpty()) return UsbSendResult(success = false, message = "${pattern.label} 轨迹为空")
    for ((index, move) in moves.withIndex()) {
        var lastResult = UsbSendResult(success = false, message = "未发送")
        repeat(3) { attempt ->
            val result = session.sendMoveSmart(move.first, move.second)
            lastResult = result
            if (result.success) return@repeat
            if (attempt < 2) delay(8)
        }
        if (!lastResult.success) {
            return UsbSendResult(
                success = false,
                message = "${pattern.label} 第${index + 1}步失败: ${lastResult.message}"
            )
        }
        delay(stepDelayMs)
    }
    return UsbSendResult(success = true, message = "${pattern.label} (${moves.size}步)")
}

internal suspend fun sendMakcuDrawPatternBroadcast(
    usbManager: UsbManager,
    device: UsbDevice,
    pattern: MakcuDrawPattern,
    preferred: MakcuUsbSession?
): UsbSendResult {
    val attempted = mutableListOf<String>()
    val usedPathKeys = mutableSetOf<String>()
    var anySuccess = false

    if (preferred != null) {
        val preferredResult = sendMakcuDrawPattern(preferred, pattern)
        attempted += "if=${preferred.dataInterfaceId},baud=${preferred.baudRate},${preferred.outEndpointInfo},${preferredResult.message}"
        usedPathKeys += "${preferred.dataInterfaceId}:${preferred.outEndpointAddress}"
        if (preferredResult.success) anySuccess = true
    }

    val candidates = findUsbIoCandidates(device)
    for (path in candidates) {
        val pathKey = "${path.dataInterface.id}:${path.outEndpoint.address and 0xFF}"
        if (usedPathKeys.contains(pathKey)) continue
        val session = openMakcuUsbSessionForPath(usbManager, device, path, requireWriteReady = true)
            ?: openMakcuUsbSessionForPath(usbManager, device, path, requireWriteReady = false)
            ?: continue
        try {
            val result = sendMakcuDrawPattern(session, pattern)
            attempted += "if=${session.dataInterfaceId},baud=${session.baudRate},${session.outEndpointInfo},${result.message}"
            usedPathKeys += pathKey
            if (result.success) anySuccess = true
        } finally {
            session.close()
        }
    }

    return if (attempted.isNotEmpty() && anySuccess) {
        UsbSendResult(success = true, message = "${pattern.label} 广播发送: ${attempted.joinToString(" | ")}")
    } else if (attempted.isNotEmpty()) {
        UsbSendResult(success = false, message = "${pattern.label} 广播失败: ${attempted.joinToString(" | ")}")
    } else {
        UsbSendResult(success = false, message = "未找到可用 USB 发送通道")
    }
}

internal fun buildSquareMoves(side: Int = 240, stepsPerEdge: Int = 12): List<Pair<Int, Int>> {
    val step = (side / stepsPerEdge.toFloat()).roundToInt().coerceAtLeast(1)
    return buildList {
        repeat(stepsPerEdge) { add(step to 0) }
        repeat(stepsPerEdge) { add(0 to step) }
        repeat(stepsPerEdge) { add(-step to 0) }
        repeat(stepsPerEdge) { add(0 to -step) }
    }
}

internal fun buildCircleMoves(radius: Int = 120, segments: Int = 48): List<Pair<Int, Int>> {
    var prevX = radius
    var prevY = 0
    return buildList {
        for (i in 1..segments) {
            val angle = 2.0 * Math.PI * i / segments
            val x = (radius * cos(angle)).roundToInt()
            val y = (radius * sin(angle)).roundToInt()
            val dx = x - prevX
            val dy = y - prevY
            if (dx != 0 || dy != 0) add(dx to dy)
            prevX = x
            prevY = y
        }
    }
}

internal suspend fun sendMakcuDrawPatternSerial(pattern: MakcuDrawPattern): UsbSendResult {
    if (!MakcuSerialEngine.isConnected()) {
        return UsbSendResult(success = false, message = "串口未连接")
    }
    val stepDelayMs = MakcuTestConfig.drawStepDelayMs.coerceIn(2L, 22L)
    val moves = when (pattern) {
        MakcuDrawPattern.Square -> buildSquareMoves()
        MakcuDrawPattern.Circle -> buildCircleMoves()
    }
    if (moves.isEmpty()) return UsbSendResult(success = false, message = "${pattern.label} 轨迹为空")
    for ((index, move) in moves.withIndex()) {
        val result = MakcuSerialEngine.sendMove(move.first, move.second)
        if (!result.success) {
            return UsbSendResult(
                success = false,
                message = "${pattern.label} 第${index + 1}步失败: ${result.message}"
            )
        }
        delay(stepDelayMs)
    }
    return UsbSendResult(success = true, message = "${pattern.label} 串口发送成功(${moves.size}步)")
}

internal suspend fun sendKmboxDrawPattern(session: KmboxNetSession, pattern: MakcuDrawPattern): UsbSendResult {
    val stepDelayMs = MakcuTestConfig.drawStepDelayMs.coerceIn(2L, 22L)
    val moves = when (pattern) {
        MakcuDrawPattern.Square -> buildSquareMoves()
        MakcuDrawPattern.Circle -> buildCircleMoves()
    }
    if (moves.isEmpty()) return UsbSendResult(success = false, message = "${pattern.label} 轨迹为空")
    for ((index, move) in moves.withIndex()) {
        val result = session.sendMove(move.first, move.second)
        if (!result.success) {
            return UsbSendResult(success = false, message = "${pattern.label} 第${index + 1}步失败: ${result.message}")
        }
        delay(stepDelayMs)
    }
    return UsbSendResult(success = true, message = "${pattern.label} KMBOX 发送成功(${moves.size}步)")
}

internal fun openMakcuUsbSession(usbManager: UsbManager, device: UsbDevice): MakcuUsbSession? {
    if (!usbManager.hasPermission(device)) return null
    val candidates = findUsbIoCandidates(device)
    if (candidates.isEmpty()) return null
    var writeReadyWithInputFallback: MakcuUsbSession? = null
    var writeReadyFallback: MakcuUsbSession? = null
    var weakWithInputFallback: MakcuUsbSession? = null
    var weakFallback: MakcuUsbSession? = null

    fun takeSession(session: MakcuUsbSession): MakcuUsbSession? {
        if (session.isHandshakeVerified) {
            writeReadyWithInputFallback?.close()
            writeReadyFallback?.close()
            weakWithInputFallback?.close()
            weakFallback?.close()
            return session
        }
        val hasInput = session.canReadButtons()
        if (session.isWriteReady && hasInput) {
            if (writeReadyWithInputFallback == null) {
                writeReadyWithInputFallback = session
            } else {
                session.close()
            }
        } else if (session.isWriteReady) {
            if (writeReadyFallback == null) {
                writeReadyFallback = session
            } else {
                session.close()
            }
        } else if (hasInput) {
            if (weakWithInputFallback == null) {
                weakWithInputFallback = session
            } else {
                session.close()
            }
        } else if (weakFallback == null) {
            weakFallback = session
        } else {
            session.close()
        }
        return null
    }

    // Pass 1: full negotiation + write probe (preferred)
    candidates.forEach { path ->
        val session = openMakcuUsbSessionForPath(usbManager, device, path, requireWriteReady = true)
            ?: return@forEach
        val picked = takeSession(session)
        if (picked != null) return picked
    }
    if (writeReadyWithInputFallback != null) {
        writeReadyFallback?.close()
        weakWithInputFallback?.close()
        weakFallback?.close()
        return writeReadyWithInputFallback
    }
    if (writeReadyFallback != null) {
        weakWithInputFallback?.close()
        weakFallback?.close()
        return writeReadyFallback
    }

    // Pass 2: raw fallback path, keep session alive for broadcast command tries.
    candidates.forEach { path ->
        val session = openMakcuUsbSessionForPath(usbManager, device, path, requireWriteReady = false)
            ?: return@forEach
        val picked = takeSession(session)
        if (picked != null) return picked
    }

    if (writeReadyWithInputFallback != null) {
        writeReadyFallback?.close()
        weakWithInputFallback?.close()
        weakFallback?.close()
        return writeReadyWithInputFallback
    }
    if (writeReadyFallback != null) {
        weakWithInputFallback?.close()
        weakFallback?.close()
        return writeReadyFallback
    }
    if (weakWithInputFallback != null) {
        weakFallback?.close()
        return weakWithInputFallback
    }
    return weakFallback
}

internal fun openMakcuUsbSessionForPath(
    usbManager: UsbManager,
    device: UsbDevice,
    path: UsbIoPath,
    requireWriteReady: Boolean = true
): MakcuUsbSession? {
    val connection = usbManager.openDevice(device) ?: return null
    return try {
        val isCh343 = device.vendorId == MAKCU_VENDOR_ID && device.productId == MAKCU_PID_CH343
        val claimed = mutableListOf<UsbInterface>()
        val dataClaimed = connection.claimInterface(path.dataInterface, true) ||
            connection.claimInterface(path.dataInterface, false)
        if (!dataClaimed) {
            runCatching { connection.close() }
            return null
        }
        claimed += path.dataInterface
        runCatching { connection.setInterface(path.dataInterface) }
        if (path.controlInterface != null && path.controlInterface.id != path.dataInterface.id) {
            val ctrlClaimed = connection.claimInterface(path.controlInterface, true) ||
                connection.claimInterface(path.controlInterface, false)
            if (ctrlClaimed) {
                claimed += path.controlInterface
                runCatching { connection.setInterface(path.controlInterface) }
            }
        }
        val negotiation = if (requireWriteReady) {
            negotiateMakcuBaud(connection, device, path)
        } else {
            val rawBaud = MAKCU_SERIAL_BAUD
            var configured = runCatching { configureMakcuSerial(connection, device, path, rawBaud) }.getOrDefault(false)
            var selectedBaud = rawBaud
            if (!configured && isCh343) {
                configured = runCatching { configureMakcuSerial(connection, device, path, MAKCU_FALLBACK_BAUD) }.getOrDefault(false)
                if (configured) selectedBaud = MAKCU_FALLBACK_BAUD
            }
            MakcuLinkNegotiation(
                baudRate = selectedBaud,
                isHandshakeVerified = false,
                serialConfigured = configured,
                isWriteReady = dataClaimed,
                lastWriteStatus = if (configured) 0 else -9
            )
        }
        if (requireWriteReady && !negotiation.isWriteReady) {
            claimed.forEach { intf -> runCatching { connection.releaseInterface(intf) } }
            runCatching { connection.close() }
            return null
        }
        MakcuUsbSession(
            connection = connection,
            claimedInterfaces = claimed,
            outEndpoint = path.outEndpoint,
            inEndpoint = path.inEndpoint,
            dataInterfaceId = path.dataInterface.id,
            baudRate = negotiation.baudRate,
            isHandshakeVerified = negotiation.isHandshakeVerified,
            serialConfigured = negotiation.serialConfigured,
            isWriteReady = negotiation.isWriteReady,
            outEndpointInfo = usbEndpointSummary(path.outEndpoint),
            outEndpointAddress = path.outEndpoint.address and 0xFF,
            lastWriteStatus = negotiation.lastWriteStatus
        )
    } catch (_: Throwable) {
        runCatching { connection.releaseInterface(path.dataInterface) }
        if (path.controlInterface != null && path.controlInterface.id != path.dataInterface.id) {
            runCatching { connection.releaseInterface(path.controlInterface) }
        }
        runCatching { connection.close() }
        null
    }
}

internal fun findUsbIoCandidates(device: UsbDevice): List<UsbIoPath> {
    data class RankedCandidate(
        val path: UsbIoPath,
        val score: Int
    )

    val allInterfaces = (0 until device.interfaceCount).map { device.getInterface(it) }
    val controlInterface = allInterfaces.firstOrNull { it.interfaceClass == UsbConstants.USB_CLASS_COMM }
    val ranked = mutableListOf<RankedCandidate>()

    allInterfaces.forEach { intf ->
        val outEndpoints = mutableListOf<UsbEndpoint>()
        val inEndpoints = mutableListOf<UsbEndpoint>()
        for (idx in 0 until intf.endpointCount) {
            val ep = intf.getEndpoint(idx)
            if (ep.direction == UsbConstants.USB_DIR_OUT) {
                outEndpoints += ep
            } else if (ep.direction == UsbConstants.USB_DIR_IN) {
                inEndpoints += ep
            }
        }
        if (outEndpoints.isEmpty()) return@forEach

        val preferredIn = inEndpoints.firstOrNull { it.type == UsbConstants.USB_ENDPOINT_XFER_BULK }
            ?: inEndpoints.firstOrNull { it.type == UsbConstants.USB_ENDPOINT_XFER_INT }
            ?: inEndpoints.firstOrNull()

        outEndpoints.forEachIndexed { order, outEp ->
            var score = when (outEp.type) {
                UsbConstants.USB_ENDPOINT_XFER_BULK -> 100
                UsbConstants.USB_ENDPOINT_XFER_INT -> 80
                else -> 55
            }
            score += when (preferredIn?.type) {
                UsbConstants.USB_ENDPOINT_XFER_BULK -> 35
                UsbConstants.USB_ENDPOINT_XFER_INT -> 20
                null -> -45
                else -> 10
            }
            if (intf.interfaceClass == UsbConstants.USB_CLASS_VENDOR_SPEC) score += 8
            if (intf.interfaceClass == 0x0A) score += 8 // CDC DATA
            if ((outEp.address and 0xFF) == 0x02) score += 3
            score -= order
            ranked += RankedCandidate(
                path = UsbIoPath(
                    dataInterface = intf,
                    controlInterface = controlInterface?.takeIf { it.id != intf.id },
                    outEndpoint = outEp,
                    inEndpoint = preferredIn
                ),
                score = score
            )
        }
    }

    return ranked
        .sortedWith(
            compareByDescending<RankedCandidate> { it.path.inEndpoint != null }
                .thenByDescending { it.score }
        )
        .map { it.path }
}

internal fun negotiateMakcuBaud(
    connection: UsbDeviceConnection,
    device: UsbDevice,
    path: UsbIoPath
): MakcuLinkNegotiation {
    val isCh343 = device.vendorId == MAKCU_VENDOR_ID && device.productId == MAKCU_PID_CH343
    val baudCandidates = if (isCh343) MAKCU_BAUD_CANDIDATES_CH343 else MAKCU_BAUD_CANDIDATES
    val probeIn = path.inEndpoint
    var fallbackWritable: MakcuLinkNegotiation? = null
    var lastWriteStatus = Int.MIN_VALUE

    fun preferFallback(current: MakcuLinkNegotiation?, next: MakcuLinkNegotiation): MakcuLinkNegotiation {
        if (current == null) return next
        return when {
            next.isHandshakeVerified && !current.isHandshakeVerified -> next
            next.isHandshakeVerified == current.isHandshakeVerified && next.isHandshakeVerified && next.baudRate > current.baudRate -> next
            next.isHandshakeVerified == current.isHandshakeVerified && !next.isHandshakeVerified && isCh343 -> current
            next.isHandshakeVerified == current.isHandshakeVerified && !next.isHandshakeVerified && !isCh343 && next.baudRate > current.baudRate -> next
            next.isHandshakeVerified == current.isHandshakeVerified && next.baudRate == current.baudRate && next.lastWriteStatus > current.lastWriteStatus -> next
            else -> current
        }
    }

    for (baud in baudCandidates) {
        if (!configureMakcuSerial(connection, device, path, baud)) continue
        val writeStatus = probeMakcuWritableOut(connection, path.outEndpoint)
        lastWriteStatus = writeStatus
        if (writeStatus < 0) continue
        if (probeIn == null) return MakcuLinkNegotiation(baud, false, true, true, writeStatus)
        if (probeMakcuVersion(connection, path.outEndpoint, probeIn)) {
            if (baud != MAKCU_SERIAL_BAUD) {
                val switchSent =
                    writeMakcuAscii(connection, path.outEndpoint, "baud($MAKCU_SERIAL_BAUD)") ||
                    writeMakcuAscii(connection, path.outEndpoint, "km.baud($MAKCU_SERIAL_BAUD)")
                if (switchSent) {
                    runCatching { Thread.sleep(30) }
                    val switchedOk = configureMakcuSerial(connection, device, path, MAKCU_SERIAL_BAUD)
                    val switchedWrite = if (switchedOk) probeMakcuWritableOut(connection, path.outEndpoint) else -1
                    val switchedProbe = switchedOk && switchedWrite >= 0 && probeMakcuVersion(connection, path.outEndpoint, probeIn)
                    if (switchedProbe) return MakcuLinkNegotiation(MAKCU_SERIAL_BAUD, true, true, true, switchedWrite)
                    if (switchedWrite >= 0) {
                        fallbackWritable = preferFallback(
                            fallbackWritable,
                            MakcuLinkNegotiation(MAKCU_SERIAL_BAUD, false, true, true, switchedWrite)
                        )
                    }
                }
            }
            return MakcuLinkNegotiation(baud, true, true, true, writeStatus)
        }
        fallbackWritable = preferFallback(
            fallbackWritable,
            MakcuLinkNegotiation(baud, false, true, true, writeStatus)
        )
    }

    if (fallbackWritable != null) return fallbackWritable

    // Fallback: keep raw channel alive even if setup/probe failed, still try command sends.
    if (configureMakcuSerial(connection, device, path, MAKCU_SERIAL_BAUD)) {
        val writeStatus = probeMakcuWritableOut(connection, path.outEndpoint)
        lastWriteStatus = writeStatus
        if (writeStatus >= 0) return MakcuLinkNegotiation(MAKCU_SERIAL_BAUD, false, true, true, writeStatus)
    }
    if (configureMakcuSerial(connection, device, path, MAKCU_FALLBACK_BAUD)) {
        val writeStatus = probeMakcuWritableOut(connection, path.outEndpoint)
        lastWriteStatus = writeStatus
        if (writeStatus >= 0) return MakcuLinkNegotiation(MAKCU_FALLBACK_BAUD, false, true, true, writeStatus)
    }
    return MakcuLinkNegotiation(MAKCU_FALLBACK_BAUD, false, false, false, lastWriteStatus)
}

internal fun configureMakcuSerial(
    connection: UsbDeviceConnection,
    device: UsbDevice,
    path: UsbIoPath,
    baudRate: Int
): Boolean {
    // Safety-first mode for KM/MAKCU boxes:
    // Some ROMs crash in low-level controlTransfer during CH34x/CDC init.
    // Keep raw USB channel alive first; command-level probing will decide usability.
    if (device.vendorId == MAKCU_VENDOR_ID) return true
    return if (path.controlInterface != null) {
        setupCdcAcmSerial(connection, path.controlInterface.id, baudRate)
    } else {
        true
    }
}

internal fun probeMakcuVersion(
    connection: UsbDeviceConnection,
    outEndpoint: UsbEndpoint,
    inEndpoint: UsbEndpoint
): Boolean {
    fun isValidVersionResponse(resp: String?): Boolean {
        val text = resp.orEmpty().lowercase(Locale.US)
        if (text.isBlank()) return false
        if (text.contains("version")) return true
        return Regex("""\bv\d+\.\d+(\.\d+)?\b""").containsMatchIn(text)
    }

    clearUsbReadBuffer(connection, inEndpoint)
    if (writeMakcuV2(connection, outEndpoint, MAKCU_V2_CMD_VERSION, byteArrayOf())) {
        val v2 = readMakcuV2(connection, inEndpoint, MAKCU_PROBE_TIMEOUT_MS)
        if (v2 != null && v2.first == MAKCU_V2_CMD_VERSION && v2.second.isNotEmpty()) return true
    }
    if (writeMakcuAscii(connection, outEndpoint, "version()")) {
        val resp = readMakcuAscii(connection, inEndpoint, MAKCU_PROBE_TIMEOUT_MS)
        if (isValidVersionResponse(resp)) return true
    }
    if (writeMakcuAscii(connection, outEndpoint, "km.version()")) {
        val resp = readMakcuAscii(connection, inEndpoint, MAKCU_PROBE_TIMEOUT_MS)
        if (isValidVersionResponse(resp)) return true
    }
    if (writeMakcuAscii(connection, outEndpoint, "m.version()")) {
        val resp = readMakcuAscii(connection, inEndpoint, MAKCU_PROBE_TIMEOUT_MS)
        if (isValidVersionResponse(resp)) return true
    }
    if (writeMakcuAscii(connection, outEndpoint, "M.version()")) {
        val resp = readMakcuAscii(connection, inEndpoint, MAKCU_PROBE_TIMEOUT_MS)
        if (isValidVersionResponse(resp)) return true
    }
    return false
}

internal fun probeMakcuWritableOut(
    connection: UsbDeviceConnection,
    outEndpoint: UsbEndpoint
): Int {
    val frame = buildMakcuV2Frame(MAKCU_V2_CMD_VERSION, byteArrayOf())
    val v2Written = usbTransferOutWithRetry(connection, outEndpoint, frame, USB_TEST_COMMAND_TIMEOUT_MS)
    if (v2Written == frame.size) return v2Written

    val ascii = "version()\r".toByteArray(Charsets.US_ASCII)
    val asciiWritten = usbTransferOutWithRetry(connection, outEndpoint, ascii, USB_TEST_COMMAND_TIMEOUT_MS)
    if (asciiWritten == ascii.size) return asciiWritten

    return if (asciiWritten < 0) asciiWritten else v2Written
}

internal fun writeMakcuV2(
    connection: UsbDeviceConnection,
    outEndpoint: UsbEndpoint,
    cmd: Int,
    payload: ByteArray
): Boolean {
    val frame = buildMakcuV2Frame(cmd, payload)
    val written = usbTransferOut(connection, outEndpoint, frame, USB_TEST_COMMAND_TIMEOUT_MS)
    return written == frame.size
}

internal fun readMakcuV2(
    connection: UsbDeviceConnection,
    inEndpoint: UsbEndpoint,
    timeoutMs: Int
): Pair<Int, ByteArray>? {
    val output = ByteArrayOutputStream()
    val chunk = ByteArray(256)
    val deadline = System.currentTimeMillis() + timeoutMs
    while (System.currentTimeMillis() < deadline) {
        val read = usbTransferIn(connection, inEndpoint, chunk, 40)
        if (read <= 0) continue
        output.write(chunk, 0, read)
        val frame = parseMakcuV2Frame(output.toByteArray())
        if (frame != null) return frame.first to frame.second
    }
    return null
}

internal fun parseMakcuV2Frame(data: ByteArray): Triple<Int, ByteArray, Int>? {
    var index = 0
    while (index + 4 <= data.size) {
        if ((data[index].toInt() and 0xFF) != MAKCU_V2_FRAME_HEAD) {
            index++
            continue
        }
        val cmd = data[index + 1].toInt() and 0xFF
        val len = (data[index + 2].toInt() and 0xFF) or ((data[index + 3].toInt() and 0xFF) shl 8)
        if (len < 0 || len > 2048) {
            index++
            continue
        }
        val frameEnd = index + 4 + len
        if (frameEnd > data.size) return null
        val payload = data.copyOfRange(index + 4, frameEnd)
        return Triple(cmd, payload, frameEnd)
    }
    return null
}

internal fun usbInterfaceDigest(device: UsbDevice): String {
    if (device.interfaceCount <= 0) return "if=0"
    return buildString {
        append("if=")
        append(device.interfaceCount)
        append(" [")
        for (i in 0 until device.interfaceCount) {
            val intf = device.getInterface(i)
            if (i > 0) append(";")
            var out = 0
            var input = 0
            for (e in 0 until intf.endpointCount) {
                val ep = intf.getEndpoint(e)
                if (ep.direction == UsbConstants.USB_DIR_OUT) out++ else if (ep.direction == UsbConstants.USB_DIR_IN) input++
            }
            append("${intf.id}:${intf.interfaceClass}/${intf.interfaceSubclass} e${intf.endpointCount} o$out i$input")
        }
        append("]")
    }
}

internal fun summarizeUsbCandidates(candidates: List<UsbIoPath>, limit: Int = 4): String {
    if (candidates.isEmpty()) return "cand=0"
    return candidates.take(limit).joinToString(" | ") { path ->
        val inPart = path.inEndpoint?.let { " in=0x${(it.address and 0xFF).toString(16)}" } ?: ""
        "if=${path.dataInterface.id} ${usbEndpointSummary(path.outEndpoint)}$inPart"
    }
}

internal fun usbTransferOut(
    connection: UsbDeviceConnection,
    endpoint: UsbEndpoint,
    payload: ByteArray,
    timeoutMs: Int
): Int {
    return when (endpoint.type) {
        UsbConstants.USB_ENDPOINT_XFER_BULK -> {
            val bulk = connection.bulkTransfer(endpoint, payload, payload.size, timeoutMs)
            if (bulk >= 0) bulk else usbRequestTransferOut(connection, endpoint, payload, timeoutMs)
        }
        UsbConstants.USB_ENDPOINT_XFER_INT -> {
            usbRequestTransferOut(connection, endpoint, payload, timeoutMs)
        }
        else -> -2
    }
}

internal fun usbTransferOutWithRetry(
    connection: UsbDeviceConnection,
    endpoint: UsbEndpoint,
    payload: ByteArray,
    timeoutMs: Int
): Int {
    val first = usbTransferOut(connection, endpoint, payload, timeoutMs)
    if (first >= 0) return first
    clearUsbEndpointHalt(connection, endpoint)
    runCatching { Thread.sleep(12) }
    return usbTransferOut(connection, endpoint, payload, timeoutMs)
}

internal fun usbTransferIn(
    connection: UsbDeviceConnection,
    endpoint: UsbEndpoint,
    buffer: ByteArray,
    timeoutMs: Int
): Int {
    return when (endpoint.type) {
        UsbConstants.USB_ENDPOINT_XFER_BULK -> {
            val bulk = connection.bulkTransfer(endpoint, buffer, buffer.size, timeoutMs)
            if (bulk >= 0) bulk else usbRequestTransferIn(connection, endpoint, buffer, timeoutMs)
        }
        UsbConstants.USB_ENDPOINT_XFER_INT -> {
            usbRequestTransferIn(connection, endpoint, buffer, timeoutMs)
        }
        else -> -2
    }
}

internal fun usbRequestTransferOut(
    connection: UsbDeviceConnection,
    endpoint: UsbEndpoint,
    payload: ByteArray,
    timeoutMs: Int
): Int {
    val request = UsbRequest()
    if (!request.initialize(connection, endpoint)) return -1
    try {
        val buffer = ByteBuffer.allocateDirect(payload.size)
        buffer.put(payload)
        buffer.flip()
        val queued = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            request.queue(buffer)
        } else {
            @Suppress("DEPRECATION")
            request.queue(buffer, payload.size)
        }
        if (!queued) return -1
        val completed = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                connection.requestWait(timeoutMs.toLong())
            } else {
                connection.requestWait()
            }
        } catch (_: TimeoutException) {
            runCatching { request.cancel() }
            return -110
        }
        return if (completed == request) payload.size else -1
    } finally {
        request.close()
    }
}

internal fun usbRequestTransferIn(
    connection: UsbDeviceConnection,
    endpoint: UsbEndpoint,
    buffer: ByteArray,
    timeoutMs: Int
): Int {
    val request = UsbRequest()
    if (!request.initialize(connection, endpoint)) return -1
    try {
        val direct = ByteBuffer.allocateDirect(buffer.size)
        val queued = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            request.queue(direct)
        } else {
            @Suppress("DEPRECATION")
            request.queue(direct, buffer.size)
        }
        if (!queued) return -1
        val completed = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                connection.requestWait(timeoutMs.toLong())
            } else {
                connection.requestWait()
            }
        } catch (_: TimeoutException) {
            runCatching { request.cancel() }
            return 0
        }
        if (completed != request) return -1
        val count = direct.position()
        if (count <= 0) return 0
        direct.flip()
        val copyLen = count.coerceAtMost(buffer.size)
        direct.get(buffer, 0, copyLen)
        return copyLen
    } finally {
        request.close()
    }
}

internal fun clearUsbEndpointHalt(connection: UsbDeviceConnection, endpoint: UsbEndpoint) {
    val requestType = UsbConstants.USB_DIR_OUT or UsbConstants.USB_TYPE_STANDARD or 0x02
    val requestClearFeature = 0x01
    val featureEndpointHalt = 0
    runCatching {
        connection.controlTransfer(
            requestType,
            requestClearFeature,
            featureEndpointHalt,
            endpoint.address and 0xFF,
            null,
            0,
            USB_TEST_COMMAND_TIMEOUT_MS
        )
    }
}

internal fun usbEndpointSummary(endpoint: UsbEndpoint): String {
    val type = when (endpoint.type) {
        UsbConstants.USB_ENDPOINT_XFER_BULK -> "bulk"
        UsbConstants.USB_ENDPOINT_XFER_INT -> "int"
        UsbConstants.USB_ENDPOINT_XFER_CONTROL -> "ctrl"
        UsbConstants.USB_ENDPOINT_XFER_ISOC -> "isoc"
        else -> "unknown"
    }
    val dir = if (endpoint.direction == UsbConstants.USB_DIR_OUT) "out" else "in"
    return "[ep=0x${(endpoint.address and 0xFF).toString(16)} $dir/$type mps=${endpoint.maxPacketSize}]"
}

internal fun writeMakcuAscii(
    connection: UsbDeviceConnection,
    outEndpoint: UsbEndpoint,
    rawCommand: String
): Boolean {
    val commands = buildMakcuCommandVariants(rawCommand).take(3)
    if (commands.isEmpty()) return false
    val endings = arrayOf("\r\n", "\n", "\r")
    commands.forEach { command ->
        endings.forEach { ending ->
            val payload = (command + ending).toByteArray(Charsets.US_ASCII)
            val written = usbTransferOutWithRetry(connection, outEndpoint, payload, USB_TEST_COMMAND_TIMEOUT_MS)
            if (written == payload.size) return true
            runCatching { Thread.sleep(8) }
        }
    }
    return false
}

internal fun readMakcuAscii(
    connection: UsbDeviceConnection,
    inEndpoint: UsbEndpoint,
    timeoutMs: Int
): String? {
    val buf = ByteArray(256)
    val output = ByteArrayOutputStream()
    val deadline = System.currentTimeMillis() + timeoutMs
    while (System.currentTimeMillis() < deadline) {
        val read = usbTransferIn(connection, inEndpoint, buf, 40)
        if (read > 0) {
            output.write(buf, 0, read)
            val text = output.toByteArray().toString(Charsets.ISO_8859_1)
            if (text.contains("km.") || text.contains(">>>")) return text
        }
    }
    return if (output.size() > 0) output.toByteArray().toString(Charsets.ISO_8859_1) else null
}

internal fun clearUsbReadBuffer(connection: UsbDeviceConnection, inEndpoint: UsbEndpoint) {
    val drain = ByteArray(128)
    repeat(4) {
        val read = usbTransferIn(connection, inEndpoint, drain, 10)
        if (read <= 0) return
    }
}

internal fun setupCdcAcmSerial(connection: UsbDeviceConnection, controlInterfaceId: Int, baudRate: Int): Boolean {
    val lineCoding = ByteArray(7).apply {
        this[0] = (baudRate and 0xFF).toByte()
        this[1] = ((baudRate shr 8) and 0xFF).toByte()
        this[2] = ((baudRate shr 16) and 0xFF).toByte()
        this[3] = ((baudRate shr 24) and 0xFF).toByte()
        this[4] = 0
        this[5] = 0
        this[6] = 8
    }
    val setLineCoding = connection.controlTransfer(
        UsbConstants.USB_DIR_OUT or UsbConstants.USB_TYPE_CLASS or 0x01,
        0x20,
        0,
        controlInterfaceId,
        lineCoding,
        lineCoding.size,
        USB_TEST_COMMAND_TIMEOUT_MS
    )
    if (setLineCoding < 0) return false

    val setControlLine = connection.controlTransfer(
        UsbConstants.USB_DIR_OUT or UsbConstants.USB_TYPE_CLASS or 0x01,
        0x22,
        0x03,
        controlInterfaceId,
        null,
        0,
        USB_TEST_COMMAND_TIMEOUT_MS
    )
    return setControlLine >= 0
}

internal fun setupCh34xSerial(connection: UsbDeviceConnection, baudRate: Int): Boolean {
    fun controlOut(request: Int, value: Int, index: Int): Boolean {
        return connection.controlTransfer(
            UsbConstants.USB_DIR_OUT or UsbConstants.USB_TYPE_VENDOR,
            request,
            value,
            index,
            null,
            0,
            USB_TEST_COMMAND_TIMEOUT_MS
        ) >= 0
    }

    fun controlIn(request: Int, value: Int, index: Int, buffer: ByteArray): Boolean {
        return connection.controlTransfer(
            UsbConstants.USB_DIR_IN or UsbConstants.USB_TYPE_VENDOR,
            request,
            value,
            index,
            buffer,
            buffer.size,
            USB_TEST_COMMAND_TIMEOUT_MS
        ) >= 0
    }

    val scratch = ByteArray(8)
    if (!controlIn(0x5F, 0, 0, scratch)) return false
    if (!controlOut(0xA1, 0, 0)) return false
    if (!setCh34xBaudRate(connection, 9_600)) return false
    if (!controlIn(0x95, 0x2518, 0, scratch)) return false
    if (!controlOut(0x9A, 0x2518, 0xC3)) return false
    if (!controlIn(0x95, 0x0706, 0, scratch)) return false
    if (!controlOut(0xA1, 0x501F, 0xD90A)) return false
    if (!setCh34xBaudRate(connection, 9_600)) return false
    val dtrRtsInverted = 0xFFFF
    if (!controlOut(0xA4, dtrRtsInverted, 0)) return false
    if (!controlIn(0x95, 0x0706, 0, scratch)) return false
    if (!setCh34xBaudRate(connection, baudRate)) return false
    return true
}

internal fun setCh34xBaudRate(connection: UsbDeviceConnection, baudRate: Int): Boolean {
    if (baudRate <= 0) return false
    var factor = 1_532_620_800L / baudRate
    var divisor = 3L
    while (factor > 0xFFF0L && divisor > 0) {
        factor = factor shr 3
        divisor--
    }
    if (factor > 0xFFF0L) return false
    factor = 0x10000L - factor
    divisor = divisor or 0x80L
    val valueHigh = ((factor and 0xFF00L) or divisor).toInt()
    val valueLow = (factor and 0x00FFL).toInt()
    val step1 = connection.controlTransfer(
        UsbConstants.USB_DIR_OUT or UsbConstants.USB_TYPE_VENDOR,
        0x9A,
        0x1312,
        valueHigh,
        null,
        0,
        USB_TEST_COMMAND_TIMEOUT_MS
    )
    if (step1 < 0) return false
    val step2 = connection.controlTransfer(
        UsbConstants.USB_DIR_OUT or UsbConstants.USB_TYPE_VENDOR,
        0x9A,
        0x0F2C,
        valueLow,
        null,
        0,
        USB_TEST_COMMAND_TIMEOUT_MS
    )
    return step2 >= 0
}

internal fun buildMakcuV2Frame(cmd: Int, payload: ByteArray): ByteArray {
    val len = payload.size.coerceAtLeast(0)
    val frame = ByteArray(4 + len)
    frame[0] = MAKCU_V2_FRAME_HEAD.toByte()
    frame[1] = (cmd and 0xFF).toByte()
    frame[2] = (len and 0xFF).toByte()
    frame[3] = ((len shr 8) and 0xFF).toByte()
    if (len > 0) {
        System.arraycopy(payload, 0, frame, 4, len)
    }
    return frame
}

internal fun normalizeMakcuCommand(rawCommand: String): String {
    return rawCommand.trim().trimEnd(';')
}

internal fun buildMakcuCommandVariants(rawCommand: String): List<String> {
    val base = normalizeMakcuCommand(rawCommand)
    if (base.isBlank()) return emptyList()
    val variants = LinkedHashSet<String>()
    fun add(candidate: String) {
        val cmd = candidate.trim()
        if (cmd.isNotBlank()) variants += cmd
    }

    val noDot = base.removePrefix(".")
    val tail = when {
        noDot.startsWith("km.") -> noDot.removePrefix("km.")
        noDot.startsWith("kM.") -> noDot.removePrefix("kM.")
        noDot.startsWith("m.") -> noDot.removePrefix("m.")
        noDot.startsWith("M.") -> noDot.removePrefix("M.")
        else -> noDot
    }

    // Firmware parser generally expects ".<command>(...)".
    add(".$tail")
    add("km.$tail")
    add("kM.$tail")
    add("m.$tail")
    add("M.$tail")
    add(tail)

    // Keep legacy/original forms as compatibility fallbacks.
    add(base)
    if (!base.startsWith(".")) add(".$base")

    return variants.toList().take(12)
}

internal fun indexOfSubArray(source: ByteArray, target: ByteArray): Int {
    if (target.isEmpty() || source.size < target.size) return -1
    for (i in 0..source.size - target.size) {
        var matched = true
        for (j in target.indices) {
            if (source[i + j] != target[j]) {
                matched = false
                break
            }
        }
        if (matched) return i
    }
    return -1
}

internal fun parseMaskToken(rawToken: String?): Int? {
    val token = rawToken
        ?.trim()
        ?.trim(*charArrayOf(',', ';', ')', '(', '"', '\''))
        ?.lowercase(Locale.US)
        ?: return null
    if (token.isBlank()) return null
    val value = when {
        token.startsWith("0x") -> token.substring(2).toIntOrNull(16)
        token.startsWith("0b") -> token.substring(2).toIntOrNull(2)
        else -> token.toIntOrNull()
    } ?: return null
    return value and 0xFFFF
}

internal fun filterDecimalInput(input: String): String {
    val filtered = input.filter { it.isDigit() || it == '.' }
    val firstDot = filtered.indexOf('.')
    return if (firstDot >= 0) {
        val head = filtered.substring(0, firstDot + 1)
        val tail = filtered.substring(firstDot + 1).replace(".", "")
        head + tail
    } else {
        filtered
    }
}

internal fun filterIntInput(input: String): String = input.filter { it.isDigit() }

internal fun parseFloatInputValue(input: String, fallback: Float, min: Float, max: Float): Float {
    return (input.toFloatOrNull() ?: fallback).coerceIn(min, max)
}

internal fun parseIntInputValue(input: String, fallback: Int, min: Int, max: Int): Int {
    return (input.toIntOrNull() ?: fallback).coerceIn(min, max)
}

internal fun formatFloatInput(value: Float, digits: Int): String {
    return "%.${digits}f".format(Locale.US, value)
}

internal fun intentUsbDevice(intent: Intent?): UsbDevice? {
    if (intent == null) return null
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        intent.getParcelableExtra(UsbManager.EXTRA_DEVICE, UsbDevice::class.java)
    } else {
        @Suppress("DEPRECATION")
        intent.getParcelableExtra(UsbManager.EXTRA_DEVICE)
    }
}

internal fun usbConnectedName(device: UsbDevice): String {
    val product = device.productName?.trim()
    if (!product.isNullOrBlank()) return product
    if (device.vendorId == 0x1A86) return "USB Single Serial"
    return "USB Device"
}

internal fun usbListName(device: UsbDevice): String {
    if (device.vendorId == 0x1A86) return "CH340/CH341/CH9102 (USB Single Serial)"
    return usbConnectedName(device)
}

internal fun usbVidPid(device: UsbDevice): String {
    val vid = device.vendorId.toString(16).uppercase(Locale.US).padStart(4, '0')
    val pid = device.productId.toString(16).uppercase(Locale.US).padStart(4, '0')
    return "VID: $vid | PID: $pid"
}

