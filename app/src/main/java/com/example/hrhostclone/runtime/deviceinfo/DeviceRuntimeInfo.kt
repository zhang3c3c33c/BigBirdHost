package com.example.hrhostclone.runtime.deviceinfo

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

internal object DeviceRuntimeInfo {
    private val cpuInfo: Map<String, String> by lazy {
        runCatching {
            File("/proc/cpuinfo").useLines { lines ->
                lines.mapNotNull { line ->
                    val separator = line.indexOf(':')
                    if (separator <= 0) return@mapNotNull null
                    val key = line.substring(0, separator).trim()
                    val value = line.substring(separator + 1).trim()
                    if (key.isBlank() || value.isBlank()) null else key to value
                }.toMap()
            }
        }.getOrDefault(emptyMap())
    }

    private fun cpuInfoValue(vararg keys: String): String {
        for (key in keys) {
            val exact = cpuInfo[key]
            if (!exact.isNullOrBlank()) return exact
            val ignoreCase = cpuInfo.entries.firstOrNull { it.key.equals(key, ignoreCase = true) }?.value
            if (!ignoreCase.isNullOrBlank()) return ignoreCase
        }
        return ""
    }

    private fun buildSocManufacturer(): String {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Build.SOC_MANUFACTURER.orEmpty().trim()
        } else {
            ""
        }
    }

    private fun buildSocModel(): String {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Build.SOC_MODEL.orEmpty().trim()
        } else {
            ""
        }
    }

    private fun normalize(value: String): String = value.trim().ifBlank { "unknown" }

    fun isLikelyMediaTek(): Boolean {
        val candidates = listOf(
            buildSocManufacturer(),
            buildSocModel(),
            Build.HARDWARE.orEmpty(),
            Build.BOARD.orEmpty(),
            Build.DEVICE.orEmpty(),
            Build.PRODUCT.orEmpty(),
            cpuInfoValue("Hardware", "Model Name", "Processor", "vendor_id")
        )
        val haystack = candidates.joinToString(" ").lowercase(Locale.ROOT)
        return "mediatek" in haystack || "dimensity" in haystack || Regex("""\bmt\d{4,}\b""").containsMatchIn(haystack)
    }

    fun socSummary(): String {
        val manufacturer = buildSocManufacturer()
        val socModel = buildSocModel()
        val cpuHardware = cpuInfoValue("Hardware")
        val cpuModel = cpuInfoValue("Model Name", "model name", "Processor")
        val vendor = manufacturer.ifBlank {
            if (isLikelyMediaTek()) "MediaTek" else Build.MANUFACTURER.orEmpty()
        }
        val model = listOf(socModel, cpuHardware, cpuModel).firstOrNull { it.isNotBlank() }.orEmpty()
        return listOf(normalize(vendor), normalize(model)).joinToString(" | ")
    }

    fun hardwareSummary(): String {
        val segments = buildList {
            add("hw=${normalize(Build.HARDWARE.orEmpty())}")
            add("board=${normalize(Build.BOARD.orEmpty())}")
            add("device=${normalize(Build.DEVICE.orEmpty())}")
            add("abis=${Build.SUPPORTED_ABIS.joinToString("/").ifBlank { "unknown" }}")
        }
        return segments.joinToString("  ")
    }

    fun deviceSummaryForLogs(): String {
        return "manufacturer=${normalize(Build.MANUFACTURER.orEmpty())} model=${normalize(Build.MODEL.orEmpty())} android=${Build.VERSION.RELEASE}/${Build.VERSION.SDK_INT}"
    }
}

internal object MediaTekDirectSdkBridge {
    private val candidateClasses = listOf(
        "com.mediatek.neuropilot.Delegate",
        "com.mediatek.neuropilot.nnapi.NnApiDelegate",
        "com.mediatek.neuropilot.neuron.NeuronDelegate"
    )

    fun detectedClasses(): List<String> {
        return candidateClasses.filter { className ->
            runCatching { Class.forName(className) }.isSuccess
        }
    }

    fun statusSummary(): String {
        val classes = detectedClasses()
        return when {
            classes.isEmpty() -> "NeuroPilot AAR not bundled"
            DeviceRuntimeInfo.isLikelyMediaTek() -> "NeuroPilot classes detected, but vendor runtime assets are still required"
            else -> "NeuroPilot classes detected, but device is not recognized as MediaTek"
        }
    }

    fun statusSummaryZhHans(): String {
        val classes = detectedClasses()
        return when {
            classes.isEmpty() -> "未打包 NeuroPilot AAR，当前仍走 ONNX Runtime/NNAPI"
            DeviceRuntimeInfo.isLikelyMediaTek() -> "已检测到 NeuroPilot 类，但仍需要厂商运行时资产"
            else -> "已检测到 NeuroPilot 类，但当前设备不像联发科平台"
        }
    }

    fun statusSummaryZhHant(): String {
        val classes = detectedClasses()
        return when {
            classes.isEmpty() -> "未打包 NeuroPilot AAR，目前仍走 ONNX Runtime/NNAPI"
            DeviceRuntimeInfo.isLikelyMediaTek() -> "已偵測到 NeuroPilot 類別，但仍需要廠商執行期資產"
            else -> "已偵測到 NeuroPilot 類別，但目前裝置不像聯發科平台"
        }
    }

    fun debugSummary(): String {
        val classes = detectedClasses()
        return if (classes.isEmpty()) {
            "classes=none"
        } else {
            "classes=${classes.joinToString(",")}"
        }
    }
}

internal fun mediaTekSdkStatusText(language: AppLanguage): String {
    return when (language) {
        AppLanguage.English -> MediaTekDirectSdkBridge.statusSummary()
        AppLanguage.SimplifiedChinese -> MediaTekDirectSdkBridge.statusSummaryZhHans()
        AppLanguage.TraditionalChinese -> MediaTekDirectSdkBridge.statusSummaryZhHant()
    }
}

internal fun isNoModelSelected(name: String): Boolean {
    return name.isBlank() || name in setOf("未选择模型", "未選擇模型", "No model selected")
}

internal fun isFailureStatus(status: String): Boolean {
    val keywords = listOf("失败", "失敗", "异常", "異常", "failed", "exception", "error", "invalid", "denied")
    return keywords.any { status.contains(it, ignoreCase = true) }
}

