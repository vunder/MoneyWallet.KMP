package ru.alexeystarchikov.moneywallet.scheduledTransactions.history.presentation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.paging.compose.collectAsLazyPagingItems
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.schedule_show_history
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.presentation.BackNavigationButton
import ru.alexeystarchikov.moneywallet.presentation.ui.topAppBarColorsDefault
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.application.ScheduledTransactionHistoryViewModel
import kotlin.uuid.Uuid

@OptIn(ExperimentalMaterial3Api::class)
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
                title = { Text(text = stringResource(Res.string.schedule_show_history)) },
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

        ScheduledTransactionsHistoryContent(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPaddings)
                .padding(16.dp),
            data = data,
            onEditTransactionClick = method
        )
    }
}
