package ru.alexeystarchikov.moneywallet.preferences.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import ru.alexeystarchikov.moneywallet.preferences.application.PreferencesViewModel
import ru.alexeystarchikov.moneywallet.preferences.application.SynchronizationPreferencesViewModel
import ru.alexeystarchikov.moneywallet.preferences.domain.PreferenceScreen
import ru.alexeystarchikov.moneywallet.preferences.domain.PrefsScreen

@Composable
fun PreferencesNavigation(navController: NavHostController, modifier: Modifier) {
    val viewModel = hiltViewModel<PreferencesViewModel>()
    val extendedPreferences by viewModel.extendedPreferences.collectAsState()
    val isProVersion by viewModel.isProVersion.collectAsState()
    val syncViewModel = hiltViewModel<SynchronizationPreferencesViewModel>()
    val syncStatus by syncViewModel.latestStatusFlow.collectAsState(initial = null)

    NavHost(
        modifier = modifier,
        navController = navController,
        startDestination = PrefsScreen.ListScreen.route
    ) {
        composable(route = PrefsScreen.ListScreen.route) {
            PreferencesListContent(
                syncStatus = syncStatus,
                extendedPreferences = extendedPreferences,
                showPurchase = !isProVersion
            ) {
                when (it) {
                    PreferenceScreen.Security -> navController.navigate(PrefsScreen.SecurityScreen.route)
                    PreferenceScreen.Application -> navController.navigate(PrefsScreen.ApplicationScreen.route)
                    PreferenceScreen.Transactions -> navController.navigate(PrefsScreen.TransactionsScreen.route)
                    PreferenceScreen.Shortcuts -> navController.navigate(PrefsScreen.ShortcutsScreen.route)
                    PreferenceScreen.Confirmations -> navController.navigate(PrefsScreen.ConfirmationsScreen.route)
                    PreferenceScreen.Database -> navController.navigate(PrefsScreen.DatabaseScreen.route)
                    PreferenceScreen.Synchronization -> navController.navigate(PrefsScreen.SynchronizationScreen.route)
                    PreferenceScreen.SharedData -> navController.navigate(PrefsScreen.PrefsSharedDataScreen.route)
                    PreferenceScreen.Notifications -> navController.navigate(PrefsScreen.NotificationsScreen.route)
                    PreferenceScreen.Analytics -> navController.navigate(PrefsScreen.AnalyticsScreen.route)
                    PreferenceScreen.AppAbout -> navController.navigate(PrefsScreen.AboutScreen.route)
                    PreferenceScreen.Purchase -> {}
                }
            }
        }
    }
}
