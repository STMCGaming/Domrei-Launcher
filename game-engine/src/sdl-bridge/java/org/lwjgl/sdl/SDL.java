package org.lwjgl.sdl;

import java.nio.*;
import java.nio.ByteBuffer;
import org.lwjgl.PointerBuffer;
import org.lwjgl.domrei.DomreiNativeBridge;
import org.lwjgl.system.FunctionProvider;
import org.lwjgl.system.SharedLibrary;

public class SDL {

    private static final SharedLibrary DOMREI_SDL_LIBRARY = new SharedLibrary.Default("SDL3", 1L) {
        @Override
        public String getPath() {
            return "libSDL3.so";
        }
        @Override
        public long getFunctionAddress(ByteBuffer functionName) {
            return getFunctionAddress(org.lwjgl.system.MemoryUtil.memUTF8(functionName));
        }
        @Override
        public long getFunctionAddress(CharSequence functionName) {
            String name = functionName != null ? functionName.toString() : "";
            if (name.startsWith("gl") || name.startsWith("egl")) {
                return DomreiNativeBridge.getGlProcAddress(name);
            }
            return 1L;
        }
        @Override
        public void free() {}
    };

    private SDL() {}
    public static final class Functions { private Functions() {} }
    public static org.lwjgl.system.SharedLibrary getLibrary() {
        return DOMREI_SDL_LIBRARY;
    }
}
