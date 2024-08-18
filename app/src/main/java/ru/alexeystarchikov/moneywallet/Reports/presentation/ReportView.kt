package ru.alexeystarchikov.moneywallet.Reports.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.application.ReportDetailsViewModel
import java.util.UUID

@Composable
fun ReportViewScreen(
    modifier: Modifier = Modifier,
    viewModel: ReportDetailsViewModel,
    onReportTransactionsClick: (UUID) -> Unit
) {
    val availableViews by viewModel.availableViews.collectAsState()
    var reportViewPresenter by rememberSaveable(availableViews) {
        mutableStateOf(
            when {
                availableViews.lineView -> ReportViewPresenter.LineChartView
                availableViews.barView -> ReportViewPresenter.BarChartView
                availableViews.pieView -> ReportViewPresenter.PieChartView
                availableViews.lineView -> ReportViewPresenter.ListItemsView
                else -> ReportViewPresenter.LineChartView
            }
        )
    }

    Scaffold(
        modifier = modifier,
        bottomBar = {
            NavigationBar {
                if (availableViews.lineView)
                    NavigationBarItem(
                        icon = {
                            Icon(
                                Icons.AutoMirrored.Filled.ShowChart,
                                stringResource(id = R.string.report_view_line)
                            )
                        },
                        label = { Text(stringResource(id = R.string.report_view_line)) },
                        selected = reportViewPresenter == ReportViewPresenter.LineChartView,
                        onClick = { reportViewPresenter = ReportViewPresenter.LineChartView }
                    )
                if (availableViews.barView)
                    NavigationBarItem(
                        icon = {
                            Icon(
                                Icons.Default.BarChart,
                                stringResource(id = R.string.report_view_bar)
                            )
                        },
                        label = { Text(stringResource(id = R.string.report_view_bar)) },
                        selected = reportViewPresenter == ReportViewPresenter.BarChartView,
                        onClick = { reportViewPresenter = ReportViewPresenter.BarChartView }
                    )
                if (availableViews.pieView)
                    NavigationBarItem(
                        icon = {
                            Icon(
                                Icons.Default.PieChart,
                                stringResource(id = R.string.report_view_pie)
                            )
                        },
                        label = { Text(stringResource(id = R.string.report_view_pie)) },
                        selected = reportViewPresenter == ReportViewPresenter.PieChartView,
                        onClick = { reportViewPresenter = ReportViewPresenter.PieChartView }
                    )
                if (availableViews.listView)
                    NavigationBarItem(
                        icon = {
                            Icon(
                                Icons.AutoMirrored.Filled.List,
                                stringResource(id = R.string.report_view_list)
                            )
                        },
                        label = { Text(stringResource(id = R.string.report_view_list)) },
                        selected = reportViewPresenter == ReportViewPresenter.ListItemsView,
                        onClick = { reportViewPresenter = ReportViewPresenter.ListItemsView }
                    )
            }
        }
    ) { innerPaddings ->
        val reportCalculationProgress by viewModel.progress.collectAsState()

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
                val reportTitle by viewModel.reportTitle.collectAsState()
                val chartItems by viewModel.items.collectAsState()
                val reportCurrency by viewModel.reportCurrency.collectAsState()

                if (reportViewPresenter == ReportViewPresenter.LineChartView) {
//                    // Getting custom renderer class
//                    val prefix = viewModel.javaClass.name
//                        .replace("ReportViewModel", "")
//                        .replace(".ViewModels.", ".presentation.")
//                    val clazz = try {
//                        Class.forName("$prefix.ReportLineChartPresenter")
//                    } catch (e: Exception) {
//                        null
//                    }
                    val viewModifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
//
//                    (clazz?.getDeclaredConstructor()
//                        ?.newInstance() as? CustomLineChartReportPresenter)
//                        ?.Render(
//                            modifier = viewModifier,
//                            title = reportTitle,
//                            frequency = remember { viewModel.frequency },
//                            list = chartItems,
//                            reportCurrency = reportCurrency
//                        ) ?: run {
//                        ReportLineChartView(
//                            modifier = viewModifier,
//                            remember { viewModel.frequency },
//                            reportTitle,
//                            chartItems,
//                            reportCurrency
//                        )
//                    }
                    val frequency by viewModel.reportFrequency.collectAsState()
                    ReportLineChartView(
                        modifier = viewModifier,
                        frequency,
                        reportTitle,
                        chartItems,
                        reportCurrency
                    )
                }

                if (reportViewPresenter == ReportViewPresenter.BarChartView) {
                    Text("Bar chart")
//                    // Getting custom renderer class
//                    val prefix = viewModel.javaClass.name
//                        .replace("ReportViewModel", "")
//                        .replace(".ViewModels.", ".presentation.")
//                    val clazz = try {
//                        Class.forName("$prefix.ReportBarChartPresenter")
//                    } catch (e: Exception) {
//                        null
//                    }
//                    val viewModifier = Modifier
//                        .fillMaxWidth()
//                        .weight(1f)
//                    (clazz?.getDeclaredConstructor()
//                        ?.newInstance() as? CustomBarChartReportPresenter)
//                        ?.Render(
//                            modifier = viewModifier,
//                            title = reportTitle,
//                            frequency = remember { viewModel.frequency },
//                            list = chartItems,
//                            reportCurrency = reportCurrency
//                        ) ?: run {
//                        ReportBarChartView(
//                            modifier = viewModifier,
//                            title = reportTitle,
//                            list = chartItems
//                        )
//                    }
                }

                if (reportViewPresenter == ReportViewPresenter.PieChartView) {
                    ReportPieChartView(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        reportTitle,
                        chartItems,
                        reportCurrency
                    )
                }

                if (reportViewPresenter == ReportViewPresenter.ListItemsView) {
//                    val totalValueText by viewModel.totalValueText().collectAsState()

                    ReportListView(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        list = chartItems,
                        totalValueText = "totalValueText",
                        onItemClick = {
                            if (availableViews.transactionsView) {
                                viewModel.setSelected(it)
                                onReportTransactionsClick(it.Id)
                            }
                        }
                    )

//                    // Getting custom renderer class
//                    val prefix = viewModel.javaClass.name
//                        .replace("ReportViewModel", "")
//                        .replace(".ViewModels.", ".presentation.")
//                    val clazz = try {
//                        Class.forName("$prefix.ReportListViewPresenter")
//                    } catch (e: Exception) {
//                        null
//                    }
//
//                    (clazz?.getDeclaredConstructor()
//                        ?.newInstance() as? CustomListViewReportPresenter)
//                        ?.Render(
//                            modifier = Modifier
//                                .fillMaxWidth()
//                                .weight(1f),
//                            title = reportTitle,
//                            frequency = remember { viewModel.frequency },
//                            list = chartItems,
//                            reportCurrency = reportCurrency,
//                            onItemClick = {
//                                if (viewModel is ReportItemTransaction) {
//                                    viewModel.setChartItem(it)
//                                    onReportTransactionsClick()
//                                }
//                            }
//                        ) ?: run {
//                        ReportListView(
//                            modifier = Modifier
//                                .fillMaxWidth()
//                                .weight(1f),
//                            list = chartItems,
//                            reportCurrency = reportCurrency,
//                            totalValueText = totalValueText,
//                            onItemClick = {
//                                if (viewModel is ReportItemTransaction) {
//                                    viewModel.setChartItem(it)
//                                    onReportTransactionsClick()
//                                }
//                            }
//                        )
//                    }
                }
            }
        }
    }
}
