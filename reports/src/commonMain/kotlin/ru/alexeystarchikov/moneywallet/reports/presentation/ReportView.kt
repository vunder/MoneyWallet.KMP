package ru.alexeystarchikov.moneywallet.reports.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Alignment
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

@Composable
private fun ProfitAndLossInsightsRow(
    modifier: Modifier,
    netValue: String,
    incomeValue: String,
    expenseValue: String,
    compareValue: String,
    savingsRateValue: String,
    bestValue: String,
    worstValue: String,
    netPositive: Boolean,
    comparePositive: Boolean?,
    onNetClick: (() -> Unit)? = null,
    onIncomeClick: (() -> Unit)? = null,
    onExpenseClick: (() -> Unit)? = null,
    onCompareClick: (() -> Unit)? = null,
    onBestClick: (() -> Unit)? = null,
    onWorstClick: (() -> Unit)? = null
) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        InsightTile(
            modifier = Modifier.width(136.dp),
            title = "Net",
            value = netValue,
            valueColor =
                if (netPositive)
                    ru.alexeystarchikov.moneywallet.presentation.ui.theme.AmountPositiveColor
                else
                    ru.alexeystarchikov.moneywallet.presentation.ui.theme.AmountNegativeColor,
            onClick = onNetClick
        )
        InsightTile(
            modifier = Modifier.width(136.dp),
            title = "Income",
            value = incomeValue,
            valueColor = ru.alexeystarchikov.moneywallet.presentation.ui.theme.AmountPositiveColor,
            onClick = onIncomeClick
        )
        InsightTile(
            modifier = Modifier.width(136.dp),
            title = "Expense",
            value = expenseValue,
            valueColor = ru.alexeystarchikov.moneywallet.presentation.ui.theme.AmountNegativeColor,
            onClick = onExpenseClick
        )
        InsightTile(
            modifier = Modifier.width(170.dp),
            title = "vs Prev",
            value = compareValue,
            valueColor =
                when (comparePositive) {
                    true -> ru.alexeystarchikov.moneywallet.presentation.ui.theme.AmountPositiveColor
                    false -> ru.alexeystarchikov.moneywallet.presentation.ui.theme.AmountNegativeColor
                    null -> MaterialTheme.colorScheme.onSurface
                },
            onClick = onCompareClick
        )
        InsightTile(
            modifier = Modifier.width(136.dp),
            title = "Savings",
            value = savingsRateValue
        )
        InsightTile(
            modifier = Modifier.width(136.dp),
            title = "Best",
            value = bestValue,
            onClick = onBestClick
        )
        InsightTile(
            modifier = Modifier.width(136.dp),
            title = "Worst",
            value = worstValue,
            onClick = onWorstClick
        )
    }
}

@Composable
private fun ReportInsightsRow(
    modifier: Modifier,
    currentValue: String,
    bestValue: String,
    worstValue: String,
    rangeValue: String,
    changeValue: String,
    isPositiveChange: Boolean?,
    onCurrentClick: (() -> Unit)? = null,
    onChangeClick: (() -> Unit)? = null,
    onBestClick: (() -> Unit)? = null,
    onWorstClick: (() -> Unit)? = null
) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        InsightTile(
            modifier = Modifier.width(136.dp),
            title = "Now",
            value = currentValue,
            onClick = onCurrentClick
        )
        InsightTile(
            modifier = Modifier.width(170.dp),
            title = "Change",
            value = changeValue,
            valueColor =
                when (isPositiveChange) {
                    true -> ru.alexeystarchikov.moneywallet.presentation.ui.theme.AmountPositiveColor
                    false -> ru.alexeystarchikov.moneywallet.presentation.ui.theme.AmountNegativeColor
                    null -> MaterialTheme.colorScheme.onSurface
                },
            onClick = onChangeClick
        )
        InsightTile(
            modifier = Modifier.width(136.dp),
            title = "Best",
            value = bestValue,
            onClick = onBestClick
        )
        InsightTile(
            modifier = Modifier.width(136.dp),
            title = "Worst",
            value = worstValue,
            onClick = onWorstClick
        )
        InsightTile(
            modifier = Modifier.width(136.dp),
            title = "Range",
            value = rangeValue
        )
    }
}

@Composable
private fun InsightTile(
    modifier: Modifier,
    title: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    onClick: (() -> Unit)? = null
) {
    Surface(
        modifier =
            if (onClick != null)
                modifier.clickable(onClick = onClick)
            else
                modifier,
        tonalElevation = 2.dp,
        shape = MaterialTheme.shapes.medium
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodySmall,
                    color = valueColor,
                    fontWeight = FontWeight.Medium
                )
            }
            if (onClick != null) {
                Text(
                    text = "›",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 6.dp)
                )
            }
        }
    }
}
