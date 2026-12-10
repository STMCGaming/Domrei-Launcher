package com.domrei.launcher

import com.domrei.gameengine.controls.GameControlBindingType
import com.domrei.gameengine.controls.GameControlButton
import com.domrei.gameengine.controls.GameControlJoystick
import com.domrei.gameengine.controls.GameControlLayoutDocument

/**
 * A playable touch layout for a Horizon instance that has no saved layout yet.
 *
 * The control-layout editor writes layouts for the Java engine; a fresh Horizon install that has
 * never opened the editor would otherwise show nothing. This mirrors the usual phone layout:
 * a movement stick, a drag-anywhere look area, and the action buttons. It is only a fallback: a
 * saved layout (the editor's) always wins.
 */
internal object HorizonDefaultLayout {
    /** GLFW `InputConstants` key codes, matching the editor's catalog. */
    private const val KEY_SPACE = 32
    private const val KEY_LEFT_SHIFT = 340
    private const val KEY_LEFT_CONTROL = 341
    private const val KEY_E = 69

    fun document(): GameControlLayoutDocument = GameControlLayoutDocument(
        buttons = listOf(
            // The camera's drag surface: no binding, so a drag only turns the view.
            button("look", "LOOK", 0.52f, 0.08f, 240f, 240f, 16f, 0.10f, GameControlBindingType.KEY, 0),
            button("jump", "JUMP", 0.90f, 0.68f, 64f, 64f, 40f, 0.72f, GameControlBindingType.KEY, KEY_SPACE),
            button("sneak", "SNEAK", 0.68f, 0.84f, 56f, 56f, 40f, 0.72f, GameControlBindingType.KEY, KEY_LEFT_SHIFT),
            button("sprint", "SPRINT", 0.90f, 0.44f, 56f, 56f, 40f, 0.72f, GameControlBindingType.KEY, KEY_LEFT_CONTROL),
            button("attack", "HIT", 0.78f, 0.84f, 64f, 64f, 40f, 0.72f, GameControlBindingType.MOUSE_LEFT, 0),
            button("use", "USE", 0.94f, 0.28f, 64f, 64f, 40f, 0.72f, GameControlBindingType.MOUSE_RIGHT, 0),
            button("inventory", "INV", 0.70f, 0.20f, 52f, 52f, 40f, 0.72f, GameControlBindingType.KEY, KEY_E),
        ),
        joysticks = listOf(
            GameControlJoystick(id = "move", xFraction = 0.04f, yFraction = 0.52f, sizeDp = 150f),
        ),
    )

    private fun button(
        id: String,
        label: String,
        x: Float,
        y: Float,
        width: Float,
        height: Float,
        corner: Float,
        opacity: Float,
        binding: GameControlBindingType,
        key: Int,
    ) = GameControlButton(
        id = id,
        label = label,
        xFraction = x,
        yFraction = y,
        widthDp = width,
        heightDp = height,
        cornerRadiusPercent = corner,
        opacity = opacity,
        bindingType = binding,
        glfwKeyCode = key,
    )
}
