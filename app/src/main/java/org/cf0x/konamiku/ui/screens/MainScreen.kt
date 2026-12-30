package org.cf0x.konamiku.ui.screens

import android.Manifest
import android.app.Activity
import android.content.ComponentName
import android.content.pm.PackageManager
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.nfc.cardemulation.NfcFCardEmulation
import android.os.Build
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButtonMenu
import androidx.compose.material3.FloatingActionButtonMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleFloatingActionButton
import androidx.compose.material3.ToggleFloatingActionButtonDefaults.animateIcon
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.zIndex
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.cf0x.konamiku.MainActivity
import org.cf0x.konamiku.R
import org.cf0x.konamiku.data.AppDataStore
import org.cf0x.konamiku.data.CardEmuConfig
import org.cf0x.konamiku.data.CardListRefreshEvent
import org.cf0x.konamiku.data.DEFAULT_ACTIVATE_ICON
import org.cf0x.konamiku.data.DesignSystem
import org.cf0x.konamiku.data.IdmHeadOverride
import org.cf0x.konamiku.data.IssuerDfc
import org.cf0x.konamiku.data.JsonManager
import org.cf0x.konamiku.data.NfcCard
import org.cf0x.konamiku.data.ResponseFormat
import org.cf0x.konamiku.data.SUPPORTED_ACTIVATE_ICONS
import org.cf0x.konamiku.data.normalizeSpad0Hex
import org.cf0x.konamiku.data.reorderCardsByIds
import org.cf0x.konamiku.nfc.EmuCard
import org.cf0x.konamiku.nfc.FelicaListenOnly
import org.cf0x.konamiku.nfc.FelicaTagReader
import org.cf0x.konamiku.nfc.registerSystemCodeWithFallback
import org.cf0x.konamiku.nfc.resolveActiveIdm
import org.cf0x.konamiku.notification.LiveUpdateManager
import org.cf0x.konamiku.system.CardShortcutManager
import com.itos.coui.effect.SpotlightPreset
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.shape.CouiShape
import com.itos.coui.theme.CouiTheme
import org.cf0x.konamiku.ui.components.DsBottomSheet
import org.cf0x.konamiku.ui.components.DsDivider
import org.cf0x.konamiku.ui.components.dsClickable
import org.cf0x.konamiku.ui.components.dsVerticalScroll
import org.cf0x.konamiku.ui.components.DsDropdownButton
import org.cf0x.konamiku.ui.components.LocalOuterBottomPadding
import org.cf0x.konamiku.ui.components.DsFloatingActionButton
import org.cf0x.konamiku.ui.components.DsGroup
import org.cf0x.konamiku.ui.components.DsHexKeyboardOptions
import org.cf0x.konamiku.ui.components.DsInputDialog
import org.cf0x.konamiku.ui.components.DsItem
import org.cf0x.konamiku.ui.components.DsItemPosition
import org.cf0x.konamiku.ui.components.DsLoadingIndicator
import org.cf0x.konamiku.ui.components.DsProgressIndicator
import org.cf0x.konamiku.ui.components.DsScaffold
import org.cf0x.konamiku.ui.components.DsSearchBar
import org.cf0x.konamiku.ui.components.DsSwitch
import org.cf0x.konamiku.ui.components.DsText
import org.cf0x.konamiku.ui.components.DsTextKind
import org.cf0x.konamiku.ui.components.DsTopAppBar
import org.cf0x.konamiku.ui.components.LocalDsItemPosition
import org.cf0x.konamiku.ui.components.NfcCardItem
import org.cf0x.konamiku.ui.components.StatusIndicatorBar
import org.cf0x.konamiku.ui.components.rememberFilteringInputTransformation
import org.cf0x.konamiku.ui.components.rememberSyncedTextFieldState
import org.cf0x.konamiku.ui.theme.AppTokens
import org.cf0x.konamiku.ui.theme.DsIcons
import org.cf0x.konamiku.ui.theme.KonamikuSpacing
import org.cf0x.konamiku.ui.theme.LocalDesignSystem
import org.cf0x.konamiku.ui.theme.MonospaceNumericStyle
import org.cf0x.konamiku.ui.viewmodels.StatusViewModel
import org.cf0x.konamiku.xposed.XposedActivationState
import org.cf0x.konamiku.xposed.XposedState
import java.util.UUID
import org.cf0x.konamiku.util.KonamikuLog as Log

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MainScreen(
    dataStore: AppDataStore,
    statusViewModel: StatusViewModel,
    addCardTrigger: Int = 0,
    searchToggleTrigger: Int = 0,
    onAddCardConsumed: () -> Unit = {},
    onSearchToggleConsumed: () -> Unit = {},
    showFloatingFab: Boolean = true
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val jsonManager = remember { JsonManager(context) }
    val snackbarState = remember { SnackbarHostState() }

    var cards by remember { mutableStateOf<List<NfcCard>>(emptyList()) }
    var expandedId by remember { mutableStateOf<String?>(null) }
    var showDialog by remember { mutableStateOf(false) }
    var editingCard by remember { mutableStateOf<NfcCard?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var showSearchBar by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var fabExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(addCardTrigger) {
        if (addCardTrigger > 0) {
            showDialog = true
            onAddCardConsumed()
        }
    }
    LaunchedEffect(searchToggleTrigger) {
        if (searchToggleTrigger > 0) {
            if (showSearchBar) {
                searchQuery = ""
                showSearchBar = false
            } else {
                showSearchBar = true
            }
            onSearchToggleConsumed()
        }
    }
    BackHandler(enabled = showSearchBar) {
        searchQuery = ""
        showSearchBar = false
    }

    val activeCardId by dataStore.activeCardId.collectAsState(initial = null)
    val recentCardIds by dataStore.recentCardIds.collectAsState(initial = emptyList())
    val devModeOverride012eAvailable by dataStore.devModeOverride012eAvailable.collectAsState(initial = false)
    val allStatus by statusViewModel.status.collectAsState()

    val xposedState by XposedState.activationStateFlow.collectAsState()
    val stock012eSupported = allStatus?.nfc?.hiddenApi?.let {
        it.systemCodeValid == true && it.nfcid2Valid == true
    } == true
    val idmHeadUnlocked = (xposedState == XposedActivationState.ACTIVE) || stock012eSupported || devModeOverride012eAvailable

    val nfcAdapter = remember { NfcAdapter.getDefaultAdapter(context) }
    val serviceComponent = remember { ComponentName(context, EmuCard::class.java) }

    fun freshEmulation() = nfcAdapter?.let {
        runCatching { NfcFCardEmulation.getInstance(it) }.getOrNull()
    }

    val notifPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {}

    // Ask once per install; re-asking on every activation only annoys after denial.
    fun requestNotifPermissionOnce() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        if (context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        ) return
        val prefs = context.getSharedPreferences("konamiku_ui", android.content.Context.MODE_PRIVATE)
        if (prefs.getBoolean("notif_prompted", false)) return
        prefs.edit().putBoolean("notif_prompted", true).apply()
        notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    val refreshVersion by CardListRefreshEvent.collectAsState()

    LaunchedEffect(Unit) {
        requestNotifPermissionOnce()
        LiveUpdateManager.createChannel(context)
        cards = withContext(Dispatchers.IO) { jsonManager.loadCards() }
        isLoading = false
    }

    LaunchedEffect(refreshVersion) {
        if (refreshVersion > 0L && !isLoading) {
            cards = withContext(Dispatchers.IO) { jsonManager.loadCards() }
        }
    }

    LaunchedEffect(activeCardId, cards, isLoading) {
        if (isLoading || activeCardId == null) return@LaunchedEffect
        val card = cards.find { it.id == activeCardId } ?: return@LaunchedEffect
        LiveUpdateManager.postActive(context, card.name, card.resolvedConfig())
    }

    LaunchedEffect(cards, recentCardIds, isLoading) {
        if (isLoading) return@LaunchedEffect
        val validIds = cards.mapTo(HashSet(cards.size)) { it.id }
        val effectiveRecent = if (recentCardIds.any { it !in validIds }) {
            dataStore.pruneRecentCardIds(validIds)
        } else {
            recentCardIds
        }
        CardShortcutManager.sync(context, cards, effectiveRecent)
    }

    fun activateCard(card: NfcCard) {
        scope.launch {
            requestNotifPermissionOnce()

            val config = card.resolvedConfig()
            if (!idmHeadUnlocked && !config.is02feOverride) {
                Toast.makeText(
                    context,
                    context.getString(R.string.toast_mode_locked),
                    Toast.LENGTH_SHORT
                ).show()
                return@launch
            }
            val activeIdm = resolveActiveIdm(card.idm, config)
            Log.i("KonamikU", "Activating card: ${card.name} [IDm: ${Log.redactIdm(activeIdm)}] (config: idmHead=${config.idmHeadOverride}, format=${config.responseFormat}, dfc=${config.issuerDfc}, spad0=${Log.redactSpad0(config.spad0Hex)})")
            val activity = context as? ComponentActivity
            if (activity == null) {
                dataStore.saveActiveCardId(card.id)
                LiveUpdateManager.postActive(context, card.name, config)
                return@launch
            }
            suspend fun registerOnce(): Boolean = try {
                val emulation = freshEmulation()
                Log.i("KonamikU", "registerOnce: emulation=$emulation")
                if (emulation == null) return false

                emulation.disableService(activity)
                var idmOk = emulation.setNfcid2ForService(serviceComponent, activeIdm)
                var sysOk = registerSystemCodeWithFallback(emulation, serviceComponent)
                if (!idmOk || !sysOk) {
                    delay(300)
                    idmOk = emulation.setNfcid2ForService(serviceComponent, activeIdm)
                    sysOk = registerSystemCodeWithFallback(emulation, serviceComponent)
                }

                val enableOk = emulation.enableService(activity, serviceComponent)
                Log.i("KonamikU", "registerOnce result: idmOk=$idmOk sysOk=$sysOk enableOk=$enableOk")
                idmOk && sysOk && enableOk
            } catch (e: Exception) {
                Log.e("KonamikU", "registerOnce failed: ${e.javaClass.simpleName}: ${e.message}")
                false
            }

            var registered = registerOnce()
            if (!registered) {
                org.cf0x.konamiku.util.NfcRestart.clearNfcFCache()
                delay(300)
                registered = registerOnce()
            }
            if (!registered) {
                Log.e("KonamikU", "NFC registration failed; card not marked active")
                snackbarState.showSnackbar(
                    "${context.getString(R.string.status_hcef)}: ${context.getString(R.string.status_unavailable)}"
                )
                return@launch
            }
            dataStore.saveActiveCardId(card.id)
            dataStore.recordRecentCardId(card.id)
            EmuCard.invalidateCard()
            Log.i("KonamikU-Event", "KM_EVENT:CARD_ACTIVATED head=${config.idmHeadOverride} format=${config.responseFormat}")
            LiveUpdateManager.postActive(context, card.name, config)
        }
    }

    fun deactivateCard() {
        scope.launch {
            try {
                val activity = context as? Activity ?: return@launch
                freshEmulation()?.disableService(activity)
            } catch (_: Exception) {
            }
            dataStore.saveActiveCardId(null)
            EmuCard.invalidateCard()
            LiveUpdateManager.cancel(context)
            Log.i("KonamikU-Event", "KM_EVENT:CARD_DEACTIVATED")
        }
    }

    val mainActivity = context as? MainActivity
    val autoActivateRequest by (mainActivity?.autoActivateRequest?.collectAsState()
        ?: remember { mutableStateOf(null) })
    LaunchedEffect(autoActivateRequest, cards, isLoading) {
        val request = autoActivateRequest ?: return@LaunchedEffect
        if (isLoading) return@LaunchedEffect
        val (targetId, nonce) = request
        mainActivity?.consumeAutoActivateRequest(nonce)
        val card = cards.find { it.id == targetId } ?: return@LaunchedEffect
        activateCard(card)
    }

    val isCoui = LocalDesignSystem.current == DesignSystem.COUI
    val outerBottomPadding = LocalOuterBottomPadding.current
    val blockOnLabel = stringResource(R.string.card_spec_block_on)
    val passthroughLabel = stringResource(R.string.card_spec_passthrough)
    val dfcDefaultLabel = stringResource(R.string.card_spec_dfc_default)
    val spad0BlankLabel = stringResource(R.string.card_spec_spad0_blank)
    val normalizedQuery = searchQuery.trim()
    val filteredCards = remember(cards, normalizedQuery, blockOnLabel, passthroughLabel, dfcDefaultLabel, spad0BlankLabel) {
        if (normalizedQuery.isEmpty()) {
            cards
        } else {
            val compactQuery = normalizedQuery.replace(" ", "").replace(":", "")
            cards.filter { card ->
                val cfg = card.resolvedConfig()
                val headLabel = if (cfg.is02feOverride) "02FE" else "012E"
                val cmdLabel = if (cfg.isFelicaResponse) blockOnLabel else passthroughLabel
                val dfcLabel = if (cfg.issuerDfc == IssuerDfc.NONE) dfcDefaultLabel else cfg.issuerDfc.name
                val spadLabel = if (cfg.spad0Hex.isNullOrEmpty()) spad0BlankLabel else "SPAD0"
                card.name.contains(normalizedQuery, ignoreCase = true) ||
                    card.idm.contains(normalizedQuery, ignoreCase = true) ||
                    (compactQuery.isNotEmpty() && card.idm.replace(" ", "").replace(":", "").contains(compactQuery, ignoreCase = true)) ||
                    headLabel.contains(normalizedQuery, ignoreCase = true) ||
                    cmdLabel.contains(normalizedQuery, ignoreCase = true) ||
                    dfcLabel.contains(normalizedQuery, ignoreCase = true) ||
                    cfg.issuerDfc.hexCode.contains(normalizedQuery, ignoreCase = true) ||
                    spadLabel.contains(normalizedQuery, ignoreCase = true)
            }
        }
    }

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    DsScaffold(
        modifier = if (!isCoui) Modifier.nestedScroll(scrollBehavior.nestedScrollConnection) else Modifier,
        contentWindowInsets = WindowInsets(0),
        snackbarHost = { SnackbarHost(snackbarState) },
        topBar = {
            DsTopAppBar(
                title = stringResource(R.string.app_name),
                scrollBehavior = if (!isCoui) scrollBehavior else null
            )
        },
        floatingActionButton = if (showFloatingFab) {
            {
                if (!isCoui) {
                    FloatingActionButtonMenu(
                        modifier = Modifier.padding(bottom = outerBottomPadding),
                        expanded = fabExpanded,
                        button = {
                            ToggleFloatingActionButton(
                                checked = fabExpanded,
                                onCheckedChange = { fabExpanded = it }
                            ) {
                                val icon = if (checkedProgress > 0.5f) DsIcons.close() else DsIcons.add()
                                Icon(
                                    imageVector = icon,
                                    contentDescription = stringResource(
                                        if (fabExpanded) R.string.card_add_cancel else R.string.card_add_title
                                    ),
                                    modifier = Modifier.animateIcon({ checkedProgress })
                                )
                            }
                        }
                    ) {
                        FloatingActionButtonMenuItem(
                            onClick = {
                                fabExpanded = false
                                if (showSearchBar) {
                                    searchQuery = ""
                                    showSearchBar = false
                                } else {
                                    showSearchBar = true
                                }
                            },
                            icon = { Icon(DsIcons.search(), contentDescription = null) },
                            text = { Text(stringResource(R.string.card_search_title)) }
                        )
                        FloatingActionButtonMenuItem(
                            onClick = {
                                fabExpanded = false
                                showDialog = true
                            },
                            icon = { Icon(DsIcons.add(), contentDescription = null) },
                            text = { Text(stringResource(R.string.card_add_title)) }
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.padding(bottom = outerBottomPadding),
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(KonamikuSpacing.sm)
                    ) {
                        AnimatedVisibility(
                            visible = fabExpanded,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically()
                        ) {
                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(KonamikuSpacing.sm)
                            ) {
                                FabSecondaryAction(
                                    label = stringResource(R.string.card_search_title),
                                    icon = DsIcons.search(),
                                    onClick = {
                                        fabExpanded = false
                                        if (showSearchBar) {
                                            searchQuery = ""
                                            showSearchBar = false
                                        } else {
                                            showSearchBar = true
                                        }
                                    }
                                )
                                FabSecondaryAction(
                                    label = stringResource(R.string.card_add_title),
                                    icon = DsIcons.add(),
                                    onClick = {
                                        fabExpanded = false
                                        showDialog = true
                                    }
                                )
                            }
                        }
                        DsFloatingActionButton(onClick = { fabExpanded = !fabExpanded }) {
                            Icon(
                                imageVector = if (fabExpanded) DsIcons.close() else DsIcons.add(),
                                contentDescription = stringResource(
                                    if (fabExpanded) R.string.card_add_cancel else R.string.card_add_title
                                )
                            )
                        }
                    }
                }
            }
        } else null
    ) { innerPadding ->
        val bottomInset = maxOf(innerPadding.calculateBottomPadding(), outerBottomPadding)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding())
        ) {
            StatusIndicatorBar(viewModel = statusViewModel)

            AnimatedVisibility(
                visible = showSearchBar,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                DsSearchBar(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = stringResource(R.string.card_search_hint),
                    cancelText = stringResource(R.string.card_add_cancel),
                    onClose = {
                        searchQuery = ""
                        showSearchBar = false
                    },
                    modifier = Modifier.padding(
                        horizontal = if (isCoui) CouiPageDefaults.horizontalMargin else KonamikuSpacing.lg,
                        vertical = KonamikuSpacing.xs
                    )
                )
            }

            Box(modifier = Modifier.weight(1f)) {
                when {
                    isLoading -> {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            DsLoadingIndicator()
                        }
                    }
                    cards.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = KonamikuSpacing.xl),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(KonamikuSpacing.sm)
                            ) {
                                Icon(
                                    imageVector = DsIcons.creditCardEmpty(),
                                    contentDescription = null,
                                    modifier = Modifier.size(56.dp),
                                    tint = if (isCoui) CouiTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant
                                )
                                DsText(
                                    text = stringResource(R.string.cards_empty_title),
                                    kind = DsTextKind.Title
                                )
                                DsText(
                                    text = stringResource(R.string.cards_empty_hint),
                                    kind = DsTextKind.Summary
                                )
                            }
                        }
                    }
                    filteredCards.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = KonamikuSpacing.xl),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(KonamikuSpacing.sm)
                            ) {
                                Icon(
                                    imageVector = DsIcons.search(),
                                    contentDescription = null,
                                    modifier = Modifier.size(48.dp),
                                    tint = if (isCoui) CouiTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant
                                )
                                DsText(
                                    text = stringResource(R.string.card_search_empty),
                                    kind = DsTextKind.Title
                                )
                            }
                        }
                    }
                    else -> {
                        val lazyListState = rememberLazyListState()
                        val haptics = LocalHapticFeedback.current
                        val reorderEnabled = normalizedQuery.isEmpty() && filteredCards.size > 1
                        var draggedCardId by remember { mutableStateOf<String?>(null) }
                        var dragOffsetY by remember { mutableFloatStateOf(0f) }
                        var dragMoved by remember { mutableStateOf(false) }
                        val currentCards by rememberUpdatedState(cards)

                        fun finishDrag() {
                            val shouldSave = dragMoved
                            val orderedIds = currentCards.map { it.id }
                            draggedCardId = null
                            dragOffsetY = 0f
                            dragMoved = false
                            if (shouldSave) {
                                scope.launch(Dispatchers.IO) {
                                    jsonManager.updateCards { existing ->
                                        reorderCardsByIds(existing, orderedIds)
                                    }
                                }
                            }
                        }

                        LazyColumn(
                            state = lazyListState,
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(reorderEnabled) {
                                    if (!reorderEnabled) return@pointerInput
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = { offset ->
                                            val layoutInfo = lazyListState.layoutInfo
                                            val touchY = offset.y.toInt() - layoutInfo.beforeContentPadding
                                            val hit = layoutInfo.visibleItemsInfo
                                                .firstOrNull { item ->
                                                    touchY in item.offset..(item.offset + item.size)
                                                }
                                            val hitId = hit?.key as? String ?: return@detectDragGesturesAfterLongPress
                                            expandedId = null
                                            draggedCardId = hitId
                                            dragOffsetY = 0f
                                            dragMoved = false
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        },
                                        onDragEnd = { finishDrag() },
                                        onDragCancel = { finishDrag() },
                                        onDrag = { change, dragAmount ->
                                            val activeId = draggedCardId ?: return@detectDragGesturesAfterLongPress
                                            change.consume()
                                            dragOffsetY += dragAmount.y

                                            val layoutInfo = lazyListState.layoutInfo
                                            val draggedInfo = layoutInfo.visibleItemsInfo
                                                .firstOrNull { it.key == activeId }
                                                ?: return@detectDragGesturesAfterLongPress
                                            val draggedCenter = draggedInfo.offset + dragOffsetY + draggedInfo.size / 2f

                                            val targetInfo = layoutInfo.visibleItemsInfo.firstOrNull { item ->
                                                item.key != activeId &&
                                                    draggedCenter >= item.offset &&
                                                    draggedCenter <= item.offset + item.size
                                            }
                                            if (targetInfo != null) {
                                                val list = currentCards
                                                val fromIdx = list.indexOfFirst { it.id == activeId }
                                                val toIdx = list.indexOfFirst { it.id == targetInfo.key }
                                                if (fromIdx >= 0 && toIdx >= 0 && fromIdx != toIdx) {
                                                    val mutable = list.toMutableList()
                                                    val moved = mutable.removeAt(fromIdx)
                                                    mutable.add(toIdx, moved)
                                                    cards = mutable
                                                    dragOffsetY -= (targetInfo.offset - draggedInfo.offset)
                                                    dragMoved = true
                                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                            }

                                            val viewportStart = layoutInfo.viewportStartOffset
                                            val viewportEnd = layoutInfo.viewportEndOffset
                                            val edgeThreshold = 96f
                                            val topEdge = draggedInfo.offset + dragOffsetY
                                            val bottomEdge = topEdge + draggedInfo.size
                                            val overscroll = when {
                                                bottomEdge > viewportEnd - edgeThreshold ->
                                                    ((bottomEdge - (viewportEnd - edgeThreshold)) * 0.25f).coerceAtMost(32f)
                                                topEdge < viewportStart + edgeThreshold ->
                                                    ((topEdge - (viewportStart + edgeThreshold)) * 0.25f).coerceAtLeast(-32f)
                                                else -> 0f
                                            }
                                            if (overscroll != 0f) {
                                                scope.launch { lazyListState.scrollBy(overscroll) }
                                            }
                                        }
                                    )
                                },
                            contentPadding = PaddingValues(
                                start = if (isCoui) 0.dp else KonamikuSpacing.lg,
                                end = if (isCoui) 0.dp else KonamikuSpacing.lg,
                                top = if (isCoui) KonamikuSpacing.xs else KonamikuSpacing.sm,
                                bottom = bottomInset + 88.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(
                                if (isCoui) KonamikuSpacing.xs else KonamikuSpacing.md
                            )
                        ) {
                            items(filteredCards, key = { it.id }) { card ->
                                val isExpanded = card.id == expandedId
                                val isActive = card.id == activeCardId
                                val isDragging = card.id == draggedCardId
                                val itemModifier = if (isDragging) {
                                    Modifier
                                        .zIndex(1f)
                                        .graphicsLayer {
                                            translationY = dragOffsetY
                                            scaleX = 1.02f
                                            scaleY = 1.02f
                                            shadowElevation = 12f
                                        }
                                } else {
                                    Modifier.animateItem()
                                }
                                NfcCardItem(
                                    card = card,
                                    isExpanded = isExpanded,
                                    isActive = isActive,
                                    modifier = itemModifier,
                                    onExpandClick = {
                                        if (draggedCardId == null) {
                                            expandedId = if (isExpanded) null else card.id
                                        }
                                    },
                                    onActivateClick = {
                                        if (draggedCardId == null) {
                                            if (isActive) deactivateCard() else activateCard(card)
                                        }
                                    },
                                    onEditClick = { editingCard = card },
                                    onDeleteConfirmed = {
                                        if (isActive) deactivateCard()
                                        val cardId = card.id
                                        cards = cards.filterNot { it.id == cardId }
                                        if (expandedId == cardId) expandedId = null
                                        scope.launch(Dispatchers.IO) {
                                            jsonManager.updateCards { list -> list.filterNot { it.id == cardId } }
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                val editing = editingCard
                val defaultHead = if (idmHeadUnlocked) IdmHeadOverride.IDM_012E else IdmHeadOverride.IDM_02FE
                val defaultNewConfig = CardEmuConfig(
                    idmHeadOverride = defaultHead,
                    responseFormat = ResponseFormat.FELICA
                )
                AddCardDialog(
                    visible = showDialog || editing != null,
                    initialName = editing?.name ?: "",
                    initialIdm = editing?.idm ?: "",
                    initialConfig = editing?.resolvedConfig(defaultIdmHead = defaultHead) ?: defaultNewConfig,
                    initialActivateIcon = editing?.activateIcon ?: DEFAULT_ACTIVATE_ICON,
                    idmHeadUnlocked = idmHeadUnlocked,
                    titleRes = if (editing != null) R.string.card_edit_title else R.string.card_add_title,
                    onDismiss = {
                        showDialog = false
                        editingCard = null
                    },
                    onConfirm = { name, idm, config, activateIcon ->
                        if (editing != null) {
                            val updated = editing.copy(
                                name = name,
                                idm = idm,
                                activateIcon = activateIcon
                            ).withAtomicConfig(config)
                            cards = cards.map { if (it.id == editing.id) updated else it }
                            scope.launch(Dispatchers.IO) {
                                jsonManager.updateCards { list ->
                                    list.map { if (it.id == editing.id) updated else it }
                                }
                            }
                            if (activeCardId == editing.id) {
                                activateCard(updated)
                            }
                            editingCard = null
                        } else {
                            val newCard = NfcCard(
                                id = UUID.randomUUID().toString(),
                                name = name,
                                idm = idm,
                                activateIcon = activateIcon
                            ).withAtomicConfig(config)
                            cards += newCard
                            scope.launch(Dispatchers.IO) {
                                jsonManager.updateCards { it + newCard }
                            }
                            showDialog = false
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun FabSecondaryAction(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    val isCoui = LocalDesignSystem.current == DesignSystem.COUI
    if (isCoui) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(KonamikuSpacing.sm)
        ) {
            Surface(
                shape = CouiShape(14.dp),
                color = CouiTheme.colorScheme.card
            ) {
                Box(
                    modifier = Modifier
                        .dsClickable(
                            shape = CouiShape(14.dp),
                            spotlightPreset = SpotlightPreset.OpaqueSmall1,
                            onClick = onClick
                        )
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    DsText(
                        text = label,
                        kind = DsTextKind.Body,
                        color = CouiTheme.colorScheme.onSurface
                    )
                }
            }
            DsFloatingActionButton(
                onClick = onClick,
                modifier = Modifier.size(44.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = CouiTheme.colorScheme.onAccent,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        return
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(KonamikuSpacing.sm)
    ) {
        Surface(
            onClick = onClick,
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 2.dp,
            shadowElevation = 2.dp
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
        SmallFloatingActionButton(
            onClick = onClick,
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
        ) {
            Icon(imageVector = icon, contentDescription = label)
        }
    }
}

@Composable
private fun AddCardDialog(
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
            (context as? org.cf0x.konamiku.MainActivity)?.resumeForegroundDispatch()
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
