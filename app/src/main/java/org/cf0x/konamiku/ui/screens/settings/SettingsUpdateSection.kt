package org.cf0x.konamiku.ui.screens.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import org.cf0x.konamiku.util.ignore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.itos.coui.dialog.CouiDialogAction
import com.itos.coui.dialog.CouiDialogActionStyle
import com.itos.coui.dialog.CouiDialogDefaults
import com.itos.coui.dialog.Dialog as CouiDialog
import com.itos.coui.dialog.LoadingDialog as CouiLoadingDialog
import com.itos.coui.shape.CouiShape
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.theme.CouiTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.cf0x.konamiku.R
import org.cf0x.konamiku.data.AppDataStore
import org.cf0x.konamiku.data.Changelog
import org.cf0x.konamiku.data.DesignSystem
import org.cf0x.konamiku.data.UpdateFailure
import org.cf0x.konamiku.data.UpdateInterval
import org.cf0x.konamiku.data.UpdateMode
import org.cf0x.konamiku.system.UpdateChecker
import org.cf0x.konamiku.system.UpdateDownloadService
import org.cf0x.konamiku.system.UpdateInstaller
import org.cf0x.konamiku.system.UpdateManager
import org.cf0x.konamiku.ui.components.DsAlertDialog
import org.cf0x.konamiku.ui.components.DsBottomSheet
import org.cf0x.konamiku.ui.components.DsButton
import org.cf0x.konamiku.ui.components.DsButtonStyle
import org.cf0x.konamiku.ui.components.DsDivider
import org.cf0x.konamiku.ui.components.DsGroup
import org.cf0x.konamiku.ui.components.DsItem
import org.cf0x.konamiku.ui.components.DsItemPosition
import org.cf0x.konamiku.ui.components.DsProgressIndicator
import org.cf0x.konamiku.ui.components.DsRadioButton
import org.cf0x.konamiku.ui.components.DsText
import org.cf0x.konamiku.ui.components.DsTextKind
import org.cf0x.konamiku.ui.components.LocalDsItemPosition
import org.cf0x.konamiku.ui.components.dsClickable
import org.cf0x.konamiku.ui.components.rememberCouiDialogMaterialAndBackdrop
import org.cf0x.konamiku.ui.theme.AppTokens
import org.cf0x.konamiku.ui.theme.DsIcons
import org.cf0x.konamiku.ui.theme.KonamikuSpacing
import org.cf0x.konamiku.ui.theme.LocalDesignSystem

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

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SettingsUpdateGroup(
    dataStore: AppDataStore,
    context: Context,
    scope: CoroutineScope,
    title: String? = null
) {
    val motion = AppTokens.motion
    var showResultDialog by remember { mutableStateOf(false) }
    var resultMsg by remember { mutableStateOf("") }
    var resultUrl by remember { mutableStateOf("") }
    var resultIsError by remember { mutableStateOf(false) }
    var checking by remember { mutableStateOf(false) }

    val errorMessages = updateErrorMessages()
    val unknownError = stringResource(R.string.update_unknown_error)
    val downloadState by UpdateDownloadService.state.collectAsState()
    var pendingSavePath by remember { mutableStateOf<String?>(null) }
    val saveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/vnd.android.package-archive")
    ) { uri ->
        val source = pendingSavePath
        pendingSavePath = null
        if (uri == null || source == null) return@rememberLauncherForActivityResult
        scope.launch {
            val ok = UpdateInstaller.saveToUri(context, source, uri)
            withContext(Dispatchers.Main) {
                Toast.makeText(
                    context,
                    context.getString(if (ok) R.string.update_saved else R.string.update_save_failed),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }
    fun saveCurrentApkViaSaf() {
        val path = downloadState.apkPath ?: return
        pendingSavePath = path
        val version = downloadState.version?.takeIf { it.isNotBlank() } ?: resultMsg
        saveLauncher.launch(UpdateInstaller.suggestedFileName(version))
    }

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

    DsAlertDialog(
        visible = downloadState.phase == UpdateDownloadService.Phase.DOWNLOADING,
        onDismissRequest = {},
        title = stringResource(R.string.update_title),
        confirmText = stringResource(R.string.update_cancel),
        onConfirm = { UpdateDownloadService.cancel(context) }
    ) {
        DsText(
            text = stringResource(R.string.update_downloading, downloadState.percent),
            kind = DsTextKind.Body
        )
        Spacer(Modifier.height(KonamikuSpacing.md))
        if (LocalDesignSystem.current == DesignSystem.COUI) {
            DsProgressIndicator(
                progress = downloadState.percent / 100f,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        } else {
            LinearWavyProgressIndicator(
                progress = { downloadState.percent / 100f },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
    DsAlertDialog(
        visible = downloadState.phase == UpdateDownloadService.Phase.INSTALLING,
        onDismissRequest = {},
        title = stringResource(R.string.update_title),
        message = downloadState.message ?: stringResource(
            if (downloadState.installingViaRoot) R.string.update_installing_root
            else R.string.update_installing
        ),
        confirmText = stringResource(
            if (downloadState.installingViaRoot) R.string.update_installing_root
            else R.string.update_installing
        ),
        confirmEnabled = false,
        onConfirm = {}
    )

    val readyMessage = when {
        downloadState.kind == UpdateDownloadService.FailureKind.PERMISSION ->
            downloadState.message ?: stringResource(R.string.update_err_permission)
        !downloadState.version.isNullOrBlank() ->
            stringResource(R.string.update_ready_msg, downloadState.version.orEmpty())
        else -> stringResource(R.string.update_ready_msg_generic)
    }
    DsAlertDialog(
        visible = downloadState.phase == UpdateDownloadService.Phase.READY,
        onDismissRequest = { UpdateDownloadService.dismiss(context) },
        title = stringResource(
            if (downloadState.kind == UpdateDownloadService.FailureKind.PERMISSION)
                R.string.update_permission_title
            else R.string.update_ready_title
        ),
        message = readyMessage,
        confirmText = stringResource(R.string.update_install),
        onConfirm = { UpdateDownloadService.installNormal(context) },
        dismissText = stringResource(R.string.setting_update_later),
        onDismiss = { UpdateDownloadService.dismiss(context) }
    ) {
        if (downloadState.rootAvailable) {
            DsButton(
                text = stringResource(R.string.update_install_root),
                style = DsButtonStyle.Secondary,
                modifier = Modifier.fillMaxWidth(),
                onClick = { UpdateDownloadService.installRoot(context) }
            )
        }
        DsButton(
            text = stringResource(R.string.update_save_saf),
            style = DsButtonStyle.Secondary,
            modifier = Modifier.fillMaxWidth(),
            onClick = { saveCurrentApkViaSaf() }
        )
    }

    val hasDownloadedApk = !downloadState.apkPath.isNullOrBlank()
    DsAlertDialog(
        visible = downloadState.phase == UpdateDownloadService.Phase.FAILED,
        onDismissRequest = { UpdateDownloadService.dismiss(context) },
        title = stringResource(R.string.update_install_failed),
        message = downloadState.message ?: stringResource(R.string.update_install_failed_desc),
        confirmText = stringResource(
            if (hasDownloadedApk) R.string.update_retry_install else R.string.update_retry
        ),
        confirmEnabled = hasDownloadedApk || !downloadState.sourceUrl.isNullOrBlank(),
        onConfirm = {
            if (hasDownloadedApk) {
                UpdateDownloadService.installNormal(context)
            } else {
                val retryUrl = downloadState.sourceUrl ?: return@DsAlertDialog
                UpdateDownloadService.start(
                    context = context,
                    url = retryUrl,
                    fallbackUrl = downloadState.fallbackUrl.orEmpty(),
                    version = downloadState.version.orEmpty()
                )
            }
        },
        dismissText = stringResource(R.string.update_dismiss),
        onDismiss = { UpdateDownloadService.dismiss(context) }
    ) {
        if (hasDownloadedApk) {
            if (downloadState.rootAvailable &&
                downloadState.kind != UpdateDownloadService.FailureKind.ROOT_INSTALL) {
                DsButton(
                    text = stringResource(R.string.update_install_root),
                    style = DsButtonStyle.Secondary,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { UpdateDownloadService.installRoot(context) }
                )
            }
            DsButton(
                text = stringResource(R.string.update_save_saf),
                style = DsButtonStyle.Secondary,
                modifier = Modifier.fillMaxWidth(),
                onClick = { saveCurrentApkViaSaf() }
            )
        }
        val url = downloadState.sourceUrl
        if (!url.isNullOrBlank()) {
            DsButton(
                text = stringResource(R.string.update_open_browser),
                style = DsButtonStyle.Text,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    UpdateDownloadService.dismiss(context)
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }.ignore()
                }
            )
        }
    }

    var currentChangelog by remember { mutableStateOf<Changelog?>(null) }
    var loadingPage by remember { mutableStateOf(false) }
    var latestMirrorPrefix by remember { mutableStateOf("") }

    // Shared by the COUI and Material You result dialogs.
    fun loadChangelogPage(url: String) {
        loadingPage = true
        scope.launch {
            val finalUrl = if (latestMirrorPrefix.isNotBlank()) {
                "${latestMirrorPrefix.trimEnd('/')}/${url.trimStart('/')}"
            } else url
            UpdateChecker.fetchChangelog(finalUrl)?.let { currentChangelog = it }
            loadingPage = false
        }
    }

    fun startUpdateDownload() {
        showResultDialog = false
        scope.launch {
            val endpoints = UpdateManager.resolveEndpoints(dataStore)
            val mirrored = endpoints.resolveDownloadUrl(resultUrl)
            val direct = endpoints.directDownloadUrl(resultUrl)
            UpdateDownloadService.start(
                context = context,
                url = mirrored,
                fallbackUrl = direct,
                version = resultMsg
            )
        }
    }

    if (LocalDesignSystem.current == DesignSystem.COUI) {
        val (dialogMaterial, windowBackdrop) = rememberCouiDialogMaterialAndBackdrop()
        CouiLoadingDialog(
            visible = showResultDialog && checking,
            message = stringResource(R.string.oobe_checking),
            onDismissRequest = null,
            material = dialogMaterial,
            backdrop = windowBackdrop
        )

        if (showResultDialog && !checking) {
            val dialogTitle = when {
                resultIsError -> stringResource(R.string.oobe_check_failed)
                resultUrl.isNotBlank() -> stringResource(R.string.setting_update_new_title)
                else -> stringResource(R.string.setting_update_no_update)
            }
            val dialogMessage = when {
                resultIsError -> resultMsg.ifBlank { unknownError }
                resultUrl.isNotBlank() -> stringResource(R.string.setting_update_new_msg, resultMsg)
                currentChangelog == null -> stringResource(R.string.setting_update_no_update)
                else -> null
            }
            val changelog = currentChangelog
            val pagerRow = listOfNotNull(
                changelog?.previous_changelog?.let { prevUrl ->
                    CouiDialogAction(
                        text = stringResource(R.string.oobe_previous),
                        enabled = !loadingPage,
                        onClick = { loadChangelogPage(prevUrl) }
                    )
                },
                changelog?.next_changelog?.let { nextUrl ->
                    CouiDialogAction(
                        text = stringResource(R.string.oobe_next),
                        enabled = !loadingPage,
                        onClick = { loadChangelogPage(nextUrl) }
                    )
                }
            )
            val mainActionRow = if (resultUrl.isNotBlank()) {
                listOf(
                    CouiDialogAction(
                        text = stringResource(R.string.setting_update_later),
                        enabled = !loadingPage,
                        onClick = { showResultDialog = false }
                    ),
                    CouiDialogAction(
                        text = stringResource(R.string.setting_update_download),
                        enabled = !loadingPage,
                        style = CouiDialogActionStyle.Primary,
                        onClick = { startUpdateDownload() }
                    )
                )
            } else {
                listOf(
                    CouiDialogAction(
                        text = stringResource(R.string.card_add_confirm),
                        enabled = !loadingPage,
                        style = CouiDialogActionStyle.Primary,
                        onClick = { showResultDialog = false }
                    )
                )
            }
            val actionRows = buildList {
                if (pagerRow.isNotEmpty()) add(pagerRow)
                add(mainActionRow)
            }

            CouiDialog(
                onDismissRequest = { if (!loadingPage) showResultDialog = false },
                actionRows = actionRows,
                title = dialogTitle,
                message = dialogMessage,
                material = dialogMaterial,
                backdrop = windowBackdrop
            ) {
                if (!resultIsError && changelog != null) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = CouiDialogDefaults.contentPadding)
                            .padding(bottom = KonamikuSpacing.sm),
                        verticalArrangement = Arrangement.spacedBy(KonamikuSpacing.sm)
                    ) {
                        CouiText(
                            text = "${changelog.version_name} · ${changelog.date}",
                            kind = CouiTextKind.GroupTitle,
                            color = CouiTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Start
                        )
                        changelog.commits.forEach { commit ->
                            val rawTitle = commit.title.trim('\n', ' ', '|')
                            val rawBody = commit.body.trim('\n', ' ', '|')
                            val commitTitle = rawTitle.ifBlank {
                                rawBody.lineSequence().firstOrNull()?.trim().orEmpty()
                            }
                            val commitBody = if (rawTitle.isNotBlank()) rawBody
                            else rawBody.lineSequence().drop(1).joinToString("\n").trim()
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        CouiTheme.colorScheme.onSurface.copy(alpha = 0.05f),
                                        CouiShape(14.dp)
                                    )
                                    .padding(KonamikuSpacing.md),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                if (commitTitle.isNotBlank()) {
                                    CouiText(
                                        text = commitTitle,
                                        kind = CouiTextKind.ItemValue,
                                        color = CouiTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Start
                                    )
                                }
                                if (commitBody.isNotBlank()) {
                                    CouiText(
                                        text = commitBody,
                                        kind = CouiTextKind.ItemSummary,
                                        color = CouiTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Start
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    } else if (showResultDialog && checking) {
        AlertDialog(
            onDismissRequest = {},
            shape = MaterialTheme.shapes.extraLarge,
            title = { Text(stringResource(R.string.oobe_checking)) },
            text = {
                LinearWavyProgressIndicator(modifier = Modifier.fillMaxWidth())
            },
            confirmButton = {},
            dismissButton = {}
        )
    } else if (showResultDialog) {
        val dialogTitle = when {
            resultIsError -> stringResource(R.string.oobe_check_failed)
            resultUrl.isNotBlank() -> stringResource(R.string.setting_update_new_title)
            else -> stringResource(R.string.setting_update_no_update)
        }
        val dialogMessage = when {
            resultIsError -> resultMsg.ifBlank { unknownError }
            resultUrl.isNotBlank() -> stringResource(R.string.setting_update_new_msg, resultMsg)
            currentChangelog == null -> stringResource(R.string.setting_update_no_update)
            else -> null
        }
        val changelog = currentChangelog
        DsAlertDialog(
            visible = true,
            onDismissRequest = { if (!loadingPage) showResultDialog = false },
            title = dialogTitle,
            message = dialogMessage,
            confirmText = stringResource(
                if (resultUrl.isNotBlank()) R.string.setting_update_download
                else R.string.card_add_confirm
            ),
            confirmEnabled = !loadingPage,
            onConfirm = {
                if (resultUrl.isNotBlank()) startUpdateDownload()
                else showResultDialog = false
            },
            dismissText = if (resultUrl.isNotBlank()) {
                stringResource(R.string.setting_update_later)
            } else {
                null
            },
            onDismiss = { showResultDialog = false }
        ) {
            if (!resultIsError && changelog != null) {
                val maxH = LocalConfiguration.current.screenHeightDp * 0.45f
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = maxH.dp)
                        .verticalScroll(rememberScrollState())
                ) {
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
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Column(modifier = Modifier.padding(KonamikuSpacing.md)) {
                                val rawTitle = commit.title.trim('\n', ' ', '|')
                                val rawBody = commit.body.trim('\n', ' ', '|')
                                val commitTitle = rawTitle.ifBlank {
                                    rawBody.lineSequence().firstOrNull()?.trim().orEmpty()
                                }
                                val body = if (rawTitle.isNotBlank()) rawBody
                                else rawBody.lineSequence().drop(1).joinToString("\n").trim()
                                if (commitTitle.isNotBlank()) {
                                    Text(commitTitle, style = MaterialTheme.typography.bodyMedium)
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
                if (changelog.previous_changelog != null || changelog.next_changelog != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(KonamikuSpacing.sm)
                    ) {
                        DsButton(
                            text = stringResource(R.string.oobe_previous),
                            enabled = changelog.previous_changelog != null && !loadingPage,
                            style = DsButtonStyle.Text,
                            onClick = { changelog.previous_changelog?.let { loadChangelogPage(it) } }
                        )
                        DsButton(
                            text = stringResource(R.string.oobe_next),
                            enabled = changelog.next_changelog != null && !loadingPage,
                            style = DsButtonStyle.Text,
                            onClick = { changelog.next_changelog?.let { loadChangelogPage(it) } }
                        )
                    }
                }
            }
        }
    }

    SettingsGroup(
        title = title,
        items = listOf(
            {
                SettingsActionRow(
                    icon = DsIcons.update(),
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
                if (LocalDesignSystem.current == DesignSystem.COUI) {
                    val selectedIndex = intervalOptions.indexOfFirst { it.first == interval }.coerceAtLeast(0)
                    SettingsDropdownRow(
                        icon = DsIcons.schedule(),
                        title = stringResource(R.string.setting_update_interval),
                        options = intervalOptions.map { it.second },
                        selectedIndex = selectedIndex,
                        onSelect = { idx ->
                            val value = intervalOptions.getOrNull(idx)?.first ?: return@SettingsDropdownRow
                            scope.launch {
                                dataStore.saveUpdateInterval(value)
                                UpdateManager.schedule(context, value)
                            }
                        }
                    )
                } else {
                    Column {
                        SettingsActionRow(
                            icon = DsIcons.schedule(),
                            title = stringResource(R.string.setting_update_interval),
                            subtitle = intervalOptions.firstOrNull { it.first == interval }?.second
                                ?: stringResource(R.string.setting_update_interval_off),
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
                                            .dsClickable(shape = RoundedCornerShape(10.dp)) {
                                                intervalExpanded = false
                                                scope.launch {
                                                    dataStore.saveUpdateInterval(value)
                                                    UpdateManager.schedule(context, value)
                                                }
                                            }
                                            .padding(vertical = 6.dp, horizontal = KonamikuSpacing.xs),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(KonamikuSpacing.md)
                                    ) {
                                        DsRadioButton(
                                            selected = interval == value
                                        )
                                        Text(label, style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            {
                if (LocalDesignSystem.current == DesignSystem.COUI) {
                    SettingsActionRow(
                        icon = DsIcons.link(),
                        title = stringResource(R.string.setting_update_urls),
                        subtitle = if (updateMode == UpdateMode.PROXY) "GH-Proxy" else "GitHub",
                        expanded = null,
                        onClick = { urlExpanded = true }
                    )
                    CouiUpdateUrlSheet(
                        visible = urlExpanded,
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
                } else {
                    Column {
                        SettingsActionRow(
                            icon = DsIcons.link(),
                            title = stringResource(R.string.setting_update_urls),
                            subtitle = if (updateMode == UpdateMode.PROXY) "GH-Proxy" else "GitHub",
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
                    .dsClickable(shape = RoundedCornerShape(10.dp)) { selectedMode = mode }
                    .padding(vertical = 6.dp, horizontal = KonamikuSpacing.xs),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DsRadioButton(selected = selectedMode == mode)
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
            DsButton(
                text = stringResource(R.string.setting_update_latency),
                style = DsButtonStyle.Text,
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
            )

            Row(horizontalArrangement = Arrangement.spacedBy(KonamikuSpacing.sm)) {
                DsButton(
                    text = stringResource(R.string.card_add_cancel),
                    onClick = onDismiss,
                    style = DsButtonStyle.Text
                )
                DsButton(
                    text = stringResource(R.string.card_add_confirm),
                    onClick = { onSave(selectedMode) },
                    style = DsButtonStyle.Primary
                )
            }
        }
    }
}

@Composable
private fun CouiUpdateUrlSheet(
    visible: Boolean,
    updateMode: UpdateMode,
    customBase: String,
    githubBase: String,
    mirrorBase: String,
    scope: CoroutineScope,
    onDismiss: () -> Unit,
    onSave: (UpdateMode) -> Unit
) {
    var selectedMode by remember(visible, updateMode) { mutableStateOf(updateMode) }
    var latencyGitHub by remember(visible) { mutableStateOf(-1L) }
    var latencyProxy by remember(visible) { mutableStateOf(-1L) }
    var validGitHub by remember(visible) { mutableStateOf(false) }
    var validProxy by remember(visible) { mutableStateOf(false) }
    var testingLatency by remember(visible) { mutableStateOf(false) }
    var cooldown by remember(visible) { mutableStateOf(0) }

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

    DsBottomSheet(
        visible = visible,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.setting_update_urls),
        confirmText = stringResource(R.string.card_add_confirm),
        onConfirm = { onSave(selectedMode) },
        dismissText = stringResource(R.string.card_add_cancel)
    ) {
        DsGroup {
            listOf(
                UpdateMode.GITHUB to validGitHub,
                UpdateMode.PROXY to validProxy
            ).forEachIndexed { idx, (mode, isValid) ->
                if (idx > 0) DsDivider()
                val label = if (mode == UpdateMode.PROXY) "GH-Proxy" else "GitHub"
                val latMs = if (mode == UpdateMode.GITHUB) latencyGitHub else latencyProxy
                val latencyText = when {
                    testingLatency -> "…"
                    latMs >= 0 && isValid -> "${latMs}ms"
                    latMs >= 0 && !isValid -> "invalid"
                    else -> null
                }
                val pos = if (idx == 0) DsItemPosition.First else DsItemPosition.Middle
                CompositionLocalProvider(LocalDsItemPosition provides pos) {
                    DsItem(
                        title = label,
                        summary = latencyText,
                        trailing = { DsRadioButton(selected = selectedMode == mode) },
                        onClick = { selectedMode = mode }
                    )
                }
            }
            DsDivider()
            CompositionLocalProvider(LocalDsItemPosition provides DsItemPosition.Last) {
                DsItem(
                    title = stringResource(R.string.setting_update_latency),
                    icon = {
                        Icon(
                            imageVector = DsIcons.refresh(),
                            contentDescription = null,
                            tint = CouiTheme.colorScheme.accent
                        )
                    },
                    enabled = !testingLatency && cooldown == 0,
                    showArrow = true,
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
                    }
                )
            }
        }
    }
}
