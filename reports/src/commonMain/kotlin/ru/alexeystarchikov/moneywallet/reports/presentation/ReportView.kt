package ru.alexeystarchikov.moneywallet.reports.presentation

import ru.alexeystarchikov.moneywallet.reports.models.ChartItem
import ru.alexeystarchikov.moneywallet.reports.models.DynamicsInCategoryChartItem
import ru.alexeystarchikov.moneywallet.toImmutableList
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import moneywallet.reports.generated.resources.Res
import moneywallet.reports.generated.resources.baseline_bar_chart_24
import moneywallet.reports.generated.resources.baseline_line_chart_24
import moneywallet.reports.generated.resources.baseline_list_24
import moneywallet.reports.generated.resources.baseline_pie_chart_24
import moneywallet.reports.generated.resources.report_view_bar
import moneywallet.reports.generated.resources.report_view_line
import moneywallet.reports.generated.resources.report_view_list
import moneywallet.reports.generated.resources.report_view_pie
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.currentPlatform
import ru.alexeystarchikov.moneywallet.extensions.formatWith
import ru.alexeystarchikov.moneywallet.reports.application.ReportDetailsViewModel
import ru.alexeystarchikov.moneywallet.reports.domain.ReportClassType
import ru.alexeystarchikov.moneywallet.reports.domain.ReportViewPresenter
import kotlin.uuid.Uuid

@Composable
fun ReportViewScreen(
    modifier: Modifier = Modifier,
    viewModel: ReportDetailsViewModel,
    onReportTransactionsClick: (Uuid) -> Unit
) {
    val availableViews by viewModel.availableViews.collectAsState()
    val reportType by viewModel.reportType.collectAsState(ReportClassType.None)
    var reportViewPresenter by rememberSaveable(availableViews) {
        val viewPresenter = when {
            availableViews.barFirst && availableViews.barView -> ReportViewPresenter.BarChartView
            availableViews.lineView -> ReportViewPresenter.LineChartView
            availableViews.barView -> ReportViewPresenter.BarChartView
            availableViews.pieView -> ReportViewPresenter.PieChartView
            availableViews.lineView -> ReportViewPresenter.ListItemsView
            else -> ReportViewPresenter.LineChartView
        }
        mutableStateOf(viewPresenter)
    }

    Scaffold(
        modifier = modifier,
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            NavigationBar {
                if (availableViews.lineView)
                    NavigationBarItem(
                        icon = {
                            Icon(
                                painterResource(Res.drawable.baseline_line_chart_24),
                                stringResource(Res.string.report_view_line)
                            )
                        },
                        label = { Text(stringResource(Res.string.report_view_line)) },
                        selected = reportViewPresenter == ReportViewPresenter.LineChartView,
                        onClick = { reportViewPresenter = ReportViewPresenter.LineChartView }
                    )
                if (availableViews.barView)
                    NavigationBarItem(
                        icon = {
                            Icon(
                                painterResource(Res.drawable.baseline_bar_chart_24),
                                stringResource(Res.string.report_view_bar)
                            )
                        },
                        label = { Text(stringResource(Res.string.report_view_bar)) },
                        selected = reportViewPresenter == ReportViewPresenter.BarChartView,
                        onClick = { reportViewPresenter = ReportViewPresenter.BarChartView }
                    )
                if (availableViews.pieView)
                    NavigationBarItem(
                        icon = {
                            Icon(
                                painterResource(Res.drawable.baseline_pie_chart_24),
                                stringResource(Res.string.report_view_pie)
                            )
                        },
                        label = { Text(stringResource(Res.string.report_view_pie)) },
                        selected = reportViewPresenter == ReportViewPresenter.PieChartView,
                        onClick = { reportViewPresenter = ReportViewPresenter.PieChartView }
                    )
                if (availableViews.listView)
                    NavigationBarItem(
                        icon = {
                            Icon(
                                painterResource(Res.drawable.baseline_list_24),
                                stringResource(Res.string.report_view_list)
                            )
                        },
                        label = { Text(stringResource(Res.string.report_view_list)) },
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
//                val reportTitle by viewModel.reportTitle.collectAsState()
                val frequency by viewModel.reportFrequency.collectAsState()
                val chartItems by viewModel.items.collectAsState()
                val reportCurrency by viewModel.reportCurrency.collectAsState()
                val canExpandLeft by viewModel.canExpandLeft.collectAsState()

                val viewModifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)

                if (reportViewPresenter == ReportViewPresenter.LineChartView) {
                    val amountFormatFunction = remember {
                        { value: BigDecimal ->
                            value.formatWith(
                                currentPlatform,
                                reportCurrency,
                                true
                            )
                        }
                    }
                    if (reportType == ReportClassType.AccountBalance || reportType == ReportClassType.DynamicsInCategories) {
                        val lines = remember(chartItems, reportType) {
                            if (reportType == ReportClassType.DynamicsInCategories)
                                chartItems.map { (it as DynamicsInCategoryChartItem).runningTotal }
                                    .filter { it.data.isNotEmpty() }
                                    .toImmutableList<ChartItem>()
                            else
                                chartItems
                        }
                        if (lines.isNotEmpty()) AccountBalanceLineChartView(
                            modifier = viewModifier,
                            frequency = frequency,
                            list = lines,
                            amount2Text = amountFormatFunction,
                            onExpandLeft = { viewModel.expandLeftBorder(); Unit }.takeIf { canExpandLeft }
                        )
                    } else if (reportType != ReportClassType.None) {
                        ReportLineChartView(
                            modifier = viewModifier,
                            frequency = frequency,
//                            title = reportTitle,
                            list = chartItems,
                            amount2Text = amountFormatFunction,
                            showTrendLine = reportType == ReportClassType.NetWorth,
                            onExpandLeft = { viewModel.expandLeftBorder(); Unit }.takeIf { canExpandLeft }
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
//                                title = reportTitle,
                                frequency = frequency,
                                list = chartItems,
                                amount2Text = remember {
                                    { value: BigDecimal ->
                                        value.formatWith(
                                            currentPlatform,
                                            reportCurrency,
                                            true
                                        )
                                    }
                                },
                                onExpandLeft = { viewModel.expandLeftBorder(); Unit }.takeIf { canExpandLeft }
                            )
                        }

                        else -> {
                            ReportBarChartView(
                                modifier = viewModifier,
//                                title = reportTitle,
                                list = chartItems
                            )
                        }
                    }
                }

                if (reportViewPresenter == ReportViewPresenter.PieChartView) {
                    ReportPieChartView(
                        modifier = viewModifier,
//                        title = reportTitle,
                        list = chartItems,
//                        currency = reportCurrency
                        onItemClick = {
                            if (availableViews.transactionsView) {
                                viewModel.setSelected(it)
                                onReportTransactionsClick(it.Id)
                            }
                        },
                    )
                }

                if (reportViewPresenter == ReportViewPresenter.ListItemsView) {
                    val totalValueText by viewModel.totalText.collectAsState()

                    when (reportType) {
                        ReportClassType.ProfitAndLoss -> {
                            ProfitAndLossTableView(
                                modifier = viewModifier,
                                list = chartItems,
                                amount2Text = remember {
                                    { value: BigDecimal ->
                                        value.formatWith(
                                            currentPlatform,
                                            reportCurrency,
                                            true
                                        )
                                    }
                                },
                                onItemClick = {
                                    if (availableViews.transactionsView) {
                                        viewModel.setSelected(it)
                                        onReportTransactionsClick(it.Id)
                                    }
                                }
                            )
                        }

                        ReportClassType.DynamicsInCategories -> {
                            DynamicsInCategoriesTableView(
                                modifier = viewModifier,
                                list = chartItems,
                                onItemClick = {
                                    if (availableViews.transactionsView) {
                                        viewModel.setSelected(it)
                                        onReportTransactionsClick(it.Id)
                                    }
                                }
                            )
                        }

                        else -> {
                            ReportListView(
                                modifier = viewModifier,
                                list = chartItems,
                                totalValueText = totalValueText,
                                onItemClick = {
                                    if (availableViews.transactionsView) {
                                        viewModel.setSelected(it)
                                        onReportTransactionsClick(it.Id)
                                    }
                                },
                                onExcludeItem = { viewModel.exclude(it) }
                            )
                        }
                    }
                }
            }
        }
    }
}
