package org.cf0x.konamiku.ui.screens

import android.app.Activity
import android.content.Intent
import android.os.Build
import android.content.res.Configuration
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.shape.CouiShape
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.theme.CouiTheme
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.cf0x.konamiku.BuildConfig
import org.cf0x.konamiku.R
import org.cf0x.konamiku.data.AppDataStore
import org.cf0x.konamiku.data.AppLocale
import org.cf0x.konamiku.data.ColorSource
import org.cf0x.konamiku.data.CouiColorMode
import org.cf0x.konamiku.data.CouiMaterialStyle
import org.cf0x.konamiku.data.DesignSystem
import org.cf0x.konamiku.data.MiuixColorMode
import org.cf0x.konamiku.system.StatusDetector
import org.cf0x.konamiku.ui.components.ColorPickerWheel
import org.cf0x.konamiku.ui.components.DsBottomSheet
import org.cf0x.konamiku.ui.components.DsButton
import org.cf0x.konamiku.ui.components.DsButtonStyle
import org.cf0x.konamiku.ui.components.DsDivider
import org.cf0x.konamiku.ui.components.DsGroup
import org.cf0x.konamiku.ui.components.DsItem
import org.cf0x.konamiku.ui.components.DsItemPosition
import org.cf0x.konamiku.ui.components.DsRadioButton
import org.cf0x.konamiku.ui.components.DsScaffold
import org.cf0x.konamiku.ui.components.DsSwitch
import org.cf0x.konamiku.ui.components.LocalDsItemPosition
import org.cf0x.konamiku.ui.components.dsVerticalScroll
import org.cf0x.konamiku.ui.theme.AppTokens
import org.cf0x.konamiku.ui.theme.DsIcons
import org.cf0x.konamiku.ui.theme.DsSemanticColors
import org.cf0x.konamiku.ui.theme.KonamikuSpacing
import org.cf0x.konamiku.ui.theme.LocalDesignSystem
import org.cf0x.konamiku.ui.theme.LocalExpressiveMode
import org.cf0x.konamiku.ui.theme.LocalReducedMotion
import org.cf0x.konamiku.util.applyLocale
import org.cf0x.konamiku.xposed.NfcHookProber

@Composable
private fun localizedString(locale: AppLocale?, resId: Int): String {
    val context = LocalContext.current
    return remember(resId, locale, context.resources.configuration) {
        if (locale != null && locale != AppLocale.SYSTEM) {
            val cfg = Configuration(context.resources.configuration).apply {
                setLocale(locale.toLocale())
            }
            context.createConfigurationContext(cfg).getString(resId)
        } else {
            context.getString(resId)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetupScreen(dataStore: AppDataStore) {
    val context     = LocalContext.current
    val scope       = rememberCoroutineScope()
    val pagerState  = rememberPagerState(pageCount = { 5 })
    val designSystem = LocalDesignSystem.current
    val isCoui       = designSystem == DesignSystem.COUI
    val isMiuix      = designSystem == DesignSystem.MIUIX

    // --- Load greetings for all locales ---
    val allGreetings = remember {
        AppLocale.entries.filter { it != AppLocale.SYSTEM }.map { locale ->
            val targetLocale = locale.toLocale()
            val config = Configuration(context.resources.configuration).apply {
                setLocales(android.os.LocaleList(targetLocale))
            }
            locale to context.createConfigurationContext(config).getString(R.string.greeting)
        }
    }

    // --- Detect system-managed locale (locked if per-app locale is set and mismatches saved) ---
    val systemLangLocked by produceState(initialValue = false) {
        if (Build.VERSION.SDK_INT >= 33) {
            value = runCatching {
                val lm = context.getSystemService(android.app.LocaleManager::class.java)
                    ?: return@runCatching false
                val sysTags = lm.applicationLocales.toLanguageTags()
                if (sysTags.isBlank()) {
                    false // System per-app locale not set
                } else {
                    val saved = dataStore.appLocale.first()
                    // System per-app locale set and mismatches saved -> system managed
                    saved == AppLocale.SYSTEM || saved.tag != sysTags
                }
            }.getOrDefault(false)
        }
    }

    // --- User selected locale (null = follow current) ---
    var pendingLocale by remember { mutableStateOf<AppLocale?>(null) }
    val effectiveLocale = pendingLocale

    // Auto-transition for page 4
    var startFinish by remember { mutableStateOf(false) }

    // Trigger transition when reaching final page
    LaunchedEffect(pagerState.currentPage) {
        if (pagerState.currentPage == 4) {
            startFinish = true
        }
    }

    // Auto-navigate after transition
    LaunchedEffect(startFinish) {
        if (startFinish) {
            // Persist FIRST, before the animation. The effect below this point
            // (delay + finishAffinity + restart) survives a cancellation only
            // partially — a rotation or backgrounding during the delay used to
            // drop the write entirely, sending the user back to page 1 on every
            // subsequent launch. NonCancellable guarantees the two writes land
            // even if the composition goes away mid-flight.
            withContext(NonCancellable) {
                if (pendingLocale != null && !systemLangLocked) {
                    dataStore.saveAppLocale(pendingLocale!!)
                }
                dataStore.saveDesignSystemIfUnset(DesignSystem.defaultForDevice())
                dataStore.saveSetupVersion(BuildConfig.VERSION_CODE.toLong())
            }

            if (pendingLocale != null && !systemLangLocked) {
                context.applyLocale(pendingLocale!!.tag)
            }

            delay(1400)

            // Restart Activity to enter main screen
            (context as? Activity)?.let { act ->
                act.finishAffinity()
                act.startActivity(
                    Intent(act, act::class.java).addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                                Intent.FLAG_ACTIVITY_CLEAR_TASK
                    )
                )
            }
        }
    }

    // --- Bottom bar (visible for pages 1-4, hidden for finish page) ---
    val showBottomBar = pagerState.currentPage < 4

    DsScaffold(
        bottomBar = {
            if (showBottomBar) {
                Surface(
                    color = when (designSystem) {
                        DesignSystem.COUI -> CouiTheme.colorScheme.background
                        DesignSystem.MIUIX -> MiuixTheme.colorScheme.surface
                        DesignSystem.MATERIAL_YOU -> MaterialTheme.colorScheme.surface
                    },
                    tonalElevation = if (isCoui || isMiuix) 0.dp else 3.dp
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 24.dp, vertical = 16.dp)
                    ) {
                        // Previous (hidden on first page, left-aligned)
                        if (pagerState.currentPage > 0) {
                            DsButton(
                                text = localizedString(effectiveLocale, R.string.oobe_previous),
                                onClick = {
                                    scope.launch {
                                        pagerState.animateScrollToPage(pagerState.currentPage - 1)
                                    }
                                },
                                modifier = Modifier.align(Alignment.CenterStart),
                                style = DsButtonStyle.Text
                            )
                        }

                        // Page indicator (centered)
                        Row(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val isExpressive = !isCoui && !isMiuix && LocalExpressiveMode.current
                            val motion = AppTokens.motion
                            val activeDot = DsSemanticColors.accent()
                            val idleDot = when (designSystem) {
                                DesignSystem.COUI -> CouiTheme.colorScheme.outlineVariant
                                DesignSystem.MIUIX -> MiuixTheme.colorScheme.dividerLine
                                DesignSystem.MATERIAL_YOU -> MaterialTheme.colorScheme.outlineVariant
                            }
                            repeat(5) { index ->
                                val isCurrent = pagerState.currentPage == index
                                val dotWidth by animateDpAsState(
                                    targetValue = when {
                                        isCurrent && (isCoui || isMiuix) -> 18.dp
                                        isCurrent && isExpressive -> 22.dp
                                        isCurrent -> 10.dp
                                        else -> 8.dp
                                    },
                                    animationSpec = motion.fast(),
                                    label = "oobe_dot_w"
                                )
                                val dotHeight = if (!isCoui && !isMiuix && !isExpressive && isCurrent) 10.dp else 8.dp
                                val dotColor by animateColorAsState(
                                    targetValue = if (isCurrent) activeDot else idleDot,
                                    animationSpec = motion.fast(),
                                    label = "oobe_dot_c"
                                )
                                Box(
                                    modifier = Modifier
                                        .size(width = dotWidth, height = dotHeight)
                                        .background(
                                            color = dotColor,
                                            shape = CircleShape
                                        )
                                )
                            }
                        }

                        // Next (right-aligned)
                        DsButton(
                            text = localizedString(effectiveLocale, R.string.oobe_next),
                            onClick = {
                                scope.launch {
                                    pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                }
                            },
                            modifier = Modifier.align(Alignment.CenterEnd),
                            style = DsButtonStyle.Primary
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        HorizontalPager(
            state      = pagerState,
            modifier   = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            userScrollEnabled = startFinish.not()
        ) { page ->
            val pageHorizontalPadding = when {
                (isCoui || isMiuix) && page in 1..3 -> 0.dp
                else -> 24.dp
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .dsVerticalScroll(rememberScrollState())
                    .padding(horizontal = pageHorizontalPadding),
                contentAlignment = Alignment.Center
            ) {
                when (page) {
                    0 -> WelcomePage(allGreetings)
                    1 -> LanguagePage(
                        systemLocked = systemLangLocked,
                        dataStore    = dataStore,
                        currentSelection = pendingLocale,
                        onSelect     = { pendingLocale = it },
                        effectiveLocale = effectiveLocale
                    )
                    2 -> PersonalizationPage(
                        dataStore = dataStore,
                        effectiveLocale = effectiveLocale
                    )
                    3 -> StatusPage(effectiveLocale)
                    4 -> FinishPage(visible = startFinish, effectiveLocale = effectiveLocale)
                }
            }
        }
    }
}

// --- Page 1: Welcome ---

@Composable
private fun OobePageHeadline(
    text: String,
    modifier: Modifier = Modifier
) {
    if (LocalDesignSystem.current == DesignSystem.COUI) {
        BasicText(
            text = text,
            style = CouiTheme.typography.body.copy(
                fontSize = 28.sp,
                lineHeight = 36.sp,
                fontWeight = FontWeight.SemiBold,
                color = CouiTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            ),
            modifier = modifier.padding(horizontal = CouiPageDefaults.horizontalMargin)
        )
    } else {
        Text(
            text = text,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = modifier
        )
    }
}

@Composable
private fun WelcomePage(greetings: List<Pair<AppLocale, String>>) {
    val greetingsTexts = remember(greetings) {
        greetings.map { it.second }.distinct().ifEmpty { listOf("Hello") }
    }
    val isCoui = LocalDesignSystem.current == DesignSystem.COUI
    val reduceMotion = LocalReducedMotion.current

    var displayedText by remember(greetingsTexts) {
        mutableStateOf(if (reduceMotion) greetingsTexts.first() else "")
    }
    var isHolding by remember { mutableStateOf(false) }
    var cursorVisible by remember { mutableStateOf(true) }

    LaunchedEffect(greetingsTexts, reduceMotion) {
        if (reduceMotion) {
            var index = 0
            while (isActive) {
                displayedText = greetingsTexts[index]
                delay(2500)
                index = (index + 1) % greetingsTexts.size
            }
        } else {
            var index = 0
            while (isActive) {
                val word = greetingsTexts[index]
                isHolding = false
                for (i in 1..word.length) {
                    displayedText = word.take(i)
                    delay(95)
                }
                isHolding = true
                delay(1600)
                isHolding = false
                for (i in (word.length - 1) downTo 0) {
                    displayedText = word.take(i)
                    delay(55)
                }
                delay(260)
                index = (index + 1) % greetingsTexts.size
            }
        }
    }

    LaunchedEffect(isHolding, reduceMotion) {
        if (reduceMotion) {
            cursorVisible = false
            return@LaunchedEffect
        }
        if (!isHolding) {
            cursorVisible = true
            return@LaunchedEffect
        }
        while (isActive) {
            delay(500)
            cursorVisible = !cursorVisible
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Spacer(Modifier.weight(1f))

        // --- App Icon ---
        Surface(
            modifier = Modifier.size(100.dp),
            shape = if (isCoui) CouiShape(28.dp) else AppTokens.shapes.panel,
            color = if (isCoui) CouiTheme.colorScheme.accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.primaryContainer
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_launcher_foreground),
                contentDescription = null,
                modifier = Modifier.padding(20.dp),
                tint = if (isCoui) CouiTheme.colorScheme.accent else MaterialTheme.colorScheme.onPrimaryContainer
            )
        }

        Spacer(Modifier.height(12.dp))

        // --- App Name ---
        if (isCoui) {
            BasicText(
                text = stringResource(R.string.app_name),
                style = CouiTheme.typography.body.copy(
                    fontSize = 28.sp,
                    lineHeight = 36.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = CouiTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
            )
        } else {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        Spacer(Modifier.height(64.dp))

        // --- Rotating Greetings (Typewriter + Backspace) ---
        val accentColor = if (isCoui) CouiTheme.colorScheme.accent else MaterialTheme.colorScheme.primary
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (isCoui) {
                    BasicText(
                        text = displayedText,
                        style = CouiTheme.typography.body.copy(
                            fontSize = 34.sp,
                            lineHeight = 42.sp,
                            fontWeight = FontWeight.Medium,
                            color = accentColor,
                            textAlign = TextAlign.Center
                        )
                    )
                } else {
                    Text(
                        text = displayedText,
                        style = MaterialTheme.typography.displaySmall,
                        textAlign = TextAlign.Center,
                        color = accentColor
                    )
                }
                if (!reduceMotion) {
                    Spacer(Modifier.width(3.dp))
                    Box(
                        modifier = Modifier
                            .size(width = 2.5.dp, height = 34.dp)
                            .alpha(if (cursorVisible) 1f else 0f)
                            .background(accentColor, CircleShape)
                    )
                }
            }
        }

        Spacer(Modifier.weight(1f))
        Spacer(Modifier.height(32.dp))
    }
}

// --- Page 2: Language Selection ---

@Composable
private fun LanguagePage(
    systemLocked: Boolean,
    dataStore: AppDataStore,
    currentSelection: AppLocale?,
    onSelect: (AppLocale) -> Unit,
    effectiveLocale: AppLocale?
) {
    val isCoui = LocalDesignSystem.current == DesignSystem.COUI
    val isGroupedDs = LocalDesignSystem.current != DesignSystem.MATERIAL_YOU
    val isExpressive = !isGroupedDs && LocalExpressiveMode.current
    val currentAppLocale by dataStore.appLocale.collectAsState(initial = AppLocale.EN_US)
    val selected = currentSelection ?: currentAppLocale

    val options = AppLocale.entries.filter { it != AppLocale.SYSTEM }.map {
        stringResource(it.labelRes) to it
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        OobePageHeadline(text = localizedString(effectiveLocale, R.string.oobe_language_title))

        Spacer(Modifier.height(24.dp))

        if (systemLocked) {
            if (isGroupedDs) {
                DsGroup {
                    DsItem(title = localizedString(effectiveLocale, R.string.oobe_language_system_hint))
                }
            } else {
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    shape = AppTokens.shapes.card,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = localizedString(effectiveLocale, R.string.oobe_language_system_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else if (isGroupedDs) {
            DsGroup {
                options.forEachIndexed { index, (label, value) ->
                    val pos = when {
                        options.size <= 1 -> DsItemPosition.Single
                        index == 0 -> DsItemPosition.First
                        index == options.lastIndex -> DsItemPosition.Last
                        else -> DsItemPosition.Middle
                    }
                    CompositionLocalProvider(LocalDsItemPosition provides pos) {
                        DsItem(
                            title = label,
                            trailing = { DsRadioButton(selected = selected == value) },
                            onClick = { onSelect(value) }
                        )
                    }
                    if (index < options.lastIndex) {
                        DsDivider()
                    }
                }
            }
        } else if (isExpressive) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(KonamikuSpacing.groupItemGap)
            ) {
                options.forEachIndexed { index, (label, value) ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = AppTokens.shapes.groupItem(index, options.size),
                        color = if (selected == value) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        onClick = { onSelect(value) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            DsRadioButton(selected = selected == value)
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    }
                }
            }
        } else {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = AppTokens.shapes.card,
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    options.forEachIndexed { index, (label, value) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(role = Role.RadioButton) { onSelect(value) }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            DsRadioButton(selected = selected == value)
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                        if (index < options.lastIndex) {
                            DsDivider()
                        }
                    }
                }
            }
        }
    }
}

// --- Page 3: Personalization ---

@Composable
private fun PersonalizationPage(
    dataStore: AppDataStore,
    effectiveLocale: AppLocale?
) {
    val scope = rememberCoroutineScope()
    val designSystem by dataStore.designSystem.collectAsState(initial = DesignSystem.defaultForDevice())
    val isExpressive by dataStore.themeExpressive.collectAsState(initial = true)
    val colorSource by dataStore.colorSource.collectAsState(initial = ColorSource.MONET)
    val savedColor by dataStore.presetColor.collectAsState(initial = Color(0xFF6750A4))
    val couiColorMode by dataStore.couiColorMode.collectAsState(initial = CouiColorMode.NATIVE)
    val couiMaterialStyle by dataStore.couiMaterialStyle.collectAsState(initial = CouiMaterialStyle.BLUR)
    val miuixColorMode by dataStore.miuixColorMode.collectAsState(initial = MiuixColorMode.NATIVE)

    var showColorPicker by rememberSaveable { mutableStateOf(false) }
    var previewColor by remember(savedColor) { mutableStateOf(savedColor) }
    val isCoui = designSystem == DesignSystem.COUI
    val isMiuix = designSystem == DesignSystem.MIUIX
    val itemIconTint = DsSemanticColors.itemIcon()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = KonamikuSpacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (isCoui || isMiuix) KonamikuSpacing.sm else KonamikuSpacing.lg)
    ) {
        OobePageHeadline(text = localizedString(effectiveLocale, R.string.setting_personalization))

        DsGroup(title = localizedString(effectiveLocale, R.string.setting_design_system)) {
            val designOptions = listOf(
                localizedString(effectiveLocale, R.string.setting_design_material_you) to DesignSystem.MATERIAL_YOU,
                localizedString(effectiveLocale, R.string.setting_design_coui) to DesignSystem.COUI,
                localizedString(effectiveLocale, R.string.setting_design_miuix) to DesignSystem.MIUIX
            )
            designOptions.forEachIndexed { idx, (label, value) ->
                if (idx > 0) DsDivider(hasLeadingIcon = true)
                val pos = when {
                    idx == 0 -> DsItemPosition.First
                    idx == designOptions.lastIndex -> DsItemPosition.Last
                    else -> DsItemPosition.Middle
                }
                CompositionLocalProvider(LocalDsItemPosition provides pos) {
                    DsItem(
                        title = label,
                        icon = {
                            Icon(
                                imageVector = DsIcons.designSystem(),
                                contentDescription = null,
                                tint = itemIconTint
                            )
                        },
                        trailing = { DsRadioButton(selected = designSystem == value) },
                        onClick = { scope.launch { dataStore.saveDesignSystem(value) } }
                    )
                }
            }
        }

        if (isCoui) {
            DsGroup(title = localizedString(effectiveLocale, R.string.setting_coui_color_mode)) {
                val colorModes = listOf(
                    localizedString(effectiveLocale, R.string.setting_coui_color_native) to CouiColorMode.NATIVE,
                    localizedString(effectiveLocale, R.string.setting_coui_color_accent) to CouiColorMode.ACCENT
                )
                colorModes.forEachIndexed { idx, (label, value) ->
                    if (idx > 0) DsDivider(hasLeadingIcon = true)
                    val pos = if (idx == 0) DsItemPosition.First else DsItemPosition.Last
                    CompositionLocalProvider(LocalDsItemPosition provides pos) {
                        DsItem(
                            title = label,
                            icon = {
                                Icon(
                                    imageVector = DsIcons.palette(),
                                    contentDescription = null,
                                    tint = CouiTheme.colorScheme.accent
                                )
                            },
                            trailing = { DsRadioButton(selected = couiColorMode == value) },
                            onClick = { scope.launch { dataStore.saveCouiColorMode(value) } }
                        )
                    }
                }
            }

            DsGroup(title = localizedString(effectiveLocale, R.string.setting_color_source)) {
                val sources = listOf(
                    localizedString(effectiveLocale, R.string.setting_color_system) to ColorSource.MONET,
                    localizedString(effectiveLocale, R.string.setting_color_custom) to ColorSource.PRESET
                )
                sources.forEachIndexed { idx, (label, value) ->
                    if (idx > 0) DsDivider(hasLeadingIcon = true)
                    val pos = if (idx == 0) DsItemPosition.First else DsItemPosition.Last
                    CompositionLocalProvider(LocalDsItemPosition provides pos) {
                        DsItem(
                            title = label,
                            icon = {
                                Icon(
                                    imageVector = DsIcons.painter(),
                                    contentDescription = null,
                                    tint = CouiTheme.colorScheme.accent
                                )
                            },
                            trailing = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(KonamikuSpacing.sm)
                                ) {
                                    if (value == ColorSource.PRESET && colorSource == ColorSource.PRESET) {
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .background(savedColor)
                                        )
                                    }
                                    DsRadioButton(selected = colorSource == value)
                                }
                            },
                            onClick = {
                                scope.launch { dataStore.saveColorSource(value) }
                                if (value == ColorSource.PRESET) {
                                    previewColor = savedColor
                                    showColorPicker = true
                                }
                            }
                        )
                    }
                }
            }

            DsGroup(title = localizedString(effectiveLocale, R.string.setting_coui_material_style)) {
                val materials = listOf(
                    localizedString(effectiveLocale, R.string.setting_coui_material_solid) to CouiMaterialStyle.SOLID,
                    localizedString(effectiveLocale, R.string.setting_coui_material_blur) to CouiMaterialStyle.BLUR,
                    localizedString(effectiveLocale, R.string.setting_coui_material_glass) to CouiMaterialStyle.GLASS
                )
                materials.forEachIndexed { idx, (label, value) ->
                    if (idx > 0) DsDivider(hasLeadingIcon = true)
                    val pos = when {
                        idx == 0 -> DsItemPosition.First
                        idx == materials.lastIndex -> DsItemPosition.Last
                        else -> DsItemPosition.Middle
                    }
                    CompositionLocalProvider(LocalDsItemPosition provides pos) {
                        DsItem(
                            title = label,
                            icon = {
                                Icon(
                                    imageVector = DsIcons.materialStyle(),
                                    contentDescription = null,
                                    tint = CouiTheme.colorScheme.accent
                                )
                            },
                            trailing = { DsRadioButton(selected = couiMaterialStyle == value) },
                            onClick = { scope.launch { dataStore.saveCouiMaterialStyle(value) } }
                        )
                    }
                }
            }
        } else if (isMiuix) {
            DsGroup(title = localizedString(effectiveLocale, R.string.setting_miuix_color_mode)) {
                val colorModes = listOf(
                    localizedString(effectiveLocale, R.string.setting_coui_color_native) to MiuixColorMode.NATIVE,
                    localizedString(effectiveLocale, R.string.setting_coui_color_accent) to MiuixColorMode.MONET
                )
                colorModes.forEachIndexed { idx, (label, value) ->
                    if (idx > 0) DsDivider(hasLeadingIcon = true)
                    DsItem(
                        title = label,
                        icon = {
                            Icon(
                                imageVector = DsIcons.palette(),
                                contentDescription = null,
                                tint = itemIconTint
                            )
                        },
                        trailing = { DsRadioButton(selected = miuixColorMode == value) },
                        onClick = { scope.launch { dataStore.saveMiuixColorMode(value) } }
                    )
                }
            }

            if (miuixColorMode == MiuixColorMode.MONET) {
                DsGroup(title = localizedString(effectiveLocale, R.string.setting_color_source)) {
                    val sources = listOf(
                        localizedString(effectiveLocale, R.string.setting_color_system) to ColorSource.MONET,
                        localizedString(effectiveLocale, R.string.setting_color_custom) to ColorSource.PRESET
                    )
                    sources.forEachIndexed { idx, (label, value) ->
                        if (idx > 0) DsDivider(hasLeadingIcon = true)
                        DsItem(
                            title = label,
                            icon = {
                                Icon(
                                    imageVector = DsIcons.painter(),
                                    contentDescription = null,
                                    tint = itemIconTint
                                )
                            },
                            trailing = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(KonamikuSpacing.sm)
                                ) {
                                    if (value == ColorSource.PRESET && colorSource == ColorSource.PRESET) {
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .background(savedColor)
                                        )
                                    }
                                    DsRadioButton(selected = colorSource == value)
                                }
                            },
                            onClick = {
                                scope.launch { dataStore.saveColorSource(value) }
                                if (value == ColorSource.PRESET) {
                                    previewColor = savedColor
                                    showColorPicker = true
                                }
                            }
                        )
                    }
                }
            }
        } else {
            DsGroup {
                DsItem(
                    title = localizedString(effectiveLocale, R.string.setting_theme_expressive),
                    summary = localizedString(effectiveLocale, R.string.setting_theme_expressive_desc),
                    icon = {
                        Icon(
                            imageVector = DsIcons.expressive(),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    trailing = {
                        DsSwitch(
                            checked = isExpressive,
                            onCheckedChange = null
                        )
                    },
                    onClick = { scope.launch { dataStore.saveThemeExpressive(!isExpressive) } }
                )
            }

            DsGroup(title = localizedString(effectiveLocale, R.string.setting_color_source)) {
                val sources = listOf(
                    localizedString(effectiveLocale, R.string.setting_color_system) to ColorSource.MONET,
                    localizedString(effectiveLocale, R.string.setting_color_custom) to ColorSource.PRESET
                )
                sources.forEachIndexed { idx, (label, value) ->
                    if (idx > 0) DsDivider(hasLeadingIcon = true)
                    DsItem(
                        title = label,
                        icon = {
                            Icon(
                                imageVector = DsIcons.painter(),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        trailing = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(KonamikuSpacing.sm)
                            ) {
                                if (value == ColorSource.PRESET && colorSource == ColorSource.PRESET) {
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(savedColor)
                                    )
                                }
                                DsRadioButton(selected = colorSource == value)
                            }
                        },
                        onClick = {
                            scope.launch { dataStore.saveColorSource(value) }
                            if (value == ColorSource.PRESET) {
                                previewColor = savedColor
                                showColorPicker = true
                            }
                        }
                    )
                }
            }
        }
    }

    DsBottomSheet(
        visible = showColorPicker,
        onDismissRequest = {
            previewColor = savedColor
            showColorPicker = false
        },
        title = localizedString(effectiveLocale, R.string.setting_color_custom),
        confirmText = localizedString(effectiveLocale, R.string.card_add_confirm),
        onConfirm = {
            scope.launch { dataStore.savePresetColor(previewColor.toArgb()) }
            showColorPicker = false
        },
        dismissText = localizedString(effectiveLocale, R.string.card_add_cancel)
    ) {
        ColorPickerWheel(
            initialColor = previewColor,
            onColorChanged = { previewColor = it },
            modifier = Modifier.padding(top = KonamikuSpacing.xs)
        )
    }
}

// --- Page 4: Status Check ---

@Composable
private fun StatusPage(effectiveLocale: AppLocale?) {
    val context = LocalContext.current
    val isGroupedDs = LocalDesignSystem.current != DesignSystem.MATERIAL_YOU
    val isExpressive = !isGroupedDs && LocalExpressiveMode.current

    // Hardware status: synchronous fetch
    val hardware = remember { StatusDetector.detectHardware(context) }

    // Deep status: asynchronous fetch with timeout/polling
    var rootStatus by remember { mutableStateOf<StatusDetector.RootStatus?>(null) }
    var xposedActive by remember { mutableStateOf(false) }
    var xposedNeedsRestart by remember { mutableStateOf(false) }
    var xposedProvider by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        // Root detection (3s timeout)
        rootStatus = kotlinx.coroutines.withTimeoutOrNull(3_000) {
            StatusDetector.detectRoot()
        } ?: StatusDetector.RootStatus(available = false)

        // Xposed detection (5 retries, 1.5s interval)
        var hooked = false
        repeat(5) {
            hooked = NfcHookProber.probe(context)
            if (hooked) return@repeat
            delay(1500)
        }
        xposedActive = hooked
        xposedProvider = if (hooked) {
            "${org.cf0x.konamiku.xposed.XposedState.frameworkName} ${org.cf0x.konamiku.xposed.XposedState.frameworkVersion}".trim()
        } else ""

        loading = false
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        OobePageHeadline(text = localizedString(effectiveLocale, R.string.oobe_status_title))

        Spacer(Modifier.height(KonamikuSpacing.xl))

        val items = listOf(
            Triple(
                DsIcons.nfc(false),
                localizedString(effectiveLocale, R.string.status_nfc_rf),
                (hardware.hasNfc && hardware.nfcEnabled) to if (hardware.hasNfc)
                    localizedString(effectiveLocale, if (hardware.nfcEnabled) R.string.status_rf_on else R.string.status_rf_off)
                else
                    localizedString(effectiveLocale, R.string.status_unavailable)
            ),
            Triple(
                DsIcons.hcef(false),
                localizedString(effectiveLocale, R.string.status_hcef),
                hardware.hcefSupported to localizedString(
                    effectiveLocale,
                    if (hardware.hcefSupported) R.string.status_available else R.string.status_unavailable
                )
            ),
            Triple(
                DsIcons.root(false),
                localizedString(effectiveLocale, R.string.status_root),
                (rootStatus?.available == true) to if (!loading && rootStatus != null)
                    (rootStatus?.available == true).let { ok ->
                        if (ok) rootStatus?.provider?.name?.lowercase()?.replaceFirstChar { it.uppercase() } ?: ""
                        else localizedString(effectiveLocale, R.string.status_unavailable)
                    }
                else
                    localizedString(effectiveLocale, R.string.status_unavailable)
            ),
            Triple(
                DsIcons.xposed(false),
                localizedString(effectiveLocale, R.string.status_lsposed),
                xposedActive to if (!loading) {
                    if (xposedActive) xposedProvider.ifBlank {
                        localizedString(effectiveLocale, R.string.status_available)
                    } else if (xposedNeedsRestart) {
                        localizedString(effectiveLocale, R.string.status_xposed_needs_restart)
                    } else {
                        localizedString(effectiveLocale, R.string.status_unavailable)
                    }
                } else {
                    localizedString(effectiveLocale, R.string.oobe_status_loading)
                }
            )
        )

        if (isGroupedDs) {
            val okColor = DsSemanticColors.success()
            val errColor = DsSemanticColors.destructive()
            val itemIconTint = DsSemanticColors.itemIcon()
            DsGroup {
                items.forEachIndexed { index, (icon, label, statusPair) ->
                    val (ok, detail) = statusPair
                    val pos = when {
                        items.size <= 1 -> DsItemPosition.Single
                        index == 0 -> DsItemPosition.First
                        index == items.lastIndex -> DsItemPosition.Last
                        else -> DsItemPosition.Middle
                    }
                    CompositionLocalProvider(LocalDsItemPosition provides pos) {
                        DsItem(
                            title = label,
                            summary = detail,
                            icon = {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = itemIconTint
                                )
                            },
                            trailing = {
                                Icon(
                                    imageVector = if (ok) DsIcons.check() else DsIcons.close(),
                                    contentDescription = null,
                                    tint = if (ok) okColor else errColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        )
                    }
                    if (index < items.lastIndex) {
                        DsDivider(hasLeadingIcon = true)
                    }
                }
            }
        } else if (isExpressive) {
            Column(verticalArrangement = Arrangement.spacedBy(KonamikuSpacing.groupItemGap)) {
                items.forEachIndexed { index, (icon, label, statusPair) ->
                    val (ok, detail) = statusPair
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = AppTokens.shapes.groupItem(index, items.size),
                        color = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        StatusCheckRowContent(
                            icon = icon,
                            label = label,
                            ok = ok,
                            detail = detail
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
                Column(modifier = Modifier.fillMaxWidth()) {
                    items.forEachIndexed { index, (icon, label, statusPair) ->
                        val (ok, detail) = statusPair
                        StatusCheckRowContent(
                            icon = icon,
                            label = label,
                            ok = ok,
                            detail = detail
                        )
                        if (index < items.lastIndex) {
                            DsDivider(hasLeadingIcon = true)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusCheckRowContent(
    icon: ImageVector,
    label: String,
    ok: Boolean,
    detail: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = KonamikuSpacing.lg, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(KonamikuSpacing.md)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = if (ok) DsIcons.check() else DsIcons.close(),
            contentDescription = null,
            tint = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = detail,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun FinishPage(visible: Boolean, effectiveLocale: AppLocale?) {
    val isCoui = LocalDesignSystem.current == DesignSystem.COUI
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(800),
        label = "finish_alpha"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .alpha(alpha),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            modifier = Modifier.size(120.dp),
            shape = if (isCoui) CouiShape(32.dp) else AppTokens.shapes.panel,
            color = if (isCoui) CouiTheme.colorScheme.controlAccent else MaterialTheme.colorScheme.primary
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_launcher_foreground),
                contentDescription = null,
                modifier = Modifier.padding(24.dp),
                tint = if (isCoui) CouiTheme.colorScheme.onAccent else MaterialTheme.colorScheme.onPrimary
            )
        }

        Spacer(Modifier.height(32.dp))

        if (isCoui) {
            BasicText(
                text = localizedString(effectiveLocale, R.string.oobe_finish_title),
                style = CouiTheme.typography.body.copy(
                    fontSize = 32.sp,
                    lineHeight = 40.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = CouiTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
            )
        } else {
            Text(
                text = localizedString(effectiveLocale, R.string.oobe_finish_title),
                style = MaterialTheme.typography.headlineLarge,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        Spacer(Modifier.height(12.dp))

        if (isCoui) {
            CouiText(
                text = localizedString(effectiveLocale, R.string.oobe_finish_subtitle),
                kind = CouiTextKind.TopBar,
                color = CouiTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        } else {
            Text(
                text = localizedString(effectiveLocale, R.string.oobe_finish_subtitle),
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
