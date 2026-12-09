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
import kotlinx.coroutines.runBlocking
import org.apache.commons.compress.archivers.tar.TarArchiveEntry
import org.apache.commons.compress.archivers.tar.TarArchiveOutputStream
import org.json.JSONObject
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.tukaani.xz.LZMA2Options
import org.tukaani.xz.XZOutputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.file.Files
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

class DomreiGameEngineTest {

    @Test
    fun `selectRuntimeForMinecraft maps Minecraft versions to JRE 8, 17, 21, and 25`() {
        assertEquals(JavaRuntimeVersion.JRE_8, JdkManager.selectRuntimeForMinecraft("b1.7.3"))
        assertEquals(JavaRuntimeVersion.JRE_8, JdkManager.selectRuntimeForMinecraft("1.8.9"))
        assertEquals(JavaRuntimeVersion.JRE_8, JdkManager.selectRuntimeForMinecraft("1.16.5"))

        assertEquals(JavaRuntimeVersion.JRE_17, JdkManager.selectRuntimeForMinecraft("1.17.1"))
        assertEquals(JavaRuntimeVersion.JRE_17, JdkManager.selectRuntimeForMinecraft("1.18.2"))
        assertEquals(JavaRuntimeVersion.JRE_17, JdkManager.selectRuntimeForMinecraft("1.20.4"))

        assertEquals(JavaRuntimeVersion.JRE_21, JdkManager.selectRuntimeForMinecraft("1.20.5"))
        assertEquals(JavaRuntimeVersion.JRE_21, JdkManager.selectRuntimeForMinecraft("1.21.4"))
        assertEquals(JavaRuntimeVersion.JRE_21, JdkManager.selectRuntimeForMinecraft("24w33a"))

        assertEquals(JavaRuntimeVersion.JRE_25, JdkManager.selectRuntimeForMinecraft("26.1"))
        assertEquals(JavaRuntimeVersion.JRE_25, JdkManager.selectRuntimeForMinecraft("26w14a"))
        assertEquals(JavaRuntimeVersion.JRE_25, JdkManager.selectRuntimeForMinecraft("1.21.4", requiredJavaMajor = 25))
        assertEquals("Internal 8", JavaRuntimeVersion.JRE_8.displayName)
        assertEquals("Internal 17", JavaRuntimeVersion.JRE_17.displayName)
        assertEquals("Internal 21", JavaRuntimeVersion.JRE_21.displayName)
        assertEquals("Internal 25", JavaRuntimeVersion.JRE_25.displayName)
    }

    @Test
    fun `JdkManager builds valid Domrei-Runtimes archive URLs and extracts tar xz`() {
        val tempRoot = Files.createTempDirectory("domrei_jdk_test").toFile()
        try {
            val manager = JdkManager(externalRootDir = tempRoot, internalExecRootDir = tempRoot)
            assertEquals(
                "https://raw.githubusercontent.com/STMCGaming/Domrei-Runtimes/main/runtimes/jre-21/universal.tar.xz",
                manager.buildUniversalArchiveUrl(JavaRuntimeVersion.JRE_21)
            )
            assertEquals(
                "https://raw.githubusercontent.com/STMCGaming/Domrei-Runtimes/main/runtimes/jre-21/bin-arm64.tar.xz",
                manager.buildBinArchiveUrl(JavaRuntimeVersion.JRE_21, RuntimeAbi.ARM64)
            )

            // Create a synthetic .tar.xz archive containing bin/java and lib/server/libjvm.so
            val sampleArchive = File(tempRoot, "sample.tar.xz")
            FileOutputStream(sampleArchive).use { fos ->
                XZOutputStream(fos, LZMA2Options()).use { xzos ->
                    TarArchiveOutputStream(xzos).use { tarOut ->
                        val javaBytes = "#!/bin/sh\necho DomreiOpenJDK".toByteArray()
                        val javaEntry = TarArchiveEntry("bin/java").apply {
                            size = javaBytes.size.toLong()
                            mode = 0b111_101_101 // rwxr-xr-x
                        }
                        tarOut.putArchiveEntry(javaEntry)
                        tarOut.write(javaBytes)
                        tarOut.closeArchiveEntry()

                        val jvmBytes = byteArrayOf(0x7F, 'E'.code.toByte(), 'L'.code.toByte(), 'F'.code.toByte())
                        val jvmEntry = TarArchiveEntry("lib/server/libjvm.so").apply {
                            size = jvmBytes.size.toLong()
                            mode = 0b111_101_101
                        }
                        tarOut.putArchiveEntry(jvmEntry)
                        tarOut.write(jvmBytes)
                        tarOut.closeArchiveEntry()
                    }
                }
            }

            val extractDir = manager.getRuntimeStorageDir(JavaRuntimeVersion.JRE_21)
            manager.extractTarXzArchive(sampleArchive, extractDir)
            File(extractDir, ".domrei_runtime_version").writeText("2")

            val installed = manager.getInstalledRuntime(JavaRuntimeVersion.JRE_21, RuntimeAbi.ARM64)
            assertNotNull(installed)
            assertTrue(installed!!.javaExecutable.isFile)
            assertTrue(installed.javaExecutable.canExecute())
            assertNotNull(installed.libJvmSo)
            assertTrue(installed.libJvmSo!!.isFile)
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun `RendererManager configures MojoLauncher GL4ES, LTW, and Zink environments`() {
        val tempRoot = Files.createTempDirectory("domrei_renderer_test").toFile()
        try {
            val rendererManager = RendererManager(externalRenderersDir = tempRoot, internalExecRenderersDir = tempRoot)

            val gl4esLib = File(tempRoot, "opengles2/arm64-v8a/libgl4es_114.so").apply {
                parentFile?.mkdirs()
                writeBytes(byteArrayOf(1, 2, 3, 4))
            }
            val gl4esAngleEnv = rendererManager.buildRendererEnvironment(
                type = RendererType.GL4ES,
                nativeLibFile = gl4esLib,
                anglePaths = "/system/lib64/libEGL_angle.so" to "/system/lib64/libGLESv2_angle.so",
                forceVsync = false
            )
            assertEquals("opengles2", gl4esAngleEnv["DOMREI_RENDERER"])
            assertFalse(gl4esAngleEnv.containsKey("POJAV_RENDERER"))
            assertEquals("/system/lib64/libEGL_angle.so", gl4esAngleEnv["LIBGL_EGL"])
            assertEquals("/system/lib64/libGLESv2_angle.so", gl4esAngleEnv["LIBGL_GLES"])
            assertEquals("2", gl4esAngleEnv["LIBGL_ES"])
            assertEquals("0", gl4esAngleEnv["LIBGL_VSYNC"])

            val ltwLib = File(tempRoot, "opengles3_ltw/arm64-v8a/libltw.so").apply {
                parentFile?.mkdirs()
                writeBytes(byteArrayOf(5, 6, 7, 8))
            }
            val ltwEnv = rendererManager.buildRendererEnvironment(
                type = RendererType.LTW,
                nativeLibFile = ltwLib,
                forceVsync = true
            )
            assertEquals("opengles3_ltw", ltwEnv["DOMREI_RENDERER"])
            assertFalse(ltwEnv.containsKey("POJAV_RENDERER"))
            assertEquals("libEGL.so", ltwEnv["LIBGL_EGL"])
            assertEquals("3", ltwEnv["LIBGL_ES"])
            assertFalse(ltwEnv.containsKey("LIBGL_VSYNC"))
            assertEquals("1", ltwEnv["LIBGL_NOERROR"])
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun `DomreiGameEngine builds full launch spec and deduplicates Fabric vs Vanilla libraries`() {
        val tempRoot = Files.createTempDirectory("domrei_engine_test").toFile()
        try {
            val jdkManager = JdkManager(File(tempRoot, "runtimes"))
            val rendererManager = RendererManager(File(tempRoot, "renderers"))
            val logManager = EngineLogManager(File(tempRoot, "logs"))
            val engine = DomreiGameEngine(jdkManager, rendererManager, logManager)

            val latestLog = logManager.startNewSession("Fabric 1.21.4")
            logManager.appendLogLine("[DomreiEngine] Test log entry")
            assertTrue(latestLog.isFile)
            assertTrue(latestLog.readText().contains("[DomreiEngine] Test log entry"))
            assertEquals(2, logManager.listLogFiles().size)

            val fakeJava = File(tempRoot, "runtimes/jre-21/bin/java").apply {
                parentFile?.mkdirs()
                writeText("#!/bin/sh")
                setExecutable(true)
            }
            val fakeLibDir = File(tempRoot, "runtimes/jre-21/lib/server").apply { mkdirs() }
            val fakeJvm = File(fakeLibDir, "libjvm.so").apply { writeBytes(byteArrayOf(1)) }

            val runtime = InstalledJavaRuntime(
                version = JavaRuntimeVersion.JRE_21,
                abi = RuntimeAbi.ARM64,
                homeDir = File(tempRoot, "runtimes/jre-21"),
                execHomeDir = File(tempRoot, "runtimes/jre-21"),
                javaExecutable = fakeJava,
                libJliSo = null,
                libJvmSo = fakeJvm,
                libraryDirs = listOf(fakeLibDir),
                releaseVersionTag = "2"
            )

            val fakeLtwSo = File(tempRoot, "renderers/opengles3_ltw/arm64-v8a/libltw.so").apply {
                parentFile?.mkdirs()
                writeBytes(byteArrayOf(1, 2, 3))
            }
            val renderer = PreparedRenderer(
                type = RendererType.LTW,
                nativeLibFile = fakeLtwSo,
                nativeLibDir = fakeLtwSo.parentFile!!,
                configFile = null,
                environmentVars = rendererManager.buildRendererEnvironment(RendererType.LTW, fakeLtwSo),
                jvmSystemProperties = rendererManager.buildRendererJvmProperties(RendererType.LTW, fakeLtwSo)
            )

            val baseJson = JSONObject(
                """
                {
                  "id": "1.21.4",
                  "mainClass": "net.minecraft.client.main.Main",
                  "assetIndex": { "id": "19" },
                  "javaVersion": { "majorVersion": 21 },
                  "libraries": [
                    { "name": "org.ow2.asm:asm:9.3" },
                    { "name": "com.mojang:brigadier:1.2.9" }
                  ],
                  "arguments": {
                    "game": ["--username", "${'$'}{auth_player_name}", "--version", "${'$'}{version_name}"],
                    "jvm": ["-XstartOnFirstThread", "-Djava.library.path=${'$'}{natives_directory}"]
                  }
                }
                """.trimIndent()
            )

            val fabricJson = JSONObject(
                """
                {
                  "id": "fabric-loader-0.16.10-1.21.4",
                  "mainClass": "net.fabricmc.loader.impl.launch.knot.KnotClient",
                  "libraries": [
                    { "name": "org.ow2.asm:asm:9.7.1" },
                    { "name": "net.fabricmc:fabric-loader:0.16.10" }
                  ],
                  "arguments": {
                    "game": [],
                    "jvm": ["-DFabricMcEmu=net.minecraft.client.main.Main"]
                  }
                }
                """.trimIndent()
            )

            val request = GameLaunchRequest(
                instanceName = "Fabric 1.21.4",
                minecraftVersion = "1.21.4",
                loaderType = "Fabric",
                loaderVersion = "0.16.10",
                minecraftRootDir = File(tempRoot, "minecraft"),
                instanceGameDir = File(tempRoot, "minecraft/instances/inst_1/gamedir"),
                username = "DomreiTester"
            )

            val spec = engine.buildLaunchSpecFromJson(
                request = request,
                baseJson = baseJson,
                fabricJson = fabricJson,
                runtime = runtime,
                renderer = renderer
            )

            assertEquals("net.fabricmc.loader.impl.launch.knot.KnotClient", spec.mainClass)
            assertEquals("19", spec.assetIndexId)
            assertEquals("opengles3_ltw", spec.environment["DOMREI_RENDERER"])
            assertFalse(spec.environment.containsKey("POJAV_RENDERER"))
            assertFalse(spec.jvmArguments.contains("-XstartOnFirstThread"))
            assertTrue(spec.jvmArguments.contains("-Dorg.lwjgl.opengl.libname=libltw.so"))
            assertTrue(spec.jvmArguments.contains("-Dsodium.checks.issue2561=false"))
            assertTrue(spec.gameArguments.contains("DomreiTester"))

            // Verify ASM 9.7.1 from Fabric replaced ASM 9.3 from Vanilla
            val cpPaths = spec.classpathEntries.map { it.path }
            assertTrue(cpPaths.any { it.endsWith("org/ow2/asm/asm/9.7.1/asm-9.7.1.jar") })
            assertFalse(cpPaths.any { it.endsWith("org/ow2/asm/asm/9.3/asm-9.3.jar") })

            // Verify DomreiJvmService spec serialization round-trip & read-only DCL permissions
            val serialized = DomreiJvmService.serializeLaunchSpec(spec)
            val roundTrip = DomreiJvmService.deserializeLaunchSpec(serialized)
            assertEquals(spec.mainClass, roundTrip.mainClass)
            assertEquals(spec.commandLine, roundTrip.commandLine)
            assertEquals(spec.environment, roundTrip.environment)
            assertEquals(spec.windowWidth, roundTrip.windowWidth)
            assertEquals(spec.windowHeight, roundTrip.windowHeight)

            DomreiJliRunner.enforceReadOnlyExecutablePermissions(fakeLtwSo.parentFile!!)
            assertFalse(fakeLtwSo.canWrite())
            DomreiJliRunner.restoreWritablePermissions(fakeLtwSo.parentFile!!)
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun `applyAndroidCompatibilityPatches patches PojavRendererInit in lwjgl merged modules jar`() {
        val tempRoot = Files.createTempDirectory("domrei_patch_test").toFile()
        try {
            val engine = DomreiGameEngine(
                JdkManager(File(tempRoot, "runtimes")),
                RendererManager(File(tempRoot, "renderers")),
                EngineLogManager(File(tempRoot, "logs"))
            )

            val assetBridgeJar = listOf(
                File("src/main/assets/domrei-glfw-bridge.jar"),
                File("game-engine/src/main/assets/domrei-glfw-bridge.jar")
            ).firstOrNull { it.isFile }
            assertNotNull("Expected bundled domrei-glfw-bridge.jar asset", assetBridgeJar)

            val bridgeJar = File(tempRoot, "00-domrei-glfw-bridge.jar")
            assetBridgeJar!!.copyTo(bridgeJar, overwrite = true)

            val expectedPojavBytes = ZipFile(bridgeJar).use { zip ->
                val entry = zip.getEntry("org/lwjgl/opengl/PojavRendererInit.class")
                assertNotNull("Expected PojavRendererInit override in bridge jar", entry)
                val glfwBytes = zip.getInputStream(zip.getEntry("org/lwjgl/glfw/GLFW.class")).use { it.readBytes() }
                val glfwAscii = String(glfwBytes, Charsets.ISO_8859_1)
                assertFalse("GLFW bridge must not depend on missing CursorRegistry", glfwAscii.contains("CursorRegistry"))
                assertFalse("GLFW bridge must implement glfwGetProcAddress", glfwAscii.contains("Unimplemented!"))
                zip.getInputStream(entry).use { it.readBytes() }
            }

            val mergedModulesJar = File(tempRoot, "lwjgl-3.3.3-merged-modules.jar")
            val stalePojavBytes = byteArrayOf(0x01, 0x02, 0x03)
            val preservedBytes = byteArrayOf(0x10, 0x20, 0x30)
            ZipOutputStream(FileOutputStream(mergedModulesJar)).use { zos ->
                zos.putNextEntry(ZipEntry("org/lwjgl/opengl/PojavRendererInit.class"))
                zos.write(stalePojavBytes)
                zos.closeEntry()

                zos.putNextEntry(ZipEntry("org/lwjgl/opengl/GLCapabilities.class"))
                zos.write(preservedBytes)
                zos.closeEntry()

                zos.putNextEntry(ZipEntry("META-INF/CERT.RSA"))
                zos.write(byteArrayOf(0x7F))
                zos.closeEntry()
            }

            engine.applyAndroidCompatibilityPatches(listOf(bridgeJar, mergedModulesJar))

            ZipFile(mergedModulesJar).use { zip ->
                val patchedEntry = zip.getEntry("org/lwjgl/opengl/PojavRendererInit.class")
                assertNotNull(patchedEntry)
                val actualBytes = zip.getInputStream(patchedEntry).use { it.readBytes() }
                assertArrayEquals(expectedPojavBytes, actualBytes)

                val keptEntry = zip.getEntry("org/lwjgl/opengl/GLCapabilities.class")
                assertNotNull(keptEntry)
                val actualKept = zip.getInputStream(keptEntry).use { it.readBytes() }
                assertArrayEquals(preservedBytes, actualKept)

                assertNotNull(zip.getEntry("org/lwjgl/opengl/GL31.class"))
                assertNotNull(zip.getEntry("org/lwjgl/opengl/GL31C.class"))
                assertNotNull(zip.getEntry("org/lwjgl/opengl/GL32.class"))
                assertNotNull(zip.getEntry("org/lwjgl/opengl/GL32C.class"))
                assertNull(zip.getEntry("META-INF/CERT.RSA"))
            }
            assertTrue(File(tempRoot, "lwjgl-3.3.3-merged-modules.jar.domrei_patch_v12").isFile)
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun `applyAndroidCompatibilityPatches skips legacy authlib 1 and patches modern authlib`() {
        val tempRoot = Files.createTempDirectory("domrei_authlib_patch_test").toFile()
        try {
            val engine = DomreiGameEngine(
                JdkManager(File(tempRoot, "runtimes")),
                RendererManager(File(tempRoot, "renderers"))
            )
            val bridgeJar = File(tempRoot, "00-domrei-glfw-bridge.jar")
            val expectedAuthlibBytes = byteArrayOf(0x0A, 0x0B, 0x0C)
            ZipOutputStream(FileOutputStream(bridgeJar)).use { zos ->
                zos.putNextEntry(ZipEntry("patches/authlib/com/mojang/authlib/yggdrasil/YggdrasilAuthenticationService.class"))
                zos.write(expectedAuthlibBytes)
                zos.closeEntry()
            }

            val legacyAuthlibJar = File(tempRoot, "authlib-1.5.25.jar")
            val originalLegacyBytes = byteArrayOf(0x52, 0x00)
            ZipOutputStream(FileOutputStream(legacyAuthlibJar)).use { zos ->
                zos.putNextEntry(ZipEntry("com/mojang/authlib/yggdrasil/YggdrasilAuthenticationService.class"))
                zos.write(originalLegacyBytes)
                zos.closeEntry()
            }

            val modernAuthlibJar = File(tempRoot, "authlib-3.17.30.jar")
            val originalModernBytes = byteArrayOf(0x61, 0x00)
            ZipOutputStream(FileOutputStream(modernAuthlibJar)).use { zos ->
                zos.putNextEntry(ZipEntry("com/mojang/authlib/yggdrasil/YggdrasilAuthenticationService.class"))
                zos.write(originalModernBytes)
                zos.closeEntry()
            }

            engine.applyAndroidCompatibilityPatches(listOf(bridgeJar, legacyAuthlibJar, modernAuthlibJar))

            // Legacy Authlib 1.5.25 MUST NOT be modified or patched
            ZipFile(legacyAuthlibJar).use { zip ->
                val entry = zip.getEntry("com/mojang/authlib/yggdrasil/YggdrasilAuthenticationService.class")
                assertNotNull(entry)
                val bytes = zip.getInputStream(entry).use { it.readBytes() }
                assertArrayEquals(originalLegacyBytes, bytes)
            }
            assertFalse(File(tempRoot, "authlib-1.5.25.jar.domrei_patch_v5").exists())

            // Modern Authlib 3.x MUST be patched with the override
            ZipFile(modernAuthlibJar).use { zip ->
                val entry = zip.getEntry("com/mojang/authlib/yggdrasil/YggdrasilAuthenticationService.class")
                assertNotNull(entry)
                val bytes = zip.getInputStream(entry).use { it.readBytes() }
                assertArrayEquals(expectedAuthlibBytes, bytes)
            }
            assertTrue(File(tempRoot, "authlib-3.17.30.jar.domrei_patch_v12").exists())
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun `applyAndroidCompatibilityPatches automatically heals corrupted legacy authlib and removes markers`() {
        val tempRoot = Files.createTempDirectory("domrei_heal_legacy_test").toFile()
        try {
            val engine = DomreiGameEngine(
                JdkManager(File(tempRoot, "runtimes")),
                RendererManager(File(tempRoot, "renderers"))
            )
            val bridgeJar = File(tempRoot, "00-domrei-glfw-bridge.jar")
            val cleanJava8ClassBytes = byteArrayOf(
                0xCA.toByte(), 0xFE.toByte(), 0xBA.toByte(), 0xBE.toByte(),
                0x00, 0x00, 0x00, 52 // Java 8 major version 52
            )

            // Bridge bundles clean legacy jar in patches/clean-jars/
            val baos = ByteArrayOutputStream()
            ZipOutputStream(baos).use { zos ->
                zos.putNextEntry(ZipEntry("com/mojang/authlib/yggdrasil/YggdrasilAuthenticationService.class"))
                zos.write(cleanJava8ClassBytes)
                zos.closeEntry()
            }
            val cleanJarBytes = baos.toByteArray()

            ZipOutputStream(FileOutputStream(bridgeJar)).use { zos ->
                zos.putNextEntry(ZipEntry("patches/clean-jars/authlib-1.5.25.jar"))
                zos.write(cleanJarBytes)
                zos.closeEntry()
            }

            // Simulate corrupted legacy authlib on user's disk (injected with Java 17 bytecode = major 61)
            val corruptedJava17ClassBytes = byteArrayOf(
                0xCA.toByte(), 0xFE.toByte(), 0xBA.toByte(), 0xBE.toByte(),
                0x00, 0x00, 0x00, 61 // Java 17 major version 61
            )
            val legacyAuthlibJar = File(tempRoot, "authlib-1.5.25.jar")
            ZipOutputStream(FileOutputStream(legacyAuthlibJar)).use { zos ->
                zos.putNextEntry(ZipEntry("com/mojang/authlib/yggdrasil/YggdrasilAuthenticationService.class"))
                zos.write(corruptedJava17ClassBytes)
                zos.closeEntry()
            }
            val staleMarker = File(tempRoot, "authlib-1.5.25.jar.domrei_patch_v3").apply { writeText("1") }
            assertTrue("Expected stale marker to exist before heal", staleMarker.exists())

            // Run compatibility patches
            engine.applyAndroidCompatibilityPatches(listOf(bridgeJar, legacyAuthlibJar))

            // Verify: stale marker deleted, and authlib class restored to Java 8 (version 52)
            assertFalse("Stale marker must be removed after healing", staleMarker.exists())
            ZipFile(legacyAuthlibJar).use { zip ->
                val entry = zip.getEntry("com/mojang/authlib/yggdrasil/YggdrasilAuthenticationService.class")
                assertNotNull(entry)
                val bytes = zip.getInputStream(entry).use { it.readBytes() }
                assertEquals(52, bytes[7].toInt())
            }
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun `domrei-glfw-bridge jar bundles LWJGLX for legacy Minecraft 1 12 2 support`() {
        val bridgeStream = javaClass.classLoader?.getResourceAsStream("domrei-glfw-bridge.jar")
            ?: File("src/main/assets/domrei-glfw-bridge.jar").inputStream()
        val tempJar = File.createTempFile("bridge_test", ".jar")
        try {
            tempJar.outputStream().use { bridgeStream.copyTo(it) }
            ZipFile(tempJar).use { zip ->
                assertNotNull("org/lwjgl/opengl/Display.class should be bundled for LWJGL 2 support", zip.getEntry("org/lwjgl/opengl/Display.class"))
                assertNotNull("org/lwjgl/glfw/GLFWWindowProperties.class should be bundled", zip.getEntry("org/lwjgl/glfw/GLFWWindowProperties.class"))
                assertNotNull("org/lwjgl/input/Keyboard.class should be bundled", zip.getEntry("org/lwjgl/input/Keyboard.class"))
                assertNotNull("org/lwjgl/input/Mouse.class should be bundled", zip.getEntry("org/lwjgl/input/Mouse.class"))
                assertNotNull("org/lwjgl/opengl/GL31.class should be present", zip.getEntry("org/lwjgl/opengl/GL31.class"))
                assertNotNull("org/lwjgl/opengl/GL32.class should be present", zip.getEntry("org/lwjgl/opengl/GL32.class"))
            }
        } finally {
            tempJar.delete()
        }
    }

    @Test
    fun `JdkManager invalidates JRE 8 if rt jar is missing and packed`() {
        val tempRoot = Files.createTempDirectory("domrei_jre8_test").toFile()
        try {
            val manager = JdkManager(externalRootDir = tempRoot, internalExecRootDir = tempRoot)
            val jre8Dir = manager.getRuntimeStorageDir(JavaRuntimeVersion.JRE_8).apply { mkdirs() }
            File(jre8Dir, "bin/java").apply {
                parentFile?.mkdirs()
                writeBytes(byteArrayOf(1, 2, 3))
                setExecutable(true, false)
            }
            File(jre8Dir, "lib/aarch64/server/libjvm.so").apply {
                parentFile?.mkdirs()
                writeBytes(byteArrayOf(4, 5, 6))
            }
            File(jre8Dir, ".domrei_runtime_version").writeText("2")

            // Simulate broken / packed state without rt.jar
            File(jre8Dir, "lib/rt.jar.pack").apply {
                parentFile?.mkdirs()
                writeBytes(byteArrayOf(7, 8, 9))
            }

            // Since rt.jar is missing and pack cannot be unpacked without unpacker in mock test, should return null
            val installed = manager.getInstalledRuntime(JavaRuntimeVersion.JRE_8, RuntimeAbi.ARM64)
            assertNull(installed)

            // Once rt.jar is restored, runtime becomes valid
            File(jre8Dir, "lib/rt.jar").writeBytes(byteArrayOf(10, 11, 12))
            val validInstalled = manager.getInstalledRuntime(JavaRuntimeVersion.JRE_8, RuntimeAbi.ARM64)
            assertNotNull(validInstalled)
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun `RendererManager exposes MojoLauncher renderers and falls back from unknown ids`() {
        val tempRoot = Files.createTempDirectory("domrei_renderer_selection_test").toFile()
        try {
            val manager = RendererManager(externalRenderersDir = tempRoot, internalExecRenderersDir = tempRoot)

            assertEquals(
                RendererType.builtInRenderers,
                manager.getAvailableRenderers().mapNotNull { it.builtInType }
            )
            assertEquals(RendererType.GL4ES, manager.getSelectedRenderer())

            // Selecting built-in LTW or Zink persists across reloads
            File(tempRoot, "selected_renderer.txt").writeText(RendererType.LTW.id)
            assertEquals(RendererType.LTW, manager.getSelectedRenderer())

            File(tempRoot, "selected_renderer.txt").writeText(RendererType.ZINK.id)
            assertEquals(RendererType.ZINK, manager.getSelectedRenderer())

            // Removed or unknown ids fall back cleanly to GL4ES
            File(tempRoot, "selected_renderer.txt").writeText("unknown_renderer")
            assertEquals(RendererType.GL4ES, manager.getSelectedRenderer())

            File(tempRoot, "selected_renderer.txt").writeText("opengles3_domreigl")
            assertEquals(RendererType.GL4ES, manager.getSelectedRenderer())
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun `JdkManager resolves manual vs automatic runtime and deletes installed runtimes cleanly`() {
        assertEquals(JavaRuntimeVersion.JRE_8, JavaRuntimeVersion.fromDirName("jre-8"))
        assertEquals(JavaRuntimeVersion.JRE_21, JavaRuntimeVersion.fromDirName(" JRE-21 "))
        assertNull(JavaRuntimeVersion.fromDirName("jre-99"))

        assertEquals(
            JavaRuntimeVersion.JRE_8,
            JdkManager.resolveTargetRuntime(
                mcVersion = "1.12.2",
                autoSelectRuntime = true,
                manualRuntime = JavaRuntimeVersion.JRE_21
            )
        )
        assertEquals(
            JavaRuntimeVersion.JRE_17,
            JdkManager.resolveTargetRuntime(
                mcVersion = "1.12.2",
                autoSelectRuntime = false,
                manualRuntime = JavaRuntimeVersion.JRE_17
            )
        )

        val tempRoot = Files.createTempDirectory("domrei_jdk_delete_test").toFile()
        try {
            val manager = JdkManager(externalRootDir = tempRoot, internalExecRootDir = tempRoot)
            val jreDir = manager.getRuntimeStorageDir(JavaRuntimeVersion.JRE_17).apply { mkdirs() }
            File(jreDir, "bin/java").apply {
                parentFile?.mkdirs()
                writeBytes(byteArrayOf(1, 2, 3))
                setWritable(false, false)
            }
            File(jreDir, "lib/server/libjvm.so").apply {
                parentFile?.mkdirs()
                writeBytes(byteArrayOf(4, 5, 6))
                setWritable(false, false)
            }
            File(jreDir, ".domrei_runtime_version").writeText("2")

            assertNotNull(manager.getInstalledRuntime(JavaRuntimeVersion.JRE_17, RuntimeAbi.ARM64))
            assertTrue(manager.deleteRuntime(JavaRuntimeVersion.JRE_17))
            assertFalse(jreDir.exists())
            assertNull(manager.getInstalledRuntime(JavaRuntimeVersion.JRE_17, RuntimeAbi.ARM64))
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun `JdkManager imports tar xz and zip Java runtime archives into matching slots`() = kotlinx.coroutines.runBlocking {
        val tempRoot = Files.createTempDirectory("domrei_jdk_import_test").toFile()
        try {
            val manager = JdkManager(externalRootDir = tempRoot, internalExecRootDir = tempRoot)

            // 1. Nested tar.xz OpenJDK 17 archive with release metadata
            val tarXzArchive = File(tempRoot, "custom-temurin-17.tar.xz")
            FileOutputStream(tarXzArchive).use { fos ->
                XZOutputStream(fos, LZMA2Options()).use { xzos ->
                    TarArchiveOutputStream(xzos).use { tarOut ->
                        val entries = mapOf(
                            "jdk-17.0.12-jre/release" to "JAVA_VERSION=\"17.0.12\"\n".toByteArray(),
                            "jdk-17.0.12-jre/bin/java" to "#!/bin/sh\necho java17".toByteArray(),
                            "jdk-17.0.12-jre/lib/server/libjvm.so" to byteArrayOf(1, 2, 3, 4)
                        )
                        entries.forEach { (name, bytes) ->
                            val e = TarArchiveEntry(name).apply {
                                size = bytes.size.toLong()
                                mode = 0b111_101_101
                            }
                            tarOut.putArchiveEntry(e)
                            tarOut.write(bytes)
                            tarOut.closeArchiveEntry()
                        }
                    }
                }
            }

            val imported17 = manager.importRuntimeArchive(tarXzArchive, abi = RuntimeAbi.ARM64).getOrThrow()
            assertEquals(JavaRuntimeVersion.JRE_17, imported17.version)
            assertTrue(imported17.releaseVersionTag.startsWith("imported:17.0.12"))
            assertNotNull(manager.getInstalledRuntime(JavaRuntimeVersion.JRE_17, RuntimeAbi.ARM64))

            // 2. Zipped Java 8 archive with 1.8.0 release string and rt.jar
            val zipArchive = File(tempRoot, "jre8-arm64.zip")
            ZipOutputStream(FileOutputStream(zipArchive)).use { zos ->
                val entries = mapOf(
                    "release" to "JAVA_VERSION=\"1.8.0_422\"\n".toByteArray(),
                    "bin/java" to "#!/bin/sh\necho java8".toByteArray(),
                    "lib/aarch64/server/libjvm.so" to byteArrayOf(5, 6, 7, 8),
                    "lib/rt.jar" to byteArrayOf(9, 10)
                )
                entries.forEach { (name, bytes) ->
                    zos.putNextEntry(ZipEntry(name))
                    zos.write(bytes)
                    zos.closeEntry()
                }
            }

            val imported8 = manager.importRuntimeArchive(zipArchive, abi = RuntimeAbi.ARM64).getOrThrow()
            assertEquals(JavaRuntimeVersion.JRE_8, imported8.version)
            assertNotNull(manager.getInstalledRuntime(JavaRuntimeVersion.JRE_8, RuntimeAbi.ARM64))

            // 3. Invalid zip archive fails without leaving staging directories behind
            val invalidZip = File(tempRoot, "not-a-jre.zip")
            ZipOutputStream(FileOutputStream(invalidZip)).use { zos ->
                zos.putNextEntry(ZipEntry("hello.txt"))
                zos.write("hello".toByteArray())
                zos.closeEntry()
            }
            val invalidResult = manager.importRuntimeArchive(invalidZip, abi = RuntimeAbi.ARM64)
            assertTrue(invalidResult.isFailure)
            assertTrue(tempRoot.listFiles()?.none { it.name.startsWith(".import_staging_") } == true)
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun `buildLaunchSpecFromJson applies memory clamping and avoids conflicting custom GC or Xmx flags`() {
        val tempRoot = Files.createTempDirectory("domrei_jvm_override_test").toFile()
        try {
            val jdkManager = JdkManager(File(tempRoot, "runtimes"))
            val rendererManager = RendererManager(File(tempRoot, "renderers"))
            val logManager = EngineLogManager(File(tempRoot, "logs"))
            val engine = DomreiGameEngine(jdkManager, rendererManager, logManager)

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
                releaseVersionTag = "2"
            )
            val fakeSo = File(tempRoot, "renderers/opengles3_ltw/arm64-v8a/libltw.so").apply {
                parentFile?.mkdirs()
                writeBytes(byteArrayOf(1, 2))
            }
            val renderer = PreparedRenderer(
                type = RendererType.LTW,
                nativeLibFile = fakeSo,
                nativeLibDir = fakeSo.parentFile!!,
                configFile = null,
                environmentVars = emptyMap(),
                jvmSystemProperties = emptyMap()
            )
            val baseJson = JSONObject(
                """
                {
                  "id": "1.21.4",
                  "mainClass": "net.minecraft.client.main.Main",
                  "assetIndex": { "id": "19" },
                  "libraries": []
                }
                """.trimIndent()
            )

            // When custom GC & -Xmx are supplied in extraJvmArgs, defaults are replaced safely
            val request = GameLaunchRequest(
                instanceName = "Test",
                minecraftVersion = "1.21.4",
                minecraftRootDir = File(tempRoot, "mc"),
                instanceGameDir = File(tempRoot, "mc/gamedir"),
                minMemoryMb = 1024,
                maxMemoryMb = 384,
                extraJvmArgs = listOf("-XX:+UseZGC", "-Xmx3G", "-Dcustom.flag=yes")
            )
            val spec = engine.buildLaunchSpecFromJson(
                request = request,
                baseJson = baseJson,
                fabricJson = null,
                runtime = runtime,
                renderer = renderer
            )
            assertTrue(spec.jvmArguments.contains("-Xms384M"))
            assertFalse(spec.jvmArguments.contains("-Xmx384M"))
            assertFalse(spec.jvmArguments.contains("-XX:+UseG1GC"))
            assertTrue(spec.jvmArguments.contains("-XX:+UseZGC"))
            assertTrue(spec.jvmArguments.contains("-Xmx3G"))
            assertTrue(spec.jvmArguments.contains("-Dcustom.flag=yes"))
            assertTrue(spec.jvmArguments.indexOf("-Dcustom.flag=yes") < spec.jvmArguments.indexOf("-cp"))
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun `DomreiGameEngine sets system Vulkan flags and roundtrips launch spec`() {
        val tempRoot = Files.createTempDirectory("domrei_sys_vulkan_spec_test").toFile()
        try {
            val jdkManager = JdkManager(File(tempRoot, "runtimes"))
            val rendererManager = RendererManager(File(tempRoot, "renderers"))
            val logManager = EngineLogManager(File(tempRoot, "logs"))
            val engine = DomreiGameEngine(jdkManager, rendererManager, logManager)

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
                releaseVersionTag = "2"
            )
            val fakeRendererLib = File(tempRoot, "renderers/opengles3_ltw/arm64-v8a/libltw.so").apply {
                parentFile?.mkdirs()
                writeBytes(byteArrayOf(1, 2))
            }
            val preparedRenderer = PreparedRenderer(
                type = RendererType.LTW,
                nativeLibFile = fakeRendererLib,
                nativeLibDir = fakeRendererLib.parentFile!!,
                configFile = null,
                environmentVars = emptyMap(),
                jvmSystemProperties = emptyMap()
            )
            val baseJson = JSONObject("""{"id":"1.21.4","mainClass":"net.minecraft.client.main.Main","assetIndex":{"id":"19"},"libraries":[]}""")
            val requestSysVk = GameLaunchRequest(
                instanceName = "SysVkInstance",
                minecraftVersion = "1.21.4",
                minecraftRootDir = File(tempRoot, "mc"),
                instanceGameDir = File(tempRoot, "mc/gamedir"),
                preferredRenderer = RendererType.LTW,
                ignoreNotch = true,
                useAngle = true,
                useSystemVulkanDriver = true
            )
            val specSysVk = engine.buildLaunchSpecFromJson(requestSysVk, baseJson, null, runtime, preparedRenderer)
            assertEquals("1", specSysVk.environment["POJAV_ZINK_PREFER_SYSTEM_DRIVER"])
            assertEquals("1", specSysVk.environment["DOMREI_SYSTEM_VULKAN"])
            assertEquals("system", specSysVk.environment["POJAV_VULKAN_DRIVER"])
            assertTrue(specSysVk.jvmArguments.contains("-Dorg.lwjgl.vulkan.libname=libvulkan.so"))
            assertTrue(specSysVk.jvmArguments.contains("-Ddomrei.system.vulkan=true"))
            assertTrue(specSysVk.jvmArguments.contains("-Doshi.os.linux.allowudev=false"))
            assertTrue(specSysVk.jvmArguments.contains("-Doshi.os.linux.procfs.logwarning=false"))
            assertTrue(specSysVk.useSystemVulkanDriver)
            assertTrue(specSysVk.ignoreNotch)
            assertTrue(specSysVk.useAngle)

            val roundTripped = DomreiJvmService.deserializeLaunchSpec(DomreiJvmService.serializeLaunchSpec(specSysVk))
            assertEquals(RendererType.LTW, roundTripped.renderer.type)
            assertTrue(roundTripped.useSystemVulkanDriver)
            assertTrue(roundTripped.ignoreNotch)
            assertTrue(roundTripped.useAngle)
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun `requiresLwjgl34 distinguishes MC 26_x SDL builds from LWJGL 3_3_3`() {
        val tempRoot = Files.createTempDirectory("domrei_lwjgl_ver_detect_test").toFile()
        try {
            val engine = DomreiGameEngine(
                JdkManager(File(tempRoot, "runtimes")),
                RendererManager(File(tempRoot, "renderers"))
            )
            val json263 = JSONObject(
                """
                {
                  "id": "26.3",
                  "libraries": [
                    { "name": "org.lwjgl:lwjgl:3.4.3" },
                    { "name": "org.lwjgl:lwjgl-sdl:3.4.3" },
                    { "name": "org.lwjgl:lwjgl-opengl:3.4.3" }
                  ]
                }
                """.trimIndent()
            )
            val json1214 = JSONObject(
                """
                {
                  "id": "1.21.4",
                  "libraries": [
                    { "name": "org.lwjgl:lwjgl:3.3.3" },
                    { "name": "org.lwjgl:lwjgl-glfw:3.3.3" },
                    { "name": "org.lwjgl:lwjgl-opengl:3.3.3" }
                  ]
                }
                """.trimIndent()
            )
            val fabric263 = JSONObject("""{"id":"fabric-loader-0.20.1-26.3","libraries":[]}""")

            assertTrue(engine.requiresLwjgl34(json263))
            assertTrue(engine.requiresLwjgl34(json263, fabric263))
            assertFalse(engine.requiresLwjgl34(json1214))
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun `RendererManager isolates LWJGL 3_4_1 and 3_3_3 and roundtrips lwjglNativesDir`() {
        val tempRoot = Files.createTempDirectory("domrei_lwjgl34_spec_test").toFile()
        try {
            val jdkManager = JdkManager(File(tempRoot, "runtimes"))
            val rendererManager = RendererManager(File(tempRoot, "renderers"))
            val engine = DomreiGameEngine(jdkManager, rendererManager, EngineLogManager(File(tempRoot, "logs")))

            // Populate distinct 3.3.3 and 3.4.1 jar directories
            val jars333 = File(tempRoot, "renderers/lwjgl/3.3.3/jars").apply { mkdirs() }
            listOf("00-domrei-glfw-bridge.jar", "lwjgl.jar", "lwjgl-3.3.3-merged-modules.jar").forEach {
                File(jars333, it).writeBytes(byteArrayOf(1, 2))
            }
            val jars341 = File(tempRoot, "renderers/lwjgl/3.4.1/jars").apply { mkdirs() }
            listOf("00-domrei-glfw-bridge.jar", "lwjgl.jar", "lwjgl-3.4.1-merged-modules.jar", "lwjgl-sdl.jar", "lwjgl-vulkan.jar").forEach {
                File(jars341, it).writeBytes(byteArrayOf(3, 4))
            }

            val resolved333 = rendererManager.getAndroidLwjglJars(useLwjgl34 = false).map { it.name }
            assertEquals(listOf("00-domrei-glfw-bridge.jar", "lwjgl.jar", "lwjgl-3.3.3-merged-modules.jar"), resolved333)

            val resolved341 = rendererManager.getAndroidLwjglJars(useLwjgl34 = true).map { it.name }
            assertEquals(
                listOf("00-domrei-glfw-bridge.jar", "lwjgl.jar", "lwjgl-3.4.1-merged-modules.jar", "lwjgl-sdl.jar", "lwjgl-vulkan.jar"),
                resolved341
            )

            assertEquals(
                "https://raw.githubusercontent.com/AngelAuraMC/Amethyst-Android/v3_openjdk/app_pojavlauncher/libs/lwjgl-3.3.3-natives-release.aar",
                rendererManager.buildLwjglNativesAarUrl(useLwjgl34 = false)
            )
            assertEquals(
                "https://raw.githubusercontent.com/AngelAuraMC/Amethyst-Android/v3_openjdk/app_pojavlauncher/libs/lwjgl-3.4.1-natives-release.aar",
                rendererManager.buildLwjglNativesAarUrl(useLwjgl34 = true)
            )
            assertEquals(
                "https://raw.githubusercontent.com/AngelAuraMC/Amethyst-Android/v3_openjdk/app_pojavlauncher/libs/spirv-cross-natives.aar",
                rendererManager.buildSpirvCrossAarUrl()
            )

            val fakeAar = File(tempRoot, "lwjgl-3.4.1-natives-release.aar")
            ZipOutputStream(FileOutputStream(fakeAar)).use { zos ->
                for (so in listOf("liblwjgl.so", "liblwjgl_spng.so", "libshaderc.so", "libfreetype.so")) {
                    zos.putNextEntry(ZipEntry("assets/components/lwjgl-3.4.1-natives/arm64-v8a/$so"))
                    zos.write(byteArrayOf(0x7F, 'E'.code.toByte(), 'L'.code.toByte(), 'F'.code.toByte()))
                    zos.closeEntry()
                }
            }
            val fakeSpvcAar = File(tempRoot, "spirv-cross-natives.aar")
            ZipOutputStream(FileOutputStream(fakeSpvcAar)).use { zos ->
                zos.putNextEntry(ZipEntry("jni/arm64-v8a/libspirv-cross-c-shared.so"))
                zos.write(byteArrayOf(0x7F, 'E'.code.toByte(), 'L'.code.toByte(), 'F'.code.toByte()))
                zos.closeEntry()
            }
            val natives333Dir = rendererManager.getLwjglNativesDir(RuntimeAbi.ARM64, useLwjgl34 = false)
            val natives341Dir = rendererManager.getLwjglNativesDir(RuntimeAbi.ARM64, useLwjgl34 = true).apply { mkdirs() }
            rendererManager.extractLwjglNativesFromAar(fakeAar, RuntimeAbi.ARM64, useLwjgl34 = true, targetDir = natives341Dir)
            rendererManager.extractSoFromAar(
                fakeSpvcAar,
                "jni/arm64-v8a/libspirv-cross-c-shared.so",
                File(natives341Dir, "libspirv-cross-c-shared.so")
            )
            assertTrue(File(natives341Dir, "liblwjgl.so").isFile)
            assertTrue(File(natives341Dir, "liblwjgl_spng.so").isFile)
            assertTrue(File(natives341Dir, "libshaderc.so").isFile)
            assertTrue(File(natives341Dir, "libfreetype.so").isFile)
            assertTrue(File(natives341Dir, "libspirv-cross-c-shared.so").isFile)
            assertFalse(natives333Dir == natives341Dir)

            val fakeJava = File(tempRoot, "runtimes/jre-25/bin/java").apply {
                parentFile?.mkdirs()
                writeText("#!/bin/sh")
                setExecutable(true)
            }
            val fakeJvm = File(tempRoot, "runtimes/jre-25/lib/server/libjvm.so").apply {
                parentFile?.mkdirs()
                writeBytes(byteArrayOf(1))
            }
            val runtime = InstalledJavaRuntime(
                version = JavaRuntimeVersion.JRE_25,
                abi = RuntimeAbi.ARM64,
                homeDir = File(tempRoot, "runtimes/jre-25"),
                execHomeDir = File(tempRoot, "runtimes/jre-25"),
                javaExecutable = fakeJava,
                libJliSo = null,
                libJvmSo = fakeJvm,
                libraryDirs = listOf(fakeJvm.parentFile!!),
                releaseVersionTag = "1"
            )
            val fakeRendererLib = File(tempRoot, "renderers/opengles3_ltw/arm64-v8a/libltw.so").apply {
                parentFile?.mkdirs()
                writeBytes(byteArrayOf(1, 2))
            }
            val preparedRenderer = PreparedRenderer(
                type = RendererType.LTW,
                nativeLibFile = fakeRendererLib,
                nativeLibDir = fakeRendererLib.parentFile!!,
                configFile = null,
                environmentVars = emptyMap(),
                jvmSystemProperties = emptyMap(),
                lwjglNativesDir = natives341Dir
            )
            val baseJson263 = JSONObject(
                """
                {
                  "id": "26.3",
                  "mainClass": "net.minecraft.client.main.Main",
                  "assetIndex": { "id": "26" },
                  "libraries": [
                    { "name": "org.lwjgl:lwjgl:3.4.3" },
                    { "name": "org.lwjgl:lwjgl-sdl:3.4.3" }
                  ]
                }
                """.trimIndent()
            )
            val request = GameLaunchRequest(
                instanceName = "MC26_3",
                minecraftVersion = "26.3",
                minecraftRootDir = File(tempRoot, "mc"),
                instanceGameDir = File(tempRoot, "mc/gamedir"),
                preferredRenderer = RendererType.LTW
            )

            val spec = engine.buildLaunchSpecFromJson(request, baseJson263, null, runtime, preparedRenderer)
            assertTrue(spec.classpathEntries.any { it.name == "lwjgl-sdl.jar" })
            assertTrue(spec.classpathEntries.none { it.name == "lwjgl-3.3.3-merged-modules.jar" })
            assertTrue(spec.classpathEntries.none { it.name.contains("3.4.3") })
            assertTrue(spec.jvmArguments.contains("-Djna.boot.library.path=${natives341Dir.absolutePath}${File.pathSeparator}${fakeRendererLib.parentFile!!.absolutePath}"))
            assertTrue(spec.jvmArguments.any { it.startsWith("-Dorg.lwjgl.librarypath=${natives341Dir.absolutePath}") })
            assertTrue(spec.jvmArguments.contains("-Dorg.lwjgl.spvc.libname=spirv-cross-c-shared"))
            assertTrue(spec.jvmArguments.contains("-Dorg.lwjgl.freetype.libname=${File(natives341Dir, "libfreetype.so").absolutePath}"))

            val roundTripped = DomreiJvmService.deserializeLaunchSpec(DomreiJvmService.serializeLaunchSpec(spec))
            assertEquals(natives341Dir.absolutePath, roundTripped.renderer.lwjglNativesDir.absolutePath)
            assertEquals(fakeRendererLib.parentFile!!.absolutePath, roundTripped.renderer.nativeLibDir.absolutePath)
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun `applyAndroidCompatibilityPatches injects SDL bridge and LWJGL 3_4_1 GL32C without nglDeleteSync`() {
        val tempRoot = Files.createTempDirectory("domrei_lwjgl34_patch_test").toFile()
        try {
            val engine = DomreiGameEngine(
                JdkManager(File(tempRoot, "runtimes")),
                RendererManager(File(tempRoot, "renderers"))
            )
            val bridgeAsset = listOf(
                File("src/main/assets/domrei-glfw-bridge.jar"),
                File("game-engine/src/main/assets/domrei-glfw-bridge.jar")
            ).first { it.isFile }
            val bridgeJar = File(tempRoot, "00-domrei-glfw-bridge.jar")
            bridgeAsset.copyTo(bridgeJar, overwrite = true)

            val sdlJar = File(tempRoot, "lwjgl-sdl.jar")
            ZipOutputStream(FileOutputStream(sdlJar)).use { zos ->
                zos.putNextEntry(ZipEntry("org/lwjgl/sdl/SDLVideo.class"))
                zos.write(byteArrayOf(0x01, 0x02))
                zos.closeEntry()
                zos.putNextEntry(ZipEntry("org/lwjgl/sdl/SDLHints.class"))
                zos.write(byteArrayOf(0x03, 0x04))
                zos.closeEntry()
            }

            val openglJar = File(tempRoot, "lwjgl-opengl.jar")
            ZipOutputStream(FileOutputStream(openglJar)).use { zos ->
                zos.putNextEntry(ZipEntry("org/lwjgl/opengl/GL32C.class"))
                zos.write(byteArrayOf(0x05, 0x06))
                zos.closeEntry()
            }

            val glfwJar = File(tempRoot, "lwjgl-glfw.jar")
            ZipOutputStream(FileOutputStream(glfwJar)).use { zos ->
                zos.putNextEntry(ZipEntry("org/lwjgl/glfw/GLFW.class"))
                zos.write(byteArrayOf(0x07, 0x08))
                zos.closeEntry()
            }

            val merged34Jar = File(tempRoot, "lwjgl-3.4.1-merged-modules.jar")
            ZipOutputStream(FileOutputStream(merged34Jar)).use { zos ->
                zos.putNextEntry(ZipEntry("org/lwjgl/opengl/GL32C.class"))
                zos.write(byteArrayOf(0x09, 0x0A))
                zos.closeEntry()
                zos.putNextEntry(ZipEntry("org/lwjgl/sdl/SDLInit.class"))
                zos.write(byteArrayOf(0x0B, 0x0C))
                zos.closeEntry()
            }

            val lwjglCore34Jar = File(tempRoot, "lwjgl.jar")
            val originalCore34Bytes = byteArrayOf(0x11, 0x22, 0x33)
            ZipOutputStream(FileOutputStream(lwjglCore34Jar)).use { zos ->
                zos.putNextEntry(ZipEntry("org/lwjgl/system/Library.class"))
                zos.write(originalCore34Bytes)
                zos.closeEntry()
            }

            val vulkanJar = File(tempRoot, "lwjgl-vulkan.jar")
            ZipOutputStream(FileOutputStream(vulkanJar)).use { zos ->
                zos.putNextEntry(ZipEntry("org/lwjgl/vulkan/VK.class"))
                zos.write(byteArrayOf(0x21, 0x22))
                zos.closeEntry()
            }

            engine.applyAndroidCompatibilityPatches(
                listOf(bridgeJar, lwjglCore34Jar, merged34Jar, sdlJar, openglJar, glfwJar, vulkanJar)
            )

            ZipFile(sdlJar).use { zip ->
                assertNotNull(zip.getEntry("org/lwjgl/sdl/SDL.class"))
                assertNotNull(zip.getEntry("org/lwjgl/sdl/SDLVideo.class"))
                assertNotNull(zip.getEntry("org/lwjgl/sdl/SDLEvents.class"))
                assertNotNull(zip.getEntry("org/lwjgl/sdl/SDLKeyboard.class"))
                assertNotNull(zip.getEntry("org/lwjgl/sdl/SDLMouse.class"))
                assertNotNull(zip.getEntry("org/lwjgl/sdl/SDLVulkan.class"))
                val vkSdlBytes = zip.getInputStream(zip.getEntry("org/lwjgl/sdl/SDLVulkan.class")).use { it.readBytes() }
                val vkSdlText = String(vkSdlBytes, Charsets.ISO_8859_1)
                assertTrue(vkSdlText.contains("isVkInitialized"))
                assertTrue(vkSdlText.contains("VK_KHR_android_surface"))
                assertTrue(vkSdlText.contains("vkCreateAndroidSurfaceKHR"))
                assertFalse(vkSdlText.contains("Vulkan has already been created."))
                assertNotNull(zip.getEntry("org/lwjgl/domrei/DomreiNativeBridge.class"))
                assertNotNull(zip.getEntry("org/lwjgl/glfw/CallbackBridge.class"))
                val patchedVideo = zip.getInputStream(zip.getEntry("org/lwjgl/sdl/SDLVideo.class")).use { it.readBytes() }
                assertTrue(patchedVideo.size > 1000)
                val bridgeClassBytes = zip.getInputStream(zip.getEntry("org/lwjgl/domrei/DomreiNativeBridge.class")).use { it.readBytes() }
                assertTrue(String(bridgeClassBytes, Charsets.ISO_8859_1).contains("getGlProcAddress"))
            }

            ZipFile(vulkanJar).use { zip ->
                val vkBytes = zip.getInputStream(zip.getEntry("org/lwjgl/vulkan/VK.class")).use { it.readBytes() }
                val vkText = String(vkBytes, Charsets.ISO_8859_1)
                assertTrue(vkText.contains("domrei.vulkan.useDriverHandle"))
            }

            ZipFile(bridgeJar).use { zip ->
                val gl32cBytes = zip.getInputStream(zip.getEntry("org/lwjgl/opengl/GL32C.class")).use { it.readBytes() }
                val constantText = String(gl32cBytes, Charsets.ISO_8859_1)
                assertTrue(constantText.contains("glDeleteSync"))
                assertFalse(constantText.contains("nglDeleteSync"))
                assertNotNull(zip.getEntry("patches/opengl34/org/lwjgl/opengl/GL32C.class"))
            }

            ZipFile(merged34Jar).use { zip ->
                assertNotNull(zip.getEntry("org/lwjgl/opengl/PojavRendererInit.class"))
                assertNotNull(zip.getEntry("org/lwjgl/glfw/GLFW.class"))
                assertNotNull(zip.getEntry("org/lwjgl/glfw/GLFWWindowProperties.class"))
                assertNotNull(zip.getEntry("org/lwjgl/sdl/SDLInit.class"))
                assertNotNull(zip.getEntry("org/lwjgl/domrei/DomreiNativeBridge.class"))
                val gl32cBytes = zip.getInputStream(zip.getEntry("org/lwjgl/opengl/GL32C.class")).use { it.readBytes() }
                val constantText = String(gl32cBytes, Charsets.ISO_8859_1)
                assertTrue(constantText.contains("glDeleteSync"))
                assertFalse(constantText.contains("nglDeleteSync"))
            }

            ZipFile(lwjglCore34Jar).use { zip ->
                val libBytes = zip.getInputStream(zip.getEntry("org/lwjgl/system/Library.class")).use { it.readBytes() }
                assertArrayEquals(originalCore34Bytes, libBytes)
            }

            ZipFile(glfwJar).use { zip ->
                assertNotNull(zip.getEntry("org/lwjgl/glfw/GLFW.class"))
                assertNotNull(zip.getEntry("org/lwjgl/glfw/GLFW\$Functions.class"))
                assertNotNull(zip.getEntry("org/lwjgl/glfw/GLFWWindowProperties.class"))
                assertNotNull(zip.getEntry("org/lwjgl/glfw/CallbackBridge.class"))
                val patchedGlfw = zip.getInputStream(zip.getEntry("org/lwjgl/glfw/GLFW.class")).use { it.readBytes() }
                assertTrue(patchedGlfw.size > 1000)
            }

            ZipFile(openglJar).use { zip ->
                assertNotNull(zip.getEntry("org/lwjgl/opengl/PojavRendererInit.class"))
                assertNull(zip.getEntry("org/lwjgl/opengl/GL31.class"))
                val gl32cBytes = zip.getInputStream(zip.getEntry("org/lwjgl/opengl/GL32C.class")).use { it.readBytes() }
                val constantText = String(gl32cBytes, Charsets.ISO_8859_1)
                assertTrue(constantText.contains("glDeleteSync"))
                assertFalse(constantText.contains("nglDeleteSync"))
            }
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun `modern text2speech 1_19_12 is patched with no-op narrator instead of legacy flite heal`() {
        val tempRoot = Files.createTempDirectory("domrei_t2s_modern_test").toFile()
        try {
            val engine = DomreiGameEngine(
                JdkManager(File(tempRoot, "runtimes")),
                RendererManager(File(tempRoot, "renderers"))
            )
            assertTrue(DomreiGameEngine.isLegacyText2SpeechJar("text2speech-1.10.3.jar"))
            assertTrue(DomreiGameEngine.isLegacyText2SpeechJar("text2speech-1.11.3.jar"))
            assertFalse(DomreiGameEngine.isLegacyText2SpeechJar("text2speech-1.12.4.jar"))
            assertFalse(DomreiGameEngine.isLegacyText2SpeechJar("text2speech-1.18.11.jar"))
            assertFalse(DomreiGameEngine.isLegacyText2SpeechJar("text2speech-1.19.12.jar"))
            assertFalse(DomreiGameEngine.isLegacyText2SpeechJar("text2speech-2.0.0.jar"))

            val bridgeJar = File(tempRoot, "00-domrei-glfw-bridge.jar")
            val modernNarratorPatch = byteArrayOf(
                0xCA.toByte(), 0xFE.toByte(), 0xBA.toByte(), 0xBE.toByte(),
                0x00, 0x00, 0x00, 61, 0x77
            )
            val legacyFliteClass = byteArrayOf(
                0xCA.toByte(), 0xFE.toByte(), 0xBA.toByte(), 0xBE.toByte(),
                0x00, 0x00, 0x00, 52, 0x11
            )
            ZipOutputStream(FileOutputStream(bridgeJar)).use { zos ->
                zos.putNextEntry(ZipEntry("patches/text2speech/com/mojang/text2speech/NarratorLinux.class"))
                zos.write(modernNarratorPatch)
                zos.closeEntry()
                zos.putNextEntry(ZipEntry("patches/text2speech-legacy/com/mojang/text2speech/NarratorLinux\$FliteLibrary.class"))
                zos.write(legacyFliteClass)
                zos.closeEntry()
            }

            // Simulate text2speech-1.19.12.jar containing Java 25 (major 69) classes and stale Flite inner classes
            val modernT2sJar = File(tempRoot, "text2speech-1.19.12.jar")
            ZipOutputStream(FileOutputStream(modernT2sJar)).use { zos ->
                zos.putNextEntry(ZipEntry("com/mojang/text2speech/Narrator.class"))
                zos.write(byteArrayOf(0xCA.toByte(), 0xFE.toByte(), 0xBA.toByte(), 0xBE.toByte(), 0x00, 0x00, 0x00, 69))
                zos.closeEntry()
                zos.putNextEntry(ZipEntry("com/mojang/text2speech/NarratorLinux.class"))
                zos.write(legacyFliteClass)
                zos.closeEntry()
                zos.putNextEntry(ZipEntry("com/mojang/text2speech/NarratorLinux\$FliteLibrary.class"))
                zos.write(legacyFliteClass)
                zos.closeEntry()
                zos.putNextEntry(ZipEntry("com/mojang/text2speech/NarratorLinux\$FliteLibrary\$CmuUsKal16.class"))
                zos.write(legacyFliteClass)
                zos.closeEntry()
                zos.putNextEntry(ZipEntry("com/mojang/text2speech/NarratorLinux\$NarratorThread.class"))
                zos.write(legacyFliteClass)
                zos.closeEntry()
            }

            engine.applyAndroidCompatibilityPatches(listOf(bridgeJar, modernT2sJar))

            val t2sMarker = File(tempRoot, "text2speech-1.19.12.jar.domrei_patch_v12")
            ZipFile(modernT2sJar).use { zip ->
                val narratorEntry = zip.getEntry("com/mojang/text2speech/NarratorLinux.class")
                assertNotNull(narratorEntry)
                val actual = zip.getInputStream(narratorEntry).use { it.readBytes() }
                assertArrayEquals(modernNarratorPatch, actual)
                assertNull(zip.getEntry("com/mojang/text2speech/NarratorLinux\$FliteLibrary.class"))
                assertNull(zip.getEntry("com/mojang/text2speech/NarratorLinux\$FliteLibrary\$CmuUsKal16.class"))
                assertNull(zip.getEntry("com/mojang/text2speech/NarratorLinux\$NarratorThread.class"))
            }
            assertTrue(t2sMarker.isFile)
            assertTrue(t2sMarker.readText().startsWith("domrei_patch_v12:"))

            // Simulate external re-download overwriting the patched jar while leaving marker behind
            ZipOutputStream(FileOutputStream(modernT2sJar)).use { zos ->
                zos.putNextEntry(ZipEntry("com/mojang/text2speech/NarratorLinux.class"))
                zos.write(legacyFliteClass)
                zos.closeEntry()
                zos.putNextEntry(ZipEntry("com/mojang/text2speech/NarratorLinux\$FliteLibrary\$CmuUsKal16.class"))
                zos.write(legacyFliteClass)
                zos.closeEntry()
            }

            engine.applyAndroidCompatibilityPatches(listOf(bridgeJar, modernT2sJar))
            ZipFile(modernT2sJar).use { zip ->
                val actual = zip.getInputStream(zip.getEntry("com/mojang/text2speech/NarratorLinux.class")).use { it.readBytes() }
                assertArrayEquals(modernNarratorPatch, actual)
                assertNull(zip.getEntry("com/mojang/text2speech/NarratorLinux\$FliteLibrary\$CmuUsKal16.class"))
            }
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun `downgradeOshiLoggerWarnToDebug rewrites unreadable file warning in OSHI FileUtil bytecode`() {
        // Minimal valid classfile with Logger.warn(String, Object) + Logger.debug(String, Object)
        // and two warn calls: one for "File not found or not readable: {}" and one unrelated warning.
        val cpEntries = mutableListOf<ByteArray>()
        fun addUtf8(s: String): Int {
            val bytes = s.toByteArray(Charsets.UTF_8)
            val baos = ByteArrayOutputStream()
            baos.write(1)
            baos.write((bytes.size ushr 8) and 0xFF)
            baos.write(bytes.size and 0xFF)
            baos.write(bytes)
            cpEntries.add(baos.toByteArray())
            return cpEntries.size
        }
        fun addU2Entry(tag: Int, v: Int): Int {
            cpEntries.add(byteArrayOf(tag.toByte(), ((v ushr 8) and 0xFF).toByte(), (v and 0xFF).toByte()))
            return cpEntries.size
        }
        fun addU2U2Entry(tag: Int, a: Int, b: Int): Int {
            cpEntries.add(
                byteArrayOf(
                    tag.toByte(),
                    ((a ushr 8) and 0xFF).toByte(),
                    (a and 0xFF).toByte(),
                    ((b ushr 8) and 0xFF).toByte(),
                    (b and 0xFF).toByte()
                )
            )
            return cpEntries.size
        }

        val thisName = addUtf8("oshi/util/FileUtil")
        val superName = addUtf8("java/lang/Object")
        val loggerName = addUtf8("org/slf4j/Logger")
        val warnName = addUtf8("warn")
        val debugName = addUtf8("debug")
        val logDesc = addUtf8("(Ljava/lang/String;Ljava/lang/Object;)V")
        val missingUtf8 = addUtf8("File not found or not readable: {}")
        val otherUtf8 = addUtf8("Configuration conflict: {}")
        val methodName = addUtf8("readFile")
        val methodDesc = addUtf8("(Ljava/lang/String;)V")
        val codeUtf8 = addUtf8("Code")

        val thisCls = addU2Entry(7, thisName)
        val superCls = addU2Entry(7, superName)
        val loggerCls = addU2Entry(7, loggerName)
        val warnNat = addU2U2Entry(12, warnName, logDesc)
        val debugNat = addU2U2Entry(12, debugName, logDesc)
        val warnRef = addU2U2Entry(11, loggerCls, warnNat)
        val debugRef = addU2U2Entry(11, loggerCls, debugNat)
        val missingStr = addU2Entry(8, missingUtf8)
        val otherStr = addU2Entry(8, otherUtf8)

        // Code: aconst_null; ldc missingStr; aload_0; invokeinterface warnRef; aconst_null; ldc otherStr; aload_0; invokeinterface warnRef; return
        val bytecode = byteArrayOf(
            0x01,
            0x12, missingStr.toByte(),
            0x2a,
            0xb9.toByte(), ((warnRef ushr 8) and 0xFF).toByte(), (warnRef and 0xFF).toByte(), 0x03, 0x00,
            0x01,
            0x12, otherStr.toByte(),
            0x2a,
            0xb9.toByte(), ((warnRef ushr 8) and 0xFF).toByte(), (warnRef and 0xFF).toByte(), 0x03, 0x00,
            0xb1.toByte()
        )

        val baos = ByteArrayOutputStream()
        fun writeU2(v: Int) {
            baos.write((v ushr 8) and 0xFF)
            baos.write(v and 0xFF)
        }
        fun writeU4(v: Int) {
            baos.write((v ushr 24) and 0xFF)
            baos.write((v ushr 16) and 0xFF)
            baos.write((v ushr 8) and 0xFF)
            baos.write(v and 0xFF)
        }
        baos.write(byteArrayOf(0xCA.toByte(), 0xFE.toByte(), 0xBA.toByte(), 0xBE.toByte()))
        writeU2(0)
        writeU2(52)
        writeU2(cpEntries.size + 1)
        for (e in cpEntries) baos.write(e)
        writeU2(0x0021)
        writeU2(thisCls)
        writeU2(superCls)
        writeU2(0) // interfaces
        writeU2(0) // fields
        writeU2(1) // methods
        writeU2(0x0009) // public static
        writeU2(methodName)
        writeU2(methodDesc)
        writeU2(1) // attributes on method
        writeU2(codeUtf8)
        writeU4(12 + bytecode.size)
        writeU2(3) // max_stack
        writeU2(1) // max_locals
        writeU4(bytecode.size)
        val codeArrayStart = baos.size()
        baos.write(bytecode)
        writeU2(0) // exception_table_length
        writeU2(0) // code attributes
        writeU2(0) // class attributes

        val patched = DomreiGameEngine.downgradeOshiLoggerWarnToDebug(
            baos.toByteArray(),
            "File not found or not readable"
        )
        assertNotNull(patched)
        // First invokeinterface (offset +4 in bytecode) must be rewritten to debugRef
        val firstRef = ((patched!![codeArrayStart + 5].toInt() and 0xFF) shl 8) or
            (patched[codeArrayStart + 6].toInt() and 0xFF)
        assertEquals(debugRef, firstRef)
        // Second invokeinterface (offset +13 -> ref bytes at +14,+15) for unrelated conflict warning must stay warnRef
        val secondRef = ((patched[codeArrayStart + 14].toInt() and 0xFF) shl 8) or
            (patched[codeArrayStart + 15].toInt() and 0xFF)
        assertEquals(warnRef, secondRef)
    }

    @Test
    fun `JdkManager prioritizes canonical JRE native dirs and skips empty directories`() {
        val tempRoot = Files.createTempDirectory("domrei_jre_path_opt").toFile()
        try {
            val jdkManager = JdkManager(tempRoot)
            val jreHome = jdkManager.getRuntimeStorageDir(JavaRuntimeVersion.JRE_21)
            File(jreHome, "bin").mkdirs()
            val javaBin = File(jreHome, "bin/java").apply { writeText("#!/bin/sh") }
            val emptyLib = File(jreHome, "lib").apply { mkdirs() }
            val jliDir = File(jreHome, "lib/jli").apply { mkdirs() }
            val serverDir = File(jreHome, "lib/server").apply { mkdirs() }
            File(jliDir, "libjli.so").writeBytes(byteArrayOf(1))
            File(serverDir, "libjvm.so").writeBytes(byteArrayOf(2))
            File(jreHome, ".domrei_runtime_version").writeText("2")

            // Symlink jre/lib/server -> ../lib/server should be deduplicated by canonical path
            val jreServerLink = File(jreHome, "jre/lib/aarch64/server").apply { parentFile?.mkdirs() }
            runCatching { Files.createSymbolicLink(jreServerLink.toPath(), serverDir.toPath()) }

            val installed = jdkManager.getInstalledRuntime(JavaRuntimeVersion.JRE_21, RuntimeAbi.ARM64)
            assertNotNull(installed)
            assertTrue(javaBin.canExecute())
            val dirPaths = installed!!.libraryDirs.map { it.canonicalPath }
            // Empty lib dir excluded; jli and server preserved without symlink duplicates
            assertFalse(dirPaths.contains(emptyLib.canonicalPath))
            assertEquals(listOf(jliDir.canonicalPath, serverDir.canonicalPath), dirPaths)
        } finally {
            tempRoot.deleteRecursively()
        }
    }
}
