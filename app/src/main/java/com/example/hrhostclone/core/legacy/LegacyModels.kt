package com.example.hrhostclone.core.legacy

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

internal const val APP_NAME = "HX HOST"
internal const val APP_VERSION = "1.0.0"
internal const val MODEL_DIR = "models"
internal const val USB_PERMISSION_ACTION = "com.example.hrhostclone.USB_PERMISSION"
internal const val USB_TEST_COMMAND_TIMEOUT_MS = 2000
internal const val MAKCU_VENDOR_ID = 0x1A86
internal const val MAKCU_PID_CH343 = 0x55D3
internal const val MAKCU_SERIAL_BAUD = 4_000_000
internal const val MAKCU_FALLBACK_BAUD = 115_200
internal const val MAKCU_PROBE_TIMEOUT_MS = 280
internal const val MAKCU_BUTTON_STREAM_PERIOD_MS = 4
internal const val MAKCU_USB_READ_TIMEOUT_MS = 24
internal const val MAKCU_HOLD_POLL_INTERVAL = 3
internal const val MAKCU_V2_FRAME_HEAD = 0x50
internal const val MAKCU_V2_CMD_BUTTONS = 0x02
internal const val MAKCU_V2_CMD_MOVE = 0x0D
internal const val MAKCU_V2_CMD_BAUD = 0xB1
internal const val MAKCU_V2_CMD_BYPASS = 0xB2
internal const val MAKCU_V2_CMD_ECHO = 0xB4
internal const val MAKCU_V2_CMD_VERSION = 0xBF
internal val MAKCU_BAUD_CANDIDATES = intArrayOf(
    MAKCU_SERIAL_BAUD,
    3_000_000,
    2_000_000,
    1_500_000,
    1_000_000,
    921_600,
    460_800,
    230_400,
    MAKCU_FALLBACK_BAUD
)
internal val MAKCU_BAUD_CANDIDATES_CH343 = intArrayOf(
    MAKCU_FALLBACK_BAUD,
    230_400,
    460_800,
    921_600,
    1_000_000,
    1_500_000,
    2_000_000,
    3_000_000,
    MAKCU_SERIAL_BAUD
)
internal const val AUTO_CONFIG_PREFS = "hx_host_prefs"
internal const val AUTO_CONFIG_KEY = "app_auto_config_json"
internal const val BILIBILI_GUIDE_DISMISSED_KEY = "bilibili_guide_dismissed"
internal const val BILIBILI_SPACE_URL = "https://space.bilibili.com/323658012"
internal const val ONNX_LOG_TAG = "HXHostOnnx"
internal const val ONNX_RUNTIME_LOG_LIMIT = 48
internal const val ONNX_INFERENCE_LOG_INTERVAL_MS = 3000L
internal const val KMBOX_NET_DEFAULT_PORT = 6234
internal const val KMBOX_NET_DEFAULT_MONITOR_PORT = 6235
internal const val KMBOX_NET_CONNECT_TIMEOUT_MS = 700
internal const val KMBOX_NET_MONITOR_TIMEOUT_MS = 300
internal const val KMBOX_NET_CMD_CONNECT = 0xAF3C2828.toInt()
internal const val KMBOX_NET_CMD_MOUSE_MOVE = 0xAEDE7345.toInt()
internal const val KMBOX_NET_CMD_MOUSE_LEFT = 0x9823AE8D.toInt()
internal const val KMBOX_NET_CMD_MOUSE_RIGHT = 0x238D8212
internal const val KMBOX_NET_CMD_MOUSE_MIDDLE = 0x97A3AE8D.toInt()
internal const val KMBOX_NET_CMD_MONITOR = 0x27388020
internal const val KMBOX_NET_MONITOR_MAGIC = 0xAA550000.toInt()

enum class InputBackend(val label: String) {
    MakcuUsb("MAKCU USB"),
    KmboxNet("KMBOX NET")
}

enum class AppLanguage(val code: String, val displayName: String) {
    English("en", "English"),
    SimplifiedChinese("zh-Hans", "简体中文"),
    TraditionalChinese("zh-Hant", "繁體中文");

    companion object {
        fun fromCode(code: String?): AppLanguage {
            return entries.firstOrNull { it.code == code } ?: detectSystemLanguage()
        }
    }
}

enum class ModelKind { NCNN, ONNX, FILE }

data class ModelEntry(
    val name: String,
    val kind: ModelKind,
    val paramPath: String? = null,
    val binPath: String? = null,
    val filePath: String? = null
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
    val sensitivity: Float = 0.5f
)

enum class AppTab(val icon: ImageVector) {
    Monitor(Icons.Outlined.Visibility),
    Input(Icons.Outlined.Gamepad),
    Function(Icons.Outlined.Extension),
    About(Icons.Outlined.Info),
    Settings(Icons.Outlined.Settings)
}

data class StreamStats(
    val connected: Boolean = false,
    val protocol: String = "UDP",
    val receiveFps: Int = 0,
    val inferenceFps: Int = 0,
    val bytesPerSec: Long = 0,
    val targetCount: Int = 0,
    val latencyMs: Int = 0
)

data class KmboxNetConfig(
    val ip: String = "",
    val port: Int = KMBOX_NET_DEFAULT_PORT,
    val uuid: String = "",
    val monitorPort: Int = KMBOX_NET_DEFAULT_MONITOR_PORT
)

data class NcnnObject(val x: Float, val y: Float, val w: Float, val h: Float, val label: Int, val prob: Float)

data class RuntimeAimbotConfig(
    val enabled: Boolean,
    val autoAimEnabled: Boolean,
    val autoFireEnabled: Boolean,
    val sensitivity: Float,
    val yOffsetPercents: List<Int>,
    val aimMode: String,
    val aimByCategory: Boolean,
    val enabledCategories: List<Boolean>,
    val categoryPriorityEnabled: Boolean,
    val categoryOrder: List<Int>,
    val triggerMask: Int,
    val fireRangePx: Float,
    val initialDelayMs: Int,
    val minClick: Int,
    val maxClick: Int,
    val minIntervalMs: Int,
    val maxIntervalMs: Int,
    val burstIntervalMs: Int
) {
    fun yOffsetFor(label: Int): Int {
        val fallback = yOffsetPercents.firstOrNull() ?: 50
        if (label < 0) return fallback
        return yOffsetPercents.getOrElse(label) { fallback }
    }

    fun isCategoryEnabled(label: Int): Boolean {
        if (!aimByCategory) return true
        if (label < 0) return true
        val categories = if (enabledCategories.size == 4) enabledCategories else listOf(true, true, true, true)
        return categories.getOrElse(label) { true }
    }

    fun priorityRank(label: Int): Int {
        if (label < 0) return Int.MAX_VALUE
        if (!categoryPriorityEnabled) return label
        val order = normalizeCategoryOrder(categoryOrder)
        val idx = order.indexOf(label)
        return if (idx >= 0) idx else Int.MAX_VALUE
    }
}

internal data class PdRuntimeSnapshot(
    val active: Boolean = false,
    val targetId: Int = -1,
    val errX: Float = 0f,
    val errY: Float = 0f,
    val pdOutX: Float = 0f,
    val pdOutY: Float = 0f,
    val smoothOutX: Float = 0f,
    val smoothOutY: Float = 0f,
    val moveX: Int = 0,
    val moveY: Int = 0,
    val clampX: Boolean = false,
    val clampY: Boolean = false,
    val inFireRange: Boolean = false,
    val autoFireState: String = "idle"
)

