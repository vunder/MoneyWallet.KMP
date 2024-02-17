package ru.alexeystarchikov.moneywallet.Reports.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.Screen
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.CustomReportViewModel
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReportItemTransaction
import ru.alexeystarchikov.moneywallet.Reports.domain.CustomBarChartReportPresenter
import ru.alexeystarchikov.moneywallet.Reports.domain.CustomLineChartReportPresenter
import ru.alexeystarchikov.moneywallet.Reports.domain.CustomListViewReportPresenter
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.models.Currency

@Composable
fun ReportViewScreen(
    navController: NavController,
    viewModel: CustomReportViewModel
) {
    var reportViewPresenter by rememberSaveable(viewModel.javaClass.name) {
        mutableStateOf(
            when {
                viewModel.hasLineView() -> ReportViewPresenter.LineChartView
                viewModel.hasBarView() -> ReportViewPresenter.BarChartView
                viewModel.hasPieView() -> ReportViewPresenter.PieChartView
                viewModel.hasListView() -> ReportViewPresenter.ListItemsView
                else -> ReportViewPresenter.LineChartView
            }
        )
    }

    Scaffold(
        bottomBar = {
            NavigationBar {
                if (viewModel.hasLineView())
                    NavigationBarItem(
                        icon = {
                            Icon(
                                painterResource(id = R.drawable.ic_show_chart_black_24dp),
                                contentDescription = stringResource(id = R.string.report_view_line)
                            )
                        },
                        label = { Text(stringResource(id = R.string.report_view_line)) },
                        selected = reportViewPresenter == ReportViewPresenter.LineChartView,
                        onClick = { reportViewPresenter = ReportViewPresenter.LineChartView }
                    )
                if (viewModel.hasBarView())
                    NavigationBarItem(
                        icon = {
                            Icon(
                                painterResource(id = R.drawable.ic_equalizer_black_24dp),
                                contentDescription = stringResource(id = R.string.report_view_bar)
                            )
                        },
                        label = { Text(stringResource(id = R.string.report_view_bar)) },
                        selected = reportViewPresenter == ReportViewPresenter.BarChartView,
                        onClick = { reportViewPresenter = ReportViewPresenter.BarChartView }
                    )
                if (viewModel.hasPieView())
                    NavigationBarItem(
                        icon = {
                            Icon(
                                painterResource(id = R.drawable.ic_pie_chart_black_24dp),
                                contentDescription = stringResource(id = R.string.report_view_pie)
                            )
                        },
                        label = { Text(stringResource(id = R.string.report_view_pie)) },
                        selected = reportViewPresenter == ReportViewPresenter.PieChartView,
                        onClick = { reportViewPresenter = ReportViewPresenter.PieChartView }
                    )
                if (viewModel.hasListView())
                    NavigationBarItem(
                        icon = {
                            Icon(
                                Icons.AutoMirrored.Filled.List,
                                contentDescription = stringResource(id = R.string.report_view_list)
                            )
                        },
                        label = { Text(stringResource(id = R.string.report_view_list)) },
                        selected = reportViewPresenter == ReportViewPresenter.ListItemsView,
                        onClick = { reportViewPresenter = ReportViewPresenter.ListItemsView }
                    )
            }
        }
    ) { innerPaddings ->
        val reportCalculationProgress by viewModel.progress().collectAsStateWithLifecycle()

        Box(
            modifier = Modifier.padding(innerPaddings)
        ) {
            if (reportCalculationProgress != null) {
                LinearProgressIndicator(
                    progress = { (reportCalculationProgress ?: 0) / 100f },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Column(modifier = Modifier.fillMaxSize()) {
                val reportTitle by viewModel.reportTitle().collectAsStateWithLifecycle()
                val chartItems by viewModel.chartItems().collectAsStateWithLifecycle()
                val reportCurrency by viewModel.reportCurrency()
                    .collectAsStateWithLifecycle(initialValue = Currency.UNKNOWN)
                reportCurrency.setPreserveDecimals(
                    PreferencesHelper.getPreserveDecimals(LocalContext.current)
                )

                if (reportViewPresenter == ReportViewPresenter.LineChartView) {
                    // Getting custom renderer class
                    val prefix = viewModel.javaClass.name
                        .replace("ReportViewModel", "")
                        .replace(".ViewModels.", ".presentation.")
                    val clazz = try {
                        Class.forName("$prefix.ReportLineChartPresenter")
                    } catch (e: Exception) {
                        null
                    }
                    val modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)

                    (clazz?.getDeclaredConstructor()
                        ?.newInstance() as? CustomLineChartReportPresenter)
                        ?.Render(
                            modifier = modifier,
                            title = reportTitle,
                            frequency = remember { viewModel.frequency },
                            list = chartItems,
                            reportCurrency = reportCurrency
                        ) ?: run {
                        ReportLineChartView(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            remember { viewModel.frequency },
                            reportTitle,
                            chartItems,
                            reportCurrency
                        )
                    }
                }

                if (reportViewPresenter == ReportViewPresenter.BarChartView) {
                    // Getting custom renderer class
                    val prefix = viewModel.javaClass.name
                        .replace("ReportViewModel", "")
                        .replace(".ViewModels.", ".presentation.")
                    val clazz = try {
                        Class.forName("$prefix.ReportBarChartPresenter")
                    } catch (e: Exception) {
                        null
                    }
                    val modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                    (clazz?.getDeclaredConstructor()
                        ?.newInstance() as? CustomBarChartReportPresenter)
                        ?.Render(
                            modifier = modifier,
                            title = reportTitle,
                            frequency = remember { viewModel.frequency },
                            list = chartItems,
                            reportCurrency = reportCurrency
                        ) ?: run {
                        ReportBarChartView(
                            modifier = modifier,
                            title = reportTitle,
                            list = chartItems
                        )
                    }
                }

                if (reportViewPresenter == ReportViewPresenter.PieChartView)
                    ReportPieChartView(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        reportTitle,
                        chartItems,
                        reportCurrency
                    )

                if (reportViewPresenter == ReportViewPresenter.ListItemsView) {
                    val totalValueText by viewModel.totalValueText().collectAsStateWithLifecycle()

                    // Getting custom renderer class
                    val prefix = viewModel.javaClass.name
                        .replace("ReportViewModel", "")
                        .replace(".ViewModels.", ".presentation.")
                    val clazz = try {
                        Class.forName("$prefix.ReportListViewPresenter")
                    } catch (e: Exception) {
                        null
                    }
                    val modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)

                    (clazz?.getDeclaredConstructor()
                        ?.newInstance() as? CustomListViewReportPresenter)
                        ?.Render(
                            modifier = modifier,
                            title = reportTitle,
                            frequency = remember { viewModel.frequency },
                            list = chartItems,
                            reportCurrency = reportCurrency,
                            onItemClick = {
                                if (viewModel is ReportItemTransaction) {
                                    viewModel.setChartItem(it)
                                    navController.navigate(Screen.ReportTransactionsScreen.route)
                                }
                            }
                        ) ?: run {
                        ReportListView(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            list = chartItems,
                            reportCurrency = reportCurrency,
                            totalValueText = totalValueText,
                            onItemClick = {
                                if (viewModel is ReportItemTransaction) {
                                    viewModel.setChartItem(it)
                                    navController.navigate(Screen.ReportTransactionsScreen.route)
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
