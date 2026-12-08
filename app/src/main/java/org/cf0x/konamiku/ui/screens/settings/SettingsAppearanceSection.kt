package org.cf0x.konamiku.ui.screens.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.materialkolor.PaletteStyle
import org.cf0x.konamiku.R
import org.cf0x.konamiku.data.ColorSource
import org.cf0x.konamiku.data.CouiColorMode
import org.cf0x.konamiku.data.CouiMaterialStyle
import org.cf0x.konamiku.data.DesignSystem
import org.cf0x.konamiku.data.MiuixColorMode
import org.cf0x.konamiku.data.NavigationMode
import org.cf0x.konamiku.data.ThemeMode
import org.cf0x.konamiku.ui.components.ColorPickerWheel
import org.cf0x.konamiku.ui.components.DsBottomSheet
import org.cf0x.konamiku.ui.components.DsButton
import org.cf0x.konamiku.ui.components.DsButtonStyle
import org.cf0x.konamiku.ui.components.DsDivider
import org.cf0x.konamiku.ui.components.DsItem
import org.cf0x.konamiku.ui.components.DsRadioButton
import org.cf0x.konamiku.ui.components.dsClickable
import org.cf0x.konamiku.ui.theme.AppTokens
import org.cf0x.konamiku.ui.theme.DsIcons
import org.cf0x.konamiku.ui.theme.KonamikuSpacing
import org.cf0x.konamiku.ui.theme.LocalDesignSystem
import org.cf0x.konamiku.ui.theme.MonospaceNumericStyle

@Composable
fun SettingsAppearanceSection(
    supportsMonet: Boolean,
    designSystem: DesignSystem,
    onDesignSystemChange: (DesignSystem) -> Unit,
    couiColorMode: CouiColorMode,
    onCouiColorModeChange: (CouiColorMode) -> Unit,
    couiMaterialStyle: CouiMaterialStyle,
    onCouiMaterialStyleChange: (CouiMaterialStyle) -> Unit,
    miuixColorMode: MiuixColorMode,
    onMiuixColorModeChange: (MiuixColorMode) -> Unit,
    navMode: NavigationMode,
    onNavModeChange: (NavigationMode) -> Unit,
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    colorSource: ColorSource,
    onColorSourceChange: (ColorSource) -> Unit,
    savedColor: Color,
    onSaveColor: (Color) -> Unit,
    paletteStyle: PaletteStyle,
    onPaletteStyleChange: (PaletteStyle) -> Unit,
    isExpressive: Boolean,
    onExpressiveChange: (Boolean) -> Unit,
    languageItem: @Composable () -> Unit
) {
    val isCoui = designSystem == DesignSystem.COUI
    val isMiuix = designSystem == DesignSystem.MIUIX
    val items = buildList<@Composable () -> Unit> {
        add {
            SettingsDropdownRow(
                icon = DsIcons.designSystem(),
                title = stringResource(R.string.setting_design_system),
                options = listOf(
                    stringResource(R.string.setting_design_material_you),
                    stringResource(R.string.setting_design_coui),
                    stringResource(R.string.setting_design_miuix)
                ),
                selectedIndex = designSystem.ordinal,
                onSelect = { onDesignSystemChange(DesignSystem.entries[it]) }
            )
        }
        add {
            SettingsDropdownRow(
                icon = DsIcons.navLayout(),
                title = stringResource(R.string.setting_nav_layout),
                options = listOf(
                    stringResource(R.string.setting_nav_auto),
                    stringResource(R.string.setting_nav_bottom),
                    stringResource(R.string.setting_nav_rail)
                ),
                selectedIndex = navMode.ordinal,
                onSelect = { onNavModeChange(NavigationMode.entries[it]) }
            )
        }
        add {
            SettingsDropdownRow(
                icon = DsIcons.darkMode(),
                title = stringResource(R.string.setting_theme_mode),
                options = listOf(
                    stringResource(R.string.setting_theme_system),
                    stringResource(R.string.setting_theme_light),
                    stringResource(R.string.setting_theme_dark)
                ),
                selectedIndex = themeMode.ordinal,
                onSelect = { onThemeModeChange(ThemeMode.entries[it]) }
            )
        }
        if (isCoui) {
            add {
                SettingsDropdownRow(
                    icon = DsIcons.palette(),
                    title = stringResource(R.string.setting_coui_color_mode),
                    options = listOf(
                        stringResource(R.string.setting_coui_color_native),
                        stringResource(R.string.setting_coui_color_accent)
                    ),
                    selectedIndex = couiColorMode.ordinal,
                    onSelect = { onCouiColorModeChange(CouiColorMode.entries[it]) }
                )
            }
            add {
                SettingsDropdownRow(
                    icon = DsIcons.materialStyle(),
                    title = stringResource(R.string.setting_coui_material_style),
                    options = listOf(
                        stringResource(R.string.setting_coui_material_solid),
                        stringResource(R.string.setting_coui_material_blur),
                        stringResource(R.string.setting_coui_material_glass)
                    ),
                    selectedIndex = couiMaterialStyle.ordinal,
                    onSelect = { onCouiMaterialStyleChange(CouiMaterialStyle.entries[it]) }
                )
            }
            add {
                ColorSourceItem(
                    supportsMonet = supportsMonet,
                    colorSource = colorSource,
                    savedColor = savedColor,
                    onColorSourceChange = onColorSourceChange,
                    onSaveColor = onSaveColor
                )
            }
            if (couiColorMode == CouiColorMode.ACCENT) {
                add {
                    PaletteStyleItem(
                        current = paletteStyle,
                        onSelect = onPaletteStyleChange
                    )
                }
            }
        } else if (isMiuix) {
            add {
                SettingsDropdownRow(
                    icon = DsIcons.palette(),
                    title = stringResource(R.string.setting_miuix_color_mode),
                    options = listOf(
                        stringResource(R.string.setting_coui_color_native),
                        stringResource(R.string.setting_coui_color_accent)
                    ),
                    selectedIndex = miuixColorMode.ordinal,
                    onSelect = { onMiuixColorModeChange(MiuixColorMode.entries[it]) }
                )
            }
            if (miuixColorMode == MiuixColorMode.MONET) {
                add {
                    ColorSourceItem(
                        supportsMonet = supportsMonet,
                        colorSource = colorSource,
                        savedColor = savedColor,
                        onColorSourceChange = onColorSourceChange,
                        onSaveColor = onSaveColor
                    )
                }
                add {
                    PaletteStyleItem(
                        current = paletteStyle,
                        onSelect = onPaletteStyleChange
                    )
                }
            }
        } else {
            add {
                ColorSourceItem(
                    supportsMonet = supportsMonet,
                    colorSource = colorSource,
                    savedColor = savedColor,
                    onColorSourceChange = onColorSourceChange,
                    onSaveColor = onSaveColor
                )
            }
            add {
                PaletteStyleItem(
                    current = paletteStyle,
                    onSelect = onPaletteStyleChange
                )
            }
            add {
                SettingsSwitchRow(
                    icon = DsIcons.expressive(),
                    title = stringResource(R.string.setting_theme_expressive),
                    subtitle = stringResource(R.string.setting_theme_expressive_desc),
                    checked = isExpressive,
                    onCheckedChange = onExpressiveChange
                )
            }
        }
        add(languageItem)
    }

    SettingsGroup(
        title = stringResource(R.string.setting_personalization),
        items = items
    )
}

@Composable
private fun ColorSourceItem(
    supportsMonet: Boolean,
    colorSource: ColorSource,
    savedColor: Color,
    onColorSourceChange: (ColorSource) -> Unit,
    onSaveColor: (Color) -> Unit
) {
    var previewColor by remember(savedColor) { mutableStateOf(savedColor) }
    var showPicker by rememberSaveable { mutableStateOf(false) }
    val motion = AppTokens.motion

    val colorOptions = if (supportsMonet) {
        listOf(
            stringResource(R.string.setting_color_system),
            stringResource(R.string.setting_color_custom)
        )
    } else {
        listOf(stringResource(R.string.setting_color_custom))
    }
    val selectedIndex = if (supportsMonet && colorSource == ColorSource.MONET) 0 else if (supportsMonet) 1 else 0

    if (LocalDesignSystem.current != DesignSystem.MATERIAL_YOU) {
        Column(modifier = Modifier.fillMaxWidth()) {
            SettingsDropdownRow(
                icon = DsIcons.painter(),
                title = stringResource(R.string.setting_color_source),
                options = colorOptions,
                selectedIndex = selectedIndex,
                onSelect = { index ->
                    val next = if (supportsMonet && index == 0) ColorSource.MONET else ColorSource.PRESET
                    onColorSourceChange(next)
                    if (next == ColorSource.PRESET) {
                        showPicker = true
                    } else {
                        showPicker = false
                    }
                }
            )
            if (colorSource == ColorSource.PRESET) {
                DsDivider(hasLeadingIcon = true)
                DsItem(
                    title = stringResource(R.string.setting_color_custom),
                    summary = "#%06X".format(savedColor.toArgb() and 0xFFFFFF),
                    icon = {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(savedColor)
                        )
                    },
                    showArrow = true,
                    onClick = { showPicker = true }
                )
            }
        }
        DsBottomSheet(
            visible = showPicker,
            onDismissRequest = { previewColor = savedColor; showPicker = false },
            title = stringResource(R.string.setting_color_source),
            confirmText = stringResource(R.string.card_add_confirm),
            onConfirm = { onSaveColor(previewColor); showPicker = false },
            dismissText = stringResource(R.string.card_add_cancel)
        ) {
            ColorPickerWheel(
                initialColor = previewColor,
                onColorChanged = { previewColor = it }
            )
        }
        return
    }

    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
        SettingsDropdownRow(
            icon = DsIcons.painter(),
            title = stringResource(R.string.setting_color_source),
            options = colorOptions,
            selectedIndex = selectedIndex,
            onSelect = { index ->
                val next = if (supportsMonet && index == 0) ColorSource.MONET else ColorSource.PRESET
                onColorSourceChange(next)
                showPicker = next == ColorSource.PRESET && !showPicker
            }
        )

        AnimatedVisibility(
            visible = colorSource == ColorSource.PRESET && !showPicker,
            enter = fadeIn(motion.fast()),
            exit = fadeOut(motion.fast()),
            modifier = Modifier.padding(horizontal = KonamikuSpacing.lg, vertical = KonamikuSpacing.sm)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .dsClickable(shape = RoundedCornerShape(10.dp)) { showPicker = true }
                    .padding(vertical = KonamikuSpacing.xs, horizontal = KonamikuSpacing.xs),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(KonamikuSpacing.md)
            ) {
                Surface(
                    modifier = Modifier.size(28.dp),
                    shape = AppTokens.shapes.control,
                    color = savedColor
                ) {}
                Text(
                    text = "#%06X".format(savedColor.toArgb() and 0xFFFFFF),
                    style = MaterialTheme.typography.bodyMedium.merge(MonospaceNumericStyle),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        AnimatedVisibility(
            visible = colorSource == ColorSource.PRESET && showPicker,
            enter = expandVertically(motion.contentSize()) + fadeIn(motion.fast()),
            exit = shrinkVertically(motion.contentSize()) + fadeOut(motion.fast())
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(KonamikuSpacing.md)) {
                ColorPickerWheel(
                    initialColor = previewColor,
                    onColorChanged = { previewColor = it },
                    modifier = Modifier.padding(top = KonamikuSpacing.xs)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DsButton(
                        text = stringResource(R.string.card_add_cancel),
                        onClick = { previewColor = savedColor; showPicker = false },
                        style = DsButtonStyle.Text
                    )
                    Spacer(Modifier.width(KonamikuSpacing.sm))
                    DsButton(
                        text = stringResource(R.string.card_add_confirm),
                        onClick = { onSaveColor(previewColor); showPicker = false },
                        style = DsButtonStyle.Primary
                    )
                }
            }
        }
    }
}

@Composable
private fun PaletteStyleItem(current: PaletteStyle, onSelect: (PaletteStyle) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val motion = AppTokens.motion

    val options = listOf(
        PaletteStyle.TonalSpot to stringResource(R.string.setting_palette_style_tonalspot),
        PaletteStyle.Neutral to stringResource(R.string.setting_palette_style_neutral),
        PaletteStyle.Vibrant to stringResource(R.string.setting_palette_style_vibrant),
        PaletteStyle.Expressive to stringResource(R.string.setting_palette_style_expressive),
        PaletteStyle.Monochrome to stringResource(R.string.setting_palette_style_monochrome),
        PaletteStyle.Fidelity to stringResource(R.string.setting_palette_style_fidelity),
        PaletteStyle.Rainbow to stringResource(R.string.setting_palette_style_rainbow)
    )

    if (LocalDesignSystem.current != DesignSystem.MATERIAL_YOU) {
        val selectedIndex = options.indexOfFirst { it.first == current }.coerceAtLeast(0)
        SettingsDropdownRow(
            icon = DsIcons.colorize(),
            title = stringResource(R.string.setting_palette_style),
            options = options.map { it.second },
            selectedIndex = selectedIndex,
            onSelect = { idx -> options.getOrNull(idx)?.first?.let(onSelect) }
        )
        return
    }

    Column {
        SettingsActionRow(
            icon = DsIcons.colorize(),
            title = stringResource(R.string.setting_palette_style),
            subtitle = if (expanded) null else options.firstOrNull { it.first == current }?.second ?: "",
            expanded = expanded,
            onClick = { expanded = !expanded }
        )

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(motion.contentSize()) + fadeIn(motion.fast()),
            exit = shrinkVertically(motion.contentSize()) + fadeOut(motion.fast())
        ) {
            Column(
                modifier = Modifier.padding(
                    start = KonamikuSpacing.lg,
                    end = KonamikuSpacing.lg,
                    bottom = KonamikuSpacing.md
                )
            ) {
                options.forEach { (style, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .dsClickable(shape = RoundedCornerShape(10.dp)) { expanded = false; onSelect(style) }
                            .padding(vertical = 6.dp, horizontal = KonamikuSpacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(KonamikuSpacing.md)
                    ) {
                        DsRadioButton(
                            selected = current == style
                        )
                        Text(text = label, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}
