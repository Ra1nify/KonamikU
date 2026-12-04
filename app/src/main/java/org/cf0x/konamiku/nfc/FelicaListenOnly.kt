package org.cf0x.konamiku.nfc

import android.app.Activity
import android.nfc.NfcAdapter
import android.os.Build
import org.cf0x.konamiku.util.KonamikuLog as Log

/**
 * Keeps the NFC controller listening on NFC-F only while a card is active and MainActivity is in front.
 *
 * Phones with HCE services (payment apps, digital keys, nearby sharing...) route ISO-DEP to the host and so
 * answer NFC-A/B polls as well. A reader that polls both A and F, as PN532-style arcade readers do, activates
 * whichever technology answers first; A usually wins and the FeliCa read never happens. Captured on a
 * Xiaomi 25019PNF3C: 24 of 28 activations were ISO-DEP A-listen, reported to the host.
 *
 * `NfcAdapter.setDiscoveryTechnology` (API 35) narrows listening for one activity. `NfcActivityManager`
 * drops it when the activity pauses and re-applies it on resume, so background emulation still listens on
 * every technology. It and `enableReaderMode` exclude each other on the same activity (each throws
 * IllegalStateException while the other is set), so the physical-card scan brackets its reader mode with
 * [suspendForReaderMode] and [resumeAfterReaderMode]. Android 14 and older have no such API; there
 * `KonamikuModule` (LSPosed, in the NFC process) filters RF_DISCOVER instead.
 *
 * Main thread only.
 */
object FelicaListenOnly {

    private const val TAG = "KonamikU-ListenF"

    private var cardActive = false
    private var readerMode = false

    fun setCardActive(activity: Activity, active: Boolean) {
        cardActive = active
        apply(activity)
    }

    /** Call before `enableReaderMode` on [activity]. */
    fun suspendForReaderMode(activity: Activity) {
        readerMode = true
        apply(activity)
    }

    /** Call after `disableReaderMode` on [activity]. */
    fun resumeAfterReaderMode(activity: Activity) {
        readerMode = false
        apply(activity)
    }

    private fun apply(activity: Activity) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return
        if (activity.isDestroyed) return
        val adapter = NfcAdapter.getDefaultAdapter(activity) ?: return
        val listenFOnly = cardActive && !readerMode
        runCatching {
            if (listenFOnly) {
                adapter.setDiscoveryTechnology(activity, NfcAdapter.FLAG_READER_DISABLE, NfcAdapter.FLAG_LISTEN_NFC_PASSIVE_F)
            } else {
                adapter.resetDiscoveryTechnology(activity)
            }
        }.onSuccess {
            Log.i(TAG, if (listenFOnly) "Discovery: listen NFC-F only, polling off" else "Discovery: platform default")
        }.onFailure {
            Log.w(TAG, "Discovery change failed (listenFOnly=$listenFOnly): ${it.javaClass.simpleName}: ${it.message}")
        }
    }
}
