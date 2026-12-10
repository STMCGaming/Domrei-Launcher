package com.domrei.launcher

import com.domrei.gameengine.log.EngineLogManager
import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertTrue
import org.junit.Test

class HorizonLogTest {
    @Test
    fun nativeLinesAreMirroredIntoTheSessionLog() {
        val dir = Files.createTempDirectory("horizon-log-test").toFile()
        var latest: File? = null
        try {
            val manager = EngineLogManager(File(dir, "logs"))
            latest = HorizonLog.start(
                logManager = manager,
                instanceName = "Test Instance",
                details = listOf("[Horizon] test detail"),
            )
            val session = requireNotNull(manager.activeSessionLogFile)

            // The native client appends to latest.log after the launcher's header.
            latest.appendText("horizon: android_main, data=/data/user/0/test\n")
            latest.appendText("horizon-prepare: Language assets ready\n")

            val deadline = System.currentTimeMillis() + 5_000L
            while (System.currentTimeMillis() < deadline) {
                val text = runCatching { session.readText() }.getOrDefault("")
                if (text.contains("horizon-prepare: Language assets ready")) break
                Thread.sleep(50L)
            }

            val text = session.readText()
            assertTrue(text, text.contains("=== Horizon native client (Test Instance) ==="))
            assertTrue(text, text.contains("[Horizon] test detail"))
            assertTrue(text, text.contains("horizon: android_main, data=/data/user/0/test"))
            assertTrue(text, text.contains("horizon-prepare: Language assets ready"))
        } finally {
            latest?.let { HorizonLog.stopIf(it) }
            dir.deleteRecursively()
        }
    }

    @Test
    fun activityNotesGoToBothLogs() {
        val dir = Files.createTempDirectory("horizon-log-note-test").toFile()
        var latest: File? = null
        try {
            val manager = EngineLogManager(File(dir, "logs"))
            latest = HorizonLog.start(manager, "Test Instance")
            val session = requireNotNull(manager.activeSessionLogFile)

            HorizonLog.note("activity paused")
            HorizonLog.note("memory trim: running low (10)")

            val deadline = System.currentTimeMillis() + 5_000L
            while (System.currentTimeMillis() < deadline) {
                val text = runCatching { session.readText() }.getOrDefault("")
                if (text.contains("[Horizon] memory trim: running low (10)")) break
                Thread.sleep(50L)
            }

            val latestText = latest.readText()
            assertTrue(latestText, latestText.contains("[Horizon] activity paused"))
            assertTrue(latestText, latestText.contains("[Horizon] memory trim: running low (10)"))
            val sessionText = session.readText()
            assertTrue(sessionText, sessionText.contains("[Horizon] activity paused"))
            assertTrue(
                sessionText,
                sessionText.contains("[Horizon] memory trim: running low (10)"),
            )
        } finally {
            latest?.let { HorizonLog.stopIf(it) }
            dir.deleteRecursively()
        }
    }
}
