cmake_minimum_required(VERSION 3.22.1)
project(kix_dasm_bridge C CXX)

include(FetchContent)
FetchContent_Declare(
    dasm_source
    GIT_REPOSITORY https://github.com/munsie/dasm.git
    GIT_TAG 45fa6482594af347152a97d684fd01bc0060bf1a
)
FetchContent_GetProperties(dasm_source)
if(NOT dasm_source_POPULATED)
    FetchContent_Populate(dasm_source)
endif()

set(DASM_SRC ${dasm_source_SOURCE_DIR}/src)
set_source_files_properties(${DASM_SRC}/main.c PROPERTIES COMPILE_DEFINITIONS "main=dasm_main")

add_library(dasmbridge SHARED
    ${DASM_SRC}/main.c
    ${DASM_SRC}/ops.c
    ${DASM_SRC}/globals.c
    ${DASM_SRC}/exp.c
    ${DASM_SRC}/symbols.c
    ${DASM_SRC}/mne6303.c
    ${DASM_SRC}/mne6502.c
    ${DASM_SRC}/mne68705.c
    ${DASM_SRC}/mne6811.c
    ${DASM_SRC}/mnef8.c
    dasm_jni.c
)
target_include_directories(dasmbridge PRIVATE ${DASM_SRC})
target_compile_options(dasmbridge PRIVATE -Wno-format-security)
target_link_libraries(dasmbridge log)

add_library(stella_frontend SHARED stella_jni.cpp)
target_include_directories(stella_frontend PRIVATE ${CMAKE_CURRENT_SOURCE_DIR})
target_compile_features(stella_frontend PRIVATE cxx_std_17)
target_link_libraries(stella_frontend dl log)
