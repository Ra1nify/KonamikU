package org.cf0x.konamiku.ui.screens

import android.Manifest
import android.app.Activity
import android.content.ComponentName
import android.content.pm.PackageManager
import android.nfc.NfcAdapter
import android.nfc.cardemulation.NfcFCardEmulation
import android.os.Build
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingActionButtonMenu
import androidx.compose.material3.FloatingActionButtonMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleFloatingActionButton
import androidx.compose.material3.ToggleFloatingActionButtonDefaults.animateIcon
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.itos.coui.effect.SpotlightPreset
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.shape.CouiShape
import com.itos.coui.theme.CouiTheme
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
import org.cf0x.konamiku.data.reorderCardsByIds
import org.cf0x.konamiku.nfc.EmuCard
import org.cf0x.konamiku.nfc.registerSystemCodeWithFallback
import org.cf0x.konamiku.nfc.resolveActiveIdm
import org.cf0x.konamiku.notification.LiveUpdateManager
import org.cf0x.konamiku.system.CardShortcutManager
import org.cf0x.konamiku.ui.components.DsFloatingActionButton
import org.cf0x.konamiku.ui.components.DsLoadingIndicator
import org.cf0x.konamiku.ui.components.DsScaffold
import org.cf0x.konamiku.ui.components.DsSearchBar
import org.cf0x.konamiku.ui.components.DsText
import org.cf0x.konamiku.ui.components.DsTextKind
import org.cf0x.konamiku.ui.components.DsTopAppBar
import org.cf0x.konamiku.ui.components.LocalOuterBottomPadding
import org.cf0x.konamiku.ui.components.NfcCardItem
import org.cf0x.konamiku.ui.components.StatusIndicatorBar
import org.cf0x.konamiku.ui.components.dsClickable
import org.cf0x.konamiku.ui.theme.DsIcons
import org.cf0x.konamiku.ui.theme.KonamikuSpacing
import org.cf0x.konamiku.ui.theme.LocalDesignSystem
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
