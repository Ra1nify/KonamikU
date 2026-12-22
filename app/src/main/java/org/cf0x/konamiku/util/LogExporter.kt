package org.cf0x.konamiku.util

import android.content.ComponentName
import android.content.Context
import android.nfc.NfcAdapter
import android.nfc.cardemulation.NfcFCardEmulation
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.cf0x.konamiku.data.AppDataStore
import org.cf0x.konamiku.data.loadActiveCard
import org.cf0x.konamiku.nfc.EmuCard
import org.cf0x.konamiku.nfc.NfcDiagStore
import org.cf0x.konamiku.system.StatusDetector
import java.io.OutputStream
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Formats redacted runtime/environment diagnostics and exports diagnostic ZIP bundles.
 *
 * Sensitive card bytes (IDm/NFCID2, SPAD0, and arbitrary 16/32-hex identifiers) are always
 * masked before writing to logs or exported files.
 */
object LogExporter {

    private const val TAG = "KonamikU-Env"
    private const val MAX_LOGCAT_LINES = 2000

    fun suggestedZipFileName(): String {
        val ts = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
        return "konamiku-logs-$ts.zip"
    }

    /** Logs a compact environment snapshot whenever [LogLevel.INFO] or higher is enabled. */
    fun logEnvironmentSnapshot(context: Context, status: StatusDetector.AllStatus) {
        if (KonamikuLog.current().code < LogLevel.INFO.code) return

        val (regSysCode, regNfcid2) = queryRegisteredHcef(context)
        val nfc = status.nfc
        val hidden = nfc.hiddenApi
        val xposed = status.xposed
        val root = status.root

        KonamikuLog.i(
            TAG,
            "Device=${Build.MANUFACTURER} ${Build.MODEL} (${Build.DEVICE}), " +
                "Android=${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})"
        )
        KonamikuLog.i(
            TAG,
            "NFC: rf=${nfc.rfEnabled}, hcefSupported=${nfc.hcefSupported}, " +
                "hcefRuntime=${nfc.hcefRuntimeOk}, defaultPay=${nfc.defaultPaymentIsUs}, " +
                "hiddenBridge=${hidden?.bridgeAvailable}, " +
                "sysCodeValid=${hidden?.systemCodeValid}, nfcid2Valid=${hidden?.nfcid2Valid}, " +
                "regSysCode=$regSysCode, regNfcid2=${KonamikuLog.redactIdm(regNfcid2)}"
        )
        KonamikuLog.i(
            TAG,
            "Xposed: active=${xposed.active}, needsRestart=${xposed.needsRestart}, " +
                "provider=${xposed.provider.ifBlank { "none" }}, " +
                "pmmActive=${xposed.pmmActive}, pmmState=${xposed.pmmState} | " +
                "Root: available=${root.available}, provider=${root.provider}, " +
                "version=${root.version ?: "none"}, nfcPid=${root.nfcPid}, nfcChip=${root.nfcChip ?: "unknown"}"
        )
    }

    suspend fun exportLogsAsZip(context: Context, outputStream: OutputStream) = withContext(Dispatchers.IO) {
        val envText = buildEnvironmentReport(context)
        val appLogsText = buildAppLogsText()
        val diagText = buildNfcDiagText()

        ZipOutputStream(outputStream.buffered()).use { zip ->
            writeZipEntry(zip, "environment.txt", envText)
            writeZipEntry(zip, "app_logs.txt", appLogsText)
            writeZipEntry(zip, "nfc_diag.txt", diagText)
        }
    }

    private fun writeZipEntry(zip: ZipOutputStream, name: String, content: String) {
        zip.putNextEntry(ZipEntry(name))
        zip.write(content.toByteArray(StandardCharsets.UTF_8))
        zip.closeEntry()
    }

    private suspend fun buildEnvironmentReport(context: Context): String {
        val status = StatusDetector.detectAll(context, forceRefreshRoot = true)
        val dataStore = AppDataStore(context)
        val activeCard = runCatching { context.loadActiveCard() }.getOrNull()
        val (regSysCode, regNfcid2) = queryRegisteredHcef(context)

        val pkgInfo = runCatching {
            if (Build.VERSION.SDK_INT >= 33) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    android.content.pm.PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
        }.getOrNull()
        val versionName = pkgInfo?.versionName ?: "unknown"
        val versionCode = pkgInfo?.longVersionCode ?: -1L

        val logLevel = dataStore.logLevel.first()
        val pmmEnabled = dataStore.pmmEnabled.first()
        val force012e = dataStore.devModeOverride012eAvailable.first()
        val designSystem = dataStore.designSystem.first()
        val locale = dataStore.appLocale.first()

        val nfc = status.nfc
        val hidden = nfc.hiddenApi
        val xposed = status.xposed
        val root = status.root

        return buildString {
            val now = SimpleDateFormat("yyyy-MM-dd HH:mm:ss Z", Locale.US).format(Date())
            appendLine("=== KonamikU Diagnostic Environment ===")
            appendLine("Generated: $now")
            appendLine("App Version: $versionName ($versionCode)")
            appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL} (${Build.DEVICE})")
            appendLine("Android: ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})")
            appendLine("ABIs: ${Build.SUPPORTED_ABIS.joinToString()}")
            appendLine()
            appendLine("--- NFC Status ---")
            appendLine("rfEnabled: ${nfc.rfEnabled}")
            appendLine("hcefSupported: ${nfc.hcefSupported}")
            appendLine("hcefRuntimeOk: ${nfc.hcefRuntimeOk}")
            appendLine("defaultPaymentIsUs: ${nfc.defaultPaymentIsUs} (${nfc.defaultPaymentLabel})")
            appendLine("hiddenApiBridgeAvailable: ${hidden?.bridgeAvailable}")
            appendLine("hiddenApiSystemCodeValid(88B4): ${hidden?.systemCodeValid}")
            appendLine("hiddenApiNfcid2Valid(012E): ${hidden?.nfcid2Valid}")
            if (!hidden?.error.isNullOrBlank()) {
                appendLine("hiddenApiError: ${hidden?.error}")
            }
            appendLine("registeredServiceSystemCode: ${regSysCode ?: "null"}")
            appendLine("registeredServiceNfcid2: ${KonamikuLog.redactIdm(regNfcid2)}")
            appendLine()
            appendLine("--- Xposed / PMm Status ---")
            appendLine("active: ${xposed.active}")
            appendLine("needsRestart: ${xposed.needsRestart}")
            appendLine("provider: ${xposed.provider.ifBlank { "none" }}")
            appendLine("version: ${xposed.version.ifBlank { "none" }}")
            appendLine("pmmActive: ${xposed.pmmActive}")
            appendLine("pmmState: ${xposed.pmmState}")
            appendLine()
            appendLine("--- Root Status ---")
            appendLine("available: ${root.available}")
            appendLine("provider: ${root.provider}")
            appendLine("version: ${root.version ?: "none"}")
            appendLine("nfcPid: ${root.nfcPid ?: "none"}")
            appendLine("nfcChip: ${root.nfcChip ?: "unknown"}")
            appendLine()
            appendLine("--- App Settings ---")
            appendLine("logLevel: $logLevel")
            appendLine("pmmEnabled: $pmmEnabled")
            appendLine("devModeOverride012eAvailable: $force012e")
            appendLine("designSystem: $designSystem")
            appendLine("appLocale: $locale")
            appendLine()
            appendLine("--- Active Card (Redacted) ---")
            if (activeCard == null) {
                appendLine("activeCard: none")
            } else {
                val cfg = activeCard.config
                appendLine("idm: ${KonamikuLog.redactIdm(activeCard.card.idm)}")
                appendLine("idmHeadOverride: ${cfg.idmHeadOverride}")
                appendLine("responseFormat: ${cfg.responseFormat}")
                appendLine("issuerDfc: ${cfg.issuerDfc}")
                appendLine("spad0: ${KonamikuLog.redactSpad0(cfg.spad0Hex)}")
                appendLine("activateIcon: ${activeCard.card.activateIcon}")
            }
        }
    }

    private fun buildAppLogsText(): String {
        val buffered = KonamikuLog.dumpBufferedLogs()
        val logcat = runCatching {
            val proc = ProcessBuilder("logcat", "-d", "-v", "threadtime")
                .redirectErrorStream(true)
                .start()
            val lines = proc.inputStream.bufferedReader().useLines { seq ->
                seq.toList().takeLast(MAX_LOGCAT_LINES)
            }
            proc.waitFor()
            if (lines.isEmpty()) "(empty logcat)"
            else KonamikuLog.redactSensitiveHex(lines.joinToString("\n"))
        }.getOrElse { "(logcat unavailable: ${it.message})" }

        return buildString {
            appendLine("=== KonamikuLog Ring Buffer (Redacted) ===")
            appendLine(buffered)
            appendLine()
            appendLine("=== Process Logcat (Redacted, max $MAX_LOGCAT_LINES lines) ===")
            appendLine("Note: Without root, Android only exposes this app UID's logcat entries.")
            appendLine(logcat)
        }
    }

    private fun buildNfcDiagText(): String {
        val snapshot = NfcDiagStore.tlvSnapshot.value
        val frames = NfcDiagStore.frames.value
        return buildString {
            appendLine("=== NCI PMm Snapshot ===")
            appendLine(snapshot ?: "(empty)")
            appendLine()
            appendLine("=== Recent HCE-F Frames (${frames.size}) ===")
            if (frames.isEmpty()) {
                appendLine("(none)")
            } else {
                frames.forEach { f ->
                    val blockList = if (f.blocks.isEmpty()) "none"
                    else f.blocks.joinToString(",") { "0x%02X".format(it) }
                    appendLine("${f.timestamp} cmd=${f.command} responded=${f.responded} blocks=[$blockList]")
                }
            }
        }
    }

    private fun queryRegisteredHcef(context: Context): Pair<String?, String?> = runCatching {
        val adapter = NfcAdapter.getDefaultAdapter(context) ?: return null to null
        val emu = NfcFCardEmulation.getInstance(adapter) ?: return null to null
        val component = ComponentName(context, EmuCard::class.java)
        emu.getSystemCodeForService(component) to emu.getNfcid2ForService(component)
    }.getOrDefault(null to null)
}
