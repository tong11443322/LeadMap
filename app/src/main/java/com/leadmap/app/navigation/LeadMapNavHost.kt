package com.leadmap.app.navigation

import android.net.Uri
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.leadmap.app.presentation.detail.PlaceDetailScreen
import com.leadmap.app.presentation.discover.MapDiscoveryScreen
import com.leadmap.app.presentation.leads.SavedLeadsScreen
import com.leadmap.app.presentation.settings.ProviderSettingsScreen

sealed class LeadMapRoute(
    val route: String,
    val label: String = "",
    val selectedIcon: ImageVector? = null,
    val unselectedIcon: ImageVector? = null
) {
    data object Discover : LeadMapRoute(
        route = "discover",
        label = "แผนที่",
        selectedIcon = Icons.Rounded.Map,
        unselectedIcon = Icons.Outlined.Map
    )

    data object Leads : LeadMapRoute(
        route = "leads",
        label = "Lead",
        selectedIcon = Icons.Rounded.Bookmark,
        unselectedIcon = Icons.Outlined.BookmarkBorder
    )

    data object Settings : LeadMapRoute(
        route = "settings",
        label = "ผู้ให้บริการ",
        selectedIcon = Icons.Rounded.Tune,
        unselectedIcon = Icons.Outlined.Tune
    )

    data object Detail : LeadMapRoute(route = "detail/{placeId}") {
        fun createRoute(placeId: String): String = "detail/${Uri.encode(placeId)}"
    }

    companion object {
        val topLevelDestinations = listOf(Discover, Leads, Settings)
    }
}

@Composable
fun LeadMapAppShell(
    isExpanded: Boolean,
    savedLeadsCount: Int
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val isTopLevel = LeadMapRoute.topLevelDestinations.any { dest ->
        currentDestination?.hierarchy?.any { it.route == dest.route } == true
    }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val navHostContent: @Composable (Modifier) -> Unit = { modifier ->
        NavHost(
            navController = navController,
            startDestination = LeadMapRoute.Discover.route,
            modifier = modifier,
            enterTransition = { fadeIn(animationSpec = tween(220)) },
            exitTransition = { fadeOut(animationSpec = tween(180)) }
        ) {
            composable(LeadMapRoute.Discover.route) {
                MapDiscoveryScreen(
                    isExpanded = isExpanded,
                    onNavigateToDetail = { id ->
                        navController.navigate(LeadMapRoute.Detail.createRoute(id))
                    },
                    onNavigateToSettings = { navigateTopLevel(LeadMapRoute.Settings.route) }
                )
            }
            composable(LeadMapRoute.Leads.route) {
                SavedLeadsScreen(
                    onNavigateToDetail = { id ->
                        navController.navigate(LeadMapRoute.Detail.createRoute(id))
                    },
                    onNavigateToDiscover = { navigateTopLevel(LeadMapRoute.Discover.route) }
                )
            }
            composable(LeadMapRoute.Settings.route) {
                ProviderSettingsScreen()
            }
            composable(
                route = LeadMapRoute.Detail.route,
                arguments = listOf(navArgument("placeId") { type = NavType.StringType }),
                enterTransition = {
                    slideIntoContainer(
                        AnimatedContentTransitionScope.SlideDirection.Start,
                        animationSpec = tween(280)
                    ) + fadeIn(tween(220))
                },
                exitTransition = {
                    fadeOut(tween(180))
                },
                popEnterTransition = {
                    fadeIn(tween(220))
                },
                popExitTransition = {
                    slideOutOfContainer(
                        AnimatedContentTransitionScope.SlideDirection.End,
                        animationSpec = tween(260)
                    ) + fadeOut(tween(200))
                }
            ) {
                PlaceDetailScreen(
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }

    if (isExpanded) {
        Row(modifier = Modifier.fillMaxSize()) {
            if (isTopLevel) {
                NavigationRail(modifier = Modifier.fillMaxHeight()) {
                    LeadMapRoute.topLevelDestinations.forEach { dest ->
                        val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateTopLevel(dest.route) },
                            icon = {
                                NavItemIcon(dest, selected, savedLeadsCount)
                            },
                            label = { Text(dest.label) }
                        )
                    }
                }
            }
            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                navHostContent(Modifier.fillMaxSize())
            }
        }
    } else {
        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (isTopLevel) {
                    NavigationBar {
                        LeadMapRoute.topLevelDestinations.forEach { dest ->
                            val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    NavItemIcon(dest, selected, savedLeadsCount)
                                },
                                label = { Text(dest.label) }
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            navHostContent(
                Modifier
                    .fillMaxSize()
                    .padding(bottom = innerPadding.calculateBottomPadding())
            )
        }
    }
}

@Composable
private fun NavItemIcon(
    dest: LeadMapRoute,
    selected: Boolean,
    savedLeadsCount: Int
) {
    val icon = if (selected) dest.selectedIcon!! else dest.unselectedIcon!!
    if (dest == LeadMapRoute.Leads && savedLeadsCount > 0) {
        BadgedBox(
            badge = {
                Badge { Text(if (savedLeadsCount > 99) "99+" else savedLeadsCount.toString()) }
            }
        ) {
            Icon(icon, contentDescription = dest.label)
        }
    } else {
        Icon(icon, contentDescription = dest.label)
    }
}
