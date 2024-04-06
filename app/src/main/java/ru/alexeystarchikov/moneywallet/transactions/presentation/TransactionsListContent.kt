package ru.alexeystarchikov.moneywallet.transactions.presentation

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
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
        for (index in 0..<transactions.itemCount) {
            when (val item = transactions[index]) {
                is TransactionUiModel.SeparatorUiModel ->
                    stickyHeader(key = item.text, contentType = 0) {
                        Text(
                            modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).animateItemPlacement(),
                            text = "== ${item.text}  ==",
                            textAlign = TextAlign.Center
                        )
                    }
                is TransactionUiModel.DataUiModel ->
                    item(key = item.id, contentType = 1) {
                        TransactionListItem(
                            item = item,
                            onClick = { onItemClick(item.id) },
                            onLongClick = { onItemLongClick(item.id) },
                            modifier = Modifier
                                .animateItemPlacement()
                                .padding(horizontal = 10.dp),
                            isSelected = selectedItems.contains(item.id)
                        )
                    }
                else ->
                    item(key = index, contentType = 2) {
                        Text(
                            modifier = Modifier.animateItemPlacement(),
                            text = "TRANSACTION PLACEHOLDER"
                        )
                    }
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
