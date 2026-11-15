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
import androidx.navigation.compose.composable
import androidx.navigation.compose.dialog
import androidx.navigation.compose.navigation
import androidx.navigation.navDeepLink
import androidx.navigation.toRoute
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
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.toUUID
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
import ru.alexeystarchikov.moneywallet.preferences.domain.PrefsRoutes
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

    navigation<PrefsRoutes.Root>(startDestination = PrefsRoutes.List) {
        composable<PrefsRoutes.List> { backStackEntry ->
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
                        PreferenceScreen.Security -> navController.navigate(PrefsRoutes.Security)
                        PreferenceScreen.Application -> navController.navigate(PrefsRoutes.Application)
                        PreferenceScreen.Transactions -> navController.navigate(PrefsRoutes.Transactions())
                        PreferenceScreen.Confirmations -> navController.navigate(PrefsRoutes.Confirmations)
                        PreferenceScreen.Database -> navController.navigate(PrefsRoutes.Database())
                        PreferenceScreen.Synchronization -> navController.navigate(PrefsRoutes.Synchronization())
                        PreferenceScreen.Analytics -> navController.navigate(PrefsRoutes.Analytics)
                        PreferenceScreen.AppAbout -> navController.navigate(MainRoutes.AppAbout)
                        else ->
                            if (it is PreferenceScreen.Custom) {
                                navController.navigate(PrefsRoutes.PlatformSection(it.name))
                            }
                    }
                }
            }
        }

        composable<PrefsRoutes.Security> { backStackEntry ->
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
                            navController.navigate(PrefsRoutes.SecurityPinEnter(PinEnterMode.Create))
                        else
                            navController.navigate(PrefsRoutes.SecurityPinEnter(PinEnterMode.AskToDisable))
                    },
                    onChangePin = { navController.navigate(PrefsRoutes.SecurityPinEnter(PinEnterMode.Update)) }
                )
            }
        }

        composable<PrefsRoutes.SecurityPinEnter> { backStackEntry ->
            val securityScreenEntry =
                remember(backStackEntry) {
                    try {
                        navController.getBackStackEntry<PrefsRoutes.Security>()
                    } catch (_: Throwable) {
                        null
                    }
                }
            val securityPreferencesViewModel =
                koinViewModel<SecurityPreferencesViewModel>(
                    viewModelStoreOwner = securityScreenEntry ?: backStackEntry
                )

            val mode = backStackEntry.toRoute<PrefsRoutes.SecurityPinEnter>().pinEnterMode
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

        composable<PrefsRoutes.Application> {
            PreferenceScaffold(
                title = stringResource(Res.string.prefs_application),
                onGoBack = { navController.navigateUp() }
            ) { innerPaddings ->
                ApplicationPreferencesContent(Modifier.padding(innerPaddings))
            }
        }

        composable<PrefsRoutes.Transactions>(
            deepLinks = listOf(navDeepLink { uriPattern = PrefsRoutes.Transactions.DEEP_LINK })
        ) {
            val scrollTo = it.toRoute<PrefsRoutes.Transactions>().scrollTo ?: ""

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

        composable<PrefsRoutes.ShortcutEdit> { backStackEntry ->
            val shortcutId = backStackEntry.toRoute<PrefsRoutes.ShortcutEdit>().shortcutId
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
                        navController.navigate(PrefsRoutes.CategorySelect(categoryId = it?.asString()))
                    },
                    onReceiverChangeRequest = {
                        navController.navigate(PrefsRoutes.ReceiverSelect(it?.asString()))
                    },
                    onAccountSelectRequest = {
                        navController.navigate(PrefsRoutes.AccountSelect(it?.asString()))
                    },
                    onProjectSelectRequest = {
                        navController.navigate(PrefsRoutes.ProjectSelect(it?.asString()))
                    },
                    onGoBack = {
                        shortcutsViewmodel.refreshList()
                        navController.popBackStack()
                    }
                )
            }
        }

        dialog<PrefsRoutes.CategorySelect> { backStackEntry ->
            val shortcutEditViewModel: ShortcutEditViewModel =
                koinViewModel(viewModelStoreOwner = navController.previousBackStackEntry!!)
            val categoriesViewModel = koinViewModel<CategorySelectViewModel>()
            val topCategories by categoriesViewModel.topFrequentCategories.collectAsState(initial = persistentListOf())
            val categories by categoriesViewModel.categories.collectAsState(initial = persistentListOf())
            val selectedId =
                remember { backStackEntry.toRoute<PrefsRoutes.CategorySelect>().categoryId?.toUUID() }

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

        dialog<PrefsRoutes.ReceiverSelect> { backStackEntry ->
            val receiversViewModel = koinViewModel<ReceiversViewModel>()
            val shortcutEditViewModel: ShortcutEditViewModel =
                koinViewModel(viewModelStoreOwner = navController.previousBackStackEntry!!)

            val selectedId =
                remember { backStackEntry.toRoute<PrefsRoutes.ReceiverSelect>().receiverId?.toUUID() }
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

        dialog<PrefsRoutes.AccountSelect> { backStackEntry ->
            val accountId = backStackEntry.toRoute<PrefsRoutes.AccountSelect>().accountId?.toUUID()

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

        dialog<PrefsRoutes.ProjectSelect> { backStackEntry ->
            val projectsViewModel = koinViewModel<ProjectsViewModel>()
            val shortcutEditViewModel: ShortcutEditViewModel =
                koinViewModel(viewModelStoreOwner = navController.previousBackStackEntry!!)

            val selectedId =
                remember { backStackEntry.toRoute<PrefsRoutes.ProjectSelect>().projectId?.toUUID() }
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

        composable<PrefsRoutes.Confirmations> {
            PreferenceScaffold(
                title = stringResource(Res.string.prefs_confirmations),
                onGoBack = { navController.navigateUp() }
            ) { innerPaddings ->
                ConfirmationsPreferencesContent(Modifier.padding(innerPaddings))
            }
        }

        composable<PrefsRoutes.Database>(
            deepLinks = listOf(navDeepLink { uriPattern = PrefsRoutes.Database.DEEP_LINK })
        ) {
            val notificationId =
                it.toRoute<PrefsRoutes.Database>().notificationId?.toIntOrNull()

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
                    onNavigateToImport = {
                        navController.navigate(PrefsRoutes.DatabaseCsvImport)
                    }
                )
            }
        }

        composable<PrefsRoutes.Synchronization>(
            deepLinks = listOf(navDeepLink { uriPattern = PrefsRoutes.Synchronization.DEEP_LINK })
        ) {
            val syncViewModel = koinViewModel<SynchronizationPreferencesViewModel>()
            val route = it.toRoute<PrefsRoutes.Synchronization>()
            val action = route.action
            val notificationId = route.notificationId?.toIntOrNull()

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
                    onLogScreen = { navController.navigate(PrefsRoutes.SynchronizationLog) }
                )
            }
        }

        composable<PrefsRoutes.DatabaseCsvImport> {
            PreferenceScaffold(
                title = stringResource(Res.string.prefs_database_import_from_csv_title),
                onGoBack = { navController.navigateUp() }
            ) { innerPaddings ->
                CsvImportScreen(Modifier.padding(innerPaddings)) { navController.navigateUp() }
            }
        }

        composable<PrefsRoutes.SynchronizationLog> {
            PreferenceScaffold(
                title = stringResource(Res.string.prefs_sync_view_sync_log),
                onGoBack = { navController.navigateUp() }
            ) { innerPaddings ->
                SynchronizationLogScreen(Modifier.padding(innerPaddings))
            }
        }

        composable<PrefsRoutes.Analytics> {
            PreferenceScaffold(
                title = stringResource(Res.string.prefs_analytics),
                onGoBack = { navController.navigateUp() }
            ) { innerPaddings ->
                AnalyticsContent(Modifier.padding(innerPaddings))
            }
        }

        composable<PrefsRoutes.PlatformSection> { backStackEntry ->
            val name = backStackEntry.toRoute<PrefsRoutes.PlatformSection>().name
            val customSection = customSections.find { it.name == name } ?: return@composable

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
