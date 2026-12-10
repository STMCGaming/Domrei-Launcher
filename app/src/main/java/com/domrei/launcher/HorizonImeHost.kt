package com.domrei.launcher

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.text.InputType
import android.view.Gravity
import android.view.KeyEvent
import android.view.ViewGroup
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputConnectionWrapper
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

/**
 * Hosts the soft keyboard for Horizon's native client.
 *
 * The client draws through winit on `NativeActivity`, and winit 0.30's Android backend never
 * delivers `WindowEvent::Ime` — so a keyboard attached to the native window would show but its
 * text would reach nothing. This invisible 1x1 dialog owns the only editable view: the IME
 * connects to its [EditText], and every commit, delete and enter is forwarded into the client's
 * input ring. The touch HUD stays where it is underneath; the keyboard is the system's own window
 * and draws above both, so the controls remain visible while typing.
 */
internal class HorizonImeHost(context: Context, private val ring: HorizonInputRing) {
    private val edit = ImeEditText(context, ring)

    private val dialog = Dialog(
        context,
        android.R.style.Theme_DeviceDefault_Dialog,
    ).apply {
        setContentView(edit, ViewGroup.LayoutParams(1, 1))
        setCancelable(false)
        setCanceledOnTouchOutside(false)
        window?.apply {
            // A floating dialog theme marks the window ALT_FOCUSABLE_IM (it would rather not show
            // the IME); the opposite is exactly what this window is for. It takes window focus so
            // the IME attaches.
            clearFlags(WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM)
            // Dialogs are touch-modal by default: they swallow touches outside themselves, which
            // would leave the touch HUD behind this 1x1 window untouchable. Let those through.
            addFlags(WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL)
            clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            setDimAmount(0f)
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setGravity(Gravity.TOP or Gravity.START)
            setLayout(1, 1)
        }
    }

    private val appContext = context.applicationContext

    /** Shows the keyboard, or brings it back if it was already shown. */
    fun show() {
        if (!dialog.isShowing) {
            runCatching { dialog.show() }
        }
        edit.resetBuffer()
        val window = dialog.window ?: return
        window.setGravity(Gravity.TOP or Gravity.START)
        window.setLayout(1, 1)
        // Re-assert on every show: the theme is applied when the window is added.
        window.clearFlags(WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM)
        window.addFlags(WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL)
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
        edit.requestFocus()
        // Post the requests: a freshly shown window is not focusable yet.
        edit.post {
            edit.requestFocus()
            WindowCompat.getInsetsController(window, edit)
                .show(WindowInsetsCompat.Type.ime())
            val imm = appContext.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            imm?.showSoftInput(edit, InputMethodManager.SHOW_IMPLICIT)
        }
    }

    /** Hides the keyboard and lets the activity's window take the focus back. */
    fun hide() {
        dialog.window?.let { window ->
            WindowCompat.getInsetsController(window, edit).hide(WindowInsetsCompat.Type.ime())
        }
        edit.clearFocus()
        runCatching { if (dialog.isShowing) dialog.dismiss() }
    }

    fun dismiss() = hide()
}

/**
 * The editable view the IME talks to. It is transparent and one pixel square; its only job is to
 * turn an `InputConnection` into ring events, since the native surface has no editor of its own.
 *
 * The native side treats Enter and Backspace as keys, so this is a single-line "action" editor:
 * Enter arrives as an editor action (not a newline character, which the game would filter out),
 * and the buffer is kept in sync with the IME so it knows there is text to delete.
 */
private class ImeEditText(context: Context, private val ring: HorizonInputRing) : EditText(context) {
    init {
        background = null
        setTextColor(Color.TRANSPARENT)
        isCursorVisible = false
        alpha = 0f
        isFocusable = true
        isFocusableInTouchMode = true
        inputType = InputType.TYPE_CLASS_TEXT
        imeOptions = EditorInfo.IME_ACTION_GO or
            EditorInfo.IME_FLAG_NO_EXTRACT_UI or
            EditorInfo.IME_FLAG_NO_FULLSCREEN
    }

    /** Starts a new field: the old text must not decide whether the keyboard can delete. */
    fun resetBuffer() {
        setText("")
        loggedText = false
        loggedDelete = false
        loggedEnter = false
    }

    private var loggedText = false
    private var loggedDelete = false
    private var loggedEnter = false

    private fun noteText(value: String) {
        if (loggedText) return
        loggedText = true
        HorizonLog.note("soft keyboard: committed text \"${value.take(24)}\"")
    }

    private fun noteDelete() {
        if (loggedDelete) return
        loggedDelete = true
        HorizonLog.note("soft keyboard: backspace")
    }

    private fun noteEnter() {
        if (loggedEnter) return
        loggedEnter = true
        HorizonLog.note("soft keyboard: enter")
    }

    override fun onCreateInputConnection(outAttrs: EditorInfo): InputConnection? {
        outAttrs.inputType = InputType.TYPE_CLASS_TEXT
        outAttrs.imeOptions =
            outAttrs.imeOptions or EditorInfo.IME_ACTION_GO or
                EditorInfo.IME_FLAG_NO_EXTRACT_UI or EditorInfo.IME_FLAG_NO_FULLSCREEN
        val base = super.onCreateInputConnection(outAttrs) ?: return null
        return object : InputConnectionWrapper(base, true) {
            override fun commitText(text: CharSequence?, newCursorPosition: Int): Boolean {
                val value = text?.toString().orEmpty()
                if (value.isNotEmpty()) {
                    noteText(value)
                    // A newline is Enter, which the game reads as a key, not as text.
                    val parts = value.split('\n')
                    parts.forEachIndexed { index, part ->
                        if (part.isNotEmpty()) ring.text(part)
                        if (index < parts.lastIndex) {
                            noteEnter()
                            ring.enter()
                        }
                    }
                }
                // Keep the editor's own text in sync: the IME decides whether Backspace sends a
                // delete from what the editor reports before the cursor.
                return super.commitText(text, newCursorPosition)
            }

            override fun setComposingText(text: CharSequence?, newCursorPosition: Int): Boolean {
                // The editor's buffer mirrors only what the game has received. Composing text is
                // not sent (the native screen has no preedit), so it must not enter the buffer:
                // otherwise the IME would offer a Backspace for text the game never got, and that
                // Backspace would delete the wrong character. The final commit carries the word.
                return true
            }

            override fun deleteSurroundingText(beforeLength: Int, afterLength: Int): Boolean {
                val count = beforeLength.coerceAtLeast(0)
                if (count > 0) noteDelete()
                repeat(count) { ring.backspace() }
                return super.deleteSurroundingText(beforeLength, afterLength)
            }

            override fun sendKeyEvent(event: KeyEvent): Boolean {
                if (event.action == KeyEvent.ACTION_DOWN) {
                    when (event.keyCode) {
                        KeyEvent.KEYCODE_DEL -> {
                            noteDelete()
                            ring.backspace()
                            return super.sendKeyEvent(event)
                        }
                        KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                            noteEnter()
                            ring.enter()
                            return true
                        }
                    }
                }
                return super.sendKeyEvent(event)
            }

            override fun performEditorAction(editorAction: Int): Boolean {
                noteEnter()
                ring.enter()
                return true
            }
        }
    }
}
