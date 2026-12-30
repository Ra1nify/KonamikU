package org.cf0x.konamiku.ui.screens

import android.app.Activity
import android.nfc.NfcAdapter
import android.nfc.Tag
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.itos.coui.theme.CouiTheme
import org.cf0x.konamiku.MainActivity
import org.cf0x.konamiku.R
import org.cf0x.konamiku.data.CardEmuConfig
import org.cf0x.konamiku.data.DEFAULT_ACTIVATE_ICON
import org.cf0x.konamiku.data.DesignSystem
import org.cf0x.konamiku.data.IdmHeadOverride
import org.cf0x.konamiku.data.IssuerDfc
import org.cf0x.konamiku.data.ResponseFormat
import org.cf0x.konamiku.data.SUPPORTED_ACTIVATE_ICONS
import org.cf0x.konamiku.data.normalizeSpad0Hex
import org.cf0x.konamiku.nfc.FelicaListenOnly
import org.cf0x.konamiku.nfc.FelicaTagReader
import org.cf0x.konamiku.ui.components.DsBottomSheet
import org.cf0x.konamiku.ui.components.DsDivider
import org.cf0x.konamiku.ui.components.DsDropdownButton
import org.cf0x.konamiku.ui.components.DsGroup
import org.cf0x.konamiku.ui.components.DsHexKeyboardOptions
import org.cf0x.konamiku.ui.components.DsInputDialog
import org.cf0x.konamiku.ui.components.DsItem
import org.cf0x.konamiku.ui.components.DsItemPosition
import org.cf0x.konamiku.ui.components.DsSwitch
import org.cf0x.konamiku.ui.components.LocalDsItemPosition
import org.cf0x.konamiku.ui.components.rememberFilteringInputTransformation
import org.cf0x.konamiku.ui.components.rememberSyncedTextFieldState
import org.cf0x.konamiku.ui.theme.AppTokens
import org.cf0x.konamiku.ui.theme.DsIcons
import org.cf0x.konamiku.ui.theme.KonamikuSpacing
import org.cf0x.konamiku.ui.theme.LocalDesignSystem
import org.cf0x.konamiku.ui.theme.MonospaceNumericStyle

@Composable
internal fun AddCardDialog(
    visible: Boolean,
    initialName: String = "",
    initialIdm: String = "",
    initialConfig: CardEmuConfig = CardEmuConfig(),
    initialActivateIcon: String = DEFAULT_ACTIVATE_ICON,
    idmHeadUnlocked: Boolean = true,
    titleRes: Int = R.string.card_add_title,
    onDismiss: () -> Unit,
    onConfirm: (name: String, idm: String, config: CardEmuConfig, activateIcon: String) -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val motion = AppTokens.motion

    var name by remember(visible, initialName) { mutableStateOf(initialName) }
    var idm by remember(visible, initialIdm) { mutableStateOf(initialIdm) }
    var activateIcon by remember(visible, initialActivateIcon) { mutableStateOf(initialActivateIcon) }
    var idmHeadOverride by remember(visible, initialConfig, idmHeadUnlocked) {
        mutableStateOf(if (idmHeadUnlocked) initialConfig.idmHeadOverride else IdmHeadOverride.IDM_02FE)
    }
    var responseFormat by remember(visible, initialConfig) { mutableStateOf(initialConfig.responseFormat) }
    var issuerDfc by remember(visible, initialConfig) { mutableStateOf(initialConfig.issuerDfc) }
    var spad0Hex by remember(visible, initialConfig) { mutableStateOf(initialConfig.spad0Hex.orEmpty()) }
    var advancedExpanded by remember(visible) { mutableStateOf(false) }
    var isScanning by remember(visible) { mutableStateOf(false) }

    val nameFieldState = rememberSyncedTextFieldState(
        value = name,
        onValueChange = { name = it },
        resetKey = visible to initialName
    )
    val idmFieldState = rememberSyncedTextFieldState(
        value = idm,
        onValueChange = { idm = it },
        resetKey = visible to initialIdm
    )
    val spad0FieldState = rememberSyncedTextFieldState(
        value = spad0Hex,
        onValueChange = { spad0Hex = it },
        resetKey = visible to initialConfig
    )
    val idmInputTransformation = rememberFilteringInputTransformation { proposed ->
        if (isScanning || proposed.length > 16) null else proposed.uppercase()
    }
    val spad0InputTransformation = rememberFilteringInputTransformation { proposed ->
        if (proposed.length <= 32) proposed.uppercase() else null
    }

    val isIdmValid = idm.length == 16 &&
        idm.all { it.isDigit() || it in 'A'..'F' || it in 'a'..'f' }
    val cleanSpad0 = spad0Hex.replace(" ", "").uppercase()
    val isSpad0Valid = cleanSpad0.isEmpty() ||
        (cleanSpad0.length == 32 && cleanSpad0.all { it.isDigit() || it in 'A'..'F' })
    val isConfirmEnabled = name.isNotBlank() && isIdmValid && isSpad0Valid && !isScanning
    val buildConfig = {
        CardEmuConfig(
            idmHeadOverride = if (idmHeadUnlocked) idmHeadOverride else IdmHeadOverride.IDM_02FE,
            responseFormat = responseFormat,
            issuerDfc = issuerDfc,
            spad0Hex = normalizeSpad0Hex(cleanSpad0)
        )
    }
    val headOptions = listOf("012E", "02FE")
    val formatOptions = listOf(
        stringResource(R.string.card_adv_format_native),
        stringResource(R.string.card_adv_format_felica)
    )
    val dfcLabels = listOf(
        stringResource(R.string.card_adv_dfc_none),
        "Konami (0068)",
        "SEGA (0078)",
        "Bandai (002A)",
        "Taito (0079)"
    )

    val nfcAdapter = remember { NfcAdapter.getDefaultAdapter(context) }

    DisposableEffect(isScanning) {
        val activity = context as? Activity
        if (!isScanning) {
            return@DisposableEffect onDispose { activity?.let { nfcAdapter?.disableReaderMode(it) } }
        }
        val act = activity ?: return@DisposableEffect onDispose {}
        val callback = NfcAdapter.ReaderCallback { tag: Tag ->
            val dump = FelicaTagReader.readTag(tag)
            android.os.Handler(android.os.Looper.getMainLooper()).post {
                idm = dump.idm
                spad0Hex = dump.spad0Hex.orEmpty()
                issuerDfc = dump.detectedDfc
                isScanning = false
            }
        }
        val options = android.os.Bundle().apply {
            putInt(NfcAdapter.EXTRA_READER_PRESENCE_CHECK_DELAY, 5000)
        }
        // Reader mode takes priority over foreground dispatch and F-only discovery on one activity.
        try {
            nfcAdapter?.disableForegroundDispatch(act)
        } catch (_: Exception) {
        }
        FelicaListenOnly.suspendForReaderMode(act)
        nfcAdapter?.enableReaderMode(
            act,
            callback,
            NfcAdapter.FLAG_READER_NFC_F or NfcAdapter.FLAG_READER_SKIP_NDEF_CHECK,
            options
        )
        onDispose {
            nfcAdapter?.disableReaderMode(act)
            FelicaListenOnly.resumeAfterReaderMode(act)
            (context as? MainActivity)?.resumeForegroundDispatch()
        }
    }

    if (LocalDesignSystem.current == DesignSystem.COUI) {
        var editNameOpen by remember { mutableStateOf(false) }
        var editIdmOpen by remember { mutableStateOf(false) }
        var editSpad0Open by remember { mutableStateOf(false) }
        // Seeded when a dialog opens, not when it closes, so closing dialogs keep their text
        // while they animate out.
        var nameField by remember { mutableStateOf(TextFieldValue(name)) }
        var idmField by remember { mutableStateOf(TextFieldValue(idm)) }
        var spad0Field by remember { mutableStateOf(TextFieldValue(cleanSpad0)) }

        DsBottomSheet(
            visible = visible,
            onDismissRequest = { isScanning = false; onDismiss() },
            title = stringResource(titleRes),
            confirmText = stringResource(R.string.card_add_confirm),
            onConfirm = { onConfirm(name, idm, buildConfig(), activateIcon) },
            confirmEnabled = isConfirmEnabled,
            dismissText = stringResource(R.string.card_add_cancel)
        ) {
            DsGroup {
                CompositionLocalProvider(LocalDsItemPosition provides DsItemPosition.First) {
                    DsItem(
                        title = stringResource(R.string.card_add_name_label),
                        summary = name.ifBlank { stringResource(R.string.card_add_name_placeholder) },
                        icon = { Icon(DsIcons.cardName(), contentDescription = null) },
                        showArrow = true,
                        onClick = {
                            nameField = TextFieldValue(name)
                            editNameOpen = true
                        }
                    )
                }
                DsDivider(hasLeadingIcon = true)
                CompositionLocalProvider(LocalDsItemPosition provides DsItemPosition.Middle) {
                    DsItem(
                        title = stringResource(R.string.card_add_idm_label),
                        summary = when {
                            isScanning -> stringResource(R.string.card_add_idm_scanning)
                            idm.isNotEmpty() -> idm
                            else -> stringResource(R.string.card_add_idm_placeholder)
                        },
                        icon = { Icon(DsIcons.cardIdm(), contentDescription = null) },
                        showArrow = !isScanning,
                        enabled = !isScanning,
                        onClick = {
                            idmField = TextFieldValue(idm)
                            editIdmOpen = true
                        }
                    )
                }
                DsDivider(hasLeadingIcon = true)
                CompositionLocalProvider(LocalDsItemPosition provides DsItemPosition.Middle) {
                    DsItem(
                        title = stringResource(R.string.card_add_scan_title),
                        summary = stringResource(
                            if (isScanning) R.string.card_add_scanning else R.string.card_add_scan_idle
                        ),
                        icon = { Icon(DsIcons.nfc(isScanning), contentDescription = null) },
                        trailing = {
                            DsSwitch(
                                checked = isScanning,
                                onCheckedChange = null,
                                onDragCheckedChange = { checked ->
                                    isScanning = checked
                                    if (checked) idm = ""
                                }
                            )
                        },
                        onClick = {
                            isScanning = !isScanning
                            if (isScanning) idm = ""
                        }
                    )
                }
                DsDivider(hasLeadingIcon = true)
                CompositionLocalProvider(LocalDsItemPosition provides DsItemPosition.Last) {
                    DsItem(
                        title = stringResource(R.string.card_add_activate_icon)
                    )
                    ActivateIconSelector(
                        selectedIcon = activateIcon,
                        onSelect = { activateIcon = it },
                        modifier = Modifier.padding(
                            start = KonamikuSpacing.lg,
                            end = KonamikuSpacing.lg,
                            bottom = KonamikuSpacing.md
                        )
                    )
                }
            }

            DsGroup(title = stringResource(R.string.card_adv_title)) {
                CompositionLocalProvider(LocalDsItemPosition provides DsItemPosition.First) {
                    DsItem(
                        title = stringResource(R.string.card_adv_spoof_02fe),
                        summary = stringResource(
                            if (idmHeadUnlocked) R.string.card_adv_spoof_02fe_desc else R.string.card_adv_locked_hint
                        ),
                        icon = { Icon(DsIcons.headOverride(), contentDescription = null) },
                        trailing = {
                            val selectedHead = if (idmHeadUnlocked) idmHeadOverride else IdmHeadOverride.IDM_02FE
                            DsDropdownButton(
                                options = headOptions,
                                selectedIndex = selectedHead.ordinal,
                                enabled = idmHeadUnlocked,
                                onOptionSelected = {
                                    if (idmHeadUnlocked) idmHeadOverride = IdmHeadOverride.entries[it]
                                }
                            )
                        }
                    )
                }
                DsDivider(hasLeadingIcon = true)
                CompositionLocalProvider(LocalDsItemPosition provides DsItemPosition.Middle) {
                    DsItem(
                        title = stringResource(R.string.card_adv_felica_cmd),
                        summary = stringResource(R.string.card_adv_felica_cmd_desc),
                        icon = { Icon(DsIcons.compareArrows(), contentDescription = null) },
                        trailing = {
                            DsDropdownButton(
                                options = formatOptions,
                                selectedIndex = responseFormat.ordinal,
                                onOptionSelected = { responseFormat = ResponseFormat.entries[it] }
                            )
                        }
                    )
                }
                DsDivider(hasLeadingIcon = true)
                CompositionLocalProvider(LocalDsItemPosition provides DsItemPosition.Middle) {
                    DsItem(
                        title = stringResource(R.string.card_adv_dfc),
                        icon = { Icon(DsIcons.issuerDfc(), contentDescription = null) },
                        trailing = {
                            DsDropdownButton(
                                options = dfcLabels,
                                selectedIndex = issuerDfc.ordinal,
                                onOptionSelected = { issuerDfc = IssuerDfc.entries[it] }
                            )
                        }
                    )
                }
                DsDivider(hasLeadingIcon = true)
                CompositionLocalProvider(LocalDsItemPosition provides DsItemPosition.Last) {
                    DsItem(
                        title = stringResource(R.string.card_adv_spad0),
                        summary = cleanSpad0.ifEmpty { stringResource(R.string.card_adv_spad0_placeholder) },
                        icon = { Icon(DsIcons.spad0(), contentDescription = null) },
                        showArrow = true,
                        onClick = {
                            spad0Field = TextFieldValue(cleanSpad0)
                            editSpad0Open = true
                        }
                    )
                }
            }
        }

        val spad0Candidate = spad0Field.text.replace(" ", "").uppercase()
        val validSpad0 = spad0Candidate.isEmpty() ||
            (spad0Candidate.length == 32 && spad0Candidate.all { it.isDigit() || it in 'A'..'F' })
        DsInputDialog(
            visible = editSpad0Open,
            value = spad0Field,
            onValueChange = { spad0Field = it },
            inputFilter = { text -> text.takeIf { it.length <= 32 }?.uppercase() },
            keyboardOptions = DsHexKeyboardOptions,
            onDismissRequest = { editSpad0Open = false },
            title = stringResource(R.string.card_adv_spad0),
            placeholder = stringResource(R.string.card_adv_spad0_placeholder),
            confirmText = stringResource(R.string.card_add_confirm),
            confirmEnabled = validSpad0,
            onConfirm = {
                spad0Hex = spad0Candidate
                editSpad0Open = false
            },
            dismissText = stringResource(R.string.card_add_cancel)
        )

        DsInputDialog(
            visible = editNameOpen,
            value = nameField,
            onValueChange = { nameField = it },
            onDismissRequest = { editNameOpen = false },
            title = stringResource(R.string.card_add_name_label),
            placeholder = stringResource(R.string.card_add_name_placeholder),
            confirmText = stringResource(R.string.card_add_confirm),
            onConfirm = {
                name = nameField.text
                editNameOpen = false
            },
            dismissText = stringResource(R.string.card_add_cancel)
        )

        val idmCandidate = idmField.text.trim().uppercase()
        val validIdm = idmCandidate.length == 16 &&
            idmCandidate.all { it.isDigit() || it in 'A'..'F' }
        DsInputDialog(
            visible = editIdmOpen,
            value = idmField,
            onValueChange = { idmField = it },
            inputFilter = { text -> text.takeIf { it.length <= 16 }?.uppercase() },
            keyboardOptions = DsHexKeyboardOptions,
            onDismissRequest = { editIdmOpen = false },
            title = stringResource(R.string.card_add_idm_label),
            placeholder = stringResource(R.string.card_add_idm_placeholder),
            confirmText = stringResource(R.string.card_add_confirm),
            confirmEnabled = validIdm,
            onConfirm = {
                idm = idmCandidate
                editIdmOpen = false
            },
            dismissText = stringResource(R.string.card_add_cancel)
        )
        return
    }

    DsBottomSheet(
        visible = visible,
        onDismissRequest = { isScanning = false; onDismiss() },
        title = stringResource(titleRes),
        confirmText = stringResource(R.string.card_add_confirm),
        onConfirm = { onConfirm(name, idm, buildConfig(), activateIcon) },
        confirmEnabled = isConfirmEnabled,
        dismissText = stringResource(R.string.card_add_cancel)
    ) {
        OutlinedTextField(
            state = nameFieldState,
            label = { Text(stringResource(R.string.card_add_name_label)) },
            placeholder = { Text(stringResource(R.string.card_add_name_placeholder)) },
            lineLimits = TextFieldLineLimits.SingleLine,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            state = idmFieldState,
            label = { Text(stringResource(R.string.card_add_idm_label)) },
            placeholder = {
                Text(
                    if (isScanning) stringResource(R.string.card_add_idm_scanning)
                    else stringResource(R.string.card_add_idm_placeholder)
                )
            },
            textStyle = MaterialTheme.typography.bodyLarge.merge(MonospaceNumericStyle),
            lineLimits = TextFieldLineLimits.SingleLine,
            inputTransformation = idmInputTransformation,
            keyboardOptions = DsHexKeyboardOptions,
            enabled = !isScanning,
            shape = MaterialTheme.shapes.medium,
            isError = !isScanning && idm.isNotEmpty() && !isIdmValid,
            supportingText = {
                when {
                    isScanning -> Text(
                        stringResource(R.string.card_add_idm_scanning_hint),
                        color = MaterialTheme.colorScheme.primary
                    )
                    idm.isNotEmpty() && !isIdmValid && idm.length == 16 -> Text(
                        stringResource(R.string.card_add_err_invalid_hex),
                        color = MaterialTheme.colorScheme.error
                    )
                    else -> Text("${idm.length} / 16")
                }
            },
            modifier = Modifier.fillMaxWidth()
        )

        val pulseAlpha = if (isScanning && !motion.reduceMotion) {
            val infiniteTransition = rememberInfiniteTransition(label = "nfc_pulse")
            infiniteTransition.animateFloat(
                initialValue = 1f,
                targetValue = 0.35f,
                animationSpec = infiniteRepeatable(
                    animation = motion.pulse(),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "pulse"
            ).value
        } else 1f

        val scanClick = {
            isScanning = !isScanning
            if (isScanning) {
                idm = ""
                focusManager.clearFocus()
            }
        }

        if (isScanning) {
            FilledTonalButton(
                onClick = scanClick,
                shape = MaterialTheme.shapes.full,
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(motion.contentSize())
            ) {
                Icon(
                    imageVector = DsIcons.nfc(true),
                    contentDescription = stringResource(R.string.card_add_scanning),
                    modifier = Modifier
                        .size(18.dp)
                        .graphicsLayer { alpha = pulseAlpha }
                )
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.card_add_scanning))
            }
        } else {
            OutlinedButton(
                onClick = scanClick,
                shape = MaterialTheme.shapes.full,
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(motion.contentSize())
            ) {
                Icon(
                    imageVector = DsIcons.nfc(false),
                    contentDescription = stringResource(R.string.card_add_scanning),
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.card_add_idm_scanning_hint))
            }
        }

        DsGroup {
            DsItem(
                title = stringResource(R.string.card_adv_title),
                trailing = {
                    Icon(
                        imageVector = DsIcons.chevronDown(),
                        contentDescription = null,
                        modifier = Modifier.graphicsLayer { rotationZ = if (advancedExpanded) 180f else 0f }
                    )
                },
                onClick = { advancedExpanded = !advancedExpanded }
            )
            if (advancedExpanded) {
                DsDivider()
                DsItem(
                    title = stringResource(R.string.card_adv_spoof_02fe),
                    summary = stringResource(
                        if (idmHeadUnlocked) R.string.card_adv_spoof_02fe_desc else R.string.card_adv_locked_hint
                    ),
                    trailing = {
                        val selectedHead = if (idmHeadUnlocked) idmHeadOverride else IdmHeadOverride.IDM_02FE
                        DsDropdownButton(
                            options = headOptions,
                            selectedIndex = selectedHead.ordinal,
                            enabled = idmHeadUnlocked,
                            onOptionSelected = {
                                if (idmHeadUnlocked) idmHeadOverride = IdmHeadOverride.entries[it]
                            }
                        )
                    }
                )
                DsDivider()
                DsItem(
                    title = stringResource(R.string.card_adv_felica_cmd),
                    summary = stringResource(R.string.card_adv_felica_cmd_desc),
                    trailing = {
                        DsDropdownButton(
                            options = formatOptions,
                            selectedIndex = responseFormat.ordinal,
                            onOptionSelected = { responseFormat = ResponseFormat.entries[it] }
                        )
                    }
                )
                DsDivider()
                DsItem(
                    title = stringResource(R.string.card_adv_dfc),
                    trailing = {
                        DsDropdownButton(
                            options = dfcLabels,
                            selectedIndex = issuerDfc.ordinal,
                            onOptionSelected = { issuerDfc = IssuerDfc.entries[it] }
                        )
                    }
                )
                DsDivider()
                OutlinedTextField(
                    state = spad0FieldState,
                    label = { Text(stringResource(R.string.card_adv_spad0)) },
                    placeholder = { Text(stringResource(R.string.card_adv_spad0_placeholder)) },
                    textStyle = MaterialTheme.typography.bodyMedium.merge(MonospaceNumericStyle),
                    lineLimits = TextFieldLineLimits.SingleLine,
                    inputTransformation = spad0InputTransformation,
                    keyboardOptions = DsHexKeyboardOptions,
                    isError = !isSpad0Valid,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = KonamikuSpacing.lg, vertical = KonamikuSpacing.sm)
                )
            }
        }

        DsGroup {
            DsItem(title = stringResource(R.string.card_add_activate_icon))
            ActivateIconSelector(
                selectedIcon = activateIcon,
                onSelect = { activateIcon = it },
                modifier = Modifier.padding(
                    start = KonamikuSpacing.lg,
                    end = KonamikuSpacing.lg,
                    bottom = KonamikuSpacing.md
                )
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActivateIconSelector(
    selectedIcon: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val isCoui = LocalDesignSystem.current == DesignSystem.COUI
    val activeBg = if (isCoui) {
        CouiTheme.colorScheme.accent.copy(alpha = 0.16f)
    } else {
        MaterialTheme.colorScheme.primaryContainer
    }
    val inactiveBg = if (isCoui) {
        CouiTheme.colorScheme.onSurface.copy(alpha = 0.06f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val activeTint = if (isCoui) {
        CouiTheme.colorScheme.accent
    } else {
        MaterialTheme.colorScheme.primary
    }
    val inactiveTint = if (isCoui) {
        CouiTheme.colorScheme.onSurfaceVariant
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(KonamikuSpacing.sm),
        verticalArrangement = Arrangement.spacedBy(KonamikuSpacing.sm)
    ) {
        SUPPORTED_ACTIVATE_ICONS.forEach { iconId ->
            val selected = selectedIcon == iconId
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(if (selected) activeBg else inactiveBg)
                    .then(
                        if (selected) {
                            Modifier.border(1.5.dp, activeTint, CircleShape)
                        } else {
                            Modifier
                        }
                    )
                    .clickable { onSelect(iconId) },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = DsIcons.cardActivateIcon(iconId, filled = selected),
                    contentDescription = iconId,
                    tint = if (selected) activeTint else inactiveTint,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
