package org.cf0x.konamiku.system

import android.app.AlertDialog
import android.app.PendingIntent
import android.content.Intent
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
import org.cf0x.konamiku.nfc.EmuCard
import org.cf0x.konamiku.notification.LiveUpdateManager
import org.cf0x.konamiku.notification.NfcActionActivity
import org.cf0x.konamiku.util.KonamikuLog as Log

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
                deactivateAndCollapse()
                return@launch
            }

            val cards = withContext(Dispatchers.IO) { jsonManager.loadCards() }
            if (cards.isEmpty()) return@launch

            if (cards.size == 1) {
                activateAndLaunch(cards[0])
            } else {
                showCardPicker(cards)
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun deactivateAndCollapse() {
        startActivityAndCollapse(
            PendingIntent.getActivity(
                this,
                1,
                Intent(this, NfcActionActivity::class.java)
                    .setAction(LiveUpdateManager.ACTION_TOGGLE_ACTIVATE)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
        )
    }

    @Suppress("DEPRECATION")
    private fun activateAndLaunch(card: NfcCard) {
        startActivityAndCollapse(
            PendingIntent.getActivity(
                this,
                0,
                Intent(this, MainActivity::class.java).apply {
                    putExtra(EmuCard.EXTRA_AUTO_ACTIVATE, card.id)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                },
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
        )
    }

    private fun showCardPicker(cards: List<NfcCard>) {
        val names = cards.map { it.name }.toTypedArray()

        AlertDialog.Builder(this)
            .setTitle("Select Card")
            .setItems(names) { _, which ->
                activateAndLaunch(cards[which])
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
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
                val tile = qsTile ?: return@launch
                tile.state = if (activeId != null) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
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
