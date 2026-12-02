package org.cf0x.konamiku

import android.app.Application
import android.os.Build
import org.cf0x.konamiku.util.KonamikuLog as Log
import io.github.libxposed.service.XposedService
import io.github.libxposed.service.XposedServiceHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.cf0x.konamiku.data.AppDataStore
import org.cf0x.konamiku.data.AppLocale
import org.cf0x.konamiku.system.PmmConfigProvider
import org.cf0x.konamiku.system.UpdateManager
import org.cf0x.konamiku.util.applyLocale
import org.cf0x.konamiku.xposed.KonamikuModule
import org.cf0x.konamiku.xposed.NfcHookReceiver
import org.cf0x.konamiku.xposed.XposedActivationState
import org.cf0x.konamiku.xposed.XposedState

class KonamikuApp : Application(), XposedServiceHelper.OnServiceListener {

    private companion object {
        private const val TAG = "KonamikU"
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
        }

        // Runtime snapshots reset here; the persisted active card does NOT.
        // HCE-F routing lives in com.android.nfc and survives our process being
        // killed, so clearing activeCardId would show a stopped card while the
        // system still routes to it. It also raced with intent-driven
        // auto-activation on the next frame.
        XposedState.reset()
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
        }

        // Sync with system per-app language (API 33+). If the user changed it via
        // system Settings → Apps → Language, our DataStore should follow.
        val systemTag = if (Build.VERSION.SDK_INT >= 33) {
            runCatching {
                val lm = getSystemService(android.app.LocaleManager::class.java) ?: return@runCatching ""
                lm.applicationLocales.toLanguageTags() ?: ""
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
        // Individual calls below are still guarded so a partial failure keeps
        // whatever did work.
        runCatching {
            XposedState.frameworkName    = service.frameworkName
            XposedState.frameworkVersion = service.frameworkVersion
        }.onFailure { Log.w(TAG, "Cannot read framework identity: ${it.message}") }

        val hooked = runCatching<Boolean> {
            service.getRunningTargets().any { it.processName == "com.android.nfc" }
        }.getOrDefault(false)

        XposedState.activationState = if (hooked) XposedActivationState.ACTIVE
                                      else XposedActivationState.NEEDS_RESTART
        // Authoritative confirmation from the framework, not from a broadcast.
        // NfcHookReceiver only trusts its ping once this is set.
        if (hooked) {
            XposedState.markFrameworkConfirmed()
            // Restore persisted PMm state when com.android.nfc was already alive and did not re-ping.
            if (!XposedState.flushPendingPmmState()) {
                XposedState.pmmState = NfcHookReceiver.loadPersistedPmmState(this)
            }
            NfcHookReceiver.persist(this, XposedState.pmmState)
        } else {
            // Never show a stale "PMm installed" alongside NEEDS_RESTART.
            XposedState.pmmState = KonamikuModule.PmmState.NOT_ATTEMPTED
        }

        Log.i(TAG, "Bound: state=${XposedState.activationState} hooked=$hooked")
    }

    override fun onServiceDied(service: XposedService) {
        XposedState.reset()
    }
}
