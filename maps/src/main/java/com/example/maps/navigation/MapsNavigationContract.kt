package com.example.maps.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.example.core.navigation.AppNavigationRoutes
import com.example.core.navigation.NavigationContract

class MapsNavigationContract : NavigationContract {
    override val route: String = AppNavigationRoutes.MAPS

    override fun registerGraph(navGraphBuilder: NavGraphBuilder, navController: NavController) {
        navGraphBuilder.composable(AppNavigationRoutes.MAPS) {
            // Maps feature graph registered in modular navigation
        }
    }
}
