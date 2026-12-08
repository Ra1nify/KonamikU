package org.cf0x.konamiku.ui.components

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.segmentbutton.SegmentedControl as CouiSegmentedControl
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.theme.CouiTheme
import top.yukonga.miuix.kmp.theme.MiuixTheme
import org.cf0x.konamiku.R
import org.cf0x.konamiku.data.DesignSystem
import org.cf0x.konamiku.system.StatusDetector
import org.cf0x.konamiku.system.StatusDetector.RootProvider
import org.cf0x.konamiku.ui.theme.AppTokens
import org.cf0x.konamiku.ui.theme.DsIcons
import org.cf0x.konamiku.ui.theme.DsSemanticColors
import org.cf0x.konamiku.ui.theme.KonamikuSpacing
import org.cf0x.konamiku.ui.theme.LocalDesignSystem
import org.cf0x.konamiku.ui.theme.LocalExpressiveMode
import org.cf0x.konamiku.ui.viewmodels.PendingAction
import org.cf0x.konamiku.ui.viewmodels.StatusViewModel
import org.cf0x.konamiku.xposed.KonamikuModule
import org.cf0x.konamiku.xposed.XposedActivationState
import org.cf0x.konamiku.xposed.XposedState

private enum class StatusPanel { HCEF, ROOT, XPOSED }
private enum class StatusTone { Active, Warning, Inactive }

@Composable
fun StatusIndicatorBar(
    viewModel: StatusViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val allStatus by viewModel.status.collectAsState()
    val xposedState by XposedState.activationStateFlow.collectAsState()
    val currentPmmEnabled by viewModel.pmmEnabled.collectAsState()
    var expanded by remember { mutableStateOf(StatusPanel.HCEF) }

    LaunchedEffect(Unit) {
        viewModel.toastEvent.collect { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }

    val hcefActive = allStatus?.nfc?.hcefSupported == true &&
        allStatus?.nfc?.rfEnabled == true &&
        allStatus?.nfc?.hcefRuntimeOk == true
    val rootActive = allStatus?.root?.available == true
    val rootSlotLabel = if (rootActive) {
        when (allStatus?.root?.provider) {
            RootProvider.MAGISK -> "Magisk"
            RootProvider.KERNELSU -> "KernelSU"
            RootProvider.APATCH -> "APatch"
            else -> stringResource(R.string.status_root)
        }
    } else {
        stringResource(R.string.status_root)
    }
    val xposedTone = when (xposedState) {
        XposedActivationState.INACTIVE -> StatusTone.Inactive
        XposedActivationState.NEEDS_RESTART -> StatusTone.Warning
        XposedActivationState.ACTIVE -> StatusTone.Active
    }
    val xposedSlotLabel = if (xposedState != XposedActivationState.INACTIVE) {
        resolveXposedTitle(allStatus?.xposed?.provider)
    } else {
        "Xposed"
    }

    val onPanelToggle: (StatusPanel) -> Unit = { target ->
        if (expanded != target) {
            expanded = target
        }
    }

    val designSystem = LocalDesignSystem.current
    val isCoui = designSystem == DesignSystem.COUI
    val isMiuix = designSystem == DesignSystem.MIUIX
    val hcefLabel = stringResource(R.string.status_nfc)

    if (isCoui || isMiuix) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(vertical = KonamikuSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(KonamikuSpacing.sm)
        ) {
            DsSegmentedControl(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (isCoui) CouiPageDefaults.horizontalMargin else 12.dp),
                items = listOf(hcefLabel, rootSlotLabel, xposedSlotLabel),
                selectedIndex = expanded.ordinal,
                onSelectionChanged = { idx ->
                    StatusPanel.entries.getOrNull(idx)?.let(onPanelToggle)
                }
            )

            DsGroup {
                CouiStatusDetailItems(
                    expanded = expanded,
                    allStatus = allStatus,
                    pmmEnabled = currentPmmEnabled,
                    viewModel = viewModel
                )
            }
        }
    } else {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = KonamikuSpacing.lg, vertical = KonamikuSpacing.sm),
            shape = AppTokens.shapes.card,
            color = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(KonamikuSpacing.xs),
                    horizontalArrangement = Arrangement.spacedBy(KonamikuSpacing.xs),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusSegmentSlot(
                        label = hcefLabel,
                        selected = expanded == StatusPanel.HCEF,
                        tone = if (hcefActive) StatusTone.Active else StatusTone.Inactive,
                        activeIcon = DsIcons.hcef(true),
                        idleIcon = DsIcons.hcef(false),
                        onClick = { onPanelToggle(StatusPanel.HCEF) },
                        modifier = Modifier.weight(1f)
                    )
                    StatusSegmentSlot(
                        label = rootSlotLabel,
                        selected = expanded == StatusPanel.ROOT,
                        tone = if (rootActive) StatusTone.Active else StatusTone.Inactive,
                        activeIcon = DsIcons.root(true),
                        idleIcon = DsIcons.root(false),
                        onClick = { onPanelToggle(StatusPanel.ROOT) },
                        modifier = Modifier.weight(1f)
                    )
                    StatusSegmentSlot(
                        label = xposedSlotLabel,
                        selected = expanded == StatusPanel.XPOSED,
                        tone = xposedTone,
                        activeIcon = DsIcons.xposed(true),
                        idleIcon = DsIcons.xposed(false),
                        onClick = { onPanelToggle(StatusPanel.XPOSED) },
                        modifier = Modifier.weight(1f)
                    )
                }

                HorizontalDivider(
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = KonamikuSpacing.lg, vertical = KonamikuSpacing.md)
                ) {
                    when (expanded) {
                        StatusPanel.HCEF -> PanelHcef(
                            nfc = allStatus?.nfc,
                            onActionClick = { viewModel.onNfcLongPress() }
                        )
                        StatusPanel.ROOT -> PanelRoot(
                            root = allStatus?.root,
                            onActionClick = { viewModel.onRootLongPress() }
                        )
                        StatusPanel.XPOSED -> PanelXposed(
                            xposed = allStatus?.xposed,
                            pmmEnabled = currentPmmEnabled,
                            onActionClick = { viewModel.onXposedLongPress() }
                        )
                    }
                }
            }
        }
    }

    val pendingAction by viewModel.pendingAction.collectAsState()
    // Remember the last action so the dialog keeps its text while it animates out.
    var lastAction by remember { mutableStateOf<PendingAction?>(null) }
    LaunchedEffect(pendingAction) {
        if (pendingAction != null) lastAction = pendingAction
    }
    val action = pendingAction ?: lastAction
    if (action != null) {
        val dialogTitle = when (action) {
            PendingAction.NfcEnable -> stringResource(R.string.dialog_nfc_enable_title)
            PendingAction.NfcRestart -> stringResource(R.string.dialog_nfc_restart_title)
            PendingAction.XposedRefresh -> stringResource(R.string.dialog_xposed_refresh_title)
        }
        val dialogDesc = when (action) {
            PendingAction.NfcEnable -> stringResource(R.string.dialog_nfc_enable_desc)
            PendingAction.NfcRestart -> stringResource(R.string.dialog_nfc_restart_desc)
            PendingAction.XposedRefresh -> stringResource(R.string.dialog_xposed_refresh_desc)
        }

        DsAlertDialog(
            visible = pendingAction != null,
            onDismissRequest = { viewModel.cancelAction() },
            title = dialogTitle,
            message = dialogDesc,
            confirmText = stringResource(R.string.card_add_confirm),
            onConfirm = { viewModel.confirmAction() },
            dismissText = stringResource(R.string.card_add_cancel),
            onDismiss = { viewModel.cancelAction() }
        )
    }

    val showRestartDialog by viewModel.showRestartDialog.collectAsState()
    RestartAppDialog(visible = showRestartDialog, onConfirm = { viewModel.restartApp() })
}

@Composable
private fun StatusSegmentSlot(
    label: String,
    selected: Boolean,
    tone: StatusTone,
    activeIcon: ImageVector,
    idleIcon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val motion = AppTokens.motion
    val isExpressive = LocalExpressiveMode.current
    val slotShape = if (isExpressive) CircleShape else RoundedCornerShape(8.dp)
    val bgColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            Color.Transparent
        },
        animationSpec = motion.fast(),
        label = "status_bg"
    )
    val contentColor by animateColorAsState(
        targetValue = when {
            selected -> MaterialTheme.colorScheme.onSecondaryContainer
            tone == StatusTone.Active -> MaterialTheme.colorScheme.primary
            tone == StatusTone.Warning -> MaterialTheme.colorScheme.tertiary
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = motion.fast(),
        label = "status_fg"
    )
    val dotColor = when (tone) {
        StatusTone.Active -> MaterialTheme.colorScheme.primary
        StatusTone.Warning -> MaterialTheme.colorScheme.tertiary
        StatusTone.Inactive -> MaterialTheme.colorScheme.outlineVariant
    }

    Row(
        modifier = modifier
            .height(48.dp)
            .clip(slotShape)
            .background(bgColor)
            .semantics { this.selected = selected }
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = KonamikuSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = if (selected) activeIcon else idleIcon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.width(6.dp))
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
    }
}

@Composable
private fun PanelHcef(nfc: StatusDetector.NfcStatus?, onActionClick: () -> Unit) {
    val rfOn = nfc?.rfEnabled == true
    val hcefSupported = nfc?.hcefSupported == true
    val stock012e = nfc?.hiddenApi?.nfcid2Valid == true
    val runtimeOk = nfc?.hcefRuntimeOk == true
    val hcefText = when {
        !hcefSupported -> stringResource(R.string.status_hcef_unsupported)
        stock012e -> "012E/02FE"
        else -> "02FE"
    }
    Column(verticalArrangement = Arrangement.spacedBy(KonamikuSpacing.sm)) {
        DetailRow(
            active = rfOn,
            label = stringResource(R.string.status_nfc_status),
            detail = stringResource(if (rfOn) R.string.status_on else R.string.status_off)
        )
        DetailRow(
            active = hcefSupported,
            label = stringResource(R.string.status_hcef),
            detail = hcefText
        )
        DetailRow(
            active = runtimeOk,
            label = stringResource(R.string.status_hcef_runtime),
            detail = stringResource(if (runtimeOk) R.string.status_ready else R.string.status_unavailable)
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            DsButton(
                text = stringResource(R.string.dialog_nfc_enable_title),
                onClick = onActionClick,
                style = DsButtonStyle.Secondary,
                icon = DsIcons.refresh()
            )
        }
    }
}

@Composable
private fun PanelRoot(
    root: StatusDetector.RootStatus?,
    onActionClick: () -> Unit
) {
    val available = root?.available == true
    val pid = root?.nfcPid
    val chip = root?.nfcChip
    val none = stringResource(R.string.status_none)
    Column(verticalArrangement = Arrangement.spacedBy(KonamikuSpacing.sm)) {
        DetailRow(
            active = available && !root?.version.isNullOrBlank(),
            label = stringResource(R.string.status_version),
            detail = root?.version ?: none
        )
        DetailRow(
            active = pid != null,
            label = stringResource(R.string.status_nfc_pid_label),
            detail = pid?.toString() ?: stringResource(R.string.status_not_running)
        )
        DetailRow(
            active = !chip.isNullOrBlank(),
            label = stringResource(R.string.status_nfc_chip),
            detail = chip ?: none
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            DsButton(
                text = stringResource(R.string.dialog_nfc_restart_title),
                onClick = onActionClick,
                style = DsButtonStyle.Secondary,
                icon = DsIcons.refresh()
            )
        }
    }
}

@Composable
private fun PanelXposed(
    xposed: StatusDetector.XposedStatus?,
    pmmEnabled: Boolean,
    onActionClick: () -> Unit
) {
    val xposedAvail = xposed?.active == true
    val modeUnlocked = xposedAvail && xposed?.pmmActive == true
    val versionDetail = when {
        xposed == null || (!xposed.active && !xposed.needsRestart) ->
            stringResource(R.string.status_unavailable)
        else -> xposed.version.ifBlank { stringResource(R.string.status_unavailable) }
    }
    val unlockDetail = when {
        xposed?.needsRestart == true -> stringResource(R.string.status_needs_restart_short)
        modeUnlocked -> stringResource(R.string.status_on)
        else -> stringResource(R.string.status_off)
    }
    Column(verticalArrangement = Arrangement.spacedBy(KonamikuSpacing.sm)) {
        DetailRow(
            active = xposedAvail,
            label = stringResource(R.string.status_version),
            detail = versionDetail
        )
        DetailRow(
            active = modeUnlocked,
            label = stringResource(R.string.status_mode_unlock),
            detail = unlockDetail
        )
        if (xposedAvail && pmmEnabled && xposed != null) {
            PmmRow(xposed.pmmState)
        } else {
            DetailRow(
                active = false,
                label = stringResource(R.string.status_pmmtool),
                detail = stringResource(
                    if (pmmEnabled) R.string.status_unavailable else R.string.status_pmm_disabled
                )
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            DsButton(
                text = stringResource(R.string.dialog_xposed_refresh_title),
                onClick = onActionClick,
                style = DsButtonStyle.Secondary,
                icon = DsIcons.refresh()
            )
        }
    }
}

@Composable
private fun PmmRow(state: KonamikuModule.PmmState) {
    val (active, labelRes) = when (state) {
        KonamikuModule.PmmState.INSTALLED -> true to R.string.status_pmm_installed
        KonamikuModule.PmmState.WAITING_NCI -> false to R.string.status_pmm_waiting
        KonamikuModule.PmmState.NO_SYMBOL -> false to R.string.status_pmm_no_symbol
        KonamikuModule.PmmState.HOOK_FAILED -> false to R.string.status_pmm_hook_failed
        KonamikuModule.PmmState.JNI_UNAVAILABLE -> false to R.string.status_pmm_jni_unavailable
        KonamikuModule.PmmState.NOT_ATTEMPTED -> false to R.string.status_pmm_idle
    }

    val tone = when {
        active -> MaterialTheme.colorScheme.primary
        state == KonamikuModule.PmmState.WAITING_NCI -> MaterialTheme.colorScheme.tertiary
        state == KonamikuModule.PmmState.NOT_ATTEMPTED -> MaterialTheme.colorScheme.outline
        else -> MaterialTheme.colorScheme.error
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(KonamikuSpacing.sm)
    ) {
        Icon(
            imageVector = if (active) DsIcons.check() else DsIcons.close(),
            contentDescription = null,
            tint = tone,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = stringResource(R.string.status_pmmtool),
            style = MaterialTheme.typography.bodyMedium
        )
        Spacer(Modifier.weight(1f))
        Text(
            text = stringResource(labelRes),
            color = tone,
            style = MaterialTheme.typography.bodySmall
        )
    }
}

private fun resolveXposedTitle(provider: String?): String {
    if (provider.isNullOrBlank()) return "Xposed"
    return when {
        provider.contains("LSPosed", ignoreCase = true) -> "LSPosed"
        provider.contains("EdXposed", ignoreCase = true) -> "EdXposed"
        provider.contains("DreamLand", ignoreCase = true) -> "DreamLand"
        provider.contains("Vector", ignoreCase = true) -> "Vector"
        else -> provider.substringBefore(' ').ifBlank { "Xposed" }
    }
}

@Composable
private fun DetailRow(active: Boolean, label: String, detail: String) {
    val tone = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(KonamikuSpacing.sm)
    ) {
        Icon(
            imageVector = if (active) DsIcons.check() else DsIcons.close(),
            contentDescription = null,
            tint = tone,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = detail,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun CouiStatusValue(text: String, color: Color = Color.Unspecified) {
    val resolvedColor = if (color != Color.Unspecified) {
        color
    } else if (LocalDesignSystem.current == DesignSystem.COUI) {
        CouiTheme.colorScheme.onSurfaceVariant
    } else {
        MiuixTheme.colorScheme.onSurfaceVariantSummary
    }
    if (LocalDesignSystem.current == DesignSystem.COUI) {
        CouiText(
            text = text,
            kind = CouiTextKind.ItemValue,
            color = resolvedColor
        )
    } else {
        DsText(
            text = text,
            kind = DsTextKind.Summary,
            color = resolvedColor
        )
    }
}

@Composable
private fun CouiStatusDetailItems(
    expanded: StatusPanel?,
    allStatus: StatusDetector.AllStatus?,
    pmmEnabled: Boolean,
    viewModel: StatusViewModel
) {
    val panel = expanded ?: return
    val unavailable = stringResource(R.string.status_unavailable)
    val none = stringResource(R.string.status_none)
    val itemIconTint = DsSemanticColors.itemIcon()
    val okColor = DsSemanticColors.success()
    val warnColor = DsSemanticColors.warning()
    val errColor = DsSemanticColors.destructive()
    val neutralColor = if (LocalDesignSystem.current == DesignSystem.COUI) {
        CouiTheme.colorScheme.onSurfaceVariant
    } else {
        MiuixTheme.colorScheme.onSurfaceVariantSummary
    }

    Column {
        when (panel) {
            StatusPanel.HCEF -> {
                val nfc = allStatus?.nfc
                val rfOn = nfc?.rfEnabled == true
                val hcefSupported = nfc?.hcefSupported == true
                val stock012e = nfc?.hiddenApi?.nfcid2Valid == true
                val runtimeOk = nfc?.hcefRuntimeOk == true
                val hcefText = when {
                    !hcefSupported -> stringResource(R.string.status_hcef_unsupported)
                    stock012e -> "012E/02FE"
                    else -> "02FE"
                }
                CompositionLocalProvider(LocalDsItemPosition provides DsItemPosition.First) {
                    DsItem(
                        title = stringResource(R.string.status_nfc_status),
                        trailing = {
                            CouiStatusValue(
                                text = stringResource(if (rfOn) R.string.status_on else R.string.status_off),
                                color = if (rfOn) okColor else errColor
                            )
                        }
                    )
                }
                DsDivider()
                CompositionLocalProvider(LocalDsItemPosition provides DsItemPosition.Middle) {
                    DsItem(
                        title = stringResource(R.string.status_hcef),
                        trailing = {
                            CouiStatusValue(
                                text = hcefText,
                                color = if (hcefSupported) neutralColor else errColor
                            )
                        }
                    )
                }
                DsDivider()
                CompositionLocalProvider(LocalDsItemPosition provides DsItemPosition.Middle) {
                    DsItem(
                        title = stringResource(R.string.status_hcef_runtime),
                        trailing = {
                            CouiStatusValue(
                                text = stringResource(if (runtimeOk) R.string.status_ready else R.string.status_unavailable),
                                color = if (runtimeOk) okColor else errColor
                            )
                        }
                    )
                }
                DsDivider()
                CompositionLocalProvider(LocalDsItemPosition provides DsItemPosition.Last) {
                    DsItem(
                        title = stringResource(R.string.dialog_nfc_enable_title),
                        icon = { Icon(DsIcons.refresh(), contentDescription = null, tint = itemIconTint) },
                        showArrow = true,
                        onClick = { viewModel.onNfcLongPress() }
                    )
                }
            }
            StatusPanel.ROOT -> {
                val root = allStatus?.root
                val pid = root?.nfcPid
                CompositionLocalProvider(LocalDsItemPosition provides DsItemPosition.First) {
                    DsItem(
                        title = stringResource(R.string.status_version),
                        trailing = { CouiStatusValue(text = root?.version ?: none) }
                    )
                }
                DsDivider()
                CompositionLocalProvider(LocalDsItemPosition provides DsItemPosition.Middle) {
                    DsItem(
                        title = stringResource(R.string.status_nfc_pid_label),
                        trailing = {
                            CouiStatusValue(
                                text = pid?.toString() ?: stringResource(R.string.status_not_running),
                                color = if (pid != null) neutralColor else errColor
                            )
                        }
                    )
                }
                DsDivider()
                CompositionLocalProvider(LocalDsItemPosition provides DsItemPosition.Middle) {
                    DsItem(
                        title = stringResource(R.string.status_nfc_chip),
                        trailing = { CouiStatusValue(text = root?.nfcChip ?: none) }
                    )
                }
                DsDivider()
                CompositionLocalProvider(LocalDsItemPosition provides DsItemPosition.Last) {
                    DsItem(
                        title = stringResource(R.string.dialog_nfc_restart_title),
                        icon = { Icon(DsIcons.refresh(), contentDescription = null, tint = itemIconTint) },
                        showArrow = true,
                        onClick = { viewModel.onRootLongPress() }
                    )
                }
            }
            StatusPanel.XPOSED -> {
                val xposed = allStatus?.xposed
                val xposedAvail = xposed?.active == true
                val modeUnlocked = xposedAvail && xposed?.pmmActive == true
                val versionDetail = when {
                    xposed == null || (!xposed.active && !xposed.needsRestart) -> unavailable
                    else -> xposed.version.ifBlank { unavailable }
                }
                val unlockDetail = when {
                    xposed?.needsRestart == true -> stringResource(R.string.status_needs_restart_short)
                    modeUnlocked -> stringResource(R.string.status_on)
                    else -> stringResource(R.string.status_off)
                }
                val (pmmDetail, pmmTone) = if (xposedAvail && pmmEnabled && xposed != null) {
                    val labelRes = when (xposed.pmmState) {
                        KonamikuModule.PmmState.INSTALLED -> R.string.status_pmm_installed
                        KonamikuModule.PmmState.WAITING_NCI -> R.string.status_pmm_waiting
                        KonamikuModule.PmmState.NO_SYMBOL -> R.string.status_pmm_no_symbol
                        KonamikuModule.PmmState.HOOK_FAILED -> R.string.status_pmm_hook_failed
                        KonamikuModule.PmmState.JNI_UNAVAILABLE -> R.string.status_pmm_jni_unavailable
                        KonamikuModule.PmmState.NOT_ATTEMPTED -> R.string.status_pmm_idle
                    }
                    val tone = when (xposed.pmmState) {
                        KonamikuModule.PmmState.INSTALLED -> okColor
                        KonamikuModule.PmmState.WAITING_NCI -> warnColor
                        KonamikuModule.PmmState.NOT_ATTEMPTED -> neutralColor
                        else -> errColor
                    }
                    stringResource(labelRes) to tone
                } else {
                    stringResource(
                        if (pmmEnabled) R.string.status_unavailable else R.string.status_pmm_disabled
                    ) to neutralColor
                }
                CompositionLocalProvider(LocalDsItemPosition provides DsItemPosition.First) {
                    DsItem(
                        title = stringResource(R.string.status_version),
                        trailing = {
                            CouiStatusValue(
                                text = versionDetail,
                                color = if (xposedAvail) neutralColor else errColor
                            )
                        }
                    )
                }
                DsDivider()
                CompositionLocalProvider(LocalDsItemPosition provides DsItemPosition.Middle) {
                    DsItem(
                        title = stringResource(R.string.status_mode_unlock),
                        trailing = {
                            CouiStatusValue(
                                text = unlockDetail,
                                color = when {
                                    xposed?.needsRestart == true -> warnColor
                                    modeUnlocked -> okColor
                                    else -> errColor
                                }
                            )
                        }
                    )
                }
                DsDivider()
                CompositionLocalProvider(LocalDsItemPosition provides DsItemPosition.Middle) {
                    DsItem(
                        title = stringResource(R.string.status_pmmtool),
                        trailing = { CouiStatusValue(text = pmmDetail, color = pmmTone) }
                    )
                }
                DsDivider()
                CompositionLocalProvider(LocalDsItemPosition provides DsItemPosition.Last) {
                    DsItem(
                        title = stringResource(R.string.dialog_xposed_refresh_title),
                        icon = { Icon(DsIcons.refresh(), contentDescription = null, tint = itemIconTint) },
                        showArrow = true,
                        onClick = { viewModel.onXposedLongPress() }
                    )
                }
            }
        }
    }
}
