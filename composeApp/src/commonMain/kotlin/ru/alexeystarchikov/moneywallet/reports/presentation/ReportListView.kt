package ru.alexeystarchikov.moneywallet.reports.presentation

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.datetime.LocalDateTime
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.report_view_list_exclude
import moneywallet.composeapp.generated.resources.report_view_total_value_title
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.presentation.ContextMenuText
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.reports.models.AccountItem
import ru.alexeystarchikov.moneywallet.reports.models.ChartItem
import ru.alexeystarchikov.moneywallet.reports.models.IExcludableChartItem
import ru.alexeystarchikov.moneywallet.reports.models.IPercentageChange
import ru.alexeystarchikov.moneywallet.reports.models.ISecondaryValue
import ru.alexeystarchikov.moneywallet.reports.models.ProjectChartItem
import kotlin.uuid.Uuid

@Composable
fun ReportListView(
    modifier: Modifier,
    list: ImmutableList<ChartItem>,
    totalValueText: String,
    onItemClick: (ChartItem) -> Unit,
    onExcludeItem: (IExcludableChartItem) -> Unit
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
                var selectedChartItem by remember {
                    mutableStateOf<IExcludableChartItem?>(
                        null
                    )
                }
                Box(Modifier.animateItem()) {
                    DropdownMenu(
                        expanded = selectedChartItem != null,
                        onDismissRequest = { selectedChartItem = null }
                    ) {
                        DropdownMenuItem(
                            text = { ContextMenuText(stringResource(Res.string.report_view_list_exclude)) },
                            onClick = {
                                onExcludeItem(selectedChartItem!!)
                                selectedChartItem = null
                            }
                        )
                    }

                    ChartItemRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .combinedClickable(
                                onClick = { onItemClick(list[index]) },
                                onLongClick = {
                                    val item = list[index]
                                    if (item is IExcludableChartItem)
                                        selectedChartItem = item
                                }
                            )
                            .padding(8.dp),
                        item = list[index]
                    )
                }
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
    modifier: Modifier = Modifier,
    item: ChartItem
) {
    Column(
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom
        ) {
            Text(
                modifier = Modifier.weight(1f),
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
                        modifier = Modifier.padding(horizontal = 4.dp),
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        text = (item as ISecondaryValue).secondaryValueText
                    )
                }
            }

            Text(
                modifier = Modifier.padding(start = 4.dp),
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
                text = item.ValueText
            )
        }
        if (item is IPercentageChange && item.amountChangeText.isNotEmpty()) {
            Text(
                modifier = Modifier.fillMaxWidth().offset(y = (-6).dp),
                fontSize = 13.sp,
                color =
                    if (item.isPositive)
                        ru.alexeystarchikov.moneywallet.presentation.ui.theme.AmountPositiveColor
                    else
                        ru.alexeystarchikov.moneywallet.presentation.ui.theme.AmountNegativeColor,
                text = "${item.amountChangeText} (${item.percentageChangeText})",
                textAlign = TextAlign.End,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false
            )
        }
    }
}

@Composable
private fun TotalValueRow(modifier: Modifier, text: String) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(8.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        Text(
            modifier = Modifier.weight(1f),
            text = stringResource(Res.string.report_view_total_value_title),
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 19.sp
        )
        Text(
            text = text,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 18.sp,
            textAlign = TextAlign.End
        )
    }
}

@Preview
@Composable
fun PreviewChartItemRowLongText() {
    AppTheme {
        Surface {
            ChartItemRow(
                item = ChartItem(
                    Title = "SomeTitle: AndOtherLongLongText",
                    ValueText = "$1234835.22"
                )
            )
        }
    }
}

@Preview
@Composable
fun PreviewChartItemRowShortText() {
    AppTheme {
        Surface {
            ChartItemRow(
                item = ChartItem(
                    Title = "Some title",
                    ValueText = "$12335.22"
                )
            )
        }
    }
}

@Preview
@Composable
fun PreviewChartItemRowTwoValues() {
    AppTheme {
        Surface {
            ChartItemRow(
                item = ProjectChartItem(
                    Uuid.new(),
                    "Some title",
                    BigDecimal.fromDouble(12335.22)
                ).apply {
                    valueWithChildren = BigDecimal.fromDouble(564.12)
                    ValueText = "$12335.22"
                    valueWithChildrenText = "$564.12"
                }
            )
        }
    }
}

@Preview
@Composable
fun PreviewChartItemPositiveChange() {
    AppTheme {
        Surface {
            ChartItemRow(
                item = AccountItem(
                    LocalDateTime(2025, 1, 1, 1, 1),
                    "Savings account",
                    BigDecimal.fromDouble(101.1),
                    "$101.1",
                    "+0.75%",
                    "+$9.75",
                    true
                )
            )
        }
    }
}

@Preview()
@Composable
fun PreviewChartItemNegativeChange() {
    AppTheme {
        Surface {
            ChartItemRow(
                item = AccountItem(
                    LocalDateTime(2025, 1, 1, 1, 1),
                    "Savings account",
                    BigDecimal.fromDouble(101.1),
                    "$101.1",
                    "+0.75%",
                    "+$9.75",
                    false
                )
            )
        }
    }
}

@Preview
@Composable
fun PreviewTotalValueRow() {
    AppTheme {
        Surface {
            TotalValueRow(
                modifier = Modifier,
                text = "$1,234,567.89"
            )
        }
    }
}
