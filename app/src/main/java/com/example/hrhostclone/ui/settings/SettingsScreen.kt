package com.example.hrhostclone.ui.settings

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
internal fun SettingsScreen(
    text: AppTextBundle,
    selectedLanguage: AppLanguage,
    udpPort: String,
    tcpPort: String,
    inferenceThreads: Int,
    receiveFps: Int,
    dynamicColor: Boolean,
    onLanguageChange: (AppLanguage) -> Unit,
    onUdpPort: (String) -> Unit,
    onTcpPort: (String) -> Unit,
    onInferenceThreadsChange: (Int) -> Unit,
    onReceiveFpsChange: (Int) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit
) {
    val coreCount = remember { Runtime.getRuntime().availableProcessors().coerceAtLeast(1) }
    val threadValue = inferenceThreads.coerceIn(1, coreCount)
    val deviceSocSummary = remember { DeviceRuntimeInfo.socSummary() }
    val deviceHardwareSummary = remember { DeviceRuntimeInfo.hardwareSummary() }
    val mediaTekSdkStatus = remember(text.language) { mediaTekSdkStatusText(text.language) }

    Column(Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(text.settingsTitle, fontSize = 32.sp, fontWeight = FontWeight.Bold)
        Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text.languageTitle, fontWeight = FontWeight.Bold)
                Text(text.languageSubtitle, color = Color.Gray, fontSize = 12.sp)
                AppLanguage.entries.forEach { language ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onLanguageChange(language) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = language == selectedLanguage,
                            onClick = { onLanguageChange(language) }
                        )
                        Text(language.displayName, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text.networkTitle, fontWeight = FontWeight.Bold)
                Text(text.networkSubtitle, color = Color.Gray, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = udpPort, onValueChange = { onUdpPort(it.filter(Char::isDigit)) }, label = { Text(text.udpPortLabel) }, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                    OutlinedTextField(value = tcpPort, onValueChange = { onTcpPort(it.filter(Char::isDigit)) }, label = { Text(text.tcpPortLabel) }, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(text.performanceTitle, fontWeight = FontWeight.Bold)
                    Text("$coreCount ${text.coreCountSuffix}", color = Color.Gray, fontSize = 12.sp)
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(text.inferenceThreadsLabel, fontWeight = FontWeight.SemiBold)
                    Text(threadValue.toString(), fontWeight = FontWeight.Bold, color = Color.Gray)
                }
                Slider(
                    value = threadValue.toFloat(),
                    onValueChange = { onInferenceThreadsChange(it.roundToInt().coerceIn(1, coreCount)) },
                    valueRange = 1f..coreCount.toFloat(),
                    steps = (coreCount - 2).coerceAtLeast(0)
                )
                Text(text.threadHint, color = Color.Gray, fontSize = 12.sp)

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(text.receiveFpsLabel, fontWeight = FontWeight.SemiBold)
                    Text("${receiveFps.coerceIn(30, 240)} Hz", fontWeight = FontWeight.Bold, color = Color.Gray)
                }
                Slider(
                    value = receiveFps.coerceIn(30, 240).toFloat(),
                    onValueChange = {
                        val snapped = ((it.roundToInt() + 5) / 10) * 10
                        onReceiveFpsChange(snapped.coerceIn(30, 240))
                    },
                    valueRange = 30f..240f,
                    steps = 20
                )
                Text(text.receiveFpsHint, color = Color.Gray, fontSize = 12.sp)
                Text("${text.deviceSocLabel}: $deviceSocSummary", color = Color.Gray, fontSize = 12.sp)
                Text("${text.deviceHardwareLabel}: $deviceHardwareSummary", color = Color.Gray, fontSize = 12.sp)
                Text("${text.mediatekDirectSdkLabel}: $mediaTekSdkStatus", color = Color.Gray, fontSize = 12.sp)

                Spacer(Modifier.height(4.dp))
                Text(text.appearanceTitle, fontWeight = FontWeight.Bold, color = Color.Gray)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text(text.dynamicColorTitle, fontWeight = FontWeight.SemiBold)
                        Text(text.dynamicColorSubtitle, fontSize = 12.sp, color = Color.Gray)
                    }
                    Switch(checked = dynamicColor, onCheckedChange = onDynamicColorChange)
                }
            }
        }
    }
}

