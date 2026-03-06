package ru.alexeystarchikov.moneywallet.reports.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.report_profit_and_loss_difference
import moneywallet.composeapp.generated.resources.report_settings_dates
import moneywallet.composeapp.generated.resources.review_expenses
import moneywallet.composeapp.generated.resources.review_incomes
import moneywallet.composeapp.generated.resources.total
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.extensions.sumBigDecimal
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.reports.models.ChartItem
import ru.alexeystarchikov.moneywallet.reports.models.ProfitAndLossChartItem
import ru.alexeystarchikov.moneywallet.toImmutableList
import kotlin.math.max

@Composable
fun ProfitAndLossTableView(
    modifier: Modifier,
    list: ImmutableList<ChartItem>,
    amount2Text: (BigDecimal) -> String,
    onItemClick: (ChartItem) -> Unit
) {
    val chartItems = remember(list) { list.map { it as ProfitAndLossChartItem }.toImmutableList() }

    ReportTable(
        chartItems,
        decimalFormatter = amount2Text,
        onItemClick = onItemClick,
        modifier = modifier.padding(vertical = 8.dp, horizontal = 4.dp)
    )
}

@Composable
private fun ReportTable(
    chartItems: ImmutableList<ProfitAndLossChartItem>,
    decimalFormatter: (BigDecimal) -> String,
    onItemClick: (ChartItem) -> Unit,
    modifier: Modifier = Modifier
) {
    var col1Width by remember { mutableFloatStateOf(0f) }
    var col2Width by remember { mutableFloatStateOf(0f) }
    var col3Width by remember { mutableFloatStateOf(0f) }
    var col4Width by remember { mutableFloatStateOf(0f) }

    LazyColumn(
        modifier = modifier.horizontalScroll(rememberScrollState()),
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth()) {
                HeaderCell(
                    width = col1Width,
                    header = stringResource(Res.string.report_settings_dates),
                    onWidthMeasure = { col1Width = max(col1Width, it) }
                )
                HeaderCell(
                    width = col2Width,
                    header = stringResource(Res.string.review_incomes),
                    onWidthMeasure = { col2Width = max(col2Width, it) }
                )
                HeaderCell(
                    width = col3Width,
                    header = stringResource(Res.string.review_expenses),
                    onWidthMeasure = { col3Width = max(col3Width, it) }
                )
                HeaderCell(
                    width = col4Width,
                    header = stringResource(Res.string.report_profit_and_loss_difference),
                    onWidthMeasure = { col4Width = max(col4Width, it) }
                )
            }
        }
        items(chartItems, key = { it.Id }) { item ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp)
                    .clickable { onItemClick(item) }
            ) {
                DataCell(
                    width = col1Width,
                    text = item.Title,
                    onWidthMeasure = { col1Width = max(col1Width, it) }
                )
                DataCell(
                    width = col2Width,
                    text = item.profitText,
                    onWidthMeasure = { col2Width = max(col2Width, it) }
                )
                DataCell(
                    width = col3Width,
                    text = item.lossText,
                    onWidthMeasure = { col3Width = max(col3Width, it) }
                )
                DataCell(
                    width = col4Width,
                    text = item.ValueText,
                    onWidthMeasure = { col4Width = max(col4Width, it) }
                )
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
            ) {
                HeaderCell(
                    width = col1Width,
                    header = stringResource(Res.string.total),
                    onWidthMeasure = { col1Width = max(col1Width, it) }
                )
                HeaderCell(
                    width = col2Width,
                    header = decimalFormatter(chartItems.sumBigDecimal { it.profit }),
                    onWidthMeasure = { col2Width = max(col2Width, it) }
                )
                HeaderCell(
                    width = col3Width,
                    header = decimalFormatter(chartItems.sumBigDecimal { it.loss }),
                    onWidthMeasure = { col3Width = max(col3Width, it) }
                )
                HeaderCell(
                    width = col4Width,
                    header = decimalFormatter(chartItems.sumBigDecimal { it.Value }),
                    onWidthMeasure = { col4Width = max(col4Width, it) }
                )
            }
        }
    }
}

@Composable
private fun HeaderCell(
    width: Float,
    header: String,
    onWidthMeasure: (Float) -> Unit
) {
    val density = LocalDensity.current

    Text(
        modifier = Modifier
            .padding(horizontal = 8.dp)
            .widthIn(
                min = if (width > 0) Dp(width) else Dp.Unspecified,
                max = if (width > 0) Dp(width + 16) else Dp.Unspecified
            ),
        text = header,
        style = MaterialTheme.typography.titleMedium.copy(color = MaterialTheme.colorScheme.onSurface),
        maxLines = 1,
        softWrap = false,
        onTextLayout = { with(density) { onWidthMeasure(it.size.width.toDp().value) } }
    )
}

@Composable
private fun DataCell(
    width: Float,
    text: String,
    onWidthMeasure: (Float) -> Unit
) {
    val density = LocalDensity.current

    Text(
        modifier = Modifier
            .padding(horizontal = 8.dp)
            .widthIn(
                min = if (width > 0) Dp(width) else Dp.Unspecified,
                max = if (width > 0) Dp(width + 16) else Dp.Unspecified
            ),
        text = text,
        style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
        maxLines = 1,
        softWrap = false,
        onTextLayout = { with(density) { onWidthMeasure(it.size.width.toDp().value) } }
    )
}

@Preview
@Composable
private fun PreviewReportTable() {
    val currency = Currency(suffix = "Kč")
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        ReportTable(
            chartItems = persistentListOf(
                ProfitAndLossChartItem(
                    title = "dec 22",
                    date = currentLocalDateTime(),
                    profit = BigDecimal.ZERO,
                    loss = BigDecimal.ZERO,
                    value = BigDecimal.ZERO,
                    profitText = currency.amountToText(BigDecimal.fromDouble(1150911.31)),
                    lossText = currency.amountToText(BigDecimal.fromDouble(-1143253.85)),
                    valueText = currency.amountToText(BigDecimal.fromDouble(71657.46)),
                ),
                ProfitAndLossChartItem(
                    title = "2",
                    date = currentLocalDateTime(),
                    profit = BigDecimal.ZERO,
                    loss = BigDecimal.ZERO,
                    value = BigDecimal.ZERO,
                    profitText = currency.amountToText(BigDecimal.fromDouble(164876.35)),
                    lossText = currency.amountToText(BigDecimal.fromDouble(-100861.42)),
                    valueText = currency.amountToText(BigDecimal.fromDouble(64014.93))
                ),
                ProfitAndLossChartItem(
                    "aug 23",
                    date = currentLocalDateTime(),
                    profit = BigDecimal.ZERO,
                    loss = BigDecimal.ZERO,
                    value = BigDecimal.ZERO,
                    profitText = currency.amountToText(BigDecimal.fromDouble(187708.06)),
                    lossText = currency.amountToText(BigDecimal.fromDouble(-432513.02)),
                    valueText = currency.amountToText(BigDecimal.fromDouble(-244804.96))
                ),
                ProfitAndLossChartItem(
                    "jul 23",
                    date = currentLocalDateTime(),
                    profit = BigDecimal.ZERO,
                    loss = BigDecimal.ZERO,
                    value = BigDecimal.ZERO,
                    profitText = currency.amountToText(BigDecimal.fromDouble(305728.2)),
                    lossText = currency.amountToText(BigDecimal.fromDouble(-130579.73)),
                    valueText = currency.amountToText(BigDecimal.fromDouble(175148.47))
                ),
                ProfitAndLossChartItem(
                    "4",
                    date = currentLocalDateTime(),
                    profit = BigDecimal.ZERO,
                    loss = BigDecimal.ZERO,
                    value = BigDecimal.ZERO,
                    profitText = currency.amountToText(BigDecimal.fromDouble(1142212851646.52)),
                    lossText = currency.amountToText(BigDecimal.fromDouble(-2970488.54)),
                    valueText = currency.amountToText(BigDecimal.fromDouble(2808842.02)),
                )
            ),
            decimalFormatter = { currency.amountToText(it) },
            onItemClick = {},
            modifier = Modifier.fillMaxWidth()
        )
    }
}
