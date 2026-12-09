package com.domrei.gameengine

import com.domrei.gameengine.controls.GameControlBindingType
import com.domrei.gameengine.controls.GameControlLayoutIndex
import com.domrei.gameengine.controls.GameControlLayoutSummary
import com.domrei.gameengine.controls.GameControlsCodec
import com.domrei.gameengine.controls.GameControlsStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class GameControlsStoreTest {
    @Test
    fun decodeDocumentParsesButtonsDpadsJoysticksAndLegacyCornerRadius() {
        val raw = """
            {
              "version": 1,
              "buttons": [
                {
                  "id": "btn_attack",
                  "label": "Attack",
                  "x": 0.85,
                  "y": 0.65,
                  "widthDp": 64,
                  "heightDp": 64,
                  "cornerRadiusPercent": 50,
                  "opacity": 0.8,
                  "bindingType": "MOUSE_LEFT",
                  "keyCode": 0,
                  "toggle": false
                },
                {
                  "id": "btn_sneak",
                  "label": "Sneak",
                  "x": 0.2,
                  "y": 0.4,
                  "widthDp": 50,
                  "heightDp": 50,
                  "cornerRadiusDp": 12.5,
                  "bindingType": "KEY",
                  "keyCode": 340,
                  "toggle": true
                }
              ],
              "dpads": [
                {
                  "id": "dpad_main",
                  "x": 0.1,
                  "y": 0.7,
                  "sizeDp": 150,
                  "upKey": 87,
                  "downKey": 83,
                  "leftKey": 65,
                  "rightKey": 68,
                  "centerKey": 340
                }
              ],
              "joysticks": [
                {
                  "id": "joy_move",
                  "x": 0.12,
                  "y": 0.72,
                  "sizeDp": 140,
                  "deadzone": 0.2
                }
              ]
            }
        """.trimIndent()

        val doc = GameControlsCodec.decodeDocument(raw)
        assertEquals(2, doc.buttons.size)
        assertEquals(GameControlBindingType.MOUSE_LEFT, doc.buttons[0].bindingType)
        assertEquals("LMB", GameControlsCodec.labelForBinding(doc.buttons[0].bindingType, 0))
        assertEquals(50f, doc.buttons[1].cornerRadiusPercent, 0.1f)
        assertTrue(doc.buttons[1].isToggle)
        assertEquals(1, doc.dpads.size)
        assertEquals(87, doc.dpads[0].upKeyCode)
        assertEquals(1, doc.joysticks.size)
        assertEquals(0.2f, doc.joysticks[0].deadzoneFraction, 0.001f)
    }

    @Test
    fun indexCodecAndStoreSelectPersistSelectionAcrossProcesses() {
        val tempDir = Files.createTempDirectory("domrei_game_controls_test").toFile()
        try {
            val layouts = listOf(
                GameControlLayoutSummary(id = "layout_default", name = "Default", updatedAt = 100L),
                GameControlLayoutSummary(id = "ctrl_pvp", name = "PvP", updatedAt = 200L),
            )
            File(tempDir, "layout_default.json").writeText("""{"buttons":[{"id":"b1","label":"Jump","keyCode":32}]}""")
            File(tempDir, "ctrl_pvp.json").writeText("""{"buttons":[{"id":"b2","label":"Hit","bindingType":"MOUSE_LEFT"}]}""")
            File(tempDir, GameControlsStore.INDEX_FILE_NAME).writeText(
                GameControlsCodec.encodeIndex(
                    GameControlLayoutIndex(selectedLayoutId = "layout_default", layouts = layouts),
                ),
            )

            val store = GameControlsStore(tempDir)
            val initial = store.loadIndex()
            assertEquals("layout_default", initial.selectedLayoutId)
            assertEquals(2, initial.layouts.size)
            assertEquals("Jump", store.loadDocument(initial.selectedLayoutId).buttons.single().label)

            val switched = store.selectLayout("ctrl_pvp")
            assertEquals("ctrl_pvp", switched.selectedLayoutId)
            val reloadedRaw = File(tempDir, GameControlsStore.INDEX_FILE_NAME).readText()
            val decoded = GameControlsCodec.decodeIndex(reloadedRaw)
            assertNotNull(decoded)
            assertEquals("ctrl_pvp", decoded!!.selectedLayoutId)
            assertEquals(
                GameControlBindingType.MOUSE_LEFT,
                store.loadDocument("ctrl_pvp").buttons.single().bindingType,
            )
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun findNearestBoxIndexResolvesGapOrOutOfBoundsPointsToClosestDPadCell() {
        // 3x3 cross cells: UP(1,0), LEFT(0,1), RIGHT(2,1), DOWN(1,2)
        val lefts = floatArrayOf(50f, 0f, 100f, 50f)
        val tops = floatArrayOf(0f, 50f, 50f, 100f)
        val rights = floatArrayOf(90f, 40f, 140f, 90f)
        val bottoms = floatArrayOf(40f, 90f, 90f, 140f)

        assertEquals(0, GameControlsCodec.findNearestBoxIndex(70f, 43f, lefts, tops, rights, bottoms))
        assertEquals(1, GameControlsCodec.findNearestBoxIndex(-5f, 70f, lefts, tops, rights, bottoms))
        assertEquals(2, GameControlsCodec.findNearestBoxIndex(160f, 65f, lefts, tops, rights, bottoms))
        assertEquals(3, GameControlsCodec.findNearestBoxIndex(70f, 155f, lefts, tops, rights, bottoms))
        assertEquals(-1, GameControlsCodec.findNearestBoxIndex(0f, 0f, floatArrayOf(), floatArrayOf(), floatArrayOf(), floatArrayOf()))
    }
}
