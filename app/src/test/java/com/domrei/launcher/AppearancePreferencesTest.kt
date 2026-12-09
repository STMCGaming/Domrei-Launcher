package com.domrei.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppearancePreferencesTest {
    @Test
    fun cleanBackgroundDisplayNameStripsPathsExtensionsAndDeduplicates() {
        assertEquals(
            "cherry_hills",
            AppearancePreferences.cleanBackgroundDisplayName(
                rawName = "content://downloads/cherry_hills.png",
                fallbackName = "Image",
                existingNames = emptyList(),
            ),
        )
        assertEquals(
            "Video",
            AppearancePreferences.cleanBackgroundDisplayName(
                rawName = "   ",
                fallbackName = "Video",
                existingNames = emptyList(),
            ),
        )
        assertEquals(
            "Sunset (2)",
            AppearancePreferences.cleanBackgroundDisplayName(
                rawName = "Sunset.mp4",
                fallbackName = "Video",
                existingNames = listOf("sunset", "Night"),
            ),
        )
        assertEquals(
            "Sunset (3)",
            AppearancePreferences.cleanBackgroundDisplayName(
                rawName = "Sunset.png",
                fallbackName = "Image",
                existingNames = listOf("Sunset", "sunset (2)"),
            ),
        )
    }

    @Test
    fun customBackgroundsJsonRoundTripsAndSkipsMalformedEntries() {
        val entries = listOf(
            AppearancePreferences.StoredCustomBackground(
                id = "bg_1",
                name = "Mountains",
                type = "image",
                path = "/data/user/0/com.domrei.launcher/files/backgrounds/bg1.png",
            ),
            AppearancePreferences.StoredCustomBackground(
                id = "bg_2",
                name = "RainLoop",
                type = "video",
                path = "/data/user/0/com.domrei.launcher/files/backgrounds/bg2.mp4",
            ),
        )
        val encoded = AppearancePreferences.encodeCustomBackgroundsJson(entries)
        val decoded = AppearancePreferences.parseCustomBackgroundsJson(encoded)
        assertEquals(entries, decoded)

        val partialJson = """
            [
              {"id":"bg_ok","name":"Sky","type":"gif","path":"/tmp/sky.gif"},
              {"id":"","name":"MissingId","type":"image","path":"/tmp/a.png"},
              "invalid"
            ]
        """.trimIndent()
        val parsedPartial = AppearancePreferences.parseCustomBackgroundsJson(partialJson)
        assertEquals(1, parsedPartial.size)
        assertEquals("bg_ok", parsedPartial[0].id)
        assertTrue(AppearancePreferences.parseCustomBackgroundsJson("").isEmpty())
    }
}
