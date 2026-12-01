package org.cf0x.konamiku.ui.screens.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.cf0x.konamiku.R
import org.cf0x.konamiku.data.AppDataStore
import org.cf0x.konamiku.data.Changelog
import org.cf0x.konamiku.data.UpdateFailure
import org.cf0x.konamiku.data.UpdateInterval
import org.cf0x.konamiku.data.UpdateMode
import org.cf0x.konamiku.system.UpdateChecker
import org.cf0x.konamiku.system.UpdateDownloadService
import org.cf0x.konamiku.system.UpdateInstaller
import org.cf0x.konamiku.system.UpdateManager
import org.cf0x.konamiku.ui.theme.AppTokens
import org.cf0x.konamiku.ui.theme.KonamikuSpacing

@Composable
private fun updateErrorMessages(): Map<UpdateFailure?, String> = mapOf(
    UpdateFailure.NO_URL to stringResource(R.string.setting_update_err_nourl),
    UpdateFailure.NETWORK to stringResource(R.string.setting_update_err_network),
    UpdateFailure.BLOCKED to stringResource(R.string.setting_update_err_blocked),
    UpdateFailure.NOT_FOUND to stringResource(R.string.setting_update_err_not_found),
    UpdateFailure.MALFORMED to stringResource(R.string.setting_update_err_invalid),
    UpdateFailure.INVALID to stringResource(R.string.setting_update_err_invalid),
    UpdateFailure.HTTP to stringResource(R.string.setting_update_err_network),
    null to stringResource(R.string.setting_update_err_network)
)

@Composable
fun SettingsUpdateGroup(
    dataStore: AppDataStore,
    context: Context,
    scope: CoroutineScope
) {
    val motion = AppTokens.motion
    var showResultDialog by remember { mutableStateOf(false) }
    var resultMsg by remember { mutableStateOf("") }
    var resultUrl by remember { mutableStateOf("") }
    var resultIsError by remember { mutableStateOf(false) }
    var checking by remember { mutableStateOf(false) }

    val errorMessages = updateErrorMessages()
    val downloadState by UpdateDownloadService.state.collectAsState()
    var lastDownload by remember { mutableStateOf<Triple<String, String, String>?>(null) }

    val customBase by dataStore.updateCustomBase.collectAsState(initial = "")
    val githubBase by dataStore.updateGithubBase.collectAsState(
        initial = "https://raw.githubusercontent.com/Ra1nify/KonamikU/info/update.json"
    )
    val mirrorBase by dataStore.updateMirrorBase.collectAsState(initial = "https://gh-proxy.com/")
    val updateMode by dataStore.updateMode.collectAsState(initial = UpdateMode.GITHUB)
    val interval by dataStore.updateInterval.collectAsState(initial = UpdateInterval.OFF)

    var intervalExpanded by remember { mutableStateOf(false) }
    var urlExpanded by remember { mutableStateOf(false) }

    val intervalOptions = listOf(
        UpdateInterval.OFF to stringResource(R.string.setting_update_interval_off),
        UpdateInterval.MIN_30 to stringResource(R.string.setting_update_interval_30min),
        UpdateInterval.HOUR_1 to stringResource(R.string.setting_update_interval_1h),
        UpdateInterval.HOUR_2 to stringResource(R.string.setting_update_interval_2h),
        UpdateInterval.HOUR_6 to stringResource(R.string.setting_update_interval_6h),
        UpdateInterval.HOUR_12 to stringResource(R.string.setting_update_interval_12h),
        UpdateInterval.HOUR_24 to stringResource(R.string.setting_update_interval_24h),
        UpdateInterval.DAY_3 to stringResource(R.string.setting_update_interval_3d),
        UpdateInterval.DAY_7 to stringResource(R.string.setting_update_interval_7d)
    )

    if (downloadState.phase == UpdateDownloadService.Phase.DOWNLOADING) {
        AlertDialog(
            onDismissRequest = {},
            shape = AppTokens.shapes.panel,
            title = { Text(stringResource(R.string.update_title)) },
            text = {
                Column {
                    Text(stringResource(R.string.update_downloading, downloadState.percent))
                    Spacer(Modifier.height(KonamikuSpacing.md))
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
            onDismissRequest = {},
            shape = AppTokens.shapes.panel,
            title = { Text(stringResource(R.string.update_title)) },
            text = { Text(stringResource(R.string.update_installing)) },
            confirmButton = {
                TextButton(onClick = { UpdateDownloadService.cancel(context) }) {
                    Text(stringResource(R.string.update_cancel))
                }
            }
        )
    }

    if (downloadState.phase == UpdateDownloadService.Phase.FAILED) {
        AlertDialog(
            onDismissRequest = { UpdateDownloadService.consumeFailure() },
            shape = AppTokens.shapes.panel,
            title = { Text(stringResource(R.string.update_install_failed)) },
            text = { Text(downloadState.message ?: stringResource(R.string.update_install_failed_desc)) },
            confirmButton = {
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

    var currentChangelog by remember { mutableStateOf<Changelog?>(null) }
    var loadingPage by remember { mutableStateOf(false) }
    var latestMirrorPrefix by remember { mutableStateOf("") }

    if (showResultDialog) {
        AlertDialog(
            onDismissRequest = { if (!checking && !loadingPage) showResultDialog = false },
            shape = AppTokens.shapes.panel,
            title = {
                Text(
                    when {
                        checking -> stringResource(R.string.oobe_checking)
                        resultIsError -> stringResource(R.string.oobe_check_failed)
                        resultUrl.isNotBlank() -> stringResource(R.string.setting_update_new_title)
                        else -> stringResource(R.string.setting_update_no_update)
                    }
                )
            },
            text = {
                if (checking) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(stringResource(R.string.oobe_checking), style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(KonamikuSpacing.lg))
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                } else if (resultIsError) {
                    Text(resultMsg.ifBlank { "Unknown error" })
                } else {
                    val maxH = LocalConfiguration.current.screenHeightDp * 0.65f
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
                            Spacer(Modifier.height(KonamikuSpacing.sm))
                            HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
                            Spacer(Modifier.height(KonamikuSpacing.xs))
                            Text(
                                "${changelog.version_name} · ${changelog.date}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(KonamikuSpacing.sm))
                            changelog.commits.forEach { commit ->
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = KonamikuSpacing.sm),
                                    shape = AppTokens.shapes.control,
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                                ) {
                                    Column(modifier = Modifier.padding(KonamikuSpacing.md)) {
                                        val rawTitle = commit.title.trim('\n', ' ', '|')
                                        val rawBody = commit.body.trim('\n', ' ', '|')
                                        val title = rawTitle.ifBlank {
                                            rawBody.lineSequence().firstOrNull()?.trim().orEmpty()
                                        }
                                        val body = if (rawTitle.isNotBlank()) rawBody
                                        else rawBody.lineSequence().drop(1).joinToString("\n").trim()
                                        if (title.isNotBlank()) {
                                            Text(title, style = MaterialTheme.typography.bodyMedium)
                                        }
                                        if (body.isNotBlank()) {
                                            Text(
                                                body,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        if (resultUrl.isBlank() && currentChangelog == null) {
                            Text(stringResource(R.string.setting_update_no_update))
                        }
                    }
                }
            },
            confirmButton = {
                if (!checking && !loadingPage) {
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
                                        val finalUrl = if (latestMirrorPrefix.isNotBlank()) {
                                            "${latestMirrorPrefix.trimEnd('/')}/${url.trimStart('/')}"
                                        } else url
                                        val prev = UpdateChecker.fetchChangelog(finalUrl)
                                        if (prev != null) currentChangelog = prev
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
                                        val finalUrl = if (latestMirrorPrefix.isNotBlank()) {
                                            "${latestMirrorPrefix.trimEnd('/')}/${url.trimStart('/')}"
                                        } else url
                                        val next = UpdateChecker.fetchChangelog(finalUrl)
                                        if (next != null) currentChangelog = next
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
                                            UpdateInstaller.requestInstallPermission(context)
                                            return@launch
                                        }
                                        val mirrored = endpoints.resolveDownloadUrl(resultUrl)
                                        val direct = endpoints.directDownloadUrl(resultUrl)
                                        lastDownload = Triple(mirrored, direct, resultMsg)
                                        UpdateDownloadService.start(
                                            context = context,
                                            url = mirrored,
                                            fallbackUrl = direct,
                                            version = resultMsg
                                        )
                                    }
                                }) { Text(stringResource(R.string.setting_update_download)) }
                                TextButton(onClick = { showResultDialog = false }) {
                                    Text(stringResource(R.string.setting_update_later))
                                }
                            } else {
                                TextButton(onClick = { showResultDialog = false }) {
                                    Text(stringResource(R.string.card_add_confirm))
                                }
                            }
                        }
                    }
                }
            },
            dismissButton = {}
        )
    }

    SettingsGroup(
        items = listOf(
            {
                SettingsActionRow(
                    icon = Icons.Outlined.SystemUpdate,
                    title = stringResource(R.string.setting_update_check_now),
                    subtitle = if (checking) "..." else stringResource(R.string.setting_update_check_now_desc),
                    onClick = {
                        if (checking) return@SettingsActionRow
                        showResultDialog = true
                        checking = true
                        scope.launch {
                            val state = UpdateManager.performCheck(
                                context = context,
                                dataStore = dataStore,
                                showNotification = false,
                                force = true
                            )
                            latestMirrorPrefix = UpdateManager.resolveEndpoints(dataStore).changelogMirrorPrefix
                            if (state.errorKind != null) {
                                resultIsError = true
                                resultMsg = errorMessages[state.errorKind]
                                    ?: context.getString(R.string.setting_update_err_network)
                                resultUrl = ""
                                currentChangelog = null
                            } else if (state.hasUpdate) {
                                resultIsError = false
                                resultMsg = state.latestVersion
                                resultUrl = state.downloadUrl
                                currentChangelog = state.changelog
                            } else {
                                resultIsError = false
                                resultMsg = state.latestVersion
                                resultUrl = ""
                                currentChangelog = state.changelog
                            }
                            checking = false
                        }
                    }
                )
            },
            {
                Column {
                    SettingsActionRow(
                        icon = Icons.Outlined.Schedule,
                        title = stringResource(R.string.setting_update_interval),
                        subtitle = if (intervalExpanded) null else {
                            intervalOptions.firstOrNull { it.first == interval }?.second
                                ?: stringResource(R.string.setting_update_interval_off)
                        },
                        expanded = intervalExpanded,
                        onClick = { intervalExpanded = !intervalExpanded }
                    )
                    AnimatedVisibility(
                        visible = intervalExpanded,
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
                            intervalOptions.forEach { (value, label) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            intervalExpanded = false
                                            scope.launch {
                                                dataStore.saveUpdateInterval(value)
                                                UpdateManager.schedule(context, value)
                                            }
                                        }
                                        .padding(vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(KonamikuSpacing.md)
                                ) {
                                    RadioButton(
                                        selected = interval == value,
                                        onClick = {
                                            intervalExpanded = false
                                            scope.launch {
                                                dataStore.saveUpdateInterval(value)
                                                UpdateManager.schedule(context, value)
                                            }
                                        }
                                    )
                                    Text(label, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            },
            {
                Column {
                    SettingsActionRow(
                        icon = Icons.Outlined.Link,
                        title = stringResource(R.string.setting_update_urls),
                        subtitle = if (urlExpanded) null else if (updateMode == UpdateMode.PROXY) "GH-Proxy" else "GitHub",
                        expanded = urlExpanded,
                        onClick = { urlExpanded = !urlExpanded }
                    )
                    AnimatedVisibility(
                        visible = urlExpanded,
                        enter = expandVertically(motion.contentSize()) + fadeIn(motion.fast()),
                        exit = shrinkVertically(motion.contentSize()) + fadeOut(motion.fast())
                    ) {
                        UpdateUrlEditor(
                            updateMode = updateMode,
                            customBase = customBase,
                            githubBase = githubBase,
                            mirrorBase = mirrorBase,
                            scope = scope,
                            onDismiss = { urlExpanded = false },
                            onSave = { selected ->
                                urlExpanded = false
                                scope.launch { dataStore.saveUpdateMode(selected) }
                            }
                        )
                    }
                }
            }
        )
    )
}

@Composable
private fun UpdateUrlEditor(
    updateMode: UpdateMode,
    customBase: String,
    githubBase: String,
    mirrorBase: String,
    scope: CoroutineScope,
    onDismiss: () -> Unit,
    onSave: (UpdateMode) -> Unit
) {
    var selectedMode by remember(updateMode) { mutableStateOf(updateMode) }
    var latencyGitHub by remember { mutableStateOf(-1L) }
    var latencyProxy by remember { mutableStateOf(-1L) }
    var validGitHub by remember { mutableStateOf(false) }
    var validProxy by remember { mutableStateOf(false) }
    var testingLatency by remember { mutableStateOf(false) }
    var cooldown by remember { mutableStateOf(0) }

    LaunchedEffect(cooldown) {
        if (cooldown > 0) {
            delay(1000)
            cooldown--
        }
    }

    val gitHubUrl = githubBase.ifBlank {
        "https://raw.githubusercontent.com/Ra1nify/KonamikU/info/update.json"
    }
    val mirrorPrefix = mirrorBase.ifBlank { "https://gh-proxy.com/" }
    val proxiedUrl = "${mirrorPrefix.trimEnd('/')}/${gitHubUrl.trimStart('/')}"
    val directUrl = if (customBase.isNotBlank()) customBase else gitHubUrl
    val proxyUrl = if (customBase.isNotBlank()) customBase else proxiedUrl

    Column(
        modifier = Modifier.padding(
            start = KonamikuSpacing.lg,
            end = KonamikuSpacing.lg,
            bottom = KonamikuSpacing.md
        )
    ) {
        listOf(
            UpdateMode.GITHUB to validGitHub,
            UpdateMode.PROXY to validProxy
        ).forEach { (mode, isValid) ->
            val label = if (mode == UpdateMode.PROXY) "GH-Proxy" else "GitHub"
            val latMs = if (mode == UpdateMode.GITHUB) latencyGitHub else latencyProxy
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { selectedMode = mode }
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(selected = selectedMode == mode, onClick = { selectedMode = mode })
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                    color = if (testingLatency || latMs < 0 || isValid) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.error
                )
                if (testingLatency || latMs >= 0 || isValid) {
                    Text(
                        text = when {
                            testingLatency -> "…"
                            latMs >= 0 && isValid -> "${latMs}ms"
                            latMs >= 0 && !isValid -> "invalid"
                            else -> ""
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = when {
                            testingLatency -> MaterialTheme.colorScheme.onSurfaceVariant
                            latMs >= 0 && !isValid -> MaterialTheme.colorScheme.error
                            latMs > 5000 -> MaterialTheme.colorScheme.error
                            latMs > 200 -> MaterialTheme.colorScheme.tertiary
                            else -> MaterialTheme.colorScheme.primary
                        }
                    )
                }
            }
        }

        Spacer(Modifier.height(KonamikuSpacing.sm))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TextButton(
                onClick = {
                    testingLatency = true
                    cooldown = 5
                    scope.launch {
                        val gh = UpdateChecker.testAndValidate(directUrl)
                        val pr = UpdateChecker.testAndValidate(proxyUrl)
                        latencyGitHub = gh?.first ?: -1
                        validGitHub = gh?.second ?: false
                        latencyProxy = pr?.first ?: -1
                        validProxy = pr?.second ?: false
                        testingLatency = false
                    }
                },
                enabled = !testingLatency && cooldown == 0
            ) { Text(stringResource(R.string.setting_update_latency)) }

            Row(horizontalArrangement = Arrangement.spacedBy(KonamikuSpacing.sm)) {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.card_add_cancel)) }
                Button(onClick = { onSave(selectedMode) }, shape = AppTokens.shapes.control) {
                    Text(stringResource(R.string.card_add_confirm))
                }
            }
        }
    }
}
