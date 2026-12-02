#include <dlfcn.h>
#include <errno.h>
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>

/*
 * Lightweight AOSP-compatible libhardware stub bundled with DT_SONAME=libhardware.so
 * and 16KB ELF alignment so Bionic's ClassLoader namespace (clns-*) satisfies
 * DT_NEEDED: libhardware.so for Adrenotools Turnip Vulkan HAL drivers (vulkan.ad07xx.so).
 */

typedef struct hw_module_t {
    uint32_t tag;
    uint16_t module_api_version;
    uint16_t hal_api_version;
    const char* id;
    const char* name;
    const char* author;
    void* methods;
    void* dso;
    uint32_t reserved[32 - 7];
} hw_module_t;

__attribute__((visibility("default")))
int hw_get_module_by_class(const char* class_id, const char* inst, const hw_module_t** module) {
    (void)class_id;
    (void)inst;
    if (module) {
        *module = NULL;
    }
    return -ENOENT;
}

__attribute__((visibility("default")))
int hw_get_module(const char* id, const hw_module_t** module) {
    return hw_get_module_by_class(id, NULL, module);
}
