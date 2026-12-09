package com.domrei.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ControlLayoutStoreTest {
    @Test
    fun validateControlLayoutNameTrimsAndRejectsBlank() {
        assertNull(ControlLayoutStore.validateControlLayoutName(""))
        assertNull(ControlLayoutStore.validateControlLayoutName("   \n\t "))
        assertEquals("PvP HUD", ControlLayoutStore.validateControlLayoutName("  PvP HUD  "))
    }

    @Test
    fun isControlLayoutNameTakenChecksCaseInsensitivelyAndIgnoresSelf() {
        val layouts = listOf(
            ControlLayout(id = "layout_default", name = "Default"),
            ControlLayout(id = "ctrl_1", name = "Bedwars"),
        )
        assertTrue(ControlLayoutStore.isControlLayoutNameTaken("bedwars", layouts))
        assertTrue(ControlLayoutStore.isControlLayoutNameTaken(" DEFAULT ", layouts))
        assertFalse(
            ControlLayoutStore.isControlLayoutNameTaken(
                candidate = "Bedwars",
                existing = layouts,
                ignoreLayoutId = "ctrl_1",
            ),
        )
        assertFalse(ControlLayoutStore.isControlLayoutNameTaken("Survival", layouts))
    }

    @Test
    fun ensureUniqueLayoutNameAppendsIncrementingSuffixOnCollisions() {
        val existing = listOf("Default", "PvP", "PvP (2)")
        assertEquals("pvp (3)", ControlLayoutStore.ensureUniqueLayoutName("pvp", existing))
        assertEquals("Builder", ControlLayoutStore.ensureUniqueLayoutName("Builder", existing))
        assertEquals("Default (2)", ControlLayoutStore.ensureUniqueLayoutName("Default", existing))
    }

    @Test
    fun parseControlLayoutImportPrefersJsonNameThenFallsBackToFileName() {
        val fromJson = ControlLayoutStore.parseControlLayoutImport(
            jsonText = """{"name":"Speedrun Layout","buttons":[]}""",
            fallbackFileName = "ignored_name.json",
        )
        assertEquals("Speedrun Layout", fromJson.displayName)

        val fromLayoutNameKey = ControlLayoutStore.parseControlLayoutImport(
            jsonText = """{"layoutName":"Skywars"}""",
            fallbackFileName = "backup.json",
        )
        assertEquals("Skywars", fromLayoutNameKey.displayName)

        val fromArrayFileName = ControlLayoutStore.parseControlLayoutImport(
            jsonText = """[{"id":"jump"}]""",
            fallbackFileName = "touch_buttons.json",
        )
        assertEquals("touch_buttons", fromArrayFileName.displayName)
    }

    @Test(expected = IllegalArgumentException::class)
    fun parseControlLayoutImportRejectsNonJsonContent() {
        ControlLayoutStore.parseControlLayoutImport(
            jsonText = "not valid control layout json",
            fallbackFileName = "broken.json",
        )
    }

    @Test
    fun sanitizeFileIdReplacesUnsafePathCharacters() {
        assertEquals(".._.._evil", ControlLayoutStore.sanitizeFileId("../../evil"))
        assertEquals("ctrl_123-abc", ControlLayoutStore.sanitizeFileId("ctrl_123-abc"))
    }
}
