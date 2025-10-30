package ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation.details

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.budget_details_title
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.main_screen.budgets.application.BudgetDetailsViewModel
import ru.alexeystarchikov.moneywallet.paging.collectAsLazyPagingItems
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.presentation.ui.topAppBarColorsDefault
import kotlin.uuid.Uuid

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetDetailsScreen(
    viewModel: BudgetDetailsViewModel,
    onEdit: () -> Unit,
    onTransactionClick: (Uuid) -> Unit,
    onGoBack: () -> Unit
) {
    val info = viewModel.budgetInfo.collectAsState()

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                colors = topAppBarColorsDefault(),
                title = {
                    Text(
                        modifier = Modifier.fillMaxWidth(),
                        text = stringResource(
                            Res.string.budget_details_title,
                            info.value.name.replace("\"", "\\\"")
                        ),
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onGoBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                },
                actions = {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Default.Edit, "")
                    }
                }
            )
        }
    ) { innerPaddings ->
        val statistics by viewModel.statistics.collectAsState(initial = persistentListOf())
        val periodsInfo by viewModel.infoWithPeriods.collectAsState()
        val transactions = viewModel.transactions.collectAsLazyPagingItems()
        val canGoForward = viewModel.canGoForward.collectAsState(false)

        BudgetDetailsContent(
            modifier = Modifier.padding(innerPaddings),
            info = info,
            onPrevPeriod = viewModel::prevPeriod,
            canGoForward = canGoForward,
            onNextPeriod = viewModel::nextPeriod,
            statistics = statistics,
            periodsInfo = periodsInfo,
            transactions = transactions,
            onTransactionClick = onTransactionClick
        )
    }
}
