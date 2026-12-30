package org.cf0x.konamiku.data

import android.content.Context
import org.cf0x.konamiku.util.KonamikuLog as Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID

val CardListRefreshEvent = MutableStateFlow(0L)

@Serializable
enum class IssuerDfc(val hexCode: String) {
    NONE("0000"),
    KONAMI("0068"),
    SEGA("0078"),
    BANDAI("002A"),
    TAITO("0079")
}

@Serializable
enum class IdmHeadOverride {
    @SerialName("012E") IDM_012E,
    @SerialName("02FE") IDM_02FE
}

@Serializable
enum class ResponseFormat {
    @SerialName("NATIVE") NATIVE,
    @SerialName("FELICA") FELICA
}

data class CardEmuConfig(
    val idmHeadOverride: IdmHeadOverride = IdmHeadOverride.IDM_012E,
    val responseFormat: ResponseFormat = ResponseFormat.FELICA,
    val issuerDfc: IssuerDfc = IssuerDfc.NONE,
    val spad0Hex: String? = null
) {
    val is02feOverride: Boolean get() = idmHeadOverride == IdmHeadOverride.IDM_02FE
    val isFelicaResponse: Boolean get() = responseFormat == ResponseFormat.FELICA

    @Deprecated("Legacy preset inference; prefer atomic flags")
    @Suppress("DEPRECATION")
    fun inferredPresetOrNull(): EmuMode? = when {
        !is02feOverride && isFelicaResponse -> EmuMode.NORMAL
        is02feOverride && isFelicaResponse -> EmuMode.COMPAT
        is02feOverride && !isFelicaResponse -> EmuMode.NATIVE
        else -> null
    }

    companion object {
        @Deprecated("Legacy preset adapter; construct CardEmuConfig directly")
        @Suppress("DEPRECATION")
        fun fromPreset(mode: EmuMode, issuerDfc: IssuerDfc = IssuerDfc.NONE, spad0Hex: String? = null): CardEmuConfig {
            val (head, format) = when (mode) {
                EmuMode.NORMAL -> IdmHeadOverride.IDM_012E to ResponseFormat.FELICA
                EmuMode.COMPAT -> IdmHeadOverride.IDM_02FE to ResponseFormat.FELICA
                EmuMode.NATIVE -> IdmHeadOverride.IDM_02FE to ResponseFormat.NATIVE
            }
            return CardEmuConfig(
                idmHeadOverride = head,
                responseFormat = format,
                issuerDfc = issuerDfc,
                spad0Hex = normalizeSpad0Hex(spad0Hex)
            )
        }
    }
}

fun normalizeSpad0Hex(raw: String?): String? {
    val clean = raw?.replace(" ", "")?.uppercase()?.takeIf { it.length == 32 } ?: return null
    return if (clean.all { it in '0'..'9' || it in 'A'..'F' }) clean else null
}

const val DEFAULT_ACTIVATE_ICON = "play-stop"
val SUPPORTED_ACTIVATE_ICONS = listOf(
    "play-stop",
    "waves-shark-fin",
    "fox-face-tail",
    "droplets",
    "paw-print",
    "rocket",
    "sparkles",
    "joystick",
    "radio",
    "flower",
    "sun",
    "eye",
    "music",
    "cherry",
    "egg-fried",
    "bubbles",
    "orbit",
    "house-heart",
    "camera",
    "map-pin",
    "gift"
)

data class ActiveCard(val card: NfcCard, val config: CardEmuConfig)

@Suppress("DEPRECATION")
@Serializable
data class NfcCard(
    val id: String = "",
    val name: String,
    val idm: String,
    @Deprecated("Legacy preset kept only for JSON migration; use resolvedConfig()")
    @Suppress("DEPRECATION")
    val emuMode: EmuMode = EmuMode.NORMAL,
    val idmHeadOverride: IdmHeadOverride? = null,
    val responseFormat: ResponseFormat? = null,
    val issuerDfc: IssuerDfc? = null,
    val spad0Hex: String? = null,
    val activateIcon: String = DEFAULT_ACTIVATE_ICON
) {
    /** Resolves atomic emulation specs, falling back to [defaultIdmHead] or legacy [emuMode] when absent. */
    @Suppress("DEPRECATION")
    fun resolvedConfig(defaultIdmHead: IdmHeadOverride? = null): CardEmuConfig {
        val legacy = CardEmuConfig.fromPreset(emuMode)
        return CardEmuConfig(
            idmHeadOverride = idmHeadOverride ?: defaultIdmHead ?: legacy.idmHeadOverride,
            responseFormat = responseFormat ?: legacy.responseFormat,
            issuerDfc = issuerDfc ?: IssuerDfc.NONE,
            spad0Hex = normalizeSpad0Hex(spad0Hex)
        )
    }

    @Deprecated("Legacy preset inference; prefer resolvedConfig()")
    @Suppress("DEPRECATION")
    fun inferredPresetOrNull(): EmuMode? = resolvedConfig().inferredPresetOrNull()

    @Deprecated("Legacy preset setter; use withAtomicConfig()")
    @Suppress("DEPRECATION")
    fun withPreset(preset: EmuMode): NfcCard {
        val next = CardEmuConfig.fromPreset(
            mode = preset,
            issuerDfc = issuerDfc ?: IssuerDfc.NONE,
            spad0Hex = spad0Hex
        )
        return withAtomicConfig(next)
    }

    @Suppress("DEPRECATION")
    fun withAtomicConfig(config: CardEmuConfig): NfcCard = copy(
        emuMode = config.inferredPresetOrNull() ?: emuMode,
        idmHeadOverride = config.idmHeadOverride,
        responseFormat = config.responseFormat,
        issuerDfc = config.issuerDfc,
        spad0Hex = normalizeSpad0Hex(config.spad0Hex)
    )
}

data class CardImportMergeResult(
    val merged: List<NfcCard>,
    val added: List<NfcCard>,
    val duplicateCount: Int
)

/**
 * Merges [imported] cards into [existing], deduplicating strictly by internal [NfcCard.id].
 *
 * Cards with the same IDm but distinct internal IDs coexist (e.g. different emulation configs).
 * Blank IDs from legacy/hand-crafted exports receive a fresh UUID.
 */
fun mergeImportedCards(
    existing: List<NfcCard>,
    imported: List<NfcCard>,
    idGenerator: () -> String = { UUID.randomUUID().toString() }
): CardImportMergeResult {
    val seenIds = existing.mapTo(mutableSetOf()) { it.id }
    val added = mutableListOf<NfcCard>()
    var duplicateCount = 0
    for (raw in imported) {
        val normalizedId = raw.id.trim().ifEmpty { idGenerator() }
        if (!seenIds.add(normalizedId)) {
            duplicateCount++
            continue
        }
        val normalizedCard = raw.copy(id = normalizedId)
            .withAtomicConfig(raw.resolvedConfig())
        added += normalizedCard
    }
    return CardImportMergeResult(
        merged = existing + added,
        added = added,
        duplicateCount = duplicateCount
    )
}

/**
 * Reorders [cards] according to [orderedIds], appending any cards not listed in [orderedIds]
 * in their original relative order so concurrent additions are never dropped.
 */
fun reorderCardsByIds(cards: List<NfcCard>, orderedIds: List<String>): List<NfcCard> {
    if (cards.size <= 1 || orderedIds.isEmpty()) return cards
    val byId = cards.associateBy { it.id }
    val seen = HashSet<String>(orderedIds.size)
    val reordered = ArrayList<NfcCard>(cards.size)
    for (id in orderedIds) {
        if (seen.add(id)) {
            byId[id]?.let { reordered += it }
        }
    }
    for (card in cards) {
        if (card.id !in seen) {
            reordered += card
        }
    }
    return reordered
}

/** Loads the currently active card with its resolved atomic config, or null if none is selected. */
suspend fun Context.loadActiveCard(): ActiveCard? {
    val dataStore = AppDataStore(this)
    val jsonManager = JsonManager(this)
    val activeId = dataStore.activeCardId.first() ?: return null
    val card = jsonManager.loadCards().find { it.id == activeId } ?: return null
    return ActiveCard(card, card.resolvedConfig())
}

class JsonManager(private val context: Context) {

    companion object {
        private const val TAG = "KonamikU-JsonMgr"

        /**
         * Process-wide lock for cards.json.
         *
         * This lives on the companion, not the instance: JsonManager is
         * constructed in several places (MainScreen, SettingScreen,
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
                val decoded = jsonConfig.decodeFromString<List<NfcCard>>(jsonFile.readText())
                val seenIds = mutableSetOf<String>()
                var needsMigration = false
                val migrated = decoded.map { card ->
                    var next = card
                    val trimmedId = next.id.trim()
                    if (trimmedId.isEmpty() || !seenIds.add(trimmedId)) {
                        var freshId = UUID.randomUUID().toString()
                        while (!seenIds.add(freshId)) {
                            freshId = UUID.randomUUID().toString()
                        }
                        next = next.copy(id = freshId)
                        needsMigration = true
                    } else if (trimmedId != next.id) {
                        next = next.copy(id = trimmedId)
                        needsMigration = true
                    }
                    if (next.idmHeadOverride == null || next.responseFormat == null) {
                        next = next.withAtomicConfig(next.resolvedConfig())
                        needsMigration = true
                    }
                    next
                }
                if (needsMigration) {
                    saveCardsInternal(migrated)
                }
                migrated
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
