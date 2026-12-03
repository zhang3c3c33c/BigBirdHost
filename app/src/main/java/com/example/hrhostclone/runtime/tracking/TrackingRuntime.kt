package com.example.hrhostclone.runtime.tracking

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

data class DetectionBox(
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float,
    val label: Int,
    val score: Float,
    val trackId: Int = -1
)

internal data class TrackState(
    val id: Int,
    var x: Float,
    var y: Float,
    var w: Float,
    var h: Float,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var hits: Int = 1,
    var missed: Int = 0,
    var confirmed: Boolean = false,
    var label: Int = 0,
    var score: Float = 0f,
    var maxHeight: Float = h,
    var lastBottom: Float = y + h * 0.5f
)

internal object TargetTracker {
    private val tracks = mutableListOf<TrackState>()
    private var nextTrackId = 1

    fun reset() {
        tracks.clear()
        nextTrackId = 1
        TrackingRuntimeStats.targetCount = 0
    }

    fun update(detections: List<DetectionBox>, frameW: Float, frameH: Float): List<DetectionBox> {
        if (!TrackingConfig.enabled) {
            reset()
            TrackingRuntimeStats.targetCount = detections.size
            return detections
        }

        val edgeMargin = TrackingConfig.edgeMargin.coerceIn(0f, minOf(frameW, frameH) * 0.45f)
        val unmatchedDet = detections.indices.toMutableSet()
        val gain = (1f / (1f + TrackingConfig.measureNoiseR.coerceIn(0f, 100f) / 12f)).coerceIn(0.05f, 0.85f)
        val vanishRatio = TrackingConfig.vanishHeightRatio.coerceIn(0f, 1f)
        val stableBottom = TrackingConfig.stableBottomThreshold.coerceAtLeast(0f)

        tracks.forEach { track ->
            var bestIndex = -1
            var bestDist = Float.MAX_VALUE
            unmatchedDet.forEach { detIndex ->
                val det = detections[detIndex]
                val dx = (det.x + det.w * 0.5f) - (track.x + track.w * 0.5f)
                val dy = (det.y + det.h * 0.5f) - (track.y + track.h * 0.5f)
                val dist2 = dx * dx + dy * dy
                val gate = (maxOf(track.w, track.h) * 1.8f).coerceAtLeast(36f)
                if (dist2 <= gate * gate && dist2 < bestDist) {
                    bestDist = dist2
                    bestIndex = detIndex
                }
            }

            if (bestIndex >= 0) {
                val det = detections[bestIndex]
                unmatchedDet.remove(bestIndex)

                val oldCx = track.x + track.w * 0.5f
                val oldCy = track.y + track.h * 0.5f
                val detCx = det.x + det.w * 0.5f
                val detCy = det.y + det.h * 0.5f

                val newCx = oldCx + gain * (detCx - oldCx)
                var newCy = oldCy + gain * (detCy - oldCy)
                val newW = track.w + gain * (det.w - track.w)
                val newH = track.h + gain * (det.h - track.h)

                val newBottomRaw = newCy + newH * 0.5f
                if (abs(newBottomRaw - track.lastBottom) < stableBottom) {
                    val stabilizedBottom = track.lastBottom * 0.85f + newBottomRaw * 0.15f
                    newCy += stabilizedBottom - newBottomRaw
                    track.lastBottom = stabilizedBottom
                } else {
                    track.lastBottom = newBottomRaw
                }

                val finalX = newCx - newW * 0.5f
                val finalY = newCy - newH * 0.5f

                track.vx = 0.7f * track.vx + 0.3f * (newCx - oldCx)
                track.vy = 0.7f * track.vy + 0.3f * (newCy - oldCy)
                track.x = finalX
                track.y = finalY
                track.w = newW
                track.h = newH
                track.label = det.label
                track.score = det.score
                track.maxHeight = maxOf(track.maxHeight, newH)
                track.hits++
                track.missed = 0
                track.confirmed = track.hits >= TrackingConfig.confirmThreshold.coerceAtLeast(1)
            } else {
                track.missed++
                track.x += track.vx
                track.y += track.vy
            }
        }

        unmatchedDet.forEach { detIndex ->
            val det = detections[detIndex]
            val centerX = det.x + det.w * 0.5f
            val centerY = det.y + det.h * 0.5f
            val nearEdge = centerX < edgeMargin || centerX > (frameW - edgeMargin) || centerY < edgeMargin || centerY > (frameH - edgeMargin)
            if (!nearEdge) {
                tracks += TrackState(
                    id = nextTrackId++,
                    x = det.x,
                    y = det.y,
                    w = det.w,
                    h = det.h,
                    label = det.label,
                    score = det.score,
                    maxHeight = det.h,
                    lastBottom = det.y + det.h * 0.5f
                )
            }
        }

        val vanishTh = TrackingConfig.vanishThreshold.coerceAtLeast(1)
        tracks.removeAll { t ->
            val centerX = t.x + t.w * 0.5f
            val centerY = t.y + t.h * 0.5f
            val nearEdge = centerX < edgeMargin || centerX > (frameW - edgeMargin) || centerY < edgeMargin || centerY > (frameH - edgeMargin)
            val tooSmall = t.maxHeight > 0f && t.h < t.maxHeight * vanishRatio
            t.missed > vanishTh || nearEdge || (tooSmall && t.confirmed)
        }

        val result = tracks.filter { it.confirmed }.map {
            DetectionBox(
                x = it.x,
                y = it.y,
                w = it.w,
                h = it.h,
                label = it.label,
                score = it.score,
                trackId = it.id
            )
        }
        TrackingRuntimeStats.targetCount = result.size
        return result
    }
}

