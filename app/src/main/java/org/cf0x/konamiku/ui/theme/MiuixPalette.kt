package org.cf0x.konamiku.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import top.yukonga.miuix.kmp.theme.Colors

/**
 * Mirrors active MIUIX [Colors] into a Material3 [ColorScheme] so any shared
 * Material widgets (e.g. SnackbarHost, ripple/text defaults) match MIUIX surfaces.
 */
internal fun miuixMaterialFallbackScheme(isDark: Boolean, miuix: Colors): ColorScheme {
    val base = if (isDark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = miuix.primary,
        onPrimary = miuix.onPrimary,
        primaryContainer = miuix.primaryContainer,
        onPrimaryContainer = miuix.onPrimaryContainer,
        secondary = miuix.secondary,
        onSecondary = miuix.onSecondary,
        secondaryContainer = miuix.secondaryContainer,
        onSecondaryContainer = miuix.onSecondaryContainer,
        tertiary = miuix.tertiaryContainer,
        onTertiary = miuix.onTertiaryContainer,
        tertiaryContainer = miuix.tertiaryContainer,
        onTertiaryContainer = miuix.onTertiaryContainer,
        error = miuix.error,
        onError = miuix.onError,
        errorContainer = miuix.errorContainer,
        onErrorContainer = miuix.onErrorContainer,
        background = miuix.surface,
        onBackground = miuix.onSurface,
        surface = miuix.surface,
        onSurface = miuix.onSurface,
        surfaceVariant = miuix.surfaceVariant,
        onSurfaceVariant = miuix.onSurfaceVariantSummary,
        surfaceContainerLowest = miuix.surface,
        surfaceContainerLow = miuix.surfaceContainer,
        surfaceContainer = miuix.surfaceContainer,
        surfaceContainerHigh = miuix.surfaceContainerHigh,
        surfaceContainerHighest = miuix.surfaceContainerHighest,
        outline = miuix.outline,
        outlineVariant = miuix.dividerLine
    )
}
