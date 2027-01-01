package ru.alexeystarchikov.moneywallet.scheduledTransactions.history.presentation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.paging.compose.collectAsLazyPagingItems
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.schedule_history_title
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.presentation.BackNavigationButton
import ru.alexeystarchikov.moneywallet.presentation.ui.topAppBarColorsDefault
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.application.ScheduledTransactionHistoryViewModel
import kotlin.uuid.Uuid

@Composable
fun ScheduledTransactionsHistoryScreen(
    viewModel: ScheduledTransactionHistoryViewModel,
    onEditTransaction: (Uuid) -> Unit,
    onBack: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                colors = topAppBarColorsDefault(),
                title = { Text(text = stringResource(Res.string.schedule_history_title)) },
                navigationIcon = { BackNavigationButton(onClick = onBack) }
            )
        }
    ) { innerPaddings ->
        val data = viewModel.uiData.collectAsLazyPagingItems()
        val method = remember {
            { historyId: String ->
                viewModel.getTransactionId(historyId.toUUID(), onEditTransaction)
                Unit
            }
        }

        val state by viewModel.summary.collectAsState()
        ScheduledTransactionsHistoryContent(
            state = state,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPaddings),
            data = data,
            onOpenTransaction = method
        )
    }
}
