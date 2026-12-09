cmake_minimum_required(VERSION 3.22.1)
project(editando)

set(CMAKE_BUILD_TYPE Release)
set(BUILD_SHARED_LIBS OFF CACHE BOOL "" FORCE)
set(GGML_NATIVE OFF CACHE BOOL "" FORCE)
set(GGML_OPENMP OFF CACHE BOOL "" FORCE)
set(WHISPER_BUILD_TESTS OFF CACHE BOOL "" FORCE)
set(WHISPER_BUILD_EXAMPLES OFF CACHE BOOL "" FORCE)
set(WHISPER_BUILD_SERVER OFF CACHE BOOL "" FORCE)

# Sem instruções especiais de processador: funciona em qualquer aparelho e emulador.

# O código do Whisper é baixado pelo GitHub Actions antes de compilar.
add_subdirectory(${CMAKE_CURRENT_SOURCE_DIR}/whisper.cpp whisper_build)

add_library(editando SHARED editando.cpp)
target_link_libraries(editando whisper log)
target_link_options(editando PRIVATE "-Wl,-z,max-page-size=16384")
