package org.cf0x.konamiku.xposed

import android.app.Application
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.nfc.cardemulation.NfcFCardEmulation
import android.os.Build
import android.os.Handler
import android.os.Looper
import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface.ModuleLoadedParam
import io.github.libxposed.api.XposedModuleInterface.PackageLoadedParam
import org.cf0x.konamiku.util.KonamikuLog as Log
import org.cf0x.konamiku.util.LogLevel
import org.cf0x.konamiku.util.ignore
import org.luckypray.dexkit.DexKitBridge
import java.io.File
import java.lang.reflect.Method
import java.util.zip.ZipFile

class KonamikuModule : XposedModule() {

    companion object {
        const val ACTION_LOG_LEVEL_CHANGED = "org.cf0x.konamiku.ACTION_LOG_LEVEL_CHANGED"
        const val ACTION_PMM_CONFIG_CHANGED = "org.cf0x.konamiku.ACTION_PMM_CONFIG_CHANGED"
        private const val TARGET_NFC_PKG = "com.android.nfc"
        private const val KONAMIKU_PKG = "org.cf0x.konamiku"
        private const val PROVIDER_AUTHORITY = "org.cf0x.konamiku.pmmconfig"
        private const val MIUI_TSM_PKG = "com.miui.tsmclient"
    }

    private data class ResolvedNfcHooks(
        val isInForegroundMethods: List<Method>,
        val entryOnCreateMethods: List<Method>
    )

    @Volatile
    var pmmState: PmmState = PmmState.NOT_ATTEMPTED
        private set

    @Volatile
    private var pmmInjected = false

    @Volatile
    private var pmmUserEnabled: Boolean? = null

    @Volatile
    private var configReceiverRegistered = false

    /** True while KonamikU's HCE-F service is the enabled one, as NfcService sees it. */
    @Volatile
    private var konamikuFServiceEnabled = false

    override fun onModuleLoaded(param: ModuleLoadedParam) {
        Log.i("KonamikU", "Loaded in ${param.processName}")
    }

    override fun onPackageLoaded(param: PackageLoadedParam) {
        if (param.packageName != TARGET_NFC_PKG) return
        refreshLogLevel()
        Log.i("KonamikU", "NFC process found: pid=${android.os.Process.myPid()}")

        hookNfcValidation(param)
        val resolved = resolveHooksWithDexKit(param)
        hookForegroundValidation(resolved?.isInForegroundMethods.orEmpty())
        hookNfcAppForPmmtool(param, resolved?.entryOnCreateMethods.orEmpty())
        hookNfcFServiceChanges(param)
        hookMiuiSwipeCardPopup()
    }

    /** Resolves internal NFC classes/methods dynamically via DexKit. */
    private fun resolveHooksWithDexKit(param: PackageLoadedParam): ResolvedNfcHooks? {
        val apkPath = param.applicationInfo.sourceDir?.takeIf { it.isNotBlank() } ?: return null
        if (!loadModuleNativeLibrary("dexkit")) return null

        return runCatching {
            DexKitBridge.create(apkPath).use { bridge ->
                val fgMethods = bridge.findMethod {
                    matcher {
                        name = "isInForeground"
                        returnType = "boolean"
                        paramTypes("int")
                    }
                }.mapNotNull { runCatching { it.getMethodInstance(param.defaultClassLoader) }.getOrNull() }

                val appOnCreate = bridge.findClass {
                    matcher { superClass = "android.app.Application" }
                }.flatMap { cls ->
                    cls.findMethod {
                        matcher {
                            name = "onCreate"
                            paramCount = 0
                        }
                    }
                }.mapNotNull { runCatching { it.getMethodInstance(param.defaultClassLoader) }.getOrNull() }

                val serviceOnCreate = if (appOnCreate.isEmpty()) {
                    bridge.findMethod {
                        matcher {
                            name = "onCreate"
                            paramCount = 0
                            usingStrings("NfcService")
                        }
                    }.mapNotNull { runCatching { it.getMethodInstance(param.defaultClassLoader) }.getOrNull() }
                } else {
                    emptyList()
                }

                ResolvedNfcHooks(
                    isInForegroundMethods = fgMethods,
                    entryOnCreateMethods = (appOnCreate + serviceOnCreate).distinct()
                )
            }
        }.onFailure { e ->
            Log.w("KonamikU", "DexKit scan failed: ${e.message}")
        }.getOrNull()
    }

    /** Mirrors log level from the main app provider into Kotlin and native loggers. */
    private fun refreshLogLevel(levelHint: Int? = null) {
        val code = levelHint ?: runCatching {
            val ctx = nfcContext() ?: return@runCatching 0
            ctx.contentResolver.query(
                Uri.parse("content://$PROVIDER_AUTHORITY/log_level"),
                null, null, null, null
            )?.use { c -> if (c.moveToFirst()) c.getInt(0) else 0 } ?: 0
        }.getOrDefault(0)
        Log.setLevel(LogLevel.fromCode(code))
        if (pmmInjected) {
            runCatching { nativeSetLogLevel(code) }
                .onFailure { Log.w("KonamikU", "nativeSetLogLevel failed: ${it.message}") }
        }
    }

    private fun registerConfigReceivers(ctx: Context?) {
        val context = ctx ?: return
        if (configReceiverRegistered) return
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context, intent: Intent) {
                when (intent.action) {
                    ACTION_LOG_LEVEL_CHANGED -> refreshLogLevel(intent.getIntExtra("level", 0))
                    ACTION_PMM_CONFIG_CHANGED -> ensurePmm()
                }
            }
        }
        runCatching {
            val filter = IntentFilter(ACTION_LOG_LEVEL_CHANGED).apply {
                addAction(ACTION_PMM_CONFIG_CHANGED)
            }
            if (Build.VERSION.SDK_INT >= 33) {
                context.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
            } else {
                @Suppress("UnspecifiedRegisterReceiverFlag")
                context.registerReceiver(receiver, filter)
            }
            configReceiverRegistered = true
        }.onFailure {
            Log.w("KonamikU", "Cannot register config receivers: ${it.message}")
        }
    }

    private fun isPmmEnabled(): Boolean = runCatching {
        val ctx = nfcContext() ?: return@runCatching false
        ctx.contentResolver.query(
            Uri.parse("content://$PROVIDER_AUTHORITY/pmm_enabled"),
            null, null, null, null
        )?.use { c -> if (c.moveToFirst()) c.getInt(0) == 1 else false } ?: false
    }.getOrDefault(false)

    private fun readNonce(): String? = runCatching {
        val ctx = nfcContext() ?: return@runCatching null
        ctx.contentResolver.query(
            Uri.parse("content://$PROVIDER_AUTHORITY/nonce"),
            null, null, null, null
        )?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
    }.getOrNull()

    private fun nfcContext(): Context? = runCatching {
        Class.forName("android.app.ActivityThread")
            .getDeclaredMethod("currentApplication").invoke(null) as? Context
    }.getOrNull()

    /** Allows non-standard FeliCa system codes and NFCID2 values in NfcFCardEmulation. */
    private fun hookNfcValidation(param: PackageLoadedParam) {
        runCatching {
            val cls = Class.forName(
                NfcFCardEmulation::class.java.name,
                false,
                param.defaultClassLoader
            )
            hook(cls.getDeclaredMethod("isValidSystemCode", String::class.java)).intercept { chain ->
                val arg = chain.args.firstOrNull() as? String
                Log.i("KonamikU", "isValidSystemCode($arg) -> true")
                val before = pmmState
                ensurePmm()
                if (pmmState != before) {
                    sendHookedBroadcast(nfcContext(), pmmState == PmmState.INSTALLED)
                }
                true
            }
            hook(cls.getDeclaredMethod("isValidNfcid2", String::class.java)).intercept { chain ->
                Log.i("KonamikU", "isValidNfcid2(${chain.args.firstOrNull()}) -> true")
                true
            }
        }.onFailure { e ->
            Log.critical("KonamikU", "Validation hook failed: ${e.message}")
        }
    }

    /** Permits KonamikU UID to manage HCE-F from background receivers/tiles. */
    private fun hookForegroundValidation(methods: List<Method>) {
        for (method in methods) {
            runCatching {
                hook(method).intercept { chain ->
                    val uid = chain.args.firstOrNull() as? Int
                    val konamikuUid = runCatching {
                        nfcContext()?.packageManager?.getPackageUid(KONAMIKU_PKG, 0)
                    }.getOrNull()
                    if (uid != null && konamikuUid != null && uid == konamikuUid) {
                        true
                    } else {
                        chain.proceed()
                    }
                }
                Log.i("KonamikU", "Foreground hook installed: ${method.declaringClass.name}.${method.name}")
            }.ignore()
        }
    }

    /** Hooks NFC entry points resolved by DexKit (plus Application.onCreate fallback) to inject libpmm.so. */
    private fun hookNfcAppForPmmtool(param: PackageLoadedParam, entryMethods: List<Method>) {
        val onCreateFallback = runCatching {
            Application::class.java.getDeclaredMethod("onCreate")
        }.getOrNull()
        val targets = (entryMethods + listOfNotNull(onCreateFallback)).distinct()

        for (method in targets) {
            runCatching {
                hook(method).intercept { chain ->
                    val res = chain.proceed()
                    val ctx = nfcContext() ?: chain.thisObject as? Context
                    registerConfigReceivers(ctx)
                    ensurePmm()
                    sendHookedBroadcast(ctx, pmmState == PmmState.INSTALLED)
                    res
                }
            }.ignore()
        }
    }

    /**
     * RegisteredT3tIdentifiersCache hears every enable and disable of the foreground HCE-F service
     * (a null component on disable), so it tells whether KonamikU is emulating right now.
     *
     * Android 14 and older have no NfcAdapter.setDiscoveryTechnology (FelicaListenOnly uses it on
     * 15+), so a phone with HCE services also answers NFC-A polls and a reader polling A and F
     * often activates A. There, while KonamikU's HCE-F service is the enabled one, libpmm keeps only
     * listen NFC-F in RF_DISCOVER. NfcService re-registers the T3T identifier and restarts discovery
     * after this callback, so the next RF_DISCOVER already sees the flag. Unlike the API, this also
     * covers background emulation.
     */
    private fun hookNfcFServiceChanges(param: PackageLoadedParam) {
        runCatching {
            val cls = Class.forName(
                "com.android.nfc.cardemulation.RegisteredT3tIdentifiersCache",
                false,
                param.defaultClassLoader
            )
            val methods = cls.declaredMethods.filter { it.name == "onEnabledForegroundNfcFServiceChanged" }
            check(methods.isNotEmpty()) { "onEnabledForegroundNfcFServiceChanged not found" }
            for (method in methods) {
                hook(method).intercept { chain ->
                    val service = chain.args.firstOrNull { it is ComponentName } as ComponentName?
                    val enabled = service?.packageName == KONAMIKU_PKG
                    konamikuFServiceEnabled = enabled
                    // Publish before the cache commits the new routing table.
                    updateNativeFelicaState(enabled)
                    chain.proceed()
                }
            }
            Log.i("KonamikU", "HCE-F service hook installed: ${cls.name}")
        }.onFailure { e ->
            Log.w("KonamikU", "HCE-F service hook unavailable: ${e.message}")
        }
    }

    /**
     * MIUI's NfcService (builds without FeliCa support, card emulation location set to the secure
     * element) starts com.miui.tsmclient's swipe-card service on every reader field, tagged
     * event_source=key_rf_on. Its DoubleClickActivity takes the foreground, ForegroundUtils then
     * calls EnabledNfcFServices.onUidToBackground and KonamikU's HCE-F service is disabled
     * mid-read; the secure element's door card answers NFC-A from then on. While KonamikU's HCE-F
     * service is enabled, that one start is dropped.
     */
    private fun hookMiuiSwipeCardPopup() {
        runCatching {
            val method = Class.forName("android.app.ContextImpl")
                .getDeclaredMethod("startService", Intent::class.java)
            hook(method).intercept { chain ->
                val intent = chain.args.firstOrNull() as? Intent
                if (konamikuFServiceEnabled && intent?.`package` == MIUI_TSM_PKG &&
                    intent.getStringExtra("event_source") == "key_rf_on"
                ) {
                    Log.i("KonamikU", "Dropped MIUI swipe-card popup (${intent.action}) while KonamikU emulates")
                    null
                } else {
                    chain.proceed()
                }
            }
        }.onFailure { e ->
            Log.w("KonamikU", "MIUI swipe-card hook unavailable: ${e.message}")
        }
    }

    @Synchronized
    private fun updateNativeFelicaState(on: Boolean) {
        if (!on && !pmmInjected) return
        if (!ensureNativeLoaded(pmmUserEnabled ?: isPmmEnabled())) return
        runCatching {
            val listenOnly = on && Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM
            val routing = PmmState.fromCode(nativeSetFelicaState(on, listenOnly))
            val discover = PmmState.fromCode(nativeDiscoverHooked())
            Log.i("KonamikU", "HCE-F active=$on, routing hook $routing, discover hook $discover")
        }.onFailure { e ->
            Log.w("KonamikU", "nativeSetFelicaState failed: ${e.message}")
        }
    }

    enum class PmmState(val code: Int) {
        NOT_ATTEMPTED(0),
        INSTALLED(1),
        WAITING_NCI(2),
        NO_SYMBOL(3),
        HOOK_FAILED(4),
        JNI_UNAVAILABLE(5);

        companion object {
            fun fromCode(code: Int): PmmState =
                entries.firstOrNull { it.code == code } ?: NOT_ATTEMPTED
        }
    }

    /** Callers run on the main thread, binder threads and receivers; one at a time. */
    @Synchronized
    private fun ensurePmm() {
        refreshLogLevel()
        val enabled = isPmmEnabled()

        if (pmmUserEnabled != enabled) {
            pmmUserEnabled = enabled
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

        if (!ensureNativeLoaded(enabled)) {
            pmmState = PmmState.JNI_UNAVAILABLE
            sendHookedBroadcast(nfcContext(), false)
            return
        }

        val state = tryInstallPmmHook()
        if (state != pmmState) {
            pmmState = state
            sendHookedBroadcast(nfcContext(), state == PmmState.INSTALLED)
        }
    }

    private fun sendHookedBroadcast(ctx: Context?, pmmOk: Boolean) {
        val context = ctx ?: return
        val token = readNonce() ?: return
        val tlvSnapshot = if (pmmInjected) runCatching { nativeGetLastPmmSnapshot() }.getOrNull() else null
        context.sendBroadcast(
            Intent("org.cf0x.konamiku.ACTION_NFC_HOOKED")
                .setPackage(KONAMIKU_PKG)
                .putExtra("pmmtool_active", pmmOk)
                .putExtra("pmmtool_state", pmmState.code)
                .putExtra("tlv_snapshot", tlvSnapshot)
                .putExtra("token", token)
        )
    }

    /** Loads a native library from this module's APK/lib directory into the host process. */
    private fun loadModuleNativeLibrary(libName: String): Boolean {
        if (runCatching { System.loadLibrary(libName) }.isSuccess) {
            return true
        }
        // The cached module ApplicationInfo goes stale after an app update while the
        // NFC process keeps running: its APK/native dir points at the deleted install.
        // Query the package manager for the current paths as a fallback.
        val appInfos = listOfNotNull(
            runCatching { getModuleApplicationInfo() }.getOrNull(),
            currentModuleAppInfo()
        ).distinctBy { it.sourceDir to it.nativeLibraryDir }
        val moduleLoader = KonamikuModule::class.java.classLoader
        val soName = "lib$libName.so"
        val paths = appInfos.flatMap { info ->
            listOfNotNull(
                info.nativeLibraryDir?.takeIf { it.isNotBlank() }?.let { "$it/$soName" },
                info.sourceDir?.takeIf { it.isNotBlank() }?.let { "$it!/lib/arm64-v8a/$soName" }
            )
        }.distinct().filter { nativePathExists(it) }

        val nativeLoadMethod = runCatching {
            Runtime::class.java.getDeclaredMethod(
                "nativeLoad", String::class.java, ClassLoader::class.java
            ).apply { isAccessible = true }
        }.getOrNull()

        for (path in paths) {
            if (nativeLoadMethod != null &&
                runCatching { nativeLoadMethod.invoke(Runtime.getRuntime(), path, moduleLoader) }.isSuccess
            ) {
                return true
            }
            if (runCatching { System.load(path) }.isSuccess) {
                return true
            }
        }
        Log.critical("KonamikU", "Failed to load native library $soName (paths=$paths)")
        return false
    }

    /** Resolves the module's current install paths via the host package manager. */
    @Suppress("DEPRECATION")
    private fun currentModuleAppInfo(): ApplicationInfo? = runCatching {
        val ctx = nfcContext() ?: return@runCatching null
        if (Build.VERSION.SDK_INT >= 33) {
            ctx.packageManager.getApplicationInfo(
                KONAMIKU_PKG, PackageManager.ApplicationInfoFlags.of(0)
            )
        } else {
            ctx.packageManager.getApplicationInfo(KONAMIKU_PKG, 0)
        }
    }.getOrNull()

    /** Checks a native library path, either a plain file or an entry inside the module APK. */
    private fun nativePathExists(path: String): Boolean {
        val sep = path.indexOf("!/")
        return if (sep < 0) {
            runCatching { File(path).isFile }.getOrDefault(false)
        } else {
            val apk = path.substring(0, sep)
            val entry = path.substring(sep + 2)
            runCatching { ZipFile(apk).use { it.getEntry(entry) != null } }.getOrDefault(false)
        }
    }

    /**
     * Loads libpmm once, for PMm, discovery and routing hooks. JNI_OnLoad already installs the PMm
     * hook with patching on, so the user's PMm setting is applied right after loading.
     */
    private fun ensureNativeLoaded(pmmEnabled: Boolean): Boolean {
        if (pmmInjected) return true
        if (!injectPmmtool()) return false
        pmmInjected = true
        pmmUserEnabled = pmmEnabled
        runCatching { nativeSetPmmEnabled(pmmEnabled) }
            .onFailure { Log.w("KonamikU", "nativeSetPmmEnabled failed: ${it.message}") }
        return true
    }

    private fun injectPmmtool(): Boolean {
        if (!loadModuleNativeLibrary("pmm")) return false
        runCatching { nativePmmHooked() }.onFailure { e ->
            Log.critical("KonamikU", "nativePmmHooked unavailable: ${e.message}")
            return false
        }
        runCatching { nativeSetLogLevel(Log.current().code) }.ignore()
        return true
    }

    private fun tryInstallPmmHook(): PmmState = runCatching {
        PmmState.fromCode(nativePmmHooked())
    }.getOrElse { e ->
        Log.critical("KonamikU", "nativePmmHooked unavailable: ${e.message}")
        PmmState.NOT_ATTEMPTED
    }

    /**
     * Called by libpmm from inside the dlopen of an NCI library when the hook
     * state changes there (WAITING_NCI -> INSTALLED, the usual case). The
     * linker lock is held at that point, so only queue the report.
     */
    @Suppress("unused")
    private fun onNativePmmState(code: Int) {
        Log.i("KonamikU", "native PMm state -> ${PmmState.fromCode(code)}")
        Handler(Looper.getMainLooper()).post { ensurePmm() }
    }

    private external fun nativePmmHooked(): Int
    private external fun nativeSetPmmEnabled(enabled: Boolean)
    private external fun nativeSetLogLevel(level: Int)
    private external fun nativeSetFelicaState(active: Boolean, listenOnly: Boolean): Int
    private external fun nativeDiscoverHooked(): Int
    private external fun nativeGetLastPmmSnapshot(): String?
}
