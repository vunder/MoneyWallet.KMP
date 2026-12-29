package ru.alexeystarchikov.moneywallet.calendar.presentation

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.datetime.LocalDate
import ru.alexeystarchikov.moneywallet.calendar.domain.TransactionsCollection
import ru.alexeystarchikov.moneywallet.presentation.ui.ScheduledTransactionListItem
import ru.alexeystarchikov.moneywallet.presentation.TransactionListItem
import kotlin.uuid.Uuid

@Composable
fun TransactionsForDay(
    modifier: Modifier = Modifier,
    collection: State<TransactionsCollection>,
    today: LocalDate,
    onEditTransaction: (Uuid) -> Unit,
    onEditScheduledTransaction: (Uuid) -> Unit
) {
    val collectionValue = collection.value
    val scheduledTransactions = collectionValue.scheduleItems
    val transactions = collectionValue.items
    val scrollState = rememberLazyListState()

    LaunchedEffect(scheduledTransactions, transactions) {
        scrollState.scrollToItem(0)
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 8.dp),
        state = scrollState
    ) {
        items(
            items = scheduledTransactions,
            key = { it.id }
        ) {
            ScheduledTransactionListItem(
                item = it,
                today = today,
                onClick = { onEditScheduledTransaction(it.id) }
            )
        }
        items(
            items = transactions,
            key = { it.id }
        ) {
            TransactionListItem(
                item = it,
                onClick = { onEditTransaction(it.id) }
            )
        }
    }
}
