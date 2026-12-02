package com.domrei.launcher

import com.domrei.skinview.SkinModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LabySkinApiTest {
    @Test
    fun parseV3SkinsArrayExtractsActiveAndPreviousSkins() {
        val sampleJson = """
            {
              "uuid": "34e57efa-5783-46c7-a9fc-890296aaba1f",
              "skins": [
                {
                  "active": false,
                  "image_hash": "5506084e4988ca916a93fbda2be76380",
                  "variant": "slim",
                  "created_at": "2024-11-10T09:15:00Z"
                },
                {
                  "active": true,
                  "image_hash": "eec82fd4bb5de917b85499083e9627d8",
                  "variant": "classic",
                  "created_at": "2025-06-15T14:32:00Z"
                },
                {
                  "active": false,
                  "image_hash": "5506084e4988ca916a93fbda2be76380",
                  "variant": "slim"
                }
              ]
            }
        """.trimIndent()

        val parsed = LabySkinApi.parseTexturesJson(sampleJson)
        assertEquals(2, parsed.size)
        assertTrue(parsed[0].isActive)
        assertEquals("eec82fd4bb5de917b85499083e9627d8", parsed[0].imageHash)
        assertEquals(SkinModel.CLASSIC, parsed[0].model)
        assertFalse(parsed[1].isActive)
        assertEquals("5506084e4988ca916a93fbda2be76380", parsed[1].imageHash)
        assertEquals(SkinModel.SLIM, parsed[1].model)
        assertTrue(parsed[1].candidateUrls.contains("https://laby.net/texture/5506084e4988ca916a93fbda2be76380.png"))
    }

    @Test
    fun parseLegacyTexturesSkinArrayWorksCleanly() {
        val legacyJson = """
            {
              "textures": {
                "SKIN": [
                  {
                    "image_hash": "abc123def456",
                    "use_slim": true,
                    "active": false
                  }
                ]
              }
            }
        """.trimIndent()

        val parsed = LabySkinApi.parseTexturesJson(legacyJson)
        assertEquals(1, parsed.size)
        assertEquals("abc123def456", parsed[0].imageHash)
        assertEquals(SkinModel.SLIM, parsed[0].model)
    }

    @Test
    fun parseCraftyPlayerJsonExtractsHistoricalSkinsAndEmbeddedTextures() {
        val craftyJson = """
            {
              "success": true,
              "data": {
                "uuid": "5f8eb73b-25be-4c5a-a50f-d27d65e30ca0",
                "username": "Grian",
                "skins": [
                  {
                    "id": "entry-1",
                    "hash": "hash111",
                    "texture": "iVBORw0KGgo=",
                    "slim": true,
                    "changed_at": "2026-11-10T18:25:37.281+01:00",
                    "banned": false,
                    "deleted_at": null
                  },
                  {
                    "id": "entry-deleted",
                    "hash": "hashDeleted",
                    "texture": "iVBORw0KGgo=",
                    "slim": false,
                    "deleted_at": "2026-10-01T00:00:00Z"
                  },
                  {
                    "id": "entry-2",
                    "hash": "hash222",
                    "texture": "AAAA",
                    "slim": false,
                    "changed_at": "2026-10-10T19:06:01.548+02:00",
                    "banned": false
                  }
                ]
              }
            }
        """.trimIndent()

        val parsed = LabySkinApi.parseCraftyPlayerJson(craftyJson)
        assertEquals(2, parsed.size)
        assertEquals("hash111", parsed[0].imageHash)
        assertEquals(SkinModel.SLIM, parsed[0].model)
        assertEquals("iVBORw0KGgo=", parsed[0].embeddedPngBase64)
        assertFalse(parsed[0].isActive)
        assertEquals("hash222", parsed[1].imageHash)
        assertEquals(SkinModel.CLASSIC, parsed[1].model)
        assertTrue(parsed[1].candidateUrls.contains("https://textures.minecraft.net/texture/hash222"))
    }

    @Test
    fun mergeHistoryItemsCombinesProvidersWithoutDuplicateHashes() {
        val crafty = listOf(
            LabySkinHistoryItem(
                id = "hash1",
                imageHash = "hash1",
                candidateUrls = listOf("https://textures.minecraft.net/texture/hash1"),
                model = SkinModel.AUTO,
                embeddedPngBase64 = "base64skin1",
            ),
        )
        val laby = listOf(
            LabySkinHistoryItem(
                id = "hash1",
                imageHash = "hash1",
                candidateUrls = listOf("https://laby.net/texture/hash1.png"),
                model = SkinModel.SLIM,
                isActive = true,
            ),
            LabySkinHistoryItem(
                id = "hash2",
                imageHash = "hash2",
                candidateUrls = listOf("https://laby.net/texture/hash2.png"),
                model = SkinModel.CLASSIC,
            ),
        )

        val merged = LabySkinApi.mergeHistoryItems(crafty, laby)
        assertEquals(2, merged.size)
        assertEquals("hash1", merged[0].imageHash)
        assertNotNull(merged[0].embeddedPngBase64)
        assertEquals(SkinModel.SLIM, merged[0].model)
        assertTrue(merged[0].isActive)
        assertEquals(2, merged[0].candidateUrls.size)
        assertEquals("hash2", merged[1].imageHash)
    }
}
