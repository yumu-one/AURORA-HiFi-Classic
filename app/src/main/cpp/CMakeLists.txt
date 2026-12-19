cmake_minimum_required(VERSION 3.22.1)
project(morwen_audio LANGUAGES CXX)

find_library(log-lib log)
find_library(android-lib android)
find_library(opensles-lib OpenSLES)

# OpenSL ES is kept as a separate API-24-compatible library. Loading it on
# Android 7 must not pull in libaaudio.so, which does not exist before API 26.
add_library(aurora_opensl_audio SHARED opensl_audio.cpp)
target_compile_features(aurora_opensl_audio PRIVATE cxx_std_17)
target_link_libraries(aurora_opensl_audio PRIVATE ${log-lib} ${android-lib} ${opensles-lib})

# AAudio is optional and is loaded only by UsbExclusiveAudio on API 26+.
add_library(aurora_usb_audio SHARED usb_audio.cpp)
if(CMAKE_ANDROID_ARCH_ABI STREQUAL "arm64-v8a")
    set(ANDROID_TRIPLE "aarch64-linux-android")
elseif(CMAKE_ANDROID_ARCH_ABI STREQUAL "armeabi-v7a")
    set(ANDROID_TRIPLE "arm-linux-androideabi")
elseif(CMAKE_ANDROID_ARCH_ABI STREQUAL "x86")
    set(ANDROID_TRIPLE "i686-linux-android")
elseif(CMAKE_ANDROID_ARCH_ABI STREQUAL "x86_64")
    set(ANDROID_TRIPLE "x86_64-linux-android")
else()
    message(FATAL_ERROR "Unsupported Android ABI: ${CMAKE_ANDROID_ARCH_ABI}")
endif()
find_library(aaudio-lib aaudio
    PATHS "${CMAKE_SYSROOT}/usr/lib/${ANDROID_TRIPLE}/26"
    NO_DEFAULT_PATH)
if(NOT aaudio-lib)
    message(FATAL_ERROR "AAudio API-26 link stub not found for ${ANDROID_TRIPLE}")
endif()
target_compile_features(aurora_usb_audio PRIVATE cxx_std_17)
target_compile_options(aurora_usb_audio PRIVATE "--target=${ANDROID_TRIPLE}26" -D__ANDROID_API__=26)
target_link_options(aurora_usb_audio PRIVATE "--target=${ANDROID_TRIPLE}26")
target_link_libraries(aurora_usb_audio PRIVATE ${aaudio-lib} ${log-lib} ${android-lib})
