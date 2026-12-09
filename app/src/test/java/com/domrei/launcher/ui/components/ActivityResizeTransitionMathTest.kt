package com.domrei.launcher.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ActivityResizeTransitionMathTest {
    @Test
    fun boundsAndCornersInterpolateMonotonicallyToFullViewport() {
        val viewW = 2400f
        val viewH = 1080f
        val startLeft = 1900f
        val startTop = 880f
        val startW = 360f
        val startH = 112f
        val startCorner = 24f

        val start = ActivityResizeTransitionMath.computeFrame(
            fraction = 0f,
            startLeftPx = startLeft,
            startTopPx = startTop,
            startWidthPx = startW,
            startHeightPx = startH,
            viewportWidthPx = viewW,
            viewportHeightPx = viewH,
            startCornerPx = startCorner,
            isPlaySource = true,
        )
        assertEquals(startLeft, start.left, 0.001f)
        assertEquals(startTop, start.top, 0.001f)
        assertEquals(startW, start.width, 0.001f)
        assertEquals(startH, start.height, 0.001f)
        assertEquals(startCorner, start.cornerRadiusPx, 0.001f)
        assertEquals(0f, start.backdropBlackAlpha, 0.001f)
        assertEquals(1f, start.glassAlpha, 0.001f)
        assertEquals(1f, start.labelAlpha, 0.001f)

        var prevW = start.width
        var prevH = start.height
        var prevCorner = start.cornerRadiusPx
        for (step in 1..20) {
            val f = step / 20f
            val cur = ActivityResizeTransitionMath.computeFrame(
                fraction = f,
                startLeftPx = startLeft,
                startTopPx = startTop,
                startWidthPx = startW,
                startHeightPx = startH,
                viewportWidthPx = viewW,
                viewportHeightPx = viewH,
                startCornerPx = startCorner,
                isPlaySource = true,
            )
            assertTrue("Width must grow monotonically at $f", cur.width >= prevW - 0.001f)
            assertTrue("Height must grow monotonically at $f", cur.height >= prevH - 0.001f)
            assertTrue("Corner must shrink without ballooning at $f", cur.cornerRadiusPx <= prevCorner + 0.001f)
            assertTrue(cur.left >= 0f && cur.right <= viewW)
            assertTrue(cur.top >= 0f && cur.bottom <= viewH)
            prevW = cur.width
            prevH = cur.height
            prevCorner = cur.cornerRadiusPx
        }

        val end = ActivityResizeTransitionMath.computeFrame(
            fraction = 1f,
            startLeftPx = startLeft,
            startTopPx = startTop,
            startWidthPx = startW,
            startHeightPx = startH,
            viewportWidthPx = viewW,
            viewportHeightPx = viewH,
            startCornerPx = startCorner,
            isPlaySource = true,
        )
        assertEquals(0f, end.left, 0.001f)
        assertEquals(0f, end.top, 0.001f)
        assertEquals(viewW, end.right, 0.001f)
        assertEquals(viewH, end.bottom, 0.001f)
        assertEquals(0f, end.cornerRadiusPx, 0.001f)
        assertEquals(1f, end.backdropBlackAlpha, 0.001f)
        assertEquals(0f, end.glassAlpha, 0.001f)
        assertEquals(0f, end.borderAlpha, 0.001f)
        assertEquals(0f, end.auraAlpha, 0.001f)
        assertEquals(0f, end.labelAlpha, 0.001f)
    }

    @Test
    fun secondaryButtonSourceCrossfadesCleanlyAndSuppressesPlayLabel() {
        val frameStart = ActivityResizeTransitionMath.computeFrame(
            fraction = 0f,
            startLeftPx = 420f,
            startTopPx = 310f,
            startWidthPx = 140f,
            startHeightPx = 76f,
            viewportWidthPx = 1920f,
            viewportHeightPx = 1080f,
            startCornerPx = 12f,
            isPlaySource = false,
        )
        assertEquals(0f, frameStart.containerAlpha, 0.001f)
        assertEquals(0f, frameStart.labelAlpha, 0.001f)

        val frameEarly = ActivityResizeTransitionMath.computeFrame(
            fraction = 0.08f,
            startLeftPx = 420f,
            startTopPx = 310f,
            startWidthPx = 140f,
            startHeightPx = 76f,
            viewportWidthPx = 1920f,
            viewportHeightPx = 1080f,
            startCornerPx = 12f,
            isPlaySource = false,
        )
        assertTrue(frameEarly.containerAlpha > 0f && frameEarly.containerAlpha < 1f)
        assertEquals(0f, frameEarly.labelAlpha, 0.001f)

        val frameMid = ActivityResizeTransitionMath.computeFrame(
            fraction = 0.25f,
            startLeftPx = 420f,
            startTopPx = 310f,
            startWidthPx = 140f,
            startHeightPx = 76f,
            viewportWidthPx = 1920f,
            viewportHeightPx = 1080f,
            startCornerPx = 12f,
            isPlaySource = false,
        )
        assertEquals(1f, frameMid.containerAlpha, 0.001f)
        assertEquals(0f, frameMid.labelAlpha, 0.001f)
    }

    @Test
    fun extremeFractionsAndOffscreenOriginClampSafely() {
        val frame = ActivityResizeTransitionMath.computeFrame(
            fraction = -0.5f,
            startLeftPx = -40f,
            startTopPx = 2000f,
            startWidthPx = 200f,
            startHeightPx = 80f,
            viewportWidthPx = 1280f,
            viewportHeightPx = 720f,
            startCornerPx = -5f,
            isPlaySource = true,
        )
        assertEquals(0f, frame.left, 0.001f)
        assertEquals(640f, frame.top, 0.001f)
        assertEquals(0f, frame.cornerRadiusPx, 0.001f)
        assertEquals(1f, frame.containerAlpha, 0.001f)
    }
}
