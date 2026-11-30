package org.cf0x.konamiku.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.cf0x.konamiku.data.AppDataStore
import org.cf0x.konamiku.nfc.EmuCard

/**
 * Notification actions that do not change HCE-F registration are handled here.
 * Actions that do (stop / next card / mode) must run from an Activity because
 * NfcFCardEmulation.enableService() requires a foreground Activity; they are
 * forwarded to [NfcActionActivity].
 */
class NotificationActionReceiver : BroadcastReceiver() {

    private val scope = CoroutineScope(SupervisorJob())

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            LiveUpdateManager.ACTION_TOGGLE_ACTIVATE,
            LiveUpdateManager.ACTION_TOGGLE_MODE,
            LiveUpdateManager.ACTION_NEXT_CARD -> {
                // Legacy PendingIntents from an older notification can still
                // arrive here; route them through the Activity as well.
                context.startActivity(
                    Intent(context, NfcActionActivity::class.java)
                        .setAction(intent.action)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
            LiveUpdateManager.ACTION_DISMISSED -> {
                val pending = goAsync()
                scope.launch {
                    try {
                        AppDataStore(context).saveActiveCardId(null)
                        EmuCard.invalidateCard()
                    } finally {
                        pending.finish()
                    }
                }
            }
        }
    }
}
