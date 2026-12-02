package com.domrei.gameengine

import com.domrei.gameengine.runtime.JavaRuntimeVersion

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
        description = "Balanced low-stutter GC with 50 ms pause target (Recommended)",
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
 * Produces low-latency HotSpot GC & VM flags compatible with JRE 8, 17, 21, and 25.
 */
object MinecraftPerformanceOptimizer {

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

        if (!customSetsGc) {
            val effectiveGc = if (runtime == JavaRuntimeVersion.JRE_8 &&
                (gcMode == JvmGcMode.ZGC || gcMode == JvmGcMode.SHENANDOAH)
            ) {
                JvmGcMode.G1_TUNED
            } else {
                gcMode
            }

            when (effectiveGc) {
                JvmGcMode.G1_TUNED -> {
                    val regionSizeMb = when {
                        maxMemoryMb >= 4096 -> 16
                        maxMemoryMb >= 1536 -> 8
                        else -> 4
                    }
                    flags += "-XX:+UseG1GC"
                    if (!hasParallelRefArg) flags += "-XX:+ParallelRefProcEnabled"
                    if (!hasPauseArg) flags += "-XX:MaxGCPauseMillis=50"
                    if (!hasExpArg) flags += "-XX:+UnlockExperimentalVMOptions"
                    addIfNotOverridden("-XX:G1NewSizePercent=20")
                    addIfNotOverridden("-XX:G1MaxNewSizePercent=40")
                    addIfNotOverridden("-XX:G1HeapRegionSize=${regionSizeMb}M")
                    addIfNotOverridden("-XX:G1ReservePercent=15")
                    addIfNotOverridden("-XX:G1HeapWastePercent=5")
                    addIfNotOverridden("-XX:G1MixedGCCountTarget=4")
                    addIfNotOverridden("-XX:InitiatingHeapOccupancyPercent=20")
                    addIfNotOverridden("-XX:G1MixedGCLiveThresholdPercent=90")
                    addIfNotOverridden("-XX:G1RSetUpdatingPauseTimePercent=5")
                    addIfNotOverridden("-XX:SurvivorRatio=32")
                }

                JvmGcMode.ZGC -> {
                    flags += "-XX:+UseZGC"
                    if (runtime.major in 21..23 && extraArgs.none { it.contains("ZGenerational") }) {
                        flags += "-XX:+ZGenerational"
                    }
                }

                JvmGcMode.SHENANDOAH -> {
                    if (!hasExpArg) flags += "-XX:+UnlockExperimentalVMOptions"
                    flags += "-XX:+UseShenandoahGC"
                    addIfNotOverridden("-XX:ShenandoahGCHeuristics=adaptive")
                }

                JvmGcMode.PARALLEL -> {
                    flags += "-XX:+UseParallelGC"
                    if (!hasParallelRefArg) flags += "-XX:+ParallelRefProcEnabled"
                    if (!hasPauseArg) flags += "-XX:MaxGCPauseMillis=50"
                }
            }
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
