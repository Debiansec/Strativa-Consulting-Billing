package com.example.core.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder

/**
 * Shared Navigation Contract for modular navigation across Strativa Field Operations app.
 * Contains standard route constants, navigation graph contracts, and navigation event definitions.
 */
object AppNavigationRoutes {
    const val SPLASH = "splash"
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val DASHBOARD = "dashboard"
    const val CUSTOMERS = "customers"
    const val QUOTES = "quotes"
    const val JOBCARDS = "jobcards"
    const val INVOICES = "invoices"
    const val PAYMENTS = "payments"
    const val INVENTORY = "inventory"
    const val TECHNICIANS = "technicians"
    const val MAPS = "maps"
    const val REPORTS = "reports"
    const val COMPANY = "company"
    const val SETTINGS = "settings"
    const val USER_PROFILE = "user_profile"
}

/**
 * Standardized navigation events for decoupled screen navigation across feature modules.
 */
sealed class NavigationEvent {
    data class NavigateTo(val route: String, val popUpToRoute: String? = null, val inclusive: Boolean = false) : NavigationEvent()
    data object NavigateBack : NavigationEvent()
    data class PopUpTo(val route: String, val inclusive: Boolean = false) : NavigationEvent()
}

/**
 * Interface implemented by feature modules to register their composable destinations
 * in the central NavHost.
 */
interface NavigationContract {
    val route: String
    fun registerGraph(navGraphBuilder: NavGraphBuilder, navController: NavController)
}
