package com.domrei.uicomponents

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DomreiUiDefaultsTest {

    @Test
    fun `square-rounded shape radii remain compact and ordered`() {
        assertTrue(DomreiUiDefaults.IndicatorCornerRadius <= DomreiUiDefaults.BadgeCornerRadius)
        assertTrue(DomreiUiDefaults.BadgeCornerRadius < DomreiUiDefaults.ControlCornerRadius)
        assertTrue(DomreiUiDefaults.ControlCornerRadius < DomreiUiDefaults.ContainerCornerRadius)
        assertTrue(DomreiUiDefaults.ContainerCornerRadius <= 8.dp)
    }

    @Test
    fun `createDomreiUiColors selects high-contrast onAccent and app-aligned secondary accent`() {
        val defaultColors = createDomreiUiColors()
        val darkOnLight = createDomreiUiColors(accentColor = Color.White)
        val lightOnDark = createDomreiUiColors(accentColor = Color(0xFF1E3A8A))

        assertEquals(DomreiUiDefaults.DefaultAccentSecondary, defaultColors.accentSecondary)
        assertEquals(0.24f, defaultColors.surfaceControlSelected.alpha, 0.001f)
        assertEquals(0.42f, defaultColors.borderSelected.alpha, 0.001f)
        assertEquals(Color(0xFF0A1224), darkOnLight.onAccent)
        assertEquals(Color.White, lightOnDark.onAccent)
    }

    @Test
    fun `slider normalization clamps and snaps cleanly`() {
        assertEquals(0f, normalizeSliderFraction(10f, 25f..100f), 0.0001f)
        assertEquals(1f, normalizeSliderFraction(150f, 25f..100f), 0.0001f)
        assertEquals(0.5f, normalizeSliderFraction(50f, 0f..100f), 0.0001f)
        assertEquals(0f, normalizeSliderFraction(5f, 10f..10f), 0.0001f)

        assertEquals(50f, fractionToSliderValue(0.48f, 0f..100f, steps = 1), 0.0001f)
        assertEquals(75f, fractionToSliderValue(0.75f, 0f..100f, steps = 0), 0.0001f)
    }

    @Test
    fun `focus registry tracks active bounds and ignores stale blur`() {
        val registry = DomreiFocusRegistry()
        val firstField = Any()
        val secondField = Any()
        val boundsOne = Rect(0f, 0f, 100f, 40f)
        val boundsTwo = Rect(0f, 60f, 120f, 100f)

        registry.registerFocus(firstField, boundsOne)
        assertEquals(boundsOne, registry.activeBoundsInRoot)

        registry.registerFocus(secondField, boundsTwo)
        registry.clearFocus(firstField)
        assertEquals(boundsTwo, registry.activeBoundsInRoot)

        registry.clearFocus(secondField)
        assertNull(registry.activeBoundsInRoot)
    }

    @Test
    fun `outside tap hides keyboard first when open and clears focus only when closed`() {
        val fieldBounds = Rect(10f, 10f, 200f, 70f)

        assertEquals(
            DomreiOutsideTapAction.NONE,
            resolveOutsideTapAction(null, Offset(50f, 200f), isImeVisible = false),
        )
        assertEquals(
            DomreiOutsideTapAction.NONE,
            resolveOutsideTapAction(fieldBounds, Offset(50f, 30f), isImeVisible = true),
        )
        assertEquals(
            DomreiOutsideTapAction.HIDE_KEYBOARD,
            resolveOutsideTapAction(fieldBounds, Offset(50f, 200f), isImeVisible = true),
        )
        assertEquals(
            DomreiOutsideTapAction.CLEAR_FOCUS,
            resolveOutsideTapAction(fieldBounds, Offset(50f, 200f), isImeVisible = false),
        )
    }
}
