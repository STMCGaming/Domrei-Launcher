package com.domrei.launcher

import android.content.Context
import android.net.Uri
import com.domrei.gameengine.controls.GameControlLayoutIndex
import com.domrei.gameengine.controls.GameControlLayoutSummary
import com.domrei.gameengine.controls.GameControlsCodec
import com.domrei.gameengine.controls.GameControlsStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.io.File
import java.io.IOException

data class ControlLayout(
    val id: String,
    val name: String,
    val updatedAt: Long = System.currentTimeMillis(),
)

/**
 * Persists control layout metadata in SharedPreferences and per-layout JSON payloads inside
 * `files/control_layouts/<id>.json`.
 */
class ControlLayoutStore(context: Context) {
    private val appContext = context.applicationContext
    private val prefs by lazy {
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }
    private val layoutsDir: File by lazy {
        File(appContext.filesDir, DIR_NAME).apply { mkdirs() }
    }

    fun loadLayouts(): List<ControlLayout> {
        if (!prefs.contains(KEY_LAYOUTS)) {
            val defaultLayout = ControlLayout(
                id = DEFAULT_LAYOUT_ID,
                name = DEFAULT_LAYOUT_NAME,
            )
            writeLayoutJson(defaultLayout.id, DEFAULT_EMPTY_JSON)
            val seeded = listOf(defaultLayout)
            saveLayouts(seeded)
            saveSelectedLayoutId(defaultLayout.id)
            return seeded
        }
        val raw = prefs.getString(KEY_LAYOUTS, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val id = obj.optString(FIELD_ID).trim()
                    val name = obj.optString(FIELD_NAME).trim()
                    if (id.isEmpty() || name.isEmpty()) continue
                    add(
                        ControlLayout(
                            id = id,
                            name = name,
                            updatedAt = obj.optLong(FIELD_UPDATED_AT, System.currentTimeMillis()),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList()).also { loaded ->
            if (!indexFile().isFile) {
                syncIndexToDisk(layoutsOverride = loaded)
            }
        }
    }

    fun saveLayouts(layouts: List<ControlLayout>) {
        val array = JSONArray()
        layouts.forEach { layout ->
            array.put(
                JSONObject()
                    .put(FIELD_ID, layout.id)
                    .put(FIELD_NAME, layout.name)
                    .put(FIELD_UPDATED_AT, layout.updatedAt),
            )
        }
        prefs.edit().putString(KEY_LAYOUTS, array.toString()).apply()
        syncIndexToDisk(layoutsOverride = layouts)
    }

    fun loadSelectedLayoutId(): String {
        val layouts = loadLayouts()
        val indexSelected = if (indexFile().isFile) {
            runCatching { GameControlsCodec.decodeIndex(indexFile().readText(Charsets.UTF_8)) }
                .getOrNull()
                ?.selectedLayoutId
                .orEmpty()
        } else {
            ""
        }
        if (indexSelected.isNotEmpty() && layouts.any { it.id == indexSelected }) {
            if (prefs.getString(KEY_SELECTED_LAYOUT, "").orEmpty() != indexSelected) {
                prefs.edit().putString(KEY_SELECTED_LAYOUT, indexSelected).apply()
            }
            return indexSelected
        }
        return prefs.getString(KEY_SELECTED_LAYOUT, "").orEmpty()
    }

    fun saveSelectedLayoutId(layoutId: String) {
        prefs.edit().putString(KEY_SELECTED_LAYOUT, layoutId).apply()
        syncIndexToDisk(selectedIdOverride = layoutId)
    }

    /** Persists layout list & active ID to `files/control_layouts/index.json` for `:jvm` process access. */
    fun syncIndexToDisk(
        layoutsOverride: List<ControlLayout>? = null,
        selectedIdOverride: String? = null,
    ) {
        runCatching {
            val layouts = layoutsOverride ?: loadLayoutsRaw()
            val diskSelected = if (selectedIdOverride == null && indexFile().isFile) {
                runCatching { GameControlsCodec.decodeIndex(indexFile().readText(Charsets.UTF_8)) }
                    .getOrNull()
                    ?.selectedLayoutId
                    ?.takeIf { id -> id.isNotEmpty() && layouts.any { it.id == id } }
            } else {
                null
            }
            val selectedId = selectedIdOverride
                ?: diskSelected
                ?: prefs.getString(KEY_SELECTED_LAYOUT, "").orEmpty()
            val index = GameControlLayoutIndex(
                selectedLayoutId = selectedId,
                layouts = layouts.map {
                    GameControlLayoutSummary(id = it.id, name = it.name, updatedAt = it.updatedAt)
                },
            )
            writeTextAtomic(indexFile(), GameControlsCodec.encodeIndex(index))
        }
    }

    private fun indexFile(): File = File(layoutsDir, GameControlsStore.INDEX_FILE_NAME)

    private fun loadLayoutsRaw(): List<ControlLayout> {
        val raw = prefs.getString(KEY_LAYOUTS, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val id = obj.optString(FIELD_ID).trim()
                    val name = obj.optString(FIELD_NAME).trim()
                    if (id.isEmpty() || name.isEmpty()) continue
                    add(
                        ControlLayout(
                            id = id,
                            name = name,
                            updatedAt = obj.optLong(FIELD_UPDATED_AT, System.currentTimeMillis()),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun layoutFile(layoutId: String): File = File(layoutsDir, "${sanitizeFileId(layoutId)}.json")

    fun loadLayoutJson(layoutId: String): String {
        val file = layoutFile(layoutId)
        if (!file.isFile) return DEFAULT_EMPTY_JSON
        return runCatching {
            file.readText(Charsets.UTF_8).takeIf { it.isNotBlank() } ?: DEFAULT_EMPTY_JSON
        }.getOrDefault(DEFAULT_EMPTY_JSON)
    }

    fun saveLayoutJson(layoutId: String, json: String): List<ControlLayout> {
        val payload = json.takeIf { it.isNotBlank() } ?: DEFAULT_EMPTY_JSON
        writeLayoutJson(layoutId, payload)
        val now = System.currentTimeMillis()
        val updated = loadLayouts().map {
            if (it.id == layoutId) it.copy(updatedAt = now) else it
        }
        saveLayouts(updated)
        return updated
    }

    fun createLayout(name: String): ControlLayout {
        val current = loadLayouts()
        val trimmed = validateControlLayoutName(name)
            ?: throw IllegalArgumentException("Control layout name cannot be empty")
        val uniqueName = ensureUniqueLayoutName(trimmed, current.map { it.name })
        val layout = ControlLayout(
            id = "ctrl_${System.currentTimeMillis()}_${current.size}",
            name = uniqueName,
        )
        writeLayoutJson(layout.id, DEFAULT_EMPTY_JSON)
        saveLayouts(current + layout)
        saveSelectedLayoutId(layout.id)
        return layout
    }

    fun renameLayout(layoutId: String, newName: String): List<ControlLayout> {
        val trimmed = validateControlLayoutName(newName)
            ?: throw IllegalArgumentException("Control layout name cannot be empty")
        val now = System.currentTimeMillis()
        val updated = loadLayouts().map {
            if (it.id == layoutId) it.copy(name = trimmed, updatedAt = now) else it
        }
        saveLayouts(updated)
        return updated
    }

    fun removeLayout(layoutId: String): Pair<List<ControlLayout>, String> {
        val remaining = loadLayouts().filterNot { it.id == layoutId }
        runCatching {
            val file = layoutFile(layoutId)
            if (file.exists()) {
                file.delete()
            }
        }
        saveLayouts(remaining)
        val currentSelected = loadSelectedLayoutId()
        val nextSelected = if (currentSelected == layoutId || remaining.none { it.id == currentSelected }) {
            remaining.firstOrNull()?.id.orEmpty()
        } else {
            currentSelected
        }
        saveSelectedLayoutId(nextSelected)
        return remaining to nextSelected
    }

    suspend fun importLayoutUri(sourceUri: Uri): Result<ControlLayout> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = appContext.contentResolver
            val rawName = resolver.queryDisplayName(sourceUri)
            val bytes = resolver.openInputStream(sourceUri)?.use { stream ->
                val data = stream.readBytes()
                if (data.size > MAX_IMPORT_BYTES) {
                    throw IOException("Control layout file is too large")
                }
                data
            } ?: throw IOException("Unable to open selected control layout file")

            val jsonText = bytes.toString(Charsets.UTF_8).trim()
            if (jsonText.isEmpty()) {
                throw IllegalArgumentException("Selected control layout file is empty")
            }
            val parsed = parseControlLayoutImport(jsonText = jsonText, fallbackFileName = rawName)
            val current = loadLayouts()
            val uniqueName = ensureUniqueLayoutName(parsed.displayName, current.map { it.name })
            val layout = ControlLayout(
                id = "ctrl_${System.currentTimeMillis()}_${current.size}",
                name = uniqueName,
            )
            writeLayoutJson(layout.id, parsed.normalizedJson)
            saveLayouts(current + layout)
            saveSelectedLayoutId(layout.id)
            layout
        }.onFailure { if (it is CancellationException) throw it }
    }

    private fun writeLayoutJson(layoutId: String, json: String) {
        writeTextAtomic(layoutFile(layoutId), json)
    }

    private fun writeTextAtomic(destFile: File, content: String) {
        destFile.parentFile?.let { if (!it.exists()) it.mkdirs() }
        val tmp = File(destFile.parentFile, "${destFile.name}.tmp")
        tmp.writeText(content, Charsets.UTF_8)
        if (destFile.exists() && !destFile.delete()) {
            destFile.writeText(content, Charsets.UTF_8)
            tmp.delete()
            return
        }
        if (!tmp.renameTo(destFile)) {
            destFile.writeText(content, Charsets.UTF_8)
            tmp.delete()
        }
    }

    internal data class ParsedControlLayoutImport(
        val displayName: String,
        val normalizedJson: String,
    )

    companion object {
        private const val PREFS_NAME = "domrei_control_layouts"
        private const val KEY_LAYOUTS = "layouts_json"
        private const val KEY_SELECTED_LAYOUT = "selected_layout_id"
        private const val DIR_NAME = "control_layouts"
        private const val DEFAULT_LAYOUT_ID = "layout_default"
        private const val DEFAULT_LAYOUT_NAME = "Default"
        private const val DEFAULT_EMPTY_JSON = "{}\n"
        private const val FIELD_ID = "id"
        private const val FIELD_NAME = "name"
        private const val FIELD_UPDATED_AT = "updated_at"
        private const val MAX_IMPORT_BYTES = 4 * 1024 * 1024

        internal fun sanitizeFileId(id: String): String =
            id.replace(Regex("[^a-zA-Z0-9._-]"), "_")

        internal fun validateControlLayoutName(raw: String): String? =
            raw.trim().takeIf { it.isNotEmpty() }

        internal fun isControlLayoutNameTaken(
            candidate: String,
            existing: List<ControlLayout>,
            ignoreLayoutId: String? = null,
        ): Boolean {
            val trimmed = candidate.trim()
            return existing.any {
                it.id != ignoreLayoutId && it.name.equals(trimmed, ignoreCase = true)
            }
        }

        internal fun ensureUniqueLayoutName(baseName: String, existingNames: Collection<String>): String {
            val cleanBase = baseName.trim().ifEmpty { "Imported Layout" }
            if (existingNames.none { it.equals(cleanBase, ignoreCase = true) }) {
                return cleanBase
            }
            var suffix = 2
            while (true) {
                val candidate = "$cleanBase ($suffix)"
                if (existingNames.none { it.equals(candidate, ignoreCase = true) }) {
                    return candidate
                }
                suffix++
            }
        }

        internal fun parseControlLayoutImport(
            jsonText: String,
            fallbackFileName: String?,
        ): ParsedControlLayoutImport {
            val parsedValue = JSONTokener(jsonText).nextValue()
            if (parsedValue !is JSONObject && parsedValue !is JSONArray) {
                throw IllegalArgumentException("Selected file is not valid control layout JSON")
            }
            val nameFromJson = (parsedValue as? JSONObject)?.let { obj ->
                obj.optString("name").trim().ifEmpty {
                    obj.optString("layoutName").trim()
                }
            }.orEmpty()
            val strippedFileName = fallbackFileName
                ?.substringAfterLast('/')
                ?.substringAfterLast('\\')
                ?.removeSuffix(".json")
                ?.removeSuffix(".JSON")
                ?.trim()
                .orEmpty()
            val displayName = nameFromJson.ifEmpty { strippedFileName.ifEmpty { "Imported Layout" } }
            return ParsedControlLayoutImport(
                displayName = displayName,
                normalizedJson = jsonText,
            )
        }
    }
}
