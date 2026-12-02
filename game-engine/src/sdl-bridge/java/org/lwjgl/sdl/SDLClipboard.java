package org.lwjgl.sdl;

import java.nio.*;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import org.lwjgl.PointerBuffer;
import org.lwjgl.glfw.CallbackBridge;

public class SDLClipboard {
    protected SDLClipboard() { throw new UnsupportedOperationException(); }
    public static final class Functions { private Functions() {} }
    public static boolean nSDL_SetClipboardText(long a0) {
        return false;
    }
    public static boolean SDL_SetClipboardText(java.nio.ByteBuffer a0) {
        if (a0 != null) { byte[] arr = new byte[a0.remaining()]; a0.duplicate().get(arr); CallbackBridge.nativeClipboard(CallbackBridge.CLIPBOARD_COPY, arr); } return true;
    }
    public static boolean SDL_SetClipboardText(CharSequence a0) {
        byte[] bytes = (a0 != null ? a0.toString() : "").getBytes(StandardCharsets.UTF_8); CallbackBridge.nativeClipboard(CallbackBridge.CLIPBOARD_COPY, bytes); return true;
    }
    public static long nSDL_GetClipboardText() {
        return 0L;
    }
    public static String SDL_GetClipboardText() {
        String s = CallbackBridge.nativeClipboard(CallbackBridge.CLIPBOARD_PASTE, null); return s != null ? s : "";
    }
    public static boolean SDL_HasClipboardText() {
        String s = CallbackBridge.nativeClipboard(CallbackBridge.CLIPBOARD_PASTE, null); return s != null && !s.isEmpty();
    }
    public static boolean nSDL_SetPrimarySelectionText(long a0) {
        return false;
    }
    public static boolean SDL_SetPrimarySelectionText(java.nio.ByteBuffer a0) {
        return false;
    }
    public static boolean SDL_SetPrimarySelectionText(CharSequence a0) {
        return false;
    }
    public static long nSDL_GetPrimarySelectionText() {
        return 0L;
    }
    public static String SDL_GetPrimarySelectionText() {
        return null;
    }
    public static boolean SDL_HasPrimarySelectionText() {
        return false;
    }
    public static boolean nSDL_SetClipboardData(long a0, long a1, long a2, long a3, long a4) {
        return false;
    }
    public static boolean SDL_SetClipboardData(SDL_ClipboardDataCallbackI a0, SDL_ClipboardCleanupCallbackI a1, long a2, org.lwjgl.PointerBuffer a3) {
        return false;
    }
    public static boolean SDL_ClearClipboardData() {
        CallbackBridge.nativeClipboard(CallbackBridge.CLIPBOARD_COPY, new byte[0]); return true;
    }
    public static long nSDL_GetClipboardData(long a0, long a1) {
        return 0L;
    }
    public static java.nio.ByteBuffer SDL_GetClipboardData(java.nio.ByteBuffer a0) {
        return null;
    }
    public static java.nio.ByteBuffer SDL_GetClipboardData(CharSequence a0) {
        return null;
    }
    public static boolean nSDL_HasClipboardData(long a0) {
        return false;
    }
    public static boolean SDL_HasClipboardData(java.nio.ByteBuffer a0) {
        return false;
    }
    public static boolean SDL_HasClipboardData(CharSequence a0) {
        return false;
    }
    public static long nSDL_GetClipboardMimeTypes(long a0) {
        return 0L;
    }
    public static org.lwjgl.PointerBuffer SDL_GetClipboardMimeTypes() {
        return null;
    }
}
