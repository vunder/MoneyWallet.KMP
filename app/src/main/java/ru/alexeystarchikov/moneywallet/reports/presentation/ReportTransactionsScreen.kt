package ru.alexeystarchikov.moneywallet.reports.presentation

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.paging.compose.LazyPagingItems
import ru.alexeystarchikov.moneywallet.domain.TransactionUiModel
import ru.alexeystarchikov.moneywallet.presentation.ui.TransactionListItem
import ru.alexeystarchikov.moneywallet.presentation.ui.TransactionsGroupDayHeader
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
@Composable
fun ReportTransactionsScreen(
    modifier: Modifier = Modifier,
    transactions: LazyPagingItems<TransactionUiModel>,
    onClick: (Uuid) -> Unit
) {
    LazyColumn(modifier = modifier.padding(horizontal = 8.dp)) {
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
                            .animateItem(),
                        text = item.text
                    )

                is TransactionUiModel.DataUiModel ->
                    TransactionListItem(
                        item = item,
                        onClick = { onClick(item.id) },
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

        // transactions.loadState.refresh - FIRST LOAD
        // transactions.loadState.append - Pagination
//            if (transactions.loadState.refresh is LoadState.Loading) {
//                item {
//                    Column(
//                        modifier = Modifier
//                            .fillMaxWidth(),
//                        horizontalAlignment = Alignment.CenterHorizontally,
//                        verticalArrangement = Arrangement.Center,
//                    ) {
//                        Text(
//                            modifier = Modifier
//                                .padding(8.dp),
//                            text = "Refresh Loading"
//                        )
//
//                        CircularProgressIndicator(color = Color.Black)
//                    }
//                }
//            }
    }
}
