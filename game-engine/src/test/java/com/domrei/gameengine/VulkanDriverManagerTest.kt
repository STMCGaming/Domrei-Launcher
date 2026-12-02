package com.domrei.gameengine

import com.domrei.gameengine.log.EngineLogManager
import com.domrei.gameengine.renderer.PreparedRenderer
import com.domrei.gameengine.renderer.RendererManager
import com.domrei.gameengine.renderer.RendererType
import com.domrei.gameengine.renderer.VulkanDriverManager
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.FileOutputStream
import java.nio.file.Files
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class VulkanDriverManagerTest {

    @Test
    fun `VulkanDriverManager imports Adrenotools driver zip, generates icd json, selects, and deletes`() {
        val tempRoot = Files.createTempDirectory("domrei_vk_driver_test").toFile()
        try {
            val manager = VulkanDriverManager(externalDriversDir = tempRoot)

            // Default option is present initially
            val initial = manager.getAvailableDrivers()
            assertEquals(1, initial.size)
            assertTrue(initial.first().isDefault)
            assertNull(manager.getSelectedDriver())

            // Create synthetic Adrenotools Turnip driver.zip
            val driverZip = File(tempRoot, "turnip_v25.zip")
            ZipOutputStream(FileOutputStream(driverZip)).use { zip ->
                val metaJson = """
                    {
                        "schemaVersion": 1,
                        "name": "Mesa Turnip v25.0.0",
                        "description": "Adreno 7xx/8xx Turnip driver",
                        "author": "Kimchi",
                        "driverVersion": "25.0.0-R1",
                        "libraryName": "vulkan.adreno.so"
                    }
                """.trimIndent()
                zip.putNextEntry(ZipEntry("meta.json"))
                zip.write(metaJson.toByteArray())
                zip.closeEntry()

                zip.putNextEntry(ZipEntry("vulkan.adreno.so"))
                zip.write(byteArrayOf(0x7F, 'E'.code.toByte(), 'L'.code.toByte(), 'F'.code.toByte()))
                zip.closeEntry()
            }

            val imported = manager.importDriverZip(driverZip, originalName = "turnip_v25.zip", abi = RuntimeAbi.ARM64).getOrThrow()
            assertEquals("Mesa Turnip v25.0.0", imported.displayName)
            assertEquals("25.0.0-R1", imported.driverVersion)
            assertEquals("Kimchi", imported.author)
            assertEquals("vulkan.adreno.so", imported.libraryName)
            assertTrue(imported.primaryLibFile.isFile)
            assertFalse("Extracted .so must be read-only for Android DCL", imported.primaryLibFile.canWrite())
            assertTrue(imported.primaryLibFile.canExecute())
            assertTrue(imported.icdFile.isFile)

            val icdJson = JSONObject(imported.icdFile.readText())
            assertEquals(
                imported.primaryLibFile.absolutePath,
                icdJson.getJSONObject("ICD").getString("library_path"),
            )

            // Selected automatically after import and persisted
            val selected = manager.getSelectedDriverDescriptor()
            assertEquals(imported.id, selected.id)
            assertFalse(selected.isDefault)
            assertEquals(2, manager.getAvailableDrivers().size)

            // Deleting reverts back to default option cleanly
            assertTrue(manager.deleteDriver(imported.id))
            assertEquals(VulkanDriverManager.DEFAULT_DRIVER_ID, manager.getSelectedDriverDescriptor().id)
            assertNull(manager.getSelectedDriver())
            assertEquals(1, manager.getAvailableDrivers().size)
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun `VulkanDriverManager supports plain so zip and rejects zip without shared libraries`() {
        val tempRoot = Files.createTempDirectory("domrei_vk_plain_test").toFile()
        try {
            val manager = VulkanDriverManager(externalDriversDir = tempRoot)

            val invalidZip = File(tempRoot, "empty.zip")
            ZipOutputStream(FileOutputStream(invalidZip)).use { zip ->
                zip.putNextEntry(ZipEntry("README.txt"))
                zip.write("not a driver".toByteArray())
                zip.closeEntry()
            }
            assertTrue(manager.importDriverZip(invalidZip, originalName = "empty.zip").isFailure)

            val plainZip = File(tempRoot, "my_turnip_driver.zip")
            ZipOutputStream(FileOutputStream(plainZip)).use { zip ->
                zip.putNextEntry(ZipEntry("lib/arm64-v8a/libvulkan_freedreno.so"))
                zip.write(byteArrayOf(1, 2, 3, 4))
                zip.closeEntry()
            }
            val imported = manager.importDriverZip(plainZip, originalName = "my_turnip_driver.zip", abi = RuntimeAbi.ARM64).getOrThrow()
            assertEquals("my_turnip_driver", imported.displayName)
            assertEquals("libvulkan_freedreno.so", imported.libraryName)
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun `DomreiGameEngine injects custom Vulkan driver only when useSystemVulkanDriver is false`() {
        val tempRoot = Files.createTempDirectory("domrei_vk_spec_test").toFile()
        try {
            val jdkManager = JdkManager(File(tempRoot, "runtimes"))
            val rendererManager = RendererManager(File(tempRoot, "renderers"))
            val vkManager = VulkanDriverManager(File(tempRoot, "vulkan_drivers"))
            val engine = DomreiGameEngine(
                jdkManager = jdkManager,
                rendererManager = rendererManager,
                logManager = EngineLogManager(File(tempRoot, "logs")),
                vulkanDriverManager = vkManager,
            )

            val driverDir = File(tempRoot, "vulkan_drivers/custom").apply { mkdirs() }
            val driverSo = File(driverDir, "vulkan.adreno.so").apply { writeBytes(byteArrayOf(1, 2)) }
            val icdFile = File(driverDir, "icd.json").apply { writeText("{}") }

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
            val zinkSo = File(tempRoot, "renderers/opengles3_desktopgl_zink_kopper/arm64-v8a/libglxshim.so").apply {
                parentFile?.mkdirs()
                writeBytes(byteArrayOf(1))
            }
            val renderer = PreparedRenderer(
                type = RendererType.KOPPER_ZINK,
                nativeLibFile = zinkSo,
                nativeLibDir = zinkSo.parentFile!!,
                configFile = null,
                environmentVars = emptyMap(),
                jvmSystemProperties = emptyMap(),
            )
            val baseJson = JSONObject("""{"id":"1.21.4","mainClass":"net.minecraft.client.main.Main","assetIndex":{"id":"19"},"libraries":[]}""")

            // 1. Custom Vulkan driver active when useSystemVulkanDriver = false
            val customReq = GameLaunchRequest(
                instanceName = "CustomVk",
                minecraftVersion = "1.21.4",
                minecraftRootDir = File(tempRoot, "mc"),
                instanceGameDir = File(tempRoot, "mc/gamedir"),
                useSystemVulkanDriver = false,
                vulkanDriverLibPath = driverSo.absolutePath,
                vulkanIcdPath = icdFile.absolutePath,
            )
            val customSpec = engine.buildLaunchSpecFromJson(customReq, baseJson, null, runtime, renderer)
            assertEquals(driverSo.absolutePath, customSpec.environment["DOMREI_CUSTOM_VULKAN_LIB"])
            assertEquals(icdFile.absolutePath, customSpec.environment["VK_ICD_FILENAMES"])
            assertEquals(icdFile.absolutePath, customSpec.environment["VK_DRIVER_FILES"])
            assertTrue(customSpec.environment["LD_LIBRARY_PATH"].orEmpty().contains(driverDir.absolutePath))

            val roundTrip = DomreiJvmService.deserializeLaunchSpec(DomreiJvmService.serializeLaunchSpec(customSpec))
            assertNotNull(roundTrip)
            assertEquals(driverSo.absolutePath, roundTrip.vulkanDriverLibPath)
            assertEquals(icdFile.absolutePath, roundTrip.vulkanIcdPath)

            // 2. System Vulkan driver overrides custom Vulkan driver when enabled
            val systemReq = customReq.copy(useSystemVulkanDriver = true)
            val systemSpec = engine.buildLaunchSpecFromJson(systemReq, baseJson, null, runtime, renderer)
            assertEquals("1", systemSpec.environment["DOMREI_SYSTEM_VULKAN"])
            assertNull(systemSpec.vulkanDriverLibPath)
            assertFalse(systemSpec.environment.containsKey("VK_ICD_FILENAMES"))

            // 3. DomreiJliRunner custom Vulkan resolution and auxiliary preload filtering
            assertEquals(driverSo, DomreiJliRunner.resolveCustomVulkanDriverFile(customSpec))
            assertNull(DomreiJliRunner.resolveCustomVulkanDriverFile(systemSpec))

            val bundledTurnip = File(tempRoot, "renderers/opengles3_desktopgl_zink_kopper/arm64-v8a/libvulkan_freedreno.so").apply {
                parentFile?.mkdirs()
                writeBytes(byteArrayOf(1))
            }
            val auxLib = File(tempRoot, "renderers/opengles3_desktopgl_zink_kopper/arm64-v8a/libglapi.so").apply {
                writeBytes(byteArrayOf(1))
            }
            assertFalse(
                DomreiJliRunner.shouldPreloadAuxiliaryLib(
                    file = bundledTurnip,
                    skipBundledVulkanPreload = true,
                    alreadyPreloadedPaths = emptySet()
                )
            )
            assertTrue(
                DomreiJliRunner.shouldPreloadAuxiliaryLib(
                    file = auxLib,
                    skipBundledVulkanPreload = true,
                    alreadyPreloadedPaths = emptySet(),
                    excludedFile = zinkSo
                )
            )
            assertFalse(
                DomreiJliRunner.shouldPreloadAuxiliaryLib(
                    file = auxLib,
                    skipBundledVulkanPreload = true,
                    alreadyPreloadedPaths = setOf(auxLib.absolutePath)
                )
            )
            assertFalse(
                DomreiJliRunner.shouldPreloadAuxiliaryLib(
                    file = zinkSo,
                    skipBundledVulkanPreload = false,
                    alreadyPreloadedPaths = emptySet(),
                    excludedFile = zinkSo
                )
            )
        } finally {
            tempRoot.deleteRecursively()
        }
    }
}
