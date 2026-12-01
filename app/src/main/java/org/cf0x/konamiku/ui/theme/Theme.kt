package org.cf0x.konamiku.ui.theme

import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.materialkolor.PaletteStyle
import com.materialkolor.material3.DynamicMaterialTheme
import org.cf0x.konamiku.data.ColorSource
import org.cf0x.konamiku.data.ThemeMode

/** Root Material 3 theme wrapper supporting Monet, custom seed, palette style, and reduced motion. */
@Composable
fun KonamikuTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    colorSource: ColorSource = ColorSource.PRESET,
    seedColor: Color = Color(0xFF6750A4),
    isExpressive: Boolean = true,
    paletteStyle: PaletteStyle = PaletteStyle.TonalSpot,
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
        if (colorSource == ColorSource.MONET && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val scheme = if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            scheme.primary
        } else {
            seedColor
        }
    }

    val tokens = remember(isExpressive, reduceMotion) {
        buildKonamikuTokens(isExpressive, reduceMotion)
    }
    val typography = remember(isExpressive) { getTypography(isExpressive) }

    CompositionLocalProvider(
        LocalKonamikuTokens provides tokens,
        LocalExpressiveMode provides isExpressive,
        LocalReducedMotion provides reduceMotion
    ) {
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
}
