package org.cf0x.konamiku.notification
import org.cf0x.konamiku.util.KonamikuLog as Log

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.cf0x.konamiku.MainActivity
import org.cf0x.konamiku.R
import org.cf0x.konamiku.data.AppDataStore
import org.cf0x.konamiku.data.CardEmuConfig
import org.cf0x.konamiku.data.EmuMode
import org.cf0x.konamiku.data.JsonManager
import org.cf0x.konamiku.notification.NotificationActionReceiver
import java.lang.reflect.Method

object LiveUpdateManager {

    private const val CHANNEL_ID_LIVE       = "konamiku_live"
    private const val CHANNEL_ID_IMPORTANT  = "konamiku_live_important"
    const val NOTIF_ID               = 1001
    const val ACTION_TOGGLE_ACTIVATE = "org.cf0x.konamiku.ACTION_TOGGLE_ACTIVATE"
    const val ACTION_TOGGLE_MODE     = "org.cf0x.konamiku.ACTION_TOGGLE_MODE"
    const val ACTION_NEXT_CARD       = "org.cf0x.konamiku.ACTION_NEXT_CARD"
    const val ACTION_DISMISSED       = "org.cf0x.konamiku.ACTION_NOTIF_DISMISSED"

    private var pulseJob: Job? = null
    @Volatile
    private var promotedOngoingMethod: Method? = null
    @Volatile
    private var lastNotifyKey: Int = -1

    fun createChannel(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        val liveChannel = NotificationChannel(
            CHANNEL_ID_LIVE,
            context.getString(R.string.notif_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = context.getString(R.string.notif_channel_desc)
            setShowBadge(false)
        }
        val importantChannel = NotificationChannel(
            CHANNEL_ID_IMPORTANT,
            context.getString(R.string.notif_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.notif_channel_desc)
            setShowBadge(false)
        }
        nm.createNotificationChannel(liveChannel)
        nm.createNotificationChannel(importantChannel)
    }

    @Deprecated("Use postActive(context, cardName, CardEmuConfig) instead")
    @Suppress("DEPRECATION")
    fun postActive(context: Context, cardName: String, emuMode: EmuMode) =
        postActive(context, cardName, CardEmuConfig.fromPreset(emuMode))

    fun postActive(context: Context, cardName: String, config: CardEmuConfig) {
        val parts = listOf(
            if (config.is02feOverride) "02FE" else "012E",
            context.getString(
                if (config.isFelicaResponse) R.string.card_spec_block_on else R.string.card_spec_passthrough
            ),
            if (config.issuerDfc == org.cf0x.konamiku.data.IssuerDfc.NONE) {
                context.getString(R.string.card_spec_dfc_default)
            } else {
                config.issuerDfc.name
            },
            if (config.spad0Hex.isNullOrEmpty()) {
                context.getString(R.string.card_spec_spad0_blank)
            } else {
                "SPAD0"
            }
        )
        val progress = if (config.is02feOverride) 25 else 20
        notify(context, cardName, parts.joinToString(" • "), progress)
    }

    /**
     * Shows the simulated-scan pulse, then restores the *current* active card.
     * Reading the card after the delay avoids a stale 2-second-old snapshot
     * resurrecting an old card/mode notification after the user switched cards.
     */
    fun pulse(context: Context, cardName: String, scope: CoroutineScope): Job {
        notify(context, cardName, context.getString(R.string.notif_progress_simulated), 100)
        pulseJob?.cancel()
        val job = scope.launch {
            delay(2000) // Pulse duration
            val dataStore = AppDataStore(context)
            val activeId = dataStore.activeCardId.first() ?: return@launch
            val card = JsonManager(context).loadCards().find { it.id == activeId }
                ?: return@launch
            postActive(context, card.name, card.resolvedConfig())
        }
        pulseJob = job
        return job
    }

    fun cancel(context: Context) {
        pulseJob?.cancel()
        lastNotifyKey = -1
        context.getSystemService(NotificationManager::class.java).cancel(NOTIF_ID)
    }

    private fun notify(context: Context, title: String, contentText: String, progress: Int) {
        val nm = context.getSystemService(NotificationManager::class.java)
        val isA15Plus = Build.VERSION.SDK_INT >= 35
        val channelId = if (isA15Plus) CHANNEL_ID_LIVE else CHANNEL_ID_IMPORTANT
        
        val notifyKey = listOf(channelId, title, contentText, progress).hashCode()
        if (lastNotifyKey == notifyKey) return
        lastNotifyKey = notifyKey

        val tapIntent = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        // Stop needs an Activity: replacing/unregistering HCE-F routes must be
        // paired with enableService()/disableService(Activity), which a
        // BroadcastReceiver cannot call.
        val stopIntent = PendingIntent.getActivity(context, 1, Intent(context, NfcActionActivity::class.java).setAction(ACTION_TOGGLE_ACTIVATE), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val delIntent  = PendingIntent.getBroadcast(context, 3, Intent().setClass(context, NotificationActionReceiver::class.java).setAction(ACTION_DISMISSED), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

        val builder = Notification.Builder(context, channelId)
            .setSmallIcon(Icon.createWithResource(context, R.drawable.ic_notif_konamiku))
            .setLargeIcon(Icon.createWithResource(context, R.mipmap.ic_launcher_round))
            .setContentTitle(title)
            .setContentText(contentText)
            .setContentIntent(tapIntent)
            .setDeleteIntent(delIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(Notification.CATEGORY_PROGRESS)
            .setProgress(100, progress, false)
            .addAction(Notification.Action.Builder(Icon.createWithResource(context, android.R.drawable.ic_menu_close_clear_cancel), context.getString(R.string.notif_action_stop), stopIntent).build())
            .setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
        
        if (isA15Plus) {
            runCatching {
                val m = promotedOngoingMethod
                    ?: runCatching {
                        Notification.Builder::class.java
                            .getMethod("setRequestPromotedOngoing", Boolean::class.javaPrimitiveType)
                    }.onFailure {
                        Log.w("KonamikU-Live", "setRequestPromotedOngoing not found: ${it.message}")
                    }.getOrNull()
                if (m != null) {
                    promotedOngoingMethod = m
                    m.invoke(builder, true)
                }
            }.onFailure {
                Log.w("KonamikU-Live", "setRequestPromotedOngoing invoke failed: ${it.message}")
            }
        }

        nm.notify(NOTIF_ID, builder.build())
    }
}
