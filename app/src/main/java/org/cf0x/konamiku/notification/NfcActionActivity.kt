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
import org.cf0x.konamiku.data.JsonManager
import org.cf0x.konamiku.nfc.EmuCard
import org.cf0x.konamiku.nfc.updateHceRegistration
import org.cf0x.konamiku.system.CardShortcutManager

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
        const val ACTION_ACTIVATE_CARD =
            "org.cf0x.konamiku.ACTION_ACTIVATE_CARD"
        const val EXTRA_CARD_ID = "org.cf0x.konamiku.EXTRA_CARD_ID"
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
                    ACTION_RESTORE_REGISTRATION -> restoreRegistration()
                    ACTION_DEACTIVATE_FROM_DISMISS -> deactivate(cancelNotification = false)
                    ACTION_ACTIVATE_CARD -> activateCardById(action.getStringExtra(EXTRA_CARD_ID))
                }
            } finally {
                withContext(Dispatchers.Main) { finish() }
            }
        }
    }

    private suspend fun deactivate(cancelNotification: Boolean = true) {
        val dataStore = AppDataStore(this)
        try {
            NfcAdapter.getDefaultAdapter(this)?.let { adapter ->
                NfcFCardEmulation.getInstance(adapter)?.disableService(this)
            }
        } catch (_: Exception) {
        }
        dataStore.saveActiveCardId(null)
        EmuCard.invalidateCard()
        if (cancelNotification) LiveUpdateManager.cancel(this)
        Log.i("KonamikU-Event", "KM_EVENT:CARD_DEACTIVATED")
    }

    /** Re-register the active card after com.android.nfc was killed/restarted. */
    private suspend fun restoreRegistration() {
        val dataStore = AppDataStore(this)
        val activeId = dataStore.activeCardId.first() ?: return
        val card = withContext(Dispatchers.IO) { JsonManager(this@NfcActionActivity).loadCards() }
            .find { it.id == activeId } ?: return
        val cfg = card.resolvedConfig()
        val ok = updateHceRegistration(this, card.idm, cfg, this)
        Log.i(TAG, "restoreRegistration -> $ok")
        if (!ok) {
            dataStore.saveActiveCardId(null)
            EmuCard.invalidateCard()
            LiveUpdateManager.cancel(this)
        } else {
            Log.i("KonamikU-Event", "KM_EVENT:CARD_ACTIVATED head=${cfg.idmHeadOverride} format=${cfg.responseFormat}")
        }
    }

    private suspend fun activateCardById(cardId: String?) {
        if (cardId.isNullOrBlank()) return
        val dataStore = AppDataStore(this)
        val cards = withContext(Dispatchers.IO) { JsonManager(this@NfcActionActivity).loadCards() }
        val card = cards.find { it.id == cardId } ?: return
        val previousId = withContext(Dispatchers.IO) { dataStore.activeCardId.first() }
        dataStore.saveActiveCardId(card.id)
        val ok = updateHceRegistration(this, card.idm, card.resolvedConfig(), this)
        if (!ok) {
            dataStore.saveActiveCardId(previousId)
            EmuCard.invalidateCard()
            LiveUpdateManager.cancel(this)
            return
        }
        val cfg = card.resolvedConfig()
        val recentIds = dataStore.recordRecentCardId(card.id)
        CardShortcutManager.sync(this, cards, recentIds)
        LiveUpdateManager.postActive(this, card.name, cfg)
        Log.i("KonamikU-Event", "KM_EVENT:CARD_ACTIVATED head=${cfg.idmHeadOverride} format=${cfg.responseFormat}")
    }
}
