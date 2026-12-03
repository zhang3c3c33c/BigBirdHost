package com.example.hrhostclone.ui.function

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

@Composable
internal fun FunctionScreen(
    text: AppTextBundle,
    trackingEnabled: Boolean,
    confirmThreshold: Int,
    vanishThreshold: Int,
    measureNoiseR: Float,
    vanishHeightRatio: Float,
    stableBottomThreshold: Float,
    edgeMargin: Float,
    onTrackingEnabledChange: (Boolean) -> Unit,
    onConfirmThresholdChange: (Int) -> Unit,
    onVanishThresholdChange: (Int) -> Unit,
    onMeasureNoiseRChange: (Float) -> Unit,
    onVanishHeightRatioChange: (Float) -> Unit,
    onStableBottomThresholdChange: (Float) -> Unit,
    onEdgeMarginChange: (Float) -> Unit
) {
    val panelColor = Color(0xFFEFEFEF)

    Column(Modifier.fillMaxSize().padding(14.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(text.functionTitle, fontSize = 32.sp, fontWeight = FontWeight.Bold)
        Card(colors = CardDefaults.cardColors(containerColor = panelColor), shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(text.targetTrackingTitle, fontWeight = FontWeight.Bold, color = Color.Gray, fontSize = 14.sp)

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text(text.enableTrackingTitle, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color(0xFF3E3E3E))
                        Text(text.trackingSubtitle, fontSize = 12.sp, color = Color(0xFF6B6B6B))
                    }
                    InputGraySwitch(checked = trackingEnabled, onCheckedChange = onTrackingEnabledChange)
                }

                AnimatedVisibility(visible = trackingEnabled, enter = expandVertically(), exit = shrinkVertically()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        LabeledGraySlider(
                            title = text.confirmThresholdTitle,
                            valueLabel = confirmThreshold.toString(),
                            value = confirmThreshold.toFloat(),
                            onValueChange = { onConfirmThresholdChange(it.roundToInt().coerceIn(1, 120)) },
                            valueRange = 1f..120f
                        )
                        Text(text.confirmThresholdHint, color = Color(0xFF777777), fontSize = 12.sp)

                        LabeledGraySlider(
                            title = text.vanishThresholdTitle,
                            valueLabel = vanishThreshold.toString(),
                            value = vanishThreshold.toFloat(),
                            onValueChange = { onVanishThresholdChange(it.roundToInt().coerceIn(1, 240)) },
                            valueRange = 1f..240f
                        )
                        Text(text.vanishThresholdHint, color = Color(0xFF777777), fontSize = 12.sp)

                        LabeledGraySlider(
                            title = text.measureNoiseTitle,
                            valueLabel = measureNoiseR.roundToInt().toString(),
                            value = measureNoiseR,
                            onValueChange = { onMeasureNoiseRChange(it.coerceIn(0f, 100f)) },
                            valueRange = 0f..100f
                        )
                        Text(text.measureNoiseHint, color = Color(0xFF777777), fontSize = 12.sp)

                        LabeledGraySlider(
                            title = text.vanishHeightRatioTitle,
                            valueLabel = "%.2f".format(vanishHeightRatio),
                            value = vanishHeightRatio,
                            onValueChange = { onVanishHeightRatioChange(it.coerceIn(0f, 1f)) },
                            valueRange = 0f..1f
                        )
                        Text(text.vanishHeightRatioHint, color = Color(0xFF777777), fontSize = 12.sp)

                        LabeledGraySlider(
                            title = text.stableBottomThresholdTitle,
                            valueLabel = stableBottomThreshold.roundToInt().toString(),
                            value = stableBottomThreshold,
                            onValueChange = { onStableBottomThresholdChange(it.coerceIn(0f, 100f)) },
                            valueRange = 0f..100f
                        )
                        Text(text.stableBottomThresholdHint, color = Color(0xFF777777), fontSize = 12.sp)

                        LabeledGraySlider(
                            title = text.edgeMarginTitle,
                            valueLabel = edgeMargin.roundToInt().toString(),
                            value = edgeMargin,
                            onValueChange = { onEdgeMarginChange(it.coerceIn(0f, 200f)) },
                            valueRange = 0f..200f
                        )
                        Text(text.edgeMarginHint, color = Color(0xFF777777), fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

