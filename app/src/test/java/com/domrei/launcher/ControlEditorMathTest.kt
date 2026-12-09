package com.domrei.launcher

import androidx.compose.ui.geometry.Offset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ControlEditorMathTest {
    @Test
    fun codecRoundTripsButtonsAndDpadsAndHandlesEmptyJson() {
        val emptyDoc = ControlEditorCodec.decode("{}\n")
        assertTrue(emptyDoc.buttons.isEmpty())
        assertTrue(emptyDoc.dpads.isEmpty())

        val source = ControlLayoutDocument(
            buttons = listOf(
                ControlButtonElement(
                    id = "btn_1",
                    label = "ATK",
                    xFraction = 0.8f,
                    yFraction = 0.65f,
                    widthDp = 64f,
                    heightDp = 64f,
                    cornerRadiusPercent = 50f,
                    opacity = 0.85f,
                    bindingType = ControlBindingType.MOUSE_LEFT,
                    glfwKeyCode = 0,
                    isToggle = false,
                ),
                ControlButtonElement(
                    id = "btn_2",
                    label = "SNEAK",
                    xFraction = 0.25f,
                    yFraction = 0.7f,
                    bindingType = ControlBindingType.KEY,
                    glfwKeyCode = 340,
                    isToggle = true,
                ),
            ),
            dpads = listOf(
                ControlDPadElement(
                    id = "dpad_1",
                    xFraction = 0.1f,
                    yFraction = 0.75f,
                    sizeDp = 160f,
                    cornerRadiusPercent = 25f,
                    opacity = 0.6f,
                    upKeyCode = 87,
                    downKeyCode = 83,
                    leftKeyCode = 65,
                    rightKeyCode = 68,
                    centerKeyCode = 0,
                ),
            ),
        )
        val encoded = ControlEditorCodec.encode(source)
        val decoded = ControlEditorCodec.decode(encoded)
        assertEquals(2, decoded.buttons.size)
        assertEquals("ATK", decoded.buttons[0].label)
        assertEquals(ControlBindingType.MOUSE_LEFT, decoded.buttons[0].bindingType)
        assertEquals(true, decoded.buttons[1].isToggle)
        assertEquals(340, decoded.buttons[1].glfwKeyCode)
        assertEquals(1, decoded.dpads.size)
        assertEquals(160f, decoded.dpads[0].sizeDp, 0.001f)
        assertEquals(0, decoded.dpads[0].centerKeyCode)
    }

    @Test
    fun dragMathClampsInsideCanvasAndPreventsOffscreenPlacement() {
        val (farRightX, farBottomY) = ControlEditorMath.applyDragDeltaPx(
            xFraction = 0.5f,
            yFraction = 0.5f,
            deltaPx = Offset(5000f, 5000f),
            elementWidthPx = 120f,
            elementHeightPx = 120f,
            canvasWidthPx = 1920f,
            canvasHeightPx = 1080f,
        )
        assertEquals(1f, farRightX, 0.001f)
        assertEquals(1f, farBottomY, 0.001f)

        val topLeftMax = ControlEditorMath.computeTopLeftPx(
            xFraction = farRightX,
            yFraction = farBottomY,
            elementWidthPx = 120f,
            elementHeightPx = 120f,
            canvasWidthPx = 1920f,
            canvasHeightPx = 1080f,
        )
        assertEquals(1800f, topLeftMax.x, 0.001f)
        assertEquals(960f, topLeftMax.y, 0.001f)

        val (farLeftX, farTopY) = ControlEditorMath.applyDragDeltaPx(
            xFraction = 0.5f,
            yFraction = 0.5f,
            deltaPx = Offset(-5000f, -5000f),
            elementWidthPx = 120f,
            elementHeightPx = 120f,
            canvasWidthPx = 1920f,
            canvasHeightPx = 1080f,
        )
        assertEquals(0f, farLeftX, 0.001f)
        assertEquals(0f, farTopY, 0.001f)
    }

    @Test
    fun newButtonsAndDpadsStaggerCleanlyInsteadOfStackingIdentically() {
        val b1 = ControlEditorMath.createNewButton(emptyList(), 100L)
        val b2 = ControlEditorMath.createNewButton(listOf(b1), 101L)
        assertFalse(b1.id == b2.id)
        assertTrue(b1.xFraction != b2.xFraction || b1.yFraction != b2.yFraction)

        val d1 = ControlEditorMath.createNewDPad(emptyList(), 200L)
        val d2 = ControlEditorMath.createNewDPad(listOf(d1), 201L)
        assertFalse(d1.id == d2.id)
        assertTrue(d1.xFraction != d2.xFraction || d1.yFraction != d2.yFraction)
    }

    @Test
    fun snapPositionAlignsEdgesAndCentersWithinDistanceAndReportsGuides() {
        val sibling = SnapBoundsPx(left = 500f, top = 300f, width = 100f, height = 100f)
        val canvasW = 1920f
        val canvasH = 1080f
        val elemW = 100f
        val elemH = 100f
        val availX = canvasW - elemW
        val availY = canvasH - elemH

        // Raw top-left at (510, 308): within 16px of sibling (500, 300) left/center/top alignment
        val snapped = ControlEditorMath.snapPosition(
            rawXFraction = 510f / availX,
            rawYFraction = 308f / availY,
            elementWidthPx = elemW,
            elementHeightPx = elemH,
            canvasWidthPx = canvasW,
            canvasHeightPx = canvasH,
            otherBounds = listOf(sibling),
            snapEnabled = true,
            snapDistancePx = 16f,
        )
        assertEquals(500f / availX, snapped.xFraction, 0.0001f)
        assertEquals(300f / availY, snapped.yFraction, 0.0001f)
        assertEquals(-10f, snapped.snapOffsetPx.x, 0.001f)
        assertEquals(-8f, snapped.snapOffsetPx.y, 0.001f)
        assertTrue(snapped.guideX != null && snapped.guideY != null)

        // Adjacent snap: right edge of dragged box near sibling left edge (500) -> dragged left at 400
        val adjacent = ControlEditorMath.snapPosition(
            rawXFraction = 407f / availX,
            rawYFraction = 600f / availY,
            elementWidthPx = elemW,
            elementHeightPx = elemH,
            canvasWidthPx = canvasW,
            canvasHeightPx = canvasH,
            otherBounds = listOf(sibling),
            snapEnabled = true,
            snapDistancePx = 12f,
        )
        assertEquals(400f / availX, adjacent.xFraction, 0.0001f)
        assertEquals(500f, adjacent.guideX!!, 0.001f)
        assertNull(adjacent.guideY)
    }

    @Test
    fun snapPositionIgnoresOutOfRangeTargetsAndDisabledSnap() {
        val sibling = SnapBoundsPx(left = 500f, top = 300f, width = 100f, height = 100f)
        val availX = 1820f
        val availY = 980f

        val outOfRange = ControlEditorMath.snapPosition(
            rawXFraction = 530f / availX,
            rawYFraction = 330f / availY,
            elementWidthPx = 100f,
            elementHeightPx = 100f,
            canvasWidthPx = 1920f,
            canvasHeightPx = 1080f,
            otherBounds = listOf(sibling),
            snapEnabled = true,
            snapDistancePx = 12f,
        )
        assertEquals(530f / availX, outOfRange.xFraction, 0.0001f)
        assertEquals(330f / availY, outOfRange.yFraction, 0.0001f)
        assertEquals(Offset.Zero, outOfRange.snapOffsetPx)
        assertNull(outOfRange.guideX)
        assertNull(outOfRange.guideY)

        val disabled = ControlEditorMath.snapPosition(
            rawXFraction = 505f / availX,
            rawYFraction = 305f / availY,
            elementWidthPx = 100f,
            elementHeightPx = 100f,
            canvasWidthPx = 1920f,
            canvasHeightPx = 1080f,
            otherBounds = listOf(sibling),
            snapEnabled = false,
            snapDistancePx = 24f,
        )
        assertEquals(505f / availX, disabled.xFraction, 0.0001f)
        assertEquals(305f / availY, disabled.yFraction, 0.0001f)
        assertNull(disabled.guideX)
        assertNull(disabled.guideY)
    }

    @Test
    fun snapPositionAppliesSpacingBetweenAdjacentButtonsOnBothSides() {
        val sibling = SnapBoundsPx(left = 500f, top = 300f, width = 100f, height = 100f)
        val availX = 1820f
        val availY = 980f
        val spacing = 16f

        // Dragged button near right side of sibling (600 + 16 = 616); raw left = 620 -> snaps to 616
        val snapRight = ControlEditorMath.snapPosition(
            rawXFraction = 620f / availX,
            rawYFraction = 600f / availY,
            elementWidthPx = 100f,
            elementHeightPx = 100f,
            canvasWidthPx = 1920f,
            canvasHeightPx = 1080f,
            otherBounds = listOf(sibling),
            snapEnabled = true,
            snapDistancePx = 12f,
            snapSpacingPx = spacing,
        )
        assertEquals(616f / availX, snapRight.xFraction, 0.0001f)
        assertEquals(616f, snapRight.guideX!!, 0.001f)

        // Dragged button near left side of sibling (right edge target = 500 - 16 = 484 -> left = 384)
        val snapLeft = ControlEditorMath.snapPosition(
            rawXFraction = 380f / availX,
            rawYFraction = 600f / availY,
            elementWidthPx = 100f,
            elementHeightPx = 100f,
            canvasWidthPx = 1920f,
            canvasHeightPx = 1080f,
            otherBounds = listOf(sibling),
            snapEnabled = true,
            snapDistancePx = 12f,
            snapSpacingPx = spacing,
        )
        assertEquals(384f / availX, snapLeft.xFraction, 0.0001f)
        assertEquals(484f, snapLeft.guideX!!, 0.001f)
    }

    @Test
    fun codecAllowsUnlimitedButtonSizesHighCornerAndFullOpacityRange() {
        val doc = ControlLayoutDocument(
            buttons = listOf(
                ControlButtonElement(
                    id = "btn_big",
                    label = "BIG",
                    xFraction = 0.2f,
                    yFraction = 0.3f,
                    widthDp = 420f,
                    heightDp = 310f,
                    cornerRadiusPercent = 100f,
                    opacity = 0f,
                ),
            ),
            dpads = listOf(
                ControlDPadElement(
                    id = "dpad_big",
                    xFraction = 0.1f,
                    yFraction = 0.4f,
                    sizeDp = 380f,
                    cornerRadiusPercent = 100f,
                    opacity = 0f,
                ),
            ),
        )
        val decoded = ControlEditorCodec.decode(ControlEditorCodec.encode(doc))
        assertEquals(420f, decoded.buttons[0].widthDp, 0.001f)
        assertEquals(310f, decoded.buttons[0].heightDp, 0.001f)
        assertEquals(100f, decoded.buttons[0].cornerRadiusPercent, 0.001f)
        assertEquals(0f, decoded.buttons[0].opacity, 0.001f)
        assertEquals(380f, decoded.dpads[0].sizeDp, 0.001f)
        assertEquals(100f, decoded.dpads[0].cornerRadiusPercent, 0.001f)
        assertEquals(0f, decoded.dpads[0].opacity, 0.001f)

        // Percentage corner radius converts proportionally to shortest side (100% = full circle/pill radius)
        assertEquals(0f, ControlEditorMath.cornerRadiusDpForPercent(120f, 60f, 0f), 0.001f)
        assertEquals(15f, ControlEditorMath.cornerRadiusDpForPercent(120f, 60f, 50f), 0.001f)
        assertEquals(30f, ControlEditorMath.cornerRadiusDpForPercent(120f, 60f, 100f), 0.001f)

        // Legacy dp JSON still migrates cleanly into percent
        val legacyJson = """{"buttons":[{"id":"b","label":"X","x":0.5,"y":0.5,"widthDp":80,"heightDp":40,"cornerRadiusDp":10}]}"""
        val migrated = ControlEditorCodec.decode(legacyJson)
        assertEquals(50f, migrated.buttons[0].cornerRadiusPercent, 0.01f)
    }

    @Test
    fun resizeMathSupportsWidthOnlyHeightOnlyAndRescalePreservingTopLeft() {
        val canvasW = 1920f
        val canvasH = 1080f
        val fixedTopLeft = Offset(200f, 150f)

        val widthOnly = ControlEditorMath.applyResizePx(
            axis = ControlResizeAxis.WIDTH_ONLY,
            startWidthPx = 100f,
            startHeightPx = 50f,
            fixedTopLeftPx = fixedTopLeft,
            dragDeltaPx = Offset(120f, 80f),
            minWidthPx = 16f,
            minHeightPx = 16f,
            canvasWidthPx = canvasW,
            canvasHeightPx = canvasH,
        )
        assertEquals(220f, widthOnly.widthPx, 0.001f)
        assertEquals(50f, widthOnly.heightPx, 0.001f)
        val topLeftAfterW = ControlEditorMath.computeTopLeftPx(
            widthOnly.xFraction,
            widthOnly.yFraction,
            widthOnly.widthPx,
            widthOnly.heightPx,
            canvasW,
            canvasH,
        )
        assertEquals(fixedTopLeft.x, topLeftAfterW.x, 0.01f)
        assertEquals(fixedTopLeft.y, topLeftAfterW.y, 0.01f)

        val heightOnly = ControlEditorMath.applyResizePx(
            axis = ControlResizeAxis.HEIGHT_ONLY,
            startWidthPx = 100f,
            startHeightPx = 50f,
            fixedTopLeftPx = fixedTopLeft,
            dragDeltaPx = Offset(120f, 90f),
            minWidthPx = 16f,
            minHeightPx = 16f,
            canvasWidthPx = canvasW,
            canvasHeightPx = canvasH,
        )
        assertEquals(100f, heightOnly.widthPx, 0.001f)
        assertEquals(140f, heightOnly.heightPx, 0.001f)

        val rescaled = ControlEditorMath.applyResizePx(
            axis = ControlResizeAxis.RESCALE,
            startWidthPx = 100f,
            startHeightPx = 50f,
            fixedTopLeftPx = fixedTopLeft,
            dragDeltaPx = Offset(50f, 25f),
            minWidthPx = 16f,
            minHeightPx = 16f,
            canvasWidthPx = canvasW,
            canvasHeightPx = canvasH,
        )
        assertEquals(150f, rescaled.widthPx, 0.001f)
        assertEquals(75f, rescaled.heightPx, 0.001f)
    }

    @Test
    fun joystickCodecAndCloneElementProduceIndependentOffsetCopies() {
        val j1 = ControlEditorMath.createNewJoystick(emptyList(), 300L)
        val j2 = ControlEditorMath.createNewJoystick(listOf(j1), 301L)
        assertFalse(j1.id == j2.id)

        val btn = ControlEditorMath.createNewButton(emptyList(), 100L)
        val pad = ControlEditorMath.createNewDPad(emptyList(), 200L)
        val doc = ControlLayoutDocument(
            buttons = listOf(btn),
            dpads = listOf(pad),
            joysticks = listOf(j1),
        )

        val decoded = ControlEditorCodec.decode(ControlEditorCodec.encode(doc))
        assertEquals(1, decoded.joysticks.size)
        assertEquals(j1.deadzoneFraction, decoded.joysticks[0].deadzoneFraction, 0.001f)

        val (withClonedBtn, clonedBtnId) = ControlEditorMath.cloneElement(doc, btn.id, 400L)
        assertEquals(2, withClonedBtn.buttons.size)
        assertFalse(clonedBtnId == null)
        assertFalse(btn.id == clonedBtnId)
        assertTrue(withClonedBtn.buttons[1].xFraction != btn.xFraction)

        val (withClonedPad, clonedPadId) = ControlEditorMath.cloneElement(withClonedBtn, pad.id, 401L)
        assertEquals(2, withClonedPad.dpads.size)
        assertFalse(clonedPadId == null)

        val (withClonedJoy, clonedJoyId) = ControlEditorMath.cloneElement(withClonedPad, j1.id, 402L)
        assertEquals(2, withClonedJoy.joysticks.size)
        assertFalse(clonedJoyId == null)
        assertEquals(j1.sizeDp, withClonedJoy.joysticks[1].sizeDp, 0.001f)
    }
}
