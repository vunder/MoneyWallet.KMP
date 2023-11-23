package ru.alexeystarchikov.moneywallet.Reports.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.ripple.rememberRipple
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.constraintlayout.compose.ConstraintLayout
import androidx.constraintlayout.compose.Dimension
import kotlinx.collections.immutable.PersistentList
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.models.ChartItem
import ru.alexeystarchikov.moneywallet.Reports.models.ISecondaryValue
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import java.math.BigDecimal

@Composable
fun ReportListView(
    modifier: Modifier,
    list: PersistentList<ChartItem>,
    reportCurrency: Currency,
    totalValueText: String,
    onItemClick: (ChartItem) -> Unit
) {
    Column(modifier = modifier) {
        // List
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            items(
                count = list.size,
                key = { index -> list[index].Id }
            ) { index ->
                ChartItemRow(
                    item = list[index],
                    amountFormatProvider = { reportCurrency.amountToText(it) },
                    onClick = onItemClick
                )
            }
        }

        // Total
        if (totalValueText.isNotBlank() && list.isNotEmpty())
            TotalValueRow(
                modifier = Modifier
                    .fillMaxWidth(),
                text = totalValueText
            )
    }
}

@Composable
private fun ChartItemRow(
    item: ChartItem,
    amountFormatProvider: (BigDecimal) -> String,
    onClick: (ChartItem) -> Unit
) {
    ConstraintLayout(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                onClick = { onClick(item) },
                interactionSource = remember { MutableInteractionSource() },
                indication = rememberRipple(bounded = true)
            )
            .padding(8.dp)
    ) {
        val (nameText, value2Text, valueText) = createRefs()

        Text(
            modifier = Modifier
                .constrainAs(nameText) {
                    width = Dimension.fillToConstraints
                    start.linkTo(parent.start)
                    top.linkTo(parent.top)
                    if (item is ISecondaryValue)
                        end.linkTo(value2Text.start)
                    else
                        end.linkTo(valueText.start)
                },
            fontSize = 19.sp,
            color = MaterialTheme.colorScheme.onSurface,
            text = item.Title,
            textAlign = TextAlign.Start,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            softWrap = false
        )
        if (item is ISecondaryValue) {
            val value = (item as ISecondaryValue).secondaryValue
            if (item.Value.compareTo(value) != 0) {
                Text(
                    modifier = Modifier
                        .padding(start = 8.dp)
                        .constrainAs(value2Text) {
                            top.linkTo(valueText.top)
                            bottom.linkTo(nameText.bottom)
                        },
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    text = amountFormatProvider(value)
                )
            }
        }

        Text(
            modifier = Modifier
                .padding(start = 8.dp)
                .constrainAs(valueText) {
                    end.linkTo(parent.end)
                    bottom.linkTo(nameText.bottom)
                },
            fontSize = 18.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
            text = amountFormatProvider(item.Value)
        )
    }
}

@Composable
private fun TotalValueRow(modifier: Modifier, text: String) {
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

@Preview
@Composable
fun PreviewChartItemRow() {
    AppTheme {
        Surface {
            ChartItemRow(
                item = ChartItem(
                    Title = "SomeTitle: AndOtherLongLongText",
                    Value = BigDecimal.valueOf(1234835.22)
                ),
                amountFormatProvider = { "$$it" },
                onClick = {}
            )
        }
    }
}
