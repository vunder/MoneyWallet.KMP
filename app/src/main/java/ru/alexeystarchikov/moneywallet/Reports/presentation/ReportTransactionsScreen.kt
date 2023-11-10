package ru.alexeystarchikov.moneywallet.Reports.presentation

import android.util.Log
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import ru.alexeystarchikov.moneywallet.dao.pojo.TransactionDetails
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.presentation.ui.TransactionListItem
import java.util.Date
import java.util.UUID

@Composable
fun ReportTransactionsScreen(
    transactions: List<TransactionDetails>,
    formatDate: (Date) -> String,
    showTime: Boolean,
    formatTime: (Date) -> String,
    onClick: (UUID) -> Unit
) {
    Log.d("report", "ReportTransactionsScreen ${transactions.size}")
    val localContext = LocalContext.current
    val preserveDecimals = remember { PreferencesHelper.getPreserveDecimals(localContext) }

    LazyColumn(modifier = Modifier.padding(horizontal = 8.dp)) {
        items(
            items = transactions,
            key = { item -> item.transaction.id }
        ) { transaction ->
            transaction.currency.setPreserveDecimals(preserveDecimals)
            TransactionListItem(
                item = transaction,
                formatDateProvider = formatDate,
                formatTimeProvider = if (showTime) formatTime else null,
                onClick = { onClick(transaction.transaction.id) }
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
