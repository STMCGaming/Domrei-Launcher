package com.domrei.gameengine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class GameDisplayPreferencesStoreTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun loadReturnsNullUntilPersistedAndPersistsAcrossInstances() {
        val dir = File(tempFolder.root, "display_settings")
        val writerStore = GameDisplayPreferencesStore(dir)
        assertNull(writerStore.loadResolutionScale())

        val saved = writerStore.saveResolutionScale(65)
        assertEquals(65, saved)

        val readerStore = GameDisplayPreferencesStore(dir)
        assertEquals(65, readerStore.loadResolutionScale())
    }

    @Test
    fun saveClampsBoundsAndRecoversFromCorruptJson() {
        val dir = File(tempFolder.root, "display_settings")
        dir.mkdirs()
        File(dir, "display_preferences.json").writeText("{not-valid-json", Charsets.UTF_8)

        val store = GameDisplayPreferencesStore(dir)
        assertNull(store.loadResolutionScale())

        assertEquals(25, store.saveResolutionScale(10))
        assertEquals(25, store.loadResolutionScale())

        assertEquals(100, store.saveResolutionScale(140))
        assertEquals(100, store.loadResolutionScale())
    }
}
