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
#include "wildcard_route.h"

#define TAG     "KonamikU_pmm"

/*
 * Mirrors KonamikuLog's levels: 0 none, 1 error, 2 warning, 3 info,
 * 4 debug, 5 verbose. NONE stays completely silent.
 */
static atomic_int g_log_level = 0;
#define SHOULD_LOG(level) (atomic_load(&g_log_level) >= (level))
#define LOGI(...) do { if (SHOULD_LOG(3)) \
    __android_log_print(ANDROID_LOG_INFO, TAG, __VA_ARGS__); } while (0)
#define LOGW(...) do { if (SHOULD_LOG(2)) \
    __android_log_print(ANDROID_LOG_WARN, TAG, __VA_ARGS__); } while (0)
#define LOGE(...) do { if (SHOULD_LOG(1)) \
    __android_log_print(ANDROID_LOG_ERROR, TAG, __VA_ARGS__); } while (0)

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

/*
 * Real signature:
 *   uint8_t nci_snd_discover_cmd(uint8_t num, tNCI_DISCOVER_PARAMS *p_param)
 *
 * Builds RF_DISCOVER_CMD from num {type, frequency} pairs and queues it; the
 * pairs are copied, so a filtered copy can be passed instead. Exported by the
 * NXP (libsn100nfc-nci.so, Android 14) and ST (libstnfc_nci_jni.so) stacks.
 */
#define DISCOVER_SYMBOL "_Z20nci_snd_discover_cmdhP20tNCI_DISCOVER_PARAMS"

typedef struct {
    uint8_t type;
    uint8_t frequency;
} nci_discover_param_t;
typedef uint8_t (*nci_snd_discover_cmd_t)(uint8_t num, nci_discover_param_t *params);

#define NCI_DISCOVERY_TYPE_LISTEN_F 0x82
#define NCI_STATUS_FAILED           0x03

/*
 * Hook state per target, returned to Kotlin as an int. Values are mirrored in
 * KonamikuModule.PmmState. WAITING_NCI and NO_SYMBOL are re-checked when
 * another NCI library loads or Kotlin asks again; HOOK_FAILED is final.
 */
#define HOOK_STATE_NOT_ATTEMPTED 0
#define HOOK_STATE_INSTALLED     1
#define HOOK_STATE_WAITING_NCI   2
#define HOOK_STATE_NO_SYMBOL     3
#define HOOK_STATE_HOOK_FAILED   4

struct hook_target {
    const char *symbol;
    void *proxy;
    /* Written by ShadowHook before the hook goes live, read by the NCI thread. */
    void *orig;
    atomic_int state;
};

static int hooked_nfa_dm_check_set_config(uint8_t tlv_len, uint8_t *tlv, int flags);
static uint8_t hooked_nci_snd_discover_cmd(uint8_t num, nci_discover_param_t *params);

static struct hook_target g_pmm_hook = {
    TARGET_SYMBOL, (void *) hooked_nfa_dm_check_set_config, NULL, HOOK_STATE_NOT_ATTEMPTED
};
static struct hook_target g_discover_hook = {
    DISCOVER_SYMBOL, (void *) hooked_nci_snd_discover_cmd, NULL, HOOK_STATE_NOT_ATTEMPTED
};
typedef uint8_t (*set_routing_t)(bool, uint8_t, uint8_t, uint8_t *);
static atomic_bool g_felica_active = false;
static uint8_t hooked_set_routing(bool more, uint8_t count, uint8_t length, uint8_t *tlvs);
static struct hook_target g_routing_hook = {
    "_Z23nci_snd_set_routing_cmdbhhPh", (void *) hooked_set_routing, NULL, HOOK_STATE_NOT_ATTEMPTED
};

static uint8_t hooked_set_routing(bool more, uint8_t count, uint8_t length, uint8_t *tlvs) {
    set_routing_t original = __atomic_load_n(&g_routing_hook.orig, __ATOMIC_ACQUIRE);
    if (!original) return NCI_STATUS_FAILED;

    // NCI serializes table fragments. Always pass an entire multipart update through.
    static bool previous_more;
    bool fragmented = previous_more || more;
    previous_more = more;
    uint8_t isolated[UINT8_MAX], isolated_length, isolated_count;
    if (!fragmented && atomic_load(&g_felica_active) &&
        isolate_felica_route(tlvs, length, count, isolated, &isolated_length, &isolated_count)) {
        LOGI("RF_SET_LISTEN_MODE_ROUTING: routing NFC-F to host for 88B4 (%u -> %u entries)",
             count, isolated_count);
        return original(false, isolated_count, isolated_length, isolated);
    }
    return original(more, count, length, tlvs);
}

static struct hook_target *const g_targets[] = { &g_pmm_hook, &g_discover_hook, &g_routing_hook };
#define TARGET_COUNT (sizeof(g_targets) / sizeof(g_targets[0]))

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

/*
 * Set by KonamikuModule on Android 14 and older while KonamikU's HCE-F service
 * is the enabled one. Every RF_DISCOVER sent meanwhile keeps listen NFC-F only,
 * what NfcAdapter.setDiscoveryTechnology does on Android 15+: a phone with HCE
 * services otherwise also answers NFC-A polls, and a reader polling A and F
 * activates whichever answers first.
 */
static atomic_int g_listen_f_only = 0;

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
        case HOOK_STATE_INSTALLED:   return "INSTALLED";
        case HOOK_STATE_WAITING_NCI: return "WAITING_NCI";
        case HOOK_STATE_NO_SYMBOL:   return "NO_SYMBOL";
        case HOOK_STATE_HOOK_FAILED: return "HOOK_FAILED";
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

    void *orig = __atomic_load_n(&g_pmm_hook.orig, __ATOMIC_ACQUIRE);
    if (orig == NULL) {
        return 0;
    }
    return ((nfa_dm_check_set_config_t) orig)(tlv_len, tlv, flags);
}

static uint8_t hooked_nci_snd_discover_cmd(uint8_t num, nci_discover_param_t *params) {
    void *orig = __atomic_load_n(&g_discover_hook.orig, __ATOMIC_ACQUIRE);
    if (orig == NULL) {
        return NCI_STATUS_FAILED;
    }
    if (atomic_load(&g_listen_f_only) && params != NULL) {
        nci_discover_param_t kept[UINT8_MAX];
        uint8_t count = 0;
        for (int i = 0; i < num; ++i) {
            if (params[i].type == NCI_DISCOVERY_TYPE_LISTEN_F) {
                kept[count++] = params[i];
            }
        }
        /* Without a listen F entry there is nothing to keep: send it as is. */
        if (count > 0 && count < num) {
            LOGI("RF_DISCOVER: %u -> %u entries, listen NFC-F only", num, count);
            return ((nci_snd_discover_cmd_t) orig)(count, kept);
        }
    }
    return ((nci_snd_discover_cmd_t) orig)(num, params);
}

static int is_terminal(int state) {
    return state == HOOK_STATE_INSTALLED || state == HOOK_STATE_HOOK_FAILED;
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
static int install_at_locked(struct hook_target *target, void *addr, const char *object) {
    void *stub = shadowhook_hook_sym_addr_2(
            addr, target->proxy, &target->orig, SHADOWHOOK_HOOK_WITH_UNIQUE_MODE);
    int err = shadowhook_get_errno();
    int state = stub != NULL ? HOOK_STATE_INSTALLED : HOOK_STATE_HOOK_FAILED;
    atomic_store(&target->state, state);
    if (stub != NULL) {
        LOGI("hook %s live in %s @ %p, orig=%p",
             target->symbol, object, addr,
             __atomic_load_n(&target->orig, __ATOMIC_ACQUIRE));
    } else {
        LOGW("hook %s failed in %s @ %p: %d - %s",
             target->symbol, object, addr, err, shadowhook_to_errmsg(err));
    }
    return state;
}

/**
 * Find every target's symbol in the loaded objects and hook it. Without a
 * definition a target is NO_SYMBOL when an NCI library is already loaded,
 * otherwise WAITING_NCI until on_dl_init sees one. All targets are looked up
 * in one pass, so a g_recheck raised meanwhile covers each of them.
 */
static void try_install_hooks(void) {
    for (;;) {
        void *addr[TARGET_COUNT] = {0};
        const char *object[TARGET_COUNT] = {0};
        int missing = 0;

        /* Outside g_hook_lock: both walk the loaded objects under the linker lock. */
        for (size_t i = 0; i < TARGET_COUNT; ++i) {
            if (is_terminal(atomic_load(&g_targets[i]->state))) continue;
            addr[i] = elf_find_loaded_symbol(g_targets[i]->symbol, &object[i]);
            if (addr[i] == NULL) missing = 1;
        }
        int nci_loaded = missing && elf_loaded_object_matching(is_nci_object);

        pthread_mutex_lock(&g_hook_lock);
        for (size_t i = 0; i < TARGET_COUNT; ++i) {
            struct hook_target *target = g_targets[i];
            if (is_terminal(atomic_load(&target->state))) continue;
            if (addr[i] != NULL) {
                install_at_locked(target, addr[i], object[i]);
            } else {
                atomic_store(&target->state,
                             nci_loaded ? HOOK_STATE_NO_SYMBOL : HOOK_STATE_WAITING_NCI);
            }
        }
        pthread_mutex_unlock(&g_hook_lock);

        if (!atomic_exchange(&g_recheck, 0)) {
            LOGI("try_install_hooks -> pmm %s, discover %s",
                 state_name(atomic_load(&g_pmm_hook.state)),
                 state_name(atomic_load(&g_discover_hook.state)));
            return;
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
    int pending = 0;
    for (size_t i = 0; i < TARGET_COUNT; ++i) {
        if (!is_terminal(atomic_load(&g_targets[i]->state))) pending = 1;
    }
    if (!pending) return;
    const char *path = info->dlpi_name;
    if (path == NULL || !is_nci_object(file_name(path))) return;

    void *addr[TARGET_COUNT];
    for (size_t i = 0; i < TARGET_COUNT; ++i) {
        addr[i] = elf_object_symbol(info, g_targets[i]->symbol);
    }
    if (pthread_mutex_trylock(&g_hook_lock) != 0) {
        atomic_store(&g_recheck, 1);
        return;
    }
    int pmm_before = atomic_load(&g_pmm_hook.state);
    for (size_t i = 0; i < TARGET_COUNT; ++i) {
        struct hook_target *target = g_targets[i];
        if (is_terminal(atomic_load(&target->state))) continue;
        if (addr[i] != NULL) {
            install_at_locked(target, addr[i], path);
        } else {
            atomic_store(&target->state, HOOK_STATE_NO_SYMBOL);
        }
    }
    int pmm_state = atomic_load(&g_pmm_hook.state);
    pthread_mutex_unlock(&g_hook_lock);

    LOGI("NCI library initialised: %s -> pmm %s, discover %s", path, state_name(pmm_state),
         state_name(atomic_load(&g_discover_hook.state)));
    if (pmm_state != pmm_before) {
        notify_java(pmm_state);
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
    try_install_hooks();
    return atomic_load(&g_pmm_hook.state);
}

JNIEXPORT void JNICALL
Java_org_cf0x_konamiku_xposed_KonamikuModule_nativeSetPmmEnabled(
        JNIEnv *env, jobject thiz, jboolean enabled) {
    (void) env;
    (void) thiz;
    atomic_store(&g_pmm_enabled, enabled == JNI_TRUE ? 1 : 0);
    LOGI("PMm runtime enabled=%d", enabled == JNI_TRUE);
}

static jint native_set_felica_state(JNIEnv *env, jobject thiz, jboolean active, jboolean listen_only) {
    (void) env;
    (void) thiz;
    atomic_store(&g_felica_active, active == JNI_TRUE);
    atomic_store(&g_listen_f_only, listen_only == JNI_TRUE);
    if (active) try_install_hooks();
    return atomic_load(&g_routing_hook.state);
}

JNIEXPORT jint JNICALL
Java_org_cf0x_konamiku_xposed_KonamikuModule_nativeDiscoverHooked(JNIEnv *env, jobject thiz) {
    (void) env;
    (void) thiz;
    try_install_hooks();
    return atomic_load(&g_discover_hook.state);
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
    { "nativeSetFelicaState", "(ZZ)I", (void *) native_set_felica_state },
    { "nativeDiscoverHooked", "()I",
      (void *) Java_org_cf0x_konamiku_xposed_KonamikuModule_nativeDiscoverHooked },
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
    LOGI("shadowhook_init=%d (%s), mode=%d",
         init_ret, shadowhook_to_errmsg(init_ret), shadowhook_get_mode());
    /* Hook calls below pass SHADOWHOOK_HOOK_WITH_UNIQUE_MODE explicitly, so a
     * different process-wide default mode cannot change our proxy contract. */

    jclass cls = (*env)->FindClass(env, "org/cf0x/konamiku/xposed/KonamikuModule");
    if (cls != NULL) {
        jint ret = (*env)->RegisterNatives(
                env, cls, g_native_methods,
                sizeof(g_native_methods) / sizeof(g_native_methods[0]));
        if (ret != JNI_OK) {
            LOGE("RegisterNatives failed: %d", ret);
        } else {
            LOGI("natives registered");
        }
        g_on_state = (*env)->GetMethodID(env, cls, "onNativePmmState", "(I)V");
        if (g_on_state == NULL) {
            (*env)->ExceptionClear(env);
            LOGE("onNativePmmState(I)V not found");
        }
        (*env)->DeleteLocalRef(env, cls);
    } else {
        LOGE("KonamikuModule class not found from library loader");
    }

    if (init_ret == 0) {
        /* Register before the first lookup so no NCI library slips between. */
        int cb = shadowhook_register_dl_init_callback(NULL, on_dl_init, NULL);
        LOGI("dl_init callback=%d (%s)",
             cb, shadowhook_to_errmsg(cb));
        try_install_hooks();
    }
    return JNI_VERSION_1_6;
}
