cmake_minimum_required(VERSION 3.22.1)
project(pes2021port LANGUAGES C CXX)

set(CMAKE_C_STANDARD 11)
set(CMAKE_C_STANDARD_REQUIRED ON)
set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)
set(CMAKE_CXX_EXTENSIONS OFF)

find_library(log-lib log)
find_library(android-lib android)
find_library(jnigraphics-lib jnigraphics)
find_library(vulkan-lib vulkan)
find_library(egl-lib EGL)
find_library(gles-lib GLESv3)

# Original PES PORT native diagnostics and Vulkan probing.
add_library(pesport_native SHARED native-lib.cpp)
target_link_libraries(pesport_native PRIVATE ${log-lib} ${vulkan-lib} ${egl-lib} ${gles-lib})

# PanPlay 1.2.7 native probe (JNI symbol used by dev.zenithblue.panvklauncher.Native).
add_library(panvklauncher SHARED probe.c)
target_compile_options(panvklauncher PRIVATE -w -O2 -fvisibility=default)
target_link_libraries(panvklauncher PRIVATE ${log-lib} dl)

# Winlator-derived built-in X server support (LGPL-2.1; see imported notices).
add_library(winlator SHARED
    winlator/drawable.c
    winlator/sysvshared_memory.c
    winlator/xconnector_epoll.c
)
target_compile_options(winlator PRIVATE -O2 -Wno-unused-function -Wimplicit-function-declaration)
target_link_options(winlator PRIVATE "-Wl,-z,max-page-size=16384" "-Wl,--as-needed")
target_link_libraries(winlator PRIVATE ${log-lib} ${android-lib} ${jnigraphics-lib})

add_library(VkLayer_fbread SHARED fbread_layer.c)
target_compile_options(VkLayer_fbread PRIVATE -O2 -fvisibility=hidden)
target_link_options(VkLayer_fbread PRIVATE "-Wl,-z,max-page-size=16384" "-Wl,--as-needed")
target_link_libraries(VkLayer_fbread PRIVATE ${log-lib})

add_library(padshim SHARED padshim.c)
target_compile_options(padshim PRIVATE -O2 -fvisibility=hidden)
target_link_options(padshim PRIVATE "-Wl,-z,max-page-size=16384" "-Wl,--as-needed")
target_link_libraries(padshim PRIVATE ${log-lib} dl)
