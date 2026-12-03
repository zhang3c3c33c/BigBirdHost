package com.example.hrhostclone.ui.monitor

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
import com.example.hrhostclone.runtime.control.VisionRuntimeEntryPoint
import com.example.hrhostclone.runtime.control.InferenceRuntimeStatus
import dagger.hilt.android.EntryPointAccessors

class GameSurfaceView(context: Context) : SurfaceView(context), SurfaceHolder.Callback {
    private val coordinator = EntryPointAccessors.fromApplication(
        context.applicationContext,
        VisionRuntimeEntryPoint::class.java,
    ).coordinator()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var job: Job? = null
    private val pidX = PdController(kp = 0.2f, kd = 0.01f)
    private val pidY = PdController(kp = 0.1f, kd = 0.01f)
    private var smoothedOutX: Float = 0f
    private var smoothedOutY: Float = 0f
    private val paint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val boxPaint = Paint().apply {
        color = android.graphics.Color.rgb(235, 70, 70)
        style = Paint.Style.STROKE
        strokeWidth = 2.4f
    }
    private val textPaint = Paint().apply {
        color = android.graphics.Color.WHITE
        textSize = 42f
        isAntiAlias = true
    }
    private val tagBgPaint = Paint().apply {
        color = android.graphics.Color.argb(230, 95, 235, 255)
        style = Paint.Style.FILL
        isAntiAlias = true
    }
    private val tagTextPaint = Paint().apply {
        color = android.graphics.Color.WHITE
        textSize = 20f
        isAntiAlias = true
    }
    private val aimRangePaint = Paint().apply {
        color = android.graphics.Color.rgb(0, 220, 70)
        style = Paint.Style.STROKE
        strokeWidth = 2.2f
        isAntiAlias = true
    }
    private val diagBgPaint = Paint().apply {
        color = android.graphics.Color.argb(185, 18, 18, 18)
        style = Paint.Style.FILL
        isAntiAlias = true
    }
    private val diagTextPaint = Paint().apply {
        color = android.graphics.Color.WHITE
        textSize = 20f
        isAntiAlias = true
    }

    init { holder.addCallback(this) }

    override fun surfaceCreated(holder: SurfaceHolder) {
        job = scope.launch {
            while (isActive) {
                val frame = coordinator.peekFrame()
                val canvas = runCatching { holder.lockCanvas() }.getOrNull()
                if (canvas != null) {
                    try {
                        canvas.drawColor(android.graphics.Color.BLACK)
                        if (frame != null) {
                            val bmp = runCatching { BitmapFactory.decodeByteArray(frame, 0, frame.size) }.getOrNull()
                            if (bmp != null) {
                                canvas.drawBitmap(bmp, null, Rect(0, 0, width, height), paint)
                                val rangeEnabled = AimRangeConfig.enabled
                                val rangePercent = AimRangeConfig.percent.coerceIn(0f, 100f)
                                val centerX = width / 2f
                                val centerY = height / 2f
                                val rangeRadius = (minOf(width, height) * 0.5f) * (rangePercent / 100f)
                                val detections = mutableListOf<DetectionBox>()
                                val rawDetections = coordinator.detect(bmp)

                                val sx = width / bmp.width.toFloat()
                                val sy = height / bmp.height.toFloat()
                                rawDetections.forEach { det ->
                                    val x = det.x * sx
                                    val y = det.y * sy
                                    val w = det.w * sx
                                    val h = det.h * sy
                                    val targetX = x + w * 0.5f
                                    val targetY = y + h * 0.5f
                                    if (rangeEnabled) {
                                        val dx = targetX - centerX
                                        val dy = targetY - centerY
                                        val inRange = dx * dx + dy * dy <= rangeRadius * rangeRadius
                                        if (!inRange) return@forEach
                                    }
                                    detections += DetectionBox(x = x, y = y, w = w, h = h, label = det.label, score = det.score)
                                }

                                val tracked = coordinator.track(detections, width.toFloat(), height.toFloat())
                                tracked.forEach { box ->
                                    canvas.drawRect(box.x, box.y, box.x + box.w, box.y + box.h, boxPaint)
                                    drawDetectionTag(canvas, box)
                                }
                                if (rangeEnabled) {
                                    canvas.drawCircle(centerX, centerY, rangeRadius, aimRangePaint)
                                }

                                val currentButtonMask = coordinator.currentButtonMask()
                                val aimCfg = coordinator.pickAimbotConfig(currentButtonMask)
                                if (aimCfg?.enabled == true && tracked.isNotEmpty()) {
                                    pidX.kp = AimPdConfig.xKp
                                    pidX.kd = AimPdConfig.xKd
                                    pidY.kp = AimPdConfig.yKp
                                    pidY.kd = AimPdConfig.yKd

                                    val candidates = tracked.filter { box -> aimCfg.isCategoryEnabled(box.label) }
                                    val best = pickAimTarget(candidates, aimCfg, centerX, centerY)
                                    if (best != null) {
                                        val targetX = best.x + best.w * 0.5f
                                        val yOffsetPercent = aimCfg.yOffsetFor(best.label)
                                        val targetY = best.y + best.h * (yOffsetPercent / 100f)
                                        val errX = targetX - centerX
                                        val errY = targetY - centerY
                                        val deadzoneX = AimPdConfig.xDeadzone.coerceAtLeast(0).toFloat()
                                        val deadzoneY = AimPdConfig.yDeadzone.coerceAtLeast(0).toFloat()
                                        val pdOutX = if (abs(errX) <= deadzoneX) 0f else pidX.next(errX) * aimCfg.sensitivity
                                        val pdOutY = if (abs(errY) <= deadzoneY) 0f else pidY.next(errY) * aimCfg.sensitivity
                                        val smoothX = AimPdConfig.xSmooth.coerceIn(0f, 0.98f)
                                        val smoothY = AimPdConfig.ySmooth.coerceIn(0f, 0.98f)
                                        smoothedOutX = if (abs(pdOutX) < 0.001f) {
                                            0f
                                        } else {
                                            smoothedOutX * smoothX + pdOutX * (1f - smoothX)
                                        }
                                        smoothedOutY = if (abs(pdOutY) < 0.001f) {
                                            0f
                                        } else {
                                            smoothedOutY * smoothY + pdOutY * (1f - smoothY)
                                        }
                                        val rawMoveX = smoothedOutX.roundToInt()
                                        val rawMoveY = smoothedOutY.roundToInt()
                                        val moveX = rawMoveX.coerceIn(-AimPdConfig.xMaxOut, AimPdConfig.xMaxOut)
                                        val moveY = rawMoveY.coerceIn(-AimPdConfig.yMaxOut, AimPdConfig.yMaxOut)
                                        if (aimCfg.autoAimEnabled && abs(moveX) + abs(moveY) > 0) {
                                            coordinator.sendMove(moveX, moveY)
                                        }
                                        val fireDx = targetX - centerX
                                        val fireDy = targetY - centerY
                                        val inFireRange = fireDx * fireDx + fireDy * fireDy <= aimCfg.fireRangePx * aimCfg.fireRangePx
                                        coordinator.updateAutoFire(
                                            enabled = aimCfg.autoFireEnabled && inFireRange,
                                            cfg = aimCfg
                                        )
                                        val snapshot = PdRuntimeSnapshot(
                                            active = true,
                                            targetId = if (best.trackId > 0) best.trackId else best.label,
                                            errX = errX,
                                            errY = errY,
                                            pdOutX = pdOutX,
                                            pdOutY = pdOutY,
                                            smoothOutX = smoothedOutX,
                                            smoothOutY = smoothedOutY,
                                            moveX = moveX,
                                            moveY = moveY,
                                            clampX = rawMoveX != moveX,
                                            clampY = rawMoveY != moveY,
                                            inFireRange = inFireRange,
                                            autoFireState = coordinator.autoFireState()
                                        )
                                        PdRuntimeDiagnostics.update(snapshot)
                                        if (DebugRenderConfig.showPdOverlay) {
                                            drawDiagnosticsOverlay(canvas, snapshot)
                                        }
                                    } else {
                                        coordinator.updateAutoFire(enabled = false, cfg = aimCfg)
                                        pidX.reset()
                                        pidY.reset()
                                        smoothedOutX = 0f
                                        smoothedOutY = 0f
                                        val snapshot = PdRuntimeSnapshot(autoFireState = coordinator.autoFireState())
                                        PdRuntimeDiagnostics.update(snapshot)
                                        if (DebugRenderConfig.showPdOverlay) {
                                            drawDiagnosticsOverlay(canvas, snapshot)
                                        }
                                    }
                                } else {
                                    coordinator.updateAutoFire(enabled = false, cfg = aimCfg)
                                    pidX.reset()
                                    pidY.reset()
                                    smoothedOutX = 0f
                                    smoothedOutY = 0f
                                    val snapshot = PdRuntimeSnapshot(autoFireState = coordinator.autoFireState())
                                    PdRuntimeDiagnostics.update(snapshot)
                                    if (DebugRenderConfig.showPdOverlay) {
                                        drawDiagnosticsOverlay(canvas, snapshot)
                                    }
                                }

                                bmp.recycle()
                            } else {
                                coordinator.updateAutoFire(enabled = false, cfg = null)
                                PdRuntimeDiagnostics.clear(coordinator.autoFireState())
                                canvas.drawText("等待画面...", 24f, 64f, textPaint)
                            }
                        } else {
                            coordinator.updateAutoFire(enabled = false, cfg = null)
                            PdRuntimeDiagnostics.clear(coordinator.autoFireState())
                            canvas.drawText("等待数据...", 24f, 64f, textPaint)
                        }
                    } finally {
                        holder.unlockCanvasAndPost(canvas)
                    }
                }
                delay(16)
            }
        }
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) = Unit

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        job?.cancel()
        job = null
        coordinator.updateAutoFire(enabled = false, cfg = null)
        pidX.reset()
        pidY.reset()
        smoothedOutX = 0f
        smoothedOutY = 0f
        PdRuntimeDiagnostics.clear(coordinator.autoFireState())
        scope.cancel()
    }

    private fun pickAimTarget(
        detections: List<DetectionBox>,
        cfg: RuntimeAimbotConfig,
        centerX: Float,
        centerY: Float
    ): DetectionBox? {
        if (detections.isEmpty()) return null
        fun distanceSq(box: DetectionBox): Float {
            val tx = box.x + box.w * 0.5f
            val ty = box.y + box.h * 0.5f
            val dx = tx - centerX
            val dy = ty - centerY
            return dx * dx + dy * dy
        }

        if (cfg.aimMode == "class_priority" && cfg.categoryPriorityEnabled) {
            val sorted = detections.sortedWith(
                compareBy<DetectionBox> { cfg.priorityRank(it.label) }
                    .thenBy { distanceSq(it) }
                    .thenByDescending { it.score }
            )
            return sorted.firstOrNull()
        }

        return detections.minByOrNull { distanceSq(it) }
    }

    private fun drawDetectionTag(canvas: android.graphics.Canvas, box: DetectionBox) {
        val showLabel = OverlayRenderConfig.showLabelTag
        val showPercent = OverlayRenderConfig.showConfidencePercent
        if (!showLabel && !showPercent) return

        val parts = mutableListOf<String>()
        if (showLabel) {
            val idValue = if (box.trackId > 0) box.trackId else box.label.coerceAtLeast(0)
            parts += "ID:$idValue"
        }
        if (showPercent) {
            val pct = (box.score.coerceIn(0f, 1f) * 100f).roundToInt().coerceIn(0, 100)
            parts += "$pct%"
        }
        if (parts.isEmpty()) return

        val text = parts.joinToString(" ")
        val textWidth = tagTextPaint.measureText(text)
        val paddingH = 9f
        val tagHeight = 24f
        val boxLeft = box.x.coerceAtLeast(0f)
        val preferredTop = box.y - tagHeight - 3f
        val tagTop = if (preferredTop >= 0f) preferredTop else (box.y + 2f)
        val tagRect = RectF(
            boxLeft,
            tagTop,
            (boxLeft + textWidth + paddingH * 2f).coerceAtMost(width.toFloat() - 2f),
            (tagTop + tagHeight).coerceAtMost(height.toFloat() - 2f)
        )
        canvas.drawRoundRect(tagRect, 5f, 5f, tagBgPaint)
        val baseline = tagRect.top + tagHeight * 0.72f
        canvas.drawText(text, tagRect.left + paddingH, baseline, tagTextPaint)
    }

    private fun drawDiagnosticsOverlay(canvas: android.graphics.Canvas, snapshot: PdRuntimeSnapshot) {
        val lines = listOf(
            "PD ${if (snapshot.active) "active" else "idle"} target=${if (snapshot.targetId >= 0) snapshot.targetId else "--"} fire=${snapshot.autoFireState}",
            "err x=${"%.1f".format(snapshot.errX)} y=${"%.1f".format(snapshot.errY)}",
            "pd  x=${"%.2f".format(snapshot.pdOutX)} y=${"%.2f".format(snapshot.pdOutY)}",
            "out x=${snapshot.moveX} y=${snapshot.moveY} clamp=${if (snapshot.clampX) "X" else "-"}${if (snapshot.clampY) "Y" else "-"} inRange=${if (snapshot.inFireRange) "yes" else "no"}"
        )
        val padding = 12f
        val lineHeight = 24f
        val textWidth = lines.maxOfOrNull { diagTextPaint.measureText(it) } ?: 0f
        val rect = RectF(
            12f,
            12f,
            12f + textWidth + padding * 2f,
            12f + padding * 2f + lineHeight * lines.size
        )
        canvas.drawRoundRect(rect, 8f, 8f, diagBgPaint)
        lines.forEachIndexed { index, line ->
            val baseline = rect.top + padding + lineHeight * (index + 0.8f)
            canvas.drawText(line, rect.left + padding, baseline, diagTextPaint)
        }
    }
}

@Composable
internal fun BilibiliGuideOverlay(
    text: AppTextBundle,
    onOpenHomepage: () -> Unit,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xB3000000))
            .zIndex(20f),
        contentAlignment = Alignment.Center
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 22.dp, vertical = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text.bilibiliGuideTitle,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF242424)
                )
                Text(
                    text.bilibiliGuideBody,
                    fontSize = 14.sp,
                    lineHeight = 21.sp,
                    color = Color(0xFF5C5C5C)
                )
                Surface(
                    color = Color(0xFFF7F7F7),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Color(0xFFE6E6E6))
                ) {
                    Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                        Text("Bilibili", fontSize = 12.sp, color = Color(0xFF8A8A8A), fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            BILIBILI_SPACE_URL,
                            fontSize = 13.sp,
                            color = Color(0xFF2F5D91)
                        )
                    }
                }
                Button(
                    onClick = onOpenHomepage,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFFB7299),
                        contentColor = Color.White
                    )
                ) {
                    Text(text.bilibiliGuideOpenButton, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Color(0xFFD0D0D0)),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = Color(0xFFF9F9F9))
                ) {
                    Text(text.bilibiliGuideDismissButton, fontSize = 15.sp, color = Color(0xFF555555))
                }
            }
        }
    }
}

@Composable
internal fun MonitorScreen(
    text: AppTextBundle,
    running: Boolean,
    stats: StreamStats,
    isUdp: Boolean,
    udpPort: String,
    tcpPort: String,
    activePort: Int,
    confidence: Float,
    nms: Float,
    showLabelTag: Boolean,
    showConfidencePercent: Boolean,
    selectedModel: String,
    onnxNnapiEnabled: Boolean,
    onnxRuntimeLogs: List<String>,
    modelNames: List<String>,
    onToggleRun: (Boolean) -> Unit,
    onProtocolChange: (Boolean) -> Unit,
    onConfidenceChange: (Float) -> Unit,
    onNmsChange: (Float) -> Unit,
    onShowLabelTagChange: (Boolean) -> Unit,
    onShowConfidencePercentChange: (Boolean) -> Unit,
    onSelectModel: (String) -> Unit,
    onOnnxNnapiEnabledChange: (Boolean) -> Unit,
    onClearOnnxLogs: () -> Unit,
    onImportModel: () -> Unit,
    onExportConfig: () -> Unit,
    onImportConfig: () -> Unit
) {
    val context = LocalContext.current
    val runtimeCoordinator = remember(context) {
        EntryPointAccessors.fromApplication(context.applicationContext, VisionRuntimeEntryPoint::class.java).coordinator()
    }
    val inferenceStatus = runtimeCoordinator.inferenceStatus()
    var menuExpanded by remember { mutableStateOf(false) }
    var detectExpanded by rememberSaveable { mutableStateOf(false) }
    var modelExpanded by remember { mutableStateOf(false) }
    var runtimeLogExpanded by rememberSaveable { mutableStateOf(false) }
    val cardColor = Color(0xFFEFEFEF)
    val sliderColors = SliderDefaults.colors(
        thumbColor = Color(0xFF6F6F6F),
        activeTrackColor = Color(0xFF7E7E7E),
        inactiveTrackColor = Color(0xFFE2E2E2)
    )
    val localIp = remember { NetworkUtils.getLocalIpAddress() }
    val deviceSocSummary = remember { DeviceRuntimeInfo.socSummary() }
    val deviceHardwareSummary = remember { DeviceRuntimeInfo.hardwareSummary() }
    val mediaTekSdkStatus = remember(text.language) { mediaTekSdkStatusText(text.language) }

    Column(
        Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 10.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(APP_NAME, fontSize = 36.sp, fontWeight = FontWeight.Bold)
            Box {
                IconButton(onClick = { menuExpanded = true }) { Icon(Icons.Default.MoreVert, null) }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    DropdownMenuItem(text = { Text(text.exportConfigLabel) }, leadingIcon = { Icon(Icons.Default.ArrowUpward, null) }, onClick = { menuExpanded = false; onExportConfig() })
                    DropdownMenuItem(text = { Text(text.importConfigLabel) }, leadingIcon = { Icon(Icons.Default.ArrowDownward, null) }, onClick = { menuExpanded = false; onImportConfig() })
                }
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = cardColor),
            shape = RoundedCornerShape(16.dp)
        ) {
            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.CheckCircle, null, tint = Color(0xFF7D7D7D), modifier = Modifier.size(30.dp))
                Spacer(Modifier.width(14.dp))
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(if (running) text.runningStatusLabel else text.idleStatusLabel, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        runtimeBackendBadges(text, inferenceStatus).forEach { badge ->
                            ExecutionBackendBadge(
                                label = badge.label,
                                containerColor = badge.containerColor,
                                contentColor = badge.contentColor
                            )
                        }
                    }
                    Text("${text.versionLabel}: $APP_VERSION", color = Color(0xFF555555), fontSize = 12.sp)
                    Text("${text.receiveLabel}: ${stats.receiveFps} fps", color = Color(0xFF555555), fontSize = 12.sp)
                    Text("${text.inferenceLabel}: ${if (running) stats.inferenceFps else 0} fps", color = Color(0xFF555555), fontSize = 12.sp)
                    Text("${text.latencyLabel}: ${stats.latencyMs}ms", color = Color(0xFF555555), fontSize = 12.sp)
                    Text("${text.targetCountLabel}: ${stats.targetCount}", color = Color(0xFF555555), fontSize = 12.sp)
                }
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                Modifier.weight(1f).height(172.dp).clip(RoundedCornerShape(14.dp)).background(Color.Black)
            ) {
                if (running) AndroidView(factory = { GameSurfaceView(it) }, modifier = Modifier.fillMaxSize())
                else Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text.stoppedLabel, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                    Text(text.waitingToStartLabel, color = Color(0xFFCCCCCC), fontSize = 14.sp)
                }
            }

            Column(Modifier.weight(1f).height(172.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MonitorToolButton(
                        label = "△",
                        active = showLabelTag,
                        modifier = Modifier.weight(1f)
                    ) { onShowLabelTagChange(!showLabelTag) }
                    MonitorToolButton(
                        label = "%",
                        active = showConfidencePercent,
                        modifier = Modifier.weight(1f)
                    ) { onShowConfidencePercentChange(!showConfidencePercent) }
                }
                val modelSummary = currentModelParameterSummary(selectedModel, text, inferenceStatus)
                Column(
                    modifier = Modifier.fillMaxWidth().height(38.dp),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        modelSummary.headline,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF555555),
                        fontSize = 16.sp
                    )
                    Text(
                        modelSummary.detail,
                        color = Color(0xFF6D6D6D),
                        fontSize = 11.sp
                    )
                }
                Button(
                    onClick = { onToggleRun(!running) },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (running) Color(0xFFC8102E) else Color(0xFF8A8A8A),
                        contentColor = Color.White
                    )
                ) {
                    if (running) {
                        Text("X", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(6.dp))
                        Text(text.stopLabel, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    } else {
                        Icon(Icons.Default.PlayArrow, null)
                        Spacer(Modifier.width(4.dp))
                        Text(text.startInferenceLabel, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = cardColor),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(text.modelSelectionTitle, fontWeight = FontWeight.Bold, color = Color(0xFF666666), fontSize = 14.sp)
                    OutlinedButton(
                        onClick = onImportModel,
                        modifier = Modifier.width(62.dp).height(34.dp),
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, Color(0xFFBFBFBF)),
                        contentPadding = PaddingValues(0.dp),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = Color(0xFFF2F2F2))
                    ) {
                        Text("+", color = Color(0xFF6D6D6D), fontSize = 22.sp, fontWeight = FontWeight.Light)
                    }
                }
                Box {
                    OutlinedTextField(
                        value = if (isNoModelSelected(selectedModel)) text.noModelSelectedLabel else selectedModel,
                        onValueChange = {},
                        readOnly = true,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text(text.modelOptionsBoxLabel) }
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        IconButton(onClick = { modelExpanded = !modelExpanded }) {
                            Icon(
                                if (modelExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                null,
                                tint = Color(0xFF666666)
                            )
                        }
                    }
                    DropdownMenu(expanded = modelExpanded, onDismissRequest = { modelExpanded = false }) {
                        if (modelNames.isEmpty()) {
                            DropdownMenuItem(text = { Text(text.noModelsHint) }, onClick = { modelExpanded = false })
                        } else {
                            modelNames.forEach { name ->
                                DropdownMenuItem(text = { Text(name) }, onClick = { modelExpanded = false; onSelectModel(name) })
                            }
                        }
                    }
                }
                Text(text.modelSupportHint, fontSize = 12.sp, color = Color.Gray)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(text.nnapiAccelerationTitle, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF4C4C4C))
                        Text(
                            if (onnxNnapiEnabled) text.nnapiEnabledHint else text.nnapiDisabledHint,
                            fontSize = 11.sp,
                            color = Color(0xFF7A7A7A)
                        )
                    }
                    Switch(
                        checked = onnxNnapiEnabled,
                        onCheckedChange = onOnnxNnapiEnabledChange,
                        enabled = !running
                    )
                }
                Text("${text.currentBackendLabel}: ${inferenceStatus.executionProvider}", fontSize = 11.sp, color = Color(0xFF6A6A6A))
                Text("${text.executionPathLabel}: ${inferenceStatus.executionPath}", fontSize = 11.sp, color = Color(0xFF6A6A6A))
                Text("${text.onnxStatusLabel}: ${inferenceStatus.status}", fontSize = 11.sp, color = Color(0xFF6A6A6A))
                Text("${text.deviceSocLabel}: $deviceSocSummary", fontSize = 11.sp, color = Color(0xFF6A6A6A))
                Text("${text.deviceHardwareLabel}: $deviceHardwareSummary", fontSize = 11.sp, color = Color(0xFF6A6A6A))
                Text("${text.mediatekDirectSdkLabel}: $mediaTekSdkStatus", fontSize = 11.sp, color = Color(0xFF6A6A6A))
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = cardColor),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(text.onnxRuntimeLogsTitle, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color(0xFF555555))
                        Text(text.recentLogsSummary(onnxRuntimeLogs.size), fontSize = 11.sp, color = Color(0xFF7A7A7A))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = onClearOnnxLogs, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)) {
                            Text(text.clearLabel, fontSize = 12.sp)
                        }
                        IconButton(onClick = { runtimeLogExpanded = !runtimeLogExpanded }, modifier = Modifier.size(28.dp)) {
                            Icon(
                                if (runtimeLogExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                null,
                                tint = Color(0xFF666666)
                            )
                        }
                    }
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF202226)
                ) {
                    Column(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        val visibleLogs = onnxRuntimeLogs.asReversed().take(if (runtimeLogExpanded) 12 else 5)
                        if (visibleLogs.isEmpty()) {
                            Text(text.noRuntimeLogsLabel, color = Color(0xFFBFC6CF), fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                        } else {
                            visibleLogs.forEach { line ->
                                Text(
                                    line,
                                    color = Color(0xFFE4E8ED),
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }
                }
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = cardColor),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Settings, null, tint = Color(0xFF666666), modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(text.detectionParametersTitle, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color(0xFF555555))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("${text.confidenceThresholdTitle} ${"%.2f".format(confidence)} | NMS ${"%.2f".format(nms)}", color = Color(0xFF666666), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        IconButton(onClick = { detectExpanded = !detectExpanded }, modifier = Modifier.size(28.dp)) {
                            Icon(
                                if (detectExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                null,
                                tint = Color(0xFF666666)
                            )
                        }
                    }
                }
                AnimatedVisibility(visible = detectExpanded, enter = expandVertically(), exit = shrinkVertically()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(text.confidenceThresholdTitle, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                            Text("%.2f".format(confidence), fontWeight = FontWeight.Bold, color = Color(0xFF666666), fontSize = 22.sp)
                        }
                        Slider(
                            value = confidence,
                            onValueChange = onConfidenceChange,
                            valueRange = 0f..1f,
                            colors = sliderColors
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(text.nmsThresholdTitle, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                            Text("%.2f".format(nms), fontWeight = FontWeight.Bold, color = Color(0xFF666666), fontSize = 22.sp)
                        }
                        Slider(
                            value = nms,
                            onValueChange = onNmsChange,
                            valueRange = 0f..1f,
                            colors = sliderColors
                        )
                    }
                }
            }
        }

        Text(text.transportProtocolTitle, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            color = if (running) Color(0xFFE0E0E0) else Color(0xFFE7E7E7)
        ) {
            Row(Modifier.fillMaxWidth().padding(3.dp)) {
                ProtocolSegmentButton(
                    text = "UDP",
                    selected = isUdp,
                    enabled = !running,
                    modifier = Modifier.weight(1f)
                ) { onProtocolChange(true) }
                ProtocolSegmentButton(
                    text = "TCP",
                    selected = !isUdp,
                    enabled = !running,
                    modifier = Modifier.weight(1f)
                ) { onProtocolChange(false) }
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = cardColor),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(text.streamConfigTitle, color = Color(0xFF8A8A8A), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(text.streamConfigHint, color = Color(0xFF666666), fontSize = 12.sp)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                    Text(text.localIpLabel, color = Color(0xFF444444), fontSize = 16.sp, fontWeight = FontWeight.Medium)
                    Text(localIp, color = Color(0xFF555555), fontWeight = FontWeight.Bold, fontSize = 28.sp)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                    Text(text.listenPortLabel, color = Color(0xFF444444), fontSize = 16.sp, fontWeight = FontWeight.Medium)
                    Text(activePort.toString(), color = Color(0xFF555555), fontWeight = FontWeight.Bold, fontSize = 28.sp)
                }
            }
        }
    }
}

internal data class BackendBadgeSpec(
    val label: String,
    val containerColor: Color,
    val contentColor: Color = Color.White
)

internal data class ModelParameterSummary(
    val headline: String,
    val detail: String
)

@Composable
internal fun runtimeBackendBadges(text: AppTextBundle, status: InferenceRuntimeStatus): List<BackendBadgeSpec> {
    return when (status.modelKind) {
        ModelKind.ONNX -> listOf(
            BackendBadgeSpec(label = "ONNX", containerColor = Color(0xFF6E737A)),
            BackendBadgeSpec(
                label = status.executionProvider.ifBlank { text.noModelLoadedLabel },
                containerColor = when (status.executionProvider.uppercase(Locale.ROOT)) {
                    "NNAPI" -> Color(0xFF2E7D32)
                    "CPU" -> Color(0xFF616161)
                    else -> Color(0xFF546E7A)
                }
            )
        )
        ModelKind.NCNN -> listOf(
            BackendBadgeSpec(label = "NCNN", containerColor = Color(0xFF1565C0)),
            BackendBadgeSpec(label = "NATIVE", containerColor = Color(0xFF546E7A))
        )
        ModelKind.FILE -> listOf(
            BackendBadgeSpec(label = text.noModelLoadedLabel, containerColor = Color(0xFF8A8A8A))
        )
    }
}

internal fun currentModelParameterSummary(
    selectedModel: String,
    text: AppTextBundle,
    status: InferenceRuntimeStatus,
): ModelParameterSummary {
    return when (status.modelKind) {
        ModelKind.ONNX -> ModelParameterSummary(
            headline = status.inputResolution,
            detail = status.tensorSummary
        )
        ModelKind.NCNN -> {
            val loadedName = status.nativeModelName.ifBlank {
                selectedModel.substringBefore(" (NCNN)").ifBlank { "NCNN" }
            }
            ModelParameterSummary(
                headline = loadedName,
                detail = if (status.nativeInitialized) "PARAM/BIN | NATIVE" else text.waitingLoadNcnnLabel
            )
        }
        ModelKind.FILE -> ModelParameterSummary(
            headline = text.noModelLoadedLabel,
            detail = if (isNoModelSelected(selectedModel)) {
                text.selectModelPromptLabel
            } else {
                selectedModel
            }
        )
    }
}

@Composable
internal fun ExecutionBackendBadge(
    label: String,
    containerColor: Color,
    contentColor: Color = Color.White
) {
    Surface(color = containerColor, shape = RoundedCornerShape(6.dp)) {
        Text(
            label,
            color = contentColor,
            fontSize = 10.sp,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
internal fun MonitorToolButton(
    label: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(42.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) Color(0xFF7F7F7F) else Color(0xFFE1E1E1))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = if (active) Color.White else Color(0xFF6A6A6A),
            fontSize = 20.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
internal fun ProtocolSegmentButton(
    text: String,
    selected: Boolean,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(
                when {
                    !enabled && selected -> Color(0xFFBDBDBD)
                    selected -> Color(0xFF858585)
                    else -> Color.Transparent
                }
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            if (selected) {
                Icon(
                    Icons.Default.Check,
                    null,
                    tint = if (enabled) Color.White else Color(0xFFEEEEEE),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
            }
            val textColor = when {
                !enabled && selected -> Color(0xFFF5F5F5)
                !enabled -> Color(0xFF9A9A9A)
                selected -> Color.White
                else -> Color(0xFF4A4A4A)
            }
            Text(text, color = textColor, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
    }
}

