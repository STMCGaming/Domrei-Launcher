cmake_minimum_required(VERSION 3.22.1)
project(domrei_native LANGUAGES C)

# HyperOS 3 / Android 15+ 16KB ELF segment alignment and ARM64 BTI/PAC compatibility
set(DOMREI_COMMON_LINK_FLAGS "-Wl,-z,max-page-size=16384")
if(CMAKE_ANDROID_ARCH_ABI STREQUAL "arm64-v8a")
    add_compile_options(-mbranch-protection=standard)
endif()

add_library(cutils SHARED
    libcutils.c
)
set_target_properties(cutils PROPERTIES
    OUTPUT_NAME "cutils"
    NO_SONAME OFF
    LINK_FLAGS "${DOMREI_COMMON_LINK_FLAGS} -Wl,-soname,libcutils.so"
)
target_link_libraries(cutils
    log
)

add_library(hardware SHARED
    libhardware.c
)
set_target_properties(hardware PROPERTIES
    OUTPUT_NAME "hardware"
    NO_SONAME OFF
    LINK_FLAGS "${DOMREI_COMMON_LINK_FLAGS} -Wl,-soname,libhardware.so"
)
target_link_libraries(hardware
    dl
)

add_library(domrei_vulkan_hook SHARED
    domrei_vulkan_hook.c
)
set_target_properties(domrei_vulkan_hook PROPERTIES
    OUTPUT_NAME "domrei_vulkan_hook"
    LINK_FLAGS "${DOMREI_COMMON_LINK_FLAGS} -Wl,-soname,libdomrei_vulkan_hook.so"
)
target_link_libraries(domrei_vulkan_hook
    dl
    log
)
