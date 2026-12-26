cmake_minimum_required(VERSION 3.22.1)

project("voidhooks")

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_FLAGS "${CMAKE_CXX_FLAGS} -fvisibility=hidden -O2")
set(CMAKE_C_FLAGS "${CMAKE_C_FLAGS} -fvisibility=hidden -O2")

add_library(voidhooks SHARED
    native_scanner.cpp
    pattern_matcher.cpp
    memory_scanner.cpp
    hook.cpp
    vpn_hide.cpp
)

target_link_libraries(voidhooks
    android
    log
    dl
)

set_target_properties(voidhooks PROPERTIES
    LINK_FLAGS "-Wl,--exclude-libs,ALL"
)
