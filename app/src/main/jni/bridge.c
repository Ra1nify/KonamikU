#include <jni.h>
#include <link.h>
#include <pthread.h>
#include <stdatomic.h>
#include <stddef.h>
#include <stdint.h>
#include <stdio.h>
#include <string.h>
#include <android/log.h>
#include <shadowhook.h>

#include "elf_lookup.h"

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

/*
 * The NCI stack's library name is vendor-specific: AOSP 14+ ships
 * libnfc_nci_jni.so, older releases libnfc-nci.so, ST builds (Xiaomi 15
 * Ultra, Nfc_st.apk) libstnfc_nci_jni.so mapped straight out of the APK, in
 * the NFC app's own linker namespace. Hooking by a fixed library name left
 * the hook pending forever on the last one. Instead the symbol is looked up in
 * memory in whatever is loaded, and any later object whose file name contains
 * both "nfc" and "nci" is checked as soon as the linker initialises it.
 */
#define TARGET_SYMBOL "_Z23nfa_dm_check_set_confighPhb"

/*
 * Real signature:
 *   int nfa_dm_check_set_config(uint8_t tlv_len, uint8_t *tlv, int flags)
 *
 * tlv_len is the TOTAL length of the TLV buffer (uint8_t, so <= 255), flags
 * is an option word, not a length. patch_pmm_in_buffer() only touches full
 * 8-byte windows that fit inside the buffer.
 */
typedef int (*nfa_dm_check_set_config_t)(uint8_t tlv_len, uint8_t *tlv, int flags);
/* Written by ShadowHook before the hook goes live, read by the NCI thread. */
static void *g_orig_func = NULL;

/*
 * Hook state, returned to Kotlin as an int. Values are mirrored in
 * KonamikuModule.PmmState. WAITING_NCI and NO_SYMBOL are re-checked when
 * another NCI library loads or Kotlin asks again; HOOK_FAILED is final.
 */
#define PMM_STATE_NOT_ATTEMPTED 0
#define PMM_STATE_INSTALLED     1
#define PMM_STATE_WAITING_NCI   2
#define PMM_STATE_NO_SYMBOL     3
#define PMM_STATE_HOOK_FAILED   4

static atomic_int g_hook_state = PMM_STATE_NOT_ATTEMPTED;

/*
 * Serialises hook installation. The dl_init callback runs with the linker
 * lock held and only ever trylocks this, because a Kotlin caller holding it
 * may itself be waiting for the linker lock (dl_iterate_phdr, dladdr). When
 * the trylock fails it sets g_recheck, and that caller looks again after
 * unlocking, by which time the new library is visible.
 */
static pthread_mutex_t g_hook_lock = PTHREAD_MUTEX_INITIALIZER;
static atomic_int g_recheck = 0;

/* Reports a state change made by the dl_init callback back to Kotlin. */
static JavaVM *g_vm = NULL;
static jobject g_module = NULL;           /* global ref, set once */
static jmethodID g_on_state = NULL;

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

static int is_terminal(int state) {
    return state == PMM_STATE_INSTALLED || state == PMM_STATE_HOOK_FAILED;
}

static const char *file_name(const char *path) {
    const char *slash = strrchr(path, '/');
    return slash != NULL ? slash + 1 : path;
}

static int is_nci_object(const char *name) {
    return strstr(name, "nfc") != NULL && strstr(name, "nci") != NULL;
}

/* Caller holds g_hook_lock. Explicit UNIQUE mode: another module's default
 * ShadowHook mode must not change our proxy contract. */
static int install_at_locked(void *addr, const char *object) {
    void *stub = shadowhook_hook_sym_addr_2(
            addr, (void *) hooked_nfa_dm_check_set_config, (void **) &g_orig_func,
            SHADOWHOOK_HOOK_WITH_UNIQUE_MODE);
    int err = shadowhook_get_errno();
    int state = stub != NULL ? PMM_STATE_INSTALLED : PMM_STATE_HOOK_FAILED;
    atomic_store(&g_hook_state, state);
    if (stub != NULL) {
        __android_log_print(ANDROID_LOG_INFO, TAG, "hook live in %s @ %p, orig=%p",
                            object, addr, __atomic_load_n(&g_orig_func, __ATOMIC_ACQUIRE));
    } else {
        __android_log_print(ANDROID_LOG_WARN, TAG, "hook failed in %s @ %p: %d - %s",
                            object, addr, err, shadowhook_to_errmsg(err));
    }
    return state;
}

/**
 * Find the symbol in every loaded object and hook it. Without a definition
 * the answer is NO_SYMBOL when an NCI library is already loaded, otherwise
 * WAITING_NCI until on_dl_init sees one.
 */
static int try_install_hook(void) {
    for (;;) {
        int state = atomic_load(&g_hook_state);
        if (is_terminal(state)) return state;

        /* Outside g_hook_lock: both walk the loaded objects under the linker lock. */
        const char *object = NULL;
        void *addr = elf_find_loaded_symbol(TARGET_SYMBOL, &object);
        int nci_loaded = addr != NULL || elf_loaded_object_matching(is_nci_object);

        pthread_mutex_lock(&g_hook_lock);
        state = atomic_load(&g_hook_state);
        if (!is_terminal(state)) {
            if (addr != NULL) {
                state = install_at_locked(addr, object);
            } else {
                state = nci_loaded ? PMM_STATE_NO_SYMBOL : PMM_STATE_WAITING_NCI;
                atomic_store(&g_hook_state, state);
            }
        }
        pthread_mutex_unlock(&g_hook_lock);

        if (!atomic_exchange(&g_recheck, 0)) {
            LOGI("try_install_hook -> %s", state_name(state));
            return state;
        }
    }
}

static void notify_java(int state) {
    jobject module = __atomic_load_n(&g_module, __ATOMIC_ACQUIRE);
    if (g_vm == NULL || module == NULL || g_on_state == NULL) return;

    JNIEnv *env = NULL;
    int attached = 0;
    jint got = (*g_vm)->GetEnv(g_vm, (void **) &env, JNI_VERSION_1_6);
    if (got == JNI_EDETACHED) {
        if ((*g_vm)->AttachCurrentThread(g_vm, &env, NULL) != JNI_OK) return;
        attached = 1;
    } else if (got != JNI_OK) {
        return;
    }
    (*env)->CallVoidMethod(env, module, g_on_state, (jint) state);
    if ((*env)->ExceptionCheck(env)) {
        (*env)->ExceptionClear(env);
    }
    if (attached) {
        (*g_vm)->DetachCurrentThread(g_vm);
    }
}

/*
 * Runs after the linker has initialised a newly loaded object, still inside
 * its dlopen and before anything in that library can be called. This is the
 * earliest point the NCI symbol exists, so the hook is live before NFC init
 * sends its first CORE_SET_CONFIG.
 */
static void on_dl_init(struct dl_phdr_info *info, size_t size, void *data) {
    (void) size;
    (void) data;
    if (is_terminal(atomic_load(&g_hook_state))) return;
    const char *path = info->dlpi_name;
    if (path == NULL || !is_nci_object(file_name(path))) return;

    void *addr = elf_object_symbol(info, TARGET_SYMBOL);
    if (pthread_mutex_trylock(&g_hook_lock) != 0) {
        atomic_store(&g_recheck, 1);
        return;
    }
    int before = atomic_load(&g_hook_state);
    int state = before;
    if (!is_terminal(before)) {
        if (addr != NULL) {
            state = install_at_locked(addr, path);
        } else {
            state = PMM_STATE_NO_SYMBOL;
            atomic_store(&g_hook_state, state);
        }
    }
    pthread_mutex_unlock(&g_hook_lock);

    LOGI("NCI library initialised: %s -> %s", path, state_name(state));
    if (state != before) {
        notify_java(state);
    }
}

JNIEXPORT jint JNICALL
Java_org_cf0x_konamiku_xposed_KonamikuModule_nativePmmHooked(JNIEnv *env, jobject thiz) {
    if (__atomic_load_n(&g_module, __ATOMIC_ACQUIRE) == NULL) {
        jobject ref = (*env)->NewGlobalRef(env, thiz);
        jobject expected = NULL;
        if (!__atomic_compare_exchange_n(&g_module, &expected, ref, 0,
                                         __ATOMIC_ACQ_REL, __ATOMIC_ACQUIRE)) {
            (*env)->DeleteGlobalRef(env, ref);
        }
    }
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
    g_vm = vm;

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
        g_on_state = (*env)->GetMethodID(env, cls, "onNativePmmState", "(I)V");
        if (g_on_state == NULL) {
            (*env)->ExceptionClear(env);
            __android_log_print(ANDROID_LOG_ERROR, TAG, "onNativePmmState(I)V not found");
        }
        (*env)->DeleteLocalRef(env, cls);
    } else {
        __android_log_print(ANDROID_LOG_ERROR, TAG, "KonamikuModule class not found from library loader");
    }

    if (init_ret == 0) {
        /* Register before the first lookup so no NCI library slips between. */
        int cb = shadowhook_register_dl_init_callback(NULL, on_dl_init, NULL);
        __android_log_print(ANDROID_LOG_INFO, TAG, "dl_init callback=%d (%s)",
                            cb, shadowhook_to_errmsg(cb));
        try_install_hook();
    }
    return JNI_VERSION_1_6;
}
