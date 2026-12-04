cmake_minimum_required(VERSION 3.22.1)
project("konamiku" C)

# ── ShadowHook (Prefab, from com.bytedance.android:shadowhook) ────────────
find_package(shadowhook REQUIRED CONFIG)

# ── libpmm.so ────────────────────────────────────────────────────────────
add_library(pmm SHARED bridge.c elf_lookup.c)

target_link_libraries(pmm
        shadowhook::shadowhook
        log
)
