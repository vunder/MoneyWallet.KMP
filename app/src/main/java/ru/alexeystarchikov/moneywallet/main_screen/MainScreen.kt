package ru.alexeystarchikov.moneywallet.main_screen

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import ru.alexeystarchikov.moneywallet.CatalogsActivity
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.ReportsActivity
import ru.alexeystarchikov.moneywallet.appAbout.AppAboutActivity
import ru.alexeystarchikov.moneywallet.calendar.CalendarViewActivity
import ru.alexeystarchikov.moneywallet.currencies.CurrencyListActivity
import ru.alexeystarchikov.moneywallet.loanCalculator.LoanCalculatorActivity
import ru.alexeystarchikov.moneywallet.main_screen.accounts.application.AccountGroupListViewModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.application.AccountListViewModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.presentation.AccountsScreen
import ru.alexeystarchikov.moneywallet.main_screen.application.MainViewModel
import ru.alexeystarchikov.moneywallet.main_screen.budgets.application.BudgetsViewModel
import ru.alexeystarchikov.moneywallet.main_screen.budgets.domain.Screen
import ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation.list.BudgetListScreen
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.application.DashboardViewModel
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.presendation.DashboardScreen
import ru.alexeystarchikov.moneywallet.main_screen.presentation.ScanQrButtonComponent
import ru.alexeystarchikov.moneywallet.main_screen.presentation.SyncButtonComponent
import ru.alexeystarchikov.moneywallet.main_screen.schedule.application.ScheduledTransactionsViewModel
import ru.alexeystarchikov.moneywallet.main_screen.schedule.presentation.ScheduleScreen
import ru.alexeystarchikov.moneywallet.map.MapViewActivity
import ru.alexeystarchikov.moneywallet.preferences.SettingsActivity
import ru.alexeystarchikov.moneywallet.presentation.ui.topAppBarColorsDefault
import ru.alexeystarchikov.moneywallet.transactions.presentation.ContextMenuText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    viewModel: MainViewModel,
    dashboardViewModel: DashboardViewModel,
    scheduleViewModel: ScheduledTransactionsViewModel,
    budgetsViewModel: BudgetsViewModel,
    accountListViewModel: AccountListViewModel,
    accountGroupsViewModel: AccountGroupListViewModel
) {
    var navigationSelectedItem by rememberSaveable { mutableIntStateOf(0) }
    val additionalActions =
        remember { mutableStateMapOf<Int, @Composable ColumnScope.() -> Unit>() }

    var menuExpanded by remember { mutableStateOf(false) }
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = LocalSnackbarHostState.current) },
        topBar = {
            TopAppBar(
                colors = topAppBarColorsDefault(),
                title = { Text(text = stringResource(id = R.string.app_name)) },
                actions = {
                    val localContext = LocalContext.current

                    // QR Code scan
                    if (navigationSelectedItem == 0)
                        ScanQrButtonComponent(viewModel)
                    // Sync
                    SyncButtonComponent(viewModel)
                    // List/Groups for accounts
                    AnimatedVisibility(visible = navigationSelectedItem == 1) {
                        val showAccounts by accountListViewModel.showAccounts.collectAsState()

                        IconButton(onClick = {
                            accountListViewModel.setViewGroups(showAccounts)
                        }) {
                            Icon(
                                if (showAccounts) Icons.Default.Folder else Icons.AutoMirrored.Filled.FormatListBulleted,
                                stringResource(id = if (showAccounts) R.string.account_group_view_groups else R.string.account_group_view_accounts)
                            )
                        }
                    }
                    // Menu
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(Icons.Default.MoreVert, null)
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }) {
                        DropdownMenuItem(
                            text = { ContextMenuText(stringResource(id = R.string.title_activity_reports)) },
                            onClick = {
                                menuExpanded = false
                                val reportsIntent =
                                    Intent(localContext, ReportsActivity::class.java)
                                localContext.startActivity(reportsIntent)
                            }
                        )
                        DropdownMenuItem(
                            text = { ContextMenuText(stringResource(id = R.string.title_activity_currencies)) },
                            onClick = {
                                menuExpanded = false
                                val currenciesIntent =
                                    Intent(localContext, CurrencyListActivity::class.java)
                                localContext.startActivity(currenciesIntent)
                            }
                        )
                        DropdownMenuItem(
                            text = { ContextMenuText(stringResource(id = R.string.prefs_activity_title)) },
                            onClick = {
                                menuExpanded = false
                                val settingsIntent =
                                    Intent(localContext, SettingsActivity::class.java)
                                localContext.startActivity(settingsIntent)
                            }
                        )
                        DropdownMenuItem(
                            text = { ContextMenuText(stringResource(id = R.string.catalogs_activity_title)) },
                            onClick = {
                                menuExpanded = false
                                val catalogsIntent =
                                    Intent(localContext, CatalogsActivity::class.java)
                                localContext.startActivity(catalogsIntent)
                            }
                        )
                        DropdownMenuItem(
                            text = { ContextMenuText(stringResource(id = R.string.loan_calculator_title)) },
                            onClick = {
                                menuExpanded = false
                                val loanCalculatorIntent =
                                    LoanCalculatorActivity.newIntent(localContext)
                                localContext.startActivity(loanCalculatorIntent)
                            }
                        )
                        DropdownMenuItem(
                            text = { ContextMenuText(stringResource(id = R.string.calendar_view_title)) },
                            onClick = {
                                menuExpanded = false
                                val calendarIntent =
                                    Intent(localContext, CalendarViewActivity::class.java)
                                localContext.startActivity(calendarIntent)
                            }
                        )
                        DropdownMenuItem(
                            text = { ContextMenuText(stringResource(id = R.string.transactions_on_map)) },
                            onClick = {
                                menuExpanded = false
                                localContext.startActivity(
                                    Intent(
                                        localContext,
                                        MapViewActivity::class.java
                                    )
                                )
                            }
                        )
                        DropdownMenuItem(
                            text = { ContextMenuText(stringResource(id = R.string.prefs_about)) },
                            onClick = {
                                menuExpanded = false
                                val appAboutActivity = AppAboutActivity.newIntent(localContext)
                                localContext.startActivity(appAboutActivity)
                            }
                        )
                        // Other actions
                        additionalActions[navigationSelectedItem]?.invoke(this)
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = navigationSelectedItem == 0,
                    alwaysShowLabel = false,
                    icon = { Icon(Icons.Default.Dashboard, null) },
                    label = { Text(stringResource(id = R.string.title_review)) },
                    onClick = {
                        navigationSelectedItem = 0
                    }
                )
                NavigationBarItem(
                    selected = navigationSelectedItem == 1,
                    alwaysShowLabel = false,
                    icon = { Icon(Icons.AutoMirrored.Default.List, null) },
                    label = { Text(stringResource(id = R.string.title_accounts)) },
                    onClick = {
                        navigationSelectedItem = 1
                    }
                )
                NavigationBarItem(
                    selected = navigationSelectedItem == 2,
                    alwaysShowLabel = false,
                    icon = { Icon(Icons.Default.Schedule, null) },
                    label = { Text(stringResource(id = R.string.title_schedule)) },
                    onClick = {
                        navigationSelectedItem = 2
                    }
                )
                NavigationBarItem(
                    selected = navigationSelectedItem == 3,
                    alwaysShowLabel = false,
                    icon = {
                        Icon(
                            painterResource(id = R.drawable.ic_account_balance_wallet_black_24dp),
                            null
                        )
                    },
                    label = { Text(stringResource(id = R.string.title_budgets)) },
                    onClick = {
                        navigationSelectedItem = 3
//                        navController.navigate("main-budgets") {
//                            popUpTo("main0") {
//                                saveState = true
//                            }
//                            launchSingleTop = true
//                            restoreState = true
//                        }
                    }
                )
            }
        }
    ) { innerPaddings ->
        Box(Modifier.padding(innerPaddings)) {
            when (navigationSelectedItem) {
                0 -> DashboardScreen(
                    dashboardViewModel = dashboardViewModel,
                    scheduleViewModel = scheduleViewModel,
                    budgetsViewModel = budgetsViewModel
                )

                1 -> AccountsScreen(
                    viewModel = accountListViewModel,
                    groupsViewModel = accountGroupsViewModel,
                    additionalActions = additionalActions,
                    onCloseMenu = { menuExpanded = false }
                )

                2 -> ScheduleScreen(scheduleViewModel)
                else -> BudgetListScreen(
                    viewModel = budgetsViewModel,
                    onDetails = {
//                        navController.navigate(Screen.BudgetDetails.details(it))
                    },
                    onAdd = {
//                        navController.navigate(Screen.BudgetEdit.route)
                    },
                    onEdit = {
//                        navController.navigate(Screen.BudgetEdit.edit(it))
                    },
                    onDelete = { id, name ->
//                        navController.navigate(Screen.BudgetDelete.delete(id, name))
                    },
                    additionalActions = additionalActions,
                    onCloseMenu = { menuExpanded = false }
                )

            }
        }
    }
}
