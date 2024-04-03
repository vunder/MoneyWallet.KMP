package ru.alexeystarchikov.moneywallet.transactions.presentation

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.paging.compose.LazyPagingItems
import ru.alexeystarchikov.moneywallet.domain.TransactionUiModel
import ru.alexeystarchikov.moneywallet.presentation.ui.TransactionListItem
import java.util.UUID

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TransactionsListContent(
    transactions: LazyPagingItems<TransactionUiModel>,
    selectedItems: List<UUID>,
    onItemClick: (UUID) -> Unit,
    onItemLongClick: (UUID) -> Unit,
    modifier: Modifier
) {
    LazyColumn(modifier = modifier) {
        items(
            count = transactions.itemCount,
            key = { transactions[it]?.id ?: UUID.randomUUID() }
        ) { index ->
            val transaction = transactions[index]!!
            TransactionListItem(
                item = transaction,
                onClick = { onItemClick(transaction.id) },
                onLongClick = { onItemLongClick(transaction.id) },
                modifier = Modifier
                    .animateItemPlacement()
                    .padding(horizontal = 10.dp),
                isSelected = selectedItems.contains(transaction.id)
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
