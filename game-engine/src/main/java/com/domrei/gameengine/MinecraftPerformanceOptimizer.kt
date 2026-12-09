package com.domrei.gameengine

import android.os.Build
import com.domrei.gameengine.renderer.RendererType
import com.domrei.gameengine.runtime.JavaRuntimeVersion
import java.io.File

/**
 * Major mobile GPU architectures across Android OEMs (Qualcomm Snapdragon, MediaTek Dimensity/Helio,
 * Samsung Exynos, Google Tensor, HiSilicon Kirin, and Imagination PowerVR).
 */
enum class GpuVendor(val id: String) {
    ADRENO("adreno"),
    MALI("mali"),
    POWERVR("powervr"),
    UNKNOWN("unknown"),
}

/**
 * Selectable JVM Garbage Collector profiles tuned for high-FPS Minecraft gameplay on Android.
 */
enum class JvmGcMode(
    val id: String,
    val displayName: String,
    val description: String,
) {
    G1_TUNED(
        id = "g1_tuned",
        displayName = "G1GC (Low-Pause Tuned)",
        description = "Balanced low-stutter GC tuned for stable mobile frame pacing (Recommended)",
    ),
    ZGC(
        id = "zgc",
        displayName = "ZGC (Ultra-Low Latency)",
        description = "Sub-millisecond GC pauses on JRE 17+ (Generational on JRE 21+)",
    ),
    SHENANDOAH(
        id = "shenandoah",
        displayName = "Shenandoah (Concurrent)",
        description = "Concurrent compaction to minimize frame drops on supported JREs",
    ),
    PARALLEL(
        id = "parallel",
        displayName = "ParallelGC (Max Throughput)",
        description = "Highest raw GC throughput when spare CPU cores are available",
    );

    companion object {
        fun fromId(id: String?): JvmGcMode {
            val normalized = id?.trim() ?: return G1_TUNED
            return entries.firstOrNull { it.id.equals(normalized, ignoreCase = true) } ?: G1_TUNED
        }
    }
}

/**
 * Produces low-latency HotSpot GC & VM flags, cross-brand GPU/driver environment hints,
 * and safe `options.txt` mobile FPS defaults compatible with JRE 8, 17, 21, and 25.
 */
object MinecraftPerformanceOptimizer {

    /**
     * Minecraft's maximum `maxFps` slider value. With VSync disabled this is the standard
     * "unlimited FPS" behavior used by ZalithLauncher/DroidLauncher/AmethystLauncher; the game
     * still runs as fast as the device allows. Explicit player caps are never overwritten.
     */
    private const val DEFAULT_UNCAPPED_MAX_FPS = 260

    /** Marker written by the temporary 60-FPS policy build; used only to undo that default once. */
    private const val LEGACY_STABLE_FPS_MARKER_FILE = ".domrei_fps_policy_v2"
    private const val FPS_POLICY_MARKER_FILE = ".domrei_fps_policy_v3"

    /**
     * Classifies the device GPU/SoC architecture from system identifiers so renderer environment
     * tuning adapts cleanly across Qualcomm, MediaTek, Samsung, Google Tensor, and PowerVR phones.
     */
    fun detectGpuVendor(
        hardware: String?,
        socModel: String? = null,
        board: String? = null,
        rendererHint: String? = null,
    ): GpuVendor {
        val signature = listOfNotNull(hardware, socModel, board, rendererHint)
            .joinToString(" ")
            .lowercase()
        if (signature.isBlank()) return GpuVendor.UNKNOWN
        val tokens = signature.split(Regex("[^a-z0-9_]+")).filter { it.isNotEmpty() }.toSet()

        // Explicit GPU names (from GL_RENDERER hints or device descriptors) override SoC defaults
        // because some SoCs (e.g. MediaTek Helio P35 / mt6765) pair with PowerVR instead of Mali.
        if ("adreno" in signature) return GpuVendor.ADRENO
        if ("powervr" in signature || "imagination" in signature || "rogue" in signature) return GpuVendor.POWERVR
        if ("mali" in signature || "immortalis" in signature) return GpuVendor.MALI

        val adrenoSubstrings = listOf(
            "qcom", "qualcomm", "snapdragon",
            "sm8", "sm7", "sm6", "sdm", "msm",
            "taro", "kalama", "pineapple", "lahaina", "kona", "waipio", "kailua",
        )
        if ("sun" in tokens || adrenoSubstrings.any { it in signature }) return GpuVendor.ADRENO

        val powerVrSocTokens = listOf("mt6765", "mt6762", "bxs", "ge83", "gm9")
        if (powerVrSocTokens.any { it in signature }) return GpuVendor.POWERVR

        val maliTokens = listOf(
            "mediatek", "mt6", "mt8", "dimensity", "helio",
            "exynos", "samsung", "s5e", "tensor", "gs101", "gs201", "zuma", "komodo",
            "kirin", "hisilicon",
        )
        if (maliTokens.any { it in signature }) return GpuVendor.MALI

        return GpuVendor.UNKNOWN
    }

    /**
     * Reads Android `Build` properties safely (falling back cleanly on JVM unit tests).
     */
    fun detectDeviceGpuVendor(): GpuVendor {
        val hw = runCatching { Build.HARDWARE }.getOrNull()
        val board = runCatching { Build.BOARD }.getOrNull()
        val soc = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Build.SOC_MODEL else null
        }.getOrNull()
        return detectGpuVendor(hardware = hw, socModel = soc, board = board)
    }

    /**
     * Resolves a concise SoC / hardware identifier for Sodium (`-Dcpu.name=...`, ZalithLauncher2 pattern)
     * without spawning subprocesses during launch.
     */
    fun detectDeviceSocName(): String {
        val soc = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Build.SOC_MODEL else null
        }.getOrNull()?.takeIf { it.isNotBlank() && !it.equals("unknown", ignoreCase = true) }
        val hw = runCatching { Build.HARDWARE }.getOrNull()?.takeIf { it.isNotBlank() && !it.equals("unknown", ignoreCase = true) }
        return soc ?: hw ?: "android-arm"
    }

    /**
     * Amethyst-Android / MojoLauncher Adreno UBWC workaround check for Samsung OneUI Adreno 7xx devices.
     */
    fun shouldEnableAdrenoUbwcWorkaround(
        manufacturer: String? = runCatching { Build.MANUFACTURER }.getOrNull(),
        socOrBoard: String? = listOfNotNull(
            runCatching { if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Build.SOC_MODEL else null }.getOrNull(),
            runCatching { Build.BOARD }.getOrNull(),
            runCatching { Build.HARDWARE }.getOrNull(),
        ).joinToString(" "),
        oneUiVersion: String? = HyperOsDisplayOptimizer.readSystemProperty("ro.build.version.oneui"),
    ): Boolean {
        val isSamsung = manufacturer?.equals("samsung", ignoreCase = true) == true
        val hasOneUi = !oneUiVersion.isNullOrBlank()
        if (!isSamsung || !hasOneUi) return false
        val sig = socOrBoard?.lowercase().orEmpty()
        return listOf("sm8550", "sm8650", "sm8750", "kalama", "pineapple", "sun").any { it in sig }
    }

    /**
     * Builds cross-brand driver/threading environment hints layered onto the launch spec
     * without overwriting user/renderer explicit values.
     */
    fun buildGpuVendorEnvironment(
        vendor: GpuVendor,
        rendererType: RendererType,
        forceVsync: Boolean = false,
        rendererId: String = rendererType.id,
        enableAdrenoUbwcWorkaround: Boolean = shouldEnableAdrenoUbwcWorkaround(),
    ): Map<String, String> {
        val env = linkedMapOf<String, String>()
        env["DOMREI_GPU_VENDOR"] = vendor.id
        val idLower = rendererId.lowercase()
        val isMesaPlugin = rendererType == RendererType.CUSTOM_PLUGIN && (
            idLower.contains("zink") ||
                idLower.contains("mesa") ||
                idLower.contains("turnip") ||
                idLower.contains("freedreno") ||
                idLower.contains("virgl") ||
                idLower.contains("panfrost") ||
                idLower.contains("kopper") ||
                idLower.contains("llvmpipe") ||
                idLower.contains("lavapipe")
            )
        if (rendererType.mesaBased) {
            // Dispatches GL call marshaling onto a dedicated CPU core across big.LITTLE SoCs
            env["mesa_glthread"] = "true"
            env["GALLIUM_THREAD"] = "1"
            env["MESA_ANDROID_NO_KMS_SWRAST"] = "1"
            env["MESA_NO_ERROR"] = "1"
            env["MESA_SHADER_CACHE_DISABLE"] = "false"
            if (!forceVsync) {
                env["vblank_mode"] = "0"
                env["__GL_SYNC_TO_VBLANK"] = "0"
            }
        } else if (rendererType == RendererType.GL4ES) {
            env["LIBGL_FASTMATH"] = "1"
            env["LIBGL_RECYCLEFBO"] = "1"
            env["LIBGL_NOERROR"] = "1"
            if (!forceVsync) {
                env["LIBGL_VSYNC"] = "0"
            }
        } else if (rendererType == RendererType.LTW) {
            env["LIBGL_NOERROR"] = "1"
            if (!forceVsync) {
                env["LIBGL_VSYNC"] = "0"
            }
        } else if (rendererType == RendererType.CUSTOM_PLUGIN) {
            val isKryptonPlugin = idLower.contains("ng_gl4es") || idLower.contains("krypton") || idLower == "opengles3"
            val isGl4esPlugin = !isKryptonPlugin && (idLower.contains("gl4es") || idLower.contains("holy"))
            if (isMesaPlugin) {
                env["mesa_glthread"] = "true"
                env["GALLIUM_THREAD"] = "1"
                env["MESA_ANDROID_NO_KMS_SWRAST"] = "1"
                env["MESA_NO_ERROR"] = "1"
                env["MESA_SHADER_CACHE_DISABLE"] = "false"
                if (!forceVsync) {
                    env["vblank_mode"] = "0"
                    env["__GL_SYNC_TO_VBLANK"] = "0"
                }
            } else if (isKryptonPlugin) {
                env["LIBGL_USE_MC_COLOR"] = "1"
                env["LIBGL_NORMALIZE"] = "1"
                env["LIBGL_NOERROR"] = "1"
                if (!forceVsync) {
                    env["LIBGL_VSYNC"] = "0"
                }
            } else if (isGl4esPlugin) {
                env["LIBGL_FASTMATH"] = "1"
                env["LIBGL_RECYCLEFBO"] = "1"
                env["LIBGL_NOERROR"] = "1"
                if (!forceVsync) {
                    env["LIBGL_VSYNC"] = "0"
                }
            } else {
                env["LIBGL_NOERROR"] = "1"
                env["MESA_NO_ERROR"] = "1"
                env["MESA_SHADER_CACHE_DISABLE"] = "false"
                if (!forceVsync) {
                    env["vblank_mode"] = "0"
                    env["LIBGL_VSYNC"] = "0"
                    env["__GL_SYNC_TO_VBLANK"] = "0"
                }
            }
        }
        val usesTurnipOrFreedreno = vendor == GpuVendor.ADRENO && (
            rendererType == RendererType.ZINK ||
                rendererType == RendererType.FREEDRENO ||
                isMesaPlugin
            )
        if (usesTurnipOrFreedreno && enableAdrenoUbwcWorkaround) {
            env["FD_DEV_FEATURES"] = "enable_tp_ubwc_flag_hint=1"
        }
        return env
    }

    /**
     * Disables legacy Forge splash screen (`config/splash.properties`, used by ZalithLauncher2,
     * MojoLauncher, and Amethyst-Android) which otherwise spawns extra GL loading threads and stalls startup.
     */
    fun disableLegacyForgeSplash(gameDir: File) {
        runCatching {
            val configDir = File(gameDir, "config")
            if (!configDir.exists() && !configDir.mkdirs()) return
            val splashFile = File(configDir, "splash.properties")
            if (!splashFile.isFile) {
                splashFile.writeText("enabled=false\n")
                return
            }
            val lines = splashFile.readLines()
            var modified = false
            var foundEnabled = false
            val updated = lines.map { line ->
                val trimmed = line.trim()
                if (trimmed.startsWith("enabled=") && !trimmed.equals("enabled=false", ignoreCase = true)) {
                    foundEnabled = true
                    modified = true
                    "enabled=false"
                } else {
                    if (trimmed.startsWith("enabled=")) foundEnabled = true
                    line
                }
            }.toMutableList()
            if (!foundEnabled) {
                updated += "enabled=false"
                modified = true
            }
            if (modified) {
                splashFile.writeText(updated.joinToString(separator = "\n", postfix = "\n"))
            }
        }
    }

    /**
     * Ensures `options.txt` exists with mobile-friendly FPS defaults (only filling missing keys
     * so player choices are never overwritten) and synchronizes `enableVsync` with the launcher's
     * VSync setting so Minecraft does not silently clamp frame rate at 60 FPS when VSync is off.
     *
     * Returns the effective `maxFps` value so the host surface can advertise the real content
     * cadence to SurfaceFlinger instead of always claiming the panel's peak refresh rate.
     */
    fun applyOptimalMinecraftOptions(gameDir: File, vsyncEnabled: Boolean): Int {
        if (!gameDir.exists()) {
            gameDir.mkdirs()
        }
        val optionsFile = File(gameDir, "options.txt")
        val existingLines = if (optionsFile.isFile) {
            runCatching { optionsFile.readLines() }.getOrElse { emptyList() }
        } else {
            emptyList()
        }

        val orderedMap = linkedMapOf<String, String>()
        val passthroughComments = mutableListOf<String>()
        for (line in existingLines) {
            val sep = line.indexOf(':')
            if (sep > 0) {
                val key = line.substring(0, sep)
                val value = line.substring(sep + 1)
                orderedMap[key] = value
            } else if (line.isNotBlank()) {
                passthroughComments += line
            }
        }

        val starterDefaults = mapOf(
            "maxFps" to DEFAULT_UNCAPPED_MAX_FPS.toString(),
            "entityShadows" to "false",
            "particles" to "1",
            "mipmapLevels" to "2",
            "renderClouds" to "\"fast\"",
            "renderDistance" to "8",
            "simulationDistance" to "6",
            "biomeBlendRadius" to "1",
            "entityDistanceScaling" to "0.75",
        )
        var changed = !optionsFile.isFile
        for ((key, defaultVal) in starterDefaults) {
            if (!orderedMap.containsKey(key)) {
                orderedMap[key] = defaultVal
                changed = true
            }
        }

        val desiredVsync = vsyncEnabled.toString()
        if (orderedMap["enableVsync"] != desiredVsync) {
            orderedMap["enableVsync"] = desiredVsync
            changed = true
        }

        // The previous build temporarily defaulted VSync-off games to a 60 FPS cap. Undo that
        // one-time default so existing players get the same effectively-unlimited 260 FPS behavior
        // as ZalithLauncher/DroidLauncher/AmethystLauncher. Deliberate caps set after this marker
        // exists are preserved.
        val legacyStableMarker = File(gameDir, LEGACY_STABLE_FPS_MARKER_FILE)
        val fpsPolicyMarker = File(gameDir, FPS_POLICY_MARKER_FILE)
        if (legacyStableMarker.isFile && !fpsPolicyMarker.isFile) {
            val existingMaxFps = orderedMap["maxFps"]?.trim()?.toIntOrNull()
            if (existingMaxFps == 60) {
                orderedMap["maxFps"] = DEFAULT_UNCAPPED_MAX_FPS.toString()
                changed = true
            }
            runCatching { fpsPolicyMarker.writeText("3") }
        }

        val parsedMaxFps = orderedMap["maxFps"]?.trim()?.toIntOrNull()
        val effectiveMaxFps = when {
            parsedMaxFps == null -> DEFAULT_UNCAPPED_MAX_FPS
            parsedMaxFps <= 0 -> 0
            else -> parsedMaxFps
        }

        if (!changed) return effectiveMaxFps

        val outputLines = buildList {
            addAll(passthroughComments)
            orderedMap.forEach { (k, v) -> add("$k:$v") }
        }
        runCatching {
            optionsFile.writeText(outputLines.joinToString(separator = "\n", postfix = "\n"))
        }
        return effectiveMaxFps
    }

    /**
     * Produces low-latency GC & VM performance flags compatible with JRE 8, 17, 21, and 25,
     * honoring any conflicting overrides already present in [extraArgs].
     */
    fun buildOptimizedJvmFlags(
        runtime: JavaRuntimeVersion,
        maxMemoryMb: Int,
        gcMode: JvmGcMode = JvmGcMode.G1_TUNED,
        extraArgs: List<String> = emptyList(),
        customSetsGc: Boolean = false,
        processorCount: Int = Runtime.getRuntime().availableProcessors().coerceAtLeast(1),
    ): List<String> {
        val flags = mutableListOf<String>()
        val hasPauseArg = extraArgs.any { it.startsWith("-XX:MaxGCPauseMillis=") }
        val hasExplicitGcArg = extraArgs.any { it.contains("DisableExplicitGC") }
        val hasPerfMemArg = extraArgs.any { it.contains("PerfDisableSharedMem") }
        val hasParallelRefArg = extraArgs.any { it.contains("ParallelRefProcEnabled") }
        val hasExpArg = extraArgs.any { it.contains("UnlockExperimentalVMOptions") }

        fun addIfNotOverridden(flag: String, prefix: String = flag.substringBefore('=')) {
            if (extraArgs.none { it == flag || it.startsWith("$prefix=") }) {
                flags += flag
            }
        }

        // Cap GC workers on 6-8+ core big.LITTLE mobile SoCs so STW barriers stay on big/prime cores.
        val effectiveCores = processorCount.coerceAtLeast(1)
        val parallelGcThreads = when {
            effectiveCores >= 6 -> 4
            effectiveCores >= 4 -> 3
            else -> effectiveCores
        }
        val concGcThreads = when {
            effectiveCores >= 6 -> 2
            else -> 1
        }

        val effectiveGc = if (runtime == JavaRuntimeVersion.JRE_8 &&
            (gcMode == JvmGcMode.ZGC || gcMode == JvmGcMode.SHENANDOAH)
        ) {
            JvmGcMode.G1_TUNED
        } else {
            gcMode
        }

        if (!customSetsGc) {
            when (effectiveGc) {
                JvmGcMode.G1_TUNED -> {
                    val regionSizeMb = when {
                        maxMemoryMb >= 4096 -> 16
                        maxMemoryMb >= 1536 -> 8
                        else -> 4
                    }
                    flags += "-XX:+UseG1GC"
                    if (!hasParallelRefArg) flags += "-XX:+ParallelRefProcEnabled"
                    // Keep GC pauses inside a single 60 FPS frame budget. The previous 37 ms goal
                    // permitted two-to-three dropped frames whenever a young collection ran.
                    if (!hasPauseArg) flags += "-XX:MaxGCPauseMillis=20"
                    if (!hasExpArg) flags += "-XX:+UnlockExperimentalVMOptions"
                    addIfNotOverridden("-XX:G1NewSizePercent=10")
                    addIfNotOverridden("-XX:G1MaxNewSizePercent=30")
                    addIfNotOverridden("-XX:G1HeapRegionSize=${regionSizeMb}M")
                    addIfNotOverridden("-XX:G1ReservePercent=15")
                    addIfNotOverridden("-XX:G1HeapWastePercent=5")
                    addIfNotOverridden("-XX:G1MixedGCCountTarget=8")
                    addIfNotOverridden("-XX:InitiatingHeapOccupancyPercent=45")
                    addIfNotOverridden("-XX:G1MixedGCLiveThresholdPercent=90")
                    addIfNotOverridden("-XX:G1RSetUpdatingPauseTimePercent=5")
                    addIfNotOverridden("-XX:SurvivorRatio=32")
                    addIfNotOverridden("-XX:ParallelGCThreads=$parallelGcThreads")
                    addIfNotOverridden("-XX:ConcGCThreads=$concGcThreads")
                }

                JvmGcMode.ZGC -> {
                    flags += "-XX:+UseZGC"
                    if (runtime.major in 21..23 && extraArgs.none { it.contains("ZGenerational") }) {
                        flags += "-XX:+ZGenerational"
                    }
                    addIfNotOverridden("-XX:ConcGCThreads=$concGcThreads")
                }

                JvmGcMode.SHENANDOAH -> {
                    if (!hasExpArg) flags += "-XX:+UnlockExperimentalVMOptions"
                    flags += "-XX:+UseShenandoahGC"
                    addIfNotOverridden("-XX:ShenandoahGCHeuristics=adaptive")
                    addIfNotOverridden("-XX:ConcGCThreads=$concGcThreads")
                }

                JvmGcMode.PARALLEL -> {
                    flags += "-XX:+UseParallelGC"
                    if (!hasParallelRefArg) flags += "-XX:+ParallelRefProcEnabled"
                    if (!hasPauseArg) flags += "-XX:MaxGCPauseMillis=37"
                    addIfNotOverridden("-XX:ParallelGCThreads=$parallelGcThreads")
                }
            }
        }

        if (runtime != JavaRuntimeVersion.JRE_8 && extraArgs.none { it.contains("TieredCompilation") }) {
            flags += "-XX:+TieredCompilation"
        }
        addIfNotOverridden("-XX:ReservedCodeCacheSize=256M")
        addIfNotOverridden("-XX:ActiveProcessorCount=$effectiveCores")
        addIfNotOverridden("-Djdk.nio.maxCachedBufferSize=262144")
        addIfNotOverridden("-Dio.netty.recycler.maxCapacityPerThread=1024")
        addIfNotOverridden("-Dorg.lwjgl.util.NoChecks=true")
        if (extraArgs.none { it.contains("AlwaysPreTouch") }) {
            flags += "-XX:+AlwaysPreTouch"
        }

        if (!hasExplicitGcArg) {
            flags += "-XX:+DisableExplicitGC"
        }
        if (!hasPerfMemArg) {
            // Prevents HotSpot hsperfdata file writes on flash storage during GC safepoints
            flags += "-XX:+PerfDisableSharedMem"
        }
        return flags
    }
}
