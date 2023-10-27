package ru.alexeystarchikov.moneywallet.Reports.views

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.ripple.rememberRipple
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.constraintlayout.compose.ConstraintLayout
import androidx.constraintlayout.compose.Dimension
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.combine
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.models.ChartItem
import ru.alexeystarchikov.moneywallet.Reports.models.ISecondaryValue
import ru.alexeystarchikov.moneywallet.models.Currency
import java.math.BigDecimal

class ReportViewListFragment : ReportViewFragmentBase() {

    @Composable
    override fun ComposableContent() {
        val combinedData by combine(viewModel.chartItems(), viewModel.reportCurrency())
        { p1, p2 -> Pair(p1, p2) }
            .collectAsStateWithLifecycle(
                initialValue = Pair(
                    persistentListOf(),
                    Currency.UNKNOWN
                )
            )
        val (chartItems, reportCurrency) = combinedData
        val totalValueText by viewModel.totalValueText().collectAsStateWithLifecycle()

        ReportListResults(chartItems, reportCurrency, totalValueText)
    }

    @Composable
    fun ReportListResults(
        chartItems: PersistentList<ChartItem>,
        reportCurrency: Currency,
        totalValueText: String
    ) {
        ConstraintLayout(
            modifier = Modifier.fillMaxSize()
        ) {
            val (list, total) = createRefs()

            // List
            LazyColumn(
                modifier = Modifier.constrainAs(list) {
                    width = Dimension.fillToConstraints
                    height = Dimension.fillToConstraints
                    top.linkTo(parent.top)
                    start.linkTo(parent.start)
                    end.linkTo(parent.end)
                    if (totalValueText.isNotBlank())
                        bottom.linkTo(total.top)
                    else
                        bottom.linkTo(parent.bottom)
                }
            ) {
                items(
                    count = chartItems.size,
                    key = { index -> chartItems[index].Id }
                ) { index ->
                    ChartItemRow(
                        item = chartItems[index],
                        amountFormatProvider = { reportCurrency.amountToText(it) }
                    ) {
                        viewModel.setChartItem(it)
                    }
                }
            }

            // Total
            if (totalValueText.isNotBlank())
                TotalValueRow(
                    modifier = Modifier
                        .constrainAs(total) {
                            start.linkTo(parent.start)
                            end.linkTo(parent.end)
                            bottom.linkTo(parent.bottom)
                        },
                    text = totalValueText
                )
        }
    }

    @Composable
    fun ChartItemRow(
        item: ChartItem,
        amountFormatProvider: (BigDecimal) -> String,
        onClick: (ChartItem) -> Unit
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    onClick = { onClick(item) },
                    interactionSource = remember { MutableInteractionSource() },
                    indication = rememberRipple(bounded = true)
                )
        ) {
            Text(
                modifier = Modifier.padding(8.dp),
                fontSize = 19.sp,
                color = MaterialTheme.colorScheme.onSurface,
                text = item.Title
            )

            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (item is ISecondaryValue) {
                    val value = (item as ISecondaryValue).secondaryValue
                    if (item.Value.compareTo(value) != 0) {
                        Text(
                            fontSize = 19.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            text = amountFormatProvider(value)
                        )
                    }
                }

                Text(
                    modifier = Modifier.padding(8.dp),
                    fontSize = 19.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
                    text = amountFormatProvider(item.Value)
                )
            }
        }
    }

    @Composable
    fun TotalValueRow(modifier: Modifier, text: String) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .padding(8.dp)
        ) {
            Text(
                text = stringResource(id = R.string.report_view_total_value_title),
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 19.sp
            )
            Text(
                modifier = Modifier
                    .fillMaxWidth(),
                text = text,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 19.sp,
                textAlign = TextAlign.End
            )
        }
    }
}
