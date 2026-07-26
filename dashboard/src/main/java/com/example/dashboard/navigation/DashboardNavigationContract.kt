package com.example.dashboard.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.example.core.navigation.AppNavigationRoutes
import com.example.core.navigation.NavigationContract

class DashboardNavigationContract : NavigationContract {
    override val route: String = AppNavigationRoutes.DASHBOARD

    override fun registerGraph(navGraphBuilder: NavGraphBuilder, navController: NavController) {
        navGraphBuilder.composable(AppNavigationRoutes.DASHBOARD) {
            // Dashboard feature graph registered in modular navigation
        }
    }
}
