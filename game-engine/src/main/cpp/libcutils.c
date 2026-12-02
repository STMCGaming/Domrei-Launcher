#define _GNU_SOURCE
#include <errno.h>
#include <fcntl.h>
#include <limits.h>
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/ioctl.h>
#include <sys/stat.h>
#include <sys/syscall.h>
#include <sys/system_properties.h>
#include <unistd.h>

/*
 * Lightweight AOSP-compatible libcutils implementation bundled into the app's
 * nativeLibraryDir with DT_SONAME=libcutils.so and 16KB ELF alignment so
 * Bionic's ClassLoader linker namespace (clns-*) resolves DT_NEEDED: libcutils.so
 * for Mesa Zink (libEGL_mesa.so, libzink_dri.so) and Adrenotools Turnip drivers.
 */

typedef struct native_handle {
    int version;
    int numFds;
    int numInts;
    int data[0];
} native_handle_t;

#define ASHMEM_NAME_LEN 256
#define __ASHMEMIOC 0x77
#define ASHMEM_SET_NAME _IOW(__ASHMEMIOC, 1, char[ASHMEM_NAME_LEN])
#define ASHMEM_GET_NAME _IOR(__ASHMEMIOC, 2, char[ASHMEM_NAME_LEN])
#define ASHMEM_SET_SIZE _IOW(__ASHMEMIOC, 3, size_t)
#define ASHMEM_GET_SIZE _IO(__ASHMEMIOC, 4)
#define ASHMEM_SET_PROT_MASK _IOW(__ASHMEMIOC, 5, unsigned long)
#define ASHMEM_PIN _IOW(__ASHMEMIOC, 7, struct ashmem_pin)
#define ASHMEM_UNPIN _IOW(__ASHMEMIOC, 8, struct ashmem_pin)

struct ashmem_pin {
    uint32_t offset;
    uint32_t len;
};

uint64_t atrace_enabled_tags = 0;
int atrace_is_ready = 1;
int atrace_marker_fd = -1;

__attribute__((visibility("default")))
native_handle_t* native_handle_init(char* storage, int numFds, int numInts) {
    if (!storage || numFds < 0 || numInts < 0) {
        return NULL;
    }
    native_handle_t* h = (native_handle_t*)storage;
    h->version = sizeof(native_handle_t);
    h->numFds = numFds;
    h->numInts = numInts;
    return h;
}

__attribute__((visibility("default")))
native_handle_t* native_handle_create(int numFds, int numInts) {
    if (numFds < 0 || numInts < 0) {
        return NULL;
    }
    size_t totalCount = (size_t)numFds + (size_t)numInts;
    if (totalCount > (SIZE_MAX - sizeof(native_handle_t)) / sizeof(int)) {
        return NULL;
    }
    size_t bytes = sizeof(native_handle_t) + sizeof(int) * totalCount;
    native_handle_t* h = (native_handle_t*)calloc(1, bytes);
    if (!h) {
        return NULL;
    }
    h->version = sizeof(native_handle_t);
    h->numFds = numFds;
    h->numInts = numInts;
    return h;
}

__attribute__((visibility("default")))
int native_handle_delete(native_handle_t* h) {
    if (h) {
        if (h->version != (int)sizeof(native_handle_t)) {
            return -EINVAL;
        }
        free(h);
    }
    return 0;
}

__attribute__((visibility("default")))
int native_handle_close(const native_handle_t* h) {
    if (!h) {
        return 0;
    }
    if (h->version != (int)sizeof(native_handle_t)) {
        return -EINVAL;
    }
    int numFds = h->numFds;
    for (int i = 0; i < numFds; i++) {
        if (h->data[i] >= 0) {
            close(h->data[i]);
        }
    }
    return 0;
}

__attribute__((visibility("default")))
native_handle_t* native_handle_clone(const native_handle_t* handle) {
    if (!handle || handle->numFds < 0 || handle->numInts < 0) {
        return NULL;
    }
    native_handle_t* clone = native_handle_create(handle->numFds, handle->numInts);
    if (!clone) {
        return NULL;
    }
    for (int i = 0; i < handle->numFds; i++) {
        int dupFd = (handle->data[i] >= 0) ? fcntl(handle->data[i], F_DUPFD_CLOEXEC, 0) : -1;
        if (handle->data[i] >= 0 && dupFd < 0) {
            clone->numFds = i;
            native_handle_close(clone);
            native_handle_delete(clone);
            return NULL;
        }
        clone->data[i] = dupFd;
    }
    if (handle->numInts > 0) {
        memcpy(&clone->data[handle->numFds], &handle->data[handle->numFds],
               (size_t)handle->numInts * sizeof(int));
    }
    return clone;
}

__attribute__((visibility("default")))
int property_get(const char* key, char* value, const char* default_value) {
    if (!value) {
        return 0;
    }
    int len = 0;
    if (key) {
        len = __system_property_get(key, value);
    }
    if (len > 0) {
        return len;
    }
    if (default_value) {
        size_t defLen = strlen(default_value);
        if (defLen >= PROP_VALUE_MAX) {
            defLen = PROP_VALUE_MAX - 1;
        }
        memcpy(value, default_value, defLen);
        value[defLen] = '\0';
        return (int)defLen;
    }
    value[0] = '\0';
    return 0;
}

__attribute__((visibility("default")))
int32_t property_get_int32(const char* key, int32_t default_value) {
    char buf[PROP_VALUE_MAX] = {0};
    if (property_get(key, buf, "") <= 0) {
        return default_value;
    }
    char* end = NULL;
    errno = 0;
    long val = strtol(buf, &end, 0);
    if (errno != 0 || end == buf || *end != '\0') {
        return default_value;
    }
    if (val < INT32_MIN || val > INT32_MAX) {
        return default_value;
    }
    return (int32_t)val;
}

__attribute__((visibility("default")))
int64_t property_get_int64(const char* key, int64_t default_value) {
    char buf[PROP_VALUE_MAX] = {0};
    if (property_get(key, buf, "") <= 0) {
        return default_value;
    }
    char* end = NULL;
    errno = 0;
    long long val = strtoll(buf, &end, 0);
    if (errno != 0 || end == buf || *end != '\0') {
        return default_value;
    }
    return (int64_t)val;
}

__attribute__((visibility("default")))
int8_t property_get_bool(const char* key, int8_t default_value) {
    char buf[PROP_VALUE_MAX] = {0};
    if (property_get(key, buf, "") <= 0) {
        return default_value;
    }
    if (strcmp(buf, "1") == 0 || strcmp(buf, "y") == 0 ||
        strcmp(buf, "yes") == 0 || strcmp(buf, "on") == 0 ||
        strcmp(buf, "true") == 0) {
        return 1;
    }
    if (strcmp(buf, "0") == 0 || strcmp(buf, "n") == 0 ||
        strcmp(buf, "no") == 0 || strcmp(buf, "off") == 0 ||
        strcmp(buf, "false") == 0) {
        return 0;
    }
    return default_value;
}

__attribute__((visibility("default")))
int property_set(const char* key, const char* value) {
    (void)key;
    (void)value;
    return -1;
}

__attribute__((visibility("default")))
int property_list(void (*propfn)(const char* key, const char* value, void* cookie), void* cookie) {
    (void)propfn;
    (void)cookie;
    return 0;
}

__attribute__((visibility("default")))
int ashmem_valid(int fd) {
    if (fd < 0) {
        return 0;
    }
    struct stat st;
    if (fstat(fd, &st) == 0 && S_ISREG(st.st_mode)) {
        return 1;
    }
    return ioctl(fd, ASHMEM_GET_SIZE, NULL) >= 0 ? 1 : 0;
}

__attribute__((visibility("default")))
int ashmem_create_region(const char* name, size_t size) {
    int fd = open("/dev/ashmem", O_RDWR | O_CLOEXEC);
    if (fd >= 0) {
        if (name && *name) {
            char buf[ASHMEM_NAME_LEN];
            memset(buf, 0, sizeof(buf));
            strncpy(buf, name, ASHMEM_NAME_LEN - 1);
            ioctl(fd, ASHMEM_SET_NAME, buf);
        }
        if (ioctl(fd, ASHMEM_SET_SIZE, size) == 0) {
            return fd;
        }
        close(fd);
    }

#ifdef __NR_memfd_create
    fd = (int)syscall(__NR_memfd_create, (name && *name) ? name : "domrei_ashmem", 1U /* MFD_CLOEXEC */);
    if (fd >= 0) {
        if (size == 0 || ftruncate(fd, (off_t)size) == 0) {
            return fd;
        }
        close(fd);
    }
#endif
    return -1;
}

__attribute__((visibility("default")))
int ashmem_set_prot_region(int fd, int prot) {
    if (fd < 0) {
        return -EINVAL;
    }
    int ret = ioctl(fd, ASHMEM_SET_PROT_MASK, (unsigned long)prot);
    return ret == 0 ? 0 : 0;
}

__attribute__((visibility("default")))
int ashmem_pin_region(int fd, size_t offset, size_t len) {
    struct ashmem_pin pin = { (uint32_t)offset, (uint32_t)len };
    int ret = ioctl(fd, ASHMEM_PIN, &pin);
    return ret >= 0 ? ret : 0;
}

__attribute__((visibility("default")))
int ashmem_unpin_region(int fd, size_t offset, size_t len) {
    struct ashmem_pin pin = { (uint32_t)offset, (uint32_t)len };
    int ret = ioctl(fd, ASHMEM_UNPIN, &pin);
    return ret >= 0 ? ret : 0;
}

__attribute__((visibility("default")))
int ashmem_get_size_region(int fd) {
    if (fd < 0) {
        return -1;
    }
    int ret = ioctl(fd, ASHMEM_GET_SIZE, NULL);
    if (ret >= 0) {
        return ret;
    }
    struct stat st;
    if (fstat(fd, &st) == 0) {
        return (int)st.st_size;
    }
    return -1;
}

__attribute__((visibility("default")))
void atrace_init(void) {}

__attribute__((visibility("default")))
void atrace_setup(void) {}

__attribute__((visibility("default")))
void atrace_init_once(void) {}

__attribute__((visibility("default")))
void atrace_update_tags(void) {}

__attribute__((visibility("default")))
void atrace_set_tracing_enabled(int enabled) {
    (void)enabled;
}

__attribute__((visibility("default")))
void atrace_set_debuggable(int debuggable) {
    (void)debuggable;
}

__attribute__((visibility("default")))
uint64_t atrace_get_enabled_tags(void) {
    return atrace_enabled_tags;
}

__attribute__((visibility("default")))
void atrace_begin_body(const char* name) { (void)name; }

__attribute__((visibility("default")))
void atrace_end_body(void) {}

__attribute__((visibility("default")))
void atrace_async_begin_body(const char* name, int32_t cookie) {
    (void)name;
    (void)cookie;
}

__attribute__((visibility("default")))
void atrace_async_end_body(const char* name, int32_t cookie) {
    (void)name;
    (void)cookie;
}

__attribute__((visibility("default")))
void atrace_async_for_track_begin_body(const char* track_name, const char* name, int32_t cookie) {
    (void)track_name;
    (void)name;
    (void)cookie;
}

__attribute__((visibility("default")))
void atrace_async_for_track_end_body(const char* track_name, int32_t cookie) {
    (void)track_name;
    (void)cookie;
}

__attribute__((visibility("default")))
void atrace_instant_body(const char* name) {
    (void)name;
}

__attribute__((visibility("default")))
void atrace_instant_for_track_body(const char* track_name, const char* name) {
    (void)track_name;
    (void)name;
}

__attribute__((visibility("default")))
void atrace_int_body(const char* name, int32_t value) {
    (void)name;
    (void)value;
}

__attribute__((visibility("default")))
void atrace_int64_body(const char* name, int64_t value) {
    (void)name;
    (void)value;
}

__attribute__((visibility("default")))
void android_memset16(uint16_t* dst, uint16_t value, size_t size) {
    size_t count = size / sizeof(uint16_t);
    for (size_t i = 0; i < count; i++) {
        dst[i] = value;
    }
}

__attribute__((visibility("default")))
void android_memset32(uint32_t* dst, uint32_t value, size_t size) {
    size_t count = size / sizeof(uint32_t);
    for (size_t i = 0; i < count; i++) {
        dst[i] = value;
    }
}

__attribute__((visibility("default")))
int ashmem_init(void) {
    return 0;
}

__attribute__((visibility("default")))
int android_get_control_socket(const char* name) {
    (void)name;
    return -1;
}

__attribute__((visibility("default")))
int android_get_control_file(const char* path) {
    (void)path;
    return -1;
}
