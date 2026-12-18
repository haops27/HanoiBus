package com.hanoibus.app.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.hanoibus.app.HanoiBusApplication
import com.hanoibus.app.ui.home.HomeScreen
import com.hanoibus.app.ui.map.MapScreen
import com.hanoibus.app.ui.notification.NotificationScreen
import com.hanoibus.app.ui.profile.ProfileScreen
import com.hanoibus.app.ui.theme.LightSurfaceTint
import com.hanoibus.app.ui.theme.PrimaryBlue
import com.hanoibus.app.ui.theme.SurfaceWhite
import com.hanoibus.app.ui.theme.TextSecondary

sealed class MainTab(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    data object Home : MainTab("tab_home", "Trang chủ", Icons.Default.Home)
    data object Map : MainTab("tab_map", "Bản đồ", Icons.Default.Map)
    data object Notifications : MainTab("tab_notifications", "Thông báo", Icons.Default.Notifications)
    data object Profile : MainTab("tab_profile", "Cá nhân", Icons.Default.Person)
}

@Composable
fun HanoiBusRootScaffold(app: HanoiBusApplication) {
    val navController = rememberNavController()
    val tabs = listOf(MainTab.Home, MainTab.Map, MainTab.Notifications, MainTab.Profile)
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val isDatabaseReady by app.isDatabaseReady.collectAsState()
    val routes by app.routeRepository.observeAllRoutes().collectAsState(initial = emptyList())
    val demoUser by app.authRepository.observeUser("user_demo_01").collectAsState(initial = null)
    val demoCard by app.cardRepository.observeCard("user_demo_01").collectAsState(initial = null)
    val notifications by app.notificationRepository
        .observeNotifications("user_demo_01")
        .collectAsState(initial = emptyList())

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        bottomBar = {
            NavigationBar(containerColor = SurfaceWhite) {
                tabs.forEach { tab ->
                    val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                    NavigationBarItem(
                        selected = selected,
                        onClick = { navigateToTab(tab.route) },
                        icon = { Icon(imageVector = tab.icon, contentDescription = tab.label) },
                        label = { Text(text = tab.label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = PrimaryBlue,
                            selectedTextColor = PrimaryBlue,
                            indicatorColor = LightSurfaceTint,
                            unselectedIconColor = TextSecondary,
                            unselectedTextColor = TextSecondary
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = MainTab.Home.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(MainTab.Home.route) {
                HomeScreen(
                    routeCount = routes.size,
                    onOpenMapTab = { navigateToTab(MainTab.Map.route) },
                    onOpenNotificationsTab = { navigateToTab(MainTab.Notifications.route) }
                )
            }
            composable(MainTab.Map.route) {
                MapScreen(
                    routeRepository = app.routeRepository,
                    isDatabaseReady = isDatabaseReady
                )
            }
            composable(MainTab.Notifications.route) {
                NotificationScreen(notifications = notifications)
            }
            composable(MainTab.Profile.route) {
                ProfileScreen(
                    demoUser = demoUser,
                    demoCard = demoCard
                )
            }
        }
    }
}
