package org.cf0x.konamiku.ui.layout

import android.annotation.SuppressLint
import androidx.activity.ComponentActivity
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import org.cf0x.konamiku.R
import org.cf0x.konamiku.data.AppDataStore
import org.cf0x.konamiku.data.DesignSystem
import org.cf0x.konamiku.data.NavigationMode
import org.cf0x.konamiku.navigation.Screen
import org.cf0x.konamiku.navigation.navDestinations
import com.itos.coui.theme.CouiTheme
import org.cf0x.konamiku.ui.components.DsNavAction
import org.cf0x.konamiku.ui.components.LocalOuterBottomPadding
import org.cf0x.konamiku.ui.theme.DsIcons
import org.cf0x.konamiku.ui.theme.LocalDesignSystem
import org.cf0x.konamiku.ui.components.DsNavItem
import org.cf0x.konamiku.ui.components.DsNavigationBar
import org.cf0x.konamiku.ui.components.DsScaffold
import org.cf0x.konamiku.ui.screens.MainScreen
import org.cf0x.konamiku.ui.screens.SettingScreen
import org.cf0x.konamiku.ui.screens.SetupScreen
import org.cf0x.konamiku.ui.screens.ToolsScreen
import org.cf0x.konamiku.ui.theme.AppTokens
import org.cf0x.konamiku.ui.theme.KonamikuSpacing
import org.cf0x.konamiku.ui.viewmodels.StatusViewModel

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
        containerColor = if (isCoui) CouiTheme.colorScheme.background else MaterialTheme.colorScheme.surface,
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
                NavigationRail(
                    containerColor = if (isCoui) CouiTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceContainer,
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
                        NavigationRailItem(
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
                    composable(Screen.Main.route) {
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
                    composable(Screen.Tools.route) {
                        ToolsScreen()
                    }
                    composable(Screen.Settings.route) {
                        SettingScreen(dataStore = dataStore)
                    }
                }
                }
            }
        }
    }
}
