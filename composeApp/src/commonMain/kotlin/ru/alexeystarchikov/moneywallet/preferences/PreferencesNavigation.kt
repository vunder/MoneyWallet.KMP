package ru.alexeystarchikov.moneywallet.preferences

import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.compose.dialog
import androidx.navigation.compose.navigation
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink
import androidx.savedstate.read
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.prefs_activity_title
import moneywallet.composeapp.generated.resources.prefs_analytics
import moneywallet.composeapp.generated.resources.prefs_application
import moneywallet.composeapp.generated.resources.prefs_confirmations
import moneywallet.composeapp.generated.resources.prefs_database
import moneywallet.composeapp.generated.resources.prefs_database_import_from_csv_title
import moneywallet.composeapp.generated.resources.prefs_security
import moneywallet.composeapp.generated.resources.prefs_shortcuts_create
import moneywallet.composeapp.generated.resources.prefs_shortcuts_edit
import moneywallet.composeapp.generated.resources.prefs_sync
import moneywallet.composeapp.generated.resources.prefs_sync_view_sync_log
import moneywallet.composeapp.generated.resources.prefs_transactions
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.mp.KoinPlatform
import ru.alexeystarchikov.moneywallet.application.CategorySelectViewModel
import ru.alexeystarchikov.moneywallet.domain.AppServices
import ru.alexeystarchikov.moneywallet.extensions.getUuidOrNull
import ru.alexeystarchikov.moneywallet.main_screen.accounts.application.AccountListViewModel
import ru.alexeystarchikov.moneywallet.main_screen.domain.MainRoutes
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.preferences.analytics.presentation.AnalyticsContent
import ru.alexeystarchikov.moneywallet.preferences.app.presentation.ApplicationPreferencesContent
import ru.alexeystarchikov.moneywallet.preferences.application.PreferencesViewModel
import ru.alexeystarchikov.moneywallet.preferences.confirmations.presentation.ConfirmationsPreferencesContent
import ru.alexeystarchikov.moneywallet.preferences.csv_import.prefentation.CsvImportScreen
import ru.alexeystarchikov.moneywallet.preferences.database.presentation.DatabasePreferencesContent
import ru.alexeystarchikov.moneywallet.preferences.domain.PreferenceScreen
import ru.alexeystarchikov.moneywallet.preferences.domain.PrefsScreen
import ru.alexeystarchikov.moneywallet.preferences.presentation.PreferenceScaffold
import ru.alexeystarchikov.moneywallet.preferences.presentation.PreferencesListContent
import ru.alexeystarchikov.moneywallet.preferences.security.application.SecurityPreferencesViewModel
import ru.alexeystarchikov.moneywallet.preferences.security.domain.PinEnterMode
import ru.alexeystarchikov.moneywallet.preferences.security.presentation.PinEnterScreen
import ru.alexeystarchikov.moneywallet.preferences.security.presentation.SecurityPreferencesScreen
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.application.ShortcutEditViewModel
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.application.ShortcutsViewModel
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.presentation.ShortcutEditPreferencesScreen
import ru.alexeystarchikov.moneywallet.preferences.synchronization.application.SynchronizationPreferencesViewModel
import ru.alexeystarchikov.moneywallet.preferences.synchronization.presentation.SynchronizationLogScreen
import ru.alexeystarchikov.moneywallet.preferences.synchronization.presentation.SynchronizationPreferencesContent
import ru.alexeystarchikov.moneywallet.preferences.transactions.presentation.TransactionsPreferencesContent
import ru.alexeystarchikov.moneywallet.presentation.dialogs.AccountSelectDialogContent
import ru.alexeystarchikov.moneywallet.presentation.dialogs.CategoryAndAccountSelectDialogContent
import ru.alexeystarchikov.moneywallet.presentation.dialogs.ProjectSelectDialogContent
import ru.alexeystarchikov.moneywallet.presentation.dialogs.ReceiverSelectDialogContent
import ru.alexeystarchikov.moneywallet.toImmutableList
import ru.alexeystarchikov.moneywallet.viewModels.ProjectsViewModel
import ru.alexeystarchikov.moneywallet.viewModels.ReceiversViewModel

fun NavGraphBuilder.preferencesNavigation(navController: NavHostController) {
    val customSections =
        KoinPlatform.getKoin().getAll<PlatformSpecificPreferenceSection>().toImmutableList()

    navigation(route = PrefsScreen.Root.route, startDestination = PrefsScreen.ListScreen.route) {
        composable(route = PrefsScreen.ListScreen.route) { backStackEntry ->
            val viewModel =
                koinViewModel<PreferencesViewModel>(viewModelStoreOwner = backStackEntry)
            val syncViewModel = koinViewModel<SynchronizationPreferencesViewModel>()

            PreferenceScaffold(
                title = stringResource(Res.string.prefs_activity_title),
                onGoBack = { navController.navigateUp() }
            ) { innerPaddings ->
                val extendedPreferences by viewModel.extendedPreferences.collectAsState()
                val syncStatus by syncViewModel.latestStatusFlow.collectAsState(initial = null)

                PreferencesListContent(
                    modifier = Modifier.padding(innerPaddings),
                    syncStatus = syncStatus,
                    extendedPreferences = extendedPreferences,
                    customSections = customSections
                ) {
                    when (it) {
                        PreferenceScreen.Security -> navController.navigate(PrefsScreen.SecurityScreen.route)
                        PreferenceScreen.Application -> navController.navigate(PrefsScreen.ApplicationScreen.route)
                        PreferenceScreen.Transactions -> navController.navigate(PrefsScreen.TransactionsScreen.route)
                        PreferenceScreen.Confirmations -> navController.navigate(PrefsScreen.ConfirmationsScreen.route)
                        PreferenceScreen.Database -> navController.navigate(PrefsScreen.DatabaseScreen.route)
                        PreferenceScreen.Synchronization -> navController.navigate(PrefsScreen.SynchronizationScreen.route)
                        PreferenceScreen.Analytics -> navController.navigate(PrefsScreen.AnalyticsScreen.route)
                        PreferenceScreen.AppAbout -> navController.navigate(MainRoutes.AppAbout)
                        else ->
                            if (it is PreferenceScreen.Custom) {
                                navController.navigate(it.route)
                            }
                    }
                }
            }
        }

        composable(route = PrefsScreen.SecurityScreen.route) { backStackEntry ->
            val securityPreferencesViewModel =
                koinViewModel<SecurityPreferencesViewModel>(viewModelStoreOwner = backStackEntry)

            PreferenceScaffold(
                title = stringResource(Res.string.prefs_security),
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

        composable(
            route = PrefsScreen.SecurityPinEnterScreen.route + "?mode={mode}",
            arguments = listOf(navArgument("mode") { type = NavType.StringType })
        ) { backStackEntry ->
            val securityScreenEntry =
                remember(backStackEntry) {
                    try {
                        navController.getBackStackEntry(PrefsScreen.SecurityScreen.route)
                    } catch (_: Throwable) {
                        null
                    }
                }
            val securityPreferencesViewModel =
                koinViewModel<SecurityPreferencesViewModel>(
                    viewModelStoreOwner = securityScreenEntry ?: backStackEntry
                )

            val mode =
                PinEnterMode.valueOf(backStackEntry.arguments?.read { getStringOrNull("mode") }
                    ?: "")
            PreferenceScaffold(
                title = stringResource(Res.string.prefs_security),
                onGoBack = { navController.navigateUp() }
            ) { innerPaddings ->
                val useBiometric = securityPreferencesViewModel.useBiometric.collectAsState()

                PinEnterScreen(
                    modifier = Modifier.padding(innerPaddings),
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
                    useBiometrics = useBiometric.value
                )
            }
        }

        composable(route = PrefsScreen.ApplicationScreen.route) {
            PreferenceScaffold(
                title = stringResource(Res.string.prefs_application),
                onGoBack = { navController.navigateUp() }
            ) { innerPaddings ->
                ApplicationPreferencesContent(Modifier.padding(innerPaddings))
            }
        }

        composable(
            route = PrefsScreen.TransactionsScreen.route + "?scrollTo={scrollTo}",
            deepLinks = listOf(navDeepLink {
                uriPattern = "mwapp://prefs/transactions_preferences?scrollTo={scrollTo}"
            }),
            arguments = listOf(navArgument("scrollTo") {
                type = NavType.StringType
                defaultValue = null
                nullable = true
            })
        ) {
            val scrollTo = it.arguments?.read { getStringOrNull("scrollTo") } ?: ""

            PreferenceScaffold(
                title = stringResource(Res.string.prefs_transactions),
                onGoBack = { navController.navigateUp() }
            ) { innerPaddings ->
                TransactionsPreferencesContent(
                    modifier = Modifier.padding(innerPaddings),
                    destination = scrollTo
                )
            }
        }

//        composable(route = PrefsScreen.ShortcutsScreen.route) { backStackEntry ->
//            val shortcutsViewmodel =
//                koinViewModel<ShortcutsViewModel>(viewModelStoreOwner = backStackEntry)
//            PreferenceScaffold(
//                title = stringResource(Res.string.prefs_shortcuts),
//                onGoBack = { navController.navigateUp() }
//            ) { innerPaddings ->
//                ShortcutsPreferencesScreen(
//                    modifier = Modifier.padding(innerPaddings),
//                    viewModel = shortcutsViewmodel
//                ) { shortcutId ->
//                    navController.navigate(
//                        if (shortcutId.isNullOrEmpty())
//                            PrefsScreen.ShortcutEditScreen.route
//                        else
//                            PrefsScreen.ShortcutEditScreen.edit(shortcutId)
//                    )
//                }
//            }
//        }

        composable(
            route = PrefsScreen.ShortcutEditScreen.route + "?shortcutId={shortcutId}",
            arguments = listOf(navArgument("shortcutId") {
                type = NavType.StringType
                nullable = true
            })
        ) { backStackEntry ->
            val shortcutId = backStackEntry.arguments?.read { getStringOrNull("shortcutId") }
            val shortcutEditViewModel: ShortcutEditViewModel =
                koinViewModel(viewModelStoreOwner = backStackEntry)
            shortcutEditViewModel.setShortcutId(shortcutId)
            val shortcutsViewmodel =
                koinViewModel<ShortcutsViewModel>(viewModelStoreOwner = navController.previousBackStackEntry!!)

            PreferenceScaffold(
                title = stringResource(
                    if (shortcutId.isNullOrBlank())
                        Res.string.prefs_shortcuts_create
                    else
                        Res.string.prefs_shortcuts_edit
                ),
                onGoBack = { navController.navigateUp() }
            ) { innerPaddings ->
                ShortcutEditPreferencesScreen(
                    modifier = Modifier.padding(innerPaddings).imePadding(),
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
                koinViewModel(viewModelStoreOwner = navController.previousBackStackEntry!!)
            val categoriesViewModel = koinViewModel<CategorySelectViewModel>()
            val topCategories by categoriesViewModel.topFrequentCategories.collectAsState(initial = persistentListOf())
            val categories by categoriesViewModel.categories.collectAsState(initial = persistentListOf())
            val selectedId =
                remember { backStackEntry.arguments?.read { getUuidOrNull("categoryId") } }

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
            val receiversViewModel = koinViewModel<ReceiversViewModel>()
            val shortcutEditViewModel: ShortcutEditViewModel =
                koinViewModel(viewModelStoreOwner = navController.previousBackStackEntry!!)

            val selectedId =
                remember { backStackEntry.arguments?.read { getUuidOrNull("receiverId") } }
            val uiState by receiversViewModel.uiState.collectAsState(initial = ReceiversViewModel.UiState.EMPTY)

            ReceiverSelectDialogContent(
                receivers = uiState.receivers,
                scrollToItem = selectedId,
                onQueryChange = { receiversViewModel.setQuery(it) },
                onSelected = { receiver ->
                    shortcutEditViewModel.setReceiverId(receiver.id)
                    navController.popBackStack()
                },
                isSearchActive = uiState.activateReceiverSearch
            )
        }

        dialog(
            route = PrefsScreen.AccountSelectScreen.route + "?accountId={accountId}",
            arguments = listOf(navArgument("accountId") {
                type = NavType.StringType
                nullable = true
            })
        ) { backStackEntry ->
            val accountId = backStackEntry.arguments?.read { getUuidOrNull("accountId") }

            val accountListViewModel = koinViewModel<AccountListViewModel>()
            val accounts by accountListViewModel.accounts.collectAsState(initial = persistentListOf())
            val shortcutEditViewModel: ShortcutEditViewModel =
                koinViewModel(viewModelStoreOwner = navController.previousBackStackEntry!!)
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
            val projectsViewModel = koinViewModel<ProjectsViewModel>()
            val shortcutEditViewModel: ShortcutEditViewModel =
                koinViewModel(viewModelStoreOwner = navController.previousBackStackEntry!!)

            val selectedId =
                remember { backStackEntry.arguments?.read { getUuidOrNull("projectId") } }
            val uiState by projectsViewModel.uiState.collectAsState(initial = ProjectsViewModel.UiState.EMPTY)

            ProjectSelectDialogContent(
                projects = uiState.projects,
                scrollToItem = selectedId,
                onQueryChange = { projectsViewModel.setQuery(it) },
                onSelected = { project ->
                    shortcutEditViewModel.setProjectId(project.id)
                    navController.popBackStack()
                },
                isSearchActive = uiState.activateProjectSearch
            )
        }

        composable(route = PrefsScreen.ConfirmationsScreen.route) {
            PreferenceScaffold(
                title = stringResource(Res.string.prefs_confirmations),
                onGoBack = { navController.navigateUp() }
            ) { innerPaddings ->
                ConfirmationsPreferencesContent(Modifier.padding(innerPaddings))
            }
        }

        composable(
            route = PrefsScreen.DatabaseScreen.route,
            deepLinks = listOf(navDeepLink {
                uriPattern =
                    "mwapp://prefs/database_preferences?scrollTo={scrollTo}&notificationId={notificationId}"
            }),
            arguments = listOf(
                navArgument("scrollTo") {
                    type = NavType.StringType
                    defaultValue = null
                    nullable = true
                },
                navArgument("notificationId") {
                    type = NavType.StringType
                    defaultValue = null
                    nullable = true
                }
            )
        ) {
            val scrollTo = it.arguments?.read { getStringOrNull("scrollTo") } ?: ""
            val notificationId =
                it.arguments?.read { getStringOrNull("notificationId")?.toIntOrNull() }

            val appServices = koinInject<AppServices>()
            LaunchedEffect(Unit) {
                if (notificationId != null) {
                    appServices.cancelNotification(notificationId)
                }
            }

            PreferenceScaffold(
                title = stringResource(Res.string.prefs_database),
                onGoBack = { navController.navigateUp() }
            ) { innerPaddings ->
                DatabasePreferencesContent(
                    modifier = Modifier.padding(innerPaddings),
                    destination = scrollTo,
                    onNavigateToImport = {
                        navController.navigate(PrefsScreen.DatabaseCsvImportScreen.route)
                    }
                )
            }
        }

        composable(
            route = PrefsScreen.SynchronizationScreen.route,
            deepLinks = listOf(
                navDeepLink {
                    uriPattern =
                        "mwapp://prefs/sync_preferences?action={action}&notificationId={notificationId}"
                }
            ),
            arguments = listOf(
                navArgument("action") {
                    type = NavType.StringType
                    defaultValue = null
                    nullable = true
                },
                navArgument("notificationId") {
                    type = NavType.StringType
                    defaultValue = null
                    nullable = true
                }
            )
        ) {
            val syncViewModel = koinViewModel<SynchronizationPreferencesViewModel>()
            val action = it.arguments?.read { getStringOrNull("action") }
            val notificationId =
                it.arguments?.read { getStringOrNull("notificationId")?.toIntOrNull() }

            LaunchedEffect(Unit) {
                if (action == "ResetLicense") {
                    syncViewModel.resetLicense()
                }
            }

            val appServices = koinInject<AppServices>()
            LaunchedEffect(Unit) {
                if (notificationId != null) {
                    appServices.cancelNotification(notificationId)
                }
            }

            PreferenceScaffold(
                title = stringResource(Res.string.prefs_sync),
                onGoBack = { navController.navigateUp() }
            ) { innerPaddings ->
                SynchronizationPreferencesContent(
                    modifier = Modifier.padding(innerPaddings),
                    viewModel = syncViewModel,
                    onLogScreen = { navController.navigate(PrefsScreen.SynchronizationLogScreen.route) }
                )
            }
        }

        composable(route = PrefsScreen.DatabaseCsvImportScreen.route) {
            PreferenceScaffold(
                title = stringResource(Res.string.prefs_database_import_from_csv_title),
                onGoBack = { navController.navigateUp() }
            ) { innerPaddings ->
                CsvImportScreen(Modifier.padding(innerPaddings)) { navController.navigateUp() }
            }
        }

        composable(route = PrefsScreen.SynchronizationLogScreen.route) {
            PreferenceScaffold(
                title = stringResource(Res.string.prefs_sync_view_sync_log),
                onGoBack = { navController.navigateUp() }
            ) { innerPaddings ->
                SynchronizationLogScreen(Modifier.padding(innerPaddings))
            }
        }

        composable(route = PrefsScreen.AnalyticsScreen.route) {
            PreferenceScaffold(
                title = stringResource(Res.string.prefs_analytics),
                onGoBack = { navController.navigateUp() }
            ) { innerPaddings ->
                AnalyticsContent(Modifier.padding(innerPaddings))
            }
        }

        for (customSection in customSections) {
            composable(route = customSection.navigationRoute) { backStackEntry ->
                PreferenceScaffold(
                    title = customSection.title(),
                    onGoBack = { navController.navigateUp() }
                ) { innerPaddings ->
                    customSection.Preferences(
                        modifier = Modifier.padding(innerPaddings),
                        backStackEntry = backStackEntry,
                        navController = navController
                    )
                }
            }
        }
    }
}
