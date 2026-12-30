package org.cf0x.konamiku.nfc

import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.nfc.NfcAdapter
import android.nfc.cardemulation.NfcFCardEmulation
import org.cf0x.konamiku.util.KonamikuLog as Log
import org.cf0x.konamiku.util.ignore
import org.cf0x.konamiku.data.CardEmuConfig

private const val TAG = "KonamikU-NfcUtils"

/**
 * Registers [SYSTEM_CODE_FELICA] (`88B4`) when accepted by the system (e.g. Xposed hook active),
 * falling back to [SYSTEM_CODE_FELICA_FALLBACK] (`4000`) on stock Android so wildcard `FFFF`
 * polling still routes to [EmuCard].
 */
fun registerSystemCodeWithFallback(
    emulation: NfcFCardEmulation,
    component: ComponentName
): Boolean {
    if (emulation.registerSystemCodeForService(component, SYSTEM_CODE_FELICA)) {
        Log.i(TAG, "Registered system code $SYSTEM_CODE_FELICA")
        return true
    }
    val fallbackOk = emulation.registerSystemCodeForService(component, SYSTEM_CODE_FELICA_FALLBACK)
    if (fallbackOk) {
        Log.i(TAG, "System code $SYSTEM_CODE_FELICA rejected; registered fallback $SYSTEM_CODE_FELICA_FALLBACK")
    } else {
        Log.i(TAG, "Failed to register system code $SYSTEM_CODE_FELICA and fallback $SYSTEM_CODE_FELICA_FALLBACK")
    }
    return fallbackOk
}

fun updateHceRegistration(context: Context, idm: String, config: CardEmuConfig, host: Activity? = null): Boolean {
    return runCatching {
        val adapter = NfcAdapter.getDefaultAdapter(context) ?: return false
        val emulation = NfcFCardEmulation.getInstance(adapter) ?: return false
        val component = ComponentName(context, EmuCard::class.java)
        val activeIdm = resolveActiveIdm(idm, config)

        // Re-registering while enabled can be rejected, so cycle the service.
        runCatching { host?.let { emulation.disableService(it) } }.ignore()

        Log.i(
            TAG,
            "registering: idm=${Log.redactIdm(activeIdm)} head=${config.idmHeadOverride} " +
                "format=${config.responseFormat} dfc=${config.issuerDfc} " +
                "spad0=${Log.redactSpad0(config.spad0Hex)} host=${host != null}"
        )
        val idmOk = emulation.setNfcid2ForService(component, activeIdm)
        val sysOk = registerSystemCodeWithFallback(emulation, component)
        val enableOk = if (host != null) {
            runCatching { emulation.enableService(host, component) }
                .onFailure { Log.w(TAG, "enableService failed: ${it.message}") }
                .getOrDefault(false)
        } else {
            Log.d(TAG, "No Activity available; leaving the service enabled")
            true
        }
        Log.i(TAG, "registration result: idm=$idmOk sys=$sysOk enable=$enableOk")

        if (!idmOk || !sysOk || !enableOk) {
            Log.w(TAG, "Registration rejected: idm=$idmOk sys=$sysOk enable=$enableOk (idm=${Log.redactIdm(activeIdm)})")
        }

        // Only swap the card cache when the system actually accepted the new
        // IDm/System Code; otherwise the reader selects one IDm while EmuCard
        // answers with another.
        if (idmOk && sysOk && enableOk) {
            EmuCard.invalidateCard()
        }
        idmOk && sysOk && enableOk
    }.onFailure {
        Log.w(TAG, "updateHceRegistration failed: ${it.message}")
    }.getOrDefault(false)
}
