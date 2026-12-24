package com.chittrack.app.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.People
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.chittrack.app.ui.screens.AuctionsScreen
import com.chittrack.app.ui.screens.DashboardScreen
import com.chittrack.app.ui.screens.GroupDetailScreen
import com.chittrack.app.ui.screens.GroupsScreen
import com.chittrack.app.ui.screens.HistoryScreen
import com.chittrack.app.ui.screens.MemberProfileScreen
import com.chittrack.app.ui.screens.MembersScreen
import com.chittrack.app.ui.screens.PaymentsScreen
import com.chittrack.app.ui.screens.RemindersScreen
import com.chittrack.app.ui.state.ChitTrackViewModel
import com.chittrack.app.ui.theme.BlueContainer
import com.chittrack.app.ui.theme.BluePrimary
import com.chittrack.app.ui.theme.SurfaceWhite
import com.chittrack.app.ui.theme.TextSecondary

sealed class Screen(val route: String) {
    data object Dashboard : Screen("dashboard")
    data object Groups : Screen("groups")
    data object Members : Screen("members")
    data object Payments : Screen("payments")
    data object History : Screen("history")
    data object Auctions : Screen("auctions")
    data object Reminders : Screen("reminders")
    data object GroupDetail : Screen("group_detail/{groupId}") {
        fun createRoute(groupId: Long) = "group_detail/$groupId"
    }
    data object MemberProfile : Screen("member_profile/{memberId}") {
        fun createRoute(memberId: Long) = "member_profile/$memberId"
    }
}

private data class BottomNavItem(
    val screen: Screen,
    val label: String,
    val icon: ImageVector
)

private val bottomNavItems = listOf(
    BottomNavItem(Screen.Dashboard, "Dashboard", Icons.Default.Dashboard),
    BottomNavItem(Screen.Groups, "Groups", Icons.Default.Groups),
    BottomNavItem(Screen.Members, "Members", Icons.Default.People),
    BottomNavItem(Screen.Payments, "Payments", Icons.Default.Payments),
    BottomNavItem(Screen.History, "History", Icons.Default.History)
)

@Composable
fun ChitTrackAppScaffold(viewModel: ChitTrackViewModel) {
    val navController = rememberNavController()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = bottomNavItems.any { it.screen.route == currentRoute }

    val navigateToTab: (Screen) -> Unit = { target ->
        navController.navigate(target.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(containerColor = SurfaceWhite) {
                    bottomNavItems.forEach { item ->
                        val selected = currentRoute == item.screen.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navigateToTab(item.screen) },
                            icon = { Icon(item.icon, contentDescription = item.label) },
                            label = { Text(item.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = BluePrimary,
                                selectedTextColor = BluePrimary,
                                indicatorColor = BlueContainer,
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
            startDestination = Screen.Dashboard.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Dashboard.route) {
                DashboardScreen(
                    state = uiState,
                    onNavigateGroups = { navigateToTab(Screen.Groups) },
                    onNavigateMembers = { navigateToTab(Screen.Members) },
                    onNavigatePayments = { navigateToTab(Screen.Payments) },
                    onNavigateAuctions = { navController.navigate(Screen.Auctions.route) },
                    onNavigateReminders = { navController.navigate(Screen.Reminders.route) },
                    onNavigateHistory = { navigateToTab(Screen.History) }
                )
            }
            composable(Screen.Groups.route) {
                GroupsScreen(
                    state = uiState,
                    viewModel = viewModel,
                    onGroupClick = { groupId ->
                        navController.navigate(Screen.GroupDetail.createRoute(groupId))
                    }
                )
            }
            composable(
                route = Screen.GroupDetail.route,
                arguments = listOf(navArgument("groupId") { type = NavType.LongType })
            ) { entry ->
                val groupId = entry.arguments?.getLong("groupId") ?: return@composable
                GroupDetailScreen(
                    groupId = groupId,
                    state = uiState,
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onOpenPayments = {
                        viewModel.selectPaymentGroup(groupId)
                        navigateToTab(Screen.Payments)
                    },
                    onOpenAuctions = {
                        viewModel.selectAuctionGroup(groupId)
                        navController.navigate(Screen.Auctions.route)
                    },
                    onMemberClick = { memberId ->
                        navController.navigate(Screen.MemberProfile.createRoute(memberId))
                    }
                )
            }
            composable(Screen.Members.route) {
                MembersScreen(
                    state = uiState,
                    viewModel = viewModel,
                    onMemberClick = { memberId ->
                        navController.navigate(Screen.MemberProfile.createRoute(memberId))
                    }
                )
            }
            composable(
                route = Screen.MemberProfile.route,
                arguments = listOf(navArgument("memberId") { type = NavType.LongType })
            ) { entry ->
                val memberId = entry.arguments?.getLong("memberId") ?: return@composable
                MemberProfileScreen(
                    memberId = memberId,
                    state = uiState,
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(Screen.Payments.route) {
                PaymentsScreen(
                    state = uiState,
                    viewModel = viewModel,
                    onOpenReminders = { navController.navigate(Screen.Reminders.route) }
                )
            }
            composable(Screen.Auctions.route) {
                AuctionsScreen(
                    state = uiState,
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(Screen.Reminders.route) {
                RemindersScreen(
                    state = uiState,
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(Screen.History.route) {
                HistoryScreen(
                    state = uiState,
                    viewModel = viewModel
                )
            }
        }
    }
}
