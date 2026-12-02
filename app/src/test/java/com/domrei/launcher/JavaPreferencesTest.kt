package com.domrei.launcher

import com.domrei.gameengine.JvmGcMode
import com.domrei.gameengine.runtime.JavaRuntimeVersion
import com.domrei.gameengine.runtime.RuntimeAbi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class JavaPreferencesTest {

    @Test
    fun `defaults enable automatic runtime selection with JRE 21 fallback`() {
        assertTrue(JavaPreferences.DEFAULT_AUTO_SELECT_RUNTIME)
        assertEquals(JavaRuntimeVersion.JRE_21, JavaPreferences.DEFAULT_RUNTIME)
        assertEquals(JvmGcMode.G1_TUNED, JavaPreferences.DEFAULT_GC_MODE)
        assertEquals(JvmGcMode.ZGC, JvmGcMode.fromId("zgc"))
        assertEquals(JvmGcMode.G1_TUNED, JvmGcMode.fromId("invalid_gc"))
        assertEquals(JavaRuntimeVersion.JRE_21, JavaPreferences.parseStoredRuntime(null))
        assertEquals(JavaRuntimeVersion.JRE_21, JavaPreferences.parseStoredRuntime("unknown-jre"))
    }

    @Test
    fun `parseStoredRuntime restores known OpenJDK runtime identifiers`() {
        assertEquals(JavaRuntimeVersion.JRE_8, JavaPreferences.parseStoredRuntime("jre-8"))
        assertEquals(JavaRuntimeVersion.JRE_17, JavaPreferences.parseStoredRuntime("jre-17"))
        assertEquals(JavaRuntimeVersion.JRE_21, JavaPreferences.parseStoredRuntime("jre-21"))
        assertEquals(JavaRuntimeVersion.JRE_25, JavaPreferences.parseStoredRuntime("jre-25"))
    }

    @Test
    fun `resolvePreferredRuntime omits manual override only when auto select is active`() {
        assertNull(
            JavaPreferences.resolvePreferredRuntime(
                autoSelectRuntime = true,
                selectedRuntime = JavaRuntimeVersion.JRE_17,
            ),
        )
        assertEquals(
            JavaRuntimeVersion.JRE_17,
            JavaPreferences.resolvePreferredRuntime(
                autoSelectRuntime = false,
                selectedRuntime = JavaRuntimeVersion.JRE_17,
            ),
        )
    }

    @Test
    fun `computeMemoryBounds scales dynamically by device ram and respects 32bit limit`() {
        val low2Gb = JavaPreferences.computeMemoryBounds(totalDeviceRamMb = 2048, is64Bit = true)
        val mid4Gb = JavaPreferences.computeMemoryBounds(totalDeviceRamMb = 4096, is64Bit = true)
        val high8Gb = JavaPreferences.computeMemoryBounds(totalDeviceRamMb = 8192, is64Bit = true)
        val high12Gb = JavaPreferences.computeMemoryBounds(totalDeviceRamMb = 12288, is64Bit = true)
        val arm32With4Gb = JavaPreferences.computeMemoryBounds(totalDeviceRamMb = 4096, is64Bit = false)

        assertTrue(low2Gb.maxMemoryMb < mid4Gb.maxMemoryMb)
        assertTrue(mid4Gb.maxMemoryMb < high8Gb.maxMemoryMb)
        assertTrue(high8Gb.maxMemoryMb < high12Gb.maxMemoryMb)
        assertTrue(high8Gb.recommendedMemoryMb in high8Gb.minMemoryMb..high8Gb.maxMemoryMb)
        assertEquals(0, (high8Gb.maxMemoryMb - high8Gb.minMemoryMb) % high8Gb.stepMb)

        assertFalse(arm32With4Gb.is64Bit)
        assertEquals(JavaPreferences.BIT32_MAX_MEMORY_MB, arm32With4Gb.maxMemoryMb)
        assertTrue(JavaPreferences.is64BitAbi(RuntimeAbi.ARM64))
        assertFalse(JavaPreferences.is64BitAbi(RuntimeAbi.ARM32))
    }

    @Test
    fun `snapMemoryMb and resolveMinMemoryMb keep heap sizes aligned and valid`() {
        val bounds = JavaPreferences.computeMemoryBounds(totalDeviceRamMb = 8192, is64Bit = true)
        assertEquals(bounds.minMemoryMb, JavaPreferences.snapMemoryMb(64, bounds))
        assertEquals(bounds.maxMemoryMb, JavaPreferences.snapMemoryMb(99999, bounds))
        assertEquals(2048, JavaPreferences.snapMemoryMb(2050, bounds))

        assertEquals(256, JavaPreferences.resolveMinMemoryMb(256))
        assertEquals(512, JavaPreferences.resolveMinMemoryMb(3072))
    }

    @Test
    fun `parseJvmArguments preserves quoted arguments and ignores blank whitespace`() {
        assertTrue(JavaPreferences.parseJvmArguments("   \n\t ").isEmpty())
        val parsed = JavaPreferences.parseJvmArguments(
            "-XX:+UseZGC  -Ddomrei.note=\"hello world\" -Dpath='some dir/file' -Dfml.ignore=true",
        )
        assertEquals(
            listOf(
                "-XX:+UseZGC",
                "-Ddomrei.note=hello world",
                "-Dpath=some dir/file",
                "-Dfml.ignore=true",
            ),
            parsed,
        )
    }
}
