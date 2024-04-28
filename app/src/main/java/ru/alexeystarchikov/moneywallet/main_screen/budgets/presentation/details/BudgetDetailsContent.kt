package ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation.details

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.paging.compose.LazyPagingItems
import kotlinx.collections.immutable.ImmutableList
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.TransactionActivity
import ru.alexeystarchikov.moneywallet.domain.TransactionUiModel
import ru.alexeystarchikov.moneywallet.main_screen.budgets.domain.AmountLeft
import ru.alexeystarchikov.moneywallet.main_screen.budgets.domain.BudgetInfoModel
import ru.alexeystarchikov.moneywallet.main_screen.budgets.domain.StatisticsModel
import ru.alexeystarchikov.moneywallet.presentation.ui.TransactionListItem
import ru.alexeystarchikov.moneywallet.presentation.ui.TransactionsGroupDayHeader
import java.util.UUID

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BudgetDetailsContent(
    modifier: Modifier = Modifier,
    info: BudgetInfoModel?,
    statistics: ImmutableList<StatisticsModel>,
    periodsInfo: Pair<AmountLeft, String>?,
    transactions: LazyPagingItems<TransactionUiModel>,
    onTransactionClick: (UUID) -> Unit
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        info?.let {
            item {
                BudgetInfo(info = it)
            }
        }

        item {
            Spacer(modifier = Modifier.padding(top = 8.dp))
        }
        items(items = statistics) { BudgetStatisticsRow(it) }

        periodsInfo?.let {
            if (it.first != AmountLeft.Unknown && it.second.isNotBlank()) {
                item {
                    NameValueRow(
                        name = when (it.first) {
                            AmountLeft.SpendOverdraft -> stringResource(R.string.budget_details_spend_overdraft)
                            AmountLeft.Left -> stringResource(R.string.budget_details_left)
                            AmountLeft.OverEarned -> stringResource(R.string.budget_details_over_earned)
                            AmountLeft.NotEarned -> stringResource(R.string.budget_details_not_earned)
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
//                if (transactions.isNotEmpty()) {
//                    item {
//                        Text(text = stringResource(id = R.string.prefs_transactions))
//                    }
//                }
        items(
            count = transactions.itemCount,
            key = {
                when (val item = transactions[it]) {
                    is TransactionUiModel.SeparatorUiModel -> item.text
                    is TransactionUiModel.DataUiModel -> item.id
                    else -> it
                }
            },
            contentType = {
                when (transactions[it]) {
                    is TransactionUiModel.SeparatorUiModel -> 0
                    is TransactionUiModel.DataUiModel -> 1
                    else -> 2
                }
            }
        ) { index ->
            when (val item = transactions[index]) {
                is TransactionUiModel.SeparatorUiModel ->
                    TransactionsGroupDayHeader(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItemPlacement(),
                        text = item.text
                    )

                is TransactionUiModel.DataUiModel ->
                    TransactionListItem(
                        item = item,
                        onClick = { onTransactionClick(item.id) },
                        modifier = Modifier
                            .animateItemPlacement()
                    )

                else ->
                    Text(
                        modifier = Modifier.animateItemPlacement(),
                        text = "TRANSACTION PLACEHOLDER"
                    )
            }
        }
//                items(
//                    count = transactions.itemCount,
//                    key = { transactions[it]?.id ?: UUID.randomUUID() }
//                ) { index ->
//                    transactions[index]?.let { item ->
//                        TransactionListItem(
//                            item = item,
//                            onClick = {
//                                startActivity(
//                                    TransactionActivity.newIntent(
//                                        this@BudgetDetailsActivity,
//                                        item.id
//                                    )
//                                )
//                            }
//                        )
//                    }
//                }
    }
}
