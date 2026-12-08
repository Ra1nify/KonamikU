package org.cf0x.konamiku.ui.screens.settings

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.itos.coui.layout.Footer as CouiFooter
import com.itos.coui.theme.CouiTheme
import top.yukonga.miuix.kmp.basic.BasicComponent as MiuixBasicComponent
import top.yukonga.miuix.kmp.basic.SmallTitle as MiuixSmallTitle
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.preference.ArrowPreference as MiuixArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference as MiuixSwitchPreference
import top.yukonga.miuix.kmp.preference.WindowDropdownPreference as MiuixWindowDropdownPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import org.cf0x.konamiku.data.DesignSystem
import org.cf0x.konamiku.ui.components.DsDivider
import org.cf0x.konamiku.ui.components.DsDropdownButton
import org.cf0x.konamiku.ui.components.DsGroup
import org.cf0x.konamiku.ui.components.DsItem
import org.cf0x.konamiku.ui.components.DsItemPosition
import org.cf0x.konamiku.ui.components.DsSwitch
import org.cf0x.konamiku.ui.components.LocalDsItemPosition
import org.cf0x.konamiku.ui.theme.AppTokens
import org.cf0x.konamiku.ui.theme.DsIcons
import org.cf0x.konamiku.ui.theme.KonamikuSpacing
import org.cf0x.konamiku.ui.theme.LocalDesignSystem
import org.cf0x.konamiku.ui.theme.LocalExpressiveMode

@Composable
fun SettingsSectionHeader(title: String, modifier: Modifier = Modifier) {
    when (LocalDesignSystem.current) {
        DesignSystem.COUI -> DsGroup(title = title, modifier = modifier) {}
        DesignSystem.MIUIX -> MiuixSmallTitle(
            text = title,
            modifier = modifier,
            insideMargin = androidx.compose.foundation.layout.PaddingValues(horizontal = 28.dp, vertical = 8.dp)
        )
        DesignSystem.MATERIAL_YOU -> Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = modifier.padding(start = KonamikuSpacing.xs, bottom = KonamikuSpacing.xs)
        )
    }
}

/**
 * Grouped settings container adapting across COUI (native Group/Divider/Footer),
 * Material 3 Expressive (connected segmented surfaces), and Material 3 Standard (single unified card).
 */
@Composable
fun SettingsGroup(
    items: List<@Composable () -> Unit>,
    modifier: Modifier = Modifier,
    title: String? = null,
    footer: String? = null,
    footerColor: Color = Color.Unspecified
) {
    if (LocalDesignSystem.current == DesignSystem.MIUIX) {
        Column(modifier = modifier.fillMaxWidth()) {
            DsGroup(
                title = title,
                footer = if (footerColor == Color.Unspecified) footer else null
            ) {
                items.forEach { itemContent -> itemContent() }
            }
            if (!footer.isNullOrEmpty() && footerColor != Color.Unspecified) {
                MiuixText(
                    text = footer,
                    style = MiuixTheme.textStyles.footnote1,
                    color = footerColor,
                    modifier = Modifier.padding(horizontal = 28.dp, vertical = 6.dp)
                )
            }
        }
        return
    }
    if (LocalDesignSystem.current == DesignSystem.COUI) {
        Column(modifier = modifier.fillMaxWidth()) {
            DsGroup(
                title = title,
                footer = if (footerColor == Color.Unspecified) footer else null
            ) {
                items.forEachIndexed { index, itemContent ->
                    val pos = when {
                        items.size <= 1 -> DsItemPosition.Single
                        index == 0 -> DsItemPosition.First
                        index == items.lastIndex -> DsItemPosition.Last
                        else -> DsItemPosition.Middle
                    }
                    CompositionLocalProvider(LocalDsItemPosition provides pos) {
                        itemContent()
                    }
                    if (index < items.lastIndex) {
                        DsDivider(hasLeadingIcon = true)
                    }
                }
            }
            if (!footer.isNullOrEmpty() && footerColor != Color.Unspecified) {
                CouiFooter(text = footer, color = footerColor)
            }
        }
        return
    }

    val shapes = AppTokens.shapes
    val isExpressive = LocalExpressiveMode.current
    Column(modifier = modifier.fillMaxWidth()) {
        if (!title.isNullOrEmpty()) {
            SettingsSectionHeader(title = title)
        }
        if (isExpressive) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(KonamikuSpacing.groupItemGap)
            ) {
                items.forEachIndexed { index, itemContent ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = shapes.groupItem(index, items.size),
                        color = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        itemContent()
                    }
                }
            }
        } else {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = shapes.card,
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    items.forEachIndexed { index, itemContent ->
                        itemContent()
                        if (index < items.lastIndex) {
                            DsDivider(hasLeadingIcon = true)
                        }
                    }
                }
            }
        }
        if (!footer.isNullOrEmpty()) {
            Text(
                text = footer,
                style = MaterialTheme.typography.bodySmall,
                color = if (footerColor != Color.Unspecified) {
                    footerColor
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.padding(
                    start = KonamikuSpacing.xs,
                    end = KonamikuSpacing.xs,
                    top = KonamikuSpacing.sm
                )
            )
        }
    }
}

@Composable
fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    expanded: Boolean? = null,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var targetAngle by remember { mutableFloatStateOf(if (expanded == true) 180f else 0f) }
    var isFirst by remember { mutableStateOf(true) }
    LaunchedEffect(expanded) {
        if (isFirst) {
            isFirst = false
        } else if (expanded != null) {
            targetAngle += 180f
        }
    }
    val arrowRotation by animateFloatAsState(
        targetValue = targetAngle,
        animationSpec = AppTokens.motion.fast(),
        label = "expand_arrow"
    )
    if (LocalDesignSystem.current == DesignSystem.MIUIX) {
        val iconStart: @Composable () -> Unit = { MiuixStartIcon(icon, enabled) }
        if (expanded != null) {
            MiuixBasicComponent(
                modifier = modifier,
                title = title,
                summary = subtitle?.takeIf { it.isNotBlank() },
                startAction = iconStart,
                endActions = {
                    Icon(
                        imageVector = DsIcons.chevronDown(),
                        contentDescription = null,
                        tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                        modifier = Modifier
                            .size(20.dp)
                            .graphicsLayer { rotationZ = arrowRotation }
                    )
                },
                enabled = enabled,
                onClick = onClick
            )
        } else {
            MiuixArrowPreference(
                title = title,
                modifier = modifier,
                summary = subtitle?.takeIf { it.isNotBlank() },
                startAction = iconStart,
                enabled = enabled,
                onClick = onClick
            )
        }
        return
    }
    if (LocalDesignSystem.current == DesignSystem.COUI) {
        DsItem(
            modifier = modifier,
            title = title,
            summary = subtitle?.takeIf { it.isNotBlank() },
            icon = {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = CouiTheme.colorScheme.accent
                )
            },
            trailing = if (expanded != null) {
                {
                    Icon(
                        imageVector = DsIcons.chevronDown(),
                        contentDescription = null,
                        tint = CouiTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.graphicsLayer { rotationZ = arrowRotation }
                    )
                }
            } else null,
            showArrow = expanded == null && enabled,
            enabled = enabled,
            onClick = onClick
        )
        return
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .graphicsLayer { alpha = if (enabled) 1f else 0.38f }
            .padding(horizontal = KonamikuSpacing.lg, vertical = KonamikuSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(KonamikuSpacing.md)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (expanded != null) {
            Icon(
                imageVector = DsIcons.chevronDown(),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .size(20.dp)
                    .graphicsLayer { rotationZ = arrowRotation }
            )
        } else {
            Icon(
                imageVector = DsIcons.chevronRight(),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    if (LocalDesignSystem.current == DesignSystem.MIUIX) {
        MiuixSwitchPreference(
            checked = checked,
            onCheckedChange = onCheckedChange,
            title = title,
            modifier = modifier,
            summary = subtitle?.takeIf { it.isNotBlank() },
            startAction = { MiuixStartIcon(icon) }
        )
        return
    }
    if (LocalDesignSystem.current == DesignSystem.COUI) {
        DsItem(
            modifier = modifier,
            title = title,
            summary = subtitle?.takeIf { it.isNotBlank() },
            icon = {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = CouiTheme.colorScheme.accent
                )
            },
            trailing = {
                DsSwitch(
                    checked = checked,
                    onCheckedChange = null,
                    onDragCheckedChange = onCheckedChange
                )
            },
            onClick = { onCheckedChange(!checked) }
        )
        return
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = onCheckedChange
            )
            .padding(horizontal = KonamikuSpacing.lg, vertical = KonamikuSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(KonamikuSpacing.md)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.width(KonamikuSpacing.sm))
        DsSwitch(checked = checked, onCheckedChange = null)
    }
}

@Composable
fun SettingsDropdownRow(
    icon: ImageVector,
    title: String,
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null
) {
    if (LocalDesignSystem.current == DesignSystem.MIUIX) {
        MiuixWindowDropdownPreference(
            items = options,
            selectedIndex = selectedIndex,
            title = title,
            modifier = modifier,
            summary = subtitle?.takeIf { it.isNotBlank() },
            startAction = { MiuixStartIcon(icon) },
            onSelectedIndexChange = onSelect
        )
        return
    }
    if (LocalDesignSystem.current == DesignSystem.COUI) {
        DsItem(
            modifier = modifier,
            title = title,
            summary = subtitle?.takeIf { it.isNotBlank() },
            icon = {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = CouiTheme.colorScheme.accent
                )
            },
            trailing = {
                DsDropdownButton(
                    options = options,
                    selectedIndex = selectedIndex,
                    onOptionSelected = onSelect
                )
            }
        )
        return
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .padding(horizontal = KonamikuSpacing.lg, vertical = KonamikuSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(KonamikuSpacing.md)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        DsDropdownButton(
            options = options,
            selectedIndex = selectedIndex,
            onOptionSelected = onSelect
        )
    }
}

/** Leading icon of a MIUIX preference row: content-colored, 8dp plus the row's built-in 8dp gap. */
@Composable
private fun MiuixStartIcon(icon: ImageVector, enabled: Boolean = true) {
    Icon(
        imageVector = icon,
        contentDescription = null,
        tint = if (enabled) MiuixTheme.colorScheme.onBackground else MiuixTheme.colorScheme.disabledOnSurface,
        modifier = Modifier
            .padding(end = 8.dp)
            .size(24.dp)
    )
}
