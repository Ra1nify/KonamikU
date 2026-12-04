package org.cf0x.konamiku.nfc

import android.content.Context
import org.cf0x.konamiku.util.KonamikuLog as Log
import org.cf0x.konamiku.data.CardEmuConfig
import org.cf0x.konamiku.data.EmuMode
import org.cf0x.konamiku.data.IssuerDfc
import org.cf0x.konamiku.data.normalizeSpad0Hex
import org.json.JSONObject

/**
 * FeliCa card data model backed by a block template (felica_template.json).
 *
 * The template defines all standard FeliCa system blocks (0x00–0x92).
 * Block 0x82 (ID) and 0x83 (D_ID) are overwritten at runtime with the user's
 * real IDm (and optional issuer DFC) so the reader sees consistent card identity.
 */
class FelicaCard(
    context: Context,
    val activeIdm: String,
    val realIdm: String,
    val config: CardEmuConfig
) {
    @Deprecated("Use CardEmuConfig constructor instead")
    @Suppress("DEPRECATION")
    constructor(
        context: Context,
        activeIdm: String,
        realIdm: String,
        emuMode: EmuMode
    ) : this(context, activeIdm, realIdm, CardEmuConfig.fromPreset(emuMode))

    companion object {
        private const val TAG = "KonamikU-FelicaCard"
        private const val BLOCK_SIZE = 16
        private const val HEX_DIGITS = "0123456789abcdefABCDEF"

        /** Builds the final block map from a raw template map and card config (pure, testable). */
        internal fun buildBlocks(
            templateBlocks: Map<Int, ByteArray>,
            realIdmBytes: ByteArray,
            config: CardEmuConfig
        ): Map<Int, ByteArray> {
            val result = templateBlocks.mapValues { (_, v) -> v.copyOf() }.toMutableMap()

            // Block 0x82 (ID): bytes 0..7 = real IDm, bytes 8..9 = DFC (when configured)
            val idBlock = (result[0x82] ?: ByteArray(BLOCK_SIZE)).copyOf(BLOCK_SIZE)
            realIdmBytes.copyInto(idBlock, 0, 0, minOf(8, realIdmBytes.size))
            if (config.issuerDfc != IssuerDfc.NONE) {
                val dfc = config.issuerDfc.hexCode.chunked(2).map { it.toInt(16).toByte() }
                if (dfc.size == 2) {
                    idBlock[8] = dfc[0]
                    idBlock[9] = dfc[1]
                }
            }
            result[0x82] = idBlock

            // Block 0x83 (D_ID): bytes 0..7 = real IDm, bytes 8..15 = PMm from template
            val didBlock = (result[0x83] ?: ByteArray(BLOCK_SIZE)).copyOf(BLOCK_SIZE)
            realIdmBytes.copyInto(didBlock, 0, 0, minOf(8, realIdmBytes.size))
            result[0x83] = didBlock

            // Block 0x00 (SPAD0): optional custom 16-byte hex payload
            normalizeSpad0Hex(config.spad0Hex)?.let { hex ->
                result[0x00] = hex.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
            }

            return result
        }
    }

    val activeIdmBytes: ByteArray = activeIdm.uppercase()
        .chunked(2).map { it.toInt(16).toByte() }.toByteArray()

    val realIdmBytes: ByteArray = realIdm.uppercase()
        .chunked(2).map { it.toInt(16).toByte() }.toByteArray()

    // --- Block template ---

    /** All blocks from felica_template.json, keyed by block number (0x00–0x92). */
    private val blocks: Map<Int, ByteArray>

    init {
        val rawMap = mutableMapOf<Int, ByteArray>()

        runCatching {
            val json = context.assets.open("felica_template.json")
                .bufferedReader().use { it.readText() }

            // Parsed with org.json rather than a regex over the raw text.
            //
            // The regex matched any two-hex-digit key followed by a string, so
            // a future metadata field would have been absorbed as a block
            // without a word, and an odd-length value like "ABC" decoded into
            // the wrong bytes instead of failing. Both are now explicit.
            val root = JSONObject(json)
            for (key in root.keys()) {
                val blockNumber = if (key.length == 2) key.toIntOrNull(16) else null
                if (blockNumber == null) {
                    Log.w(TAG, "Ignoring non-block key in felica_template.json: '$key'")
                    continue
                }

                val hex = root.optString(key).replace(" ", "")
                if (hex.length % 2 != 0 || hex.any { it !in HEX_DIGITS }) {
                    Log.e(TAG, "Block $key has malformed hex '$hex'; skipping")
                    continue
                }

                val data = ByteArray(hex.length / 2) { i ->
                    hex.substring(i * 2, i * 2 + 2).toInt(16).toByte()
                }
                if (data.size > BLOCK_SIZE) {
                    Log.e(TAG, "Block $key is ${data.size} bytes, truncating to $BLOCK_SIZE")
                }
                rawMap[blockNumber] = ByteArray(BLOCK_SIZE).also {
                    data.copyInto(it, 0, 0, minOf(data.size, BLOCK_SIZE))
                }
            }
            Log.i(TAG, "Loaded ${rawMap.size} blocks from felica_template.json")
        }.onFailure {
            Log.e(TAG, "Failed to load felica_template.json: ${it.message}")
        }

        blocks = buildBlocks(rawMap, realIdmBytes, config)
    }

    // --- Public API ---

    /** Returns 16 bytes for the block, or all-zeroes if unknown. */
    fun readBlock(blockNumber: Int): ByteArray =
        blocks[blockNumber] ?: ByteArray(BLOCK_SIZE)
}

/**
 * Converts an IDm to "compat" format: "02FE" prefix + last 12 hex digits.
 *
 * A well-formed IDm is 16 hex characters. Shorter input is padded rather than
 * throwing: substring(4) used to raise StringIndexOutOfBoundsException, and
 * this is called from the card-activation path where an exception surfaced as
 * a silent failure to activate.
 */
fun String.toCompatIdm(): String {
    val upper = uppercase()
    val tail = if (upper.length > 4) upper.substring(4) else upper
    return "02FE" + tail.padStart(12, '0').takeLast(12)
}

/** FeliCa system code registered for HCE-F routing. */
const val SYSTEM_CODE_FELICA = "88B4"

/** Stock AOSP-valid fallback system code (4000..4FFF) used when 88B4 is rejected without Xposed. */
const val SYSTEM_CODE_FELICA_FALLBACK = "4000"

/** Resolves the active IDm bytes to register based on atomic emulation config. */
fun resolveActiveIdm(idm: String, config: CardEmuConfig): String {
    val real = idm.uppercase()
    return if (config.is02feOverride) real.toCompatIdm() else real
}

/** Resolves the active IDm bytes to register based on legacy emulation mode. */
@Deprecated("Use resolveActiveIdm(idm, CardEmuConfig) instead")
@Suppress("DEPRECATION")
fun resolveActiveIdm(idm: String, mode: EmuMode): String =
    resolveActiveIdm(idm, CardEmuConfig.fromPreset(mode))
