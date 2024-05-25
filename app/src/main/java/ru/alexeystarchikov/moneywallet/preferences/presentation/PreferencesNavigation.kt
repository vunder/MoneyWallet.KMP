package ru.alexeystarchikov.moneywallet.preferences.presentation

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.dialog
import androidx.navigation.navArgument
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.appAbout.AppAboutContent
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.main_screen.accounts.application.AccountListViewModel
import ru.alexeystarchikov.moneywallet.preferences.LocalBillingHelper
import ru.alexeystarchikov.moneywallet.preferences.analytics.presentation.AnalyticsContent
import ru.alexeystarchikov.moneywallet.preferences.app.presentation.ApplicationPreferencesContent
import ru.alexeystarchikov.moneywallet.preferences.application.PreferencesViewModel
import ru.alexeystarchikov.moneywallet.preferences.confirmations.presentation.ConfirmationsPreferencesContent
import ru.alexeystarchikov.moneywallet.preferences.csv_import.prefentation.CsvImportScreen
import ru.alexeystarchikov.moneywallet.preferences.database.presentation.DatabasePreferencesContent
import ru.alexeystarchikov.moneywallet.preferences.domain.PreferenceScreen
import ru.alexeystarchikov.moneywallet.preferences.domain.PrefsScreen
import ru.alexeystarchikov.moneywallet.preferences.security.application.SecurityPreferencesViewModel
import ru.alexeystarchikov.moneywallet.preferences.security.domain.PinEnterMode
import ru.alexeystarchikov.moneywallet.preferences.security.presentation.PinEnterScreen
import ru.alexeystarchikov.moneywallet.preferences.security.presentation.SecurityPreferencesScreen
import ru.alexeystarchikov.moneywallet.preferences.shared_data.presentation.SharedDataPreferencesScreen
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.application.CategorySelectViewModel
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.application.ShortcutEditViewModel
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.application.ShortcutsViewModel
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.presentation.ShortcutEditPreferencesScreen
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.presentation.ShortcutsPreferencesScreen
import ru.alexeystarchikov.moneywallet.preferences.synchronization.application.SynchronizationPreferencesViewModel
import ru.alexeystarchikov.moneywallet.preferences.synchronization.presentation.SynchronizationLogScreen
import ru.alexeystarchikov.moneywallet.preferences.synchronization.presentation.SynchronizationPreferencesContent
import ru.alexeystarchikov.moneywallet.preferences.transactions.presentation.TransactionsPreferencesContent
import ru.alexeystarchikov.moneywallet.presentation.dialogs.AccountSelectDialogContent
import ru.alexeystarchikov.moneywallet.presentation.dialogs.CategoryAndAccountSelectDialogContent
import ru.alexeystarchikov.moneywallet.presentation.dialogs.ProjectSelectDialogContent
import ru.alexeystarchikov.moneywallet.presentation.dialogs.ReceiverSelectDialogContent
import ru.alexeystarchikov.moneywallet.viewModels.ProjectsViewModel
import ru.alexeystarchikov.moneywallet.viewModels.ReceiversViewModel

@Composable
fun PreferencesNavigation(
    navController: NavHostController,
    modifier: Modifier,
    onNavigateBack: () -> Unit
) {
    val viewModel = hiltViewModel<PreferencesViewModel>()
    val extendedPreferences by viewModel.extendedPreferences.collectAsState()
    val isProVersion by viewModel.isProVersion.collectAsState()
    val proVersionStatus by viewModel.proVersionStatus.collectAsState()
    val syncViewModel = hiltViewModel<SynchronizationPreferencesViewModel>()
    val syncStatus by syncViewModel.latestStatusFlow.collectAsState(initial = null)
    val billingHelper = LocalBillingHelper.current
    val snackbarHostState = LocalSnackbarHostState.current
    val coroutineScope = rememberCoroutineScope()
    val localContext = LocalContext.current

    LaunchedEffect(Unit) {
        navController.currentBackStackEntryFlow
            .collect {
                viewModel.traceScreen(it.destination.route ?: "")
            }
        if (!isProVersion)
            billingHelper.checkPurchase()
    }
    LaunchedEffect(Unit) {
        val extras = (localContext as? Activity)?.intent?.extras
        if (extras?.containsKey("navigateTo") == true) {
            val destination = extras.getString("navigateTo", "")
            // Removing navigation key
            (localContext as? Activity)?.intent?.removeExtra("navigateTo")
            coroutineScope.launch {
                delay(200)
                when (destination) {
                    "transactions_preferences" -> navController.navigate(PrefsScreen.TransactionsScreen.route)
                    "sync_preferences" -> navController.navigate(PrefsScreen.SynchronizationScreen.route)
                    "database_preferences" -> navController.navigate(PrefsScreen.DatabaseScreen.route)
                    "shared_data_preferences" -> navController.navigate(PrefsScreen.SharedDataScreen.route)
                }
            }
        }
    }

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
                    PreferenceScreen.SharedData -> {
                        if (isProVersion)
                            navController.navigate(PrefsScreen.SharedDataScreen.route)
                        else
                            navController.navigate(
                                PrefsScreen.UnavailableInFreeVersionScreen.feature("shared-data")
                            )
                    }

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

        composable(route = PrefsScreen.SecurityScreen.route) { backStackEntry ->
            val securityPreferencesViewModel =
                hiltViewModel<SecurityPreferencesViewModel>(backStackEntry)
            SecurityPreferencesScreen(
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

        composable(
            route = PrefsScreen.SecurityPinEnterScreen.route + "?mode={mode}",
            arguments = listOf(navArgument("mode") { type = NavType.StringType })
        ) { backStackEntry ->
            val securityScreenEntry =
                remember(backStackEntry) { navController.getBackStackEntry(PrefsScreen.SecurityScreen.route) }
            val securityPreferencesViewModel =
                hiltViewModel<SecurityPreferencesViewModel>(securityScreenEntry)

            val mode = PinEnterMode.valueOf(backStackEntry.arguments?.getString("mode") ?: "")
            PinEnterScreen(
                mode = mode,
                isCorrect = securityPreferencesViewModel::isCorrectPin,
                onEnter = {
                    if (it.isNotBlank()) {
                        when (mode) {
                            PinEnterMode.Create -> {
                                securityPreferencesViewModel.setPin(it)
                                securityPreferencesViewModel.setPasswordProtection(true)
                            }

                            PinEnterMode.AskToDisable -> {
                                securityPreferencesViewModel.setPasswordProtection(false)
                                securityPreferencesViewModel.setUseBiometric(false)
                            }

                            PinEnterMode.Update ->
                                securityPreferencesViewModel.setPin(it)

                            else -> {}
                        }
                    }
                    navController.popBackStack()
                },
                useBiometrics = securityPreferencesViewModel.useBiometricValue
            )
        }

        composable(route = PrefsScreen.ApplicationScreen.route) {
            ApplicationPreferencesContent()
        }

        composable(route = PrefsScreen.TransactionsScreen.route) {
            TransactionsPreferencesContent()
        }

        composable(route = PrefsScreen.ShortcutsScreen.route) { backStackEntry ->
            val shortcutsViewmodel = hiltViewModel<ShortcutsViewModel>(backStackEntry)
            ShortcutsPreferencesScreen(shortcutsViewmodel) { shortcutId ->
                navController.navigate(
                    if (shortcutId.isNullOrEmpty())
                        PrefsScreen.ShortcutEditScreen.route
                    else
                        PrefsScreen.ShortcutEditScreen.edit(shortcutId)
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
            val shortcutEditViewModel: ShortcutEditViewModel = hiltViewModel(backStackEntry)
            shortcutEditViewModel.setShortcutId(shortcutId)
            val shortcutsViewmodel =
                hiltViewModel<ShortcutsViewModel>(navController.previousBackStackEntry!!)

            ShortcutEditPreferencesScreen(
                viewModel = shortcutEditViewModel,
                onCategoryChangeRequest = {
                    navController.navigate(
                        if (it != null)
                            PrefsScreen.CategorySelectScreen.selected(it)
                        else
                            PrefsScreen.CategorySelectScreen.route
                    )
                },
                onReceiverChangeRequest = {
                    navController.navigate(
                        if (it != null)
                            PrefsScreen.ReceiverSelectScreen.selected(it)
                        else
                            PrefsScreen.ReceiverSelectScreen.route
                    )
                },
                onAccountSelectRequest = {
                    navController.navigate(
                        if (it != null)
                            PrefsScreen.AccountSelectScreen.selected(it)
                        else
                            PrefsScreen.AccountSelectScreen.route
                    )
                },
                onProjectSelectRequest = {
                    navController.navigate(
                        if (it != null)
                            PrefsScreen.ProjectSelectScreen.selected(it)
                        else
                            PrefsScreen.ProjectSelectScreen.route
                    )
                },
                onGoBack = {
                    shortcutsViewmodel.refreshList()
                    navController.popBackStack()
                }
            )
        }

        dialog(
            route = PrefsScreen.CategorySelectScreen.route + "?categoryId={categoryId}&accountId={accountId}",
            arguments = listOf(
                navArgument("categoryId") {
                    type = NavType.StringType
                    nullable = true
                },
                navArgument("accountId") {
                    type = NavType.StringType
                    nullable = true
                }
            )
        ) { backStackEntry ->
            val shortcutEditViewModel: ShortcutEditViewModel =
                hiltViewModel(navController.previousBackStackEntry!!)
            val categoriesViewModel = hiltViewModel<CategorySelectViewModel>()
            val topCategories by categoriesViewModel.topFrequentCategories.collectAsState(initial = persistentListOf())
            val categories by categoriesViewModel.categories.collectAsState(initial = persistentListOf())
            val selectedId =
                remember { backStackEntry.arguments?.getString("categoryId")?.toUUID() }

            CategoryAndAccountSelectDialogContent(
                topCategories = topCategories,
                categories = categories,
                selectedCategory = selectedId,
                onFilterChange = categoriesViewModel::setFilter,
                onCategorySelect = { category ->
                    shortcutEditViewModel.setCategoryId(category.id)
                    navController.popBackStack()
                }
            )
        }

        dialog(
            route = PrefsScreen.ReceiverSelectScreen.route + "?receiverId={receiverId}",
            arguments = listOf(navArgument("receiverId") {
                type = NavType.StringType
                nullable = true
            })
        ) { backStackEntry ->
            val receiversViewModel = hiltViewModel<ReceiversViewModel>()
            val shortcutEditViewModel: ShortcutEditViewModel =
                hiltViewModel(navController.previousBackStackEntry!!)

            val selectedId =
                remember { backStackEntry.arguments?.getString("receiverId")?.toUUID() }
            val receivers by receiversViewModel.receivers.collectAsState(initial = emptyList())
            ReceiverSelectDialogContent(
                receivers = receivers.toImmutableList(),
                scrollToItem = selectedId,
                onQueryChange = { receiversViewModel.setQuery(it) },
                onSelected = { receiver ->
                    shortcutEditViewModel.setReceiverId(receiver.id)
                    navController.popBackStack()
                },
                isSearchActive = receiversViewModel.activateReceiverSearch
            )
        }

        dialog(
            route = PrefsScreen.AccountSelectScreen.route + "?accountId={accountId}",
            arguments = listOf(navArgument("accountId") {
                type = NavType.StringType
                nullable = true
            })
        ) { backStackEntry ->
            val accountId = backStackEntry.arguments?.getString("accountId")?.toUUID()

            val accountListViewModel = hiltViewModel<AccountListViewModel>()
            val accounts by accountListViewModel.accounts.collectAsState()
            val shortcutEditViewModel: ShortcutEditViewModel =
                hiltViewModel(navController.previousBackStackEntry!!)
            AccountSelectDialogContent(
                accounts = accounts,
                onAccountSelected = { account ->
                    shortcutEditViewModel.setAccountId(account.id)
                    navController.popBackStack()
                },
                selectedAccount = accountId
            )
        }

        dialog(
            route = PrefsScreen.ProjectSelectScreen.route + "?projectId={projectId}",
            arguments = listOf(navArgument("projectId") {
                type = NavType.StringType
                nullable = true
            })
        ) { backStackEntry ->
            val projectsViewModel = hiltViewModel<ProjectsViewModel>()
            val shortcutEditViewModel: ShortcutEditViewModel =
                hiltViewModel(navController.previousBackStackEntry!!)

            val selectedId =
                remember { backStackEntry.arguments?.getString("receiverId")?.toUUID() }
            val projects by projectsViewModel.projectsTree.collectAsState(initial = emptyList())
            ProjectSelectDialogContent(
                projects = projects.toImmutableList(),
                scrollToItem = selectedId,
                onQueryChange = { projectsViewModel.setQuery(it) },
                onSelected = { project ->
                    shortcutEditViewModel.setProjectId(project.id)
                    navController.popBackStack()
                },
                isSearchActive = projectsViewModel.activateProjectSearch
            )
        }

        composable(route = PrefsScreen.ConfirmationsScreen.route) {
            ConfirmationsPreferencesContent()
        }

        composable(route = PrefsScreen.DatabaseScreen.route) {
            DatabasePreferencesContent(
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

        composable(route = PrefsScreen.DatabaseCsvImportScreen.route) {
            if (viewModel.isProVersionValue)
                CsvImportScreen { navController.popBackStack() }
            else {
                navController.popBackStack()
                navController.navigate(
                    PrefsScreen.UnavailableInFreeVersionScreen.feature("csv-import")
                )
            }
        }

        composable(route = PrefsScreen.SynchronizationScreen.route) {
            SynchronizationPreferencesContent(
                syncViewModel,
                onLogScreen = { navController.navigate(PrefsScreen.SynchronizationLogScreen.route) },
                onGoBack = onNavigateBack
            )
        }

        composable(route = PrefsScreen.SynchronizationLogScreen.route) {
            SynchronizationLogScreen()
        }

        composable(route = PrefsScreen.SharedDataScreen.route) {
            SharedDataPreferencesScreen(
                isSyncEnabled = viewModel.isSyncEnabled,
                isProVersion = viewModel.isProVersionValue,
                onGoBack = {
                    navController.popBackStack()
                },
                onGotoSync = {
                    navController.popBackStack()
                    navController.navigate(PrefsScreen.SynchronizationScreen.route)
                }
            )
        }

        composable(route = PrefsScreen.NotificationsScreen.route) {
            NotificationsPreferencesContent()
        }

        composable(route = PrefsScreen.AnalyticsScreen.route) {
            AnalyticsContent()
        }

        composable(route = PrefsScreen.AboutScreen.route) {
            AppAboutContent(
                isProVersion = isProVersion,
                purchaseStatus = proVersionStatus,
                isRussian = viewModel.isRussian,
                onRequestPurchase = { billingHelper.purchaseProVersion() },
                onRestorePurchase = { billingHelper.checkPurchase() }
            )
        }

        dialog(
            route = PrefsScreen.UnavailableInFreeVersionScreen.route + "?feature={feature}",
            arguments = listOf(navArgument("feature") {
                type = NavType.StringType
                nullable = true
            })
        ) { backStackEntry ->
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
                            "shared-data" -> R.string.prefs_purchase_unlock_title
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
                            "shared-data" -> R.string.prefs_purchase_unlock_shared_data
                            "csv-export" -> R.string.prefs_database_export_csv_not_available
                            "excel-export" -> R.string.prefs_database_export_excel_not_available
                            "csv-import" -> R.string.prefs_database_import_from_csv_not_available_in_free_version
                            else -> R.string.prefs_purchase_unlock_shared_data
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
