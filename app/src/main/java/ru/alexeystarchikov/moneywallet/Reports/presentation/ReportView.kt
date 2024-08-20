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
import ru.alexeystarchikov.moneywallet.Reports.domain.ReportClassType
import java.util.UUID

@Composable
fun ReportViewScreen(
    modifier: Modifier = Modifier,
    viewModel: ReportDetailsViewModel,
    onReportTransactionsClick: (UUID) -> Unit,
    onReportViewPresenter: (ReportViewPresenter) -> Unit = {},
) {
    val availableViews by viewModel.availableViews.collectAsState()
    val reportType by viewModel.reportType.collectAsState()
    var reportViewPresenter by rememberSaveable(availableViews) {
        val viewPresenter = when {
            availableViews.lineView -> ReportViewPresenter.LineChartView
            availableViews.barView -> ReportViewPresenter.BarChartView
            availableViews.pieView -> ReportViewPresenter.PieChartView
            availableViews.lineView -> ReportViewPresenter.ListItemsView
            else -> ReportViewPresenter.LineChartView
        }
        onReportViewPresenter(viewPresenter)
        mutableStateOf(viewPresenter)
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
                        onClick = {
                            reportViewPresenter = ReportViewPresenter.LineChartView
                            onReportViewPresenter(reportViewPresenter)
                        }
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
                        onClick = {
                            reportViewPresenter = ReportViewPresenter.BarChartView
                            onReportViewPresenter(reportViewPresenter)
                        }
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
                        onClick = {
                            reportViewPresenter = ReportViewPresenter.PieChartView
                            onReportViewPresenter(reportViewPresenter)
                        }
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
                        onClick = {
                            reportViewPresenter = ReportViewPresenter.ListItemsView
                            onReportViewPresenter(reportViewPresenter)
                        }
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
                val frequency by viewModel.reportFrequency.collectAsState()
                val chartItems by viewModel.items.collectAsState()
                val reportCurrency by viewModel.reportCurrency.collectAsState()

                val viewModifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)

                if (reportViewPresenter == ReportViewPresenter.LineChartView) {
                    if (reportType == ReportClassType.AccountBalance) {
                        AccountBalanceLineChartView(
                            modifier = viewModifier,
                            frequency = frequency,
                            list = chartItems,
                            currency = reportCurrency
                        )
                    } else {
                        ReportLineChartView(
                            modifier = viewModifier,
                            frequency = frequency,
                            title = reportTitle,
                            list = chartItems,
                            currency = reportCurrency
                        )
                    }
                }

                if (reportViewPresenter == ReportViewPresenter.BarChartView) {
                    when (reportType) {
                        ReportClassType.DynamicsInCategories -> {
                            DynamicsInCategoriesBarChartView(
                                modifier = viewModifier,
                                list = chartItems
                            )
                        }

                        ReportClassType.ProfitAndLoss -> {
                            ProfitAndLossBarChartView(
                                modifier = viewModifier,
                                title = reportTitle,
                                frequency = frequency,
                                list = chartItems,
                                currency = reportCurrency
                            )
                        }

                        else -> {
                            ReportBarChartView(
                                modifier = viewModifier,
                                title = reportTitle,
                                list = chartItems
                            )
                        }
                    }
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

                    if (reportType == ReportClassType.ProfitAndLoss) {
                        ProfitAndLossTableView(
                            modifier = viewModifier,
                            list = chartItems,
                            currency = reportCurrency,
                            onItemClick = {
                                if (availableViews.transactionsView) {
                                    viewModel.setSelected(it)
                                    onReportTransactionsClick(it.Id)
                                }
                            }
                        )
                    } else {
                        ReportListView(
                            modifier = viewModifier,
                            list = chartItems,
                            totalValueText = "totalValueText",
                            onItemClick = {
                                if (availableViews.transactionsView) {
                                    viewModel.setSelected(it)
                                    onReportTransactionsClick(it.Id)
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
