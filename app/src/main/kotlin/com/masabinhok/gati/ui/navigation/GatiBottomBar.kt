package com.masabinhok.gati.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.TwoWheeler
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavController
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import com.masabinhok.gati.R
import com.masabinhok.gati.core.designsystem.rememberHaptics
import kotlin.reflect.KClass

/** The four tabs at the bottom of the screen. */
enum class TopLevel(
    val route: Any,
    val routeClass: KClass<*>,
    @StringRes val label: Int,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
) {
    HOME(HomeRoute, HomeRoute::class, R.string.tab_home, Icons.Outlined.Home, Icons.Rounded.Home),
    SCOOTY(ScootyRoute, ScootyRoute::class, R.string.tab_scooty, Icons.Outlined.TwoWheeler, Icons.Rounded.TwoWheeler),
    RIDES(RidesRoute, RidesRoute::class, R.string.tab_rides, Icons.Outlined.Explore, Icons.Rounded.Explore),
    ME(MeRoute, MeRoute::class, R.string.tab_me, Icons.Outlined.Person, Icons.Rounded.Person),
}

fun NavDestination.isTopLevel(): Boolean = TopLevel.entries.any { hasRoute(it.routeClass) }

@Composable
fun GatiBottomBar(navController: NavController, current: NavDestination?) {
    val haptics = rememberHaptics()
    NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
        TopLevel.entries.forEach { tab ->
            val selected = current?.hasRoute(tab.routeClass) == true
            NavigationBarItem(
                selected = selected,
                onClick = {
                    if (selected) return@NavigationBarItem
                    haptics.tick()
                    navController.navigate(tab.route) {
                        // Standard tab behaviour: one copy of each tab, and each
                        // tab remembers its scroll position.
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                icon = { Icon(if (selected) tab.selectedIcon else tab.icon, contentDescription = null) },
                label = { Text(stringResource(tab.label)) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            )
        }
    }
}
