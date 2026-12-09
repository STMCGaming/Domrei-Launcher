package com.domrei.gameengine.runtime

import com.domrei.gameengine.MinecraftLaunchSpec
import com.sun.jna.JNIEnv
import com.sun.jna.Library
import com.sun.jna.Native
import com.sun.jna.NativeLibrary
import com.sun.jna.Pointer
import java.io.File
import java.io.IOException

/**
 * Clean-room in-process OpenJDK launcher using JNA (`dlopen` + `JLI_Launch`).
 *
 * On Android 10+ (`targetSdk >= 29`), SELinux blocks `execve()` (`ProcessBuilder`) on binaries
 * inside `/data/data/<pkg>/files/` with `errno=13 (Permission denied)`.
 * Loading `libjli.so` and `libjvm.so` via `dlopen(..., RTLD_GLOBAL)` and invoking `JLI_Launch`
 * executes OpenJDK via `mmap(PROT_EXEC)`, which is permitted on all Android versions (8 through 15+).
 */
object DomreiJliRunner {

    private interface PosixLibC : Library {
        fun setenv(name: String, value: String, overwrite: Int): Int
        fun unsetenv(name: String): Int
        fun chdir(path: String): Int
        fun dup2(oldfd: Int, newfd: Int): Int
        fun open(path: String, flags: Int, mode: Int): Int
        fun close(fd: Int): Int
        fun mallopt(param: Int, value: Int): Int
    }

    private interface PosixLibDl : Library {
        fun dlopen(filename: String?, flags: Int): Pointer?
        fun dlerror(): String?
    }

    private interface AndroidNativeWindowLib : Library {
        fun ANativeWindow_fromSurface(env: JNIEnv, surface: Any): Pointer?
        fun ANativeWindow_release(window: Pointer)
        fun ANativeWindow_getWidth(window: Pointer): Int
        fun ANativeWindow_getHeight(window: Pointer): Int
    }

    private interface DomreiVulkanHookLib : Library {
        fun domrei_open_custom_vulkan(
            driverPath: String,
            driverDir: String,
            errorBuf: ByteArray,
            errorBufSize: Int
        ): Pointer?

        fun domrei_was_custom_vulkan_bound(): Int
    }

    // POSIX open() flags on Linux/Android (O_WRONLY | O_CREAT | O_APPEND)
    private const val O_WRONLY = 1
    private const val O_CREAT = 64
    private const val O_APPEND = 1024

    // Android Bionic <malloc.h> tuning constants:
    // - M_DECAY_TIME (-100) = 1: avoid synchronous 0ms page purge / mmap fault storms on frame/chunk free
    // - M_THREAD_DISABLE_MEM_INIT (-103) = 1: skip per-thread Scudo zero-fill overhead
    // - M_CACHE_COUNT_MAX (-200) / M_CACHE_SIZE_MAX (-201): keep up to 16MB staging buffers cached
    // - M_TSDS_COUNT_MAX (-202): increase thread-specific Scudo caches across game worker threads
    // - M_BIONIC_ZERO_INIT (-203) = 0: disable process-wide malloc zero-fill
    // - M_BIONIC_SET_HEAP_TAGGING_LEVEL (-204) = 0: disable ARM64 TBI heap tagging for HotSpot
    private const val M_DECAY_TIME = -100
    private const val M_THREAD_DISABLE_MEM_INIT = -103
    private const val M_CACHE_COUNT_MAX = -200
    private const val M_CACHE_SIZE_MAX = -201
    private const val M_TSDS_COUNT_MAX = -202
    private const val M_BIONIC_ZERO_INIT = -203
    private const val M_BIONIC_SET_HEAP_TAGGING_LEVEL = -204
    private const val M_HEAP_TAGGING_LEVEL_NONE = 0

    // Bionic dlfcn.h flags:
    // On 64-bit Android (__LP64__): RTLD_LAZY = 1, RTLD_NOW = 2, RTLD_GLOBAL = 0x00100 (256)
    // On 32-bit Android (__ILP32__): RTLD_LAZY = 1, RTLD_NOW = 0, RTLD_GLOBAL = 0x00002 (2)
    private val RTLD_LAZY = 0x00001
    private val RTLD_GLOBAL: Int
        get() = if (Native.POINTER_SIZE == 8) 0x00100 else 0x00002

    private val PRELOAD_ORDER = listOf(
        "libjli.so",
        "libjvm.so",
        "libverify.so",
        "libjava.so",
        "libzip.so",
        "libnet.so",
        "libnio.so",
        "libtinyiconv.so",
        "libjimage.so",
        "libawt.so",
        "libawt_headless.so",
        "libfreetype.so",
        "libfontmanager.so",
        "liblcms.so",
        "libjavajpeg.so",
        "libinstrument.so",
        "libmanagement.so",
        "libmanagement_ext.so",
        "libprefs.so"
    )

    /**
     * Marks all `.so` and binary files in `dir` as read+execute and non-writable (`0555`),
     * satisfying Android 14+ (`targetSdk >= 34`) Dynamic Code Loading security checks while
     * skipping redundant `chmod` syscalls for files that already match `r-x` / read-only.
     */
    fun enforceReadOnlyExecutablePermissions(dir: File) {
        if (!dir.exists()) return
        dir.walkTopDown().forEach { file ->
            if (file.isFile &&
                (file.name.endsWith(".so") || file.name.contains(".so.") || file.parentFile?.name == "bin") &&
                (!file.canRead() || !file.canExecute() || file.canWrite())
            ) {
                file.setReadable(true, false)
                file.setExecutable(true, false)
                file.setWritable(false, false)
            }
        }
    }

    /**
     * Scopes read-only executable enforcement to JRE binary/library directories (`bin`, `lib`, `jre`)
     * so launches skip walking unrelated JRE documentation/module/data trees.
     */
    fun ensureRuntimeReadOnlyExecutablePermissions(execHomeDir: File) {
        if (!execHomeDir.exists()) return
        val targets = listOf("bin", "lib", "jre/bin", "jre/lib")
            .map { File(execHomeDir, it) }
            .filter { it.exists() }
        if (targets.isEmpty()) {
            enforceReadOnlyExecutablePermissions(execHomeDir)
        } else {
            targets.forEach { enforceReadOnlyExecutablePermissions(it) }
        }
    }

    /**
     * Restores write permissions on `dir` before deleting or reinstalling a runtime/renderer.
     */
    fun restoreWritablePermissions(dir: File) {
        if (!dir.exists()) return
        dir.walkTopDown().forEach { file ->
            file.setWritable(true, true)
        }
    }

    /**
     * Obtains the native `ANativeWindow*` pointer from an `android.view.Surface` in the current process.
     */
    fun acquireNativeWindowPointer(surface: Any): Long {
        return runCatching {
            val androidLib = Native.load(
                "android",
                AndroidNativeWindowLib::class.java,
                mapOf(Library.OPTION_ALLOW_OBJECTS to java.lang.Boolean.TRUE)
            )
            val ptr = androidLib.ANativeWindow_fromSurface(JNIEnv.CURRENT, surface)
            if (ptr != null) Pointer.nativeValue(ptr) else 0L
        }.getOrDefault(0L)
    }

    /**
     * Releases a previously acquired `ANativeWindow*` pointer.
     */
    fun releaseNativeWindowPointer(nativeWindowPtr: Long) {
        if (nativeWindowPtr == 0L) return
        runCatching {
            val androidLib = Native.load("android", AndroidNativeWindowLib::class.java)
            androidLib.ANativeWindow_release(Pointer(nativeWindowPtr))
        }
    }

    /**
     * Loads a core shared runtime library (`libc++_shared.so`, `libcutils.so`) with `RTLD_GLOBAL`
     * from the APK native library directory or fallback search dirs so subsequent `dlopen` calls
     * resolve `DT_NEEDED` dependencies inside Bionic's ClassLoader namespace (`clns-*`).
     */
    private fun preloadCoreLibrary(
        libdl: PosixLibDl,
        soFileName: String,
        systemLoadName: String,
        fallbackDirs: List<File>,
        nativeLibraryDir: File?,
        flags: Int,
        onDiagnosticLog: (String) -> Unit
    ): Boolean {
        var handle = libdl.dlopen(soFileName, flags)
        if (handle == null) {
            val candidate = buildList {
                nativeLibraryDir?.let { add(File(it, soFileName)) }
                fallbackDirs.forEach { add(File(it, soFileName)) }
            }.firstOrNull { it.isFile }
            if (candidate != null) {
                handle = libdl.dlopen(candidate.absolutePath, flags)
            }
        }
        if (handle == null) {
            runCatching { System.loadLibrary(systemLoadName) }
                .onSuccess { handle = libdl.dlopen(soFileName, flags) }
        }
        if (handle != null) {
            onDiagnosticLog("[DomreiJLI] Preloaded $soFileName via RTLD_GLOBAL")
            return true
        }
        onDiagnosticLog("[DomreiJLI] Note: dlopen($soFileName) -> ${libdl.dlerror()}")
        return false
    }

    internal fun resolveCustomVulkanDriverFile(spec: MinecraftLaunchSpec): File? {
        if (spec.useSystemVulkanDriver) return null
        return spec.vulkanDriverLibPath
            ?.takeIf { it.isNotBlank() }
            ?.let(::File)
            ?.takeIf { it.isFile }
    }

    internal fun shouldPreloadAuxiliaryLib(
        file: File,
        skipBundledVulkanPreload: Boolean,
        alreadyPreloadedPaths: Set<String>,
        excludedFile: File? = null
    ): Boolean {
        if (!file.isFile) return false
        if (!file.name.endsWith(".so")) return false
        if (excludedFile != null && file == excludedFile) return false
        if (skipBundledVulkanPreload && file.name.startsWith("libvulkan_")) return false
        if (file.absolutePath in alreadyPreloadedPaths) return false
        return true
    }

    private fun bindCustomVulkanLoader(
        customVulkanLib: File,
        nativeLibraryDir: File?,
        libc: PosixLibC,
        onDiagnosticLog: (String) -> Unit
    ) {
        val hookLib = runCatching {
            val bundledHook = nativeLibraryDir?.let { File(it, "libdomrei_vulkan_hook.so") }?.takeIf { it.isFile }
            if (bundledHook != null) {
                Native.load(bundledHook.absolutePath, DomreiVulkanHookLib::class.java)
            } else {
                Native.load("domrei_vulkan_hook", DomreiVulkanHookLib::class.java)
            }
        }.getOrElse { err ->
            onDiagnosticLog("[DomreiJLI] Custom Vulkan hook load note: ${err.message}")
            return
        }

        val errBuf = ByteArray(512)
        val vkHandle = runCatching {
            hookLib.domrei_open_custom_vulkan(
                driverPath = customVulkanLib.absolutePath,
                driverDir = customVulkanLib.parentFile?.absolutePath ?: "",
                errorBuf = errBuf,
                errorBufSize = errBuf.size
            )
        }.getOrElse { err ->
            onDiagnosticLog("[DomreiJLI] Custom Vulkan bind error: ${err.message}")
            null
        }

        val errMsg = errBuf.takeWhile { it != 0.toByte() }.toByteArray().toString(Charsets.UTF_8).trim()
        if (vkHandle != null && Pointer.nativeValue(vkHandle) != 0L) {
            val addrHex = "0x${java.lang.Long.toHexString(Pointer.nativeValue(vkHandle))}"
            libc.setenv("VULKAN_PTR", addrHex, 1)
            val boundHal = runCatching { hookLib.domrei_was_custom_vulkan_bound() != 0 }.getOrDefault(false)
            onDiagnosticLog(
                "[DomreiJLI] Bound custom Vulkan loader $addrHex (halBound=$boundHal) -> ${customVulkanLib.name}" +
                    if (errMsg.isNotEmpty()) " [$errMsg]" else ""
            )
        } else {
            onDiagnosticLog(
                "[DomreiJLI] Custom Vulkan hook note: ${errMsg.ifEmpty { "returned null handle" }}"
            )
        }
    }

    /**
     * Redirects native stdout (fd 1) and stderr (fd 2) to `logFile`, sets process environment
     * variables and working directory, preloads OpenJDK + renderer `.so` files with `RTLD_GLOBAL`,
     * and invokes `JLI_Launch` in `libjli.so`.
     */
    fun launchInCurrentProcess(
        spec: MinecraftLaunchSpec,
        logFile: File,
        nativeWindowPtr: Long = 0L,
        nativeLibraryDir: File? = null,
        onDiagnosticLog: (String) -> Unit = {}
    ): Int {
        val libc = Native.load("c", PosixLibC::class.java)
        val libdl = Native.load("dl", PosixLibDl::class.java)

        logFile.parentFile?.mkdirs()
        val logFd = libc.open(logFile.absolutePath, O_WRONLY or O_CREAT or O_APPEND, 420 /* 0644 */)
        if (logFd >= 0) {
            libc.dup2(logFd, 1)
            libc.dup2(logFd, 2)
            if (logFd > 2) {
                libc.close(logFd)
            }
        }

        // Tune Android Bionic Scudo allocator for low-jitter native LWJGL/GL4ES/Mesa throughput
        // and disable ARM64 TBI pointer tagging before OpenJDK HotSpot initializes.
        runCatching { libc.mallopt(M_BIONIC_SET_HEAP_TAGGING_LEVEL, M_HEAP_TAGGING_LEVEL_NONE) }
        runCatching { libc.mallopt(M_DECAY_TIME, 1) }
        runCatching { libc.mallopt(M_BIONIC_ZERO_INIT, 0) }
        runCatching { libc.mallopt(M_THREAD_DISABLE_MEM_INIT, 1) }
        runCatching { libc.mallopt(M_CACHE_COUNT_MAX, 256) }
        runCatching { libc.mallopt(M_CACHE_SIZE_MAX, 16 * 1024 * 1024) }
        runCatching { libc.mallopt(M_TSDS_COUNT_MAX, 16) }

        // Enforce Android 14/15 DCL read-only permissions on runtime, renderer, dlopen & native .so files
        ensureRuntimeReadOnlyExecutablePermissions(spec.runtime.execHomeDir)
        enforceReadOnlyExecutablePermissions(spec.renderer.nativeLibDir)
        if (spec.renderer.lwjglNativesDir != spec.renderer.nativeLibDir) {
            enforceReadOnlyExecutablePermissions(spec.renderer.lwjglNativesDir)
        }
        enforceReadOnlyExecutablePermissions(spec.nativesDir)
        val customVulkanLib = resolveCustomVulkanDriverFile(spec)
        customVulkanLib?.parentFile?.let { enforceReadOnlyExecutablePermissions(it) }
        val skipBundledVulkanPreload = spec.useSystemVulkanDriver || customVulkanLib != null
        spec.renderer.dlopenLibPaths.forEach { libPath ->
            val file = File(libPath)
            if (file.isFile) {
                file.setReadable(true, false)
                file.setExecutable(true, false)
                file.setWritable(false, false)
            }
        }

        // Apply environment variables & working directory.
        // IMPORTANT: Do NOT set LD_LIBRARY_PATH when invoking JLI_Launch in-process!
        // OpenJDK's CreateExecutionEnvironment (java_md_solinux.c) checks getenv("LD_LIBRARY_PATH");
        // if LD_LIBRARY_PATH is set and does not match its internal jvmpath prefix, libjli.so attempts
        // to re-execve("/data/user/0/.../bin/java"), which Android SELinux blocks with EACCES (Permission denied).
        // When LD_LIBRARY_PATH is unset (NULL), CreateExecutionEnvironment skips execve and calls LoadJavaVM directly.
        spec.environment.forEach { (key, value) ->
            if (key != "LD_LIBRARY_PATH") {
                libc.setenv(key, value, 1)
            }
        }
        libc.unsetenv("LD_LIBRARY_PATH")
        if (spec.useSystemVulkanDriver || customVulkanLib == null) {
            libc.unsetenv("VULKAN_PTR")
        }
        libc.setenv("_JAVA_VERSION_SET", "1", 1)
        if (nativeWindowPtr != 0L) {
            libc.setenv("DOMREI_NATIVE_WINDOW", nativeWindowPtr.toString(), 1)
        }
        libc.chdir(spec.gameDir.absolutePath)

        // Preload NDK C++ runtime & AOSP core libs (with DT_SONAME in clns-*) before OpenJDK,
        // Mesa Zink (libEGL_mesa.so / libzink_dri.so), and custom Turnip Vulkan drivers.
        val flags = RTLD_LAZY or RTLD_GLOBAL
        val preloadedCoreNames = mutableSetOf<String>()
        preloadCoreLibrary(
            libdl = libdl,
            soFileName = "libc++_shared.so",
            systemLoadName = "c++_shared",
            fallbackDirs = spec.runtime.libraryDirs,
            nativeLibraryDir = nativeLibraryDir,
            flags = flags,
            onDiagnosticLog = onDiagnosticLog
        )
        listOf("libcutils.so" to "cutils", "libhardware.so" to "hardware", "libdomrei_vulkan_hook.so" to "domrei_vulkan_hook").forEach { (soName, shortName) ->
            if (preloadCoreLibrary(
                    libdl = libdl,
                    soFileName = soName,
                    systemLoadName = shortName,
                    fallbackDirs = listOf(spec.renderer.nativeLibDir, spec.renderer.lwjglNativesDir, spec.nativesDir),
                    nativeLibraryDir = nativeLibraryDir,
                    flags = flags,
                    onDiagnosticLog = onDiagnosticLog
                )
            ) {
                preloadedCoreNames += soName
            }
        }

        val alreadyPreloadedPaths = mutableSetOf<String>()

        // Preload OpenJDK shared libraries in dependency order with RTLD_GLOBAL
        for (libName in PRELOAD_ORDER) {
            val candidate = spec.runtime.libraryDirs
                .map { File(it, libName) }
                .firstOrNull { it.isFile }
            if (candidate != null) {
                val canonical = runCatching { candidate.canonicalPath }.getOrElse { candidate.absolutePath }
                if (canonical !in alreadyPreloadedPaths) {
                    val handle = libdl.dlopen(candidate.absolutePath, flags)
                    if (handle != null) {
                        alreadyPreloadedPaths += canonical
                    } else {
                        onDiagnosticLog("[DomreiJLI] Note: dlopen(${candidate.name}) -> ${libdl.dlerror()}")
                    }
                }
            }
        }

        // Preload remaining unique .so libraries in the JRE library directories
        spec.runtime.libraryDirs.forEach { dir ->
            dir.listFiles()?.sortedBy { it.name }?.forEach { file ->
                if (file.isFile && file.name.endsWith(".so")) {
                    val canonical = runCatching { file.canonicalPath }.getOrElse { file.absolutePath }
                    if (canonical !in alreadyPreloadedPaths) {
                        if (libdl.dlopen(file.absolutePath, flags) != null) {
                            alreadyPreloadedPaths += canonical
                        }
                    }
                }
            }
        }

        // Preload explicitly declared dependency libraries (plugins, Kopper Zink, VirGL) in exact order
        spec.renderer.dlopenLibPaths.forEach { rawLibPath ->
            val candidate = resolveDlopenCandidate(
                rawLibPath = rawLibPath,
                searchDirs = listOf(spec.renderer.nativeLibDir, spec.renderer.lwjglNativesDir, spec.nativesDir)
            )
            val targetToLoad = candidate?.absolutePath ?: rawLibPath
            val targetFile = File(targetToLoad)
            if (targetFile.name in preloadedCoreNames) {
                alreadyPreloadedPaths += targetToLoad
                return@forEach
            }
            val depHandle = libdl.dlopen(targetToLoad, flags)
            if (depHandle != null) {
                alreadyPreloadedPaths += targetToLoad
                onDiagnosticLog("[DomreiJLI] Preloaded dependency ${targetFile.name} via RTLD_GLOBAL")
            } else {
                onDiagnosticLog("[DomreiJLI] Dependency dlopen note ($targetToLoad): ${libdl.dlerror()}")
            }
        }

        // Preload & bind custom Vulkan driver (after core libs & renderer dependencies)
        if (customVulkanLib != null) {
            val driverDir = customVulkanLib.parentFile
            driverDir?.listFiles()
                ?.sortedBy { it.name }
                ?.forEach { file ->
                    if (file.isFile &&
                        (file.name.endsWith(".so") || file.name.contains(".so.")) &&
                        file != customVulkanLib &&
                        file.name !in preloadedCoreNames
                    ) {
                        libdl.dlopen(file.absolutePath, flags)
                        alreadyPreloadedPaths += file.absolutePath
                    }
                }
            val vkHandle = libdl.dlopen(customVulkanLib.absolutePath, flags)
            if (vkHandle != null) {
                alreadyPreloadedPaths += customVulkanLib.absolutePath
                onDiagnosticLog("[DomreiJLI] Preloaded custom Vulkan driver ${customVulkanLib.name} via RTLD_GLOBAL")
            } else {
                onDiagnosticLog("[DomreiJLI] Custom Vulkan driver dlopen note: ${libdl.dlerror()}")
            }
            bindCustomVulkanLoader(
                customVulkanLib = customVulkanLib,
                nativeLibraryDir = nativeLibraryDir,
                libc = libc,
                onDiagnosticLog = onDiagnosticLog
            )
        }

        // Preload active renderer library and auxiliary natives
        if (spec.renderer.nativeLibFile.isFile && spec.renderer.nativeLibFile.absolutePath !in alreadyPreloadedPaths) {
            val rendererHandle = libdl.dlopen(spec.renderer.nativeLibFile.absolutePath, flags)
            if (rendererHandle != null) {
                alreadyPreloadedPaths += spec.renderer.nativeLibFile.absolutePath
                onDiagnosticLog("[DomreiJLI] Loaded renderer ${spec.renderer.nativeLibFile.name} via RTLD_GLOBAL")
            } else {
                onDiagnosticLog("[DomreiJLI] Renderer dlopen note: ${libdl.dlerror()}")
            }
        }
        if (spec.renderer.lwjglNativesDir != spec.renderer.nativeLibDir) {
            spec.renderer.lwjglNativesDir.listFiles()
                ?.sortedBy { it.name }
                ?.forEach { file ->
                    if (shouldPreloadAuxiliaryLib(file, skipBundledVulkanPreload, alreadyPreloadedPaths)) {
                        libdl.dlopen(file.absolutePath, flags)
                    }
                }
        }
        spec.renderer.nativeLibDir.listFiles()
            ?.sortedBy { it.name }
            ?.forEach { file ->
                if (shouldPreloadAuxiliaryLib(file, skipBundledVulkanPreload, alreadyPreloadedPaths, spec.renderer.nativeLibFile)) {
                    libdl.dlopen(file.absolutePath, flags)
                }
            }
        spec.nativesDir.listFiles()?.forEach { file ->
            if (shouldPreloadAuxiliaryLib(file, skipBundledVulkanPreload, alreadyPreloadedPaths)) {
                libdl.dlopen(file.absolutePath, flags)
            }
        }

        val libJliFile = spec.runtime.libJliSo
            ?: spec.runtime.libraryDirs.map { File(it, "libjli.so") }.firstOrNull { it.isFile }
            ?: throw IOException("libjli.so not found in ${spec.runtime.execHomeDir.absolutePath}")

        val commandArgs = if (nativeWindowPtr != 0L) {
            buildList {
                add(spec.commandLine.first())
                add("-Ddomrei.egl.nativeWindow=$nativeWindowPtr")
                addAll(spec.commandLine.drop(1))
            }
        } else {
            spec.commandLine
        }
        val argsArray = commandArgs.toTypedArray()
        onDiagnosticLog("[DomreiJLI] Invoking JLI_Launch with ${argsArray.size} args from ${libJliFile.absolutePath}")

        val jliLibrary = NativeLibrary.getInstance(libJliFile.absolutePath)
        val jliLaunchFn = jliLibrary.getFunction("JLI_Launch")

        val fullVersion = if (spec.runtime.version.major == 8) "1.8.0_442" else "${spec.runtime.version.major}.0.0-internal"
        val dotVersion = if (spec.runtime.version.major == 8) "1.8" else "${spec.runtime.version.major}.0"

        return jliLaunchFn.invokeInt(
            arrayOf(
                argsArray.size,
                argsArray,
                0,
                null,
                0,
                null,
                fullVersion,
                dotVersion,
                "java",
                "openjdk",
                0.toByte(),
                1.toByte(),
                0.toByte(),
                0
            )
        )
    }

    private fun resolveDlopenCandidate(rawLibPath: String, searchDirs: List<File>): File? {
        if (rawLibPath.isBlank()) return null
        val direct = File(rawLibPath)
        if (direct.isFile) return direct
        val libName = direct.name
        return searchDirs.map { File(it, libName) }.firstOrNull { it.isFile }
    }
}
