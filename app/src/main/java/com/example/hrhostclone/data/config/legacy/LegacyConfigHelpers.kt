package com.example.hrhostclone.data.config.legacy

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

internal fun hotkeyToJson(h: HotkeyConfig): JSONObject = JSONObject().apply {
    put("name", h.name)
    put("enabled", h.enabled)
    put("trigger", h.trigger)
    put("autoAim", h.autoAim)
    put("aimMode", h.aimMode)
    put("aimByCategory", h.aimByCategory)
    put("enabledCategories", JSONArray().apply { h.enabledCategories.forEach { put(it) } })
    put("categoryPriorityEnabled", h.categoryPriorityEnabled)
    put("categoryOrder", JSONArray().apply { h.categoryOrder.forEach { put(it) } })
    put("yOffset", JSONArray().apply { h.yOffset.forEach { put(it) } })
    put("autoFire", h.autoFire)
    put("fireRangePx", h.fireRangePx.toDouble())
    put("initialDelayMs", h.initialDelayMs)
    put("minClick", h.minClick)
    put("maxClick", h.maxClick)
    put("minIntervalMs", h.minIntervalMs)
    put("maxIntervalMs", h.maxIntervalMs)
    put("burstIntervalMs", h.burstIntervalMs)
    put("sensitivity", h.sensitivity.toDouble())
}

internal fun parseHotkeys(arr: JSONArray?): MutableList<HotkeyConfig> {
    if (arr == null) return mutableListOf(HotkeyConfig("热键1"), HotkeyConfig("热键2"), HotkeyConfig("热键3"))
    val list = mutableListOf<HotkeyConfig>()
    for (i in 0 until arr.length()) {
        val obj = arr.optJSONObject(i) ?: continue
        val enabledCategories = parseBoolArray(obj.optJSONArray("enabledCategories"), listOf(true, true, true, true))
        val categoryOrder = normalizeCategoryOrder(parseIntArray(obj.optJSONArray("categoryOrder"), listOf(0, 1, 2, 3)))
        val yOffset = parseIntArray(obj.optJSONArray("yOffset"), listOf(79, 50, 0, 0)).map { it.coerceIn(0, 100) }
        val aimMode = obj.optString("aimMode", "class_priority")
        val minClick = obj.optInt("minClick", 1).coerceIn(1, 10)
        val maxClick = obj.optInt("maxClick", minClick).coerceIn(minClick, 10)
        val minInterval = obj.optInt("minIntervalMs", 50).coerceIn(10, 500)
        val maxInterval = obj.optInt("maxIntervalMs", 100).coerceIn(minInterval, 500)
        list += HotkeyConfig(
            name = "热键${i + 1}",
            enabled = obj.optBoolean("enabled", false),
            trigger = obj.optString("trigger", "右").ifBlank { "右" },
            autoAim = obj.optBoolean("autoAim", false),
            aimMode = if (aimMode == "recent_crosshair") "recent_crosshair" else "class_priority",
            aimByCategory = obj.optBoolean("aimByCategory", false),
            enabledCategories = enabledCategories,
            categoryPriorityEnabled = obj.optBoolean("categoryPriorityEnabled", false),
            categoryOrder = categoryOrder,
            yOffset = yOffset,
            autoFire = obj.optBoolean("autoFire", false),
            fireRangePx = obj.optDouble("fireRangePx", 5.0).toFloat().coerceIn(0f, 30f),
            initialDelayMs = obj.optInt("initialDelayMs", 50).coerceIn(0, 500),
            minClick = minClick,
            maxClick = maxClick,
            minIntervalMs = minInterval,
            maxIntervalMs = maxInterval,
            burstIntervalMs = obj.optInt("burstIntervalMs", 200).coerceIn(10, 1000),
            sensitivity = obj.optDouble("sensitivity", 0.5).toFloat().coerceIn(0f, 1f)
        )
    }
    while (list.size < 3) list += HotkeyConfig("热键${list.size + 1}")
    while (list.size > 3) list.removeAt(list.lastIndex)
    return list
}

internal fun parseBoolArray(arr: JSONArray?, default: List<Boolean>): List<Boolean> {
    if (arr == null) return default
    val result = MutableList(default.size) { idx ->
        if (idx < arr.length()) arr.optBoolean(idx, default[idx]) else default[idx]
    }
    return result
}

internal fun parseIntArray(arr: JSONArray?, default: List<Int>): List<Int> {
    if (arr == null) return default
    val result = MutableList(default.size) { idx ->
        if (idx < arr.length()) arr.optInt(idx, default[idx]) else default[idx]
    }
    return result
}

internal fun normalizeCategoryOrder(raw: List<Int>): List<Int> {
    val filtered = raw.filter { it in 0..3 }.distinct().toMutableList()
    for (i in 0..3) if (!filtered.contains(i)) filtered += i
    return filtered.take(4)
}

