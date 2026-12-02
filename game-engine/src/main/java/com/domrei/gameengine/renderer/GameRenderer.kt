package com.domrei.gameengine.renderer

import org.json.JSONObject
import java.io.File

/**
 * Supported built-in OpenGL renderers matching ZalithLauncher2, plus external plugin support.
 */
enum class RendererType(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val glVersionLabel: String,
    val glslVersionLabel: String,
    val nativeLibFileName: String,
    val eglLibFileName: String,
    val aarFileName: String,
    val mesaBased: Boolean = false,
    val needsZinkDriverOverride: Boolean = false,
    val minMcVersion: String? = null,
    val maxMcVersion: String? = null
) {
    MOBILE_GLUES(
        id = "opengles3_mg",
        displayName = "MobileGlues",
        subtitle = "OpenGL 4.0 over GLES 3.2 & ANGLE (Recommended for shaders & modern MC)",
        glVersionLabel = "OpenGL 4.0 / 3.2",
        glslVersionLabel = "GLSL 400 / 320 es",
        nativeLibFileName = "libmobileglues.so",
        eglLibFileName = "libmobileglues.so",
        aarFileName = "MobileGlues-release.aar"
    ),
    KRYPTON_WRAPPER(
        id = "opengles3_krypton",
        displayName = "Krypton Wrapper",
        subtitle = "NG-GL4ES OpenGL 3.1 wrapper over GLES 3.0 (High compatibility)",
        glVersionLabel = "OpenGL 3.1",
        glslVersionLabel = "GLSL 140 / 300 es",
        nativeLibFileName = "libng_gl4es.so",
        eglLibFileName = "libEGL.so",
        aarFileName = "NG-GL4ES-release.aar"
    ),
    GL4ES(
        id = "opengles2",
        displayName = "GL4ES",
        subtitle = "Classic OpenGL 2.1 wrapper over GLES 2.0 (Legacy MC up to 1.21.4)",
        glVersionLabel = "OpenGL 2.1",
        glslVersionLabel = "GLSL 120",
        nativeLibFileName = "libgl4es_114.so",
        eglLibFileName = "libEGL.so",
        aarFileName = "",
        maxMcVersion = "1.21.4"
    ),
    KOPPER_ZINK(
        id = "opengles3_desktopgl_zink_kopper",
        displayName = "Kopper Zink",
        subtitle = "Desktop OpenGL 4.6 over Vulkan via Mesa Zink & Kopper (Up to 26.2)",
        glVersionLabel = "OpenGL 4.6",
        glslVersionLabel = "GLSL 460",
        nativeLibFileName = "libglxshim.so",
        eglLibFileName = "libEGL_mesa.so",
        aarFileName = "kopper-zink-release.aar",
        mesaBased = true,
        needsZinkDriverOverride = true,
        maxMcVersion = "26.2"
    ),
    FREEDRENO(
        id = "gallium_freedreno",
        displayName = "Freedreno (Adreno)",
        subtitle = "Mesa Gallium Freedreno for Qualcomm Adreno GPUs (Up to 26.2)",
        glVersionLabel = "OpenGL 4.5",
        glslVersionLabel = "GLSL 450",
        nativeLibFileName = "libOSMesa_8.so",
        eglLibFileName = "libOSMesa_8.so",
        aarFileName = "",
        mesaBased = true,
        maxMcVersion = "26.2"
    ),
    PANFROST(
        id = "gallium_panfrost",
        displayName = "Panfrost (Mali)",
        subtitle = "Mesa Gallium Panfrost for ARM Mali GPUs (Up to 1.21.4)",
        glVersionLabel = "OpenGL 3.3",
        glslVersionLabel = "GLSL 330",
        nativeLibFileName = "libOSMesa_2300d.so",
        eglLibFileName = "libOSMesa_2300d.so",
        aarFileName = "",
        mesaBased = true,
        maxMcVersion = "1.21.4"
    ),
    VIRGL(
        id = "gallium_virgl",
        displayName = "VirGLRenderer",
        subtitle = "Virtual Gallium OpenGL 4.3 over GLES 3.x vtest server (Up to 26.2)",
        glVersionLabel = "OpenGL 4.3",
        glslVersionLabel = "GLSL 430",
        nativeLibFileName = "libOSMesa_2121.so",
        eglLibFileName = "libEGL.so",
        aarFileName = "",
        mesaBased = true,
        maxMcVersion = "26.2"
    ),
    CUSTOM_PLUGIN(
        id = "custom_plugin",
        displayName = "Plugin",
        subtitle = "External ZalithLauncher2 / FCL renderer plugin",
        glVersionLabel = "Plugin GL",
        glslVersionLabel = "Plugin GLSL",
        nativeLibFileName = "libGL.so",
        eglLibFileName = "libEGL.so",
        aarFileName = ""
    );

    companion object {
        /** Built-in renderers exposed in the launcher selector (MobileGlues is provided via external plugin app). */
        val builtInRenderers: List<RendererType> = listOf(
            KRYPTON_WRAPPER,
            GL4ES,
            KOPPER_ZINK,
            FREEDRENO,
            PANFROST,
            VIRGL
        )

        fun fromId(id: String?): RendererType {
            if (id.isNullOrBlank()) return KRYPTON_WRAPPER
            return when {
                id.equals("opengles3", ignoreCase = true) -> KRYPTON_WRAPPER
                id.equals(MOBILE_GLUES.id, ignoreCase = true) ||
                    id.equals("opengles3_mobileglues", ignoreCase = true) -> KRYPTON_WRAPPER
                else -> entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: KRYPTON_WRAPPER
            }
        }
    }
}

/**
 * Configuration model for MobileGlues (`config.json` / `mg_config.json`), aligned with ZalithLauncher2.
 */
data class MobileGluesConfig(
    val enableANGLE: Int = 0,
    val enableNoError: Int = 1,
    val enableExtGL43: Int = 0,
    val enableExtComputeShader: Int = 0,
    val enableExtTimerQuery: Int = 1,
    val enableExtDirectStateAccess: Int = 1,
    val maxGlslCacheSize: Int = 128,
    val multidrawMode: Int = 5,
    val multidrawOrder: String = "native,multiindirect,multibasevertex,multiarrays,indirect,basevertex,unroll,compute",
    val angleDepthClearFixMode: Int = 0,
    val customGlVersion: Int = 0,
    val fsr1Setting: Int = 0
) {
    fun toJsonString(): String {
        val json = JSONObject()
        json.put("enableANGLE", enableANGLE)
        json.put("enableNoError", enableNoError)
        json.put("enableExtGL43", enableExtGL43)
        json.put("enableExtComputeShader", enableExtComputeShader)
        json.put("enableExtTimerQuery", enableExtTimerQuery)
        json.put("enableExtDirectStateAccess", enableExtDirectStateAccess)
        json.put("maxGlslCacheSize", maxGlslCacheSize)
        json.put("multidrawMode", multidrawMode)
        json.put("multidrawOrder", multidrawOrder)
        json.put("angleDepthClearFixMode", angleDepthClearFixMode)
        json.put("customGLVersion", customGlVersion)
        json.put("customGlVersion", customGlVersion)
        json.put("fsr1Setting", fsr1Setting)
        return json.toString(2)
    }
}

/**
 * Configuration model for Krypton Wrapper (NG-GL4ES).
 */
data class KryptonWrapperConfig(
    val glVersion: Int = 31,
    val glesVersion: Int = 3,
    val useMcColor: Boolean = true,
    val normalizeNormals: Boolean = true,
    val noError: Boolean = true,
    val mipmapMode: Int = 3,
    val vboEnable: Boolean = true
)

/**
 * Prepared renderer artifact & runtime environment ready to be injected into a game launch.
 */
data class PreparedRenderer(
    val type: RendererType,
    val nativeLibFile: File,
    val nativeLibDir: File,
    val configFile: File?,
    val environmentVars: Map<String, String>,
    val jvmSystemProperties: Map<String, String>,
    val lwjglNativesDir: File = nativeLibDir,
    val dlopenLibPaths: List<String> = emptyList(),
    val customDisplayName: String? = null
)
