package org.cf0x.konamiku.ui.layout

import android.annotation.SuppressLint
import androidx.activity.ComponentActivity
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.WideNavigationRail
import androidx.compose.material3.WideNavigationRailItem
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.itos.coui.effect.SpotlightPreset
import com.itos.coui.shape.CouiShape
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.theme.CouiTheme
import kotlinx.coroutines.flow.first
import org.cf0x.konamiku.R
import org.cf0x.konamiku.data.AppDataStore
import org.cf0x.konamiku.data.DesignSystem
import org.cf0x.konamiku.data.NavigationMode
import org.cf0x.konamiku.navigation.Screen
import org.cf0x.konamiku.navigation.navDestinations
import org.cf0x.konamiku.ui.components.DsNavAction
import org.cf0x.konamiku.ui.components.DsNavItem
import org.cf0x.konamiku.ui.components.DsNavigationBar
import org.cf0x.konamiku.ui.components.DsScaffold
import org.cf0x.konamiku.ui.components.LocalDsScreenIsCurrent
import org.cf0x.konamiku.ui.components.LocalOuterBottomPadding
import org.cf0x.konamiku.ui.components.dsClickable
import org.cf0x.konamiku.ui.screens.MainScreen
import org.cf0x.konamiku.ui.screens.SettingScreen
import org.cf0x.konamiku.ui.screens.SetupScreen
import org.cf0x.konamiku.ui.screens.ToolsScreen
import org.cf0x.konamiku.ui.theme.AppTokens
import org.cf0x.konamiku.ui.theme.DsIcons
import org.cf0x.konamiku.ui.theme.KonamikuSpacing
import org.cf0x.konamiku.ui.theme.LocalDesignSystem
import org.cf0x.konamiku.ui.viewmodels.StatusViewModel

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@SuppressLint("ConfigurationScreenWidthHeight")
@Composable
fun MainLayout(
    dataStore: AppDataStore,
    navController: NavHostController = rememberNavController()
) {
    val navMode by dataStore.navigationMode.collectAsState(initial = NavigationMode.AUTO)
    val configuration = LocalConfiguration.current
    val statusViewModel: StatusViewModel = viewModel(LocalContext.current as ComponentActivity)
    val isWideScreen = configuration.screenWidthDp >= 600

    val showBottomBar = when (navMode) {
        NavigationMode.AUTO -> !isWideScreen
        NavigationMode.BOTTOM -> true
        NavigationMode.RAIL -> false
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    var setupVersionReady by remember { mutableStateOf(false) }
    var setupVersion by remember { mutableStateOf(-1L) }

    LaunchedEffect(Unit) {
        setupVersion = dataStore.setupVersion.first()
        setupVersionReady = true
    }

    if (!setupVersionReady) return

    val isOobe = currentDestination?.route == Screen.SetupNew.route || setupVersion == -1L
    if (isOobe) {
        SetupScreen(dataStore = dataStore)
        return
    }

    fun navigate(screen: Screen) {
        if (currentDestination?.route == screen.route) return
        navController.navigate(screen.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val labelRes = remember {
        mapOf(
            Screen.Main.route to R.string.nav_cards,
            Screen.Tools.route to R.string.nav_tools,
            Screen.Settings.route to R.string.nav_settings
        )
    }

    val navItems = navDestinations.map { screen ->
        val isSelected =
            currentDestination?.hierarchy?.any { it.route == screen.route } == true
        val label = stringResource(labelRes[screen.route] ?: R.string.app_name)
        val (selIcon, unselIcon) = when (screen) {
            Screen.Main -> DsIcons.navCards(true) to DsIcons.navCards(false)
            Screen.Tools -> DsIcons.navTools(true) to DsIcons.navTools(false)
            Screen.Settings -> DsIcons.navSettings(true) to DsIcons.navSettings(false)
            else -> screen.selectedIcon to screen.unselectedIcon
        }
        DsNavItem(
            label = label,
            selectedIcon = selIcon,
            unselectedIcon = unselIcon,
            selected = isSelected,
            onClick = { navigate(screen) }
        )
    }

    var addCardRequest by remember { mutableIntStateOf(0) }
    var searchToggleRequest by remember { mutableIntStateOf(0) }
    val isOnMain = currentDestination?.hierarchy?.any { it.route == Screen.Main.route } == true
    val isCoui = LocalDesignSystem.current == DesignSystem.COUI

    DsScaffold(
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            if (showBottomBar) {
                DsNavigationBar(
                    items = navItems,
                    leftAction = if (isCoui) {
                        DsNavAction(
                            icon = DsIcons.search(),
                            contentDescription = stringResource(R.string.card_search_title),
                            visible = isOnMain,
                            onClick = { searchToggleRequest++ }
                        )
                    } else null,
                    action = if (isCoui) {
                        DsNavAction(
                            icon = DsIcons.add(),
                            contentDescription = stringResource(R.string.card_add_title),
                            visible = isOnMain,
                            onClick = { addCardRequest++ }
                        )
                    } else null
                )
            }
        }
    ) { outerPadding ->
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.Center
        ) {
            if (!showBottomBar) {
                if (isCoui) {
                    CouiNavigationRail(
                        items = navItems,
                        onNavigate = { idx ->
                            navDestinations.getOrNull(idx)?.let(::navigate)
                        }
                    )
                } else {
                    WideNavigationRail(
                        header = { Spacer(Modifier.height(KonamikuSpacing.sm)) }
                    ) {
                        navDestinations.forEach { screen ->
                            val isSelected =
                                currentDestination?.hierarchy?.any { it.route == screen.route } == true
                            val label = stringResource(labelRes[screen.route] ?: R.string.app_name)
                            val iconVec = when (screen) {
                                Screen.Main -> DsIcons.navCards(isSelected)
                                Screen.Tools -> DsIcons.navTools(isSelected)
                                Screen.Settings -> DsIcons.navSettings(isSelected)
                                else -> if (isSelected) screen.selectedIcon else screen.unselectedIcon
                            }
                            WideNavigationRailItem(
                                railExpanded = false,
                                selected = isSelected,
                                onClick = { navigate(screen) },
                                icon = {
                                    Icon(
                                        imageVector = iconVec,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(text = label, style = MaterialTheme.typography.labelMedium) }
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = KonamikuSpacing.maxContentWidth)
            ) {
                val motion = AppTokens.motion
                CompositionLocalProvider(
                    LocalOuterBottomPadding provides outerPadding.calculateBottomPadding()
                ) {
                    NavHost(
                    navController = navController,
                    startDestination = Screen.Main.route,
                    enterTransition = {
                        fadeIn(motion.medium()) + slideInHorizontally(motion.medium()) { 28 }
                    },
                    exitTransition = {
                        fadeOut(motion.fast()) + slideOutHorizontally(motion.fast()) { -28 }
                    }
                ) {
                    composable(Screen.Main.route) { entry ->
                        NavScreen(entry, { navBackStackEntry }) {
                            MainScreen(
                                dataStore = dataStore,
                                statusViewModel = statusViewModel,
                                addCardTrigger = addCardRequest,
                                searchToggleTrigger = searchToggleRequest,
                                onAddCardConsumed = { addCardRequest = 0 },
                                onSearchToggleConsumed = { searchToggleRequest = 0 },
                                showFloatingFab = !(isCoui && showBottomBar)
                            )
                        }
                    }
                    composable(Screen.Tools.route) { entry ->
                        NavScreen(entry, { navBackStackEntry }) { ToolsScreen() }
                    }
                    composable(Screen.Settings.route) { entry ->
                        NavScreen(entry, { navBackStackEntry }) { SettingScreen(dataStore = dataStore) }
                    }
                }
                }
            }
        }
    }
}

/** Marks [entry]'s screen current while it tops the back stack; see [LocalDsScreenIsCurrent]. */
@Composable
private fun NavScreen(
    entry: NavBackStackEntry,
    currentEntry: () -> NavBackStackEntry?,
    content: @Composable () -> Unit
) {
    val isCurrent = remember(entry) { { currentEntry()?.id == entry.id } }
    CompositionLocalProvider(LocalDsScreenIsCurrent provides isCurrent, content = content)
}

@Composable
private fun CouiNavigationRail(
    items: List<DsNavItem>,
    onNavigate: (Int) -> Unit
) {
    val hairlineWidth = with(LocalDensity.current) { 1f.toDp() }
    Row(modifier = Modifier.fillMaxHeight()) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .width(80.dp)
                .background(CouiTheme.colorScheme.background)
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(
                        WindowInsetsSides.Vertical + WindowInsetsSides.Start
                    )
                )
                .padding(horizontal = KonamikuSpacing.sm, vertical = KonamikuSpacing.md)
                .selectableGroup(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(KonamikuSpacing.sm)
        ) {
            items.forEachIndexed { idx, item ->
                val contentColor = if (item.selected) {
                    CouiTheme.colorScheme.accent
                } else {
                    CouiTheme.colorScheme.onSurfaceVariant
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (item.selected) {
                                Modifier.background(
                                    CouiTheme.colorScheme.accent.copy(alpha = 0.12f),
                                    CouiShape(16.dp)
                                )
                            } else {
                                Modifier
                            }
                        )
                        .dsClickable(
                            shape = CouiShape(16.dp),
                            spotlightPreset = SpotlightPreset.OpaqueSmall1
                        ) { onNavigate(idx) }
                        .semantics { this.selected = item.selected }
                        .padding(vertical = 10.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (item.selected) item.selectedIcon else item.unselectedIcon,
                        contentDescription = item.label,
                        tint = contentColor,
                        modifier = Modifier.size(24.dp)
                    )
                    CouiText(
                        text = item.label,
                        kind = CouiTextKind.GroupTitle,
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(hairlineWidth)
                .background(CouiTheme.colorScheme.outlineVariant)
        )
    }
}
