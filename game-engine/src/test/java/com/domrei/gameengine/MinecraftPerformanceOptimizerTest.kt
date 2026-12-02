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
        )
        assertTrue(g1Flags.contains("-XX:+UseG1GC"))
        assertTrue(g1Flags.contains("-XX:MaxGCPauseMillis=50"))
        assertTrue(g1Flags.contains("-XX:+PerfDisableSharedMem"))
        assertTrue(g1Flags.contains("-XX:G1HeapRegionSize=16M"))
        assertTrue(g1Flags.contains("-XX:+DisableExplicitGC"))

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

            val zinkSo = File(tempRoot, "renderers/opengles3_desktopgl_zink_kopper/arm64-v8a/libglxshim.so").apply {
                parentFile?.mkdirs()
                writeBytes(byteArrayOf(1, 2, 3))
            }
            val zinkEnv = rendererManager.buildRendererEnvironment(
                type = RendererType.KOPPER_ZINK,
                nativeLibFile = zinkSo,
                unlockVsync = true,
            )
            assertEquals("true", zinkEnv["mesa_glthread"])
            assertEquals("1", zinkEnv["MESA_NO_ERROR"])
            assertEquals("0", zinkEnv["vblank_mode"])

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
                type = RendererType.KOPPER_ZINK,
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
                requestMaxRefreshRate = true,
                surfaceVsync = false,
                sustainedPerformanceMode = true,
            )
            val spec = engine.buildLaunchSpecFromJson(request, baseJson, null, runtime, renderer)
            assertEquals("0", spec.environment["DOMREI_SURFACE_VSYNC"])
            assertEquals("0", spec.environment["vblank_mode"])
            assertEquals("0", spec.environment["LIBGL_VSYNC"])
            assertTrue(spec.jvmArguments.contains("-Ddomrei.surfaceVsync=false"))
            assertTrue(spec.jvmArguments.contains("-XX:+PerfDisableSharedMem"))
            assertTrue(spec.jvmArguments.contains("-XX:MaxGCPauseMillis=50"))

            val roundTrip = DomreiJvmService.deserializeLaunchSpec(DomreiJvmService.serializeLaunchSpec(spec))
            assertTrue(roundTrip.requestMaxRefreshRate)
            assertFalse(roundTrip.surfaceVsync)
            assertTrue(roundTrip.sustainedPerformanceMode)
        } finally {
            tempRoot.deleteRecursively()
        }
    }
}
