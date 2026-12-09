package com.domrei.gameengine

import com.domrei.gameengine.log.EngineLogManager
import com.domrei.gameengine.renderer.PreparedRenderer
import com.domrei.gameengine.renderer.RendererManager
import com.domrei.gameengine.renderer.RendererType
import com.domrei.gameengine.runtime.DomreiJliRunner
import com.domrei.gameengine.runtime.DomreiJvmService
import com.domrei.gameengine.runtime.InstalledJavaRuntime
import com.domrei.gameengine.runtime.JavaRuntimeVersion
import com.domrei.gameengine.runtime.JdkManager
import com.domrei.gameengine.runtime.RuntimeAbi
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class HyperOsDisplayOptimizerTest {

    @Test
    fun `selectBestRefreshRateMode preserves active physical resolution on multi-resolution HyperOS panels`() {
        val fhd60 = DisplayModeSpec(modeId = 1, physicalWidth = 1080, physicalHeight = 2400, refreshRate = 60f)
        val fhd120 = DisplayModeSpec(modeId = 2, physicalWidth = 1080, physicalHeight = 2400, refreshRate = 120f)
        val wqhd60 = DisplayModeSpec(modeId = 3, physicalWidth = 1440, physicalHeight = 3200, refreshRate = 60f)
        val wqhd120 = DisplayModeSpec(modeId = 4, physicalWidth = 1440, physicalHeight = 3200, refreshRate = 120f)
        val fhd144 = DisplayModeSpec(modeId = 5, physicalWidth = 1080, physicalHeight = 2400, refreshRate = 144f)

        val allModes = listOf(fhd60, fhd120, wqhd60, wqhd120, fhd144)

        // When user's active panel resolution is WQHD+ (1440x3200 @ 60Hz), pick 1440x3200 @ 120Hz instead of 1080p @ 144Hz
        val selectedForWqhd = HyperOsDisplayOptimizer.selectBestRefreshRateMode(allModes, wqhd60)
        assertEquals(wqhd120, selectedForWqhd)

        // When already at max refresh rate for active resolution, keep the active mode
        val selectedAlreadyMax = HyperOsDisplayOptimizer.selectBestRefreshRateMode(allModes, wqhd120)
        assertEquals(wqhd120, selectedAlreadyMax)

        // When active resolution is FHD+, pick 144Hz FHD+
        val selectedForFhd = HyperOsDisplayOptimizer.selectBestRefreshRateMode(allModes, fhd60)
        assertEquals(fhd144, selectedForFhd)

        // A 60 FPS-capped game should stay on a 60Hz mode instead of forcing 144Hz.
        val selectedForCap60 = HyperOsDisplayOptimizer.selectBestRefreshRateMode(allModes, fhd60, targetFps = 60)
        assertEquals(fhd60, selectedForCap60)
        val selectedForCap120 = HyperOsDisplayOptimizer.selectBestRefreshRateMode(allModes, fhd60, targetFps = 120)
        assertEquals(fhd120, selectedForCap120)
    }

    @Test
    fun `computeTargetFrameDurationNanos and computeScaledResolution handle HyperOS VRR and freeform bounds`() {
        assertEquals(8_333_333L, HyperOsDisplayOptimizer.computeTargetFrameDurationNanos(120f))
        assertEquals(6_944_444L, HyperOsDisplayOptimizer.computeTargetFrameDurationNanos(144f))
        assertEquals(16_666_666L, HyperOsDisplayOptimizer.computeTargetFrameDurationNanos(0f))
        assertEquals(3_333_333L, HyperOsDisplayOptimizer.computeAdpfTargetDurationNanos(60f, surfaceVsync = false))
        assertEquals(8_333_333L, HyperOsDisplayOptimizer.computeAdpfTargetDurationNanos(120f, surfaceVsync = true))

        // SurfaceFlinger must be told the renderer's real cap, not always the panel's peak rate.
        assertEquals(60f, HyperOsDisplayOptimizer.computeSurfaceFrameRateHint(120f, surfaceVsync = false, targetFps = 60))
        assertEquals(60f, HyperOsDisplayOptimizer.computeSurfaceFrameRateHint(120f, surfaceVsync = true, targetFps = 60))
        assertEquals(60f, HyperOsDisplayOptimizer.computeSurfaceFrameRateHint(60f, surfaceVsync = false, targetFps = 144))
        assertEquals(0f, HyperOsDisplayOptimizer.computeSurfaceFrameRateHint(0f, surfaceVsync = false, targetFps = 60))

        // Fullscreen landscape scaling preserves aspect ratio
        assertEquals(
            1800 to 810,
            HyperOsDisplayOptimizer.computeScaledResolution(2400, 1080, resolutionScale = 75, enforceLandscapeFloor = true),
        )
        // Freeform / floating window can be narrower than 1280 without forcing landscape floor
        assertEquals(
            600 to 800,
            HyperOsDisplayOptimizer.computeScaledResolution(800, 1067, resolutionScale = 75, enforceLandscapeFloor = false),
        )
        // Enforces minimum 320x180 floor
        assertEquals(
            320 to 180,
            HyperOsDisplayOptimizer.computeScaledResolution(400, 300, resolutionScale = 25, enforceLandscapeFloor = false),
        )
    }

    @Test
    fun `isHyperOsOrMiui detects HyperOS 3 properties and Xiaomi sub-brands`() {
        assertTrue(HyperOsDisplayOptimizer.isHyperOsOrMiui("Google", "pixel", hyperOsVersion = "OS3.0.1.0.WNACNXM", miuiVersionName = null))
        assertTrue(HyperOsDisplayOptimizer.isHyperOsOrMiui("Xiaomi", "Xiaomi", hyperOsVersion = null, miuiVersionName = null))
        assertTrue(HyperOsDisplayOptimizer.isHyperOsOrMiui("Xiaomi", "POCO", hyperOsVersion = null, miuiVersionName = null))
        assertFalse(HyperOsDisplayOptimizer.isHyperOsOrMiui("Google", "Pixel", hyperOsVersion = null, miuiVersionName = null))
    }

    @Test
    fun `resolutionScale round-trips in DomreiJvmService and DCL covers versioned shared libs`() {
        val tempRoot = Files.createTempDirectory("domrei_hyperos_test").toFile()
        try {
            val jdkManager = JdkManager(File(tempRoot, "runtimes"))
            val rendererManager = RendererManager(File(tempRoot, "renderers"))
            val engine = DomreiGameEngine(jdkManager, rendererManager, EngineLogManager(File(tempRoot, "logs")))

            val versionedSo = File(tempRoot, "renderers/libGL.so.1").apply {
                parentFile?.mkdirs()
                writeBytes(byteArrayOf(1, 2, 3))
                setWritable(true, false)
            }
            DomreiJliRunner.enforceReadOnlyExecutablePermissions(tempRoot)
            assertFalse("Versioned .so.1 must be non-writable for Android 14-16 DCL", versionedSo.canWrite())
            assertTrue(versionedSo.canExecute())

            val fakeJava = File(tempRoot, "runtimes/jre-21/bin/java").apply {
                parentFile?.mkdirs()
                writeText("#!/bin/sh")
                setExecutable(true)
            }
            val fakeJvm = File(tempRoot, "runtimes/jre-21/lib/server/libjvm.so").apply {
                parentFile?.mkdirs()
                writeBytes(byteArrayOf(1))
            }
            val runtime = InstalledJavaRuntime(
                version = JavaRuntimeVersion.JRE_21,
                abi = RuntimeAbi.ARM64,
                homeDir = File(tempRoot, "runtimes/jre-21"),
                execHomeDir = File(tempRoot, "runtimes/jre-21"),
                javaExecutable = fakeJava,
                libJliSo = null,
                libJvmSo = fakeJvm,
                libraryDirs = listOf(fakeJvm.parentFile!!),
                releaseVersionTag = "2",
            )
            val rendererSo = File(tempRoot, "renderers/opengles3_ltw/arm64-v8a/libltw.so").apply {
                parentFile?.mkdirs()
                writeBytes(byteArrayOf(1, 2))
            }
            val renderer = PreparedRenderer(
                type = RendererType.LTW,
                nativeLibFile = rendererSo,
                nativeLibDir = rendererSo.parentFile!!,
                configFile = null,
                environmentVars = emptyMap(),
                jvmSystemProperties = emptyMap(),
            )
            val baseJson = JSONObject("""{"id":"1.21.4","mainClass":"net.minecraft.client.main.Main","assetIndex":{"id":"19"},"libraries":[]}""")
            val request = GameLaunchRequest(
                instanceName = "HyperOS3Test",
                minecraftVersion = "1.21.4",
                minecraftRootDir = File(tempRoot, "mc"),
                instanceGameDir = File(tempRoot, "mc/gamedir"),
                windowWidth = 1800,
                windowHeight = 810,
                resolutionScale = 75,
                useSystemVulkanDriver = true,
            )
            val spec = engine.buildLaunchSpecFromJson(request, baseJson, null, runtime, renderer)
            assertEquals(75, spec.resolutionScale)

            val roundTrip = DomreiJvmService.deserializeLaunchSpec(DomreiJvmService.serializeLaunchSpec(spec))
            assertNotNull(roundTrip)
            assertEquals(75, roundTrip.resolutionScale)
            assertTrue(roundTrip.useSystemVulkanDriver)
        } finally {
            tempRoot.deleteRecursively()
        }
    }
}
