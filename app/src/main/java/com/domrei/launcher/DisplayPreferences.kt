package com.domrei.launcher

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.domrei.gameengine.renderer.RendererManager
import com.domrei.gameengine.renderer.RendererPlugin
import com.domrei.gameengine.renderer.VulkanDriverInfo
import com.domrei.gameengine.renderer.VulkanDriverManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

/**
 * Persists Display and Renderer settings in SharedPreferences across app restarts:
 * resolution scale, refresh-rate request, system Vulkan driver and game surface mode.
 */
class DisplayPreferences(context: Context) {
    private val appContext = context.applicationContext
    private val prefs by lazy {
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun loadResolutionScale(): Int {
        return runCatching {
            prefs.getInt(KEY_RES_SCALE, DEFAULT_RES_SCALE)
        }.getOrDefault(DEFAULT_RES_SCALE).coerceIn(25, 100)
    }

    fun saveResolutionScale(scale: Int) {
        prefs.edit()
            .putInt(KEY_RES_SCALE, scale.coerceIn(25, 100))
            .apply()
    }

    fun resetResolutionScale() {
        saveResolutionScale(DEFAULT_RES_SCALE)
    }

    fun loadRequestMaxRefreshRate(): Boolean = loadBoolean(KEY_MAX_REFRESH_RATE, DEFAULT_MAX_REFRESH_RATE)

    fun saveRequestMaxRefreshRate(value: Boolean) = saveBoolean(KEY_MAX_REFRESH_RATE, value)

    fun loadUseSystemVulkanDriver(): Boolean = loadBoolean(KEY_SYSTEM_VULKAN, false)

    fun saveUseSystemVulkanDriver(value: Boolean) = saveBoolean(KEY_SYSTEM_VULKAN, value)

    fun loadUseSurfaceViewRendering(): Boolean = loadBoolean(KEY_SURFACE_VIEW, true)

    fun saveUseSurfaceViewRendering(value: Boolean) = saveBoolean(KEY_SURFACE_VIEW, value)

    fun loadSurfaceVsync(): Boolean = loadBoolean(KEY_SURFACE_VSYNC, DEFAULT_SURFACE_VSYNC)

    fun saveSurfaceVsync(value: Boolean) = saveBoolean(KEY_SURFACE_VSYNC, value)

    fun loadSustainedPerformanceMode(): Boolean = loadBoolean(KEY_SUSTAINED_PERF, DEFAULT_SUSTAINED_PERF)

    fun saveSustainedPerformanceMode(value: Boolean) = saveBoolean(KEY_SUSTAINED_PERF, value)

    suspend fun importPluginUri(
        sourceUri: Uri,
        rendererManager: RendererManager,
    ): Result<RendererPlugin> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = appContext.contentResolver
            val displayName = queryDisplayName(resolver, sourceUri) ?: "renderer-plugin.apk"
            resolver.openInputStream(sourceUri)?.use { stream ->
                rendererManager.importPluginFromStream(stream, displayName).getOrThrow()
            } ?: throw IOException("Unable to open selected plugin file")
        }.onFailure { if (it is CancellationException) throw it }
    }

    suspend fun importVulkanDriverUri(
        sourceUri: Uri,
        vulkanDriverManager: VulkanDriverManager,
    ): Result<VulkanDriverInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = appContext.contentResolver
            val displayName = queryDisplayName(resolver, sourceUri) ?: "driver.zip"
            resolver.openInputStream(sourceUri)?.use { stream ->
                vulkanDriverManager.importDriverFromStream(stream, displayName).getOrThrow()
            } ?: throw IOException("Unable to open selected Vulkan driver zip")
        }.onFailure { if (it is CancellationException) throw it }
    }

    private fun queryDisplayName(resolver: ContentResolver, uri: Uri): String? {
        runCatching {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        val name = cursor.getString(idx)
                        if (!name.isNullOrBlank()) return name
                    }
                }
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
    }

    private fun loadBoolean(key: String, defaultValue: Boolean): Boolean {
        return runCatching { prefs.getBoolean(key, defaultValue) }.getOrDefault(defaultValue)
    }

    private fun saveBoolean(key: String, value: Boolean) {
        prefs.edit().putBoolean(key, value).apply()
    }

    companion object {
        private const val PREFS_NAME = "domrei_display_preferences"
        private const val KEY_RES_SCALE = "resolution_scale"
        private const val KEY_MAX_REFRESH_RATE = "request_max_refresh_rate"
        private const val KEY_SYSTEM_VULKAN = "use_system_vulkan_driver"
        private const val KEY_SURFACE_VIEW = "use_surface_view_rendering"
        private const val KEY_SURFACE_VSYNC = "surface_vsync"
        private const val KEY_SUSTAINED_PERF = "sustained_performance_mode"
        const val DEFAULT_RES_SCALE = 100
        const val DEFAULT_MAX_REFRESH_RATE = true
        const val DEFAULT_SURFACE_VSYNC = false
        const val DEFAULT_SUSTAINED_PERF = false
    }
}
