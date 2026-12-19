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
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.hanoibus.app.HanoiBusApplication
import com.hanoibus.app.ui.auth.AuthScreen
import com.hanoibus.app.ui.auth.AuthViewModel
import com.hanoibus.app.ui.auth.SplashScreen
import com.hanoibus.app.ui.card.CardScreen
import com.hanoibus.app.ui.card.CardViewModel
import com.hanoibus.app.ui.card.TopUpQrScreen
import com.hanoibus.app.ui.card.TopUpViewModel
import com.hanoibus.app.ui.card.TransactionHistoryScreen
import com.hanoibus.app.ui.card.TransactionHistoryViewModel
import com.hanoibus.app.ui.home.HomeScreen
import com.hanoibus.app.ui.home.HomeViewModel
import com.hanoibus.app.ui.map.MapScreen
import com.hanoibus.app.ui.map.MapViewModel
import com.hanoibus.app.ui.map.RouteDetailScreen
import com.hanoibus.app.ui.map.RouteDetailViewModel
import com.hanoibus.app.ui.notification.NotificationScreen
import com.hanoibus.app.ui.notification.NotificationViewModel
import com.hanoibus.app.ui.profile.ProfileScreen
import com.hanoibus.app.ui.profile.ProfileViewModel
import com.hanoibus.app.ui.profile.TripHistoryScreen
import com.hanoibus.app.ui.profile.TripHistoryViewModel
import com.hanoibus.app.ui.search.SearchScreen
import com.hanoibus.app.ui.search.SearchViewModel
import com.hanoibus.app.ui.theme.LightSurfaceTint
import com.hanoibus.app.ui.theme.PrimaryBlue
import com.hanoibus.app.ui.theme.SurfaceWhite
import com.hanoibus.app.ui.theme.TextSecondary
import kotlinx.coroutines.launch

object AppRoute {
    const val SPLASH = "splash"
    const val AUTH = "auth"
    const val SEARCH = "search"
    const val ROUTE_DETAIL = "route_detail/{routeId}/{directionId}"
    const val CARD = "card"
    const val TOP_UP = "top_up"
    const val TX_HISTORY = "tx_history"
    const val TRIP_HISTORY = "trip_history"

    fun routeDetail(routeId: String, directionId: Int): String =
        "route_detail/$routeId/$directionId"
}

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
    val tabs = remember { listOf(MainTab.Home, MainTab.Map, MainTab.Notifications, MainTab.Profile) }
    val tabRoutes = remember { tabs.map { it.route }.toSet() }
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val showBottomBar = currentDestination?.route in tabRoutes

    val snackbarHostState = remember { SnackbarHostState() }
    val uiScope = rememberCoroutineScope()

    val isDatabaseReady by app.isDatabaseReady.collectAsState()

    fun showInfo(message: String) {
        uiScope.launch {
            snackbarHostState.showSnackbar(message)
        }
    }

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
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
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
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = AppRoute.SPLASH,
            modifier = Modifier.padding(innerPadding)
        ) {
            // SCR-01a: Splash
            composable(AppRoute.SPLASH) {
                SplashScreen(
                    isDatabaseReady = isDatabaseReady,
                    sessionManager = app.sessionManager,
                    authRepository = app.authRepository,
                    onNavigateToHome = {
                        navController.navigate(MainTab.Home.route) {
                            popUpTo(AppRoute.SPLASH) { inclusive = true }
                        }
                    },
                    onNavigateToAuth = {
                        navController.navigate(AppRoute.AUTH) {
                            popUpTo(AppRoute.SPLASH) { inclusive = true }
                        }
                    }
                )
            }

            // SCR-01b: Auth (Login / Register)
            composable(AppRoute.AUTH) {
                val authViewModel: AuthViewModel = viewModel(
                    factory = AuthViewModel.Factory(
                        authRepository = app.authRepository,
                        sessionManager = app.sessionManager
                    )
                )
                AuthScreen(
                    viewModel = authViewModel,
                    onAuthSuccess = {
                        navController.navigate(MainTab.Home.route) {
                            popUpTo(AppRoute.AUTH) { inclusive = true }
                        }
                    }
                )
            }

            // SCR-02: Home
            composable(MainTab.Home.route) {
                val homeViewModel: HomeViewModel = viewModel(
                    factory = HomeViewModel.Factory(
                        sessionManager = app.sessionManager,
                        authRepository = app.authRepository,
                        cardRepository = app.cardRepository,
                        routeRepository = app.routeRepository,
                        tripRepository = app.tripRepository,
                        notificationRepository = app.notificationRepository,
                        routeFinder = app.routeFinder
                    )
                )
                val homeState by homeViewModel.uiState.collectAsState()
                HomeScreen(
                    uiState = homeState,
                    onOpenSearch = { navController.navigate(AppRoute.SEARCH) },
                    onOpenRecentTrip = {
                        homeViewModel.resolveRecentTripOption { option ->
                            if (option != null) {
                                app.journeySelectionHolder.select(option)
                            }
                            uiScope.launch {
                                navigateToTab(MainTab.Map.route)
                            }
                        }
                    },
                    onOpenNotificationsTab = { navigateToTab(MainTab.Notifications.route) },
                    onOpenCard = { navController.navigate(AppRoute.CARD) },
                    onOpenTopUp = { navController.navigate(AppRoute.TOP_UP) },
                    onOpenTripHistory = { navController.navigate(AppRoute.TRIP_HISTORY) }
                )
            }

            // SCR-03: Route Search
            composable(AppRoute.SEARCH) {
                val searchViewModel: SearchViewModel = viewModel(
                    factory = SearchViewModel.Factory(
                        routeRepository = app.routeRepository,
                        routeFinder = app.routeFinder
                    )
                )
                SearchScreen(
                    viewModel = searchViewModel,
                    onNavigateBack = { navController.popBackStack() },
                    onSelectRouteOption = { option ->
                        app.journeySelectionHolder.select(option)
                        navController.navigate(MainTab.Map.route) {
                            popUpTo(MainTab.Home.route) { saveState = true }
                            launchSingleTop = true
                        }
                    }
                )
            }

            // SCR-04: Map & Demo Mode
            composable(MainTab.Map.route) {
                val mapViewModel: MapViewModel = viewModel(
                    factory = MapViewModel.Factory(
                        routeRepository = app.routeRepository,
                        routeFinder = app.routeFinder,
                        journeySelectionHolder = app.journeySelectionHolder,
                        sessionManager = app.sessionManager,
                        cardRepository = app.cardRepository,
                        tripRepository = app.tripRepository,
                        notificationRepository = app.notificationRepository
                    )
                )
                MapScreen(
                    viewModel = mapViewModel,
                    isDatabaseReady = isDatabaseReady,
                    onOpenSearch = { navController.navigate(AppRoute.SEARCH) },
                    onOpenDetail = { routeId, directionId ->
                        navController.navigate(AppRoute.routeDetail(routeId, directionId))
                    },
                    onOpenTopUp = { navController.navigate(AppRoute.TOP_UP) },
                    onOpenTripHistory = { navController.navigate(AppRoute.TRIP_HISTORY) },
                    onShowMessage = ::showInfo
                )
            }

            // SCR-05: Route Detail & Stops Timeline
            composable(
                route = AppRoute.ROUTE_DETAIL,
                arguments = listOf(
                    navArgument("routeId") { type = NavType.StringType },
                    navArgument("directionId") { type = NavType.IntType }
                )
            ) { backStackEntry ->
                val routeId = backStackEntry.arguments?.getString("routeId") ?: "route_32"
                val directionId = backStackEntry.arguments?.getInt("directionId") ?: 0
                val detailViewModel: RouteDetailViewModel = viewModel(
                    factory = RouteDetailViewModel.Factory(
                        routeRepository = app.routeRepository,
                        journeySelectionHolder = app.journeySelectionHolder,
                        routeId = routeId,
                        directionId = directionId
                    )
                )
                RouteDetailScreen(
                    viewModel = detailViewModel,
                    onNavigateBack = { navController.popBackStack() },
                    onOpenMap = {
                        navController.navigate(MainTab.Map.route) {
                            popUpTo(MainTab.Map.route) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                )
            }

            // SCR-06: Notifications
            composable(MainTab.Notifications.route) {
                val notificationViewModel: NotificationViewModel = viewModel(
                    factory = NotificationViewModel.Factory(
                        sessionManager = app.sessionManager,
                        notificationRepository = app.notificationRepository
                    )
                )
                NotificationScreen(
                    viewModel = notificationViewModel,
                    onShowMessage = ::showInfo
                )
            }

            // SCR-07: Transit Card
            composable(AppRoute.CARD) {
                val cardViewModel: CardViewModel = viewModel(
                    factory = CardViewModel.Factory(
                        sessionManager = app.sessionManager,
                        authRepository = app.authRepository,
                        cardRepository = app.cardRepository
                    )
                )
                CardScreen(
                    viewModel = cardViewModel,
                    onNavigateBack = { navController.popBackStack() },
                    onOpenTopUp = { navController.navigate(AppRoute.TOP_UP) },
                    onOpenTransactions = { navController.navigate(AppRoute.TX_HISTORY) },
                    onOpenCardManagement = { navigateToTab(MainTab.Profile.route) },
                    onShowMessage = ::showInfo
                )
            }

            // SCR-08: QR Top-Up
            composable(AppRoute.TOP_UP) {
                val topUpViewModel: TopUpViewModel = viewModel(
                    factory = TopUpViewModel.Factory(
                        sessionManager = app.sessionManager,
                        cardRepository = app.cardRepository,
                        notificationRepository = app.notificationRepository
                    )
                )
                TopUpQrScreen(
                    viewModel = topUpViewModel,
                    onNavigateBack = { navController.popBackStack() },
                    onCancelWithMessage = { msg ->
                        showInfo(msg)
                        navController.popBackStack()
                    }
                )
            }

            // SCR-09: Transaction History
            composable(AppRoute.TX_HISTORY) {
                val txViewModel: TransactionHistoryViewModel = viewModel(
                    factory = TransactionHistoryViewModel.Factory(
                        sessionManager = app.sessionManager,
                        cardRepository = app.cardRepository
                    )
                )
                TransactionHistoryScreen(
                    viewModel = txViewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            // SCR-10: Trip History
            composable(AppRoute.TRIP_HISTORY) {
                val tripViewModel: TripHistoryViewModel = viewModel(
                    factory = TripHistoryViewModel.Factory(
                        sessionManager = app.sessionManager,
                        tripRepository = app.tripRepository,
                        routeRepository = app.routeRepository,
                        routeFinder = app.routeFinder
                    )
                )
                TripHistoryScreen(
                    viewModel = tripViewModel,
                    onNavigateBack = { navController.popBackStack() },
                    onRepeatTrip = { item ->
                        tripViewModel.resolveOptionForRepeat(item) { option ->
                            if (option != null) {
                                app.journeySelectionHolder.select(option)
                                uiScope.launch {
                                    navigateToTab(MainTab.Map.route)
                                }
                            } else {
                                showInfo("Không tìm thấy lộ trình cho chuyến đi này.")
                            }
                        }
                    },
                    onOpenSearch = { navController.navigate(AppRoute.SEARCH) }
                )
            }

            // SCR-11: Profile & Card Management
            composable(MainTab.Profile.route) {
                val profileViewModel: ProfileViewModel = viewModel(
                    factory = ProfileViewModel.Factory(
                        sessionManager = app.sessionManager,
                        authRepository = app.authRepository,
                        cardRepository = app.cardRepository,
                        tripRepository = app.tripRepository,
                        notificationRepository = app.notificationRepository
                    )
                )
                ProfileScreen(
                    viewModel = profileViewModel,
                    onOpenCard = { navController.navigate(AppRoute.CARD) },
                    onOpenTransactions = { navController.navigate(AppRoute.TX_HISTORY) },
                    onOpenTripHistory = { navController.navigate(AppRoute.TRIP_HISTORY) },
                    onLogout = {
                        app.sessionManager.clearSession()
                        app.journeySelectionHolder.clear()
                        navController.navigate(AppRoute.AUTH) {
                            popUpTo(navController.graph.id) { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                    onShowMessage = ::showInfo
                )
            }
        }
    }
}
