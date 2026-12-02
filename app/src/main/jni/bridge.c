#include <jni.h>
#include <stdatomic.h>
#include <stddef.h>
#include <stdint.h>
#include <stdio.h>
#include <string.h>
#include <android/log.h>
#include <shadowhook.h>

#define TAG     "KonamikU_pmm"

/*
 * Mirrors KonamikuLog's levels: 0 none, 1 error, 2 warning, 3 info,
 * 4 debug, 5 verbose. INFO/WARN below are the only levels bridge.c uses.
 */
static atomic_int g_log_level = 0;
#define SHOULD_LOG(level) (atomic_load(&g_log_level) >= (level))
#define LOGI(...) do { if (SHOULD_LOG(3)) \
    __android_log_print(ANDROID_LOG_INFO, TAG, __VA_ARGS__); } while (0)
#define LOGW(...) do { if (SHOULD_LOG(2)) \
    __android_log_print(ANDROID_LOG_WARN, TAG, __VA_ARGS__); } while (0)

/* Target PMm: 00 F1 00 00 00 01 43 00 (KONAMI reader compatible). */
static const uint8_t TARGET_PMM[8] = {
    0x00, 0xF1, 0x00, 0x00, 0x00, 0x01, 0x43, 0x00
};

/* Android 14+ keeps the NCI stack in libnfc_nci_jni.so; older releases used
 * libnfc-nci.so. ShadowHook registers by library + symbol name, so it can be
 * installed before the target library is mapped (SHADOWHOOK_ERRNO_PENDING)
 * and the callback fires once the library is loaded. */
#define TARGET_SYMBOL "_Z23nfa_dm_check_set_confighPhb"
static const char *const TARGET_LIBS[] = {
    "libnfc_nci_jni.so",
    "libnfc-nci.so",
};

/*
 * Real signature:
 *   int nfa_dm_check_set_config(uint8_t tlv_len, uint8_t *tlv, int flags)
 *
 * tlv_len is the TOTAL length of the TLV buffer (uint8_t, so <= 255), flags
 * is an option word, not a length. patch_pmm_in_buffer() only touches full
 * 8-byte windows that fit inside the buffer.
 */
typedef int (*nfa_dm_check_set_config_t)(uint8_t tlv_len, uint8_t *tlv, int flags);
/* Written by ShadowHook on the dl_init thread, read by the NCI thread. */
static void *g_orig_func = NULL;

/*
 * Hook state, returned to Kotlin as an int. Values are mirrored in
 * KonamikuModule.PmmState. WAITING_NCI is temporary; NO_SYMBOL / HOOK_FAILED
 * are not.
 */
#define PMM_STATE_NOT_ATTEMPTED 0
#define PMM_STATE_INSTALLED     1
#define PMM_STATE_WAITING_NCI   2
#define PMM_STATE_NO_SYMBOL     3
#define PMM_STATE_HOOK_FAILED   4

static atomic_int g_hook_state = PMM_STATE_NOT_ATTEMPTED;
static void *g_hook_stub = NULL;          /* guarded by __atomic CAS */
static atomic_int g_hook_lib_index = 0;

/*
 * Runtime enable flag. ShadowHook can unhook(), but rewriting the function's
 * instructions while com.android.nfc may be executing them is needlessly
 * risky; toggling the setting only skips the patch and forwards the TLV.
 */
static atomic_int g_pmm_enabled = 1;
static atomic_flag g_snapshot_lock = ATOMIC_FLAG_INIT;
static char g_last_pmm_snapshot[96] = {0};

static void record_pmm_snapshot(const uint8_t *orig, int len, int patched) {
    if (orig == NULL) return;
    while (atomic_flag_test_and_set_explicit(&g_snapshot_lock, memory_order_acquire)) {
        /* short spin on 96-byte copy */
    }
    if (patched) {
        snprintf(
            g_last_pmm_snapshot, sizeof(g_last_pmm_snapshot),
            "len=%d %02X%02X%02X%02X%02X%02X%02X%02X -> 00F1000000014300",
            len, orig[0], orig[1], orig[2], orig[3], orig[4], orig[5], orig[6], orig[7]
        );
    } else {
        snprintf(
            g_last_pmm_snapshot, sizeof(g_last_pmm_snapshot),
            "len=%d %02X%02X%02X%02X%02X%02X%02X%02X (bypass)",
            len, orig[0], orig[1], orig[2], orig[3], orig[4], orig[5], orig[6], orig[7]
        );
    }
    atomic_flag_clear_explicit(&g_snapshot_lock, memory_order_release);
}

static const char *state_name(int state) {
    switch (state) {
        case PMM_STATE_INSTALLED:   return "INSTALLED";
        case PMM_STATE_WAITING_NCI: return "WAITING_NCI";
        case PMM_STATE_NO_SYMBOL:   return "NO_SYMBOL";
        case PMM_STATE_HOOK_FAILED: return "HOOK_FAILED";
        default:                    return "NOT_ATTEMPTED";
    }
}

#define PMM_LEN 8

static void patch_pmm_in_buffer(uint8_t *buf, int len, int apply_patch) {
    if (buf == NULL || len < PMM_LEN) {
        return;
    }

    for (int i = 0; i + PMM_LEN <= len; ++i) {
        if (buf[i] == 0x51 && i + 1 < len && buf[i + 1] == 0x08 &&
            i + 2 + PMM_LEN <= len) {
            record_pmm_snapshot(buf + i + 2, len, apply_patch);
            if (apply_patch) {
                LOGI("PMm patch [51 08] at offset %d (len=%d)", i, len);
                memcpy(buf + i + 2, TARGET_PMM, PMM_LEN);
            }
            i += 2 + PMM_LEN - 1;
            continue;
        }

        if (buf[i]     == 0xFF && buf[i + 1] == 0xFF &&
            buf[i + 2] == 0xFF && buf[i + 3] == 0xFF &&
            buf[i + 4] == 0xFF && buf[i + 5] == 0xFF &&
            buf[i + 6] == 0xFF && buf[i + 7] == 0xFF) {
            record_pmm_snapshot(buf + i, len, apply_patch);
            if (apply_patch) {
                LOGI("PMm patch [FF*8] at offset %d (len=%d)", i, len);
                memcpy(buf + i, TARGET_PMM, PMM_LEN);
            }
            i += PMM_LEN - 1;
        }
    }
}

static int hooked_nfa_dm_check_set_config(uint8_t tlv_len, uint8_t *tlv, int flags) {
    int enabled = atomic_load(&g_pmm_enabled);
    patch_pmm_in_buffer(tlv, (int) tlv_len, enabled);

    void *orig = __atomic_load_n(&g_orig_func, __ATOMIC_ACQUIRE);
    if (orig == NULL) {
        return 0;
    }
    return ((nfa_dm_check_set_config_t) orig)(tlv_len, tlv, flags);
}

/* Called by ShadowHook when the deferred hook actually goes live (or fails). */
static void pmm_hooked_callback(int error_number, const char *lib_name,
                                const char *sym_name, void *sym_addr,
                                void *new_addr, void *orig_addr, void *arg) {
    (void) new_addr;
    (void) arg;
    if (error_number == SHADOWHOOK_ERRNO_OK) {
        /*
         * orig_addr is the void** storage passed to the hook call, not the
         * original function address itself. ShadowHook has already written the
         * real address through it; do not assign this pointer to g_orig_func.
         */
        atomic_store(&g_hook_state, PMM_STATE_INSTALLED);
        __android_log_print(ANDROID_LOG_INFO, TAG, "hook live via %s @ %p (%s), orig=%p",
                            lib_name, sym_addr, sym_name,
                            __atomic_load_n(&g_orig_func, __ATOMIC_ACQUIRE));
    } else if (error_number == SHADOWHOOK_ERRNO_PENDING) {
        atomic_store(&g_hook_state, PMM_STATE_WAITING_NCI);
        __android_log_print(ANDROID_LOG_INFO, TAG, "hook pending for %s (%s)", lib_name, sym_name);
    } else {
        atomic_store(&g_hook_state, PMM_STATE_HOOK_FAILED);
        __android_log_print(ANDROID_LOG_WARN, TAG, "hook failed: %d - %s",
                            error_number, shadowhook_to_errmsg(error_number));
    }
}

/**
 * Register the PMm hook. Explicit UNIQUE mode avoids depending on whichever
 * mode another module happened to initialize ShadowHook with. A failed or
 * corrupted task clears g_hook_stub so the next call can try the other NCI
 * library instead of being stuck on a dead stub forever.
 */
static int try_install_hook(void) {
    int state = atomic_load(&g_hook_state);
    if (state == PMM_STATE_INSTALLED) return state;
    if (g_hook_stub != NULL && state != PMM_STATE_HOOK_FAILED) return state;

    const int lib_count = (int) (sizeof(TARGET_LIBS) / sizeof(TARGET_LIBS[0]));
    if (state == PMM_STATE_HOOK_FAILED) {
        int next = atomic_load(&g_hook_lib_index) + 1;
        if (next >= lib_count) return state;
        atomic_store(&g_hook_lib_index, next);
        __atomic_store_n(&g_hook_stub, NULL, __ATOMIC_RELEASE);
        atomic_store(&g_hook_state, PMM_STATE_NOT_ATTEMPTED);
    }

    /* CAS guard: concurrent callers must not register the same symbol twice. */
    void *expected = NULL;
    if (!__atomic_compare_exchange_n(&g_hook_stub, &expected, (void *) 1, 0,
                                     __ATOMIC_ACQ_REL, __ATOMIC_RELAXED)) {
        return atomic_load(&g_hook_state);
    }

    int idx = atomic_load(&g_hook_lib_index);
    const char *lib = TARGET_LIBS[idx];
    void *stub = shadowhook_hook_sym_name_callback_2(
            lib, TARGET_SYMBOL,
            (void *) hooked_nfa_dm_check_set_config,
            (void **) &g_orig_func,
            SHADOWHOOK_HOOK_WITH_UNIQUE_MODE,
            pmm_hooked_callback, NULL);
    int err = shadowhook_get_errno();

    if (stub != NULL) {
        __atomic_store_n(&g_hook_stub, stub, __ATOMIC_RELEASE);
        int cb_state = atomic_load(&g_hook_state);
        if (cb_state != PMM_STATE_INSTALLED && cb_state != PMM_STATE_WAITING_NCI) {
            state = (err == SHADOWHOOK_ERRNO_PENDING)
                    ? PMM_STATE_WAITING_NCI
                    : ((err == SHADOWHOOK_ERRNO_OK) ? PMM_STATE_INSTALLED : PMM_STATE_HOOK_FAILED);
            atomic_store(&g_hook_state, state);
        } else {
            state = cb_state;
        }
        LOGI("hook registered in %s (%d - %s) -> %s",
             lib, err, shadowhook_to_errmsg(err), state_name(state));
        return state;
    }

    __atomic_store_n(&g_hook_stub, NULL, __ATOMIC_RELEASE);
    LOGW("hook_sym_name failed in %s: %d - %s", lib, err, shadowhook_to_errmsg(err));
    if (err == SHADOWHOOK_ERRNO_NOT_FOUND && idx + 1 >= lib_count) {
        state = PMM_STATE_NO_SYMBOL;
    } else {
        state = PMM_STATE_HOOK_FAILED;   /* next call advances to the other library */
    }
    atomic_store(&g_hook_state, state);
    return state;
}

JNIEXPORT jint JNICALL
Java_org_cf0x_konamiku_xposed_KonamikuModule_nativePmmHooked(JNIEnv *env, jobject thiz) {
    (void) env;
    (void) thiz;
    return try_install_hook();
}

JNIEXPORT void JNICALL
Java_org_cf0x_konamiku_xposed_KonamikuModule_nativeSetPmmEnabled(
        JNIEnv *env, jobject thiz, jboolean enabled) {
    (void) env;
    (void) thiz;
    atomic_store(&g_pmm_enabled, enabled == JNI_TRUE ? 1 : 0);
    LOGI("PMm runtime enabled=%d", enabled == JNI_TRUE);
}

JNIEXPORT void JNICALL
Java_org_cf0x_konamiku_xposed_KonamikuModule_nativeSetLogLevel(
        JNIEnv *env, jobject thiz, jint level) {
    (void) env;
    (void) thiz;
    atomic_store(&g_log_level, level);
}

JNIEXPORT jstring JNICALL
Java_org_cf0x_konamiku_xposed_KonamikuModule_nativeGetLastPmmSnapshot(
        JNIEnv *env, jobject thiz) {
    (void) thiz;
    char copy[96];
    while (atomic_flag_test_and_set_explicit(&g_snapshot_lock, memory_order_acquire)) {
        /* short spin */
    }
    strncpy(copy, g_last_pmm_snapshot, sizeof(copy) - 1);
    copy[sizeof(copy) - 1] = '\0';
    atomic_flag_clear_explicit(&g_snapshot_lock, memory_order_release);
    if (copy[0] == '\0') return NULL;
    return (*env)->NewStringUTF(env, copy);
}

/* Explicit registration: do not rely on ART's name-based lookup in the
 * com.android.nfc process. */
static JNINativeMethod g_native_methods[] = {
    { "nativePmmHooked", "()I",
      (void *) Java_org_cf0x_konamiku_xposed_KonamikuModule_nativePmmHooked },
    { "nativeSetPmmEnabled", "(Z)V",
      (void *) Java_org_cf0x_konamiku_xposed_KonamikuModule_nativeSetPmmEnabled },
    { "nativeSetLogLevel", "(I)V",
      (void *) Java_org_cf0x_konamiku_xposed_KonamikuModule_nativeSetLogLevel },
    { "nativeGetLastPmmSnapshot", "()Ljava/lang/String;",
      (void *) Java_org_cf0x_konamiku_xposed_KonamikuModule_nativeGetLastPmmSnapshot },
};

JNIEXPORT jint JNI_OnLoad(JavaVM *vm, void *reserved) {
    (void) reserved;
    JNIEnv *env = NULL;
    if ((*vm)->GetEnv(vm, (void **) &env, JNI_VERSION_1_6) != JNI_OK) {
        return JNI_ERR;
    }

    /* shadowhook_init() already returns the init errno. The separate
     * shadowhook_get_init_errno() accessor is declared in newer headers but is
     * NOT exported by the published 2.0.1 .so, so do not call it here. */
    int init_ret = shadowhook_init(SHADOWHOOK_MODE_UNIQUE, false);
    __android_log_print(ANDROID_LOG_INFO, TAG, "shadowhook_init=%d (%s), mode=%d",
                        init_ret, shadowhook_to_errmsg(init_ret), shadowhook_get_mode());
    /* Hook calls below pass SHADOWHOOK_HOOK_WITH_UNIQUE_MODE explicitly, so a
     * different process-wide default mode cannot change our proxy contract. */

    jclass cls = (*env)->FindClass(env, "org/cf0x/konamiku/xposed/KonamikuModule");
    if (cls != NULL) {
        jint ret = (*env)->RegisterNatives(
                env, cls, g_native_methods,
                sizeof(g_native_methods) / sizeof(g_native_methods[0]));
        if (ret != JNI_OK) {
            __android_log_print(ANDROID_LOG_ERROR, TAG, "RegisterNatives failed: %d", ret);
        } else {
            __android_log_print(ANDROID_LOG_INFO, TAG, "natives registered");
        }
        (*env)->DeleteLocalRef(env, cls);
    } else {
        __android_log_print(ANDROID_LOG_ERROR, TAG, "KonamikuModule class not found from library loader");
    }

    if (init_ret == 0) {
        try_install_hook();
    }
    return JNI_VERSION_1_6;
}
