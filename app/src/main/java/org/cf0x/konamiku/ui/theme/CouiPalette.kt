package org.cf0x.konamiku.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.itos.coui.theme.CouiColorScheme

@Immutable
internal data class CouiPalette(
    val accent: Color,
    val onAccent: Color,
    val background: Color,
    val card: Color,
    val menuSurface: Color,
    val onSurface: Color,
    val onSurfaceVariant: Color,
    val divider: Color,
    val surfaceContainer: Color,
    val surfaceContainerHigh: Color
) {
    fun toCouiColorScheme(): CouiColorScheme = CouiColorScheme(
        accent = accent,
        onAccent = onAccent,
        surface = background,
        container = menuSurface,
        card = card,
        background = background,
        onSurface = onSurface,
        onSurfaceVariant = onSurfaceVariant,
        outlineVariant = divider,
        accentOnSurface = accent,
        menuSurface = menuSurface,
        checkboxAccent = accent,
        menuCheckboxAccent = accent
    )

    fun toMaterialColorScheme(isDark: Boolean): ColorScheme {
        val base = if (isDark) darkColorScheme() else lightColorScheme()
        val accentContainer = accent.copy(alpha = if (isDark) 0.24f else 0.14f)
        val onAccentContainer = if (isDark) Color(0xE6FFFFFF) else accent
        return base.copy(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = accentContainer,
            onPrimaryContainer = onAccentContainer,
            secondary = accent,
            onSecondary = onAccent,
            secondaryContainer = accentContainer,
            onSecondaryContainer = onAccentContainer,
            background = background,
            onBackground = onSurface,
            surface = background,
            onSurface = onSurface,
            onSurfaceVariant = onSurfaceVariant,
            surfaceContainerLowest = if (isDark) Color(0xFF000000) else Color(0xFFFFFFFF),
            surfaceContainerLow = card,
            surfaceContainer = surfaceContainer,
            surfaceContainerHigh = surfaceContainerHigh,
            outline = onSurfaceVariant.copy(alpha = 0.6f),
            outlineVariant = divider
        )
    }
}

internal fun buildCouiPalette(
    isDark: Boolean,
    accentSeed: Color
): CouiPalette {
    val accent = accentSeed
    val onAccent = if (accent.luminance() > 0.6f) Color(0xFF000000) else Color(0xFFFFFFFF)

    return if (isDark) {
        CouiPalette(
            accent = accent,
            onAccent = onAccent,
            background = Color(0xFF000000),
            card = Color(0xFF1C1C1E),
            menuSurface = Color(0xFF242426),
            onSurface = Color(0xE6FFFFFF),
            onSurfaceVariant = Color(0x8AFFFFFF),
            divider = Color(0x33FFFFFF),
            surfaceContainer = Color(0xFF161618),
            surfaceContainerHigh = Color(0xFF242426)
        )
    } else {
        CouiPalette(
            accent = accent,
            onAccent = onAccent,
            background = Color(0xFFF0F1F2),
            card = Color(0xFFFFFFFF),
            menuSurface = Color(0xFFFAFAFA),
            onSurface = Color(0xE6000000),
            onSurfaceVariant = Color(0x8A000000),
            divider = Color(0x1F000000),
            surfaceContainer = Color(0xFFE9EAEB),
            surfaceContainerHigh = Color(0xFFFAFAFA)
        )
    }
}
