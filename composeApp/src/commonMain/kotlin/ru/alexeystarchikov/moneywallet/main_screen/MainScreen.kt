package ru.alexeystarchikov.moneywallet.main_screen

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import moneywallet.composeapp.generated.resources.dashboard_add_transaction
import moneywallet.composeapp.generated.resources.main_add_account
import moneywallet.composeapp.generated.resources.main_add_account_group
import moneywallet.composeapp.generated.resources.main_add_schedule
import moneywallet.composeapp.generated.resources.budget_add
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteItem
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldDefaults
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.account_group_view_accounts
import moneywallet.composeapp.generated.resources.account_group_view_groups
import moneywallet.composeapp.generated.resources.app_name
import moneywallet.composeapp.generated.resources.baseline_dashboard_24
import moneywallet.composeapp.generated.resources.baseline_folder_24
import moneywallet.composeapp.generated.resources.baseline_format_list_bulleted_24
import moneywallet.composeapp.generated.resources.baseline_list_24
import moneywallet.composeapp.generated.resources.baseline_more_vert_24
import moneywallet.composeapp.generated.resources.baseline_schedule_24
import moneywallet.composeapp.generated.resources.calendar_view_title
import moneywallet.composeapp.generated.resources.catalogs_activity_title
import moneywallet.composeapp.generated.resources.ic_account_balance_wallet_black_24dp
import moneywallet.composeapp.generated.resources.prefs_about
import moneywallet.composeapp.generated.resources.prefs_activity_title
import moneywallet.composeapp.generated.resources.title_accounts
import moneywallet.composeapp.generated.resources.title_activity_currencies
import moneywallet.composeapp.generated.resources.title_activity_reports
import moneywallet.composeapp.generated.resources.title_budgets
import moneywallet.composeapp.generated.resources.title_review
import moneywallet.composeapp.generated.resources.title_schedule
import moneywallet.composeapp.generated.resources.transactions_on_map
import moneywallet.loancalculator.generated.resources.loan_calculator_title
import moneywallet.projection.generated.resources.projection
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.accounts.domain.AccountDetailsRoutes
import ru.alexeystarchikov.moneywallet.accounts.domain.AccountRoutes
import ru.alexeystarchikov.moneywallet.accounts.presentation.edit.UnsavedChangesGuard
import ru.alexeystarchikov.moneywallet.application.ScanQrCodeViewModel
import ru.alexeystarchikov.moneywallet.currencies.navigateToCurrencies
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.loanCalculator.navigateToLoanCalculator
import ru.alexeystarchikov.moneywallet.main_screen.accounts.application.AccountGroupListViewModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.application.AccountListViewModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.presentation.AccountsAndGroupsScreen
import ru.alexeystarchikov.moneywallet.main_screen.application.MainViewModel
import ru.alexeystarchikov.moneywallet.main_screen.budgets.application.BudgetsViewModel
import ru.alexeystarchikov.moneywallet.main_screen.budgets.domain.BudgetRoutes
import ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation.list.BudgetListScreen
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.application.DashboardViewModel
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.presentation.DashboardScreen
import ru.alexeystarchikov.moneywallet.main_screen.domain.MainRoutes
import ru.alexeystarchikov.moneywallet.main_screen.presentation.ScanQrButtonComponent
import ru.alexeystarchikov.moneywallet.main_screen.presentation.SyncButtonComponent
import ru.alexeystarchikov.moneywallet.main_screen.schedule.application.ScheduledTransactionsViewModel
import ru.alexeystarchikov.moneywallet.main_screen.schedule.presentation.ScheduleScreen
import ru.alexeystarchikov.moneywallet.navigation.AppNavigator
import ru.alexeystarchikov.moneywallet.preferences.domain.PrefsRoutes
import ru.alexeystarchikov.moneywallet.presentation.ContextMenuText
import ru.alexeystarchikov.moneywallet.presentation.ui.topAppBarColorsDefault
import ru.alexeystarchikov.moneywallet.projection.navigateToAccountProjection
import ru.alexeystarchikov.moneywallet.projection.navigateToProjection
import ru.alexeystarchikov.moneywallet.reports.domain.ReportRoutes
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.TransactionEditRoutes
import ru.alexeystarchikov.moneywallet.transactions.domain.TransactionsRoutes

@Composable
fun MainScreen(
    navigator: AppNavigator,
    viewModel: MainViewModel,
    scanViewModel: ScanQrCodeViewModel,
    dashboardViewModel: DashboardViewModel,
    scheduleViewModel: ScheduledTransactionsViewModel,
    budgetsViewModel: BudgetsViewModel,
    accountListViewModel: AccountListViewModel,
    accountGroupsViewModel: AccountGroupListViewModel,
    activeTab: String,
    accountDetailsBeside: Boolean,
    accountEditGuard: UnsavedChangesGuard,
    tabChangeCallBack: () -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { 4 })
    LaunchedEffect(pagerState.settledPage) {
        viewModel.trackScreen(
            when (pagerState.settledPage) {
                0 -> "main-dashboard"
                1 -> "main-accounts-or-groups"
                2 -> "main-schedule"
                3 -> "main-budgets"
                else -> ""
            }
        )
        tabChangeCallBack()
    }
    LaunchedEffect(activeTab) {
        if (activeTab == "schedule")
            pagerState.scrollToPage(2)
    }
    // On wide windows account details or the account editor is shown next to this screen, with the
    // accounts tab (e.g. after opening an account from a widget or rotating to landscape)
    LaunchedEffect(accountDetailsBeside) {
        if (accountDetailsBeside && pagerState.currentPage != 1)
            pagerState.scrollToPage(1)
    }
    // Leaving the accounts tab then closes it, asking first if the editor has unsaved changes.
    // On phones the tab can't change while details or the editor is open.
    val currentAccountDetailsBeside by rememberUpdatedState(accountDetailsBeside)
    LaunchedEffect(pagerState) {
        val effectScope = this
        snapshotFlow { pagerState.settledPage }
            .drop(1)
            .collect { page ->
                if (page != 1 && currentAccountDetailsBeside)
                    accountEditGuard.runOrAsk(
                        action = { navigator.popBackStack(MainRoutes.Main::class, inclusive = false) },
                        onCancel = { effectScope.launch { pagerState.animateScrollToPage(1) } }
                    )
            }
    }
    val additionalActions =
        remember { mutableStateMapOf<Int, @Composable ColumnScope.() -> Unit>() }

    var menuExpanded by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    val adaptiveInfo = currentWindowAdaptiveInfoV2()
    val navigationSuiteType = NavigationSuiteScaffoldDefaults.calculateFromAdaptiveInfo(adaptiveInfo)
    NavigationSuiteScaffold(
        modifier = Modifier.fillMaxSize(),
        navigationItems = {
            NavigationSuiteItem(
                navigationSuiteType = navigationSuiteType,
                selected = pagerState.currentPage == 0,
                icon = { Icon(painterResource(Res.drawable.baseline_dashboard_24), null) },
                label = { Text(stringResource(Res.string.title_review)) },
                onClick = {
                    coroutineScope.launch {
                        pagerState.animateScrollToPage(0)
                    }
                }
            )
            NavigationSuiteItem(
                navigationSuiteType = navigationSuiteType,
                selected = pagerState.currentPage == 1,
                icon = { Icon(painterResource(Res.drawable.baseline_list_24), null) },
                label = { Text(stringResource(Res.string.title_accounts)) },
                onClick = {
                    coroutineScope.launch {
                        pagerState.animateScrollToPage(1)
                    }
                }
            )
            NavigationSuiteItem(
                navigationSuiteType = navigationSuiteType,
                selected = pagerState.currentPage == 2,
                icon = { Icon(painterResource(Res.drawable.baseline_schedule_24), null) },
                label = { Text(stringResource(Res.string.title_schedule)) },
                onClick = {
                    coroutineScope.launch {
                        pagerState.animateScrollToPage(2)
                    }
                }
            )
            NavigationSuiteItem(
                navigationSuiteType = navigationSuiteType,
                selected = pagerState.currentPage == 3,
                icon = {
                    Icon(
                        painterResource(Res.drawable.ic_account_balance_wallet_black_24dp),
                        null
                    )
                },
                label = { Text(stringResource(Res.string.title_budgets)) },
                onClick = {
                    coroutineScope.launch {
                        pagerState.animateScrollToPage(3)
                    }
                }
            )
        },
        navigationSuiteType = navigationSuiteType,
        primaryActionContent = {
            // One "add" FAB for every main tab, placed by the navigation suite
            val hasNoAccounts by dashboardViewModel.noAccountsFlow.collectAsStateWithLifecycle(initialValue = true)
            when (pagerState.currentPage) {
                0 -> MainFab(
                    text = stringResource(Res.string.dashboard_add_transaction),
                    requiresAccount = true,
                    hasNoAccounts = hasNoAccounts,
                    onClick = { navigator.navigate(TransactionEditRoutes.Editor.new()) }
                )
                1 -> {
                    val showAccounts by accountListViewModel.showAccounts.collectAsState()
                    if (showAccounts) {
                        MainFab(
                            text = stringResource(Res.string.main_add_account),
                            onClick = {
                                accountEditGuard.runOrAsk({
                                    navigator.navigate(AccountRoutes.Edit(emptyGuid()), popUpTo = MainRoutes.Main::class)
                                })
                            }
                        )
                    } else {
                        MainFab(
                            text = stringResource(Res.string.main_add_account_group),
                            onClick = { navigator.navigate(AccountRoutes.EditGroup(emptyGuid())) }
                        )
                    }
                }
                2 -> MainFab(
                    text = stringResource(Res.string.main_add_schedule),
                    requiresAccount = true,
                    hasNoAccounts = hasNoAccounts,
                    onClick = { navigator.navigate(TransactionEditRoutes.Editor.newSchedule()) }
                )
                else -> MainFab(
                    text = stringResource(Res.string.budget_add),
                    onClick = { navigator.navigate(BudgetRoutes.Edit()) }
                )
            }
        },
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets(0),
            snackbarHost = {
                // On bottom-bar layouts the suite floats the FAB over content; lift snackbar above it
                val fabOverlapsContent = navigationSuiteType == NavigationSuiteType.ShortNavigationBarCompact ||
                    navigationSuiteType == NavigationSuiteType.ShortNavigationBarMedium ||
                    navigationSuiteType == NavigationSuiteType.NavigationBar
                SnackbarHost(
                    hostState = LocalSnackbarHostState.current,
                    modifier = if (fabOverlapsContent) Modifier.padding(bottom = 72.dp) else Modifier
                )
            },
            topBar = {
                TopAppBar(
                    colors = topAppBarColorsDefault(),
                    title = { Text(text = stringResource(Res.string.app_name)) },
                    actions = {
                        // QR Code scan
                        if (pagerState.currentPage == 0) {
                            val showQrScanIcon by scanViewModel.showQrScanIcon.collectAsState(false)
                            val hasNoAccount by dashboardViewModel.noAccountsFlow.collectAsState(
                                initial = true
                            )
                            ScanQrButtonComponent(
                                showQrButton = showQrScanIcon,
                                hasNoAccounts = hasNoAccount
                            )
                        }
                        // Sync
                        SyncButtonComponent(viewModel)
                        // List/Groups for accounts
                        if (pagerState.currentPage == 1) {
                            val showAccounts by accountListViewModel.showAccounts.collectAsState()

                            IconButton(onClick = {
                                accountListViewModel.setViewGroups(showAccounts)
                            }) {
                                Icon(
                                    painterResource(if (showAccounts) Res.drawable.baseline_folder_24 else Res.drawable.baseline_format_list_bulleted_24),
                                    stringResource(
                                        if (showAccounts)
                                            Res.string.account_group_view_groups
                                        else
                                            Res.string.account_group_view_accounts
                                    )
                                )
                            }
                        }
                        // Menu
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(painterResource(Res.drawable.baseline_more_vert_24), null)
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }) {
                            DropdownMenuItem(
                                text = { ContextMenuText(stringResource(Res.string.title_activity_reports)) },
                                onClick = {
                                    menuExpanded = false
                                    navigator.navigate(ReportRoutes.ReportsListScreen)
                                }
                            )
                            DropdownMenuItem(
                                text = { ContextMenuText(stringResource(moneywallet.projection.generated.resources.Res.string.projection)) },
                                onClick = {
                                    menuExpanded = false
                                    navigator.navigateToProjection()
                                }
                            )
                            DropdownMenuItem(
                                text = { ContextMenuText(stringResource(Res.string.title_activity_currencies)) },
                                onClick = {
                                    menuExpanded = false
                                    navigator.navigateToCurrencies()
                                }
                            )
                            DropdownMenuItem(
                                text = { ContextMenuText(stringResource(Res.string.prefs_activity_title)) },
                                onClick = {
                                    menuExpanded = false
                                    navigator.navigate(PrefsRoutes.List)
                                }
                            )
                            DropdownMenuItem(
                                text = { ContextMenuText(stringResource(Res.string.catalogs_activity_title)) },
                                onClick = {
                                    menuExpanded = false
                                    navigator.navigate(MainRoutes.Catalogs)
                                }
                            )
                            DropdownMenuItem(
                                text = { ContextMenuText(stringResource(moneywallet.loancalculator.generated.resources.Res.string.loan_calculator_title)) },
                                onClick = {
                                    menuExpanded = false
                                    navigator.navigateToLoanCalculator()
                                }
                            )
                            DropdownMenuItem(
                                text = { ContextMenuText(stringResource(Res.string.calendar_view_title)) },
                                onClick = {
                                    menuExpanded = false
                                    navigator.navigate(MainRoutes.Calendar)
                                }
                            )
                            DropdownMenuItem(
                                text = { ContextMenuText(stringResource(Res.string.transactions_on_map)) },
                                onClick = {
                                    menuExpanded = false
                                    navigator.navigate(MainRoutes.MapView)
                                }
                            )
                            DropdownMenuItem(
                                text = { ContextMenuText(stringResource(Res.string.prefs_about)) },
                                onClick = {
                                    menuExpanded = false
                                    navigator.navigate(MainRoutes.AppAbout)
                                }
                            )
                            // Other actions
                            additionalActions[pagerState.currentPage]?.invoke(this)
                        }
                    }
                )
            },
        ) { innerPaddings ->
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .padding(innerPaddings)
                    .consumeWindowInsets(innerPaddings),
                key = { it },
                beyondViewportPageCount = 2
            ) { page ->
                when (page) {
                    0 -> DashboardScreen(
                        dashboardViewModel = dashboardViewModel,
                        scheduleViewModel = scheduleViewModel,
                        budgetsViewModel = budgetsViewModel,
                        onDashboardTransactions = {
                            navigator.navigate(TransactionsRoutes.List(it))
                        },
                        onScheduleClick = { navigator.navigate(MainRoutes.ScheduleHistory(it.asString())) },
                        onEditAndExecuteSchedule = {
                            navigator.navigate(
                                TransactionEditRoutes.Editor.editAndExecuteSchedule(it)
                            )
                        },
                        onBudgetClick = { navigator.navigate(BudgetRoutes.Details(it.asString())) },
                        onAccountClick = {
                            accountListViewModel.setAccountId(it)
                            accountEditGuard.runOrAsk({
                                navigator.navigate(AccountDetailsRoutes.Details(it), popUpTo = MainRoutes.Main::class)
                            })
                        },
                        onAllAccounts = { coroutineScope.launch { pagerState.animateScrollToPage(1) } },
                        onAllBudgets = { coroutineScope.launch { pagerState.animateScrollToPage(3) } },
                        onOperationClick = { navigator.navigate(TransactionEditRoutes.Editor.edit(it)) }
                    )

                    1 -> AccountsAndGroupsScreen(
                        viewModel = accountListViewModel,
                        groupsViewModel = accountGroupsViewModel,
                        additionalActions = additionalActions,
                        onCloseMenu = { menuExpanded = false },
                        // On wide windows a picked account replaces the open details or editor (asking
                        // first about unsaved changes); on phones the main screen is on top anyway
                        onAccountClick = {
                            accountEditGuard.runOrAsk({
                                navigator.navigate(
                                    AccountDetailsRoutes.Details(it),
                                    popUpTo = MainRoutes.Main::class
                                )
                            })
                        },
                        onAccountEdit = {
                            accountEditGuard.runOrAsk({
                                navigator.navigate(AccountRoutes.Edit(it), popUpTo = MainRoutes.Main::class)
                            })
                        },
                        onAccountProjection = { navigator.navigateToAccountProjection(it) },
                        onAccountGroupEdit = { navigator.navigate(AccountRoutes.EditGroup(it)) }
                    )

                    2 -> ScheduleScreen(
                        viewModel = scheduleViewModel,
                        onEditSchedule = {
                            navigator.navigate(
                                TransactionEditRoutes.Editor.editSchedule(it)
                            )
                        },
                        onEditAndExecuteSchedule = {
                            navigator.navigate(
                                TransactionEditRoutes.Editor.editAndExecuteSchedule(it)
                            )
                        },
                        onDuplicateSchedule = {
                            navigator.navigate(
                                TransactionEditRoutes.Editor.duplicateSchedule(it)
                            )
                        },
                        onScheduleHistory = { navigator.navigate(MainRoutes.ScheduleHistory(it.asString())) }
                    )

                    else -> BudgetListScreen(
                        viewModel = budgetsViewModel,
                        onDetails = { navigator.navigate(BudgetRoutes.Details(it.asString())) },
                        onEdit = { navigator.navigate(BudgetRoutes.Edit(it.asString())) },
                        onDelete = { id, name ->
                            navigator.navigate(BudgetRoutes.Delete(id.asString(), name))
                        },
                        additionalActions = additionalActions,
                        onCloseMenu = { menuExpanded = false }
                    )
                }
            }
        }
    }
}
