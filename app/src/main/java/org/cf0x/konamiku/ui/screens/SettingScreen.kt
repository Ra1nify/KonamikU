package org.cf0x.konamiku.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import org.cf0x.konamiku.util.ignore
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.input.nestedscroll.nestedScroll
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.itos.coui.effect.SpotlightPreset
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.shape.CouiShape
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.theme.CouiTheme
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamiccolor.ColorSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.cf0x.konamiku.R
import org.cf0x.konamiku.data.AppDataStore
import org.cf0x.konamiku.data.AppLocale
import org.cf0x.konamiku.data.ColorSource
import org.cf0x.konamiku.data.CouiColorMode
import org.cf0x.konamiku.data.CouiMaterialStyle
import org.cf0x.konamiku.data.DesignSystem
import org.cf0x.konamiku.data.NavigationMode
import org.cf0x.konamiku.data.ScanHapticStyle
import org.cf0x.konamiku.data.ThemeMode
import org.cf0x.konamiku.data.validatedPalettePair
import org.cf0x.konamiku.system.StatusDetector
import org.cf0x.konamiku.ui.components.DsAlertDialog
import org.cf0x.konamiku.ui.components.DsGroup
import org.cf0x.konamiku.ui.components.DsScaffold
import org.cf0x.konamiku.ui.components.DsTopAppBar
import org.cf0x.konamiku.ui.components.LocalOuterBottomPadding
import org.cf0x.konamiku.ui.components.RestartAppDialog
import org.cf0x.konamiku.ui.components.dsClickable
import org.cf0x.konamiku.ui.components.dsVerticalScroll
import org.cf0x.konamiku.ui.screens.settings.SettingsActionRow
import org.cf0x.konamiku.ui.screens.settings.SettingsAppearanceSection
import org.cf0x.konamiku.ui.screens.settings.SettingsDropdownRow
import org.cf0x.konamiku.ui.screens.settings.SettingsExportImportGroup
import org.cf0x.konamiku.ui.screens.settings.SettingsExportLogZipItem
import org.cf0x.konamiku.ui.screens.settings.SettingsGroup
import org.cf0x.konamiku.ui.screens.settings.SettingsLanguageItem
import org.cf0x.konamiku.ui.screens.settings.SettingsLogLevelItem
import org.cf0x.konamiku.ui.screens.settings.SettingsOobeRerunItem
import org.cf0x.konamiku.ui.screens.settings.LicensesScreen
import org.cf0x.konamiku.ui.screens.settings.SettingsSectionHeader
import org.cf0x.konamiku.ui.screens.settings.SettingsSwitchRow
import org.cf0x.konamiku.ui.screens.settings.SettingsUpdateGroup
import org.cf0x.konamiku.ui.theme.AppTokens
import org.cf0x.konamiku.ui.theme.DsIcons
import org.cf0x.konamiku.ui.theme.KonamikuSpacing
import org.cf0x.konamiku.ui.theme.LocalDesignSystem
import org.cf0x.konamiku.util.LogExporter
import org.cf0x.konamiku.util.LogLevel
import org.cf0x.konamiku.util.NfcRestart
import org.cf0x.konamiku.util.ScanHaptics
import org.cf0x.konamiku.util.restartApp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingScreen(dataStore: AppDataStore) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val supportsMonet = true

    var loaded by remember { mutableStateOf(false) }

    var navMode by remember { mutableStateOf(NavigationMode.AUTO) }
    var themeMode by remember { mutableStateOf(ThemeMode.SYSTEM) }
    var colorSource by remember { mutableStateOf(if (supportsMonet) ColorSource.MONET else ColorSource.PRESET) }
    var savedColor by remember { mutableStateOf(Color(0xFF6750A4)) }
    val appLocale by dataStore.appLocale.collectAsState(initial = AppLocale.SYSTEM)
    var pmmEnabled by remember { mutableStateOf(true) }
    var scanHapticStyle by remember { mutableStateOf(ScanHapticStyle.DOUBLE_TAP) }
    var autoStopAfterScan by remember { mutableStateOf(false) }
    val logLevel by dataStore.logLevel.collectAsState(initial = LogLevel.NONE)
    var logLevelExpanded by remember { mutableStateOf(false) }
    val force012e by dataStore.devModeOverride012eAvailable.collectAsState(initial = false)
    var showPmmRestartDialog by remember { mutableStateOf(false) }
    var pendingPmmValue by remember { mutableStateOf(false) }
    var showNfcRestartCompleteDialog by remember { mutableStateOf(false) }
    var paletteStyle by remember { mutableStateOf<PaletteStyle>(PaletteStyle.Expressive) }
    var paletteSpecVersion by remember { mutableStateOf(ColorSpec.SpecVersion.SPEC_2025) }
    var designSystem by remember { mutableStateOf(DesignSystem.MATERIAL_YOU_EXPRESSIVE) }
    var couiColorMode by remember { mutableStateOf(CouiColorMode.NATIVE) }
    var couiMaterialStyle by remember { mutableStateOf(CouiMaterialStyle.BLUR) }
    var showLicenses by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        navMode = dataStore.navigationMode.first()
        themeMode = dataStore.themeMode.first()
        colorSource = dataStore.colorSource.first()
        savedColor = dataStore.presetColor.first()
        pmmEnabled = dataStore.pmmEnabled.first()
        scanHapticStyle = dataStore.scanHapticStyle.first()
        autoStopAfterScan = dataStore.autoStopAfterScan.first()
        paletteStyle = dataStore.paletteStyle.first()
        paletteSpecVersion = dataStore.paletteSpecVersion.first()
        designSystem = dataStore.designSystem.first()
        couiColorMode = dataStore.couiColorMode.first()
        couiMaterialStyle = dataStore.couiMaterialStyle.first()
        loaded = true
    }

    if (!loaded) return

    if (showLicenses) {
        LicensesScreen(onBack = { showLicenses = false })
        return
    }

    val isCoui = LocalDesignSystem.current == DesignSystem.COUI
    val outerBottomPadding = LocalOuterBottomPadding.current
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    DsScaffold(
        modifier = Modifier
            .fillMaxSize()
            .then(if (!isCoui) Modifier.nestedScroll(scrollBehavior.nestedScrollConnection) else Modifier),
        contentWindowInsets = WindowInsets(0),
        topBar = {
            DsTopAppBar(
                title = stringResource(R.string.nav_settings),
                scrollBehavior = if (!isCoui) scrollBehavior else null
            )
        }
    ) { innerPadding ->
        val bottomInset = maxOf(innerPadding.calculateBottomPadding(), outerBottomPadding)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .dsVerticalScroll(rememberScrollState())
                .padding(
                    start = if (isCoui) 0.dp else KonamikuSpacing.lg,
                    end = if (isCoui) 0.dp else KonamikuSpacing.lg,
                    top = innerPadding.calculateTopPadding() + if (isCoui) 4.dp else KonamikuSpacing.md,
                    bottom = bottomInset + KonamikuSpacing.md
                ),
            verticalArrangement = Arrangement.spacedBy(if (isCoui) 0.dp else KonamikuSpacing.sectionGap)
        ) {
            AboutCard(
                context = context,
                title = stringResource(R.string.setting_about)
            )

            SettingsGroup(
                items = listOf {
                    SettingsActionRow(
                        icon = DsIcons.info(),
                        title = stringResource(R.string.setting_licenses),
                        onClick = { showLicenses = true }
                    )
                }
            )

            SettingsAppearanceSection(
                supportsMonet = supportsMonet,
                designSystem = designSystem,
                onDesignSystemChange = {
                    designSystem = it
                    scope.launch { dataStore.saveDesignSystem(it) }
                },
                couiColorMode = couiColorMode,
                onCouiColorModeChange = {
                    couiColorMode = it
                    scope.launch { dataStore.saveCouiColorMode(it) }
                },
                couiMaterialStyle = couiMaterialStyle,
                onCouiMaterialStyleChange = {
                    couiMaterialStyle = it
                    scope.launch { dataStore.saveCouiMaterialStyle(it) }
                },
                navMode = navMode,
                onNavModeChange = {
                    navMode = it
                    scope.launch { dataStore.saveNavigationMode(it) }
                },
                themeMode = themeMode,
                onThemeModeChange = {
                    themeMode = it
                    scope.launch { dataStore.saveThemeMode(it) }
                },
                colorSource = colorSource,
                onColorSourceChange = {
                    colorSource = it
                    scope.launch { dataStore.saveColorSource(it) }
                },
                savedColor = savedColor,
                onSaveColor = {
                    savedColor = it
                    scope.launch { dataStore.savePresetColor(it.toArgb()) }
                },
                paletteStyle = paletteStyle,
                onPaletteStyleChange = {
                    paletteStyle = it
                    scope.launch { dataStore.savePaletteSelection(it, paletteSpecVersion) }
                },
                paletteSpecVersion = paletteSpecVersion,
                onPaletteSpecChange = { spec ->
                    val adjustedStyle = validatedPalettePair(paletteStyle, spec).first
                    paletteSpecVersion = spec
                    paletteStyle = adjustedStyle
                    scope.launch {
                        dataStore.savePaletteSelection(adjustedStyle, spec)
                    }
                },
                languageItem = {
                    SettingsLanguageItem(
                        dataStore = dataStore,
                        appLocale = appLocale,
                        context = context
                    )
                }
            )

            SettingsGroup(
                title = stringResource(R.string.setting_nfc_emulation),
                items = listOf(
                    {
                        SettingsActionRow(
                            icon = DsIcons.payment(),
                            title = stringResource(R.string.setting_nfc_default),
                            subtitle = stringResource(R.string.setting_nfc_default_desc),
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        Intent(Settings.ACTION_NFC_PAYMENT_SETTINGS)
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }.ignore()
                            }
                        )
                    },
                    {
                        SettingsSwitchRow(
                            icon = DsIcons.tune(),
                            title = stringResource(R.string.setting_pmm_title),
                            subtitle = stringResource(R.string.setting_pmm_desc),
                            checked = pmmEnabled,
                            onCheckedChange = { v ->
                                if (v != pmmEnabled) {
                                    pendingPmmValue = v
                                    showPmmRestartDialog = true
                                }
                            }
                        )
                    },
                    {
                        SettingsDropdownRow(
                            icon = DsIcons.nfc(true),
                            title = stringResource(R.string.setting_scan_haptic_title),
                            subtitle = stringResource(R.string.setting_scan_haptic_desc),
                            options = listOf(
                                stringResource(R.string.setting_scan_haptic_off),
                                stringResource(R.string.setting_scan_haptic_double_tap),
                                stringResource(R.string.setting_scan_haptic_arcade_triple),
                                stringResource(R.string.setting_scan_haptic_single_click)
                            ),
                            selectedIndex = scanHapticStyle.ordinal,
                            onSelect = { idx ->
                                val next = ScanHapticStyle.entries[idx]
                                scanHapticStyle = next
                                ScanHaptics.vibrate(context, next)
                                scope.launch { dataStore.saveScanHapticStyle(next) }
                            }
                        )
                    },
                    {
                        SettingsSwitchRow(
                            icon = DsIcons.stop(),
                            title = stringResource(R.string.setting_auto_stop_scan_title),
                            subtitle = stringResource(R.string.setting_auto_stop_scan_desc),
                            checked = autoStopAfterScan,
                            onCheckedChange = { v ->
                                autoStopAfterScan = v
                                scope.launch { dataStore.saveAutoStopAfterScan(v) }
                            }
                        )
                    }
                )
            )

            SettingsExportImportGroup(
                context = context,
                title = stringResource(R.string.setting_export_import)
            )

            SettingsUpdateGroup(
                dataStore = dataStore,
                context = context,
                scope = scope,
                title = stringResource(R.string.setting_update_section)
            )

            SettingsGroup(
                title = stringResource(R.string.setting_debug),
                items = listOf(
                    {
                        SettingsLogLevelItem(
                            level = logLevel,
                            expanded = logLevelExpanded,
                            onExpandChange = { logLevelExpanded = it },
                            onSelect = { v ->
                                logLevelExpanded = false
                                scope.launch {
                                    dataStore.saveLogLevel(v)
                                    if (v.code >= LogLevel.INFO.code) {
                                        val st = StatusDetector.detectAll(context)
                                        LogExporter.logEnvironmentSnapshot(context, st)
                                    }
                                }
                            }
                        )
                    },
                    {
                        SettingsExportLogZipItem(
                            context = context,
                            logLevel = logLevel
                        )
                    },
                    {
                        SettingsSwitchRow(
                            icon = DsIcons.headOverride(),
                            title = stringResource(R.string.setting_force_012e_title),
                            subtitle = stringResource(R.string.setting_force_012e_desc),
                            checked = force012e,
                            onCheckedChange = { v ->
                                scope.launch { dataStore.saveDevModeOverride012eAvailable(v) }
                            }
                        )
                    },
                    {
                        SettingsOobeRerunItem(
                            dataStore = dataStore,
                            context = context
                        )
                    }
                )
            )

            Spacer(Modifier.height(KonamikuSpacing.xl))
        }
    }

    DsAlertDialog(
        visible = showPmmRestartDialog,
        onDismissRequest = { showPmmRestartDialog = false },
        title = stringResource(R.string.setting_pmm_title),
        message = stringResource(R.string.setting_pmm_restart_msg),
        confirmText = stringResource(R.string.card_add_confirm),
        onConfirm = {
            showPmmRestartDialog = false
            pmmEnabled = pendingPmmValue
            scope.launch {
                dataStore.savePmmEnabled(pendingPmmValue)
                val result = NfcRestart.restart(context) { step, oldPid, newPid ->
                    withContext(Dispatchers.Main) {
                        when (step) {
                            NfcRestart.Step.KILL_PROCESS -> if (oldPid != null) {
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.toast_nfc_pid_killed, oldPid.toString()),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                            NfcRestart.Step.ENABLE_NFC -> Toast.makeText(
                                context,
                                context.getString(R.string.toast_nfc_service_refreshed),
                                Toast.LENGTH_SHORT
                            ).show()
                            NfcRestart.Step.CLEAR_CACHE -> Toast.makeText(
                                context,
                                context.getString(R.string.toast_nfc_restarting),
                                Toast.LENGTH_SHORT
                            ).show()
                            NfcRestart.Step.DONE -> if (newPid != null && newPid != oldPid && oldPid != null) {
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.toast_nfc_pid_restarted, newPid.toString()),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                            else -> {}
                        }
                    }
                }

                if (result is NfcRestart.Result.KillFailed) {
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

                if (!result.proxyReachable) {
                    showNfcRestartCompleteDialog = true
                }
            }
        },
        dismissText = stringResource(R.string.card_add_cancel)
    )

    RestartAppDialog(
        visible = showNfcRestartCompleteDialog,
        onConfirm = {
            showNfcRestartCompleteDialog = false
            context.restartApp()
        }
    )
}

@Composable
private fun AboutCard(context: Context, title: String) {
    val versionName = remember(context) {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull() ?: "?"
    }

    val openRepo = {
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/Ra1nify/KonamikU"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }.ignore()
    }

    if (LocalDesignSystem.current == DesignSystem.COUI) {
        DsGroup(title = title) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .dsClickable(
                        shape = CouiPageDefaults.shape,
                        spotlightPreset = SpotlightPreset.OpaqueMedium1,
                        onClick = openRepo
                    )
                    .padding(horizontal = CouiPageDefaults.rowPadding, vertical = KonamikuSpacing.lg),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(KonamikuSpacing.lg)
            ) {
                Surface(
                    modifier = Modifier.size(60.dp),
                    shape = CouiShape(16.dp),
                    color = CouiTheme.colorScheme.accent.copy(alpha = 0.14f)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_launcher_foreground),
                        contentDescription = null,
                        tint = CouiTheme.colorScheme.accent
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    CouiText(
                        text = stringResource(R.string.app_name),
                        kind = CouiTextKind.TopBar,
                        color = CouiTheme.colorScheme.onSurface
                    )
                    CouiText(
                        text = versionName,
                        kind = CouiTextKind.ItemSummary,
                        color = CouiTheme.colorScheme.onSurfaceVariant
                    )
                    CouiText(
                        text = "Ra1nify@Github",
                        kind = CouiTextKind.ItemValue,
                        color = CouiTheme.colorScheme.accent
                    )
                }
                Icon(
                    imageVector = DsIcons.chevronRight(),
                    contentDescription = null,
                    tint = CouiTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        return
    }

    Column {
        SettingsSectionHeader(title)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = openRepo)
                    .padding(KonamikuSpacing.lg),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(KonamikuSpacing.lg)
            ) {
                Surface(
                    modifier = Modifier.size(60.dp),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_launcher_foreground),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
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
                Icon(
                    imageVector = DsIcons.chevronRight(),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
