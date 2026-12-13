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
foreach(op GGML_AVX GGML_AVX2 GGML_AVX_VNNI GGML_AVX512 GGML_FMA GGML_F16C GGML_BMI2)
    set(${op} OFF CACHE BOOL "" FORCE)
endforeach()

# O código do Whisper é baixado pelo GitHub Actions antes de compilar.
add_subdirectory(${CMAKE_CURRENT_SOURCE_DIR}/whisper.cpp whisper_build)

add_library(editando SHARED editando.cpp)
target_link_libraries(editando whisper log)
target_link_options(editando PRIVATE "-Wl,-z,max-page-size=16384")

# ---- MP3 (LAME 3.100, LGPL) ----
# O código do LAME é baixado pelo GitHub Actions antes de compilar (pasta lame/).
# Fica numa biblioteca separada (libmp3lame.so), ligada dinamicamente, como pede a LGPL.
set(LAME_DIR ${CMAKE_CURRENT_SOURCE_DIR}/lame)
file(GLOB LAME_SRC ${LAME_DIR}/libmp3lame/*.c)
add_library(mp3lame SHARED ${LAME_SRC})
target_include_directories(mp3lame PUBLIC ${LAME_DIR}/include PRIVATE ${LAME_DIR}/libmp3lame)
target_compile_definitions(mp3lame PRIVATE STDC_HEADERS=1 HAVE_STDINT_H=1 HAVE_LIMITS_H=1 ieee754_float32_t=float)
target_compile_options(mp3lame PRIVATE -O2 -w)
target_link_libraries(mp3lame m)
target_link_options(mp3lame PRIVATE "-Wl,-z,max-page-size=16384")

add_library(editandomp3 SHARED mp3.cpp)
target_link_libraries(editandomp3 mp3lame)
target_link_options(editandomp3 PRIVATE "-Wl,-z,max-page-size=16384")
