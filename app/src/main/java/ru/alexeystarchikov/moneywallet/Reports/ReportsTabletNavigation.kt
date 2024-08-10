package ru.alexeystarchikov.moneywallet.Reports

import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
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
fun ReportsTabletNavigation(
    navController: NavHostController,
    startDestination: String,
    widthExpanded: Boolean,
    modifier: Modifier = Modifier,
    viewModel: ReportsViewModel,
    viewModelFactory: ViewModelProvider.Factory
) {
    NavHost(
        modifier = modifier,
        navController = navController,
        startDestination = startDestination
    ) {
        composable(route = Screen.ReportsListScreen.route) {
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

            val configurationChangeCounter by reportViewModel.configurationChangeCounter.collectAsState()
            val configurationChanged =
                remember(configurationChangeCounter) { reportViewModel.needToRefreshReport }
            if (configurationChanged)
                reportViewModel.refreshIfChanged()
            val reportCalculationProgress by reportViewModel.progress().collectAsState()

            if (widthExpanded) {
                // Landscape mode
                Row(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .weight(.7f)
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            if (reportCalculationProgress != null) {
                                LinearProgressIndicator(
                                    progress = { (reportCalculationProgress ?: 0) / 100f },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }

                            ReportViewScreen(
                                viewModel = reportViewModel,
                                onReportTransactionsClick = {
                                    navController.navigate(Screen.ReportTransactionsScreen.route)
                                }
                            )
                        }
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .weight(.3f)
                    ) {
                        ReportSettingsScreen(viewModel = reportViewModel)
                    }
                }
            } else {
                // Portrait mode
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(.4f)
                            .padding(bottom = 16.dp)
                    ) {
                        ReportSettingsScreen(viewModel = reportViewModel)
                    }

                    HorizontalDivider()

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                            .weight(1f)
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            if (reportCalculationProgress != null) {
                                LinearProgressIndicator(
                                    progress = { (reportCalculationProgress ?: 0) / 100f },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }

                            ReportViewScreen(
                                viewModel = reportViewModel,
                                onReportTransactionsClick = {
                                    navController.navigate(Screen.ReportTransactionsScreen.route)
                                }
                            )
                        }
                    }
                }
            }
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
