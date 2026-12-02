package org.lwjgl.sdl;

import java.nio.*;
import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.Map;
import org.lwjgl.PointerBuffer;

public class SDLKeyboard {
    public static final int SDL_TEXTINPUT_TYPE_TEXT = 0;
    public static final int SDL_TEXTINPUT_TYPE_TEXT_NAME = 1;
    public static final int SDL_TEXTINPUT_TYPE_TEXT_EMAIL = 2;
    public static final int SDL_TEXTINPUT_TYPE_TEXT_USERNAME = 3;
    public static final int SDL_TEXTINPUT_TYPE_TEXT_PASSWORD_HIDDEN = 4;
    public static final int SDL_TEXTINPUT_TYPE_TEXT_PASSWORD_VISIBLE = 5;
    public static final int SDL_TEXTINPUT_TYPE_NUMBER = 6;
    public static final int SDL_TEXTINPUT_TYPE_NUMBER_PASSWORD_HIDDEN = 7;
    public static final int SDL_TEXTINPUT_TYPE_NUMBER_PASSWORD_VISIBLE = 8;
    public static final int SDL_CAPITALIZE_NONE = 0;
    public static final int SDL_CAPITALIZE_SENTENCES = 1;
    public static final int SDL_CAPITALIZE_WORDS = 2;
    public static final int SDL_CAPITALIZE_LETTERS = 3;
    public static final String SDL_PROP_TEXTINPUT_TYPE_NUMBER = "\"SDL.textinput.type\"";
    public static final String SDL_PROP_TEXTINPUT_CAPITALIZATION_NUMBER = "\"SDL.textinput.capitalization\"";
    public static final String SDL_PROP_TEXTINPUT_AUTOCORRECT_BOOLEAN = "\"SDL.textinput.autocorrect\"";
    public static final String SDL_PROP_TEXTINPUT_MULTILINE_BOOLEAN = "\"SDL.textinput.multiline\"";
    public static final String SDL_PROP_TEXTINPUT_ANDROID_INPUTTYPE_NUMBER = "\"SDL.textinput.android.inputtype\"";

    private static final int KEYBOARD_STATE_LEN = 512;
    private static final ByteBuffer sKeyboardState = ByteBuffer.allocateDirect(KEYBOARD_STATE_LEN);
    private static volatile short sModState = 0;
    private static final Map<Integer, int[]> GLFW_TO_SDL = new HashMap<Integer, int[]>();
    private static final Map<Integer, Integer> SCANCODE_TO_KEYCODE = new HashMap<Integer, Integer>();
    private static final Map<Integer, String> KEY_NAMES = new HashMap<Integer, String>();

    static {
        for (int i = 0; i < 26; i++) {
            mapKey(65 + i, 4 + i, 97 + i, String.valueOf((char) ('A' + i)));
        }
        for (int i = 0; i < 9; i++) {
            mapKey(49 + i, 30 + i, 49 + i, String.valueOf((char) ('1' + i)));
        }
        mapKey(48, 39, 48, "0");
        mapKey(257, 40, 13, "Return");
        mapKey(256, 41, 27, "Escape");
        mapKey(259, 42, 8, "Backspace");
        mapKey(258, 43, 9, "Tab");
        mapKey(32, 44, 32, "Space");
        mapKey(45, 45, 45, "-");
        mapKey(61, 46, 61, "=");
        mapKey(91, 47, 91, "[");
        mapKey(93, 48, 93, "]");
        mapKey(92, 49, 92, "\\");
        mapKey(59, 51, 59, ";");
        mapKey(39, 52, 39, "'");
        mapKey(96, 53, 96, "`");
        mapKey(44, 54, 44, ",");
        mapKey(46, 55, 46, ".");
        mapKey(47, 56, 47, "/");
        mapKey(280, 57, 1073741881, "CapsLock");
        for (int i = 0; i < 12; i++) {
            mapKey(290 + i, 58 + i, 1073741882 + i, "F" + (i + 1));
        }
        mapKey(283, 70, 1073741894, "PrintScreen");
        mapKey(281, 71, 1073741895, "ScrollLock");
        mapKey(284, 72, 1073741896, "Pause");
        mapKey(260, 73, 1073741897, "Insert");
        mapKey(268, 74, 1073741898, "Home");
        mapKey(266, 75, 1073741899, "PageUp");
        mapKey(261, 76, 127, "Delete");
        mapKey(269, 77, 1073741901, "End");
        mapKey(267, 78, 1073741902, "PageDown");
        mapKey(262, 79, 1073741903, "Right");
        mapKey(263, 80, 1073741904, "Left");
        mapKey(264, 81, 1073741905, "Down");
        mapKey(265, 82, 1073741906, "Up");
        mapKey(282, 83, 1073741907, "Numlock");
        mapKey(341, 224, 1073742048, "Left Ctrl");
        mapKey(340, 225, 1073742049, "Left Shift");
        mapKey(342, 226, 1073742050, "Left Alt");
        mapKey(343, 227, 1073742051, "Left GUI");
        mapKey(345, 228, 1073742052, "Right Ctrl");
        mapKey(344, 229, 1073742053, "Right Shift");
        mapKey(346, 230, 1073742054, "Right Alt");
        mapKey(347, 231, 1073742055, "Right GUI");
    }

    private static void mapKey(int glfwKey, int scancode, int keycode, String name) {
        GLFW_TO_SDL.put(glfwKey, new int[]{scancode, keycode});
        SCANCODE_TO_KEYCODE.put(scancode, keycode);
        KEY_NAMES.put(keycode, name);
    }

    public static int[] resolveFromGlfw(int glfwKey) {
        int[] mapped = GLFW_TO_SDL.get(glfwKey);
        if (mapped != null) return mapped;
        return new int[]{0, glfwKey};
    }

    public static void updateKeyState(int scancode, boolean down) {
        if (scancode >= 0 && scancode < KEYBOARD_STATE_LEN) {
            sKeyboardState.put(scancode, down ? (byte) 1 : (byte) 0);
        }
        int mask = 0;
        if (scancode == 225) mask = SDLKeycode.SDL_KMOD_LSHIFT;
        else if (scancode == 229) mask = SDLKeycode.SDL_KMOD_RSHIFT;
        else if (scancode == 224) mask = SDLKeycode.SDL_KMOD_LCTRL;
        else if (scancode == 228) mask = SDLKeycode.SDL_KMOD_RCTRL;
        else if (scancode == 226) mask = SDLKeycode.SDL_KMOD_LALT;
        else if (scancode == 230) mask = SDLKeycode.SDL_KMOD_RALT;
        if (mask != 0) {
            if (down) sModState = (short) (sModState | mask);
            else sModState = (short) (sModState & ~mask);
        }
    }

    protected SDLKeyboard() { throw new UnsupportedOperationException(); }
    public static final class Functions { private Functions() {} }
    public static boolean SDL_HasKeyboard() {
        return true;
    }
    public static long nSDL_GetKeyboards(long a0) {
        return 0L;
    }
    public static java.nio.IntBuffer SDL_GetKeyboards() {
        return null;
    }
    public static long nSDL_GetKeyboardNameForID(int a0) {
        return 0L;
    }
    public static String SDL_GetKeyboardNameForID(int a0) {
        return null;
    }
    public static long SDL_GetKeyboardFocus() {
        return SDLVideo.getMainWindowHandle();
    }
    public static long nSDL_GetKeyboardState(long a0) {
        return 0L;
    }
    public static java.nio.ByteBuffer SDL_GetKeyboardState() {
        return sKeyboardState.asReadOnlyBuffer();
    }
    public static void SDL_ResetKeyboard() {
        
    }
    public static short SDL_GetModState() {
        return sModState;
    }
    public static void SDL_SetModState(short a0) {
        sModState = a0;
    }
    public static int SDL_GetKeyFromScancode(int a0, short a1, boolean a2) {
        Integer k = SCANCODE_TO_KEYCODE.get(a0); return k != null ? k : 0;
    }
    public static int nSDL_GetScancodeFromKey(int a0, long a1) {
        return (int) 0;
    }
    public static int SDL_GetScancodeFromKey(int a0, java.nio.ShortBuffer a1) {
        return (int) 0;
    }
    public static boolean nSDL_SetScancodeName(int a0, long a1) {
        return false;
    }
    public static boolean SDL_SetScancodeName(int a0, java.nio.ByteBuffer a1) {
        return false;
    }
    public static long nSDL_GetScancodeName(int a0) {
        return 0L;
    }
    public static String SDL_GetScancodeName(int a0) {
        return null;
    }
    public static int nSDL_GetScancodeFromName(long a0) {
        return (int) 0;
    }
    public static int SDL_GetScancodeFromName(java.nio.ByteBuffer a0) {
        return (int) 0;
    }
    public static int SDL_GetScancodeFromName(CharSequence a0) {
        return (int) 0;
    }
    public static long nSDL_GetKeyName(int a0) {
        return 0L;
    }
    public static String SDL_GetKeyName(int a0) {
        String name = KEY_NAMES.get(a0); return name != null ? name : "";
    }
    public static int nSDL_GetKeyFromName(long a0) {
        return (int) 0;
    }
    public static int SDL_GetKeyFromName(java.nio.ByteBuffer a0) {
        return (int) 0;
    }
    public static int SDL_GetKeyFromName(CharSequence a0) {
        return (int) 0;
    }
    public static boolean SDL_StartTextInput(long a0) {
        return true;
    }
    public static boolean SDL_StartTextInputWithProperties(long a0, int a1) {
        return false;
    }
    public static boolean SDL_TextInputActive(long a0) {
        return false;
    }
    public static boolean SDL_StopTextInput(long a0) {
        return true;
    }
    public static boolean SDL_ClearComposition(long a0) {
        return true;
    }
    public static boolean nSDL_SetTextInputArea(long a0, long a1, int a2) {
        return false;
    }
    public static boolean SDL_SetTextInputArea(long a0, SDL_Rect.Buffer a1, int a2) {
        return false;
    }
    public static boolean nSDL_GetTextInputArea(long a0, long a1, long a2) {
        return false;
    }
    public static boolean SDL_GetTextInputArea(long a0, SDL_Rect.Buffer a1, java.nio.IntBuffer a2) {
        return false;
    }
    public static boolean SDL_HasScreenKeyboardSupport() {
        return false;
    }
    public static boolean SDL_ScreenKeyboardShown(long a0) {
        return false;
    }
}
