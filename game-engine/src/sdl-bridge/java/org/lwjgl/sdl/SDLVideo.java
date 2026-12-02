package org.lwjgl.sdl;

import java.nio.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.lwjgl.PointerBuffer;
import org.lwjgl.domrei.DomreiNativeBridge;
import org.lwjgl.system.MemoryUtil;

public class SDLVideo {
    public static final String SDL_PROP_GLOBAL_VIDEO_WAYLAND_WL_DISPLAY_POINTER = "\"SDL.video.wayland.wl_display\"";
    public static final int SDL_SYSTEM_THEME_UNKNOWN = 0;
    public static final int SDL_SYSTEM_THEME_LIGHT = 1;
    public static final int SDL_SYSTEM_THEME_DARK = 2;
    public static final int SDL_ORIENTATION_UNKNOWN = 0;
    public static final int SDL_ORIENTATION_LANDSCAPE = 1;
    public static final int SDL_ORIENTATION_LANDSCAPE_FLIPPED = 2;
    public static final int SDL_ORIENTATION_PORTRAIT = 3;
    public static final int SDL_ORIENTATION_PORTRAIT_FLIPPED = 4;
    public static final long SDL_WINDOW_FULLSCREEN = 1l;
    public static final long SDL_WINDOW_OPENGL = 2l;
    public static final long SDL_WINDOW_OCCLUDED = 4l;
    public static final long SDL_WINDOW_HIDDEN = 8l;
    public static final long SDL_WINDOW_BORDERLESS = 16l;
    public static final long SDL_WINDOW_RESIZABLE = 32l;
    public static final long SDL_WINDOW_MINIMIZED = 64l;
    public static final long SDL_WINDOW_MAXIMIZED = 128l;
    public static final long SDL_WINDOW_MOUSE_GRABBED = 256l;
    public static final long SDL_WINDOW_INPUT_FOCUS = 512l;
    public static final long SDL_WINDOW_MOUSE_FOCUS = 1024l;
    public static final long SDL_WINDOW_EXTERNAL = 2048l;
    public static final long SDL_WINDOW_MODAL = 4096l;
    public static final long SDL_WINDOW_HIGH_PIXEL_DENSITY = 8192l;
    public static final long SDL_WINDOW_MOUSE_CAPTURE = 16384l;
    public static final long SDL_WINDOW_MOUSE_RELATIVE_MODE = 32768l;
    public static final long SDL_WINDOW_ALWAYS_ON_TOP = 65536l;
    public static final long SDL_WINDOW_UTILITY = 131072l;
    public static final long SDL_WINDOW_TOOLTIP = 262144l;
    public static final long SDL_WINDOW_POPUP_MENU = 524288l;
    public static final long SDL_WINDOW_KEYBOARD_GRABBED = 1048576l;
    public static final long SDL_WINDOW_FILL_DOCUMENT = 2097152l;
    public static final long SDL_WINDOW_VULKAN = 268435456l;
    public static final long SDL_WINDOW_METAL = 536870912l;
    public static final long SDL_WINDOW_TRANSPARENT = 1073741824l;
    public static final long SDL_WINDOW_NOT_FOCUSABLE = 2147483648l;
    public static final int SDL_WINDOWPOS_UNDEFINED_MASK = 536805376;
    public static final int SDL_WINDOWPOS_CENTERED_MASK = 805240832;
    public static final int SDL_FLASH_CANCEL = 0;
    public static final int SDL_FLASH_BRIEFLY = 1;
    public static final int SDL_FLASH_UNTIL_FOCUSED = 2;
    public static final int SDL_PROGRESS_STATE_INVALID = -1;
    public static final int SDL_PROGRESS_STATE_NONE = 0;
    public static final int SDL_PROGRESS_STATE_INDETERMINATE = 1;
    public static final int SDL_PROGRESS_STATE_NORMAL = 2;
    public static final int SDL_PROGRESS_STATE_PAUSED = 3;
    public static final int SDL_PROGRESS_STATE_ERROR = 4;
    public static final int SDL_GL_RED_SIZE = 0;
    public static final int SDL_GL_GREEN_SIZE = 1;
    public static final int SDL_GL_BLUE_SIZE = 2;
    public static final int SDL_GL_ALPHA_SIZE = 3;
    public static final int SDL_GL_BUFFER_SIZE = 4;
    public static final int SDL_GL_DOUBLEBUFFER = 5;
    public static final int SDL_GL_DEPTH_SIZE = 6;
    public static final int SDL_GL_STENCIL_SIZE = 7;
    public static final int SDL_GL_ACCUM_RED_SIZE = 8;
    public static final int SDL_GL_ACCUM_GREEN_SIZE = 9;
    public static final int SDL_GL_ACCUM_BLUE_SIZE = 10;
    public static final int SDL_GL_ACCUM_ALPHA_SIZE = 11;
    public static final int SDL_GL_STEREO = 12;
    public static final int SDL_GL_MULTISAMPLEBUFFERS = 13;
    public static final int SDL_GL_MULTISAMPLESAMPLES = 14;
    public static final int SDL_GL_ACCELERATED_VISUAL = 15;
    public static final int SDL_GL_RETAINED_BACKING = 16;
    public static final int SDL_GL_CONTEXT_MAJOR_VERSION = 17;
    public static final int SDL_GL_CONTEXT_MINOR_VERSION = 18;
    public static final int SDL_GL_CONTEXT_FLAGS = 19;
    public static final int SDL_GL_CONTEXT_PROFILE_MASK = 20;
    public static final int SDL_GL_SHARE_WITH_CURRENT_CONTEXT = 21;
    public static final int SDL_GL_FRAMEBUFFER_SRGB_CAPABLE = 22;
    public static final int SDL_GL_CONTEXT_RELEASE_BEHAVIOR = 23;
    public static final int SDL_GL_CONTEXT_RESET_NOTIFICATION = 24;
    public static final int SDL_GL_CONTEXT_NO_ERROR = 25;
    public static final int SDL_GL_FLOATBUFFERS = 26;
    public static final int SDL_GL_EGL_PLATFORM = 27;
    public static final int SDL_GL_CONTEXT_PROFILE_CORE = 1;
    public static final int SDL_GL_CONTEXT_PROFILE_COMPATIBILITY = 2;
    public static final int SDL_GL_CONTEXT_PROFILE_ES = 4;
    public static final int SDL_GL_CONTEXT_DEBUG_FLAG = 1;
    public static final int SDL_GL_CONTEXT_FORWARD_COMPATIBLE_FLAG = 2;
    public static final int SDL_GL_CONTEXT_ROBUST_ACCESS_FLAG = 4;
    public static final int SDL_GL_CONTEXT_RESET_ISOLATION_FLAG = 8;
    public static final int SDL_GL_CONTEXT_RELEASE_BEHAVIOR_NONE = 0;
    public static final int SDL_GL_CONTEXT_RELEASE_BEHAVIOR_FLUSH = 1;
    public static final int SDL_GL_CONTEXT_RESET_NO_NOTIFICATION = 0;
    public static final int SDL_GL_CONTEXT_RESET_LOSE_CONTEXT = 1;
    public static final String SDL_PROP_DISPLAY_HDR_ENABLED_BOOLEAN = "\"SDL.display.HDR_enabled\"";
    public static final String SDL_PROP_DISPLAY_KMSDRM_PANEL_ORIENTATION_NUMBER = "\"SDL.display.KMSDRM.panel_orientation\"";
    public static final String SDL_PROP_DISPLAY_WAYLAND_WL_OUTPUT_POINTER = "\"SDL.display.wayland.wl_output\"";
    public static final String SDL_PROP_DISPLAY_WINDOWS_HMONITOR_POINTER = "\"SDL.display.windows.hmonitor\"";
    public static final String SDL_PROP_WINDOW_CREATE_ALWAYS_ON_TOP_BOOLEAN = "\"SDL.window.create.always_on_top\"";
    public static final String SDL_PROP_WINDOW_CREATE_BORDERLESS_BOOLEAN = "\"SDL.window.create.borderless\"";
    public static final String SDL_PROP_WINDOW_CREATE_CONSTRAIN_POPUP_BOOLEAN = "\"SDL.window.create.constrain_popup\"";
    public static final String SDL_PROP_WINDOW_CREATE_FOCUSABLE_BOOLEAN = "\"SDL.window.create.focusable\"";
    public static final String SDL_PROP_WINDOW_CREATE_EXTERNAL_GRAPHICS_CONTEXT_BOOLEAN = "\"SDL.window.create.external_graphics_context\"";
    public static final String SDL_PROP_WINDOW_CREATE_FLAGS_NUMBER = "\"SDL.window.create.flags\"";
    public static final String SDL_PROP_WINDOW_CREATE_FULLSCREEN_BOOLEAN = "\"SDL.window.create.fullscreen\"";
    public static final String SDL_PROP_WINDOW_CREATE_HEIGHT_NUMBER = "\"SDL.window.create.height\"";
    public static final String SDL_PROP_WINDOW_CREATE_HIDDEN_BOOLEAN = "\"SDL.window.create.hidden\"";
    public static final String SDL_PROP_WINDOW_CREATE_HIGH_PIXEL_DENSITY_BOOLEAN = "\"SDL.window.create.high_pixel_density\"";
    public static final String SDL_PROP_WINDOW_CREATE_MAXIMIZED_BOOLEAN = "\"SDL.window.create.maximized\"";
    public static final String SDL_PROP_WINDOW_CREATE_MENU_BOOLEAN = "\"SDL.window.create.menu\"";
    public static final String SDL_PROP_WINDOW_CREATE_METAL_BOOLEAN = "\"SDL.window.create.metal\"";
    public static final String SDL_PROP_WINDOW_CREATE_MINIMIZED_BOOLEAN = "\"SDL.window.create.minimized\"";
    public static final String SDL_PROP_WINDOW_CREATE_MODAL_BOOLEAN = "\"SDL.window.create.modal\"";
    public static final String SDL_PROP_WINDOW_CREATE_MOUSE_GRABBED_BOOLEAN = "\"SDL.window.create.mouse_grabbed\"";
    public static final String SDL_PROP_WINDOW_CREATE_OPENGL_BOOLEAN = "\"SDL.window.create.opengl\"";
    public static final String SDL_PROP_WINDOW_CREATE_PARENT_POINTER = "\"SDL.window.create.parent\"";
    public static final String SDL_PROP_WINDOW_CREATE_RESIZABLE_BOOLEAN = "\"SDL.window.create.resizable\"";
    public static final String SDL_PROP_WINDOW_CREATE_TITLE_STRING = "\"SDL.window.create.title\"";
    public static final String SDL_PROP_WINDOW_CREATE_TRANSPARENT_BOOLEAN = "\"SDL.window.create.transparent\"";
    public static final String SDL_PROP_WINDOW_CREATE_TOOLTIP_BOOLEAN = "\"SDL.window.create.tooltip\"";
    public static final String SDL_PROP_WINDOW_CREATE_UTILITY_BOOLEAN = "\"SDL.window.create.utility\"";
    public static final String SDL_PROP_WINDOW_CREATE_VULKAN_BOOLEAN = "\"SDL.window.create.vulkan\"";
    public static final String SDL_PROP_WINDOW_CREATE_WIDTH_NUMBER = "\"SDL.window.create.width\"";
    public static final String SDL_PROP_WINDOW_CREATE_X_NUMBER = "\"SDL.window.create.x\"";
    public static final String SDL_PROP_WINDOW_CREATE_Y_NUMBER = "\"SDL.window.create.y\"";
    public static final String SDL_PROP_WINDOW_CREATE_COCOA_WINDOW_POINTER = "\"SDL.window.create.cocoa.window\"";
    public static final String SDL_PROP_WINDOW_CREATE_COCOA_VIEW_POINTER = "\"SDL.window.create.cocoa.view\"";
    public static final String SDL_PROP_WINDOW_CREATE_WINDOWSCENE_POINTER = "\"SDL.window.create.uikit.windowscene\"";
    public static final String SDL_PROP_WINDOW_CREATE_WAYLAND_SURFACE_ROLE_CUSTOM_BOOLEAN = "\"SDL.window.create.wayland.surface_role_custom\"";
    public static final String SDL_PROP_WINDOW_CREATE_WAYLAND_CREATE_EGL_WINDOW_BOOLEAN = "\"SDL.window.create.wayland.create_egl_window\"";
    public static final String SDL_PROP_WINDOW_CREATE_WAYLAND_WL_SURFACE_POINTER = "\"SDL.window.create.wayland.wl_surface\"";
    public static final String SDL_PROP_WINDOW_CREATE_WIN32_HWND_POINTER = "\"SDL.window.create.win32.hwnd\"";
    public static final String SDL_PROP_WINDOW_CREATE_WIN32_PIXEL_FORMAT_HWND_POINTER = "\"SDL.window.create.win32.pixel_format_hwnd\"";
    public static final String SDL_PROP_WINDOW_CREATE_X11_WINDOW_NUMBER = "\"SDL.window.create.x11.window\"";
    public static final String SDL_PROP_WINDOW_CREATE_EMSCRIPTEN_CANVAS_ID_STRING = "\"SDL.window.create.emscripten.canvas_id\"";
    public static final String SDL_PROP_WINDOW_CREATE_EMSCRIPTEN_KEYBOARD_ELEMENT_STRING = "\"SDL.window.create.emscripten.keyboard_element\"";
    public static final String SDL_PROP_WINDOW_SHAPE_POINTER = "\"SDL.window.shape\"";
    public static final String SDL_PROP_WINDOW_HDR_ENABLED_BOOLEAN = "\"SDL.window.HDR_enabled\"";
    public static final String SDL_PROP_WINDOW_SDR_WHITE_LEVEL_FLOAT = "\"SDL.window.SDR_white_level\"";
    public static final String SDL_PROP_WINDOW_HDR_HEADROOM_FLOAT = "\"SDL.window.HDR_headroom\"";
    public static final String SDL_PROP_WINDOW_ANDROID_WINDOW_POINTER = "\"SDL.window.android.window\"";
    public static final String SDL_PROP_WINDOW_ANDROID_SURFACE_POINTER = "\"SDL.window.android.surface\"";
    public static final String SDL_PROP_WINDOW_UIKIT_WINDOW_POINTER = "\"SDL.window.uikit.window\"";
    public static final String SDL_PROP_WINDOW_UIKIT_METAL_VIEW_TAG_NUMBER = "\"SDL.window.uikit.metal_view_tag\"";
    public static final String SDL_PROP_WINDOW_UIKIT_OPENGL_FRAMEBUFFER_NUMBER = "\"SDL.window.uikit.opengl.framebuffer\"";
    public static final String SDL_PROP_WINDOW_UIKIT_OPENGL_RENDERBUFFER_NUMBER = "\"SDL.window.uikit.opengl.renderbuffer\"";
    public static final String SDL_PROP_WINDOW_UIKIT_OPENGL_RESOLVE_FRAMEBUFFER_NUMBER = "\"SDL.window.uikit.opengl.resolve_framebuffer\"";
    public static final String SDL_PROP_WINDOW_KMSDRM_DEVICE_INDEX_NUMBER = "\"SDL.window.kmsdrm.dev_index\"";
    public static final String SDL_PROP_WINDOW_KMSDRM_DRM_FD_NUMBER = "\"SDL.window.kmsdrm.drm_fd\"";
    public static final String SDL_PROP_WINDOW_KMSDRM_GBM_DEVICE_POINTER = "\"SDL.window.kmsdrm.gbm_dev\"";
    public static final String SDL_PROP_WINDOW_COCOA_WINDOW_POINTER = "\"SDL.window.cocoa.window\"";
    public static final String SDL_PROP_WINDOW_COCOA_METAL_VIEW_TAG_NUMBER = "\"SDL.window.cocoa.metal_view_tag\"";
    public static final String SDL_PROP_WINDOW_OPENVR_OVERLAY_ID_NUMBER = "\"SDL.window.openvr.overlay_id\"";
    public static final String SDL_PROP_WINDOW_VIVANTE_DISPLAY_POINTER = "\"SDL.window.vivante.display\"";
    public static final String SDL_PROP_WINDOW_VIVANTE_WINDOW_POINTER = "\"SDL.window.vivante.window\"";
    public static final String SDL_PROP_WINDOW_VIVANTE_SURFACE_POINTER = "\"SDL.window.vivante.surface\"";
    public static final String SDL_PROP_WINDOW_WIN32_HWND_POINTER = "\"SDL.window.win32.hwnd\"";
    public static final String SDL_PROP_WINDOW_WIN32_HDC_POINTER = "\"SDL.window.win32.hdc\"";
    public static final String SDL_PROP_WINDOW_WIN32_INSTANCE_POINTER = "\"SDL.window.win32.instance\"";
    public static final String SDL_PROP_WINDOW_WAYLAND_DISPLAY_POINTER = "\"SDL.window.wayland.display\"";
    public static final String SDL_PROP_WINDOW_WAYLAND_SURFACE_POINTER = "\"SDL.window.wayland.surface\"";
    public static final String SDL_PROP_WINDOW_WAYLAND_VIEWPORT_POINTER = "\"SDL.window.wayland.viewport\"";
    public static final String SDL_PROP_WINDOW_WAYLAND_EGL_WINDOW_POINTER = "\"SDL.window.wayland.egl_window\"";
    public static final String SDL_PROP_WINDOW_WAYLAND_XDG_SURFACE_POINTER = "\"SDL.window.wayland.xdg_surface\"";
    public static final String SDL_PROP_WINDOW_WAYLAND_XDG_TOPLEVEL_POINTER = "\"SDL.window.wayland.xdg_toplevel\"";
    public static final String SDL_PROP_WINDOW_WAYLAND_XDG_TOPLEVEL_EXPORT_HANDLE_STRING = "\"SDL.window.wayland.xdg_toplevel_export_handle\"";
    public static final String SDL_PROP_WINDOW_WAYLAND_XDG_POPUP_POINTER = "\"SDL.window.wayland.xdg_popup\"";
    public static final String SDL_PROP_WINDOW_WAYLAND_XDG_POSITIONER_POINTER = "\"SDL.window.wayland.xdg_positioner\"";
    public static final String SDL_PROP_WINDOW_X11_DISPLAY_POINTER = "\"SDL.window.x11.display\"";
    public static final String SDL_PROP_WINDOW_X11_SCREEN_NUMBER = "\"SDL.window.x11.screen\"";
    public static final String SDL_PROP_WINDOW_X11_WINDOW_NUMBER = "\"SDL.window.x11.window\"";
    public static final String SDL_PROP_WINDOW_EMSCRIPTEN_CANVAS_ID_STRING = "\"SDL.window.emscripten.canvas_id\"";
    public static final String SDL_PROP_WINDOW_EMSCRIPTEN_KEYBOARD_ELEMENT_STRING = "\"SDL.window.emscripten.keyboard_element\"";
    public static final int SDL_WINDOW_SURFACE_VSYNC_DISABLED = 0;
    public static final int SDL_WINDOW_SURFACE_VSYNC_ADAPTIVE = -1;
    public static final int SDL_HITTEST_NORMAL = 0;
    public static final int SDL_HITTEST_DRAGGABLE = 1;
    public static final int SDL_HITTEST_RESIZE_TOPLEFT = 2;
    public static final int SDL_HITTEST_RESIZE_TOP = 3;
    public static final int SDL_HITTEST_RESIZE_TOPRIGHT = 4;
    public static final int SDL_HITTEST_RESIZE_RIGHT = 5;
    public static final int SDL_HITTEST_RESIZE_BOTTOMRIGHT = 6;
    public static final int SDL_HITTEST_RESIZE_BOTTOM = 7;
    public static final int SDL_HITTEST_RESIZE_BOTTOMLEFT = 8;
    public static final int SDL_HITTEST_RESIZE_LEFT = 9;
    public static final int SDL_WINDOWPOS_UNDEFINED;
    public static final int SDL_WINDOWPOS_CENTERED;

    private static final class WinState {
        String title;
        int width;
        int height;
        int x;
        int y;
        long flags;
        boolean hidden;
        WinState(String title, int width, int height, long flags) {
            this.title = title;
            this.width = width;
            this.height = height;
            this.flags = flags;
            this.hidden = (flags & SDL_WINDOW_HIDDEN) != 0L;
        }
    }
    private static final AtomicLong NEXT_WINDOW_ID = new AtomicLong(1L);
    private static final ConcurrentHashMap<Long, WinState> WINDOWS = new ConcurrentHashMap<Long, WinState>();
    private static final ConcurrentHashMap<Integer, Integer> GL_ATTRS = new ConcurrentHashMap<Integer, Integer>();
    private static volatile long sMainWindowHandle = 0L;
    private static volatile long sCurrentGlContext = 0L;
    private static volatile SDL_DisplayMode sCachedDisplayMode = null;

    public static long getMainWindowHandle() { return sMainWindowHandle; }
    public static long resolveWindowHandle(int windowId) {
        if (windowId > 0) {
            long id = (long) windowId;
            if (WINDOWS.containsKey(id)) return id;
        }
        return sMainWindowHandle;
    }

    private static synchronized SDL_DisplayMode getOrUpdateDisplayMode(int displayId) {
        if (sCachedDisplayMode == null) {
            ByteBuffer buf = MemoryUtil.memCalloc(SDL_DisplayMode.SIZEOF);
            sCachedDisplayMode = SDL_DisplayMode.create(MemoryUtil.memAddress(buf));
        }
        int w = DomreiNativeBridge.getWindowWidth();
        int h = DomreiNativeBridge.getWindowHeight();
        float hz = DomreiNativeBridge.getRefreshRate();
        sCachedDisplayMode.displayID(displayId <= 0 ? 1 : displayId)
            .format(SDLPixels.SDL_PIXELFORMAT_RGBA8888)
            .w(w).h(h).pixel_density(1.0f).refresh_rate(hz)
            .refresh_rate_numerator(Math.round(hz)).refresh_rate_denominator(1);
        return sCachedDisplayMode;
    }

    private static int getWinW(long handle) {
        WinState st = WINDOWS.get(handle);
        if (st != null && st.hidden) return st.width;
        return DomreiNativeBridge.getWindowWidth();
    }

    private static int getWinH(long handle) {
        WinState st = WINDOWS.get(handle);
        if (st != null && st.hidden) return st.height;
        return DomreiNativeBridge.getWindowHeight();
    }

    static {

        SDL_WINDOWPOS_UNDEFINED = SDL_WINDOWPOS_UNDEFINED_DISPLAY(0);
        SDL_WINDOWPOS_CENTERED = SDL_WINDOWPOS_CENTERED_DISPLAY(0);
        GL_ATTRS.put(SDL_GL_RED_SIZE, 8);
        GL_ATTRS.put(SDL_GL_GREEN_SIZE, 8);
        GL_ATTRS.put(SDL_GL_BLUE_SIZE, 8);
        GL_ATTRS.put(SDL_GL_ALPHA_SIZE, 8);
        GL_ATTRS.put(SDL_GL_DOUBLEBUFFER, 1);
        GL_ATTRS.put(SDL_GL_DEPTH_SIZE, 24);
        GL_ATTRS.put(SDL_GL_STENCIL_SIZE, 8);
        GL_ATTRS.put(SDL_GL_CONTEXT_MAJOR_VERSION, 3);
        GL_ATTRS.put(SDL_GL_CONTEXT_MINOR_VERSION, 3);
        GL_ATTRS.put(SDL_GL_CONTEXT_PROFILE_MASK, SDL_GL_CONTEXT_PROFILE_CORE);
    }
    protected SDLVideo() { throw new UnsupportedOperationException(); }
    public static final class Functions { private Functions() {} }
    public static int SDL_GetNumVideoDrivers() {
        return (int) 0;
    }
    public static long nSDL_GetVideoDriver(int a0) {
        return 0L;
    }
    public static String SDL_GetVideoDriver(int a0) {
        return null;
    }
    public static long nSDL_GetCurrentVideoDriver() {
        return 0L;
    }
    public static String SDL_GetCurrentVideoDriver() {
        return "x11";
    }
    public static int SDL_GetSystemTheme() {
        return (int) 0;
    }
    public static long nSDL_GetDisplays(long a0) {
        return 0L;
    }
    public static java.nio.IntBuffer SDL_GetDisplays() {
        IntBuffer ib = MemoryUtil.memAllocInt(1); ib.put(0, 1); return ib;
    }
    public static int SDL_GetPrimaryDisplay() {
        return 1;
    }
    public static int SDL_GetDisplayProperties(int a0) {
        return (int) 0;
    }
    public static long nSDL_GetDisplayName(int a0) {
        return 0L;
    }
    public static String SDL_GetDisplayName(int a0) {
        return "Android Display";
    }
    public static boolean nSDL_GetDisplayBounds(int a0, long a1) {
        return false;
    }
    public static boolean SDL_GetDisplayBounds(int a0, SDL_Rect a1) {
        if (a1 != null) a1.set(0, 0, DomreiNativeBridge.getWindowWidth(), DomreiNativeBridge.getWindowHeight()); return true;
    }
    public static boolean nSDL_GetDisplayUsableBounds(int a0, long a1) {
        return false;
    }
    public static boolean SDL_GetDisplayUsableBounds(int a0, SDL_Rect a1) {
        if (a1 != null) a1.set(0, 0, DomreiNativeBridge.getWindowWidth(), DomreiNativeBridge.getWindowHeight()); return true;
    }
    public static int SDL_GetNaturalDisplayOrientation(int a0) {
        return (int) 0;
    }
    public static int SDL_GetCurrentDisplayOrientation(int a0) {
        return (int) 0;
    }
    public static float SDL_GetDisplayContentScale(int a0) {
        return 1.0f;
    }
    public static long nSDL_GetFullscreenDisplayModes(int a0, long a1) {
        return 0L;
    }
    public static org.lwjgl.PointerBuffer SDL_GetFullscreenDisplayModes(int a0) {
        SDL_DisplayMode mode = getOrUpdateDisplayMode(a0); PointerBuffer pb = MemoryUtil.memAllocPointer(1); pb.put(0, mode.address()); return pb;
    }
    public static boolean nSDL_GetClosestFullscreenDisplayMode(int a0, int a1, int a2, float a3, boolean a4, long a5) {
        return false;
    }
    public static boolean SDL_GetClosestFullscreenDisplayMode(int a0, int a1, int a2, float a3, boolean a4, SDL_DisplayMode a5) {
        if (a5 != null) { SDL_DisplayMode d = getOrUpdateDisplayMode(a0); a5.set(d); } return true;
    }
    public static long nSDL_GetDesktopDisplayMode(int a0) {
        return 0L;
    }
    public static SDL_DisplayMode SDL_GetDesktopDisplayMode(int a0) {
        return getOrUpdateDisplayMode(a0);
    }
    public static long nSDL_GetCurrentDisplayMode(int a0) {
        return 0L;
    }
    public static SDL_DisplayMode SDL_GetCurrentDisplayMode(int a0) {
        return getOrUpdateDisplayMode(a0);
    }
    public static int nSDL_GetDisplayForPoint(long a0) {
        return (int) 0;
    }
    public static int SDL_GetDisplayForPoint(SDL_Point a0) {
        return (int) 0;
    }
    public static int nSDL_GetDisplayForRect(long a0) {
        return (int) 0;
    }
    public static int SDL_GetDisplayForRect(SDL_Rect a0) {
        return (int) 0;
    }
    public static int SDL_GetDisplayForWindow(long a0) {
        return 1;
    }
    public static float SDL_GetWindowPixelDensity(long a0) {
        return 1.0f;
    }
    public static float SDL_GetWindowDisplayScale(long a0) {
        return 1.0f;
    }
    public static boolean nSDL_SetWindowFullscreenMode(long a0, long a1) {
        return false;
    }
    public static boolean SDL_SetWindowFullscreenMode(long a0, SDL_DisplayMode a1) {
        return true;
    }
    public static long nSDL_GetWindowFullscreenMode(long a0) {
        return 0L;
    }
    public static SDL_DisplayMode SDL_GetWindowFullscreenMode(long a0) {
        return null;
    }
    public static long nSDL_GetWindowICCProfile(long a0, long a1) {
        return 0L;
    }
    public static java.nio.ByteBuffer SDL_GetWindowICCProfile(long a0) {
        return null;
    }
    public static int SDL_GetWindowPixelFormat(long a0) {
        return (int) 0;
    }
    public static long nSDL_GetWindows(long a0) {
        return 0L;
    }
    public static org.lwjgl.PointerBuffer SDL_GetWindows() {
        return null;
    }
    public static long nSDL_CreateWindow(long a0, int a1, int a2, long a3) {
        return 0L;
    }
    public static long SDL_CreateWindow(java.nio.ByteBuffer a0, int a1, int a2, long a3) {
        return SDL_CreateWindow(a0 != null ? MemoryUtil.memUTF8(a0) : "Minecraft", a1, a2, a3);
    }
    public static long SDL_CreateWindow(CharSequence a0, int a1, int a2, long a3) {
        boolean hidden = (a3 & SDL_WINDOW_HIDDEN) != 0L; int w = hidden ? a1 : DomreiNativeBridge.getWindowWidth(); int h = hidden ? a2 : DomreiNativeBridge.getWindowHeight(); long id = NEXT_WINDOW_ID.getAndIncrement(); long graphicsFlag = ((a3 & SDL_WINDOW_VULKAN) != 0L) ? 0L : SDL_WINDOW_OPENGL; long storedFlags = a3 | graphicsFlag | (hidden ? 0L : SDL_WINDOW_INPUT_FOCUS); WinState st = new WinState(a0 != null ? a0.toString() : "Minecraft", w, h, storedFlags); WINDOWS.put(id, st); if (!hidden || sMainWindowHandle == 0L) sMainWindowHandle = id; return id;
    }
    public static long SDL_CreatePopupWindow(long a0, int a1, int a2, int a3, int a4, long a5) {
        return 0L;
    }
    public static long SDL_CreateWindowWithProperties(int a0) {
        return 0L;
    }
    public static int SDL_GetWindowID(long a0) {
        return (int) 0;
    }
    public static long SDL_GetWindowFromID(int a0) {
        return 0L;
    }
    public static long SDL_GetWindowParent(long a0) {
        return 0L;
    }
    public static int SDL_GetWindowProperties(long a0) {
        return (int) 0;
    }
    public static long SDL_GetWindowFlags(long a0) {
        WinState st = WINDOWS.get(a0); return st != null ? st.flags : (SDL_WINDOW_OPENGL | SDL_WINDOW_INPUT_FOCUS);
    }
    public static boolean nSDL_SetWindowTitle(long a0, long a1) {
        return false;
    }
    public static boolean SDL_SetWindowTitle(long a0, java.nio.ByteBuffer a1) {
        return false;
    }
    public static boolean SDL_SetWindowTitle(long a0, CharSequence a1) {
        WinState st = WINDOWS.get(a0); if (st != null && a1 != null) st.title = a1.toString(); return true;
    }
    public static long nSDL_GetWindowTitle(long a0) {
        return 0L;
    }
    public static String SDL_GetWindowTitle(long a0) {
        WinState st = WINDOWS.get(a0); return st != null ? st.title : "Minecraft";
    }
    public static boolean nSDL_SetWindowIcon(long a0, long a1) {
        return false;
    }
    public static boolean SDL_SetWindowIcon(long a0, SDL_Surface a1) {
        return true;
    }
    public static boolean SDL_SetWindowPosition(long a0, int a1, int a2) {
        WinState st = WINDOWS.get(a0); if (st != null) { st.x = a1; st.y = a2; } return true;
    }
    public static boolean nSDL_GetWindowPosition(long a0, long a1, long a2) {
        return false;
    }
    public static boolean SDL_GetWindowPosition(long a0, java.nio.IntBuffer a1, java.nio.IntBuffer a2) {
        WinState st = WINDOWS.get(a0); int x = st != null ? st.x : 0; int y = st != null ? st.y : 0; if (a1 != null && a1.remaining() > 0) a1.put(a1.position(), x); if (a2 != null && a2.remaining() > 0) a2.put(a2.position(), y); return true;
    }
    public static boolean SDL_SetWindowSize(long a0, int a1, int a2) {
        WinState st = WINDOWS.get(a0); if (st != null && st.hidden) { st.width = a1; st.height = a2; } return true;
    }
    public static boolean nSDL_GetWindowSize(long a0, long a1, long a2) {
        return false;
    }
    public static boolean SDL_GetWindowSize(long a0, java.nio.IntBuffer a1, java.nio.IntBuffer a2) {
        int w = getWinW(a0); int h = getWinH(a0); if (a1 != null && a1.remaining() > 0) a1.put(a1.position(), w); if (a2 != null && a2.remaining() > 0) a2.put(a2.position(), h); return true;
    }
    public static boolean nSDL_GetWindowSafeArea(long a0, long a1) {
        return false;
    }
    public static boolean SDL_GetWindowSafeArea(long a0, SDL_Rect a1) {
        return false;
    }
    public static boolean SDL_SetWindowAspectRatio(long a0, float a1, float a2) {
        return false;
    }
    public static boolean nSDL_GetWindowAspectRatio(long a0, long a1, long a2) {
        return false;
    }
    public static boolean SDL_GetWindowAspectRatio(long a0, java.nio.FloatBuffer a1, java.nio.FloatBuffer a2) {
        return false;
    }
    public static boolean nSDL_GetWindowBordersSize(long a0, long a1, long a2, long a3, long a4) {
        return false;
    }
    public static boolean SDL_GetWindowBordersSize(long a0, java.nio.IntBuffer a1, java.nio.IntBuffer a2, java.nio.IntBuffer a3, java.nio.IntBuffer a4) {
        return false;
    }
    public static boolean nSDL_GetWindowSizeInPixels(long a0, long a1, long a2) {
        return false;
    }
    public static boolean SDL_GetWindowSizeInPixels(long a0, java.nio.IntBuffer a1, java.nio.IntBuffer a2) {
        int w = getWinW(a0); int h = getWinH(a0); if (a1 != null && a1.remaining() > 0) a1.put(a1.position(), w); if (a2 != null && a2.remaining() > 0) a2.put(a2.position(), h); return true;
    }
    public static boolean SDL_SetWindowMinimumSize(long a0, int a1, int a2) {
        return true;
    }
    public static boolean nSDL_GetWindowMinimumSize(long a0, long a1, long a2) {
        return false;
    }
    public static boolean SDL_GetWindowMinimumSize(long a0, java.nio.IntBuffer a1, java.nio.IntBuffer a2) {
        return false;
    }
    public static boolean SDL_SetWindowMaximumSize(long a0, int a1, int a2) {
        return true;
    }
    public static boolean nSDL_GetWindowMaximumSize(long a0, long a1, long a2) {
        return false;
    }
    public static boolean SDL_GetWindowMaximumSize(long a0, java.nio.IntBuffer a1, java.nio.IntBuffer a2) {
        return false;
    }
    public static boolean SDL_SetWindowBordered(long a0, boolean a1) {
        return true;
    }
    public static boolean SDL_SetWindowResizable(long a0, boolean a1) {
        return true;
    }
    public static boolean SDL_SetWindowAlwaysOnTop(long a0, boolean a1) {
        return false;
    }
    public static boolean SDL_SetWindowFillDocument(long a0, boolean a1) {
        return false;
    }
    public static boolean SDL_ShowWindow(long a0) {
        WinState st = WINDOWS.get(a0); if (st != null) { st.hidden = false; st.flags &= ~SDL_WINDOW_HIDDEN; st.flags |= SDL_WINDOW_INPUT_FOCUS; } sMainWindowHandle = a0; return true;
    }
    public static boolean SDL_HideWindow(long a0) {
        WinState st = WINDOWS.get(a0); if (st != null) { st.hidden = true; st.flags |= SDL_WINDOW_HIDDEN; } return true;
    }
    public static boolean SDL_RaiseWindow(long a0) {
        return false;
    }
    public static boolean SDL_MaximizeWindow(long a0) {
        return false;
    }
    public static boolean SDL_MinimizeWindow(long a0) {
        return false;
    }
    public static boolean SDL_RestoreWindow(long a0) {
        return true;
    }
    public static boolean SDL_SetWindowFullscreen(long a0, boolean a1) {
        return true;
    }
    public static boolean SDL_SyncWindow(long a0) {
        return true;
    }
    public static boolean SDL_WindowHasSurface(long a0) {
        return false;
    }
    public static long nSDL_GetWindowSurface(long a0) {
        return 0L;
    }
    public static SDL_Surface SDL_GetWindowSurface(long a0) {
        return null;
    }
    public static boolean SDL_SetWindowSurfaceVSync(long a0, int a1) {
        return false;
    }
    public static boolean nSDL_GetWindowSurfaceVSync(long a0, long a1) {
        return false;
    }
    public static boolean SDL_GetWindowSurfaceVSync(long a0, java.nio.IntBuffer a1) {
        return false;
    }
    public static boolean SDL_UpdateWindowSurface(long a0) {
        return false;
    }
    public static boolean nSDL_UpdateWindowSurfaceRects(long a0, long a1, int a2) {
        return false;
    }
    public static boolean SDL_UpdateWindowSurfaceRects(long a0, SDL_Rect.Buffer a1) {
        return false;
    }
    public static boolean SDL_DestroyWindowSurface(long a0) {
        return false;
    }
    public static boolean SDL_SetWindowKeyboardGrab(long a0, boolean a1) {
        return false;
    }
    public static boolean SDL_SetWindowMouseGrab(long a0, boolean a1) {
        return true;
    }
    public static boolean SDL_GetWindowKeyboardGrab(long a0) {
        return false;
    }
    public static boolean SDL_GetWindowMouseGrab(long a0) {
        return false;
    }
    public static long SDL_GetGrabbedWindow() {
        return 0L;
    }
    public static boolean nSDL_SetWindowMouseRect(long a0, long a1) {
        return false;
    }
    public static boolean SDL_SetWindowMouseRect(long a0, SDL_Rect a1) {
        return false;
    }
    public static long nSDL_GetWindowMouseRect(long a0) {
        return 0L;
    }
    public static SDL_Rect SDL_GetWindowMouseRect(long a0) {
        return null;
    }
    public static boolean SDL_SetWindowOpacity(long a0, float a1) {
        return false;
    }
    public static float SDL_GetWindowOpacity(long a0) {
        return 0.0f;
    }
    public static boolean SDL_SetWindowParent(long a0, long a1) {
        return false;
    }
    public static boolean SDL_SetWindowModal(long a0, boolean a1) {
        return false;
    }
    public static boolean SDL_SetWindowFocusable(long a0, boolean a1) {
        return false;
    }
    public static boolean SDL_ShowWindowSystemMenu(long a0, int a1, int a2) {
        return false;
    }
    public static boolean nSDL_SetWindowHitTest(long a0, long a1, long a2) {
        return false;
    }
    public static boolean SDL_SetWindowHitTest(long a0, SDL_HitTestI a1, long a2) {
        return false;
    }
    public static boolean nSDL_SetWindowShape(long a0, long a1) {
        return false;
    }
    public static boolean SDL_SetWindowShape(long a0, SDL_Surface a1) {
        return false;
    }
    public static boolean SDL_FlashWindow(long a0, int a1) {
        return false;
    }
    public static boolean SDL_SetWindowProgressState(long a0, int a1) {
        return false;
    }
    public static int SDL_GetWindowProgressState(long a0) {
        return (int) 0;
    }
    public static boolean SDL_SetWindowProgressValue(long a0, float a1) {
        return false;
    }
    public static float SDL_GetWindowProgressValue(long a0) {
        return 0.0f;
    }
    public static void SDL_DestroyWindow(long a0) {
        WINDOWS.remove(a0); if (sMainWindowHandle == a0) { sMainWindowHandle = 0L; }
    }
    public static boolean SDL_ScreenSaverEnabled() {
        return false;
    }
    public static boolean SDL_EnableScreenSaver() {
        return false;
    }
    public static boolean SDL_DisableScreenSaver() {
        return false;
    }
    public static boolean nSDL_GL_LoadLibrary(long a0) {
        return false;
    }
    public static boolean SDL_GL_LoadLibrary(java.nio.ByteBuffer a0) {
        return DomreiNativeBridge.ensureEglInitialized();
    }
    public static boolean SDL_GL_LoadLibrary(CharSequence a0) {
        return DomreiNativeBridge.ensureEglInitialized();
    }
    public static long nSDL_GL_GetProcAddress(long a0) {
        return 0L;
    }
    public static long SDL_GL_GetProcAddress(java.nio.ByteBuffer a0) {
        return SDL_GL_GetProcAddress((CharSequence) MemoryUtil.memUTF8(a0));
    }
    public static long SDL_GL_GetProcAddress(CharSequence a0) {
        return DomreiNativeBridge.getGlProcAddress(a0 != null ? a0.toString() : "");
    }
    public static long nSDL_EGL_GetProcAddress(long a0) {
        return 0L;
    }
    public static long SDL_EGL_GetProcAddress(java.nio.ByteBuffer a0) {
        return 0L;
    }
    public static long SDL_EGL_GetProcAddress(CharSequence a0) {
        return 0L;
    }
    public static void SDL_GL_UnloadLibrary() {
        
    }
    public static boolean nSDL_GL_ExtensionSupported(long a0) {
        return false;
    }
    public static boolean SDL_GL_ExtensionSupported(java.nio.ByteBuffer a0) {
        return false;
    }
    public static boolean SDL_GL_ExtensionSupported(CharSequence a0) {
        return false;
    }
    public static void SDL_GL_ResetAttributes() {
        GL_ATTRS.clear();
    }
    public static boolean SDL_GL_SetAttribute(int a0, int a1) {
        GL_ATTRS.put(a0, a1); return true;
    }
    public static boolean nSDL_GL_GetAttribute(int a0, long a1) {
        return false;
    }
    public static boolean SDL_GL_GetAttribute(int a0, java.nio.IntBuffer a1) {
        Integer v = GL_ATTRS.get(a0); int val = v != null ? v : 0; if (a1 != null && a1.remaining() > 0) a1.put(a1.position(), val); return true;
    }
    public static long SDL_GL_CreateContext(long a0) {
        Integer shareAttr = GL_ATTRS.get(SDL_GL_SHARE_WITH_CURRENT_CONTEXT);
        long shareCtx = (shareAttr != null && shareAttr.intValue() != 0) ? DomreiNativeBridge.getCurrentContext() : 0L;
        long ctx = DomreiNativeBridge.createEglContext(shareCtx);
        if (ctx != 0L) {
            DomreiNativeBridge.makeEglCurrent(ctx);
            sCurrentGlContext = ctx;
        }
        return ctx;
    }
    public static boolean SDL_GL_MakeCurrent(long a0, long a1) {
        boolean ok = DomreiNativeBridge.makeEglCurrent(a1); if (ok) sCurrentGlContext = a1; return ok;
    }
    public static long SDL_GL_GetCurrentWindow() {
        return sMainWindowHandle;
    }
    public static long SDL_GL_GetCurrentContext() {
        return DomreiNativeBridge.getCurrentContext();
    }
    public static long SDL_EGL_GetCurrentDisplay() {
        return 0L;
    }
    public static long SDL_EGL_GetCurrentConfig() {
        return 0L;
    }
    public static long SDL_EGL_GetWindowSurface(long a0) {
        return 0L;
    }
    public static void nSDL_EGL_SetAttributeCallbacks(long a0, long a1, long a2, long a3) {
        
    }
    public static void SDL_EGL_SetAttributeCallbacks(SDL_EGLAttribArrayCallbackI a0, SDL_EGLIntArrayCallbackI a1, SDL_EGLIntArrayCallbackI a2, long a3) {
        
    }
    public static boolean SDL_GL_SetSwapInterval(int a0) {
        return DomreiNativeBridge.setEglSwapInterval(a0);
    }
    public static boolean nSDL_GL_GetSwapInterval(long a0) {
        return false;
    }
    public static boolean SDL_GL_GetSwapInterval(java.nio.IntBuffer a0) {
        return false;
    }
    public static boolean SDL_GL_SwapWindow(long a0) {
        return DomreiNativeBridge.swapEglBuffers(sCurrentGlContext);
    }
    public static boolean SDL_GL_DestroyContext(long a0) {
        if (sCurrentGlContext == a0) sCurrentGlContext = 0L; return DomreiNativeBridge.destroyEglContext(a0);
    }
    public static int SDL_WINDOWPOS_UNDEFINED_DISPLAY(int a0) {
        return SDL_WINDOWPOS_UNDEFINED_MASK | (a0 & 0xFFFF);
    }
    public static boolean SDL_WINDOWPOS_ISUNDEFINED(int a0) {
        return (a0 & 0xFFFF0000) == SDL_WINDOWPOS_UNDEFINED_MASK;
    }
    public static int SDL_WINDOWPOS_CENTERED_DISPLAY(int a0) {
        return SDL_WINDOWPOS_CENTERED_MASK | (a0 & 0xFFFF);
    }
    public static boolean SDL_WINDOWPOS_ISCENTERED(int a0) {
        return (a0 & 0xFFFF0000) == SDL_WINDOWPOS_CENTERED_MASK;
    }
}
