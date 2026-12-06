package org.cf0x.konamiku.ui.screens.settings

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import org.cf0x.konamiku.R
import org.cf0x.konamiku.data.AppDataStore
import org.cf0x.konamiku.data.AppLocale
import org.cf0x.konamiku.data.CardListRefreshEvent
import org.cf0x.konamiku.data.DesignSystem
import org.cf0x.konamiku.data.JsonManager
import org.cf0x.konamiku.data.NfcCard
import org.cf0x.konamiku.ui.components.DsAlertDialog
import org.cf0x.konamiku.ui.components.DsBottomSheet
import org.cf0x.konamiku.ui.components.DsDivider
import org.cf0x.konamiku.ui.components.DsGroup
import org.cf0x.konamiku.ui.components.DsItem
import org.cf0x.konamiku.ui.components.DsItemPosition
import org.cf0x.konamiku.ui.components.DsRadioButton
import org.cf0x.konamiku.ui.components.LocalDsItemPosition
import org.cf0x.konamiku.ui.components.dsClickable
import org.cf0x.konamiku.ui.theme.AppTokens
import org.cf0x.konamiku.ui.theme.DsIcons
import org.cf0x.konamiku.ui.theme.KonamikuSpacing
import org.cf0x.konamiku.ui.theme.LocalDesignSystem
import org.cf0x.konamiku.util.LogExporter
import org.cf0x.konamiku.util.LogLevel
import org.cf0x.konamiku.util.applyLocale
import java.util.UUID

@Composable
fun SettingsExportImportGroup(context: Context, title: String? = null) {
    val scope = rememberCoroutineScope()
    val jsonManager = remember { JsonManager(context) }
    var expanded by remember { mutableStateOf(false) }
    val motion = AppTokens.motion

    fun toast(msg: String) {
        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            try {
                val cards = withContext(Dispatchers.IO) { jsonManager.loadCards() }
                if (cards.isEmpty()) {
                    withContext(Dispatchers.Main) { toast(context.getString(R.string.toast_export_empty)) }
                    return@launch
                }
                val json = Json { prettyPrint = true }
                val content = json.encodeToString(ListSerializer(NfcCard.serializer()), cards)
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(content.toByteArray(Charsets.UTF_8))
                    }
                }
                withContext(Dispatchers.Main) {
                    toast(context.getString(R.string.toast_export_success, cards.size))
                }
            } catch (_: Exception) {
                withContext(Dispatchers.Main) { toast(context.getString(R.string.toast_export_fail)) }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            try {
                val rawJson = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText() ?: ""
                }
                if (rawJson.isBlank()) {
                    withContext(Dispatchers.Main) { toast(context.getString(R.string.toast_import_fail_parse)) }
                    return@launch
                }
                val json = Json { ignoreUnknownKeys = true }
                val importedCards: List<NfcCard> = json.decodeFromString(ListSerializer(NfcCard.serializer()), rawJson)
                val validCards = importedCards.filter { card ->
                    card.idm.length == 16 && card.idm.all { it.isDigit() || it in 'A'..'F' || it in 'a'..'f' }
                }
                val invalidCount = importedCards.size - validCards.size
                if (validCards.isEmpty()) {
                    withContext(Dispatchers.Main) {
                        toast(
                            if (invalidCount > 0) context.getString(R.string.toast_import_fail_validation, invalidCount)
                            else context.getString(R.string.toast_import_fail_parse)
                        )
                    }
                    return@launch
                }

                var newCards: List<NfcCard> = emptyList()
                withContext(Dispatchers.IO) {
                    jsonManager.updateCards { existing ->
                        val existingIdms = existing.map { it.idm.uppercase() }.toSet()
                        newCards = validCards
                            .filter { it.idm.uppercase() !in existingIdms }
                            .map { it.copy(id = UUID.randomUUID().toString()) }
                        existing + newCards
                    }
                }
                val duplicateCount = validCards.size - newCards.size
                if (newCards.isEmpty()) {
                    val msg = buildString {
                        if (invalidCount > 0) append(context.getString(R.string.toast_import_fail_validation, invalidCount))
                        if (duplicateCount > 0) {
                            if (invalidCount > 0) append("  ")
                            append(context.getString(R.string.toast_import_duplicate, duplicateCount))
                        }
                    }
                    withContext(Dispatchers.Main) {
                        toast(msg.ifBlank { context.getString(R.string.toast_import_fail_parse) })
                    }
                    return@launch
                }

                CardListRefreshEvent.value = System.currentTimeMillis()
                val msg = buildString {
                    append(context.getString(R.string.toast_import_success, newCards.size))
                    if (invalidCount > 0) append("  ").append(context.getString(R.string.toast_import_fail_validation, invalidCount))
                    if (duplicateCount > 0) append("  ").append(context.getString(R.string.toast_import_duplicate, duplicateCount))
                }
                withContext(Dispatchers.Main) { toast(msg) }
            } catch (_: Exception) {
                withContext(Dispatchers.Main) { toast(context.getString(R.string.toast_import_fail_parse)) }
            }
        }
    }

    SettingsGroup(
        title = title,
        items = listOf(
            {
                SettingsActionRow(
                    icon = DsIcons.exportFile(),
                    title = stringResource(R.string.setting_export),
                    subtitle = stringResource(R.string.setting_export_desc),
                    onClick = { exportLauncher.launch("konamiku_cards.json") }
                )
            },
            {
                SettingsActionRow(
                    icon = DsIcons.importFile(),
                    title = stringResource(R.string.setting_import),
                    subtitle = stringResource(R.string.setting_import_desc),
                    onClick = { importLauncher.launch(arrayOf("application/json")) }
                )
            }
        )
    )
}

@Composable
fun SettingsLanguageItem(
    dataStore: AppDataStore,
    appLocale: AppLocale,
    context: Context
) {
    val scope = rememberCoroutineScope()
    var showSheet by remember { mutableStateOf(false) }
    var pending by remember(appLocale) { mutableStateOf(appLocale) }
    val options = AppLocale.entries.filter { it != AppLocale.SYSTEM }.map {
        stringResource(it.labelRes) to it
    }

    SettingsActionRow(
        icon = DsIcons.language(),
        title = stringResource(R.string.setting_language),
        subtitle = options.firstOrNull { it.second == appLocale }?.first
            ?: stringResource(R.string.setting_language_en),
        onClick = {
            pending = appLocale
            showSheet = true
        }
    )

    DsBottomSheet(
        visible = showSheet,
        onDismissRequest = {
            pending = appLocale
            showSheet = false
        },
        title = stringResource(R.string.setting_language),
        confirmText = stringResource(R.string.card_add_confirm),
        onConfirm = {
            showSheet = false
            if (pending == appLocale) return@DsBottomSheet
            scope.launch {
                dataStore.saveAppLocale(pending)
                context.applyLocale(pending.tag)
            }
        },
        dismissText = stringResource(R.string.card_add_cancel)
    ) {
        DsGroup {
            options.forEachIndexed { idx, (label, value) ->
                if (idx > 0) DsDivider()
                val pos = when {
                    options.size <= 1 -> DsItemPosition.Single
                    idx == 0 -> DsItemPosition.First
                    idx == options.lastIndex -> DsItemPosition.Last
                    else -> DsItemPosition.Middle
                }
                CompositionLocalProvider(LocalDsItemPosition provides pos) {
                    DsItem(
                        title = label,
                        trailing = { DsRadioButton(selected = pending == value) },
                        onClick = { pending = value }
                    )
                }
            }
        }
    }
}

@Composable
fun SettingsLogLevelItem(
    level: LogLevel,
    expanded: Boolean,
    onExpandChange: (Boolean) -> Unit,
    onSelect: (LogLevel) -> Unit
) {
    val motion = AppTokens.motion
    val options = listOf(
        LogLevel.NONE to R.string.setting_log_none,
        LogLevel.ERROR to R.string.setting_log_error,
        LogLevel.WARNING to R.string.setting_log_warning,
        LogLevel.INFO to R.string.setting_log_info,
        LogLevel.DEBUG to R.string.setting_log_debug,
        LogLevel.VERBOSE to R.string.setting_log_verbose
    )
    val currentLabel = options.firstOrNull { it.first == level }?.second ?: R.string.setting_log_none

    if (LocalDesignSystem.current == DesignSystem.COUI) {
        val selectedIndex = options.indexOfFirst { it.first == level }.coerceAtLeast(0)
        SettingsDropdownRow(
            icon = DsIcons.log(),
            title = stringResource(R.string.setting_log_level),
            options = options.map { stringResource(it.second) },
            selectedIndex = selectedIndex,
            onSelect = { idx -> options.getOrNull(idx)?.first?.let(onSelect) }
        )
        return
    }

    Column {
        SettingsActionRow(
            icon = DsIcons.log(),
            title = stringResource(R.string.setting_log_level),
            subtitle = stringResource(currentLabel),
            expanded = expanded,
            onClick = { onExpandChange(!expanded) }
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
                Text(
                    text = stringResource(R.string.setting_log_level_desc),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = KonamikuSpacing.xs)
                )
                options.forEach { (value, labelRes) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .dsClickable(shape = RoundedCornerShape(10.dp)) { onSelect(value) }
                            .padding(vertical = 6.dp, horizontal = KonamikuSpacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(KonamikuSpacing.md)
                    ) {
                        DsRadioButton(selected = level == value)
                        Text(stringResource(labelRes), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsOobeRerunItem(
    dataStore: AppDataStore,
    context: Context
) {
    var showOobeDialog by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    if (showOobeDialog) {
        DsAlertDialog(
            onDismissRequest = { showOobeDialog = false },
            title = stringResource(R.string.app_name),
            message = stringResource(R.string.setting_oobe_rerun_confirm),
            confirmText = stringResource(R.string.card_add_confirm),
            onConfirm = {
                showOobeDialog = false
                scope.launch {
                    dataStore.saveSetupVersion(-1L)
                    (context as? Activity)?.let { act ->
                        act.finishAffinity()
                        act.startActivity(
                            Intent(act, act::class.java).addFlags(
                                Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                            )
                        )
                    }
                }
            },
            dismissText = stringResource(R.string.card_add_cancel)
        )
    }

    SettingsActionRow(
        icon = DsIcons.restart(),
        title = stringResource(R.string.setting_oobe_rerun),
        subtitle = stringResource(R.string.setting_oobe_rerun_desc),
        onClick = { showOobeDialog = true }
    )
}

@Composable
fun SettingsExportLogZipItem(
    context: Context,
    logLevel: LogLevel
) {
    val scope = rememberCoroutineScope()
    var exporting by remember { mutableStateOf(false) }
    val enabled = logLevel != LogLevel.NONE && !exporting

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        exporting = true
        scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        LogExporter.exportLogsAsZip(context, out)
                    } ?: error("Unable to open output stream")
                }
                Toast.makeText(
                    context,
                    context.getString(R.string.setting_log_export_zip_ok),
                    Toast.LENGTH_SHORT
                ).show()
            } catch (_: Exception) {
                Toast.makeText(
                    context,
                    context.getString(R.string.setting_log_export_zip_fail),
                    Toast.LENGTH_SHORT
                ).show()
            } finally {
                exporting = false
            }
        }
    }

    SettingsActionRow(
        icon = DsIcons.exportFile(),
        title = stringResource(R.string.setting_log_export_zip),
        subtitle = stringResource(
            if (logLevel == LogLevel.NONE) {
                R.string.setting_log_export_zip_disabled
            } else {
                R.string.setting_log_export_zip_desc
            }
        ),
        enabled = enabled,
        onClick = {
            if (enabled) {
                exportLauncher.launch(LogExporter.suggestedZipFileName())
            }
        }
    )
}
