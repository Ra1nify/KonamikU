package org.cf0x.konamiku.nfc

import org.cf0x.konamiku.data.IssuerDfc
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class FelicaTagReaderTest {

    @Test
    fun `parseReadResponse extracts SPAD0 and known issuer DFC`() {
        val idmHex = "012E000000114514"
        val spad0 = ByteArray(16) { (it + 1).toByte() }
        val idBlock = ByteArray(16).apply {
            // bytes 8..9 = 0x00, 0x78 -> SEGA
            this[8] = 0x00
            this[9] = 0x78
        }
        val resp = byteArrayOf(
            45, 0x07,
            0x01, 0x2E, 0x00, 0x00, 0x00, 0x11, 0x45, 0x14,
            0x00, 0x00,
            0x02
        ) + spad0 + idBlock

        val dump = FelicaTagReader.parseReadResponse(idmHex, resp)
        assertEquals(idmHex, dump.idm)
        assertEquals("0102030405060708090A0B0C0D0E0F10", dump.spad0Hex)
        assertEquals(IssuerDfc.SEGA, dump.detectedDfc)
    }

    @Test
    fun `parseReadResponse falls back on non-zero status or unknown DFC`() {
        val idmHex = "012E000000114514"
        val errorResp = byteArrayOf(
            45, 0x07,
            0x01, 0x2E, 0x00, 0x00, 0x00, 0x11, 0x45, 0x14,
            0x01, 0x00,
            0x00
        ) + ByteArray(32)

        val errDump = FelicaTagReader.parseReadResponse(idmHex, errorResp)
        assertNull(errDump.spad0Hex)
        assertEquals(IssuerDfc.NONE, errDump.detectedDfc)

        val unknownDfcResp = byteArrayOf(
            45, 0x07,
            0x01, 0x2E, 0x00, 0x00, 0x00, 0x11, 0x45, 0x14,
            0x00, 0x00,
            0x02
        ) + ByteArray(16) + ByteArray(16).apply {
            this[8] = 0x12
            this[9] = 0x34
        }
        val unknownDump = FelicaTagReader.parseReadResponse(idmHex, unknownDfcResp)
        assertNull(unknownDump.spad0Hex) // all-zero SPAD0 treated as null
        assertEquals(IssuerDfc.NONE, unknownDump.detectedDfc)
    }
}
