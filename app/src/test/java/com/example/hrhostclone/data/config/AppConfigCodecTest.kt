package com.example.hrhostclone.data.config

import com.example.hrhostclone.core.model.AppConfig
import com.example.hrhostclone.core.model.AppLanguage
import com.example.hrhostclone.core.model.InputBackend
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppConfigCodecTest {
    private val codec = AppConfigCodec()

    @Test
    fun defaults_roundTripWithLegacyFlatKeys() {
        val encoded = codec.encode(AppConfig())
        val decoded = codec.decode(encoded, coreCount = 8)

        assertEquals(AppConfig(), decoded)
        assertTrue(encoded.has("isUdp"))
        assertTrue(encoded.has("xKp"))
        assertTrue(encoded.has("hotkeys"))
        assertFalse(encoded.has("network"))
    }

    @Test
    fun legacyValues_areClampedAndNormalized() {
        val root = JSONObject()
            .put("udpPort", 0)
            .put("confidence", 2.0)
            .put("inferenceThreads", 999)
            .put("appLanguage", "zh-Hans")
            .put("inputBackend", "KmboxNet")
            .put("xSmooth", 5.0)

        val decoded = codec.decode(root, coreCount = 6)

        assertEquals(1, decoded.network.udpPort)
        assertEquals(1f, decoded.inference.confidence)
        assertEquals(6, decoded.inference.inferenceThreads)
        assertEquals(AppLanguage.SimplifiedChinese, decoded.appearance.language)
        assertEquals(InputBackend.KmboxNet, decoded.input.backend)
        assertEquals(0.98f, decoded.pd.x.smoothing)
    }

    @Test
    fun missingSelectedModel_preservesBaselineValue() {
        val baseline = AppConfig(
            inference = AppConfig().inference.copy(selectedModel = "existing.onnx"),
        )

        val decoded = codec.decode(JSONObject(), baseline, coreCount = 4)

        assertEquals("existing.onnx", decoded.inference.selectedModel)
    }
}
