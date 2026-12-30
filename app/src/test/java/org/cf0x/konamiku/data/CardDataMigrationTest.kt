@file:Suppress("DEPRECATION")

package org.cf0x.konamiku.data

import kotlinx.serialization.json.Json
import org.cf0x.konamiku.nfc.resolveActiveIdm
import org.cf0x.konamiku.system.CardShortcutManager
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

    @Test
    fun `mergeImportedCards deduplicates strictly by internal id and allows duplicate IDms`() {
        val existing = listOf(
            NfcCard(id = "id-1", name = "Card 012E", idm = "012E000000114514")
        )
        val imported = listOf(
            // Same internal id -> skipped as duplicate even with different name/IDm
            NfcCard(id = "id-1", name = "Renamed", idm = "012E000000999999"),
            // Same IDm, distinct internal id -> allowed
            NfcCard(id = "id-2", name = "Card 02FE", idm = "012E000000114514", idmHeadOverride = IdmHeadOverride.IDM_02FE),
            // Duplicate within the same import payload -> skipped
            NfcCard(id = "id-2", name = "Card 02FE Dup", idm = "012E000000114514"),
            // Missing/blank id -> assigned fresh id and kept
            NfcCard(id = "", name = "Legacy No Id", idm = "012E000000114514")
        )

        var seq = 0
        val result = mergeImportedCards(existing, imported) { "gen-${++seq}" }

        assertEquals(2, result.duplicateCount)
        assertEquals(2, result.added.size)
        assertEquals(listOf("id-1", "id-2", "gen-1"), result.merged.map { it.id })
        assertEquals(IdmHeadOverride.IDM_02FE, result.merged[1].resolvedConfig().idmHeadOverride)
    }

    @Test
    fun `reorderCardsByIds preserves concurrent additions and ignores missing ids`() {
        val c1 = NfcCard(id = "1", name = "A", idm = "012E000000000001")
        val c2 = NfcCard(id = "2", name = "B", idm = "012E000000000002")
        val c3 = NfcCard(id = "3", name = "C", idm = "012E000000000003")
        val c4 = NfcCard(id = "4", name = "D", idm = "012E000000000004")

        val reordered = reorderCardsByIds(
            cards = listOf(c1, c2, c3, c4),
            orderedIds = listOf("3", "999", "1", "2")
        )
        assertEquals(listOf("3", "1", "2", "4"), reordered.map { it.id })
    }

    @Test
    fun `recent card tracking caps at 3 and resolves existing shortcuts in order`() {
        var recent = emptyList<String>()
        recent = pushRecentCardId(recent, "a")
        recent = pushRecentCardId(recent, "b")
        recent = pushRecentCardId(recent, "c")
        recent = pushRecentCardId(recent, "d")
        assertEquals(listOf("d", "c", "b"), recent)

        recent = pushRecentCardId(recent, "b")
        assertEquals(listOf("b", "d", "c"), recent)
        assertEquals(listOf("b", "d", "c"), parseRecentCardIds("b, d, c, a"))

        val cards = listOf(
            NfcCard(id = "c", name = "Card C", idm = "012E000000000003"),
            NfcCard(id = "b", name = "Card B", idm = "012E000000000002")
        )
        val resolved = CardShortcutManager.resolveRecentCards(cards, recent)
        assertEquals(listOf("b", "c"), resolved.map { it.id })
    }
}
