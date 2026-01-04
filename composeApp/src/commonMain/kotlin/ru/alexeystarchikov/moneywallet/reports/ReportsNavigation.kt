package ru.alexeystarchikov.moneywallet.reports

//import app.cash.paging.compose.collectAsLazyPagingItems
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.navDeepLink
import androidx.navigation.toRoute
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.zip
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_arrow_back_24
import moneywallet.composeapp.generated.resources.baseline_reorder_24
import moneywallet.composeapp.generated.resources.prefs_activity_title
import moneywallet.composeapp.generated.resources.title_activity_reports
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.paging.collectAsLazyPagingItems
import ru.alexeystarchikov.moneywallet.presentation.dialogs.ReorderItemsDialog
import ru.alexeystarchikov.moneywallet.presentation.ui.topAppBarColorsDefault
import ru.alexeystarchikov.moneywallet.reports.application.ReportDetailsViewModel
import ru.alexeystarchikov.moneywallet.reports.application.ReportSettingsViewModel
import ru.alexeystarchikov.moneywallet.reports.application.ReportsViewModel
import ru.alexeystarchikov.moneywallet.reports.domain.ReportClassType
import ru.alexeystarchikov.moneywallet.reports.domain.ReportRoutes
import ru.alexeystarchikov.moneywallet.reports.presentation.NewReportDialog
import ru.alexeystarchikov.moneywallet.reports.presentation.ReportCreationMenu
import ru.alexeystarchikov.moneywallet.reports.presentation.ReportSettingsScreen
import ru.alexeystarchikov.moneywallet.reports.presentation.ReportTransactionsScreen
import ru.alexeystarchikov.moneywallet.reports.presentation.ReportViewPhoneScreen
import ru.alexeystarchikov.moneywallet.reports.presentation.ReportViewTabletScreen
import ru.alexeystarchikov.moneywallet.reports.presentation.ReportsScreen
import ru.alexeystarchikov.moneywallet.toImmutableList
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.TransactionEditRoutes
import ru.alexeystarchikov.moneywallet.util.DeviceConfiguration

@OptIn(ExperimentalMaterial3Api::class)
fun NavGraphBuilder.reportsNavigation(navController: NavController) {
    composable<ReportRoutes.ReportsListScreen> { backStackEntry ->
        val viewModel = koinViewModel<ReportsViewModel>(viewModelStoreOwner = backStackEntry)
        var isReordering by remember { mutableStateOf(false) }

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            topBar = {
                TopAppBar(
                    colors = topAppBarColorsDefault(),
                    title = {
                        Text(
                            text = stringResource(Res.string.title_activity_reports),
                            maxLines = 1
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = { navController.navigateUp() }) {
                            Icon(painterResource(Res.drawable.baseline_arrow_back_24), null)
                        }
                    },
                    actions = {
                        IconButton(onClick = { isReordering = true }) {
                            Icon(painterResource(Res.drawable.baseline_reorder_24), null)
                        }
                    }
                )
            }
        ) { contentPadding ->
            val reports by viewModel.reports.collectAsState()
            ReportsScreen(
                modifier = Modifier.padding(contentPadding),
                reports = reports,
                onDeleteReport = { viewModel.deleteCustomReport(it) },
                onSelectReport = { reportPresenter ->
                    navController.navigate(
                        ReportRoutes.ReportScreen(
                            reportPresenter.reportType.name,
                            reportPresenter.configName ?: ""
                        )
                    )
                }
            )
            if (isReordering) {
                ReorderItemsDialog(
                    items = reports
                        .filter { it.configName.isNullOrBlank() }
                        .map { it.reportType to it.name.text() }
                        .toImmutableList(),
                    onDismiss = { isReordering = false },
                    onConfirm = {
                        isReordering = false
                        viewModel.setReportsOrder(it)
                    }
                )
            }
        }
    }

    composable<ReportRoutes.ReportScreen>(
        deepLinks = listOf(navDeepLink {
            uriPattern = "mwapp://report-details/{reportType}?configName={configName}"
        })
    ) { backStackEntry ->
        // Selecting report from widget
        val args = backStackEntry.toRoute<ReportRoutes.ReportScreen>()
        val reportDetailsViewModel =
            koinViewModel<ReportDetailsViewModel>(viewModelStoreOwner = backStackEntry)

//        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID
//            && (windowSizeClass.windowWidthSizeClass == WindowWidthSizeClass.EXPANDED || windowSizeClass.windowHeightSizeClass == WindowHeightSizeClass.EXPANDED)
//        ) {
//            // Tablet mode, selecting report
//            LaunchedEffect(Unit) {
//                viewModel.selectReport(viewModel.reports.value.first { it.configName.isNullOrEmpty() })
//            }
//        }

        val windowSizeClass = currentWindowAdaptiveInfo().windowSizeClass
        val deviceConfiguration = DeviceConfiguration.fromWindowSizeClass(windowSizeClass)
        if (deviceConfiguration == DeviceConfiguration.TABLET_LANDSCAPE || deviceConfiguration == DeviceConfiguration.DESKTOP) {
            val rootEntry = remember(backStackEntry) {
                try {
                    navController.getBackStackEntry<ReportRoutes.ReportsListScreen>()
                } catch (_: Throwable) {
                    null
                }
            }
            val reportsViewModel =
                koinViewModel<ReportsViewModel>(
                    viewModelStoreOwner = rootEntry ?: backStackEntry
                )

            ReportViewTabletScreen(
                reportsViewModel = reportsViewModel,
                reportViewModel = reportDetailsViewModel,
                onTransactionClick = {
                    navController.navigate(TransactionEditRoutes.Editor.edit(it))
                },
                onGoBack = { navController.navigateUp() }
            )
        } else {
            ReportViewPhoneScreen(
                reportViewModel = reportDetailsViewModel,
                onReportSettings = {
                    navController.navigate(
                        ReportRoutes.ReportSettingsScreen(args.reportType, args.configName)
                    )
                },
                onReportTransactions = {
                    navController.navigate(
                        ReportRoutes.ReportTransactionsScreen(
                            args.reportType,
                            args.configName,
                            it.asString()
                        )
                    )
                },
                onGoBack = { navController.navigateUp() }
            )
        }
    }

    composable<ReportRoutes.ReportTransactionsScreen> { backStackEntry ->
        val entry = remember(backStackEntry) {
            try {
                navController.getBackStackEntry<ReportRoutes.ReportScreen>()
            } catch (_: Throwable) {
                backStackEntry
            }
        }

        val reportDetailsViewModel =
            koinViewModel<ReportDetailsViewModel>(viewModelStoreOwner = entry)

        backStackEntry.PassViaState<Boolean>("changed") {
            if (it)
                reportDetailsViewModel.dataChanged()
        }

        Scaffold(
            topBar = {
                TopAppBar(
                    colors = topAppBarColorsDefault(),
                    title = {
                        Column(Modifier.fillMaxWidth()) {
                            val reportTitle =
                                reportDetailsViewModel.reportTitle.collectAsState()
                            Text(
                                text = reportTitle.value,
                                maxLines = 1,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            val selectedItem =
                                reportDetailsViewModel.selectedItem.collectAsState()
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Text(
                                    text = selectedItem.value?.Title ?: "",
                                    maxLines = 1
                                )
                                Text(
                                    modifier = Modifier.weight(1f),
                                    text = selectedItem.value?.ValueText ?: "",
                                    textAlign = TextAlign.End,
                                    maxLines = 1,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = { navController.navigateUp() }) {
                            Icon(painterResource(Res.drawable.baseline_arrow_back_24), null)
                        }
                    }
                )
            }
        ) { innerPaddings ->
            val transactions = reportDetailsViewModel.transactions.collectAsLazyPagingItems()

            ReportTransactionsScreen(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPaddings),
                transactions = transactions,
                onClick = { navController.navigate(TransactionEditRoutes.Editor.edit(it)) }
            )
        }
    }

    composable<ReportRoutes.ReportSettingsScreen> { backStackEntry ->
        val entry = remember(backStackEntry) {
            try {
                navController.getBackStackEntry<ReportRoutes.ReportScreen>()
            } catch (_: Throwable) {
                backStackEntry
            }
        }
        val args = backStackEntry.toRoute<ReportRoutes.ReportSettingsScreen>()
        val reportDetailsViewModel =
            koinViewModel<ReportDetailsViewModel>(viewModelStoreOwner = entry)

        val newReportDialogOpened = remember { mutableStateOf(false) }

        Scaffold(
            topBar = {
                TopAppBar(
                    colors = topAppBarColorsDefault(),
                    title = {
                        Column(Modifier.fillMaxWidth()) {
                            val reportTitle =
                                reportDetailsViewModel.reportTitle.collectAsState()
                            Text(
                                text = stringResource(Res.string.prefs_activity_title),
                                maxLines = 1,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = reportTitle.value,
                                maxLines = 1
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = { navController.navigateUp() }) {
                            Icon(painterResource(Res.drawable.baseline_arrow_back_24), null)
                        }
                    },
                    actions = {
                        val configurationChangeCounter by reportDetailsViewModel.configurationChangeCounter.collectAsState()

                        ReportCreationMenu(
                            enabled = configurationChangeCounter > 0,
                            onNewReportClick = { newReportDialogOpened.value = true },
                            onSaveReportClick = { reportDetailsViewModel.saveCurrentConfiguration() }
                        )
                    }
                )
            }
        ) { innerPaddings ->
            if (newReportDialogOpened.value) {
                val rootEntry = remember(backStackEntry) {
                    try {
                        navController.getBackStackEntry<ReportRoutes.ReportsListScreen>()
                    } catch (_: Throwable) {
                        null
                    }
                }
                val reportsViewModel = koinViewModel<ReportsViewModel>(
                    viewModelStoreOwner = rootEntry ?: backStackEntry
                )
                val sourceTitle by reportDetailsViewModel.reportTitle.collectAsState()
                val sourceDescription by reportDetailsViewModel.reportDescription.collectAsState()
                val reportType =
                    remember(args.reportType) { ReportClassType.valueOf(args.reportType) }

                NewReportDialog(
                    reportType = reportType,
                    sourceName = sourceTitle,
                    sourceDescription = sourceDescription,
                    onDismissRequest = { newReportDialogOpened.value = false },
                    onConfirm = {
                        newReportDialogOpened.value = false
                        reportsViewModel.addCustomReport(it)
                        reportDetailsViewModel.saveNewReport(it)
                    }
                )
            }

            val vm = koinViewModel<ReportSettingsViewModel>()
            LaunchedEffect(Unit) {
                reportDetailsViewModel.configuration.zip(reportDetailsViewModel.calculator) { config, calculator ->
                    Pair(config, calculator)
                }.zip(reportDetailsViewModel.reportType) { pair, type ->
                    vm.setConfiguration(type, pair.first, pair.second)
                }.collect {}
            }

            ReportSettingsScreen(
                modifier = Modifier
                    .padding(innerPaddings)
                    .fillMaxSize(),
                viewModel = vm
            )
        }
    }
}

@Composable
private fun <T> NavBackStackEntry.PassViaState(name: String, setter: (T) -> Unit) {
    var seed by remember { mutableIntStateOf(0) }
    LaunchedEffect(seed) {
        savedStateHandle.getStateFlow<T?>(name, null)
            .filterNotNull()
            .collect {
                setter(it)
                savedStateHandle.remove<T?>(name)
                ++seed
            }
    }
}
