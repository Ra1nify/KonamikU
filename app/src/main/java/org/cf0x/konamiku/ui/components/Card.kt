package org.cf0x.konamiku.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.selection.SelectionContainer
import com.itos.coui.button.Button as CouiButton
import com.itos.coui.button.CouiButtonDefaults
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.effect.SpotlightPreset
import com.itos.coui.layout.CouiPageDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.graphicsLayer
import com.itos.coui.theme.CouiTheme
import top.yukonga.miuix.kmp.basic.Button as MiuixButton
import top.yukonga.miuix.kmp.basic.ButtonDefaults as MiuixButtonDefaults
import top.yukonga.miuix.kmp.basic.IconButton as MiuixIconButton
import top.yukonga.miuix.kmp.theme.MiuixTheme
import org.cf0x.konamiku.R
import org.cf0x.konamiku.data.DesignSystem
import org.cf0x.konamiku.data.IssuerDfc
import org.cf0x.konamiku.data.NfcCard
import org.cf0x.konamiku.ui.theme.AppTokens
import org.cf0x.konamiku.ui.theme.DsIcons
import org.cf0x.konamiku.ui.theme.DsSemanticColors
import org.cf0x.konamiku.ui.theme.KonamikuSpacing
import org.cf0x.konamiku.ui.theme.LocalDesignSystem
import org.cf0x.konamiku.ui.theme.MonospaceNumericStyle

@Composable
fun NfcCardItem(
    card: NfcCard,
    isExpanded: Boolean,
    isActive: Boolean,
    onExpandClick: () -> Unit,
    onActivateClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteConfirmed: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showDeleteDialog by remember { mutableStateOf(false) }
    val motion = AppTokens.motion
    val shapes = AppTokens.shapes

    val containerColor by animateColorAsState(
        targetValue = if (isActive) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        animationSpec = motion.medium(),
        label = "card_container"
    )
    val primaryTextColor = if (isActive) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val secondaryTextColor = if (isActive) {
        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    val config = card.resolvedConfig()
    val specSummary = listOf(
        if (config.is02feOverride) "02FE" else "012E",
        stringResource(if (config.isFelicaResponse) R.string.card_spec_block_on else R.string.card_spec_passthrough),
        if (config.issuerDfc == IssuerDfc.NONE) {
            stringResource(R.string.card_spec_dfc_default)
        } else {
            config.issuerDfc.name
        },
        if (config.spad0Hex.isNullOrEmpty()) {
            stringResource(R.string.card_spec_spad0_blank)
        } else {
            "SPAD0"
        }
    ).joinToString(" • ")

    val designSystem = LocalDesignSystem.current
    val isCoui = designSystem == DesignSystem.COUI
    val isMiuix = designSystem == DesignSystem.MIUIX
    if (isMiuix) {
        val destructiveColor = DsSemanticColors.destructive()
        DsGroup(modifier = modifier.animateContentSize(animationSpec = motion.contentSize())) {
            DsItem(
                title = card.name,
                summary = if (isActive) stringResource(R.string.card_badge_on) else null,
                icon = {
                    Icon(
                        imageVector = DsIcons.nfc(isActive),
                        contentDescription = null,
                        tint = DsSemanticColors.itemIcon()
                    )
                },
                trailing = {
                    MiuixButton(
                        onClick = onActivateClick,
                        modifier = Modifier.size(40.dp),
                        minWidth = 40.dp,
                        minHeight = 40.dp,
                        insideMargin = androidx.compose.foundation.layout.PaddingValues(0.dp),
                        colors = if (isActive) {
                            MiuixButtonDefaults.buttonColorsPrimary()
                        } else {
                            MiuixButtonDefaults.buttonColors()
                        }
                    ) {
                        CardActivateIcon(
                            iconId = card.activateIcon,
                            isActive = isActive,
                            activeTint = MiuixTheme.colorScheme.onPrimary,
                            inactiveTint = MiuixTheme.colorScheme.onSecondaryContainer
                        )
                    }
                },
                onClick = onExpandClick
            )
            if (isExpanded) {
                DsDivider(hasLeadingIcon = true)
                DsItem(
                    title = stringResource(R.string.tools_label_idm),
                    summary = stringResource(R.string.card_idm_format),
                    trailing = {
                        SelectionContainer {
                            BasicText(
                                text = card.idm,
                                style = MiuixTheme.textStyles.body2.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontFeatureSettings = "tnum",
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                )
                            )
                        }
                    }
                )
                DsDivider(hasLeadingIcon = false)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(KonamikuSpacing.md)
                ) {
                    DsText(
                        text = specSummary,
                        kind = DsTextKind.Summary,
                        modifier = Modifier.weight(1f),
                        maxLines = 2
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(KonamikuSpacing.xs)
                    ) {
                        MiuixIconButton(onClick = onEditClick) {
                            Icon(
                                imageVector = DsIcons.edit(),
                                contentDescription = stringResource(R.string.card_action_edit),
                                tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        MiuixIconButton(onClick = { showDeleteDialog = true }) {
                            Icon(
                                imageVector = DsIcons.delete(),
                                contentDescription = stringResource(R.string.card_action_delete),
                                tint = destructiveColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
        CardDeleteDialog(
            visible = showDeleteDialog,
            cardName = card.name,
            onDismiss = { showDeleteDialog = false },
            onDeleteConfirmed = onDeleteConfirmed
        )
        return
    }
    if (isCoui) {
        val destructiveColor = DsSemanticColors.destructive()
        DsGroup(modifier = modifier.animateContentSize(animationSpec = motion.contentSize())) {
            CompositionLocalProvider(
                LocalDsItemPosition provides if (isExpanded) DsItemPosition.First else DsItemPosition.Single
            ) {
                DsItem(
                    title = card.name,
                    summary = null,
                    icon = {
                        Icon(
                            imageVector = DsIcons.nfc(isActive),
                            contentDescription = null,
                            tint = CouiTheme.colorScheme.accent
                        )
                    },
                    trailing = {
                        val btnColors = if (isActive) {
                            CouiButtonDefaults.primaryColors()
                        } else {
                            CouiButtonDefaults.secondaryColors().copy(
                                content = CouiTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        CouiButton(
                            modifier = Modifier.size(40.dp),
                            onClick = onActivateClick,
                            style = if (isActive) CouiButtonStyle.Primary else CouiButtonStyle.Secondary,
                            colors = btnColors
                        ) {
                            CardActivateIcon(
                                iconId = card.activateIcon,
                                isActive = isActive,
                                activeTint = CouiTheme.colorScheme.onAccent,
                                inactiveTint = CouiTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    onClick = onExpandClick
                )
            }
            if (isExpanded) {
                DsDivider(hasLeadingIcon = true)
                CompositionLocalProvider(LocalDsItemPosition provides DsItemPosition.Middle) {
                    DsItem(
                        title = stringResource(R.string.tools_label_idm),
                        summary = stringResource(R.string.card_idm_format),
                        trailing = {
                            SelectionContainer {
                                BasicText(
                                    text = card.idm,
                                    style = CouiTheme.typography.label.copy(
                                        fontSize = 14.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontFeatureSettings = "tnum",
                                        color = CouiTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                        }
                    )
                }
                DsDivider(hasLeadingIcon = false)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = CouiPageDefaults.rowPadding,
                            end = CouiPageDefaults.rowPadding,
                            top = CouiPageDefaults.contentPadding,
                            bottom = CouiPageDefaults.contentPadding + 2.dp
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(KonamikuSpacing.md)
                ) {
                    DsText(
                        text = specSummary,
                        kind = DsTextKind.Summary,
                        modifier = Modifier.weight(1f),
                        maxLines = 2
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(KonamikuSpacing.xs)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .dsClickable(
                                    shape = CircleShape,
                                    spotlightPreset = SpotlightPreset.OpaqueSmall1,
                                    onClick = onEditClick
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = DsIcons.edit(),
                                contentDescription = stringResource(R.string.card_action_edit),
                                tint = CouiTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .dsClickable(
                                    shape = CircleShape,
                                    spotlightPreset = SpotlightPreset.OpaqueSmall1
                                ) { showDeleteDialog = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = DsIcons.delete(),
                                contentDescription = stringResource(R.string.card_action_delete),
                                tint = destructiveColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
        CardDeleteDialog(
            visible = showDeleteDialog,
            cardName = card.name,
            onDismiss = { showDeleteDialog = false },
            onDeleteConfirmed = onDeleteConfirmed
        )
        return
    }

    val badgeColor = if (isActive) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.secondaryContainer
    }
    val badgeContentColor = if (isActive) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSecondaryContainer
    }

    DsMorphCard(
        onClick = onExpandClick,
        isActive = isActive,
        modifier = modifier.animateContentSize(animationSpec = motion.contentSize())
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(KonamikuSpacing.lg)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(KonamikuSpacing.md)
            ) {
                Surface(
                    modifier = Modifier.size(44.dp),
                    shape = shapes.iconBadge,
                    color = badgeColor
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = DsIcons.nfc(isActive),
                            contentDescription = null,
                            tint = badgeContentColor
                        )
                    }
                }

                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(KonamikuSpacing.sm)
                ) {
                    Text(
                        text = card.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = primaryTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    AnimatedVisibility(
                        visible = isActive,
                        enter = expandHorizontally(motion.fast()) + fadeIn(motion.fast()),
                        exit = shrinkHorizontally(motion.fast()) + fadeOut(motion.fast())
                    ) {
                        Surface(
                            shape = MaterialTheme.shapes.extraSmall,
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Text(
                                text = stringResource(R.string.card_badge_on),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                FilledTonalIconButton(
                    onClick = onActivateClick,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = if (isActive) {
                            MaterialTheme.colorScheme.surface
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer
                        },
                        contentColor = if (isActive) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        }
                    )
                ) {
                    CardActivateIcon(
                        iconId = card.activateIcon,
                        isActive = isActive,
                        activeTint = MaterialTheme.colorScheme.primary,
                        inactiveTint = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically(motion.contentSize()) + fadeIn(motion.fast()),
                exit = shrinkVertically(motion.contentSize()) + fadeOut(motion.fast())
            ) {
                Column {
                    Spacer(Modifier.height(KonamikuSpacing.lg))
                    DsDivider()
                    Spacer(Modifier.height(KonamikuSpacing.md))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.tools_label_idm),
                                style = MaterialTheme.typography.titleSmall,
                                color = primaryTextColor
                            )
                            Text(
                                text = stringResource(R.string.card_idm_format),
                                style = MaterialTheme.typography.bodySmall,
                                color = secondaryTextColor
                            )
                        }
                        SelectionContainer {
                            Text(
                                text = card.idm,
                                style = MaterialTheme.typography.bodyLarge.merge(MonospaceNumericStyle),
                                color = primaryTextColor
                            )
                        }
                    }

                    Spacer(Modifier.height(KonamikuSpacing.lg))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(KonamikuSpacing.md)
                    ) {
                        Text(
                            text = specSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = secondaryTextColor,
                            modifier = Modifier.weight(1f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(KonamikuSpacing.xs)
                        ) {
                            IconButton(onClick = onEditClick) {
                                Icon(
                                    imageVector = DsIcons.edit(),
                                    contentDescription = stringResource(R.string.card_action_edit),
                                    tint = secondaryTextColor
                                )
                            }
                            IconButton(onClick = { showDeleteDialog = true }) {
                                Icon(
                                    imageVector = DsIcons.delete(),
                                    contentDescription = stringResource(R.string.card_action_delete),
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    CardDeleteDialog(
        visible = showDeleteDialog,
        cardName = card.name,
        onDismiss = { showDeleteDialog = false },
        onDeleteConfirmed = onDeleteConfirmed
    )
}

@Composable
private fun CardDeleteDialog(
    visible: Boolean,
    cardName: String,
    onDismiss: () -> Unit,
    onDeleteConfirmed: () -> Unit
) {
    DsAlertDialog(
        visible = visible,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.card_delete_title),
        message = stringResource(R.string.card_delete_desc, cardName),
        confirmText = stringResource(R.string.card_action_delete),
        isDestructive = true,
        onConfirm = {
            onDismiss()
            onDeleteConfirmed()
        },
        dismissText = stringResource(R.string.card_add_cancel)
    )
}

@Composable
private fun CardActivateIcon(
    iconId: String,
    isActive: Boolean,
    activeTint: Color,
    inactiveTint: Color,
    modifier: Modifier = Modifier
) {
    val fillProgress by animateFloatAsState(
        targetValue = if (isActive) 1f else 0f,
        animationSpec = AppTokens.motion.medium(),
        label = "activate_icon_fill"
    )
    val iconColor by animateColorAsState(
        targetValue = if (isActive) activeTint else inactiveTint,
        animationSpec = AppTokens.motion.fast(),
        label = "activate_icon_color"
    )
    Box(
        modifier = modifier.size(22.dp),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = DsIcons.cardActivateIcon(iconId, filled = false),
            contentDescription = stringResource(
                if (isActive) R.string.card_action_stop else R.string.card_action_activate
            ),
            tint = iconColor,
            modifier = Modifier
                .size(20.dp)
                .graphicsLayer { alpha = 1f - fillProgress * 0.85f }
        )
        Icon(
            imageVector = DsIcons.cardActivateIcon(iconId, filled = true),
            contentDescription = null,
            tint = activeTint,
            modifier = Modifier
                .size(20.dp)
                .graphicsLayer {
                    alpha = fillProgress
                    val s = 0.72f + 0.28f * fillProgress
                    scaleX = s
                    scaleY = s
                }
        )
    }
}
