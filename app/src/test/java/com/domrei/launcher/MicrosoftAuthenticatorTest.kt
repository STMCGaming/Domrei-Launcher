package com.domrei.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MicrosoftAuthenticatorTest {

    @Test
    fun testLoginUrlFormat() {
        val url = MicrosoftAuthenticator.LOGIN_URL
        assertTrue("URL should point to login.live.com", url.startsWith("https://login.live.com/oauth20_authorize.srf"))
        assertTrue("URL should include client_id", url.contains("client_id=00000000402b5328"))
        assertTrue("URL should request response_type=code", url.contains("response_type=code"))
        assertTrue("URL should request xboxlive scope", url.contains("scope=service%3A%3Auser.auth.xboxlive.com%3A%3AMBI_SSL"))
    }

    @Test
    fun testIsRedirectUrl() {
        assertTrue(
            MicrosoftAuthenticator.isRedirectUrl("https://login.live.com/oauth20_desktop.srf?code=M.R3_BL2.abcdef"),
        )
        assertTrue(
            MicrosoftAuthenticator.isRedirectUrl("ms-xal-00000000402b5328://auth?code=test_code"),
        )
        assertFalse(
            MicrosoftAuthenticator.isRedirectUrl("https://login.live.com/ppsecure/post.srf"),
        )
        assertFalse(
            MicrosoftAuthenticator.isRedirectUrl("https://account.microsoft.com"),
        )
    }

    @Test
    fun testExtractCode() {
        val code = MicrosoftAuthenticator.extractCode("https://login.live.com/oauth20_desktop.srf?code=M.C123456_XYZ")
        assertEquals("M.C123456_XYZ", code)

        val noCode = MicrosoftAuthenticator.extractCode("https://login.live.com/oauth20_desktop.srf?error=access_denied")
        assertNull(noCode)
    }

    @Test
    fun testParseMinecraftProfileJsonWithCapesAndVariant() {
        val sampleJson = """
            {
              "id": "069a79f444e94726a5befca90e38aaf5",
              "name": "DomreiPlayer",
              "skins": [
                {
                  "id": "skin-1",
                  "state": "ACTIVE",
                  "url": "http://textures.minecraft.net/texture/skin_hash_123",
                  "variant": "SLIM"
                }
              ],
              "capes": [
                {
                  "id": "cape-1",
                  "state": "INACTIVE",
                  "url": "http://textures.minecraft.net/texture/cape_hash_1",
                  "alias": "Migrator"
                },
                {
                  "id": "cape-2",
                  "state": "ACTIVE",
                  "url": "https://textures.minecraft.net/texture/cape_hash_2",
                  "alias": "Pan"
                }
              ]
            }
        """.trimIndent()

        val parsed = MicrosoftAuthenticator.parseMinecraftProfileJson(sampleJson)
        assertEquals("DomreiPlayer", parsed.username)
        assertEquals("069a79f4-44e9-4726-a5be-fca90e38aaf5", parsed.uuid)
        assertEquals("https://textures.minecraft.net/texture/skin_hash_123", parsed.skinUrl)
        assertTrue(parsed.isSlim)
        assertEquals("https://textures.minecraft.net/texture/cape_hash_2", parsed.capeUrl)
        assertEquals(2, parsed.capes.size)
        assertEquals("Migrator", parsed.capes[0].alias)
        assertFalse(parsed.capes[0].active)
        assertEquals("Pan", parsed.capes[1].alias)
        assertTrue(parsed.capes[1].active)
    }

    @Test
    fun testBuildSkinUploadMultipartBodyAndErrorExtraction() {
        val fakePng = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47)
        val payload = MicrosoftAuthenticator.buildSkinUploadMultipartBody(
            boundary = "testBoundary",
            variant = "slim",
            pngBytes = fakePng,
        )
        val text = payload.toString(Charsets.ISO_8859_1)
        assertTrue(text.contains("--testBoundary\r\n"))
        assertTrue(text.contains("name=\"variant\"\r\nContent-Type: text/plain; charset=UTF-8\r\n\r\nslim\r\n"))
        assertTrue(text.contains("filename=\"skin.png\"\r\nContent-Type: image/png\r\n\r\n"))
        assertTrue(text.endsWith("--testBoundary--\r\n"))

        assertEquals(
            "Invalid skin image",
            MicrosoftAuthenticator.extractMojangErrorMessage(
                """{"path":"/minecraft/profile/skins","errorMessage":"Invalid skin image"}""",
            ),
        )
        assertNull(
            MicrosoftAuthenticator.extractMojangErrorMessage(
                """{"path":"/minecraft/profile/skins"}""",
            ),
        )
        assertEquals(
            "BAD_REQUEST",
            MicrosoftAuthenticator.extractMojangErrorMessage(
                """{"path":"/minecraft/profile/skins","errorMessage":null,"errorType":"BAD_REQUEST"}""",
            ),
        )
    }
}
