package com.domrei.gameengine

import com.domrei.gameengine.renderer.PluginConfigData
import com.domrei.gameengine.renderer.PreparedRenderer
import com.domrei.gameengine.renderer.RendererConfigCustomizable
import com.domrei.gameengine.renderer.RendererConfigOption
import com.domrei.gameengine.renderer.RendererConfigSelectable
import com.domrei.gameengine.renderer.RendererConfigSpec
import com.domrei.gameengine.renderer.RendererConfigToggleable
import com.domrei.gameengine.renderer.RendererDescriptor
import com.domrei.gameengine.renderer.RendererManager
import com.domrei.gameengine.renderer.RendererPlugin
import com.domrei.gameengine.renderer.RendererType
import com.domrei.gameengine.runtime.DomreiJvmService
import com.domrei.gameengine.runtime.InstalledJavaRuntime
import com.domrei.gameengine.runtime.JavaRuntimeVersion
import com.domrei.gameengine.runtime.RuntimeAbi
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.FileOutputStream
import java.nio.file.Files
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class RendererPluginTest {

    @Test
    fun `PluginConfigData parses ZalithLauncher2 fclPlugin_V2 JSON with Normal, Selectable, Toggleable, and Customizable envs`() {
        val fclJson = """
            {
                "displayName": "Zalith Custom Renderer",
                "rendererId": "zalith_custom",
                "rendererGLPath": "**|libGL_custom.so",
                "rendererEGLPath": "**|libEGL_custom.so",
                "dlopenLibPaths": ["**|libdep_one.so", "**|libdep_two.so"],
                "minMCVer": "1.16.5",
                "maxMCVer": "1.21.4",
                "env": [
                    {
                        "type": "NormalEnv",
                        "key": "LIB_MESA_NAME",
                        "value": "**|libMesa.so"
                    },
                    {
                        "type": "SelectableEnv",
                        "key": "GL_VERSION",
                        "check": false,
                        "title": { "key": "title_gl_version" },
                        "items": {
                            "defaultValue": "4.6",
                            "values": ["3.3", "4.3", "4.6"]
                        }
                    },
                    {
                        "type": "ToggleableEnv",
                        "key": "ENABLE_FAST_MATH",
                        "value": "1",
                        "toggle": true,
                        "title": { "resName": "title_enable_fast_math" },
                        "description": "Enables aggressive math optimizations"
                    },
                    {
                        "type": "CustomizableEnv",
                        "key": "CUSTOM_SHADER_CACHE",
                        "title": { "key": "title_shader_cache" },
                        "defaultValue": "64"
                    }
                ],
                "jvmArgs": [
                    "-Dvirgl.debug=true",
                    "-Dvirgl.threads=4"
                ]
            }
        """.trimIndent()

        val mockStrings = mapOf(
            "title_gl_version" to "OpenGL Version",
            "title_shader_cache" to "Shader Cache MB"
        )
        val parsed = PluginConfigData.parse(
            jsonStr = fclJson,
            fallbackId = "fallback",
            fallbackName = "Fallback",
            resolveText = { key -> mockStrings[key] }
        )

        assertEquals("zalith_custom", parsed.id)
        assertEquals("Zalith Custom Renderer", parsed.displayName)
        assertEquals("libGL_custom.so", parsed.glLibFileName)
        assertEquals("libEGL_custom.so", parsed.eglLibFileName)
        assertEquals(listOf("**|libdep_one.so", "**|libdep_two.so"), parsed.dlopenLibPaths)
        assertEquals("**|libMesa.so", parsed.environment["LIB_MESA_NAME"])
        assertEquals("true", parsed.jvmProperties["virgl.debug"])
        assertEquals("4", parsed.jvmProperties["virgl.threads"])
        assertEquals("1.16.5", parsed.minMcVer)
        assertEquals("1.21.4", parsed.maxMcVer)

        assertTrue(parsed.configSpec.isNotEmpty)
        assertEquals(1, parsed.configSpec.selectables.size)
        val sel = parsed.configSpec.selectables[0]
        assertEquals("GL_VERSION", sel.key)
        assertEquals("OpenGL Version", sel.title)
        assertEquals("4.6", sel.defaultValue)
        assertTrue(sel.checkBeforeUsage)
        assertFalse(sel.defaultChecked)
        assertEquals(listOf("4.6", "3.3", "4.3"), sel.options)

        assertEquals(1, parsed.configSpec.toggleables.size)
        val tog = parsed.configSpec.toggleables[0]
        assertEquals("ENABLE_FAST_MATH", tog.key)
        assertEquals("Enable Fast Math", tog.title)
        assertEquals("1", tog.value)
        assertTrue(tog.defaultEnabled)
        assertEquals("Enables aggressive math optimizations", tog.description)

        assertEquals(1, parsed.configSpec.customizables.size)
        val custom = parsed.configSpec.customizables[0]
        assertEquals("CUSTOM_SHADER_CACHE", custom.key)
        assertEquals("Shader Cache MB", custom.title)
        assertEquals("64", custom.defaultValue)

        val fakeNativeDir = File("/data/app/plugin/lib/arm64")
        val resolved = parsed.resolveNativePaths(fakeNativeDir)
        assertEquals(File(fakeNativeDir, "libdep_one.so").absolutePath, resolved.dlopenLibPaths[0])
        assertEquals(File(fakeNativeDir, "libMesa.so").absolutePath, resolved.environment["LIB_MESA_NAME"])
    }

    @Test
    fun `RendererManager exposes 6 built-in renderers without MobileGlues and builds proper URLs and env`() {
        val tempRoot = Files.createTempDirectory("zl2_builtin_renderers_test").toFile()
        try {
            val manager = RendererManager(externalRenderersDir = tempRoot, appContext = null)
            val available = manager.getAvailableRenderers()

            assertEquals(RendererType.builtInRenderers.size, available.size)
            val ids = available.map { it.id }
            assertEquals(
                listOf(
                    RendererType.KRYPTON_WRAPPER.id,
                    RendererType.GL4ES.id,
                    RendererType.KOPPER_ZINK.id,
                    RendererType.FREEDRENO.id,
                    RendererType.PANFROST.id,
                    RendererType.VIRGL.id
                ),
                ids
            )
            assertFalse(ids.contains(RendererType.MOBILE_GLUES.id))

            assertEquals(
                "https://raw.githubusercontent.com/ZalithLauncher/ZalithLauncher2/main/ZalithLauncher/libs/kopper-zink-release.aar",
                manager.buildRendererAarUrl(RendererType.KOPPER_ZINK)
            )
            assertEquals(
                "https://raw.githubusercontent.com/ZalithLauncher/ZalithLauncher2/main/ZalithLauncher/src/main/jniLibs/arm64-v8a/libOSMesa_8.so",
                manager.buildRendererDirectSoUrl("libOSMesa_8.so", RuntimeAbi.ARM64)
            )
            assertEquals(
                "https://raw.githubusercontent.com/ZalithLauncher/ZalithLauncher2/main/ZalithLauncher/src/main/jniLibs/arm64-v8a/libgl4es_114.so",
                manager.buildRendererDirectSoUrl("libgl4es_114.so", RuntimeAbi.ARM64)
            )

            // Kopper Zink environment
            val kopperLib = File(tempRoot, "kopper/libglxshim.so").apply { parentFile?.mkdirs(); writeText("so") }
            val kopperEnv = manager.buildRendererEnvironment(RendererType.KOPPER_ZINK, kopperLib)
            assertFalse(kopperEnv.containsKey("POJAV_RENDERER"))
            assertEquals("opengles3_desktopgl_zink_kopper", kopperEnv["DOMREI_RENDERER"])
            assertEquals("libEGL_mesa.so", kopperEnv["LIBGL_EGL"])
            assertEquals(kopperLib.parentFile?.absolutePath, kopperEnv["LIBGL_DRIVERS_PATH"])
            assertEquals("zink", kopperEnv["GALLIUM_DRIVER"])
            assertEquals("zink", kopperEnv["MESA_LOADER_DRIVER_OVERRIDE"])
            assertEquals("4.6", kopperEnv["MESA_GL_VERSION_OVERRIDE"])
            assertEquals("460", kopperEnv["MESA_GLSL_VERSION_OVERRIDE"])

            // GL4ES environment
            val gl4esLib = File(tempRoot, "gl4es/libgl4es_114.so").apply { parentFile?.mkdirs(); writeText("so") }
            val gl4esEnv = manager.buildRendererEnvironment(RendererType.GL4ES, gl4esLib)
            assertEquals("opengles2", gl4esEnv["DOMREI_RENDERER"])
            assertEquals("2", gl4esEnv["LIBGL_ES"])
            assertEquals("1", gl4esEnv["LIBGL_NORMALIZE"])

            // Freedreno environment
            val freedrenoLib = File(tempRoot, "freedreno/libOSMesa_8.so").apply { parentFile?.mkdirs(); writeText("so") }
            val freedrenoEnv = manager.buildRendererEnvironment(RendererType.FREEDRENO, freedrenoLib)
            assertEquals("gallium_freedreno", freedrenoEnv["DOMREI_RENDERER"])
            assertEquals("freedreno", freedrenoEnv["GALLIUM_DRIVER"])
            assertEquals("kgsl", freedrenoEnv["MESA_LOADER_DRIVER_OVERRIDE"])
            assertEquals(freedrenoLib.absolutePath, freedrenoEnv["LIB_MESA_NAME"])

            // Panfrost environment
            val panfrostLib = File(tempRoot, "panfrost/libOSMesa_2300d.so").apply { parentFile?.mkdirs(); writeText("so") }
            val panfrostEnv = manager.buildRendererEnvironment(RendererType.PANFROST, panfrostLib)
            assertEquals("gallium_panfrost", panfrostEnv["DOMREI_RENDERER"])
            assertEquals("panfrost", panfrostEnv["GALLIUM_DRIVER"])
            assertEquals("1", panfrostEnv["MESA_DISK_CACHE_SINGLE_FILE"])

            // VirGL environment
            val virglLib = File(tempRoot, "virgl/libOSMesa_2121.so").apply { parentFile?.mkdirs(); writeText("so") }
            val virglEnv = manager.buildRendererEnvironment(RendererType.VIRGL, virglLib)
            assertEquals("gallium_virgl", virglEnv["DOMREI_RENDERER"])
            assertEquals("virpipe", virglEnv["GALLIUM_DRIVER"])
            assertTrue(virglEnv["VTEST_SOCKET_NAME"].orEmpty().endsWith(".virgl_test"))
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun `RendererManager imports, selects, configures, prepares, and deletes plugin archives`() = runBlocking {
        val tempRoot = Files.createTempDirectory("renderer_mgr_plugin_test").toFile()
        try {
            val externalDir = File(tempRoot, "renderers").apply { mkdirs() }
            val manager = RendererManager(externalRenderersDir = externalDir, appContext = null)

            val zipFile = File(tempRoot, "virgl_plugin.zip")
            ZipOutputStream(FileOutputStream(zipFile)).use { out ->
                out.putNextEntry(ZipEntry("lib/arm64-v8a/libGL_v.so"))
                out.write("binary data".toByteArray())
                out.closeEntry()

                out.putNextEntry(ZipEntry("lib/arm64-v8a/libvirglrenderer.so"))
                out.write("binary dep".toByteArray())
                out.closeEntry()

                out.putNextEntry(ZipEntry("plugin.json"))
                val config = """
                    {
                        "rendererId": "virgl",
                        "displayName": "VirGL Fast",
                        "rendererGLPath": "libGL_v.so",
                        "rendererEGLPath": "libEGL.so",
                        "dlopenLibPaths": ["**|libvirglrenderer.so"],
                        "env": [
                            { "key": "GALLIUM_DRIVER", "value": "virpipe" },
                            {
                                "key": "VIRGL_PRESET",
                                "items": ["Fast", "Balanced", "Quality"],
                                "title": "VirGL Preset",
                                "defaultValue": "Balanced"
                            },
                            {
                                "key": "VIRGL_ENABLE_DEBUG",
                                "value": "1",
                                "toggle": false,
                                "title": "Enable VirGL Debug"
                            }
                        ]
                    }
                """.trimIndent()
                out.write(config.toByteArray())
                out.closeEntry()
            }

            val imported = manager.importPlugin(zipFile, originalName = "virgl_plugin.zip").getOrThrow()
            assertEquals("virgl", imported.id)
            assertEquals("VirGL Fast", imported.displayName)
            assertEquals("libGL_v.so", imported.glLibFileName)
            assertEquals("virpipe", imported.environment["GALLIUM_DRIVER"])

            val available = manager.getAvailableRenderers()
            val pluginDesc = available.first { it.id == "plugin:virgl" }
            manager.setSelectedRenderer(pluginDesc)
            assertEquals("virgl", manager.getSelectedRendererDescriptor().pluginInfo?.id)
            assertEquals("VirGL Fast", manager.getSelectedRendererDisplayName())

            val spec = manager.getRendererConfigSpec(pluginDesc)
            assertTrue(spec.isNotEmpty)
            val state = manager.getRendererConfigState(pluginDesc)
            assertEquals("Balanced", state.selectedValues["VIRGL_PRESET"])
            assertEquals(false, state.toggledKeys["VIRGL_ENABLE_DEBUG"])

            val updatedState = state.copy(
                selectedValues = mapOf("VIRGL_PRESET" to "Fast"),
                toggledKeys = mapOf("VIRGL_ENABLE_DEBUG" to true)
            )
            manager.saveRendererConfigState(pluginDesc, updatedState)

            val prepared = manager.prepareRenderer(
                descriptor = pluginDesc,
                abi = RuntimeAbi.ARM64
            ).getOrThrow()
            assertNotNull(prepared)
            assertEquals(RendererType.CUSTOM_PLUGIN, prepared.type)
            assertEquals("VirGL Fast", prepared.customDisplayName)
            assertEquals("virpipe", prepared.environmentVars["GALLIUM_DRIVER"])
            assertEquals("virgl", prepared.environmentVars["DOMREI_RENDERER"])
            assertEquals("Fast", prepared.environmentVars["VIRGL_PRESET"])
            assertEquals("1", prepared.environmentVars["VIRGL_ENABLE_DEBUG"])
            assertFalse(prepared.environmentVars.containsKey("POJAV_RENDERER"))
            assertTrue(prepared.dlopenLibPaths.any { it.endsWith("libvirglrenderer.so") })

            assertTrue(manager.deletePlugin("virgl"))
            val afterDelete = manager.getAvailableRenderers()
            assertFalse(afterDelete.any { it.id == "plugin:virgl" })
            assertEquals(RendererType.KRYPTON_WRAPPER.displayName, manager.getSelectedRendererDisplayName())
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun `RendererManager exposes dynamic plugin configSpec from plugin metadata without hardcoded per-renderer specs`() = runBlocking {
        val tempRoot = Files.createTempDirectory("dynamic_config_spec_test").toFile()
        try {
            val manager = RendererManager(externalRenderersDir = tempRoot, appContext = null)

            // Built-in renderers do not have hardcoded plugin config specs
            val kryptonSpec = manager.getRendererConfigSpec(RendererDescriptor.fromBuiltIn(RendererType.KRYPTON_WRAPPER))
            assertTrue(kryptonSpec.isEmpty)

            val zinkSpec = manager.getRendererConfigSpec(RendererDescriptor.fromBuiltIn(RendererType.KOPPER_ZINK))
            assertTrue(zinkSpec.isEmpty)

            // A plugin with no declared configSpec (e.g., standalone-configured MobileGlues app) has empty spec
            val mgPluginDir = File(tempRoot, "mg_plugin").apply { mkdirs() }
            val mgGlLib = File(mgPluginDir, "libmobileglues.so").apply { writeText("mg") }
            val mgPlugin = RendererPlugin(
                id = "com.fcl.plugin.mobileglues",
                displayName = "MobileGlues",
                glLibFileName = "libmobileglues.so",
                eglLibFileName = "libmobileglues.so",
                nativeLibDir = mgPluginDir,
                primaryLibFile = mgGlLib,
                sourcePackage = "com.fcl.plugin.mobileglues"
            )
            val mgPluginDesc = RendererDescriptor.fromPlugin(mgPlugin)
            val mgPluginSpec = manager.getRendererConfigSpec(mgPluginDesc)
            assertTrue(mgPluginSpec.isEmpty)
            assertTrue(manager.getEffectiveEnvironment(mgPluginDesc).isEmpty())

            val preparedMg = manager.preparePluginRenderer(
                plugin = mgPlugin,
                abi = RuntimeAbi.ARM64
            ).getOrThrow()
            assertFalse(preparedMg.environmentVars.containsKey("MG_DIR_PATH"))
            assertFalse(File(tempRoot, "mobileglues/mg_config.json").exists())
            assertFalse(File(tempRoot, "mobileglues/config.json").exists())

            // Any plugin declaring its own configSpec exposes it dynamically
            val customSpec = RendererConfigSpec(
                selectables = listOf(
                    RendererConfigSelectable(
                        key = "CUSTOM_BACKEND",
                        title = "Graphics Backend",
                        options = listOf("GLES", "Vulkan"),
                        defaultValue = "GLES"
                    )
                ),
                toggleables = listOf(
                    RendererConfigToggleable(
                        key = "CUSTOM_FAST_MODE",
                        title = "Fast Mode",
                        value = "1",
                        defaultEnabled = false,
                        disabledValue = "0"
                    )
                ),
                customizables = listOf(
                    RendererConfigCustomizable(
                        key = "CUSTOM_CACHE_MB",
                        title = "Cache Size",
                        defaultValue = "64",
                        isNumber = true
                    )
                )
            )
            val customPlugin = RendererPlugin(
                id = "com.example.customplugin",
                displayName = "Custom Dynamic Plugin",
                nativeLibDir = mgPluginDir,
                primaryLibFile = mgGlLib,
                configSpec = customSpec,
                isConfigurable = true
            )
            val customDesc = RendererDescriptor.fromPlugin(customPlugin)
            val resolvedSpec = manager.getRendererConfigSpec(customDesc)
            assertEquals(customSpec, resolvedSpec)

            val initial = manager.getRendererConfigState(customDesc)
            val modified = initial.copy(
                selectedValues = initial.selectedValues + ("CUSTOM_BACKEND" to "Vulkan"),
                toggledKeys = initial.toggledKeys + ("CUSTOM_FAST_MODE" to true),
                customValues = initial.customValues + ("CUSTOM_CACHE_MB" to "256")
            )
            manager.saveRendererConfigState(customDesc, modified)
            val env = manager.getEffectiveEnvironment(customDesc)
            assertEquals("Vulkan", env["CUSTOM_BACKEND"])
            assertEquals("1", env["CUSTOM_FAST_MODE"])
            assertEquals("256", env["CUSTOM_CACHE_MB"])
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun `DomreiJvmService serializes dlopenLibPaths and customDisplayName for plugins`() {
        val tempRoot = Files.createTempDirectory("jvm_service_plugin_roundtrip").toFile()
        try {
            val fakeJava = File(tempRoot, "runtimes/jre-21/bin/java").apply { parentFile?.mkdirs(); writeText("sh") }
            val fakeJvm = File(tempRoot, "runtimes/jre-21/lib/server/libjvm.so").apply { parentFile?.mkdirs(); writeBytes(byteArrayOf(1)) }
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
            val pluginLib = File(tempRoot, "plugin/libglxshim.so").apply { parentFile?.mkdirs(); writeBytes(byteArrayOf(1)) }
            val prepared = PreparedRenderer(
                type = RendererType.CUSTOM_PLUGIN,
                nativeLibFile = pluginLib,
                nativeLibDir = pluginLib.parentFile!!,
                configFile = null,
                environmentVars = mapOf("DOMREI_RENDERER" to "kopper_plugin"),
                jvmSystemProperties = mapOf("org.lwjgl.opengl.libname" to "libglxshim.so"),
                dlopenLibPaths = listOf("/data/plugin/libcutils.so", "/data/plugin/libglapi.so"),
                customDisplayName = "Custom Kopper Plugin"
            )
            val spec = MinecraftLaunchSpec(
                instanceName = "Test",
                versionId = "1.21.4",
                minecraftVersion = "1.21.4",
                mainClass = "net.minecraft.client.main.Main",
                assetIndexId = "19",
                runtime = runtime,
                renderer = prepared,
                gameDir = File(tempRoot, "game"),
                assetsDir = File(tempRoot, "assets"),
                nativesDir = File(tempRoot, "natives"),
                classpathEntries = emptyList(),
                jvmArguments = listOf("-Xmx2G"),
                gameArguments = emptyList(),
                environment = mapOf("DOMREI_RENDERER" to "kopper_plugin")
            )
            val serialized = DomreiJvmService.serializeLaunchSpec(spec)
            val roundTripped = DomreiJvmService.deserializeLaunchSpec(serialized)
            assertEquals(RendererType.CUSTOM_PLUGIN, roundTripped.renderer.type)
            assertEquals("Custom Kopper Plugin", roundTripped.renderer.customDisplayName)
            assertEquals(listOf("/data/plugin/libcutils.so", "/data/plugin/libglapi.so"), roundTripped.renderer.dlopenLibPaths)
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun `RendererManager parses ZalithLauncher2 and FCL V1 plugin metadata with pojavEnv and dlopen`() {
        val nativeDir = File("/data/app/com.example.zink/lib/arm64")
        val plugin = RendererManager.parseV1PluginMetadata(
            pkgName = "com.example.zink",
            appLabel = "Zink APK",
            nativeDir = nativeDir,
            rendererMeta = "vulkan_zink:libglxshim.so:/libEGL_mesa.so",
            des = "Zink (External Plugin)",
            pojavEnv = "POJAV_RENDERER=opengles3_desktopgl_zink_kopper:GALLIUM_DRIVER=zink:DLOPEN=libcutils.so,libglapi.so:LIB_MESA_NAME=libOSMesa.so",
            minMcVer = "1.17",
            maxMcVer = "1.21.4"
        )
        assertNotNull(plugin)
        plugin!!
        assertEquals("com.example.zink", plugin.id)
        assertEquals("Zink (External Plugin)", plugin.displayName)
        assertEquals("libglxshim.so", plugin.glLibFileName)
        assertEquals("${nativeDir.absolutePath}/libEGL_mesa.so", plugin.eglLibFileName)
        assertEquals(listOf("libcutils.so", "libglapi.so"), plugin.dlopenLibPaths)
        assertEquals("${nativeDir.absolutePath}/libOSMesa.so", plugin.environment["LIB_MESA_NAME"])
        assertEquals("zink", plugin.environment["GALLIUM_DRIVER"])
        assertEquals("opengles3_desktopgl_zink_kopper", plugin.environment["DOMREI_RENDERER"])
        assertFalse(plugin.environment.containsKey("POJAV_RENDERER"))
        assertEquals("1.17", plugin.minMcVer)
        assertEquals("1.21.4", plugin.maxMcVer)
    }
}
