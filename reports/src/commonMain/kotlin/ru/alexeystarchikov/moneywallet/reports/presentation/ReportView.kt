package ru.alexeystarchikov.moneywallet.reports.presentation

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
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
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
import ru.alexeystarchikov.moneywallet.extensions.toDouble
import ru.alexeystarchikov.moneywallet.extensions.zero
import ru.alexeystarchikov.moneywallet.helpers.format
import ru.alexeystarchikov.moneywallet.models.BigDecimalTypeConverter
import ru.alexeystarchikov.moneywallet.reports.application.ReportDetailsViewModel
import ru.alexeystarchikov.moneywallet.reports.domain.ReportClassType
import ru.alexeystarchikov.moneywallet.reports.domain.ReportViewPresenter
import ru.alexeystarchikov.moneywallet.reports.models.ChartItem
import ru.alexeystarchikov.moneywallet.reports.models.IPercentageChange
import ru.alexeystarchikov.moneywallet.reports.models.ProfitAndLossChartItem
import ru.alexeystarchikov.moneywallet.util.DeviceConfiguration
import kotlin.uuid.Uuid

@Composable
fun ReportViewScreen(
    modifier: Modifier = Modifier,
    viewModel: ReportDetailsViewModel,
    onReportTransactionsClick: (Uuid) -> Unit
) {
    val availableViews by viewModel.availableViews.collectAsState()
    val reportType by viewModel.reportType.collectAsState(ReportClassType.None)
    val windowSizeClass = currentWindowAdaptiveInfoV2().windowSizeClass
    val showInsightBadges = remember(windowSizeClass) {
        when (DeviceConfiguration.fromWindowSizeClass(windowSizeClass)) {
            DeviceConfiguration.DESKTOP,
            DeviceConfiguration.TABLET_PORTRAIT,
            DeviceConfiguration.TABLET_LANDSCAPE -> true

            else -> false
        }
    }
    var reportViewPresenter by rememberSaveable(availableViews) {
        val viewPresenter = when {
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
                val openTransactions: ((ChartItem) -> Unit)? =
                    if (availableViews.transactionsView) {
                        { item ->
                            viewModel.setSelected(item)
                            onReportTransactionsClick(item.Id)
                        }
                    } else {
                        null
                    }

                if (showInsightBadges && reportType == ReportClassType.NetWorth && chartItems.isNotEmpty()) {
                    val latest = chartItems.last()
                    val best = chartItems.maxByOrNull { it.Value }
                    val worst = chartItems.minByOrNull { it.Value }
                    val change = (latest as? IPercentageChange)
                        ?.takeIf { it.amountChangeText.isNotEmpty() }

                    ReportInsightsRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        currentValue = latest.ValueText,
                        bestValue = best?.ValueText ?: "--",
                        worstValue = worst?.ValueText ?: "--",
                        rangeValue =
                            if (best != null && worst != null)
                                best.Value.subtract(worst.Value).abs()
                                    .formatWith(currentPlatform, reportCurrency, true)
                            else
                                "--",
                        changeValue =
                            if (change != null)
                                "${change.amountChangeText} (${change.percentageChangeText})"
                            else
                                "--",
                        isPositiveChange = change?.isPositive,
                        onCurrentClick = { openTransactions?.invoke(latest) },
                        onChangeClick = { openTransactions?.invoke(latest) },
                        onBestClick = best?.let { { openTransactions?.invoke(it) } },
                        onWorstClick = worst?.let { { openTransactions?.invoke(it) } }
                    )
                }

                if (showInsightBadges && reportType == ReportClassType.ProfitAndLoss && chartItems.isNotEmpty()) {
                    val items = chartItems.map { it as ProfitAndLossChartItem }
                    val latest = items.last()
                    val previous = items.getOrNull(items.lastIndex - 1)
                    val best = items.maxByOrNull { it.Value }
                    val worst = items.minByOrNull { it.Value }

                    var totalIncome = BigDecimal.zero()
                    var totalNet = BigDecimal.zero()
                    for (item in items) {
                        totalIncome += item.profit
                        totalNet += item.Value
                    }

                    val compareValue: String
                    val comparePositive: Boolean?
                    if (previous != null) {
                        val delta = latest.Value.subtract(previous.Value)
                        val sign =
                            when {
                                delta > BigDecimal.ZERO -> "+"
                                delta < BigDecimal.ZERO -> "-"
                                else -> ""
                            }
                        val deltaText = sign + delta.abs().formatWith(currentPlatform, reportCurrency, true)
                        val percentText =
                            if (previous.Value.isZero()) {
                                "--"
                            } else {
                                sign + delta.abs()
                                    .divide(previous.Value.abs(), BigDecimalTypeConverter.DECIMAL_MODE)
                                    .multiply(BigDecimal.fromInt(100))
                                    .toDouble()
                                    .format(1) + "%"
                            }
                        compareValue =
                            if (percentText == "--")
                                deltaText
                            else
                                "$deltaText ($percentText)"
                        comparePositive =
                            when {
                                delta > BigDecimal.ZERO -> true
                                delta < BigDecimal.ZERO -> false
                                else -> null
                            }
                    } else {
                        compareValue = "--"
                        comparePositive = null
                    }

                    ProfitAndLossInsightsRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        netValue = latest.ValueText,
                        incomeValue = latest.profitText,
                        expenseValue = latest.lossText,
                        compareValue = compareValue,
                        savingsRateValue =
                            if (totalIncome.isZero()) {
                                "--"
                            } else {
                                val rate = totalNet.divide(totalIncome, BigDecimalTypeConverter.DECIMAL_MODE)
                                    .multiply(BigDecimal.fromInt(100))
                                val sign = if (rate >= BigDecimal.ZERO) "+" else "-"
                                sign + rate.abs().toDouble().format(1) + "%"
                            },
                        bestValue = best?.ValueText ?: "--",
                        worstValue = worst?.ValueText ?: "--",
                        netPositive = latest.Value >= BigDecimal.ZERO,
                        comparePositive = comparePositive,
                        onNetClick = { openTransactions?.invoke(latest) },
                        onIncomeClick = { openTransactions?.invoke(latest) },
                        onExpenseClick = { openTransactions?.invoke(latest) },
                        onCompareClick = { openTransactions?.invoke(latest) },
                        onBestClick = best?.let { { openTransactions?.invoke(it) } },
                        onWorstClick = worst?.let { { openTransactions?.invoke(it) } }
                    )
                }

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
                    if (reportType == ReportClassType.AccountBalance) {
                        AccountBalanceLineChartView(
                            modifier = viewModifier,
                            frequency = frequency,
                            list = chartItems,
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
