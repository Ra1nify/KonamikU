package org.cf0x.konamiku.notification

import android.content.Intent
import android.nfc.NfcAdapter
import android.nfc.cardemulation.NfcFCardEmulation
import android.os.Bundle
import org.cf0x.konamiku.util.KonamikuLog as Log
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.cf0x.konamiku.data.AppDataStore
import org.cf0x.konamiku.data.EmuMode
import org.cf0x.konamiku.data.JsonManager
import org.cf0x.konamiku.nfc.EmuCard
import org.cf0x.konamiku.nfc.updateHceRegistration

/**
 * Transparent host for actions that change HCE-F registration, and for
 * restoring the registration after the NFC process restarts.
 *
 * NfcFCardEmulation.enableService() needs a foreground Activity; a
 * BroadcastReceiver cannot satisfy that. Replacing NFCID2/System Code also
 * disables the foreground service, so the full disable -> register -> enable
 * sequence has to run here. The activity finishes immediately afterwards.
 */
class NfcActionActivity : ComponentActivity() {

    companion object {
        private const val TAG = "KonamikU-NfcAction"
        const val ACTION_RESTORE_REGISTRATION =
            "org.cf0x.konamiku.ACTION_RESTORE_REGISTRATION"
        /** Swipe-dismiss: deactivate HCE-F but skip notification cancel (avoids a delete-intent loop). */
        const val ACTION_DEACTIVATE_FROM_DISMISS =
            "org.cf0x.konamiku.ACTION_DEACTIVATE_FROM_DISMISS"
    }

    private var pending: Intent? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pending = intent
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // A reused Activity receives the new action here, not in onCreate().
        pending = intent
    }

    override fun onResume() {
        super.onResume()
        val action = pending ?: run { finish(); return }
        pending = null

        lifecycleScope.launch(Dispatchers.IO) {
            try {
                when (action.action) {
                    LiveUpdateManager.ACTION_TOGGLE_ACTIVATE -> deactivate()
                    LiveUpdateManager.ACTION_TOGGLE_MODE -> toggleMode()
                    LiveUpdateManager.ACTION_NEXT_CARD -> nextCard()
                    ACTION_RESTORE_REGISTRATION -> restoreRegistration()
                    ACTION_DEACTIVATE_FROM_DISMISS -> deactivate(cancelNotification = false)
                }
            } finally {
                withContext(Dispatchers.Main) { finish() }
            }
        }
    }

    private suspend fun deactivate(cancelNotification: Boolean = true) {
        val dataStore = AppDataStore(this)
        runCatching {
            NfcAdapter.getDefaultAdapter(this)?.let { adapter ->
                NfcFCardEmulation.getInstance(adapter)?.disableService(this)
            }
        }
        dataStore.saveActiveCardId(null)
        EmuCard.invalidateCard()
        if (cancelNotification) LiveUpdateManager.cancel(this)
    }

    /** Re-register the active card after com.android.nfc was killed/restarted. */
    private suspend fun restoreRegistration() {
        val dataStore = AppDataStore(this)
        val activeId = dataStore.activeCardId.first() ?: return
        val card = withContext(Dispatchers.IO) { JsonManager(this@NfcActionActivity).loadCards() }
            .find { it.id == activeId } ?: return
        val ok = updateHceRegistration(this, card.idm, card.emuMode, this)
        Log.i(TAG, "restoreRegistration -> $ok")
        if (!ok) {
            dataStore.saveActiveCardId(null)
            EmuCard.invalidateCard()
            LiveUpdateManager.cancel(this)
        }
    }

    private suspend fun toggleMode() {
        val dataStore = AppDataStore(this)
        val jsonManager = JsonManager(this)
        val activeId = dataStore.activeCardId.first() ?: return
        val active = withContext(Dispatchers.IO) { jsonManager.loadCards() }
            .find { it.id == activeId } ?: return
        val previous = active.emuMode
        val next = when (previous) {
            EmuMode.NORMAL -> EmuMode.COMPAT
            EmuMode.COMPAT -> EmuMode.NATIVE
            EmuMode.NATIVE -> EmuMode.NORMAL
        }

        withContext(Dispatchers.IO) {
            jsonManager.updateCards { list ->
                list.map { if (it.id == active.id) it.copy(emuMode = next) else it }
            }
        }
        dataStore.saveEmuMode(next)
        val ok = updateHceRegistration(this, active.idm, next, this)
        Log.i(TAG, "toggleMode -> $next, registration=$ok")
        if (!ok) {
            // Roll back data and notification; otherwise the UI claims a mode
            // that the NFC stack never registered.
            withContext(Dispatchers.IO) {
                jsonManager.updateCards { list ->
                    list.map { if (it.id == active.id) it.copy(emuMode = previous) else it }
                }
            }
            dataStore.saveEmuMode(previous)
            EmuCard.invalidateCard()
            LiveUpdateManager.cancel(this)
            return
        }
        LiveUpdateManager.postActive(this, active.name, next)
    }

    private suspend fun nextCard() {
        val dataStore = AppDataStore(this)
        val jsonManager = JsonManager(this)
        val cards = withContext(Dispatchers.IO) { jsonManager.loadCards() }
        if (cards.isEmpty()) return
        val previousId = dataStore.activeCardId.first()
        val previousMode = dataStore.emuMode.first()
        val currentIndex = cards.indexOfFirst { it.id == previousId }
        val next = cards[(currentIndex + 1) % cards.size]

        dataStore.saveActiveCardId(next.id)
        dataStore.saveEmuMode(next.emuMode)
        val ok = updateHceRegistration(this, next.idm, next.emuMode, this)
        Log.i(TAG, "nextCard -> ${next.name}, registration=$ok")
        if (!ok) {
            dataStore.saveActiveCardId(previousId)
            dataStore.saveEmuMode(previousMode)
            EmuCard.invalidateCard()
            LiveUpdateManager.cancel(this)
            return
        }
        LiveUpdateManager.postActive(this, next.name, next.emuMode)
    }
}
