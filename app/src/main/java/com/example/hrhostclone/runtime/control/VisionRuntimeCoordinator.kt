package com.example.hrhostclone.runtime.control

import android.graphics.Bitmap
import com.example.hrhostclone.core.legacy.ModelKind
import com.example.hrhostclone.core.legacy.ModelEntry
import com.example.hrhostclone.core.legacy.RuntimeAimbotConfig
import com.example.hrhostclone.device.makcu.InputBackendRuntime
import com.example.hrhostclone.runtime.inference.NcnnEngine
import com.example.hrhostclone.runtime.inference.OnnxEngine
import com.example.hrhostclone.runtime.stream.ReceiverEngine
import com.example.hrhostclone.core.legacy.StreamStats
import com.example.hrhostclone.runtime.tracking.DetectionBox
import com.example.hrhostclone.runtime.tracking.TargetTracker
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.StateFlow

data class InferenceRuntimeStatus(
    val modelKind: ModelKind,
    val executionProvider: String,
    val executionPath: String,
    val status: String,
    val inputResolution: String,
    val tensorSummary: String,
    val nativeModelName: String,
    val nativeInitialized: Boolean,
)

data class ModelLoadResult(
    val success: Boolean,
    val message: String,
)

@Singleton
class VisionRuntimeCoordinator @Inject constructor() {
    val inferenceLogs: StateFlow<List<String>> get() = OnnxEngine.runtimeLogs
    fun peekFrame(): ByteArray? = ReceiverEngine.peekFrame()

    fun startReceiver(port: Int, udp: Boolean) = ReceiverEngine.start(port, udp)

    fun stopReceiver() = ReceiverEngine.stop()

    fun receiverStats(): StreamStats = ReceiverEngine.snapshot()

    fun detect(bitmap: Bitmap): List<DetectionBox> {
        val detections = when (RuntimeBridge.selectedModelKind) {
            ModelKind.ONNX -> detectOnnx(bitmap)
            ModelKind.NCNN -> detectNcnn(bitmap)
            else -> if (OnnxEngine.isInitialized) detectOnnx(bitmap) else detectNcnn(bitmap)
        }
        if (detections.isNotEmpty()) InferenceRuntimeStats.markInferenceComplete()
        return detections
    }

    fun track(detections: List<DetectionBox>, width: Float, height: Float): List<DetectionBox> =
        TargetTracker.update(detections, width, height)

    fun currentButtonMask(): Int = InputBackendRuntime.currentButtonMask()

    fun pickAimbotConfig(buttonMask: Int): RuntimeAimbotConfig? = RuntimeBridge.pickAimbotConfig(buttonMask)

    fun sendMove(dx: Int, dy: Int) = RuntimeBridge.sendMove(dx, dy)

    fun updateAutoFire(enabled: Boolean, cfg: RuntimeAimbotConfig?) = RuntimeBridge.updateAutoFire(enabled, cfg)

    fun autoFireState(): String = RuntimeBridge.autoFireState()

    fun inferenceStatus(): InferenceRuntimeStatus = InferenceRuntimeStatus(
        modelKind = RuntimeBridge.selectedModelKind,
        executionProvider = OnnxEngine.activeExecutionProvider,
        executionPath = OnnxEngine.activeExecutionPath,
        status = OnnxEngine.lastStatus,
        inputResolution = OnnxEngine.modelInputResolutionLabel(),
        tensorSummary = OnnxEngine.modelTensorSummaryLabel(),
        nativeModelName = NcnnEngine.currentModelBase,
        nativeInitialized = NcnnEngine.isInitialized,
    )

    fun clearInferenceLogs() = OnnxEngine.clearRuntimeLogs()

    fun loadModel(entry: ModelEntry, threads: Int, enableNnapi: Boolean): ModelLoadResult = when {
        entry.kind == ModelKind.NCNN && entry.paramPath != null && entry.binPath != null -> {
            if (!NcnnEngine.isLoaded) {
                RuntimeBridge.selectedModelKind = ModelKind.FILE
                ModelLoadResult(false, "核心库未加载")
            } else {
                val loaded = NcnnEngine.safeInit(entry.paramPath, entry.binPath)
                RuntimeBridge.selectedModelKind = if (loaded) ModelKind.NCNN else ModelKind.FILE
                ModelLoadResult(loaded, if (loaded) "NCNN 模型加载成功" else "NCNN 模型加载失败")
            }
        }
        entry.kind == ModelKind.ONNX && !entry.filePath.isNullOrBlank() -> {
            val loaded = OnnxEngine.init(entry.filePath, threads, enableNnapi)
            RuntimeBridge.selectedModelKind = if (loaded) ModelKind.ONNX else ModelKind.FILE
            ModelLoadResult(loaded, if (loaded) "ONNX 模型加载成功" else "ONNX 模型加载失败: ${OnnxEngine.lastStatus}")
        }
        else -> {
            RuntimeBridge.selectedModelKind = ModelKind.FILE
            ModelLoadResult(false, "该文件不是可用模型")
        }
    }

    private fun detectOnnx(bitmap: Bitmap): List<DetectionBox> = if (OnnxEngine.isInitialized) {
        OnnxEngine.detect(bitmap, RuntimeBridge.confidence, RuntimeBridge.nms)
    } else {
        emptyList()
    }

    private fun detectNcnn(bitmap: Bitmap): List<DetectionBox> =
        if (NcnnEngine.isLoaded && NcnnEngine.isInitialized) {
            NcnnEngine.safeDetect(bitmap)?.map { item ->
                DetectionBox(item.x, item.y, item.w, item.h, item.label, item.prob)
            }.orEmpty()
        } else {
            emptyList()
        }
}

@EntryPoint
@InstallIn(SingletonComponent::class)
interface VisionRuntimeEntryPoint {
    fun coordinator(): VisionRuntimeCoordinator
}
