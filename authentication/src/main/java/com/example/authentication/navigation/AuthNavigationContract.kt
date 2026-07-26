package com.example.authentication.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.example.core.navigation.AppNavigationRoutes
import com.example.core.navigation.NavigationContract

class AuthNavigationContract : NavigationContract {
    override val route: String = AppNavigationRoutes.LOGIN

    override fun registerGraph(navGraphBuilder: NavGraphBuilder, navController: NavController) {
        navGraphBuilder.composable(AppNavigationRoutes.LOGIN) {
            // Destination registered in modular navigation
        }
        navGraphBuilder.composable(AppNavigationRoutes.REGISTER) {
            // Destination registered in modular navigation
        }
    }
}
