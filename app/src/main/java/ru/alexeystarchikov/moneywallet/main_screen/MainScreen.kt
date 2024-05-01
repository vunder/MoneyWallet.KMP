package ru.alexeystarchikov.moneywallet.main_screen

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.graphics.ExperimentalAnimationGraphicsApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.fragment.app.FragmentActivity
import androidx.work.WorkInfo
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.CatalogsActivity
import ru.alexeystarchikov.moneywallet.LocalBillingHelper
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.ReportsActivity
import ru.alexeystarchikov.moneywallet.appAbout.AppAboutActivity
import ru.alexeystarchikov.moneywallet.calendar.CalendarViewActivity
import ru.alexeystarchikov.moneywallet.currencies.CurrencyListActivity
import ru.alexeystarchikov.moneywallet.helpers.startScanQrCode
import ru.alexeystarchikov.moneywallet.loanCalculator.LoanCalculatorActivity
import ru.alexeystarchikov.moneywallet.main_screen.application.MainViewModel
import ru.alexeystarchikov.moneywallet.main_screen.budgets.application.BudgetsViewModel
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.application.DashboardViewModel
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.presendation.DashboardScreen
import ru.alexeystarchikov.moneywallet.main_screen.presentation.SyncButton
import ru.alexeystarchikov.moneywallet.main_screen.schedule.application.ScheduledTransactionsViewModel
import ru.alexeystarchikov.moneywallet.map.MapViewActivity
import ru.alexeystarchikov.moneywallet.preferences.SettingsActivity
import ru.alexeystarchikov.moneywallet.presentation.ui.topAppBarColorsDefault
import ru.alexeystarchikov.moneywallet.synchronization.SynchronizationWorker
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthState
import ru.alexeystarchikov.moneywallet.transactions.presentation.ContextMenuText
import java.util.concurrent.ExecutionException

@OptIn(ExperimentalMaterial3Api::class, ExperimentalAnimationGraphicsApi::class)
@Composable
fun MainScreen(
    viewModel: MainViewModel,
    dashboardViewModel: DashboardViewModel,
    scheduleViewModel: ScheduledTransactionsViewModel,
    budgetsViewModel: BudgetsViewModel
) {
    var navigationSelectedItem by rememberSaveable { mutableIntStateOf(0) }

    var purchaseProForQrDialog by remember { mutableStateOf(false) }
    if (purchaseProForQrDialog) {
        AlertDialog(
            title = { Text(stringResource(id = R.string.prefs_purchase_unlock_title)) },
            text = { Text(stringResource(id = R.string.qrcode_not_available_in_free_version)) },
            onDismissRequest = { purchaseProForQrDialog = false },
            confirmButton = {
                val billingHelper = LocalBillingHelper.current
                val localContext = LocalContext.current
                TextButton(onClick = {
                    purchaseProForQrDialog = false
                    billingHelper.setOnPurchaseListener {
                        viewModel.fulfillProVersion(it)
                        if (it)
                            startScanQrCode(localContext as FragmentActivity)
                    }
                }) {
                    Text(stringResource(id = R.string.dialog_ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { purchaseProForQrDialog = false }) {
                    Text(stringResource(id = R.string.dialog_no))
                }
            }
        )
    }

    var noAccountsDialog by remember { mutableStateOf(false) }
    if (noAccountsDialog) {
        AlertDialog(
            title = { Text(stringResource(id = R.string.transaction_create_title)) },
            text = { Text(stringResource(id = R.string.transaction_cannot_create_without_accounts)) },
            onDismissRequest = { noAccountsDialog = false },
            confirmButton = {
                TextButton(onClick = { noAccountsDialog = false }) {
                    Text(stringResource(id = R.string.dialog_ok))
                }
            }
        )
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = LocalSnackbarHostState.current) },
        topBar = {
            TopAppBar(
                colors = topAppBarColorsDefault(),
                title = { Text(text = stringResource(id = R.string.app_name)) },
                actions = {
                    val localContext = LocalContext.current
                    val showQr by viewModel.showQrScanIcon.collectAsState()

                    // QR Code scan
                    if (showQr && navigationSelectedItem == 0)
                        IconButton(onClick = {
                            if (viewModel.isNotProVersion())
                                purchaseProForQrDialog = true
                            else if (viewModel.hasNoAccounts())
                                noAccountsDialog = true
                            else
                                startScanQrCode(localContext as FragmentActivity)
                        }) {
                            Icon(
                                Icons.Default.QrCodeScanner,
                                stringResource(id = R.string.qrcode_scan)
                            )
                        }
                    // Sync
                    val syncEnabled by viewModel.syncEnabled.collectAsState()
                    if (syncEnabled) {
                        var running by remember { mutableStateOf(false) }
                        LaunchedEffect(true) {
                            SynchronizationWorker.getWorkInfosFlow(localContext).collect {
                                running =
                                    it.any { workInfo -> workInfo.state == WorkInfo.State.RUNNING }
                            }
                        }
                        val snackbarHost = LocalSnackbarHostState.current
                        val coroutineScope = rememberCoroutineScope()
                        val authState by viewModel.authState.collectAsState(initial = AuthState.None)
                        SyncButton(
                            isRunning = running,
                            enabled = authState == AuthState.SignedIn,
                            onClick = {
                                try {
                                    val info = SynchronizationWorker.getWorkInfos(localContext)
                                    if (info.any { it.state == WorkInfo.State.RUNNING }) {
                                        snackbarHost.currentSnackbarData?.dismiss()
                                        coroutineScope.launch {
                                            snackbarHost.showSnackbar("Already running sync")
                                        }
                                    } else {
                                        SynchronizationWorker.launchOnce(
                                            localContext,
                                            userId = viewModel.authUserId,
                                            authHeader = viewModel.authHeader,
                                            wifiOnly = false
                                        )
                                    }
                                } catch (ignored: ExecutionException) {
                                }
                            }
                        )
                    }
                    // List/Groups for accounts
                    AnimatedVisibility(visible = navigationSelectedItem == 1) {
                        IconButton(onClick = { /*TODO*/ }) {
                            Icon(Icons.Default.Folder, null)
                        }
                    }
                    // Menu
                    var menuExpanded by remember { mutableStateOf(false) }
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
                0 -> DashboardScreen(dashboardViewModel, scheduleViewModel, budgetsViewModel)
                1 -> Text("accounts")
                2 -> Text("schedule")
                else -> Text("budgets")
            }
        }
    }
}
