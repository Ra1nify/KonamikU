package org.cf0x.konamiku.xposed

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Build
import org.cf0x.konamiku.util.KonamikuLog as Log
import org.cf0x.konamiku.util.LogLevel
import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface.ModuleLoadedParam
import io.github.libxposed.api.XposedModuleInterface.PackageLoadedParam

class KonamikuModule : XposedModule() {

    companion object {
        const val ACTION_LOG_LEVEL_CHANGED = "org.cf0x.konamiku.ACTION_LOG_LEVEL_CHANGED"

        /**
         * Emergency kill switch.
         *
         * On Android 17, DobbySymbolResolver() -> resolve_elf_internal_symbol()
         * -> elf_ctx_init() segfaults inside com.android.nfc on every process
         * start, taking the whole NFC stack down. Until the native hook stack
         * is replaced, never load libpmm.so into com.android.nfc.
         */
        private const val NATIVE_HOOK_ENABLED = false
    }

    override fun onModuleLoaded(param: ModuleLoadedParam) {
        Log.i("KonamikU", "Loaded in ${param.processName}")
    }

    override fun onPackageLoaded(param: PackageLoadedParam) {
        // Diagnostics for the 88B4 local-validation problem on Android 17:
        // if this line appears, the module can also hook our app process.
        if (param.packageName == "org.cf0x.konamiku") {
            Log.critical("KonamikU", "Module loaded in app process: pid=${android.os.Process.myPid()}")
            hookAppProcessValidation(param)
        }
        if (param.packageName == "com.android.nfc") {
            refreshLogLevel()
            Log.i("KonamikU", "NFC process found: pid=${android.os.Process.myPid()}")
            hookNfcValidation(param)
            hookNfcAppForPmmtool(param)
        }
    }

    /**
     * This module runs inside com.android.nfc, so it cannot read our app's
     * DataStore/SharedPreferences. Query the config provider instead, cache
     * the result in this process, and mirror it into libpmm.so.
     */
    private fun refreshLogLevel(levelHint: Int? = null) {
        val code = levelHint ?: runCatching {
            val ctx = nfcContext() ?: return@runCatching 0
            ctx.contentResolver.query(
                Uri.parse("content://org.cf0x.konamiku.pmmconfig/log_level"),
                null, null, null, null
            )?.use { c -> if (c.moveToFirst()) c.getInt(0) else 0 } ?: 0
        }.getOrDefault(0)
        Log.setLevel(LogLevel.fromCode(code))
        if (pmmInjected) {
            runCatching { nativeSetLogLevel(code) }
                .onFailure { Log.w("KonamikU", "nativeSetLogLevel failed: ${it.message}") }
        }
    }

    /** Current hook state; published to the app via the hooked broadcast. */
    @Volatile
    var pmmState: PmmState = PmmState.NOT_ATTEMPTED
        private set

    /** True once libpmm.so was loaded and the hook was attempted at least once. */
    @Volatile
    private var pmmInjected = false

    /**
     * Last user setting observed from the config provider. Null until the
     * first check, so a transition from "disabled at startup" to "enabled"
     * is handled as a real change instead of being swallowed as a no-op.
     */
    @Volatile
    private var pmmUserEnabled: Boolean? = null

    @Volatile
    private var logReceiverRegistered = false

    private fun registerLogLevelReceiver(ctx: Context?) {
        val context = ctx ?: return
        if (logReceiverRegistered) return
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context, intent: Intent) {
                refreshLogLevel(intent.getIntExtra("level", 0))
            }
        }
        runCatching {
            val filter = IntentFilter(ACTION_LOG_LEVEL_CHANGED)
            if (Build.VERSION.SDK_INT >= 33) {
                context.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
            } else {
                context.registerReceiver(receiver, filter)
            }
            logReceiverRegistered = true
            Log.i("KonamikU", "Log-level receiver registered")
        }.onFailure {
            Log.w("KonamikU", "Cannot register log-level receiver: ${it.message}")
        }
    }

    /**
     * Queries the main app's [PmmConfigProvider] for the PMm Tool enabled state.
     * Called on each card activation (via isValidSystemCode hook).
     * Defaults to `true` if the provider is not yet available.
     */
    private fun isPmmEnabled(): Boolean = runCatching {
        val ctx = Class.forName("android.app.ActivityThread")
            .getDeclaredMethod("currentApplication").invoke(null) as? Context
            ?: return@runCatching true
        val cursor = ctx.contentResolver.query(
            Uri.parse("content://org.cf0x.konamiku.pmmconfig/pmm_enabled"),
            null, null, null, null
        )
        cursor?.use {
            if (it.moveToFirst()) {
                return@runCatching it.getInt(0) == 1
            }
        }
        true
    }.getOrDefault(true)

    /** @return the Context of the current process (com.android.nfc) */
    private fun nfcContext(): Context? = runCatching {
        Class.forName("android.app.ActivityThread")
            .getDeclaredMethod("currentApplication").invoke(null) as? Context
    }.getOrNull()

    /**
     * Android 17 validates the System Code inside the caller's process in
     * NfcFCardEmulation.registerSystemCodeForService(), before any binder call
     * reaches com.android.nfc. Our NFC-process hook cannot affect that local
     * check, so 88B4 was rejected here. Hook the same method in our app process
     * as well; the module must be in the LSPosed scope for our package.
     */
    private fun hookAppProcessValidation(param: PackageLoadedParam) {
        runCatching {
            val cls = Class.forName(
                "android.nfc.cardemulation.NfcFCardEmulation",
                false,
                param.defaultClassLoader
            )
            hook(cls.getDeclaredMethod("isValidSystemCode", String::class.java)).intercept { true }
            Log.critical("KonamikU", "isValidSystemCode hooked in the app process")
        }.onFailure { e ->
            Log.critical("KonamikU", "App-process validation hook failed: ${e.message}")
        }
    }

    private fun hookNfcValidation(param: PackageLoadedParam) {
        runCatching {
            // Loaded from the boot class path; resolve through the same loader
            // the framework uses so we hook the instance the server calls.
            val cls = Class.forName(
                "android.nfc.cardemulation.NfcFCardEmulation",
                false,
                param.defaultClassLoader
            )
            Log.critical("KonamikU", "validation hook: class loader=${cls.classLoader}")

            hook(cls.getDeclaredMethod("isValidSystemCode", String::class.java)).intercept { chain ->
                val arg = chain.args.firstOrNull() as? String
                Log.i("KonamikU", "isValidSystemCode($arg) -> true (hooked)")
                val before = pmmState
                ensurePmm(param)
                // Report only on a state transition, not on every card tap.
                if (pmmState != before) {
                    sendHookedBroadcast(nfcContext(), pmmState == PmmState.INSTALLED)
                }
                true
            }

            hook(cls.getDeclaredMethod("isValidNfcid2", String::class.java)).intercept { chain ->
                Log.i("KonamikU", "isValidNfcid2(${chain.args.firstOrNull()}) -> true (hooked)")
                true
            }
            Log.critical("KonamikU", "Validation hooks installed")
        }.onFailure { e ->
            Log.critical("KonamikU", "Validation hook fail: ${e.javaClass.simpleName}: ${e.message}")
        }
    }

    private fun hookNfcAppForPmmtool(param: PackageLoadedParam) {
        val candidates = listOf(
            "com.android.nfc.NfcApplication",
            "com.miui.nfc.MiuiNfcApplication",
            "com.android.nfc.NfcService"
        )
        var hooked = false

        for (className in candidates) {
            val result = runCatching {
                val cls = param.defaultClassLoader.loadClass(className)
                hook(cls.getDeclaredMethod("onCreate")).intercept { chain ->
                    val res = chain.proceed()
                    ensurePmm(param)
                    // NfcService is not a Context; fall back to the process
                    // Application so the state ping is never silently dropped.
                    sendHookedBroadcast(
                        nfcContext() ?: chain.thisObject as? Context,
                        pmmState == PmmState.INSTALLED
                    )
                    res
                }
                true
            }
            if (result.getOrDefault(false)) {
                Log.critical("KonamikU", "PMm startup hook installed on $className")
                hooked = true
                break
            }
        }
        if (!hooked) {
            Log.w("KonamikU", "No known NFC Application class matched; using Application.onCreate")
        }

        // Always install this fallback: some ROMs have one of the candidate
        // classes but never call its onCreate, which used to leave PMm
        // uninitialized for the whole process lifetime.
        runCatching {
            hook(android.app.Application::class.java.getDeclaredMethod("onCreate")).intercept { chain ->
                val res = chain.proceed()
                val ctx = nfcContext() ?: chain.thisObject as? Context
                registerLogLevelReceiver(ctx)
                ensurePmm(param)
                sendHookedBroadcast(ctx, pmmState == PmmState.INSTALLED)
                res
            }
        }
    }

    /**
     * Hook state as reported by libpmm.so. Values mirror the PMM_STATE_*
     * constants in bridge.c; changing either side requires changing both.
     *
     * These are deliberately not collapsed into a boolean: WAITING_NCI clears
     * itself on the next tag contact, NO_SYMBOL never will, and the UI has to
     * say which one the user is looking at.
     */
    enum class PmmState(val code: Int) {
        /** libpmm.so has not been loaded yet. */
        NOT_ATTEMPTED(0),
        /** Hook is live. */
        INSTALLED(1),
        /** Loader has no NCI stack mapped yet; retries resolve this. */
        WAITING_NCI(2),
        /** Both known libraries were searched and neither exports the symbol. */
        NO_SYMBOL(3),
        /** Symbol resolved but DobbyHook refused. */
        HOOK_FAILED(4),
        /** libpmm.so never loaded / its JNI methods were not bound. */
        JNI_UNAVAILABLE(5);

        companion object {
            fun fromCode(code: Int): PmmState =
                entries.firstOrNull { it.code == code } ?: NOT_ATTEMPTED
        }
    }

    /**
     * Makes sure libpmm.so is loaded and its hook is installed, retrying the
     * hook on later calls when the first attempt found the NCI stack missing.
     *
     * The user setting is re-read on *every* call. Reading it only once was
     * the reason toggling PMm had no effect: pmmInjected latched to true even
     * when the user had disabled PMm, so enabling later never injected the
     * library, and disabling after injection never reached the native side.
     */
    private fun ensurePmm(param: PackageLoadedParam) {
        refreshLogLevel()
        if (!NATIVE_HOOK_ENABLED) {
            Log.critical("KonamikU", "Native PMm hook disabled (Dobby crashes on Android 17)")
            if (pmmState != PmmState.NOT_ATTEMPTED) {
                pmmState = PmmState.NOT_ATTEMPTED
                sendHookedBroadcast(nfcContext(), false)
            }
            return
        }
        val enabled = isPmmEnabled()

        if (pmmUserEnabled != enabled) {
            val wasEnabled = pmmUserEnabled
            pmmUserEnabled = enabled
            Log.i("KonamikU", "ensurePmm: pmmEnabled $wasEnabled -> $enabled")
            // Only the patch flag changes; the native hook stays installed so
            // no instructions are rewritten under a running NFC stack.
            if (pmmInjected) {
                runCatching { nativeSetPmmEnabled(enabled) }
                    .onFailure { Log.w("KonamikU", "nativeSetPmmEnabled failed: ${it.message}") }
            }
        }

        if (!enabled) {
            if (pmmState != PmmState.NOT_ATTEMPTED) {
                pmmState = PmmState.NOT_ATTEMPTED
                sendHookedBroadcast(nfcContext(), false)
            }
            return
        }

        if (pmmState == PmmState.INSTALLED) return

        if (!pmmInjected) {
            if (!injectPmmtool(param)) {
                // Do NOT call any native method after a failed load: that is
                // exactly what produced "No implementation found" in logcat.
                pmmState = PmmState.JNI_UNAVAILABLE
                sendHookedBroadcast(nfcContext(), false)
                return
            }
            pmmInjected = true
        }

        val state = tryInstallPmmHook()
        Log.i(
            "KonamikU",
            "ensurePmm: enabled=$enabled injected=$pmmInjected state=$state (was=$pmmState)"
        )
        if (state != pmmState) {
            pmmState = state
            sendHookedBroadcast(nfcContext(), state == PmmState.INSTALLED)
        }
    }

    private fun sendHookedBroadcast(ctx: Context?, pmmOk: Boolean) {
        if (ctx == null) {
            Log.w("KonamikU", "Cannot send hook broadcast: no Context in NFC process")
            return
        }
        Log.i("KonamikU", "Sending hook broadcast: state=$pmmState ok=$pmmOk")
        ctx.sendBroadcast(
            android.content.Intent("org.cf0x.konamiku.ACTION_NFC_HOOKED")
                .setPackage("org.cf0x.konamiku")
                .putExtra("pmmtool_active", pmmOk)
                .putExtra("pmmtool_state", pmmState.code)
        )
    }

    /**
     * Loads libpmm.so and asks it whether the hook actually took.
     *
     * `nativeLoad` only reports that the library was dlopen'd — JNI_OnLoad
     * still succeeds when the target symbol is missing. Reporting `true` on
     * dlopen alone made a dead hook look active in the UI, so we trust only
     * [nativePmmHooked].
     *
     * The NCI stack is loaded lazily: on Android 14+ it lives in
     * libnfc_nci_jni.so, which the NFC process may not have mapped yet at the
     * moment we inject. A first miss is therefore not fatal - the next
     * [tryInstallPmmHook] re-resolves once the library is present.
     */
    private fun injectPmmtool(@Suppress("UNUSED_PARAMETER") param: PackageLoadedParam): Boolean {
        val appInfo = runCatching { getModuleApplicationInfo() }.getOrNull()
        val nativeDir = appInfo?.nativeLibraryDir
        val sourceDir = appInfo?.sourceDir
        Log.i(
            "KonamikU",
            "injectPmmtool: nativeLibraryDir=$nativeDir sourceDir=$sourceDir"
        )

        val moduleLoader = KonamikuModule::class.java.classLoader
        Log.critical(
            "KonamikU",
            "injectPmmtool: loader=$moduleLoader nativeDir=$nativeDir sourceDir=$sourceDir"
        )

        // System.loadLibrary() is the only API that both resolves an
        // APK-embedded library (extractNativeLibs=false) AND associates it with
        // the calling class's classloader. Runtime.nativeLoad(path, loader) with
        // a hand-built path kept producing "No implementation found" on Android
        // 17, so try the supported path first and fall back to explicit paths.
        var loaded = false
        val libraryError = runCatching { System.loadLibrary("pmm") }.exceptionOrNull()
        if (libraryError == null) {
            Log.critical("KonamikU", "libpmm.so loaded via System.loadLibrary(\"pmm\")")
            loaded = true
        } else {
            Log.critical(
                "KonamikU",
                "System.loadLibrary failed: ${libraryError.javaClass.simpleName}: ${libraryError.message}"
            )
        }

        if (!loaded) {
            val candidates = listOfNotNull(
                nativeDir?.takeIf { it.isNotBlank() }?.let { "$it/libpmm.so" },
                sourceDir?.takeIf { it.isNotBlank() }?.let { "$it!/lib/arm64-v8a/libpmm.so" }
            )
            for (path in candidates) {
                val error = runCatching {
                    Runtime::class.java.getDeclaredMethod(
                        "nativeLoad", String::class.java, ClassLoader::class.java
                    ).apply { isAccessible = true }
                        .invoke(Runtime.getRuntime(), path, moduleLoader)
                }.exceptionOrNull()?.let { it.cause ?: it }
                if (error == null) {
                    Log.critical("KonamikU", "libpmm.so loaded via nativeLoad: $path")
                    loaded = true
                    break
                }
                Log.critical(
                    "KonamikU",
                    "nativeLoad failed for $path: ${error.javaClass.simpleName}: ${error.message}"
                )
            }
        }
        if (!loaded) {
            val candidates = listOfNotNull(
                nativeDir?.takeIf { it.isNotBlank() }?.let { "$it/libpmm.so" },
                sourceDir?.takeIf { it.isNotBlank() }?.let { "$it!/lib/arm64-v8a/libpmm.so" }
            )
            for (path in candidates) {
                val error = runCatching { System.load(path) }.exceptionOrNull()
                if (error == null) {
                    Log.critical("KonamikU", "libpmm.so loaded via System.load: $path")
                    loaded = true
                    break
                }
                Log.critical(
                    "KonamikU",
                    "System.load failed for $path: ${error.javaClass.simpleName}: ${error.message}"
                )
            }
        }
        if (!loaded) {
            Log.critical("KonamikU", "injectPmmtool: every load path failed")
            return false
        }

        // A successful dlopen does not mean the JNI methods are callable. Only
        // report success when nativePmmHooked() actually answers.
        val state = runCatching { nativePmmHooked() }
            .getOrElse { e ->
                Log.critical(
                    "KonamikU",
                    "nativePmmHooked unavailable: ${e.javaClass.simpleName}: ${e.message}"
                )
                return false
            }
        runCatching { nativeSetLogLevel(Log.current().code) }
        Log.i("KonamikU", "injectPmmtool: state after load=${PmmState.fromCode(state)}")
        return true
    }

    /**
     * Retries the hook once the library should be loaded. Called on each card
     * activation, so a device that only maps the NCI stack on first use still
     * ends up hooked; WAITING_NCI is the normal answer until then.
     */
    private fun tryInstallPmmHook(): PmmState = runCatching {
        PmmState.fromCode(nativePmmHooked())
    }.getOrElse { e ->
        // NOT_ATTEMPTED is indistinguishable from "JNI method missing" in the
        // UI. Log the real cause so an Android 17 loader regression is visible.
        Log.critical("KonamikU", "nativePmmHooked unavailable: ${e.javaClass.simpleName}: ${e.message}")
        PmmState.NOT_ATTEMPTED
    }

    /** Implemented in bridge.c; returns a PMM_STATE_* code. */
    private external fun nativePmmHooked(): Int

    /** Implemented in bridge.c; flips the runtime patch flag without unhooking. */
    private external fun nativeSetPmmEnabled(enabled: Boolean)

    /** Implemented in bridge.c; gates libpmm.so's own logcat output. */
    private external fun nativeSetLogLevel(level: Int)
}
