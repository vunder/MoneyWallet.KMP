package ru.alexeystarchikov.moneywallet.reports

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import androidx.paging.compose.collectAsLazyPagingItems
import kotlinx.coroutines.flow.zip
import kotlinx.coroutines.runBlocking
import moneywallet.reports.generated.resources.Res
import moneywallet.reports.generated.resources.baseline_reorder_24
import moneywallet.reports.generated.resources.prefs_activity_title
import moneywallet.reports.generated.resources.title_activity_reports
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import ru.alexeystarchikov.moneywallet.AppSnackbarHost
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.navigation.AppNavigator
import ru.alexeystarchikov.moneywallet.navigation.ListDetailPanes
import ru.alexeystarchikov.moneywallet.navigation.ResultEffect
import ru.alexeystarchikov.moneywallet.navigation.ResultKeys
import ru.alexeystarchikov.moneywallet.navigation.flowScopeOwnerOrNull
import ru.alexeystarchikov.moneywallet.navigation.sharedNavBounds
import ru.alexeystarchikov.moneywallet.presentation.BackNavigationButton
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
import ru.alexeystarchikov.moneywallet.reports.presentation.ReportTitleSharedKey
import ru.alexeystarchikov.moneywallet.reports.presentation.ReportTransactionsScreen
import ru.alexeystarchikov.moneywallet.reports.presentation.ReportViewPhoneScreen
import ru.alexeystarchikov.moneywallet.reports.presentation.ReportsScreen
import ru.alexeystarchikov.moneywallet.toImmutableList
import kotlin.uuid.Uuid

/** List-detail scene key of the reports list, a report and its settings or transactions */
private const val REPORTS_PANES = "reports"

fun EntryProviderScope<NavKey>.reportsNavigation(
    navigator: AppNavigator,
    onOpenTransaction: (Uuid) -> Unit
) {
    entry<ReportRoutes.ReportsListScreen>(
        metadata = ListDetailPanes.listPane(REPORTS_PANES) {
            Surface(Modifier.fillMaxSize()) {}
        }
    ) {
        val viewModel = koinViewModel<ReportsViewModel>()
        var isReordering by remember { mutableStateOf(false) }

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            snackbarHost = { AppSnackbarHost() },
            topBar = {
                TopAppBar(
                    colors = topAppBarColorsDefault(),
                    title = {
                        Text(
                            text = stringResource(Res.string.title_activity_reports),
                            maxLines = 1
                        )
                    },
                    navigationIcon = { BackNavigationButton(onClick = { navigator.navigateUp() }) },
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
                    runBlocking {
                        // On wide windows a picked report replaces the open one; on phones the list is on top anyway
                        navigator.navigate(
                            ReportRoutes.ReportScreen(
                                reportPresenter.reportType.name,
                                reportPresenter.configName ?: "",
                                reportPresenter.name.getText()
                            ),
                            popUpTo = ReportRoutes.ReportsListScreen::class
                        )
                    }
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

    entry<ReportRoutes.ReportScreen>(metadata = ListDetailPanes.detailPane(REPORTS_PANES)) { args ->
        // Selecting report from widget
        val reportDetailsViewModel = koinViewModel<ReportDetailsViewModel>()

//        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID
//            && (windowSizeClass.windowWidthSizeClass == WindowWidthSizeClass.EXPANDED || windowSizeClass.windowHeightSizeClass == WindowHeightSizeClass.EXPANDED)
//        ) {
//            // Tablet mode, selecting report
//            LaunchedEffect(Unit) {
//                viewModel.selectReport(viewModel.reports.value.first { it.configName.isNullOrEmpty() })
//            }
//        }

        // On wide windows settings and transactions replace each other next to the report;
        // on phones the report is on top anyway
        ReportViewPhoneScreen(
            reportViewModel = reportDetailsViewModel,
            onReportSettings = {
                navigator.navigate(
                    ReportRoutes.ReportSettingsScreen(args.reportType, args.configName),
                    popUpTo = ReportRoutes.ReportScreen::class
                )
            },
            onReportTransactions = {
                navigator.navigate(
                    ReportRoutes.ReportTransactionsScreen(
                        args.reportType,
                        args.configName,
                        it.asString()
                    ),
                    popUpTo = ReportRoutes.ReportScreen::class
                )
            },
            onGoBack = { navigator.navigateUp() },
            titleModifier = Modifier.sharedNavBounds(
                ReportTitleSharedKey(args.reportType, args.configName)
            )
        )
    }

    entry<ReportRoutes.ReportTransactionsScreen>(metadata = ListDetailPanes.extraPane(REPORTS_PANES)) {
        val entry = flowScopeOwnerOrNull<ReportRoutes.ReportScreen>() ?: checkNotNull(LocalViewModelStoreOwner.current)

        val reportDetailsViewModel =
            koinViewModel<ReportDetailsViewModel>(viewModelStoreOwner = entry)

        ResultEffect<Boolean>(ResultKeys.TRANSACTION_CHANGED) {
            if (it)
                reportDetailsViewModel.dataChanged()
        }

        Scaffold(
            snackbarHost = { AppSnackbarHost() },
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
                    navigationIcon = { BackNavigationButton(onClick = { navigator.navigateUp() }) }
                )
            }
        ) { innerPaddings ->
            val transactions = reportDetailsViewModel.transactions.collectAsLazyPagingItems()

            ReportTransactionsScreen(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPaddings),
                transactions = transactions,
                onClick = onOpenTransaction
            )
        }
    }

    entry<ReportRoutes.ReportSettingsScreen>(metadata = ListDetailPanes.extraPane(REPORTS_PANES)) { args ->
        val entry = flowScopeOwnerOrNull<ReportRoutes.ReportScreen>()
            ?: checkNotNull(LocalViewModelStoreOwner.current)
        val reportDetailsViewModel =
            koinViewModel<ReportDetailsViewModel>(viewModelStoreOwner = entry)

        val newReportDialogOpened = remember { mutableStateOf(false) }

        Scaffold(
            snackbarHost = { AppSnackbarHost() },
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
                    navigationIcon = { BackNavigationButton(onClick = { navigator.navigateUp() }) },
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
                val reportsViewModel = koinViewModel<ReportsViewModel>(
                    viewModelStoreOwner = flowScopeOwnerOrNull<ReportRoutes.ReportsListScreen>() ?: checkNotNull(LocalViewModelStoreOwner.current)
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
