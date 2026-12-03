package com.example.hrhostclone.architecture

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ArchitectureBoundaryTest {
    private val repositoryRoot: File = generateSequence(File(System.getProperty("user.dir") ?: error("user.dir missing"))) { it.parentFile }
        .first { File(it, "settings.gradle.kts").isFile }
    private val sourceRoot = File(repositoryRoot, "app/src/main/java/com/example/hrhostclone")

    @Test
    fun mainActivity_isOnlyTheAndroidEntryPoint() {
        val source = File(sourceRoot, "MainActivity.kt").readText()

        assertTrue(source.lineSequence().count() <= 25)
        assertTrue(source.contains("@AndroidEntryPoint"))
        assertTrue(source.contains("MainApp()"))
        listOf("ReceiverEngine", "OnnxEngine", "MakcuLinkRuntime", "KmboxNetRuntime").forEach { forbidden ->
            assertFalse("MainActivity must not reference $forbidden", source.contains(forbidden))
        }
    }

    @Test
    fun monitorUi_usesCoordinatorInsteadOfConcreteRuntimeObjects() {
        val source = File(sourceRoot, "ui/monitor/MonitorUi.kt").readText()

        listOf("RuntimeBridge", "ReceiverEngine", "TargetTracker", "InputBackendRuntime").forEach { forbidden ->
            assertFalse("Monitor UI must not reference $forbidden", source.contains(forbidden))
        }
        assertTrue(source.contains("VisionRuntimeEntryPoint"))
    }

    @Test
    fun wireProtocols_doNotDependOnCompose() {
        val protocolSources = listOf(
            File(sourceRoot, "device/makcu/MakcuButtonsParser.kt"),
            File(sourceRoot, "device/kmbox/KmboxProtocol.kt"),
        )
        protocolSources.forEach { source ->
            val text = source.readText()
            assertFalse(text.contains("androidx.compose"))
            assertFalse(text.contains("android.view"))
        }
    }
}
