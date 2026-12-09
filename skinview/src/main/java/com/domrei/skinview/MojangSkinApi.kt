package com.domrei.skinview

import android.graphics.Bitmap
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Result representing a player's official Minecraft profile, skin, and optional cape.
 */
data class MinecraftPlayerProfile(
    val username: String,
    val uuid: String,
    val skinBitmap: Bitmap?,
    val capeBitmap: Bitmap?,
    val isSlim: Boolean,
    val skinUrl: String?,
    val capeUrl: String?,
)

/**
 * Client for the official Mojang API to fetch Minecraft skins and capes by player username or UUID.
 *
 * Endpoints used:
 * 1. Username to UUID: `https://api.mojang.com/users/profiles/minecraft/<username>`
 * 2. UUID to Profile Textures: `https://sessionserver.mojang.com/session/minecraft/profile/<uuid>`
 * 3. Textures CDN: `https://textures.minecraft.net/texture/<hash>`
 */
object MojangSkinApi {

    private const val MOJANG_PROFILE_URL = "https://api.mojang.com/users/profiles/minecraft/"
    private const val MOJANG_SESSION_URL = "https://sessionserver.mojang.com/session/minecraft/profile/"

    /**
     * Fetches official Minecraft player skin and cape by [username].
     */
    suspend fun fetchByUsername(username: String): Result<MinecraftPlayerProfile> = withContext(Dispatchers.IO) {
        runCatching {
            val trimmedName = username.trim()
            require(trimmedName.isNotEmpty()) { "Username cannot be empty" }

            val profileJsonStr = httpGet("$MOJANG_PROFILE_URL$trimmedName")
            if (profileJsonStr != null) {
                val profileJson = runCatching { JSONObject(profileJsonStr) }.getOrNull()
                val uuid = profileJson?.optString("id")?.takeIf { it.isNotEmpty() }
                if (uuid != null) {
                    val resolvedName = profileJson.optString("name", trimmedName)
                    return@runCatching fetchByUuidInternal(uuid, resolvedName)
                }
            }

            // Fallback: Minotar CDN by username (resilient against Mojang API rate limits)
            val minotarUrl = "https://minotar.net/skin/$trimmedName"
            val fallbackBitmap = runCatching {
                SkinUtils.normalizeSkin(SkinUtils.fromUrl(minotarUrl))
            }.getOrNull()

            MinecraftPlayerProfile(
                username = trimmedName,
                uuid = trimmedName,
                skinBitmap = fallbackBitmap,
                capeBitmap = null,
                isSlim = fallbackBitmap?.let { SkinUtils.isSlim(it) } ?: false,
                skinUrl = minotarUrl,
                capeUrl = null,
            )
        }
    }

    /**
     * Fetches official Minecraft player skin and cape by [uuid] (with or without dashes).
     */
    suspend fun fetchByUuid(uuid: String): Result<MinecraftPlayerProfile> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanUuid = uuid.replace("-", "").trim()
            require(cleanUuid.length == 32) { "Invalid UUID length: $uuid" }
            fetchByUuidInternal(cleanUuid, null)
        }
    }

    private suspend fun fetchByUuidInternal(cleanUuid: String, resolvedName: String?): MinecraftPlayerProfile {
        val sessionJsonStr = httpGet("$MOJANG_SESSION_URL$cleanUuid")
        if (sessionJsonStr != null) {
            val sessionJson = runCatching { JSONObject(sessionJsonStr) }.getOrNull()
            val name = resolvedName ?: sessionJson?.optString("name", "Player") ?: "Player"
            val properties = sessionJson?.optJSONArray("properties")

            var texturesBase64: String? = null
            if (properties != null) {
                for (i in 0 until properties.length()) {
                    val prop = properties.getJSONObject(i)
                    if (prop.optString("name") == "textures") {
                        texturesBase64 = prop.optString("value")
                        break
                    }
                }
            }

            if (texturesBase64 != null) {
                val decodedBytes = runCatching {
                    android.util.Base64.decode(texturesBase64, android.util.Base64.DEFAULT)
                }.getOrElse {
                    decodeBase64Fallback(texturesBase64)
                }
                val decodedJsonStr = String(decodedBytes, Charsets.UTF_8)
                val texturesRoot = runCatching { JSONObject(decodedJsonStr).optJSONObject("textures") }.getOrNull()

                if (texturesRoot != null) {
                    // Parse Skin
                    var skinUrl: String? = null
                    var isSlim = false
                    var skinBitmap: Bitmap? = null

                    val skinObj = texturesRoot.optJSONObject("SKIN")
                    if (skinObj != null) {
                        skinUrl = skinObj.optString("url").replace("http://", "https://")
                        val metadata = skinObj.optJSONObject("metadata")
                        isSlim = metadata?.optString("model") == "slim"
                        skinBitmap = runCatching {
                            SkinUtils.normalizeSkin(SkinUtils.fromUrl(skinUrl))
                        }.getOrNull()
                    }

                    // Parse Cape
                    var capeUrl: String? = null
                    var capeBitmap: Bitmap? = null

                    val capeObj = texturesRoot.optJSONObject("CAPE")
                    if (capeObj != null) {
                        capeUrl = capeObj.optString("url").replace("http://", "https://")
                        capeBitmap = runCatching {
                            SkinUtils.normalizeCape(SkinUtils.fromUrl(capeUrl))
                        }.getOrNull()
                    }

                    return MinecraftPlayerProfile(
                        username = name,
                        uuid = cleanUuid,
                        skinBitmap = skinBitmap,
                        capeBitmap = capeBitmap,
                        isSlim = isSlim,
                        skinUrl = skinUrl,
                        capeUrl = capeUrl,
                    )
                }
            }
        }

        // Fallback to Crafatar CDN (resilient to Mojang session server 429 rate limits or transient errors)
        val fallbackSkinUrl = "https://crafatar.com/skins/$cleanUuid"
        val fallbackBitmap = runCatching {
            SkinUtils.normalizeSkin(SkinUtils.fromUrl(fallbackSkinUrl))
        }.getOrNull()

        return MinecraftPlayerProfile(
            username = resolvedName ?: "Player",
            uuid = cleanUuid,
            skinBitmap = fallbackBitmap,
            capeBitmap = null,
            isSlim = fallbackBitmap?.let { SkinUtils.isSlim(it) } ?: false,
            skinUrl = fallbackSkinUrl,
            capeUrl = null,
        )
    }

    private fun httpGet(urlString: String): String? {
        for (attempt in 0..1) {
            val url = URL(urlString)
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 12_000
                readTimeout = 12_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "DomreiSkinViewer/1.0")
                setRequestProperty("Connection", "close")
                useCaches = false
            }
            try {
                when (val code = conn.responseCode) {
                    HttpURLConnection.HTTP_OK -> return conn.inputStream.bufferedReader().use { it.readText() }
                    HttpURLConnection.HTTP_NO_CONTENT, HttpURLConnection.HTTP_NOT_FOUND -> return null
                    429, in 500..599 -> Unit
                    else -> return null
                }
            } catch (_: Throwable) {
                if (attempt >= 1) return null
            } finally {
                conn.disconnect()
            }
            Thread.sleep(300)
        }
        return null
    }

    /**
     * Pure-Kotlin Base64 decoder used only as a fallback when `android.util.Base64` is unavailable
     * (e.g., local JVM unit tests) so callers never invoke `java.util.Base64` (API 26+).
     */
    private fun decodeBase64Fallback(input: String): ByteArray {
        val out = ByteArray((input.length * 3) / 4 + 3)
        var outLen = 0
        var acc = 0
        var bits = 0
        for (i in 0 until input.length) {
            val code = input[i].code
            val v = when (code) {
                in 'A'.code..'Z'.code -> code - 'A'.code
                in 'a'.code..'z'.code -> code - 'a'.code + 26
                in '0'.code..'9'.code -> code - '0'.code + 52
                '+'.code, '-'.code -> 62
                '/'.code, '_'.code -> 63
                '='.code -> break
                else -> continue
            }
            acc = (acc shl 6) or v
            bits += 6
            if (bits >= 8) {
                bits -= 8
                out[outLen++] = ((acc ushr bits) and 0xFF).toByte()
            }
        }
        return if (outLen == out.size) out else out.copyOf(outLen)
    }
}
