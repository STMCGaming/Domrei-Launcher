package org.lwjgl.sdl;

import java.nio.*;
import org.lwjgl.PointerBuffer;

public class SDLMessageBox {
    public static final int SDL_MESSAGEBOX_ERROR = 16;
    public static final int SDL_MESSAGEBOX_WARNING = 32;
    public static final int SDL_MESSAGEBOX_INFORMATION = 64;
    public static final int SDL_MESSAGEBOX_BUTTONS_LEFT_TO_RIGHT = 128;
    public static final int SDL_MESSAGEBOX_BUTTONS_RIGHT_TO_LEFT = 256;
    public static final int SDL_MESSAGEBOX_BUTTON_RETURNKEY_DEFAULT = 1;
    public static final int SDL_MESSAGEBOX_BUTTON_ESCAPEKEY_DEFAULT = 2;
    public static final int SDL_MESSAGEBOX_COLOR_BACKGROUND = 0;
    public static final int SDL_MESSAGEBOX_COLOR_TEXT = 1;
    public static final int SDL_MESSAGEBOX_COLOR_BUTTON_BORDER = 2;
    public static final int SDL_MESSAGEBOX_COLOR_BUTTON_BACKGROUND = 3;
    public static final int SDL_MESSAGEBOX_COLOR_BUTTON_SELECTED = 4;
    public static final int SDL_MESSAGEBOX_COLOR_COUNT = 5;
    protected SDLMessageBox() { throw new UnsupportedOperationException(); }
    public static final class Functions { private Functions() {} }
    public static boolean nSDL_ShowMessageBox(long a0, long a1) {
        return false;
    }
    public static boolean SDL_ShowMessageBox(SDL_MessageBoxData a0, java.nio.IntBuffer a1) {
        if (a1 != null && a1.remaining() > 0) a1.put(a1.position(), 0); return true;
    }
    public static boolean nSDL_ShowSimpleMessageBox(int a0, long a1, long a2, long a3) {
        return false;
    }
    public static boolean SDL_ShowSimpleMessageBox(int a0, java.nio.ByteBuffer a1, java.nio.ByteBuffer a2, long a3) {
        return true;
    }
    public static boolean SDL_ShowSimpleMessageBox(int a0, CharSequence a1, CharSequence a2, long a3) {
        System.err.println("[DomreiSDL] MessageBox [" + a1 + "]: " + a2); return true;
    }
}
