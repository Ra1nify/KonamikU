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
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.itos.coui.effect.LocalCouiContourGlowEnabled
import com.itos.coui.material3.CouiMaterial3Style
import com.itos.coui.menu.ProvideCouiMenuBackdrop
import com.itos.coui.theme.CouiTheme
import com.itos.coui.theme.CouiTypography
import com.itos.coui.theme.LocalCouiDarkTheme
import com.materialkolor.PaletteStyle
import com.materialkolor.material3.DynamicMaterialTheme
import org.cf0x.konamiku.data.ColorSource
import org.cf0x.konamiku.data.CouiColorMode
import org.cf0x.konamiku.data.CouiMaterialStyle
import org.cf0x.konamiku.data.DesignSystem
import org.cf0x.konamiku.data.ThemeMode

val LocalDesignSystem = staticCompositionLocalOf { DesignSystem.MATERIAL_YOU }
val LocalCouiMaterialStyle = staticCompositionLocalOf { CouiMaterialStyle.BLUR }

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

    val effectiveExpressive = if (designSystem == DesignSystem.COUI) false else isExpressive
    val tokens = remember(effectiveExpressive, reduceMotion) {
        buildKonamikuTokens(effectiveExpressive, reduceMotion)
    }
    val typography = remember(effectiveExpressive) { getTypography(effectiveExpressive) }

    CompositionLocalProvider(
        LocalDesignSystem provides designSystem,
        LocalCouiMaterialStyle provides couiMaterialStyle,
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
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        content = content
                    )
                }
            }
            DesignSystem.COUI -> {
                CouiInit.ensure()
                when (couiColorMode) {
                    CouiColorMode.NATIVE -> {
                        val palette = remember(isDark, effectiveSeed) {
                            buildCouiPalette(isDark = isDark, accentSeed = effectiveSeed)
                        }
                        val couiColors = remember(palette) { palette.toCouiColorScheme() }
                        val materialColors = remember(palette, isDark) { palette.toMaterialColorScheme(isDark) }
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
                                        Surface(
                                            color = palette.background,
                                            content = content
                                        )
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
                            val m3 = MaterialTheme.colorScheme
                            val m3Style = remember { CouiMaterial3Style(useHctColors = true) }
                            val couiDefaults = m3Style.themeDefaults(isDark)
                            // Override flat M3 surface/background mapping so cards and menus separate from page background.
                            val couiColors = remember(couiDefaults.colorScheme, m3, isDark) {
                                val pageBg = if (isDark) m3.surfaceContainerLowest else m3.surfaceContainer
                                val cardBg = if (isDark) m3.surfaceContainer else m3.surfaceContainerLowest
                                val elevatedBg = m3.surfaceContainerHigh
                                couiDefaults.colorScheme.copy(
                                    surface = cardBg,
                                    container = elevatedBg,
                                    menuSurface = elevatedBg,
                                    background = pageBg,
                                    card = cardBg
                                )
                            }
                            CouiTheme(
                                darkTheme = isDark,
                                colorScheme = couiColors,
                                typography = couiDefaults.typography,
                                materialTint = Color.Transparent
                            ) {
                                CompositionLocalProvider(
                                    LocalCouiDarkTheme provides isDark,
                                    LocalCouiContourGlowEnabled provides (couiMaterialStyle == CouiMaterialStyle.GLASS)
                                ) {
                                    CouiMaterialPageRoot(usesBackdrop = couiMaterialStyle != CouiMaterialStyle.SOLID) {
                                        Surface(
                                            color = couiColors.background,
                                            content = content
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Provides menu backdrop sampling when COUI material style uses blur or glass. */
@Composable
private fun CouiMaterialPageRoot(
    usesBackdrop: Boolean,
    content: @Composable () -> Unit
) {
    if (usesBackdrop) {
        ProvideCouiMenuBackdrop { backdropModifier ->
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
