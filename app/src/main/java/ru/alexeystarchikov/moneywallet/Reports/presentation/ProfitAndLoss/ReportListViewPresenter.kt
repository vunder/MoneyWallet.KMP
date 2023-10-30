package ru.alexeystarchikov.moneywallet.Reports.presentation.ProfitAndLoss

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.PersistentList
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.domain.CustomListViewReportPresenter
import ru.alexeystarchikov.moneywallet.Reports.models.ChartItem
import ru.alexeystarchikov.moneywallet.Reports.models.ProfitAndLossChartItem
import ru.alexeystarchikov.moneywallet.Reports.models.ReportFrequency
import ru.alexeystarchikov.moneywallet.models.Currency

class ReportListViewPresenter : CustomListViewReportPresenter {
    @Composable
    override fun Render(
        modifier: Modifier,
        title: String,
        frequency: ReportFrequency,
        list: PersistentList<ChartItem>,
        reportCurrency: Currency,
        onItemClick: (ChartItem) -> Unit
    ) {
        val column1Weight = .28f
        val column2Weight = .25f
        val column3Weight = .25f
        val column4Weight = .25f
        val chartItems = remember(list) { list.map { it as ProfitAndLossChartItem } }

        LazyColumn(
            modifier = modifier,
        ) {
            item {
                Row(modifier = Modifier.fillMaxWidth()) {
                    HeaderCell(
                        weight = column1Weight,
                        header = stringResource(R.string.report_settings_dates)
                    )
                    HeaderCell(
                        weight = column2Weight,
                        header = stringResource(R.string.review_incomes)
                    )
                    HeaderCell(
                        weight = column3Weight,
                        header = stringResource(R.string.review_expenses)
                    )
                    HeaderCell(
                        weight = column4Weight,
                        header = stringResource(R.string.report_profit_and_loss_difference)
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
                        weight = column1Weight,
                        text = item.Title
                    )
                    DataCell(
                        weight = column2Weight,
                        text = item.profitText
                    )
                    DataCell(
                        weight = column3Weight,
                        text = item.lossText
                    )
                    DataCell(
                        weight = column4Weight,
                        text = item.ValueText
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
                        weight = column1Weight,
                        header = stringResource(R.string.total)
                    )
                    HeaderCell(
                        weight = column2Weight,
                        header = reportCurrency.amountToText(chartItems.sumOf { it.profit })
                    )
                    HeaderCell(
                        weight = column3Weight,
                        header = reportCurrency.amountToText(chartItems.sumOf { it.loss })
                    )
                    HeaderCell(
                        weight = column4Weight,
                        header = reportCurrency.amountToText(chartItems.sumOf { it.Value })
                    )
                }
            }
        }
    }

    @Composable
    private fun RowScope.HeaderCell(
        weight: Float,
        header: String
    ) {
        Text(
            modifier = Modifier.weight(weight),
            text = header,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1
        )
    }

    @Composable
    private fun RowScope.DataCell(
        weight: Float,
        text: String
    ) {
        Text(
            modifier = Modifier.weight(weight),
            text = text,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}
