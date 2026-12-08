package org.cf0x.konamiku.data

import kotlin.test.Test
import kotlin.test.assertEquals

class DesignSystemDetectionTest {

    @Test
    fun hyperOsDefaultsToMiuix() {
        val props = mapOf(
            "ro.mi.os.version.name" to "OS2.0",
            "ro.miui.ui.version.name" to "V816"
        )
        assertEquals(DesignSystem.MIUIX, DesignSystem.detectFromProperties { props[it].orEmpty() })
    }

    @Test
    fun miuiDefaultsToMiuix() {
        val props = mapOf("ro.miui.ui.version.name" to "V140")
        assertEquals(DesignSystem.MIUIX, DesignSystem.detectFromProperties { props[it].orEmpty() })
    }

    @Test
    fun colorOsAndOnePlusOplusRomDefaultsToCoui() {
        val props = mapOf("ro.build.version.oplusrom" to "V15.0.0")
        assertEquals(DesignSystem.COUI, DesignSystem.detectFromProperties { props[it].orEmpty() })
    }

    @Test
    fun legacyColorOsAndRealmeAndOxygenDefaultsToCoui() {
        assertEquals(
            DesignSystem.COUI,
            DesignSystem.detectFromProperties { if (it == "ro.build.version.opporom") "V7.1" else "" }
        )
        assertEquals(
            DesignSystem.COUI,
            DesignSystem.detectFromProperties { if (it == "ro.build.version.realmeui") "V5.0" else "" }
        )
        assertEquals(
            DesignSystem.COUI,
            DesignSystem.detectFromProperties { if (it == "ro.oxygen.version") "14.0" else "" }
        )
    }

    @Test
    fun aospOrOtherOemDefaultsToMaterialYou() {
        assertEquals(DesignSystem.MATERIAL_YOU, DesignSystem.detectFromProperties { "" })
    }
}
