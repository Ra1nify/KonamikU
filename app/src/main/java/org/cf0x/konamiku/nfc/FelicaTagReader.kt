package org.cf0x.konamiku.nfc

import android.nfc.Tag
import android.nfc.tech.NfcF
import org.cf0x.konamiku.data.IssuerDfc
import org.cf0x.konamiku.util.KonamikuLog as Log

data class FeliCaTagDump(
    val idm: String,
    val spad0Hex: String? = null,
    val detectedDfc: IssuerDfc = IssuerDfc.NONE
)

/**
 * Reads FeliCa IDm and attempts an unauthenticated `0x06 Read Without Encryption`
 * dump of `Block 0x00 (SPAD0)` and `Block 0x82 (ID + DFC)` via [NfcF].
 *
 * Third-party / non-AICC / transit cards that reject `0x000B` gracefully fall
 * back to `spad0Hex = null` and `detectedDfc = IssuerDfc.NONE`.
 */
object FelicaTagReader {

    private const val TAG = "KonamikU-TagReader"

    fun readTag(tag: Tag): FeliCaTagDump {
        val rawIdm = tag.id ?: ByteArray(0)
        val idmHex = rawIdm.joinToString("") { "%02X".format(it) }.take(16).padStart(16, '0')
        if (rawIdm.size < 8) return FeliCaTagDump(idm = idmHex)

        val nfcF = NfcF.get(tag) ?: return FeliCaTagDump(idm = idmHex)
        return runCatching {
            nfcF.connect()
            nfcF.timeout = 800
            val cmd = buildReadSpad0AndIdCommand(rawIdm.copyOfRange(0, 8))
            val resp = nfcF.transceive(cmd)
            parseReadResponse(idmHex, resp)
        }.onFailure { e ->
            Log.d(TAG, "SPAD0/DFC read fallback for $idmHex: ${e.message}")
        }.getOrDefault(FeliCaTagDump(idm = idmHex)).also {
            try {
                nfcF.close()
            } catch (_: Exception) {
            }
        }
    }

    internal fun buildReadSpad0AndIdCommand(idmBytes: ByteArray): ByteArray {
        require(idmBytes.size == 8) { "IDm must be 8 bytes" }
        return byteArrayOf(
            0x12,                   // total length = 18 bytes
            0x06,                   // Read Without Encryption
            idmBytes[0], idmBytes[1], idmBytes[2], idmBytes[3],
            idmBytes[4], idmBytes[5], idmBytes[6], idmBytes[7],
            0x01,                   // 1 service
            0x0B, 0x00,             // Service Code 0x000B (little-endian)
            0x02,                   // 2 blocks
            0x80.toByte(), 0x00,    // Block 0x00 (SPAD0)
            0x80.toByte(), 0x82.toByte() // Block 0x82 (ID + DFC)
        )
    }

    internal fun parseReadResponse(idmHex: String, resp: ByteArray): FeliCaTagDump {
        // 1 len + 1 cmd(0x07) + 8 IDm + 2 status + 1 blockCount + 2*16 blockData = 45 bytes
        if (resp.size < 45) return FeliCaTagDump(idm = idmHex)
        if ((resp[1].toInt() and 0xFF) != 0x07) return FeliCaTagDump(idm = idmHex)
        if (resp[10].toInt() != 0 || resp[11].toInt() != 0) return FeliCaTagDump(idm = idmHex)
        if ((resp[12].toInt() and 0xFF) < 2) return FeliCaTagDump(idm = idmHex)

        val spad0Bytes = resp.copyOfRange(13, 29)
        val spad0Hex = spad0Bytes.joinToString("") { "%02X".format(it) }
            .takeIf { hex -> hex.any { it != '0' } }

        val idBlock = resp.copyOfRange(29, 45)
        val dfcHex = "%02X%02X".format(idBlock[8].toInt() and 0xFF, idBlock[9].toInt() and 0xFF)
        val detectedDfc = IssuerDfc.entries.firstOrNull { it.hexCode == dfcHex } ?: IssuerDfc.NONE

        return FeliCaTagDump(
            idm = idmHex,
            spad0Hex = spad0Hex,
            detectedDfc = detectedDfc
        )
    }
}
