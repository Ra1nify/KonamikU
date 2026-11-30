package org.cf0x.konamiku.xposed

import android.content.ComponentName
import android.content.Context
import android.nfc.NfcAdapter
import android.nfc.cardemulation.NfcFCardEmulation
import org.cf0x.konamiku.util.KonamikuLog as Log
import org.cf0x.konamiku.nfc.EmuCard

object NfcHookProber {
    private const val TAG = "KonamikU-Prober"

    /**
     * Probes whether the isValidSystemCode hook is live by asking the NFC
     * process to validate a code stock Android always rejects ("FFFF").
     *
     * registerSystemCodeForService() stores a single dynamic System Code per
     * service, so testing with FFFF would overwrite the user's real 88B4
     * registration and unregister() would then delete it entirely. Save the
     * current code first and restore it after the probe.
     */
    fun probe(context: Context): Boolean {
        val adapter = NfcAdapter.getDefaultAdapter(context) ?: return false
        val emulation = runCatching { NfcFCardEmulation.getInstance(adapter) }.getOrNull()
            ?: return false
        val component = ComponentName(context, EmuCard::class.java)

        val previousCode = runCatching { emulation.getSystemCodeForService(component) }
            .getOrNull()

        return runCatching {
            val ok = emulation.registerSystemCodeForService(component, "FFFF")
            // Restore the real registration regardless of the probe result.
            // A rejected FFFF leaves the original untouched; an accepted one
            // must be removed and the original code written back.
            runCatching {
                emulation.unregisterSystemCodeForService(component)
                if (!previousCode.isNullOrBlank() && !previousCode.equals("NULL", true)) {
                    emulation.registerSystemCodeForService(component, previousCode)
                    Log.i(TAG, "Restored System Code $previousCode after probe")
                }
            }.onFailure { e -> Log.w(TAG, "Failed to restore System Code: ${e.message}") }
            ok
        }.getOrDefault(false)
    }
}
