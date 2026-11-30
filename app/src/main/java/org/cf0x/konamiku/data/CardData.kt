package org.cf0x.konamiku.data

import android.content.Context
import org.cf0x.konamiku.util.KonamikuLog as Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File

val CardListRefreshEvent = MutableStateFlow(0L)

data class ActiveCard(val card: NfcCard, val mode: EmuMode)

@Serializable
data class NfcCard(
    val id: String,
    val name: String,
    val idm: String,
    val emuMode: EmuMode = EmuMode.NORMAL
)

/** Loads the currently active card with its mode, or null if none is selected. */
suspend fun Context.loadActiveCard(): ActiveCard? {
    val dataStore = AppDataStore(this)
    val jsonManager = JsonManager(this)
    val activeId = dataStore.activeCardId.first() ?: return null
    val card = jsonManager.loadCards().find { it.id == activeId } ?: return null
    // Per-card mode is the authoritative value for both the registered NFCID2
    // and the FeliCa response IDm. Reading the global mode here used to split
    // the two after a card-UI mode switch.
    return ActiveCard(card, card.emuMode)
}

class JsonManager(private val context: Context) {

    companion object {
        private const val TAG = "KonamikU-JsonMgr"

        /**
         * Process-wide lock for cards.json.
         *
         * This lives on the companion, not the instance: JsonManager is
         * constructed in five places (MainScreen, SettingScreen, TileService,
         * NotificationActionReceiver, loadActiveCard), so a per-instance mutex
         * would let any two of them read and write the file concurrently:
         * a half-written read decodes to an empty list, which the next
         * loadCards() would then persist, wiping the user's cards.
         */
        private val FILE_LOCK = Mutex()
    }

    private val fileName  = "cards.json"
    private val jsonFile: File get() = File(context.filesDir, fileName)

    private val jsonConfig = Json {
        prettyPrint        = true
        ignoreUnknownKeys  = true
    }
    /** UI read: a damaged file shows as empty but is never modified here. */
    suspend fun loadCards(): List<NfcCard> = FILE_LOCK.withLock {
        loadCardsInternal().getOrDefault(emptyList())
    }

    /**
     * Read-modify-write under one lock. Import/merge used to call loadCards()
     * and saveCards() separately, so a concurrent add/delete made between the
     * two calls was silently overwritten by the stale snapshot.
     *
     * If the file cannot be parsed the write is aborted: transforming an empty
     * snapshot and saving it would overwrite the damaged file with a valid but
     * empty list, turning a recoverable read error into permanent data loss.
     */
    suspend fun updateCards(transform: (List<NfcCard>) -> List<NfcCard>) = FILE_LOCK.withLock {
        val result = loadCardsInternal()
        if (result.isFailure) {
            Log.w(TAG, "updateCards aborted: cards.json could not be parsed")
            return@withLock
        }
        saveCardsInternal(transform(result.getOrThrow()))
    }

    private suspend fun loadCardsInternal(): Result<List<NfcCard>> =
        withContext(Dispatchers.IO) {
            if (!jsonFile.exists()) {
                return@withContext runCatching {
                    saveCardsInternal(emptyList())
                    emptyList()
                }
            }
            runCatching {
                jsonConfig.decodeFromString<List<NfcCard>>(jsonFile.readText())
            }.onFailure { e ->
                // Keep the damaged file intact so the user (or a future build
                // with a compatible parser) can still recover the data.
                Log.e(TAG, "Failed to parse cards.json, keeping file intact: ${e.message}")
            }
        }

    suspend fun saveCards(cards: List<NfcCard>) = FILE_LOCK.withLock {
        saveCardsInternal(cards)
    }

    private suspend fun saveCardsInternal(cards: List<NfcCard>) =
        withContext(Dispatchers.IO) {
            runCatching {
                // Write to a sibling file and rename, so a concurrent reader
                // (or a process death mid-write) never sees a partial file.
                val tmp = File(jsonFile.parentFile, "$fileName.tmp")
                tmp.writeText(jsonConfig.encodeToString(cards))
                if (!tmp.renameTo(jsonFile)) {
                    // rename can fail on some file systems; fall back to a
                    // direct write so the data is not silently dropped.
                    jsonFile.writeText(tmp.readText())
                    tmp.delete()
                }
            }.onFailure { e ->
                Log.w(TAG, "Failed to save cards.json: ${e.message}")
            }
        }
}
