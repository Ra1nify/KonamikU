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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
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
import org.cf0x.konamiku.data.JsonManager
import org.cf0x.konamiku.data.NfcCard
import org.cf0x.konamiku.ui.theme.AppTokens
import org.cf0x.konamiku.ui.theme.KonamikuSpacing
import org.cf0x.konamiku.util.LogLevel
import org.cf0x.konamiku.util.applyLocale
import java.util.UUID

@Composable
fun SettingsExportImportGroup(context: Context) {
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
        items = listOf {
            Column {
                SettingsActionRow(
                    icon = Icons.Outlined.AccountBalanceWallet,
                    title = stringResource(R.string.setting_export_import),
                    subtitle = if (expanded) null else "${stringResource(R.string.setting_export)} · ${stringResource(R.string.setting_import)}",
                    expanded = expanded,
                    onClick = { expanded = !expanded }
                )
                AnimatedVisibility(
                    visible = expanded,
                    enter = expandVertically(motion.contentSize()) + fadeIn(motion.fast()),
                    exit = shrinkVertically(motion.contentSize()) + fadeOut(motion.fast())
                ) {
                    Column {
                        HorizontalDivider(
                            thickness = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                        )
                        SettingsActionRow(
                            icon = Icons.Outlined.AccountBalanceWallet,
                            title = stringResource(R.string.setting_export),
                            subtitle = stringResource(R.string.setting_export_desc),
                            onClick = { exportLauncher.launch("konamiku_cards.json") }
                        )
                        SettingsActionRow(
                            icon = Icons.Outlined.AccountBalanceWallet,
                            title = stringResource(R.string.setting_import),
                            subtitle = stringResource(R.string.setting_import_desc),
                            onClick = { importLauncher.launch(arrayOf("application/json")) }
                        )
                    }
                }
            }
        }
    )
}

@Composable
fun SettingsLanguageItem(
    dataStore: AppDataStore,
    appLocale: AppLocale,
    context: Context
) {
    val scope = rememberCoroutineScope()
    var expanded by remember { mutableStateOf(false) }
    var pending by remember(appLocale) { mutableStateOf(appLocale) }
    val motion = AppTokens.motion
    val options = AppLocale.entries.filter { it != AppLocale.SYSTEM }.map {
        stringResource(it.labelRes) to it
    }

    Column {
        SettingsActionRow(
            icon = Icons.Outlined.Language,
            title = stringResource(R.string.setting_language),
            subtitle = if (expanded) null else {
                options.firstOrNull { it.second == appLocale }?.first
                    ?: stringResource(R.string.setting_language_en)
            },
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
                options.forEach { (label, value) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { pending = value }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(KonamikuSpacing.md)
                    ) {
                        RadioButton(selected = pending == value, onClick = { pending = value })
                        Text(label, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = KonamikuSpacing.sm),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = { pending = appLocale; expanded = false }) {
                        Text(stringResource(R.string.card_add_cancel))
                    }
                    Spacer(Modifier.width(KonamikuSpacing.sm))
                    Button(
                        onClick = {
                            expanded = false
                            if (pending == appLocale) return@Button
                            scope.launch {
                                dataStore.saveAppLocale(pending)
                                context.applyLocale(pending.tag)
                            }
                        },
                        shape = AppTokens.shapes.control
                    ) {
                        Text(stringResource(R.string.card_add_confirm))
                    }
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

    Column {
        SettingsActionRow(
            icon = Icons.Filled.Build,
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
                            .clickable { onSelect(value) }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(KonamikuSpacing.md)
                    ) {
                        RadioButton(selected = level == value, onClick = { onSelect(value) })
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
        AlertDialog(
            onDismissRequest = { showOobeDialog = false },
            shape = AppTokens.shapes.panel,
            icon = {
                Icon(
                    painter = painterResource(R.drawable.ic_launcher_foreground),
                    contentDescription = null,
                    modifier = Modifier.size(32.dp)
                )
            },
            title = { Text(stringResource(R.string.app_name)) },
            text = { Text(stringResource(R.string.setting_oobe_rerun_confirm)) },
            confirmButton = {
                TextButton(onClick = {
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
                }) {
                    Text(stringResource(R.string.card_add_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showOobeDialog = false }) {
                    Text(stringResource(R.string.card_add_cancel))
                }
            }
        )
    }

    SettingsActionRow(
        icon = Icons.Outlined.Dashboard,
        title = stringResource(R.string.setting_oobe_rerun),
        subtitle = stringResource(R.string.setting_oobe_rerun_desc),
        onClick = { showOobeDialog = true }
    )
}
