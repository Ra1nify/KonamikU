package org.cf0x.konamiku.navigation

sealed class Screen(
    val route: String,
    val label: String
) {
    object Main : Screen(route = "main", label = "Cards")
    object Tools : Screen(route = "tools", label = "Tools")
    object Settings : Screen(route = "settings", label = "Settings")
    object SetupNew : Screen(route = "setup_new", label = "")
}

val navDestinations = listOf(Screen.Main, Screen.Tools, Screen.Settings)