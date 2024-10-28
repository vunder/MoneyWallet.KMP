package ru.alexeystarchikov.moneywallet.main_screen

import android.util.Log
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.withCreated
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink
import me.kosert.flowbus.EventsReceiver
import me.kosert.flowbus.GlobalBus
import me.kosert.flowbus.subscribe
import ru.alexeystarchikov.moneywallet.LocalBillingHelper
import ru.alexeystarchikov.moneywallet.accounts.accountsNavigation
import ru.alexeystarchikov.moneywallet.appAbout.AppAboutContent
import ru.alexeystarchikov.moneywallet.application.ScanQrCodeViewModel
import ru.alexeystarchikov.moneywallet.calendar.calendarNavigation
import ru.alexeystarchikov.moneywallet.catalogs_screen.CatalogsScreen
import ru.alexeystarchikov.moneywallet.currencies.currenciesNavigation
import ru.alexeystarchikov.moneywallet.helpers.ReceiptInfo
import ru.alexeystarchikov.moneywallet.loanCalculator.loanCalculatorNavigation
import ru.alexeystarchikov.moneywallet.main_screen.accounts.application.AccountGroupListViewModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.application.AccountListViewModel
import ru.alexeystarchikov.moneywallet.main_screen.application.MainViewModel
import ru.alexeystarchikov.moneywallet.main_screen.budgets.application.BudgetsViewModel
import ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation.budgetsNavigation
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.application.DashboardViewModel
import ru.alexeystarchikov.moneywallet.main_screen.schedule.application.ScheduledTransactionsViewModel
import ru.alexeystarchikov.moneywallet.map.mapViewNavigation
import ru.alexeystarchikov.moneywallet.preferences.preferencesNavigation
import ru.alexeystarchikov.moneywallet.reports.reportsNavigation
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.scheduledTransactionsHistoryNavigation
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.TransactionEditScreen
import ru.alexeystarchikov.moneywallet.transaction_edit.transactionEditNavigation
import ru.alexeystarchikov.moneywallet.transactions.presentation.transactionsNavigation
import ru.alexeystarchikov.moneywallet.viewModels.CategoriesViewModel
import ru.alexeystarchikov.moneywallet.viewModels.ProjectsViewModel
import ru.alexeystarchikov.moneywallet.viewModels.ReceiversViewModel
import ru.alexeystarchikov.moneywallet.viewModels.TagsViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MainNavigation(
    navController: NavHostController,
    onGoBack: () -> Unit,
    tabChangeCallBack: () -> Unit
) {
    NavHost(
        navController = navController,
        startDestination = "main",
        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        composable(
            route = "main",
            deepLinks = listOf(navDeepLink { uriPattern = "mwapp://main/{tab}" }),
            arguments = listOf(navArgument("tab") {
                type = NavType.StringType
                defaultValue = ""
            })
        ) { backStackEntry ->
            val mainViewModel = hiltViewModel<MainViewModel>(backStackEntry)
            val scanViewModel = hiltViewModel<ScanQrCodeViewModel>(backStackEntry)
            val dashboardVM = hiltViewModel<DashboardViewModel>()
            val scheduleVM = hiltViewModel<ScheduledTransactionsViewModel>()
            val budgetsVM = hiltViewModel<BudgetsViewModel>(backStackEntry)
            val accountsVM = hiltViewModel<AccountListViewModel>()
            val accountGroupsVM = hiltViewModel<AccountGroupListViewModel>()
            val initialTab = if (!backStackEntry.savedStateHandle.contains(("foo"))) {
                backStackEntry.savedStateHandle["foo"] = true
                backStackEntry.arguments?.getString("tab") ?: ""
            } else
                ""

            val lifeCycleOwner = LocalLifecycleOwner.current
            LaunchedEffect(Unit) {
                val e = EventsReceiver()
                navController.currentBackStackEntryFlow.collect {
                    val entryName = it.destination.route ?: it.id
                    mainViewModel.traceScreen(entryName)

                    Log.d("main-navigation", "currentBackStackEntryFlow=$it")
                    if (it.destination.route == "main") {
                        Log.d("main-navigation", "subscribe")
                        e.subscribe<ReceiptInfo.Success> { r ->
                            GlobalBus.dropEvent(r.javaClass)
//                            delay(300)
                            lifeCycleOwner.lifecycle.withCreated {
                                navController.navigate(
                                    TransactionEditScreen.EditorScreen.scanResult(r.qr)
                                )
                            }
                        }
                    } else {
                        Log.d("", "unsubscribe")
                        e.unsubscribe()
                    }
                }
            }

            MainScreen(
                navController = navController,
                viewModel = mainViewModel,
                scanViewModel = scanViewModel,
                dashboardViewModel = dashboardVM,
                scheduleViewModel = scheduleVM,
                budgetsViewModel = budgetsVM,
                accountListViewModel = accountsVM,
                accountGroupsViewModel = accountGroupsVM,
                activeTab = initialTab,
                tabChangeCallBack = tabChangeCallBack
            )
        }

        accountsNavigation(navController = navController)

        budgetsNavigation(navController = navController)

        composable(route = "about") { backStackEntry ->
            val billingHelper = LocalBillingHelper.current
            val rootEntry = remember(backStackEntry) { navController.getBackStackEntry("main") }
            val mainViewModel = hiltViewModel<MainViewModel>(rootEntry)
            val proVersionStatus by mainViewModel.proVersionStatus.collectAsState()

            AppAboutContent(
                purchaseStatus = proVersionStatus,
                isRussian = mainViewModel.isRussian,
                onRequestPurchase = { billingHelper.purchaseProVersion() },
                onRestorePurchase = { billingHelper.checkPurchase() },
                onGoBack = onGoBack
            )
        }

        transactionsNavigation(navController)

        transactionEditNavigation(navController)

        preferencesNavigation(navController)

        composable(route = "catalogs") {
            val receiversViewModel = hiltViewModel<ReceiversViewModel>()
            val categoriesViewModel = hiltViewModel<CategoriesViewModel>()
            val projectsViewModel = hiltViewModel<ProjectsViewModel>()
            val tagsViewModel = hiltViewModel<TagsViewModel>()

            CatalogsScreen(
                receiversViewModel,
                categoriesViewModel,
                projectsViewModel,
                tagsViewModel,
                onGoBack = { navController.navigateUp() }
            )
        }

        calendarNavigation(navController)

        loanCalculatorNavigation(navController)

        scheduledTransactionsHistoryNavigation(navController)

        currenciesNavigation(navController)

        mapViewNavigation(navController)

        reportsNavigation(navController)
    }
}
