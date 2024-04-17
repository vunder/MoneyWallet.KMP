package ru.alexeystarchikov.moneywallet.transactions.presentation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.domain.TransactionUiModel
import ru.alexeystarchikov.moneywallet.presentation.ui.TransactionListItem
import ru.alexeystarchikov.moneywallet.presentation.ui.TransactionsGroupDayHeader
import java.util.UUID

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TransactionsListContent(
    transactions: LazyPagingItems<TransactionUiModel>,
    selectedItems: SnapshotStateList<UUID>,
    onItemClick: (UUID) -> Unit,
    onItemLongClick: (UUID) -> Unit,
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
                text = stringResource(id = R.string.account_details_no_transactions),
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
                                .animateItemPlacement(),
                            text = item.text
                        )

                    is TransactionUiModel.DataUiModel ->
                        TransactionListItem(
                            item = item,
                            onClick = { onItemClick(item.id) },
                            onLongClick = { onItemLongClick(item.id) },
                            modifier = Modifier
                                .animateItemPlacement()
                                .padding(horizontal = 10.dp),
                            isSelected = selectedItems.contains(item.id)
                        )

                    else ->
                        Text(
                            modifier = Modifier.animateItemPlacement(),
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
