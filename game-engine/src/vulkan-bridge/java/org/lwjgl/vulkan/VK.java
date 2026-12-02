package org.lwjgl.vulkan;

import java.nio.IntBuffer;
import java.util.HashSet;
import java.util.Set;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.APIUtil;
import org.lwjgl.system.Configuration;
import org.lwjgl.system.FunctionProvider;
import org.lwjgl.system.Library;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.NativeResource;
import org.lwjgl.system.Platform;
import org.lwjgl.system.SharedLibrary;
import org.lwjgl.system.linux.LinuxLibrary;

/**
 * Android-compatible LWJGL 3.4.1 VK entry point.
 * Avoids calling missing JNI {@link #getVulkanDriverHandle()} and printing
 * spurious UnsatisfiedLinkError stack traces on launch.
 */
public final class VK {
    private static FunctionProvider functionProvider;
    private static GlobalCommands globalCommands;

    static {
        if (!Configuration.VULKAN_EXPLICIT_INIT.get(false)) {
            create();
        }
    }

    private VK() {
    }

    public static void create() {
        if (tryCreateFromEnv()) {
            return;
        }
        Platform platform = Platform.get();
        SharedLibrary vk;
        if (platform == Platform.LINUX || platform == Platform.FREEBSD) {
            vk = Library.loadNative(
                VK.class,
                "org.lwjgl.vulkan",
                Configuration.VULKAN_LIBRARY_NAME,
                "libvulkan.so.1",
                "libvulkan.so"
            );
        } else if (platform == Platform.WINDOWS) {
            vk = Library.loadNative(VK.class, "org.lwjgl.vulkan", Configuration.VULKAN_LIBRARY_NAME, "vulkan-1");
        } else if (platform == Platform.MACOSX) {
            String override = Configuration.VULKAN_LIBRARY_NAME.get();
            if (override != null) {
                vk = Library.loadNative(VK.class, "org.lwjgl.vulkan", override);
            } else {
                try {
                    vk = Library.loadNative(VK.class, "org.lwjgl.vulkan", "MoltenVK", true);
                } catch (Throwable ignored) {
                    vk = Library.loadNative(VK.class, "org.lwjgl.vulkan", "libvulkan.1.dylib");
                }
            }
        } else {
            throw new IllegalStateException();
        }
        create(vk);
    }

    private static boolean tryCreateFromEnv() {
        if (Platform.get() != Platform.LINUX) {
            return false;
        }
        if (Boolean.getBoolean("domrei.vulkan.useDriverHandle")) {
            try {
                long handle = getVulkanDriverHandle();
                if (handle != 0L) {
                    create(Library.createFromHandle("libvulkan.so", handle));
                    return true;
                }
            } catch (UnsatisfiedLinkError ignored) {
            }
        }
        String ptrEnv = System.getenv("VULKAN_PTR");
        if (ptrEnv != null && !ptrEnv.isEmpty()) {
            try {
                long handle = parseUnsignedHandle(ptrEnv);
                if (handle != 0L) {
                    SharedLibrary lib;
                    try {
                        lib = new LinuxLibrary("libvulkan.so", handle);
                    } catch (Throwable unused) {
                        lib = Library.createFromHandle("libvulkan.so", handle);
                    }
                    System.out.println("[DomreiVulkan] Using custom Vulkan loader handle=0x" + Long.toHexString(handle));
                    create(lib);
                    return true;
                }
            } catch (Throwable t) {
                System.err.println("[DomreiVulkan] Failed to bind VULKAN_PTR (" + ptrEnv + "): " + t);
            }
        }
        return false;
    }

    private static long parseUnsignedHandle(String raw) {
        String s = raw.trim();
        if (s.startsWith("0x") || s.startsWith("0X")) {
            return Long.parseUnsignedLong(s.substring(2), 16);
        }
        return Long.parseUnsignedLong(s);
    }

    public static void create(String libName) {
        if (tryCreateFromEnv()) {
            return;
        }
        create(Library.loadNative(VK.class, "org.lwjgl.vulkan", libName));
    }

    public static void create(FunctionProvider functionProvider) {
        if (VK.functionProvider != null) {
            throw new IllegalStateException("Vulkan has already been created.");
        }
        VK.functionProvider = functionProvider;
        VK.globalCommands = new GlobalCommands(functionProvider);
    }

    public static void destroy() {
        if (functionProvider == null) {
            return;
        }
        if (functionProvider instanceof NativeResource) {
            ((NativeResource) functionProvider).free();
        }
        functionProvider = null;
        globalCommands = null;
    }

    private static <T> T check(T t) {
        if (t == null) {
            throw new IllegalStateException("Vulkan library has not been loaded.");
        }
        return t;
    }

    public static FunctionProvider getFunctionProvider() {
        return check(functionProvider);
    }

    public static int getInstanceVersionSupported() {
        long fn = getGlobalCommands().vkEnumerateInstanceVersion;
        if (fn != 0L) {
            try (MemoryStack stack = MemoryStack.stackPush()) {
                IntBuffer version = stack.callocInt(1);
                if (VK11.vkEnumerateInstanceVersion(version) == 0) {
                    return version.get(0);
                }
            }
        }
        return VK11.VK_API_VERSION_1_0;
    }

    static GlobalCommands getGlobalCommands() {
        return check(globalCommands);
    }

    static Set<String> getEnabledExtensionSet(int apiVersion, PointerBuffer extensionNames) {
        Set<String> extensions = new HashSet<String>(16);
        int majorVersion = VK11.VK_VERSION_MAJOR(apiVersion);
        int minorVersion = VK11.VK_VERSION_MINOR(apiVersion);
        int[] apiVersions = new int[] { 4 };
        if (apiVersions.length < majorVersion) {
            printUnsupportedVersion(majorVersion, minorVersion);
        }
        int maxMajor = Math.min(majorVersion, apiVersions.length);
        for (int m = 1; m <= maxMajor; m++) {
            int maxMinor = apiVersions[m - 1];
            if (m == majorVersion) {
                if (maxMinor < minorVersion) {
                    printUnsupportedVersion(majorVersion, minorVersion);
                }
                maxMinor = Math.min(minorVersion, maxMinor);
            }
            for (int n = 0; n <= maxMinor; n++) {
                extensions.add("Vulkan" + m + n);
            }
        }
        if (extensionNames != null) {
            for (int i = extensionNames.position(); i < extensionNames.limit(); i++) {
                extensions.add(extensionNames.getStringUTF8(i));
            }
        }
        return extensions;
    }

    private static void printUnsupportedVersion(int major, int minor) {
        APIUtil.apiLog("[Vulkan] Detected unsupported Vulkan version: " + major + "." + minor);
    }

    public static native long getVulkanDriverHandle();

    static class GlobalCommands {
        final long vkGetInstanceProcAddr;
        final long vkCreateInstance;
        final long vkEnumerateInstanceExtensionProperties;
        final long vkEnumerateInstanceLayerProperties;
        final long vkEnumerateInstanceVersion;

        GlobalCommands(FunctionProvider functionProvider) {
            throw new AssertionError("Stub compiled against lwjgl-vulkan.jar");
        }
    }
}
