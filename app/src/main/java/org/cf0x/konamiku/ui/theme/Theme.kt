package org.cf0x.konamiku.ui.theme

import android.app.Activity
import android.provider.Settings
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Surface
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.itos.coui.dialog.CouiDialogDefaults
import com.itos.coui.effect.LocalCouiContourGlowEnabled
import com.itos.coui.material3.CouiMaterial3Style
import com.itos.coui.menu.ProvideCouiMenuBackdrop
import com.itos.coui.theme.CouiColor
import com.itos.coui.theme.CouiColorScheme
import com.itos.coui.theme.CouiTheme
import com.itos.coui.theme.CouiTypography
import com.itos.coui.theme.LocalCouiDarkTheme
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamiccolor.ColorSpec
import com.materialkolor.material3.DynamicMaterialExpressiveTheme
import com.materialkolor.material3.DynamicMaterialTheme
import org.cf0x.konamiku.data.ColorSource
import org.cf0x.konamiku.data.validatedPalettePair
import org.cf0x.konamiku.data.CouiColorMode
import org.cf0x.konamiku.data.CouiMaterialStyle
import org.cf0x.konamiku.data.DesignSystem
import org.cf0x.konamiku.data.ThemeMode

val LocalDesignSystem = staticCompositionLocalOf { DesignSystem.MATERIAL_YOU_EXPRESSIVE }
val LocalCouiColorMode = staticCompositionLocalOf { CouiColorMode.NATIVE }
val LocalCouiMaterialStyle = staticCompositionLocalOf { CouiMaterialStyle.BLUR }

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private val ZeroDurationMotionScheme = object : MotionScheme {
    override fun <T> defaultSpatialSpec(): FiniteAnimationSpec<T> = tween(0)
    override fun <T> fastSpatialSpec(): FiniteAnimationSpec<T> = tween(0)
    override fun <T> slowSpatialSpec(): FiniteAnimationSpec<T> = tween(0)
    override fun <T> defaultEffectsSpec(): FiniteAnimationSpec<T> = tween(0)
    override fun <T> fastEffectsSpec(): FiniteAnimationSpec<T> = tween(0)
    override fun <T> slowEffectsSpec(): FiniteAnimationSpec<T> = tween(0)
}

/** Semantic status colors resolved strictly from the active design system. */
object DsSemanticColors {
    @Composable
    fun accent(): Color = if (LocalDesignSystem.current == DesignSystem.COUI) {
        CouiTheme.colorScheme.accent
    } else {
        MaterialTheme.colorScheme.primary
    }

    @Composable
    fun success(): Color = if (LocalDesignSystem.current == DesignSystem.COUI) {
        if (CouiTheme.isDark) CouiColor.Night.GREEN else CouiColor.Day.GREEN
    } else {
        MaterialTheme.colorScheme.primary
    }

    @Composable
    fun warning(): Color = if (LocalDesignSystem.current == DesignSystem.COUI) {
        if (CouiTheme.isDark) CouiColor.Night.YELLOW else CouiColor.Day.ORANGE
    } else {
        MaterialTheme.colorScheme.tertiary
    }

    @Composable
    fun destructive(): Color = if (LocalDesignSystem.current == DesignSystem.COUI) {
        CouiDialogDefaults.themeColors(CouiTheme.isDark).destructive
    } else {
        MaterialTheme.colorScheme.error
    }
}

/** Root theme wrapper supporting Material 3 Expressive and COUI-Kit design languages. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun KonamikuTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    colorSource: ColorSource = ColorSource.PRESET,
    seedColor: Color = Color(0xFF6750A4),
    paletteStyle: PaletteStyle = PaletteStyle.Expressive,
    paletteSpecVersion: ColorSpec.SpecVersion = ColorSpec.SpecVersion.SPEC_2025,
    designSystem: DesignSystem = DesignSystem.MATERIAL_YOU_EXPRESSIVE,
    couiColorMode: CouiColorMode = CouiColorMode.NATIVE,
    couiMaterialStyle: CouiMaterialStyle = CouiMaterialStyle.BLUR,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = !isDark
            isAppearanceLightNavigationBars = !isDark
        }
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

    val effectivePalette = remember(paletteStyle, paletteSpecVersion) {
        validatedPalettePair(paletteStyle, paletteSpecVersion)
    }
    val effectivePaletteStyle = effectivePalette.first
    val effectivePaletteSpecVersion = effectivePalette.second

    val isCoui = designSystem == DesignSystem.COUI
    val tokens = remember(isCoui, reduceMotion) {
        buildKonamikuTokens(isExpressive = !isCoui, reduceMotion = reduceMotion)
    }
    val typography = remember(isCoui) { getTypography(isExpressive = !isCoui) }
    val motionScheme = remember(reduceMotion) {
        if (reduceMotion) ZeroDurationMotionScheme else MotionScheme.expressive()
    }

    // Switching design system or color mode swaps the theme wrapper below; moving the app
    // content instead of recreating it keeps navigation, scroll and dialog state intact.
    val currentContent by rememberUpdatedState(content)
    val movableContent = remember { movableContentOf { currentContent() } }

    CompositionLocalProvider(
        LocalDesignSystem provides designSystem,
        LocalCouiColorMode provides couiColorMode,
        LocalCouiMaterialStyle provides couiMaterialStyle,
        LocalKonamikuTokens provides tokens,
        LocalReducedMotion provides reduceMotion
    ) {
        when (designSystem) {
            DesignSystem.MATERIAL_YOU_EXPRESSIVE -> {
                DynamicMaterialExpressiveTheme(
                    seedColor = effectiveSeed,
                    motionScheme = motionScheme,
                    isDark = isDark,
                    animate = !reduceMotion,
                    style = effectivePaletteStyle,
                    specVersion = effectivePaletteSpecVersion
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
                            style = effectivePaletteStyle,
                            specVersion = effectivePaletteSpecVersion,
                            typography = typography,
                            shapes = tokens.shapes.materialShapes
                        ) {
                            val m3Style = remember { CouiMaterial3Style(useHctColors = true) }
                            val couiDefaults = m3Style.themeDefaults(isDark)
                            val materialColors = MaterialTheme.colorScheme
                            val couiColors = if (isDark) {
                                couiDefaults.colorScheme
                            } else {
                                couiDefaults.colorScheme.withLightPageContrast(materialColors)
                            }
                            CouiTheme(
                                darkTheme = isDark,
                                colorScheme = couiColors,
                                typography = couiDefaults.typography,
                                materialTint = couiDefaults.materialTint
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
                }
            }
        }
    }
}

/**
 * COUI-Kit's Material 3 mapping paints cards with surfaceBright and the page with background,
 * both tone 98 in a light scheme, so cards disappear into the page. Follow COUI's native light
 * scheme instead: a tinted page (surfaceContainer, tone 94) under brighter cards
 * (surfaceContainerLowest, tone 100). Dark schemes already separate them (tone 6 vs 24).
 */
private fun CouiColorScheme.withLightPageContrast(colors: ColorScheme): CouiColorScheme =
    copy(background = colors.surfaceContainer, card = colors.surfaceContainerLowest)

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
