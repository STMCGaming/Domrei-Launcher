package com.domrei.gameengine.renderer

import java.io.File

/**
 * Supported built-in OpenGL renderers matching MojoLauncher (`GLESRenderSpec`, `MesaRenderSpec`),
 * plus external plugin support.
 */
enum class RendererType(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val glVersionLabel: String,
    val glslVersionLabel: String,
    val nativeLibFileName: String,
    val eglLibFileName: String,
    val mesaBased: Boolean = false,
    val needsZinkDriverOverride: Boolean = false,
    val supportsAngle: Boolean = false,
    val minMcVersion: String? = null,
    val maxMcVersion: String? = null
) {
    GL4ES(
        id = "opengles2",
        displayName = "GL4ES",
        subtitle = "OpenGL ES 2 — 1.21.4 and lower",
        glVersionLabel = "OpenGL 2.1",
        glslVersionLabel = "GLSL 120",
        nativeLibFileName = "libgl4es_114.so",
        eglLibFileName = "libEGL.so",
        supportsAngle = true,
        maxMcVersion = "1.21.4"
    ),
    LTW(
        id = "opengles3_ltw",
        displayName = "LTW",
        subtitle = "OpenGL ES 3 — 1.17+ only",
        glVersionLabel = "OpenGL 3.2",
        glslVersionLabel = "GLSL 320 es",
        nativeLibFileName = "libltw.so",
        eglLibFileName = "libEGL.so",
        supportsAngle = true,
        minMcVersion = "1.17"
    ),
    ZINK(
        id = "vulkan_zink",
        displayName = "Zink (Vulkan)",
        subtitle = "Mesa Zink over Vulkan — all versions",
        glVersionLabel = "OpenGL 4.6",
        glslVersionLabel = "GLSL 460",
        nativeLibFileName = "libEGL_mesa.so",
        eglLibFileName = "libEGL_mesa.so",
        mesaBased = true,
        needsZinkDriverOverride = true
    ),
    FREEDRENO(
        id = "freedreno_kgsl",
        displayName = "Freedreno (KGSL)",
        subtitle = "Mesa Freedreno KGSL — all versions",
        glVersionLabel = "OpenGL 4.5",
        glslVersionLabel = "GLSL 450",
        nativeLibFileName = "libEGL_mesa.so",
        eglLibFileName = "libEGL_mesa.so",
        mesaBased = true
    ),
    MESA_DESKTOP(
        id = "mesa_desktop",
        displayName = "Mesa (DRM)",
        subtitle = "Mesa Desktop DRM — all versions",
        glVersionLabel = "OpenGL 4.5",
        glslVersionLabel = "GLSL 450",
        nativeLibFileName = "libEGL_mesa.so",
        eglLibFileName = "libEGL_mesa.so",
        mesaBased = true
    ),
    CUSTOM_PLUGIN(
        id = "custom_plugin",
        displayName = "Plugin",
        subtitle = "External Mojo / FCL / Zalith renderer plugin",
        glVersionLabel = "Plugin GL",
        glslVersionLabel = "Plugin GLSL",
        nativeLibFileName = "libGL.so",
        eglLibFileName = "libEGL.so"
    );

    companion object {
        /** Built-in renderers aligned with MojoLauncher's `Renderers` registry. */
        val builtInRenderers: List<RendererType> = listOf(
            GL4ES,
            LTW,
            ZINK,
            FREEDRENO,
            MESA_DESKTOP
        )

        fun fromId(id: String?): RendererType {
            if (id.isNullOrBlank()) return GL4ES
            return when {
                id.equals("opengles2_4", ignoreCase = true) ||
                    id.equals("opengles2_5", ignoreCase = true) -> GL4ES
                id.equals("opengles3_desktopgl_zink_kopper", ignoreCase = true) -> ZINK
                id.equals("gallium_freedreno", ignoreCase = true) -> FREEDRENO
                else -> entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: GL4ES
            }
        }
    }
}

/**
 * Prepared renderer artifact & runtime environment ready to be injected into a game launch.
 */
data class PreparedRenderer(
    val type: RendererType,
    val nativeLibFile: File,
    val nativeLibDir: File,
    val configFile: File? = null,
    val environmentVars: Map<String, String>,
    val jvmSystemProperties: Map<String, String>,
    val lwjglNativesDir: File = nativeLibDir,
    val dlopenLibPaths: List<String> = emptyList(),
    val customDisplayName: String? = null
)
