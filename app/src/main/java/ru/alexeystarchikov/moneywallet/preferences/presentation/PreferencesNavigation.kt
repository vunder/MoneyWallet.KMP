package ru.alexeystarchikov.moneywallet.preferences.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.dialog
import androidx.navigation.navArgument
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.accounts.AccountListViewModel
import ru.alexeystarchikov.moneywallet.appAbout.AppAboutContent
import ru.alexeystarchikov.moneywallet.preferences.application.PreferencesViewModel
import ru.alexeystarchikov.moneywallet.preferences.application.SynchronizationPreferencesViewModel
import ru.alexeystarchikov.moneywallet.preferences.domain.PreferenceScreen
import ru.alexeystarchikov.moneywallet.preferences.domain.PrefsScreen
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.presentation.ShortcutEditPreferencesScreen
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.presentation.ShortcutsPreferencesScreen
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.presentation.dialogs.AccountSelectDialogContent
import java.util.UUID

@Composable
fun PreferencesNavigation(
    navController: NavHostController,
    modifier: Modifier,
    onNavigateBack: () -> Unit
) {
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
                    PreferenceScreen.SharedData -> navController.navigate(PrefsScreen.SharedDataScreen.route)
                    PreferenceScreen.Notifications -> navController.navigate(PrefsScreen.NotificationsScreen.route)
                    PreferenceScreen.Analytics -> navController.navigate(PrefsScreen.AnalyticsScreen.route)
                    PreferenceScreen.AppAbout -> navController.navigate(PrefsScreen.AboutScreen.route)
                    PreferenceScreen.Purchase -> {}
                }
            }
        }

        composable(route = PrefsScreen.SecurityScreen.route) {
            SecurityPreferencesContent()
        }

        composable(route = PrefsScreen.ApplicationScreen.route) {
            ApplicationPreferencesContent()
        }

        composable(route = PrefsScreen.TransactionsScreen.route) {
            TransactionsPreferencesContent()
        }

        composable(route = PrefsScreen.ShortcutsScreen.route) {
            ShortcutsPreferencesScreen { shortcutId ->
                navController.navigate(
                    if (shortcutId.isNullOrEmpty())
                        PrefsScreen.ShortcutEditScreen.route
                    else
                        PrefsScreen.ShortcutEditScreen.route + "?shortcutId=$shortcutId"
                )
            }
        }

        composable(
            route = PrefsScreen.ShortcutEditScreen.route + "?shortcutId={shortcutId}",
            arguments = listOf(navArgument("shortcutId") {
                type = NavType.StringType
                nullable = true
            })
        ) { backStackEntry ->
            val shortcutId = backStackEntry.arguments?.getString("shortcutId")
            val selectedAccountId by backStackEntry.savedStateHandle.getStateFlow<UUID?>(
                "accountId",
                null
            ).collectAsState(initial = null)
            ShortcutEditPreferencesScreen(
                shortcutId = shortcutId,
                accountId = selectedAccountId,
                onAccountSelectRequest = {
                    CoroutineScope(Dispatchers.Main).launch {
                        delay(200)
                        navController.navigate(PrefsScreen.AccountSelectScreen.route)
                    }
                }
            )
        }

        dialog(
            route = PrefsScreen.AccountSelectScreen.route + "?accountId={accountId}",
            arguments = listOf(navArgument("accountId") {
                type = NavType.StringType
                nullable = true
            })
        ) {
            val accountListViewModel = hiltViewModel<AccountListViewModel>()
            val accounts by accountListViewModel.accounts.collectAsState(initial = emptyList())
            AccountSelectDialogContent(accounts = accounts.toImmutableList()) { accountId ->
                accountId?.let {
                    navController.previousBackStackEntry
                        ?.savedStateHandle
                        ?.set("accountId", it)
                }
                navController.popBackStack()
            }
        }

        composable(route = PrefsScreen.ConfirmationsScreen.route) {
            ConfirmationsPreferencesContent()
        }

        composable(route = PrefsScreen.DatabaseScreen.route) {
            DatabasePreferencesContent()
        }

        composable(route = PrefsScreen.SynchronizationScreen.route) {
            SynchronizationPreferencesContent(
                syncViewModel,
                onGoBack = onNavigateBack
            )
        }

        composable(route = PrefsScreen.SharedDataScreen.route) {
        }

        composable(route = PrefsScreen.NotificationsScreen.route) {
            NotificationsPreferencesContent()
        }

        composable(route = PrefsScreen.AnalyticsScreen.route) {
            AnalyticsContent()
        }

        composable(route = PrefsScreen.AboutScreen.route) {
            AppAboutContent()
        }
    }
}
