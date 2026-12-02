package org.lwjgl.sdl;

import java.nio.*;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryUtil;

public class SDLStdinc {
    public static final float SDL_FLT_EPSILON = 1.1920929E-7f;
    public static final int SDL_INVALID_UNICODE_CODEPOINT = 65533;

    private static void safeFree(java.nio.Buffer b) { if (b != null) { try { MemoryUtil.memFree(b); } catch (Throwable ignored) {} } }
    private static void safeFree(org.lwjgl.system.CustomBuffer<?> b) { if (b != null) { try { MemoryUtil.memFree(b); } catch (Throwable ignored) {} } }

    protected SDLStdinc() { throw new UnsupportedOperationException(); }
    public static final class Functions { private Functions() {} }
    public static long nSDL_malloc(long a0) {
        return MemoryUtil.nmemAlloc(a0);
    }
    public static java.nio.ByteBuffer SDL_malloc(long a0) {
        return MemoryUtil.memAlloc((int) a0);
    }
    public static long nSDL_calloc(long a0, long a1) {
        return MemoryUtil.nmemCalloc(a0, a1);
    }
    public static java.nio.ByteBuffer SDL_calloc(long a0, long a1) {
        return MemoryUtil.memCalloc((int) (a0 * a1));
    }
    public static long nSDL_realloc(long a0, long a1) {
        return MemoryUtil.nmemRealloc(a0, a1);
    }
    public static java.nio.ByteBuffer SDL_realloc(java.nio.ByteBuffer a0, long a1) {
        return null;
    }
    public static void nSDL_free(long a0) {
        if (a0 != 0L) { try { MemoryUtil.nmemFree(a0); } catch (Throwable ignored) {} }
    }
    public static void SDL_free(java.nio.ByteBuffer a0) {
        safeFree(a0);
    }
    public static void SDL_free(java.nio.IntBuffer a0) {
        safeFree(a0);
    }
    public static void SDL_free(java.nio.LongBuffer a0) {
        safeFree(a0);
    }
    public static void SDL_free(org.lwjgl.PointerBuffer a0) {
        safeFree(a0);
    }
    public static void nSDL_GetOriginalMemoryFunctions(long a0, long a1, long a2, long a3) {
        
    }
    public static void SDL_GetOriginalMemoryFunctions(org.lwjgl.PointerBuffer a0, org.lwjgl.PointerBuffer a1, org.lwjgl.PointerBuffer a2, org.lwjgl.PointerBuffer a3) {
        
    }
    public static void nSDL_GetMemoryFunctions(long a0, long a1, long a2, long a3) {
        
    }
    public static void SDL_GetMemoryFunctions(org.lwjgl.PointerBuffer a0, org.lwjgl.PointerBuffer a1, org.lwjgl.PointerBuffer a2, org.lwjgl.PointerBuffer a3) {
        
    }
    public static boolean nSDL_SetMemoryFunctions(long a0, long a1, long a2, long a3) {
        return false;
    }
    public static boolean SDL_SetMemoryFunctions(SDL_malloc_funcI a0, SDL_calloc_funcI a1, SDL_realloc_funcI a2, SDL_free_funcI a3) {
        return false;
    }
    public static long nSDL_aligned_alloc(long a0, long a1) {
        return 0L;
    }
    public static java.nio.ByteBuffer SDL_aligned_alloc(long a0, long a1) {
        return null;
    }
    public static void nSDL_aligned_free(long a0) {
        
    }
    public static void SDL_aligned_free(java.nio.ByteBuffer a0) {
        
    }
    public static int SDL_GetNumAllocations() {
        return (int) 0;
    }
    public static long SDL_GetEnvironment() {
        return 0L;
    }
    public static long SDL_CreateEnvironment(boolean a0) {
        return 0L;
    }
    public static long nSDL_GetEnvironmentVariable(long a0, long a1) {
        return 0L;
    }
    public static String SDL_GetEnvironmentVariable(long a0, java.nio.ByteBuffer a1) {
        return null;
    }
    public static String SDL_GetEnvironmentVariable(long a0, CharSequence a1) {
        return null;
    }
    public static long SDL_GetEnvironmentVariables(long a0) {
        return 0L;
    }
    public static boolean nSDL_SetEnvironmentVariable(long a0, long a1, long a2, boolean a3) {
        return false;
    }
    public static boolean SDL_SetEnvironmentVariable(long a0, java.nio.ByteBuffer a1, java.nio.ByteBuffer a2, boolean a3) {
        return false;
    }
    public static boolean SDL_SetEnvironmentVariable(long a0, CharSequence a1, CharSequence a2, boolean a3) {
        return false;
    }
    public static boolean nSDL_UnsetEnvironmentVariable(long a0, long a1) {
        return false;
    }
    public static boolean SDL_UnsetEnvironmentVariable(long a0, java.nio.ByteBuffer a1) {
        return false;
    }
    public static boolean SDL_UnsetEnvironmentVariable(long a0, CharSequence a1) {
        return false;
    }
    public static void SDL_DestroyEnvironment(long a0) {
        
    }
    public static long nSDL_getenv(long a0) {
        return 0L;
    }
    public static String SDL_getenv(java.nio.ByteBuffer a0) {
        return null;
    }
    public static String SDL_getenv(CharSequence a0) {
        return null;
    }
    public static long nSDL_getenv_unsafe(long a0) {
        return 0L;
    }
    public static String SDL_getenv_unsafe(java.nio.ByteBuffer a0) {
        return null;
    }
    public static String SDL_getenv_unsafe(CharSequence a0) {
        return null;
    }
    public static int nSDL_setenv_unsafe(long a0, long a1, int a2) {
        return (int) 0;
    }
    public static int SDL_setenv_unsafe(java.nio.ByteBuffer a0, java.nio.ByteBuffer a1, int a2) {
        return (int) 0;
    }
    public static int SDL_setenv_unsafe(CharSequence a0, CharSequence a1, int a2) {
        return (int) 0;
    }
    public static int nSDL_unsetenv_unsafe(long a0) {
        return (int) 0;
    }
    public static int SDL_unsetenv_unsafe(java.nio.ByteBuffer a0) {
        return (int) 0;
    }
    public static int SDL_unsetenv_unsafe(CharSequence a0) {
        return (int) 0;
    }
    public static void nSDL_qsort(long a0, long a1, long a2, long a3) {
        
    }
    public static void SDL_qsort(java.nio.ByteBuffer a0, long a1, long a2, SDL_CompareCallbackI a3) {
        
    }
    public static long nSDL_bsearch(long a0, long a1, long a2, long a3, long a4) {
        return 0L;
    }
    public static java.nio.ByteBuffer SDL_bsearch(java.nio.ByteBuffer a0, java.nio.ByteBuffer a1, long a2, long a3, SDL_CompareCallbackI a4) {
        return null;
    }
    public static void nSDL_qsort_r(long a0, long a1, long a2, long a3, long a4) {
        
    }
    public static void SDL_qsort_r(java.nio.ByteBuffer a0, long a1, long a2, SDL_CompareCallback_rI a3, long a4) {
        
    }
    public static long nSDL_bsearch_r(long a0, long a1, long a2, long a3, long a4, long a5) {
        return 0L;
    }
    public static java.nio.ByteBuffer SDL_bsearch_r(java.nio.ByteBuffer a0, java.nio.ByteBuffer a1, long a2, long a3, SDL_CompareCallback_rI a4, long a5) {
        return null;
    }
    public static short nSDL_crc16(short a0, long a1, long a2) {
        return (short) 0;
    }
    public static short SDL_crc16(short a0, java.nio.ByteBuffer a1) {
        return (short) 0;
    }
    public static int nSDL_crc32(int a0, long a1, long a2) {
        return (int) 0;
    }
    public static int SDL_crc32(int a0, java.nio.ByteBuffer a1) {
        return (int) 0;
    }
    public static int nSDL_murmur3_32(long a0, long a1, int a2) {
        return (int) 0;
    }
    public static int SDL_murmur3_32(java.nio.ByteBuffer a0, int a1) {
        return (int) 0;
    }
    public static long nSDL_memset4(long a0, int a1, long a2) {
        return 0L;
    }
    public static long SDL_memset4(java.nio.ByteBuffer a0, int a1) {
        return 0L;
    }
    public static long SDL_memset4(java.nio.IntBuffer a0, int a1) {
        return 0L;
    }
    public static int nSDL_memcmp(long a0, long a1, long a2) {
        return (int) 0;
    }
    public static int SDL_memcmp(java.nio.ByteBuffer a0, java.nio.ByteBuffer a1) {
        return (int) 0;
    }
    public static void SDL_srand(long a0) {
        
    }
    public static int SDL_rand(int a0) {
        return (int) 0;
    }
    public static float SDL_randf() {
        return 0.0f;
    }
    public static int SDL_rand_bits() {
        return (int) 0;
    }
    public static int nSDL_rand_r(long a0, int a1) {
        return (int) 0;
    }
    public static int SDL_rand_r(java.nio.LongBuffer a0, int a1) {
        return (int) 0;
    }
    public static float nSDL_randf_r(long a0) {
        return 0.0f;
    }
    public static float SDL_randf_r(java.nio.LongBuffer a0) {
        return 0.0f;
    }
    public static int nSDL_rand_bits_r(long a0) {
        return (int) 0;
    }
    public static int SDL_rand_bits_r(java.nio.LongBuffer a0) {
        return (int) 0;
    }
    public static int SDL_FOURCC(byte a0, byte a1, byte a2, byte a3) {
        return (int) 0;
    }
}
