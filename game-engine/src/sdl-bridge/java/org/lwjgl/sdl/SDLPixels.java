package org.lwjgl.sdl;

import java.nio.*;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.concurrent.ConcurrentHashMap;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryUtil;

public class SDLPixels {
    public static final int SDL_ALPHA_OPAQUE = 255;
    public static final int SDL_ALPHA_TRANSPARENT = 0;
    public static final float SDL_ALPHA_OPAQUE_FLOAT = 1.0f;
    public static final float SDL_ALPHA_TRANSPARENT_FLOAT = 0.0f;
    public static final int SDL_PIXELTYPE_UNKNOWN = 0;
    public static final int SDL_PIXELTYPE_INDEX1 = 1;
    public static final int SDL_PIXELTYPE_INDEX4 = 2;
    public static final int SDL_PIXELTYPE_INDEX8 = 3;
    public static final int SDL_PIXELTYPE_PACKED8 = 4;
    public static final int SDL_PIXELTYPE_PACKED16 = 5;
    public static final int SDL_PIXELTYPE_PACKED32 = 6;
    public static final int SDL_PIXELTYPE_ARRAYU8 = 7;
    public static final int SDL_PIXELTYPE_ARRAYU16 = 8;
    public static final int SDL_PIXELTYPE_ARRAYU32 = 9;
    public static final int SDL_PIXELTYPE_ARRAYF16 = 10;
    public static final int SDL_PIXELTYPE_ARRAYF32 = 11;
    public static final int SDL_PIXELTYPE_INDEX2 = 12;
    public static final int SDL_BITMAPORDER_NONE = 0;
    public static final int SDL_BITMAPORDER_4321 = 1;
    public static final int SDL_BITMAPORDER_1234 = 2;
    public static final int SDL_PACKEDORDER_NONE = 0;
    public static final int SDL_PACKEDORDER_XRGB = 1;
    public static final int SDL_PACKEDORDER_RGBX = 2;
    public static final int SDL_PACKEDORDER_ARGB = 3;
    public static final int SDL_PACKEDORDER_RGBA = 4;
    public static final int SDL_PACKEDORDER_XBGR = 5;
    public static final int SDL_PACKEDORDER_BGRX = 6;
    public static final int SDL_PACKEDORDER_ABGR = 7;
    public static final int SDL_PACKEDORDER_BGRA = 8;
    public static final int SDL_ARRAYORDER_NONE = 0;
    public static final int SDL_ARRAYORDER_RGB = 1;
    public static final int SDL_ARRAYORDER_RGBA = 2;
    public static final int SDL_ARRAYORDER_ARGB = 3;
    public static final int SDL_ARRAYORDER_BGR = 4;
    public static final int SDL_ARRAYORDER_BGRA = 5;
    public static final int SDL_ARRAYORDER_ABGR = 6;
    public static final int SDL_PACKEDLAYOUT_NONE = 0;
    public static final int SDL_PACKEDLAYOUT_332 = 1;
    public static final int SDL_PACKEDLAYOUT_4444 = 2;
    public static final int SDL_PACKEDLAYOUT_1555 = 3;
    public static final int SDL_PACKEDLAYOUT_5551 = 4;
    public static final int SDL_PACKEDLAYOUT_565 = 5;
    public static final int SDL_PACKEDLAYOUT_8888 = 6;
    public static final int SDL_PACKEDLAYOUT_2101010 = 7;
    public static final int SDL_PACKEDLAYOUT_1010102 = 8;
    public static final int SDL_PIXELFORMAT_UNKNOWN = 0;
    public static final int SDL_PIXELFORMAT_INDEX1LSB = 286261504;
    public static final int SDL_PIXELFORMAT_INDEX1MSB = 287310080;
    public static final int SDL_PIXELFORMAT_INDEX2LSB = 470811136;
    public static final int SDL_PIXELFORMAT_INDEX2MSB = 471859712;
    public static final int SDL_PIXELFORMAT_INDEX4LSB = 303039488;
    public static final int SDL_PIXELFORMAT_INDEX4MSB = 304088064;
    public static final int SDL_PIXELFORMAT_INDEX8 = 318769153;
    public static final int SDL_PIXELFORMAT_RGB332 = 336660481;
    public static final int SDL_PIXELFORMAT_XRGB4444 = 353504258;
    public static final int SDL_PIXELFORMAT_XBGR4444 = 357698562;
    public static final int SDL_PIXELFORMAT_XRGB1555 = 353570562;
    public static final int SDL_PIXELFORMAT_XBGR1555 = 357764866;
    public static final int SDL_PIXELFORMAT_ARGB4444 = 355602434;
    public static final int SDL_PIXELFORMAT_RGBA4444 = 356651010;
    public static final int SDL_PIXELFORMAT_ABGR4444 = 359796738;
    public static final int SDL_PIXELFORMAT_BGRA4444 = 360845314;
    public static final int SDL_PIXELFORMAT_ARGB1555 = 355667970;
    public static final int SDL_PIXELFORMAT_RGBA5551 = 356782082;
    public static final int SDL_PIXELFORMAT_ABGR1555 = 359862274;
    public static final int SDL_PIXELFORMAT_BGRA5551 = 360976386;
    public static final int SDL_PIXELFORMAT_RGB565 = 353701890;
    public static final int SDL_PIXELFORMAT_BGR565 = 357896194;
    public static final int SDL_PIXELFORMAT_RGB24 = 386930691;
    public static final int SDL_PIXELFORMAT_BGR24 = 390076419;
    public static final int SDL_PIXELFORMAT_XRGB8888 = 370546692;
    public static final int SDL_PIXELFORMAT_RGBX8888 = 371595268;
    public static final int SDL_PIXELFORMAT_XBGR8888 = 374740996;
    public static final int SDL_PIXELFORMAT_BGRX8888 = 375789572;
    public static final int SDL_PIXELFORMAT_ARGB8888 = 372645892;
    public static final int SDL_PIXELFORMAT_RGBA8888 = 373694468;
    public static final int SDL_PIXELFORMAT_ABGR8888 = 376840196;
    public static final int SDL_PIXELFORMAT_BGRA8888 = 377888772;
    public static final int SDL_PIXELFORMAT_XRGB2101010 = 370614276;
    public static final int SDL_PIXELFORMAT_XBGR2101010 = 374808580;
    public static final int SDL_PIXELFORMAT_ARGB2101010 = 372711428;
    public static final int SDL_PIXELFORMAT_ABGR2101010 = 376905732;
    public static final int SDL_PIXELFORMAT_RGB48 = 403714054;
    public static final int SDL_PIXELFORMAT_BGR48 = 406859782;
    public static final int SDL_PIXELFORMAT_RGBA64 = 404766728;
    public static final int SDL_PIXELFORMAT_ARGB64 = 405815304;
    public static final int SDL_PIXELFORMAT_BGRA64 = 407912456;
    public static final int SDL_PIXELFORMAT_ABGR64 = 408961032;
    public static final int SDL_PIXELFORMAT_RGB48_FLOAT = 437268486;
    public static final int SDL_PIXELFORMAT_BGR48_FLOAT = 440414214;
    public static final int SDL_PIXELFORMAT_RGBA64_FLOAT = 438321160;
    public static final int SDL_PIXELFORMAT_ARGB64_FLOAT = 439369736;
    public static final int SDL_PIXELFORMAT_BGRA64_FLOAT = 441466888;
    public static final int SDL_PIXELFORMAT_ABGR64_FLOAT = 442515464;
    public static final int SDL_PIXELFORMAT_RGB96_FLOAT = 454057996;
    public static final int SDL_PIXELFORMAT_BGR96_FLOAT = 457203724;
    public static final int SDL_PIXELFORMAT_RGBA128_FLOAT = 455114768;
    public static final int SDL_PIXELFORMAT_ARGB128_FLOAT = 456163344;
    public static final int SDL_PIXELFORMAT_BGRA128_FLOAT = 458260496;
    public static final int SDL_PIXELFORMAT_ABGR128_FLOAT = 459309072;
    public static final int SDL_PIXELFORMAT_YV12 = 842094169;
    public static final int SDL_PIXELFORMAT_IYUV = 1448433993;
    public static final int SDL_PIXELFORMAT_YUY2 = 844715353;
    public static final int SDL_PIXELFORMAT_UYVY = 1498831189;
    public static final int SDL_PIXELFORMAT_YVYU = 1431918169;
    public static final int SDL_PIXELFORMAT_NV12 = 842094158;
    public static final int SDL_PIXELFORMAT_NV21 = 825382478;
    public static final int SDL_PIXELFORMAT_P010 = 808530000;
    public static final int SDL_PIXELFORMAT_EXTERNAL_OES = 542328143;
    public static final int SDL_PIXELFORMAT_MJPG = 1196444237;
    public static final int SDL_COLOR_TYPE_UNKNOWN = 0;
    public static final int SDL_COLOR_TYPE_RGB = 1;
    public static final int SDL_COLOR_TYPE_YCBCR = 2;
    public static final int SDL_COLOR_RANGE_UNKNOWN = 0;
    public static final int SDL_COLOR_RANGE_LIMITED = 1;
    public static final int SDL_COLOR_RANGE_FULL = 2;
    public static final int SDL_COLOR_PRIMARIES_UNKNOWN = 0;
    public static final int SDL_COLOR_PRIMARIES_BT709 = 1;
    public static final int SDL_COLOR_PRIMARIES_UNSPECIFIED = 2;
    public static final int SDL_COLOR_PRIMARIES_BT470M = 4;
    public static final int SDL_COLOR_PRIMARIES_BT470BG = 5;
    public static final int SDL_COLOR_PRIMARIES_BT601 = 6;
    public static final int SDL_COLOR_PRIMARIES_SMPTE240 = 7;
    public static final int SDL_COLOR_PRIMARIES_GENERIC_FILM = 8;
    public static final int SDL_COLOR_PRIMARIES_BT2020 = 9;
    public static final int SDL_COLOR_PRIMARIES_XYZ = 10;
    public static final int SDL_COLOR_PRIMARIES_SMPTE431 = 11;
    public static final int SDL_COLOR_PRIMARIES_SMPTE432 = 12;
    public static final int SDL_COLOR_PRIMARIES_EBU3213 = 22;
    public static final int SDL_COLOR_PRIMARIES_CUSTOM = 31;
    public static final int SDL_TRANSFER_CHARACTERISTICS_UNKNOWN = 0;
    public static final int SDL_TRANSFER_CHARACTERISTICS_BT709 = 1;
    public static final int SDL_TRANSFER_CHARACTERISTICS_UNSPECIFIED = 2;
    public static final int SDL_TRANSFER_CHARACTERISTICS_GAMMA22 = 4;
    public static final int SDL_TRANSFER_CHARACTERISTICS_GAMMA28 = 5;
    public static final int SDL_TRANSFER_CHARACTERISTICS_BT601 = 6;
    public static final int SDL_TRANSFER_CHARACTERISTICS_SMPTE240 = 7;
    public static final int SDL_TRANSFER_CHARACTERISTICS_LINEAR = 8;
    public static final int SDL_TRANSFER_CHARACTERISTICS_LOG100 = 9;
    public static final int SDL_TRANSFER_CHARACTERISTICS_LOG100_SQRT10 = 10;
    public static final int SDL_TRANSFER_CHARACTERISTICS_IEC61966 = 11;
    public static final int SDL_TRANSFER_CHARACTERISTICS_BT1361 = 12;
    public static final int SDL_TRANSFER_CHARACTERISTICS_SRGB = 13;
    public static final int SDL_TRANSFER_CHARACTERISTICS_BT2020_10BIT = 14;
    public static final int SDL_TRANSFER_CHARACTERISTICS_BT2020_12BIT = 15;
    public static final int SDL_TRANSFER_CHARACTERISTICS_PQ = 16;
    public static final int SDL_TRANSFER_CHARACTERISTICS_SMPTE428 = 17;
    public static final int SDL_TRANSFER_CHARACTERISTICS_HLG = 18;
    public static final int SDL_TRANSFER_CHARACTERISTICS_CUSTOM = 31;
    public static final int SDL_MATRIX_COEFFICIENTS_IDENTITY = 0;
    public static final int SDL_MATRIX_COEFFICIENTS_BT709 = 1;
    public static final int SDL_MATRIX_COEFFICIENTS_UNSPECIFIED = 2;
    public static final int SDL_MATRIX_COEFFICIENTS_FCC = 4;
    public static final int SDL_MATRIX_COEFFICIENTS_BT470BG = 5;
    public static final int SDL_MATRIX_COEFFICIENTS_BT601 = 6;
    public static final int SDL_MATRIX_COEFFICIENTS_SMPTE240 = 7;
    public static final int SDL_MATRIX_COEFFICIENTS_YCGCO = 8;
    public static final int SDL_MATRIX_COEFFICIENTS_BT2020_NCL = 9;
    public static final int SDL_MATRIX_COEFFICIENTS_BT2020_CL = 10;
    public static final int SDL_MATRIX_COEFFICIENTS_SMPTE2085 = 11;
    public static final int SDL_MATRIX_COEFFICIENTS_CHROMA_DERIVED_NCL = 12;
    public static final int SDL_MATRIX_COEFFICIENTS_CHROMA_DERIVED_CL = 13;
    public static final int SDL_MATRIX_COEFFICIENTS_ICTCP = 14;
    public static final int SDL_MATRIX_COEFFICIENTS_CUSTOM = 31;
    public static final int SDL_CHROMA_LOCATION_NONE = 0;
    public static final int SDL_CHROMA_LOCATION_LEFT = 1;
    public static final int SDL_CHROMA_LOCATION_CENTER = 2;
    public static final int SDL_CHROMA_LOCATION_TOPLEFT = 3;
    public static final int SDL_COLORSPACE_UNKNOWN = 0;
    public static final int SDL_COLORSPACE_SRGB = 301991328;
    public static final int SDL_COLORSPACE_SRGB_LINEAR = 301991168;
    public static final int SDL_COLORSPACE_HDR10 = 301999616;
    public static final int SDL_COLORSPACE_JPEG = 570426566;
    public static final int SDL_COLORSPACE_BT601_LIMITED = 554703046;
    public static final int SDL_COLORSPACE_BT601_FULL = 571480262;
    public static final int SDL_COLORSPACE_BT709_LIMITED = 554697761;
    public static final int SDL_COLORSPACE_BT709_FULL = 571474977;
    public static final int SDL_COLORSPACE_BT2020_LIMITED = 554706441;
    public static final int SDL_COLORSPACE_BT2020_FULL = 571483657;
    public static final int SDL_COLORSPACE_RGB_DEFAULT = 301991328;
    public static final int SDL_COLORSPACE_YUV_DEFAULT = 554703046;
    public static final int SDL_PIXELFORMAT_RGBA32;
    public static final int SDL_PIXELFORMAT_ARGB32;
    public static final int SDL_PIXELFORMAT_BGRA32;
    public static final int SDL_PIXELFORMAT_ABGR32;
    public static final int SDL_PIXELFORMAT_RGBX32;
    public static final int SDL_PIXELFORMAT_XRGB32;
    public static final int SDL_PIXELFORMAT_BGRX32;
    public static final int SDL_PIXELFORMAT_XBGR32;

    private static final ConcurrentHashMap<Integer, SDL_PixelFormatDetails> DETAILS_CACHE = new ConcurrentHashMap<Integer, SDL_PixelFormatDetails>();
    private static SDL_PixelFormatDetails getOrCreateDetails(int format) {
        SDL_PixelFormatDetails cached = DETAILS_CACHE.get(format);
        if (cached != null) return cached;
        ByteBuffer buf = MemoryUtil.memCalloc(SDL_PixelFormatDetails.SIZEOF);
        long addr = MemoryUtil.memAddress(buf);
        MemoryUtil.memPutInt(addr + SDL_PixelFormatDetails.FORMAT, format);
        MemoryUtil.memPutByte(addr + SDL_PixelFormatDetails.BITS_PER_PIXEL, (byte) 32);
        MemoryUtil.memPutByte(addr + SDL_PixelFormatDetails.BYTES_PER_PIXEL, (byte) 4);
        MemoryUtil.memPutInt(addr + SDL_PixelFormatDetails.RMASK, 0x00FF0000);
        MemoryUtil.memPutInt(addr + SDL_PixelFormatDetails.GMASK, 0x0000FF00);
        MemoryUtil.memPutInt(addr + SDL_PixelFormatDetails.BMASK, 0x000000FF);
        MemoryUtil.memPutInt(addr + SDL_PixelFormatDetails.AMASK, 0xFF000000);
        MemoryUtil.memPutByte(addr + SDL_PixelFormatDetails.RBITS, (byte) 8);
        MemoryUtil.memPutByte(addr + SDL_PixelFormatDetails.GBITS, (byte) 8);
        MemoryUtil.memPutByte(addr + SDL_PixelFormatDetails.BBITS, (byte) 8);
        MemoryUtil.memPutByte(addr + SDL_PixelFormatDetails.ABITS, (byte) 8);
        MemoryUtil.memPutByte(addr + SDL_PixelFormatDetails.RSHIFT, (byte) 16);
        MemoryUtil.memPutByte(addr + SDL_PixelFormatDetails.GSHIFT, (byte) 8);
        MemoryUtil.memPutByte(addr + SDL_PixelFormatDetails.BSHIFT, (byte) 0);
        MemoryUtil.memPutByte(addr + SDL_PixelFormatDetails.ASHIFT, (byte) 24);
        SDL_PixelFormatDetails created = SDL_PixelFormatDetails.create(addr);
        SDL_PixelFormatDetails prev = DETAILS_CACHE.putIfAbsent(format, created);
        if (prev != null) { MemoryUtil.memFree(buf); return prev; }
        return created;
    }

    static {

        SDL_PIXELFORMAT_RGBA32 = ByteOrder.nativeOrder() == ByteOrder.LITTLE_ENDIAN ? SDL_PIXELFORMAT_ABGR8888 : SDL_PIXELFORMAT_RGBA8888;
        SDL_PIXELFORMAT_ARGB32 = ByteOrder.nativeOrder() == ByteOrder.LITTLE_ENDIAN ? SDL_PIXELFORMAT_BGRA8888 : SDL_PIXELFORMAT_ARGB8888;
        SDL_PIXELFORMAT_BGRA32 = ByteOrder.nativeOrder() == ByteOrder.LITTLE_ENDIAN ? SDL_PIXELFORMAT_ARGB8888 : SDL_PIXELFORMAT_BGRA8888;
        SDL_PIXELFORMAT_ABGR32 = ByteOrder.nativeOrder() == ByteOrder.LITTLE_ENDIAN ? SDL_PIXELFORMAT_RGBA8888 : SDL_PIXELFORMAT_ABGR8888;
        SDL_PIXELFORMAT_RGBX32 = ByteOrder.nativeOrder() == ByteOrder.LITTLE_ENDIAN ? SDL_PIXELFORMAT_XBGR8888 : SDL_PIXELFORMAT_RGBX8888;
        SDL_PIXELFORMAT_XRGB32 = ByteOrder.nativeOrder() == ByteOrder.LITTLE_ENDIAN ? SDL_PIXELFORMAT_BGRX8888 : SDL_PIXELFORMAT_XRGB8888;
        SDL_PIXELFORMAT_BGRX32 = ByteOrder.nativeOrder() == ByteOrder.LITTLE_ENDIAN ? SDL_PIXELFORMAT_XRGB8888 : SDL_PIXELFORMAT_BGRX8888;
        SDL_PIXELFORMAT_XBGR32 = ByteOrder.nativeOrder() == ByteOrder.LITTLE_ENDIAN ? SDL_PIXELFORMAT_RGBX8888 : SDL_PIXELFORMAT_XBGR8888;
    }
    protected SDLPixels() { throw new UnsupportedOperationException(); }
    public static final class Functions { private Functions() {} }
    public static long nSDL_GetPixelFormatName(int a0) {
        return 0L;
    }
    public static String SDL_GetPixelFormatName(int a0) {
        return null;
    }
    public static boolean nSDL_GetMasksForPixelFormat(int a0, long a1, long a2, long a3, long a4, long a5) {
        return false;
    }
    public static boolean SDL_GetMasksForPixelFormat(int a0, java.nio.IntBuffer a1, java.nio.IntBuffer a2, java.nio.IntBuffer a3, java.nio.IntBuffer a4, java.nio.IntBuffer a5) {
        return false;
    }
    public static int SDL_GetPixelFormatForMasks(int a0, int a1, int a2, int a3, int a4) {
        return (int) 0;
    }
    public static long nSDL_GetPixelFormatDetails(int a0) {
        return getOrCreateDetails(a0).address();
    }
    public static SDL_PixelFormatDetails SDL_GetPixelFormatDetails(int a0) {
        return getOrCreateDetails(a0);
    }
    public static long nSDL_CreatePalette(int a0) {
        return 0L;
    }
    public static SDL_Palette SDL_CreatePalette(int a0) {
        return null;
    }
    public static boolean nSDL_SetPaletteColors(long a0, long a1, int a2, int a3) {
        return false;
    }
    public static boolean SDL_SetPaletteColors(SDL_Palette a0, SDL_Color.Buffer a1, int a2) {
        return false;
    }
    public static void nSDL_DestroyPalette(long a0) {
        
    }
    public static void SDL_DestroyPalette(SDL_Palette a0) {
        
    }
    public static int nSDL_MapRGB(long a0, long a1, byte a2, byte a3, byte a4) {
        return (int) 0;
    }
    public static int SDL_MapRGB(SDL_PixelFormatDetails a0, SDL_Palette a1, byte a2, byte a3, byte a4) {
        return (int) 0;
    }
    public static int nSDL_MapRGBA(long a0, long a1, byte a2, byte a3, byte a4, byte a5) {
        return (int) 0;
    }
    public static int SDL_MapRGBA(SDL_PixelFormatDetails a0, SDL_Palette a1, byte a2, byte a3, byte a4, byte a5) {
        return (int) 0;
    }
    public static void nSDL_GetRGB(int a0, long a1, long a2, long a3, long a4, long a5) {
        
    }
    public static void SDL_GetRGB(int a0, SDL_PixelFormatDetails a1, SDL_Palette a2, java.nio.ByteBuffer a3, java.nio.ByteBuffer a4, java.nio.ByteBuffer a5) {
        
    }
    public static void nSDL_GetRGBA(int a0, long a1, long a2, long a3, long a4, long a5, long a6) {
        
    }
    public static void SDL_GetRGBA(int a0, SDL_PixelFormatDetails a1, SDL_Palette a2, java.nio.ByteBuffer a3, java.nio.ByteBuffer a4, java.nio.ByteBuffer a5, java.nio.ByteBuffer a6) {
        
    }
    public static int SDL_DEFINE_PIXELFOURCC(byte a0, byte a1, byte a2, byte a3) {
        return (int) 0;
    }
    public static int SDL_DEFINE_PIXELFORMAT(int a0, int a1, int a2, int a3, int a4) {
        return (int) 0;
    }
    public static int SDL_PIXELFLAG(int a0) {
        return (int) 0;
    }
    public static int SDL_PIXELTYPE(int a0) {
        return (int) 0;
    }
    public static int SDL_PIXELORDER(int a0) {
        return (int) 0;
    }
    public static int SDL_PIXELLAYOUT(int a0) {
        return (int) 0;
    }
    public static int SDL_BITSPERPIXEL(int a0) {
        return (int) 0;
    }
    public static int SDL_BYTESPERPIXEL(int a0) {
        return (int) 0;
    }
    public static boolean SDL_ISPIXELFORMAT_INDEXED(int a0) {
        return false;
    }
    public static boolean SDL_ISPIXELFORMAT_PACKED(int a0) {
        return false;
    }
    public static boolean SDL_ISPIXELFORMAT_ARRAY(int a0) {
        return false;
    }
    public static boolean SDL_ISPIXELFORMAT_10BIT(int a0) {
        return false;
    }
    public static boolean SDL_ISPIXELFORMAT_FLOAT(int a0) {
        return false;
    }
    public static boolean SDL_ISPIXELFORMAT_ALPHA(int a0) {
        return false;
    }
    public static boolean SDL_ISPIXELFORMAT_FOURCC(int a0) {
        return false;
    }
    public static int SDL_DEFINE_COLORSPACE(int a0, int a1, int a2, int a3, int a4, int a5) {
        return (int) 0;
    }
    public static int SDL_COLORSPACETYPE(int a0) {
        return (int) 0;
    }
    public static int SDL_COLORSPACERANGE(int a0) {
        return (int) 0;
    }
    public static int SDL_COLORSPACECHROMA(int a0) {
        return (int) 0;
    }
    public static int SDL_COLORSPACEPRIMARIES(int a0) {
        return (int) 0;
    }
    public static int SDL_COLORSPACETRANSFER(int a0) {
        return (int) 0;
    }
    public static int SDL_COLORSPACEMATRIX(int a0) {
        return (int) 0;
    }
    public static boolean SDL_ISCOLORSPACE_MATRIX_BT601(int a0) {
        return false;
    }
    public static boolean SDL_ISCOLORSPACE_MATRIX_BT709(int a0) {
        return false;
    }
    public static boolean SDL_ISCOLORSPACE_MATRIX_BT2020_NCL(int a0) {
        return false;
    }
    public static boolean SDL_ISCOLORSPACE_LIMITED_RANGE(int a0) {
        return false;
    }
    public static boolean SDL_ISCOLORSPACE_FULL_RANGE(int a0) {
        return false;
    }
}
