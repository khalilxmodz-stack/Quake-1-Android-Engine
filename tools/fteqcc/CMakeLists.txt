cmake_minimum_required(VERSION 3.22.1)
project(fteqcc_android C)

set(FTE_ROOT "${CMAKE_CURRENT_LIST_DIR}/../../third_party/fteqw")

add_executable(fteqcc
    "${FTE_ROOT}/engine/qclib/qcctui.c"
    "${FTE_ROOT}/engine/qclib/comprout.c"
    "${FTE_ROOT}/engine/qclib/hash.c"
    "${FTE_ROOT}/engine/qclib/qcc_cmdlib.c"
    "${FTE_ROOT}/engine/qclib/qcc_pr_comp.c"
    "${FTE_ROOT}/engine/qclib/qcc_pr_lex.c"
    "${FTE_ROOT}/engine/qclib/qccmain.c"
    "${FTE_ROOT}/engine/qclib/qcd_main.c"
    "${FTE_ROOT}/engine/qclib/decomp.c"
    "${FTE_ROOT}/engine/qclib/packager.c"
)

target_include_directories(fteqcc PRIVATE
    "${FTE_ROOT}/engine"
    "${FTE_ROOT}/engine/qclib"
    "${FTE_ROOT}/engine/common"
)

# The compact Android build does not link zlib. FTEQCC can still compile
# QuakeC sources and write ordinary progs.dat files without compression.
target_compile_definitions(fteqcc PRIVATE NO_ZLIB ANDROID)

set_target_properties(fteqcc PROPERTIES
    C_STANDARD 11
    C_STANDARD_REQUIRED ON
    POSITION_INDEPENDENT_CODE ON
)
