package ru.alexeystarchikov.moneywallet.main_screen

import android.app.Activity
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.withCreated
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink
import me.kosert.flowbus.EventsReceiver
import me.kosert.flowbus.GlobalBus
import me.kosert.flowbus.subscribe
import org.koin.compose.viewmodel.koinViewModel
import ru.alexeystarchikov.moneywallet.LocalBillingHelper
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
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
import ru.alexeystarchikov.moneywallet.main_screen.application.PinAskViewModel
import ru.alexeystarchikov.moneywallet.main_screen.budgets.application.BudgetsViewModel
import ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation.budgetsNavigation
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.application.DashboardViewModel
import ru.alexeystarchikov.moneywallet.main_screen.schedule.application.ScheduledTransactionsViewModel
import ru.alexeystarchikov.moneywallet.map.mapViewNavigation
import ru.alexeystarchikov.moneywallet.preferences.preferencesNavigation
import ru.alexeystarchikov.moneywallet.preferences.security.domain.PinEnterMode
import ru.alexeystarchikov.moneywallet.preferences.security.presentation.PinEnterScreen
import ru.alexeystarchikov.moneywallet.presentation.OnLifecycleEvent
import ru.alexeystarchikov.moneywallet.reports.reportsNavigation
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.scheduledTransactionsHistoryNavigation
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.TransactionEditScreen
import ru.alexeystarchikov.moneywallet.transaction_edit.transactionEditNavigation
import ru.alexeystarchikov.moneywallet.transactions.presentation.transactionsNavigation
import ru.alexeystarchikov.moneywallet.viewModels.CategoriesViewModel
import ru.alexeystarchikov.moneywallet.viewModels.ProjectsViewModel
import ru.alexeystarchikov.moneywallet.viewModels.ReceiversViewModel
import ru.alexeystarchikov.moneywallet.viewModels.TagsViewModel

@Composable
fun MainNavigation(
    navController: NavHostController,
    usePinProtection: Boolean,
    onGoBack: () -> Unit,
    tabChangeCallBack: () -> Unit
) {
    val pinAskViewModel = koinViewModel<PinAskViewModel>()
    val lockInBackground = remember { mutableStateOf(false) }
    OnLifecycleEvent { _, e ->
        if (e == Lifecycle.Event.ON_RESUME
            && lockInBackground.value
            && navController.currentDestination?.route != "enter-pin"
        ) {
            navController.navigate("auth-graph")
        }
    }
    LaunchedEffect(Unit) {
        pinAskViewModel.lockInBackground().collect {
            lockInBackground.value = it
        }
    }

    NavHost(
        navController = navController,
        startDestination = if (usePinProtection) "auth-graph" else "main-graph",
        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        navigation(
            route = "auth-graph",
            startDestination = "enter-pin"
        ) {
            composable(
                route = "enter-pin"
            ) {
                val viewModel = koinViewModel<PinAskViewModel>()
                val useBiometrics = viewModel.useBiometrics.collectAsState(false)

                val activity = LocalContext.current as? Activity
                BackHandler {
                    activity?.finish()
                }

                Scaffold(
                    snackbarHost = { SnackbarHost(hostState = LocalSnackbarHostState.current) },
                ) { innerPaddings ->
                    PinEnterScreen(
                        modifier = Modifier
                            .padding(innerPaddings)
                            .fillMaxSize(),
                        mode = PinEnterMode.Ask,
                        isCorrect = viewModel::isCorrectPin,
                        onEnter = {
                            if (navController.previousBackStackEntry == null) {
                                navController.navigate("main-graph") {
                                    popUpTo("auth-graph") {
                                        inclusive = true
                                    }
                                }
                            } else {
                                navController.popBackStack()
                            }
                        },
                        useBiometrics = useBiometrics.value
                    )
                }
            }
        }
        navigation(
            route = "main-graph",
            startDestination = "main"
        ) {
            composable(
                route = "main",
                deepLinks = listOf(navDeepLink { uriPattern = "mwapp://main/{tab}" }),
                arguments = listOf(navArgument("tab") {
                    type = NavType.StringType
                    defaultValue = ""
                })
            ) { backStackEntry ->
                val mainViewModel =
                    koinViewModel<MainViewModel>(viewModelStoreOwner = backStackEntry)
                val scanViewModel =
                    koinViewModel<ScanQrCodeViewModel>(viewModelStoreOwner = backStackEntry)
                val dashboardVM = koinViewModel<DashboardViewModel>()
                val scheduleVM = koinViewModel<ScheduledTransactionsViewModel>()
                val budgetsVM =
                    koinViewModel<BudgetsViewModel>(viewModelStoreOwner = backStackEntry)
                val accountsVM = koinViewModel<AccountListViewModel>()
                val accountGroupsVM = koinViewModel<AccountGroupListViewModel>()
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
                val mainViewModel = koinViewModel<MainViewModel>(viewModelStoreOwner = rootEntry)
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
                val receiversViewModel = koinViewModel<ReceiversViewModel>()
                val categoriesViewModel = koinViewModel<CategoriesViewModel>()
                val projectsViewModel = koinViewModel<ProjectsViewModel>()
                val tagsViewModel = koinViewModel<TagsViewModel>()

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
}