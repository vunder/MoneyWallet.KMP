package ru.alexeystarchikov.moneywallet.main_screen

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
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
import ru.alexeystarchikov.moneywallet.accounts.domain.AccountDetailsScreen
import ru.alexeystarchikov.moneywallet.accounts.domain.AccountRoutes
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
import ru.alexeystarchikov.moneywallet.preferences.domain.PrefsScreen
import ru.alexeystarchikov.moneywallet.presentation.ContextMenuText
import ru.alexeystarchikov.moneywallet.presentation.ui.topAppBarColorsDefault
import ru.alexeystarchikov.moneywallet.projection.navigateToAccountProjection
import ru.alexeystarchikov.moneywallet.projection.navigateToProjection
import ru.alexeystarchikov.moneywallet.reports.domain.ReportRoutes
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.TransactionEditRoutes
import ru.alexeystarchikov.moneywallet.transactions.domain.TransactionsScreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    navController: NavHostController,
    viewModel: MainViewModel,
    scanViewModel: ScanQrCodeViewModel,
    dashboardViewModel: DashboardViewModel,
    scheduleViewModel: ScheduledTransactionsViewModel,
    budgetsViewModel: BudgetsViewModel,
    accountListViewModel: AccountListViewModel,
    accountGroupsViewModel: AccountGroupListViewModel,
    activeTab: String,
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
    val additionalActions =
        remember { mutableStateMapOf<Int, @Composable ColumnScope.() -> Unit>() }

    var menuExpanded by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    NavigationSuiteScaffold(
        modifier = Modifier.fillMaxSize(),
        navigationSuiteItems = {
            item(
                selected = pagerState.currentPage == 0,
                alwaysShowLabel = false,
                icon = { Icon(painterResource(Res.drawable.baseline_dashboard_24), null) },
                label = { Text(stringResource(Res.string.title_review)) },
                onClick = {
                    coroutineScope.launch {
                        pagerState.animateScrollToPage(0)
                    }
                }
            )
            item(
                selected = pagerState.currentPage == 1,
                alwaysShowLabel = false,
                icon = { Icon(painterResource(Res.drawable.baseline_list_24), null) },
                label = { Text(stringResource(Res.string.title_accounts)) },
                onClick = {
                    coroutineScope.launch {
                        pagerState.animateScrollToPage(1)
                    }
                }
            )
            item(
                selected = pagerState.currentPage == 2,
                alwaysShowLabel = false,
                icon = { Icon(painterResource(Res.drawable.baseline_schedule_24), null) },
                label = { Text(stringResource(Res.string.title_schedule)) },
                onClick = {
                    coroutineScope.launch {
                        pagerState.animateScrollToPage(2)
                    }
                }
            )
            item(
                selected = pagerState.currentPage == 3,
                alwaysShowLabel = false,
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
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
//            contentWindowInsets = WindowInsets(0),
            snackbarHost = { SnackbarHost(hostState = LocalSnackbarHostState.current) },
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
                                    navController.navigate(ReportRoutes.ReportsListScreen)
                                }
                            )
                            DropdownMenuItem(
                                text = { ContextMenuText(stringResource(moneywallet.projection.generated.resources.Res.string.projection)) },
                                onClick = {
                                    menuExpanded = false
                                    navController.navigateToProjection()
                                }
                            )
                            DropdownMenuItem(
                                text = { ContextMenuText(stringResource(Res.string.title_activity_currencies)) },
                                onClick = {
                                    menuExpanded = false
                                    navController.navigateToCurrencies()
                                }
                            )
                            DropdownMenuItem(
                                text = { ContextMenuText(stringResource(Res.string.prefs_activity_title)) },
                                onClick = {
                                    menuExpanded = false
                                    navController.navigate(PrefsScreen.Root.route)
                                }
                            )
                            DropdownMenuItem(
                                text = { ContextMenuText(stringResource(Res.string.catalogs_activity_title)) },
                                onClick = {
                                    menuExpanded = false
                                    navController.navigate(MainRoutes.Catalogs)
                                }
                            )
                            DropdownMenuItem(
                                text = { ContextMenuText(stringResource(moneywallet.loancalculator.generated.resources.Res.string.loan_calculator_title)) },
                                onClick = {
                                    menuExpanded = false
                                    navController.navigateToLoanCalculator()
                                }
                            )
                            DropdownMenuItem(
                                text = { ContextMenuText(stringResource(Res.string.calendar_view_title)) },
                                onClick = {
                                    menuExpanded = false
                                    navController.navigate(MainRoutes.Calendar)
                                }
                            )
                            DropdownMenuItem(
                                text = { ContextMenuText(stringResource(Res.string.transactions_on_map)) },
                                onClick = {
                                    menuExpanded = false
                                    navController.navigate(MainRoutes.MapView)
                                }
                            )
                            DropdownMenuItem(
                                text = { ContextMenuText(stringResource(Res.string.prefs_about)) },
                                onClick = {
                                    menuExpanded = false
                                    navController.navigate(MainRoutes.AppAbout)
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
                        onDashboardTransactions = remember {
                            {
                                navController.navigate(TransactionsScreen.List.navigate(it))
                            }
                        },
                        onAddTransaction = remember { { navController.navigate(TransactionEditRoutes.Editor.new()) } },
                        onScheduleClick = remember {
                            {
                                navController.navigate(MainRoutes.ScheduleHistory(it.asString()))
                            }
                        },
                        onEditAndExecuteSchedule = remember {
                            {
                                navController.navigate(
                                    TransactionEditRoutes.Editor.editAndExecuteSchedule(it)
                                )
                            }
                        },
                        onBudgetClick = remember { { navController.navigate(BudgetRoutes.Details(it.asString())) } }
                    )

                    1 -> AccountsAndGroupsScreen(
                        viewModel = accountListViewModel,
                        groupsViewModel = accountGroupsViewModel,
                        additionalActions = additionalActions,
                        onCloseMenu = remember { { menuExpanded = false } },
                        onAccountClick = remember {
                            {
                                navController.navigate(AccountDetailsScreen.Details.details(it))
                            }
                        },
                        onAccountEdit = remember {
                            {
                                navController.navigate(AccountRoutes.Edit(it))
                            }
                        },
                        onAccountProjection = remember {
                            {
                                navController.navigateToAccountProjection(it)
                            }
                        },
                        onAccountGroupEdit = remember {
                            {
                                navController.navigate(AccountRoutes.EditGroup(it))
                            }
                        }
                    )

                    2 -> ScheduleScreen(
                        viewModel = scheduleViewModel,
                        onAddSchedule = remember {
                            {
                                navController.navigate(
                                    TransactionEditRoutes.Editor.newSchedule()
                                )
                            }
                        },
                        onEditSchedule = remember {
                            {
                                navController.navigate(
                                    TransactionEditRoutes.Editor.editSchedule(it)
                                )
                            }
                        },
                        onEditAndExecuteSchedule = remember {
                            {
                                navController.navigate(
                                    TransactionEditRoutes.Editor.editAndExecuteSchedule(it)
                                )
                            }
                        },
                        onDuplicateSchedule = remember {
                            {
                                navController.navigate(
                                    TransactionEditRoutes.Editor.duplicateSchedule(it)
                                )
                            }
                        },
                        onScheduleHistory = remember {
                            {
                                navController.navigate(MainRoutes.ScheduleHistory(it.asString()))
                            }
                        }
                    )

                    else -> BudgetListScreen(
                        viewModel = budgetsViewModel,
                        onDetails = remember { { navController.navigate(BudgetRoutes.Details(it.asString())) } },
                        onAdd = remember { { navController.navigate(BudgetRoutes.Edit()) } },
                        onEdit = remember { { navController.navigate(BudgetRoutes.Edit(it.asString())) } },
                        onDelete = remember {
                            { id, name ->
                                navController.navigate(BudgetRoutes.Delete(id.asString(), name))
                            }
                        },
                        additionalActions = additionalActions,
                        onCloseMenu = remember { { menuExpanded = false } }
                    )
                }
            }
        }
    }
}
