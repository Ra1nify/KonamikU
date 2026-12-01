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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.cf0x.konamiku.R
import org.cf0x.konamiku.system.StatusDetector
import org.cf0x.konamiku.system.StatusDetector.RootProvider
import org.cf0x.konamiku.ui.theme.AppTokens
import org.cf0x.konamiku.ui.theme.KonamikuSpacing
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
    var expanded by remember { mutableStateOf<StatusPanel?>(null) }
    val scope = rememberCoroutineScope()
    val motion = AppTokens.motion

    LaunchedEffect(Unit) {
        viewModel.toastEvent.collect { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }

    val hcefActive = allStatus?.nfc?.hcefSupported == true &&
        allStatus?.nfc?.rfEnabled == true &&
        allStatus?.nfc?.hcefRuntimeOk == true
    val rootActive = allStatus?.root?.available == true
    val xposedTone = when (xposedState) {
        XposedActivationState.INACTIVE -> StatusTone.Inactive
        XposedActivationState.NEEDS_RESTART -> StatusTone.Warning
        XposedActivationState.ACTIVE -> StatusTone.Active
    }

    val onPanelToggle: (StatusPanel) -> Unit = { target ->
        scope.launch {
            if (expanded == target) {
                expanded = null
            } else if (expanded == null) {
                expanded = target
            } else {
                expanded = null
                delay(if (motion.reduceMotion) 0L else 140L)
                expanded = target
            }
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = AppTokens.shapes.card,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = KonamikuSpacing.lg, vertical = KonamikuSpacing.sm)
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
                    label = stringResource(R.string.status_hcef),
                    selected = expanded == StatusPanel.HCEF,
                    tone = if (hcefActive) StatusTone.Active else StatusTone.Inactive,
                    activeIcon = Icons.Filled.Memory,
                    idleIcon = Icons.Outlined.Memory,
                    onClick = { onPanelToggle(StatusPanel.HCEF) },
                    modifier = Modifier.weight(1f)
                )
                StatusSegmentSlot(
                    label = stringResource(R.string.status_root),
                    selected = expanded == StatusPanel.ROOT,
                    tone = if (rootActive) StatusTone.Active else StatusTone.Inactive,
                    activeIcon = Icons.Filled.Tag,
                    idleIcon = Icons.Outlined.Tag,
                    onClick = { onPanelToggle(StatusPanel.ROOT) },
                    modifier = Modifier.weight(1f)
                )
                StatusSegmentSlot(
                    label = stringResource(R.string.status_lsposed),
                    selected = expanded == StatusPanel.XPOSED,
                    tone = xposedTone,
                    activeIcon = Icons.Filled.Extension,
                    idleIcon = Icons.Outlined.Extension,
                    onClick = { onPanelToggle(StatusPanel.XPOSED) },
                    modifier = Modifier.weight(1f)
                )
            }

            AnimatedVisibility(
                visible = expanded != null,
                enter = expandVertically(motion.contentSize()) + fadeIn(motion.fast()),
                exit = shrinkVertically(motion.contentSize()) + fadeOut(motion.fast())
            ) {
                Column {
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
                            null -> Unit
                        }
                    }
                }
            }
        }
    }

    val pendingAction by viewModel.pendingAction.collectAsState()
    val action = pendingAction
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

        AlertDialog(
            onDismissRequest = { viewModel.cancelAction() },
            title = { Text(dialogTitle) },
            text = { Text(dialogDesc) },
            confirmButton = {
                Button(onClick = { viewModel.confirmAction() }) {
                    Text(stringResource(R.string.card_add_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.cancelAction() }) {
                    Text(stringResource(R.string.card_add_cancel))
                }
            }
        )
    }

    val showRestartDialog by viewModel.showRestartDialog.collectAsState()
    if (showRestartDialog) {
        RestartAppDialog(onConfirm = { viewModel.restartApp() })
    }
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
    val bgColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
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
            .clip(AppTokens.shapes.control)
            .background(bgColor)
            .semantics { this.selected = selected }
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = KonamikuSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = if (tone != StatusTone.Inactive) activeIcon else idleIcon,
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
    val supported = nfc?.hcefSupported == true
    val rfOn = nfc?.rfEnabled == true
    Column(verticalArrangement = Arrangement.spacedBy(KonamikuSpacing.sm)) {
        DetailRow(
            active = supported,
            label = stringResource(R.string.status_hcef),
            detail = stringResource(if (supported) R.string.status_available else R.string.status_unavailable)
        )
        if (supported) {
            DetailRow(
                active = rfOn,
                label = stringResource(R.string.status_nfc_rf),
                detail = stringResource(if (rfOn) R.string.status_rf_on else R.string.status_rf_off)
            )
            DetailRow(
                active = nfc.hcefRuntimeOk,
                label = stringResource(R.string.status_hcef_runtime),
                detail = stringResource(
                    if (nfc.hcefRuntimeOk) R.string.status_available else R.string.status_unavailable
                )
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                FilledTonalButton(onClick = onActionClick, shape = AppTokens.shapes.control) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        stringResource(
                            if (rfOn) R.string.dialog_nfc_restart_title else R.string.dialog_nfc_enable_title
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun PanelRoot(root: StatusDetector.RootStatus?, onActionClick: () -> Unit) {
    val available = root?.available == true
    val providerName = when (root?.provider) {
        RootProvider.MAGISK -> "Magisk"
        RootProvider.KERNELSU -> "KernelSU"
        RootProvider.APATCH -> "APatch"
        RootProvider.UNKNOWN -> stringResource(R.string.status_root_unknown_provider)
        null -> stringResource(R.string.status_unavailable)
    }
    Column(verticalArrangement = Arrangement.spacedBy(KonamikuSpacing.sm)) {
        DetailRow(
            active = available,
            label = stringResource(R.string.status_root),
            detail = if (available) providerName else stringResource(R.string.status_unavailable)
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            FilledTonalButton(onClick = onActionClick, shape = AppTokens.shapes.control) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.status_root))
            }
        }
    }
}

@Composable
private fun PanelXposed(
    xposed: StatusDetector.XposedStatus?,
    pmmEnabled: Boolean,
    onActionClick: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(KonamikuSpacing.sm)) {
        when {
            xposed == null || (!xposed.active && !xposed.needsRestart) -> {
                DetailRow(
                    active = false,
                    label = stringResource(R.string.status_lsposed),
                    detail = stringResource(R.string.status_unavailable)
                )
            }
            xposed.needsRestart -> {
                DetailRow(
                    active = false,
                    label = stringResource(R.string.status_lsposed),
                    detail = xposed.provider
                )
                Text(
                    text = stringResource(R.string.status_xposed_needs_restart),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.tertiary
                )
            }
            xposed.active -> {
                DetailRow(
                    active = true,
                    label = stringResource(R.string.status_lsposed),
                    detail = xposed.provider
                )
                if (pmmEnabled) {
                    PmmRow(xposed.pmmState)
                } else {
                    DetailRow(
                        active = false,
                        label = stringResource(R.string.status_pmmtool),
                        detail = stringResource(R.string.status_pmm_idle_hint)
                    )
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            FilledTonalButton(onClick = onActionClick, shape = AppTokens.shapes.control) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.dialog_xposed_refresh_title))
            }
        }
    }
}

@Composable
private fun PmmRow(state: KonamikuModule.PmmState) {
    val (active, labelRes, hintRes) = when (state) {
        KonamikuModule.PmmState.INSTALLED ->
            Triple(true, R.string.status_pmm_installed, null)
        KonamikuModule.PmmState.WAITING_NCI ->
            Triple(false, R.string.status_pmm_waiting, R.string.status_pmm_waiting_hint)
        KonamikuModule.PmmState.NO_SYMBOL ->
            Triple(false, R.string.status_pmm_no_symbol, R.string.status_pmm_no_symbol_hint)
        KonamikuModule.PmmState.HOOK_FAILED ->
            Triple(false, R.string.status_pmm_hook_failed, R.string.status_pmm_hook_failed_hint)
        KonamikuModule.PmmState.JNI_UNAVAILABLE ->
            Triple(false, R.string.status_pmm_jni_unavailable, R.string.status_pmm_jni_unavailable_hint)
        KonamikuModule.PmmState.NOT_ATTEMPTED ->
            Triple(false, R.string.status_pmm_idle, R.string.status_pmm_waiting_hint)
    }

    val tone = when {
        active -> MaterialTheme.colorScheme.primary
        state == KonamikuModule.PmmState.WAITING_NCI -> MaterialTheme.colorScheme.tertiary
        state == KonamikuModule.PmmState.NOT_ATTEMPTED -> MaterialTheme.colorScheme.outline
        else -> MaterialTheme.colorScheme.error
    }

    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(KonamikuSpacing.sm)
        ) {
            Icon(
                imageVector = if (active) Icons.Default.Check else Icons.Default.Close,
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
        hintRes?.let {
            Text(
                text = stringResource(it),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 24.dp)
            )
        }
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
            imageVector = if (active) Icons.Default.Check else Icons.Default.Close,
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
