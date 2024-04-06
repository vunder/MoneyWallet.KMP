package ru.alexeystarchikov.moneywallet.Reports.presentation

import android.util.Log
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.paging.compose.LazyPagingItems
import ru.alexeystarchikov.moneywallet.domain.TransactionUiModel
import ru.alexeystarchikov.moneywallet.presentation.ui.TransactionListItem
import java.util.UUID

@Composable
fun ReportTransactionsScreen(
    transactions: LazyPagingItems<TransactionUiModel.DataUiModel>,
    onClick: (UUID) -> Unit
) {
    Log.d("report", "ReportTransactionsScreen ${transactions.itemCount}")

    LazyColumn(modifier = Modifier.padding(horizontal = 8.dp)) {
        items(
            count = transactions.itemCount,
            key = { transactions[it]?.id ?: UUID.randomUUID() }
        ) { index ->
            val transaction = transactions[index]!!
            TransactionListItem(
                item = transaction,
                onClick = { onClick(transaction.id) }
            )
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
