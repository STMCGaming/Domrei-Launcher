package org.lwjgl.domrei;

import java.io.File;
import java.io.RandomAccessFile;
import java.nio.ByteOrder;
import java.nio.IntBuffer;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;
import java.util.concurrent.ConcurrentHashMap;
import org.lwjgl.PointerBuffer;
import org.lwjgl.glfw.CallbackBridge;
import org.lwjgl.system.FunctionProvider;
import org.lwjgl.system.Library;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.system.SharedLibrary;

import static org.lwjgl.system.APIUtil.apiGetFunctionAddress;
import static org.lwjgl.system.JNI.callPPI;
import static org.lwjgl.system.JNI.invokeI;
import static org.lwjgl.system.JNI.invokePI;
import static org.lwjgl.system.JNI.invokePP;
import static org.lwjgl.system.JNI.invokePPI;
import static org.lwjgl.system.JNI.invokePPPI;
import static org.lwjgl.system.JNI.invokePPPP;
import static org.lwjgl.system.JNI.invokePPPPI;
import static org.lwjgl.system.JNI.invokePPPPP;
import static org.lwjgl.system.JNI.invokePPPPPI;
import static org.lwjgl.system.JNI.invokePV;
import static org.lwjgl.system.JNI.invokeV;
import static org.lwjgl.system.MemoryStack.stackPush;
import static org.lwjgl.system.MemoryUtil.memAddress;
import static org.lwjgl.system.MemoryUtil.memGetAddress;
import static org.lwjgl.system.MemoryUtil.memGetInt;

/**
 * Shared pure-Java Android EGL, OSMesa (Freedreno / Panfrost), VirGL vtest, DesktopGL (Kopper Zink),
 * and memory-mapped input bridge used by both GLFW (LWJGL 3.3.3) and SDL3 (LWJGL 3.4+).
 * Deliberately avoids dependencies on UI utilities (ArrayMap, CursorRegistry, etc.).
 */
public final class DomreiNativeBridge {
    private static final int EGL_OPENGL_ES_API = 0x30A0;
    private static final int EGL_OPENGL_API = 0x30A2;
    private static final int EGL_OPENGL_BIT = 0x0008;
    private static final int EGL_OPENGL_ES2_BIT = 0x0004;
    private static final int EGL_OPENGL_ES3_BIT = 0x0040;
    private static final int EGL_NONE = 0x3038;

    private static final int GL_RGBA = 0x1908;
    private static final int GL_UNSIGNED_BYTE = 0x1401;
    private static final int OSMESA_ROW_LENGTH = 0x20;
    private static final int OSMESA_Y_UP = 0x10;
    private static final int WINDOW_FORMAT_RGBX_8888 = 2;

    private static volatile SharedLibrary sEglLib;
    private static volatile SharedLibrary sGlFallbackLib;
    private static volatile boolean sGlFallbackTried = false;
    private static final ThreadLocal<Boolean> sInGlProcLookup = new ThreadLocal<Boolean>();
    private static volatile long sFnEglGetProcAddress = 0L;
    private static volatile long sFnEglMakeCurrent = 0L;
    private static volatile long sFnEglSwapBuffers = 0L;
    private static volatile long sFnEglSwapInterval = 0L;
    private static volatile long sFnEglDestroyContext = 0L;
    private static volatile long sFnGl4esGetProcAddress = 0L;
    private static volatile long sFnOsMesaFallbackGetProcAddress = 0L;
    private static volatile boolean sGlFallbackLookupsCached = false;
    private static volatile long sLastSwapIntervalCtx = 0L;
    private static volatile long sLastSwapCtx = 0L;
    private static volatile long sLastSwapSurface = 0L;
    private static volatile int sLastCursorGrabbedState = -1;
    private static volatile int sSurfaceVsyncCached = -1;

    private static volatile boolean sAdpfTried = false;
    private static long sFnAdpfBindThreadUs = 0L;
    private static long sFnAdpfUpdateTargetUs = 0L;
    private static long sFnAdpfReportBeforeSwap = 0L;
    private static long sFnAdpfMarkPostSwap = 0L;
    private static long sFnAdpfClose = 0L;
    private static long sFnNativeWindowSetSwapInterval = 0L;
    private static long sFnGl4esUpdateMainFbSize = 0L;
    private static long sFnGl4esRegisterCallback = 0L;
    private static volatile boolean sAdpfBoundOnThread = false;
    private static volatile long sLastAdpfTargetNanos = 0L;
    private static long sSwapFrameCount = 0L;

    private static long sEglDisplay = 0L;
    private static long sEglConfig = 0L;
    private static long sEglSurface = 0L;
    private static volatile long sCurrentContext = 0L;
    private static final ConcurrentHashMap<Long, Long> sContextSurfaceMap = new ConcurrentHashMap<Long, Long>();

    // OSMesa / VirGL state
    private static volatile boolean sModeResolved = false;
    private static volatile boolean sUseOsMesa = false;
    private static volatile boolean sUseVirgl = false;
    private static volatile SharedLibrary sMesaLib = null;
    private static volatile SharedLibrary sAndroidLib = null;
    private static volatile SharedLibrary sVirglServerLib = null;
    private static long sFnOsMesaCreateContext = 0L;
    private static long sFnOsMesaMakeCurrent = 0L;
    private static long sFnOsMesaPixelStore = 0L;
    private static long sFnOsMesaDestroyContext = 0L;
    private static long sFnOsMesaGetProcAddress = 0L;
    private static long sFnGlFinish = 0L;
    private static long sFnNativeWindowSetGeometry = 0L;
    private static long sFnNativeWindowLock = 0L;
    private static long sFnNativeWindowUnlockAndPost = 0L;
    private static long sFnVtestMain = 0L;
    private static long sFnVtestSwapBuffers = 0L;
    private static volatile boolean sVirglServerStarted = false;
    private static long sVirglFramebufferPtr = 0L;
    private static int sVirglFramebufferW = 0;
    private static int sVirglFramebufferH = 0;
    private static long sDummyBufferPtr = 0L;
    private static volatile boolean sOsMesaLockedWindow = false;
    private static long sOsMesaBufferStructPtr = 0L;

    private static volatile MappedByteBuffer sInputMmap = null;
    private static int sInputLastReadIdx = 0;
    private static volatile int sDynamicWindowWidth = 0;
    private static volatile int sDynamicWindowHeight = 0;
    private static volatile long sNextMmapProbeNanos = 0L;

    private DomreiNativeBridge() {}

    public static String getActiveRendererId() {
        String id = System.getenv("DOMREI_RENDERER");
        if (id == null || id.isEmpty()) id = System.getenv("POJAV_RENDERER");
        if (id == null || id.isEmpty()) id = System.getenv("SDL_OPENGL_LIBRARY");
        if (id == null || id.isEmpty()) id = System.getProperty("domrei.renderer.id", "");
        return id != null ? id : "";
    }

    private static boolean isDesktopGlRenderer(SharedLibrary eglLib, String rendererId) {
        if (rendererId != null && (rendererId.contains("desktopgl") || rendererId.contains("zink_kopper"))) {
            return true;
        }
        String eglName = eglLib != null ? eglLib.getName() : "";
        return eglName != null && eglName.contains("libEGL_mesa");
    }

    private static int getRequestedGlesMajor() {
        String es = System.getenv("LIBGL_ES");
        if ("2".equals(es)) return 2;
        return 3;
    }

    private static long parseNativeWindowHandle() {
        String nativeWinStr = System.getProperty("domrei.egl.nativeWindow", System.getenv("DOMREI_NATIVE_WINDOW"));
        if (nativeWinStr != null && !nativeWinStr.isEmpty()) {
            try {
                return Long.parseLong(nativeWinStr.trim());
            } catch (NumberFormatException ignored) {
            }
        }
        return 0L;
    }

    private static String resolveInRendererDir(String candidate) {
        if (candidate == null || candidate.isEmpty() || candidate.startsWith("/")) return candidate;
        String libProp = System.getProperty("domrei.renderer.lib");
        if (libProp != null && !libProp.isEmpty()) {
            File dir = new File(libProp).getParentFile();
            if (dir != null) {
                File f = new File(dir, candidate);
                if (f.isFile()) return f.getAbsolutePath();
            }
        }
        return candidate;
    }

    private static void cacheEglFunctions(SharedLibrary lib) {
        if (lib == null) return;
        sFnEglMakeCurrent = lib.getFunctionAddress("eglMakeCurrent");
        sFnEglSwapBuffers = lib.getFunctionAddress("eglSwapBuffers");
        sFnEglSwapInterval = lib.getFunctionAddress("eglSwapInterval");
        sFnEglDestroyContext = lib.getFunctionAddress("eglDestroyContext");
        sFnEglGetProcAddress = lib.getFunctionAddress("eglGetProcAddress");
    }

    private static boolean isSurfaceVsyncEnabled() {
        int cached = sSurfaceVsyncCached;
        if (cached >= 0) {
            return cached == 1;
        }
        String prop = System.getProperty("domrei.surfaceVsync", System.getenv("DOMREI_SURFACE_VSYNC"));
        boolean enabled = "1".equals(prop) || "true".equalsIgnoreCase(prop);
        sSurfaceVsyncCached = enabled ? 1 : 0;
        return enabled;
    }

    private static void ensureAdpfFunctions() {
        if (sAdpfTried) return;
        sAdpfTried = true;
        try {
            SharedLibrary hookLib = Library.loadNative(DomreiNativeBridge.class, "org.lwjgl.domrei", "libdomrei_vulkan_hook.so");
            if (hookLib != null) {
                sFnAdpfBindThreadUs = hookLib.getFunctionAddress("domrei_adpf_bind_render_thread_us");
                sFnAdpfUpdateTargetUs = hookLib.getFunctionAddress("domrei_adpf_update_target_us");
                sFnAdpfReportBeforeSwap = hookLib.getFunctionAddress("domrei_adpf_report_before_swap");
                sFnAdpfMarkPostSwap = hookLib.getFunctionAddress("domrei_adpf_mark_post_swap");
                sFnAdpfClose = hookLib.getFunctionAddress("domrei_adpf_close");
                sFnNativeWindowSetSwapInterval = hookLib.getFunctionAddress("domrei_native_window_set_swap_interval");
                sFnGl4esUpdateMainFbSize = hookLib.getFunctionAddress("domrei_gl4es_update_mainfbsize");
                sFnGl4esRegisterCallback = hookLib.getFunctionAddress("domrei_gl4es_register_callback");
            }
        } catch (Throwable ignored) {
        }
    }

    private static int readTargetMicrosFromState() {
        MappedByteBuffer mmap = sInputMmap;
        if (mmap == null) {
            ensureInputMmap();
            mmap = sInputMmap;
        }
        if (mmap != null) {
            try {
                long targetNs = mmap.getLong(24);
                if (targetNs >= 2_000_000L && targetNs <= 50_000_000L) {
                    sLastAdpfTargetNanos = targetNs;
                    return (int) (targetNs / 1000L);
                }
            } catch (Throwable ignored) {
            }
        }
        float hz = getRefreshRate();
        int us = Math.round(1_000_000f / hz);
        return Math.max(2000, Math.min(50000, us));
    }

    private static void bindAdpfRenderThread() {
        ensureAdpfFunctions();
        if (sFnGl4esUpdateMainFbSize != 0L) {
            try {
                invokeV(getWindowWidth(), getWindowHeight(), sFnGl4esUpdateMainFbSize);
            } catch (Throwable ignored) {
            }
        }
        if (sFnAdpfBindThreadUs != 0L) {
            try {
                int targetUs = readTargetMicrosFromState();
                invokeI(targetUs, sFnAdpfBindThreadUs);
                sAdpfBoundOnThread = true;
            } catch (Throwable ignored) {
            }
        }
    }

    public static void registerGl4esMainFbSizeCallback(long setGetMainFbSizeAddr) {
        if (setGetMainFbSizeAddr == 0L) return;
        ensureAdpfFunctions();
        if (sFnGl4esUpdateMainFbSize != 0L) {
            try {
                invokeV(getWindowWidth(), getWindowHeight(), sFnGl4esUpdateMainFbSize);
            } catch (Throwable ignored) {
            }
        }
        if (sFnGl4esRegisterCallback != 0L) {
            try {
                invokePV(setGetMainFbSizeAddr, sFnGl4esRegisterCallback);
            } catch (Throwable ignored) {
            }
        }
    }

    private static boolean applyNativeWindowSwapInterval(int interval) {
        ensureAdpfFunctions();
        long nativeWin = parseNativeWindowHandle();
        if (nativeWin == 0L || sFnNativeWindowSetSwapInterval == 0L) {
            return false;
        }
        try {
            return invokePI(nativeWin, interval, sFnNativeWindowSetSwapInterval) == 0;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static void syncPostSwapTelemetry() {
        MappedByteBuffer mmap = sInputMmap;
        if (mmap == null) {
            ensureInputMmap();
            mmap = sInputMmap;
        }
        if (mmap != null) {
            try {
                sSwapFrameCount++;
                mmap.putLong(32, sSwapFrameCount);
                if (sAdpfBoundOnThread && sFnAdpfUpdateTargetUs != 0L) {
                    long targetNs = mmap.getLong(24);
                    if (targetNs >= 2_000_000L && targetNs <= 50_000_000L && targetNs != sLastAdpfTargetNanos) {
                        sLastAdpfTargetNanos = targetNs;
                        invokeI((int) (targetNs / 1000L), sFnAdpfUpdateTargetUs);
                    }
                }
            } catch (Throwable ignored) {
            }
        }
    }

    public static synchronized SharedLibrary getEglLib() {
        if (sEglLib != null) {
            return sEglLib;
        }
        String[] rawCandidates = new String[] {
            System.getenv("SDL_EGL_LIBRARY"),
            System.getenv("POJAVEXEC_EGL"),
            System.getenv("LIBGL_EGL"),
            System.getProperty("org.lwjgl.egl.libname"),
            "libEGL.so"
        };
        for (String raw : rawCandidates) {
            if (raw == null || raw.isEmpty()) continue;
            if (raw.contains("OSMesa")) continue;
            String[] attempts = new String[] { raw, resolveInRendererDir(raw) };
            for (String candidate : attempts) {
                if (candidate == null || candidate.isEmpty()) continue;
                try {
                    SharedLibrary lib = Library.loadNative(DomreiNativeBridge.class, "org.lwjgl.domrei", candidate);
                    if (lib.getFunctionAddress("eglCreateContext") != 0L &&
                        lib.getFunctionAddress("eglMakeCurrent") != 0L) {
                        System.out.println("[DomreiGLFW] Using EGL library: " + candidate + " (" + lib.getName() + ")");
                        sEglLib = lib;
                        cacheEglFunctions(lib);
                        return lib;
                    }
                } catch (Throwable ignored) {
                }
            }
        }
        sEglLib = Library.loadNative(DomreiNativeBridge.class, "org.lwjgl.domrei", "libEGL.so");
        cacheEglFunctions(sEglLib);
        System.out.println("[DomreiGLFW] Using fallback EGL library: libEGL.so");
        return sEglLib;
    }

    private static SharedLibrary getGlFallbackLibrary() {
        if (!sGlFallbackTried) {
            synchronized (DomreiNativeBridge.class) {
                if (!sGlFallbackTried) {
                    String libName = System.getProperty("org.lwjgl.opengl.libname");
                    if (libName == null || libName.isEmpty()) {
                        libName = System.getProperty("domrei.renderer.lib");
                    }
                    if (libName != null && !libName.isEmpty()) {
                        try {
                            sGlFallbackLib = Library.loadNative(DomreiNativeBridge.class, "org.lwjgl.opengl", resolveInRendererDir(libName));
                        } catch (Throwable ignored) {
                        }
                    }
                    sGlFallbackTried = true;
                }
            }
        }
        return sGlFallbackLib;
    }

    private static void ensureGlFallbackProcLookups(SharedLibrary glLib) {
        if (!sGlFallbackLookupsCached && glLib != null) {
            sFnGl4esGetProcAddress = glLib.getFunctionAddress("gl4es_GetProcAddress");
            sFnOsMesaFallbackGetProcAddress = glLib.getFunctionAddress("OSMesaGetProcAddress");
            sGlFallbackLookupsCached = true;
        }
    }

    /**
     * Resolves an OpenGL, OSMesa, or EGL entry point across the active GL function provider,
     * the configured OpenGL wrapper library (`gl4es_GetProcAddress` / `OSMesaGetProcAddress`),
     * and `eglGetProcAddress`.
     */
    public static long getGlProcAddress(String name) {
        if (name == null || name.isEmpty()) {
            return 0L;
        }
        try {
            if (sUseOsMesa && sFnOsMesaGetProcAddress != 0L) {
                try (MemoryStack stack = stackPush()) {
                    stack.nASCII(name, true);
                    long addr = invokePP(stack.getPointerAddress(), sFnOsMesaGetProcAddress);
                    if (addr != 0L) {
                        return addr;
                    }
                }
            }
            if (sUseOsMesa && sMesaLib != null) {
                long addr = sMesaLib.getFunctionAddress(name);
                if (addr != 0L) {
                    return addr;
                }
            }

            FunctionProvider provider = null;
            if (!Boolean.TRUE.equals(sInGlProcLookup.get())) {
                sInGlProcLookup.set(Boolean.TRUE);
                try {
                    provider = org.lwjgl.opengl.GL.getFunctionProvider();
                    if (provider != null) {
                        long addr = provider.getFunctionAddress(name);
                        if (addr != 0L) {
                            return addr;
                        }
                    }
                } catch (Throwable ignored) {
                } finally {
                    sInGlProcLookup.remove();
                }
            }
            SharedLibrary glLib = (provider instanceof SharedLibrary) ? (SharedLibrary) provider : getGlFallbackLibrary();
            if (glLib != null) {
                long addr = glLib.getFunctionAddress(name);
                if (addr != 0L) {
                    return addr;
                }
                ensureGlFallbackProcLookups(glLib);
                if (sFnGl4esGetProcAddress != 0L) {
                    try (MemoryStack stack = stackPush()) {
                        stack.nASCII(name, true);
                        addr = invokePP(stack.getPointerAddress(), sFnGl4esGetProcAddress);
                        if (addr != 0L) {
                            return addr;
                        }
                    }
                }
                if (sFnOsMesaFallbackGetProcAddress != 0L) {
                    try (MemoryStack stack = stackPush()) {
                        stack.nASCII(name, true);
                        addr = invokePP(stack.getPointerAddress(), sFnOsMesaFallbackGetProcAddress);
                        if (addr != 0L) {
                            return addr;
                        }
                    }
                }
            }
            SharedLibrary eglLib = getEglLib();
            long eglGetProc = sFnEglGetProcAddress;
            if (eglGetProc == 0L) {
                eglGetProc = eglLib.getFunctionAddress("eglGetProcAddress");
                sFnEglGetProcAddress = eglGetProc;
            }
            if (eglGetProc != 0L) {
                try (MemoryStack stack = stackPush()) {
                    stack.nASCII(name, true);
                    long addr = invokePP(stack.getPointerAddress(), eglGetProc);
                    if (addr != 0L) {
                        return addr;
                    }
                }
            }
            return eglLib.getFunctionAddress(name);
        } catch (Throwable ignored) {
            return 0L;
        }
    }

    public static void updateDynamicWindowSize(int width, int height) {
        if (width > 0 && height > 0) {
            sDynamicWindowWidth = width;
            sDynamicWindowHeight = height;
            if (sFnGl4esUpdateMainFbSize != 0L) {
                try {
                    invokeV(width, height, sFnGl4esUpdateMainFbSize);
                } catch (Throwable ignored) {
                }
            }
        }
    }

    public static int getWindowWidth() {
        MappedByteBuffer mmap = sInputMmap;
        if (mmap == null) {
            ensureInputMmap();
            mmap = sInputMmap;
        }
        if (mmap != null) {
            try {
                int w = mmap.getInt(12);
                if (w > 0) return w;
            } catch (Throwable ignored) { }
        }
        int dynW = sDynamicWindowWidth;
        if (dynW > 0) return dynW;
        String s = System.getProperty("domrei.window.width", System.getenv("DOMREI_WINDOW_WIDTH"));
        if (s != null && !s.isEmpty()) {
            try {
                int w = Integer.parseInt(s.trim());
                if (w > 0) return w;
            } catch (NumberFormatException ignored) { }
        }
        String s2 = System.getProperty("glfwstub.windowWidth");
        if (s2 != null && !s2.isEmpty()) {
            try {
                int w = Integer.parseInt(s2.trim());
                if (w > 0) return w;
            } catch (NumberFormatException ignored) { }
        }
        return 1920;
    }

    public static int getWindowHeight() {
        MappedByteBuffer mmap = sInputMmap;
        if (mmap == null) {
            ensureInputMmap();
            mmap = sInputMmap;
        }
        if (mmap != null) {
            try {
                int h = mmap.getInt(16);
                if (h > 0) return h;
            } catch (Throwable ignored) { }
        }
        int dynH = sDynamicWindowHeight;
        if (dynH > 0) return dynH;
        String s = System.getProperty("domrei.window.height", System.getenv("DOMREI_WINDOW_HEIGHT"));
        if (s != null && !s.isEmpty()) {
            try {
                int h = Integer.parseInt(s.trim());
                if (h > 0) return h;
            } catch (NumberFormatException ignored) { }
        }
        String s2 = System.getProperty("glfwstub.windowHeight");
        if (s2 != null && !s2.isEmpty()) {
            try {
                int h = Integer.parseInt(s2.trim());
                if (h > 0) return h;
            } catch (NumberFormatException ignored) { }
        }
        return 1080;
    }

    public static float getRefreshRate() {
        try {
            String r = System.getProperty("domrei.refreshRate", System.getenv("DOMREI_REFRESH_RATE"));
            if (r != null && !r.isEmpty()) {
                float parsed = Float.parseFloat(r.trim());
                if (parsed >= 30f && parsed <= 480f) return parsed;
            }
        } catch (Throwable ignored) { }
        return 60f;
    }

    private static synchronized void resolveBackendMode() {
        if (sModeResolved) return;
        sModeResolved = true;

        String rendererId = getActiveRendererId();
        String mesaName = System.getenv("LIB_MESA_NAME");
        if (mesaName == null || mesaName.isEmpty()) mesaName = System.getenv("MESA_LIBRARY");
        String eglPref = System.getenv("LIBGL_EGL");
        if (eglPref == null || eglPref.isEmpty()) eglPref = System.getenv("POJAVEXEC_EGL");

        boolean explicitlyDesktopGl = (rendererId != null && (rendererId.contains("desktopgl") || rendererId.contains("zink_kopper")))
            || (eglPref != null && eglPref.contains("libEGL_mesa"));
        if (explicitlyDesktopGl) {
            sUseOsMesa = false;
            sUseVirgl = false;
            return;
        }

        boolean wantsOsMesa = (rendererId != null && (rendererId.startsWith("gallium_") || rendererId.equals("vulkan_zink") || rendererId.equals("custom_gallium")))
            || (mesaName != null && !mesaName.isEmpty());

        if (!wantsOsMesa) {
            SharedLibrary glLib = getGlFallbackLibrary();
            if (glLib != null && glLib.getFunctionAddress("OSMesaCreateContext") != 0L &&
                (eglPref == null || eglPref.isEmpty() || eglPref.contains("OSMesa"))) {
                wantsOsMesa = true;
                sMesaLib = glLib;
            }
        }

        if (wantsOsMesa) {
            try {
                if (sMesaLib == null) {
                    String libTarget = (mesaName != null && !mesaName.isEmpty())
                        ? resolveInRendererDir(mesaName)
                        : resolveInRendererDir(System.getProperty("org.lwjgl.opengl.libname", System.getProperty("domrei.renderer.lib", "")));
                    if (libTarget != null && !libTarget.isEmpty()) {
                        sMesaLib = Library.loadNative(DomreiNativeBridge.class, "org.lwjgl.domrei", libTarget);
                    }
                }
                if (sMesaLib != null && sMesaLib.getFunctionAddress("OSMesaCreateContext") != 0L) {
                    sFnOsMesaCreateContext = sMesaLib.getFunctionAddress("OSMesaCreateContext");
                    sFnOsMesaMakeCurrent = sMesaLib.getFunctionAddress("OSMesaMakeCurrent");
                    sFnOsMesaPixelStore = sMesaLib.getFunctionAddress("OSMesaPixelStore");
                    sFnOsMesaDestroyContext = sMesaLib.getFunctionAddress("OSMesaDestroyContext");
                    sFnOsMesaGetProcAddress = sMesaLib.getFunctionAddress("OSMesaGetProcAddress");
                    sFnGlFinish = sMesaLib.getFunctionAddress("glFinish");
                    sUseOsMesa = (sFnOsMesaCreateContext != 0L && sFnOsMesaMakeCurrent != 0L);
                    sUseVirgl = sUseOsMesa && "gallium_virgl".equals(rendererId);
                    System.out.println("[DomreiGLFW] OSMesa mode active (renderer=" + rendererId + ", virgl=" + sUseVirgl + ")");
                }
            } catch (Throwable t) {
                t.printStackTrace();
                sUseOsMesa = false;
                sUseVirgl = false;
            }
        }
    }

    private static synchronized boolean ensureOsMesaInitialized() {
        if (sDummyBufferPtr == 0L) {
            sDummyBufferPtr = MemoryUtil.nmemCalloc(4L, 1L);
        }
        if (sOsMesaBufferStructPtr == 0L) {
            sOsMesaBufferStructPtr = MemoryUtil.nmemCalloc(1L, 64L);
        }

        if (sUseVirgl) {
            if (sVirglServerStarted) return true;
            if (!ensureRealEglInitialized(EGL_OPENGL_ES_API)) return false;
            try {
                if (sVirglServerLib == null) {
                    String virglPath = resolveInRendererDir("libvirgl_test_server.so");
                    sVirglServerLib = Library.loadNative(DomreiNativeBridge.class, "org.lwjgl.domrei", virglPath);
                }
                sFnVtestMain = sVirglServerLib.getFunctionAddress("vtest_main");
                sFnVtestSwapBuffers = sVirglServerLib.getFunctionAddress("vtest_swap_buffers");
                if (sFnVtestMain == 0L || sFnVtestSwapBuffers == 0L) {
                    System.err.println("[DomreiGLFW] VirGL symbols missing in libvirgl_test_server.so");
                    return false;
                }
                final long serverCtx = createRealEglContext(0L, false);
                if (serverCtx == 0L) return false;
                Thread vtestThread = new Thread(new Runnable() {
                    @Override
                    public void run() {
                        makeRealEglCurrent(serverCtx);
                        try (MemoryStack stack = stackPush()) {
                            PointerBuffer argv = stack.mallocPointer(4);
                            long s0 = memAddress(stack.UTF8("vtest"));
                            long s1 = memAddress(stack.UTF8("--no-loop-or-fork"));
                            long s2 = memAddress(stack.UTF8("--use-gles"));
                            argv.put(0, s0);
                            argv.put(1, s1);
                            argv.put(2, s2);
                            argv.put(3, 0L);
                            invokePI(3, argv.address(), sFnVtestMain);
                        }
                    }
                }, "Domrei-VirGL-VTest");
                vtestThread.setDaemon(true);
                vtestThread.start();
                try {
                    Thread.sleep(100L);
                } catch (InterruptedException ignored) {
                }
                sVirglServerStarted = true;
                System.out.println("[DomreiGLFW] Started VirGL vtest server thread");
                return true;
            } catch (Throwable t) {
                t.printStackTrace();
                return false;
            }
        }

        if (sAndroidLib == null) {
            sAndroidLib = Library.loadNative(DomreiNativeBridge.class, "org.lwjgl.domrei", "libandroid.so");
            sFnNativeWindowSetGeometry = sAndroidLib.getFunctionAddress("ANativeWindow_setBuffersGeometry");
            sFnNativeWindowLock = sAndroidLib.getFunctionAddress("ANativeWindow_lock");
            sFnNativeWindowUnlockAndPost = sAndroidLib.getFunctionAddress("ANativeWindow_unlockAndPost");
            long nativeWin = parseNativeWindowHandle();
            if (nativeWin != 0L && sFnNativeWindowSetGeometry != 0L) {
                invokePI(nativeWin, 0, 0, WINDOW_FORMAT_RGBX_8888, sFnNativeWindowSetGeometry);
            }
        }
        return true;
    }

    public static synchronized boolean ensureEglInitialized() {
        resolveBackendMode();
        if (sUseOsMesa) {
            return ensureOsMesaInitialized();
        }
        SharedLibrary egl = getEglLib();
        int api = isDesktopGlRenderer(egl, getActiveRendererId()) ? EGL_OPENGL_API : EGL_OPENGL_ES_API;
        return ensureRealEglInitialized(api);
    }

    private static synchronized boolean ensureRealEglInitialized(int eglApi) {
        if (sEglDisplay != 0L) {
            return true;
        }
        try {
            SharedLibrary egl = getEglLib();
            long eglGetDisplay = apiGetFunctionAddress(egl, "eglGetDisplay");
            long eglInitialize = apiGetFunctionAddress(egl, "eglInitialize");
            long eglBindAPI = egl.getFunctionAddress("eglBindAPI");
            sEglDisplay = invokePP(0L, eglGetDisplay);
            if (sEglDisplay == 0L) {
                System.err.println("[DomreiSDL] eglGetDisplay returned EGL_NO_DISPLAY");
                return false;
            }
            try (MemoryStack stack = stackPush()) {
                IntBuffer maj = stack.mallocInt(1);
                IntBuffer min = stack.mallocInt(1);
                int ok = invokePPPI(sEglDisplay, memAddress(maj), memAddress(min), eglInitialize);
                if (ok == 0) {
                    long eglGetError = egl.getFunctionAddress("eglGetError");
                    int err = eglGetError != 0L ? invokeI(eglGetError) : -1;
                    System.err.println("[DomreiSDL] eglInitialize failed (eglGetError=0x" + Integer.toHexString(err) + ")");
                    return false;
                }
                if (eglBindAPI != 0L) {
                    int bound = invokeI(eglApi, eglBindAPI);
                    if (bound == 0 && eglApi != EGL_OPENGL_ES_API) {
                        invokeI(EGL_OPENGL_ES_API, eglBindAPI);
                    }
                }
            }
            return true;
        } catch (Throwable t) {
            t.printStackTrace();
            return false;
        }
    }

    public static synchronized long createEglContext(long shareContext) {
        resolveBackendMode();
        if (sUseOsMesa) {
            if (!ensureOsMesaInitialized()) return 0L;
            long ctx = invokePP(GL_RGBA, shareContext, sFnOsMesaCreateContext);
            if (ctx != 0L) {
                System.out.println("[DomreiGLFW] Created OSMesa context=0x" + Long.toHexString(ctx));
            } else {
                System.err.println("[DomreiGLFW] OSMesaCreateContext returned 0!");
            }
            return ctx;
        }
        SharedLibrary egl = getEglLib();
        boolean desktopGl = isDesktopGlRenderer(egl, getActiveRendererId());
        return createRealEglContext(shareContext, desktopGl);
    }

    private static synchronized long createRealEglContext(long shareContext, boolean desktopGl) {
        try (MemoryStack stack = stackPush()) {
            if (sEglDisplay == 0L && !ensureRealEglInitialized(desktopGl ? EGL_OPENGL_API : EGL_OPENGL_ES_API)) {
                return 0L;
            }
            SharedLibrary egl = getEglLib();
            long eglChooseConfig = apiGetFunctionAddress(egl, "eglChooseConfig");
            long eglCreatePbufferSurface = apiGetFunctionAddress(egl, "eglCreatePbufferSurface");
            long eglCreateWindowSurface = apiGetFunctionAddress(egl, "eglCreateWindowSurface");
            long eglCreateContext = apiGetFunctionAddress(egl, "eglCreateContext");

            long nativeWin = parseNativeWindowHandle();
            int surfaceTypeBit = (nativeWin != 0L) ? 0x0004 : 0x0001;
            int esMajor = getRequestedGlesMajor();
            int renderableType = desktopGl ? EGL_OPENGL_BIT : (esMajor == 2 ? EGL_OPENGL_ES2_BIT : EGL_OPENGL_ES3_BIT);

            if (sEglConfig == 0L) {
                IntBuffer attribs = stack.ints(
                    0x3024, 8,
                    0x3023, 8,
                    0x3022, 8,
                    0x3021, 8,
                    0x3025, 24,
                    0x3026, 8,
                    0x3033, surfaceTypeBit,
                    0x3040, renderableType,
                    EGL_NONE
                );
                PointerBuffer configs = stack.mallocPointer(1);
                IntBuffer numConfigs = stack.mallocInt(1);
                int ok = invokePPPPPI(sEglDisplay, memAddress(attribs), memAddress(configs), 1L, memAddress(numConfigs), eglChooseConfig);
                if (ok == 0 || numConfigs.get(0) == 0) {
                    IntBuffer fallbackAttribs = stack.ints(
                        0x3024, 8,
                        0x3023, 8,
                        0x3022, 8,
                        0x3025, 16,
                        0x3040, desktopGl ? EGL_OPENGL_ES3_BIT : EGL_OPENGL_ES2_BIT,
                        EGL_NONE
                    );
                    invokePPPPPI(sEglDisplay, memAddress(fallbackAttribs), memAddress(configs), 1L, memAddress(numConfigs), eglChooseConfig);
                }
                if (numConfigs.get(0) > 0) {
                    sEglConfig = configs.get(0);
                }
            }

            long surface = sEglSurface;
            int winW = getWindowWidth();
            int winH = getWindowHeight();
            if (surface == 0L) {
                if (nativeWin != 0L) {
                    IntBuffer winAttribs = stack.ints(EGL_NONE);
                    surface = invokePPPPP(sEglDisplay, sEglConfig, nativeWin, memAddress(winAttribs), eglCreateWindowSurface);
                    if (surface != 0L) {
                        long eglSurfaceAttrib = egl.getFunctionAddress("eglSurfaceAttrib");
                        if (eglSurfaceAttrib != 0L) {
                            // Hint EGL_SWAP_BEHAVIOR (0x3093) = EGL_BUFFER_DESTROYED (0x3095) so Adreno/Mali
                            // skip unnecessary full-frame tile preserve/resolve copies between swaps.
                            invokePPI(sEglDisplay, surface, 0x3093, 0x3095, eglSurfaceAttrib);
                        }
                    }
                    System.out.println("[DomreiGLFW] Attached EGL WindowSurface=0x" + Long.toHexString(surface) + " to ANativeWindow=0x" + Long.toHexString(nativeWin));
                }
                if (surface == 0L) {
                    IntBuffer pbufAttribs = stack.ints(
                        0x3057, Math.max(1, winW),
                        0x3056, Math.max(1, winH),
                        EGL_NONE
                    );
                    surface = invokePPPP(sEglDisplay, sEglConfig, memAddress(pbufAttribs), eglCreatePbufferSurface);
                    System.out.println("[DomreiGLFW] Fallback EGL PbufferSurface=0x" + Long.toHexString(surface));
                }
                sEglSurface = surface;
            } else {
                IntBuffer pbufAttribs = stack.ints(
                    0x3057, 1,
                    0x3056, 1,
                    EGL_NONE
                );
                long pbuf = invokePPPP(sEglDisplay, sEglConfig, memAddress(pbufAttribs), eglCreatePbufferSurface);
                if (pbuf != 0L) {
                    surface = pbuf;
                }
            }

            IntBuffer ctxAttribs = desktopGl
                ? stack.ints(EGL_NONE)
                : stack.ints(0x3098, esMajor, EGL_NONE);
            long ctx = invokePPPPP(sEglDisplay, sEglConfig, shareContext, memAddress(ctxAttribs), eglCreateContext);
            if (ctx == 0L && !desktopGl && esMajor != 2) {
                IntBuffer es2Attribs = stack.ints(0x3098, 2, EGL_NONE);
                ctx = invokePPPPP(sEglDisplay, sEglConfig, shareContext, memAddress(es2Attribs), eglCreateContext);
            }
            if (ctx != 0L) {
                sContextSurfaceMap.put(ctx, surface);
                System.out.println("[DomreiGLFW] Created EGL context=0x" + Long.toHexString(ctx) + ", surface=0x" + Long.toHexString(surface) + " (" + winW + "x" + winH + ", desktopGl=" + desktopGl + ")");
            } else {
                System.err.println("[DomreiSDL] eglCreateContext returned 0!");
            }
            return ctx;
        } catch (Throwable t) {
            t.printStackTrace();
            return 0L;
        }
    }

    private static void bindOsMesaFrameBuffer(long ctx) {
        if (ctx == 0L || sFnOsMesaMakeCurrent == 0L) return;
        if (sUseVirgl) {
            int w = Math.max(1, getWindowWidth());
            int h = Math.max(1, getWindowHeight());
            if (sVirglFramebufferPtr == 0L || sVirglFramebufferW != w || sVirglFramebufferH != h) {
                long newBuf = MemoryUtil.nmemCalloc((long) w * (long) h, 4L);
                if (newBuf != 0L) {
                    if (sVirglFramebufferPtr != 0L) {
                        MemoryUtil.nmemFree(sVirglFramebufferPtr);
                    }
                    sVirglFramebufferPtr = newBuf;
                    sVirglFramebufferW = w;
                    sVirglFramebufferH = h;
                }
            }
            if (sVirglFramebufferPtr != 0L) {
                callPPI(ctx, sVirglFramebufferPtr, GL_UNSIGNED_BYTE, sVirglFramebufferW, sVirglFramebufferH, sFnOsMesaMakeCurrent);
            }
            return;
        }

        long nativeWin = parseNativeWindowHandle();
        if (nativeWin != 0L && sFnNativeWindowLock != 0L && sOsMesaBufferStructPtr != 0L) {
            if (!sOsMesaLockedWindow) {
                int lockRes = invokePPPI(nativeWin, sOsMesaBufferStructPtr, 0L, sFnNativeWindowLock);
                sOsMesaLockedWindow = (lockRes == 0);
            }
            if (sOsMesaLockedWindow) {
                int bufW = Math.max(1, memGetInt(sOsMesaBufferStructPtr + 0L));
                int bufH = Math.max(1, memGetInt(sOsMesaBufferStructPtr + 4L));
                int stride = Math.max(bufW, memGetInt(sOsMesaBufferStructPtr + 8L));
                long bits = memGetAddress(sOsMesaBufferStructPtr + 16L);
                if (bits != 0L) {
                    callPPI(ctx, bits, GL_UNSIGNED_BYTE, bufW, bufH, sFnOsMesaMakeCurrent);
                    if (sFnOsMesaPixelStore != 0L) {
                        invokeV(OSMESA_ROW_LENGTH, stride, sFnOsMesaPixelStore);
                        invokeV(OSMESA_Y_UP, 0, sFnOsMesaPixelStore);
                    }
                    return;
                }
            }
        }

        if (sDummyBufferPtr != 0L) {
            callPPI(ctx, sDummyBufferPtr, GL_UNSIGNED_BYTE, 1, 1, sFnOsMesaMakeCurrent);
            if (sFnOsMesaPixelStore != 0L) {
                invokeV(OSMESA_Y_UP, 0, sFnOsMesaPixelStore);
            }
        }
    }

    public static synchronized boolean makeEglCurrent(long ctx) {
        if (sUseOsMesa) {
            if (ctx == 0L) {
                if (sOsMesaLockedWindow) {
                    long nativeWin = parseNativeWindowHandle();
                    if (nativeWin != 0L && sFnNativeWindowUnlockAndPost != 0L) {
                        invokePI(nativeWin, sFnNativeWindowUnlockAndPost);
                    }
                    sOsMesaLockedWindow = false;
                }
                sCurrentContext = 0L;
                return true;
            }
            sCurrentContext = ctx;
            bindOsMesaFrameBuffer(ctx);
            bindAdpfRenderThread();
            if (sLastSwapIntervalCtx != ctx) {
                sLastSwapIntervalCtx = ctx;
                if (!isSurfaceVsyncEnabled()) {
                    setEglSwapInterval(0);
                }
            }
            return true;
        }
        boolean ok = makeRealEglCurrent(ctx);
        if (ok && ctx != 0L) {
            long activeSurface = resolveSurfaceForContext(ctx);
            if (activeSurface != 0L && activeSurface == sEglSurface) {
                bindAdpfRenderThread();
            }
        }
        return ok;
    }

    private static long resolveSurfaceForContext(long ctx) {
        if (ctx == sLastSwapCtx && sLastSwapSurface != 0L) {
            return sLastSwapSurface;
        }
        Long surfaceObj = sContextSurfaceMap.get(ctx);
        long surface = (surfaceObj != null && surfaceObj != 0L) ? surfaceObj : sEglSurface;
        if (surface != 0L) {
            sLastSwapCtx = ctx;
            sLastSwapSurface = surface;
        }
        return surface;
    }

    private static synchronized boolean makeRealEglCurrent(long ctx) {
        if (sEglDisplay == 0L) return false;
        long eglMakeCurrent = sFnEglMakeCurrent;
        if (eglMakeCurrent == 0L) {
            SharedLibrary egl = getEglLib();
            eglMakeCurrent = apiGetFunctionAddress(egl, "eglMakeCurrent");
            sFnEglMakeCurrent = eglMakeCurrent;
        }
        if (ctx == 0L) {
            int ok = invokePPPPI(sEglDisplay, 0L, 0L, 0L, eglMakeCurrent);
            sCurrentContext = 0L;
            return ok != 0;
        }
        long surface = resolveSurfaceForContext(ctx);
        int ok = invokePPPPI(sEglDisplay, surface, surface, ctx, eglMakeCurrent);
        if (ok != 0) {
            sCurrentContext = ctx;
            if (sLastSwapIntervalCtx != ctx) {
                sLastSwapIntervalCtx = ctx;
                if (!isSurfaceVsyncEnabled()) {
                    setEglSwapInterval(0);
                }
            }
            return true;
        }
        return false;
    }

    public static synchronized boolean destroyEglContext(long ctx) {
        if (ctx == 0L) return true;
        if (sUseOsMesa) {
            if (sCurrentContext == ctx) {
                makeEglCurrent(0L);
            }
            if (sFnOsMesaDestroyContext != 0L) {
                invokePV(ctx, sFnOsMesaDestroyContext);
            }
            return true;
        }
        if (sEglDisplay == 0L) return true;
        if (sCurrentContext == ctx) {
            makeEglCurrent(0L);
        }
        if (sLastSwapCtx == ctx) {
            sLastSwapCtx = 0L;
            sLastSwapSurface = 0L;
        }
        sContextSurfaceMap.remove(ctx);
        long eglDestroyContext = sFnEglDestroyContext;
        if (eglDestroyContext == 0L) {
            eglDestroyContext = getEglLib().getFunctionAddress("eglDestroyContext");
            sFnEglDestroyContext = eglDestroyContext;
        }
        if (eglDestroyContext != 0L) {
            return invokePPI(sEglDisplay, ctx, eglDestroyContext) != 0;
        }
        return true;
    }

    public static long getCurrentContext() {
        return sCurrentContext;
    }

    public static boolean swapEglBuffers(long ctx) {
        long activeCtx = (ctx != 0L) ? ctx : sCurrentContext;
        if (sAdpfBoundOnThread && sFnAdpfReportBeforeSwap != 0L) {
            invokeV(sFnAdpfReportBeforeSwap);
        }
        if (sUseOsMesa) {
            if (activeCtx == 0L) return false;
            if (sFnGlFinish != 0L) {
                invokeV(sFnGlFinish);
            }
            if (sUseVirgl) {
                if (sFnVtestSwapBuffers != 0L) {
                    invokeV(sFnVtestSwapBuffers);
                }
                if (sAdpfBoundOnThread && sFnAdpfMarkPostSwap != 0L) {
                    invokeV(sFnAdpfMarkPostSwap);
                }
                syncPostSwapTelemetry();
                return true;
            }
            long nativeWin = parseNativeWindowHandle();
            if (nativeWin != 0L && sOsMesaLockedWindow && sFnNativeWindowUnlockAndPost != 0L) {
                invokePI(nativeWin, sFnNativeWindowUnlockAndPost);
                sOsMesaLockedWindow = false;
            }
            bindOsMesaFrameBuffer(activeCtx);
            if (sAdpfBoundOnThread && sFnAdpfMarkPostSwap != 0L) {
                invokeV(sFnAdpfMarkPostSwap);
            }
            syncPostSwapTelemetry();
            return true;
        }
        if (sEglDisplay == 0L || activeCtx == 0L) return false;
        long surface = (activeCtx == sLastSwapCtx && sLastSwapSurface != 0L)
            ? sLastSwapSurface
            : resolveSurfaceForContext(activeCtx);
        if (surface == 0L) return false;
        long eglSwapBuffers = sFnEglSwapBuffers;
        if (eglSwapBuffers == 0L) {
            eglSwapBuffers = apiGetFunctionAddress(getEglLib(), "eglSwapBuffers");
            sFnEglSwapBuffers = eglSwapBuffers;
        }
        boolean swapped = invokePPI(sEglDisplay, surface, eglSwapBuffers) != 0;
        if (sAdpfBoundOnThread && sFnAdpfMarkPostSwap != 0L) {
            invokeV(sFnAdpfMarkPostSwap);
        }
        if (swapped) {
            syncPostSwapTelemetry();
            // Reinforce swapInterval(0) on early swaps in case the GL driver/renderer resets
            // swap interval during initial shader/FBO warmup frames.
            if ((sSwapFrameCount == 1L || sSwapFrameCount == 5L || sSwapFrameCount == 30L) && !isSurfaceVsyncEnabled()) {
                setEglSwapInterval(0);
            }
        }
        return swapped;
    }

    public static boolean setEglSwapInterval(int interval) {
        int effectiveInterval = isSurfaceVsyncEnabled() ? interval : 0;
        if (sUseOsMesa) {
            applyNativeWindowSwapInterval(effectiveInterval);
            return true;
        }
        if (sEglDisplay == 0L) {
            return applyNativeWindowSwapInterval(effectiveInterval);
        }
        long eglSwapInterval = sFnEglSwapInterval;
        if (eglSwapInterval == 0L) {
            eglSwapInterval = apiGetFunctionAddress(getEglLib(), "eglSwapInterval");
            sFnEglSwapInterval = eglSwapInterval;
        }
        boolean eglOk = eglSwapInterval != 0L && invokePI(sEglDisplay, effectiveInterval, eglSwapInterval) != 0;
        if (!eglOk) {
            // Only bypass EGL to ANativeWindow::setSwapInterval when eglSwapInterval itself failed;
            // calling ANativeWindow::setSwapInterval(0) behind an active EGL surface forces async buffer drops.
            if (applyNativeWindowSwapInterval(effectiveInterval)) {
                return true;
            }
        }
        return eglOk;
    }

    public static synchronized void terminateEgl() {
        if (sUseOsMesa) {
            makeEglCurrent(0L);
            if (sVirglFramebufferPtr != 0L) {
                MemoryUtil.nmemFree(sVirglFramebufferPtr);
                sVirglFramebufferPtr = 0L;
            }
            if (sDummyBufferPtr != 0L) {
                MemoryUtil.nmemFree(sDummyBufferPtr);
                sDummyBufferPtr = 0L;
            }
            if (sOsMesaBufferStructPtr != 0L) {
                MemoryUtil.nmemFree(sOsMesaBufferStructPtr);
                sOsMesaBufferStructPtr = 0L;
            }
        }
        if (sEglDisplay != 0L) {
            long eglTerminate = apiGetFunctionAddress(getEglLib(), "eglTerminate");
            invokePI(sEglDisplay, eglTerminate);
            sEglDisplay = 0L;
            sEglConfig = 0L;
            sEglSurface = 0L;
            sCurrentContext = 0L;
            sLastSwapCtx = 0L;
            sLastSwapSurface = 0L;
            sLastSwapIntervalCtx = 0L;
            sContextSurfaceMap.clear();
        }
        if (sAdpfBoundOnThread && sFnAdpfClose != 0L) {
            sAdpfBoundOnThread = false;
            invokeV(sFnAdpfClose);
        }
    }

    private static synchronized void ensureInputMmap() {
        if (sInputMmap != null) return;
        long now = System.nanoTime();
        if (now < sNextMmapProbeNanos) return;
        sNextMmapProbeNanos = now + 250_000_000L;
        try {
            String tmpDir = System.getProperty("java.io.tmpdir", "");
            File mmapFile = new File(tmpDir, "domrei_input.mmap");
            if (!mmapFile.exists()) return;
            try (RandomAccessFile raf = new RandomAccessFile(mmapFile, "rw")) {
                if (raf.length() < 1024L) raf.setLength(1024L);
                MappedByteBuffer buf = raf.getChannel().map(FileChannel.MapMode.READ_WRITE, 0L, 1024L);
                buf.order(ByteOrder.LITTLE_ENDIAN);
                sInputLastReadIdx = buf.getInt(0);
                sInputMmap = buf;
            }
        } catch (Throwable ignored) {
        }
    }

    public static void setCursorGrabbed(boolean grabbed) {
        CallbackBridge.nativeSetGrabbing(grabbed);
        int state = grabbed ? 1 : 0;
        if (sLastCursorGrabbedState == state && sInputMmap != null) {
            return;
        }
        ensureInputMmap();
        if (sInputMmap != null) {
            try {
                sInputMmap.putInt(8, state);
                sLastCursorGrabbedState = state;
            } catch (Throwable ignored) {
            }
        }
    }

    public static synchronized boolean pollNextMmapEvent(int[] out4Ints, float[] out2Floats) {
        ensureInputMmap();
        if (sInputMmap == null) return false;
        try {
            int writeIdx = sInputMmap.getInt(0);
            if (writeIdx - sInputLastReadIdx > 32) {
                sInputLastReadIdx = writeIdx - 32;
            }
            if (sInputLastReadIdx >= writeIdx) {
                return false;
            }
            int slotOffset = 64 + (sInputLastReadIdx & 31) * 24;
            out4Ints[0] = sInputMmap.getInt(slotOffset);
            out4Ints[1] = sInputMmap.getInt(slotOffset + 4);
            out4Ints[2] = sInputMmap.getInt(slotOffset + 8);
            out4Ints[3] = sInputMmap.getInt(slotOffset + 12);
            out2Floats[0] = sInputMmap.getFloat(slotOffset + 16);
            out2Floats[1] = sInputMmap.getFloat(slotOffset + 20);
            sInputLastReadIdx++;
            sInputMmap.putInt(4, sInputLastReadIdx);
            if (out4Ints[0] == 6 && out4Ints[1] > 0 && out4Ints[2] > 0) {
                sDynamicWindowWidth = out4Ints[1];
                sDynamicWindowHeight = out4Ints[2];
            }
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }
}
