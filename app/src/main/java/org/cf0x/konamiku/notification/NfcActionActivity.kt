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
 * Transparent host for notification actions that change HCE-F registration.
 *
 * NfcFCardEmulation.enableService() needs an Activity in the foreground; a
 * BroadcastReceiver cannot satisfy that. Replacing NFCID2/System Code also
 * disables the foreground service, so the full disable -> register -> enable
 * sequence has to run here or emulation silently stops after a notification
 * action. The activity finishes immediately after doing the work.
 */
class NfcActionActivity : ComponentActivity() {

    companion object {
        private const val TAG = "KonamikU-NfcAction"
    }

    private var pending: Intent? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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
                }
            } finally {
                withContext(Dispatchers.Main) { finish() }
            }
        }
    }

    private suspend fun deactivate() {
        val dataStore = AppDataStore(this)
        runCatching {
            NfcAdapter.getDefaultAdapter(this)?.let { adapter ->
                NfcFCardEmulation.getInstance(adapter)?.disableService(this)
            }
        }
        dataStore.saveActiveCardId(null)
        EmuCard.invalidateCard()
        LiveUpdateManager.cancel(this)
    }

    private suspend fun toggleMode() {
        val dataStore = AppDataStore(this)
        val jsonManager = JsonManager(this)
        val activeId = dataStore.activeCardId.first() ?: return
        val cards = withContext(Dispatchers.IO) { jsonManager.loadCards() }
        val active = cards.find { it.id == activeId } ?: return
        val next = when (active.emuMode) {
            EmuMode.NORMAL -> EmuMode.COMPAT
            EmuMode.COMPAT -> EmuMode.NATIVE
            EmuMode.NATIVE -> EmuMode.NORMAL
        }
        // Per-card mode is the single source of truth; the global value is a
        // mirror for the tile / lock-down logic.
        withContext(Dispatchers.IO) {
            jsonManager.updateCards { list ->
                list.map { if (it.id == active.id) it.copy(emuMode = next) else it }
            }
        }
        dataStore.saveEmuMode(next)
        val ok = updateHceRegistration(this, active.idm, next, this)
        Log.i(TAG, "toggleMode -> $next, registration=$ok")
        LiveUpdateManager.postActive(this, active.name, next)
    }

    private suspend fun nextCard() {
        val dataStore = AppDataStore(this)
        val jsonManager = JsonManager(this)
        val cards = withContext(Dispatchers.IO) { jsonManager.loadCards() }
        if (cards.isEmpty()) return
        val activeId = dataStore.activeCardId.first()
        val currentIndex = cards.indexOfFirst { it.id == activeId }
        val next = cards[(currentIndex + 1) % cards.size]

        dataStore.saveActiveCardId(next.id)
        dataStore.saveEmuMode(next.emuMode)
        val ok = updateHceRegistration(this, next.idm, next.emuMode, this)
        Log.i(TAG, "nextCard -> ${next.name}, registration=$ok")
        LiveUpdateManager.postActive(this, next.name, next.emuMode)
    }
}
