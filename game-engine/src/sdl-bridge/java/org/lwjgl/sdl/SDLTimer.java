package org.lwjgl.sdl;

import java.nio.*;
import org.lwjgl.PointerBuffer;

public class SDLTimer {
    public static final int SDL_MS_PER_SECOND = 1000;
    public static final int SDL_US_PER_SECOND = 1000000;
    public static final long SDL_NS_PER_SECOND = 1000000000l;
    public static final int SDL_NS_PER_MS = 1000000;
    public static final int SDL_NS_PER_US = 1000;
    private static final long START_NS = System.nanoTime();

    protected SDLTimer() { throw new UnsupportedOperationException(); }
    public static final class Functions { private Functions() {} }
    public static long SDL_GetTicks() {
        return Math.max(1L, (System.nanoTime() - START_NS) / 1_000_000L);
    }
    public static long SDL_GetTicksNS() {
        return Math.max(1L, System.nanoTime() - START_NS);
    }
    public static long SDL_GetPerformanceCounter() {
        return System.nanoTime();
    }
    public static long SDL_GetPerformanceFrequency() {
        return 1_000_000_000L;
    }
    public static void SDL_Delay(int a0) {
        try { Thread.sleep(Math.max(0, a0)); } catch (InterruptedException ignored) {}
    }
    public static void SDL_DelayNS(long a0) {
        try { Thread.sleep(Math.max(0L, a0 / 1_000_000L), (int) Math.max(0L, a0 % 1_000_000L)); } catch (InterruptedException ignored) {}
    }
    public static void SDL_DelayPrecise(long a0) {
        
    }
    public static int nSDL_AddTimer(int a0, long a1, long a2) {
        return (int) 0;
    }
    public static int SDL_AddTimer(int a0, SDL_TimerCallbackI a1, long a2) {
        return (int) 0;
    }
    public static int nSDL_AddTimerNS(long a0, long a1, long a2) {
        return (int) 0;
    }
    public static int SDL_AddTimerNS(long a0, SDL_NSTimerCallbackI a1, long a2) {
        return (int) 0;
    }
    public static boolean SDL_RemoveTimer(int a0) {
        return false;
    }
    public static long SDL_SECONDS_TO_NS(long a0) {
        return 0L;
    }
    public static long SDL_NS_TO_SECONDS(long a0) {
        return 0L;
    }
    public static long SDL_MS_TO_NS(long a0) {
        return 0L;
    }
    public static long SDL_NS_TO_MS(long a0) {
        return 0L;
    }
    public static long SDL_US_TO_NS(long a0) {
        return 0L;
    }
    public static long SDL_NS_TO_US(long a0) {
        return 0L;
    }
}
