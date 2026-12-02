package org.lwjgl.sdl;

import java.nio.*;
import java.nio.ByteBuffer;
import org.lwjgl.PointerBuffer;
import org.lwjgl.domrei.DomreiNativeBridge;

public class SDLInit {
    public static final int SDL_INIT_AUDIO = 16;
    public static final int SDL_INIT_VIDEO = 32;
    public static final int SDL_INIT_JOYSTICK = 512;
    public static final int SDL_INIT_HAPTIC = 4096;
    public static final int SDL_INIT_GAMEPAD = 8192;
    public static final int SDL_INIT_EVENTS = 16384;
    public static final int SDL_INIT_SENSOR = 32768;
    public static final int SDL_INIT_CAMERA = 65536;
    public static final int SDL_APP_CONTINUE = 0;
    public static final int SDL_APP_SUCCESS = 1;
    public static final int SDL_APP_FAILURE = 2;
    public static final String SDL_PROP_APP_METADATA_NAME_STRING = "\"SDL.app.metadata.name\"";
    public static final String SDL_PROP_APP_METADATA_VERSION_STRING = "\"SDL.app.metadata.version\"";
    public static final String SDL_PROP_APP_METADATA_IDENTIFIER_STRING = "\"SDL.app.metadata.identifier\"";
    public static final String SDL_PROP_APP_METADATA_CREATOR_STRING = "\"SDL.app.metadata.creator\"";
    public static final String SDL_PROP_APP_METADATA_COPYRIGHT_STRING = "\"SDL.app.metadata.copyright\"";
    public static final String SDL_PROP_APP_METADATA_URL_STRING = "\"SDL.app.metadata.url\"";
    public static final String SDL_PROP_APP_METADATA_TYPE_STRING = "\"SDL.app.metadata.type\"";
    private static volatile int sInitializedFlags = 0;

    protected SDLInit() { throw new UnsupportedOperationException(); }
    public static final class Functions { private Functions() {} }
    public static boolean SDL_Init(int a0) {
        sInitializedFlags |= a0; return DomreiNativeBridge.ensureEglInitialized();
    }
    public static boolean SDL_InitSubSystem(int a0) {
        sInitializedFlags |= a0; return DomreiNativeBridge.ensureEglInitialized();
    }
    public static void SDL_QuitSubSystem(int a0) {
        sInitializedFlags &= ~a0;
    }
    public static int SDL_WasInit(int a0) {
        return a0 == 0 ? sInitializedFlags : (sInitializedFlags & a0);
    }
    public static void SDL_Quit() {
        sInitializedFlags = 0; DomreiNativeBridge.terminateEgl();
    }
    public static boolean SDL_IsMainThread() {
        return false;
    }
    public static boolean nSDL_RunOnMainThread(long a0, long a1, boolean a2) {
        return false;
    }
    public static boolean SDL_RunOnMainThread(SDL_MainThreadCallbackI a0, long a1, boolean a2) {
        return false;
    }
    public static boolean nSDL_SetAppMetadata(long a0, long a1, long a2) {
        return false;
    }
    public static boolean SDL_SetAppMetadata(java.nio.ByteBuffer a0, java.nio.ByteBuffer a1, java.nio.ByteBuffer a2) {
        return false;
    }
    public static boolean SDL_SetAppMetadata(CharSequence a0, CharSequence a1, CharSequence a2) {
        return true;
    }
    public static boolean nSDL_SetAppMetadataProperty(long a0, long a1) {
        return false;
    }
    public static boolean SDL_SetAppMetadataProperty(java.nio.ByteBuffer a0, java.nio.ByteBuffer a1) {
        return true;
    }
    public static boolean SDL_SetAppMetadataProperty(CharSequence a0, CharSequence a1) {
        return true;
    }
    public static long nSDL_GetAppMetadataProperty(long a0) {
        return 0L;
    }
    public static String SDL_GetAppMetadataProperty(java.nio.ByteBuffer a0) {
        return null;
    }
    public static String SDL_GetAppMetadataProperty(CharSequence a0) {
        return null;
    }
}
