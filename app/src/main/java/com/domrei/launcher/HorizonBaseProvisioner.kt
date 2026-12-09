package com.domrei.launcher

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * Makes sure the pinned Minecraft files Horizon's prepare imports are on disk, downloading only
 * what is missing. Horizon does not download the game ("play the pinned version once in your
 * launcher"), so when a Horizon instance is played before those files exist, the launcher fetches
 * them here from the *pinned* manifest (the client jar, the pinned libraries, the asset index and
 * the server jar), into the shared game folder [rootDir].
 *
 * The pinned manifest is bundled with Horizon's preparer root
 * (`<root>/.local/minecraft/<version>/manifest.json`); using it — not Mojang's current republish —
 * is what makes the imported files match Horizon's `research-lock.json`.
 */
internal object HorizonBaseProvisioner {
    suspend fun ensure(
        rootDir: File,
        pinnedManifest: File,
        version: String,
        onProgress: (String) -> Unit,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(pinnedManifest.isFile) { "missing ${pinnedManifest.path}" }
            val manifest = JSONObject(pinnedManifest.readText(Charsets.UTF_8))
            val downloads = manifest.optJSONObject("downloads") ?: JSONObject()

            downloads.optJSONObject("client")?.let { client ->
                val jar = File(rootDir, "versions/$version/$version.jar")
                if (!matches(jar, client.optString("sha1"))) {
                    onProgress("Minecraft $version client")
                    download(client.optString("url"), jar)
                }
            }

            downloads.optJSONObject("server")?.let { server ->
                val jar = File(rootDir, "horizon-server-$version.jar")
                if (!matches(jar, server.optString("sha1"))) {
                    onProgress("Minecraft $version server")
                    download(server.optString("url"), jar)
                }
            }

            val libraries = manifest.optJSONArray("libraries")
            if (libraries != null) {
                for (index in 0 until libraries.length()) {
                    val artifact = libraries.optJSONObject(index)
                        ?.optJSONObject("downloads")
                        ?.optJSONObject("artifact")
                        ?: continue
                    val path = artifact.optString("path")
                    val url = artifact.optString("url")
                    if (path.isBlank() || url.isBlank()) continue
                    val target = File(rootDir, "libraries/$path")
                    if (matches(target, artifact.optString("sha1"))) continue
                    onProgress(path)
                    download(url, target)
                }
            }

            manifest.optJSONObject("assetIndex")?.let { index ->
                val id = index.optString("id")
                val url = index.optString("url")
                if (id.isNotBlank() && url.isNotBlank()) {
                    val target = File(rootDir, "assets/indexes/$id.json")
                    if (!matches(target, index.optString("sha1"))) {
                        onProgress("asset index $id")
                        download(url, target)
                    }
                }
            }
            Unit
        }
    }

    /** Whether [file] exists and its SHA-1 equals [expected] (case-insensitive). */
    private fun matches(file: File, expected: String?): Boolean {
        if (!file.isFile || expected.isNullOrBlank()) return false
        val digest = MessageDigest.getInstance("SHA-1")
        file.inputStream().use { input ->
            val buffer = ByteArray(1 shl 16)
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
            .equals(expected, ignoreCase = true)
    }

    private fun download(url: String, target: File) {
        target.parentFile?.mkdirs()
        val partial = File(target.parentFile, target.name + ".part")
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 60_000
        }
        try {
            connection.inputStream.use { input ->
                partial.outputStream().use { output -> input.copyTo(output) }
            }
        } finally {
            connection.disconnect()
        }
        if (target.exists() && !target.delete()) {
            throw IllegalStateException("cannot replace ${target.path}")
        }
        if (!partial.renameTo(target)) {
            throw IllegalStateException("cannot move ${partial.path} to ${target.path}")
        }
    }
}