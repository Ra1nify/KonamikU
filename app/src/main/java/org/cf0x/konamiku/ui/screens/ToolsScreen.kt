package org.cf0x.konamiku.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import com.itos.coui.layout.CouiPageDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.cf0x.konamiku.ui.components.DsItemPosition
import org.cf0x.konamiku.ui.components.LocalDsItemPosition
import org.cf0x.konamiku.ui.components.couiCardLayer
import org.cf0x.konamiku.ui.components.dsVerticalScroll
import org.cf0x.konamiku.ui.components.rememberDsTopAppBarScrollBehavior
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.itos.coui.theme.CouiTheme
import org.cf0x.konamiku.R
import org.cf0x.konamiku.data.DesignSystem
import org.cf0x.konamiku.nfc.NfcDiagStore
import org.cf0x.konamiku.ui.components.ConvertResult
import org.cf0x.konamiku.ui.components.ConverterField
import org.cf0x.konamiku.ui.components.DsDivider
import org.cf0x.konamiku.ui.components.DsGroup
import org.cf0x.konamiku.ui.components.DsItem
import org.cf0x.konamiku.ui.components.DsScaffold
import org.cf0x.konamiku.ui.components.DsTopAppBar
import org.cf0x.konamiku.ui.components.LocalOuterBottomPadding
import org.cf0x.konamiku.ui.components.ReorderableConverter
import org.cf0x.konamiku.ui.theme.AppTokens
import org.cf0x.konamiku.ui.theme.DsIcons
import org.cf0x.konamiku.ui.theme.DsSemanticColors
import org.cf0x.konamiku.ui.theme.KonamikuSpacing
import org.cf0x.konamiku.ui.theme.LocalDesignSystem
import org.cf0x.konamiku.util.AimeAccessCodeConverter
import org.cf0x.konamiku.util.CardIdConverter

private val HEX_CHARS = ('0'..'9') + ('A'..'F')
private val KONAMI_ALPHA = "0123456789ABCDEFGHJKLMNPRSTUWXYZ".toSet()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToolsScreen() {
    val designSystem = LocalDesignSystem.current
    val isCoui = designSystem == DesignSystem.COUI
    val isMiuix = designSystem == DesignSystem.MIUIX
    val outerBottomPadding = LocalOuterBottomPadding.current
    val topBarScrollBehavior = rememberDsTopAppBarScrollBehavior()
    DsScaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0),
        topBar = {
            DsTopAppBar(
                title = stringResource(R.string.nav_tools),
                scrollBehavior = topBarScrollBehavior
            )
        }
    ) { innerPadding ->
        val bottomInset = maxOf(innerPadding.calculateBottomPadding(), outerBottomPadding)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .dsVerticalScroll(rememberScrollState(), topBarScrollBehavior = topBarScrollBehavior)
                .padding(
                    start = if (isCoui || isMiuix) 0.dp else KonamikuSpacing.lg,
                    end = if (isCoui || isMiuix) 0.dp else KonamikuSpacing.lg,
                    top = innerPadding.calculateTopPadding() + if (isCoui || isMiuix) 4.dp else KonamikuSpacing.md,
                    bottom = bottomInset + KonamikuSpacing.md
                )
        ) {
            if (isCoui || isMiuix) {
                IdConverterPanel()
                Spacer(Modifier.height(10.dp))
                if (isCoui) {
                    Column(
                        modifier = Modifier
                            .padding(horizontal = CouiPageDefaults.horizontalMargin)
                            .fillMaxWidth()
                            .couiCardLayer()
                            .clip(CouiPageDefaults.shape)
                            .background(CouiTheme.colorScheme.card)
                    ) {
                        DsItem(
                            title = stringResource(R.string.tools_converter_tip),
                            icon = {
                                Icon(
                                    imageVector = DsIcons.info(),
                                    contentDescription = null,
                                    tint = CouiTheme.colorScheme.accent
                                )
                            }
                        )
                    }
                } else {
                    DsGroup {
                        DsItem(
                            title = stringResource(R.string.tools_converter_tip),
                            icon = {
                                Icon(
                                    imageVector = DsIcons.info(),
                                    contentDescription = null,
                                    tint = DsSemanticColors.itemIcon()
                                )
                            }
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(KonamikuSpacing.sm)) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = AppTokens.shapes.card,
                        color = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(KonamikuSpacing.lg),
                            verticalArrangement = Arrangement.spacedBy(KonamikuSpacing.md)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(KonamikuSpacing.md)
                            ) {
                                Surface(
                                    modifier = Modifier.size(40.dp),
                                    shape = AppTokens.shapes.iconBadge,
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = DsIcons.compareArrows(),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = stringResource(R.string.tools_id_converter_title),
                                    style = MaterialTheme.typography.titleLarge
                                )
                            }

                            IdConverterPanel()
                        }
                    }

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = AppTokens.shapes.card,
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(KonamikuSpacing.lg),
                            horizontalArrangement = Arrangement.spacedBy(KonamikuSpacing.md),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = DsIcons.info(),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = stringResource(R.string.tools_converter_tip),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
                Spacer(Modifier.height(KonamikuSpacing.xl))
            }

            ToolsDiagnosticsPanel(isGroupedDs = isCoui || isMiuix)
        }
    }
}

@Composable
private fun ToolsDiagnosticsPanel(isGroupedDs: Boolean) {
    val tlvSnapshot by NfcDiagStore.tlvSnapshot.collectAsState()
    val frames by NfcDiagStore.frames.collectAsState()

    val formatFrameSummary: (org.cf0x.konamiku.nfc.FelicaFrameDiag) -> String = { frame ->
        val blocksText = if (frame.blocks.isEmpty()) {
            "—"
        } else {
            frame.blocks.joinToString(", ") { "0x%02X".format(it) }
        }
        "${frame.timestamp} · ${frame.command} [$blocksText]"
    }

    if (isGroupedDs) {
        val hasContentToClear = tlvSnapshot != null || frames.isNotEmpty()
        DsGroup(title = stringResource(R.string.tools_diag_title)) {
            CompositionLocalProvider(LocalDsItemPosition provides DsItemPosition.First) {
                DsItem(
                    title = stringResource(R.string.tools_diag_tlv_label),
                    summary = tlvSnapshot ?: stringResource(R.string.tools_diag_tlv_empty)
                )
            }
            DsDivider()
            if (frames.isEmpty()) {
                CompositionLocalProvider(
                    LocalDsItemPosition provides if (hasContentToClear) DsItemPosition.Middle else DsItemPosition.Last
                ) {
                    DsItem(title = stringResource(R.string.tools_diag_frames_empty))
                }
            } else {
                frames.forEachIndexed { index, frame ->
                    val pos = if (!hasContentToClear && index == frames.lastIndex) {
                        DsItemPosition.Last
                    } else {
                        DsItemPosition.Middle
                    }
                    CompositionLocalProvider(LocalDsItemPosition provides pos) {
                        DsItem(
                            title = formatFrameSummary(frame),
                            summary = if (frame.responded) "0x07/0x09 OK" else "Pass-through"
                        )
                    }
                    if (index < frames.lastIndex) {
                        DsDivider()
                    }
                }
            }
            if (hasContentToClear) {
                DsDivider()
                CompositionLocalProvider(LocalDsItemPosition provides DsItemPosition.Last) {
                    DsItem(
                        title = stringResource(R.string.tools_diag_clear),
                        icon = {
                            Icon(
                                imageVector = DsIcons.delete(),
                                contentDescription = null,
                                tint = DsSemanticColors.itemIcon()
                            )
                        },
                        onClick = { NfcDiagStore.clear() }
                    )
                }
            }
        }
    } else {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = AppTokens.shapes.card,
            color = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(KonamikuSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(KonamikuSpacing.sm)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.tools_diag_title),
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (tlvSnapshot != null || frames.isNotEmpty()) {
                        TextButton(onClick = { NfcDiagStore.clear() }) {
                            Text(stringResource(R.string.tools_diag_clear))
                        }
                    }
                }
                Text(
                    text = "${stringResource(R.string.tools_diag_tlv_label)}: ${tlvSnapshot ?: stringResource(R.string.tools_diag_tlv_empty)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (frames.isEmpty()) {
                    Text(
                        text = stringResource(R.string.tools_diag_frames_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    frames.forEach { frame ->
                        Text(
                            text = "${formatFrameSummary(frame)} (${if (frame.responded) "OK" else "Pass-through"})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun IdConverterPanel() {
    val fields = listOf(
        ConverterField(
            label = stringResource(R.string.tools_label_idm),
            placeholder = stringResource(R.string.card_add_idm_placeholder),
            keyboardType = KeyboardType.Ascii,
            capitalization = KeyboardCapitalization.Characters,
            maxLength = 16,
            filter = { it.uppercase().filter { c -> c in HEX_CHARS }.take(16) },
            validate = { v ->
                v.length == 16 && v.all { it in HEX_CHARS } &&
                    (v.startsWith("E004") || v.startsWith("0"))
            }
        ),
        ConverterField(
            label = stringResource(R.string.tools_label_kid),
            placeholder = "FW5331K31WT1ZY2U",
            keyboardType = KeyboardType.Ascii,
            capitalization = KeyboardCapitalization.Characters,
            maxLength = 16,
            filter = { it.uppercase().filter { c -> c in KONAMI_ALPHA }.take(16) },
            validate = { v -> v.length == 16 && v.all { it in KONAMI_ALPHA } }
        ),
        ConverterField(
            label = stringResource(R.string.tools_label_ac),
            placeholder = "00081234123412341234",
            keyboardType = KeyboardType.Number,
            capitalization = KeyboardCapitalization.None,
            maxLength = 20,
            filter = { it.filter { c -> c.isDigit() }.take(20) },
            validate = { v -> v.filter { it.isDigit() }.length == 20 }
        )
    )

    val context = LocalContext.current
    ReorderableConverter(
        fields = fields,
        onConvert = { sourceIndex, value -> convertAll(sourceIndex, value, context) }
    )
}

private fun convertAll(
    sourceIndex: Int,
    value: String,
    context: android.content.Context
): List<ConvertResult> = when (sourceIndex) {
    0 -> {
        val kid = when (val r = CardIdConverter.toKonamiId(value, context::getString)) {
            is CardIdConverter.Result.Success -> ConvertResult.Success(r.value)
            is CardIdConverter.Result.Failure -> ConvertResult.Failure(r.reason)
        }
        listOf(ConvertResult.Skip, kid, idmToAccessCodeResult(value, context))
    }
    1 -> {
        val idmResult = CardIdConverter.toUid(value, context::getString)
        val idm = when (idmResult) {
            is CardIdConverter.Result.Success -> ConvertResult.Success(idmResult.value)
            is CardIdConverter.Result.Failure -> ConvertResult.Failure(idmResult.reason)
        }
        val ac = if (idmResult is CardIdConverter.Result.Success) {
            idmToAccessCodeResult(idmResult.value, context)
        } else {
            ConvertResult.Failure(context.getString(R.string.tools_err_generic))
        }
        listOf(idm, ConvertResult.Skip, ac)
    }
    2 -> {
        val digits = value.filter { it.isDigit() }
        val idmResult = AimeAccessCodeConverter.accessCodeToIdm(digits, context::getString)
        val (idmStr, idmConvertResult) = when (idmResult) {
            is AimeAccessCodeConverter.Result.Single ->
                idmResult.value to ConvertResult.Success(idmResult.value)
            is AimeAccessCodeConverter.Result.Ambiguous ->
                idmResult.positive to ConvertResult.Warning(
                    value = idmResult.positive,
                    note = context.getString(R.string.tools_warn_ambiguous)
                )
            is AimeAccessCodeConverter.Result.Failure ->
                null to ConvertResult.Failure(idmResult.reason)
        }
        val kid = if (idmStr != null) {
            when (val r = CardIdConverter.toKonamiId(idmStr, context::getString)) {
                is CardIdConverter.Result.Success -> ConvertResult.Success(r.value)
                is CardIdConverter.Result.Failure -> ConvertResult.Failure(r.reason)
            }
        } else {
            ConvertResult.Failure(context.getString(R.string.tools_err_generic))
        }
        listOf(idmConvertResult, kid, ConvertResult.Skip)
    }
    else -> List(3) { ConvertResult.Skip }
}

private fun idmToAccessCodeResult(idm: String, context: android.content.Context): ConvertResult =
    when (val r = AimeAccessCodeConverter.idmToAccessCode(idm, context::getString)) {
        is AimeAccessCodeConverter.Result.Single ->
            ConvertResult.Success(AimeAccessCodeConverter.formatAccessCode(r.value))
        is AimeAccessCodeConverter.Result.Ambiguous ->
            ConvertResult.Warning(
                value = AimeAccessCodeConverter.formatAccessCode(r.positive),
                note = context.getString(R.string.tools_warn_ambiguous)
            )
        is AimeAccessCodeConverter.Result.Failure ->
            ConvertResult.Failure(r.reason)
    }
