#define _GNU_SOURCE
#include <android/dlext.h>
#include <android/log.h>
#include <dlfcn.h>
#include <elf.h>
#include <errno.h>
#include <link.h>
#include <pthread.h>
#include <stdbool.h>
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/mman.h>
#include <unistd.h>

#define LOG_TAG "DomreiVulkanHook"

#ifndef ANDROID_NAMESPACE_TYPE_REGULAR
#define ANDROID_NAMESPACE_TYPE_REGULAR 0ULL
#endif
#ifndef ANDROID_NAMESPACE_TYPE_ISOLATED
#define ANDROID_NAMESPACE_TYPE_ISOLATED 1ULL
#endif
#ifndef ANDROID_NAMESPACE_TYPE_SHARED
#define ANDROID_NAMESPACE_TYPE_SHARED 2ULL
#endif

struct android_namespace_t;

typedef struct android_namespace_t* (*loader_create_namespace_fn)(
    const char* name,
    const char* ld_library_path,
    const char* default_library_path,
    uint64_t type,
    const char* permitted_when_isolated_path,
    struct android_namespace_t* parent_namespace,
    const void* caller_addr
);

typedef bool (*loader_link_namespaces_fn)(
    struct android_namespace_t* namespace_from,
    struct android_namespace_t* namespace_to,
    const char* shared_libs_sonames
);

typedef void* (*loader_dlopen_ext_fn)(
    const char* filename,
    int flags,
    const android_dlextinfo* extinfo,
    const void* caller_addr
);

typedef void* (*fn_android_load_sphal_library)(const char* name, int flag);
typedef void* (*fn_dlopen)(const char* filename, int flag);
typedef void* (*fn_android_dlopen_ext)(const char* filename, int flag, const android_dlextinfo* extinfo);
typedef int (*fn_hw_get_module)(const char* id, const void** module);
typedef int (*fn_vkEnumerateInstanceExtensionProperties)(const char* layerName, uint32_t* count, void* props);

static pthread_mutex_t g_hook_mutex = PTHREAD_MUTEX_INITIALIZER;
static char g_custom_driver_path[1024] = {0};
static char g_custom_driver_dir[1024] = {0};
static volatile int g_hook_triggered = 0;
static volatile int g_custom_driver_loaded = 0;

static fn_android_load_sphal_library g_real_sphal = NULL;
static fn_dlopen g_real_dlopen = NULL;
static fn_android_dlopen_ext g_real_android_dlopen_ext = NULL;
static fn_hw_get_module g_real_hw_get_module = NULL;
static loader_dlopen_ext_fn g_loader_dlopen_ext = NULL;
static const void* g_libvulkan_caller_addr = NULL;
static char g_last_hook_error[512] = {0};

static void patch_module_by_name(const char* moduleBasename);

static void write_err(char* buf, size_t size, const char* msg) {
    if (!buf || size == 0) {
        return;
    }
    if (!msg) {
        buf[0] = '\0';
        return;
    }
    snprintf(buf, size, "%s", msg);
}

static bool ends_with(const char* str, const char* suffix) {
    if (!str || !suffix) {
        return false;
    }
    size_t strLen = strlen(str);
    size_t sufLen = strlen(suffix);
    if (strLen < sufLen) {
        return false;
    }
    return strcmp(str + (strLen - sufLen), suffix) == 0;
}

static bool is_system_vulkan_hal_name(const char* name) {
    if (!name || !*name) {
        return false;
    }
    if (strstr(name, "libvulkan.so") != NULL) {
        return false;
    }
    return strstr(name, "vulkan.") != NULL || strstr(name, "libvulkan_") != NULL;
}

static void* open_custom_driver_library(void) {
    if (g_custom_driver_path[0] == '\0') {
        return NULL;
    }
    void* handle = dlopen(g_custom_driver_path, RTLD_NOW | RTLD_LOCAL);
    if (handle != NULL) {
        g_hook_triggered = 1;
        g_custom_driver_loaded = 1;
        __android_log_print(ANDROID_LOG_INFO, LOG_TAG, "Redirected Vulkan HAL -> %s", g_custom_driver_path);
    } else {
        const char* err = dlerror();
        snprintf(g_last_hook_error, sizeof(g_last_hook_error), "dlopen(%s): %s",
                 g_custom_driver_path, err ? err : "unknown");
        __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, "%s", g_last_hook_error);
    }
    return handle;
}

static void* hook_android_load_sphal_library(const char* name, int flag) {
    if (is_system_vulkan_hal_name(name)) {
        void* h = open_custom_driver_library();
        if (h != NULL) {
            return h;
        }
    }
    if (g_real_sphal != NULL) {
        return g_real_sphal(name, flag);
    }
    return NULL;
}

static void* hook_dlopen(const char* filename, int flag) {
    if (is_system_vulkan_hal_name(filename)) {
        void* h = open_custom_driver_library();
        if (h != NULL) {
            return h;
        }
    }
    void* result = NULL;
    if (g_loader_dlopen_ext != NULL && g_libvulkan_caller_addr != NULL) {
        result = g_loader_dlopen_ext(filename, flag, NULL, g_libvulkan_caller_addr);
    } else if (g_real_dlopen != NULL) {
        result = g_real_dlopen(filename, flag);
    } else {
        result = dlopen(filename, flag);
    }
    if (result != NULL && filename != NULL && strstr(filename, "libmivk.so") != NULL) {
        patch_module_by_name("libmivk.so");
    }
    return result;
}

static void* hook_android_dlopen_ext(const char* filename, int flag, const android_dlextinfo* extinfo) {
    if (is_system_vulkan_hal_name(filename)) {
        void* h = open_custom_driver_library();
        if (h != NULL) {
            return h;
        }
    }
    void* result = NULL;
    if (g_loader_dlopen_ext != NULL && g_libvulkan_caller_addr != NULL) {
        result = g_loader_dlopen_ext(filename, flag, extinfo, g_libvulkan_caller_addr);
    } else if (g_real_android_dlopen_ext != NULL) {
        result = g_real_android_dlopen_ext(filename, flag, extinfo);
    } else {
        result = android_dlopen_ext(filename, flag, extinfo);
    }
    if (result != NULL && filename != NULL && strstr(filename, "libmivk.so") != NULL) {
        patch_module_by_name("libmivk.so");
    }
    return result;
}

static int hook_hw_get_module(const char* id, const void** module) {
    if (id != NULL && strcmp(id, "vulkan") == 0 && module != NULL) {
        void* h = open_custom_driver_library();
        if (h != NULL) {
            const void* hmi = dlsym(h, "HMI");
            if (hmi != NULL) {
                *module = hmi;
                return 0;
            }
        }
    }
    if (g_real_hw_get_module != NULL) {
        return g_real_hw_get_module(id, module);
    }
    return -ENOENT;
}

static uintptr_t resolve_dyn_addr(const struct dl_phdr_info* info, uintptr_t rawPtr) {
    if (rawPtr == 0) {
        return 0;
    }
    for (ElfW(Half) i = 0; i < info->dlpi_phnum; i++) {
        if (info->dlpi_phdr[i].p_type != PT_LOAD) {
            continue;
        }
        uintptr_t start = info->dlpi_addr + info->dlpi_phdr[i].p_vaddr;
        uintptr_t end = start + info->dlpi_phdr[i].p_memsz;
        if (rawPtr >= start && rawPtr < end) {
            return rawPtr;
        }
        uintptr_t relocated = info->dlpi_addr + rawPtr;
        if (relocated >= start && relocated < end) {
            return relocated;
        }
    }
    return info->dlpi_addr + rawPtr;
}

static uint32_t elf_gnu_hash(const char* name) {
    uint32_t h = 5381U;
    for (const unsigned char* s = (const unsigned char*)name; *s != '\0'; s++) {
        h = (h << 5) + h + *s;
    }
    return h;
}

typedef struct {
    loader_create_namespace_fn create_namespace;
    loader_link_namespaces_fn link_namespaces;
    loader_dlopen_ext_fn dlopen_ext;
    bool found;
} LoaderSymbols;

static void* lookup_elf_symbol(
    const struct dl_phdr_info* info,
    const ElfW(Sym)* symtab,
    const char* strtab,
    const uint32_t* elfHash,
    const uint32_t* gnuHash,
    const char* name
) {
    if (!symtab || !strtab || !name) {
        return NULL;
    }
    if (gnuHash != NULL) {
        uint32_t nbuckets = gnuHash[0];
        uint32_t symoffset = gnuHash[1];
        uint32_t bloomSize = gnuHash[2];
        const ElfW(Addr)* bloom = (const ElfW(Addr)*)(gnuHash + 4);
        const uint32_t* buckets = (const uint32_t*)(bloom + bloomSize);
        const uint32_t* chains = buckets + nbuckets;
        if (nbuckets > 0) {
            uint32_t h = elf_gnu_hash(name);
            uint32_t idx = buckets[h % nbuckets];
            if (idx >= symoffset) {
                while (1) {
                    const char* symName = strtab + symtab[idx].st_name;
                    uint32_t chainVal = chains[idx - symoffset];
                    if ((h | 1U) == (chainVal | 1U) && strcmp(symName, name) == 0) {
                        if (symtab[idx].st_value != 0) {
                            return (void*)(info->dlpi_addr + symtab[idx].st_value);
                        }
                        break;
                    }
                    if ((chainVal & 1U) != 0U) {
                        break;
                    }
                    idx++;
                }
            }
        }
    }
    if (elfHash != NULL) {
        uint32_t nchain = elfHash[1];
        for (uint32_t i = 0; i < nchain; i++) {
            const char* symName = strtab + symtab[i].st_name;
            if (strcmp(symName, name) == 0 && symtab[i].st_value != 0) {
                return (void*)(info->dlpi_addr + symtab[i].st_value);
            }
        }
    }
    return NULL;
}

static int find_loader_phdr_cb(struct dl_phdr_info* info, size_t size, void* data) {
    (void)size;
    LoaderSymbols* out = (LoaderSymbols*)data;
    if (!info->dlpi_name || (!ends_with(info->dlpi_name, "/ld-android.so") &&
                             strcmp(info->dlpi_name, "ld-android.so") != 0 &&
                             !ends_with(info->dlpi_name, "/linker64") &&
                             !ends_with(info->dlpi_name, "/linker"))) {
        return 0;
    }

    const ElfW(Dyn)* dyn = NULL;
    for (ElfW(Half) i = 0; i < info->dlpi_phnum; i++) {
        if (info->dlpi_phdr[i].p_type == PT_DYNAMIC) {
            dyn = (const ElfW(Dyn)*)(info->dlpi_addr + info->dlpi_phdr[i].p_vaddr);
            break;
        }
    }
    if (!dyn) {
        return 0;
    }

    uintptr_t symtabRaw = 0, strtabRaw = 0, hashRaw = 0, gnuHashRaw = 0;
    for (; dyn->d_tag != DT_NULL; dyn++) {
        switch (dyn->d_tag) {
            case DT_SYMTAB: symtabRaw = (uintptr_t)dyn->d_un.d_ptr; break;
            case DT_STRTAB: strtabRaw = (uintptr_t)dyn->d_un.d_ptr; break;
            case DT_HASH: hashRaw = (uintptr_t)dyn->d_un.d_ptr; break;
            case DT_GNU_HASH: gnuHashRaw = (uintptr_t)dyn->d_un.d_ptr; break;
            default: break;
        }
    }

    const ElfW(Sym)* symtab = (const ElfW(Sym)*)resolve_dyn_addr(info, symtabRaw);
    const char* strtab = (const char*)resolve_dyn_addr(info, strtabRaw);
    const uint32_t* elfHash = (const uint32_t*)resolve_dyn_addr(info, hashRaw);
    const uint32_t* gnuHash = (const uint32_t*)resolve_dyn_addr(info, gnuHashRaw);

    out->create_namespace = (loader_create_namespace_fn)lookup_elf_symbol(
        info, symtab, strtab, elfHash, gnuHash, "__loader_android_create_namespace");
    out->link_namespaces = (loader_link_namespaces_fn)lookup_elf_symbol(
        info, symtab, strtab, elfHash, gnuHash, "__loader_android_link_namespaces");
    out->dlopen_ext = (loader_dlopen_ext_fn)lookup_elf_symbol(
        info, symtab, strtab, elfHash, gnuHash, "__loader_android_dlopen_ext");
    out->found = (out->create_namespace != NULL && out->link_namespaces != NULL && out->dlopen_ext != NULL);
    return out->found ? 1 : 0;
}

typedef struct {
    uintptr_t targetSymAddr;
    const char* targetNameSuffix;
    int patchedCount;
} GotPatchState;

static bool patch_got_slot(void** slot, void* replacement, void** savedReal) {
    if (!slot) {
        return false;
    }
    long pageSize = sysconf(_SC_PAGESIZE);
    if (pageSize <= 0) {
        pageSize = 4096;
    }
    uintptr_t addr = (uintptr_t)slot;
    uintptr_t pageStart = addr & ~((uintptr_t)pageSize - 1U);
    if (mprotect((void*)pageStart, (size_t)pageSize, PROT_READ | PROT_WRITE) != 0) {
        return false;
    }
    if (savedReal && *savedReal == NULL && *slot != replacement) {
        *savedReal = *slot;
    }
    *slot = replacement;
    mprotect((void*)pageStart, (size_t)pageSize, PROT_READ);
    __builtin___clear_cache((char*)slot, (char*)slot + sizeof(void*));
    return true;
}

static bool match_and_patch_symbol(const char* symName, void** slot, GotPatchState* state) {
    if (!symName || !slot) {
        return false;
    }
    if (strcmp(symName, "android_load_sphal_library") == 0) {
        if (patch_got_slot(slot, (void*)hook_android_load_sphal_library, (void**)&g_real_sphal)) {
            state->patchedCount++;
            return true;
        }
    } else if (strcmp(symName, "android_dlopen_ext") == 0) {
        if (patch_got_slot(slot, (void*)hook_android_dlopen_ext, (void**)&g_real_android_dlopen_ext)) {
            state->patchedCount++;
            return true;
        }
    } else if (strcmp(symName, "dlopen") == 0) {
        if (patch_got_slot(slot, (void*)hook_dlopen, (void**)&g_real_dlopen)) {
            state->patchedCount++;
            return true;
        }
    } else if (strcmp(symName, "hw_get_module") == 0) {
        if (patch_got_slot(slot, (void*)hook_hw_get_module, (void**)&g_real_hw_get_module)) {
            state->patchedCount++;
            return true;
        }
    }
    return false;
}

static int patch_target_phdr_cb(struct dl_phdr_info* info, size_t size, void* data) {
    (void)size;
    GotPatchState* state = (GotPatchState*)data;
    bool containsSym = false;
    const ElfW(Dyn)* dyn = NULL;

    for (ElfW(Half) i = 0; i < info->dlpi_phnum; i++) {
        if (info->dlpi_phdr[i].p_type == PT_LOAD) {
            uintptr_t start = info->dlpi_addr + info->dlpi_phdr[i].p_vaddr;
            uintptr_t end = start + info->dlpi_phdr[i].p_memsz;
            if (state->targetSymAddr != 0 && state->targetSymAddr >= start && state->targetSymAddr < end) {
                containsSym = true;
            }
        } else if (info->dlpi_phdr[i].p_type == PT_DYNAMIC) {
            dyn = (const ElfW(Dyn)*)(info->dlpi_addr + info->dlpi_phdr[i].p_vaddr);
        }
    }
    if (!containsSym && state->targetNameSuffix != NULL && info->dlpi_name != NULL &&
        ends_with(info->dlpi_name, state->targetNameSuffix)) {
        containsSym = true;
    }

    if (!containsSym || !dyn) {
        return 0;
    }

    uintptr_t symtabRaw = 0, strtabRaw = 0;
    uintptr_t jmprelRaw = 0, relaRaw = 0, relRaw = 0;
    size_t pltrelSz = 0, relaSz = 0, relSz = 0;
    ElfW(Sword) pltrelType = DT_RELA;

    for (; dyn->d_tag != DT_NULL; dyn++) {
        switch (dyn->d_tag) {
            case DT_SYMTAB: symtabRaw = (uintptr_t)dyn->d_un.d_ptr; break;
            case DT_STRTAB: strtabRaw = (uintptr_t)dyn->d_un.d_ptr; break;
            case DT_JMPREL: jmprelRaw = (uintptr_t)dyn->d_un.d_ptr; break;
            case DT_PLTRELSZ: pltrelSz = (size_t)dyn->d_un.d_val; break;
            case DT_PLTREL: pltrelType = (ElfW(Sword))dyn->d_un.d_val; break;
            case DT_RELA: relaRaw = (uintptr_t)dyn->d_un.d_ptr; break;
            case DT_RELASZ: relaSz = (size_t)dyn->d_un.d_val; break;
            case DT_REL: relRaw = (uintptr_t)dyn->d_un.d_ptr; break;
            case DT_RELSZ: relSz = (size_t)dyn->d_un.d_val; break;
            default: break;
        }
    }

    const ElfW(Sym)* symtab = (const ElfW(Sym)*)resolve_dyn_addr(info, symtabRaw);
    const char* strtab = (const char*)resolve_dyn_addr(info, strtabRaw);
    if (!symtab || !strtab) {
        return 1;
    }

    if (jmprelRaw != 0 && pltrelSz > 0) {
        uintptr_t jmprelAddr = resolve_dyn_addr(info, jmprelRaw);
        if (pltrelType == DT_RELA) {
            const ElfW(Rela)* relas = (const ElfW(Rela)*)jmprelAddr;
            size_t count = pltrelSz / sizeof(ElfW(Rela));
            for (size_t i = 0; i < count; i++) {
#if defined(__LP64__)
                size_t symIdx = (size_t)ELF64_R_SYM(relas[i].r_info);
#else
                size_t symIdx = (size_t)ELF32_R_SYM(relas[i].r_info);
#endif
                const char* symName = strtab + symtab[symIdx].st_name;
                void** slot = (void**)(info->dlpi_addr + relas[i].r_offset);
                match_and_patch_symbol(symName, slot, state);
            }
        } else {
            const ElfW(Rel)* rels = (const ElfW(Rel)*)jmprelAddr;
            size_t count = pltrelSz / sizeof(ElfW(Rel));
            for (size_t i = 0; i < count; i++) {
#if defined(__LP64__)
                size_t symIdx = (size_t)ELF64_R_SYM(rels[i].r_info);
#else
                size_t symIdx = (size_t)ELF32_R_SYM(rels[i].r_info);
#endif
                const char* symName = strtab + symtab[symIdx].st_name;
                void** slot = (void**)(info->dlpi_addr + rels[i].r_offset);
                match_and_patch_symbol(symName, slot, state);
            }
        }
    }

    if (relaRaw != 0 && relaSz > 0) {
        const ElfW(Rela)* relas = (const ElfW(Rela)*)resolve_dyn_addr(info, relaRaw);
        size_t count = relaSz / sizeof(ElfW(Rela));
        for (size_t i = 0; i < count; i++) {
#if defined(__LP64__)
            size_t symIdx = (size_t)ELF64_R_SYM(relas[i].r_info);
#else
            size_t symIdx = (size_t)ELF32_R_SYM(relas[i].r_info);
#endif
            if (symIdx == 0) continue;
            const char* symName = strtab + symtab[symIdx].st_name;
            void** slot = (void**)(info->dlpi_addr + relas[i].r_offset);
            match_and_patch_symbol(symName, slot, state);
        }
    }

    if (relRaw != 0 && relSz > 0) {
        const ElfW(Rel)* rels = (const ElfW(Rel)*)resolve_dyn_addr(info, relRaw);
        size_t count = relSz / sizeof(ElfW(Rel));
        for (size_t i = 0; i < count; i++) {
#if defined(__LP64__)
            size_t symIdx = (size_t)ELF64_R_SYM(rels[i].r_info);
#else
            size_t symIdx = (size_t)ELF32_R_SYM(rels[i].r_info);
#endif
            if (symIdx == 0) continue;
            const char* symName = strtab + symtab[symIdx].st_name;
            void** slot = (void**)(info->dlpi_addr + rels[i].r_offset);
            match_and_patch_symbol(symName, slot, state);
        }
    }

    return 1;
}

static void patch_module_by_name(const char* moduleBasename) {
    GotPatchState state;
    state.targetSymAddr = 0;
    state.targetNameSuffix = moduleBasename;
    state.patchedCount = 0;
    dl_iterate_phdr(patch_target_phdr_cb, &state);
}

__attribute__((visibility("default")))
void* domrei_open_custom_vulkan(
    const char* driverPath,
    const char* driverDir,
    char* errorBuf,
    size_t errorBufSize
) {
    pthread_mutex_lock(&g_hook_mutex);
    write_err(errorBuf, errorBufSize, "");

    if (!driverPath || !*driverPath) {
        write_err(errorBuf, errorBufSize, "Empty custom Vulkan driver path");
        pthread_mutex_unlock(&g_hook_mutex);
        return NULL;
    }

    snprintf(g_custom_driver_path, sizeof(g_custom_driver_path), "%s", driverPath);
    if (driverDir && *driverDir) {
        snprintf(g_custom_driver_dir, sizeof(g_custom_driver_dir), "%s", driverDir);
    } else {
        g_custom_driver_dir[0] = '\0';
    }
    g_hook_triggered = 0;
    g_custom_driver_loaded = 0;
    g_last_hook_error[0] = '\0';

#if defined(__LP64__)
    const char* libVulkanPath = "/system/lib64/libvulkan.so";
    const char* sysLibPaths = "/system/lib64:/system_ext/lib64:/vendor/lib64:/vendor/lib64/hw";
#else
    const char* libVulkanPath = "/system/lib/libvulkan.so";
    const char* sysLibPaths = "/system/lib:/system_ext/lib:/vendor/lib:/vendor/lib/hw";
#endif

    void* vkHandle = NULL;
    bool isolatedLoaded = false;
    LoaderSymbols loader = {0};
    dl_iterate_phdr(find_loader_phdr_cb, &loader);

    if (loader.found) {
        const void* systemCallerAddr = dlsym(RTLD_DEFAULT, "malloc");
        if (systemCallerAddr == NULL) {
            systemCallerAddr = (const void*)loader.dlopen_ext;
        }
        uint64_t nsTypes[2] = { ANDROID_NAMESPACE_TYPE_ISOLATED, ANDROID_NAMESPACE_TYPE_REGULAR };
        for (int attempt = 0; attempt < 2 && vkHandle == NULL; attempt++) {
            char nsName[32];
            snprintf(nsName, sizeof(nsName), "domrei_vk_%d", attempt);
            struct android_namespace_t* ns = loader.create_namespace(
                nsName,
                g_custom_driver_dir[0] ? g_custom_driver_dir : NULL,
                sysLibPaths,
                nsTypes[attempt],
                "/system:/system_ext:/vendor:/odm:/apex:/data",
                NULL,
                systemCallerAddr
            );
            if (ns != NULL) {
                loader.link_namespaces(
                    ns,
                    NULL,
                    "libc.so:libm.so:libdl.so:liblog.so:libnativewindow.so:libandroid.so:"
                    "libsync.so:libc++.so:libz.so:libvndksupport.so:libgraphicsenv.so:"
                    "libhardware.so:libbacktrace.so:libutils.so:libcutils.so:libbase.so:"
                    "libbinder_ndk.so:libhidlbase.so:libunwindstack.so:liblzma.so:"
                    "libion.so:libdmabufheap.so:libgralloctypes.so:libui.so:libgui.so:"
                    "libbinder.so:libmivk.so"
                );
                android_dlextinfo extinfo;
                memset(&extinfo, 0, sizeof(extinfo));
                extinfo.flags = ANDROID_DLEXT_USE_NAMESPACE;
                extinfo.library_namespace = ns;
                vkHandle = loader.dlopen_ext(libVulkanPath, RTLD_NOW | RTLD_LOCAL, &extinfo, systemCallerAddr);
                if (vkHandle != NULL) {
                    isolatedLoaded = true;
                } else {
                    const char* err = dlerror();
                    snprintf(g_last_hook_error, sizeof(g_last_hook_error),
                             "ns[%d] dlopen_ext failed: %s", attempt, err ? err : "unknown");
                    __android_log_print(ANDROID_LOG_WARN, LOG_TAG, "%s", g_last_hook_error);
                }
            }
        }
    } else {
        snprintf(g_last_hook_error, sizeof(g_last_hook_error), "ld-android symbols not found");
    }

    if (vkHandle == NULL) {
        vkHandle = dlopen("libvulkan.so", RTLD_NOW | RTLD_LOCAL);
    }
    if (vkHandle == NULL) {
        write_err(errorBuf, errorBufSize, dlerror());
        pthread_mutex_unlock(&g_hook_mutex);
        return NULL;
    }

    void* gipa = dlsym(vkHandle, "vkGetInstanceProcAddr");
    if (gipa == NULL) {
        write_err(errorBuf, errorBufSize, "vkGetInstanceProcAddr missing in libvulkan.so");
        pthread_mutex_unlock(&g_hook_mutex);
        return NULL;
    }

    g_loader_dlopen_ext = loader.found ? loader.dlopen_ext : NULL;
    g_libvulkan_caller_addr = gipa;

    GotPatchState patchState;
    patchState.targetSymAddr = (uintptr_t)gipa;
    patchState.targetNameSuffix = NULL;
    patchState.patchedCount = 0;
    dl_iterate_phdr(patch_target_phdr_cb, &patchState);
    patch_module_by_name("libmivk.so");

    if (patchState.patchedCount == 0) {
        write_err(errorBuf, errorBufSize, "No Vulkan HAL loader imports patched in libvulkan.so");
    }

    fn_vkEnumerateInstanceExtensionProperties enumExt =
        (fn_vkEnumerateInstanceExtensionProperties)dlsym(vkHandle, "vkEnumerateInstanceExtensionProperties");
    if (enumExt != NULL) {
        uint32_t extCount = 0;
        enumExt(NULL, &extCount, NULL);
    }

    if (!g_custom_driver_loaded && g_last_hook_error[0] != '\0') {
        write_err(errorBuf, errorBufSize, g_last_hook_error);
    } else if (g_custom_driver_loaded) {
        char infoBuf[128];
        snprintf(infoBuf, sizeof(infoBuf), "isolated=%d, patched=%d", isolatedLoaded ? 1 : 0, patchState.patchedCount);
        write_err(errorBuf, errorBufSize, infoBuf);
    }

    pthread_mutex_unlock(&g_hook_mutex);
    return vkHandle;
}

__attribute__((visibility("default")))
int domrei_was_custom_vulkan_bound(void) {
    return g_custom_driver_loaded;
}
