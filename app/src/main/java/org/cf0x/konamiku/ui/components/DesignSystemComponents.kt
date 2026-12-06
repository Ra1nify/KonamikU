package org.cf0x.konamiku.ui.components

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.itos.coui.backdrop.rememberCouiBackdrop
import com.itos.coui.button.Button as CouiButton
import com.itos.coui.button.CouiButtonDefaults
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.chip.ChipTab as CouiChipTab
import com.itos.coui.chip.ChipTabRow as CouiChipTabRow
import com.itos.coui.chip.CouiChipTabItem
import com.itos.coui.dialog.CouiDialogAction
import com.itos.coui.dialog.CouiDialogActionStyle
import com.itos.coui.dialog.Dialog as CouiDialog
import com.itos.coui.dialog.InputDialog as CouiInputDialog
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
import com.itos.coui.navigation.CouiNavigationBarAction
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
import com.itos.coui.switch.Switch as CouiSwitch
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.theme.CouiTheme
import com.itos.coui.topappbar.CouiTopAppBarDefaults
import com.itos.coui.topappbar.TopAppBar as CouiTopAppBar
import org.cf0x.konamiku.data.DesignSystem
import org.cf0x.konamiku.ui.theme.AppTokens
import org.cf0x.konamiku.ui.theme.DsIcons
import org.cf0x.konamiku.ui.theme.KonamikuSpacing
import org.cf0x.konamiku.ui.theme.LocalDesignSystem

val LocalOuterBottomPadding = compositionLocalOf { 0.dp }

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
        DesignSystem.COUI -> {
            CouiScaffold(
                modifier = modifier,
                topBar = topBar,
                bottomBar = bottomBar,
                containerColor = CouiTheme.colorScheme.background,
                windowInsets = contentWindowInsets,
                floatingActionButton = if (floatingActionButton != null) {
                    { floatingActionButton() }
                } else null,
                content = { innerPadding ->
                    Box(modifier = Modifier.fillMaxSize()) {
                        content(innerPadding)
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = innerPadding.calculateBottomPadding())
                        ) {
                            snackbarHost()
                        }
                    }
                }
            )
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
    windowInsets: WindowInsets? = null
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
        DesignSystem.MATERIAL_YOU -> {
            NavigationBar(
                modifier = modifier,
                containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.92f)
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
                leftAction = leftAction?.let { act ->
                    CouiNavigationBarAction(
                        icon = act.icon,
                        contentDescription = act.contentDescription,
                        onClick = act.onClick,
                        visible = act.visible
                    )
                },
                rightAction = action?.let { act ->
                    CouiNavigationBarAction(
                        icon = act.icon,
                        contentDescription = act.contentDescription,
                        onClick = act.onClick,
                        visible = act.visible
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
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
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
            CouiFab(
                onClick = onClick,
                modifier = modifier,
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
                modifier = modifier,
                title = title,
                footer = footer,
                colors = CouiPageDefaults.themeColors(),
                content = content
            )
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
                    .then(
                        if (onClick != null && enabled) {
                            Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(onClick = onClick)
                        } else {
                            Modifier
                        }
                    )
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
                        color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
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
            CouiItem(
                modifier = modifier,
                icon = icon?.let { iconContent ->
                    {
                        CompositionLocalProvider(LocalContentColor provides CouiTheme.colorScheme.accent) {
                            iconContent()
                        }
                    }
                },
                title = {
                    CouiText(
                        text = title,
                        kind = CouiTextKind.ItemTitle,
                        color = if (enabled) CouiTheme.colorScheme.onSurface else CouiTheme.colorScheme.onSurfaceVariant
                    )
                },
                summary = summary?.let { text ->
                    {
                        CouiText(
                            text = text,
                            kind = CouiTextKind.ItemSummary,
                            color = CouiTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                onClick = onClick,
                enabled = enabled,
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
    startIndent: Dp = 0.dp
) {
    when (LocalDesignSystem.current) {
        DesignSystem.MATERIAL_YOU -> {
            HorizontalDivider(
                modifier = modifier.padding(start = startIndent),
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            )
        }
        DesignSystem.COUI -> {
            CouiDivider(
                modifier = modifier,
                startIndent = startIndent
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
    }
}

@Composable
fun DsAlertDialog(
    onDismissRequest: () -> Unit,
    confirmText: String,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    message: String? = null,
    confirmEnabled: Boolean = true,
    dismissText: String? = null,
    onDismiss: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit = {}
) {
    when (LocalDesignSystem.current) {
        DesignSystem.MATERIAL_YOU -> {
            AlertDialog(
                onDismissRequest = onDismissRequest,
                modifier = modifier,
                title = title?.let { { Text(it) } },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(KonamikuSpacing.sm)) {
                        if (message != null) {
                            Text(message)
                        }
                        content()
                    }
                },
                confirmButton = {
                    TextButton(onClick = onConfirm, enabled = confirmEnabled) {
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
            CouiDialog(
                modifier = modifier,
                onDismissRequest = onDismissRequest,
                title = title,
                message = message,
                confirmAction = CouiDialogAction(
                    text = confirmText,
                    onClick = onConfirm,
                    enabled = confirmEnabled,
                    style = CouiDialogActionStyle.Primary
                ),
                dismissAction = dismissText?.let { text ->
                    CouiDialogAction(
                        text = text,
                        onClick = onDismiss ?: onDismissRequest,
                        style = CouiDialogActionStyle.Secondary
                    )
                },
                content = {
                    Column(
                        modifier = Modifier.padding(
                            horizontal = KonamikuSpacing.md,
                            vertical = KonamikuSpacing.sm
                        ),
                        verticalArrangement = Arrangement.spacedBy(KonamikuSpacing.sm)
                    ) {
                        content()
                    }
                }
            )
        }
    }
}

@Composable
fun DsInputDialog(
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
    confirmEnabled: Boolean = true
) {
    when (LocalDesignSystem.current) {
        DesignSystem.MATERIAL_YOU -> {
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
                            value = value,
                            onValueChange = onValueChange,
                            placeholder = placeholder?.let { { Text(it) } },
                            singleLine = true,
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
            val state = remember(value.text) { TextFieldState(value.text) }
            LaunchedEffect(state.text) {
                onValueChange(TextFieldValue(state.text.toString()))
            }
            CouiInputDialog(
                modifier = modifier,
                state = state,
                onDismissRequest = onDismissRequest,
                clearContentDescription = "Clear",
                title = title,
                message = message,
                placeholder = placeholder,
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

/** Morphable glass-ready card surface with spring press contraction and corner morphing. */
@Composable
fun DsMorphCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isActive: Boolean = false,
    baseCorner: Dp = 18.dp,
    activeCorner: Dp = 26.dp,
    containerColor: Color? = null,
    border: BorderStroke? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val motion = AppTokens.motion
    val isCoui = LocalDesignSystem.current == DesignSystem.COUI
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val targetCorner = when {
        isPressed -> (baseCorner - 6.dp).coerceAtLeast(10.dp)
        isActive -> activeCorner
        else -> baseCorner
    }
    val cornerRadius by animateDpAsState(
        targetValue = targetCorner,
        animationSpec = motion.fast(),
        label = "morph_corner"
    )
    val scale by animateFloatAsState(
        targetValue = if (isPressed && !motion.reduceMotion) 0.978f else 1f,
        animationSpec = motion.fast(),
        label = "morph_scale"
    )
    val resolvedColor = containerColor ?: if (isCoui) {
        if (isActive) {
            CouiTheme.colorScheme.card.copy(alpha = 0.94f)
        } else {
            CouiTheme.colorScheme.card.copy(alpha = 0.82f)
        }
    } else {
        if (isActive) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.90f)
        }
    }
    val animatedColor by animateColorAsState(
        targetValue = resolvedColor,
        animationSpec = motion.medium(),
        label = "morph_color"
    )
    val resolvedBorder = border ?: if (isActive) {
        BorderStroke(
            width = 1.25.dp,
            color = if (isCoui) {
                CouiTheme.colorScheme.accent.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            }
        )
    } else if (isCoui) {
        BorderStroke(
            width = 0.75.dp,
            color = CouiTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
        )
    } else null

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
        tonalElevation = if (isActive && !isCoui) 2.dp else 0.dp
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
                                TextButton(onClick = onDismissRequest) {
                                    Text(dismissText)
                                }
                            }
                            if (confirmText != null && onConfirm != null) {
                                Spacer(Modifier.width(KonamikuSpacing.sm))
                                Button(
                                    onClick = onConfirm,
                                    enabled = confirmEnabled,
                                    shape = AppTokens.shapes.control
                                ) {
                                    Text(confirmText)
                                }
                            }
                        }
                    }
                }
            }
        }
        DesignSystem.COUI -> {
            val showState = remember { mutableStateOf(visible) }
            showState.value = visible
            CouiBottomSheet(
                modifier = modifier,
                visible = showState,
                onDismissRequest = onDismissRequest,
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
                        .padding(horizontal = KonamikuSpacing.lg)
                        .padding(bottom = KonamikuSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(KonamikuSpacing.md),
                    content = content
                )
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
                            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f)
                        },
                        animationSpec = motion.fast(),
                        label = "chip_bg"
                    )
                    val corner by animateDpAsState(
                        targetValue = if (selected) 20.dp else 12.dp,
                        animationSpec = motion.fast(),
                        label = "chip_corner"
                    )
                    Surface(
                        modifier = Modifier.weight(if (selected) 1.15f else 1f),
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
                        kind = CouiTextKind.ItemTitle,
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
                    shape = AppTokens.shapes.control,
                    content = content
                )
                DsButtonStyle.Secondary -> FilledTonalButton(
                    onClick = onClick,
                    modifier = modifier,
                    enabled = enabled,
                    shape = AppTokens.shapes.control,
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
                text = text,
                onClick = onClick,
                enabled = enabled,
                style = couiStyle,
                colors = colors
            )
        }
    }
}
