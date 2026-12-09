package com.domrei.gameengine

import com.domrei.gameengine.log.EngineLogManager
import com.domrei.gameengine.renderer.PreparedRenderer
import com.domrei.gameengine.renderer.RendererManager
import com.domrei.gameengine.renderer.RendererType
import com.domrei.gameengine.runtime.DomreiJvmService
import com.domrei.gameengine.runtime.InstalledJavaRuntime
import com.domrei.gameengine.runtime.JavaRuntimeVersion
import com.domrei.gameengine.runtime.JdkManager
import com.domrei.gameengine.runtime.RuntimeAbi
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class MinecraftPerformanceOptimizerTest {

    @Test
    fun `buildOptimizedJvmFlags produces tuned low-pause G1GC and handles ZGC across JRE versions`() {
        val g1Flags = MinecraftPerformanceOptimizer.buildOptimizedJvmFlags(
            runtime = JavaRuntimeVersion.JRE_21,
            maxMemoryMb = 4096,
            gcMode = JvmGcMode.G1_TUNED,
            processorCount = 8,
        )
        assertTrue(g1Flags.contains("-XX:+UseG1GC"))
        assertTrue(g1Flags.contains("-XX:MaxGCPauseMillis=20"))
        assertTrue(g1Flags.contains("-XX:G1NewSizePercent=10"))
        assertTrue(g1Flags.contains("-XX:G1MaxNewSizePercent=30"))
        assertTrue(g1Flags.contains("-XX:InitiatingHeapOccupancyPercent=45"))
        assertTrue(g1Flags.contains("-XX:ParallelGCThreads=4"))
        assertTrue(g1Flags.contains("-XX:ConcGCThreads=2"))
        assertTrue(g1Flags.contains("-XX:ActiveProcessorCount=8"))
        assertTrue(g1Flags.contains("-XX:+AlwaysPreTouch"))
        assertTrue(g1Flags.contains("-XX:+PerfDisableSharedMem"))
        assertTrue(g1Flags.contains("-XX:G1HeapRegionSize=16M"))
        assertTrue(g1Flags.contains("-XX:+DisableExplicitGC"))
        assertFalse(g1Flags.contains("-XX:+UseStringDeduplication"))
        assertTrue(g1Flags.contains("-XX:+TieredCompilation"))
        assertTrue(g1Flags.contains("-XX:ReservedCodeCacheSize=256M"))
        assertTrue(g1Flags.contains("-Djdk.nio.maxCachedBufferSize=262144"))
        assertTrue(g1Flags.contains("-Dio.netty.recycler.maxCapacityPerThread=1024"))
        assertTrue(g1Flags.contains("-Dorg.lwjgl.util.NoChecks=true"))

        // JRE 8 skips TieredCompilation while preserving GC tuning
        val jre8Overridden = MinecraftPerformanceOptimizer.buildOptimizedJvmFlags(
            runtime = JavaRuntimeVersion.JRE_8,
            maxMemoryMb = 2048,
            gcMode = JvmGcMode.G1_TUNED,
            extraArgs = listOf("-XX:ReservedCodeCacheSize=128M", "-XX:ActiveProcessorCount=4"),
            processorCount = 8,
        )
        assertFalse(jre8Overridden.contains("-XX:+TieredCompilation"))
        assertFalse(jre8Overridden.contains("-XX:+UseStringDeduplication"))
        assertFalse(jre8Overridden.contains("-XX:ReservedCodeCacheSize=256M"))
        assertFalse(jre8Overridden.contains("-XX:ActiveProcessorCount=8"))

        val zgc21 = MinecraftPerformanceOptimizer.buildOptimizedJvmFlags(
            runtime = JavaRuntimeVersion.JRE_21,
            maxMemoryMb = 4096,
            gcMode = JvmGcMode.ZGC,
        )
        assertTrue(zgc21.contains("-XX:+UseZGC"))
        assertTrue(zgc21.contains("-XX:+ZGenerational"))
        assertFalse(zgc21.contains("-XX:+UseG1GC"))

        // ZGenerational was removed in JDK 24/25; omit it on JRE 25
        val zgc25 = MinecraftPerformanceOptimizer.buildOptimizedJvmFlags(
            runtime = JavaRuntimeVersion.JRE_25,
            maxMemoryMb = 4096,
            gcMode = JvmGcMode.ZGC,
        )
        assertTrue(zgc25.contains("-XX:+UseZGC"))
        assertFalse(zgc25.contains("-XX:+ZGenerational"))

        // JRE 8 safely falls back from ZGC/Shenandoah to G1GC
        val jre8Fallback = MinecraftPerformanceOptimizer.buildOptimizedJvmFlags(
            runtime = JavaRuntimeVersion.JRE_8,
            maxMemoryMb = 1024,
            gcMode = JvmGcMode.ZGC,
        )
        assertTrue(jre8Fallback.contains("-XX:+UseG1GC"))
        assertTrue(jre8Fallback.contains("-XX:G1HeapRegionSize=4M"))
    }

    @Test
    fun `launch spec and Mesa renderer environments unlock VSync and enable glthread optimizations`() {
        val tempRoot = Files.createTempDirectory("domrei_perf_spec_test").toFile()
        try {
            val jdkManager = JdkManager(File(tempRoot, "runtimes"))
            val rendererManager = RendererManager(File(tempRoot, "renderers"))
            val engine = DomreiGameEngine(jdkManager, rendererManager, EngineLogManager(File(tempRoot, "logs")))

            val zinkSo = File(tempRoot, "renderers/vulkan_zink/arm64-v8a/libEGL_mesa.so").apply {
                parentFile?.mkdirs()
                writeBytes(byteArrayOf(1, 2, 3))
            }
            val zinkEnv = rendererManager.buildRendererEnvironment(
                type = RendererType.ZINK,
                nativeLibFile = zinkSo,
                forceVsync = false,
            )
            assertEquals("zink", zinkEnv["MESA_LOADER_DRIVER_OVERRIDE"])
            assertEquals("1", zinkEnv["MESA_NO_ERROR"])
            assertEquals("0", zinkEnv["vblank_mode"])
            assertEquals("true", zinkEnv["mesa_glthread"])
            assertEquals("1", zinkEnv["MESA_ANDROID_NO_KMS_SWRAST"])
            assertEquals("false", zinkEnv["MESA_SHADER_CACHE_DISABLE"])
            assertEquals(zinkEnv["MESA_GLSL_CACHE_DIR"], zinkEnv["MESA_SHADER_CACHE_DIR"])

            val kopperPluginHints = MinecraftPerformanceOptimizer.buildGpuVendorEnvironment(
                vendor = GpuVendor.ADRENO,
                rendererType = RendererType.CUSTOM_PLUGIN,
                forceVsync = false,
                rendererId = "zink_kopper",
            )
            assertEquals("true", kopperPluginHints["mesa_glthread"])
            assertEquals("false", kopperPluginHints["MESA_SHADER_CACHE_DISABLE"])
            assertEquals("0", kopperPluginHints["vblank_mode"])

            val mobileGluesHints = MinecraftPerformanceOptimizer.buildGpuVendorEnvironment(
                vendor = GpuVendor.ADRENO,
                rendererType = RendererType.CUSTOM_PLUGIN,
                forceVsync = false,
                rendererId = "mobileglues",
            )
            assertEquals("1", mobileGluesHints["LIBGL_NOERROR"])
            assertEquals("1", mobileGluesHints["MESA_NO_ERROR"])

            val kryptonHints = MinecraftPerformanceOptimizer.buildGpuVendorEnvironment(
                vendor = GpuVendor.ADRENO,
                rendererType = RendererType.CUSTOM_PLUGIN,
                forceVsync = false,
                rendererId = "ng_gl4es",
            )
            assertEquals("1", kryptonHints["LIBGL_USE_MC_COLOR"])
            assertEquals("1", kryptonHints["LIBGL_NOERROR"])

            assertTrue(
                MinecraftPerformanceOptimizer.shouldEnableAdrenoUbwcWorkaround(
                    manufacturer = "samsung",
                    socOrBoard = "SM8650",
                    oneUiVersion = "60100",
                )
            )
            assertFalse(
                MinecraftPerformanceOptimizer.shouldEnableAdrenoUbwcWorkaround(
                    manufacturer = "xiaomi",
                    socOrBoard = "SM8650",
                    oneUiVersion = "",
                )
            )
            val ubwcZink = MinecraftPerformanceOptimizer.buildGpuVendorEnvironment(
                vendor = GpuVendor.ADRENO,
                rendererType = RendererType.ZINK,
                forceVsync = false,
                enableAdrenoUbwcWorkaround = true,
            )
            assertEquals("enable_tp_ubwc_flag_hint=1", ubwcZink["FD_DEV_FEATURES"])

            val gl4esSo = File(tempRoot, "renderers/opengles2/arm64-v8a/libgl4es_114.so").apply {
                parentFile?.mkdirs()
                writeBytes(byteArrayOf(1, 2, 3))
            }
            val gl4esEnv = rendererManager.buildRendererEnvironment(
                type = RendererType.GL4ES,
                nativeLibFile = gl4esSo,
                forceVsync = false,
            )
            assertEquals("1", gl4esEnv["LIBGL_FASTMATH"])
            assertEquals("1", gl4esEnv["LIBGL_RECYCLEFBO"])
            assertEquals("0", gl4esEnv["LIBGL_VSYNC"])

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
            val renderer = PreparedRenderer(
                type = RendererType.ZINK,
                nativeLibFile = zinkSo,
                nativeLibDir = zinkSo.parentFile!!,
                configFile = null,
                environmentVars = zinkEnv,
                jvmSystemProperties = emptyMap(),
            )
            val baseJson = JSONObject("""{"id":"1.21.4","mainClass":"net.minecraft.client.main.Main","assetIndex":{"id":"19"},"libraries":[]}""")
            val request = GameLaunchRequest(
                instanceName = "PerfTest",
                minecraftVersion = "1.21.4",
                minecraftRootDir = File(tempRoot, "mc"),
                instanceGameDir = File(tempRoot, "mc/gamedir"),
                ignoreNotch = false,
                useAngle = false,
                surfaceVsync = false,
                sustainedPerformanceMode = true,
            )
            val spec = engine.buildLaunchSpecFromJson(request, baseJson, null, runtime, renderer)
            assertEquals("0", spec.environment["DOMREI_SURFACE_VSYNC"])
            assertEquals("0", spec.environment["vblank_mode"])
            assertEquals("0", spec.environment["LIBGL_VSYNC"])
            assertEquals("opensl", spec.environment["ALSOFT_DRIVERS"])
            assertEquals("0", spec.environment["POJAV_BIG_CORE_AFFINITY"])
            assertEquals("0", spec.environment["DOMREI_BIG_CORE_AFFINITY"])
            assertTrue(spec.jvmArguments.contains("-Ddomrei.surfaceVsync=false"))
            assertTrue(spec.jvmArguments.contains("-Dloader.disable_forked_guis=true"))
            assertTrue(spec.jvmArguments.contains("-Dfml.ignoreInvalidMinecraftCertificates=true"))
            assertTrue(spec.jvmArguments.contains("-Dfml.ignorePatchDiscrepancies=true"))
            assertTrue(spec.jvmArguments.any { it.startsWith("-Dcpu.name=") })
            assertTrue(spec.jvmArguments.contains("-XX:+PerfDisableSharedMem"))
            assertTrue(spec.jvmArguments.contains("-XX:MaxGCPauseMillis=20"))
            assertTrue(spec.jvmArguments.contains("-XX:+AlwaysPreTouch"))
            assertEquals(260, spec.targetFps)

            val roundTrip = DomreiJvmService.deserializeLaunchSpec(DomreiJvmService.serializeLaunchSpec(spec))
            assertFalse(roundTrip.ignoreNotch)
            assertFalse(roundTrip.useAngle)
            assertFalse(roundTrip.surfaceVsync)
            assertTrue(roundTrip.sustainedPerformanceMode)
            assertEquals(260, roundTrip.targetFps)
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun `detectGpuVendor identifies Snapdragon, MediaTek, Samsung Exynos, Pixel Tensor, and PowerVR`() {
        assertEquals(
            GpuVendor.ADRENO,
            MinecraftPerformanceOptimizer.detectGpuVendor(hardware = "qcom", socModel = "SM8650"),
        )
        assertEquals(
            GpuVendor.MALI,
            MinecraftPerformanceOptimizer.detectGpuVendor(hardware = "mt6989", socModel = "Dimensity 9300"),
        )
        assertEquals(
            GpuVendor.MALI,
            MinecraftPerformanceOptimizer.detectGpuVendor(hardware = "samsungexynos2400", board = "s5e9945"),
        )
        assertEquals(
            GpuVendor.MALI,
            MinecraftPerformanceOptimizer.detectGpuVendor(hardware = "zuma", socModel = "Tensor G3"),
        )
        assertEquals(
            GpuVendor.POWERVR,
            MinecraftPerformanceOptimizer.detectGpuVendor(hardware = "mt6765", rendererHint = "PowerVR Rogue GE8320"),
        )
    }

    @Test
    fun `applyOptimalMinecraftOptions seeds starter FPS defaults without overwriting player preferences`() {
        val tempRoot = Files.createTempDirectory("domrei_options_test").toFile()
        try {
            val optionsFile = File(tempRoot, "options.txt")
            // First launch with VSync disabled creates mobile defaults & unlocks VSync
            MinecraftPerformanceOptimizer.applyOptimalMinecraftOptions(tempRoot, vsyncEnabled = false)
            val createdLines = optionsFile.readLines().associate {
                val idx = it.indexOf(':')
                it.substring(0, idx) to it.substring(idx + 1)
            }
            assertEquals("260", createdLines["maxFps"])
            assertEquals("false", createdLines["entityShadows"])
            assertEquals("1", createdLines["particles"])
            assertEquals("2", createdLines["mipmapLevels"])
            assertEquals("8", createdLines["renderDistance"])
            assertEquals("6", createdLines["simulationDistance"])
            assertEquals("1", createdLines["biomeBlendRadius"])
            assertEquals("0.75", createdLines["entityDistanceScaling"])
            assertEquals("false", createdLines["enableVsync"])

            // Explicit player FPS caps are preserved instead of being forced back to unlimited.
            optionsFile.writeText("fov:90.0\nmaxFps:144\nentityShadows:true\nrenderDistance:12\nenableVsync:true\n")
            MinecraftPerformanceOptimizer.applyOptimalMinecraftOptions(tempRoot, vsyncEnabled = false)
            val updatedLines = optionsFile.readLines().associate {
                val idx = it.indexOf(':')
                it.substring(0, idx) to it.substring(idx + 1)
            }
            assertEquals("90.0", updatedLines["fov"])
            assertEquals("144", updatedLines["maxFps"])
            assertEquals("true", updatedLines["entityShadows"])
            assertEquals("12", updatedLines["renderDistance"])
            assertEquals("false", updatedLines["enableVsync"])
            assertEquals("2", updatedLines["mipmapLevels"])
            assertEquals("6", updatedLines["simulationDistance"])

            // Undo the temporary 60-FPS default from the previous build once, then preserve user caps.
            File(tempRoot, ".domrei_fps_policy_v2").writeText("2")
            optionsFile.writeText("maxFps:60\n")
            MinecraftPerformanceOptimizer.applyOptimalMinecraftOptions(tempRoot, vsyncEnabled = false)
            assertTrue(optionsFile.readText().contains("maxFps:260"))

            // Once the policy marker exists, a deliberate 60 FPS cap is respected.
            optionsFile.writeText("maxFps:60\n")
            MinecraftPerformanceOptimizer.applyOptimalMinecraftOptions(tempRoot, vsyncEnabled = false)
            assertTrue(optionsFile.readText().contains("maxFps:60"))

            // Verify legacy Forge splash is disabled while preserving extra properties
            val splashFile = File(tempRoot, "config/splash.properties").apply {
                parentFile?.mkdirs()
                writeText("background=0x000000\nenabled=true\nfont=0xFFFFFF\n")
            }
            MinecraftPerformanceOptimizer.disableLegacyForgeSplash(tempRoot)
            val splashText = splashFile.readText()
            assertTrue(splashText.contains("enabled=false"))
            assertTrue(splashText.contains("background=0x000000"))
        } finally {
            tempRoot.deleteRecursively()
        }
    }
}
