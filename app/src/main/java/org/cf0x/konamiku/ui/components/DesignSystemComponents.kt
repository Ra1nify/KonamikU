package org.cf0x.konamiku.ui.components

import android.graphics.BlendMode as AndroidBlendMode
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.itos.coui.backdrop.CouiBackdrop
import com.itos.coui.backdrop.rememberCouiBackdrop
import com.itos.coui.button.Button as CouiButton
import com.itos.coui.button.CouiButtonDefaults
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.chip.ChipTab as CouiChipTab
import com.itos.coui.dialog.CouiDialogAction
import com.itos.coui.dialog.CouiDialogActionStyle
import com.itos.coui.dialog.CouiDialogDefaults
import com.itos.coui.dialog.CouiDialogMaterial
import com.itos.coui.dialog.Dialog as CouiDialog
import com.itos.coui.dialog.InputDialog as CouiInputDialog
import com.itos.coui.effect.CouiFloatingMaterial
import com.itos.coui.effect.SpotlightPreset
import com.itos.coui.effect.rememberCouiSpotlight
import com.itos.coui.floatingactionbutton.Fab as CouiFab
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.layout.Divider as CouiDivider
import com.itos.coui.layout.Group as CouiGroup
import com.itos.coui.layout.Item as CouiItem
import com.itos.coui.layout.Scaffold as CouiScaffold
import com.itos.coui.menu.CouiMenuItem
import com.itos.coui.menu.Menu as CouiMenu
import com.itos.coui.menu.couiMenuAnchor
import com.itos.coui.menu.rememberCouiMenuAnchor
import com.itos.coui.menu.rememberCouiWindowBackdrop
import com.itos.coui.navigation.CouiNavigationBarAction
import com.itos.coui.navigation.CouiNavigationBarDefaults
import com.itos.coui.navigation.CouiNavigationItem
import com.itos.coui.navigation.NavigationBar as CouiNavigationBar
import com.itos.coui.progressbar.ConicGlowProgressBar
import com.itos.coui.radiobutton.RadioButton as CouiRadioButton
import com.itos.coui.scroll.couiVerticalScroll
import com.itos.coui.search.SearchBar as CouiSearchBar
import com.itos.coui.search.rememberCouiSearchBarState
import com.itos.coui.segmentbutton.SegmentedControl as CouiSegmentedControl
import com.itos.coui.shape.CouiShape
import com.itos.coui.sheet.BottomSheet as CouiBottomSheet
import com.itos.coui.sheet.CouiSheetButton
import com.itos.coui.sheet.CouiSheetDefaults
import com.itos.coui.switch.Switch as CouiSwitch
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.theme.CouiTheme
import com.itos.coui.topappbar.CouiTopAppBarDefaults
import com.itos.coui.topappbar.TopAppBar as CouiTopAppBar
import top.yukonga.miuix.kmp.basic.BasicComponent as MiuixBasicComponent
import top.yukonga.miuix.kmp.basic.Button as MiuixButton
import top.yukonga.miuix.kmp.basic.ButtonDefaults as MiuixButtonDefaults
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.CardDefaults as MiuixCardDefaults
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator as MiuixCircularProgressIndicator
import top.yukonga.miuix.kmp.basic.DropdownArrowEndAction
import top.yukonga.miuix.kmp.basic.DropdownImpl
import top.yukonga.miuix.kmp.basic.FloatingActionButton as MiuixFloatingActionButton
import top.yukonga.miuix.kmp.basic.IconButton as MiuixIconButton
import top.yukonga.miuix.kmp.basic.InputField as MiuixInputField
import top.yukonga.miuix.kmp.basic.ListPopupColumn
import top.yukonga.miuix.kmp.basic.NavigationBar as MiuixNavigationBar
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.NavigationBarItem as MiuixNavigationBarItem
import top.yukonga.miuix.kmp.basic.PopupPositionProvider
import top.yukonga.miuix.kmp.basic.RadioButton as MiuixRadioButton
import top.yukonga.miuix.kmp.basic.Scaffold as MiuixScaffold
import top.yukonga.miuix.kmp.basic.SmallTitle as MiuixSmallTitle
import top.yukonga.miuix.kmp.basic.ScrollBehavior as MiuixTopAppBarScrollBehavior
import top.yukonga.miuix.kmp.basic.SmallTopAppBar as MiuixSmallTopAppBar
import top.yukonga.miuix.kmp.basic.Switch as MiuixSwitch
import top.yukonga.miuix.kmp.basic.TabRowWithContour as MiuixTabRowWithContour
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.basic.TextButton as MiuixTextButton
import top.yukonga.miuix.kmp.basic.TextField as MiuixTextField
import top.yukonga.miuix.kmp.basic.TopAppBar as MiuixTopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Next
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import top.yukonga.miuix.kmp.window.WindowBottomSheet
import top.yukonga.miuix.kmp.window.WindowDialog
import top.yukonga.miuix.kmp.window.WindowListPopup
import org.cf0x.konamiku.data.CouiMaterialStyle
import org.cf0x.konamiku.data.DesignSystem
import org.cf0x.konamiku.ui.theme.AppTokens
import org.cf0x.konamiku.ui.theme.DsIcons
import org.cf0x.konamiku.ui.theme.KonamikuSpacing
import org.cf0x.konamiku.ui.theme.LocalCouiMaterialStyle
import org.cf0x.konamiku.ui.theme.LocalDesignSystem
import org.cf0x.konamiku.ui.theme.LocalExpressiveMode
import org.cf0x.konamiku.ui.theme.LocalMiuixDarkTheme
import kotlin.math.roundToInt

val LocalOuterBottomPadding = compositionLocalOf { 0.dp }

/** Position of a list item within a COUI [Group] to apply native 2dp edge padding. */
enum class DsItemPosition { Single, First, Middle, Last }

val LocalDsItemPosition = compositionLocalOf { DsItemPosition.Single }

/** True inside [DsBottomSheet] content, whose window already insets content horizontally. */
private val LocalDsInSheet = staticCompositionLocalOf { false }

@Immutable
data class DsNavItem(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val selected: Boolean,
    val onClick: () -> Unit
)

@Immutable
data class DsNavAction(
    val icon: ImageVector,
    val contentDescription: String,
    val visible: Boolean = true,
    val onClick: () -> Unit
)

@Immutable
data class DsChipTab(
    val key: Any,
    val label: String,
    val icon: (@Composable () -> Unit)? = null
)

@Composable
fun DsScaffold(
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    snackbarHost: @Composable () -> Unit = {},
    floatingActionButton: (@Composable () -> Unit)? = null,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    contentWindowInsets: WindowInsets = WindowInsets(0),
    content: @Composable (PaddingValues) -> Unit
) {
    when (LocalDesignSystem.current) {
        DesignSystem.MATERIAL_YOU -> {
            Scaffold(
                modifier = modifier,
                topBar = topBar,
                bottomBar = bottomBar,
                snackbarHost = snackbarHost,
                floatingActionButton = floatingActionButton ?: {},
                containerColor = containerColor,
                contentWindowInsets = contentWindowInsets,
                content = content
            )
        }
        DesignSystem.COUI -> CouiDsScaffold(
            modifier = modifier,
            topBar = topBar,
            bottomBar = bottomBar,
            snackbarHost = snackbarHost,
            floatingActionButton = floatingActionButton,
            contentWindowInsets = contentWindowInsets,
            content = content
        )
        DesignSystem.MIUIX -> {
            MiuixScaffold(
                modifier = modifier,
                topBar = topBar,
                bottomBar = bottomBar,
                floatingActionButton = floatingActionButton ?: {},
                snackbarHost = snackbarHost,
                containerColor = MiuixTheme.colorScheme.surface,
                contentWindowInsets = contentWindowInsets,
                content = content
            )
        }
    }
}

/** Bars a nested COUI [DsScaffold] hands to the enclosing one; see [CouiDsScaffold]. */
@Stable
private class CouiNestedBars {
    var topBar: @Composable () -> Unit by mutableStateOf({})
    var floatingActionButton: (@Composable () -> Unit)? by mutableStateOf(null)

    /** Horizontal span of the nested scaffold in root coordinates; width 0 until placed. */
    var left by mutableFloatStateOf(0f)
    var width by mutableIntStateOf(0)
}

@Stable
private class CouiScaffoldHost {
    val nested = mutableStateListOf<CouiNestedBars>()

    /** Root x of the host body, which shares its origin with the bar slots. */
    var bodyLeft by mutableFloatStateOf(0f)
}

private class CouiHostScope(val host: CouiScaffoldHost, val contentPadding: PaddingValues)

private val LocalCouiHostScope = staticCompositionLocalOf<CouiHostScope?> { null }

/**
 * COUI's Scaffold records its whole body into an offscreen backdrop layer for its bars, so a
 * screen scaffold nested in the navigation scaffold re-rendered a second full-window layer on
 * every frame. Only the outermost COUI scaffold is a real Scaffold: a nested one registers its
 * top bar and FAB there (the most recently entered screen owns the slots) and lays out its
 * content with the outer scaffold's padding, so the bars sample a single backdrop source. The
 * hosted bars keep the nested scaffold's horizontal span, e.g. beside a navigation rail.
 */
@Composable
private fun CouiDsScaffold(
    modifier: Modifier,
    topBar: @Composable () -> Unit,
    bottomBar: @Composable () -> Unit,
    snackbarHost: @Composable () -> Unit,
    floatingActionButton: (@Composable () -> Unit)?,
    contentWindowInsets: WindowInsets,
    content: @Composable (PaddingValues) -> Unit
) {
    val scope = LocalCouiHostScope.current
    if (scope != null) {
        val bars = remember { CouiNestedBars() }
        SideEffect {
            bars.topBar = topBar
            bars.floatingActionButton = floatingActionButton
        }
        DisposableEffect(scope.host) {
            scope.host.nested += bars
            onDispose { scope.host.nested -= bars }
        }
        CouiScaffoldBody(
            modifier = modifier.onGloballyPositioned {
                bars.left = it.positionInRoot().x
                bars.width = it.size.width
            },
            padding = scope.contentPadding,
            snackbarHost = snackbarHost,
            content = content
        )
        return
    }

    val host = remember { CouiScaffoldHost() }
    val hosted = host.nested.lastOrNull()
    val hostedFab = hosted?.floatingActionButton
    CouiScaffold(
        modifier = modifier,
        topBar = if (hosted != null) {
            { CouiHostedSpan(hosted, host) { hosted.topBar() } }
        } else {
            topBar
        },
        bottomBar = bottomBar,
        containerColor = CouiTheme.colorScheme.background,
        windowInsets = contentWindowInsets,
        floatingActionButton = when {
            hostedFab != null -> {
                { CouiHostedSpan(hosted, host) { hostedFab() } }
            }
            hosted == null && floatingActionButton != null -> {
                { floatingActionButton() }
            }
            else -> null
        },
        content = { innerPadding ->
            val hostScope = remember(host, innerPadding) { CouiHostScope(host, innerPadding) }
            CompositionLocalProvider(LocalCouiHostScope provides hostScope) {
                CouiScaffoldBody(
                    modifier = Modifier.onGloballyPositioned { host.bodyLeft = it.positionInRoot().x },
                    padding = innerPadding,
                    snackbarHost = snackbarHost,
                    content = content
                )
            }
        }
    )
}

/** Lays a hosted bar over the nested scaffold's horizontal span; full width until it is placed. */
@Composable
private fun CouiHostedSpan(
    bars: CouiNestedBars,
    host: CouiScaffoldHost,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier.layout { measurable, constraints ->
            val width = bars.width.coerceAtMost(constraints.maxWidth)
            if (width <= 0) {
                val placeable = measurable.measure(constraints)
                layout(placeable.width, placeable.height) { placeable.place(0, 0) }
            } else {
                val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
                layout(constraints.maxWidth, placeable.height) {
                    placeable.place((bars.left - host.bodyLeft).roundToInt(), 0)
                }
            }
        }
    ) {
        content()
    }
}

@Composable
private fun CouiScaffoldBody(
    modifier: Modifier,
    padding: PaddingValues,
    snackbarHost: @Composable () -> Unit,
    content: @Composable (PaddingValues) -> Unit
) {
    Box(modifier = modifier.fillMaxSize()) {
        content(padding)
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = padding.calculateBottomPadding())
        ) {
            snackbarHost()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DsTopAppBar(
    title: String,
    modifier: Modifier = Modifier,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    windowInsets: WindowInsets? = null,
    scrollBehavior: MiuixTopAppBarScrollBehavior? = null
) {
    when (LocalDesignSystem.current) {
        DesignSystem.MATERIAL_YOU -> {
            TopAppBar(
                modifier = modifier,
                title = { Text(text = title) },
                navigationIcon = navigationIcon,
                actions = actions,
                windowInsets = windowInsets ?: TopAppBarDefaults.windowInsets,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
        DesignSystem.COUI -> {
            CouiTopAppBar(
                modifier = modifier,
                title = {
                    CouiText(
                        text = title,
                        kind = CouiTextKind.TopBar,
                        textAlign = TextAlign.Start
                    )
                },
                navigationIcon = navigationIcon,
                actions = actions,
                colors = CouiTopAppBarDefaults.colors(
                    backgroundColor = CouiTheme.colorScheme.background,
                    dark = CouiTheme.isDark
                ),
                windowInsets = windowInsets ?: CouiTopAppBarDefaults.windowInsets
            )
        }
        DesignSystem.MIUIX -> {
            if (scrollBehavior != null) {
                MiuixTopAppBar(
                    title = title,
                    modifier = modifier,
                    color = MiuixTheme.colorScheme.surface,
                    navigationIcon = navigationIcon,
                    actions = actions,
                    scrollBehavior = scrollBehavior,
                    defaultWindowInsetsPadding = windowInsets == null
                )
            } else {
                MiuixSmallTopAppBar(
                    title = title,
                    modifier = modifier,
                    color = MiuixTheme.colorScheme.surface,
                    navigationIcon = navigationIcon,
                    actions = actions,
                    defaultWindowInsetsPadding = windowInsets == null
                )
            }
        }
    }
}

/**
 * Scroll behavior for a collapsing [DsTopAppBar]. Only MIUIX collapses its large title;
 * other design systems keep their fixed bars and get null.
 */
@Composable
fun rememberDsTopAppBarScrollBehavior(): MiuixTopAppBarScrollBehavior? =
    if (LocalDesignSystem.current == DesignSystem.MIUIX) MiuixScrollBehavior() else null

/**
 * Page-level scroll wiring for MIUIX, following the miuix sample pages: scroll-end haptics,
 * the HyperOS overscroll (fed into the top bar so its large title stretches with the page)
 * and nested scrolling that collapses the large title. The scrollable this modifies must
 * disable its own overscroll effect. No-op for other design systems.
 */
@Composable
fun Modifier.dsPageScroll(topBarScrollBehavior: MiuixTopAppBarScrollBehavior? = null): Modifier {
    if (LocalDesignSystem.current != DesignSystem.MIUIX) return this
    val barState = topBarScrollBehavior?.state
    val onOffsetChanged: ((Float) -> Unit)? = remember(barState) {
        barState?.let { state -> { offset: Float -> state.overscrollOffset = offset } }
    }
    return this
        .scrollEndHaptic()
        .overScrollVertical(onOffsetChanged = onOffsetChanged)
        .then(
            if (topBarScrollBehavior != null) {
                Modifier.nestedScroll(topBarScrollBehavior.nestedScrollConnection)
            } else {
                Modifier
            }
        )
}

@Composable
fun DsNavigationBar(
    items: List<DsNavItem>,
    modifier: Modifier = Modifier,
    action: DsNavAction? = null,
    leftAction: DsNavAction? = null
) {
    when (LocalDesignSystem.current) {
        DesignSystem.MATERIAL_YOU -> {
            NavigationBar(
                modifier = modifier,
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            ) {
                items.forEach { item ->
                    NavigationBarItem(
                        selected = item.selected,
                        onClick = item.onClick,
                        icon = {
                            Icon(
                                imageVector = if (item.selected) item.selectedIcon else item.unselectedIcon,
                                contentDescription = item.label
                            )
                        },
                        label = {
                            Text(text = item.label, style = MaterialTheme.typography.labelMedium)
                        }
                    )
                }
            }
        }
        DesignSystem.COUI -> {
            if (items.isEmpty()) return
            val dark = CouiTheme.isDark
            val materialStyle = LocalCouiMaterialStyle.current
            val navMaterial = if (materialStyle == CouiMaterialStyle.SOLID) {
                val navSurface = CouiTheme.colorSchemeFor(dark).surface
                remember(dark, navSurface) {
                    CouiFloatingMaterial(
                        firstColor = navSurface,
                        firstBlendMode = AndroidBlendMode.SRC_OVER,
                        secondColor = Color.Transparent,
                        secondBlendMode = AndroidBlendMode.SRC_OVER,
                        blurRadius = 0f,
                        edgeAlpha = if (dark) 0.16f else 0.08f,
                        innerGlowAlpha = 0f,
                        themeTint = Color.Transparent,
                    )
                }
            } else {
                CouiNavigationBarDefaults.material(dark)
            }
            val solidActionStyle = if (materialStyle == CouiMaterialStyle.SOLID) {
                CouiNavigationBarDefaults.transparentActionStyle(dark, navMaterial)
            } else null
            val selectedIndex = items.indexOfFirst { it.selected }.coerceAtLeast(0)
            CouiNavigationBar(
                modifier = modifier,
                items = items.map { item ->
                    CouiNavigationItem(
                        title = item.label,
                        icon = item.unselectedIcon,
                        selectedIcon = item.selectedIcon
                    )
                },
                selectedIndex = selectedIndex,
                material = navMaterial,
                leftAction = leftAction?.let { act ->
                    CouiNavigationBarAction(
                        icon = act.icon,
                        contentDescription = act.contentDescription,
                        onClick = act.onClick,
                        visible = act.visible,
                        style = solidActionStyle
                    )
                },
                rightAction = action?.let { act ->
                    CouiNavigationBarAction(
                        icon = act.icon,
                        contentDescription = act.contentDescription,
                        onClick = act.onClick,
                        visible = act.visible,
                        style = solidActionStyle
                    )
                },
                onSelection = { idx -> items.getOrNull(idx)?.onClick?.invoke() }
            )
        }
        DesignSystem.MIUIX -> {
            if (items.isEmpty()) return
            MiuixNavigationBar(
                modifier = modifier,
                showDivider = true
            ) {
                items.forEach { item ->
                    MiuixNavigationBarItem(
                        selected = item.selected,
                        onClick = item.onClick,
                        icon = if (item.selected) item.selectedIcon else item.unselectedIcon,
                        label = item.label
                    )
                }
            }
        }
    }
}

@Composable
fun DsSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onDragCheckedChange: ((Boolean) -> Unit)? = onCheckedChange
) {
    when (LocalDesignSystem.current) {
        DesignSystem.MATERIAL_YOU -> {
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = modifier,
                enabled = enabled
            )
        }
        DesignSystem.COUI -> {
            CouiSwitch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                onDragCheckedChange = onDragCheckedChange,
                modifier = modifier,
                enabled = enabled
            )
        }
        DesignSystem.MIUIX -> {
            MiuixSwitch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = modifier,
                enabled = enabled
            )
        }
    }
}

@Composable
fun DsFloatingActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    when (LocalDesignSystem.current) {
        DesignSystem.MATERIAL_YOU -> {
            FloatingActionButton(
                onClick = onClick,
                modifier = modifier,
                shape = AppTokens.shapes.iconBadge,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                content = content
            )
        }
        DesignSystem.COUI -> {
            val solidMaterial = if (LocalCouiMaterialStyle.current == CouiMaterialStyle.SOLID) {
                val accent = CouiTheme.colorScheme.controlAccent
                remember(accent) {
                    CouiFloatingMaterial(
                        firstColor = accent,
                        firstBlendMode = AndroidBlendMode.SRC_OVER,
                        secondColor = Color.Transparent,
                        secondBlendMode = AndroidBlendMode.SRC_OVER,
                        blurRadius = 0f,
                        edgeAlpha = 0f,
                        innerGlowAlpha = 0f,
                        themeTint = Color.Transparent,
                    )
                }
            } else null
            CouiFab(
                onClick = onClick,
                modifier = modifier,
                material = solidMaterial,
                content = content
            )
        }
        DesignSystem.MIUIX -> {
            MiuixFloatingActionButton(
                onClick = onClick,
                modifier = modifier,
                containerColor = MiuixTheme.colorScheme.primary
            ) {
                CompositionLocalProvider(LocalContentColor provides MiuixTheme.colorScheme.onPrimary) {
                    content()
                }
            }
        }
    }
}

enum class DsTextKind {
    Title,
    Body,
    Summary,
    Label
}

@Composable
fun DsText(
    text: String,
    modifier: Modifier = Modifier,
    kind: DsTextKind = DsTextKind.Body,
    color: Color = Color.Unspecified,
    textAlign: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE
) {
    when (LocalDesignSystem.current) {
        DesignSystem.MATERIAL_YOU -> {
            val style = when (kind) {
                DsTextKind.Title -> MaterialTheme.typography.titleMedium
                DsTextKind.Body -> MaterialTheme.typography.bodyMedium
                DsTextKind.Summary -> MaterialTheme.typography.bodySmall
                DsTextKind.Label -> MaterialTheme.typography.labelMedium
            }
            Text(
                text = text,
                modifier = modifier,
                style = style,
                color = color,
                textAlign = textAlign,
                maxLines = maxLines,
                overflow = TextOverflow.Ellipsis
            )
        }
        DesignSystem.COUI -> {
            val couiKind = when (kind) {
                DsTextKind.Title -> CouiTextKind.ItemTitle
                DsTextKind.Body -> CouiTextKind.ItemValue
                DsTextKind.Summary -> CouiTextKind.ItemSummary
                DsTextKind.Label -> CouiTextKind.GroupTitle
            }
            val resolvedColor = if (color == Color.Unspecified) {
                when (kind) {
                    DsTextKind.Title -> CouiTheme.colorScheme.onSurface
                    DsTextKind.Body -> CouiTheme.colorScheme.onSurface
                    DsTextKind.Summary, DsTextKind.Label -> CouiTheme.colorScheme.onSurfaceVariant
                }
            } else color
            CouiText(
                modifier = modifier,
                text = text,
                kind = couiKind,
                color = resolvedColor,
                textAlign = textAlign ?: TextAlign.Start,
                maxLines = maxLines
            )
        }
        DesignSystem.MIUIX -> {
            val style = when (kind) {
                DsTextKind.Title -> MiuixTheme.textStyles.headline2
                DsTextKind.Body -> MiuixTheme.textStyles.body1
                DsTextKind.Summary -> MiuixTheme.textStyles.body2
                DsTextKind.Label -> MiuixTheme.textStyles.footnote1
            }
            val resolvedColor = if (color == Color.Unspecified) {
                when (kind) {
                    DsTextKind.Title, DsTextKind.Body -> MiuixTheme.colorScheme.onSurface
                    DsTextKind.Summary, DsTextKind.Label -> MiuixTheme.colorScheme.onSurfaceVariantSummary
                }
            } else color
            MiuixText(
                text = text,
                modifier = modifier,
                style = style,
                color = resolvedColor,
                textAlign = textAlign,
                maxLines = maxLines,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun DsGroup(
    modifier: Modifier = Modifier,
    title: String? = null,
    footer: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    when (LocalDesignSystem.current) {
        DesignSystem.MATERIAL_YOU -> {
            Column(modifier = modifier.fillMaxWidth()) {
                if (title != null) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(
                            horizontal = KonamikuSpacing.xs,
                            vertical = KonamikuSpacing.xs
                        )
                    )
                }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = AppTokens.shapes.card,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    )
                ) {
                    Column(modifier = Modifier.fillMaxWidth(), content = content)
                }
                if (footer != null) {
                    Text(
                        text = footer,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(
                            horizontal = KonamikuSpacing.xs,
                            vertical = KonamikuSpacing.xs
                        )
                    )
                }
            }
        }
        DesignSystem.COUI -> {
            CouiGroup(
                modifier = modifier.couiCardLayer(),
                title = title,
                footer = footer,
                colors = CouiPageDefaults.themeColors(),
                content = content
            )
        }
        DesignSystem.MIUIX -> {
            // Sheets already inset their content, so groups there drop the page gutter and
            // use the card color of the miuix bottom-sheet sample.
            val inSheet = LocalDsInSheet.current
            val cardMargin = if (inSheet) 0.dp else 12.dp
            val textMargin = cardMargin + 16.dp
            Column(modifier = modifier.fillMaxWidth()) {
                if (!title.isNullOrEmpty()) {
                    MiuixSmallTitle(
                        text = title,
                        insideMargin = PaddingValues(horizontal = textMargin, vertical = 8.dp)
                    )
                }
                MiuixCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = cardMargin),
                    colors = if (inSheet && LocalMiuixDarkTheme.current && !MiuixTheme.isDynamicColor) {
                        MiuixCardDefaults.defaultColors(color = MiuixTheme.colorScheme.secondaryContainer)
                    } else {
                        MiuixCardDefaults.defaultColors()
                    },
                    content = content
                )
                if (!footer.isNullOrEmpty()) {
                    MiuixText(
                        text = footer,
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.padding(horizontal = textMargin, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun DsItem(
    title: String,
    modifier: Modifier = Modifier,
    summary: String? = null,
    icon: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    showArrow: Boolean = false,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null
) {
    when (LocalDesignSystem.current) {
        DesignSystem.MATERIAL_YOU -> {
            Row(
                modifier = modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 56.dp)
                    .then(
                        if (onClick != null) {
                            Modifier.clickable(enabled = enabled, onClick = onClick)
                        } else {
                            Modifier
                        }
                    )
                    .graphicsLayer { alpha = if (enabled) 1f else 0.38f }
                    .padding(horizontal = KonamikuSpacing.lg, vertical = KonamikuSpacing.md),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (icon != null) {
                    Box(modifier = Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                        icon()
                    }
                    Spacer(modifier = Modifier.width(KonamikuSpacing.md))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (summary != null) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (trailing != null) {
                    Spacer(modifier = Modifier.width(KonamikuSpacing.sm))
                    trailing()
                }
                if (showArrow) {
                    Spacer(modifier = Modifier.width(KonamikuSpacing.xs))
                    Icon(
                        imageVector = DsIcons.chevronRight(),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        DesignSystem.COUI -> {
            val pos = LocalDsItemPosition.current
            val topPad = CouiPageDefaults.contentPadding + if (pos == DsItemPosition.First) 2.dp else 0.dp
            val bottomPad = CouiPageDefaults.contentPadding + if (pos == DsItemPosition.Last) 2.dp else 0.dp
            val minH = if (pos == DsItemPosition.First || pos == DsItemPosition.Last) {
                CouiPageDefaults.rowMinHeight + 2.dp
            } else {
                CouiPageDefaults.rowMinHeight
            }
            CouiItem(
                modifier = modifier.defaultMinSize(minHeight = minH),
                icon = icon?.let { iconContent ->
                    {
                        CompositionLocalProvider(
                            LocalContentColor provides if (enabled) {
                                CouiTheme.colorScheme.accent
                            } else {
                                CouiTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                            }
                        ) {
                            iconContent()
                        }
                    }
                },
                title = {
                    CouiText(
                        text = title,
                        kind = CouiTextKind.ItemTitle,
                        color = if (enabled) {
                            CouiTheme.colorScheme.onSurface
                        } else {
                            CouiTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                        }
                    )
                },
                summary = summary?.let { text ->
                    {
                        CouiText(
                            text = text,
                            kind = CouiTextKind.ItemSummary,
                            color = if (enabled) {
                                CouiTheme.colorScheme.onSurfaceVariant
                            } else {
                                CouiTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                            }
                        )
                    }
                },
                onClick = onClick,
                enabled = enabled,
                contentPadding = PaddingValues(
                    start = CouiPageDefaults.rowPadding,
                    top = topPad,
                    end = CouiPageDefaults.rowPadding,
                    bottom = bottomPad
                ),
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        trailing?.invoke()
                        if (showArrow) {
                            if (trailing != null) {
                                Spacer(modifier = Modifier.width(KonamikuSpacing.xs))
                            }
                            Icon(
                                imageVector = DsIcons.chevronRight(),
                                contentDescription = null,
                                tint = CouiTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            )
        }
        DesignSystem.MIUIX -> {
            MiuixBasicComponent(
                modifier = modifier,
                title = title,
                summary = summary,
                startAction = icon?.let { iconContent ->
                    {
                        // BasicComponent adds its own 8dp gap after the start action.
                        Box(
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .size(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CompositionLocalProvider(
                                LocalContentColor provides if (enabled) {
                                    MiuixTheme.colorScheme.onBackground
                                } else {
                                    MiuixTheme.colorScheme.disabledOnSurface
                                }
                            ) {
                                iconContent()
                            }
                        }
                    }
                },
                endActions = {
                    trailing?.invoke()
                    if (showArrow) {
                        if (trailing != null) {
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        MiuixArrowIcon(enabled = enabled, modifier = Modifier.align(Alignment.CenterVertically))
                    }
                },
                onClick = onClick,
                enabled = enabled
            )
        }
    }
}

/** Trailing arrow with the glyph, weight and box of miuix ArrowPreference's end action. */
@Composable
internal fun MiuixArrowIcon(enabled: Boolean = true, modifier: Modifier = Modifier) {
    Icon(
        painter = rememberSymbolPainter(MiuixIcons.Symbol.Next, weight = SymbolWeights.Light),
        contentDescription = null,
        tint = if (enabled) {
            MiuixTheme.colorScheme.onSurfaceVariantActions
        } else {
            MiuixTheme.colorScheme.disabledOnSecondaryVariant
        },
        modifier = modifier
            .size(width = 10.dp, height = 16.dp)
            .wrapContentSize(unbounded = true)
            .size(width = 12.dp, height = 32.dp)
    )
}

@Composable
fun DsDivider(
    modifier: Modifier = Modifier,
    hasLeadingIcon: Boolean = false,
    startIndent: Dp = Dp.Unspecified
) {
    when (LocalDesignSystem.current) {
        DesignSystem.MATERIAL_YOU -> {
            val resolvedIndent = if (startIndent != Dp.Unspecified) {
                startIndent
            } else if (hasLeadingIcon) {
                52.dp
            } else {
                0.dp
            }
            HorizontalDivider(
                modifier = modifier.padding(start = resolvedIndent),
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            )
        }
        DesignSystem.COUI -> {
            val resolvedIndent = if (startIndent != Dp.Unspecified) {
                startIndent
            } else if (hasLeadingIcon) {
                CouiPageDefaults.rowPadding + CouiPageDefaults.iconSize + CouiPageDefaults.iconSpacing
            } else {
                CouiPageDefaults.rowPadding
            }
            CouiDivider(
                modifier = modifier,
                startIndent = resolvedIndent
            )
        }
        // HyperOS grouped cards separate rows by spacing only, without divider lines.
        DesignSystem.MIUIX -> Unit
    }
}

@Composable
fun DsRadioButton(
    selected: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    when (LocalDesignSystem.current) {
        DesignSystem.MATERIAL_YOU -> {
            RadioButton(
                selected = selected,
                onClick = null,
                modifier = modifier,
                enabled = enabled
            )
        }
        DesignSystem.COUI -> {
            CouiRadioButton(
                modifier = modifier,
                selected = selected,
                enabled = enabled
            )
        }
        DesignSystem.MIUIX -> {
            MiuixRadioButton(
                selected = selected,
                onClick = null,
                modifier = modifier,
                enabled = enabled
            )
        }
    }
}

@Composable
fun DsSegmentedControl(
    items: List<String>,
    selectedIndex: Int,
    onSelectionChanged: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return
    when (LocalDesignSystem.current) {
        DesignSystem.MATERIAL_YOU -> {
            SingleChoiceSegmentedButtonRow(modifier = modifier) {
                items.forEachIndexed { index, label ->
                    SegmentedButton(
                        selected = index == selectedIndex,
                        onClick = { onSelectionChanged(index) },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = items.size)
                    ) {
                        Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
        DesignSystem.COUI -> {
            CouiSegmentedControl(
                modifier = modifier,
                labels = items,
                selectedIndex = selectedIndex,
                onSelected = onSelectionChanged
            )
        }
        DesignSystem.MIUIX -> {
            MiuixTabRowWithContour(
                tabs = items,
                selectedTabIndex = selectedIndex,
                onTabSelected = onSelectionChanged,
                modifier = modifier
            )
        }
    }
}

@Composable
fun DsProgressIndicator(
    progress: Float,
    modifier: Modifier = Modifier
) {
    when (LocalDesignSystem.current) {
        DesignSystem.MATERIAL_YOU -> {
            CircularProgressIndicator(
                progress = { progress },
                modifier = modifier
            )
        }
        DesignSystem.COUI -> {
            ConicGlowProgressBar(
                modifier = modifier,
                progress = progress,
                playing = true
            )
        }
        DesignSystem.MIUIX -> {
            MiuixCircularProgressIndicator(
                progress = { progress },
                modifier = modifier
            )
        }
    }
}

@Composable
internal fun rememberCouiDialogMaterialAndBackdrop(): Pair<CouiDialogMaterial?, CouiBackdrop?> {
    val style = LocalCouiMaterialStyle.current
    val backdrop = rememberCouiWindowBackdrop()
    val dark = CouiTheme.isDark
    return if (style != CouiMaterialStyle.SOLID && backdrop != null && CouiDialogDefaults.isMaterialSupported()) {
        remember(dark) { CouiDialogDefaults.material(dark) } to backdrop
    } else {
        null to null
    }
}

@Composable
internal fun rememberCouiSheetMaterialAndBackdrop(): Pair<CouiDialogMaterial?, CouiBackdrop?> {
    val style = LocalCouiMaterialStyle.current
    val backdrop = rememberCouiWindowBackdrop()
    val dark = CouiTheme.isDark
    return if (style != CouiMaterialStyle.SOLID && backdrop != null && CouiDialogDefaults.isMaterialSupported()) {
        remember(dark) { CouiSheetDefaults.material(dark) } to backdrop
    } else {
        null to null
    }
}

@Composable
fun DsAlertDialog(
    visible: Boolean,
    onDismissRequest: () -> Unit,
    confirmText: String,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    message: String? = null,
    confirmEnabled: Boolean = true,
    isDestructive: Boolean = false,
    dismissText: String? = null,
    onDismiss: (() -> Unit)? = null,
    content: (@Composable ColumnScope.() -> Unit)? = null
) {
    val designSystem = LocalDesignSystem.current
    // MIUIX keeps its window composed while hidden so it can play the exit animation.
    if (!visible && designSystem != DesignSystem.MIUIX) return
    when (designSystem) {
        DesignSystem.MATERIAL_YOU -> {
            AlertDialog(
                onDismissRequest = onDismissRequest,
                modifier = modifier,
                shape = AppTokens.shapes.panel,
                title = title?.let { { Text(it) } },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(KonamikuSpacing.sm)) {
                        if (message != null) {
                            Text(message)
                        }
                        content?.invoke(this)
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = onConfirm,
                        enabled = confirmEnabled,
                        colors = if (isDestructive) {
                            ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                        } else {
                            ButtonDefaults.textButtonColors()
                        }
                    ) {
                        Text(confirmText)
                    }
                },
                dismissButton = dismissText?.let { text ->
                    {
                        TextButton(onClick = onDismiss ?: onDismissRequest) {
                            Text(text)
                        }
                    }
                }
            )
        }
        DesignSystem.COUI -> {
            val (dialogMaterial, windowBackdrop) = rememberCouiDialogMaterialAndBackdrop()
            val dark = CouiTheme.isDark
            val destructiveColor = CouiDialogDefaults.themeColors(dark).destructive
            CouiDialog(
                modifier = modifier,
                onDismissRequest = onDismissRequest,
                title = title,
                message = message,
                material = dialogMaterial,
                backdrop = windowBackdrop,
                confirmAction = CouiDialogAction(
                    text = confirmText,
                    onClick = onConfirm,
                    enabled = confirmEnabled,
                    style = if (isDestructive) CouiDialogActionStyle.Secondary else CouiDialogActionStyle.Primary,
                    colors = if (isDestructive) {
                        CouiButtonDefaults.secondaryColors(dark).copy(
                            content = destructiveColor,
                            disabledContent = destructiveColor.copy(alpha = 0.38f)
                        )
                    } else {
                        null
                    }
                ),
                dismissAction = dismissText?.let { text ->
                    CouiDialogAction(
                        text = text,
                        onClick = onDismiss ?: onDismissRequest,
                        style = CouiDialogActionStyle.Secondary
                    )
                },
                content = {
                    if (content != null) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    horizontal = CouiDialogDefaults.contentPadding,
                                    vertical = KonamikuSpacing.xs
                                ),
                            verticalArrangement = Arrangement.spacedBy(KonamikuSpacing.sm),
                            content = content
                        )
                    }
                }
            )
        }
        DesignSystem.MIUIX -> {
            WindowDialog(
                show = visible,
                modifier = modifier,
                title = title,
                summary = message,
                onDismissRequest = onDismissRequest
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(KonamikuSpacing.md)) {
                    content?.invoke(this)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (dismissText != null) {
                            MiuixTextButton(
                                text = dismissText,
                                onClick = onDismiss ?: onDismissRequest,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        MiuixTextButton(
                            text = confirmText,
                            onClick = onConfirm,
                            enabled = confirmEnabled,
                            colors = if (isDestructive) {
                                MiuixButtonDefaults.textButtonColors(
                                    color = MiuixTheme.colorScheme.error,
                                    textColor = MiuixTheme.colorScheme.onError
                                )
                            } else {
                                MiuixButtonDefaults.textButtonColorsPrimary()
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Single-line text input dialog. [inputFilter] maps every proposed text to the accepted
 * text, or null to reject the edit; it runs before [onValueChange] in every design system.
 */
@Composable
fun DsInputDialog(
    visible: Boolean,
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    onDismissRequest: () -> Unit,
    title: String,
    confirmText: String,
    onConfirm: () -> Unit,
    dismissText: String,
    modifier: Modifier = Modifier,
    onDismiss: () -> Unit = onDismissRequest,
    message: String? = null,
    placeholder: String? = null,
    confirmEnabled: Boolean = true,
    inputFilter: ((String) -> String?)? = null
) {
    val designSystem = LocalDesignSystem.current
    // MIUIX keeps its window composed while hidden so it can play the exit animation.
    if (!visible && designSystem != DesignSystem.MIUIX) return
    when (designSystem) {
        DesignSystem.MATERIAL_YOU -> {
            AlertDialog(
                onDismissRequest = onDismissRequest,
                modifier = modifier,
                shape = AppTokens.shapes.panel,
                title = { Text(title) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(KonamikuSpacing.sm)) {
                        if (message != null) {
                            Text(message)
                        }
                        OutlinedTextField(
                            value = value,
                            onValueChange = { next ->
                                val filter = inputFilter
                                if (filter == null) {
                                    onValueChange(next)
                                } else {
                                    filter(next.text)?.let { onValueChange(next.copy(text = it)) }
                                }
                            },
                            placeholder = placeholder?.let { { Text(it) } },
                            singleLine = true,
                            shape = AppTokens.shapes.control,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = onConfirm, enabled = confirmEnabled) {
                        Text(confirmText)
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss) {
                        Text(dismissText)
                    }
                }
            )
        }
        DesignSystem.COUI -> {
            val (dialogMaterial, windowBackdrop) = rememberCouiDialogMaterialAndBackdrop()
            val state = rememberDsInputState(visible, value, onValueChange)
            CouiInputDialog(
                modifier = modifier,
                state = state,
                onDismissRequest = onDismissRequest,
                title = title,
                message = message,
                placeholder = placeholder,
                material = dialogMaterial,
                backdrop = windowBackdrop,
                inputTransformation = rememberDsInputTransformation(inputFilter),
                confirmAction = CouiDialogAction(
                    text = confirmText,
                    onClick = onConfirm,
                    enabled = confirmEnabled,
                    style = CouiDialogActionStyle.Primary
                ),
                dismissAction = CouiDialogAction(
                    text = dismissText,
                    onClick = onDismiss,
                    style = CouiDialogActionStyle.Secondary
                )
            )
        }
        DesignSystem.MIUIX -> {
            val state = rememberDsInputState(visible, value, onValueChange)
            WindowDialog(
                show = visible,
                modifier = modifier,
                title = title,
                summary = message,
                onDismissRequest = onDismissRequest
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(KonamikuSpacing.md)) {
                    MiuixTextField(
                        state = state,
                        label = placeholder ?: "",
                        useLabelAsPlaceholder = true,
                        inputTransformation = rememberDsInputTransformation(inputFilter),
                        lineLimits = TextFieldLineLimits.SingleLine,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MiuixTextButton(
                            text = dismissText,
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f)
                        )
                        MiuixTextButton(
                            text = confirmText,
                            onClick = onConfirm,
                            enabled = confirmEnabled,
                            colors = MiuixButtonDefaults.textButtonColorsPrimary(),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Text buffer of a [DsInputDialog]: a fresh [TextFieldState] per opening (callers seed [value]
 * when they open the dialog) whose edits are reported through [onValueChange].
 */
@Composable
private fun rememberDsInputState(
    visible: Boolean,
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit
): TextFieldState {
    val currentValue by rememberUpdatedState(value)
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val state = remember(visible) { TextFieldState(value.text, TextRange(value.text.length)) }
    LaunchedEffect(state) {
        snapshotFlow { state.text.toString() }.collect { text ->
            if (text != currentValue.text) {
                currentOnValueChange(TextFieldValue(text, TextRange(text.length)))
            }
        }
    }
    return state
}

/**
 * Applies a [DsInputDialog] input filter inside the text field's own edit, so rejected or
 * rewritten input never reaches the buffer, however fast it arrives.
 */
@Composable
private fun rememberDsInputTransformation(inputFilter: ((String) -> String?)?): InputTransformation {
    val currentFilter by rememberUpdatedState(inputFilter)
    return remember {
        InputTransformation {
            val filter = currentFilter ?: return@InputTransformation
            val proposed = asCharSequence().toString()
            val accepted = filter(proposed)
            if (accepted == null) {
                revertAllChanges()
            } else if (accepted != proposed) {
                val cursor = selection.end
                replace(0, length, accepted)
                placeCursorBeforeCharAt(cursor.coerceAtMost(length))
            }
        }
    }
}

/** Expressive morphing card surface; remains a clean crisp M3 card when expressive mode is off. */
@Composable
fun DsMorphCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isActive: Boolean = false,
    baseCorner: Dp = 24.dp,
    activeCorner: Dp = 28.dp,
    containerColor: Color? = null,
    border: BorderStroke? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val motion = AppTokens.motion
    val isCoui = LocalDesignSystem.current == DesignSystem.COUI
    val isExpressive = !isCoui && LocalExpressiveMode.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val targetCorner = when {
        isExpressive && isPressed -> (baseCorner - 8.dp).coerceAtLeast(12.dp)
        isExpressive && isActive -> activeCorner
        isExpressive -> baseCorner
        else -> 12.dp
    }
    val cornerRadius by animateDpAsState(
        targetValue = targetCorner,
        animationSpec = motion.fast(),
        label = "morph_corner"
    )
    val scale by animateFloatAsState(
        targetValue = if (isExpressive && isPressed && !motion.reduceMotion) 0.98f else 1f,
        animationSpec = motion.fast(),
        label = "morph_scale"
    )
    val resolvedColor = containerColor ?: if (isCoui) {
        CouiTheme.colorScheme.card
    } else {
        if (isActive) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        }
    }
    val animatedColor by animateColorAsState(
        targetValue = resolvedColor,
        animationSpec = motion.medium(),
        label = "morph_color"
    )
    val resolvedBorder = border ?: when {
        isCoui && isActive -> BorderStroke(1.dp, CouiTheme.colorScheme.accent.copy(alpha = 0.55f))
        isCoui -> BorderStroke(0.5.dp, CouiTheme.colorScheme.outlineVariant)
        isExpressive && isActive -> BorderStroke(1.25.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
        else -> null
    }

    val shape = if (isCoui) CouiShape(cornerRadius) else RoundedCornerShape(cornerRadius)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        onClick = onClick,
        interactionSource = interactionSource,
        shape = shape,
        color = animatedColor,
        border = resolvedBorder,
        tonalElevation = if (isActive && !isCoui && !isExpressive) 2.dp else 0.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth(), content = content)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DsBottomSheet(
    visible: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    confirmText: String? = null,
    onConfirm: (() -> Unit)? = null,
    confirmEnabled: Boolean = true,
    dismissText: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    when (LocalDesignSystem.current) {
        DesignSystem.MATERIAL_YOU -> {
            if (!visible) return
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = onDismissRequest,
                sheetState = sheetState,
                modifier = modifier,
                shape = AppTokens.shapes.panel,
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = KonamikuSpacing.lg)
                        .padding(bottom = KonamikuSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(KonamikuSpacing.md)
                ) {
                    if (!title.isNullOrBlank()) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                    content()
                    if (confirmText != null || dismissText != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (dismissText != null) {
                                DsButton(
                                    text = dismissText,
                                    onClick = onDismissRequest,
                                    style = DsButtonStyle.Text
                                )
                            }
                            if (confirmText != null && onConfirm != null) {
                                Spacer(Modifier.width(KonamikuSpacing.sm))
                                DsButton(
                                    text = confirmText,
                                    onClick = onConfirm,
                                    enabled = confirmEnabled,
                                    style = DsButtonStyle.Primary
                                )
                            }
                        }
                    }
                }
            }
        }
        DesignSystem.COUI -> {
            val (sheetMaterial, windowBackdrop) = rememberCouiSheetMaterialAndBackdrop()
            val showState = remember { mutableStateOf(visible) }
            showState.value = visible
            CouiBottomSheet(
                modifier = modifier,
                visible = showState,
                onDismissRequest = onDismissRequest,
                material = sheetMaterial,
                backdrop = windowBackdrop,
                titleContent = title?.let { text ->
                    {
                        CouiText(
                            text = text,
                            kind = CouiTextKind.SheetTitle
                        )
                    }
                },
                leadingButton = dismissText?.let { text ->
                    CouiSheetButton(
                        onClick = onDismissRequest,
                        label = text
                    )
                },
                trailingButton = if (confirmText != null && onConfirm != null) {
                    CouiSheetButton(
                        onClick = onConfirm,
                        label = confirmText,
                        enabled = confirmEnabled
                    )
                } else null
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = KonamikuSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(KonamikuSpacing.md),
                    content = content
                )
            }
        }
        DesignSystem.MIUIX -> {
            WindowBottomSheet(
                show = visible,
                modifier = modifier,
                title = title,
                onDismissRequest = onDismissRequest,
                startAction = dismissText?.let { text ->
                    {
                        MiuixIconButton(onClick = onDismissRequest) {
                            Icon(
                                imageVector = DsIcons.close(),
                                contentDescription = text,
                                tint = MiuixTheme.colorScheme.onBackground
                            )
                        }
                    }
                },
                endAction = if (confirmText != null && onConfirm != null) {
                    {
                        MiuixIconButton(
                            onClick = onConfirm,
                            enabled = confirmEnabled
                        ) {
                            Icon(
                                imageVector = DsIcons.check(),
                                contentDescription = confirmText,
                                tint = if (confirmEnabled) {
                                    MiuixTheme.colorScheme.primary
                                } else {
                                    MiuixTheme.colorScheme.disabledOnSurface
                                }
                            )
                        }
                    }
                } else null
            ) {
                // WindowBottomSheet caps its height but does not scroll; large fonts or small
                // windows would otherwise clip the lower rows.
                CompositionLocalProvider(LocalDsInSheet provides true) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .scrollEndHaptic()
                            .verticalScroll(rememberScrollState())
                            .navigationBarsPadding()
                            .padding(bottom = KonamikuSpacing.lg),
                        verticalArrangement = Arrangement.spacedBy(KonamikuSpacing.md),
                        content = content
                    )
                }
            }
        }
    }
}

@Composable
fun DsChipTabRow(
    items: List<DsChipTab>,
    selectedKey: Any?,
    onSelected: (Any) -> Unit,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return
    when (LocalDesignSystem.current) {
        DesignSystem.MATERIAL_YOU -> {
            val motion = AppTokens.motion
            val isExpressive = LocalExpressiveMode.current
            Row(
                modifier = modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(KonamikuSpacing.xs),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEach { item ->
                    val selected = item.key == selectedKey
                    val bgColor by animateColorAsState(
                        targetValue = if (selected) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        animationSpec = motion.fast(),
                        label = "chip_bg"
                    )
                    val corner by animateDpAsState(
                        targetValue = when {
                            isExpressive && selected -> 20.dp
                            isExpressive -> 12.dp
                            else -> 8.dp
                        },
                        animationSpec = motion.fast(),
                        label = "chip_corner"
                    )
                    Surface(
                        modifier = Modifier.weight(if (isExpressive && selected) 1.15f else 1f),
                        onClick = { onSelected(item.key) },
                        shape = RoundedCornerShape(corner),
                        color = bgColor
                    ) {
                        Row(
                            modifier = Modifier.padding(
                                horizontal = KonamikuSpacing.sm,
                                vertical = KonamikuSpacing.sm
                            ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            item.icon?.let {
                                it()
                                Spacer(Modifier.width(6.dp))
                            }
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
        DesignSystem.COUI -> {
            val backdrop = rememberCouiBackdrop()
            Row(
                modifier = modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(KonamikuSpacing.xs),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEach { item ->
                    CouiChipTab(
                        modifier = Modifier.weight(1f),
                        selected = item.key == selectedKey,
                        onClick = { onSelected(item.key) },
                        label = item.label,
                        backdrop = backdrop,
                        icon = item.icon
                    )
                }
            }
        }
        DesignSystem.MIUIX -> {
            val selectedIndex = items.indexOfFirst { it.key == selectedKey }.coerceAtLeast(0)
            MiuixTabRowWithContour(
                tabs = items.map { it.label },
                selectedTabIndex = selectedIndex,
                onTabSelected = { idx -> items.getOrNull(idx)?.let { onSelected(it.key) } },
                modifier = modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun Modifier.dsVerticalScroll(
    state: ScrollState = rememberScrollState(),
    enabled: Boolean = true,
    topBarScrollBehavior: MiuixTopAppBarScrollBehavior? = null
): Modifier = when (LocalDesignSystem.current) {
    DesignSystem.COUI -> this.couiVerticalScroll(state = state, enabled = enabled)
    DesignSystem.MIUIX -> this
        .dsPageScroll(topBarScrollBehavior)
        .verticalScroll(state = state, overscrollEffect = null, enabled = enabled)
    DesignSystem.MATERIAL_YOU -> this.verticalScroll(state = state, enabled = enabled)
}

private val CouiCardLayer = Modifier.graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }

/**
 * Puts a scrolling COUI card that clips to a smooth-corner [CouiShape] into its own layer; apply
 * it outside the clip. Skia rasterizes an anti-aliased path clip on the CPU and uploads it again
 * whenever the card moves on screen, up to ~1 ms of RenderThread time per visible card on every
 * scrolled frame. Inside the layer the clip stays in layer space, so scrolling only recomposites
 * the cached card.
 */
fun Modifier.couiCardLayer(): Modifier = this then CouiCardLayer

@Composable
fun Modifier.dsClickable(
    enabled: Boolean = true,
    shape: Shape = AppTokens.shapes.control,
    spotlightPreset: SpotlightPreset = SpotlightPreset.OpaqueMedium1,
    onClick: () -> Unit
): Modifier {
    val isCoui = LocalDesignSystem.current == DesignSystem.COUI
    return if (isCoui) {
        val (spotlightModifier, drawSpotlight) = rememberCouiSpotlight(
            interactive = enabled,
            preset = spotlightPreset,
            dark = CouiTheme.isDark
        )
        this
            .clip(shape)
            .then(spotlightModifier)
            .drawWithContent {
                drawContent()
                drawSpotlight?.invoke(this)
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = enabled,
                onClick = onClick
            )
    } else {
        this
            .clip(shape)
            .clickable(enabled = enabled, onClick = onClick)
    }
}

@Composable
fun DsDropdownButton(
    options: List<String>,
    selectedIndex: Int,
    onOptionSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    if (options.isEmpty()) return
    val currentLabel = options.getOrNull(selectedIndex) ?: options.first()
    var expanded by remember { mutableStateOf(false) }

    when (LocalDesignSystem.current) {
        DesignSystem.MATERIAL_YOU -> {
            Box(modifier = modifier) {
                OutlinedButton(
                    onClick = { expanded = true },
                    enabled = enabled,
                    shape = AppTokens.shapes.control
                ) {
                    Text(currentLabel)
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = DsIcons.chevronDown(),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false }
                ) {
                    options.forEachIndexed { index, label ->
                        DropdownMenuItem(
                            text = { Text(label) },
                            onClick = {
                                expanded = false
                                onOptionSelected(index)
                            }
                        )
                    }
                }
            }
        }
        DesignSystem.COUI -> {
            val anchor = rememberCouiMenuAnchor()
            Box(modifier = modifier) {
                Row(
                    modifier = Modifier
                        .couiMenuAnchor(anchor)
                        .dsClickable(
                            enabled = enabled,
                            shape = CouiShape(10.dp),
                            spotlightPreset = SpotlightPreset.OpaqueSmall1
                        ) {
                            anchor.open { expanded = true }
                        }
                        .padding(vertical = 6.dp, horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    CouiText(
                        text = currentLabel,
                        kind = CouiTextKind.ItemValue,
                        color = CouiTheme.colorScheme.onSurfaceVariant
                    )
                    Icon(
                        imageVector = DsIcons.chevronDown(),
                        contentDescription = null,
                        tint = CouiTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
                CouiMenu(
                    items = options.mapIndexed { index, label ->
                        CouiMenuItem(
                            value = index,
                            text = label,
                            selected = index == selectedIndex
                        )
                    },
                    expanded = expanded,
                    onDismissRequest = { expanded = false },
                    onItemClick = { item ->
                        expanded = false
                        onOptionSelected(item.value)
                    },
                    anchor = anchor
                )
            }
        }
        DesignSystem.MIUIX -> {
            Box(modifier = modifier) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(enabled = enabled) { expanded = true }
                        .padding(vertical = 6.dp, horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    MiuixText(
                        text = currentLabel,
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    DropdownArrowEndAction(
                        actionColor = MiuixTheme.colorScheme.onSurfaceVariantActions
                    )
                }
                WindowListPopup(
                    show = expanded,
                    alignment = PopupPositionProvider.Align.TopEnd,
                    onDismissRequest = { expanded = false }
                ) {
                    ListPopupColumn {
                        options.forEachIndexed { index, label ->
                            DropdownImpl(
                                text = label,
                                optionSize = options.size,
                                isSelected = index == selectedIndex,
                                index = index,
                                onSelectedIndexChange = {
                                    expanded = false
                                    onOptionSelected(it)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DsSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    cancelText: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    when (LocalDesignSystem.current) {
        DesignSystem.MATERIAL_YOU -> {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = modifier.fillMaxWidth(),
                placeholder = { Text(placeholder) },
                leadingIcon = {
                    Icon(
                        imageVector = DsIcons.search(),
                        contentDescription = null
                    )
                },
                trailingIcon = {
                    IconButton(
                        onClick = {
                            if (query.isNotEmpty()) {
                                onQueryChange("")
                            } else {
                                onClose()
                            }
                        }
                    ) {
                        Icon(
                            imageVector = DsIcons.close(),
                            contentDescription = cancelText
                        )
                    }
                },
                singleLine = true,
                shape = AppTokens.shapes.card
            )
        }
        DesignSystem.COUI -> {
            val backdrop = rememberCouiBackdrop()
            val searchState = rememberCouiSearchBarState(expanded = true)
            CouiSearchBar(
                modifier = modifier.fillMaxWidth(),
                state = searchState,
                query = query,
                onQueryChange = onQueryChange,
                onExpandedChange = { expanded ->
                    if (!expanded) {
                        onQueryChange("")
                        onClose()
                    }
                },
                placeholder = placeholder,
                cancelText = cancelText,
                clearDescription = cancelText,
                backdrop = backdrop
            )
        }
        DesignSystem.MIUIX -> {
            Row(
                modifier = modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MiuixInputField(
                    query = query,
                    onQueryChange = onQueryChange,
                    onSearch = {},
                    expanded = true,
                    onExpandedChange = { exp ->
                        if (!exp) {
                            onQueryChange("")
                            onClose()
                        }
                    },
                    label = placeholder,
                    leadingIcon = {
                        Icon(
                            imageVector = DsIcons.search(),
                            contentDescription = null,
                            tint = MiuixTheme.colorScheme.onSurfaceContainerHigh,
                            modifier = Modifier
                                .padding(start = 12.dp, end = 8.dp)
                                .size(18.dp)
                        )
                    },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            MiuixIconButton(onClick = { onQueryChange("") }) {
                                Icon(
                                    imageVector = DsIcons.close(),
                                    contentDescription = cancelText,
                                    tint = MiuixTheme.colorScheme.onSurfaceContainerHigh,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
                MiuixText(
                    text = cancelText,
                    style = MiuixTheme.textStyles.body1,
                    color = MiuixTheme.colorScheme.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            onQueryChange("")
                            onClose()
                        }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                )
            }
        }
    }
}

enum class DsButtonStyle { Primary, Secondary, Text }

@Composable
fun DsButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    style: DsButtonStyle = DsButtonStyle.Primary,
    icon: ImageVector? = null,
    accentColor: Color? = null
) {
    when (LocalDesignSystem.current) {
        DesignSystem.MATERIAL_YOU -> {
            val content: @Composable RowScope.() -> Unit = {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                }
                Text(text = text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            when (style) {
                DsButtonStyle.Primary -> Button(
                    onClick = onClick,
                    modifier = modifier,
                    enabled = enabled,
                    shape = AppTokens.shapes.button,
                    content = content
                )
                DsButtonStyle.Secondary -> FilledTonalButton(
                    onClick = onClick,
                    modifier = modifier,
                    enabled = enabled,
                    shape = AppTokens.shapes.button,
                    content = content
                )
                DsButtonStyle.Text -> TextButton(
                    onClick = onClick,
                    modifier = modifier,
                    enabled = enabled,
                    shape = AppTokens.shapes.button,
                    content = content
                )
            }
        }
        DesignSystem.COUI -> {
            val couiStyle = when (style) {
                DsButtonStyle.Primary -> CouiButtonStyle.Primary
                DsButtonStyle.Secondary -> CouiButtonStyle.Secondary
                DsButtonStyle.Text -> CouiButtonStyle.Transparent
            }
            val colors = when {
                accentColor != null && style == DsButtonStyle.Primary ->
                    CouiButtonDefaults.primaryColors(accentColor)
                accentColor != null && style == DsButtonStyle.Secondary ->
                    CouiButtonDefaults.secondaryColors().copy(
                        content = accentColor,
                        disabledContent = accentColor.copy(alpha = 0.38f)
                    )
                accentColor != null && style == DsButtonStyle.Text ->
                    CouiButtonDefaults.transparentColors().copy(
                        content = accentColor,
                        disabledContent = accentColor.copy(alpha = 0.38f)
                    )
                style == DsButtonStyle.Primary -> CouiButtonDefaults.primaryColors()
                style == DsButtonStyle.Secondary -> CouiButtonDefaults.secondaryColors()
                else -> CouiButtonDefaults.transparentColors()
            }
            val minWidth = if (style == DsButtonStyle.Text) 56.dp else 80.dp
            CouiButton(
                modifier = modifier.widthIn(min = minWidth),
                text = text,
                onClick = onClick,
                enabled = enabled,
                style = couiStyle,
                colors = colors
            )
        }
        DesignSystem.MIUIX -> {
            val contentTint = when (style) {
                DsButtonStyle.Primary -> MiuixTheme.colorScheme.onPrimary
                DsButtonStyle.Secondary -> accentColor ?: MiuixTheme.colorScheme.onSecondaryContainer
                DsButtonStyle.Text -> accentColor ?: MiuixTheme.colorScheme.primary
            }
            val colors = when (style) {
                DsButtonStyle.Primary -> if (accentColor != null) {
                    MiuixButtonDefaults.buttonColorsPrimary(color = accentColor)
                } else {
                    MiuixButtonDefaults.buttonColorsPrimary()
                }
                DsButtonStyle.Secondary -> if (accentColor != null) {
                    MiuixButtonDefaults.buttonColors(contentColor = accentColor)
                } else {
                    MiuixButtonDefaults.buttonColors()
                }
                DsButtonStyle.Text -> MiuixButtonDefaults.buttonColors(
                    color = Color.Transparent,
                    disabledColor = Color.Transparent,
                    contentColor = contentTint,
                    disabledContentColor = contentTint.copy(alpha = 0.38f)
                )
            }
            MiuixButton(
                onClick = onClick,
                modifier = modifier,
                enabled = enabled,
                colors = colors
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (enabled) contentTint else contentTint.copy(alpha = 0.38f),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                }
                MiuixText(
                    text = text,
                    style = MiuixTheme.textStyles.button,
                    color = if (enabled) contentTint else contentTint.copy(alpha = 0.38f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
