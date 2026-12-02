package org.lwjgl.sdl;

import java.nio.ByteBuffer;
import java.nio.LongBuffer;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.FunctionProvider;
import org.lwjgl.system.JNI;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.system.Pointer;
import org.lwjgl.vulkan.KHRAndroidSurface;
import org.lwjgl.vulkan.KHRSurface;
import org.lwjgl.vulkan.VK;
import org.lwjgl.vulkan.VK10;
import org.lwjgl.vulkan.VkAllocationCallbacks;
import org.lwjgl.vulkan.VkAndroidSurfaceCreateInfoKHR;
import org.lwjgl.vulkan.VkInstance;
import org.lwjgl.vulkan.VkPhysicalDevice;

public class SDLVulkan {
    private static volatile boolean sVkLoaded = false;
    private static volatile long sVkGetInstanceProcAddr = 0L;
    private static long sExtArrayPtr = 0L;
    private static long sExtSurfacePtr = 0L;
    private static long sExtAndroidSurfacePtr = 0L;

    protected SDLVulkan() { throw new UnsupportedOperationException(); }
    public static final class Functions { private Functions() {} }

    private static boolean isVkInitialized() {
        try {
            return VK.getFunctionProvider() != null;
        } catch (IllegalStateException ignored) {
            return false;
        }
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

    private static synchronized long ensureExtensionArray() {
        if (sExtArrayPtr == 0L) {
            ByteBuffer ext0 = MemoryUtil.memUTF8("VK_KHR_surface", true);
            ByteBuffer ext1 = MemoryUtil.memUTF8("VK_KHR_android_surface", true);
            sExtSurfacePtr = MemoryUtil.memAddress(ext0);
            sExtAndroidSurfacePtr = MemoryUtil.memAddress(ext1);
            sExtArrayPtr = MemoryUtil.nmemAlloc(2L * Pointer.POINTER_SIZE);
            MemoryUtil.memPutAddress(sExtArrayPtr, sExtSurfacePtr);
            MemoryUtil.memPutAddress(sExtArrayPtr + Pointer.POINTER_SIZE, sExtAndroidSurfacePtr);
        }
        return sExtArrayPtr;
    }

    private static long resolveInstanceProc(long instanceAddr, String name) {
        if (sVkGetInstanceProcAddr == 0L || instanceAddr == 0L) {
            return 0L;
        }
        try (MemoryStack stack = MemoryStack.stackPush()) {
            stack.nASCII(name, true);
            return JNI.callPPP(instanceAddr, stack.getPointerAddress(), sVkGetInstanceProcAddr);
        }
    }

    public static boolean nSDL_Vulkan_LoadLibrary(long a0) {
        CharSequence path = a0 != 0L ? MemoryUtil.memUTF8Safe(a0) : null;
        return SDL_Vulkan_LoadLibrary(path);
    }

    public static boolean SDL_Vulkan_LoadLibrary(ByteBuffer a0) {
        CharSequence path = a0 != null ? MemoryUtil.memUTF8Safe(a0) : null;
        return SDL_Vulkan_LoadLibrary(path);
    }

    public static boolean SDL_Vulkan_LoadLibrary(CharSequence a0) {
        if (!isVkInitialized()) {
            String libName = (a0 != null && a0.length() > 0) ? a0.toString() : null;
            try {
                if (libName != null) {
                    try {
                        VK.create(libName);
                    } catch (Throwable firstFailure) {
                        VK.create();
                    }
                } else {
                    VK.create();
                }
            } catch (Throwable t) {
                String msg = t.getMessage();
                SDLError.domreiSetError(msg != null ? msg : t.toString());
                sVkLoaded = false;
                sVkGetInstanceProcAddr = 0L;
                return false;
            }
        }

        long gipa = 0L;
        try {
            FunctionProvider fp = VK.getFunctionProvider();
            if (fp != null) {
                gipa = fp.getFunctionAddress("vkGetInstanceProcAddr");
            }
        } catch (Throwable t) {
            SDLError.domreiSetError(t.getMessage());
            sVkLoaded = false;
            sVkGetInstanceProcAddr = 0L;
            return false;
        }
        if (gipa == 0L) {
            SDLError.domreiSetError("vkGetInstanceProcAddr symbol not found in Vulkan library");
            sVkLoaded = false;
            sVkGetInstanceProcAddr = 0L;
            return false;
        }

        sVkGetInstanceProcAddr = gipa;
        sVkLoaded = true;
        return true;
    }

    public static long SDL_Vulkan_GetVkGetInstanceProcAddr() {
        if (!sVkLoaded && !SDL_Vulkan_LoadLibrary((CharSequence) null)) {
            return 0L;
        }
        return sVkGetInstanceProcAddr;
    }

    public static void SDL_Vulkan_UnloadLibrary() {
        sVkLoaded = false;
    }

    public static long nSDL_Vulkan_GetInstanceExtensions(long countPtr) {
        if (!sVkLoaded && !SDL_Vulkan_LoadLibrary((CharSequence) null)) {
            if (countPtr != 0L) {
                MemoryUtil.memPutInt(countPtr, 0);
            }
            return 0L;
        }
        long arr = ensureExtensionArray();
        if (countPtr != 0L) {
            MemoryUtil.memPutInt(countPtr, 2);
        }
        return arr;
    }

    public static PointerBuffer SDL_Vulkan_GetInstanceExtensions() {
        if (!sVkLoaded && !SDL_Vulkan_LoadLibrary((CharSequence) null)) {
            return null;
        }
        return MemoryUtil.memPointerBuffer(ensureExtensionArray(), 2);
    }

    public static boolean nSDL_Vulkan_CreateSurface(long window, long instanceAddr, long allocatorAddr, long surfaceOutAddr) {
        if (instanceAddr == 0L || surfaceOutAddr == 0L) {
            SDLError.domreiSetError("Invalid Vulkan instance or surface output pointer");
            return false;
        }
        if (!sVkLoaded && !SDL_Vulkan_LoadLibrary((CharSequence) null)) {
            return false;
        }
        long nativeWin = parseNativeWindowHandle();
        if (nativeWin == 0L) {
            SDLError.domreiSetError("ANativeWindow handle is unavailable for Vulkan surface creation");
            return false;
        }
        long createFn = resolveInstanceProc(instanceAddr, "vkCreateAndroidSurfaceKHR");
        if (createFn == 0L) {
            SDLError.domreiSetError("vkCreateAndroidSurfaceKHR function pointer not available");
            return false;
        }
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkAndroidSurfaceCreateInfoKHR createInfo = VkAndroidSurfaceCreateInfoKHR.calloc(stack)
                .sType(KHRAndroidSurface.VK_STRUCTURE_TYPE_ANDROID_SURFACE_CREATE_INFO_KHR)
                .window(nativeWin);
            int err = JNI.callPPPPI(instanceAddr, createInfo.address(), allocatorAddr, surfaceOutAddr, createFn);
            if (err != VK10.VK_SUCCESS) {
                SDLError.domreiSetError("vkCreateAndroidSurfaceKHR failed with VkResult " + err);
                return false;
            }
            return true;
        }
    }

    public static boolean SDL_Vulkan_CreateSurface(long window, VkInstance instance, VkAllocationCallbacks allocator, LongBuffer surface) {
        if (instance == null || surface == null || surface.remaining() < 1) {
            SDLError.domreiSetError("Invalid VkInstance or LongBuffer for SDL_Vulkan_CreateSurface");
            return false;
        }
        if (!sVkLoaded && !SDL_Vulkan_LoadLibrary((CharSequence) null)) {
            return false;
        }
        long nativeWin = parseNativeWindowHandle();
        if (nativeWin == 0L) {
            SDLError.domreiSetError("ANativeWindow handle is unavailable for Vulkan surface creation");
            return false;
        }
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkAndroidSurfaceCreateInfoKHR createInfo = VkAndroidSurfaceCreateInfoKHR.calloc(stack)
                .sType(KHRAndroidSurface.VK_STRUCTURE_TYPE_ANDROID_SURFACE_CREATE_INFO_KHR)
                .window(nativeWin);
            long createFn = 0L;
            try {
                createFn = instance.getCapabilities().vkCreateAndroidSurfaceKHR;
            } catch (Throwable ignored) {
            }
            if (createFn == 0L) {
                createFn = resolveInstanceProc(instance.address(), "vkCreateAndroidSurfaceKHR");
            }
            if (createFn == 0L) {
                SDLError.domreiSetError("vkCreateAndroidSurfaceKHR function pointer not available");
                return false;
            }
            int err = JNI.callPPPPI(
                instance.address(),
                createInfo.address(),
                MemoryUtil.memAddressSafe(allocator),
                MemoryUtil.memAddress(surface),
                createFn
            );
            if (err != VK10.VK_SUCCESS) {
                SDLError.domreiSetError("vkCreateAndroidSurfaceKHR failed with VkResult " + err);
                return false;
            }
            return true;
        }
    }

    public static void nSDL_Vulkan_DestroySurface(long instanceAddr, long surface, long allocatorAddr) {
        if (instanceAddr == 0L || surface == 0L) {
            return;
        }
        long destroyFn = resolveInstanceProc(instanceAddr, "vkDestroySurfaceKHR");
        if (destroyFn != 0L) {
            JNI.callPJPV(instanceAddr, surface, allocatorAddr, destroyFn);
        }
    }

    public static void SDL_Vulkan_DestroySurface(VkInstance instance, long surface, VkAllocationCallbacks allocator) {
        if (instance == null || surface == 0L) {
            return;
        }
        long destroyFn = 0L;
        try {
            destroyFn = instance.getCapabilities().vkDestroySurfaceKHR;
        } catch (Throwable ignored) {
        }
        if (destroyFn != 0L) {
            KHRSurface.vkDestroySurfaceKHR(instance, surface, allocator);
        } else {
            nSDL_Vulkan_DestroySurface(instance.address(), surface, MemoryUtil.memAddressSafe(allocator));
        }
    }

    public static boolean SDL_Vulkan_GetPresentationSupport(VkInstance instance, VkPhysicalDevice physicalDevice, int queueFamilyIndex) {
        if (!sVkLoaded && !SDL_Vulkan_LoadLibrary((CharSequence) null)) {
            return false;
        }
        // Per Vulkan VK_KHR_android_surface specification, all Android physical device queue families
        // support presentation to any ANativeWindow surface.
        return instance != null && physicalDevice != null && queueFamilyIndex >= 0;
    }
}
