cmake_minimum_required(VERSION 3.22.1)
project(tendo_speech LANGUAGES CXX)

if(ANDROID_ABI STREQUAL "arm64-v8a")
    set(rust_target aarch64-linux-android)
elseif(ANDROID_ABI STREQUAL "x86_64")
    set(rust_target x86_64-linux-android)
else()
    message(FATAL_ERROR "Unsupported speech ABI: ${ANDROID_ABI}")
endif()

# TinyASR source snapshot, C API 10. No network, host linker or cargo-ndk required.
find_program(CARGO cargo HINTS "$ENV{USERPROFILE}/.cargo/bin" "$ENV{HOME}/.cargo/bin" REQUIRED)
find_program(RUSTC rustc HINTS "$ENV{USERPROFILE}/.cargo/bin" "$ENV{HOME}/.cargo/bin" REQUIRED)
set(crate "${CMAKE_CURRENT_SOURCE_DIR}/../../../third_party/tinyasr-ded454fb883c.tar.gz")
set_property(DIRECTORY APPEND PROPERTY CMAKE_CONFIGURE_DEPENDS "${crate}")
file(SHA256 "${crate}" checksum)
if(NOT checksum STREQUAL "ac6d16dd12ce6b4f30c7e57101bb6ae89dc56762d2bc37cece752f6b70f8a346")
    message(FATAL_ERROR "Invalid TinyASR source archive")
endif()
set(source "${CMAKE_CURRENT_BINARY_DIR}/tinyasr-ded454fb883c")
file(ARCHIVE_EXTRACT INPUT "${crate}" DESTINATION "${CMAKE_CURRENT_BINARY_DIR}")

set(output "${CMAKE_CURRENT_BINARY_DIR}/cargo-ded454fb883c")
set(archive "${output}/${rust_target}/release/libtinyasr.a")
add_custom_command(
    OUTPUT "${archive}"
    COMMAND "${CMAKE_COMMAND}" -E env "RUSTC=${RUSTC}" "${CARGO}" build --lib --release --frozen --features c-api
            --target "${rust_target}" --target-dir "${output}"
    WORKING_DIRECTORY "${source}"
    DEPENDS "${crate}"
    VERBATIM
)
add_custom_target(tinyasr_build DEPENDS "${archive}")
add_library(tendo_speech SHARED speech_jni.cpp)
add_dependencies(tendo_speech tinyasr_build)
target_compile_features(tendo_speech PRIVATE cxx_std_17)
target_include_directories(tendo_speech PRIVATE "${source}/include")
# Keep the release Rust archive's debug sections out of the APK even when
# the application module does not have a matching NDK installed for stripping.
target_link_options(tendo_speech PRIVATE "-Wl,--strip-debug" "-Wl,--exclude-libs,ALL" "-Wl,-z,max-page-size=16384")
target_link_libraries(tendo_speech PRIVATE "${archive}" z log android dl m)
