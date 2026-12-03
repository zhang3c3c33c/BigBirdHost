package com.example.hrhostclone.runtime.inference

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

object NcnnEngine {
    var isLoaded: Boolean = false
        private set
    var isInitialized: Boolean = false
        private set
    @Volatile
    var currentModelBase: String = ""
        private set

    fun tryLoadLibrary() {
        isLoaded = try {
            System.loadLibrary("hxhost_core")
            true
        } catch (_: Throwable) {
            false
        }
    }

    fun safeInit(param: String, bin: String): Boolean {
        if (!isLoaded) return false
        val ok = runCatching { init(param, bin) }.getOrDefault(false)
        isInitialized = ok
        currentModelBase = if (ok) {
            File(param).nameWithoutExtension
        } else {
            ""
        }
        return ok
    }

    fun safeDetect(bitmap: Bitmap): Array<NcnnObject>? {
        if (!isLoaded || !isInitialized) return null
        return runCatching { detect(bitmap) }.getOrNull()
    }

    external fun init(paramPath: String, binPath: String): Boolean
    external fun detect(bitmap: Bitmap): Array<NcnnObject>?
}

object OnnxEngine {
    private data class SessionInitResult(
        val session: OrtSession,
        val options: OrtSession.SessionOptions,
        val providerLabel: String,
        val providerNote: String? = null
    )

    private val lock = Any()
    private val _runtimeLogs = MutableStateFlow<List<String>>(emptyList())
    private var env: OrtEnvironment? = null
    private var session: OrtSession? = null
    private var sessionOptions: OrtSession.SessionOptions? = null
    private var lastInferenceLogAtMs: Long = 0L
    private var inputName: String = "images"
    private var outputName: String = ""
    private var outputType: ai.onnxruntime.OnnxJavaType = ai.onnxruntime.OnnxJavaType.FLOAT
    private var inputW: Int = 640
    private var inputH: Int = 640
    private var inputChannels: Int = 3
    private var inputNchw: Boolean = true
    private var inputType: ai.onnxruntime.OnnxJavaType = ai.onnxruntime.OnnxJavaType.FLOAT

    @Volatile
    var isInitialized: Boolean = false
        private set
    @Volatile
    var lastStatus: String = "ONNX 未初始化"
        private set
    @Volatile
    var nnapiEnabled: Boolean = true
        private set
    @Volatile
    var activeExecutionProvider: String = "未加载"
        private set
    @Volatile
    var activeExecutionPath: String = "未加载"
        private set

    val runtimeLogs: StateFlow<List<String>> = _runtimeLogs.asStateFlow()

    fun modelInputResolutionLabel(): String {
        if (!isInitialized) return "未加载"
        return "${inputW.coerceAtLeast(1)}x${inputH.coerceAtLeast(1)}x${inputChannels.coerceAtLeast(1)}"
    }

    fun modelTensorSummaryLabel(): String {
        if (!isInitialized) return "等待加载 ONNX"
        val layout = if (inputNchw) "NCHW" else "NHWC"
        return "$layout | ${tensorTypeLabel(inputType)} -> ${tensorTypeLabel(outputType)}"
    }

    fun setNnapiEnabled(enabled: Boolean) {
        if (nnapiEnabled == enabled) return
        nnapiEnabled = enabled
        appendRuntimeLog("I", "NNAPI 加速已${if (enabled) "开启" else "关闭"}")
    }

    fun clearRuntimeLogs() {
        _runtimeLogs.value = emptyList()
        appendRuntimeLog("I", "运行日志已清空")
    }

    fun init(modelPath: String, threads: Int, enableNnapi: Boolean = nnapiEnabled): Boolean {
        return synchronized(lock) {
            nnapiEnabled = enableNnapi
            runCatching { session?.close() }
            runCatching { sessionOptions?.close() }
            runCatching { env?.close() }
            session = null
            sessionOptions = null
            env = null
            activeExecutionProvider = "未加载"
            activeExecutionPath = "未加载"
            isInitialized = false
            outputName = ""
            lastStatus = "正在加载 ONNX..."
            lastInferenceLogAtMs = 0L
            appendRuntimeLog(
                "I",
                "初始化模型 ${File(modelPath).name} threads=${threads.coerceIn(1, 8)} nnapi=${if (enableNnapi) "on" else "off"}"
            )
            appendRuntimeLog("I", "设备 ${DeviceRuntimeInfo.deviceSummaryForLogs()}")
            appendRuntimeLog("I", "SoC ${DeviceRuntimeInfo.socSummary()} | ${DeviceRuntimeInfo.hardwareSummary()}")
            appendRuntimeLog("I", "MediaTek SDK ${MediaTekDirectSdkBridge.statusSummaryZhHans()} ${MediaTekDirectSdkBridge.debugSummary()}")

            val initResult = runCatching {
                val e = OrtEnvironment.getEnvironment()
                val init = createSessionWithFallback(e, modelPath, threads, enableNnapi)
                val s = init.session
                val firstInput = s.inputInfo.entries.firstOrNull()
                if (firstInput != null) {
                    inputName = firstInput.key
                    val info = firstInput.value.info as? ai.onnxruntime.TensorInfo
                    inputType = info?.type ?: ai.onnxruntime.OnnxJavaType.FLOAT
                    val shape = info?.shape
                    if (shape != null && shape.size >= 4) {
                        val dim1 = shape[1].toIntOrNullPositive()
                        val dim2 = shape[2].toIntOrNullPositive()
                        val dim3 = shape[3].toIntOrNullPositive()

                        when {
                            dim1 == 1 || dim1 == 3 -> {
                                inputNchw = true
                                inputChannels = dim1
                                if (dim2 != null && dim3 != null) {
                                    inputH = dim2
                                    inputW = dim3
                                }
                            }
                            dim3 == 1 || dim3 == 3 -> {
                                inputNchw = false
                                inputChannels = dim3
                                if (dim1 != null && dim2 != null) {
                                    inputH = dim1
                                    inputW = dim2
                                }
                            }
                            else -> {
                                inputNchw = true
                                inputChannels = 3
                                if (dim2 != null && dim3 != null) {
                                    inputH = dim2
                                    inputW = dim3
                                }
                            }
                        }
                    }
                }
                outputName = s.outputInfo.entries.firstOrNull()?.key.orEmpty()
                outputType = (s.outputInfo[outputName]?.info as? ai.onnxruntime.TensorInfo)?.type
                    ?: ai.onnxruntime.OnnxJavaType.FLOAT
                env = e
                session = s
                sessionOptions = init.options
                activeExecutionProvider = init.providerLabel
                activeExecutionPath = describeExecutionPath(init.providerLabel, init.providerNote)
                isInitialized = true
                val outputShape = runCatching {
                    val info = s.outputInfo[outputName]?.info as? ai.onnxruntime.TensorInfo
                    info?.shape?.joinToString("x")
                }.getOrNull()
                val providerSuffix = buildString {
                    append("ep=${init.providerLabel}")
                    if (!init.providerNote.isNullOrBlank()) {
                        append(" ")
                        append(init.providerNote)
                    }
                }
                lastStatus = if (outputShape.isNullOrBlank()) {
                    "ONNX 已加载: $providerSuffix path=$activeExecutionPath in=${inputW}x$inputH c=$inputChannels ${if (inputNchw) "NCHW" else "NHWC"} ${inputType.name.lowercase(Locale.ROOT)} out=$outputName:${outputType.name.lowercase(Locale.ROOT)}"
                } else {
                    "ONNX 已加载: $providerSuffix path=$activeExecutionPath in=${inputW}x$inputH c=$inputChannels ${if (inputNchw) "NCHW" else "NHWC"} ${inputType.name.lowercase(Locale.ROOT)} out=$outputName:${outputType.name.lowercase(Locale.ROOT)}($outputShape)"
                }
                appendRuntimeLog("I", lastStatus)
            }
            if (initResult.isFailure) {
                val detail = initResult.exceptionOrNull()?.message?.take(120)?.ifBlank { null } ?: "未知错误"
                lastStatus = "ONNX 初始化失败: $detail"
                appendRuntimeLog("E", lastStatus)
            }
            initResult.isSuccess
        }
    }

    private fun createSessionWithFallback(
        environment: OrtEnvironment,
        modelPath: String,
        threads: Int,
        enableNnapi: Boolean
    ): SessionInitResult {
        if (!enableNnapi) {
            appendRuntimeLog("I", "NNAPI 开关关闭，使用 CPU 会话")
            return createCpuSession(environment, modelPath, threads, "manual cpu-only")
        }

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O_MR1) {
            appendRuntimeLog(
                "W",
                "设备 Android ${Build.VERSION.RELEASE} / API ${Build.VERSION.SDK_INT} 不支持 NNAPI，回退 CPU"
            )
            return createCpuSession(environment, modelPath, threads, "Android 8.1 以下不支持 NNAPI")
        }

        var acceleratorOnlyError: Throwable? = null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appendRuntimeLog("I", "尝试 NNAPI accelerator-only 会话")
            val acceleratorOnly = runCatching {
                createSession(environment, modelPath, threads) { options ->
                    options.addNnapi(EnumSet.of(NNAPIFlags.CPU_DISABLED))
                }
            }
            if (acceleratorOnly.isSuccess) {
                return acceleratorOnly.getOrThrow().copy(
                    providerLabel = "NNAPI",
                    providerNote = "accelerator-only"
                )
            }
            acceleratorOnlyError = acceleratorOnly.exceptionOrNull()
            appendRuntimeLog(
                "W",
                "NNAPI accelerator-only 初始化失败: ${formatProviderError(acceleratorOnlyError)}"
            )
        }

        appendRuntimeLog("I", "尝试标准 NNAPI 会话")
        val nnapiAuto = runCatching {
            createSession(environment, modelPath, threads) { options ->
                options.addNnapi()
            }
        }
        if (nnapiAuto.isSuccess) {
            val note = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                "auto-fallback-enabled"
            } else {
                "android-api=${Build.VERSION.SDK_INT}"
            }
            return nnapiAuto.getOrThrow().copy(
                providerLabel = "NNAPI",
                providerNote = note
            )
        }

        appendRuntimeLog(
            "W",
            "标准 NNAPI 初始化失败，回退 CPU: ${formatProviderError(nnapiAuto.exceptionOrNull())}"
        )
        val detail = buildString {
            val acceleratorError = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                "accelerator-only=${formatProviderError(acceleratorOnlyError)}"
            } else {
                null
            }
            val autoError = "nnapi=${formatProviderError(nnapiAuto.exceptionOrNull())}"
            val parts = listOfNotNull(acceleratorError, autoError)
            append(parts.joinToString(", "))
        }.ifBlank { "NNAPI 不可用" }

        return createCpuSession(environment, modelPath, threads, "fallback $detail")
    }

    private fun createSession(
        environment: OrtEnvironment,
        modelPath: String,
        threads: Int,
        configureProvider: (OrtSession.SessionOptions) -> Unit
    ): SessionInitResult {
        val options = OrtSession.SessionOptions().apply {
            setIntraOpNumThreads(threads.coerceIn(1, 8))
            setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT)
        }
        return try {
            appendRuntimeLog("D", "创建会话 threads=${threads.coerceIn(1, 8)} opt=ALL_OPT model=${File(modelPath).name}")
            configureProvider(options)
            SessionInitResult(
                session = environment.createSession(modelPath, options),
                options = options,
                providerLabel = "CPU"
            )
        } catch (t: Throwable) {
            runCatching { options.close() }
            throw t
        }
    }

    private fun createCpuSession(
        environment: OrtEnvironment,
        modelPath: String,
        threads: Int,
        note: String? = null
    ): SessionInitResult {
        return createSession(environment, modelPath, threads) { _ -> }
            .copy(providerLabel = "CPU", providerNote = note)
    }

    private fun formatProviderError(error: Throwable?): String {
        return error?.message?.take(80)?.ifBlank { null } ?: "unknown"
    }

    private fun describeExecutionPath(providerLabel: String, providerNote: String?): String {
        return when {
            providerLabel.equals("NNAPI", ignoreCase = true) && providerNote == "accelerator-only" -> "accelerator-only"
            providerLabel.equals("NNAPI", ignoreCase = true) -> "standard NNAPI"
            providerLabel.equals("CPU", ignoreCase = true) && providerNote?.startsWith("fallback") == true -> "CPU fallback"
            providerLabel.equals("CPU", ignoreCase = true) && providerNote == "manual cpu-only" -> "manual CPU only"
            providerLabel.equals("CPU", ignoreCase = true) -> "CPU"
            else -> providerLabel.ifBlank { "未加载" }
        }
    }

    fun detect(bitmap: Bitmap, confThreshold: Float, nmsThreshold: Float): List<DetectionBox> {
        val localSession = synchronized(lock) { session } ?: return emptyList()
        val localEnv = synchronized(lock) { env } ?: return emptyList()
        val dstW = inputW.coerceAtLeast(1)
        val dstH = inputH.coerceAtLeast(1)
        val totalStartNs = System.nanoTime()

        val scaled = Bitmap.createScaledBitmap(bitmap, dstW, dstH, true)
        return try {
            val preprocessStartNs = System.nanoTime()
            val area = dstW * dstH
            val pixels = IntArray(area)
            scaled.getPixels(pixels, 0, dstW, 0, 0, dstW, dstH)
            val lumaStats = sampleLumaStats(pixels, dstW, dstH)
            val tensor = createInputTensor(localEnv, pixels, dstW, dstH)
            val preprocessMs = (System.nanoTime() - preprocessStartNs) / 1_000_000.0

            var result: OrtSession.Result? = null
            try {
                val inferenceStartNs = System.nanoTime()
                result = localSession.run(mapOf(inputName to tensor))
                val inferenceMs = (System.nanoTime() - inferenceStartNs) / 1_000_000.0
                val postprocessStartNs = System.nanoTime()
                val outputValue = result.get(0).value
                val modelBoxes = parseOutput(outputValue, confThreshold)
                val scaledBoxes = scaleAndClipBoxes(
                    boxes = modelBoxes,
                    bitmapW = bitmap.width,
                    bitmapH = bitmap.height,
                    inputW = dstW,
                    inputH = dstH
                )
                val filtered = filterCandidates(
                    boxes = scaledBoxes,
                    bitmapW = bitmap.width,
                    bitmapH = bitmap.height,
                    confThreshold = confThreshold
                )
                val quantizedOutput = outputType == ai.onnxruntime.OnnxJavaType.UINT8 || outputType == ai.onnxruntime.OnnxJavaType.INT8
                val nmsed = applyNms(
                    boxes = filtered,
                    nmsThreshold = nmsThreshold.coerceIn(0f, 1f),
                    classAgnostic = quantizedOutput
                )
                val finalBoxes = capDetections(nmsed, limit = 120)
                val suppressed = suppressLowTextureFalsePositives(
                    boxes = finalBoxes,
                    luma = lumaStats,
                    bitmapW = bitmap.width,
                    bitmapH = bitmap.height
                )
                val postprocessMs = (System.nanoTime() - postprocessStartNs) / 1_000_000.0
                val totalMs = (System.nanoTime() - totalStartNs) / 1_000_000.0
                lastStatus = "ONNX 推理完成: total=${"%.1f".format(Locale.ROOT, totalMs)}ms prep=${"%.1f".format(Locale.ROOT, preprocessMs)}ms run=${"%.1f".format(Locale.ROOT, inferenceMs)}ms post=${"%.1f".format(Locale.ROOT, postprocessMs)}ms raw=${scaledBoxes.size} filtered=${filtered.size} out=${suppressed.size}"
                val now = System.currentTimeMillis()
                if (now - lastInferenceLogAtMs >= ONNX_INFERENCE_LOG_INTERVAL_MS) {
                    lastInferenceLogAtMs = now
                    appendRuntimeLog("D", "${lastStatus} ep=$activeExecutionProvider path=$activeExecutionPath input=${bitmap.width}x${bitmap.height}")
                }
                suppressed
            } finally {
                runCatching { result?.close() }
                runCatching { tensor.close() }
            }
        } catch (t: Throwable) {
            val detail = t.message?.take(120)?.ifBlank { null } ?: t.javaClass.simpleName
            lastStatus = "ONNX 推理失败: $detail"
            appendRuntimeLog("E", lastStatus)
            emptyList()
        } finally {
            if (scaled !== bitmap) {
                runCatching { scaled.recycle() }
            }
        }
    }

    private fun appendRuntimeLog(level: String, message: String) {
        val line = "${runtimeTimestamp()} [$level] $message"
        _runtimeLogs.value = (_runtimeLogs.value + line).takeLast(ONNX_RUNTIME_LOG_LIMIT)
        when (level) {
            "E" -> Log.e(ONNX_LOG_TAG, message)
            "W" -> Log.w(ONNX_LOG_TAG, message)
            "D" -> Log.d(ONNX_LOG_TAG, message)
            else -> Log.i(ONNX_LOG_TAG, message)
        }
    }

    private fun runtimeTimestamp(): String {
        return String.format(Locale.ROOT, "%1\$tT.%1\$tL", System.currentTimeMillis())
    }

    private fun tensorTypeLabel(type: ai.onnxruntime.OnnxJavaType): String {
        return when (type) {
            ai.onnxruntime.OnnxJavaType.FLOAT -> "FP32"
            ai.onnxruntime.OnnxJavaType.FLOAT16 -> "FP16"
            ai.onnxruntime.OnnxJavaType.DOUBLE -> "FP64"
            ai.onnxruntime.OnnxJavaType.UINT8 -> "UINT8"
            ai.onnxruntime.OnnxJavaType.INT8 -> "INT8"
            ai.onnxruntime.OnnxJavaType.INT16 -> "INT16"
            ai.onnxruntime.OnnxJavaType.INT32 -> "INT32"
            ai.onnxruntime.OnnxJavaType.INT64 -> "INT64"
            ai.onnxruntime.OnnxJavaType.BOOL -> "BOOL"
            else -> type.name.uppercase(Locale.ROOT)
        }
    }

    private fun Long.toIntOrNullPositive(): Int? {
        return if (this in 1..4096) this.toInt() else null
    }

    private fun createInputTensor(
        localEnv: OrtEnvironment,
        pixels: IntArray,
        width: Int,
        height: Int
    ): OnnxTensor {
        val channels = inputChannels.coerceIn(1, 3)
        val shape = if (inputNchw) {
            longArrayOf(1, channels.toLong(), height.toLong(), width.toLong())
        } else {
            longArrayOf(1, height.toLong(), width.toLong(), channels.toLong())
        }
        return when (inputType) {
            ai.onnxruntime.OnnxJavaType.UINT8,
            ai.onnxruntime.OnnxJavaType.INT8 -> {
                val bytes = ByteBuffer.allocateDirect(width * height * channels)
                bytes.order(ByteOrder.nativeOrder())
                fillByteInput(bytes, pixels, width, height, channels, inputNchw, inputType == ai.onnxruntime.OnnxJavaType.INT8)
                bytes.rewind()
                OnnxTensor.createTensor(localEnv, bytes, shape, inputType)
            }
            else -> {
                val chw = FloatArray(width * height * channels)
                fillFloatInput(chw, pixels, width, height, channels, inputNchw)
                OnnxTensor.createTensor(localEnv, FloatBuffer.wrap(chw), shape)
            }
        }
    }

    private fun fillFloatInput(
        out: FloatArray,
        pixels: IntArray,
        width: Int,
        height: Int,
        channels: Int,
        nchw: Boolean
    ) {
        val area = width * height
        for (i in 0 until area) {
            val c = pixels[i]
            val r = ((c shr 16) and 0xFF) / 255.0f
            val g = ((c shr 8) and 0xFF) / 255.0f
            val b = (c and 0xFF) / 255.0f
            if (nchw) {
                when (channels) {
                    1 -> out[i] = 0.299f * r + 0.587f * g + 0.114f * b
                    else -> {
                        out[i] = r
                        out[area + i] = g
                        out[area * 2 + i] = b
                    }
                }
            } else {
                val base = i * channels
                when (channels) {
                    1 -> out[base] = 0.299f * r + 0.587f * g + 0.114f * b
                    else -> {
                        out[base] = r
                        out[base + 1] = g
                        out[base + 2] = b
                    }
                }
            }
        }
    }

    private fun fillByteInput(
        out: ByteBuffer,
        pixels: IntArray,
        width: Int,
        height: Int,
        channels: Int,
        nchw: Boolean,
        signedInt8: Boolean
    ) {
        val area = width * height
        fun pack(value: Int): Byte {
            val v = value.coerceIn(0, 255)
            return if (signedInt8) (v - 128).toByte() else v.toByte()
        }

        if (nchw) {
            if (channels == 1) {
                for (i in 0 until area) {
                    val c = pixels[i]
                    val r = (c shr 16) and 0xFF
                    val g = (c shr 8) and 0xFF
                    val b = c and 0xFF
                    val gray = (0.299f * r + 0.587f * g + 0.114f * b).roundToInt()
                    out.put(i, pack(gray))
                }
            } else {
                for (i in 0 until area) {
                    val c = pixels[i]
                    out.put(i, pack((c shr 16) and 0xFF))
                    out.put(area + i, pack((c shr 8) and 0xFF))
                    out.put(area * 2 + i, pack(c and 0xFF))
                }
            }
        } else {
            for (i in 0 until area) {
                val c = pixels[i]
                val base = i * channels
                if (channels == 1) {
                    val r = (c shr 16) and 0xFF
                    val g = (c shr 8) and 0xFF
                    val b = c and 0xFF
                    val gray = (0.299f * r + 0.587f * g + 0.114f * b).roundToInt()
                    out.put(base, pack(gray))
                } else {
                    out.put(base, pack((c shr 16) and 0xFF))
                    out.put(base + 1, pack((c shr 8) and 0xFF))
                    out.put(base + 2, pack(c and 0xFF))
                }
            }
        }
    }

    private fun parseOutput(raw: Any?, confThreshold: Float): List<DetectionBox> {
        val matrix = extract2dMatrix(raw) ?: return emptyList()
        if (matrix.isEmpty()) return emptyList()
        val threshold = confThreshold.coerceIn(0f, 1f)

        parseNmsLikeOutput(matrix, threshold)?.let { return it }
        return parseYoloLikeOutput(matrix, threshold)
    }

    private fun extract2dMatrix(raw: Any?): Array<FloatArray>? {
        return when (raw) {
            is Array<*> -> {
                if (raw.isEmpty()) return null
                when (val first = raw[0]) {
                    is Array<*> -> {
                        val level2 = first
                        if (level2.isEmpty()) return null
                        val rows = level2.mapNotNull { toFloatRow(it) }
                        if (rows.isEmpty()) null else rows.toTypedArray()
                    }
                    else -> {
                        val rows = raw.mapNotNull { toFloatRow(it) }
                        if (rows.isEmpty()) null else rows.toTypedArray()
                    }
                }
            }
            else -> null
        }
    }

    private fun toFloatRow(value: Any?): FloatArray? {
        return when (value) {
            is FloatArray -> value
            is DoubleArray -> FloatArray(value.size) { i -> value[i].toFloat() }
            is IntArray -> FloatArray(value.size) { i -> value[i].toFloat() }
            is LongArray -> FloatArray(value.size) { i -> value[i].toFloat() }
            is ShortArray -> FloatArray(value.size) { i -> value[i].toFloat() }
            is ByteArray -> {
                if (outputType == ai.onnxruntime.OnnxJavaType.INT8) {
                    FloatArray(value.size) { i -> value[i].toFloat() }
                } else {
                    FloatArray(value.size) { i -> (value[i].toInt() and 0xFF).toFloat() }
                }
            }
            is Array<*> -> {
                if (value.isEmpty()) return null
                val out = FloatArray(value.size)
                for (i in value.indices) {
                    val n = value[i] as? Number ?: return null
                    out[i] = n.toFloat()
                }
                out
            }
            else -> null
        }
    }

    private fun parseNmsLikeOutput(matrix: Array<FloatArray>, threshold: Float): List<DetectionBox>? {
        val cols = matrix.firstOrNull()?.size ?: return null
        if (cols < 6 || cols > 8) return null
        if (matrix.size > 2000) return null

        val candidateA = mutableListOf<DetectionBox>()
        matrix.forEach { row ->
            if (row.size < 6) return@forEach
            val score = decodeProb(row[4])
            if (score < threshold) return@forEach
            val cls = row[5].roundToInt().coerceAtLeast(0)
            candidateA += if (row[2] > row[0] && row[3] > row[1]) {
                DetectionBox(
                    x = row[0],
                    y = row[1],
                    w = (row[2] - row[0]).coerceAtLeast(0f),
                    h = (row[3] - row[1]).coerceAtLeast(0f),
                    label = cls,
                    score = score
                )
            } else {
                DetectionBox(
                    x = row[0] - row[2] * 0.5f,
                    y = row[1] - row[3] * 0.5f,
                    w = row[2].coerceAtLeast(0f),
                    h = row[3].coerceAtLeast(0f),
                    label = cls,
                    score = score
                )
            }
        }

        val candidateB = mutableListOf<DetectionBox>()
        if (cols >= 7) {
            matrix.forEach { row ->
                if (row.size < 7) return@forEach
                val score = decodeProb(row[2])
                if (score < threshold) return@forEach
                val cls = row[1].roundToInt().coerceAtLeast(0)
                val x1 = row[3]
                val y1 = row[4]
                val x2 = row[5]
                val y2 = row[6]
                if (x2 <= x1 || y2 <= y1) return@forEach
                candidateB += DetectionBox(
                    x = x1,
                    y = y1,
                    w = x2 - x1,
                    h = y2 - y1,
                    label = cls,
                    score = score
                )
            }
        }

        return if (candidateB.size > candidateA.size) candidateB else candidateA
    }

    private fun parseYoloLikeOutput(matrix: Array<FloatArray>, threshold: Float): List<DetectionBox> {
        val rows = matrix.size
        val cols = matrix.firstOrNull()?.size ?: return emptyList()
        if (rows < 5 || cols < 5) return emptyList()
        val channelFirst = rows < cols
        return if (channelFirst) {
            val noObj = parseChannelFirstYolo(matrix, threshold, hasObjectness = false)
            val withObj = parseChannelFirstYolo(matrix, threshold, hasObjectness = true)
            pickBest(noObj, withObj)
        } else {
            val noObj = parseRowFirstYolo(matrix, threshold, hasObjectness = false)
            val withObj = parseRowFirstYolo(matrix, threshold, hasObjectness = true)
            pickBest(noObj, withObj)
        }
    }

    private fun parseChannelFirstYolo(
        matrix: Array<FloatArray>,
        threshold: Float,
        hasObjectness: Boolean
    ): List<DetectionBox> {
        val channels = matrix.size
        val anchors = matrix[0].size
        val classStart = if (hasObjectness) 5 else 4
        val classes = channels - classStart
        if (classes <= 0) return emptyList()
        if (hasObjectness && channels < 6) return emptyList()

        val out = ArrayList<DetectionBox>(anchors.coerceAtMost(1024))
        for (i in 0 until anchors) {
            val cx = matrix[0][i]
            val cy = matrix[1][i]
            val w = matrix[2][i]
            val h = matrix[3][i]
            if (w <= 0f || h <= 0f) continue
            val obj = if (hasObjectness) decodeProb(matrix[4][i]) else 1f

            var bestScore = 0f
            var bestClass = -1
            for (c in 0 until classes) {
                val clsScore = decodeProb(matrix[classStart + c][i])
                val conf = if (hasObjectness) obj * clsScore else clsScore
                if (conf > bestScore) {
                    bestScore = conf
                    bestClass = c
                }
            }
            if (bestClass >= 0 && bestScore >= threshold) {
                out += DetectionBox(
                    x = cx - w * 0.5f,
                    y = cy - h * 0.5f,
                    w = w,
                    h = h,
                    label = bestClass,
                    score = bestScore
                )
            }
        }
        return out
    }

    private fun parseRowFirstYolo(
        matrix: Array<FloatArray>,
        threshold: Float,
        hasObjectness: Boolean
    ): List<DetectionBox> {
        val channels = matrix[0].size
        val classStart = if (hasObjectness) 5 else 4
        val classes = channels - classStart
        if (classes <= 0) return emptyList()
        if (hasObjectness && channels < 6) return emptyList()

        val out = ArrayList<DetectionBox>(matrix.size.coerceAtMost(1024))
        matrix.forEach { row ->
            if (row.size < classStart + 1) return@forEach
            val cx = row[0]
            val cy = row[1]
            val w = row[2]
            val h = row[3]
            if (w <= 0f || h <= 0f) return@forEach
            val obj = if (hasObjectness) decodeProb(row[4]) else 1f

            var bestScore = 0f
            var bestClass = -1
            for (c in 0 until classes) {
                val clsScore = decodeProb(row[classStart + c])
                val conf = if (hasObjectness) obj * clsScore else clsScore
                if (conf > bestScore) {
                    bestScore = conf
                    bestClass = c
                }
            }
            if (bestClass >= 0 && bestScore >= threshold) {
                out += DetectionBox(
                    x = cx - w * 0.5f,
                    y = cy - h * 0.5f,
                    w = w,
                    h = h,
                    label = bestClass,
                    score = bestScore
                )
            }
        }
        return out
    }

    private fun pickBest(a: List<DetectionBox>, b: List<DetectionBox>): List<DetectionBox> {
        if (a.isNotEmpty() && b.isNotEmpty()) {
            val aLarge = a.size > 450
            val bLarge = b.size > 450
            if (aLarge xor bLarge) {
                return if (aLarge) b else a
            }
            val aPreferred = a.size in 1..320
            val bPreferred = b.size in 1..320
            if (aPreferred xor bPreferred) {
                return if (aPreferred) a else b
            }
        }
        return when {
            a.isEmpty() -> b
            b.isEmpty() -> a
            b.size > a.size -> b
            a.size > b.size -> a
            else -> {
                val topA = a.maxOf { it.score }
                val topB = b.maxOf { it.score }
                if (topB > topA) b else a
            }
        }
    }

    private fun decodeProb(v: Float): Float {
        if (v in 0f..1f) return v
        return when (outputType) {
            ai.onnxruntime.OnnxJavaType.UINT8 -> (v / 255f).coerceIn(0f, 1f)
            ai.onnxruntime.OnnxJavaType.INT8 -> ((v + 128f) / 255f).coerceIn(0f, 1f)
            else -> {
                val clamped = v.coerceIn(-20f, 20f)
                (1.0 / (1.0 + exp((-clamped).toDouble()))).toFloat()
            }
        }
    }

    private fun scaleAndClipBoxes(
        boxes: List<DetectionBox>,
        bitmapW: Int,
        bitmapH: Int,
        inputW: Int,
        inputH: Int
    ): List<DetectionBox> {
        if (boxes.isEmpty()) return emptyList()
        val maxCoord = boxes.maxOf { box ->
            maxOf(maxOf(box.x + box.w, box.y + box.h), maxOf(box.w, box.h))
        }
        val normalized = maxCoord <= 2.5f
        val sx = if (normalized) bitmapW.toFloat() else bitmapW / inputW.toFloat()
        val sy = if (normalized) bitmapH.toFloat() else bitmapH / inputH.toFloat()
        val maxX = bitmapW.toFloat()
        val maxY = bitmapH.toFloat()

        val out = ArrayList<DetectionBox>(boxes.size)
        boxes.forEach { box ->
            val x = box.x * sx
            val y = box.y * sy
            val w = box.w * sx
            val h = box.h * sy
            val left = x.coerceIn(0f, maxX)
            val top = y.coerceIn(0f, maxY)
            val right = (x + w).coerceIn(0f, maxX)
            val bottom = (y + h).coerceIn(0f, maxY)
            val clippedW = (right - left).coerceAtLeast(0f)
            val clippedH = (bottom - top).coerceAtLeast(0f)
            if (clippedW < 1f || clippedH < 1f) return@forEach
            out += DetectionBox(
                x = left,
                y = top,
                w = clippedW,
                h = clippedH,
                label = box.label,
                score = box.score
            )
        }
        return out
    }

    private fun filterCandidates(
        boxes: List<DetectionBox>,
        bitmapW: Int,
        bitmapH: Int,
        confThreshold: Float
    ): List<DetectionBox> {
        if (boxes.isEmpty()) return emptyList()
        val frameArea = (bitmapW * bitmapH).coerceAtLeast(1).toFloat()
        val quantizedOutput = outputType == ai.onnxruntime.OnnxJavaType.UINT8 || outputType == ai.onnxruntime.OnnxJavaType.INT8
        val minConf = if (quantizedOutput) {
            confThreshold.coerceIn(0f, 1f).coerceAtLeast(0.38f)
        } else {
            confThreshold.coerceIn(0f, 1f).coerceAtLeast(0.10f)
        }
        val cleaned = boxes.asSequence()
            .filter { it.score >= minConf }
            .filter { it.w >= 3f && it.h >= 3f }
            .filter {
                val areaRatio = (it.w * it.h) / frameArea
                areaRatio in 0.00008f..0.82f
            }
            .filter {
                val ratio = maxOf(it.w / it.h, it.h / it.w)
                ratio <= 9.5f
            }
            .toList()

        if (cleaned.isEmpty()) return emptyList()
        var refined = cleaned
        if (cleaned.size > 320) {
            val boostThreshold = when {
                cleaned.size > 1200 -> 0.82f
                cleaned.size > 700 -> 0.76f
                cleaned.size > 450 -> 0.70f
                else -> 0.62f
            }
            val boosted = cleaned.filter { it.score >= maxOf(minConf, boostThreshold) }
            if (boosted.isNotEmpty()) refined = boosted
        }

        val perClassLimit = when {
            refined.size > 600 -> 6
            refined.size > 320 -> 8
            else -> 12
        }
        val classCapped = refined
            .groupBy { it.label }
            .values
            .flatMap { perClass ->
                perClass.sortedByDescending { it.score }.take(perClassLimit)
            }

        if (classCapped.size <= 320) return classCapped
        val preNmsLimit = when {
            classCapped.size > 1600 -> 220
            classCapped.size > 900 -> 260
            classCapped.size > 500 -> 300
            else -> 380
        }
        return classCapped
            .sortedByDescending { it.score }
            .take(preNmsLimit)
    }

    private fun capDetections(boxes: List<DetectionBox>, limit: Int): List<DetectionBox> {
        if (boxes.size <= limit) return boxes
        return boxes.sortedByDescending { it.score }.take(limit)
    }

    private data class LumaStats(val mean: Float, val stdDev: Float)

    private fun sampleLumaStats(pixels: IntArray, width: Int, height: Int): LumaStats {
        val area = (width * height).coerceAtLeast(1)
        val step = (area / 4096).coerceAtLeast(1)
        var count = 0
        var sum = 0.0
        var sumSq = 0.0
        var i = 0
        while (i < area) {
            val c = pixels[i]
            val r = (c shr 16) and 0xFF
            val g = (c shr 8) and 0xFF
            val b = c and 0xFF
            val y = (0.299 * r + 0.587 * g + 0.114 * b) / 255.0
            sum += y
            sumSq += y * y
            count++
            i += step
        }
        if (count <= 0) return LumaStats(mean = 0f, stdDev = 0f)
        val mean = (sum / count).toFloat()
        val variance = ((sumSq / count) - mean * mean).coerceAtLeast(0.0)
        return LumaStats(mean = mean, stdDev = sqrt(variance).toFloat())
    }

    private fun suppressLowTextureFalsePositives(
        boxes: List<DetectionBox>,
        luma: LumaStats,
        bitmapW: Int,
        bitmapH: Int
    ): List<DetectionBox> {
        if (boxes.isEmpty()) return boxes
        val veryFlat = luma.stdDev < 0.035f && (luma.mean > 0.93f || luma.mean < 0.07f)
        if (!veryFlat) return boxes

        val frameArea = (bitmapW * bitmapH).coerceAtLeast(1).toFloat()
        val strict = boxes.filter { box ->
            val areaRatio = (box.w * box.h) / frameArea
            box.score >= 0.92f && areaRatio >= 0.01f
        }
        return strict
    }

    private fun applyNms(
        boxes: List<DetectionBox>,
        nmsThreshold: Float,
        classAgnostic: Boolean = false
    ): List<DetectionBox> {
        if (boxes.isEmpty()) return emptyList()
        val sorted = boxes.sortedByDescending { it.score }.toMutableList()
        val kept = mutableListOf<DetectionBox>()
        while (sorted.isNotEmpty()) {
            val best = sorted.removeAt(0)
            kept += best
            val iter = sorted.iterator()
            while (iter.hasNext()) {
                val cur = iter.next()
                if (!classAgnostic && cur.label != best.label) continue
                val iou = calcIou(best, cur)
                if (iou >= nmsThreshold) {
                    iter.remove()
                }
            }
        }
        return kept
    }

    private fun calcIou(a: DetectionBox, b: DetectionBox): Float {
        val ax2 = a.x + a.w
        val ay2 = a.y + a.h
        val bx2 = b.x + b.w
        val by2 = b.y + b.h
        val ix1 = maxOf(a.x, b.x)
        val iy1 = maxOf(a.y, b.y)
        val ix2 = minOf(ax2, bx2)
        val iy2 = minOf(ay2, by2)
        val iw = (ix2 - ix1).coerceAtLeast(0f)
        val ih = (iy2 - iy1).coerceAtLeast(0f)
        if (iw <= 0f || ih <= 0f) return 0f
        val inter = iw * ih
        val union = a.w * a.h + b.w * b.h - inter
        return if (union <= 0f) 0f else inter / union
    }
}

