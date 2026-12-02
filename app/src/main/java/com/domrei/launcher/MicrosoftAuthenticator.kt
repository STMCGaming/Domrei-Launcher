package com.domrei.launcher

import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.InputStreamReader
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.zip.GZIPInputStream
import java.util.zip.InflaterInputStream

data class MinecraftCape(
    val id: String,
    val alias: String,
    val url: String,
    val active: Boolean = false,
)

data class MicrosoftAuthResult(
    val username: String,
    val uuid: String,
    val accessToken: String,
    val refreshToken: String?,
    val skinUrl: String? = null,
    val capeUrl: String? = null,
    val isSlim: Boolean = false,
    val doesOwnGame: Boolean = true,
    val capes: List<MinecraftCape> = emptyList(),
)

data class MinecraftProfileData(
    val username: String,
    val uuid: String,
    val skinUrl: String? = null,
    val capeUrl: String? = null,
    val isSlim: Boolean = false,
    val capes: List<MinecraftCape> = emptyList(),
)

class MojangUnauthorizedException(message: String) : IllegalStateException(message)

/**
 * Handles official Microsoft OAuth2 & Xbox Live authentication for Minecraft Java Edition,
 * following the standard OAuth flow used by PojavLauncher and Minecraft services.
 */
object MicrosoftAuthenticator {
    const val CLIENT_ID = "00000000402b5328"
    const val REDIRECT_URI = "https://login.live.com/oauth20_desktop.srf"
    const val REDIRECT_URL_PREFIX = "https://login.live.com/oauth20_desktop.srf"
    const val XAL_REDIRECT_PREFIX = "ms-xal-00000000402b5328"

    val LOGIN_URL = "https://login.live.com/oauth20_authorize.srf" +
        "?client_id=$CLIENT_ID" +
        "&response_type=code" +
        "&scope=service%3A%3Auser.auth.xboxlive.com%3A%3AMBI_SSL" +
        "&redirect_uri=" + URLEncoder.encode(REDIRECT_URI, "UTF-8")

    private const val AUTH_TOKEN_URL = "https://login.live.com/oauth20_token.srf"
    private const val XBL_AUTH_URL = "https://user.auth.xboxlive.com/user/authenticate"
    private const val XSTS_AUTH_URL = "https://xsts.auth.xboxlive.com/xsts/authorize"
    private const val MC_LOGIN_URL = "https://api.minecraftservices.com/authentication/login_with_xbox"
    private const val MC_PROFILE_URL = "https://api.minecraftservices.com/minecraft/profile"
    private const val MC_SKINS_URL = "https://api.minecraftservices.com/minecraft/profile/skins"
    private const val MC_CAPES_ACTIVE_URL = "https://api.minecraftservices.com/minecraft/profile/capes/active"
    private const val MC_STORE_URL = "https://api.minecraftservices.com/entitlements/mcstore"

    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 20_000
    private const val USER_AGENT = "DomreiLauncher/1.0 (Android; MicrosoftAuth)"

    private class RetryableHttpException(message: String) : IOException(message)

    /**
     * Opens an HTTP connection with generous timeouts and fresh connection handling to avoid
     * Android stale keep-alive socket EOF errors on Microsoft/Mojang endpoints.
     */
    private fun openConnection(url: String): HttpURLConnection {
        return (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Connection", "close")
            setRequestProperty("Accept-Encoding", "gzip")
            useCaches = false
        }
    }

    /**
     * Retries transient network IO or rate-limit/5xx server errors with short linear backoff.
     */
    private inline fun <T> retryOnNetworkError(maxRetries: Int = 2, block: () -> T): T {
        var lastEx: IOException? = null
        for (attempt in 0..maxRetries) {
            try {
                return block()
            } catch (e: IOException) {
                lastEx = e
                if (attempt < maxRetries) {
                    Thread.sleep(350L * (attempt + 1))
                }
            }
        }
        throw lastEx ?: IOException("Network request failed after retries")
    }

    /**
     * Checks if the given URL is the redirect URL capturing the authorization code.
     */
    fun isRedirectUrl(url: String): Boolean {
        return url.startsWith(REDIRECT_URL_PREFIX) || url.startsWith(XAL_REDIRECT_PREFIX)
    }

    /**
     * Extracts the authorization code or null if not present/error.
     */
    fun extractCode(url: String): String? {
        val queryStart = url.indexOf('?').takeIf { it >= 0 } ?: return null
        val query = url.substring(queryStart + 1)
        for (param in query.split('&')) {
            val parts = param.split('=', limit = 2)
            if (parts.size == 2 && parts[0] == "code") {
                return URLDecoder.decode(parts[1], "UTF-8")
            }
        }
        return null
    }

    /**
     * Exchanges the authorization code for Microsoft, Xbox Live, and Minecraft tokens,
     * and verifies the Minecraft player profile and ownership.
     */
    suspend fun authenticateWithCode(
        code: String,
        onProgress: (step: String, progress: Float) -> Unit = { _, _ -> },
    ): Result<MicrosoftAuthResult> = withContext(Dispatchers.IO) {
        runCatching {
            // 1. Exchange code for MSA access & refresh tokens
            onProgress("Exchanging Microsoft authorization token…", 0.15f)
            val (msAccessToken, msRefreshToken) = acquireMsaToken(code)

            // 2. Xbox Live authentication
            onProgress("Authenticating with Xbox Live…", 0.35f)
            val xblToken = acquireXblToken(msAccessToken)

            // 3. XSTS authorization
            onProgress("Verifying Xbox Security Token (XSTS)…", 0.55f)
            val (xblUhs, xstsToken) = acquireXstsToken(xblToken)

            // 4. Minecraft service authentication
            onProgress("Logging into Minecraft Services…", 0.75f)
            val mcToken = acquireMinecraftToken(xblUhs, xstsToken)

            // 5 & 6. Concurrently touch store entitlements & fetch profile to save network latency
            onProgress("Verifying Minecraft ownership & profile…", 0.90f)
            val profileDeferred = async { fetchMinecraftProfile(mcToken) }
            val entitlementsDeferred = async { touchStoreEntitlements(mcToken) }
            entitlementsDeferred.await()
            val profile = profileDeferred.await()

            MicrosoftAuthResult(
                username = profile.username,
                uuid = profile.uuid,
                accessToken = mcToken,
                refreshToken = msRefreshToken,
                skinUrl = profile.skinUrl,
                capeUrl = profile.capeUrl,
                isSlim = profile.isSlim,
                doesOwnGame = true,
                capes = profile.capes,
            )
        }
    }

    /**
     * Refreshes the session using an existing Microsoft refresh token.
     */
    suspend fun refreshAccount(
        refreshToken: String,
        onProgress: (step: String, progress: Float) -> Unit = { _, _ -> },
    ): Result<MicrosoftAuthResult> = withContext(Dispatchers.IO) {
        runCatching {
            onProgress("Refreshing Microsoft authorization…", 0.15f)
            val (msAccessToken, newRefreshToken) = refreshMsaToken(refreshToken)

            onProgress("Authenticating with Xbox Live…", 0.35f)
            val xblToken = acquireXblToken(msAccessToken)

            onProgress("Verifying Xbox Security Token (XSTS)…", 0.55f)
            val (xblUhs, xstsToken) = acquireXstsToken(xblToken)

            onProgress("Logging into Minecraft Services…", 0.75f)
            val mcToken = acquireMinecraftToken(xblUhs, xstsToken)

            onProgress("Verifying Minecraft ownership & profile…", 0.90f)
            val profileDeferred = async { fetchMinecraftProfile(mcToken) }
            val entitlementsDeferred = async { touchStoreEntitlements(mcToken) }
            entitlementsDeferred.await()
            val profile = profileDeferred.await()

            MicrosoftAuthResult(
                username = profile.username,
                uuid = profile.uuid,
                accessToken = mcToken,
                refreshToken = newRefreshToken ?: refreshToken,
                skinUrl = profile.skinUrl,
                capeUrl = profile.capeUrl,
                isSlim = profile.isSlim,
                doesOwnGame = true,
                capes = profile.capes,
            )
        }
    }

    private fun acquireMsaToken(code: String): Pair<String, String?> = retryOnNetworkError {
        val formData = buildFormData(
            "client_id" to CLIENT_ID,
            "code" to code,
            "grant_type" to "authorization_code",
            "redirect_uri" to REDIRECT_URI,
            "scope" to "service::user.auth.xboxlive.com::MBI_SSL",
        )
        val bodyBytes = formData.toByteArray(StandardCharsets.UTF_8)

        val conn = openConnection(AUTH_TOKEN_URL).apply {
            requestMethod = "POST"
            setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
            setRequestProperty("charset", "utf-8")
            setRequestProperty("Content-Length", bodyBytes.size.toString())
            doInput = true
            doOutput = true
        }

        conn.outputStream.use { it.write(bodyBytes) }

        val status = conn.responseCode
        if (status in 200..299) {
            val response = readStream(conn)
            val json = JSONObject(response)
            val accessToken = json.getString("access_token")
            val refreshToken = json.optString("refresh_token").takeIf { it.isNotEmpty() }
            Pair(accessToken, refreshToken)
        } else {
            val error = readStream(conn, error = true)
            throw IllegalStateException("Failed to exchange Microsoft authorization code ($status): $error")
        }
    }

    private fun refreshMsaToken(refreshToken: String): Pair<String, String?> = retryOnNetworkError {
        val formData = buildFormData(
            "client_id" to CLIENT_ID,
            "refresh_token" to refreshToken,
            "grant_type" to "refresh_token",
            "scope" to "service::user.auth.xboxlive.com::MBI_SSL",
        )
        val bodyBytes = formData.toByteArray(StandardCharsets.UTF_8)

        val conn = openConnection(AUTH_TOKEN_URL).apply {
            requestMethod = "POST"
            setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
            setRequestProperty("charset", "utf-8")
            setRequestProperty("Content-Length", bodyBytes.size.toString())
            doInput = true
            doOutput = true
        }

        conn.outputStream.use { it.write(bodyBytes) }

        val status = conn.responseCode
        if (status in 200..299) {
            val response = readStream(conn)
            val json = JSONObject(response)
            val accessToken = json.getString("access_token")
            val newRefresh = json.optString("refresh_token").takeIf { it.isNotEmpty() }
            Pair(accessToken, newRefresh)
        } else {
            val error = readStream(conn, error = true)
            throw IllegalStateException("Failed to refresh Microsoft token ($status): $error")
        }
    }

    private fun acquireXblToken(msAccessToken: String): String = retryOnNetworkError {
        val body = JSONObject().apply {
            put(
                "Properties",
                JSONObject().apply {
                    put("AuthMethod", "RPS")
                    put("SiteName", "user.auth.xboxlive.com")
                    put("RpsTicket", "d=$msAccessToken")
                },
            )
            put("RelyingParty", "http://auth.xboxlive.com")
            put("TokenType", "JWT")
        }.toString()
        val bodyBytes = body.toByteArray(StandardCharsets.UTF_8)

        val conn = openConnection(XBL_AUTH_URL).apply {
            requestMethod = "POST"
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("charset", "utf-8")
            setRequestProperty("Content-Length", bodyBytes.size.toString())
            doInput = true
            doOutput = true
        }

        conn.outputStream.use { it.write(bodyBytes) }

        val status = conn.responseCode
        if (status in 200..299) {
            val response = readStream(conn)
            val json = JSONObject(response)
            json.getString("Token")
        } else {
            val error = readStream(conn, error = true)
            throw IllegalStateException("Xbox Live authentication failed ($status): $error")
        }
    }

    private fun acquireXstsToken(xblToken: String): Pair<String, String> = retryOnNetworkError {
        val body = JSONObject().apply {
            put(
                "Properties",
                JSONObject().apply {
                    put("SandboxId", "RETAIL")
                    put("UserTokens", JSONArray().apply { put(xblToken) })
                },
            )
            put("RelyingParty", "rp://api.minecraftservices.com/")
            put("TokenType", "JWT")
        }.toString()
        val bodyBytes = body.toByteArray(StandardCharsets.UTF_8)

        val conn = openConnection(XSTS_AUTH_URL).apply {
            requestMethod = "POST"
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("charset", "utf-8")
            setRequestProperty("Content-Length", bodyBytes.size.toString())
            doInput = true
            doOutput = true
        }

        conn.outputStream.use { it.write(bodyBytes) }

        val status = conn.responseCode
        if (status in 200..299) {
            val response = readStream(conn)
            val json = JSONObject(response)
            val uhs = json.getJSONObject("DisplayClaims")
                .getJSONArray("xui")
                .getJSONObject(0)
                .getString("uhs")
            val token = json.getString("Token")
            Pair(uhs, token)
        } else {
            val error = readStream(conn, error = true)
            val xerr = runCatching { JSONObject(error).optLong("XErr", -1) }.getOrDefault(-1)
            val message = when (xerr) {
                2148916233L -> "This Microsoft account has no Xbox Live account."
                2148916235L -> "Xbox Live is not available in your country/region."
                2148916236L, 2148916237L -> "Adult verification is required on Xbox Live."
                2148916238L -> "This child account must be added to a Family by an adult."
                else -> "Xbox XSTS authorization failed ($status): $error"
            }
            throw IllegalStateException(message)
        }
    }

    private fun acquireMinecraftToken(xblUhs: String, xstsToken: String): String = retryOnNetworkError {
        val body = JSONObject().apply {
            put("identityToken", "XBL3.0 x=$xblUhs;$xstsToken")
        }.toString()
        val bodyBytes = body.toByteArray(StandardCharsets.UTF_8)

        val conn = openConnection(MC_LOGIN_URL).apply {
            requestMethod = "POST"
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("charset", "utf-8")
            setRequestProperty("Content-Length", bodyBytes.size.toString())
            doInput = true
            doOutput = true
        }

        conn.outputStream.use { it.write(bodyBytes) }

        val status = conn.responseCode
        if (status in 200..299) {
            val response = readStream(conn)
            val json = JSONObject(response)
            json.getString("access_token")
        } else {
            val error = readStream(conn, error = true)
            throw IllegalStateException("Minecraft authentication failed ($status): $error")
        }
    }

    private fun touchStoreEntitlements(mcToken: String) {
        runCatching {
            val conn = openConnection(MC_STORE_URL).apply {
                requestMethod = "GET"
                setRequestProperty("Authorization", "Bearer $mcToken")
            }
            // Drain stream and close it cleanly so the underlying keep-alive connection stays in the pool
            conn.inputStream?.use { input ->
                val buffer = ByteArray(1024)
                while (input.read(buffer) != -1) { /* drain to keep socket pool alive */ }
            }
        }
    }

    /**
     * Fetches the player's official Minecraft profile, active skin/variant, and all owned capes
     * using `GET https://api.minecraftservices.com/minecraft/profile`.
     */
    suspend fun getMinecraftProfile(mcToken: String): Result<MinecraftProfileData> = withContext(Dispatchers.IO) {
        runCatching { fetchMinecraftProfile(mcToken) }
    }

    /**
     * Uploads a skin PNG and model variant (`classic` or `slim`) to the official Mojang API:
     * `POST https://api.minecraftservices.com/minecraft/profile/skins` (`multipart/form-data`).
     */
    suspend fun uploadSkin(
        mcToken: String,
        pngBytes: ByteArray,
        slim: Boolean,
    ): Result<MinecraftProfileData> = withContext(Dispatchers.IO) {
        runCatching {
            val boundary = "DomreiSkinBoundary${System.currentTimeMillis()}"
            val variant = if (slim) "slim" else "classic"
            val bodyBytes = buildSkinUploadMultipartBody(boundary, variant, pngBytes)
            val response = retryOnNetworkError {
                val conn = openConnection(MC_SKINS_URL).apply {
                    requestMethod = "POST"
                    setRequestProperty("Authorization", "Bearer $mcToken")
                    setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
                    setRequestProperty("Accept", "application/json")
                    setFixedLengthStreamingMode(bodyBytes.size)
                    doInput = true
                    doOutput = true
                }
                try {
                    conn.outputStream.use { it.write(bodyBytes) }
                    readMojangResponseOrThrow(conn, "Failed to upload skin")
                } finally {
                    conn.disconnect()
                }
            }
            parseMinecraftProfileJson(response)
        }
    }

    /**
     * Switches the active skin model variant (`classic` or `slim`) on Mojang's servers using
     * the player's current official texture URL via `POST https://api.minecraftservices.com/minecraft/profile/skins`.
     */
    suspend fun setSkinVariantByUrl(
        mcToken: String,
        skinUrl: String,
        slim: Boolean,
    ): Result<MinecraftProfileData> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = JSONObject()
                .put("variant", if (slim) "slim" else "classic")
                .put("url", skinUrl)
                .toString()
            val response = executeMojangJsonRequest(
                url = MC_SKINS_URL,
                method = "POST",
                mcToken = mcToken,
                jsonBody = payload,
                failurePrefix = "Failed to update skin model",
            )
            parseMinecraftProfileJson(response)
        }
    }

    /**
     * Equips an owned cape (`PUT https://api.minecraftservices.com/minecraft/profile/capes/active`).
     */
    suspend fun setActiveCape(
        mcToken: String,
        capeId: String,
    ): Result<MinecraftProfileData?> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = JSONObject()
                .put("capeId", capeId)
                .toString()
            val response = executeMojangJsonRequest(
                url = MC_CAPES_ACTIVE_URL,
                method = "PUT",
                mcToken = mcToken,
                jsonBody = payload,
                failurePrefix = "Failed to equip cape",
            )
            response.takeIf { it.isNotBlank() }?.let(::parseMinecraftProfileJson)
        }
    }

    /**
     * Hides / unequips any active cape (`DELETE https://api.minecraftservices.com/minecraft/profile/capes/active`).
     */
    suspend fun hideActiveCape(
        mcToken: String,
    ): Result<MinecraftProfileData?> = withContext(Dispatchers.IO) {
        runCatching {
            val response = executeMojangJsonRequest(
                url = MC_CAPES_ACTIVE_URL,
                method = "DELETE",
                mcToken = mcToken,
                jsonBody = null,
                failurePrefix = "Failed to remove cape",
            )
            response.takeIf { it.isNotBlank() }?.let(::parseMinecraftProfileJson)
        }
    }

    private fun executeMojangJsonRequest(
        url: String,
        method: String,
        mcToken: String,
        jsonBody: String?,
        failurePrefix: String,
    ): String {
        val bodyBytes = jsonBody?.toByteArray(StandardCharsets.UTF_8)
        return retryOnNetworkError {
            val conn = openConnection(url).apply {
                requestMethod = method
                setRequestProperty("Authorization", "Bearer $mcToken")
                setRequestProperty("Accept", "application/json")
                doInput = true
                if (bodyBytes != null) {
                    setRequestProperty("Content-Type", "application/json; charset=utf-8")
                    setFixedLengthStreamingMode(bodyBytes.size)
                    doOutput = true
                }
            }
            try {
                if (bodyBytes != null) {
                    conn.outputStream.use { it.write(bodyBytes) }
                }
                readMojangResponseOrThrow(conn, failurePrefix)
            } finally {
                conn.disconnect()
            }
        }
    }

    private fun readMojangResponseOrThrow(conn: HttpURLConnection, failurePrefix: String): String {
        val status = conn.responseCode
        if (status in 200..299) {
            return readStream(conn)
        }
        val errorBody = readStream(conn, error = true)
        val detail = extractMojangErrorMessage(errorBody)
        if (status == HttpURLConnection.HTTP_UNAUTHORIZED) {
            throw MojangUnauthorizedException(detail ?: "Minecraft session expired (HTTP $status)")
        }
        if (status == 429 || status >= 500) {
            throw RetryableHttpException(detail ?: "$failurePrefix (HTTP $status)")
        }
        throw IllegalStateException(detail ?: "$failurePrefix (HTTP $status)")
    }

    internal fun buildSkinUploadMultipartBody(
        boundary: String,
        variant: String,
        pngBytes: ByteArray,
    ): ByteArray {
        val crlf = "\r\n".toByteArray(StandardCharsets.UTF_8)
        val out = ByteArrayOutputStream()
        out.write("--$boundary\r\n".toByteArray(StandardCharsets.UTF_8))
        out.write("Content-Disposition: form-data; name=\"variant\"\r\n".toByteArray(StandardCharsets.UTF_8))
        out.write("Content-Type: text/plain; charset=UTF-8\r\n\r\n".toByteArray(StandardCharsets.UTF_8))
        out.write(variant.toByteArray(StandardCharsets.UTF_8))
        out.write(crlf)
        out.write("--$boundary\r\n".toByteArray(StandardCharsets.UTF_8))
        out.write("Content-Disposition: form-data; name=\"file\"; filename=\"skin.png\"\r\n".toByteArray(StandardCharsets.UTF_8))
        out.write("Content-Type: image/png\r\n\r\n".toByteArray(StandardCharsets.UTF_8))
        out.write(pngBytes)
        out.write(crlf)
        out.write("--$boundary--\r\n".toByteArray(StandardCharsets.UTF_8))
        return out.toByteArray()
    }

    internal fun extractMojangErrorMessage(errorBody: String): String? {
        if (errorBody.isBlank()) return null
        val json = runCatching { JSONObject(errorBody) }.getOrNull()
        if (json == null) {
            val trimmed = errorBody.trim()
            return trimmed.takeUnless { it.startsWith("{") }
        }
        fun cleanField(key: String): String? {
            if (!json.has(key) || json.isNull(key)) return null
            val raw = json.optString(key, "").trim()
            return raw.takeIf { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
        }
        return cleanField("errorMessage")
            ?: cleanField("message")
            ?: cleanField("developerMessage")
            ?: cleanField("error")
            ?: cleanField("errorType")
    }

    internal fun parseMinecraftProfileJson(response: String): MinecraftProfileData {
        val json = JSONObject(response)
        val name = json.getString("name")
        val rawId = json.getString("id")
        val uuid = formatUuidWithDashes(rawId)

        var skinUrl: String? = null
        var isSlim = false
        val skinsArray = json.optJSONArray("skins")
        if (skinsArray != null && skinsArray.length() > 0) {
            for (i in 0 until skinsArray.length()) {
                val item = skinsArray.getJSONObject(i)
                val state = item.optString("state", "")
                if (state.equals("ACTIVE", ignoreCase = true) || skinUrl == null) {
                    skinUrl = item.optString("url").takeIf { it.isNotEmpty() }?.replace("http://", "https://")
                    val variant = item.optString("variant", "CLASSIC")
                    isSlim = variant.equals("SLIM", ignoreCase = true)
                    if (state.equals("ACTIVE", ignoreCase = true)) break
                }
            }
        }

        var capeUrl: String? = null
        val capes = buildList {
            val capesArray = json.optJSONArray("capes")
            if (capesArray != null) {
                for (i in 0 until capesArray.length()) {
                    val item = capesArray.getJSONObject(i)
                    val id = item.optString("id").trim()
                    val url = item.optString("url").trim().replace("http://", "https://")
                    val isActive = item.optString("state", "").equals("ACTIVE", ignoreCase = true)
                    if (isActive && url.isNotEmpty()) {
                        capeUrl = url
                    }
                    if (id.isNotEmpty() && url.isNotEmpty()) {
                        add(
                            MinecraftCape(
                                id = id,
                                alias = item.optString("alias").trim().ifEmpty { "Cape ${i + 1}" },
                                url = url,
                                active = isActive,
                            ),
                        )
                    }
                }
            }
        }

        return MinecraftProfileData(
            username = name,
            uuid = uuid,
            skinUrl = skinUrl,
            capeUrl = capeUrl,
            isSlim = isSlim,
            capes = capes,
        )
    }

    private suspend fun fetchMinecraftProfile(mcToken: String): MinecraftProfileData {
        val (status, body) = retryOnNetworkError {
            val conn = openConnection(MC_PROFILE_URL).apply {
                requestMethod = "GET"
                setRequestProperty("Authorization", "Bearer $mcToken")
            }
            try {
                val code = conn.responseCode
                val text = readStream(conn, error = code !in 200..299)
                if (code == 429 || code >= 500) {
                    val detail = extractMojangErrorMessage(text)
                    throw RetryableHttpException(detail ?: "Mojang profile server error ($code)")
                }
                code to text
            } finally {
                conn.disconnect()
            }
        }

        if (status !in 200..299) {
            if (status == HttpURLConnection.HTTP_NOT_FOUND) {
                throw IllegalStateException("This Microsoft account does not own Minecraft Java Edition.")
            }
            val detail = extractMojangErrorMessage(body)
            if (status == HttpURLConnection.HTTP_UNAUTHORIZED) {
                throw MojangUnauthorizedException(detail ?: "Minecraft session expired ($status)")
            }
            throw IllegalStateException(
                if (detail != null) "Failed to load Minecraft profile (HTTP $status): $detail"
                else "Failed to load Minecraft profile (HTTP $status)",
            )
        }

        var parsed = parseMinecraftProfileJson(body)
        if (parsed.skinUrl == null) {
            val fallbackProfile = runCatching {
                com.domrei.skinview.MojangSkinApi.fetchByUuid(parsed.uuid).getOrNull()
            }.getOrNull()
            if (fallbackProfile != null) {
                parsed = parsed.copy(
                    skinUrl = fallbackProfile.skinUrl,
                    isSlim = fallbackProfile.isSlim,
                    capeUrl = parsed.capeUrl ?: fallbackProfile.capeUrl,
                )
            }
        }
        return parsed
    }

    private fun formatUuidWithDashes(id: String): String {
        return if (id.length == 32 && !id.contains("-")) {
            id.replaceFirst(
                Regex("(\\p{XDigit}{8})(\\p{XDigit}{4})(\\p{XDigit}{4})(\\p{XDigit}{4})(\\p{XDigit}+)"),
                "$1-$2-$3-$4-$5",
            )
        } else {
            id
        }
    }

    private fun buildFormData(vararg params: Pair<String, String>): String {
        return params.joinToString("&") { (key, value) ->
            URLEncoder.encode(key, "UTF-8") + "=" + URLEncoder.encode(value, "UTF-8")
        }
    }

    private fun readStream(conn: HttpURLConnection, error: Boolean = false): String {
        val stream = (if (error) conn.errorStream else runCatching { conn.inputStream }.getOrNull()) ?: return ""
        val rawBytes = stream.use { it.readBytes() }
        if (rawBytes.isEmpty()) return ""
        val encoding = conn.contentEncoding
        val decodedBytes = when {
            encoding.equals("gzip", ignoreCase = true) &&
                rawBytes.size >= 2 &&
                rawBytes[0] == 0x1f.toByte() &&
                rawBytes[1] == 0x8b.toByte() ->
                GZIPInputStream(ByteArrayInputStream(rawBytes)).use { it.readBytes() }
            encoding.equals("deflate", ignoreCase = true) ->
                runCatching { InflaterInputStream(ByteArrayInputStream(rawBytes)).use { it.readBytes() } }
                    .getOrDefault(rawBytes)
            else -> rawBytes
        }
        return String(decodedBytes, StandardCharsets.UTF_8)
    }

    private fun readStream(stream: InputStream?): String {
        if (stream == null) return ""
        return BufferedReader(InputStreamReader(stream, StandardCharsets.UTF_8), 8192).use { it.readText() }
    }
}
