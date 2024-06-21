package ru.alexeystarchikov.moneywallet.preferences

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarDuration
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.LocalBillingHelper
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.preferences.app.presentation.ApplicationPreferencesContent
import ru.alexeystarchikov.moneywallet.preferences.application.PreferencesViewModel
import ru.alexeystarchikov.moneywallet.preferences.confirmations.presentation.ConfirmationsPreferencesContent
import ru.alexeystarchikov.moneywallet.preferences.database.presentation.DatabasePreferencesContent
import ru.alexeystarchikov.moneywallet.preferences.domain.PreferenceScreen
import ru.alexeystarchikov.moneywallet.preferences.domain.PrefsScreen
import ru.alexeystarchikov.moneywallet.preferences.presentation.PreferenceScaffold
import ru.alexeystarchikov.moneywallet.preferences.presentation.PreferencesListContent
import ru.alexeystarchikov.moneywallet.preferences.security.application.SecurityPreferencesViewModel
import ru.alexeystarchikov.moneywallet.preferences.security.presentation.SecurityPreferencesScreen
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.application.ShortcutsViewModel
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.presentation.ShortcutsPreferencesScreen
import ru.alexeystarchikov.moneywallet.preferences.synchronization.application.SynchronizationPreferencesViewModel
import ru.alexeystarchikov.moneywallet.preferences.transactions.presentation.TransactionsPreferencesContent

fun NavGraphBuilder.preferencesNavigation(navController: NavHostController) {
    navigation(route = PrefsScreen.Root.route, startDestination = PrefsScreen.ListScreen.route) {
        composable(route = PrefsScreen.ListScreen.route) { backStackEntry ->
            val viewModel = hiltViewModel<PreferencesViewModel>(backStackEntry)
            val syncViewModel = hiltViewModel<SynchronizationPreferencesViewModel>()
            val snackbarHostState = LocalSnackbarHostState.current

            PreferenceScaffold(
                title = stringResource(id = R.string.prefs_activity_title),
                onGoBack = { navController.navigateUp() }
            ) { innerPaddings ->
                val extendedPreferences by viewModel.extendedPreferences.collectAsState()
                val syncStatus by syncViewModel.latestStatusFlow.collectAsState(initial = null)
                val isProVersion by viewModel.isProVersion.collectAsState()
                val billingHelper = LocalBillingHelper.current
                val coroutineScope = rememberCoroutineScope()

                LaunchedEffect(Unit) {
                    billingHelper.showErrorHandler = { errorMessage ->
                        snackbarHostState.currentSnackbarData?.dismiss()
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar(
                                message = errorMessage,
                                duration = SnackbarDuration.Long,
                                withDismissAction = true
                            )
                        }
                    }
                }

                LaunchedEffect(Unit) {
                    if (!isProVersion)
                        billingHelper.checkPurchase()
                }

                PreferencesListContent(
                    modifier = Modifier.padding(innerPaddings),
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
                        PreferenceScreen.Notifications -> navController.navigate(PrefsScreen.NotificationsScreen.route)
                        PreferenceScreen.Analytics -> navController.navigate(PrefsScreen.AnalyticsScreen.route)
                        PreferenceScreen.AppAbout -> navController.navigate(PrefsScreen.AboutScreen.route)
                        PreferenceScreen.Purchase -> {
                            if (viewModel.isProVersionValue)
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar("Already bought this")
                                }
                            else
                                billingHelper.purchaseProVersion()
                        }
                    }
                }
            }
        }

        composable(route = PrefsScreen.SecurityScreen.route) { backStackEntry ->
            val securityPreferencesViewModel =
                hiltViewModel<SecurityPreferencesViewModel>(backStackEntry)

            PreferenceScaffold(
                title = stringResource(id = R.string.prefs_security),
                onGoBack = { navController.navigateUp() }
            ) { innerPaddings ->
                SecurityPreferencesScreen(
                    modifier = Modifier.padding(innerPaddings),
                    viewModel = securityPreferencesViewModel,
                    onSecurityEnableChanged = { enableSecurity ->
                        if (enableSecurity)
                            navController.navigate(PrefsScreen.SecurityPinEnterScreen.setupNewPin())
                        else
                            navController.navigate(PrefsScreen.SecurityPinEnterScreen.askPinToDisable())
                    },
                    onChangePin = { navController.navigate(PrefsScreen.SecurityPinEnterScreen.change()) }
                )
            }
        }

        composable(route = PrefsScreen.ApplicationScreen.route) {
            PreferenceScaffold(
                title = stringResource(id = R.string.prefs_application),
                onGoBack = { navController.navigateUp() }
            ) { innerPaddings ->
                ApplicationPreferencesContent(Modifier.padding(innerPaddings))
            }
        }

        composable(route = PrefsScreen.TransactionsScreen.route) {
            PreferenceScaffold(
                title = stringResource(id = R.string.prefs_transactions),
                onGoBack = { navController.navigateUp() }
            ) { innerPaddings ->
                TransactionsPreferencesContent(Modifier.padding(innerPaddings))
            }
        }

        composable(route = PrefsScreen.ShortcutsScreen.route) { backStackEntry ->
            val shortcutsViewmodel = hiltViewModel<ShortcutsViewModel>(backStackEntry)
            PreferenceScaffold(
                title = stringResource(id = R.string.prefs_shortcuts),
                onGoBack = { navController.navigateUp() }
            ) { innerPaddings ->
                ShortcutsPreferencesScreen(
                    modifier = Modifier.padding(innerPaddings),
                    viewModel = shortcutsViewmodel
                ) { shortcutId ->
                    navController.navigate(
                        if (shortcutId.isNullOrEmpty())
                            PrefsScreen.ShortcutEditScreen.route
                        else
                            PrefsScreen.ShortcutEditScreen.edit(shortcutId)
                    )
                }
            }
        }

        composable(route = PrefsScreen.ConfirmationsScreen.route) {
            PreferenceScaffold(
                title = stringResource(id = R.string.prefs_confirmations),
                onGoBack = { navController.navigateUp() }
            ) { innerPaddings ->
                ConfirmationsPreferencesContent(Modifier.padding(innerPaddings))
            }
        }

        composable(route = PrefsScreen.DatabaseScreen.route) {
            PreferenceScaffold(
                title = stringResource(id = R.string.prefs_database),
                onGoBack = { navController.navigateUp() }
            ) { innerPaddings ->
                DatabasePreferencesContent(
                    modifier = Modifier.padding(innerPaddings),
                    onNavigateToImport = {
                        navController.navigate(PrefsScreen.DatabaseCsvImportScreen.route)
                    },
                    onPurchaseDialog = {
                        navController.navigate(
                            PrefsScreen.UnavailableInFreeVersionScreen.feature(it)
                        )
                    }
                )
            }
        }
    }
}