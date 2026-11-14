package ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation.details

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.itemContentType
import androidx.paging.compose.itemKey
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.budget_details_left
import moneywallet.composeapp.generated.resources.budget_details_not_earned
import moneywallet.composeapp.generated.resources.budget_details_over_earned
import moneywallet.composeapp.generated.resources.budget_details_spend_overdraft
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.domain.TransactionUiModel
import ru.alexeystarchikov.moneywallet.main_screen.budgets.domain.AmountLeft
import ru.alexeystarchikov.moneywallet.main_screen.budgets.domain.BudgetInfoModel
import ru.alexeystarchikov.moneywallet.main_screen.budgets.domain.StatisticsModel
import ru.alexeystarchikov.moneywallet.presentation.TransactionListItem
import ru.alexeystarchikov.moneywallet.presentation.TransactionsGroupDayHeader
import kotlin.uuid.Uuid

@Composable
fun BudgetDetailsContent(
    modifier: Modifier = Modifier,
    info: State<BudgetInfoModel>,
    onPrevPeriod: () -> Unit,
    canGoForward: State<Boolean>,
    onNextPeriod: () -> Unit,
    statistics: ImmutableList<StatisticsModel>,
    periodsInfo: Pair<AmountLeft, String>?,
    transactions: LazyPagingItems<TransactionUiModel>,
    onTransactionClick: (Uuid) -> Unit
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        item {
            BudgetInfo(
                info = info,
                onPrevPeriod = onPrevPeriod,
                canGoForward = canGoForward,
                onNextPeriod = onNextPeriod
            )
        }

        item {
            Spacer(modifier = Modifier.padding(top = 8.dp))
        }
        items(items = statistics, contentType = { "statistics" }) { BudgetStatisticsRow(it) }

        periodsInfo?.let {
            if (it.first != AmountLeft.Unknown && it.second.isNotBlank()) {
                item {
                    NameValueRow(
                        name = when (it.first) {
                            AmountLeft.SpendOverdraft -> stringResource(Res.string.budget_details_spend_overdraft)
                            AmountLeft.Left -> stringResource(Res.string.budget_details_left)
                            AmountLeft.OverEarned -> stringResource(Res.string.budget_details_over_earned)
                            AmountLeft.NotEarned -> stringResource(Res.string.budget_details_not_earned)
                            else -> ""
                        },
                        value = it.second
                    )
                }
            }
        }

        if (transactions.itemCount > 0)
            item {
                Spacer(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                )
            }

        items(
            count = transactions.itemCount,
            key = transactions.itemKey {
                when (it) {
                    is TransactionUiModel.SeparatorUiModel -> "separator_${it.text}"
                    is TransactionUiModel.DataUiModel -> it.id.toString()
                }
            },
            contentType = transactions.itemContentType {
                when (it) {
                    is TransactionUiModel.SeparatorUiModel -> 0
                    is TransactionUiModel.DataUiModel -> 1
                }
            }
        ) { index ->
            when (val item = transactions[index]) {
                is TransactionUiModel.SeparatorUiModel ->
                    TransactionsGroupDayHeader(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem(),
                        text = item.text
                    )

                is TransactionUiModel.DataUiModel ->
                    TransactionListItem(
                        item = item,
                        onClick = { onTransactionClick(item.id) },
                        modifier = Modifier
                            .animateItem()
                    )

                else ->
                    Text(
                        modifier = Modifier.animateItem(),
                        text = "TRANSACTION PLACEHOLDER"
                    )
            }
        }
    }
}
