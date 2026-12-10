package com.domrei.launcher

import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.file.Files
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class HorizonInputRingTest {
    @Test
    fun textIsSplitIntoCodepointBoundaries() {
        val dir = Files.createTempDirectory("horizon-ring-test").toFile()
        val file = File(dir, "input.mmap")
        val ring = HorizonInputRing(file)
        // ASCII, a two-byte letter, and a four-byte emoji, long enough to need several slots.
        val text = "hello wörld 🌍 again and again and again"
        ring.text(text)

        val bytes = file.readBytes()
        val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        val count = buffer.getInt(0)
        var rebuilt = ""
        for (i in 0 until count) {
            val slot = 64 + i * 24
            assertEquals("slot $i is text", 5, buffer.getInt(slot))
            var end = slot + 4
            while (end < slot + 24 && buffer.get(end).toInt() != 0) end++
            val chunk = bytes.copyOfRange(slot + 4, end)
            // Every chunk is whole UTF-8 on its own, so a codepoint was never cut in half.
            rebuilt += String(chunk, Charsets.UTF_8)
        }
        assertEquals(text, rebuilt)
        // And the pieces really did span more than one slot.
        assertEquals(true, count > 1)
    }

    @Test
    fun backspaceAndEnterAreKeyEvents() {
        val dir = Files.createTempDirectory("horizon-ring-test").toFile()
        val file = File(dir, "input.mmap")
        val ring = HorizonInputRing(file)
        ring.backspace()
        ring.enter()

        val bytes = file.readBytes()
        val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        // Each helper writes a down and an up: backspace then enter.
        assertEquals(4, buffer.getInt(0))
        assertEquals(3, buffer.getInt(64))
        assertEquals(259, buffer.getInt(64 + 4))
        assertEquals(1, buffer.getInt(64 + 12))
        assertEquals(0, buffer.getInt(64 + 24 + 12))
        assertEquals(3, buffer.getInt(64 + 48))
        assertEquals(257, buffer.getInt(64 + 48 + 4))
        assertEquals(1, buffer.getInt(64 + 48 + 12))
    }
}
