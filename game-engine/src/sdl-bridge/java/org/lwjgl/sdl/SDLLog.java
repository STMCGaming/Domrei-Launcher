package org.lwjgl.sdl;

import java.nio.*;
import org.lwjgl.PointerBuffer;

public class SDLLog {
    public static final int SDL_LOG_CATEGORY_APPLICATION = 0;
    public static final int SDL_LOG_CATEGORY_ERROR = 1;
    public static final int SDL_LOG_CATEGORY_ASSERT = 2;
    public static final int SDL_LOG_CATEGORY_SYSTEM = 3;
    public static final int SDL_LOG_CATEGORY_AUDIO = 4;
    public static final int SDL_LOG_CATEGORY_VIDEO = 5;
    public static final int SDL_LOG_CATEGORY_RENDER = 6;
    public static final int SDL_LOG_CATEGORY_INPUT = 7;
    public static final int SDL_LOG_CATEGORY_TEST = 8;
    public static final int SDL_LOG_CATEGORY_GPU = 9;
    public static final int SDL_LOG_CATEGORY_RESERVED2 = 10;
    public static final int SDL_LOG_CATEGORY_RESERVED3 = 11;
    public static final int SDL_LOG_CATEGORY_RESERVED4 = 12;
    public static final int SDL_LOG_CATEGORY_RESERVED5 = 13;
    public static final int SDL_LOG_CATEGORY_RESERVED6 = 14;
    public static final int SDL_LOG_CATEGORY_RESERVED7 = 15;
    public static final int SDL_LOG_CATEGORY_RESERVED8 = 16;
    public static final int SDL_LOG_CATEGORY_RESERVED9 = 17;
    public static final int SDL_LOG_CATEGORY_RESERVED10 = 18;
    public static final int SDL_LOG_CATEGORY_CUSTOM = 19;
    public static final int SDL_LOG_PRIORITY_INVALID = 0;
    public static final int SDL_LOG_PRIORITY_TRACE = 1;
    public static final int SDL_LOG_PRIORITY_VERBOSE = 2;
    public static final int SDL_LOG_PRIORITY_DEBUG = 3;
    public static final int SDL_LOG_PRIORITY_INFO = 4;
    public static final int SDL_LOG_PRIORITY_WARN = 5;
    public static final int SDL_LOG_PRIORITY_ERROR = 6;
    public static final int SDL_LOG_PRIORITY_CRITICAL = 7;
    public static final int SDL_LOG_PRIORITY_COUNT = 8;
    protected SDLLog() { throw new UnsupportedOperationException(); }
    public static final class Functions { private Functions() {} }
    public static void SDL_SetLogPriorities(int a0) {
        
    }
    public static void SDL_SetLogPriority(int a0, int a1) {
        
    }
    public static int SDL_GetLogPriority(int a0) {
        return (int) 0;
    }
    public static void SDL_ResetLogPriorities() {
        
    }
    public static boolean nSDL_SetLogPriorityPrefix(int a0, long a1) {
        return false;
    }
    public static boolean SDL_SetLogPriorityPrefix(int a0, java.nio.ByteBuffer a1) {
        return false;
    }
    public static boolean SDL_SetLogPriorityPrefix(int a0, CharSequence a1) {
        return false;
    }
    public static void nSDL_Log(long a0) {
        
    }
    public static void SDL_Log(java.nio.ByteBuffer a0) {
        
    }
    public static void SDL_Log(CharSequence a0) {
        
    }
    public static void nSDL_LogTrace(int a0, long a1) {
        
    }
    public static void SDL_LogTrace(int a0, java.nio.ByteBuffer a1) {
        
    }
    public static void SDL_LogTrace(int a0, CharSequence a1) {
        
    }
    public static void nSDL_LogVerbose(int a0, long a1) {
        
    }
    public static void SDL_LogVerbose(int a0, java.nio.ByteBuffer a1) {
        
    }
    public static void SDL_LogVerbose(int a0, CharSequence a1) {
        
    }
    public static void nSDL_LogDebug(int a0, long a1) {
        
    }
    public static void SDL_LogDebug(int a0, java.nio.ByteBuffer a1) {
        
    }
    public static void SDL_LogDebug(int a0, CharSequence a1) {
        
    }
    public static void nSDL_LogInfo(int a0, long a1) {
        
    }
    public static void SDL_LogInfo(int a0, java.nio.ByteBuffer a1) {
        
    }
    public static void SDL_LogInfo(int a0, CharSequence a1) {
        
    }
    public static void nSDL_LogWarn(int a0, long a1) {
        
    }
    public static void SDL_LogWarn(int a0, java.nio.ByteBuffer a1) {
        
    }
    public static void SDL_LogWarn(int a0, CharSequence a1) {
        
    }
    public static void nSDL_LogError(int a0, long a1) {
        
    }
    public static void SDL_LogError(int a0, java.nio.ByteBuffer a1) {
        
    }
    public static void SDL_LogError(int a0, CharSequence a1) {
        
    }
    public static void nSDL_LogCritical(int a0, long a1) {
        
    }
    public static void SDL_LogCritical(int a0, java.nio.ByteBuffer a1) {
        
    }
    public static void SDL_LogCritical(int a0, CharSequence a1) {
        
    }
    public static void nSDL_LogMessage(int a0, int a1, long a2) {
        
    }
    public static void SDL_LogMessage(int a0, int a1, java.nio.ByteBuffer a2) {
        
    }
    public static void SDL_LogMessage(int a0, int a1, CharSequence a2) {
        
    }
    public static void nSDL_LogMessageV(int a0, int a1, long a2, long a3) {
        
    }
    public static void SDL_LogMessageV(int a0, int a1, java.nio.ByteBuffer a2, long a3) {
        
    }
    public static void SDL_LogMessageV(int a0, int a1, CharSequence a2, long a3) {
        
    }
    public static long nSDL_GetDefaultLogOutputFunction() {
        return 0L;
    }
    public static SDL_LogOutputFunction SDL_GetDefaultLogOutputFunction() {
        return null;
    }
    public static void nSDL_GetLogOutputFunction(long a0, long a1) {
        
    }
    public static void SDL_GetLogOutputFunction(org.lwjgl.PointerBuffer a0, org.lwjgl.PointerBuffer a1) {
        
    }
    public static void nSDL_SetLogOutputFunction(long a0, long a1) {
        
    }
    public static void SDL_SetLogOutputFunction(SDL_LogOutputFunctionI a0, long a1) {
        
    }
}
