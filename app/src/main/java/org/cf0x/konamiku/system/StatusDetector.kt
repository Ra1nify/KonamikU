package org.cf0x.konamiku.system

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.nfc.NfcAdapter
import android.nfc.cardemulation.CardEmulation
import android.nfc.cardemulation.NfcFCardEmulation
import android.os.SystemClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.cf0x.konamiku.xposed.KonamikuModule
import org.cf0x.konamiku.xposed.XposedActivationState
import org.cf0x.konamiku.xposed.XposedState
import java.util.concurrent.TimeUnit

object StatusDetector {

    data class HardwareStatus(
        val hasNfc: Boolean,
        val hcefSupported: Boolean,
        val nfcEnabled: Boolean
    )

    fun detectHardware(context: Context): HardwareStatus {
        val adapter = NfcAdapter.getDefaultAdapter(context)
        return HardwareStatus(
            hasNfc        = adapter != null,
            hcefSupported = context.packageManager.hasSystemFeature(
                PackageManager.FEATURE_NFC_HOST_CARD_EMULATION_NFCF
            ),
            nfcEnabled    = adapter?.isEnabled ?: false
        )
    }

    private const val ROOT_CACHE_TTL_MS = 15_000L
    @Volatile
    private var cachedRootStatus: RootStatus? = null
    @Volatile
    private var cachedRootAtElapsedMs: Long = 0L

    enum class RootProvider { UNKNOWN, MAGISK, KERNELSU, APATCH }

    fun isRootCached(): Boolean = cachedRootStatus?.available ?: false

    data class RootStatus(
        val available: Boolean,
        val provider: RootProvider = RootProvider.UNKNOWN,
        val version: String? = null,
        val nfcPid: Int? = null,
        val nfcChip: String? = null
    )

    data class NfcStatus(
        val rfEnabled: Boolean,
        val hcefSupported: Boolean,
        val hcefRuntimeOk: Boolean,
        val defaultPaymentIsUs: Boolean,
        val defaultPaymentLabel: String,
        /** Hidden-API fallback status (null = bridge unavailable). */
        val hiddenApi: HiddenApiNfcChecker.NfcHiddenApiResult? = null
    )

    data class XposedStatus(
        val active: Boolean,
        val needsRestart: Boolean,
        val provider: String,
        val pmmActive: Boolean,
        /** Why the PMm hook is or is not live; drives the detail label. */
        val pmmState: KonamikuModule.PmmState = KonamikuModule.PmmState.NOT_ATTEMPTED
    )

    data class AllStatus(
        val nfc: NfcStatus,
        val xposed: XposedStatus,
        val root: RootStatus = RootStatus(available = false)
    )

    suspend fun detectAll(context: Context, forceRefreshRoot: Boolean = false): AllStatus = withContext(Dispatchers.IO) {
        coroutineScope {
            val nfcDeferred    = async { detectNfc(context) }
            val xposedDeferred = async { detectXposed() }
            val rootDeferred   = async { detectRoot(forceRefresh = forceRefreshRoot) }
            AllStatus(
                nfc    = nfcDeferred.await(),
                xposed = xposedDeferred.await(),
                root   = rootDeferred.await()
            )
        }
    }

    fun detectNfc(context: Context): NfcStatus {
        val adapter        = NfcAdapter.getDefaultAdapter(context)
        val rfEnabled      = adapter?.isEnabled ?: false
        val hcefSupported  = context.packageManager.hasSystemFeature(
            PackageManager.FEATURE_NFC_HOST_CARD_EMULATION_NFCF
        )
        val nfcFEmulation  = runCatching {
            adapter?.let { NfcFCardEmulation.getInstance(it) }
        }.getOrNull()
        val hcefRuntimeOk  = nfcFEmulation != null

        val cardEmulation  = runCatching { CardEmulation.getInstance(adapter) }.getOrNull()
        val ourComponent   = ComponentName(context, org.cf0x.konamiku.nfc.DummyPaymentService::class.java)
        val defaultIsUs = runCatching {
            cardEmulation?.isDefaultServiceForCategory(
                ourComponent, CardEmulation.CATEGORY_PAYMENT
            ) ?: false
        }.getOrDefault(false)
        // Do not use reflection for getDefaultServiceForCategory (Hidden API, restricted on Android 14+)
        val defaultLabel = if (defaultIsUs) "KonamikU" else "None"

        // Non-Xposed fallback: check hidden NFC APIs via HiddenApiBypass
        val hiddenApiResult = HiddenApiNfcChecker.checkAll().takeIf {
            it.bridgeAvailable // only attach when the bridge actually works
        }

        return NfcStatus(
            rfEnabled, hcefSupported, hcefRuntimeOk,
            defaultIsUs, defaultLabel,
            hiddenApi = hiddenApiResult
        )
    }

    fun detectXposed(): XposedStatus {
        val state = XposedState.activationState
        val provider = when (state) {
            XposedActivationState.INACTIVE      -> ""
            XposedActivationState.NEEDS_RESTART,
            XposedActivationState.ACTIVE        ->
                "${XposedState.frameworkName} ${XposedState.frameworkVersion}".trim()
        }
        return XposedStatus(
            active       = state == XposedActivationState.ACTIVE,
            needsRestart = state == XposedActivationState.NEEDS_RESTART,
            provider     = provider,
            pmmActive    = XposedState.pmmActive,
            pmmState     = XposedState.pmmState
        )
    }

    suspend fun detectRoot(forceRefresh: Boolean = false): RootStatus = withContext(Dispatchers.IO) {
        val now = SystemClock.elapsedRealtime()
        val cached = cachedRootStatus
        if (!forceRefresh && cached != null && now - cachedRootAtElapsedMs <= ROOT_CACHE_TTL_MS) {
            return@withContext cached
        }

        val status = probeRootSingleShell()
        cachedRootStatus = status
        cachedRootAtElapsedMs = SystemClock.elapsedRealtime()
        status
    }

    /** Probes su, root manager, version, com.android.nfc PID, and NFC device node in one shell call. */
    private fun probeRootSingleShell(): RootStatus = runCatching {
        val script = "id; echo '---'; ls /data/adb/ 2>/dev/null; echo '---'; " +
            "for d in magiskd ksud apd; do pgrep -x \"\$d\" >/dev/null 2>&1 && echo \"\$d\"; done; echo '---'; " +
            "for b in magisk /data/adb/ksu/bin/ksud ksud /data/adb/ap/bin/apd apd; do " +
            "command -v \"\$b\" >/dev/null 2>&1 && { \"\$b\" -v 2>/dev/null || \"\$b\" -V 2>/dev/null; break; }; done; echo '---'; " +
            "pidof com.android.nfc 2>/dev/null || pgrep -x com.android.nfc 2>/dev/null; echo '---'; " +
            "getprop persist.sys.nfc.chip_name 2>/dev/null; " +
            "ls /dev/*nfc* /dev/*nci* /dev/pn544 /dev/sn100* /dev/st21* /dev/bcm2079x* 2>/dev/null | head -n 1; " +
            "getprop ro.hardware.nfc_nci 2>/dev/null; true"
        val proc = ProcessBuilder("su", "-c", script)
            .redirectErrorStream(true)
            .start()
        val outputBuf = StringBuilder()
        val reader = Thread {
            runCatching {
                proc.inputStream.bufferedReader().use { outputBuf.append(it.readText()) }
            }
        }.apply { isDaemon = true; start() }

        val finished = proc.waitFor(4000, TimeUnit.MILLISECONDS)
        if (!finished) {
            proc.destroyForcibly()
            return RootStatus(available = false, provider = RootProvider.UNKNOWN)
        }
        reader.join(1000)

        val sections = outputBuf.toString().split("---")
        val idSection = sections.getOrNull(0).orEmpty()
        val adbEntries = sections.getOrNull(1).orEmpty().lines().map { it.trim() }.filter { it.isNotBlank() }
        val daemonEntries = sections.getOrNull(2).orEmpty().lines().map { it.trim() }.filter { it.isNotBlank() }
        val versionRaw = sections.getOrNull(3).orEmpty().lineSequence().map { it.trim() }.firstOrNull { it.isNotBlank() }
        val pidRaw = sections.getOrNull(4).orEmpty().trim().split(Regex("\\s+")).firstOrNull()?.toIntOrNull()
        val chipRaw = sections.getOrNull(5).orEmpty().lineSequence()
            .map { it.trim().removePrefix("/dev/") }
            .firstOrNull { it.isNotBlank() }

        val available = proc.exitValue() == 0 && "uid=0" in idSection
        val dirProvider = when {
            "magisk" in adbEntries -> RootProvider.MAGISK
            "ksu" in adbEntries -> RootProvider.KERNELSU
            "ap" in adbEntries -> RootProvider.APATCH
            else -> RootProvider.UNKNOWN
        }
        val procProvider = when {
            "magiskd" in daemonEntries -> RootProvider.MAGISK
            "ksud" in daemonEntries -> RootProvider.KERNELSU
            "apd" in daemonEntries -> RootProvider.APATCH
            else -> RootProvider.UNKNOWN
        }
        val provider = when {
            dirProvider != RootProvider.UNKNOWN -> dirProvider
            procProvider != RootProvider.UNKNOWN -> procProvider
            else -> RootProvider.UNKNOWN
        }
        val cleanVersion = versionRaw
            ?.replace(Regex("^(ksud|apd|magisk)\\s*", RegexOption.IGNORE_CASE), "")
            ?.replace(Regex(":(?![^()]*\\)).*$"), "")
            ?.trim()
            ?.takeIf { it.isNotBlank() }

        RootStatus(
            available = available,
            provider = provider,
            version = cleanVersion,
            nfcPid = pidRaw,
            nfcChip = chipRaw
        )
    }.getOrDefault(RootStatus(available = false, provider = RootProvider.UNKNOWN))
}
