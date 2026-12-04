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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.theme.CouiTheme
import org.cf0x.konamiku.data.DesignSystem
import org.cf0x.konamiku.ui.components.dsClickable
import org.cf0x.konamiku.ui.components.DsDivider
import org.cf0x.konamiku.ui.components.DsDropdownButton
import org.cf0x.konamiku.ui.components.DsGroup
import org.cf0x.konamiku.ui.components.DsItem
import org.cf0x.konamiku.ui.components.DsSwitch
import org.cf0x.konamiku.ui.theme.AppTokens
import org.cf0x.konamiku.ui.theme.DsIcons
import org.cf0x.konamiku.ui.theme.KonamikuSpacing
import org.cf0x.konamiku.ui.theme.LocalDesignSystem

@Composable
fun SettingsSectionHeader(title: String, modifier: Modifier = Modifier) {
    if (LocalDesignSystem.current == DesignSystem.COUI) {
        CouiText(
            text = title,
            kind = CouiTextKind.GroupTitle,
            color = CouiTheme.colorScheme.onSurfaceVariant,
            modifier = modifier.padding(
                start = CouiPageDefaults.horizontalMargin + KonamikuSpacing.xs,
                bottom = KonamikuSpacing.xs
            )
        )
    } else {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = modifier.padding(start = KonamikuSpacing.xs, bottom = KonamikuSpacing.xs)
        )
    }
}

/** Connected list group container using M3 Expressive or COUI Group. */
@Composable
fun SettingsGroup(
    items: List<@Composable () -> Unit>,
    modifier: Modifier = Modifier
) {
    if (LocalDesignSystem.current == DesignSystem.COUI) {
        DsGroup(modifier = modifier) {
            items.forEachIndexed { index, itemContent ->
                itemContent()
                if (index < items.lastIndex) {
                    DsDivider()
                }
            }
        }
        return
    }
    val shapes = AppTokens.shapes
    Column(
        modifier = modifier.fillMaxWidth(),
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
            .dsClickable(enabled = enabled, shape = RoundedCornerShape(12.dp), onClick = onClick)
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
                DsSwitch(checked = checked, onCheckedChange = onCheckedChange)
            },
            onClick = { onCheckedChange(!checked) }
        )
        return
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .dsClickable(shape = RoundedCornerShape(12.dp)) { onCheckedChange(!checked) }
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
        DsSwitch(checked = checked, onCheckedChange = onCheckedChange)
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
