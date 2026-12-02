package com.domrei.gameengine.renderer

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import com.domrei.gameengine.runtime.RuntimeAbi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.ZipFile

/**
 * Manages built-in renderers (Krypton Wrapper, GL4ES, Kopper Zink, Freedreno,
 * Panfrost, VirGLRenderer), installed V1/V2 plugin APKs, imported plugin archives,
 * and Amethyst Android LWJGL 3.3.3 / 3.4.1 components.
 */
class RendererManager(
    val externalRenderersDir: File,
    private val internalExecRenderersDir: File = externalRenderersDir,
    private val appContext: Context? = null
) {
    constructor(context: Context) : this(
        externalRenderersDir = File(context.filesDir, "renderers"),
        internalExecRenderersDir = File(context.filesDir, "renderers"),
        appContext = context.applicationContext
    )

    private val preferenceFile: File
        get() = File(externalRenderersDir, "selected_renderer.txt")

    val pluginsDir: File
        get() = File(externalRenderersDir, "plugins").apply { mkdirs() }

    @Volatile
    private var cachedSystemPlugins: List<RendererPlugin>? = null

    @Volatile
    private var lastSystemPluginsScanNanos: Long = 0L

    /**
     * Returns all available renderers in unified descriptor order:
     * all built-in renderers followed by discovered plugins.
     */
    fun getAvailableRenderers(forcePluginScan: Boolean = false): List<RendererDescriptor> {
        val list = mutableListOf<RendererDescriptor>()
        for (builtIn in RendererType.builtInRenderers) {
            list.add(RendererDescriptor.fromBuiltIn(builtIn))
        }
        val plugins = getInstalledPlugins(forcePluginScan = forcePluginScan)
        for (plugin in plugins) {
            list.add(RendererDescriptor.fromPlugin(plugin))
        }
        return list
    }

    fun getSelectedRenderer(): RendererType {
        return getSelectedRendererDescriptor().effectiveType
    }

    fun getSelectedRendererDisplayName(): String {
        return getSelectedRendererDescriptor().displayName
    }

    fun getSelectedRendererDescriptor(): RendererDescriptor {
        val savedId = runCatching {
            if (preferenceFile.isFile) preferenceFile.readText().trim() else null
        }.getOrNull()
        if (savedId.isNullOrBlank()) {
            return RendererDescriptor.fromBuiltIn(RendererType.KRYPTON_WRAPPER)
        }
        // Fast path: avoid scanning installed PackageManager plugins when a built-in renderer is selected.
        RendererType.builtInRenderers.firstOrNull { it.id.equals(savedId, ignoreCase = true) }?.let {
            return RendererDescriptor.fromBuiltIn(it)
        }
        val all = getAvailableRenderers()
        return all.firstOrNull { it.id.equals(savedId, ignoreCase = true) }
            ?: all.firstOrNull {
                it.isPlugin && it.id.removePrefix("plugin:").equals(savedId.removePrefix("plugin:"), ignoreCase = true)
            }
            ?: RendererDescriptor.fromBuiltIn(RendererType.fromId(savedId))
    }

    fun setSelectedRenderer(type: RendererType) {
        externalRenderersDir.mkdirs()
        preferenceFile.writeText(type.id)
    }

    fun setSelectedRenderer(descriptor: RendererDescriptor) {
        externalRenderersDir.mkdirs()
        preferenceFile.writeText(descriptor.id)
    }

    fun setSelectedRenderer(id: String) {
        externalRenderersDir.mkdirs()
        preferenceFile.writeText(id)
    }

    fun getRendererConfigSpec(descriptor: RendererDescriptor): RendererConfigSpec {
        if (descriptor.isPlugin && descriptor.pluginInfo != null) {
            return descriptor.pluginInfo.configSpec
        }
        return RendererConfigSpec()
    }

    private fun getConfigStateFileForRenderer(rendererId: String): File {
        val safeId = rendererId.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        return File(externalRenderersDir, "config_state_${safeId}.json")
    }

    fun getRendererConfigState(descriptor: RendererDescriptor): RendererConfigState {
        val spec = getRendererConfigSpec(descriptor)
        val file = getConfigStateFileForRenderer(descriptor.id)
        val savedState = runCatching {
            if (file.isFile) {
                val json = JSONObject(file.readText())
                val selObj = json.optJSONObject("selectedValues") ?: JSONObject()
                val selMap = mutableMapOf<String, String>()
                val sKeys = selObj.keys()
                while (sKeys.hasNext()) {
                    val k = sKeys.next()
                    selMap[k] = selObj.optString(k)
                }

                val selEnabledObj = json.optJSONObject("selectedEnabled") ?: JSONObject()
                val selEnabledMap = mutableMapOf<String, Boolean>()
                val seKeys = selEnabledObj.keys()
                while (seKeys.hasNext()) {
                    val k = seKeys.next()
                    selEnabledMap[k] = selEnabledObj.optBoolean(k)
                }

                val togObj = json.optJSONObject("toggledKeys") ?: JSONObject()
                val togMap = mutableMapOf<String, Boolean>()
                val tKeys = togObj.keys()
                while (tKeys.hasNext()) {
                    val k = tKeys.next()
                    togMap[k] = togObj.optBoolean(k)
                }

                val customObj = json.optJSONObject("customValues") ?: JSONObject()
                val customMap = mutableMapOf<String, String>()
                val cKeys = customObj.keys()
                while (cKeys.hasNext()) {
                    val k = cKeys.next()
                    customMap[k] = customObj.optString(k)
                }

                RendererConfigState(
                    selectedValues = selMap,
                    selectedEnabled = selEnabledMap,
                    toggledKeys = togMap,
                    customValues = customMap
                )
            } else null
        }.getOrNull()

        val selMap = spec.selectables.associate {
            it.key to (savedState?.selectedValues?.get(it.key) ?: it.defaultValue)
        }
        val selEnabledMap = spec.selectables
            .filter { it.checkBeforeUsage }
            .associate {
                it.key to (savedState?.selectedEnabled?.get(it.key) ?: it.defaultChecked)
            }
        val togMap = spec.toggleables.associate {
            it.key to (savedState?.toggledKeys?.get(it.key) ?: it.defaultEnabled)
        }
        val customMap = spec.customizables.associate {
            it.key to (savedState?.customValues?.get(it.key) ?: it.defaultValue)
        }
        return RendererConfigState(
            selectedValues = selMap,
            selectedEnabled = selEnabledMap,
            toggledKeys = togMap,
            customValues = customMap
        )
    }

    fun saveRendererConfigState(descriptor: RendererDescriptor, state: RendererConfigState) {
        val file = getConfigStateFileForRenderer(descriptor.id)
        runCatching {
            externalRenderersDir.mkdirs()
            val json = JSONObject()
            json.put("selectedValues", JSONObject(state.selectedValues))
            json.put("selectedEnabled", JSONObject(state.selectedEnabled))
            json.put("toggledKeys", JSONObject(state.toggledKeys))
            json.put("customValues", JSONObject(state.customValues))
            file.writeText(json.toString(2))
        }
    }

    fun resetRendererConfigState(descriptor: RendererDescriptor): RendererConfigState {
        val file = getConfigStateFileForRenderer(descriptor.id)
        if (file.isFile) {
            file.delete()
        }
        return getRendererConfigState(descriptor)
    }

    fun getRendererConfigSummary(
        descriptor: RendererDescriptor,
        state: RendererConfigState = getRendererConfigState(descriptor)
    ): String {
        val spec = getRendererConfigSpec(descriptor)
        val primarySelectable = spec.selectables.firstOrNull()?.let { sel ->
            if (sel.checkBeforeUsage && state.selectedEnabled[sel.key] == false) null
            else {
                val value = state.selectedValues[sel.key] ?: sel.defaultValue
                sel.optionLabels[value] ?: value
            }
        }
        val firstEnabledToggle = spec.toggleables.firstOrNull {
            state.toggledKeys[it.key] ?: it.defaultEnabled
        }
        return when {
            primarySelectable != null -> primarySelectable
            firstEnabledToggle != null -> firstEnabledToggle.title
            spec.customizables.isNotEmpty() -> "${spec.customizables.size} custom"
            else -> "Default"
        }
    }

    fun getEffectiveEnvironment(
        descriptor: RendererDescriptor,
        state: RendererConfigState? = null
    ): Map<String, String> {
        val spec = getRendererConfigSpec(descriptor)
        val currentState = state ?: getRendererConfigState(descriptor)
        val env = linkedMapOf<String, String>()

        for (sel in spec.selectables) {
            if (sel.checkBeforeUsage && currentState.selectedEnabled[sel.key] == false) {
                continue
            }
            val value = currentState.selectedValues[sel.key] ?: sel.defaultValue
            if (value.isNotBlank()) {
                env[sel.key] = value
            }
        }

        for (tog in spec.toggleables) {
            val enabled = currentState.toggledKeys[tog.key] ?: tog.defaultEnabled
            if (enabled) {
                env[tog.key] = tog.value
            } else if (tog.disabledValue != null) {
                env[tog.key] = tog.disabledValue
            }
        }

        for (custom in spec.customizables) {
            val value = (currentState.customValues[custom.key] ?: custom.defaultValue).trim()
            if (value.isNotEmpty()) {
                env[custom.key] = value
            }
        }

        return env
    }

    fun getAvailableRendererConfigs(descriptor: RendererDescriptor): List<RendererConfigOption> {
        if (descriptor.isPlugin && descriptor.pluginInfo != null) {
            return descriptor.pluginInfo.configurations
        }
        return emptyList()
    }

    private fun getConfigFileForRenderer(rendererId: String): File {
        val safeId = rendererId.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        return File(externalRenderersDir, "config_${safeId}.txt")
    }

    fun getSelectedRendererConfig(descriptor: RendererDescriptor): RendererConfigOption {
        val options = getAvailableRendererConfigs(descriptor)
        val file = getConfigFileForRenderer(descriptor.id)
        val savedId = runCatching {
            if (file.isFile) file.readText().trim() else null
        }.getOrNull()
        return options.firstOrNull { it.id == savedId }
            ?: options.firstOrNull()
            ?: RendererConfigOption("default", "Default")
    }

    fun setSelectedRendererConfig(descriptor: RendererDescriptor, configOption: RendererConfigOption) {
        val file = getConfigFileForRenderer(descriptor.id)
        runCatching {
            externalRenderersDir.mkdirs()
            file.writeText(configOption.id)
        }
    }

    fun getInstalledPlugins(
        abi: RuntimeAbi = RuntimeAbi.detectDeviceAbi(),
        forcePluginScan: Boolean = false,
    ): List<RendererPlugin> {
        val result = mutableListOf<RendererPlugin>()
        val seenIds = mutableSetOf<String>()

        // 1. Scan directory plugins imported into externalRenderersDir/plugins
        val subdirs = pluginsDir.listFiles { f -> f.isDirectory } ?: emptyArray()
        for (dir in subdirs.sortedBy { it.name }) {
            val jsonFile = File(dir, "plugin.json")
            if (jsonFile.isFile) {
                runCatching {
                    val json = JSONObject(jsonFile.readText())
                    val id = json.getString("id")
                    val displayName = json.getString("displayName")
                    val glLib = json.optString("glLibFileName", "libGL.so")
                    val eglLib = json.optString("eglLibFileName", "libEGL.so")
                    val sourceFile = json.optString("sourceFileName").takeIf { it.isNotBlank() }?.let { File(dir, it) }

                    val libDir = File(dir, "libs/${abi.androidAbi}").takeIf { it.isDirectory }
                        ?: File(dir, "libs").takeIf { it.isDirectory }
                        ?: dir
                    val primaryLib = File(libDir, glLib)

                    val envMap = linkedMapOf<String, String>()
                    val envObj = json.optJSONObject("environment")
                    if (envObj != null) {
                        val keys = envObj.keys()
                        while (keys.hasNext()) {
                            val k = keys.next()
                            envMap[k] = envObj.optString(k)
                        }
                    }

                    val jvmMap = linkedMapOf<String, String>()
                    val jvmObj = json.optJSONObject("jvmProperties")
                    if (jvmObj != null) {
                        val keys = jvmObj.keys()
                        while (keys.hasNext()) {
                            val k = keys.next()
                            jvmMap[k] = jvmObj.optString(k)
                        }
                    }

                    val dlopenLibs = mutableListOf<String>()
                    val dlopenArr = json.optJSONArray("dlopenLibPaths")
                    if (dlopenArr != null) {
                        for (i in 0 until dlopenArr.length()) {
                            val p = dlopenArr.optString(i)
                            if (p.isNotBlank()) dlopenLibs.add(p)
                        }
                    }

                    val embeddedSpec = json.optString("rawV2Json")
                        .takeIf { it.isNotBlank() }
                        ?.let { PluginConfigData.parse(it, id, displayName).configSpec }
                        ?: RendererConfigSpec()

                    if (seenIds.add(id)) {
                        result.add(
                            RendererPlugin(
                                id = id,
                                displayName = displayName,
                                glLibFileName = glLib,
                                eglLibFileName = eglLib,
                                nativeLibDir = libDir,
                                primaryLibFile = primaryLib,
                                dlopenLibPaths = dlopenLibs,
                                environment = envMap,
                                jvmProperties = jvmMap,
                                configSpec = embeddedSpec,
                                sourceFile = sourceFile,
                                isInstalledApp = false,
                                minMcVer = json.optString("minMcVer").takeIf { it.isNotBlank() },
                                maxMcVer = json.optString("maxMcVer").takeIf { it.isNotBlank() }
                            )
                        )
                    }
                }
            }
        }

        // 2. Scan installed Android packages matching ZalithLauncher2 (V2 / V1) & FCL plugin metadata
        val systemPlugins = scanInstalledPluginPackages(forceRefresh = forcePluginScan)
        for (plugin in systemPlugins) {
            if (seenIds.add(plugin.id)) {
                result.add(plugin)
            }
        }

        return result
    }

    /**
     * Discovers installed ZalithLauncher2 (`fclPlugin_V2`, `zalithRendererPlugin`) and
     * FCL (`fclPlugin`) renderer plugin APKs via Android's PackageManager without special permissions.
     */
    fun scanInstalledPluginPackages(forceRefresh: Boolean = false): List<RendererPlugin> {
        val context = appContext ?: return emptyList()
        val nowNanos = System.nanoTime()
        val cached = cachedSystemPlugins
        if (!forceRefresh && cached != null && (nowNanos - lastSystemPluginsScanNanos) < PLUGIN_SCAN_CACHE_TTL_NANOS) {
            return cached
        }
        val pm = context.packageManager
        val result = mutableListOf<RendererPlugin>()
        val loadedPackages = mutableSetOf<String>()
        val candidateAppInfos = linkedMapOf<String, ApplicationInfo>()

        val flags = PackageManager.GET_META_DATA or PackageManager.GET_SHARED_LIBRARY_FILES

        // Query both launcher activities and bare ACTION_MAIN intents (like ZalithLauncher2 PluginLoader)
        for (intent in listOf(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),
            Intent(Intent.ACTION_MAIN)
        )) {
            runCatching {
                val resolveInfos = pm.queryIntentActivities(intent, flags)
                for (info in resolveInfos) {
                    val pkgName = info.activityInfo?.packageName ?: continue
                    if (pkgName == context.packageName || candidateAppInfos.containsKey(pkgName)) continue
                    val appInfo = info.activityInfo?.applicationInfo
                        ?: runCatching { pm.getApplicationInfo(pkgName, flags) }.getOrNull()
                    if (appInfo != null) {
                        candidateAppInfos[pkgName] = appInfo
                    }
                }
            }
        }

        // Fallback to getInstalledPackages for plugins that declare <meta-data> without MAIN activity
        runCatching {
            val installed = pm.getInstalledPackages(PackageManager.GET_META_DATA)
            for (pkg in installed) {
                val pkgName = pkg.packageName
                if (pkgName == context.packageName || candidateAppInfos.containsKey(pkgName)) continue
                val appInfo = pkg.applicationInfo ?: continue
                if ((appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0) continue
                candidateAppInfos[pkgName] = appInfo
            }
        }

        for ((pkgName, rawAppInfo) in candidateAppInfos) {
            if ((rawAppInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0) continue

            val appInfo = if (rawAppInfo.metaData == null) {
                runCatching { pm.getApplicationInfo(pkgName, PackageManager.GET_META_DATA) }.getOrNull() ?: rawAppInfo
            } else {
                rawAppInfo
            }
            val metaData = appInfo.metaData ?: continue

            // Filter by plugin metadata flags BEFORE loading APK labels/resources.
            val isV2Plugin = metaData.containsKey("fclPlugin_V2")
            val isV1Plugin = metaData.getBoolean("fclPlugin", false) ||
                metaData.getBoolean("zalithRendererPlugin", false)
            if (!isV2Plugin && !isV1Plugin) {
                continue
            }
            if (isV1Plugin && !isV2Plugin && metaData.containsKey("driver") && !metaData.containsKey("renderer")) {
                continue
            }

            val nativeDir = File(appInfo.nativeLibraryDir)
            val appLabel = runCatching { appInfo.loadLabel(pm).toString() }.getOrNull()?.ifBlank { pkgName } ?: pkgName
            val appResources = runCatching { pm.getResourcesForApplication(appInfo) }.getOrNull()

            // 1. Parse ZalithLauncher2 V2 Plugin (`fclPlugin_V2`) first
            if (isV2Plugin) {
                val v2Plugin = parseV2PluginPackage(
                    pkgName = pkgName,
                    appInfo = appInfo,
                    appLabel = appLabel,
                    nativeDir = nativeDir,
                    appResources = appResources
                )
                if (v2Plugin != null && loadedPackages.add(pkgName)) {
                    result.add(v2Plugin)
                    continue
                }
            }

            // 2. Parse ZalithLauncher2 / FCL V1 Plugin (`fclPlugin` / `zalithRendererPlugin`)
            if (isV1Plugin) {
                val v1Plugin = parseV1PluginPackage(
                    pkgName = pkgName,
                    appInfo = appInfo,
                    appLabel = appLabel,
                    nativeDir = nativeDir,
                    appResources = appResources
                )
                if (v1Plugin != null && loadedPackages.add(pkgName)) {
                    result.add(v1Plugin)
                }
            }
        }

        cachedSystemPlugins = result
        lastSystemPluginsScanNanos = System.nanoTime()
        return result
    }

    private fun parseV2PluginPackage(
        pkgName: String,
        appInfo: ApplicationInfo,
        appLabel: String,
        nativeDir: File,
        appResources: android.content.res.Resources?
    ): RendererPlugin? {
        val metaData = appInfo.metaData ?: return null
        val configResId = runCatching { metaData.getInt("fclPlugin_V2", -1).takeIf { it > 0 } }.getOrNull()
        val jsonStr = runCatching {
            if (configResId != null && appResources != null) {
                appResources.getString(configResId)
            } else {
                metaData.getString("fclPlugin_V2")
            }
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: return null

        val resolveMetaText: (String) -> String? = { metaKey ->
            runCatching {
                val resId = metaData.getInt(metaKey, -1).takeIf { it > 0 }
                    ?: appResources?.getIdentifier(metaKey, "string", pkgName)?.takeIf { it > 0 }
                if (resId != null && appResources != null) {
                    appResources.getString(resId)
                } else {
                    metaData.getString(metaKey)?.takeIf { it.isNotBlank() }
                }
            }.getOrNull()
        }

        val parsed = runCatching {
            PluginConfigData.parse(
                jsonStr = jsonStr,
                fallbackId = pkgName,
                fallbackName = appLabel,
                resolveText = resolveMetaText
            ).resolveNativePaths(nativeDir)
        }.getOrNull() ?: return null

        val primaryLib = File(nativeDir, parsed.glLibFileName)
        return RendererPlugin(
            id = pkgName,
            displayName = parsed.displayName,
            glLibFileName = parsed.glLibFileName,
            eglLibFileName = parsed.eglLibFileName,
            nativeLibDir = nativeDir,
            primaryLibFile = primaryLib,
            dlopenLibPaths = parsed.dlopenLibPaths,
            environment = buildMap {
                putAll(parsed.environment)
                put("DOMREI_RENDERER", parsed.id)
                put("SDL_OPENGL_LIBRARY", parsed.id)
            },
            jvmProperties = parsed.jvmProperties,
            configSpec = parsed.configSpec,
            configurations = parsed.configurations,
            sourcePackage = pkgName,
            isInstalledApp = true,
            minMcVer = parsed.minMcVer,
            maxMcVer = parsed.maxMcVer,
            summary = "From plugin: $appLabel",
            isConfigurable = parsed.configSpec.isNotEmpty
        )
    }

    private fun parseV1PluginPackage(
        pkgName: String,
        appInfo: ApplicationInfo,
        appLabel: String,
        nativeDir: File,
        appResources: android.content.res.Resources?
    ): RendererPlugin? {
        val metaData = appInfo.metaData ?: return null
        val rendererMeta = metaData.getString("renderer")
        val des = metaData.getString("des")?.takeIf { it.isNotBlank() }
        val pojavEnv = metaData.getString("pojavEnv")
        val fallbackDisplay = des ?: run {
            val titleResId = metaData.getInt("title_backend_type", 0)
            if (titleResId != 0 && appResources != null) {
                runCatching { appResources.getString(titleResId) }.getOrNull()?.takeIf { it.isNotBlank() }
            } else null
        } ?: appLabel

        val glPathMeta = metaData.getString("glPath")
        val eglPathMeta = metaData.getString("eglPath")
        val dlopenLibsMeta = metaData.getString("dlopenLibs")
        val minMc = readBundleVersionString(metaData, "minMCVer") ?: readBundleVersionString(metaData, "minMcVer")
        val maxMc = readBundleVersionString(metaData, "maxMCVer") ?: readBundleVersionString(metaData, "maxMcVer")

        return parseV1PluginMetadata(
            pkgName = pkgName,
            appLabel = appLabel,
            nativeDir = nativeDir,
            rendererMeta = rendererMeta,
            des = fallbackDisplay,
            pojavEnv = pojavEnv,
            fallbackGlPath = glPathMeta,
            fallbackEglPath = eglPathMeta,
            fallbackDlopenLibs = dlopenLibsMeta,
            minMcVer = minMc,
            maxMcVer = maxMc
        )
    }

    private fun readBundleVersionString(bundle: android.os.Bundle, key: String): String? {
        if (!bundle.containsKey(key)) return null
        @Suppress("DEPRECATION")
        return when (val v = bundle.get(key)) {
            is String -> v
            is Number -> v.toString()
            else -> null
        }?.trim()?.takeIf { it.isNotBlank() }
    }

    fun importPlugin(file: File, originalName: String? = null): Result<RendererPlugin> = runCatching {
        pluginsDir.mkdirs()
        val nameToUse = originalName ?: file.name
        val safeId = nameToUse.substringBeforeLast('.').lowercase().replace(Regex("[^a-z0-9_]"), "_").trim('_')
        val pluginId = if (safeId.isBlank()) "plugin_${System.currentTimeMillis()}" else safeId
        val targetDir = File(pluginsDir, pluginId).apply { mkdirs() }

        val targetArchive = File(targetDir, nameToUse)
        if (file.absolutePath != targetArchive.absolutePath) {
            file.copyTo(targetArchive, overwrite = true)
        }

        val (config, rawV2Json) = if (nameToUse.endsWith(".so", ignoreCase = true)) {
            val abi = RuntimeAbi.detectDeviceAbi()
            val libDir = File(targetDir, "libs/${abi.androidAbi}").apply { mkdirs() }
            val soFile = File(libDir, nameToUse)
            targetArchive.copyTo(soFile, overwrite = true)
            setReadOnlyExecutable(soFile)
            PluginConfigData(
                id = pluginId,
                displayName = nameToUse.removeSuffix(".so").replace('_', ' ').replace('-', ' ').trim(),
                glLibFileName = nameToUse,
                eglLibFileName = "libEGL.so"
            ) to null
        } else {
            extractPluginFromArchive(targetArchive, targetDir)
        }

        val finalTargetDir = if (config.id != pluginId && !File(pluginsDir, config.id).exists()) {
            val renamed = File(pluginsDir, config.id)
            if (targetDir.renameTo(renamed)) renamed else targetDir
        } else {
            targetDir
        }

        val abi = RuntimeAbi.detectDeviceAbi()
        val libDir = File(finalTargetDir, "libs/${abi.androidAbi}").takeIf { it.isDirectory }
            ?: File(finalTargetDir, "libs").takeIf { it.isDirectory }
            ?: finalTargetDir
        val resolvedConfig = config.resolveNativePaths(libDir)

        val pluginJson = JSONObject().apply {
            put("id", resolvedConfig.id)
            put("displayName", resolvedConfig.displayName)
            put("glLibFileName", resolvedConfig.glLibFileName)
            put("eglLibFileName", resolvedConfig.eglLibFileName)
            put("dlopenLibPaths", JSONArray(resolvedConfig.dlopenLibPaths))
            put("environment", JSONObject(resolvedConfig.environment))
            put("jvmProperties", JSONObject(resolvedConfig.jvmProperties))
            put("sourceFileName", targetArchive.name)
            put("minMcVer", resolvedConfig.minMcVer ?: "")
            put("maxMcVer", resolvedConfig.maxMcVer ?: "")
            if (!rawV2Json.isNullOrBlank()) {
                put("rawV2Json", rawV2Json)
            }
        }
        File(finalTargetDir, "plugin.json").writeText(pluginJson.toString(2))

        val primaryLib = File(libDir, resolvedConfig.glLibFileName)
        val plugin = RendererPlugin(
            id = resolvedConfig.id,
            displayName = resolvedConfig.displayName,
            glLibFileName = resolvedConfig.glLibFileName,
            eglLibFileName = resolvedConfig.eglLibFileName,
            nativeLibDir = libDir,
            primaryLibFile = primaryLib,
            dlopenLibPaths = resolvedConfig.dlopenLibPaths,
            environment = resolvedConfig.environment,
            jvmProperties = resolvedConfig.jvmProperties,
            configSpec = resolvedConfig.configSpec,
            configurations = resolvedConfig.configurations,
            sourceFile = targetArchive,
            isInstalledApp = false,
            minMcVer = resolvedConfig.minMcVer,
            maxMcVer = resolvedConfig.maxMcVer
        )

        setSelectedRenderer(RendererDescriptor.fromPlugin(plugin))
        plugin
    }

    fun importPluginFromStream(stream: InputStream, originalName: String): Result<RendererPlugin> = runCatching {
        val tempFile = File.createTempFile("import_renderer_", "_$originalName")
        try {
            FileOutputStream(tempFile).use { output ->
                stream.copyTo(output)
            }
            importPlugin(tempFile, originalName).getOrThrow()
        } finally {
            tempFile.delete()
        }
    }

    fun deletePlugin(pluginId: String): Boolean {
        val safeId = pluginId.removePrefix("plugin:")
        var targetDir = File(pluginsDir, safeId)
        if (!targetDir.isDirectory) {
            val subdirs = pluginsDir.listFiles { f -> f.isDirectory } ?: emptyArray()
            val matching = subdirs.firstOrNull { d ->
                val jf = File(d, "plugin.json")
                if (jf.isFile) {
                    runCatching { JSONObject(jf.readText()).optString("id") == safeId }.getOrDefault(false)
                } else false
            }
            if (matching != null) {
                targetDir = matching
            }
        }
        val deleted = if (targetDir.isDirectory) {
            targetDir.walkTopDown().forEach { it.setWritable(true, true) }
            targetDir.deleteRecursively()
        } else {
            false
        }
        val savedId = runCatching {
            if (preferenceFile.isFile) preferenceFile.readText().trim() else ""
        }.getOrDefault("")
        if (savedId == "plugin:$safeId" || savedId == safeId) {
            setSelectedRenderer(RendererType.KRYPTON_WRAPPER)
        }
        return deleted
    }

    private fun extractPluginFromArchive(
        archiveFile: File,
        targetDir: File,
        abi: RuntimeAbi = RuntimeAbi.detectDeviceAbi()
    ): Pair<PluginConfigData, String?> {
        targetDir.mkdirs()
        var detectedConfig: PluginConfigData? = null
        var rawConfigJson: String? = null
        val detectedSos = mutableListOf<String>()

        val fallbackId = archiveFile.nameWithoutExtension.lowercase().replace(Regex("[^a-z0-9_]"), "_").trim('_')
        val fallbackName = archiveFile.nameWithoutExtension.replace('_', ' ').replace('-', ' ').trim()

        runCatching {
            ZipFile(archiveFile).use { zip ->
                val configEntryNames = listOf(
                    "assets/config.json",
                    "assets/renderer.json",
                    "assets/fclPlugin.json",
                    "assets/plugin.json",
                    "config.json",
                    "renderer.json",
                    "plugin.json"
                )
                for (entryName in configEntryNames) {
                    val entry = zip.getEntry(entryName) ?: continue
                    runCatching {
                        val text = zip.getInputStream(entry).bufferedReader().use { it.readText() }
                        if (text.isNotBlank()) {
                            rawConfigJson = text
                            detectedConfig = PluginConfigData.parse(text, fallbackId, fallbackName)
                        }
                    }
                    if (detectedConfig != null) break
                }

                if (detectedConfig == null) {
                    val entries = zip.entries()
                    while (entries.hasMoreElements()) {
                        val entry = entries.nextElement()
                        val lower = entry.name.lowercase()
                        if (!entry.isDirectory && (lower.endsWith("config.json") || lower.endsWith("plugin.json") || lower.endsWith("renderer.json"))) {
                            runCatching {
                                val text = zip.getInputStream(entry).bufferedReader().use { it.readText() }
                                if (text.isNotBlank()) {
                                    rawConfigJson = text
                                    detectedConfig = PluginConfigData.parse(text, fallbackId, fallbackName)
                                }
                            }
                            if (detectedConfig != null) break
                        }
                    }
                }

                val abiPrefix = "lib/${abi.androidAbi}/"
                val jniPrefix = "jni/${abi.androidAbi}/"
                val genericLibPrefix = "lib/"
                val genericJniPrefix = "jni/"

                val zipEntries = zip.entries()
                while (zipEntries.hasMoreElements()) {
                    val entry = zipEntries.nextElement()
                    if (entry.isDirectory || !entry.name.endsWith(".so", ignoreCase = true)) continue

                    val soFileName = entry.name.substringAfterLast('/')
                    val destDir = when {
                        entry.name.startsWith(abiPrefix) || entry.name.startsWith(jniPrefix) -> {
                            File(targetDir, "libs/${abi.androidAbi}").apply { mkdirs() }
                        }
                        entry.name.startsWith(genericLibPrefix) || entry.name.startsWith(genericJniPrefix) -> {
                            val entryAbi = entry.name.removePrefix(genericLibPrefix).removePrefix(genericJniPrefix).substringBefore('/')
                            File(targetDir, "libs/$entryAbi").apply { mkdirs() }
                        }
                        else -> File(targetDir, "libs/${abi.androidAbi}").apply { mkdirs() }
                    }

                    val outFile = File(destDir, soFileName)
                    outFile.setWritable(true, true)
                    zip.getInputStream(entry).use { input ->
                        FileOutputStream(outFile).use { output -> input.copyTo(output) }
                    }
                    setReadOnlyExecutable(outFile)

                    if (destDir.name == abi.androidAbi || destDir.parentFile?.name != "libs") {
                        detectedSos.add(soFileName)
                    }
                }
            }
        }

        if (detectedConfig == null && appContext != null) {
            val pm = appContext.packageManager
            runCatching {
                val archiveInfo = pm.getPackageArchiveInfo(archiveFile.absolutePath, PackageManager.GET_META_DATA)
                val appInfo = archiveInfo?.applicationInfo
                val metaData = appInfo?.metaData
                if (appInfo != null && metaData != null && metaData.containsKey("fclPlugin_V2")) {
                    appInfo.sourceDir = archiveFile.absolutePath
                    appInfo.publicSourceDir = archiveFile.absolutePath
                    val resId = metaData.getInt("fclPlugin_V2")
                    val res = if (resId != 0) pm.getResourcesForApplication(appInfo) else null
                    val jsonStr = res?.getString(resId) ?: metaData.getString("fclPlugin_V2")
                    if (!jsonStr.isNullOrBlank()) {
                        rawConfigJson = jsonStr
                        detectedConfig = PluginConfigData.parse(jsonStr, fallbackId, fallbackName) { key ->
                            runCatching {
                                val rId = metaData.getInt(key, -1).takeIf { it > 0 }
                                if (rId != null && res != null) res.getString(rId) else metaData.getString(key)
                            }.getOrNull()
                        }
                    }
                }
            }
        }

        val primaryGl = detectedConfig?.glLibFileName?.takeIf { it.isNotBlank() }
            ?: detectedSos.firstOrNull { it.contains("gl", ignoreCase = true) }
            ?: detectedSos.firstOrNull()
            ?: "libGL.so"

        val eglLib = detectedConfig?.eglLibFileName?.takeIf { it.isNotBlank() }
            ?: detectedSos.firstOrNull { it.contains("egl", ignoreCase = true) }
            ?: "libEGL.so"

        val finalConfig = detectedConfig?.copy(
            glLibFileName = primaryGl,
            eglLibFileName = eglLib
        ) ?: PluginConfigData(
            id = fallbackId,
            displayName = fallbackName,
            glLibFileName = primaryGl,
            eglLibFileName = eglLib
        )
        return finalConfig to rawConfigJson
    }

    fun isRendererInstalled(
        type: RendererType,
        abi: RuntimeAbi = RuntimeAbi.detectDeviceAbi()
    ): Boolean {
        val extDir = getRendererAbiDir(externalRenderersDir, type, abi)
        val execDir = getRendererAbiDir(internalExecRenderersDir, type, abi)
        fun hasMainLib(dir: File): Boolean {
            val main = File(dir, type.nativeLibFileName)
            if (!main.isFile || main.length() <= 0L) return false
            return when (type) {
                RendererType.KOPPER_ZINK -> File(dir, "libEGL_mesa.so").isFile && File(dir, "libzink_dri.so").isFile
                RendererType.VIRGL -> File(dir, "libvirgl_test_server.so").isFile
                else -> true
            }
        }
        return hasMainLib(extDir) || hasMainLib(execDir)
    }

    fun getRendererNativeFile(
        type: RendererType,
        abi: RuntimeAbi = RuntimeAbi.detectDeviceAbi()
    ): File {
        val execFile = File(getRendererAbiDir(internalExecRenderersDir, type, abi), type.nativeLibFileName)
        if (execFile.isFile && execFile.length() > 0L) {
            return execFile
        }
        return File(getRendererAbiDir(externalRenderersDir, type, abi), type.nativeLibFileName)
    }

    fun buildRendererAarUrl(type: RendererType): String {
        return when (type) {
            RendererType.KRYPTON_WRAPPER -> "$DOMREI_LIBS_BASE_URL/${type.aarFileName}"
            RendererType.MOBILE_GLUES,
            RendererType.KOPPER_ZINK -> "$ZALITH2_LIBS_BASE_URL/${type.aarFileName}"
            RendererType.GL4ES,
            RendererType.FREEDRENO,
            RendererType.PANFROST,
            RendererType.VIRGL,
            RendererType.CUSTOM_PLUGIN -> ""
        }
    }

    fun buildRendererDirectSoUrl(soFileName: String, abi: RuntimeAbi): String {
        return "$ZALITH2_JNILIBS_BASE_URL/${abi.androidAbi}/$soFileName"
    }

    fun buildLwjglNativesAarUrl(useLwjgl34: Boolean = false): String {
        val aarName = if (useLwjgl34) LWJGL_341_NATIVES_AAR else LWJGL_NATIVES_AAR
        return "$AMETHYST_LIBS_BASE_URL/$aarName"
    }

    fun buildSpirvCrossAarUrl(): String {
        return "$AMETHYST_LIBS_BASE_URL/$SPIRV_CROSS_NATIVES_AAR"
    }

    /**
     * Returns the ordered list of Android LWJGL jars (`3.3.3` or `3.4.1`) + Domrei bridge jar when prepared.
     */
    fun getAndroidLwjglJars(useLwjgl34: Boolean = false): List<File> {
        val lwjglVersion = if (useLwjgl34) "3.4.1" else "3.3.3"
        val jarsDir = File(internalExecRenderersDir, "lwjgl/$lwjglVersion/jars")
        if (!jarsDir.isDirectory) return emptyList()
        val files = jarsDir.listFiles { file -> file.isFile && file.name.endsWith(".jar") && file.length() > 0L }
            ?: return emptyList()
        if (files.none { it.name == "lwjgl.jar" }) return emptyList()
        return files.sortedWith(
            compareBy<File> { file ->
                when (file.name) {
                    "00-domrei-glfw-bridge.jar" -> 0
                    "lwjgl.jar" -> 1
                    "lwjgl-3.3.3-merged-modules.jar",
                    "lwjgl-3.4.1-merged-modules.jar" -> 2
                    else -> 3
                }
            }.thenBy { it.name }
        )
    }

    /**
     * Returns the ABI-specific directory holding LWJGL (`3.3.3` or `3.4.1`), OpenAL, and JNA native `.so` libraries.
     */
    fun getLwjglNativesDir(
        abi: RuntimeAbi = RuntimeAbi.detectDeviceAbi(),
        useLwjgl34: Boolean = false
    ): File {
        val lwjglVersion = if (useLwjgl34) "3.4.1" else "3.3.3"
        return File(internalExecRenderersDir, "lwjgl/$lwjglVersion/natives/${abi.androidAbi}")
    }

    suspend fun prepareRenderer(
        descriptor: RendererDescriptor = getSelectedRendererDescriptor(),
        configOption: RendererConfigOption? = null,
        abi: RuntimeAbi = RuntimeAbi.detectDeviceAbi(),
        mobileGluesConfig: MobileGluesConfig = MobileGluesConfig(),
        kryptonConfig: KryptonWrapperConfig = KryptonWrapperConfig(),
        forceReinstall: Boolean = false,
        useLwjgl34: Boolean = false,
        onProgress: (String, Float) -> Unit = { _, _ -> }
    ): Result<PreparedRenderer> = withContext(Dispatchers.IO) {
        val effectiveConfig = configOption ?: getSelectedRendererConfig(descriptor)
        if (descriptor.isPlugin) {
            val plugin = descriptor.pluginInfo
                ?: getInstalledPlugins(abi).firstOrNull {
                    it.id.equals(descriptor.id.removePrefix("plugin:"), ignoreCase = true)
                }
            if (plugin != null) {
                return@withContext preparePluginRenderer(
                    plugin = plugin,
                    configOption = effectiveConfig,
                    abi = abi,
                    forceReinstall = forceReinstall,
                    useLwjgl34 = useLwjgl34,
                    onProgress = onProgress
                )
            }
        }
        val type = descriptor.builtInType ?: RendererType.KRYPTON_WRAPPER
        prepareRenderer(
            type = type,
            configOption = effectiveConfig,
            abi = abi,
            mobileGluesConfig = mobileGluesConfig,
            kryptonConfig = kryptonConfig,
            forceReinstall = forceReinstall,
            useLwjgl34 = useLwjgl34,
            onProgress = onProgress
        )
    }

    suspend fun preparePluginRenderer(
        plugin: RendererPlugin,
        configOption: RendererConfigOption? = null,
        abi: RuntimeAbi = RuntimeAbi.detectDeviceAbi(),
        forceReinstall: Boolean = false,
        useLwjgl34: Boolean = false,
        onProgress: (String, Float) -> Unit = { _, _ -> }
    ): Result<PreparedRenderer> = withContext(Dispatchers.IO) {
        val descriptor = RendererDescriptor.fromPlugin(plugin)
        val activeConfig = configOption ?: getSelectedRendererConfig(descriptor)
        runCatching {
            onProgress("Preparing ${plugin.displayName} plugin...", 0.1f)

            val activeLibDir = when {
                plugin.isInstalledApp -> {
                    val cacheDir = File(internalExecRenderersDir, "plugins/${plugin.id}/${abi.androidAbi}").apply { mkdirs() }
                    if (plugin.nativeLibDir.isDirectory) {
                        plugin.nativeLibDir.listFiles { f -> f.isFile && f.name.endsWith(".so") }?.forEach { src ->
                            val dest = File(cacheDir, src.name)
                            if (forceReinstall || !dest.isFile || dest.length() != src.length()) {
                                runCatching {
                                    dest.setWritable(true, true)
                                    src.copyTo(dest, overwrite = true)
                                    setReadOnlyExecutable(dest)
                                }
                            }
                        }
                    }
                    if (cacheDir.listFiles { f -> f.isFile && f.name.endsWith(".so") }.isNullOrEmpty() && plugin.sourcePackage != null) {
                        val pm = appContext?.packageManager
                        val appInfo = runCatching { pm?.getApplicationInfo(plugin.sourcePackage, 0) }.getOrNull()
                        val apkPath = appInfo?.sourceDir ?: appInfo?.publicSourceDir
                        if (!apkPath.isNullOrBlank() && File(apkPath).isFile) {
                            runCatching {
                                extractPluginFromArchive(File(apkPath), cacheDir, abi)
                            }
                        }
                    }
                    cacheDir
                }
                File(plugin.nativeLibDir, abi.androidAbi).isDirectory -> File(plugin.nativeLibDir, abi.androidAbi)
                else -> plugin.nativeLibDir
            }.apply { mkdirs() }

            val lwjglNativesDir = getLwjglNativesDir(abi, useLwjgl34)
            runCatching {
                ensureAndroidLwjglAndOpenAlNatives(
                    abi = abi,
                    rendererLibDir = activeLibDir,
                    targetNativesDir = lwjglNativesDir,
                    useLwjgl34 = useLwjgl34,
                    forceReinstall = forceReinstall,
                    onProgress = onProgress
                )
            }.onFailure { if (it is CancellationException) throw it }

            var primaryGlFile = File(activeLibDir, plugin.glLibFileName)
            if (!primaryGlFile.isFile || primaryGlFile.length() == 0L) {
                val direct = File(plugin.glLibFileName)
                primaryGlFile = if (direct.isFile && direct.length() > 0L) {
                    direct
                } else {
                    activeLibDir.listFiles { f -> f.isFile && f.name.endsWith(".so") }
                        ?.firstOrNull { it.name.contains("gl", ignoreCase = true) }
                        ?: activeLibDir.listFiles { f -> f.isFile && f.name.endsWith(".so") }?.firstOrNull()
                        ?: primaryGlFile
                }
            }
            if (primaryGlFile.isFile) {
                setReadOnlyExecutable(primaryGlFile)
            }

            fun resolveLibPath(path: String): String {
                val clean = path.removePrefix("**|").trim()
                val byName = File(activeLibDir, File(clean).name)
                if (byName.isFile) return byName.absolutePath
                val asFile = File(clean)
                if (asFile.isFile) return asFile.absolutePath
                val inOriginalDir = File(plugin.nativeLibDir, File(clean).name)
                if (inOriginalDir.isFile) return inOriginalDir.absolutePath
                return clean
            }

            val resolvedDlopenLibs = plugin.dlopenLibPaths.map(::resolveLibPath)
            val resolvedEgl = if (plugin.eglLibFileName.contains('/')) {
                resolveLibPath(plugin.eglLibFileName)
            } else {
                val localEgl = File(activeLibDir, plugin.eglLibFileName)
                if (localEgl.isFile) localEgl.name else plugin.eglLibFileName
            }

            val envVars = linkedMapOf<String, String>()
            val rendererId = plugin.environment["DOMREI_RENDERER"]
                ?.takeIf { it.isNotBlank() }
                ?: plugin.id
            envVars["DOMREI_RENDERER"] = rendererId
            envVars["SDL_OPENGL_LIBRARY"] = rendererId
            envVars["LIBGL_ES"] = "3"
            envVars["LIBGL_EGL"] = resolvedEgl
            envVars["POJAVEXEC_EGL"] = resolvedEgl
            if (resolvedEgl.startsWith("/") && File(resolvedEgl).isFile) {
                envVars["SDL_EGL_LIBRARY"] = resolvedEgl
            }

            plugin.environment.forEach { (key, value) ->
                if (key == "POJAV_RENDERER") return@forEach
                envVars[key] = if ((key == "LIB_MESA_NAME" || key == "MESA_LIBRARY") && value.isNotBlank()) {
                    resolveLibPath(value)
                } else {
                    value
                }
            }
            activeConfig.environment.forEach { (key, value) ->
                if (key != "POJAV_RENDERER") envVars[key] = value
            }
            val effectiveConfigEnv = getEffectiveEnvironment(descriptor)
            effectiveConfigEnv.forEach { (key, value) ->
                if (key != "POJAV_RENDERER") envVars[key] = value
            }

            val jvmProps = linkedMapOf<String, String>()
            jvmProps["org.lwjgl.opengl.libname"] = primaryGlFile.name
            jvmProps["org.lwjgl.egl.libname"] = resolvedEgl
            jvmProps["domrei.renderer.id"] = rendererId
            jvmProps["domrei.renderer.lib"] = primaryGlFile.absolutePath
            jvmProps.putAll(plugin.jvmProperties)
            jvmProps.putAll(activeConfig.jvmProperties)

            val freetypeSo = File(lwjglNativesDir, "libfreetype.so")
            if (freetypeSo.isFile) {
                jvmProps["org.lwjgl.freetype.libname"] = freetypeSo.absolutePath
            }
            val openalSo = File(lwjglNativesDir, "libopenal.so")
            if (openalSo.isFile) {
                jvmProps["org.lwjgl.openal.libname"] = openalSo.absolutePath
            }

            onProgress("${plugin.displayName} ready", 1f)

            PreparedRenderer(
                type = RendererType.CUSTOM_PLUGIN,
                nativeLibFile = primaryGlFile,
                nativeLibDir = activeLibDir,
                configFile = null,
                environmentVars = envVars,
                jvmSystemProperties = jvmProps,
                lwjglNativesDir = lwjglNativesDir,
                dlopenLibPaths = resolvedDlopenLibs,
                customDisplayName = plugin.displayName
            )
        }.onFailure { if (it is CancellationException) throw it }
    }

    /**
     * Downloads and extracts the built-in renderer's native `.so` binaries and prepares
     * its runtime environment & LWJGL natives for the target ABI.
     */
    suspend fun prepareRenderer(
        type: RendererType = getSelectedRenderer(),
        configOption: RendererConfigOption? = null,
        abi: RuntimeAbi = RuntimeAbi.detectDeviceAbi(),
        mobileGluesConfig: MobileGluesConfig = MobileGluesConfig(),
        kryptonConfig: KryptonWrapperConfig = KryptonWrapperConfig(),
        forceReinstall: Boolean = false,
        useLwjgl34: Boolean = false,
        onProgress: (String, Float) -> Unit = { _, _ -> }
    ): Result<PreparedRenderer> = withContext(Dispatchers.IO) {
        val descriptor = RendererDescriptor.fromBuiltIn(type)
        val activeConfig = configOption ?: getSelectedRendererConfig(descriptor)
        val configStateEnv = getEffectiveEnvironment(descriptor)
        val combinedEnv = activeConfig.environment.toMutableMap().apply { putAll(configStateEnv) }
        val effectiveMgConfig = if (type == RendererType.MOBILE_GLUES) {
            applyMobileGlEnvToConfig(mobileGluesConfig, combinedEnv)
        } else {
            mobileGluesConfig
        }

        runCatching {
            val extAbiDir = getRendererAbiDir(externalRenderersDir, type, abi)
            val execAbiDir = getRendererAbiDir(internalExecRenderersDir, type, abi)
            extAbiDir.mkdirs()
            execAbiDir.mkdirs()

            val downloadedLibNames = ensureBuiltInRendererBinaries(
                type = type,
                abi = abi,
                extAbiDir = extAbiDir,
                execAbiDir = execAbiDir,
                forceReinstall = forceReinstall,
                onProgress = onProgress
            )

            val extLibFile = File(extAbiDir, type.nativeLibFileName)
            val execLibFile = File(execAbiDir, type.nativeLibFileName)
            val activeLibFile = if (execLibFile.isFile) execLibFile else extLibFile
            val activeLibDir = activeLibFile.parentFile ?: execAbiDir
            val lwjglNativesDir = getLwjglNativesDir(abi, useLwjgl34)

            // Ensure Android LWJGL (3.3.3 or 3.4.1) & OpenAL native .so libraries are prepared in lwjglNativesDir
            runCatching {
                ensureAndroidLwjglAndOpenAlNatives(
                    abi = abi,
                    rendererLibDir = activeLibDir,
                    targetNativesDir = lwjglNativesDir,
                    useLwjgl34 = useLwjgl34,
                    forceReinstall = forceReinstall,
                    onProgress = onProgress
                )
            }.onFailure { if (it is CancellationException) throw it }

            val configFile = when (type) {
                RendererType.MOBILE_GLUES -> {
                    val mgDir = File(externalRenderersDir, "mobileglues")
                    mgDir.mkdirs()
                    val jsonStr = effectiveMgConfig.toJsonString()
                    File(mgDir, "mg_config.json").writeText(jsonStr)
                    File(mgDir, "config.json").apply {
                        writeText(jsonStr)
                    }
                }
                else -> null
            }

            val envVars = buildRendererEnvironment(
                type = type,
                nativeLibFile = activeLibFile,
                configFile = configFile,
                mobileGluesConfig = effectiveMgConfig,
                kryptonConfig = kryptonConfig
            ).toMutableMap()
            envVars.putAll(combinedEnv)
            envVars.remove("POJAV_RENDERER")

            val jvmProps = buildRendererJvmProperties(
                type = type,
                nativeLibFile = activeLibFile,
                lwjglNativesDir = lwjglNativesDir
            ).toMutableMap()
            jvmProps.putAll(activeConfig.jvmProperties)

            val dlopenLibs = resolveBuiltInDlopenOrder(type, activeLibDir, downloadedLibNames)

            onProgress("${type.displayName} ready", 1f)

            PreparedRenderer(
                type = type,
                nativeLibFile = activeLibFile,
                nativeLibDir = activeLibDir,
                configFile = configFile,
                environmentVars = envVars,
                jvmSystemProperties = jvmProps,
                lwjglNativesDir = lwjglNativesDir,
                dlopenLibPaths = dlopenLibs
            )
        }.onFailure { if (it is CancellationException) throw it }
    }

    private fun applyMobileGlEnvToConfig(
        base: MobileGluesConfig,
        env: Map<String, String>
    ): MobileGluesConfig {
        var result = base
        when (env["MOBILEGL_BACKEND_TYPE"]) {
            "ANGLE", "DirectVulkan" -> result = result.copy(enableANGLE = 1)
            "DirectGLES" -> result = result.copy(enableANGLE = 0)
        }
        if (env["MG_ENABLE_ANGLE"] == "1" || env["MOBILEGL_USE_ANGLE"] == "1") {
            result = result.copy(enableANGLE = 1)
        } else if (env["MOBILEGL_USE_ANGLE"] == "0") {
            result = result.copy(enableANGLE = 0)
        }
        env["MG_ENABLE_NO_ERROR"]?.toIntOrNull()?.let {
            result = result.copy(enableNoError = it)
        }
        env["MG_MULTIDRAW_MODE"]?.toIntOrNull()?.let {
            result = result.copy(multidrawMode = it)
        }
        env["MG_MAX_GLSL_CACHE_SIZE"]?.toIntOrNull()?.let {
            result = result.copy(maxGlslCacheSize = it)
        }
        env["MG_CUSTOM_GL_VERSION"]?.toIntOrNull()?.let {
            result = result.copy(customGlVersion = it)
        }
        env["MG_FSR1_SETTING"]?.toIntOrNull()?.let {
            result = result.copy(fsr1Setting = it)
        }
        env["MG_ANGLE_DEPTH_CLEAR_FIX"]?.toIntOrNull()?.let {
            result = result.copy(angleDepthClearFixMode = it)
        }
        env["MG_ENABLE_EXT_TIMER_QUERY"]?.toIntOrNull()?.let {
            result = result.copy(enableExtTimerQuery = it)
        }
        env["MG_ENABLE_EXT_COMPUTE"]?.toIntOrNull()?.let {
            result = result.copy(
                enableExtComputeShader = it,
                enableExtGL43 = it
            )
        }
        if (env["MG_ENABLE_EXT_GL43"] == "1") {
            result = result.copy(enableExtGL43 = 1)
        }
        env["MG_ENABLE_EXT_DSA"]?.toIntOrNull()?.let {
            result = result.copy(enableExtDirectStateAccess = it)
        }
        return result
    }

    private suspend fun ensureBuiltInRendererBinaries(
        type: RendererType,
        abi: RuntimeAbi,
        extAbiDir: File,
        execAbiDir: File,
        forceReinstall: Boolean,
        onProgress: (String, Float) -> Unit
    ): List<String> {
        val cacheDir = File(externalRenderersDir, ".cache").apply { mkdirs() }
        val extractedNames = mutableListOf<String>()

        when (type) {
            RendererType.KRYPTON_WRAPPER,
            RendererType.MOBILE_GLUES -> {
                val extLibFile = File(extAbiDir, type.nativeLibFileName)
                if (forceReinstall || !extLibFile.isFile || extLibFile.length() == 0L) {
                    extLibFile.setWritable(true, true)
                    val aarFile = File(cacheDir, type.aarFileName)
                    onProgress("Downloading ${type.displayName} renderer...", 0.1f)
                    downloadFile(buildRendererAarUrl(type), aarFile) { fraction ->
                        onProgress(
                            "Downloading ${type.displayName} (${(fraction * 100).toInt()}%)",
                            0.1f + fraction * 0.7f
                        )
                    }
                    onProgress("Extracting ${type.nativeLibFileName} (${abi.androidAbi})...", 0.85f)
                    extractSoFromAar(
                        aarFile = aarFile,
                        entryPath = "jni/${abi.androidAbi}/${type.nativeLibFileName}",
                        targetFile = extLibFile
                    )
                    aarFile.delete()
                }
                syncToExecDir(extLibFile, File(execAbiDir, type.nativeLibFileName), forceReinstall)
                extractedNames += type.nativeLibFileName
            }

            RendererType.KOPPER_ZINK -> {
                val expectedLibs = listOf(
                    "libcutils.so",
                    "libglapi.so",
                    "libEGL_mesa.so",
                    "libzink_dri.so",
                    "libglxshim.so"
                )
                val needsAar = forceReinstall || expectedLibs.any { name ->
                    val f = File(extAbiDir, name)
                    !f.isFile || f.length() == 0L
                }
                if (needsAar) {
                    val aarFile = File(cacheDir, type.aarFileName)
                    onProgress("Downloading ${type.displayName} (Mesa + Zink)...", 0.1f)
                    downloadFile(buildRendererAarUrl(type), aarFile) { fraction ->
                        onProgress(
                            "Downloading ${type.displayName} (${(fraction * 100).toInt()}%)",
                            0.1f + fraction * 0.65f
                        )
                    }
                    onProgress("Extracting Kopper Zink libraries (${abi.androidAbi})...", 0.80f)
                    extractZipEntriesWithPrefix(aarFile, "jni/${abi.androidAbi}/", extAbiDir)
                    aarFile.delete()
                }
                expectedLibs.forEach { name ->
                    val extFile = File(extAbiDir, name)
                    if (extFile.isFile) {
                        syncToExecDir(extFile, File(execAbiDir, name), forceReinstall)
                        extractedNames += name
                    }
                }
                val execZink = File(execAbiDir, "libzink_dri.so")
                val zinkAlias = File(execAbiDir, "zink_dri.so")
                if (execZink.isFile && !zinkAlias.exists()) {
                    runCatching {
                        android.system.Os.symlink(execZink.absolutePath, zinkAlias.absolutePath)
                    }
                }
            }

            RendererType.GL4ES,
            RendererType.FREEDRENO,
            RendererType.PANFROST,
            RendererType.VIRGL -> {
                val requiredLibs = when (type) {
                    RendererType.VIRGL -> listOf("libOSMesa_2121.so", "libvirgl_test_server.so")
                    else -> listOf(type.nativeLibFileName)
                }
                val totalLibs = requiredLibs.size.coerceAtLeast(1)
                requiredLibs.forEachIndexed { idx, soName ->
                    val extFile = File(extAbiDir, soName)
                    if (forceReinstall || !extFile.isFile || extFile.length() == 0L) {
                        extFile.setWritable(true, true)
                        val base = 0.1f + (idx.toFloat() / totalLibs) * 0.7f
                        val span = 0.7f / totalLibs
                        onProgress("Downloading ${type.displayName} ($soName)...", base)
                        downloadFile(buildRendererDirectSoUrl(soName, abi), extFile) { fraction ->
                            onProgress(
                                "Downloading $soName (${(fraction * 100).toInt()}%)",
                                base + fraction * span
                            )
                        }
                    }
                    syncToExecDir(extFile, File(execAbiDir, soName), forceReinstall)
                    extractedNames += soName
                }
            }

            RendererType.CUSTOM_PLUGIN -> Unit
        }

        // Best-effort download of Turnip Adreno Vulkan driver for Mesa Zink / Freedreno
        if (type == RendererType.KOPPER_ZINK || type == RendererType.FREEDRENO) {
            val turnipName = "libvulkan_freedreno.so"
            val extTurnip = File(extAbiDir, turnipName)
            if (!extTurnip.isFile || extTurnip.length() == 0L) {
                runCatching {
                    extTurnip.setWritable(true, true)
                    downloadFile(buildRendererDirectSoUrl(turnipName, abi), extTurnip) { _ -> }
                }.onFailure {
                    if (it is CancellationException) throw it
                    extTurnip.delete()
                }
            }
            if (extTurnip.isFile && extTurnip.length() > 0L) {
                syncToExecDir(extTurnip, File(execAbiDir, turnipName), forceReinstall)
                extractedNames += turnipName
            }
        }

        return extractedNames
    }

    private fun syncToExecDir(extFile: File, execFile: File, forceReinstall: Boolean) {
        if (execFile.absolutePath != extFile.absolutePath &&
            (forceReinstall || !execFile.isFile || execFile.length() != extFile.length())
        ) {
            execFile.setWritable(true, true)
            extFile.copyTo(execFile, overwrite = true)
        }
        setReadOnlyExecutable(extFile)
        setReadOnlyExecutable(execFile)
    }

    private fun resolveBuiltInDlopenOrder(
        type: RendererType,
        activeLibDir: File,
        availableLibs: List<String>
    ): List<String> {
        val preferredOrder = when (type) {
            RendererType.KOPPER_ZINK -> listOf(
                "libcutils.so",
                "libglapi.so",
                "libEGL_mesa.so",
                "libzink_dri.so",
                "libglxshim.so"
            )
            RendererType.VIRGL -> listOf("libOSMesa_2121.so", "libvirgl_test_server.so")
            else -> emptyList()
        }
        if (preferredOrder.isEmpty()) return emptyList()
        return preferredOrder.mapNotNull { name ->
            val f = File(activeLibDir, name)
            if (f.isFile || name in availableLibs) f.absolutePath else null
        }
    }

    /**
     * Builds the environment variables required by each ZalithLauncher2 built-in renderer.
     * Deliberately omits `POJAV_RENDERER` for Domrei launches (`DOMREI_RENDERER` is used instead)
     * so Sodium's unsupported-launcher check does not abort game startup.
     */
    fun buildRendererEnvironment(
        type: RendererType,
        nativeLibFile: File,
        configFile: File? = null,
        mobileGluesConfig: MobileGluesConfig = MobileGluesConfig(),
        kryptonConfig: KryptonWrapperConfig = KryptonWrapperConfig(),
        unlockVsync: Boolean = true
    ): Map<String, String> {
        val env = linkedMapOf<String, String>()
        val cacheDir = File(externalRenderersDir, ".cache").apply { mkdirs() }.absolutePath
        when (type) {
            RendererType.MOBILE_GLUES -> {
                val mgConfigDir = configFile?.parentFile ?: File(externalRenderersDir, "mobileglues").apply { mkdirs() }
                env["DOMREI_RENDERER"] = RendererType.MOBILE_GLUES.id
                env["SDL_OPENGL_LIBRARY"] = "opengles3_mobileglues"
                env["LIBGL_ES"] = "3"
                env["LIBGL_EGL"] = type.eglLibFileName
                env["POJAVEXEC_EGL"] = type.eglLibFileName
                env["MG_DIR_PATH"] = mgConfigDir.absolutePath
                env["MG_PLUGIN_PATH"] = nativeLibFile.absolutePath
                env["MG_MAX_GLSL_CACHE_SIZE"] = mobileGluesConfig.maxGlslCacheSize.toString()
                env["MG_ENABLE_ANGLE"] = mobileGluesConfig.enableANGLE.toString()
                env["MG_ENABLE_NO_ERROR"] = mobileGluesConfig.enableNoError.toString()
                env["MG_MULTIDRAW_MODE"] = mobileGluesConfig.multidrawMode.toString()
                if (unlockVsync) env["LIBGL_VSYNC"] = "0"
            }
            RendererType.KRYPTON_WRAPPER -> {
                env["DOMREI_RENDERER"] = RendererType.KRYPTON_WRAPPER.id
                env["SDL_OPENGL_LIBRARY"] = "opengles3"
                env["LIBGL_GL"] = kryptonConfig.glVersion.toString()
                env["LIBGL_ES"] = kryptonConfig.glesVersion.toString()
                env["LIBGL_EGL"] = type.eglLibFileName
                env["LIBGL_USE_MC_COLOR"] = if (kryptonConfig.useMcColor) "1" else "0"
                env["LIBGL_NORMALIZE"] = if (kryptonConfig.normalizeNormals) "1" else "0"
                env["LIBGL_NOERROR"] = if (kryptonConfig.noError) "1" else "0"
                env["LIBGL_MIPMAP"] = kryptonConfig.mipmapMode.toString()
                env["LIBGL_VBO"] = if (kryptonConfig.vboEnable) "1" else "0"
                env["KRYPTON_LIB_PATH"] = nativeLibFile.absolutePath
                if (unlockVsync) env["LIBGL_VSYNC"] = "0"
            }
            RendererType.GL4ES -> {
                env["DOMREI_RENDERER"] = type.id
                env["SDL_OPENGL_LIBRARY"] = type.id
                env["LIBGL_ES"] = "2"
                env["LIBGL_EGL"] = type.eglLibFileName
                env["LIBGL_MIPMAP"] = "3"
                env["LIBGL_NOERROR"] = "1"
                env["LIBGL_NOINTOVLHACK"] = "1"
                env["LIBGL_NORMALIZE"] = "1"
                if (unlockVsync) env["LIBGL_VSYNC"] = "0"
            }
            RendererType.KOPPER_ZINK -> {
                val rendererDir = nativeLibFile.parentFile
                val eglMesaFile = File(rendererDir, type.eglLibFileName)
                env["DOMREI_RENDERER"] = type.id
                env["SDL_OPENGL_LIBRARY"] = type.id
                env["LIBGL_ES"] = "3"
                env["LIBGL_EGL"] = type.eglLibFileName
                env["POJAVEXEC_EGL"] = type.eglLibFileName
                if (eglMesaFile.isFile) {
                    env["SDL_EGL_LIBRARY"] = eglMesaFile.absolutePath
                }
                if (rendererDir != null) {
                    env["LIBGL_DRIVERS_PATH"] = rendererDir.absolutePath
                }
                env["EGL_LOG_LEVEL"] = "info"
                env["LIB_MESA_NAME"] = nativeLibFile.absolutePath
                env["MESA_GLSL_CACHE_DIR"] = cacheDir
                env["MESA_GLSL_CACHE_DISABLE"] = "false"
                env["MESA_GLSL_CACHE_MAX_SIZE"] = "512M"
                env["MESA_SHADER_CACHE_MAX_SIZE"] = "512M"
                env["MESA_ANDROID_NO_KMS_SWRAST"] = "1"
                env["MESA_NO_ERROR"] = "1"
                env["mesa_glthread"] = "true"
                if (unlockVsync) env["vblank_mode"] = "0"
                env["GALLIUM_DRIVER"] = "zink"
                env["MESA_LOADER_DRIVER_OVERRIDE"] = "zink"
                env["MESA_GL_VERSION_OVERRIDE"] = "4.6"
                env["MESA_GLSL_VERSION_OVERRIDE"] = "460"
                env["force_glsl_extensions_warn"] = "true"
                env["allow_higher_compat_version"] = "true"
                env["allow_glsl_extension_directive_midshader"] = "true"
            }
            RendererType.FREEDRENO -> {
                env["DOMREI_RENDERER"] = type.id
                env["SDL_OPENGL_LIBRARY"] = type.id
                env["LIB_MESA_NAME"] = nativeLibFile.absolutePath
                env["MESA_GLSL_CACHE_DIR"] = cacheDir
                env["MESA_GLSL_CACHE_DISABLE"] = "false"
                env["MESA_GLSL_CACHE_MAX_SIZE"] = "512M"
                env["MESA_SHADER_CACHE_MAX_SIZE"] = "512M"
                env["MESA_NO_ERROR"] = "1"
                env["mesa_glthread"] = "true"
                if (unlockVsync) env["vblank_mode"] = "0"
                env["MESA_LOADER_DRIVER_OVERRIDE"] = "kgsl"
                env["GALLIUM_DRIVER"] = "freedreno"
            }
            RendererType.PANFROST -> {
                env["DOMREI_RENDERER"] = type.id
                env["SDL_OPENGL_LIBRARY"] = type.id
                env["LIB_MESA_NAME"] = nativeLibFile.absolutePath
                env["MESA_GLSL_CACHE_DIR"] = cacheDir
                env["MESA_GLSL_CACHE_DISABLE"] = "false"
                env["MESA_GLSL_CACHE_MAX_SIZE"] = "512M"
                env["MESA_SHADER_CACHE_MAX_SIZE"] = "512M"
                env["MESA_NO_ERROR"] = "1"
                env["mesa_glthread"] = "true"
                if (unlockVsync) env["vblank_mode"] = "0"
                env["GALLIUM_DRIVER"] = "panfrost"
                env["MESA_DISK_CACHE_SINGLE_FILE"] = "1"
            }
            RendererType.VIRGL -> {
                val socketFile = File(externalRenderersDir, ".virgl_test").apply { parentFile?.mkdirs() }
                env["DOMREI_RENDERER"] = type.id
                env["SDL_OPENGL_LIBRARY"] = type.id
                env["LIBGL_ES"] = "3"
                env["LIB_MESA_NAME"] = nativeLibFile.absolutePath
                env["MESA_GLSL_CACHE_DIR"] = cacheDir
                env["MESA_GLSL_CACHE_DISABLE"] = "false"
                env["MESA_NO_ERROR"] = "1"
                env["mesa_glthread"] = "true"
                if (unlockVsync) env["vblank_mode"] = "0"
                env["GALLIUM_DRIVER"] = "virpipe"
                env["OSMESA_NO_FLUSH_FRONTBUFFER"] = "1"
                env["MESA_GL_VERSION_OVERRIDE"] = "4.3"
                env["MESA_GLSL_VERSION_OVERRIDE"] = "430"
                env["VTEST_SOCKET_NAME"] = socketFile.absolutePath
            }
            RendererType.CUSTOM_PLUGIN -> {
                env["DOMREI_RENDERER"] = type.id
                env["SDL_OPENGL_LIBRARY"] = type.id
                env["LIBGL_ES"] = "3"
                env["LIBGL_EGL"] = type.eglLibFileName
            }
        }
        return env
    }

    /**
     * Builds the LWJGL/OpenGL JVM system properties (`-Dkey=value`) for the selected renderer.
     */
    fun buildRendererJvmProperties(
        type: RendererType,
        nativeLibFile: File,
        lwjglNativesDir: File? = nativeLibFile.parentFile
    ): Map<String, String> {
        val searchDir = lwjglNativesDir ?: nativeLibFile.parentFile
        val props = linkedMapOf(
            "org.lwjgl.opengl.libname" to nativeLibFile.name,
            "org.lwjgl.egl.libname" to type.eglLibFileName,
            "domrei.renderer.id" to type.id,
            "domrei.renderer.lib" to nativeLibFile.absolutePath
        )
        if (searchDir != null) {
            val freetypeSo = File(searchDir, "libfreetype.so")
            if (freetypeSo.isFile) {
                props["org.lwjgl.freetype.libname"] = freetypeSo.absolutePath
            }
            val openalSo = File(searchDir, "libopenal.so")
            if (openalSo.isFile) {
                props["org.lwjgl.openal.libname"] = openalSo.absolutePath
            }
        }
        return props
    }

    private suspend fun ensureAndroidLwjglAndOpenAlNatives(
        abi: RuntimeAbi,
        rendererLibDir: File,
        targetNativesDir: File,
        useLwjgl34: Boolean,
        forceReinstall: Boolean,
        onProgress: (String, Float) -> Unit
    ) {
        // Remove stale LWJGL/OpenAL/JNA copies from rendererLibDir without deleting companion renderer .so files
        rendererLibDir.listFiles()?.forEach { file ->
            if (file.isFile && file.name in LEGACY_SHARED_LWJGL_SO_NAMES) {
                file.setWritable(true, true)
                file.delete()
            }
        }

        val sharedCommonDir = File(internalExecRenderersDir, "natives/${abi.androidAbi}").apply { mkdirs() }
        targetNativesDir.mkdirs()
        val cacheDir = File(externalRenderersDir, ".cache").apply { mkdirs() }

        val lwjglVersion = if (useLwjgl34) "3.4.1" else "3.3.3"
        val lwjglMarker = File(targetNativesDir, "liblwjgl.so")
        val lwjgl34Marker = File(targetNativesDir, "liblwjgl_spng.so")
        val needsLwjglDownload = forceReinstall ||
            !lwjglMarker.isFile || lwjglMarker.length() == 0L ||
            (useLwjgl34 && (!lwjgl34Marker.isFile || lwjgl34Marker.length() == 0L))
        if (needsLwjglDownload) {
            val aarName = if (useLwjgl34) LWJGL_341_NATIVES_AAR else LWJGL_NATIVES_AAR
            val lwjglAar = File(cacheDir, aarName)
            onProgress("Downloading Android LWJGL $lwjglVersion natives...", 0.88f)
            downloadFile(buildLwjglNativesAarUrl(useLwjgl34), lwjglAar) { fraction ->
                onProgress("Downloading LWJGL $lwjglVersion natives (${(fraction * 100).toInt()}%)", 0.88f + fraction * 0.06f)
            }
            extractLwjglNativesFromAar(
                aarFile = lwjglAar,
                abi = abi,
                useLwjgl34 = useLwjgl34,
                targetDir = targetNativesDir
            )
            lwjglAar.delete()
        }

        val shadercTarget = File(targetNativesDir, "libshaderc.so")
        if (forceReinstall || !shadercTarget.isFile || shadercTarget.length() == 0L) {
            val existingShaderc = listOf(
                File(sharedCommonDir, "libshaderc.so"),
                File(getLwjglNativesDir(abi, useLwjgl34 = false), "libshaderc.so")
            ).firstOrNull { it.isFile && it.length() > 0L }
            if (existingShaderc != null) {
                shadercTarget.setWritable(true, true)
                existingShaderc.copyTo(shadercTarget, overwrite = true)
                setReadOnlyExecutable(shadercTarget)
            } else if (useLwjgl34) {
                val fallbackAar = File(cacheDir, LWJGL_NATIVES_AAR)
                onProgress("Downloading LWJGL Shaderc native...", 0.92f)
                downloadFile(buildLwjglNativesAarUrl(useLwjgl34 = false), fallbackAar) { fraction ->
                    onProgress("Downloading libshaderc.so (${(fraction * 100).toInt()}%)", 0.90f + fraction * 0.04f)
                }
                shadercTarget.setWritable(true, true)
                extractSoFromAar(
                    aarFile = fallbackAar,
                    entryPath = "assets/app_runtime/lwjgl/3.3.3/natives/${abi.androidAbi}/libshaderc.so",
                    targetFile = shadercTarget
                )
                setReadOnlyExecutable(shadercTarget)
                fallbackAar.delete()
            }
        }

        val openAlMarker = File(sharedCommonDir, "libopenal.so")
        if (forceReinstall || !openAlMarker.isFile || openAlMarker.length() == 0L) {
            val openAlAar = File(cacheDir, OPENAL_SOFT_AAR)
            onProgress("Downloading OpenAL Soft audio engine...", 0.95f)
            downloadFile("$DOMREI_LIBS_BASE_URL/$OPENAL_SOFT_AAR", openAlAar) { fraction ->
                onProgress("Downloading OpenAL Soft (${(fraction * 100).toInt()}%)", 0.95f + fraction * 0.04f)
            }
            openAlMarker.setWritable(true, true)
            extractSoFromAar(
                aarFile = openAlAar,
                entryPath = "jni/${abi.androidAbi}/libopenal.so",
                targetFile = openAlMarker
            )
            setReadOnlyExecutable(openAlMarker)
            openAlAar.delete()
        }

        val jnaMarker = File(sharedCommonDir, "libjnidispatch.so")
        if (forceReinstall || !jnaMarker.isFile || jnaMarker.length() == 0L) {
            onProgress("Downloading Android JNA native library...", 0.97f)
            jnaMarker.setWritable(true, true)
            downloadFile(
                url = "$DOMREI_ASSETS_BASE_URL/runtimes/jna/5.17.0/natives/${abi.androidAbi}/libjnidispatch.so",
                targetFile = jnaMarker
            ) { _ -> }
            setReadOnlyExecutable(jnaMarker)
        }

        if (useLwjgl34) {
            val spvcMarker = File(sharedCommonDir, "libspirv-cross-c-shared.so")
            if (forceReinstall || !spvcMarker.isFile || spvcMarker.length() == 0L) {
                val spvcAar = File(cacheDir, SPIRV_CROSS_NATIVES_AAR)
                onProgress("Downloading SPIRV-Cross shader compiler natives...", 0.97f)
                downloadFile(buildSpirvCrossAarUrl(), spvcAar) { fraction ->
                    onProgress("Downloading SPIRV-Cross (${(fraction * 100).toInt()}%)", 0.97f + fraction * 0.01f)
                }
                spvcMarker.setWritable(true, true)
                extractSoFromAar(
                    aarFile = spvcAar,
                    entryPath = "jni/${abi.androidAbi}/libspirv-cross-c-shared.so",
                    targetFile = spvcMarker
                )
                setReadOnlyExecutable(spvcMarker)
                spvcAar.delete()
            }
        }

        val sharedNames = if (useLwjgl34) {
            listOf("libopenal.so", "libjnidispatch.so", "libspirv-cross-c-shared.so")
        } else {
            listOf("libopenal.so", "libjnidispatch.so")
        }
        for (sharedName in sharedNames) {
            val src = File(sharedCommonDir, sharedName)
            if (src.isFile && src.length() > 0L) {
                val dest = File(targetNativesDir, sharedName)
                if (forceReinstall || !dest.isFile || dest.length() != src.length()) {
                    dest.setWritable(true, true)
                    src.copyTo(dest, overwrite = true)
                    setReadOnlyExecutable(dest)
                }
            }
        }

        val lwjglJarsDir = File(internalExecRenderersDir, "lwjgl/$lwjglVersion/jars").apply { mkdirs() }
        val sourceMarkerFile = File(lwjglJarsDir, LWJGL_SOURCE_MARKER_FILE)
        val sourceChanged = runCatching {
            !sourceMarkerFile.isFile || sourceMarkerFile.readText().trim() != AMETHYST_LWJGL_SOURCE_VERSION
        }.getOrDefault(true)
        val jarNames = if (useLwjgl34) ANDROID_LWJGL_341_JARS else ANDROID_LWJGL_333_JARS
        val expectedJarNames = jarNames.toSet() + "00-domrei-glfw-bridge.jar"
        if (sourceChanged || forceReinstall) {
            lwjglJarsDir.listFiles()?.forEach { file ->
                if (file.isFile && (file.name.endsWith(".jar") || file.name.contains(".domrei_patch_"))) {
                    file.delete()
                }
            }
        } else {
            lwjglJarsDir.listFiles()?.forEach { file ->
                if (file.isFile &&
                    (file.name.endsWith(".jar") || file.name.contains(".domrei_patch_")) &&
                    expectedJarNames.none { expected -> file.name == expected || file.name.startsWith("$expected.domrei_patch_") }
                ) {
                    file.delete()
                }
            }
        }

        val bridgeJarFile = File(lwjglJarsDir, "00-domrei-glfw-bridge.jar")
        runCatching {
            appContext?.assets?.open("domrei-glfw-bridge.jar")?.use { input ->
                bridgeJarFile.setWritable(true, true)
                FileOutputStream(bridgeJarFile).use { output ->
                    input.copyTo(output, bufferSize = 16 * 1024)
                }
            }
        }

        val baseUrl = "$AMETHYST_LWJGL_BASE_URL/$lwjglVersion"
        for ((index, jarName) in jarNames.withIndex()) {
            val jarFile = File(lwjglJarsDir, jarName)
            if (sourceChanged || forceReinstall || !jarFile.isFile || jarFile.length() == 0L) {
                onProgress(
                    "Downloading LWJGL $lwjglVersion ($jarName)...",
                    0.97f + (index.toFloat() / jarNames.size) * 0.02f
                )
                downloadFile(
                    url = "$baseUrl/$jarName",
                    targetFile = jarFile
                ) { _ -> }
            }
        }
        sourceMarkerFile.writeText(AMETHYST_LWJGL_SOURCE_VERSION)
    }

    internal fun extractLwjglNativesFromAar(
        aarFile: File,
        abi: RuntimeAbi,
        useLwjgl34: Boolean,
        targetDir: File
    ) {
        val lwjglVersion = if (useLwjgl34) "3.4.1" else "3.3.3"
        val candidatePrefixes = listOf(
            "assets/components/lwjgl-$lwjglVersion-natives/${abi.androidAbi}/",
            "assets/app_runtime/lwjgl/$lwjglVersion/natives/${abi.androidAbi}/",
            "jni/${abi.androidAbi}/",
            "${abi.androidAbi}/"
        )
        for (prefix in candidatePrefixes) {
            if (extractZipEntriesWithPrefix(aarFile, prefix, targetDir) > 0) {
                return
            }
        }
        throw IOException("No native libraries for ABI ${abi.androidAbi} found in ${aarFile.name}")
    }

    private fun extractZipEntriesWithPrefix(archiveFile: File, prefix: String, targetDir: File): Int {
        var count = 0
        ZipFile(archiveFile).use { zip ->
            val entries = zip.entries()
            while (entries.hasMoreElements()) {
                val entry = entries.nextElement()
                if (!entry.isDirectory && entry.name.startsWith(prefix) && entry.name.endsWith(".so")) {
                    val fileName = entry.name.removePrefix(prefix)
                    if (fileName.contains('/')) continue
                    val outFile = File(targetDir, fileName)
                    outFile.setWritable(true, true)
                    zip.getInputStream(entry).use { input ->
                        FileOutputStream(outFile).use { output ->
                            input.copyTo(output, bufferSize = 32 * 1024)
                        }
                    }
                    setReadOnlyExecutable(outFile)
                    count++
                }
            }
        }
        return count
    }

    private fun setReadOnlyExecutable(file: File) {
        file.setReadable(true, false)
        file.setExecutable(true, false)
        file.setWritable(false, false)
    }

    internal fun extractSoFromAar(aarFile: File, entryPath: String, targetFile: File) {
        targetFile.parentFile?.mkdirs()
        ZipFile(aarFile).use { zip ->
            val entry = zip.getEntry(entryPath)
                ?: throw IOException("Native library entry '$entryPath' not found inside ${aarFile.name}")
            zip.getInputStream(entry).use { input ->
                FileOutputStream(targetFile).use { output ->
                    input.copyTo(output, bufferSize = 32 * 1024)
                }
            }
        }
        targetFile.setReadable(true, false)
        targetFile.setExecutable(true, false)
    }

    private fun getRendererAbiDir(baseDir: File, type: RendererType, abi: RuntimeAbi): File {
        return File(baseDir, "${type.id}/${abi.androidAbi}")
    }

    private suspend fun downloadFile(
        url: String,
        targetFile: File,
        onProgress: (Float) -> Unit
    ) {
        currentCoroutineContext().ensureActive()
        targetFile.parentFile?.mkdirs()
        val tempFile = File(targetFile.parentFile, "${targetFile.name}.part")
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 20_000
            readTimeout = 60_000
            setRequestProperty("User-Agent", USER_AGENT)
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) {
                throw IOException("HTTP $code downloading $url")
            }
            val total = connection.contentLengthLong
            var readTotal = 0L
            connection.inputStream.use { input ->
                FileOutputStream(tempFile).use { output ->
                    val buffer = ByteArray(32 * 1024)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        readTotal += read
                        if (total > 0L) {
                            onProgress((readTotal.toFloat() / total.toFloat()).coerceIn(0f, 1f))
                        }
                    }
                }
            }
            if (targetFile.exists()) {
                targetFile.delete()
            }
            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }
        } catch (t: Throwable) {
            tempFile.delete()
            throw t
        } finally {
            connection.disconnect()
        }
    }

    companion object {
        const val DOMREI_LIBS_BASE_URL =
            "https://raw.githubusercontent.com/STMCGaming/Domrei-Runtimes/main/libs"
        const val DOMREI_ASSETS_BASE_URL =
            "https://raw.githubusercontent.com/STMCGaming/Domrei-Runtimes/main"
        const val ZALITH2_LIBS_BASE_URL =
            "https://raw.githubusercontent.com/ZalithLauncher/ZalithLauncher2/main/ZalithLauncher/libs"
        const val ZALITH2_JNILIBS_BASE_URL =
            "https://raw.githubusercontent.com/ZalithLauncher/ZalithLauncher2/main/ZalithLauncher/src/main/jniLibs"
        const val AMETHYST_LIBS_BASE_URL =
            "https://raw.githubusercontent.com/AngelAuraMC/Amethyst-Android/v3_openjdk/app_pojavlauncher/libs"
        const val AMETHYST_LWJGL_BASE_URL =
            "https://raw.githubusercontent.com/AngelAuraMC/Amethyst-Android/v3_openjdk/app_pojavlauncher/src/main/assets/components/lwjgl3"
        private const val LWJGL_NATIVES_AAR = "lwjgl-3.3.3-natives-release.aar"
        private const val LWJGL_341_NATIVES_AAR = "lwjgl-3.4.1-natives-release.aar"
        private const val SPIRV_CROSS_NATIVES_AAR = "spirv-cross-natives.aar"
        private const val OPENAL_SOFT_AAR = "openal-soft-release.aar"
        private const val LWJGL_SOURCE_MARKER_FILE = ".domrei_lwjgl_source"
        private const val AMETHYST_LWJGL_SOURCE_VERSION = "amethyst_v1"
        private const val PLUGIN_SCAN_CACHE_TTL_NANOS = 5_000_000_000L

        private val LEGACY_SHARED_LWJGL_SO_NAMES = setOf(
            "liblwjgl.so",
            "liblwjgl_nanovg.so",
            "liblwjgl_opengl.so",
            "liblwjgl_spng.so",
            "liblwjgl_stb.so",
            "liblwjgl_tinyfd.so",
            "liblwjgl_vma.so",
            "libshaderc.so",
            "libfreetype.so",
            "libopenal.so",
            "libjnidispatch.so",
            "libspirv-cross-c-shared.so"
        )
        private val ANDROID_LWJGL_333_JARS = listOf(
            "lwjgl.jar",
            "lwjgl-3.3.3-merged-modules.jar",
            "lwjgl-freetype.jar",
            "lwjgl-nanovg.jar",
            "lwjgl-openal.jar",
            "lwjgl-shaderc.jar",
            "lwjgl-spvc.jar",
            "lwjgl-stb.jar",
            "lwjgl-tinyfd.jar",
            "lwjgl-vma.jar"
        )
        private val ANDROID_LWJGL_341_JARS = listOf(
            "lwjgl.jar",
            "lwjgl-3.4.1-merged-modules.jar",
            "lwjgl-freetype.jar",
            "lwjgl-nanovg.jar",
            "lwjgl-openal.jar",
            "lwjgl-sdl.jar",
            "lwjgl-shaderc.jar",
            "lwjgl-spng.jar",
            "lwjgl-spvc.jar",
            "lwjgl-stb.jar",
            "lwjgl-tinyfd.jar",
            "lwjgl-vma.jar",
            "lwjgl-vulkan.jar"
        )
        private const val USER_AGENT = "DomreiLauncher-GameEngine/1.0"

        internal fun parseV1PluginMetadata(
            pkgName: String,
            appLabel: String,
            nativeDir: File,
            rendererMeta: String?,
            des: String?,
            pojavEnv: String?,
            fallbackGlPath: String? = null,
            fallbackEglPath: String? = null,
            fallbackDlopenLibs: String? = null,
            minMcVer: String? = null,
            maxMcVer: String? = null
        ): RendererPlugin? {
            var rendererId = pkgName
            var glName = "libGL.so"
            var eglName = "libEGL.so"
            val displayName = des?.takeIf { it.isNotBlank() } ?: appLabel
            val envMap = linkedMapOf<String, String>()
            val dlopenLibs = mutableListOf<String>()

            if (!rendererMeta.isNullOrBlank() && rendererMeta.contains(':')) {
                val parts = rendererMeta.split(":")
                if (parts.size < 3) return null
                rendererId = parts[0].ifBlank { pkgName }
                glName = parts[1].ifBlank { "libGL.so" }
                val rawEgl = parts[2].ifBlank { "libEGL.so" }
                eglName = if (rawEgl.startsWith("/")) {
                    "${nativeDir.absolutePath}$rawEgl"
                } else {
                    rawEgl
                }
            } else {
                glName = rendererMeta?.takeIf { it.isNotBlank() } ?: fallbackGlPath ?: glName
                eglName = fallbackEglPath?.takeIf { it.isNotBlank() } ?: eglName
                fallbackDlopenLibs
                    ?.split(',')
                    ?.map { it.trim() }
                    ?.filter { it.isNotEmpty() }
                    ?.let { dlopenLibs.addAll(it) }
            }

            if (!pojavEnv.isNullOrBlank()) {
                pojavEnv.split(':').forEach { entry ->
                    val eqIdx = entry.indexOf('=')
                    if (eqIdx > 0) {
                        val key = entry.substring(0, eqIdx).trim()
                        val value = entry.substring(eqIdx + 1).trim()
                        when (key) {
                            "POJAV_RENDERER" -> rendererId = value
                            "DLOPEN" -> {
                                value.split(',')
                                    .map { it.trim() }
                                    .filter { it.isNotEmpty() }
                                    .forEach { lib -> dlopenLibs.add(lib) }
                            }
                            "LIB_MESA_NAME", "MESA_LIBRARY" -> {
                                envMap[key] = if (value.startsWith("/")) value else "${nativeDir.absolutePath}/$value"
                            }
                            else -> envMap[key] = value
                        }
                    }
                }
            }

            envMap["DOMREI_RENDERER"] = rendererId
            envMap["SDL_OPENGL_LIBRARY"] = rendererId

            return RendererPlugin(
                id = pkgName,
                displayName = displayName,
                glLibFileName = glName,
                eglLibFileName = eglName,
                nativeLibDir = nativeDir,
                primaryLibFile = File(nativeDir, glName),
                dlopenLibPaths = dlopenLibs,
                environment = envMap,
                sourcePackage = pkgName,
                isInstalledApp = true,
                minMcVer = minMcVer,
                maxMcVer = maxMcVer,
                summary = "From plugin: $appLabel",
                isConfigurable = false
            )
        }
    }
}
