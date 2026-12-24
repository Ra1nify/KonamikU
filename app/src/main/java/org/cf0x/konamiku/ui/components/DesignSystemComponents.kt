package org.cf0x.konamiku.ui.components

import android.graphics.BlendMode as AndroidBlendMode
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CheckableDropdownMenuItem
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.ListItem
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.SheetValue
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.rememberSearchBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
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
import com.itos.coui.layout.Footer as CouiFooter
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
import com.itos.coui.progressbar.ProgressBar as CouiProgressBar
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
import org.cf0x.konamiku.data.CouiColorMode
import org.cf0x.konamiku.data.CouiMaterialStyle
import org.cf0x.konamiku.data.DesignSystem
import org.cf0x.konamiku.ui.theme.AppTokens
import org.cf0x.konamiku.ui.theme.DsIcons
import org.cf0x.konamiku.ui.theme.KonamikuSpacing
import org.cf0x.konamiku.ui.theme.LocalCouiColorMode
import org.cf0x.konamiku.ui.theme.LocalCouiMaterialStyle
import org.cf0x.konamiku.ui.theme.LocalDesignSystem
import kotlin.math.roundToInt

val LocalOuterBottomPadding = compositionLocalOf { 0.dp }

/** Position of a list item within a COUI [Group] to apply native 2dp edge padding. */
enum class DsItemPosition { Single, First, Middle, Last }

val LocalDsItemPosition = compositionLocalOf { DsItemPosition.Single }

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

/**
 * Material 3 or COUI-Kit Scaffold. Under COUI-Kit, a DsScaffold inside another one hands its
 * [topBar] and [floatingActionButton] to the outer scaffold and lays out its content with the
 * outer scaffold's padding; its own [bottomBar] and [contentWindowInsets] are not used, so a
 * screen inside the navigation scaffold cannot have a bottom bar. See [CouiDsScaffold].
 */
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
        DesignSystem.MATERIAL_YOU_EXPRESSIVE -> {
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
    }
}

/**
 * Whether the screen around a [DsScaffold] is its navigator's current destination. A navigator
 * that keeps a leaving screen composed until its exit transition ends provides it per screen:
 * a screen re-entered before then keeps its earlier place among the nested COUI scaffolds, and
 * this lets it take the outer bars back anyway. See [CouiDsScaffold].
 */
val LocalDsScreenIsCurrent = staticCompositionLocalOf<() -> Boolean> { { true } }

/** Bars a nested COUI [DsScaffold] hands to the enclosing one; see [CouiDsScaffold]. */
@Stable
private class CouiNestedBars {
    var topBar: @Composable () -> Unit by mutableStateOf({})
    var floatingActionButton: (@Composable () -> Unit)? by mutableStateOf(null)
    var isCurrent: () -> Boolean by mutableStateOf({ true })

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
 * top bar and FAB there and lays out its content with the outer scaffold's padding, so the bars
 * sample a single backdrop source. The slots belong to the most recently entered screen that is
 * current ([LocalDsScreenIsCurrent]), else to the most recently entered one. The hosted bars
 * keep the nested scaffold's horizontal span, e.g. beside a navigation rail.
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
        val isCurrent = LocalDsScreenIsCurrent.current
        SideEffect {
            bars.topBar = topBar
            bars.floatingActionButton = floatingActionButton
            bars.isCurrent = isCurrent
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
    val hosted = host.nested.lastOrNull { it.isCurrent() } ?: host.nested.lastOrNull()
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
                { CouiHostedSpan(hosted, host) { CouiFabSlot(hostedFab) } }
            }
            hosted == null && floatingActionButton != null -> {
                { CouiFabSlot(floatingActionButton) }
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

/**
 * COUI's Scaffold gives the FAB slot its padded body area and leaves placement to the host, so
 * an unaligned FAB sat in the top start corner. Place it like Material 3's Scaffold does:
 * bottom end, 16dp from the edges.
 */
@Composable
private fun CouiFabSlot(floatingActionButton: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(KonamikuSpacing.lg),
        contentAlignment = Alignment.BottomEnd
    ) {
        floatingActionButton()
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DsTopAppBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    windowInsets: WindowInsets? = null,
    scrollBehavior: TopAppBarScrollBehavior? = null
) {
    when (LocalDesignSystem.current) {
        DesignSystem.MATERIAL_YOU_EXPRESSIVE -> {
            LargeFlexibleTopAppBar(
                modifier = modifier,
                title = { Text(text = title) },
                subtitle = subtitle?.let { sub -> { Text(text = sub) } },
                navigationIcon = navigationIcon,
                actions = actions,
                windowInsets = windowInsets ?: TopAppBarDefaults.windowInsets,
                scrollBehavior = scrollBehavior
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
    }
}

@Composable
fun DsNavigationBar(
    items: List<DsNavItem>,
    modifier: Modifier = Modifier,
    action: DsNavAction? = null,
    leftAction: DsNavAction? = null
) {
    when (LocalDesignSystem.current) {
        DesignSystem.MATERIAL_YOU_EXPRESSIVE -> {
            ShortNavigationBar(
                modifier = modifier
            ) {
                items.forEach { item ->
                    ShortNavigationBarItem(
                        selected = item.selected,
                        onClick = item.onClick,
                        icon = {
                            Icon(
                                imageVector = if (item.selected) item.selectedIcon else item.unselectedIcon,
                                contentDescription = item.label
                            )
                        },
                        label = {
                            Text(text = item.label)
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
                selectedColor = if (LocalCouiColorMode.current == CouiColorMode.ACCENT) {
                    CouiTheme.colorScheme.accent
                } else {
                    Color.Unspecified
                },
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
        DesignSystem.MATERIAL_YOU_EXPRESSIVE -> {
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
    }
}

@Composable
fun DsFloatingActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    when (LocalDesignSystem.current) {
        DesignSystem.MATERIAL_YOU_EXPRESSIVE -> {
            FloatingActionButton(
                onClick = onClick,
                modifier = modifier,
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
        DesignSystem.MATERIAL_YOU_EXPRESSIVE -> {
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
        DesignSystem.MATERIAL_YOU_EXPRESSIVE -> {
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
                    modifier = Modifier.fillMaxWidth()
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
            // COUI-Kit's Group, except that the card is masked instead of path-clipped.
            val colors = CouiPageDefaults.themeColors()
            val topSpacing = if (title.isNullOrEmpty()) {
                CouiPageDefaults.groupSpacing
            } else {
                CouiPageDefaults.categoryTopSpacing
            }
            Column(modifier = modifier.fillMaxWidth().padding(top = topSpacing)) {
                if (!title.isNullOrEmpty()) {
                    Row(
                        modifier = Modifier
                            .padding(horizontal = 32.dp, vertical = 8.dp)
                            .heightIn(min = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CouiText(
                            text = title,
                            kind = CouiTextKind.GroupTitle,
                            color = colors.summary,
                            textAlign = TextAlign.Start,
                            modifier = Modifier.weight(1f).semantics { heading() }
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .padding(horizontal = CouiPageDefaults.horizontalMargin)
                        .fillMaxWidth()
                        .couiShapeMask(CouiPageDefaults.shape)
                        .background(colors.card),
                    content = content
                )
                if (!footer.isNullOrEmpty()) {
                    CouiFooter(text = footer, color = colors.summary)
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
        DesignSystem.MATERIAL_YOU_EXPRESSIVE -> {
            val rowModifier = modifier
                .fillMaxWidth()
                .then(
                    if (onClick != null) {
                        Modifier.clickable(enabled = enabled, onClick = onClick)
                    } else {
                        Modifier
                    }
                )
                .graphicsLayer { alpha = if (enabled) 1f else 0.38f }
            ListItem(
                modifier = rowModifier,
                supportingContent = summary?.let { text -> { Text(text = text) } },
                leadingContent = icon,
                trailingContent = if (trailing != null || showArrow) {
                    {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            trailing?.invoke()
                            if (showArrow) {
                                if (trailing != null) {
                                    Spacer(modifier = Modifier.width(KonamikuSpacing.xs))
                                }
                                Icon(
                                    imageVector = DsIcons.chevronRight(),
                                    contentDescription = null
                                )
                            }
                        }
                    }
                } else null,
                content = { Text(text = title) }
            )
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
    }
}

@Composable
fun DsDivider(
    modifier: Modifier = Modifier,
    hasLeadingIcon: Boolean = false,
    startIndent: Dp = Dp.Unspecified
) {
    when (LocalDesignSystem.current) {
        DesignSystem.MATERIAL_YOU_EXPRESSIVE -> {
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
    }
}

@Composable
fun DsRadioButton(
    selected: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    when (LocalDesignSystem.current) {
        DesignSystem.MATERIAL_YOU_EXPRESSIVE -> {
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
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DsSegmentedControl(
    items: List<String>,
    selectedIndex: Int,
    onSelectionChanged: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return
    when (LocalDesignSystem.current) {
        DesignSystem.MATERIAL_YOU_EXPRESSIVE -> {
            ButtonGroup(
                overflowIndicator = {},
                modifier = modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
            ) {
                items.forEachIndexed { index, label ->
                    customItem(
                        buttonGroupContent = {
                            val shapes = when {
                                items.size == 1 -> ToggleButtonDefaults.shapesFor(ToggleButtonDefaults.MinHeight)
                                index == 0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                index == items.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                            }
                            ToggleButton(
                                checked = index == selectedIndex,
                                onCheckedChange = { onSelectionChanged(index) },
                                modifier = Modifier.weight(1f),
                                shapes = shapes
                            ) {
                                Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        },
                        menuContent = {}
                    )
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
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DsProgressIndicator(
    progress: Float,
    modifier: Modifier = Modifier
) {
    when (LocalDesignSystem.current) {
        DesignSystem.MATERIAL_YOU_EXPRESSIVE -> {
            CircularWavyProgressIndicator(
                progress = { progress },
                modifier = modifier
            )
        }
        DesignSystem.COUI -> {
            CouiProgressBar(
                modifier = modifier,
                progress = progress,
                playing = true,
                showConicLight = true,
                dark = true
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DsLoadingIndicator(modifier: Modifier = Modifier) {
    when (LocalDesignSystem.current) {
        DesignSystem.MATERIAL_YOU_EXPRESSIVE -> LoadingIndicator(modifier = modifier)
        DesignSystem.COUI -> DsProgressIndicator(progress = 0.7f, modifier = modifier)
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
    if (!visible) return
    when (LocalDesignSystem.current) {
        DesignSystem.MATERIAL_YOU_EXPRESSIVE -> {
            AlertDialog(
                onDismissRequest = onDismissRequest,
                modifier = modifier,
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
    }
}

/**
 * Keyboard for hex input. An ASCII layout keeps pinyin IMEs from composing a-f into candidates,
 * and autocorrect stays off so hex strings are committed as typed.
 */
val DsHexKeyboardOptions = KeyboardOptions(
    capitalization = KeyboardCapitalization.Characters,
    autoCorrectEnabled = false,
    keyboardType = KeyboardType.Ascii
)

/**
 * Single-line text input dialog. [inputFilter] maps every proposed text to the accepted
 * text, or null to reject the edit; it runs before [onValueChange] in every design system.
 * [keyboardOptions] configure the IME in every design system. Under COUI-Kit the field takes
 * [value] when the dialog opens and reports each edit with the cursor at its end; changing
 * [value] while the dialog is open does not change the field.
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
    inputFilter: ((String) -> String?)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default
) {
    if (!visible) return
    val state = rememberDsInputState(visible, value, onValueChange)
    val inputTransformation = rememberDsInputTransformation(inputFilter, keyboardOptions)
    when (LocalDesignSystem.current) {
        DesignSystem.MATERIAL_YOU_EXPRESSIVE -> {
            AlertDialog(
                onDismissRequest = onDismissRequest,
                modifier = modifier,
                title = { Text(title) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(KonamikuSpacing.sm)) {
                        if (message != null) {
                            Text(message)
                        }
                        OutlinedTextField(
                            state = state,
                            placeholder = placeholder?.let { { Text(it) } },
                            lineLimits = TextFieldLineLimits.SingleLine,
                            inputTransformation = inputTransformation,
                            keyboardOptions = keyboardOptions,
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
            CouiInputDialog(
                modifier = modifier,
                state = state,
                onDismissRequest = onDismissRequest,
                title = title,
                message = message,
                placeholder = placeholder,
                material = dialogMaterial,
                backdrop = windowBackdrop,
                inputTransformation = inputTransformation,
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
 * rewritten input never reaches the buffer, however fast it arrives. It also carries the
 * dialog's [KeyboardOptions], which the text field merges into its own: COUI-Kit's input
 * dialog has no keyboard options parameter.
 */
@Composable
private fun rememberDsInputTransformation(
    inputFilter: ((String) -> String?)?,
    keyboardOptions: KeyboardOptions
): InputTransformation {
    val currentFilter = rememberUpdatedState(inputFilter)
    return remember(keyboardOptions) { DsInputTransformation(currentFilter, keyboardOptions) }
}

private class DsInputTransformation(
    private val filter: State<((String) -> String?)?>,
    override val keyboardOptions: KeyboardOptions
) : InputTransformation {
    override fun TextFieldBuffer.transformInput() {
        val filter = filter.value ?: return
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
    val interactionSource = remember { MutableInteractionSource() }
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
    val resolvedBorder = border ?: if (isCoui) {
        if (isActive) {
            BorderStroke(1.dp, CouiTheme.colorScheme.accent.copy(alpha = 0.55f))
        } else {
            BorderStroke(0.5.dp, CouiTheme.colorScheme.outlineVariant)
        }
    } else {
        null
    }

    val shape = if (isCoui) {
        val cornerRadius by animateDpAsState(
            targetValue = 12.dp,
            animationSpec = motion.fast(),
            label = "morph_corner"
        )
        CouiShape(cornerRadius)
    } else {
        MaterialTheme.shapes.large
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        onClick = onClick,
        interactionSource = interactionSource,
        shape = shape,
        color = animatedColor,
        border = resolvedBorder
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
        DesignSystem.MATERIAL_YOU_EXPRESSIVE -> {
            if (!visible) return
            val sheetState = rememberBottomSheetState(
                initialValue = SheetValue.Hidden,
                enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
            )
            ModalBottomSheet(
                onDismissRequest = onDismissRequest,
                sheetState = sheetState,
                modifier = modifier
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
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DsChipTabRow(
    items: List<DsChipTab>,
    selectedKey: Any?,
    onSelected: (Any) -> Unit,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return
    when (LocalDesignSystem.current) {
        DesignSystem.MATERIAL_YOU_EXPRESSIVE -> {
            ButtonGroup(
                overflowIndicator = {},
                modifier = modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
            ) {
                items.forEachIndexed { index, item ->
                    customItem(
                        buttonGroupContent = {
                            val shapes = when {
                                items.size == 1 -> ToggleButtonDefaults.shapesFor(ToggleButtonDefaults.MinHeight)
                                index == 0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                index == items.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                            }
                            ToggleButton(
                                checked = item.key == selectedKey,
                                onCheckedChange = { onSelected(item.key) },
                                modifier = Modifier.weight(1f),
                                shapes = shapes
                            ) {
                                item.icon?.let {
                                    it()
                                    Spacer(Modifier.size(ToggleButtonDefaults.IconSpacing))
                                }
                                Text(
                                    text = item.label,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        },
                        menuContent = {}
                    )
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
    }
}

@Composable
fun Modifier.dsVerticalScroll(
    state: ScrollState = rememberScrollState(),
    enabled: Boolean = true
): Modifier = if (LocalDesignSystem.current == DesignSystem.COUI) {
    this.couiVerticalScroll(state = state, enabled = enabled)
} else {
    this.verticalScroll(state = state, enabled = enabled)
}

private val CouiCardLayer = Modifier.graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }

/**
 * Clips to a smooth-corner [CouiShape] without a path clip: the content renders into its own
 * layer, then the four corner areas outside the shape are erased. Skia rasterizes an
 * anti-aliased path clip of the whole card on the CPU and uploads it again whenever the card is
 * redrawn at a new size, on every frame of an expand animation; the corner paths only span the
 * rounded corners. Being a layer, the card also scrolls as a cached texture, like [couiCardLayer].
 */
private fun Modifier.couiShapeMask(shape: Shape): Modifier = this
    .then(CouiCardLayer)
    .drawWithCache {
        val shapePath = Path().apply { addOutline(shape.createOutline(size, layoutDirection, this@drawWithCache)) }
        val quadrant = Size(size.width / 2f, size.height / 2f)
        // One path per quadrant keeps each erased area's bounds at the corner's own size.
        val corners = listOf(
            Offset.Zero,
            Offset(quadrant.width, 0f),
            Offset(0f, quadrant.height),
            Offset(quadrant.width, quadrant.height)
        ).map { origin ->
            val quadrantPath = Path().apply { addRect(Rect(origin, quadrant)) }
            Path.combine(PathOperation.Difference, quadrantPath, shapePath)
        }
        onDrawWithContent {
            drawContent()
            corners.forEach { drawPath(it, Color.Black, blendMode = BlendMode.DstOut) }
        }
    }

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
    shape: Shape = MaterialTheme.shapes.medium,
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

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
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
        DesignSystem.MATERIAL_YOU_EXPRESSIVE -> {
            Box(modifier = modifier) {
                OutlinedButton(
                    onClick = { expanded = true },
                    enabled = enabled
                ) {
                    Text(currentLabel)
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = DsIcons.chevronDown(),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
                DropdownMenuPopup(
                    expanded = expanded,
                    onDismissRequest = { expanded = false }
                ) {
                    DropdownMenuGroup(
                        shapes = MenuDefaults.groupShape(index = 0, count = 1)
                    ) {
                        options.forEachIndexed { index, label ->
                            val isSelected = index == selectedIndex
                            CheckableDropdownMenuItem(
                                checked = isSelected,
                                onCheckedChange = {
                                    expanded = false
                                    onOptionSelected(index)
                                },
                                text = { Text(label) },
                                shapes = MenuDefaults.itemShape(index = index, count = options.size),
                                checkedLeadingIcon = {
                                    Icon(
                                        imageVector = DsIcons.check(),
                                        contentDescription = null
                                    )
                                }
                            )
                        }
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
    }
}

@OptIn(ExperimentalMaterial3Api::class)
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
        DesignSystem.MATERIAL_YOU_EXPRESSIVE -> {
            val state = rememberSyncedTextFieldState(query, onQueryChange)
            val searchBarState = rememberSearchBarState()
            SearchBarDefaults.InputField(
                textFieldState = state,
                searchBarState = searchBarState,
                onSearch = {},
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
                }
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
        DesignSystem.MATERIAL_YOU_EXPRESSIVE -> {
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
                    content = content
                )
                DsButtonStyle.Secondary -> FilledTonalButton(
                    onClick = onClick,
                    modifier = modifier,
                    enabled = enabled,
                    content = content
                )
                DsButtonStyle.Text -> TextButton(
                    onClick = onClick,
                    modifier = modifier,
                    enabled = enabled,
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
                onClick = onClick,
                enabled = enabled,
                style = couiStyle,
                colors = colors
            ) {
                CouiText(
                    text = text,
                    kind = CouiTextKind.Button,
                    color = if (enabled) colors.content else colors.disabledContent
                )
            }
        }
    }
}
