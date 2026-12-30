package org.cf0x.konamiku.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.widget.Toast
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.cf0x.konamiku.R
import org.cf0x.konamiku.data.AppDataStore
import org.cf0x.konamiku.data.loadActiveCard
import org.cf0x.konamiku.util.ScanHaptics
import java.util.concurrent.atomic.AtomicLong

/**
 * Dispatched when the active card is scanned by a reader.
 * Shows a toast + configured haptic pattern and pulses the notification, debounced so
 * multi-frame reads within a single tap only trigger feedback once.
 */
class ScanReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_SCAN = "org.cf0x.konamiku.ACTION_SCAN"
        private const val DEBOUNCE_WINDOW_MS = 1500L
        private val lastFeedbackAtMs = AtomicLong(0L)

        internal fun tryAcquireFeedbackSlot(nowMs: Long, windowMs: Long = DEBOUNCE_WINDOW_MS): Boolean {
            while (true) {
                val prev = lastFeedbackAtMs.get()
                if (prev != 0L && nowMs - prev < windowMs) return false
                if (lastFeedbackAtMs.compareAndSet(prev, nowMs)) return true
            }
        }

        internal fun resetDebounceForTest() {
            lastFeedbackAtMs.set(0L)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_SCAN) return
        if (!tryAcquireFeedbackSlot(SystemClock.elapsedRealtime())) return

        val pending = goAsync()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scope.launch {
            try {
                val active = context.loadActiveCard() ?: return@launch
                val hapticStyle = AppDataStore(context).scanHapticStyle.first()
                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        context,
                        context.getString(R.string.toast_card_scanned, active.card.name),
                        Toast.LENGTH_SHORT
                    ).show()
                    ScanHaptics.vibrate(context, hapticStyle)
                }
                LiveUpdateManager.pulse(context, active.card.name, this).join()
            } finally {
                pending.finish()
                scope.cancel()
            }
        }
    }
}
