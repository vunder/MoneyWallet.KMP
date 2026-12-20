package ru.alexeystarchikov.moneywallet.preferences

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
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
import ru.alexeystarchikov.moneywallet.main_screen.accounts.presentation.toAccountPickerItems
import ru.alexeystarchikov.moneywallet.main_screen.domain.MainRoutes
import ru.alexeystarchikov.moneywallet.navigation.AppNavigator
import ru.alexeystarchikov.moneywallet.navigation.ListDetailPanes
import ru.alexeystarchikov.moneywallet.navigation.dialog
import ru.alexeystarchikov.moneywallet.navigation.flowScopeOwner
import ru.alexeystarchikov.moneywallet.navigation.flowScopeOwnerOrNull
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
import ru.alexeystarchikov.moneywallet.preferences.presentation.sharedPreferenceTitle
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
import ru.alexeystarchikov.moneywallet.presentation.AccountPicker
import ru.alexeystarchikov.moneywallet.presentation.dialogs.CategoryAndAccountSelectDialogContent
import ru.alexeystarchikov.moneywallet.presentation.dialogs.ProjectSelectDialogContent
import ru.alexeystarchikov.moneywallet.presentation.dialogs.ReceiverSelectDialogContent
import ru.alexeystarchikov.moneywallet.toImmutableList
import ru.alexeystarchikov.moneywallet.viewModels.ProjectsViewModel
import ru.alexeystarchikov.moneywallet.viewModels.ReceiversViewModel

/** List-detail scene key of the preferences list and its sections (see [ListDetailPanes]) */
const val PREFERENCES_PANES = "preferences"

fun EntryProviderScope<NavKey>.preferencesNavigation(navigator: AppNavigator) {
    val customSections =
        KoinPlatform.getKoin().getAll<PlatformSpecificPreferenceSection>().toImmutableList()
    val detailPane = ListDetailPanes.detailPane(PREFERENCES_PANES)

    // On wide windows a picked section replaces the open one; on phones the list is on top anyway
    fun openSection(route: NavKey) = navigator.navigate(route, popUpTo = PrefsRoutes.List::class)

        entry<PrefsRoutes.List>(
            metadata = ListDetailPanes.listPane(PREFERENCES_PANES) {
                Surface(Modifier.fillMaxSize()) {}
            }
        ) {
            val viewModel = koinViewModel<PreferencesViewModel>()
            val syncViewModel = koinViewModel<SynchronizationPreferencesViewModel>()

            PreferenceScaffold(
                title = stringResource(Res.string.prefs_activity_title),
                onGoBack = { navigator.navigateUp() }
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
                        PreferenceScreen.Security -> openSection(PrefsRoutes.Security)
                        PreferenceScreen.Application -> openSection(PrefsRoutes.Application)
                        PreferenceScreen.Transactions -> openSection(PrefsRoutes.Transactions())
                        PreferenceScreen.Confirmations -> openSection(PrefsRoutes.Confirmations)
                        PreferenceScreen.Database -> openSection(PrefsRoutes.Database())
                        PreferenceScreen.Synchronization -> openSection(PrefsRoutes.Synchronization())
                        PreferenceScreen.Analytics -> openSection(PrefsRoutes.Analytics)
                        PreferenceScreen.AppAbout -> openSection(MainRoutes.AppAbout)
                        else ->
                            if (it is PreferenceScreen.Custom) {
                                openSection(PrefsRoutes.PlatformSection(it.name))
                            }
                    }
                }
            }
        }

        entry<PrefsRoutes.Security>(metadata = detailPane) {
            val securityPreferencesViewModel = koinViewModel<SecurityPreferencesViewModel>()

            PreferenceScaffold(
                title = stringResource(Res.string.prefs_security),
                onGoBack = { navigator.navigateUp() },
                titleModifier = Modifier.sharedPreferenceTitle(PreferenceScreen.Security)
            ) { innerPaddings ->
                SecurityPreferencesScreen(
                    modifier = Modifier.padding(innerPaddings),
                    viewModel = securityPreferencesViewModel,
                    onSecurityEnableChanged = { enableSecurity ->
                        if (enableSecurity)
                            navigator.navigate(PrefsRoutes.SecurityPinEnter(PinEnterMode.Create))
                        else
                            navigator.navigate(PrefsRoutes.SecurityPinEnter(PinEnterMode.AskToDisable))
                    },
                    onChangePin = { navigator.navigate(PrefsRoutes.SecurityPinEnter(PinEnterMode.Update)) }
                )
            }
        }

        entry<PrefsRoutes.SecurityPinEnter>(metadata = detailPane) { route ->
            val securityPreferencesViewModel =
                koinViewModel<SecurityPreferencesViewModel>(
                    viewModelStoreOwner = flowScopeOwnerOrNull<PrefsRoutes.Security>()
                        ?: checkNotNull(LocalViewModelStoreOwner.current)
                )

            val mode = route.pinEnterMode
            PreferenceScaffold(
                title = stringResource(Res.string.prefs_security),
                onGoBack = { navigator.navigateUp() }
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
                        navigator.popBackStack()
                    },
                    useBiometrics = useBiometric.value
                )
            }
        }

        entry<PrefsRoutes.Application>(metadata = detailPane) {
            PreferenceScaffold(
                title = stringResource(Res.string.prefs_application),
                onGoBack = { navigator.navigateUp() },
                titleModifier = Modifier.sharedPreferenceTitle(PreferenceScreen.Application)
            ) { innerPaddings ->
                ApplicationPreferencesContent(Modifier.padding(innerPaddings))
            }
        }

        entry<PrefsRoutes.Transactions>(metadata = detailPane) {
            val scrollTo = it.scrollTo ?: ""

            PreferenceScaffold(
                title = stringResource(Res.string.prefs_transactions),
                onGoBack = { navigator.navigateUp() },
                titleModifier = Modifier.sharedPreferenceTitle(PreferenceScreen.Transactions)
            ) { innerPaddings ->
                TransactionsPreferencesContent(
                    modifier = Modifier.padding(innerPaddings),
                    destination = scrollTo
                )
            }
        }

        entry<PrefsRoutes.ShortcutEdit>(metadata = detailPane) { route ->
            val shortcutId = route.shortcutId
            val shortcutEditViewModel: ShortcutEditViewModel = koinViewModel()
            shortcutEditViewModel.setShortcutId(shortcutId)
            val shortcutsViewmodel =
                koinViewModel<ShortcutsViewModel>(viewModelStoreOwner = flowScopeOwner<PrefsRoutes.PlatformSection>())

            PreferenceScaffold(
                title = stringResource(
                    if (shortcutId.isNullOrBlank())
                        Res.string.prefs_shortcuts_create
                    else
                        Res.string.prefs_shortcuts_edit
                ),
                onGoBack = { navigator.navigateUp() }
            ) { innerPaddings ->
                ShortcutEditPreferencesScreen(
                    modifier = Modifier.padding(innerPaddings).imePadding(),
                    viewModel = shortcutEditViewModel,
                    onCategoryChangeRequest = {
                        navigator.navigate(PrefsRoutes.CategorySelect(categoryId = it?.asString()))
                    },
                    onReceiverChangeRequest = {
                        navigator.navigate(PrefsRoutes.ReceiverSelect(it?.asString()))
                    },
                    onAccountSelectRequest = {
                        navigator.navigate(PrefsRoutes.AccountSelect(it?.asString()))
                    },
                    onProjectSelectRequest = {
                        navigator.navigate(PrefsRoutes.ProjectSelect(it?.asString()))
                    },
                    onGoBack = {
                        shortcutsViewmodel.refreshList()
                        navigator.popBackStack()
                    }
                )
            }
        }

        dialog<PrefsRoutes.CategorySelect> { route ->
            val shortcutEditViewModel: ShortcutEditViewModel =
                koinViewModel(viewModelStoreOwner = flowScopeOwner<PrefsRoutes.ShortcutEdit>())
            val categoriesViewModel = koinViewModel<CategorySelectViewModel>()
            val topCategories by categoriesViewModel.topFrequentCategories.collectAsState(initial = persistentListOf())
            val categories by categoriesViewModel.categories.collectAsState(initial = persistentListOf())
            val selectedId =
                remember { route.categoryId?.toUUID() }

            CategoryAndAccountSelectDialogContent(
                topCategories = topCategories,
                categories = categories,
                selectedCategory = selectedId,
                onFilterChange = categoriesViewModel::setFilter,
                onCategorySelect = { category ->
                    shortcutEditViewModel.setCategoryId(category.id)
                    navigator.popBackStack()
                }
            )
        }

        dialog<PrefsRoutes.ReceiverSelect> { route ->
            val receiversViewModel = koinViewModel<ReceiversViewModel>()
            val shortcutEditViewModel: ShortcutEditViewModel =
                koinViewModel(viewModelStoreOwner = flowScopeOwner<PrefsRoutes.ShortcutEdit>())

            val selectedId =
                remember { route.receiverId?.toUUID() }
            val uiState by receiversViewModel.uiState.collectAsState(initial = ReceiversViewModel.UiState.EMPTY)

            ReceiverSelectDialogContent(
                receivers = uiState.receivers,
                scrollToItem = selectedId,
                onQueryChange = { receiversViewModel.setQuery(it) },
                onSelected = { receiver ->
                    shortcutEditViewModel.setReceiverId(receiver.id)
                    navigator.popBackStack()
                },
                isSearchActive = uiState.activateReceiverSearch
            )
        }

        dialog<PrefsRoutes.AccountSelect> { route ->
            val accountId = route.accountId?.toUUID()

            val accountListViewModel = koinViewModel<AccountListViewModel>()
            val accounts by accountListViewModel.accounts.collectAsState(initial = persistentListOf())
            val shortcutEditViewModel: ShortcutEditViewModel =
                koinViewModel(viewModelStoreOwner = flowScopeOwner<PrefsRoutes.ShortcutEdit>())
            AccountPicker(
                accounts = remember(accounts) { accounts.toAccountPickerItems() },
                onSelect = {
                    shortcutEditViewModel.setAccountId(it)
                    navigator.popBackStack()
                },
                selectedId = accountId
            )
        }

        dialog<PrefsRoutes.ProjectSelect> { route ->
            val projectsViewModel = koinViewModel<ProjectsViewModel>()
            val shortcutEditViewModel: ShortcutEditViewModel =
                koinViewModel(viewModelStoreOwner = flowScopeOwner<PrefsRoutes.ShortcutEdit>())

            val selectedId =
                remember { route.projectId?.toUUID() }
            val uiState by projectsViewModel.uiState.collectAsState(initial = ProjectsViewModel.UiState.EMPTY)

            ProjectSelectDialogContent(
                projects = uiState.projects,
                scrollToItem = selectedId,
                onQueryChange = { projectsViewModel.setQuery(it) },
                onSelected = { project ->
                    shortcutEditViewModel.setProjectId(project.id)
                    navigator.popBackStack()
                },
                isSearchActive = uiState.activateProjectSearch
            )
        }

        entry<PrefsRoutes.Confirmations>(metadata = detailPane) {
            PreferenceScaffold(
                title = stringResource(Res.string.prefs_confirmations),
                onGoBack = { navigator.navigateUp() },
                titleModifier = Modifier.sharedPreferenceTitle(PreferenceScreen.Confirmations)
            ) { innerPaddings ->
                ConfirmationsPreferencesContent(Modifier.padding(innerPaddings))
            }
        }

        entry<PrefsRoutes.Database>(metadata = detailPane) {
            val notificationId = it.notificationId?.toIntOrNull()

            val appServices = koinInject<AppServices>()
            LaunchedEffect(Unit) {
                if (notificationId != null) {
                    appServices.cancelNotification(notificationId)
                }
            }

            PreferenceScaffold(
                title = stringResource(Res.string.prefs_database),
                onGoBack = { navigator.navigateUp() },
                titleModifier = Modifier.sharedPreferenceTitle(PreferenceScreen.Database)
            ) { innerPaddings ->
                DatabasePreferencesContent(
                    modifier = Modifier.padding(innerPaddings),
                    onNavigateToImport = {
                        navigator.navigate(PrefsRoutes.DatabaseCsvImport)
                    }
                )
            }
        }

        entry<PrefsRoutes.Synchronization>(metadata = detailPane) { route ->
            val syncViewModel = koinViewModel<SynchronizationPreferencesViewModel>()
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
                onGoBack = { navigator.navigateUp() },
                titleModifier = Modifier.sharedPreferenceTitle(PreferenceScreen.Synchronization)
            ) { innerPaddings ->
                SynchronizationPreferencesContent(
                    modifier = Modifier.padding(innerPaddings),
                    viewModel = syncViewModel,
                    onLogScreen = { navigator.navigate(PrefsRoutes.SynchronizationLog) }
                )
            }
        }

        entry<PrefsRoutes.DatabaseCsvImport>(metadata = detailPane) {
            PreferenceScaffold(
                title = stringResource(Res.string.prefs_database_import_from_csv_title),
                onGoBack = { navigator.navigateUp() }
            ) { innerPaddings ->
                CsvImportScreen(Modifier.padding(innerPaddings)) { navigator.navigateUp() }
            }
        }

        entry<PrefsRoutes.SynchronizationLog>(metadata = detailPane) {
            PreferenceScaffold(
                title = stringResource(Res.string.prefs_sync_view_sync_log),
                onGoBack = { navigator.navigateUp() }
            ) { innerPaddings ->
                SynchronizationLogScreen(Modifier.padding(innerPaddings))
            }
        }

        entry<PrefsRoutes.Analytics>(metadata = detailPane) {
            PreferenceScaffold(
                title = stringResource(Res.string.prefs_analytics),
                onGoBack = { navigator.navigateUp() },
                titleModifier = Modifier.sharedPreferenceTitle(PreferenceScreen.Analytics)
            ) { innerPaddings ->
                AnalyticsContent(Modifier.padding(innerPaddings))
            }
        }

        entry<PrefsRoutes.PlatformSection>(metadata = detailPane) { route ->
            val customSection = customSections.find { it.name == route.name } ?: return@entry

            PreferenceScaffold(
                title = customSection.title(),
                onGoBack = { navigator.navigateUp() },
                titleModifier = Modifier.sharedPreferenceTitle(PreferenceScreen.Custom(customSection.name))
            ) { innerPaddings ->
                customSection.Preferences(
                    modifier = Modifier.padding(innerPaddings),
                    navigator = navigator
                )
            }
        }
}
