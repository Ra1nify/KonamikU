package org.cf0x.konamiku.system

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.cf0x.konamiku.MainActivity
import org.cf0x.konamiku.data.AppDataStore
import org.cf0x.konamiku.data.JsonManager
import org.cf0x.konamiku.data.NfcCard
import org.cf0x.konamiku.notification.LiveUpdateManager
import org.cf0x.konamiku.notification.NfcActionActivity
import org.cf0x.konamiku.util.KonamikuLog as Log

/** Quick Settings tile: toggles emulation or activates the only configured card. */
class KonamikuTileService : TileService() {

    companion object {
        private const val TAG = "KonamikU-Tile"
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    override fun onClick() {
        super.onClick()
        scope.launch {
            val dataStore = AppDataStore(applicationContext)
            val jsonManager = JsonManager(applicationContext)

            val activeId = withContext(Dispatchers.IO) { dataStore.activeCardId.first() }
            if (activeId != null) {
                collapse(
                    Intent(this@KonamikuTileService, NfcActionActivity::class.java)
                        .setAction(LiveUpdateManager.ACTION_TOGGLE_ACTIVATE)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    1
                )
                return@launch
            }

            val cards = withContext(Dispatchers.IO) { jsonManager.loadCards() }
            when {
                cards.isEmpty() -> openApp()
                cards.size == 1 -> activateCard(cards[0])
                else -> openApp()
            }
        }
    }

    // PendingIntent overload needs API 34; older versions use the Intent overload.
    @Suppress("DEPRECATION")
    private fun collapse(intent: Intent, requestCode: Int) {
        if (Build.VERSION.SDK_INT >= 34) {
            startActivityAndCollapse(
                PendingIntent.getActivity(
                    this, requestCode, intent,
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
            )
        } else {
            startActivityAndCollapse(intent)
        }
    }

    private fun openApp() {
        collapse(
            Intent(this@KonamikuTileService, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            2
        )
    }

    private fun activateCard(card: NfcCard) {
        collapse(
            Intent(this@KonamikuTileService, NfcActionActivity::class.java)
                .setAction(NfcActionActivity.ACTION_ACTIVATE_CARD)
                .putExtra(NfcActionActivity.EXTRA_CARD_ID, card.id)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            0
        )
    }

    override fun onStartListening() {
        super.onStartListening()
        updateTileState()
    }

    private fun updateTileState() {
        scope.launch {
            try {
                val dataStore = AppDataStore(applicationContext)
                val activeId = withContext(Dispatchers.IO) { dataStore.activeCardId.first() }
                val activeName = if (activeId != null) {
                    withContext(Dispatchers.IO) {
                        JsonManager(applicationContext).loadCards()
                            .find { it.id == activeId }?.name
                    }
                } else {
                    null
                }
                val tile = qsTile ?: return@launch
                tile.state = if (activeId != null) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
                tile.subtitle = activeName
                tile.updateTile()
            } catch (e: Exception) {
                Log.w(TAG, "updateTileState failed: ${e.message}")
            }
        }
    }

    override fun onTileAdded() {
        super.onTileAdded()
        updateTileState()
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
