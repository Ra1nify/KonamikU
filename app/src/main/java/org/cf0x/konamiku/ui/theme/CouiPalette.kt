package org.cf0x.konamiku.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.itos.coui.theme.CouiColorScheme
import com.itos.coui.theme.CouiPresets

/**
 * Resolves ColorOS 17 native neutral surfaces while honoring the user's accent color
 * (system dynamic primary or custom seed).
 */
internal fun couiNativeColorScheme(isDark: Boolean, accentSeed: Color): CouiColorScheme {
    val base = if (isDark) CouiPresets.Dark else CouiPresets.Light
    val onAccent = if (accentSeed.luminance() > 0.6f) Color.Black else Color.White
    return base.copy(
        accent = accentSeed,
        onAccent = onAccent,
        accentOnSurface = accentSeed,
        checkboxAccent = accentSeed,
        menuCheckboxAccent = accentSeed
    )
}

internal fun couiNativeMaterialFallbackScheme(isDark: Boolean, accentSeed: Color): ColorScheme {
    val coui = couiNativeColorScheme(isDark, accentSeed)
    val base = if (isDark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = coui.accent,
        onPrimary = coui.onAccent,
        primaryContainer = coui.accent.copy(alpha = if (isDark) 0.24f else 0.14f),
        onPrimaryContainer = if (isDark) coui.onSurface else coui.accent,
        secondary = coui.accent,
        onSecondary = coui.onAccent,
        secondaryContainer = coui.accent.copy(alpha = if (isDark) 0.24f else 0.14f),
        onSecondaryContainer = if (isDark) coui.onSurface else coui.accent,
        background = coui.background,
        onBackground = coui.onSurface,
        surface = coui.surface,
        onSurface = coui.onSurface,
        onSurfaceVariant = coui.onSurfaceVariant,
        surfaceContainerLowest = coui.background,
        surfaceContainerLow = coui.card,
        surfaceContainer = coui.surface,
        surfaceContainerHigh = coui.container,
        outline = coui.onSurfaceVariant.copy(alpha = 0.6f),
        outlineVariant = coui.outlineVariant
    )
}
