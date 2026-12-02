package org.cf0x.konamiku.xposed

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import org.cf0x.konamiku.nfc.NfcDiagStore
import org.cf0x.konamiku.system.PmmConfigProvider
import org.cf0x.konamiku.util.KonamikuLog as Log

/**
 * Receives the "hook is live" ping from the Xposed module.
 *
 * The sender is the module running inside `com.android.nfc`, which has a
 * different uid and signing certificate than us, so the manifest cannot
 * restrict who delivers this action. Two guards make it trustworthy:
 *
 *  - a nonce the module can only read through our UID-restricted provider, and
 *  - the Xposed framework's own confirmation that our module is loaded for
 *    com.android.nfc, which is authoritative and cannot be faked.
 */
class NfcHookReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_NFC_HOOKED) return

        // Older module builds sent only the boolean; fall back to it when the
        // richer state is absent so an upgraded app still reads an older hook.
        val state = if (intent.hasExtra(EXTRA_PMM_STATE)) {
            KonamikuModule.PmmState.fromCode(intent.getIntExtra(EXTRA_PMM_STATE, 0))
        } else if (intent.getBooleanExtra("pmmtool_active", false)) {
            KonamikuModule.PmmState.INSTALLED
        } else {
            KonamikuModule.PmmState.NOT_ATTEMPTED
        }
        Log.i("KonamikU", "NFC hook ping — pmm=$state")

        // The module reads this nonce from our provider, whose query is limited
        // to the NFC process UID. A third-party app cannot obtain it, so a
        // matching token proves the ping came from our module.
        if (intent.getStringExtra("token") != PmmConfigProvider.NONCE) {
            Log.w("KonamikU", "Ignoring unauthenticated hook ping")
            return
        }

        // This action cannot be authenticated (the sender is com.android.nfc,
        // a different uid and certificate), so the ping is only honoured once
        // the Xposed framework has confirmed our module is loaded there.
        // Without that gate any app could broadcast this and flip pmmActive,
        // which is half of the condition that unlocks NORMAL/COMPAT mode.
        if (!XposedState.frameworkConfirmed) {
            // Keep it: the module reports transitions only, so this ping will
            // not be repeated. KonamikuApp applies it when the bind completes.
            Log.w("KonamikU", "Queuing hook ping: framework has not confirmed the module")
            XposedState.queuePmmState(state)
            return
        }

        XposedState.pmmState = state
        XposedState.activationState = XposedActivationState.ACTIVE
        NfcDiagStore.updateTlvSnapshot(intent.getStringExtra("tlv_snapshot"))

        persist(context, state)
    }

    companion object {
        const val ACTION_NFC_HOOKED = "org.cf0x.konamiku.ACTION_NFC_HOOKED"
        const val EXTRA_PMM_STATE = "pmmtool_state"

        fun persist(context: Context, state: KonamikuModule.PmmState) {
            context.getSharedPreferences("KonamikU_xposed", Context.MODE_PRIVATE)
                .edit()
                .putBoolean("pmmtool_active", state == KonamikuModule.PmmState.INSTALLED)
                .putInt("pmmtool_state", state.code)
                .apply()
        }

        fun loadPersistedPmmState(context: Context): KonamikuModule.PmmState {
            val prefs = context.getSharedPreferences("KonamikU_xposed", Context.MODE_PRIVATE)
            return if (prefs.contains("pmmtool_state")) {
                KonamikuModule.PmmState.fromCode(prefs.getInt("pmmtool_state", 0))
            } else if (prefs.getBoolean("pmmtool_active", false)) {
                KonamikuModule.PmmState.INSTALLED
            } else {
                KonamikuModule.PmmState.NOT_ATTEMPTED
            }
        }
    }
}
