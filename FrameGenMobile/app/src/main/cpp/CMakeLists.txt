cmake_minimum_required(VERSION 3.22.1)
project(framegen_vulkan_probe LANGUAGES CXX)

add_library(vulkan_probe SHARED vulkan_probe.cpp)
find_library(vulkan-lib vulkan)
target_link_libraries(vulkan_probe ${vulkan-lib})
target_compile_features(vulkan_probe PRIVATE cxx_std_17)

set(NCNN_PACKAGE_DIR "${CMAKE_CURRENT_SOURCE_DIR}/ncnn/${ANDROID_ABI}/lib/cmake/ncnn")
if(NOT EXISTS "${NCNN_PACKAGE_DIR}/ncnnConfig.cmake")
    message(FATAL_ERROR "ncnn Android Vulkan package missing at ${NCNN_PACKAGE_DIR}")
endif()
find_package(ncnn CONFIG REQUIRED PATHS "${NCNN_PACKAGE_DIR}" NO_DEFAULT_PATH)

add_library(ncnn_probe SHARED ncnn_probe.cpp)
target_compile_features(ncnn_probe PRIVATE cxx_std_17)
target_link_libraries(ncnn_probe PRIVATE ncnn)
