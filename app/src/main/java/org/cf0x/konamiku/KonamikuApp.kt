package org.cf0x.konamiku

import android.app.Application
import android.content.Context
import android.os.Build
import org.cf0x.konamiku.util.KonamikuLog as Log
import io.github.libxposed.service.HookedTarget
import io.github.libxposed.service.XposedService
import io.github.libxposed.service.XposedServiceHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.cf0x.konamiku.data.AppDataStore
import org.cf0x.konamiku.data.AppLocale
import org.cf0x.konamiku.system.PmmConfigProvider
import org.cf0x.konamiku.system.UpdateManager
import org.cf0x.konamiku.util.applyLocale
import org.cf0x.konamiku.util.ignore
import org.cf0x.konamiku.xposed.KonamikuModule
import org.cf0x.konamiku.xposed.NfcHookReceiver
import org.cf0x.konamiku.xposed.XposedActivationState
import org.cf0x.konamiku.xposed.XposedState

class KonamikuApp : Application(), XposedServiceHelper.OnServiceListener {

    companion object {
        private const val TAG = "KonamikU"
        private const val NFC_PROCESS = "com.android.nfc"

        @Volatile private var boundService: XposedService? = null

        /** Re-queries the bound framework for current hook targets. */
        fun refreshXposedStatus(context: Context): Boolean {
            val service = boundService ?: return false
            evaluateService(context, service)
            return true
        }

        private fun evaluateService(context: Context, service: XposedService) {
            runCatching {
                XposedState.frameworkName    = service.frameworkName
                XposedState.frameworkVersion = service.frameworkVersion
            }.onFailure { Log.w(TAG, "Cannot read framework identity: ${it.message}") }

            val target = runCatching {
                service.getRunningTargets().firstOrNull { it.processName == NFC_PROCESS }
            }.onFailure {
                Log.w(TAG, "Cannot query running targets: ${it.message}")
            }.getOrNull()
            // STALE means the NFC process still runs code from the pre-update APK.
            // Its native hooks cannot be hot-reloaded safely, so restart is required.
            val upToDate = target?.state == HookedTarget.State.UP_TO_DATE
            XposedState.activationState = if (upToDate) XposedActivationState.ACTIVE
                                          else XposedActivationState.NEEDS_RESTART
            if (upToDate) {
                XposedState.markFrameworkConfirmed()
                if (!XposedState.flushPendingPmmState()) {
                    XposedState.pmmState = NfcHookReceiver.loadPersistedPmmState(context)
                }
                NfcHookReceiver.persist(context, XposedState.pmmState)
            } else {
                XposedState.pmmState = KonamikuModule.PmmState.NOT_ATTEMPTED
            }
            Log.i(TAG, "Xposed state=${XposedState.activationState} target=${target?.state} loadedVersion=${target?.loadedVersionCode}")
        }
    }

    /**
     * Application-scoped worker for writes that must not block startup.
     *
     * Application.onCreate runs on the main thread before the first frame, so
     * anything awaited there is pure startup latency. Reads whose value is
     * needed immediately (the locale, used to configure resources before the
     * first screen) still block once, but every write is fire-and-forget.
     */
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()

        val dataStore = AppDataStore(this)

        // Logging is opt-in. Read the persisted level synchronously here so
        // nothing logs before the gate is set, then mirror it into the file the
        // Xposed module queries across processes.
        runCatching {
            runBlocking {
                val stored = dataStore.logLevel.first()
                org.cf0x.konamiku.util.KonamikuLog.setLevel(stored)
                if (!getSharedPreferences(PmmConfigProvider.PREFS_NAME, MODE_PRIVATE)
                        .contains(PmmConfigProvider.KEY_LOG_LEVEL)) {
                    PmmConfigProvider.writeLogLevel(this@KonamikuApp, stored.code)
                }
            }
        }.ignore()

        // Runtime snapshots reset here; the persisted active card does NOT.
        // HCE-F routing lives in com.android.nfc and survives our process being
        // killed, so clearing activeCardId would show a stopped card while the
        // system still routes to it. It also raced with intent-driven
        // auto-activation on the next frame.
        XposedState.reset()
        boundService = null
        appScope.launch {
            val interval = dataStore.updateInterval.first()
            UpdateManager.schedule(this@KonamikuApp, interval)
        }

        // First run of a new install: the provider has no mirrored value yet.
        // Seed it from DataStore synchronously so an NFC query before the
        // settings screen is ever opened still sees the user's choice.
        runCatching {
            runBlocking {
                val stored = dataStore.pmmEnabled.first()
                val prefs = getSharedPreferences(PmmConfigProvider.PREFS_NAME, MODE_PRIVATE)
                if (!prefs.contains(PmmConfigProvider.KEY_PMM_ENABLED)) {
                    PmmConfigProvider.writePersisted(this@KonamikuApp, stored)
                }
            }
        }.ignore()

        // Sync with system per-app language (API 33+). If the user changed it via
        // system Settings → Apps → Language, our DataStore should follow.
        val systemTag = if (Build.VERSION.SDK_INT >= 33) {
            runCatching {
                val lm = getSystemService(android.app.LocaleManager::class.java) ?: return@runCatching ""
                lm.applicationLocales.toLanguageTags()
            }.getOrDefault("")
        } else ""

        val effectiveTag = if (systemTag.isNotBlank()) {
            val matched = AppLocale.fromSystemTag(systemTag)
            if (matched != null) appScope.launch { dataStore.saveAppLocale(matched) }
            systemTag
        } else {
            // The stored locale decides which resources load for the first
            // screen, so this one read has to complete before applyLocale().
            runCatching {
                runBlocking { dataStore.appLocale.first().tag }
            }.getOrDefault(AppLocale.EN_US.tag)
        }

        applyLocale(effectiveTag)

        XposedServiceHelper.registerListener(this)
    }

    override fun onServiceBind(service: XposedService) {
        // Wrapped whole: this is a framework callback, and an exception thrown
        // out of it aborts the bind rather than just losing one status field.
        // Individual calls are still guarded so a partial failure keeps
        // whatever did work.
        boundService = service
        evaluateService(this, service)
        if (XposedState.activationState != XposedActivationState.ACTIVE) {
            // After an app update the framework may only report the target as
            // up to date a moment after bind; retry before asking for a restart.
            appScope.launch {
                repeat(5) {
                    delay(1000)
                    if (boundService !== service) return@launch
                    evaluateService(this@KonamikuApp, service)
                    if (XposedState.activationState == XposedActivationState.ACTIVE) return@launch
                }
            }
        }
        Log.i(TAG, "Bound: state=${XposedState.activationState}")
    }

    override fun onServiceDied(service: XposedService) {
        if (boundService === service) boundService = null
        XposedState.reset()
    }
}
