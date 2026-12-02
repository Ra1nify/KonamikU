package org.cf0x.konamiku.nfc

import org.cf0x.konamiku.data.CardEmuConfig
import org.cf0x.konamiku.data.IdmHeadOverride
import org.cf0x.konamiku.data.IssuerDfc
import org.cf0x.konamiku.data.ResponseFormat
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals

class FelicaCardBlockTest {

    private fun hexToBytes(hex: String): ByteArray =
        hex.chunked(2).map { it.toInt(16).toByte() }.toByteArray()

    @Test
    fun `buildBlocks writes real IDm to 0x82 and 0x83 and applies issuer DFC`() {
        val template = mapOf(
            0x00 to ByteArray(16),
            0x82 to ByteArray(16),
            0x83 to hexToBytes("000000000000000000F1000000014300")
        )
        val realIdm = hexToBytes("012E000000114514")
        val config = CardEmuConfig(
            idmHeadOverride = IdmHeadOverride.IDM_012E,
            responseFormat = ResponseFormat.FELICA,
            issuerDfc = IssuerDfc.SEGA,
            spad0Hex = "AABBCCDDEEFF00112233445566778899"
        )

        val blocks = FelicaCard.buildBlocks(template, realIdm, config)

        val block82 = blocks.getValue(0x82)
        assertContentEquals(realIdm, block82.copyOfRange(0, 8))
        assertEquals(0x00.toByte(), block82[8])
        assertEquals(0x78.toByte(), block82[9])

        val block83 = blocks.getValue(0x83)
        assertContentEquals(realIdm, block83.copyOfRange(0, 8))
        assertContentEquals(hexToBytes("00F1000000014300"), block83.copyOfRange(8, 16))

        assertContentEquals(hexToBytes("AABBCCDDEEFF00112233445566778899"), blocks.getValue(0x00))
    }

    @Test
    fun `buildBlocks ignores malformed spad0Hex and preserves template SPAD0`() {
        val template = mapOf(
            0x00 to ByteArray(16) { 0x11 },
            0x82 to ByteArray(16),
            0x83 to ByteArray(16)
        )
        val realIdm = hexToBytes("012E000000114514")
        val config = CardEmuConfig(
            idmHeadOverride = IdmHeadOverride.IDM_02FE,
            responseFormat = ResponseFormat.FELICA,
            issuerDfc = IssuerDfc.NONE,
            spad0Hex = "INVALID_SHORT"
        )

        val blocks = FelicaCard.buildBlocks(template, realIdm, config)
        assertContentEquals(ByteArray(16) { 0x11 }, blocks.getValue(0x00))
    }
}
