package com.example.hrhostclone.device.kmbox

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

internal data class KmboxMonitorEvent(
    val rawButtons: Int,
    val dx: Int,
    val dy: Int,
    val wheel: Int
)

internal class KmboxNetSession private constructor(
    private val commandSocket: DatagramSocket,
    private val monitorSocket: DatagramSocket,
    private val targetAddress: InetSocketAddress,
    private val mac: Int,
    private val rand: Int,
    private val monitorPort: Int,
    val ip: String,
    val port: Int,
    val uuid: String
) {
    private val sendLock = Any()
    private var indexpts: Int = 0
    @Volatile private var lastCommandLabel: String = "connect"
    @Volatile private var lastMonitorPreview: String = ""
    @Volatile private var lastMonitorAtMs: Long = System.currentTimeMillis()

    companion object {
        fun connect(config: KmboxNetConfig): KmboxNetSession {
            val normalizedIp = config.ip.trim()
            require(normalizedIp.isNotBlank()) { "IP 不能为空" }
            val normalizedUuid = normalizeKmboxUuid(config.uuid)
            val mac = normalizedUuid.toLong(16).toInt()

            val commandSocket = DatagramSocket(null).apply {
                soTimeout = KMBOX_NET_CONNECT_TIMEOUT_MS
                connect(InetSocketAddress(normalizedIp, config.port.coerceIn(1, 65535)))
            }
            val monitorSocket = DatagramSocket(null).apply {
                soTimeout = KMBOX_NET_MONITOR_TIMEOUT_MS
                reuseAddress = true
                bind(InetSocketAddress(config.monitorPort.coerceIn(1, 65535)))
            }

            try {
                val target = InetSocketAddress(normalizedIp, config.port.coerceIn(1, 65535))
                val connectPacket = KmboxProtocol.buildHeader(
                    mac = mac,
                    rand = 0,
                    indexpts = 0,
                    cmd = KMBOX_NET_CMD_CONNECT
                )
                commandSocket.send(DatagramPacket(connectPacket, connectPacket.size, target))
                val response = ByteArray(64)
                val reply = DatagramPacket(response, response.size)
                commandSocket.receive(reply)
                val rand = KmboxProtocol.parseConnectReply(response, reply.length)
                    ?: error("握手失败：未收到随机值")

                val session = KmboxNetSession(
                    commandSocket = commandSocket,
                    monitorSocket = monitorSocket,
                    targetAddress = target,
                    mac = mac,
                    rand = rand,
                    monitorPort = config.monitorPort.coerceIn(1, 65535),
                    ip = normalizedIp,
                    port = config.port.coerceIn(1, 65535),
                    uuid = normalizedUuid
                )
                val monitorResult = session.startMonitor()
                if (!monitorResult.success) {
                    error("启动监控失败: ${monitorResult.message}")
                }
                return session
            } catch (t: Throwable) {
                runCatching { commandSocket.close() }
                runCatching { monitorSocket.close() }
                throw t
            }
        }
    }

    fun sendMove(dx: Int, dy: Int): UsbSendResult {
        val payload = ByteBuffer.allocate(16)
            .order(ByteOrder.LITTLE_ENDIAN)
            .putInt(0)
            .putInt(dx)
            .putInt(dy)
            .putInt(0)
            .array()
        return sendPacket(KMBOX_NET_CMD_MOUSE_MOVE, payload, "move($dx,$dy)")
    }

    fun sendMouseButton(buttonMask: Int, pressed: Boolean): UsbSendResult {
        val cmd = when (buttonMask and 0x1F) {
            0x01 -> KMBOX_NET_CMD_MOUSE_LEFT
            0x02 -> KMBOX_NET_CMD_MOUSE_RIGHT
            0x04 -> KMBOX_NET_CMD_MOUSE_MIDDLE
            else -> return UsbSendResult(success = false, message = "KMBOX NET 暂不支持该按键: 0x${(buttonMask and 0x1F).toString(16).uppercase(Locale.US)}")
        }
        val payload = ByteBuffer.allocate(4)
            .order(ByteOrder.LITTLE_ENDIAN)
            .putInt(if (pressed) 1 else 0)
            .array()
        return sendPacket(cmd, payload, "button(${buttonMask and 0x1F},${if (pressed) 1 else 0})")
    }

    fun startMonitor(): UsbSendResult {
        val monitorRand = KMBOX_NET_MONITOR_MAGIC or (monitorPort and 0xFFFF)
        return sendPacket(KMBOX_NET_CMD_MONITOR, payload = byteArrayOf(), label = "monitor($monitorPort)", customRand = monitorRand)
    }

    fun readMonitorEvent(timeoutMs: Int = KMBOX_NET_MONITOR_TIMEOUT_MS): KmboxMonitorEvent? {
        monitorSocket.soTimeout = timeoutMs.coerceAtLeast(1)
        val buffer = ByteArray(32)
        val packet = DatagramPacket(buffer, buffer.size)
        return try {
            monitorSocket.receive(packet)
            val data = packet.data.copyOf(packet.length)
            if (data.size < 6) return null
            val buttons = (((data[1].toInt() and 0xFF) shl 8) or (data[0].toInt() and 0xFF))
            val dx = (((data[3].toInt() and 0xFF) shl 8) or (data[2].toInt() and 0xFF)).toShort().toInt()
            val dy = (((data[5].toInt() and 0xFF) shl 8) or (data[4].toInt() and 0xFF)).toShort().toInt()
            val wheel = if (data.size >= 8) {
                (((data[7].toInt() and 0xFF) shl 8) or (data[6].toInt() and 0xFF)).toShort().toInt()
            } else {
                0
            }
            lastMonitorAtMs = System.currentTimeMillis()
            lastMonitorPreview = "btn=0x${((buttons ushr 8) and 0x1F).toString(16).uppercase(Locale.US)} dx=$dx dy=$dy wh=$wheel"
            KmboxMonitorEvent(
                rawButtons = (buttons ushr 8) and 0x1F,
                dx = dx,
                dy = dy,
                wheel = wheel
            )
        } catch (_: SocketTimeoutException) {
            null
        }
    }

    fun debugSummary(): String {
        val ageMs = (System.currentTimeMillis() - lastMonitorAtMs).coerceAtLeast(0L)
        return "KMBOX $ip:$port uuid=$uuid mon=$monitorPort idx=$indexpts cmd=$lastCommandLabel rx=${ageMs}ms ${lastMonitorPreview.ifBlank { "waiting" }}"
    }

    fun close() {
        runCatching { commandSocket.close() }
        runCatching { monitorSocket.close() }
    }

    private fun sendPacket(cmd: Int, payload: ByteArray, label: String, customRand: Int? = null): UsbSendResult {
        return synchronized(sendLock) {
            runCatching {
                val packet = KmboxProtocol.buildPacket(
                    mac = mac,
                    rand = customRand ?: rand,
                    indexpts = indexpts,
                    cmd = cmd,
                    payload = payload
                )
                commandSocket.send(DatagramPacket(packet, packet.size, targetAddress))
                lastCommandLabel = label
                indexpts = indexpts.inc()
                UsbSendResult(success = true, message = label)
            }.getOrElse { t ->
                val detail = t.message?.take(80)?.ifBlank { null } ?: t.javaClass.simpleName
                UsbSendResult(success = false, message = detail)
            }
        }
    }
}

internal object KmboxNetRuntime {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val sessionRef = AtomicReference<KmboxNetSession?>(null)
    private var sessionJob: Job? = null
    private val _state = MutableStateFlow(MakcuLinkState(status = "未连接"))
    val state: StateFlow<MakcuLinkState> = _state.asStateFlow()

    fun session(): KmboxNetSession? = sessionRef.get()

    fun updateStatus(status: String) {
        _state.value = _state.value.copy(status = status)
    }

    fun connect(config: KmboxNetConfig) {
        disconnect(reason = "正在切换通道...")
        _state.value = MakcuLinkState(
            connected = false,
            rawButtonMask = 0,
            buttonMask = 0,
            debugInfo = "",
            status = "正在连接 KMBOX NET..."
        )
        sessionJob = scope.launch {
            var opened: KmboxNetSession? = null
            var lastMaskUpdateMs = System.currentTimeMillis()
            var timeoutCount = 0
            try {
                opened = KmboxNetSession.connect(config)
                sessionRef.set(opened)
                RuntimeBridge.bindKmboxSession(opened)
                _state.value = _state.value.copy(
                    connected = true,
                    status = "KMBOX NET 已连接 ${opened.ip}:${opened.port} uuid=${opened.uuid} monitor=${config.monitorPort}",
                    debugInfo = opened.debugSummary()
                )

                while (isActive) {
                    val event = opened.readMonitorEvent()
                    if (event == null) {
                        timeoutCount++
                        if (timeoutCount % 6 == 0) {
                            _state.value = _state.value.copy(debugInfo = opened.debugSummary())
                        }
                        val holding = (_state.value.buttonMask and 0x1F) != 0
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
                                status = "安全回退：KMBOX 监控超时，已清零按键状态"
                            )
                        }
                        continue
                    }
                    timeoutCount = 0
                    lastMaskUpdateMs = System.currentTimeMillis()
                    val rawMask = sanitizeRawMouseButtonMask(event.rawButtons)
                    _state.value = _state.value.copy(
                        connected = true,
                        rawButtonMask = rawMask,
                        buttonMask = normalizeMouseButtonMask(rawMask),
                        debugInfo = opened.debugSummary()
                    )
                }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (t: Throwable) {
                val detail = t.message?.take(120)?.ifBlank { null } ?: t.javaClass.simpleName
                _state.value = _state.value.copy(
                    connected = false,
                    rawButtonMask = 0,
                    buttonMask = 0,
                    debugInfo = "",
                    status = "KMBOX NET 连接失败: $detail"
                )
            } finally {
                val current = opened
                if (current != null && sessionRef.compareAndSet(current, null)) {
                    RuntimeBridge.bindKmboxSession(null)
                    current.close()
                }
                if (_state.value.connected) {
                    _state.value = _state.value.copy(connected = false, rawButtonMask = 0, buttonMask = 0, debugInfo = "")
                }
            }
        }
    }

    fun disconnect(reason: String = "已断开") {
        sessionJob?.cancel()
        sessionJob = null
        val old = sessionRef.getAndSet(null)
        RuntimeBridge.bindKmboxSession(null)
        old?.close()
        _state.value = MakcuLinkState(status = reason)
    }
}

internal fun normalizeKmboxUuid(raw: String): String {
    val cleaned = raw.trim()
        .removePrefix("0x")
        .removePrefix("0X")
        .replace(" ", "")
        .uppercase(Locale.US)
    require(cleaned.length == 8 && cleaned.all { it in '0'..'9' || it in 'A'..'F' }) { "UUID 需为 8 位十六进制" }
    return cleaned
}

