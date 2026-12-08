package org.cf0x.konamiku.ui.theme

import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.itos.coui.dialog.CouiDialogDefaults
import com.itos.coui.effect.LocalCouiContourGlowEnabled
import com.itos.coui.material3.CouiMaterial3Style
import com.itos.coui.menu.ProvideCouiMenuBackdrop
import com.itos.coui.theme.CouiColor
import com.itos.coui.theme.CouiTheme
import com.itos.coui.theme.CouiTypography
import com.itos.coui.theme.LocalCouiDarkTheme
import com.materialkolor.PaletteStyle
import com.materialkolor.material3.DynamicMaterialTheme
import top.yukonga.miuix.kmp.basic.Surface as MiuixSurface
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController
import top.yukonga.miuix.kmp.theme.ThemePaletteStyle
import org.cf0x.konamiku.data.ColorSource
import org.cf0x.konamiku.data.CouiColorMode
import org.cf0x.konamiku.data.CouiMaterialStyle
import org.cf0x.konamiku.data.DesignSystem
import org.cf0x.konamiku.data.MiuixColorMode
import org.cf0x.konamiku.data.ThemeMode

val LocalDesignSystem = staticCompositionLocalOf { DesignSystem.MATERIAL_YOU }
val LocalCouiMaterialStyle = staticCompositionLocalOf { CouiMaterialStyle.BLUR }
val LocalMiuixDarkTheme = staticCompositionLocalOf { false }

/** Semantic status colors resolved strictly from the active design system. */
object DsSemanticColors {
    @Composable
    fun accent(): Color = when (LocalDesignSystem.current) {
        DesignSystem.COUI -> CouiTheme.colorScheme.accent
        DesignSystem.MIUIX -> MiuixTheme.colorScheme.primary
        DesignSystem.MATERIAL_YOU -> MaterialTheme.colorScheme.primary
    }

    /**
     * Tint for leading list-item icons. HyperOS lists draw them in the content color
     * (onBackground) rather than the accent; COUI and Material You keep their accent.
     */
    @Composable
    fun itemIcon(): Color = when (LocalDesignSystem.current) {
        DesignSystem.COUI -> CouiTheme.colorScheme.accent
        DesignSystem.MIUIX -> MiuixTheme.colorScheme.onBackground
        DesignSystem.MATERIAL_YOU -> MaterialTheme.colorScheme.primary
    }

    // MIUIX greens/ambers follow the miuix project's own status palette (0xFF36D167 /
    // 0xFFFFB21D) in dark mode; light mode uses darkened variants of the same hues that
    // reach 3:1 contrast against the light surface (0xFFF7F7F7).
    @Composable
    fun success(): Color = when (LocalDesignSystem.current) {
        DesignSystem.COUI -> if (CouiTheme.isDark) CouiColor.Night.GREEN else CouiColor.Day.GREEN
        DesignSystem.MIUIX -> if (LocalMiuixDarkTheme.current) Color(0xFF36D167) else Color(0xFF26A44E)
        DesignSystem.MATERIAL_YOU -> MaterialTheme.colorScheme.primary
    }

    @Composable
    fun warning(): Color = when (LocalDesignSystem.current) {
        DesignSystem.COUI -> if (CouiTheme.isDark) CouiColor.Night.YELLOW else CouiColor.Day.ORANGE
        DesignSystem.MIUIX -> if (LocalMiuixDarkTheme.current) Color(0xFFFFB21D) else Color(0xFFC38000)
        DesignSystem.MATERIAL_YOU -> MaterialTheme.colorScheme.tertiary
    }

    @Composable
    fun destructive(): Color = when (LocalDesignSystem.current) {
        DesignSystem.COUI -> CouiDialogDefaults.themeColors(CouiTheme.isDark).destructive
        DesignSystem.MIUIX -> MiuixTheme.colorScheme.error
        DesignSystem.MATERIAL_YOU -> MaterialTheme.colorScheme.error
    }
}

/** Root theme wrapper supporting Material You and COUI-Kit design languages. */
@Composable
fun KonamikuTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    colorSource: ColorSource = ColorSource.PRESET,
    seedColor: Color = Color(0xFF6750A4),
    isExpressive: Boolean = true,
    paletteStyle: PaletteStyle = PaletteStyle.TonalSpot,
    designSystem: DesignSystem = DesignSystem.MATERIAL_YOU,
    couiColorMode: CouiColorMode = CouiColorMode.NATIVE,
    couiMaterialStyle: CouiMaterialStyle = CouiMaterialStyle.BLUR,
    miuixColorMode: MiuixColorMode = MiuixColorMode.NATIVE,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val reduceMotion = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }

    val effectiveSeed = remember(colorSource, isDark, seedColor) {
        if (colorSource == ColorSource.MONET) {
            val scheme = if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            scheme.primary
        } else {
            seedColor
        }
    }

    val effectiveExpressive = if (designSystem == DesignSystem.MATERIAL_YOU) isExpressive else false
    val tokens = remember(effectiveExpressive, reduceMotion) {
        buildKonamikuTokens(effectiveExpressive, reduceMotion)
    }
    val typography = remember(effectiveExpressive) { getTypography(effectiveExpressive) }

    // Switching design system or color mode swaps the theme wrapper below; moving the app
    // content instead of recreating it keeps navigation, scroll and dialog state intact.
    val currentContent by rememberUpdatedState(content)
    val movableContent = remember { movableContentOf { currentContent() } }

    CompositionLocalProvider(
        LocalDesignSystem provides designSystem,
        LocalCouiMaterialStyle provides couiMaterialStyle,
        LocalMiuixDarkTheme provides isDark,
        LocalKonamikuTokens provides tokens,
        LocalExpressiveMode provides effectiveExpressive,
        LocalReducedMotion provides reduceMotion
    ) {
        when (designSystem) {
            DesignSystem.MATERIAL_YOU -> {
                DynamicMaterialTheme(
                    seedColor = effectiveSeed,
                    isDark = isDark,
                    animate = !reduceMotion,
                    style = paletteStyle,
                    typography = typography,
                    shapes = tokens.shapes.materialShapes
                ) {
                    Surface(color = MaterialTheme.colorScheme.surface) {
                        movableContent()
                    }
                }
            }
            DesignSystem.COUI -> {
                CouiInit.ensure()
                when (couiColorMode) {
                    CouiColorMode.NATIVE -> {
                        val couiColors = remember(isDark, effectiveSeed) {
                            couiNativeColorScheme(isDark = isDark, accentSeed = effectiveSeed)
                        }
                        val materialColors = remember(isDark, effectiveSeed) {
                            couiNativeMaterialFallbackScheme(isDark = isDark, accentSeed = effectiveSeed)
                        }
                        val couiTypography = remember { CouiTypography() }

                        MaterialTheme(
                            colorScheme = materialColors,
                            typography = typography,
                            shapes = tokens.shapes.materialShapes
                        ) {
                            CouiTheme(
                                darkTheme = isDark,
                                colorScheme = couiColors,
                                typography = couiTypography,
                                materialTint = Color.Transparent
                            ) {
                                CompositionLocalProvider(
                                    LocalCouiDarkTheme provides isDark,
                                    LocalCouiContourGlowEnabled provides (couiMaterialStyle == CouiMaterialStyle.GLASS)
                                ) {
                                    CouiMaterialPageRoot(usesBackdrop = couiMaterialStyle != CouiMaterialStyle.SOLID) {
                                        Surface(color = couiColors.background) {
                                            movableContent()
                                        }
                                    }
                                }
                            }
                        }
                    }
                    CouiColorMode.ACCENT -> {
                        DynamicMaterialTheme(
                            seedColor = effectiveSeed,
                            isDark = isDark,
                            animate = !reduceMotion,
                            style = paletteStyle,
                            typography = typography,
                            shapes = tokens.shapes.materialShapes
                        ) {
                            val m3Style = remember { CouiMaterial3Style(useHctColors = true) }
                            val couiDefaults = m3Style.themeDefaults(isDark)
                            CouiTheme(
                                darkTheme = isDark,
                                colorScheme = couiDefaults.colorScheme,
                                typography = couiDefaults.typography,
                                materialTint = couiDefaults.materialTint
                            ) {
                                CompositionLocalProvider(
                                    LocalCouiDarkTheme provides isDark,
                                    LocalCouiContourGlowEnabled provides (couiMaterialStyle == CouiMaterialStyle.GLASS)
                                ) {
                                    CouiMaterialPageRoot(usesBackdrop = couiMaterialStyle != CouiMaterialStyle.SOLID) {
                                        Surface(color = couiDefaults.colorScheme.background) {
                                            movableContent()
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            DesignSystem.MIUIX -> {
                // Both modes go through miuix's own ThemeController so components see the
                // matching LocalColorSchemeMode (isDynamicColor) and Monet uses miuix's
                // seed-to-scheme mapping with the same seed and palette style as the other systems.
                val schemeMode = when (miuixColorMode) {
                    MiuixColorMode.NATIVE -> if (isDark) ColorSchemeMode.Dark else ColorSchemeMode.Light
                    MiuixColorMode.MONET -> if (isDark) ColorSchemeMode.MonetDark else ColorSchemeMode.MonetLight
                }
                val miuixPaletteStyle = paletteStyle.toMiuixPaletteStyle()
                val controller = remember(schemeMode, effectiveSeed, miuixPaletteStyle, isDark) {
                    ThemeController(
                        colorSchemeMode = schemeMode,
                        keyColor = effectiveSeed,
                        paletteStyle = miuixPaletteStyle,
                        isDark = isDark
                    )
                }
                MiuixTheme(controller = controller) {
                    val miuixColors = MiuixTheme.colorScheme
                    // MiuixTheme updates one Colors instance in place, so key on the controller.
                    val materialColors = remember(controller) {
                        miuixMaterialFallbackScheme(isDark = isDark, miuix = miuixColors)
                    }
                    MaterialTheme(
                        colorScheme = materialColors,
                        typography = typography,
                        shapes = tokens.shapes.materialShapes
                    ) {
                        MiuixSurface(color = miuixColors.surface) {
                            movableContent()
                        }
                    }
                }
            }
        }
    }
}

private fun PaletteStyle.toMiuixPaletteStyle(): ThemePaletteStyle = when (this) {
    PaletteStyle.TonalSpot -> ThemePaletteStyle.TonalSpot
    PaletteStyle.Neutral -> ThemePaletteStyle.Neutral
    PaletteStyle.Vibrant -> ThemePaletteStyle.Vibrant
    PaletteStyle.Expressive -> ThemePaletteStyle.Expressive
    PaletteStyle.Rainbow -> ThemePaletteStyle.Rainbow
    PaletteStyle.FruitSalad -> ThemePaletteStyle.FruitSalad
    PaletteStyle.Monochrome -> ThemePaletteStyle.Monochrome
    PaletteStyle.Fidelity -> ThemePaletteStyle.Fidelity
    PaletteStyle.Content -> ThemePaletteStyle.Content
    else -> ThemePaletteStyle.TonalSpot
}

/**
 * Provides menu backdrop sampling when COUI material style uses blur or glass. The page root is
 * an opaque Surface, so the window source only goes offscreen while a menu, dialog or sheet
 * samples it instead of re-rendering a full-window layer on every frame.
 */
@Composable
private fun CouiMaterialPageRoot(
    usesBackdrop: Boolean,
    content: @Composable () -> Unit
) {
    if (usesBackdrop) {
        ProvideCouiMenuBackdrop(isolateContent = false) { backdropModifier ->
            Box(modifier = Modifier.fillMaxSize().then(backdropModifier)) {
                content()
            }
        }
    } else {
        Box(modifier = Modifier.fillMaxSize()) {
            content()
        }
    }
}
