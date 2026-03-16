package ru.alexeystarchikov.moneywallet.reports.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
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
import moneywallet.composeapp.generated.resources.report_settings_dates
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.extensions.zero
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.reports.models.ChartItem
import ru.alexeystarchikov.moneywallet.reports.models.DynamicsInCategoryChartItem
import ru.alexeystarchikov.moneywallet.reports.models.DynamicsInCategoryItem
import ru.alexeystarchikov.moneywallet.toImmutableList
import kotlin.math.max
import kotlin.uuid.Uuid

@Composable
fun DynamicsInCategoriesTableView(
    modifier: Modifier,
    list: ImmutableList<ChartItem>,
    onItemClick: (ChartItem) -> Unit = {}
) {
    val chartItems =
        remember(list) { list.map { it as DynamicsInCategoryChartItem }.toImmutableList() }

    ReportTable(
        chartItems = chartItems,
        onItemClick = onItemClick,
        modifier = modifier.padding(vertical = 8.dp, horizontal = 4.dp)
    )
}

@Composable
private fun ReportTable(
    chartItems: ImmutableList<DynamicsInCategoryChartItem>,
    onItemClick: (ChartItem) -> Unit,
    modifier: Modifier = Modifier
) {
    var dateColumnWidth by remember { mutableFloatStateOf(0f) }
    val categoryColumnWidth = chartItems.map { remember { mutableFloatStateOf(0f) } }

    LazyColumn(
        modifier = modifier.horizontalScroll(rememberScrollState()),
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth()) {
                HeaderCell(
                    width = dateColumnWidth,
                    header = stringResource(Res.string.report_settings_dates),
                    onWidthMeasure = { dateColumnWidth = max(dateColumnWidth, it) }
                )
                chartItems.forEachIndexed { index, chartItem ->
                    HeaderCell(
                        width = categoryColumnWidth[index].value,
                        header = chartItem.Title,
                        onWidthMeasure = {
                            categoryColumnWidth[index].value =
                                max(categoryColumnWidth[index].value, it)
                        }
                    )
                }
            }
        }
        items(
            count = chartItems.firstOrNull()?.months?.size ?: 0,
            key = { chartItems[0].months[it].Date }
        ) { monthIndex ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp)
            ) {
                DataCell(
                    width = dateColumnWidth,
                    text = chartItems[0].months[monthIndex].Title,
                    onWidthMeasure = { dateColumnWidth = max(dateColumnWidth, it) }
                )
                chartItems.forEachIndexed { itemIndex, chartItem ->
                    DataCell(
                        width = categoryColumnWidth[itemIndex].value,
                        text = chartItem.months[monthIndex].ValueText,
                        onWidthMeasure = {
                            categoryColumnWidth[itemIndex].value =
                                max(categoryColumnWidth[itemIndex].value, it)
                        },
                        onClick = { onItemClick(chartItem.months[monthIndex]) }
                    )
                }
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
    onWidthMeasure: (Float) -> Unit,
    onClick: () -> Unit = {}
) {
    val density = LocalDensity.current

    Text(
        modifier = Modifier
            .padding(horizontal = 8.dp)
            .widthIn(
                min = if (width > 0) Dp(width) else Dp.Unspecified,
                max = if (width > 0) Dp(width + 16) else Dp.Unspecified
            )
            .clickable { onClick() },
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
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        ReportTable(
            chartItems = persistentListOf(
                DynamicsInCategoryChartItem(
                    id = Uuid.new(),
                    title = "Food"
                ).apply {
                    months.add(
                        DynamicsInCategoryItem(
                            date = currentLocalDateTime(),
                            title = "nov 22",
                            value = BigDecimal.zero(),
                            valueText = "-$900.11",
                            percentageChangeText = "",
                            amountChangeText = "",
                            isPositive = false,
                            id = Uuid.new()
                        )
                    )
                    months.add(
                        DynamicsInCategoryItem(
                            date = currentLocalDateTime(),
                            title = "dec 22",
                            value = BigDecimal.zero(),
                            valueText = "-$10911.31",
                            percentageChangeText = "",
                            amountChangeText = "",
                            isPositive = false,
                            id = Uuid.new()
                        )
                    )
                },
                DynamicsInCategoryChartItem(
                    id = Uuid.new(),
                    title = "Bills"
                ).apply {
                    months.add(
                        DynamicsInCategoryItem(
                            date = currentLocalDateTime(),
                            title = "nov 22",
                            value = BigDecimal.zero(),
                            valueText = "-$781.2",
                            percentageChangeText = "",
                            amountChangeText = "",
                            isPositive = false,
                            id = Uuid.new()
                        )
                    )
                    months.add(
                        DynamicsInCategoryItem(
                            date = currentLocalDateTime(),
                            title = "dec 22",
                            value = BigDecimal.zero(),
                            valueText = "-$678",
                            percentageChangeText = "",
                            amountChangeText = "",
                            isPositive = false,
                            id = Uuid.new()
                        )
                    )
                },
            ),
            onItemClick = {},
            modifier = Modifier.fillMaxWidth()
        )
    }
}
