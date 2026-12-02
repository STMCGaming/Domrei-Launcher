package org.lwjgl.sdl;

import java.nio.*;
import org.lwjgl.PointerBuffer;
import org.lwjgl.domrei.DomreiNativeBridge;
import org.lwjgl.glfw.CallbackBridge;

public class SDLMouse {
    public static final int SDL_SYSTEM_CURSOR_DEFAULT = 0;
    public static final int SDL_SYSTEM_CURSOR_TEXT = 1;
    public static final int SDL_SYSTEM_CURSOR_WAIT = 2;
    public static final int SDL_SYSTEM_CURSOR_CROSSHAIR = 3;
    public static final int SDL_SYSTEM_CURSOR_PROGRESS = 4;
    public static final int SDL_SYSTEM_CURSOR_NWSE_RESIZE = 5;
    public static final int SDL_SYSTEM_CURSOR_NESW_RESIZE = 6;
    public static final int SDL_SYSTEM_CURSOR_EW_RESIZE = 7;
    public static final int SDL_SYSTEM_CURSOR_NS_RESIZE = 8;
    public static final int SDL_SYSTEM_CURSOR_MOVE = 9;
    public static final int SDL_SYSTEM_CURSOR_NOT_ALLOWED = 10;
    public static final int SDL_SYSTEM_CURSOR_POINTER = 11;
    public static final int SDL_SYSTEM_CURSOR_NW_RESIZE = 12;
    public static final int SDL_SYSTEM_CURSOR_N_RESIZE = 13;
    public static final int SDL_SYSTEM_CURSOR_NE_RESIZE = 14;
    public static final int SDL_SYSTEM_CURSOR_E_RESIZE = 15;
    public static final int SDL_SYSTEM_CURSOR_SE_RESIZE = 16;
    public static final int SDL_SYSTEM_CURSOR_S_RESIZE = 17;
    public static final int SDL_SYSTEM_CURSOR_SW_RESIZE = 18;
    public static final int SDL_SYSTEM_CURSOR_W_RESIZE = 19;
    public static final int SDL_SYSTEM_CURSOR_COUNT = 20;
    public static final int SDL_MOUSEWHEEL_NORMAL = 0;
    public static final int SDL_MOUSEWHEEL_FLIPPED = 1;
    public static final int SDL_BUTTON_LEFT = 1;
    public static final int SDL_BUTTON_MIDDLE = 2;
    public static final int SDL_BUTTON_RIGHT = 3;
    public static final int SDL_BUTTON_X1 = 4;
    public static final int SDL_BUTTON_X2 = 5;
    public static final int SDL_BUTTON_LMASK;
    public static final int SDL_BUTTON_MMASK;
    public static final int SDL_BUTTON_RMASK;
    public static final int SDL_BUTTON_X1MASK;
    public static final int SDL_BUTTON_X2MASK;

    public static volatile float sMouseX = 0f;
    public static volatile float sMouseY = 0f;
    public static volatile int sMouseButtonMask = 0;
    public static volatile boolean sRelativeMouseMode = false;
    private static int SDL_BUTTON_MASK(int button) { return 1 << (button - 1); }

    static {

        SDL_BUTTON_LMASK = SDL_BUTTON_MASK(SDL_BUTTON_LEFT);
        SDL_BUTTON_MMASK = SDL_BUTTON_MASK(SDL_BUTTON_MIDDLE);
        SDL_BUTTON_RMASK = SDL_BUTTON_MASK(SDL_BUTTON_RIGHT);
        SDL_BUTTON_X1MASK = SDL_BUTTON_MASK(SDL_BUTTON_X1);
        SDL_BUTTON_X2MASK = SDL_BUTTON_MASK(SDL_BUTTON_X2);
    }
    protected SDLMouse() { throw new UnsupportedOperationException(); }
    public static final class Functions { private Functions() {} }
    public static boolean SDL_HasMouse() {
        return true;
    }
    public static long nSDL_GetMice(long a0) {
        return 0L;
    }
    public static java.nio.IntBuffer SDL_GetMice() {
        return null;
    }
    public static long nSDL_GetMouseNameForID(int a0) {
        return 0L;
    }
    public static String SDL_GetMouseNameForID(int a0) {
        return null;
    }
    public static long SDL_GetMouseFocus() {
        return SDLVideo.getMainWindowHandle();
    }
    public static int nSDL_GetMouseState(long a0, long a1) {
        return (int) 0;
    }
    public static int SDL_GetMouseState(java.nio.FloatBuffer a0, java.nio.FloatBuffer a1) {
        if (a0 != null && a0.remaining() > 0) a0.put(a0.position(), sMouseX); if (a1 != null && a1.remaining() > 0) a1.put(a1.position(), sMouseY); return sMouseButtonMask;
    }
    public static int nSDL_GetGlobalMouseState(long a0, long a1) {
        return (int) 0;
    }
    public static int SDL_GetGlobalMouseState(java.nio.FloatBuffer a0, java.nio.FloatBuffer a1) {
        if (a0 != null && a0.remaining() > 0) a0.put(a0.position(), sMouseX); if (a1 != null && a1.remaining() > 0) a1.put(a1.position(), sMouseY); return sMouseButtonMask;
    }
    public static int nSDL_GetRelativeMouseState(long a0, long a1) {
        return (int) 0;
    }
    public static int SDL_GetRelativeMouseState(java.nio.FloatBuffer a0, java.nio.FloatBuffer a1) {
        if (a0 != null && a0.remaining() > 0) a0.put(a0.position(), 0f); if (a1 != null && a1.remaining() > 0) a1.put(a1.position(), 0f); return sMouseButtonMask;
    }
    public static void SDL_WarpMouseInWindow(long a0, float a1, float a2) {
        sMouseX = a1; sMouseY = a2;
    }
    public static boolean SDL_WarpMouseGlobal(float a0, float a1) {
        return false;
    }
    public static boolean nSDL_SetRelativeMouseTransform(long a0, long a1) {
        return false;
    }
    public static boolean SDL_SetRelativeMouseTransform(SDL_MouseMotionTransformCallbackI a0, long a1) {
        return false;
    }
    public static boolean SDL_SetWindowRelativeMouseMode(long a0, boolean a1) {
        sRelativeMouseMode = a1; DomreiNativeBridge.setCursorGrabbed(a1); return true;
    }
    public static boolean SDL_GetWindowRelativeMouseMode(long a0) {
        return sRelativeMouseMode;
    }
    public static boolean SDL_CaptureMouse(boolean a0) {
        return false;
    }
    public static long nSDL_CreateCursor(long a0, long a1, int a2, int a3, int a4, int a5) {
        return 0L;
    }
    public static long SDL_CreateCursor(java.nio.ByteBuffer a0, java.nio.ByteBuffer a1, int a2, int a3, int a4, int a5) {
        return 0L;
    }
    public static long nSDL_CreateColorCursor(long a0, int a1, int a2) {
        return 0L;
    }
    public static long SDL_CreateColorCursor(SDL_Surface a0, int a1, int a2) {
        return 0L;
    }
    public static long nSDL_CreateAnimatedCursor(long a0, int a1, int a2, int a3) {
        return 0L;
    }
    public static long SDL_CreateAnimatedCursor(SDL_CursorFrameInfo.Buffer a0, int a1, int a2) {
        return 0L;
    }
    public static long SDL_CreateSystemCursor(int a0) {
        return 1L + a0;
    }
    public static boolean SDL_SetCursor(long a0) {
        CallbackBridge.nativeSetCursorShape((int) (a0 > 0 ? a0 - 1 : 0)); return true;
    }
    public static long SDL_GetCursor() {
        return 0L;
    }
    public static long SDL_GetDefaultCursor() {
        return 1L;
    }
    public static void SDL_DestroyCursor(long a0) {
        
    }
    public static boolean SDL_ShowCursor() {
        return true;
    }
    public static boolean SDL_HideCursor() {
        return true;
    }
    public static boolean SDL_CursorVisible() {
        return !sRelativeMouseMode;
    }
}
