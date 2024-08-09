package ru.alexeystarchikov.moneywallet.Reports

import android.util.Log
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.paging.compose.collectAsLazyPagingItems
import ru.alexeystarchikov.moneywallet.ComposableActivityBase
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReportsViewModel
import ru.alexeystarchikov.moneywallet.Reports.models.EmptyReportPresenter
import ru.alexeystarchikov.moneywallet.Reports.presentation.ReportSettingsScreen
import ru.alexeystarchikov.moneywallet.Reports.presentation.ReportTransactionsScreen
import ru.alexeystarchikov.moneywallet.Reports.presentation.ReportViewScreen

@Composable
fun ReportsPhoneNavigation(
    modifier: Modifier = Modifier,
    navController: NavHostController,
    startDestination: String,
    viewModel: ReportsViewModel,
    viewModelFactory: ViewModelProvider.Factory,
) {
    val context = LocalContext.current

    NavHost(
        modifier = modifier,
        navController = navController,
        startDestination = startDestination
    ) {
        composable(route = Screen.ReportsListScreen.route) {
            val reports by viewModel.reports.collectAsState()

            ru.alexeystarchikov.moneywallet.Reports.presentation.ReportsScreen(
                reports = reports,
                onDeleteReport = { reportPresenter ->
                    viewModel.deleteCustomReport(
                        reportPresenter,
                        context
                    )
                },
                onSelectReport = { reportPresenter ->
                    viewModel.selectReport(reportPresenter)
                    navController.navigate(Screen.ReportScreen.route)
                }
            )
        }

        composable(route = Screen.ReportScreen.route) {
            val selectedReport by viewModel.selectedReport.collectAsState()
            if (selectedReport == EmptyReportPresenter)
                return@composable
            val localContext = LocalContext.current
            val reportViewModel =
                remember(selectedReport.reportType.name, selectedReport.configName) {
                    ViewModelProvider(
                        localContext as ComposableActivityBase,
                        viewModelFactory
                    )[selectedReport.reportType].apply {
                        if (!it.savedStateHandle.contains("foo")) {
                            it.savedStateHandle["foo"] = true
                            Log.d(
                                "reports",
                                "Screen.ReportScreen.route getting vm ${this.hashCode()}}"
                            )
                            setPresenter(
                                presenter = selectedReport,
                                context = localContext,
                                reCreate = true,
                                resetSelected = true
                            )
                        }
                    }
                }
            Log.d("reports", "Screen.ReportScreen.route over ${viewModel.hashCode()}")
            reportViewModel.refreshIfChanged()

            ReportViewScreen(
                viewModel = reportViewModel,
                onReportTransactionsClick = { navController.navigate(Screen.ReportTransactionsScreen.route) }
            )
        }

        composable(route = Screen.ReportSettingsScreen.route) {
            val selectedReport by viewModel.selectedReport.collectAsState()
            if (selectedReport == EmptyReportPresenter)
                return@composable
            val localContext = LocalContext.current
            val reportViewModel =
                remember(selectedReport.reportType.name, selectedReport.configName) {
                    ViewModelProvider(
                        localContext as ComposableActivityBase,
                        viewModelFactory
                    )[selectedReport.reportType].apply {
                        setPresenter(selectedReport, localContext)
                    }
                }

            ReportSettingsScreen(
                Modifier.fillMaxSize(),
                reportViewModel
            )
        }

        composable(route = Screen.ReportTransactionsScreen.route) {
            val selectedReport by viewModel.selectedReport.collectAsState()
            if (selectedReport == EmptyReportPresenter)
                return@composable
            val localContext = LocalContext.current
            val reportViewModel =
                remember(selectedReport.reportType.name, selectedReport.configName) {
                    ViewModelProvider(
                        localContext as ComposableActivityBase,
                        viewModelFactory
                    )[selectedReport.reportType].apply {
                        setPresenter(selectedReport, localContext)
                    }
                }

            val transactions = reportViewModel.getTransactionsList.collectAsLazyPagingItems()

            Log.d("report", "Screen.ReportTransactionsScreen.route")

            ReportTransactionsScreen(
                transactions = transactions,
                onClick = {
                    // TODO: Edit transaction and refresh viewmodel if changed
//                    onEditTransaction
//                    if (it) {
//                        val selectedReport = _viewModel.selectedReport.value
//                        ViewModelProvider(
//                            this@ReportsActivity,
//                            viewModelFactory
//                        )[selectedReport.reportType].apply {
//                            dataChanged()
//                        }
//                    }
                }
            )
        }
    }
}
