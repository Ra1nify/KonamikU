package org.cf0x.konamiku.ui.screens

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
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
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Architecture
import androidx.compose.material.icons.outlined.Colorize
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.RoundedCorner
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.materialkolor.PaletteStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.util.UUID
import org.cf0x.konamiku.R
import org.cf0x.konamiku.data.AppDataStore
import org.cf0x.konamiku.data.AppLocale
import org.cf0x.konamiku.data.CardListRefreshEvent
import org.cf0x.konamiku.data.Changelog
import org.cf0x.konamiku.data.ColorSource
import org.cf0x.konamiku.data.NavigationMode
import org.cf0x.konamiku.data.ThemeMode
import org.cf0x.konamiku.data.JsonManager
import org.cf0x.konamiku.data.NfcCard
import org.cf0x.konamiku.data.UpdateInterval
import org.cf0x.konamiku.data.UpdateFailure
import org.cf0x.konamiku.data.UpdateMode
import org.cf0x.konamiku.system.UpdateChecker
import org.cf0x.konamiku.system.UpdateInstaller
import org.cf0x.konamiku.system.UpdateDownloadService
import org.cf0x.konamiku.system.UpdateManager
import org.cf0x.konamiku.ui.components.RestartAppDialog
import org.cf0x.konamiku.util.restartApp
import org.cf0x.konamiku.ui.components.ColorPickerWheel
import org.cf0x.konamiku.ui.components.SegmentSwitch
import org.cf0x.konamiku.util.NfcRestart
import org.cf0x.konamiku.util.applyLocale

@Composable
fun SettingScreen(dataStore: AppDataStore) {
    val scope   = rememberCoroutineScope()
    val context = LocalContext.current
    val supportsMonet = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    var loaded by remember { mutableStateOf(false) }

    var navMode      by remember { mutableStateOf(NavigationMode.AUTO) }
    var themeMode    by remember { mutableStateOf(ThemeMode.SYSTEM) }
    var colorSource  by remember { mutableStateOf(if (supportsMonet) ColorSource.MONET else ColorSource.PRESET) }
    var savedColor   by remember { mutableStateOf(Color(0xFF6750A4)) }
    val appLocale    by dataStore.appLocale.collectAsState(initial = AppLocale.SYSTEM)
    // Seeded with the same defaults the flows use; the LaunchedEffect below
    // replaces them with the persisted values before anything is shown.
    var devModeForce by remember { mutableStateOf(false) }
    var pmmEnabled by remember { mutableStateOf(true) }
    val logLevel by dataStore.logLevel.collectAsState(initial = org.cf0x.konamiku.util.LogLevel.NONE)
    var logLevelExpanded by remember { mutableStateOf(false) }
    var backgroundEmu by remember { mutableStateOf(false) }
    var showPmmRestartDialog by remember { mutableStateOf(false) }
    var pendingPmmValue by remember { mutableStateOf(false) }
    var showNfcRestartCompleteDialog by remember { mutableStateOf(false) }
    var isExpressive by remember { mutableStateOf(true) }
    var paletteStyle by remember { mutableStateOf(PaletteStyle.TonalSpot) }

    LaunchedEffect(Unit) {
        navMode      = dataStore.navigationMode.first()
        themeMode    = dataStore.themeMode.first()
        colorSource  = dataStore.colorSource.first()
        savedColor   = dataStore.presetColor.first()
        devModeForce = dataStore.devModeForceEmu.first()
        pmmEnabled = dataStore.pmmEnabled.first()
        backgroundEmu = dataStore.backgroundEmulation.first()
        isExpressive = dataStore.themeExpressive.first()
        paletteStyle = dataStore.paletteStyle.first()
        loaded       = true
    }

    var previewColor by remember { mutableStateOf(savedColor) }
    var showPicker   by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) { showPicker = false }
    LaunchedEffect(colorSource) { if (colorSource != ColorSource.PRESET) showPicker = false }

    if (!loaded) return

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // --- Group 1: About ---
        SettingGroup {
            AboutItem(context)
        }

        // --- Group 2: Navigation ---
        SettingGroup {
            SettingHeader(icon = Icons.Outlined.Dashboard, title = stringResource(R.string.setting_nav_layout))
            SegmentSwitch(
                options       = listOf(stringResource(R.string.setting_nav_auto), stringResource(R.string.setting_nav_bottom), stringResource(R.string.setting_nav_rail)),
                selectedIndex = navMode.ordinal,
                onSelect      = { scope.launch { dataStore.saveNavigationMode(NavigationMode.entries[it]) }; navMode = NavigationMode.entries[it] }
            )
        }

        // --- Group 3: Theme Color & Style ---
        SettingGroup {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                SettingHeader(icon = Icons.Outlined.Palette, title = stringResource(R.string.setting_color_source))
                val colorOptions = if (supportsMonet) listOf(stringResource(R.string.setting_color_system), stringResource(R.string.setting_color_custom)) else listOf(stringResource(R.string.setting_color_custom))
                val selectedIndex = if (supportsMonet && colorSource == ColorSource.MONET) 0 else 1

                SegmentSwitch(
                    options       = colorOptions,
                    selectedIndex = selectedIndex,
                    onSelect      = { index ->
                        val next = if (supportsMonet && index == 0) ColorSource.MONET else ColorSource.PRESET
                        scope.launch { dataStore.saveColorSource(next) }
                        colorSource = next
                        if (next == ColorSource.PRESET) showPicker = !showPicker
                    }
                )

                AnimatedVisibility(visible = colorSource == ColorSource.PRESET && showPicker, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        ColorPickerWheel(initialColor = previewColor, onColorChanged = { previewColor = it }, modifier = Modifier.padding(top = 8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = { previewColor = savedColor; showPicker = false }) { Text(stringResource(R.string.card_add_cancel)) }
                            Spacer(Modifier.width(8.dp))
                            Button(onClick = { scope.launch { dataStore.savePresetColor(previewColor.toArgb()) }; savedColor = previewColor; showPicker = false }) { Text(stringResource(R.string.card_add_confirm)) }
                        }
                    }
                }

                AnimatedVisibility(visible = colorSource == ColorSource.PRESET && !showPicker, enter = fadeIn(), exit = fadeOut()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { showPicker = true },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Surface(modifier = Modifier.size(28.dp), shape = MaterialTheme.shapes.small, color = savedColor, tonalElevation = 2.dp) {}
                            Text(text = "#%06X".format(savedColor.toArgb() and 0xFFFFFF), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

    // --- Palette Style selector (decoupled from expressive shapes) ---
                PaletteStyleItem(paletteStyle) { paletteStyle = it; scope.launch { dataStore.savePaletteStyle(it) } }

                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

    // --- Expressive shapes toggle (now only controls corners + typography) ---
                ExpressiveToggleItem(isExpressive) { isExpressive = it; scope.launch { dataStore.saveThemeExpressive(it) } }
            }
        }

        // --- Group 4: Dark Mode ---
        SettingGroup {
            SettingHeader(icon = Icons.Filled.DarkMode, title = stringResource(R.string.setting_theme_mode))
            SegmentSwitch(
                options       = listOf(stringResource(R.string.setting_theme_system), stringResource(R.string.setting_theme_light), stringResource(R.string.setting_theme_dark)),
                selectedIndex = themeMode.ordinal,
                onSelect      = { scope.launch { dataStore.saveThemeMode(ThemeMode.entries[it]) }; themeMode = ThemeMode.entries[it] }
            )
        }

        // --- Group 5: Language ---
        SettingGroup {
            LanguageItem(dataStore, appLocale)
        }

        // --- Group 6: System ---
        SettingGroup {
            NfcSettingsItem(context)
        }

        // --- Group 7: Emulation Scope ---
        SettingGroup {
            BackgroundEmuItem(
                backgroundEmu = backgroundEmu,
                onToggle = { v ->
                    backgroundEmu = v
                    scope.launch { dataStore.saveBackgroundEmulation(v) }
                }
            )
        }

        // --- Group 8: PMm Tool ---
        SettingGroup {
            PmmItem(
                pmmEnabled = pmmEnabled,
                onToggle = { v ->
                    if (v != pmmEnabled) {
                        pendingPmmValue = v
                        showPmmRestartDialog = true
                    }
                }
            )
        }

        // --- Group 8b: Logging ---
        SettingGroup {
            LogLevelItem(
                level = logLevel,
                expanded = logLevelExpanded,
                onExpandChange = { logLevelExpanded = it },
                onSelect = { v ->
                    logLevelExpanded = false
                    scope.launch { dataStore.saveLogLevel(v) }
                }
            )
        }

        // --- Group 9: Debug ---
        SettingGroup {
            DebugSection(
                dataStore = dataStore,
                devMode = devModeForce,
                onDevModeToggle = { v -> devModeForce = v; scope.launch { dataStore.saveDevModeForceEmu(v) } }
            )
        }

        // --- Group 10: Export / Import ---
        SettingGroup {
            ExportImportSection(context)
        }

        // --- Group 11: Update ---
        SettingGroup {
            UpdateSection(dataStore = dataStore, context = context, scope = scope)
        }

        Spacer(Modifier.height(32.dp))
    }

    // PMm restart confirmation dialog
    if (showPmmRestartDialog) {
        AlertDialog(
            onDismissRequest = { showPmmRestartDialog = false },
            title   = { Text(stringResource(R.string.setting_pmm_title)) },
            text    = { Text(stringResource(R.string.setting_pmm_restart_msg)) },
            confirmButton = {
                Button(onClick = {
                    showPmmRestartDialog = false
                    pmmEnabled = pendingPmmValue
                    scope.launch {
                        dataStore.savePmmEnabled(pendingPmmValue)
                        val result = NfcRestart.restart(context) { step, oldPid, newPid ->
                            withContext(Dispatchers.Main) {
                                when (step) {
                                    NfcRestart.Step.KILL_PROCESS -> {
                                        if (oldPid != null) {
                                            Toast.makeText(context, context.getString(R.string.toast_nfc_pid_killed, oldPid.toString()), Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                    NfcRestart.Step.ENABLE_NFC -> {
                                        Toast.makeText(context, context.getString(R.string.toast_nfc_service_refreshed), Toast.LENGTH_SHORT).show()
                                    }
                                    NfcRestart.Step.CLEAR_CACHE -> {
                                        Toast.makeText(context, context.getString(R.string.toast_nfc_restarting), Toast.LENGTH_SHORT).show()
                                    }
                                    NfcRestart.Step.DONE -> {
                                        if (newPid != null && newPid != oldPid && oldPid != null) {
                                            Toast.makeText(context, context.getString(R.string.toast_nfc_pid_restarted, newPid.toString()), Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                    else -> {}
                                }
                            }
                        }

                        if (result is NfcRestart.Result.KillFailed) {
                            // The old NFC process is still alive with the old
                            // hook flag; claiming the toggle succeeded would
                            // leave the UI and the actual patch out of sync.
                            dataStore.savePmmEnabled(!pendingPmmValue)
                            pmmEnabled = !pendingPmmValue
                            withContext(Dispatchers.Main) {
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.toast_nfc_restart_failed, result.pid.toString()),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                            return@launch
                        }

                        // Restarting the app is only needed when dropping the
                        // binder caches did not restore the proxy; asking every
                        // time made an in-process rebind look impossible.
                        if (!result.proxyReachable) {
                            showNfcRestartCompleteDialog = true
                        }
                    }
                }) {
                    Text(stringResource(R.string.card_add_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showPmmRestartDialog = false }) {
                    Text(stringResource(R.string.card_add_cancel))
                }
            }
        )
    }

    // Restart-app dialog shown after NFC restart completes
    if (showNfcRestartCompleteDialog) {
        RestartAppDialog(
            onConfirm = {
                showNfcRestartCompleteDialog = false
                context.restartApp()
            }
        )
    }
}

@Composable
private fun LogLevelItem(
    level: org.cf0x.konamiku.util.LogLevel,
    expanded: Boolean,
    onExpandChange: (Boolean) -> Unit,
    onSelect: (org.cf0x.konamiku.util.LogLevel) -> Unit
) {
    val options = listOf(
        org.cf0x.konamiku.util.LogLevel.NONE to R.string.setting_log_none,
        org.cf0x.konamiku.util.LogLevel.ERROR to R.string.setting_log_error,
        org.cf0x.konamiku.util.LogLevel.WARNING to R.string.setting_log_warning,
        org.cf0x.konamiku.util.LogLevel.INFO to R.string.setting_log_info,
        org.cf0x.konamiku.util.LogLevel.DEBUG to R.string.setting_log_debug,
        org.cf0x.konamiku.util.LogLevel.VERBOSE to R.string.setting_log_verbose
    )
    val currentLabel = options.firstOrNull { it.first == level }?.second
        ?: R.string.setting_log_none

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onExpandChange(!expanded) }
            .padding(vertical = 12.dp, horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Build,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.setting_log_level), style = MaterialTheme.typography.bodyLarge)
                Text(
                    text = stringResource(currentLabel),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline
                )
            }
            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(modifier = Modifier.padding(top = 8.dp)) {
                Text(
                    text = stringResource(R.string.setting_log_level_desc),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                options.forEach { (value, labelRes) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(value) }
                            .padding(vertical = 10.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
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
private fun SettingGroup(content: @Composable ColumnScope.() -> Unit) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape    = MaterialTheme.shapes.extraLarge,
        colors   = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp).fillMaxWidth(),
            content  = content
        )
    }
}

@Composable
private fun SettingHeader(icon: ImageVector, title: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.secondary
        )
    }
}

@Composable
private fun AboutItem(context: android.content.Context) {
    val versionName = runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName
    }.getOrNull() ?: "?"

    val openGitHub: () -> Unit = {
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/Ra1nify/KonamikU"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    Column(
        modifier = Modifier.clickable { openGitHub() }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Surface(
                    modifier = Modifier.size(68.dp),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_launcher_foreground),
                        contentDescription = null,
                        modifier = Modifier.padding(0.dp)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = versionName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Ra1nify@Github",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun ExpressiveToggleItem(enabled: Boolean, onToggle: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = Icons.Outlined.RoundedCorner,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.setting_theme_expressive), style = MaterialTheme.typography.bodyLarge)
            Text(stringResource(R.string.setting_theme_expressive_desc), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
        }
        Switch(checked = enabled, onCheckedChange = onToggle)
    }
}

@Composable
private fun PaletteStyleItem(current: PaletteStyle, onSelect: (PaletteStyle) -> Unit) {
    var expanded by remember { mutableStateOf(false) }

    val options = listOf(
        PaletteStyle.TonalSpot  to stringResource(R.string.setting_palette_style_tonalspot),
        PaletteStyle.Neutral    to stringResource(R.string.setting_palette_style_neutral),
        PaletteStyle.Vibrant    to stringResource(R.string.setting_palette_style_vibrant),
        PaletteStyle.Expressive to stringResource(R.string.setting_palette_style_expressive),
        PaletteStyle.Monochrome to stringResource(R.string.setting_palette_style_monochrome),
        PaletteStyle.Fidelity   to stringResource(R.string.setting_palette_style_fidelity),
        PaletteStyle.Rainbow    to stringResource(R.string.setting_palette_style_rainbow),
    )

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            Modifier.fillMaxWidth().clickable { expanded = !expanded },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Colorize,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.setting_palette_style), style = MaterialTheme.typography.bodyLarge)
                if (!expanded) {
                    Text(
                        options.firstOrNull { it.first == current }?.second ?: current.name,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            }
            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(modifier = Modifier.padding(top = 8.dp)) {
                options.forEach { (style, label) ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { expanded = false; onSelect(style) }
                            .padding(vertical = 10.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        RadioButton(
                            selected = current == style,
                            onClick = { expanded = false; onSelect(style) }
                        )
                        Text(label, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun LanguageItem(dataStore: AppDataStore, appLocale: AppLocale) {
    val scope   = rememberCoroutineScope()
    val context = LocalContext.current
    var expanded by remember { mutableStateOf(false) }
    var pending  by remember(appLocale) { mutableStateOf(appLocale) }
    val options  = AppLocale.entries.filter { it != AppLocale.SYSTEM }.map { 
        stringResource(it.labelRes) to it 
    }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Language,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.setting_language),
                    style = MaterialTheme.typography.bodyLarge
                )
                if (!expanded) {
                    Text(
                        options.firstOrNull { it.second == appLocale }?.first ?: stringResource(R.string.setting_language_en),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            }
            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(modifier = Modifier.padding(top = 12.dp)) {
                options.forEach { (label, value) ->
                    Row(Modifier.fillMaxWidth().clickable { pending = value }.padding(vertical = 12.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        RadioButton(selected = pending == value, onClick = { pending = value })
                        Text(label, style = MaterialTheme.typography.bodyLarge)
                    }
                }
                Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = { pending = appLocale; expanded = false }) { Text(stringResource(R.string.card_add_cancel)) }
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = {
                        expanded = false
                        if (pending == appLocale) return@Button
                        // Persist first, then apply: the locale switch rebuilds
                        // the Activity on some versions, so the write must land
                        // before that happens. Doing it in a coroutine keeps the
                        // disk write off the main thread while preserving order.
                        scope.launch {
                            dataStore.saveAppLocale(pending)
                            context.applyLocale(pending.tag)
                        }
                    }) { Text(stringResource(R.string.card_add_confirm)) }
                }
            }
        }
    }
}

@Composable
private fun NfcSettingsItem(context: android.content.Context) {
    Row(Modifier.fillMaxWidth().clickable { runCatching { context.startActivity(Intent(Settings.ACTION_NFC_PAYMENT_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(
            imageVector = Icons.Outlined.AccountBalanceWallet,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.setting_nfc_default), style = MaterialTheme.typography.bodyLarge)
            Text(stringResource(R.string.setting_nfc_default_desc), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun DebugSection(
    dataStore: AppDataStore,
    devMode: Boolean,
    onDevModeToggle: (Boolean) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Build,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.setting_debug), style = MaterialTheme.typography.bodyLarge)
                if (!expanded) {
                    Text(
                        "${stringResource(R.string.setting_oobe_rerun)} · ${stringResource(R.string.setting_dev_force_emu)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            }
            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(modifier = Modifier.padding(top = 8.dp)) {
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                OobeRerunItem(dataStore)
                Spacer(Modifier.height(8.dp))
                DevModeItem(devMode = devMode, onToggle = onDevModeToggle)
            }
        }
    }
}

// ────── Update section ──────

/**
 * Pre-resolved error messages, one per [UpdateFailure].
 *
 * Built inside composition because `stringResource` is only callable from a
 * @Composable — the update check runs in a coroutine, where it cannot be
 * invoked. Looking the message up by enum keeps the mapping in one place.
 */
@Composable
private fun updateErrorMessages(): Map<UpdateFailure?, String> = mapOf(
    UpdateFailure.NO_URL     to stringResource(R.string.setting_update_err_nourl),
    UpdateFailure.NETWORK    to stringResource(R.string.setting_update_err_network),
    UpdateFailure.BLOCKED    to stringResource(R.string.setting_update_err_blocked),
    UpdateFailure.NOT_FOUND  to stringResource(R.string.setting_update_err_not_found),
    UpdateFailure.MALFORMED  to stringResource(R.string.setting_update_err_invalid),
    UpdateFailure.INVALID    to stringResource(R.string.setting_update_err_invalid),
    UpdateFailure.HTTP       to stringResource(R.string.setting_update_err_network),
    null                     to stringResource(R.string.setting_update_err_network)
)

@Composable
private fun UpdateSection(
    dataStore: AppDataStore,
    context: android.content.Context,
    scope: kotlinx.coroutines.CoroutineScope
) {
    // State
    var showResultDialog by remember { mutableStateOf(false) }
    var resultTitle by remember { mutableStateOf("") }
    var resultMsg by remember { mutableStateOf("") }
    var resultUrl by remember { mutableStateOf("") }
    var resultIsError by remember { mutableStateOf(false) }
    var checking by remember { mutableStateOf(false) }

    // Resolved here (composition scope) so the coroutine below can read it.
    val errorMessages = updateErrorMessages()

    // Live download state published by UpdateDownloadService.
    val downloadState by UpdateDownloadService.state.collectAsState()
    // Remembered so "retry" can rebuild the same request after a failure.
    var lastDownload by remember { mutableStateOf<Triple<String, String, String>?>(null) }

    val customBase by dataStore.updateCustomBase.collectAsState(initial = "")
    val githubBase by dataStore.updateGithubBase.collectAsState(initial = "https://raw.githubusercontent.com/Ra1nify/KonamikU/info/update.json")
    val mirrorBase by dataStore.updateMirrorBase.collectAsState(initial = "https://gh-proxy.com/")
    val updateMode by dataStore.updateMode.collectAsState(initial = UpdateMode.GITHUB)
    val interval by dataStore.updateInterval.collectAsState(initial = UpdateInterval.OFF)

    // Interval selector state
    var intervalExpanded by remember { mutableStateOf(false) }

    // URL editor state
    var urlExpanded by remember { mutableStateOf(false) }

    // Interval labels
    val intervalOptions = listOf(
        UpdateInterval.OFF    to stringResource(R.string.setting_update_interval_off),
        UpdateInterval.MIN_30 to stringResource(R.string.setting_update_interval_30min),
        UpdateInterval.HOUR_1 to stringResource(R.string.setting_update_interval_1h),
        UpdateInterval.HOUR_2 to stringResource(R.string.setting_update_interval_2h),
        UpdateInterval.HOUR_6 to stringResource(R.string.setting_update_interval_6h),
        UpdateInterval.HOUR_12 to stringResource(R.string.setting_update_interval_12h),
        UpdateInterval.HOUR_24 to stringResource(R.string.setting_update_interval_24h),
        UpdateInterval.DAY_3  to stringResource(R.string.setting_update_interval_3d),
        UpdateInterval.DAY_7  to stringResource(R.string.setting_update_interval_7d),
    )

    // Download progress: shown while the foreground service transfers.
    if (downloadState.phase == UpdateDownloadService.Phase.DOWNLOADING) {
        AlertDialog(
            onDismissRequest = { },
            title = { Text(stringResource(R.string.update_title)) },
            text = {
                Column {
                    Text(stringResource(R.string.update_downloading, downloadState.percent))
                    Spacer(Modifier.height(12.dp))
                    LinearProgressIndicator(
                        progress = { downloadState.percent / 100f },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { UpdateDownloadService.cancel(context) }) {
                    Text(stringResource(R.string.update_cancel))
                }
            }
        )
    } else if (downloadState.phase == UpdateDownloadService.Phase.INSTALLING) {
        AlertDialog(
            onDismissRequest = { },
            title = { Text(stringResource(R.string.update_title)) },
            text = { Text(stringResource(R.string.update_installing)) },
            confirmButton = {
                TextButton(onClick = { UpdateDownloadService.cancel(context) }) {
                    Text(stringResource(R.string.update_cancel))
                }
            }
        )
    }

    // Failure: let the user retry, dismiss, or fall back to a browser.
    if (downloadState.phase == UpdateDownloadService.Phase.FAILED) {
        AlertDialog(
            onDismissRequest = { UpdateDownloadService.consumeFailure() },
            title = { Text(stringResource(R.string.update_install_failed)) },
            text = { Text(downloadState.message ?: stringResource(R.string.update_install_failed_desc)) },
            confirmButton = {
                // Retry needs the request that failed. It is only null when the
                // failure was raised by a service run this screen did not start
                // (e.g. after a process restart); offering an inert button was
                // worse than not offering one.
                TextButton(
                    enabled = lastDownload != null,
                    onClick = {
                        val req = lastDownload ?: return@TextButton
                        UpdateDownloadService.consumeFailure()
                        UpdateDownloadService.start(context, req.first, req.second, req.third)
                    }
                ) { Text(stringResource(R.string.update_retry)) }
            },
            dismissButton = {
                Row {
                    TextButton(
                        // Only meaningful when the manifest recorded a URL.
                        enabled = !downloadState.sourceUrl.isNullOrBlank(),
                        onClick = {
                            val url = downloadState.sourceUrl
                            UpdateDownloadService.consumeFailure()
                            if (!url.isNullOrBlank()) {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }
                            }
                        }
                    ) { Text(stringResource(R.string.update_open_browser)) }
                    TextButton(onClick = { UpdateDownloadService.consumeFailure() }) {
                        Text(stringResource(R.string.update_dismiss))
                    }
                }
            }
        )
    }

    // Changelog paging state
    var currentChangelog by remember { mutableStateOf<Changelog?>(null) }
    var currentChangelogUrl by remember { mutableStateOf<String?>(null) }
    var loadingPage by remember { mutableStateOf(false) }
    var latestMirrorPrefix by remember { mutableStateOf("") }

    // Result dialog
    if (showResultDialog) {
        AlertDialog(
            onDismissRequest = { if (!checking && !loadingPage) showResultDialog = false },
            title = { Text(
                when {
                    checking            -> stringResource(R.string.oobe_checking)
                    resultIsError       -> stringResource(R.string.oobe_check_failed)
                    resultUrl.isNotBlank() -> stringResource(R.string.setting_update_new_title)
                    else                -> stringResource(R.string.setting_update_no_update)
                }
            ) },
            text = {
                if (checking) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(stringResource(R.string.oobe_checking), style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(16.dp))
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                } else when {
                    resultIsError -> Text(resultMsg.ifBlank { "Unknown error" })
                    else -> {
                        val maxH = LocalConfiguration.current.screenHeightDp * 0.7f
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = maxH.dp)
                                .verticalScroll(rememberScrollState())
                        ) {
                            if (resultUrl.isNotBlank()) {
                                Text(stringResource(R.string.setting_update_new_msg, resultMsg))
                            }
                            val changelog = currentChangelog
                            if (changelog != null) {
                                Spacer(Modifier.height(8.dp))
                                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                                Spacer(Modifier.height(4.dp))
                                Text("${changelog.version_name} · ${changelog.date}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.height(8.dp))
                                changelog.commits.forEach { commit ->
                                    Surface(
                                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                                        shape = MaterialTheme.shapes.medium,
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        tonalElevation = 1.dp
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            val rawTitle = commit.title.trim('\n', ' ', '|')
                                            val rawBody = commit.body.trim('\n', ' ', '|')
                                            val title = if (rawTitle.isNotBlank()) rawTitle
                                                        else rawBody.lineSequence().firstOrNull()?.trim() ?: ""
                                            val body = if (rawTitle.isNotBlank()) rawBody
                                                       else rawBody.lineSequence().drop(1).joinToString("\n").trim()
                                            if (title.isNotBlank()) { Text(title, style = MaterialTheme.typography.bodyMedium) }
                                            if (body.isNotBlank()) { Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                                        }
                                    }
                                }
                            }
                            if (resultUrl.isBlank() && currentChangelog == null) {
                                Text(stringResource(R.string.setting_update_no_update))
                            }
                        }
                    }
                }
            },
            confirmButton = {
                if (checking || loadingPage) {
                    // No buttons while loading
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val changelog = currentChangelog
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(
                                enabled = changelog?.previous_changelog != null && !loadingPage,
                                onClick = {
                                    loadingPage = true
                                    scope.launch {
                                        val url = changelog!!.previous_changelog!!
                                        val finalUrl = if (latestMirrorPrefix.isNotBlank())
                                            "${latestMirrorPrefix.trimEnd('/')}/${url.trimStart('/')}" else url
                                        val prev = UpdateChecker.fetchChangelog(finalUrl)
                                        if (prev != null) { currentChangelog = prev; currentChangelogUrl = url }
                                        loadingPage = false
                                    }
                                }
                            ) { Text(stringResource(R.string.oobe_previous)) }
                            TextButton(
                                enabled = changelog?.next_changelog != null && !loadingPage,
                                onClick = {
                                    loadingPage = true
                                    scope.launch {
                                        val url = changelog!!.next_changelog!!
                                        val finalUrl = if (latestMirrorPrefix.isNotBlank())
                                            "${latestMirrorPrefix.trimEnd('/')}/${url.trimStart('/')}" else url
                                        val next = UpdateChecker.fetchChangelog(finalUrl)
                                        if (next != null) { currentChangelog = next; currentChangelogUrl = url }
                                        loadingPage = false
                                    }
                                }
                            ) { Text(stringResource(R.string.oobe_next)) }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (resultUrl.isNotBlank()) {
                                TextButton(onClick = {
                                    showResultDialog = false
                                    scope.launch {
                                        val endpoints = UpdateManager.resolveEndpoints(dataStore)
                                        if (!UpdateInstaller.canInstall(context)) {
                                            // Bounce the user to system settings to grant installs.
                                            UpdateInstaller.requestInstallPermission(context)
                                            return@launch
                                        }
                                        val mirrored = endpoints.resolveDownloadUrl(resultUrl)
                                        val direct   = endpoints.directDownloadUrl(resultUrl)
                                        lastDownload = Triple(mirrored, direct, resultMsg)
                                        UpdateDownloadService.start(
                                            context = context,
                                            url = mirrored,
                                            fallbackUrl = direct,
                                            version = resultMsg
                                        )
                                    }
                                }) { Text(stringResource(R.string.setting_update_download)) }
                            }
                            if (resultUrl.isNotBlank()) {
                                TextButton(onClick = { showResultDialog = false }) { Text(stringResource(R.string.setting_update_later)) }
                            } else {
                                TextButton(onClick = { showResultDialog = false }) { Text(stringResource(R.string.card_add_confirm)) }
                            }
                        }
                    }
                }
            },
            dismissButton = {}
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // ── 1. Check Now ──
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = !checking) {
                    showResultDialog = true
                    checking = true
                    scope.launch {
                        // Use the unified check — reads URLs from DataStore internally
                        val state = UpdateManager.performCheck(
                            context = context,
                            dataStore = dataStore,
                            showNotification = false,
                            force = true
                        )
                        // Keep the same mirror prefix the check itself used,
                        // so "previous/next" pagination stays on the same route.
                        latestMirrorPrefix = UpdateManager
                            .resolveEndpoints(dataStore)
                            .changelogMirrorPrefix
                        if (state.errorKind != null) {
                            resultIsError = true
                            resultMsg = errorMessages[state.errorKind]
                                ?: context.getString(R.string.setting_update_err_network)
                            resultUrl = ""
                            // Never leave a stale changelog on screen after a
                            // failure — it reads as "everything is fine".
                            currentChangelog = null
                            currentChangelogUrl = null
                        } else if (state.hasUpdate) {
                            resultIsError = false
                            resultMsg = state.latestVersion
                            resultUrl = state.downloadUrl
                            currentChangelog = state.changelog
                            currentChangelogUrl = state.changelogUrl
                        } else {
                            resultIsError = false
                            resultMsg = state.latestVersion
                            resultUrl = ""
                            currentChangelog = state.changelog
                            currentChangelogUrl = state.changelogUrl
                        }
                        checking = false
                    }
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.SystemUpdate,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.setting_update_check_now), style = MaterialTheme.typography.bodyLarge)
                Text(
                    if (checking) "..." else stringResource(R.string.setting_update_check_now_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline
                )
            }
        }

        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

        // ── 2. Check Interval ──
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { intervalExpanded = !intervalExpanded },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Schedule,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.setting_update_interval), style = MaterialTheme.typography.bodyLarge)
                    if (!intervalExpanded) {
                        Text(
                            intervalOptions.firstOrNull { it.first == interval }?.second
                                ?: stringResource(R.string.setting_update_interval_off),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }
                Icon(
                    imageVector = if (intervalExpanded) Icons.Default.ExpandLess else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }

            AnimatedVisibility(
                visible = intervalExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(modifier = Modifier.padding(top = 8.dp)) {
                    intervalOptions.forEach { (value, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    intervalExpanded = false
                                    scope.launch { dataStore.saveUpdateInterval(value); UpdateManager.schedule(context, value) }
                                }
                                .padding(vertical = 10.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            RadioButton(
                                selected = interval == value,
                                onClick = {
                                    intervalExpanded = false
                                    scope.launch { dataStore.saveUpdateInterval(value); UpdateManager.schedule(context, value) }
                                }
                            )
                            Text(label, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }

        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

        // ── 3. Update URLs ──
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { urlExpanded = !urlExpanded },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Link,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.setting_update_urls), style = MaterialTheme.typography.bodyLarge)
                    if (!urlExpanded) {
                        val modeLabel = when (updateMode) {
                            UpdateMode.PROXY -> "GH-Proxy"
                            else -> "GitHub"
                        }
                        Text(modeLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                    }
                }
                Icon(
                    imageVector = if (urlExpanded) Icons.Default.ExpandLess else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }

            AnimatedVisibility(
                visible = urlExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(modifier = Modifier.padding(top = 8.dp)) {
                    // Mode selector: GitHub / GH-Proxy
                    var selectedMode by remember { mutableStateOf(updateMode) }

                    // Per-mode latency results
                    var latencyGitHub  by remember { mutableStateOf(-1L) }
                    var latencyProxy   by remember { mutableStateOf(-1L) }
                    var validGitHub    by remember { mutableStateOf(false) }
                    var validProxy     by remember { mutableStateOf(false) }
                    var testingLatency by remember { mutableStateOf(false) }
                    var cooldown       by remember { mutableStateOf(0) }

                    LaunchedEffect(cooldown) { if (cooldown > 0) { delay(1000); cooldown-- } }

                    // Build URLs once from DataStore (same resolution as Check Now / Worker)
                    val gitHubUrl = githubBase.ifBlank {
                        "https://raw.githubusercontent.com/Ra1nify/KonamikU/info/update.json"
                    }
                    val mirrorPrefix = mirrorBase.ifBlank { "https://gh-proxy.com/" }
                    val proxiedUrl = "${mirrorPrefix.trimEnd('/')}/${gitHubUrl.trimStart('/')}"
                    // GitHub rows are tested without the mirror; the proxy row with it.
                    val directUrl = if (customBase.isNotBlank()) customBase else gitHubUrl
                    val proxyUrl = if (customBase.isNotBlank()) customBase else proxiedUrl

                    // Render each mode row
                    listOf(
                        UpdateMode.GITHUB to validGitHub,
                        UpdateMode.PROXY  to validProxy
                    ).forEach { (mode, isValid) ->
                        val label = when (mode) { UpdateMode.GITHUB -> "GitHub"; UpdateMode.PROXY -> "GH-Proxy" }
                        val latMs = when (mode) {
                            UpdateMode.GITHUB -> latencyGitHub
                            UpdateMode.PROXY  -> latencyProxy
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedMode = mode }
                                .padding(vertical = 6.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = selectedMode == mode, onClick = { selectedMode = mode })
                            Text(
                                label,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f),
                                color = if (testingLatency || latMs < 0 || isValid) MaterialTheme.colorScheme.onSurface
                                        else MaterialTheme.colorScheme.error
                            )

                            // Latency or invalid flag on the right
                            if (testingLatency || latMs >= 0 || (latMs <= -1 && isValid)) {
                                Text(
                                    text = when {
                                        testingLatency          -> "…"
                                        latMs >= 0 && isValid   -> "${latMs}ms"
                                        latMs >= 0 && !isValid  -> "invalid"
                                        latMs < 0 && isValid    -> ""
                                        else                    -> "invalid"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = when {
                                        testingLatency          -> MaterialTheme.colorScheme.onSurfaceVariant
                                        latMs >= 0 && !isValid  -> MaterialTheme.colorScheme.error
                                        latMs >= 0 && latMs > 5000 -> MaterialTheme.colorScheme.error
                                        latMs >= 0 && latMs > 200  -> MaterialTheme.colorScheme.tertiary
                                        latMs >= 0              -> MaterialTheme.colorScheme.primary
                                        else                    -> MaterialTheme.colorScheme.error
                                    }
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Check Latency (tests all modes)
                        TextButton(
                            onClick = {
                                testingLatency = true; cooldown = 5
                                scope.launch {
                                    val gh = UpdateChecker.testAndValidate(directUrl)
                                    val pr = UpdateChecker.testAndValidate(proxyUrl)
                                    latencyGitHub = gh?.first ?: -1; validGitHub = gh?.second ?: false
                                    latencyProxy  = pr?.first ?: -1; validProxy  = pr?.second ?: false
                                    testingLatency = false
                                }
                            },
                            enabled = !testingLatency && cooldown == 0
                        ) { Text(stringResource(R.string.setting_update_latency)) }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { urlExpanded = false }) { Text(stringResource(R.string.card_add_cancel)) }
                            Button(onClick = {
                                urlExpanded = false
                                scope.launch {
                                    dataStore.saveUpdateMode(selectedMode)
                                }
                            }) { Text(stringResource(R.string.card_add_confirm)) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OobeRerunItem(dataStore: AppDataStore) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showDialog by remember { mutableStateOf(false) }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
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
                    showDialog = false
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
                TextButton(onClick = { showDialog = false }) {
                    Text(stringResource(R.string.card_add_cancel))
                }
            }
        )
    }

    Row(
        Modifier.fillMaxWidth().clickable { showDialog = true },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = Icons.Outlined.Dashboard,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.setting_oobe_rerun), style = MaterialTheme.typography.bodyLarge)
            Text(stringResource(R.string.setting_oobe_rerun_desc), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
        }
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun LatencyRow(label: String, ms: Long) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodySmall)
        Text(
            text = when {
                ms < 0   -> ""
                ms > 5000 -> "timeout"
                else     -> "${ms}ms"
            },
            style = MaterialTheme.typography.bodySmall,
            color = when {
                ms < 0    -> MaterialTheme.colorScheme.onSurfaceVariant
                ms > 5000 -> MaterialTheme.colorScheme.error
                ms > 200  -> MaterialTheme.colorScheme.tertiary
                else      -> MaterialTheme.colorScheme.primary
            }
        )
    }
}

@Composable
private fun DevModeItem(devMode: Boolean, onToggle: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(
            imageVector = Icons.Filled.Build,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.setting_dev_force_emu), style = MaterialTheme.typography.bodyLarge)
            Text(stringResource(R.string.setting_dev_force_emu_desc), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
        }
        Switch(checked = devMode, onCheckedChange = onToggle)
    }
}

@Composable
private fun PmmItem(pmmEnabled: Boolean, onToggle: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(
            imageVector = Icons.Outlined.Architecture,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.setting_pmm_title), style = MaterialTheme.typography.bodyLarge)
            Text(stringResource(R.string.setting_pmm_desc), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
        }
        Switch(checked = pmmEnabled, onCheckedChange = onToggle)
    }
}

@Composable
private fun BackgroundEmuItem(backgroundEmu: Boolean, onToggle: (Boolean) -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.AccountBalanceWallet,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.setting_background_emu), style = MaterialTheme.typography.bodyLarge)
                Text(stringResource(R.string.setting_background_emu_desc), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
            }
            Switch(checked = backgroundEmu, onCheckedChange = onToggle)
        }
        if (backgroundEmu) {
            Text(
                stringResource(R.string.setting_background_emu_warn),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(start = 30.dp, top = 4.dp)
            )
        }
    }
}

// ────── Export / Import section ──────

@Composable
private fun ExportImportSection(context: android.content.Context) {
    val scope = rememberCoroutineScope()
    val jsonManager = remember { JsonManager(context) }

    var expanded by remember { mutableStateOf(false) }

    // Toast helper
    fun toast(msg: String) {
        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
    }

    // --- Export launcher ---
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
                val content = json.encodeToString(kotlinx.serialization.builtins.ListSerializer(NfcCard.serializer()), cards)
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(content.toByteArray(Charsets.UTF_8))
                    }
                }
                withContext(Dispatchers.Main) { toast(context.getString(R.string.toast_export_success, cards.size)) }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { toast(context.getString(R.string.toast_export_fail)) }
            }
        }
    }

    // --- Import launcher ---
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
                val importedCards: List<NfcCard> = json.decodeFromString(
                    kotlinx.serialization.builtins.ListSerializer(NfcCard.serializer()), rawJson
                )

                // Validate: IDm must be 16 hex chars
                val invalidCount = importedCards.count { card ->
                    !(card.idm.length == 16 && card.idm.all { it.isDigit() || it in 'A'..'F' || it in 'a'..'f' })
                }
                val validCards = importedCards.filter { card ->
                    card.idm.length == 16 && card.idm.all { it.isDigit() || it in 'A'..'F' || it in 'a'..'f' }
                }

                if (validCards.isEmpty()) {
                    withContext(Dispatchers.Main) {
                        toast(if (invalidCount > 0) context.getString(R.string.toast_import_fail_validation, invalidCount)
                        else context.getString(R.string.toast_import_fail_parse))
                    }
                    return@launch
                }

                // Merge into the stored list under one lock: reading and writing
                // separately used to overwrite cards added/deleted meanwhile.
                var newCards: List<org.cf0x.konamiku.data.NfcCard> = emptyList()
                withContext(Dispatchers.IO) {
                    jsonManager.updateCards { existingCards ->
                        val existingIdms = existingCards.map { it.idm.uppercase() }.toSet()
                        newCards = validCards.filter { it.idm.uppercase() !in existingIdms }.map {
                            it.copy(id = UUID.randomUUID().toString())
                        }
                        existingCards + newCards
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
                    withContext(Dispatchers.Main) { toast(msg.ifBlank { context.getString(R.string.toast_import_fail_parse) }) }
                    return@launch
                }

                // Notify MainScreen to refresh
                CardListRefreshEvent.value = System.currentTimeMillis()

                val msg = buildString {
                    append(context.getString(R.string.toast_import_success, newCards.size))
                    if (invalidCount > 0) append("  ").append(context.getString(R.string.toast_import_fail_validation, invalidCount))
                    if (duplicateCount > 0) append("  ").append(context.getString(R.string.toast_import_duplicate, duplicateCount))
                }
                withContext(Dispatchers.Main) { toast(msg) }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { toast(context.getString(R.string.toast_import_fail_parse)) }
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.AccountBalanceWallet,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.setting_export_import), style = MaterialTheme.typography.bodyLarge)
                if (!expanded) {
                    Text(
                        "${stringResource(R.string.setting_export)} · ${stringResource(R.string.setting_import)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            }
            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(modifier = Modifier.padding(top = 8.dp)) {
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                // Export row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { exportLauncher.launch("konamiku_cards.json") },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AccountBalanceWallet,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.setting_export), style = MaterialTheme.typography.bodyLarge)
                        Text(stringResource(R.string.setting_export_desc), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                    }
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(Modifier.height(8.dp))

                // Import row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { importLauncher.launch(arrayOf("application/json")) },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AccountBalanceWallet,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.setting_import), style = MaterialTheme.typography.bodyLarge)
                        Text(stringResource(R.string.setting_import_desc), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                    }
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
