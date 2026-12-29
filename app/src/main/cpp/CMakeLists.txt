cmake_minimum_required(VERSION 3.22.1)
project(slime_engine LANGUAGES CXX)

add_library(slime_engine SHARED
    slime_engine.cpp
)

target_compile_features(slime_engine PRIVATE cxx_std_20)
target_compile_options(slime_engine PRIVATE
    -Wall
    -Wextra
    -Werror
)

find_library(android_log log)
target_link_libraries(slime_engine PRIVATE ${android_log})
