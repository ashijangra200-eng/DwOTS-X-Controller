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
set(ncnn_DIR "${NCNN_PACKAGE_DIR}")
find_package(ncnn CONFIG REQUIRED)

add_library(ncnn_probe SHARED ncnn_probe.cpp)
target_compile_features(ncnn_probe PRIVATE cxx_std_17)
target_link_libraries(ncnn_probe PRIVATE ncnn)

# RIFE ncnn Vulkan v4 engine, ported from nihui/rife-ncnn-vulkan.
set(RIFE_SRC_DIR "${CMAKE_CURRENT_SOURCE_DIR}/rife")
set(RIFE_SHADER_DIR "${CMAKE_CURRENT_BINARY_DIR}/rife-shaders")
file(MAKE_DIRECTORY "${RIFE_SHADER_DIR}")

function(rife_add_shader shader_name)
    set(shader_src "${RIFE_SRC_DIR}/${shader_name}.comp")
    set(shader_header "${RIFE_SHADER_DIR}/${shader_name}.comp.hex.h")
    add_custom_command(
        OUTPUT "${shader_header}"
        COMMAND ${CMAKE_COMMAND}
            -DSHADER_SRC="${shader_src}"
            -DSHADER_COMP_HEADER="${shader_header}"
            -P "${RIFE_SRC_DIR}/generate_shader_comp_header.cmake"
        DEPENDS "${shader_src}" "${RIFE_SRC_DIR}/generate_shader_comp_header.cmake"
        VERBATIM
    )
    set(RIFE_SHADER_HEADERS ${RIFE_SHADER_HEADERS} "${shader_header}" PARENT_SCOPE)
endfunction()

set(RIFE_SHADERS
    rife_preproc rife_postproc rife_preproc_tta rife_postproc_tta
    rife_flow_tta_avg rife_v2_flow_tta_avg rife_v4_flow_tta_avg
    rife_flow_tta_temporal_avg rife_v2_flow_tta_temporal_avg
    rife_v4_flow_tta_temporal_avg rife_out_tta_temporal_avg
    rife_v4_timestep rife_v4_timestep_tta warp warp_pack4 warp_pack8
)
foreach(shader IN LISTS RIFE_SHADERS)
    rife_add_shader(${shader})
endforeach()
add_custom_target(rife_shaders DEPENDS ${RIFE_SHADER_HEADERS})

add_library(rife_engine SHARED
    rife_jni.cpp
    rife/rife.cpp
    rife/warp.cpp
    ${RIFE_SHADER_HEADERS}
)
add_dependencies(rife_engine rife_shaders)
target_include_directories(rife_engine PRIVATE
    "${RIFE_SRC_DIR}"
    "${RIFE_SHADER_DIR}"
)
target_compile_features(rife_engine PRIVATE cxx_std_17)
target_compile_definitions(rife_engine PRIVATE NCNN_VULKAN=1)
find_library(android-lib android)
find_library(jnigraphics-lib jnigraphics)
target_link_libraries(rife_engine PRIVATE ncnn ${vulkan-lib} ${android-lib} ${jnigraphics-lib})
