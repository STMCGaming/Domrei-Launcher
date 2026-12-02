package com.domrei.gameengine.renderer

import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Selectable configuration item for a configurable renderer or ZalithLauncher2 V2 plugin (`SelectableEnv`).
 */
data class RendererConfigSelectable(
    val key: String,
    val title: String,
    val options: List<String>,
    val defaultValue: String,
    val checkBeforeUsage: Boolean = false,
    val defaultChecked: Boolean = true,
    val optionLabels: Map<String, String> = emptyMap(),
    val description: String? = null
)

/**
 * Toggleable switch configuration item (`ToggleableEnv` or boolean config field).
 */
data class RendererConfigToggleable(
    val key: String,
    val title: String,
    val value: String = "1",
    val defaultEnabled: Boolean = false,
    val description: String? = null,
    val disabledValue: String? = null
)

/**
 * Editable text or numeric configuration item (`CustomizableEnv` or numeric setting).
 */
data class RendererConfigCustomizable(
    val key: String,
    val title: String,
    val defaultValue: String = "",
    val description: String? = null,
    val isNumber: Boolean = false
)

/**
 * Full configuration specification for a configurable renderer plugin (e.g., V2 plugin).
 */
data class RendererConfigSpec(
    val selectables: List<RendererConfigSelectable> = emptyList(),
    val toggleables: List<RendererConfigToggleable> = emptyList(),
    val customizables: List<RendererConfigCustomizable> = emptyList()
) {
    val isEmpty: Boolean
        get() = selectables.isEmpty() && toggleables.isEmpty() && customizables.isEmpty()

    val isNotEmpty: Boolean
        get() = !isEmpty
}

/**
 * Persisted state of user selections and toggles for a configurable renderer.
 */
data class RendererConfigState(
    val selectedValues: Map<String, String> = emptyMap(),
    val selectedEnabled: Map<String, Boolean> = emptyMap(),
    val toggledKeys: Map<String, Boolean> = emptyMap(),
    val customValues: Map<String, String> = emptyMap()
)

/**
 * Legacy / preset single-choice option (used by plugins defining preset modes).
 */
data class RendererConfigOption(
    val id: String,
    val displayName: String,
    val description: String = "",
    val environment: Map<String, String> = emptyMap(),
    val jvmProperties: Map<String, String> = emptyMap()
)

/**
 * Unified descriptor representing either a built-in renderer or an installed/imported plugin.
 */
data class RendererDescriptor(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val isPlugin: Boolean,
    val builtInType: RendererType? = null,
    val pluginInfo: RendererPlugin? = null
) {
    val effectiveType: RendererType
        get() = builtInType ?: RendererType.CUSTOM_PLUGIN

    companion object {
        fun fromBuiltIn(type: RendererType): RendererDescriptor = RendererDescriptor(
            id = type.id,
            displayName = type.displayName,
            subtitle = type.subtitle,
            isPlugin = false,
            builtInType = type,
            pluginInfo = null
        )

        fun fromPlugin(plugin: RendererPlugin): RendererDescriptor {
            val subtitleText = plugin.summary?.takeIf { it.isNotBlank() }
                ?: if (plugin.isInstalledApp && !plugin.sourcePackage.isNullOrBlank()) {
                    "From plugin: ${plugin.sourcePackage}"
                } else {
                    "Plugin • ${plugin.glLibFileName}"
                }
            return RendererDescriptor(
                id = "plugin:${plugin.id}",
                displayName = plugin.displayName,
                subtitle = subtitleText,
                isPlugin = true,
                builtInType = null,
                pluginInfo = plugin
            )
        }
    }
}

/**
 * External ZalithLauncher2 (V1/V2) or FCL renderer plugin metadata.
 */
data class RendererPlugin(
    val id: String,
    val displayName: String,
    val glLibFileName: String = "libGL.so",
    val eglLibFileName: String = "libEGL.so",
    val nativeLibDir: File,
    val primaryLibFile: File,
    val dlopenLibPaths: List<String> = emptyList(),
    val environment: Map<String, String> = emptyMap(),
    val jvmProperties: Map<String, String> = emptyMap(),
    val configSpec: RendererConfigSpec = RendererConfigSpec(),
    val configurations: List<RendererConfigOption> = emptyList(),
    val sourceFile: File? = null,
    val sourcePackage: String? = null,
    val isInstalledApp: Boolean = false,
    val minMcVer: String? = null,
    val maxMcVer: String? = null,
    val summary: String? = null,
    val isConfigurable: Boolean = false
)

/**
 * Structured parsed result of a ZalithLauncher2 V2 `fclPlugin_V2` JSON or archive manifest.
 */
data class PluginConfigData(
    val id: String,
    val displayName: String,
    val glLibFileName: String,
    val eglLibFileName: String,
    val dlopenLibPaths: List<String> = emptyList(),
    val environment: Map<String, String> = emptyMap(),
    val jvmProperties: Map<String, String> = emptyMap(),
    val configSpec: RendererConfigSpec = RendererConfigSpec(),
    val configurations: List<RendererConfigOption> = emptyList(),
    val minMcVer: String? = null,
    val maxMcVer: String? = null
) {
    /**
     * Returns a copy with any `**|**` relative library prefixes resolved against [nativeLibDir].
     */
    fun resolveNativePaths(nativeLibDir: File): PluginConfigData {
        val resolveStar: (String) -> String = { raw ->
            if (raw.startsWith("**|")) {
                File(nativeLibDir, raw.removePrefix("**|").trimStart('/')).absolutePath
            } else {
                raw
            }
        }
        return copy(
            glLibFileName = File(resolveStar(glLibFileName)).name.ifBlank { glLibFileName },
            eglLibFileName = if (eglLibFileName.startsWith("**|") || eglLibFileName.startsWith("/")) {
                resolveStar(eglLibFileName)
            } else {
                eglLibFileName
            },
            dlopenLibPaths = dlopenLibPaths.map(resolveStar),
            environment = environment.mapValues { (_, v) -> resolveStar(v) }
        )
    }

    companion object {
        fun parse(
            jsonStr: String,
            fallbackId: String,
            fallbackName: String,
            resolveText: ((String) -> String?)? = null
        ): PluginConfigData {
            val json = JSONObject(jsonStr)
            val id = json.optString("rendererId")
                .ifBlank { json.optString("id") }
                .ifBlank { fallbackId }
            val displayName = json.optString("displayName")
                .ifBlank { json.optString("name") }
                .ifBlank { fallbackName }

            val rawGl = json.optString("rendererGLPath")
                .ifBlank { json.optString("glPath") }
                .ifBlank { json.optString("glLibFileName") }
                .ifBlank { "libGL.so" }
            val glLibFileName = rawGl.removePrefix("**|").substringAfterLast('/')

            val rawEgl = json.optString("rendererEGLPath")
                .ifBlank { json.optString("eglPath") }
                .ifBlank { json.optString("eglLibFileName") }
                .ifBlank { "libEGL.so" }
            val eglLibFileName = if (rawEgl.startsWith("**|")) {
                rawEgl.removePrefix("**|").substringAfterLast('/')
            } else {
                rawEgl
            }

            val dlopenLibs = mutableListOf<String>()
            val dlopenArr = json.optJSONArray("dlopenLibPaths")
            if (dlopenArr != null) {
                for (i in 0 until dlopenArr.length()) {
                    val path = dlopenArr.optString(i)
                    if (path.isNotBlank()) dlopenLibs.add(path)
                }
            }

            val envMap = linkedMapOf<String, String>()
            val selectables = mutableListOf<RendererConfigSelectable>()
            val toggleables = mutableListOf<RendererConfigToggleable>()
            val customizables = mutableListOf<RendererConfigCustomizable>()

            fun extractMetaTitle(raw: Any?, defaultTitle: String): String {
                val rawKey = when (raw) {
                    is JSONObject -> raw.optString("key")
                        .ifBlank { raw.optString("resName") }
                        .ifBlank { raw.optString("value") }
                        .ifBlank { raw.optString("title") }
                    is String -> raw
                    else -> ""
                }.trim()

                if (rawKey.isBlank()) return defaultTitle
                resolveText?.invoke(rawKey)?.takeIf { it.isNotBlank() }?.let { return it }
                if (!rawKey.contains('_') && rawKey.any { it.isWhitespace() || it.isUpperCase() }) {
                    return rawKey
                }
                return rawKey
                    .removePrefix("title_")
                    .removePrefix("env_")
                    .replace('_', ' ')
                    .split(' ')
                    .filter { it.isNotBlank() }
                    .joinToString(" ") { w -> w.replaceFirstChar { it.uppercaseChar() } }
                    .ifBlank { defaultTitle }
            }

            fun parseEnvEntry(item: JSONObject) {
                val key = item.optString("key").ifBlank { return }
                val explicitType = item.optString("type").lowercase()
                val isSelectable = item.has("items") || explicitType.contains("selectable")
                val isToggleable = item.has("toggle") || explicitType.contains("toggleable")
                val isCustomizable = explicitType.contains("customizable") ||
                    (!isSelectable && !isToggleable && item.has("defaultValue") && !item.has("value"))

                when {
                    isSelectable -> {
                        val itemsAny = item.opt("items")
                        val options = mutableListOf<String>()
                        var defaultVal = item.optString("defaultValue")
                        when (itemsAny) {
                            is JSONArray -> {
                                if (defaultVal.isNotBlank()) options.add(defaultVal)
                                for (k in 0 until itemsAny.length()) {
                                    val opt = itemsAny.optString(k)
                                    if (opt.isNotBlank()) options.add(opt)
                                }
                            }
                            is JSONObject -> {
                                if (defaultVal.isBlank()) {
                                    defaultVal = itemsAny.optString("defaultValue")
                                }
                                if (defaultVal.isNotBlank()) options.add(defaultVal)
                                val valsArr = itemsAny.optJSONArray("values")
                                if (valsArr != null) {
                                    for (k in 0 until valsArr.length()) {
                                        val opt = valsArr.optString(k)
                                        if (opt.isNotBlank()) options.add(opt)
                                    }
                                }
                            }
                        }
                        val distinctOptions = options.distinct()
                        val effectiveDefault = defaultVal.ifBlank { distinctOptions.firstOrNull().orEmpty() }
                        if (distinctOptions.isNotEmpty()) {
                            val title = extractMetaTitle(item.opt("title"), key)
                            val desc = extractMetaTitle(item.opt("description"), "").takeIf { it.isNotBlank() }
                            val hasCheck = item.has("check") && !item.isNull("check")
                            val defaultChecked = if (hasCheck) item.optBoolean("check", true) else true
                            selectables.add(
                                RendererConfigSelectable(
                                    key = key,
                                    title = title,
                                    options = distinctOptions,
                                    defaultValue = effectiveDefault,
                                    checkBeforeUsage = hasCheck,
                                    defaultChecked = defaultChecked,
                                    description = desc
                                )
                            )
                        }
                    }

                    isToggleable -> {
                        val toggleDefault = item.optBoolean("toggle", true)
                        val toggleVal = item.optString("value").ifBlank { "1" }
                        val title = extractMetaTitle(item.opt("title"), key)
                        val desc = extractMetaTitle(item.opt("description"), "").takeIf { it.isNotBlank() }
                        toggleables.add(
                            RendererConfigToggleable(
                                key = key,
                                title = title,
                                value = toggleVal,
                                defaultEnabled = toggleDefault,
                                description = desc
                            )
                        )
                    }

                    isCustomizable -> {
                        val title = extractMetaTitle(item.opt("title"), key)
                        val defaultVal = item.optString("defaultValue")
                        val desc = extractMetaTitle(item.opt("description"), "").takeIf { it.isNotBlank() }
                        customizables.add(
                            RendererConfigCustomizable(
                                key = key,
                                title = title,
                                defaultValue = defaultVal,
                                description = desc
                            )
                        )
                    }

                    else -> {
                        val value = item.optString("value")
                        envMap[key] = value
                    }
                }
            }

            val envAny = json.opt("env") ?: json.opt("environment")
            when (envAny) {
                is JSONArray -> {
                    for (i in 0 until envAny.length()) {
                        envAny.optJSONObject(i)?.let(::parseEnvEntry)
                    }
                }
                is JSONObject -> {
                    val normalArr = envAny.optJSONArray("normal")
                    if (normalArr != null) {
                        for (i in 0 until normalArr.length()) {
                            normalArr.optJSONObject(i)?.let { item ->
                                val k = item.optString("key")
                                val v = item.optString("value")
                                if (k.isNotBlank()) envMap[k] = v
                            }
                        }
                    } else {
                        val keys = envAny.keys()
                        while (keys.hasNext()) {
                            val k = keys.next()
                            envMap[k] = envAny.optString(k)
                        }
                    }
                }
            }

            val jvmMap = linkedMapOf<String, String>()
            val jvmArr = json.optJSONArray("jvmArgs")
            if (jvmArr != null) {
                for (i in 0 until jvmArr.length()) {
                    val arg = jvmArr.optString(i)
                    if (arg.startsWith("-D") && arg.contains('=')) {
                        val eqIdx = arg.indexOf('=')
                        val k = arg.substring(2, eqIdx)
                        val v = arg.substring(eqIdx + 1)
                        jvmMap[k] = v
                    }
                }
            }

            val minMcVer = json.optString("minMCVer")
                .ifBlank { json.optString("minMcVer") }
                .takeIf { it.isNotBlank() && it != "null" }
            val maxMcVer = json.optString("maxMCVer")
                .ifBlank { json.optString("maxMcVer") }
                .takeIf { it.isNotBlank() && it != "null" }

            return PluginConfigData(
                id = id,
                displayName = displayName,
                glLibFileName = glLibFileName,
                eglLibFileName = eglLibFileName,
                dlopenLibPaths = dlopenLibs,
                environment = envMap,
                jvmProperties = jvmMap,
                configSpec = RendererConfigSpec(
                    selectables = selectables,
                    toggleables = toggleables,
                    customizables = customizables
                ),
                minMcVer = minMcVer,
                maxMcVer = maxMcVer
            )
        }
    }
}
