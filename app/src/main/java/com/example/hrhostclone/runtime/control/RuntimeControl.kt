package com.example.hrhostclone.runtime.control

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

internal object RuntimeBridge {
    @Volatile var confidence: Float = 0.25f
    @Volatile var nms: Float = 0.45f
    @Volatile var selectedModelKind: ModelKind = ModelKind.FILE
    @Volatile var hotkeys: List<HotkeyConfig> = emptyList()

    private val moveScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val autoFireScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val moveQueue = Channel<Pair<Int, Int>>(Channel.CONFLATED)
    private val sessionRef = AtomicReference<MakcuUsbSession?>(null)
    private val kmboxSessionRef = AtomicReference<KmboxNetSession?>(null)
    private val lastMoveErrorMs = AtomicLong(0L)
    private val lastButtonErrorMs = AtomicLong(0L)
    private val autoFireLock = Any()
    private var autoFireWanted = false
    private var autoFireConfig: RuntimeAimbotConfig? = null
    private var autoFireArmedSinceMs = 0L
    @Volatile private var autoFireStatus: String = "idle"
    @Volatile private var fireButtonPressed: Boolean = false
    private val autoFireRandom = Random(System.currentTimeMillis())

    init {
        moveScope.launch {
            while (isActive) {
                val (dx, dy) = moveQueue.receive()
                if (dx == 0 && dy == 0) continue
                runCatching {
                    val makcuSession = sessionRef.get()
                    val kmboxSession = kmboxSessionRef.get()
                    val result = when (InputBackendRuntime.selectedBackend) {
                        InputBackend.KmboxNet -> when {
                            kmboxSession != null -> kmboxSession.sendMove(dx, dy)
                            else -> UsbSendResult(success = false, message = "KMBOX NET 未连接")
                        }
                        InputBackend.MakcuUsb -> when {
                            makcuSession != null -> makcuSession.sendMoveSmart(dx, dy)
                            MakcuSerialEngine.isConnected() -> MakcuSerialEngine.sendMove(dx, dy)
                            else -> UsbSendResult(success = false, message = "MAKCU 未连接")
                        }
                    }
                    if (!result.success) {
                        val now = System.currentTimeMillis()
                        val last = lastMoveErrorMs.get()
                        if (now - last > 1200 && lastMoveErrorMs.compareAndSet(last, now)) {
                            InputBackendRuntime.updateStatus("联动写入失败: ${result.message}")
                        }
                    }
                }
            }
        }
        autoFireScope.launch {
            while (isActive) {
                val snapshot = synchronized(autoFireLock) {
                    Triple(autoFireWanted, autoFireConfig, autoFireArmedSinceMs)
                }
                val wanted = snapshot.first
                val cfg = snapshot.second
                if (!wanted || cfg == null || !cfg.autoFireEnabled) {
                    autoFireStatus = "idle"
                    synchronized(autoFireLock) {
                        autoFireArmedSinceMs = 0L
                    }
                    if (fireButtonPressed) {
                        sendFireButton(pressed = false)
                    }
                    delay(18)
                    continue
                }

                val now = System.currentTimeMillis()
                if (snapshot.third <= 0L) {
                    synchronized(autoFireLock) {
                        autoFireArmedSinceMs = now
                    }
                    autoFireStatus = "arming"
                    delay(8)
                    continue
                }

                val waitMs = cfg.initialDelayMs.toLong() - (now - snapshot.third)
                if (waitMs > 0L) {
                    autoFireStatus = "arming"
                    delay(waitMs.coerceAtMost(18L))
                    continue
                }

                autoFireStatus = "firing"
                val clickCount = autoFireRandom.nextInt(cfg.minClick, cfg.maxClick + 1)
                for (i in 0 until clickCount) {
                    val stillWanted = synchronized(autoFireLock) { autoFireWanted && autoFireConfig?.autoFireEnabled == true }
                    if (!stillWanted) break

                    val pressResult = sendFireButton(pressed = true)
                    if (pressResult.success) {
                        delay(18)
                    } else {
                        delay(30)
                    }
                    sendFireButton(pressed = false)

                    if (i < clickCount - 1) {
                        val interval = autoFireRandom.nextInt(cfg.minIntervalMs, cfg.maxIntervalMs + 1)
                        delay(interval.toLong())
                    }
                }
                autoFireStatus = "cooldown"
                delay(cfg.burstIntervalMs.toLong().coerceAtLeast(10L))
            }
        }
    }

    fun bindSession(session: MakcuUsbSession?) {
        sessionRef.set(session)
    }

    fun bindKmboxSession(session: KmboxNetSession?) {
        kmboxSessionRef.set(session)
    }

    fun sendMove(dx: Int, dy: Int) {
        if (dx == 0 && dy == 0) return
        if (!InputBackendRuntime.isConnected()) return
        moveQueue.trySend(dx to dy)
    }

    fun updateAutoFire(enabled: Boolean, cfg: RuntimeAimbotConfig?) {
        synchronized(autoFireLock) {
            val nextEnabled = enabled && cfg?.autoFireEnabled == true
            if (!nextEnabled) {
                autoFireWanted = false
                autoFireConfig = null
                autoFireArmedSinceMs = 0L
            } else {
                if (!autoFireWanted) {
                    autoFireArmedSinceMs = 0L
                }
                autoFireWanted = true
                autoFireConfig = cfg
            }
        }
        if (!enabled) autoFireStatus = "idle"
    }

    fun autoFireState(): String = autoFireStatus

    private suspend fun sendFireButton(pressed: Boolean): UsbSendResult {
        val result = when (InputBackendRuntime.selectedBackend) {
            InputBackend.KmboxNet -> {
                val session = kmboxSessionRef.get()
                if (session != null) {
                    session.sendMouseButton(0x01, pressed)
                } else {
                    UsbSendResult(success = false, message = "KMBOX NET 未连接")
                }
            }
            InputBackend.MakcuUsb -> {
                val session = sessionRef.get()
                when {
                    session != null -> session.sendMouseButton(0x01, pressed)
                    MakcuSerialEngine.isConnected() -> MakcuSerialEngine.sendMouseButton(0x01, pressed)
                    else -> UsbSendResult(success = false, message = "MAKCU 未连接")
                }
            }
        }
        if (result.success) {
            fireButtonPressed = pressed
        }
        if (!result.success && pressed) {
            val now = System.currentTimeMillis()
            val last = lastButtonErrorMs.get()
            if (now - last > 1500 && lastButtonErrorMs.compareAndSet(last, now)) {
                InputBackendRuntime.updateStatus("自动射击写入失败: ${result.message}")
            }
        }
        return result
    }

    fun pickAimbotConfig(pressedMask: Int): RuntimeAimbotConfig? {
        val activeHotkeys = hotkeys.asSequence()
            .filter { it.enabled && (it.autoAim || it.autoFire) }
            .toList()
        if (activeHotkeys.isEmpty()) return null
        val normalizedPressed = pressedMask and 0x1F
        val hotkey = activeHotkeys.firstOrNull { cfg ->
            val triggerMask = hotkeyTriggerMask(cfg.trigger).takeIf { it != 0 } ?: 0x02
            (normalizedPressed and triggerMask) != 0
        } ?: return null

        val yOffsets = hotkey.yOffset.ifEmpty { listOf(50) }.map { it.coerceIn(0, 100) }
        val categories = if (hotkey.enabledCategories.size == 4) {
            hotkey.enabledCategories
        } else {
            listOf(true, true, true, true)
        }
        return RuntimeAimbotConfig(
            enabled = true,
            autoAimEnabled = hotkey.autoAim,
            autoFireEnabled = hotkey.autoFire,
            sensitivity = hotkey.sensitivity.coerceIn(0.05f, 1.0f),
            yOffsetPercents = yOffsets,
            aimMode = if (hotkey.aimMode == "recent_crosshair") "recent_crosshair" else "class_priority",
            aimByCategory = hotkey.aimByCategory,
            enabledCategories = categories,
            categoryPriorityEnabled = hotkey.categoryPriorityEnabled,
            categoryOrder = normalizeCategoryOrder(hotkey.categoryOrder),
            triggerMask = hotkeyTriggerMask(hotkey.trigger).takeIf { it != 0 } ?: 0x02,
            fireRangePx = hotkey.fireRangePx.coerceIn(0f, 30f),
            initialDelayMs = hotkey.initialDelayMs.coerceIn(0, 500),
            minClick = hotkey.minClick.coerceIn(1, 10),
            maxClick = hotkey.maxClick.coerceIn(hotkey.minClick.coerceIn(1, 10), 10),
            minIntervalMs = hotkey.minIntervalMs.coerceIn(10, 500),
            maxIntervalMs = hotkey.maxIntervalMs.coerceIn(hotkey.minIntervalMs.coerceIn(10, 500), 500),
            burstIntervalMs = hotkey.burstIntervalMs.coerceIn(10, 1000)
        )
    }
}

internal object AimPdConfig {
    @Volatile var xKp: Float = 0.2f
    @Volatile var xKd: Float = 0.01f
    @Volatile var yKp: Float = 0.1f
    @Volatile var yKd: Float = 0.01f
    @Volatile var xSmooth: Float = 0.5f
    @Volatile var ySmooth: Float = 0.2f
    @Volatile var xDeadzone: Int = 0
    @Volatile var yDeadzone: Int = 0
    @Volatile var xMaxOut: Int = 200
    @Volatile var yMaxOut: Int = 50
}

internal object OverlayRenderConfig {
    @Volatile var showLabelTag: Boolean = true
    @Volatile var showConfidencePercent: Boolean = true
}

internal object DebugRenderConfig {
    @Volatile var showPdOverlay: Boolean = true
    @Volatile var showDeviceDebug: Boolean = false
}

internal object HoldSafetyConfig {
    @Volatile var enableStuckHoldRecovery: Boolean = false
    @Volatile var recoveryTimeoutMs: Long = 3_500L
}

internal object PdRuntimeDiagnostics {
    private val snapshotRef = AtomicReference(PdRuntimeSnapshot())

    fun update(snapshot: PdRuntimeSnapshot) {
        snapshotRef.set(snapshot)
    }

    fun clear(autoFireState: String = "idle") {
        snapshotRef.set(PdRuntimeSnapshot(autoFireState = autoFireState))
    }

    fun snapshot(): PdRuntimeSnapshot = snapshotRef.get()
}

internal class PdController(var kp: Float, var kd: Float) {
    private var lastErr: Float = 0f
    fun reset() {
        lastErr = 0f
    }
    fun next(error: Float): Float {
        val derivative = error - lastErr
        lastErr = error
        return kp * error + kd * derivative
    }
}

object AimRangeConfig {
    @Volatile var enabled: Boolean = true
    @Volatile var percent: Float = 50f
}

object TrackingConfig {
    @Volatile var enabled: Boolean = true
    @Volatile var confirmThreshold: Int = 20
    @Volatile var vanishThreshold: Int = 60
    @Volatile var measureNoiseR: Float = 25f
    @Volatile var vanishHeightRatio: Float = 0.2f
    @Volatile var stableBottomThreshold: Float = 10f
    @Volatile var edgeMargin: Float = 20f
}

object TrackingRuntimeStats {
    @Volatile var targetCount: Int = 0
}

object InferenceRuntimeStats {
    private val inferenceCounter = AtomicLong(0)
    private val inferenceFps = AtomicLong(0)
    @Volatile private var lastTickMs = System.currentTimeMillis()

    fun markInferenceComplete() {
        inferenceCounter.incrementAndGet()
    }

    fun snapshotFps(nowMs: Long = System.currentTimeMillis()): Int {
        tick(nowMs)
        return inferenceFps.get().toInt()
    }

    fun reset() {
        inferenceCounter.set(0)
        inferenceFps.set(0)
        lastTickMs = System.currentTimeMillis()
    }

    private fun tick(nowMs: Long) {
        if (nowMs - lastTickMs >= 1000L) {
            inferenceFps.set(inferenceCounter.getAndSet(0))
            lastTickMs = nowMs
        }
    }
}

