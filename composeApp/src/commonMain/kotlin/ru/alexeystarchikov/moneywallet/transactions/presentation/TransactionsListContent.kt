package ru.alexeystarchikov.moneywallet.transactions.presentation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.paging.LoadState
//import app.cash.paging.compose.LazyPagingItems
import ru.alexeystarchikov.moneywallet.paging.LazyPagingItems
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.account_details_no_transactions
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.domain.TransactionUiModel
import ru.alexeystarchikov.moneywallet.presentation.ui.TransactionListItem
import ru.alexeystarchikov.moneywallet.presentation.ui.TransactionsGroupDayHeader
import kotlin.uuid.Uuid

@Composable
fun TransactionsListContent(
    transactions: LazyPagingItems<TransactionUiModel>,
    selectedItems: SnapshotStateList<Uuid>,
    onItemClick: (Uuid) -> Unit,
    onItemLongClick: (Uuid) -> Unit,
    modifier: Modifier,
    listState: LazyListState
) {
    Box(Modifier.fillMaxSize()) {
        AnimatedVisibility(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 55.dp),
            visible = transactions.itemCount == 0 && transactions.loadState.refresh != LoadState.Loading,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Text(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 55.dp),
                text = stringResource(Res.string.account_details_no_transactions),
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 30.sp),
                textAlign = TextAlign.Center
            )
        }

        LazyColumn(modifier = modifier, state = listState) {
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

                    is TransactionUiModel.DataUiModel -> {
                        val clickHandler = remember(item.id) { { onItemClick(item.id) } }
                        val longClickHandler = remember(item.id) { { onItemLongClick(item.id) } }
                        TransactionListItem(
                            item = item,
                            onClick = clickHandler,
                            onLongClick = longClickHandler,
                            modifier = Modifier
                                .animateItem()
                                .padding(horizontal = 10.dp),
                            isSelected = selectedItems.contains(item.id)
                        )
                    }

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
}
