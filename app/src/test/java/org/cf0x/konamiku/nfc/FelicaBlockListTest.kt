package org.cf0x.konamiku.nfc

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class FelicaBlockListTest {

    private fun hexToBytes(hex: String): ByteArray =
        hex.replace(" ", "").chunked(2).map { it.toInt(16).toByte() }.toByteArray()

    @Test
    fun `two-byte elements address SPAD0 and the ID block as a reader sends them`() {
        // Read Without Encryption: len 06 IDm, 1 service 000B, 2 blocks 80 00 / 80 82.
        val frame = hexToBytes("12 06 012E000000114514 01 0B00 02 8000 8082")
        assertEquals(listOf(0x00, 0x82), parseFelicaBlockList(frame, start = 14, count = 2))
    }

    @Test
    fun `access mode and service index bits do not change the block number`() {
        assertEquals(listOf(0x83), parseFelicaBlockList(hexToBytes("9383"), start = 0, count = 1))
    }

    @Test
    fun `three-byte element carries a little-endian block number`() {
        assertEquals(listOf(0x1234, 0x0E), parseFelicaBlockList(hexToBytes("00 3412 80 0E"), start = 0, count = 2))
    }

    @Test
    fun `element running past the frame is rejected`() {
        assertNull(parseFelicaBlockList(hexToBytes("80"), start = 0, count = 1))
        assertNull(parseFelicaBlockList(hexToBytes("00 34"), start = 0, count = 1))
        assertNull(parseFelicaBlockList(hexToBytes("80 00"), start = 0, count = 2))
    }
}
