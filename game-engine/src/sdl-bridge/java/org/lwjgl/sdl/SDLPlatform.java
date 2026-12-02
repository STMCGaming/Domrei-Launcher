package org.lwjgl.sdl;

import java.nio.*;
import org.lwjgl.PointerBuffer;

public class SDLPlatform {
    protected SDLPlatform() { throw new UnsupportedOperationException(); }
    public static final class Functions { private Functions() {} }
    public static long nSDL_GetPlatform() {
        return 0L;
    }
    public static String SDL_GetPlatform() {
        return "Linux";
    }
}
