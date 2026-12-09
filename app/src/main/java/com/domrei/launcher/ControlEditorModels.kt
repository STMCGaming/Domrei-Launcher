package com.domrei.launcher

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs

/** Input action type triggered by a placed virtual control button. */
enum class ControlBindingType {
    KEY,
    MOUSE_LEFT,
    MOUSE_RIGHT,
    MOUSE_MIDDLE,
}

/** Single selectable key or mouse action in the control property editor. */
@Immutable
data class ControlKeyOption(
    val shortLabel: String,
    val displayName: String,
    val bindingType: ControlBindingType,
    val glfwKeyCode: Int,
)

/** Virtual touch button placed on the control layout editor canvas. */
@Immutable
data class ControlButtonElement(
    val id: String,
    val label: String,
    val xFraction: Float,
    val yFraction: Float,
    val widthDp: Float = 56f,
    val heightDp: Float = 56f,
    val cornerRadiusPercent: Float = 40f,
    val opacity: Float = 0.72f,
    val bindingType: ControlBindingType = ControlBindingType.KEY,
    val glfwKeyCode: Int = 32,
    val isToggle: Boolean = false,
)

/** Virtual 4-way (+ optional center) D-Pad cluster placed on the editor canvas. */
@Immutable
data class ControlDPadElement(
    val id: String,
    val xFraction: Float,
    val yFraction: Float,
    val sizeDp: Float = 156f,
    val cornerRadiusPercent: Float = 40f,
    val opacity: Float = 0.72f,
    val upKeyCode: Int = 87,
    val downKeyCode: Int = 83,
    val leftKeyCode: Int = 65,
    val rightKeyCode: Int = 68,
    val centerKeyCode: Int = 340,
)

/** Virtual analog thumbstick placed on the control layout editor canvas. */
@Immutable
data class ControlJoystickElement(
    val id: String,
    val xFraction: Float,
    val yFraction: Float,
    val sizeDp: Float = 136f,
    val cornerRadiusPercent: Float = 100f,
    val opacity: Float = 0.72f,
    val deadzoneFraction: Float = 0.15f,
)

/** Complete editable control layout document stored inside `<layoutId>.json`. */
@Immutable
data class ControlLayoutDocument(
    val buttons: List<ControlButtonElement> = emptyList(),
    val dpads: List<ControlDPadElement> = emptyList(),
    val joysticks: List<ControlJoystickElement> = emptyList(),
)

/** Standard Minecraft GLFW keycodes and mouse bindings used by the launcher engine. */
object ControlKeyCatalog {
    val keyboardOptions: List<ControlKeyOption> = listOf(
        ControlKeyOption("Space", "Space (Jump)", ControlBindingType.KEY, 32),
        ControlKeyOption("Shift", "Left Shift (Sneak)", ControlBindingType.KEY, 340),
        ControlKeyOption("Ctrl", "Left Ctrl (Sprint)", ControlBindingType.KEY, 341),
        ControlKeyOption("E", "E (Inventory)", ControlBindingType.KEY, 69),
        ControlKeyOption("Q", "Q (Drop)", ControlBindingType.KEY, 81),
        ControlKeyOption("F", "F (Swap Hand)", ControlBindingType.KEY, 70),
        ControlKeyOption("T", "T (Chat)", ControlBindingType.KEY, 84),
        ControlKeyOption("W", "W (Forward)", ControlBindingType.KEY, 87),
        ControlKeyOption("A", "A (Left)", ControlBindingType.KEY, 65),
        ControlKeyOption("S", "S (Back)", ControlBindingType.KEY, 83),
        ControlKeyOption("D", "D (Right)", ControlBindingType.KEY, 68),
        ControlKeyOption("Esc", "Escape", ControlBindingType.KEY, 256),
        ControlKeyOption("Tab", "Tab (Players)", ControlBindingType.KEY, 258),
        ControlKeyOption("F1", "F1 (Hide HUD)", ControlBindingType.KEY, 290),
        ControlKeyOption("F3", "F3 (Debug)", ControlBindingType.KEY, 292),
        ControlKeyOption("F5", "F5 (Camera)", ControlBindingType.KEY, 294),
        ControlKeyOption("C", "C", ControlBindingType.KEY, 67),
        ControlKeyOption("R", "R", ControlBindingType.KEY, 82),
        ControlKeyOption("X", "X", ControlBindingType.KEY, 88),
        ControlKeyOption("Z", "Z", ControlBindingType.KEY, 90),
        ControlKeyOption("1", "Hotbar 1", ControlBindingType.KEY, 49),
        ControlKeyOption("2", "Hotbar 2", ControlBindingType.KEY, 50),
        ControlKeyOption("3", "Hotbar 3", ControlBindingType.KEY, 51),
        ControlKeyOption("4", "Hotbar 4", ControlBindingType.KEY, 52),
        ControlKeyOption("5", "Hotbar 5", ControlBindingType.KEY, 53),
        ControlKeyOption("6", "Hotbar 6", ControlBindingType.KEY, 54),
        ControlKeyOption("7", "Hotbar 7", ControlBindingType.KEY, 55),
        ControlKeyOption("8", "Hotbar 8", ControlBindingType.KEY, 56),
        ControlKeyOption("9", "Hotbar 9", ControlBindingType.KEY, 57),
    )

    val buttonBindingOptions: List<ControlKeyOption> = listOf(
        ControlKeyOption("LMB", "Primary Attack (Left Mouse)", ControlBindingType.MOUSE_LEFT, 0),
        ControlKeyOption("RMB", "Use / Place (Right Mouse)", ControlBindingType.MOUSE_RIGHT, 1),
        ControlKeyOption("MMB", "Pick Block (Middle Mouse)", ControlBindingType.MOUSE_MIDDLE, 2),
    ) + keyboardOptions

    val dpadCenterOptions: List<ControlKeyOption> =
        listOf(ControlKeyOption("None", "None", ControlBindingType.KEY, 0)) + keyboardOptions

    fun shortLabelForKeyCode(glfwKeyCode: Int): String {
        if (glfwKeyCode == 0) return "None"
        return keyboardOptions.firstOrNull { it.glfwKeyCode == glfwKeyCode }?.shortLabel ?: "#$glfwKeyCode"
    }

    fun labelForBinding(type: ControlBindingType, glfwKeyCode: Int): String = when (type) {
        ControlBindingType.MOUSE_LEFT -> "LMB"
        ControlBindingType.MOUSE_RIGHT -> "RMB"
        ControlBindingType.MOUSE_MIDDLE -> "MMB"
        ControlBindingType.KEY -> shortLabelForKeyCode(glfwKeyCode)
    }
}

/** Serializes and deserializes [ControlLayoutDocument] to and from layout JSON files. */
object ControlEditorCodec {
    private const val VERSION = 1

    fun decode(rawJson: String?): ControlLayoutDocument {
        if (rawJson.isNullOrBlank()) return ControlLayoutDocument()
        return runCatching {
            val root = JSONObject(rawJson)
            val buttons = parseButtons(root.optJSONArray("buttons"))
            val dpads = parseDPads(root.optJSONArray("dpads"))
            val joysticks = parseJoysticks(root.optJSONArray("joysticks"))
            ControlLayoutDocument(buttons = buttons, dpads = dpads, joysticks = joysticks)
        }.getOrDefault(ControlLayoutDocument())
    }

    fun encode(document: ControlLayoutDocument): String {
        val root = JSONObject().put("version", VERSION)
        val buttonsArr = JSONArray()
        document.buttons.forEach { btn ->
            buttonsArr.put(
                JSONObject()
                    .put("id", btn.id)
                    .put("label", btn.label)
                    .put("x", btn.xFraction.toDouble())
                    .put("y", btn.yFraction.toDouble())
                    .put("widthDp", btn.widthDp.toDouble())
                    .put("heightDp", btn.heightDp.toDouble())
                    .put("cornerRadiusPercent", btn.cornerRadiusPercent.toDouble())
                    .put("opacity", btn.opacity.toDouble())
                    .put("bindingType", btn.bindingType.name)
                    .put("keyCode", btn.glfwKeyCode)
                    .put("toggle", btn.isToggle),
            )
        }
        val dpadsArr = JSONArray()
        document.dpads.forEach { pad ->
            dpadsArr.put(
                JSONObject()
                    .put("id", pad.id)
                    .put("x", pad.xFraction.toDouble())
                    .put("y", pad.yFraction.toDouble())
                    .put("sizeDp", pad.sizeDp.toDouble())
                    .put("cornerRadiusPercent", pad.cornerRadiusPercent.toDouble())
                    .put("opacity", pad.opacity.toDouble())
                    .put("upKey", pad.upKeyCode)
                    .put("downKey", pad.downKeyCode)
                    .put("leftKey", pad.leftKeyCode)
                    .put("rightKey", pad.rightKeyCode)
                    .put("centerKey", pad.centerKeyCode),
            )
        }
        val joysticksArr = JSONArray()
        document.joysticks.forEach { joy ->
            joysticksArr.put(
                JSONObject()
                    .put("id", joy.id)
                    .put("x", joy.xFraction.toDouble())
                    .put("y", joy.yFraction.toDouble())
                    .put("sizeDp", joy.sizeDp.toDouble())
                    .put("cornerRadiusPercent", joy.cornerRadiusPercent.toDouble())
                    .put("opacity", joy.opacity.toDouble())
                    .put("deadzone", joy.deadzoneFraction.toDouble()),
            )
        }
        root.put("buttons", buttonsArr)
        root.put("dpads", dpadsArr)
        root.put("joysticks", joysticksArr)
        return root.toString(2) + "\n"
    }

    private fun parseButtons(array: JSONArray?): List<ControlButtonElement> {
        if (array == null) return emptyList()
        return buildList(array.length()) {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val id = obj.optString("id").trim().ifEmpty { "btn_$i" }
                val label = obj.optString("label").trim().ifEmpty { "Btn" }
                val bindingName = obj.optString("bindingType")
                val bindingType = ControlBindingType.entries.firstOrNull { it.name == bindingName }
                    ?: ControlBindingType.KEY
                val widthDp = obj.optDouble("widthDp", 56.0).toFloat().coerceAtLeast(8f)
                val heightDp = obj.optDouble("heightDp", 56.0).toFloat().coerceAtLeast(8f)
                add(
                    ControlButtonElement(
                        id = id,
                        label = label,
                        xFraction = obj.optDouble("x", 0.5).toFloat().coerceIn(0f, 1f),
                        yFraction = obj.optDouble("y", 0.5).toFloat().coerceIn(0f, 1f),
                        widthDp = widthDp,
                        heightDp = heightDp,
                        cornerRadiusPercent = decodeCornerPercent(
                            obj = obj,
                            minSideDp = minOf(widthDp, heightDp),
                            defaultPercent = 40f,
                        ),
                        opacity = obj.optDouble("opacity", 0.72).toFloat().coerceIn(0f, 1f),
                        bindingType = bindingType,
                        glfwKeyCode = obj.optInt("keyCode", 32),
                        isToggle = obj.optBoolean("toggle", false),
                    ),
                )
            }
        }
    }

    private fun parseDPads(array: JSONArray?): List<ControlDPadElement> {
        if (array == null) return emptyList()
        return buildList(array.length()) {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val id = obj.optString("id").trim().ifEmpty { "dpad_$i" }
                val sizeDp = obj.optDouble("sizeDp", 156.0).toFloat().coerceAtLeast(24f)
                val approxCellSizeDp = ((sizeDp - 6f) / 3f).coerceAtLeast(14f)
                add(
                    ControlDPadElement(
                        id = id,
                        xFraction = obj.optDouble("x", 0.14).toFloat().coerceIn(0f, 1f),
                        yFraction = obj.optDouble("y", 0.72).toFloat().coerceIn(0f, 1f),
                        sizeDp = sizeDp,
                        cornerRadiusPercent = decodeCornerPercent(
                            obj = obj,
                            minSideDp = approxCellSizeDp,
                            defaultPercent = 40f,
                        ),
                        opacity = obj.optDouble("opacity", 0.72).toFloat().coerceIn(0f, 1f),
                        upKeyCode = obj.optInt("upKey", 87),
                        downKeyCode = obj.optInt("downKey", 83),
                        leftKeyCode = obj.optInt("leftKey", 65),
                        rightKeyCode = obj.optInt("rightKey", 68),
                        centerKeyCode = obj.optInt("centerKey", 340),
                    ),
                )
            }
        }
    }

    private fun parseJoysticks(array: JSONArray?): List<ControlJoystickElement> {
        if (array == null) return emptyList()
        return buildList(array.length()) {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val id = obj.optString("id").trim().ifEmpty { "joy_$i" }
                val sizeDp = obj.optDouble("sizeDp", 136.0).toFloat().coerceAtLeast(24f)
                add(
                    ControlJoystickElement(
                        id = id,
                        xFraction = obj.optDouble("x", 0.14).toFloat().coerceIn(0f, 1f),
                        yFraction = obj.optDouble("y", 0.70).toFloat().coerceIn(0f, 1f),
                        sizeDp = sizeDp,
                        cornerRadiusPercent = decodeCornerPercent(
                            obj = obj,
                            minSideDp = sizeDp,
                            defaultPercent = 100f,
                        ),
                        opacity = obj.optDouble("opacity", 0.72).toFloat().coerceIn(0f, 1f),
                        deadzoneFraction = obj.optDouble("deadzone", 0.15).toFloat().coerceIn(0f, 0.45f),
                    ),
                )
            }
        }
    }

    private fun decodeCornerPercent(
        obj: JSONObject,
        minSideDp: Float,
        defaultPercent: Float,
    ): Float {
        if (obj.has("cornerRadiusPercent")) {
            return obj.optDouble("cornerRadiusPercent", defaultPercent.toDouble())
                .toFloat()
                .coerceIn(0f, 100f)
        }
        if (obj.has("cornerRadiusDp")) {
            val legacyDp = obj.optDouble("cornerRadiusDp", 0.0).toFloat().coerceAtLeast(0f)
            val maxRadiusDp = (minSideDp * 0.5f).coerceAtLeast(1f)
            return ((legacyDp / maxRadiusDp) * 100f).coerceIn(0f, 100f)
        }
        return defaultPercent
    }
}

/** Resize drag mode applied when dragging an editor control resize handle. */
enum class ControlResizeAxis {
    WIDTH_ONLY,
    HEIGHT_ONLY,
    RESCALE,
}

/** Result of applying a resize drag while keeping the element's top-left corner anchored. */
@Immutable
data class ResizeResultPx(
    val widthPx: Float,
    val heightPx: Float,
    val xFraction: Float,
    val yFraction: Float,
)

/** Axis-aligned bounding rectangle of a placed control in editor canvas pixels. */
@Immutable
data class SnapBoundsPx(
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float,
) {
    val right: Float get() = left + width
    val bottom: Float get() = top + height
    val centerX: Float get() = left + width * 0.5f
    val centerY: Float get() = top + height * 0.5f
}

/** Result of snapping a dragged control's raw top-left position against sibling controls. */
@Immutable
data class SnapResult(
    val xFraction: Float,
    val yFraction: Float,
    val snapOffsetPx: Offset,
    val guideX: Float?,
    val guideY: Float?,
)

/** Pure viewport-normalized placement and drag math for placed controls on the editor canvas. */
object ControlEditorMath {
    /**
     * Converts a corner percentage (`0f..100f`, where `100%` yields half the shortest side for a
     * full pill or circle) into effective corner radius in dp.
     */
    fun cornerRadiusDpForPercent(
        widthDp: Float,
        heightDp: Float,
        cornerRadiusPercent: Float,
    ): Float {
        val maxRadiusDp = minOf(widthDp, heightDp).coerceAtLeast(0f) * 0.5f
        return maxRadiusDp * (cornerRadiusPercent.coerceIn(0f, 100f) / 100f)
    }

    fun computeTopLeftPx(
        xFraction: Float,
        yFraction: Float,
        elementWidthPx: Float,
        elementHeightPx: Float,
        canvasWidthPx: Float,
        canvasHeightPx: Float,
    ): Offset {
        val availX = (canvasWidthPx - elementWidthPx).coerceAtLeast(0f)
        val availY = (canvasHeightPx - elementHeightPx).coerceAtLeast(0f)
        return Offset(
            x = xFraction.coerceIn(0f, 1f) * availX,
            y = yFraction.coerceIn(0f, 1f) * availY,
        )
    }

    fun applyDragDeltaPx(
        xFraction: Float,
        yFraction: Float,
        deltaPx: Offset,
        elementWidthPx: Float,
        elementHeightPx: Float,
        canvasWidthPx: Float,
        canvasHeightPx: Float,
    ): Pair<Float, Float> {
        val availX = (canvasWidthPx - elementWidthPx).coerceAtLeast(0f)
        val availY = (canvasHeightPx - elementHeightPx).coerceAtLeast(0f)
        val cur = computeTopLeftPx(
            xFraction = xFraction,
            yFraction = yFraction,
            elementWidthPx = elementWidthPx,
            elementHeightPx = elementHeightPx,
            canvasWidthPx = canvasWidthPx,
            canvasHeightPx = canvasHeightPx,
        )
        val nextX = if (availX > 0f) ((cur.x + deltaPx.x) / availX).coerceIn(0f, 1f) else 0.5f
        val nextY = if (availY > 0f) ((cur.y + deltaPx.y) / availY).coerceIn(0f, 1f) else 0.5f
        return nextX to nextY
    }

    /**
     * Snaps a raw fractional position to the closest sibling edge, center, or spaced adjacent edge
     * along X and Y axes independently when within [snapDistancePx]. Returns normalized fractions,
     * pixel offset relative to raw position, and active alignment guide coordinates.
     */
    fun snapPosition(
        rawXFraction: Float,
        rawYFraction: Float,
        elementWidthPx: Float,
        elementHeightPx: Float,
        canvasWidthPx: Float,
        canvasHeightPx: Float,
        otherBounds: List<SnapBoundsPx>,
        snapEnabled: Boolean,
        snapDistancePx: Float,
        snapSpacingPx: Float = 0f,
    ): SnapResult {
        val clampedRawX = rawXFraction.coerceIn(0f, 1f)
        val clampedRawY = rawYFraction.coerceIn(0f, 1f)
        if (!snapEnabled || snapDistancePx <= 0f || otherBounds.isEmpty()) {
            return SnapResult(
                xFraction = clampedRawX,
                yFraction = clampedRawY,
                snapOffsetPx = Offset.Zero,
                guideX = null,
                guideY = null,
            )
        }

        val availX = (canvasWidthPx - elementWidthPx).coerceAtLeast(0f)
        val availY = (canvasHeightPx - elementHeightPx).coerceAtLeast(0f)
        val rawLeft = clampedRawX * availX
        val rawTop = clampedRawY * availY
        val spacing = snapSpacingPx.coerceAtLeast(0f)

        val xSnap = findClosestAxisSnap(
            rawStart = rawLeft,
            elementSpan = elementWidthPx,
            maxStart = availX,
            threshold = snapDistancePx,
            spacing = spacing,
            otherBounds = otherBounds,
            horizontal = true,
        )
        val ySnap = findClosestAxisSnap(
            rawStart = rawTop,
            elementSpan = elementHeightPx,
            maxStart = availY,
            threshold = snapDistancePx,
            spacing = spacing,
            otherBounds = otherBounds,
            horizontal = false,
        )

        val snappedLeft = xSnap.snappedStart
        val snappedTop = ySnap.snappedStart
        return SnapResult(
            xFraction = if (availX > 0f) (snappedLeft / availX).coerceIn(0f, 1f) else clampedRawX,
            yFraction = if (availY > 0f) (snappedTop / availY).coerceIn(0f, 1f) else clampedRawY,
            snapOffsetPx = Offset(snappedLeft - rawLeft, snappedTop - rawTop),
            guideX = xSnap.guideCoord,
            guideY = ySnap.guideCoord,
        )
    }

    private data class AxisSnapResult(val snappedStart: Float, val guideCoord: Float?)

    private fun findClosestAxisSnap(
        rawStart: Float,
        elementSpan: Float,
        maxStart: Float,
        threshold: Float,
        spacing: Float,
        otherBounds: List<SnapBoundsPx>,
        horizontal: Boolean,
    ): AxisSnapResult {
        val rawEnd = rawStart + elementSpan
        val rawCenter = rawStart + elementSpan * 0.5f
        var bestAbsDelta = threshold
        var bestSnapped = rawStart
        var bestGuide: Float? = null

        fun considerCandidate(targetGuide: Float, rawAnchor: Float) {
            val delta = targetGuide - rawAnchor
            val candidateStart = (rawStart + delta).coerceIn(0f, maxStart)
            val actualDelta = abs(candidateStart - rawStart)
            val targetError = abs((candidateStart - rawStart) - delta)
            if (targetError <= 0.5f && actualDelta <= bestAbsDelta) {
                if (actualDelta < bestAbsDelta || bestGuide == null) {
                    bestAbsDelta = actualDelta
                    bestSnapped = candidateStart
                    bestGuide = targetGuide
                }
            }
        }

        for (i in otherBounds.indices) {
            val target = otherBounds[i]
            val tStart = if (horizontal) target.left else target.top
            val tEnd = if (horizontal) target.right else target.bottom
            val tCenter = if (horizontal) target.centerX else target.centerY
            considerCandidate(tCenter, rawCenter)
            considerCandidate(tStart, rawStart)
            considerCandidate(tEnd, rawEnd)
            considerCandidate(tEnd + spacing, rawStart)
            considerCandidate(tStart - spacing, rawEnd)
        }

        return AxisSnapResult(
            snappedStart = if (bestGuide != null) bestSnapped else rawStart,
            guideCoord = bestGuide,
        )
    }

    /**
     * Computes updated element width/height and top-left-anchored normalized fractions for a
     * resize handle drag along [axis] (`WIDTH_ONLY`, `HEIGHT_ONLY`, or aspect-preserving `RESCALE`).
     */
    fun applyResizePx(
        axis: ControlResizeAxis,
        startWidthPx: Float,
        startHeightPx: Float,
        fixedTopLeftPx: Offset,
        dragDeltaPx: Offset,
        minWidthPx: Float,
        minHeightPx: Float,
        canvasWidthPx: Float,
        canvasHeightPx: Float,
    ): ResizeResultPx {
        val safeStartW = startWidthPx.coerceAtLeast(minWidthPx)
        val safeStartH = startHeightPx.coerceAtLeast(minHeightPx)
        val (nextW, nextH) = when (axis) {
            ControlResizeAxis.WIDTH_ONLY -> {
                (safeStartW + dragDeltaPx.x).coerceAtLeast(minWidthPx) to safeStartH
            }
            ControlResizeAxis.HEIGHT_ONLY -> {
                safeStartW to (safeStartH + dragDeltaPx.y).coerceAtLeast(minHeightPx)
            }
            ControlResizeAxis.RESCALE -> {
                val scaleX = (safeStartW + dragDeltaPx.x) / safeStartW
                val scaleY = (safeStartH + dragDeltaPx.y) / safeStartH
                val minScale = maxOf(minWidthPx / safeStartW, minHeightPx / safeStartH)
                val scale = ((scaleX + scaleY) * 0.5f).coerceAtLeast(minScale)
                (safeStartW * scale) to (safeStartH * scale)
            }
        }
        val availX = (canvasWidthPx - nextW).coerceAtLeast(0f)
        val availY = (canvasHeightPx - nextH).coerceAtLeast(0f)
        val clampedLeft = fixedTopLeftPx.x.coerceIn(0f, availX)
        val clampedTop = fixedTopLeftPx.y.coerceIn(0f, availY)
        return ResizeResultPx(
            widthPx = nextW,
            heightPx = nextH,
            xFraction = if (availX > 0f) (clampedLeft / availX).coerceIn(0f, 1f) else 0.5f,
            yFraction = if (availY > 0f) (clampedTop / availY).coerceIn(0f, 1f) else 0.5f,
        )
    }

    fun createNewButton(existingButtons: List<ControlButtonElement>, idSeed: Long): ControlButtonElement {
        val stagger = existingButtons.size % 5
        val xFrac = (0.52f + stagger * 0.055f).coerceIn(0.15f, 0.85f)
        val yFrac = (0.45f + stagger * 0.06f).coerceIn(0.15f, 0.85f)
        return ControlButtonElement(
            id = "btn_${idSeed}_${existingButtons.size}",
            label = if (existingButtons.isEmpty()) "JUMP" else "KEY ${existingButtons.size + 1}",
            xFraction = xFrac,
            yFraction = yFrac,
            glfwKeyCode = 32,
        )
    }

    fun createNewDPad(existingDPads: List<ControlDPadElement>, idSeed: Long): ControlDPadElement {
        val stagger = existingDPads.size % 4
        val xFrac = (0.08f + stagger * 0.06f).coerceIn(0.04f, 0.70f)
        val yFrac = (0.72f - stagger * 0.08f).coerceIn(0.15f, 0.90f)
        return ControlDPadElement(
            id = "dpad_${idSeed}_${existingDPads.size}",
            xFraction = xFrac,
            yFraction = yFrac,
        )
    }

    fun createNewJoystick(existingJoysticks: List<ControlJoystickElement>, idSeed: Long): ControlJoystickElement {
        val stagger = existingJoysticks.size % 4
        val xFrac = (0.14f + stagger * 0.06f).coerceIn(0.04f, 0.75f)
        val yFrac = (0.68f - stagger * 0.08f).coerceIn(0.15f, 0.90f)
        return ControlJoystickElement(
            id = "joy_${idSeed}_${existingJoysticks.size}",
            xFraction = xFrac,
            yFraction = yFrac,
        )
    }

    /**
     * Clones the element matching [targetId] inside [document] with a slightly staggered offset
     * so the duplicate sits visibly next to the source. Returns the updated document + new ID.
     */
    fun cloneElement(
        document: ControlLayoutDocument,
        targetId: String,
        idSeed: Long,
    ): Pair<ControlLayoutDocument, String?> {
        fun nextOffset(frac: Float, delta: Float): Float =
            if (frac + delta <= 1f) frac + delta else (frac - delta).coerceIn(0f, 1f)

        document.buttons.firstOrNull { it.id == targetId }?.let { src ->
            val newId = "btn_${idSeed}_${document.buttons.size}"
            val clone = src.copy(
                id = newId,
                xFraction = nextOffset(src.xFraction, 0.05f),
                yFraction = nextOffset(src.yFraction, 0.05f),
            )
            return document.copy(buttons = document.buttons + clone) to newId
        }
        document.dpads.firstOrNull { it.id == targetId }?.let { src ->
            val newId = "dpad_${idSeed}_${document.dpads.size}"
            val clone = src.copy(
                id = newId,
                xFraction = nextOffset(src.xFraction, 0.06f),
                yFraction = nextOffset(src.yFraction, 0.06f),
            )
            return document.copy(dpads = document.dpads + clone) to newId
        }
        document.joysticks.firstOrNull { it.id == targetId }?.let { src ->
            val newId = "joy_${idSeed}_${document.joysticks.size}"
            val clone = src.copy(
                id = newId,
                xFraction = nextOffset(src.xFraction, 0.06f),
                yFraction = nextOffset(src.yFraction, 0.06f),
            )
            return document.copy(joysticks = document.joysticks + clone) to newId
        }
        return document to null
    }
}
