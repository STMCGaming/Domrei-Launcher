package com.domrei.launcher

import android.content.Context
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.widget.FrameLayout
import kotlin.math.abs

/**
 * The touch HUD's root. A touch its children (the controls and the sidebar) do not take — an empty
 * part of the screen — becomes a camera drag, or a tap becomes a click.
 *
 * The Java engine gets this from its game surface under the overlay (`handleSurfaceTouchEvent`);
 * Horizon's native client has no Java surface of its own, so this root supplies the same behaviour:
 * drag anywhere to look, tap to click a menu.
 */
internal class HorizonTouchRoot(context: Context) : FrameLayout(context) {
    /** An empty-screen touch moved. Absolute position in the view's pixels, and whether it is down. */
    var onPointer: ((x: Float, y: Float, down: Boolean) -> Unit)? = null

    /** An empty-screen tap ended without a drag: a click at this position. */
    var onTap: ((x: Float, y: Float) -> Unit)? = null

    private var activeId = MotionEvent.INVALID_POINTER_ID
    private var lastX = 0f
    private var lastY = 0f
    private var dragged = false
    private val slop = ViewConfiguration.get(context).scaledTouchSlop

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                activeId = event.getPointerId(0)
                lastX = event.x
                lastY = event.y
                dragged = false
                onPointer?.invoke(event.x, event.y, true)
                return true
            }
            MotionEvent.ACTION_POINTER_DOWN -> return true
            MotionEvent.ACTION_MOVE -> {
                val index =
                    if (activeId != MotionEvent.INVALID_POINTER_ID) event.findPointerIndex(activeId) else 0
                if (index < 0) return true
                val x = event.getX(index)
                val y = event.getY(index)
                if (!dragged && (abs(x - lastX) > slop || abs(y - lastY) > slop)) {
                    dragged = true
                }
                lastX = x
                lastY = y
                if (dragged) onPointer?.invoke(x, y, true)
                return true
            }
            MotionEvent.ACTION_POINTER_UP -> {
                if (event.getPointerId(event.actionIndex) == activeId) {
                    // The tracked finger left; follow another one that is still down.
                    for (i in 0 until event.pointerCount) {
                        if (i != event.actionIndex) {
                            activeId = event.getPointerId(i)
                            lastX = event.getX(i)
                            lastY = event.getY(i)
                            break
                        }
                    }
                }
                return true
            }
            MotionEvent.ACTION_UP -> {
                onPointer?.invoke(event.x, event.y, false)
                if (!dragged) onTap?.invoke(event.x, event.y)
                activeId = MotionEvent.INVALID_POINTER_ID
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                onPointer?.invoke(lastX, lastY, false)
                activeId = MotionEvent.INVALID_POINTER_ID
                return true
            }
        }
        return super.onTouchEvent(event)
    }
}
