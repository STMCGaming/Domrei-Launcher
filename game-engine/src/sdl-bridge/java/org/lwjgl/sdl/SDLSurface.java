package org.lwjgl.sdl;

import java.nio.*;
import java.nio.ByteBuffer;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryUtil;

public class SDLSurface {
    public static final int SDL_SURFACE_PREALLOCATED = 1;
    public static final int SDL_SURFACE_LOCK_NEEDED = 2;
    public static final int SDL_SURFACE_LOCKED = 4;
    public static final int SDL_SURFACE_SIMD_ALIGNED = 8;
    public static final int SDL_SCALEMODE_INVALID = -1;
    public static final int SDL_SCALEMODE_NEAREST = 0;
    public static final int SDL_SCALEMODE_LINEAR = 1;
    public static final int SDL_SCALEMODE_PIXELART = 2;
    public static final int SDL_FLIP_NONE = 0;
    public static final int SDL_FLIP_HORIZONTAL = 1;
    public static final int SDL_FLIP_VERTICAL = 2;
    public static final int SDL_FLIP_HORIZONTAL_AND_VERTICAL = 3;
    public static final String SDL_PROP_SURFACE_SDR_WHITE_POINT_FLOAT = "\"SDL.surface.SDR_white_point\"";
    public static final String SDL_PROP_SURFACE_HDR_HEADROOM_FLOAT = "\"SDL.surface.HDR_headroom\"";
    public static final String SDL_PROP_SURFACE_TONEMAP_OPERATOR_STRING = "\"SDL.surface.tonemap\"";
    public static final String SDL_PROP_SURFACE_HOTSPOT_X_NUMBER = "\"SDL.surface.hotspot.x\"";
    public static final String SDL_PROP_SURFACE_HOTSPOT_Y_NUMBER = "\"SDL.surface.hotspot.y\"";
    public static final String SDL_PROP_SURFACE_ROTATION_FLOAT = "\"SDL.surface.rotation\"";
    protected SDLSurface() { throw new UnsupportedOperationException(); }
    public static final class Functions { private Functions() {} }
    public static long nSDL_CreateSurface(int a0, int a1, int a2) {
        return 0L;
    }
    public static SDL_Surface SDL_CreateSurface(int a0, int a1, int a2) {
        ByteBuffer buf = MemoryUtil.memCalloc(SDL_Surface.SIZEOF); SDL_Surface s = SDL_Surface.create(MemoryUtil.memAddress(buf)); s.w(a0).h(a1).format(a2).pitch(a0 * 4).refcount(1); return s;
    }
    public static long nSDL_CreateSurfaceFrom(int a0, int a1, int a2, long a3, int a4) {
        return 0L;
    }
    public static SDL_Surface SDL_CreateSurfaceFrom(int a0, int a1, int a2, java.nio.ByteBuffer a3, int a4) {
        ByteBuffer buf = MemoryUtil.memCalloc(SDL_Surface.SIZEOF); SDL_Surface s = SDL_Surface.create(MemoryUtil.memAddress(buf)); s.w(a0).h(a1).format(a2).pixels(a3).pitch(a4).refcount(1); return s;
    }
    public static void nSDL_DestroySurface(long a0) {
        
    }
    public static void SDL_DestroySurface(SDL_Surface a0) {
        if (a0 != null && a0.address() != 0L) { try { MemoryUtil.nmemFree(a0.address()); } catch (Throwable ignored) {} }
    }
    public static int nSDL_GetSurfaceProperties(long a0) {
        return (int) 0;
    }
    public static int SDL_GetSurfaceProperties(SDL_Surface a0) {
        return (int) 0;
    }
    public static boolean nSDL_SetSurfaceColorspace(long a0, int a1) {
        return false;
    }
    public static boolean SDL_SetSurfaceColorspace(SDL_Surface a0, int a1) {
        return false;
    }
    public static int nSDL_GetSurfaceColorspace(long a0) {
        return (int) 0;
    }
    public static int SDL_GetSurfaceColorspace(SDL_Surface a0) {
        return (int) 0;
    }
    public static long nSDL_CreateSurfacePalette(long a0) {
        return 0L;
    }
    public static SDL_Palette SDL_CreateSurfacePalette(SDL_Surface a0) {
        return null;
    }
    public static boolean nSDL_SetSurfacePalette(long a0, long a1) {
        return false;
    }
    public static boolean SDL_SetSurfacePalette(SDL_Surface a0, SDL_Palette a1) {
        return false;
    }
    public static long nSDL_GetSurfacePalette(long a0) {
        return 0L;
    }
    public static SDL_Palette SDL_GetSurfacePalette(SDL_Surface a0) {
        return null;
    }
    public static boolean nSDL_AddSurfaceAlternateImage(long a0, long a1) {
        return false;
    }
    public static boolean SDL_AddSurfaceAlternateImage(SDL_Surface a0, SDL_Surface a1) {
        return true;
    }
    public static boolean nSDL_SurfaceHasAlternateImages(long a0) {
        return false;
    }
    public static boolean SDL_SurfaceHasAlternateImages(SDL_Surface a0) {
        return false;
    }
    public static long nSDL_GetSurfaceImages(long a0, long a1) {
        return 0L;
    }
    public static org.lwjgl.PointerBuffer SDL_GetSurfaceImages(SDL_Surface a0) {
        return null;
    }
    public static void nSDL_RemoveSurfaceAlternateImages(long a0) {
        
    }
    public static void SDL_RemoveSurfaceAlternateImages(SDL_Surface a0) {
        
    }
    public static boolean nSDL_LockSurface(long a0) {
        return false;
    }
    public static boolean SDL_LockSurface(SDL_Surface a0) {
        return false;
    }
    public static void nSDL_UnlockSurface(long a0) {
        
    }
    public static void SDL_UnlockSurface(SDL_Surface a0) {
        
    }
    public static long nSDL_LoadSurface_IO(long a0, boolean a1) {
        return 0L;
    }
    public static SDL_Surface SDL_LoadSurface_IO(long a0, boolean a1) {
        return null;
    }
    public static long nSDL_LoadSurface(long a0) {
        return 0L;
    }
    public static SDL_Surface SDL_LoadSurface(java.nio.ByteBuffer a0) {
        return null;
    }
    public static SDL_Surface SDL_LoadSurface(CharSequence a0) {
        return null;
    }
    public static long nSDL_LoadBMP_IO(long a0, boolean a1) {
        return 0L;
    }
    public static SDL_Surface SDL_LoadBMP_IO(long a0, boolean a1) {
        return null;
    }
    public static long nSDL_LoadBMP(long a0) {
        return 0L;
    }
    public static SDL_Surface SDL_LoadBMP(java.nio.ByteBuffer a0) {
        return null;
    }
    public static SDL_Surface SDL_LoadBMP(CharSequence a0) {
        return null;
    }
    public static boolean nSDL_SaveBMP_IO(long a0, long a1, boolean a2) {
        return false;
    }
    public static boolean SDL_SaveBMP_IO(SDL_Surface a0, long a1, boolean a2) {
        return false;
    }
    public static boolean nSDL_SaveBMP(long a0, long a1) {
        return false;
    }
    public static boolean SDL_SaveBMP(SDL_Surface a0, java.nio.ByteBuffer a1) {
        return false;
    }
    public static boolean SDL_SaveBMP(SDL_Surface a0, CharSequence a1) {
        return false;
    }
    public static long nSDL_LoadPNG_IO(long a0, boolean a1) {
        return 0L;
    }
    public static SDL_Surface SDL_LoadPNG_IO(long a0, boolean a1) {
        return null;
    }
    public static long nSDL_LoadPNG(long a0) {
        return 0L;
    }
    public static SDL_Surface SDL_LoadPNG(java.nio.ByteBuffer a0) {
        return null;
    }
    public static SDL_Surface SDL_LoadPNG(CharSequence a0) {
        return null;
    }
    public static boolean nSDL_SavePNG_IO(long a0, long a1, boolean a2) {
        return false;
    }
    public static boolean SDL_SavePNG_IO(SDL_Surface a0, long a1, boolean a2) {
        return false;
    }
    public static boolean nSDL_SavePNG(long a0, long a1) {
        return false;
    }
    public static boolean SDL_SavePNG(SDL_Surface a0, java.nio.ByteBuffer a1) {
        return false;
    }
    public static boolean SDL_SavePNG(SDL_Surface a0, CharSequence a1) {
        return false;
    }
    public static boolean nSDL_SetSurfaceRLE(long a0, boolean a1) {
        return false;
    }
    public static boolean SDL_SetSurfaceRLE(SDL_Surface a0, boolean a1) {
        return false;
    }
    public static boolean nSDL_SurfaceHasRLE(long a0) {
        return false;
    }
    public static boolean SDL_SurfaceHasRLE(SDL_Surface a0) {
        return false;
    }
    public static boolean nSDL_SetSurfaceColorKey(long a0, boolean a1, int a2) {
        return false;
    }
    public static boolean SDL_SetSurfaceColorKey(SDL_Surface a0, boolean a1, int a2) {
        return false;
    }
    public static boolean nSDL_SurfaceHasColorKey(long a0) {
        return false;
    }
    public static boolean SDL_SurfaceHasColorKey(SDL_Surface a0) {
        return false;
    }
    public static boolean nSDL_GetSurfaceColorKey(long a0, long a1) {
        return false;
    }
    public static boolean SDL_GetSurfaceColorKey(SDL_Surface a0, java.nio.IntBuffer a1) {
        return false;
    }
    public static boolean nSDL_SetSurfaceColorMod(long a0, byte a1, byte a2, byte a3) {
        return false;
    }
    public static boolean SDL_SetSurfaceColorMod(SDL_Surface a0, byte a1, byte a2, byte a3) {
        return false;
    }
    public static boolean nSDL_GetSurfaceColorMod(long a0, long a1, long a2, long a3) {
        return false;
    }
    public static boolean SDL_GetSurfaceColorMod(SDL_Surface a0, java.nio.ByteBuffer a1, java.nio.ByteBuffer a2, java.nio.ByteBuffer a3) {
        return false;
    }
    public static boolean nSDL_SetSurfaceAlphaMod(long a0, byte a1) {
        return false;
    }
    public static boolean SDL_SetSurfaceAlphaMod(SDL_Surface a0, byte a1) {
        return false;
    }
    public static boolean nSDL_GetSurfaceAlphaMod(long a0, long a1) {
        return false;
    }
    public static boolean SDL_GetSurfaceAlphaMod(SDL_Surface a0, java.nio.ByteBuffer a1) {
        return false;
    }
    public static boolean nSDL_SetSurfaceBlendMode(long a0, int a1) {
        return false;
    }
    public static boolean SDL_SetSurfaceBlendMode(SDL_Surface a0, int a1) {
        return false;
    }
    public static boolean nSDL_GetSurfaceBlendMode(long a0, long a1) {
        return false;
    }
    public static boolean SDL_GetSurfaceBlendMode(SDL_Surface a0, java.nio.IntBuffer a1) {
        return false;
    }
    public static boolean nSDL_SetSurfaceClipRect(long a0, long a1) {
        return false;
    }
    public static boolean SDL_SetSurfaceClipRect(SDL_Surface a0, SDL_Rect a1) {
        return false;
    }
    public static boolean nSDL_GetSurfaceClipRect(long a0, long a1) {
        return false;
    }
    public static boolean SDL_GetSurfaceClipRect(SDL_Surface a0, SDL_Rect a1) {
        return false;
    }
    public static boolean nSDL_FlipSurface(long a0, int a1) {
        return false;
    }
    public static boolean SDL_FlipSurface(SDL_Surface a0, int a1) {
        return false;
    }
    public static long nSDL_RotateSurface(long a0, float a1) {
        return 0L;
    }
    public static SDL_Surface SDL_RotateSurface(SDL_Surface a0, float a1) {
        return null;
    }
    public static long nSDL_DuplicateSurface(long a0) {
        return 0L;
    }
    public static SDL_Surface SDL_DuplicateSurface(SDL_Surface a0) {
        return null;
    }
    public static long nSDL_ScaleSurface(long a0, int a1, int a2, int a3) {
        return 0L;
    }
    public static SDL_Surface SDL_ScaleSurface(SDL_Surface a0, int a1, int a2, int a3) {
        return null;
    }
    public static long nSDL_ConvertSurface(long a0, int a1) {
        return 0L;
    }
    public static SDL_Surface SDL_ConvertSurface(SDL_Surface a0, int a1) {
        return null;
    }
    public static long nSDL_ConvertSurfaceAndColorspace(long a0, int a1, long a2, int a3, int a4) {
        return 0L;
    }
    public static SDL_Surface SDL_ConvertSurfaceAndColorspace(SDL_Surface a0, int a1, SDL_Palette a2, int a3, int a4) {
        return null;
    }
    public static boolean nSDL_ConvertPixels(int a0, int a1, int a2, long a3, int a4, int a5, long a6, int a7) {
        return false;
    }
    public static boolean SDL_ConvertPixels(int a0, int a1, int a2, java.nio.ByteBuffer a3, int a4, int a5, java.nio.ByteBuffer a6, int a7) {
        return false;
    }
    public static boolean nSDL_ConvertPixelsAndColorspace(int a0, int a1, int a2, int a3, int a4, long a5, int a6, int a7, int a8, int a9, long a10, int a11) {
        return false;
    }
    public static boolean SDL_ConvertPixelsAndColorspace(int a0, int a1, int a2, int a3, int a4, java.nio.ByteBuffer a5, int a6, int a7, int a8, int a9, java.nio.ByteBuffer a10, int a11) {
        return false;
    }
    public static boolean nSDL_PremultiplyAlpha(int a0, int a1, int a2, long a3, int a4, int a5, long a6, int a7, boolean a8) {
        return false;
    }
    public static boolean SDL_PremultiplyAlpha(int a0, int a1, int a2, java.nio.ByteBuffer a3, int a4, int a5, java.nio.ByteBuffer a6, int a7, boolean a8) {
        return false;
    }
    public static boolean nSDL_PremultiplySurfaceAlpha(long a0, boolean a1) {
        return false;
    }
    public static boolean SDL_PremultiplySurfaceAlpha(SDL_Surface a0, boolean a1) {
        return false;
    }
    public static boolean nSDL_ClearSurface(long a0, float a1, float a2, float a3, float a4) {
        return false;
    }
    public static boolean SDL_ClearSurface(SDL_Surface a0, float a1, float a2, float a3, float a4) {
        return false;
    }
    public static boolean nSDL_FillSurfaceRect(long a0, long a1, int a2) {
        return false;
    }
    public static boolean SDL_FillSurfaceRect(SDL_Surface a0, SDL_Rect a1, int a2) {
        return false;
    }
    public static boolean nSDL_FillSurfaceRects(long a0, long a1, int a2, int a3) {
        return false;
    }
    public static boolean SDL_FillSurfaceRects(SDL_Surface a0, SDL_Rect.Buffer a1, int a2) {
        return false;
    }
    public static boolean nSDL_BlitSurface(long a0, long a1, long a2, long a3) {
        return false;
    }
    public static boolean SDL_BlitSurface(SDL_Surface a0, SDL_Rect a1, SDL_Surface a2, SDL_Rect a3) {
        return false;
    }
    public static boolean nSDL_BlitSurfaceUnchecked(long a0, long a1, long a2, long a3) {
        return false;
    }
    public static boolean SDL_BlitSurfaceUnchecked(SDL_Surface a0, SDL_Rect a1, SDL_Surface a2, SDL_Rect a3) {
        return false;
    }
    public static boolean nSDL_BlitSurfaceScaled(long a0, long a1, long a2, long a3, int a4) {
        return false;
    }
    public static boolean SDL_BlitSurfaceScaled(SDL_Surface a0, SDL_Rect a1, SDL_Surface a2, SDL_Rect a3, int a4) {
        return false;
    }
    public static boolean nSDL_BlitSurfaceUncheckedScaled(long a0, long a1, long a2, long a3, int a4) {
        return false;
    }
    public static boolean SDL_BlitSurfaceUncheckedScaled(SDL_Surface a0, SDL_Rect a1, SDL_Surface a2, SDL_Rect a3, int a4) {
        return false;
    }
    public static boolean nSDL_StretchSurface(long a0, long a1, long a2, long a3, int a4) {
        return false;
    }
    public static boolean SDL_StretchSurface(SDL_Surface a0, SDL_Rect a1, SDL_Surface a2, SDL_Rect a3, int a4) {
        return false;
    }
    public static boolean nSDL_BlitSurfaceTiled(long a0, long a1, long a2, long a3) {
        return false;
    }
    public static boolean SDL_BlitSurfaceTiled(SDL_Surface a0, SDL_Rect a1, SDL_Surface a2, SDL_Rect a3) {
        return false;
    }
    public static boolean nSDL_BlitSurfaceTiledWithScale(long a0, long a1, float a2, int a3, long a4, long a5) {
        return false;
    }
    public static boolean SDL_BlitSurfaceTiledWithScale(SDL_Surface a0, SDL_Rect a1, float a2, int a3, SDL_Surface a4, SDL_Rect a5) {
        return false;
    }
    public static boolean nSDL_BlitSurface9Grid(long a0, long a1, int a2, int a3, int a4, int a5, float a6, int a7, long a8, long a9) {
        return false;
    }
    public static boolean SDL_BlitSurface9Grid(SDL_Surface a0, SDL_Rect a1, int a2, int a3, int a4, int a5, float a6, int a7, SDL_Surface a8, SDL_Rect a9) {
        return false;
    }
    public static int nSDL_MapSurfaceRGB(long a0, byte a1, byte a2, byte a3) {
        return (int) 0;
    }
    public static int SDL_MapSurfaceRGB(SDL_Surface a0, byte a1, byte a2, byte a3) {
        return (int) 0;
    }
    public static int nSDL_MapSurfaceRGBA(long a0, byte a1, byte a2, byte a3, byte a4) {
        return (int) 0;
    }
    public static int SDL_MapSurfaceRGBA(SDL_Surface a0, byte a1, byte a2, byte a3, byte a4) {
        return (int) 0;
    }
    public static boolean nSDL_ReadSurfacePixel(long a0, int a1, int a2, long a3, long a4, long a5, long a6) {
        return false;
    }
    public static boolean SDL_ReadSurfacePixel(SDL_Surface a0, int a1, int a2, java.nio.ByteBuffer a3, java.nio.ByteBuffer a4, java.nio.ByteBuffer a5, java.nio.ByteBuffer a6) {
        return false;
    }
    public static boolean nSDL_ReadSurfacePixelFloat(long a0, int a1, int a2, long a3, long a4, long a5, long a6) {
        return false;
    }
    public static boolean SDL_ReadSurfacePixelFloat(SDL_Surface a0, int a1, int a2, java.nio.FloatBuffer a3, java.nio.FloatBuffer a4, java.nio.FloatBuffer a5, java.nio.FloatBuffer a6) {
        return false;
    }
    public static boolean nSDL_WriteSurfacePixel(long a0, int a1, int a2, byte a3, byte a4, byte a5, byte a6) {
        return false;
    }
    public static boolean SDL_WriteSurfacePixel(SDL_Surface a0, int a1, int a2, byte a3, byte a4, byte a5, byte a6) {
        return false;
    }
    public static boolean nSDL_WriteSurfacePixelFloat(long a0, int a1, int a2, float a3, float a4, float a5, float a6) {
        return false;
    }
    public static boolean SDL_WriteSurfacePixelFloat(SDL_Surface a0, int a1, int a2, float a3, float a4, float a5, float a6) {
        return false;
    }
    public static boolean SDL_MUSTLOCK(SDL_Surface a0) {
        return false;
    }
}
