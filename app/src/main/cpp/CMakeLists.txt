cmake_minimum_required(VERSION 3.31.6)
project(sakuai LANGUAGES C CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

# One CPU backend per ARM feature level; the best one for the phone is picked at run time,
# so phones without dotprod do not crash and phones with it get the speed.
set(BUILD_SHARED_LIBS ON)
set(GGML_BACKEND_DL ON)
set(GGML_CPU_ALL_VARIANTS ON)
set(GGML_NATIVE OFF)
set(GGML_LLAMAFILE OFF)
set(GGML_OPENMP ON)
set(GGML_CPU_KLEIDIAI OFF) # ON would download extra sources at configure time

set(LLAMA_BUILD_COMMON ON) # chat templates
set(LLAMA_BUILD_APP OFF)
set(LLAMA_BUILD_TESTS OFF)
set(LLAMA_BUILD_TOOLS OFF)
set(LLAMA_BUILD_EXAMPLES OFF)
set(LLAMA_BUILD_SERVER OFF)
set(LLAMA_OPENSSL OFF)
set(LLAMA_BUILD_MTMD ON) # the "describe this photo" feature; just the library, no CLI/server
set(MTMD_VIDEO OFF CACHE BOOL "" FORCE) # video needs an ffmpeg binary, which a phone does not have

add_subdirectory(llama.cpp build-llama)

add_library(sakuai SHARED llm_bridge.cpp)
target_link_libraries(sakuai llama llama-common mtmd log)
