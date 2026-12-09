package com.domrei.launcher.minecraft

import com.domrei.launcher.InstanceLoaderType
import com.domrei.launcher.LauncherInstance
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.net.InetAddress
import java.net.ServerSocket
import java.nio.file.Files
import java.security.MessageDigest
import kotlin.concurrent.thread

class MinecraftInstanceManagerTest {

    @Test
    fun verifyAndRepairInstancePassesValidOfflinePackageAndDetectsCorruptClientJar() = runBlocking {
        val tempRoot = Files.createTempDirectory("domrei_verify_test").toFile()
        try {
            val manager = MinecraftInstanceManager(tempRoot)

            val clientBytes = "fake-client-jar-content".toByteArray()
            val clientSha1 = sha1Hex(clientBytes)
            val libBytes = "fake-lib-content".toByteArray()
            val libSha1 = sha1Hex(libBytes)
            val assetBytes = "fake-asset-bytes".toByteArray()
            val assetSha1 = sha1Hex(assetBytes)

            val assetIndexJson = """
                {
                  "objects": {
                    "minecraft/sounds/click.ogg": {
                      "hash": "$assetSha1",
                      "size": ${assetBytes.size}
                    }
                  }
                }
            """.trimIndent().toByteArray()
            val assetIndexSha1 = sha1Hex(assetIndexJson)

            val versionJson = """
                {
                  "id": "1.21.4",
                  "mainClass": "net.minecraft.client.main.Main",
                  "assetIndex": {
                    "id": "1.21.4",
                    "sha1": "$assetIndexSha1",
                    "size": ${assetIndexJson.size},
                    "url": "https://invalid.example.invalid/asset-index.json"
                  },
                  "downloads": {
                    "client": {
                      "sha1": "$clientSha1",
                      "size": ${clientBytes.size},
                      "url": "https://invalid.example.invalid/client.jar"
                    }
                  },
                  "libraries": [
                    {
                      "name": "com.example:helper:1.0.0",
                      "downloads": {
                        "artifact": {
                          "path": "com/example/helper/1.0.0/helper-1.0.0.jar",
                          "sha1": "$libSha1",
                          "size": ${libBytes.size},
                          "url": "https://invalid.example.invalid/helper.jar"
                        }
                      }
                    }
                  ]
                }
            """.trimIndent()

            File(tempRoot, "versions/1.21.4/1.21.4.json").apply {
                parentFile?.mkdirs()
                writeText(versionJson)
            }
            val clientJarFile = File(tempRoot, "versions/1.21.4/1.21.4.jar").apply {
                writeBytes(clientBytes)
            }
            File(tempRoot, "assets/indexes/1.21.4.json").apply {
                parentFile?.mkdirs()
                writeBytes(assetIndexJson)
            }
            File(tempRoot, "libraries/com/example/helper/1.0.0/helper-1.0.0.jar").apply {
                parentFile?.mkdirs()
                writeBytes(libBytes)
            }
            val assetPrefix = assetSha1.substring(0, 2)
            File(tempRoot, "assets/objects/$assetPrefix/$assetSha1").apply {
                parentFile?.mkdirs()
                writeBytes(assetBytes)
            }

            val instance = LauncherInstance(
                id = "test_inst",
                name = "Test 1.21.4",
                mcVersion = "1.21.4",
                loaderType = InstanceLoaderType.VANILLA,
            )

            val updates = mutableListOf<MinecraftInstanceManager.VerifyProgressUpdate>()
            val validResult = manager.verifyAndRepairInstance(instance, includeAssets = true) {
                updates.add(it)
            }
            assertTrue("Expected offline verify to succeed: ${validResult.exceptionOrNull()}", validResult.isSuccess)
            assertTrue("Expected progress updates", updates.isNotEmpty())
            assertTrue("Expected no downloads when files are complete", updates.none { it.isDownloading })
            assertEquals(1f, updates.last().fraction, 0.001f)

            // Corrupt client JAR -> verify must detect the SHA-1 mismatch and fail trying invalid repair URL
            clientJarFile.writeBytes("corrupted-jar".toByteArray())
            val corruptResult = manager.verifyAndRepairInstance(instance, includeAssets = true) {}
            assertTrue("Expected corrupted file check to fail when offline", corruptResult.isFailure)
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun verifyAndRepairInstanceReportsDownloadProgressWhenGameFilesIncomplete() = runBlocking {
        val tempRoot = Files.createTempDirectory("domrei_repair_dl_test").toFile()
        val clientBytes = ByteArray(48 * 1024) { (it % 251).toByte() }
        val libBytes = ByteArray(24 * 1024) { ((it * 7) % 241).toByte() }
        val assetBytes = "valid-local-asset".toByteArray()
        val clientSha1 = sha1Hex(clientBytes)
        val libSha1 = sha1Hex(libBytes)
        val assetSha1 = sha1Hex(assetBytes)

        val server = ServerSocket(0, 16, InetAddress.getLoopbackAddress())
        val serverThread = thread(isDaemon = true) {
            while (!server.isClosed) {
                val socket = runCatching { server.accept() }.getOrNull() ?: break
                thread(isDaemon = true) {
                    socket.use { s ->
                        val reader = s.getInputStream().bufferedReader()
                        val requestLine = reader.readLine().orEmpty()
                        while (true) {
                            val header = reader.readLine() ?: break
                            if (header.isEmpty()) break
                        }
                        val path = requestLine.split(" ").getOrNull(1).orEmpty()
                        val payload = when (path) {
                            "/client.jar" -> clientBytes
                            "/helper.jar" -> libBytes
                            else -> null
                        }
                        val out = s.getOutputStream()
                        if (payload != null) {
                            val headers = "HTTP/1.1 200 OK\r\nContent-Length: ${payload.size}\r\nConnection: close\r\n\r\n"
                            out.write(headers.toByteArray(Charsets.US_ASCII))
                            out.write(payload)
                        } else {
                            out.write("HTTP/1.1 404 Not Found\r\nContent-Length: 0\r\nConnection: close\r\n\r\n".toByteArray(Charsets.US_ASCII))
                        }
                        out.flush()
                    }
                }
            }
        }
        val baseUrl = "http://${server.inetAddress.hostAddress}:${server.localPort}"

        try {
            val manager = MinecraftInstanceManager(tempRoot)
            val assetIndexJson = """
                {
                  "objects": {
                    "minecraft/sounds/click.ogg": {
                      "hash": "$assetSha1",
                      "size": ${assetBytes.size}
                    }
                  }
                }
            """.trimIndent().toByteArray()
            val assetIndexSha1 = sha1Hex(assetIndexJson)

            val versionJson = """
                {
                  "id": "1.21.4",
                  "mainClass": "net.minecraft.client.main.Main",
                  "assetIndex": {
                    "id": "1.21.4",
                    "sha1": "$assetIndexSha1",
                    "size": ${assetIndexJson.size},
                    "url": "$baseUrl/asset-index.json"
                  },
                  "downloads": {
                    "client": {
                      "sha1": "$clientSha1",
                      "size": ${clientBytes.size},
                      "url": "$baseUrl/client.jar"
                    }
                  },
                  "libraries": [
                    {
                      "name": "com.example:helper:1.0.0",
                      "downloads": {
                        "artifact": {
                          "path": "com/example/helper/1.0.0/helper-1.0.0.jar",
                          "sha1": "$libSha1",
                          "size": ${libBytes.size},
                          "url": "$baseUrl/helper.jar"
                        }
                      }
                    }
                  ]
                }
            """.trimIndent()

            File(tempRoot, "versions/1.21.4/1.21.4.json").apply {
                parentFile?.mkdirs()
                writeText(versionJson)
            }
            File(tempRoot, "assets/indexes/1.21.4.json").apply {
                parentFile?.mkdirs()
                writeBytes(assetIndexJson)
            }
            // Leave client JAR missing and write corrupted helper lib; only asset is intact
            File(tempRoot, "libraries/com/example/helper/1.0.0/helper-1.0.0.jar").apply {
                parentFile?.mkdirs()
                writeBytes("corrupt-lib".toByteArray())
            }
            val assetPrefix = assetSha1.substring(0, 2)
            File(tempRoot, "assets/objects/$assetPrefix/$assetSha1").apply {
                parentFile?.mkdirs()
                writeBytes(assetBytes)
            }

            val instance = LauncherInstance(
                id = "test_repair",
                name = "Repair 1.21.4",
                mcVersion = "1.21.4",
                loaderType = InstanceLoaderType.VANILLA,
            )

            val updates = mutableListOf<MinecraftInstanceManager.VerifyProgressUpdate>()
            val repairResult = manager.verifyAndRepairInstance(instance, includeAssets = true) {
                updates.add(it)
            }
            assertTrue("Expected repair to succeed: ${repairResult.exceptionOrNull()}", repairResult.isSuccess)
            val downloadUpdates = updates.filter { it.isDownloading }
            assertTrue("Expected download progress updates for incomplete files", downloadUpdates.isNotEmpty())
            val finalDownload = downloadUpdates.last()
            assertEquals(2, finalDownload.missingFilesCount)
            assertEquals(2, finalDownload.completedFilesCount)
            assertEquals(1f, finalDownload.fraction, 0.001f)
            assertTrue("Expected positive totalDownloadMb", finalDownload.totalDownloadMb > 0f)
            assertEquals(clientSha1, MinecraftInstanceManager.computeSha1(File(tempRoot, "versions/1.21.4/1.21.4.jar")))
            assertEquals(libSha1, MinecraftInstanceManager.computeSha1(File(tempRoot, "libraries/com/example/helper/1.0.0/helper-1.0.0.jar")))
            assertFalse(updates.any { !it.isDownloading && it.fraction >= 1f })
        } finally {
            server.close()
            serverThread.interrupt()
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun verifyAndRepairInstancePreservesCompatibilityPatchedJarsWithValidMarker() = runBlocking {
        val tempRoot = Files.createTempDirectory("domrei_patched_lib_verify_test").toFile()
        try {
            val manager = MinecraftInstanceManager(tempRoot)

            val clientBytes = "client-jar-bytes".toByteArray()
            val clientSha1 = sha1Hex(clientBytes)
            val upstreamLibBytes = "unpatched-upstream-lib".toByteArray()
            val upstreamLibSha1 = sha1Hex(upstreamLibBytes)
            val patchedLibBytes = "domrei-android-patched-lib-content".toByteArray()
            val patchedLibSha1 = sha1Hex(patchedLibBytes)
            val assetBytes = "asset-bytes".toByteArray()
            val assetSha1 = sha1Hex(assetBytes)

            val assetIndexJson = """
                {
                  "objects": {
                    "minecraft/sounds/click.ogg": {
                      "hash": "$assetSha1",
                      "size": ${assetBytes.size}
                    }
                  }
                }
            """.trimIndent().toByteArray()
            val assetIndexSha1 = sha1Hex(assetIndexJson)

            val versionJson = """
                {
                  "id": "1.21.11",
                  "mainClass": "net.minecraft.client.main.Main",
                  "assetIndex": {
                    "id": "1.21.11",
                    "sha1": "$assetIndexSha1",
                    "size": ${assetIndexJson.size},
                    "url": "https://invalid.example.invalid/asset-index.json"
                  },
                  "downloads": {
                    "client": {
                      "sha1": "$clientSha1",
                      "size": ${clientBytes.size},
                      "url": "https://invalid.example.invalid/client.jar"
                    }
                  },
                  "libraries": [
                    {
                      "name": "com.mojang:text2speech:1.18.11",
                      "downloads": {
                        "artifact": {
                          "path": "com/mojang/text2speech/1.18.11/text2speech-1.18.11.jar",
                          "sha1": "$upstreamLibSha1",
                          "size": ${upstreamLibBytes.size},
                          "url": "https://invalid.example.invalid/text2speech.jar"
                        }
                      }
                    }
                  ]
                }
            """.trimIndent()

            File(tempRoot, "versions/1.21.11/1.21.11.json").apply {
                parentFile?.mkdirs()
                writeText(versionJson)
            }
            File(tempRoot, "versions/1.21.11/1.21.11.jar").writeBytes(clientBytes)
            File(tempRoot, "assets/indexes/1.21.11.json").apply {
                parentFile?.mkdirs()
                writeBytes(assetIndexJson)
            }
            val patchedJarFile = File(
                tempRoot,
                "libraries/com/mojang/text2speech/1.18.11/text2speech-1.18.11.jar"
            ).apply {
                parentFile?.mkdirs()
                writeBytes(patchedLibBytes)
            }
            val markerFile = File(patchedJarFile.parentFile, "text2speech-1.18.11.jar.domrei_patch_v9").apply {
                writeText("domrei_patch_v9:$patchedLibSha1")
            }
            val assetPrefix = assetSha1.substring(0, 2)
            File(tempRoot, "assets/objects/$assetPrefix/$assetSha1").apply {
                parentFile?.mkdirs()
                writeBytes(assetBytes)
            }

            val instance = LauncherInstance(
                id = "test_patched",
                name = "Test 1.21.11",
                mcVersion = "1.21.11",
                loaderType = InstanceLoaderType.VANILLA,
            )

            // Valid Domrei-patched jar + matching marker must pass verification without re-downloading
            val validUpdates = mutableListOf<MinecraftInstanceManager.VerifyProgressUpdate>()
            val okResult = manager.verifyAndRepairInstance(instance, includeAssets = true) {
                validUpdates.add(it)
            }
            assertTrue("Expected patched library verify to succeed: ${okResult.exceptionOrNull()}", okResult.isSuccess)
            assertTrue("Expected no re-downloads for patched library", validUpdates.none { it.isDownloading })
            assertEquals(patchedLibSha1, MinecraftInstanceManager.computeSha1(patchedJarFile))

            // Legacy/invalid marker ("1") or tampered jar bytes must fail verification
            markerFile.writeText("1")
            val staleMarkerResult = manager.verifyAndRepairInstance(instance, includeAssets = true) {}
            assertTrue("Expected stale legacy marker without SHA-1 to fail offline verification", staleMarkerResult.isFailure)

            markerFile.writeText("domrei_patch_v9:$patchedLibSha1")
            patchedJarFile.writeBytes("tampered-jar-bytes".toByteArray())
            val tamperedResult = manager.verifyAndRepairInstance(instance, includeAssets = true) {}
            assertTrue("Expected tampered patched jar to fail offline verification", tamperedResult.isFailure)
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun horizonInstancePersistsAndReloadsWithItsLoaderType() {
        val tempRoot = Files.createTempDirectory("domrei_horizon_persist_test").toFile()
        try {
            val manager = MinecraftInstanceManager(tempRoot)
            val instance = LauncherInstance(
                id = "inst_horizon_26_3",
                name = "Horizon 26.3",
                mcVersion = "26.3",
                loaderType = InstanceLoaderType.HORIZON,
                loaderVersion = null,
                versionJsonPath = "versions/26.3/26.3.json",
                clientJarPath = "versions/26.3/26.3.jar",
                assetIndexId = "26.3",
                mainClass = "net.minecraft.client.main.Main",
            )
            manager.saveInstance(instance)

            val reloaded = manager.loadInstances()
            assertEquals(1, reloaded.size)
            val horizon = reloaded.first()
            assertEquals(InstanceLoaderType.HORIZON, horizon.loaderType)
            assertEquals("Horizon 26.3", horizon.name)
            assertEquals("26.3", horizon.mcVersion)
            assertNull("Horizon has no Java mod-loader version", horizon.loaderVersion)
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    private fun sha1Hex(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-1").digest(bytes).joinToString("") { "%02x".format(it) }
}
