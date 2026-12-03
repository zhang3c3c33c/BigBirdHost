package com.example.hrhostclone.runtime.stream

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

object ReceiverEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var receiverJob: Job? = null

    @Volatile private var useUdp = true
    @Volatile private var running = false
    @Volatile private var listenPort = 7878
    @Volatile private var connected = false
    @Volatile private var receiveFpsLimit = 240
    @Volatile private var inferenceThreads = 4
    @Volatile private var limitWindowStartMs = System.currentTimeMillis()
    @Volatile private var limitWindowCount = 0

    private val latestFrame = AtomicReference<ByteArray?>(null)
    private val packetCounter = AtomicLong(0)
    private val byteCounter = AtomicLong(0)
    private val pps = AtomicLong(0)
    private val bps = AtomicLong(0)
    @Volatile private var lastAcceptedFrameMs = 0L
    @Volatile private var avgFrameIntervalMs = 0f
    @Volatile private var lastTickMs = System.currentTimeMillis()

    private var udpSocket: DatagramSocket? = null
    private var tcpServerSocket: ServerSocket? = null
    private var tcpClientSocket: Socket? = null

    fun start(port: Int, isUdp: Boolean) {
        val normalized = port.coerceIn(1, 65535)
        val needRestart = !running || normalized != listenPort || isUdp != useUdp
        listenPort = normalized
        useUdp = isUdp
        running = true
        if (needRestart) restart()
    }

    fun stop() {
        running = false
        connected = false
        receiverJob?.cancel()
        receiverJob = null
        closeSockets()
        latestFrame.set(null)
        packetCounter.set(0)
        byteCounter.set(0)
        pps.set(0)
        bps.set(0)
        resetLimitWindow()
        resetLatencyStats()
        InferenceRuntimeStats.reset()
    }

    fun setPerformance(threadCount: Int, maxReceiveFps: Int) {
        val cores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
        inferenceThreads = threadCount.coerceIn(1, cores)
        receiveFpsLimit = maxReceiveFps.coerceIn(30, 240)
        resetLimitWindow()
    }

    fun snapshot(): StreamStats {
        tickStats()
        val now = System.currentTimeMillis()
        return StreamStats(
            connected = connected,
            protocol = if (useUdp) "UDP" else "TCP",
            receiveFps = pps.get().toInt(),
            inferenceFps = InferenceRuntimeStats.snapshotFps(now),
            bytesPerSec = bps.get(),
            targetCount = TrackingRuntimeStats.targetCount,
            latencyMs = estimateLatencyMs(now)
        )
    }

    fun peekFrame(): ByteArray? = latestFrame.get()

    private fun restart() {
        receiverJob?.cancel()
        closeSockets()
        resetLatencyStats()
        InferenceRuntimeStats.reset()
        receiverJob = scope.launch {
            if (useUdp) receiveUdpLoop() else receiveTcpLoop()
        }
    }

    private fun receiveUdpLoop() {
        try {
            val socket = DatagramSocket(null).apply {
                reuseAddress = true
                soTimeout = 500
                bind(InetSocketAddress(listenPort))
            }
            udpSocket = socket
            connected = true
            val buf = ByteArray(65535)

            while (running && useUdp) {
                try {
                    val packet = DatagramPacket(buf, buf.size)
                    socket.receive(packet)
                    if (packet.length > 0) {
                        if (shouldAcceptFrame()) {
                            val now = System.currentTimeMillis()
                            latestFrame.set(packet.data.copyOf(packet.length))
                            packetCounter.incrementAndGet()
                            byteCounter.addAndGet(packet.length.toLong())
                            noteFrameAccepted(now)
                        }
                    }
                    tickStats()
                } catch (_: SocketTimeoutException) {
                    tickStats()
                } catch (_: Exception) {
                }
            }
        } catch (_: Exception) {
        } finally {
            connected = false
            closeSockets()
        }
    }

    private fun receiveTcpLoop() {
        try {
            val server = ServerSocket().apply {
                reuseAddress = true
                soTimeout = 500
                bind(InetSocketAddress(listenPort))
            }
            tcpServerSocket = server

            while (running && !useUdp) {
                try {
                    connected = false
                    val client = server.accept().apply { soTimeout = 500 }
                    tcpClientSocket = client
                    connected = true
                    readMjpegFrames(client)
                } catch (_: SocketTimeoutException) {
                    tickStats()
                } catch (_: Exception) {
                } finally {
                    connected = false
                    runCatching { tcpClientSocket?.close() }
                    tcpClientSocket = null
                }
            }
        } catch (_: Exception) {
        } finally {
            connected = false
            closeSockets()
        }
    }

    private fun readMjpegFrames(client: Socket) {
        val input = client.getInputStream()
        val readBuf = ByteArray(16 * 1024)
        val cache = ByteArrayOutputStream(128 * 1024)

        while (running && !useUdp) {
            val n = try {
                input.read(readBuf)
            } catch (_: SocketTimeoutException) {
                tickStats(); continue
            } catch (_: Exception) {
                break
            }
            if (n <= 0) break

            cache.write(readBuf, 0, n)
            var bytes = cache.toByteArray()
            var start = indexOf(bytes, SOI, 0)
            if (start < 0) {
                if (bytes.size > MAX_TCP_CACHE) cache.reset()
                continue
            }

            while (start >= 0) {
                val end = indexOf(bytes, EOI, start + 2)
                if (end < 0) {
                    val remain = bytes.copyOfRange(start, bytes.size)
                    cache.reset()
                    cache.write(remain)
                    break
                }

                val frame = bytes.copyOfRange(start, end + 2)
                if (shouldAcceptFrame()) {
                    val now = System.currentTimeMillis()
                    latestFrame.set(frame)
                    packetCounter.incrementAndGet()
                    byteCounter.addAndGet(frame.size.toLong())
                    noteFrameAccepted(now)
                }
                tickStats()

                val nextStart = indexOf(bytes, SOI, end + 2)
                if (nextStart < 0) {
                    cache.reset()
                    break
                }
                start = nextStart
                bytes = bytes.copyOfRange(start, bytes.size)
                start = 0
            }
        }
    }

    private fun tickStats() {
        val now = System.currentTimeMillis()
        if (now - lastTickMs >= 1000L) {
            pps.set(packetCounter.getAndSet(0))
            bps.set(byteCounter.getAndSet(0))
            lastTickMs = now
        }
    }

    private fun shouldAcceptFrame(): Boolean {
        val now = System.currentTimeMillis()
        if (now - limitWindowStartMs >= 1000L) {
            limitWindowStartMs = now
            limitWindowCount = 0
        }
        if (limitWindowCount >= receiveFpsLimit) return false
        limitWindowCount++
        return true
    }

    private fun resetLimitWindow() {
        limitWindowStartMs = System.currentTimeMillis()
        limitWindowCount = 0
    }

    private fun noteFrameAccepted(nowMs: Long) {
        val prev = lastAcceptedFrameMs
        if (prev > 0L) {
            val interval = (nowMs - prev).coerceAtLeast(1L).toFloat()
            avgFrameIntervalMs = if (avgFrameIntervalMs <= 0f) {
                interval
            } else {
                avgFrameIntervalMs * 0.82f + interval * 0.18f
            }
        }
        lastAcceptedFrameMs = nowMs
    }

    private fun estimateLatencyMs(nowMs: Long): Int {
        if (!connected) return 0
        val last = lastAcceptedFrameMs
        if (last <= 0L) return 0
        val frameAge = (nowMs - last).coerceAtLeast(0L).coerceAtMost(2_000L).toInt()
        val interval = avgFrameIntervalMs.roundToInt().coerceAtLeast(0)
        return maxOf(frameAge, interval).coerceAtLeast(1)
    }

    private fun resetLatencyStats() {
        lastAcceptedFrameMs = 0L
        avgFrameIntervalMs = 0f
    }

    private fun closeSockets() {
        runCatching { udpSocket?.close() }
        runCatching { tcpClientSocket?.close() }
        runCatching { tcpServerSocket?.close() }
        udpSocket = null
        tcpClientSocket = null
        tcpServerSocket = null
    }

    private fun indexOf(data: ByteArray, pattern: ByteArray, from: Int): Int {
        if (pattern.isEmpty() || data.size < pattern.size) return -1
        var i = from.coerceAtLeast(0)
        val last = data.size - pattern.size
        while (i <= last) {
            var ok = true
            for (j in pattern.indices) {
                if (data[i + j] != pattern[j]) {
                    ok = false
                    break
                }
            }
            if (ok) return i
            i++
        }
        return -1
    }

    private val SOI = byteArrayOf(0xFF.toByte(), 0xD8.toByte())
    private val EOI = byteArrayOf(0xFF.toByte(), 0xD9.toByte())
    private const val MAX_TCP_CACHE = 2 * 1024 * 1024
}

object NetworkUtils {
    fun getLocalIpAddress(): String {
        return try {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            while (interfaces.hasMoreElements()) {
                val nif = interfaces.nextElement()
                if (!nif.isUp || nif.isLoopback) continue
                val addrs = nif.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (!addr.isLoopbackAddress && addr is Inet4Address) {
                        return addr.hostAddress ?: ""
                    }
                }
            }
            "No IP"
        } catch (_: Exception) {
            "No IP"
        }
    }
}
