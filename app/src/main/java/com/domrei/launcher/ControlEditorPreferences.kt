package com.domrei.launcher

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Persisted workspace configuration for the control layout editor canvas and snap guides. */
@Immutable
data class ControlEditorSettings(
    val backgroundSource: BackgroundSource = BackgroundSource.SolidColor(Color.Black),
    val snapEnabled: Boolean = true,
    val snapDistanceDp: Float = ControlEditorPreferences.DEFAULT_SNAP_DISTANCE_DP,
    val snapSpacingDp: Float = ControlEditorPreferences.DEFAULT_SNAP_SPACING_DP,
)

/**
 * Persists control-editor customization (canvas solid color or Image/GIF/Video background,
 * button-to-button snapping toggle, and snap threshold distance) separately from launcher appearance.
 */
class ControlEditorPreferences(context: Context) {
    private val appContext = context.applicationContext
    private val prefs by lazy {
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }
    private val backgroundsDir: File by lazy {
        File(appContext.filesDir, EDITOR_BG_DIR_NAME)
    }

    fun loadSettings(): ControlEditorSettings {
        val colorArgb = runCatching {
            prefs.getInt(KEY_BG_COLOR_ARGB, Color.Black.toArgb())
        }.getOrDefault(Color.Black.toArgb())
        val mode = runCatching { prefs.getString(KEY_BG_MODE, MODE_COLOR) }.getOrNull()
        val mediaType = runCatching { prefs.getString(KEY_BG_MEDIA_TYPE, null) }.getOrNull()
        val mediaPath = runCatching { prefs.getString(KEY_BG_MEDIA_PATH, null) }.getOrNull()

        val mediaSource = if (mode == MODE_MEDIA && !mediaType.isNullOrBlank() && !mediaPath.isNullOrBlank()) {
            val file = File(mediaPath)
            if (file.isFile) {
                AppearancePreferences.sourceFromTypeAndUri(mediaType, Uri.fromFile(file))
            } else {
                null
            }
        } else {
            null
        }
        val backgroundSource = mediaSource ?: BackgroundSource.SolidColor(Color(colorArgb))

        val snapEnabled = runCatching { prefs.getBoolean(KEY_SNAP_ENABLED, true) }.getOrDefault(true)
        val snapDistanceDp = runCatching {
            prefs.getFloat(KEY_SNAP_DISTANCE_DP, DEFAULT_SNAP_DISTANCE_DP)
        }.getOrDefault(DEFAULT_SNAP_DISTANCE_DP)
            .coerceIn(MIN_SNAP_DISTANCE_DP, MAX_SNAP_DISTANCE_DP)
        val snapSpacingDp = runCatching {
            prefs.getFloat(KEY_SNAP_SPACING_DP, DEFAULT_SNAP_SPACING_DP)
        }.getOrDefault(DEFAULT_SNAP_SPACING_DP)
            .coerceIn(MIN_SNAP_SPACING_DP, MAX_SNAP_SPACING_DP)

        return ControlEditorSettings(
            backgroundSource = backgroundSource,
            snapEnabled = snapEnabled,
            snapDistanceDp = snapDistanceDp,
            snapSpacingDp = snapSpacingDp,
        )
    }

    fun saveBackgroundColor(color: Color) {
        val oldPath = prefs.getString(KEY_BG_MEDIA_PATH, null)
        prefs.edit()
            .putString(KEY_BG_MODE, MODE_COLOR)
            .putInt(KEY_BG_COLOR_ARGB, color.toArgb())
            .remove(KEY_BG_MEDIA_TYPE)
            .remove(KEY_BG_MEDIA_PATH)
            .apply()
        deleteFileIfPresent(oldPath)
    }

    suspend fun importBackgroundMedia(sourceUri: Uri): Result<BackgroundSource> = withContext(Dispatchers.IO) {
        runCatching {
            val previousPath = prefs.getString(KEY_BG_MEDIA_PATH, null)
            val imported = AppearancePreferences.importMediaToDirectory(
                appContext = appContext,
                sourceUri = sourceUri,
                destinationDir = backgroundsDir,
                fileNamePrefix = "editor_bg_${System.currentTimeMillis()}",
            )
            prefs.edit()
                .putString(KEY_BG_MODE, MODE_MEDIA)
                .putString(KEY_BG_MEDIA_TYPE, imported.type)
                .putString(KEY_BG_MEDIA_PATH, imported.savedFile.absolutePath)
                .apply()
            if (previousPath != null && previousPath != imported.savedFile.absolutePath) {
                deleteFileIfPresent(previousPath)
            }
            imported.source
        }
    }

    fun saveSnapEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SNAP_ENABLED, enabled).apply()
    }

    fun saveSnapDistanceDp(distanceDp: Float) {
        val clamped = distanceDp.coerceIn(MIN_SNAP_DISTANCE_DP, MAX_SNAP_DISTANCE_DP)
        prefs.edit().putFloat(KEY_SNAP_DISTANCE_DP, clamped).apply()
    }

    fun saveSnapSpacingDp(spacingDp: Float) {
        val clamped = spacingDp.coerceIn(MIN_SNAP_SPACING_DP, MAX_SNAP_SPACING_DP)
        prefs.edit().putFloat(KEY_SNAP_SPACING_DP, clamped).apply()
    }

    private fun deleteFileIfPresent(path: String?) {
        if (path.isNullOrBlank()) return
        runCatching { File(path).delete() }
    }

    companion object {
        const val MIN_SNAP_DISTANCE_DP = 2f
        const val MAX_SNAP_DISTANCE_DP = 36f
        const val DEFAULT_SNAP_DISTANCE_DP = 12f
        const val MIN_SNAP_SPACING_DP = 0f
        const val MAX_SNAP_SPACING_DP = 24f
        const val DEFAULT_SNAP_SPACING_DP = 0f

        private const val PREFS_NAME = "domrei_control_editor_prefs"
        private const val EDITOR_BG_DIR_NAME = "editor_backgrounds"
        private const val KEY_BG_MODE = "editor_bg_mode"
        private const val KEY_BG_COLOR_ARGB = "editor_bg_color_argb"
        private const val KEY_BG_MEDIA_TYPE = "editor_bg_media_type"
        private const val KEY_BG_MEDIA_PATH = "editor_bg_media_path"
        private const val KEY_SNAP_ENABLED = "editor_snap_enabled"
        private const val KEY_SNAP_DISTANCE_DP = "editor_snap_distance_dp"
        private const val KEY_SNAP_SPACING_DP = "editor_snap_spacing_dp"
        private const val MODE_COLOR = "color"
        private const val MODE_MEDIA = "media"
    }
}
