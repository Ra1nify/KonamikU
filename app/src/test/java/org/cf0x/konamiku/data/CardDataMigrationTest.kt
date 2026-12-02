@file:Suppress("DEPRECATION")

package org.cf0x.konamiku.data

import kotlinx.serialization.json.Json
import org.cf0x.konamiku.nfc.resolveActiveIdm
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CardDataMigrationTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `default CardEmuConfig uses 012E and FeliCa response format`() {
        val cfg = CardEmuConfig()
        assertEquals(IdmHeadOverride.IDM_012E, cfg.idmHeadOverride)
        assertEquals(ResponseFormat.FELICA, cfg.responseFormat)
        assertEquals(IssuerDfc.NONE, cfg.issuerDfc)
        assertNull(cfg.spad0Hex)
    }

    @Test
    fun `legacy json without atomic fields maps all presets correctly`() {
        val raw = """
            [
              {"id":"1","name":"NormalCard","idm":"012E000000114514","emuMode":"NORMAL"},
              {"id":"2","name":"CompatCard","idm":"012E000000114514","emuMode":"COMPAT"},
              {"id":"3","name":"NativeCard","idm":"012E000000114514","emuMode":"NATIVE"}
            ]
        """.trimIndent()

        val cards = json.decodeFromString<List<NfcCard>>(raw)
        assertEquals(3, cards.size)

        val normalCfg = cards[0].resolvedConfig()
        assertEquals(IdmHeadOverride.IDM_012E, normalCfg.idmHeadOverride)
        assertEquals(ResponseFormat.FELICA, normalCfg.responseFormat)
        assertEquals(IssuerDfc.NONE, normalCfg.issuerDfc)
        assertEquals("012E000000114514", resolveActiveIdm(cards[0].idm, normalCfg))

        val compatCfg = cards[1].resolvedConfig()
        assertEquals(IdmHeadOverride.IDM_02FE, compatCfg.idmHeadOverride)
        assertEquals(ResponseFormat.FELICA, compatCfg.responseFormat)
        assertEquals("02FE000000114514", resolveActiveIdm(cards[1].idm, compatCfg))

        val nativeCfg = cards[2].resolvedConfig()
        assertEquals(IdmHeadOverride.IDM_02FE, nativeCfg.idmHeadOverride)
        assertEquals(ResponseFormat.NATIVE, nativeCfg.responseFormat)
        assertEquals("02FE000000114514", resolveActiveIdm(cards[2].idm, nativeCfg))
    }

    @Test
    fun `explicit atomic fields override legacy emuMode and detect custom preset`() {
        val custom = NfcCard(
            id = "4",
            name = "CustomCard",
            idm = "012E000000114514",
            emuMode = EmuMode.NORMAL,
            idmHeadOverride = IdmHeadOverride.IDM_012E,
            responseFormat = ResponseFormat.NATIVE,
            issuerDfc = IssuerDfc.SEGA,
            spad0Hex = "00112233445566778899AABBCCDDEEFF"
        )
        val cfg = custom.resolvedConfig()
        assertEquals(IdmHeadOverride.IDM_012E, cfg.idmHeadOverride)
        assertEquals(ResponseFormat.NATIVE, cfg.responseFormat)
        assertEquals(IssuerDfc.SEGA, cfg.issuerDfc)
        assertNull(custom.inferredPresetOrNull())
    }

    @Test
    fun `withPreset preserves issuerDfc and spad0Hex while updating mode flags`() {
        val base = NfcCard(
            id = "5",
            name = "SegaCard",
            idm = "012E000000114514",
            issuerDfc = IssuerDfc.SEGA,
            spad0Hex = "00112233445566778899AABBCCDDEEFF"
        )
        val switched = base.withPreset(EmuMode.COMPAT)
        val cfg = switched.resolvedConfig()
        assertEquals(IdmHeadOverride.IDM_02FE, cfg.idmHeadOverride)
        assertEquals(ResponseFormat.FELICA, cfg.responseFormat)
        assertEquals(IssuerDfc.SEGA, cfg.issuerDfc)
        assertEquals("00112233445566778899AABBCCDDEEFF", cfg.spad0Hex)
        assertEquals(EmuMode.COMPAT, switched.inferredPresetOrNull())
    }
}
