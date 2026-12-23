package org.cf0x.konamiku.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import org.cf0x.konamiku.util.ignore

/**
 * Notification actions with no direct HCE-F work are handled here. Actions
 * that change registration (stop / next card / mode / swipe-dismiss) must run
 * from an Activity because NfcFCardEmulation.enableService()/disableService()
 * require a foreground Activity; they are forwarded to [NfcActionActivity].
 */
class NotificationActionReceiver : BroadcastReceiver() {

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
                // A BroadcastReceiver cannot call disableService(Activity), so
                // swiping the notification used to clear activeCardId while
                // leaving the HCE-F route live. Deactivate properly through the
                // Activity; it skips notification-cancel to avoid a delete-intent
                // loop (the notification is already gone).
                runCatching {
                    context.startActivity(
                        Intent(context, NfcActionActivity::class.java)
                            .setAction(NfcActionActivity.ACTION_DEACTIVATE_FROM_DISMISS)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }.ignore()
            }
        }
    }
}
