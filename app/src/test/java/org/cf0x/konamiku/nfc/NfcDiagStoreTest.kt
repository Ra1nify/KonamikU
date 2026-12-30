package org.cf0x.konamiku.nfc

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class NfcDiagStoreTest {

    @Test
    fun `parseFelicaServiceCodes extracts little-endian 2-byte service codes`() {
        // len + 0x06 + 8-byte IDm + serviceCount(2) + 0x000B (0B 00) + 0x100B (0B 10) + blockCount(0)
        val cmd = byteArrayOf(
            16, 0x06,
            0x01, 0x2E, 0x00, 0x00, 0x00, 0x00, 0x00, 0x01,
            0x02,
            0x0B, 0x00,
            0x0B, 0x10,
            0x00
        )
        assertEquals(listOf(0x000B, 0x100B), parseFelicaServiceCodes(cmd))
    }

    @Test
    fun `parseFelicaServiceCodes returns empty on truncated frame`() {
        val truncated = byteArrayOf(
            12, 0x06,
            0x01, 0x2E, 0x00, 0x00, 0x00, 0x00, 0x00, 0x01,
            0x03, // claims 3 services (6 bytes) but frame ends here
            0x0B
        )
        assertEquals(emptyList(), parseFelicaServiceCodes(truncated))
    }

    @Test
    fun `formatDiagnosticReport includes TLV, service codes, blocks, and hex payloads`() {
        val frames = listOf(
            FelicaFrameDiag(
                id = 1,
                timestamp = "12:00:00.123",
                command = "0x06 Read",
                serviceCodes = listOf(0x000B),
                blocks = listOf(0x82, 0x83),
                responded = true,
                rxHex = "1006AABB",
                txHex = "2D07AABB"
            ),
            FelicaFrameDiag(
                id = 2,
                timestamp = "12:00:01.000",
                command = "Deactivated",
                responded = false,
                note = "LINK_LOSS"
            )
        )
        val report = NfcDiagStore.formatDiagnosticReport("010203", frames)
        assertTrue(report.contains("NCI PMm TLV: 010203"))
        assertTrue(report.contains("svc=[0x000B]"))
        assertTrue(report.contains("blk=[0x82,0x83]"))
        assertTrue(report.contains("RX: 1006AABB"))
        assertTrue(report.contains("TX: 2D07AABB"))
        assertTrue(report.contains("Deactivated (LINK_LOSS)"))
    }
}
