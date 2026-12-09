package com.domrei.launcher

import android.content.Context
import android.net.Uri
import android.webkit.MimeTypeMap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.domrei.launcher.ui.theme.LauncherColorTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Persists user Appearance customization (custom Image/GIF/Video backgrounds list and Accent Color)
 * in private app storage and SharedPreferences so picked media never loses URI permissions
 * after app restart.
 */
class AppearancePreferences(context: Context) {
    private val appContext = context.applicationContext
    private val prefs by lazy {
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }
    private val backgroundsDir: File by lazy {
        File(appContext.filesDir, BACKGROUNDS_DIR_NAME)
    }

    fun loadAccentColor(): Color {
        val defaultArgb = LauncherColorTokens.DefaultAccent.toArgb()
        val storedArgb = runCatching { prefs.getInt(KEY_ACCENT_ARGB, defaultArgb) }
            .getOrDefault(defaultArgb)
        return Color(storedArgb)
    }

    fun saveAccentColor(color: Color) {
        prefs.edit()
            .putInt(KEY_ACCENT_ARGB, color.toArgb())
            .apply()
    }

    fun loadBackgroundItems(): List<BackgroundItem> {
        val defaultItem = builtInDefaultItem()
        val entries = loadStoredCustomEntries()
        val customItems = entries.mapNotNull { entry ->
            val fileUri = existingFileUri(entry.path) ?: return@mapNotNull null
            val source = sourceFromTypeAndUri(entry.type, fileUri) ?: return@mapNotNull null
            BackgroundItem(
                id = entry.id,
                name = entry.name,
                source = source,
                isBuiltIn = false,
                filePath = entry.path,
            )
        }
        return listOf(defaultItem) + customItems
    }

    fun loadSelectedBackgroundId(items: List<BackgroundItem> = loadBackgroundItems()): String {
        val storedId = runCatching { prefs.getString(KEY_SELECTED_BG_ID, null) }.getOrNull()
        if (!storedId.isNullOrBlank() && items.any { it.id == storedId }) {
            return storedId
        }
        return DEFAULT_BACKGROUND_ID
    }

    fun loadBackgroundConfig(): BackgroundConfig {
        val items = loadBackgroundItems()
        val selectedId = loadSelectedBackgroundId(items)
        val selected = items.firstOrNull { it.id == selectedId } ?: items.first()
        return BackgroundConfig(source = selected.source)
    }

    fun selectBackground(item: BackgroundItem) {
        val selectedId = if (item.isBuiltIn) DEFAULT_BACKGROUND_ID else item.id
        saveSelectionKeys(selectedId = selectedId, source = item.source)
    }

    fun removeBackground(itemId: String): Pair<List<BackgroundItem>, String> {
        if (itemId == DEFAULT_BACKGROUND_ID) {
            val currentItems = loadBackgroundItems()
            return currentItems to loadSelectedBackgroundId(currentItems)
        }
        val currentEntries = loadStoredCustomEntries()
        val target = currentEntries.firstOrNull { it.id == itemId }
        if (target != null) {
            runCatching { File(target.path).delete() }
        }
        val remainingEntries = currentEntries.filterNot { it.id == itemId }
        prefs.edit()
            .putString(KEY_BG_ITEMS_JSON, encodeCustomBackgroundsJson(remainingEntries))
            .apply()

        val updatedItems = loadBackgroundItems()
        val currentSelectedId = loadSelectedBackgroundId(updatedItems)
        val nextSelectedId = if (currentSelectedId == itemId || updatedItems.none { it.id == currentSelectedId }) {
            DEFAULT_BACKGROUND_ID
        } else {
            currentSelectedId
        }
        val selectedItem = updatedItems.firstOrNull { it.id == nextSelectedId } ?: updatedItems.first()
        saveSelectionKeys(selectedId = nextSelectedId, source = selectedItem.source)
        return updatedItems to nextSelectedId
    }

    /**
     * Copies an Image, GIF, or Video URI picked via Storage Access Framework into private app
     * storage on [Dispatchers.IO] and detects its media kind from MIME type, file name, and
     * container header bytes.
     */
    suspend fun importCustomBackground(
        sourceUri: Uri,
    ): Result<BackgroundItem> = withContext(Dispatchers.IO) {
        runCatching {
            val existingEntries = loadStoredCustomEntries()
            val imported = importMediaToDirectory(
                appContext = appContext,
                sourceUri = sourceUri,
                destinationDir = backgroundsDir,
                fileNamePrefix = "custom_bg_${System.currentTimeMillis()}_${existingEntries.size}",
            )
            val fallbackName = when (imported.type) {
                TYPE_GIF -> "GIF"
                TYPE_VIDEO -> "Video"
                else -> "Image"
            }
            val displayName = cleanBackgroundDisplayName(
                rawName = imported.rawDisplayName,
                fallbackName = fallbackName,
                existingNames = existingEntries.map { it.name } + appContext.getString(R.string.settings_bg_default_name),
            )
            val itemId = "bg_${System.currentTimeMillis()}_${existingEntries.size}"
            val newEntry = StoredCustomBackground(
                id = itemId,
                name = displayName,
                type = imported.type,
                path = imported.savedFile.absolutePath,
            )
            val updatedEntries = existingEntries + newEntry
            prefs.edit()
                .putString(KEY_BG_ITEMS_JSON, encodeCustomBackgroundsJson(updatedEntries))
                .apply()

            saveSelectionKeys(selectedId = itemId, source = imported.source)

            BackgroundItem(
                id = itemId,
                name = displayName,
                source = imported.source,
                isBuiltIn = false,
                filePath = imported.savedFile.absolutePath,
            )
        }
    }

    private fun builtInDefaultItem(): BackgroundItem = BackgroundItem(
        id = DEFAULT_BACKGROUND_ID,
        name = appContext.getString(R.string.settings_bg_default_name),
        source = BackgroundSource.MinecraftSunset(),
        isBuiltIn = true,
        filePath = null,
    )

    private fun loadStoredCustomEntries(): List<StoredCustomBackground> {
        val rawJson = runCatching { prefs.getString(KEY_BG_ITEMS_JSON, null) }.getOrNull()
        if (rawJson != null) {
            val parsed = parseCustomBackgroundsJson(rawJson)
            val valid = parsed.filter { File(it.path).isFile }
            if (valid.size != parsed.size) {
                prefs.edit()
                    .putString(KEY_BG_ITEMS_JSON, encodeCustomBackgroundsJson(valid))
                    .apply()
            }
            return valid
        }

        // Migrate legacy single custom background file on first load after upgrade.
        val legacyType = runCatching { prefs.getString(KEY_BG_TYPE, TYPE_SUNSET) }.getOrDefault(TYPE_SUNSET)
        val legacyPath = runCatching { prefs.getString(KEY_BG_PATH, null) }.getOrNull()
        if (legacyPath != null && legacyType != TYPE_SUNSET && File(legacyPath).isFile) {
            val fallbackName = when (legacyType) {
                TYPE_GIF -> "GIF"
                TYPE_VIDEO -> "Video"
                else -> "Image"
            }
            val migrated = StoredCustomBackground(
                id = "bg_migrated",
                name = cleanBackgroundDisplayName(
                    rawName = File(legacyPath).name,
                    fallbackName = fallbackName,
                    existingNames = emptyList(),
                ),
                type = legacyType.orEmpty(),
                path = legacyPath,
            )
            prefs.edit()
                .putString(KEY_BG_ITEMS_JSON, encodeCustomBackgroundsJson(listOf(migrated)))
                .putString(KEY_SELECTED_BG_ID, migrated.id)
                .apply()
            return listOf(migrated)
        }
        return emptyList()
    }

    private fun saveSelectionKeys(selectedId: String, source: BackgroundSource) {
        val (type, filePath) = when (source) {
            is BackgroundSource.Image -> TYPE_IMAGE to source.uri?.path
            is BackgroundSource.Gif -> TYPE_GIF to source.uri?.path
            is BackgroundSource.Video -> TYPE_VIDEO to source.uri?.path
            is BackgroundSource.MinecraftSunset,
            is BackgroundSource.SolidColor -> TYPE_SUNSET to null
        }
        prefs.edit()
            .putString(KEY_SELECTED_BG_ID, selectedId)
            .putString(KEY_BG_TYPE, type)
            .apply {
                if (filePath != null) {
                    putString(KEY_BG_PATH, filePath)
                } else {
                    remove(KEY_BG_PATH)
                }
            }
            .remove(LEGACY_KEY_BG_DIM_ALPHA)
            .apply()
    }

    private fun existingFileUri(path: String): Uri? {
        val file = File(path)
        return if (file.isFile) Uri.fromFile(file) else null
    }

    internal enum class DetectedMediaKind {
        IMAGE,
        GIF,
        VIDEO,
    }

    internal data class ImportedBackgroundMedia(
        val savedFile: File,
        val type: String,
        val source: BackgroundSource,
        val rawDisplayName: String,
    )

    internal data class StoredCustomBackground(
        val id: String,
        val name: String,
        val type: String,
        val path: String,
    )

    companion object {
        const val DEFAULT_BACKGROUND_ID = "builtin_minecraft_sunset"
        private const val PREFS_NAME = "domrei_appearance"
        private const val BACKGROUNDS_DIR_NAME = "backgrounds"
        private const val KEY_ACCENT_ARGB = "accent_color_argb"
        private const val KEY_BG_TYPE = "bg_type"
        private const val KEY_BG_PATH = "bg_path"
        private const val KEY_BG_ITEMS_JSON = "bg_items_json"
        private const val KEY_SELECTED_BG_ID = "selected_bg_id"
        private const val LEGACY_KEY_BG_DIM_ALPHA = "bg_dim_alpha"
        internal const val TYPE_SUNSET = "sunset"
        internal const val TYPE_IMAGE = "image"
        internal const val TYPE_GIF = "gif"
        internal const val TYPE_VIDEO = "video"

        internal fun sourceFromTypeAndUri(type: String, uri: Uri): BackgroundSource? = when (type) {
            TYPE_IMAGE -> BackgroundSource.Image(uri = uri)
            TYPE_GIF -> BackgroundSource.Gif(uri = uri)
            TYPE_VIDEO -> BackgroundSource.Video(uri = uri)
            else -> null
        }

        internal fun importMediaToDirectory(
            appContext: Context,
            sourceUri: Uri,
            destinationDir: File,
            fileNamePrefix: String,
        ): ImportedBackgroundMedia {
            val resolver = appContext.contentResolver
            val mimeType = resolver.getType(sourceUri)?.lowercase().orEmpty()
            val rawDisplayName = resolver.queryDisplayName(sourceUri).orEmpty()
            val lowerDisplayName = rawDisplayName.lowercase()
            val fileExt = lowerDisplayName.substringAfterLast('.', "").takeIf {
                it.isNotEmpty() && it.length <= 6 && it.all(Char::isLetterOrDigit)
            }.orEmpty()

            val header = ByteArray(16)
            val input = resolver.openInputStream(sourceUri)
                ?: error("Unable to open selected file")

            val (savedFile, mediaKind) = input.use { stream ->
                val count = stream.read(header)
                val detectedKind = classifyMedia(
                    mimeType = mimeType,
                    fileExt = fileExt,
                    header = header,
                    headerLen = count,
                ) ?: throw IllegalArgumentException("Unsupported background media format")

                val ext = resolveExtension(
                    mimeType = mimeType,
                    fileExt = fileExt,
                    kind = detectedKind,
                )
                destinationDir.mkdirs()
                val outFile = File(destinationDir, "$fileNamePrefix.$ext")
                outFile.outputStream().use { out ->
                    if (count > 0) {
                        out.write(header, 0, count)
                    }
                    stream.copyTo(out)
                }
                outFile to detectedKind
            }

            val type = when (mediaKind) {
                DetectedMediaKind.GIF -> TYPE_GIF
                DetectedMediaKind.VIDEO -> TYPE_VIDEO
                DetectedMediaKind.IMAGE -> TYPE_IMAGE
            }
            val localUri = Uri.fromFile(savedFile)
            val source = sourceFromTypeAndUri(type, localUri)!!
            return ImportedBackgroundMedia(
                savedFile = savedFile,
                type = type,
                source = source,
                rawDisplayName = rawDisplayName,
            )
        }

        private fun classifyMedia(
            mimeType: String,
            fileExt: String,
            header: ByteArray,
            headerLen: Int,
        ): DetectedMediaKind? {
            val isGifHeader = isAsciiAt(header, headerLen, 0, "GIF87a") ||
                isAsciiAt(header, headerLen, 0, "GIF89a")
            if (mimeType == "image/gif" || isGifHeader || fileExt == "gif") {
                return DetectedMediaKind.GIF
            }

            val isFtyp = isAsciiAt(header, headerLen, 4, "ftyp")
            val ftypBrand = if (isFtyp && headerLen >= 12) {
                String(header, 8, 4, Charsets.US_ASCII).lowercase()
            } else {
                ""
            }
            val isHeifOrAvif = isFtyp && ftypBrand in IMAGE_ISOBMFF_BRANDS
            val isVideoMagic = (isFtyp && !isHeifOrAvif) ||
                (headerLen >= 4 &&
                    header[0] == 0x1A.toByte() &&
                    header[1] == 0x45.toByte() &&
                    header[2] == 0xDF.toByte() &&
                    header[3] == 0xA3.toByte()) ||
                (isAsciiAt(header, headerLen, 0, "RIFF") && isAsciiAt(header, headerLen, 8, "AVI ")) ||
                isAsciiAt(header, headerLen, 0, "FLV")

            if (mimeType.startsWith("video/") || isVideoMagic || fileExt in VIDEO_EXTENSIONS) {
                return DetectedMediaKind.VIDEO
            }

            val isImageMagic = isHeifOrAvif ||
                (headerLen >= 4 &&
                    header[0] == 0x89.toByte() &&
                    header[1] == 0x50.toByte() &&
                    header[2] == 0x4E.toByte() &&
                    header[3] == 0x47.toByte()) ||
                (headerLen >= 3 &&
                    header[0] == 0xFF.toByte() &&
                    header[1] == 0xD8.toByte() &&
                    header[2] == 0xFF.toByte()) ||
                (isAsciiAt(header, headerLen, 0, "RIFF") && isAsciiAt(header, headerLen, 8, "WEBP")) ||
                isAsciiAt(header, headerLen, 0, "BM")

            if (mimeType.startsWith("image/") || isImageMagic || fileExt in IMAGE_EXTENSIONS) {
                return DetectedMediaKind.IMAGE
            }

            return null
        }

        private fun isAsciiAt(bytes: ByteArray, length: Int, offset: Int, text: String): Boolean {
            if (length < offset + text.length) return false
            for (i in text.indices) {
                if (bytes[offset + i] != text[i].code.toByte()) return false
            }
            return true
        }

        private fun resolveExtension(
            mimeType: String,
            fileExt: String,
            kind: DetectedMediaKind,
        ): String {
            if (kind == DetectedMediaKind.GIF) return "gif"
            val fromMime = MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType)
            if (!fromMime.isNullOrBlank()) return fromMime
            if (fileExt.isNotEmpty()) return fileExt
            return if (kind == DetectedMediaKind.VIDEO) "mp4" else "png"
        }

        internal fun cleanBackgroundDisplayName(
            rawName: String?,
            fallbackName: String,
            existingNames: Collection<String>,
        ): String {
            val fileName = rawName.orEmpty()
                .substringAfterLast('/')
                .substringAfterLast('\\')
                .trim()
            val dotIdx = fileName.lastIndexOf('.')
            val baseName = if (dotIdx > 0) fileName.substring(0, dotIdx).trim() else fileName
            val normalized = baseName.ifBlank { fallbackName }
            val existingLower = existingNames.mapTo(HashSet(existingNames.size)) { it.lowercase() }
            if (normalized.lowercase() !in existingLower) {
                return normalized
            }
            var suffix = 2
            while (true) {
                val candidate = "$normalized ($suffix)"
                if (candidate.lowercase() !in existingLower) {
                    return candidate
                }
                suffix++
            }
        }

        internal fun parseCustomBackgroundsJson(rawJson: String?): List<StoredCustomBackground> {
            if (rawJson.isNullOrBlank()) return emptyList()
            return runCatching {
                val array = JSONArray(rawJson)
                buildList(array.length()) {
                    for (i in 0 until array.length()) {
                        val obj = array.optJSONObject(i) ?: continue
                        val id = obj.optString("id").trim()
                        val name = obj.optString("name").trim()
                        val type = obj.optString("type").trim()
                        val path = obj.optString("path").trim()
                        if (id.isNotEmpty() && name.isNotEmpty() && type.isNotEmpty() && path.isNotEmpty()) {
                            add(StoredCustomBackground(id = id, name = name, type = type, path = path))
                        }
                    }
                }
            }.getOrDefault(emptyList())
        }

        internal fun encodeCustomBackgroundsJson(entries: List<StoredCustomBackground>): String {
            val array = JSONArray()
            entries.forEach { entry ->
                array.put(
                    JSONObject().apply {
                        put("id", entry.id)
                        put("name", entry.name)
                        put("type", entry.type)
                        put("path", entry.path)
                    },
                )
            }
            return array.toString()
        }

        private val IMAGE_ISOBMFF_BRANDS = setOf(
            "heic", "heix", "hevc", "hevx", "mif1", "msf1", "avif", "avis",
        )
        private val VIDEO_EXTENSIONS = setOf(
            "mp4", "m4v", "mov", "mkv", "webm", "3gp", "avi", "flv", "wmv", "ts", "mpg", "mpeg",
        )
        private val IMAGE_EXTENSIONS = setOf(
            "png", "jpg", "jpeg", "webp", "bmp", "heic", "heif", "avif",
        )
    }
}
