package com.domrei.launcher

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import com.domrei.skinview.SkinModel
import com.domrei.skinview.SkinUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.ConcurrentHashMap

data class LabySkinHistoryItem(
    val id: String,
    val imageHash: String,
    val candidateUrls: List<String>,
    val model: SkinModel = SkinModel.AUTO,
    val isActive: Boolean = false,
    val embeddedPngBase64: String? = null,
    val changedAt: String = "",
)

/**
 * Fetches historical skins worn on a Microsoft/Mojang Minecraft account from public account skin
 * archives (Crafty API v2 primary, plus Laby API v3/v2 when reachable).
 */
object LabySkinApi {
    private const val CRAFTY_PLAYER_URL_FORMAT = "https://api.crafty.gg/api/v2/players/%s"
    private const val CRAFTY_RAW_SKIN_URL_FORMAT = "https://api.crafty.gg/api/v2/skins/%s/raw"
    private const val LABY_TEXTURES_URL_FORMAT = "https://laby.net/api/v3/user/%s/textures"
    private const val LABY_PROFILE_V2_URL_FORMAT = "https://laby.net/api/v2/user/%s/get-profile"
    private const val CONNECT_TIMEOUT_MS = 12_000
    private const val READ_TIMEOUT_MS = 15_000
    private const val USER_AGENT = "DomreiLauncher/1.0 (Android; Wardrobe)"

    private val skinBitmapCache = ConcurrentHashMap<String, Bitmap>()

    private sealed interface HttpFetchResult {
        data class Ok(val body: String) : HttpFetchResult
        data object NotFound : HttpFetchResult
        data class Error(val statusCode: Int?, val message: String) : HttpFetchResult
    }

    private data class ProviderFetchResult(
        val items: List<LabySkinHistoryItem>,
        val reachedEndpoint: Boolean,
        val errorMessage: String? = null,
    )

    fun getCachedSkinBitmap(cacheKey: String): Bitmap? = skinBitmapCache[cacheKey]

    suspend fun fetchSkinHistory(
        uuid: String,
        username: String? = null,
    ): Result<List<LabySkinHistoryItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanUuid = uuid.replace("-", "").trim()
            require(cleanUuid.length == 32) { "Invalid player UUID for skin history" }
            val dashedUuid = formatUuidDashed(cleanUuid)
            val cleanUsername = username?.trim()?.takeIf { it.isNotEmpty() }

            val (craftyResult, labyResult) = coroutineScope {
                val craftyDeferred = async {
                    fetchFromCrafty(dashedUuid, cleanUuid, cleanUsername)
                }
                val labyDeferred = async {
                    fetchFromLaby(dashedUuid, cleanUuid)
                }
                craftyDeferred.await() to labyDeferred.await()
            }

            val merged = mergeHistoryItems(craftyResult.items, labyResult.items)
            if (merged.isNotEmpty() || craftyResult.reachedEndpoint || labyResult.reachedEndpoint) {
                return@runCatching merged
            }

            val combinedError = listOfNotNull(craftyResult.errorMessage, labyResult.errorMessage)
                .distinct()
                .joinToString("; ")
                .ifBlank { "Unable to reach skin history services" }
            throw IOException(combinedError)
        }
    }

    suspend fun loadSkinBitmapAsync(item: LabySkinHistoryItem): Bitmap? = withContext(Dispatchers.IO) {
        skinBitmapCache[item.id]?.let { return@withContext it }
        skinBitmapCache[item.imageHash]?.let { cached ->
            skinBitmapCache[item.id] = cached
            return@withContext cached
        }

        val embedded = item.embeddedPngBase64
        if (!embedded.isNullOrBlank()) {
            val decoded = runCatching { decodeNormalizedBase64Png(embedded) }.getOrNull()
            if (decoded != null) {
                cacheBitmap(item, decoded)
                return@withContext decoded
            }
        }

        for (url in item.candidateUrls) {
            val loaded = runCatching { SkinUtils.fromUrl(url) }.getOrNull() ?: continue
            if (!isValidSkinDimensions(loaded)) continue
            val normalized = runCatching { SkinUtils.normalizeSkin(loaded) }.getOrNull() ?: continue
            cacheBitmap(item, normalized)
            return@withContext normalized
        }
        null
    }

    private fun cacheBitmap(item: LabySkinHistoryItem, bitmap: Bitmap) {
        if (item.id.isNotEmpty()) skinBitmapCache[item.id] = bitmap
        if (item.imageHash.isNotEmpty()) skinBitmapCache[item.imageHash] = bitmap
    }

    private fun isValidSkinDimensions(bitmap: Bitmap): Boolean {
        return bitmap.width > 0 &&
            bitmap.width % 64 == 0 &&
            (bitmap.height == bitmap.width || bitmap.height * 2 == bitmap.width)
    }

    private fun decodeNormalizedBase64Png(base64Png: String): Bitmap? {
        val rawBytes = Base64.decode(base64Png, Base64.DEFAULT)
        if (rawBytes.isEmpty()) return null
        val opts = BitmapFactory.Options().apply {
            inScaled = false
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, opts) ?: return null
        if (!isValidSkinDimensions(decoded)) return null
        return SkinUtils.normalizeSkin(decoded)
    }

    private suspend fun fetchFromCrafty(
        dashedUuid: String,
        cleanUuid: String,
        username: String?,
    ): ProviderFetchResult {
        val identifiers = buildList {
            add(dashedUuid)
            if (!cleanUuid.equals(dashedUuid, ignoreCase = true)) add(cleanUuid)
            if (!username.isNullOrBlank()) {
                add(URLEncoder.encode(username, "UTF-8").replace("+", "%20"))
            }
        }
        var lastError: String? = null
        var sawNotFound = false
        for (identifier in identifiers) {
            when (val res = httpGetJson(CRAFTY_PLAYER_URL_FORMAT.format(identifier))) {
                is HttpFetchResult.Ok -> {
                    val items = parseCraftyPlayerJson(res.body)
                    return ProviderFetchResult(items = items, reachedEndpoint = true)
                }
                HttpFetchResult.NotFound -> sawNotFound = true
                is HttpFetchResult.Error -> lastError = "Crafty: ${res.message}"
            }
        }
        return ProviderFetchResult(
            items = emptyList(),
            reachedEndpoint = sawNotFound && lastError == null,
            errorMessage = lastError,
        )
    }

    private suspend fun fetchFromLaby(
        dashedUuid: String,
        cleanUuid: String,
    ): ProviderFetchResult {
        val urls = listOf(
            LABY_TEXTURES_URL_FORMAT.format(dashedUuid),
            LABY_TEXTURES_URL_FORMAT.format(cleanUuid),
            LABY_PROFILE_V2_URL_FORMAT.format(cleanUuid),
        )
        var lastError: String? = null
        var sawNotFound = false
        for (url in urls) {
            when (val res = httpGetJson(url)) {
                is HttpFetchResult.Ok -> {
                    val items = parseTexturesJson(res.body)
                    if (items.isNotEmpty() || url.contains("/textures")) {
                        return ProviderFetchResult(items = items, reachedEndpoint = true)
                    }
                }
                HttpFetchResult.NotFound -> sawNotFound = true
                is HttpFetchResult.Error -> lastError = "Laby: ${res.message}"
            }
        }
        return ProviderFetchResult(
            items = emptyList(),
            reachedEndpoint = sawNotFound && lastError == null,
            errorMessage = lastError,
        )
    }

    internal fun parseCraftyPlayerJson(jsonStr: String): List<LabySkinHistoryItem> {
        val trimmed = jsonStr.trim()
        if (trimmed.isEmpty()) return emptyList()
        val root = runCatching { JSONObject(trimmed) }.getOrNull() ?: return emptyList()
        if (root.has("success") && !root.optBoolean("success", false)) return emptyList()
        val dataObj = root.optJSONObject("data") ?: root
        val skinsArray = dataObj.optJSONArray("skins") ?: return emptyList()

        val items = mutableListOf<LabySkinHistoryItem>()
        val seenHashes = hashSetOf<String>()

        for (i in 0 until skinsArray.length()) {
            val obj = skinsArray.optJSONObject(i) ?: continue
            if (obj.optBoolean("banned", false) || obj.optBoolean("deleted", false)) continue
            val deletedAt = obj.optString("deleted_at", "").trim()
            if (deletedAt.isNotEmpty() && !deletedAt.equals("null", ignoreCase = true)) continue

            val hash = obj.optString("hash", "").trim()
                .takeIf { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
                .orEmpty()
            val entryId = obj.optString("id", "").trim()
                .takeIf { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
                .orEmpty()
            val embeddedTexture = obj.optString("texture", "").trim()
                .takeIf { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }

            val dedupKey = hash.ifEmpty { entryId }
            if (dedupKey.isEmpty() || !seenHashes.add(dedupKey.lowercase())) continue

            val model = when {
                obj.optBoolean("slim", false) -> SkinModel.SLIM
                obj.has("slim") -> SkinModel.CLASSIC
                else -> SkinModel.AUTO
            }
            val changedAt = obj.optString("changed_at", "").trim()
                .takeIf { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
                .orEmpty()

            val candidates = buildList {
                if (hash.isNotEmpty()) {
                    add("https://textures.minecraft.net/texture/$hash")
                    add(CRAFTY_RAW_SKIN_URL_FORMAT.format(hash))
                    add("https://laby.net/texture/$hash.png")
                }
            }.distinct()

            if (embeddedTexture != null || candidates.isNotEmpty()) {
                items.add(
                    LabySkinHistoryItem(
                        id = dedupKey,
                        imageHash = dedupKey,
                        candidateUrls = candidates,
                        model = model,
                        isActive = false,
                        embeddedPngBase64 = embeddedTexture,
                        changedAt = changedAt,
                    ),
                )
            }
        }
        return items
    }

    internal fun parseTexturesJson(jsonStr: String): List<LabySkinHistoryItem> {
        val trimmed = jsonStr.trim()
        if (trimmed.isEmpty()) return emptyList()

        val arraysToScan = mutableListOf<JSONArray>()
        if (trimmed.startsWith("[")) {
            runCatching { JSONArray(trimmed) }.getOrNull()?.let { arraysToScan.add(it) }
        } else {
            val root = runCatching { JSONObject(trimmed) }.getOrNull() ?: return emptyList()
            root.optJSONArray("skins")?.let { arraysToScan.add(it) }
            root.optJSONArray("skin_history")?.let { arraysToScan.add(it) }
            val texturesObj = root.optJSONObject("textures")
            if (texturesObj != null) {
                texturesObj.optJSONArray("SKIN")?.let { arraysToScan.add(it) }
                texturesObj.optJSONArray("skins")?.let { arraysToScan.add(it) }
                texturesObj.optJSONObject("SKIN")?.let { singleSkin ->
                    arraysToScan.add(JSONArray().put(singleSkin))
                }
            }
        }

        val items = mutableListOf<LabySkinHistoryItem>()
        val seenHashes = hashSetOf<String>()

        arraysToScan.forEach { array ->
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val type = obj.optString("type", "").trim()
                if (type.isNotEmpty() && !type.equals("SKIN", ignoreCase = true)) continue

                val hash = listOf("image_hash", "file_hash", "hash", "texture_hash")
                    .firstNotNullOfOrNull { key ->
                        obj.optString(key, "").trim().takeIf { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
                    }
                    .orEmpty()

                val explicitUrl = obj.optString("url", "").trim()
                    .takeIf { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
                    ?.replace("http://", "https://")
                    ?: obj.optJSONObject("texture")?.optString("url", "")?.trim()
                        ?.takeIf { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
                        ?.replace("http://", "https://")

                val dedupKey = hash.ifEmpty { explicitUrl ?: "" }
                if (dedupKey.isEmpty() || !seenHashes.add(dedupKey.lowercase())) continue

                val isActive = obj.optBoolean("active", false) ||
                    obj.optString("state", "").equals("ACTIVE", ignoreCase = true)

                val variantRaw = obj.optString("variant", "").ifEmpty {
                    obj.optString("model", "")
                }
                val model = when {
                    variantRaw.equals("SLIM", ignoreCase = true) ||
                        obj.optBoolean("slim", false) ||
                        obj.optBoolean("use_slim", false) -> SkinModel.SLIM
                    variantRaw.equals("CLASSIC", ignoreCase = true) -> SkinModel.CLASSIC
                    else -> SkinModel.AUTO
                }

                val candidates = buildList {
                    if (explicitUrl != null) add(explicitUrl)
                    if (hash.isNotEmpty()) {
                        add("https://laby.net/texture/$hash.png")
                        add("https://laby.net/texture/$hash")
                        add("https://laby.net/api/v3/render/skin/$hash.png")
                        add("https://textures.minecraft.net/texture/$hash")
                    }
                }.distinct()

                if (candidates.isNotEmpty()) {
                    items.add(
                        LabySkinHistoryItem(
                            id = dedupKey,
                            imageHash = dedupKey,
                            candidateUrls = candidates,
                            model = model,
                            isActive = isActive,
                        ),
                    )
                }
            }
        }

        // Active entry first (used for dedup against live active skin), then remaining previous skins in order
        return items.sortedByDescending { it.isActive }
    }

    internal fun mergeHistoryItems(
        primary: List<LabySkinHistoryItem>,
        secondary: List<LabySkinHistoryItem>,
    ): List<LabySkinHistoryItem> {
        if (secondary.isEmpty()) return primary
        if (primary.isEmpty()) return secondary
        val byKey = linkedMapOf<String, LabySkinHistoryItem>()
        for (item in primary + secondary) {
            val key = item.imageHash.lowercase()
            val existing = byKey[key]
            if (existing == null) {
                byKey[key] = item
            } else {
                byKey[key] = existing.copy(
                    candidateUrls = (existing.candidateUrls + item.candidateUrls).distinct(),
                    model = if (existing.model != SkinModel.AUTO) existing.model else item.model,
                    isActive = existing.isActive || item.isActive,
                    embeddedPngBase64 = existing.embeddedPngBase64 ?: item.embeddedPngBase64,
                    changedAt = existing.changedAt.ifBlank { item.changedAt },
                )
            }
        }
        return byKey.values.toList()
    }

    private fun formatUuidDashed(cleanUuid: String): String {
        val hex = cleanUuid.lowercase()
        return if (hex.length == 32) {
            "${hex.substring(0, 8)}-${hex.substring(8, 12)}-${hex.substring(12, 16)}-${hex.substring(16, 20)}-${hex.substring(20)}"
        } else {
            cleanUuid
        }
    }

    private suspend fun httpGetJson(urlString: String): HttpFetchResult {
        var lastError: HttpFetchResult.Error? = null
        for (attempt in 0..1) {
            val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                instanceFollowRedirects = true
                requestMethod = "GET"
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Connection", "close")
                useCaches = false
            }
            try {
                when (val code = conn.responseCode) {
                    HttpURLConnection.HTTP_OK ->
                        return HttpFetchResult.Ok(
                            conn.inputStream.bufferedReader(StandardCharsets.UTF_8).use { it.readText() },
                        )
                    HttpURLConnection.HTTP_NOT_FOUND, HttpURLConnection.HTTP_NO_CONTENT ->
                        return HttpFetchResult.NotFound
                    429, in 500..599 -> {
                        lastError = HttpFetchResult.Error(code, "HTTP $code")
                    }
                    else ->
                        return HttpFetchResult.Error(code, "HTTP $code")
                }
            } catch (err: IOException) {
                lastError = HttpFetchResult.Error(null, err.message ?: err.javaClass.simpleName)
                if (attempt >= 1) return lastError
            } finally {
                conn.disconnect()
            }
            delay(350L)
        }
        return lastError ?: HttpFetchResult.Error(null, "Request failed")
    }
}
