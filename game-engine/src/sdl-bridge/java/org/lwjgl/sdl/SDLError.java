package org.lwjgl.sdl;

import java.nio.*;
import java.nio.ByteBuffer;
import org.lwjgl.PointerBuffer;

public class SDLError {

    private static final ThreadLocal<String> LAST_ERROR = new ThreadLocal<String>() {
        @Override
        protected String initialValue() { return ""; }
    };
    public static void domreiSetError(String msg) { LAST_ERROR.set(msg != null ? msg : ""); }

    protected SDLError() { throw new UnsupportedOperationException(); }
    public static final class Functions { private Functions() {} }
    public static boolean nSDL_SetError(long a0) {
        return false;
    }
    public static boolean SDL_SetError(java.nio.ByteBuffer a0) {
        return false;
    }
    public static boolean SDL_SetError(CharSequence a0) {
        return false;
    }
    public static boolean nSDL_SetErrorV(long a0, long a1) {
        return false;
    }
    public static boolean SDL_SetErrorV(java.nio.ByteBuffer a0, long a1) {
        return false;
    }
    public static boolean SDL_SetErrorV(CharSequence a0, long a1) {
        return false;
    }
    public static boolean SDL_OutOfMemory() {
        return false;
    }
    public static long nSDL_GetError() {
        return 0L;
    }
    public static String SDL_GetError() {
        return LAST_ERROR.get();
    }
    public static boolean SDL_ClearError() {
        LAST_ERROR.set(""); return true;
    }
}
