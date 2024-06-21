package ru.alexeystarchikov.moneywallet.preferences

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.compose.dialog
import androidx.navigation.compose.navigation
import androidx.navigation.navArgument
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.LocalBillingHelper
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.appAbout.AppAboutContent
import ru.alexeystarchikov.moneywallet.preferences.analytics.presentation.AnalyticsContent
import ru.alexeystarchikov.moneywallet.preferences.app.presentation.ApplicationPreferencesContent
import ru.alexeystarchikov.moneywallet.preferences.application.PreferencesViewModel
import ru.alexeystarchikov.moneywallet.preferences.confirmations.presentation.ConfirmationsPreferencesContent
import ru.alexeystarchikov.moneywallet.preferences.csv_import.prefentation.CsvImportScreen
import ru.alexeystarchikov.moneywallet.preferences.database.presentation.DatabasePreferencesContent
import ru.alexeystarchikov.moneywallet.preferences.domain.PreferenceScreen
import ru.alexeystarchikov.moneywallet.preferences.domain.PrefsScreen
import ru.alexeystarchikov.moneywallet.preferences.presentation.NotificationsPreferencesContent
import ru.alexeystarchikov.moneywallet.preferences.presentation.PreferenceScaffold
import ru.alexeystarchikov.moneywallet.preferences.presentation.PreferencesListContent
import ru.alexeystarchikov.moneywallet.preferences.security.application.SecurityPreferencesViewModel
import ru.alexeystarchikov.moneywallet.preferences.security.presentation.SecurityPreferencesScreen
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.application.ShortcutsViewModel
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.presentation.ShortcutsPreferencesScreen
import ru.alexeystarchikov.moneywallet.preferences.synchronization.application.SynchronizationPreferencesViewModel
import ru.alexeystarchikov.moneywallet.preferences.synchronization.presentation.SynchronizationLogScreen
import ru.alexeystarchikov.moneywallet.preferences.synchronization.presentation.SynchronizationPreferencesContent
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

        composable(route = PrefsScreen.SynchronizationScreen.route) {
            val syncViewModel = hiltViewModel<SynchronizationPreferencesViewModel>()

            PreferenceScaffold(
                title = stringResource(id = R.string.prefs_sync),
                onGoBack = { navController.navigateUp() }
            ) { innerPaddings ->
                SynchronizationPreferencesContent(
                    modifier = Modifier.padding(innerPaddings),
                    viewModel = syncViewModel,
                    onLogScreen = { navController.navigate(PrefsScreen.SynchronizationLogScreen.route) },
                    onGoBack = { navController.navigateUp() }
                )
            }
        }

        composable(route = PrefsScreen.DatabaseCsvImportScreen.route) {
            PreferenceScaffold(
                title = stringResource(id = R.string.prefs_security),
                onGoBack = { navController.navigateUp() }
            ) { innerPaddings ->
                CsvImportScreen(Modifier.padding(innerPaddings)) { navController.navigateUp() }
            }
        }

        composable(route = PrefsScreen.SynchronizationLogScreen.route) {
            PreferenceScaffold(
                title = stringResource(id = R.string.prefs_sync),
                onGoBack = { navController.navigateUp() }
            ) { innerPaddings ->
                SynchronizationLogScreen(Modifier.padding(innerPaddings))
            }
        }

        composable(route = PrefsScreen.NotificationsScreen.route) {
            PreferenceScaffold(
                title = stringResource(id = R.string.prefs_notifications),
                onGoBack = { navController.navigateUp() }
            ) { innerPaddings ->
                NotificationsPreferencesContent(Modifier.padding(innerPaddings))
            }
        }

        composable(route = PrefsScreen.AnalyticsScreen.route) {
            PreferenceScaffold(
                title = stringResource(id = R.string.prefs_app_analytics),
                onGoBack = { navController.navigateUp() }
            ) { innerPaddings ->
                AnalyticsContent(Modifier.padding(innerPaddings))
            }
        }

        composable(route = PrefsScreen.AboutScreen.route) {
            val viewModel = hiltViewModel<PreferencesViewModel>(navController.previousBackStackEntry!!)

            PreferenceScaffold(
                title = stringResource(id = R.string.prefs_about),
                onGoBack = { navController.navigateUp() }
            ) { innerPaddings ->
                val isProVersion by viewModel.isProVersion.collectAsState()
                val proVersionStatus by viewModel.proVersionStatus.collectAsState()
                val billingHelper = LocalBillingHelper.current

                AppAboutContent(
                    modifier = Modifier.padding(innerPaddings),
                    isProVersion = isProVersion,
                    purchaseStatus = proVersionStatus,
                    isRussian = viewModel.isRussian,
                    onRequestPurchase = { billingHelper.purchaseProVersion() },
                    onRestorePurchase = { billingHelper.checkPurchase() }
                )
            }
        }

        dialog(
            route = PrefsScreen.UnavailableInFreeVersionScreen.route + "?feature={feature}",
            arguments = listOf(navArgument("feature") {
                type = NavType.StringType
                nullable = true
            })
        ) { backStackEntry ->
            val billingHelper = LocalBillingHelper.current
            val featureName = backStackEntry.arguments?.getString("feature")

            Column(
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.background)
                    .padding(16.dp)
            ) {
                Text(
                    textAlign = TextAlign.Center,
                    text = stringResource(
                        id = when (featureName) {
                            "csv-export" -> R.string.prefs_database_export_csv_title
                            "excel-export" -> R.string.prefs_database_export_excel_title
                            "csv-import" -> R.string.prefs_purchase_unlock_title
                            else -> R.string.prefs_purchase_unlock_title
                        }
                    ),
                    style = MaterialTheme.typography.headlineSmall,
                )
                Spacer(modifier = Modifier.size(16.dp))
                Text(
                    textAlign = TextAlign.Justify,
                    text = stringResource(
                        id = when (featureName) {
                            "csv-export" -> R.string.prefs_database_export_csv_not_available
                            "excel-export" -> R.string.prefs_database_export_excel_not_available
                            "csv-import" -> R.string.prefs_database_import_from_csv_not_available_in_free_version
                            else -> 0
                        }
                    )
                )
                Spacer(modifier = Modifier.size(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    TextButton(onClick = {
                        navController.popBackStack()
                        billingHelper.purchaseProVersion()
                    }) {
                        Text(text = stringResource(id = R.string.dialog_purchase))
                    }
                    TextButton(onClick = { navController.popBackStack() }) {
                        Text(text = stringResource(id = R.string.dialog_cancel))
                    }
                }
            }
        }
    }
}