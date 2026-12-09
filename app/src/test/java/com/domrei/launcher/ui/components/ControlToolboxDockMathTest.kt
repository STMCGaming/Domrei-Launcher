package com.domrei.launcher.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ControlToolboxDockMathTest {
    @Test
    fun nearestDockAnchorSnapsToClosestOfFourEdges() {
        val width = 2400f
        val height = 1080f

        val left = ControlToolboxDockMath.computeNearestDockAnchor(Offset(80f, 540f), width, height)
        assertEquals(ToolboxEdge.LEFT, left.edge)
        assertEquals(0.5f, left.edgeFraction, 0.01f)

        val right = ControlToolboxDockMath.computeNearestDockAnchor(Offset(2330f, 540f), width, height)
        assertEquals(ToolboxEdge.RIGHT, right.edge)
        assertEquals(0.5f, right.edgeFraction, 0.01f)

        val top = ControlToolboxDockMath.computeNearestDockAnchor(Offset(1200f, 60f), width, height)
        assertEquals(ToolboxEdge.TOP, top.edge)
        assertEquals(0.5f, top.edgeFraction, 0.01f)

        val bottom = ControlToolboxDockMath.computeNearestDockAnchor(Offset(1200f, 1020f), width, height)
        assertEquals(ToolboxEdge.BOTTOM, bottom.edge)
        assertEquals(0.5f, bottom.edgeFraction, 0.01f)
    }

    @Test
    fun edgeFractionIsClampedAwayFromExtremeCorners() {
        val topCorner = ControlToolboxDockMath.computeNearestDockAnchor(Offset(20f, 5f), 2400f, 1080f)
        assertTrue(topCorner.edgeFraction >= ControlToolboxDockMath.MIN_EDGE_FRACTION)

        val bottomCorner = ControlToolboxDockMath.computeNearestDockAnchor(Offset(2380f, 1078f), 2400f, 1080f)
        assertTrue(bottomCorner.edgeFraction <= ControlToolboxDockMath.MAX_EDGE_FRACTION)
    }

    @Test
    fun outwardSwipesMatchEachDockedEdge() {
        val threshold = 40f

        assertTrue(ControlToolboxDockMath.isOutwardSwipe(ToolboxEdge.LEFT, Offset(-60f, 0f), threshold))
        assertTrue(ControlToolboxDockMath.isOutwardSwipe(ToolboxEdge.RIGHT, Offset(60f, 0f), threshold))
        assertTrue(ControlToolboxDockMath.isOutwardSwipe(ToolboxEdge.TOP, Offset(0f, -65f), threshold))
        assertTrue(ControlToolboxDockMath.isOutwardSwipe(ToolboxEdge.BOTTOM, Offset(0f, 65f), threshold))
    }

    @Test
    fun handleAndPanelPositionsStayInsideViewportBounds() {
        val handleSize = IntSize(60, 240)
        val panelSize = IntSize(600, 360)
        val screenW = 2400f
        val screenH = 1080f

        for (edge in ToolboxEdge.entries) {
            for (frac in listOf(0f, 0.5f, 1f)) {
                val anchor = ToolboxAnchor(edge, frac)
                val hPos = ControlToolboxDockMath.computeHandleTopLeftPx(anchor, handleSize, screenW, screenH)
                assertTrue(hPos.x in 0f..(screenW - handleSize.width))
                assertTrue(hPos.y in 0f..(screenH - handleSize.height))

                val pPos = ControlToolboxDockMath.computePanelTopLeftPx(
                    anchor = anchor,
                    panelSizePx = panelSize,
                    screenWidthPx = screenW,
                    screenHeightPx = screenH,
                    edgeGapPx = 24f,
                    safeMarginPx = 20f,
                )
                assertTrue(pPos.x in 20f..(screenW - panelSize.width - 20f))
                assertTrue(pPos.y in 20f..(screenH - panelSize.height - 20f))
            }
        }
    }

    @Test
    fun morphingEdgeShapeClampsNegativeSpringOvershootWithoutCrashing() {
        val density = Density(2f)
        for (edge in ToolboxEdge.entries) {
            val shape = morphingEdgeShape(
                edge = edge,
                outerCorner = (-2.5).dp,
                innerCorner = (-0.5).dp,
            )
            shape.createOutline(Size(120f, 120f), LayoutDirection.Ltr, density)
        }
    }

    @Test
    fun hitRectBoundsCoverAllFourEdgesCleanly() {
        val screenW = 2400f
        val screenH = 1080f
        val verticalHit = IntSize(168, 324)
        val horizontalHit = IntSize(324, 168)

        val leftRect = ControlToolboxDockMath.computeHitRectBoundsPx(ToolboxAnchor(ToolboxEdge.LEFT, 0.5f), verticalHit, screenW, screenH)
        assertTrue(leftRect.contains(Offset(40f, 540f)))

        val rightRect = ControlToolboxDockMath.computeHitRectBoundsPx(ToolboxAnchor(ToolboxEdge.RIGHT, 0.5f), verticalHit, screenW, screenH)
        assertTrue(rightRect.contains(Offset(2350f, 540f)))

        val topRect = ControlToolboxDockMath.computeHitRectBoundsPx(ToolboxAnchor(ToolboxEdge.TOP, 0.5f), horizontalHit, screenW, screenH)
        assertTrue(topRect.contains(Offset(1200f, 30f)))

        val bottomRect = ControlToolboxDockMath.computeHitRectBoundsPx(ToolboxAnchor(ToolboxEdge.BOTTOM, 0.5f), horizontalHit, screenW, screenH)
        assertTrue(bottomRect.contains(Offset(1200f, 1040f)))
    }
}
